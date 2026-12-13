package com.example.carvo.ui.screens.consultant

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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import com.example.carvo.data.model.ConsultantNotification
import com.example.carvo.ui.navigation.Screen
import com.example.carvo.ui.theme.*
import com.example.carvo.ui.viewmodel.CarvoViewModel
import com.example.carvo.ui.viewmodel.ConsultantViewModel

/**
 * Satış Danışmanı (CONSULTANT) Bildirimler Ekranı
 * GET /api/consultant/notifications
 * Dosya Sahibi: Nehir Akca (feat/consultant-panel)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConsultantNotificationsScreen(
    viewModel: CarvoViewModel,
    consultantViewModel: ConsultantViewModel,
    onNavigateTab: (String) -> Unit,
    onNavigate: (String) -> Unit,
    onNavigateBack: () -> Unit = { onNavigateTab(Screen.Home.route) }
) {
    val context = LocalContext.current
    val notifications by consultantViewModel.notifications.collectAsState()
    val isLoading by consultantViewModel.isLoadingNotifications.collectAsState()

    val unreadCount = notifications.count { !it.isRead }

    LaunchedEffect(Unit) {
        consultantViewModel.fetchNotifications()
    }

    Scaffold(
        containerColor = CarvoBackground,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Bildirimler",
                            color = CarvoCardSurface,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )
                        Text(
                            text = if (unreadCount > 0) "$unreadCount okunmamış danışman bildirimi" else "Tüm bildirimler güncel",
                            color = CarvoGoldLight,
                            fontSize = 11.sp
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri", tint = CarvoGoldAccent)
                    }
                },
                actions = {
                    if (unreadCount > 0) {
                        TextButton(
                            onClick = {
                                consultantViewModel.markAllNotificationsRead { _, msg ->
                                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                }
                            }
                        ) {
                            Text("Tümünü Oku", color = CarvoGoldAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    IconButton(onClick = { consultantViewModel.fetchNotifications() }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Yenile", tint = CarvoCardSurface)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = CarvoNavyPrimary)
            )
        },
        bottomBar = {
            ConsultantBottomBar(
                currentRoute = Screen.Notifications.route,
                unreadNotificationCount = unreadCount,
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
                    CircularProgressIndicator(
                        color = CarvoNavyPrimary,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
                notifications.isEmpty() -> {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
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
                            text = "Yeni müşteri/randevu atamaları ve ilan onay/revize bildirimleri burada görünür.",
                            color = CarvoTextSecondary,
                            fontSize = 12.sp
                        )
                    }
                }
                else -> {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(notifications, key = { it.id }) { notif ->
                            ConsultantNotificationCard(
                                notification = notif,
                                onClick = {
                                    if (!notif.isRead) {
                                        consultantViewModel.markNotificationRead(notif.id)
                                    }
                                    notif.targetRoute?.takeIf { it.isNotBlank() }?.let { route ->
                                        onNavigate(route)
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
private fun ConsultantNotificationCard(
    notification: ConsultantNotification,
    onClick: () -> Unit
) {
    val (icon, tint, categoryLabel) = when (notification.category.uppercase()) {
        "APPROVAL" -> Triple(Icons.Default.Verified, CarvoPendingYellow, "İlan Onayı")
        "APPOINTMENT" -> Triple(Icons.Default.EventAvailable, Color(0xFF1565C0), "Randevu")
        "SALE" -> Triple(Icons.Default.MonetizationOn, CarvoSuccessGreen, "Satış")
        else -> Triple(Icons.Default.NotificationsActive, CarvoGoldAccent, "Carvo Bilgi")
    }

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (notification.isRead) CarvoCardSurface else CarvoGoldLight.copy(alpha = 0.25f)
        ),
        border = BorderStroke(
            width = 1.dp,
            color = if (notification.isRead) CarvoBorder else CarvoGoldAccent
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(CarvoNavyPrimary),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(20.dp)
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
                        text = categoryLabel,
                        color = CarvoGoldAccent,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    if (!notification.isRead) {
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
                    text = notification.title,
                    color = CarvoNavyPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = notification.message,
                    color = CarvoTextSecondary,
                    fontSize = 12.5.sp
                )
                notification.createdAt?.take(10)?.let { date ->
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = date,
                        color = CarvoTextSecondary.copy(alpha = 0.75f),
                        fontSize = 10.5.sp
                    )
                }
            }
        }
    }
}
