package com.example.carvo.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.carvo.data.api.NetworkConfig
import com.example.carvo.data.api.RetrofitClient
import com.example.carvo.data.model.UpdateConsultantVehicleRequest
import com.example.carvo.data.model.Vehicle
import com.example.carvo.data.model.VehicleDocumentItem
import com.example.carvo.data.model.VehicleTours360Response
import com.example.carvo.data.util.DocumentOpenHelper
import com.example.carvo.ui.components.ExpertisePartsEditor
import com.example.carvo.ui.components.MiniVehicleMapBox
import com.example.carvo.ui.components.VehicleHeroMediaGallery
import com.example.carvo.ui.components.VehicleMediaItem
import com.example.carvo.ui.components.VehicleMediaLightboxDialog
import com.example.carvo.ui.components.buildDamageSummaryFromExpertise
import com.example.carvo.ui.components.buildVehicleMediaItems
import com.example.carvo.ui.components.defaultExpertiseMap
import com.example.carvo.ui.components.parseExpertiseMapFromJson
import com.example.carvo.ui.components.resolveVehicleCoordinates
import com.example.carvo.ui.components.serializeExpertiseMap
import com.example.carvo.ui.theme.*
import com.example.carvo.ui.viewmodel.CarvoViewModel
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.launch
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
    onNavigateToPortfolio: () -> Unit = {},
    onNavigateToMessages: () -> Unit = {},
    onNavigateToDocuments: () -> Unit = {}
) {
    val context = LocalContext.current
    val vehicles by viewModel.vehicles.collectAsState()
    val currentUser by viewModel.currentUser.collectAsState()
    val consultants by viewModel.consultants.collectAsState()
    val favoriteIds by viewModel.favoriteIds.collectAsState()

    val role = currentUser?.role ?: "CUSTOMER"
    val isAdmin = role == "ADMIN"
    val isConsultant = role == "CONSULTANT"
    val isCustomer = role == "CUSTOMER"
    val isFavorite = favoriteIds.contains(vehicleId)
    val scope = rememberCoroutineScope()

    var showEditListingDialog by remember { mutableStateOf(false) }
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }
    var isDeletingListing by remember { mutableStateOf(false) }
    var isApprovingListing by remember { mutableStateOf(false) }
    var fetchedVehicle by remember(vehicleId) { mutableStateOf<Vehicle?>(null) }

    val vehicle = remember(vehicles, fetchedVehicle, vehicleId) {
        fetchedVehicle ?: vehicles.find { it.id == vehicleId }
    }

    LaunchedEffect(vehicleId) {
        if (vehicles.none { it.id == vehicleId }) {
            viewModel.fetchVehicles()
        }
        runCatching {
            val res = RetrofitClient.vehicleApi.getVehicleById(vehicleId)
            if (res.success && res.data != null) {
                fetchedVehicle = res.data
            }
        }
    }

    var tours360 by remember(vehicleId) { mutableStateOf<VehicleTours360Response?>(null) }
    var vehicleDocs by remember(vehicleId) { mutableStateOf<List<VehicleDocumentItem>>(emptyList()) }
    var openingDocId by remember { mutableStateOf<String?>(null) }
    var fullscreenMediaIndex by remember { mutableStateOf<Int?>(null) }

    LaunchedEffect(vehicleId) {
        runCatching {
            val res = RetrofitClient.operationsApi.getDocuments(vehicleId = vehicleId)
            if (res.success && res.data != null) {
                vehicleDocs = res.data.documents
            }
        }
    }

    LaunchedEffect(vehicleId) {
        runCatching {
            val res = RetrofitClient.customerApi.getVehicleTours(vehicleId)
            if (res.success && res.data != null) {
                tours360 = res.data
            }
        }
    }

    val mediaItems = remember(
        vehicle?.coverImageUrl,
        vehicle?.imagesJson,
        tours360?.exteriorVideoUrl,
        tours360?.interiorVideoUrl
    ) {
        buildVehicleMediaItems(
            coverImageUrl = vehicle?.coverImageUrl,
            imagesJson = vehicle?.imagesJson,
            exteriorVideoUrl = tours360?.exteriorVideoUrl,
            interiorVideoUrl = tours360?.interiorVideoUrl
        )
    }

    fullscreenMediaIndex?.let { startIndex ->
        VehicleMediaLightboxDialog(
            mediaItems = mediaItems,
            initialIndex = startIndex,
            vehicleTitle = vehicle?.let { "${it.brand} ${it.seriesModel}" } ?: "Araç Medya Galerisi",
            onDismiss = { fullscreenMediaIndex = null }
        )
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

    val (resolvedLat, resolvedLng) = remember(
        vehicle.latitude,
        vehicle.longitude,
        vehicle.locationLat,
        vehicle.locationLng,
        vehicle.locationCity,
        vehicle.locationDistrict
    ) {
        resolveVehicleCoordinates(
            lat = vehicle.resolvedLatitude,
            lng = vehicle.resolvedLongitude,
            city = vehicle.locationCity,
            district = vehicle.locationDistrict
        )
    }

    fun openDirections() {
        val label = Uri.encode("${vehicle.locationDistrict ?: "Maslak"}, ${vehicle.locationCity ?: "İstanbul"}")
        val uri = Uri.parse("geo:$resolvedLat,$resolvedLng?q=$resolvedLat,$resolvedLng($label)")
        val intent = Intent(Intent.ACTION_VIEW, uri)
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
            val webUri = Uri.parse("https://www.openstreetmap.org/?mlat=$resolvedLat&mlon=$resolvedLng#map=16/$resolvedLat/$resolvedLng")
            context.startActivity(Intent(Intent.ACTION_VIEW, webUri))
        }
    }

    if (showDeleteConfirmDialog) {
        AlertDialog(
            onDismissRequest = { if (!isDeletingListing) showDeleteConfirmDialog = false },
            containerColor = CarvoCardSurface,
            icon = {
                Icon(
                    imageVector = Icons.Default.DeleteForever,
                    contentDescription = null,
                    tint = Color(0xFFC62828),
                    modifier = Modifier.size(34.dp)
                )
            },
            title = {
                Text(
                    text = "İlanı Kalıcı Olarak Sil",
                    color = CarvoNavyPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            },
            text = {
                Text(
                    text = "${vehicle.brand} ${vehicle.seriesModel} (${vehicle.plate}) ilanını silmek istediğinize emin misiniz? Bu işlem geri alınamaz.",
                    color = CarvoTextSecondary,
                    fontSize = 13.sp
                )
            },
            confirmButton = {
                Button(
                    enabled = !isDeletingListing,
                    onClick = {
                        isDeletingListing = true
                        scope.launch {
                            try {
                                val res = RetrofitClient.consultantApi.deleteVehicle(vehicle.id)
                                isDeletingListing = false
                                if (res.success) {
                                    viewModel.fetchVehicles()
                                    showDeleteConfirmDialog = false
                                    showEditListingDialog = false
                                    Toast.makeText(context, res.message ?: "İlan silindi", Toast.LENGTH_SHORT).show()
                                    onNavigateBack()
                                } else {
                                    Toast.makeText(context, res.message ?: "İlan silinemedi", Toast.LENGTH_LONG).show()
                                }
                            } catch (e: Exception) {
                                isDeletingListing = false
                                Toast.makeText(context, e.localizedMessage ?: "Silme hatası", Toast.LENGTH_LONG).show()
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC62828))
                ) {
                    if (isDeletingListing) {
                        CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                    } else {
                        Text("Evet, Sil", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !isDeletingListing,
                    onClick = { showDeleteConfirmDialog = false }
                ) {
                    Text("Vazgeç", color = CarvoTextSecondary)
                }
            }
        )
    }

    if (showEditListingDialog && (isConsultant || isAdmin)) {
        var editPlate by remember(vehicle.id) { mutableStateOf(vehicle.plate) }
        var editBrand by remember(vehicle.id) { mutableStateOf(vehicle.brand) }
        var editModel by remember(vehicle.id) { mutableStateOf(vehicle.seriesModel) }
        var editYear by remember(vehicle.id) { mutableStateOf(vehicle.year.toString()) }
        var editKm by remember(vehicle.id) { mutableStateOf(vehicle.km.toString()) }
        var editPrice by remember(vehicle.id) { mutableStateOf(vehicle.price.toLong().toString()) }
        var editFuel by remember(vehicle.id) { mutableStateOf(vehicle.fuelType) }
        var editTransmission by remember(vehicle.id) { mutableStateOf(vehicle.transmission) }
        var editBodyType by remember(vehicle.id) { mutableStateOf(vehicle.bodyType ?: "") }
        var editColor by remember(vehicle.id) { mutableStateOf(vehicle.color ?: "") }
        var editEnginePowerHp by remember(vehicle.id) { mutableStateOf((vehicle.enginePowerHp ?: 150).toString()) }
        var editEngineCapacityCc by remember(vehicle.id) { mutableStateOf((vehicle.engineCapacityCc ?: 1498).toString()) }
        var editTraction by remember(vehicle.id) { mutableStateOf(vehicle.traction ?: "Önden Çekiş") }
        var editDamage by remember(vehicle.id) { mutableStateOf(vehicle.damageStatus ?: "Hatasız / Boyasız") }
        var editEngineMechanic by remember(vehicle.id) { mutableStateOf(vehicle.engineMechanicStatus ?: "Kusursuz (%95+)") }
        var editInspection by remember(vehicle.id) { mutableStateOf(vehicle.inspectionValidUntil ?: "2027-06-15") }
        var editExpertiseMap by remember(vehicle.id) { mutableStateOf(parseExpertiseMapFromJson(vehicle.expertiseJson)) }
        var editTramer by remember(vehicle.id) { mutableStateOf((vehicle.tramerAmount ?: 0.0).toLong().toString()) }
        var editCity by remember(vehicle.id) { mutableStateOf(vehicle.locationCity ?: "İstanbul") }
        var editDistrict by remember(vehicle.id) { mutableStateOf(vehicle.locationDistrict ?: "Maslak") }
        var editAddress by remember(vehicle.id) { mutableStateOf(vehicle.locationAddress ?: "") }
        var editNotes by remember(vehicle.id) { mutableStateOf(vehicle.mechanicNotes ?: "") }
        var editStatus by remember(vehicle.id) { mutableStateOf(vehicle.status) }
        var isSavingEdit by remember { mutableStateOf(false) }

        val statusOptions = listOf(
            "ACTIVE" to "Satışta",
            "RESERVED" to "Kaporalı",
            "PREPARATION" to "Hazırlıkta",
            "PENDING_APPROVAL" to "Onay Bekliyor",
            "SOLD" to "Satıldı"
        )

        AlertDialog(
            onDismissRequest = { if (!isSavingEdit) showEditListingDialog = false },
            containerColor = CarvoCardSurface,
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Edit, contentDescription = null, tint = CarvoGoldAccent, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("İlanı Düzenle", color = CarvoNavyPrimary, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                }
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 430.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = editBrand,
                            onValueChange = { editBrand = it },
                            label = { Text("Marka", fontSize = 11.sp) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = editModel,
                            onValueChange = { editModel = it },
                            label = { Text("Seri / Model", fontSize = 11.sp) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = editPlate,
                            onValueChange = { editPlate = it.uppercase() },
                            label = { Text("Plaka", fontSize = 11.sp) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = editPrice,
                            onValueChange = { editPrice = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Fiyat (TL)", fontSize = 11.sp) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = editYear,
                            onValueChange = { editYear = it.filter { ch -> ch.isDigit() }.take(4) },
                            label = { Text("Yıl", fontSize = 11.sp) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = editKm,
                            onValueChange = { editKm = it.filter { ch -> ch.isDigit() } },
                            label = { Text("KM", fontSize = 11.sp) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = editFuel,
                            onValueChange = { editFuel = it },
                            label = { Text("Yakıt", fontSize = 11.sp) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = editTransmission,
                            onValueChange = { editTransmission = it },
                            label = { Text("Vites", fontSize = 11.sp) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = editBodyType,
                            onValueChange = { editBodyType = it },
                            label = { Text("Kasa Tipi", fontSize = 11.sp) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = editColor,
                            onValueChange = { editColor = it },
                            label = { Text("Renk", fontSize = 11.sp) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = editEnginePowerHp,
                            onValueChange = { editEnginePowerHp = it.filter { ch -> ch.isDigit() }.take(4) },
                            label = { Text("Motor Gücü (HP)", fontSize = 11.sp) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = editEngineCapacityCc,
                            onValueChange = { editEngineCapacityCc = it.filter { ch -> ch.isDigit() }.take(5) },
                            label = { Text("Motor Hacmi (cc)", fontSize = 11.sp) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Text("Çekiş Sistemi", color = CarvoNavyPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("Önden Çekiş", "Arkadan İtiş", "4x4 / AWD").forEach { opt ->
                            val selected = editTraction == opt
                            FilterChip(
                                selected = selected,
                                onClick = { editTraction = opt },
                                label = { Text(opt, fontSize = 11.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = CarvoNavyPrimary,
                                    selectedLabelColor = CarvoGoldLight,
                                    containerColor = CarvoBackground,
                                    labelColor = CarvoNavyPrimary
                                )
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = editDamage,
                            onValueChange = { editDamage = it },
                            label = { Text("Hasar / Kaporta Özeti", fontSize = 11.sp) },
                            singleLine = true,
                            modifier = Modifier.weight(1.2f)
                        )
                        OutlinedTextField(
                            value = editTramer,
                            onValueChange = { editTramer = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Tramer (TL)", fontSize = 11.sp) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(0.8f)
                        )
                    }

                    Text("Motor & Mekanik Durumu", color = CarvoNavyPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("Kusursuz (%95+)", "İyi (%85-94)", "Orta (%75-84)", "Bakım Gerekli").forEach { opt ->
                            val selected = editEngineMechanic == opt
                            FilterChip(
                                selected = selected,
                                onClick = { editEngineMechanic = opt },
                                label = { Text(opt, fontSize = 11.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = CarvoNavyPrimary,
                                    selectedLabelColor = CarvoGoldLight,
                                    containerColor = CarvoBackground,
                                    labelColor = CarvoNavyPrimary
                                )
                            )
                        }
                    }

                    OutlinedTextField(
                        value = editInspection,
                        onValueChange = { editInspection = it },
                        label = { Text("TÜVTÜRK Muayene Bitiş (YYYY-AA-GG)", fontSize = 11.sp) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    ExpertisePartsEditor(
                        expertiseMap = editExpertiseMap,
                        onChangePart = { part, nextStatus ->
                            val updated = editExpertiseMap.toMutableMap().apply { put(part, nextStatus) }
                            editExpertiseMap = updated
                            editDamage = buildDamageSummaryFromExpertise(updated)
                        },
                        onResetAllOriginal = {
                            val reset = defaultExpertiseMap()
                            editExpertiseMap = reset
                            editDamage = "Hatasız / Boyasız"
                        },
                        initiallyExpanded = true
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = editCity,
                            onValueChange = { editCity = it },
                            label = { Text("İl", fontSize = 11.sp) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = editDistrict,
                            onValueChange = { editDistrict = it },
                            label = { Text("İlçe", fontSize = 11.sp) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedTextField(
                        value = editAddress,
                        onValueChange = { editAddress = it },
                        label = { Text("Açık Adres", fontSize = 11.sp) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = editNotes,
                        onValueChange = { editNotes = it },
                        label = { Text("Mekanik / İlan Notları", fontSize = 11.sp) },
                        minLines = 2,
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Araç Durumu Seçici (Satışta / Kaporalı / Hazırlıkta / Onay Bekliyor / Satıldı)
                    Text(
                        text = "Araç Durumu",
                        color = CarvoNavyPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        statusOptions.forEach { (code, label) ->
                            val selected = editStatus.equals(code, ignoreCase = true)
                            FilterChip(
                                selected = selected,
                                onClick = { editStatus = code },
                                label = {
                                    Text(
                                        text = label,
                                        fontSize = 11.5.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = CarvoNavyPrimary,
                                    selectedLabelColor = CarvoGoldLight,
                                    containerColor = CarvoBackground,
                                    labelColor = CarvoNavyPrimary
                                )
                            )
                        }
                    }

                    HorizontalDivider(color = CarvoDivider, modifier = Modifier.padding(vertical = 4.dp))

                    // İlanı Sil Aksiyonu
                    OutlinedButton(
                        onClick = { showDeleteConfirmDialog = true },
                        enabled = !isSavingEdit,
                        border = BorderStroke(1.dp, Color(0xFFC62828)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = "İlanı Sil",
                            tint = Color(0xFFC62828),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "İlanı Sil",
                            color = Color(0xFFC62828),
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.5.sp
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = !isSavingEdit,
                    onClick = {
                        val parsedPrice = editPrice.toDoubleOrNull()
                        val parsedYear = editYear.toIntOrNull()
                        val parsedKm = editKm.toIntOrNull()
                        if (editBrand.isBlank() || editModel.isBlank() || editPlate.isBlank() || parsedPrice == null || parsedPrice <= 0) {
                            Toast.makeText(context, "Marka, model, plaka ve geçerli fiyat zorunludur.", Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        isSavingEdit = true
                        scope.launch {
                            try {
                                val res = RetrofitClient.consultantApi.updateVehicle(
                                    id = vehicle.id,
                                    request = UpdateConsultantVehicleRequest(
                                        plate = editPlate.trim().uppercase(),
                                        brand = editBrand.trim(),
                                        seriesModel = editModel.trim(),
                                        year = parsedYear,
                                        km = parsedKm,
                                        price = parsedPrice,
                                        fuelType = editFuel.trim().ifBlank { null },
                                        transmission = editTransmission.trim().ifBlank { null },
                                        bodyType = editBodyType.trim().ifBlank { null },
                                        color = editColor.trim().ifBlank { null },
                                        enginePowerHp = editEnginePowerHp.toIntOrNull(),
                                        engineCapacityCc = editEngineCapacityCc.toIntOrNull(),
                                        traction = editTraction.trim().ifBlank { null },
                                        damageStatus = editDamage.trim().ifBlank { buildDamageSummaryFromExpertise(editExpertiseMap) },
                                        expertiseJson = serializeExpertiseMap(editExpertiseMap),
                                        engineMechanicStatus = editEngineMechanic.trim().ifBlank { null },
                                        tramerAmount = editTramer.toDoubleOrNull(),
                                        inspectionValidUntil = editInspection.trim().ifBlank { null },
                                        mechanicNotes = editNotes.trim().ifBlank { null },
                                        locationCity = editCity.trim().ifBlank { null },
                                        locationDistrict = editDistrict.trim().ifBlank { null },
                                        locationAddress = editAddress.trim().ifBlank { null },
                                        status = editStatus
                                    )
                                )
                                isSavingEdit = false
                                if (res.success) {
                                    viewModel.fetchVehicles()
                                    showEditListingDialog = false
                                    Toast.makeText(context, res.message ?: "İlan güncellendi", Toast.LENGTH_SHORT).show()
                                } else {
                                    Toast.makeText(context, res.message ?: "İlan güncellenemedi", Toast.LENGTH_LONG).show()
                                }
                            } catch (e: Exception) {
                                isSavingEdit = false
                                Toast.makeText(context, e.localizedMessage ?: "Güncelleme hatası", Toast.LENGTH_LONG).show()
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CarvoNavyPrimary)
                ) {
                    if (isSavingEdit) {
                        CircularProgressIndicator(color = CarvoGoldAccent, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                    } else {
                        Text("Kaydet", color = CarvoGoldLight, fontWeight = FontWeight.Bold)
                    }
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !isSavingEdit,
                    onClick = { showEditListingDialog = false }
                ) {
                    Text("Vazgeç", color = CarvoTextSecondary)
                }
            }
        )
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
                    val canDeleteListing = isAdmin || (isConsultant && (vehicle.consultantId == null || vehicle.consultantId == currentUser?.id))
                    if (isConsultant || isAdmin) {
                        IconButton(onClick = { showEditListingDialog = true }) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = "İlanı Düzenle",
                                tint = CarvoGoldAccent
                            )
                        }
                        if (canDeleteListing) {
                            IconButton(onClick = { showDeleteConfirmDialog = true }) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "İlanı Sil",
                                    tint = Color(0xFFFF6B6B)
                                )
                            }
                        }
                    } else {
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
            val isPendingApproval = vehicle.status.equals("PENDING_APPROVAL", ignoreCase = true)
            fun handleApproveFromDetail() {
                if (isApprovingListing) return
                scope.launch {
                    isApprovingListing = true
                    try {
                        val res = RetrofitClient.adminApi.approveVehicle(vehicle.id)
                        if (res.success) {
                            fetchedVehicle = vehicle.copy(status = "ACTIVE")
                            viewModel.fetchVehicles()
                            Toast.makeText(context, "İlan onaylandı ve vitrinde yayına alındı!", Toast.LENGTH_LONG).show()
                        } else {
                            Toast.makeText(context, res.message ?: "İlan onaylanamadı.", Toast.LENGTH_LONG).show()
                        }
                    } catch (e: Exception) {
                        Toast.makeText(context, e.localizedMessage ?: "Onaylama hatası", Toast.LENGTH_LONG).show()
                    } finally {
                        isApprovingListing = false
                    }
                }
            }

            Surface(color = CarvoNavyPrimary, tonalElevation = 8.dp, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isCustomer) {
                        Button(
                            onClick = { openDirections() },
                            colors = ButtonDefaults.buttonColors(containerColor = CarvoNavyLight),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.Directions, contentDescription = null, tint = CarvoGoldAccent, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "Yol Tarifi",
                                color = CarvoCardSurface,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.5.sp,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Button(
                            onClick = { onNavigateToAppointment(vehicle.id) },
                            colors = ButtonDefaults.buttonColors(containerColor = CarvoGoldAccent),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                            modifier = Modifier.weight(1.25f).heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.EventAvailable, contentDescription = null, tint = CarvoNavyDark, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "Randevu Al",
                                color = CarvoNavyDark,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.5.sp,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    } else if (isAdmin && isPendingApproval) {
                        Button(
                            onClick = onNavigateToPortfolio,
                            colors = ButtonDefaults.buttonColors(containerColor = CarvoNavyLight),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                            modifier = Modifier.weight(0.95f).heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.Tune, contentDescription = null, tint = CarvoGoldAccent, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "Portföy",
                                color = CarvoCardSurface,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.5.sp,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Button(
                            onClick = { handleApproveFromDetail() },
                            enabled = !isApprovingListing,
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF16A34A)),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                            modifier = Modifier.weight(1.35f).heightIn(min = 48.dp)
                        ) {
                            if (isApprovingListing) {
                                CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                            } else {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color.White, modifier = Modifier.size(17.dp))
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isApprovingListing) "Onaylanıyor..." else "İlanı Onayla",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    } else if (isAdmin) {
                        Button(
                            onClick = onNavigateToPortfolio,
                            colors = ButtonDefaults.buttonColors(containerColor = CarvoNavyLight),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.Tune, contentDescription = null, tint = CarvoGoldAccent, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "Stok Yönetimi",
                                color = CarvoCardSurface,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.5.sp,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Button(
                            onClick = onNavigateToContract,
                            colors = ButtonDefaults.buttonColors(containerColor = CarvoGoldAccent),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                            modifier = Modifier.weight(1.15f).heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.Description, contentDescription = null, tint = CarvoNavyDark, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "Sözleşme Hazırla",
                                color = CarvoNavyDark,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.5.sp,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    } else {
                        Button(
                            onClick = onNavigateToContract,
                            colors = ButtonDefaults.buttonColors(containerColor = CarvoGoldAccent),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.Description, contentDescription = null, tint = CarvoNavyDark, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Sözleşme Hazırla",
                                color = CarvoNavyDark,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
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
            // 1. ÇOKLU FOTOĞRAF & VİDEO HERO GALERİSİ (Büyütülebilir + Sağ/Sol Oklar)
            val (statusText, statusBg, statusColor) = when (vehicle.status) {
                "ACTIVE" -> Triple("Satışta", CarvoSuccessGreen, Color.White)
                "PREPARATION" -> Triple("Hazırlıkta", Color(0xFF0284C7), Color.White)
                "RESERVED" -> Triple("Kapora Alındı", CarvoWarningOrange, Color.White)
                "PENDING_APPROVAL" -> Triple("Onay Bekliyor", CarvoPendingYellow, CarvoNavyDark)
                "SOLD" -> Triple("Satıldı", Color.Gray, Color.White)
                else -> Triple(vehicle.status, CarvoNavyLight, Color.White)
            }

            VehicleHeroMediaGallery(
                mediaItems = mediaItems,
                vehicleTitle = "${vehicle.brand} ${vehicle.seriesModel}",
                plate = vehicle.plate,
                statusText = statusText,
                statusBg = statusBg,
                statusColor = statusColor,
                onOpenFullscreen = { index -> fullscreenMediaIndex = index }
            )

            // 1.5 YÖNETİCİ İLAN ONAY KARTI (Sadece ADMIN + PENDING_APPROVAL ilanda görünür)
            if (isAdmin && vehicle.status.equals("PENDING_APPROVAL", ignoreCase = true)) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .padding(top = 14.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFFFBEB)),
                    border = BorderStroke(1.2.dp, Color(0xFFF59E0B))
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = Color(0xFFD97706), modifier = Modifier.size(22.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Yönetici Onayı Bekleyen İlan", color = CarvoNavyPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Text("İlan detaylarını inceledikten sonra tek dokunuşla vitrinde yayına alabilirsiniz.", color = Color(0xFF78350F), fontSize = 11.5.sp)
                            }
                        }
                        Button(
                            onClick = {
                                if (isApprovingListing) return@Button
                                scope.launch {
                                    isApprovingListing = true
                                    try {
                                        val res = RetrofitClient.adminApi.approveVehicle(vehicle.id)
                                        if (res.success) {
                                            fetchedVehicle = vehicle.copy(status = "ACTIVE")
                                            viewModel.fetchVehicles()
                                            Toast.makeText(context, "İlan onaylandı ve vitrinde yayına alındı!", Toast.LENGTH_LONG).show()
                                        } else {
                                            Toast.makeText(context, res.message ?: "İlan onaylanamadı.", Toast.LENGTH_LONG).show()
                                        }
                                    } catch (e: Exception) {
                                        Toast.makeText(context, e.localizedMessage ?: "Onaylama hatası", Toast.LENGTH_LONG).show()
                                    } finally {
                                        isApprovingListing = false
                                    }
                                }
                            },
                            enabled = !isApprovingListing,
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF16A34A)),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 11.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (isApprovingListing) {
                                CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                            } else {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isApprovingListing) "Onaylanıyor..." else "İlanı Onayla ve Yayına Al",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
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

            // 2.05 360° İÇ & DIŞ VİDEO TURU KARTI
            val extTourResolved = NetworkConfig.resolveMediaUrl(tours360?.exteriorVideoUrl)
            val intTourResolved = NetworkConfig.resolveMediaUrl(tours360?.interiorVideoUrl)
            if (!extTourResolved.isNullOrBlank() || !intTourResolved.isNullOrBlank()) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .padding(bottom = 12.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = CarvoNavyPrimary),
                    border = BorderStroke(1.dp, CarvoGoldAccent.copy(alpha = 0.7f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Videocam,
                                contentDescription = null,
                                tint = CarvoGoldAccent,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "360° Sanal Video Turu",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.5.sp
                                )
                                Text(
                                    text = "Aracın dışını ve kabin içini video turuyla yakından inceleyin",
                                    color = CarvoGoldLight.copy(alpha = 0.85f),
                                    fontSize = 11.sp
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (!extTourResolved.isNullOrBlank()) {
                                Button(
                                    onClick = {
                                        val idx = mediaItems.indexOfFirst { it is VehicleMediaItem.Video && it.url == extTourResolved }
                                        if (idx >= 0) fullscreenMediaIndex = idx
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = CarvoGoldAccent),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.PlayCircleOutline, contentDescription = null, tint = CarvoNavyDark, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text("360° Dış Tur", color = CarvoNavyDark, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                                }
                            }
                            if (!intTourResolved.isNullOrBlank()) {
                                OutlinedButton(
                                    onClick = {
                                        val idx = mediaItems.indexOfFirst { it is VehicleMediaItem.Video && it.url == intTourResolved }
                                        if (idx >= 0) fullscreenMediaIndex = idx
                                    },
                                    border = BorderStroke(1.2.dp, CarvoGoldAccent),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.PlayCircleOutline, contentDescription = null, tint = CarvoGoldAccent, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text("360° İç Tur", color = CarvoGoldLight, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }
                            }
                        }
                    }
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

            // 2.2 KONUM VE GÖMÜLÜ MİNİ HARİTA KARTI
            Card(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 16.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = CarvoCardSurface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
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
                        OutlinedButton(
                            onClick = { openDirections() },
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Icon(Icons.Default.Directions, contentDescription = null, tint = CarvoNavyPrimary, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Yol Tarifi",
                                fontSize = 11.5.sp,
                                color = CarvoNavyPrimary,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    MiniVehicleMapBox(
                        latitude = resolvedLat,
                        longitude = resolvedLng,
                        label = "${vehicle.locationDistrict ?: "Maslak"}, ${vehicle.locationCity ?: "İstanbul"}",
                        onOpenFullMap = { openDirections() }
                    )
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
                    DetailSpecRow("Çekiş Sistemi", vehicle.traction ?: "Önden Çekiş", Icons.Default.Sync, isLast = true)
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
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = CarvoBackground,
                            border = BorderStroke(1.dp, CarvoBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = "İlan Açıklaması",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = CarvoNavyPrimary
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = vehicle.mechanicNotes,
                                    fontSize = 12.5.sp,
                                    lineHeight = 18.sp,
                                    color = CarvoTextSecondary
                                )
                            }
                        }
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

            // 4.5 ARAÇ EVRAKLARI & TSE EKSPERTİZ BELGELERİ
            if (vehicleDocs.isNotEmpty() || isAdmin || isConsultant) {
                Card(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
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
                                text = "Araç Evrakları (${vehicleDocs.size})",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.5.sp,
                                color = CarvoNavyPrimary
                            )
                            if (isAdmin || isConsultant) {
                                TextButton(onClick = onNavigateToDocuments) {
                                    Icon(Icons.Default.UploadFile, contentDescription = null, tint = CarvoGoldAccent, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Evrak Ekle", color = CarvoNavyPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        if (vehicleDocs.isEmpty()) {
                            Text(
                                text = "Bu araca henüz ruhsat, TSE ekspertiz PDF veya poliçe eklenmedi.",
                                fontSize = 12.sp,
                                color = CarvoTextSecondary
                            )
                        } else {
                            Spacer(modifier = Modifier.height(6.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                vehicleDocs.forEach { doc ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = CarvoBackground,
                                        border = BorderStroke(1.dp, CarvoBorder)
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 10.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(
                                                    imageVector = if (doc.mimeType.contains("pdf", true)) Icons.Default.PictureAsPdf else Icons.Default.Description,
                                                    contentDescription = null,
                                                    tint = if (doc.mimeType.contains("pdf", true)) Color(0xFFC62828) else CarvoNavyPrimary,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Column {
                                                    Text(doc.title, color = CarvoNavyPrimary, fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp)
                                                    Text(docTypeTurkishLabel(doc.docType), color = CarvoTextSecondary, fontSize = 11.sp)
                                                }
                                            }
                                            OutlinedButton(
                                                onClick = {
                                                    if (openingDocId != null) return@OutlinedButton
                                                    scope.launch {
                                                        openingDocId = doc.id
                                                        val r = DocumentOpenHelper.downloadAndOpen(
                                                            context = context,
                                                            fileUrl = doc.fileUrl,
                                                            fileName = doc.fileName,
                                                            mimeType = doc.mimeType
                                                        )
                                                        openingDocId = null
                                                        r.onFailure { err ->
                                                            Toast.makeText(context, err.localizedMessage ?: "Evrak açılamadı", Toast.LENGTH_LONG).show()
                                                        }
                                                    }
                                                },
                                                enabled = openingDocId != doc.id,
                                                border = BorderStroke(1.dp, CarvoGoldAccent),
                                                shape = RoundedCornerShape(8.dp),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                            ) {
                                                Text(
                                                    text = if (openingDocId == doc.id) "Açılıyor..." else "Aç / İndir",
                                                    color = CarvoNavyPrimary,
                                                    fontSize = 11.5.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }

            // 5. YETKİLİ DANIŞMAN KARTI (Danışmanın kendi ekranında gizli; Müşteri & Admin için görünür)
            if (assignedConsultant != null && !isConsultant) {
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
                                Text(
                                    text = if (isCustomer) "Carvo Yetkili Satış Danışmanı"
                                        else "Carvo Showroom • ${assignedConsultant.phone ?: "0533 222 3344"}",
                                    fontSize = 12.sp,
                                    color = CarvoTextSecondary
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (isCustomer) {
                                OutlinedButton(
                                    onClick = onNavigateToMessages,
                                    border = BorderStroke(1.dp, CarvoNavyPrimary),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.Chat,
                                        contentDescription = null,
                                        tint = CarvoNavyPrimary,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = "Mesaj Gönder",
                                        color = CarvoNavyPrimary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            } else {
                                OutlinedButton(
                                    onClick = {
                                        val phone = assignedConsultant.phone ?: "05332223344"
                                        context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone")))
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.Phone, contentDescription = null, tint = CarvoNavyPrimary, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = "Danışmanı Ara",
                                        color = CarvoNavyPrimary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Button(
                                onClick = { onNavigateToAppointment(vehicle.id) },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = CarvoNavyPrimary),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.CalendarMonth, contentDescription = null, tint = CarvoGoldAccent, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = "Randevu Planla",
                                    color = CarvoCardSurface,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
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
