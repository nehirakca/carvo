package com.example.carvo.ui.screens.admin

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.carvo.data.model.AdminConsultantLite
import com.example.carvo.data.model.AdminCreateCustomerRequest
import com.example.carvo.data.model.AdminCustomerItem
import com.example.carvo.data.util.ArchiveExportHelper
import com.example.carvo.data.util.DownloadedExportFile
import com.example.carvo.ui.viewmodel.AdminViewModel
import com.example.carvo.ui.viewmodel.CarvoViewModel
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale

private fun formatBudget(v: Double?): String {
    if (v == null || v <= 0) return "-"
    val nf = NumberFormat.getNumberInstance(Locale.forLanguageTag("tr-TR"))
    nf.maximumFractionDigits = 0
    return "${nf.format(v)} ₺"
}

/**
 * İşletme Sahibi (ADMIN) Müşterilerim — /api/admin/customers bağlı
 * - Her kartta "İlgilenen Danışman: [Ad Soyad]" veya "Atanmamış" rozeti + hızlı danışman atama seçicisi
 * - Tam Türkçe UTF-8 karakter destekli yeni müşteri ekleme formu
 * Dosya Sahibi: Nazife Boharalı (feat/admin-panel)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminCustomersScreen(
    viewModel: CarvoViewModel,
    adminViewModel: AdminViewModel,
    onNavigateBack: () -> Unit
) {
    val customers by adminViewModel.customers.collectAsState()
    val consultants by adminViewModel.consultants.collectAsState()
    val isLoading by adminViewModel.isLoading.collectAsState()
    val statusMessage by adminViewModel.statusMessage.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var selectedType by remember { mutableStateOf("ALL") }
    var searchQuery by remember { mutableStateOf("") }
    var customerForAssign by remember { mutableStateOf<AdminCustomerItem?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }
    var customerToEdit by remember { mutableStateOf<AdminCustomerItem?>(null) }
    var customerToDelete by remember { mutableStateOf<AdminCustomerItem?>(null) }
    var exportingExcel by remember { mutableStateOf(false) }
    var downloadedExcel by remember { mutableStateOf<DownloadedExportFile?>(null) }

    if (downloadedExcel != null) {
        ExcelDownloadedDialog(
            exported = downloadedExcel!!,
            onDismiss = { downloadedExcel = null },
            onShare = { ArchiveExportHelper.shareFile(context, downloadedExcel!!) },
            onOpen = { ArchiveExportHelper.openFile(context, downloadedExcel!!) }
        )
    }

    LaunchedEffect(Unit) {
        adminViewModel.loadCustomers()
    }

    LaunchedEffect(statusMessage) {
        statusMessage?.let {
            snackbarHostState.showSnackbar(it)
            adminViewModel.clearMessage()
        }
    }

    val filtered = remember(customers, selectedType, searchQuery) {
        customers.filter { c ->
            val matchType = selectedType == "ALL" || c.customerType.equals(selectedType, ignoreCase = true)
            val q = searchQuery.trim().lowercase(Locale.forLanguageTag("tr-TR"))
            val matchQ = q.isEmpty() ||
                c.fullName.lowercase(Locale.forLanguageTag("tr-TR")).contains(q) ||
                c.phone.lowercase(Locale.forLanguageTag("tr-TR")).contains(q) ||
                (c.consultant?.fullName?.lowercase(Locale.forLanguageTag("tr-TR"))?.contains(q) == true)
            matchType && matchQ
        }
    }

    // Hızlı Danışman Atama Seçicisi
    if (customerForAssign != null) {
        AlertDialog(
            onDismissRequest = { customerForAssign = null },
            title = {
                Text(
                    "İlgilenen Danışman Seç — ${customerForAssign!!.fullName}",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    item {
                        OutlinedButton(
                            onClick = {
                                adminViewModel.assignCustomerConsultant(customerForAssign!!.id, null)
                                customerForAssign = null
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Atamayı Kaldır (Atanmamış)", color = Color(0xFFDC2626))
                        }
                    }
                    items(consultants, key = { it.id }) { c ->
                        val isCurrent = customerForAssign?.consultant?.id == c.id
                        Button(
                            onClick = {
                                adminViewModel.assignCustomerConsultant(customerForAssign!!.id, c.id)
                                customerForAssign = null
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isCurrent) Color(0xFF1B263B) else Color(0xFFF1F5F9),
                                contentColor = if (isCurrent) Color(0xFFE5C158) else Color(0xFF1B263B)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(c.fullName, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { customerForAssign = null }) { Text("Kapat") }
            }
        )
    }

    // Yeni Müşteri Ekleme Dialogu
    if (showAddDialog) {
        AdminCustomerFormDialog(
            title = "Yeni Müşteri Ekle",
            initialCustomer = null,
            consultants = consultants,
            onDismiss = { showAddDialog = false },
            onConfirm = { req ->
                adminViewModel.createCustomer(req) {
                    showAddDialog = false
                }
            }
        )
    }

    // Müşteri Düzenleme Dialogu (PUT /api/admin/customers/:id)
    if (customerToEdit != null) {
        AdminCustomerFormDialog(
            title = "Müşteri Bilgilerini Düzenle",
            initialCustomer = customerToEdit,
            consultants = consultants,
            onDismiss = { customerToEdit = null },
            onConfirm = { req ->
                adminViewModel.updateCustomer(customerToEdit!!.id, req) {
                    customerToEdit = null
                }
            }
        )
    }

    // Müşteri Sil Onay Penceresi (DELETE /api/admin/customers/:id)
    if (customerToDelete != null) {
        AlertDialog(
            onDismissRequest = { customerToDelete = null },
            title = { Text("Müşteriyi Sil", fontWeight = FontWeight.Bold) },
            text = { Text("Bu müşteriyi silmek istediğinize emin misiniz? (${customerToDelete!!.fullName})") },
            confirmButton = {
                Button(
                    onClick = {
                        adminViewModel.deleteCustomer(customerToDelete!!.id) {
                            customerToDelete = null
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626))
                ) {
                    Text("Evet, Sil")
                }
            },
            dismissButton = {
                TextButton(onClick = { customerToDelete = null }) { Text("Vazgeç") }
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
                        Text("Müşterilerim", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        Text("${filtered.size} kayıtlı müşteri • Tüm Galeri", fontSize = 11.5.sp, color = Color(0xFFE5C158))
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri", tint = Color.White)
                    }
                },
                actions = {
                    Button(
                        onClick = {
                            if (exportingExcel) return@Button
                            scope.launch {
                                exportingExcel = true
                                val res = ArchiveExportHelper.downloadCustomersExcel(context)
                                exportingExcel = false
                                res.onSuccess { file ->
                                    downloadedExcel = file
                                }.onFailure { err ->
                                    snackbarHostState.showSnackbar("Excel indirilemedi: ${err.localizedMessage}")
                                }
                            }
                        },
                        enabled = !exportingExcel,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFC59B27),
                            contentColor = Color(0xFF1B263B)
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.padding(end = 8.dp)
                    ) {
                        if (exportingExcel) {
                            CircularProgressIndicator(
                                color = Color(0xFF1B263B),
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(15.dp)
                            )
                        } else {
                            Icon(Icons.Default.TableChart, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Excel (.xlsx)", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                        }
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
                onClick = { showAddDialog = true },
                containerColor = Color(0xFFC59B27),
                contentColor = Color(0xFF1B263B)
            ) {
                Icon(Icons.Default.PersonAdd, contentDescription = "Müşteri Ekle")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Müşteri adı, telefon veya danışman ara...", fontSize = 13.sp) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    keyboardType = KeyboardType.Text
                ),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = Color.White,
                    unfocusedContainerColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            )

            val types = listOf("ALL" to "Tümü", "BUYER" to "Alıcı", "SELLER" to "Satıcı", "TRADE_IN" to "Takas", "FLEET" to "Filo")
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                types.forEach { (code, label) ->
                    FilterChip(
                        selected = selectedType == code,
                        onClick = { selectedType = code },
                        label = { Text(label, fontSize = 12.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Color(0xFF1B263B),
                            selectedLabelColor = Color(0xFFE5C158)
                        )
                    )
                }
            }

            if (isLoading && customers.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = Color(0xFFC59B27))
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filtered, key = { it.id }) { customer ->
                        AdminCustomerCard(
                            customer = customer,
                            onAssignConsultant = { customerForAssign = customer },
                            onEdit = { customerToEdit = customer },
                            onDelete = { customerToDelete = customer },
                            onCall = {
                                val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${customer.phone}"))
                                context.startActivity(intent)
                            },
                            onWhatsApp = {
                                val clean = customer.phone.filter { it.isDigit() }
                                val wa = if (clean.startsWith("0")) "90${clean.drop(1)}" else clean
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$wa"))
                                context.startActivity(intent)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminCustomerCard(
    customer: AdminCustomerItem,
    onAssignConsultant: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onCall: () -> Unit,
    onWhatsApp: () -> Unit
) {
    val typeLabel = when (customer.customerType) {
        "BUYER" -> "Alıcı"
        "SELLER" -> "Satıcı"
        "TRADE_IN" -> "Takas"
        "FLEET" -> "Filo"
        else -> customer.customerType
    }
    val hasConsultant = !customer.consultant?.fullName.isNullOrBlank()

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(customer.fullName, fontWeight = FontWeight.Bold, fontSize = 15.5.sp, color = Color(0xFF1B263B))
                    Text(customer.phone, fontSize = 12.5.sp, color = Color(0xFF64748B))
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0xFFC59B27).copy(alpha = 0.16f)
                ) {
                    Text(
                        typeLabel,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF9A7512),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            if (customer.budgetMin != null || customer.budgetMax != null) {
                Text(
                    text = "Bütçe: ${formatBudget(customer.budgetMin)} – ${formatBudget(customer.budgetMax)}",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF1E293B)
                )
            }

            customer.interestedVehicle?.let { v ->
                Text(
                    text = "İlgilendiği Araç: ${v.brand} ${v.seriesModel} (${v.plate})",
                    fontSize = 12.sp,
                    color = Color(0xFF334155)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Açıkça "İlgilenen Danışman: [Ad Soyad]" veya "Atanmamış" rozeti (tıklayınca hızlı atama açılır)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onAssignConsultant),
                shape = RoundedCornerShape(10.dp),
                color = if (hasConsultant) Color(0xFF1B263B).copy(alpha = 0.08f) else Color(0xFFFEF3C7),
                border = BorderStroke(
                    1.dp,
                    if (hasConsultant) Color(0xFF1B263B).copy(alpha = 0.18f) else Color(0xFFF59E0B)
                )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            Icons.Default.SupportAgent,
                            contentDescription = null,
                            tint = if (hasConsultant) Color(0xFF1B263B) else Color(0xFFB45309),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (hasConsultant) {
                                "İlgilenen Danışman: ${customer.consultant!!.fullName}"
                            } else {
                                "İlgilenen Danışman: Atanmamış"
                            },
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (hasConsultant) Color(0xFF1B263B) else Color(0xFF92400E)
                        )
                    }
                    Text(
                        text = if (hasConsultant) "Değiştir" else "Ata",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFC59B27)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    IconButton(onClick = onEdit, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Default.Edit, contentDescription = "Düzenle", tint = Color(0xFF1B263B), modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Default.Delete, contentDescription = "Sil", tint = Color(0xFFDC2626), modifier = Modifier.size(18.dp))
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onCall,
                        border = BorderStroke(1.dp, Color(0xFF1B263B)),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(Icons.Default.Phone, contentDescription = null, modifier = Modifier.size(14.dp), tint = Color(0xFF1B263B))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Ara", fontSize = 11.5.sp, color = Color(0xFF1B263B))
                    }
                    Button(
                        onClick = onWhatsApp,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF16A34A)),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("WhatsApp", fontSize = 11.5.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminCustomerFormDialog(
    title: String,
    initialCustomer: AdminCustomerItem?,
    consultants: List<AdminConsultantLite>,
    onDismiss: () -> Unit,
    onConfirm: (AdminCreateCustomerRequest) -> Unit
) {
    var fullName by remember { mutableStateOf(initialCustomer?.fullName ?: "") }
    var phone by remember { mutableStateOf(initialCustomer?.phone ?: "") }
    var email by remember { mutableStateOf(initialCustomer?.email ?: "") }
    var budgetMin by remember { mutableStateOf(initialCustomer?.budgetMin?.toLong()?.toString() ?: "") }
    var budgetMax by remember { mutableStateOf(initialCustomer?.budgetMax?.toLong()?.toString() ?: "") }
    var customerType by remember { mutableStateOf(initialCustomer?.customerType ?: "BUYER") }
    var selectedConsultantId by remember { mutableStateOf(initialCustomer?.consultant?.id) }
    var notes by remember { mutableStateOf(initialCustomer?.notes ?: "") }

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
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Telefon") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("E-posta") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = budgetMin,
                        onValueChange = { budgetMin = it.filter { c -> c.isDigit() } },
                        label = { Text("Min Bütçe (₺)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = budgetMax,
                        onValueChange = { budgetMax = it.filter { c -> c.isDigit() } },
                        label = { Text("Max Bütçe (₺)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("BUYER" to "Alıcı", "SELLER" to "Satıcı", "TRADE_IN" to "Takas").forEach { (code, lbl) ->
                        FilterChip(
                            selected = customerType == code,
                            onClick = { customerType = code },
                            label = { Text(lbl, fontSize = 11.sp) }
                        )
                    }
                }
                if (consultants.isNotEmpty()) {
                    Text("İlgilenen Danışman:", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = selectedConsultantId == null,
                            onClick = { selectedConsultantId = null },
                            label = { Text("Atanmamış", fontSize = 11.sp) }
                        )
                        consultants.forEach { c ->
                            FilterChip(
                                selected = selectedConsultantId == c.id,
                                onClick = { selectedConsultantId = c.id },
                                label = { Text(c.fullName, fontSize = 11.sp) }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notlar") },
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        keyboardType = KeyboardType.Text
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (fullName.isNotBlank() && phone.isNotBlank()) {
                        onConfirm(
                            AdminCreateCustomerRequest(
                                fullName = fullName.trim(),
                                phone = phone.trim(),
                                email = email.trim().ifEmpty { null },
                                customerType = customerType,
                                budgetMin = budgetMin.toDoubleOrNull(),
                                budgetMax = budgetMax.toDoubleOrNull(),
                                notes = notes.trim().ifEmpty { null },
                                consultantId = selectedConsultantId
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
