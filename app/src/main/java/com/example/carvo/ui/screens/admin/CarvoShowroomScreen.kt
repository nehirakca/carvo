package com.example.carvo.ui.screens.admin

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.carvo.data.model.AdminVehicleItem
import com.example.carvo.ui.viewmodel.AdminViewModel
import java.text.NumberFormat
import java.util.Locale

private fun fmtShowroomPrice(amount: Double): String {
    val nf = NumberFormat.getNumberInstance(Locale.forLanguageTag("tr-TR"))
    nf.maximumFractionDigits = 0
    return "${nf.format(amount)} ₺"
}

/**
 * Carvo Dijital Vitrin (Carvo Showroom) — Satışta (ACTIVE) araçların vitrin görünümü
 * Kasa tipi/marka hızlı filtre çipleri, arama çubuğu, Detay ve İlanı Paylaş aksiyonları.
 * Dosya Sahibi: Nazife Boharalı (feat/admin-panel)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CarvoShowroomScreen(
    adminViewModel: AdminViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToVehicleDetail: (String) -> Unit
) {
    val context = LocalContext.current
    val vehicles by adminViewModel.vehicles.collectAsState()
    val isLoading by adminViewModel.isLoading.collectAsState()

    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf("ALL") }

    LaunchedEffect(Unit) {
        adminViewModel.loadVehicles(status = "ACTIVE")
    }

    val activeVehicles = remember(vehicles, searchQuery, selectedFilter) {
        val tr = Locale.forLanguageTag("tr-TR")
        vehicles.filter { v ->
            val isActive = v.status.equals("ACTIVE", ignoreCase = true)
            val bodyLower = (v.bodyType ?: "").lowercase(tr)
            val brandLower = v.brand.lowercase(tr)
            val modelLower = v.seriesModel.lowercase(tr)

            val matchChip = when (selectedFilter) {
                "ALL" -> true
                "SUV" -> bodyLower.contains("suv") || listOf("tiguan", "3008", "xc60", "tucson", "qashqai", "macan", "x3", "glc", "q5", "sportage", "duster", "2008", "t10x").any { modelLower.contains(it) }
                "SEDAN" -> bodyLower.contains("sedan") || listOf("passat", "megane", "corolla", "civic", "320", "520", "c200", "e200", "a4", "octavia", "egea").any { modelLower.contains(it) }
                "HATCHBACK" -> bodyLower.contains("hatchback") || listOf("golf", "clio", "polo", "i20", "corsa", "micra", "leon", "a180").any { modelLower.contains(it) }
                else -> brandLower.contains(selectedFilter.lowercase(tr))
            }

            val q = searchQuery.trim().lowercase(tr)
            val matchQ = q.isEmpty() ||
                brandLower.contains(q) ||
                modelLower.contains(q) ||
                v.plate.lowercase(tr).contains(q)

            isActive && matchChip && matchQ
        }
    }

    Scaffold(
        containerColor = Color(0xFFF4F6F9),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Carvo Dijital Vitrin", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        Text("${activeVehicles.size} aktif satışta araç", fontSize = 11.5.sp, color = Color(0xFFE5C158))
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
        ) {
            // Arama Çubuğu
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Vitrin araçlarında ara (marka, model, plaka)...", fontSize = 13.sp) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = Color.White,
                    unfocusedContainerColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            )

            // Kasa Tipi & Marka Hızlı Filtre Çipleri
            val filterChips = listOf(
                "ALL" to "Tümü",
                "SUV" to "SUV",
                "SEDAN" to "Sedan",
                "HATCHBACK" to "Hatchback",
                "BMW" to "BMW",
                "Mercedes" to "Mercedes",
                "Volkswagen" to "Volkswagen",
                "Peugeot" to "Peugeot"
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                filterChips.forEach { (code, label) ->
                    FilterChip(
                        selected = selectedFilter == code,
                        onClick = { selectedFilter = code },
                        label = { Text(label, fontSize = 12.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Color(0xFF1B263B),
                            selectedLabelColor = Color(0xFFE5C158)
                        )
                    )
                }
            }

            if (isLoading && activeVehicles.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = Color(0xFFC59B27))
                }
            } else if (activeVehicles.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.Storefront, contentDescription = null, tint = Color(0xFFC59B27), modifier = Modifier.size(44.dp))
                            Text("Eşleşen Vitrin Aracı Bulunamadı", fontWeight = FontWeight.Bold, color = Color(0xFF1B263B))
                            Text(
                                "Seçili filtrede aktif (ACTIVE) showroom aracı bulunmuyor. Filtreyi temizleyerek tüm araçları görebilirsiniz.",
                                fontSize = 12.5.sp,
                                color = Color(0xFF64748B)
                            )
                            if (selectedFilter != "ALL" || searchQuery.isNotBlank()) {
                                OutlinedButton(onClick = {
                                    selectedFilter = "ALL"
                                    searchQuery = ""
                                }) { Text("Filtreleri Temizle") }
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(14.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(activeVehicles, key = { it.id }) { vehicle ->
                        ShowroomVehicleCard(
                            vehicle = vehicle,
                            resolvedImageUrl = adminViewModel.resolveImageUrl(vehicle.coverImageUrl),
                            onPreview = { onNavigateToVehicleDetail(vehicle.id) },
                            onShare = {
                                val shareText = buildString {
                                    append("🚗 Carvo Dijital Vitrin Aracı\n")
                                    append("${vehicle.year} ${vehicle.brand} ${vehicle.seriesModel}\n")
                                    append("💰 Fiyat: ${fmtShowroomPrice(vehicle.price)}\n")
                                    append("📍 Konum: ${vehicle.city ?: "İstanbul"} / ${vehicle.district ?: "Maslak"}\n")
                                    append("🔧 ${vehicle.km} km • ${vehicle.fuelType} • ${vehicle.transmission}\n")
                                    append("Plaka: ${vehicle.plate}")
                                }
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, "Carvo Showroom — ${vehicle.brand} ${vehicle.seriesModel}")
                                    putExtra(Intent.EXTRA_TEXT, shareText)
                                }
                                context.startActivity(Intent.createChooser(shareIntent, "Vitrin İlanını Paylaş"))
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ShowroomVehicleCard(
    vehicle: AdminVehicleItem,
    resolvedImageUrl: String?,
    onPreview: () -> Unit,
    onShare: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onPreview),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(175.dp)
                    .background(Color(0xFF1B263B))
            ) {
                if (resolvedImageUrl != null) {
                    AsyncImage(
                        model = resolvedImageUrl,
                        contentDescription = "${vehicle.brand} ${vehicle.seriesModel}",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Default.DirectionsCar,
                            contentDescription = null,
                            tint = Color(0xFFE5C158),
                            modifier = Modifier.size(48.dp)
                        )
                    }
                }

                Surface(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp),
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0xFF16A34A)
                ) {
                    Text(
                        "VİTRİNDE • SATIŞTA",
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(10.dp),
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFF1B263B).copy(alpha = 0.92f),
                    border = BorderStroke(1.dp, Color(0xFFC59B27))
                ) {
                    Text(
                        fmtShowroomPrice(vehicle.price),
                        color = Color(0xFFE5C158),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    "${vehicle.year} ${vehicle.brand} ${vehicle.seriesModel}" +
                        (vehicle.packageName?.let { " $it" } ?: ""),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF1B263B),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "${vehicle.km} km • ${vehicle.fuelType} • ${vehicle.transmission} • ${vehicle.city ?: "İstanbul"}",
                    fontSize = 12.sp,
                    color = Color(0xFF64748B)
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onPreview,
                        border = BorderStroke(1.dp, Color(0xFF1B263B)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color(0xFF1B263B))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Detay", fontSize = 12.sp, color = Color(0xFF1B263B))
                    }
                    Button(
                        onClick = onShare,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1B263B)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color(0xFFE5C158))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("İlanı Paylaş", fontSize = 12.sp, color = Color(0xFFE5C158))
                    }
                }
            }
        }
    }
}
