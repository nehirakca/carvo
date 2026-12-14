package com.example.carvo.data.api

import com.example.carvo.data.model.ApiResponse
import com.example.carvo.data.model.Appointment
import com.example.carvo.data.model.ConsultantArchiveResponse
import com.example.carvo.data.model.ConsultantCreateVehicleRequest
import com.example.carvo.data.model.ConsultantModuleHealth
import com.example.carvo.data.model.ConsultantNotification
import com.example.carvo.data.model.ConsultantPerformanceReport
import com.example.carvo.data.model.ConsultantVehicle
import com.example.carvo.data.model.CreateCustomerRequest
import com.example.carvo.data.model.Customer
import com.example.carvo.data.model.LiveMarketAnalyticsResponse
import com.example.carvo.data.model.LiveSalesAnalyticsResponse
import com.example.carvo.data.model.UpdateConsultantAppointmentRequest
import com.example.carvo.data.model.UpdateConsultantCustomerRequest
import com.example.carvo.data.model.UpdateConsultantVehicleRequest
import com.example.carvo.data.model.UploadedVideoResponse
import okhttp3.RequestBody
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
 * Satış Danışmanı (CONSULTANT) Retrofit API Arayüzü — /api/consultant endpoint'leri
 * Dosya Sahibi: Nehir Akca (feat/consultant-panel)
 */
interface ConsultantApi {

    @GET("consultant/health")
    suspend fun getHealth(): ApiResponse<ConsultantModuleHealth>

    @GET("consultant/vehicles")
    suspend fun getVehicles(
        @Query("status") status: String? = null,
        @Query("q") q: String? = null
    ): ApiResponse<List<ConsultantVehicle>>

    @POST("consultant/vehicles")
    suspend fun createVehicle(
        @Body request: ConsultantCreateVehicleRequest
    ): ApiResponse<ConsultantVehicle>

    @PATCH("consultant/vehicles/{id}")
    suspend fun updateVehicle(
        @Path("id") id: String,
        @Body request: UpdateConsultantVehicleRequest
    ): ApiResponse<ConsultantVehicle>

    @DELETE("consultant/vehicles/{id}")
    suspend fun deleteVehicle(
        @Path("id") id: String
    ): ApiResponse<Map<String, Any>>

    @POST("consultant/vehicles/{id}/restore")
    suspend fun restoreVehicle(
        @Path("id") id: String
    ): ApiResponse<ConsultantVehicle>

    @GET("consultant/customers")
    suspend fun getCustomers(
        @Query("search") search: String? = null,
        @Query("customer_type") customerType: String? = null,
        @Query("lead_status") leadStatus: String? = null,
        @Query("archived") archived: String? = null
    ): ApiResponse<List<Customer>>

    @POST("consultant/customers")
    suspend fun createCustomer(
        @Body request: CreateCustomerRequest
    ): ApiResponse<Customer>

    @PATCH("consultant/customers/{id}")
    suspend fun updateCustomer(
        @Path("id") id: String,
        @Body request: UpdateConsultantCustomerRequest
    ): ApiResponse<Customer>

    @DELETE("consultant/customers/{id}")
    suspend fun deleteCustomer(
        @Path("id") id: String
    ): ApiResponse<Map<String, Any>>

    @GET("consultant/appointments")
    suspend fun getAppointments(
        @Query("status") status: String? = null,
        @Query("type") type: String? = null
    ): ApiResponse<List<Appointment>>

    @PATCH("consultant/appointments/{id}")
    suspend fun updateAppointment(
        @Path("id") id: String,
        @Body request: UpdateConsultantAppointmentRequest
    ): ApiResponse<Appointment>

    @GET("consultant/archive")
    suspend fun getArchive(
        @Query("tab") tab: String = "vehicles",
        @Query("q") q: String? = null
    ): ApiResponse<ConsultantArchiveResponse>

    @GET("consultant/reports/performance")
    suspend fun getPerformanceReport(): ApiResponse<ConsultantPerformanceReport>

    @GET("consultant/notifications")
    suspend fun getNotifications(): ApiResponse<List<ConsultantNotification>>

    @PATCH("consultant/notifications/{id}/read")
    suspend fun markNotificationRead(
        @Path("id") id: String
    ): ApiResponse<ConsultantNotification>

    @PATCH("consultant/notifications/read-all")
    suspend fun markAllNotificationsRead(): ApiResponse<Map<String, Boolean>>

    @Streaming
    @GET("consultant/customers/export/excel")
    suspend fun exportCustomersExcel(): Response<ResponseBody>

    @Streaming
    @GET("consultant/vehicles/export/excel")
    suspend fun exportVehiclesExcel(
        @Query("scope") scope: String = "ALL"
    ): Response<ResponseBody>

    @GET("consultant/analytics/sales")
    suspend fun getLiveSalesAnalytics(
        @Query("branch") branch: String = "ALL",
        @Query("month") month: String = "ALL"
    ): ApiResponse<LiveSalesAnalyticsResponse>

    @GET("consultant/analytics/market")
    suspend fun getLiveMarketAnalytics(
        @Query("model") model: String = "ALL",
        @Query("region") region: String = "Tüm Türkiye",
        @Query("months") months: Int = 6
    ): ApiResponse<LiveMarketAnalyticsResponse>

    @POST("consultant/upload-video")
    suspend fun uploadVideo(
        @Query("tour_type") tourType: String,
        @Body videoBody: RequestBody
    ): ApiResponse<UploadedVideoResponse>
}
