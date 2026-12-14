package com.example.carvo.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.carvo.data.api.RetrofitClient
import com.example.carvo.data.model.Appointment
import com.example.carvo.data.model.ConsultantArchiveResponse
import com.example.carvo.data.model.ConsultantCreateVehicleRequest
import com.example.carvo.data.model.ConsultantNotification
import com.example.carvo.data.model.ConsultantPerformanceReport
import com.example.carvo.data.model.ConsultantVehicle
import com.example.carvo.data.model.CreateCustomerRequest
import com.example.carvo.data.model.Customer
import com.example.carvo.data.model.LiveMarketAnalyticsResponse
import com.example.carvo.data.model.LiveSalesAnalyticsResponse
import com.example.carvo.data.model.UpdateConsultantAppointmentRequest
import com.example.carvo.data.model.UpdateConsultantCustomerRequest
import com.example.carvo.data.model.UploadPhotoRequest
import com.example.carvo.data.util.PhotoHelper
import com.google.gson.Gson
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import retrofit2.HttpException
import java.io.IOException

/**
 * Satış Danışmanı (CONSULTANT) İzole Modülü ViewModel.
 * Dosya Sahibi: Nehir Akca (feat/consultant-panel)
 */
class ConsultantViewModel : ViewModel() {

    val api get() = RetrofitClient.consultantApi
    private val gson = Gson()

    // 1. Danışman Araç Portföyü
    private val _vehicles = MutableStateFlow<List<ConsultantVehicle>>(emptyList())
    val vehicles: StateFlow<List<ConsultantVehicle>> = _vehicles.asStateFlow()

    private val _isLoadingVehicles = MutableStateFlow(false)
    val isLoadingVehicles: StateFlow<Boolean> = _isLoadingVehicles.asStateFlow()

    private val _selectedStatusFilter = MutableStateFlow("ALL")
    val selectedStatusFilter: StateFlow<String> = _selectedStatusFilter.asStateFlow()

    // 2. Danışman Müşterileri (KVKK İzole)
    private val _customers = MutableStateFlow<List<Customer>>(emptyList())
    val customers: StateFlow<List<Customer>> = _customers.asStateFlow()

    private val _isLoadingCustomers = MutableStateFlow(false)
    val isLoadingCustomers: StateFlow<Boolean> = _isLoadingCustomers.asStateFlow()

    // 3. Danışman Randevuları (Kronolojik)
    private val _appointments = MutableStateFlow<List<Appointment>>(emptyList())
    val appointments: StateFlow<List<Appointment>> = _appointments.asStateFlow()

    private val _isLoadingAppointments = MutableStateFlow(false)
    val isLoadingAppointments: StateFlow<Boolean> = _isLoadingAppointments.asStateFlow()

    // 4. Danışman Arşivi (3 Sekme)
    private val _archive = MutableStateFlow(ConsultantArchiveResponse())
    val archive: StateFlow<ConsultantArchiveResponse> = _archive.asStateFlow()

    private val _isLoadingArchive = MutableStateFlow(false)
    val isLoadingArchive: StateFlow<Boolean> = _isLoadingArchive.asStateFlow()

    // 5. Danışman Performans & Prim Raporu
    private val _performance = MutableStateFlow<ConsultantPerformanceReport?>(null)
    val performance: StateFlow<ConsultantPerformanceReport?> = _performance.asStateFlow()

    private val _isLoadingPerformance = MutableStateFlow(false)
    val isLoadingPerformance: StateFlow<Boolean> = _isLoadingPerformance.asStateFlow()

    // 5.1 Canlı Veritabanı Satış & Piyasa Analizi
    private val _liveSalesAnalytics = MutableStateFlow<LiveSalesAnalyticsResponse?>(null)
    val liveSalesAnalytics: StateFlow<LiveSalesAnalyticsResponse?> = _liveSalesAnalytics.asStateFlow()

    private val _isLoadingLiveSales = MutableStateFlow(false)
    val isLoadingLiveSales: StateFlow<Boolean> = _isLoadingLiveSales.asStateFlow()

    private val _liveMarketAnalytics = MutableStateFlow<LiveMarketAnalyticsResponse?>(null)
    val liveMarketAnalytics: StateFlow<LiveMarketAnalyticsResponse?> = _liveMarketAnalytics.asStateFlow()

    private val _isLoadingLiveMarket = MutableStateFlow(false)
    val isLoadingLiveMarket: StateFlow<Boolean> = _isLoadingLiveMarket.asStateFlow()

    // 6. Danışman Bildirimleri
    private val _notifications = MutableStateFlow<List<ConsultantNotification>>(emptyList())
    val notifications: StateFlow<List<ConsultantNotification>> = _notifications.asStateFlow()

    private val _isLoadingNotifications = MutableStateFlow(false)
    val isLoadingNotifications: StateFlow<Boolean> = _isLoadingNotifications.asStateFlow()

    // Genel Hata Mesajı
    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    fun clearError() {
        _errorMessage.value = null
    }

    fun refreshDashboard() {
        fetchVehicles(status = _selectedStatusFilter.value)
        fetchCustomers()
        fetchAppointments()
        fetchNotifications()
        fetchPerformanceReport()
    }

    fun fetchVehicles(status: String? = null, q: String? = null) {
        val targetStatus = status ?: _selectedStatusFilter.value
        _selectedStatusFilter.value = targetStatus
        viewModelScope.launch {
            _isLoadingVehicles.value = true
            try {
                val queryStatus = if (targetStatus == "ALL") null else targetStatus
                val queryText = q?.trim()?.takeIf { it.isNotEmpty() }
                val res = api.getVehicles(status = queryStatus, q = queryText)
                if (res.success && res.data != null) {
                    _vehicles.value = res.data
                    _errorMessage.value = null
                } else {
                    _errorMessage.value = res.message ?: "Araç portföyü alınamadı."
                }
            } catch (e: Exception) {
                _errorMessage.value = extractError(e)
            } finally {
                _isLoadingVehicles.value = false
            }
        }
    }

    fun createListingWithPhotos(
        context: Context,
        request: ConsultantCreateVehicleRequest,
        photoUris: List<String>,
        selectedCoverIndex: Int,
        exteriorVideoUri: String? = null,
        interiorVideoUri: String? = null,
        onResult: (success: Boolean, message: String, createdVehicleId: String?) -> Unit
    ) {
        viewModelScope.launch {
            try {
                val uploadedUrls = mutableListOf<String>()
                for (uriStr in photoUris) {
                    if (uriStr.startsWith("http://") || uriStr.startsWith("https://") || uriStr.startsWith("/uploads/")) {
                        uploadedUrls.add(uriStr)
                    } else {
                        val b64 = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                            PhotoHelper.encodeUriToBase64Jpeg(context.applicationContext, uriStr)
                        }
                        if (b64 != null) {
                            val reqBody = UploadPhotoRequest(imageBase64 = b64)
                            val uploadedUrl = runCatching {
                                val res1 = RetrofitClient.vehicleApi.uploadPhoto(reqBody)
                                if (res1.success && res1.data != null) res1.data.url else null
                            }.getOrNull() ?: runCatching {
                                val res2 = RetrofitClient.adminApi.uploadPhoto(
                                    com.example.carvo.data.model.AdminUploadPhotoRequest(imageBase64 = b64)
                                )
                                if (res2.success && res2.data != null) res2.data.url else null
                            }.getOrNull()
                            if (!uploadedUrl.isNullOrBlank()) {
                                uploadedUrls.add(uploadedUrl)
                            }
                        }
                    }
                }
                if (photoUris.isNotEmpty() && uploadedUrls.isEmpty()) {
                    onResult(false, "Seçilen fotoğraf sunucuya yüklenemedi. Lütfen tekrar deneyin.", null)
                    return@launch
                }

                // 360° Dış ve İç Video Turlarını sunucuya yükle (veya doğrudan URL ise koru)
                suspend fun resolveTourVideo(uriOrUrl: String?, tourType: String): String? {
                    val raw = uriOrUrl?.trim()?.takeIf { it.isNotEmpty() } ?: return null
                    if (raw.startsWith("http://") || raw.startsWith("https://") || raw.startsWith("/uploads/")) {
                        return raw
                    }
                    val data = PhotoHelper.readVideoBytesAndMime(context.applicationContext, raw)
                        ?: throw IllegalStateException("360° ${if (tourType == "INTERIOR") "İç" else "Dış"} video okunamadı veya 55 MB sınırını aşıyor.")
                    val (bytes, mime) = data
                    val body = bytes.toRequestBody(mime.toMediaTypeOrNull() ?: "video/mp4".toMediaTypeOrNull())
                    val uploadRes = api.uploadVideo(tourType = tourType, videoBody = body)
                    if (uploadRes.success && uploadRes.data != null) {
                        return uploadRes.data.url
                    }
                    throw IllegalStateException(uploadRes.message ?: "360° video sunucuya yüklenemedi.")
                }

                val resolvedExteriorVideoUrl = resolveTourVideo(exteriorVideoUri, "EXTERIOR")
                val resolvedInteriorVideoUrl = resolveTourVideo(interiorVideoUri, "INTERIOR")

                val coverUrl = uploadedUrls.getOrNull(selectedCoverIndex)
                    ?: uploadedUrls.firstOrNull()
                    ?: request.coverImageUrl
                val imagesJson = if (uploadedUrls.isNotEmpty()) gson.toJson(uploadedUrls) else request.imagesJson

                val finalRequest = request.copy(
                    coverImageUrl = coverUrl,
                    imagesJson = imagesJson,
                    tour360ExteriorUrl = resolvedExteriorVideoUrl ?: request.tour360ExteriorUrl,
                    tour360InteriorUrl = resolvedInteriorVideoUrl ?: request.tour360InteriorUrl
                )

                val res = api.createVehicle(finalRequest)
                if (res.success) {
                    fetchVehicles(status = "ALL")
                    fetchPerformanceReport()
                    fetchLiveMarketAnalytics()
                    fetchLiveSalesAnalytics()
                    onResult(true, res.message ?: "İlanınız yönetici onayına gönderildi", res.data?.id)
                } else {
                    onResult(false, res.message ?: "İlan kaydedilemedi.", null)
                }
            } catch (e: Exception) {
                onResult(false, extractError(e), null)
            }
        }
    }

    fun fetchCustomers(
        search: String? = null,
        customerType: String? = null,
        leadStatus: String? = null,
        archived: String? = "all"
    ) {
        viewModelScope.launch {
            _isLoadingCustomers.value = true
            try {
                val res = api.getCustomers(
                    search = search?.trim()?.takeIf { it.isNotEmpty() },
                    customerType = customerType?.takeIf { it != "ALL" },
                    leadStatus = leadStatus?.takeIf { it != "ALL" },
                    archived = archived
                )
                if (res.success && res.data != null) {
                    _customers.value = res.data
                    _errorMessage.value = null
                } else {
                    _errorMessage.value = res.message ?: "Müşteriler alınamadı."
                }
            } catch (e: Exception) {
                _errorMessage.value = extractError(e)
            } finally {
                _isLoadingCustomers.value = false
            }
        }
    }

    fun createCustomer(
        request: CreateCustomerRequest,
        onResult: (success: Boolean, message: String) -> Unit
    ) {
        viewModelScope.launch {
            try {
                val res = api.createCustomer(request)
                if (res.success) {
                    fetchCustomers()
                    fetchPerformanceReport()
                    onResult(true, res.message ?: "Müşteri başarıyla eklendi")
                } else {
                    onResult(false, res.message ?: "Müşteri eklenemedi.")
                }
            } catch (e: Exception) {
                onResult(false, extractError(e))
            }
        }
    }

    fun updateCustomer(
        customerId: String,
        leadStatus: String? = null,
        isArchived: Boolean? = null,
        onResult: (success: Boolean, message: String) -> Unit = { _, _ -> }
    ) {
        viewModelScope.launch {
            try {
                val res = api.updateCustomer(
                    id = customerId,
                    request = UpdateConsultantCustomerRequest(
                        leadStatus = leadStatus,
                        isArchived = isArchived
                    )
                )
                if (res.success) {
                    fetchCustomers()
                    fetchVehicles(status = "ALL")
                    fetchPerformanceReport()
                    fetchLiveSalesAnalytics()
                    fetchLiveMarketAnalytics()
                    onResult(true, res.message ?: "Müşteri güncellendi")
                } else {
                    onResult(false, res.message ?: "Güncellenemedi")
                }
            } catch (e: Exception) {
                onResult(false, extractError(e))
            }
        }
    }

    fun deleteCustomer(
        customerId: String,
        onResult: (success: Boolean, message: String) -> Unit = { _, _ -> }
    ) {
        viewModelScope.launch {
            try {
                val res = api.deleteCustomer(customerId)
                if (res.success) {
                    fetchCustomers()
                    fetchPerformanceReport()
                    onResult(true, res.message ?: "Müşteri silindi")
                } else {
                    onResult(false, res.message ?: "Müşteri silinemedi")
                }
            } catch (e: Exception) {
                onResult(false, extractError(e))
            }
        }
    }

    fun fetchAppointments(status: String? = null, type: String? = null) {
        viewModelScope.launch {
            _isLoadingAppointments.value = true
            try {
                val res = api.getAppointments(
                    status = status?.takeIf { it != "ALL" },
                    type = type?.takeIf { it != "ALL" }
                )
                if (res.success && res.data != null) {
                    _appointments.value = res.data
                    _errorMessage.value = null
                } else {
                    _errorMessage.value = res.message ?: "Randevular alınamadı."
                }
            } catch (e: Exception) {
                _errorMessage.value = extractError(e)
            } finally {
                _isLoadingAppointments.value = false
            }
        }
    }

    fun updateAppointmentStatus(
        appointmentId: String,
        newStatus: String,
        onResult: (success: Boolean, message: String) -> Unit
    ) {
        viewModelScope.launch {
            try {
                val res = api.updateAppointment(
                    id = appointmentId,
                    request = UpdateConsultantAppointmentRequest(status = newStatus)
                )
                if (res.success) {
                    fetchAppointments()
                    fetchPerformanceReport()
                    onResult(true, res.message ?: "Randevu güncellendi")
                } else {
                    onResult(false, res.message ?: "Randevu güncellenemedi")
                }
            } catch (e: Exception) {
                onResult(false, extractError(e))
            }
        }
    }

    fun fetchArchive(tab: String = "vehicles", q: String? = null) {
        viewModelScope.launch {
            _isLoadingArchive.value = true
            try {
                val res = api.getArchive(
                    tab = tab,
                    q = q?.trim()?.takeIf { it.isNotEmpty() }
                )
                if (res.success && res.data != null) {
                    _archive.value = res.data
                    _errorMessage.value = null
                } else {
                    _errorMessage.value = res.message ?: "Arşiv verileri alınamadı."
                }
            } catch (e: Exception) {
                _errorMessage.value = extractError(e)
            } finally {
                _isLoadingArchive.value = false
            }
        }
    }

    fun fetchPerformanceReport() {
        viewModelScope.launch {
            _isLoadingPerformance.value = true
            try {
                val res = api.getPerformanceReport()
                if (res.success && res.data != null) {
                    _performance.value = res.data
                    _errorMessage.value = null
                } else {
                    _errorMessage.value = res.message ?: "Performans raporu alınamadı."
                }
            } catch (e: Exception) {
                _errorMessage.value = extractError(e)
            } finally {
                _isLoadingPerformance.value = false
            }
        }
    }

    fun fetchNotifications() {
        viewModelScope.launch {
            _isLoadingNotifications.value = true
            try {
                val res = api.getNotifications()
                if (res.success && res.data != null) {
                    _notifications.value = res.data
                    _errorMessage.value = null
                } else {
                    _errorMessage.value = res.message ?: "Bildirimler alınamadı."
                }
            } catch (e: Exception) {
                _errorMessage.value = extractError(e)
            } finally {
                _isLoadingNotifications.value = false
            }
        }
    }

    fun markNotificationRead(notificationId: String) {
        viewModelScope.launch {
            try {
                val res = api.markNotificationRead(notificationId)
                if (res.success) {
                    _notifications.value = _notifications.value.map { n ->
                        if (n.id == notificationId) n.copy(isRead = true) else n
                    }
                }
            } catch (_: Exception) {
            }
        }
    }

    fun markAllNotificationsRead(onResult: (Boolean, String) -> Unit = { _, _ -> }) {
        viewModelScope.launch {
            try {
                val res = api.markAllNotificationsRead()
                if (res.success) {
                    _notifications.value = _notifications.value.map { it.copy(isRead = true) }
                    onResult(true, res.message ?: "Tüm bildirimler okundu işaretlendi")
                } else {
                    onResult(false, res.message ?: "İşlem başarısız")
                }
            } catch (e: Exception) {
                onResult(false, extractError(e))
            }
        }
    }

    fun fetchLiveSalesAnalytics(branch: String = "ALL", month: String = "ALL") {
        viewModelScope.launch {
            _isLoadingLiveSales.value = true
            try {
                val res = api.getLiveSalesAnalytics(branch = branch, month = month)
                if (res.success && res.data != null) {
                    _liveSalesAnalytics.value = res.data
                    _errorMessage.value = null
                } else {
                    _errorMessage.value = res.message ?: "Satış analizi alınamadı."
                }
            } catch (e: Exception) {
                _errorMessage.value = extractError(e)
            } finally {
                _isLoadingLiveSales.value = false
            }
        }
    }

    fun fetchLiveMarketAnalytics(
        model: String = "ALL",
        region: String = "Tüm Türkiye",
        months: Int = 6
    ) {
        viewModelScope.launch {
            _isLoadingLiveMarket.value = true
            try {
                val res = api.getLiveMarketAnalytics(model = model, region = region, months = months)
                if (res.success && res.data != null) {
                    _liveMarketAnalytics.value = res.data
                    _errorMessage.value = null
                } else {
                    _errorMessage.value = res.message ?: "Piyasa analizi alınamadı."
                }
            } catch (e: Exception) {
                _errorMessage.value = extractError(e)
            } finally {
                _isLoadingLiveMarket.value = false
            }
        }
    }

    private fun extractError(e: Exception): String {
        return when (e) {
            is HttpException -> {
                try {
                    val body = e.response()?.errorBody()?.string()
                    if (!body.isNullOrBlank()) {
                        JSONObject(body).optString("message", "Sunucu hatası (${e.code()})")
                    } else {
                        "Sunucu hatası (${e.code()})"
                    }
                } catch (_: Exception) {
                    "Sunucu hatası (${e.code()})"
                }
            }
            is IOException -> "Sunucuya bağlanılamadı. Backend sunucusunun açık olduğundan emin olun."
            else -> e.localizedMessage ?: "Beklenmeyen bir hata oluştu."
        }
    }
}
