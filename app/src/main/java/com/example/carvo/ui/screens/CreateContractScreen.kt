package com.example.carvo.ui.screens

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.carvo.data.model.Contract
import com.example.carvo.data.model.CreateContractRequest
import com.example.carvo.data.util.ContractPdfHelper
import com.example.carvo.ui.theme.*
import com.example.carvo.ui.viewmodel.CarvoViewModel
import java.text.NumberFormat

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateContractScreen(
    viewModel: CarvoViewModel,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val vehicles by viewModel.vehicles.collectAsState()
    var currentStep by remember { mutableStateOf(1) } // 1..4

    // Adım 1: Taraf Bilgileri
    val sellerName = "Carvo Otomotiv A.Ş."
    val sellerTaxNo = "9870123456"
    val pendingDraft by viewModel.pendingContractDraft.collectAsState()

    var buyerName by remember { mutableStateOf(pendingDraft?.buyerName ?: "") }
    var buyerTc by remember { mutableStateOf("") }
    var buyerPhone by remember { mutableStateOf(pendingDraft?.buyerPhone ?: "") }
    var buyerAddress by remember { mutableStateOf("") }

    // Adım 2: Araç & Bedel
    var selectedVehicleId by remember { mutableStateOf(pendingDraft?.vehicleId ?: "") }
    var contractPrice by remember { mutableStateOf(pendingDraft?.contractPrice?.toLong()?.toString() ?: "") }
    var selectedPaymentMethod by remember { mutableStateOf("EFT") } // CASH, EFT, CREDIT, OTHER
    var depositAmount by remember { mutableStateOf(if (pendingDraft != null) "0" else "50000") }
    var deliveryDate by remember { mutableStateOf("2026-12-20") }

    LaunchedEffect(pendingDraft) {
        pendingDraft?.let { draft ->
            buyerName = draft.buyerName
            buyerPhone = draft.buyerPhone ?: ""
            buyerTc = ""
            buyerAddress = ""
            selectedVehicleId = draft.vehicleId
            contractPrice = draft.contractPrice.toLong().toString()
            depositAmount = "0"
        }
    }

    LaunchedEffect(vehicles) {
        if (vehicles.isNotEmpty() && selectedVehicleId.isBlank()) {
            selectedVehicleId = vehicles.first().id
            contractPrice = vehicles.first().price.toInt().toString()
        }
    }

    // Adım 3: Şartlar ve Hükümler
    var agreeAppraisal by remember { mutableStateOf(true) }
    var agreeKmGuarantee by remember { mutableStateOf(true) }
    var agreeKvkk by remember { mutableStateOf(true) }

    // Sonuç Durumu
    var isSubmitting by remember { mutableStateOf(false) }
    var createdContract by remember { mutableStateOf<Contract?>(null) }

    val paymentOptions = listOf(
        "Nakit" to "CASH",
        "Banka Havalesi / EFT" to "EFT",
        "Taşıt Kredisi" to "CREDIT",
        "Diğer" to "OTHER"
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "4 Adımlı Dijital Sözleşme Hazırla",
                        fontWeight = FontWeight.Bold,
                        color = CarvoCardSurface
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = "Geri",
                            tint = CarvoCardSurface
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = CarvoNavyPrimary)
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(CarvoBackground)
        ) {
            // STEPPER BAŞLIĞI
            ContractStepperHeader(currentStep = currentStep)

            // FORM İÇERİĞİ
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp)
            ) {
                if (createdContract != null) {
                    // BAŞARI VE SÖZLEŞME İMZALANDI GÖRÜNÜMÜ
                    ContractSuccessCard(
                        contract = createdContract!!,
                        onDone = onNavigateBack
                    )
                } else {
                    when (currentStep) {
                        1 -> {
                            // ADIM 1: TARAF BİLGİLERİ
                            Text("1. Adım: Satıcı ve Alıcı Bilgileri", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = CarvoNavyPrimary)
                            Spacer(modifier = Modifier.height(12.dp))

                            // Sabit Satıcı Kartı
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(containerColor = CarvoCardSurface)
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Text("Satıcı Bilgileri (Resmi Bayi)", fontSize = 12.sp, color = CarvoTextSecondary)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(sellerName, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = CarvoNavyPrimary)
                                    Text("Vergi Kimlik No: $sellerTaxNo", fontSize = 12.sp, color = CarvoNavyLight)
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            Text("Alıcı (Müşteri) Bilgileri", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = CarvoNavyPrimary)
                            Spacer(modifier = Modifier.height(8.dp))

                            FormTextField(
                                value = buyerName,
                                onValueChange = { buyerName = it },
                                label = "Alıcı Adı & Soyadı",
                                placeholder = "Örn: Mehmet Demir"
                            )

                            FormTextField(
                                value = buyerTc,
                                onValueChange = { buyerTc = it },
                                label = "Alıcı 11 Haneli T.C. Kimlik No",
                                keyboardType = KeyboardType.Number,
                                placeholder = "11 Haneli T.C. Kimlik No"
                            )

                            FormTextField(
                                value = buyerPhone,
                                onValueChange = { buyerPhone = it },
                                label = "İletişim Telefon Numarası",
                                keyboardType = KeyboardType.Phone
                            )

                            FormTextField(
                                value = buyerAddress,
                                onValueChange = { buyerAddress = it },
                                label = "Tebligat Adresi",
                                placeholder = "İlçe / İl"
                            )
                        }

                        2 -> {
                            // ADIM 2: ARAÇ & BEDEL BİLGİLERİ
                            Text("2. Adım: Araç Seçimi & Finansal Bedel", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = CarvoNavyPrimary)
                            Spacer(modifier = Modifier.height(12.dp))

                            // Araç Dropdown
                            FormDropdownSelector(
                                label = "Satışı Yapılacak Araç",
                                options = vehicles.map { "${it.brand} ${it.seriesModel} (${it.plate}) - ${NumberFormat.getIntegerInstance().format(it.price)} ₺" },
                                selected = vehicles.find { it.id == selectedVehicleId }?.let { "${it.brand} ${it.seriesModel} (${it.plate})" }
                                    ?: if (vehicles.isNotEmpty()) "${vehicles.first().brand} ${vehicles.first().seriesModel} (${vehicles.first().plate})" else "Araç Yok",
                                onSelect = { selectedStr ->
                                    val matched = vehicles.find { selectedStr.contains(it.plate) }
                                    if (matched != null) {
                                        selectedVehicleId = matched.id
                                        contractPrice = matched.price.toInt().toString()
                                    }
                                }
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                FormTextField(
                                    value = contractPrice,
                                    onValueChange = { contractPrice = it },
                                    label = "Sözleşme Bedeli (₺)",
                                    keyboardType = KeyboardType.Number,
                                    modifier = Modifier.weight(1f)
                                )
                                FormTextField(
                                    value = depositAmount,
                                    onValueChange = { depositAmount = it },
                                    label = "Alınan Kapora (₺)",
                                    keyboardType = KeyboardType.Number,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            // Kalan Tutar Bilgisi
                            val priceNum = contractPrice.toDoubleOrNull() ?: 0.0
                            val depNum = depositAmount.toDoubleOrNull() ?: 0.0
                            val remaining = (priceNum - depNum).coerceAtLeast(0.0)

                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = CarvoGoldAccent.copy(alpha = 0.15f),
                                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Devir Sırasında Ödenecek Kalan Bakiye:", fontSize = 12.sp, color = CarvoNavyPrimary)
                                    Text("${NumberFormat.getIntegerInstance().format(remaining)} ₺", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = CarvoNavyPrimary)
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Text("Ödeme Yöntemi Seçimi", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = CarvoNavyPrimary)
                            Spacer(modifier = Modifier.height(6.dp))

                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                paymentOptions.forEach { (label, key) ->
                                    val isSelected = selectedPaymentMethod == key
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (isSelected) CarvoNavyPrimary else CarvoCardSurface,
                                        border = androidx.compose.foundation.BorderStroke(1.dp, if (isSelected) CarvoGoldAccent else CarvoBorder),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { selectedPaymentMethod = key }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            RadioButton(
                                                selected = isSelected,
                                                onClick = { selectedPaymentMethod = key },
                                                colors = RadioButtonDefaults.colors(selectedColor = CarvoGoldAccent)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = label,
                                                color = if (isSelected) CarvoCardSurface else CarvoNavyPrimary,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                                fontSize = 13.sp
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))
                            FormTextField(
                                value = deliveryDate,
                                onValueChange = { deliveryDate = it },
                                label = "Planlanan Noter & Teslim Tarihi",
                                placeholder = "YYYY-AA-GG"
                            )
                        }

                        3 -> {
                            // ADIM 3: ŞARTLAR VE HUKUKİ HÜKÜMLER
                            Text("3. Adım: Sözleşme Şartları & Onaylar", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = CarvoNavyPrimary)
                            Spacer(modifier = Modifier.height(12.dp))

                            ContractClauseCheckbox(
                                title = "Ekspertiz ve Muayene Güvencesi",
                                description = "Alıcı, aracı TSE onaylı kurumsal ekspertiz raporu ve fiziki showroom kontrolü ile teslim almayı kabul eder.",
                                checked = agreeAppraisal,
                                onCheckedChange = { agreeAppraisal = it }
                            )

                            ContractClauseCheckbox(
                                title = "Kilometre ve Tramer Taahhüdü",
                                description = "Satıcı Carvo Otomotiv, araç kilometresinin ve tramer hasar kaydının beyan edildiği gibi olduğunu garanti eder.",
                                checked = agreeKmGuarantee,
                                onCheckedChange = { agreeKmGuarantee = it }
                            )

                            ContractClauseCheckbox(
                                title = "Kapora & Fesih Hükümleri",
                                description = "Noter devri gerçekleşene kadar araç alıcı adına rezerve edilmiş olup, sözleşmeden vazgeçilmesi halinde mevzuat hükümleri uygulanır.",
                                checked = agreeKvkk,
                                onCheckedChange = { agreeKvkk = it }
                            )
                        }

                        4 -> {
                            // ADIM 4: ÖNİZLEME & İMZA
                            Text("4. Adım: Dijital Önizleme ve E-İmza", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = CarvoNavyPrimary)
                            Spacer(modifier = Modifier.height(12.dp))

                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = CarvoCardSurface),
                                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("OTO SATIŞ SÖZLEŞMESİ", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = CarvoNavyPrimary)
                                        Text("Önizleme", color = CarvoGoldAccent, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    }
                                    Divider(modifier = Modifier.padding(vertical = 8.dp), color = CarvoBorder)

                                    SummaryRow("Satıcı Bayi", sellerName)
                                    SummaryRow("Alıcı Adı", buyerName)
                                    SummaryRow("Alıcı T.C. No", buyerTc)
                                    SummaryRow("Ödeme Şekli", selectedPaymentMethod)
                                    SummaryRow("Toplam Satış Bedeli", "$contractPrice ₺")
                                    SummaryRow("Tahsil Edilen Kapora", "$depositAmount ₺")
                                    SummaryRow("Teslimat Tarihi", deliveryDate)
                                }
                            }
                        }
                    }
                }
            }

            // ALT GEÇİŞ BUTONLARI (createdContract null ise göster)
            if (createdContract == null) {
                Surface(
                    color = CarvoCardSurface,
                    shadowElevation = 8.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        if (currentStep > 1) {
                            OutlinedButton(
                                onClick = { currentStep-- },
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("← Geri", color = CarvoNavyPrimary)
                            }
                        } else {
                            Spacer(modifier = Modifier.width(1.dp))
                        }

                        if (currentStep < 4) {
                            Button(
                                onClick = {
                                    if (currentStep == 1) {
                                        if (buyerName.isBlank() || buyerTc.length != 11) {
                                            Toast.makeText(context, "Lütfen alıcı adı ve 11 haneli T.C. kimlik numarasını giriniz", Toast.LENGTH_SHORT).show()
                                            return@Button
                                        }
                                    }
                                    currentStep++
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = CarvoGoldAccent),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("İleri →", color = CarvoNavyDark, fontWeight = FontWeight.Bold)
                            }
                        } else {
                            Button(
                                onClick = {
                                    if (!agreeAppraisal || !agreeKmGuarantee || !agreeKvkk) {
                                        Toast.makeText(context, "Lütfen tüm sözleşme şartlarını onaylayınız", Toast.LENGTH_SHORT).show()
                                        return@Button
                                    }

                                    isSubmitting = true
                                    val req = CreateContractRequest(
                                        contractType = "SALE",
                                        sellerName = sellerName,
                                        sellerTaxTc = sellerTaxNo,
                                        buyerName = buyerName,
                                        buyerTc = buyerTc,
                                        vehicleId = selectedVehicleId,
                                        totalPrice = contractPrice.toDoubleOrNull() ?: 1780000.0,
                                        paymentMethod = selectedPaymentMethod,
                                        depositAmount = depositAmount.toDoubleOrNull() ?: 0.0,
                                        deliveryDate = deliveryDate
                                    )

                                    viewModel.createContract(req) { success, msg, contract ->
                                        isSubmitting = false
                                        Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                                        if (success && contract != null) {
                                            createdContract = contract
                                        }
                                    }
                                },
                                enabled = !isSubmitting,
                                colors = ButtonDefaults.buttonColors(containerColor = CarvoNavyPrimary),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                if (isSubmitting) {
                                    CircularProgressIndicator(color = CarvoGoldAccent, modifier = Modifier.size(20.dp))
                                } else {
                                    Icon(Icons.Default.BorderColor, contentDescription = null, tint = CarvoGoldAccent)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Sözleşmeyi İmzala & Oluştur", color = CarvoCardSurface, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ContractStepperHeader(currentStep: Int) {
    Surface(color = CarvoCardSurface, tonalElevation = 2.dp) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val steps = listOf("1. Taraflar", "2. Bedel", "3. Şartlar", "4. İmza")
            steps.forEachIndexed { index, title ->
                val stepNum = index + 1
                val isCompleted = stepNum < currentStep
                val isCurrent = stepNum == currentStep

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .background(
                                color = when {
                                    isCurrent -> CarvoGoldAccent
                                    isCompleted -> CarvoSuccessGreen
                                    else -> CarvoBorder
                                },
                                shape = androidx.compose.foundation.shape.CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isCompleted) {
                            Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        } else {
                            Text(
                                text = "$stepNum",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isCurrent) CarvoNavyDark else CarvoTextSecondary
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = title,
                        fontSize = 10.sp,
                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                        color = if (isCurrent) CarvoNavyPrimary else CarvoTextSecondary
                    )
                }
            }
        }
    }
}

@Composable
fun ContractClauseCheckbox(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = CarvoCardSurface)
    ) {
        Row(
            modifier = Modifier
                .padding(12.dp)
                .clickable { onCheckedChange(!checked) },
            verticalAlignment = Alignment.Top
        ) {
            Checkbox(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = CheckboxDefaults.colors(checkedColor = CarvoGoldAccent)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Text(title, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = CarvoNavyPrimary)
                Spacer(modifier = Modifier.height(2.dp))
                Text(description, fontSize = 11.sp, color = CarvoTextSecondary)
            }
        }
    }
}

@Composable
fun ContractSuccessCard(
    contract: Contract,
    onDone: () -> Unit
) {
    val context = LocalContext.current

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = CarvoCardSurface),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(60.dp)
                    .background(CarvoSuccessGreen.copy(alpha = 0.15f), androidx.compose.foundation.shape.CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = CarvoSuccessGreen, modifier = Modifier.size(36.dp))
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "Sözleşme Başarıyla İmzalandı!",
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = CarvoNavyPrimary
            )
            Text(
                text = "Sözleşme No: ${contract.contractNo}",
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                color = CarvoGoldAccent
            )

            Divider(modifier = Modifier.padding(vertical = 14.dp), color = CarvoBorder)

            SummaryRow("Alıcı Adı", contract.buyerName)
            SummaryRow("Alıcı T.C. No", contract.buyerTc)
            SummaryRow("Toplam Bedel", "${NumberFormat.getIntegerInstance().format(contract.totalPrice)} ₺")
            SummaryRow("Ödeme Yöntemi", contract.paymentMethod)
            SummaryRow("Teslim Tarihi", contract.deliveryDate)

            Spacer(modifier = Modifier.height(18.dp))

            // PDF İndir & Paylaş Butonları
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        ContractPdfHelper.openContractPdf(context, contract)
                    },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.PictureAsPdf, contentDescription = null, tint = CarvoNavyPrimary, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("PDF İndir & Aç", color = CarvoNavyPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = {
                        ContractPdfHelper.shareContractPdf(context, contract)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CarvoNavyPrimary),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, tint = CarvoGoldAccent, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Paylaş", color = CarvoCardSurface, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            TextButton(onClick = onDone) {
                Text("Portföye Dön", color = CarvoNavyLight, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
