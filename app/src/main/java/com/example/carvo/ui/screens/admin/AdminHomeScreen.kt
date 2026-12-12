package com.example.carvo.ui.screens.admin

import android.content.Intent
import android.net.Uri
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.carvo.R
import com.example.carvo.ui.components.CarvoBottomBar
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
    val notifState by adminViewModel.notifications.collectAsState()

    LaunchedEffect(Unit) {
        adminViewModel.loadDashboardSummary()
    }

    val unreadCount = notifState.unreadCount + notifState.pendingApprovals.size

    Scaffold(
        containerColor = Color(0xFFF4F6F9),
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
                .verticalScroll(rememberScrollState())
        ) {
            // ÜST SHOWROOM HERO BANNER (Yalnızca ortalanmış CARVO başlığı)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(205.dp)
                    .background(Color(0xFF111827))
            ) {
                AsyncImage(
                    model = "https://images.unsplash.com/photo-1503376780353-7e6692767b70?auto=format&fit=crop&w=1200&q=85",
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
                                    Color(0xFF0F172A).copy(alpha = 0.78f),
                                    Color(0xFF1B263B).copy(alpha = 0.42f),
                                    Color(0xFF0F172A).copy(alpha = 0.72f)
                                )
                            )
                        )
                )

                Text(
                    text = "CARVO",
                    color = Color.White,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 7.sp,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(bottom = 14.dp)
                )

                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(26.dp)
                        .align(Alignment.BottomCenter)
                ) {
                    val path = Path().apply {
                        moveTo(0f, 0f)
                        quadraticTo(size.width / 2f, size.height * 1.9f, size.width, 0f)
                        lineTo(size.width, size.height)
                        lineTo(0f, size.height)
                        close()
                    }
                    drawPath(path = path, color = Color(0xFFF4F6F9))
                }
            }

            // Kart Grid Alanı (carvo-images PNG görselleriyle tam sığdırılmış)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // SATIR 1: Araç Sorgulama (1f) + Platformlar (2f)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ImageModuleCard(
                        title = "Araç\nSorgulama",
                        drawableRes = R.drawable.card_arac_sorgulama,
                        modifier = Modifier
                            .weight(1f)
                            .height(112.dp),
                        onClick = { onNavigate("vehicle_lookup") }
                    )

                    // Platformlar Kartı (gerçek platformlar.png görseli + 3 tıklanabilir bölge)
                    Card(
                        modifier = Modifier
                            .weight(2f)
                            .height(112.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "Platformlar",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF1B263B)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.card_platformlar),
                                    contentDescription = "Platformlar",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxSize()
                                )
                                // 3 eşit tıklanabilir alan: sahibinden | arabam.com | Carvo Showroom
                                Row(modifier = Modifier.fillMaxSize()) {
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                            .clickable {
                                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.sahibinden.com/")))
                                            }
                                    )
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                            .clickable {
                                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.arabam.com/")))
                                            }
                                    )
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                            .clickable { onNavigate("showroom") }
                                    )
                                }
                            }
                        }
                    }
                }

                // SATIR 2: Araç Değerleme (1f) + İlan Gir (1f)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ImageModuleCard(
                        title = "Araç Değerleme",
                        drawableRes = R.drawable.card_arac_degerleme,
                        imageHeight = 46,
                        modifier = Modifier
                            .weight(1f)
                            .height(96.dp),
                        onClick = { onNavigate("valuation") }
                    )
                    ImageModuleCard(
                        title = "İlan Gir",
                        drawableRes = R.drawable.card_ilan_gir,
                        imageHeight = 46,
                        modifier = Modifier
                            .weight(1f)
                            .height(96.dp),
                        onClick = { onNavigate("add_listing") }
                    )
                }

                // SATIR 3: Piyasa Analizi | Müşterilerim | Gelen Randevular
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ImageModuleCard(
                        title = "Piyasa Analizi",
                        drawableRes = R.drawable.card_piyasa_analizi,
                        modifier = Modifier
                            .weight(1f)
                            .height(106.dp),
                        onClick = { onNavigate("market_analysis") }
                    )
                    ImageModuleCard(
                        title = "Müşterilerim",
                        drawableRes = R.drawable.card_musterilerim,
                        modifier = Modifier
                            .weight(1f)
                            .height(106.dp),
                        onClick = { onNavigate("customers") }
                    )
                    ImageModuleCard(
                        title = "Gelen\nRandevular",
                        drawableRes = R.drawable.card_gelen_randevular,
                        modifier = Modifier
                            .weight(1f)
                            .height(106.dp),
                        onClick = { onNavigate("manage_appointments") }
                    )
                }

                // SATIR 4: Satış Analizi | Araç Portföyüm | Sözleşme Hazırla
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ImageModuleCard(
                        title = "Satış Analizi",
                        drawableRes = R.drawable.card_satis_analizi,
                        modifier = Modifier
                            .weight(1f)
                            .height(106.dp),
                        onClick = { onNavigate("sales_analysis") }
                    )
                    ImageModuleCard(
                        title = "Araç Portföyüm",
                        drawableRes = R.drawable.card_arac_portfoyum,
                        modifier = Modifier
                            .weight(1f)
                            .height(106.dp),
                        onClick = { onNavigate("portfolio") }
                    )
                    ImageModuleCard(
                        title = "Sözleşme\nHazırla",
                        drawableRes = R.drawable.card_sozlesme_hazirla,
                        modifier = Modifier
                            .weight(1f)
                            .height(106.dp),
                        onClick = { onNavigate("create_contract") }
                    )
                }

                // SATIR 5: Arşiv | e-danışman Yapay Zeka (tam sığdırılmış görsel)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ImageModuleCard(
                        title = "Arşiv",
                        drawableRes = R.drawable.card_arsiv,
                        modifier = Modifier
                            .weight(1f)
                            .height(110.dp),
                        onClick = { onNavigate("archive") }
                    )
                    Card(
                        modifier = Modifier
                            .weight(1f)
                            .height(110.dp)
                            .clickable { onNavigate("ai_advisor") },
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF0F172A)),
                        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.card_e_danisman),
                            contentDescription = "e-danışman Yapay Zeka",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}

@Composable
private fun ImageModuleCard(
    title: String,
    @DrawableRes drawableRes: Int,
    modifier: Modifier = Modifier,
    imageHeight: Int = 48,
    onClick: () -> Unit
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
            Image(
                painter = painterResource(id = drawableRes),
                contentDescription = title,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .height(imageHeight.dp)
                    .fillMaxWidth()
            )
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
