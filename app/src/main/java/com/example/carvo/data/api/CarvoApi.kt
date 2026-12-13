package com.example.carvo.data.api

import com.example.carvo.data.model.*
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.*

interface HealthApi {
    @GET("health")
    suspend fun checkHealth(): HealthResponse
}

interface AuthApi {
    @POST("auth/login")
    suspend fun login(
        @Body request: LoginRequest
    ): ApiResponse<LoginResponse>

    @POST("auth/register")
    suspend fun register(
        @Body request: RegisterRequest
    ): ApiResponse<LoginResponse>

    @GET("auth/consultants")
    suspend fun getConsultants(): ApiResponse<List<User>>

    @GET("auth/users")
    suspend fun getAllUsers(): ApiResponse<List<User>>

    @POST("auth/staff")
    suspend fun createStaff(
        @Body request: RegisterRequest
    ): ApiResponse<User>

    @GET("auth/me")
    suspend fun getMe(
        @Header("Authorization") token: String
    ): ApiResponse<User>

    @PATCH("auth/profile")
    suspend fun updateProfile(
        @Body request: UpdateProfileRequest
    ): ApiResponse<User>
}

interface VehicleApi {
    @GET("vehicles")
    suspend fun getVehicles(
        @Query("q") q: String? = null,
        @Query("status") status: String? = null,
        @Query("brand") brand: String? = null,
        @Query("minPrice") minPrice: Double? = null,
        @Query("maxPrice") maxPrice: Double? = null
    ): ApiResponse<List<Vehicle>>

    @GET("vehicles/kpi")
    suspend fun getPortfolioKpi(): ApiResponse<PortfolioKpi>

    @GET("vehicles/{id}")
    suspend fun getVehicleById(
        @Path("id") id: String
    ): ApiResponse<Vehicle>

    @POST("vehicles")
    suspend fun createVehicle(
        @Header("Authorization") token: String? = null,
        @Body request: CreateVehicleRequest
    ): ApiResponse<Vehicle>

    @POST("vehicles/upload-photo")
    suspend fun uploadPhoto(
        @Body request: UploadPhotoRequest
    ): ApiResponse<UploadPhotoResponse>

    @POST("vehicles/{id}/expenses")
    suspend fun addExpense(
        @Path("id") id: String,
        @Body request: CreateExpenseRequest
    ): ApiResponse<Vehicle>

    @PATCH("vehicles/{id}/price")
    suspend fun updatePrice(
        @Path("id") id: String,
        @Body request: UpdatePriceRequest
    ): ApiResponse<Vehicle>

    @PATCH("vehicles/{id}/status")
    suspend fun updateStatus(
        @Path("id") id: String,
        @Body request: UpdateVehicleStatusRequest
    ): ApiResponse<Vehicle>

    @POST("vehicles/{id}/sell")
    suspend fun sellVehicle(
        @Path("id") id: String,
        @Body request: CloseSaleRequest
    ): ApiResponse<Vehicle>

    @PATCH("vehicles/{id}/approve")
    suspend fun approveVehicle(
        @Header("Authorization") token: String,
        @Path("id") id: String
    ): ApiResponse<Vehicle>

    @GET("vehicles/lookup")
    suspend fun lookupVehicle(
        @Query("plate") plate: String? = null,
        @Query("vin") vin: String? = null
    ): ApiResponse<VehicleLookupResult>
}

interface CrmApi {
    @GET("customers")
    suspend fun getCustomers(
        @Query("search") search: String? = null,
        @Query("customer_type") customerType: String? = null,
        @Query("lead_status") leadStatus: String? = null
    ): ApiResponse<List<Customer>>

    @POST("customers")
    suspend fun createCustomer(
        @Header("Authorization") token: String? = null,
        @Body request: CreateCustomerRequest
    ): ApiResponse<Customer>

    @PATCH("customers/{id}")
    suspend fun updateCustomerStatus(
        @Path("id") id: String,
        @Body body: Map<String, String>
    ): ApiResponse<Customer>
}

interface PortfolioApi {
    @GET("portfolio")
    suspend fun getPortfolio(
        @Query("q") q: String? = null,
        @Query("status") status: String? = null
    ): ApiResponse<PortfolioResponse>

    @POST("portfolio/{id}/expenses")
    suspend fun addExpense(
        @Path("id") id: String,
        @Body request: CreateExpenseRequest
    ): ApiResponse<Vehicle>

    @POST("portfolio/{id}/close-sale")
    suspend fun closeSale(
        @Path("id") id: String,
        @Body request: CloseSaleRequest
    ): ApiResponse<Vehicle>
}

interface AppointmentApi {
    @GET("appointments")
    suspend fun getAppointments(
        @Query("consultant_id") consultantId: String? = null,
        @Query("date") date: String? = null,
        @Query("status") status: String? = null
    ): ApiResponse<List<Appointment>>

    @GET("appointments/admin")
    suspend fun getAdminAppointments(): ApiResponse<List<Appointment>>

    @POST("appointments")
    suspend fun createAppointment(
        @Header("Authorization") token: String? = null,
        @Body request: CreateAppointmentRequest
    ): ApiResponse<Appointment>

    @PATCH("appointments/{id}")
    suspend fun updateAppointment(
        @Path("id") id: String,
        @Body request: UpdateAppointmentRequest
    ): ApiResponse<Appointment>

    @PATCH("appointments/admin/{id}")
    suspend fun updateAdminAppointment(
        @Path("id") id: String,
        @Body request: UpdateAppointmentRequest
    ): ApiResponse<Appointment>
}

interface ContractApi {
    @GET("contracts")
    suspend fun getContracts(
        @Query("status") status: String? = null
    ): ApiResponse<List<Contract>>

    @GET("contracts/{id}")
    suspend fun getContractById(
        @Path("id") id: String
    ): ApiResponse<Contract>

    @POST("contracts")
    suspend fun createContract(
        @Body request: CreateContractRequest
    ): ApiResponse<Contract>
}

interface ExtrasApi {
    @GET("favorites")
    suspend fun getFavorites(): ApiResponse<List<String>>

    @POST("favorites/toggle")
    suspend fun toggleFavorite(
        @Body request: FavoriteToggleRequest
    ): ApiResponse<FavoriteToggleResponse>

    @GET("notifications")
    suspend fun getNotifications(): ApiResponse<List<AppNotification>>

    @PATCH("notifications/{id}/read")
    suspend fun markNotificationRead(
        @Path("id") id: String
    ): ApiResponse<AppNotification>

    @PATCH("notifications/read-all")
    suspend fun markAllNotificationsRead(): ApiResponse<Map<String, Boolean>>

    @GET("reports/summary")
    suspend fun getReportsSummary(): ApiResponse<ReportSummary>
}

interface Dev2Api {
    @POST("valuations/calculate")
    suspend fun calculateValuation(
        @Body request: ValuationRequest
    ): ApiResponse<ValuationResult>

    @POST("loans/simulate")
    suspend fun simulateLoan(
        @Body request: LoanRequest
    ): ApiResponse<LoanSimulation>

    @POST("ai/advisor-chat")
    suspend fun advisorChat(
        @Body request: AiChatRequest
    ): ApiResponse<AiChatResponse>

    @GET("analytics/sales")
    suspend fun getSalesAnalytics(): ApiResponse<SalesAnalytics>

    @GET("analytics/market")
    suspend fun getMarketAnalytics(): ApiResponse<MarketAnalytics>

    @GET("archive")
    suspend fun getArchive(): ApiResponse<ArchiveSummary>

    @Streaming
    @GET("archive/export/excel")
    suspend fun exportArchiveExcel(): Response<ResponseBody>

    @Streaming
    @GET("archive/export/pdf/{type}/{id}")
    suspend fun exportArchivePdf(
        @Path("type") type: String,
        @Path("id") id: String
    ): Response<ResponseBody>
}
