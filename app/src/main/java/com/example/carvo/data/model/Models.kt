package com.example.carvo.data.model

import com.google.gson.annotations.SerializedName

// 1. Genel Standard API Response
data class ApiResponse<T>(
    @SerializedName("success") val success: Boolean,
    @SerializedName("message") val message: String?,
    @SerializedName("data") val data: T?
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

// 3. Araç Portföy Modelleri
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
    @SerializedName("cost_price") val costPrice: Double?,
    @SerializedName("status") val status: String, // DRAFT, PENDING_APPROVAL, ACTIVE, RESERVED, SOLD, ARCHIVED
    @SerializedName("acquisition_type") val acquisitionType: String?, // OWN, CONSIGNMENT, TRADE_IN
    @SerializedName("damage_status") val damageStatus: String?,
    @SerializedName("tramer_amount") val tramerAmount: Double,
    @SerializedName("inspection_valid_until") val inspectionValidUntil: String?,
    @SerializedName("cover_image_url") val coverImageUrl: String?,
    @SerializedName("images_json") val imagesJson: String?,
    @SerializedName("consultant_id") val consultantId: String?,
    @SerializedName("approved_by") val approvedBy: String?,
    @SerializedName("created_at") val createdAt: String?,
    @SerializedName("consultant") val consultant: UserSummary?,
    @SerializedName("approver") val approver: UserSummary?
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
    @SerializedName("acquisition_type") val acquisitionType: String?,
    @SerializedName("damage_status") val damageStatus: String?,
    @SerializedName("tramer_amount") val tramerAmount: Double?,
    @SerializedName("inspection_valid_until") val inspectionValidUntil: String?,
    @SerializedName("cover_image_url") val coverImageUrl: String?,
    @SerializedName("images_json") val imagesJson: String?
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
    @SerializedName("customer_type") val customerType: String, // BUYER, SELLER, TRADE_IN, FLEET
    @SerializedName("lead_status") val leadStatus: String, // POTENTIAL, CREDIT_STAGE, NEGOTIATION, CLOSED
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
    @SerializedName("status") val status: String, // SCHEDULED, COMPLETED, CANCELLED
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

// 7. Sözleşme Modelleri
data class Contract(
    @SerializedName("id") val id: String,
    @SerializedName("contract_no") val contractNo: String,
    @SerializedName("contract_type") val contractType: String, // SALE, CONSIGNMENT, DEPOSIT
    @SerializedName("seller_name") val sellerName: String,
    @SerializedName("seller_tax_tc") val sellerTaxTc: String,
    @SerializedName("buyer_name") val buyerName: String,
    @SerializedName("buyer_tc") val buyerTc: String,
    @SerializedName("vehicle_id") val vehicleId: String,
    @SerializedName("total_price") val totalPrice: Double,
    @SerializedName("payment_method") val paymentMethod: String, // CASH, EFT, CREDIT, OTHER
    @SerializedName("deposit_amount") val depositAmount: Double,
    @SerializedName("delivery_date") val deliveryDate: String,
    @SerializedName("status") val status: String, // DRAFT, SIGNED, ARCHIVED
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

// 8. Geliştirici 2 İçin Ortak Modeller (Değerleme, Kredi, AI)
data class ValuationResult(
    @SerializedName("brand") val brand: String,
    @SerializedName("series_model") val seriesModel: String,
    @SerializedName("year") val year: Int,
    @SerializedName("km") val km: Int,
    @SerializedName("estimated_min") val estimatedMin: Double,
    @SerializedName("estimated_avg") val estimatedAvg: Double,
    @SerializedName("estimated_max") val estimatedMax: Double,
    @SerializedName("demand_index") val demandIndex: Double,
    @SerializedName("ai_summary_note") val aiSummaryNote: String?
)

data class LoanSimulation(
    @SerializedName("vehicle_price") val vehiclePrice: Double,
    @SerializedName("down_payment") val downPayment: Double,
    @SerializedName("loan_amount") val loanAmount: Double,
    @SerializedName("term_months") val termMonths: Int,
    @SerializedName("interest_rate") val interestRate: Double,
    @SerializedName("monthly_installment") val monthlyInstallment: Double,
    @SerializedName("total_payment") val totalPayment: Double,
    @SerializedName("total_interest") val totalInterest: Double
)
