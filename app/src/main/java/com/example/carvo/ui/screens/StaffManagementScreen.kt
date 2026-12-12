package com.example.carvo.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.carvo.data.model.RegisterRequest
import com.example.carvo.ui.theme.*
import com.example.carvo.ui.viewmodel.CarvoViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StaffManagementScreen(
    viewModel: CarvoViewModel,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val staffUsers by viewModel.staffUsers.collectAsState()
    var showAddDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.fetchStaffUsers()
    }

    if (showAddDialog) {
        var fullName by remember { mutableStateOf("") }
        var email by remember { mutableStateOf("") }
        var phone by remember { mutableStateOf("") }
        var password by remember { mutableStateOf("consultant123") }
        var role by remember { mutableStateOf("CONSULTANT") }
        var branch by remember { mutableStateOf("CRV-MASLAK-02") }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Yeni Personel Ekle", fontWeight = FontWeight.Bold, color = CarvoNavyPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = fullName, onValueChange = { fullName = it }, label = { Text("Ad Soyad") }, singleLine = true)
                    OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("E-posta") }, singleLine = true)
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Telefon") }, singleLine = true)
                    OutlinedTextField(value = password, onValueChange = { password = it }, label = { Text("Şifre") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = role == "CONSULTANT", onClick = { role = "CONSULTANT" }, label = { Text("Danışman") })
                        FilterChip(selected = role == "ADMIN", onClick = { role = "ADMIN" }, label = { Text("Yönetici") })
                    }
                    OutlinedTextField(value = branch, onValueChange = { branch = it }, label = { Text("Şube Kodu") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (fullName.isBlank() || email.isBlank() || password.isBlank()) return@Button
                        viewModel.createStaffUser(
                            RegisterRequest(fullName, email, password, phone.ifBlank { null }, role, branch)
                        ) { ok, msg ->
                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                            if (ok) showAddDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CarvoNavyPrimary)
                ) {
                    Text("Kaydet", color = CarvoCardSurface)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text("İptal") }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Personel & Kullanıcı Yönetimi", fontWeight = FontWeight.Bold, color = CarvoCardSurface) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Geri", tint = CarvoCardSurface)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = CarvoNavyPrimary)
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { showAddDialog = true }, containerColor = CarvoGoldAccent, contentColor = CarvoNavyDark) {
                Icon(Icons.Default.PersonAdd, contentDescription = "Personel Ekle")
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(CarvoBackground),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(staffUsers, key = { it.id }) { user ->
                val (roleLabel, roleBg) = when (user.role) {
                    "ADMIN" -> "Patron / Yönetici" to CarvoGoldAccent
                    "CONSULTANT" -> "Satış Danışmanı" to CarvoNavyPrimary
                    else -> "Müşteri" to CarvoSuccessGreen
                }
                Card(shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = CarvoCardSurface)) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.size(40.dp).background(CarvoBackground, CircleShape), contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Person, contentDescription = null, tint = CarvoNavyPrimary)
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(user.fullName, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = CarvoNavyPrimary)
                            Text("${user.email} • ${user.branchId ?: "Merkez"}", fontSize = 11.sp, color = CarvoTextSecondary)
                            Surface(shape = RoundedCornerShape(6.dp), color = roleBg.copy(alpha = 0.16f), modifier = Modifier.padding(top = 4.dp)) {
                                Text(roleLabel, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = CarvoNavyPrimary, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                            }
                        }
                        if (!user.phone.isNullOrBlank()) {
                            IconButton(onClick = {
                                context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${user.phone}")))
                            }) {
                                Icon(Icons.Default.Phone, contentDescription = "Ara", tint = CarvoGoldAccent)
                            }
                        }
                    }
                }
            }
        }
    }
}
