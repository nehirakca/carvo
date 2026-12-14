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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.carvo.ui.components.PlatePhotoScannerSection
import com.example.carvo.ui.navigation.Screen
import com.example.carvo.ui.theme.*
import com.example.carvo.ui.viewmodel.CarvoViewModel
import com.example.carvo.ui.viewmodel.CustomerViewModel

/**
 * Müşteri (CUSTOMER) Araç Sorgulama Ekranı — Yalnızca Plaka ile Sorgulama (Şasi No Yok)
 * GET /api/vehicles/lookup?plate=...
 * Dosya Sahibi: Nehir Akca (feat/customer-panel)
 */
@Composable
fun CustomerVehicleLookupScreen(
    viewModel: CarvoViewModel,
    customerViewModel: CustomerViewModel,
    onNavigateBack: () -> Unit,
    onNavigateTab: (String) -> Unit
) {
    val context = LocalContext.current
    val lookupResult by viewModel.lookupResult.collectAsState()
    val isLoading by viewModel.isLookupLoading.collectAsState()
    val lookupError by viewModel.lookupError.collectAsState()
    val showroomVehicles by customerViewModel.showroomVehicles.collectAsState()
    val notifications by customerViewModel.notifications.collectAsState()
    val unreadMessages by customerViewModel.totalUnreadMessages.collectAsState()

    val unreadCount = notifications.count { !it.isRead }
    var plateInput by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        customerViewModel.fetchMessageThreads()
    }

    DisposableEffect(Unit) {
        onDispose { viewModel.clearLookup() }
    }

    val samplePlates = remember(showroomVehicles) {
        val fromShowroom = showroomVehicles.take(3).map { it.plate }
        if (fromShowroom.isNotEmpty()) fromShowroom else listOf("34 CRV 101", "34 CRV 102", "06 CRV 103")
    }

    fun executePlateLookup(rawPlate: String) {
        val cleaned = rawPlate.trim().uppercase()
        if (cleaned.length < 5) {
            Toast.makeText(context, "Lütfen geçerli bir plaka giriniz (örn: 34 ABC 123)", Toast.LENGTH_SHORT).show()
            return
        }
        viewModel.lookupVehicle(plate = cleaned, vin = null)
    }

    Scaffold(
        containerColor = CarvoBackground,
        topBar = {
            CustomerCurvedHeader(
                title = "Araç Sorgulama",
                subtitle = "Plaka ile Hasar & Tramer Sorgu",
                titleColor = CarvoGoldAccent,
                onNavigateBack = onNavigateBack
            )
        },
        bottomBar = {
            CustomerBottomBar(
                currentRoute = Screen.Home.route,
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
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. PLAKA SORGULAMA KARTI (YALNIZCA PLAKA — ŞASİ NO YOK)
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = CarvoCardSurface),
                border = BorderStroke(1.dp, CarvoBorder),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Plaka Numarası ile Sorgula",
                        color = CarvoNavyPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                    Text(
                        text = "İlgilendiğiniz aracın plakasını girerek Tramer, ekspertiz, muayene ve sigorta özetini anında görüntüleyin.",
                        color = CarvoTextSecondary,
                        fontSize = 12.sp
                    )

                    // TR Mavi Şeritli Plaka Giriş Kutusu
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(CarvoBackground),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .width(42.dp)
                                .fillMaxHeight()
                                .background(CarvoPlateBlue),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "TR",
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 14.sp
                            )
                        }

                        OutlinedTextField(
                            value = plateInput,
                            onValueChange = { plateInput = it.uppercase().take(12) },
                            placeholder = { Text("34 ABC 123", color = CarvoTextSecondary, fontWeight = FontWeight.Medium) },
                            singleLine = true,
                            trailingIcon = {
                                if (plateInput.isNotEmpty()) {
                                    IconButton(onClick = { plateInput = "" }) {
                                        Icon(Icons.Default.Clear, contentDescription = "Temizle")
                                    }
                                }
                            },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = CarvoNavyDark,
                                unfocusedTextColor = CarvoNavyDark,
                                focusedContainerColor = Color.Transparent,
                                unfocusedContainerColor = Color.Transparent,
                                focusedBorderColor = CarvoGoldAccent,
                                unfocusedBorderColor = CarvoBorder
                            ),
                            textStyle = androidx.compose.ui.text.TextStyle(
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 17.sp,
                                letterSpacing = 1.5.sp,
                                color = CarvoNavyDark
                            ),
                            shape = RoundedCornerShape(topEnd = 12.dp, bottomEnd = 12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                    }

                    // Plaka Fotoğrafından Otomatik Tanıma (Kamera / Galeri)
                    PlatePhotoScannerSection(
                        onPlateDetected = { detected ->
                            plateInput = detected
                        }
                    )

                    // Hızlı Örnek Plakalar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Örnek:", color = CarvoTextSecondary, fontSize = 11.5.sp)
                        samplePlates.forEach { sample ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = CarvoGoldLight.copy(alpha = 0.55f),
                                border = BorderStroke(1.dp, CarvoGoldAccent.copy(alpha = 0.5f)),
                                modifier = Modifier.clickable {
                                    plateInput = sample
                                    executePlateLookup(sample)
                                }
                            ) {
                                Text(
                                    text = sample,
                                    color = CarvoNavyDark,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    Button(
                        onClick = { executePlateLookup(plateInput) },
                        enabled = !isLoading && plateInput.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = CarvoNavyPrimary),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = CarvoGoldAccent
                            )
                        } else {
                            Icon(Icons.Default.Search, contentDescription = null, tint = CarvoGoldAccent, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Sorgula", color = CarvoGoldLight, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        }
                    }
                }
            }

            // Hata Mesajı
            if (!lookupError.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFFFFEBEE),
                    border = BorderStroke(1.dp, Color(0xFFEF9A9A)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = lookupError ?: "",
                        color = Color(0xFFC62828),
                        fontSize = 12.5.sp,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            // 2. SORGULAMA RAPOR SONUCU (ŞASİ NO GÖSTERİLMEZ — SADECE PLAKA & ARAÇ ÖZETİ)
            lookupResult?.let { r ->
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = CarvoNavyPrimary),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(shape = RoundedCornerShape(6.dp), color = CarvoGoldAccent) {
                                Text(
                                    text = r.plate,
                                    color = CarvoNavyDark,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 12.sp,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                            Text(
                                text = "Rapor: ${r.reportNo}",
                                color = CarvoGoldLight,
                                fontSize = 11.sp
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "${r.year} ${r.brand} ${r.seriesModel}",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${r.fuelType ?: "-"} • ${r.transmission ?: "-"} • ${r.color ?: "-"}",
                            color = Color.White.copy(alpha = 0.78f),
                            fontSize = 12.sp
                        )
                    }
                }

                // Tramer & Hasar Özeti
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = CarvoCardSurface),
                    border = BorderStroke(1.dp, CarvoBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = CarvoGoldAccent, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Hasar & Tramer Özeti", color = CarvoNavyPrimary, fontWeight = FontWeight.Bold, fontSize = 14.5.sp)
                        }
                        HorizontalDivider(color = CarvoDivider)
                        LookupLine("Hasar Durumu", r.damageStatus ?: "Hatasız / Boyasız")
                        LookupLine("Tramer Kayıt Sayısı", "${r.tramerCount} Adet")
                        LookupLine(
                            "Toplam Tramer Tutarı",
                            formatCustomerPrice(r.tramerTotalAmount),
                            valueColor = if (r.tramerTotalAmount > 0) CarvoWarningOrange else CarvoSuccessGreen
                        )
                        r.degisenParcalar?.firstOrNull()?.let { LookupLine("Değişen Parça", it) }
                        r.boyaliParcalar?.firstOrNull()?.let { LookupLine("Boyalı Parça", it) }
                    }
                }

                // Muayene, Sigorta & Hukuki Durum
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = CarvoCardSurface),
                    border = BorderStroke(1.dp, CarvoBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.AssignmentTurnedIn, contentDescription = null, tint = CarvoSuccessGreen, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Muayene & Sigorta Durumu", color = CarvoNavyPrimary, fontWeight = FontWeight.Bold, fontSize = 14.5.sp)
                        }
                        HorizontalDivider(color = CarvoDivider)
                        LookupLine("Muayene Geçerlilik", r.inspectionValidUntil ?: "-")
                        LookupLine("Son Muayene KM", r.lastInspectionKm ?: "-")
                        LookupLine("Trafik Sigortası", r.sigortaDurumu ?: "Aktif")
                        LookupLine("Kasko Durumu", r.kaskoDurumu ?: "Aktif")
                        LookupLine("Rehin / Haciz", r.calintiHacizDurumu ?: "Temiz", valueColor = CarvoSuccessGreen)
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@Composable
private fun LookupLine(
    label: String,
    value: String,
    valueColor: Color = CarvoNavyPrimary
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            color = CarvoTextSecondary,
            fontSize = 12.5.sp,
            modifier = Modifier.weight(0.45f)
        )
        Text(
            text = value,
            color = valueColor,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(0.55f)
        )
    }
}
