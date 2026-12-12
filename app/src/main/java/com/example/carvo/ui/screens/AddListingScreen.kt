package com.example.carvo.ui.screens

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
import com.example.carvo.data.model.CreateExpenseRequest
import com.example.carvo.data.model.CreateVehicleRequest
import com.example.carvo.data.util.LocationHelper
import com.example.carvo.data.util.PhotoHelper
import com.example.carvo.ui.components.NetworkSettingsDialog
import com.example.carvo.ui.theme.*
import com.example.carvo.ui.viewmodel.CarvoViewModel
import com.google.gson.Gson
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale

private val CARVO_EXPERTISE_PARTS = listOf(
    "Motor Kaputu",
    "Tavan",
    "Bagaj Kapağı",
    "Ön Tampon",
    "Arka Tampon",
    "Sol Ön Çamurluk",
    "Sol Ön Kapı",
    "Sol Arka Kapı",
    "Sol Arka Çamurluk",
    "Sağ Ön Çamurluk",
    "Sağ Ön Kapı",
    "Sağ Arka Kapı",
    "Sağ Arka Çamurluk"
)

private enum class PanelCondition(val key: String, val label: String, val bgColor: Color, val textColor: Color) {
    ORIJINAL("ORIJINAL", "Orijinal", Color(0xFFE8F5E9), Color(0xFF2E7D32)),
    LOKAL("LOKAL_BOYALI", "Lokal Boyalı", Color(0xFFFFF8E1), Color(0xFFF57F17)),
    BOYALI("BOYALI", "Boyalı", Color(0xFFFFF3E0), Color(0xFFE65100)),
    DEGISEN("DEGISEN", "Değişen", Color(0xFFFFEBEE), Color(0xFFC62828));

    fun next(): PanelCondition {
        val all = entries
        return all[(ordinal + 1) % all.size]
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddListingScreen(
    viewModel: CarvoViewModel,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val currentUser by viewModel.currentUser.collectAsState()
    val serverUrl by viewModel.serverUrl.collectAsState()
    val isAdmin = currentUser?.role == "ADMIN"

    var currentStep by remember { mutableStateOf(1) } // 1..4

    // Adım 1: Temel Araç Bilgileri + Konum
    var plate by remember { mutableStateOf("") }
    var vin by remember { mutableStateOf("") }
    var brand by remember { mutableStateOf("") }
    var seriesModel by remember { mutableStateOf("") }
    var year by remember { mutableStateOf("2022") }
    var km by remember { mutableStateOf("35000") }
    var fuelType by remember { mutableStateOf("Benzin") }
    var transmission by remember { mutableStateOf("Otomatik") }
    var bodyType by remember { mutableStateOf("SUV") }
    var color by remember { mutableStateOf("Beyaz") }
    var enginePowerHp by remember { mutableStateOf("150") }
    var engineCapacityCc by remember { mutableStateOf("1498") }

    // GPS Konum Bilgileri
    var locationCity by remember { mutableStateOf("") }
    var locationDistrict by remember { mutableStateOf("") }
    var locationAddress by remember { mutableStateOf("") }
    var locationLat by remember { mutableStateOf<Double?>(null) }
    var locationLng by remember { mutableStateOf<Double?>(null) }
    var isFetchingLocation by remember { mutableStateOf(false) }

    // Adım 2: Fotoğraflar (Başlangıçta tamamen boş — Canlı Kamera & Galeri)
    val photos = remember { mutableStateListOf<String>() }
    var selectedCoverIndex by remember { mutableStateOf(0) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    // Adım 3: Maliyet, Masraflar, Ekspertiz (13 Parça) & Mekanik
    var price by remember { mutableStateOf("1650000") }
    var costPrice by remember { mutableStateOf("1480000") }
    var acquisitionType by remember { mutableStateOf("OWN") }
    var initialStatus by remember { mutableStateOf("ACTIVE") } // ADMIN: ACTIVE or PREPARATION
    var tramerAmount by remember { mutableStateOf("0") }
    var inspectionValidUntil by remember { mutableStateOf("2027-06-15") }
    var engineMechanicStatus by remember { mutableStateOf("Kusursuz (%95+)") }
    var mechanicNotes by remember { mutableStateOf("") }

    // Hazırlık/Bakım gider kalemleri
    val initialExpenses = remember { mutableStateListOf<CreateExpenseRequest>() }
    var newExpCategory by remember { mutableStateOf("EKSPERTIZ") }
    var newExpAmount by remember { mutableStateOf("") }
    var newExpDesc by remember { mutableStateOf("") }

    // 13 Parçalı Boya / Değişen Şeması
    val expertiseMap = remember {
        mutableStateMapOf<String, PanelCondition>().apply {
            CARVO_EXPERTISE_PARTS.forEach { put(it, PanelCondition.ORIJINAL) }
        }
    }

    var isSubmitting by remember { mutableStateOf(false) }
    var networkFailureMessage by remember { mutableStateOf<String?>(null) }
    var showNetworkDialog by remember { mutableStateOf(false) }

    // Konum Çekme Yardımcı Fonksiyonu
    fun triggerLocationFetch(silent: Boolean = false) {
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
                    Toast.makeText(context, "Konum bulundu: ${geo.district}, ${geo.city}", Toast.LENGTH_SHORT).show()
                }
            } else if (!silent) {
                Toast.makeText(
                    context,
                    "GPS konumu alınamadı. Emülatör konum ayarını kontrol edip il/ilçe bilgisini elle girebilirsiniz.",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    // Kamera Başlatıcı
    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri
        if (success && uri != null) {
            photos.add(uri.toString())
            if (photos.size == 1) selectedCoverIndex = 0
            Toast.makeText(context, "Fotoğraf eklendi!", Toast.LENGTH_SHORT).show()
            // Anlık kamera çekiminde GPS konumunu otomatik damgala
            if (LocationHelper.hasLocationPermission(context)) {
                triggerLocationFetch(silent = true)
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

    // Galeri Çoklu Seçici
    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(10)
    ) { uris ->
        if (uris.isNotEmpty()) {
            uris.forEach { photos.add(it.toString()) }
            Toast.makeText(context, "${uris.size} fotoğraf galeriden eklendi", Toast.LENGTH_SHORT).show()
        }
    }

    // İzin İsteyiciler
    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val granted = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            triggerLocationFetch()
        } else {
            Toast.makeText(context, "Konum izni verilmedi. İl/ilçeyi manuel girebilirsiniz.", Toast.LENGTH_SHORT).show()
        }
    }

    val cameraAndLocationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val cameraOk = perms[Manifest.permission.CAMERA] == true
        if (cameraOk) {
            launchCameraNow()
        } else {
            Toast.makeText(context, "Fotoğraf çekmek için Kamera izni gereklidir.", Toast.LENGTH_SHORT).show()
        }
    }

    fun buildRequest(): CreateVehicleRequest {
        val paintedCount = expertiseMap.values.count { it == PanelCondition.BOYALI || it == PanelCondition.LOKAL }
        val replacedCount = expertiseMap.values.count { it == PanelCondition.DEGISEN }
        val autoDamageSummary = when {
            paintedCount == 0 && replacedCount == 0 -> "Hatasız / Boyasız"
            else -> buildList {
                if (replacedCount > 0) add("$replacedCount Parça Değişen")
                if (paintedCount > 0) add("$paintedCount Parça Boyalı")
            }.joinToString(", ")
        }
        val expertiseJsonMap = expertiseMap.entries.associate { it.key to it.value.key }

        return CreateVehicleRequest(
            plate = plate.trim().uppercase(),
            vin = vin.trim().uppercase().ifBlank { "CRV${System.currentTimeMillis()}".take(17) },
            brand = brand.trim(),
            seriesModel = seriesModel.trim().ifBlank { "Standart Paket" },
            year = year.toIntOrNull() ?: 2022,
            km = km.toIntOrNull() ?: 0,
            fuelType = fuelType,
            transmission = transmission,
            bodyType = bodyType,
            color = color,
            enginePowerHp = enginePowerHp.toIntOrNull(),
            engineCapacityCc = engineCapacityCc.toIntOrNull(),
            traction = if (bodyType == "SUV") "4x4 AWD" else "Önden Çekiş",
            price = price.toDoubleOrNull() ?: 0.0,
            costPrice = if (isAdmin) costPrice.toDoubleOrNull() else null,
            status = if (isAdmin) initialStatus else null,
            acquisitionType = acquisitionType,
            damageStatus = autoDamageSummary,
            expertiseJson = Gson().toJson(expertiseJsonMap),
            engineMechanicStatus = engineMechanicStatus,
            mechanicNotes = mechanicNotes.ifBlank { null },
            tramerAmount = tramerAmount.toDoubleOrNull() ?: 0.0,
            inspectionValidUntil = inspectionValidUntil,
            coverImageUrl = null,
            imagesJson = null,
            locationCity = locationCity.ifBlank { "İstanbul" },
            locationDistrict = locationDistrict.ifBlank { "Maslak" },
            locationAddress = locationAddress.ifBlank { null },
            locationLat = locationLat,
            locationLng = locationLng,
            initialExpenses = if (isAdmin && initialExpenses.isNotEmpty()) initialExpenses.toList() else null
        )
    }

    fun submitListing() {
        isSubmitting = true
        val req = buildRequest()
        viewModel.createVehicleWithPhotos(
            request = req,
            photoUris = photos.toList(),
            selectedCoverIndex = selectedCoverIndex
        ) { success, isNetworkError, msg ->
            isSubmitting = false
            if (success) {
                Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                onNavigateBack()
            } else if (isNetworkError) {
                networkFailureMessage = msg
            } else {
                Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
            }
        }
    }

    if (showNetworkDialog) {
        NetworkSettingsDialog(
            viewModel = viewModel,
            onDismiss = { showNetworkDialog = false }
        )
    }

    networkFailureMessage?.let { errMsg ->
        AlertDialog(
            onDismissRequest = { networkFailureMessage = null },
            icon = { Icon(Icons.Default.CloudOff, contentDescription = null, tint = CarvoWarningOrange) },
            title = { Text("Sunucu Bağlantı Hatası", fontWeight = FontWeight.Bold, color = CarvoNavyPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(errMsg, fontSize = 12.sp, color = CarvoNavyPrimary)
                    Text(
                        text = "İlan verileriniz kaybolmaması için yerel Taslak (Draft) önbelleğine otomatik olarak kaydedildi. Profil sekmesinden veya aşağıdaki butonlarla tekrar deneyebilirsiniz.",
                        fontSize = 11.sp,
                        color = CarvoTextSecondary
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        networkFailureMessage = null
                        submitListing()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CarvoNavyPrimary)
                ) {
                    Text("Tekrar Dene", color = CarvoCardSurface)
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(onClick = {
                        networkFailureMessage = null
                        showNetworkDialog = true
                    }) {
                        Text("Ağ Ayarı", color = CarvoGoldAccent, fontWeight = FontWeight.Bold)
                    }
                    TextButton(onClick = {
                        networkFailureMessage = null
                        onNavigateBack()
                    }) {
                        Text("Taslağa Kaydet", color = CarvoTextSecondary)
                    }
                }
            }
        )
    }

    val formatter = NumberFormat.getNumberInstance(Locale("tr", "TR"))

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
                actions = {
                    IconButton(onClick = { showNetworkDialog = true }) {
                        Icon(Icons.Default.Dns, contentDescription = "Ağ Ayarı", tint = CarvoGoldAccent)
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
            StepperHeader(currentStep = currentStep)

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp)
            ) {
                when (currentStep) {
                    1 -> {
                        // ADIM 1: ARAÇ BİLGİLERİ + GPS KONUM
                        Text(
                            text = "1. Adım: Temel Araç Bilgileri & Konum",
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp,
                            color = CarvoNavyPrimary
                        )
                        Spacer(modifier = Modifier.height(10.dp))

                        FormTextField(
                            value = plate,
                            onValueChange = { plate = it.uppercase() },
                            label = "Araç Plakası (Zorunlu)",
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
                            label = "Marka (Zorunlu)",
                            placeholder = "Örn: Volkswagen, Peugeot, BMW"
                        )
                        FormTextField(
                            value = seriesModel,
                            onValueChange = { seriesModel = it },
                            label = "Seri / Model / Paket",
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
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            FormTextField(
                                value = enginePowerHp,
                                onValueChange = { enginePowerHp = it },
                                label = "Motor Gücü (HP)",
                                keyboardType = KeyboardType.Number,
                                modifier = Modifier.weight(1f)
                            )
                            FormTextField(
                                value = engineCapacityCc,
                                onValueChange = { engineCapacityCc = it },
                                label = "Motor Hacmi (cc)",
                                keyboardType = KeyboardType.Number,
                                modifier = Modifier.weight(1f)
                            )
                        }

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
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            FormTextField(
                                value = bodyType,
                                onValueChange = { bodyType = it },
                                label = "Kasa Tipi",
                                modifier = Modifier.weight(1f)
                            )
                            FormTextField(
                                value = color,
                                onValueChange = { color = it },
                                label = "Renk",
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // GPS KONUM KARTI
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = CarvoCardSurface)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.LocationOn, contentDescription = null, tint = CarvoGoldAccent)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Araç Konumu (GPS)",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            color = CarvoNavyPrimary
                                        )
                                    }

                                    Button(
                                        onClick = {
                                            if (LocationHelper.hasLocationPermission(context)) {
                                                triggerLocationFetch()
                                            } else {
                                                locationPermissionLauncher.launch(
                                                    arrayOf(
                                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                                    )
                                                )
                                            }
                                        },
                                        enabled = !isFetchingLocation,
                                        colors = ButtonDefaults.buttonColors(containerColor = CarvoNavyPrimary),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        if (isFetchingLocation) {
                                            CircularProgressIndicator(color = CarvoGoldAccent, modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                                        } else {
                                            Icon(Icons.Default.MyLocation, contentDescription = null, tint = CarvoGoldAccent, modifier = Modifier.size(15.dp))
                                        }
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text("GPS ile Bul", color = CarvoCardSurface, fontSize = 11.sp)
                                    }
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FormTextField(
                                        value = locationCity,
                                        onValueChange = { locationCity = it },
                                        label = "İl",
                                        placeholder = "İstanbul",
                                        modifier = Modifier.weight(1f)
                                    )
                                    FormTextField(
                                        value = locationDistrict,
                                        onValueChange = { locationDistrict = it },
                                        label = "İlçe",
                                        placeholder = "Maslak",
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                FormTextField(
                                    value = locationAddress,
                                    onValueChange = { locationAddress = it },
                                    label = "Açık Konum / Adres",
                                    placeholder = "GPS ile otomatik doldurulur veya elle yazılır"
                                )

                                if (locationLat != null && locationLng != null) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "📍 Koordinatlar: ${String.format(Locale.US, "%.4f", locationLat)}, ${String.format(Locale.US, "%.4f", locationLng)}",
                                        fontSize = 11.sp,
                                        color = CarvoSuccessGreen,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }

                    2 -> {
                        // ADIM 2: CANLI KAMERA & GALERİDEN ÇOKLU SEÇİM
                        Text(
                            text = "2. Adım: Canlı Kamera & Galeri Fotoğrafları",
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp,
                            color = CarvoNavyPrimary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Gerçek araç fotoğrafı eklemek için cihaz kamerasını kullanın veya galerinizden çoklu seçim yapın. Kamera ile çekimde konum otomatik kaydedilir.",
                            fontSize = 12.sp,
                            color = CarvoTextSecondary
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        // Kamera & Galeri Butonları
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = {
                                    val camGranted = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.CAMERA
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (camGranted) {
                                        launchCameraNow()
                                    } else {
                                        cameraAndLocationLauncher.launch(
                                            arrayOf(
                                                Manifest.permission.CAMERA,
                                                Manifest.permission.ACCESS_FINE_LOCATION
                                            )
                                        )
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = CarvoGoldAccent),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Icon(Icons.Default.PhotoCamera, contentDescription = null, tint = CarvoNavyDark, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Kamera ile Çek", color = CarvoNavyDark, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }

                            OutlinedButton(
                                onClick = {
                                    galleryLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.2.dp, CarvoNavyPrimary),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Icon(Icons.Default.PhotoLibrary, contentDescription = null, tint = CarvoNavyPrimary, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Galeriden Seç", color = CarvoNavyPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }

                        if (locationLat != null && locationLng != null) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color(0xFFE8F5E9),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.LocationOn, contentDescription = null, tint = CarvoSuccessGreen, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Fotoğraf Konumu Kayıtlı: $locationDistrict, $locationCity (${String.format(Locale.US, "%.4f", locationLat)}, ${String.format(Locale.US, "%.4f", locationLng)})",
                                        fontSize = 11.sp,
                                        color = Color(0xFF2E7D32)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        if (photos.isEmpty()) {
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(210.dp),
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = CarvoCardSurface),
                                border = BorderStroke(1.dp, CarvoBorder)
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxSize(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AddAPhoto,
                                        contentDescription = null,
                                        tint = CarvoNavyLight,
                                        modifier = Modifier.size(48.dp)
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text = "Henüz araç fotoğrafı eklenmedi",
                                        fontWeight = FontWeight.Bold,
                                        color = CarvoNavyPrimary,
                                        fontSize = 14.sp
                                    )
                                    Text(
                                        text = "Yukarıdaki butonlardan canlı çekim yapın veya galeriden seçin.",
                                        fontSize = 11.sp,
                                        color = CarvoTextSecondary
                                    )
                                }
                            }
                        } else {
                            // Seçilen Kapak Önizlemesi
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(200.dp),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Box(modifier = Modifier.fillMaxSize()) {
                                    val coverIdx = selectedCoverIndex.coerceIn(0, photos.lastIndex)
                                    AsyncImage(
                                        model = photos[coverIdx],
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

                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "Eklenen Fotoğraflar (${photos.size}) • Kapak için üzerine dokunun",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp,
                                color = CarvoNavyPrimary
                            )
                            Spacer(modifier = Modifier.height(8.dp))

                            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                itemsIndexed(photos) { index, photoUri ->
                                    val isCover = index == selectedCoverIndex
                                    Box(
                                        modifier = Modifier
                                            .size(88.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .border(
                                                width = if (isCover) 3.dp else 1.dp,
                                                color = if (isCover) CarvoGoldAccent else CarvoBorder,
                                                shape = RoundedCornerShape(10.dp)
                                            )
                                            .clickable { selectedCoverIndex = index }
                                    ) {
                                        AsyncImage(
                                            model = photoUri,
                                            contentDescription = "Foto $index",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                        IconButton(
                                            onClick = {
                                                photos.removeAt(index)
                                                if (selectedCoverIndex >= photos.size) {
                                                    selectedCoverIndex = maxOf(0, photos.lastIndex)
                                                }
                                            },
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .size(22.dp)
                                                .background(Color.Black.copy(alpha = 0.65f), CircleShape)
                                        ) {
                                            Icon(Icons.Default.Close, contentDescription = "Sil", tint = Color.White, modifier = Modifier.size(13.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }

                    3 -> {
                        // ADIM 3: FİYAT, MALİYET/MASRAF, 13 PARÇA EKSPERTİZ & MEKANİK
                        Text(
                            text = "3. Adım: Finansal & 13 Parça Ekspertiz Detayları",
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp,
                            color = CarvoNavyPrimary
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = CarvoCardSurface)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Fiyatlandırma ve Stok Bilgisi", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = CarvoNavyPrimary)

                                FormTextField(
                                    value = price,
                                    onValueChange = { price = it },
                                    label = "Hedef Satış Fiyatı (₺)",
                                    keyboardType = KeyboardType.Number
                                )

                                if (isAdmin) {
                                    FormTextField(
                                        value = costPrice,
                                        onValueChange = { costPrice = it },
                                        label = "Alış Maliyeti (₺) — Sadece Patron Görür",
                                        keyboardType = KeyboardType.Number
                                    )

                                    // Başlangıç Hazırlık / Bakım Giderleri Ekleme
                                    Text("Hazırlık & Bakım Gider Kalemleri", fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = CarvoNavyPrimary)
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        val categories = listOf("EKSPERTIZ", "MEKANIK_BAKIM", "KUAFOR", "LASTIK_PARCA", "NOTER_DIGER")
                                        var catMenu by remember { mutableStateOf(false) }
                                        Box {
                                            OutlinedButton(onClick = { catMenu = true }, shape = RoundedCornerShape(8.dp)) {
                                                Text(newExpCategory.take(8), fontSize = 10.sp)
                                            }
                                            DropdownMenu(expanded = catMenu, onDismissRequest = { catMenu = false }) {
                                                categories.forEach { cat ->
                                                    DropdownMenuItem(text = { Text(cat, fontSize = 12.sp) }, onClick = { newExpCategory = cat; catMenu = false })
                                                }
                                            }
                                        }

                                        OutlinedTextField(
                                            value = newExpAmount,
                                            onValueChange = { newExpAmount = it },
                                            label = { Text("Tutar ₺", fontSize = 10.sp) },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            singleLine = true,
                                            modifier = Modifier.weight(1f)
                                        )

                                        IconButton(
                                            onClick = {
                                                val amt = newExpAmount.toDoubleOrNull()
                                                if (amt != null && amt > 0) {
                                                    initialExpenses.add(
                                                        CreateExpenseRequest(
                                                            category = newExpCategory,
                                                            amount = amt,
                                                            description = newExpDesc.ifBlank { newExpCategory }
                                                        )
                                                    )
                                                    newExpAmount = ""
                                                    newExpDesc = ""
                                                } else {
                                                    Toast.makeText(context, "Geçerli tutar giriniz", Toast.LENGTH_SHORT).show()
                                                }
                                            },
                                            modifier = Modifier
                                                .size(40.dp)
                                                .background(CarvoGoldAccent, CircleShape)
                                        ) {
                                            Icon(Icons.Default.Add, contentDescription = "Gider Ekle", tint = CarvoNavyDark)
                                        }
                                    }

                                    OutlinedTextField(
                                        value = newExpDesc,
                                        onValueChange = { newExpDesc = it },
                                        label = { Text("Masraf Açıklaması (Opsiyonel)", fontSize = 11.sp) },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )

                                    initialExpenses.forEachIndexed { idx, exp ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(CarvoBackground, RoundedCornerShape(8.dp))
                                                .padding(horizontal = 10.dp, vertical = 6.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text("${exp.category}: ${formatter.format(exp.amount)} ₺", fontSize = 12.sp, color = CarvoNavyPrimary)
                                            Icon(
                                                imageVector = Icons.Default.DeleteOutline,
                                                contentDescription = "Kaldır",
                                                tint = CarvoWarningOrange,
                                                modifier = Modifier
                                                    .size(18.dp)
                                                    .clickable { initialExpenses.removeAt(idx) }
                                            )
                                        }
                                    }

                                    // Canlı Maliyet & Kâr Özeti
                                    val cPrice = costPrice.toDoubleOrNull() ?: 0.0
                                    val expTotal = initialExpenses.sumOf { it.amount }
                                    val totalCost = cPrice + expTotal
                                    val sPrice = price.toDoubleOrNull() ?: 0.0
                                    val estProfit = sPrice - totalCost

                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (estProfit >= 0) Color(0xFFE8F5E9) else Color(0xFFFFEBEE),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(10.dp)) {
                                            Text(
                                                text = "Alış (${formatter.format(cPrice)} ₺) + Masraflar (${formatter.format(expTotal)} ₺) = Toplam Maliyet: ${formatter.format(totalCost)} ₺",
                                                fontSize = 11.sp,
                                                color = CarvoNavyPrimary
                                            )
                                            Text(
                                                text = "Tahmini Net Kâr: ${formatter.format(estProfit)} ₺",
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (estProfit >= 0) Color(0xFF2E7D32) else Color(0xFFC62828)
                                            )
                                        }
                                    }

                                    Text("Başlangıç Stok Statüsü", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = CarvoNavyPrimary)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        FilterChip(
                                            selected = initialStatus == "ACTIVE",
                                            onClick = { initialStatus = "ACTIVE" },
                                            label = { Text("Doğrudan Satışta") }
                                        )
                                        FilterChip(
                                            selected = initialStatus == "PREPARATION",
                                            onClick = { initialStatus = "PREPARATION" },
                                            label = { Text("Hazırlıkta") }
                                        )
                                    }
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
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // 13 PARÇALI BOYA / DEĞİŞEN EKSPERTİZ ŞEMASI
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = CarvoCardSurface)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "13 Parçalı Boya / Değişen Şeması",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = CarvoNavyPrimary
                                    )
                                    TextButton(onClick = {
                                        CARVO_EXPERTISE_PARTS.forEach { expertiseMap[it] = PanelCondition.ORIJINAL }
                                    }) {
                                        Text("Tümü Orijinal", fontSize = 11.sp, color = CarvoGoldAccent)
                                    }
                                }
                                Text(
                                    text = "Değiştirmek için parçanın üzerine dokunun (Orijinal → Lokal → Boyalı → Değişen)",
                                    fontSize = 11.sp,
                                    color = CarvoTextSecondary
                                )
                                Spacer(modifier = Modifier.height(10.dp))

                                CARVO_EXPERTISE_PARTS.chunked(2).forEach { pair ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 3.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        pair.forEach { part ->
                                            val cond = expertiseMap[part] ?: PanelCondition.ORIJINAL
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = cond.bgColor,
                                                border = BorderStroke(1.dp, cond.textColor.copy(alpha = 0.4f)),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clickable { expertiseMap[part] = cond.next() }
                                            ) {
                                                Column(modifier = Modifier.padding(8.dp)) {
                                                    Text(part, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = CarvoNavyPrimary, maxLines = 1)
                                                    Text(cond.label, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = cond.textColor)
                                                }
                                            }
                                        }
                                        if (pair.size == 1) {
                                            Spacer(modifier = Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // MOTOR/MEKANİK, TRAMER & MUAYENE
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = CarvoCardSurface)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text("Motor, Mekanik, Tramer & Muayene", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = CarvoNavyPrimary)
                                Spacer(modifier = Modifier.height(8.dp))

                                FormDropdownSelector(
                                    label = "Motor / Mekanik Durumu",
                                    options = listOf(
                                        "Kusursuz (%95+)",
                                        "İyi (%85-94)",
                                        "Bakım Gerekli (%70-84)",
                                        "İşlemli / Ağır Bakım"
                                    ),
                                    selected = engineMechanicStatus,
                                    onSelect = { engineMechanicStatus = it }
                                )

                                FormTextField(
                                    value = mechanicNotes,
                                    onValueChange = { mechanicNotes = it },
                                    label = "Mekanik / Ekspertiz Notu",
                                    placeholder = "Örn: Lastikler yeni, ağır bakım 30.000 km'de yapıldı"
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
                                        label = "Muayene Tarihi",
                                        placeholder = "YYYY-AA-GG",
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }

                    4 -> {
                        // ADIM 4: ÖNİZLEME & ONAY
                        Text(
                            text = "4. Adım: İlan Özeti ve Yayın Onayı",
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp,
                            color = CarvoNavyPrimary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (isAdmin)
                                "Yönetici hesabıyla girdiğiniz ilan seçtiğiniz statüde ($initialStatus) doğrudan sisteme kaydedilecektir."
                            else
                                "Satış danışmanı rolünde girilen ilanlar Patron (Yönetici) onayına sunulacaktır.",
                            fontSize = 12.sp,
                            color = CarvoTextSecondary
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        val reqPreview = buildRequest()

                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = CarvoCardSurface)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                if (photos.isNotEmpty()) {
                                    AsyncImage(
                                        model = photos[selectedCoverIndex.coerceIn(0, photos.lastIndex)],
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(160.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                }

                                Text(
                                    text = "${reqPreview.brand} ${reqPreview.seriesModel}",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = CarvoNavyPrimary
                                )
                                Text(
                                    text = "Plaka: ${reqPreview.plate} • Fotoğraf: ${photos.size} adet",
                                    fontSize = 12.sp,
                                    color = CarvoTextSecondary
                                )
                                HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = CarvoBorder)

                                SummaryRow("Konum", "${reqPreview.locationDistrict}, ${reqPreview.locationCity}")
                                SummaryRow("Model / KM", "${reqPreview.year} • ${reqPreview.km} km")
                                SummaryRow("Motor & Yakıt", "$enginePowerHp HP • $fuelType • $transmission")
                                SummaryRow("Hedef Satış Fiyatı", "${formatter.format(reqPreview.price)} ₺")
                                if (isAdmin && reqPreview.costPrice != null) {
                                    val totalExp = initialExpenses.sumOf { it.amount }
                                    SummaryRow("Toplam Maliyet", "${formatter.format(reqPreview.costPrice + totalExp)} ₺")
                                }
                                SummaryRow("13 Parça Ekspertiz", reqPreview.damageStatus ?: "Hatasız")
                                SummaryRow("Motor/Mekanik", engineMechanicStatus)
                                SummaryRow("Tramer Kaydı", "${formatter.format(reqPreview.tramerAmount ?: 0.0)} ₺")
                                SummaryRow("Aktif Sunucu", serverUrl)
                            }
                        }
                    }
                }
            }

            // ALT GEÇİŞ BUTONLARI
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
                            onClick = { submitListing() },
                            enabled = !isSubmitting,
                            colors = ButtonDefaults.buttonColors(containerColor = CarvoNavyPrimary),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            if (isSubmitting) {
                                CircularProgressIndicator(color = CarvoGoldAccent, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Yükleniyor...", color = CarvoCardSurface)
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
            val steps = listOf("1. Araç & GPS", "2. Fotoğraf", "3. Ekspertiz", "4. Onay")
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
        Text(text = label, color = CarvoTextSecondary, fontSize = 12.sp)
        Text(text = value, color = CarvoNavyPrimary, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
    }
}
