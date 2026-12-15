package com.example.carvo.ui.screens.customer

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.carvo.data.api.NetworkConfig
import com.example.carvo.data.api.RetrofitClient
import com.example.carvo.data.model.TradeInOfferItem
import com.example.carvo.data.model.TradeInOfferRequest
import com.example.carvo.data.model.Vehicle
import com.example.carvo.ui.theme.*
import com.example.carvo.ui.viewmodel.CarvoViewModel
import com.example.carvo.ui.viewmodel.CustomerViewModel
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale

/**
 * Müşteri "Aracımı Sat / Takas Teklifi Ver" + "Verdiğim Tekliflerim" Ekranı
 * POST /api/customer/trade-in-offer & GET /api/customer/trade-in-offers
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SellTradeInScreen(
    viewModel: CarvoViewModel,
    customerViewModel: CustomerViewModel,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val currentUser by viewModel.currentUser.collectAsState()
    val showroomVehicles by customerViewModel.showroomVehicles.collectAsState()
    val isLoadingShowroom by customerViewModel.isLoadingShowroom.collectAsState()
    val nf = remember { NumberFormat.getNumberInstance(Locale.forLanguageTag("tr-TR")) }

    var activeTab by remember { mutableIntStateOf(0) } // 0: Yeni Teklif Ver, 1: Tekliflerim
    var myOffers by remember { mutableStateOf<List<TradeInOfferItem>>(emptyList()) }
    var isLoadingOffers by remember { mutableStateOf(false) }

    var offerType by remember { mutableStateOf("TRADE_IN") } // "SELL" | "TRADE_IN"
    var brand by remember { mutableStateOf("") }
    var seriesModel by remember { mutableStateOf("") }
    var year by remember { mutableStateOf("2022") }
    var km by remember { mutableStateOf("") }
    var fuelType by remember { mutableStateOf("Benzin") }
    var transmission by remember { mutableStateOf("Otomatik") }
    var plate by remember { mutableStateOf("") }
    var expectedPrice by remember { mutableStateOf("") }
    var damageNotes by remember { mutableStateOf("") }
    var contactPhone by remember(currentUser) { mutableStateOf(currentUser?.phone ?: "") }
    var selectedTargetVehicle by remember { mutableStateOf<Vehicle?>(null) }
    var showTargetPickerSheet by remember { mutableStateOf(false) }
    var pickerSearchQuery by remember { mutableStateOf("") }

    var isSubmitting by remember { mutableStateOf(false) }
    var successMessage by remember { mutableStateOf<String?>(null) }

    fun loadMyOffers() {
        scope.launch {
            isLoadingOffers = true
            runCatching {
                val res = RetrofitClient.customerApi.getTradeInOffers()
                if (res.success && res.data != null) {
                    myOffers = res.data
                }
            }
            isLoadingOffers = false
        }
    }

    LaunchedEffect(Unit) {
        if (showroomVehicles.isEmpty()) {
            customerViewModel.fetchShowroomWithFilter(customerViewModel.showroomFilter.value)
        }
        loadMyOffers()
    }

    // --- TAKAS EDİLECEK CARVO ARACINI SEÇME ALT PENCERESİ ---
    if (showTargetPickerSheet) {
        ModalBottomSheet(
            onDismissRequest = { showTargetPickerSheet = false },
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
                    text = "Takas Etmek İstediğiniz Carvo Aracı",
                    color = CarvoNavyPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.5.sp
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = pickerSearchQuery,
                    onValueChange = { pickerSearchQuery = it },
                    placeholder = { Text("Marka, model veya plaka ara...", fontSize = 13.sp) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = CarvoNavyPrimary) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))

                val filteredCars = remember(showroomVehicles, pickerSearchQuery) {
                    val q = pickerSearchQuery.trim().lowercase(Locale.forLanguageTag("tr-TR"))
                    if (q.isEmpty()) showroomVehicles
                    else showroomVehicles.filter { v ->
                        v.brand.lowercase(Locale.forLanguageTag("tr-TR")).contains(q) ||
                            v.seriesModel.lowercase(Locale.forLanguageTag("tr-TR")).contains(q) ||
                            v.plate.lowercase(Locale.forLanguageTag("tr-TR")).contains(q)
                    }
                }

                when {
                    isLoadingShowroom && showroomVehicles.isEmpty() -> {
                        Box(
                            modifier = Modifier.fillMaxWidth().height(160.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = CarvoNavyPrimary)
                        }
                    }
                    filteredCars.isEmpty() -> {
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 28.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Uygun vitrin aracı bulunamadı.", color = CarvoTextSecondary, fontSize = 13.sp)
                        }
                    }
                    else -> {
                        LazyColumn(
                            modifier = Modifier.heightIn(max = 400.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(filteredCars, key = { it.id }) { vehicle ->
                                val isSelected = selectedTargetVehicle?.id == vehicle.id
                                Card(
                                    shape = RoundedCornerShape(12.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (isSelected) CarvoNavyPrimary.copy(alpha = 0.08f) else CarvoBackground
                                    ),
                                    border = BorderStroke(
                                        width = if (isSelected) 1.5.dp else 1.dp,
                                        color = if (isSelected) CarvoGoldAccent else CarvoBorder
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            selectedTargetVehicle = vehicle
                                            showTargetPickerSheet = false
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
                                                    .size(64.dp, 48.dp)
                                                    .clip(RoundedCornerShape(8.dp))
                                            )
                                        } else {
                                            Box(
                                                modifier = Modifier
                                                    .size(64.dp, 48.dp)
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
                                                text = "${vehicle.plate} • ${nf.format(vehicle.km)} km",
                                                color = CarvoTextSecondary,
                                                fontSize = 11.sp
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(6.dp))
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
    }

    if (successMessage != null) {
        AlertDialog(
            onDismissRequest = {
                successMessage = null
                activeTab = 1
            },
            containerColor = CarvoCardSurface,
            icon = {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = CarvoSuccessGreen,
                    modifier = Modifier.size(44.dp)
                )
            },
            title = {
                Text(
                    text = if (offerType == "TRADE_IN") "Takas Teklifiniz Alındı" else "Satış Teklifiniz Alındı",
                    color = CarvoNavyPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp
                )
            },
            text = {
                Text(
                    text = successMessage ?: "",
                    color = CarvoTextSecondary,
                    fontSize = 13.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        successMessage = null
                        activeTab = 1
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CarvoNavyPrimary)
                ) {
                    Text("Tekliflerimi Gör", color = CarvoGoldLight, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    Scaffold(
        containerColor = CarvoBackground,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Aracımı Sat / Takas Teklifi",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri", tint = Color.White)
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
            // 2 Sekmeli Üst Çubuk: Yeni Teklif Ver | Tekliflerim
            TabRow(
                selectedTabIndex = activeTab,
                containerColor = CarvoCardSurface,
                contentColor = CarvoNavyPrimary,
                indicator = { tabPositions ->
                    TabRowDefaults.SecondaryIndicator(
                        modifier = Modifier.tabIndicatorOffset(tabPositions[activeTab]),
                        height = 2.5.dp,
                        color = CarvoGoldAccent
                    )
                }
            ) {
                Tab(
                    selected = activeTab == 0,
                    onClick = { activeTab = 0 },
                    text = {
                        Text(
                            text = "Yeni Teklif Ver",
                            fontWeight = if (activeTab == 0) FontWeight.Bold else FontWeight.Medium,
                            fontSize = 13.sp,
                            color = if (activeTab == 0) CarvoNavyPrimary else CarvoTextSecondary
                        )
                    }
                )
                Tab(
                    selected = activeTab == 1,
                    onClick = {
                        activeTab = 1
                        loadMyOffers()
                    },
                    text = {
                        Text(
                            text = "Tekliflerim (${myOffers.size})",
                            fontWeight = if (activeTab == 1) FontWeight.Bold else FontWeight.Medium,
                            fontSize = 13.sp,
                            color = if (activeTab == 1) CarvoNavyPrimary else CarvoTextSecondary
                        )
                    }
                )
            }

            if (activeTab == 0) {
                // --- SEKME 1: YENİ TEKLİF FORMU ---
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        listOf(
                            "SELL" to ("Aracımı Sat" to Icons.Default.DirectionsCar),
                            "TRADE_IN" to ("Takas Teklifi" to Icons.Default.SwapHoriz)
                        ).forEach { (key, meta) ->
                            val selected = offerType == key
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) CarvoNavyPrimary else Color.White,
                                border = BorderStroke(1.5.dp, if (selected) CarvoGoldAccent else CarvoBorder),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { offerType = key }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = meta.second,
                                        contentDescription = null,
                                        tint = if (selected) CarvoGoldAccent else CarvoNavyPrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = meta.first,
                                        color = if (selected) Color.White else CarvoNavyDark,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }

                    // Takas İstenen Carvo Aracı Seçici (Tıklanabilir Surface + Searchable BottomSheet)
                    if (offerType == "TRADE_IN") {
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            border = BorderStroke(
                                width = 1.2.dp,
                                color = if (selectedTargetVehicle != null) CarvoGoldAccent else CarvoNavyPrimary.copy(alpha = 0.4f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (showroomVehicles.isEmpty()) {
                                        customerViewModel.fetchShowroomWithFilter(customerViewModel.showroomFilter.value)
                                    }
                                    pickerSearchQuery = ""
                                    showTargetPickerSheet = true
                                }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.SwapHoriz,
                                        contentDescription = null,
                                        tint = CarvoGoldAccent,
                                        modifier = Modifier.size(24.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = "Takas Etmek İstediğiniz Carvo Aracı *",
                                            color = CarvoTextSecondary,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        val sel = selectedTargetVehicle
                                        Text(
                                            text = if (sel != null) {
                                                "${sel.year} ${sel.brand} ${sel.seriesModel} (${sel.plate}) — ${formatCustomerPrice(sel.price)}"
                                            } else {
                                                "Showroom'dan araç seçmek için dokunun"
                                            },
                                            color = if (sel != null) CarvoNavyPrimary else CarvoTextSecondary,
                                            fontWeight = if (sel != null) FontWeight.Bold else FontWeight.Normal,
                                            fontSize = 13.sp,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Icon(
                                    imageVector = Icons.Default.KeyboardArrowDown,
                                    contentDescription = "Araç Seç",
                                    tint = CarvoNavyPrimary
                                )
                            }
                        }
                    }

                    // Form Kartı
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        border = BorderStroke(1.dp, CarvoBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Kendi Aracınızın Bilgileri",
                                color = CarvoNavyPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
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
                                    label = { Text("Model *") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = year,
                                    onValueChange = { year = it.filter { ch -> ch.isDigit() }.take(4) },
                                    label = { Text("Yıl *") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = km,
                                    onValueChange = { km = it.filter { ch -> ch.isDigit() } },
                                    label = { Text("Kilometre") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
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
                                    value = plate,
                                    onValueChange = { plate = it.uppercase() },
                                    label = { Text("Plaka") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = expectedPrice,
                                    onValueChange = { expectedPrice = it.filter { ch -> ch.isDigit() } },
                                    label = { Text("Beklenen Fiyat (₺)") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            OutlinedTextField(
                                value = contactPhone,
                                onValueChange = { contactPhone = it },
                                label = { Text("İletişim Telefonu") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                modifier = Modifier.fillMaxWidth()
                            )

                            OutlinedTextField(
                                value = damageNotes,
                                onValueChange = { damageNotes = it },
                                label = { Text("Hasar / Tramer / Ekspertiz Notu") },
                                minLines = 2,
                                maxLines = 4,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    Button(
                        onClick = {
                            val y = year.toIntOrNull()
                            if (brand.isBlank() || seriesModel.isBlank() || y == null) {
                                Toast.makeText(context, "Marka, model ve yıl alanları zorunludur.", Toast.LENGTH_SHORT).show()
                                return@Button
                            }
                            if (offerType == "TRADE_IN" && selectedTargetVehicle == null) {
                                Toast.makeText(context, "Lütfen takas etmek istediğiniz Carvo aracını seçin.", Toast.LENGTH_SHORT).show()
                                return@Button
                            }
                            isSubmitting = true
                            val targetV = selectedTargetVehicle
                            val targetLabel = targetV?.let { "${it.year} ${it.brand} ${it.seriesModel} (${it.plate})" }
                            scope.launch {
                                try {
                                    val res = RetrofitClient.customerApi.submitTradeInOffer(
                                        TradeInOfferRequest(
                                            offerType = offerType,
                                            brand = brand.trim(),
                                            seriesModel = seriesModel.trim(),
                                            year = y,
                                            km = km.toIntOrNull(),
                                            fuelType = fuelType.trim().ifBlank { "Benzin" },
                                            transmission = transmission.trim().ifBlank { "Otomatik" },
                                            plate = plate.trim().ifBlank { null },
                                            expectedPrice = expectedPrice.toDoubleOrNull(),
                                            damageNotes = damageNotes.trim().ifBlank { null },
                                            contactPhone = contactPhone.trim().ifBlank { null },
                                            targetVehicleId = targetV?.id,
                                            targetVehicleLabel = targetLabel
                                        )
                                    )
                                    isSubmitting = false
                                    if (res.success) {
                                        brand = ""
                                        seriesModel = ""
                                        km = ""
                                        plate = ""
                                        expectedPrice = ""
                                        damageNotes = ""
                                        selectedTargetVehicle = null
                                        loadMyOffers()
                                        successMessage = res.message ?: "Teklifiniz başarıyla iletildi."
                                    } else {
                                        Toast.makeText(context, res.message ?: "Teklif gönderilemedi.", Toast.LENGTH_LONG).show()
                                    }
                                } catch (e: Exception) {
                                    isSubmitting = false
                                    Toast.makeText(context, e.localizedMessage ?: "Bağlantı hatası", Toast.LENGTH_LONG).show()
                                }
                            }
                        },
                        enabled = !isSubmitting,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = CarvoNavyPrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                    ) {
                        if (isSubmitting) {
                            CircularProgressIndicator(color = CarvoGoldAccent, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                        } else {
                            Text(
                                text = if (offerType == "TRADE_IN") "Takas Teklifini Gönder" else "Satış Teklifini Gönder",
                                color = CarvoGoldLight,
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            } else {
                // --- SEKME 2: VERDİĞİM SATIŞ & TAKAS TEKLİFLERİM ---
                when {
                    isLoadingOffers && myOffers.isEmpty() -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = CarvoNavyPrimary)
                        }
                    }
                    myOffers.isEmpty() -> {
                        Box(
                            modifier = Modifier.fillMaxSize().padding(28.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Default.SwapHoriz, contentDescription = null, tint = CarvoGoldAccent, modifier = Modifier.size(56.dp))
                                Spacer(modifier = Modifier.height(10.dp))
                                Text("Henüz verdiğiniz bir teklif yok", color = CarvoNavyPrimary, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Aracınızı satmak veya vitrindeki bir araçla takas etmek için yeni teklif oluşturabilirsiniz.",
                                    color = CarvoTextSecondary,
                                    fontSize = 12.5.sp
                                )
                                Spacer(modifier = Modifier.height(14.dp))
                                Button(
                                    onClick = { activeTab = 0 },
                                    colors = ButtonDefaults.buttonColors(containerColor = CarvoNavyPrimary),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text("Yeni Teklif Oluştur", color = CarvoGoldLight, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                    else -> {
                        LazyColumn(
                            contentPadding = PaddingValues(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(myOffers, key = { it.id }) { offer ->
                                CustomerTradeInOfferCard(offer = offer, nf = nf)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CustomerTradeInOfferCard(
    offer: TradeInOfferItem,
    nf: NumberFormat
) {
    val isTradeIn = offer.offerType.equals("TRADE_IN", ignoreCase = true)
    val (statusLabel, statusBg, statusFg) = when (offer.status.uppercase()) {
        "APPROVED" -> Triple("Onaylandı", Color(0xFFE8F5E9), Color(0xFF2E7D32))
        "REJECTED" -> Triple("Reddedildi", Color(0xFFFFEBEE), Color(0xFFC62828))
        "REVIEWING" -> Triple("Değerlendiriliyor", Color(0xFFE3F2FD), Color(0xFF1565C0))
        else -> Triple("İnceleniyor", Color(0xFFFFF8E1), Color(0xFFD97706))
    }

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = CarvoCardSurface),
        border = BorderStroke(1.dp, CarvoBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (isTradeIn) CarvoNavyPrimary else CarvoGoldAccent.copy(alpha = 0.22f)
                ) {
                    Text(
                        text = if (isTradeIn) "Takas Teklifi" else "Satış Teklifi",
                        color = if (isTradeIn) CarvoGoldLight else CarvoNavyDark,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Surface(shape = RoundedCornerShape(8.dp), color = statusBg) {
                    Text(
                        text = statusLabel,
                        color = statusFg,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Text(
                text = "${offer.year} ${offer.brand} ${offer.seriesModel}",
                color = CarvoNavyPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            )

            val metaParts = buildList {
                if (!offer.plate.isNullOrBlank()) add(offer.plate)
                offer.km?.let { add("${nf.format(it)} km") }
                if (!offer.fuelType.isNullOrBlank()) add(offer.fuelType)
                if (!offer.transmission.isNullOrBlank()) add(offer.transmission)
            }
            if (metaParts.isNotEmpty()) {
                Text(metaParts.joinToString(" • "), color = CarvoTextSecondary, fontSize = 12.sp)
            }

            if (offer.expectedPrice != null) {
                Text(
                    text = "Beklenen Fiyat: ${formatCustomerPrice(offer.expectedPrice)}",
                    color = CarvoGoldAccent,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 13.5.sp
                )
            }

            if (isTradeIn && !offer.targetVehicleLabel.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = CarvoBackground,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.SwapHoriz, contentDescription = null, tint = CarvoNavyPrimary, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "İstenen Carvo Aracı: ${offer.targetVehicleLabel}",
                            color = CarvoNavyPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            if (!offer.damageNotes.isNullOrBlank()) {
                Text(
                    text = "Not: ${offer.damageNotes}",
                    color = CarvoTextSecondary,
                    fontSize = 11.5.sp
                )
            }

            offer.createdAt?.take(10)?.let { dateStr ->
                Text(
                    text = "Başvuru Tarihi: $dateStr",
                    color = CarvoTextSecondary,
                    fontSize = 11.sp
                )
            }
        }
    }
}
