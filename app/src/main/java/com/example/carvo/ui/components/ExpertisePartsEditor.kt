package com.example.carvo.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.carvo.ui.theme.*
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

val CARVO_EXPERTISE_PARTS = listOf(
    "Motor Kaputu",
    "Tavan",
    "Bagaj Kapağı",
    "Ön Tampon",
    "Arka Tampon",
    "Sol Ön Çamurluk",
    "Sol Ön Kapı",
    "Sol Arka Kapı",
    "Sol Arka Çamurluk",
    "Sağ Ön Çamurluk",
    "Sağ Ön Kapı",
    "Sağ Arka Kapı",
    "Sağ Arka Çamurluk"
)

private val STATUS_ORDER = listOf("ORIJINAL", "LOKAL_BOYALI", "BOYALI", "DEGISEN")

fun defaultExpertiseMap(): Map<String, String> =
    CARVO_EXPERTISE_PARTS.associateWith { "ORIJINAL" }

fun parseExpertiseMapFromJson(json: String?): Map<String, String> {
    val base = defaultExpertiseMap().toMutableMap()
    if (json.isNullOrBlank()) return base
    return try {
        val type = object : TypeToken<Map<String, String>>() {}.type
        val parsed: Map<String, String>? = Gson().fromJson(json, type)
        parsed?.forEach { (k, v) ->
            if (k in base) base[k] = v
        }
        base
    } catch (_: Exception) {
        base
    }
}

fun serializeExpertiseMap(map: Map<String, String>): String = Gson().toJson(map)

fun buildDamageSummaryFromExpertise(map: Map<String, String>): String {
    val degisen = map.values.count { it == "DEGISEN" }
    val boyali = map.values.count { it == "BOYALI" }
    val lokal = map.values.count { it == "LOKAL_BOYALI" }
    if (degisen == 0 && boyali == 0 && lokal == 0) return "Hatasız / Boyasız"
    val parts = mutableListOf<String>()
    if (degisen > 0) parts.add("$degisen Parça Değişen")
    if (boyali > 0) parts.add("$boyali Parça Boyalı")
    if (lokal > 0) parts.add("$lokal Parça Lokal Boyalı")
    return parts.joinToString(", ")
}

private fun expertiseStatusDisplay(code: String): Triple<String, Color, Color> = when (code) {
    "LOKAL_BOYALI" -> Triple("Lokal Boyalı", Color(0xFFFFF8E1), Color(0xFFF57F17))
    "BOYALI" -> Triple("Boyalı", Color(0xFFFFF3E0), Color(0xFFE65100))
    "DEGISEN" -> Triple("Değişen", Color(0xFFFFEBEE), Color(0xFFC62828))
    else -> Triple("Orijinal", Color(0xFFE8F5E9), Color(0xFF2E7D32))
}

@Composable
fun ExpertisePartsEditor(
    expertiseMap: Map<String, String>,
    onChangePart: (part: String, newStatus: String) -> Unit,
    onResetAllOriginal: () -> Unit,
    initiallyExpanded: Boolean = false
) {
    var expanded by remember { mutableStateOf(initiallyExpanded) }
    val summary = remember(expertiseMap) { buildDamageSummaryFromExpertise(expertiseMap) }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = CarvoBackground,
        border = BorderStroke(1.dp, CarvoBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.VerifiedUser,
                        contentDescription = null,
                        tint = CarvoGoldAccent,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "13 Parça Ekspertiz (Kaporta & Boya)",
                            color = CarvoNavyPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.5.sp
                        )
                        Text(
                            text = summary,
                            color = CarvoTextSecondary,
                            fontSize = 11.sp
                        )
                    }
                }
                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = if (expanded) "Daralt" else "Genişlet",
                    tint = CarvoNavyPrimary
                )
            }

            if (expanded) {
                Spacer(modifier = Modifier.height(8.dp))
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Değiştirmek için parça durumuna dokunun",
                        color = CarvoTextSecondary,
                        fontSize = 11.sp
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color(0xFFE8F5E9),
                        border = BorderStroke(1.dp, Color(0xFF2E7D32).copy(alpha = 0.4f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onResetAllOriginal() }
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Tümünü Orijinal Parça Yap",
                                color = Color(0xFF1B5E20),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                HorizontalDivider(color = CarvoDivider)

                CARVO_EXPERTISE_PARTS.forEachIndexed { idx, part ->
                    val status = expertiseMap[part] ?: "ORIJINAL"
                    val (label, bg, fg) = expertiseStatusDisplay(status)
                    val nextStatus = STATUS_ORDER[(STATUS_ORDER.indexOf(status) + 1) % STATUS_ORDER.size]

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onChangePart(part, nextStatus) }
                            .padding(vertical = 7.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = part,
                            color = CarvoNavyPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = bg,
                            border = BorderStroke(0.8.dp, fg.copy(alpha = 0.35f))
                        ) {
                            Text(
                                text = label,
                                color = fg,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                            )
                        }
                    }
                    if (idx < CARVO_EXPERTISE_PARTS.lastIndex) {
                        HorizontalDivider(color = CarvoDivider.copy(alpha = 0.6f))
                    }
                }
            }
        }
    }
}
