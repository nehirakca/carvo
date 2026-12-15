package com.example.carvo.data.api

import android.content.Context
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object RetrofitClient {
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
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    @Volatile
    private var retrofit: Retrofit = createRetrofit(NetworkConfig.getBaseUrl())

    @Volatile
    var authApi: AuthApi = retrofit.create(AuthApi::class.java)
        private set

    @Volatile
    var vehicleApi: VehicleApi = retrofit.create(VehicleApi::class.java)
        private set

    @Volatile
    var portfolioApi: PortfolioApi = retrofit.create(PortfolioApi::class.java)
        private set

    @Volatile
    var crmApi: CrmApi = retrofit.create(CrmApi::class.java)
        private set

    @Volatile
    var appointmentApi: AppointmentApi = retrofit.create(AppointmentApi::class.java)
        private set

    @Volatile
    var contractApi: ContractApi = retrofit.create(ContractApi::class.java)
        private set

    @Volatile
    var extrasApi: ExtrasApi = retrofit.create(ExtrasApi::class.java)
        private set

    @Volatile
    var dev2Api: Dev2Api = retrofit.create(Dev2Api::class.java)
        private set

    @Volatile
    var healthApi: HealthApi = retrofit.create(HealthApi::class.java)
        private set

    @Volatile
    var adminApi: AdminApi = retrofit.create(AdminApi::class.java)
        private set

    @Volatile
    var consultantApi: ConsultantApi = retrofit.create(ConsultantApi::class.java)
        private set

    @Volatile
    var customerApi: CustomerApi = retrofit.create(CustomerApi::class.java)
        private set

    @Volatile
    var operationsApi: OperationsApi = retrofit.create(OperationsApi::class.java)
        private set

    @Volatile
    var tradeInApi: TradeInApi = retrofit.create(TradeInApi::class.java)
        private set

    fun init(context: Context) {
        NetworkConfig.init(context)
        rebuild(NetworkConfig.getBaseUrl())
    }

    private fun createRetrofit(baseUrl: String): Retrofit {
        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }

    @Synchronized
    fun rebuild(baseUrl: String) {
        retrofit = createRetrofit(baseUrl)
        authApi = retrofit.create(AuthApi::class.java)
        vehicleApi = retrofit.create(VehicleApi::class.java)
        portfolioApi = retrofit.create(PortfolioApi::class.java)
        crmApi = retrofit.create(CrmApi::class.java)
        appointmentApi = retrofit.create(AppointmentApi::class.java)
        contractApi = retrofit.create(ContractApi::class.java)
        extrasApi = retrofit.create(ExtrasApi::class.java)
        dev2Api = retrofit.create(Dev2Api::class.java)
        healthApi = retrofit.create(HealthApi::class.java)
        adminApi = retrofit.create(AdminApi::class.java)
        consultantApi = retrofit.create(ConsultantApi::class.java)
        customerApi = retrofit.create(CustomerApi::class.java)
        operationsApi = retrofit.create(OperationsApi::class.java)
        tradeInApi = retrofit.create(TradeInApi::class.java)
    }

    fun testUrlClient(testBaseUrl: String): HealthApi {
        val tempRetrofit = Retrofit.Builder()
            .baseUrl(NetworkConfig.normalizeApiUrl(testBaseUrl))
            .client(
                OkHttpClient.Builder()
                    .connectTimeout(25, TimeUnit.SECONDS)
                    .readTimeout(45, TimeUnit.SECONDS)
                    .build()
            )
            .addConverterFactory(GsonConverterFactory.create())
            .build()
        return tempRetrofit.create(HealthApi::class.java)
    }
}
