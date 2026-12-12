package com.example.carvo.ui.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.carvo.data.api.NetworkConfig
import com.example.carvo.data.api.RetrofitClient
import com.example.carvo.data.model.*
import com.example.carvo.data.util.PhotoHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * İşletme Sahibi (ADMIN) Modülü ViewModel.
 * Dosya Sahibi: Nazife Boharalı (feat/admin-panel)
 */
class AdminViewModel : ViewModel() {
    private val api get() = RetrofitClient.adminApi

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _vehicles = MutableStateFlow<List<AdminVehicleItem>>(emptyList())
    val vehicles: StateFlow<List<AdminVehicleItem>> = _vehicles.asStateFlow()

    private val _kpi = MutableStateFlow<AdminKpiSummary?>(null)
    val kpi: StateFlow<AdminKpiSummary?> = _kpi.asStateFlow()

    private val _consultants = MutableStateFlow<List<AdminConsultantLite>>(emptyList())
    val consultants: StateFlow<List<AdminConsultantLite>> = _consultants.asStateFlow()

    private val _customers = MutableStateFlow<List<AdminCustomerItem>>(emptyList())
    val customers: StateFlow<List<AdminCustomerItem>> = _customers.asStateFlow()

    private val _appointments = MutableStateFlow<List<AdminAppointmentItem>>(emptyList())
    val appointments: StateFlow<List<AdminAppointmentItem>> = _appointments.asStateFlow()

    private val _archive = MutableStateFlow(AdminArchiveResponse())
    val archive: StateFlow<AdminArchiveResponse> = _archive.asStateFlow()

    private val _executiveReport = MutableStateFlow<AdminExecutiveReportResponse?>(null)
    val executiveReport: StateFlow<AdminExecutiveReportResponse?> = _executiveReport.asStateFlow()

    private val _consultantReports = MutableStateFlow<List<AdminConsultantPerf>>(emptyList())
    val consultantReports: StateFlow<List<AdminConsultantPerf>> = _consultantReports.asStateFlow()

    private val _notifications = MutableStateFlow(AdminNotificationsResponse())
    val notifications: StateFlow<AdminNotificationsResponse> = _notifications.asStateFlow()

    private val _users = MutableStateFlow<List<AdminUserItem>>(emptyList())
    val users: StateFlow<List<AdminUserItem>> = _users.asStateFlow()

    fun resolveImageUrl(rawUrl: String?): String? {
        if (rawUrl.isNullOrBlank()) return null
        if (rawUrl.startsWith("http://") || rawUrl.startsWith("https://")) return rawUrl
        val hostBase = NetworkConfig.getBaseUrl().removeSuffix("/").removeSuffix("/api")
        val path = if (rawUrl.startsWith("/")) rawUrl else "/$rawUrl"
        return "$hostBase$path"
    }

    fun clearMessage() {
        _statusMessage.value = null
    }

    fun loadDashboardSummary() {
        loadVehicles()
        loadCustomers()
        loadAppointments()
        loadNotifications()
    }

    fun loadVehicles(status: String? = null, consultantId: String? = null, search: String? = null) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val res = api.getVehicles(status = status, consultantId = consultantId, search = search)
                if (res.success && res.data != null) {
                    _vehicles.value = res.data.vehicles
                    _kpi.value = res.data.kpi
                    if (res.data.consultants.isNotEmpty()) {
                        _consultants.value = res.data.consultants
                    }
                } else {
                    _statusMessage.value = res.message ?: "Araç portföyü yüklenemedi."
                }
            } catch (e: Exception) {
                _statusMessage.value = "Araç portföyü yüklenemedi: ${e.localizedMessage}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun approveVehicle(vehicleId: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val res = api.approveVehicle(vehicleId)
                if (res.success) {
                    _statusMessage.value = "İlan onaylandı ve Carvo vitrininde yayına alındı."
                    loadVehicles()
                    loadNotifications()
                    onSuccess()
                } else {
                    _statusMessage.value = res.message ?: "İlan onaylanamadı."
                }
            } catch (e: Exception) {
                _statusMessage.value = "Onay hatası: ${e.localizedMessage}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun closeSale(vehicleId: String, request: AdminCloseSaleRequest, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val res = api.closeSale(vehicleId, request)
                if (res.success) {
                    _statusMessage.value = "Satış başarıyla kapatıldı ve arşive aktarıldı."
                    loadVehicles()
                    loadExecutiveReport()
                    onSuccess()
                } else {
                    _statusMessage.value = res.message ?: "Satış kapatılamadı."
                }
            } catch (e: Exception) {
                _statusMessage.value = "Satış kapanış hatası: ${e.localizedMessage}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    /**
     * Gerçek kamera/galeri fotoğraflarını sunucuya yükleyip dönen gerçek URL'lerle ilanı kaydeder.
     */
    fun createVehicleWithPhotos(
        context: Context,
        photoUris: List<Uri>,
        baseRequest: AdminCreateVehicleRequest,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val uploadedUrls = mutableListOf<String>()
                for (uri in photoUris) {
                    val b64 = PhotoHelper.encodeUriToBase64Jpeg(context, uri.toString())
                    if (!b64.isNullOrBlank()) {
                        val upRes = api.uploadPhoto(AdminUploadPhotoRequest(imageBase64 = b64))
                        if (upRes.success && upRes.data != null && upRes.data.url.isNotBlank()) {
                            uploadedUrls.add(upRes.data.url)
                        }
                    }
                }

                val finalRequest = baseRequest.copy(
                    coverImageUrl = uploadedUrls.firstOrNull(),
                    images = uploadedUrls
                )
                val res = api.createVehicle(finalRequest)
                if (res.success) {
                    _statusMessage.value = "Araç ilanı gerçek fotoğraflarla ACTIVE statüsünde yayınlandı."
                    loadVehicles()
                    onSuccess()
                } else {
                    _statusMessage.value = res.message ?: "İlan oluşturulamadı."
                }
            } catch (e: Exception) {
                _statusMessage.value = "İlan kayıt hatası: ${e.localizedMessage}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun loadCustomers(type: String? = null, search: String? = null) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val res = api.getCustomers(type = type, search = search)
                if (res.success && res.data != null) {
                    _customers.value = res.data.customers
                    if (res.data.consultants.isNotEmpty()) {
                        _consultants.value = res.data.consultants
                    }
                }
            } catch (e: Exception) {
                _statusMessage.value = "Müşteriler yüklenemedi: ${e.localizedMessage}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun createCustomer(request: AdminCreateCustomerRequest, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val res = api.createCustomer(request)
                if (res.success) {
                    _statusMessage.value = "Müşteri başarıyla eklendi."
                    loadCustomers()
                    onSuccess()
                } else {
                    _statusMessage.value = res.message ?: "Müşteri eklenemedi."
                }
            } catch (e: Exception) {
                _statusMessage.value = "Müşteri ekleme hatası: ${e.localizedMessage}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun assignCustomerConsultant(customerId: String, consultantId: String?) {
        viewModelScope.launch {
            try {
                val res = api.assignCustomerConsultant(customerId, mapOf("consultant_id" to consultantId))
                if (res.success) {
                    _statusMessage.value = "İlgilenen danışman güncellendi."
                    loadCustomers()
                } else {
                    _statusMessage.value = res.message ?: "Danışman atanamadı."
                }
            } catch (e: Exception) {
                _statusMessage.value = "Atama hatası: ${e.localizedMessage}"
            }
        }
    }

    fun updateCustomer(customerId: String, request: AdminCreateCustomerRequest, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val res = api.updateCustomer(customerId, request)
                if (res.success) {
                    _statusMessage.value = "Müşteri bilgileri güncellendi."
                    loadCustomers()
                    onSuccess()
                } else {
                    _statusMessage.value = res.message ?: "Müşteri güncellenemedi."
                }
            } catch (e: Exception) {
                _statusMessage.value = "Güncelleme hatası: ${e.localizedMessage}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun deleteCustomer(customerId: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val res = api.deleteCustomer(customerId)
                if (res.success) {
                    _statusMessage.value = "Müşteri başarıyla silindi."
                    loadCustomers()
                    onSuccess()
                } else {
                    _statusMessage.value = res.message ?: "Müşteri silinemedi."
                }
            } catch (e: Exception) {
                _statusMessage.value = "Silme hatası: ${e.localizedMessage}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun loadAppointments(status: String? = null, consultantId: String? = null) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val res = api.getAppointments(status = status, consultantId = consultantId)
                if (res.success && res.data != null) {
                    _appointments.value = res.data.appointments
                }
            } catch (e: Exception) {
                _statusMessage.value = "Randevular yüklenemedi: ${e.localizedMessage}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun updateAppointmentStatus(appointmentId: String, newStatus: String) {
        viewModelScope.launch {
            try {
                val res = api.updateAppointmentStatus(appointmentId, mapOf("status" to newStatus))
                if (res.success) {
                    _statusMessage.value = "Randevu durumu güncellendi."
                    loadAppointments()
                }
            } catch (e: Exception) {
                _statusMessage.value = "Randevu güncellenemedi: ${e.localizedMessage}"
            }
        }
    }

    fun loadArchive(query: String? = null) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val res = api.getArchive(tab = "all", query = query)
                if (res.success && res.data != null) {
                    _archive.value = res.data
                }
            } catch (e: Exception) {
                _statusMessage.value = "Arşiv yüklenemedi: ${e.localizedMessage}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun restoreArchiveItem(type: String, id: String) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val res = api.restoreArchiveItem(type, id)
                if (res.success) {
                    _statusMessage.value = if (type == "vehicle") {
                        "Araç tekrar ACTIVE portföyüne geri yüklendi."
                    } else {
                        "Müşteri tekrar aktif CRM listesine geri yüklendi."
                    }
                    loadArchive()
                    loadVehicles()
                } else {
                    _statusMessage.value = res.message ?: "Geri yükleme başarısız."
                }
            } catch (e: Exception) {
                _statusMessage.value = "Geri yükleme hatası: ${e.localizedMessage}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun loadExecutiveReport() {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val execRes = api.getExecutiveReport()
                if (execRes.success && execRes.data != null) {
                    _executiveReport.value = execRes.data
                }
                val consRes = api.getConsultantReports()
                if (consRes.success && consRes.data != null) {
                    _consultantReports.value = consRes.data.consultants
                }
            } catch (e: Exception) {
                _statusMessage.value = "Yönetici raporu yüklenemedi: ${e.localizedMessage}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun loadNotifications() {
        viewModelScope.launch {
            try {
                val res = api.getNotifications()
                if (res.success && res.data != null) {
                    _notifications.value = res.data
                }
            } catch (_: Exception) {
            }
        }
    }

    fun markNotificationRead(notificationId: String) {
        viewModelScope.launch {
            try {
                api.markNotificationRead(notificationId)
                loadNotifications()
            } catch (_: Exception) {
            }
        }
    }

    fun loadUsers() {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val res = api.getUsers()
                if (res.success && res.data != null) {
                    _users.value = res.data.users
                }
            } catch (e: Exception) {
                _statusMessage.value = "Personel listesi alınamadı: ${e.localizedMessage}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun createUser(request: AdminUserWriteRequest, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val res = api.createUser(request)
                if (res.success) {
                    _statusMessage.value = "Yeni personel başarıyla eklendi."
                    loadUsers()
                    onSuccess()
                } else {
                    _statusMessage.value = res.message ?: "Personel eklenemedi."
                }
            } catch (e: Exception) {
                _statusMessage.value = "Personel ekleme hatası: ${e.localizedMessage}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun updateUser(userId: String, request: AdminUserWriteRequest, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val res = api.updateUser(userId, request)
                if (res.success) {
                    _statusMessage.value = "Personel bilgileri güncellendi."
                    loadUsers()
                    onSuccess()
                } else {
                    _statusMessage.value = res.message ?: "Personel güncellenemedi."
                }
            } catch (e: Exception) {
                _statusMessage.value = "Güncelleme hatası: ${e.localizedMessage}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun deleteUser(userId: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val res = api.deleteUser(userId)
                if (res.success) {
                    _statusMessage.value = "Kullanıcı başarıyla silindi."
                    loadUsers()
                    onSuccess()
                } else {
                    _statusMessage.value = res.message ?: "Kullanıcı silinemedi."
                }
            } catch (e: Exception) {
                _statusMessage.value = "Silme hatası: ${e.localizedMessage}"
            } finally {
                _isLoading.value = false
            }
        }
    }
}
