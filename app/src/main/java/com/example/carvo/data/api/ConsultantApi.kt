package com.example.carvo.data.api

import com.example.carvo.data.model.ApiResponse
import com.example.carvo.data.model.ConsultantModuleHealth
import retrofit2.http.GET

/**
 * Satış Danışmanı (CONSULTANT) Retrofit API Arayüzü — /api/consultant endpoint'leri
 * Dosya Sahibi: Nehir Akca (feat/consultant-panel)
 */
interface ConsultantApi {
    @GET("consultant/health")
    suspend fun getHealth(): ApiResponse<ConsultantModuleHealth>
}
