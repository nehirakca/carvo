package com.example.carvo.ui.screens.consultant

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.carvo.data.model.VehicleSummary
import com.example.carvo.ui.navigation.Screen
import com.example.carvo.ui.theme.*
import com.example.carvo.ui.viewmodel.CarvoViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class ConsultantChatMessage(
    val id: String,
    val isBot: Boolean,
    val text: String,
    val time: String,
    val recommendedVehicles: List<VehicleSummary> = emptyList(),
    val showQuickActionChips: Boolean = false
)

/**
 * Satış Danışmanı (CONSULTANT) e-danışman Yapay Zeka Sohbet Ekranı — Görsel Mockup Uyumlu
 * Marka adı: Carvo
 * Dosya Sahibi: Nehir Akca (feat/consultant-panel)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConsultantAiAdvisorScreen(
    viewModel: CarvoViewModel,
    onNavigateBack: () -> Unit,
    onNavigate: (String) -> Unit,
    onNavigateToVehicleDetail: (String) -> Unit
) {
    val timeFmt = remember { SimpleDateFormat("HH:mm", Locale.forLanguageTag("tr-TR")) }
    val nowTime = remember { timeFmt.format(Date()) }
    val currentUser by viewModel.currentUser.collectAsState()
    val isAdmin = currentUser?.role.equals("ADMIN", ignoreCase = true)

    val welcomeText = remember(isAdmin) {
        if (isAdmin) {
            "Merhaba! Carvo İşletme Yönetimi Asistanı hazırım. 📊 Stok durumu, onay bekleyen ilanlar, ciro/kâr özeti, danışman performansı veya randevular hakkında sorabilirsiniz."
        } else {
            "Merhaba! Carvo Satış Danışmanı Asistanı hazırım. 💼 Kendi portföyünüz, müşterileriniz, yaklaşan randevularınız veya müşterinize önerebileceğiniz araçlar hakkında sorabilirsiniz."
        }
    }

    val messages = remember {
        mutableStateListOf(
            ConsultantChatMessage(
                id = "welcome",
                isBot = true,
                text = welcomeText,
                time = nowTime,
                showQuickActionChips = true
            )
        )
    }

    var inputText by remember { mutableStateOf("") }
    var isSending by remember { mutableStateOf(false) }
    var showQuickPrompts by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    fun sendUserMessage(rawText: String) {
        val text = rawText.trim()
        if (text.isEmpty() || isSending) return
        val currentClock = timeFmt.format(Date())

        messages.add(
            ConsultantChatMessage(
                id = "u_${System.currentTimeMillis()}",
                isBot = false,
                text = text,
                time = currentClock
            )
        )
        inputText = ""
        isSending = true

        viewModel.sendAiMessage(text) { response, error ->
            isSending = false
            val replyClock = timeFmt.format(Date())
            if (response != null) {
                messages.add(
                    ConsultantChatMessage(
                        id = "b_${System.currentTimeMillis()}",
                        isBot = true,
                        text = response.reply.trim(),
                        time = replyClock,
                        recommendedVehicles = response.recommendedVehicles,
                        showQuickActionChips = true
                    )
                )
                val targetVehicleId = response.recommendedVehicles.firstOrNull()?.id
                when (response.intent) {
                    "OPEN_VEHICLE" -> if (targetVehicleId != null) onNavigateToVehicleDetail(targetVehicleId)
                    "OPEN_APPOINTMENT" -> onNavigate(Screen.CreateAppointment.createRoute(targetVehicleId))
                }
            } else {
                messages.add(
                    ConsultantChatMessage(
                        id = "e_${System.currentTimeMillis()}",
                        isBot = true,
                        text = error ?: "Carvo e-danışman şu anda yanıt veremedi. Lütfen tekrar deneyin.",
                        time = replyClock
                    )
                )
            }
        }
    }

    Scaffold(
        containerColor = Color(0xFFF6F7FA),
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.size(38.dp)) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                                    .background(
                                        Brush.linearGradient(
                                            colors = listOf(CarvoNavyLight, CarvoGoldAccent)
                                        )
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.SmartToy,
                                    contentDescription = "Carvo AI",
                                    tint = Color.White,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(CarvoSuccessGreen)
                                    .align(Alignment.BottomEnd)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "e-danışman Yapay Zeka",
                                color = CarvoCardSurface,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Çevrimiçi / Carvo Canlı Destek",
                                color = Color.White.copy(alpha = 0.78f),
                                fontSize = 11.sp
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Geri",
                            tint = CarvoCardSurface
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { showQuickPrompts = !showQuickPrompts }) {
                        Icon(
                            imageVector = Icons.Default.MoreHoriz,
                            contentDescription = "Hızlı Sorular",
                            tint = CarvoCardSurface
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = CarvoNavyPrimary)
            )
        },
        bottomBar = {
            // Mockup Uyumlu Alt Mesaj Yazma Çubuğu
            Surface(
                color = CarvoCardSurface,
                shadowElevation = 10.dp
            ) {
                Column(modifier = Modifier.navigationBarsPadding()) {
                    if (showQuickPrompts) {
                        val rolePrompts = if (isAdmin) {
                            listOf(
                                "Güncel stok ve ciro özetini ver",
                                "Onay bekleyen ilanlar neler?",
                                "Danışman ekip performansını özetle",
                                "Yaklaşan randevuları listele"
                            )
                        } else {
                            listOf(
                                "Kendi portföyümdeki araçları özetle",
                                "Yaklaşan randevularım neler?",
                                "Müşterilerimin güncel durumu nedir?",
                                "Müşterim için 2 milyon altı araç öner"
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rolePrompts.forEach { prompt ->
                                SuggestionChip(
                                    onClick = {
                                        showQuickPrompts = false
                                        sendUserMessage(prompt)
                                    },
                                    label = { Text(prompt, fontSize = 11.5.sp, color = CarvoNavyPrimary) }
                                )
                            }
                        }
                        HorizontalDivider(color = CarvoDivider)
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { showQuickPrompts = !showQuickPrompts },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "Hızlı Sorular", tint = CarvoNavyPrimary)
                        }
                        IconButton(
                            onClick = { onNavigate(Screen.Portfolio.route) },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(Icons.Default.AttachFile, contentDescription = "Portföy", tint = CarvoTextSecondary)
                        }

                        OutlinedTextField(
                            value = inputText,
                            onValueChange = { inputText = it },
                            placeholder = { Text("Mesajınızı yazın...", fontSize = 13.5.sp, color = CarvoTextSecondary) },
                            singleLine = true,
                            shape = RoundedCornerShape(24.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = Color(0xFFEDF0F5),
                                unfocusedContainerColor = Color(0xFFEDF0F5),
                                focusedBorderColor = CarvoGoldAccent,
                                unfocusedBorderColor = Color.Transparent
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 4.dp)
                        )

                        Spacer(modifier = Modifier.width(6.dp))

                        // Lacivert-Altın Degrade Gönder Butonu (Mockup Image 5)
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(CarvoNavyPrimary, CarvoGoldAccent)
                                    )
                                )
                                .clickable(enabled = !isSending && inputText.isNotBlank()) {
                                    sendUserMessage(inputText)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSending) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = Color.White
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Send,
                                    contentDescription = "Gönder",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            items(messages, key = { it.id }) { msg ->
                if (msg.isBot) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.linearGradient(listOf(CarvoNavyPrimary, CarvoGoldAccent))
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.SmartToy,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                shape = RoundedCornerShape(
                                    topStart = 16.dp,
                                    topEnd = 16.dp,
                                    bottomEnd = 16.dp,
                                    bottomStart = 4.dp
                                ),
                                color = Color(0xFFDFE4EC),
                                modifier = Modifier.widthIn(max = 285.dp)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = msg.text,
                                        color = CarvoNavyDark,
                                        fontSize = 13.5.sp,
                                        lineHeight = 18.5.sp
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = msg.time,
                                        color = CarvoTextSecondary,
                                        fontSize = 10.sp,
                                        modifier = Modifier.align(Alignment.End)
                                    )
                                }
                            }
                        }

                        if (msg.recommendedVehicles.isNotEmpty()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 40.dp, end = 6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                msg.recommendedVehicles.forEachIndexed { idx, v ->
                                    val priceStr = v.price?.let { formatTryCurrency(it) } ?: ""
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = Color.White,
                                        shadowElevation = 2.dp,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onNavigateToVehicleDetail(v.id) }
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "${idx + 1}. ${v.brand} ${v.seriesModel}",
                                                    color = CarvoNavyDark,
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(
                                                    text = listOfNotNull(
                                                        v.plate.takeIf { it.isNotBlank() },
                                                        priceStr.takeIf { it.isNotBlank() }
                                                    ).joinToString(" • "),
                                                    color = CarvoTextSecondary,
                                                    fontSize = 11.5.sp
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = CarvoGoldAccent.copy(alpha = 0.16f)
                                            ) {
                                                Text(
                                                    text = "İlana Git →",
                                                    color = CarvoNavyPrimary,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Rol Bazlı Hızlı Aksiyon Butonları (Yönetici / Danışman — Müşteriye özel "Test Sürüşü" yok)
                        if (msg.showQuickActionChips) {
                            Row(
                                modifier = Modifier
                                    .padding(start = 40.dp)
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val firstVehicleId = msg.recommendedVehicles.firstOrNull()?.id
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = CarvoGoldAccent,
                                    modifier = Modifier.clickable {
                                        if (firstVehicleId != null) {
                                            onNavigateToVehicleDetail(firstVehicleId)
                                        } else {
                                            onNavigate(Screen.Portfolio.route)
                                        }
                                    }
                                ) {
                                    Text(
                                        text = if (firstVehicleId != null) "İlana Git" else "Araç Portföyü",
                                        color = Color.White,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                    )
                                }

                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = Color(0xFF285580),
                                    modifier = Modifier.clickable {
                                        onNavigate(Screen.ManageAppointments.route)
                                    }
                                ) {
                                    Text(
                                        text = if (isAdmin) "Gelen Randevular" else "Randevularım",
                                        color = Color.White,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                    )
                                }

                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = Color(0xFF1E4C7A),
                                    modifier = Modifier.clickable {
                                        onNavigate(if (isAdmin) Screen.SalesAnalysis.route else Screen.Customers.route)
                                    }
                                ) {
                                    Text(
                                        text = if (isAdmin) "Satış Analizi" else "Müşterilerim",
                                        color = Color.White,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                    )
                                }

                                if (isAdmin) {
                                    Surface(
                                        shape = RoundedCornerShape(18.dp),
                                        color = CarvoNavyPrimary,
                                        modifier = Modifier.clickable {
                                            onNavigate(Screen.TeamPerformance.route)
                                        }
                                    ) {
                                        Text(
                                            text = "Ekip Performansı",
                                            color = CarvoGoldLight,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    // Sağda Koyu Lacivert Kullanıcı Balonu (Mockup Image 5)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        Surface(
                            shape = RoundedCornerShape(
                                topStart = 16.dp,
                                topEnd = 16.dp,
                                bottomStart = 16.dp,
                                bottomEnd = 4.dp
                            ),
                            color = CarvoNavyDark,
                            modifier = Modifier.widthIn(max = 280.dp)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = msg.text,
                                    color = Color.White,
                                    fontSize = 13.5.sp,
                                    lineHeight = 18.5.sp
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(
                                    modifier = Modifier.align(Alignment.End),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = msg.time,
                                        color = Color.White.copy(alpha = 0.65f),
                                        fontSize = 10.sp
                                    )
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Icon(
                                        imageVector = Icons.Default.DoneAll,
                                        contentDescription = null,
                                        tint = CarvoGoldLight,
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
