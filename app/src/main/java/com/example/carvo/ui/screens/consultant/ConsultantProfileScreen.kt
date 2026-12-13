package com.example.carvo.ui.screens.consultant

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.carvo.ui.components.EditProfileDialog
import com.example.carvo.ui.components.ProfileAvatarCircle
import com.example.carvo.ui.navigation.Screen
import com.example.carvo.ui.theme.*
import com.example.carvo.ui.viewmodel.CarvoViewModel
import com.example.carvo.ui.viewmodel.ConsultantViewModel

/**
 * Satış Danışmanı (CONSULTANT) Profil Ekranı — Müşteri Profili ile Birebir Tasarım Dili
 * Kimlik Kartı, 3'lü Özet Şeridi, Hesap Bilgileri, Carvo Showroom & KVKK, Çıkış İşlemleri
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

    var showKvkkDialog by remember { mutableStateOf(false) }
    var showLogoutConfirm by remember { mutableStateOf(false) }
    var showEditProfileDialog by remember { mutableStateOf(false) }

    val unreadCount = notifications.count { !it.isRead }

    LaunchedEffect(Unit) {
        consultantViewModel.fetchNotifications()
        consultantViewModel.fetchPerformanceReport()
    }

    if (showKvkkDialog) {
        AlertDialog(
            onDismissRequest = { showKvkkDialog = false },
            containerColor = CarvoCardSurface,
            title = {
                Text(
                    text = "Carvo KVKK & Gizlilik",
                    color = CarvoNavyPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp
                )
            },
            text = {
                Text(
                    text = "Carvo Satış Danışmanı panelinde 6698 sayılı Kişisel Verilerin Korunması Kanunu (KVKK) kapsamında tam veri izolasyonu uygulanmaktadır.\n\n" +
                        "• Yalnızca kendi portföyünüzdeki araçları, size atanmış müşterileri, randevularınızı ve sözleşmelerinizi görüntüleyebilirsiniz.\n" +
                        "• Diğer danışmanların müşteri iletişim verilerine erişim JWT düzeyinde engellenmiştir.",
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
                    text = "Carvo hesabınızdan çıkış yapmak istediğinize emin misiniz?",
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

    if (showEditProfileDialog) {
        EditProfileDialog(
            currentUser = currentUser,
            viewModel = viewModel,
            onDismiss = { showEditProfileDialog = false }
        )
    }

    Scaffold(
        containerColor = CarvoBackground,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Profilim",
                        color = CarvoCardSurface,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
                },
                actions = {
                    IconButton(onClick = { showEditProfileDialog = true }) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Profili Düzenle",
                            tint = CarvoGoldAccent
                        )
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
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. KİMLİK KARTI (Müşteri Profili ile Birebir)
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = CarvoNavyPrimary),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.horizontalGradient(listOf(CarvoNavyDark, CarvoNavyPrimary)))
                        .padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ProfileAvatarCircle(
                        avatarUrl = currentUser?.avatarUrl,
                        fullName = currentUser?.fullName ?: "D",
                        size = 64.dp,
                        showCameraBadge = false
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column {
                        Text(
                            text = currentUser?.fullName ?: "Carvo Satış Danışmanı",
                            color = Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = CarvoGoldAccent.copy(alpha = 0.22f),
                            border = BorderStroke(1.dp, CarvoGoldAccent)
                        ) {
                            Text(
                                text = "Carvo Satış Danışmanı",
                                color = CarvoGoldLight,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }

            // 2. 3'LÜ ÖZET ŞERİDİ
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ConsultantStatMiniCard(
                    value = "${performance?.acquiredVehiclesCount ?: 0}",
                    label = "Portföyüm",
                    modifier = Modifier.weight(1f)
                ) {
                    onNavigateTab(Screen.Portfolio.route)
                }
                ConsultantStatMiniCard(
                    value = "${performance?.totalCustomersCount ?: 0}",
                    label = "Müşteriler",
                    modifier = Modifier.weight(1f)
                ) {
                    onNavigate(Screen.Customers.route)
                }
                ConsultantStatMiniCard(
                    value = "${performance?.totalSoldCount ?: 0}",
                    label = "Satışlarım",
                    modifier = Modifier.weight(1f)
                ) {
                    onNavigateTab(Screen.Reports.route)
                }
            }

            // 3. HESAP BİLGİLERİ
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
                    Text("Hesap Bilgileri", color = CarvoNavyPrimary, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    HorizontalDivider(color = CarvoDivider)
                    ProfileInfoRow(Icons.Default.Email, "E-posta", currentUser?.email ?: "-")
                    ProfileInfoRow(Icons.Default.Phone, "Telefon", currentUser?.phone ?: "-")
                    ProfileInfoRow(Icons.Default.Store, "Şube Kodu", currentUser?.branchId ?: "CRV-MERKEZ-01")
                }
            }

            // 4. DESTEK & KVKK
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
                        title = "KVKK & Gizlilik Aydınlatması",
                        subtitle = "6698 Sayılı Kanun kapsamında veri güvenliği",
                        onClick = { showKvkkDialog = true }
                    )
                }
            }

            // 5. ÇIKIŞ YAP
            Button(
                onClick = { showLogoutConfirm = true },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC62828)),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = Color.White)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Oturumu Kapat (Çıkış Yap)", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }
        }
    }
}

@Composable
private fun ConsultantStatMiniCard(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier.clickable { onClick() },
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = CarvoCardSurface),
        border = BorderStroke(1.dp, CarvoBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, color = CarvoGoldAccent, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
            Spacer(modifier = Modifier.height(2.dp))
            Text(label, color = CarvoNavyPrimary, fontWeight = FontWeight.SemiBold, fontSize = 11.sp, maxLines = 1)
        }
    }
}

@Composable
private fun ProfileInfoRow(
    icon: ImageVector,
    label: String,
    value: String
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = CarvoGoldAccent, modifier = Modifier.size(18.dp))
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
