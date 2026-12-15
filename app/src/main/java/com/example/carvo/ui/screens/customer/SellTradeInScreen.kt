package com.example.carvo.ui.screens.customer

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.ui.graphics.Brush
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
import com.example.carvo.data.model.TradeInOfferDto
import com.example.carvo.ui.theme.*
import com.example.carvo.ui.viewmodel.CarvoViewModel
import com.example.carvo.ui.viewmodel.CustomerViewModel
import com.example.carvo.ui.viewmodel.TradeInViewModel
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs

private val TRADE_IN_BODY_PARTS = listOf(
    "Motor Kaputu",
    "Tavan",
    "Bagaj Kapağı",
    "Sol Ön Çamurluk",
    "Sol Ön Kapı",
    "Sol Arka Kapı",
    "Sol Arka Çamurluk",
    "Sağ Ön Çamurluk",
    "Sağ Ön Kapı",
    "Sağ Arka Kapı",
    "Sağ Arka Çamurluk"
)

/**
 * Müşteri "Araç Takas Teklifi Ver" + "Tekliflerim" Ekranı
 * Renk Paleti: Carvo Lacivert (#1B263B) & Altın (#C59B27)
 * Özellikler:
 * - Form doğrulama (TradeInViewModel)
 * - Tramer tutarı + Değişen / Boyalı parça seçimi
 * - Aramalı Hedef Showroom Aracı seçici
 * - Canlı Otomatik Fark Hesaplama ("Üzerine Ödenecek Tutar" / "Alıcıya Ödenecek Fark")
 * - Verilen tekliflerin canlı durum + Danışman revize fiyat takibi
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SellTradeInScreen(
    viewModel: CarvoViewModel,
    customerViewModel: CustomerViewModel,
    tradeInViewModel: TradeInViewModel,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val currentUser by viewModel.currentUser.collectAsState()
    val showroomVehicles by customerViewModel.showroomVehicles.collectAsState()
    val isLoadingShowroom by customerViewModel.isLoadingShowroom.collectAsState()

    val form by tradeInViewModel.formState.collectAsState()
    val myOffers by tradeInViewModel.myOffers.collectAsState()
    val isLoadingMyOffers by tradeInViewModel.isLoadingMyOffers.collectAsState()
    val nf = remember { NumberFormat.getNumberInstance(Locale.forLanguageTag("tr-TR")) }

    var activeTab by remember { mutableIntStateOf(0) } // 0: Teklif Ver, 1: Tekliflerim
    var showTargetPickerSheet by remember { mutableStateOf(false) }
    var pickerSearchQuery by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        tradeInViewModel.initPhoneIfEmpty(currentUser?.phone)
        if (showroomVehicles.isEmpty()) {
            customerViewModel.fetchShowroomWithFilter(customerViewModel.showroomFilter.value)
        }
        tradeInViewModel.fetchMyOffers()
    }

    LaunchedEffect(form.submitError) {
        form.submitError?.let { err ->
            Toast.makeText(context, err, Toast.LENGTH_LONG).show()
            tradeInViewModel.clearSubmitError()
        }
    }

    // --- HEDEF CARVO ARACI SEÇİM ALT PENCERESİ ---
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
                        Box(modifier = Modifier.fillMaxWidth().height(160.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = CarvoNavyPrimary)
                        }
                    }
                    filteredCars.isEmpty() -> {
                        Box(modifier = Modifier.fillMaxWidth().padding(vertical = 28.dp), contentAlignment = Alignment.Center) {
                            Text("Uygun vitrin aracı bulunamadı.", color = CarvoTextSecondary, fontSize = 13.sp)
                        }
                    }
                    else -> {
                        LazyColumn(
                            modifier = Modifier.heightIn(max = 400.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(filteredCars, key = { it.id }) { vehicle ->
                                val isSelected = form.targetVehicle?.id == vehicle.id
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
                                            tradeInViewModel.setTargetVehicle(vehicle)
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

    // --- BAŞARI DİALOGU ---
    if (form.successMessage != null) {
        AlertDialog(
            onDismissRequest = {
                tradeInViewModel.clearSuccessDialog()
                activeTab = 1
            },
            containerColor = CarvoCardSurface,
            icon = {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = CarvoSuccessGreen,
                    modifier = Modifier.size(46.dp)
                )
            },
            title = {
                Text(
                    text = if (form.offerType == "TRADE_IN") "Takas Teklifiniz İletildi" else "Satış Teklifiniz İletildi",
                    color = CarvoNavyPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp
                )
            },
            text = {
                Text(
                    text = form.successMessage ?: "",
                    color = CarvoTextSecondary,
                    fontSize = 13.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        tradeInViewModel.clearSuccessDialog()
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
                        text = "Araç Takas Teklifi Ver",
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
                        tradeInViewModel.fetchMyOffers()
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
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // 1. TEKLİF TİPİ SEÇİMİ
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        listOf(
                            "TRADE_IN" to ("Takas Teklifi" to Icons.Default.SwapHoriz),
                            "SELL" to ("Aracımı Sat" to Icons.Default.DirectionsCar)
                        ).forEach { (key, meta) ->
                            val selected = form.offerType == key
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) CarvoNavyPrimary else Color.White,
                                border = BorderStroke(1.5.dp, if (selected) CarvoGoldAccent else CarvoBorder),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { tradeInViewModel.setOfferType(key) }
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

                    // 2. HEDEF CARVO ARACI SEÇİCİ
                    if (form.offerType == "TRADE_IN") {
                        val targetErr = form.fieldErrors["targetVehicle"]
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            border = BorderStroke(
                                width = 1.4.dp,
                                color = when {
                                    targetErr != null -> Color(0xFFC62828)
                                    form.targetVehicle != null -> CarvoGoldAccent
                                    else -> CarvoNavyPrimary.copy(alpha = 0.45f)
                                }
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
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Default.SwapHoriz, contentDescription = null, tint = CarvoGoldAccent, modifier = Modifier.size(24.dp))
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = "Hedef Carvo Aracı *",
                                            color = if (targetErr != null) Color(0xFFC62828) else CarvoTextSecondary,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        val sel = form.targetVehicle
                                        Text(
                                            text = if (sel != null) {
                                                "${sel.year} ${sel.brand} ${sel.seriesModel} (${sel.plate}) — ${formatCustomerPrice(sel.price)}"
                                            } else {
                                                "Portföyden takas aracını seçmek için dokunun"
                                            },
                                            color = if (sel != null) CarvoNavyPrimary else CarvoTextSecondary,
                                            fontWeight = if (sel != null) FontWeight.Bold else FontWeight.Normal,
                                            fontSize = 13.sp,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (targetErr != null) {
                                            Text(targetErr, color = Color(0xFFC62828), fontSize = 11.sp)
                                        }
                                    }
                                }
                                Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Seç", tint = CarvoNavyPrimary)
                            }
                        }
                    }

                    // 3. TAKAS EDİLECEK ARAÇ BİLGİLERİ
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        border = BorderStroke(1.dp, CarvoBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("Takas Edilecek Aracınızın Bilgileri", color = CarvoNavyPrimary, fontWeight = FontWeight.Bold, fontSize = 15.sp)

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = form.brand,
                                    onValueChange = { tradeInViewModel.setBrand(it) },
                                    label = { Text("Marka *") },
                                    isError = form.fieldErrors.containsKey("brand"),
                                    supportingText = form.fieldErrors["brand"]?.let { err -> { Text(err) } },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = form.seriesModel,
                                    onValueChange = { tradeInViewModel.setSeriesModel(it) },
                                    label = { Text("Model *") },
                                    isError = form.fieldErrors.containsKey("seriesModel"),
                                    supportingText = form.fieldErrors["seriesModel"]?.let { err -> { Text(err) } },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = form.year,
                                    onValueChange = { tradeInViewModel.setYear(it) },
                                    label = { Text("Yıl *") },
                                    isError = form.fieldErrors.containsKey("year"),
                                    supportingText = form.fieldErrors["year"]?.let { err -> { Text(err) } },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = form.km,
                                    onValueChange = { tradeInViewModel.setKm(it) },
                                    label = { Text("Kilometre *") },
                                    isError = form.fieldErrors.containsKey("km"),
                                    supportingText = form.fieldErrors["km"]?.let { err -> { Text(err) } },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            Text("Yakıt Tipi", color = CarvoNavyPrimary, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf("Benzin", "Dizel", "Hibrit", "Elektrik", "LPG").forEach { f ->
                                    FilterChip(
                                        selected = form.fuelType == f,
                                        onClick = { tradeInViewModel.setFuelType(f) },
                                        label = { Text(f, fontSize = 11.5.sp) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = CarvoNavyPrimary,
                                            selectedLabelColor = CarvoGoldLight
                                        )
                                    )
                                }
                            }

                            Text("Vites Tipi", color = CarvoNavyPrimary, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("Otomatik", "Manuel", "Yarı Otomatik").forEach { t ->
                                    FilterChip(
                                        selected = form.transmission == t,
                                        onClick = { tradeInViewModel.setTransmission(t) },
                                        label = { Text(t, fontSize = 11.5.sp) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = CarvoNavyPrimary,
                                            selectedLabelColor = CarvoGoldLight
                                        )
                                    )
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = form.plate,
                                    onValueChange = { tradeInViewModel.setPlate(it) },
                                    label = { Text("Plaka") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = form.contactPhone,
                                    onValueChange = { tradeInViewModel.setContactPhone(it) },
                                    label = { Text("Telefon") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    // 4. HASAR / TRAMER & DEĞİŞEN / BOYALI PARÇA SEÇİMİ
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        border = BorderStroke(1.dp, CarvoBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("Hasar / Tramer & Ekspertiz Bilgisi", color = CarvoNavyPrimary, fontWeight = FontWeight.Bold, fontSize = 15.sp)

                            OutlinedTextField(
                                value = form.tramerAmount,
                                onValueChange = { tradeInViewModel.setTramerAmount(it) },
                                label = { Text("Tramer Hasar Tutarı (₺)") },
                                placeholder = { Text("Yoksa 0 bırakın") },
                                isError = form.fieldErrors.containsKey("tramer"),
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.fillMaxWidth()
                            )

                            Text(
                                text = "Değişen Parçalar (${form.replacedParts.size} seçili)",
                                color = Color(0xFFC62828),
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                TRADE_IN_BODY_PARTS.forEach { part ->
                                    val selected = form.replacedParts.contains(part)
                                    FilterChip(
                                        selected = selected,
                                        onClick = { tradeInViewModel.toggleReplacedPart(part) },
                                        label = { Text(part, fontSize = 11.sp) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = Color(0xFFC62828),
                                            selectedLabelColor = Color.White
                                        )
                                    )
                                }
                            }

                            Text(
                                text = "Boyalı Parçalar (${form.paintedParts.size} seçili)",
                                color = Color(0xFFD97706),
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                TRADE_IN_BODY_PARTS.forEach { part ->
                                    val selected = form.paintedParts.contains(part)
                                    FilterChip(
                                        selected = selected,
                                        onClick = { tradeInViewModel.togglePaintedPart(part) },
                                        label = { Text(part, fontSize = 11.sp) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = Color(0xFFD97706),
                                            selectedLabelColor = Color.White
                                        )
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = form.damageNotes,
                                onValueChange = { tradeInViewModel.setDamageNotes(it) },
                                label = { Text("Ek Ekspertiz / Açıklama Notu") },
                                minLines = 2,
                                maxLines = 4,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    // 5. TAHMİNİ TAKAS BEDELİ + OTOMATİK CANLI FARK HESAPLAMA
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        border = BorderStroke(1.2.dp, CarvoGoldAccent.copy(alpha = 0.7f))
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("Tahmini Takas Bedeli & Fark Hesabı", color = CarvoNavyPrimary, fontWeight = FontWeight.Bold, fontSize = 15.sp)

                            OutlinedTextField(
                                value = form.expectedPrice,
                                onValueChange = { tradeInViewModel.setExpectedPrice(it) },
                                label = { Text("Aracınız İçin Talep Edilen Bedel (₺) *") },
                                placeholder = { Text("Örn. 1250000") },
                                isError = form.fieldErrors.containsKey("expectedPrice"),
                                supportingText = form.fieldErrors["expectedPrice"]?.let { err -> { Text(err) } },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.fillMaxWidth()
                            )

                            val diff = form.priceDifference
                            val targetV = form.targetVehicle
                            val expectedD = form.expectedPriceDouble
                            if (form.offerType == "TRADE_IN" && targetV != null && expectedD != null && diff != null) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = CarvoNavyPrimary,
                                    border = BorderStroke(1.dp, CarvoGoldAccent)
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(Brush.horizontalGradient(listOf(CarvoNavyDark, CarvoNavyPrimary)))
                                            .padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "OTOMATİK TAKAS FARK HESABI",
                                            color = CarvoGoldAccent,
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            letterSpacing = 0.8.sp
                                        )
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text("Hedef Araç Satış Fiyatı", color = Color.White.copy(alpha = 0.78f), fontSize = 12.sp)
                                            Text(formatCustomerPrice(targetV.price), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                                        }
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text("Sizin Takas Bedeliniz", color = Color.White.copy(alpha = 0.78f), fontSize = 12.sp)
                                            Text("- ${formatCustomerPrice(expectedD)}", color = CarvoGoldLight, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                                        }
                                        HorizontalDivider(color = Color.White.copy(alpha = 0.16f))
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            val (diffTitle, diffColor) = when {
                                                diff > 0 -> "Üzerine Ödenecek Tutar" to CarvoGoldAccent
                                                diff < 0 -> "Alıcıya Ödenecek Fark" to Color(0xFF4ADE80)
                                                else -> "Birebir Takas (Fark Yok)" to Color(0xFF4ADE80)
                                            }
                                            Text(diffTitle, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                            Text(
                                                text = if (diff == 0.0) "0 ₺" else formatCustomerPrice(abs(diff)),
                                                color = diffColor,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 16.sp
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 6. GÖNDER BUTONU
                    Button(
                        onClick = { tradeInViewModel.validateAndSubmit() },
                        enabled = !form.isSubmitting,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = CarvoNavyPrimary),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
                    ) {
                        if (form.isSubmitting) {
                            CircularProgressIndicator(color = CarvoGoldAccent, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Gönderiliyor...", color = CarvoGoldLight, fontWeight = FontWeight.Bold)
                        } else {
                            Icon(Icons.Default.Send, contentDescription = null, tint = CarvoGoldAccent, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (form.offerType == "TRADE_IN") "Takas Teklifini Gönder" else "Satış Teklifini Gönder",
                                color = CarvoGoldLight,
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                }
            } else {
                // --- SEKME 2: VERDİĞİM TEKLİFLERİM ---
                when {
                    isLoadingMyOffers && myOffers.isEmpty() -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = CarvoNavyPrimary)
                        }
                    }
                    myOffers.isEmpty() -> {
                        Box(modifier = Modifier.fillMaxSize().padding(28.dp), contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Default.SwapHoriz, contentDescription = null, tint = CarvoGoldAccent, modifier = Modifier.size(56.dp))
                                Spacer(modifier = Modifier.height(10.dp))
                                Text("Henüz verdiğiniz bir teklif yok", color = CarvoNavyPrimary, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Yeni Teklif Ver sekmesinden aracınız için satış veya takas teklifi oluşturabilirsiniz.",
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
    offer: TradeInOfferDto,
    nf: NumberFormat
) {
    val isTradeIn = offer.offerType.equals("TRADE_IN", ignoreCase = true)
    val (statusLabel, statusBg, statusFg) = when (offer.status.uppercase()) {
        "APPROVED" -> Triple("Onaylandı", Color(0xFFE8F5E9), Color(0xFF2E7D32))
        "REJECTED" -> Triple("Reddedildi", Color(0xFFFFEBEE), Color(0xFFC62828))
        "COUNTER_OFFER" -> Triple("Revize Teklif", Color(0xFFFFF3E0), Color(0xFFE65100))
        "REVIEWING" -> Triple("Değerlendiriliyor", Color(0xFFE3F2FD), Color(0xFF1565C0))
        else -> Triple("Beklemede", Color(0xFFFFF8E1), Color(0xFFD97706))
    }

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = CarvoCardSurface),
        border = BorderStroke(1.dp, if (offer.status == "COUNTER_OFFER") CarvoGoldAccent else CarvoBorder),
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

            // Tramer / Değişen / Boyalı Özeti
            val damageSummary = buildList {
                add(if (offer.tramerAmount > 0) "Tramer: ${nf.format(offer.tramerAmount.toLong())} ₺" else "Tramer Yok")
                if (!offer.replacedParts.isNullOrBlank()) add("Değişen: ${offer.replacedParts}")
                if (!offer.paintedParts.isNullOrBlank()) add("Boyalı: ${offer.paintedParts}")
            }.joinToString(" • ")
            Text(damageSummary, color = CarvoTextSecondary, fontSize = 11.5.sp)

            if (offer.expectedPrice != null) {
                Text(
                    text = "Talep Edilen Bedel: ${formatCustomerPrice(offer.expectedPrice)}",
                    color = CarvoNavyPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
            }

            if (isTradeIn && !offer.targetVehicleLabel.isNullOrBlank()) {
                Surface(shape = RoundedCornerShape(8.dp), color = CarvoBackground, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Hedef Carvo Aracı: ${offer.targetVehicleLabel}",
                            color = CarvoNavyPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        offer.priceDifference?.let { diff ->
                            val diffLabel = when {
                                diff > 0 -> "Üzerine Ödenecek Tutar: ${formatCustomerPrice(diff)}"
                                diff < 0 -> "Alıcıya Ödenecek Fark: ${formatCustomerPrice(abs(diff))}"
                                else -> "Birebir Takas (Fark Yok)"
                            }
                            Text(diffLabel, color = CarvoGoldAccent, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }

            // Danışman Revize Fiyatı veya Yanıtı
            if (offer.counterOfferPrice != null || !offer.consultantNote.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = CarvoNavyPrimary.copy(alpha = 0.07f),
                    border = BorderStroke(1.dp, CarvoGoldAccent.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Carvo Uzman Yanıtı${offer.reviewerName?.let { " ($it)" } ?: ""}",
                            color = CarvoNavyPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                        offer.counterOfferPrice?.let { revised ->
                            Text(
                                text = "Revize Takas Teklifi: ${formatCustomerPrice(revised)}",
                                color = Color(0xFFE65100),
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 13.5.sp
                            )
                        }
                        if (!offer.consultantNote.isNullOrBlank()) {
                            Text(offer.consultantNote, color = CarvoTextPrimary, fontSize = 12.sp)
                        }
                    }
                }
            }

            offer.createdAt?.take(10)?.let { dateStr ->
                Text("Başvuru Tarihi: $dateStr", color = CarvoTextSecondary, fontSize = 11.sp)
            }
        }
    }
}
