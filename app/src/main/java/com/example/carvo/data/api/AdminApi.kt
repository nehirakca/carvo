package com.example.carvo.data.api

import com.example.carvo.data.model.*
import retrofit2.http.*

/**
 * İşletme Sahibi (ADMIN) Retrofit API Arayüzü — /api/admin endpoint'leri
 * Dosya Sahibi: Nazife Boharalı (feat/admin-panel)
 */
interface AdminApi {
    @GET("admin/health")
    suspend fun getHealth(): ApiResponse<AdminModuleHealth>

    @POST("admin/upload-photo")
    suspend fun uploadPhoto(
        @Body request: AdminUploadPhotoRequest
    ): ApiResponse<AdminUploadPhotoResponse>

    @GET("admin/vehicles")
    suspend fun getVehicles(
        @Query("status") status: String? = null,
        @Query("consultant_id") consultantId: String? = null,
        @Query("search") search: String? = null
    ): ApiResponse<AdminVehiclesResponse>

    @POST("admin/vehicles")
    suspend fun createVehicle(
        @Body request: AdminCreateVehicleRequest
    ): ApiResponse<AdminVehicleItem>

    @PATCH("admin/vehicles/{id}/approve")
    suspend fun approveVehicle(
        @Path("id") vehicleId: String
    ): ApiResponse<AdminVehicleItem>

    @POST("admin/vehicles/{id}/close-sale")
    suspend fun closeSale(
        @Path("id") vehicleId: String,
        @Body request: AdminCloseSaleRequest
    ): ApiResponse<Map<String, Any>>

    @GET("admin/customers")
    suspend fun getCustomers(
        @Query("type") type: String? = null,
        @Query("search") search: String? = null
    ): ApiResponse<AdminCustomersResponse>

    @POST("admin/customers")
    suspend fun createCustomer(
        @Body request: AdminCreateCustomerRequest
    ): ApiResponse<AdminCustomerItem>

    @PATCH("admin/customers/{id}/assign-consultant")
    suspend fun assignCustomerConsultant(
        @Path("id") customerId: String,
        @Body body: Map<String, String?>
    ): ApiResponse<AdminCustomerItem>

    @PUT("admin/customers/{id}")
    suspend fun updateCustomer(
        @Path("id") customerId: String,
        @Body request: AdminCreateCustomerRequest
    ): ApiResponse<AdminCustomerItem>

    @DELETE("admin/customers/{id}")
    suspend fun deleteCustomer(
        @Path("id") customerId: String
    ): ApiResponse<Map<String, Any>>

    @GET("admin/appointments")
    suspend fun getAppointments(
        @Query("status") status: String? = null,
        @Query("consultant_id") consultantId: String? = null
    ): ApiResponse<AdminAppointmentsResponse>

    @PATCH("admin/appointments/{id}/status")
    suspend fun updateAppointmentStatus(
        @Path("id") appointmentId: String,
        @Body body: Map<String, String>
    ): ApiResponse<AdminAppointmentItem>

    @GET("admin/archive")
    suspend fun getArchive(
        @Query("tab") tab: String = "all",
        @Query("q") query: String? = null
    ): ApiResponse<AdminArchiveResponse>

    @PATCH("archive/{type}/{id}/restore")
    suspend fun restoreArchiveItem(
        @Path("type") type: String,
        @Path("id") id: String
    ): ApiResponse<Map<String, Any>>

    @GET("admin/reports/executive")
    suspend fun getExecutiveReport(): ApiResponse<AdminExecutiveReportResponse>

    @GET("admin/reports/consultants")
    suspend fun getConsultantReports(): ApiResponse<AdminConsultantReportsResponse>

    @GET("admin/notifications")
    suspend fun getNotifications(): ApiResponse<AdminNotificationsResponse>

    @PATCH("admin/notifications/{id}/read")
    suspend fun markNotificationRead(
        @Path("id") notificationId: String
    ): ApiResponse<AdminNotificationItem>

    @GET("admin/users")
    suspend fun getUsers(): ApiResponse<AdminUsersResponse>

    @POST("admin/users")
    suspend fun createUser(
        @Body request: AdminUserWriteRequest
    ): ApiResponse<AdminUserItem>

    @PUT("admin/users/{id}")
    suspend fun updateUser(
        @Path("id") userId: String,
        @Body request: AdminUserWriteRequest
    ): ApiResponse<AdminUserItem>

    @DELETE("admin/users/{id}")
    suspend fun deleteUser(
        @Path("id") userId: String
    ): ApiResponse<Map<String, Any>>
}
