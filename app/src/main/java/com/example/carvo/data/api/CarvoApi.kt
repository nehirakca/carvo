package com.example.carvo.data.api

import com.example.carvo.data.model.*
import retrofit2.http.*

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

    @GET("auth/me")
    suspend fun getMe(
        @Header("Authorization") token: String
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

    @GET("vehicles/{id}")
    suspend fun getVehicleById(
        @Path("id") id: String
    ): ApiResponse<Vehicle>

    @POST("vehicles")
    suspend fun createVehicle(
        @Header("Authorization") token: String? = null,
        @Body request: CreateVehicleRequest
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

interface AppointmentApi {
    @GET("appointments")
    suspend fun getAppointments(
        @Query("consultant_id") consultantId: String? = null,
        @Query("date") date: String? = null,
        @Query("status") status: String? = null
    ): ApiResponse<List<Appointment>>

    @POST("appointments")
    suspend fun createAppointment(
        @Header("Authorization") token: String? = null,
        @Body request: CreateAppointmentRequest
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
