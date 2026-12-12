package com.example.carvo.ui.screens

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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.carvo.ui.components.CarvoBottomBar
import com.example.carvo.ui.theme.*
import com.example.carvo.ui.viewmodel.CarvoViewModel
import java.text.NumberFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportsScreen(
    viewModel: CarvoViewModel,
    onNavigateTab: (String) -> Unit,
    onNavigate: (String) -> Unit
) {
    val currentUser by viewModel.currentUser.collectAsState()
    val vehicles by viewModel.vehicles.collectAsState()
    val customers by viewModel.customers.collectAsState()
    val appointments by viewModel.appointments.collectAsState()
    val contracts by viewModel.contracts.collectAsState()
    val kpi by viewModel.portfolioKpi.collectAsState()
    val reportSummary by viewModel.reportSummary.collectAsState()
    val favoriteIds by viewModel.favoriteIds.collectAsState()
    val notifications by viewModel.notifications.collectAsState()

    val role = currentUser?.role ?: "CUSTOMER"
    val unreadCount = notifications.count { !it.isRead }
    val formatter = NumberFormat.getNumberInstance(Locale("tr", "TR"))

    LaunchedEffect(role) {
        viewModel.fetchReportSummary()
        if (role == "ADMIN") viewModel.fetchPortfolioKpi()
        viewModel.fetchAppointments()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = when (role) {
                            "ADMIN" -> "Yönetici Raporları & KPI"
                            "CONSULTANT" -> "Performans & İş Özeti"
                            else -> "Randevularım & Hesaplamalar"
                        },
                        fontWeight = FontWeight.Bold,
                        color = CarvoCardSurface
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = CarvoNavyPrimary)
            )
        },
        bottomBar = {
            CarvoBottomBar(
                currentRoute = "reports",
                unreadNotificationCount = unreadCount,
                onNavigateTab = onNavigateTab
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(CarvoBackground)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (role) {
                "ADMIN" -> {
                    Text("Canlı Galeri Finansal Özeti", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = CarvoNavyPrimary)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        ReportSummaryCard("Aktif Stok Değeri", "${formatter.format(reportSummary?.activeMarketValue ?: kpi?.activeMarketValue ?: 0.0)} ₺", Icons.Default.DirectionsCar, CarvoNavyPrimary, Modifier.weight(1f))
                        ReportSummaryCard("Bu Ay Net Kâr", "+${formatter.format(reportSummary?.monthlyNetProfit ?: kpi?.monthlyNetProfit ?: 0.0)} ₺", Icons.Default.TrendingUp, CarvoSuccessGreen, Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        ReportSummaryCard("Onay Bekleyen İlan", "${reportSummary?.pendingApprovals ?: kpi?.pendingApprovalCount ?: vehicles.count { it.status == "PENDING_APPROVAL" }}", Icons.Default.PendingActions, CarvoWarningOrange, Modifier.weight(1f))
                        ReportSummaryCard("Kayıtlı Sözleşme", "${reportSummary?.totalContracts ?: contracts.size}", Icons.Default.Description, CarvoGoldAccent, Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        ReportSummaryCard("Bekleyen Randevu", "${reportSummary?.pendingAppointments ?: appointments.count { it.status == "PENDING" }}", Icons.Default.Event, CarvoNavyLight, Modifier.weight(1f))
                        ReportSummaryCard("Ort. Satış Süresi", "${reportSummary?.averageDaysToSell ?: kpi?.averageDaysToSell ?: 0.0} Gün", Icons.Default.Timer, CarvoNavyPrimary, Modifier.weight(1f))
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Detaylı Analiz & Arşiv Modülleri", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = CarvoNavyPrimary)
                    ReportActionRow("Satış Performans Analizi", "Aylık ciro, kâr marjı ve marka dağılımı", Icons.Default.BarChart) { onNavigate("sales_analysis") }
                    ReportActionRow("Piyasa & Likidite Analizi", "Segment talebi ve yakıt trendleri", Icons.Default.TrendingUp) { onNavigate("market_analysis") }
                    ReportActionRow("Satılan Araç & Sözleşme Arşivi", "Kapanan satışlar ve noter evrakları", Icons.Default.Archive) { onNavigate("archive") }
                }
                "CONSULTANT" -> {
                    Text("Danışman Çalışma Raporu", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = CarvoNavyPrimary)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        ReportSummaryCard("Aktif Vitrin", "${reportSummary?.activeVehicles ?: vehicles.count { it.status == "ACTIVE" }} Araç", Icons.Default.DirectionsCar, CarvoNavyPrimary, Modifier.weight(1f))
                        ReportSummaryCard("Onay Bekleyen", "${reportSummary?.pendingApprovals ?: vehicles.count { it.status == "PENDING_APPROVAL" }} İlan", Icons.Default.HourglassTop, CarvoWarningOrange, Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        ReportSummaryCard("CRM Müşteriler", "${reportSummary?.totalCustomers ?: customers.size} Kişi", Icons.Default.People, CarvoSuccessGreen, Modifier.weight(1f))
                        ReportSummaryCard("Randevularım", "${reportSummary?.totalAppointments ?: appointments.size} Adet", Icons.Default.Event, CarvoGoldAccent, Modifier.weight(1f))
                    }
                    ReportActionRow("Yeni Müşteri & CRM Takibi", "Müşteri portföyünü yönet", Icons.Default.People) { onNavigate("customers") }
                    ReportActionRow("Taşıt Kredisi Simülasyonu", "Müşteriye anlık taksit planı sun", Icons.Default.Calculate) { onNavigate("loan_calculator") }
                }
                else -> {
                    Text("Randevu Taleplerim (${appointments.size})", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = CarvoNavyPrimary)
                    if (appointments.isEmpty()) {
                        Card(shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = CarvoCardSurface), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text("Henüz aktif randevu talebiniz bulunmuyor.", fontSize = 13.sp, color = CarvoTextSecondary)
                                Spacer(modifier = Modifier.height(8.dp))
                                Button(onClick = { onNavigate("create_appointment") }, colors = ButtonDefaults.buttonColors(containerColor = CarvoNavyPrimary)) {
                                    Text("Test Sürüşü Randevusu Al", color = CarvoCardSurface, fontSize = 12.sp)
                                }
                            }
                        }
                    } else {
                        appointments.forEach { appt ->
                            val statusText = when (appt.status) {
                                "PENDING" -> "Onay Bekliyor"
                                "CONFIRMED" -> "Onaylandı"
                                "SCHEDULED" -> "Planlandı"
                                "COMPLETED" -> "Tamamlandı"
                                else -> "İptal"
                            }
                            Card(shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = CarvoCardSurface), modifier = Modifier.fillMaxWidth()) {
                                Row(modifier = Modifier.padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(appt.vehicle?.let { "${it.brand} ${it.seriesModel}" } ?: "Showroom Randevusu", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = CarvoNavyPrimary)
                                        Text("${appt.appointmentDate} • ${appt.appointmentTime} • Danışman: ${appt.consultant?.fullName ?: "-"}", fontSize = 11.sp, color = CarvoTextSecondary)
                                    }
                                    Surface(shape = RoundedCornerShape(8.dp), color = if (appt.status == "CONFIRMED") CarvoSuccessGreen else CarvoPendingYellow) {
                                        Text(statusText, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Hesaplama & Özet Araçları (${favoriteIds.size} Favori)", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = CarvoNavyPrimary)
                    ReportActionRow("Yapay Zeka Araç Değerleme", "Takas veya alım öncesi piyasa değeri hesapla", Icons.Default.PriceCheck) { onNavigate("valuation") }
                    ReportActionRow("Taşıt Kredisi Hesapla", "Aylık taksit ve vade planını gör", Icons.Default.Calculate) { onNavigate("loan_calculator") }
                }
            }
        }
    }
}

@Composable
private fun ReportSummaryCard(
    title: String,
    value: String,
    icon: ImageVector,
    color: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = CarvoCardSurface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(22.dp))
            Text(value, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = CarvoNavyPrimary)
            Text(title, fontSize = 11.sp, color = CarvoTextSecondary)
        }
    }
}

@Composable
private fun ReportActionRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = CarvoCardSurface)
    ) {
        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = CarvoGoldAccent, modifier = Modifier.size(24.dp))
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = CarvoNavyPrimary)
                Text(subtitle, fontSize = 11.sp, color = CarvoTextSecondary)
            }
            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = CarvoGoldAccent)
        }
    }
}
