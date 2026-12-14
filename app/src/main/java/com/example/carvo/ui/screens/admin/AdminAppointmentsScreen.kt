package com.example.carvo.ui.screens.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.carvo.data.model.AdminAppointmentItem
import com.example.carvo.ui.components.AppointmentCalendarCard
import com.example.carvo.ui.viewmodel.AdminViewModel
import com.example.carvo.ui.viewmodel.CarvoViewModel

/**
 * İşletme Sahibi (ADMIN) Merkezi Randevu Takvimi — /api/admin/appointments bağlı
 * Dosya Sahibi: Nazife Boharalı (feat/admin-panel)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminAppointmentsScreen(
    viewModel: CarvoViewModel,
    adminViewModel: AdminViewModel,
    onNavigateBack: () -> Unit
) {
    val appointments by adminViewModel.appointments.collectAsState()
    val isLoading by adminViewModel.isLoading.collectAsState()
    val statusMessage by adminViewModel.statusMessage.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    var selectedStatus by remember { mutableStateOf("ALL") }

    LaunchedEffect(Unit) {
        adminViewModel.loadAppointments()
    }

    LaunchedEffect(statusMessage) {
        statusMessage?.let {
            snackbarHostState.showSnackbar(it)
            adminViewModel.clearMessage()
        }
    }

    var selectedDate by remember { mutableStateOf<String?>(null) }
    val appointmentDates = remember(appointments) {
        appointments.mapNotNull { it.appointmentDate?.take(10) }.toSet()
    }
    val filtered = remember(appointments, selectedStatus, selectedDate) {
        appointments.filter { appt ->
            val matchStatus = selectedStatus == "ALL" || appt.status.equals(selectedStatus, ignoreCase = true)
            val matchDate = selectedDate == null || appt.appointmentDate?.startsWith(selectedDate!!) == true
            matchStatus && matchDate
        }
    }

    Scaffold(
        containerColor = Color(0xFFF4F6F9),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text("Randevular", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri", tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFF1B263B),
                    titleContentColor = Color.White
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            val statuses = listOf(
                "ALL" to "Tümü",
                "PENDING" to "Bekleyen",
                "CONFIRMED" to "Onaylı",
                "SCHEDULED" to "Planlı",
                "COMPLETED" to "Tamamlandı",
                "CANCELLED" to "İptal"
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                statuses.forEach { (code, label) ->
                    FilterChip(
                        selected = selectedStatus == code,
                        onClick = { selectedStatus = code },
                        label = { Text(label, fontSize = 12.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Color(0xFF1B263B),
                            selectedLabelColor = Color(0xFFE5C158)
                        )
                    )
                }
            }

            if (isLoading && appointments.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = Color(0xFFC59B27))
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item(key = "calendar") {
                        AppointmentCalendarCard(
                            appointmentDates = appointmentDates,
                            selectedDate = selectedDate,
                            onSelectDate = { selectedDate = it }
                        )
                    }
                    items(filtered, key = { it.id }) { appt ->
                        AdminAppointmentCard(
                            appt = appt,
                            onStatusChange = { newStatus ->
                                adminViewModel.updateAppointmentStatus(appt.id, newStatus)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminAppointmentCard(
    appt: AdminAppointmentItem,
    onStatusChange: (String) -> Unit
) {
    val typeText = when (appt.type) {
        "TEST_DRIVE" -> "Test Sürüşü"
        "APPRAISAL" -> "Ekspertiz"
        "DELIVERY" -> "Teslimat"
        "CONTRACT" -> "Sözleşme / Noter"
        else -> appt.type
    }
    val statusColor = when (appt.status) {
        "PENDING" -> Color(0xFFD97706)
        "CONFIRMED", "SCHEDULED" -> Color(0xFF2563EB)
        "COMPLETED" -> Color(0xFF16A34A)
        else -> Color(0xFFDC2626)
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.CalendarMonth, contentDescription = null, tint = Color(0xFFC59B27), modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        "${appt.appointmentDate} • ${appt.appointmentTime}",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = Color(0xFF1B263B)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = statusColor.copy(alpha = 0.14f)
                ) {
                    Text(
                        appt.status,
                        color = statusColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text("Tür: $typeText", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF334155))
            Text("Müşteri: ${appt.customer?.fullName ?: "-"} (${appt.customer?.phone ?: "-"})", fontSize = 12.5.sp, color = Color(0xFF475569))
            Text("Danışman: ${appt.consultant?.fullName ?: "-"}", fontSize = 12.5.sp, color = Color(0xFF1B263B), fontWeight = FontWeight.Medium)
            appt.vehicle?.let { v ->
                Text("Araç: ${v.brand} ${v.seriesModel} (${v.plate})", fontSize = 12.sp, color = Color(0xFF64748B))
            }

            if (appt.status == "PENDING" || appt.status == "SCHEDULED" || appt.status == "CONFIRMED") {
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (appt.status == "PENDING") {
                        Button(
                            onClick = { onStatusChange("CONFIRMED") },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF16A34A)),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            shape = RoundedCornerShape(8.dp)
                        ) { Text("Onayla", fontSize = 12.sp) }
                    }
                    OutlinedButton(
                        onClick = { onStatusChange("COMPLETED") },
                        border = BorderStroke(1.dp, Color(0xFF1B263B)),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        shape = RoundedCornerShape(8.dp)
                    ) { Text("Tamamlandı", fontSize = 12.sp, color = Color(0xFF1B263B)) }
                    TextButton(onClick = { onStatusChange("CANCELLED") }) {
                        Text("İptal", fontSize = 12.sp, color = Color(0xFFDC2626))
                    }
                }
            }
        }
    }
}
