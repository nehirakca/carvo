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
import androidx.compose.ui.geometry.Offset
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

private data class MarketVehicleProfile(
    val title: String,
    val shortTitle: String,
    val avgPrice: Double,
    val minPrice: Double,
    val maxPrice: Double,
    val trendPct: String,
    val avgDays: Int,
    val demandScore: String,
    val points: List<Float>,
    val aiNote: String
)

/**
 * Satış Danışmanı (CONSULTANT) Piyasa Analizi Ekranı — Görsel Mockup Uyumlu
 * Dosya Sahibi: Nehir Akca (feat/consultant-panel)
 */
@Composable
fun ConsultantMarketAnalysisScreen(
    viewModel: CarvoViewModel,
    consultantViewModel: ConsultantViewModel,
    onNavigateBack: () -> Unit,
    onNavigateTab: (String) -> Unit
) {
    val market by viewModel.marketAnalytics.collectAsState()
    val notifications by consultantViewModel.notifications.collectAsState()
    val unreadCount = notifications.count { !it.isRead }

    LaunchedEffect(Unit) {
        viewModel.fetchMarketAnalytics()
    }

    val vehicleProfiles = remember(market) {
        val liveTrend = market?.indexChangeMonthly ?: "+%4,2"
        listOf(
            MarketVehicleProfile(
                title = "Volkswagen Tiguan (2020-2022)",
                shortTitle = "2020 Volkswagen Tiguan için",
                avgPrice = 1780000.0,
                minPrice = 1550000.0,
                maxPrice = 1950000.0,
                trendPct = liveTrend.replace("+", "+%").replace("+%%", "+%"),
                avgDays = 18,
                demandScore = "Yüksek (8.2/10)",
                points = listOf(0.28f, 0.56f, 0.42f, 0.72f, 0.58f, 0.86f),
                aiNote = "Talep yüksek seyrediyor. Önümüzdeki 1-2 ay boyunca fiyat istikrarının korunması bekleniyor. Alım/satım için uygun bir dönem."
            ),
            MarketVehicleProfile(
                title = "Peugeot 3008 (2020-2023)",
                shortTitle = "2021 Peugeot 3008 için",
                avgPrice = 1640000.0,
                minPrice = 1450000.0,
                maxPrice = 1820000.0,
                trendPct = "+%3,6",
                avgDays = 15,
                demandScore = "Çok Yüksek (8.7/10)",
                points = listOf(0.32f, 0.48f, 0.54f, 0.66f, 0.70f, 0.88f),
                aiNote = "SUV segmentinde en hızlı dönen modellerden biri. Hatasız ve düşük km örnekler ortalama 2 haftada alıcı buluyor."
            ),
            MarketVehicleProfile(
                title = "BMW 320i (2020-2022)",
                shortTitle = "2021 BMW 320i için",
                avgPrice = 2480000.0,
                minPrice = 2190000.0,
                maxPrice = 2780000.0,
                trendPct = "+%2,9",
                avgDays = 21,
                demandScore = "Yüksek (7.9/10)",
                points = listOf(0.38f, 0.52f, 0.48f, 0.64f, 0.62f, 0.79f),
                aiNote = "M Sport paketli araçlarda fiyat tutunması yüksek. Boyasız örneklerde pazarlık payı %2-3 bandında kalıyor."
            ),
            MarketVehicleProfile(
                title = "Renault Megane (2020-2023)",
                shortTitle = "2022 Renault Megane için",
                avgPrice = 1190000.0,
                minPrice = 1040000.0,
                maxPrice = 1350000.0,
                trendPct = "+%3,1",
                avgDays = 12,
                demandScore = "Çok Yüksek (9.0/10)",
                points = listOf(0.40f, 0.55f, 0.50f, 0.68f, 0.74f, 0.85f),
                aiNote = "Filo ve bireysel talebi dengeli. Carvo portföyünde en yüksek likiditeye sahip C-Sedan modeli."
            )
        )
    }

    var selectedProfileIndex by remember { mutableStateOf(0) }
    var showModelDropdown by remember { mutableStateOf(false) }
    var selectedRegion by remember { mutableStateOf("Tüm Türkiye") }
    var selectedPeriod by remember { mutableStateOf("Son 6 Ay") }

    val regions = listOf("Tüm Türkiye", "İstanbul", "Ankara", "İzmir")
    val periods = listOf("Son 3 Ay", "Son 6 Ay", "Son 1 Yıl")
    val activeProfile = vehicleProfiles[selectedProfileIndex]

    Scaffold(
        containerColor = CarvoBackground,
        topBar = {
            ConsultantCurvedHeader(
                title = "Piyasa Analizi",
                titleColor = CarvoGoldAccent,
                onNavigateBack = onNavigateBack,
                trailingContent = {
                    IconButton(onClick = { showModelDropdown = true }) {
                        Icon(
                            imageVector = Icons.Default.Tune,
                            contentDescription = "Filtre",
                            tint = CarvoGoldAccent
                        )
                    }
                }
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
            // 1. ANALİZ EDİLECEK ARAÇ SEÇİCİ
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Analiz Edilecek Araç",
                    color = CarvoNavyPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )

                Box {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = CarvoCardSurface,
                        border = BorderStroke(1.dp, CarvoBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showModelDropdown = true }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = activeProfile.title,
                                color = CarvoNavyPrimary,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Icon(
                                imageVector = Icons.Default.KeyboardArrowDown,
                                contentDescription = null,
                                tint = CarvoTextSecondary
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = showModelDropdown,
                        onDismissRequest = { showModelDropdown = false }
                    ) {
                        vehicleProfiles.forEachIndexed { idx, profile ->
                            DropdownMenuItem(
                                text = { Text(profile.title, color = CarvoNavyPrimary, fontSize = 13.sp) },
                                onClick = {
                                    selectedProfileIndex = idx
                                    showModelDropdown = false
                                }
                            )
                        }
                    }
                }

                // Bölge & Dönem Seçim Çipleri
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = CarvoCardSurface,
                        border = BorderStroke(1.dp, CarvoBorder),
                        modifier = Modifier.clickable {
                            val nextIdx = (regions.indexOf(selectedRegion) + 1) % regions.size
                            selectedRegion = regions[nextIdx]
                        }
                    ) {
                        Text(
                            text = selectedRegion,
                            color = CarvoNavyPrimary,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFFEDF1F7),
                        border = BorderStroke(1.2.dp, CarvoNavyPrimary),
                        modifier = Modifier.clickable {
                            val nextIdx = (periods.indexOf(selectedPeriod) + 1) % periods.size
                            selectedPeriod = periods[nextIdx]
                        }
                    ) {
                        Text(
                            text = selectedPeriod,
                            color = CarvoNavyPrimary,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            // 2. FİYAT DEĞİŞİM TRENDİ GRAFİK KARTI (Mockup Image 2)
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
                        verticalAlignment = Alignment.Top
                    ) {
                        Column {
                            Text(
                                text = "Fiyat Değişim Trendi ($selectedPeriod)",
                                color = CarvoNavyPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Ort. Fiyat: ${formatTryCurrency(activeProfile.avgPrice)}",
                                color = CarvoTextSecondary,
                                fontSize = 12.sp
                            )
                        }
                        Text(
                            text = "↗ ${activeProfile.trendPct}",
                            color = CarvoSuccessGreen,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Altın + Lacivert Kavisli Alan Grafiği
                    MarketTrendAreaChart(
                        values = activeProfile.points,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(135.dp)
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    val months = listOf("May", "Haz", "Tem", "Ağu", "Eyl", "Eki")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        months.forEach { m ->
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

            // 3. İKİLİ KPI KARTLARI (Ortalama Satış Süresi & Piyasa Talep Endeksi)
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
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "Ortalama Satış Süresi",
                            color = CarvoTextSecondary,
                            fontSize = 11.5.sp
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = CarvoSuccessGreen
                            ) {
                                Text(
                                    text = "Aktif",
                                    color = Color.White,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "${activeProfile.avgDays} Gün",
                                color = CarvoNavyPrimary,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }

                Card(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = CarvoCardSurface),
                    border = BorderStroke(1.dp, CarvoBorder.copy(alpha = 0.7f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "Piyasa Talep Endeksi",
                            color = CarvoTextSecondary,
                            fontSize = 11.5.sp
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Equalizer,
                                contentDescription = null,
                                tint = CarvoGoldAccent,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = activeProfile.demandScore,
                                color = CarvoNavyPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // 4. FİYAT DAĞILIMI KARTI
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = CarvoCardSurface),
                border = BorderStroke(1.dp, CarvoBorder.copy(alpha = 0.7f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "Fiyat Dağılımı",
                        color = CarvoNavyPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = activeProfile.shortTitle,
                        color = CarvoTextSecondary,
                        fontSize = 11.5.sp
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    // Lacivert -> Altın -> Lacivert Fiyat Aralığı Çubuğu + Orta İşaretçi
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(20.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(CarvoNavyPrimary, CarvoGoldAccent, CarvoNavyPrimary)
                                    )
                                )
                        )
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .height(18.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(CarvoNavyDark)
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(horizontalAlignment = Alignment.Start) {
                            Text("En Düşük:", color = CarvoTextSecondary, fontSize = 11.sp)
                            Text(
                                text = formatTryCurrency(activeProfile.minPrice),
                                color = CarvoNavyPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Ortalama:", color = CarvoTextSecondary, fontSize = 11.sp)
                            Text(
                                text = formatTryCurrency(activeProfile.avgPrice),
                                color = CarvoNavyPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("En Yüksek:", color = CarvoTextSecondary, fontSize = 11.sp)
                            Text(
                                text = formatTryCurrency(activeProfile.maxPrice),
                                color = CarvoNavyPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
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
                        text = activeProfile.aiNote,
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
private fun MarketTrendAreaChart(
    values: List<Float>,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        if (values.size < 2) return@Canvas
        val w = size.width
        val h = size.height
        val topPad = 10.dp.toPx()
        val bottomPad = 8.dp.toPx()
        val usableH = h - topPad - bottomPad
        val stepX = w / (values.size - 1)

        val pts = values.mapIndexed { idx, v ->
            Offset(idx * stepX, topPad + usableH * (1f - v.coerceIn(0f, 1f)))
        }

        val linePath = Path().apply {
            moveTo(pts.first().x, pts.first().y)
            for (i in 0 until pts.size - 1) {
                val midX = (pts[i].x + pts[i + 1].x) / 2f
                cubicTo(midX, pts[i].y, midX, pts[i + 1].y, pts[i + 1].x, pts[i + 1].y)
            }
        }

        val fillPath = Path().apply {
            addPath(linePath)
            lineTo(pts.last().x, h)
            lineTo(pts.first().x, h)
            close()
        }

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(
                    CarvoGoldAccent.copy(alpha = 0.28f),
                    CarvoNavyLight.copy(alpha = 0.14f),
                    Color.Transparent
                )
            )
        )

        // Alt gölge lacivert çizgi
        drawPath(
            path = linePath,
            color = CarvoNavyPrimary.copy(alpha = 0.7f),
            style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
        )
        // Üst parlak altın çizgi
        drawPath(
            path = linePath,
            color = CarvoGoldAccent,
            style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
        )
    }
}
