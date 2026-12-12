package com.example.carvo.ui.screens.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.carvo.data.model.AdminUserItem
import com.example.carvo.data.model.AdminUserWriteRequest
import com.example.carvo.ui.viewmodel.AdminViewModel

/**
 * İşletme Sahibi (ADMIN) Personel & Kullanıcı Yönetimi:
 * - Ekleme (POST /api/admin/users), Düzenleme (PUT /api/admin/users/:id), Silme (DELETE /api/admin/users/:id)
 * - Tam Türkçe UTF-8 karakter desteği (ç, ğ, ı, İ, ö, ş, ü)
 * Dosya Sahibi: Nazife Boharalı (feat/admin-panel)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminStaffManagementScreen(
    adminViewModel: AdminViewModel,
    onNavigateBack: () -> Unit
) {
    val users by adminViewModel.users.collectAsState()
    val isLoading by adminViewModel.isLoading.collectAsState()
    val statusMessage by adminViewModel.statusMessage.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    var showCreateDialog by remember { mutableStateOf(false) }
    var userToEdit by remember { mutableStateOf<AdminUserItem?>(null) }
    var userToDelete by remember { mutableStateOf<AdminUserItem?>(null) }

    LaunchedEffect(Unit) {
        adminViewModel.loadUsers()
    }

    LaunchedEffect(statusMessage) {
        statusMessage?.let {
            snackbarHostState.showSnackbar(it)
            adminViewModel.clearMessage()
        }
    }

    // Yeni Personel Ekle Dialogu
    if (showCreateDialog) {
        AdminUserFormDialog(
            title = "Yeni Personel Ekle",
            initialUser = null,
            onDismiss = { showCreateDialog = false },
            onConfirm = { req ->
                adminViewModel.createUser(req) {
                    showCreateDialog = false
                }
            }
        )
    }

    // Personel Düzenle Dialogu (PUT /api/admin/users/:id)
    if (userToEdit != null) {
        AdminUserFormDialog(
            title = "Personel Bilgilerini Düzenle",
            initialUser = userToEdit,
            onDismiss = { userToEdit = null },
            onConfirm = { req ->
                adminViewModel.updateUser(userToEdit!!.id, req) {
                    userToEdit = null
                }
            }
        )
    }

    // Personel Sil Onay Penceresi (DELETE /api/admin/users/:id)
    if (userToDelete != null) {
        AlertDialog(
            onDismissRequest = { userToDelete = null },
            title = { Text("Kullanıcıyı Sil", fontWeight = FontWeight.Bold) },
            text = {
                Text("${userToDelete!!.fullName} (${userToDelete!!.email}) kullanıcısını silmek istediğinize emin misiniz?")
            },
            confirmButton = {
                Button(
                    onClick = {
                        adminViewModel.deleteUser(userToDelete!!.id) {
                            userToDelete = null
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626))
                ) {
                    Text("Evet, Sil")
                }
            },
            dismissButton = {
                TextButton(onClick = { userToDelete = null }) { Text("Vazgeç") }
            }
        )
    }

    Scaffold(
        containerColor = Color(0xFFF4F6F9),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Personel & Kullanıcı Yönetimi", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                        Text("${users.size} aktif kullanıcı", fontSize = 11.5.sp, color = Color(0xFFE5C158))
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri", tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFF1B263B),
                    titleContentColor = Color.White
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreateDialog = true },
                containerColor = Color(0xFFC59B27),
                contentColor = Color(0xFF1B263B)
            ) {
                Icon(Icons.Default.PersonAdd, contentDescription = "Personel Ekle")
            }
        }
    ) { innerPadding ->
        if (isLoading && users.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = Color(0xFFC59B27))
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(users, key = { it.id }) { user ->
                    val (roleLabel, roleBg, roleText) = when (user.role) {
                        "ADMIN" -> Triple("İşletme Sahibi", Color(0xFFFEF3C7), Color(0xFF92400E))
                        "CONSULTANT" -> Triple("Satış Danışmanı", Color(0xFFE0E7FF), Color(0xFF1E3A8A))
                        else -> Triple("Müşteri", Color(0xFFDCFCE7), Color(0xFF166534))
                    }

                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(user.fullName, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Color(0xFF1B263B))
                                    Text(user.email, fontSize = 12.sp, color = Color(0xFF64748B))
                                    Text(
                                        "${user.phone ?: "-"} • Şube: ${user.branchId ?: "CRV-MERKEZ-01"}",
                                        fontSize = 11.5.sp,
                                        color = Color(0xFF475569)
                                    )
                                }
                                Surface(shape = RoundedCornerShape(8.dp), color = roleBg) {
                                    Text(
                                        roleLabel,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = roleText,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedButton(
                                    onClick = { userToEdit = user },
                                    border = BorderStroke(1.dp, Color(0xFF1B263B)),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 5.dp),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(14.dp), tint = Color(0xFF1B263B))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Düzenle", fontSize = 12.sp, color = Color(0xFF1B263B))
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                OutlinedButton(
                                    onClick = { userToDelete = user },
                                    border = BorderStroke(1.dp, Color(0xFFDC2626)),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 5.dp),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(14.dp), tint = Color(0xFFDC2626))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Sil", fontSize = 12.sp, color = Color(0xFFDC2626))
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
private fun AdminUserFormDialog(
    title: String,
    initialUser: AdminUserItem?,
    onDismiss: () -> Unit,
    onConfirm: (AdminUserWriteRequest) -> Unit
) {
    var fullName by remember { mutableStateOf(initialUser?.fullName ?: "") }
    var email by remember { mutableStateOf(initialUser?.email ?: "") }
    var phone by remember { mutableStateOf(initialUser?.phone ?: "") }
    var password by remember { mutableStateOf("consultant123") }
    var role by remember { mutableStateOf(initialUser?.role ?: "CONSULTANT") }
    var branchId by remember { mutableStateOf(initialUser?.branchId ?: "CRV-MERKEZ-01") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontWeight = FontWeight.Bold, fontSize = 16.sp) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it },
                    label = { Text("Ad Soyad") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        keyboardType = KeyboardType.Text
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("E-posta *") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Telefon") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth()
                )
                if (initialUser == null) {
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("Başlangıç Şifresi") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                OutlinedTextField(
                    value = branchId,
                    onValueChange = { branchId = it },
                    label = { Text("Şube") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = role == "CONSULTANT",
                        onClick = { role = "CONSULTANT" },
                        label = { Text("Satış Danışmanı", fontSize = 12.sp) }
                    )
                    FilterChip(
                        selected = role == "ADMIN",
                        onClick = { role = "ADMIN" },
                        label = { Text("İşletme Sahibi", fontSize = 12.sp) }
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (fullName.isNotBlank() && email.isNotBlank()) {
                        onConfirm(
                            AdminUserWriteRequest(
                                fullName = fullName.trim(),
                                email = email.trim(),
                                phone = phone.trim().ifEmpty { null },
                                password = if (initialUser == null) password else null,
                                role = role,
                                branchId = branchId.trim().ifEmpty { "CRV-MERKEZ-01" }
                            )
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1B263B))
            ) {
                Text("Kaydet", color = Color(0xFFE5C158))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("İptal") }
        }
    )
}
