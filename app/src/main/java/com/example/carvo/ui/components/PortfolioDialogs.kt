package com.example.carvo.ui.components

import androidx.compose.foundation.background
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.carvo.data.model.CloseSaleRequest
import com.example.carvo.data.model.TradeInVehicleInput
import com.example.carvo.data.model.Vehicle
import com.example.carvo.ui.screens.FormDropdownSelector
import com.example.carvo.ui.theme.*
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AddExpenseDialog(
    vehicle: Vehicle,
    onDismiss: () -> Unit,
    onConfirm: (category: String, amount: Double, description: String?) -> Unit
) {
    val formatter = NumberFormat.getNumberInstance(Locale("tr", "TR"))
    var category by remember { mutableStateOf("MEKANIK_BAKIM") }
    var amountStr by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }

    val categories = listOf(
        "MEKANIK_BAKIM" to "Mekanik Bakım",
        "EKSPERTIZ" to "Ekspertiz",
        "KUAFOR" to "Kuaför & Detailing",
        "LASTIK_PARCA" to "Lastik / Parça",
        "NOTER_DIGER" to "Noter & Diğer"
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Default.ReceiptLong, contentDescription = null, tint = CarvoGoldAccent) },
        title = { Text("Masraf Ekle • ${vehicle.plate}", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = CarvoNavyPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Mevcut Toplam Maliyet: ${formatter.format(vehicle.totalCost ?: vehicle.costPrice ?: 0.0)} ₺",
                    fontSize = 12.sp,
                    color = CarvoTextSecondary
                )

                FormDropdownSelector(
                    label = "Masraf Kategorisi",
                    options = categories.map { "${it.second} (${it.first})" },
                    selected = categories.find { it.first == category }?.let { "${it.second} (${it.first})" } ?: categories.first().first,
                    onSelect = { sel ->
                        val found = categories.find { sel.contains(it.first) }
                        if (found != null) category = found.first
                    }
                )

                OutlinedTextField(
                    value = amountStr,
                    onValueChange = { amountStr = it },
                    label = { Text("Masraf Tutarı (₺)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Açıklama (Örn: Periyodik yağ bakımı)") },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = amountStr.toDoubleOrNull()
                    if (amt != null && amt > 0) {
                        onConfirm(category, amt, description.ifBlank { null })
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = CarvoNavyPrimary)
            ) {
                Text("Masrafı Kaydet", color = CarvoCardSurface)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("İptal", color = CarvoTextSecondary) }
        }
    )
}

@Composable
fun UpdatePriceDialog(
    vehicle: Vehicle,
    onDismiss: () -> Unit,
    onConfirm: (Double) -> Unit
) {
    val formatter = NumberFormat.getNumberInstance(Locale("tr", "TR"))
    var priceStr by remember { mutableStateOf(vehicle.price.toLong().toString()) }
    val totalCost = vehicle.totalCost ?: vehicle.costPrice ?: 0.0
    val newPrice = priceStr.toDoubleOrNull() ?: vehicle.price
    val newProfit = newPrice - totalCost

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Default.Edit, contentDescription = null, tint = CarvoGoldAccent) },
        title = { Text("Fiyat Güncelle • ${vehicle.plate}", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = CarvoNavyPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Toplam Maliyet: ${formatter.format(totalCost)} ₺",
                    fontSize = 12.sp,
                    color = CarvoTextSecondary
                )

                OutlinedTextField(
                    value = priceStr,
                    onValueChange = { priceStr = it },
                    label = { Text("Yeni Hedef Satış Fiyatı (₺)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (newProfit >= 0) Color(0xFFE8F5E9) else Color(0xFFFFEBEE),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Tahmini Net Kâr: ${formatter.format(newProfit)} ₺",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = if (newProfit >= 0) Color(0xFF2E7D32) else Color(0xFFC62828),
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val p = priceStr.toDoubleOrNull()
                    if (p != null && p > 0) onConfirm(p)
                },
                colors = ButtonDefaults.buttonColors(containerColor = CarvoGoldAccent)
            ) {
                Text("Fiyatı Güncelle", color = CarvoNavyDark, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("İptal", color = CarvoTextSecondary) }
        }
    )
}

@Composable
fun DepositDialog(
    vehicle: Vehicle,
    onDismiss: () -> Unit,
    onConfirmDeposit: (amount: Double, note: String) -> Unit,
    onOpenSaleClosure: () -> Unit,
    onChangeStatus: (String) -> Unit
) {
    var depositAmount by remember { mutableStateOf((vehicle.depositAmount ?: 50000.0).toLong().toString()) }
    var depositNote by remember { mutableStateOf(vehicle.depositNote ?: "Kapora alındı, noter işlemi bekleniyor.") }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Default.Handshake, contentDescription = null, tint = CarvoGoldAccent) },
        title = { Text("Durum & Satış Kapatma • ${vehicle.plate}", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = CarvoNavyPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // Tek Adımlı Satış Kapatma Akışına Doğrudan Geçiş
                Button(
                    onClick = onOpenSaleClosure,
                    colors = ButtonDefaults.buttonColors(containerColor = CarvoSuccessGreen),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Verified, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("\"Satıldı\" Olarak Kapat (Tek Adımlı)", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }

                HorizontalDivider(color = CarvoBorder)
                Text("Veya Kapora Alındı İşaretle:", fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = CarvoNavyPrimary)

                OutlinedTextField(
                    value = depositAmount,
                    onValueChange = { depositAmount = it },
                    label = { Text("Kapora Tutarı (₺)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = depositNote,
                    onValueChange = { depositNote = it },
                    label = { Text("Kapora Notu") },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                if (vehicle.status == "PREPARATION" || vehicle.status == "RESERVED") {
                    OutlinedButton(
                        onClick = { onChangeStatus("ACTIVE") },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Aracı Tekrar \"Satışta\" Yap", fontSize = 12.sp, color = CarvoNavyPrimary)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = depositAmount.toDoubleOrNull() ?: 0.0
                    onConfirmDeposit(amt, depositNote)
                },
                colors = ButtonDefaults.buttonColors(containerColor = CarvoWarningOrange)
            ) {
                Text("Kaporalı İşaretle", color = Color.White, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Kapat", color = CarvoTextSecondary) }
        }
    )
}

@Composable
fun CloseSaleDialog(
    vehicle: Vehicle,
    onDismiss: () -> Unit,
    onConfirmSale: (CloseSaleRequest) -> Unit
) {
    val formatter = NumberFormat.getNumberInstance(Locale("tr", "TR"))
    val today = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }

    var soldPriceStr by remember { mutableStateOf(vehicle.price.toLong().toString()) }
    var buyerName by remember { mutableStateOf("") }
    var buyerPhone by remember { mutableStateOf("") }
    var paymentMethod by remember { mutableStateOf("CASH_TRANSFER") } // CASH_TRANSFER, CREDIT, TRADE_IN_CASH, INSTALLMENT
    var remainingBalanceStr by remember { mutableStateOf("0") }
    var soldDate by remember { mutableStateOf(today) }
    var notaryNote by remember { mutableStateOf("") }

    // Takas Aracı Bilgileri
    var addTradeInVehicle by remember { mutableStateOf(true) }
    var tradePlate by remember { mutableStateOf("") }
    var tradeBrand by remember { mutableStateOf("") }
    var tradeModel by remember { mutableStateOf("") }
    var tradeYear by remember { mutableStateOf("2020") }
    var tradeKm by remember { mutableStateOf("65000") }
    var tradeCost by remember { mutableStateOf("950000") }

    val totalCost = vehicle.totalCost ?: vehicle.costPrice ?: 0.0
    val soldPrice = soldPriceStr.toDoubleOrNull() ?: 0.0
    val liveNetProfit = soldPrice - totalCost
    val liveMarginPct = if (totalCost > 0) (liveNetProfit / totalCost) * 100.0 else 0.0

    val paymentOptions = listOf(
        "CASH_TRANSFER" to "Nakit / Havale",
        "CREDIT" to "Taşıt Kredisi",
        "TRADE_IN_CASH" to "Takas + Nakit",
        "INSTALLMENT" to "Vadeli / Bakiye"
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Default.Sell, contentDescription = null, tint = CarvoSuccessGreen) },
        title = {
            Text(
                text = "Satış Kapatma • ${vehicle.brand} ${vehicle.seriesModel}",
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = CarvoNavyPrimary
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // 1. Gerçekleşen Satış Fiyatı ve Anlık Net Kâr
                OutlinedTextField(
                    value = soldPriceStr,
                    onValueChange = { soldPriceStr = it },
                    label = { Text("1. Gerçekleşen Satış Fiyatı (₺)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (liveNetProfit >= 0) Color(0xFFE8F5E9) else Color(0xFFFFEBEE),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = "Toplam Maliyet (Alış + Masraf): ${formatter.format(totalCost)} ₺",
                            fontSize = 11.sp,
                            color = CarvoNavyPrimary
                        )
                        Text(
                            text = "Anlık Net Kâr / Zarar: ${formatter.format(liveNetProfit)} ₺ (%${String.format(Locale.US, "%.1f", liveMarginPct)})",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = if (liveNetProfit >= 0) Color(0xFF2E7D32) else Color(0xFFC62828)
                        )
                    }
                }

                // 2. Alıcı Bilgisi
                OutlinedTextField(
                    value = buyerName,
                    onValueChange = { buyerName = it },
                    label = { Text("2. Alıcı Ad Soyad (Zorunlu)") },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = buyerPhone,
                    onValueChange = { buyerPhone = it },
                    label = { Text("Alıcı Telefon Numarası") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                // 3. Ödeme Yöntemi
                Text("3. Ödeme Yöntemi", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = CarvoNavyPrimary)
                paymentOptions.chunked(2).forEach { pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        pair.forEach { (key, label) ->
                            FilterChip(
                                selected = paymentMethod == key,
                                onClick = { paymentMethod = key },
                                label = { Text(label, fontSize = 11.sp) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                if (paymentMethod == "INSTALLMENT") {
                    OutlinedTextField(
                        value = remainingBalanceStr,
                        onValueChange = { remainingBalanceStr = it },
                        label = { Text("Vadeli / Kalan Bakiye (₺)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (paymentMethod == "TRADE_IN_CASH") {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = CarvoBackground,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(checked = addTradeInVehicle, onCheckedChange = { addTradeInVehicle = it })
                                Text("Takasla Alınan Aracı Yeni Stok Kaydı Olarak Aç", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = CarvoNavyPrimary)
                            }
                            if (addTradeInVehicle) {
                                OutlinedTextField(value = tradePlate, onValueChange = { tradePlate = it.uppercase() }, label = { Text("Takas Plaka", fontSize = 11.sp) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    OutlinedTextField(value = tradeBrand, onValueChange = { tradeBrand = it }, label = { Text("Marka", fontSize = 11.sp) }, singleLine = true, modifier = Modifier.weight(1f))
                                    OutlinedTextField(value = tradeModel, onValueChange = { tradeModel = it }, label = { Text("Model", fontSize = 11.sp) }, singleLine = true, modifier = Modifier.weight(1f))
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    OutlinedTextField(value = tradeYear, onValueChange = { tradeYear = it }, label = { Text("Yıl", fontSize = 11.sp) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                                    OutlinedTextField(value = tradeCost, onValueChange = { tradeCost = it }, label = { Text("Takas Alış (₺)", fontSize = 11.sp) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }

                // 4. Satış Tarihi & Noter Notu
                OutlinedTextField(
                    value = soldDate,
                    onValueChange = { soldDate = it },
                    label = { Text("4. Satış Tarihi (YYYY-AA-GG)") },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notaryNote,
                    onValueChange = { notaryNote = it },
                    label = { Text("Noter / Devir Notu") },
                    placeholder = { Text("Örn: Beşiktaş 4. Noter Yevmiye No: ...") },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val sPrice = soldPriceStr.toDoubleOrNull() ?: 0.0
                    if (sPrice <= 0 || buyerName.isBlank()) return@Button
                    val tradeObj = if (paymentMethod == "TRADE_IN_CASH" && addTradeInVehicle && tradePlate.isNotBlank() && tradeBrand.isNotBlank()) {
                        TradeInVehicleInput(
                            plate = tradePlate.trim(),
                            brand = tradeBrand.trim(),
                            seriesModel = tradeModel.ifBlank { "Takas Aracı" },
                            year = tradeYear.toIntOrNull() ?: 2020,
                            km = tradeKm.toIntOrNull() ?: 60000,
                            costPrice = tradeCost.toDoubleOrNull() ?: 900000.0
                        )
                    } else null

                    onConfirmSale(
                        CloseSaleRequest(
                            soldPrice = sPrice,
                            buyerName = buyerName.trim(),
                            buyerPhone = buyerPhone.ifBlank { null },
                            paymentMethod = paymentMethod,
                            remainingBalance = if (paymentMethod == "INSTALLMENT") remainingBalanceStr.toDoubleOrNull() ?: 0.0 else 0.0,
                            soldAt = soldDate,
                            notaryNote = notaryNote.ifBlank { null },
                            tradeInVehicle = tradeObj
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = CarvoSuccessGreen)
            ) {
                Text("Satışı Kapat ve Kaydet", color = Color.White, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("İptal", color = CarvoTextSecondary) }
        }
    )
}

@Composable
fun SoldVehicleArchiveDialog(
    vehicle: Vehicle,
    onDismiss: () -> Unit
) {
    val formatter = NumberFormat.getNumberInstance(Locale("tr", "TR"))
    val expertiseMap: Map<String, String> = remember(vehicle.expertiseJson) {
        if (vehicle.expertiseJson.isNullOrBlank()) emptyMap()
        else try {
            val type = object : TypeToken<Map<String, String>>() {}.type
            Gson().fromJson(vehicle.expertiseJson, type) ?: emptyMap()
        } catch (_: Exception) {
            emptyMap()
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Default.FolderCopy, contentDescription = null, tint = CarvoGoldAccent) },
        title = {
            Text("Arşiv Fişi • ${vehicle.plate}", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = CarvoNavyPrimary)
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Noter / Devir Kaydı", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = CarvoNavyPrimary)
                Text(vehicle.notaryNote ?: "Noter satış devri tamamlanmıştır.", fontSize = 12.sp, color = CarvoTextSecondary)

                HorizontalDivider(color = CarvoBorder)
                Text("Masraf Fişleri (${vehicle.expenses?.size ?: 0})", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = CarvoNavyPrimary)
                if (vehicle.expenses.isNullOrEmpty()) {
                    Text("Ek masraf fişi bulunmuyor.", fontSize = 12.sp, color = CarvoTextSecondary)
                } else {
                    vehicle.expenses.forEach { exp ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${exp.category}: ${exp.description ?: "-"}", fontSize = 11.sp, color = CarvoNavyPrimary, modifier = Modifier.weight(1f))
                            Text("${formatter.format(exp.amount)} ₺", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = CarvoNavyPrimary)
                        }
                    }
                }

                HorizontalDivider(color = CarvoBorder)
                Text("Tramer & Ekspertiz Özeti", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = CarvoNavyPrimary)
                Text("Tramer: ${formatter.format(vehicle.tramerAmount)} ₺ • ${vehicle.damageStatus ?: "Hatasız"}", fontSize = 12.sp, color = CarvoTextSecondary)
                expertiseMap.forEach { (part, status) ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(part, fontSize = 11.sp, color = CarvoNavyPrimary)
                        Text(status, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = if (status == "ORIJINAL") CarvoSuccessGreen else CarvoWarningOrange)
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss, colors = ButtonDefaults.buttonColors(containerColor = CarvoNavyPrimary)) {
                Text("Kapat", color = CarvoCardSurface)
            }
        }
    )
}
