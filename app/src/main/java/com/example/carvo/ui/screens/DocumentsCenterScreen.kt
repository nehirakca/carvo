package com.example.carvo.ui.screens

import android.net.Uri
import android.provider.OpenableColumns
import android.util.Base64
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.carvo.data.model.UploadDocumentRequest
import com.example.carvo.data.model.VehicleDocumentItem
import com.example.carvo.data.model.VehicleOptionItem
import com.example.carvo.data.util.DocumentOpenHelper
import com.example.carvo.ui.theme.*
import com.example.carvo.ui.viewmodel.OperationsViewModel
import kotlinx.coroutines.launch

/**
 * Dijital Evrak Merkezi & Evrak Yükleme Ekranı (ADMIN & CONSULTANT)
 * Ruhsat, TSE Ekspertiz Raporu (PDF/Görsel), Vekâletname, Noter Devir, Sigorta, Kasko, Sözleşme yükleme ve takibi.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DocumentsCenterScreen(
    operationsViewModel: OperationsViewModel,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val center by operationsViewModel.documentsCenter.collectAsState()
    val isLoading by operationsViewModel.isLoadingDocuments.collectAsState()

    var selectedType by remember { mutableStateOf("ALL") }
    var searchQuery by remember { mutableStateOf("") }
    var showUploadDialog by remember { mutableStateOf(false) }
    var openingDocId by remember { mutableStateOf<String?>(null) }

    val docTypes = listOf(
        "ALL" to "Tümü",
        "RUHSAT" to "Ruhsat",
        "EKSPERTIZ" to "Ekspertiz",
        "VEKALETNAME" to "Vekâletname",
        "NOTER_DEVIR" to "Noter Devir",
        "SIGORTA" to "Sigorta",
        "KASKO" to "Kasko",
        "SOZLESME" to "Sözleşme",
        "DIGER" to "Diğer"
    )

    LaunchedEffect(selectedType, searchQuery) {
        operationsViewModel.fetchDocuments(docType = selectedType, q = searchQuery)
    }

    if (showUploadDialog) {
        UploadDocumentDialog(
            vehicles = center.vehicles,
            onDismiss = { showUploadDialog = false },
            onUpload = { req ->
                operationsViewModel.uploadDocument(req) { ok, msg ->
                    Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                    if (ok) showUploadDialog = false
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
                        text = "Evrak Merkezi",
                        color = CarvoCardSurface,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri", tint = CarvoCardSurface)
                    }
                },
                actions = {
                    Button(
                        onClick = { showUploadDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = CarvoGoldAccent, contentColor = CarvoNavyDark),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.padding(end = 8.dp)
                    ) {
                        Icon(Icons.Default.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("Evrak Yükle", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = CarvoNavyPrimary)
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(CarvoBackground)
        ) {
            // Süresi yaklaşan / dolan evrak uyarı bandı
            if (center.expiringCount > 0) {
                Surface(
                    color = Color(0xFFFFF3E0),
                    border = BorderStroke(1.dp, Color(0xFFE65100).copy(alpha = 0.45f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.WarningAmber, contentDescription = null, tint = Color(0xFFE65100), modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "${center.expiringCount} evrağın geçerlilik süresi dolmuş veya 30 gün içinde doluyor.",
                            color = Color(0xFFBF360C),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            // Arama Kutusu
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Evrak adı, plaka veya not ara...", fontSize = 13.sp) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = CarvoNavyPrimary) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = CarvoCardSurface,
                    unfocusedContainerColor = CarvoCardSurface,
                    focusedBorderColor = CarvoGoldAccent,
                    unfocusedBorderColor = CarvoBorder
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            )

            // Evrak Türü Chip'leri
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                docTypes.forEach { (key, label) ->
                    val selected = selectedType == key
                    FilterChip(
                        selected = selected,
                        onClick = { selectedType = key },
                        label = { Text(label, fontSize = 11.5.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CarvoNavyPrimary,
                            selectedLabelColor = CarvoGoldLight
                        )
                    )
                }
            }

            when {
                isLoading && center.documents.isEmpty() -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = CarvoNavyPrimary)
                    }
                }
                center.documents.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(28.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Default.FolderOpen, contentDescription = null, tint = CarvoGoldAccent, modifier = Modifier.size(56.dp))
                            Spacer(modifier = Modifier.height(10.dp))
                            Text("Henüz yüklenmiş evrak bulunmuyor", color = CarvoNavyPrimary, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            Spacer(modifier = Modifier.height(5.dp))
                            Text(
                                "Ruhsat, TSE Ekspertiz PDF, vekâletname, noter devir ve poliçe belgelerini araçlara bağlayarak güvenle saklayabilirsiniz.",
                                color = CarvoTextSecondary,
                                fontSize = 12.sp
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Button(
                                onClick = { showUploadDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = CarvoNavyPrimary),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Default.UploadFile, contentDescription = null, tint = CarvoGoldAccent, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("İlk Evrağı Yükle", color = CarvoGoldLight, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
                else -> {
                    LazyColumn(
                        contentPadding = PaddingValues(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(center.documents, key = { it.id }) { doc ->
                            VehicleDocumentCard(
                                doc = doc,
                                isOpening = openingDocId == doc.id,
                                onOpen = {
                                    if (openingDocId != null) return@VehicleDocumentCard
                                    scope.launch {
                                        openingDocId = doc.id
                                        val res = DocumentOpenHelper.downloadAndOpen(
                                            context = context,
                                            fileUrl = doc.fileUrl,
                                            fileName = doc.fileName,
                                            mimeType = doc.mimeType
                                        )
                                        openingDocId = null
                                        res.onFailure { err ->
                                            Toast.makeText(context, err.localizedMessage ?: "Evrak açılamadı", Toast.LENGTH_LONG).show()
                                        }
                                    }
                                },
                                onDelete = {
                                    operationsViewModel.deleteDocument(doc.id, doc.vehicleId) { _, msg ->
                                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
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
private fun VehicleDocumentCard(
    doc: VehicleDocumentItem,
    isOpening: Boolean,
    onOpen: () -> Unit,
    onDelete: () -> Unit
) {
    val isPdf = doc.mimeType.contains("pdf", ignoreCase = true) || doc.fileName.endsWith(".pdf", ignoreCase = true)
    val typeLabel = docTypeTurkishLabel(doc.docType)
    val sizeLabel = doc.fileSizeBytes?.let { bytes ->
        if (bytes >= 1024 * 1024) String.format("%.1f MB", bytes / (1024f * 1024f))
        else "${(bytes / 1024).coerceAtLeast(1)} KB"
    }

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = CarvoCardSurface),
        border = BorderStroke(
            width = 1.dp,
            color = when {
                doc.isExpired -> Color(0xFFC62828).copy(alpha = 0.5f)
                doc.isExpiringSoon -> Color(0xFFE65100).copy(alpha = 0.5f)
                else -> CarvoBorder
            }
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(13.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(if (isPdf) Color(0xFFFFEBEE) else Color(0xFFE3F2FD)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isPdf) Icons.Default.PictureAsPdf else Icons.Default.Image,
                        contentDescription = null,
                        tint = if (isPdf) Color(0xFFC62828) else CarvoNavyPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = doc.title,
                        color = CarvoNavyPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = listOfNotNull(typeLabel, sizeLabel, doc.uploadedByName).joinToString(" • "),
                        color = CarvoTextSecondary,
                        fontSize = 11.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Default.DeleteOutline, contentDescription = "Sil", tint = Color(0xFFC62828), modifier = Modifier.size(19.dp))
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (!doc.vehicleLabel.isNullOrBlank()) {
                    Surface(shape = RoundedCornerShape(6.dp), color = CarvoNavyPrimary.copy(alpha = 0.09f)) {
                        Text(
                            text = doc.vehicleLabel,
                            color = CarvoNavyPrimary,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                }
                if (!doc.expiryDate.isNullOrBlank()) {
                    val (bg, fg, prefix) = when {
                        doc.isExpired -> Triple(Color(0xFFFFEBEE), Color(0xFFC62828), "SÜRESİ DOLDU: ")
                        doc.isExpiringSoon -> Triple(Color(0xFFFFF3E0), Color(0xFFE65100), "YAKLAŞIYOR: ")
                        else -> Triple(Color(0xFFE8F5E9), Color(0xFF2E7D32), "Geçerlilik: ")
                    }
                    Surface(shape = RoundedCornerShape(6.dp), color = bg) {
                        Text(
                            text = "$prefix${doc.expiryDate}",
                            color = fg,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                }
                if (doc.isCustomerVisible) {
                    Surface(shape = RoundedCornerShape(6.dp), color = CarvoGoldAccent.copy(alpha = 0.2f)) {
                        Text(
                            text = "Müşteriye Açık",
                            color = CarvoNavyDark,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            if (!doc.notes.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(doc.notes, color = CarvoTextSecondary, fontSize = 12.sp)
            }

            Spacer(modifier = Modifier.height(10.dp))
            Button(
                onClick = onOpen,
                enabled = !isOpening,
                colors = ButtonDefaults.buttonColors(containerColor = CarvoNavyPrimary),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth().height(40.dp)
            ) {
                if (isOpening) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = CarvoGoldAccent)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Açılıyor...", color = CarvoGoldLight, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                } else {
                    Icon(Icons.Default.Visibility, contentDescription = null, tint = CarvoGoldAccent, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Evrakı Görüntüle / İndir", color = CarvoGoldLight, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun UploadDocumentDialog(
    vehicles: List<VehicleOptionItem>,
    onDismiss: () -> Unit,
    onUpload: (UploadDocumentRequest) -> Unit
) {
    val context = LocalContext.current
    var title by remember { mutableStateOf("") }
    var docType by remember { mutableStateOf("EKSPERTIZ") }
    var selectedVehicleId by remember { mutableStateOf<String?>(null) }
    var expiryDate by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var customerVisible by remember { mutableStateOf(true) }
    var showVehicleMenu by remember { mutableStateOf(false) }

    var pickedFileName by remember { mutableStateOf<String?>(null) }
    var pickedMimeType by remember { mutableStateOf("application/pdf") }
    var pickedBase64 by remember { mutableStateOf<String?>(null) }
    var isUploading by remember { mutableStateOf(false) }

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                val cr = context.contentResolver
                val mime = cr.getType(uri) ?: "application/pdf"
                var displayName = "evrak.pdf"
                cr.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                    if (c.moveToFirst()) {
                        val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) displayName = c.getString(idx) ?: displayName
                    }
                }
                val bytes = cr.openInputStream(uri)?.use { it.readBytes() }
                if (bytes == null || bytes.isEmpty()) {
                    Toast.makeText(context, "Dosya okunamadı.", Toast.LENGTH_SHORT).show()
                } else if (bytes.size > 15 * 1024 * 1024) {
                    Toast.makeText(context, "Dosya 15 MB'dan küçük olmalıdır.", Toast.LENGTH_LONG).show()
                } else {
                    pickedFileName = displayName
                    pickedMimeType = mime
                    pickedBase64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
                    if (title.isBlank()) {
                        title = displayName.substringBeforeLast('.')
                    }
                }
            }.onFailure {
                Toast.makeText(context, "Dosya seçilemedi: ${it.localizedMessage}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val typeOptions = listOf(
        "RUHSAT" to "Ruhsat",
        "EKSPERTIZ" to "TSE Ekspertiz",
        "VEKALETNAME" to "Vekâletname",
        "NOTER_DEVIR" to "Noter Devir",
        "SIGORTA" to "Trafik Sigortası",
        "KASKO" to "Kasko",
        "SOZLESME" to "Sözleşme",
        "DIGER" to "Diğer"
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CarvoCardSurface,
        title = { Text("Dijital Evrak Yükle", color = CarvoNavyPrimary, fontWeight = FontWeight.Bold, fontSize = 17.sp) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { filePicker.launch(arrayOf("application/pdf", "image/*")) },
                    border = BorderStroke(1.2.dp, CarvoGoldAccent),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.AttachFile, contentDescription = null, tint = CarvoNavyPrimary, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = pickedFileName ?: "PDF veya Görsel Dosya Seç *",
                        color = CarvoNavyPrimary,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Evrak Başlığı *") },
                    placeholder = { Text("Örn. TSE Ekspertiz Raporu") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Evrak Türü", color = CarvoNavyPrimary, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    typeOptions.forEach { (key, label) ->
                        FilterChip(
                            selected = docType == key,
                            onClick = {
                                docType = key
                                customerVisible = key == "EKSPERTIZ"
                            },
                            label = { Text(label, fontSize = 11.sp) }
                        )
                    }
                }

                if (vehicles.isNotEmpty()) {
                    Box {
                        OutlinedButton(
                            onClick = { showVehicleMenu = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            val selectedLabel = vehicles.find { it.id == selectedVehicleId }?.label ?: "İlgili Araç Seç (İsteğe Bağlı)"
                            Text(selectedLabel, color = CarvoNavyPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        DropdownMenu(expanded = showVehicleMenu, onDismissRequest = { showVehicleMenu = false }) {
                            DropdownMenuItem(
                                text = { Text("Araç Bağlama") },
                                onClick = { selectedVehicleId = null; showVehicleMenu = false }
                            )
                            vehicles.take(25).forEach { v ->
                                DropdownMenuItem(
                                    text = { Text(v.label) },
                                    onClick = { selectedVehicleId = v.id; showVehicleMenu = false }
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = expiryDate,
                    onValueChange = { expiryDate = it },
                    label = { Text("Geçerlilik Tarihi (YYYY-AA-GG, İsteğe Bağlı)") },
                    placeholder = { Text("Örn. 2027-06-15") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notlar (İsteğe Bağlı)") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Müşteri araç detayında indirebilsin", color = CarvoNavyPrimary, fontSize = 12.sp, modifier = Modifier.weight(1f))
                    Switch(
                        checked = customerVisible,
                        onCheckedChange = { customerVisible = it },
                        colors = SwitchDefaults.colors(checkedThumbColor = CarvoNavyDark, checkedTrackColor = CarvoGoldAccent)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val b64 = pickedBase64 ?: return@Button
                    val fName = pickedFileName ?: "evrak.pdf"
                    isUploading = true
                    onUpload(
                        UploadDocumentRequest(
                            title = title.trim(),
                            docType = docType,
                            fileBase64 = b64,
                            fileName = fName,
                            mimeType = pickedMimeType,
                            vehicleId = selectedVehicleId,
                            expiryDate = expiryDate.trim().ifBlank { null },
                            notes = notes.trim().ifBlank { null },
                            isCustomerVisible = customerVisible
                        )
                    )
                },
                enabled = !isUploading && title.isNotBlank() && pickedBase64 != null,
                colors = ButtonDefaults.buttonColors(containerColor = CarvoNavyPrimary)
            ) {
                Text(if (isUploading) "Yükleniyor..." else "Yükle", color = CarvoGoldLight, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Vazgeç", color = CarvoTextSecondary)
            }
        }
    )
}

internal fun docTypeTurkishLabel(docType: String): String = when (docType.uppercase()) {
    "RUHSAT" -> "Ruhsat"
    "EKSPERTIZ" -> "TSE Ekspertiz"
    "VEKALETNAME" -> "Vekâletname"
    "NOTER_DEVIR" -> "Noter Devir"
    "SIGORTA" -> "Trafik Sigortası"
    "KASKO" -> "Kasko Poliçesi"
    "SOZLESME" -> "Sözleşme"
    else -> "Diğer Evrak"
}
