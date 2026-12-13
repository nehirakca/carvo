package com.example.carvo.ui.screens.consultant

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.carvo.ui.theme.CarvoCardSurface
import com.example.carvo.ui.theme.CarvoGoldAccent
import com.example.carvo.ui.theme.CarvoNavyDark
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// ============================================================================
// ALT GEZİNME ÇUBUĞU (BOTTOM BAR) İKONLARI — Görsel Mockup ile Birebir Uyumlu
// ============================================================================

@Composable
internal fun NavHomeIcon(selected: Boolean, tint: Color) {
    Canvas(modifier = Modifier.size(23.dp)) {
        val w = size.width
        val h = size.height
        val housePath = Path().apply {
            moveTo(w * 0.50f, h * 0.10f)
            lineTo(w * 0.90f, h * 0.46f)
            lineTo(w * 0.80f, h * 0.46f)
            lineTo(w * 0.80f, h * 0.88f)
            lineTo(w * 0.58f, h * 0.88f)
            lineTo(w * 0.58f, h * 0.63f)
            lineTo(w * 0.42f, h * 0.63f)
            lineTo(w * 0.42f, h * 0.88f)
            lineTo(w * 0.20f, h * 0.88f)
            lineTo(w * 0.20f, h * 0.46f)
            lineTo(w * 0.10f, h * 0.46f)
            close()
        }
        if (selected) {
            drawPath(path = housePath, color = tint)
        } else {
            drawPath(
                path = housePath,
                color = tint,
                style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }
    }
}

@Composable
internal fun NavFavoritesStarIcon(selected: Boolean, tint: Color) {
    Canvas(modifier = Modifier.size(23.dp)) {
        val cx = size.width / 2f
        val cy = size.height * 0.52f
        val outerR = size.minDimension * 0.44f
        val innerR = outerR * 0.44f
        val starPath = Path()
        for (i in 0 until 10) {
            val angle = (-90.0 + i * 36.0) * PI / 180.0
            val r = if (i % 2 == 0) outerR else innerR
            val x = cx + (r * cos(angle)).toFloat()
            val y = cy + (r * sin(angle)).toFloat()
            if (i == 0) starPath.moveTo(x, y) else starPath.lineTo(x, y)
        }
        starPath.close()

        if (selected) {
            drawPath(path = starPath, color = tint)
        } else {
            drawPath(
                path = starPath,
                color = tint,
                style = Stroke(width = 1.5.dp.toPx(), join = StrokeJoin.Round)
            )
        }
    }
}

@Composable
internal fun NavReportsChartIcon(selected: Boolean, tint: Color) {
    Canvas(modifier = Modifier.size(23.dp)) {
        val w = size.width
        val h = size.height
        val sw = if (selected) 1.9.dp.toPx() else 1.45.dp.toPx()

        // L ekseni
        val axis = Path().apply {
            moveTo(w * 0.14f, h * 0.14f)
            lineTo(w * 0.14f, h * 0.86f)
            lineTo(w * 0.88f, h * 0.86f)
        }
        drawPath(axis, color = tint, style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round))

        // 3 küçük dikey çubuk
        drawLine(tint, Offset(w * 0.34f, h * 0.84f), Offset(w * 0.34f, h * 0.64f), strokeWidth = sw, cap = StrokeCap.Round)
        drawLine(tint, Offset(w * 0.54f, h * 0.84f), Offset(w * 0.54f, h * 0.54f), strokeWidth = sw, cap = StrokeCap.Round)
        drawLine(tint, Offset(w * 0.74f, h * 0.84f), Offset(w * 0.74f, h * 0.42f), strokeWidth = sw, cap = StrokeCap.Round)

        // Üst yükselen zikzak trend çizgisi
        val trend = Path().apply {
            moveTo(w * 0.28f, h * 0.48f)
            lineTo(w * 0.46f, h * 0.32f)
            lineTo(w * 0.60f, h * 0.40f)
            lineTo(w * 0.82f, h * 0.18f)
        }
        drawPath(trend, color = tint, style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
internal fun NavNotificationsBellIcon(selected: Boolean, tint: Color) {
    Canvas(modifier = Modifier.size(23.dp)) {
        val w = size.width
        val h = size.height
        val sw = 1.55.dp.toPx()

        val bell = Path().apply {
            moveTo(w * 0.50f, h * 0.14f)
            cubicTo(w * 0.28f, h * 0.14f, w * 0.24f, h * 0.34f, w * 0.24f, h * 0.54f)
            lineTo(w * 0.16f, h * 0.72f)
            lineTo(w * 0.84f, h * 0.72f)
            lineTo(w * 0.76f, h * 0.54f)
            cubicTo(w * 0.76f, h * 0.34f, w * 0.72f, h * 0.14f, w * 0.50f, h * 0.14f)
            close()
        }
        if (selected) {
            drawPath(bell, color = tint)
        } else {
            drawPath(bell, color = tint, style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
        // Alt tokmak yayı
        drawArc(
            color = tint,
            startAngle = 15f,
            sweepAngle = 150f,
            useCenter = false,
            topLeft = Offset(w * 0.38f, h * 0.70f),
            size = Size(w * 0.24f, h * 0.18f),
            style = Stroke(width = sw, cap = StrokeCap.Round)
        )
    }
}

@Composable
internal fun NavProfileUserIcon(selected: Boolean, tint: Color) {
    Canvas(modifier = Modifier.size(23.dp)) {
        val w = size.width
        val h = size.height
        val sw = 1.55.dp.toPx()

        if (selected) {
            drawCircle(color = tint, radius = w * 0.18f, center = Offset(w * 0.50f, h * 0.31f))
            val body = Path().apply {
                moveTo(w * 0.18f, h * 0.86f)
                cubicTo(w * 0.18f, h * 0.58f, w * 0.82f, h * 0.58f, w * 0.82f, h * 0.86f)
                close()
            }
            drawPath(body, color = tint)
        } else {
            drawCircle(
                color = tint,
                radius = w * 0.18f,
                center = Offset(w * 0.50f, h * 0.31f),
                style = Stroke(width = sw)
            )
            val shoulders = Path().apply {
                moveTo(w * 0.18f, h * 0.86f)
                cubicTo(w * 0.18f, h * 0.58f, w * 0.82f, h * 0.58f, w * 0.82f, h * 0.86f)
            }
            drawPath(shoulders, color = tint, style = Stroke(width = sw, cap = StrokeCap.Round))
        }
    }
}

@Composable
internal fun NavMessagesChatIcon(selected: Boolean, tint: Color) {
    Canvas(modifier = Modifier.size(21.dp)) {
        val w = size.width
        val h = size.height
        val sw = 1.55.dp.toPx()
        val bubble = Path().apply {
            moveTo(w * 0.14f, h * 0.24f)
            quadraticTo(w * 0.14f, h * 0.14f, w * 0.24f, h * 0.14f)
            lineTo(w * 0.76f, h * 0.14f)
            quadraticTo(w * 0.86f, h * 0.14f, w * 0.86f, h * 0.24f)
            lineTo(w * 0.86f, h * 0.62f)
            quadraticTo(w * 0.86f, h * 0.72f, w * 0.76f, h * 0.72f)
            lineTo(w * 0.42f, h * 0.72f)
            lineTo(w * 0.20f, h * 0.88f)
            lineTo(w * 0.24f, h * 0.72f)
            quadraticTo(w * 0.14f, h * 0.72f, w * 0.14f, h * 0.62f)
            close()
        }
        if (selected) {
            drawPath(bubble, color = tint)
            val dotR = 1.4.dp.toPx()
            drawCircle(CarvoNavyDark, dotR, Offset(w * 0.36f, h * 0.43f))
            drawCircle(CarvoNavyDark, dotR, Offset(w * 0.50f, h * 0.43f))
            drawCircle(CarvoNavyDark, dotR, Offset(w * 0.64f, h * 0.43f))
        } else {
            drawPath(bubble, color = tint, style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
            val dotR = 1.3.dp.toPx()
            drawCircle(tint, dotR, Offset(w * 0.36f, h * 0.43f))
            drawCircle(tint, dotR, Offset(w * 0.50f, h * 0.43f))
            drawCircle(tint, dotR, Offset(w * 0.64f, h * 0.43f))
        }
    }
}

@Composable
internal fun NavPortfolioCarIcon(selected: Boolean, tint: Color) {
    Canvas(modifier = Modifier.size(23.dp)) {
        val w = size.width
        val h = size.height
        val sw = 1.55.dp.toPx()

        val body = Path().apply {
            moveTo(w * 0.24f, h * 0.22f)
            lineTo(w * 0.76f, h * 0.22f)
            lineTo(w * 0.86f, h * 0.48f)
            lineTo(w * 0.92f, h * 0.54f)
            lineTo(w * 0.92f, h * 0.76f)
            lineTo(w * 0.08f, h * 0.76f)
            lineTo(w * 0.08f, h * 0.54f)
            lineTo(w * 0.14f, h * 0.48f)
            close()
        }

        if (selected) {
            drawPath(body, color = tint)
            // Tekerlekler
            drawRoundRect(tint, Offset(w * 0.14f, h * 0.74f), Size(w * 0.16f, h * 0.14f), CornerRadius(2.dp.toPx(), 2.dp.toPx()))
            drawRoundRect(tint, Offset(w * 0.70f, h * 0.74f), Size(w * 0.16f, h * 0.14f), CornerRadius(2.dp.toPx(), 2.dp.toPx()))
            // Ön cam kesimi (lacivert)
            val glass = Path().apply {
                moveTo(w * 0.28f, h * 0.29f)
                lineTo(w * 0.72f, h * 0.29f)
                lineTo(w * 0.78f, h * 0.47f)
                lineTo(w * 0.22f, h * 0.47f)
                close()
            }
            drawPath(glass, color = CarvoNavyDark)
            // Farlar
            drawCircle(CarvoNavyDark, radius = 1.6.dp.toPx(), center = Offset(w * 0.24f, h * 0.62f))
            drawCircle(CarvoNavyDark, radius = 1.6.dp.toPx(), center = Offset(w * 0.76f, h * 0.62f))
        } else {
            drawPath(body, color = tint, style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawLine(tint, Offset(w * 0.15f, h * 0.48f), Offset(w * 0.85f, h * 0.48f), strokeWidth = sw)
            drawLine(tint, Offset(w * 0.20f, h * 0.76f), Offset(w * 0.20f, h * 0.86f), strokeWidth = sw * 1.4f, cap = StrokeCap.Round)
            drawLine(tint, Offset(w * 0.80f, h * 0.76f), Offset(w * 0.80f, h * 0.86f), strokeWidth = sw * 1.4f, cap = StrokeCap.Round)
            drawCircle(tint, radius = 1.3.dp.toPx(), center = Offset(w * 0.25f, h * 0.62f))
            drawCircle(tint, radius = 1.3.dp.toPx(), center = Offset(w * 0.75f, h * 0.62f))
        }
    }
}

// ============================================================================
// ORTAK ARAÇ ÇİZİM YARDIMCILARI (Önden Görünüm & Yandan Görünüm)
// ============================================================================

private fun DrawScope.drawFrontCar(
    left: Float,
    top: Float,
    width: Float,
    height: Float,
    color: Color = CarvoNavyDark,
    haloColor: Color? = null
) {
    val body = Path().apply {
        // Tavan + cam + gövde
        moveTo(left + width * 0.20f, top + height * 0.08f)
        lineTo(left + width * 0.80f, top + height * 0.08f)
        lineTo(left + width * 0.90f, top + height * 0.42f)
        lineTo(left + width * 0.98f, top + height * 0.50f)
        lineTo(left + width * 0.98f, top + height * 0.82f)
        lineTo(left + width * 0.02f, top + height * 0.82f)
        lineTo(left + width * 0.02f, top + height * 0.50f)
        lineTo(left + width * 0.10f, top + height * 0.42f)
        close()
    }

    if (haloColor != null) {
        drawPath(body, color = haloColor, style = Stroke(width = 4.2.dp.toPx(), join = StrokeJoin.Round))
        drawRoundRect(
            color = haloColor,
            topLeft = Offset(left + width * 0.05f, top + height * 0.74f),
            size = Size(width * 0.22f, height * 0.26f),
            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
        )
        drawRoundRect(
            color = haloColor,
            topLeft = Offset(left + width * 0.73f, top + height * 0.74f),
            size = Size(width * 0.22f, height * 0.26f),
            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
        )
    }

    // Tekerlekler
    drawRoundRect(
        color = color,
        topLeft = Offset(left + width * 0.08f, top + height * 0.76f),
        size = Size(width * 0.17f, height * 0.22f),
        cornerRadius = CornerRadius(2.5.dp.toPx(), 2.5.dp.toPx())
    )
    drawRoundRect(
        color = color,
        topLeft = Offset(left + width * 0.75f, top + height * 0.76f),
        size = Size(width * 0.17f, height * 0.22f),
        cornerRadius = CornerRadius(2.5.dp.toPx(), 2.5.dp.toPx())
    )

    // Gövde
    drawPath(body, color = color)

    // Ön cam boşluğu (beyaz)
    val windshield = Path().apply {
        moveTo(left + width * 0.24f, top + height * 0.17f)
        lineTo(left + width * 0.76f, top + height * 0.17f)
        lineTo(left + width * 0.83f, top + height * 0.42f)
        lineTo(left + width * 0.17f, top + height * 0.42f)
        close()
    }
    drawPath(windshield, color = CarvoCardSurface)

    // Farlar (beyaz)
    drawOval(
        color = CarvoCardSurface,
        topLeft = Offset(left + width * 0.11f, top + height * 0.55f),
        size = Size(width * 0.17f, height * 0.11f)
    )
    drawOval(
        color = CarvoCardSurface,
        topLeft = Offset(left + width * 0.72f, top + height * 0.55f),
        size = Size(width * 0.17f, height * 0.11f)
    )
    // Ön panjur çizgisi
    drawRoundRect(
        color = CarvoCardSurface,
        topLeft = Offset(left + width * 0.36f, top + height * 0.62f),
        size = Size(width * 0.28f, height * 0.07f),
        cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
    )
}

private fun DrawScope.drawSideCar(
    left: Float,
    top: Float,
    width: Float,
    height: Float,
    color: Color = CarvoNavyDark,
    haloColor: Color = CarvoCardSurface
) {
    val carPath = Path().apply {
        moveTo(left + width * 0.04f, top + height * 0.74f)
        lineTo(left + width * 0.06f, top + height * 0.46f)
        lineTo(left + width * 0.22f, top + height * 0.38f)
        lineTo(left + width * 0.36f, top + height * 0.12f)
        lineTo(left + width * 0.68f, top + height * 0.12f)
        lineTo(left + width * 0.84f, top + height * 0.40f)
        lineTo(left + width * 0.96f, top + height * 0.48f)
        lineTo(left + width * 0.96f, top + height * 0.74f)
        close()
    }

    drawPath(carPath, color = haloColor, style = Stroke(width = 4.2.dp.toPx(), join = StrokeJoin.Round))
    drawPath(carPath, color = color)

    // Yan pencere boşluğu
    val window = Path().apply {
        moveTo(left + width * 0.38f, top + height * 0.20f)
        lineTo(left + width * 0.65f, top + height * 0.20f)
        lineTo(left + width * 0.76f, top + height * 0.40f)
        lineTo(left + width * 0.28f, top + height * 0.40f)
        close()
    }
    drawPath(window, color = haloColor)

    // Tekerlekler (beyaz halka + lacivert merkez)
    val wheelR = height * 0.19f
    val leftWheel = Offset(left + width * 0.24f, top + height * 0.76f)
    val rightWheel = Offset(left + width * 0.78f, top + height * 0.76f)
    drawCircle(color = haloColor, radius = wheelR + 1.5.dp.toPx(), center = leftWheel)
    drawCircle(color = color, radius = wheelR, center = leftWheel)
    drawCircle(color = haloColor, radius = wheelR * 0.42f, center = leftWheel)

    drawCircle(color = haloColor, radius = wheelR + 1.5.dp.toPx(), center = rightWheel)
    drawCircle(color = color, radius = wheelR, center = rightWheel)
    drawCircle(color = haloColor, radius = wheelR * 0.42f, center = rightWheel)
}

// ============================================================================
// ANA SAYFA 11 ÖZEL MODÜL İKONU — Görsel Mockup ile Birebir Uyumlu
// ============================================================================

/** 1. Araç Sorgulama: Önden lacivert araba + sağ altta büyük altın büyüteç */
@Composable
internal fun VehicleLookupMockupIcon() {
    Canvas(modifier = Modifier.size(width = 56.dp, height = 44.dp)) {
        val w = size.width
        val h = size.height
        drawFrontCar(left = w * 0.04f, top = h * 0.06f, width = w * 0.74f, height = h * 0.72f)

        val lensCenter = Offset(w * 0.66f, h * 0.56f)
        val lensR = h * 0.27f
        // Beyaz maske + altın halka + altın sap
        drawCircle(color = CarvoCardSurface, radius = lensR + 3.dp.toPx(), center = lensCenter)
        drawLine(
            color = CarvoGoldAccent,
            start = Offset(lensCenter.x + lensR * 0.68f, lensCenter.y + lensR * 0.68f),
            end = Offset(w * 0.92f, h * 0.94f),
            strokeWidth = 4.2.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawCircle(
            color = CarvoGoldAccent,
            radius = lensR,
            center = lensCenter,
            style = Stroke(width = 3.2.dp.toPx())
        )
    }
}

/** 2. Araç Değerleme: Solda önden lacivert araba + sağda altın adalet terazisi */
@Composable
internal fun ValuationMockupIcon() {
    Canvas(modifier = Modifier.size(width = 66.dp, height = 44.dp)) {
        val w = size.width
        val h = size.height
        drawFrontCar(left = w * 0.02f, top = h * 0.34f, width = w * 0.44f, height = h * 0.56f)

        // Altın terazi (sağda)
        val pillarX = w * 0.70f
        val sw = 2.6.dp.toPx()
        // Taban
        drawRoundRect(
            color = CarvoGoldAccent,
            topLeft = Offset(pillarX - w * 0.14f, h * 0.84f),
            size = Size(w * 0.28f, h * 0.10f),
            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
        )
        // Dikey direk
        drawLine(
            color = CarvoGoldAccent,
            start = Offset(pillarX, h * 0.16f),
            end = Offset(pillarX, h * 0.85f),
            strokeWidth = sw,
            cap = StrokeCap.Round
        )
        // Eğimli terazi kolu (sol biraz aşağı, sağ yukarı)
        val leftTip = Offset(w * 0.46f, h * 0.28f)
        val rightTip = Offset(w * 0.92f, h * 0.14f)
        drawLine(CarvoGoldAccent, leftTip, rightTip, strokeWidth = sw, cap = StrokeCap.Round)

        // Sol kefe ipleri + kefe
        val leftPanY = h * 0.58f
        drawLine(CarvoGoldAccent, leftTip, Offset(leftTip.x - w * 0.07f, leftPanY), strokeWidth = 1.6.dp.toPx())
        drawLine(CarvoGoldAccent, leftTip, Offset(leftTip.x + w * 0.07f, leftPanY), strokeWidth = 1.6.dp.toPx())
        drawArc(
            color = CarvoGoldAccent,
            startAngle = 0f,
            sweepAngle = 180f,
            useCenter = true,
            topLeft = Offset(leftTip.x - w * 0.09f, leftPanY - h * 0.08f),
            size = Size(w * 0.18f, h * 0.18f)
        )

        // Sağ kefe ipleri + kefe
        val rightPanY = h * 0.46f
        drawLine(CarvoGoldAccent, rightTip, Offset(rightTip.x - w * 0.07f, rightPanY), strokeWidth = 1.6.dp.toPx())
        drawLine(CarvoGoldAccent, rightTip, Offset(rightTip.x + w * 0.07f, rightPanY), strokeWidth = 1.6.dp.toPx())
        drawArc(
            color = CarvoGoldAccent,
            startAngle = 0f,
            sweepAngle = 180f,
            useCenter = true,
            topLeft = Offset(rightTip.x - w * 0.09f, rightPanY - h * 0.08f),
            size = Size(w * 0.18f, h * 0.18f)
        )
    }
}

/** 3. İlan Gir: Lacivert kıvrık köşeli belge + sağ altta altın + dairesi */
@Composable
internal fun AddListingMockupIcon() {
    Canvas(modifier = Modifier.size(width = 48.dp, height = 44.dp)) {
        val w = size.width
        val h = size.height
        val sw = 2.4.dp.toPx()

        val docPath = Path().apply {
            moveTo(w * 0.14f, h * 0.08f)
            lineTo(w * 0.62f, h * 0.08f)
            lineTo(w * 0.78f, h * 0.24f)
            lineTo(w * 0.78f, h * 0.86f)
            lineTo(w * 0.14f, h * 0.86f)
            close()
        }
        drawPath(docPath, color = CarvoNavyDark, style = Stroke(width = sw, join = StrokeJoin.Round))
        // Kıvrık köşe
        val fold = Path().apply {
            moveTo(w * 0.60f, h * 0.08f)
            lineTo(w * 0.60f, h * 0.25f)
            lineTo(w * 0.78f, h * 0.25f)
        }
        drawPath(fold, color = CarvoNavyDark, style = Stroke(width = sw * 0.85f, join = StrokeJoin.Round))

        // Satırlar
        drawLine(CarvoNavyDark, Offset(w * 0.26f, h * 0.36f), Offset(w * 0.56f, h * 0.36f), strokeWidth = sw, cap = StrokeCap.Round)
        drawLine(CarvoNavyDark, Offset(w * 0.26f, h * 0.52f), Offset(w * 0.64f, h * 0.52f), strokeWidth = sw, cap = StrokeCap.Round)
        drawLine(CarvoNavyDark, Offset(w * 0.26f, h * 0.68f), Offset(w * 0.48f, h * 0.68f), strokeWidth = sw, cap = StrokeCap.Round)

        // Altın daire içinde +
        val cx = w * 0.74f
        val cy = h * 0.72f
        val r = h * 0.24f
        drawCircle(color = CarvoCardSurface, radius = r + 2.5.dp.toPx(), center = Offset(cx, cy))
        drawCircle(color = CarvoGoldAccent, radius = r, center = Offset(cx, cy))
        val plusHalf = r * 0.46f
        drawLine(Color.White, Offset(cx - plusHalf, cy), Offset(cx + plusHalf, cy), strokeWidth = 2.2.dp.toPx(), cap = StrokeCap.Round)
        drawLine(Color.White, Offset(cx, cy - plusHalf), Offset(cx, cy + plusHalf), strokeWidth = 2.2.dp.toPx(), cap = StrokeCap.Round)
    }
}

/** 4. Taşıt Kredisi Hesapla: Klasik lacivert banka + altın % + sağ altta küçük araba */
@Composable
internal fun LoanCalculatorMockupIcon() {
    Canvas(modifier = Modifier.size(width = 62.dp, height = 44.dp)) {
        val w = size.width
        val h = size.height

        // Üçgen banka çatısı
        val roof = Path().apply {
            moveTo(w * 0.06f, h * 0.34f)
            lineTo(w * 0.38f, h * 0.06f)
            lineTo(w * 0.70f, h * 0.34f)
            close()
        }
        drawPath(roof, color = CarvoNavyDark)
        // Çatı altı şerit
        drawRect(CarvoNavyDark, topLeft = Offset(w * 0.08f, h * 0.37f), size = Size(w * 0.60f, h * 0.06f))

        // 3 Banka sütunu
        val colW = w * 0.08f
        listOf(0.14f, 0.34f, 0.54f).forEach { xRatio ->
            drawRect(CarvoNavyDark, topLeft = Offset(w * xRatio, h * 0.45f), size = Size(colW, h * 0.34f))
        }
        // Banka tabanı
        drawRect(CarvoNavyDark, topLeft = Offset(w * 0.06f, h * 0.81f), size = Size(w * 0.64f, h * 0.09f))

        // Altın % işareti (sağ orta)
        val pctLeft = w * 0.50f
        val pctTop = h * 0.42f
        val pctR = 3.2.dp.toPx()
        // Beyaz halo arkaplan
        drawCircle(CarvoCardSurface, radius = pctR + 2.5.dp.toPx(), center = Offset(pctLeft + w * 0.05f, pctTop + h * 0.08f))
        drawLine(
            color = CarvoCardSurface,
            start = Offset(pctLeft + w * 0.18f, pctTop),
            end = Offset(pctLeft + w * 0.02f, pctTop + h * 0.36f),
            strokeWidth = 5.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawLine(
            color = CarvoGoldAccent,
            start = Offset(pctLeft + w * 0.18f, pctTop),
            end = Offset(pctLeft + w * 0.02f, pctTop + h * 0.36f),
            strokeWidth = 2.6.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawCircle(
            color = CarvoGoldAccent,
            radius = pctR,
            center = Offset(pctLeft + w * 0.05f, pctTop + h * 0.08f),
            style = Stroke(width = 2.dp.toPx())
        )
        drawCircle(
            color = CarvoGoldAccent,
            radius = pctR,
            center = Offset(pctLeft + w * 0.16f, pctTop + h * 0.30f),
            style = Stroke(width = 2.dp.toPx())
        )

        // Sağ altta önden küçük lacivert araba
        drawFrontCar(
            left = w * 0.62f,
            top = h * 0.56f,
            width = w * 0.35f,
            height = h * 0.38f,
            color = CarvoNavyDark,
            haloColor = CarvoCardSurface
        )
    }
}

/** 5. Piyasa Analizi: 4 yükselen LACİVERT sütun + üstte ALTIN zikzak ok + önde lacivert araba */
@Composable
internal fun MarketAnalysisMockupIcon() {
    Canvas(modifier = Modifier.size(width = 58.dp, height = 44.dp)) {
        val w = size.width
        val h = size.height

        // 4 yükselen lacivert sütun
        val barW = w * 0.11f
        val bars = listOf(
            0.10f to 0.30f,
            0.26f to 0.42f,
            0.42f to 0.52f,
            0.58f to 0.66f
        )
        bars.forEach { (xRatio, hRatio) ->
            val bh = h * hRatio
            drawRoundRect(
                color = CarvoNavyDark,
                topLeft = Offset(w * xRatio, h * 0.88f - bh),
                size = Size(barW, bh),
                cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
            )
        }

        // Üstte altın zikzak yükselen trend oku
        val arrowPath = Path().apply {
            moveTo(w * 0.08f, h * 0.52f)
            lineTo(w * 0.32f, h * 0.28f)
            lineTo(w * 0.44f, h * 0.38f)
            lineTo(w * 0.68f, h * 0.10f)
        }
        drawPath(
            path = arrowPath,
            color = CarvoGoldAccent,
            style = Stroke(width = 2.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        // Ok ucu
        val head = Path().apply {
            moveTo(w * 0.55f, h * 0.10f)
            lineTo(w * 0.69f, h * 0.09f)
            lineTo(w * 0.68f, h * 0.23f)
        }
        drawPath(
            path = head,
            color = CarvoGoldAccent,
            style = Stroke(width = 2.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        // Sağ altta önden lacivert araba
        drawFrontCar(
            left = w * 0.44f,
            top = h * 0.52f,
            width = w * 0.48f,
            height = h * 0.44f,
            color = CarvoNavyDark,
            haloColor = CarvoCardSurface
        )
    }
}

/** 6. Müşterilerim: Solda çizgili beyaz-lacivert kişi + sağda dolu lacivert kişi */
@Composable
internal fun CustomersMockupIcon() {
    Canvas(modifier = Modifier.size(width = 54.dp, height = 44.dp)) {
        val w = size.width
        val h = size.height

        // Sağdaki dolu lacivert kişi (arkada)
        val rHeadX = w * 0.66f
        val rHeadY = h * 0.34f
        drawCircle(color = CarvoNavyDark, radius = h * 0.16f, center = Offset(rHeadX, rHeadY))
        val rightBody = Path().apply {
            moveTo(w * 0.42f, h * 0.88f)
            cubicTo(w * 0.42f, h * 0.56f, w * 0.90f, h * 0.56f, w * 0.90f, h * 0.88f)
            close()
        }
        drawPath(rightBody, color = CarvoNavyDark)

        // Soldaki çizgili (beyaz dolgulu) lacivert kişi (önde)
        val lHeadX = w * 0.36f
        val lHeadY = h * 0.30f
        val lHeadR = h * 0.18f
        val sw = 2.4.dp.toPx()

        val leftBody = Path().apply {
            moveTo(w * 0.08f, h * 0.90f)
            cubicTo(w * 0.08f, h * 0.54f, w * 0.64f, h * 0.54f, w * 0.64f, h * 0.90f)
            close()
        }
        drawPath(leftBody, color = CarvoCardSurface)
        drawPath(leftBody, color = CarvoNavyDark, style = Stroke(width = sw, join = StrokeJoin.Round))

        drawCircle(color = CarvoCardSurface, radius = lHeadR, center = Offset(lHeadX, lHeadY))
        drawCircle(color = CarvoNavyDark, radius = lHeadR, center = Offset(lHeadX, lHeadY), style = Stroke(width = sw))
    }
}

/** 7. Randevularım: Lacivert ızgaralı takvim + sağ altta altın saat dairesi */
@Composable
internal fun AppointmentsMockupIcon() {
    Canvas(modifier = Modifier.size(width = 50.dp, height = 44.dp)) {
        val w = size.width
        val h = size.height
        val sw = 2.3.dp.toPx()

        // Takvim gövdesi
        drawRoundRect(
            color = CarvoNavyDark,
            topLeft = Offset(w * 0.10f, h * 0.16f),
            size = Size(w * 0.68f, h * 0.68f),
            cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx()),
            style = Stroke(width = sw)
        )
        // Takvim üst dolu şerit
        drawRoundRect(
            color = CarvoNavyDark,
            topLeft = Offset(w * 0.10f, h * 0.16f),
            size = Size(w * 0.68f, h * 0.20f),
            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
        )
        // Üst 2 halka çubuğu
        drawLine(CarvoNavyDark, Offset(w * 0.28f, h * 0.06f), Offset(w * 0.28f, h * 0.22f), strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round)
        drawLine(CarvoNavyDark, Offset(w * 0.60f, h * 0.06f), Offset(w * 0.60f, h * 0.22f), strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round)

        // Gün kutucukları (3x2)
        val dotS = 4.2.dp.toPx()
        for (row in 0..1) {
            for (col in 0..2) {
                drawRoundRect(
                    color = CarvoNavyDark,
                    topLeft = Offset(w * (0.21f + col * 0.18f), h * (0.46f + row * 0.17f)),
                    size = Size(dotS, dotS),
                    cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx())
                )
            }
        }

        // Sağ altta altın saat dairesi
        val cx = w * 0.74f
        val cy = h * 0.72f
        val r = h * 0.25f
        drawCircle(color = CarvoCardSurface, radius = r + 2.5.dp.toPx(), center = Offset(cx, cy))
        drawCircle(color = CarvoGoldAccent, radius = r, center = Offset(cx, cy))
        // Beyaz akrep ve yelkovan
        drawLine(Color.White, Offset(cx, cy), Offset(cx, cy - r * 0.50f), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
        drawLine(Color.White, Offset(cx, cy), Offset(cx + r * 0.42f, cy + r * 0.12f), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
    }
}

/** 8. Satış Analizi: Lacivert 3/4 pasta + ayrılmış altın sağ-üst çeyrek + sağ altta yan profil araba */
@Composable
internal fun SalesAnalysisMockupIcon() {
    Canvas(modifier = Modifier.size(width = 56.dp, height = 44.dp)) {
        val w = size.width
        val h = size.height
        val pieSize = h * 0.80f
        val pieLeft = w * 0.10f
        val pieTop = h * 0.12f

        // 270° koyu lacivert ana dilim
        drawArc(
            color = CarvoNavyDark,
            startAngle = 0f,
            sweepAngle = 270f,
            useCenter = true,
            topLeft = Offset(pieLeft, pieTop),
            size = Size(pieSize, pieSize)
        )
        // Sağ üstte hafif dışa ayrılmış 90° altın dilim
        val offset = 3.dp.toPx()
        drawArc(
            color = CarvoGoldAccent,
            startAngle = -90f,
            sweepAngle = 90f,
            useCenter = true,
            topLeft = Offset(pieLeft + offset, pieTop - offset),
            size = Size(pieSize, pieSize)
        )

        // Sağ altta yan profil küçük lacivert araba
        drawSideCar(
            left = w * 0.44f,
            top = h * 0.54f,
            width = w * 0.52f,
            height = h * 0.42f
        )
    }
}

/** 9. Araç Portföyüm: Lacivert klasör + sağ altta yan profil araba */
@Composable
internal fun PortfolioMockupIcon() {
    Canvas(modifier = Modifier.size(width = 58.dp, height = 44.dp)) {
        val w = size.width
        val h = size.height
        val sw = 2.4.dp.toPx()

        // Klasör arka gövde (üst sekme çıkıntılı)
        val backFolder = Path().apply {
            moveTo(w * 0.08f, h * 0.14f)
            lineTo(w * 0.36f, h * 0.14f)
            lineTo(w * 0.44f, h * 0.24f)
            lineTo(w * 0.78f, h * 0.24f)
            lineTo(w * 0.78f, h * 0.82f)
            lineTo(w * 0.08f, h * 0.82f)
            close()
        }
        drawPath(backFolder, color = CarvoNavyDark, style = Stroke(width = sw, join = StrokeJoin.Round))

        // Ön dolu klasör kapağı
        val frontFlap = Path().apply {
            moveTo(w * 0.09f, h * 0.36f)
            lineTo(w * 0.82f, h * 0.36f)
            lineTo(w * 0.76f, h * 0.82f)
            lineTo(w * 0.09f, h * 0.82f)
            close()
        }
        drawPath(frontFlap, color = CarvoNavyDark)

        // Sağ altta yan profil lacivert araba
        drawSideCar(
            left = w * 0.34f,
            top = h * 0.48f,
            width = w * 0.62f,
            height = h * 0.48f
        )
    }
}

/** 10. Sözleşme Hazırla: Lacivert belge + sağ altta eğimli imza kalemi */
@Composable
internal fun ContractMockupIcon() {
    Canvas(modifier = Modifier.size(width = 52.dp, height = 44.dp)) {
        val w = size.width
        val h = size.height
        val sw = 2.3.dp.toPx()

        // Belge
        val docPath = Path().apply {
            moveTo(w * 0.12f, h * 0.08f)
            lineTo(w * 0.58f, h * 0.08f)
            lineTo(w * 0.74f, h * 0.24f)
            lineTo(w * 0.74f, h * 0.88f)
            lineTo(w * 0.12f, h * 0.88f)
            close()
        }
        drawPath(docPath, color = CarvoNavyDark, style = Stroke(width = sw, join = StrokeJoin.Round))
        val fold = Path().apply {
            moveTo(w * 0.56f, h * 0.08f)
            lineTo(w * 0.56f, h * 0.25f)
            lineTo(w * 0.74f, h * 0.25f)
        }
        drawPath(fold, color = CarvoNavyDark, style = Stroke(width = sw * 0.85f, join = StrokeJoin.Round))

        // Metin satırları
        drawLine(CarvoNavyDark, Offset(w * 0.24f, h * 0.34f), Offset(w * 0.54f, h * 0.34f), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
        drawLine(CarvoNavyDark, Offset(w * 0.24f, h * 0.48f), Offset(w * 0.60f, h * 0.48f), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
        drawLine(CarvoNavyDark, Offset(w * 0.24f, h * 0.62f), Offset(w * 0.48f, h * 0.62f), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
        drawLine(CarvoNavyDark, Offset(w * 0.24f, h * 0.76f), Offset(w * 0.42f, h * 0.76f), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)

        // Eğimli koyu lacivert kalem (sağ altta)
        val penHalo = Path().apply {
            moveTo(w * 0.84f, h * 0.36f)
            lineTo(w * 0.94f, h * 0.46f)
            lineTo(w * 0.66f, h * 0.78f)
            lineTo(w * 0.54f, h * 0.84f)
            lineTo(w * 0.58f, h * 0.70f)
            close()
        }
        drawPath(penHalo, color = CarvoCardSurface, style = Stroke(width = 4.dp.toPx(), join = StrokeJoin.Round))
        drawPath(penHalo, color = CarvoNavyDark)
    }
}

/** 11. Arşiv: Koyu lacivert arşiv kutusu + düz kapak + ortada altın tutamaç */
@Composable
internal fun ArchiveMockupIcon() {
    Canvas(modifier = Modifier.size(width = 46.dp, height = 44.dp)) {
        val w = size.width
        val h = size.height

        // Üst kapak
        drawRoundRect(
            color = CarvoNavyDark,
            topLeft = Offset(w * 0.06f, h * 0.14f),
            size = Size(w * 0.88f, h * 0.20f),
            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
        )
        // Alt gövde
        drawRoundRect(
            color = CarvoNavyDark,
            topLeft = Offset(w * 0.11f, h * 0.39f),
            size = Size(w * 0.78f, h * 0.48f),
            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
        )
        // Ortada altın tutamaç hapı
        drawRoundRect(
            color = CarvoGoldAccent,
            topLeft = Offset(w * 0.33f, h * 0.52f),
            size = Size(w * 0.34f, h * 0.13f),
            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
        )
    }
}

/** 12. Ekip Performansı: Koyu lacivert ekip silüetleri + sağ üstte yükselen altın performans yıldızı/grafiği */
@Composable
internal fun TeamPerformanceMockupIcon() {
    Canvas(modifier = Modifier.size(width = 56.dp, height = 44.dp)) {
        val w = size.width
        val h = size.height

        // Solda arka ekip üyesi (lacivert)
        drawCircle(color = CarvoNavyDark, radius = h * 0.14f, center = Offset(w * 0.24f, h * 0.36f))
        val leftBody = Path().apply {
            moveTo(w * 0.06f, h * 0.86f)
            cubicTo(w * 0.06f, h * 0.58f, w * 0.42f, h * 0.58f, w * 0.42f, h * 0.86f)
            close()
        }
        drawPath(leftBody, color = CarvoNavyDark)

        // Ortada ön ekip lideri (beyaz halolu koyu lacivert)
        val midBody = Path().apply {
            moveTo(w * 0.22f, h * 0.90f)
            cubicTo(w * 0.22f, h * 0.54f, w * 0.68f, h * 0.54f, w * 0.68f, h * 0.90f)
            close()
        }
        drawPath(midBody, color = CarvoCardSurface, style = Stroke(width = 3.5.dp.toPx(), join = StrokeJoin.Round))
        drawPath(midBody, color = CarvoNavyDark)
        drawCircle(color = CarvoCardSurface, radius = h * 0.18f + 1.5.dp.toPx(), center = Offset(w * 0.45f, h * 0.30f))
        drawCircle(color = CarvoNavyDark, radius = h * 0.17f, center = Offset(w * 0.45f, h * 0.30f))

        // Sağda altın yükselen 3 performans çubuğu
        val barW = w * 0.09f
        drawRoundRect(CarvoGoldAccent, Offset(w * 0.66f, h * 0.52f), Size(barW, h * 0.36f), CornerRadius(2.dp.toPx(), 2.dp.toPx()))
        drawRoundRect(CarvoGoldAccent, Offset(w * 0.78f, h * 0.36f), Size(barW, h * 0.52f), CornerRadius(2.dp.toPx(), 2.dp.toPx()))
        drawRoundRect(CarvoGoldAccent, Offset(w * 0.90f, h * 0.20f), Size(barW, h * 0.68f), CornerRadius(2.dp.toPx(), 2.dp.toPx()))

        // Altın trend oku (sağ üst)
        val trend = Path().apply {
            moveTo(w * 0.64f, h * 0.36f)
            lineTo(w * 0.92f, h * 0.10f)
        }
        drawPath(trend, color = CarvoGoldAccent, style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round))
        drawLine(CarvoGoldAccent, Offset(w * 0.80f, h * 0.10f), Offset(w * 0.92f, h * 0.10f), strokeWidth = 2.4.dp.toPx(), cap = StrokeCap.Round)
        drawLine(CarvoGoldAccent, Offset(w * 0.92f, h * 0.10f), Offset(w * 0.92f, h * 0.22f), strokeWidth = 2.4.dp.toPx(), cap = StrokeCap.Round)
    }
}
