package com.example.carvo.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.carvo.R
import com.example.carvo.ui.components.CarvoBottomBar
import com.example.carvo.ui.components.NetworkSettingsDialog
import com.example.carvo.ui.theme.*
import com.example.carvo.ui.viewmodel.CarvoViewModel

data class QuickActionItem(
    val title: String,
    val icon: ImageVector,
    val route: String,
    val badge: String? = null,
    val isDev2: Boolean = false
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: CarvoViewModel,
    onNavigate: (String) -> Unit,
    onNavigateTab: (String) -> Unit,
    onLogout: () -> Unit = {}
) {
    val currentUser by viewModel.currentUser.collectAsState()
    val vehicles by viewModel.vehicles.collectAsState()
    val appointments by viewModel.appointments.collectAsState()
    val notifications by viewModel.notifications.collectAsState()
    val draftListings by viewModel.draftListings.collectAsState()

    var showNetworkDialog by remember { mutableStateOf(false) }

    val role = currentUser?.role ?: "CUSTOMER"
    val unreadCount = notifications.count { !it.isRead }
    val pendingVehicleCount = vehicles.count { it.status == "PENDING_APPROVAL" }
    val pendingApptCount = appointments.count { it.status == "PENDING" }

    if (showNetworkDialog) {
        NetworkSettingsDialog(
            viewModel = viewModel,
            onDismiss = { showNetworkDialog = false }
        )
    }

    val quickActions = remember(role, pendingVehicleCount, pendingApptCount) {
        when (role) {
            "ADMIN" -> listOf(
                QuickActionItem(
                    title = "Araç Portföyüm",
                    icon = Icons.Default.DirectionsCar,
                    route = "portfolio",
                    badge = if (pendingVehicleCount > 0) "$pendingVehicleCount Onay" else "KPI"
                ),
                QuickActionItem("İlan Gir", Icons.Default.AddCircleOutline, "add_listing", badge = "Yayında"),
                QuickActionItem(
                    title = "Gelen Randevular",
                    icon = Icons.Default.EventAvailable,
                    route = "manage_appointments",
                    badge = if (pendingApptCount > 0) "$pendingApptCount Yeni" else null
                ),
                QuickActionItem("Müşterilerim", Icons.Default.People, "customers"),
                QuickActionItem("Sözleşme Hazırla", Icons.Default.Description, "create_contract", badge = "4 Adım"),
                QuickActionItem("Satış Analizi", Icons.Default.BarChart, "sales_analysis", isDev2 = true),
                QuickActionItem("Piyasa Analizi", Icons.Default.TrendingUp, "market_analysis", isDev2 = true),
                QuickActionItem("Arşiv", Icons.Default.Archive, "archive", isDev2 = true),
                QuickActionItem("Personel Yönetimi", Icons.Default.ManageAccounts, "staff_management"),
                QuickActionItem("Araç Sorgulama", Icons.Default.Search, "vehicle_lookup", badge = "SBM"),
                QuickActionItem("Araç Değerleme", Icons.Default.PriceCheck, "valuation", isDev2 = true),
                QuickActionItem("e-Danışman AI", Icons.Default.SmartToy, "ai_advisor", badge = "Yapay Zeka", isDev2 = true)
            )
            "CONSULTANT" -> listOf(
                QuickActionItem("Aktif Araç Listesi", Icons.Default.DirectionsCar, "portfolio"),
                QuickActionItem("İlan Gir", Icons.Default.AddCircleOutline, "add_listing", badge = "Onaya"),
                QuickActionItem("Randevu Oluştur", Icons.Default.Event, "create_appointment"),
                QuickActionItem("Müşterilerim", Icons.Default.People, "customers"),
                QuickActionItem("Araç Sorgulama", Icons.Default.Search, "vehicle_lookup", badge = "SBM"),
                QuickActionItem("Sözleşme Hazırla", Icons.Default.Description, "create_contract"),
                QuickActionItem("Taşıt Kredisi", Icons.Default.Calculate, "loan_calculator", isDev2 = true),
                QuickActionItem("Araç Değerleme", Icons.Default.PriceCheck, "valuation", isDev2 = true),
                QuickActionItem("e-Danışman AI", Icons.Default.SmartToy, "ai_advisor", badge = "Yapay Zeka", isDev2 = true)
            )
            else -> listOf(
                QuickActionItem("Carvo Showroom", Icons.Default.Storefront, "portfolio", badge = "Vitrin"),
                QuickActionItem("Favorilerim", Icons.Default.Favorite, "favorites"),
                QuickActionItem("Randevu Al", Icons.Default.EventAvailable, "create_appointment", badge = "Test Sürüşü"),
                QuickActionItem("Araç Değerleme", Icons.Default.PriceCheck, "valuation", isDev2 = true),
                QuickActionItem("Taşıt Kredisi", Icons.Default.Calculate, "loan_calculator", isDev2 = true),
                QuickActionItem("e-Danışman AI", Icons.Default.SmartToy, "ai_advisor", badge = "Sohbet", isDev2 = true)
            )
        }
    }

    val roleDisplayText = when (role) {
        "ADMIN" -> "Patron • Genel Müdür"
        "CONSULTANT" -> "Çalışan • Satış Danışmanı"
        else -> "Müşteri • Showroom Ziyaretçisi"
    }

    Scaffold(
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
                .padding(innerPadding)
                .background(CarvoBackground)
                .verticalScroll(rememberScrollState())
        ) {
            // 1. ÜST LACİVERT HEADER (Temiz ve Sade - Üçlü özet şeridi kaldırıldı)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(CarvoNavyDark, CarvoNavyPrimary)
                        )
                    )
                    .padding(horizontal = 20.dp, vertical = 18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Image(
                            painter = painterResource(id = R.drawable.carvo_app_logo),
                            contentDescription = "Carvo Logo",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .height(42.dp)
                                .aspectRatio(1024f / 571f)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = currentUser?.fullName ?: "Carvo Kullanıcısı",
                            color = CarvoCardSurface,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = CarvoGoldAccent.copy(alpha = 0.2f),
                            border = androidx.compose.foundation.BorderStroke(1.dp, CarvoGoldAccent.copy(alpha = 0.6f))
                        ) {
                            Text(
                                text = roleDisplayText,
                                color = CarvoGoldLight,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { showNetworkDialog = true },
                            modifier = Modifier
                                .size(36.dp)
                                .background(CarvoNavyLight.copy(alpha = 0.5f), CircleShape)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Dns,
                                contentDescription = "Ağ Ayarları",
                                tint = CarvoGoldAccent,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = CarvoNavyLight.copy(alpha = 0.65f),
                            border = androidx.compose.foundation.BorderStroke(1.dp, CarvoGoldAccent.copy(alpha = 0.5f)),
                            modifier = Modifier.clickable { onLogout() }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Logout,
                                    contentDescription = "Çıkış Yap",
                                    tint = CarvoGoldAccent,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Çıkış Yap",
                                    color = CarvoCardSurface,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Taslak uyarısı (varsa)
            if (role != "CUSTOMER" && draftListings.isNotEmpty()) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .clickable { onNavigateTab("profile") },
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF3E0))
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.CloudOff, contentDescription = null, tint = CarvoWarningOrange)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "${draftListings.size} adet gönderilmeyi bekleyen taslak ilanınız var. Tekrar denemek için dokunun.",
                            fontSize = 12.sp,
                            color = CarvoNavyPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = CarvoWarningOrange)
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
            }

            // 2. ROL BAZLI ÜST BANNER KARTI
            if (role == "CUSTOMER") {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clickable { onNavigate("portfolio") },
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = CarvoCardSurface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .background(CarvoGoldAccent.copy(alpha = 0.16f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Storefront,
                                contentDescription = null,
                                tint = CarvoGoldAccent,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Carvo Showroom’u Keşfet",
                                fontWeight = FontWeight.Bold,
                                color = CarvoNavyPrimary,
                                fontSize = 15.sp
                            )
                            Text(
                                text = "13 nokta ekspertiz garantili onaylı araçları inceleyin, yol tarifi ve test sürüşü randevusu alın.",
                                color = CarvoTextSecondary,
                                fontSize = 12.sp
                            )
                        }
                        Icon(
                            imageVector = Icons.Default.ChevronRight,
                            contentDescription = null,
                            tint = CarvoGoldAccent
                        )
                    }
                }
            } else {
                // HIZLI ARAÇ SORGULAMA KARTI (Patron & Çalışan)
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clickable { onNavigate("vehicle_lookup") },
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = CarvoCardSurface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .background(CarvoGoldAccent.copy(alpha = 0.15f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = null,
                                tint = CarvoGoldAccent,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Plaka & Şasi No ile Araç Sorgula",
                                fontWeight = FontWeight.Bold,
                                color = CarvoNavyPrimary,
                                fontSize = 15.sp
                            )
                            Text(
                                text = "Tramer hasar kaydı, muayene, sigorta ve rehin sorgusu",
                                color = CarvoTextSecondary,
                                fontSize = 12.sp
                            )
                        }
                        Icon(
                            imageVector = Icons.Default.ChevronRight,
                            contentDescription = null,
                            tint = CarvoGoldAccent
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // İLAN ENTEGRASYON PLATFORMLARI KARTI
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = CarvoCardSurface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "İlan Entegrasyon Platformları",
                            fontWeight = FontWeight.Bold,
                            color = CarvoNavyPrimary,
                            fontSize = 13.sp
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            PlatformBadge("sahibinden.com", Color(0xFFFFD200), Color(0xFF1B263B))
                            PlatformBadge("arabam.com", Color(0xFFE50914), Color.White)
                            PlatformBadge("Carvo Showroom", CarvoNavyPrimary, CarvoGoldAccent)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // 3. ROL BAZLI HIZLI İŞLEM MODÜLLERİ (3 Sütunlu Esnek Grid)
            Text(
                text = when (role) {
                    "ADMIN" -> "Yönetim & Galeri Modülleri"
                    "CONSULTANT" -> "Danışman İşlem Modülleri"
                    else -> "Müşteri Hizmetleri & Araçlar"
                },
                modifier = Modifier.padding(horizontal = 20.dp),
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = CarvoNavyPrimary
            )
            Spacer(modifier = Modifier.height(10.dp))

            val chunkedActions = quickActions.chunked(3)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                chunkedActions.forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowItems.forEach { action ->
                            Box(modifier = Modifier.weight(1f)) {
                                QuickActionCard(
                                    item = action,
                                    onClick = {
                                        if (action.route == "favorites") {
                                            onNavigateTab("favorites")
                                        } else {
                                            onNavigate(action.route)
                                        }
                                    }
                                )
                            }
                        }
                        repeat(3 - rowItems.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
fun PlatformBadge(name: String, bgColor: Color, textColor: Color) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = bgColor.copy(alpha = 0.15f),
        border = androidx.compose.foundation.BorderStroke(1.dp, bgColor.copy(alpha = 0.4f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .background(bgColor, CircleShape)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = name,
                color = CarvoNavyPrimary,
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.sp
            )
        }
    }
}

@Composable
fun QuickActionCard(
    item: QuickActionItem,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(106.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = CarvoCardSurface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .background(
                            if (item.isDev2) CarvoNavyLight.copy(alpha = 0.15f)
                            else CarvoGoldAccent.copy(alpha = 0.15f),
                            CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = item.title,
                        tint = if (item.isDev2) CarvoNavyLight else CarvoGoldAccent,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = item.title,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = CarvoNavyPrimary,
                    textAlign = TextAlign.Center,
                    lineHeight = 13.sp
                )
            }

            if (item.badge != null) {
                Surface(
                    shape = RoundedCornerShape(bottomStart = 8.dp, topEnd = 14.dp),
                    color = if (item.badge == "Yapay Zeka") CarvoNavyPrimary else CarvoGoldAccent,
                    modifier = Modifier.align(Alignment.TopEnd)
                ) {
                    Text(
                        text = item.badge,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (item.badge == "Yapay Zeka") CarvoGoldAccent else CarvoNavyDark,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}
