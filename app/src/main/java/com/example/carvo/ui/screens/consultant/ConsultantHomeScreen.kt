package com.example.carvo.ui.screens.consultant

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.carvo.R
import com.example.carvo.ui.components.NetworkSettingsDialog
import com.example.carvo.ui.navigation.Screen
import com.example.carvo.ui.theme.*
import com.example.carvo.ui.viewmodel.CarvoViewModel
import com.example.carvo.ui.viewmodel.ConsultantViewModel
import java.text.NumberFormat
import java.util.Locale

private data class ConsultantActionCard(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val route: String,
    val badge: String? = null,
    val isAccent: Boolean = false
)

private data class ConsultantBottomNavTab(
    val route: String,
    val label: String,
    val icon: ImageVector
)

/**
 * Satış Danışmanı alt gezinme çubuğu — Tüm sekmeler:
 * Ana Sayfa, Favoriler, Raporlarım, Bildirimler, Profil.
 */
@Composable
internal fun ConsultantBottomBar(
    currentRoute: String,
    unreadNotificationCount: Int = 0,
    onNavigateTab: (String) -> Unit
) {
    val tabs = listOf(
        ConsultantBottomNavTab(Screen.Home.route, "Ana Sayfa", Icons.Default.Home),
        ConsultantBottomNavTab(Screen.Favorites.route, "Favoriler", Icons.Default.Favorite),
        ConsultantBottomNavTab(Screen.Reports.route, "Raporlarım", Icons.Default.Assessment),
        ConsultantBottomNavTab(Screen.Notifications.route, "Bildirimler", Icons.Default.Notifications),
        ConsultantBottomNavTab(Screen.Profile.route, "Profil", Icons.Default.Person)
    )

    NavigationBar(
        containerColor = CarvoNavyPrimary,
        contentColor = CarvoCardSurface,
        tonalElevation = 8.dp
    ) {
        tabs.forEach { tab ->
            val selected = currentRoute == tab.route
            NavigationBarItem(
                selected = selected,
                onClick = {
                    if (!selected) onNavigateTab(tab.route)
                },
                icon = {
                    if (tab.route == Screen.Notifications.route && unreadNotificationCount > 0) {
                        BadgedBox(
                            badge = {
                                Badge(
                                    containerColor = CarvoGoldAccent,
                                    contentColor = CarvoNavyDark
                                ) {
                                    Text(
                                        text = if (unreadNotificationCount > 9) "9+" else "$unreadNotificationCount",
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        ) {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = tab.label,
                                tint = if (selected) CarvoGoldAccent else Color.White.copy(alpha = 0.7f)
                            )
                        }
                    } else {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = tab.label,
                            tint = if (selected) CarvoGoldAccent else Color.White.copy(alpha = 0.7f)
                        )
                    }
                },
                label = {
                    Text(
                        text = tab.label,
                        color = if (selected) CarvoGoldAccent else Color.White.copy(alpha = 0.7f),
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    indicatorColor = CarvoNavyDark
                )
            )
        }
    }
}

internal fun formatTryCurrency(amount: Double): String {
    val nf = NumberFormat.getNumberInstance(Locale("tr", "TR"))
    nf.maximumFractionDigits = 0
    return "${nf.format(amount)} ₺"
}

/**
 * Satış Danışmanı (CONSULTANT) Ana Ekranı — Dosya Sahibi: Nehir Akca (feat/consultant-panel)
 */
@Composable
fun ConsultantHomeScreen(
    viewModel: CarvoViewModel,
    consultantViewModel: ConsultantViewModel,
    onNavigate: (String) -> Unit,
    onNavigateTab: (String) -> Unit,
    onLogout: () -> Unit
) {
    val currentUser by viewModel.currentUser.collectAsState()
    val vehicles by consultantViewModel.vehicles.collectAsState()
    val customers by consultantViewModel.customers.collectAsState()
    val appointments by consultantViewModel.appointments.collectAsState()
    val notifications by consultantViewModel.notifications.collectAsState()
    val performance by consultantViewModel.performance.collectAsState()

    var showNetworkDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        consultantViewModel.refreshDashboard()
    }

    val unreadCount = notifications.count { !it.isRead }
    val pendingApprovalCount = vehicles.count { it.status == "PENDING_APPROVAL" }
    val upcomingApptsCount = appointments.count { it.status in listOf("PENDING", "CONFIRMED", "SCHEDULED") }

    if (showNetworkDialog) {
        NetworkSettingsDialog(
            viewModel = viewModel,
            onDismiss = { showNetworkDialog = false }
        )
    }

    // 12 Hızlı İşlem Kartı (6 Operasyon + 6 Analiz & Uzmanlık)
    val operationActions = remember(vehicles.size, pendingApprovalCount, customers.size, upcomingApptsCount) {
        listOf(
            ConsultantActionCard(
                title = "Araç Portföyüm",
                subtitle = "Bana ait araçlar",
                icon = Icons.Default.DirectionsCar,
                route = Screen.Portfolio.route,
                badge = if (pendingApprovalCount > 0) "$pendingApprovalCount Onay" else "${vehicles.size} Araç"
            ),
            ConsultantActionCard(
                title = "İlan Gir",
                subtitle = "Onaya gönder",
                icon = Icons.Default.AddCircleOutline,
                route = Screen.AddListing.route,
                badge = "GPS + Foto",
                isAccent = true
            ),
            ConsultantActionCard(
                title = "Müşterilerim",
                subtitle = "KVKK İzole CRM",
                icon = Icons.Default.People,
                route = Screen.Customers.route,
                badge = if (customers.isNotEmpty()) "${customers.size} Kayıt" else null
            ),
            ConsultantActionCard(
                title = "Randevularım",
                subtitle = "Kronolojik takvim",
                icon = Icons.Default.EventAvailable,
                route = Screen.ManageAppointments.route,
                badge = if (upcomingApptsCount > 0) "$upcomingApptsCount Aktif" else null
            ),
            ConsultantActionCard(
                title = "Randevu Oluştur",
                subtitle = "Test & Ekspertiz",
                icon = Icons.Default.CalendarMonth,
                route = Screen.CreateAppointment.createRoute()
            ),
            ConsultantActionCard(
                title = "Arşivim",
                subtitle = "Satış & Sözleşme",
                icon = Icons.Default.Archive,
                route = Screen.Archive.route
            )
        )
    }

    val analysisAndExpertiseActions = remember {
        listOf(
            ConsultantActionCard(
                title = "Satış Analizi",
                subtitle = "Trend & Performans",
                icon = Icons.Default.BarChart,
                route = Screen.SalesAnalysis.route
            ),
            ConsultantActionCard(
                title = "Piyasa Analizi",
                subtitle = "Pazar Endeksi",
                icon = Icons.Default.TrendingUp,
                route = Screen.MarketAnalysis.route
            ),
            ConsultantActionCard(
                title = "Sözleşme Hazırla",
                subtitle = "Carvo Satış Belgesi",
                icon = Icons.Default.Description,
                route = Screen.CreateContract.route,
                badge = "Carvo"
            ),
            ConsultantActionCard(
                title = "Araç Sorgulama",
                subtitle = "Plaka & Tramer",
                icon = Icons.Default.Search,
                route = Screen.VehicleLookup.route,
                badge = "SBM"
            ),
            ConsultantActionCard(
                title = "Araç Değerleme",
                subtitle = "Piyasa Fiyatı",
                icon = Icons.Default.PriceCheck,
                route = Screen.Valuation.route
            ),
            ConsultantActionCard(
                title = "e-Danışman AI",
                subtitle = "Yapay Zeka Asistan",
                icon = Icons.Default.SmartToy,
                route = Screen.AiAdvisor.route,
                badge = "AI",
                isAccent = true
            )
        )
    }

    Scaffold(
        containerColor = CarvoBackground,
        bottomBar = {
            ConsultantBottomBar(
                currentRoute = Screen.Home.route,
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
            // 1. ÜST LACİVERT HEADER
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
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Image(
                                painter = painterResource(id = R.drawable.carvo_app_logo),
                                contentDescription = "Carvo Logo",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .height(38.dp)
                                    .aspectRatio(1024f / 571f)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = currentUser?.fullName ?: "Carvo Satış Danışmanı",
                                color = CarvoCardSurface,
                                fontSize = 19.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(5.dp))
                            // Tek satırlık "Satış Danışmanı" rozeti
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = CarvoGoldAccent.copy(alpha = 0.22f),
                                border = BorderStroke(1.dp, CarvoGoldAccent.copy(alpha = 0.7f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.VerifiedUser,
                                        contentDescription = null,
                                        tint = CarvoGoldAccent,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = "Satış Danışmanı",
                                        color = CarvoGoldLight,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = { showNetworkDialog = true },
                                modifier = Modifier
                                    .size(36.dp)
                                    .background(CarvoNavyLight.copy(alpha = 0.45f), CircleShape)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Dns,
                                    contentDescription = "Sunucu Ayarları",
                                    tint = CarvoGoldAccent,
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = CarvoNavyLight.copy(alpha = 0.65f),
                                border = BorderStroke(1.dp, CarvoGoldAccent.copy(alpha = 0.55f)),
                                modifier = Modifier.clickable { onLogout() }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Logout,
                                        contentDescription = "Çıkış Yap",
                                        tint = CarvoGoldAccent,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = "Çıkış Yap",
                                        color = CarvoCardSurface,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    // Kısa kişisel performans özet şeridi (Raporlarım'a yönlendirir)
                    Spacer(modifier = Modifier.height(14.dp))
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White.copy(alpha = 0.1f),
                        border = BorderStroke(1.dp, CarvoGoldAccent.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onNavigateTab(Screen.Reports.route) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Aylık Satış Hedefi",
                                    color = CarvoGoldLight.copy(alpha = 0.85f),
                                    fontSize = 11.sp
                                )
                                Text(
                                    text = "%${performance?.targetAchievementPct ?: 0} • ${performance?.totalSoldCount ?: 0} Satış",
                                    color = CarvoCardSurface,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "Tahakkuk Eden Prim",
                                    color = CarvoGoldLight.copy(alpha = 0.85f),
                                    fontSize = 11.sp
                                )
                                Text(
                                    text = formatTryCurrency(performance?.totalCommissionEarned ?: 0.0),
                                    color = CarvoGoldAccent,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 2. BÖLÜM: DANIŞMAN OPERASYON MODÜLLERİ (6 KART)
            SectionHeaderRow(
                title = "Danışman Operasyonları",
                subtitle = "KVKK İzole Kişisel Alan"
            )
            Spacer(modifier = Modifier.height(10.dp))
            ConsultantActionGrid(
                items = operationActions,
                onNavigate = onNavigate
            )

            Spacer(modifier = Modifier.height(18.dp))

            // 3. BÖLÜM: ANALİZ & UZMANLIK MODÜLLERİ (6 KART)
            SectionHeaderRow(
                title = "Analiz & Uzmanlık",
                subtitle = "Carvo Akıllı Araçlar"
            )
            Spacer(modifier = Modifier.height(10.dp))
            ConsultantActionGrid(
                items = analysisAndExpertiseActions,
                onNavigate = onNavigate
            )

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun SectionHeaderRow(
    title: String,
    subtitle: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            color = CarvoNavyPrimary,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = subtitle,
            color = CarvoTextSecondary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun ConsultantActionGrid(
    items: List<ConsultantActionCard>,
    onNavigate: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items.chunked(3).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                rowItems.forEach { item ->
                    ConsultantQuickActionTile(
                        item = item,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigate(item.route) }
                    )
                }
                repeat(3 - rowItems.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun ConsultantQuickActionTile(
    item: ConsultantActionCard,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val containerColor = if (item.isAccent) CarvoNavyPrimary else CarvoCardSurface
    val titleColor = if (item.isAccent) CarvoCardSurface else CarvoNavyPrimary
    val subtitleColor = if (item.isAccent) CarvoGoldLight.copy(alpha = 0.85f) else CarvoTextSecondary
    val iconBg = if (item.isAccent) CarvoGoldAccent.copy(alpha = 0.2f) else CarvoBackground
    val iconTint = if (item.isAccent) CarvoGoldAccent else CarvoNavyPrimary

    Card(
        modifier = modifier
            .height(114.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(
            width = 1.dp,
            color = if (item.isAccent) CarvoGoldAccent.copy(alpha = 0.6f) else CarvoBorder
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp)
        ) {
            if (!item.badge.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (item.isAccent) CarvoGoldAccent else CarvoGoldLight,
                    modifier = Modifier.align(Alignment.TopEnd)
                ) {
                    Text(
                        text = item.badge,
                        color = CarvoNavyDark,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(iconBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = item.title,
                        tint = iconTint,
                        modifier = Modifier.size(21.dp)
                    )
                }
                Spacer(modifier = Modifier.height(7.dp))
                Text(
                    text = item.title,
                    color = titleColor,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = item.subtitle,
                    color = subtitleColor,
                    fontSize = 9.5.sp,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
