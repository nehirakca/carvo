package com.example.carvo.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.carvo.ui.theme.*
import java.util.Locale
import kotlin.math.*

/**
 * Şehir / ilçe adına göre varsayılan koordinat çözücü (GPS koordinatı yoksa haritanın doğru bölgeyi göstermesi için)
 */
fun resolveVehicleCoordinates(
    lat: Double?,
    lng: Double?,
    city: String?,
    district: String?
): Pair<Double, Double> {
    if (lat != null && lng != null && (lat != 0.0 || lng != 0.0)) {
        return lat to lng
    }
    val key = "${city.orEmpty()} ${district.orEmpty()}".lowercase(Locale.forLanguageTag("tr-TR"))
    return when {
        key.contains("bornova") -> 38.4622 to 27.2165
        key.contains("izmir") -> 38.4237 to 27.1428
        key.contains("kadıköy") || key.contains("kadikoy") -> 40.9909 to 29.0293
        key.contains("beşiktaş") || key.contains("besiktas") -> 41.0422 to 29.0067
        key.contains("ataşehir") || key.contains("atasehir") -> 40.9923 to 29.1244
        key.contains("maslak") || key.contains("sarıyer") || key.contains("sariyer") -> 41.1086 to 29.0201
        key.contains("istanbul") -> 41.0680 to 29.0110
        key.contains("çankaya") || key.contains("cankaya") -> 39.9035 to 32.8597
        key.contains("ankara") -> 39.9334 to 32.8597
        key.contains("kocaeli") || key.contains("izmit") -> 40.7654 to 29.9408
        key.contains("mersin") || key.contains("yenişehir") -> 36.8000 to 34.6050
        key.contains("ordu") || key.contains("altınordu") -> 40.9839 to 37.8764
        key.contains("sinop") -> 42.0231 to 35.1531
        key.contains("bursa") -> 40.1885 to 29.0610
        key.contains("antalya") -> 36.8969 to 30.7133
        key.contains("adana") -> 37.0000 to 35.3213
        key.contains("konya") -> 37.8746 to 32.4932
        else -> 41.1086 to 29.0201 // Carvo Merkez Showroom (Maslak / İstanbul)
    }
}

private data class SlippyTileCoord(
    val tileX: Int,
    val tileY: Int,
    val fracX: Double,
    val fracY: Double
)

private fun latLngToSlippyTile(lat: Double, lng: Double, zoom: Int): SlippyTileCoord {
    val n = (1 shl zoom).toDouble()
    val clampedLat = lat.coerceIn(-85.0511, 85.0511)
    val latRad = Math.toRadians(clampedLat)
    val xExact = (lng + 180.0) / 360.0 * n
    val yExact = (1.0 - ln(tan(latRad) + 1.0 / cos(latRad)) / PI) / 2.0 * n
    val tx = floor(xExact).toInt()
    val ty = floor(yExact).toInt()
    return SlippyTileCoord(
        tileX = tx,
        tileY = ty,
        fracX = xExact - tx,
        fracY = yExact - ty
    )
}

/**
 * API key gerektirmeyen Native Jetpack Compose 3x3 OpenStreetMap (OSM) Konum & Mini Harita Kartı.
 * Her ilanın `latitude` ve `longitude` koordinatını tam merkeze yerleştirir,
 * çevrimdışı/yükleme anında dahi şık vektör yol haritası zemini ve koordinat bilgisini gösterir.
 */
@Composable
fun MiniVehicleMapBox(
    latitude: Double,
    longitude: Double,
    label: String,
    onOpenFullMap: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var zoom by remember(latitude, longitude) { mutableIntStateOf(15) }
    val tileInfo = remember(latitude, longitude, zoom) {
        latLngToSlippyTile(latitude, longitude, zoom)
    }
    val maxTileIndex = (1 shl zoom) - 1
    val tileSizeDp = 256.dp
    val density = LocalDensity.current
    val tileSizePx = with(density) { tileSizeDp.toPx() }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(190.dp),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, CarvoBorder),
        color = Color(0xFFE6EDF5)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(14.dp))
                .clickable { onOpenFullMap() }
        ) {
            val boxWidthPx = with(density) { maxWidth.toPx() }
            val boxHeightPx = with(density) { maxHeight.toPx() }

            // Arka plan zarif ızgara (karolar yüklenirken boş görünmemesi için)
            Canvas(modifier = Modifier.fillMaxSize()) {
                val step = 24.dp.toPx()
                var x = 0f
                while (x < size.width) {
                    drawLine(Color(0xFFD5E0EC), Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
                    x += step
                }
                var y = 0f
                while (y < size.height) {
                    drawLine(Color(0xFFD5E0EC), Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                    y += step
                }
            }

            // 3x3 API key istemeyen OpenStreetMap standart harita karoları
            // wrapContentSize(TopStart, unbounded = true) ile 256dp karoların 190dp kutu yüksekliğine sıkışıp
            // zoom değişiminde koordinat kaydırması kesin olarak engellenir.
            val centerTileLeftPx = boxWidthPx / 2f - (tileInfo.fracX.toFloat() * tileSizePx)
            val centerTileTopPx = boxHeightPx / 2f - (tileInfo.fracY.toFloat() * tileSizePx)

            for (dy in -1..1) {
                for (dx in -1..1) {
                    val tx = ((tileInfo.tileX + dx) % (maxTileIndex + 1) + (maxTileIndex + 1)) % (maxTileIndex + 1)
                    val ty = tileInfo.tileY + dy
                    if (ty !in 0..maxTileIndex) continue

                    val tileUrl = "https://tile.openstreetmap.org/$zoom/$tx/$ty.png"
                    val leftPx = (centerTileLeftPx + dx * tileSizePx).roundToInt()
                    val topPx = (centerTileTopPx + dy * tileSizePx).roundToInt()

                    key(zoom, tx, ty) {
                        val req = remember(tileUrl) {
                            ImageRequest.Builder(context)
                                .data(tileUrl)
                                .addHeader("User-Agent", "CarvoAndroidApp/2.0 (https://carvo.app)")
                                .addHeader("Referer", "https://www.openstreetmap.org/")
                                .crossfade(false)
                                .build()
                        }

                        AsyncImage(
                            model = req,
                            contentDescription = null,
                            contentScale = ContentScale.FillBounds,
                            modifier = Modifier
                                .fillMaxSize()
                                .wrapContentSize(align = Alignment.TopStart, unbounded = true)
                                .offset { IntOffset(leftPx, topPx) }
                                .size(tileSizeDp)
                        )
                    }
                }
            }

            // Tam merkezdeki gerçek GPS koordinat noktasına kilitli Carvo Konum Pini
            Box(
                modifier = Modifier.align(Alignment.Center),
                contentAlignment = Alignment.Center
            ) {
                // Tam (latitude, longitude) merkez noktası
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(CarvoGoldAccent)
                        .border(1.5.dp, CarvoNavyDark, CircleShape)
                )
                // Pin başlığı (alt ucu tam merkez noktasına temas eder)
                Surface(
                    shape = CircleShape,
                    color = CarvoNavyPrimary,
                    border = BorderStroke(2.dp, CarvoGoldAccent),
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .offset(y = (-20).dp)
                        .size(34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.LocationOn,
                            contentDescription = "Araç Konumu",
                            tint = CarvoGoldAccent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // Sol üst: Konum etiketi
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = CarvoNavyDark.copy(alpha = 0.88f),
                border = BorderStroke(0.8.dp, CarvoGoldAccent.copy(alpha = 0.7f)),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(8.dp)
            ) {
                Text(
                    text = label,
                    color = CarvoGoldLight,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }

            // Sağ üst: + / - Yakınlaştırma Kontrolleri
            Column(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color.White.copy(alpha = 0.94f),
                    border = BorderStroke(0.8.dp, CarvoBorder),
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .size(28.dp)
                        .clickable { if (zoom < 18) zoom++ }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Add, contentDescription = "Yakınlaştır", tint = CarvoNavyPrimary, modifier = Modifier.size(16.dp))
                    }
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color.White.copy(alpha = 0.94f),
                    border = BorderStroke(0.8.dp, CarvoBorder),
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .size(28.dp)
                        .clickable { if (zoom > 5) zoom-- }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Remove, contentDescription = "Uzaklaştır", tint = CarvoNavyPrimary, modifier = Modifier.size(16.dp))
                    }
                }
            }

            // Sol alt: Koordinat & OpenStreetMap kaynak rozeti
            Surface(
                shape = RoundedCornerShape(7.dp),
                color = Color.White.copy(alpha = 0.90f),
                border = BorderStroke(0.6.dp, CarvoBorder),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(8.dp)
            ) {
                Text(
                    text = "${String.format(Locale.US, "%.4f, %.4f", latitude, longitude)} • © OSM",
                    color = CarvoNavyDark,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                )
            }

            // Sağ alt: Tam haritada aç kısayolu
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = CarvoNavyPrimary.copy(alpha = 0.94f),
                shadowElevation = 3.dp,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(8.dp)
                    .clickable { onOpenFullMap() }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                        contentDescription = "Haritada Aç",
                        tint = CarvoGoldAccent,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Haritada Aç",
                        color = Color.White,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
