package com.example.carvo.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.carvo.data.api.NetworkConfig
import com.example.carvo.data.model.Vehicle
import com.example.carvo.ui.components.*
import com.example.carvo.ui.theme.*
import com.example.carvo.ui.viewmodel.CarvoViewModel
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Locale

private enum class PortfolioSortMode(val label: String) {
    STOCK_AGE_DESC("Stokta En Uzun Bekleyen"),
    PROFIT_MARGIN_DESC("Kâr Marjı (%) Yüksek"),
    PRICE_DESC("Fiyat: Yüksekten Düşüğe"),
    PRICE_ASC("Fiyat: Düşükten Yükseğe")
}

private enum class SoldDateRange(val label: String, val days: Int?) {
    ALL("Tümü", null),
    THIS_MONTH("Bu Ay", 30),
    LAST_90("Son 90 Gün", 90)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PortfolioScreen(
    viewModel: CarvoViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToAddListing: () -> Unit,
    onNavigateToVehicleDetail: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val vehicles by viewModel.vehicles.collectAsState()
    val isLoading by viewModel.isLoadingVehicles.collectAsState()
    val currentUser by viewModel.currentUser.collectAsState()
    val currentFilter by viewModel.portfolioStatusFilter.collectAsState()
    val kpi by viewModel.portfolioKpi.collectAsState()
    val favoriteIds by viewModel.favoriteIds.collectAsState()

    val role = currentUser?.role ?: "CUSTOMER"
    val isAdmin = role == "ADMIN"
    val isCustomer = role == "CUSTOMER"

    LaunchedEffect(role) {
        if (isAdmin) viewModel.fetchPortfolioKpi()
        if (isCustomer) viewModel.filterPortfolioByStatus("ACTIVE")
    }

    var searchQuery by remember { mutableStateOf("") }
    var sortMode by remember { mutableStateOf(if (isAdmin) PortfolioSortMode.STOCK_AGE_DESC else PortfolioSortMode.PRICE_DESC) }
    var minPriceFilter by remember { mutableStateOf("") }
    var maxPriceFilter by remember { mutableStateOf("") }
    var showFilterDialog by remember { mutableStateOf(false) }
    var soldDateRange by remember { mutableStateOf(SoldDateRange.ALL) }

    // Modal state'leri
    var expenseTarget by remember { mutableStateOf<Vehicle?>(null) }
    var priceTarget by remember { mutableStateOf<Vehicle?>(null) }
    var depositTarget by remember { mutableStateOf<Vehicle?>(null) }
    var saleTarget by remember { mutableStateOf<Vehicle?>(null) }
    var archiveTarget by remember { mutableStateOf<Vehicle?>(null) }

    // Patron için 5 durum sekmesi (+ onay bekleyen varsa ek sekme)
    val pendingCount = vehicles.count { it.status == "PENDING_APPROVAL" }
    val filterOptions = remember(isAdmin, isCustomer, pendingCount) {
        if (isCustomer) {
            emptyList()
        } else if (isAdmin) {
            buildList {
                add("Tümü" to "ALL")
                add("Satışta" to "ACTIVE")
                add("Hazırlıkta" to "PREPARATION")
                add("Kapora Alındı" to "RESERVED")
                add("Satılanlar" to "SOLD")
                if (pendingCount > 0) add("Onay Bekliyor ($pendingCount)" to "PENDING_APPROVAL")
            }
        } else {
            listOf(
                "Tümü" to "ALL",
                "Satışta" to "ACTIVE",
                "Onay Bekliyor" to "PENDING_APPROVAL",
                "Kaporalı" to "RESERVED"
            )
        }
    }

    val minP = minPriceFilter.toDoubleOrNull()
    val maxP = maxPriceFilter.toDoubleOrNull()

    val displayedVehicles = remember(vehicles, searchQuery, currentFilter, sortMode, minP, maxP, soldDateRange, isCustomer) {
        val nowMs = System.currentTimeMillis()
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)

        val filtered = vehicles.filter { vehicle ->
            if (isCustomer && vehicle.status != "ACTIVE") return@filter false

            val matchesQuery = searchQuery.isBlank() ||
                vehicle.brand.contains(searchQuery, ignoreCase = true) ||
                vehicle.seriesModel.contains(searchQuery, ignoreCase = true) ||
                vehicle.plate.contains(searchQuery, ignoreCase = true)

            val matchesStatus = if (isCustomer) {
                vehicle.status == "ACTIVE"
            } else {
                currentFilter == "ALL" || vehicle.status == currentFilter
            }

            val matchesMin = minP == null || vehicle.price >= minP
            val matchesMax = maxP == null || vehicle.price <= maxP

            val matchesSoldRange = if (currentFilter == "SOLD" && soldDateRange.days != null) {
                val soldStr = vehicle.soldAt?.take(10)
                val soldMs = try { if (soldStr != null) sdf.parse(soldStr)?.time else null } catch (_: Exception) { null }
                if (soldMs != null) {
                    (nowMs - soldMs) <= soldDateRange.days!! * 24L * 60L * 60L * 1000L
                } else true
            } else true

            matchesQuery && matchesStatus && matchesMin && matchesMax && matchesSoldRange
        }

        when (sortMode) {
            PortfolioSortMode.STOCK_AGE_DESC -> filtered.sortedByDescending { it.daysInStock ?: 0 }
            PortfolioSortMode.PROFIT_MARGIN_DESC -> filtered.sortedByDescending { it.profitMarginPct ?: 0.0 }
            PortfolioSortMode.PRICE_DESC -> filtered.sortedByDescending { it.price }
            PortfolioSortMode.PRICE_ASC -> filtered.sortedBy { it.price }
        }
    }

    val formatter = NumberFormat.getNumberInstance(Locale("tr", "TR"))

    // Dialoglar
    if (showFilterDialog) {
        AlertDialog(
            onDismissRequest = { showFilterDialog = false },
            title = { Text("Gelişmiş Sıralama & Filtre", fontWeight = FontWeight.Bold, color = CarvoNavyPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Sıralama Kriteri", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = CarvoNavyPrimary)
                    PortfolioSortMode.entries.forEach { mode ->
                        if (mode == PortfolioSortMode.PROFIT_MARGIN_DESC && !isAdmin) return@forEach
                        if (mode == PortfolioSortMode.STOCK_AGE_DESC && isCustomer) return@forEach
                        FilterChip(
                            selected = sortMode == mode,
                            onClick = { sortMode = mode },
                            label = { Text(mode.label, fontSize = 12.sp) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    HorizontalDivider(color = CarvoBorder)
                    Text("Fiyat Aralığı (₺)", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = CarvoNavyPrimary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = minPriceFilter,
                            onValueChange = { minPriceFilter = it },
                            label = { Text("Min ₺", fontSize = 11.sp) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = maxPriceFilter,
                            onValueChange = { maxPriceFilter = it },
                            label = { Text("Max ₺", fontSize = 11.sp) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            },
            confirmButton = {
                Button(onClick = { showFilterDialog = false }, colors = ButtonDefaults.buttonColors(containerColor = CarvoNavyPrimary)) {
                    Text("Uygula", color = CarvoCardSurface)
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    minPriceFilter = ""
                    maxPriceFilter = ""
                    sortMode = if (isAdmin) PortfolioSortMode.STOCK_AGE_DESC else PortfolioSortMode.PRICE_DESC
                    showFilterDialog = false
                }) { Text("Sıfırla", color = CarvoTextSecondary) }
            }
        )
    }

    expenseTarget?.let { target ->
        AddExpenseDialog(
            vehicle = target,
            onDismiss = { expenseTarget = null },
            onConfirm = { cat, amt, desc ->
                viewModel.addVehicleExpense(target.id, cat, amt, desc) { ok, msg ->
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                    if (ok) expenseTarget = null
                }
            }
        )
    }

    priceTarget?.let { target ->
        UpdatePriceDialog(
            vehicle = target,
            onDismiss = { priceTarget = null },
            onConfirm = { newPrice ->
                viewModel.updateVehiclePrice(target.id, newPrice) { ok, msg ->
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                    if (ok) priceTarget = null
                }
            }
        )
    }

    depositTarget?.let { target ->
        DepositDialog(
            vehicle = target,
            onDismiss = { depositTarget = null },
            onConfirmDeposit = { amt, note ->
                viewModel.updateVehicleStatus(target.id, "RESERVED", amt, note) { ok, msg ->
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                    if (ok) depositTarget = null
                }
            },
            onOpenSaleClosure = {
                depositTarget = null
                saleTarget = target
            },
            onChangeStatus = { newStatus ->
                viewModel.updateVehicleStatus(target.id, newStatus) { ok, msg ->
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                    if (ok) depositTarget = null
                }
            }
        )
    }

    saleTarget?.let { target ->
        CloseSaleDialog(
            vehicle = target,
            onDismiss = { saleTarget = null },
            onConfirmSale = { req ->
                viewModel.closeVehicleSale(target.id, req) { ok, msg ->
                    Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                    if (ok) saleTarget = null
                }
            }
        )
    }

    archiveTarget?.let { target ->
        SoldVehicleArchiveDialog(vehicle = target, onDismiss = { archiveTarget = null })
    }

    val screenTitle = when (role) {
        "ADMIN" -> "Araç Portföyüm"
        "CONSULTANT" -> "Aktif Araç Listesi"
        else -> "Carvo Showroom"
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = screenTitle,
                        fontWeight = FontWeight.Bold,
                        color = CarvoCardSurface
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Geri", tint = CarvoCardSurface)
                    }
                },
                actions = {
                    if (!isCustomer) {
                        Button(
                            onClick = onNavigateToAddListing,
                            colors = ButtonDefaults.buttonColors(containerColor = CarvoGoldAccent),
                            shape = RoundedCornerShape(20.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.padding(end = 8.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, tint = CarvoNavyDark, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Yeni Ekle", color = CarvoNavyDark, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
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
            // KATMAN 1: PATRON ÜST KPI ÖZET KARTLARI
            if (isAdmin && kpi != null) {
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp, bottom = 4.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        KpiMetricCard(
                            title = "Aktif Stok",
                            mainValue = "${kpi!!.activeCount} Araç",
                            subLine1 = "Maliyet: ${formatter.format(kpi!!.activeTotalCost)} ₺",
                            subLine2 = "Piyasa: ${formatter.format(kpi!!.activeMarketValue)} ₺",
                            accentColor = CarvoNavyPrimary
                        )
                    }
                    item {
                        KpiMetricCard(
                            title = "Hazırlıkta",
                            mainValue = "${kpi!!.preparationCount} Araç",
                            subLine1 = "Masraf: ${formatter.format(kpi!!.preparationTotalExpense)} ₺",
                            subLine2 = "Ekspertiz / Bakım / Kuaför",
                            accentColor = CarvoWarningOrange
                        )
                    }
                    item {
                        KpiMetricCard(
                            title = "Bu Ay Satılan & Net Kâr",
                            mainValue = "${kpi!!.monthlySoldCount} Satış",
                            subLine1 = "Ciro: ${formatter.format(kpi!!.monthlyTurnover)} ₺",
                            subLine2 = "Net Kâr: +${formatter.format(kpi!!.monthlyNetProfit)} ₺",
                            accentColor = CarvoSuccessGreen
                        )
                    }
                }
            }

            // KATMAN 2: ARAMA, GELİŞMİŞ FİLTRE VE DURUM SEKMELERİ
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Marka, model veya plaka ara...", fontSize = 13.sp) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = CarvoNavyLight) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = CarvoCardSurface,
                        unfocusedContainerColor = CarvoCardSurface,
                        focusedBorderColor = CarvoNavyPrimary,
                        unfocusedBorderColor = CarvoBorder
                    ),
                    singleLine = true
                )

                Spacer(modifier = Modifier.width(8.dp))

                IconButton(
                    onClick = { showFilterDialog = true },
                    modifier = Modifier
                        .size(48.dp)
                        .background(CarvoCardSurface, RoundedCornerShape(12.dp))
                ) {
                    Icon(Icons.Default.Tune, contentDescription = "Sırala & Filtrele", tint = CarvoGoldAccent)
                }
            }

            if (filterOptions.isNotEmpty()) {
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filterOptions) { (label, statusKey) ->
                        val isSelected = currentFilter == statusKey
                        FilterChip(
                            selected = isSelected,
                            onClick = { viewModel.filterPortfolioByStatus(statusKey) },
                            label = {
                                Text(
                                    text = label,
                                    fontSize = 12.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CarvoNavyPrimary,
                                selectedLabelColor = CarvoCardSurface,
                                containerColor = CarvoCardSurface,
                                labelColor = CarvoTextPrimary
                            )
                        )
                    }
                }
            }

            // KATMAN 4 ÜST ÖZETİ: Satılanlar sekmesi aktifken tarih filtresi & satış özeti
            if (isAdmin && currentFilter == "SOLD") {
                val soldCount = displayedVehicles.size
                val soldTotalProfit = displayedVehicles.sumOf { it.estimatedNetProfit ?: 0.0 }
                val avgDays = if (soldCount > 0) displayedVehicles.mapNotNull { it.daysInStock }.average() else 0.0

                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        SoldDateRange.entries.forEach { range ->
                            FilterChip(
                                selected = soldDateRange == range,
                                onClick = { soldDateRange = range },
                                label = { Text(range.label, fontSize = 11.sp) }
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = CarvoNavyPrimary,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Satılan: $soldCount Araç", color = CarvoCardSurface, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Text("Net Kâr: +${formatter.format(soldTotalProfit)} ₺", color = CarvoGoldAccent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Text("Ort: ${String.format(Locale.US, "%.1f", avgDays)} gün", color = CarvoCardSurface, fontSize = 11.sp)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            if (isLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = CarvoGoldAccent)
                }
            } else if (displayedVehicles.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.DirectionsCar, contentDescription = null, tint = CarvoTextSecondary, modifier = Modifier.size(60.dp))
                        Spacer(modifier = Modifier.height(10.dp))
                        Text("Kriterlere uygun araç bulunamadı", color = CarvoTextSecondary, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(displayedVehicles, key = { it.id }) { vehicle ->
                        if (vehicle.status == "SOLD" && isAdmin) {
                            SoldVehicleCard(
                                vehicle = vehicle,
                                onClick = { onNavigateToVehicleDetail(vehicle.id) },
                                onOpenArchive = { archiveTarget = vehicle },
                                onOpenTradeInVehicle = { tradeId -> onNavigateToVehicleDetail(tradeId) },
                                onCallBuyer = { phone ->
                                    context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone")))
                                }
                            )
                        } else {
                            ActivePortfolioCard(
                                vehicle = vehicle,
                                role = role,
                                isFavorite = favoriteIds.contains(vehicle.id),
                                onToggleFavorite = { viewModel.toggleFavorite(vehicle.id) },
                                onClick = { onNavigateToVehicleDetail(vehicle.id) },
                                onApprove = {
                                    viewModel.approveVehicle(vehicle.id) { _, msg ->
                                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                    }
                                },
                                onAddExpense = { expenseTarget = vehicle },
                                onUpdatePrice = { priceTarget = vehicle },
                                onDepositOrSell = { depositTarget = vehicle },
                                onShareWhatsApp = {
                                    val shareMsg = buildString {
                                        append("*CARVO OTOMOTİV • ARAÇ KARTI*\n")
                                        append("🚗 ${vehicle.brand} ${vehicle.seriesModel} (${vehicle.year})\n")
                                        append("📍 Konum: ${vehicle.locationDistrict ?: "Maslak"}, ${vehicle.locationCity ?: "İstanbul"}\n")
                                        append("🛣️ KM: ${NumberFormat.getIntegerInstance().format(vehicle.km)} km | ${vehicle.fuelType} | ${vehicle.transmission}\n")
                                        append("🛡️ Ekspertiz: ${vehicle.damageStatus ?: "Hatasız"}\n")
                                        append("💰 Fiyat: ${formatter.format(vehicle.price)} ₺")
                                    }
                                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, shareMsg)
                                    }
                                    context.startActivity(Intent.createChooser(sendIntent, "İlan / Ekspertiz Paylaş"))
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
private fun KpiMetricCard(
    title: String,
    mainValue: String,
    subLine1: String,
    subLine2: String,
    accentColor: Color
) {
    Card(
        modifier = Modifier.width(205.dp),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = CarvoCardSurface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.25f))
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(title, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = accentColor)
            Spacer(modifier = Modifier.height(2.dp))
            Text(mainValue, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, color = CarvoNavyPrimary)
            Spacer(modifier = Modifier.height(4.dp))
            Text(subLine1, fontSize = 10.sp, color = CarvoTextSecondary)
            Text(subLine2, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = accentColor)
        }
    }
}

@Composable
private fun ActivePortfolioCard(
    vehicle: Vehicle,
    role: String,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onClick: () -> Unit,
    onApprove: () -> Unit,
    onAddExpense: () -> Unit,
    onUpdatePrice: () -> Unit,
    onDepositOrSell: () -> Unit,
    onShareWhatsApp: () -> Unit
) {
    val isAdmin = role == "ADMIN"
    val formatter = NumberFormat.getNumberInstance(Locale("tr", "TR"))
    val formattedPrice = "${formatter.format(vehicle.price)} ₺"
    val resolvedImg = NetworkConfig.resolveMediaUrl(vehicle.coverImageUrl)
        ?: "https://images.unsplash.com/photo-1549399542-7e3f8b79c341?auto=format&fit=crop&w=800&q=80"

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = CarvoCardSurface),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Column {
            Box(modifier = Modifier.fillMaxWidth().height(175.dp)) {
                AsyncImage(
                    model = resolvedImg,
                    contentDescription = "${vehicle.brand} ${vehicle.seriesModel}",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )

                // Plaka Rozeti (Sol Üst)
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = CarvoCardSurface,
                    border = BorderStroke(1.dp, CarvoNavyDark),
                    modifier = Modifier.padding(10.dp).align(Alignment.TopStart)
                ) {
                    Row(modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                        Surface(color = CarvoPlateBlue, shape = RoundedCornerShape(3.dp), modifier = Modifier.size(width = 14.dp, height = 18.dp)) {
                            Box(contentAlignment = Alignment.Center) { Text("TR", color = Color.White, fontSize = 7.sp, fontWeight = FontWeight.Bold) }
                        }
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(vehicle.plate, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = CarvoNavyDark)
                    }
                }

                // Sağ Üst: Statü + Favori Kalp
                Row(
                    modifier = Modifier.padding(10.dp).align(Alignment.TopEnd),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val (statusText, statusBg, statusColor) = when (vehicle.status) {
                        "ACTIVE" -> Triple("Satışta", CarvoSuccessGreen, Color.White)
                        "PREPARATION" -> Triple("Hazırlıkta", Color(0xFF0284C7), Color.White)
                        "RESERVED" -> Triple("Kapora Alındı", CarvoWarningOrange, Color.White)
                        "PENDING_APPROVAL" -> Triple("Onay Bekliyor", CarvoPendingYellow, CarvoNavyDark)
                        "SOLD" -> Triple("Satıldı", Color.Gray, Color.White)
                        else -> Triple(vehicle.status, CarvoNavyLight, Color.White)
                    }

                    Surface(shape = RoundedCornerShape(12.dp), color = statusBg) {
                        Text(statusText, color = statusColor, fontWeight = FontWeight.Bold, fontSize = 11.sp, modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp))
                    }

                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color.Black.copy(alpha = 0.55f),
                        modifier = Modifier.size(30.dp).clickable { onToggleFavorite() }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                contentDescription = "Favori",
                                tint = if (isFavorite) Color(0xFFFF5252) else Color.White,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                }

                // Sol Alt: Stok Yaşı Sayacı (Müşteri dışındakiler için)
                if (role != "CUSTOMER" && vehicle.daysInStock != null) {
                    val isOld = vehicle.daysInStock >= 30
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (isOld) Color(0xFFC62828) else Color.Black.copy(alpha = 0.68f),
                        modifier = Modifier.padding(10.dp).align(Alignment.BottomStart)
                    ) {
                        Text(
                            text = "⏱ ${vehicle.daysInStock} gündür stokta",
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = "${vehicle.brand} ${vehicle.seriesModel}",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = CarvoNavyPrimary
                )
                Spacer(modifier = Modifier.height(6.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    val cityDist = vehicle.cityDistrict ?: "${vehicle.locationCity ?: "İstanbul"}/${vehicle.locationDistrict ?: "Maslak"}"
                    VehicleSpecTag("${vehicle.year}")
                    VehicleSpecTag("${NumberFormat.getIntegerInstance().format(vehicle.km)} km")
                    VehicleSpecTag(vehicle.fuelType)
                    VehicleSpecTag("📍 $cityDist")
                }

                Spacer(modifier = Modifier.height(10.dp))

                // KATMAN 3: PATRON FİNANSAL SATIR (Alış + Masraf = Toplam Maliyet, Hedef Satış, Tahmini Net Kâr)
                if (isAdmin && vehicle.costPrice != null) {
                    val cost = vehicle.costPrice
                    val exp = vehicle.totalExpenses ?: 0.0
                    val totalCost = vehicle.totalCost ?: (cost + exp)
                    val profit = vehicle.estimatedNetProfit ?: (vehicle.price - totalCost)
                    val margin = vehicle.profitMarginPct ?: 0.0

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = CarvoBackground,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = "Alış: ${formatter.format(cost)} ₺ + Masraf: ${formatter.format(exp)} ₺ = Toplam Maliyet: ${formatter.format(totalCost)} ₺",
                                fontSize = 10.sp,
                                color = CarvoTextSecondary
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Hedef: $formattedPrice", fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = CarvoGoldAccent)
                                Text(
                                    text = "Tahmini Net Kâr: ${if (profit >= 0) "+" else ""}${formatter.format(profit)} ₺ (%$margin)",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (profit >= 0) CarvoSuccessGreen else Color(0xFFC62828)
                                )
                            }
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(formattedPrice, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold, color = CarvoGoldAccent)
                        Text(
                            text = if (vehicle.tramerAmount > 0) "Tramer: ${formatter.format(vehicle.tramerAmount)} ₺" else "Tramersiz",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (vehicle.tramerAmount > 0) CarvoWarningOrange else CarvoSuccessGreen
                        )
                    }
                }

                // KATMAN 3: PATRON 4 HIZLI AKSİYON BUTONU
                if (isAdmin) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        QuickCardActionButton("+ Masraf", Icons.Default.AddCard, Modifier.weight(1f), onAddExpense)
                        QuickCardActionButton("Fiyat", Icons.Default.Edit, Modifier.weight(0.9f), onUpdatePrice)
                        QuickCardActionButton("Satıldı", Icons.Default.Sell, Modifier.weight(1f), onDepositOrSell)
                        QuickCardActionButton("WhatsApp", Icons.Default.Share, Modifier.weight(1.1f), onShareWhatsApp)
                    }
                }

                if (isAdmin && vehicle.status == "PENDING_APPROVAL") {
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = onApprove,
                        colors = ButtonDefaults.buttonColors(containerColor = CarvoSuccessGreen),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Yönetici Olarak Onayla ve Yayına Al", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickCardActionButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = CarvoNavyPrimary.copy(alpha = 0.08f),
        border = BorderStroke(0.8.dp, CarvoNavyPrimary.copy(alpha = 0.2f)),
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = label, tint = CarvoNavyPrimary, modifier = Modifier.size(13.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(label, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = CarvoNavyPrimary, maxLines = 1)
        }
    }
}

@Composable
private fun SoldVehicleCard(
    vehicle: Vehicle,
    onClick: () -> Unit,
    onOpenArchive: () -> Unit,
    onOpenTradeInVehicle: (String) -> Unit,
    onCallBuyer: (String) -> Unit
) {
    val formatter = NumberFormat.getNumberInstance(Locale("tr", "TR"))
    val totalCost = vehicle.totalCost ?: vehicle.costPrice ?: 0.0
    val soldPrice = vehicle.soldPrice ?: vehicle.price
    val netProfit = vehicle.estimatedNetProfit ?: (soldPrice - totalCost)
    val paymentLabel = when (vehicle.paymentMethod) {
        "CASH_TRANSFER" -> "Nakit / Havale"
        "CREDIT" -> "Taşıt Kredisi"
        "TRADE_IN_CASH" -> "Takas + Nakit"
        "INSTALLMENT" -> "Vadeli (Kalan: ${formatter.format(vehicle.remainingBalance ?: 0.0)} ₺)"
        else -> "Nakit / Havale"
    }

    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = CarvoCardSurface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("${vehicle.brand} ${vehicle.seriesModel}", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = CarvoNavyPrimary)
                    Text("${vehicle.plate} • ${vehicle.year}", fontSize = 11.sp, color = CarvoTextSecondary)
                }
                Surface(shape = RoundedCornerShape(10.dp), color = CarvoSuccessGreen) {
                    Text(
                        text = "${vehicle.daysInStock ?: 14} günde satıldı",
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Surface(shape = RoundedCornerShape(10.dp), color = CarvoBackground, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text(
                        text = "Toplam Maliyet: ${formatter.format(totalCost)} ₺ → Satış: ${formatter.format(soldPrice)} ₺",
                        fontSize = 11.sp,
                        color = CarvoNavyPrimary
                    )
                    Text(
                        text = "Gerçekleşen Net Kâr: ${if (netProfit >= 0) "+" else ""}${formatter.format(netProfit)} ₺",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (netProfit >= 0) CarvoSuccessGreen else Color(0xFFC62828)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Alıcı: ${vehicle.buyerName ?: "Belirtilmedi"}", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = CarvoNavyPrimary)
                    Text("Satış: ${vehicle.soldAt?.take(10) ?: "-"} • $paymentLabel", fontSize = 11.sp, color = CarvoTextSecondary)
                }
                if (!vehicle.buyerPhone.isNullOrBlank()) {
                    IconButton(onClick = { onCallBuyer(vehicle.buyerPhone) }) {
                        Icon(Icons.Default.Phone, contentDescription = "Alıcıyı Ara", tint = CarvoGoldAccent)
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = onOpenArchive,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.FolderCopy, contentDescription = null, modifier = Modifier.size(15.dp), tint = CarvoNavyPrimary)
                    Spacer(modifier = Modifier.width(5.dp))
                    Text("Ekspertiz & Masraf Arşivi", fontSize = 11.sp, color = CarvoNavyPrimary)
                }

                if (!vehicle.tradeInVehicleId.isNullOrBlank()) {
                    Button(
                        onClick = { onOpenTradeInVehicle(vehicle.tradeInVehicleId) },
                        colors = ButtonDefaults.buttonColors(containerColor = CarvoGoldAccent),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("Takas Aracı →", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = CarvoNavyDark)
                    }
                }
            }
        }
    }
}

@Composable
fun VehicleSpecTag(text: String) {
    Surface(shape = RoundedCornerShape(6.dp), color = CarvoBackground) {
        Text(
            text = text,
            fontSize = 11.sp,
            color = CarvoTextSecondary,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
        )
    }
}
