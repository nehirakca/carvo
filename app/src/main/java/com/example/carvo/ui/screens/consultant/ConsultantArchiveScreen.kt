package com.example.carvo.ui.screens.consultant

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.carvo.data.api.NetworkConfig
import com.example.carvo.data.api.RetrofitClient
import com.example.carvo.data.model.ConsultantVehicle
import com.example.carvo.data.model.Contract
import com.example.carvo.data.model.Customer
import com.example.carvo.data.util.ArchiveExportHelper
import com.example.carvo.data.util.ExportedFileResult
import com.example.carvo.ui.theme.*
import com.example.carvo.ui.viewmodel.CarvoViewModel
import com.example.carvo.ui.viewmodel.ConsultantViewModel
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale

/**
 * Satış Danışmanı (CONSULTANT) İzole Arşiv Ekranı — Görsel Mockup Uyumlu
 * 3 Sekme (Araçlar, Sözleşmeler, Müşteriler) + Excel (.xlsx) & Tekil PDF dışa aktarma
 * Dosya Sahibi: Nehir Akca (feat/consultant-panel)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConsultantArchiveScreen(
    viewModel: CarvoViewModel,
    consultantViewModel: ConsultantViewModel,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val archive by consultantViewModel.archive.collectAsState()
    val isLoading by consultantViewModel.isLoadingArchive.collectAsState()

    var selectedTabIndex by remember { mutableStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }

    var isExportingExcel by remember { mutableStateOf(false) }
    var exportedExcelFile by remember { mutableStateOf<ExportedFileResult?>(null) }
    var downloadingPdfKey by remember { mutableStateOf<String?>(null) }
    var restoringVehicleId by remember { mutableStateOf<String?>(null) }

    val tabs = listOf(
        "vehicles" to "Araçlar",
        "contracts" to "Sözleşmeler",
        "customers" to "Müşteriler"
    )

    LaunchedEffect(selectedTabIndex, searchQuery) {
        consultantViewModel.fetchArchive(
            tab = tabs[selectedTabIndex].first,
            q = searchQuery
        )
    }

    // Excel indirildiğinde Aç / Paylaş menüsü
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
                    text = "${fileRes.fileName}\n\nDosyayı Excel uygulamasıyla açabilir veya WhatsApp / E-posta üzerinden paylaşabilirsiniz.",
                    color = CarvoTextSecondary,
                    fontSize = 13.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val target = fileRes
                        exportedExcelFile = null
                        ArchiveExportHelper.openFile(context, target, "Excel Raporunu Paylaş")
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
                        ArchiveExportHelper.shareFile(context, target, "Excel Raporunu Paylaş")
                    },
                    border = BorderStroke(1.dp, CarvoGoldAccent)
                ) {
                    Text("Paylaş", color = CarvoNavyPrimary, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    fun handlePdfDownload(type: String, id: String, label: String, shareOnly: Boolean = false) {
        val key = "$type:$id"
        if (downloadingPdfKey != null) return
        scope.launch {
            downloadingPdfKey = key
            val result = ArchiveExportHelper.downloadArchivePdf(context, type, id, label)
            downloadingPdfKey = null
            result.onSuccess { exported ->
                Toast.makeText(context, "PDF belgesi indirildi: ${exported.fileName}", Toast.LENGTH_SHORT).show()
                if (shareOnly) {
                    ArchiveExportHelper.shareFile(context, exported, "PDF Belgesini Paylaş")
                } else {
                    ArchiveExportHelper.openFile(context, exported, "PDF Belgesini Aç / Paylaş")
                }
            }.onFailure { err ->
                Toast.makeText(context, err.localizedMessage ?: "PDF indirilemedi", Toast.LENGTH_LONG).show()
            }
        }
    }

    Scaffold(
        containerColor = CarvoBackground,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Arşiv",
                        color = CarvoCardSurface,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Geri",
                            tint = CarvoCardSurface
                        )
                    }
                },
                actions = {
                    Button(
                        onClick = {
                            if (!isExportingExcel) {
                                scope.launch {
                                    isExportingExcel = true
                                    val result = ArchiveExportHelper.downloadArchiveExcel(context)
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
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(CarvoBackground)
        ) {
            // Mockup Uyumlu Beyaz 3 Sekmeli Bar + Altın Çizgi
            TabRow(
                selectedTabIndex = selectedTabIndex,
                containerColor = CarvoCardSurface,
                contentColor = CarvoNavyPrimary,
                indicator = { tabPositions ->
                    TabRowDefaults.SecondaryIndicator(
                        modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTabIndex]),
                        height = 2.5.dp,
                        color = CarvoGoldAccent
                    )
                },
                divider = { HorizontalDivider(color = CarvoDivider) }
            ) {
                tabs.forEachIndexed { index, (_, label) ->
                    val selected = selectedTabIndex == index
                    Tab(
                        selected = selected,
                        onClick = { selectedTabIndex = index },
                        text = {
                            Text(
                                text = label,
                                fontSize = 13.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) CarvoNavyPrimary else CarvoTextSecondary,
                                maxLines = 1
                            )
                        }
                    )
                }
            }

            // Arama Kutusu (Mockup'taki yumuşak gri kutu)
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = {
                    Text(
                        text = "Arşivde ara (marka, plaka, isim)...",
                        fontSize = 13.sp,
                        color = CarvoTextSecondary
                    )
                },
                leadingIcon = {
                    Icon(Icons.Default.Search, contentDescription = null, tint = CarvoTextSecondary)
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Clear, contentDescription = "Temizle")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = Color(0xFFEAECEF),
                    unfocusedContainerColor = Color(0xFFEAECEF),
                    focusedBorderColor = CarvoGoldAccent,
                    unfocusedBorderColor = Color.Transparent
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            )

            // Bölüm Başlığı (Arşivlenmiş Araçlar (N))
            val sectionHeaderTitle = when (selectedTabIndex) {
                0 -> "Arşivlenmiş Araçlar (${archive.counts.vehicles})"
                1 -> "Arşivlenmiş Sözleşmeler (${archive.counts.contracts})"
                else -> "Arşivlenmiş Müşteriler (${archive.counts.customers})"
            }
            Text(
                text = sectionHeaderTitle,
                color = CarvoNavyPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
            )

            Spacer(modifier = Modifier.height(6.dp))

            if (isLoading && archive.vehicles.isEmpty() && archive.contracts.isEmpty() && archive.customers.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = CarvoNavyPrimary)
                }
            } else {
                when (selectedTabIndex) {
                    0 -> ArchiveVehiclesTab(
                        vehicles = archive.vehicles,
                        downloadingPdfKey = downloadingPdfKey,
                        restoringVehicleId = restoringVehicleId,
                        onDownloadPdf = { v -> handlePdfDownload("vehicle", v.id, v.plate, shareOnly = false) },
                        onSharePdf = { v -> handlePdfDownload("vehicle", v.id, v.plate, shareOnly = true) },
                        onRestore = { v ->
                            if (restoringVehicleId == null) {
                                scope.launch {
                                    restoringVehicleId = v.id
                                    try {
                                        val res = RetrofitClient.consultantApi.restoreVehicle(v.id)
                                        restoringVehicleId = null
                                        if (res.success) {
                                            Toast.makeText(context, res.message ?: "Araç tekrar Satışta portföye geri yüklendi", Toast.LENGTH_SHORT).show()
                                            consultantViewModel.fetchArchive(tab = "vehicles", q = searchQuery)
                                            consultantViewModel.fetchVehicles(status = "ALL")
                                            viewModel.fetchVehicles()
                                        } else {
                                            Toast.makeText(context, res.message ?: "Geri yüklenemedi", Toast.LENGTH_LONG).show()
                                        }
                                    } catch (e: Exception) {
                                        restoringVehicleId = null
                                        Toast.makeText(context, e.localizedMessage ?: "Geri yükleme hatası", Toast.LENGTH_LONG).show()
                                    }
                                }
                            }
                        }
                    )
                    1 -> ArchiveContractsTab(
                        contracts = archive.contracts,
                        downloadingPdfKey = downloadingPdfKey,
                        onDownloadPdf = { c -> handlePdfDownload("contract", c.id, c.contractNo, shareOnly = false) },
                        onSharePdf = { c -> handlePdfDownload("contract", c.id, c.contractNo, shareOnly = true) }
                    )
                    else -> ArchiveCustomersTab(archive.customers)
                }
            }
        }
    }
}

@Composable
private fun ArchiveVehiclesTab(
    vehicles: List<ConsultantVehicle>,
    downloadingPdfKey: String?,
    restoringVehicleId: String?,
    onDownloadPdf: (ConsultantVehicle) -> Unit,
    onSharePdf: (ConsultantVehicle) -> Unit,
    onRestore: (ConsultantVehicle) -> Unit
) {
    val kmFormatter = remember { NumberFormat.getNumberInstance(Locale.forLanguageTag("tr-TR")) }
    if (vehicles.isEmpty()) {
        ArchiveEmptyState("Arşivlenmiş veya satılmış aracınız bulunmuyor.")
        return
    }
    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(vehicles, key = { it.id }) { vehicle ->
            val isSold = vehicle.status.equals("SOLD", ignoreCase = true)
            val isPdfBusy = downloadingPdfKey == "vehicle:${vehicle.id}"
            val imageUrl = NetworkConfig.resolveMediaUrl(vehicle.coverImageUrl)

            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = CarvoCardSurface),
                border = BorderStroke(1.dp, CarvoBorder.copy(alpha = 0.7f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top
                    ) {
                        // Sol: Küçük Araç Görseli + "SATILDI" / "Kaldırıldı" Damgası
                        Box(
                            modifier = Modifier
                                .width(100.dp)
                                .height(80.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFFDDE2E8)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (!imageUrl.isNullOrBlank()) {
                                AsyncImage(
                                    model = imageUrl,
                                    contentDescription = "${vehicle.brand} ${vehicle.seriesModel}",
                                    contentScale = ContentScale.Crop,
                                    alpha = 0.55f,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.DirectionsCar,
                                    contentDescription = null,
                                    tint = CarvoTextSecondary.copy(alpha = 0.6f),
                                    modifier = Modifier.size(38.dp)
                                )
                            }

                            if (isSold) {
                                Surface(
                                    color = Color(0xFF7F1D1D),
                                    shape = RoundedCornerShape(4.dp),
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.7f)),
                                    modifier = Modifier.rotate(-8f)
                                ) {
                                    Text(
                                        text = "SATILDI",
                                        color = Color.White,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 1.sp,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            } else {
                                Surface(
                                    color = Color(0xFF334155).copy(alpha = 0.92f),
                                    shape = RoundedCornerShape(5.dp)
                                ) {
                                    Text(
                                        text = "Kaldırıldı",
                                        color = Color.White,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        // Sağ: Başlık, Durum Rozeti, Fiyat, KM/Vites/Yakıt, Plaka
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top
                            ) {
                                Text(
                                    text = "${vehicle.year} ${vehicle.brand} ${vehicle.seriesModel}",
                                    color = CarvoNavyPrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    lineHeight = 17.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = Color(0xFFE5E7EB)
                                ) {
                                    Text(
                                        text = if (isSold) "Satıldı" else "Yayından Kaldırıldı",
                                        color = CarvoNavyPrimary,
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = formatTryCurrency(vehicle.soldPrice ?: vehicle.price),
                                color = CarvoNavyPrimary,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 14.sp
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = "${kmFormatter.format(vehicle.km)} km | ${vehicle.transmission} | ${vehicle.fuelType}",
                                color = CarvoTextSecondary,
                                fontSize = 11.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = vehicle.plate,
                                color = CarvoTextPrimary,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider(color = CarvoDivider)
                    Spacer(modifier = Modifier.height(8.dp))

                    // Alt Satır: Satış Tarihi & Satın Alan + PDF İndir / Paylaş
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isSold) {
                                    "Satış Tarihi: ${vehicle.soldAt?.take(10) ?: "-"}"
                                } else {
                                    "Arşivlenme: ${vehicle.createdAt?.take(10) ?: "-"}"
                                },
                                color = CarvoTextSecondary,
                                fontSize = 11.sp
                            )
                            if (!vehicle.buyerName.isNullOrBlank()) {
                                Row {
                                    Text("Satın Alan: ", color = CarvoTextSecondary, fontSize = 11.sp)
                                    Text(
                                        text = vehicle.buyerName,
                                        color = CarvoNavyPrimary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        textDecoration = TextDecoration.Underline
                                    )
                                }
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = { onRestore(vehicle) },
                                enabled = restoringVehicleId == null,
                                border = BorderStroke(1.dp, CarvoGoldAccent),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.height(32.dp)
                            ) {
                                if (restoringVehicleId == vehicle.id) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(13.dp),
                                        strokeWidth = 2.dp,
                                        color = CarvoNavyPrimary
                                    )
                                } else {
                                    Icon(Icons.Default.Restore, contentDescription = null, tint = CarvoNavyPrimary, modifier = Modifier.size(14.dp))
                                }
                                Spacer(modifier = Modifier.width(3.dp))
                                Text("Geri Yükle", color = CarvoNavyPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                            IconButton(
                                onClick = { onSharePdf(vehicle) },
                                enabled = downloadingPdfKey == null,
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Share,
                                    contentDescription = "PDF Paylaş",
                                    tint = CarvoNavyPrimary,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                            Button(
                                onClick = { onDownloadPdf(vehicle) },
                                enabled = downloadingPdfKey == null,
                                colors = ButtonDefaults.buttonColors(containerColor = CarvoNavyPrimary),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.height(32.dp)
                            ) {
                                if (isPdfBusy) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(13.dp),
                                        strokeWidth = 2.dp,
                                        color = CarvoGoldAccent
                                    )
                                } else {
                                    Icon(Icons.Default.PictureAsPdf, contentDescription = null, tint = CarvoGoldAccent, modifier = Modifier.size(14.dp))
                                }
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("PDF İndir", color = CarvoGoldLight, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ArchiveContractsTab(
    contracts: List<Contract>,
    downloadingPdfKey: String?,
    onDownloadPdf: (Contract) -> Unit,
    onSharePdf: (Contract) -> Unit
) {
    if (contracts.isEmpty()) {
        ArchiveEmptyState("Size ait düzenlenmiş sözleşme bulunmuyor.")
        return
    }
    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(contracts, key = { it.id }) { contract ->
            val isPdfBusy = downloadingPdfKey == "contract:${contract.id}"

            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = CarvoCardSurface),
                border = BorderStroke(1.dp, CarvoBorder.copy(alpha = 0.7f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = contract.contractNo,
                            color = CarvoNavyPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = CarvoGoldLight
                        ) {
                            Text(
                                text = when (contract.contractType.uppercase()) {
                                    "SALE" -> "Satış"
                                    "CONSIGNMENT" -> "Konsinye"
                                    "DEPOSIT" -> "Kapora"
                                    else -> contract.contractType
                                },
                                color = CarvoNavyDark,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Satıcı: Carvo", color = CarvoTextSecondary, fontSize = 12.sp)
                    Text("Alıcı: ${contract.buyerName}", color = CarvoTextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    contract.vehicle?.let { v ->
                        Text(
                            text = "Araç: ${v.brand} ${v.seriesModel} (${v.plate})",
                            color = CarvoTextSecondary,
                            fontSize = 12.sp
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Teslim: ${contract.deliveryDate}", color = CarvoTextSecondary, fontSize = 11.sp)
                        Text(
                            text = formatTryCurrency(contract.totalPrice),
                            color = CarvoGoldAccent,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider(color = CarvoDivider)
                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = { onSharePdf(contract) },
                            enabled = downloadingPdfKey == null,
                            border = BorderStroke(1.dp, CarvoBorder),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Icon(Icons.Default.Share, contentDescription = "PDF Paylaş", tint = CarvoNavyPrimary, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Paylaş", color = CarvoNavyPrimary, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = { onDownloadPdf(contract) },
                            enabled = downloadingPdfKey == null,
                            colors = ButtonDefaults.buttonColors(containerColor = CarvoNavyPrimary),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            if (isPdfBusy) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(14.dp),
                                    strokeWidth = 2.dp,
                                    color = CarvoGoldAccent
                                )
                            } else {
                                Icon(Icons.Default.PictureAsPdf, contentDescription = null, tint = CarvoGoldAccent, modifier = Modifier.size(15.dp))
                            }
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("PDF İndir", color = CarvoGoldLight, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ArchiveCustomersTab(customers: List<Customer>) {
    if (customers.isEmpty()) {
        ArchiveEmptyState("Arşivlenmiş veya kapanmış müşteriniz bulunmuyor.")
        return
    }
    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(customers, key = { it.id }) { customer ->
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = CarvoCardSurface),
                border = BorderStroke(1.dp, CarvoBorder.copy(alpha = 0.7f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = customer.fullName,
                            color = CarvoNavyPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xFFE8F5E9)
                        ) {
                            Text(
                                text = if (customer.isArchived) "Arşivli" else "Kapatıldı",
                                color = CarvoSuccessGreen,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(customer.phone, color = CarvoTextSecondary, fontSize = 12.sp)
                    if (!customer.notes.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(customer.notes, color = CarvoTextSecondary, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun ArchiveEmptyState(message: String) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = Icons.Default.Inventory2,
                contentDescription = null,
                tint = CarvoTextSecondary,
                modifier = Modifier.size(52.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = message,
                color = CarvoTextSecondary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}
