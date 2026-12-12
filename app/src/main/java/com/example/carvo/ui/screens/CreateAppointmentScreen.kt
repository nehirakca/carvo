package com.example.carvo.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.carvo.data.model.CreateAppointmentRequest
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
    val currentUser by viewModel.currentUser.collectAsState()
    val customers by viewModel.customers.collectAsState()
    val vehicles by viewModel.vehicles.collectAsState()
    val consultants by viewModel.consultants.collectAsState()
    val appointments by viewModel.appointments.collectAsState()

    val isCustomer = currentUser?.role == "CUSTOMER"
    val selectableVehicles = remember(vehicles, isCustomer) {
        if (isCustomer) vehicles.filter { it.status == "ACTIVE" } else vehicles
    }

    var appointmentDate by remember { mutableStateOf("2026-12-15") }
    var selectedTimeSlot by remember { mutableStateOf("14:30") }
    var selectedType by remember { mutableStateOf("TEST_DRIVE") }
    var selectedCustomerId by remember { mutableStateOf("") }
    var selectedVehicleId by remember { mutableStateOf(preselectedVehicleId ?: "") }
    var selectedConsultantId by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var isSubmitting by remember { mutableStateOf(false) }

    LaunchedEffect(preselectedVehicleId, selectableVehicles) {
        if (!preselectedVehicleId.isNullOrBlank()) {
            selectedVehicleId = preselectedVehicleId
        } else if (selectableVehicles.isNotEmpty() && selectedVehicleId.isBlank()) {
            selectedVehicleId = selectableVehicles.first().id
        }
    }

    LaunchedEffect(customers, isCustomer) {
        if (!isCustomer && customers.isNotEmpty() && selectedCustomerId.isBlank()) {
            selectedCustomerId = customers.first().id
        }
    }

    LaunchedEffect(consultants) {
        if (consultants.isNotEmpty() && selectedConsultantId.isBlank()) {
            selectedConsultantId = consultants.first().id
        }
    }

    val allTimeSlots = listOf("09:30", "10:30", "11:30", "14:00", "14:30", "15:30", "16:30", "17:30")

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
        "Ekspertiz & İnceleme" to "APPRAISAL",
        "Araç Teslimatı" to "DELIVERY",
        "Sözleşme & İmza" to "CONTRACT",
        "Genel Danışmanlık" to "OTHER"
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (isCustomer) "Test Sürüşü & Ekspertiz Talebi" else "Randevu Planla",
                        fontWeight = FontWeight.Bold,
                        color = CarvoCardSurface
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
                        Text(
                            text = if (isCustomer)
                                "Randevu talebiniz seçtiğiniz danışman müsaitliğine göre yöneticinin onayına iletilir."
                            else
                                "Danışman müsaitlik durumu anlık kontrol edilir, dolu saatler seçilemez.",
                            fontSize = 11.sp,
                            color = CarvoTextSecondary
                        )
                    }
                }
            }

            // 1. DANIŞMAN SEÇİMİ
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
                        Text("1. Satış Danışmanı Seçin", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = CarvoNavyPrimary)
                        Surface(shape = RoundedCornerShape(8.dp), color = CarvoGoldAccent.copy(alpha = 0.15f)) {
                            Text(
                                text = "${consultants.size} Danışman",
                                color = CarvoNavyPrimary,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    val consultantOptions = consultants.map { "${it.fullName} • ${it.branchId ?: "Maslak"}" }
                    val selectedConsultantStr = consultants.find { it.id == selectedConsultantId }?.let {
                        "${it.fullName} • ${it.branchId ?: "Maslak"}"
                    } ?: if (consultants.isNotEmpty()) consultantOptions.first() else "Danışman Yok"

                    FormDropdownSelector(
                        label = "Yetkili Danışman",
                        options = consultantOptions,
                        selected = selectedConsultantStr,
                        onSelect = { selectedStr ->
                            val matched = consultants.find { "${it.fullName} • ${it.branchId ?: "Maslak"}" == selectedStr }
                            if (matched != null) selectedConsultantId = matched.id
                        }
                    )

                    val currentConsultant = consultants.find { it.id == selectedConsultantId }
                    if (currentConsultant != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(shape = RoundedCornerShape(10.dp), color = CarvoBackground, modifier = Modifier.fillMaxWidth()) {
                            Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(modifier = Modifier.size(36.dp).background(CarvoNavyPrimary, CircleShape), contentAlignment = Alignment.Center) {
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

            // 2. Randevu Nedeni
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

            // 3. Tarih ve Saat Seçimi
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

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(allTimeSlots) { slot ->
                            val isBooked = bookedTimeSlots.contains(slot)
                            val isSelected = selectedTimeSlot == slot

                            if (isBooked) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = Color(0xFFFFEBEE),
                                    border = BorderStroke(1.dp, Color(0xFFFFCDD2)),
                                    modifier = Modifier.clickable {
                                        Toast.makeText(context, "Bu saat diliminde danışmanımızın başka bir randevusu mevcuttur!", Toast.LENGTH_SHORT).show()
                                    }
                                ) {
                                    Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Text(slot, fontSize = 12.sp, color = Color(0xFFC62828), textDecoration = TextDecoration.LineThrough)
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("DOLU", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color(0xFFC62828))
                                    }
                                }
                            } else {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (isSelected) CarvoGoldAccent else CarvoBackground,
                                    border = if (isSelected) BorderStroke(1.dp, CarvoGoldAccent) else null,
                                    modifier = Modifier.clickable { selectedTimeSlot = slot }
                                ) {
                                    Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                        if (isSelected) {
                                            Icon(Icons.Default.Check, contentDescription = null, tint = CarvoNavyDark, modifier = Modifier.size(14.dp))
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
                    Text(
                        text = if (isCustomer) "4. İletişim ve Araç Bilgisi" else "4. Müşteri ve Araç Bilgisi",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = CarvoNavyPrimary
                    )

                    if (isCustomer) {
                        Surface(shape = RoundedCornerShape(10.dp), color = CarvoBackground, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text("Talep Eden: ${currentUser?.fullName ?: "Müşteri"}", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = CarvoNavyPrimary)
                                Text("E-posta: ${currentUser?.email ?: "-"} • Tel: ${currentUser?.phone ?: "-"}", fontSize = 11.sp, color = CarvoTextSecondary)
                            }
                        }
                    } else {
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
                    }

                    FormDropdownSelector(
                        label = "İlgili Araç",
                        options = selectableVehicles.map { "${it.brand} ${it.seriesModel} - ${it.plate}" },
                        selected = selectableVehicles.find { it.id == selectedVehicleId }?.let { "${it.brand} ${it.seriesModel} - ${it.plate}" }
                            ?: if (selectableVehicles.isNotEmpty()) "${selectableVehicles.first().brand} ${selectableVehicles.first().seriesModel} - ${selectableVehicles.first().plate}" else "Araç Yok",
                        onSelect = { selectedStr ->
                            val matched = selectableVehicles.find { "${it.brand} ${it.seriesModel} - ${it.plate}" == selectedStr }
                            if (matched != null) selectedVehicleId = matched.id
                        }
                    )

                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Randevu Notları") },
                        placeholder = { Text("Örn: Test sürüşü ve ekspertiz raporu inceleme talebi.") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        minLines = 2
                    )
                }
            }

            Button(
                onClick = {
                    if (!isCustomer && selectedCustomerId.isBlank()) {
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
                        customerId = if (isCustomer) "" else selectedCustomerId,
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
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(color = CarvoGoldAccent, modifier = Modifier.size(22.dp))
                } else {
                    Icon(Icons.Default.EventAvailable, contentDescription = null, tint = CarvoGoldAccent)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isCustomer) "Randevu Talebi Gönder" else "Randevuyu Onayla ve Takvime Ekle",
                        color = CarvoCardSurface,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }
            }
        }
    }
}
