package com.example.carvo.ui.screens.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.carvo.ui.components.CarvoBottomBar
import com.example.carvo.ui.viewmodel.AdminViewModel
import com.example.carvo.ui.viewmodel.CarvoViewModel

/**
 * İşletme Sahibi (ADMIN) Bildirimler & İlan Onay Talepleri — /api/admin/notifications bağlı
 * Dosya Sahibi: Nazife Boharalı (feat/admin-panel)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminNotificationsScreen(
    viewModel: CarvoViewModel,
    adminViewModel: AdminViewModel,
    onNavigateTab: (String) -> Unit,
    onNavigate: (String) -> Unit
) {
    val notifState by adminViewModel.notifications.collectAsState()
    val statusMessage by adminViewModel.statusMessage.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        adminViewModel.loadNotifications()
    }

    LaunchedEffect(statusMessage) {
        statusMessage?.let {
            snackbarHostState.showSnackbar(it)
            adminViewModel.clearMessage()
        }
    }

    Scaffold(
        containerColor = Color(0xFFF4F6F9),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Bildirimler & Onaylar", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        Text(
                            "${notifState.pendingApprovals.size} onay bekleyen ilan • ${notifState.unreadCount} okunmamış",
                            fontSize = 11.5.sp,
                            color = Color(0xFFE5C158)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFF1B263B),
                    titleContentColor = Color.White
                )
            )
        },
        bottomBar = {
            CarvoBottomBar(
                currentRoute = "notifications",
                unreadNotificationCount = notifState.unreadCount + notifState.pendingApprovals.size,
                onNavigateTab = onNavigateTab
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (notifState.pendingApprovals.isNotEmpty()) {
                item {
                    Text(
                        "Yönetici Onayı Bekleyen İlanlar",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.5.sp,
                        color = Color(0xFF1B263B)
                    )
                }
                items(notifState.pendingApprovals, key = { it.vehicleId }) { pending ->
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFFFFBEB)),
                        border = BorderStroke(1.dp, Color(0xFFF59E0B).copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(pending.title, fontWeight = FontWeight.Bold, color = Color(0xFF1B263B))
                                Text("Danışman: ${pending.consultantName}", fontSize = 12.sp, color = Color(0xFF78350F))
                            }
                            Button(
                                onClick = { adminViewModel.approveVehicle(pending.vehicleId) },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF16A34A)),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Onayla", fontSize = 12.sp)
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    "Sistem & Satış Bildirimleri",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.5.sp,
                    color = Color(0xFF1B263B),
                    modifier = Modifier.padding(top = 6.dp)
                )
            }

            items(notifState.notifications, key = { it.id }) { item ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            adminViewModel.markNotificationRead(item.id)
                            item.targetRoute?.let { route ->
                                if (route.isNotBlank()) onNavigate(route)
                            }
                        },
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (item.isRead) Color.White else Color(0xFFEFF6FF)
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            Icons.Default.NotificationsActive,
                            contentDescription = null,
                            tint = if (item.isRead) Color(0xFF94A3B8) else Color(0xFFC59B27),
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.title, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color(0xFF1B263B))
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(item.message, fontSize = 12.5.sp, color = Color(0xFF475569))
                        }
                    }
                }
            }
        }
    }
}
