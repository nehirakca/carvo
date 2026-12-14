package com.example.carvo.ui.screens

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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.carvo.data.model.AutoReminderItem
import com.example.carvo.data.model.CreateTaskRequest
import com.example.carvo.data.model.OperationTaskItem
import com.example.carvo.data.model.StaffOptionItem
import com.example.carvo.data.model.VehicleOptionItem
import com.example.carvo.ui.theme.*
import com.example.carvo.ui.viewmodel.OperationsViewModel

/**
 * Görev & Otomatik Gecikme Hatırlatıcıları Ekranı
 * Yönetici (ADMIN) ve Satış Danışmanı (CONSULTANT) için ortak operasyon takip ekranı.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TasksRemindersScreen(
    userRole: String,
    operationsViewModel: OperationsViewModel,
    onNavigateBack: () -> Unit,
    onNavigateRoute: (String) -> Unit
) {
    val context = LocalContext.current
    val dashboard by operationsViewModel.tasksDashboard.collectAsState()
    val isLoading by operationsViewModel.isLoadingTasks.collectAsState()

    var selectedTab by remember { mutableIntStateOf(0) } // 0: Otomatik Hatırlatıcılar, 1: Görevler
    var taskStatusFilter by remember { mutableStateOf("ALL") }
    var showCreateDialog by remember { mutableStateOf(false) }

    val isAdmin = userRole.equals("ADMIN", ignoreCase = true)

    LaunchedEffect(Unit) {
        operationsViewModel.fetchTasksDashboard()
    }

    if (showCreateDialog) {
        CreateOperationTaskDialog(
            isAdmin = isAdmin,
            defaultDate = dashboard.today.ifBlank { "2026-12-20" },
            staffList = dashboard.staff,
            vehicleList = dashboard.vehicles,
            onDismiss = { showCreateDialog = false },
            onSubmit = { req ->
                operationsViewModel.createTask(req) { ok, msg ->
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                    if (ok) {
                        showCreateDialog = false
                        selectedTab = 1
                    }
                }
            }
        )
    }

    val filteredTasks = remember(dashboard.tasks, taskStatusFilter) {
        when (taskStatusFilter) {
            "PENDING" -> dashboard.tasks.filter { it.status != "COMPLETED" }
            "OVERDUE" -> dashboard.tasks.filter { it.isOverdue }
            "COMPLETED" -> dashboard.tasks.filter { it.status == "COMPLETED" }
            else -> dashboard.tasks
        }
    }

    Scaffold(
        containerColor = CarvoBackground,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Görev & Hatırlatıcılar",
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
                colors = TopAppBarDefaults.topAppBarColors(containerColor = CarvoNavyPrimary)
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showCreateDialog = true },
                containerColor = CarvoNavyPrimary,
                contentColor = CarvoGoldLight,
                icon = { Icon(Icons.Default.AddTask, contentDescription = null, tint = CarvoGoldAccent) },
                text = { Text("Yeni Görev", fontWeight = FontWeight.Bold) }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(CarvoBackground)
        ) {
            // 1. ÖZET KPI KARTLARI
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TaskMiniStatCard(
                    label = "Gecikme Uyarısı",
                    value = dashboard.stats.autoRemindersCount.toString(),
                    accent = Color(0xFFE65100),
                    modifier = Modifier.weight(1f)
                )
                TaskMiniStatCard(
                    label = "Bekleyen",
                    value = dashboard.stats.pending.toString(),
                    accent = CarvoNavyPrimary,
                    modifier = Modifier.weight(1f)
                )
                TaskMiniStatCard(
                    label = "Gecikmiş",
                    value = dashboard.stats.overdue.toString(),
                    accent = Color(0xFFC62828),
                    modifier = Modifier.weight(1f)
                )
                TaskMiniStatCard(
                    label = "Tamamlandı",
                    value = dashboard.stats.completed.toString(),
                    accent = CarvoSuccessGreen,
                    modifier = Modifier.weight(1f)
                )
            }

            // 2. SEKME ÇUBUĞU
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = CarvoCardSurface,
                contentColor = CarvoNavyPrimary,
                indicator = { tabPositions ->
                    TabRowDefaults.SecondaryIndicator(
                        modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                        height = 2.5.dp,
                        color = CarvoGoldAccent
                    )
                }
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = {
                        Text(
                            text = "Gecikme Uyarıları (${dashboard.reminders.size})",
                            fontWeight = if (selectedTab == 0) FontWeight.Bold else FontWeight.Medium,
                            fontSize = 12.5.sp,
                            color = if (selectedTab == 0) CarvoNavyPrimary else CarvoTextSecondary
                        )
                    }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = {
                        Text(
                            text = "${if (isAdmin) "Ekip Görevleri" else "Görevlerim"} (${dashboard.tasks.size})",
                            fontWeight = if (selectedTab == 1) FontWeight.Bold else FontWeight.Medium,
                            fontSize = 12.5.sp,
                            color = if (selectedTab == 1) CarvoNavyPrimary else CarvoTextSecondary
                        )
                    }
                )
            }

            if (isLoading && dashboard.tasks.isEmpty() && dashboard.reminders.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = CarvoNavyPrimary)
                }
            } else if (selectedTab == 0) {
                // SEKME 1: OTOMATİK GECİKME HATIRLATICILARI
                if (dashboard.reminders.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(28.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Default.Verified, contentDescription = null, tint = CarvoSuccessGreen, modifier = Modifier.size(56.dp))
                            Spacer(modifier = Modifier.height(10.dp))
                            Text("Harika! Acil gecikme uyarısı bulunmuyor.", color = CarvoNavyPrimary, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("Stok süresi, ekspertiz onayı, müşteri dönüşü, randevu ve evrak tarihleri güncel.", color = CarvoTextSecondary, fontSize = 12.sp)
                        }
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(dashboard.reminders, key = { it.id }) { reminder ->
                            AutoReminderCard(
                                reminder = reminder,
                                onAction = {
                                    reminder.targetRoute?.let { route -> onNavigateRoute(route) }
                                }
                            )
                        }
                        item { Spacer(modifier = Modifier.height(70.dp)) }
                    }
                }
            } else {
                // SEKME 2: MANUEL GÖREVLER
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        "ALL" to "Tümü",
                        "PENDING" to "Bekleyen",
                        "OVERDUE" to "Gecikmiş",
                        "COMPLETED" to "Tamamlanan"
                    ).forEach { (key, label) ->
                        FilterChip(
                            selected = taskStatusFilter == key,
                            onClick = { taskStatusFilter = key },
                            label = { Text(label, fontSize = 12.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CarvoNavyPrimary,
                                selectedLabelColor = CarvoGoldLight
                            )
                        )
                    }
                }

                if (filteredTasks.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(28.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Default.Checklist, contentDescription = null, tint = CarvoGoldAccent, modifier = Modifier.size(52.dp))
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("Bu kategoride görev bulunmuyor", color = CarvoNavyPrimary, fontWeight = FontWeight.Bold, fontSize = 14.5.sp)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("Sağ alttaki 'Yeni Görev' butonu ile kendinize veya ekibinize görev ekleyebilirsiniz.", color = CarvoTextSecondary, fontSize = 12.sp)
                        }
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(filteredTasks, key = { it.id }) { task ->
                            OperationTaskCard(
                                task = task,
                                onToggleComplete = {
                                    val nextStatus = if (task.status == "COMPLETED") "PENDING" else "COMPLETED"
                                    operationsViewModel.updateTaskStatus(task.id, nextStatus) { _, msg ->
                                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                    }
                                },
                                onDelete = {
                                    operationsViewModel.deleteTask(task.id) { _, msg ->
                                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                    }
                                }
                            )
                        }
                        item { Spacer(modifier = Modifier.height(74.dp)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun TaskMiniStatCard(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = CarvoCardSurface),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.25f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = value, color = accent, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp)
            Text(
                text = label,
                color = CarvoTextSecondary,
                fontSize = 9.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun AutoReminderCard(
    reminder: AutoReminderItem,
    onAction: () -> Unit
) {
    val isHigh = reminder.severity.equals("HIGH", ignoreCase = true)
    val accent = if (isHigh) Color(0xFFC62828) else Color(0xFFE65100)
    val icon = when (reminder.type) {
        "STALE_LISTING" -> Icons.Default.TimerOff
        "EXPERTISE_OR_APPROVAL" -> Icons.Default.PendingActions
        "CUSTOMER_FOLLOWUP" -> Icons.Default.PersonSearch
        "APPOINTMENT_REMINDER" -> Icons.Default.EventBusy
        "DOCUMENT_EXPIRING" -> Icons.Default.Description
        else -> Icons.Default.NotificationsActive
    }

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = CarvoCardSurface),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(13.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = accent, modifier = Modifier.size(21.dp))
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = accent.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = if (isHigh) "ACİL" else "DİKKAT",
                            color = accent,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Text(
                        text = reminder.title,
                        color = CarvoNavyPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = reminder.subtitle,
                    color = CarvoTextSecondary,
                    fontSize = 12.sp,
                    lineHeight = 16.sp
                )
                if (!reminder.targetRoute.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "${reminder.actionLabel} →",
                        color = CarvoNavyPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        modifier = Modifier.clickable { onAction() }
                    )
                }
            }
        }
    }
}

@Composable
private fun OperationTaskCard(
    task: OperationTaskItem,
    onToggleComplete: () -> Unit,
    onDelete: () -> Unit
) {
    val isDone = task.status == "COMPLETED"
    val priorityColor = when (task.priority.uppercase()) {
        "HIGH" -> Color(0xFFC62828)
        "LOW" -> Color(0xFF2E7D32)
        else -> Color(0xFFD97706)
    }
    val priorityLabel = when (task.priority.uppercase()) {
        "HIGH" -> "Yüksek"
        "LOW" -> "Düşük"
        else -> "Orta"
    }

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isDone) CarvoCardSurface.copy(alpha = 0.72f) else CarvoCardSurface
        ),
        border = BorderStroke(
            width = 1.dp,
            color = if (task.isOverdue) Color(0xFFC62828).copy(alpha = 0.55f) else CarvoBorder
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Checkbox(
                checked = isDone,
                onCheckedChange = { onToggleComplete() },
                colors = CheckboxDefaults.colors(
                    checkedColor = CarvoSuccessGreen,
                    uncheckedColor = CarvoNavyPrimary
                )
            )
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = task.title,
                        color = if (isDone) CarvoTextSecondary else CarvoNavyPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        textDecoration = if (isDone) TextDecoration.LineThrough else TextDecoration.None,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onDelete, modifier = Modifier.size(30.dp)) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = "Sil", tint = Color(0xFFC62828), modifier = Modifier.size(18.dp))
                    }
                }
                if (!task.description.isNullOrBlank()) {
                    Text(
                        text = task.description,
                        color = CarvoTextSecondary,
                        fontSize = 12.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                }
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (task.isOverdue) Color(0xFFFFEBEE) else CarvoBackground
                    ) {
                        Text(
                            text = if (task.isOverdue) "GECİKMİŞ • ${task.dueDate}" else "Son Tarih: ${task.dueDate}",
                            color = if (task.isOverdue) Color(0xFFC62828) else CarvoNavyPrimary,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = priorityColor.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = priorityLabel,
                            color = priorityColor,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                    if (!task.assignedToName.isNullOrBlank()) {
                        Surface(shape = RoundedCornerShape(6.dp), color = CarvoNavyPrimary.copy(alpha = 0.08f)) {
                            Text(
                                text = task.assignedToName,
                                color = CarvoNavyPrimary,
                                fontSize = 10.5.sp,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
                if (!task.vehicleLabel.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Araç: ${task.vehicleLabel}",
                        color = CarvoNavyLight,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

@Composable
private fun CreateOperationTaskDialog(
    isAdmin: Boolean,
    defaultDate: String,
    staffList: List<StaffOptionItem>,
    vehicleList: List<VehicleOptionItem>,
    onDismiss: () -> Unit,
    onSubmit: (CreateTaskRequest) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("GENERAL") }
    var priority by remember { mutableStateOf("MEDIUM") }
    var dueDate by remember { mutableStateOf(defaultDate) }
    var selectedAssigneeId by remember { mutableStateOf<String?>(null) }
    var selectedVehicleId by remember { mutableStateOf<String?>(null) }
    var showAssigneeMenu by remember { mutableStateOf(false) }
    var showVehicleMenu by remember { mutableStateOf(false) }

    val categories = listOf(
        "GENERAL" to "Genel",
        "EXPERTISE" to "Ekspertiz",
        "CUSTOMER_FOLLOWUP" to "Müşteri Takibi",
        "LISTING" to "İlan",
        "DOCUMENT" to "Evrak",
        "APPOINTMENT" to "Randevu"
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CarvoCardSurface,
        title = { Text("Yeni Operasyon Görevi", color = CarvoNavyPrimary, fontWeight = FontWeight.Bold, fontSize = 17.sp) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Görev Başlığı *") },
                    placeholder = { Text("Örn. 34 ABC 123 ekspertiz raporu alınacak") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Açıklama (İsteğe Bağlı)") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = dueDate,
                    onValueChange = { dueDate = it },
                    label = { Text("Son Tarih (YYYY-AA-GG)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Kategori", color = CarvoNavyPrimary, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    categories.forEach { (key, label) ->
                        FilterChip(
                            selected = category == key,
                            onClick = { category = key },
                            label = { Text(label, fontSize = 11.sp) }
                        )
                    }
                }

                Text("Öncelik", color = CarvoNavyPrimary, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("LOW" to "Düşük", "MEDIUM" to "Orta", "HIGH" to "Yüksek").forEach { (k, l) ->
                        FilterChip(
                            selected = priority == k,
                            onClick = { priority = k },
                            label = { Text(l, fontSize = 11.5.sp) }
                        )
                    }
                }

                if (isAdmin && staffList.isNotEmpty()) {
                    Box {
                        OutlinedButton(
                            onClick = { showAssigneeMenu = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            val selectedName = staffList.find { it.id == selectedAssigneeId }?.fullName ?: "Sorumlu Danışman Seç (Kendime)"
                            Text(selectedName, color = CarvoNavyPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        DropdownMenu(expanded = showAssigneeMenu, onDismissRequest = { showAssigneeMenu = false }) {
                            DropdownMenuItem(
                                text = { Text("Kendime Ata") },
                                onClick = { selectedAssigneeId = null; showAssigneeMenu = false }
                            )
                            staffList.forEach { staff ->
                                DropdownMenuItem(
                                    text = { Text("${staff.fullName} (${staff.role})") },
                                    onClick = { selectedAssigneeId = staff.id; showAssigneeMenu = false }
                                )
                            }
                        }
                    }
                }

                if (vehicleList.isNotEmpty()) {
                    Box {
                        OutlinedButton(
                            onClick = { showVehicleMenu = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            val selectedLabel = vehicleList.find { it.id == selectedVehicleId }?.label ?: "İlgili Araç (İsteğe Bağlı)"
                            Text(selectedLabel, color = CarvoNavyPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        DropdownMenu(expanded = showVehicleMenu, onDismissRequest = { showVehicleMenu = false }) {
                            DropdownMenuItem(
                                text = { Text("Araç Seçme") },
                                onClick = { selectedVehicleId = null; showVehicleMenu = false }
                            )
                            vehicleList.take(20).forEach { v ->
                                DropdownMenuItem(
                                    text = { Text(v.label) },
                                    onClick = { selectedVehicleId = v.id; showVehicleMenu = false }
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isNotBlank()) {
                        onSubmit(
                            CreateTaskRequest(
                                title = title.trim(),
                                description = description.trim().ifBlank { null },
                                category = category,
                                priority = priority,
                                dueDate = dueDate.trim().ifBlank { defaultDate },
                                assignedToId = selectedAssigneeId,
                                vehicleId = selectedVehicleId
                            )
                        )
                    }
                },
                enabled = title.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = CarvoNavyPrimary)
            ) {
                Text("Görevi Kaydet", color = CarvoGoldLight, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Vazgeç", color = CarvoTextSecondary)
            }
        }
    )
}
