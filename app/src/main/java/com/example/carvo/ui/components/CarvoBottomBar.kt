package com.example.carvo.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.carvo.ui.screens.consultant.NavFavoritesStarIcon
import com.example.carvo.ui.screens.consultant.NavHomeIcon
import com.example.carvo.ui.screens.consultant.NavNotificationsBellIcon
import com.example.carvo.ui.screens.consultant.NavProfileUserIcon
import com.example.carvo.ui.screens.consultant.NavReportsChartIcon
import com.example.carvo.ui.theme.CarvoGoldAccent
import com.example.carvo.ui.theme.CarvoNavyDark

private data class BottomNavTab(
    val route: String,
    val label: String
)

@Composable
fun CarvoBottomBar(
    currentRoute: String,
    unreadNotificationCount: Int = 0,
    onNavigateTab: (String) -> Unit
) {
    val tabs = listOf(
        BottomNavTab("home", "Ana Sayfa"),
        BottomNavTab("favorites", "Favoriler"),
        BottomNavTab("reports", "Raporlarım"),
        BottomNavTab("notifications", "Bildirimler"),
        BottomNavTab("profile", "Profil")
    )

    Surface(
        color = CarvoNavyDark,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        shadowElevation = 12.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .height(66.dp)
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            tabs.forEach { tab ->
                val selected = currentRoute == tab.route
                val iconTint = if (selected) CarvoGoldAccent else Color(0xFFA0AEC0)
                val badgeCount = if (tab.route == "notifications") unreadNotificationCount else 0

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { if (!selected) onNavigateTab(tab.route) }
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(contentAlignment = Alignment.TopEnd) {
                        Box(modifier = Modifier.padding(top = 2.dp, end = 2.dp)) {
                            when (tab.route) {
                                "home" -> NavHomeIcon(selected = selected, tint = iconTint)
                                "favorites" -> NavFavoritesStarIcon(selected = selected, tint = iconTint)
                                "reports" -> NavReportsChartIcon(selected = selected, tint = iconTint)
                                "notifications" -> NavNotificationsBellIcon(selected = selected, tint = iconTint)
                                else -> NavProfileUserIcon(selected = selected, tint = iconTint)
                            }
                        }
                        if (badgeCount > 0) {
                            Box(
                                modifier = Modifier
                                    .defaultMinSize(minWidth = 15.dp, minHeight = 15.dp)
                                    .clip(CircleShape)
                                    .background(CarvoGoldAccent)
                                    .padding(horizontal = 3.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (badgeCount > 9) "9+" else "$badgeCount",
                                    color = CarvoNavyDark,
                                    fontSize = 8.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    lineHeight = 9.sp
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = tab.label,
                        color = iconTint,
                        fontSize = 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}
