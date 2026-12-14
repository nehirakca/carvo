package com.example.carvo.ui.screens.customer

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
import com.example.carvo.ui.navigation.Screen
import com.example.carvo.ui.theme.*
import com.example.carvo.ui.viewmodel.CustomerViewModel

/**
 * Müşteri (CUSTOMER) Randevularım Ekranı
 * GET /api/customer/appointments & PATCH /api/customer/appointments/:id/cancel
 * Dosya Sahibi: Nehir Akca (feat/customer-panel)
 */
@Composable
fun CustomerAppointmentsScreen(
    customerViewModel: CustomerViewModel,
    onNavigateTab: (String) -> Unit,
    onNavigate: (String) -> Unit
) {
    val context = LocalContext.current
    val appointments by customerViewModel.appointments.collectAsState()
    val isLoading by customerViewModel.isLoadingAppointments.collectAsState()
    val notifications by customerViewModel.notifications.collectAsState()
    val unreadMessages by customerViewModel.totalUnreadMessages.collectAsState()

    var selectedStatus by remember { mutableStateOf("ALL") }
    var selectedDate by remember { mutableStateOf<String?>(null) }
    var cancelTargetId by remember { mutableStateOf<String?>(null) }

    val appointmentDates = remember(appointments) {
        appointments.mapNotNull { it.appointmentDate.takeIf { d -> d.length >= 10 }?.take(10) }.toSet()
    }

    val unreadCount = notifications.count { !it.isRead }

    LaunchedEffect(Unit) {
        customerViewModel.fetchAppointments()
        customerViewModel.fetchNotifications()
        customerViewModel.fetchMessageThreads()
    }

    val statusFilters = listOf(
        "ALL" to "Tümü",
        "PENDING" to "Onay Bekliyor",
        "CONFIRMED" to "Onaylandı",
        "COMPLETED" to "Tamamlandı",
        "CANCELLED" to "İptal"
    )

    val filtered = remember(appointments, selectedStatus, selectedDate) {
        appointments.filter { a ->
            val matchStatus = selectedStatus == "ALL" || a.status.equals(selectedStatus, ignoreCase = true)
            val matchDate = selectedDate == null || a.appointmentDate.startsWith(selectedDate!!)
            matchStatus && matchDate
        }
    }

    if (cancelTargetId != null) {
        AlertDialog(
            onDismissRequest = { cancelTargetId = null },
            containerColor = CarvoCardSurface,
            title = { Text("Randevuyu İptal Et", color = CarvoNavyPrimary, fontWeight = FontWeight.Bold) },
            text = { Text("Bu randevuyu iptal etmek istediğinize emin misiniz?", color = CarvoTextSecondary, fontSize = 13.sp) },
            confirmButton = {
                Button(
                    onClick = {
                        val id = cancelTargetId!!
                        cancelTargetId = null
                        customerViewModel.cancelAppointment(id) { _, msg ->
                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC62828))
                ) {
                    Text("İptal Et", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { cancelTargetId = null }) {
                    Text("Vazgeç", color = CarvoTextSecondary)
                }
            }
        )
    }

    Scaffold(
        containerColor = CarvoBackground,
        topBar = {
            CustomerCurvedHeader(
                title = "Randevularım",
                trailingContent = {
                    Button(
                        onClick = { onNavigate(Screen.CreateAppointment.createRoute()) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CarvoGoldAccent,
                            contentColor = CarvoNavyDark
                        ),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 9.dp, vertical = 5.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(3.dp))
                        Text("Yeni", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
            )
        },
        bottomBar = {
            CustomerBottomBar(
                currentRoute = Screen.Reports.route,
                unreadNotificationCount = unreadCount,
                unreadMessageCount = unreadMessages,
                onNavigateTab = onNavigateTab
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(CarvoBackground)
        ) {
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
                filtered.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(28.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Default.EventAvailable, contentDescription = null, tint = CarvoGoldAccent, modifier = Modifier.size(58.dp))
                            Spacer(modifier = Modifier.height(10.dp))
                            Text("Henüz randevunuz bulunmuyor", color = CarvoNavyPrimary, fontWeight = FontWeight.Bold, fontSize = 15.5.sp)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("Test sürüşü veya ekspertiz için hemen randevu oluşturabilirsiniz.", color = CarvoTextSecondary, fontSize = 12.sp)
                            Spacer(modifier = Modifier.height(14.dp))
                            Button(
                                onClick = { onNavigate(Screen.CreateAppointment.createRoute()) },
                                colors = ButtonDefaults.buttonColors(containerColor = CarvoNavyPrimary),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Test Sürüşü Randevusu Al", color = CarvoGoldLight, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
                else -> {
                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(filtered, key = { it.id }) { appt ->
                            CustomerAppointmentCard(
                                appointment = appt,
                                onMessageConsultant = {
                                    onNavigateTab(Screen.Messages.route)
                                },
                                onCancel = { cancelTargetId = appt.id }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CustomerAppointmentCard(
    appointment: Appointment,
    onMessageConsultant: () -> Unit,
    onCancel: () -> Unit
) {
    val typeLabel = when (appointment.type.uppercase()) {
        "TEST_DRIVE" -> "Test Sürüşü"
        "APPRAISAL" -> "Ekspertiz"
        "DELIVERY" -> "Araç Teslimatı"
        "CONTRACT" -> "Sözleşme Görüşmesi"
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
                Surface(shape = RoundedCornerShape(10.dp), color = CarvoNavyPrimary) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Schedule, contentDescription = null, tint = CarvoGoldAccent, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "${appointment.appointmentDate} • ${appointment.appointmentTime}",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Surface(shape = RoundedCornerShape(8.dp), color = statusBg) {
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

            Surface(shape = RoundedCornerShape(6.dp), color = CarvoGoldLight) {
                Text(
                    text = typeLabel,
                    color = CarvoNavyDark,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }

            appointment.vehicle?.let { v ->
                Spacer(modifier = Modifier.height(7.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.DirectionsCar, contentDescription = null, tint = CarvoNavyPrimary, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "${v.brand} ${v.seriesModel} (${v.plate})",
                        color = CarvoNavyPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            appointment.consultant?.let { cons ->
                Spacer(modifier = Modifier.height(5.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Person, contentDescription = null, tint = CarvoGoldAccent, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Carvo Danışmanı: ${cons.fullName}",
                        color = CarvoTextSecondary,
                        fontSize = 12.sp
                    )
                }
            }

            if (!appointment.notes.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text("Not: ${appointment.notes}", color = CarvoTextSecondary, fontSize = 11.5.sp)
            }

            val canCancel = appointment.status in listOf("PENDING", "CONFIRMED", "SCHEDULED")
            val hasConsultant = appointment.consultant != null
            if (canCancel || hasConsultant) {
                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = CarvoDivider)
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (hasConsultant) {
                        TextButton(onClick = onMessageConsultant) {
                            Icon(Icons.Default.Chat, contentDescription = null, tint = CarvoNavyPrimary, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Mesaj Gönder", color = CarvoNavyPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    } else {
                        Spacer(modifier = Modifier.width(1.dp))
                    }

                    if (canCancel) {
                        TextButton(onClick = onCancel) {
                            Icon(Icons.Default.Cancel, contentDescription = null, tint = Color(0xFFC62828), modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("İptal Et", color = Color(0xFFC62828), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
