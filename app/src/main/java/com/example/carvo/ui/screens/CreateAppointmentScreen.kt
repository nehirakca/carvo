package com.example.carvo.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
    val customers by viewModel.customers.collectAsState()
    val vehicles by viewModel.vehicles.collectAsState()

    var appointmentDate by remember { mutableStateOf("2026-11-26") }
    var selectedTimeSlot by remember { mutableStateOf("14:30") }
    var selectedType by remember { mutableStateOf("TEST_DRIVE") }
    var selectedCustomerId by remember { mutableStateOf("") }
    var selectedVehicleId by remember { mutableStateOf(preselectedVehicleId ?: "") }
    var notes by remember { mutableStateOf("") }
    var isSubmitting by remember { mutableStateOf(false) }

    // Eğer parametre olarak vehicleId gelirse ilk aracı seçili yap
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

    val timeSlots = listOf("09:30", "10:30", "11:30", "14:00", "14:30", "15:30", "16:30", "17:30")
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
                        Text("Çakışmaları önlemek için saatler otomatik kontrol edilir.", fontSize = 11.sp, color = CarvoTextSecondary)
                    }
                }
            }

            // 1. Randevu Nedeni Çipleri
            Text("Randevu Nedeni", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = CarvoNavyPrimary)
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

            // 2. Tarih ve Saat Seçimi
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = CarvoCardSurface)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Tarih ve Saat", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = CarvoNavyPrimary)
                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = appointmentDate,
                        onValueChange = { appointmentDate = it },
                        label = { Text("Randevu Tarihi (YYYY-AA-GG)") },
                        leadingIcon = { Icon(Icons.Default.DateRange, contentDescription = null, tint = CarvoNavyLight) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    )

                    Spacer(modifier = Modifier.height(12.dp))
                    Text("Uygun Saat Dilimi Seçin", fontSize = 12.sp, color = CarvoTextSecondary)
                    Spacer(modifier = Modifier.height(8.dp))

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(timeSlots) { slot ->
                            val isSelected = selectedTimeSlot == slot
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (isSelected) CarvoGoldAccent else CarvoBackground,
                                modifier = Modifier
                                    .padding(vertical = 2.dp)
                            ) {
                                Button(
                                    onClick = { selectedTimeSlot = slot },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (isSelected) CarvoGoldAccent else CarvoBackground,
                                        contentColor = if (isSelected) CarvoNavyDark else CarvoNavyPrimary
                                    ),
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = slot,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 3. Müşteri & Araç Seçimi
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = CarvoCardSurface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Kişi ve Araç Detayı", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = CarvoNavyPrimary)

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

                    isSubmitting = true
                    val req = CreateAppointmentRequest(
                        appointmentDate = appointmentDate,
                        appointmentTime = selectedTimeSlot,
                        type = selectedType,
                        vehicleId = selectedVehicleId.ifBlank { null },
                        customerId = selectedCustomerId,
                        consultantId = null,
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
