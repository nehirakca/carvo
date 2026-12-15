package com.example.carvo.data.api

import com.example.carvo.data.model.ApiResponse
import com.example.carvo.data.model.Appointment
import com.example.carvo.data.model.Contract
import com.example.carvo.data.model.CreateSavedSearchRequest
import com.example.carvo.data.model.CustomerCreateAppointmentRequest
import com.example.carvo.data.model.CustomerFavoritesResponse
import com.example.carvo.data.model.CustomerNotification
import com.example.carvo.data.model.CustomerShowroomResponse
import com.example.carvo.data.model.CustomerDashboardSummary
import com.example.carvo.data.model.DirectMessageItem
import com.example.carvo.data.model.FavoriteToggleRequest
import com.example.carvo.data.model.FavoriteToggleResponse
import com.example.carvo.data.model.LiveMarketAnalyticsResponse
import com.example.carvo.data.model.MessageThreadDetailResponse
import com.example.carvo.data.model.MessageThreadsResponse
import com.example.carvo.data.model.SavedSearchItem
import com.example.carvo.data.model.SendDirectMessageRequest
import com.example.carvo.data.model.TradeInOfferItem
import com.example.carvo.data.model.TradeInOfferRequest
import com.example.carvo.data.model.UnreadCountResponse
import com.example.carvo.data.model.UpdateSavedSearchRequest
import com.example.carvo.data.model.VehicleTours360Response
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query
import retrofit2.http.Streaming

/**
 * Müşteri (CUSTOMER) Retrofit API Arayüzü — /api/customer endpoint'leri
 * Dosya Sahibi: Nehir Akca (feat/customer-panel)
 */
interface CustomerApi {

    @GET("customer/showroom")
    suspend fun getShowroom(
        @Query("q") q: String? = null,
        @Query("category") category: String? = null,
        @Query("brand") brand: String? = null,
        @Query("sort") sort: String? = null,
        @Query("min_price") minPrice: Double? = null,
        @Query("max_price") maxPrice: Double? = null,
        @Query("min_year") minYear: Int? = null,
        @Query("max_year") maxYear: Int? = null,
        @Query("min_km") minKm: Int? = null,
        @Query("max_km") maxKm: Int? = null,
        @Query("fuel_type") fuelType: String? = null,
        @Query("transmission") transmission: String? = null,
        @Query("damage_status") damageStatus: String? = null,
        @Query("trade_in_only") tradeInOnly: Boolean? = null,
        @Query("city") city: String? = null
    ): ApiResponse<CustomerShowroomResponse>

    // --- KAYITLI ARAMALAR ---
    @GET("customer/saved-searches")
    suspend fun getSavedSearches(): ApiResponse<List<SavedSearchItem>>

    @POST("customer/saved-searches")
    suspend fun createSavedSearch(
        @Body request: CreateSavedSearchRequest
    ): ApiResponse<SavedSearchItem>

    @PATCH("customer/saved-searches/{id}")
    suspend fun updateSavedSearch(
        @Path("id") id: String,
        @Body request: UpdateSavedSearchRequest
    ): ApiResponse<SavedSearchItem>

    @DELETE("customer/saved-searches/{id}")
    suspend fun deleteSavedSearch(
        @Path("id") id: String
    ): ApiResponse<Map<String, String>>

    @GET("customer/summary")
    suspend fun getSummary(): ApiResponse<CustomerDashboardSummary>

    @GET("customer/favorites")
    suspend fun getFavorites(): ApiResponse<CustomerFavoritesResponse>

    @POST("customer/favorites/toggle")
    suspend fun toggleFavorite(
        @Body request: FavoriteToggleRequest
    ): ApiResponse<FavoriteToggleResponse>

    @GET("customer/appointments")
    suspend fun getAppointments(
        @Query("status") status: String? = null
    ): ApiResponse<List<Appointment>>

    @POST("customer/appointments")
    suspend fun createAppointment(
        @Body request: CustomerCreateAppointmentRequest
    ): ApiResponse<Appointment>

    @PATCH("customer/appointments/{id}/cancel")
    suspend fun cancelAppointment(
        @Path("id") id: String
    ): ApiResponse<Appointment>

    @GET("customer/notifications")
    suspend fun getNotifications(): ApiResponse<List<CustomerNotification>>

    @PATCH("customer/notifications/{id}/read")
    suspend fun markNotificationRead(
        @Path("id") id: String
    ): ApiResponse<CustomerNotification>

    @PATCH("customer/notifications/read-all")
    suspend fun markAllNotificationsRead(): ApiResponse<Map<String, Boolean>>

    @GET("customer/contracts")
    suspend fun getContracts(): ApiResponse<List<Contract>>

    @Streaming
    @GET("customer/contracts/{id}/pdf")
    suspend fun downloadContractPdf(
        @Path("id") id: String
    ): Response<ResponseBody>

    // --- UYGULAMA İÇİ MESAJLAŞMA ---
    @GET("messages/threads")
    suspend fun getMessageThreads(): ApiResponse<MessageThreadsResponse>

    @GET("messages/thread/{peerId}")
    suspend fun getMessageThread(
        @Path("peerId") peerId: String
    ): ApiResponse<MessageThreadDetailResponse>

    @POST("messages/send")
    suspend fun sendMessage(
        @Body request: SendDirectMessageRequest
    ): ApiResponse<DirectMessageItem>

    @GET("messages/unread-count")
    suspend fun getUnreadMessagesCount(): ApiResponse<UnreadCountResponse>

    @GET("customer/analytics/market")
    suspend fun getLiveMarketAnalytics(
        @Query("model") model: String = "ALL",
        @Query("region") region: String = "Tüm Türkiye",
        @Query("months") months: Int = 6
    ): ApiResponse<LiveMarketAnalyticsResponse>

    @GET("customer/vehicles/{id}/tours")
    suspend fun getVehicleTours(
        @Path("id") id: String
    ): ApiResponse<VehicleTours360Response>

    @GET("customer/trade-in-offers")
    suspend fun getTradeInOffers(): ApiResponse<List<TradeInOfferItem>>

    @POST("customer/trade-in-offer")
    suspend fun submitTradeInOffer(
        @Body request: TradeInOfferRequest
    ): ApiResponse<Map<String, Any>>
}
