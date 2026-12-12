package com.example.carvo.data.model

import com.google.gson.annotations.SerializedName

/**
 * Satış Danışmanı (CONSULTANT) Modülü Veri Modelleri.
 * Dosya Sahibi: Nehir Akca (feat/consultant-panel)
 */
data class ConsultantModuleHealth(
    @SerializedName("module") val module: String? = null,
    @SerializedName("status") val status: String? = null,
    @SerializedName("consultantId") val consultantId: String? = null,
    @SerializedName("myVehicles") val myVehicles: Int? = null
)

data class ConsultantVehicle(
    @SerializedName("id") val id: String,
    @SerializedName("plate") val plate: String,
    @SerializedName("vin") val vin: String? = null,
    @SerializedName("brand") val brand: String,
    @SerializedName("series_model") val seriesModel: String,
    @SerializedName("package_name") val packageName: String? = null,
    @SerializedName("year") val year: Int,
    @SerializedName("km") val km: Int,
    @SerializedName("fuel_type") val fuelType: String,
    @SerializedName("transmission") val transmission: String,
    @SerializedName("body_type") val bodyType: String? = null,
    @SerializedName("color") val color: String? = null,
    @SerializedName("engine_power_hp") val enginePowerHp: Int? = null,
    @SerializedName("engine_capacity_cc") val engineCapacityCc: Int? = null,
    @SerializedName("price") val price: Double,
    @SerializedName("status") val status: String, // PENDING_APPROVAL, ACTIVE, RESERVED, PREPARATION, SOLD, ARCHIVED
    @SerializedName("acquisition_type") val acquisitionType: String? = null,
    @SerializedName("damage_status") val damageStatus: String? = null,
    @SerializedName("engine_mechanic_status") val engineMechanicStatus: String? = null,
    @SerializedName("tramer_amount") val tramerAmount: Double = 0.0,
    @SerializedName("inspection_valid_until") val inspectionValidUntil: String? = null,
    @SerializedName("cover_image_url") val coverImageUrl: String? = null,
    @SerializedName("images_json") val imagesJson: String? = null,
    @SerializedName("media_source") val mediaSource: String? = null, // CAMERA_LIVE | GALLERY_PICKER
    @SerializedName("city") val city: String? = null,
    @SerializedName("district") val district: String? = null,
    @SerializedName("full_address") val fullAddress: String? = null,
    @SerializedName("location_city") val locationCity: String? = null,
    @SerializedName("location_district") val locationDistrict: String? = null,
    @SerializedName("city_district") val cityDistrict: String? = null,
    @SerializedName("location_address") val locationAddress: String? = null,
    @SerializedName("latitude") val latitude: Double? = null,
    @SerializedName("longitude") val longitude: Double? = null,
    @SerializedName("location_lat") val locationLat: Double? = null,
    @SerializedName("location_lng") val locationLng: Double? = null,
    @SerializedName("days_in_stock") val daysInStock: Int? = null,
    @SerializedName("deposit_amount") val depositAmount: Double? = null,
    @SerializedName("deposit_note") val depositNote: String? = null,
    @SerializedName("sold_price") val soldPrice: Double? = null,
    @SerializedName("sold_at") val soldAt: String? = null,
    @SerializedName("buyer_name") val buyerName: String? = null,
    @SerializedName("notary_note") val notaryNote: String? = null,
    @SerializedName("consultant_id") val consultantId: String? = null,
    @SerializedName("created_at") val createdAt: String? = null,
    @SerializedName("consultant") val consultant: UserSummary? = null
) {
    val resolvedCity: String
        get() = locationCity?.takeIf { it.isNotBlank() } ?: city?.takeIf { it.isNotBlank() } ?: "İstanbul"

    val resolvedDistrict: String
        get() = locationDistrict?.takeIf { it.isNotBlank() } ?: district?.takeIf { it.isNotBlank() } ?: "Merkez"

    val resolvedAddress: String
        get() = locationAddress?.takeIf { it.isNotBlank() }
            ?: fullAddress?.takeIf { it.isNotBlank() }
            ?: "$resolvedDistrict, $resolvedCity"

    val resolvedLat: Double?
        get() = latitude ?: locationLat

    val resolvedLng: Double?
        get() = longitude ?: locationLng
}

data class ConsultantCreateVehicleRequest(
    @SerializedName("plate") val plate: String,
    @SerializedName("vin") val vin: String? = null,
    @SerializedName("brand") val brand: String,
    @SerializedName("series_model") val seriesModel: String,
    @SerializedName("year") val year: Int,
    @SerializedName("km") val km: Int,
    @SerializedName("fuel_type") val fuelType: String,
    @SerializedName("transmission") val transmission: String,
    @SerializedName("body_type") val bodyType: String? = null,
    @SerializedName("color") val color: String? = null,
    @SerializedName("engine_power_hp") val enginePowerHp: Int? = null,
    @SerializedName("engine_capacity_cc") val engineCapacityCc: Int? = null,
    @SerializedName("price") val price: Double,
    @SerializedName("acquisition_type") val acquisitionType: String? = "OWN",
    @SerializedName("damage_status") val damageStatus: String? = "Hatasız / Boyasız",
    @SerializedName("expertise_json") val expertiseJson: String? = null,
    @SerializedName("engine_mechanic_status") val engineMechanicStatus: String? = "Kusursuz (%95+)",
    @SerializedName("mechanic_notes") val mechanicNotes: String? = null,
    @SerializedName("tramer_amount") val tramerAmount: Double = 0.0,
    @SerializedName("inspection_valid_until") val inspectionValidUntil: String? = null,
    @SerializedName("cover_image_url") val coverImageUrl: String? = null,
    @SerializedName("images_json") val imagesJson: String? = null,
    @SerializedName("media_source") val mediaSource: String? = null, // CAMERA_LIVE | GALLERY_PICKER
    @SerializedName("city") val city: String? = null,
    @SerializedName("district") val district: String? = null,
    @SerializedName("full_address") val fullAddress: String? = null,
    @SerializedName("location_city") val locationCity: String? = null,
    @SerializedName("location_district") val locationDistrict: String? = null,
    @SerializedName("city_district") val cityDistrict: String? = null,
    @SerializedName("location_address") val locationAddress: String? = null,
    @SerializedName("latitude") val latitude: Double? = null,
    @SerializedName("longitude") val longitude: Double? = null,
    @SerializedName("location_lat") val locationLat: Double? = null,
    @SerializedName("location_lng") val locationLng: Double? = null
)

data class UpdateConsultantCustomerRequest(
    @SerializedName("lead_status") val leadStatus: String? = null,
    @SerializedName("customer_type") val customerType: String? = null,
    @SerializedName("notes") val notes: String? = null,
    @SerializedName("is_archived") val isArchived: Boolean? = null
)

data class UpdateConsultantAppointmentRequest(
    @SerializedName("status") val status: String? = null,
    @SerializedName("notes") val notes: String? = null
)

data class ConsultantArchiveCounts(
    @SerializedName("vehicles") val vehicles: Int = 0,
    @SerializedName("contracts") val contracts: Int = 0,
    @SerializedName("customers") val customers: Int = 0
)

data class ConsultantArchiveResponse(
    @SerializedName("tab") val tab: String = "vehicles",
    @SerializedName("counts") val counts: ConsultantArchiveCounts = ConsultantArchiveCounts(),
    @SerializedName("vehicles") val vehicles: List<ConsultantVehicle> = emptyList(),
    @SerializedName("contracts") val contracts: List<Contract> = emptyList(),
    @SerializedName("customers") val customers: List<Customer> = emptyList()
)

data class CommissionBreakdownItem(
    @SerializedName("vehicle_id") val vehicleId: String,
    @SerializedName("plate") val plate: String,
    @SerializedName("vehicle_title") val vehicleTitle: String,
    @SerializedName("year") val year: Int,
    @SerializedName("sold_at") val soldAt: String? = null,
    @SerializedName("sale_price") val salePrice: Double = 0.0,
    @SerializedName("commission_rate_pct") val commissionRatePct: Double = 1.5,
    @SerializedName("commission_amount") val commissionAmount: Double = 0.0
)

data class ConsultantPerformanceReport(
    @SerializedName("consultant_id") val consultantId: String = "",
    @SerializedName("consultant_name") val consultantName: String = "",
    @SerializedName("monthly_sales_target") val monthlySalesTarget: Int = 5,
    @SerializedName("monthly_sold_count") val monthlySoldCount: Int = 0,
    @SerializedName("total_sold_count") val totalSoldCount: Int = 0,
    @SerializedName("target_achievement_pct") val targetAchievementPct: Int = 0,
    @SerializedName("acquired_vehicles_count") val acquiredVehiclesCount: Int = 0,
    @SerializedName("active_vehicles_count") val activeVehiclesCount: Int = 0,
    @SerializedName("reserved_vehicles_count") val reservedVehiclesCount: Int = 0,
    @SerializedName("pending_approval_count") val pendingApprovalCount: Int = 0,
    @SerializedName("turnover_contribution") val turnoverContribution: Double = 0.0,
    @SerializedName("monthly_turnover_contribution") val monthlyTurnoverContribution: Double = 0.0,
    @SerializedName("commission_rate_pct") val commissionRatePct: Double = 1.5,
    @SerializedName("sales_commission_earned") val salesCommissionEarned: Double = 0.0,
    @SerializedName("acquisition_bonus_earned") val acquisitionBonusEarned: Double = 0.0,
    @SerializedName("total_commission_earned") val totalCommissionEarned: Double = 0.0,
    @SerializedName("total_customers_count") val totalCustomersCount: Int = 0,
    @SerializedName("total_contracts_count") val totalContractsCount: Int = 0,
    @SerializedName("completed_appointments_count") val completedAppointmentsCount: Int = 0,
    @SerializedName("upcoming_appointments_count") val upcomingAppointmentsCount: Int = 0,
    @SerializedName("commission_breakdown") val commissionBreakdown: List<CommissionBreakdownItem> = emptyList()
)

data class ConsultantNotification(
    @SerializedName("id") val id: String,
    @SerializedName("target_role") val targetRole: String? = null,
    @SerializedName("user_id") val userId: String? = null,
    @SerializedName("title") val title: String,
    @SerializedName("message") val message: String,
    @SerializedName("category") val category: String = "INFO",
    @SerializedName("target_route") val targetRoute: String? = null,
    @SerializedName("related_id") val relatedId: String? = null,
    @SerializedName("is_read") val isRead: Boolean = false,
    @SerializedName("created_at") val createdAt: String? = null
)
