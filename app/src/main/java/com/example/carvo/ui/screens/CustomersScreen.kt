package com.example.carvo.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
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
import com.example.carvo.data.model.CreateCustomerRequest
import com.example.carvo.data.model.Customer
import com.example.carvo.ui.theme.*
import com.example.carvo.ui.viewmodel.CarvoViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomersScreen(
    viewModel: CarvoViewModel,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val customers by viewModel.customers.collectAsState()
    val isLoading by viewModel.isLoadingCustomers.collectAsState()

    var searchQuery by remember { mutableStateOf("") }
    var showAddCustomerDialog by remember { mutableStateOf(false) }

    val displayedCustomers = remember(customers, searchQuery) {
        if (searchQuery.isBlank()) customers
        else customers.filter {
            it.fullName.contains(searchQuery, ignoreCase = true) ||
                    it.phone.contains(searchQuery) ||
                    (it.email != null && it.email.contains(searchQuery, ignoreCase = true))
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Müşterilerim (CRM)",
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
                actions = {
                    // + YENİ MÜŞTERİ EKLE ALTIN BUTONU
                    Button(
                        onClick = { showAddCustomerDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = CarvoGoldAccent),
                        shape = RoundedCornerShape(20.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.padding(end = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.PersonAdd,
                            contentDescription = null,
                            tint = CarvoNavyDark,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "+ Yeni Müşteri",
                            color = CarvoNavyDark,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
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
        ) {
            // Arama Çubuğu
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("İsim veya telefon numarası ara...", fontSize = 13.sp) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = CarvoNavyLight) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = CarvoCardSurface,
                    unfocusedContainerColor = CarvoCardSurface,
                    focusedBorderColor = CarvoNavyPrimary,
                    unfocusedBorderColor = CarvoBorder
                ),
                singleLine = true
            )

            if (isLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = CarvoGoldAccent)
                }
            } else if (displayedCustomers.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.PeopleOutline, contentDescription = null, tint = CarvoTextSecondary, modifier = Modifier.size(60.dp))
                        Spacer(modifier = Modifier.height(10.dp))
                        Text("Kayıtlı müşteri bulunamadı", color = CarvoTextSecondary, fontSize = 14.sp)
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(displayedCustomers) { customer ->
                        CustomerCard(
                            customer = customer,
                            onStatusChange = { newStatus ->
                                viewModel.updateCustomerLeadStatus(customer.id, newStatus)
                                Toast.makeText(context, "Müşteri durumu güncellendi: $newStatus", Toast.LENGTH_SHORT).show()
                            }
                        )
                    }
                }
            }
        }
    }

    // YENİ MÜŞTERİ EKLE DİALOGU
    if (showAddCustomerDialog) {
        AddCustomerDialog(
            onDismiss = { showAddCustomerDialog = false },
            onConfirm = { newReq ->
                viewModel.createCustomer(newReq) { success, msg ->
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                    if (success) showAddCustomerDialog = false
                }
            }
        )
    }
}

@Composable
fun CustomerCard(
    customer: Customer,
    onStatusChange: (String) -> Unit
) {
    val context = LocalContext.current

    // Baş harfler
    val initials = customer.fullName.split(" ")
        .mapNotNull { it.firstOrNull()?.uppercase() }
        .take(2)
        .joinToString("")

    val (statusLabel, statusColor) = when (customer.leadStatus) {
        "POTENTIAL" -> "Potansiyel Alıcı" to CarvoNavyLight
        "CREDIT_STAGE" -> "Kredi Aşamasında" to CarvoWarningOrange
        "NEGOTIATION" -> "Pazarlık / Teklif" to CarvoPendingYellow
        "CLOSED" -> "Satış Tamamlandı" to CarvoSuccessGreen
        else -> customer.leadStatus to CarvoNavyLight
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = CarvoCardSurface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Baş Harf Avatarı
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .background(CarvoNavyPrimary, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = initials,
                        color = CarvoGoldAccent,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = customer.fullName,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = CarvoNavyPrimary
                    )
                    Text(
                        text = customer.phone,
                        fontSize = 12.sp,
                        color = CarvoTextSecondary
                    )
                }

                // Statü Rozeti
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = statusColor.copy(alpha = 0.15f)
                ) {
                    Text(
                        text = statusLabel,
                        color = statusColor,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // İlgilendiği Araç / Not
            if (customer.interestedVehicle != null) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = CarvoBackground,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.DirectionsCar, contentDescription = null, tint = CarvoNavyLight, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "İlgilendiği Araç: ${customer.interestedVehicle.brand} ${customer.interestedVehicle.seriesModel} (${customer.interestedVehicle.plate})",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = CarvoNavyPrimary
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
            }

            if (!customer.notes.isNullOrBlank()) {
                Text(
                    text = "Not: ${customer.notes}",
                    fontSize = 11.sp,
                    color = CarvoTextSecondary,
                    maxLines = 2
                )
                Spacer(modifier = Modifier.height(10.dp))
            }

            Divider(color = CarvoBorder)
            Spacer(modifier = Modifier.height(8.dp))

            // İLETİŞİME GEÇ BUTONLARI (Telefon & WhatsApp)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Telefon Araması
                OutlinedButton(
                    onClick = {
                        val dialIntent = Intent(Intent.ACTION_DIAL).apply {
                            data = Uri.parse("tel:${customer.phone}")
                        }
                        context.startActivity(dialIntent)
                    },
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Icon(Icons.Default.Phone, contentDescription = null, tint = CarvoNavyPrimary, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Ara", color = CarvoNavyPrimary, fontSize = 12.sp)
                }

                Spacer(modifier = Modifier.width(8.dp))

                // WhatsApp Mesajı
                Button(
                    onClick = {
                        val cleanPhone = customer.phone.replace(Regex("[^0-9]"), "")
                        val targetPhone = if (cleanPhone.startsWith("0")) "90" + cleanPhone.substring(1) else cleanPhone
                        val url = "https://wa.me/$targetPhone?text=${Uri.encode("Merhaba Sayın ${customer.fullName}, Carvo Otomotiv'den iletişime geçiyorum.")}"
                        val wpIntent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                        context.startActivity(wpIntent)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF25D366)),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Icon(Icons.Default.Chat, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("WhatsApp", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun AddCustomerDialog(
    onDismiss: () -> Unit,
    onConfirm: (CreateCustomerRequest) -> Unit
) {
    var fullName by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var tcTaxNo by remember { mutableStateOf("") }
    var customerType by remember { mutableStateOf("BUYER") }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("Yeni Müşteri Ekle", fontWeight = FontWeight.Bold, color = CarvoNavyPrimary)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it },
                    label = { Text("Ad Soyad") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Telefon Numarası") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("E-posta (İsteğe Bağlı)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = tcTaxNo,
                    onValueChange = { tcTaxNo = it },
                    label = { Text("T.C. / Vergi No (İsteğe Bağlı)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Görüşme Notları") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (fullName.isNotBlank() && phone.isNotBlank()) {
                        onConfirm(
                            CreateCustomerRequest(
                                fullName = fullName,
                                tcTaxNo = tcTaxNo.ifBlank { null },
                                phone = phone,
                                email = email.ifBlank { null },
                                customerType = customerType,
                                leadStatus = "POTENTIAL",
                                interestedVehicleId = null,
                                budgetMin = null,
                                budgetMax = null,
                                notes = notes.ifBlank { null }
                            )
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = CarvoNavyPrimary)
            ) {
                Text("Kaydet", color = CarvoCardSurface)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("İptal", color = CarvoTextSecondary)
            }
        }
    )
}
