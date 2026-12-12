package com.example.carvo.ui.screens.admin

import android.Manifest
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import com.example.carvo.data.model.AdminCreateVehicleRequest
import com.example.carvo.data.util.LocationHelper
import com.example.carvo.data.util.PhotoHelper
import com.example.carvo.ui.viewmodel.AdminViewModel
import com.example.carvo.ui.viewmodel.CarvoViewModel
import kotlinx.coroutines.launch

/**
 * İşletme Sahibi (ADMIN) Akıllı İlan Girişi — Kamera-GPS Otomasyonu & Galeri Konum Kartı
 * Doğrudan ACTIVE statüsünde /api/admin/vehicles üzerinden yayınlar.
 * Dosya Sahibi: Nazife Boharalı (feat/admin-panel)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminAddListingScreen(
    viewModel: CarvoViewModel,
    adminViewModel: AdminViewModel,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isLoading by adminViewModel.isLoading.collectAsState()
    val statusMessage by adminViewModel.statusMessage.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    // Temel araç bilgileri
    var plate by remember { mutableStateOf("") }
    var brand by remember { mutableStateOf("") }
    var seriesModel by remember { mutableStateOf("") }
    var year by remember { mutableStateOf("2024") }
    var km by remember { mutableStateOf("15000") }
    var fuelType by remember { mutableStateOf("Benzin") }
    var transmission by remember { mutableStateOf("Otomatik") }
    var costPrice by remember { mutableStateOf("") }
    var price by remember { mutableStateOf("") }
    var damageStatus by remember { mutableStateOf("Hatasız / Boyasız") }
    var tramerAmount by remember { mutableStateOf("0") }

    // Medya & Konum (GPS) state
    var selectedPhotos by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var mediaSource by remember { mutableStateOf<String?>(null) } // "CAMERA_LIVE" | "GALLERY_PICKER"
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    var city by remember { mutableStateOf("İstanbul") }
    var district by remember { mutableStateOf("Maslak") }
    var fullAddress by remember { mutableStateOf("") }
    var latitude by remember { mutableStateOf<Double?>(null) }
    var longitude by remember { mutableStateOf<Double?>(null) }
    var isFetchingGps by remember { mutableStateOf(false) }

    LaunchedEffect(statusMessage) {
        statusMessage?.let {
            snackbarHostState.showSnackbar(it)
            adminViewModel.clearMessage()
        }
    }

    fun fetchGpsLocation() {
        scope.launch {
            isFetchingGps = true
            val geo = LocationHelper.fetchCurrentLocation(context)
            if (geo != null) {
                city = geo.city.ifBlank { city }
                district = geo.district.ifBlank { district }
                fullAddress = geo.addressText.ifBlank { "${geo.district}, ${geo.city}" }
                latitude = geo.latitude
                longitude = geo.longitude
            } else {
                // Emülatör/GPS kapalı fallback koordinatı (İstanbul Maslak)
                latitude = 41.1086
                longitude = 29.0195
                if (fullAddress.isBlank()) fullAddress = "$district, $city"
            }
            isFetchingGps = false
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        if (success && pendingCameraUri != null) {
            selectedPhotos = selectedPhotos + pendingCameraUri!!
            mediaSource = "CAMERA_LIVE"
            // Kamera çekimi anında GPS koordinatını ve İl/İlçe/Adres bilgisini otomatik çek
            fetchGpsLocation()
        }
    }

    val cameraAndLocationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { _ ->
        val (uri, _) = PhotoHelper.createTempCameraImageUri(context)
        pendingCameraUri = uri
        cameraLauncher.launch(uri)
    }

    val gpsOnlyPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { _ ->
        fetchGpsLocation()
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 8)
    ) { uris ->
        if (uris.isNotEmpty()) {
            selectedPhotos = selectedPhotos + uris
            mediaSource = "GALLERY_PICKER"
        }
    }

    Scaffold(
        containerColor = Color(0xFFF4F6F9),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("İlan Gir (İşletme Sahibi)", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                        Text("Doğrudan ACTIVE statüsünde yayına alınır", fontSize = 11.sp, color = Color(0xFFE5C158))
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri", tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFF1B263B),
                    titleContentColor = Color.White
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. FOTOĞRAFLAR & KONUM KARTI
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("1. Fotoğraflar & Konum", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Color(0xFF1B263B))

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = {
                                cameraAndLocationPermissionLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.CAMERA,
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                    )
                                )
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1B263B)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.CameraAlt, contentDescription = null, tint = Color(0xFFE5C158), modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Kamera ile Çek", fontSize = 12.5.sp, color = Color.White)
                        }

                        OutlinedButton(
                            onClick = {
                                galleryLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            border = BorderStroke(1.dp, Color(0xFFC59B27)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.PhotoLibrary, contentDescription = null, tint = Color(0xFFC59B27), modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Galeriden Seç", fontSize = 12.5.sp, color = Color(0xFF1B263B))
                        }
                    }

                    if (selectedPhotos.isNotEmpty()) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(selectedPhotos) { uri ->
                                Box(modifier = Modifier.size(82.dp)) {
                                    AsyncImage(
                                        model = uri,
                                        contentDescription = "Seçilen Fotoğraf",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(RoundedCornerShape(10.dp))
                                    )
                                    IconButton(
                                        onClick = { selectedPhotos = selectedPhotos.filterNot { it == uri } },
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .size(22.dp)
                                            .background(Color.Black.copy(alpha = 0.65f), RoundedCornerShape(11.dp))
                                    ) {
                                        Icon(
                                            Icons.Default.Close,
                                            contentDescription = "Kaldır",
                                            tint = Color.White,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (mediaSource == "CAMERA_LIVE") {
                        Surface(
                            color = Color(0xFFDCFCE7),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.MyLocation, contentDescription = null, tint = Color(0xFF16A34A), modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        "Kamera-GPS Otomasyonu Aktif",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        color = Color(0xFF166534)
                                    )
                                    Text(
                                        "$city / $district • ${fullAddress.ifBlank { "Konum alınıyor..." }}",
                                        fontSize = 11.5.sp,
                                        color = Color(0xFF15803D)
                                    )
                                }
                            }
                        }
                    }

                    // ARAÇ KONUMU (GPS) KARTI — Galeriden seçimde veya konum düzenlemede aktif
                    if (mediaSource == "GALLERY_PICKER" || mediaSource == null || latitude != null) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFFF8FAFC),
                            border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.LocationOn, contentDescription = null, tint = Color(0xFFC59B27), modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Araç Konumu (GPS)", fontWeight = FontWeight.Bold, fontSize = 13.5.sp, color = Color(0xFF1B263B))
                                    }
                                    TextButton(
                                        onClick = {
                                            gpsOnlyPermissionLauncher.launch(
                                                arrayOf(
                                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                                )
                                            )
                                        }
                                    ) {
                                        Icon(Icons.Default.GpsFixed, contentDescription = null, tint = Color(0xFF1B263B), modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(if (isFetchingGps) "Bulunuyor..." else "GPS ile Bul", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1B263B))
                                    }
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = city,
                                        onValueChange = { city = it },
                                        label = { Text("İl") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = district,
                                        onValueChange = { district = it },
                                        label = { Text("İlçe") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                OutlinedTextField(
                                    value = fullAddress,
                                    onValueChange = { fullAddress = it },
                                    label = { Text("Açık Konum / Adres") },
                                    modifier = Modifier.fillMaxWidth()
                                )

                                if (latitude != null && longitude != null) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(Color(0xFFDCFCE7))
                                            .padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color(0xFF16A34A), modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Koordinatlar: %.5f, %.5f".format(latitude, longitude),
                                            color = Color(0xFF166534),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 2. ARAÇ VE FİYAT BİLGİLERİ
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("2. Araç, Maliyet & Satış Bilgileri", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Color(0xFF1B263B))

                    OutlinedTextField(
                        value = plate,
                        onValueChange = { plate = it.uppercase() },
                        label = { Text("Plaka * (örn: 34 CRV 900)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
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
                            label = { Text("Seri / Model *") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = year,
                            onValueChange = { year = it.filter { c -> c.isDigit() } },
                            label = { Text("Yıl") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = km,
                            onValueChange = { km = it.filter { c -> c.isDigit() } },
                            label = { Text("Kilometre") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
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
                            value = costPrice,
                            onValueChange = { costPrice = it.filter { c -> c.isDigit() } },
                            label = { Text("Alış Maliyeti (₺)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = price,
                            onValueChange = { price = it.filter { c -> c.isDigit() } },
                            label = { Text("Satış Fiyatı (₺) *") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = damageStatus,
                            onValueChange = { damageStatus = it },
                            label = { Text("Hasar Durumu") },
                            singleLine = true,
                            modifier = Modifier.weight(1.4f)
                        )
                        OutlinedTextField(
                            value = tramerAmount,
                            onValueChange = { tramerAmount = it.filter { c -> c.isDigit() } },
                            label = { Text("Tramer (₺)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            Button(
                onClick = {
                    val priceVal = price.toDoubleOrNull() ?: 0.0
                    if (brand.isBlank() || seriesModel.isBlank() || priceVal <= 0.0) {
                        scope.launch {
                            snackbarHostState.showSnackbar("Lütfen Marka, Model ve Satış Fiyatı alanlarını doldurun.")
                        }
                        return@Button
                    }
                    adminViewModel.createVehicleWithPhotos(
                        context = context,
                        photoUris = selectedPhotos,
                        baseRequest = AdminCreateVehicleRequest(
                            plate = plate.ifBlank { "34 CRV ${(100..999).random()}" },
                            brand = brand.trim(),
                            seriesModel = seriesModel.trim(),
                            year = year.toIntOrNull() ?: 2024,
                            km = km.toIntOrNull() ?: 0,
                            fuelType = fuelType.trim().ifEmpty { "Benzin" },
                            transmission = transmission.trim().ifEmpty { "Otomatik" },
                            price = priceVal,
                            costPrice = costPrice.toDoubleOrNull(),
                            damageStatus = damageStatus.trim().ifEmpty { "Hatasız / Boyasız" },
                            tramerAmount = tramerAmount.toDoubleOrNull() ?: 0.0,
                            city = city.trim().ifEmpty { "İstanbul" },
                            district = district.trim().ifEmpty { "Maslak" },
                            fullAddress = fullAddress.trim().ifEmpty { "$district, $city" },
                            latitude = latitude,
                            longitude = longitude,
                            mediaSource = mediaSource ?: "GALLERY_PICKER"
                        )
                    ) {
                        onNavigateBack()
                    }
                },
                enabled = !isLoading,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1B263B)),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                if (isLoading) {
                    CircularProgressIndicator(color = Color(0xFFE5C158), modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Default.Publish, contentDescription = null, tint = Color(0xFFE5C158))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Carvo Vitrininde Doğrudan Yayınla (ACTIVE)", color = Color(0xFFE5C158), fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
