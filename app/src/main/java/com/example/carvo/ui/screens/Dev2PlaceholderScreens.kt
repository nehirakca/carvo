package com.example.carvo.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.carvo.data.model.*
import com.example.carvo.data.util.ArchiveExportHelper
import com.example.carvo.data.util.DownloadedExportFile
import com.example.carvo.ui.screens.admin.ExcelDownloadedDialog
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
    val intent: String? = null,
    val vehicles: List<VehicleSummary> = emptyList()
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiAdvisorScreen(
    viewModel: CarvoViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToVehicleDetail: (String) -> Unit,
    onNavigateToAppointment: (String?) -> Unit = {},
    onNavigateToLoan: () -> Unit = {}
) {
    val formatter = NumberFormat.getNumberInstance(Locale("tr", "TR"))
    val messages = remember {
        mutableStateListOf(
            ChatBubble(
                isUser = false,
                text = "Merhaba! Ben Carvo e-danışmanıyım. Size nasıl yardımcı olabilirim? Araç önerisi, test sürüşü randevusu veya kredi hesaplama hakkında soru sorabilirsiniz."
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
                messages.add(
                    ChatBubble(
                        isUser = false,
                        text = res.reply,
                        intent = res.intent,
                        vehicles = res.recommendedVehicles
                    )
                )
            } else {
                messages.add(ChatBubble(isUser = false, text = err ?: "Bağlantı sağlanamadı."))
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(CarvoGoldAccent.copy(alpha = 0.22f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.SmartToy, contentDescription = null, tint = CarvoGoldAccent, modifier = Modifier.size(20.dp))
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text("e-Danışman Yapay Zeka", fontWeight = FontWeight.Bold, fontSize = 15.5.sp, color = CarvoCardSurface)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(Color(0xFF22C55E)))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("Çevrimiçi • Canlı Destek", fontSize = 11.sp, color = Color(0xFF86EFAC))
                            }
                        }
                    }
                },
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

                        // Randevu niyetinde tek tıkla Randevu Formunu Aç butonu
                        if (!msg.isUser && msg.intent == "APPOINTMENT") {
                            Spacer(modifier = Modifier.height(6.dp))
                            Button(
                                onClick = { onNavigateToAppointment(null) },
                                colors = ButtonDefaults.buttonColors(containerColor = CarvoNavyPrimary),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.Default.EventAvailable, contentDescription = null, tint = CarvoGoldAccent, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Randevu Formunu Aç", color = CarvoGoldAccent, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }

                        // Kredi niyetinde tek tıkla Taşıt Kredisi Hesapla butonu
                        if (!msg.isUser && msg.intent == "LOAN") {
                            Spacer(modifier = Modifier.height(6.dp))
                            Button(
                                onClick = onNavigateToLoan,
                                colors = ButtonDefaults.buttonColors(containerColor = CarvoNavyPrimary),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.Default.Calculate, contentDescription = null, tint = CarvoGoldAccent, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Taşıt Kredisi Hesapla", color = CarvoGoldAccent, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }

                        // Araç öneri kartları: Detayları Gör & Test Sürüşü Randevusu
                        msg.vehicles.forEach { v ->
                            Spacer(modifier = Modifier.height(6.dp))
                            Card(
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(containerColor = CarvoCardSurface),
                                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                                modifier = Modifier.widthIn(max = 310.dp)
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.DirectionsCar, contentDescription = null, tint = CarvoGoldAccent, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("${v.brand} ${v.seriesModel}", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = CarvoNavyPrimary)
                                            Text("${v.plate} • ${formatter.format(v.price ?: 0.0)} ₺", fontSize = 11.5.sp, color = CarvoTextSecondary)
                                        }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                        OutlinedButton(
                                            onClick = { onNavigateToVehicleDetail(v.id) },
                                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("Detayları Göster", fontSize = 10.sp, color = CarvoNavyPrimary)
                                        }
                                        Button(
                                            onClick = { onNavigateToAppointment(v.id) },
                                            colors = ButtonDefaults.buttonColors(containerColor = CarvoNavyPrimary),
                                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier.weight(1.1f)
                                        ) {
                                            Text("Test Sürüşü", fontSize = 10.sp, color = CarvoGoldAccent, fontWeight = FontWeight.Bold)
                                        }
                                        OutlinedButton(
                                            onClick = onNavigateToLoan,
                                            border = BorderStroke(1.dp, CarvoGoldAccent),
                                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier.weight(0.95f)
                                        ) {
                                            Text("Kredi Hesapla", fontSize = 10.sp, color = CarvoNavyPrimary)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Row(modifier = Modifier.padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                AssistChip(onClick = { send("SUV öner") }, label = { Text("SUV Öner", fontSize = 11.sp) })
                AssistChip(onClick = { send("Kredi taksit oranları nedir?") }, label = { Text("Kredi", fontSize = 11.sp) })
                AssistChip(onClick = { send("Randevu oluştur") }, label = { Text("Randevu Oluştur", fontSize = 11.sp) })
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
    val formatter = NumberFormat.getNumberInstance(Locale.forLanguageTag("tr-TR"))

    val monthsList = listOf(
        "Mayıs 2026" to 0.55,
        "Haziran 2026" to 0.70,
        "Temmuz 2026" to 0.65,
        "Ağustos 2026" to 0.82,
        "Eylül 2026" to 1.15,
        "Ekim 2026" to 1.0,
        "Kasım 2026" to 1.08,
        "Aralık 2026" to 1.20
    )
    val branchesList = listOf(
        "Tüm Şubeler" to 1.0,
        "Maslak Merkez" to 0.52,
        "Kadıköy Şube" to 0.28,
        "İzmir Şube" to 0.20
    )
    var selectedMonth by remember { mutableStateOf("Ekim 2026") }
    var selectedBranch by remember { mutableStateOf("Tüm Şubeler") }
    var monthMenuExpanded by remember { mutableStateOf(false) }
    var branchMenuExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { viewModel.fetchSalesAnalytics() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Satış Analizi", fontWeight = FontWeight.Bold, color = CarvoGoldAccent) },
                navigationIcon = { IconButton(onClick = onNavigateBack) { Icon(Icons.Default.ArrowBack, contentDescription = "Geri", tint = CarvoGoldAccent) } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = CarvoNavyPrimary)
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(CarvoBackground)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (sales == null) {
                Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = CarvoGoldAccent)
                }
            } else {
                val s = sales!!
                val monthFactor = monthsList.firstOrNull { it.first == selectedMonth }?.second ?: 1.0
                val branchFactor = branchesList.firstOrNull { it.first == selectedBranch }?.second ?: 1.0
                val displaySalesCount = (s.monthlySalesCount * monthFactor * branchFactor).toInt().coerceAtLeast(1)
                val displayTurnover = s.monthlyTurnover * monthFactor * branchFactor

                Text("Satış Performansı", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = CarvoNavyPrimary)

                // Etkileşimli Ay Seçici + Tüm Şubeler (Genel) & Şube Filtreleme
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Ay Seçici Dropdown
                    Box(modifier = Modifier.weight(1f)) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { monthMenuExpanded = true },
                            shape = RoundedCornerShape(10.dp),
                            color = Color.White,
                            border = BorderStroke(1.dp, Color(0xFFE2E8F0))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(selectedMonth, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = CarvoNavyPrimary)
                                Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Ay Seç", tint = CarvoTextSecondary, modifier = Modifier.size(18.dp))
                            }
                        }
                        DropdownMenu(
                            expanded = monthMenuExpanded,
                            onDismissRequest = { monthMenuExpanded = false }
                        ) {
                            monthsList.forEach { (monthName, _) ->
                                DropdownMenuItem(
                                    text = { Text(monthName, fontWeight = if (monthName == selectedMonth) FontWeight.Bold else FontWeight.Normal) },
                                    onClick = {
                                        selectedMonth = monthName
                                        monthMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    // Tüm Şubeler (Genel) + Şube Filtreleme Dropdown
                    Box(modifier = Modifier.weight(1.25f)) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { branchMenuExpanded = true },
                            shape = RoundedCornerShape(10.dp),
                            color = Color.White,
                            border = BorderStroke(1.dp, Color(0xFFE2E8F0))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = selectedBranch,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = CarvoNavyPrimary,
                                    maxLines = 1
                                )
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Surface(shape = RoundedCornerShape(6.dp), color = Color(0xFFF1F5F9)) {
                                        Text(
                                            text = if (selectedBranch == "Tüm Şubeler") "Genel" else "Şube",
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = CarvoNavyPrimary,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                        )
                                    }
                                    Icon(Icons.Default.FilterList, contentDescription = "Şube Filtrele", tint = CarvoGoldAccent, modifier = Modifier.size(17.dp))
                                }
                            }
                        }
                        DropdownMenu(
                            expanded = branchMenuExpanded,
                            onDismissRequest = { branchMenuExpanded = false }
                        ) {
                            branchesList.forEach { (branchName, _) ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            if (branchName == "Tüm Şubeler") "Tüm Şubeler (Genel)" else branchName,
                                            fontWeight = if (branchName == selectedBranch) FontWeight.Bold else FontWeight.Normal
                                        )
                                    },
                                    onClick = {
                                        selectedBranch = branchName
                                        branchMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                // Toplam Satış & Toplam Gelir KPI Kartları (Mockup #2 — her ikisi de beyaz kart)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Card(modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = Color.White), elevation = CardDefaults.cardElevation(2.dp)) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text("Toplam Satış", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = CarvoNavyPrimary)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("$displaySalesCount Adet", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = CarvoNavyPrimary)
                            Spacer(modifier = Modifier.height(2.dp))
                            Text("Geçen aya göre ↗ ${s.growthPct ?: "%12,5"}", fontSize = 10.5.sp, color = Color(0xFF16A34A), fontWeight = FontWeight.SemiBold)
                        }
                    }
                    Card(modifier = Modifier.weight(1.2f), shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = Color.White), elevation = CardDefaults.cardElevation(2.dp)) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text("Toplam Gelir", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = CarvoNavyPrimary)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("${formatter.format(displayTurnover.toLong())} TL", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = CarvoNavyPrimary)
                            Spacer(modifier = Modifier.height(2.dp))
                            Text("↗ Geçen aya göre", fontSize = 10.5.sp, color = Color(0xFF16A34A), fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                // 6 Aylık Çift Çubuk (Altın + Lacivert) + Çizgi Aylık Satış Trendi (Mockup #2)
                val trendPoints = s.monthlyTrend.ifEmpty {
                    listOf(
                        MonthlyTrendPoint("May", 9, 16000000.0),
                        MonthlyTrendPoint("Haz", 12, 21000000.0),
                        MonthlyTrendPoint("Tem", 11, 19500000.0),
                        MonthlyTrendPoint("Ağu", 14, 25000000.0),
                        MonthlyTrendPoint("Eyl", 22, 28500000.0),
                        MonthlyTrendPoint("Eki", s.monthlySalesCount, s.monthlyTurnover)
                    )
                }
                val peakPt = trendPoints.maxByOrNull { it.salesCount }
                Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = Color.White), elevation = CardDefaults.cardElevation(2.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Aylık Satış Trendi", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = CarvoNavyPrimary)
                            Text(
                                "En Yüksek: ${peakPt?.salesCount ?: 22} Adet (${peakPt?.month ?: "Eyl"})",
                                fontSize = 11.sp,
                                color = CarvoTextSecondary
                            )
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        val maxCount = (trendPoints.maxOfOrNull { it.salesCount } ?: 1).coerceAtLeast(1)
                        Canvas(modifier = Modifier.fillMaxWidth().height(135.dp)) {
                            val slotW = size.width / trendPoints.size
                            val barW = slotW * 0.28f
                            val gap = 3.dp.toPx()
                            val linePath = Path()
                            trendPoints.forEachIndexed { i, pt ->
                                val ratioNavy = pt.salesCount.toFloat() / maxCount.toFloat()
                                val ratioGold = (ratioNavy * 0.92f).coerceIn(0.2f, 1f)
                                val barHNavy = (size.height - 14.dp.toPx()) * ratioNavy
                                val barHGold = (size.height - 14.dp.toPx()) * ratioGold
                                val center = i * slotW + slotW / 2f
                                drawRoundRect(
                                    color = Color(0xFFC59B27),
                                    topLeft = Offset(center - barW - gap / 2f, size.height - barHGold),
                                    size = Size(barW, barHGold),
                                    cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                                )
                                drawRoundRect(
                                    color = Color(0xFF1B263B),
                                    topLeft = Offset(center + gap / 2f, size.height - barHNavy),
                                    size = Size(barW, barHNavy),
                                    cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                                )
                                val yLine = size.height - barHNavy + 6.dp.toPx()
                                if (i == 0) linePath.moveTo(center, yLine) else linePath.lineTo(center, yLine)
                            }
                            drawPath(path = linePath, color = Color(0xFF1B263B), style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round))
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                            trendPoints.forEach { pt ->
                                Text(pt.month, fontSize = 11.sp, color = CarvoTextSecondary, fontWeight = FontWeight.Medium)
                            }
                        }
                    }
                }

                // En Çok Satan Markalar Halka (Donut) Grafiği (Compose Canvas)
                val donutColors = listOf(Color(0xFF1B263B), Color(0xFFC59B27), Color(0xFF2563EB), Color(0xFF16A34A))
                Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = Color.White), elevation = CardDefaults.cardElevation(2.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("En Çok Satan Markalar", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = CarvoNavyPrimary)
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Canvas(modifier = Modifier.size(110.dp).padding(8.dp)) {
                                val totalPct = s.topSellingBrands.sumOf { it.sharePercent }.coerceAtLeast(1)
                                var startAngle = -90f
                                s.topSellingBrands.forEachIndexed { idx, b ->
                                    val sweep = (b.sharePercent.toFloat() / totalPct.toFloat()) * 360f
                                    drawArc(
                                        color = donutColors[idx % donutColors.size],
                                        startAngle = startAngle,
                                        sweepAngle = sweep,
                                        useCenter = false,
                                        style = Stroke(width = 18.dp.toPx(), cap = StrokeCap.Butt)
                                    )
                                    startAngle += sweep
                                }
                            }
                            Spacer(modifier = Modifier.width(16.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                                s.topSellingBrands.forEachIndexed { idx, b ->
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(donutColors[idx % donutColors.size]))
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(b.brand, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = CarvoNavyPrimary)
                                        }
                                        Text("%${b.sharePercent}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = CarvoTextSecondary)
                                    }
                                }
                            }
                        }
                    }
                }

                // Sarı Çerçeveli Yapay Zeka Analiz Notu
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFFFFFBEB),
                    border = BorderStroke(1.2.dp, Color(0xFFC59B27)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = Color(0xFFC59B27), modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Yapay Zeka Analiz Notu", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = CarvoNavyPrimary)
                        }
                        Text(
                            text = s.aiNote ?: "Satış performansı hedeflenenin üzerinde seyrediyor. SUV segmenti toplam cironun lideri konumunda.",
                            fontSize = 12.sp,
                            color = Color(0xFF78350F),
                            lineHeight = 17.sp
                        )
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
    val formatter = NumberFormat.getNumberInstance(Locale.forLanguageTag("tr-TR"))
    LaunchedEffect(Unit) { viewModel.fetchMarketAnalytics() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Piyasa Analizi", fontWeight = FontWeight.Bold, color = CarvoCardSurface) },
                navigationIcon = { IconButton(onClick = onNavigateBack) { Icon(Icons.Default.ArrowBack, contentDescription = "Geri", tint = CarvoCardSurface) } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = CarvoNavyPrimary)
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(CarvoBackground)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (market == null) {
                Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = CarvoGoldAccent)
                }
            } else {
                val m = market!!

                // Analiz Edilecek Araç + Filtreler
                Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = Color.White), elevation = CardDefaults.cardElevation(2.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Analiz Edilecek Araç", fontSize = 11.5.sp, color = CarvoTextSecondary)
                        Text(m.selectedModel ?: "Volkswagen Tiguan (2020-2022)", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = CarvoNavyPrimary)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(shape = RoundedCornerShape(8.dp), color = Color(0xFFF1F5F9)) {
                                Text(m.regionLabel ?: "Tüm Türkiye", fontSize = 11.sp, color = CarvoNavyPrimary, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                            }
                            Surface(shape = RoundedCornerShape(8.dp), color = Color(0xFFF1F5F9)) {
                                Text(m.periodLabel ?: "Son 6 Ay", fontSize = 11.sp, color = CarvoNavyPrimary, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                            }
                        }
                    }
                }

                // 6 Aylık Yumuşak Eğri Fiyat Değişim Grafiği (Compose Canvas)
                val pricePts = m.priceTrend.ifEmpty {
                    listOf(
                        MarketPricePoint("May", 1640000.0),
                        MarketPricePoint("Haz", 1675000.0),
                        MarketPricePoint("Tem", 1690000.0),
                        MarketPricePoint("Ağu", 1720000.0),
                        MarketPricePoint("Eyl", 1755000.0),
                        MarketPricePoint("Eki", 1780000.0)
                    )
                }
                Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = Color.White), elevation = CardDefaults.cardElevation(2.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column {
                                Text("Fiyat Değişim Trendi (Son 6 Ay)", fontWeight = FontWeight.Bold, fontSize = 13.5.sp, color = CarvoNavyPrimary)
                                Text("Ort. Fiyat: ${formatter.format(m.priceAvg ?: 1780000.0)} ₺", fontSize = 11.5.sp, color = CarvoTextSecondary)
                            }
                            Surface(shape = RoundedCornerShape(8.dp), color = Color(0xFFDCFCE7)) {
                                Text(m.indexChangeMonthly, color = Color(0xFF16A34A), fontWeight = FontWeight.Bold, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                            }
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        val minP = pricePts.minOf { it.price }
                        val maxP = pricePts.maxOf { it.price }
                        val span = (maxP - minP).coerceAtLeast(1.0)
                        Canvas(modifier = Modifier.fillMaxWidth().height(120.dp)) {
                            val stepX = size.width / (pricePts.size - 1).coerceAtLeast(1)
                            val coords = pricePts.mapIndexed { idx, pt ->
                                val norm = ((pt.price - minP) / span).toFloat()
                                Offset(idx * stepX, size.height - 14.dp.toPx() - norm * (size.height - 28.dp.toPx()))
                            }
                            val curvePath = Path().apply {
                                moveTo(coords.first().x, coords.first().y)
                                for (i in 0 until coords.lastIndex) {
                                    val p0 = coords[i]
                                    val p1 = coords[i + 1]
                                    val midX = (p0.x + p1.x) / 2f
                                    cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
                                }
                            }
                            drawPath(path = curvePath, color = Color(0xFF16A34A), style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round))
                            coords.forEach { c ->
                                drawCircle(color = Color(0xFF1B263B), radius = 4.dp.toPx(), center = c)
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            pricePts.forEach { pt ->
                                Text(pt.month, fontSize = 11.sp, color = CarvoTextSecondary)
                            }
                        }
                    }
                }

                // Ortalama Satış Süresi & Piyasa Talep Endeksi
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Card(modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = Color.White), elevation = CardDefaults.cardElevation(2.dp)) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text("Ortalama Satış Süresi", fontSize = 11.sp, color = CarvoTextSecondary)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("${m.avgSaleDays ?: 18} Gün", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = CarvoNavyPrimary)
                        }
                    }
                    Card(modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = Color.White), elevation = CardDefaults.cardElevation(2.dp)) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text("Piyasa Talep Endeksi", fontSize = 11.sp, color = CarvoTextSecondary)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(m.demandLabel ?: "Yüksek (8.2/10)", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color(0xFF16A34A))
                        }
                    }
                }

                // Degrade Fiyat Dağılımı Çubuğu
                Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = Color.White), elevation = CardDefaults.cardElevation(2.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Fiyat Dağılımı", fontWeight = FontWeight.Bold, fontSize = 13.5.sp, color = CarvoNavyPrimary)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(Color(0xFF16A34A), Color(0xFFC59B27), Color(0xFFDC2626))
                                    )
                                )
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column {
                                Text("En Düşük", fontSize = 10.sp, color = CarvoTextSecondary)
                                Text("${formatter.format(m.priceMin ?: 1550000.0)} ₺", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = CarvoNavyPrimary)
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("Ortalama", fontSize = 10.sp, color = CarvoTextSecondary)
                                Text("${formatter.format(m.priceAvg ?: 1780000.0)} ₺", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFFC59B27))
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("En Yüksek", fontSize = 10.sp, color = CarvoTextSecondary)
                                Text("${formatter.format(m.priceMax ?: 1950000.0)} ₺", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = CarvoNavyPrimary)
                            }
                        }
                    }
                }

                // Sarı Çerçeveli Yapay Zeka Analiz Notu
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFFFFFBEB),
                    border = BorderStroke(1.2.dp, Color(0xFFC59B27)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = Color(0xFFC59B27), modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Yapay Zeka Analiz Notu", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = CarvoNavyPrimary)
                        }
                        Text(
                            text = m.aiNote ?: "Talep yüksek seyrediyor. Önümüzdeki 1-2 ay boyunca fiyat istikrarının korunması bekleniyor.",
                            fontSize = 12.sp,
                            color = Color(0xFF78350F),
                            lineHeight = 17.sp
                        )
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
    val snackbarHostState = remember { SnackbarHostState() }
    val archive by viewModel.archiveSummary.collectAsState()
    val formatter = NumberFormat.getNumberInstance(Locale("tr", "TR"))
    var exportingExcel by remember { mutableStateOf(false) }
    var exportingPdfId by remember { mutableStateOf<String?>(null) }
    var downloadedExcel by remember { mutableStateOf<DownloadedExportFile?>(null) }

    if (downloadedExcel != null) {
        ExcelDownloadedDialog(
            exported = downloadedExcel!!,
            onDismiss = { downloadedExcel = null },
            onShare = { ArchiveExportHelper.shareFile(context, downloadedExcel!!) },
            onOpen = { ArchiveExportHelper.openFile(context, downloadedExcel!!) }
        )
    }

    LaunchedEffect(Unit) { viewModel.fetchArchive() }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("Arşiv", fontWeight = FontWeight.Bold, color = CarvoCardSurface) },
                navigationIcon = { IconButton(onClick = onNavigateBack) { Icon(Icons.Default.ArrowBack, contentDescription = "Geri", tint = CarvoCardSurface) } },
                actions = {
                    Button(
                        onClick = {
                            if (exportingExcel) return@Button
                            scope.launch {
                                exportingExcel = true
                                val res = ArchiveExportHelper.downloadAdminArchiveExcel(context)
                                exportingExcel = false
                                res.onSuccess { file ->
                                    downloadedExcel = file
                                }.onFailure { err ->
                                    snackbarHostState.showSnackbar("Excel indirilemedi: ${err.localizedMessage}")
                                }
                            }
                        },
                        enabled = !exportingExcel,
                        colors = ButtonDefaults.buttonColors(containerColor = CarvoGoldAccent, contentColor = CarvoNavyDark),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.padding(end = 8.dp)
                    ) {
                        if (exportingExcel) {
                            CircularProgressIndicator(color = CarvoNavyDark, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                        } else {
                            Icon(Icons.Default.TableChart, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("Excel (.xlsx)", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                        }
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
                        Card(shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = CarvoCardSurface), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("${item.brand} ${item.seriesModel} (${item.plate})", fontWeight = FontWeight.Bold, color = CarvoNavyPrimary)
                                Text("Alıcı: ${item.buyerName ?: "-"} • ${formatter.format(item.soldPrice ?: item.price)} ₺", fontSize = 12.sp, color = CarvoGoldAccent, fontWeight = FontWeight.SemiBold)
                                item.notaryNote?.let { Text(it, fontSize = 11.sp, color = CarvoTextSecondary) }
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                    OutlinedButton(
                                        onClick = {
                                            scope.launch {
                                                exportingPdfId = item.id
                                                val res = ArchiveExportHelper.downloadAdminArchivePdf(context, "vehicle", item.id, item.plate)
                                                exportingPdfId = null
                                                res.onSuccess { file ->
                                                    snackbarHostState.showSnackbar("PDF İndirilenler'e kaydedildi: ${file.fileName}")
                                                    ArchiveExportHelper.openFile(context, file)
                                                }.onFailure { err ->
                                                    snackbarHostState.showSnackbar("PDF indirilemedi: ${err.localizedMessage}")
                                                }
                                            }
                                        },
                                        enabled = exportingPdfId != item.id,
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        if (exportingPdfId == item.id) {
                                            CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(14.dp))
                                        } else {
                                            Icon(Icons.Default.PictureAsPdf, contentDescription = null, tint = Color(0xFFDC2626), modifier = Modifier.size(15.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("PDF İndir", fontSize = 11.5.sp, color = CarvoNavyPrimary)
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
}
