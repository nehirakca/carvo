package com.example.carvo.ui.screens.consultant

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.carvo.ui.components.NetworkSettingsDialog
import com.example.carvo.ui.navigation.Screen
import com.example.carvo.ui.theme.*
import com.example.carvo.ui.viewmodel.CarvoViewModel
import com.example.carvo.ui.viewmodel.ConsultantViewModel

/**
 * Satış Danışmanı (CONSULTANT) Profil Ekranı — Kimlik, Şube, KVKK & Çıkış İşlemleri
 * Dosya Sahibi: Nehir Akca (feat/consultant-panel)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConsultantProfileScreen(
    viewModel: CarvoViewModel,
    consultantViewModel: ConsultantViewModel,
    onNavigateTab: (String) -> Unit,
    onNavigate: (String) -> Unit,
    onLogout: () -> Unit
) {
    val currentUser by viewModel.currentUser.collectAsState()
    val notifications by consultantViewModel.notifications.collectAsState()
    val performance by consultantViewModel.performance.collectAsState()

    var showNetworkDialog by remember { mutableStateOf(false) }
    var showKvkkDialog by remember { mutableStateOf(false) }
    var showLogoutConfirm by remember { mutableStateOf(false) }

    val unreadCount = notifications.count { !it.isRead }

    LaunchedEffect(Unit) {
        consultantViewModel.fetchNotifications()
        consultantViewModel.fetchPerformanceReport()
    }

    if (showNetworkDialog) {
        NetworkSettingsDialog(
            viewModel = viewModel,
            onDismiss = { showNetworkDialog = false }
        )
    }

    if (showKvkkDialog) {
        AlertDialog(
            onDismissRequest = { showKvkkDialog = false },
            containerColor = CarvoCardSurface,
            title = {
                Text(
                    text = "Carvo KVKK & Veri İzolasyonu",
                    color = CarvoNavyPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp
                )
            },
            text = {
                Text(
                    text = "Carvo Satış Danışmanı panelinde 6698 sayılı KVKK uyarınca tam veri izolasyonu uygulanmaktadır.\n\n" +
                        "• Yalnızca kendi portföyünüzdeki araçları, size atanmış müşterileri, randevularınızı ve sözleşmelerinizi görüntüleyebilirsiniz.\n" +
                        "• Diğer danışmanların müşteri iletişim verilerine erişim JWT düzeyinde engellenmiştir.\n" +
                        "• Yeni eklediğiniz ilanlar Carvo yönetici onayından geçerek yayına alınır.",
                    color = CarvoTextSecondary,
                    fontSize = 13.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = { showKvkkDialog = false },
                    colors = ButtonDefaults.buttonColors(containerColor = CarvoNavyPrimary)
                ) {
                    Text("Anladım", color = CarvoGoldLight, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    if (showLogoutConfirm) {
        AlertDialog(
            onDismissRequest = { showLogoutConfirm = false },
            containerColor = CarvoCardSurface,
            title = {
                Text(
                    text = "Oturumu Kapat",
                    color = CarvoNavyPrimary,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "Carvo Satış Danışmanı hesabınızdan çıkış yapmak istediğinize emin misiniz?",
                    color = CarvoTextSecondary,
                    fontSize = 13.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showLogoutConfirm = false
                        onLogout()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC62828))
                ) {
                    Text("Çıkış Yap", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutConfirm = false }) {
                    Text("Vazgeç", color = CarvoTextSecondary)
                }
            }
        )
    }

    Scaffold(
        containerColor = CarvoBackground,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Danışman Profili",
                        color = CarvoCardSurface,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
                },
                navigationIcon = {
                    IconButton(onClick = { onNavigateTab(Screen.Home.route) }) {
                        Icon(Icons.Default.Home, contentDescription = "Ana Sayfa", tint = CarvoGoldAccent)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = CarvoNavyPrimary)
            )
        },
        bottomBar = {
            ConsultantBottomBar(
                currentRoute = Screen.Profile.route,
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
            // 1. KİMLİK BAŞLIĞI
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(CarvoNavyDark, CarvoNavyPrimary)
                        )
                    )
                    .padding(22.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(CarvoGoldAccent),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = (currentUser?.fullName ?: "C").take(1).uppercase(),
                            color = CarvoNavyDark,
                            fontSize = 30.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = currentUser?.fullName ?: "Carvo Satış Danışmanı",
                        color = CarvoCardSurface,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(5.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = CarvoGoldAccent.copy(alpha = 0.22f),
                        border = BorderStroke(1.dp, CarvoGoldAccent)
                    ) {
                        Text(
                            text = "Satış Danışmanı",
                            color = CarvoGoldLight,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 2. KİMLİK & ŞUBE BİLGİLERİ
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = CarvoCardSurface),
                    border = BorderStroke(1.dp, CarvoBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Kimlik & Şube Bilgileri",
                            color = CarvoNavyPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                        HorizontalDivider(color = CarvoDivider)
                        ProfileInfoRow(Icons.Default.Email, "E-posta", currentUser?.email ?: "-")
                        ProfileInfoRow(Icons.Default.Phone, "Telefon", currentUser?.phone ?: "-")
                        ProfileInfoRow(Icons.Default.Store, "Şube Kodu", currentUser?.branchId ?: "CRV-MERKEZ-01")
                        ProfileInfoRow(Icons.Default.Badge, "Yetki Rolü", "Carvo Satış Danışmanı (CONSULTANT)")
                        ProfileInfoRow(
                            Icons.Default.DirectionsCar,
                            "Portföy Özeti",
                            "${performance?.acquiredVehiclesCount ?: 0} Araç • ${performance?.totalSoldCount ?: 0} Satış"
                        )
                    }
                }

                // 3. KVKK & GÜVENLİK KARTI
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = CarvoCardSurface),
                    border = BorderStroke(1.dp, CarvoBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(6.dp)) {
                        ProfileActionRow(
                            icon = Icons.Default.VerifiedUser,
                            iconTint = CarvoSuccessGreen,
                            title = "KVKK & Veri İzolasyonu Onayı",
                            subtitle = "Onaylandı • 6698 Sayılı Kanun Uyumlu",
                            onClick = { showKvkkDialog = true }
                        )
                        HorizontalDivider(color = CarvoDivider, modifier = Modifier.padding(horizontal = 12.dp))
                        ProfileActionRow(
                            icon = Icons.Default.Archive,
                            iconTint = CarvoNavyPrimary,
                            title = "Kişisel Arşivim",
                            subtitle = "Satılan araçlar, sözleşmeler ve müşteriler",
                            onClick = { onNavigate(Screen.Archive.route) }
                        )
                        HorizontalDivider(color = CarvoDivider, modifier = Modifier.padding(horizontal = 12.dp))
                        ProfileActionRow(
                            icon = Icons.Default.Dns,
                            iconTint = CarvoGoldAccent,
                            title = "Sunucu & Ağ Ayarları",
                            subtitle = "Backend API bağlantı yapılandırması",
                            onClick = { showNetworkDialog = true }
                        )
                    }
                }

                // 4. ÇIKIŞ YAP BUTONU
                Button(
                    onClick = { showLogoutConfirm = true },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC62828)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Icon(Icons.Default.Logout, contentDescription = null, tint = Color.White)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Oturumu Kapat (Çıkış Yap)",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
            }
        }
    }
}

@Composable
private fun ProfileInfoRow(
    icon: ImageVector,
    label: String,
    value: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = CarvoGoldAccent,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column {
            Text(text = label, color = CarvoTextSecondary, fontSize = 11.sp)
            Text(text = value, color = CarvoNavyPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
        }
    }
}

@Composable
private fun ProfileActionRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(22.dp))
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, color = CarvoNavyPrimary, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
            Text(text = subtitle, color = CarvoTextSecondary, fontSize = 11.5.sp)
        }
        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = CarvoTextSecondary)
    }
}
