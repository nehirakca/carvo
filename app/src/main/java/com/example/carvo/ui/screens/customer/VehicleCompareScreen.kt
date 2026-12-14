package com.example.carvo.ui.screens.customer

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.carvo.data.api.NetworkConfig
import com.example.carvo.data.model.Vehicle
import com.example.carvo.ui.theme.*
import com.example.carvo.ui.viewmodel.CustomerViewModel
import java.text.NumberFormat
import java.util.Locale

/**
 * Müşteri Yan Yana Araç Karşılaştırma Ekranı
 * En fazla 3 vitrin aracını fiyat, yıl, km, yakıt, vites, motor gücü, tramer ve ekspertiz bazında yan yana kıyaslar.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VehicleCompareScreen(
    customerViewModel: CustomerViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToVehicleDetail: (String) -> Unit,
    onNavigateToAppointment: (String) -> Unit
) {
    val context = LocalContext.current
    val compareVehicles by customerViewModel.compareVehicles.collectAsState()
    val showroomVehicles by customerViewModel.showroomVehicles.collectAsState()
    var showVehiclePicker by remember { mutableStateOf(false) }

    val nf = remember { NumberFormat.getNumberInstance(Locale.forLanguageTag("tr-TR")) }

    LaunchedEffect(Unit) {
        if (showroomVehicles.isEmpty()) {
            customerViewModel.fetchShowroomWithFilter(customerViewModel.showroomFilter.value)
        }
    }

    if (showVehiclePicker) {
        ModalBottomSheet(
            onDismissRequest = { showVehiclePicker = false },
            containerColor = CarvoCardSurface,
            shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 18.dp)
            ) {
                Text(
                    text = "Karşılaştırmaya Araç Ekle (${compareVehicles.size}/3)",
                    color = CarvoNavyPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.5.sp
                )
                Spacer(modifier = Modifier.height(10.dp))
                val selectable = showroomVehicles.filter { v -> compareVehicles.none { it.id == v.id } }
                if (selectable.isEmpty()) {
                    Text(
                        text = "Eklenecek başka aktif vitrin aracı bulunamadı.",
                        color = CarvoTextSecondary,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(vertical = 20.dp)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.heightIn(max = 380.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(selectable, key = { it.id }) { vehicle ->
                            Card(
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(containerColor = CarvoBackground),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        val msg = customerViewModel.toggleCompareVehicle(vehicle)
                                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                        showVehiclePicker = false
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val img = NetworkConfig.resolveMediaUrl(vehicle.coverImageUrl)
                                    if (!img.isNullOrBlank()) {
                                        AsyncImage(
                                            model = img,
                                            contentDescription = null,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(60.dp, 46.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .size(60.dp, 46.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(CarvoNavyPrimary),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Default.DirectionsCar, contentDescription = null, tint = CarvoGoldAccent)
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${vehicle.year} ${vehicle.brand} ${vehicle.seriesModel}",
                                            color = CarvoNavyPrimary,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.5.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${nf.format(vehicle.km)} km • ${vehicle.fuelType} • ${vehicle.transmission}",
                                            color = CarvoTextSecondary,
                                            fontSize = 11.sp
                                        )
                                    }
                                    Text(
                                        text = formatCustomerPrice(vehicle.price),
                                        color = CarvoGoldAccent,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 12.5.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    Scaffold(
        containerColor = CarvoBackground,
        topBar = {
            CustomerCurvedHeader(
                title = "Araç Karşılaştırma",
                onNavigateBack = onNavigateBack,
                trailingContent = {
                    if (compareVehicles.isNotEmpty()) {
                        IconButton(onClick = { customerViewModel.clearCompareVehicles() }) {
                            Icon(Icons.Default.DeleteSweep, contentDescription = "Temizle", tint = CarvoGoldAccent)
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(CarvoBackground)
                .verticalScroll(rememberScrollState())
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. ÜST ARAÇ SLOTLARI (En fazla 3 araç yan yana)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                compareVehicles.forEach { vehicle ->
                    CompareVehicleHeaderCard(
                        vehicle = vehicle,
                        modifier = Modifier.weight(1f),
                        onRemove = { customerViewModel.removeCompareVehicle(vehicle.id) },
                        onClick = { onNavigateToVehicleDetail(vehicle.id) }
                    )
                }
                if (compareVehicles.size < 3) {
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = CarvoCardSurface),
                        border = BorderStroke(1.2.dp, CarvoGoldAccent.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .weight(1f)
                            .height(172.dp)
                            .clickable { showVehiclePicker = true }
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(CarvoNavyPrimary),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, tint = CarvoGoldAccent, modifier = Modifier.size(22.dp))
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Araç Ekle",
                                color = CarvoNavyPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.5.sp,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "Vitrinden seç",
                                color = CarvoTextSecondary,
                                fontSize = 10.5.sp,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }

            if (compareVehicles.size < 2) {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = CarvoCardSurface),
                    border = BorderStroke(1.dp, CarvoBorder)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.CompareArrows,
                            contentDescription = null,
                            tint = CarvoGoldAccent,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = if (compareVehicles.isEmpty()) "Karşılaştırmak için en az 2 araç seçin" else "1 araç daha ekleyerek yan yana kıyaslayın",
                            color = CarvoNavyPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Fiyat, kilometre, model yılı, tramer, yakıt, vites ve ekspertiz bilgilerini tek tabloda karşılaştırabilirsiniz.",
                            color = CarvoTextSecondary,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Button(
                            onClick = { showVehiclePicker = true },
                            colors = ButtonDefaults.buttonColors(containerColor = CarvoNavyPrimary),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.AddCircleOutline, contentDescription = null, tint = CarvoGoldAccent, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Vitrinden Araç Seç", color = CarvoGoldLight, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            } else {
                // 2. AVANTAJLI DEĞER HESAPLAMALARI
                val minPrice = compareVehicles.minOf { it.price }
                val maxYear = compareVehicles.maxOf { it.year }
                val minKm = compareVehicles.minOf { it.km }
                val minTramer = compareVehicles.minOf { it.tramerAmount }

                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = CarvoCardSurface),
                    border = BorderStroke(1.dp, CarvoBorder)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "Teknik & Finansal Karşılaştırma",
                            color = CarvoNavyPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.5.sp,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )

                        CompareSpecRow(
                            label = "Satış Fiyatı",
                            values = compareVehicles.map { formatCustomerPrice(it.price) },
                            bestFlags = compareVehicles.map { it.price == minPrice }
                        )
                        CompareSpecRow(
                            label = "Model Yılı",
                            values = compareVehicles.map { it.year.toString() },
                            bestFlags = compareVehicles.map { it.year == maxYear }
                        )
                        CompareSpecRow(
                            label = "Kilometre",
                            values = compareVehicles.map { "${nf.format(it.km)} km" },
                            bestFlags = compareVehicles.map { it.km == minKm }
                        )
                        CompareSpecRow(
                            label = "Yakıt Tipi",
                            values = compareVehicles.map { it.fuelType }
                        )
                        CompareSpecRow(
                            label = "Vites",
                            values = compareVehicles.map { it.transmission }
                        )
                        CompareSpecRow(
                            label = "Kasa Tipi",
                            values = compareVehicles.map { it.bodyType ?: "Standart" }
                        )
                        CompareSpecRow(
                            label = "Motor Gücü",
                            values = compareVehicles.map { it.enginePowerHp?.let { hp -> "$hp HP" } ?: "-" }
                        )
                        CompareSpecRow(
                            label = "Tramer Kaydı",
                            values = compareVehicles.map {
                                if (it.tramerAmount <= 0.0) "Tramer Yok" else "${nf.format(it.tramerAmount.toLong())} ₺"
                            },
                            bestFlags = compareVehicles.map { it.tramerAmount == minTramer }
                        )
                        CompareSpecRow(
                            label = "Hasar / Boya",
                            values = compareVehicles.map { it.damageStatus ?: "Hatasız" }
                        )
                        CompareSpecRow(
                            label = "Muayene",
                            values = compareVehicles.map { it.inspectionValidUntil ?: "-" }
                        )
                        CompareSpecRow(
                            label = "Konum",
                            values = compareVehicles.map { "${it.locationDistrict ?: "Maslak"}, ${it.locationCity ?: "İstanbul"}" },
                            showDivider = false
                        )
                    }
                }

                // 3. HIZLI AKSİYON BUTONLARI (Her araç için İncele / Randevu)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    compareVehicles.forEach { v ->
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onNavigateToVehicleDetail(v.id) },
                                border = BorderStroke(1.dp, CarvoNavyPrimary),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("İncele", color = CarvoNavyPrimary, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                            Button(
                                onClick = { onNavigateToAppointment(v.id) },
                                colors = ButtonDefaults.buttonColors(containerColor = CarvoNavyPrimary),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Randevu", color = CarvoGoldLight, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CompareVehicleHeaderCard(
    vehicle: Vehicle,
    modifier: Modifier = Modifier,
    onRemove: () -> Unit,
    onClick: () -> Unit
) {
    val img = NetworkConfig.resolveMediaUrl(vehicle.coverImageUrl)
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = CarvoCardSurface),
        border = BorderStroke(1.dp, CarvoBorder),
        modifier = modifier
            .height(172.dp)
            .clickable { onClick() }
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(86.dp)
                    .background(CarvoNavyDark)
            ) {
                if (!img.isNullOrBlank()) {
                    AsyncImage(
                        model = img,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        Icons.Default.DirectionsCar,
                        contentDescription = null,
                        tint = CarvoGoldAccent,
                        modifier = Modifier.align(Alignment.Center).size(30.dp)
                    )
                }
                IconButton(
                    onClick = onRemove,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                        .size(24.dp)
                        .background(CarvoNavyDark.copy(alpha = 0.78f), CircleShape)
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Çıkar", tint = Color.White, modifier = Modifier.size(14.dp))
                }
            }
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(8.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${vehicle.year} ${vehicle.brand} ${vehicle.seriesModel}",
                    color = CarvoNavyPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.5.sp,
                    maxLines = 2,
                    lineHeight = 14.sp,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = formatCustomerPrice(vehicle.price),
                    color = CarvoGoldAccent,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 12.sp,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun CompareSpecRow(
    label: String,
    values: List<String>,
    bestFlags: List<Boolean> = List(values.size) { false },
    showDivider: Boolean = true
) {
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 7.dp)) {
        Text(
            text = label,
            color = CarvoTextSecondary,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(modifier = Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            values.forEachIndexed { idx, value ->
                val isBest = bestFlags.getOrNull(idx) == true
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (isBest) Color(0xFFE8F5E9) else CarvoBackground,
                    border = if (isBest) BorderStroke(1.dp, Color(0xFF4CAF50)) else null,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = value,
                        color = if (isBest) Color(0xFF1B5E20) else CarvoNavyPrimary,
                        fontWeight = if (isBest) FontWeight.Bold else FontWeight.Medium,
                        fontSize = 11.5.sp,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
    if (showDivider) {
        HorizontalDivider(color = CarvoDivider.copy(alpha = 0.6f))
    }
}
