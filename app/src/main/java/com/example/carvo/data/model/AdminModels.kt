package com.example.carvo.data.model

import com.google.gson.annotations.SerializedName

/**
 * İşletme Sahibi (ADMIN) Modülü Veri Modelleri.
 * Dosya Sahibi: Nazife Boharalı (feat/admin-panel)
 */
data class AdminModuleHealth(
    val module: String? = null,
    val status: String? = null,
    val vehicleCount: Int? = null
)

data class AdminUploadPhotoRequest(
    val imageBase64: String
)

data class AdminUploadPhotoResponse(
    val url: String = "",
    val filename: String = ""
)

data class AdminConsultantLite(
    val id: String = "",
    @SerializedName("full_name") val fullName: String = "",
    val phone: String? = null,
    val email: String? = null,
    val role: String? = null,
    @SerializedName("branch_id") val branchId: String? = null
)

data class AdminVehicleExpense(
    val id: String = "",
    val category: String = "",
    val amount: Double = 0.0,
    val description: String? = null
)

data class AdminVehicleItem(
    val id: String = "",
    val plate: String = "",
    val vin: String = "",
    val brand: String = "",
    @SerializedName("series_model") val seriesModel: String = "",
    @SerializedName("package_name") val packageName: String? = null,
    val year: Int = 2024,
    val km: Int = 0,
    @SerializedName("fuel_type") val fuelType: String = "Benzin",
    val transmission: String = "Otomatik",
    @SerializedName("body_type") val bodyType: String? = null,
    val price: Double = 0.0,
    @SerializedName("cost_price") val costPrice: Double? = null,
    val status: String = "ACTIVE",
    @SerializedName("damage_status") val damageStatus: String? = null,
    @SerializedName("tramer_amount") val tramerAmount: Double = 0.0,
    @SerializedName("cover_image_url") val coverImageUrl: String? = null,
    @SerializedName("images_json") val imagesJson: String? = null,
    @SerializedName("media_source") val mediaSource: String? = null,
    val city: String? = null,
    val district: String? = null,
    @SerializedName("full_address") val fullAddress: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    @SerializedName("total_expenses") val totalExpenses: Double = 0.0,
    @SerializedName("total_cost") val totalCost: Double = 0.0,
    @SerializedName("estimated_net_profit") val estimatedNetProfit: Double = 0.0,
    @SerializedName("profit_margin_pct") val profitMarginPct: Double = 0.0,
    @SerializedName("days_in_stock") val daysInStock: Int = 1,
    @SerializedName("sold_price") val soldPrice: Double? = null,
    @SerializedName("buyer_name") val buyerName: String? = null,
    val consultant: AdminConsultantLite? = null,
    val expenses: List<AdminVehicleExpense> = emptyList()
)

data class AdminKpiSummary(
    @SerializedName("active_count") val activeCount: Int = 0,
    @SerializedName("active_total_cost") val activeTotalCost: Double = 0.0,
    @SerializedName("active_market_value") val activeMarketValue: Double = 0.0,
    @SerializedName("preparation_count") val preparationCount: Int = 0,
    @SerializedName("pending_approval_count") val pendingApprovalCount: Int = 0,
    @SerializedName("monthly_sold_count") val monthlySoldCount: Int = 0,
    @SerializedName("monthly_turnover") val monthlyTurnover: Double = 0.0,
    @SerializedName("monthly_net_profit") val monthlyNetProfit: Double = 0.0,
    @SerializedName("average_days_to_sell") val averageDaysToSell: Double = 0.0
)

data class AdminVehiclesResponse(
    val vehicles: List<AdminVehicleItem> = emptyList(),
    val total: Int = 0,
    val kpi: AdminKpiSummary? = null,
    val consultants: List<AdminConsultantLite> = emptyList()
)

data class AdminCreateVehicleRequest(
    val plate: String,
    val vin: String? = null,
    val brand: String,
    @SerializedName("series_model") val seriesModel: String,
    val year: Int,
    val km: Int,
    @SerializedName("fuel_type") val fuelType: String,
    val transmission: String,
    val price: Double,
    @SerializedName("cost_price") val costPrice: Double? = null,
    @SerializedName("damage_status") val damageStatus: String = "Hatasız / Boyasız",
    @SerializedName("tramer_amount") val tramerAmount: Double = 0.0,
    val city: String,
    val district: String,
    @SerializedName("full_address") val fullAddress: String,
    val latitude: Double? = null,
    val longitude: Double? = null,
    @SerializedName("media_source") val mediaSource: String = "GALLERY_PICKER",
    @SerializedName("cover_image_url") val coverImageUrl: String? = null,
    val images: List<String> = emptyList()
)

data class AdminCloseSaleRequest(
    @SerializedName("buyer_name") val buyerName: String,
    @SerializedName("buyer_phone") val buyerPhone: String? = null,
    @SerializedName("final_sale_price") val finalSalePrice: Double,
    @SerializedName("payment_method") val paymentMethod: String = "CASH",
    @SerializedName("notary_note") val notaryNote: String? = null
)

data class AdminVehicleRef(
    val id: String = "",
    val brand: String = "",
    @SerializedName("series_model") val seriesModel: String = "",
    val year: Int? = null,
    val plate: String = "",
    val price: Double? = null
)

data class AdminCustomerItem(
    val id: String = "",
    @SerializedName("full_name") val fullName: String = "",
    val phone: String = "",
    val email: String? = null,
    @SerializedName("customer_type") val customerType: String = "BUYER",
    @SerializedName("lead_status") val leadStatus: String = "POTENTIAL",
    @SerializedName("budget_min") val budgetMin: Double? = null,
    @SerializedName("budget_max") val budgetMax: Double? = null,
    val notes: String? = null,
    @SerializedName("is_archived") val isArchived: Boolean = false,
    val consultant: AdminConsultantLite? = null,
    @SerializedName("interested_vehicle") val interestedVehicle: AdminVehicleRef? = null
)

data class AdminCustomersResponse(
    val customers: List<AdminCustomerItem> = emptyList(),
    val total: Int = 0,
    val consultants: List<AdminConsultantLite> = emptyList()
)

data class AdminCreateCustomerRequest(
    @SerializedName("full_name") val fullName: String,
    val phone: String,
    val email: String? = null,
    @SerializedName("customer_type") val customerType: String = "BUYER",
    @SerializedName("budget_min") val budgetMin: Double? = null,
    @SerializedName("budget_max") val budgetMax: Double? = null,
    val notes: String? = null,
    @SerializedName("consultant_id") val consultantId: String? = null
)

data class AdminAppointmentItem(
    val id: String = "",
    @SerializedName("appointment_date") val appointmentDate: String = "",
    @SerializedName("appointment_time") val appointmentTime: String = "",
    val type: String = "TEST_DRIVE",
    val status: String = "SCHEDULED",
    val notes: String? = null,
    val customer: AdminCustomerItem? = null,
    val consultant: AdminConsultantLite? = null,
    val vehicle: AdminVehicleRef? = null
)

data class AdminAppointmentsResponse(
    val appointments: List<AdminAppointmentItem> = emptyList(),
    val total: Int = 0
)

data class AdminContractItem(
    val id: String = "",
    @SerializedName("contract_no") val contractNo: String = "",
    @SerializedName("contract_type") val contractType: String = "SALE",
    @SerializedName("seller_name") val sellerName: String = "Carvo Otomotiv A.Ş.",
    @SerializedName("buyer_name") val buyerName: String = "",
    @SerializedName("total_price") val totalPrice: Double = 0.0,
    @SerializedName("payment_method") val paymentMethod: String = "EFT",
    @SerializedName("delivery_date") val deliveryDate: String = "",
    val status: String = "SIGNED",
    val vehicle: AdminVehicleRef? = null
)

data class AdminArchiveCounts(
    val vehicles: Int = 0,
    val contracts: Int = 0,
    val customers: Int = 0
)

data class AdminArchiveResponse(
    val tab: String = "all",
    val vehicles: List<AdminVehicleItem> = emptyList(),
    val contracts: List<AdminContractItem> = emptyList(),
    val customers: List<AdminCustomerItem> = emptyList(),
    val counts: AdminArchiveCounts = AdminArchiveCounts()
)

data class AdminOwnerSummary(
    @SerializedName("entered_or_approved_vehicles") val enteredOrApprovedVehicles: Int = 0,
    @SerializedName("closed_sales_count") val closedSalesCount: Int = 0,
    @SerializedName("closed_sales_revenue") val closedSalesRevenue: Double = 0.0
)

data class AdminExecutiveSummary(
    @SerializedName("total_vehicles") val totalVehicles: Int = 0,
    @SerializedName(value = "active_vehicles", alternate = ["active_vehicles_count"]) val activeVehicles: Int = 0,
    @SerializedName("reserved_vehicles") val reservedVehicles: Int = 0,
    @SerializedName("preparation_vehicles") val preparationVehicles: Int = 0,
    @SerializedName("pending_approval_vehicles") val pendingApprovalVehicles: Int = 0,
    @SerializedName("sold_vehicles") val soldVehicles: Int = 0,
    @SerializedName("total_customers") val totalCustomers: Int = 0,
    @SerializedName("total_appointments") val totalAppointments: Int = 0,
    @SerializedName("total_revenue") val totalRevenue: Double = 0.0,
    @SerializedName("total_cost") val totalCost: Double = 0.0,
    @SerializedName("total_expenses") val totalExpenses: Double = 0.0,
    @SerializedName("total_net_profit") val totalNetProfit: Double = 0.0,
    @SerializedName("profit_margin_pct") val profitMarginPct: Double = 0.0,
    @SerializedName("average_days_to_sell") val averageDaysToSell: Double = 0.0,
    @SerializedName("stock_turnover_rate") val stockTurnoverRate: Double = 0.0
)

data class AdminConsultantPerf(
    @SerializedName("consultant_id") val consultantId: String = "",
    @SerializedName("full_name") val fullName: String = "",
    val email: String? = null,
    val phone: String? = null,
    @SerializedName("branch_id") val branchId: String? = null,
    @SerializedName("customer_count") val customerCount: Int = 0,
    @SerializedName("appointment_count") val appointmentCount: Int = 0,
    @SerializedName("entered_vehicles_count") val enteredVehiclesCount: Int = 0,
    @SerializedName(value = "active_vehicles", alternate = ["active_vehicles_count"]) val activeVehicles: Int = 0,
    @SerializedName("pending_approval") val pendingApproval: Int = 0,
    @SerializedName("sold_count") val soldCount: Int = 0,
    @SerializedName("total_revenue") val totalRevenue: Double = 0.0,
    @SerializedName("net_profit") val netProfit: Double = 0.0,
    @SerializedName("commission_amount") val commissionAmount: Double = 0.0,
    @SerializedName("commission_status") val commissionStatus: String = "Beklemede"
)

data class AdminConsultantReportsResponse(
    val consultants: List<AdminConsultantPerf> = emptyList(),
    val total: Int = 0
)

data class AdminExecutiveReportResponse(
    @SerializedName("company_name") val companyName: String = "Carvo",
    @SerializedName("owner_summary") val ownerSummary: AdminOwnerSummary = AdminOwnerSummary(),
    val summary: AdminExecutiveSummary = AdminExecutiveSummary(),
    val kpi: AdminKpiSummary? = null,
    @SerializedName("consultant_performance") val consultantPerformance: List<AdminConsultantPerf> = emptyList()
)

data class AdminNotificationItem(
    val id: String = "",
    val title: String = "",
    val message: String = "",
    val category: String = "INFO",
    @SerializedName("target_route") val targetRoute: String? = null,
    @SerializedName("related_id") val relatedId: String? = null,
    @SerializedName("is_read") val isRead: Boolean = false,
    @SerializedName("created_at") val createdAt: String? = null
)

data class AdminPendingApprovalItem(
    @SerializedName("vehicle_id") val vehicleId: String = "",
    val title: String = "",
    val price: Double = 0.0,
    @SerializedName("consultant_name") val consultantName: String = ""
)

data class AdminNotificationsResponse(
    val notifications: List<AdminNotificationItem> = emptyList(),
    @SerializedName("unread_count") val unreadCount: Int = 0,
    @SerializedName("pending_approvals") val pendingApprovals: List<AdminPendingApprovalItem> = emptyList()
)

data class AdminUserItem(
    val id: String = "",
    @SerializedName("full_name") val fullName: String = "",
    val email: String = "",
    val phone: String? = null,
    val role: String = "CONSULTANT",
    @SerializedName("branch_id") val branchId: String? = null,
    @SerializedName("is_active") val isActive: Boolean = true
)

data class AdminUsersResponse(
    val users: List<AdminUserItem> = emptyList(),
    val total: Int = 0
)

data class AdminUserWriteRequest(
    @SerializedName("full_name") val fullName: String,
    val email: String,
    val phone: String? = null,
    val password: String? = null,
    val role: String = "CONSULTANT",
    @SerializedName("branch_id") val branchId: String? = null
)
