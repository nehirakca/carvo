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
    @SerializedName("traction") val traction: String? = null,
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
    @SerializedName("traction") val traction: String? = null,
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
    @SerializedName("location_lng") val locationLng: Double? = null,
    @SerializedName("tour_360_exterior_url") val tour360ExteriorUrl: String? = null,
    @SerializedName("tour_360_interior_url") val tour360InteriorUrl: String? = null
)

data class UpdateConsultantVehicleRequest(
    @SerializedName("plate") val plate: String? = null,
    @SerializedName("brand") val brand: String? = null,
    @SerializedName("series_model") val seriesModel: String? = null,
    @SerializedName("year") val year: Int? = null,
    @SerializedName("km") val km: Int? = null,
    @SerializedName("price") val price: Double? = null,
    @SerializedName("fuel_type") val fuelType: String? = null,
    @SerializedName("transmission") val transmission: String? = null,
    @SerializedName("body_type") val bodyType: String? = null,
    @SerializedName("color") val color: String? = null,
    @SerializedName("engine_power_hp") val enginePowerHp: Int? = null,
    @SerializedName("engine_capacity_cc") val engineCapacityCc: Int? = null,
    @SerializedName("traction") val traction: String? = null,
    @SerializedName("damage_status") val damageStatus: String? = null,
    @SerializedName("expertise_json") val expertiseJson: String? = null,
    @SerializedName("engine_mechanic_status") val engineMechanicStatus: String? = null,
    @SerializedName("tramer_amount") val tramerAmount: Double? = null,
    @SerializedName("inspection_valid_until") val inspectionValidUntil: String? = null,
    @SerializedName("mechanic_notes") val mechanicNotes: String? = null,
    @SerializedName("location_city") val locationCity: String? = null,
    @SerializedName("location_district") val locationDistrict: String? = null,
    @SerializedName("location_address") val locationAddress: String? = null,
    @SerializedName("status") val status: String? = null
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

// --- %100 VERİTABANI KAYNAKLI CANLI SATIŞ & PİYASA ANALİZİ MODELLERİ ---

data class LiveSalesBranchOption(
    @SerializedName("code") val code: String,
    @SerializedName("label") val label: String
)

data class LiveSalesMonthOption(
    @SerializedName("key") val key: String,
    @SerializedName("label") val label: String
)

data class LiveSalesTrendPoint(
    @SerializedName("month_key") val monthKey: String = "",
    @SerializedName("month") val month: String = "",
    @SerializedName("month_long") val monthLong: String = "",
    @SerializedName("sales_count") val salesCount: Int = 0,
    @SerializedName("revenue") val revenue: Double = 0.0,
    @SerializedName("net_profit") val netProfit: Double = 0.0,
    @SerializedName("bar_count_ratio") val barCountRatio: Float = 0f,
    @SerializedName("bar_revenue_ratio") val barRevenueRatio: Float = 0f
)

data class LiveSalesAnalyticsResponse(
    @SerializedName("selected_branch") val selectedBranch: String = "ALL",
    @SerializedName("selected_branch_label") val selectedBranchLabel: String = "Tüm Şubeler",
    @SerializedName("selected_month") val selectedMonth: String = "ALL",
    @SerializedName("selected_month_label") val selectedMonthLabel: String = "Tüm Dönemler",
    @SerializedName("available_branches") val availableBranches: List<LiveSalesBranchOption> = emptyList(),
    @SerializedName("available_months") val availableMonths: List<LiveSalesMonthOption> = emptyList(),
    @SerializedName("total_sales_count") val totalSalesCount: Int = 0,
    @SerializedName("total_revenue") val totalRevenue: Double = 0.0,
    @SerializedName("total_net_profit") val totalNetProfit: Double = 0.0,
    @SerializedName("avg_days_to_sell") val avgDaysToSell: Double = 0.0,
    @SerializedName("profit_margin_pct") val profitMarginPct: Double = 0.0,
    @SerializedName("growth_label") val growthLabel: String = "",
    @SerializedName("growth_positive") val growthPositive: Boolean = true,
    @SerializedName("peak_label") val peakLabel: String = "",
    @SerializedName("monthly_trend") val monthlyTrend: List<LiveSalesTrendPoint> = emptyList(),
    @SerializedName("top_brands") val topBrands: List<BrandSalesStat> = emptyList(),
    @SerializedName("ai_note") val aiNote: String = ""
)

data class LiveMarketModelOption(
    @SerializedName("key") val key: String,
    @SerializedName("label") val label: String,
    @SerializedName("count") val count: Int = 0
)

data class LiveMarketTrendPoint(
    @SerializedName("label") val label: String = "",
    @SerializedName("avg_price") val avgPrice: Double = 0.0,
    @SerializedName("count") val count: Int = 0,
    @SerializedName("normalized") val normalized: Float = 0.5f
)

data class LiveMarketAnalyticsResponse(
    @SerializedName("selected_model_key") val selectedModelKey: String = "ALL",
    @SerializedName("selected_model_label") val selectedModelLabel: String = "Tüm Portföy",
    @SerializedName("selected_region") val selectedRegion: String = "Tüm Türkiye",
    @SerializedName("period_months") val periodMonths: Int = 6,
    @SerializedName("period_label") val periodLabel: String = "Son 6 Ay",
    @SerializedName("chart_mode") val chartMode: String = "MONTHLY",
    @SerializedName("chart_title") val chartTitle: String = "Fiyat Değişim Trendi",
    @SerializedName("vehicle_count") val vehicleCount: Int = 0,
    @SerializedName("price_min") val priceMin: Double = 0.0,
    @SerializedName("price_avg") val priceAvg: Double = 0.0,
    @SerializedName("price_max") val priceMax: Double = 0.0,
    @SerializedName("trend_pct_label") val trendPctLabel: String = "%0,0",
    @SerializedName("trend_positive") val trendPositive: Boolean = true,
    @SerializedName("avg_sale_days") val avgSaleDays: Int = 0,
    @SerializedName("demand_score") val demandScore: Double = 0.0,
    @SerializedName("demand_label") val demandLabel: String = "Veri Yok",
    @SerializedName("price_trend") val priceTrend: List<LiveMarketTrendPoint> = emptyList(),
    @SerializedName("available_models") val availableModels: List<LiveMarketModelOption> = emptyList(),
    @SerializedName("available_regions") val availableRegions: List<String> = emptyList(),
    @SerializedName("ai_note") val aiNote: String = ""
)

data class UploadedVideoResponse(
    @SerializedName("url") val url: String,
    @SerializedName("tour_type") val tourType: String = "EXTERIOR",
    @SerializedName("size_bytes") val sizeBytes: Long = 0L
)

data class VehicleTours360Response(
    @SerializedName("vehicle_id") val vehicleId: String = "",
    @SerializedName("exterior_video_url") val exteriorVideoUrl: String? = null,
    @SerializedName("interior_video_url") val interiorVideoUrl: String? = null
)
