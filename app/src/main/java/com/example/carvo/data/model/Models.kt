package com.example.carvo.data.model

import com.google.gson.annotations.SerializedName

// 1. Genel Standard API Response
data class ApiResponse<T>(
    @SerializedName("success") val success: Boolean,
    @SerializedName("message") val message: String?,
    @SerializedName("data") val data: T?
)

data class HealthResponse(
    @SerializedName("status") val status: String?,
    @SerializedName("database") val database: String?,
    @SerializedName("version") val version: String?,
    @SerializedName("uptime") val uptime: Double?
)

// 2. Auth & Kullanıcı Modelleri
data class User(
    @SerializedName("id") val id: String,
    @SerializedName("full_name") val fullName: String,
    @SerializedName("email") val email: String,
    @SerializedName("phone") val phone: String?,
    @SerializedName("role") val role: String, // ADMIN, CONSULTANT, CUSTOMER
    @SerializedName("branch_id") val branchId: String?,
    @SerializedName("avatar_url") val avatarUrl: String?,
    @SerializedName("created_at") val createdAt: String?
)

data class UserSummary(
    @SerializedName("id") val id: String,
    @SerializedName("full_name") val fullName: String,
    @SerializedName("phone") val phone: String?
)

data class LoginRequest(
    @SerializedName("email") val email: String,
    @SerializedName("password") val password: String
)

data class RegisterRequest(
    @SerializedName("full_name") val fullName: String,
    @SerializedName("email") val email: String,
    @SerializedName("password") val password: String,
    @SerializedName("phone") val phone: String?,
    @SerializedName("role") val role: String?,
    @SerializedName("branch_id") val branchId: String?
)

data class LoginResponse(
    @SerializedName("token") val token: String,
    @SerializedName("user") val user: User
)

data class UpdateProfileRequest(
    @SerializedName("full_name") val fullName: String? = null,
    @SerializedName("email") val email: String? = null,
    @SerializedName("phone") val phone: String? = null,
    @SerializedName("avatar_base64") val avatarBase64: String? = null,
    @SerializedName("remove_avatar") val removeAvatar: Boolean? = null
)

// 3. Araç Portföy, Masraf & Satış Kapatma Modelleri
data class VehicleExpense(
    @SerializedName("id") val id: String = "",
    @SerializedName("vehicle_id") val vehicleId: String = "",
    @SerializedName("category") val category: String,
    @SerializedName("amount") val amount: Double,
    @SerializedName("description") val description: String? = null,
    @SerializedName("created_at") val createdAt: String? = null
)

data class CreateExpenseRequest(
    @SerializedName("category") val category: String,
    @SerializedName("amount") val amount: Double,
    @SerializedName("description") val description: String? = null
)

data class UpdatePriceRequest(
    @SerializedName("price") val price: Double,
    @SerializedName("status") val status: String? = null
)

data class UpdateVehicleStatusRequest(
    @SerializedName("status") val status: String,
    @SerializedName("deposit_amount") val depositAmount: Double? = null,
    @SerializedName("deposit_note") val depositNote: String? = null
)

data class TradeInVehicleInput(
    @SerializedName("plate") val plate: String,
    @SerializedName("brand") val brand: String,
    @SerializedName("series_model") val seriesModel: String,
    @SerializedName("year") val year: Int,
    @SerializedName("km") val km: Int,
    @SerializedName("cost_price") val costPrice: Double,
    @SerializedName("fuel_type") val fuelType: String = "Benzin",
    @SerializedName("transmission") val transmission: String = "Otomatik"
)

data class CloseSaleRequest(
    @SerializedName("sold_price") val soldPrice: Double,
    @SerializedName("buyer_name") val buyerName: String,
    @SerializedName("buyer_phone") val buyerPhone: String?,
    @SerializedName("payment_method") val paymentMethod: String,
    @SerializedName("remaining_balance") val remainingBalance: Double? = 0.0,
    @SerializedName("sold_at") val soldAt: String? = null,
    @SerializedName("notary_note") val notaryNote: String? = null,
    @SerializedName("trade_in_vehicle") val tradeInVehicle: TradeInVehicleInput? = null
)

data class PortfolioKpi(
    @SerializedName("active_count") val activeCount: Int = 0,
    @SerializedName("active_total_cost") val activeTotalCost: Double = 0.0,
    @SerializedName("active_market_value") val activeMarketValue: Double = 0.0,
    @SerializedName("preparation_count") val preparationCount: Int = 0,
    @SerializedName("preparation_total_expense") val preparationTotalExpense: Double = 0.0,
    @SerializedName("pending_approval_count") val pendingApprovalCount: Int = 0,
    @SerializedName("monthly_sold_count") val monthlySoldCount: Int = 0,
    @SerializedName("monthly_turnover") val monthlyTurnover: Double = 0.0,
    @SerializedName("monthly_net_profit") val monthlyNetProfit: Double = 0.0,
    @SerializedName("average_days_to_sell") val averageDaysToSell: Double = 0.0
)

data class UploadPhotoRequest(
    @SerializedName("image_base64") val imageBase64: String,
    @SerializedName("filename") val filename: String? = null
)

data class UploadPhotoResponse(
    @SerializedName("url") val url: String
)

data class Vehicle(
    @SerializedName("id") val id: String,
    @SerializedName("plate") val plate: String,
    @SerializedName("vin") val vin: String,
    @SerializedName("brand") val brand: String,
    @SerializedName("series_model") val seriesModel: String,
    @SerializedName("year") val year: Int,
    @SerializedName("km") val km: Int,
    @SerializedName("fuel_type") val fuelType: String,
    @SerializedName("transmission") val transmission: String,
    @SerializedName("body_type") val bodyType: String?,
    @SerializedName("color") val color: String?,
    @SerializedName("engine_power_hp") val enginePowerHp: Int? = null,
    @SerializedName("engine_capacity_cc") val engineCapacityCc: Int? = null,
    @SerializedName("traction") val traction: String? = null,
    @SerializedName("price") val price: Double,
    @SerializedName("cost_price") val costPrice: Double? = null,
    @SerializedName("total_expenses") val totalExpenses: Double? = null,
    @SerializedName("total_cost") val totalCost: Double? = null,
    @SerializedName("estimated_net_profit") val estimatedNetProfit: Double? = null,
    @SerializedName("profit_margin_pct") val profitMarginPct: Double? = null,
    @SerializedName("days_in_stock") val daysInStock: Int? = null,
    @SerializedName("status") val status: String, // DRAFT, PENDING_APPROVAL, PREPARATION, ACTIVE, RESERVED, SOLD, ARCHIVED
    @SerializedName("acquisition_type") val acquisitionType: String?, // OWN, CONSIGNMENT, TRADE_IN
    @SerializedName("damage_status") val damageStatus: String?,
    @SerializedName("expertise_json") val expertiseJson: String? = null,
    @SerializedName("engine_mechanic_status") val engineMechanicStatus: String? = null,
    @SerializedName("mechanic_notes") val mechanicNotes: String? = null,
    @SerializedName("tramer_amount") val tramerAmount: Double,
    @SerializedName("inspection_valid_until") val inspectionValidUntil: String?,
    @SerializedName("cover_image_url") val coverImageUrl: String?,
    @SerializedName("images_json") val imagesJson: String?,
    @SerializedName("location_city") val locationCity: String? = null,
    @SerializedName("location_district") val locationDistrict: String? = null,
    @SerializedName("city_district") val cityDistrict: String? = null,
    @SerializedName("location_address") val locationAddress: String? = null,
    @SerializedName("latitude") val latitude: Double? = null,
    @SerializedName("longitude") val longitude: Double? = null,
    @SerializedName("location_lat") val locationLat: Double? = null,
    @SerializedName("location_lng") val locationLng: Double? = null,
    @SerializedName("stock_entry_date") val stockEntryDate: String? = null,
    @SerializedName("deposit_amount") val depositAmount: Double? = null,
    @SerializedName("deposit_note") val depositNote: String? = null,
    @SerializedName("sold_price") val soldPrice: Double? = null,
    @SerializedName("sold_at") val soldAt: String? = null,
    @SerializedName("buyer_name") val buyerName: String? = null,
    @SerializedName("buyer_phone") val buyerPhone: String? = null,
    @SerializedName("payment_method") val paymentMethod: String? = null,
    @SerializedName("remaining_balance") val remainingBalance: Double? = null,
    @SerializedName("notary_note") val notaryNote: String? = null,
    @SerializedName("trade_in_vehicle_id") val tradeInVehicleId: String? = null,
    @SerializedName("consultant_id") val consultantId: String?,
    @SerializedName("approved_by") val approvedBy: String?,
    @SerializedName("created_at") val createdAt: String?,
    @SerializedName("expenses") val expenses: List<VehicleExpense>? = null,
    @SerializedName("sale") val sale: VehicleSale? = null,
    @SerializedName("consultant") val consultant: UserSummary? = null,
    @SerializedName("approver") val approver: UserSummary? = null
) {
    val resolvedLatitude: Double?
        get() = latitude?.takeIf { it != 0.0 } ?: locationLat?.takeIf { it != 0.0 }

    val resolvedLongitude: Double?
        get() = longitude?.takeIf { it != 0.0 } ?: locationLng?.takeIf { it != 0.0 }
}

data class VehicleSale(
    @SerializedName("id") val id: String = "",
    @SerializedName("vehicle_id") val vehicleId: String = "",
    @SerializedName("buyer_name") val buyerName: String = "",
    @SerializedName("buyer_phone") val buyerPhone: String? = null,
    @SerializedName("final_sale_price") val finalSalePrice: Double = 0.0,
    @SerializedName("total_cost_snapshot") val totalCostSnapshot: Double = 0.0,
    @SerializedName("net_profit") val netProfit: Double = 0.0,
    @SerializedName("payment_method") val paymentMethod: String = "CASH",
    @SerializedName("remaining_balance") val remainingBalance: Double = 0.0,
    @SerializedName("trade_in_vehicle_id") val tradeInVehicleId: String? = null,
    @SerializedName("sale_date") val saleDate: String? = null,
    @SerializedName("days_in_stock") val daysInStock: Int = 1,
    @SerializedName("notary_note") val notaryNote: String? = null
)

data class PortfolioResponse(
    @SerializedName("kpi") val kpi: PortfolioKpi? = null,
    @SerializedName("vehicles") val vehicles: List<Vehicle> = emptyList()
)

data class ReportSummary(
    @SerializedName("role") val role: String = "CUSTOMER",
    @SerializedName("active_vehicles") val activeVehicles: Int = 0,
    @SerializedName("active_market_value") val activeMarketValue: Double = 0.0,
    @SerializedName("preparation_vehicles") val preparationVehicles: Int = 0,
    @SerializedName("pending_approvals") val pendingApprovals: Int = 0,
    @SerializedName("sold_this_month") val soldThisMonth: Int = 0,
    @SerializedName("monthly_turnover") val monthlyTurnover: Double = 0.0,
    @SerializedName("monthly_net_profit") val monthlyNetProfit: Double = 0.0,
    @SerializedName("pending_appointments") val pendingAppointments: Int = 0,
    @SerializedName("total_contracts") val totalContracts: Int = 0,
    @SerializedName("total_customers") val totalCustomers: Int = 0,
    @SerializedName("total_appointments") val totalAppointments: Int = 0,
    @SerializedName("my_appointments") val myAppointments: Int = 0,
    @SerializedName("confirmed_appointments") val confirmedAppointments: Int = 0,
    @SerializedName("favorites_count") val favoritesCount: Int = 0,
    @SerializedName("active_showroom_count") val activeShowroomCount: Int = 0,
    @SerializedName("average_days_to_sell") val averageDaysToSell: Double = 0.0
)

data class VehicleSummary(
    @SerializedName("id") val id: String,
    @SerializedName("brand") val brand: String,
    @SerializedName("series_model") val seriesModel: String,
    @SerializedName("plate") val plate: String,
    @SerializedName("price") val price: Double?,
    @SerializedName("cover_image_url") val coverImageUrl: String?
)

data class CreateVehicleRequest(
    @SerializedName("plate") val plate: String,
    @SerializedName("vin") val vin: String,
    @SerializedName("brand") val brand: String,
    @SerializedName("series_model") val seriesModel: String,
    @SerializedName("year") val year: Int,
    @SerializedName("km") val km: Int,
    @SerializedName("fuel_type") val fuelType: String,
    @SerializedName("transmission") val transmission: String,
    @SerializedName("body_type") val bodyType: String?,
    @SerializedName("color") val color: String?,
    @SerializedName("engine_power_hp") val enginePowerHp: Int? = null,
    @SerializedName("engine_capacity_cc") val engineCapacityCc: Int? = null,
    @SerializedName("traction") val traction: String? = null,
    @SerializedName("price") val price: Double,
    @SerializedName("cost_price") val costPrice: Double?,
    @SerializedName("status") val status: String? = null,
    @SerializedName("acquisition_type") val acquisitionType: String?,
    @SerializedName("damage_status") val damageStatus: String?,
    @SerializedName("expertise_json") val expertiseJson: String? = null,
    @SerializedName("engine_mechanic_status") val engineMechanicStatus: String? = null,
    @SerializedName("mechanic_notes") val mechanicNotes: String? = null,
    @SerializedName("tramer_amount") val tramerAmount: Double?,
    @SerializedName("inspection_valid_until") val inspectionValidUntil: String?,
    @SerializedName("cover_image_url") val coverImageUrl: String?,
    @SerializedName("images_json") val imagesJson: String?,
    @SerializedName("location_city") val locationCity: String? = null,
    @SerializedName("location_district") val locationDistrict: String? = null,
    @SerializedName("city_district") val cityDistrict: String? = null,
    @SerializedName("location_address") val locationAddress: String? = null,
    @SerializedName("location_lat") val locationLat: Double? = null,
    @SerializedName("location_lng") val locationLng: Double? = null,
    @SerializedName("latitude") val latitude: Double? = locationLat,
    @SerializedName("longitude") val longitude: Double? = locationLng,
    @SerializedName("initial_expenses") val initialExpenses: List<CreateExpenseRequest>? = null
)

// 4. Plaka / Şasi Sorgulama Modelleri
data class VehicleLookupResult(
    @SerializedName("query_timestamp") val queryTimestamp: String,
    @SerializedName("report_no") val reportNo: String,
    @SerializedName("plate") val plate: String,
    @SerializedName("vin") val vin: String,
    @SerializedName("brand") val brand: String,
    @SerializedName("series_model") val seriesModel: String,
    @SerializedName("year") val year: Int,
    @SerializedName("color") val color: String?,
    @SerializedName("fuel_type") val fuelType: String?,
    @SerializedName("transmission") val transmission: String?,
    @SerializedName("engine_capacity") val engineCapacity: String?,
    @SerializedName("engine_power") val enginePower: String?,
    @SerializedName("chassis_status") val chassisStatus: String?,
    @SerializedName("damage_status") val damageStatus: String?,
    @SerializedName("tramer_count") val tramerCount: Int,
    @SerializedName("tramer_total_amount") val tramerTotalAmount: Double,
    @SerializedName("degisen_parcalar") val degisenParcalar: List<String>?,
    @SerializedName("boyali_parcalar") val boyaliParcalar: List<String>?,
    @SerializedName("last_inspection_date") val lastInspectionDate: String?,
    @SerializedName("last_inspection_km") val lastInspectionKm: String?,
    @SerializedName("inspection_valid_until") val inspectionValidUntil: String?,
    @SerializedName("inspection_status") val inspectionStatus: String?,
    @SerializedName("sigorta_durumu") val sigortaDurumu: String?,
    @SerializedName("kasko_durumu") val kaskoDurumu: String?,
    @SerializedName("calinti_haciz_durumu") val calintiHacizDurumu: String?,
    @SerializedName("legal_restrictions") val legalRestrictions: String?
)

// 5. Müşteri CRM Modelleri
data class Customer(
    @SerializedName("id") val id: String,
    @SerializedName("full_name") val fullName: String,
    @SerializedName("tc_tax_no") val tcTaxNo: String?,
    @SerializedName("phone") val phone: String,
    @SerializedName("email") val email: String?,
    @SerializedName("customer_type") val customerType: String,
    @SerializedName("lead_status") val leadStatus: String,
    @SerializedName("interested_vehicle_id") val interestedVehicleId: String?,
    @SerializedName("budget_min") val budgetMin: Double?,
    @SerializedName("budget_max") val budgetMax: Double?,
    @SerializedName("notes") val notes: String?,
    @SerializedName("consultant_id") val consultantId: String?,
    @SerializedName("is_archived") val isArchived: Boolean,
    @SerializedName("last_contact_at") val lastContactAt: String?,
    @SerializedName("interested_vehicle") val interestedVehicle: VehicleSummary?,
    @SerializedName("consultant") val consultant: UserSummary?
)

data class CustomerSummary(
    @SerializedName("id") val id: String,
    @SerializedName("full_name") val fullName: String,
    @SerializedName("phone") val phone: String,
    @SerializedName("email") val email: String?
)

data class CreateCustomerRequest(
    @SerializedName("full_name") val fullName: String,
    @SerializedName("tc_tax_no") val tcTaxNo: String?,
    @SerializedName("phone") val phone: String,
    @SerializedName("email") val email: String?,
    @SerializedName("customer_type") val customerType: String,
    @SerializedName("lead_status") val leadStatus: String,
    @SerializedName("interested_vehicle_id") val interestedVehicleId: String?,
    @SerializedName("budget_min") val budgetMin: Double?,
    @SerializedName("budget_max") val budgetMax: Double?,
    @SerializedName("notes") val notes: String?
)

// 6. Randevu Modelleri
data class Appointment(
    @SerializedName("id") val id: String,
    @SerializedName("appointment_date") val appointmentDate: String,
    @SerializedName("appointment_time") val appointmentTime: String,
    @SerializedName("type") val type: String, // TEST_DRIVE, APPRAISAL, DELIVERY, CONTRACT
    @SerializedName("status") val status: String, // PENDING, CONFIRMED, SCHEDULED, COMPLETED, CANCELLED
    @SerializedName("vehicle_id") val vehicleId: String?,
    @SerializedName("customer_id") val customerId: String,
    @SerializedName("consultant_id") val consultantId: String,
    @SerializedName("notes") val notes: String?,
    @SerializedName("created_at") val createdAt: String?,
    @SerializedName("customer") val customer: CustomerSummary?,
    @SerializedName("vehicle") val vehicle: VehicleSummary?,
    @SerializedName("consultant") val consultant: UserSummary?
)

data class CreateAppointmentRequest(
    @SerializedName("appointment_date") val appointmentDate: String,
    @SerializedName("appointment_time") val appointmentTime: String,
    @SerializedName("type") val type: String,
    @SerializedName("vehicle_id") val vehicleId: String?,
    @SerializedName("customer_id") val customerId: String,
    @SerializedName("consultant_id") val consultantId: String?,
    @SerializedName("notes") val notes: String?
)

data class UpdateAppointmentRequest(
    @SerializedName("status") val status: String? = null,
    @SerializedName("consultant_id") val consultantId: String? = null,
    @SerializedName("notes") val notes: String? = null
)

// 7. Sözleşme Modelleri
data class Contract(
    @SerializedName("id") val id: String,
    @SerializedName("contract_no") val contractNo: String,
    @SerializedName("contract_type") val contractType: String,
    @SerializedName("seller_name") val sellerName: String,
    @SerializedName("seller_tax_tc") val sellerTaxTc: String,
    @SerializedName("buyer_name") val buyerName: String,
    @SerializedName("buyer_tc") val buyerTc: String,
    @SerializedName("vehicle_id") val vehicleId: String,
    @SerializedName("total_price") val totalPrice: Double,
    @SerializedName("payment_method") val paymentMethod: String,
    @SerializedName("deposit_amount") val depositAmount: Double,
    @SerializedName("delivery_date") val deliveryDate: String,
    @SerializedName("status") val status: String,
    @SerializedName("pdf_url") val pdfUrl: String?,
    @SerializedName("created_at") val createdAt: String?,
    @SerializedName("vehicle") val vehicle: VehicleSummary?
)

data class CreateContractRequest(
    @SerializedName("contract_type") val contractType: String,
    @SerializedName("seller_name") val sellerName: String,
    @SerializedName("seller_tax_tc") val sellerTaxTc: String,
    @SerializedName("buyer_name") val buyerName: String,
    @SerializedName("buyer_tc") val buyerTc: String,
    @SerializedName("vehicle_id") val vehicleId: String,
    @SerializedName("total_price") val totalPrice: Double,
    @SerializedName("payment_method") val paymentMethod: String,
    @SerializedName("deposit_amount") val depositAmount: Double,
    @SerializedName("delivery_date") val deliveryDate: String
)

// 8. Favori ve Bildirim Modelleri
data class FavoriteToggleRequest(
    @SerializedName("vehicle_id") val vehicleId: String
)

data class FavoriteToggleResponse(
    @SerializedName("favorited") val favorited: Boolean,
    @SerializedName("vehicle_ids") val vehicleIds: List<String>
)

data class AppNotification(
    @SerializedName("id") val id: String,
    @SerializedName("target_role") val targetRole: String?,
    @SerializedName("user_id") val userId: String?,
    @SerializedName("title") val title: String,
    @SerializedName("message") val message: String,
    @SerializedName("category") val category: String,
    @SerializedName("related_id") val relatedId: String?,
    @SerializedName("is_read") val isRead: Boolean,
    @SerializedName("created_at") val createdAt: String?
)

// 9. Geliştirici 2 Modelleri (Değerleme, Kredi, AI, Analiz, Arşiv)
data class ValuationRequest(
    @SerializedName("brand") val brand: String,
    @SerializedName("series_model") val seriesModel: String,
    @SerializedName("year") val year: Int,
    @SerializedName("km") val km: Int,
    @SerializedName("damage_status") val damageStatus: String
)

data class ValuationResult(
    @SerializedName("brand") val brand: String,
    @SerializedName("series_model") val seriesModel: String,
    @SerializedName("year") val year: Int,
    @SerializedName("km") val km: Int,
    @SerializedName("estimated_min") val estimatedMin: Double,
    @SerializedName("estimated_avg") val estimatedAvg: Double,
    @SerializedName("estimated_max") val estimatedMax: Double,
    @SerializedName("demand_index") val demandIndex: Double,
    @SerializedName("market_liquidity_days") val marketLiquidityDays: Int? = 14,
    @SerializedName("ai_summary_note") val aiSummaryNote: String?
)

data class LoanRequest(
    @SerializedName("vehicle_price") val vehiclePrice: Double,
    @SerializedName("down_payment") val downPayment: Double,
    @SerializedName("term_months") val termMonths: Int,
    @SerializedName("interest_rate") val interestRate: Double
)

data class LoanSimulation(
    @SerializedName("vehicle_price") val vehiclePrice: Double,
    @SerializedName("down_payment") val downPayment: Double,
    @SerializedName("loan_amount") val loanAmount: Double,
    @SerializedName("term_months") val termMonths: Int,
    @SerializedName("interest_rate") val interestRate: Double,
    @SerializedName("monthly_installment") val monthlyInstallment: Double,
    @SerializedName("total_payment") val totalPayment: Double,
    @SerializedName("total_interest") val totalInterest: Double,
    @SerializedName("annual_cost_rate") val annualCostRate: Double? = null
)

data class AiChatRequest(
    @SerializedName("message") val message: String
)

data class AiChatResponse(
    @SerializedName("intent") val intent: String? = null,
    @SerializedName("reply") val reply: String,
    @SerializedName("recommended_vehicles") val recommendedVehicles: List<VehicleSummary> = emptyList()
)

data class BrandSalesStat(
    @SerializedName("brand") val brand: String,
    @SerializedName("count") val count: Int,
    @SerializedName("share_percent") val sharePercent: Int
)

data class MonthlyTrendPoint(
    @SerializedName("month") val month: String = "",
    @SerializedName("sales_count") val salesCount: Int = 0,
    @SerializedName("revenue") val revenue: Double = 0.0
)

data class SalesAnalytics(
    @SerializedName("period_label") val periodLabel: String? = "Ekim 2026",
    @SerializedName("branch_label") val branchLabel: String? = "Tüm Şubeler / Genel",
    @SerializedName("growth_pct") val growthPct: String? = "+%12.5",
    @SerializedName("monthly_sales_count") val monthlySalesCount: Int,
    @SerializedName("monthly_turnover") val monthlyTurnover: Double,
    @SerializedName("top_selling_brands") val topSellingBrands: List<BrandSalesStat>,
    @SerializedName("average_days_to_sell") val averageDaysToSell: Double,
    @SerializedName("profit_margin_average") val profitMarginAverage: Double,
    @SerializedName("monthly_trend") val monthlyTrend: List<MonthlyTrendPoint> = emptyList(),
    @SerializedName("ai_note") val aiNote: String? = null
)

data class FuelPreferenceRatio(
    @SerializedName("benzin") val benzin: Int,
    @SerializedName("dizel") val dizel: Int,
    @SerializedName("hibrit") val hibrit: Int,
    @SerializedName("elektrik") val elektrik: Int
)

data class MarketPricePoint(
    @SerializedName("month") val month: String = "",
    @SerializedName("price") val price: Double = 0.0
)

data class MarketAnalytics(
    @SerializedName("selected_model") val selectedModel: String? = "Volkswagen Tiguan (2020-2022)",
    @SerializedName("region_label") val regionLabel: String? = "Tüm Türkiye",
    @SerializedName("period_label") val periodLabel: String? = "Son 6 Ay",
    @SerializedName("market_trend") val marketTrend: String,
    @SerializedName("index_change_monthly") val indexChangeMonthly: String,
    @SerializedName("avg_sale_days") val avgSaleDays: Int? = 18,
    @SerializedName("demand_index") val demandIndex: Double? = 8.2,
    @SerializedName("demand_label") val demandLabel: String? = "Yüksek (8.2/10)",
    @SerializedName("price_min") val priceMin: Double? = 1550000.0,
    @SerializedName("price_avg") val priceAvg: Double? = 1780000.0,
    @SerializedName("price_max") val priceMax: Double? = 1950000.0,
    @SerializedName("price_trend") val priceTrend: List<MarketPricePoint> = emptyList(),
    @SerializedName("most_searched_models") val mostSearchedModels: List<String>,
    @SerializedName("fuel_preference_ratio") val fuelPreferenceRatio: FuelPreferenceRatio,
    @SerializedName("ai_note") val aiNote: String? = null
)

data class ArchiveItem(
    @SerializedName("id") val id: String,
    @SerializedName("plate") val plate: String,
    @SerializedName("brand") val brand: String,
    @SerializedName("series_model") val seriesModel: String,
    @SerializedName("sold_price") val soldPrice: Double?,
    @SerializedName("price") val price: Double,
    @SerializedName("buyer_name") val buyerName: String?,
    @SerializedName("sold_at") val soldAt: String?,
    @SerializedName("notary_note") val notaryNote: String?
)

data class ArchiveSummary(
    @SerializedName("archived_vehicles_count") val archivedVehiclesCount: Int,
    @SerializedName("archived_contracts_count") val archivedContractsCount: Int,
    @SerializedName("items") val items: List<ArchiveItem> = emptyList()
)
