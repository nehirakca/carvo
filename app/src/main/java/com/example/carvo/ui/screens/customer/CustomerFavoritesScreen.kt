package com.example.carvo.ui.screens.customer

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.carvo.data.api.NetworkConfig
import com.example.carvo.ui.navigation.Screen
import com.example.carvo.ui.theme.*
import com.example.carvo.ui.viewmodel.CustomerViewModel
import java.text.NumberFormat
import java.util.Locale

/**
 * Müşteri (CUSTOMER) Favori Araçlarım Ekranı
 * GET /api/customer/favorites
 * Dosya Sahibi: Nehir Akca (feat/customer-panel)
 */
@Composable
fun CustomerFavoritesScreen(
    customerViewModel: CustomerViewModel,
    onNavigateTab: (String) -> Unit,
    onNavigateToShowroom: () -> Unit,
    onNavigateToVehicleDetail: (String) -> Unit,
    onNavigateToAppointment: (String) -> Unit,
    onNavigateToCompare: () -> Unit = {}
) {
    val context = LocalContext.current
    val favVehicles by customerViewModel.favoriteVehicles.collectAsState()
    val compareVehicles by customerViewModel.compareVehicles.collectAsState()
    val isLoading by customerViewModel.isLoadingFavorites.collectAsState()
    val notifications by customerViewModel.notifications.collectAsState()
    val unreadMessages by customerViewModel.totalUnreadMessages.collectAsState()
    val kmFormatter = remember { NumberFormat.getNumberInstance(Locale.forLanguageTag("tr-TR")) }

    val unreadCount = notifications.count { !it.isRead }

    LaunchedEffect(Unit) {
        customerViewModel.fetchFavorites()
        customerViewModel.fetchNotifications()
        customerViewModel.fetchMessageThreads()
    }

    Scaffold(
        containerColor = CarvoBackground,
        topBar = {
            CustomerCurvedHeader(
                title = "Favorilerim",
                trailingContent = if (compareVehicles.isNotEmpty()) {
                    {
                        IconButton(onClick = onNavigateToCompare) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.CompareArrows,
                                contentDescription = "Karşılaştır",
                                tint = CarvoGoldAccent
                            )
                        }
                    }
                } else null
            )
        },
        bottomBar = {
            CustomerBottomBar(
                currentRoute = Screen.Favorites.route,
                unreadNotificationCount = unreadCount,
                unreadMessageCount = unreadMessages,
                onNavigateTab = onNavigateTab
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(CarvoBackground)
        ) {
            when {
                isLoading && favVehicles.isEmpty() -> {
                    CircularProgressIndicator(
                        color = CarvoNavyPrimary,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
                favVehicles.isEmpty() -> {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.StarOutline,
                            contentDescription = null,
                            tint = CarvoGoldAccent,
                            modifier = Modifier.size(64.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Henüz favori aracınız yok",
                            color = CarvoNavyPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Carvo Showroom'daki araçların üzerindeki kalp ikonuna dokunarak beğendiğiniz modelleri burada toplayabilirsiniz.",
                            color = CarvoTextSecondary,
                            fontSize = 12.5.sp,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = onNavigateToShowroom,
                            colors = ButtonDefaults.buttonColors(containerColor = CarvoNavyPrimary),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.DirectionsCar, contentDescription = null, tint = CarvoGoldAccent, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Carvo Showroom’a Git", color = CarvoGoldLight, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                else -> {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(favVehicles, key = { it.id }) { vehicle ->
                            val imageUrl = NetworkConfig.resolveMediaUrl(vehicle.coverImageUrl)
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = CarvoCardSurface),
                                border = BorderStroke(1.dp, CarvoBorder.copy(alpha = 0.7f)),
                                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onNavigateToVehicleDetail(vehicle.id) }
                            ) {
                                Column {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(155.dp)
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
                                                Icon(Icons.Default.DirectionsCar, contentDescription = null, tint = CarvoGoldAccent, modifier = Modifier.size(48.dp))
                                            }
                                        }

                                        val isCompared = compareVehicles.any { it.id == vehicle.id }
                                        Row(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(8.dp),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            IconButton(
                                                onClick = {
                                                    val msg = customerViewModel.toggleCompareVehicle(vehicle)
                                                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                                },
                                                modifier = Modifier
                                                    .size(34.dp)
                                                    .background(
                                                        if (isCompared) CarvoGoldAccent else CarvoNavyDark.copy(alpha = 0.75f),
                                                        CircleShape
                                                    )
                                            ) {
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Filled.CompareArrows,
                                                    contentDescription = "Karşılaştır",
                                                    tint = if (isCompared) CarvoNavyDark else Color.White,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                            IconButton(
                                                onClick = {
                                                    customerViewModel.toggleFavorite(vehicle.id) { _, msg ->
                                                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                                    }
                                                },
                                                modifier = Modifier
                                                    .size(34.dp)
                                                    .background(CarvoNavyDark.copy(alpha = 0.75f), CircleShape)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Favorite,
                                                    contentDescription = "Favoriden Çıkar",
                                                    tint = CarvoGoldAccent,
                                                    modifier = Modifier.size(18.dp)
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
                                                    fontSize = 15.sp,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = "${kmFormatter.format(vehicle.km)} km • ${vehicle.fuelType} • ${vehicle.transmission}",
                                                    color = CarvoTextSecondary,
                                                    fontSize = 12.sp
                                                )
                                            }
                                            Text(
                                                text = formatCustomerPrice(vehicle.price),
                                                color = CarvoGoldAccent,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 15.sp
                                            )
                                        }

                                        Spacer(modifier = Modifier.height(10.dp))
                                        HorizontalDivider(color = CarvoDivider)
                                        Spacer(modifier = Modifier.height(8.dp))

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            OutlinedButton(
                                                onClick = { onNavigateToVehicleDetail(vehicle.id) },
                                                border = BorderStroke(1.dp, CarvoNavyPrimary),
                                                shape = RoundedCornerShape(10.dp),
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Text(
                                                    text = "Detay",
                                                    color = CarvoNavyPrimary,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Button(
                                                onClick = { onNavigateToAppointment(vehicle.id) },
                                                colors = ButtonDefaults.buttonColors(containerColor = CarvoNavyPrimary),
                                                shape = RoundedCornerShape(10.dp),
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                                                modifier = Modifier.weight(1.3f)
                                            ) {
                                                Icon(Icons.Default.EventAvailable, contentDescription = null, tint = CarvoGoldAccent, modifier = Modifier.size(15.dp))
                                                Spacer(modifier = Modifier.width(5.dp))
                                                Text(
                                                    text = "Test Sürüşü Al",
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
                    }
                }
            }
        }
    }
}
