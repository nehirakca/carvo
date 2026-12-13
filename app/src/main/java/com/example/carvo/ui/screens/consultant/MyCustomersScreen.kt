package com.example.carvo.ui.screens.consultant

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.carvo.data.model.CreateCustomerRequest
import com.example.carvo.data.model.Customer
import com.example.carvo.data.util.ArchiveExportHelper
import com.example.carvo.data.util.ExportedFileResult
import com.example.carvo.ui.theme.*
import com.example.carvo.ui.viewmodel.CarvoViewModel
import com.example.carvo.ui.viewmodel.ConsultantViewModel
import kotlinx.coroutines.launch

/**
 * Satış Danışmanı (CONSULTANT) İzole Müşterilerim Ekranı
 * GET /api/consultant/customers & POST /api/consultant/customers
 * Dosya Sahibi: Nehir Akca (feat/consultant-panel)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyCustomersScreen(
    viewModel: CarvoViewModel,
    consultantViewModel: ConsultantViewModel,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val customers by consultantViewModel.customers.collectAsState()
    val isLoading by consultantViewModel.isLoadingCustomers.collectAsState()
    val errorMessage by consultantViewModel.errorMessage.collectAsState()

    var searchQuery by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf("ALL") }
    var showAddDialog by remember { mutableStateOf(false) }
    var customerPendingDelete by remember { mutableStateOf<Customer?>(null) }
    var isExportingExcel by remember { mutableStateOf(false) }
    var exportedExcelFile by remember { mutableStateOf<ExportedFileResult?>(null) }

    LaunchedEffect(Unit) {
        consultantViewModel.fetchCustomers()
    }

    val archivedCount = remember(customers) { customers.count { it.isArchived } }

    val typeFilters = remember(archivedCount) {
        listOf(
            "ALL" to "Tümü",
            "BUYER" to "Alıcı",
            "SELLER" to "Satıcı",
            "TRADE_IN" to "Takas",
            "FLEET" to "Filo",
            "ARCHIVED" to if (archivedCount > 0) "Arşiv ($archivedCount)" else "Arşiv"
        )
    }

    val filteredCustomers = remember(customers, searchQuery, selectedType) {
        customers.filter { c ->
            val matchType = when (selectedType) {
                "ARCHIVED" -> c.isArchived
                "ALL" -> !c.isArchived
                else -> !c.isArchived && c.customerType.equals(selectedType, ignoreCase = true)
            }
            val q = searchQuery.trim().lowercase()
            val matchSearch = q.isEmpty() ||
                c.fullName.lowercase().contains(q) ||
                c.phone.lowercase().contains(q) ||
                (c.email?.lowercase()?.contains(q) == true) ||
                (c.notes?.lowercase()?.contains(q) == true)
            matchType && matchSearch
        }
    }

    if (showAddDialog) {
        AddConsultantCustomerDialog(
            onDismiss = { showAddDialog = false },
            onSubmit = { req ->
                consultantViewModel.createCustomer(req) { success, msg ->
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                    if (success) showAddDialog = false
                }
            }
        )
    }

    customerPendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { customerPendingDelete = null },
            containerColor = CarvoCardSurface,
            icon = {
                Icon(
                    imageVector = Icons.Default.DeleteForever,
                    contentDescription = null,
                    tint = Color(0xFFC62828),
                    modifier = Modifier.size(34.dp)
                )
            },
            title = {
                Text(
                    text = "Müşteriyi Sil",
                    color = CarvoNavyPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp
                )
            },
            text = {
                Text(
                    text = "${target.fullName} kaydını kalıcı olarak silmek istediğinize emin misiniz? Bu işlem geri alınamaz.",
                    color = CarvoTextSecondary,
                    fontSize = 13.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val idToDelete = target.id
                        customerPendingDelete = null
                        consultantViewModel.deleteCustomer(idToDelete) { _, msg ->
                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC62828))
                ) {
                    Text("Evet, Sil", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { customerPendingDelete = null }) {
                    Text("Vazgeç", color = CarvoTextSecondary)
                }
            }
        )
    }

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
                    text = "${fileRes.fileName}\n\nMüşteri listenizi Excel ile açabilir veya paylaşabilirsiniz.",
                    color = CarvoTextSecondary,
                    fontSize = 13.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val target = fileRes
                        exportedExcelFile = null
                        ArchiveExportHelper.openFile(context, target, "Müşteri Listesini Paylaş")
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
                        ArchiveExportHelper.shareFile(context, target, "Müşteri Listesini Paylaş")
                    },
                    border = BorderStroke(1.dp, CarvoGoldAccent)
                ) {
                    Text("Paylaş", color = CarvoNavyPrimary, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    Scaffold(
        containerColor = CarvoBackground,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Müşterilerim",
                        color = CarvoCardSurface,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Geri", tint = CarvoCardSurface)
                    }
                },
                actions = {
                    Button(
                        onClick = {
                            if (!isExportingExcel) {
                                scope.launch {
                                    isExportingExcel = true
                                    val result = ArchiveExportHelper.downloadConsultantCustomersExcel(context)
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
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = CarvoGoldAccent,
                contentColor = CarvoNavyDark,
                icon = { Icon(Icons.Default.PersonAdd, contentDescription = null) },
                text = { Text("Yeni Müşteri", fontWeight = FontWeight.Bold) }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(CarvoBackground)
        ) {
            // Arama Çubuğu
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("İsim, telefon veya not ile ara...", fontSize = 13.sp) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = CarvoNavyPrimary) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Clear, contentDescription = "Temizle")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = CarvoCardSurface,
                    unfocusedContainerColor = CarvoCardSurface,
                    focusedBorderColor = CarvoGoldAccent,
                    unfocusedBorderColor = CarvoBorder
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            )

            // Müşteri Tipi Filtre Çipleri
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                typeFilters.forEach { (key, label) ->
                    val selected = selectedType == key
                    FilterChip(
                        selected = selected,
                        onClick = { selectedType = key },
                        label = {
                            Text(
                                text = label,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                fontSize = 12.sp
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CarvoNavyPrimary,
                            selectedLabelColor = CarvoGoldLight,
                            containerColor = CarvoCardSurface,
                            labelColor = CarvoTextPrimary
                        )
                    )
                }
            }

            if (!errorMessage.isNullOrBlank()) {
                Surface(
                    color = Color(0xFFFFEBEE),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = errorMessage ?: "",
                        color = Color(0xFFC62828),
                        fontSize = 12.sp,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            when {
                isLoading && customers.isEmpty() -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = CarvoNavyPrimary)
                    }
                }
                filteredCustomers.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Default.PeopleOutline,
                                contentDescription = null,
                                tint = CarvoTextSecondary,
                                modifier = Modifier.size(56.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = if (selectedType == "ARCHIVED") {
                                    "Arşivlenmiş müşteriniz henüz yok"
                                } else {
                                    "Size kayıtlı aktif müşteri bulunamadı"
                                },
                                color = CarvoNavyPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (selectedType == "ARCHIVED") {
                                    "Satışı tamamlanan müşteriler otomatik olarak bu Arşiv sekmesine düşer."
                                } else {
                                    "Sağ alttaki 'Yeni Müşteri' butonu ile kişisel CRM kaydınızı ekleyebilirsiniz."
                                },
                                color = CarvoTextSecondary,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
                else -> {
                    LazyColumn(
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 88.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(filteredCustomers, key = { it.id }) { customer ->
                            ConsultantCustomerCard(
                                customer = customer,
                                onCall = {
                                    val dial = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${customer.phone}"))
                                    context.startActivity(dial)
                                },
                                onSelectStage = { chosenStatus ->
                                    consultantViewModel.updateCustomer(
                                        customerId = customer.id,
                                        leadStatus = chosenStatus
                                    ) { ok, msg ->
                                        if (ok) viewModel.fetchVehicles()
                                        Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                                    }
                                },
                                onDelete = { customerPendingDelete = customer }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ConsultantCustomerCard(
    customer: Customer,
    onCall: () -> Unit,
    onSelectStage: (String) -> Unit,
    onDelete: () -> Unit
) {
    var showStageMenu by remember { mutableStateOf(false) }

    val stageOptions = listOf(
        "POTENTIAL" to "Potansiyel",
        "CREDIT_STAGE" to "Kredi Aşaması",
        "NEGOTIATION" to "Pazarlıkta",
        "DEPOSIT_PAID" to "Kapora Alındı",
        "CLOSED" to "Satış Yapıldı (Arşivle)"
    )

    val typeLabel = when (customer.customerType.uppercase()) {
        "BUYER" -> "Alıcı"
        "SELLER" -> "Satıcı"
        "TRADE_IN" -> "Takas"
        "FLEET" -> "Filo"
        else -> customer.customerType
    }

    val (stageLabel, stageBg, stageFg) = when (customer.leadStatus.uppercase()) {
        "POTENTIAL" -> Triple("Potansiyel", Color(0xFFE3F2FD), Color(0xFF1565C0))
        "CREDIT_STAGE" -> Triple("Kredi Aşaması", Color(0xFFFFF8E1), Color(0xFFF57F17))
        "NEGOTIATION" -> Triple("Pazarlıkta", Color(0xFFFFF3E0), Color(0xFFE65100))
        "DEPOSIT_PAID" -> Triple("Kapora Alındı", Color(0xFFF3E5F5), Color(0xFF6A1B9A))
        "CLOSED", "CLOSED_WON" -> Triple("Satış Yapıldı", Color(0xFFE8F5E9), Color(0xFF2E7D32))
        else -> Triple(customer.leadStatus, CarvoBackground, CarvoTextPrimary)
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = CarvoCardSurface),
        border = BorderStroke(1.dp, CarvoBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(CarvoNavyPrimary),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = customer.fullName.take(1).uppercase(),
                            color = CarvoGoldAccent,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = customer.fullName,
                            color = CarvoNavyPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = customer.phone,
                            color = CarvoTextSecondary,
                            fontSize = 12.sp
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = CarvoGoldLight
                    ) {
                        Text(
                            text = typeLabel,
                            color = CarvoNavyDark,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = stageBg,
                        modifier = Modifier.clickable { showStageMenu = true }
                    ) {
                        Text(
                            text = stageLabel,
                            color = stageFg,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            if (customer.budgetMin != null || customer.budgetMax != null) {
                Spacer(modifier = Modifier.height(8.dp))
                val minTxt = customer.budgetMin?.let { formatTryCurrency(it) } ?: "-"
                val maxTxt = customer.budgetMax?.let { formatTryCurrency(it) } ?: "-"
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.AccountBalanceWallet,
                        contentDescription = null,
                        tint = CarvoGoldAccent,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Bütçe: $minTxt – $maxTxt",
                        color = CarvoNavyPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            customer.interestedVehicle?.let { v ->
                Spacer(modifier = Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.DirectionsCar,
                        contentDescription = null,
                        tint = CarvoNavyLight,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "İlgilendiği Araç: ${v.brand} ${v.seriesModel} (${v.plate})",
                        color = CarvoTextSecondary,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (!customer.notes.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = customer.notes,
                    color = CarvoTextSecondary,
                    fontSize = 12.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = CarvoDivider)
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = onCall) {
                        Icon(Icons.Default.Call, contentDescription = null, tint = CarvoSuccessGreen, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Ara", color = CarvoSuccessGreen, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    TextButton(onClick = onDelete) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = "Sil", tint = Color(0xFFC62828), modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(3.dp))
                        Text("Sil", color = Color(0xFFC62828), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Box {
                    FilledTonalButton(
                        onClick = { showStageMenu = true },
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = CarvoNavyPrimary.copy(alpha = 0.08f),
                            contentColor = CarvoNavyPrimary
                        ),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Default.Tune, contentDescription = null, tint = CarvoNavyPrimary, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("Aşama Seç", color = CarvoNavyPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.width(2.dp))
                        Icon(Icons.Default.KeyboardArrowDown, contentDescription = null, tint = CarvoNavyPrimary, modifier = Modifier.size(16.dp))
                    }

                    DropdownMenu(
                        expanded = showStageMenu,
                        onDismissRequest = { showStageMenu = false }
                    ) {
                        stageOptions.forEach { (code, label) ->
                            val isCurrent = customer.leadStatus.equals(code, ignoreCase = true) ||
                                (code == "CLOSED" && customer.leadStatus.equals("CLOSED_WON", ignoreCase = true))
                            DropdownMenuItem(
                                text = {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = label,
                                            fontSize = 13.sp,
                                            fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                                            color = if (code == "CLOSED") Color(0xFF2E7D32) else CarvoNavyPrimary
                                        )
                                        if (isCurrent) {
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = null,
                                                tint = CarvoGoldAccent,
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }
                                    }
                                },
                                onClick = {
                                    showStageMenu = false
                                    if (!isCurrent) {
                                        onSelectStage(code)
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AddConsultantCustomerDialog(
    onDismiss: () -> Unit,
    onSubmit: (CreateCustomerRequest) -> Unit
) {
    var fullName by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var tcNo by remember { mutableStateOf("") }
    var customerType by remember { mutableStateOf("BUYER") }
    var budgetMin by remember { mutableStateOf("") }
    var budgetMax by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    val types = listOf("BUYER" to "Alıcı", "SELLER" to "Satıcı", "TRADE_IN" to "Takas", "FLEET" to "Filo")

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CarvoCardSurface,
        title = {
            Text(
                text = "Yeni Müşteri Ekle",
                color = CarvoNavyPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it },
                    label = { Text("Ad Soyad *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Telefon *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("E-posta") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = tcNo,
                    onValueChange = { tcNo = it },
                    label = { Text("T.C. / Vergi No") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Müşteri Tipi", color = CarvoNavyPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    types.forEach { (key, label) ->
                        FilterChip(
                            selected = customerType == key,
                            onClick = { customerType = key },
                            label = { Text(label, fontSize = 11.sp) }
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = budgetMin,
                        onValueChange = { budgetMin = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Min Bütçe (₺)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = budgetMax,
                        onValueChange = { budgetMax = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Max Bütçe (₺)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Görüşme / Talep Notu") },
                    minLines = 2,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (fullName.isNotBlank() && phone.isNotBlank()) {
                        onSubmit(
                            CreateCustomerRequest(
                                fullName = fullName.trim(),
                                tcTaxNo = tcNo.trim().ifBlank { null },
                                phone = phone.trim(),
                                email = email.trim().ifBlank { null },
                                customerType = customerType,
                                leadStatus = "POTENTIAL",
                                interestedVehicleId = null,
                                budgetMin = budgetMin.toDoubleOrNull(),
                                budgetMax = budgetMax.toDoubleOrNull(),
                                notes = notes.trim().ifBlank { null }
                            )
                        )
                    }
                },
                enabled = fullName.isNotBlank() && phone.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = CarvoNavyPrimary)
            ) {
                Text("Kaydet", color = CarvoGoldLight, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Vazgeç", color = CarvoTextSecondary)
            }
        }
    )
}
