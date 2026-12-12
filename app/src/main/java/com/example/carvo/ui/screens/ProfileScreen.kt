package com.example.carvo.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.carvo.ui.components.CarvoBottomBar
import com.example.carvo.ui.components.NetworkSettingsDialog
import com.example.carvo.ui.theme.*
import com.example.carvo.ui.viewmodel.CarvoViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    viewModel: CarvoViewModel,
    onNavigateTab: (String) -> Unit,
    onNavigate: (String) -> Unit,
    onLogout: () -> Unit
) {
    val context = LocalContext.current
    val currentUser by viewModel.currentUser.collectAsState()
    val serverMode by viewModel.serverMode.collectAsState()
    val serverUrl by viewModel.serverUrl.collectAsState()
    val draftListings by viewModel.draftListings.collectAsState()
    val notifications by viewModel.notifications.collectAsState()

    val unreadCount = notifications.count { !it.isRead }
    val role = currentUser?.role ?: "CUSTOMER"
    var showNetworkDialog by remember { mutableStateOf(false) }

    if (showNetworkDialog) {
        NetworkSettingsDialog(viewModel = viewModel, onDismiss = { showNetworkDialog = false })
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Profil & Sistem Ayarları", fontWeight = FontWeight.Bold, color = CarvoCardSurface) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = CarvoNavyPrimary)
            )
        },
        bottomBar = {
            CarvoBottomBar(
                currentRoute = "profile",
                unreadNotificationCount = unreadCount,
                onNavigateTab = onNavigateTab
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(CarvoBackground)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Kullanıcı Kartı
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = CarvoNavyPrimary)
            ) {
                Row(modifier = Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                    val initials = (currentUser?.fullName ?: "C").trim().split(" ").take(2).mapNotNull { it.firstOrNull() }.joinToString("").uppercase()
                    Box(modifier = Modifier.size(56.dp).background(CarvoGoldAccent, CircleShape), contentAlignment = Alignment.Center) {
                        Text(initials, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = CarvoNavyDark)
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column {
                        Text(currentUser?.fullName ?: "Kullanıcı", fontWeight = FontWeight.Bold, fontSize = 17.sp, color = CarvoCardSurface)
                        Text(currentUser?.email ?: "-", fontSize = 12.sp, color = Color.White.copy(alpha = 0.75f))
                        Text("Tel: ${currentUser?.phone ?: "-"} • Şube: ${currentUser?.branchId ?: "Merkez"}", fontSize = 11.sp, color = CarvoGoldLight)
                    }
                }
            }

            // Patron'a Özel Personel Yönetimi Kısayolu
            if (role == "ADMIN") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = CarvoCardSurface)
                ) {
                    Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.ManageAccounts, contentDescription = null, tint = CarvoGoldAccent, modifier = Modifier.size(28.dp))
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Personel & Rol Yönetimi", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = CarvoNavyPrimary)
                            Text("Yönetici ve satış danışmanı hesaplarını yönetin", fontSize = 11.sp, color = CarvoTextSecondary)
                        }
                        Button(onClick = { onNavigate("staff_management") }, colors = ButtonDefaults.buttonColors(containerColor = CarvoNavyPrimary)) {
                            Text("Yönet", color = CarvoCardSurface, fontSize = 12.sp)
                        }
                    }
                }
            }

            // Sunucu & Ağ Ayarları Kartı
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = CarvoCardSurface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Dns, contentDescription = null, tint = CarvoGoldAccent)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Sunucu Bağlantı Ayarları (NetworkConfig)", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = CarvoNavyPrimary)
                    }
                    Text("Mod: ${serverMode.label}", fontSize = 12.sp, color = CarvoNavyPrimary)
                    Text("Aktif API URL: $serverUrl", fontSize = 11.sp, color = CarvoTextSecondary)
                    OutlinedButton(
                        onClick = { showNetworkDialog = true },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Sunucu Adresini Değiştir / Bağlantıyı Test Et", fontSize = 12.sp, color = CarvoNavyPrimary)
                    }
                }
            }

            // Yerel İlan Taslakları (Offline Drafts)
            if (role != "CUSTOMER") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = CarvoCardSurface)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Yerel İlan Taslakları (${draftListings.size})", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = CarvoNavyPrimary)
                        if (draftListings.isEmpty()) {
                            Text("Ağ hatası nedeniyle bekleyen taslak ilanınız yok.", fontSize = 12.sp, color = CarvoTextSecondary)
                        } else {
                            draftListings.forEach { draft ->
                                Surface(shape = RoundedCornerShape(10.dp), color = CarvoBackground, modifier = Modifier.fillMaxWidth()) {
                                    Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("${draft.request.brand} ${draft.request.seriesModel} (${draft.request.plate})", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = CarvoNavyPrimary)
                                            Text("Kaydedildi: ${draft.savedAt}", fontSize = 10.sp, color = CarvoTextSecondary)
                                        }
                                        TextButton(onClick = {
                                            viewModel.retryDraftListing(draft) { _, msg ->
                                                Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                                            }
                                        }) {
                                            Text("Gönder", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = CarvoSuccessGreen)
                                        }
                                        IconButton(onClick = { viewModel.deleteDraftListing(draft.id) }) {
                                            Icon(Icons.Default.DeleteOutline, contentDescription = "Sil", tint = CarvoWarningOrange, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Çıkış Yap Butonu
            OutlinedButton(
                onClick = onLogout,
                border = BorderStroke(1.2.dp, Color(0xFFC62828)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Icon(Icons.Default.Logout, contentDescription = null, tint = Color(0xFFC62828))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Hesaptan Çıkış Yap (Farklı Rol ile Gir)", color = Color(0xFFC62828), fontWeight = FontWeight.Bold)
            }
        }
    }
}
