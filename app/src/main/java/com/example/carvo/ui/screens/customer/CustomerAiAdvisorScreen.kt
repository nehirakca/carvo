package com.example.carvo.ui.screens.customer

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

private data class CustomerAiMsg(
    val id: String,
    val isBot: Boolean,
    val text: String,
    val time: String,
    val recommendedVehicles: List<VehicleSummary> = emptyList(),
    val showQuickChips: Boolean = false
)

/**
 * Müşteri (CUSTOMER) e-danışman Yapay Zeka Sohbet Ekranı — Carvo Yeni Tasarım Dili
 * Dosya Sahibi: Nehir Akca (feat/customer-panel)
 */
@Composable
fun CustomerAiAdvisorScreen(
    viewModel: CarvoViewModel,
    onNavigateBack: () -> Unit,
    onNavigate: (String) -> Unit,
    onNavigateToVehicleDetail: (String) -> Unit
) {
    val timeFmt = remember { SimpleDateFormat("HH:mm", Locale.forLanguageTag("tr-TR")) }
    val nowTime = remember { timeFmt.format(Date()) }

    val messages = remember {
        mutableStateListOf(
            CustomerAiMsg(
                id = "welcome",
                isBot = true,
                text = "Merhaba! Ben Carvo e-danışmanıyım. 🚗🤖 Size nasıl yardımcı olabilirim? Bütçenize uygun araç önerisi, taşıt kredisi hesaplama veya test sürüşü randevusu hakkında hemen sorabilirsiniz.",
                time = nowTime,
                showQuickChips = true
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
        messages.add(
            CustomerAiMsg(
                id = "u_${System.currentTimeMillis()}",
                isBot = false,
                text = text,
                time = timeFmt.format(Date())
            )
        )
        inputText = ""
        isSending = true

        viewModel.sendAiMessage(text) { response, error ->
            isSending = false
            val replyClock = timeFmt.format(Date())
            if (response != null) {
                messages.add(
                    CustomerAiMsg(
                        id = "b_${System.currentTimeMillis()}",
                        isBot = true,
                        text = response.reply.trim(),
                        time = replyClock,
                        recommendedVehicles = response.recommendedVehicles,
                        showQuickChips = true
                    )
                )
                val targetVehicleId = response.recommendedVehicles.firstOrNull()?.id
                when (response.intent) {
                    "OPEN_VEHICLE" -> if (targetVehicleId != null) onNavigateToVehicleDetail(targetVehicleId)
                    "OPEN_APPOINTMENT" -> onNavigate(Screen.CreateAppointment.createRoute(targetVehicleId))
                }
            } else {
                messages.add(
                    CustomerAiMsg(
                        id = "e_${System.currentTimeMillis()}",
                        isBot = true,
                        text = error ?: "Şu an yanıt alınamadı. Lütfen tekrar deneyin.",
                        time = replyClock
                    )
                )
            }
        }
    }

    Scaffold(
        containerColor = Color(0xFFF6F7FA),
        topBar = {
            CustomerCurvedHeader(
                title = "e-danışman Yapay Zeka",
                subtitle = "Çevrimiçi / Carvo Canlı Destek",
                titleColor = Color.White,
                onNavigateBack = onNavigateBack,
                leadingContent = {
                    Box(modifier = Modifier.size(40.dp)) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                                .background(Brush.linearGradient(listOf(CarvoNavyLight, CarvoGoldAccent))),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.SmartToy, contentDescription = "Carvo AI", tint = Color.White, modifier = Modifier.size(22.dp))
                        }
                        Box(
                            modifier = Modifier
                                .size(11.dp)
                                .clip(CircleShape)
                                .background(CarvoSuccessGreen)
                                .align(Alignment.BottomEnd)
                        )
                    }
                },
                trailingContent = {
                    IconButton(onClick = { showQuickPrompts = !showQuickPrompts }) {
                        Icon(Icons.Default.MoreHoriz, contentDescription = "Hızlı Sorular", tint = Color.White)
                    }
                }
            )
        },
        bottomBar = {
            Surface(color = CarvoCardSurface, shadowElevation = 10.dp) {
                Column(modifier = Modifier.navigationBarsPadding()) {
                    if (showQuickPrompts) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                "1.5 - 2 milyon TL arası SUV önerir misin?",
                                "Otomatik vites düşük km araçlar hangileri?",
                                "Taşıt kredisi faiz oranları nasıl?"
                            ).forEach { prompt ->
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
                        IconButton(onClick = { showQuickPrompts = !showQuickPrompts }, modifier = Modifier.size(36.dp)) {
                            Icon(Icons.Default.Add, contentDescription = "Hızlı Sorular", tint = CarvoNavyPrimary)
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

                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(listOf(CarvoNavyPrimary, CarvoGoldAccent)))
                                .clickable(enabled = !isSending && inputText.isNotBlank()) {
                                    sendUserMessage(inputText)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSending) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
                            } else {
                                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Gönder", tint = Color.White, modifier = Modifier.size(20.dp))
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
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(Brush.linearGradient(listOf(CarvoNavyPrimary, CarvoGoldAccent))),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.SmartToy, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                shape = RoundedCornerShape(16.dp, 16.dp, 16.dp, 4.dp),
                                color = Color(0xFFDFE4EC),
                                modifier = Modifier.widthIn(max = 285.dp)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(msg.text, color = CarvoNavyDark, fontSize = 13.5.sp, lineHeight = 18.5.sp)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(msg.time, color = CarvoTextSecondary, fontSize = 10.sp, modifier = Modifier.align(Alignment.End))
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
                                    val priceStr = v.price?.let { formatCustomerPrice(it) } ?: ""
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

                        if (msg.showQuickChips) {
                            Row(
                                modifier = Modifier
                                    .padding(start = 40.dp)
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val firstId = msg.recommendedVehicles.firstOrNull()?.id
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = CarvoGoldAccent,
                                    modifier = Modifier.clickable {
                                        if (firstId != null) onNavigateToVehicleDetail(firstId)
                                        else onNavigate(Screen.Portfolio.route)
                                    }
                                ) {
                                    Text("Detayları Göster", color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp))
                                }
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = Color(0xFF285580),
                                    modifier = Modifier.clickable {
                                        onNavigate(Screen.CreateAppointment.createRoute(firstId))
                                    }
                                ) {
                                    Text("Test Sürüşü Randevusu", color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp))
                                }
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = Color(0xFF1E4C7A),
                                    modifier = Modifier.clickable { onNavigate(Screen.LoanCalculator.route) }
                                ) {
                                    Text("Kredi Hesapla", color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp))
                                }
                            }
                        }
                    }
                } else {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        Surface(
                            shape = RoundedCornerShape(16.dp, 16.dp, 4.dp, 16.dp),
                            color = CarvoNavyDark,
                            modifier = Modifier.widthIn(max = 280.dp)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(msg.text, color = Color.White, fontSize = 13.5.sp, lineHeight = 18.5.sp)
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(modifier = Modifier.align(Alignment.End), verticalAlignment = Alignment.CenterVertically) {
                                    Text(msg.time, color = Color.White.copy(alpha = 0.65f), fontSize = 10.sp)
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Icon(Icons.Default.DoneAll, contentDescription = null, tint = CarvoGoldLight, modifier = Modifier.size(13.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
