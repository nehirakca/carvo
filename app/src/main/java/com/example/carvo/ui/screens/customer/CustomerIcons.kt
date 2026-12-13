package com.example.carvo.ui.screens.customer

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.carvo.ui.navigation.Screen
import com.example.carvo.ui.theme.*
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

internal fun formatCustomerPrice(amount: Double): String {
    val nf = NumberFormat.getNumberInstance(Locale.forLanguageTag("tr-TR"))
    nf.maximumFractionDigits = 0
    return "${nf.format(amount)} TL"
}

// ============================================================================
// MÜŞTERİ ORTAK KAVİSLİ ÜST BAŞLIK & 5 SEKMELİ ALT GEZİNME ÇUBUĞU
// ============================================================================

@Composable
internal fun CustomerCurvedHeader(
    title: String,
    subtitle: String? = null,
    titleColor: Color = CarvoGoldAccent,
    onNavigateBack: (() -> Unit)? = null,
    leadingContent: (@Composable () -> Unit)? = null,
    trailingContent: (@Composable () -> Unit)? = null
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(CarvoBackground)
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(92.dp)
        ) {
            val w = size.width
            val h = size.height
            val curveHeight = 14.dp.toPx()

            val navyPath = Path().apply {
                moveTo(0f, 0f)
                lineTo(w, 0f)
                lineTo(w, h - curveHeight)
                quadraticTo(w / 2f, h + curveHeight * 0.45f, 0f, h - curveHeight)
                close()
            }
            drawPath(
                path = navyPath,
                brush = Brush.verticalGradient(listOf(CarvoNavyDark, CarvoNavyPrimary))
            )

            val goldLine = Path().apply {
                moveTo(0f, h - curveHeight)
                quadraticTo(w / 2f, h + curveHeight * 0.45f, w, h - curveHeight)
            }
            drawPath(
                path = goldLine,
                color = CarvoGoldAccent.copy(alpha = 0.72f),
                style = Stroke(width = 1.8.dp.toPx())
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .height(64.dp)
                .padding(horizontal = 14.dp)
        ) {
            // Sol üst: Carvo lacivert geri butonu (yüksek kontrastlı krem/altın halka içinde lacivert ok)
            if (onNavigateBack != null) {
                Surface(
                    shape = CircleShape,
                    color = CarvoGoldLight,
                    border = BorderStroke(1.2.dp, CarvoGoldAccent),
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .size(36.dp)
                        .align(Alignment.CenterStart)
                        .clip(CircleShape)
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
            }

            // Tam ortalı başlık & alt başlık (veya avatar + başlık)
            if (leadingContent != null) {
                Row(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 52.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    leadingContent()
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(horizontalAlignment = Alignment.Start) {
                        Text(
                            text = title,
                            color = titleColor,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!subtitle.isNullOrBlank()) {
                            Text(
                                text = subtitle,
                                color = Color.White.copy(alpha = 0.78f),
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 64.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = title,
                        color = titleColor,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(1.dp))
                        Text(
                            text = subtitle,
                            color = Color.White.copy(alpha = 0.78f),
                            fontSize = 11.sp,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Sağ aksiyon alanı
            if (trailingContent != null) {
                Box(modifier = Modifier.align(Alignment.CenterEnd)) {
                    trailingContent()
                }
            }
        }
    }
}

private data class CustomerNavTab(
    val route: String,
    val label: String
)

@Composable
internal fun CarvoNotificationBellButton(
    unreadCount: Int,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .size(44.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = CircleShape,
            color = CarvoNavyDark.copy(alpha = 0.78f),
            border = BorderStroke(1.2.dp, CarvoGoldAccent.copy(alpha = 0.85f)),
            shadowElevation = 3.dp,
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .clickable { onClick() }
        ) {
            Box(contentAlignment = Alignment.Center) {
                CustomerNavBellIcon(
                    selected = unreadCount > 0,
                    tint = if (unreadCount > 0) CarvoGoldAccent else CarvoGoldLight
                )
            }
        }
        if (unreadCount > 0) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .defaultMinSize(minWidth = 17.dp, minHeight = 17.dp)
                    .clip(CircleShape)
                    .background(CarvoGoldAccent)
                    .padding(horizontal = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (unreadCount > 9) "9+" else "$unreadCount",
                    color = CarvoNavyDark,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.ExtraBold,
                    lineHeight = 10.sp
                )
            }
        }
    }
}

@Composable
internal fun CustomerBottomBar(
    currentRoute: String,
    unreadNotificationCount: Int = 0,
    unreadMessageCount: Int = 0,
    onNavigateTab: (String) -> Unit
) {
    val tabs = listOf(
        CustomerNavTab(Screen.Home.route, "Ana Sayfa"),
        CustomerNavTab(Screen.Favorites.route, "Favoriler"),
        CustomerNavTab(Screen.Reports.route, "Randevularım"),
        CustomerNavTab(Screen.Messages.route, "Mesajlarım"),
        CustomerNavTab(Screen.Profile.route, "Profil")
    )

    Surface(
        color = CarvoNavyDark,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        shadowElevation = 12.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .height(66.dp)
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            tabs.forEach { tab ->
                val selected = currentRoute == tab.route
                val tint = if (selected) CarvoGoldAccent else Color(0xFFA0AEC0)

                val badgeCount = if (tab.route == Screen.Messages.route) unreadMessageCount else 0

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { if (!selected) onNavigateTab(tab.route) }
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(contentAlignment = Alignment.TopEnd) {
                        Box(modifier = Modifier.padding(top = 2.dp, end = 2.dp)) {
                            when (tab.route) {
                                Screen.Home.route -> CustomerNavHomeIcon(selected, tint)
                                Screen.Favorites.route -> CustomerNavStarIcon(selected, tint)
                                Screen.Reports.route -> CustomerNavCalendarIcon(selected, tint)
                                Screen.Messages.route -> CustomerNavMessagesIcon(selected, tint)
                                else -> CustomerNavProfileIcon(selected, tint)
                            }
                        }
                        if (badgeCount > 0) {
                            Box(
                                modifier = Modifier
                                    .defaultMinSize(minWidth = 15.dp, minHeight = 15.dp)
                                    .clip(CircleShape)
                                    .background(CarvoGoldAccent)
                                    .padding(horizontal = 3.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (badgeCount > 9) "9+" else "$badgeCount",
                                    color = CarvoNavyDark,
                                    fontSize = 8.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    lineHeight = 9.sp
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = tab.label,
                        color = tint,
                        fontSize = 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
private fun CustomerNavMessagesIcon(selected: Boolean, tint: Color) {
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

// ============================================================================
// ÖZEL VEKTÖR ALT BAR İKONLARI
// ============================================================================

@Composable
private fun CustomerNavHomeIcon(selected: Boolean, tint: Color) {
    Canvas(modifier = Modifier.size(23.dp)) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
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
            drawPath(path, color = tint)
        } else {
            drawPath(path, color = tint, style = Stroke(width = 1.55.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

@Composable
private fun CustomerNavStarIcon(selected: Boolean, tint: Color) {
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
            drawPath(starPath, color = tint)
        } else {
            drawPath(starPath, color = tint, style = Stroke(width = 1.5.dp.toPx(), join = StrokeJoin.Round))
        }
    }
}

@Composable
private fun CustomerNavCalendarIcon(selected: Boolean, tint: Color) {
    Canvas(modifier = Modifier.size(23.dp)) {
        val w = size.width
        val h = size.height
        val sw = if (selected) 1.8.dp.toPx() else 1.5.dp.toPx()

        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.14f, h * 0.22f),
            size = Size(w * 0.72f, h * 0.66f),
            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
            style = Stroke(width = sw)
        )
        drawLine(tint, Offset(w * 0.14f, h * 0.42f), Offset(w * 0.86f, h * 0.42f), strokeWidth = sw)
        drawLine(tint, Offset(w * 0.34f, h * 0.12f), Offset(w * 0.34f, h * 0.28f), strokeWidth = sw, cap = StrokeCap.Round)
        drawLine(tint, Offset(w * 0.66f, h * 0.12f), Offset(w * 0.66f, h * 0.28f), strokeWidth = sw, cap = StrokeCap.Round)

        val dotR = 1.7.dp.toPx()
        drawCircle(tint, radius = dotR, center = Offset(w * 0.36f, h * 0.60f))
        drawCircle(tint, radius = dotR, center = Offset(w * 0.50f, h * 0.60f))
        drawCircle(tint, radius = dotR, center = Offset(w * 0.64f, h * 0.60f))
        drawCircle(tint, radius = dotR, center = Offset(w * 0.36f, h * 0.74f))
        drawCircle(tint, radius = dotR, center = Offset(w * 0.50f, h * 0.74f))
    }
}

@Composable
private fun CustomerNavBellIcon(selected: Boolean, tint: Color) {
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
private fun CustomerNavProfileIcon(selected: Boolean, tint: Color) {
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
            drawCircle(color = tint, radius = w * 0.18f, center = Offset(w * 0.50f, h * 0.31f), style = Stroke(width = sw))
            val shoulders = Path().apply {
                moveTo(w * 0.18f, h * 0.86f)
                cubicTo(w * 0.18f, h * 0.58f, w * 0.82f, h * 0.58f, w * 0.82f, h * 0.86f)
            }
            drawPath(shoulders, color = tint, style = Stroke(width = sw, cap = StrokeCap.Round))
        }
    }
}

// ============================================================================
// MÜŞTERİ ANA SAYFA ÖZEL İKİ RENKLİ (LACİVERT + ALTIN) MODÜL İKONLARI
// ============================================================================

private fun DrawScope.drawCustomerFrontCar(
    left: Float,
    top: Float,
    width: Float,
    height: Float,
    color: Color = CarvoNavyDark,
    haloColor: Color? = null
) {
    val body = Path().apply {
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
        drawPath(body, color = haloColor, style = Stroke(width = 4.dp.toPx(), join = StrokeJoin.Round))
    }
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
    drawPath(body, color = color)

    val windshield = Path().apply {
        moveTo(left + width * 0.24f, top + height * 0.17f)
        lineTo(left + width * 0.76f, top + height * 0.17f)
        lineTo(left + width * 0.83f, top + height * 0.42f)
        lineTo(left + width * 0.17f, top + height * 0.42f)
        close()
    }
    drawPath(windshield, color = CarvoCardSurface)
    drawOval(CarvoCardSurface, Offset(left + width * 0.11f, top + height * 0.55f), Size(width * 0.17f, height * 0.11f))
    drawOval(CarvoCardSurface, Offset(left + width * 0.72f, top + height * 0.55f), Size(width * 0.17f, height * 0.11f))
    drawRoundRect(
        color = CarvoCardSurface,
        topLeft = Offset(left + width * 0.36f, top + height * 0.62f),
        size = Size(width * 0.28f, height * 0.07f),
        cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
    )
}

@Composable
internal fun CustomerValuationIcon() {
    Canvas(modifier = Modifier.size(width = 64.dp, height = 42.dp)) {
        val w = size.width
        val h = size.height
        drawCustomerFrontCar(left = w * 0.02f, top = h * 0.34f, width = w * 0.44f, height = h * 0.56f)

        val pillarX = w * 0.70f
        val sw = 2.6.dp.toPx()
        drawRoundRect(
            color = CarvoGoldAccent,
            topLeft = Offset(pillarX - w * 0.14f, h * 0.84f),
            size = Size(w * 0.28f, h * 0.10f),
            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
        )
        drawLine(CarvoGoldAccent, Offset(pillarX, h * 0.16f), Offset(pillarX, h * 0.85f), strokeWidth = sw, cap = StrokeCap.Round)
        val leftTip = Offset(w * 0.46f, h * 0.28f)
        val rightTip = Offset(w * 0.92f, h * 0.14f)
        drawLine(CarvoGoldAccent, leftTip, rightTip, strokeWidth = sw, cap = StrokeCap.Round)

        val leftPanY = h * 0.58f
        drawLine(CarvoGoldAccent, leftTip, Offset(leftTip.x - w * 0.07f, leftPanY), strokeWidth = 1.6.dp.toPx())
        drawLine(CarvoGoldAccent, leftTip, Offset(leftTip.x + w * 0.07f, leftPanY), strokeWidth = 1.6.dp.toPx())
        drawArc(CarvoGoldAccent, 0f, 180f, true, Offset(leftTip.x - w * 0.09f, leftPanY - h * 0.08f), Size(w * 0.18f, h * 0.18f))

        val rightPanY = h * 0.46f
        drawLine(CarvoGoldAccent, rightTip, Offset(rightTip.x - w * 0.07f, rightPanY), strokeWidth = 1.6.dp.toPx())
        drawLine(CarvoGoldAccent, rightTip, Offset(rightTip.x + w * 0.07f, rightPanY), strokeWidth = 1.6.dp.toPx())
        drawArc(CarvoGoldAccent, 0f, 180f, true, Offset(rightTip.x - w * 0.09f, rightPanY - h * 0.08f), Size(w * 0.18f, h * 0.18f))
    }
}

@Composable
internal fun CustomerLoanIcon() {
    Canvas(modifier = Modifier.size(width = 62.dp, height = 42.dp)) {
        val w = size.width
        val h = size.height
        val roof = Path().apply {
            moveTo(w * 0.06f, h * 0.34f)
            lineTo(w * 0.38f, h * 0.06f)
            lineTo(w * 0.70f, h * 0.34f)
            close()
        }
        drawPath(roof, color = CarvoNavyDark)
        drawRect(CarvoNavyDark, Offset(w * 0.08f, h * 0.37f), Size(w * 0.60f, h * 0.06f))
        listOf(0.14f, 0.34f, 0.54f).forEach { xRatio ->
            drawRect(CarvoNavyDark, Offset(w * xRatio, h * 0.45f), Size(w * 0.08f, h * 0.34f))
        }
        drawRect(CarvoNavyDark, Offset(w * 0.06f, h * 0.81f), Size(w * 0.64f, h * 0.09f))

        val pctLeft = w * 0.50f
        val pctTop = h * 0.42f
        val pctR = 3.2.dp.toPx()
        drawLine(CarvoCardSurface, Offset(pctLeft + w * 0.18f, pctTop), Offset(pctLeft + w * 0.02f, pctTop + h * 0.36f), strokeWidth = 5.dp.toPx(), cap = StrokeCap.Round)
        drawLine(CarvoGoldAccent, Offset(pctLeft + w * 0.18f, pctTop), Offset(pctLeft + w * 0.02f, pctTop + h * 0.36f), strokeWidth = 2.6.dp.toPx(), cap = StrokeCap.Round)
        drawCircle(CarvoGoldAccent, radius = pctR, center = Offset(pctLeft + w * 0.05f, pctTop + h * 0.08f), style = Stroke(width = 2.dp.toPx()))
        drawCircle(CarvoGoldAccent, radius = pctR, center = Offset(pctLeft + w * 0.16f, pctTop + h * 0.30f), style = Stroke(width = 2.dp.toPx()))

        drawCustomerFrontCar(left = w * 0.62f, top = h * 0.56f, width = w * 0.35f, height = h * 0.38f, haloColor = CarvoCardSurface)
    }
}

@Composable
internal fun CustomerAppointmentIcon() {
    Canvas(modifier = Modifier.size(width = 50.dp, height = 42.dp)) {
        val w = size.width
        val h = size.height
        val sw = 2.3.dp.toPx()
        drawRoundRect(CarvoNavyDark, Offset(w * 0.10f, h * 0.16f), Size(w * 0.68f, h * 0.68f), CornerRadius(5.dp.toPx(), 5.dp.toPx()), style = Stroke(width = sw))
        drawRoundRect(CarvoNavyDark, Offset(w * 0.10f, h * 0.16f), Size(w * 0.68f, h * 0.20f), CornerRadius(4.dp.toPx(), 4.dp.toPx()))
        drawLine(CarvoNavyDark, Offset(w * 0.28f, h * 0.06f), Offset(w * 0.28f, h * 0.22f), strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round)
        drawLine(CarvoNavyDark, Offset(w * 0.60f, h * 0.06f), Offset(w * 0.60f, h * 0.22f), strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round)

        val dotS = 4.2.dp.toPx()
        for (row in 0..1) {
            for (col in 0..2) {
                drawRoundRect(CarvoNavyDark, Offset(w * (0.21f + col * 0.18f), h * (0.46f + row * 0.17f)), Size(dotS, dotS), CornerRadius(1.dp.toPx(), 1.dp.toPx()))
            }
        }

        val cx = w * 0.74f
        val cy = h * 0.72f
        val r = h * 0.25f
        drawCircle(CarvoCardSurface, radius = r + 2.5.dp.toPx(), center = Offset(cx, cy))
        drawCircle(CarvoGoldAccent, radius = r, center = Offset(cx, cy))
        drawLine(Color.White, Offset(cx, cy), Offset(cx, cy - r * 0.50f), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
        drawLine(Color.White, Offset(cx, cy), Offset(cx + r * 0.42f, cy + r * 0.12f), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
    }
}

@Composable
internal fun CustomerFavoritesIcon() {
    Canvas(modifier = Modifier.size(width = 52.dp, height = 42.dp)) {
        val w = size.width
        val h = size.height
        drawCustomerFrontCar(left = w * 0.04f, top = h * 0.12f, width = w * 0.72f, height = h * 0.70f)

        val cx = w * 0.74f
        val cy = h * 0.66f
        val outerR = h * 0.26f
        val innerR = outerR * 0.46f
        drawCircle(CarvoCardSurface, radius = outerR + 2.5.dp.toPx(), center = Offset(cx, cy))
        val star = Path()
        for (i in 0 until 10) {
            val angle = (-90.0 + i * 36.0) * PI / 180.0
            val r = if (i % 2 == 0) outerR else innerR
            val x = cx + (r * cos(angle)).toFloat()
            val y = cy + (r * sin(angle)).toFloat()
            if (i == 0) star.moveTo(x, y) else star.lineTo(x, y)
        }
        star.close()
        drawPath(star, color = CarvoGoldAccent)
    }
}


@Composable
internal fun CustomerVehicleLookupIcon() {
    Canvas(modifier = Modifier.size(width = 56.dp, height = 42.dp)) {
        val w = size.width
        val h = size.height
        drawCustomerFrontCar(left = w * 0.04f, top = h * 0.06f, width = w * 0.74f, height = h * 0.72f)

        val lensCenter = Offset(w * 0.66f, h * 0.56f)
        val lensR = h * 0.27f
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

@Composable
internal fun CustomerMarketAnalysisIcon() {
    Canvas(modifier = Modifier.size(width = 58.dp, height = 42.dp)) {
        val w = size.width
        val h = size.height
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

        drawCustomerFrontCar(
            left = w * 0.44f,
            top = h * 0.52f,
            width = w * 0.48f,
            height = h * 0.44f,
            haloColor = CarvoCardSurface
        )
    }
}

@Composable
internal fun CustomerContractIcon() {
    Canvas(modifier = Modifier.size(width = 50.dp, height = 42.dp)) {
        val w = size.width
        val h = size.height
        val sw = 2.2.dp.toPx()

        val docPath = Path().apply {
            moveTo(w * 0.14f, h * 0.08f)
            lineTo(w * 0.58f, h * 0.08f)
            lineTo(w * 0.74f, h * 0.24f)
            lineTo(w * 0.74f, h * 0.88f)
            lineTo(w * 0.14f, h * 0.88f)
            close()
        }
        drawPath(docPath, color = CarvoNavyDark, style = Stroke(width = sw, join = StrokeJoin.Round))
        val fold = Path().apply {
            moveTo(w * 0.56f, h * 0.08f)
            lineTo(w * 0.56f, h * 0.25f)
            lineTo(w * 0.74f, h * 0.25f)
        }
        drawPath(fold, color = CarvoNavyDark, style = Stroke(width = sw * 0.85f, join = StrokeJoin.Round))

        drawLine(CarvoNavyDark, Offset(w * 0.25f, h * 0.36f), Offset(w * 0.54f, h * 0.36f), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
        drawLine(CarvoNavyDark, Offset(w * 0.25f, h * 0.50f), Offset(w * 0.62f, h * 0.50f), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
        drawLine(CarvoNavyDark, Offset(w * 0.25f, h * 0.64f), Offset(w * 0.48f, h * 0.64f), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)

        // Sağ altta altın mühür/onay rozeti
        val cx = w * 0.74f
        val cy = h * 0.72f
        val r = h * 0.24f
        drawCircle(CarvoCardSurface, radius = r + 2.5.dp.toPx(), center = Offset(cx, cy))
        drawCircle(CarvoGoldAccent, radius = r, center = Offset(cx, cy))
        val check = Path().apply {
            moveTo(cx - r * 0.42f, cy + r * 0.02f)
            lineTo(cx - r * 0.08f, cy + r * 0.36f)
            lineTo(cx + r * 0.44f, cy - r * 0.30f)
        }
        drawPath(check, color = Color.White, style = Stroke(width = 2.1.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}
