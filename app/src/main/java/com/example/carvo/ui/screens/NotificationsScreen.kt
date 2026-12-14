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
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.carvo.ui.components.CarvoBottomBar
import com.example.carvo.ui.components.NotificationTopic
import com.example.carvo.ui.components.NotificationTopicFilterBar
import com.example.carvo.ui.components.NotificationTopicGroupHeader
import com.example.carvo.ui.components.groupNotificationsByTopic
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

    var selectedTopic by remember { mutableStateOf<NotificationTopic?>(null) }
    val collapsedTopics = remember { mutableStateMapOf<NotificationTopic, Boolean>() }

    LaunchedEffect(Unit) {
        viewModel.fetchNotifications()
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

    val visibleGroups = remember(topicGroups, selectedTopic) {
        if (selectedTopic == null) topicGroups else topicGroups.filter { it.topic == selectedTopic }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Bildirimler", fontWeight = FontWeight.Bold, color = CarvoCardSurface) },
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
            if (topicGroups.isNotEmpty()) {
                NotificationTopicFilterBar(
                    groups = topicGroups,
                    totalCount = notifications.size,
                    selectedTopic = selectedTopic,
                    onSelectTopic = { selectedTopic = it }
                )
            }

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
                                        containerColor = if (notif.isRead) CarvoCardSurface else CarvoGoldLight.copy(alpha = 0.25f)
                                    ),
                                    border = BorderStroke(
                                        width = 1.dp,
                                        color = if (notif.isRead) CarvoBorder else CarvoGoldAccent
                                    )
                                ) {
                                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
                                        Box(
                                            modifier = Modifier
                                                .size(38.dp)
                                                .clip(CircleShape)
                                                .background(CarvoNavyPrimary),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = group.topic.icon,
                                                contentDescription = null,
                                                tint = if (notif.isRead) Color(0xFF94A3B8) else CarvoGoldAccent,
                                                modifier = Modifier.size(19.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = group.topic.title,
                                                    color = group.topic.accentColor,
                                                    fontSize = 10.5.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                if (!notif.isRead) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(8.dp)
                                                            .clip(CircleShape)
                                                            .background(CarvoGoldAccent)
                                                    )
                                                }
                                            }
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = notif.title,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 14.sp,
                                                color = CarvoNavyPrimary
                                            )
                                            Spacer(modifier = Modifier.height(3.dp))
                                            Text(notif.message, fontSize = 12.5.sp, color = CarvoTextSecondary)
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
}
