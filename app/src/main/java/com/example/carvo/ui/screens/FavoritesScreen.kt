package com.example.carvo.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.carvo.data.api.NetworkConfig
import com.example.carvo.ui.components.CarvoBottomBar
import com.example.carvo.ui.components.resolveVehicleCoordinates
import com.example.carvo.ui.theme.*
import com.example.carvo.ui.viewmodel.CarvoViewModel
import java.text.NumberFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FavoritesScreen(
    viewModel: CarvoViewModel,
    onNavigateTab: (String) -> Unit,
    onNavigateToPortfolio: () -> Unit,
    onNavigateToVehicleDetail: (String) -> Unit,
    onNavigateToAppointment: (String) -> Unit
) {
    val context = LocalContext.current
    val vehicles by viewModel.vehicles.collectAsState()
    val favoriteIds by viewModel.favoriteIds.collectAsState()
    val notifications by viewModel.notifications.collectAsState()
    val currentUser by viewModel.currentUser.collectAsState()

    val unreadCount = notifications.count { !it.isRead }
    val favVehicles = remember(vehicles, favoriteIds) {
        vehicles.filter { favoriteIds.contains(it.id) }
    }
    val formatter = NumberFormat.getNumberInstance(Locale("tr", "TR"))

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Favori Araçlarım (${favVehicles.size})", fontWeight = FontWeight.Bold, color = CarvoCardSurface) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = CarvoNavyPrimary)
            )
        },
        bottomBar = {
            CarvoBottomBar(
                currentRoute = "favorites",
                unreadNotificationCount = unreadCount,
                onNavigateTab = onNavigateTab
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(CarvoBackground)
        ) {
            if (favVehicles.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Default.FavoriteBorder, contentDescription = null, tint = CarvoGoldAccent, modifier = Modifier.size(64.dp))
                        Text("Henüz favori aracınız yok", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = CarvoNavyPrimary)
                        Text(
                            text = "Showroom veya portföy kartlarındaki kalp ikonuna dokunarak beğendiğiniz araçları buraya ekleyebilirsiniz.",
                            fontSize = 12.sp,
                            color = CarvoTextSecondary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Button(
                            onClick = onNavigateToPortfolio,
                            colors = ButtonDefaults.buttonColors(containerColor = CarvoNavyPrimary),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = if (currentUser?.role == "CUSTOMER") "Carvo Showroom’a Git" else "Araç Portföyüne Git",
                                color = CarvoCardSurface,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(favVehicles, key = { it.id }) { vehicle ->
                        val img = NetworkConfig.resolveMediaUrl(vehicle.coverImageUrl)
                            ?: "https://images.unsplash.com/photo-1549399542-7e3f8b79c341?auto=format&fit=crop&w=800&q=80"

                        Card(
                            modifier = Modifier.fillMaxWidth().clickable { onNavigateToVehicleDetail(vehicle.id) },
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = CarvoCardSurface),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                        ) {
                            Column {
                                Box(modifier = Modifier.fillMaxWidth().height(150.dp)) {
                                    AsyncImage(model = img, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                    IconButton(
                                        onClick = {
                                            viewModel.toggleFavorite(vehicle.id) { _, msg ->
                                                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                            }
                                        },
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(8.dp)
                                            .background(Color.Black.copy(alpha = 0.55f), RoundedCornerShape(50))
                                    ) {
                                        Icon(Icons.Default.Favorite, contentDescription = "Kaldır", tint = Color(0xFFFF5252))
                                    }
                                }
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("${vehicle.brand} ${vehicle.seriesModel}", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = CarvoNavyPrimary)
                                    Text(
                                        text = "${vehicle.year} • ${NumberFormat.getIntegerInstance().format(vehicle.km)} km • 📍 ${vehicle.locationDistrict ?: "Maslak"}, ${vehicle.locationCity ?: "İstanbul"}",
                                        fontSize = 11.sp,
                                        color = CarvoTextSecondary
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("${formatter.format(vehicle.price)} ₺", fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, color = CarvoGoldAccent)
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            OutlinedButton(
                                                onClick = {
                                                    val (lat, lng) = resolveVehicleCoordinates(
                                                        lat = vehicle.resolvedLatitude,
                                                        lng = vehicle.resolvedLongitude,
                                                        city = vehicle.locationCity,
                                                        district = vehicle.locationDistrict
                                                    )
                                                    val label = Uri.encode("${vehicle.locationDistrict ?: "Maslak"}, ${vehicle.locationCity ?: "İstanbul"}")
                                                    try {
                                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("geo:$lat,$lng?q=$lat,$lng($label)")))
                                                    } catch (_: Exception) {
                                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.openstreetmap.org/?mlat=$lat&mlon=$lng#map=16/$lat/$lng")))
                                                    }
                                                },
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                                shape = RoundedCornerShape(8.dp)
                                            ) {
                                                Text("Yol Tarifi", fontSize = 11.sp, color = CarvoNavyPrimary)
                                            }
                                            Button(
                                                onClick = { onNavigateToAppointment(vehicle.id) },
                                                colors = ButtonDefaults.buttonColors(containerColor = CarvoNavyPrimary),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                                shape = RoundedCornerShape(8.dp)
                                            ) {
                                                Text("Randevu", fontSize = 11.sp, color = CarvoCardSurface)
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
    }
}
