package com.example.carvo.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.carvo.data.model.CreateAppointmentRequest
import com.example.carvo.data.model.User
import com.example.carvo.ui.theme.*
import com.example.carvo.ui.viewmodel.CarvoViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateAppointmentScreen(
    viewModel: CarvoViewModel,
    preselectedVehicleId: String? = null,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val customers by viewModel.customers.collectAsState()
    val vehicles by viewModel.vehicles.collectAsState()
    val consultants by viewModel.consultants.collectAsState()
    val appointments by viewModel.appointments.collectAsState()

    var appointmentDate by remember { mutableStateOf("2026-11-26") }
    var selectedTimeSlot by remember { mutableStateOf("14:30") }
    var selectedType by remember { mutableStateOf("TEST_DRIVE") }
    var selectedCustomerId by remember { mutableStateOf("") }
    var selectedVehicleId by remember { mutableStateOf(preselectedVehicleId ?: "") }
    var selectedConsultantId by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var isSubmitting by remember { mutableStateOf(false) }

    // Varsayılan seçimleri hazırla
    LaunchedEffect(preselectedVehicleId, vehicles) {
        if (!preselectedVehicleId.isNullOrBlank()) {
            selectedVehicleId = preselectedVehicleId
        } else if (vehicles.isNotEmpty() && selectedVehicleId.isBlank()) {
            selectedVehicleId = vehicles.first().id
        }
    }

    LaunchedEffect(customers) {
        if (customers.isNotEmpty() && selectedCustomerId.isBlank()) {
            selectedCustomerId = customers.first().id
        }
    }

    LaunchedEffect(consultants) {
        if (consultants.isNotEmpty() && selectedConsultantId.isBlank()) {
            selectedConsultantId = consultants.first().id
        }
    }

    val allTimeSlots = listOf("09:30", "10:30", "11:30", "14:00", "14:30", "15:30", "16:30", "17:30")

    // Seçilen danışmanın seçili tarihteki DOLU saatlerini hesapla
    val bookedTimeSlots by remember(selectedConsultantId, appointmentDate, appointments) {
        derivedStateOf {
            appointments
                .filter { appt ->
                    appt.consultantId == selectedConsultantId &&
                            appt.appointmentDate == appointmentDate.trim() &&
                            appt.status != "CANCELLED"
                }
                .map { it.appointmentTime.trim() }
                .toSet()
        }
    }

    // Eğer şu an seçili olan saat danışmanın dolu saatine denk gelirse, ilk boş saate otomatik geç
    LaunchedEffect(bookedTimeSlots) {
        if (bookedTimeSlots.contains(selectedTimeSlot)) {
            val firstAvailable = allTimeSlots.firstOrNull { !bookedTimeSlots.contains(it) }
            if (firstAvailable != null) {
                selectedTimeSlot = firstAvailable
            }
        }
    }

    val appointmentTypes = listOf(
        "Test Sürüşü" to "TEST_DRIVE",
        "Ekspertiz & Alım" to "APPRAISAL",
        "Araç Teslimatı" to "DELIVERY",
        "Sözleşme & İmza" to "CONTRACT",
        "Genel Danışmanlık" to "OTHER"
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Randevu Planla",
                        fontWeight = FontWeight.Bold,
                        color = CarvoCardSurface
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = "Geri",
                            tint = CarvoCardSurface
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = CarvoNavyPrimary)
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(CarvoBackground)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Başlık & Açıklama Kartı
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = CarvoCardSurface)
            ) {
                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.CalendarMonth, contentDescription = null, tint = CarvoGoldAccent, modifier = Modifier.size(28.dp))
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text("Showroom & Ekspertiz Randevusu", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = CarvoNavyPrimary)
                        Text("Danışman müsaitlik durumu anlık kontrol edilir, dolu saatler seçilemez.", fontSize = 11.sp, color = CarvoTextSecondary)
                    }
                }
            }

            // 1. DANIŞMAN SEÇİMİ (ZORUNLU VE MÜSAİTLİK KONTROLLÜ)
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = CarvoCardSurface)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "1. Satış / Müşteri Danışmanı Seçin",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = CarvoNavyPrimary
                        )
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = CarvoGoldAccent.copy(alpha = 0.15f)
                        ) {
                            Text(
                                text = "${consultants.size} Danışman Aktif",
                                color = CarvoNavyPrimary,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    val consultantOptions = consultants.map {
                        "${it.fullName} • ${it.branchId ?: "Maslak"}"
                    }
                    val selectedConsultantStr = consultants.find { it.id == selectedConsultantId }?.let {
                        "${it.fullName} • ${it.branchId ?: "Maslak"}"
                    } ?: if (consultants.isNotEmpty()) "${consultants.first().fullName} • ${consultants.first().branchId ?: "Maslak"}" else "Danışman Yok"

                    FormDropdownSelector(
                        label = "Yetkili Danışman",
                        options = consultantOptions,
                        selected = selectedConsultantStr,
                        onSelect = { selectedStr ->
                            val matched = consultants.find { "${it.fullName} • ${it.branchId ?: "Maslak"}" == selectedStr }
                            if (matched != null) {
                                selectedConsultantId = matched.id
                            }
                        }
                    )

                    // Seçili Danışman Bilgi Rozeti
                    val currentConsultant = consultants.find { it.id == selectedConsultantId }
                    if (currentConsultant != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = CarvoBackground,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .background(CarvoNavyPrimary, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.Person, contentDescription = null, tint = CarvoGoldAccent, modifier = Modifier.size(20.dp))
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(currentConsultant.fullName, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = CarvoNavyPrimary)
                                    Text("Tel: ${currentConsultant.phone ?: "0533 000 0000"} • Şube: ${currentConsultant.branchId ?: "CRV-MASLAK-02"}", fontSize = 11.sp, color = CarvoTextSecondary)
                                }
                            }
                        }
                    }
                }
            }

            // 2. Randevu Nedeni Çipleri
            Text("2. Randevu Nedeni", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = CarvoNavyPrimary)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(appointmentTypes) { (title, key) ->
                    val isSelected = selectedType == key
                    FilterChip(
                        selected = isSelected,
                        onClick = { selectedType = key },
                        label = { Text(title, fontSize = 12.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CarvoNavyPrimary,
                            selectedLabelColor = CarvoCardSurface,
                            containerColor = CarvoCardSurface,
                            labelColor = CarvoTextPrimary
                        )
                    )
                }
            }

            // 3. Tarih ve Saat Seçimi (Müsaitlik Kontrollü)
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = CarvoCardSurface)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("3. Tarih ve Saat Seçimi", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = CarvoNavyPrimary)
                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = appointmentDate,
                        onValueChange = { appointmentDate = it },
                        label = { Text("Randevu Tarihi (YYYY-AA-GG)") },
                        leadingIcon = { Icon(Icons.Default.DateRange, contentDescription = null, tint = CarvoNavyLight) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Saat Dilimi Seçimi", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = CarvoNavyPrimary)
                        Text(
                            text = if (bookedTimeSlots.isEmpty()) "Tüm saatler müsait" else "${bookedTimeSlots.size} saat dolu",
                            fontSize = 11.sp,
                            color = if (bookedTimeSlots.isEmpty()) CarvoSuccessGreen else CarvoWarningOrange,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Saat Butonları (Dolu olanlar pasif ve kırmızı etiketli)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(allTimeSlots) { slot ->
                            val isBooked = bookedTimeSlots.contains(slot)
                            val isSelected = selectedTimeSlot == slot

                            if (isBooked) {
                                // DOLU SAAT - Seçilemez (Disabled)
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = Color(0xFFFFEBEE),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFFFCDD2)),
                                    modifier = Modifier.clickable {
                                        Toast.makeText(
                                            context,
                                            "Bu saat diliminde danışmanımızın başka bir randevusu mevcuttur!",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = slot,
                                            fontSize = 12.sp,
                                            color = Color(0xFFC62828),
                                            textDecoration = TextDecoration.LineThrough
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "DOLU",
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFFC62828)
                                        )
                                    }
                                }
                            } else {
                                // MÜSAİT SAAT - Seçilebilir
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (isSelected) CarvoGoldAccent else CarvoBackground,
                                    border = if (isSelected) androidx.compose.foundation.BorderStroke(1.dp, CarvoGoldAccent) else null,
                                    modifier = Modifier.clickable {
                                        selectedTimeSlot = slot
                                    }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (isSelected) {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = null,
                                                tint = CarvoNavyDark,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                        }
                                        Text(
                                            text = slot,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                            fontSize = 12.sp,
                                            color = if (isSelected) CarvoNavyDark else CarvoNavyPrimary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 4. Müşteri & Araç Seçimi
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = CarvoCardSurface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("4. Müşteri ve Araç Bilgisi", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = CarvoNavyPrimary)

                    // Müşteri Dropdown
                    FormDropdownSelector(
                        label = "Müşteri Seçin",
                        options = customers.map { "${it.fullName} (${it.phone})" },
                        selected = customers.find { it.id == selectedCustomerId }?.let { "${it.fullName} (${it.phone})" }
                            ?: if (customers.isNotEmpty()) "${customers.first().fullName} (${customers.first().phone})" else "Müşteri Yok",
                        onSelect = { selectedStr ->
                            val matched = customers.find { "${it.fullName} (${it.phone})" == selectedStr }
                            if (matched != null) selectedCustomerId = matched.id
                        }
                    )

                    // Araç Dropdown
                    FormDropdownSelector(
                        label = "İlgili Araç",
                        options = vehicles.map { "${it.brand} ${it.seriesModel} - ${it.plate}" },
                        selected = vehicles.find { it.id == selectedVehicleId }?.let { "${it.brand} ${it.seriesModel} - ${it.plate}" }
                            ?: if (vehicles.isNotEmpty()) "${vehicles.first().brand} ${vehicles.first().seriesModel} - ${vehicles.first().plate}" else "Araç Yok",
                        onSelect = { selectedStr ->
                            val matched = vehicles.find { "${it.brand} ${it.seriesModel} - ${it.plate}" == selectedStr }
                            if (matched != null) selectedVehicleId = matched.id
                        }
                    )

                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Randevu Notları") },
                        placeholder = { Text("Örn: Müşteri araç test sürüşü ve takas ön incelemesi talep etti.") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        minLines = 2
                    )
                }
            }

            // KAYDET BUTONU
            Button(
                onClick = {
                    if (selectedCustomerId.isBlank()) {
                        Toast.makeText(context, "Lütfen müşteri seçiniz", Toast.LENGTH_SHORT).show()
                        return@Button
                    }

                    if (bookedTimeSlots.contains(selectedTimeSlot)) {
                        Toast.makeText(context, "Seçilen saatte danışman doludur. Lütfen başka bir saat seçiniz.", Toast.LENGTH_SHORT).show()
                        return@Button
                    }

                    isSubmitting = true
                    val req = CreateAppointmentRequest(
                        appointmentDate = appointmentDate,
                        appointmentTime = selectedTimeSlot,
                        type = selectedType,
                        vehicleId = selectedVehicleId.ifBlank { null },
                        customerId = selectedCustomerId,
                        consultantId = selectedConsultantId.ifBlank { null },
                        notes = notes.ifBlank { null }
                    )

                    viewModel.createAppointment(req) { success, msg ->
                        isSubmitting = false
                        Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                        if (success) {
                            onNavigateBack()
                        }
                    }
                },
                enabled = !isSubmitting,
                colors = ButtonDefaults.buttonColors(containerColor = CarvoNavyPrimary),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(color = CarvoGoldAccent, modifier = Modifier.size(22.dp))
                } else {
                    Icon(Icons.Default.EventAvailable, contentDescription = null, tint = CarvoGoldAccent)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Randevuyu Onayla ve Takvime Ekle",
                        color = CarvoCardSurface,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }
            }
        }
    }
}
