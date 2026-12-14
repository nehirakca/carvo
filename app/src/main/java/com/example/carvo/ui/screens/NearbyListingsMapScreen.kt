package com.example.carvo.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.carvo.data.api.NetworkConfig
import com.example.carvo.data.model.Vehicle
import com.example.carvo.ui.components.resolveVehicleCoordinates
import com.example.carvo.ui.theme.*
import com.example.carvo.ui.viewmodel.CarvoViewModel
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.*

/**
 * Yönetici, Danışman ve Müşteri ana ekranlarında ortak kullanılan
 * "Çevremdeki İlanları Gör" harita erişim kartı.
 */
@Composable
fun NearbyListingsBannerCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = CarvoCardSurface),
        border = BorderStroke(1.dp, CarvoGoldAccent.copy(alpha = 0.55f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(Color(0xFFFAFBFD), Color(0xFFF3F6FB))
                    )
                )
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(CarvoNavyPrimary),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Map,
                        contentDescription = "Harita",
                        tint = CarvoGoldAccent,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "Çevremdeki İlanları Gör",
                        color = CarvoNavyDark,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Haritada konuma ve fiyata göre araçları keşfet",
                        color = CarvoTextSecondary,
                        fontSize = 11.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = CarvoNavyPrimary
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.LocationOn,
                        contentDescription = null,
                        tint = CarvoGoldAccent,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = "Harita",
                        color = Color.White,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

private data class MapVehiclePin(
    val vehicle: Vehicle,
    val lat: Double,
    val lng: Double
)

private fun latLngToWorldPixels(lat: Double, lng: Double, zoom: Int, tileSizePx: Double): Pair<Double, Double> {
    val n = (1 shl zoom).toDouble()
    val clampedLat = lat.coerceIn(-85.0511, 85.0511)
    val latRad = Math.toRadians(clampedLat)
    val x = (lng + 180.0) / 360.0 * n * tileSizePx
    val y = (1.0 - ln(tan(latRad) + 1.0 / cos(latRad)) / PI) / 2.0 * n * tileSizePx
    return x to y
}

private fun worldPixelsToLatLng(worldX: Double, worldY: Double, zoom: Int, tileSizePx: Double): Pair<Double, Double> {
    val n = (1 shl zoom).toDouble() * tileSizePx
    val lng = (worldX / n) * 360.0 - 180.0
    val mercN = PI * (1.0 - 2.0 * (worldY / n))
    val lat = Math.toDegrees(atan(sinh(mercN)))
    return lat.coerceIn(-85.0511, 85.0511) to lng.coerceIn(-180.0, 180.0)
}

private fun formatCompactMapPrice(price: Double): String {
    return when {
        price >= 1_000_000 -> {
            val millions = price / 1_000_000.0
            val formatted = String.format(Locale.forLanguageTag("tr-TR"), "%.2f", millions)
                .trimEnd('0')
                .trimEnd(',')
            "₺${formatted}M"
        }
        price >= 1_000 -> {
            val thousands = (price / 1_000.0).roundToInt()
            "₺${thousands}B"
        }
        else -> "₺${price.roundToInt()}"
    }
}

private fun formatFullTryPrice(price: Double): String {
    val nf = NumberFormat.getNumberInstance(Locale.forLanguageTag("tr-TR"))
    nf.maximumFractionDigits = 0
    return "${nf.format(price)} TL"
}

/**
 * Aynı ilçe merkezini paylaşan ilanların haritada üst üste binmesini önleyen
 * deterministik spiral koordinat dağıtıcısı.
 */
private fun buildSpreadVehiclePins(vehicles: List<Vehicle>): List<MapVehiclePin> {
    val groupCounters = mutableMapOf<String, Int>()
    return vehicles.map { v ->
        val rawLat = v.latitude ?: v.locationLat
        val rawLng = v.longitude ?: v.locationLng
        val (baseLat, baseLng) = resolveVehicleCoordinates(rawLat, rawLng, v.locationCity, v.locationDistrict)
        val bucketKey = "${(baseLat * 1000).roundToInt()}_${(baseLng * 1000).roundToInt()}"
        val idxInBucket = groupCounters[bucketKey] ?: 0
        groupCounters[bucketKey] = idxInBucket + 1

        if (idxInBucket == 0) {
            MapVehiclePin(v, baseLat, baseLng)
        } else {
            // Altın açı spiral dağılımı (~400m - 2.8km yarıçap)
            val angle = idxInBucket * 2.399963229728653
            val radiusDeg = 0.0042 * sqrt(idxInBucket.toDouble())
            val dLat = radiusDeg * sin(angle)
            val dLng = (radiusDeg * cos(angle)) / cos(Math.toRadians(baseLat)).coerceAtLeast(0.25)
            MapVehiclePin(v, baseLat + dLat, baseLng + dLng)
        }
    }
}

@SuppressLint("MissingPermission")
private fun getLastKnownDeviceLocation(context: Context): Pair<Double, Double>? {
    val fineGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
    val coarseGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
    if (!fineGranted && !coarseGranted) return null
    return runCatching {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
        val providers = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
        providers.firstNotNullOfOrNull { p -> lm.getLastKnownLocation(p) }?.let { it.latitude to it.longitude }
    }.getOrNull()
}

private data class CityPreset(
    val label: String,
    val lat: Double,
    val lng: Double,
    val zoom: Int
)

private val CITY_PRESETS = listOf(
    CityPreset("İzmir", 38.4550, 27.2050, 13),
    CityPreset("İstanbul", 41.0450, 29.0250, 12),
    CityPreset("Ankara", 39.9150, 32.8550, 12),
    CityPreset("Kocaeli", 40.7654, 29.9408, 12),
    CityPreset("Mersin", 36.8000, 34.6050, 12),
    CityPreset("Türkiye", 39.1000, 31.8000, 6)
)

/**
 * Yönetici, Danışman ve Müşteri rolleri için ortak "Çevremdeki İlanları Gör"
 * interaktif OpenStreetMap harita ekranı.
 * - Fiyat balonları (pin) ile tüm aktif ilanların konumlarını gösterir.
 * - Pin'e tıklandığında altta araç fotoğrafı, kısa bilgi ve "İlana Git →" kartı açılır.
 */
@Composable
fun NearbyListingsMapScreen(
    viewModel: CarvoViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToVehicleDetail: (String) -> Unit
) {
    val context = LocalContext.current
    val allVehicles by viewModel.vehicles.collectAsState()
    val activeVehicles = remember(allVehicles) {
        val active = allVehicles.filter { it.status.equals("ACTIVE", ignoreCase = true) }
        if (active.isNotEmpty()) active else allVehicles
    }
    val allPins = remember(activeVehicles) { buildSpreadVehiclePins(activeVehicles) }

    LaunchedEffect(Unit) {
        viewModel.fetchVehicles(status = "ACTIVE")
    }

    // Varsayılan başlangıç merkezi: İzmir (en çok ilan olan bölge) veya cihaz GPS konumu
    var selectedCity by remember { mutableStateOf("İzmir") }
    var centerLat by remember { mutableDoubleStateOf(38.4550) }
    var centerLng by remember { mutableDoubleStateOf(27.2050) }
    var zoom by remember { mutableIntStateOf(13) }
    var selectedPin by remember { mutableStateOf<MapVehiclePin?>(null) }
    var searchAreaNonce by remember { mutableIntStateOf(0) }

    val density = LocalDensity.current
    val tileSizeDp = 256.dp
    val tileSizePx = with(density) { tileSizeDp.toPx().toDouble() }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFE6EDF5))
    ) {
        val mapWidthPx = with(density) { maxWidth.toPx().toDouble() }
        val mapHeightPx = with(density) { maxHeight.toPx().toDouble() }

        val (centerWorldX, centerWorldY) = remember(centerLat, centerLng, zoom, tileSizePx) {
            latLngToWorldPixels(centerLat, centerLng, zoom, tileSizePx)
        }

        val centerTileX = floor(centerWorldX / tileSizePx).toInt()
        val centerTileY = floor(centerWorldY / tileSizePx).toInt()
        val fracX = (centerWorldX / tileSizePx) - centerTileX
        val fracY = (centerWorldY / tileSizePx) - centerTileY
        val maxTileIndex = (1 shl zoom) - 1

        // Ekranda görünür pinleri hesapla
        val visiblePins = remember(allPins, centerWorldX, centerWorldY, zoom, mapWidthPx, mapHeightPx, searchAreaNonce) {
            allPins.mapNotNull { pin ->
                val (wx, wy) = latLngToWorldPixels(pin.lat, pin.lng, zoom, tileSizePx)
                val sx = (wx - centerWorldX) + mapWidthPx / 2.0
                val sy = (wy - centerWorldY) + mapHeightPx / 2.0
                if (sx >= -120.0 && sx <= mapWidthPx + 120.0 && sy >= -80.0 && sy <= mapHeightPx + 80.0) {
                    Triple(pin, sx.roundToInt(), sy.roundToInt())
                } else {
                    null
                }
            }
        }

        // 1. ETKİLEŞİMLİ HARİTA ZEMİNİ (SÜRÜKLE & GEZİN)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(zoom, tileSizePx) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        val (curWx, curWy) = latLngToWorldPixels(centerLat, centerLng, zoom, tileSizePx)
                        val (newLat, newLng) = worldPixelsToLatLng(
                            curWx - dragAmount.x.toDouble(),
                            curWy - dragAmount.y.toDouble(),
                            zoom,
                            tileSizePx
                        )
                        centerLat = newLat
                        centerLng = newLng
                    }
                }
        ) {
            // Karolar yüklenirken temiz harita ızgarası
            Canvas(modifier = Modifier.fillMaxSize()) {
                val step = 32.dp.toPx()
                var x = 0f
                while (x < size.width) {
                    drawLine(Color(0xFFD6E0EC), Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
                    x += step
                }
                var y = 0f
                while (y < size.height) {
                    drawLine(Color(0xFFD6E0EC), Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                    y += step
                }
            }

            // OpenStreetMap 5x7 karo gridi (tüm ekranı kesintisiz kaplar)
            val centerTileLeftPx = mapWidthPx / 2.0 - fracX * tileSizePx
            val centerTileTopPx = mapHeightPx / 2.0 - fracY * tileSizePx

            for (dy in -3..3) {
                for (dx in -2..2) {
                    val tx = ((centerTileX + dx) % (maxTileIndex + 1) + (maxTileIndex + 1)) % (maxTileIndex + 1)
                    val ty = centerTileY + dy
                    if (ty in 0..maxTileIndex) {
                        val leftPx = (centerTileLeftPx + dx * tileSizePx).roundToInt()
                        val topPx = (centerTileTopPx + dy * tileSizePx).roundToInt()
                        val tileUrl = "https://tile.openstreetmap.org/$zoom/$tx/$ty.png"

                        AsyncImage(
                            model = ImageRequest.Builder(context)
                                .data(tileUrl)
                                .addHeader("User-Agent", "CarvoAndroidApp/2.0 (https://carvo.com)")
                                .crossfade(false)
                                .build(),
                            contentDescription = null,
                            contentScale = ContentScale.FillBounds,
                            modifier = Modifier
                                .wrapContentSize(Alignment.TopStart, unbounded = true)
                                .offset { IntOffset(leftPx, topPx) }
                                .size(tileSizeDp)
                        )
                    }
                }
            }

            // 2. İLAN FİYAT BALONLARI (PİNLER)
            visiblePins.forEach { (pin, sx, sy) ->
                val isSelected = selectedPin?.vehicle?.id == pin.vehicle.id
                val pillBg = if (isSelected) CarvoNavyPrimary else Color.White
                val pillText = if (isSelected) Color.White else CarvoNavyDark
                val badgeBg = if (isSelected) CarvoGoldAccent else Color(0xFFD93025)
                val badgeTint = if (isSelected) CarvoNavyDark else Color.White
                val borderColor = if (isSelected) CarvoGoldAccent else Color(0xFFD0D7E2)

                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = pillBg,
                    border = BorderStroke(if (isSelected) 2.dp else 1.dp, borderColor),
                    shadowElevation = if (isSelected) 8.dp else 4.dp,
                    modifier = Modifier
                        .zIndex(if (isSelected) 10f else 1f)
                        .wrapContentSize(Alignment.TopStart, unbounded = true)
                        .offset { IntOffset(sx - 54, sy - 20) }
                        .clickable {
                            selectedPin = pin
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(start = 5.dp, end = 9.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(badgeBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.DirectionsCar,
                                contentDescription = null,
                                tint = badgeTint,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = formatCompactMapPrice(pin.vehicle.price),
                            color = pillText,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // 3. ÜST YÜZEN ÇUBUK ("←" + "Bu bölgede arayın" + Şehir Filtreleri)
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color.White,
                    shadowElevation = 5.dp,
                    modifier = Modifier
                        .size(42.dp)
                        .clickable { onNavigateBack() }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Geri",
                            tint = CarvoNavyDark,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                // Ekran görüntüsündeki "Q Bu bölgede arayın" yüzen arama hapı
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = Color.White,
                    shadowElevation = 5.dp,
                    border = BorderStroke(1.dp, CarvoBorder.copy(alpha = 0.7f)),
                    modifier = Modifier.clickable {
                        searchAreaNonce++
                        viewModel.fetchVehicles(status = "ACTIVE")
                    }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null,
                            tint = CarvoNavyPrimary,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Bu bölgede arayın (${visiblePins.size})",
                            color = CarvoNavyDark,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Spacer(modifier = Modifier.width(42.dp))
            }

            // Hızlı Şehir Seçim Çipleri
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CITY_PRESETS.forEach { preset ->
                    val isActiveCity = selectedCity == preset.label
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (isActiveCity) CarvoNavyPrimary else Color.White.copy(alpha = 0.95f),
                        border = BorderStroke(
                            1.dp,
                            if (isActiveCity) CarvoGoldAccent else CarvoBorder
                        ),
                        shadowElevation = 3.dp,
                        modifier = Modifier.clickable {
                            selectedCity = preset.label
                            centerLat = preset.lat
                            centerLng = preset.lng
                            zoom = preset.zoom
                            selectedPin = null
                        }
                    ) {
                        Text(
                            text = preset.label,
                            color = if (isActiveCity) Color.White else CarvoNavyDark,
                            fontSize = 12.sp,
                            fontWeight = if (isActiveCity) FontWeight.Bold else FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        // 4. SAĞ ALT HARİTA KONTROLLERİ (Konumuma Git • Yakınlaştır + • Uzaklaştır -)
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(
                    end = 14.dp,
                    bottom = if (selectedPin != null) 204.dp else 22.dp
                ),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color.White,
                shadowElevation = 6.dp,
                border = BorderStroke(1.dp, CarvoBorder.copy(alpha = 0.6f))
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clickable {
                                val gps = getLastKnownDeviceLocation(context)
                                if (gps != null) {
                                    centerLat = gps.first
                                    centerLng = gps.second
                                    zoom = 13
                                    selectedCity = "Konumum"
                                } else {
                                    centerLat = 38.4550
                                    centerLng = 27.2050
                                    zoom = 13
                                    selectedCity = "İzmir"
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.MyLocation,
                            contentDescription = "Konumuma Git",
                            tint = CarvoNavyPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    HorizontalDivider(modifier = Modifier.width(28.dp), color = CarvoDivider)
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clickable { if (zoom < 17) zoom++ },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Yakınlaştır",
                            tint = CarvoNavyDark,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    HorizontalDivider(modifier = Modifier.width(28.dp), color = CarvoDivider)
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clickable { if (zoom > 5) zoom-- },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Remove,
                            contentDescription = "Uzaklaştır",
                            tint = CarvoNavyDark,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        // 5. SEÇİLİ İLAN ÖNİZLEME KARTI (Görsel + Kısa Bilgi + "İlana Git →" Butonu)
        AnimatedVisibility(
            visible = selectedPin != null,
            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 12.dp)
        ) {
            selectedPin?.let { pin ->
                val v = pin.vehicle
                val imageUrl = NetworkConfig.resolveMediaUrl(v.coverImageUrl)
                val locationLabel = listOfNotNull(
                    v.locationCity?.takeIf { it.isNotBlank() },
                    v.locationDistrict?.takeIf { it.isNotBlank() }
                ).joinToString(" / ").ifBlank { "Carvo Showroom" }

                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, CarvoGoldAccent.copy(alpha = 0.5f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // İlan Görseli
                            Box(
                                modifier = Modifier
                                    .size(width = 112.dp, height = 86.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0xFFE9EEF5)),
                                contentAlignment = Alignment.Center
                            ) {
                                if (!imageUrl.isNullOrBlank()) {
                                    AsyncImage(
                                        model = ImageRequest.Builder(context)
                                            .data(imageUrl)
                                            .crossfade(true)
                                            .build(),
                                        contentDescription = "${v.brand} ${v.seriesModel}",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.DirectionsCar,
                                        contentDescription = null,
                                        tint = CarvoNavyPrimary,
                                        modifier = Modifier.size(34.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            // Kısa Bilgiler
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Text(
                                        text = "${v.year} ${v.brand} ${v.seriesModel}",
                                        color = CarvoNavyDark,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Kapat",
                                        tint = CarvoTextSecondary,
                                        modifier = Modifier
                                            .size(20.dp)
                                            .clickable { selectedPin = null }
                                    )
                                }

                                Text(
                                    text = formatFullTryPrice(v.price),
                                    color = CarvoGoldAccent,
                                    fontSize = 15.5.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )

                                Text(
                                    text = "${NumberFormat.getNumberInstance(Locale.forLanguageTag("tr-TR")).format(v.km)} km • ${v.fuelType} • ${v.transmission}",
                                    color = CarvoTextSecondary,
                                    fontSize = 11.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.LocationOn,
                                        contentDescription = null,
                                        tint = CarvoNavyPrimary,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(2.dp))
                                    Text(
                                        text = "$locationLabel • ${v.plate}",
                                        color = CarvoNavyPrimary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        // "İlana Git" Butonu
                        Button(
                            onClick = { onNavigateToVehicleDetail(v.id) },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CarvoNavyPrimary,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(44.dp)
                        ) {
                            Text(
                                text = "İlana Git",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                tint = CarvoGoldAccent,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
