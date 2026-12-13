package com.example.carvo.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.carvo.data.model.RegisterRequest
import com.example.carvo.ui.components.NetworkSettingsDialog
import com.example.carvo.ui.theme.*
import com.example.carvo.ui.viewmodel.CarvoViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuthScreen(
    viewModel: CarvoViewModel,
    canNavigateBack: Boolean = false,
    onNavigateBack: () -> Unit,
    onAuthSuccess: () -> Unit
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) } // 0: Giriş Yap, 1: Kayıt Ol

    // Giriş Alanları
    var loginEmail by remember { mutableStateOf("") }
    var loginPassword by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }

    // Kayıt Alanları
    var regFullName by remember { mutableStateOf("") }
    var regEmail by remember { mutableStateOf("") }
    var regPhone by remember { mutableStateOf("") }
    var regPassword by remember { mutableStateOf("") }
    var regPasswordVisible by remember { mutableStateOf(false) }
    var regRole by remember { mutableStateOf("CUSTOMER") }
    var regBranch by remember { mutableStateOf("CRV-MASLAK-02 (Maslak Showroom)") }

    var isLoading by remember { mutableStateOf(false) }
    var errorBanner by remember { mutableStateOf<String?>(null) }
    var showNetworkDialog by remember { mutableStateOf(false) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = CarvoNavyDark,
        unfocusedTextColor = CarvoNavyDark,
        focusedBorderColor = CarvoGoldAccent,
        unfocusedBorderColor = CarvoBorder,
        focusedLabelColor = CarvoNavyPrimary,
        unfocusedLabelColor = CarvoTextSecondary,
        focusedPlaceholderColor = CarvoTextSecondary,
        unfocusedPlaceholderColor = CarvoTextSecondary,
        focusedLeadingIconColor = CarvoGoldAccent,
        unfocusedLeadingIconColor = CarvoNavyLight,
        cursorColor = CarvoNavyPrimary,
        focusedContainerColor = CarvoCardSurface,
        unfocusedContainerColor = CarvoBackground.copy(alpha = 0.45f)
    )

    if (showNetworkDialog) {
        NetworkSettingsDialog(
            viewModel = viewModel,
            onDismiss = { showNetworkDialog = false }
        )
    }

    Scaffold(
        containerColor = CarvoBackground
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding())
                .background(CarvoBackground)
                .verticalScroll(rememberScrollState())
        ) {
            // 1. LUXURY CARVO HERO BANNER (Ana Ekranlarla Birebir Tasarım Dili)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(232.dp)
                    .background(CarvoBackground)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(216.dp)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(CarvoNavyDark, Color(0xFF16243A), CarvoNavyPrimary)
                            )
                        )
                ) {
                    AsyncImage(
                        model = "https://images.unsplash.com/photo-1503376780353-7e6692767b70?auto=format&fit=crop&w=1080&q=80",
                        contentDescription = "Carvo Showroom",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        CarvoNavyDark.copy(alpha = 0.88f),
                                        CarvoNavyPrimary.copy(alpha = 0.56f),
                                        CarvoNavyDark.copy(alpha = 0.88f)
                                    )
                                )
                            )
                    )
                }

                // Alt kavisli geçiş + ince altın şerit
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(36.dp)
                        .align(Alignment.BottomCenter)
                ) {
                    val w = size.width
                    val h = size.height

                    val cutout = Path().apply {
                        moveTo(0f, 0f)
                        quadraticTo(w / 2f, h * 0.95f, w, 0f)
                        lineTo(w, h)
                        lineTo(0f, h)
                        close()
                    }
                    drawPath(path = cutout, color = CarvoBackground)

                    val goldRim = Path().apply {
                        moveTo(0f, 0f)
                        quadraticTo(w / 2f, h * 0.95f, w, 0f)
                    }
                    drawPath(
                        path = goldRim,
                        color = CarvoGoldAccent.copy(alpha = 0.8f),
                        style = Stroke(width = 1.6.dp.toPx())
                    )
                }

                // Sol üst: Opsiyonel geri butonu
                if (canNavigateBack) {
                    Surface(
                        shape = CircleShape,
                        color = CarvoNavyDark.copy(alpha = 0.72f),
                        border = BorderStroke(1.dp, CarvoGoldAccent.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .statusBarsPadding()
                            .padding(top = 10.dp, start = 14.dp)
                            .size(38.dp)
                            .clip(CircleShape)
                            .clickable { onNavigateBack() }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Geri",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                // Sağ üst: İnce sunucu / Wi-Fi ayar butonu (fiziksel cihaz bağlantısı için)
                Surface(
                    shape = CircleShape,
                    color = CarvoNavyDark.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, CarvoGoldAccent.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .statusBarsPadding()
                        .padding(top = 10.dp, end = 14.dp)
                        .size(38.dp)
                        .clip(CircleShape)
                        .clickable { showNetworkDialog = true }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Dns,
                            contentDescription = "Sunucu Ayarı",
                            tint = CarvoGoldAccent,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }

                // Merkez: CARVO Marka İmzası
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .statusBarsPadding()
                        .padding(bottom = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "C A R V O",
                        color = Color.White,
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 6.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Box(
                        modifier = Modifier
                            .width(46.dp)
                            .height(2.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(CarvoGoldAccent)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "DİJİTAL OTOMOTİV DENEYİMİ",
                        color = CarvoGoldLight.copy(alpha = 0.9f),
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 2.2.sp
                    )
                }
            }

            // 2. ANA İÇERİK ALANI
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // MODERN HAP SEKME SEÇİCİ (GİRİŞ YAP / KAYIT OL)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = CarvoCardSurface,
                    border = BorderStroke(1.dp, CarvoBorder),
                    shadowElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        AuthSegmentedTab(
                            label = "Giriş Yap",
                            selected = selectedTab == 0,
                            modifier = Modifier.weight(1f),
                            onClick = { selectedTab = 0; errorBanner = null }
                        )
                        AuthSegmentedTab(
                            label = "Kayıt Ol",
                            selected = selectedTab == 1,
                            modifier = Modifier.weight(1f),
                            onClick = { selectedTab = 1; errorBanner = null }
                        )
                    }
                }

                // HATA MESAJI KARTI
                errorBanner?.let { err ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFFFFEBEE),
                        border = BorderStroke(1.dp, Color(0xFFEF9A9A)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.ErrorOutline,
                                contentDescription = null,
                                tint = Color(0xFFC62828),
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = err,
                                fontSize = 12.sp,
                                color = Color(0xFFB71C1C),
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(
                                onClick = { showNetworkDialog = true },
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text("Ağ Ayarı", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = CarvoNavyPrimary)
                            }
                        }
                    }
                }

                if (selectedTab == 0) {
                    // 3A. GİRİŞ YAP KARTI
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = CarvoCardSurface),
                        border = BorderStroke(1.dp, CarvoBorder.copy(alpha = 0.8f)),
                        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "Hoş Geldiniz",
                                    fontSize = 19.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = CarvoNavyPrimary
                                )
                                Text(
                                    text = "Carvo hesabınıza giriş yaparak devam edin",
                                    fontSize = 12.sp,
                                    color = CarvoTextSecondary
                                )
                            }

                            OutlinedTextField(
                                value = loginEmail,
                                onValueChange = { loginEmail = it; errorBanner = null },
                                label = { Text("E-posta veya Telefon") },
                                placeholder = { Text("ornek@carvo.com") },
                                leadingIcon = { Icon(Icons.Default.Email, contentDescription = null) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                colors = fieldColors,
                                modifier = Modifier.fillMaxWidth()
                            )

                            OutlinedTextField(
                                value = loginPassword,
                                onValueChange = { loginPassword = it; errorBanner = null },
                                label = { Text("Şifre") },
                                leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                                trailingIcon = {
                                    IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                        Icon(
                                            imageVector = if (passwordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                            contentDescription = if (passwordVisible) "Gizle" else "Göster",
                                            tint = CarvoTextSecondary
                                        )
                                    }
                                },
                                visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                colors = fieldColors,
                                modifier = Modifier.fillMaxWidth()
                            )

                            Button(
                                onClick = {
                                    if (loginEmail.isBlank() || loginPassword.isBlank()) {
                                        Toast.makeText(context, "Lütfen e-posta ve şifrenizi giriniz", Toast.LENGTH_SHORT).show()
                                        return@Button
                                    }
                                    isLoading = true
                                    errorBanner = null
                                    viewModel.login(loginEmail, loginPassword) { success, msg ->
                                        isLoading = false
                                        if (success) {
                                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                            onAuthSuccess()
                                        } else {
                                            errorBanner = msg
                                        }
                                    }
                                },
                                enabled = !isLoading,
                                colors = ButtonDefaults.buttonColors(containerColor = CarvoNavyPrimary),
                                shape = RoundedCornerShape(14.dp),
                                elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                            ) {
                                if (isLoading) {
                                    CircularProgressIndicator(
                                        color = CarvoGoldAccent,
                                        strokeWidth = 2.5.dp,
                                        modifier = Modifier.size(22.dp)
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.Login,
                                        contentDescription = null,
                                        tint = CarvoGoldAccent,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Giriş Yap",
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp
                                    )
                                }
                            }

                            // İnce ayraç + Hızlı Test Hesapları
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                HorizontalDivider(color = CarvoDivider, modifier = Modifier.weight(1f))
                                Text(
                                    text = "  Hızlı Giriş  ",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = CarvoTextSecondary
                                )
                                HorizontalDivider(color = CarvoDivider, modifier = Modifier.weight(1f))
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                QuickDemoAccountTile(
                                    label = "Yönetici",
                                    icon = Icons.Default.WorkspacePremium,
                                    selected = loginEmail == "admin@carvo.com",
                                    modifier = Modifier.weight(1f)
                                ) {
                                    loginEmail = "admin@carvo.com"
                                    loginPassword = "admin123"
                                    errorBanner = null
                                }
                                QuickDemoAccountTile(
                                    label = "Danışman",
                                    icon = Icons.Default.Badge,
                                    selected = loginEmail == "ahmet@carvo.com",
                                    modifier = Modifier.weight(1f)
                                ) {
                                    loginEmail = "ahmet@carvo.com"
                                    loginPassword = "consultant123"
                                    errorBanner = null
                                }
                                QuickDemoAccountTile(
                                    label = "Müşteri",
                                    icon = Icons.Default.DirectionsCar,
                                    selected = loginEmail == "musteri@carvo.com",
                                    modifier = Modifier.weight(1f)
                                ) {
                                    loginEmail = "musteri@carvo.com"
                                    loginPassword = "customer123"
                                    errorBanner = null
                                }
                            }
                        }
                    }
                } else {
                    // 3B. KAYIT OL KARTI
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = CarvoCardSurface),
                        border = BorderStroke(1.dp, CarvoBorder.copy(alpha = 0.8f)),
                        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "Yeni Hesap Oluştur",
                                    fontSize = 19.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = CarvoNavyPrimary
                                )
                                Text(
                                    text = "Bilgilerinizi girerek Carvo ailesine katılın",
                                    fontSize = 12.sp,
                                    color = CarvoTextSecondary
                                )
                            }

                            OutlinedTextField(
                                value = regFullName,
                                onValueChange = { regFullName = it },
                                label = { Text("Ad Soyad") },
                                placeholder = { Text("Örn: Murat Yıldız") },
                                leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                colors = fieldColors,
                                modifier = Modifier.fillMaxWidth()
                            )

                            OutlinedTextField(
                                value = regEmail,
                                onValueChange = { regEmail = it },
                                label = { Text("E-posta Adresi") },
                                placeholder = { Text("murat@carvo.com") },
                                leadingIcon = { Icon(Icons.Default.Email, contentDescription = null) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                colors = fieldColors,
                                modifier = Modifier.fillMaxWidth()
                            )

                            OutlinedTextField(
                                value = regPhone,
                                onValueChange = { regPhone = it },
                                label = { Text("Telefon Numarası") },
                                placeholder = { Text("0532 000 00 00") },
                                leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                colors = fieldColors,
                                modifier = Modifier.fillMaxWidth()
                            )

                            OutlinedTextField(
                                value = regPassword,
                                onValueChange = { regPassword = it },
                                label = { Text("Şifre") },
                                leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                                trailingIcon = {
                                    IconButton(onClick = { regPasswordVisible = !regPasswordVisible }) {
                                        Icon(
                                            imageVector = if (regPasswordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                            contentDescription = if (regPasswordVisible) "Gizle" else "Göster",
                                            tint = CarvoTextSecondary
                                        )
                                    }
                                },
                                visualTransformation = if (regPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                colors = fieldColors,
                                modifier = Modifier.fillMaxWidth()
                            )

                            Text(
                                text = "Hesap Türü",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = CarvoNavyPrimary
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(
                                    "CUSTOMER" to "Müşteri",
                                    "CONSULTANT" to "Danışman",
                                    "ADMIN" to "Yönetici"
                                ).forEach { (code, title) ->
                                    val isSel = regRole == code
                                    Surface(
                                        shape = RoundedCornerShape(11.dp),
                                        color = if (isSel) CarvoNavyPrimary else CarvoBackground,
                                        border = BorderStroke(1.dp, if (isSel) CarvoGoldAccent else CarvoBorder),
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable { regRole = code }
                                    ) {
                                        Text(
                                            text = title,
                                            color = if (isSel) CarvoGoldLight else CarvoNavyPrimary,
                                            fontSize = 12.sp,
                                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.padding(vertical = 10.dp)
                                        )
                                    }
                                }
                            }

                            if (regRole != "CUSTOMER") {
                                FormDropdownSelector(
                                    label = "Şube / Lokasyon",
                                    options = listOf(
                                        "CRV-MERKEZ-01 (Genel Müdürlük)",
                                        "CRV-MASLAK-02 (Maslak Showroom)",
                                        "CRV-KADIKOY-03 (Kadıköy Şube)",
                                        "CRV-ANKARA-04 (Ankara Çankaya)",
                                        "CRV-IZMIR-05 (İzmir Alsancak)"
                                    ),
                                    selected = regBranch,
                                    onSelect = { regBranch = it }
                                )
                            }

                            Button(
                                onClick = {
                                    if (regFullName.isBlank() || regEmail.isBlank() || regPassword.isBlank()) {
                                        Toast.makeText(context, "Lütfen Ad Soyad, E-posta ve Şifre alanlarını doldurunuz", Toast.LENGTH_SHORT).show()
                                        return@Button
                                    }
                                    isLoading = true
                                    errorBanner = null
                                    val cleanBranch = regBranch.substringBefore(" ").trim()
                                    val req = RegisterRequest(
                                        fullName = regFullName,
                                        email = regEmail,
                                        password = regPassword,
                                        phone = regPhone.ifBlank { null },
                                        role = regRole,
                                        branchId = cleanBranch
                                    )
                                    viewModel.register(req) { success, msg ->
                                        isLoading = false
                                        if (success) {
                                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                            onAuthSuccess()
                                        } else {
                                            errorBanner = msg
                                        }
                                    }
                                },
                                enabled = !isLoading,
                                colors = ButtonDefaults.buttonColors(containerColor = CarvoGoldAccent),
                                shape = RoundedCornerShape(14.dp),
                                elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                            ) {
                                if (isLoading) {
                                    CircularProgressIndicator(
                                        color = CarvoNavyDark,
                                        strokeWidth = 2.5.dp,
                                        modifier = Modifier.size(22.dp)
                                    )
                                } else {
                                    Icon(Icons.Default.PersonAdd, contentDescription = null, tint = CarvoNavyDark, modifier = Modifier.size(20.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Hesap Oluştur", color = CarvoNavyDark, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
            }
        }
    }
}

@Composable
private fun AuthSegmentedTab(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(11.dp),
        color = if (selected) CarvoNavyPrimary else Color.Transparent,
        modifier = modifier
            .clip(RoundedCornerShape(11.dp))
            .clickable { onClick() }
    ) {
        Text(
            text = label,
            color = if (selected) CarvoGoldLight else CarvoTextSecondary,
            fontSize = 13.5.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(vertical = 11.dp)
        )
    }
}

@Composable
private fun QuickDemoAccountTile(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (selected) CarvoNavyPrimary else CarvoBackground,
        border = BorderStroke(1.dp, if (selected) CarvoGoldAccent else CarvoBorder),
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() }
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) CarvoGoldAccent else CarvoNavyPrimary,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = label,
                color = if (selected) CarvoGoldLight else CarvoNavyPrimary,
                fontSize = 11.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}
