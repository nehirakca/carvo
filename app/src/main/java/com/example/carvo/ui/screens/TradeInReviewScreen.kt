package com.example.carvo.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.carvo.data.model.TradeInOfferDto
import com.example.carvo.ui.theme.*
import com.example.carvo.ui.viewmodel.TradeInViewModel
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs

/**
 * İşletme Sahibi (ADMIN) & Satış Danışmanı (CONSULTANT)
 * Müşterilerden gelen Satış & Takas Tekliflerini İnceleme Ekranı:
 * - Onayla (APPROVED)
 * - Revize Fiyat Sun (COUNTER_OFFER + counter_offer_price)
 * - Reddet (REJECTED)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TradeInReviewScreen(
    tradeInViewModel: TradeInViewModel,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val staffState by tradeInViewModel.staffOffersState.collectAsState()
    val isLoading by tradeInViewModel.isLoadingStaffOffers.collectAsState()
    val actionLoadingId by tradeInViewModel.staffActionLoadingId.collectAsState()
    val nf = remember { NumberFormat.getNumberInstance(Locale.forLanguageTag("tr-TR")) }

    var selectedFilter by remember { mutableStateOf("ALL") }
    var dialogOffer by remember { mutableStateOf<TradeInOfferDto?>(null) }
    var dialogAction by remember { mutableStateOf("APPROVED") } // APPROVED | COUNTER_OFFER | REJECTED

    LaunchedEffect(Unit) {
        tradeInViewModel.fetchStaffOffers()
    }

    val filteredOffers = remember(staffState.offers, selectedFilter) {
        when (selectedFilter) {
            "PENDING" -> staffState.offers.filter { it.status == "PENDING" || it.status == "REVIEWING" }
            "COUNTER_OFFER" -> staffState.offers.filter { it.status == "COUNTER_OFFER" }
            "APPROVED" -> staffState.offers.filter { it.status == "APPROVED" }
            "REJECTED" -> staffState.offers.filter { it.status == "REJECTED" }
            else -> staffState.offers
        }
    }

    dialogOffer?.let { offer ->
        TradeInReviewActionDialog(
            offer = offer,
            actionStatus = dialogAction,
            nf = nf,
            onDismiss = { dialogOffer = null },
            onConfirm = { revisedPrice, note ->
                val targetId = offer.id
                val status = dialogAction
                dialogOffer = null
                tradeInViewModel.reviewStaffOffer(
                    offerId = targetId,
                    status = status,
                    counterOfferPrice = revisedPrice,
                    consultantNote = note
                ) { _, msg ->
                    Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                }
            }
        )
    }

    Scaffold(
        containerColor = CarvoBackground,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Takas & Satış Teklifleri",
                        color = CarvoCardSurface,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri", tint = CarvoCardSurface)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = CarvoNavyPrimary)
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(CarvoBackground)
        ) {
            // 1. ÖZET KPI KARTLARI
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TradeInStatTile("Bekleyen", staffState.stats.pending.toString(), Color(0xFFD97706), Modifier.weight(1f))
                TradeInStatTile("Revize", staffState.stats.counterOffer.toString(), Color(0xFFE65100), Modifier.weight(1f))
                TradeInStatTile("Onaylı", staffState.stats.approved.toString(), CarvoSuccessGreen, Modifier.weight(1f))
                TradeInStatTile("Red", staffState.stats.rejected.toString(), Color(0xFFC62828), Modifier.weight(1f))
            }

            // 2. DURUM FİLTRE CHİP'LERİ
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    "ALL" to "Tümü (${staffState.stats.total})",
                    "PENDING" to "Bekleyen (${staffState.stats.pending})",
                    "COUNTER_OFFER" to "Revize (${staffState.stats.counterOffer})",
                    "APPROVED" to "Onaylı (${staffState.stats.approved})",
                    "REJECTED" to "Red (${staffState.stats.rejected})"
                ).forEach { (key, label) ->
                    FilterChip(
                        selected = selectedFilter == key,
                        onClick = { selectedFilter = key },
                        label = { Text(label, fontSize = 11.5.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CarvoNavyPrimary,
                            selectedLabelColor = CarvoGoldLight
                        )
                    )
                }
            }

            when {
                isLoading && staffState.offers.isEmpty() -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = CarvoNavyPrimary)
                    }
                }
                filteredOffers.isEmpty() -> {
                    Box(modifier = Modifier.fillMaxSize().padding(28.dp), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Default.SwapHoriz, contentDescription = null, tint = CarvoGoldAccent, modifier = Modifier.size(54.dp))
                            Spacer(modifier = Modifier.height(10.dp))
                            Text("Bu kategoride takas teklifi yok", color = CarvoNavyPrimary, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("Müşteriler yeni takas veya satış teklifi gönderdiğinde burada listelenir.", color = CarvoTextSecondary, fontSize = 12.sp)
                        }
                    }
                }
                else -> {
                    LazyColumn(
                        contentPadding = PaddingValues(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(filteredOffers, key = { it.id }) { offer ->
                            StaffTradeInOfferCard(
                                offer = offer,
                                nf = nf,
                                isActionLoading = actionLoadingId == offer.id,
                                onCall = { phone ->
                                    runCatching {
                                        context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone")))
                                    }
                                },
                                onApprove = {
                                    dialogOffer = offer
                                    dialogAction = "APPROVED"
                                },
                                onCounterOffer = {
                                    dialogOffer = offer
                                    dialogAction = "COUNTER_OFFER"
                                },
                                onReject = {
                                    dialogOffer = offer
                                    dialogAction = "REJECTED"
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
private fun TradeInStatTile(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = CarvoCardSurface),
        border = BorderStroke(1.dp, color.copy(alpha = 0.25f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, color = color, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp)
            Text(label, color = CarvoTextSecondary, fontSize = 10.sp, maxLines = 1)
        }
    }
}

@Composable
private fun StaffTradeInOfferCard(
    offer: TradeInOfferDto,
    nf: NumberFormat,
    isActionLoading: Boolean,
    onCall: (String) -> Unit,
    onApprove: () -> Unit,
    onCounterOffer: () -> Unit,
    onReject: () -> Unit
) {
    val isTradeIn = offer.offerType.equals("TRADE_IN", ignoreCase = true)
    val (statusLabel, statusBg, statusFg) = when (offer.status.uppercase()) {
        "APPROVED" -> Triple("Onaylandı", Color(0xFFE8F5E9), Color(0xFF2E7D32))
        "REJECTED" -> Triple("Reddedildi", Color(0xFFFFEBEE), Color(0xFFC62828))
        "COUNTER_OFFER" -> Triple("Revize Sunuldu", Color(0xFFFFF3E0), Color(0xFFE65100))
        else -> Triple("Onay Bekliyor", Color(0xFFFFF8E1), Color(0xFFD97706))
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = CarvoCardSurface),
        border = BorderStroke(1.dp, if (offer.status == "PENDING") CarvoGoldAccent else CarvoBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(shape = RoundedCornerShape(8.dp), color = if (isTradeIn) CarvoNavyPrimary else CarvoGoldAccent.copy(alpha = 0.22f)) {
                        Text(
                            text = if (isTradeIn) "Takas Teklifi" else "Satış Teklifi",
                            color = if (isTradeIn) CarvoGoldLight else CarvoNavyDark,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Surface(shape = RoundedCornerShape(8.dp), color = statusBg) {
                        Text(
                            text = statusLabel,
                            color = statusFg,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }

                offer.customerPhone?.takeIf { it.isNotBlank() }?.let { phone ->
                    IconButton(onClick = { onCall(phone) }, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.Call, contentDescription = "Müşteriyi Ara", tint = CarvoSuccessGreen, modifier = Modifier.size(19.dp))
                    }
                }
            }

            // Müşteri Bilgisi
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Person, contentDescription = null, tint = CarvoNavyPrimary, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "${offer.customerName ?: "Müşteri"}${offer.customerPhone?.let { " • $it" } ?: ""}",
                    color = CarvoNavyPrimary,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.5.sp
                )
            }

            // Müşterinin Sunduğu Araç
            Text(
                text = "${offer.year} ${offer.brand} ${offer.seriesModel}",
                color = CarvoNavyPrimary,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 16.sp
            )
            val specs = buildList {
                if (!offer.plate.isNullOrBlank()) add(offer.plate)
                offer.km?.let { add("${nf.format(it)} km") }
                if (!offer.fuelType.isNullOrBlank()) add(offer.fuelType)
                if (!offer.transmission.isNullOrBlank()) add(offer.transmission)
            }.joinToString(" • ")
            if (specs.isNotEmpty()) {
                Text(specs, color = CarvoTextSecondary, fontSize = 12.sp)
            }

            // Tramer + Değişen / Boyalı Özeti
            val damageSummary = buildList {
                add(if (offer.tramerAmount > 0) "Tramer: ${nf.format(offer.tramerAmount.toLong())} ₺" else "Tramer Yok")
                if (!offer.replacedParts.isNullOrBlank()) add("Değişen: ${offer.replacedParts}")
                if (!offer.paintedParts.isNullOrBlank()) add("Boyalı: ${offer.paintedParts}")
            }.joinToString(" • ")
            Text(damageSummary, color = Color(0xFF78350F), fontSize = 11.5.sp, fontWeight = FontWeight.Medium)

            if (!offer.damageNotes.isNullOrBlank()) {
                Text("Müşteri Notu: ${offer.damageNotes}", color = CarvoTextSecondary, fontSize = 11.5.sp)
            }

            // Finansal Özet & Hedef Araç Farkı
            Surface(shape = RoundedCornerShape(10.dp), color = CarvoBackground, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    offer.expectedPrice?.let { exp ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Müşteri Talebi:", color = CarvoTextSecondary, fontSize = 12.sp)
                            Text("${nf.format(exp.toLong())} ₺", color = CarvoNavyPrimary, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                        }
                    }
                    offer.counterOfferPrice?.let { rev ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Revize Teklifimiz:", color = Color(0xFFE65100), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            Text("${nf.format(rev.toLong())} ₺", color = Color(0xFFE65100), fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                        }
                    }
                    if (isTradeIn && !offer.targetVehicleLabel.isNullOrBlank()) {
                        HorizontalDivider(color = CarvoDivider)
                        Text(
                            text = "Hedef Araç: ${offer.targetVehicleLabel}",
                            color = CarvoNavyPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        offer.targetVehiclePrice?.let { tp ->
                            Text("Hedef Satış Fiyatı: ${nf.format(tp.toLong())} ₺", color = CarvoTextSecondary, fontSize = 11.5.sp)
                        }
                        offer.priceDifference?.let { diff ->
                            val (lbl, clr) = when {
                                diff > 0 -> "Üzerine Alınacak Tutar: ${nf.format(diff.toLong())} ₺" to CarvoSuccessGreen
                                diff < 0 -> "Müşteriye Ödenecek Fark: ${nf.format(abs(diff).toLong())} ₺" to Color(0xFFC62828)
                                else -> "Birebir Takas (Fark Yok)" to CarvoNavyPrimary
                            }
                            Text(lbl, color = clr, fontWeight = FontWeight.ExtraBold, fontSize = 12.5.sp)
                        }
                    }
                }
            }

            if (!offer.consultantNote.isNullOrBlank()) {
                Text(
                    text = "İnceleme Notu${offer.reviewerName?.let { " ($it)" } ?: ""}: ${offer.consultantNote}",
                    color = CarvoNavyPrimary,
                    fontSize = 11.5.sp
                )
            }

            // Aksiyon Butonları (Onayla / Revize Fiyat / Reddet)
            HorizontalDivider(color = CarvoDivider)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Button(
                    onClick = onApprove,
                    enabled = !isActionLoading,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF16A34A)),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 9.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Onayla", color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                }
                Button(
                    onClick = onCounterOffer,
                    enabled = !isActionLoading,
                    colors = ButtonDefaults.buttonColors(containerColor = CarvoGoldAccent),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 9.dp),
                    modifier = Modifier.weight(1.2f)
                ) {
                    Text(
                        text = "Revize Fiyat",
                        color = CarvoNavyDark,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                OutlinedButton(
                    onClick = onReject,
                    enabled = !isActionLoading,
                    border = BorderStroke(1.dp, Color(0xFFC62828)),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 9.dp),
                    modifier = Modifier.weight(0.95f)
                ) {
                    Text("Reddet", color = Color(0xFFC62828), fontSize = 11.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                }
            }
        }
    }
}

@Composable
private fun TradeInReviewActionDialog(
    offer: TradeInOfferDto,
    actionStatus: String,
    nf: NumberFormat,
    onDismiss: () -> Unit,
    onConfirm: (Double?, String?) -> Unit
) {
    val isCounter = actionStatus == "COUNTER_OFFER"
    val isApprove = actionStatus == "APPROVED"

    var revisedPriceStr by remember {
        mutableStateOf((offer.counterOfferPrice ?: offer.expectedPrice)?.toLong()?.toString() ?: "")
    }
    var note by remember { mutableStateOf(offer.consultantNote ?: "") }

    val revisedNum = revisedPriceStr.toDoubleOrNull()
    val liveNewDiff = if (isCounter && offer.targetVehiclePrice != null && revisedNum != null && revisedNum > 0) {
        offer.targetVehiclePrice - revisedNum
    } else null

    val title = when (actionStatus) {
        "APPROVED" -> "Takas Teklifini Onayla"
        "COUNTER_OFFER" -> "Revize Takas Fiyatı Sun"
        else -> "Takas Teklifini Reddet"
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CarvoCardSurface,
        title = { Text(title, color = CarvoNavyPrimary, fontWeight = FontWeight.Bold, fontSize = 16.5.sp) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "${offer.year} ${offer.brand} ${offer.seriesModel} (${offer.customerName ?: "Müşteri"})",
                    color = CarvoTextSecondary,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold
                )

                if (isCounter) {
                    OutlinedTextField(
                        value = revisedPriceStr,
                        onValueChange = { revisedPriceStr = it.filter(Char::isDigit).take(9) },
                        label = { Text("Revize Takas Bedeli (₺) *") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (liveNewDiff != null) {
                        Surface(shape = RoundedCornerShape(8.dp), color = CarvoNavyPrimary) {
                            Text(
                                text = if (liveNewDiff >= 0) {
                                    "Yeni Fark (Üzerine Alınacak): ${nf.format(liveNewDiff.toLong())} ₺"
                                } else {
                                    "Yeni Fark (Müşteriye Ödenecek): ${nf.format(abs(liveNewDiff).toLong())} ₺"
                                },
                                color = CarvoGoldLight,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.fillMaxWidth().padding(10.dp)
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text(if (isApprove) "Müşteriye Not (İsteğe Bağlı)" else "Açıklama / Gerekçe") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(if (isCounter) revisedNum else null, note.trim().ifBlank { null }) },
                enabled = !isCounter || (revisedNum != null && revisedNum > 0),
                colors = ButtonDefaults.buttonColors(
                    containerColor = when (actionStatus) {
                        "APPROVED" -> Color(0xFF16A34A)
                        "COUNTER_OFFER" -> CarvoGoldAccent
                        else -> Color(0xFFC62828)
                    }
                )
            ) {
                Text(
                    text = when (actionStatus) {
                        "APPROVED" -> "Onayla"
                        "COUNTER_OFFER" -> "Revize Gönder"
                        else -> "Reddet"
                    },
                    color = if (isCounter) CarvoNavyDark else Color.White,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Vazgeç", color = CarvoTextSecondary)
            }
        }
    )
}
