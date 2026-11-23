package com.example.carvo.ui.screens

import android.widget.Toast
import androidx.compose.foundation.Image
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.carvo.R
import com.example.carvo.data.model.RegisterRequest
import com.example.carvo.ui.theme.*
import com.example.carvo.ui.viewmodel.CarvoViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuthScreen(
    viewModel: CarvoViewModel,
    onNavigateBack: () -> Unit,
    onAuthSuccess: () -> Unit
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableStateOf(0) } // 0: Giriş Yap, 1: Hesap Ekle

    // Giriş Alanları
    var loginEmail by remember { mutableStateOf("admin@carvo.com") }
    var loginPassword by remember { mutableStateOf("admin123") }
    var passwordVisible by remember { mutableStateOf(false) }

    // Kayıt / Hesap Ekle Alanları
    var regFullName by remember { mutableStateOf("") }
    var regEmail by remember { mutableStateOf("") }
    var regPhone by remember { mutableStateOf("") }
    var regPassword by remember { mutableStateOf("") }
    var regRole by remember { mutableStateOf("CONSULTANT") } // CONSULTANT, CUSTOMER, ADMIN
    var regBranch by remember { mutableStateOf("CRV-MASLAK-02") }

    var isLoading by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (selectedTab == 0) "Kullanıcı Girişi" else "Yeni Hesap Ekle",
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
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(CarvoBackground)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // LOGO
            Image(
                painter = painterResource(id = R.drawable.carvo_app_logo),
                contentDescription = "Carvo Logo",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxWidth(0.75f)
                    .aspectRatio(1024f / 571f)
            )

            Spacer(modifier = Modifier.height(18.dp))

            // TAB SEÇİCİ (GİRİŞ YAP / HESAP EKLE)
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = CarvoCardSurface,
                contentColor = CarvoNavyPrimary,
                modifier = Modifier.fillMaxWidth()
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = {
                        Text(
                            text = "Giriş Yap",
                            fontWeight = if (selectedTab == 0) FontWeight.Bold else FontWeight.Normal,
                            color = if (selectedTab == 0) CarvoGoldAccent else CarvoTextSecondary
                        )
                    }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = {
                        Text(
                            text = "Hesap Ekle",
                            fontWeight = if (selectedTab == 1) FontWeight.Bold else FontWeight.Normal,
                            color = if (selectedTab == 1) CarvoGoldAccent else CarvoTextSecondary
                        )
                    }
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            if (selectedTab == 0) {
                // GİRİŞ YAP FORMU
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = CarvoCardSurface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = "Carvo Hesabınıza Giriş Yapın",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = CarvoNavyPrimary
                        )

                        OutlinedTextField(
                            value = loginEmail,
                            onValueChange = { loginEmail = it },
                            label = { Text("E-posta Adresi") },
                            leadingIcon = { Icon(Icons.Default.Email, contentDescription = null, tint = CarvoNavyLight) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = loginPassword,
                            onValueChange = { loginPassword = it },
                            label = { Text("Şifre") },
                            leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null, tint = CarvoNavyLight) },
                            trailingIcon = {
                                IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                    Icon(
                                        imageVector = if (passwordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                        contentDescription = null,
                                        tint = CarvoTextSecondary
                                    )
                                }
                            },
                            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        // Hızlı Demo Doldurma Butonları
                        Text("Hızlı Test Hesapları:", fontSize = 11.sp, color = CarvoTextSecondary)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AssistChip(
                                onClick = {
                                    loginEmail = "admin@carvo.com"
                                    loginPassword = "admin123"
                                },
                                label = { Text("👑 Yönetici", fontSize = 11.sp) }
                            )
                            AssistChip(
                                onClick = {
                                    loginEmail = "ahmet@carvo.com"
                                    loginPassword = "consultant123"
                                },
                                label = { Text("💼 Danışman", fontSize = 11.sp) }
                            )
                        }

                        Button(
                            onClick = {
                                if (loginEmail.isBlank() || loginPassword.isBlank()) {
                                    Toast.makeText(context, "Lütfen e-posta ve şifrenizi giriniz", Toast.LENGTH_SHORT).show()
                                    return@Button
                                }
                                isLoading = true
                                viewModel.login(loginEmail, loginPassword) { success, msg ->
                                    isLoading = false
                                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                    if (success) {
                                        onAuthSuccess()
                                    }
                                }
                            },
                            enabled = !isLoading,
                            colors = ButtonDefaults.buttonColors(containerColor = CarvoNavyPrimary),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(color = CarvoGoldAccent, modifier = Modifier.size(22.dp))
                            } else {
                                Icon(Icons.Default.Login, contentDescription = null, tint = CarvoGoldAccent)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Giriş Yap", color = CarvoCardSurface, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            }
                        }
                    }
                }
            } else {
                // HESAP EKLE FORMU
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = CarvoCardSurface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Yeni Carvo Kullanıcısı / Danışman Ekle",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = CarvoNavyPrimary
                        )

                        OutlinedTextField(
                            value = regFullName,
                            onValueChange = { regFullName = it },
                            label = { Text("Ad Soyad") },
                            placeholder = { Text("Örn: Murat Yıldız") },
                            leadingIcon = { Icon(Icons.Default.Person, contentDescription = null, tint = CarvoNavyLight) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = regEmail,
                            onValueChange = { regEmail = it },
                            label = { Text("E-posta Adresi") },
                            placeholder = { Text("murat@carvo.com") },
                            leadingIcon = { Icon(Icons.Default.Email, contentDescription = null, tint = CarvoNavyLight) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = regPhone,
                            onValueChange = { regPhone = it },
                            label = { Text("Telefon Numarası") },
                            placeholder = { Text("0532 000 00 00") },
                            leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null, tint = CarvoNavyLight) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = regPassword,
                            onValueChange = { regPassword = it },
                            label = { Text("Şifre") },
                            leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null, tint = CarvoNavyLight) },
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        // Rol Seçimi
                        Text("Kullanıcı Rolü", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = CarvoNavyPrimary)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = regRole == "CONSULTANT",
                                onClick = { regRole = "CONSULTANT" },
                                label = { Text("Danışman") }
                            )
                            FilterChip(
                                selected = regRole == "CUSTOMER",
                                onClick = { regRole = "CUSTOMER" },
                                label = { Text("Müşteri") }
                            )
                            FilterChip(
                                selected = regRole == "ADMIN",
                                onClick = { regRole = "ADMIN" },
                                label = { Text("Yönetici") }
                            )
                        }

                        // Şube Seçimi
                        FormDropdownSelector(
                            label = "Çalıştığı Şube / Lokasyon",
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

                        Button(
                            onClick = {
                                if (regFullName.isBlank() || regEmail.isBlank() || regPassword.isBlank()) {
                                    Toast.makeText(context, "Lütfen gerekli alanları doldurunuz", Toast.LENGTH_SHORT).show()
                                    return@Button
                                }
                                isLoading = true
                                val req = RegisterRequest(
                                    fullName = regFullName,
                                    email = regEmail,
                                    password = regPassword,
                                    phone = regPhone.ifBlank { null },
                                    role = regRole,
                                    branchId = regBranch
                                )
                                viewModel.register(req) { success, msg ->
                                    isLoading = false
                                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                    if (success) {
                                        onAuthSuccess()
                                    }
                                }
                            },
                            enabled = !isLoading,
                            colors = ButtonDefaults.buttonColors(containerColor = CarvoGoldAccent),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(color = CarvoNavyDark, modifier = Modifier.size(22.dp))
                            } else {
                                Icon(Icons.Default.PersonAdd, contentDescription = null, tint = CarvoNavyDark)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Hesap Oluştur ve Başla", color = CarvoNavyDark, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}
