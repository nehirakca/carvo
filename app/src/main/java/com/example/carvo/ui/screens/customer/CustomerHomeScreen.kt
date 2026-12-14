package com.example.carvo.ui.screens.customer

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.carvo.data.api.NetworkConfig
import com.example.carvo.data.model.Vehicle
import com.example.carvo.ui.navigation.Screen
import com.example.carvo.ui.screens.NearbyListingsBannerCard
import com.example.carvo.ui.theme.*
import com.example.carvo.ui.viewmodel.CarvoViewModel
import com.example.carvo.ui.viewmodel.CustomerViewModel
import kotlinx.coroutines.delay
import java.text.NumberFormat
import java.util.Locale

/**
 * Müşteri (CUSTOMER) Ana Ekranı — Carvo Yeni Kurumsal Tasarım Dili
 * Temiz CARVO Showroom Hero + Vitrin Kartı + Modül Izgarası + Öne Çıkan Araçlar
 * Dosya Sahibi: Nehir Akca (feat/customer-panel)
 */
@Composable
fun CustomerHomeScreen(
    viewModel: CarvoViewModel,
    customerViewModel: CustomerViewModel,
    onNavigate: (String) -> Unit,
    onNavigateTab: (String) -> Unit,
    onNavigateToVehicleDetail: (String) -> Unit
) {
    val context = LocalContext.current
    val currentUser by viewModel.currentUser.collectAsState()
    val showroomVehicles by customerViewModel.showroomVehicles.collectAsState()
    val totalActiveCount by customerViewModel.totalActiveCount.collectAsState()
    val favoriteIds by customerViewModel.favoriteIds.collectAsState()
    val notifications by customerViewModel.notifications.collectAsState()
    val unreadMessages by customerViewModel.totalUnreadMessages.collectAsState()

    val unreadCount = notifications.count { !it.isRead }

    LaunchedEffect(Unit) {
        customerViewModel.refreshAll()
        while (true) {
            delay(15_000)
            customerViewModel.fetchNotifications()
            customerViewModel.fetchMessageThreads()
        }
    }

    Scaffold(
        containerColor = CarvoBackground,
        bottomBar = {
            CustomerBottomBar(
                currentRoute = Screen.Home.route,
                unreadNotificationCount = unreadCount,
                unreadMessageCount = unreadMessages,
                onNavigateTab = onNavigateTab
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding())
                .background(CarvoBackground)
                .verticalScroll(rememberScrollState())
        ) {
            // 1. TEMİZ LUXURY CARVO HERO BANNER
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(206.dp)
                    .background(CarvoBackground)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(CarvoNavyDark, Color(0xFF16243A), CarvoNavyPrimary)
                            )
                        )
                ) {
                    AsyncImage(
                        model = "https://images.unsplash.com/photo-1503376780353-7e6692767b70?auto=format&fit=crop&w=1080&q=80",
                        contentDescription = "Carvo Showroom",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        CarvoNavyDark.copy(alpha = 0.84f),
                                        CarvoNavyPrimary.copy(alpha = 0.46f),
                                        CarvoNavyDark.copy(alpha = 0.84f)
                                    )
                                )
                            )
                    )
                }

                // Kavisli alt kenar + ince altın şerit
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(34.dp)
                        .align(Alignment.BottomCenter)
                ) {
                    val w = size.width
                    val h = size.height
                    val cutout = Path().apply {
                        moveTo(0f, 0f)
                        quadraticTo(w / 2f, h * 0.95f, w, 0f)
                        lineTo(w, h)
                        lineTo(0f, h)
                        close()
                    }
                    drawPath(path = cutout, color = CarvoBackground)

                    val goldRim = Path().apply {
                        moveTo(0f, 0f)
                        quadraticTo(w / 2f, h * 0.95f, w, 0f)
                    }
                    drawPath(
                        path = goldRim,
                        color = CarvoGoldAccent.copy(alpha = 0.75f),
                        style = Stroke(width = 1.6.dp.toPx())
                    )
                }

                // Sağ üst: Bildirimler ikonu (okunmamış rozetli)
                CarvoNotificationBellButton(
                    unreadCount = unreadCount,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .statusBarsPadding()
                        .padding(top = 10.dp, end = 14.dp),
                    onClick = { onNavigate(Screen.Notifications.route) }
                )

                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .statusBarsPadding(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "C A R V O",
                        color = Color.White,
                        fontSize = 27.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 5.sp
                    )
                }
            }

            // 2. ANA İÇERİK ALANI
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // ÖNE ÇIKAN VİTRİN BANNER KARTI (Carvo Showroom)
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onNavigate(Screen.Portfolio.route) },
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = CarvoNavyPrimary),
                    border = BorderStroke(1.dp, CarvoGoldAccent.copy(alpha = 0.55f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(CarvoNavyDark, CarvoNavyPrimary)
                                )
                            )
                            .padding(horizontal = 16.dp, vertical = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = CarvoGoldAccent.copy(alpha = 0.22f)
                            ) {
                                Text(
                                    text = "CARVO DİJİTAL VİTRİN",
                                    color = CarvoGoldAccent,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.8.sp,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Carvo Showroom’u Keşfet",
                                color = Color.White,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = "Ekspertiz garantili ${if (totalActiveCount > 0) totalActiveCount else showroomVehicles.size} aktif araç satışta",
                                color = CarvoGoldLight.copy(alpha = 0.85f),
                                fontSize = 12.sp
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(CarvoGoldAccent),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = "Showroom'a Git",
                                tint = CarvoNavyDark,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }

                // Çevremdeki İlanları Gör (Harita)
                NearbyListingsBannerCard(
                    onClick = { onNavigate(Screen.NearbyListings.route) }
                )

                // Aracımı Sat / Takas Teklifi Ver Kartı
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onNavigate(Screen.SellTradeIn.route) },
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = CarvoCardSurface),
                    border = BorderStroke(1.dp, CarvoNavyPrimary.copy(alpha = 0.25f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(CarvoGoldAccent.copy(alpha = 0.18f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.SwapHoriz,
                                    contentDescription = null,
                                    tint = CarvoNavyPrimary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "Aracımı Sat / Takas Teklifi Ver",
                                    color = CarvoNavyDark,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Aracın için anında Carvo uzman değerlemesi ve takas teklifi al",
                                    color = CarvoTextSecondary,
                                    fontSize = 11.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = CarvoGoldAccent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                // SATIR 1: Araç Sorgulama (1 birim) + Platformlar (2 birim — sahibinden, arabam.com)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CustomerHomeTile(
                        title = "Araç\nSorgulama",
                        modifier = Modifier
                            .weight(1f)
                            .height(106.dp),
                        onClick = { onNavigate(Screen.VehicleLookup.route) }
                    ) {
                        CustomerVehicleLookupIcon()
                    }

                    Card(
                        modifier = Modifier
                            .weight(2f)
                            .height(106.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = CarvoCardSurface),
                        border = BorderStroke(1.dp, CarvoBorder.copy(alpha = 0.7f)),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Platformlar",
                                color = CarvoNavyPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CustomerPlatformBadge(
                                    label = "sahibinden",
                                    bgColor = Color(0xFFFFE600),
                                    content = {
                                        Text("S", color = Color.Black, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
                                    },
                                    onClick = {
                                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.sahibinden.com"))
                                        runCatching { context.startActivity(intent) }
                                    }
                                )
                                CustomerPlatformBadge(
                                    label = "arabam.com",
                                    bgColor = Color(0xFFD9232E),
                                    content = {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text("arabam", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 7.5.sp, lineHeight = 8.sp)
                                            Text(".com", color = Color.White.copy(alpha = 0.9f), fontWeight = FontWeight.Bold, fontSize = 7.sp, lineHeight = 8.sp)
                                        }
                                    },
                                    onClick = {
                                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.arabam.com"))
                                        runCatching { context.startActivity(intent) }
                                    }
                                )
                            }
                        }
                    }
                }

                // SATIR 2: Piyasa Analizi + Araç Değerleme (2 Geniş Kart)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CustomerHomeTile(
                        title = "Piyasa Analizi",
                        modifier = Modifier
                            .weight(1f)
                            .height(94.dp),
                        onClick = { onNavigate(Screen.MarketAnalysis.route) }
                    ) {
                        CustomerMarketAnalysisIcon()
                    }
                    CustomerHomeTile(
                        title = "Araç Değerleme",
                        modifier = Modifier
                            .weight(1f)
                            .height(94.dp),
                        onClick = { onNavigate(Screen.Valuation.route) }
                    ) {
                        CustomerValuationIcon()
                    }
                }

                // SATIR 3: Taşıt Kredisi Hesapla • Randevu Al (2 Geniş Kart)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CustomerHomeTile(
                        title = "Taşıt Kredisi Hesapla",
                        modifier = Modifier
                            .weight(1f)
                            .height(94.dp),
                        onClick = { onNavigate(Screen.LoanCalculator.route) }
                    ) {
                        CustomerLoanIcon()
                    }
                    CustomerHomeTile(
                        title = "Randevu Al",
                        modifier = Modifier
                            .weight(1f)
                            .height(94.dp),
                        onClick = { onNavigate(Screen.CreateAppointment.createRoute()) }
                    ) {
                        CustomerAppointmentIcon()
                    }
                }

                // SATIR 4: Sözleşmelerim • Araç Karşılaştır • e-danışman Yapay Zeka (3'lü Kart)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CustomerHomeTile(
                        title = "Sözleşmelerim",
                        modifier = Modifier
                            .weight(1f)
                            .height(106.dp),
                        onClick = { onNavigate(Screen.CustomerContracts.route) }
                    ) {
                        CustomerContractIcon()
                    }

                    CustomerHomeTile(
                        title = "Araç\nKarşılaştır",
                        modifier = Modifier
                            .weight(1f)
                            .height(106.dp),
                        onClick = { onNavigate(Screen.VehicleCompare.route) }
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(CarvoNavyPrimary.copy(alpha = 0.08f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.CompareArrows,
                                contentDescription = "Araç Karşılaştır",
                                tint = CarvoNavyPrimary,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }

                    // e-danışman Yapay Zeka (Fütüristik Koyu Lacivert Kart)
                    Card(
                        modifier = Modifier
                            .weight(1f)
                            .height(106.dp)
                            .clickable { onNavigate(Screen.AiAdvisor.route) },
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = CarvoNavyDark),
                        border = BorderStroke(1.dp, CarvoGoldAccent.copy(alpha = 0.65f)),
                        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(Color(0xFF283A56), CarvoNavyDark)
                                    )
                                )
                                .padding(8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(CircleShape)
                                        .background(
                                            Brush.linearGradient(
                                                colors = listOf(CarvoGoldAccent, CarvoNavyLight)
                                            )
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.SmartToy,
                                        contentDescription = "e-danışman Yapay Zeka",
                                        tint = Color.White,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "e-danışman Yapay Zeka",
                                    color = Color.White,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    lineHeight = 13.5.sp,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2
                                )
                            }
                        }
                    }
                }

                // 3. ÖNE ÇIKAN VİTRİN ARAÇLARI (YATAY KAYDIRMA)
                if (showroomVehicles.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Öne Çıkan Vitrin Araçları",
                            color = CarvoNavyPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Tümünü Gör",
                            color = CarvoGoldAccent,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.clickable { onNavigate(Screen.Portfolio.route) }
                        )
                    }

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(showroomVehicles.take(8), key = { it.id }) { vehicle ->
                            FeaturedShowroomMiniCard(
                                vehicle = vehicle,
                                isFavorite = favoriteIds.contains(vehicle.id),
                                onToggleFavorite = {
                                    customerViewModel.toggleFavorite(vehicle.id) { _, msg ->
                                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                    }
                                },
                                onClick = { onNavigateToVehicleDetail(vehicle.id) }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))
        }
    }
}

@Composable
private fun CustomerHomeTile(
    title: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    iconContent: @Composable () -> Unit
) {
    Card(
        modifier = modifier.clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = CarvoCardSurface),
        border = BorderStroke(1.dp, CarvoBorder.copy(alpha = 0.7f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 6.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(modifier = Modifier.height(44.dp), contentAlignment = Alignment.Center) {
                iconContent()
            }
            Spacer(modifier = Modifier.height(5.dp))
            Text(
                text = title,
                color = CarvoNavyPrimary,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                lineHeight = 13.5.sp,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun FeaturedShowroomMiniCard(
    vehicle: Vehicle,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onClick: () -> Unit
) {
    val kmFormatter = remember { NumberFormat.getNumberInstance(Locale.forLanguageTag("tr-TR")) }
    val imageUrl = NetworkConfig.resolveMediaUrl(vehicle.coverImageUrl)

    Card(
        modifier = Modifier
            .width(220.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = CarvoCardSurface),
        border = BorderStroke(1.dp, CarvoBorder.copy(alpha = 0.7f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(122.dp)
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
                        Icon(Icons.Default.DirectionsCar, contentDescription = null, tint = CarvoGoldAccent, modifier = Modifier.size(42.dp))
                    }
                }

                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(32.dp)
                        .background(CarvoNavyDark.copy(alpha = 0.72f), CircleShape)
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = "Favori",
                        tint = if (isFavorite) CarvoGoldAccent else Color.White,
                        modifier = Modifier.size(17.dp)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = CarvoNavyDark.copy(alpha = 0.85f),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(8.dp)
                ) {
                    Text(
                        text = "${vehicle.year} • ${vehicle.fuelType}",
                        color = CarvoGoldLight,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
            }

            Column(modifier = Modifier.padding(10.dp)) {
                Text(
                    text = "${vehicle.brand} ${vehicle.seriesModel}",
                    color = CarvoNavyPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${kmFormatter.format(vehicle.km)} km • ${vehicle.transmission}",
                    color = CarvoTextSecondary,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(5.dp))
                Text(
                    text = formatCustomerPrice(vehicle.price),
                    color = CarvoGoldAccent,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 14.5.sp
                )
            }
        }
    }
}


@Composable
private fun CustomerPlatformBadge(
    label: String,
    bgColor: Color,
    content: @Composable () -> Unit,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable { onClick() }
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(bgColor),
            contentAlignment = Alignment.Center
        ) {
            content()
        }
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = label,
            color = CarvoTextPrimary,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1
        )
    }
}
