package com.example.carvo.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.carvo.data.api.RetrofitClient
import com.example.carvo.data.model.Appointment
import com.example.carvo.data.model.Contract
import com.example.carvo.data.model.CustomerCreateAppointmentRequest
import com.example.carvo.data.model.CustomerNotification
import com.example.carvo.data.model.CustomerDashboardSummary
import com.example.carvo.data.model.DirectMessageItem
import com.example.carvo.data.model.FavoriteToggleRequest
import com.example.carvo.data.model.LiveMarketAnalyticsResponse
import com.example.carvo.data.model.MessageContactItem
import com.example.carvo.data.model.MessageThreadSummary
import com.example.carvo.data.model.SendDirectMessageRequest
import com.example.carvo.data.model.Vehicle
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.json.JSONObject
import retrofit2.HttpException
import java.io.IOException

/**
 * Müşteri (CUSTOMER) İzole Modülü ViewModel.
 * Dosya Sahibi: Nehir Akca (feat/customer-panel)
 */
class CustomerViewModel : ViewModel() {

    val api get() = RetrofitClient.customerApi

    // 1. Carvo Showroom (Vitrin)
    private val _showroomVehicles = MutableStateFlow<List<Vehicle>>(emptyList())
    val showroomVehicles: StateFlow<List<Vehicle>> = _showroomVehicles.asStateFlow()

    private val _availableBrands = MutableStateFlow<List<String>>(emptyList())
    val availableBrands: StateFlow<List<String>> = _availableBrands.asStateFlow()

    private val _totalActiveCount = MutableStateFlow(0)
    val totalActiveCount: StateFlow<Int> = _totalActiveCount.asStateFlow()

    private val _isLoadingShowroom = MutableStateFlow(false)
    val isLoadingShowroom: StateFlow<Boolean> = _isLoadingShowroom.asStateFlow()

    // 2. Favorilerim
    private val _favoriteVehicles = MutableStateFlow<List<Vehicle>>(emptyList())
    val favoriteVehicles: StateFlow<List<Vehicle>> = _favoriteVehicles.asStateFlow()

    private val _favoriteIds = MutableStateFlow<Set<String>>(emptySet())
    val favoriteIds: StateFlow<Set<String>> = _favoriteIds.asStateFlow()

    private val _isLoadingFavorites = MutableStateFlow(false)
    val isLoadingFavorites: StateFlow<Boolean> = _isLoadingFavorites.asStateFlow()

    // 3. Randevularım
    private val _appointments = MutableStateFlow<List<Appointment>>(emptyList())
    val appointments: StateFlow<List<Appointment>> = _appointments.asStateFlow()

    private val _isLoadingAppointments = MutableStateFlow(false)
    val isLoadingAppointments: StateFlow<Boolean> = _isLoadingAppointments.asStateFlow()

    // 4. Bildirimler
    private val _notifications = MutableStateFlow<List<CustomerNotification>>(emptyList())
    val notifications: StateFlow<List<CustomerNotification>> = _notifications.asStateFlow()

    private val _isLoadingNotifications = MutableStateFlow(false)
    val isLoadingNotifications: StateFlow<Boolean> = _isLoadingNotifications.asStateFlow()

    // 5. Özet
    private val _summary = MutableStateFlow(CustomerDashboardSummary())
    val summary: StateFlow<CustomerDashboardSummary> = _summary.asStateFlow()

    // 6. Sözleşmelerim
    private val _contracts = MutableStateFlow<List<Contract>>(emptyList())
    val contracts: StateFlow<List<Contract>> = _contracts.asStateFlow()

    private val _isLoadingContracts = MutableStateFlow(false)
    val isLoadingContracts: StateFlow<Boolean> = _isLoadingContracts.asStateFlow()

    // 7. Uygulama İçi Mesajlaşma (Müşteri <-> Satış Danışmanı)
    private val _messageThreads = MutableStateFlow<List<MessageThreadSummary>>(emptyList())
    val messageThreads: StateFlow<List<MessageThreadSummary>> = _messageThreads.asStateFlow()

    private val _availableContacts = MutableStateFlow<List<MessageContactItem>>(emptyList())
    val availableContacts: StateFlow<List<MessageContactItem>> = _availableContacts.asStateFlow()

    private val _totalUnreadMessages = MutableStateFlow(0)
    val totalUnreadMessages: StateFlow<Int> = _totalUnreadMessages.asStateFlow()

    // 8. Canlı Veritabanı Piyasa Analizi
    private val _liveMarketAnalytics = MutableStateFlow<LiveMarketAnalyticsResponse?>(null)
    val liveMarketAnalytics: StateFlow<LiveMarketAnalyticsResponse?> = _liveMarketAnalytics.asStateFlow()

    private val _isLoadingLiveMarket = MutableStateFlow(false)
    val isLoadingLiveMarket: StateFlow<Boolean> = _isLoadingLiveMarket.asStateFlow()

    private val _isLoadingThreads = MutableStateFlow(false)
    val isLoadingThreads: StateFlow<Boolean> = _isLoadingThreads.asStateFlow()

    private val _activeChatPeer = MutableStateFlow<MessageContactItem?>(null)
    val activeChatPeer: StateFlow<MessageContactItem?> = _activeChatPeer.asStateFlow()

    private val _activeChatMessages = MutableStateFlow<List<DirectMessageItem>>(emptyList())
    val activeChatMessages: StateFlow<List<DirectMessageItem>> = _activeChatMessages.asStateFlow()

    private val _isLoadingChat = MutableStateFlow(false)
    val isLoadingChat: StateFlow<Boolean> = _isLoadingChat.asStateFlow()

    // Genel Hata
    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    fun refreshAll() {
        fetchSummary()
        fetchShowroom()
        fetchFavorites()
        fetchAppointments()
        fetchNotifications()
        fetchContracts()
        fetchMessageThreads()
    }

    fun fetchSummary() {
        viewModelScope.launch {
            try {
                val res = api.getSummary()
                if (res.success && res.data != null) {
                    _summary.value = res.data
                }
            } catch (_: Exception) {
            }
        }
    }

    fun fetchShowroom(
        q: String? = null,
        category: String = "ALL",
        brand: String = "ALL",
        sort: String = "newest"
    ) {
        viewModelScope.launch {
            _isLoadingShowroom.value = true
            try {
                val res = api.getShowroom(
                    q = q?.trim()?.takeIf { it.isNotEmpty() },
                    category = category.takeIf { it != "ALL" },
                    brand = brand.takeIf { it != "ALL" },
                    sort = sort
                )
                if (res.success && res.data != null) {
                    _showroomVehicles.value = res.data.vehicles
                    _availableBrands.value = res.data.brands
                    _totalActiveCount.value = res.data.totalActiveCount
                    _errorMessage.value = null
                } else {
                    _errorMessage.value = res.message ?: "Vitrin araçları yüklenemedi."
                }
            } catch (e: Exception) {
                _errorMessage.value = extractError(e)
            } finally {
                _isLoadingShowroom.value = false
            }
        }
    }

    fun fetchFavorites() {
        viewModelScope.launch {
            _isLoadingFavorites.value = true
            try {
                val res = api.getFavorites()
                if (res.success && res.data != null) {
                    _favoriteIds.value = res.data.favoriteIds.toSet()
                    _favoriteVehicles.value = res.data.vehicles
                }
            } catch (_: Exception) {
            } finally {
                _isLoadingFavorites.value = false
            }
        }
    }

    fun toggleFavorite(
        vehicleId: String,
        onResult: (Boolean, String) -> Unit = { _, _ -> }
    ) {
        viewModelScope.launch {
            try {
                val res = api.toggleFavorite(FavoriteToggleRequest(vehicleId))
                if (res.success && res.data != null) {
                    _favoriteIds.value = res.data.vehicleIds.toSet()
                    fetchFavorites()
                    fetchSummary()
                    onResult(true, res.message ?: "Favoriler güncellendi")
                } else {
                    onResult(false, res.message ?: "Favori güncellenemedi")
                }
            } catch (e: Exception) {
                onResult(false, extractError(e))
            }
        }
    }

    fun fetchAppointments(status: String? = null) {
        viewModelScope.launch {
            _isLoadingAppointments.value = true
            try {
                val res = api.getAppointments(status = status?.takeIf { it != "ALL" })
                if (res.success && res.data != null) {
                    _appointments.value = res.data
                }
            } catch (e: Exception) {
                _errorMessage.value = extractError(e)
            } finally {
                _isLoadingAppointments.value = false
            }
        }
    }

    fun createAppointment(
        request: CustomerCreateAppointmentRequest,
        onResult: (Boolean, String) -> Unit
    ) {
        viewModelScope.launch {
            try {
                val res = api.createAppointment(request)
                if (res.success) {
                    fetchAppointments()
                    fetchSummary()
                    onResult(true, res.message ?: "Randevu talebiniz alındı!")
                } else {
                    onResult(false, res.message ?: "Randevu oluşturulamadı.")
                }
            } catch (e: Exception) {
                onResult(false, extractError(e))
            }
        }
    }

    fun cancelAppointment(
        appointmentId: String,
        onResult: (Boolean, String) -> Unit
    ) {
        viewModelScope.launch {
            try {
                val res = api.cancelAppointment(appointmentId)
                if (res.success) {
                    fetchAppointments()
                    fetchSummary()
                    onResult(true, res.message ?: "Randevunuz iptal edildi")
                } else {
                    onResult(false, res.message ?: "Randevu iptal edilemedi")
                }
            } catch (e: Exception) {
                onResult(false, extractError(e))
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
                }
            } catch (_: Exception) {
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
                    fetchSummary()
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
                    fetchSummary()
                    onResult(true, res.message ?: "Tüm bildirimler okundu işaretlendi")
                } else {
                    onResult(false, res.message ?: "İşlem başarısız")
                }
            } catch (e: Exception) {
                onResult(false, extractError(e))
            }
        }
    }

    fun fetchContracts() {
        viewModelScope.launch {
            _isLoadingContracts.value = true
            try {
                val res = api.getContracts()
                if (res.success && res.data != null) {
                    _contracts.value = res.data
                }
            } catch (_: Exception) {
            } finally {
                _isLoadingContracts.value = false
            }
        }
    }

    fun fetchMessageThreads() {
        viewModelScope.launch {
            _isLoadingThreads.value = true
            try {
                val res = api.getMessageThreads()
                if (res.success && res.data != null) {
                    _messageThreads.value = res.data.threads
                    _availableContacts.value = res.data.availableContacts
                    _totalUnreadMessages.value = res.data.totalUnread
                }
            } catch (_: Exception) {
            } finally {
                _isLoadingThreads.value = false
            }
        }
    }

    fun fetchChatThread(peerId: String, silent: Boolean = false) {
        viewModelScope.launch {
            if (!silent) _isLoadingChat.value = true
            try {
                val res = api.getMessageThread(peerId)
                if (res.success && res.data != null) {
                    _activeChatPeer.value = res.data.peer
                    _activeChatMessages.value = res.data.messages
                    fetchMessageThreads()
                }
            } catch (_: Exception) {
            } finally {
                if (!silent) _isLoadingChat.value = false
            }
        }
    }

    fun sendDirectMessage(
        receiverId: String,
        content: String,
        vehicleId: String? = null,
        onResult: (Boolean, String) -> Unit = { _, _ -> }
    ) {
        viewModelScope.launch {
            try {
                val res = api.sendMessage(
                    SendDirectMessageRequest(
                        receiverId = receiverId,
                        content = content.trim(),
                        vehicleId = vehicleId
                    )
                )
                if (res.success && res.data != null) {
                    _activeChatMessages.value = _activeChatMessages.value + res.data
                    fetchMessageThreads()
                    onResult(true, "Mesaj gönderildi")
                } else {
                    onResult(false, res.message ?: "Mesaj gönderilemedi")
                }
            } catch (e: Exception) {
                onResult(false, extractError(e))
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
