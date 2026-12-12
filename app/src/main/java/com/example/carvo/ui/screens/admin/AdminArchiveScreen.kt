package com.example.carvo.ui.screens.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.carvo.data.util.ArchiveExportHelper
import com.example.carvo.data.util.DownloadedExportFile
import com.example.carvo.ui.viewmodel.AdminViewModel
import com.example.carvo.ui.viewmodel.CarvoViewModel
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale

private fun fmtPrice(v: Double): String {
    val nf = NumberFormat.getNumberInstance(Locale.forLanguageTag("tr-TR"))
    nf.maximumFractionDigits = 0
    return "${nf.format(v)} ₺"
}

/**
 * İşletme Sahibi (ADMIN) 3 Sekmeli Arşiv — /api/admin/archive + Excel (.xlsx) & PDF Dışa Aktarma
 * Dosya Sahibi: Nazife Boharalı (feat/admin-panel)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminArchiveScreen(
    viewModel: CarvoViewModel,
    adminViewModel: AdminViewModel,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val archive by adminViewModel.archive.collectAsState()
    val isLoading by adminViewModel.isLoading.collectAsState()
    val statusMessage by adminViewModel.statusMessage.collectAsState()

    LaunchedEffect(statusMessage) {
        statusMessage?.let {
            snackbarHostState.showSnackbar(it)
            adminViewModel.clearMessage()
        }
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var exportingExcel by remember { mutableStateOf(false) }
    var exportingPdfId by remember { mutableStateOf<String?>(null) }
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
        adminViewModel.loadArchive()
    }

    val tabs = listOf(
        "Araçlar (${archive.counts.vehicles})",
        "Sözleşmeler (${archive.counts.contracts})",
        "Müşteriler (${archive.counts.customers})"
    )

    Scaffold(
        containerColor = Color(0xFFF4F6F9),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Arşiv", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        Text("Tüm Galeri Geçmiş Kayıtları", fontSize = 11.sp, color = Color(0xFFE5C158))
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
                                val res = ArchiveExportHelper.downloadAdminArchiveExcel(context)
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
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.padding(end = 8.dp)
                    ) {
                        if (exportingExcel) {
                            CircularProgressIndicator(
                                color = Color(0xFF1B263B),
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(16.dp)
                            )
                        } else {
                            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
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
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Mockup #4: Beyaz 3 sekmeli bar + altın aktif alt çizgi
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = Color.White,
                contentColor = Color(0xFF1B263B)
            ) {
                tabs.forEachIndexed { idx, title ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        text = {
                            Text(
                                title,
                                fontSize = 12.5.sp,
                                fontWeight = if (selectedTab == idx) FontWeight.Bold else FontWeight.Medium,
                                color = if (selectedTab == idx) Color(0xFF1B263B) else Color(0xFF64748B)
                            )
                        }
                    )
                }
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = {
                    searchQuery = it
                    adminViewModel.loadArchive(query = it.ifBlank { null })
                },
                placeholder = { Text("Arşivde ara (plaka, alıcı, sözleşme no)...", fontSize = 13.sp) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = Color.White,
                    unfocusedContainerColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            )

            if (isLoading && archive.vehicles.isEmpty() && archive.contracts.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = Color(0xFFC59B27))
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    when (selectedTab) {
                        0 -> items(archive.vehicles, key = { it.id }) { v ->
                            val isSold = v.status.equals("SOLD", ignoreCase = true)
                            val resolvedImg = adminViewModel.resolveImageUrl(v.coverImageUrl)
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = Color.White),
                                elevation = CardDefaults.cardElevation(2.dp)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        // Sol görsel + SATILDI (kırmızı) / Kaldırıldı (koyu) şerit rozet
                                        Box(
                                            modifier = Modifier
                                                .width(96.dp)
                                                .height(74.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(Color(0xFF1B263B))
                                        ) {
                                            if (resolvedImg != null) {
                                                AsyncImage(
                                                    model = resolvedImg,
                                                    contentDescription = "${v.brand} ${v.seriesModel}",
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                            } else {
                                                Icon(
                                                    Icons.Default.DirectionsCar,
                                                    contentDescription = null,
                                                    tint = Color(0xFFE5C158),
                                                    modifier = Modifier.align(Alignment.Center).size(30.dp)
                                                )
                                            }
                                            // Mockup #4: Görsel ortasında açılı kırmızı SATILDI / koyu Kaldırıldı damgası
                                            Surface(
                                                modifier = Modifier
                                                    .align(Alignment.Center)
                                                    .rotate(-10f),
                                                shape = RoundedCornerShape(4.dp),
                                                color = if (isSold) Color(0xFF991B1B).copy(alpha = 0.92f) else Color(0xFF1E293B).copy(alpha = 0.92f)
                                            ) {
                                                Text(
                                                    text = if (isSold) "SATILDI" else "Kaldırıldı",
                                                    color = Color.White,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                )
                                            }
                                        }

                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text("${v.year} ${v.brand} ${v.seriesModel}", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color(0xFF1B263B))
                                            Text("${v.plate} • ${v.km} km • ${v.fuelType}", fontSize = 11.5.sp, color = Color(0xFF64748B))
                                            Text(
                                                "${fmtPrice(v.soldPrice ?: v.price)}  •  Net Kâr: ${fmtPrice(v.estimatedNetProfit)}",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFF16A34A)
                                            )
                                            v.buyerName?.let { Text("Satın Alan: $it", fontSize = 11.5.sp, color = Color(0xFF334155)) }
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(10.dp))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.End,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        OutlinedButton(
                                            onClick = { adminViewModel.restoreArchiveItem("vehicle", v.id) },
                                            border = BorderStroke(1.dp, Color(0xFFC59B27)),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Icon(Icons.Default.Restore, contentDescription = null, tint = Color(0xFFC59B27), modifier = Modifier.size(15.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Geri Yükle", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF1B263B))
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        OutlinedButton(
                                            onClick = {
                                                scope.launch {
                                                    exportingPdfId = v.id
                                                    val res = ArchiveExportHelper.downloadAdminArchivePdf(context, "vehicle", v.id, v.plate)
                                                    exportingPdfId = null
                                                    res.onSuccess { file ->
                                                        snackbarHostState.showSnackbar("PDF İndirilenler klasörüne kaydedildi: ${file.fileName}")
                                                        ArchiveExportHelper.openFile(context, file)
                                                    }.onFailure { err ->
                                                        snackbarHostState.showSnackbar("PDF indirilemedi: ${err.localizedMessage}")
                                                    }
                                                }
                                            },
                                            enabled = exportingPdfId != v.id,
                                            border = BorderStroke(1.dp, Color(0xFF1B263B)),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            if (exportingPdfId == v.id) {
                                                CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(14.dp))
                                            } else {
                                                Icon(Icons.Default.PictureAsPdf, contentDescription = null, tint = Color(0xFFDC2626), modifier = Modifier.size(15.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("PDF İndir", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF1B263B))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        1 -> items(archive.contracts, key = { it.id }) { c ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = Color.White)
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(c.contractNo, fontWeight = FontWeight.Bold, color = Color(0xFF1B263B))
                                        Text(c.status, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFFC59B27))
                                    }
                                    Text("Satıcı: ${c.sellerName}", fontSize = 12.sp, color = Color(0xFF475569))
                                    Text("Alıcı: ${c.buyerName}", fontSize = 12.sp, color = Color(0xFF475569))
                                    c.vehicle?.let { v ->
                                        Text("Araç: ${v.brand} ${v.seriesModel} (${v.plate})", fontSize = 12.sp, color = Color(0xFF64748B))
                                    }
                                    Text(
                                        "Tutar: ${fmtPrice(c.totalPrice)} • Teslim: ${c.deliveryDate}",
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color(0xFF1B263B)
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                        OutlinedButton(
                                            onClick = {
                                                scope.launch {
                                                    exportingPdfId = c.id
                                                    val res = ArchiveExportHelper.downloadAdminArchivePdf(context, "contract", c.id, c.contractNo)
                                                    exportingPdfId = null
                                                    res.onSuccess { file ->
                                                        snackbarHostState.showSnackbar("Sözleşme PDF İndirilenler'e kaydedildi: ${file.fileName}")
                                                        ArchiveExportHelper.openFile(context, file)
                                                    }.onFailure { err ->
                                                        snackbarHostState.showSnackbar("PDF indirilemedi: ${err.localizedMessage}")
                                                    }
                                                }
                                            },
                                            enabled = exportingPdfId != c.id,
                                            border = BorderStroke(1.dp, Color(0xFF1B263B)),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 5.dp),
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            if (exportingPdfId == c.id) {
                                                CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(14.dp))
                                            } else {
                                                Icon(Icons.Default.PictureAsPdf, contentDescription = null, tint = Color(0xFFDC2626), modifier = Modifier.size(15.dp))
                                                Spacer(modifier = Modifier.width(5.dp))
                                                Text("PDF İndir", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF1B263B))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        else -> items(archive.customers, key = { it.id }) { cust ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = Color.White)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(cust.fullName, fontWeight = FontWeight.Bold, color = Color(0xFF1B263B))
                                        Text("${cust.phone} • ${cust.customerType} • ${cust.leadStatus}", fontSize = 12.sp, color = Color(0xFF64748B))
                                        Text("Danışman: ${cust.consultant?.fullName ?: "-"}", fontSize = 12.sp, color = Color(0xFF334155))
                                    }
                                    OutlinedButton(
                                        onClick = { adminViewModel.restoreArchiveItem("customer", cust.id) },
                                        border = BorderStroke(1.dp, Color(0xFFC59B27)),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Icon(Icons.Default.Restore, contentDescription = null, tint = Color(0xFFC59B27), modifier = Modifier.size(15.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Geri Yükle", fontSize = 11.sp, color = Color(0xFF1B263B))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
