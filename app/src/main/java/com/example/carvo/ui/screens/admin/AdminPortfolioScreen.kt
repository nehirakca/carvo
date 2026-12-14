package com.example.carvo.ui.screens.admin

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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.carvo.data.model.AdminCloseSaleRequest
import com.example.carvo.data.model.AdminVehicleItem
import com.example.carvo.data.util.ArchiveExportHelper
import com.example.carvo.data.util.DownloadedExportFile
import com.example.carvo.ui.viewmodel.AdminViewModel
import com.example.carvo.ui.viewmodel.CarvoViewModel
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale

private fun formatTl(amount: Double): String {
    val nf = NumberFormat.getNumberInstance(Locale.forLanguageTag("tr-TR"))
    nf.maximumFractionDigits = 0
    return "${nf.format(amount)} ₺"
}

/**
 * İşletme Sahibi (ADMIN) Araç Portföyü — /api/admin/vehicles bağlı
 * Dosya Sahibi: Nazife Boharalı (feat/admin-panel)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminPortfolioScreen(
    viewModel: CarvoViewModel,
    adminViewModel: AdminViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToAddListing: () -> Unit,
    onNavigateToVehicleDetail: (String) -> Unit,
    onNavigateToContract: () -> Unit = {}
) {
    val vehicles by adminViewModel.vehicles.collectAsState()
    val kpi by adminViewModel.kpi.collectAsState()
    val consultants by adminViewModel.consultants.collectAsState()
    val isLoading by adminViewModel.isLoading.collectAsState()
    val statusMessage by adminViewModel.statusMessage.collectAsState()

    var selectedStatus by remember { mutableStateOf("ALL") }
    var selectedConsultantId by remember { mutableStateOf<String?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var vehicleToCloseSale by remember { mutableStateOf<AdminVehicleItem?>(null) }
    var showExcelOptions by remember { mutableStateOf(false) }
    var exportingExcel by remember { mutableStateOf(false) }
    var downloadedExcel by remember { mutableStateOf<DownloadedExportFile?>(null) }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        adminViewModel.loadVehicles()
    }

    LaunchedEffect(statusMessage) {
        statusMessage?.let {
            snackbarHostState.showSnackbar(it)
            adminViewModel.clearMessage()
        }
    }

    val filteredVehicles = remember(vehicles, selectedStatus, selectedConsultantId, searchQuery) {
        vehicles.filter { v ->
            val matchStatus = selectedStatus == "ALL" || v.status.equals(selectedStatus, ignoreCase = true)
            val matchConsultant = selectedConsultantId == null || v.consultant?.id == selectedConsultantId
            val q = searchQuery.trim().lowercase()
            val matchQuery = q.isEmpty() ||
                v.brand.lowercase().contains(q) ||
                v.seriesModel.lowercase().contains(q) ||
                v.plate.lowercase().contains(q) ||
                (v.consultant?.fullName?.lowercase()?.contains(q) == true)
            matchStatus && matchConsultant && matchQuery
        }
    }

    if (showExcelOptions) {
        PortfolioExcelOptionsDialog(
            onDismiss = { showExcelOptions = false },
            onSelectScope = { scopeKey ->
                showExcelOptions = false
                scope.launch {
                    exportingExcel = true
                    val res = ArchiveExportHelper.downloadPortfolioExcel(context, scopeKey)
                    exportingExcel = false
                    res.onSuccess { file ->
                        downloadedExcel = file
                    }.onFailure { err ->
                        snackbarHostState.showSnackbar("Excel indirilemedi: ${err.localizedMessage}")
                    }
                }
            }
        )
    }

    if (downloadedExcel != null) {
        ExcelDownloadedDialog(
            exported = downloadedExcel!!,
            onDismiss = { downloadedExcel = null },
            onShare = { ArchiveExportHelper.shareFile(context, downloadedExcel!!) },
            onOpen = { ArchiveExportHelper.openFile(context, downloadedExcel!!) }
        )
    }

    if (vehicleToCloseSale != null) {
        val targetVehicle = vehicleToCloseSale!!
        AdminCloseSaleDialog(
            vehicle = targetVehicle,
            onDismiss = { vehicleToCloseSale = null },
            onConfirm = { req ->
                viewModel.setPendingContractDraft(
                    CarvoViewModel.PendingContractDraft(
                        vehicleId = targetVehicle.id,
                        buyerName = req.buyerName,
                        buyerPhone = req.buyerPhone,
                        contractPrice = req.finalSalePrice,
                        notaryNote = req.notaryNote
                    )
                )
                vehicleToCloseSale = null
                onNavigateToContract()
            }
        )
    }

    Scaffold(
        containerColor = Color(0xFFF4F6F9),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text("Araç Portföyüm", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri", tint = Color.White)
                    }
                },
                actions = {
                    Button(
                        onClick = { if (!exportingExcel) showExcelOptions = true },
                        enabled = !exportingExcel,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFC59B27),
                            contentColor = Color(0xFF1B263B)
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        if (exportingExcel) {
                            CircularProgressIndicator(
                                color = Color(0xFF1B263B),
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(15.dp)
                            )
                        } else {
                            Icon(Icons.Default.TableChart, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Excel", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    IconButton(onClick = onNavigateToAddListing) {
                        Icon(Icons.Default.AddCircleOutline, contentDescription = "İlan Ekle", tint = Color(0xFFE5C158))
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
            // Patron KPI Şeridi
            kpi?.let { summary ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF1B263B))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AdminKpiMiniCard("Aktif Stok", "${summary.activeCount} Araç", Modifier.weight(1f))
                    AdminKpiMiniCard("Onay Bekleyen", "${summary.pendingApprovalCount}", Modifier.weight(1f))
                    AdminKpiMiniCard("Aylık Net Kâr", formatTl(summary.monthlyNetProfit), Modifier.weight(1.3f))
                }
            }

            // Arama Kutusu
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Marka, model, plaka veya danışman ara...", fontSize = 13.sp) },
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

            // Statü Filtreleri
            val statuses = listOf(
                "ALL" to "Tümü",
                "PENDING_APPROVAL" to "Onay Bekleyen",
                "ACTIVE" to "Aktif",
                "PREPARATION" to "Hazırlıkta",
                "RESERVED" to "Kaporalı",
                "SOLD" to "Satıldı"
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                statuses.forEach { (code, label) ->
                    FilterChip(
                        selected = selectedStatus == code,
                        onClick = { selectedStatus = code },
                        label = { Text(label, fontSize = 12.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Color(0xFF1B263B),
                            selectedLabelColor = Color(0xFFE5C158)
                        )
                    )
                }
            }

            // Danışman Filtresi (Opsiyonel)
            if (consultants.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 14.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = selectedConsultantId == null,
                        onClick = { selectedConsultantId = null },
                        label = { Text("Tüm Danışmanlar", fontSize = 11.sp) }
                    )
                    consultants.forEach { c ->
                        FilterChip(
                            selected = selectedConsultantId == c.id,
                            onClick = { selectedConsultantId = if (selectedConsultantId == c.id) null else c.id },
                            label = { Text(c.fullName, fontSize = 11.sp) }
                        )
                    }
                }
            }

            if (isLoading && vehicles.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = Color(0xFFC59B27))
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(filteredVehicles, key = { it.id }) { vehicle ->
                        AdminVehicleCard(
                            vehicle = vehicle,
                            resolvedImageUrl = adminViewModel.resolveImageUrl(vehicle.coverImageUrl),
                            onClick = { onNavigateToVehicleDetail(vehicle.id) },
                            onApprove = { adminViewModel.approveVehicle(vehicle.id) },
                            onCloseSale = { vehicleToCloseSale = vehicle }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminKpiMiniCard(title: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = Color.White.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, Color(0xFFC59B27).copy(alpha = 0.35f))
    ) {
        Column(modifier = Modifier.padding(8.dp)) {
            Text(title, color = Color(0xFFCBD5E1), fontSize = 10.sp)
            Text(value, color = Color(0xFFE5C158), fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        }
    }
}

@Composable
private fun AdminVehicleCard(
    vehicle: AdminVehicleItem,
    resolvedImageUrl: String?,
    onClick: () -> Unit,
    onApprove: () -> Unit,
    onCloseSale: () -> Unit
) {
    val statusBadge = when (vehicle.status) {
        "PENDING_APPROVAL" -> "Onay Bekliyor" to Color(0xFFD97706)
        "ACTIVE" -> "Aktif / Satışta" to Color(0xFF16A34A)
        "RESERVED" -> "Kaporalı" to Color(0xFF2563EB)
        "PREPARATION" -> "Hazırlıkta" to Color(0xFF7C3AED)
        "SOLD" -> "Satıldı" to Color(0xFF475569)
        else -> vehicle.status to Color(0xFF64748B)
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp)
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
                            modifier = Modifier.size(44.dp)
                        )
                    }
                }
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp),
                    shape = RoundedCornerShape(8.dp),
                    color = Color.White
                ) {
                    Text(
                        text = vehicle.plate,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.5.sp,
                        color = Color(0xFF1B263B),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp),
                    shape = RoundedCornerShape(8.dp),
                    color = statusBadge.second
                ) {
                    Text(
                        text = statusBadge.first,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(10.dp),
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0xFF1B263B).copy(alpha = 0.85f)
                ) {
                    Text(
                        text = "${vehicle.daysInStock} gün stokta",
                        color = Color(0xFFE5C158),
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = "${vehicle.brand} ${vehicle.seriesModel}",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF1B263B),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${vehicle.year} • ${vehicle.km} km • ${vehicle.fuelType} • ${vehicle.transmission}",
                    fontSize = 12.sp,
                    color = Color(0xFF64748B)
                )

                Spacer(modifier = Modifier.height(10.dp))

                // İşletme Sahibi Finansal Maliyet / Kâr Şeridi
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFFF8FAFC),
                    border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Alış + Masraf", fontSize = 10.sp, color = Color(0xFF64748B))
                            Text(
                                formatTl(vehicle.totalCost),
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF1E293B)
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Hedef Satış", fontSize = 10.sp, color = Color(0xFF64748B))
                            Text(
                                formatTl(vehicle.price),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFC59B27)
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Tahmini Net Kâr", fontSize = 10.sp, color = Color(0xFF64748B))
                            Text(
                                formatTl(vehicle.estimatedNetProfit),
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (vehicle.estimatedNetProfit >= 0) Color(0xFF16A34A) else Color(0xFFDC2626)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Danışman: ${vehicle.consultant?.fullName ?: "Merkez"}",
                        fontSize = 11.5.sp,
                        color = Color(0xFF475569)
                    )

                    if (vehicle.status == "PENDING_APPROVAL") {
                        Button(
                            onClick = onApprove,
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF16A34A)),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Onayla", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    } else if (vehicle.status != "SOLD") {
                        OutlinedButton(
                            onClick = onCloseSale,
                            border = BorderStroke(1.dp, Color(0xFF1B263B)),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Satıldı Kapat", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF1B263B))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminCloseSaleDialog(
    vehicle: AdminVehicleItem,
    onDismiss: () -> Unit,
    onConfirm: (AdminCloseSaleRequest) -> Unit
) {
    var buyerName by remember { mutableStateOf("") }
    var buyerPhone by remember { mutableStateOf("") }
    var finalPrice by remember { mutableStateOf(vehicle.price.toLong().toString()) }
    var notaryNote by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                "Satış Kapanışı — ${vehicle.brand} ${vehicle.seriesModel}",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = buyerName,
                    onValueChange = { buyerName = it },
                    label = { Text("Alıcı Ad Soyad *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = buyerPhone,
                    onValueChange = { buyerPhone = it },
                    label = { Text("Alıcı Telefon") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = finalPrice,
                    onValueChange = { finalPrice = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Gerçekleşen Satış Fiyatı (₺) *") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notaryNote,
                    onValueChange = { notaryNote = it },
                    label = { Text("Noter / Teslimat Notu") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val priceVal = finalPrice.toDoubleOrNull() ?: 0.0
                    if (buyerName.isNotBlank() && priceVal > 0) {
                        onConfirm(
                            AdminCloseSaleRequest(
                                buyerName = buyerName.trim(),
                                buyerPhone = buyerPhone.trim().ifEmpty { null },
                                finalSalePrice = priceVal,
                                notaryNote = notaryNote.trim().ifEmpty { null }
                            )
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1B263B))
            ) {
                Text("Sözleşme Hazırla", color = Color(0xFFE5C158), fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Vazgeç") }
        }
    )
}
