package com.example.carvo.ui.screens.consultant

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.carvo.data.model.LiveSalesBranchOption
import com.example.carvo.data.model.LiveSalesMonthOption
import com.example.carvo.ui.components.CarvoBottomBar
import com.example.carvo.ui.navigation.Screen
import com.example.carvo.ui.theme.*
import com.example.carvo.ui.viewmodel.CarvoViewModel
import com.example.carvo.ui.viewmodel.ConsultantViewModel

private data class BrandSlice(
    val brand: String,
    val count: Int,
    val percent: Int,
    val color: Color
)

/**
 * Satış Danışmanı (CONSULTANT) Satış Analizi Ekranı — %100 Veritabanı Kaynaklı Dinamik Grafikler
 * GET /api/consultant/analytics/sales?branch=...&month=...
 * Dosya Sahibi: Nehir Akca (feat/consultant-panel)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConsultantSalesAnalysisScreen(
    viewModel: CarvoViewModel,
    consultantViewModel: ConsultantViewModel,
    onNavigateBack: () -> Unit,
    onNavigateTab: (String) -> Unit
) {
    val currentUser by viewModel.currentUser.collectAsState()
    val isAdmin = currentUser?.role == "ADMIN"
    val liveSales by consultantViewModel.liveSalesAnalytics.collectAsState()
    val isLoading by consultantViewModel.isLoadingLiveSales.collectAsState()
    val notifications by consultantViewModel.notifications.collectAsState()
    val unreadCount = notifications.count { !it.isRead }

    var selectedBranchCode by remember { mutableStateOf("ALL") }
    var selectedMonthKey by remember { mutableStateOf("ALL") }
    var showMonthDropdown by remember { mutableStateOf(false) }
    var showBranchDropdown by remember { mutableStateOf(false) }

    LaunchedEffect(selectedBranchCode, selectedMonthKey) {
        consultantViewModel.fetchLiveSalesAnalytics(
            branch = selectedBranchCode,
            month = selectedMonthKey
        )
    }

    val branchOptions = liveSales?.availableBranches?.takeIf { it.isNotEmpty() }
        ?: listOf(LiveSalesBranchOption("ALL", "Tüm Şubeler"))
    val monthOptions = liveSales?.availableMonths?.takeIf { it.isNotEmpty() }
        ?: listOf(LiveSalesMonthOption("ALL", "Tüm Dönemler"))

    val activeBranchLabel = branchOptions.find { it.code == selectedBranchCode }?.label
        ?: liveSales?.selectedBranchLabel
        ?: "Tüm Şubeler"
    val activeMonthLabel = monthOptions.find { it.key == selectedMonthKey }?.label
        ?: liveSales?.selectedMonthLabel
        ?: "Tüm Dönemler"

    val displayedSalesCount = liveSales?.totalSalesCount ?: 0
    val displayedTurnover = liveSales?.totalRevenue ?: 0.0
    val trendPoints = liveSales?.monthlyTrend.orEmpty()

    val brandSlices = remember(liveSales?.topBrands) {
        val palette = listOf(
            CarvoGoldAccent,
            CarvoNavyDark,
            Color(0xFF1D6FA5),
            Color(0xFF94A3B8)
        )
        liveSales?.topBrands.orEmpty().mapIndexed { idx, stat ->
            BrandSlice(
                brand = stat.brand,
                count = stat.count,
                percent = stat.sharePercent,
                color = palette[idx % palette.size]
            )
        }
    }

    Scaffold(
        containerColor = CarvoBackground,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Satış Analizi",
                        color = CarvoCardSurface,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Geri",
                            tint = CarvoCardSurface
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = CarvoNavyPrimary)
            )
        },
        bottomBar = {
            if (isAdmin) {
                CarvoBottomBar(
                    currentRoute = Screen.SalesAnalysis.route,
                    unreadNotificationCount = unreadCount,
                    onNavigateTab = onNavigateTab
                )
            } else {
                ConsultantBottomBar(
                    currentRoute = Screen.SalesAnalysis.route,
                    unreadNotificationCount = unreadCount,
                    onNavigateTab = onNavigateTab
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(CarvoBackground)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. SATIŞ PERFORMANSI BAŞLIK & AY + ŞUBE SEÇİCİLER (VERİTABANINDAN DİNAMİK)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Satış Performansı",
                    color = CarvoNavyPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
                if (isLoading) {
                    CircularProgressIndicator(
                        color = CarvoGoldAccent,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Ay Seçici Dropdown (Veritabanındaki gerçek dönemler)
                Box(modifier = Modifier.weight(1f)) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = CarvoCardSurface,
                        border = BorderStroke(1.dp, CarvoBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showMonthDropdown = true }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = activeMonthLabel,
                                color = CarvoNavyPrimary,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(Icons.Default.KeyboardArrowDown, contentDescription = null, tint = CarvoTextSecondary, modifier = Modifier.size(18.dp))
                        }
                    }

                    DropdownMenu(
                        expanded = showMonthDropdown,
                        onDismissRequest = { showMonthDropdown = false }
                    ) {
                        monthOptions.forEach { m ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = m.label,
                                        fontSize = 13.sp,
                                        fontWeight = if (m.key == selectedMonthKey) FontWeight.Bold else FontWeight.Normal,
                                        color = if (m.key == selectedMonthKey) CarvoNavyPrimary else CarvoTextPrimary
                                    )
                                },
                                onClick = {
                                    selectedMonthKey = m.key
                                    showMonthDropdown = false
                                }
                            )
                        }
                    }
                }

                // Şube Seçici Dropdown (Veritabanındaki gerçek şubeler)
                Box(modifier = Modifier.weight(1.15f)) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = CarvoCardSurface,
                        border = BorderStroke(1.dp, CarvoGoldAccent.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showBranchDropdown = true }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Store,
                                    contentDescription = null,
                                    tint = CarvoGoldAccent,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = activeBranchLabel,
                                    color = CarvoNavyPrimary,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(Icons.Default.KeyboardArrowDown, contentDescription = null, tint = CarvoNavyPrimary, modifier = Modifier.size(18.dp))
                        }
                    }

                    DropdownMenu(
                        expanded = showBranchDropdown,
                        onDismissRequest = { showBranchDropdown = false }
                    ) {
                        branchOptions.forEach { branch ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = branch.label,
                                        fontSize = 13.sp,
                                        fontWeight = if (branch.code == selectedBranchCode) FontWeight.Bold else FontWeight.Normal,
                                        color = if (branch.code == selectedBranchCode) CarvoNavyPrimary else CarvoTextPrimary
                                    )
                                },
                                onClick = {
                                    selectedBranchCode = branch.code
                                    showBranchDropdown = false
                                }
                            )
                        }
                    }
                }
            }

            // 2. TOPLAM SATIŞ & TOPLAM GELİR KARTLARI (GERÇEK DB TOPLAMLARI)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Card(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = CarvoCardSurface),
                    border = BorderStroke(1.dp, CarvoBorder.copy(alpha = 0.7f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("Toplam Satış", color = CarvoTextSecondary, fontSize = 12.sp)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "$displayedSalesCount Adet",
                            color = CarvoNavyPrimary,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = liveSales?.growthLabel?.ifBlank { "Canlı veri" } ?: "Yükleniyor...",
                            color = if (liveSales?.growthPositive != false) CarvoSuccessGreen else Color(0xFFC62828),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Card(
                    modifier = Modifier.weight(1.15f),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = CarvoCardSurface),
                    border = BorderStroke(1.dp, CarvoBorder.copy(alpha = 0.7f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("Toplam Gelir", color = CarvoTextSecondary, fontSize = 12.sp)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = formatTryCurrency(displayedTurnover),
                            color = CarvoNavyPrimary,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        val margin = liveSales?.profitMarginPct ?: 0.0
                        val days = liveSales?.avgDaysToSell ?: 0.0
                        Text(
                            text = if (displayedSalesCount > 0) "Ort. Kâr %$margin • ${days.toInt()} gün" else "Satış bekleniyor",
                            color = CarvoSuccessGreen,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // 3. AYLIK SATIŞ TRENDİ (GERÇEK 6 AYLIK ADET & CİRO GRAFİĞİ)
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = CarvoCardSurface),
                border = BorderStroke(1.dp, CarvoBorder.copy(alpha = 0.7f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Aylık Satış Trendi",
                            color = CarvoNavyPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = liveSales?.peakLabel?.ifBlank { "" } ?: "",
                            color = CarvoTextSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // Küçük lejant: Altın = Adet, Lacivert = Ciro
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(CarvoGoldAccent)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Satış Adedi", color = CarvoTextSecondary, fontSize = 10.5.sp)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(CarvoNavyDark)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Ciro (TL)", color = CarvoTextSecondary, fontSize = 10.5.sp)
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    if (trendPoints.isEmpty() || trendPoints.all { it.salesCount == 0 }) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(130.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Seçili şube için son 6 ayda satış kaydı bulunmuyor.",
                                color = CarvoTextSecondary,
                                fontSize = 12.sp,
                                textAlign = TextAlign.Center
                            )
                        }
                    } else {
                        MonthlyDualBarTrendChart(
                            goldValues = trendPoints.map { it.barCountRatio },
                            navyValues = trendPoints.map { it.barRevenueRatio },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(145.dp)
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceAround
                        ) {
                            trendPoints.forEach { pt ->
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = pt.month,
                                        color = CarvoNavyPrimary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "${pt.salesCount}",
                                        color = CarvoTextSecondary,
                                        fontSize = 10.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 4. EN ÇOK SATAN MARKALAR (GERÇEK DONUT GRAFİK)
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = CarvoCardSurface),
                border = BorderStroke(1.dp, CarvoBorder.copy(alpha = 0.7f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "En Çok Satan Markalar",
                        color = CarvoNavyPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    if (brandSlices.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 20.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Bu şube ve dönem için satılan marka verisi bulunmuyor.",
                                color = CarvoTextSecondary,
                                fontSize = 12.sp,
                                textAlign = TextAlign.Center
                            )
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            BrandDonutChart(
                                slices = brandSlices,
                                modifier = Modifier.size(134.dp)
                            )

                            Spacer(modifier = Modifier.width(12.dp))

                            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                                brandSlices.forEach { slice ->
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(13.dp)
                                                .clip(RoundedCornerShape(3.dp))
                                                .background(slice.color)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "%${slice.percent}",
                                            color = CarvoNavyPrimary,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.5.sp
                                        )
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text(
                                            text = "${slice.brand} (${slice.count})",
                                            color = CarvoTextPrimary,
                                            fontSize = 12.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 5. YAPAY ZEKA ANALİZ NOTU (CANLI VERİTABANI ÖZETİ)
            Text(
                text = "Yapay Zeka Analiz Notu",
                color = CarvoNavyPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color(0xFFFAF0D7),
                border = BorderStroke(1.dp, CarvoGoldAccent.copy(alpha = 0.65f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = CarvoNavyPrimary,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.SmartToy,
                                contentDescription = "Carvo AI",
                                tint = CarvoGoldAccent,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = liveSales?.aiNote?.ifBlank { "Veritabanı analiz ediliyor..." }
                            ?: "Veritabanı analiz ediliyor...",
                        color = CarvoNavyPrimary,
                        fontSize = 12.sp,
                        lineHeight = 16.5.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@Composable
private fun MonthlyDualBarTrendChart(
    goldValues: List<Float>,
    navyValues: List<Float>,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val count = minOf(goldValues.size, navyValues.size)
        if (count == 0) return@Canvas

        val w = size.width
        val h = size.height
        val slotW = w / count
        val barW = (slotW * 0.27f).coerceAtMost(16.dp.toPx())
        val gap = 3.dp.toPx()
        val topPad = 10.dp.toPx()
        val usableH = h - topPad

        val trendPoints = mutableListOf<Offset>()

        for (i in 0 until count) {
            val centerX = slotW * i + slotW / 2f
            val gRaw = goldValues[i]
            val nRaw = navyValues[i]
            val gH = if (gRaw <= 0f) 4.dp.toPx() else usableH * gRaw.coerceIn(0.08f, 1f)
            val nH = if (nRaw <= 0f) 4.dp.toPx() else usableH * nRaw.coerceIn(0.08f, 1f)

            drawRoundRect(
                color = if (gRaw <= 0f) CarvoGoldAccent.copy(alpha = 0.25f) else CarvoGoldAccent,
                topLeft = Offset(centerX - barW - gap / 2f, h - gH),
                size = Size(barW, gH),
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
            )
            drawRoundRect(
                color = if (nRaw <= 0f) CarvoNavyDark.copy(alpha = 0.2f) else CarvoNavyDark,
                topLeft = Offset(centerX + gap / 2f, h - nH),
                size = Size(barW, nH),
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
            )

            trendPoints.add(Offset(centerX, h - ((gH + nH) / 2f)))
        }

        if (trendPoints.size >= 2) {
            val linePath = Path().apply {
                moveTo(trendPoints.first().x, trendPoints.first().y)
                for (i in 1 until trendPoints.size) {
                    lineTo(trendPoints[i].x, trendPoints[i].y)
                }
            }
            val areaPath = Path().apply {
                addPath(linePath)
                lineTo(trendPoints.last().x, h)
                lineTo(trendPoints.first().x, h)
                close()
            }
            drawPath(
                path = areaPath,
                brush = Brush.verticalGradient(
                    colors = listOf(CarvoNavyPrimary.copy(alpha = 0.12f), Color.Transparent)
                )
            )
            drawPath(
                path = linePath,
                color = CarvoNavyDark,
                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
            )
        }

        drawLine(
            color = CarvoDivider,
            start = Offset(0f, h),
            end = Offset(w, h),
            strokeWidth = 1.dp.toPx()
        )
    }
}

@Composable
private fun BrandDonutChart(
    slices: List<BrandSlice>,
    modifier: Modifier = Modifier
) {
    val total = slices.sumOf { it.percent }.coerceAtLeast(1)
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeWidth = 28.dp.toPx()
            val inset = strokeWidth / 2f
            val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
            var startAngle = -90f

            slices.forEach { slice ->
                val sweep = (slice.percent.toFloat() / total) * 360f
                drawArc(
                    color = slice.color,
                    startAngle = startAngle,
                    sweepAngle = (sweep - if (slices.size > 1) 2f else 0f).coerceAtLeast(1f),
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = strokeWidth)
                )
                startAngle += sweep
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "%${slices.firstOrNull()?.percent ?: 0}",
                color = CarvoNavyPrimary,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 16.sp
            )
            Text(
                text = slices.firstOrNull()?.brand ?: "-",
                color = CarvoTextSecondary,
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
