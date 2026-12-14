package com.example.carvo.ui.components

import android.content.Intent
import android.net.Uri
import android.view.LayoutInflater
import android.widget.Toast
import androidx.annotation.OptIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.example.carvo.R
import com.example.carvo.data.api.NetworkConfig
import com.example.carvo.ui.theme.*
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

sealed class VehicleMediaItem(
    open val url: String,
    open val title: String
) {
    data class Photo(
        override val url: String,
        override val title: String
    ) : VehicleMediaItem(url, title)

    data class Video(
        override val url: String,
        override val title: String,
        val posterUrl: String? = null
    ) : VehicleMediaItem(url, title)
}

private const val DEFAULT_VEHICLE_FALLBACK_IMAGE =
    "https://images.unsplash.com/photo-1549399542-7e3f8b79c341?auto=format&fit=crop&w=800&q=80"

/**
 * Aracın kapak fotoğrafı, tüm `images_json` fotoğrafları ve varsa 360° dış/iç video turlarını
 * tek bir sıralı galeri listesinde birleştirir.
 */
fun buildVehicleMediaItems(
    coverImageUrl: String?,
    imagesJson: String?,
    exteriorVideoUrl: String?,
    interiorVideoUrl: String?
): List<VehicleMediaItem> {
    val photoUrls = linkedSetOf<String>()

    NetworkConfig.resolveMediaUrl(coverImageUrl)?.takeIf { it.isNotBlank() }?.let {
        photoUrls.add(it)
    }

    if (!imagesJson.isNullOrBlank()) {
        val parsedList: List<String> = try {
            val type = object : TypeToken<List<String>>() {}.type
            Gson().fromJson<List<String>>(imagesJson, type) ?: emptyList()
        } catch (_: Exception) {
            imagesJson
                .trim()
                .removePrefix("[")
                .removeSuffix("]")
                .split(",")
                .map { it.trim().trim('"') }
                .filter { it.isNotBlank() }
        }
        parsedList.forEach { raw ->
            NetworkConfig.resolveMediaUrl(raw)?.takeIf { it.isNotBlank() }?.let {
                photoUrls.add(it)
            }
        }
    }

    if (photoUrls.isEmpty()) {
        photoUrls.add(DEFAULT_VEHICLE_FALLBACK_IMAGE)
    }

    val coverPoster = photoUrls.firstOrNull()
    val items = mutableListOf<VehicleMediaItem>()
    photoUrls.forEachIndexed { idx, url ->
        items.add(VehicleMediaItem.Photo(url = url, title = "Fotoğraf ${idx + 1}"))
    }

    NetworkConfig.resolveMediaUrl(exteriorVideoUrl)?.takeIf { it.isNotBlank() }?.let { url ->
        items.add(
            VehicleMediaItem.Video(
                url = url,
                title = "360° Dış Video Turu",
                posterUrl = coverPoster
            )
        )
    }

    NetworkConfig.resolveMediaUrl(interiorVideoUrl)?.takeIf { it.isNotBlank() }?.let { url ->
        items.add(
            VehicleMediaItem.Video(
                url = url,
                title = "360° İç Video Turu",
                posterUrl = coverPoster
            )
        )
    }

    return items
}

/**
 * İlan Detayı üst hero medya galerisi:
 * - Çoklu fotoğraf + 360° videolar arasında kaydırma ve sağ/sol oklarla geçiş
 * - Fotoğrafa veya büyüt ikonuna dokununca tam ekran yakınlaştırılabilir galeri açılır
 * - Birden fazla medya varsa altta hızlı geçiş küçük önizleme şeridi
 */
@Composable
fun VehicleHeroMediaGallery(
    mediaItems: List<VehicleMediaItem>,
    vehicleTitle: String,
    plate: String,
    statusText: String,
    statusBg: Color,
    statusColor: Color,
    onOpenFullscreen: (Int) -> Unit
) {
    val safeItems = remember(mediaItems) {
        if (mediaItems.isEmpty()) {
            listOf(VehicleMediaItem.Photo(DEFAULT_VEHICLE_FALLBACK_IMAGE, "Fotoğraf 1"))
        } else {
            mediaItems
        }
    }
    val pagerState = rememberPagerState(pageCount = { safeItems.size })
    val thumbRowState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    LaunchedEffect(pagerState.currentPage, safeItems.size) {
        if (safeItems.size > 1 && pagerState.currentPage in safeItems.indices) {
            thumbRowState.animateScrollToItem(pagerState.currentPage)
        }
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(255.dp)
                .background(CarvoNavyDark)
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize()
            ) { page ->
                val item = safeItems[page]
                when (item) {
                    is VehicleMediaItem.Photo -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clickable { onOpenFullscreen(page) }
                        ) {
                            AsyncImage(
                                model = item.url,
                                contentDescription = "$vehicleTitle - ${item.title}",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            // Alt kısım okunabilirlik gölgesi
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(74.dp)
                                    .align(Alignment.BottomCenter)
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.55f))
                                        )
                                    )
                            )
                        }
                    }

                    is VehicleMediaItem.Video -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clickable { onOpenFullscreen(page) },
                            contentAlignment = Alignment.Center
                        ) {
                            if (!item.posterUrl.isNullOrBlank()) {
                                AsyncImage(
                                    model = item.posterUrl,
                                    contentDescription = item.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(CarvoNavyDark.copy(alpha = 0.68f))
                            )
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = CarvoGoldAccent,
                                    shadowElevation = 6.dp,
                                    modifier = Modifier.size(62.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.PlayArrow,
                                            contentDescription = "Videoyu Oynat",
                                            tint = CarvoNavyDark,
                                            modifier = Modifier.size(36.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = item.title,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp
                                )
                                Text(
                                    text = "Tam ekranda oynatmak için dokunun",
                                    color = CarvoGoldLight,
                                    fontSize = 11.5.sp
                                )
                            }
                        }
                    }
                }
            }

            // Sol üst: Plaka rozeti
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = CarvoCardSurface,
                border = BorderStroke(1.dp, CarvoNavyDark),
                modifier = Modifier
                    .padding(14.dp)
                    .align(Alignment.TopStart)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = CarvoPlateBlue,
                        shape = RoundedCornerShape(3.dp),
                        modifier = Modifier.size(width = 16.dp, height = 20.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text("TR", color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(plate, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = CarvoNavyDark)
                }
            }

            // Sağ üst: Durum rozeti
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = statusBg,
                modifier = Modifier
                    .padding(14.dp)
                    .align(Alignment.TopEnd)
            ) {
                Text(
                    text = statusText,
                    color = statusColor,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                )
            }

            // Sol ve Sağ Oklar (birden fazla medya varsa)
            if (safeItems.size > 1) {
                IconButton(
                    onClick = {
                        val prev = if (pagerState.currentPage > 0) pagerState.currentPage - 1 else safeItems.lastIndex
                        scope.launch { pagerState.animateScrollToPage(prev) }
                    },
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(start = 10.dp)
                        .size(38.dp)
                        .background(Color.Black.copy(alpha = 0.52f), CircleShape)
                        .border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = "Önceki",
                        tint = Color.White,
                        modifier = Modifier.size(26.dp)
                    )
                }

                IconButton(
                    onClick = {
                        val next = if (pagerState.currentPage < safeItems.lastIndex) pagerState.currentPage + 1 else 0
                        scope.launch { pagerState.animateScrollToPage(next) }
                    },
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 10.dp)
                        .size(38.dp)
                        .background(Color.Black.copy(alpha = 0.52f), CircleShape)
                        .border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "Sonraki",
                        tint = Color.White,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }

            // Alt sol: Sayaç ve medya tipi rozeti
            val activeItem = safeItems.getOrNull(pagerState.currentPage)
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color.Black.copy(alpha = 0.62f),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(12.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = if (activeItem is VehicleMediaItem.Video) Icons.Default.Videocam else Icons.Default.PhotoCamera,
                        contentDescription = null,
                        tint = CarvoGoldAccent,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "${pagerState.currentPage + 1} / ${safeItems.size}",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.5.sp
                    )
                    if (activeItem is VehicleMediaItem.Video) {
                        Text(
                            text = "• Video",
                            color = CarvoGoldLight,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.sp
                        )
                    }
                }
            }

            // Alt sağ: Tam Ekran Büyüt Butonu
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = CarvoNavyDark.copy(alpha = 0.78f),
                border = BorderStroke(1.dp, CarvoGoldAccent.copy(alpha = 0.75f)),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(12.dp)
                    .clickable { onOpenFullscreen(pagerState.currentPage) }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = if (activeItem is VehicleMediaItem.Video) Icons.Default.PlayCircleOutline else Icons.Default.Fullscreen,
                        contentDescription = "Büyüt",
                        tint = CarvoGoldAccent,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (activeItem is VehicleMediaItem.Video) "İzle" else "Büyüt",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.5.sp
                    )
                }
            }
        }

        // Alt küçük önizleme şeridi (2+ medya varsa)
        if (safeItems.size > 1) {
            LazyRow(
                state = thumbRowState,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .background(CarvoCardSurface)
            ) {
                itemsIndexed(safeItems) { idx, item ->
                    val isSelected = idx == pagerState.currentPage
                    Box(
                        modifier = Modifier
                            .size(width = 74.dp, height = 54.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .border(
                                width = if (isSelected) 2.2.dp else 1.dp,
                                color = if (isSelected) CarvoGoldAccent else CarvoBorder,
                                shape = RoundedCornerShape(9.dp)
                            )
                            .background(CarvoNavyDark)
                            .clickable {
                                scope.launch { pagerState.animateScrollToPage(idx) }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        when (item) {
                            is VehicleMediaItem.Photo -> {
                                AsyncImage(
                                    model = item.url,
                                    contentDescription = item.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }

                            is VehicleMediaItem.Video -> {
                                if (!item.posterUrl.isNullOrBlank()) {
                                    AsyncImage(
                                        model = item.posterUrl,
                                        contentDescription = item.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(CarvoNavyDark.copy(alpha = 0.58f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Icon(
                                            imageVector = Icons.Default.PlayCircleFilled,
                                            contentDescription = item.title,
                                            tint = CarvoGoldAccent,
                                            modifier = Modifier.size(22.dp)
                                        )
                                        Text(
                                            text = "360°",
                                            color = Color.White,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Tam Ekran Büyütülebilir Fotoğraf & Video Lightbox Diyaloğu:
 * - Fotoğraflarda iki parmakla yakınlaştırma (pinch-to-zoom), çift dokunma ile zoom, sürükleyerek kaydırma
 * - Sağ / Sol oklarla tüm fotoğraflar ve videolar arasında kolay geçiş
 * - Videolar için tam ekran Android VideoView + MediaController oynatıcı
 */
@Composable
fun VehicleMediaLightboxDialog(
    mediaItems: List<VehicleMediaItem>,
    initialIndex: Int,
    vehicleTitle: String,
    onDismiss: () -> Unit
) {
    if (mediaItems.isEmpty()) return
    val clampedInitial = initialIndex.coerceIn(0, mediaItems.lastIndex)
    val pagerState = rememberPagerState(initialPage = clampedInitial, pageCount = { mediaItems.size })
    val thumbRowState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    var currentZoomScale by remember { mutableFloatStateOf(1f) }

    LaunchedEffect(pagerState.currentPage) {
        currentZoomScale = 1f
        if (mediaItems.size > 1) {
            thumbRowState.animateScrollToItem(pagerState.currentPage)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF090D16))
        ) {
            // Ana Medya Pager
            HorizontalPager(
                state = pagerState,
                userScrollEnabled = currentZoomScale <= 1.02f,
                modifier = Modifier.fillMaxSize()
            ) { page ->
                val item = mediaItems[page]
                val isCurrentPage = page == pagerState.currentPage
                when (item) {
                    is VehicleMediaItem.Photo -> {
                        ZoomablePhotoPage(
                            imageUrl = item.url,
                            contentDescription = "$vehicleTitle - ${item.title}",
                            isCurrentPage = isCurrentPage,
                            onScaleChanged = { newScale ->
                                if (isCurrentPage) currentZoomScale = newScale
                            }
                        )
                    }

                    is VehicleMediaItem.Video -> {
                        FullscreenVideoPage(
                            videoItem = item,
                            isActivePage = isCurrentPage
                        )
                    }
                }
            }

            // Üst Bar: Başlık, Sayaç, Kapat
            val activeItem = mediaItems.getOrNull(pagerState.currentPage)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Black.copy(alpha = 0.85f), Color.Transparent)
                        )
                    )
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = activeItem?.title ?: vehicleTitle,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${pagerState.currentPage + 1} / ${mediaItems.size} • $vehicleTitle",
                        color = CarvoGoldLight.copy(alpha = 0.9f),
                        fontSize = 11.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(40.dp)
                        .background(Color.White.copy(alpha = 0.16f), CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Kapat",
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            // Sol / Sağ Oklar (birden fazla medya varsa)
            if (mediaItems.size > 1) {
                IconButton(
                    onClick = {
                        val prev = if (pagerState.currentPage > 0) pagerState.currentPage - 1 else mediaItems.lastIndex
                        scope.launch { pagerState.animateScrollToPage(prev) }
                    },
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(start = 12.dp)
                        .size(46.dp)
                        .background(Color.Black.copy(alpha = 0.62f), CircleShape)
                        .border(1.2.dp, CarvoGoldAccent.copy(alpha = 0.7f), CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = "Önceki Medya",
                        tint = Color.White,
                        modifier = Modifier.size(30.dp)
                    )
                }

                IconButton(
                    onClick = {
                        val next = if (pagerState.currentPage < mediaItems.lastIndex) pagerState.currentPage + 1 else 0
                        scope.launch { pagerState.animateScrollToPage(next) }
                    },
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 12.dp)
                        .size(46.dp)
                        .background(Color.Black.copy(alpha = 0.62f), CircleShape)
                        .border(1.2.dp, CarvoGoldAccent.copy(alpha = 0.7f), CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "Sonraki Medya",
                        tint = Color.White,
                        modifier = Modifier.size(30.dp)
                    )
                }
            }

            // Alt Kısım: İpucu + Küçük Önizleme Şeridi
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.88f))
                        )
                    )
                    .navigationBarsPadding()
                    .padding(bottom = 14.dp, top = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (activeItem is VehicleMediaItem.Photo) {
                    Text(
                        text = if (currentZoomScale > 1.05f) {
                            "Yakınlaştırma: ${String.format(java.util.Locale.US, "%.1fx", currentZoomScale)} • Sıfırlamak için çift dokunun"
                        } else {
                            "Yakınlaştırmak için çift dokunun veya iki parmakla büyütün"
                        },
                        color = Color.White.copy(alpha = 0.72f),
                        fontSize = 11.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }

                if (mediaItems.size > 1) {
                    LazyRow(
                        state = thumbRowState,
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        itemsIndexed(mediaItems) { idx, item ->
                            val isSelected = idx == pagerState.currentPage
                            Box(
                                modifier = Modifier
                                    .size(width = 66.dp, height = 48.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .border(
                                        width = if (isSelected) 2.2.dp else 1.dp,
                                        color = if (isSelected) CarvoGoldAccent else Color.White.copy(alpha = 0.3f),
                                        shape = RoundedCornerShape(8.dp)
                                    )
                                    .background(CarvoNavyDark)
                                    .clickable {
                                        scope.launch { pagerState.animateScrollToPage(idx) }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                when (item) {
                                    is VehicleMediaItem.Photo -> {
                                        AsyncImage(
                                            model = item.url,
                                            contentDescription = item.title,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }

                                    is VehicleMediaItem.Video -> {
                                        if (!item.posterUrl.isNullOrBlank()) {
                                            AsyncImage(
                                                model = item.posterUrl,
                                                contentDescription = item.title,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(Color.Black.copy(alpha = 0.52f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.PlayCircleFilled,
                                                contentDescription = item.title,
                                                tint = CarvoGoldAccent,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ZoomablePhotoPage(
    imageUrl: String,
    contentDescription: String,
    isCurrentPage: Boolean,
    onScaleChanged: (Float) -> Unit
) {
    var scale by remember(imageUrl) { mutableFloatStateOf(1f) }
    var offset by remember(imageUrl) { mutableStateOf(Offset.Zero) }
    var containerSize by remember { mutableStateOf(IntSize.Zero) }

    LaunchedEffect(isCurrentPage) {
        if (!isCurrentPage && scale != 1f) {
            scale = 1f
            offset = Offset.Zero
        }
    }

    LaunchedEffect(scale) {
        onScaleChanged(scale)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged { containerSize = it }
            .pointerInput(imageUrl) {
                detectTapGestures(
                    onDoubleTap = {
                        if (scale > 1.2f) {
                            scale = 1f
                            offset = Offset.Zero
                        } else {
                            scale = 2.5f
                        }
                    }
                )
            }
            .pointerInput(imageUrl) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    do {
                        val event = awaitPointerEvent()
                        val zoomChange = event.calculateZoom()
                        val panChange = event.calculatePan()
                        val pointerCount = event.changes.count { it.pressed }

                        if (pointerCount >= 2 || scale > 1.02f) {
                            val newScale = (scale * zoomChange).coerceIn(1f, 4f)
                            scale = newScale
                            if (newScale <= 1.02f) {
                                offset = Offset.Zero
                            } else {
                                val maxX = (containerSize.width * (newScale - 1f)) / 2f
                                val maxY = (containerSize.height * (newScale - 1f)) / 2f
                                offset = Offset(
                                    x = (offset.x + panChange.x).coerceIn(-maxX, maxX),
                                    y = (offset.y + panChange.y).coerceIn(-maxY, maxY)
                                )
                            }
                            if (pointerCount >= 2 || scale > 1.02f) {
                                event.changes.forEach { change ->
                                    if (change.position != change.previousPosition) {
                                        change.consume()
                                    }
                                }
                            }
                        }
                    } while (event.changes.any { it.pressed })
                }
            },
        contentAlignment = Alignment.Center
    ) {
        AsyncImage(
            model = imageUrl,
            contentDescription = contentDescription,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer(
                    scaleX = scale,
                    scaleY = scale,
                    translationX = offset.x,
                    translationY = offset.y
                )
        )
    }
}

private val videoDownloadClient: OkHttpClient by lazy {
    OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()
}

private suspend fun resolvePlayableVideoUri(
    context: android.content.Context,
    videoUrl: String,
    forceRedownload: Boolean
): Result<Pair<Uri, File?>> = withContext(Dispatchers.IO) {
    if (!videoUrl.startsWith("http://") && !videoUrl.startsWith("https://")) {
        return@withContext Result.success(Uri.parse(videoUrl) to null)
    }
    runCatching {
        val cacheDir = File(context.cacheDir, "carvo_video_cache").apply {
            if (!exists()) mkdirs()
        }
        val hash = MessageDigest.getInstance("SHA-256")
            .digest(videoUrl.toByteArray())
            .joinToString("") { "%02x".format(it) }
            .take(24)
        val ext = videoUrl.substringBefore('?').substringAfterLast('.', "mp4")
            .lowercase()
            .takeIf { it in setOf("mp4", "mov", "webm", "m4v") } ?: "mp4"
        val targetFile = File(cacheDir, "v_$hash.$ext")

        if (forceRedownload && targetFile.exists()) {
            targetFile.delete()
        }

        if (!targetFile.exists() || targetFile.length() == 0L) {
            val req = Request.Builder().url(videoUrl).build()
            videoDownloadClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    throw IllegalStateException("Sunucu yanıtı: HTTP ${resp.code}")
                }
                val body = resp.body ?: throw IllegalStateException("Boş video yanıtı")
                val tmpFile = File(cacheDir, "v_$hash.$ext.tmp")
                body.byteStream().use { input ->
                    tmpFile.outputStream().use { output ->
                        input.copyTo(output, bufferSize = 32 * 1024)
                    }
                }
                if (tmpFile.length() <= 0L) {
                    tmpFile.delete()
                    throw IllegalStateException("İndirilen video dosyası boş.")
                }
                if (targetFile.exists()) targetFile.delete()
                if (!tmpFile.renameTo(targetFile)) {
                    tmpFile.copyTo(targetFile, overwrite = true)
                    tmpFile.delete()
                }
            }
        }
        Uri.fromFile(targetFile) to targetFile
    }
}

@OptIn(UnstableApi::class)
@Composable
fun CarvoExoVideoPlayer(
    videoUrl: String,
    title: String,
    isActive: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var isPreparing by remember(videoUrl) { mutableStateOf(true) }
    var statusText by remember(videoUrl) { mutableStateOf("$title indiriliyor...") }
    var playbackError by remember(videoUrl) { mutableStateOf<String?>(null) }
    var retryNonce by remember(videoUrl) { mutableIntStateOf(0) }
    var resolvedUri by remember(videoUrl) { mutableStateOf<Uri?>(null) }
    var cachedLocalFile by remember(videoUrl) { mutableStateOf<File?>(null) }

    LaunchedEffect(videoUrl, retryNonce) {
        isPreparing = true
        playbackError = null
        resolvedUri = null
        statusText = if (videoUrl.startsWith("http")) "$title indiriliyor..." else "$title hazırlanıyor..."
        val result = resolvePlayableVideoUri(
            context = context,
            videoUrl = videoUrl,
            forceRedownload = retryNonce > 0
        )
        result.onSuccess { (uri, localFile) ->
            cachedLocalFile = localFile
            resolvedUri = uri
            statusText = "$title yükleniyor..."
        }.onFailure { err ->
            isPreparing = false
            playbackError = err.localizedMessage ?: "Video sunucudan alınamadı."
        }
    }

    val exoPlayer = remember(resolvedUri) {
        val uri = resolvedUri ?: return@remember null
        val renderersFactory = DefaultRenderersFactory(context)
            .setEnableDecoderFallback(true)
            .setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_OFF)
        ExoPlayer.Builder(context, renderersFactory).build().apply {
            repeatMode = Player.REPEAT_MODE_ONE
            setMediaItem(MediaItem.fromUri(uri))
            prepare()
            playWhenReady = isActive
        }
    }

    LaunchedEffect(exoPlayer, isActive) {
        val player = exoPlayer ?: return@LaunchedEffect
        player.playWhenReady = isActive
        if (!isActive && player.isPlaying) {
            player.pause()
        }
    }

    DisposableEffect(exoPlayer) {
        val player = exoPlayer ?: return@DisposableEffect onDispose {}
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                when (playbackState) {
                    Player.STATE_BUFFERING -> isPreparing = true
                    Player.STATE_READY -> {
                        isPreparing = false
                        playbackError = null
                    }
                    Player.STATE_ENDED -> isPreparing = false
                    else -> Unit
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                isPreparing = false
                playbackError = error.localizedMessage ?: "Video oynatılamadı (${error.errorCodeName})"
            }
        }
        player.addListener(listener)
        onDispose {
            player.removeListener(listener)
            runCatching { player.release() }
        }
    }

    Box(
        modifier = modifier.background(Color.Black),
        contentAlignment = Alignment.Center
    ) {
        if (exoPlayer != null) {
            AndroidView(
                factory = { ctx ->
                    val view = LayoutInflater.from(ctx)
                        .inflate(R.layout.view_carvo_player, null, false) as PlayerView
                    view.player = exoPlayer
                    view.useController = true
                    view.controllerShowTimeoutMs = 3000
                    view
                },
                update = { view ->
                    if (view.player !== exoPlayer) {
                        view.player = exoPlayer
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        }

        if (isPreparing && playbackError == null) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .background(Color.Black.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                CircularProgressIndicator(color = CarvoGoldAccent, strokeWidth = 2.5.dp, modifier = Modifier.size(30.dp))
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = statusText,
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        if (playbackError != null) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .padding(20.dp)
                    .background(CarvoNavyDark.copy(alpha = 0.92f), RoundedCornerShape(14.dp))
                    .border(1.dp, CarvoGoldAccent.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
                    .padding(16.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.ErrorOutline,
                    contentDescription = null,
                    tint = CarvoGoldAccent,
                    modifier = Modifier.size(32.dp)
                )
                Text(
                    text = "Video oynatılamadı",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
                Text(
                    text = playbackError ?: "Bağlantı veya video formatı desteklenmiyor.",
                    color = Color.White.copy(alpha = 0.78f),
                    fontSize = 11.5.sp,
                    textAlign = TextAlign.Center
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            playbackError = null
                            isPreparing = true
                            retryNonce++
                        },
                        border = BorderStroke(1.dp, CarvoGoldAccent)
                    ) {
                        Text("Tekrar Dene", color = CarvoGoldLight, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = {
                            runCatching {
                                val openUri = cachedLocalFile?.takeIf { it.exists() }?.let { file ->
                                    FileProvider.getUriForFile(context, "${context.packageName}.provider", file)
                                } ?: Uri.parse(videoUrl)
                                val intent = Intent(Intent.ACTION_VIEW).apply {
                                    setDataAndType(openUri, "video/mp4")
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                context.startActivity(intent)
                            }.onFailure {
                                Toast.makeText(context, "Harici video oynatıcı bulunamadı.", Toast.LENGTH_SHORT).show()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = CarvoGoldAccent)
                    ) {
                        Text("Harici Aç", color = CarvoNavyDark, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun FullscreenVideoPage(
    videoItem: VehicleMediaItem.Video,
    isActivePage: Boolean
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(vertical = 86.dp),
        contentAlignment = Alignment.Center
    ) {
        if (isActivePage) {
            CarvoExoVideoPlayer(
                videoUrl = videoItem.url,
                title = videoItem.title,
                isActive = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 250.dp, max = 480.dp)
            )
        } else {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = Icons.Default.PlayCircleFilled,
                    contentDescription = null,
                    tint = CarvoGoldAccent,
                    modifier = Modifier.size(56.dp)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(videoItem.title, color = Color.White, fontWeight = FontWeight.Bold)
            }
        }
    }
}
