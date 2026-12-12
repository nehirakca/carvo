package com.example.carvo.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.carvo.ui.theme.CarvoCardSurface
import com.example.carvo.ui.theme.CarvoGoldAccent
import com.example.carvo.ui.theme.CarvoNavyDark
import com.example.carvo.ui.theme.CarvoNavyPrimary

private data class BottomNavTab(
    val route: String,
    val label: String,
    val icon: ImageVector
)

@Composable
fun CarvoBottomBar(
    currentRoute: String,
    unreadNotificationCount: Int = 0,
    onNavigateTab: (String) -> Unit
) {
    val tabs = listOf(
        BottomNavTab("home", "Ana Sayfa", Icons.Default.Home),
        BottomNavTab("favorites", "Favoriler", Icons.Default.Favorite),
        BottomNavTab("reports", "Raporlarım", Icons.Default.Assessment),
        BottomNavTab("notifications", "Bildirimler", Icons.Default.Notifications),
        BottomNavTab("profile", "Profil", Icons.Default.Person)
    )

    NavigationBar(
        containerColor = CarvoNavyPrimary,
        contentColor = CarvoCardSurface,
        tonalElevation = 8.dp
    ) {
        tabs.forEach { tab ->
            val selected = currentRoute == tab.route
            NavigationBarItem(
                selected = selected,
                onClick = {
                    if (!selected) {
                        onNavigateTab(tab.route)
                    }
                },
                icon = {
                    if (tab.route == "notifications" && unreadNotificationCount > 0) {
                        BadgedBox(
                            badge = {
                                Badge(containerColor = CarvoGoldAccent, contentColor = CarvoNavyDark) {
                                    Text(
                                        text = if (unreadNotificationCount > 9) "9+" else "$unreadNotificationCount",
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        ) {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = tab.label,
                                tint = if (selected) CarvoGoldAccent else Color.White.copy(alpha = 0.65f)
                            )
                        }
                    } else {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = tab.label,
                            tint = if (selected) CarvoGoldAccent else Color.White.copy(alpha = 0.65f)
                        )
                    }
                },
                label = {
                    Text(
                        text = tab.label,
                        color = if (selected) CarvoGoldAccent else Color.White.copy(alpha = 0.65f),
                        fontSize = 11.sp,
                        maxLines = 1,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    indicatorColor = CarvoNavyDark
                )
            )
        }
    }
}
