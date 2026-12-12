package com.example.carvo.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.carvo.data.api.NetworkConfig
import com.example.carvo.ui.theme.*
import com.example.carvo.ui.viewmodel.CarvoViewModel
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.text.NumberFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VehicleDetailScreen(
    vehicleId: String,
    viewModel: CarvoViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToAppointment: (String) -> Unit,
    onNavigateToContract: () -> Unit,
    onNavigateToPortfolio: () -> Unit = {}
) {
    val context = LocalContext.current
    val vehicles by viewModel.vehicles.collectAsState()
    val currentUser by viewModel.currentUser.collectAsState()
    val consultants by viewModel.consultants.collectAsState()
    val favoriteIds by viewModel.favoriteIds.collectAsState()

    val role = currentUser?.role ?: "CUSTOMER"
    val isAdmin = role == "ADMIN"
    val isCustomer = role == "CUSTOMER"
    val isFavorite = favoriteIds.contains(vehicleId)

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
            Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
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
    val assignedConsultant = vehicle.consultant ?: consultants.firstOrNull()?.let {
        com.example.carvo.data.model.UserSummary(it.id, it.fullName, it.phone)
    }

    val expertiseMap: Map<String, String> = remember(vehicle.expertiseJson) {
        if (vehicle.expertiseJson.isNullOrBlank()) emptyMap()
        else try {
            val type = object : TypeToken<Map<String, String>>() {}.type
            Gson().fromJson(vehicle.expertiseJson, type) ?: emptyMap()
        } catch (_: Exception) {
            emptyMap()
        }
    }

    fun openDirections() {
        val lat = vehicle.locationLat ?: 41.1082
        val lng = vehicle.locationLng ?: 29.0201
        val label = Uri.encode("${vehicle.locationDistrict ?: "Maslak"}, ${vehicle.locationCity ?: "İstanbul"}")
        val uri = Uri.parse("geo:$lat,$lng?q=$lat,$lng($label)")
        val intent = Intent(Intent.ACTION_VIEW, uri)
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
            val webUri = Uri.parse("https://www.google.com/maps/search/?api=1&query=$lat,$lng")
            context.startActivity(Intent(Intent.ACTION_VIEW, webUri))
        }
    }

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
                        viewModel.toggleFavorite(vehicle.id) { _, msg ->
                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                        }
                    }) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = "Favorile",
                            tint = if (isFavorite) Color(0xFFFF5252) else CarvoCardSurface
                        )
                    }
                    IconButton(onClick = {
                        val sendIntent = Intent().apply {
                            action = Intent.ACTION_SEND
                            putExtra(
                                Intent.EXTRA_TEXT,
                                "Carvo Otomotiv'de bu aracı inceleyin: ${vehicle.brand} ${vehicle.seriesModel} - $formattedPrice (${vehicle.locationDistrict ?: "Maslak"}, ${vehicle.locationCity ?: "İstanbul"})"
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
            Surface(color = CarvoNavyPrimary, tonalElevation = 8.dp, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isCustomer) {
                        Button(
                            onClick = { openDirections() },
                            colors = ButtonDefaults.buttonColors(containerColor = CarvoNavyLight),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Default.Directions, contentDescription = null, tint = CarvoGoldAccent, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Yol Tarifi", color = CarvoCardSurface, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }

                        Button(
                            onClick = { onNavigateToAppointment(vehicle.id) },
                            colors = ButtonDefaults.buttonColors(containerColor = CarvoGoldAccent),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1.3f).height(48.dp)
                        ) {
                            Icon(Icons.Default.EventAvailable, contentDescription = null, tint = CarvoNavyDark, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Randevu Talebi Al", color = CarvoNavyDark, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    } else if (isAdmin) {
                        Button(
                            onClick = onNavigateToPortfolio,
                            colors = ButtonDefaults.buttonColors(containerColor = CarvoNavyLight),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Default.Tune, contentDescription = null, tint = CarvoGoldAccent, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Stok Yönetimi", color = CarvoCardSurface, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }

                        Button(
                            onClick = onNavigateToContract,
                            colors = ButtonDefaults.buttonColors(containerColor = CarvoGoldAccent),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1.2f).height(48.dp)
                        ) {
                            Icon(Icons.Default.Description, contentDescription = null, tint = CarvoNavyDark, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Sözleşme Hazırla", color = CarvoNavyDark, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    } else {
                        Button(
                            onClick = { onNavigateToAppointment(vehicle.id) },
                            colors = ButtonDefaults.buttonColors(containerColor = CarvoNavyLight),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Default.Event, contentDescription = null, tint = CarvoGoldAccent, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Randevu Al", color = CarvoCardSurface, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }

                        Button(
                            onClick = onNavigateToContract,
                            colors = ButtonDefaults.buttonColors(containerColor = CarvoGoldAccent),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1.2f).height(48.dp)
                        ) {
                            Icon(Icons.Default.Description, contentDescription = null, tint = CarvoNavyDark, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Sözleşme Hazırla", color = CarvoNavyDark, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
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
            // 1. HERO FOTOĞRAF
            Box(modifier = Modifier.fillMaxWidth().height(235.dp)) {
                val heroImg = NetworkConfig.resolveMediaUrl(vehicle.coverImageUrl)
                    ?: "https://images.unsplash.com/photo-1549399542-7e3f8b79c341?auto=format&fit=crop&w=800&q=80"
                AsyncImage(
                    model = heroImg,
                    contentDescription = "${vehicle.brand} ${vehicle.seriesModel}",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )

                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = CarvoCardSurface,
                    border = BorderStroke(1.dp, CarvoNavyDark),
                    modifier = Modifier.padding(14.dp).align(Alignment.TopStart)
                ) {
                    Row(modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Surface(color = CarvoPlateBlue, shape = RoundedCornerShape(3.dp), modifier = Modifier.size(width = 16.dp, height = 20.dp)) {
                            Box(contentAlignment = Alignment.Center) { Text("TR", color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.Bold) }
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(vehicle.plate, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = CarvoNavyDark)
                    }
                }

                val (statusText, statusBg, statusColor) = when (vehicle.status) {
                    "ACTIVE" -> Triple("Satışta", CarvoSuccessGreen, Color.White)
                    "PREPARATION" -> Triple("Hazırlıkta", Color(0xFF0284C7), Color.White)
                    "RESERVED" -> Triple("Kapora Alındı", CarvoWarningOrange, Color.White)
                    "PENDING_APPROVAL" -> Triple("Onay Bekliyor", CarvoPendingYellow, CarvoNavyDark)
                    "SOLD" -> Triple("Satıldı", Color.Gray, Color.White)
                    else -> Triple(vehicle.status, CarvoNavyLight, Color.White)
                }

                Surface(shape = RoundedCornerShape(12.dp), color = statusBg, modifier = Modifier.padding(14.dp).align(Alignment.TopEnd)) {
                    Text(statusText, color = statusColor, fontWeight = FontWeight.Bold, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp))
                }
            }

            // 2. FİYAT & BAŞLIK KARTI
            Card(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = CarvoCardSurface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("${vehicle.brand} ${vehicle.seriesModel}", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = CarvoNavyPrimary)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(formattedPrice, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = CarvoGoldAccent)
                        Surface(color = CarvoGoldAccent.copy(alpha = 0.12f), shape = RoundedCornerShape(8.dp)) {
                            Text("KDV Dahil", color = CarvoNavyPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider(color = CarvoDivider)
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "İlan No: CRV-${vehicle.id.take(8).uppercase()} • ${vehicle.locationDistrict ?: "Maslak"}, ${vehicle.locationCity ?: "İstanbul"}",
                        fontSize = 11.sp,
                        color = CarvoTextSecondary
                    )
                }
            }

            // 2.1 PATRON ÖZEL FİNANSAL MALİYET & MASRAF DÖKÜMÜ
            if (isAdmin && vehicle.costPrice != null) {
                val totalExp = vehicle.totalExpenses ?: 0.0
                val totalCost = vehicle.totalCost ?: (vehicle.costPrice + totalExp)
                val netProfit = vehicle.estimatedNetProfit ?: (vehicle.price - totalCost)
                Card(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 16.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = CarvoNavyPrimary)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Patron Finansal Özeti (Gizli)", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = CarvoGoldAccent)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Alış Maliyeti", color = Color.White.copy(alpha = 0.75f), fontSize = 12.sp)
                            Text("${formatter.format(vehicle.costPrice)} ₺", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Toplam Masraflar (${vehicle.expenses?.size ?: 0} kalem)", color = Color.White.copy(alpha = 0.75f), fontSize = 12.sp)
                            Text("${formatter.format(totalExp)} ₺", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Toplam Maliyet", color = Color.White.copy(alpha = 0.75f), fontSize = 12.sp)
                            Text("${formatter.format(totalCost)} ₺", color = CarvoGoldLight, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Tahmini / Gerçekleşen Net Kâr", color = Color.White.copy(alpha = 0.75f), fontSize = 12.sp)
                            Text(
                                text = "${if (netProfit >= 0) "+" else ""}${formatter.format(netProfit)} ₺",
                                color = if (netProfit >= 0) Color(0xFF4ADE80) else Color(0xFFF87171),
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 14.sp
                            )
                        }
                    }
                }
            }

            // 2.2 KONUM VE YOL TARİFİ KARTI
            Card(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 16.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = CarvoCardSurface)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier.size(42.dp).background(CarvoGoldAccent.copy(alpha = 0.15f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.LocationOn, contentDescription = null, tint = CarvoGoldAccent)
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${vehicle.locationDistrict ?: "Maslak"}, ${vehicle.locationCity ?: "İstanbul"}", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = CarvoNavyPrimary)
                        Text(vehicle.locationAddress ?: "Carvo Showroom Güvencesiyle", fontSize = 11.sp, color = CarvoTextSecondary)
                    }
                    OutlinedButton(onClick = { openDirections() }, shape = RoundedCornerShape(10.dp)) {
                        Icon(Icons.Default.Directions, contentDescription = null, tint = CarvoNavyPrimary, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Yol Tarifi", fontSize = 11.sp, color = CarvoNavyPrimary, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // 3. TEKNİK ÖZELLİKLER TABLOSU
            Card(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = CarvoCardSurface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Temel Araç Bilgileri & Teknik Özellikler", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = CarvoNavyPrimary)
                    Spacer(modifier = Modifier.height(12.dp))
                    DetailSpecRow("Model Yılı", "${vehicle.year}", Icons.Default.CalendarToday)
                    DetailSpecRow("Kilometre", formattedKm, Icons.Default.Speed)
                    DetailSpecRow("Yakıt Tipi", vehicle.fuelType, Icons.Default.LocalGasStation)
                    DetailSpecRow("Vites Tipi", vehicle.transmission, Icons.Default.SettingsSuggest)
                    DetailSpecRow("Kasa Tipi", vehicle.bodyType ?: "SUV / Sedan", Icons.Default.DirectionsCar)
                    DetailSpecRow("Dış Renk", vehicle.color ?: "Metalik", Icons.Default.Palette)
                    DetailSpecRow("Motor Gücü", "${vehicle.enginePowerHp ?: 150} HP", Icons.Default.Bolt)
                    DetailSpecRow("Motor Hacmi", "${vehicle.engineCapacityCc ?: 1498} cc", Icons.Default.Engineering)
                    DetailSpecRow("Çekiş Sistemi", vehicle.traction ?: "Önden Çekiş", Icons.Default.Sync)
                    DetailSpecRow("Şasi No (VIN)", vehicle.vin, Icons.Default.Fingerprint, isLast = true)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 4. EKSPERTİZ, MOTOR/MEKANİK & TRAMER RAPORU (13 Parça Şeması)
            Card(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = CarvoCardSurface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("13 Parça Ekspertiz & Tramer Raporu", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = CarvoNavyPrimary)
                        Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = CarvoGoldAccent, modifier = Modifier.size(20.dp))
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (vehicle.tramerAmount > 0) Color(0xFFFFF3E0) else Color(0xFFE8F5E9),
                        border = BorderStroke(1.dp, if (vehicle.tramerAmount > 0) Color(0xFFFFB74D) else Color(0xFFA5D6A7)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier.size(40.dp).background(if (vehicle.tramerAmount > 0) CarvoWarningOrange else CarvoSuccessGreen, CircleShape),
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
                                    text = if (vehicle.tramerAmount > 0) "Toplam Tramer: ${formatter.format(vehicle.tramerAmount)} ₺" else "Tramer Hasar Kaydı Yok (0 ₺)",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = if (vehicle.tramerAmount > 0) Color(0xFFE65100) else Color(0xFF2E7D32)
                                )
                                Text("Motor / Mekanik: ${vehicle.engineMechanicStatus ?: "Kusursuz (%95+)"}", fontSize = 11.sp, color = CarvoTextSecondary)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Text("Kaporta Özeti: ${vehicle.damageStatus ?: "Hatasız / Boyasız"}", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = CarvoNavyPrimary)
                    if (!vehicle.mechanicNotes.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("Not: ${vehicle.mechanicNotes}", fontSize = 12.sp, color = CarvoTextSecondary)
                    }
                    Spacer(modifier = Modifier.height(12.dp))

                    if (expertiseMap.isNotEmpty()) {
                        expertiseMap.forEach { (partName, statusCode) ->
                            val (label, isOk) = when (statusCode) {
                                "ORIJINAL" -> "Orijinal" to true
                                "LOKAL_BOYALI" -> "Lokal Boyalı" to false
                                "BOYALI" -> "Boyalı" to false
                                "DEGISEN" -> "Değişen" to false
                                else -> statusCode to true
                            }
                            AppraisalItemRow(partName, label, isOk)
                        }
                    } else {
                        AppraisalItemRow("Şasi & Podye & Direkler", "Orijinal", isOriginal = true)
                        AppraisalItemRow("TÜVTÜRK Muayenesi", vehicle.inspectionValidUntil ?: "2027-06-15", isOriginal = true)
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 5. YETKİLİ DANIŞMAN KARTI
            if (assignedConsultant != null) {
                Card(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = CarvoCardSurface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Araçtan Sorumlu Satış Danışmanı", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = CarvoNavyPrimary)
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Box(modifier = Modifier.size(46.dp).background(CarvoNavyPrimary, CircleShape), contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.Person, contentDescription = null, tint = CarvoGoldAccent, modifier = Modifier.size(26.dp))
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(assignedConsultant.fullName, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = CarvoNavyPrimary)
                                Text("Carvo Showroom • ${assignedConsultant.phone ?: "0533 222 3344"}", fontSize = 12.sp, color = CarvoTextSecondary)
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(
                                onClick = {
                                    val phone = assignedConsultant.phone ?: "05332223344"
                                    context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone")))
                                },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.Phone, contentDescription = null, tint = CarvoNavyPrimary, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Danışmanı Ara", color = CarvoNavyPrimary, fontSize = 12.sp)
                            }
                            Button(
                                onClick = { onNavigateToAppointment(vehicle.id) },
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
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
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
            HorizontalDivider(color = CarvoDivider.copy(alpha = 0.5f), thickness = 0.8.dp)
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
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(partName, fontSize = 12.sp, color = CarvoNavyPrimary, fontWeight = FontWeight.Medium)
        Surface(
            shape = RoundedCornerShape(6.dp),
            color = if (isOriginal) Color(0xFFE8F5E9) else Color(0xFFFFF3E0),
            border = BorderStroke(0.8.dp, if (isOriginal) Color(0xFFA5D6A7) else Color(0xFFFFB74D))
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
