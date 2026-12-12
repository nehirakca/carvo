package com.example.carvo.ui.screens.admin

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

private val IconNavy = Color(0xFF132238)
private val IconGold = Color(0xFFC59B27)

/**
 * 1. Araç Sorgulama: Koyu lacivert araç + sağ altta altın büyüteç
 */
@Composable
fun IconAracSorgulama(modifier: Modifier = Modifier.size(46.dp)) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Icon(
            imageVector = Icons.Default.DirectionsCar,
            contentDescription = null,
            tint = IconNavy,
            modifier = Modifier
                .size(36.dp)
                .align(Alignment.TopStart)
        )
        Box(
            modifier = Modifier
                .size(23.dp)
                .align(Alignment.BottomEnd)
                .clip(CircleShape)
                .background(Color.White),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = null,
                tint = IconGold,
                modifier = Modifier.size(21.dp)
            )
        }
    }
}

/**
 * 2. Araç Değerleme: Solda koyu lacivert araç + sağda altın terazi
 */
@Composable
fun IconAracDegerleme(modifier: Modifier = Modifier.size(54.dp, 42.dp)) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Icon(
            imageVector = Icons.Default.DirectionsCar,
            contentDescription = null,
            tint = IconNavy,
            modifier = Modifier
                .size(28.dp)
                .align(Alignment.BottomStart)
        )
        Icon(
            imageVector = Icons.Default.Balance,
            contentDescription = null,
            tint = IconGold,
            modifier = Modifier
                .size(34.dp)
                .align(Alignment.TopEnd)
        )
    }
}

/**
 * 3. İlan Gir: Lacivert çerçeveli belge + sağ altta dolu altın daire içinde beyaz +
 */
@Composable
fun IconIlanGir(modifier: Modifier = Modifier.size(44.dp)) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(
            modifier = Modifier
                .size(34.dp)
                .align(Alignment.TopStart)
        ) {
            val w = size.width
            val h = size.height
            val docPath = Path().apply {
                moveTo(w * 0.12f, h * 0.08f)
                lineTo(w * 0.68f, h * 0.08f)
                lineTo(w * 0.88f, h * 0.28f)
                lineTo(w * 0.88f, h * 0.92f)
                lineTo(w * 0.12f, h * 0.92f)
                close()
            }
            drawPath(docPath, color = IconNavy, style = Stroke(width = 2.4.dp.toPx(), join = StrokeJoin.Round))
            drawLine(IconNavy, Offset(w * 0.28f, h * 0.36f), Offset(w * 0.66f, h * 0.36f), strokeWidth = 2.2.dp.toPx(), cap = StrokeCap.Round)
            drawLine(IconNavy, Offset(w * 0.28f, h * 0.54f), Offset(w * 0.66f, h * 0.54f), strokeWidth = 2.2.dp.toPx(), cap = StrokeCap.Round)
            drawLine(IconNavy, Offset(w * 0.28f, h * 0.72f), Offset(w * 0.48f, h * 0.72f), strokeWidth = 2.2.dp.toPx(), cap = StrokeCap.Round)
        }
        Box(
            modifier = Modifier
                .size(22.dp)
                .align(Alignment.BottomEnd)
                .clip(CircleShape)
                .background(Color.White)
                .padding(1.5.dp)
                .clip(CircleShape)
                .background(IconGold),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(15.dp)
            )
        }
    }
}

/**
 * 4. Piyasa Analizi: Yükselen lacivert çubuklar + üstte altın yükselen ok + sağ altta araç
 */
@Composable
fun IconPiyasaAnalizi(modifier: Modifier = Modifier.size(48.dp, 44.dp)) {
    Box(modifier = modifier) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            // 3 lacivert çubuk
            drawRoundRect(IconNavy, Offset(w * 0.08f, h * 0.62f), Size(w * 0.14f, h * 0.30f), CornerRadius(3f, 3f))
            drawRoundRect(IconNavy, Offset(w * 0.28f, h * 0.46f), Size(w * 0.14f, h * 0.46f), CornerRadius(3f, 3f))
            drawRoundRect(IconNavy, Offset(w * 0.48f, h * 0.36f), Size(w * 0.14f, h * 0.56f), CornerRadius(3f, 3f))
            // Üstte altın yükselen trend oku
            val arrowPath = Path().apply {
                moveTo(w * 0.08f, h * 0.44f)
                lineTo(w * 0.34f, h * 0.24f)
                lineTo(w * 0.48f, h * 0.32f)
                lineTo(w * 0.76f, h * 0.08f)
            }
            drawPath(arrowPath, color = IconGold, style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
            // Ok ucu
            drawLine(IconGold, Offset(w * 0.76f, h * 0.08f), Offset(w * 0.62f, h * 0.08f), strokeWidth = 2.6.dp.toPx(), cap = StrokeCap.Round)
            drawLine(IconGold, Offset(w * 0.76f, h * 0.08f), Offset(w * 0.76f, h * 0.22f), strokeWidth = 2.6.dp.toPx(), cap = StrokeCap.Round)
        }
        Box(
            modifier = Modifier
                .size(24.dp)
                .align(Alignment.BottomEnd)
                .clip(CircleShape)
                .background(Color.White),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.DirectionsCar,
                contentDescription = null,
                tint = IconNavy,
                modifier = Modifier.size(21.dp)
            )
        }
    }
}

/**
 * 5. Müşterilerim: Önde beyaz/çizgili kişi + arkada dolu koyu lacivert kişi
 */
@Composable
fun IconMusterilerim(modifier: Modifier = Modifier.size(48.dp, 42.dp)) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Icon(
            imageVector = Icons.Default.Person,
            contentDescription = null,
            tint = IconNavy,
            modifier = Modifier
                .size(34.dp)
                .align(Alignment.CenterEnd)
        )
        Box(
            modifier = Modifier
                .size(34.dp)
                .align(Alignment.CenterStart)
                .clip(CircleShape)
                .background(Color.White),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.PersonOutline,
                contentDescription = null,
                tint = IconNavy,
                modifier = Modifier.size(34.dp)
            )
        }
    }
}

/**
 * 6. Gelen Randevular: Lacivert takvim + sağ altta altın saat rozeti
 */
@Composable
fun IconGelenRandevular(modifier: Modifier = Modifier.size(44.dp)) {
    Box(modifier = modifier) {
        Icon(
            imageVector = Icons.Default.CalendarMonth,
            contentDescription = null,
            tint = IconNavy,
            modifier = Modifier
                .size(36.dp)
                .align(Alignment.TopStart)
        )
        Box(
            modifier = Modifier
                .size(22.dp)
                .align(Alignment.BottomEnd)
                .clip(CircleShape)
                .background(Color.White)
                .padding(1.5.dp)
                .clip(CircleShape)
                .background(IconGold),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Schedule,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}

/**
 * 7. Satış Analizi: Lacivert 3/4 pasta + üst sağ altın dilim + sağ altta araç
 */
@Composable
fun IconSatisAnalizi(modifier: Modifier = Modifier.size(46.dp, 44.dp)) {
    Box(modifier = modifier) {
        Canvas(
            modifier = Modifier
                .size(38.dp)
                .align(Alignment.TopStart)
        ) {
            // 3/4 Lacivert daire
            drawArc(
                color = IconNavy,
                startAngle = 0f,
                sweepAngle = 270f,
                useCenter = true,
                topLeft = Offset(2.dp.toPx(), 4.dp.toPx()),
                size = Size(size.width - 6.dp.toPx(), size.height - 6.dp.toPx())
            )
            // Üst sağ altın dilim (hafif ayrık)
            drawArc(
                color = IconGold,
                startAngle = -90f,
                sweepAngle = 90f,
                useCenter = true,
                topLeft = Offset(5.dp.toPx(), 1.dp.toPx()),
                size = Size(size.width - 6.dp.toPx(), size.height - 6.dp.toPx())
            )
        }
        Box(
            modifier = Modifier
                .size(23.dp)
                .align(Alignment.BottomEnd)
                .clip(CircleShape)
                .background(Color.White),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.DirectionsCar,
                contentDescription = null,
                tint = IconNavy,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

/**
 * 8. Araç Portföyüm: Lacivert klasör + sağ altta araç silueti
 */
@Composable
fun IconAracPortfoyum(modifier: Modifier = Modifier.size(48.dp, 44.dp)) {
    Box(modifier = modifier) {
        Icon(
            imageVector = Icons.Default.Folder,
            contentDescription = null,
            tint = IconNavy,
            modifier = Modifier
                .size(38.dp)
                .align(Alignment.TopStart)
        )
        Box(
            modifier = Modifier
                .size(24.dp)
                .align(Alignment.BottomEnd)
                .clip(CircleShape)
                .background(Color.White),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.DirectionsCar,
                contentDescription = null,
                tint = IconNavy,
                modifier = Modifier.size(21.dp)
            )
        }
    }
}

/**
 * 9. Sözleşme Hazırla: Lacivert belge + sağ altta kalem
 */
@Composable
fun IconSozlesmeHazirla(modifier: Modifier = Modifier.size(44.dp)) {
    Box(modifier = modifier) {
        Canvas(
            modifier = Modifier
                .size(34.dp)
                .align(Alignment.TopStart)
        ) {
            val w = size.width
            val h = size.height
            drawRoundRect(
                color = IconNavy,
                topLeft = Offset(w * 0.1f, h * 0.08f),
                size = Size(w * 0.78f, h * 0.84f),
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                style = Stroke(width = 2.3.dp.toPx())
            )
            drawLine(IconNavy, Offset(w * 0.26f, h * 0.34f), Offset(w * 0.70f, h * 0.34f), strokeWidth = 2.2.dp.toPx(), cap = StrokeCap.Round)
            drawLine(IconNavy, Offset(w * 0.26f, h * 0.52f), Offset(w * 0.66f, h * 0.52f), strokeWidth = 2.2.dp.toPx(), cap = StrokeCap.Round)
            drawLine(IconNavy, Offset(w * 0.26f, h * 0.70f), Offset(w * 0.50f, h * 0.70f), strokeWidth = 2.2.dp.toPx(), cap = StrokeCap.Round)
        }
        Box(
            modifier = Modifier
                .size(22.dp)
                .align(Alignment.BottomEnd)
                .clip(CircleShape)
                .background(Color.White),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Edit,
                contentDescription = null,
                tint = IconNavy,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

/**
 * 10. Arşiv: Koyu lacivert arşiv kutusu + ortada altın tutamaç yuvası
 */
@Composable
fun IconArsiv(modifier: Modifier = Modifier.size(44.dp)) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        // Üst kapak
        drawRoundRect(
            color = IconNavy,
            topLeft = Offset(w * 0.08f, h * 0.12f),
            size = Size(w * 0.84f, h * 0.22f),
            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
        )
        // Alt gövde
        drawRoundRect(
            color = IconNavy,
            topLeft = Offset(w * 0.14f, h * 0.39f),
            size = Size(w * 0.72f, h * 0.50f),
            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
        )
        // Ortada altın tutamaç yuvası
        drawRoundRect(
            color = IconGold,
            topLeft = Offset(w * 0.36f, h * 0.52f),
            size = Size(w * 0.28f, h * 0.13f),
            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
        )
    }
}
