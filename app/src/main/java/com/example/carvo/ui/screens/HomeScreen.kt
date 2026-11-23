package com.example.carvo.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.carvo.R
import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.layout.ContentScale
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
    onNavigate: (String) -> Unit
) {
    val context = LocalContext.current
    val currentUser by viewModel.currentUser.collectAsState()
    val vehicles by viewModel.vehicles.collectAsState()
    val customers by viewModel.customers.collectAsState()
    var selectedBottomTab by remember { mutableStateOf(0) }

    val quickActions = remember {
        listOf(
            QuickActionItem("Araç Portföyüm", Icons.Default.DirectionsCar, "portfolio"),
            QuickActionItem("İlan Gir", Icons.Default.AddCircleOutline, "add_listing", badge = "4 Adım"),
            QuickActionItem("Araç Sorgulama", Icons.Default.Search, "vehicle_lookup", badge = "SBM"),
            QuickActionItem("Müşterilerim", Icons.Default.People, "customers"),
            QuickActionItem("Randevu Oluştur", Icons.Default.Event, "create_appointment"),
            QuickActionItem("Sözleşme Hazırla", Icons.Default.Description, "create_contract", badge = "4 Adım"),
            // Geliştirici 2 Modülleri
            QuickActionItem("Araç Değerleme", Icons.Default.PriceCheck, "valuation", isDev2 = true),
            QuickActionItem("Taşıt Kredisi", Icons.Default.Calculate, "loan_calculator", isDev2 = true),
            QuickActionItem("Piyasa Analizi", Icons.Default.TrendingUp, "market_analysis", isDev2 = true),
            QuickActionItem("Satış Analizi", Icons.Default.BarChart, "sales_analysis", isDev2 = true),
            QuickActionItem("Arşiv", Icons.Default.Archive, "archive", isDev2 = true),
            QuickActionItem("e-Danışman AI", Icons.Default.SmartToy, "ai_advisor", badge = "Yapay Zeka", isDev2 = true)
        )
    }

    Scaffold(
        bottomBar = {
            NavigationBar(
                containerColor = CarvoNavyPrimary,
                contentColor = CarvoCardSurface,
                tonalElevation = 8.dp
            ) {
                val navItems = listOf(
                    Triple("Ana Sayfa", Icons.Default.Home, 0),
                    Triple("Favoriler", Icons.Default.Favorite, 1),
                    Triple("Raporlarım", Icons.Default.Assessment, 2),
                    Triple("Bildirimler", Icons.Default.Notifications, 3),
                    Triple("Profil", Icons.Default.Person, 4)
                )
                navItems.forEach { (label, icon, index) ->
                    NavigationBarItem(
                        selected = selectedBottomTab == index,
                        onClick = {
                            selectedBottomTab = index
                            if (index == 4) {
                                onNavigate("auth")
                            } else if (index != 0) {
                                Toast.makeText(context, "$label sekmesi seçildi", Toast.LENGTH_SHORT).show()
                            }
                        },
                        icon = {
                            Icon(
                                imageVector = icon,
                                contentDescription = label,
                                tint = if (selectedBottomTab == index) CarvoGoldAccent else Color.White.copy(alpha = 0.6f)
                            )
                        },
                        label = {
                            Text(
                                text = label,
                                color = if (selectedBottomTab == index) CarvoGoldAccent else Color.White.copy(alpha = 0.6f),
                                fontSize = 11.sp,
                                fontWeight = if (selectedBottomTab == index) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            indicatorColor = CarvoNavyDark
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(CarvoBackground)
                .verticalScroll(rememberScrollState())
        ) {
            // 1. ÜST HEADER: Showroom Görselli Lacivert Header
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(CarvoNavyDark, CarvoNavyPrimary)
                        )
                    )
                    .padding(20.dp)
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Image(
                                painter = painterResource(id = R.drawable.carvo_app_logo),
                                contentDescription = "Carvo Logo",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .height(46.dp)
                                    .aspectRatio(1024f / 571f)
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = currentUser?.fullName ?: "Nazife Boharalı",
                                color = CarvoCardSurface,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Giriş / Hesap Ekle Butonu
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = CarvoNavyLight,
                                modifier = Modifier.clickable { onNavigate("auth") }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Login,
                                        contentDescription = "Giriş Yap / Hesap Ekle",
                                        tint = CarvoGoldAccent,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Giriş / Hesap",
                                        color = CarvoCardSurface,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            // Rol Değiştirici Buton (ADMIN / CONSULTANT)
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (currentUser?.role == "ADMIN") CarvoGoldAccent else CarvoNavyLight,
                                modifier = Modifier.clickable {
                                    val nextRole = if (currentUser?.role == "ADMIN") "CONSULTANT" else "ADMIN"
                                    viewModel.switchUserRole(nextRole)
                                    Toast.makeText(context, "Rol değiştirildi: $nextRole", Toast.LENGTH_SHORT).show()
                                }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AdminPanelSettings,
                                        contentDescription = "Rol",
                                        tint = if (currentUser?.role == "ADMIN") CarvoNavyDark else CarvoCardSurface,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = currentUser?.role ?: "ADMIN",
                                        color = if (currentUser?.role == "ADMIN") CarvoNavyDark else CarvoCardSurface,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // İstatistik Şeridi
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StatCard(
                            title = "Aktif Portföy",
                            value = "${vehicles.size} Araç",
                            icon = Icons.Default.DirectionsCar,
                            modifier = Modifier.weight(1f)
                        )
                        StatCard(
                            title = "Kayıtlı Müşteri",
                            value = "${customers.size} Kişi",
                            icon = Icons.Default.People,
                            modifier = Modifier.weight(1f)
                        )
                        StatCard(
                            title = "Sistem Durumu",
                            value = "Online",
                            icon = Icons.Default.CheckCircle,
                            isOnline = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 2. HIZLI ARAÇ SORGULAMA KARTI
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

            // 3. PLATFORMLAR ENTEGRASYON KARTI (sahibinden, arabam.com, Otomotiv)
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

            Spacer(modifier = Modifier.height(18.dp))

            // 4. HIZLI İŞLEM BUTONLARI (3 SÜTUNLU GRİD)
            Text(
                text = "Hızlı İşlemler & Modüller",
                modifier = Modifier.padding(horizontal = 20.dp),
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = CarvoNavyPrimary
            )
            Spacer(modifier = Modifier.height(10.dp))

            // 12 Modül Grid'i
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .height(480.dp)
            ) {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(quickActions) { action ->
                        QuickActionCard(
                            item = action,
                            onClick = { onNavigate(action.route) }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@Composable
fun StatCard(
    title: String,
    value: String,
    icon: ImageVector,
    isOnline: Boolean = false,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = CarvoNavyLight.copy(alpha = 0.45f)
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isOnline) CarvoSuccessGreen else CarvoGoldAccent,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                color = CarvoCardSurface,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp
            )
            Text(
                text = title,
                color = CarvoCardSurface.copy(alpha = 0.7f),
                fontSize = 10.sp,
                textAlign = TextAlign.Center
            )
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
            .height(105.dp)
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

            // Rozet (Varsa)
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
