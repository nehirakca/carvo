package com.example.carvo.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.carvo.ui.components.CarvoBottomBar
import com.example.carvo.ui.theme.*
import com.example.carvo.ui.viewmodel.CarvoViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsScreen(
    viewModel: CarvoViewModel,
    onNavigateTab: (String) -> Unit,
    onNavigate: (String) -> Unit
) {
    val currentUser by viewModel.currentUser.collectAsState()
    val notifications by viewModel.notifications.collectAsState()
    val unreadCount = notifications.count { !it.isRead }
    val role = currentUser?.role ?: "CUSTOMER"

    LaunchedEffect(Unit) {
        viewModel.fetchNotifications()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Bildirimler ($unreadCount Okunmamış)", fontWeight = FontWeight.Bold, color = CarvoCardSurface) },
                actions = {
                    if (unreadCount > 0) {
                        TextButton(onClick = { viewModel.markAllNotificationsRead() }) {
                            Text("Tümünü Oku", color = CarvoGoldAccent, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = CarvoNavyPrimary)
            )
        },
        bottomBar = {
            CarvoBottomBar(
                currentRoute = "notifications",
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
        ) {
            if (notifications.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.NotificationsNone, contentDescription = null, tint = CarvoTextSecondary, modifier = Modifier.size(60.dp))
                        Spacer(modifier = Modifier.height(10.dp))
                        Text("Henüz bildiriminiz bulunmuyor", color = CarvoTextSecondary, fontSize = 14.sp)
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(notifications, key = { it.id }) { notif ->
                        val icon = when (notif.category) {
                            "APPROVAL" -> Icons.Default.VerifiedUser
                            "APPOINTMENT" -> Icons.Default.EventAvailable
                            "SALE" -> Icons.Default.Sell
                            "SHOWROOM" -> Icons.Default.Storefront
                            else -> Icons.Default.Notifications
                        }

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (!notif.isRead) viewModel.markNotificationRead(notif.id)
                                    when (notif.category) {
                                        "APPROVAL", "SALE", "SHOWROOM" -> onNavigate("portfolio")
                                        "APPOINTMENT" -> if (role == "ADMIN") onNavigate("manage_appointments") else onNavigateTab("reports")
                                    }
                                },
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (notif.isRead) CarvoCardSurface else Color(0xFFFFFBF0)
                            ),
                            border = if (!notif.isRead) BorderStroke(1.dp, CarvoGoldAccent.copy(alpha = 0.5f)) else null
                        ) {
                            Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
                                Box(
                                    modifier = Modifier.size(38.dp).background(CarvoNavyPrimary.copy(alpha = 0.1f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(icon, contentDescription = null, tint = CarvoGoldAccent, modifier = Modifier.size(20.dp))
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = notif.title,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            color = CarvoNavyPrimary,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (!notif.isRead) {
                                            Box(modifier = Modifier.size(8.dp).background(CarvoGoldAccent, CircleShape))
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(notif.message, fontSize = 12.sp, color = CarvoTextSecondary)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
