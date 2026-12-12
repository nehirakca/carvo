package com.example.carvo.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.PersonOutline
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.carvo.R
import com.example.carvo.ui.theme.CarvoCardSurface
import com.example.carvo.ui.theme.CarvoGoldAccent
import com.example.carvo.ui.theme.CarvoNavyDark
import com.example.carvo.ui.theme.CarvoNavyPrimary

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

    NavigationBar(
        containerColor = CarvoNavyPrimary,
        contentColor = CarvoCardSurface,
        tonalElevation = 8.dp
    ) {
        tabs.forEach { tab ->
            val selected = currentRoute == tab.route
            val starScale by animateFloatAsState(
                targetValue = if (tab.route == "favorites" && selected) 1.24f else 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium
                ),
                label = "favStarScale"
            )

            NavigationBarItem(
                selected = selected,
                onClick = {
                    if (!selected) {
                        onNavigateTab(tab.route)
                    }
                },
                icon = {
                    when (tab.route) {
                        "home" -> {
                            Image(
                                painter = painterResource(id = R.drawable.nav_anasayfa),
                                contentDescription = tab.label,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .size(26.dp)
                                    .alpha(if (selected) 1f else 0.65f)
                            )
                        }
                        "favorites" -> {
                            // Favoriler tıklandığında yıldızın içi temanın altın/sarı rengiyle (#C59B27) animasyonlu dolar
                            AnimatedContent(
                                targetState = selected,
                                transitionSpec = { fadeIn() togetherWith fadeOut() },
                                label = "favStarAnim"
                            ) { isSelected ->
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Default.Star,
                                        contentDescription = tab.label,
                                        tint = CarvoGoldAccent,
                                        modifier = Modifier
                                            .size(26.dp)
                                            .scale(starScale)
                                    )
                                } else {
                                    Image(
                                        painter = painterResource(id = R.drawable.nav_favoriler),
                                        contentDescription = tab.label,
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier
                                            .size(26.dp)
                                            .alpha(0.75f)
                                    )
                                }
                            }
                        }
                        "reports" -> {
                            Image(
                                painter = painterResource(id = R.drawable.nav_raporlarim),
                                contentDescription = tab.label,
                                contentScale = ContentScale.Fit,
                                colorFilter = if (selected) ColorFilter.tint(CarvoGoldAccent) else null,
                                modifier = Modifier
                                    .size(26.dp)
                                    .alpha(if (selected) 1f else 0.72f)
                            )
                        }
                        "notifications" -> {
                            if (unreadNotificationCount > 0) {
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
                                        imageVector = Icons.Default.NotificationsNone,
                                        contentDescription = tab.label,
                                        tint = if (selected) CarvoGoldAccent else Color.White.copy(alpha = 0.7f),
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            } else {
                                Icon(
                                    imageVector = Icons.Default.NotificationsNone,
                                    contentDescription = tab.label,
                                    tint = if (selected) CarvoGoldAccent else Color.White.copy(alpha = 0.7f),
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                        else -> {
                            Icon(
                                imageVector = Icons.Default.PersonOutline,
                                contentDescription = tab.label,
                                tint = if (selected) CarvoGoldAccent else Color.White.copy(alpha = 0.7f),
                                modifier = Modifier.size(24.dp)
                            )
                        }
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
