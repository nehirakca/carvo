package com.example.carvo.ui.screens.customer

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.carvo.data.model.CustomerCreateAppointmentRequest
import com.example.carvo.ui.theme.*
import com.example.carvo.ui.viewmodel.CustomerViewModel
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/**
 * Müşteri (CUSTOMER) Yeni Randevu Oluşturma Ekranı
 * POST /api/customer/appointments
 * Dosya Sahibi: Nehir Akca (feat/customer-panel)
 */
@Composable
fun CustomerCreateAppointmentScreen(
    customerViewModel: CustomerViewModel,
    preselectedVehicleId: String?,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val showroomVehicles by customerViewModel.showroomVehicles.collectAsState()

    LaunchedEffect(Unit) {
        if (showroomVehicles.isEmpty()) {
            customerViewModel.fetchShowroom()
        }
    }

    val upcomingDates = remember {
        val fmtIso = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val fmtLabel = SimpleDateFormat("dd MMM", Locale.forLanguageTag("tr-TR"))
        (0..5).map { offset ->
            val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, offset + 1) }
            fmtIso.format(cal.time) to fmtLabel.format(cal.time)
        }
    }

    val timeSlots = listOf("10:00", "11:30", "13:30", "15:00", "16:30", "18:00")
    val appointmentTypes = listOf(
        "TEST_DRIVE" to "Test Sürüşü",
        "APPRAISAL" to "Ekspertiz İnceleme",
        "CONTRACT" to "Showroom Görüşmesi"
    )

    var selectedVehicleId by remember(preselectedVehicleId) { mutableStateOf(preselectedVehicleId) }
    var showVehicleDropdown by remember { mutableStateOf(false) }
    var selectedType by remember { mutableStateOf("TEST_DRIVE") }
    var selectedDate by remember { mutableStateOf(upcomingDates.first().first) }
    var selectedTime by remember { mutableStateOf("11:30") }
    var notes by remember { mutableStateOf("") }
    var isSubmitting by remember { mutableStateOf(false) }
    var successMessage by remember { mutableStateOf<String?>(null) }

    val selectedVehicle = showroomVehicles.find { it.id == selectedVehicleId }

    if (successMessage != null) {
        AlertDialog(
            onDismissRequest = {
                successMessage = null
                onNavigateBack()
            },
            containerColor = CarvoCardSurface,
            icon = {
                Icon(Icons.Default.EventAvailable, contentDescription = null, tint = CarvoSuccessGreen, modifier = Modifier.size(44.dp))
            },
            title = {
                Text("Randevu Talebiniz Alındı", color = CarvoNavyPrimary, fontWeight = FontWeight.Bold, fontSize = 17.sp)
            },
            text = {
                Text(
                    text = "${successMessage}\n\nTarih: $selectedDate • Saat: $selectedTime",
                    color = CarvoTextSecondary,
                    fontSize = 13.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        successMessage = null
                        onNavigateBack()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CarvoNavyPrimary)
                ) {
                    Text("Tamam", color = CarvoGoldLight, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    Scaffold(
        containerColor = CarvoBackground,
        topBar = {
            CustomerCurvedHeader(
                title = "Randevu Al",
                subtitle = "Test Sürüşü & Showroom Ziyareti",
                titleColor = CarvoGoldAccent,
                onNavigateBack = onNavigateBack
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(CarvoBackground)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. ARAÇ SEÇİMİ
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = CarvoCardSurface),
                border = BorderStroke(1.dp, CarvoBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("İlgilendiğiniz Araç (Opsiyonel)", color = CarvoNavyPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Box {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = CarvoBackground,
                            border = BorderStroke(1.dp, CarvoBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showVehicleDropdown = true }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = selectedVehicle?.let { "${it.year} ${it.brand} ${it.seriesModel} (${it.plate})" }
                                        ?: "Genel Showroom Ziyareti (Araç seçin)",
                                    color = CarvoNavyPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(Icons.Default.KeyboardArrowDown, contentDescription = null, tint = CarvoTextSecondary)
                            }
                        }

                        DropdownMenu(
                            expanded = showVehicleDropdown,
                            onDismissRequest = { showVehicleDropdown = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Genel Showroom Ziyareti", fontSize = 13.sp) },
                                onClick = {
                                    selectedVehicleId = null
                                    showVehicleDropdown = false
                                }
                            )
                            showroomVehicles.take(25).forEach { v ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = "${v.year} ${v.brand} ${v.seriesModel} • ${formatCustomerPrice(v.price)}",
                                            fontSize = 12.5.sp
                                        )
                                    },
                                    onClick = {
                                        selectedVehicleId = v.id
                                        showVehicleDropdown = false
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // 2. RANDEVU TÜRÜ
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = CarvoCardSurface),
                border = BorderStroke(1.dp, CarvoBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Randevu Türü", color = CarvoNavyPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        appointmentTypes.forEach { (key, label) ->
                            val isSel = selectedType == key
                            FilterChip(
                                selected = isSel,
                                onClick = { selectedType = key },
                                label = { Text(label, fontSize = 12.sp, fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = CarvoNavyPrimary,
                                    selectedLabelColor = CarvoGoldLight
                                )
                            )
                        }
                    }
                }
            }

            // 3. TARİH & SAAT SEÇİMİ
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = CarvoCardSurface),
                border = BorderStroke(1.dp, CarvoBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Tarih Seçin", color = CarvoNavyPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        upcomingDates.forEach { (iso, label) ->
                            val isSel = selectedDate == iso
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSel) CarvoNavyPrimary else CarvoBackground,
                                border = BorderStroke(1.dp, if (isSel) CarvoGoldAccent else CarvoBorder),
                                modifier = Modifier.clickable { selectedDate = iso }
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = label,
                                        color = if (isSel) CarvoGoldLight else CarvoNavyPrimary,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    )
                                    Text(
                                        text = iso.takeLast(5),
                                        color = if (isSel) Color.White.copy(alpha = 0.7f) else CarvoTextSecondary,
                                        fontSize = 10.sp
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Saat Dilimi", color = CarvoNavyPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        timeSlots.chunked(3).forEach { rowSlots ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                rowSlots.forEach { slot ->
                                    val isSel = selectedTime == slot
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (isSel) CarvoGoldAccent else CarvoBackground,
                                        border = BorderStroke(1.dp, if (isSel) CarvoGoldAccent else CarvoBorder),
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable { selectedTime = slot }
                                    ) {
                                        Box(
                                            modifier = Modifier.padding(vertical = 10.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = slot,
                                                color = if (isSel) CarvoNavyDark else CarvoNavyPrimary,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.sp
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 4. NOT
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Eklemek İstediğiniz Not (Opsiyonel)") },
                placeholder = { Text("Örn: Takas aracımla geleceğim...") },
                minLines = 2,
                maxLines = 3,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = CarvoCardSurface,
                    unfocusedContainerColor = CarvoCardSurface,
                    focusedBorderColor = CarvoGoldAccent,
                    unfocusedBorderColor = CarvoBorder
                ),
                modifier = Modifier.fillMaxWidth()
            )

            // 5. GÖNDER BUTONU
            Button(
                onClick = {
                    if (!isSubmitting) {
                        isSubmitting = true
                        customerViewModel.createAppointment(
                            CustomerCreateAppointmentRequest(
                                vehicleId = selectedVehicleId,
                                appointmentDate = selectedDate,
                                appointmentTime = selectedTime,
                                type = selectedType,
                                notes = notes.trim().ifBlank { null }
                            )
                        ) { ok, msg ->
                            isSubmitting = false
                            if (ok) {
                                successMessage = msg
                            } else {
                                Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                            }
                        }
                    }
                },
                enabled = !isSubmitting,
                colors = ButtonDefaults.buttonColors(containerColor = CarvoNavyPrimary),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = CarvoGoldAccent)
                } else {
                    Icon(Icons.Default.EventAvailable, contentDescription = null, tint = CarvoGoldAccent)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Randevu Talebini Gönder", color = CarvoGoldLight, fontWeight = FontWeight.ExtraBold, fontSize = 14.5.sp)
                }
            }
        }
    }
}
