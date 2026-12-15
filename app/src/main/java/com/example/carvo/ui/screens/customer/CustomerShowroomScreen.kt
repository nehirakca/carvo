package com.example.carvo.ui.screens.customer

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.automirrored.filled.Sort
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.carvo.data.api.NetworkConfig
import com.example.carvo.data.model.SavedSearchItem
import com.example.carvo.data.model.ShowroomFilterState
import com.example.carvo.data.model.Vehicle
import com.example.carvo.ui.theme.*
import com.example.carvo.ui.viewmodel.CustomerViewModel
import java.text.NumberFormat
import java.util.Locale

/**
 * Müşteri (CUSTOMER) Carvo Showroom (Dijital Vitrin)
 * Detaylı Filtreler (Fiyat, Yıl, KM, Yakıt, Vites, Hasar, Takas, Şehir, Marka),
 * Kayıtlı Aramalar (Otomatik Yeni İlan Alarmı) ve Yan Yana Araç Karşılaştırma destekli.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerShowroomScreen(
    customerViewModel: CustomerViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToVehicleDetail: (String) -> Unit,
    onNavigateToAppointment: (String) -> Unit,
    onNavigateToCompare: () -> Unit = {}
) {
    val context = LocalContext.current
    val vehicles by customerViewModel.showroomVehicles.collectAsState()
    val availableBrands by customerViewModel.availableBrands.collectAsState()
    val availableCities by customerViewModel.availableCities.collectAsState()
    val filterState by customerViewModel.showroomFilter.collectAsState()
    val savedSearches by customerViewModel.savedSearches.collectAsState()
    val compareVehicles by customerViewModel.compareVehicles.collectAsState()
    val favoriteIds by customerViewModel.favoriteIds.collectAsState()
    val isLoading by customerViewModel.isLoadingShowroom.collectAsState()

    var searchQuery by remember(filterState.q) { mutableStateOf(filterState.q) }
    var showSortMenu by remember { mutableStateOf(false) }
    var showFilterSheet by remember { mutableStateOf(false) }
    var showSavedSearchesSheet by remember { mutableStateOf(false) }
    var showSaveSearchDialog by remember { mutableStateOf(false) }
    var pendingSaveFilter by remember { mutableStateOf(filterState) }
    val listState = rememberLazyListState()

    val categories = listOf(
        "ALL" to "Tümü",
        "SUV" to "SUV",
        "SEDAN" to "Sedan",
        "HATCHBACK" to "Hatchback",
        "HYBRID_ELECTRIC" to "Hibrit / Elektrik"
    )

    val sortOptions = listOf(
        "newest" to "En Yeni İlanlar",
        "price_asc" to "Fiyat: Düşükten Yükseğe",
        "price_desc" to "Fiyat: Yüksekten Düşüğe",
        "km_asc" to "Kilometre: En Düşük",
        "year_desc" to "Model Yılı: En Yeni"
    )

    LaunchedEffect(Unit) {
        customerViewModel.fetchShowroomWithFilter(filterState)
        customerViewModel.fetchFavorites()
        customerViewModel.fetchSavedSearches()
    }

    val displayedVehicles = remember(vehicles, searchQuery) {
        val q = searchQuery.trim().lowercase(Locale.forLanguageTag("tr-TR"))
        if (q.isEmpty()) vehicles
        else vehicles.filter { v ->
            v.brand.lowercase(Locale.forLanguageTag("tr-TR")).contains(q) ||
                v.seriesModel.lowercase(Locale.forLanguageTag("tr-TR")).contains(q) ||
                (v.locationCity ?: "").lowercase(Locale.forLanguageTag("tr-TR")).contains(q) ||
                (v.locationDistrict ?: "").lowercase(Locale.forLanguageTag("tr-TR")).contains(q)
        }
    }

    LaunchedEffect(filterState, displayedVehicles.firstOrNull()?.id) {
        if (displayedVehicles.isNotEmpty()) {
            listState.scrollToItem(0)
        }
    }

    // --- DETAYLI FİLTRE BOTTOM SHEET ---
    if (showFilterSheet) {
        DetailedShowroomFilterSheet(
            initialFilter = filterState.copy(q = searchQuery),
            brands = availableBrands,
            cities = availableCities,
            onDismiss = { showFilterSheet = false },
            onApply = { applied ->
                searchQuery = applied.q
                customerViewModel.updateShowroomFilter(applied)
                showFilterSheet = false
            },
            onReset = {
                searchQuery = ""
                customerViewModel.resetShowroomFilter()
                showFilterSheet = false
            },
            onSaveSearch = { draft ->
                pendingSaveFilter = draft
                showFilterSheet = false
                showSaveSearchDialog = true
            }
        )
    }

    // --- KAYITLI ARAMALARIM BOTTOM SHEET ---
    if (showSavedSearchesSheet) {
        SavedSearchesSheet(
            savedSearches = savedSearches,
            onDismiss = { showSavedSearchesSheet = false },
            onApply = { item ->
                searchQuery = item.q ?: ""
                customerViewModel.applySavedSearch(item)
                showSavedSearchesSheet = false
                Toast.makeText(context, "\"${item.title}\" filtresi uygulandı", Toast.LENGTH_SHORT).show()
            },
            onToggleNotify = { item, enabled ->
                customerViewModel.toggleSavedSearchNotify(item.id, enabled) { _, msg ->
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                }
            },
            onDelete = { item ->
                customerViewModel.deleteSavedSearch(item.id) { _, msg ->
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                }
            },
            onSaveCurrent = {
                pendingSaveFilter = filterState.copy(q = searchQuery)
                showSavedSearchesSheet = false
                showSaveSearchDialog = true
            }
        )
    }

    // --- ARAMAYI KAYDET DİALOGU ---
    if (showSaveSearchDialog) {
        SaveSearchDialog(
            filter = pendingSaveFilter,
            onDismiss = { showSaveSearchDialog = false },
            onSave = { title, notify ->
                customerViewModel.saveSearch(title, pendingSaveFilter, notify) { ok, msg ->
                    Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                    if (ok) showSaveSearchDialog = false
                }
            }
        )
    }

    val activeFilterCount = filterState.activeDetailedFilterCount()

    Scaffold(
        containerColor = CarvoBackground,
        topBar = {
            CustomerCurvedHeader(
                title = "Carvo Showroom",
                onNavigateBack = onNavigateBack,
                trailingContent = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box {
                            IconButton(onClick = { showSortMenu = true }) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Sort,
                                    contentDescription = "Sırala",
                                    tint = CarvoGoldAccent
                                )
                            }
                            DropdownMenu(
                                expanded = showSortMenu,
                                onDismissRequest = { showSortMenu = false }
                            ) {
                                sortOptions.forEach { (key, label) ->
                                    DropdownMenuItem(
                                        text = {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Icon(
                                                    imageVector = if (filterState.sort == key) Icons.Default.Check else Icons.AutoMirrored.Filled.Sort,
                                                    contentDescription = null,
                                                    tint = if (filterState.sort == key) CarvoGoldAccent else CarvoTextSecondary,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Text(
                                                    text = label,
                                                    fontWeight = if (filterState.sort == key) FontWeight.Bold else FontWeight.Normal,
                                                    color = if (filterState.sort == key) CarvoNavyPrimary else CarvoTextPrimary,
                                                    fontSize = 13.sp
                                                )
                                            }
                                        },
                                        onClick = {
                                            customerViewModel.updateShowroomFilter(
                                                filterState.copy(q = searchQuery, sort = key)
                                            )
                                            showSortMenu = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            )
        },
        bottomBar = {
            if (compareVehicles.isNotEmpty()) {
                Surface(
                    color = CarvoNavyDark,
                    shadowElevation = 10.dp,
                    shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.CompareArrows,
                                contentDescription = null,
                                tint = CarvoGoldAccent,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "${compareVehicles.size} / 3 Araç Karşılaştırmada",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                                Text(
                                    text = compareVehicles.joinToString(" • ") { "${it.brand} ${it.seriesModel}" },
                                    color = CarvoGoldLight.copy(alpha = 0.85f),
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        IconButton(
                            onClick = { customerViewModel.clearCompareVehicles() },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Temizle", tint = Color.White.copy(alpha = 0.7f), modifier = Modifier.size(18.dp))
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        Button(
                            onClick = onNavigateToCompare,
                            colors = ButtonDefaults.buttonColors(containerColor = CarvoGoldAccent),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = "Karşılaştır",
                                color = CarvoNavyDark,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 12.5.sp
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
        ) {
            // Arama Çubuğu
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Marka, model veya ilçe ara...", fontSize = 13.sp) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = CarvoNavyPrimary) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = {
                            searchQuery = ""
                            customerViewModel.updateShowroomFilter(filterState.copy(q = ""))
                        }) {
                            Icon(Icons.Default.Clear, contentDescription = "Temizle")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = CarvoCardSurface,
                    unfocusedContainerColor = CarvoCardSurface,
                    focusedBorderColor = CarvoGoldAccent,
                    unfocusedBorderColor = CarvoBorder
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            )

            // Hızlı Aksiyon Şeridi: Detaylı Filtre + Kayıtlı Aramalar + Aramayı Kaydet
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (activeFilterCount > 0) CarvoNavyPrimary else CarvoCardSurface,
                    border = BorderStroke(1.dp, if (activeFilterCount > 0) CarvoGoldAccent else CarvoNavyPrimary.copy(alpha = 0.35f)),
                    modifier = Modifier.clickable { showFilterSheet = true }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Tune,
                            contentDescription = null,
                            tint = if (activeFilterCount > 0) CarvoGoldAccent else CarvoNavyPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (activeFilterCount > 0) "Detaylı Filtre ($activeFilterCount)" else "Detaylı Filtre",
                            color = if (activeFilterCount > 0) Color.White else CarvoNavyPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CarvoCardSurface,
                    border = BorderStroke(1.dp, CarvoGoldAccent.copy(alpha = 0.7f)),
                    modifier = Modifier.clickable {
                        customerViewModel.fetchSavedSearches()
                        showSavedSearchesSheet = true
                    }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Bookmark,
                            contentDescription = null,
                            tint = CarvoGoldAccent,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = if (savedSearches.isNotEmpty()) "Kayıtlı Aramalar (${savedSearches.size})" else "Kayıtlı Aramalar",
                            color = CarvoNavyPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                if (filterState.hasAnyFilter() || searchQuery.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = CarvoGoldAccent.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, CarvoGoldAccent),
                        modifier = Modifier.clickable {
                            pendingSaveFilter = filterState.copy(q = searchQuery)
                            showSaveSearchDialog = true
                        }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.NotificationsActive,
                                contentDescription = null,
                                tint = CarvoNavyPrimary,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Aramayı Kaydet",
                                color = CarvoNavyPrimary,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFFFFEBEE),
                        modifier = Modifier.clickable {
                            searchQuery = ""
                            customerViewModel.resetShowroomFilter()
                        }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.RestartAlt, contentDescription = null, tint = Color(0xFFC62828), modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(3.dp))
                            Text("Sıfırla", color = Color(0xFFC62828), fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Kategori Filtreleri
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                categories.forEach { (key, label) ->
                    val selected = filterState.category == key
                    FilterChip(
                        selected = selected,
                        onClick = {
                            customerViewModel.updateShowroomFilter(
                                filterState.copy(q = searchQuery, category = key)
                            )
                        },
                        label = {
                            Text(
                                text = label,
                                fontSize = 12.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CarvoNavyPrimary,
                            selectedLabelColor = CarvoGoldLight,
                            containerColor = CarvoCardSurface,
                            labelColor = CarvoTextPrimary
                        )
                    )
                }
            }

            // Aktif detaylı filtre özet şeridi
            if (activeFilterCount > 0) {
                val summaryChips = buildActiveFilterLabels(filterState)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    summaryChips.forEach { chipText ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = CarvoNavyPrimary.copy(alpha = 0.08f)
                        ) {
                            Text(
                                text = chipText,
                                color = CarvoNavyPrimary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            when {
                isLoading && vehicles.isEmpty() -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = CarvoNavyPrimary)
                    }
                }
                displayedVehicles.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Default.DirectionsCar, contentDescription = null, tint = CarvoTextSecondary, modifier = Modifier.size(56.dp))
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("Aradığınız kriterde vitrin aracı bulunamadı", color = CarvoNavyPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = {
                                    searchQuery = ""
                                    customerViewModel.resetShowroomFilter()
                                }) {
                                    Text("Filtreleri Temizle", color = CarvoNavyPrimary)
                                }
                                Button(
                                    onClick = {
                                        pendingSaveFilter = filterState.copy(q = searchQuery)
                                        showSaveSearchDialog = true
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = CarvoNavyPrimary)
                                ) {
                                    Text("Gelince Haber Ver", color = CarvoGoldLight)
                                }
                            }
                        }
                    }
                }
                else -> {
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        items(displayedVehicles, key = { it.id }) { vehicle ->
                            val isCompared = compareVehicles.any { it.id == vehicle.id }
                            CustomerShowroomVehicleCard(
                                vehicle = vehicle,
                                isFavorite = favoriteIds.contains(vehicle.id),
                                isCompared = isCompared,
                                onToggleFavorite = {
                                    customerViewModel.toggleFavorite(vehicle.id) { _, msg ->
                                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                    }
                                },
                                onToggleCompare = {
                                    val msg = customerViewModel.toggleCompareVehicle(vehicle)
                                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                },
                                onDetail = { onNavigateToVehicleDetail(vehicle.id) },
                                onBookAppointment = { onNavigateToAppointment(vehicle.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CustomerShowroomVehicleCard(
    vehicle: Vehicle,
    isFavorite: Boolean,
    isCompared: Boolean,
    onToggleFavorite: () -> Unit,
    onToggleCompare: () -> Unit,
    onDetail: () -> Unit,
    onBookAppointment: () -> Unit
) {
    val kmFormatter = remember { NumberFormat.getNumberInstance(Locale.forLanguageTag("tr-TR")) }
    val imageUrl = NetworkConfig.resolveMediaUrl(vehicle.coverImageUrl)

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = CarvoCardSurface),
        border = BorderStroke(
            width = if (isCompared) 1.8.dp else 1.dp,
            color = if (isCompared) CarvoGoldAccent else CarvoBorder.copy(alpha = 0.7f)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onDetail() }
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp)
                    .background(CarvoNavyDark)
            ) {
                if (!imageUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = imageUrl,
                        contentDescription = "${vehicle.brand} ${vehicle.seriesModel}",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.DirectionsCar, contentDescription = null, tint = CarvoGoldAccent, modifier = Modifier.size(54.dp))
                    }
                }

                // Sol üst: Ekspertiz Garantisi rozeti
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = CarvoNavyDark.copy(alpha = 0.85f),
                    border = BorderStroke(1.dp, CarvoGoldAccent.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                ) {
                    Text(
                        text = vehicle.damageStatus ?: "Carvo Ekspertizli",
                        color = CarvoGoldLight,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                // Sağ üst: Karşılaştır + Favori butonları
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IconButton(
                        onClick = onToggleCompare,
                        modifier = Modifier
                            .size(36.dp)
                            .background(
                                if (isCompared) CarvoGoldAccent else CarvoNavyDark.copy(alpha = 0.72f),
                                CircleShape
                            )
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.CompareArrows,
                            contentDescription = "Karşılaştır",
                            tint = if (isCompared) CarvoNavyDark else Color.White,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    IconButton(
                        onClick = onToggleFavorite,
                        modifier = Modifier
                            .size(36.dp)
                            .background(CarvoNavyDark.copy(alpha = 0.72f), CircleShape)
                    ) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = "Favorilere Ekle",
                            tint = if (isFavorite) CarvoGoldAccent else Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${vehicle.year} ${vehicle.brand} ${vehicle.seriesModel}",
                            color = CarvoNavyPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = "${kmFormatter.format(vehicle.km)} km • ${vehicle.fuelType} • ${vehicle.transmission}",
                            color = CarvoTextSecondary,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Text(
                        text = formatCustomerPrice(vehicle.price),
                        color = CarvoGoldAccent,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 16.sp
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.LocationOn, contentDescription = null, tint = CarvoNavyLight, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "${vehicle.locationDistrict ?: "Maslak"}, ${vehicle.locationCity ?: "İstanbul"}",
                            color = CarvoTextSecondary,
                            fontSize = 12.sp
                        )
                    }
                    if (isCompared) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = CarvoGoldAccent.copy(alpha = 0.18f)
                        ) {
                            Text(
                                text = "Karşılaştırmada",
                                color = CarvoNavyPrimary,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = CarvoDivider)
                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onDetail,
                        border = BorderStroke(1.dp, CarvoNavyPrimary),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = "Detayları İncele",
                            color = CarvoNavyPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Button(
                        onClick = onBookAppointment,
                        colors = ButtonDefaults.buttonColors(containerColor = CarvoNavyPrimary),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.EventAvailable, contentDescription = null, tint = CarvoGoldAccent, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "Randevu Al",
                            color = CarvoGoldLight,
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
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DetailedShowroomFilterSheet(
    initialFilter: ShowroomFilterState,
    brands: List<String>,
    cities: List<String>,
    onDismiss: () -> Unit,
    onApply: (ShowroomFilterState) -> Unit,
    onReset: () -> Unit,
    onSaveSearch: (ShowroomFilterState) -> Unit
) {
    var brand by remember { mutableStateOf(initialFilter.brand) }
    var city by remember { mutableStateOf(initialFilter.city) }
    var minPriceStr by remember { mutableStateOf(initialFilter.minPrice?.toLong()?.toString() ?: "") }
    var maxPriceStr by remember { mutableStateOf(initialFilter.maxPrice?.toLong()?.toString() ?: "") }
    var minYearStr by remember { mutableStateOf(initialFilter.minYear?.toString() ?: "") }
    var maxYearStr by remember { mutableStateOf(initialFilter.maxYear?.toString() ?: "") }
    var minKmStr by remember { mutableStateOf(initialFilter.minKm?.toString() ?: "") }
    var maxKmStr by remember { mutableStateOf(initialFilter.maxKm?.toString() ?: "") }
    var fuelType by remember { mutableStateOf(initialFilter.fuelType) }
    var transmission by remember { mutableStateOf(initialFilter.transmission) }
    var damageStatus by remember { mutableStateOf(initialFilter.damageStatus) }
    var tradeInOnly by remember { mutableStateOf(initialFilter.tradeInOnly) }

    fun buildState(): ShowroomFilterState = initialFilter.copy(
        brand = brand,
        city = city,
        minPrice = minPriceStr.trim().toDoubleOrNull(),
        maxPrice = maxPriceStr.trim().toDoubleOrNull(),
        minYear = minYearStr.trim().toIntOrNull(),
        maxYear = maxYearStr.trim().toIntOrNull(),
        minKm = minKmStr.trim().toIntOrNull(),
        maxKm = maxKmStr.trim().toIntOrNull(),
        fuelType = fuelType,
        transmission = transmission,
        damageStatus = damageStatus,
        tradeInOnly = tradeInOnly
    )

    val fuelOptions = listOf("ALL" to "Tümü", "Benzin" to "Benzin", "Dizel" to "Dizel", "Hibrit" to "Hibrit", "Elektrik" to "Elektrik", "LPG" to "LPG")
    val transOptions = listOf("ALL" to "Tümü", "Otomatik" to "Otomatik", "Manuel" to "Manuel", "Yarı Otomatik" to "Yarı Otomatik")
    val damageOptions = listOf(
        "ALL" to "Tümü",
        "DAMAGE_FREE" to "Hatasız / Boyasız",
        "NO_REPLACED" to "Değişensiz",
        "PAINTED" to "Boyalı"
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = CarvoCardSurface,
        shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp)
                .padding(bottom = 18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Detaylı Showroom Filtreleri", color = CarvoNavyPrimary, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                TextButton(onClick = onReset) {
                    Text("Temizle", color = Color(0xFFC62828), fontWeight = FontWeight.Bold)
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .heightIn(max = 470.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Marka
                if (brands.isNotEmpty()) {
                    FilterSectionTitle("Marka")
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        (listOf("ALL") + brands).forEach { b ->
                            val selected = brand.equals(b, ignoreCase = true)
                            FilterChip(
                                selected = selected,
                                onClick = { brand = b },
                                label = { Text(if (b == "ALL") "Tüm Markalar" else b, fontSize = 11.5.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = CarvoNavyPrimary,
                                    selectedLabelColor = CarvoGoldLight
                                )
                            )
                        }
                    }
                }

                // Şehir
                if (cities.isNotEmpty()) {
                    FilterSectionTitle("Şehir")
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        (listOf("ALL") + cities).forEach { c ->
                            val selected = city.equals(c, ignoreCase = true)
                            FilterChip(
                                selected = selected,
                                onClick = { city = c },
                                label = { Text(if (c == "ALL") "Tüm Şehirler" else c, fontSize = 11.5.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = CarvoNavyPrimary,
                                    selectedLabelColor = CarvoGoldLight
                                )
                            )
                        }
                    }
                }

                // Fiyat Aralığı
                FilterSectionTitle("Fiyat Aralığı (₺)")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = minPriceStr,
                        onValueChange = { minPriceStr = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Min ₺", fontSize = 12.sp) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = maxPriceStr,
                        onValueChange = { maxPriceStr = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Max ₺", fontSize = 12.sp) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }

                // Model Yılı Aralığı
                FilterSectionTitle("Model Yılı Aralığı")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = minYearStr,
                        onValueChange = { minYearStr = it.filter { ch -> ch.isDigit() }.take(4) },
                        label = { Text("Min Yıl (Örn. 2019)", fontSize = 12.sp) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = maxYearStr,
                        onValueChange = { maxYearStr = it.filter { ch -> ch.isDigit() }.take(4) },
                        label = { Text("Max Yıl (Örn. 2025)", fontSize = 12.sp) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }

                // Kilometre Aralığı
                FilterSectionTitle("Kilometre Aralığı (KM)")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = minKmStr,
                        onValueChange = { minKmStr = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Min KM", fontSize = 12.sp) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = maxKmStr,
                        onValueChange = { maxKmStr = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Max KM", fontSize = 12.sp) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }

                // Yakıt Tipi
                FilterSectionTitle("Yakıt Tipi")
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    fuelOptions.forEach { (key, label) ->
                        FilterChip(
                            selected = fuelType == key,
                            onClick = { fuelType = key },
                            label = { Text(label, fontSize = 11.5.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CarvoNavyPrimary,
                                selectedLabelColor = CarvoGoldLight
                            )
                        )
                    }
                }

                // Vites Tipi
                FilterSectionTitle("Vites Tipi")
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    transOptions.forEach { (key, label) ->
                        FilterChip(
                            selected = transmission == key,
                            onClick = { transmission = key },
                            label = { Text(label, fontSize = 11.5.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CarvoNavyPrimary,
                                selectedLabelColor = CarvoGoldLight
                            )
                        )
                    }
                }

                // Hasar / Boya Durumu
                FilterSectionTitle("Hasar & Boya Durumu")
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    damageOptions.forEach { (key, label) ->
                        FilterChip(
                            selected = damageStatus == key,
                            onClick = { damageStatus = key },
                            label = { Text(label, fontSize = 11.5.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CarvoNavyPrimary,
                                selectedLabelColor = CarvoGoldLight
                            )
                        )
                    }
                }

                // Takasa Uygunluk
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CarvoBackground,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Sadece Takasa Uygun Araçlar", color = CarvoNavyPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text("Konsinye dışındaki takas destekli ilanları listele", color = CarvoTextSecondary, fontSize = 11.sp)
                        }
                        Switch(
                            checked = tradeInOnly,
                            onCheckedChange = { tradeInOnly = it },
                            colors = SwitchDefaults.colors(checkedThumbColor = CarvoNavyDark, checkedTrackColor = CarvoGoldAccent)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { onSaveSearch(buildState()) },
                    border = BorderStroke(1.dp, CarvoGoldAccent),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).height(46.dp)
                ) {
                    Icon(Icons.Default.BookmarkAdd, contentDescription = null, tint = CarvoNavyPrimary, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text("Aramayı Kaydet", color = CarvoNavyPrimary, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                }
                Button(
                    onClick = { onApply(buildState()) },
                    colors = ButtonDefaults.buttonColors(containerColor = CarvoNavyPrimary),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).height(46.dp)
                ) {
                    Text("Sonuçları Göster", color = CarvoGoldLight, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SavedSearchesSheet(
    savedSearches: List<SavedSearchItem>,
    onDismiss: () -> Unit,
    onApply: (SavedSearchItem) -> Unit,
    onToggleNotify: (SavedSearchItem, Boolean) -> Unit,
    onDelete: (SavedSearchItem) -> Unit,
    onSaveCurrent: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = CarvoCardSurface,
        shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp)
                .padding(bottom = 20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Kayıtlı Aramalarım", color = CarvoNavyPrimary, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    Text("Kriterlerinize uygun yeni araç gelince otomatik bildirim alın", color = CarvoTextSecondary, fontSize = 11.5.sp)
                }
                FilledTonalButton(
                    onClick = onSaveCurrent,
                    colors = ButtonDefaults.filledTonalButtonColors(containerColor = CarvoGoldAccent.copy(alpha = 0.2f))
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, tint = CarvoNavyPrimary, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Kaydet", color = CarvoNavyPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (savedSearches.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 28.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.BookmarkBorder, contentDescription = null, tint = CarvoGoldAccent, modifier = Modifier.size(44.dp))
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Henüz kayıtlı aramanız yok", color = CarvoNavyPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "Örn. \"2020+ Hatasız SUV\" filtresi oluşturup kaydettiğinizde uygun yeni ilanlar için bildirim alırsınız.",
                            color = CarvoTextSecondary,
                            fontSize = 12.sp
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.heightIn(max = 380.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(savedSearches, key = { it.id }) { item ->
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = CarvoBackground),
                            border = BorderStroke(1.dp, CarvoBorder)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(item.title, color = CarvoNavyPrimary, fontWeight = FontWeight.Bold, fontSize = 14.5.sp)
                                        Text(
                                            text = buildSavedSearchSummary(item),
                                            color = CarvoTextSecondary,
                                            fontSize = 11.5.sp,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = CarvoNavyPrimary
                                    ) {
                                        Text(
                                            text = "${item.matchingCount} Araç",
                                            color = CarvoGoldAccent,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(
                                            onClick = { onToggleNotify(item, !item.notifyEnabled) },
                                            modifier = Modifier.size(34.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (item.notifyEnabled) Icons.Default.NotificationsActive else Icons.Default.NotificationsOff,
                                                contentDescription = "Bildirim",
                                                tint = if (item.notifyEnabled) CarvoGoldAccent else CarvoTextSecondary,
                                                modifier = Modifier.size(19.dp)
                                            )
                                        }
                                        Text(
                                            text = if (item.notifyEnabled) "Alarm Açık" else "Alarm Kapalı",
                                            fontSize = 11.sp,
                                            color = if (item.notifyEnabled) CarvoNavyPrimary else CarvoTextSecondary
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        IconButton(
                                            onClick = { onDelete(item) },
                                            modifier = Modifier.size(34.dp)
                                        ) {
                                            Icon(Icons.Default.DeleteOutline, contentDescription = "Sil", tint = Color(0xFFC62828), modifier = Modifier.size(18.dp))
                                        }
                                    }
                                    Button(
                                        onClick = { onApply(item) },
                                        colors = ButtonDefaults.buttonColors(containerColor = CarvoNavyPrimary),
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                                    ) {
                                        Text("Uygula", color = CarvoGoldLight, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SaveSearchDialog(
    filter: ShowroomFilterState,
    onDismiss: () -> Unit,
    onSave: (String, Boolean) -> Unit
) {
    val defaultName = remember(filter) {
        val parts = mutableListOf<String>()
        if (filter.minYear != null) parts.add("${filter.minYear}+")
        if (filter.brand != "ALL") parts.add(filter.brand)
        else if (filter.category != "ALL") parts.add(filter.category)
        if (filter.q.isNotBlank()) parts.add(filter.q)
        if (parts.isEmpty()) "Carvo Vitrin Araması" else parts.joinToString(" ")
    }
    var title by remember { mutableStateOf(defaultName) }
    var notifyEnabled by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CarvoCardSurface,
        icon = { Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = CarvoGoldAccent, modifier = Modifier.size(32.dp)) },
        title = { Text("Aramayı Kaydet", color = CarvoNavyPrimary, fontWeight = FontWeight.Bold, fontSize = 17.sp) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Bu arama kriterlerini kaydedin. Vitrinde kriterlerinize uygun yeni araç yayınlandığında otomatik bildirim alırsınız.",
                    color = CarvoTextSecondary,
                    fontSize = 12.5.sp
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Arama Adı (Örn. 2020+ Hatasız SUV)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Yeni ilan geldiğinde bildirim gönder", color = CarvoNavyPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
                    Switch(
                        checked = notifyEnabled,
                        onCheckedChange = { notifyEnabled = it },
                        colors = SwitchDefaults.colors(checkedThumbColor = CarvoNavyDark, checkedTrackColor = CarvoGoldAccent)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { if (title.isNotBlank()) onSave(title, notifyEnabled) },
                enabled = title.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = CarvoNavyPrimary)
            ) {
                Text("Kaydet", color = CarvoGoldLight, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Vazgeç", color = CarvoTextSecondary)
            }
        }
    )
}

@Composable
private fun FilterSectionTitle(text: String) {
    Text(
        text = text,
        color = CarvoNavyPrimary,
        fontWeight = FontWeight.Bold,
        fontSize = 13.sp
    )
}

private fun buildActiveFilterLabels(f: ShowroomFilterState): List<String> {
    val nf = NumberFormat.getNumberInstance(Locale.forLanguageTag("tr-TR"))
    val list = mutableListOf<String>()
    if (f.brand != "ALL") list.add("Marka: ${f.brand}")
    if (f.city != "ALL") list.add("Şehir: ${f.city}")
    if (f.minPrice != null || f.maxPrice != null) {
        val lo = f.minPrice?.let { "${nf.format(it.toLong())} ₺" } ?: "0"
        val hi = f.maxPrice?.let { "${nf.format(it.toLong())} ₺" } ?: "∞"
        list.add("Fiyat: $lo - $hi")
    }
    if (f.minYear != null || f.maxYear != null) {
        list.add("Yıl: ${f.minYear ?: "..."} - ${f.maxYear ?: "..."}")
    }
    if (f.minKm != null || f.maxKm != null) {
        val lo = f.minKm?.let { nf.format(it) } ?: "0"
        val hi = f.maxKm?.let { nf.format(it) } ?: "∞"
        list.add("KM: $lo - $hi")
    }
    if (f.fuelType != "ALL") list.add("Yakıt: ${f.fuelType}")
    if (f.transmission != "ALL") list.add("Vites: ${f.transmission}")
    if (f.damageStatus != "ALL") {
        val dmgLabel = when (f.damageStatus) {
            "DAMAGE_FREE" -> "Hatasız / Boyasız"
            "NO_REPLACED" -> "Değişensiz"
            "PAINTED" -> "Boyalı"
            else -> f.damageStatus
        }
        list.add(dmgLabel)
    }
    if (f.tradeInOnly) list.add("Takasa Uygun")
    return list
}

private fun buildSavedSearchSummary(item: SavedSearchItem): String {
    val state = ShowroomFilterState(
        q = item.q ?: "",
        category = item.category ?: "ALL",
        brand = item.brand ?: "ALL",
        minPrice = item.minPrice,
        maxPrice = item.maxPrice,
        minYear = item.minYear,
        maxYear = item.maxYear,
        minKm = item.minKm,
        maxKm = item.maxKm,
        fuelType = item.fuelType ?: "ALL",
        transmission = item.transmission ?: "ALL",
        damageStatus = item.damageStatus ?: "ALL",
        tradeInOnly = item.tradeInOnly,
        city = item.city ?: "ALL"
    )
    val chips = mutableListOf<String>()
    if (state.q.isNotBlank()) chips.add("\"${state.q}\"")
    if (state.category != "ALL") chips.add(state.category)
    chips.addAll(buildActiveFilterLabels(state))
    return if (chips.isEmpty()) "Tüm aktif vitrin ilanları" else chips.joinToString(" • ")
}
