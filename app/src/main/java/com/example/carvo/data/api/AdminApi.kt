package com.example.carvo.data.api

import com.example.carvo.data.model.AdminModuleHealth
import com.example.carvo.data.model.ApiResponse
import retrofit2.http.GET

/**
 * İşletme Sahibi (ADMIN) Retrofit API Arayüzü — /api/admin endpoint'leri
 * Dosya Sahibi: Nazife Boharalı (feat/admin-panel)
 */
interface AdminApi {
    @GET("admin/health")
    suspend fun getHealth(): ApiResponse<AdminModuleHealth>
}
