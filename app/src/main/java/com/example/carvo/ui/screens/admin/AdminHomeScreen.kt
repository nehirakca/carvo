package com.example.carvo.ui.screens.admin

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AssignmentLate
import androidx.compose.material.icons.filled.FolderCopy
import androidx.compose.material.icons.filled.SmartToy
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
import com.example.carvo.ui.components.CarvoBottomBar
import com.example.carvo.ui.screens.NearbyListingsBannerCard
import com.example.carvo.ui.screens.consultant.AddListingMockupIcon
import com.example.carvo.ui.screens.consultant.AppointmentsMockupIcon
import com.example.carvo.ui.screens.consultant.ArchiveMockupIcon
import com.example.carvo.ui.screens.consultant.ContractMockupIcon
import com.example.carvo.ui.screens.consultant.CustomersMockupIcon
import com.example.carvo.ui.screens.consultant.MarketAnalysisMockupIcon
import com.example.carvo.ui.screens.consultant.PortfolioMockupIcon
import com.example.carvo.ui.screens.consultant.SalesAnalysisMockupIcon
import com.example.carvo.ui.screens.consultant.TeamPerformanceMockupIcon
import com.example.carvo.ui.screens.consultant.ValuationMockupIcon
import com.example.carvo.ui.screens.consultant.VehicleLookupMockupIcon
import com.example.carvo.ui.screens.customer.CarvoNotificationBellButton
import com.example.carvo.ui.theme.*
import com.example.carvo.ui.viewmodel.AdminViewModel
import com.example.carvo.ui.viewmodel.CarvoViewModel

/**
 * İşletme Sahibi (ADMIN) Ana Ekranı — carvo-images gerçek sekme görselleri ile
 * Dosya Sahibi: Nazife Boharalı (feat/admin-panel)
 */
@Composable
fun AdminHomeScreen(
    viewModel: CarvoViewModel,
    adminViewModel: AdminViewModel,
    onNavigate: (String) -> Unit,
    onNavigateTab: (String) -> Unit,
    onLogout: () -> Unit
) {
    val context = LocalContext.current
    val currentUser by viewModel.currentUser.collectAsState()
    val notifState by adminViewModel.notifications.collectAsState()

    LaunchedEffect(Unit) {
        adminViewModel.loadDashboardSummary()
    }

    val unreadCount = notifState.unreadCount + notifState.pendingApprovals.size

    Scaffold(
        containerColor = CarvoBackground,
        bottomBar = {
            CarvoBottomBar(
                currentRoute = "home",
                unreadNotificationCount = unreadCount,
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
            // 1. TEMİZ SHOWROOM HERO BANNER (Danışman & Müşteri ile Birebir Uyumlu)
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
                                        CarvoNavyDark.copy(alpha = 0.85f),
                                        CarvoNavyPrimary.copy(alpha = 0.48f),
                                        CarvoNavyDark.copy(alpha = 0.84f)
                                    )
                                )
                            )
                    )
                }

                // Alt kavisli geçiş + ince altın çizgi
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
                    onClick = { onNavigateTab("notifications") }
                )

                // Merkez: CARVO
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

            // Kart Grid Alanı
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Çevremdeki İlanları Gör (Harita)
                NearbyListingsBannerCard(
                    onClick = { onNavigate("nearby_listings") }
                )

                // SATIR 1: Araç Sorgulama (1f) + Platformlar (2f)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AdminVectorModuleCard(
                        title = "Araç\nSorgulama",
                        modifier = Modifier
                            .weight(1f)
                            .height(106.dp),
                        onClick = { onNavigate("vehicle_lookup") }
                    ) {
                        VehicleLookupMockupIcon()
                    }

                    // Platformlar Kartı (sahibinden • arabam.com — Danışman & Müşteri ile Uyumlu)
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
                                AdminPlatformMiniBadge(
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
                                AdminPlatformMiniBadge(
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

                // SATIR 2: Araç Değerleme (1f) + İlan Gir (1f)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AdminVectorModuleCard(
                        title = "Araç Değerleme",
                        modifier = Modifier
                            .weight(1f)
                            .height(96.dp),
                        onClick = { onNavigate("valuation") }
                    ) {
                        ValuationMockupIcon()
                    }
                    AdminVectorModuleCard(
                        title = "İlan Gir",
                        modifier = Modifier
                            .weight(1f)
                            .height(96.dp),
                        onClick = { onNavigate("add_listing") }
                    ) {
                        AddListingMockupIcon()
                    }
                }

                // SATIR 3: Piyasa Analizi | Müşterilerim | Gelen Randevular
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AdminVectorModuleCard(
                        title = "Piyasa Analizi",
                        modifier = Modifier
                            .weight(1f)
                            .height(106.dp),
                        onClick = { onNavigate("market_analysis") }
                    ) {
                        MarketAnalysisMockupIcon()
                    }
                    AdminVectorModuleCard(
                        title = "Müşterilerim",
                        modifier = Modifier
                            .weight(1f)
                            .height(106.dp),
                        onClick = { onNavigate("customers") }
                    ) {
                        CustomersMockupIcon()
                    }
                    AdminVectorModuleCard(
                        title = "Randevular",
                        modifier = Modifier
                            .weight(1f)
                            .height(106.dp),
                        onClick = { onNavigate("manage_appointments") }
                    ) {
                        AppointmentsMockupIcon()
                    }
                }

                // SATIR 4: Satış Analizi | Araç Portföyüm | Sözleşme Hazırla
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AdminVectorModuleCard(
                        title = "Satış Analizi",
                        modifier = Modifier
                            .weight(1f)
                            .height(106.dp),
                        onClick = { onNavigate("sales_analysis") }
                    ) {
                        SalesAnalysisMockupIcon()
                    }
                    AdminVectorModuleCard(
                        title = "Araç Portföyüm",
                        modifier = Modifier
                            .weight(1f)
                            .height(106.dp),
                        onClick = { onNavigate("portfolio") }
                    ) {
                        PortfolioMockupIcon()
                    }
                    AdminVectorModuleCard(
                        title = "Sözleşme\nHazırla",
                        modifier = Modifier
                            .weight(1f)
                            .height(106.dp),
                        onClick = { onNavigate("create_contract") }
                    ) {
                        ContractMockupIcon()
                    }
                }

                // SATIR 5: Ekip Performansı | Arşiv | e-danışman Yapay Zeka
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AdminVectorModuleCard(
                        title = "Ekip\nPerformansı",
                        modifier = Modifier
                            .weight(1f)
                            .height(106.dp),
                        onClick = { onNavigate("team_performance") }
                    ) {
                        TeamPerformanceMockupIcon()
                    }
                    AdminVectorModuleCard(
                        title = "Arşiv",
                        modifier = Modifier
                            .weight(1f)
                            .height(106.dp),
                        onClick = { onNavigate("archive") }
                    ) {
                        ArchiveMockupIcon()
                    }
                    Card(
                        modifier = Modifier
                            .weight(1f)
                            .height(106.dp)
                            .clickable { onNavigate("ai_advisor") },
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
                                    text = "e-danışman\nYapay Zeka",
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    lineHeight = 13.sp,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2
                                )
                            }
                        }
                    }
                }

                // SATIR 6: Görev & Hatırlatıcılar | Evrak Merkezi
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AdminVectorModuleCard(
                        title = "Görev & Hatırlatıcılar",
                        modifier = Modifier
                            .weight(1f)
                            .height(94.dp),
                        onClick = { onNavigate("tasks_reminders") }
                    ) {
                        Icon(
                            imageVector = Icons.Default.AssignmentLate,
                            contentDescription = "Görev ve Hatırlatıcılar",
                            tint = CarvoNavyPrimary,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                    AdminVectorModuleCard(
                        title = "Evrak Merkezi",
                        modifier = Modifier
                            .weight(1f)
                            .height(94.dp),
                        onClick = { onNavigate("documents_center") }
                    ) {
                        Icon(
                            imageVector = Icons.Default.FolderCopy,
                            contentDescription = "Evrak Merkezi",
                            tint = CarvoGoldAccent,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}

@Composable
private fun AdminVectorModuleCard(
    title: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    iconContent: @Composable () -> Unit
) {
    Card(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier.height(44.dp),
                contentAlignment = Alignment.Center
            ) {
                iconContent()
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = title,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFF1B263B),
                textAlign = TextAlign.Center,
                lineHeight = 14.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun AdminPlatformMiniBadge(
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
