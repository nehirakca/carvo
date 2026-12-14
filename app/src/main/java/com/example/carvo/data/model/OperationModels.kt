package com.example.carvo.data.model

import com.google.gson.annotations.SerializedName

/**
 * Görev & Gecikme Hatırlatıcıları + Dijital Evrak Merkezi Veri Modelleri
 */
data class TaskStatsSummary(
    @SerializedName("pending") val pending: Int = 0,
    @SerializedName("overdue") val overdue: Int = 0,
    @SerializedName("completed") val completed: Int = 0,
    @SerializedName("auto_reminders_count") val autoRemindersCount: Int = 0
)

data class OperationTaskItem(
    @SerializedName("id") val id: String,
    @SerializedName("title") val title: String,
    @SerializedName("description") val description: String? = null,
    @SerializedName("category") val category: String = "GENERAL",
    @SerializedName("priority") val priority: String = "MEDIUM",
    @SerializedName("status") val status: String = "PENDING",
    @SerializedName("due_date") val dueDate: String = "",
    @SerializedName("is_overdue") val isOverdue: Boolean = false,
    @SerializedName("days_remaining") val daysRemaining: Int? = null,
    @SerializedName("assigned_to_id") val assignedToId: String? = null,
    @SerializedName("assigned_to_name") val assignedToName: String? = null,
    @SerializedName("created_by_id") val createdById: String? = null,
    @SerializedName("vehicle_id") val vehicleId: String? = null,
    @SerializedName("vehicle_label") val vehicleLabel: String? = null,
    @SerializedName("customer_id") val customerId: String? = null,
    @SerializedName("customer_name") val customerName: String? = null,
    @SerializedName("completed_at") val completedAt: String? = null,
    @SerializedName("created_at") val createdAt: String? = null
)

data class AutoReminderItem(
    @SerializedName("id") val id: String,
    @SerializedName("type") val type: String = "",
    @SerializedName("severity") val severity: String = "MEDIUM", // HIGH, MEDIUM, LOW
    @SerializedName("title") val title: String,
    @SerializedName("subtitle") val subtitle: String = "",
    @SerializedName("days_metric") val daysMetric: Int = 0,
    @SerializedName("target_route") val targetRoute: String? = null,
    @SerializedName("related_id") val relatedId: String? = null,
    @SerializedName("action_label") val actionLabel: String = "İncele"
)

data class StaffOptionItem(
    @SerializedName("id") val id: String,
    @SerializedName("full_name") val fullName: String,
    @SerializedName("role") val role: String = "CONSULTANT"
)

data class VehicleOptionItem(
    @SerializedName("id") val id: String,
    @SerializedName("label") val label: String
)

data class TasksDashboardResponse(
    @SerializedName("today") val today: String = "",
    @SerializedName("stats") val stats: TaskStatsSummary = TaskStatsSummary(),
    @SerializedName("tasks") val tasks: List<OperationTaskItem> = emptyList(),
    @SerializedName("reminders") val reminders: List<AutoReminderItem> = emptyList(),
    @SerializedName("staff") val staff: List<StaffOptionItem> = emptyList(),
    @SerializedName("vehicles") val vehicles: List<VehicleOptionItem> = emptyList()
)

data class CreateTaskRequest(
    @SerializedName("title") val title: String,
    @SerializedName("description") val description: String? = null,
    @SerializedName("category") val category: String = "GENERAL",
    @SerializedName("priority") val priority: String = "MEDIUM",
    @SerializedName("due_date") val dueDate: String,
    @SerializedName("assigned_to_id") val assignedToId: String? = null,
    @SerializedName("vehicle_id") val vehicleId: String? = null
)

data class UpdateTaskRequest(
    @SerializedName("status") val status: String? = null,
    @SerializedName("title") val title: String? = null,
    @SerializedName("description") val description: String? = null,
    @SerializedName("priority") val priority: String? = null,
    @SerializedName("due_date") val dueDate: String? = null
)

// --- DİJİTAL EVRAK MERKEZİ ---

data class VehicleDocumentItem(
    @SerializedName("id") val id: String,
    @SerializedName("title") val title: String,
    @SerializedName("doc_type") val docType: String = "DIGER",
    @SerializedName("file_url") val fileUrl: String = "",
    @SerializedName("file_name") val fileName: String = "",
    @SerializedName("mime_type") val mimeType: String = "application/pdf",
    @SerializedName("file_size_bytes") val fileSizeBytes: Int? = null,
    @SerializedName("expiry_date") val expiryDate: String? = null,
    @SerializedName("expiry_days_remaining") val expiryDaysRemaining: Int? = null,
    @SerializedName("is_expired") val isExpired: Boolean = false,
    @SerializedName("is_expiring_soon") val isExpiringSoon: Boolean = false,
    @SerializedName("notes") val notes: String? = null,
    @SerializedName("vehicle_id") val vehicleId: String? = null,
    @SerializedName("vehicle_label") val vehicleLabel: String? = null,
    @SerializedName("vehicle_plate") val vehiclePlate: String? = null,
    @SerializedName("contract_id") val contractId: String? = null,
    @SerializedName("uploaded_by_id") val uploadedById: String? = null,
    @SerializedName("uploaded_by_name") val uploadedByName: String? = null,
    @SerializedName("is_customer_visible") val isCustomerVisible: Boolean = false,
    @SerializedName("created_at") val createdAt: String? = null
)

data class DocumentsCenterResponse(
    @SerializedName("total_count") val totalCount: Int = 0,
    @SerializedName("expiring_count") val expiringCount: Int = 0,
    @SerializedName("documents") val documents: List<VehicleDocumentItem> = emptyList(),
    @SerializedName("vehicles") val vehicles: List<VehicleOptionItem> = emptyList()
)

data class UploadDocumentRequest(
    @SerializedName("title") val title: String,
    @SerializedName("doc_type") val docType: String,
    @SerializedName("file_base64") val fileBase64: String,
    @SerializedName("file_name") val fileName: String,
    @SerializedName("mime_type") val mimeType: String,
    @SerializedName("vehicle_id") val vehicleId: String? = null,
    @SerializedName("expiry_date") val expiryDate: String? = null,
    @SerializedName("notes") val notes: String? = null,
    @SerializedName("is_customer_visible") val isCustomerVisible: Boolean = false
)
