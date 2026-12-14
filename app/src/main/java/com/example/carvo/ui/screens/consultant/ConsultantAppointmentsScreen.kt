package com.example.carvo.ui.screens.consultant

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.carvo.data.model.Appointment
import com.example.carvo.ui.components.AppointmentCalendarCard
import com.example.carvo.ui.theme.*
import com.example.carvo.ui.viewmodel.CarvoViewModel
import com.example.carvo.ui.viewmodel.ConsultantViewModel

/**
 * Satış Danışmanı (CONSULTANT) İzole Randevularım Ekranı (Kronolojik Takvim)
 * GET /api/consultant/appointments
 * Dosya Sahibi: Nehir Akca (feat/consultant-panel)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConsultantAppointmentsScreen(
    viewModel: CarvoViewModel,
    consultantViewModel: ConsultantViewModel,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val appointments by consultantViewModel.appointments.collectAsState()
    val isLoading by consultantViewModel.isLoadingAppointments.collectAsState()

    var selectedStatus by remember { mutableStateOf("ALL") }
    var selectedDate by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        consultantViewModel.fetchAppointments()
    }

    val appointmentDates = remember(appointments) {
        appointments.mapNotNull { it.appointmentDate.takeIf { d -> d.length >= 10 }?.take(10) }.toSet()
    }

    val statusFilters = listOf(
        "ALL" to "Tümü",
        "PENDING" to "Bekleyen",
        "CONFIRMED" to "Onaylı",
        "SCHEDULED" to "Planlandı",
        "COMPLETED" to "Tamamlandı",
        "CANCELLED" to "İptal"
    )

    val filteredAppointments = remember(appointments, selectedStatus, selectedDate) {
        appointments.filter { appt ->
            val matchStatus = selectedStatus == "ALL" || appt.status.equals(selectedStatus, ignoreCase = true)
            val matchDate = selectedDate == null || appt.appointmentDate.startsWith(selectedDate!!)
            matchStatus && matchDate
        }
    }

    Scaffold(
        containerColor = CarvoBackground,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Randevularım",
                        color = CarvoCardSurface,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Geri", tint = CarvoCardSurface)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = CarvoNavyPrimary)
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(CarvoBackground)
        ) {
            // Durum Filtreleri
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                statusFilters.forEach { (key, label) ->
                    val selected = selectedStatus == key
                    FilterChip(
                        selected = selected,
                        onClick = { selectedStatus = key },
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
                            labelColor = CarvoTextPrimary
                        )
                    )
                }
            }

            AppointmentCalendarCard(
                appointmentDates = appointmentDates,
                selectedDate = selectedDate,
                onSelectDate = { selectedDate = it },
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )

            when {
                isLoading && appointments.isEmpty() -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = CarvoNavyPrimary)
                    }
                }
                filteredAppointments.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Default.EventBusy,
                                contentDescription = null,
                                tint = CarvoTextSecondary,
                                modifier = Modifier.size(56.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "Bu kategoride randevunuz bulunmuyor",
                                color = CarvoNavyPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Size atanan veya sizden alınan randevular burada kronolojik olarak görünür.",
                                color = CarvoTextSecondary,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
                else -> {
                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(filteredAppointments, key = { it.id }) { appt ->
                            ConsultantAppointmentCard(
                                appointment = appt,
                                onCallCustomer = { phone ->
                                    val dial = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone"))
                                    context.startActivity(dial)
                                },
                                onChangeStatus = { newStatus ->
                                    consultantViewModel.updateAppointmentStatus(appt.id, newStatus) { _, msg ->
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
}

@Composable
private fun ConsultantAppointmentCard(
    appointment: Appointment,
    onCallCustomer: (String) -> Unit,
    onChangeStatus: (String) -> Unit
) {
    val typeLabel = when (appointment.type.uppercase()) {
        "TEST_DRIVE" -> "Test Sürüşü"
        "APPRAISAL" -> "Ekspertiz"
        "DELIVERY" -> "Araç Teslimatı"
        "CONTRACT" -> "Sözleşme İmza"
        else -> appointment.type
    }

    val (statusLabel, statusBg, statusFg) = when (appointment.status.uppercase()) {
        "PENDING" -> Triple("Onay Bekliyor", Color(0xFFFFF8E1), CarvoPendingYellow)
        "CONFIRMED" -> Triple("Onaylandı", Color(0xFFE8F5E9), CarvoSuccessGreen)
        "SCHEDULED" -> Triple("Planlandı", Color(0xFFE3F2FD), Color(0xFF1565C0))
        "COMPLETED" -> Triple("Tamamlandı", Color(0xFFEDE7F6), Color(0xFF4527A0))
        "CANCELLED" -> Triple("İptal Edildi", Color(0xFFFFEBEE), Color(0xFFC62828))
        else -> Triple(appointment.status, CarvoBackground, CarvoTextPrimary)
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = CarvoCardSurface),
        border = BorderStroke(1.dp, CarvoBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = CarvoNavyPrimary
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Schedule,
                            contentDescription = null,
                            tint = CarvoGoldAccent,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "${appointment.appointmentDate} • ${appointment.appointmentTime}",
                            color = CarvoCardSurface,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = statusBg
                ) {
                    Text(
                        text = statusLabel,
                        color = statusFg,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = CarvoGoldLight
                ) {
                    Text(
                        text = typeLabel,
                        color = CarvoNavyDark,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = appointment.customer?.fullName ?: "Carvo Müşterisi",
                    color = CarvoNavyPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            appointment.vehicle?.let { v ->
                Spacer(modifier = Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.DirectionsCar,
                        contentDescription = null,
                        tint = CarvoNavyLight,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "${v.brand} ${v.seriesModel} (${v.plate})",
                        color = CarvoTextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (!appointment.notes.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Not: ${appointment.notes}",
                    color = CarvoTextSecondary,
                    fontSize = 12.sp
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = CarvoDivider)
            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val customerPhone = appointment.customer?.phone
                if (!customerPhone.isNullOrBlank()) {
                    TextButton(onClick = { onCallCustomer(customerPhone) }) {
                        Icon(Icons.Default.Call, contentDescription = null, tint = CarvoSuccessGreen, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Müşteriyi Ara", color = CarvoSuccessGreen, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                } else {
                    Spacer(modifier = Modifier.width(1.dp))
                }

                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (appointment.status == "PENDING") {
                        FilledTonalButton(
                            onClick = { onChangeStatus("CONFIRMED") },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = Color(0xFFE8F5E9),
                                contentColor = CarvoSuccessGreen
                            )
                        ) {
                            Text("Onayla", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    if (appointment.status in listOf("PENDING", "CONFIRMED", "SCHEDULED")) {
                        FilledTonalButton(
                            onClick = { onChangeStatus("COMPLETED") },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = CarvoNavyPrimary,
                                contentColor = CarvoGoldLight
                            )
                        ) {
                            Text("Tamamla", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
