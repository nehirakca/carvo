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
import androidx.compose.material.icons.Icons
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
 * Müşteri (CUSTOMER) Carvo Showroom (Dijital Vitrin)
 * GET /api/customer/showroom — Yalnızca ACTIVE satışta araçlar
 * Dosya Sahibi: Nehir Akca (feat/customer-panel)
 */
@Composable
fun CustomerShowroomScreen(
    customerViewModel: CustomerViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToVehicleDetail: (String) -> Unit,
    onNavigateToAppointment: (String) -> Unit
) {
    val context = LocalContext.current
    val vehicles by customerViewModel.showroomVehicles.collectAsState()
    val favoriteIds by customerViewModel.favoriteIds.collectAsState()
    val isLoading by customerViewModel.isLoadingShowroom.collectAsState()

    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("ALL") }
    var selectedSort by remember { mutableStateOf("newest") }
    var showSortMenu by remember { mutableStateOf(false) }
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
        "km_asc" to "Kilometre: En Düşük"
    )

    LaunchedEffect(selectedCategory, selectedSort) {
        listState.scrollToItem(0)
        customerViewModel.fetchShowroom(
            q = searchQuery,
            category = selectedCategory,
            sort = selectedSort
        )
        customerViewModel.fetchFavorites()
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

    // Yeni sıralama veya filtreleme sonucu geldiğinde listeyi her zaman en başa sar
    LaunchedEffect(selectedCategory, selectedSort, searchQuery, displayedVehicles.firstOrNull()?.id) {
        if (displayedVehicles.isNotEmpty()) {
            listState.scrollToItem(0)
        }
    }

    Scaffold(
        containerColor = CarvoBackground,
        topBar = {
            CustomerCurvedHeader(
                title = "Carvo Showroom",
                subtitle = "${displayedVehicles.size} ekspertiz garantili araç",
                titleColor = CarvoGoldAccent,
                onNavigateBack = onNavigateBack,
                trailingContent = {
                    Box {
                        Surface(
                            shape = CircleShape,
                            color = CarvoGoldLight,
                            border = BorderStroke(1.2.dp, CarvoGoldAccent),
                            shadowElevation = 2.dp,
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .clickable { showSortMenu = true }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Tune,
                                    contentDescription = "Sırala ve Filtrele",
                                    tint = CarvoNavyDark,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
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
                                                imageVector = if (selectedSort == key) Icons.Default.Check else Icons.AutoMirrored.Filled.Sort,
                                                contentDescription = null,
                                                tint = if (selectedSort == key) CarvoGoldAccent else CarvoTextSecondary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = label,
                                                fontWeight = if (selectedSort == key) FontWeight.Bold else FontWeight.Normal,
                                                color = if (selectedSort == key) CarvoNavyPrimary else CarvoTextPrimary,
                                                fontSize = 13.sp
                                            )
                                        }
                                    },
                                    onClick = {
                                        selectedSort = key
                                        showSortMenu = false
                                    }
                                )
                            }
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
        ) {
            // Arama Çubuğu
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Marka, model veya ilçe ara...", fontSize = 13.sp) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = CarvoNavyPrimary) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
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
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            )

            // Kategori Filtreleri
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                categories.forEach { (key, label) ->
                    val selected = selectedCategory == key
                    FilterChip(
                        selected = selected,
                        onClick = { selectedCategory = key },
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

            Spacer(modifier = Modifier.height(6.dp))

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
                            CustomerShowroomVehicleCard(
                                vehicle = vehicle,
                                isFavorite = favoriteIds.contains(vehicle.id),
                                onToggleFavorite = {
                                    customerViewModel.toggleFavorite(vehicle.id) { _, msg ->
                                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                    }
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
    onToggleFavorite: () -> Unit,
    onDetail: () -> Unit,
    onBookAppointment: () -> Unit
) {
    val kmFormatter = remember { NumberFormat.getNumberInstance(Locale.forLanguageTag("tr-TR")) }
    val imageUrl = NetworkConfig.resolveMediaUrl(vehicle.coverImageUrl)

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = CarvoCardSurface),
        border = BorderStroke(1.dp, CarvoBorder.copy(alpha = 0.7f)),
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

                // Sağ üst: Favori kalp butonu
                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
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

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.LocationOn, contentDescription = null, tint = CarvoNavyLight, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "${vehicle.locationDistrict ?: "Maslak"}, ${vehicle.locationCity ?: "İstanbul"}",
                        color = CarvoTextSecondary,
                        fontSize = 12.sp
                    )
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
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Detayları İncele", color = CarvoNavyPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = onBookAppointment,
                        colors = ButtonDefaults.buttonColors(containerColor = CarvoNavyPrimary),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.EventAvailable, contentDescription = null, tint = CarvoGoldAccent, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("Randevu Al", color = CarvoGoldLight, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
