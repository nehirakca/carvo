package com.example.carvo.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.carvo.data.api.RetrofitClient
import com.example.carvo.data.model.Appointment
import com.example.carvo.data.model.Contract
import com.example.carvo.data.model.CreateSavedSearchRequest
import com.example.carvo.data.model.CustomerCreateAppointmentRequest
import com.example.carvo.data.model.CustomerNotification
import com.example.carvo.data.model.CustomerDashboardSummary
import com.example.carvo.data.model.DirectMessageItem
import com.example.carvo.data.model.FavoriteToggleRequest
import com.example.carvo.data.model.LiveMarketAnalyticsResponse
import com.example.carvo.data.model.MessageContactItem
import com.example.carvo.data.model.MessageThreadSummary
import com.example.carvo.data.model.SavedSearchItem
import com.example.carvo.data.model.SendDirectMessageRequest
import com.example.carvo.data.model.ShowroomFilterState
import com.example.carvo.data.model.UpdateSavedSearchRequest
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

    private val _availableCities = MutableStateFlow<List<String>>(emptyList())
    val availableCities: StateFlow<List<String>> = _availableCities.asStateFlow()

    private val _availableFuelTypes = MutableStateFlow<List<String>>(emptyList())
    val availableFuelTypes: StateFlow<List<String>> = _availableFuelTypes.asStateFlow()

    private val _availableTransmissions = MutableStateFlow<List<String>>(emptyList())
    val availableTransmissions: StateFlow<List<String>> = _availableTransmissions.asStateFlow()

    private val _showroomFilter = MutableStateFlow(ShowroomFilterState())
    val showroomFilter: StateFlow<ShowroomFilterState> = _showroomFilter.asStateFlow()

    // 1.5 Kayıtlı Aramalar
    private val _savedSearches = MutableStateFlow<List<SavedSearchItem>>(emptyList())
    val savedSearches: StateFlow<List<SavedSearchItem>> = _savedSearches.asStateFlow()

    private val _isLoadingSavedSearches = MutableStateFlow(false)
    val isLoadingSavedSearches: StateFlow<Boolean> = _isLoadingSavedSearches.asStateFlow()

    // 1.6 Yan Yana Araç Karşılaştırma (En fazla 3 araç)
    private val _compareVehicles = MutableStateFlow<List<Vehicle>>(emptyList())
    val compareVehicles: StateFlow<List<Vehicle>> = _compareVehicles.asStateFlow()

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
        fetchShowroomWithFilter(_showroomFilter.value)
        fetchSavedSearches()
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

    fun updateShowroomFilter(newFilter: ShowroomFilterState) {
        _showroomFilter.value = newFilter
        fetchShowroomWithFilter(newFilter)
    }

    fun resetShowroomFilter() {
        val fresh = ShowroomFilterState()
        _showroomFilter.value = fresh
        fetchShowroomWithFilter(fresh)
    }

    fun applySavedSearch(item: SavedSearchItem) {
        val next = ShowroomFilterState(
            q = item.q ?: "",
            category = item.category ?: "ALL",
            brand = item.brand ?: "ALL",
            sort = _showroomFilter.value.sort,
            minPrice = item.minPrice,
            maxPrice = item.maxPrice,
            minYear = item.minYear,
            maxYear = item.maxYear,
            minKm = item.minKm,
            maxKm = item.maxKm,
            fuelType = item.fuelType ?: "ALL",
            transmission = item.transmission ?: "ALL",
            damageStatus = item.damageStatus ?: "ALL",
            tradeInOnly = item.tradeInOnly,
            city = item.city ?: "ALL"
        )
        updateShowroomFilter(next)
    }

    fun fetchShowroomWithFilter(filter: ShowroomFilterState) {
        viewModelScope.launch {
            _isLoadingShowroom.value = true
            try {
                val res = api.getShowroom(
                    q = filter.q.trim().takeIf { it.isNotEmpty() },
                    category = filter.category.takeIf { it != "ALL" },
                    brand = filter.brand.takeIf { it != "ALL" },
                    sort = filter.sort,
                    minPrice = filter.minPrice,
                    maxPrice = filter.maxPrice,
                    minYear = filter.minYear,
                    maxYear = filter.maxYear,
                    minKm = filter.minKm,
                    maxKm = filter.maxKm,
                    fuelType = filter.fuelType.takeIf { it != "ALL" },
                    transmission = filter.transmission.takeIf { it != "ALL" },
                    damageStatus = filter.damageStatus.takeIf { it != "ALL" },
                    tradeInOnly = if (filter.tradeInOnly) true else null,
                    city = filter.city.takeIf { it != "ALL" }
                )
                if (res.success && res.data != null) {
                    _showroomVehicles.value = res.data.vehicles
                    _availableBrands.value = res.data.brands
                    _availableCities.value = res.data.cities
                    _availableFuelTypes.value = res.data.fuelTypes
                    _availableTransmissions.value = res.data.transmissions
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

    fun fetchShowroom(
        q: String? = null,
        category: String = "ALL",
        brand: String = "ALL",
        sort: String = "newest"
    ) {
        val current = _showroomFilter.value.copy(
            q = q ?: _showroomFilter.value.q,
            category = category,
            brand = brand,
            sort = sort
        )
        _showroomFilter.value = current
        fetchShowroomWithFilter(current)
    }

    // --- KAYITLI ARAMALAR ---
    fun fetchSavedSearches() {
        viewModelScope.launch {
            _isLoadingSavedSearches.value = true
            try {
                val res = api.getSavedSearches()
                if (res.success && res.data != null) {
                    _savedSearches.value = res.data
                }
            } catch (_: Exception) {
            } finally {
                _isLoadingSavedSearches.value = false
            }
        }
    }

    fun saveSearch(
        title: String,
        filter: ShowroomFilterState,
        notifyEnabled: Boolean,
        onResult: (Boolean, String) -> Unit
    ) {
        viewModelScope.launch {
            try {
                val req = CreateSavedSearchRequest(
                    title = title.trim(),
                    q = filter.q.trim().takeIf { it.isNotEmpty() },
                    category = filter.category,
                    brand = filter.brand,
                    minPrice = filter.minPrice,
                    maxPrice = filter.maxPrice,
                    minYear = filter.minYear,
                    maxYear = filter.maxYear,
                    minKm = filter.minKm,
                    maxKm = filter.maxKm,
                    fuelType = filter.fuelType,
                    transmission = filter.transmission,
                    damageStatus = filter.damageStatus,
                    tradeInOnly = filter.tradeInOnly,
                    city = filter.city,
                    notifyEnabled = notifyEnabled
                )
                val res = api.createSavedSearch(req)
                if (res.success) {
                    fetchSavedSearches()
                    onResult(true, res.message ?: "Arama kaydedildi.")
                } else {
                    onResult(false, res.message ?: "Arama kaydedilemedi.")
                }
            } catch (e: Exception) {
                onResult(false, extractError(e))
            }
        }
    }

    fun toggleSavedSearchNotify(
        id: String,
        enabled: Boolean,
        onResult: (Boolean, String) -> Unit = { _, _ -> }
    ) {
        viewModelScope.launch {
            try {
                val res = api.updateSavedSearch(id, UpdateSavedSearchRequest(notifyEnabled = enabled))
                if (res.success) {
                    fetchSavedSearches()
                    onResult(true, if (enabled) "Bildirim açıldı." else "Bildirim kapatıldı.")
                } else {
                    onResult(false, res.message ?: "Güncellenemedi.")
                }
            } catch (e: Exception) {
                onResult(false, extractError(e))
            }
        }
    }

    fun deleteSavedSearch(
        id: String,
        onResult: (Boolean, String) -> Unit = { _, _ -> }
    ) {
        viewModelScope.launch {
            try {
                val res = api.deleteSavedSearch(id)
                if (res.success) {
                    _savedSearches.value = _savedSearches.value.filterNot { it.id == id }
                    onResult(true, "Kayıtlı arama silindi.")
                } else {
                    onResult(false, res.message ?: "Silinemedi.")
                }
            } catch (e: Exception) {
                onResult(false, extractError(e))
            }
        }
    }

    // --- YAN YANA ARAÇ KARŞILAŞTIRMA ---
    fun toggleCompareVehicle(vehicle: Vehicle): String {
        val current = _compareVehicles.value
        return if (current.any { it.id == vehicle.id }) {
            _compareVehicles.value = current.filterNot { it.id == vehicle.id }
            "${vehicle.brand} ${vehicle.seriesModel} karşılaştırmadan çıkarıldı."
        } else if (current.size >= 3) {
            "En fazla 3 araç yan yana karşılaştırabilirsiniz."
        } else {
            _compareVehicles.value = current + vehicle
            "${vehicle.brand} ${vehicle.seriesModel} karşılaştırmaya eklendi (${current.size + 1}/3)."
        }
    }

    fun removeCompareVehicle(vehicleId: String) {
        _compareVehicles.value = _compareVehicles.value.filterNot { it.id == vehicleId }
    }

    fun clearCompareVehicles() {
        _compareVehicles.value = emptyList()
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
