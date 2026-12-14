package com.example.carvo.data.api

import com.example.carvo.data.model.ApiResponse
import com.example.carvo.data.model.CreateTaskRequest
import com.example.carvo.data.model.DocumentsCenterResponse
import com.example.carvo.data.model.OperationTaskItem
import com.example.carvo.data.model.TasksDashboardResponse
import com.example.carvo.data.model.UpdateTaskRequest
import com.example.carvo.data.model.UploadDocumentRequest
import com.example.carvo.data.model.VehicleDocumentItem
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * Görev & Gecikme Hatırlatıcıları + Dijital Evrak Merkezi Retrofit API Arayüzü
 */
interface OperationsApi {

    @GET("tasks")
    suspend fun getTasksDashboard(): ApiResponse<TasksDashboardResponse>

    @POST("tasks")
    suspend fun createTask(
        @Body request: CreateTaskRequest
    ): ApiResponse<OperationTaskItem>

    @PATCH("tasks/{id}")
    suspend fun updateTask(
        @Path("id") id: String,
        @Body request: UpdateTaskRequest
    ): ApiResponse<OperationTaskItem>

    @DELETE("tasks/{id}")
    suspend fun deleteTask(
        @Path("id") id: String
    ): ApiResponse<Map<String, String>>

    @GET("documents")
    suspend fun getDocuments(
        @Query("vehicle_id") vehicleId: String? = null,
        @Query("doc_type") docType: String? = null,
        @Query("q") q: String? = null
    ): ApiResponse<DocumentsCenterResponse>

    @POST("documents/upload")
    suspend fun uploadDocument(
        @Body request: UploadDocumentRequest
    ): ApiResponse<VehicleDocumentItem>

    @DELETE("documents/{id}")
    suspend fun deleteDocument(
        @Path("id") id: String
    ): ApiResponse<Map<String, String>>
}
