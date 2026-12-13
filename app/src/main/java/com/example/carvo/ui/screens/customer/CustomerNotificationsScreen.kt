package com.example.carvo.ui.screens.customer

import android.widget.Toast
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.carvo.data.model.CustomerNotification
import com.example.carvo.ui.navigation.Screen
import com.example.carvo.ui.theme.*
import com.example.carvo.ui.viewmodel.CustomerViewModel

/**
 * Müşteri (CUSTOMER) Bildirimler Ekranı
 * GET /api/customer/notifications
 * Dosya Sahibi: Nehir Akca (feat/customer-panel)
 */
@Composable
fun CustomerNotificationsScreen(
    customerViewModel: CustomerViewModel,
    onNavigateTab: (String) -> Unit,
    onNavigate: (String) -> Unit,
    onNavigateBack: () -> Unit = { onNavigateTab(Screen.Home.route) }
) {
    val context = LocalContext.current
    val notifications by customerViewModel.notifications.collectAsState()
    val isLoading by customerViewModel.isLoadingNotifications.collectAsState()
    val unreadMessages by customerViewModel.totalUnreadMessages.collectAsState()

    val unreadCount = notifications.count { !it.isRead }

    LaunchedEffect(Unit) {
        customerViewModel.fetchNotifications()
        customerViewModel.fetchMessageThreads()
    }

    Scaffold(
        containerColor = CarvoBackground,
        topBar = {
            CustomerCurvedHeader(
                title = "Bildirimler",
                subtitle = if (unreadCount > 0) "$unreadCount okunmamış bildirim" else "Tüm bildirimler güncel",
                titleColor = CarvoGoldAccent,
                onNavigateBack = onNavigateBack,
                trailingContent = {
                    if (unreadCount > 0) {
                        TextButton(
                            onClick = {
                                customerViewModel.markAllNotificationsRead { _, msg ->
                                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                }
                            }
                        ) {
                            Text("Tümünü Oku", color = CarvoGoldAccent, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            )
        },
        bottomBar = {
            CustomerBottomBar(
                currentRoute = Screen.Notifications.route,
                unreadNotificationCount = unreadCount,
                unreadMessageCount = unreadMessages,
                onNavigateTab = onNavigateTab
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(CarvoBackground)
        ) {
            when {
                isLoading && notifications.isEmpty() -> {
                    CircularProgressIndicator(color = CarvoNavyPrimary, modifier = Modifier.align(Alignment.Center))
                }
                notifications.isEmpty() -> {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Default.NotificationsNone, contentDescription = null, tint = CarvoTextSecondary, modifier = Modifier.size(56.dp))
                        Spacer(modifier = Modifier.height(10.dp))
                        Text("Henüz bildiriminiz yok", color = CarvoNavyPrimary, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("Randevu onayları, favori araç fiyat düşüşleri ve yeni vitrin duyuruları burada görünür.", color = CarvoTextSecondary, fontSize = 12.sp)
                    }
                }
                else -> {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(notifications, key = { it.id }) { notif ->
                            CustomerNotificationCard(
                                notification = notif,
                                onClick = {
                                    if (!notif.isRead) customerViewModel.markNotificationRead(notif.id)
                                    when (notif.category.uppercase()) {
                                        "PRICE_DROP" -> {
                                            val vId = notif.relatedId
                                            when {
                                                !vId.isNullOrBlank() -> onNavigate(Screen.VehicleDetail.createRoute(vId))
                                                !notif.targetRoute.isNullOrBlank() -> onNavigate(notif.targetRoute)
                                                else -> onNavigateTab(Screen.Favorites.route)
                                            }
                                        }
                                        "APPOINTMENT" -> onNavigateTab(Screen.Reports.route)
                                        "MESSAGE" -> onNavigateTab(Screen.Messages.route)
                                        "SHOWROOM" -> onNavigate(Screen.Portfolio.route)
                                        else -> notif.targetRoute?.takeIf { it.isNotBlank() }?.let { onNavigate(it) }
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CustomerNotificationCard(
    notification: CustomerNotification,
    onClick: () -> Unit
) {
    val (icon, tint, catLabel) = when (notification.category.uppercase()) {
        "PRICE_DROP" -> Triple(Icons.Default.LocalOffer, Color(0xFF4ADE80), "Fiyat Düştü")
        "APPOINTMENT" -> Triple(Icons.Default.EventAvailable, Color(0xFF64B5F6), "Randevu")
        "MESSAGE" -> Triple(Icons.Default.Chat, CarvoGoldAccent, "Mesaj")
        "SHOWROOM" -> Triple(Icons.Default.DirectionsCar, CarvoGoldAccent, "Showroom")
        else -> Triple(Icons.Default.NotificationsActive, CarvoGoldAccent, "Carvo")
    }

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (notification.isRead) CarvoCardSurface else CarvoGoldLight.copy(alpha = 0.25f)
        ),
        border = BorderStroke(1.dp, if (notification.isRead) CarvoBorder else CarvoGoldAccent),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
    ) {
        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(CarvoNavyPrimary),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(catLabel, color = CarvoGoldAccent, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                    if (!notification.isRead) {
                        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(CarvoGoldAccent))
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(notification.title, color = CarvoNavyPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Spacer(modifier = Modifier.height(3.dp))
                Text(notification.message, color = CarvoTextSecondary, fontSize = 12.5.sp)
                notification.createdAt?.take(10)?.let { dt ->
                    Spacer(modifier = Modifier.height(5.dp))
                    Text(dt, color = CarvoTextSecondary.copy(alpha = 0.75f), fontSize = 10.5.sp)
                }
            }
        }
    }
}
