package com.example.carvo.ui.screens.customer

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.carvo.data.model.Contract
import com.example.carvo.data.util.ArchiveExportHelper
import com.example.carvo.ui.navigation.Screen
import com.example.carvo.ui.theme.*
import com.example.carvo.ui.viewmodel.CustomerViewModel
import kotlinx.coroutines.launch

/**
 * Müşteri (CUSTOMER) Sözleşmelerim Ekranı
 * Müşterinin satın aldığı / kapora verdiği araç sözleşmelerini görüntüler ve resmi Carvo PDF belgesi olarak indirir/paylaşır.
 * Dosya Sahibi: Nehir Akca (feat/customer-panel)
 */
@Composable
fun CustomerContractsScreen(
    customerViewModel: CustomerViewModel,
    onNavigateBack: () -> Unit,
    onNavigateTab: (String) -> Unit,
    onNavigateToShowroom: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val contracts by customerViewModel.contracts.collectAsState()
    val isLoading by customerViewModel.isLoadingContracts.collectAsState()
    val notifications by customerViewModel.notifications.collectAsState()
    val unreadMessages by customerViewModel.totalUnreadMessages.collectAsState()

    val unreadNotifications = notifications.count { !it.isRead }
    var busyContractId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        customerViewModel.fetchContracts()
        customerViewModel.fetchNotifications()
        customerViewModel.fetchMessageThreads()
    }

    Scaffold(
        containerColor = CarvoBackground,
        topBar = {
            CustomerCurvedHeader(
                title = "Sözleşmelerim",
                subtitle = "${contracts.size} kayıtlı sözleşme",
                titleColor = CarvoGoldAccent,
                onNavigateBack = onNavigateBack
            )
        },
        bottomBar = {
            CustomerBottomBar(
                currentRoute = Screen.CustomerContracts.route,
                unreadNotificationCount = unreadNotifications,
                unreadMessageCount = unreadMessages,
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
                isLoading && contracts.isEmpty() -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = CarvoGoldAccent)
                    }
                }

                contracts.isEmpty() -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(28.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = CarvoNavyPrimary.copy(alpha = 0.08f),
                            modifier = Modifier.size(76.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Description,
                                    contentDescription = null,
                                    tint = CarvoNavyPrimary,
                                    modifier = Modifier.size(38.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "Henüz Sözleşmeniz Bulunmuyor",
                            color = CarvoNavyPrimary,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Carvo üzerinden satın aldığınız veya kapora verdiğiniz araçların resmi sözleşmeleri burada listelenir ve PDF olarak indirilebilir.",
                            color = CarvoTextSecondary,
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(18.dp))
                        Button(
                            onClick = onNavigateToShowroom,
                            colors = ButtonDefaults.buttonColors(containerColor = CarvoNavyPrimary),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.height(46.dp)
                        ) {
                            Icon(Icons.Default.DirectionsCar, contentDescription = null, tint = CarvoGoldAccent, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Carvo Showroom’u İncele", color = CarvoGoldLight, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = CarvoGoldLight.copy(alpha = 0.65f),
                                border = BorderStroke(1.dp, CarvoGoldAccent.copy(alpha = 0.55f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Verified,
                                        contentDescription = null,
                                        tint = CarvoNavyPrimary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = "Satın aldığınız veya rezerve ettiğiniz araçların resmi Carvo sözleşmelerini aşağıdan PDF olarak indirebilir ve paylaşabilirsiniz.",
                                        color = CarvoNavyPrimary,
                                        fontSize = 12.sp,
                                        lineHeight = 16.sp
                                    )
                                }
                            }
                        }

                        items(contracts, key = { it.id }) { contract ->
                            val isCardBusy = busyContractId == contract.id
                            CustomerContractCard(
                                contract = contract,
                                isDownloading = isCardBusy,
                                onDownloadPdf = {
                                    if (busyContractId != null) return@CustomerContractCard
                                    busyContractId = contract.id
                                    scope.launch {
                                        val res = ArchiveExportHelper.downloadCustomerContractPdf(
                                            context = context,
                                            contractId = contract.id,
                                            contractNo = contract.contractNo
                                        )
                                        busyContractId = null
                                        res.onSuccess { exported ->
                                            Toast.makeText(
                                                context,
                                                "Sözleşme PDF indirildi: ${exported.fileName}",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                            ArchiveExportHelper.openFile(
                                                context = context,
                                                exported = exported,
                                                fallbackShareTitle = "Sözleşme PDF'i Aç veya Paylaş"
                                            )
                                        }.onFailure { err ->
                                            Toast.makeText(
                                                context,
                                                err.message ?: "PDF indirilemedi",
                                                Toast.LENGTH_LONG
                                            ).show()
                                        }
                                    }
                                },
                                onSharePdf = {
                                    if (busyContractId != null) return@CustomerContractCard
                                    busyContractId = contract.id
                                    scope.launch {
                                        val res = ArchiveExportHelper.downloadCustomerContractPdf(
                                            context = context,
                                            contractId = contract.id,
                                            contractNo = contract.contractNo
                                        )
                                        busyContractId = null
                                        res.onSuccess { exported ->
                                            ArchiveExportHelper.shareFile(
                                                context = context,
                                                exported = exported,
                                                chooserTitle = "Carvo Sözleşmesini Paylaş"
                                            )
                                        }.onFailure { err ->
                                            Toast.makeText(
                                                context,
                                                err.message ?: "PDF hazırlanamadı",
                                                Toast.LENGTH_LONG
                                            ).show()
                                        }
                                    }
                                }
                            )
                        }

                        item { Spacer(modifier = Modifier.height(10.dp)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun CustomerContractCard(
    contract: Contract,
    isDownloading: Boolean,
    onDownloadPdf: () -> Unit,
    onSharePdf: () -> Unit
) {
    val typeLabel = when (contract.contractType.uppercase()) {
        "SALE", "SATIS", "SATIŞ" -> "Satış Sözleşmesi"
        "CONSIGNMENT", "KONSINYE" -> "Konsinye Sözleşmesi"
        "DEPOSIT", "KAPORA" -> "Kapora Sözleşmesi"
        else -> contract.contractType
    }

    val (statusLabel, statusBg, statusFg) = when (contract.status.uppercase()) {
        "SIGNED", "IMZALANDI", "COMPLETED" -> Triple("İmzalandı", Color(0xFFE8F5E9), Color(0xFF2E7D32))
        "CANCELLED", "IPTAL" -> Triple("İptal Edildi", Color(0xFFFFEBEE), Color(0xFFC62828))
        else -> Triple("Taslak", Color(0xFFFFF8E1), Color(0xFF9A6B00))
    }

    val paymentLabel = when (contract.paymentMethod.uppercase()) {
        "CASH", "NAKIT" -> "Nakit / Peşin"
        "LOAN", "KREDI" -> "Taşıt Kredisi"
        "BANK_TRANSFER", "HAVALE", "EFT" -> "Havale / EFT"
        "TRADE_IN", "TAKAS" -> "Takas + Fark"
        "INSTALLMENT", "TAKSIT" -> "Taksitli Ödeme"
        else -> contract.paymentMethod
    }

    val remaining = (contract.totalPrice - contract.depositAmount).coerceAtLeast(0.0)
    val deliveryFormatted = formatContractDate(contract.deliveryDate)

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = CarvoCardSurface),
        border = BorderStroke(1.dp, CarvoBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Üst Satır: Sözleşme No + Tür + Durum
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = contract.contractNo,
                        color = CarvoNavyPrimary,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = typeLabel,
                        color = CarvoGoldAccent,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.5.sp
                    )
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = statusBg
                ) {
                    Text(
                        text = statusLabel,
                        color = statusFg,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            // Araç Özeti Kutusu
            if (contract.vehicle != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CarvoBackground,
                    border = BorderStroke(1.dp, CarvoBorder.copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.DirectionsCar,
                                contentDescription = null,
                                tint = CarvoNavyPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "${contract.vehicle.brand} ${contract.vehicle.seriesModel}",
                                color = CarvoNavyPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = CarvoNavyPrimary
                        ) {
                            Text(
                                text = contract.vehicle.plate,
                                color = CarvoGoldLight,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }

            // Taraf & Ödeme Bilgileri
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                ContractInfoRow(label = "Satıcı", value = contract.sellerName)
                ContractInfoRow(label = "Alıcı", value = contract.buyerName)
                ContractInfoRow(label = "Ödeme Yöntemi", value = paymentLabel)
                ContractInfoRow(label = "Teslimat Tarihi", value = deliveryFormatted)
            }

            // Finansal Özet Şeridi
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = CarvoNavyPrimary.copy(alpha = 0.05f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 9.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    ContractAmountCol("Sözleşme Bedeli", formatCustomerPrice(contract.totalPrice), CarvoNavyPrimary, Modifier.weight(1f))
                    ContractAmountCol("Kapora", formatCustomerPrice(contract.depositAmount), CarvoGoldAccent, Modifier.weight(1f))
                    ContractAmountCol("Kalan Tutar", formatCustomerPrice(remaining), Color(0xFF2E7D32), Modifier.weight(1f))
                }
            }

            HorizontalDivider(color = CarvoDivider)

            // Alt Aksiyonlar: Paylaş + PDF İndir
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onSharePdf,
                    enabled = !isDownloading,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, CarvoNavyPrimary.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = "Paylaş",
                        tint = CarvoNavyPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Paylaş",
                        color = CarvoNavyPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.5.sp
                    )
                }

                Button(
                    onClick = onDownloadPdf,
                    enabled = !isDownloading,
                    colors = ButtonDefaults.buttonColors(containerColor = CarvoNavyPrimary),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1.35f)
                        .height(42.dp)
                ) {
                    if (isDownloading) {
                        CircularProgressIndicator(
                            color = CarvoGoldAccent,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Hazırlanıyor...",
                            color = CarvoGoldLight,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.5.sp
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.PictureAsPdf,
                            contentDescription = "PDF İndir",
                            tint = CarvoGoldAccent,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "PDF İndir",
                            color = CarvoGoldLight,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.5.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ContractInfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, color = CarvoTextSecondary, fontSize = 12.sp)
        Text(
            text = value,
            color = CarvoNavyPrimary,
            fontWeight = FontWeight.SemiBold,
            fontSize = 12.5.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ContractAmountCol(
    label: String,
    amount: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(text = label, color = CarvoTextSecondary, fontSize = 10.sp, maxLines = 1)
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = amount,
            color = color,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 12.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private fun formatContractDate(raw: String): String {
    val clean = raw.take(10)
    val parts = clean.split("-")
    return if (parts.size == 3) "${parts[2]}.${parts[1]}.${parts[0]}" else raw
}
