package com.example.carvo.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import com.example.carvo.data.model.VehicleSummary
import com.example.carvo.data.util.ArchiveExportHelper
import com.example.carvo.data.util.ExportedFileResult
import com.example.carvo.ui.theme.*
import com.example.carvo.ui.viewmodel.CarvoViewModel
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ValuationScreen(
    viewModel: CarvoViewModel,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val result by viewModel.valuationResult.collectAsState()
    var brand by remember { mutableStateOf("Volkswagen") }
    var model by remember { mutableStateOf("Tiguan 1.5 TSI") }
    var year by remember { mutableStateOf("2022") }
    var km by remember { mutableStateOf("38000") }
    var damage by remember { mutableStateOf("Hatasız / Boyasız") }
    var loading by remember { mutableStateOf(false) }

    val formatter = NumberFormat.getNumberInstance(Locale("tr", "TR"))

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Yapay Zeka Araç Değerleme", fontWeight = FontWeight.Bold, color = CarvoCardSurface) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) { Icon(Icons.Default.ArrowBack, contentDescription = "Geri", tint = CarvoCardSurface) }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = CarvoNavyPrimary)
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).background(CarvoBackground).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = CarvoCardSurface)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Araç Bilgilerini Girin", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = CarvoNavyPrimary)
                    FormTextField(brand, { brand = it }, "Marka")
                    FormTextField(model, { model = it }, "Model / Paket")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FormTextField(year, { year = it }, "Yıl", keyboardType = KeyboardType.Number, modifier = Modifier.weight(1f))
                        FormTextField(km, { km = it }, "KM", keyboardType = KeyboardType.Number, modifier = Modifier.weight(1f))
                    }
                    FormDropdownSelector(
                        label = "Hasar Durumu",
                        options = listOf("Hatasız / Boyasız", "1-2 Parça Boyalı", "Değişen Parça Var"),
                        selected = damage,
                        onSelect = { damage = it }
                    )

                    Button(
                        onClick = {
                            loading = true
                            viewModel.calculateValuation(
                                brand,
                                model,
                                year.toIntOrNull() ?: 2022,
                                km.toIntOrNull() ?: 40000,
                                damage
                            ) { ok, msg ->
                                loading = false
                                if (!ok) Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                            }
                        },
                        enabled = !loading,
                        colors = ButtonDefaults.buttonColors(containerColor = CarvoNavyPrimary),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text(if (loading) "Hesaplanıyor..." else "Piyasa Değerini Hesapla", color = CarvoCardSurface, fontWeight = FontWeight.Bold)
                    }
                }
            }

            result?.let { res ->
                Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = CarvoNavyPrimary)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Tahmini Piyasa Değeri", color = CarvoGoldAccent, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text("${formatter.format(res.estimatedAvg)} ₺", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 24.sp)
                        Text("Bant: ${formatter.format(res.estimatedMin)} ₺ — ${formatter.format(res.estimatedMax)} ₺", color = CarvoGoldLight, fontSize = 12.sp)
                        Text("Talep Endeksi: ${res.demandIndex}/10 • Likidite: ${res.marketLiquidityDays ?: 14} gün", color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp)
                        res.aiSummaryNote?.let { Text(it, color = Color.White.copy(alpha = 0.75f), fontSize = 11.sp) }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoanCalculatorScreen(
    viewModel: CarvoViewModel,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val sim by viewModel.loanSimulation.collectAsState()
    var priceStr by remember { mutableStateOf("1850000") }
    var downStr by remember { mutableStateOf("650000") }
    var months by remember { mutableStateOf(36) }
    var rateStr by remember { mutableStateOf("3.49") }
    var loading by remember { mutableStateOf(false) }

    val formatter = NumberFormat.getNumberInstance(Locale("tr", "TR"))

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Taşıt Kredisi Simülasyonu", fontWeight = FontWeight.Bold, color = CarvoCardSurface) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) { Icon(Icons.Default.ArrowBack, contentDescription = "Geri", tint = CarvoCardSurface) }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = CarvoNavyPrimary)
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).background(CarvoBackground).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = CarvoCardSurface)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    FormTextField(priceStr, { priceStr = it }, "Araç Satış Fiyatı (₺)", keyboardType = KeyboardType.Number)
                    FormTextField(downStr, { downStr = it }, "Peşinat Tutarı (₺)", keyboardType = KeyboardType.Number)
                    Text("Vade (Ay)", fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = CarvoNavyPrimary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(12, 24, 36, 48).forEach { m ->
                            FilterChip(selected = months == m, onClick = { months = m }, label = { Text("$m Ay", fontSize = 11.sp) })
                        }
                    }
                    FormTextField(rateStr, { rateStr = it }, "Aylık Faiz Oranı (%)", keyboardType = KeyboardType.Decimal)

                    Button(
                        onClick = {
                            loading = true
                            viewModel.simulateLoan(
                                priceStr.toDoubleOrNull() ?: 1500000.0,
                                downStr.toDoubleOrNull() ?: 400000.0,
                                months,
                                rateStr.replace(",", ".").toDoubleOrNull() ?: 3.49
                            ) { ok, msg ->
                                loading = false
                                if (!ok) Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                            }
                        },
                        enabled = !loading,
                        colors = ButtonDefaults.buttonColors(containerColor = CarvoGoldAccent),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text(if (loading) "Hesaplanıyor..." else "Ödeme Planını Hesapla", color = CarvoNavyDark, fontWeight = FontWeight.Bold)
                    }
                }
            }

            sim?.let { res ->
                Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = CarvoNavyPrimary)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Aylık Taksit Tutarı", color = CarvoGoldAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Text("${formatter.format(res.monthlyInstallment)} ₺ / ay", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
                        HorizontalDivider(color = Color.White.copy(alpha = 0.2f), modifier = Modifier.padding(vertical = 4.dp))
                        Text("Kredi Tutarı: ${formatter.format(res.loanAmount)} ₺ (${res.termMonths} Ay)", color = Color.White, fontSize = 12.sp)
                        Text("Toplam Geri Ödeme: ${formatter.format(res.totalPayment)} ₺", color = CarvoGoldLight, fontSize = 12.sp)
                        Text("Toplam Faiz Yükü: ${formatter.format(res.totalInterest)} ₺", color = Color.White.copy(alpha = 0.75f), fontSize = 11.sp)
                    }
                }
            }
        }
    }
}

private data class ChatBubble(
    val isUser: Boolean,
    val text: String,
    val vehicles: List<VehicleSummary> = emptyList()
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiAdvisorScreen(
    viewModel: CarvoViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToVehicleDetail: (String) -> Unit
) {
    val formatter = NumberFormat.getNumberInstance(Locale("tr", "TR"))
    val messages = remember {
        mutableStateListOf(
            ChatBubble(
                isUser = false,
                text = "Merhaba! Ben Carvo e-Danışman Yapay Zeka asistanınızım. Showroom araçları, kredi oranları veya test sürüşü hakkında soru sorabilirsiniz."
            )
        )
    }
    var input by remember { mutableStateOf("") }
    var sending by remember { mutableStateOf(false) }

    fun send(prompt: String) {
        if (prompt.isBlank() || sending) return
        messages.add(ChatBubble(isUser = true, text = prompt))
        input = ""
        sending = true
        viewModel.sendAiMessage(prompt) { res, err ->
            sending = false
            if (res != null) {
                messages.add(ChatBubble(isUser = false, text = res.reply, vehicles = res.recommendedVehicles))
            } else {
                messages.add(ChatBubble(isUser = false, text = err ?: "Bağlantı sağlanamadı."))
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("e-Danışman Yapay Zeka", fontWeight = FontWeight.Bold, color = CarvoCardSurface) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) { Icon(Icons.Default.ArrowBack, contentDescription = "Geri", tint = CarvoCardSurface) }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = CarvoNavyPrimary)
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding).background(CarvoBackground)) {
            LazyColumn(
                modifier = Modifier.weight(1f).padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(messages) { msg ->
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = if (msg.isUser) Alignment.End else Alignment.Start
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (msg.isUser) CarvoNavyPrimary else CarvoCardSurface,
                            tonalElevation = 1.dp,
                            modifier = Modifier.widthIn(max = 310.dp)
                        ) {
                            Text(
                                text = msg.text,
                                color = if (msg.isUser) CarvoCardSurface else CarvoNavyPrimary,
                                fontSize = 13.sp,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                        msg.vehicles.forEach { v ->
                            Spacer(modifier = Modifier.height(6.dp))
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = CarvoGoldAccent.copy(alpha = 0.16f),
                                modifier = Modifier.widthIn(max = 290.dp).clickable { onNavigateToVehicleDetail(v.id) }
                            ) {
                                Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.DirectionsCar, contentDescription = null, tint = CarvoNavyPrimary, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${v.brand} ${v.seriesModel}", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = CarvoNavyPrimary)
                                        Text("${v.plate} • ${formatter.format(v.price ?: 0.0)} ₺", fontSize = 11.sp, color = CarvoTextSecondary)
                                    }
                                    Icon(Icons.Default.ChevronRight, contentDescription = null, tint = CarvoNavyPrimary)
                                }
                            }
                        }
                    }
                }
            }

            Row(modifier = Modifier.padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                AssistChip(onClick = { send("Bütçeme uygun SUV araç öner") }, label = { Text("SUV Öner", fontSize = 11.sp) })
                AssistChip(onClick = { send("Kredi taksit oranları nedir?") }, label = { Text("Kredi", fontSize = 11.sp) })
                AssistChip(onClick = { send("Test sürüşü randevusu") }, label = { Text("Randevu", fontSize = 11.sp) })
            }

            Row(
                modifier = Modifier.fillMaxWidth().background(CarvoCardSurface).padding(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    placeholder = { Text("Sorunuzu yazın...", fontSize = 13.sp) },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                IconButton(
                    onClick = { send(input) },
                    enabled = !sending,
                    modifier = Modifier.background(CarvoGoldAccent, RoundedCornerShape(12.dp))
                ) {
                    Icon(Icons.Default.Send, contentDescription = "Gönder", tint = CarvoNavyDark)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SalesAnalysisScreen(
    viewModel: CarvoViewModel,
    onNavigateBack: () -> Unit
) {
    val sales by viewModel.salesAnalytics.collectAsState()
    val formatter = NumberFormat.getNumberInstance(Locale("tr", "TR"))

    LaunchedEffect(Unit) { viewModel.fetchSalesAnalytics() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Galeri Satış Analizi", fontWeight = FontWeight.Bold, color = CarvoCardSurface) },
                navigationIcon = { IconButton(onClick = onNavigateBack) { Icon(Icons.Default.ArrowBack, contentDescription = "Geri", tint = CarvoCardSurface) } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = CarvoNavyPrimary)
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding).background(CarvoBackground).verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (sales == null) {
                Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = CarvoGoldAccent)
                }
            } else {
                val s = sales!!
                Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = CarvoNavyPrimary)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Toplam Kapanan Satış Cirosu", color = CarvoGoldAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Text("${formatter.format(s.monthlyTurnover)} ₺", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
                        Text("${s.monthlySalesCount} Araç • Ort. Satış Süresi: ${s.averageDaysToSell} gün • Ort. Kâr Marjı: %${s.profitMarginAverage}", color = CarvoGoldLight, fontSize = 12.sp)
                    }
                }
                Text("En Çok Satan Markalar", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = CarvoNavyPrimary)
                s.topSellingBrands.forEach { b ->
                    Card(shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = CarvoCardSurface), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(b.brand, fontWeight = FontWeight.Bold, color = CarvoNavyPrimary)
                                Text("${b.count} Satış (%${b.sharePercent})", fontWeight = FontWeight.SemiBold, color = CarvoGoldAccent)
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            LinearProgressIndicator(
                                progress = { (b.sharePercent / 100f).coerceIn(0f, 1f) },
                                color = CarvoGoldAccent,
                                trackColor = CarvoBackground,
                                modifier = Modifier.fillMaxWidth().height(8.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MarketAnalysisScreen(
    viewModel: CarvoViewModel,
    onNavigateBack: () -> Unit
) {
    val market by viewModel.marketAnalytics.collectAsState()
    LaunchedEffect(Unit) { viewModel.fetchMarketAnalytics() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Piyasa ve Likidite Analizi", fontWeight = FontWeight.Bold, color = CarvoCardSurface) },
                navigationIcon = { IconButton(onClick = onNavigateBack) { Icon(Icons.Default.ArrowBack, contentDescription = "Geri", tint = CarvoCardSurface) } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = CarvoNavyPrimary)
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding).background(CarvoBackground).verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (market == null) {
                Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = CarvoGoldAccent)
                }
            } else {
                val m = market!!
                Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = CarvoNavyPrimary)) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Piyasa Fiyat Endeksi (Aylık)", color = CarvoGoldAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Text("${m.indexChangeMonthly} (${m.marketTrend})", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
                Text("En Çok Aranan Modeller", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = CarvoNavyPrimary)
                m.mostSearchedModels.forEach { model ->
                    Card(shape = RoundedCornerShape(10.dp), colors = CardDefaults.cardColors(containerColor = CarvoCardSurface), modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.TrendingUp, contentDescription = null, tint = CarvoSuccessGreen)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(model, fontWeight = FontWeight.SemiBold, color = CarvoNavyPrimary)
                        }
                    }
                }
                Text("Yakıt Tercih Oranları", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = CarvoNavyPrimary)
                Card(shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = CarvoCardSurface), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Benzin: %${m.fuelPreferenceRatio.benzin}", color = CarvoNavyPrimary)
                        Text("Dizel: %${m.fuelPreferenceRatio.dizel}", color = CarvoNavyPrimary)
                        Text("Hibrit: %${m.fuelPreferenceRatio.hibrit}", color = CarvoNavyPrimary)
                        Text("Elektrik: %${m.fuelPreferenceRatio.elektrik}", color = CarvoNavyPrimary)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArchiveScreen(
    viewModel: CarvoViewModel,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val archive by viewModel.archiveSummary.collectAsState()
    val formatter = NumberFormat.getNumberInstance(Locale("tr", "TR"))

    var isExportingExcel by remember { mutableStateOf(false) }
    var exportedExcelFile by remember { mutableStateOf<ExportedFileResult?>(null) }
    var downloadingPdfId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) { viewModel.fetchArchive() }

    exportedExcelFile?.let { fileRes ->
        AlertDialog(
            onDismissRequest = { exportedExcelFile = null },
            containerColor = CarvoCardSurface,
            icon = {
                Icon(
                    imageVector = Icons.Default.TableChart,
                    contentDescription = null,
                    tint = CarvoSuccessGreen,
                    modifier = Modifier.size(38.dp)
                )
            },
            title = {
                Text(
                    text = "Excel Dosyası İndirildi",
                    color = CarvoNavyPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp
                )
            },
            text = {
                Text(
                    text = "${fileRes.fileName}\n\nDosyayı Excel ile açabilir veya paylaşabilirsiniz.",
                    color = CarvoTextSecondary,
                    fontSize = 13.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val target = fileRes
                        exportedExcelFile = null
                        ArchiveExportHelper.openFile(context, target, "Excel Raporunu Paylaş")
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CarvoNavyPrimary)
                ) {
                    Text("Excel ile Aç", color = CarvoGoldLight, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = {
                        val target = fileRes
                        exportedExcelFile = null
                        ArchiveExportHelper.shareFile(context, target, "Excel Raporunu Paylaş")
                    },
                    border = BorderStroke(1.dp, CarvoGoldAccent)
                ) {
                    Text("Paylaş", color = CarvoNavyPrimary, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Arşiv", fontWeight = FontWeight.Bold, color = CarvoCardSurface) },
                navigationIcon = { IconButton(onClick = onNavigateBack) { Icon(Icons.Default.ArrowBack, contentDescription = "Geri", tint = CarvoCardSurface) } },
                actions = {
                    Button(
                        onClick = {
                            if (!isExportingExcel) {
                                scope.launch {
                                    isExportingExcel = true
                                    val result = ArchiveExportHelper.downloadArchiveExcel(context)
                                    isExportingExcel = false
                                    result.onSuccess { exported ->
                                        Toast.makeText(context, "Excel dosyası indirildi", Toast.LENGTH_SHORT).show()
                                        exportedExcelFile = exported
                                    }.onFailure { err ->
                                        Toast.makeText(
                                            context,
                                            err.localizedMessage ?: "Excel indirilemedi",
                                            Toast.LENGTH_LONG
                                        ).show()
                                    }
                                }
                            }
                        },
                        enabled = !isExportingExcel,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CarvoGoldAccent,
                            contentColor = CarvoNavyDark
                        ),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.padding(end = 8.dp)
                    ) {
                        if (isExportingExcel) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(14.dp),
                                strokeWidth = 2.dp,
                                color = CarvoNavyDark
                            )
                        } else {
                            Icon(Icons.Default.TableChart, contentDescription = null, modifier = Modifier.size(15.dp))
                        }
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("Excel'e Aktar", fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = CarvoNavyPrimary)
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding).background(CarvoBackground).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (archive == null) {
                Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = CarvoGoldAccent)
                }
            } else {
                val a = archive!!
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Card(modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = CarvoNavyPrimary)) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text("${a.archivedVehiclesCount}", color = CarvoGoldAccent, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                            Text("Satılan / Arşiv Araç", color = Color.White, fontSize = 11.sp)
                        }
                    }
                    Card(modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = CarvoNavyPrimary)) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text("${a.archivedContractsCount}", color = CarvoGoldAccent, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                            Text("Kayıtlı Sözleşme", color = Color.White, fontSize = 11.sp)
                        }
                    }
                }
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(a.items) { item ->
                        val isBusy = downloadingPdfId == item.id
                        Card(shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = CarvoCardSurface), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("${item.brand} ${item.seriesModel} (${item.plate})", fontWeight = FontWeight.Bold, color = CarvoNavyPrimary)
                                Text("Alıcı: ${item.buyerName ?: "-"} • ${formatter.format(item.soldPrice ?: item.price)} ₺", fontSize = 12.sp, color = CarvoGoldAccent, fontWeight = FontWeight.SemiBold)
                                item.notaryNote?.let { Text(it, fontSize = 11.sp, color = CarvoTextSecondary) }
                                Spacer(modifier = Modifier.height(6.dp))
                                HorizontalDivider(color = CarvoDivider)
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    Button(
                                        onClick = {
                                            if (downloadingPdfId == null) {
                                                scope.launch {
                                                    downloadingPdfId = item.id
                                                    val res = ArchiveExportHelper.downloadArchivePdf(
                                                        context = context,
                                                        type = "vehicle",
                                                        id = item.id,
                                                        label = item.plate
                                                    )
                                                    downloadingPdfId = null
                                                    res.onSuccess { exported ->
                                                        Toast.makeText(context, "PDF belgesi indirildi", Toast.LENGTH_SHORT).show()
                                                        ArchiveExportHelper.openFile(context, exported, "PDF Belgesini Aç / Paylaş")
                                                    }.onFailure { err ->
                                                        Toast.makeText(context, err.localizedMessage ?: "PDF indirilemedi", Toast.LENGTH_LONG).show()
                                                    }
                                                }
                                            }
                                        },
                                        enabled = downloadingPdfId == null,
                                        colors = ButtonDefaults.buttonColors(containerColor = CarvoNavyPrimary),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        if (isBusy) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(14.dp),
                                                strokeWidth = 2.dp,
                                                color = CarvoGoldAccent
                                            )
                                        } else {
                                            Icon(Icons.Default.PictureAsPdf, contentDescription = null, tint = CarvoGoldAccent, modifier = Modifier.size(15.dp))
                                        }
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text("PDF İndir", color = CarvoGoldLight, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
