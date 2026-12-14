package com.example.carvo.ui.screens.consultant

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.MediaController
import android.widget.Toast
import android.widget.VideoView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.viewinterop.AndroidView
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.carvo.data.api.RetrofitClient
import com.example.carvo.data.local.DraftListingManager
import com.example.carvo.data.model.ConsultantCreateVehicleRequest
import com.example.carvo.data.model.CreateVehicleRequest
import com.example.carvo.data.util.LocationHelper
import com.example.carvo.data.util.PhotoHelper
import com.example.carvo.ui.components.CarvoExoVideoPlayer
import com.example.carvo.ui.components.ExpertisePartsEditor
import com.example.carvo.ui.components.buildDamageSummaryFromExpertise
import com.example.carvo.ui.components.defaultExpertiseMap
import com.example.carvo.ui.components.serializeExpertiseMap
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
    onNavigateBack: () -> Unit,
    onNavigateToVehicleDetail: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val currentUser by viewModel.currentUser.collectAsState()
    val isAdmin = currentUser?.role.equals("ADMIN", ignoreCase = true) == true

    var currentStep by remember { mutableStateOf(1) } // 1: Araç Bilgileri, 2: Fotoğraf & Konum, 3: Onay Özeti

    // Adım 1: Temel Araç Bilgileri
    var plate by remember { mutableStateOf("") }
    var brand by remember { mutableStateOf("") }
    var seriesModel by remember { mutableStateOf("") }
    var year by remember { mutableStateOf("2023") }
    var km by remember { mutableStateOf("28000") }
    var fuelType by remember { mutableStateOf("Benzin") }
    var transmission by remember { mutableStateOf("Otomatik") }
    var bodyType by remember { mutableStateOf("SUV") }
    var color by remember { mutableStateOf("Beyaz") }
    var enginePowerHp by remember { mutableStateOf("150") }
    var engineCapacityCc by remember { mutableStateOf("1498") }
    var traction by remember { mutableStateOf("Önden Çekiş") }
    var price by remember { mutableStateOf("") }
    var acquisitionType by remember { mutableStateOf("OWN") }
    var damageStatus by remember { mutableStateOf("Hatasız / Boyasız") }
    var engineMechanicStatus by remember { mutableStateOf("Kusursuz (%95+)") }
    var expertiseMap by remember { mutableStateOf(defaultExpertiseMap()) }
    var tramerAmount by remember { mutableStateOf("0") }
    var inspectionValidUntil by remember { mutableStateOf("2027-06-15") }
    var mechanicNotes by remember { mutableStateOf("") }

    // Adım 2: Fotoğraflar & 2 Medya Akışı (CAMERA_LIVE | GALLERY_PICKER)
    val photos = remember { mutableStateListOf<String>() }
    var selectedCoverIndex by remember { mutableStateOf(0) }
    var mediaSource by remember { mutableStateOf<String?>(null) } // "CAMERA_LIVE" | "GALLERY_PICKER"
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    // 360° İç & Dış Video Turu
    var exteriorVideoUri by remember { mutableStateOf<String?>(null) }
    var interiorVideoUri by remember { mutableStateOf<String?>(null) }
    var pendingVideoUri by remember { mutableStateOf<Uri?>(null) }
    var pendingVideoTarget by remember { mutableStateOf("EXTERIOR") }
    var previewVideo by remember { mutableStateOf<Pair<String, String>?>(null) }

    // Araç Konumu (GPS) Alanları
    var locationCity by remember { mutableStateOf("") }
    var locationDistrict by remember { mutableStateOf("") }
    var locationAddress by remember { mutableStateOf("") }
    var locationLat by remember { mutableStateOf<Double?>(null) }
    var locationLng by remember { mutableStateOf<Double?>(null) }
    var isFetchingLocation by remember { mutableStateOf(false) }

    // Gönderim Durumu & Zorunlu Alan Doğrulaması
    var isSubmitting by remember { mutableStateOf(false) }
    var showStep1Errors by remember { mutableStateOf(false) }
    var showSuccessDialog by remember { mutableStateOf(false) }
    var successMessage by remember { mutableStateOf("İlanınız yönetici onayına gönderildi") }
    var createdVehicleId by remember { mutableStateOf<String?>(null) }

    // Plaka Sorgudan Otomatik Doldurma, Donanım Etiketleri ve İlan Taslakları
    var isLookingUpPlate by remember { mutableStateOf(false) }
    val selectedEquipmentTags = remember { mutableStateListOf<String>() }
    val equipmentOptions = remember {
        listOf(
            "Sunroof", "Deri Koltuk", "Geri Görüş Kamerası", "Apple CarPlay",
            "Kör Nokta Uyarı", "Şerit Takip", "Adaptive Cruise", "Isıtmalı Koltuk",
            "LED Far", "Navigasyon", "Anahtarsız Giriş", "360° Kamera"
        )
    }
    val draftManager = remember { DraftListingManager(context) }
    var savedDrafts by remember { mutableStateOf(draftManager.getDrafts()) }
    var showDraftsDialog by remember { mutableStateOf(false) }

    fun lookupAndAutofillByPlate() {
        val cleanPlate = plate.trim().uppercase()
        if (cleanPlate.length < 5) {
            Toast.makeText(context, "Otomatik doldurma için geçerli bir plaka girin.", Toast.LENGTH_SHORT).show()
            return
        }
        isLookingUpPlate = true
        scope.launch {
            try {
                val res = RetrofitClient.vehicleApi.lookupVehicle(plate = cleanPlate)
                isLookingUpPlate = false
                val d = res.data
                if (res.success && d != null) {
                    if (d.brand.isNotBlank()) brand = d.brand
                    if (d.seriesModel.isNotBlank()) seriesModel = d.seriesModel
                    if (d.year in 1950..2030) year = d.year.toString()
                    if (!d.color.isNullOrBlank()) color = d.color
                    if (!d.fuelType.isNullOrBlank()) fuelType = d.fuelType
                    if (!d.transmission.isNullOrBlank()) transmission = d.transmission
                    if (!d.damageStatus.isNullOrBlank()) damageStatus = d.damageStatus
                    tramerAmount = d.tramerTotalAmount.toLong().toString()
                    if (!d.inspectionValidUntil.isNullOrBlank()) inspectionValidUntil = d.inspectionValidUntil
                    d.lastInspectionKm?.filter { it.isDigit() }?.takeIf { it.isNotBlank() }?.let { km = it }
                    Toast.makeText(context, "Plaka sorgusundan araç bilgileri otomatik dolduruldu.", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(context, res.message ?: "Plaka için kayıt bulunamadı.", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                isLookingUpPlate = false
                Toast.makeText(context, e.localizedMessage ?: "Plaka sorgulanamadı", Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun saveCurrentAsDraft() {
        val draftReq = CreateVehicleRequest(
            plate = plate.trim().uppercase().ifBlank { "TASLAK" },
            vin = "",
            brand = brand.trim().ifBlank { "Belirtilmedi" },
            seriesModel = seriesModel.trim().ifBlank { "Model" },
            year = year.toIntOrNull() ?: 2023,
            km = km.toIntOrNull() ?: 0,
            fuelType = fuelType,
            transmission = transmission,
            bodyType = bodyType,
            color = color.trim().ifBlank { null },
            enginePowerHp = enginePowerHp.toIntOrNull(),
            engineCapacityCc = engineCapacityCc.toIntOrNull(),
            traction = traction,
            price = price.toDoubleOrNull() ?: 0.0,
            costPrice = null,
            acquisitionType = acquisitionType,
            damageStatus = damageStatus.trim().ifBlank { null },
            tramerAmount = tramerAmount.toDoubleOrNull() ?: 0.0,
            inspectionValidUntil = inspectionValidUntil.trim().ifBlank { null },
            coverImageUrl = null,
            imagesJson = null,
            locationCity = locationCity.trim().ifBlank { null },
            locationDistrict = locationDistrict.trim().ifBlank { null },
            locationAddress = locationAddress.trim().ifBlank { null }
        )
        savedDrafts = draftManager.saveDraft(draftReq, photos.toList(), null)
        Toast.makeText(context, "İlan taslaklara kaydedildi (${savedDrafts.size} taslak).", Toast.LENGTH_SHORT).show()
    }

    val isPlateInvalid = plate.trim().isBlank()
    val isBrandInvalid = brand.trim().isBlank()
    val isModelInvalid = seriesModel.trim().isBlank()
    val parsedYearVal = year.trim().toIntOrNull()
    val isYearInvalid = parsedYearVal == null || parsedYearVal !in 1950..2030
    val parsedPriceVal = price.trim().toDoubleOrNull()
    val isPriceInvalid = parsedPriceVal == null || parsedPriceVal <= 0.0

    fun validateStep1(showToast: Boolean = true): Boolean {
        val missing = mutableListOf<String>()
        if (isPlateInvalid) missing.add("Plaka")
        if (isBrandInvalid) missing.add("Marka")
        if (isModelInvalid) missing.add("Seri / Model")
        if (isYearInvalid) missing.add("Yıl")
        if (isPriceInvalid) missing.add("Satış Fiyatı")

        if (missing.isNotEmpty()) {
            showStep1Errors = true
            if (showToast) {
                Toast.makeText(
                    context,
                    "Zorunlu (*) alanları doldurun: ${missing.joinToString(", ")}",
                    Toast.LENGTH_LONG
                ).show()
            }
            return false
        }
        return true
    }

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

    // Kamera Başlatıcı — Her çekimde yeni fotoğraf ekler (2, 3, 4+ sınırsız); ilk çekimde GPS konumunu otomatik doldurur
    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri
        if (success && uri != null) {
            photos.add(uri.toString())
            if (photos.size == 1) selectedCoverIndex = 0
            mediaSource = "CAMERA_LIVE"
            if (photos.size == 1 && locationLat == null && LocationHelper.hasLocationPermission(context)) {
                Toast.makeText(context, "1. fotoğraf çekildi, konum otomatik alınıyor...", Toast.LENGTH_SHORT).show()
                fetchGpsLocation(silent = false)
            } else {
                Toast.makeText(
                    context,
                    "${photos.size}. fotoğraf kamera ile eklendi.",
                    Toast.LENGTH_SHORT
                ).show()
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

    // Galeri Seçici — Çoklu Fotoğraf Seçimi (20 adede kadar) + tekrar seçerek yeni fotoğraflar eklenebilir
    val galleryPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(20)
    ) { uris ->
        if (uris.isNotEmpty()) {
            var addedCount = 0
            uris.forEach { uri ->
                val uriStr = uri.toString()
                if (!photos.contains(uriStr)) {
                    photos.add(uriStr)
                    addedCount++
                }
            }
            if (photos.size == addedCount) selectedCoverIndex = 0
            mediaSource = "GALLERY_PICKER"
            Toast.makeText(
                context,
                "$addedCount fotoğraf eklendi (Toplam: ${photos.size}).",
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

    // 360° Video Seçiciler (Galeri + Kamera Video Kaydı)
    val exteriorVideoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            exteriorVideoUri = uri.toString()
            Toast.makeText(context, "360° Dış video turu eklendi", Toast.LENGTH_SHORT).show()
        }
    }

    val interiorVideoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            interiorVideoUri = uri.toString()
            Toast.makeText(context, "360° İç video turu eklendi", Toast.LENGTH_SHORT).show()
        }
    }

    val captureVideoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CaptureVideo()
    ) { success ->
        val uri = pendingVideoUri
        if (success && uri != null) {
            if (pendingVideoTarget == "INTERIOR") {
                interiorVideoUri = uri.toString()
                Toast.makeText(context, "360° İç video turu kaydedildi", Toast.LENGTH_SHORT).show()
            } else {
                exteriorVideoUri = uri.toString()
                Toast.makeText(context, "360° Dış video turu kaydedildi", Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun launchVideoCaptureNow(target: String) {
        try {
            pendingVideoTarget = target
            val (uri, _) = PhotoHelper.createTempCameraVideoUri(context, target.lowercase())
            pendingVideoUri = uri
            captureVideoLauncher.launch(uri)
        } catch (e: Exception) {
            Toast.makeText(context, "Video kamerası açılamadı: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
        }
    }

    val videoCameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            launchVideoCaptureNow(pendingVideoTarget)
        } else {
            Toast.makeText(context, "360° video kaydı için Kamera izni gereklidir.", Toast.LENGTH_SHORT).show()
        }
    }

    // 360° Video Önizleme Diyaloğu
    previewVideo?.let { (videoTitle, uriStr) ->
        AlertDialog(
            onDismissRequest = { previewVideo = null },
            containerColor = CarvoNavyDark,
            title = {
                Text(
                    text = videoTitle,
                    color = CarvoGoldAccent,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            },
            text = {
                CarvoExoVideoPlayer(
                    videoUrl = uriStr,
                    title = videoTitle,
                    isActive = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(240.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
            },
            confirmButton = {
                Button(
                    onClick = { previewVideo = null },
                    colors = ButtonDefaults.buttonColors(containerColor = CarvoGoldAccent)
                ) {
                    Text("Kapat", color = CarvoNavyDark, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    if (showDraftsDialog) {
        AlertDialog(
            onDismissRequest = { showDraftsDialog = false },
            containerColor = CarvoCardSurface,
            title = {
                Text(
                    text = "İlan Taslakları (${savedDrafts.size})",
                    color = CarvoNavyPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            },
            text = {
                if (savedDrafts.isEmpty()) {
                    Text(
                        text = "Henüz kaydedilmiş bir ilan taslağınız yok. Üst bardaki 'Taslak Kaydet' ikonuyla mevcut formu saklayabilirsiniz.",
                        color = CarvoTextSecondary,
                        fontSize = 13.sp
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        savedDrafts.forEach { draft ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = CarvoBackground,
                                border = BorderStroke(1.dp, CarvoBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${draft.request.year} ${draft.request.brand} ${draft.request.seriesModel}",
                                            color = CarvoNavyDark,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp
                                        )
                                        Text(
                                            text = "${draft.request.plate} • ${draft.savedAt}",
                                            color = CarvoTextSecondary,
                                            fontSize = 11.sp
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        TextButton(
                                            onClick = {
                                                plate = if (draft.request.plate == "TASLAK") "" else draft.request.plate
                                                brand = if (draft.request.brand == "Belirtilmedi") "" else draft.request.brand
                                                seriesModel = if (draft.request.seriesModel == "Model") "" else draft.request.seriesModel
                                                year = draft.request.year.toString()
                                                km = draft.request.km.toString()
                                                fuelType = draft.request.fuelType
                                                transmission = draft.request.transmission
                                                draft.request.bodyType?.let { bodyType = it }
                                                draft.request.color?.let { color = it }
                                                if (draft.request.price > 0) price = draft.request.price.toLong().toString()
                                                draft.request.damageStatus?.let { damageStatus = it }
                                                tramerAmount = (draft.request.tramerAmount ?: 0.0).toLong().toString()
                                                draft.request.locationCity?.let { locationCity = it }
                                                draft.request.locationDistrict?.let { locationDistrict = it }
                                                draft.request.locationAddress?.let { locationAddress = it }
                                                photos.clear()
                                                photos.addAll(draft.localPhotoUris)
                                                showDraftsDialog = false
                                                currentStep = 1
                                                Toast.makeText(context, "Taslak forma yüklendi.", Toast.LENGTH_SHORT).show()
                                            }
                                        ) {
                                            Text("Yükle", color = CarvoNavyPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                        }
                                        IconButton(
                                            onClick = { savedDrafts = draftManager.removeDraft(draft.id) },
                                            modifier = Modifier.size(30.dp)
                                        ) {
                                            Icon(Icons.Default.Delete, contentDescription = "Sil", tint = Color(0xFFC62828), modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showDraftsDialog = false }) {
                    Text("Kapat", color = CarvoNavyPrimary, fontWeight = FontWeight.Bold)
                }
            }
        )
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
                    text = if (isAdmin) "İlanınız Yayınlandı" else "İlanınız Yönetici Onayına Gönderildi",
                    color = CarvoNavyPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp
                )
            },
            text = {
                Text(
                    text = if (isAdmin) {
                        "$successMessage\n\nAraç kaydınız 'Satışta (ACTIVE)' statüsünde doğrudan portföye eklendi."
                    } else {
                        "$successMessage\n\nAraç kaydınız 'Yönetici Onayı Bekliyor' statüsünde portföyünüze eklendi ve Carvo yöneticilerine onay bildirimi iletildi."
                    },
                    color = CarvoTextSecondary,
                    fontSize = 13.sp
                )
            },
            confirmButton = {
                if (!createdVehicleId.isNullOrBlank()) {
                    Button(
                        onClick = {
                            val targetId = createdVehicleId!!
                            showSuccessDialog = false
                            onNavigateToVehicleDetail(targetId)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = CarvoNavyPrimary)
                    ) {
                        Text("İlanı Gör", color = CarvoGoldLight, fontWeight = FontWeight.Bold)
                    }
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = {
                        showSuccessDialog = false
                        onNavigateBack()
                    },
                    border = BorderStroke(1.dp, CarvoNavyPrimary)
                ) {
                    Text("Kapat", color = CarvoNavyPrimary, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    fun submitListing() {
        if (!validateStep1(showToast = true)) {
            currentStep = 1
            return
        }
        if (photos.size < 2) {
            Toast.makeText(
                context,
                "İlan yayınlamak için en az 2 araç fotoğrafı eklemelisiniz (${photos.size}/2).",
                Toast.LENGTH_LONG
            ).show()
            currentStep = 2
            return
        }
        val parsedPrice = price.trim().toDouble()
        val parsedYear = year.trim().toInt()

        val resolvedCity = locationCity.trim().ifBlank { "İstanbul" }
        val resolvedDistrict = locationDistrict.trim().ifBlank { "Maslak" }
        val resolvedAddress = locationAddress.trim().ifBlank { "$resolvedDistrict, $resolvedCity" }

        val request = ConsultantCreateVehicleRequest(
            plate = plate.trim().uppercase(),
            vin = null,
            brand = brand.trim(),
            seriesModel = seriesModel.trim(),
            year = parsedYear,
            km = km.toIntOrNull() ?: 0,
            fuelType = fuelType,
            transmission = transmission,
            bodyType = bodyType,
            color = color.trim().ifBlank { null },
            enginePowerHp = enginePowerHp.toIntOrNull(),
            engineCapacityCc = engineCapacityCc.toIntOrNull(),
            traction = traction,
            price = parsedPrice,
            acquisitionType = acquisitionType,
            damageStatus = damageStatus.trim().ifBlank { buildDamageSummaryFromExpertise(expertiseMap) },
            expertiseJson = serializeExpertiseMap(expertiseMap),
            engineMechanicStatus = engineMechanicStatus,
            mechanicNotes = buildString {
                if (selectedEquipmentTags.isNotEmpty()) {
                    append("Donanımlar: ${selectedEquipmentTags.joinToString(", ")}")
                }
                val cleanNote = mechanicNotes.trim()
                if (cleanNote.isNotEmpty()) {
                    if (isNotEmpty()) append("\n")
                    append(cleanNote)
                }
            }.ifBlank { null },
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
            selectedCoverIndex = selectedCoverIndex,
            exteriorVideoUri = exteriorVideoUri,
            interiorVideoUri = interiorVideoUri
        ) { success, msg, newId ->
            isSubmitting = false
            if (success) {
                viewModel.fetchVehicles()
                successMessage = msg
                createdVehicleId = newId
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
                    Text(
                        text = "Akıllı İlan Girişi",
                        color = CarvoCardSurface,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Geri", tint = CarvoCardSurface)
                    }
                },
                actions = {
                    IconButton(onClick = { saveCurrentAsDraft() }) {
                        Icon(Icons.Default.Save, contentDescription = "Taslak Kaydet", tint = CarvoGoldAccent)
                    }
                    TextButton(onClick = { showDraftsDialog = true }) {
                        Text(
                            text = "Taslaklar (${savedDrafts.size})",
                            color = CarvoGoldLight,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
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
            // Adım Göstergesi (Zorunlu * alanlar dolmadan 2. veya 3. adıma geçiş engellenir)
            StepIndicatorBar(
                currentStep = currentStep,
                isAdmin = isAdmin,
                onSelectStep = { targetStep ->
                    if (targetStep > 1 && !validateStep1(showToast = true)) {
                        currentStep = 1
                    } else {
                        currentStep = targetStep
                    }
                }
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

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedTextField(
                                        value = plate,
                                        onValueChange = { plate = it.uppercase() },
                                        label = { Text("Plaka *") },
                                        placeholder = { Text("34 CRV 2026") },
                                        isError = showStep1Errors && isPlateInvalid,
                                        supportingText = if (showStep1Errors && isPlateInvalid) {
                                            { Text("Plaka zorunludur", fontSize = 10.sp) }
                                        } else null,
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Button(
                                        onClick = { lookupAndAutofillByPlate() },
                                        enabled = !isLookingUpPlate,
                                        colors = ButtonDefaults.buttonColors(containerColor = CarvoNavyPrimary),
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp),
                                        modifier = Modifier.height(54.dp)
                                    ) {
                                        if (isLookingUpPlate) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(16.dp),
                                                strokeWidth = 2.dp,
                                                color = CarvoGoldAccent
                                            )
                                        } else {
                                            Icon(Icons.Default.Search, contentDescription = null, tint = CarvoGoldAccent, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Doldur", color = CarvoGoldLight, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = brand,
                                        onValueChange = { brand = it },
                                        label = { Text("Marka *") },
                                        placeholder = { Text("BMW") },
                                        isError = showStep1Errors && isBrandInvalid,
                                        supportingText = if (showStep1Errors && isBrandInvalid) {
                                            { Text("Marka zorunludur", fontSize = 10.sp) }
                                        } else null,
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = seriesModel,
                                        onValueChange = { seriesModel = it },
                                        label = { Text("Seri / Model *") },
                                        placeholder = { Text("320i M Sport") },
                                        isError = showStep1Errors && isModelInvalid,
                                        supportingText = if (showStep1Errors && isModelInvalid) {
                                            { Text("Model zorunludur", fontSize = 10.sp) }
                                        } else null,
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = year,
                                        onValueChange = { year = it.filter { ch -> ch.isDigit() }.take(4) },
                                        label = { Text("Yıl *") },
                                        isError = showStep1Errors && isYearInvalid,
                                        supportingText = if (showStep1Errors && isYearInvalid) {
                                            { Text("Geçerli yıl girin", fontSize = 10.sp) }
                                        } else null,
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
                                    isError = showStep1Errors && isPriceInvalid,
                                    supportingText = if (showStep1Errors && isPriceInvalid) {
                                        { Text("Geçerli bir satış fiyatı girin", fontSize = 10.sp) }
                                    } else null,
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
                                        value = enginePowerHp,
                                        onValueChange = { enginePowerHp = it.filter { ch -> ch.isDigit() }.take(4) },
                                        label = { Text("Motor Gücü (HP)") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = engineCapacityCc,
                                        onValueChange = { engineCapacityCc = it.filter { ch -> ch.isDigit() }.take(5) },
                                        label = { Text("Motor Hacmi (cc)") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                // Çekiş Sistemi
                                ChipSelectorRow(
                                    title = "Çekiş Sistemi",
                                    options = listOf("Önden Çekiş", "Arkadan İtiş", "4x4 / AWD"),
                                    selected = traction,
                                    onSelect = { traction = it }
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

                                // Motor & Mekanik Durumu
                                ChipSelectorRow(
                                    title = "Motor & Mekanik Durumu",
                                    options = listOf("Kusursuz (%95+)", "İyi (%85-94)", "Orta (%75-84)", "Bakım Gerekli"),
                                    selected = engineMechanicStatus,
                                    onSelect = { engineMechanicStatus = it }
                                )

                                OutlinedTextField(
                                    value = damageStatus,
                                    onValueChange = { damageStatus = it },
                                    label = { Text("Hasar / Ekspertiz Özeti") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )

                                // 13 Parça Ekspertiz (Kaporta & Boya / Değişen — Açık Görünüm)
                                ExpertisePartsEditor(
                                    expertiseMap = expertiseMap,
                                    onChangePart = { part, nextStatus ->
                                        val updated = expertiseMap.toMutableMap().apply { put(part, nextStatus) }
                                        expertiseMap = updated
                                        damageStatus = buildDamageSummaryFromExpertise(updated)
                                    },
                                    onResetAllOriginal = {
                                        val reset = defaultExpertiseMap()
                                        expertiseMap = reset
                                        damageStatus = "Hatasız / Boyasız"
                                    },
                                    initiallyExpanded = true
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

                                // Donanım Etiketleri (Çoklu Seçilebilir Çipler)
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = "Donanım Etiketleri (${selectedEquipmentTags.size} seçili)",
                                        color = CarvoNavyPrimary,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.5.sp
                                    )
                                    equipmentOptions.chunked(3).forEach { rowTags ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            rowTags.forEach { tag ->
                                                val isChosen = selectedEquipmentTags.contains(tag)
                                                FilterChip(
                                                    selected = isChosen,
                                                    onClick = {
                                                        if (isChosen) selectedEquipmentTags.remove(tag)
                                                        else selectedEquipmentTags.add(tag)
                                                    },
                                                    label = {
                                                        Text(
                                                            text = tag,
                                                            fontSize = 10.5.sp,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    },
                                                    colors = FilterChipDefaults.filterChipColors(
                                                        selectedContainerColor = CarvoNavyPrimary,
                                                        selectedLabelColor = CarvoGoldLight
                                                    ),
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }
                                        }
                                    }
                                }

                                OutlinedTextField(
                                    value = mechanicNotes,
                                    onValueChange = { mechanicNotes = it },
                                    label = { Text("İlan Açıklaması (Boş bırakılırsa AI oluşturur)") },
                                    placeholder = {
                                        Text(
                                            "Boş bırakırsanız Carvo AI bu araca özel profesyonel bir ilan açıklaması oluşturur...",
                                            fontSize = 12.sp
                                        )
                                    },
                                    minLines = 2,
                                    maxLines = 4,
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
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Fotoğraf Ekleme (En az 2 görsel)",
                                        color = CarvoNavyPrimary,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (photos.size >= 2) Color(0xFFDCFCE7) else Color(0xFFFFF3E0)
                                    ) {
                                        Text(
                                            text = if (photos.size >= 2) "${photos.size} Fotoğraf ✓" else "${photos.size} / Min. 2",
                                            color = if (photos.size >= 2) Color(0xFF166534) else Color(0xFFE65100),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "En az 2 fotoğraf zorunludur; dilediğiniz kadar (2, 3, 5, 20+) fotoğrafı hem kamera ile art arda çekerek hem galeriden çoklu seçerek ekleyebilirsiniz.",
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
                                        Text(
                                            text = if (photos.isEmpty()) "Kamera ile Çek" else "Kamera (+1 Çek)",
                                            color = CarvoCardSurface,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
                                        )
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
                                        Text(
                                            text = if (photos.isEmpty()) "Galeriden Seç" else "Galeriden Ekle",
                                            color = CarvoNavyPrimary,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
                                        )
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
                                            item {
                                                Box(
                                                    modifier = Modifier
                                                        .size(100.dp)
                                                        .clip(RoundedCornerShape(12.dp))
                                                        .border(
                                                            width = 1.5.dp,
                                                            color = CarvoGoldAccent.copy(alpha = 0.7f),
                                                            shape = RoundedCornerShape(12.dp)
                                                        )
                                                        .background(CarvoBackground)
                                                        .clickable {
                                                            mediaSource = "GALLERY_PICKER"
                                                            galleryPickerLauncher.launch(
                                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                            )
                                                        },
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Column(
                                                        horizontalAlignment = Alignment.CenterHorizontally,
                                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.AddPhotoAlternate,
                                                            contentDescription = "Fotoğraf Ekle",
                                                            tint = CarvoNavyPrimary,
                                                            modifier = Modifier.size(26.dp)
                                                        )
                                                        Text(
                                                            text = "Fotoğraf Ekle",
                                                            color = CarvoNavyPrimary,
                                                            fontSize = 10.sp,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                            }
                        }

                        // 360° İÇ & DIŞ VİDEO TURU KARTI
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = CarvoCardSurface,
                            border = BorderStroke(1.2.dp, CarvoGoldAccent.copy(alpha = 0.7f))
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Surface(
                                        shape = RoundedCornerShape(9.dp),
                                        color = CarvoNavyPrimary,
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Default.Videocam,
                                                contentDescription = null,
                                                tint = CarvoGoldAccent,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = "360° İç & Dış Video Turu",
                                            color = CarvoNavyPrimary,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp
                                        )
                                        Text(
                                            text = "Müşterilerin aracı detaylı incelemesi için 360° dış ve kabin içi tur videosu ekleyin (maks. 55 MB).",
                                            color = CarvoTextSecondary,
                                            fontSize = 11.5.sp
                                        )
                                    }
                                }

                                HorizontalDivider(color = CarvoDivider)

                                // 1. 360° DIŞ VİDEO TURU
                                Tour360VideoPickerSlot(
                                    title = "360° Dış Video Turu",
                                    subtitle = "Araç etrafında tam tur yürüyüş videosu",
                                    selectedUri = exteriorVideoUri,
                                    selectedLabel = exteriorVideoUri?.let { PhotoHelper.getVideoLabel(context, it) },
                                    onRecordVideo = {
                                        val hasCam = ContextCompat.checkSelfPermission(
                                            context,
                                            Manifest.permission.CAMERA
                                        ) == PackageManager.PERMISSION_GRANTED
                                        if (hasCam) {
                                            launchVideoCaptureNow("EXTERIOR")
                                        } else {
                                            pendingVideoTarget = "EXTERIOR"
                                            videoCameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                        }
                                    },
                                    onPickFromGallery = { exteriorVideoPicker.launch("video/*") },
                                    onPreview = {
                                        exteriorVideoUri?.let { previewVideo = "360° Dış Video Turu" to it }
                                    },
                                    onRemove = { exteriorVideoUri = null }
                                )

                                HorizontalDivider(color = CarvoDivider)

                                // 2. 360° İÇ VİDEO TURU
                                Tour360VideoPickerSlot(
                                    title = "360° İç Video Turu",
                                    subtitle = "Kokpit, ön-arka koltuklar ve bagaj 360° videosu",
                                    selectedUri = interiorVideoUri,
                                    selectedLabel = interiorVideoUri?.let { PhotoHelper.getVideoLabel(context, it) },
                                    onRecordVideo = {
                                        val hasCam = ContextCompat.checkSelfPermission(
                                            context,
                                            Manifest.permission.CAMERA
                                        ) == PackageManager.PERMISSION_GRANTED
                                        if (hasCam) {
                                            launchVideoCaptureNow("INTERIOR")
                                        } else {
                                            pendingVideoTarget = "INTERIOR"
                                            videoCameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                        }
                                    },
                                    onPickFromGallery = { interiorVideoPicker.launch("video/*") },
                                    onPreview = {
                                        interiorVideoUri?.let { previewVideo = "360° İç Video Turu" to it }
                                    },
                                    onRemove = { interiorVideoUri = null }
                                )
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
                        // ADIM 3: YAYIN / ONAY ÖZETİ
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (isAdmin) Color(0xFFE8F5E9) else Color(0xFFFFF8E1),
                            border = BorderStroke(
                                1.dp,
                                (if (isAdmin) CarvoSuccessGreen else CarvoPendingYellow).copy(alpha = 0.5f)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (isAdmin) Icons.Default.CheckCircle else Icons.Default.HourglassTop,
                                    contentDescription = null,
                                    tint = if (isAdmin) CarvoSuccessGreen else CarvoPendingYellow,
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = if (isAdmin) "Doğrudan Yayına Alınır (ACTIVE)"
                                            else "Yönetici Onayı Bekliyor (PENDING_APPROVAL)",
                                        color = CarvoNavyPrimary,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    )
                                    Text(
                                        text = if (isAdmin)
                                            "İlanınız onay beklemeden doğrudan Carvo Showroom ve portföyde yayına alınacaktır."
                                        else
                                            "İlanınız gönderildiğinde Carvo yöneticilerine anlık onay bildirimi iletilecektir.",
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
                                SummaryInfoLine(
                                    "360° Dış Video Turu",
                                    if (exteriorVideoUri != null) "Eklendi ✓" else "Eklenmedi"
                                )
                                SummaryInfoLine(
                                    "360° İç Video Turu",
                                    if (interiorVideoUri != null) "Eklendi ✓" else "Eklenmedi"
                                )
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
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(0.85f)
                                .heightIn(min = 52.dp)
                        ) {
                            Text("Geri", color = CarvoNavyPrimary, fontWeight = FontWeight.Bold, fontSize = 13.5.sp, maxLines = 1)
                        }
                    }

                    if (currentStep < 3) {
                        Button(
                            onClick = {
                                if (currentStep == 1 && !validateStep1(showToast = true)) {
                                    return@Button
                                }
                                if (currentStep == 2 && photos.size < 2) {
                                    Toast.makeText(
                                        context,
                                        "Devam etmek için en az 2 araç fotoğrafı eklemelisiniz (${photos.size}/2).",
                                        Toast.LENGTH_LONG
                                    ).show()
                                    return@Button
                                }
                                currentStep++
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = CarvoNavyPrimary),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1.75f)
                                .heightIn(min = 52.dp)
                        ) {
                            Text("Devam Et", color = CarvoGoldLight, fontWeight = FontWeight.Bold, fontSize = 13.5.sp, maxLines = 1)
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(Icons.Default.ArrowForward, contentDescription = null, tint = CarvoGoldAccent, modifier = Modifier.size(18.dp))
                        }
                    } else {
                        Button(
                            onClick = { submitListing() },
                            enabled = !isSubmitting,
                            colors = ButtonDefaults.buttonColors(containerColor = CarvoGoldAccent),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1.85f)
                                .heightIn(min = 52.dp)
                        ) {
                            if (isSubmitting) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = CarvoNavyDark
                                )
                            } else {
                                Icon(Icons.Default.Send, contentDescription = null, tint = CarvoNavyDark, modifier = Modifier.size(17.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (isAdmin) "İlanı Yayınla" else "Yönetici Onayına Gönder",
                                    color = CarvoNavyDark,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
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
    isAdmin: Boolean = false,
    onSelectStep: (Int) -> Unit
) {
    val labels = listOf("1. Araç", "2. Medya & GPS", if (isAdmin) "3. Yayınla" else "3. Onaya Gönder")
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

@Composable
private fun Tour360VideoPickerSlot(
    title: String,
    subtitle: String,
    selectedUri: String?,
    selectedLabel: String?,
    onRecordVideo: () -> Unit,
    onPickFromGallery: () -> Unit,
    onPreview: () -> Unit,
    onRemove: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = CarvoNavyPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.5.sp
                )
                Text(
                    text = subtitle,
                    color = CarvoTextSecondary,
                    fontSize = 11.sp
                )
            }
            if (selectedUri != null) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0xFFE8F5E9)
                ) {
                    Text(
                        text = "Hazır",
                        color = CarvoSuccessGreen,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
        }

        if (selectedUri == null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onRecordVideo,
                    colors = ButtonDefaults.buttonColors(containerColor = CarvoNavyPrimary),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Videocam, contentDescription = null, tint = CarvoGoldAccent, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text("Video Çek", color = CarvoCardSurface, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = onPickFromGallery,
                    border = BorderStroke(1.2.dp, CarvoGoldAccent),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.VideoLibrary, contentDescription = null, tint = CarvoNavyPrimary, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text("Galeriden Seç", color = CarvoNavyPrimary, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                }
            }
        } else {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = CarvoBackground,
                border = BorderStroke(1.dp, CarvoGoldAccent.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayCircleFilled,
                        contentDescription = null,
                        tint = CarvoGoldAccent,
                        modifier = Modifier.size(26.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = selectedLabel ?: "360° Video Seçildi",
                        color = CarvoNavyPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f),
                        maxLines = 1
                    )
                    TextButton(
                        onClick = onPreview,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text("İzle", color = CarvoNavyPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                    IconButton(
                        onClick = onRemove,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = "Kaldır",
                            tint = Color(0xFFC62828),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}
