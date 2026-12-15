package com.example.carvo.data.api

import com.example.carvo.data.model.ApiResponse
import com.example.carvo.data.model.TradeInOfferDto
import com.example.carvo.data.model.TradeInReviewRequest
import com.example.carvo.data.model.TradeInStaffListResponse
import com.example.carvo.data.model.TradeInSubmitRequest
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * Araç Takas & Satış Teklifleri Retrofit API Arayüzü
 * Müşteri teklif oluşturma/listeleme + Yönetici/Danışman onay, red ve revize fiyat sunma.
 */
interface TradeInApi {

    @POST("customer/trade-in-offer")
    suspend fun submitTradeInOffer(
        @Body request: TradeInSubmitRequest
    ): ApiResponse<Map<String, Any>>

    @GET("customer/trade-in-offers")
    suspend fun getMyTradeInOffers(): ApiResponse<List<TradeInOfferDto>>

    @GET("trade-in-offers")
    suspend fun getAllOffersForStaff(
        @Query("status") status: String? = null
    ): ApiResponse<TradeInStaffListResponse>

    @PATCH("trade-in-offers/{id}/review")
    suspend fun reviewOffer(
        @Path("id") offerId: String,
        @Body request: TradeInReviewRequest
    ): ApiResponse<TradeInOfferDto>
}
