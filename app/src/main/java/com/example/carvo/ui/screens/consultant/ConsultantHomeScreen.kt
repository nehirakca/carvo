package com.example.carvo.ui.screens.consultant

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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.DirectionsCar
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
import com.example.carvo.ui.navigation.Screen
import com.example.carvo.ui.screens.customer.CarvoNotificationBellButton
import com.example.carvo.ui.theme.*
import com.example.carvo.ui.viewmodel.CarvoViewModel
import com.example.carvo.ui.viewmodel.ConsultantViewModel
import java.text.NumberFormat
import java.util.Locale

private data class ConsultantBottomNavTab(
    val route: String,
    val label: String
)

/**
 * Satış Danışmanı alt gezinme çubuğu — 5 Sekme:
 * Ana Sayfa, Favoriler, Raporlarım, Mesajlarım, Profil.
 */
@Composable
internal fun ConsultantBottomBar(
    currentRoute: String,
    unreadNotificationCount: Int = 0,
    unreadMessageCount: Int = 0,
    onNavigateTab: (String) -> Unit
) {
    val tabs = listOf(
        ConsultantBottomNavTab(Screen.Home.route, "Ana Sayfa"),
        ConsultantBottomNavTab(Screen.Favorites.route, "Favoriler"),
        ConsultantBottomNavTab(Screen.Reports.route, "Raporlarım"),
        ConsultantBottomNavTab(Screen.Messages.route, "Mesajlarım"),
        ConsultantBottomNavTab(Screen.Profile.route, "Profil")
    )

    Surface(
        color = CarvoNavyDark,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        shadowElevation = 12.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .height(66.dp)
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            tabs.forEach { tab ->
                val selected = currentRoute == tab.route
                val iconTint = if (selected) CarvoGoldAccent else Color(0xFFA0AEC0)
                val badgeCount = if (tab.route == Screen.Messages.route) unreadMessageCount else 0

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { if (!selected) onNavigateTab(tab.route) }
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(contentAlignment = Alignment.TopEnd) {
                        Box(modifier = Modifier.padding(top = 2.dp, end = 2.dp)) {
                            when (tab.route) {
                                Screen.Home.route -> NavHomeIcon(selected = selected, tint = iconTint)
                                Screen.Favorites.route -> NavFavoritesStarIcon(selected = selected, tint = iconTint)
                                Screen.Reports.route -> NavReportsChartIcon(selected = selected, tint = iconTint)
                                Screen.Messages.route -> NavMessagesChatIcon(selected = selected, tint = iconTint)
                                else -> NavProfileUserIcon(selected = selected, tint = iconTint)
                            }
                        }
                        if (badgeCount > 0) {
                            Box(
                                modifier = Modifier
                                    .defaultMinSize(minWidth = 15.dp, minHeight = 15.dp)
                                    .clip(CircleShape)
                                    .background(CarvoGoldAccent)
                                    .padding(horizontal = 3.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (badgeCount > 9) "9+" else "$badgeCount",
                                    color = CarvoNavyDark,
                                    fontSize = 8.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    lineHeight = 9.sp
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = tab.label,
                        color = iconTint,
                        fontSize = 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

/**
 * Mockup uyumlu kavisli koyu lacivert + altın şeritli üst başlık çubuğu
 * (Arşiv, Piyasa Analizi, Satış Analizi, e-danışman Yapay Zeka ekranları için ortak)
 */
@Composable
internal fun ConsultantCurvedHeader(
    title: String,
    subtitle: String? = null,
    titleColor: Color = CarvoGoldAccent,
    onNavigateBack: (() -> Unit)? = null,
    leadingContent: (@Composable () -> Unit)? = null,
    trailingContent: (@Composable () -> Unit)? = null
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(CarvoBackground)
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(82.dp)
        ) {
            val w = size.width
            val h = size.height
            val curveHeight = 14.dp.toPx()

            val navyPath = Path().apply {
                moveTo(0f, 0f)
                lineTo(w, 0f)
                lineTo(w, h - curveHeight)
                quadraticTo(w / 2f, h + curveHeight * 0.45f, 0f, h - curveHeight)
                close()
            }
            drawPath(
                path = navyPath,
                brush = Brush.verticalGradient(listOf(CarvoNavyDark, CarvoNavyPrimary))
            )

            val goldLine = Path().apply {
                moveTo(0f, h - curveHeight)
                quadraticTo(w / 2f, h + curveHeight * 0.45f, w, h - curveHeight)
            }
            drawPath(
                path = goldLine,
                color = CarvoGoldAccent.copy(alpha = 0.7f),
                style = Stroke(width = 1.8.dp.toPx())
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 10.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (onNavigateBack != null) {
                IconButton(onClick = onNavigateBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Geri",
                        tint = CarvoGoldLight
                    )
                }
            } else {
                Spacer(modifier = Modifier.width(12.dp))
            }

            if (leadingContent != null) {
                leadingContent()
                Spacer(modifier = Modifier.width(10.dp))
            }

            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = if (leadingContent == null) Alignment.CenterHorizontally else Alignment.Start
            ) {
                Text(
                    text = title,
                    color = titleColor,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        color = Color.White.copy(alpha = 0.75f),
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (trailingContent != null) {
                trailingContent()
            } else if (onNavigateBack != null && leadingContent == null) {
                Spacer(modifier = Modifier.width(48.dp))
            }
        }
    }
}

internal fun formatTryCurrency(amount: Double): String {
    val nf = NumberFormat.getNumberInstance(Locale.forLanguageTag("tr-TR"))
    nf.maximumFractionDigits = 0
    return "${nf.format(amount)} TL"
}

/**
 * Satış Danışmanı (CONSULTANT) Ana Ekranı — Görsel Mockup Uyumlu
 * Temiz CARVO Hero + Görseldeki Özel İkonlu 5 Satırlı Modül Izgarası
 * Dosya Sahibi: Nehir Akca (feat/consultant-panel)
 */
@Composable
fun ConsultantHomeScreen(
    viewModel: CarvoViewModel,
    consultantViewModel: ConsultantViewModel,
    onNavigate: (String) -> Unit,
    onNavigateTab: (String) -> Unit,
    onLogout: () -> Unit
) {
    val context = LocalContext.current
    val currentUser by viewModel.currentUser.collectAsState()
    val notifications by consultantViewModel.notifications.collectAsState()

    LaunchedEffect(Unit) {
        consultantViewModel.refreshDashboard()
    }

    val unreadCount = notifications.count { !it.isRead }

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
                .padding(bottom = innerPadding.calculateBottomPadding())
                .background(CarvoBackground)
                .verticalScroll(rememberScrollState())
        ) {
            // 1. TEMİZ SHOWROOM HERO BANNER (Yalnızca CARVO başlığı + danışman rozeti)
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

                // Alt kavisli beyaz geçiş + ince altın çizgi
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

                // Merkez: CARVO + Danışman Adı & Rozeti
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
                    Spacer(modifier = Modifier.height(6.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = CarvoNavyDark.copy(alpha = 0.72f),
                        border = BorderStroke(1.dp, CarvoGoldAccent.copy(alpha = 0.7f))
                    ) {
                        Text(
                            text = "${currentUser?.fullName ?: "Danışman"} • Satış Danışmanı",
                            color = CarvoGoldLight,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            // 2. ANA MODÜL IZGARASI (GÖRSELDEKİ İKONLAR VE 5 SATIRLI DÜZEN)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // SATIR 1: Araç Sorgulama (1 birim) + Platformlar (2 birim)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CustomIconTile(
                        title = "Araç\nSorgulama",
                        modifier = Modifier
                            .weight(1f)
                            .height(106.dp),
                        onClick = { onNavigate(Screen.VehicleLookup.route) }
                    ) {
                        VehicleLookupMockupIcon()
                    }

                    // Platformlar Kartı (sahibinden • arabam.com • Carvo)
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
                                PlatformMiniBadge(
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
                                PlatformMiniBadge(
                                    label = "arabam",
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
                                PlatformMiniBadge(
                                    label = "Carvo",
                                    bgColor = CarvoNavyDark,
                                    content = {
                                        Icon(
                                            imageVector = Icons.Default.DirectionsCar,
                                            contentDescription = "Carvo",
                                            tint = CarvoGoldAccent,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    },
                                    onClick = { onNavigate(Screen.Portfolio.route) }
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = CarvoTextSecondary,
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clickable { onNavigate(Screen.Portfolio.route) }
                                )
                            }
                        }
                    }
                }

                // SATIR 2: Araç Değerleme + İlan Gir (2 Geniş Kart)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CustomIconTile(
                        title = "Araç Değerleme",
                        modifier = Modifier
                            .weight(1f)
                            .height(94.dp),
                        onClick = { onNavigate(Screen.Valuation.route) }
                    ) {
                        ValuationMockupIcon()
                    }
                    CustomIconTile(
                        title = "İlan Gir",
                        modifier = Modifier
                            .weight(1f)
                            .height(94.dp),
                        onClick = { onNavigate(Screen.AddListing.route) }
                    ) {
                        AddListingMockupIcon()
                    }
                }

                // SATIR 3: Taşıt Kredisi Hesapla • Piyasa Analizi • Müşterilerim
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CustomIconTile(
                        title = "Taşıt Kredisi\nHesapla",
                        modifier = Modifier
                            .weight(1f)
                            .height(102.dp),
                        onClick = { onNavigate(Screen.LoanCalculator.route) }
                    ) {
                        LoanCalculatorMockupIcon()
                    }
                    CustomIconTile(
                        title = "Piyasa Analizi",
                        modifier = Modifier
                            .weight(1f)
                            .height(102.dp),
                        onClick = { onNavigate(Screen.MarketAnalysis.route) }
                    ) {
                        MarketAnalysisMockupIcon()
                    }
                    CustomIconTile(
                        title = "Müşterilerim",
                        modifier = Modifier
                            .weight(1f)
                            .height(102.dp),
                        onClick = { onNavigate(Screen.Customers.route) }
                    ) {
                        CustomersMockupIcon()
                    }
                }

                // SATIR 4: Randevularım • Satış Analizi • Araç Portföyüm
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CustomIconTile(
                        title = "Randevularım",
                        modifier = Modifier
                            .weight(1f)
                            .height(102.dp),
                        onClick = { onNavigate(Screen.ManageAppointments.route) }
                    ) {
                        AppointmentsMockupIcon()
                    }
                    CustomIconTile(
                        title = "Satış Analizi",
                        modifier = Modifier
                            .weight(1f)
                            .height(102.dp),
                        onClick = { onNavigate(Screen.SalesAnalysis.route) }
                    ) {
                        SalesAnalysisMockupIcon()
                    }
                    CustomIconTile(
                        title = "Araç Portföyüm",
                        modifier = Modifier
                            .weight(1f)
                            .height(102.dp),
                        onClick = { onNavigate(Screen.Portfolio.route) }
                    ) {
                        PortfolioMockupIcon()
                    }
                }

                // SATIR 5: Sözleşme Hazırla • Arşiv • e-danışman Yapay Zeka
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CustomIconTile(
                        title = "Sözleşme\nHazırla",
                        modifier = Modifier
                            .weight(1f)
                            .height(106.dp),
                        onClick = { onNavigate(Screen.CreateContract.route) }
                    ) {
                        ContractMockupIcon()
                    }
                    CustomIconTile(
                        title = "Arşiv",
                        modifier = Modifier
                            .weight(1f)
                            .height(106.dp),
                        onClick = { onNavigate(Screen.Archive.route) }
                    ) {
                        ArchiveMockupIcon()
                    }

                    // e-danışman Yapay Zeka — Koyu Lacivert Fütüristik Kart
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
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun CustomIconTile(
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
            Box(
                modifier = Modifier.height(44.dp),
                contentAlignment = Alignment.Center
            ) {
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
private fun PlatformMiniBadge(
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
