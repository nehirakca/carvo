package com.example.carvo.ui.screens.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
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
import com.example.carvo.data.model.AdminNotificationItem
import com.example.carvo.ui.components.CarvoBottomBar
import com.example.carvo.ui.components.NotificationTopic
import com.example.carvo.ui.components.NotificationTopicFilterBar
import com.example.carvo.ui.components.NotificationTopicGroupHeader
import com.example.carvo.ui.components.groupNotificationsByTopic
import com.example.carvo.ui.theme.*
import com.example.carvo.ui.viewmodel.AdminViewModel
import com.example.carvo.ui.viewmodel.CarvoViewModel

/**
 * İşletme Sahibi (ADMIN) Bildirimler & İlan Onay Talepleri — Konularına Göre Otomatik Gruplu
 * /api/admin/notifications bağlı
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

    var selectedTopic by remember { mutableStateOf<NotificationTopic?>(null) }
    val collapsedTopics = remember { mutableStateMapOf<NotificationTopic, Boolean>() }

    LaunchedEffect(Unit) {
        adminViewModel.loadNotifications()
    }

    LaunchedEffect(statusMessage) {
        statusMessage?.let {
            snackbarHostState.showSnackbar(it)
            adminViewModel.clearMessage()
        }
    }

    val topicGroups = remember(notifState.notifications) {
        groupNotificationsByTopic(
            items = notifState.notifications,
            categoryOf = { it.category },
            titleOf = { it.title },
            messageOf = { it.message },
            isReadOf = { it.isRead }
        )
    }

    // Seçili konu artık listede yoksa filtreyi sıfırla
    LaunchedEffect(topicGroups, notifState.pendingApprovals) {
        val sel = selectedTopic
        if (sel != null) {
            val existsInGroups = topicGroups.any { it.topic == sel }
            val isPendingApproval = sel == NotificationTopic.APPROVAL && notifState.pendingApprovals.isNotEmpty()
            if (!existsInGroups && !isPendingApproval) {
                selectedTopic = null
            }
        }
    }

    val visibleGroups = remember(topicGroups, selectedTopic) {
        if (selectedTopic == null) topicGroups else topicGroups.filter { it.topic == selectedTopic }
    }
    val showPendingApprovals = notifState.pendingApprovals.isNotEmpty() &&
        (selectedTopic == null || selectedTopic == NotificationTopic.APPROVAL)

    Scaffold(
        containerColor = CarvoBackground,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text("Bildirimler", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = CarvoNavyPrimary,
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(CarvoBackground)
        ) {
            // Konu filtresi şeridi
            NotificationTopicFilterBar(
                groups = topicGroups,
                totalCount = notifState.notifications.size,
                selectedTopic = selectedTopic,
                onSelectTopic = { selectedTopic = it },
                extraPendingApprovalCount = notifState.pendingApprovals.size
            )

            if (notifState.pendingApprovals.isEmpty() && notifState.notifications.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(24.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.NotificationsNone,
                            contentDescription = null,
                            tint = CarvoTextSecondary,
                            modifier = Modifier.size(56.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Henüz bildiriminiz yok",
                            color = CarvoNavyPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "İlan onay talepleri, satış ve randevu bildirimleri konularına göre burada gruplanır.",
                            color = CarvoTextSecondary,
                            fontSize = 12.sp
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (showPendingApprovals) {
                        item(key = "pending_approvals_header") {
                            val isExpanded = collapsedTopics[NotificationTopic.APPROVAL] != true
                            NotificationTopicGroupHeader(
                                topic = NotificationTopic.APPROVAL,
                                itemCount = notifState.pendingApprovals.size,
                                unreadCount = notifState.pendingApprovals.size,
                                isExpanded = isExpanded,
                                onToggleExpand = {
                                    collapsedTopics[NotificationTopic.APPROVAL] = isExpanded
                                }
                            )
                        }
                        if (collapsedTopics[NotificationTopic.APPROVAL] != true) {
                            items(notifState.pendingApprovals, key = { "pending_${it.vehicleId}" }) { pending ->
                                Card(
                                    shape = RoundedCornerShape(14.dp),
                                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFFFBEB)),
                                    border = BorderStroke(1.dp, Color(0xFFF59E0B).copy(alpha = 0.55f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onNavigate("vehicle_detail/${pending.vehicleId}") }
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Onay Bekleyen İlan",
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFFD97706)
                                            )
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = pending.title,
                                                fontWeight = FontWeight.Bold,
                                                color = CarvoNavyPrimary
                                            )
                                            Text(
                                                text = "Danışman: ${pending.consultantName}",
                                                fontSize = 12.sp,
                                                color = Color(0xFF78350F)
                                            )
                                            Spacer(modifier = Modifier.height(3.dp))
                                            Text(
                                                text = "İlan detayını incelemek için dokunun →",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = CarvoNavyPrimary
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Button(
                                            onClick = { adminViewModel.approveVehicle(pending.vehicleId) },
                                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF16A34A)),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                            shape = RoundedCornerShape(10.dp)
                                        ) {
                                            Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Onayla", fontSize = 12.sp, maxLines = 1, softWrap = false)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    visibleGroups.forEach { group ->
                        val isExpanded = collapsedTopics[group.topic] != true
                        // Onay bekleyen ilanlar üstte zaten APPROVAL başlığı açtıysa ikinci başlık tekrarı yapma
                        val skipDuplicateHeader = showPendingApprovals && group.topic == NotificationTopic.APPROVAL
                        if (!skipDuplicateHeader) {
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
                        }

                        if (isExpanded) {
                            items(group.items, key = { it.id }) { item ->
                                AdminGroupedNotificationCard(
                                    item = item,
                                    topic = group.topic,
                                    onClick = {
                                        if (!item.isRead) adminViewModel.markNotificationRead(item.id)
                                        val route = item.targetRoute?.trim().orEmpty()
                                        val isApproval = group.topic == NotificationTopic.APPROVAL ||
                                            item.category.equals("APPROVAL", ignoreCase = true)
                                        val isTradeIn = group.topic == NotificationTopic.TRADE_IN ||
                                            item.category.equals("TRADE_IN", ignoreCase = true) ||
                                            item.title.contains("Takas", ignoreCase = true) ||
                                            item.title.contains("Satış Teklifi", ignoreCase = true)
                                        when {
                                            isTradeIn || route == "trade_in_offers" -> onNavigate("trade_in_offers")
                                            route.startsWith("vehicle_detail/") -> onNavigate(route)
                                            isApproval && !item.relatedId.isNullOrBlank() -> onNavigate("vehicle_detail/${item.relatedId}")
                                            route.isNotBlank() -> onNavigate(route)
                                            !item.relatedId.isNullOrBlank() && item.title.contains("İlan", ignoreCase = true) ->
                                                onNavigate("vehicle_detail/${item.relatedId}")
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

@Composable
private fun AdminGroupedNotificationCard(
    item: AdminNotificationItem,
    topic: NotificationTopic,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (item.isRead) CarvoCardSurface else CarvoGoldLight.copy(alpha = 0.24f)
        ),
        border = BorderStroke(
            width = 1.dp,
            color = if (item.isRead) CarvoBorder else CarvoGoldAccent
        )
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(CarvoNavyPrimary),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = topic.icon,
                    contentDescription = null,
                    tint = if (item.isRead) Color(0xFF94A3B8) else CarvoGoldAccent,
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
                        text = topic.title,
                        color = topic.accentColor,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    if (!item.isRead) {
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
                    text = item.title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = CarvoNavyPrimary
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = item.message,
                    fontSize = 12.5.sp,
                    color = CarvoTextSecondary
                )
                item.createdAt?.take(10)?.let { dt ->
                    Spacer(modifier = Modifier.height(5.dp))
                    Text(
                        text = dt,
                        color = CarvoTextSecondary.copy(alpha = 0.75f),
                        fontSize = 10.5.sp
                    )
                }
            }
        }
    }
}
