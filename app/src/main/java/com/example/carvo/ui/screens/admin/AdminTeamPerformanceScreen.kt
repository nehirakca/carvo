package com.example.carvo.ui.screens.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.carvo.data.model.AdminConsultantPerf
import com.example.carvo.ui.components.CarvoBottomBar
import com.example.carvo.ui.theme.*
import com.example.carvo.ui.viewmodel.AdminViewModel
import java.text.NumberFormat
import java.util.Locale

private fun formatTeamCurrency(amount: Double): String {
    val nf = NumberFormat.getNumberInstance(Locale.forLanguageTag("tr-TR"))
    nf.maximumFractionDigits = 0
    return "${nf.format(amount)} ₺"
}

/**
 * İşletme Sahibi (ADMIN) Ekip Performansı Ekranı
 * GET /api/admin/reports/consultants üzerinden canlı danışman sıralaması ve KPI karşılaştırması.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminTeamPerformanceScreen(
    adminViewModel: AdminViewModel,
    onNavigateBack: () -> Unit,
    onNavigateTab: (String) -> Unit
) {
    val consultantReports by adminViewModel.consultantReports.collectAsState()
    val notifState by adminViewModel.notifications.collectAsState()
    val isLoading by adminViewModel.isLoading.collectAsState()

    var sortMode by remember { mutableStateOf("REVENUE") }

    val sortOptions = listOf(
        "REVENUE" to "Ciroya Göre",
        "SOLD" to "Satışa Göre",
        "VEHICLES" to "Portföye Göre",
        "CUSTOMERS" to "Müşteriye Göre",
        "APPOINTMENTS" to "Randevuya Göre"
    )

    LaunchedEffect(Unit) {
        adminViewModel.loadExecutiveReport()
        adminViewModel.loadNotifications()
    }

    val sortedReports = remember(consultantReports, sortMode) {
        when (sortMode) {
            "SOLD" -> consultantReports.sortedWith(
                compareByDescending<AdminConsultantPerf> { it.soldCount }.thenByDescending { it.totalRevenue }
            )
            "VEHICLES" -> consultantReports.sortedWith(
                compareByDescending<AdminConsultantPerf> { it.enteredVehiclesCount }.thenByDescending { it.soldCount }
            )
            "CUSTOMERS" -> consultantReports.sortedWith(
                compareByDescending<AdminConsultantPerf> { it.customerCount }.thenByDescending { it.appointmentCount }
            )
            "APPOINTMENTS" -> consultantReports.sortedWith(
                compareByDescending<AdminConsultantPerf> { it.appointmentCount }.thenByDescending { it.customerCount }
            )
            else -> consultantReports.sortedWith(
                compareByDescending<AdminConsultantPerf> { it.totalRevenue }
                    .thenByDescending { it.enteredVehiclesCount }
                    .thenByDescending { it.customerCount }
            )
        }
    }

    val totalTeamRevenue = remember(consultantReports) { consultantReports.sumOf { it.totalRevenue } }
    val totalTeamSold = remember(consultantReports) { consultantReports.sumOf { it.soldCount } }
    val totalTeamVehicles = remember(consultantReports) { consultantReports.sumOf { it.enteredVehiclesCount } }
    val totalTeamCustomers = remember(consultantReports) { consultantReports.sumOf { it.customerCount } }

    val maxMetric = remember(sortedReports, sortMode) {
        val rawMax = sortedReports.maxOfOrNull { p ->
            when (sortMode) {
                "SOLD" -> p.soldCount.toDouble()
                "VEHICLES" -> p.enteredVehiclesCount.toDouble()
                "CUSTOMERS" -> p.customerCount.toDouble()
                "APPOINTMENTS" -> p.appointmentCount.toDouble()
                else -> if (totalTeamRevenue > 0) p.totalRevenue else p.enteredVehiclesCount.toDouble()
            }
        } ?: 1.0
        rawMax.coerceAtLeast(1.0)
    }

    Scaffold(
        containerColor = CarvoBackground,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Ekip Performansı",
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
            CarvoBottomBar(
                currentRoute = "home",
                unreadNotificationCount = notifState.unreadCount + notifState.pendingApprovals.size,
                onNavigateTab = onNavigateTab
            )
        }
    ) { innerPadding ->
        if (isLoading && consultantReports.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = CarvoGoldAccent)
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .background(CarvoBackground),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 1. EKİP ÖZETİ HERO KARTI
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = CarvoNavyPrimary),
                        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Brush.horizontalGradient(listOf(CarvoNavyDark, CarvoNavyPrimary)))
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "Carvo Satış Ekibi Özeti",
                                        color = CarvoGoldLight,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "${consultantReports.size} Aktif Satış Danışmanı",
                                        color = Color.White,
                                        fontSize = 17.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Surface(
                                    shape = CircleShape,
                                    color = CarvoGoldAccent.copy(alpha = 0.2f),
                                    border = BorderStroke(1.dp, CarvoGoldAccent),
                                    modifier = Modifier.size(42.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.EmojiEvents,
                                            contentDescription = null,
                                            tint = CarvoGoldAccent,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                            }

                            HorizontalDivider(color = Color.White.copy(alpha = 0.14f))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                TeamHeroMetric("Portföy", "$totalTeamVehicles Araç")
                                TeamHeroMetric("Müşteri", "$totalTeamCustomers Kişi")
                                TeamHeroMetric("Satış", "$totalTeamSold Adet")
                                TeamHeroMetric("Ekip Cirosu", formatTeamCurrency(totalTeamRevenue), highlight = true)
                            }
                        }
                    }
                }

                // 2. SIRALAMA FİLTRELERİ
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        sortOptions.forEach { (key, label) ->
                            val selected = sortMode == key
                            FilterChip(
                                selected = selected,
                                onClick = { sortMode = key },
                                label = {
                                    Text(
                                        text = label,
                                        fontSize = 12.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = CarvoNavyPrimary,
                                    selectedLabelColor = CarvoGoldLight,
                                    containerColor = CarvoCardSurface,
                                    labelColor = CarvoNavyPrimary
                                )
                            )
                        }
                    }
                }

                // 3. DANIŞMAN PERFORMANS LİSTESİ
                if (sortedReports.isEmpty()) {
                    item {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = CarvoCardSurface),
                            border = BorderStroke(1.dp, CarvoBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(Icons.Default.Groups, contentDescription = null, tint = CarvoTextSecondary, modifier = Modifier.size(44.dp))
                                Spacer(modifier = Modifier.height(8.dp))
                                Text("Henüz ekip performans verisi bulunamadı", color = CarvoNavyPrimary, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                } else {
                    itemsIndexed(sortedReports, key = { _, item -> item.consultantId }) { index, perf ->
                        val currentVal = when (sortMode) {
                            "SOLD" -> perf.soldCount.toDouble()
                            "VEHICLES" -> perf.enteredVehiclesCount.toDouble()
                            "CUSTOMERS" -> perf.customerCount.toDouble()
                            "APPOINTMENTS" -> perf.appointmentCount.toDouble()
                            else -> if (totalTeamRevenue > 0) perf.totalRevenue else perf.enteredVehiclesCount.toDouble()
                        }
                        val progress = (currentVal / maxMetric).toFloat().coerceIn(0f, 1f)

                        TeamMemberPerformanceCard(
                            rank = index + 1,
                            perf = perf,
                            progress = progress
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TeamHeroMetric(
    label: String,
    value: String,
    highlight: Boolean = false
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            color = Color.White.copy(alpha = 0.7f),
            fontSize = 10.5.sp
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            color = if (highlight) CarvoGoldAccent else Color.White,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}

@Composable
private fun TeamMemberPerformanceCard(
    rank: Int,
    perf: AdminConsultantPerf,
    progress: Float
) {
    val rankBg = when (rank) {
        1 -> CarvoGoldAccent
        2 -> Color(0xFF94A3B8)
        3 -> Color(0xFFB87333)
        else -> CarvoNavyPrimary.copy(alpha = 0.1f)
    }
    val rankFg = if (rank <= 3) Color.White else CarvoNavyPrimary

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = CarvoCardSurface),
        border = BorderStroke(1.dp, if (rank == 1) CarvoGoldAccent.copy(alpha = 0.7f) else CarvoBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(rankBg),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "#$rank",
                        color = rankFg,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 12.sp
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = perf.fullName,
                        color = CarvoNavyPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${perf.branchId ?: "CRV-MERKEZ-01"} • ${perf.phone ?: perf.email ?: "-"}",
                        color = CarvoTextSecondary,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (perf.soldCount > 0) Color(0xFFDCFCE7) else CarvoBackground
                ) {
                    Text(
                        text = perf.commissionStatus,
                        color = if (perf.soldCount > 0) Color(0xFF166534) else CarvoTextSecondary,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            LinearProgressIndicator(
                progress = { progress },
                color = if (rank == 1) CarvoGoldAccent else CarvoNavyPrimary,
                trackColor = CarvoDivider,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(6.dp))
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                TeamStatCell("Portföy", "${perf.enteredVehiclesCount}")
                TeamStatCell("Aktif", "${perf.activeVehicles}")
                TeamStatCell("Müşteri", "${perf.customerCount}")
                TeamStatCell("Randevu", "${perf.appointmentCount}")
                TeamStatCell("Satış", "${perf.soldCount}")
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = CarvoBackground,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("Ciro Katkısı", fontSize = 10.5.sp, color = CarvoTextSecondary)
                        Text(formatTeamCurrency(perf.totalRevenue), fontWeight = FontWeight.Bold, fontSize = 13.sp, color = CarvoNavyPrimary)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("Tahakkuk Eden Prim (%1.5)", fontSize = 10.5.sp, color = CarvoTextSecondary)
                        Text(formatTeamCurrency(perf.commissionAmount), fontWeight = FontWeight.Bold, fontSize = 13.sp, color = CarvoGoldAccent)
                    }
                }
            }
        }
    }
}

@Composable
private fun TeamStatCell(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, fontWeight = FontWeight.Bold, fontSize = 14.5.sp, color = CarvoNavyPrimary)
        Text(label, fontSize = 10.sp, color = CarvoTextSecondary)
    }
}
