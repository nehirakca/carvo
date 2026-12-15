package com.example.carvo.data.repository

import com.example.carvo.data.api.RetrofitClient
import com.example.carvo.data.model.TradeInOfferDto
import com.example.carvo.data.model.TradeInReviewRequest
import com.example.carvo.data.model.TradeInStaffListResponse
import com.example.carvo.data.model.TradeInSubmitRequest
import org.json.JSONObject
import retrofit2.HttpException
import java.io.IOException

/**
 * Supabase (PostgreSQL) destekli Carvo API üzerinden `trade_in_offers` işlemlerini yürüten Repository.
 */
class TradeInRepository {

    private val api get() = RetrofitClient.tradeInApi

    suspend fun submitOffer(request: TradeInSubmitRequest): Result<String> {
        return try {
            val res = api.submitTradeInOffer(request)
            if (res.success) {
                Result.success(res.message ?: "Takas teklifiniz başarıyla iletildi.")
            } else {
                Result.failure(Exception(res.message ?: "Teklif gönderilemedi."))
            }
        } catch (e: Exception) {
            Result.failure(Exception(extractError(e, "Teklif gönderilemedi.")))
        }
    }

    suspend fun getMyOffers(): Result<List<TradeInOfferDto>> {
        return try {
            val res = api.getMyTradeInOffers()
            if (res.success && res.data != null) {
                Result.success(res.data)
            } else {
                Result.failure(Exception(res.message ?: "Teklifleriniz alınamadı."))
            }
        } catch (e: Exception) {
            Result.failure(Exception(extractError(e, "Teklifleriniz alınamadı.")))
        }
    }

    suspend fun getAllOffersForStaff(status: String? = null): Result<TradeInStaffListResponse> {
        return try {
            val res = api.getAllOffersForStaff(status = status?.takeIf { it != "ALL" })
            if (res.success && res.data != null) {
                Result.success(res.data)
            } else {
                Result.failure(Exception(res.message ?: "Takas teklifleri alınamadı."))
            }
        } catch (e: Exception) {
            Result.failure(Exception(extractError(e, "Takas teklifleri alınamadı.")))
        }
    }

    suspend fun reviewOffer(
        offerId: String,
        status: String,
        counterOfferPrice: Double? = null,
        consultantNote: String? = null
    ): Result<String> {
        return try {
            val res = api.reviewOffer(
                offerId = offerId,
                request = TradeInReviewRequest(
                    status = status,
                    counterOfferPrice = counterOfferPrice,
                    consultantNote = consultantNote?.trim()?.ifBlank { null }
                )
            )
            if (res.success) {
                Result.success(res.message ?: "Teklif güncellendi.")
            } else {
                Result.failure(Exception(res.message ?: "Teklif güncellenemedi."))
            }
        } catch (e: Exception) {
            Result.failure(Exception(extractError(e, "Teklif güncellenemedi.")))
        }
    }

    private fun extractError(e: Exception, fallback: String): String {
        if (e is HttpException) {
            val raw = runCatching { e.response()?.errorBody()?.string() }.getOrNull()
            if (!raw.isNullOrBlank()) {
                val msg = runCatching { JSONObject(raw).optString("message") }.getOrNull()
                if (!msg.isNullOrBlank()) return msg
            }
            return "$fallback (HTTP ${e.code()})"
        }
        if (e is IOException) {
            return "Sunucuya bağlanılamadı. İnternet bağlantınızı kontrol edin."
        }
        return e.localizedMessage ?: fallback
    }
}
