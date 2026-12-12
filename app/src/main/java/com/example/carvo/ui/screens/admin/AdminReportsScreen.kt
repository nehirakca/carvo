package com.example.carvo.ui.screens.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.carvo.data.model.AdminConsultantPerf
import com.example.carvo.ui.components.CarvoBottomBar
import com.example.carvo.ui.viewmodel.AdminViewModel
import com.example.carvo.ui.viewmodel.CarvoViewModel
import java.text.NumberFormat
import java.util.Locale

private fun fmtTl(v: Double): String {
    val nf = NumberFormat.getNumberInstance(Locale.forLanguageTag("tr-TR"))
    nf.maximumFractionDigits = 0
    return "${nf.format(v)} ₺"
}

/**
 * İşletme Sahibi (ADMIN) Raporlarım Ekranı:
 * - Sekme 1: Kendi & Galeri Raporları (/api/admin/reports/executive)
 * - Sekme 2: Danışman Performans Raporları (/api/admin/reports/consultants)
 * Dosya Sahibi: Nazife Boharalı (feat/admin-panel)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminReportsScreen(
    viewModel: CarvoViewModel,
    adminViewModel: AdminViewModel,
    onNavigateTab: (String) -> Unit,
    onNavigate: (String) -> Unit
) {
    val report by adminViewModel.executiveReport.collectAsState()
    val consultantReports by adminViewModel.consultantReports.collectAsState()
    val notifState by adminViewModel.notifications.collectAsState()
    val isLoading by adminViewModel.isLoading.collectAsState()

    var selectedTab by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        adminViewModel.loadExecutiveReport()
        adminViewModel.loadNotifications()
    }

    Scaffold(
        containerColor = Color(0xFFF4F6F9),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Raporlarım", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        Text("Kendi & Galeri Özeti • Danışman Performansı", fontSize = 11.sp, color = Color(0xFFE5C158))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFF1B263B),
                    titleContentColor = Color.White
                )
            )
        },
        bottomBar = {
            CarvoBottomBar(
                currentRoute = "reports",
                unreadNotificationCount = notifState.unreadCount + notifState.pendingApprovals.size,
                onNavigateTab = onNavigateTab
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = Color(0xFF1B263B),
                contentColor = Color(0xFFE5C158)
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = {
                        Text(
                            "Kendi & Galeri Raporum",
                            fontSize = 12.5.sp,
                            fontWeight = if (selectedTab == 0) FontWeight.Bold else FontWeight.Normal,
                            color = if (selectedTab == 0) Color(0xFFE5C158) else Color(0xFFCBD5E1)
                        )
                    }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = {
                        Text(
                            "Danışman Raporları (${consultantReports.size})",
                            fontSize = 12.5.sp,
                            fontWeight = if (selectedTab == 1) FontWeight.Bold else FontWeight.Normal,
                            color = if (selectedTab == 1) Color(0xFFE5C158) else Color(0xFFCBD5E1)
                        )
                    }
                )
            }

            if (isLoading && report == null) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = Color(0xFFC59B27))
                }
            } else if (selectedTab == 0) {
                val summary = report?.summary
                val owner = report?.ownerSummary
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (owner != null) {
                        item {
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = Color(0xFF1B263B)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text("İşletme Sahibi Kişisel Özeti (Kerem Karahan)", color = Color(0xFFE5C158), fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column {
                                            Text("Onayladığı / Girdiği", color = Color(0xFFCBD5E1), fontSize = 11.sp)
                                            Text("${owner.enteredOrApprovedVehicles} Araç", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                        }
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text("Kapattığı Satış", color = Color(0xFFCBD5E1), fontSize = 11.sp)
                                            Text("${owner.closedSalesCount} Adet", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text("Kapanan Ciro", color = Color(0xFFCBD5E1), fontSize = 11.sp)
                                            Text(fmtTl(owner.closedSalesRevenue), color = Color(0xFFE5C158), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (summary != null) {
                        item {
                            Text("Galeri Geneli Finansal Metrikler", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Color(0xFF1B263B))
                        }
                        item {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                ExecMetricCard("Toplam Ciro", fmtTl(summary.totalRevenue), Color(0xFF1B263B), Color(0xFFE5C158), Modifier.weight(1f))
                                ExecMetricCard("Toplam Net Kâr", fmtTl(summary.totalNetProfit), Color(0xFF16A34A), Color.White, Modifier.weight(1f))
                            }
                        }
                        item {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                ExecMetricCard("Stok Devir Hızı", "%${summary.stockTurnoverRate} (${summary.averageDaysToSell} gün)", Color.White, Color(0xFF1B263B), Modifier.weight(1f))
                                ExecMetricCard("Satılan / Aktif", "${summary.soldVehicles} / ${summary.activeVehicles} Araç", Color.White, Color(0xFFC59B27), Modifier.weight(1f))
                            }
                        }
                        item {
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = Color.White),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceAround
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text("${summary.pendingApprovalVehicles}", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Color(0xFFD97706))
                                        Text("Onay Bekleyen", fontSize = 11.sp, color = Color(0xFF64748B))
                                    }
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text("${summary.totalCustomers}", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Color(0xFF1B263B))
                                        Text("Toplam Müşteri", fontSize = 11.sp, color = Color(0xFF64748B))
                                    }
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text("${summary.totalAppointments}", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Color(0xFF2563EB))
                                        Text("Toplam Randevu", fontSize = 11.sp, color = Color(0xFF64748B))
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = { onNavigate("sales_analysis") },
                                border = BorderStroke(1.dp, Color(0xFF1B263B)),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.BarChart, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color(0xFF1B263B))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Satış Analizi", fontSize = 12.sp, color = Color(0xFF1B263B))
                            }
                            OutlinedButton(
                                onClick = { onNavigate("market_analysis") },
                                border = BorderStroke(1.dp, Color(0xFFC59B27)),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.AutoMirrored.Filled.TrendingUp, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color(0xFFC59B27))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Piyasa Analizi", fontSize = 12.sp, color = Color(0xFF1B263B))
                            }
                        }
                    }
                }
            } else {
                // SEKME 2: DANIŞMAN PERFORMANS RAPORLARI (/api/admin/reports/consultants)
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(consultantReports, key = { it.consultantId }) { perf ->
                        ConsultantDetailedReportCard(perf)
                    }
                }
            }
        }
    }
}

@Composable
private fun ConsultantDetailedReportCard(perf: AdminConsultantPerf) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(perf.fullName, fontWeight = FontWeight.Bold, fontSize = 15.5.sp, color = Color(0xFF1B263B))
                    Text("${perf.branchId ?: "CRV-MERKEZ-01"} • ${perf.phone ?: perf.email ?: ""}", fontSize = 11.5.sp, color = Color(0xFF64748B))
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (perf.soldCount > 0) Color(0xFFDCFCE7) else Color(0xFFF1F5F9)
                ) {
                    Text(
                        perf.commissionStatus,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (perf.soldCount > 0) Color(0xFF166534) else Color(0xFF475569),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            HorizontalDivider(color = Color(0xFFE2E8F0))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                SmallStatCol("Müşteri", "${perf.customerCount}")
                SmallStatCol("Randevu", "${perf.appointmentCount}")
                SmallStatCol("Girdiği Araç", "${perf.enteredVehiclesCount}")
                SmallStatCol("Satış", "${perf.soldCount}")
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color(0xFFF8FAFC),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("Toplam Ciro Katkısı", fontSize = 10.5.sp, color = Color(0xFF64748B))
                        Text(fmtTl(perf.totalRevenue), fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color(0xFF1B263B))
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("Tahakkuk Eden Prim (%1.5)", fontSize = 10.5.sp, color = Color(0xFF64748B))
                        Text(fmtTl(perf.commissionAmount), fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color(0xFFC59B27))
                    }
                }
            }
        }
    }
}

@Composable
private fun SmallStatCol(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Color(0xFF1B263B))
        Text(label, fontSize = 10.5.sp, color = Color(0xFF64748B))
    }
}

@Composable
private fun ExecMetricCard(
    title: String,
    value: String,
    bgColor: Color,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = bgColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                title,
                fontSize = 11.5.sp,
                color = if (bgColor == Color.White) Color(0xFF64748B) else Color.White.copy(alpha = 0.8f)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(value, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = valueColor)
        }
    }
}
