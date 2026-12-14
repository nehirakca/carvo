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
import androidx.compose.ui.geometry.Offset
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
import com.example.carvo.data.model.LiveMarketModelOption
import com.example.carvo.ui.components.CarvoBottomBar
import com.example.carvo.ui.navigation.Screen
import com.example.carvo.ui.theme.*
import com.example.carvo.ui.viewmodel.CarvoViewModel
import com.example.carvo.ui.viewmodel.ConsultantViewModel

/**
 * Satış Danışmanı (CONSULTANT) Piyasa Analizi Ekranı — %100 Veritabanı Kaynaklı Canlı Veriler
 * GET /api/consultant/analytics/market?model=...&region=...&months=...
 * Dosya Sahibi: Nehir Akca (feat/consultant-panel)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConsultantMarketAnalysisScreen(
    viewModel: CarvoViewModel,
    consultantViewModel: ConsultantViewModel,
    onNavigateBack: () -> Unit,
    onNavigateTab: (String) -> Unit
) {
    val currentUser by viewModel.currentUser.collectAsState()
    val isAdmin = currentUser?.role == "ADMIN"
    val liveMarket by consultantViewModel.liveMarketAnalytics.collectAsState()
    val isLoading by consultantViewModel.isLoadingLiveMarket.collectAsState()
    val notifications by consultantViewModel.notifications.collectAsState()
    val unreadCount = notifications.count { !it.isRead }

    var selectedModelKey by remember { mutableStateOf("ALL") }
    var selectedRegion by remember { mutableStateOf("Tüm Türkiye") }
    var selectedMonths by remember { mutableStateOf(6) }
    var showModelDropdown by remember { mutableStateOf(false) }
    var showRegionDropdown by remember { mutableStateOf(false) }

    val periodOptions = listOf(3 to "Son 3 Ay", 6 to "Son 6 Ay", 12 to "Son 1 Yıl")

    LaunchedEffect(selectedModelKey, selectedRegion, selectedMonths) {
        consultantViewModel.fetchLiveMarketAnalytics(
            model = selectedModelKey,
            region = selectedRegion,
            months = selectedMonths
        )
    }

    val modelOptions = liveMarket?.availableModels?.takeIf { it.isNotEmpty() }
        ?: listOf(LiveMarketModelOption("ALL", "Tüm Portföy", 0))
    val regionOptions = liveMarket?.availableRegions?.takeIf { it.isNotEmpty() }
        ?: listOf("Tüm Türkiye")

    val activeModelLabel = modelOptions.find { it.key == selectedModelKey }?.label
        ?: liveMarket?.selectedModelLabel
        ?: "Tüm Portföy"
    val activePeriodLabel = periodOptions.find { it.first == selectedMonths }?.second ?: "Son 6 Ay"

    val trendPoints = liveMarket?.priceTrend.orEmpty()
    val priceMin = liveMarket?.priceMin ?: 0.0
    val priceAvg = liveMarket?.priceAvg ?: 0.0
    val priceMax = liveMarket?.priceMax ?: 0.0
    val vehicleCount = liveMarket?.vehicleCount ?: 0

    Scaffold(
        containerColor = CarvoBackground,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Piyasa Analizi",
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
                    currentRoute = Screen.MarketAnalysis.route,
                    unreadNotificationCount = unreadCount,
                    onNavigateTab = onNavigateTab
                )
            } else {
                ConsultantBottomBar(
                    currentRoute = Screen.MarketAnalysis.route,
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
            // 1. ANALİZ EDİLECEK ARAÇ SEÇİCİ (VERİTABANINDAN DİNAMİK)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Analiz Edilecek Araç",
                        color = CarvoNavyPrimary,
                        fontSize = 14.sp,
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
                                text = activeModelLabel,
                                color = CarvoNavyPrimary,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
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
                        modelOptions.forEach { option ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = if (option.key == "ALL") option.label else "${option.label} • ${option.count} araç",
                                        color = if (option.key == selectedModelKey) CarvoNavyPrimary else CarvoTextPrimary,
                                        fontWeight = if (option.key == selectedModelKey) FontWeight.Bold else FontWeight.Normal,
                                        fontSize = 13.sp
                                    )
                                },
                                onClick = {
                                    selectedModelKey = option.key
                                    showModelDropdown = false
                                }
                            )
                        }
                    }
                }

                // Bölge & Dönem Seçiciler (Veritabanındaki gerçek şehirler)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Box {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = CarvoCardSurface,
                            border = BorderStroke(1.dp, CarvoBorder),
                            modifier = Modifier.clickable { showRegionDropdown = true }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = selectedRegion,
                                    color = CarvoNavyPrimary,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Medium
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.Default.KeyboardArrowDown,
                                    contentDescription = null,
                                    tint = CarvoTextSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        DropdownMenu(
                            expanded = showRegionDropdown,
                            onDismissRequest = { showRegionDropdown = false }
                        ) {
                            regionOptions.forEach { region ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = region,
                                            fontSize = 13.sp,
                                            fontWeight = if (region == selectedRegion) FontWeight.Bold else FontWeight.Normal,
                                            color = CarvoNavyPrimary
                                        )
                                    },
                                    onClick = {
                                        selectedRegion = region
                                        showRegionDropdown = false
                                    }
                                )
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFFEDF1F7),
                        border = BorderStroke(1.2.dp, CarvoNavyPrimary),
                        modifier = Modifier.clickable {
                            val idx = periodOptions.indexOfFirst { it.first == selectedMonths }
                            selectedMonths = periodOptions[(idx + 1) % periodOptions.size].first
                        }
                    ) {
                        Text(
                            text = activePeriodLabel,
                            color = CarvoNavyPrimary,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            // 2. FİYAT DEĞİŞİM TRENDİ GRAFİK KARTI (GERÇEK VERİTABANI EĞRİSİ)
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
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = liveMarket?.chartTitle ?: "Fiyat Değişim Trendi ($activePeriodLabel)",
                                color = CarvoNavyPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = if (vehicleCount > 0) "Ort. Fiyat: ${formatTryCurrency(priceAvg)} ($vehicleCount araç)" else "Kayıt bulunamadı",
                                color = CarvoTextSecondary,
                                fontSize = 12.sp
                            )
                        }
                        val isPositive = liveMarket?.trendPositive != false
                        Text(
                            text = "${if (isPositive) "↗" else "↘"} ${liveMarket?.trendPctLabel ?: "%0,0"}",
                            color = if (isPositive) CarvoSuccessGreen else Color(0xFFC62828),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    if (trendPoints.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(120.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Seçtiğiniz şehirde bu model için henüz aktif ilan bulunmuyor. \"Tüm Türkiye\" seçeneğiyle genel piyasa verilerini inceleyebilirsiniz.",
                                color = CarvoTextSecondary,
                                fontSize = 12.sp,
                                textAlign = TextAlign.Center
                            )
                        }
                    } else {
                        val chartValues = if (trendPoints.size == 1) {
                            listOf(trendPoints.first().normalized, trendPoints.first().normalized)
                        } else {
                            trendPoints.map { it.normalized }
                        }

                        MarketTrendAreaChart(
                            values = chartValues,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(135.dp)
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            trendPoints.forEach { pt ->
                                Text(
                                    text = pt.label,
                                    color = CarvoTextSecondary,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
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
                                    text = "Canlı",
                                    color = Color.White,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "${liveMarket?.avgSaleDays ?: 0} Gün",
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
                                text = liveMarket?.demandLabel ?: "Veri Yok",
                                color = CarvoNavyPrimary,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // 4. FİYAT DAĞILIMI KARTI (GERÇEK MIN / ORT / MAKS)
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
                        text = "$activeModelLabel • $selectedRegion",
                        color = CarvoTextSecondary,
                        fontSize = 11.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    val avgMarkerRatio = if (priceMax > priceMin) {
                        ((priceAvg - priceMin) / (priceMax - priceMin)).toFloat().coerceIn(0.08f, 0.92f)
                    } else {
                        0.5f
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(CarvoNavyLight, CarvoGoldAccent, CarvoNavyPrimary)
                                    )
                                )
                        )
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val mx = size.width * avgMarkerRatio
                            drawLine(
                                color = CarvoNavyDark,
                                start = Offset(mx, 0f),
                                end = Offset(mx, size.height),
                                strokeWidth = 2.5.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(horizontalAlignment = Alignment.Start) {
                            Text("En Düşük:", color = CarvoTextSecondary, fontSize = 11.sp)
                            Text(
                                text = formatTryCurrency(priceMin),
                                color = CarvoNavyPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.5.sp
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Ortalama:", color = CarvoTextSecondary, fontSize = 11.sp)
                            Text(
                                text = formatTryCurrency(priceAvg),
                                color = CarvoNavyPrimary,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 11.5.sp
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("En Yüksek:", color = CarvoTextSecondary, fontSize = 11.sp)
                            Text(
                                text = formatTryCurrency(priceMax),
                                color = CarvoNavyPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.5.sp
                            )
                        }
                    }
                }
            }

            // 5. YAPAY ZEKA ANALİZ NOTU (CANLI DB ÖZETİ)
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
                        text = liveMarket?.aiNote?.ifBlank { "Veritabanı analiz ediliyor..." }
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
private fun MarketTrendAreaChart(
    values: List<Float>,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        if (values.size < 2) return@Canvas
        val w = size.width
        val h = size.height
        val padTop = 10.dp.toPx()
        val padBottom = 6.dp.toPx()
        val usableH = h - padTop - padBottom
        val stepX = w / (values.size - 1)

        val pts = values.mapIndexed { idx, v ->
            val clamped = v.coerceIn(0.05f, 1f)
            Offset(idx * stepX, padTop + usableH * (1f - clamped))
        }

        val curvePath = Path().apply {
            moveTo(pts.first().x, pts.first().y)
            for (i in 0 until pts.size - 1) {
                val p0 = pts[i]
                val p1 = pts[i + 1]
                val midX = (p0.x + p1.x) / 2f
                cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
            }
        }

        val fillPath = Path().apply {
            addPath(curvePath)
            lineTo(pts.last().x, h)
            lineTo(pts.first().x, h)
            close()
        }

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(
                    CarvoGoldAccent.copy(alpha = 0.28f),
                    CarvoNavyPrimary.copy(alpha = 0.14f),
                    Color.Transparent
                )
            )
        )

        drawPath(
            path = curvePath,
            color = CarvoNavyPrimary.copy(alpha = 0.65f),
            style = Stroke(width = 4.5.dp.toPx(), cap = StrokeCap.Round)
        )
        drawPath(
            path = curvePath,
            color = CarvoGoldAccent,
            style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
        )
    }
}
