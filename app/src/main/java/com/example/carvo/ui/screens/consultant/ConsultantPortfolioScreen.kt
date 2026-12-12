package com.example.carvo.ui.screens.consultant

import android.content.Intent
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.carvo.data.api.NetworkConfig
import com.example.carvo.data.model.ConsultantVehicle
import com.example.carvo.data.util.ArchiveExportHelper
import com.example.carvo.data.util.ExportedFileResult
import com.example.carvo.ui.theme.*
import com.example.carvo.ui.viewmodel.CarvoViewModel
import com.example.carvo.ui.viewmodel.ConsultantViewModel
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale

/**
 * Satış Danışmanı (CONSULTANT) İzole Araç Portföyü
 * GET /api/consultant/vehicles
 * Dosya Sahibi: Nehir Akca (feat/consultant-panel)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConsultantPortfolioScreen(
    viewModel: CarvoViewModel,
    consultantViewModel: ConsultantViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToAddListing: () -> Unit,
    onNavigateToVehicleDetail: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val vehicles by consultantViewModel.vehicles.collectAsState()
    val isLoading by consultantViewModel.isLoadingVehicles.collectAsState()
    val selectedFilter by consultantViewModel.selectedStatusFilter.collectAsState()

    var searchQuery by remember { mutableStateOf("") }
    var showExcelScopeDialog by remember { mutableStateOf(false) }
    var isExportingExcel by remember { mutableStateOf(false) }
    var exportedExcelFile by remember { mutableStateOf<ExportedFileResult?>(null) }

    fun triggerPortfolioExcelExport(scopeKey: String) {
        if (isExportingExcel) return
        showExcelScopeDialog = false
        scope.launch {
            isExportingExcel = true
            val result = ArchiveExportHelper.downloadConsultantVehiclesExcel(context, scopeKey)
            isExportingExcel = false
            result.onSuccess { exported ->
                Toast.makeText(context, "Excel dosyası indirildi", Toast.LENGTH_SHORT).show()
                exportedExcelFile = exported
            }.onFailure { err ->
                Toast.makeText(
                    context,
                    err.localizedMessage ?: "Excel indirilemedi",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    // 3 Seçenekli Excel Dışa Aktarma Diyaloğu
    if (showExcelScopeDialog) {
        AlertDialog(
            onDismissRequest = { showExcelScopeDialog = false },
            containerColor = CarvoCardSurface,
            icon = {
                Icon(
                    imageVector = Icons.Default.TableChart,
                    contentDescription = null,
                    tint = CarvoGoldAccent,
                    modifier = Modifier.size(36.dp)
                )
            },
            title = {
                Text(
                    text = "Araç Portföyünü Excel'e Aktar",
                    color = CarvoNavyPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "İndirmek istediğiniz Excel kapsamını seçin:",
                        color = CarvoTextSecondary,
                        fontSize = 12.5.sp
                    )

                    PortfolioExcelOptionCard(
                        title = "Araç Portföyümün Tümü",
                        subtitle = "Tüm araçlar + Satılanlar & Kaporalılar sekmeleri",
                        badge = "3 Sekme",
                        onClick = { triggerPortfolioExcelExport("ALL") }
                    )
                    PortfolioExcelOptionCard(
                        title = "Satışı Gerçekleşenler",
                        subtitle = "Yalnızca satılan araçlar, alıcı ve toplam ciro",
                        badge = "Satılanlar",
                        onClick = { triggerPortfolioExcelExport("SOLD") }
                    )
                    PortfolioExcelOptionCard(
                        title = "Kaporası Alınanlar",
                        subtitle = "Yalnızca kaporalı araçlar ve kapora dökümü",
                        badge = "Kaporalılar",
                        onClick = { triggerPortfolioExcelExport("RESERVED") }
                    )
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showExcelScopeDialog = false }) {
                    Text("Vazgeç", color = CarvoTextSecondary)
                }
            }
        )
    }

    exportedExcelFile?.let { fileRes ->
        AlertDialog(
            onDismissRequest = { exportedExcelFile = null },
            containerColor = CarvoCardSurface,
            icon = {
                Icon(
                    imageVector = Icons.Default.TableChart,
                    contentDescription = null,
                    tint = CarvoSuccessGreen,
                    modifier = Modifier.size(38.dp)
                )
            },
            title = {
                Text(
                    text = "Excel Dosyası İndirildi",
                    color = CarvoNavyPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp
                )
            },
            text = {
                Text(
                    text = "${fileRes.fileName}\n\nDosyayı Excel ile açabilir veya WhatsApp / E-posta üzerinden paylaşabilirsiniz.",
                    color = CarvoTextSecondary,
                    fontSize = 13.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val target = fileRes
                        exportedExcelFile = null
                        ArchiveExportHelper.openFile(context, target, "Portföy Excel Raporunu Paylaş")
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CarvoNavyPrimary)
                ) {
                    Text("Excel ile Aç", color = CarvoGoldLight, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = {
                        val target = fileRes
                        exportedExcelFile = null
                        ArchiveExportHelper.shareFile(context, target, "Portföy Excel Raporunu Paylaş")
                    },
                    border = BorderStroke(1.dp, CarvoGoldAccent)
                ) {
                    Text("Paylaş", color = CarvoNavyPrimary, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    LaunchedEffect(Unit) {
        consultantViewModel.fetchVehicles(status = "ALL")
    }

    val statusFilters = listOf(
        "ALL" to "Tümü",
        "PENDING_APPROVAL" to "Yönetici Onayı Bekliyor",
        "ACTIVE" to "Satışta",
        "RESERVED" to "Kaporalı"
    )

    val filteredList = remember(vehicles, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) vehicles
        else vehicles.filter { v ->
            v.brand.lowercase().contains(q) ||
                v.seriesModel.lowercase().contains(q) ||
                v.plate.lowercase().contains(q) ||
                v.resolvedCity.lowercase().contains(q) ||
                v.resolvedDistrict.lowercase().contains(q)
        }
    }

    Scaffold(
        containerColor = CarvoBackground,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Araç Portföyüm",
                            color = CarvoCardSurface,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )
                        Text(
                            text = "Sorumlu Olduğunuz Araçlar (${filteredList.size})",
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
                actions = {
                    Button(
                        onClick = { showExcelScopeDialog = true },
                        enabled = !isExportingExcel,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CarvoGoldAccent,
                            contentColor = CarvoNavyDark
                        ),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.padding(end = 8.dp)
                    ) {
                        if (isExportingExcel) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(14.dp),
                                strokeWidth = 2.dp,
                                color = CarvoNavyDark
                            )
                        } else {
                            Icon(Icons.Default.TableChart, contentDescription = null, modifier = Modifier.size(15.dp))
                        }
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("Excel'e Aktar", fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = CarvoNavyPrimary)
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onNavigateToAddListing,
                containerColor = CarvoGoldAccent,
                contentColor = CarvoNavyDark,
                icon = { Icon(Icons.Default.AddCircleOutline, contentDescription = null) },
                text = { Text("İlan Gir", fontWeight = FontWeight.Bold) }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(CarvoBackground)
        ) {
            // Arama Kutusu
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Plaka, marka, model veya ilçe ara...", fontSize = 13.sp) },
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

            // Durum Filtre Çipleri
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                statusFilters.forEach { (key, label) ->
                    val isSelected = selectedFilter == key
                    FilterChip(
                        selected = isSelected,
                        onClick = { consultantViewModel.fetchVehicles(status = key) },
                        label = {
                            Text(
                                text = label,
                                fontSize = 12.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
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
                filteredList.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Default.DirectionsCarFilled,
                                contentDescription = null,
                                tint = CarvoTextSecondary,
                                modifier = Modifier.size(56.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "Bu statüde sorumlu olduğunuz araç yok",
                                color = CarvoNavyPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Yeni araç eklemek için sağ alttaki 'İlan Gir' butonunu kullanabilirsiniz.",
                                color = CarvoTextSecondary,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
                else -> {
                    LazyColumn(
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 88.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(filteredList, key = { it.id }) { vehicle ->
                            ConsultantVehiclePortfolioCard(
                                vehicle = vehicle,
                                onClick = { onNavigateToVehicleDetail(vehicle.id) },
                                onShare = {
                                    val shareText = buildString {
                                        appendLine("🚗 Carvo Portföy Aracı")
                                        appendLine("${vehicle.year} ${vehicle.brand} ${vehicle.seriesModel}")
                                        appendLine("💰 Fiyat: ${formatTryCurrency(vehicle.price)}")
                                        appendLine("📍 Konum: ${vehicle.resolvedDistrict}, ${vehicle.resolvedCity}")
                                        appendLine("🛣️ KM: ${NumberFormat.getNumberInstance(Locale("tr", "TR")).format(vehicle.km)} km | ${vehicle.fuelType} | ${vehicle.transmission}")
                                        appendLine("🔖 Plaka: ${vehicle.plate}")
                                        append("Detaylı bilgi için Carvo Satış Danışmanınız ile iletişime geçebilirsiniz.")
                                    }
                                    val intent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_SUBJECT, "Carvo Araç Bilgisi: ${vehicle.brand} ${vehicle.seriesModel}")
                                        putExtra(Intent.EXTRA_TEXT, shareText)
                                    }
                                    context.startActivity(Intent.createChooser(intent, "Aracı Paylaş"))
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ConsultantVehiclePortfolioCard(
    vehicle: ConsultantVehicle,
    onClick: () -> Unit,
    onShare: () -> Unit
) {
    val (statusLabel, statusBg, statusFg) = when (vehicle.status.uppercase()) {
        "PENDING_APPROVAL" -> Triple("Yönetici Onayı Bekliyor", Color(0xFFFFF8E1), CarvoPendingYellow)
        "ACTIVE" -> Triple("Satışta", Color(0xFFE8F5E9), CarvoSuccessGreen)
        "RESERVED" -> Triple("Kaporalı", Color(0xFFFFF3E0), CarvoWarningOrange)
        "PREPARATION" -> Triple("Hazırlıkta", Color(0xFFE3F2FD), Color(0xFF1565C0))
        else -> Triple(vehicle.status, CarvoBackground, CarvoTextPrimary)
    }

    val kmFormatted = NumberFormat.getNumberInstance(Locale("tr", "TR")).format(vehicle.km)
    val stockDays = vehicle.daysInStock ?: 1
    val imageUrl = NetworkConfig.resolveMediaUrl(vehicle.coverImageUrl)

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = CarvoCardSurface),
        border = BorderStroke(1.dp, CarvoBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(164.dp)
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
                        Icon(
                            imageVector = Icons.Default.DirectionsCar,
                            contentDescription = null,
                            tint = CarvoGoldAccent.copy(alpha = 0.6f),
                            modifier = Modifier.size(54.dp)
                        )
                    }
                }

                // Sol Üst: Durum Rozeti
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = statusBg,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                ) {
                    Text(
                        text = statusLabel,
                        color = statusFg,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }

                // Sağ Üst: Stok Yaşı Rozeti
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = CarvoNavyDark.copy(alpha = 0.85f),
                    border = BorderStroke(1.dp, CarvoGoldAccent.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.AccessTime,
                            contentDescription = null,
                            tint = CarvoGoldAccent,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "$stockDays gün stokta",
                            color = CarvoCardSurface,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                // Sol Alt: Plaka
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = CarvoCardSurface.copy(alpha = 0.94f),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(10.dp)
                ) {
                    Text(
                        text = vehicle.plate,
                        color = CarvoNavyPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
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
                            text = "${vehicle.brand} ${vehicle.seriesModel}",
                            color = CarvoNavyPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = "${vehicle.year} • $kmFormatted km • ${vehicle.fuelType} • ${vehicle.transmission}",
                            color = CarvoTextSecondary,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Text(
                        text = formatTryCurrency(vehicle.price),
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
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocationOn,
                            contentDescription = null,
                            tint = CarvoNavyLight,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "${vehicle.resolvedDistrict}, ${vehicle.resolvedCity}",
                            color = CarvoTextSecondary,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(
                            onClick = onShare,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            border = BorderStroke(1.dp, CarvoGoldAccent),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = "Paylaş",
                                tint = CarvoNavyPrimary,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Hızlı Paylaş",
                                color = CarvoNavyPrimary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}


@Composable
private fun PortfolioExcelOptionCard(
    title: String,
    subtitle: String,
    badge: String,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = CarvoBackground,
        border = BorderStroke(1.dp, CarvoBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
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
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    color = CarvoTextSecondary,
                    fontSize = 11.sp
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = CarvoGoldLight
            ) {
                Text(
                    text = badge,
                    color = CarvoNavyDark,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    }
}
