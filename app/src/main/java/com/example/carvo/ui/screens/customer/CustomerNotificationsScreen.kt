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
import com.example.carvo.ui.components.NotificationTopic
import com.example.carvo.ui.components.NotificationTopicFilterBar
import com.example.carvo.ui.components.NotificationTopicGroupHeader
import com.example.carvo.ui.components.groupNotificationsByTopic
import com.example.carvo.ui.navigation.Screen
import com.example.carvo.ui.theme.*
import com.example.carvo.ui.viewmodel.CustomerViewModel

/**
 * Müşteri (CUSTOMER) Bildirimler Ekranı — Konularına Göre Otomatik Gruplu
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
    var selectedTopic by remember { mutableStateOf<NotificationTopic?>(null) }
    val collapsedTopics = remember { mutableStateMapOf<NotificationTopic, Boolean>() }

    LaunchedEffect(Unit) {
        customerViewModel.fetchNotifications()
        customerViewModel.fetchMessageThreads()
    }

    val topicGroups = remember(notifications) {
        groupNotificationsByTopic(
            items = notifications,
            categoryOf = { it.category },
            titleOf = { it.title },
            messageOf = { it.message },
            isReadOf = { it.isRead }
        )
    }

    LaunchedEffect(topicGroups) {
        val sel = selectedTopic
        if (sel != null && topicGroups.none { it.topic == sel }) {
            selectedTopic = null
        }
    }

    val visibleGroups = remember(topicGroups, selectedTopic) {
        if (selectedTopic == null) topicGroups else topicGroups.filter { it.topic == selectedTopic }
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(CarvoBackground)
        ) {
            if (topicGroups.isNotEmpty()) {
                NotificationTopicFilterBar(
                    groups = topicGroups,
                    totalCount = notifications.size,
                    selectedTopic = selectedTopic,
                    onSelectTopic = { selectedTopic = it }
                )
            }

            Box(modifier = Modifier.fillMaxSize()) {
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
                            Text("Randevu onayları, favori araç fiyat düşüşleri ve yeni vitrin duyuruları konularına göre burada gruplanır.", color = CarvoTextSecondary, fontSize = 12.sp)
                        }
                    }
                    else -> {
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            visibleGroups.forEach { group ->
                                val isExpanded = collapsedTopics[group.topic] != true
                                item(key = "header_${group.topic.name}") {
                                    NotificationTopicGroupHeader(
                                        topic = group.topic,
                                        itemCount = group.items.size,
                                        unreadCount = group.unreadCount,
                                        isExpanded = isExpanded,
                                        onToggleExpand = {
                                            collapsedTopics[group.topic] = isExpanded
                                        }
                                    )
                                }

                                if (isExpanded) {
                                    items(group.items, key = { it.id }) { notif ->
                                        CustomerNotificationCard(
                                            notification = notif,
                                            topic = group.topic,
                                            onClick = {
                                                if (!notif.isRead) customerViewModel.markNotificationRead(notif.id)
                                                when {
                                                    notif.category.equals("TRADE_IN", ignoreCase = true) ||
                                                        group.topic == NotificationTopic.TRADE_IN ||
                                                        notif.targetRoute == "sell_trade_in" -> onNavigate(Screen.SellTradeIn.route)
                                                    notif.category.equals("PRICE_DROP", ignoreCase = true) -> {
                                                        val vId = notif.relatedId
                                                        when {
                                                            !vId.isNullOrBlank() -> onNavigate(Screen.VehicleDetail.createRoute(vId))
                                                            !notif.targetRoute.isNullOrBlank() -> onNavigate(notif.targetRoute)
                                                            else -> onNavigateTab(Screen.Favorites.route)
                                                        }
                                                    }
                                                    notif.category.equals("APPOINTMENT", ignoreCase = true) -> onNavigateTab(Screen.Reports.route)
                                                    notif.category.equals("MESSAGE", ignoreCase = true) -> onNavigateTab(Screen.Messages.route)
                                                    notif.category.equals("SHOWROOM", ignoreCase = true) -> {
                                                        val route = notif.targetRoute?.trim().orEmpty()
                                                        if (route.startsWith("vehicle_detail/")) onNavigate(route)
                                                        else onNavigate(Screen.Portfolio.route)
                                                    }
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
        }
    }
}

@Composable
private fun CustomerNotificationCard(
    notification: CustomerNotification,
    topic: NotificationTopic,
    onClick: () -> Unit
) {
    val iconTint = when {
        notification.category.equals("PRICE_DROP", ignoreCase = true) -> Color(0xFF4ADE80)
        notification.isRead -> Color(0xFF94A3B8)
        else -> CarvoGoldAccent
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
                Icon(topic.icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(20.dp))
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(topic.title, color = topic.accentColor, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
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
