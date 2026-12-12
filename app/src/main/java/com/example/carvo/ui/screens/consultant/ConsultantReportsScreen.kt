package com.example.carvo.ui.screens.consultant

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.carvo.ui.navigation.Screen
import com.example.carvo.ui.theme.*
import com.example.carvo.ui.viewmodel.CarvoViewModel
import com.example.carvo.ui.viewmodel.ConsultantViewModel

/**
 * Satış Danışmanı (CONSULTANT) Performans & Prim Raporları
 * GET /api/consultant/reports/performance
 * Dosya Sahibi: Nehir Akca (feat/consultant-panel)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConsultantReportsScreen(
    viewModel: CarvoViewModel,
    consultantViewModel: ConsultantViewModel,
    onNavigateTab: (String) -> Unit,
    onNavigate: (String) -> Unit
) {
    val report by consultantViewModel.performance.collectAsState()
    val isLoading by consultantViewModel.isLoadingPerformance.collectAsState()
    val notifications by consultantViewModel.notifications.collectAsState()

    val unreadCount = notifications.count { !it.isRead }

    LaunchedEffect(Unit) {
        consultantViewModel.fetchPerformanceReport()
        consultantViewModel.fetchNotifications()
    }

    Scaffold(
        containerColor = CarvoBackground,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Raporlarım",
                            color = CarvoCardSurface,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )
                        Text(
                            text = "Kişisel Satış Hedefi & Prim Dökümü",
                            color = CarvoGoldLight,
                            fontSize = 11.sp
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = { onNavigateTab(Screen.Home.route) }) {
                        Icon(Icons.Default.Home, contentDescription = "Ana Sayfa", tint = CarvoGoldAccent)
                    }
                },
                actions = {
                    IconButton(onClick = { consultantViewModel.fetchPerformanceReport() }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Yenile", tint = CarvoCardSurface)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = CarvoNavyPrimary)
            )
        },
        bottomBar = {
            ConsultantBottomBar(
                currentRoute = Screen.Reports.route,
                unreadNotificationCount = unreadCount,
                onNavigateTab = onNavigateTab
            )
        }
    ) { innerPadding ->
        if (isLoading && report == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = CarvoNavyPrimary)
            }
        } else {
            val perf = report
            val targetPct = (perf?.targetAchievementPct ?: 0).coerceIn(0, 100)

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .background(CarvoBackground)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 1. AYLIK HEDEF GERÇEKLEŞME KARTI
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = CarvoNavyPrimary),
                    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(CarvoNavyDark, CarvoNavyPrimary)
                                )
                            )
                            .padding(18.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Aylık Satış Hedefi Gerçekleşme",
                                    color = CarvoGoldLight,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "%$targetPct",
                                    color = CarvoCardSurface,
                                    fontSize = 32.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = CarvoGoldAccent.copy(alpha = 0.2f),
                                border = BorderStroke(1.dp, CarvoGoldAccent)
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = "${perf?.totalSoldCount ?: 0} / ${perf?.monthlySalesTarget ?: 5}",
                                        color = CarvoGoldAccent,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 16.sp
                                    )
                                    Text(
                                        text = "Satış / Hedef",
                                        color = CarvoGoldLight,
                                        fontSize = 10.sp
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        LinearProgressIndicator(
                            progress = { targetPct / 100f },
                            color = CarvoGoldAccent,
                            trackColor = Color.White.copy(alpha = 0.18f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(RoundedCornerShape(8.dp))
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Bu Ay Satış: ${perf?.monthlySoldCount ?: 0} araç • Toplam Satış: ${perf?.totalSoldCount ?: 0} araç",
                            color = Color.White.copy(alpha = 0.8f),
                            fontSize = 11.5.sp
                        )
                    }
                }

                // 2. 2x2 PERFORMANS KPI KARTLARI
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    PerformanceMetricTile(
                        title = "Kazandırılan Araç",
                        value = "${perf?.acquiredVehiclesCount ?: 0} Araç",
                        subtitle = "${perf?.activeVehiclesCount ?: 0} Satışta • ${perf?.pendingApprovalCount ?: 0} Onayda",
                        icon = Icons.Default.DirectionsCar,
                        modifier = Modifier.weight(1f)
                    )
                    PerformanceMetricTile(
                        title = "Ciro Katkısı",
                        value = formatTryCurrency(perf?.turnoverContribution ?: 0.0),
                        subtitle = "Toplam satış hacmi",
                        icon = Icons.Default.TrendingUp,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    PerformanceMetricTile(
                        title = "Tahakkuk Eden Prim",
                        value = formatTryCurrency(perf?.totalCommissionEarned ?: 0.0),
                        subtitle = "Satış + Araç primi",
                        icon = Icons.Default.WorkspacePremium,
                        highlight = true,
                        modifier = Modifier.weight(1f)
                    )
                    PerformanceMetricTile(
                        title = "CRM & Randevu",
                        value = "${perf?.totalCustomersCount ?: 0} Müşteri",
                        subtitle = "${perf?.completedAppointmentsCount ?: 0} tamamlanan randevu",
                        icon = Icons.Default.People,
                        modifier = Modifier.weight(1f)
                    )
                }

                // 3. PRİM & KOMİSYON DÖKÜMÜ
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = CarvoCardSurface),
                    border = BorderStroke(1.dp, CarvoBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Payments, contentDescription = null, tint = CarvoGoldAccent)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Prim & Komisyon Dökümü",
                                color = CarvoNavyPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                        }
                        HorizontalDivider(color = CarvoDivider)
                        CommissionRow(
                            label = "Satış Komisyonu (%${perf?.commissionRatePct ?: 1.5})",
                            value = formatTryCurrency(perf?.salesCommissionEarned ?: 0.0)
                        )
                        CommissionRow(
                            label = "Portföy Araç Kazandırma Primi",
                            value = formatTryCurrency(perf?.acquisitionBonusEarned ?: 0.0)
                        )
                        HorizontalDivider(color = CarvoDivider)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Toplam Tahakkuk Eden Prim",
                                color = CarvoNavyPrimary,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 14.sp
                            )
                            Text(
                                text = formatTryCurrency(perf?.totalCommissionEarned ?: 0.0),
                                color = CarvoSuccessGreen,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 15.sp
                            )
                        }
                    }
                }

                // 4. SATIŞ BAZLI PRİM DETAY LİSTESİ
                val breakdown = perf?.commissionBreakdown.orEmpty()
                if (breakdown.isNotEmpty()) {
                    Text(
                        text = "Satış Bazlı Komisyon Detayı (${breakdown.size})",
                        color = CarvoNavyPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                    breakdown.forEach { item ->
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = CarvoCardSurface),
                            border = BorderStroke(1.dp, CarvoBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${item.year} ${item.vehicleTitle}",
                                        color = CarvoNavyPrimary,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.5.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${item.plate} • Satış: ${formatTryCurrency(item.salePrice)}",
                                        color = CarvoTextSecondary,
                                        fontSize = 11.5.sp
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = Color(0xFFE8F5E9)
                                ) {
                                    Text(
                                        text = "+${formatTryCurrency(item.commissionAmount)}",
                                        color = CarvoSuccessGreen,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 12.sp,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // 5. HIZLI ANALİZ MODÜLLERİ KISAYOLU
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedCard(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onNavigate(Screen.SalesAnalysis.route) },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, CarvoNavyPrimary.copy(alpha = 0.35f)),
                        colors = CardDefaults.outlinedCardColors(containerColor = CarvoCardSurface)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.BarChart, contentDescription = null, tint = CarvoNavyPrimary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Satış Analizi", color = CarvoNavyPrimary, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                        }
                    }
                    OutlinedCard(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onNavigate(Screen.MarketAnalysis.route) },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, CarvoGoldAccent),
                        colors = CardDefaults.outlinedCardColors(containerColor = CarvoCardSurface)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.TrendingUp, contentDescription = null, tint = CarvoGoldAccent)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Piyasa Analizi", color = CarvoNavyPrimary, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun PerformanceMetricTile(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    highlight: Boolean = false,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (highlight) CarvoGoldLight.copy(alpha = 0.4f) else CarvoCardSurface
        ),
        border = BorderStroke(1.dp, if (highlight) CarvoGoldAccent else CarvoBorder)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (highlight) CarvoNavyPrimary else CarvoGoldAccent,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(text = title, color = CarvoTextSecondary, fontSize = 11.sp)
            Text(
                text = value,
                color = CarvoNavyPrimary,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 15.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                color = CarvoTextSecondary,
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun CommissionRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, color = CarvoTextSecondary, fontSize = 13.sp)
        Text(text = value, color = CarvoNavyPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
    }
}
