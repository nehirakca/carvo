package com.example.carvo.ui.screens.consultant

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.carvo.data.model.ConsultantCreateVehicleRequest
import com.example.carvo.data.util.LocationHelper
import com.example.carvo.data.util.PhotoHelper
import com.example.carvo.ui.theme.*
import com.example.carvo.ui.viewmodel.CarvoViewModel
import com.example.carvo.ui.viewmodel.ConsultantViewModel
import kotlinx.coroutines.launch
import java.util.Locale

/**
 * Satış Danışmanı (CONSULTANT) Akıllı İlan Girişi (PENDING_APPROVAL)
 * POST /api/consultant/vehicles
 * Dosya Sahibi: Nehir Akca (feat/consultant-panel)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConsultantAddListingScreen(
    viewModel: CarvoViewModel,
    consultantViewModel: ConsultantViewModel,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var currentStep by remember { mutableStateOf(1) } // 1: Araç Bilgileri, 2: Fotoğraf & Konum, 3: Onay Özeti

    // Adım 1: Temel Araç Bilgileri
    var plate by remember { mutableStateOf("") }
    var vin by remember { mutableStateOf("") }
    var brand by remember { mutableStateOf("") }
    var seriesModel by remember { mutableStateOf("") }
    var year by remember { mutableStateOf("2023") }
    var km by remember { mutableStateOf("28000") }
    var fuelType by remember { mutableStateOf("Benzin") }
    var transmission by remember { mutableStateOf("Otomatik") }
    var bodyType by remember { mutableStateOf("SUV") }
    var color by remember { mutableStateOf("Beyaz") }
    var price by remember { mutableStateOf("") }
    var acquisitionType by remember { mutableStateOf("OWN") }
    var damageStatus by remember { mutableStateOf("Hatasız / Boyasız") }
    var tramerAmount by remember { mutableStateOf("0") }
    var inspectionValidUntil by remember { mutableStateOf("2027-06-15") }
    var mechanicNotes by remember { mutableStateOf("") }

    // Adım 2: Fotoğraflar & 2 Medya Akışı (CAMERA_LIVE | GALLERY_PICKER)
    val photos = remember { mutableStateListOf<String>() }
    var selectedCoverIndex by remember { mutableStateOf(0) }
    var mediaSource by remember { mutableStateOf<String?>(null) } // "CAMERA_LIVE" | "GALLERY_PICKER"
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    // Araç Konumu (GPS) Alanları
    var locationCity by remember { mutableStateOf("") }
    var locationDistrict by remember { mutableStateOf("") }
    var locationAddress by remember { mutableStateOf("") }
    var locationLat by remember { mutableStateOf<Double?>(null) }
    var locationLng by remember { mutableStateOf<Double?>(null) }
    var isFetchingLocation by remember { mutableStateOf(false) }

    // Gönderim Durumu
    var isSubmitting by remember { mutableStateOf(false) }
    var showSuccessDialog by remember { mutableStateOf(false) }
    var successMessage by remember { mutableStateOf("İlanınız yönetici onayına gönderildi") }

    fun fetchGpsLocation(silent: Boolean = false) {
        scope.launch {
            isFetchingLocation = true
            val geo = LocationHelper.fetchCurrentLocation(context)
            isFetchingLocation = false
            if (geo != null) {
                locationCity = geo.city
                locationDistrict = geo.district
                locationAddress = geo.addressText
                locationLat = geo.latitude
                locationLng = geo.longitude
                if (!silent) {
                    Toast.makeText(
                        context,
                        "GPS Konumu alındı: ${geo.district}, ${geo.city}",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            } else if (!silent) {
                Toast.makeText(
                    context,
                    "GPS konumu alınamadı. Emülatör konum ayarını kontrol edip bilgileri elle doldurabilirsiniz.",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    // Kamera Başlatıcı — Fotoğraf çekildiği an GPS konumunu otomatik doldurur (CAMERA_LIVE)
    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri
        if (success && uri != null) {
            photos.add(uri.toString())
            if (photos.size == 1) selectedCoverIndex = 0
            mediaSource = "CAMERA_LIVE"
            Toast.makeText(context, "Fotoğraf çekildi, konum otomatik alınıyor...", Toast.LENGTH_SHORT).show()
            if (LocationHelper.hasLocationPermission(context)) {
                fetchGpsLocation(silent = false)
            }
        }
    }

    fun launchCameraNow() {
        try {
            val (uri, _) = PhotoHelper.createTempCameraImageUri(context)
            pendingCameraUri = uri
            takePictureLauncher.launch(uri)
        } catch (e: Exception) {
            Toast.makeText(context, "Kamera açılamadı: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
        }
    }

    // Kamera + ACCESS_FINE_LOCATION İzin İsteyici
    val cameraAndLocationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val cameraGranted = perms[Manifest.permission.CAMERA] == true ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        if (cameraGranted) {
            launchCameraNow()
        } else {
            Toast.makeText(context, "Canlı fotoğraf çekimi için Kamera izni gereklidir.", Toast.LENGTH_SHORT).show()
        }
    }

    // Galeri Seçici — GALLERY_PICKER + Araç Konumu (GPS) kartını aktif eder
    val galleryPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(10)
    ) { uris ->
        if (uris.isNotEmpty()) {
            uris.forEach { photos.add(it.toString()) }
            if (photos.size == uris.size) selectedCoverIndex = 0
            mediaSource = "GALLERY_PICKER"
            Toast.makeText(
                context,
                "${uris.size} fotoğraf galeriden eklendi. Araç Konumu (GPS) kartından konumu belirleyin.",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    // GPS Konum İzni İsteyici (Galeriden Seç -> GPS ile Bul butonu için)
    val gpsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val granted = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            fetchGpsLocation(silent = false)
        } else {
            Toast.makeText(context, "Konum izni verilmedi. İl, ilçe ve adresi elle girebilirsiniz.", Toast.LENGTH_SHORT).show()
        }
    }

    if (showSuccessDialog) {
        AlertDialog(
            onDismissRequest = {
                showSuccessDialog = false
                onNavigateBack()
            },
            containerColor = CarvoCardSurface,
            icon = {
                Icon(
                    imageVector = Icons.Default.MarkEmailRead,
                    contentDescription = null,
                    tint = CarvoSuccessGreen,
                    modifier = Modifier.size(44.dp)
                )
            },
            title = {
                Text(
                    text = "İlanınız Yönetici Onayına Gönderildi",
                    color = CarvoNavyPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp
                )
            },
            text = {
                Text(
                    text = "$successMessage\n\nAraç kaydınız 'Yönetici Onayı Bekliyor' statüsünde portföyünüze eklendi ve Carvo yöneticilerine onay bildirimi iletildi.",
                    color = CarvoTextSecondary,
                    fontSize = 13.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showSuccessDialog = false
                        onNavigateBack()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CarvoNavyPrimary)
                ) {
                    Text("Tamam", color = CarvoGoldLight, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    fun submitListing() {
        val parsedPrice = price.toDoubleOrNull()
        val parsedYear = year.toIntOrNull()
        if (plate.isBlank() || brand.isBlank() || seriesModel.isBlank() || parsedPrice == null || parsedPrice <= 0 || parsedYear == null) {
            Toast.makeText(context, "Plaka, marka, model, yıl ve geçerli fiyat zorunludur.", Toast.LENGTH_LONG).show()
            currentStep = 1
            return
        }

        val resolvedCity = locationCity.trim().ifBlank { "İstanbul" }
        val resolvedDistrict = locationDistrict.trim().ifBlank { "Maslak" }
        val resolvedAddress = locationAddress.trim().ifBlank { "$resolvedDistrict, $resolvedCity" }

        val request = ConsultantCreateVehicleRequest(
            plate = plate.trim().uppercase(),
            vin = vin.trim().uppercase().ifBlank { null },
            brand = brand.trim(),
            seriesModel = seriesModel.trim(),
            year = parsedYear,
            km = km.toIntOrNull() ?: 0,
            fuelType = fuelType,
            transmission = transmission,
            bodyType = bodyType,
            color = color.trim().ifBlank { null },
            price = parsedPrice,
            acquisitionType = acquisitionType,
            damageStatus = damageStatus,
            mechanicNotes = mechanicNotes.trim().ifBlank { null },
            tramerAmount = tramerAmount.toDoubleOrNull() ?: 0.0,
            inspectionValidUntil = inspectionValidUntil.trim().ifBlank { null },
            mediaSource = mediaSource ?: "GALLERY_PICKER",
            city = resolvedCity,
            district = resolvedDistrict,
            fullAddress = resolvedAddress,
            locationCity = resolvedCity,
            locationDistrict = resolvedDistrict,
            cityDistrict = "$resolvedCity/$resolvedDistrict",
            locationAddress = resolvedAddress,
            latitude = locationLat,
            longitude = locationLng,
            locationLat = locationLat,
            locationLng = locationLng
        )

        isSubmitting = true
        consultantViewModel.createListingWithPhotos(
            context = context,
            request = request,
            photoUris = photos.toList(),
            selectedCoverIndex = selectedCoverIndex
        ) { success, msg ->
            isSubmitting = false
            if (success) {
                successMessage = msg
                showSuccessDialog = true
            } else {
                Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
            }
        }
    }

    Scaffold(
        containerColor = CarvoBackground,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Akıllı İlan Girişi",
                            color = CarvoCardSurface,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )
                        Text(
                            text = "Adım $currentStep / 3 • Yönetici Onayına Gönderilir",
                            color = CarvoGoldLight,
                            fontSize = 11.sp
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Geri", tint = CarvoCardSurface)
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
                .background(CarvoBackground)
        ) {
            // Adım Göstergesi
            StepIndicatorBar(
                currentStep = currentStep,
                onSelectStep = { currentStep = it }
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (currentStep) {
                    1 -> {
                        // ADIM 1: ARAÇ BİLGİLERİ
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = CarvoCardSurface,
                            border = BorderStroke(1.dp, CarvoBorder)
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "Araç Kimlik & Fiyat Bilgileri",
                                    color = CarvoNavyPrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp
                                )

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = plate,
                                        onValueChange = { plate = it.uppercase() },
                                        label = { Text("Plaka *") },
                                        placeholder = { Text("34 CRV 2026") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = vin,
                                        onValueChange = { vin = it.uppercase() },
                                        label = { Text("Şasi No (VIN)") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = brand,
                                        onValueChange = { brand = it },
                                        label = { Text("Marka *") },
                                        placeholder = { Text("BMW") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = seriesModel,
                                        onValueChange = { seriesModel = it },
                                        label = { Text("Seri / Model *") },
                                        placeholder = { Text("320i M Sport") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = year,
                                        onValueChange = { year = it.filter { ch -> ch.isDigit() }.take(4) },
                                        label = { Text("Yıl *") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = km,
                                        onValueChange = { km = it.filter { ch -> ch.isDigit() } },
                                        label = { Text("Kilometre") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                OutlinedTextField(
                                    value = price,
                                    onValueChange = { price = it.filter { ch -> ch.isDigit() } },
                                    label = { Text("Satış Fiyatı (₺) *") },
                                    placeholder = { Text("1850000") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    leadingIcon = { Icon(Icons.Default.Payments, contentDescription = null, tint = CarvoGoldAccent) },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )

                                // Yakıt Tipi
                                ChipSelectorRow(
                                    title = "Yakıt Tipi",
                                    options = listOf("Benzin", "Dizel", "Hibrit", "Elektrik", "LPG"),
                                    selected = fuelType,
                                    onSelect = { fuelType = it }
                                )

                                // Vites
                                ChipSelectorRow(
                                    title = "Vites",
                                    options = listOf("Otomatik", "Yarı Otomatik", "Manuel"),
                                    selected = transmission,
                                    onSelect = { transmission = it }
                                )

                                // Kasa Tipi
                                ChipSelectorRow(
                                    title = "Kasa Tipi",
                                    options = listOf("SUV", "Sedan", "Hatchback", "Coupe", "Pick-Up"),
                                    selected = bodyType,
                                    onSelect = { bodyType = it }
                                )

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = color,
                                        onValueChange = { color = it },
                                        label = { Text("Renk") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = tramerAmount,
                                        onValueChange = { tramerAmount = it.filter { ch -> ch.isDigit() } },
                                        label = { Text("Tramer (₺)") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                OutlinedTextField(
                                    value = damageStatus,
                                    onValueChange = { damageStatus = it },
                                    label = { Text("Hasar / Ekspertiz Özeti") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = inspectionValidUntil,
                                        onValueChange = { inspectionValidUntil = it },
                                        label = { Text("Muayene Bitiş") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    val acqLabels = mapOf("OWN" to "Özmal", "CONSIGNMENT" to "Konsinye", "TRADE_IN" to "Takas")
                                    OutlinedTextField(
                                        value = acqLabels[acquisitionType] ?: acquisitionType,
                                        onValueChange = {},
                                        readOnly = true,
                                        label = { Text("Alım Türü") },
                                        trailingIcon = {
                                            IconButton(onClick = {
                                                acquisitionType = when (acquisitionType) {
                                                    "OWN" -> "CONSIGNMENT"
                                                    "CONSIGNMENT" -> "TRADE_IN"
                                                    else -> "OWN"
                                                }
                                            }) {
                                                Icon(Icons.Default.SwapHoriz, contentDescription = "Değiştir")
                                            }
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                OutlinedTextField(
                                    value = mechanicNotes,
                                    onValueChange = { mechanicNotes = it },
                                    label = { Text("Danışman / Ekspertiz Notları") },
                                    minLines = 2,
                                    maxLines = 3,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }

                    2 -> {
                        // ADIM 2: FOTOĞRAF & KONUM (2 MEDYA AKIŞI)
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = CarvoCardSurface,
                            border = BorderStroke(1.dp, CarvoBorder)
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = "Fotoğraf Ekleme (2 Akıllı Medya Akışı)",
                                    color = CarvoNavyPrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp
                                )
                                Text(
                                    text = "Kamera ile çekimde konum otomatik damgalanır. Galeriden seçimde aşağıdaki Araç Konumu (GPS) kartı aktif olur.",
                                    color = CarvoTextSecondary,
                                    fontSize = 12.sp
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    // 1. KAMERA İLE ÇEK (CAMERA_LIVE)
                                    Button(
                                        onClick = {
                                            val hasCam = ContextCompat.checkSelfPermission(
                                                context,
                                                Manifest.permission.CAMERA
                                            ) == PackageManager.PERMISSION_GRANTED
                                            val hasLoc = LocationHelper.hasLocationPermission(context)
                                            if (hasCam && hasLoc) {
                                                launchCameraNow()
                                            } else {
                                                cameraAndLocationPermissionLauncher.launch(
                                                    arrayOf(
                                                        Manifest.permission.CAMERA,
                                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                                    )
                                                )
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = CarvoNavyPrimary),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(52.dp)
                                    ) {
                                        Icon(Icons.Default.PhotoCamera, contentDescription = null, tint = CarvoGoldAccent, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Kamera ile Çek", color = CarvoCardSurface, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }

                                    // 2. GALERİDEN SEÇ (GALLERY_PICKER)
                                    OutlinedButton(
                                        onClick = {
                                            mediaSource = "GALLERY_PICKER"
                                            galleryPickerLauncher.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        },
                                        border = BorderStroke(1.5.dp, CarvoGoldAccent),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(52.dp)
                                    ) {
                                        Icon(Icons.Default.PhotoLibrary, contentDescription = null, tint = CarvoNavyPrimary, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Galeriden Seç", color = CarvoNavyPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                }

                                // Aktif Medya Kaynağı Rozeti
                                if (mediaSource != null) {
                                    val isCamera = mediaSource == "CAMERA_LIVE"
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (isCamera) Color(0xFFE8F5E9) else CarvoGoldLight.copy(alpha = 0.55f),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = if (isCamera) Icons.Default.MyLocation else Icons.Default.Collections,
                                                contentDescription = null,
                                                tint = if (isCamera) CarvoSuccessGreen else CarvoNavyPrimary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = if (isCamera) {
                                                    "Medya Kaynağı: CAMERA_LIVE (Anlık GPS Otomatik Damgalandı)"
                                                } else {
                                                    "Medya Kaynağı: GALLERY_PICKER (Aşağıdaki GPS Kartı Aktif)"
                                                },
                                                color = if (isCamera) CarvoSuccessGreen else CarvoNavyDark,
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }

                                // Fotoğraf Önizleme Şeridi
                                if (photos.isNotEmpty()) {
                                    Text(
                                        text = "Seçilen Fotoğraflar (${photos.size}) — Kapak seçmek için dokunun",
                                        color = CarvoTextSecondary,
                                        fontSize = 11.5.sp
                                    )
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        itemsIndexed(photos) { idx, uriStr ->
                                            val isCover = idx == selectedCoverIndex
                                            Box(
                                                modifier = Modifier
                                                    .size(100.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .border(
                                                        width = if (isCover) 2.5.dp else 1.dp,
                                                        color = if (isCover) CarvoGoldAccent else CarvoBorder,
                                                        shape = RoundedCornerShape(12.dp)
                                                    )
                                                    .clickable { selectedCoverIndex = idx }
                                            ) {
                                                AsyncImage(
                                                    model = uriStr,
                                                    contentDescription = "Araç Fotoğrafı",
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                                if (isCover) {
                                                    Surface(
                                                        color = CarvoGoldAccent,
                                                        shape = RoundedCornerShape(bottomEnd = 8.dp),
                                                        modifier = Modifier.align(Alignment.TopStart)
                                                    ) {
                                                        Text(
                                                            text = "Kapak",
                                                            color = CarvoNavyDark,
                                                            fontSize = 9.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                        )
                                                    }
                                                }
                                                IconButton(
                                                    onClick = {
                                                        photos.removeAt(idx)
                                                        if (selectedCoverIndex >= photos.size) {
                                                            selectedCoverIndex = maxOf(0, photos.size - 1)
                                                        }
                                                    },
                                                    modifier = Modifier
                                                        .align(Alignment.TopEnd)
                                                        .padding(3.dp)
                                                        .size(22.dp)
                                                        .background(Color.Black.copy(alpha = 0.6f), CircleShape)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Close,
                                                        contentDescription = "Sil",
                                                        tint = Color.White,
                                                        modifier = Modifier.size(13.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // ARAÇ KONUMU (GPS) KARTI
                        val locationCardActive = mediaSource != null || locationCity.isNotBlank() || locationLat != null
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = CarvoCardSurface,
                            border = BorderStroke(
                                width = if (mediaSource == "GALLERY_PICKER") 1.5.dp else 1.dp,
                                color = if (mediaSource == "GALLERY_PICKER") CarvoGoldAccent else CarvoBorder
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.LocationOn,
                                            contentDescription = null,
                                            tint = CarvoGoldAccent,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Araç Konumu (GPS)",
                                            color = CarvoNavyPrimary,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp
                                        )
                                    }

                                    FilledTonalButton(
                                        onClick = {
                                            if (LocationHelper.hasLocationPermission(context)) {
                                                fetchGpsLocation(silent = false)
                                            } else {
                                                gpsPermissionLauncher.launch(
                                                    arrayOf(
                                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                                    )
                                                )
                                            }
                                        },
                                        enabled = !isFetchingLocation,
                                        colors = ButtonDefaults.filledTonalButtonColors(
                                            containerColor = CarvoNavyPrimary,
                                            contentColor = CarvoGoldLight
                                        ),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                    ) {
                                        if (isFetchingLocation) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(14.dp),
                                                strokeWidth = 2.dp,
                                                color = CarvoGoldAccent
                                            )
                                        } else {
                                            Icon(Icons.Default.MyLocation, contentDescription = null, modifier = Modifier.size(15.dp))
                                        }
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text("GPS ile Bul", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                }

                                if (!locationCardActive) {
                                    Text(
                                        text = "Fotoğraf eklediğinizde veya 'GPS ile Bul' butonuna bastığınızda konum alanları otomatik doldurulur.",
                                        color = CarvoTextSecondary,
                                        fontSize = 12.sp
                                    )
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = locationCity,
                                        onValueChange = { locationCity = it },
                                        label = { Text("İl") },
                                        placeholder = { Text("İstanbul") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = locationDistrict,
                                        onValueChange = { locationDistrict = it },
                                        label = { Text("İlçe") },
                                        placeholder = { Text("Maslak") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                OutlinedTextField(
                                    value = locationAddress,
                                    onValueChange = { locationAddress = it },
                                    label = { Text("Açık Konum / Adres") },
                                    placeholder = { Text("Mahalle, cadde veya Carvo şube adresi") },
                                    minLines = 2,
                                    maxLines = 3,
                                    modifier = Modifier.fillMaxWidth()
                                )

                                // Yeşil Renkli Koordinatlar (lat, lng) Satırı
                                if (locationLat != null && locationLng != null) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = Color(0xFFE8F5E9),
                                        border = BorderStroke(1.dp, CarvoSuccessGreen.copy(alpha = 0.45f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.GpsFixed,
                                                contentDescription = null,
                                                tint = CarvoSuccessGreen,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = "Koordinatlar: ${
                                                    String.format(Locale.US, "%.5f", locationLat)
                                                }, ${
                                                    String.format(Locale.US, "%.5f", locationLng)
                                                }",
                                                color = CarvoSuccessGreen,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    else -> {
                        // ADIM 3: YÖNETİCİ ONAYI ÖZETİ
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color(0xFFFFF8E1),
                            border = BorderStroke(1.dp, CarvoPendingYellow.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.HourglassTop,
                                    contentDescription = null,
                                    tint = CarvoPendingYellow,
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "Yönetici Onayı Bekliyor (PENDING_APPROVAL)",
                                        color = CarvoNavyPrimary,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    )
                                    Text(
                                        text = "İlanınız gönderildiğinde Carvo yöneticilerine anlık onay bildirimi iletilecektir.",
                                        color = CarvoTextSecondary,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = CarvoCardSurface,
                            border = BorderStroke(1.dp, CarvoBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "İlan Özeti",
                                    color = CarvoNavyPrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp
                                )
                                HorizontalDivider(color = CarvoDivider)
                                SummaryInfoLine("Araç", "$year $brand $seriesModel")
                                SummaryInfoLine("Plaka", plate.ifBlank { "-" })
                                SummaryInfoLine("Fiyat", price.toDoubleOrNull()?.let { formatTryCurrency(it) } ?: "-")
                                SummaryInfoLine("Teknik", "$km km • $fuelType • $transmission")
                                SummaryInfoLine("Ekspertiz / Tramer", "$damageStatus • ${tramerAmount.toDoubleOrNull()?.let { formatTryCurrency(it) } ?: "0 ₺"}")
                                SummaryInfoLine("Konum", "${locationDistrict.ifBlank { "Maslak" }}, ${locationCity.ifBlank { "İstanbul" }}")
                                if (locationAddress.isNotBlank()) {
                                    SummaryInfoLine("Açık Adres", locationAddress)
                                }
                                SummaryInfoLine("Fotoğraf Sayısı", "${photos.size} adet (${mediaSource ?: "GALLERY_PICKER"})")
                                if (locationLat != null && locationLng != null) {
                                    Text(
                                        text = "GPS Koordinatları: ${String.format(Locale.US, "%.5f", locationLat)}, ${String.format(Locale.US, "%.5f", locationLng)}",
                                        color = CarvoSuccessGreen,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Alt İleri / Geri / Gönder Çubuğu
            Surface(
                color = CarvoCardSurface,
                shadowElevation = 8.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (currentStep > 1) {
                        OutlinedButton(
                            onClick = { currentStep-- },
                            border = BorderStroke(1.dp, CarvoNavyPrimary),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Text("Geri", color = CarvoNavyPrimary, fontWeight = FontWeight.Bold)
                        }
                    }

                    if (currentStep < 3) {
                        Button(
                            onClick = {
                                if (currentStep == 1 && (plate.isBlank() || brand.isBlank() || seriesModel.isBlank() || price.isBlank())) {
                                    Toast.makeText(context, "Plaka, marka, model ve fiyat alanlarını doldurun.", Toast.LENGTH_SHORT).show()
                                } else {
                                    currentStep++
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = CarvoNavyPrimary),
                            modifier = Modifier
                                .weight(1.5f)
                                .height(48.dp)
                        ) {
                            Text("Devam Et", color = CarvoGoldLight, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(Icons.Default.ArrowForward, contentDescription = null, tint = CarvoGoldAccent, modifier = Modifier.size(18.dp))
                        }
                    } else {
                        Button(
                            onClick = { submitListing() },
                            enabled = !isSubmitting,
                            colors = ButtonDefaults.buttonColors(containerColor = CarvoGoldAccent),
                            modifier = Modifier
                                .weight(1.5f)
                                .height(48.dp)
                        ) {
                            if (isSubmitting) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = CarvoNavyDark
                                )
                            } else {
                                Icon(Icons.Default.Send, contentDescription = null, tint = CarvoNavyDark, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Yönetici Onayına Gönder", color = CarvoNavyDark, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StepIndicatorBar(
    currentStep: Int,
    onSelectStep: (Int) -> Unit
) {
    val labels = listOf("1. Araç", "2. Foto & GPS", "3. Onaya Gönder")
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(CarvoNavyDark)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        labels.forEachIndexed { idx, label ->
            val stepNum = idx + 1
            val isActive = stepNum == currentStep
            val isDone = stepNum < currentStep
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = when {
                    isActive -> CarvoGoldAccent
                    isDone -> CarvoSuccessGreen.copy(alpha = 0.25f)
                    else -> CarvoNavyLight.copy(alpha = 0.45f)
                },
                modifier = Modifier
                    .weight(1f)
                    .clickable { onSelectStep(stepNum) }
            ) {
                Text(
                    text = label,
                    color = if (isActive) CarvoNavyDark else CarvoCardSurface,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(vertical = 7.dp, horizontal = 6.dp),
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun ChipSelectorRow(
    title: String,
    options: List<String>,
    selected: String,
    onSelect: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(text = title, color = CarvoNavyPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            options.forEach { opt ->
                val isSel = selected == opt
                FilterChip(
                    selected = isSel,
                    onClick = { onSelect(opt) },
                    label = { Text(opt, fontSize = 11.5.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = CarvoNavyPrimary,
                        selectedLabelColor = CarvoGoldLight
                    )
                )
            }
        }
    }
}

@Composable
private fun SummaryInfoLine(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, color = CarvoTextSecondary, fontSize = 12.5.sp)
        Text(
            text = value,
            color = CarvoNavyPrimary,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Bold
        )
    }
}
