package com.example.carvo.ui.screens.consultant

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.carvo.data.model.ConsultantVehicle
import com.example.carvo.data.model.Contract
import com.example.carvo.data.model.Customer
import com.example.carvo.ui.theme.*
import com.example.carvo.ui.viewmodel.CarvoViewModel
import com.example.carvo.ui.viewmodel.ConsultantViewModel

/**
 * Satış Danışmanı (CONSULTANT) İzole Arşiv Ekranı (3 Sekme: Araçlar, Sözleşmeler, Müşteriler)
 * GET /api/consultant/archive?tab=vehicles|contracts|customers
 * Dosya Sahibi: Nehir Akca (feat/consultant-panel)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConsultantArchiveScreen(
    viewModel: CarvoViewModel,
    consultantViewModel: ConsultantViewModel,
    onNavigateBack: () -> Unit
) {
    val archive by consultantViewModel.archive.collectAsState()
    val isLoading by consultantViewModel.isLoadingArchive.collectAsState()

    var selectedTabIndex by remember { mutableStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }

    val tabs = listOf(
        "vehicles" to "Araçlar (${archive.counts.vehicles})",
        "contracts" to "Sözleşmeler (${archive.counts.contracts})",
        "customers" to "Müşteriler (${archive.counts.customers})"
    )

    LaunchedEffect(selectedTabIndex, searchQuery) {
        consultantViewModel.fetchArchive(
            tab = tabs[selectedTabIndex].first,
            q = searchQuery
        )
    }

    Scaffold(
        containerColor = CarvoBackground,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Arşivim",
                            color = CarvoCardSurface,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )
                        Text(
                            text = "Yalnızca Kendi Kapattığınız Kayıtlar",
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
                    IconButton(
                        onClick = {
                            consultantViewModel.fetchArchive(
                                tab = tabs[selectedTabIndex].first,
                                q = searchQuery
                            )
                        }
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = "Yenile", tint = CarvoGoldAccent)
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
            // 3 Sekme
            TabRow(
                selectedTabIndex = selectedTabIndex,
                containerColor = CarvoNavyPrimary,
                contentColor = CarvoGoldAccent,
                indicator = { tabPositions ->
                    TabRowDefaults.SecondaryIndicator(
                        modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTabIndex]),
                        color = CarvoGoldAccent
                    )
                }
            ) {
                tabs.forEachIndexed { index, (_, label) ->
                    Tab(
                        selected = selectedTabIndex == index,
                        onClick = { selectedTabIndex = index },
                        text = {
                            Text(
                                text = label,
                                fontSize = 12.sp,
                                fontWeight = if (selectedTabIndex == index) FontWeight.Bold else FontWeight.Normal,
                                color = if (selectedTabIndex == index) CarvoGoldAccent else Color.White.copy(alpha = 0.72f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    )
                }
            }

            // Arama Çubuğu
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Plaka, sözleşme no veya müşteri ara...", fontSize = 13.sp) },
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

            if (isLoading && archive.vehicles.isEmpty() && archive.contracts.isEmpty() && archive.customers.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = CarvoNavyPrimary)
                }
            } else {
                when (selectedTabIndex) {
                    0 -> ArchiveVehiclesTab(archive.vehicles)
                    1 -> ArchiveContractsTab(archive.contracts)
                    else -> ArchiveCustomersTab(archive.customers)
                }
            }
        }
    }
}

@Composable
private fun ArchiveVehiclesTab(vehicles: List<ConsultantVehicle>) {
    if (vehicles.isEmpty()) {
        ArchiveEmptyState("Arşivlenmiş veya satılmış aracınız bulunmuyor.")
        return
    }
    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(vehicles, key = { it.id }) { vehicle ->
            val isSold = vehicle.status.equals("SOLD", ignoreCase = true)
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = CarvoCardSurface),
                border = BorderStroke(1.dp, CarvoBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${vehicle.year} ${vehicle.brand} ${vehicle.seriesModel}",
                            color = CarvoNavyPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (isSold) Color(0xFFE8F5E9) else CarvoBackground
                        ) {
                            Text(
                                text = if (isSold) "Satıldı" else "Arşiv",
                                color = if (isSold) CarvoSuccessGreen else CarvoTextSecondary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Plaka: ${vehicle.plate}", color = CarvoTextSecondary, fontSize = 12.sp)
                        Text(
                            text = formatTryCurrency(vehicle.soldPrice ?: vehicle.price),
                            color = CarvoGoldAccent,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 14.sp
                        )
                    }
                    if (!vehicle.buyerName.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Alıcı: ${vehicle.buyerName}",
                            color = CarvoTextPrimary,
                            fontSize = 12.sp
                        )
                    }
                    if (!vehicle.soldAt.isNullOrBlank()) {
                        Text(
                            text = "Kapanış Tarihi: ${vehicle.soldAt.take(10)}",
                            color = CarvoTextSecondary,
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ArchiveContractsTab(contracts: List<Contract>) {
    if (contracts.isEmpty()) {
        ArchiveEmptyState("Size ait düzenlenmiş sözleşme bulunmuyor.")
        return
    }
    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(contracts, key = { it.id }) { contract ->
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = CarvoCardSurface),
                border = BorderStroke(1.dp, CarvoBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = contract.contractNo,
                            color = CarvoNavyPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = CarvoGoldLight
                        ) {
                            Text(
                                text = when (contract.contractType.uppercase()) {
                                    "SALE" -> "Satış"
                                    "CONSIGNMENT" -> "Konsinye"
                                    "DEPOSIT" -> "Kapora"
                                    else -> contract.contractType
                                },
                                color = CarvoNavyDark,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Satıcı: Carvo", color = CarvoTextSecondary, fontSize = 12.sp)
                    Text("Alıcı: ${contract.buyerName}", color = CarvoTextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    contract.vehicle?.let { v ->
                        Text(
                            text = "Araç: ${v.brand} ${v.seriesModel} (${v.plate})",
                            color = CarvoTextSecondary,
                            fontSize = 12.sp
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Teslim: ${contract.deliveryDate}", color = CarvoTextSecondary, fontSize = 11.sp)
                        Text(
                            text = formatTryCurrency(contract.totalPrice),
                            color = CarvoGoldAccent,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ArchiveCustomersTab(customers: List<Customer>) {
    if (customers.isEmpty()) {
        ArchiveEmptyState("Arşivlenmiş veya kapanmış müşteriniz bulunmuyor.")
        return
    }
    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(customers, key = { it.id }) { customer ->
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = CarvoCardSurface),
                border = BorderStroke(1.dp, CarvoBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = customer.fullName,
                            color = CarvoNavyPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xFFE8F5E9)
                        ) {
                            Text(
                                text = if (customer.isArchived) "Arşivli" else "Kapatıldı",
                                color = CarvoSuccessGreen,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(customer.phone, color = CarvoTextSecondary, fontSize = 12.sp)
                    if (!customer.notes.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(customer.notes, color = CarvoTextSecondary, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun ArchiveEmptyState(message: String) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = Icons.Default.Inventory2,
                contentDescription = null,
                tint = CarvoTextSecondary,
                modifier = Modifier.size(52.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = message,
                color = CarvoTextSecondary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}
