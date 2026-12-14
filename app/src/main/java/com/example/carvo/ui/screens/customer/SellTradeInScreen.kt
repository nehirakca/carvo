package com.example.carvo.ui.screens.customer

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.carvo.data.api.RetrofitClient
import com.example.carvo.data.model.TradeInOfferRequest
import com.example.carvo.ui.theme.*
import com.example.carvo.ui.viewmodel.CarvoViewModel
import com.example.carvo.ui.viewmodel.CustomerViewModel
import kotlinx.coroutines.launch

/**
 * Müşteri "Aracımı Sat / Takas Teklifi Ver" Başvuru Ekranı
 * POST /api/customer/trade-in-offer
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SellTradeInScreen(
    viewModel: CarvoViewModel,
    customerViewModel: CustomerViewModel,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val currentUser by viewModel.currentUser.collectAsState()
    val showroomVehicles by customerViewModel.showroomVehicles.collectAsState()

    var offerType by remember { mutableStateOf("SELL") } // "SELL" | "TRADE_IN"
    var brand by remember { mutableStateOf("") }
    var seriesModel by remember { mutableStateOf("") }
    var year by remember { mutableStateOf("2022") }
    var km by remember { mutableStateOf("") }
    var fuelType by remember { mutableStateOf("Benzin") }
    var transmission by remember { mutableStateOf("Otomatik") }
    var plate by remember { mutableStateOf("") }
    var expectedPrice by remember { mutableStateOf("") }
    var damageNotes by remember { mutableStateOf("") }
    var contactPhone by remember(currentUser) { mutableStateOf(currentUser?.phone ?: "") }
    var selectedTargetVehicleLabel by remember { mutableStateOf("") }
    var showTargetDropdown by remember { mutableStateOf(false) }

    var isSubmitting by remember { mutableStateOf(false) }
    var successMessage by remember { mutableStateOf<String?>(null) }

    if (successMessage != null) {
        AlertDialog(
            onDismissRequest = {
                successMessage = null
                onNavigateBack()
            },
            containerColor = CarvoCardSurface,
            icon = {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = CarvoSuccessGreen,
                    modifier = Modifier.size(44.dp)
                )
            },
            title = {
                Text(
                    text = if (offerType == "TRADE_IN") "Takas Teklifiniz Alındı" else "Satış Teklifiniz Alındı",
                    color = CarvoNavyPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp
                )
            },
            text = {
                Text(
                    text = successMessage ?: "",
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
            TopAppBar(
                title = {
                    Text(
                        text = "Aracımı Sat / Takas Teklifi",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri", tint = Color.White)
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
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Teklif Tipi Seçimi
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                listOf(
                    "SELL" to ("Aracımı Sat" to Icons.Default.DirectionsCar),
                    "TRADE_IN" to ("Takas Teklifi" to Icons.Default.SwapHoriz)
                ).forEach { (key, meta) ->
                    val selected = offerType == key
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) CarvoNavyPrimary else Color.White,
                        border = BorderStroke(1.5.dp, if (selected) CarvoGoldAccent else CarvoBorder),
                        modifier = Modifier
                            .weight(1f)
                            .clickable { offerType = key }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = meta.second,
                                contentDescription = null,
                                tint = if (selected) CarvoGoldAccent else CarvoNavyPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = meta.first,
                                color = if (selected) Color.White else CarvoNavyDark,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            }

            // Form Kartı
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, CarvoBorder)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Aracınızın Bilgileri",
                        color = CarvoNavyPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = brand,
                            onValueChange = { brand = it },
                            label = { Text("Marka *") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = seriesModel,
                            onValueChange = { seriesModel = it },
                            label = { Text("Model *") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = year,
                            onValueChange = { year = it.filter { ch -> ch.isDigit() }.take(4) },
                            label = { Text("Yıl *") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = km,
                            onValueChange = { km = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Kilometre") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = fuelType,
                            onValueChange = { fuelType = it },
                            label = { Text("Yakıt") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = transmission,
                            onValueChange = { transmission = it },
                            label = { Text("Vites") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = plate,
                            onValueChange = { plate = it.uppercase() },
                            label = { Text("Plaka") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = expectedPrice,
                            onValueChange = { expectedPrice = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Beklenen Fiyat (₺)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (offerType == "TRADE_IN" && showroomVehicles.isNotEmpty()) {
                        Box(modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(
                                value = selectedTargetVehicleLabel,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Takas Etmek İstediğiniz Carvo Aracı") },
                                placeholder = { Text("Showroom aracını seçin") },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { showTargetDropdown = true }
                            )
                            DropdownMenu(
                                expanded = showTargetDropdown,
                                onDismissRequest = { showTargetDropdown = false }
                            ) {
                                showroomVehicles.take(15).forEach { v ->
                                    val label = "${v.year} ${v.brand} ${v.seriesModel} (${v.plate})"
                                    DropdownMenuItem(
                                        text = { Text(label, fontSize = 13.sp) },
                                        onClick = {
                                            selectedTargetVehicleLabel = label
                                            showTargetDropdown = false
                                        }
                                    )
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = contactPhone,
                        onValueChange = { contactPhone = it },
                        label = { Text("İletişim Telefonu") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = damageNotes,
                        onValueChange = { damageNotes = it },
                        label = { Text("Hasar / Tramer / Ekspertiz Notu") },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Button(
                onClick = {
                    val y = year.toIntOrNull()
                    if (brand.isBlank() || seriesModel.isBlank() || y == null) {
                        Toast.makeText(context, "Marka, model ve yıl alanları zorunludur.", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    isSubmitting = true
                    scope.launch {
                        try {
                            val res = RetrofitClient.customerApi.submitTradeInOffer(
                                TradeInOfferRequest(
                                    offerType = offerType,
                                    brand = brand.trim(),
                                    seriesModel = seriesModel.trim(),
                                    year = y,
                                    km = km.toIntOrNull(),
                                    fuelType = fuelType.trim().ifBlank { "Benzin" },
                                    transmission = transmission.trim().ifBlank { "Otomatik" },
                                    plate = plate.trim().ifBlank { null },
                                    expectedPrice = expectedPrice.toDoubleOrNull(),
                                    damageNotes = damageNotes.trim().ifBlank { null },
                                    contactPhone = contactPhone.trim().ifBlank { null },
                                    targetVehicleLabel = selectedTargetVehicleLabel.ifBlank { null }
                                )
                            )
                            isSubmitting = false
                            if (res.success) {
                                successMessage = res.message ?: "Teklifiniz başarıyla iletildi."
                            } else {
                                Toast.makeText(context, res.message ?: "Teklif gönderilemedi.", Toast.LENGTH_LONG).show()
                            }
                        } catch (e: Exception) {
                            isSubmitting = false
                            Toast.makeText(context, e.localizedMessage ?: "Bağlantı hatası", Toast.LENGTH_LONG).show()
                        }
                    }
                },
                enabled = !isSubmitting,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = CarvoNavyPrimary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(color = CarvoGoldAccent, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                } else {
                    Text(
                        text = if (offerType == "TRADE_IN") "Takas Teklifini Gönder" else "Satış Teklifini Gönder",
                        color = CarvoGoldLight,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
