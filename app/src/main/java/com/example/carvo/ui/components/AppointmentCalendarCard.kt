package com.example.carvo.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.carvo.ui.theme.*
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/**
 * Yönetici, Danışman ve Müşteri Randevu ekranları için ortak
 * Görsel Ay / Hafta Takvim Izgarası.
 * - appointmentDates: "YYYY-MM-DD" formatında randevu bulunan tarihler
 * - selectedDate: Seçili gün filtresi (null ise tüm günler gösterilir)
 */
@Composable
fun AppointmentCalendarCard(
    appointmentDates: Set<String>,
    selectedDate: String?,
    onSelectDate: (String?) -> Unit,
    modifier: Modifier = Modifier
) {
    val trLocale = remember { Locale.forLanguageTag("tr-TR") }
    val isoFmt = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US) }
    val monthTitleFmt = remember { SimpleDateFormat("MMMM yyyy", trLocale) }

    var isWeekView by remember { mutableStateOf(false) }
    var anchorMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    val todayIso = remember { isoFmt.format(Calendar.getInstance().time) }
    val dayHeaders = listOf("Pzt", "Sal", "Çar", "Per", "Cum", "Cmt", "Paz")

    val anchorCal = remember(anchorMillis) {
        Calendar.getInstance().apply {
            timeInMillis = anchorMillis
            firstDayOfWeek = Calendar.MONDAY
        }
    }

    val headerTitle = remember(anchorMillis, isWeekView) {
        val raw = monthTitleFmt.format(anchorCal.time)
        raw.replaceFirstChar { if (it.isLowerCase()) it.titlecase(trLocale) else it.toString() }
    }

    // Ay veya Hafta görünümüne göre hücre listesi (Pair<dayNumberOrNull, isoDateOrNull>)
    val cells: List<Pair<Int?, String?>> = remember(anchorMillis, isWeekView) {
        val list = mutableListOf<Pair<Int?, String?>>()
        if (isWeekView) {
            val c = (anchorCal.clone() as Calendar).apply {
                firstDayOfWeek = Calendar.MONDAY
                val dow = get(Calendar.DAY_OF_WEEK)
                val diffToMonday = if (dow == Calendar.SUNDAY) -6 else Calendar.MONDAY - dow
                add(Calendar.DAY_OF_MONTH, diffToMonday)
            }
            repeat(7) {
                list.add(c.get(Calendar.DAY_OF_MONTH) to isoFmt.format(c.time))
                c.add(Calendar.DAY_OF_MONTH, 1)
            }
        } else {
            val c = (anchorCal.clone() as Calendar).apply {
                set(Calendar.DAY_OF_MONTH, 1)
            }
            val firstDow = c.get(Calendar.DAY_OF_WEEK)
            val leadingBlanks = if (firstDow == Calendar.SUNDAY) 6 else firstDow - Calendar.MONDAY
            repeat(leadingBlanks) { list.add(null to null) }
            val daysInMonth = c.getActualMaximum(Calendar.DAY_OF_MONTH)
            for (d in 1..daysInMonth) {
                c.set(Calendar.DAY_OF_MONTH, d)
                list.add(d to isoFmt.format(c.time))
            }
            while (list.size % 7 != 0) list.add(null to null)
        }
        list
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, CarvoBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Üst satır: Ay Başlığı + İleri/Geri + Ay/Hafta Geçişi
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = {
                            val next = (anchorCal.clone() as Calendar).apply {
                                if (isWeekView) add(Calendar.DAY_OF_MONTH, -7) else add(Calendar.MONTH, -1)
                            }
                            anchorMillis = next.timeInMillis
                        },
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Önceki", tint = CarvoNavyPrimary)
                    }
                    Text(
                        text = headerTitle,
                        color = CarvoNavyDark,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                    IconButton(
                        onClick = {
                            val next = (anchorCal.clone() as Calendar).apply {
                                if (isWeekView) add(Calendar.DAY_OF_MONTH, 7) else add(Calendar.MONTH, 1)
                            }
                            anchorMillis = next.timeInMillis
                        },
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Sonraki", tint = CarvoNavyPrimary)
                    }
                }

                // Ay / Hafta Toggle
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = CarvoBackground,
                    border = BorderStroke(1.dp, CarvoBorder)
                ) {
                    Row(modifier = Modifier.padding(2.dp)) {
                        listOf(false to "Ay", true to "Hafta").forEach { (weekMode, label) ->
                            val active = isWeekView == weekMode
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (active) CarvoNavyPrimary else Color.Transparent,
                                modifier = Modifier.clickable { isWeekView = weekMode }
                            ) {
                                Text(
                                    text = label,
                                    color = if (active) CarvoGoldLight else CarvoTextSecondary,
                                    fontSize = 11.sp,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Haftanın günleri başlığı
            Row(modifier = Modifier.fillMaxWidth()) {
                dayHeaders.forEach { d ->
                    Text(
                        text = d,
                        color = CarvoTextSecondary,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Gün Hücreleri Izgarası
            cells.chunked(7).forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    row.forEach { (dayNum, iso) ->
                        val isSelected = iso != null && selectedDate == iso
                        val isToday = iso == todayIso
                        val hasAppointment = iso != null && appointmentDates.contains(iso)

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(36.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    when {
                                        isSelected -> CarvoNavyPrimary
                                        isToday -> CarvoGoldAccent.copy(alpha = 0.18f)
                                        else -> Color.Transparent
                                    }
                                )
                                .clickable(enabled = iso != null) {
                                    if (iso != null) {
                                        onSelectDate(if (selectedDate == iso) null else iso)
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (dayNum != null) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = dayNum.toString(),
                                        color = when {
                                            isSelected -> Color.White
                                            isToday -> CarvoNavyDark
                                            else -> CarvoNavyDark
                                        },
                                        fontSize = 12.sp,
                                        fontWeight = if (isSelected || isToday || hasAppointment) FontWeight.Bold else FontWeight.Normal
                                    )
                                    if (hasAppointment) {
                                        Box(
                                            modifier = Modifier
                                                .size(5.dp)
                                                .clip(CircleShape)
                                                .background(if (isSelected) CarvoGoldAccent else Color(0xFFD97706))
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (selectedDate != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Seçili Tarih: $selectedDate",
                        color = CarvoNavyPrimary,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Tüm Günleri Göster",
                        color = CarvoGoldAccent,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.clickable { onSelectDate(null) }
                    )
                }
            }
        }
    }
}
