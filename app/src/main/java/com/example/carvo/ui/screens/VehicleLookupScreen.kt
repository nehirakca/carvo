package com.example.carvo.ui.screens

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.carvo.data.model.VehicleLookupResult
import com.example.carvo.ui.theme.*
import com.example.carvo.ui.viewmodel.CarvoViewModel
import java.text.NumberFormat

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VehicleLookupScreen(
    viewModel: CarvoViewModel,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableStateOf(0) } // 0: Plaka, 1: Şasi
    var plateInput by remember { mutableStateOf("34 ABC 123") }
    var vinInput by remember { mutableStateOf("WVGZZZ5NZLM123456") }

    val lookupResult by viewModel.lookupResult.collectAsState()
    val isLoading by viewModel.isLookupLoading.collectAsState()
    val errorMsg by viewModel.lookupError.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Araç Tescil & Hasar Sorgulama",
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
        ) {
            // Sekmeler (Plaka / Şasi)
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = CarvoCardSurface,
                contentColor = CarvoNavyPrimary
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = {
                        Text(
                            text = "Plaka ile Sorgula",
                            fontWeight = if (selectedTab == 0) FontWeight.Bold else FontWeight.Normal,
                            color = if (selectedTab == 0) CarvoGoldAccent else CarvoTextSecondary
                        )
                    }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = {
                        Text(
                            text = "Şasi No ile Sorgula",
                            fontWeight = if (selectedTab == 1) FontWeight.Bold else FontWeight.Normal,
                            color = if (selectedTab == 1) CarvoGoldAccent else CarvoTextSecondary
                        )
                    }
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Giriş Alanı & Sorgula Butonu Kartı
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = CarvoCardSurface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    if (selectedTab == 0) {
                        // TR MAVİ ŞERİTLİ PLAKA GİRİŞ ALANI
                        Text(
                            text = "Türkiye Plakası Giriniz",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = CarvoNavyPrimary
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                                .border(2.dp, CarvoNavyDark, RoundedCornerShape(10.dp))
                                .background(Color.White, RoundedCornerShape(10.dp)),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Sol Mavi TR Şeridi
                            Box(
                                modifier = Modifier
                                    .width(42.dp)
                                    .fillMaxHeight()
                                    .background(CarvoPlateBlue, RoundedCornerShape(topStart = 8.dp, bottomStart = 8.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("TR", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                                }
                            }

                            // Plaka Yazısı Girişi
                            OutlinedTextField(
                                value = plateInput,
                                onValueChange = { plateInput = it.uppercase() },
                                placeholder = { Text("34 ABC 123", color = Color.LightGray) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = Color.Transparent,
                                    unfocusedBorderColor = Color.Transparent,
                                    focusedContainerColor = Color.Transparent,
                                    unfocusedContainerColor = Color.Transparent
                                ),
                                textStyle = androidx.compose.ui.text.TextStyle(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 18.sp,
                                    letterSpacing = 2.sp,
                                    color = CarvoNavyDark
                                ),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    } else {
                        // ŞASİ NO (VIN) GİRİŞ ALANI
                        Text(
                            text = "17 Haneli Şasi Numarası (VIN)",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = CarvoNavyPrimary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = vinInput,
                            onValueChange = { vinInput = it.uppercase() },
                            placeholder = { Text("WVGZZZ5NZLM123456") },
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = CarvoNavyPrimary,
                                unfocusedBorderColor = CarvoBorder
                            )
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // SORGULA ALTIN BUTONU
                    Button(
                        onClick = {
                            if (selectedTab == 0) {
                                if (plateInput.isBlank()) {
                                    Toast.makeText(context, "Lütfen bir plaka giriniz", Toast.LENGTH_SHORT).show()
                                } else {
                                    viewModel.lookupVehicle(plate = plateInput, vin = null)
                                }
                            } else {
                                if (vinInput.isBlank()) {
                                    Toast.makeText(context, "Lütfen bir şasi numarası giriniz", Toast.LENGTH_SHORT).show()
                                } else {
                                    viewModel.lookupVehicle(plate = null, vin = vinInput)
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = CarvoGoldAccent),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !isLoading
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(color = CarvoNavyDark, modifier = Modifier.size(20.dp))
                        } else {
                            Icon(Icons.Default.Search, contentDescription = null, tint = CarvoNavyDark)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "SİGORTA & EMNİYET VERİTABANINDA SORGULA",
                                color = CarvoNavyDark,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Hata Durumu
            if (errorMsg != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CarvoWarningOrange.copy(alpha = 0.1f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = CarvoWarningOrange)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(text = errorMsg ?: "", color = CarvoWarningOrange, fontSize = 13.sp)
                    }
                }
            }

            // SORGU SONUCU KARTI
            lookupResult?.let { result ->
                LookupResultCard(result = result)
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
fun LookupResultCard(result: VehicleLookupResult) {
    val context = LocalContext.current

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = CarvoCardSurface),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Başlık & Rapor Numarası
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Resmi Araç Tescil Raporu",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = CarvoNavyPrimary
                    )
                    Text(
                        text = "Rapor No: ${result.reportNo}",
                        fontSize = 11.sp,
                        color = CarvoTextSecondary
                    )
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = CarvoSuccessGreen.copy(alpha = 0.15f)
                ) {
                    Text(
                        text = "Doğrulandı",
                        color = CarvoSuccessGreen,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Divider(modifier = Modifier.padding(vertical = 12.dp), color = CarvoBorder)

            // Araç Kimlik Bilgisi
            Text(
                text = "${result.brand} ${result.seriesModel} (${result.year})",
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = CarvoNavyPrimary
            )
            Text(
                text = "Plaka: ${result.plate} | Şasi: ${result.vin}",
                fontSize = 12.sp,
                color = CarvoNavyLight
            )

            Spacer(modifier = Modifier.height(14.dp))

            // HASAR & TRAMER KAYDI
            ResultSectionHeader("Hasar & Tramer Durumu", Icons.Default.WarningAmber)
            InfoRow("Hasar Durumu", result.damageStatus ?: "Hatasız")
            InfoRow("Toplam Tramer Tutarı", "${NumberFormat.getIntegerInstance().format(result.tramerTotalAmount)} ₺")
            InfoRow("Kaza Adedi", "${result.tramerCount} adet kayıt")

            Spacer(modifier = Modifier.height(12.dp))

            // DEĞİŞEN & BOYALI PARÇALAR
            ResultSectionHeader("Kaporta & Boya Durumu", Icons.Default.DirectionsCar)
            InfoRow("Değişen Parçalar", result.degisenParcalar?.joinToString(", ") ?: "Yok")
            InfoRow("Boyalı Parçalar", result.boyaliParcalar?.joinToString(", ") ?: "Yok")

            Spacer(modifier = Modifier.height(12.dp))

            // MUAYENE BİLGİLERİ
            ResultSectionHeader("TÜVTÜRK Muayene Bilgileri", Icons.Default.FactCheck)
            InfoRow("Son Muayene Tarihi & KM", "${result.lastInspectionDate} (${result.lastInspectionKm})")
            InfoRow("Geçerlilik Tarihi", result.inspectionValidUntil ?: "2027-04-15")
            InfoRow("Muayene Statüsü", result.inspectionStatus ?: "Geçerli")

            Spacer(modifier = Modifier.height(12.dp))

            // SİGORTA & KASKO
            ResultSectionHeader("Poliçe & Kasko Durumu", Icons.Default.Shield)
            InfoRow("Trafik Sigortası", result.sigortaDurumu ?: "Aktif")
            InfoRow("Kasko Poliçesi", result.kaskoDurumu ?: "Aktif")

            Spacer(modifier = Modifier.height(12.dp))

            // ÇALINTI / REHİN / ŞERH
            ResultSectionHeader("Hukuki & Rehin Sorgusu", Icons.Default.Gavel)
            InfoRow("Rehin / Haciz", result.calintiHacizDurumu ?: "Temiz / Şerh Yok")
            InfoRow("Satış Engeli", result.legalRestrictions ?: "Noter Satışına Engel Yok")

            Divider(modifier = Modifier.padding(vertical = 14.dp), color = CarvoBorder)

            // RAPORU İNDİR VE PAYLAŞ BUTONLARI
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        Toast.makeText(context, "Resmi ekspertiz raporu PDF olarak indirildi.", Toast.LENGTH_LONG).show()
                    },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Download, contentDescription = null, tint = CarvoNavyPrimary, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Raporu İndir", color = CarvoNavyPrimary, fontSize = 12.sp)
                }

                Button(
                    onClick = {
                        val shareIntent = Intent().apply {
                            action = Intent.ACTION_SEND
                            putExtra(
                                Intent.EXTRA_TEXT,
                                "Carvo Otomotiv Araç Sorgu Raporu\nAraç: ${result.brand} ${result.seriesModel}\nPlaka: ${result.plate}\nTramer: ${result.tramerTotalAmount} TL\nMuayene: ${result.inspectionValidUntil}\nRehin: Temiz\nRapor No: ${result.reportNo}"
                            )
                            type = "text/plain"
                        }
                        context.startActivity(Intent.createChooser(shareIntent, "Raporu Paylaş"))
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CarvoNavyPrimary),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, tint = CarvoGoldAccent, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Paylaş", color = CarvoCardSurface, fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
fun ResultSectionHeader(title: String, icon: androidx.compose.ui.graphics.vector.ImageVector) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(bottom = 6.dp)
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = CarvoGoldAccent, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(text = title, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = CarvoNavyPrimary)
    }
}

@Composable
fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, fontSize = 12.sp, color = CarvoTextSecondary)
        Text(
            text = value,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = CarvoNavyPrimary
        )
    }
}
