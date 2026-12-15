package com.example.carvo.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.carvo.ui.theme.*
import java.util.Locale

/**
 * Tüm roller (ADMIN, CONSULTANT, CUSTOMER) için bildirimleri konularına göre
 * otomatik sınıflandıran ve gruplayan ortak bileşenler.
 */
enum class NotificationTopic(
    val title: String,
    val icon: ImageVector,
    val accentColor: Color,
    val sortPriority: Int
) {
    PRICE_DROP(
        title = "Fiyat Düşüşleri",
        icon = Icons.Default.LocalOffer,
        accentColor = Color(0xFF16A34A),
        sortPriority = 1
    ),
    APPROVAL(
        title = "İlan & Onaylar",
        icon = Icons.Default.Verified,
        accentColor = Color(0xFFD97706),
        sortPriority = 2
    ),
    TRADE_IN(
        title = "Takas & Satış Teklifleri",
        icon = Icons.Default.SwapHoriz,
        accentColor = Color(0xFFC59B27),
        sortPriority = 3
    ),
    APPOINTMENT(
        title = "Randevular",
        icon = Icons.Default.EventAvailable,
        accentColor = Color(0xFF2563EB),
        sortPriority = 4
    ),
    MESSAGE(
        title = "Mesajlar",
        icon = Icons.AutoMirrored.Filled.Chat,
        accentColor = Color(0xFFC59B27),
        sortPriority = 5
    ),
    SALE_CONTRACT(
        title = "Satış & Sözleşmeler",
        icon = Icons.Default.MonetizationOn,
        accentColor = Color(0xFF059669),
        sortPriority = 6
    ),
    CUSTOMER_CRM(
        title = "Müşteri & CRM",
        icon = Icons.Default.People,
        accentColor = Color(0xFF4F46E5),
        sortPriority = 7
    ),
    SHOWROOM(
        title = "Vitrin & Portföy",
        icon = Icons.Default.DirectionsCar,
        accentColor = Color(0xFF1B263B),
        sortPriority = 8
    ),
    SYSTEM(
        title = "Sistem & Genel",
        icon = Icons.Default.NotificationsActive,
        accentColor = Color(0xFF64748B),
        sortPriority = 9
    )
}

data class NotificationTopicGroup<T>(
    val topic: NotificationTopic,
    val items: List<T>,
    val unreadCount: Int
)

/**
 * Bildirimin kategori koduna ve başlık/mesaj içeriğine göre konusunu otomatik belirler.
 */
fun classifyNotificationTopic(
    category: String?,
    title: String?,
    message: String?
): NotificationTopic {
    val cat = (category ?: "").trim().uppercase(Locale.US)
    when (cat) {
        "PRICE_DROP" -> return NotificationTopic.PRICE_DROP
        "APPROVAL", "LISTING_APPROVAL" -> return NotificationTopic.APPROVAL
        "TRADE_IN", "SELL_OFFER" -> return NotificationTopic.TRADE_IN
        "APPOINTMENT" -> return NotificationTopic.APPOINTMENT
        "MESSAGE", "CHAT" -> return NotificationTopic.MESSAGE
        "SALE", "CONTRACT" -> return NotificationTopic.SALE_CONTRACT
        "CUSTOMER", "CRM", "LEAD" -> return NotificationTopic.CUSTOMER_CRM
        "SHOWROOM", "PORTFOLIO", "VEHICLE" -> return NotificationTopic.SHOWROOM
    }

    val text = "${title.orEmpty()} ${message.orEmpty()}".lowercase(Locale.forLanguageTag("tr-TR"))
    return when {
        text.contains("fiyat") && (text.contains("düştü") || text.contains("indirim") || text.contains("düşüş")) ->
            NotificationTopic.PRICE_DROP
        text.contains("takas") || text.contains("satış teklifi") ->
            NotificationTopic.TRADE_IN
        text.contains("onay") || text.contains("revize") || text.contains("yayına alındı") ->
            NotificationTopic.APPROVAL
        text.contains("randevu") || text.contains("test sürüş") || text.contains("ekspertiz saat") ->
            NotificationTopic.APPOINTMENT
        text.contains("mesaj") || text.contains("sohbet") ->
            NotificationTopic.MESSAGE
        text.contains("satış") || text.contains("sözleşme") || text.contains("kapora") || text.contains("tahsilat") ->
            NotificationTopic.SALE_CONTRACT
        text.contains("müşteri") || text.contains("aday") || text.contains("lead") || text.contains("takip") ->
            NotificationTopic.CUSTOMER_CRM
        text.contains("vitrin") || text.contains("showroom") || text.contains("portföy") || text.contains("ilan") ->
            NotificationTopic.SHOWROOM
        else -> NotificationTopic.SYSTEM
    }
}

fun <T> groupNotificationsByTopic(
    items: List<T>,
    categoryOf: (T) -> String?,
    titleOf: (T) -> String?,
    messageOf: (T) -> String?,
    isReadOf: (T) -> Boolean
): List<NotificationTopicGroup<T>> {
    if (items.isEmpty()) return emptyList()
    val grouped = linkedMapOf<NotificationTopic, MutableList<T>>()
    for (item in items) {
        val topic = classifyNotificationTopic(
            category = categoryOf(item),
            title = titleOf(item),
            message = messageOf(item)
        )
        grouped.getOrPut(topic) { mutableListOf() }.add(item)
    }

    return grouped.entries
        .map { (topic, list) ->
            NotificationTopicGroup(
                topic = topic,
                items = list,
                unreadCount = list.count { !isReadOf(it) }
            )
        }
        .sortedWith(
            compareByDescending<NotificationTopicGroup<T>> { it.unreadCount > 0 }
                .thenBy { it.topic.sortPriority }
        )
}

/**
 * Üst konu filtresi çip şeridi ("Tümü" + mevcut konular ve adetleri).
 */
@Composable
fun NotificationTopicFilterBar(
    groups: List<NotificationTopicGroup<*>>,
    totalCount: Int,
    selectedTopic: NotificationTopic?,
    onSelectTopic: (NotificationTopic?) -> Unit,
    extraPendingApprovalCount: Int = 0
) {
    if (groups.isEmpty() && extraPendingApprovalCount == 0) return

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(CarvoCardSurface)
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val allCount = totalCount + extraPendingApprovalCount
        FilterChip(
            selected = selectedTopic == null,
            onClick = { onSelectTopic(null) },
            label = {
                Text(
                    text = "Tümü ($allCount)",
                    fontSize = 12.sp,
                    fontWeight = if (selectedTopic == null) FontWeight.Bold else FontWeight.Medium
                )
            },
            colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = CarvoNavyPrimary,
                selectedLabelColor = CarvoGoldLight,
                containerColor = CarvoBackground,
                labelColor = CarvoNavyPrimary
            ),
            border = FilterChipDefaults.filterChipBorder(
                enabled = true,
                selected = selectedTopic == null,
                borderColor = CarvoBorder,
                selectedBorderColor = CarvoGoldAccent
            )
        )

        groups.forEach { group ->
            val isSelected = selectedTopic == group.topic
            val countForChip = group.items.size +
                if (group.topic == NotificationTopic.APPROVAL) extraPendingApprovalCount else 0
            FilterChip(
                selected = isSelected,
                onClick = { onSelectTopic(if (isSelected) null else group.topic) },
                leadingIcon = {
                    Icon(
                        imageVector = group.topic.icon,
                        contentDescription = null,
                        tint = if (isSelected) CarvoGoldAccent else group.topic.accentColor,
                        modifier = Modifier.size(15.dp)
                    )
                },
                label = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "${group.topic.title} ($countForChip)",
                            fontSize = 12.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        )
                        if (group.unreadCount > 0 && !isSelected) {
                            Spacer(modifier = Modifier.width(5.dp))
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(CarvoGoldAccent)
                            )
                        }
                    }
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = CarvoNavyPrimary,
                    selectedLabelColor = CarvoGoldLight,
                    containerColor = CarvoBackground,
                    labelColor = CarvoNavyPrimary
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = isSelected,
                    borderColor = CarvoBorder,
                    selectedBorderColor = CarvoGoldAccent
                )
            )
        }
    }
}

/**
 * Konu grup başlığı (ikon + konu adı + bildirim/yeni sayacı + daralt/genişlet).
 */
@Composable
fun NotificationTopicGroupHeader(
    topic: NotificationTopic,
    itemCount: Int,
    unreadCount: Int,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = CarvoCardSurface,
        border = BorderStroke(
            width = 1.dp,
            color = if (unreadCount > 0) CarvoGoldAccent.copy(alpha = 0.65f) else CarvoBorder
        ),
        shadowElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp)
            .clickable { onToggleExpand() }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(topic.accentColor.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = topic.icon,
                    contentDescription = null,
                    tint = topic.accentColor,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = topic.title,
                    color = CarvoNavyPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
                Text(
                    text = "$itemCount bildirim",
                    color = CarvoTextSecondary,
                    fontSize = 11.sp
                )
            }
            if (unreadCount > 0) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = CarvoGoldAccent
                ) {
                    Text(
                        text = "$unreadCount yeni",
                        color = CarvoNavyDark,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
            }
            Icon(
                imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                contentDescription = if (isExpanded) "Daralt" else "Genişlet",
                tint = CarvoTextSecondary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
