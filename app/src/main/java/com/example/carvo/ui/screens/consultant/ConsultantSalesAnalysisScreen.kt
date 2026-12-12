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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.carvo.ui.navigation.Screen
import com.example.carvo.ui.theme.*
import com.example.carvo.ui.viewmodel.CarvoViewModel
import com.example.carvo.ui.viewmodel.ConsultantViewModel
import kotlin.math.roundToInt

private data class BrandSlice(
    val brand: String,
    val percent: Int,
    val color: Color
)

private data class BranchSalesProfile(
    val code: String,
    val label: String,
    val shareFactor: Double,
    val growthLabel: String,
    val peakNote: String,
    val goldBars: List<Float>,
    val navyBars: List<Float>,
    val aiHighlight: String
)

/**
 * Satış Danışmanı (CONSULTANT) Satış Analizi Ekranı — Görsel Mockup Uyumlu
 * Şube Seçici + Aylık Satış Trendi (Çift Sütun + Çizgi Grafik) & En Çok Satan Markalar (Halka Grafik)
 * Dosya Sahibi: Nehir Akca (feat/consultant-panel)
 */
@Composable
fun ConsultantSalesAnalysisScreen(
    viewModel: CarvoViewModel,
    consultantViewModel: ConsultantViewModel,
    onNavigateBack: () -> Unit,
    onNavigateTab: (String) -> Unit
) {
    val sales by viewModel.salesAnalytics.collectAsState()
    val notifications by consultantViewModel.notifications.collectAsState()
    val unreadCount = notifications.count { !it.isRead }

    var selectedMonth by remember { mutableStateOf("Ekim 2026") }
    var showMonthDropdown by remember { mutableStateOf(false) }

    val branches = remember {
        listOf(
            BranchSalesProfile(
                code = "ALL",
                label = "Tüm Şubeler",
                shareFactor = 1.0,
                growthLabel = "Geçen aya göre ↗ %12,5",
                peakNote = "En Yüksek: 22 Adet (Eylül)",
                goldBars = listOf(0.35f, 0.62f, 0.48f, 0.78f, 0.94f, 0.76f),
                navyBars = listOf(0.40f, 0.56f, 0.52f, 0.66f, 1.00f, 0.68f),
                aiHighlight = "SUV segmentindeki araçlar toplam satışın %55'ini oluşturarak en çok tercih edilen kategori oldu."
            ),
            BranchSalesProfile(
                code = "CRV-MERKEZ-01",
                label = "Merkez Şube",
                shareFactor = 0.34,
                growthLabel = "Geçen aya göre ↗ %15,2",
                peakNote = "En Yüksek: 9 Adet (Eylül)",
                goldBars = listOf(0.42f, 0.66f, 0.54f, 0.80f, 0.96f, 0.82f),
                navyBars = listOf(0.46f, 0.60f, 0.58f, 0.72f, 1.00f, 0.74f),
                aiHighlight = "Merkez Şube'de premium sedan ve SUV satışları hedeflerin %15 üzerinde gerçekleşti."
            ),
            BranchSalesProfile(
                code = "CRV-MASLAK-02",
                label = "Maslak Şube",
                shareFactor = 0.28,
                growthLabel = "Geçen aya göre ↗ %11,8",
                peakNote = "En Yüksek: 7 Adet (Eylül)",
                goldBars = listOf(0.30f, 0.58f, 0.50f, 0.74f, 0.90f, 0.72f),
                navyBars = listOf(0.36f, 0.52f, 0.48f, 0.68f, 0.94f, 0.66f),
                aiHighlight = "Maslak Şube'de otomatik vites ve düşük km araçlarda hızlı satış devir hızı öne çıktı."
            ),
            BranchSalesProfile(
                code = "CRV-KADIKOY-03",
                label = "Kadıköy Şube",
                shareFactor = 0.16,
                growthLabel = "Geçen aya göre ↗ %9,4",
                peakNote = "En Yüksek: 5 Adet (Ağustos)",
                goldBars = listOf(0.38f, 0.54f, 0.60f, 0.84f, 0.76f, 0.68f),
                navyBars = listOf(0.40f, 0.50f, 0.56f, 0.88f, 0.72f, 0.64f),
                aiHighlight = "Kadıköy Şube'de kompakt hatchback ve hibrit araç talebi geçen aya göre belirgin arttı."
            ),
            BranchSalesProfile(
                code = "CRV-ANKARA-04",
                label = "Ankara Şube",
                shareFactor = 0.12,
                growthLabel = "Geçen aya göre ↗ %8,1",
                peakNote = "En Yüksek: 4 Adet (Eylül)",
                goldBars = listOf(0.28f, 0.48f, 0.44f, 0.66f, 0.82f, 0.62f),
                navyBars = listOf(0.32f, 0.44f, 0.46f, 0.60f, 0.86f, 0.58f),
                aiHighlight = "Ankara Şube'de dizel ve aile sedanı segmentinde kurumsal filo talepleri ağırlıktaydı."
            ),
            BranchSalesProfile(
                code = "CRV-IZMIR-05",
                label = "İzmir Şube",
                shareFactor = 0.10,
                growthLabel = "Geçen aya göre ↗ %10,6",
                peakNote = "En Yüksek: 4 Adet (Ekim)",
                goldBars = listOf(0.30f, 0.46f, 0.52f, 0.64f, 0.74f, 0.86f),
                navyBars = listOf(0.34f, 0.42f, 0.50f, 0.62f, 0.70f, 0.90f),
                aiHighlight = "İzmir Şube'de bireysel nakit ve takaslı SUV alımlarında istikrarlı büyüme gözlendi."
            )
        )
    }

    var selectedBranchIndex by remember { mutableStateOf(0) }
    var showBranchDropdown by remember { mutableStateOf(false) }

    val monthsList = listOf("Ekim 2026", "Eylül 2026", "Ağustos 2026", "Temmuz 2026")
    val activeBranch = branches[selectedBranchIndex]

    LaunchedEffect(Unit) {
        viewModel.fetchSalesAnalytics()
    }

    val baseSalesCount = sales?.monthlySalesCount ?: 18
    val baseTurnover = sales?.monthlyTurnover ?: 32450000.0
    val displayedSalesCount = maxOf(1, (baseSalesCount * activeBranch.shareFactor).roundToInt())
    val displayedTurnover = baseTurnover * activeBranch.shareFactor

    val brandSlices = remember(sales) {
        val palette = listOf(
            CarvoGoldAccent,
            CarvoNavyDark,
            Color(0xFF1D6FA5),
            Color(0xFF94A3B8)
        )
        val fromApi = sales?.topSellingBrands.orEmpty()
        if (fromApi.size >= 2) {
            val mapped = fromApi.take(3).mapIndexed { idx, stat ->
                BrandSlice(stat.brand, stat.sharePercent.coerceAtLeast(5), palette[idx % palette.size])
            }
            val used = mapped.sumOf { it.percent }
            if (used < 100) {
                mapped + BrandSlice("Diğer", 100 - used, palette[3])
            } else mapped
        } else {
            listOf(
                BrandSlice("Volkswagen", 35, palette[0]),
                BrandSlice("Peugeot", 25, palette[1]),
                BrandSlice("Renault", 20, palette[2]),
                BrandSlice("Diğer", 20, palette[3])
            )
        }
    }

    Scaffold(
        containerColor = CarvoBackground,
        topBar = {
            ConsultantCurvedHeader(
                title = "Satış Analizi",
                titleColor = CarvoGoldAccent,
                onNavigateBack = onNavigateBack
            )
        },
        bottomBar = {
            ConsultantBottomBar(
                currentRoute = Screen.Home.route,
                unreadNotificationCount = unreadCount,
                onNavigateTab = onNavigateTab
            )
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
            // 1. SATIŞ PERFORMANSI BAŞLIK & AY + ŞUBE SEÇİCİLER
            Text(
                text = "Satış Performansı",
                color = CarvoNavyPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Ay Seçici Dropdown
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
                                text = selectedMonth,
                                color = CarvoNavyPrimary,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Icon(Icons.Default.KeyboardArrowDown, contentDescription = null, tint = CarvoTextSecondary, modifier = Modifier.size(18.dp))
                        }
                    }

                    DropdownMenu(
                        expanded = showMonthDropdown,
                        onDismissRequest = { showMonthDropdown = false }
                    ) {
                        monthsList.forEach { m ->
                            DropdownMenuItem(
                                text = { Text(m, fontSize = 13.sp) },
                                onClick = {
                                    selectedMonth = m
                                    showMonthDropdown = false
                                }
                            )
                        }
                    }
                }

                // Şube Seçici Dropdown (Tüm Şubeler, Merkez, Maslak, Kadıköy, Ankara, İzmir)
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
                                    text = activeBranch.label,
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
                        branches.forEachIndexed { idx, branch ->
                            DropdownMenuItem(
                                text = {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = branch.label,
                                            fontSize = 13.sp,
                                            fontWeight = if (idx == selectedBranchIndex) FontWeight.Bold else FontWeight.Normal,
                                            color = if (idx == selectedBranchIndex) CarvoNavyPrimary else CarvoTextPrimary
                                        )
                                    }
                                },
                                onClick = {
                                    selectedBranchIndex = idx
                                    showBranchDropdown = false
                                }
                            )
                        }
                    }
                }
            }

            // 2. TOPLAM SATIŞ & TOPLAM GELİR KARTLARI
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
                            text = activeBranch.growthLabel,
                            color = CarvoSuccessGreen,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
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
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = "↗ Geçen aya göre artış",
                            color = CarvoSuccessGreen,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            // 3. AYLIK SATIŞ TRENDİ (ÇİFT SÜTUN + TREND ÇİZGİSİ)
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
                            text = activeBranch.peakNote,
                            color = CarvoTextSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    MonthlyDualBarTrendChart(
                        goldValues = activeBranch.goldBars,
                        navyValues = activeBranch.navyBars,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(145.dp)
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceAround
                    ) {
                        listOf("May", "Haz", "Tem", "Ağu", "Eyl", "Eki").forEach { m ->
                            Text(
                                text = m,
                                color = CarvoTextSecondary,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }

            // 4. EN ÇOK SATAN MARKALAR (DONUT GRAFİK)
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
                                        text = slice.brand,
                                        color = CarvoTextPrimary,
                                        fontSize = 12.5.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 5. YAPAY ZEKA ANALİZ NOTU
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
                        text = "$selectedMonth — ${activeBranch.label}: ${activeBranch.aiHighlight}",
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
            val gH = usableH * goldValues[i].coerceIn(0.05f, 1f)
            val nH = usableH * navyValues[i].coerceIn(0.05f, 1f)

            drawRoundRect(
                color = CarvoGoldAccent,
                topLeft = Offset(centerX - barW - gap / 2f, h - gH),
                size = Size(barW, gH),
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
            )
            drawRoundRect(
                color = CarvoNavyDark,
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
                    sweepAngle = (sweep - 2f).coerceAtLeast(1f),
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
                text = "%${slices.firstOrNull()?.percent ?: 35}",
                color = CarvoNavyPrimary,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 16.sp
            )
            Text(
                text = slices.firstOrNull()?.brand ?: "Carvo",
                color = CarvoTextSecondary,
                fontSize = 10.sp
            )
        }
    }
}
