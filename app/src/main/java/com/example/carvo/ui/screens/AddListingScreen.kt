package com.example.carvo.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.carvo.data.model.CreateVehicleRequest
import com.example.carvo.ui.theme.*
import com.example.carvo.ui.viewmodel.CarvoViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddListingScreen(
    viewModel: CarvoViewModel,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    var currentStep by remember { mutableStateOf(1) } // 1..4

    // Adım 1: Araç Temel Bilgileri
    var plate by remember { mutableStateOf("") }
    var vin by remember { mutableStateOf("") }
    var brand by remember { mutableStateOf("") }
    var seriesModel by remember { mutableStateOf("") }
    var year by remember { mutableStateOf("2021") }
    var km by remember { mutableStateOf("45000") }
    var fuelType by remember { mutableStateOf("Benzin") }
    var transmission by remember { mutableStateOf("Otomatik") }
    var bodyType by remember { mutableStateOf("SUV") }
    var color by remember { mutableStateOf("Beyaz") }

    // Adım 2: Fotoğraflar
    val samplePhotos = remember {
        mutableStateListOf(
            "https://images.unsplash.com/photo-1549399542-7e3f8b79c341?auto=format&fit=crop&w=800&q=80",
            "https://images.unsplash.com/photo-1503376780353-7e6692767b70?auto=format&fit=crop&w=800&q=80",
            "https://images.unsplash.com/photo-1552519507-da3b142c6e3d?auto=format&fit=crop&w=800&q=80",
            "https://images.unsplash.com/photo-1617788138017-80ad40651399?auto=format&fit=crop&w=800&q=80",
            "https://images.unsplash.com/photo-1583121274602-3e2820c69888?auto=format&fit=crop&w=800&q=80"
        )
    }
    var selectedCoverIndex by remember { mutableStateOf(0) }

    // Adım 3: İlan Detayları
    var price by remember { mutableStateOf("1500000") }
    var costPrice by remember { mutableStateOf("1380000") }
    var acquisitionType by remember { mutableStateOf("OWN") } // OWN, CONSIGNMENT, TRADE_IN
    var damageStatus by remember { mutableStateOf("Hatasız / Boyasız") }
    var tramerAmount by remember { mutableStateOf("0") }
    var inspectionValidUntil by remember { mutableStateOf("2027-06-15") }

    var isSubmitting by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "İlan Gir (4 Adımlı)",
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
        ) {
            // STEPPER GÖSTERGESİ (1, 2, 3, 4)
            StepperHeader(currentStep = currentStep)

            // FORM İÇERİĞİ
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp)
            ) {
                when (currentStep) {
                    1 -> {
                        // ADIM 1: ARAÇ BİLGİLERİ
                        Text(
                            text = "1. Adım: Temel Araç Bilgileri",
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp,
                            color = CarvoNavyPrimary
                        )
                        Spacer(modifier = Modifier.height(14.dp))

                        FormTextField(
                            value = plate,
                            onValueChange = { plate = it.uppercase() },
                            label = "Araç Plakası (Örn: 34 ABC 123)",
                            placeholder = "34 ABC 123"
                        )
                        FormTextField(
                            value = vin,
                            onValueChange = { vin = it.uppercase() },
                            label = "Şasi Numarası (VIN - 17 Hane)",
                            placeholder = "WVGZZZ5NZLM123456"
                        )
                        FormTextField(
                            value = brand,
                            onValueChange = { brand = it },
                            label = "Marka",
                            placeholder = "Örn: Volkswagen, Peugeot, BMW"
                        )
                        FormTextField(
                            value = seriesModel,
                            onValueChange = { seriesModel = it },
                            label = "Seri / Model",
                            placeholder = "Örn: Tiguan 1.5 TSI Elegance"
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            FormTextField(
                                value = year,
                                onValueChange = { year = it },
                                label = "Model Yılı",
                                keyboardType = KeyboardType.Number,
                                modifier = Modifier.weight(1f)
                            )
                            FormTextField(
                                value = km,
                                onValueChange = { km = it },
                                label = "Kilometre",
                                keyboardType = KeyboardType.Number,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        // Yakıt ve Vites Seçici
                        FormDropdownSelector(
                            label = "Yakıt Türü",
                            options = listOf("Benzin", "Dizel", "Hibrit", "Elektrik", "LPG"),
                            selected = fuelType,
                            onSelect = { fuelType = it }
                        )
                        FormDropdownSelector(
                            label = "Vites Tipi",
                            options = listOf("Otomatik", "Manuel", "Yarı Otomatik"),
                            selected = transmission,
                            onSelect = { transmission = it }
                        )
                    }

                    2 -> {
                        // ADIM 2: FOTOĞRAFLAR (En az 5 Fotoğraf & Kapak Seçimi)
                        Text(
                            text = "2. Adım: Araç Fotoğrafları & Kapak",
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp,
                            color = CarvoNavyPrimary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "İlanın güvenilirliği için en az 5 açıdan fotoğraf ekleyiniz. Kapak fotoğrafı olarak belirlemek istediğiniz görselin üzerine tıklayınız.",
                            fontSize = 12.sp,
                            color = CarvoTextSecondary
                        )
                        Spacer(modifier = Modifier.height(14.dp))

                        // Seçilen Kapak Önizlemesi
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(200.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Box(modifier = Modifier.fillMaxSize()) {
                                AsyncImage(
                                    model = samplePhotos[selectedCoverIndex],
                                    contentDescription = "Kapak Fotoğrafı",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Surface(
                                    color = CarvoGoldAccent,
                                    shape = RoundedCornerShape(bottomStart = 8.dp),
                                    modifier = Modifier.align(Alignment.TopEnd)
                                ) {
                                    Text(
                                        text = "★ Kapak Fotoğrafı",
                                        color = CarvoNavyDark,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Fotoğraf Galerisi / Seçiciler
                        Text(
                            text = "Yüklenen Fotoğraflar (${samplePhotos.size}/5)",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp,
                            color = CarvoNavyPrimary
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            itemsIndexed(samplePhotos) { index, photoUrl ->
                                val isCover = index == selectedCoverIndex
                                Box(
                                    modifier = Modifier
                                        .size(85.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .border(
                                            width = if (isCover) 3.dp else 1.dp,
                                            color = if (isCover) CarvoGoldAccent else CarvoBorder,
                                            shape = RoundedCornerShape(10.dp)
                                        )
                                        .clickable { selectedCoverIndex = index }
                                ) {
                                    AsyncImage(
                                        model = photoUrl,
                                        contentDescription = "Foto $index",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    if (isCover) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(CarvoGoldAccent.copy(alpha = 0.25f))
                                        )
                                    }
                                }
                            }
                        }
                    }

                    3 -> {
                        // ADIM 3: İLAN DETAYLARI
                        Text(
                            text = "3. Adım: Fiyat ve Ekspertiz Detayları",
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp,
                            color = CarvoNavyPrimary
                        )
                        Spacer(modifier = Modifier.height(14.dp))

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            FormTextField(
                                value = price,
                                onValueChange = { price = it },
                                label = "Satış Fiyatı (₺)",
                                keyboardType = KeyboardType.Number,
                                modifier = Modifier.weight(1f)
                            )
                            FormTextField(
                                value = costPrice,
                                onValueChange = { costPrice = it },
                                label = "Maliyet Bedeli (₺)",
                                keyboardType = KeyboardType.Number,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        FormDropdownSelector(
                            label = "Araç Edinme Türü",
                            options = listOf("Öz Mal (OWN)", "Konsinye Satış (CONSIGNMENT)", "Müşteri Takası (TRADE_IN)"),
                            selected = when (acquisitionType) {
                                "CONSIGNMENT" -> "Konsinye Satış (CONSIGNMENT)"
                                "TRADE_IN" -> "Müşteri Takası (TRADE_IN)"
                                else -> "Öz Mal (OWN)"
                            },
                            onSelect = {
                                acquisitionType = when {
                                    it.contains("CONSIGNMENT") -> "CONSIGNMENT"
                                    it.contains("TRADE_IN") -> "TRADE_IN"
                                    else -> "OWN"
                                }
                            }
                        )

                        FormTextField(
                            value = damageStatus,
                            onValueChange = { damageStatus = it },
                            label = "Hasar & Boya Durumu",
                            placeholder = "Örn: Hatasız / Boyasız"
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            FormTextField(
                                value = tramerAmount,
                                onValueChange = { tramerAmount = it },
                                label = "Tramer Tutarı (₺)",
                                keyboardType = KeyboardType.Number,
                                modifier = Modifier.weight(1f)
                            )
                            FormTextField(
                                value = inspectionValidUntil,
                                onValueChange = { inspectionValidUntil = it },
                                label = "Muayene Geçerlilik",
                                placeholder = "YYYY-AA-GG",
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    4 -> {
                        // ADIM 4: ÖNİZLEME & ONAY
                        Text(
                            text = "4. Adım: İlan Özeti ve Onay",
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp,
                            color = CarvoNavyPrimary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Lütfen bilgileri son kez kontrol ediniz. Danışman rolünde girilen ilanlar yönetici onayına sunulacaktır.",
                            fontSize = 12.sp,
                            color = CarvoTextSecondary
                        )
                        Spacer(modifier = Modifier.height(14.dp))

                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = CarvoCardSurface)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(
                                    text = "$brand $seriesModel",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = CarvoNavyPrimary
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Plaka: $plate | Şasi: $vin",
                                    fontSize = 13.sp,
                                    color = CarvoTextSecondary
                                )
                                Divider(modifier = Modifier.padding(vertical = 10.dp), color = CarvoBorder)

                                SummaryRow("Model Yılı", year)
                                SummaryRow("Kilometre", "$km km")
                                SummaryRow("Yakıt & Vites", "$fuelType - $transmission")
                                SummaryRow("Satış Fiyatı", "$price ₺")
                                SummaryRow("Hasar Durumu", damageStatus)
                                SummaryRow("Tramer Kaydı", "$tramerAmount ₺")
                                SummaryRow("Muayene Tarihi", inspectionValidUntil)
                            }
                        }
                    }
                }
            }

            // ALT GEÇİŞ BUTONLARI (Geri / İleri / Tamamla)
            Surface(
                color = CarvoCardSurface,
                shadowElevation = 8.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    if (currentStep > 1) {
                        OutlinedButton(
                            onClick = { currentStep-- },
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("← Önceki Adım", color = CarvoNavyPrimary)
                        }
                    } else {
                        Spacer(modifier = Modifier.width(1.dp))
                    }

                    if (currentStep < 4) {
                        Button(
                            onClick = {
                                if (currentStep == 1 && (plate.isBlank() || brand.isBlank())) {
                                    Toast.makeText(context, "Lütfen en az Plaka ve Marka giriniz", Toast.LENGTH_SHORT).show()
                                } else {
                                    currentStep++
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = CarvoGoldAccent),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Sonraki Adım →", color = CarvoNavyDark, fontWeight = FontWeight.Bold)
                        }
                    } else {
                        Button(
                            onClick = {
                                isSubmitting = true
                                val request = CreateVehicleRequest(
                                    plate = plate.ifBlank { "34 ZAYN 01" },
                                    vin = vin.ifBlank { "WVGZZZ5NZLM999999" },
                                    brand = brand.ifBlank { "Mercedes-Benz" },
                                    seriesModel = seriesModel.ifBlank { "C200d AMG" },
                                    year = year.toIntOrNull() ?: 2021,
                                    km = km.toIntOrNull() ?: 45000,
                                    fuelType = fuelType,
                                    transmission = transmission,
                                    bodyType = bodyType,
                                    color = color,
                                    price = price.toDoubleOrNull() ?: 1500000.0,
                                    costPrice = costPrice.toDoubleOrNull(),
                                    acquisitionType = acquisitionType,
                                    damageStatus = damageStatus,
                                    tramerAmount = tramerAmount.toDoubleOrNull() ?: 0.0,
                                    inspectionValidUntil = inspectionValidUntil,
                                    coverImageUrl = samplePhotos[selectedCoverIndex],
                                    imagesJson = null
                                )

                                viewModel.createVehicle(request) { success, msg ->
                                    isSubmitting = false
                                    Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                                    if (success) {
                                        onNavigateBack()
                                    }
                                }
                            },
                            enabled = !isSubmitting,
                            colors = ButtonDefaults.buttonColors(containerColor = CarvoNavyPrimary),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            if (isSubmitting) {
                                CircularProgressIndicator(color = CarvoGoldAccent, modifier = Modifier.size(20.dp))
                            } else {
                                Icon(Icons.Default.CloudUpload, contentDescription = null, tint = CarvoGoldAccent)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("İlanı Yayına Gönder", color = CarvoCardSurface, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StepperHeader(currentStep: Int) {
    Surface(color = CarvoCardSurface, tonalElevation = 2.dp) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val steps = listOf("1. Araç", "2. Fotoğraf", "3. Detay", "4. Onay")
            steps.forEachIndexed { index, title ->
                val stepNum = index + 1
                val isCompleted = stepNum < currentStep
                val isCurrent = stepNum == currentStep

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .background(
                                color = when {
                                    isCurrent -> CarvoGoldAccent
                                    isCompleted -> CarvoSuccessGreen
                                    else -> CarvoBorder
                                },
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isCompleted) {
                            Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        } else {
                            Text(
                                text = "$stepNum",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isCurrent) CarvoNavyDark else CarvoTextSecondary
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = title,
                        fontSize = 10.sp,
                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                        color = if (isCurrent) CarvoNavyPrimary else CarvoTextSecondary
                    )
                }
            }
        }
    }
}

@Composable
fun FormTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String = "",
    keyboardType: KeyboardType = KeyboardType.Text,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.padding(vertical = 4.dp)) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            label = { Text(label, fontSize = 12.sp) },
            placeholder = { Text(placeholder, fontSize = 12.sp) },
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = CarvoCardSurface,
                unfocusedContainerColor = CarvoCardSurface,
                focusedBorderColor = CarvoNavyPrimary,
                unfocusedBorderColor = CarvoBorder
            ),
            singleLine = true
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FormDropdownSelector(
    label: String,
    options: List<String>,
    selected: String,
    onSelect: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Column(modifier = Modifier.padding(vertical = 4.dp)) {
        ExposedDropdownMenuBox(
            expanded = expanded,
            onExpandedChange = { expanded = !expanded }
        ) {
            OutlinedTextField(
                value = selected,
                onValueChange = {},
                readOnly = true,
                label = { Text(label, fontSize = 12.sp) },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                modifier = Modifier
                    .menuAnchor()
                    .fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = CarvoCardSurface,
                    unfocusedContainerColor = CarvoCardSurface,
                    focusedBorderColor = CarvoNavyPrimary,
                    unfocusedBorderColor = CarvoBorder
                )
            )
            ExposedDropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false }
            ) {
                options.forEach { option ->
                    DropdownMenuItem(
                        text = { Text(option) },
                        onClick = {
                            onSelect(option)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun SummaryRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, color = CarvoTextSecondary, fontSize = 13.sp)
        Text(text = value, color = CarvoNavyPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
    }
}
