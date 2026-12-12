package com.example.carvo.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.carvo.data.model.Appointment
import com.example.carvo.data.model.User
import com.example.carvo.ui.theme.*
import com.example.carvo.ui.viewmodel.CarvoViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManageAppointmentsScreen(
    viewModel: CarvoViewModel,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val appointments by viewModel.appointments.collectAsState()
    val consultants by viewModel.consultants.collectAsState()
    val isLoading by viewModel.isLoadingAppointments.collectAsState()

    var selectedStatusFilter by remember { mutableStateOf("ALL") }

    val filterChips = listOf(
        "Tümü" to "ALL",
        "Onay Bekleyen (${appointments.count { it.status == "PENDING" }})" to "PENDING",
        "Onaylı / Planlı" to "CONFIRMED",
        "Tamamlanan" to "COMPLETED",
        "İptal" to "CANCELLED"
    )

    val filtered = remember(appointments, selectedStatusFilter) {
        appointments.filter { appt ->
            when (selectedStatusFilter) {
                "ALL" -> true
                "CONFIRMED" -> appt.status == "CONFIRMED" || appt.status == "SCHEDULED"
                else -> appt.status == selectedStatusFilter
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Gelen Randevular & Takvim",
                        fontWeight = FontWeight.Bold,
                        color = CarvoCardSurface
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Geri", tint = CarvoCardSurface)
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.fetchAppointments() }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Yenile", tint = CarvoGoldAccent)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = CarvoNavyPrimary)
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(CarvoBackground)
        ) {
            Surface(
                color = CarvoCardSurface,
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.SupervisorAccount, contentDescription = null, tint = CarvoGoldAccent)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Patron Yönetim Görünümü: Gelen müşteri taleplerini onaylayın ve uygun satış danışmanına atayın.",
                        fontSize = 12.sp,
                        color = CarvoTextSecondary
                    )
                }
            }

            LazyRow(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filterChips) { (label, key) ->
                    FilterChip(
                        selected = selectedStatusFilter == key,
                        onClick = { selectedStatusFilter = key },
                        label = { Text(label, fontSize = 12.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CarvoNavyPrimary,
                            selectedLabelColor = CarvoCardSurface,
                            containerColor = CarvoCardSurface,
                            labelColor = CarvoTextPrimary
                        )
                    )
                }
            }

            if (isLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = CarvoGoldAccent)
                }
            } else if (filtered.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                    Text("Bu statüde randevu bulunmuyor.", color = CarvoTextSecondary, fontSize = 14.sp)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(filtered, key = { it.id }) { appt ->
                        PatronAppointmentCard(
                            appointment = appt,
                            consultants = consultants,
                            onCallCustomer = { phone ->
                                context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone")))
                            },
                            onAssignConsultant = { newConsultantId ->
                                viewModel.updateAppointment(appt.id, status = "CONFIRMED", consultantId = newConsultantId) { _, msg ->
                                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                }
                            },
                            onChangeStatus = { newStatus ->
                                viewModel.updateAppointment(appt.id, status = newStatus) { _, msg ->
                                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PatronAppointmentCard(
    appointment: Appointment,
    consultants: List<User>,
    onCallCustomer: (String) -> Unit,
    onAssignConsultant: (String) -> Unit,
    onChangeStatus: (String) -> Unit
) {
    var showAssignMenu by remember { mutableStateOf(false) }

    val (statusLabel, statusBg, statusColor) = when (appointment.status) {
        "PENDING" -> Triple("Onay Bekliyor", CarvoPendingYellow, CarvoNavyDark)
        "CONFIRMED" -> Triple("Onaylandı", CarvoSuccessGreen, Color.White)
        "SCHEDULED" -> Triple("Planlandı", Color(0xFF0284C7), Color.White)
        "COMPLETED" -> Triple("Tamamlandı", Color.Gray, Color.White)
        "CANCELLED" -> Triple("İptal Edildi", Color(0xFFC62828), Color.White)
        else -> Triple(appointment.status, CarvoNavyLight, Color.White)
    }

    val typeLabel = when (appointment.type) {
        "TEST_DRIVE" -> "Test Sürüşü"
        "APPRAISAL" -> "Ekspertiz & Alım"
        "DELIVERY" -> "Araç Teslimatı"
        "CONTRACT" -> "Sözleşme & İmza"
        else -> "Genel Görüşme"
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = CarvoCardSurface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        border = if (appointment.status == "PENDING") BorderStroke(1.dp, CarvoGoldAccent) else null
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Event, contentDescription = null, tint = CarvoGoldAccent, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "${appointment.appointmentDate} • ${appointment.appointmentTime}",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = CarvoNavyPrimary
                    )
                }
                Surface(shape = RoundedCornerShape(10.dp), color = statusBg) {
                    Text(
                        text = statusLabel,
                        color = statusColor,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Müşteri: ${appointment.customer?.fullName ?: "Müşteri"}",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        color = CarvoNavyPrimary
                    )
                    Text(
                        text = "$typeLabel • ${appointment.vehicle?.let { "${it.brand} ${it.seriesModel} (${it.plate})" } ?: "Genel Showroom"}",
                        fontSize = 11.sp,
                        color = CarvoTextSecondary
                    )
                }
                appointment.customer?.phone?.let { phone ->
                    IconButton(onClick = { onCallCustomer(phone) }) {
                        Icon(Icons.Default.Phone, contentDescription = "Müşteriyi Ara", tint = CarvoGoldAccent)
                    }
                }
            }

            // Danışman Atama Satırı
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(CarvoBackground, RoundedCornerShape(8.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Atanan Danışman: ${appointment.consultant?.fullName ?: "Atanmadı"}",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = CarvoNavyPrimary
                )
                Box {
                    TextButton(onClick = { showAssignMenu = true }) {
                        Text("Danışman Ata", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = CarvoGoldAccent)
                    }
                    DropdownMenu(expanded = showAssignMenu, onDismissRequest = { showAssignMenu = false }) {
                        consultants.forEach { c ->
                            DropdownMenuItem(
                                text = { Text("${c.fullName} (${c.branchId ?: "Merkez"})", fontSize = 12.sp) },
                                onClick = {
                                    showAssignMenu = false
                                    onAssignConsultant(c.id)
                                }
                            )
                        }
                    }
                }
            }

            if (appointment.status == "PENDING" || appointment.status == "CONFIRMED" || appointment.status == "SCHEDULED") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    if (appointment.status == "PENDING") {
                        Button(
                            onClick = { onChangeStatus("CONFIRMED") },
                            colors = ButtonDefaults.buttonColors(containerColor = CarvoSuccessGreen),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Onayla", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    OutlinedButton(
                        onClick = { onChangeStatus("COMPLETED") },
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Tamamlandı", fontSize = 11.sp, color = CarvoNavyPrimary)
                    }
                    OutlinedButton(
                        onClick = { onChangeStatus("CANCELLED") },
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, Color(0xFFEF9A9A)),
                        modifier = Modifier.weight(0.8f)
                    ) {
                        Text("İptal", fontSize = 11.sp, color = Color(0xFFC62828))
                    }
                }
            }
        }
    }
}
