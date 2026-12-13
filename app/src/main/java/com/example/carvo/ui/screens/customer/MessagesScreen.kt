package com.example.carvo.ui.screens.customer

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.carvo.data.model.DirectMessageItem
import com.example.carvo.data.model.MessageContactItem
import com.example.carvo.data.model.MessageThreadSummary
import com.example.carvo.ui.navigation.Screen
import com.example.carvo.ui.screens.consultant.ConsultantBottomBar
import com.example.carvo.ui.theme.*
import com.example.carvo.ui.viewmodel.CustomerViewModel
import kotlinx.coroutines.delay

/**
 * Uygulama İçi Mesajlaşma Ekranı (Müşteri <-> Satış Danışmanı)
 * Hem CUSTOMER hem CONSULTANT rollerinde alt bardaki "Mesajlarım" sekmesinden çalışır.
 * Dosya Sahibi: Nehir Akca (feat/customer-panel)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MessagesScreen(
    userRole: String,
    customerViewModel: CustomerViewModel,
    unreadNotificationCount: Int = 0,
    onNavigateTab: (String) -> Unit,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val threads by customerViewModel.messageThreads.collectAsState()
    val contacts by customerViewModel.availableContacts.collectAsState()
    val totalUnread by customerViewModel.totalUnreadMessages.collectAsState()
    val isLoadingThreads by customerViewModel.isLoadingThreads.collectAsState()
    val activeChatMessages by customerViewModel.activeChatMessages.collectAsState()
    val isLoadingChat by customerViewModel.isLoadingChat.collectAsState()

    var selectedPeer by remember { mutableStateOf<MessageContactItem?>(null) }
    var showNewChatDialog by remember { mutableStateOf(false) }
    var messageInput by remember { mutableStateOf("") }
    var isSending by remember { mutableStateOf(false) }

    val chatListState = rememberLazyListState()
    val isConsultant = userRole.equals("CONSULTANT", ignoreCase = true)

    // Sohbet listesi açıkken periyodik yenileme
    LaunchedEffect(selectedPeer == null) {
        if (selectedPeer == null) {
            customerViewModel.fetchMessageThreads()
            while (selectedPeer == null) {
                delay(10_000)
                customerViewModel.fetchMessageThreads()
            }
        }
    }

    // Aktif sohbet açıkken 4 saniyede bir canlı mesaj kontrolü
    LaunchedEffect(selectedPeer?.id) {
        val peer = selectedPeer ?: return@LaunchedEffect
        customerViewModel.fetchChatThread(peer.id, silent = false)
        while (selectedPeer?.id == peer.id) {
            delay(4_000)
            customerViewModel.fetchChatThread(peer.id, silent = true)
        }
    }

    // Yeni mesaj gelince en alta kaydır
    LaunchedEffect(activeChatMessages.size, selectedPeer?.id) {
        if (selectedPeer != null && activeChatMessages.isNotEmpty()) {
            chatListState.animateScrollToItem(activeChatMessages.size - 1)
        }
    }

    // Yeni Sohbet Kişi Seçme Diyaloğu
    if (showNewChatDialog) {
        AlertDialog(
            onDismissRequest = { showNewChatDialog = false },
            containerColor = CarvoCardSurface,
            title = {
                Text(
                    text = if (isConsultant) "Müşteri veya Danışman Seç" else "Satış Danışmanı Seç",
                    color = CarvoNavyPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp
                )
            },
            text = {
                if (contacts.isEmpty()) {
                    Text(
                        text = "Şu anda mesajlaşabileceğiniz kayıtlı kullanıcı bulunamadı.",
                        color = CarvoTextSecondary,
                        fontSize = 13.sp
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 340.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(contacts, key = { it.id }) { contact ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = CarvoBackground,
                                border = BorderStroke(1.dp, CarvoBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        showNewChatDialog = false
                                        selectedPeer = contact
                                    }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(CarvoNavyPrimary),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = getInitials(contact.fullName),
                                            color = CarvoGoldLight,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = contact.fullName,
                                            color = CarvoNavyPrimary,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = roleDisplayLabel(contact.role) +
                                                if (!contact.branchId.isNullOrBlank()) " • ${contact.branchId}" else "",
                                            color = CarvoTextSecondary,
                                            fontSize = 11.5.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.Default.ChatBubbleOutline,
                                        contentDescription = "Sohbet Başlat",
                                        tint = CarvoGoldAccent,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showNewChatDialog = false }) {
                    Text("Kapat", color = CarvoNavyPrimary, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    val currentPeer = selectedPeer
    if (currentPeer == null) {
        // ====================================================================
        // DURUM A: SOHBET LİSTESİ
        // ====================================================================
        Scaffold(
            containerColor = CarvoBackground,
            topBar = {
                if (isConsultant) {
                    TopAppBar(
                        title = {
                            Text(
                                text = "Mesajlarım",
                                color = CarvoCardSurface,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp
                            )
                        },
                        colors = TopAppBarDefaults.topAppBarColors(containerColor = CarvoNavyPrimary)
                    )
                } else {
                    CustomerCurvedHeader(
                        title = "Mesajlarım",
                        subtitle = "Carvo Satış Danışmanları",
                        titleColor = CarvoGoldAccent,
                        onNavigateBack = onNavigateBack
                    )
                }
            },
            floatingActionButton = {
                FloatingActionButton(
                    onClick = { showNewChatDialog = true },
                    containerColor = CarvoGoldAccent,
                    contentColor = CarvoNavyDark,
                    shape = CircleShape,
                    elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.AddComment,
                        contentDescription = "Yeni Mesaj",
                        modifier = Modifier.size(25.dp)
                    )
                }
            },
            bottomBar = {
                if (isConsultant) {
                    ConsultantBottomBar(
                        currentRoute = Screen.Messages.route,
                        unreadNotificationCount = unreadNotificationCount,
                        unreadMessageCount = totalUnread,
                        onNavigateTab = onNavigateTab
                    )
                } else {
                    CustomerBottomBar(
                        currentRoute = Screen.Messages.route,
                        unreadNotificationCount = unreadNotificationCount,
                        unreadMessageCount = totalUnread,
                        onNavigateTab = onNavigateTab
                    )
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .background(CarvoBackground)
            ) {
                when {
                    isLoadingThreads && threads.isEmpty() -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = CarvoGoldAccent)
                        }
                    }

                    threads.isEmpty() -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(28.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = CarvoNavyPrimary.copy(alpha = 0.08f),
                                modifier = Modifier.size(78.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Forum,
                                        contentDescription = null,
                                        tint = CarvoNavyPrimary,
                                        modifier = Modifier.size(38.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = "Henüz Mesajınız Yok",
                                color = CarvoNavyPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 17.sp,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = if (isConsultant)
                                    "Müşterilerinizle araç detayları, randevu ve fiyat teklifleri hakkında doğrudan buradan mesajlaşabilirsiniz."
                                else
                                    "Carvo satış danışmanlarıyla araçlar, ekspertiz, kredi veya randevular hakkında anlık olarak mesajlaşabilirsiniz.",
                                color = CarvoTextSecondary,
                                fontSize = 13.sp,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(18.dp))
                            Button(
                                onClick = { showNewChatDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = CarvoNavyPrimary),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.height(46.dp)
                            ) {
                                Icon(Icons.Default.Edit, contentDescription = null, tint = CarvoGoldAccent, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Yeni Sohbet Başlat", color = CarvoGoldLight, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    else -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // Hızlı Kişi Seçimi Şeridi (Müşteriler için Danışmanlar / Danışmanlar için Müşteriler)
                            if (contacts.isNotEmpty()) {
                                item {
                                    Text(
                                        text = if (isConsultant) "Hızlı İletişim" else "Satış Danışmanlarımız",
                                        color = CarvoNavyPrimary,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        modifier = Modifier.padding(bottom = 6.dp, start = 2.dp)
                                    )
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        items(contacts.take(10), key = { "quick_${it.id}" }) { contact ->
                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                modifier = Modifier
                                                    .width(68.dp)
                                                    .clickable { selectedPeer = contact }
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(48.dp)
                                                        .clip(CircleShape)
                                                        .background(
                                                            Brush.linearGradient(
                                                                listOf(CarvoNavyDark, CarvoNavyPrimary)
                                                            )
                                                        ),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        text = getInitials(contact.fullName),
                                                        color = CarvoGoldLight,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 14.sp
                                                    )
                                                }
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Text(
                                                    text = contact.fullName.substringBefore(" "),
                                                    color = CarvoNavyPrimary,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    textAlign = TextAlign.Center
                                                )
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = "Sohbetler",
                                        color = CarvoNavyPrimary,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        modifier = Modifier.padding(top = 4.dp, start = 2.dp)
                                    )
                                }
                            }

                            items(threads, key = { it.peerId }) { thread ->
                                MessageThreadRowCard(
                                    thread = thread,
                                    onClick = {
                                        selectedPeer = MessageContactItem(
                                            id = thread.peerId,
                                            fullName = thread.peerName,
                                            role = thread.peerRole,
                                            phone = thread.peerPhone,
                                            branchId = thread.peerBranch
                                        )
                                    }
                                )
                            }

                            item { Spacer(modifier = Modifier.height(76.dp)) }
                        }
                    }
                }
            }
        }
    } else {
        // ====================================================================
        // DURUM B: CANLI SOHBET EKRANI
        // ====================================================================
        val quickReplies = if (isConsultant) {
            listOf(
                "Merhaba, nasıl yardımcı olabilirim?",
                "Showroom'a test sürüşü için bekleriz.",
                "Ekspertiz raporunu paylaşabilirim."
            )
        } else {
            listOf(
                "Merhaba, araç hakkında bilgi alabilir miyim?",
                "Test sürüşü randevusu almak istiyorum.",
                "Kredi ve ödeme seçeneklerini öğrenebilir miyim?"
            )
        }

        Scaffold(
            containerColor = CarvoBackground,
            topBar = {
                if (isConsultant) {
                    TopAppBar(
                        title = {
                            Column {
                                Text(
                                    text = currentPeer.fullName,
                                    color = CarvoCardSurface,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 17.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${roleDisplayLabel(currentPeer.role)} • Carvo Mesajlaşma",
                                    color = CarvoGoldLight,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        },
                        navigationIcon = {
                            IconButton(
                                onClick = {
                                    selectedPeer = null
                                    customerViewModel.fetchMessageThreads()
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Geri",
                                    tint = CarvoCardSurface
                                )
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(containerColor = CarvoNavyPrimary)
                    )
                } else {
                    CustomerCurvedHeader(
                        title = currentPeer.fullName,
                        subtitle = "${roleDisplayLabel(currentPeer.role)} • Carvo Mesajlaşma",
                        titleColor = CarvoGoldAccent,
                        onNavigateBack = {
                            selectedPeer = null
                            customerViewModel.fetchMessageThreads()
                        }
                    )
                }
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .imePadding()
                    .navigationBarsPadding()
                    .background(CarvoBackground)
            ) {
                // Mesaj listesi
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    if (isLoadingChat && activeChatMessages.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = CarvoGoldAccent)
                        }
                    } else if (activeChatMessages.isEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Default.ChatBubbleOutline,
                                contentDescription = null,
                                tint = CarvoGoldAccent,
                                modifier = Modifier.size(44.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "${currentPeer.fullName} ile sohbeti başlatın",
                                color = CarvoNavyPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Aşağıdaki hazır mesajlardan birine dokunabilir veya kendi mesajınızı yazabilirsiniz.",
                                color = CarvoTextSecondary,
                                fontSize = 12.sp,
                                textAlign = TextAlign.Center
                            )
                        }
                    } else {
                        LazyColumn(
                            state = chatListState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(activeChatMessages, key = { it.id }) { msg ->
                                ChatBubbleItem(message = msg)
                            }
                        }
                    }
                }

                // Hazır Hızlı Mesajlar (sohbet boşsa veya girdi boşsa)
                if (activeChatMessages.isEmpty()) {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(quickReplies) { preset ->
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = CarvoCardSurface,
                                border = BorderStroke(1.dp, CarvoGoldAccent.copy(alpha = 0.65f)),
                                modifier = Modifier.clickable {
                                    if (!isSending) {
                                        isSending = true
                                        customerViewModel.sendDirectMessage(
                                            receiverId = currentPeer.id,
                                            content = preset
                                        ) { ok, err ->
                                            isSending = false
                                            if (!ok) Toast.makeText(context, err, Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                }
                            ) {
                                Text(
                                    text = preset,
                                    color = CarvoNavyPrimary,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                }

                // Mesaj Yazma Çubuğu
                Surface(
                    color = CarvoCardSurface,
                    shadowElevation = 8.dp,
                    border = BorderStroke(0.5.dp, CarvoBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = messageInput,
                            onValueChange = { messageInput = it },
                            placeholder = {
                                Text("Mesajınızı yazın...", color = CarvoTextSecondary, fontSize = 13.5.sp)
                            },
                            singleLine = false,
                            maxLines = 4,
                            shape = RoundedCornerShape(22.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = CarvoNavyPrimary,
                                unfocusedBorderColor = CarvoBorder,
                                focusedContainerColor = CarvoBackground,
                                unfocusedContainerColor = CarvoBackground,
                                cursorColor = CarvoNavyPrimary
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        val canSend = messageInput.trim().isNotEmpty() && !isSending
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(CircleShape)
                                .background(
                                    if (canSend)
                                        Brush.linearGradient(listOf(CarvoNavyDark, CarvoGoldAccent))
                                    else
                                        Brush.linearGradient(listOf(CarvoBorder, CarvoBorder))
                                )
                                .clickable(enabled = canSend) {
                                    val textToSend = messageInput.trim()
                                    if (textToSend.isEmpty()) return@clickable
                                    isSending = true
                                    messageInput = ""
                                    customerViewModel.sendDirectMessage(
                                        receiverId = currentPeer.id,
                                        content = textToSend
                                    ) { ok, err ->
                                        isSending = false
                                        if (!ok) {
                                            messageInput = textToSend
                                            Toast.makeText(context, err, Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSending) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp)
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
    }
}

@Composable
private fun MessageThreadRowCard(
    thread: MessageThreadSummary,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = CarvoCardSurface),
        border = BorderStroke(
            width = if (thread.unreadCount > 0) 1.3.dp else 1.dp,
            color = if (thread.unreadCount > 0) CarvoGoldAccent else CarvoBorder
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Avatar
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(CarvoNavyPrimary),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = getInitials(thread.peerName),
                    color = CarvoGoldLight,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.sp
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = thread.peerName,
                            color = CarvoNavyPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = CarvoGoldLight.copy(alpha = 0.7f)
                        ) {
                            Text(
                                text = roleDisplayLabel(thread.peerRole),
                                color = CarvoNavyDark,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = formatShortMessageTime(thread.lastMessageAt),
                        color = if (thread.unreadCount > 0) CarvoGoldAccent else CarvoTextSecondary,
                        fontSize = 11.sp,
                        fontWeight = if (thread.unreadCount > 0) FontWeight.Bold else FontWeight.Normal
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = thread.lastMessage,
                        color = if (thread.unreadCount > 0) CarvoNavyPrimary else CarvoTextSecondary,
                        fontWeight = if (thread.unreadCount > 0) FontWeight.SemiBold else FontWeight.Normal,
                        fontSize = 12.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )

                    if (thread.unreadCount > 0) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(CarvoGoldAccent),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (thread.unreadCount > 9) "9+" else "${thread.unreadCount}",
                                color = CarvoNavyDark,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatBubbleItem(message: DirectMessageItem) {
    val alignment = if (message.isMine) Alignment.End else Alignment.Start
    val bubbleColor = if (message.isMine) CarvoNavyDark else Color(0xFFE7ECF3)
    val textColor = if (message.isMine) Color.White else CarvoNavyPrimary
    val timeColor = if (message.isMine) Color.White.copy(alpha = 0.68f) else CarvoTextSecondary
    val bubbleShape = if (message.isMine) {
        RoundedCornerShape(topStart = 16.dp, topEnd = 4.dp, bottomStart = 16.dp, bottomEnd = 16.dp)
    } else {
        RoundedCornerShape(topStart = 4.dp, topEnd = 16.dp, bottomStart = 16.dp, bottomEnd = 16.dp)
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = alignment
    ) {
        Surface(
            shape = bubbleShape,
            color = bubbleColor,
            shadowElevation = 1.dp,
            modifier = Modifier.widthIn(max = 290.dp)
        ) {
            Column(modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp)) {
                Text(
                    text = message.content,
                    color = textColor,
                    fontSize = 13.5.sp,
                    lineHeight = 18.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.align(Alignment.End),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = formatShortMessageTime(message.createdAt),
                        color = timeColor,
                        fontSize = 10.sp
                    )
                    if (message.isMine) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Default.DoneAll,
                            contentDescription = null,
                            tint = if (message.isRead) CarvoGoldAccent else Color.White.copy(alpha = 0.55f),
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }
        }
    }
}

private fun getInitials(fullName: String): String {
    val parts = fullName.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
    return when {
        parts.isEmpty() -> "C"
        parts.size == 1 -> parts[0].take(2).uppercase()
        else -> "${parts.first().first()}${parts.last().first()}".uppercase()
    }
}

private fun roleDisplayLabel(role: String): String {
    return when (role.uppercase()) {
        "CONSULTANT" -> "Satış Danışmanı"
        "ADMIN" -> "Galeri Yöneticisi"
        else -> "Müşteri"
    }
}

private fun formatShortMessageTime(raw: String): String {
    if (raw.isBlank()) return ""
    // Beklenen formatlar: "2026-12-13T14:32:10.000Z" veya "2026-12-13 14:32:10"
    val timePart = when {
        raw.contains("T") -> raw.substringAfter("T").take(5)
        raw.contains(" ") -> raw.substringAfter(" ").take(5)
        else -> raw.take(5)
    }
    return if (timePart.length == 5 && timePart[2] == ':') timePart else raw.take(10)
}
