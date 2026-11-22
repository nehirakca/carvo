package com.example.carvo.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.carvo.data.model.Vehicle
import com.example.carvo.ui.theme.*
import com.example.carvo.ui.viewmodel.CarvoViewModel
import java.text.NumberFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PortfolioScreen(
    viewModel: CarvoViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToAddListing: () -> Unit
) {
    val context = LocalContext.current
    val vehicles by viewModel.vehicles.collectAsState()
    val isLoading by viewModel.isLoadingVehicles.collectAsState()
    val currentUser by viewModel.currentUser.collectAsState()
    val currentFilter by viewModel.portfolioStatusFilter.collectAsState()

    var searchQuery by remember { mutableStateOf("") }
    var sortAscending by remember { mutableStateOf(false) }

    val filterOptions = listOf(
        "Tümü" to "ALL",
        "Satışta" to "ACTIVE",
        "Onay Bekliyor" to "PENDING_APPROVAL",
        "Kaporalı" to "RESERVED",
        "Satıldı" to "SOLD"
    )

    // Filtreleme ve sıralama
    val displayedVehicles = remember(vehicles, searchQuery, currentFilter, sortAscending) {
        vehicles
            .filter { vehicle ->
                val matchesQuery = searchQuery.isBlank() ||
                        vehicle.brand.contains(searchQuery, ignoreCase = true) ||
                        vehicle.seriesModel.contains(searchQuery, ignoreCase = true) ||
                        vehicle.plate.contains(searchQuery, ignoreCase = true)
                val matchesStatus = currentFilter == "ALL" || vehicle.status == currentFilter
                matchesQuery && matchesStatus
            }
            .sortedBy { if (sortAscending) it.price else -it.price }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Araç Portföyüm",
                        fontWeight = FontWeight.Bold,
                        color = CarvoCardSurface
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = "Geri",
                            tint = CarvoCardSurface
                        )
                    }
                },
                actions = {
                    // + YENİ EKLE ALTIN BUTONU
                    Button(
                        onClick = onNavigateToAddListing,
                        colors = ButtonDefaults.buttonColors(containerColor = CarvoGoldAccent),
                        shape = RoundedCornerShape(20.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.padding(end = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            tint = CarvoNavyDark,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "+ Yeni Ekle",
                            color = CarvoNavyDark,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = CarvoNavyPrimary
                )
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(CarvoBackground)
        ) {
            // Arama & Sıralama Çubuğu
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Marka, model veya plaka ara...", fontSize = 13.sp) },
                    leadingIcon = {
                        Icon(Icons.Default.Search, contentDescription = null, tint = CarvoNavyLight)
                    },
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

                // Sırala Butonu
                IconButton(
                    onClick = {
                        sortAscending = !sortAscending
                        Toast.makeText(
                            context,
                            if (sortAscending) "Fiyata Göre Artan" else "Fiyata Göre Azalan",
                            Toast.LENGTH_SHORT
                        ).show()
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .background(CarvoCardSurface, RoundedCornerShape(12.dp))
                ) {
                    Icon(
                        imageVector = Icons.Default.SwapVert,
                        contentDescription = "Sırala",
                        tint = CarvoGoldAccent
                    )
                }
            }

            // Statü Filtreleme Çipleri
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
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

            Spacer(modifier = Modifier.height(6.dp))

            // Yükleniyor veya Liste
            if (isLoading) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = CarvoGoldAccent)
                }
            } else if (displayedVehicles.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.DirectionsCar,
                            contentDescription = null,
                            tint = CarvoTextSecondary,
                            modifier = Modifier.size(64.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Kriterlere uygun araç bulunamadı",
                            color = CarvoTextSecondary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(displayedVehicles) { vehicle ->
                        VehicleCard(
                            vehicle = vehicle,
                            isAdmin = currentUser?.role == "ADMIN",
                            onApprove = {
                                viewModel.approveVehicle(vehicle.id) { success, msg ->
                                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun VehicleCard(
    vehicle: Vehicle,
    isAdmin: Boolean,
    onApprove: () -> Unit
) {
    val formatter = NumberFormat.getNumberInstance(Locale("tr", "TR"))
    val formattedPrice = "${formatter.format(vehicle.price)} ₺"

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = CarvoCardSurface),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Column {
            // Araç Görseli & Statü Rozetleri
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
            ) {
                AsyncImage(
                    model = vehicle.coverImageUrl ?: "https://images.unsplash.com/photo-1549399542-7e3f8b79c341?auto=format&fit=crop&w=800&q=80",
                    contentDescription = "${vehicle.brand} ${vehicle.seriesModel}",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )

                // Plaka Rozeti (Sol Üst)
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = CarvoCardSurface,
                    border = androidx.compose.foundation.BorderStroke(1.dp, CarvoNavyDark),
                    modifier = Modifier
                        .padding(12.dp)
                        .align(Alignment.TopStart)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = CarvoPlateBlue,
                            shape = RoundedCornerShape(3.dp),
                            modifier = Modifier.size(width = 14.dp, height = 18.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text("TR", color = Color.White, fontSize = 7.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = vehicle.plate,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = CarvoNavyDark
                        )
                    }
                }

                // Statü Rozeti (Sağ Üst)
                val (statusText, statusBg, statusColor) = when (vehicle.status) {
                    "ACTIVE" -> Triple("Satışta", CarvoSuccessGreen, Color.White)
                    "RESERVED" -> Triple("Kaporalı", CarvoWarningOrange, Color.White)
                    "PENDING_APPROVAL" -> Triple("Onay Bekliyor", CarvoPendingYellow, CarvoNavyDark)
                    "SOLD" -> Triple("Satıldı", Color.Gray, Color.White)
                    else -> Triple(vehicle.status, CarvoNavyLight, Color.White)
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = statusBg,
                    modifier = Modifier
                        .padding(12.dp)
                        .align(Alignment.TopEnd)
                ) {
                    Text(
                        text = statusText,
                        color = statusColor,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            // Kart Gövdesi
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${vehicle.brand} ${vehicle.seriesModel}",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = CarvoNavyPrimary
                    )
                    Text(
                        text = formattedPrice,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = CarvoGoldAccent
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                // KM, Yıl, Vites, Yakıt Bilgileri
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    VehicleSpecTag("${vehicle.year}")
                    VehicleSpecTag("${NumberFormat.getIntegerInstance().format(vehicle.km)} km")
                    VehicleSpecTag(vehicle.fuelType)
                    VehicleSpecTag(vehicle.transmission)
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Hasar Rozeti ve Alt Detay
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = CarvoNavyLight.copy(alpha = 0.1f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Shield,
                                contentDescription = null,
                                tint = CarvoNavyLight,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = vehicle.damageStatus ?: "Hatasız",
                                fontSize = 11.sp,
                                color = CarvoNavyPrimary,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    Text(
                        text = "Tramer: ${NumberFormat.getIntegerInstance().format(vehicle.tramerAmount)} ₺",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (vehicle.tramerAmount > 0) CarvoWarningOrange else CarvoSuccessGreen
                    )
                }

                // ADMIN ONAY BUTONU (Sadece Onay Bekleyen Araçlar İçin)
                if (isAdmin && vehicle.status == "PENDING_APPROVAL") {
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = onApprove,
                        colors = ButtonDefaults.buttonColors(containerColor = CarvoSuccessGreen),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color.White)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Yönetici Olarak Onayla ve Yayına Al",
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun VehicleSpecTag(text: String) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = CarvoBackground
    ) {
        Text(
            text = text,
            fontSize = 11.sp,
            color = CarvoTextSecondary,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
        )
    }
}
