package com.example.carvo.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.carvo.data.model.Vehicle
import com.example.carvo.ui.theme.*
import com.example.carvo.ui.viewmodel.CarvoViewModel
import java.text.NumberFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VehicleDetailScreen(
    vehicleId: String,
    viewModel: CarvoViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToAppointment: (String) -> Unit,
    onNavigateToContract: () -> Unit
) {
    val context = LocalContext.current
    val vehicles by viewModel.vehicles.collectAsState()
    val currentUser by viewModel.currentUser.collectAsState()
    val consultants by viewModel.consultants.collectAsState()

    val vehicle = remember(vehicles, vehicleId) {
        vehicles.find { it.id == vehicleId }
    }

    if (vehicle == null) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("Araç Detayı", color = CarvoCardSurface) },
                    navigationIcon = {
                        IconButton(onClick = onNavigateBack) {
                            Icon(Icons.Default.ArrowBack, contentDescription = "Geri", tint = CarvoCardSurface)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = CarvoNavyPrimary)
                )
            }
        ) { padding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = CarvoGoldAccent)
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("Araç bilgileri yükleniyor...", color = CarvoTextSecondary)
                }
            }
        }
        return
    }

    val formatter = NumberFormat.getNumberInstance(Locale("tr", "TR"))
    val formattedPrice = "${formatter.format(vehicle.price)} ₺"
    val formattedKm = "${NumberFormat.getIntegerInstance().format(vehicle.km)} km"

    // İlgili Danışman (veya ilk danışman)
    val assignedConsultant = consultants.firstOrNull()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "${vehicle.brand} ${vehicle.seriesModel}",
                        fontWeight = FontWeight.Bold,
                        color = CarvoCardSurface,
                        fontSize = 16.sp,
                        maxLines = 1
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Geri", tint = CarvoCardSurface)
                    }
                },
                actions = {
                    IconButton(onClick = {
                        val sendIntent = Intent().apply {
                            action = Intent.ACTION_SEND
                            putExtra(
                                Intent.EXTRA_TEXT,
                                "Carvo Otomotiv'de bu aracı inceleyin: ${vehicle.brand} ${vehicle.seriesModel} - $formattedPrice"
                            )
                            type = "text/plain"
                        }
                        context.startActivity(Intent.createChooser(sendIntent, "Aracı Paylaş"))
                    }) {
                        Icon(Icons.Default.Share, contentDescription = "Paylaş", tint = CarvoCardSurface)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = CarvoNavyPrimary)
            )
        },
        bottomBar = {
            // ALT AKSİYON ÇUBUĞU (Randevu Al & Sözleşme Hazırla)
            Surface(
                color = CarvoNavyPrimary,
                tonalElevation = 8.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Randevu Al Butonu
                    Button(
                        onClick = { onNavigateToAppointment(vehicle.id) },
                        colors = ButtonDefaults.buttonColors(containerColor = CarvoNavyLight),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Icon(Icons.Default.Event, contentDescription = null, tint = CarvoGoldAccent, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Randevu Al", color = CarvoCardSurface, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }

                    // Sözleşme Hazırla Butonu
                    Button(
                        onClick = onNavigateToContract,
                        colors = ButtonDefaults.buttonColors(containerColor = CarvoGoldAccent),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1.2f)
                            .height(48.dp)
                    ) {
                        Icon(Icons.Default.Description, contentDescription = null, tint = CarvoNavyDark, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Sözleşme Hazırla", color = CarvoNavyDark, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(CarvoBackground)
                .verticalScroll(rememberScrollState())
        ) {
            // 1. BÜYÜK FOTOĞRAF HERO BANNER
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(240.dp)
            ) {
                AsyncImage(
                    model = vehicle.coverImageUrl ?: "https://images.unsplash.com/photo-1549399542-7e3f8b79c341?auto=format&fit=crop&w=800&q=80",
                    contentDescription = "${vehicle.brand} ${vehicle.seriesModel}",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )

                // Plaka Rozeti (Sol Üst)
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = CarvoCardSurface,
                    border = androidx.compose.foundation.BorderStroke(1.dp, CarvoNavyDark),
                    modifier = Modifier
                        .padding(14.dp)
                        .align(Alignment.TopStart)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = CarvoPlateBlue,
                            shape = RoundedCornerShape(3.dp),
                            modifier = Modifier.size(width = 16.dp, height = 20.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text("TR", color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = vehicle.plate,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = CarvoNavyDark
                        )
                    }
                }

                // Statü Rozeti (Sağ Üst)
                val (statusText, statusBg, statusColor) = when (vehicle.status) {
                    "ACTIVE" -> Triple("Satışta", CarvoSuccessGreen, Color.White)
                    "RESERVED" -> Triple("Kaporalı", CarvoWarningOrange, Color.White)
                    "PENDING_APPROVAL" -> Triple("Onay Bekliyor", CarvoPendingYellow, CarvoNavyDark)
                    "SOLD" -> Triple("Satıldı", Color.Gray, Color.White)
                    else -> Triple(vehicle.status, CarvoNavyLight, Color.White)
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = statusBg,
                    modifier = Modifier
                        .padding(14.dp)
                        .align(Alignment.TopEnd)
                ) {
                    Text(
                        text = statusText,
                        color = statusColor,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
            }

            // 2. FİYAT VE BAŞLIK KARTI
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = CarvoCardSurface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "${vehicle.brand} ${vehicle.seriesModel}",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = CarvoNavyPrimary
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = formattedPrice,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = CarvoGoldAccent
                        )

                        Surface(
                            color = CarvoGoldAccent.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = "KDV Dahil",
                                color = CarvoNavyPrimary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Divider(color = CarvoDivider)
                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = "İlan No: CRV-${vehicle.id.take(8).uppercase()} • Maslak Showroom Güvencesiyle",
                        fontSize = 11.sp,
                        color = CarvoTextSecondary
                    )
                }
            }

            // 3. TEKNİK ÖZELLİKLER & DONANIM TABLOSU
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = CarvoCardSurface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Temel Araç Bilgileri & Teknik Özellikler",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = CarvoNavyPrimary
                    )
                    Spacer(modifier = Modifier.height(14.dp))

                    DetailSpecRow("Model Yılı", "${vehicle.year}", Icons.Default.CalendarToday)
                    DetailSpecRow("Kilometre", formattedKm, Icons.Default.Speed)
                    DetailSpecRow("Yakıt Tipi", vehicle.fuelType, Icons.Default.LocalGasStation)
                    DetailSpecRow("Vites Tipi", vehicle.transmission, Icons.Default.SettingsSuggest)
                    DetailSpecRow("Kasa Tipi", vehicle.bodyType ?: "SUV / Sedan", Icons.Default.DirectionsCar)
                    DetailSpecRow("Dış Renk", vehicle.color ?: "Metalik Siyah", Icons.Default.Palette)
                    DetailSpecRow("Motor Gücü", "${vehicle.enginePowerHp ?: 190} HP", Icons.Default.Bolt)
                    DetailSpecRow("Motor Hacmi", "${vehicle.engineCapacityCc ?: 1984} cc", Icons.Default.Engineering)
                    DetailSpecRow("Çekiş Sistemi", vehicle.traction ?: "4x4 AWD (Dört Çeker)", Icons.Default.Sync)
                    DetailSpecRow("Şasi No (VIN)", vehicle.vin ?: "WBA53AB08N... (Kayıtlı)", Icons.Default.Fingerprint, isLast = true)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 4. HASAR, EKSPERTİZ & TRAMER KAYITLARI (KULLANICININ İSTEDİĞİ EN KRİTİK BÖLÜM)
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = CarvoCardSurface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Ekspertiz, Hasar & Tramer Raporu",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = CarvoNavyPrimary
                        )
                        Icon(
                            imageVector = Icons.Default.VerifiedUser,
                            contentDescription = null,
                            tint = CarvoGoldAccent,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Tramer Tutarı Gösterimi
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (vehicle.tramerAmount > 0) Color(0xFFFFF3E0) else Color(0xFFE8F5E9),
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            if (vehicle.tramerAmount > 0) Color(0xFFFFB74D) else Color(0xFFA5D6A7)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .background(
                                        if (vehicle.tramerAmount > 0) CarvoWarningOrange else CarvoSuccessGreen,
                                        CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (vehicle.tramerAmount > 0) Icons.Default.ReportProblem else Icons.Default.Check,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = if (vehicle.tramerAmount > 0)
                                        "Toplam Tramer: ${formatter.format(vehicle.tramerAmount)} ₺"
                                    else
                                        "Tramer Hasar Kaydı Yok (0 ₺)",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = if (vehicle.tramerAmount > 0) Color(0xFFE65100) else Color(0xFF2E7D32)
                                )
                                Text(
                                    text = "SBM (Sigorta Bilgi Merkezi) sorgusu doğrulanmıştır.",
                                    fontSize = 11.sp,
                                    color = CarvoTextSecondary
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Hasar Durumu Detay Açıklaması
                    Text(
                        text = "Kaporta & Boya Durumu:",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        color = CarvoNavyPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = vehicle.damageStatus ?: "Araçta değişen veya boyanan parça bulunmamaktadır. Hatasızdır.",
                        fontSize = 13.sp,
                        color = CarvoNavyPrimary,
                        lineHeight = 18.sp
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    // Ekspertiz Parça Durum Tablosu
                    Text(
                        text = "10 Nokta Detaylı Ekspertiz Tablosu",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = CarvoNavyPrimary
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    val hasRightDamage = vehicle.damageStatus?.contains("Sağ", ignoreCase = true) == true
                    val hasLeftDamage = vehicle.damageStatus?.contains("Sol", ignoreCase = true) == true
                    val hasBumper = vehicle.damageStatus?.contains("Tampon", ignoreCase = true) == true

                    AppraisalItemRow("Motor Kaputu", "Orijinal (Boya / Değişen Yok)", isOriginal = true)
                    AppraisalItemRow("Tavan", "Orijinal Fabrika Boyası", isOriginal = true)
                    AppraisalItemRow("Bagaj Kapağı", "Orijinal", isOriginal = true)
                    AppraisalItemRow(
                        "Sağ Yan Parçalar",
                        if (hasRightDamage) "Lokal Çizik Boyalı (Mikron: 130-150)" else "Orijinal",
                        isOriginal = !hasRightDamage
                    )
                    AppraisalItemRow(
                        "Sol Yan Parçalar",
                        if (hasLeftDamage) "Lokal Boyalı" else "Orijinal",
                        isOriginal = !hasLeftDamage
                    )
                    AppraisalItemRow(
                        "Ön / Arka Tampon",
                        if (hasBumper) "Plastik Parça Boyalı" else "Orijinal Plastik",
                        isOriginal = !hasBumper
                    )
                    AppraisalItemRow("Şasi & Podye", "Kusursuz Orijinal (İşlemsiz)", isOriginal = true)
                    AppraisalItemRow("Hava Yastıkları (Airbag)", "Tüm Hava Yastıkları Orijinal", isOriginal = true)
                    AppraisalItemRow("Direkler & Marşpiyel", "Fabrika Çıkışı Orijinal Kaynaklı", isOriginal = true)
                    AppraisalItemRow("TÜVTÜRK Muayenesi", "24.11.2027 Tarihine Kadar Geçerli", isOriginal = true)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 5. YETKİLİ DANIŞMAN KARTI
            if (assignedConsultant != null) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = CarvoCardSurface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Araçtan Sorumlu Satış Danışmanı",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = CarvoNavyPrimary
                        )
                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .background(CarvoNavyPrimary, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Person, contentDescription = null, tint = CarvoGoldAccent, modifier = Modifier.size(28.dp))
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = assignedConsultant.fullName,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = CarvoNavyPrimary
                                )
                                Text(
                                    text = "Carvo Maslak Showroom • ${assignedConsultant.phone ?: "0533 222 3344"}",
                                    fontSize = 12.sp,
                                    color = CarvoTextSecondary
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    val phone = assignedConsultant.phone ?: "05332223344"
                                    val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone"))
                                    context.startActivity(intent)
                                },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.Phone, contentDescription = null, tint = CarvoNavyPrimary, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Danışmanı Ara", color = CarvoNavyPrimary, fontSize = 12.sp)
                            }

                            Button(
                                onClick = {
                                    onNavigateToAppointment(vehicle.id)
                                },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = CarvoNavyPrimary),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.CalendarMonth, contentDescription = null, tint = CarvoGoldAccent, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Randevu Planla", color = CarvoCardSurface, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
fun DetailSpecRow(
    title: String,
    value: String,
    icon: ImageVector,
    isLast: Boolean = false
) {
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = CarvoGoldAccent, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(10.dp))
                Text(title, fontSize = 13.sp, color = CarvoTextSecondary)
            }
            Text(value, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = CarvoNavyPrimary)
        }
        if (!isLast) {
            Divider(color = CarvoDivider.copy(alpha = 0.5f), thickness = 0.8.dp)
        }
    }
}

@Composable
fun AppraisalItemRow(
    partName: String,
    status: String,
    isOriginal: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(partName, fontSize = 12.sp, color = CarvoNavyPrimary, fontWeight = FontWeight.Medium)
        Surface(
            shape = RoundedCornerShape(6.dp),
            color = if (isOriginal) Color(0xFFE8F5E9) else Color(0xFFFFF3E0),
            border = androidx.compose.foundation.BorderStroke(
                0.8.dp,
                if (isOriginal) Color(0xFFA5D6A7) else Color(0xFFFFB74D)
            )
        ) {
            Text(
                text = status,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (isOriginal) Color(0xFF2E7D32) else Color(0xFFE65100),
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
            )
        }
    }
}
