package com.example.carvo.data.api

import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object RetrofitClient {
    // Android Emülatör localhost köprüsü
    private const val BASE_URL = "http://10.0.2.2:3000/api/"

    // Aktif oturum token'ı
    var authToken: String? = null

    private val loggingInterceptor = HttpLoggingInterceptor().apply {
        level = HttpLoggingInterceptor.Level.BODY
    }

    private val authInterceptor = Interceptor { chain ->
        val original = chain.request()
        val builder = original.newBuilder()
        authToken?.let { token ->
            val formattedToken = if (token.startsWith("Bearer ")) token else "Bearer $token"
            builder.header("Authorization", formattedToken)
        }
        chain.proceed(builder.build())
    }

    private val okHttpClient = OkHttpClient.Builder()
        .addInterceptor(authInterceptor)
        .addInterceptor(loggingInterceptor)
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .build()

    private val retrofit = Retrofit.Builder()
        .baseUrl(BASE_URL)
        .client(okHttpClient)
        .addConverterFactory(GsonConverterFactory.create())
        .build()

    val authApi: AuthApi = retrofit.create(AuthApi::class.java)
    val vehicleApi: VehicleApi = retrofit.create(VehicleApi::class.java)
    val crmApi: CrmApi = retrofit.create(CrmApi::class.java)
    val appointmentApi: AppointmentApi = retrofit.create(AppointmentApi::class.java)
    val contractApi: ContractApi = retrofit.create(ContractApi::class.java)
}
