package com.example.carvo.ui.screens.admin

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
import com.example.carvo.ui.components.CarvoBottomBar
import com.example.carvo.ui.components.EditProfileDialog
import com.example.carvo.ui.components.ProfileAvatarCircle
import com.example.carvo.ui.theme.*
import com.example.carvo.ui.viewmodel.AdminViewModel
import com.example.carvo.ui.viewmodel.CarvoViewModel

/**
 * İşletme Sahibi (ADMIN) Profil Ekranı — Müşteri Profili ile Birebir Tasarım Dili
 * Kimlik Kartı, 3'lü Özet Şeridi, Hesap Bilgileri, Yönetim / Showroom / KVKK, Çıkış İşlemleri
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminProfileScreen(
    viewModel: CarvoViewModel,
    adminViewModel: AdminViewModel,
    onNavigateTab: (String) -> Unit,
    onNavigate: (String) -> Unit,
    onLogout: () -> Unit
) {
    val currentUser by viewModel.currentUser.collectAsState()
    val notifState by adminViewModel.notifications.collectAsState()
    val vehicles by adminViewModel.vehicles.collectAsState()
    val customers by adminViewModel.customers.collectAsState()
    val consultants by adminViewModel.consultants.collectAsState()
    val kpi by adminViewModel.kpi.collectAsState()

    var showKvkkDialog by remember { mutableStateOf(false) }
    var showLogoutConfirm by remember { mutableStateOf(false) }
    var showEditProfileDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        adminViewModel.loadDashboardSummary()
    }

    if (showKvkkDialog) {
        AlertDialog(
            onDismissRequest = { showKvkkDialog = false },
            containerColor = CarvoCardSurface,
            title = { Text("Carvo KVKK & Gizlilik", color = CarvoNavyPrimary, fontWeight = FontWeight.Bold, fontSize = 17.sp) },
            text = {
                Text(
                    text = "Carvo kurumsal yönetim panelindeki tüm araç, müşteri, sözleşme ve finansal kayıtlar 6698 sayılı KVKK kapsamında korunmaktadır.\n\n" +
                        "• Danışman bazlı veri izolasyonu ve rol tabanlı erişim kontrolleri aktif olarak çalışır.\n" +
                        "• İşletme sahibi yetkisiyle tüm galeri operasyonlarını ve personel yetkilendirmelerini yönetebilirsiniz.",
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
            CarvoBottomBar(
                currentRoute = "profile",
                unreadNotificationCount = notifState.unreadCount + notifState.pendingApprovals.size,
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
                        fullName = currentUser?.fullName ?: "Y",
                        size = 64.dp,
                        showCameraBadge = false
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column {
                        Text(
                            text = currentUser?.fullName ?: "Carvo İşletme Sahibi",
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
                                text = "Carvo İşletme Sahibi",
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
                AdminStatMiniCard(
                    value = "${kpi?.activeCount ?: vehicles.size}",
                    label = "Aktif Stok",
                    modifier = Modifier.weight(1f)
                ) {
                    onNavigate("portfolio")
                }
                AdminStatMiniCard(
                    value = "${customers.size}",
                    label = "Müşteriler",
                    modifier = Modifier.weight(1f)
                ) {
                    onNavigate("customers")
                }
                AdminStatMiniCard(
                    value = "${consultants.size}",
                    label = "Danışman",
                    modifier = Modifier.weight(1f)
                ) {
                    onNavigate("staff_management")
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
                    AdminProfileInfoRow(Icons.Default.Email, "E-posta", currentUser?.email ?: "-")
                    AdminProfileInfoRow(Icons.Default.Phone, "Telefon", currentUser?.phone ?: "-")
                    AdminProfileInfoRow(Icons.Default.Store, "Şube Kodu", currentUser?.branchId ?: "CRV-MERKEZ-01")
                }
            }

            // 4. YÖNETİM, DESTEK & KVKK
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = CarvoCardSurface),
                border = BorderStroke(1.dp, CarvoBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(6.dp)) {
                    AdminProfileActionRow(
                        icon = Icons.Default.ManageAccounts,
                        iconTint = CarvoNavyPrimary,
                        title = "Personel & Danışman Yönetimi",
                        subtitle = "Ekip üyelerini ekle, düzenle ve yetkilendir",
                        onClick = { onNavigate("staff_management") }
                    )
                    HorizontalDivider(color = CarvoDivider, modifier = Modifier.padding(horizontal = 12.dp))
                    AdminProfileActionRow(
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
private fun AdminStatMiniCard(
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
private fun AdminProfileInfoRow(icon: ImageVector, label: String, value: String) {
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
private fun AdminProfileActionRow(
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
