package com.example.carvo.ui.screens.customer

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.carvo.ui.components.EditProfileDialog
import com.example.carvo.ui.components.ProfileAvatarCircle
import com.example.carvo.ui.navigation.Screen
import com.example.carvo.ui.theme.*
import com.example.carvo.ui.viewmodel.CarvoViewModel
import com.example.carvo.ui.viewmodel.CustomerViewModel

/**
 * Müşteri (CUSTOMER) Profil Ekranı — Carvo Yeni Kurumsal Tasarım Dili
 * Kimlik, Özet İstatistikler, Carvo Showroom İletişim, KVKK & Çıkış İşlemleri
 * Dosya Sahibi: Nehir Akca (feat/customer-panel)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerProfileScreen(
    viewModel: CarvoViewModel,
    customerViewModel: CustomerViewModel,
    onNavigateTab: (String) -> Unit,
    onLogout: () -> Unit
) {
    val context = LocalContext.current
    val currentUser by viewModel.currentUser.collectAsState()
    val summary by customerViewModel.summary.collectAsState()
    val notifications by customerViewModel.notifications.collectAsState()
    val unreadMessages by customerViewModel.totalUnreadMessages.collectAsState()

    var showKvkkDialog by remember { mutableStateOf(false) }
    var showContactDialog by remember { mutableStateOf(false) }
    var showLogoutConfirm by remember { mutableStateOf(false) }
    var showEditProfileDialog by remember { mutableStateOf(false) }

    val unreadCount = notifications.count { !it.isRead }

    LaunchedEffect(Unit) {
        customerViewModel.fetchSummary()
        customerViewModel.fetchNotifications()
        customerViewModel.fetchMessageThreads()
    }

    if (showKvkkDialog) {
        AlertDialog(
            onDismissRequest = { showKvkkDialog = false },
            containerColor = CarvoCardSurface,
            title = { Text("Carvo KVKK & Gizlilik", color = CarvoNavyPrimary, fontWeight = FontWeight.Bold, fontSize = 17.sp) },
            text = {
                Text(
                    text = "Kişisel verileriniz 6698 sayılı Kişisel Verilerin Korunması Kanunu (KVKK) kapsamında Carvo güvencesiyle korunmaktadır.\n\n" +
                        "• Favorileriniz ve test sürüşü randevularınız yalnızca size özel olarak saklanır.\n" +
                        "• İletişim bilgileriniz yalnızca seçtiğiniz araçla ilgilenen yetkili Carvo satış danışmanı ile paylaşılır.",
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

    if (showContactDialog) {
        AlertDialog(
            onDismissRequest = { showContactDialog = false },
            containerColor = CarvoCardSurface,
            title = { Text("Carvo Showroom İletişim", color = CarvoNavyPrimary, fontWeight = FontWeight.Bold, fontSize = 17.sp) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Carvo Merkez Showroom", color = CarvoNavyPrimary, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                    Text("Büyükdere Cad. No:142 Maslak / İstanbul", color = CarvoTextSecondary, fontSize = 13.sp)
                    Text("Telefon: 0212 900 44 00", color = CarvoTextSecondary, fontSize = 13.sp)
                    Text("Çalışma Saatleri: Her gün 09:00 – 19:00", color = CarvoTextSecondary, fontSize = 12.5.sp)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showContactDialog = false
                        context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:02129004400")))
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CarvoNavyPrimary)
                ) {
                    Icon(Icons.Default.Call, contentDescription = null, tint = CarvoGoldAccent, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Hemen Ara", color = CarvoGoldLight, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showContactDialog = false }) {
                    Text("Kapat", color = CarvoTextSecondary)
                }
            }
        )
    }

    if (showLogoutConfirm) {
        AlertDialog(
            onDismissRequest = { showLogoutConfirm = false },
            containerColor = CarvoCardSurface,
            title = { Text("Oturumu Kapat", color = CarvoNavyPrimary, fontWeight = FontWeight.Bold) },
            text = { Text("Carvo hesabınızdan çıkış yapmak istediğinize emin misiniz?", color = CarvoTextSecondary, fontSize = 13.sp) },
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
            CustomerBottomBar(
                currentRoute = Screen.Profile.route,
                unreadNotificationCount = unreadCount,
                unreadMessageCount = unreadMessages,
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
            // 1. KİMLİK KARTI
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
                        fullName = currentUser?.fullName ?: "M",
                        size = 64.dp,
                        showCameraBadge = false
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column {
                        Text(
                            text = currentUser?.fullName ?: "Carvo Müşterisi",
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
                                text = "Carvo Müşterisi",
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
                CustomerStatMiniCard("${summary.favoritesCount}", "Favori", Modifier.weight(1f)) {
                    onNavigateTab(Screen.Favorites.route)
                }
                CustomerStatMiniCard("${summary.upcomingAppointmentsCount}", "Aktif Randevu", Modifier.weight(1f)) {
                    onNavigateTab(Screen.Reports.route)
                }
                CustomerStatMiniCard("${summary.completedAppointmentsCount}", "Tamamlanan", Modifier.weight(1f)) {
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
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Hesap Bilgileri", color = CarvoNavyPrimary, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    HorizontalDivider(color = CarvoDivider)
                    CustomerProfileInfoRow(Icons.Default.Email, "E-posta", currentUser?.email ?: "-")
                    CustomerProfileInfoRow(Icons.Default.Phone, "Telefon", currentUser?.phone ?: "-")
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
                    CustomerProfileActionRow(
                        icon = Icons.Default.Storefront,
                        iconTint = CarvoGoldAccent,
                        title = "Carvo Showroom & İletişim",
                        subtitle = "Adres, çalışma saatleri ve telefon",
                        onClick = { showContactDialog = true }
                    )
                    HorizontalDivider(color = CarvoDivider, modifier = Modifier.padding(horizontal = 12.dp))
                    CustomerProfileActionRow(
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
private fun CustomerStatMiniCard(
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
private fun CustomerProfileInfoRow(icon: ImageVector, label: String, value: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = CarvoGoldAccent, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(10.dp))
        Column {
            Text(label, color = CarvoTextSecondary, fontSize = 11.sp)
            Text(value, color = CarvoNavyPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
        }
    }
}

@Composable
private fun CustomerProfileActionRow(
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
        Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(22.dp))
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = CarvoNavyPrimary, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
            Text(subtitle, color = CarvoTextSecondary, fontSize = 11.5.sp)
        }
        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = CarvoTextSecondary)
    }
}
