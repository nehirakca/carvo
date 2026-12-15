package com.example.carvo.data.model

import com.google.gson.annotations.SerializedName

/**
 * Supabase (PostgreSQL) `trade_in_offers` tablosu ile birebir uyumlu DTO / Entity modelleri.
 */
data class TradeInOfferDto(
    @SerializedName("id") val id: String,
    @SerializedName("user_id") val userId: String = "",
    @SerializedName("customer_name") val customerName: String? = null,
    @SerializedName("customer_phone") val customerPhone: String? = null,
    @SerializedName("customer_email") val customerEmail: String? = null,
    @SerializedName("offer_type") val offerType: String = "TRADE_IN", // SELL | TRADE_IN
    @SerializedName("brand") val brand: String = "",
    @SerializedName("series_model") val seriesModel: String = "",
    @SerializedName("year") val year: Int = 2022,
    @SerializedName("km") val km: Int? = null,
    @SerializedName("fuel_type") val fuelType: String? = "Benzin",
    @SerializedName("transmission") val transmission: String? = "Otomatik",
    @SerializedName("plate") val plate: String? = null,
    @SerializedName("tramer_amount") val tramerAmount: Double = 0.0,
    @SerializedName("replaced_parts") val replacedParts: String? = null,
    @SerializedName("painted_parts") val paintedParts: String? = null,
    @SerializedName("expected_price") val expectedPrice: Double? = null,
    @SerializedName("damage_notes") val damageNotes: String? = null,
    @SerializedName("contact_phone") val contactPhone: String? = null,
    @SerializedName("target_vehicle_id") val targetVehicleId: String? = null,
    @SerializedName("target_vehicle_label") val targetVehicleLabel: String? = null,
    @SerializedName("target_vehicle_price") val targetVehiclePrice: Double? = null,
    @SerializedName("target_vehicle_cover") val targetVehicleCover: String? = null,
    @SerializedName("price_difference") val priceDifference: Double? = null,
    @SerializedName("status") val status: String = "PENDING", // PENDING | REVIEWING | APPROVED | REJECTED | COUNTER_OFFER
    @SerializedName("counter_offer_price") val counterOfferPrice: Double? = null,
    @SerializedName("consultant_note") val consultantNote: String? = null,
    @SerializedName("reviewed_by_id") val reviewedById: String? = null,
    @SerializedName("reviewer_name") val reviewerName: String? = null,
    @SerializedName("reviewed_at") val reviewedAt: String? = null,
    @SerializedName("created_at") val createdAt: String? = null
)

data class TradeInSubmitRequest(
    @SerializedName("offer_type") val offerType: String = "TRADE_IN",
    @SerializedName("brand") val brand: String,
    @SerializedName("series_model") val seriesModel: String,
    @SerializedName("year") val year: Int,
    @SerializedName("km") val km: Int? = null,
    @SerializedName("fuel_type") val fuelType: String = "Benzin",
    @SerializedName("transmission") val transmission: String = "Otomatik",
    @SerializedName("plate") val plate: String? = null,
    @SerializedName("tramer_amount") val tramerAmount: Double = 0.0,
    @SerializedName("replaced_parts") val replacedParts: String? = null,
    @SerializedName("painted_parts") val paintedParts: String? = null,
    @SerializedName("expected_price") val expectedPrice: Double? = null,
    @SerializedName("damage_notes") val damageNotes: String? = null,
    @SerializedName("contact_phone") val contactPhone: String? = null,
    @SerializedName("target_vehicle_id") val targetVehicleId: String? = null,
    @SerializedName("target_vehicle_label") val targetVehicleLabel: String? = null
)

data class TradeInReviewRequest(
    @SerializedName("status") val status: String, // APPROVED | REJECTED | COUNTER_OFFER
    @SerializedName("counter_offer_price") val counterOfferPrice: Double? = null,
    @SerializedName("consultant_note") val consultantNote: String? = null
)

data class TradeInStaffStats(
    @SerializedName("total") val total: Int = 0,
    @SerializedName("pending") val pending: Int = 0,
    @SerializedName("approved") val approved: Int = 0,
    @SerializedName("counter_offer") val counterOffer: Int = 0,
    @SerializedName("rejected") val rejected: Int = 0
)

data class TradeInStaffListResponse(
    @SerializedName("stats") val stats: TradeInStaffStats = TradeInStaffStats(),
    @SerializedName("offers") val offers: List<TradeInOfferDto> = emptyList()
)
