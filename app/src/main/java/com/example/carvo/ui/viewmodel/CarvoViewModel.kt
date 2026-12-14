package com.example.carvo.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.carvo.data.api.NetworkConfig
import com.example.carvo.data.api.RetrofitClient
import com.example.carvo.data.api.ServerMode
import com.example.carvo.data.local.DraftListingManager
import com.example.carvo.data.local.DraftVehicleListing
import com.example.carvo.data.local.SessionManager
import com.example.carvo.data.model.*
import com.example.carvo.data.util.PhotoHelper
import com.google.gson.Gson
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.io.IOException

class CarvoViewModel(application: Application) : AndroidViewModel(application) {

    private val sessionManager = SessionManager(application)
    private val draftManager = DraftListingManager(application)
    private val gson = Gson()

    init {
        RetrofitClient.init(application)
    }

    // 0. Oturum & Ağ Durumu (Varsayılan null -> zorunlu LoginScreen)
    private val _currentUser = MutableStateFlow<User?>(null)
    val currentUser: StateFlow<User?> = _currentUser.asStateFlow()

    private val _authChecked = MutableStateFlow(false)
    val authChecked: StateFlow<Boolean> = _authChecked.asStateFlow()

    private val _serverMode = MutableStateFlow(NetworkConfig.getMode())
    val serverMode: StateFlow<ServerMode> = _serverMode.asStateFlow()

    private val _serverUrl = MutableStateFlow(NetworkConfig.getBaseUrl())
    val serverUrl: StateFlow<String> = _serverUrl.asStateFlow()

    private val _lastNetworkError = MutableStateFlow<String?>(null)
    val lastNetworkError: StateFlow<String?> = _lastNetworkError.asStateFlow()

    // 1. Araç Portföyü & KPI State
    private val _vehicles = MutableStateFlow<List<Vehicle>>(emptyList())
    val vehicles: StateFlow<List<Vehicle>> = _vehicles.asStateFlow()

    private val _isLoadingVehicles = MutableStateFlow(false)
    val isLoadingVehicles: StateFlow<Boolean> = _isLoadingVehicles.asStateFlow()

    private val _portfolioStatusFilter = MutableStateFlow("ALL")
    val portfolioStatusFilter: StateFlow<String> = _portfolioStatusFilter.asStateFlow()

    private val _portfolioKpi = MutableStateFlow<PortfolioKpi?>(null)
    val portfolioKpi: StateFlow<PortfolioKpi?> = _portfolioKpi.asStateFlow()

    // 1.1 Yerel İlan Taslakları (Offline Drafts)
    private val _draftListings = MutableStateFlow<List<DraftVehicleListing>>(draftManager.getDrafts())
    val draftListings: StateFlow<List<DraftVehicleListing>> = _draftListings.asStateFlow()

    // 1.2 Satış Kapanışı -> Sözleşme Hazırla Ön-Doldurma Taslağı
    data class PendingContractDraft(
        val vehicleId: String,
        val buyerName: String,
        val buyerPhone: String? = null,
        val contractPrice: Double,
        val notaryNote: String? = null
    )

    private val _pendingContractDraft = MutableStateFlow<PendingContractDraft?>(null)
    val pendingContractDraft: StateFlow<PendingContractDraft?> = _pendingContractDraft.asStateFlow()

    fun setPendingContractDraft(draft: PendingContractDraft) {
        _pendingContractDraft.value = draft
    }

    fun clearPendingContractDraft() {
        _pendingContractDraft.value = null
    }

    // 2. Plaka & Şasi Sorgulama State
    private val _lookupResult = MutableStateFlow<VehicleLookupResult?>(null)
    val lookupResult: StateFlow<VehicleLookupResult?> = _lookupResult.asStateFlow()

    private val _isLookupLoading = MutableStateFlow(false)
    val isLookupLoading: StateFlow<Boolean> = _isLookupLoading.asStateFlow()

    private val _lookupError = MutableStateFlow<String?>(null)
    val lookupError: StateFlow<String?> = _lookupError.asStateFlow()

    // 3. Müşteriler CRM State
    private val _customers = MutableStateFlow<List<Customer>>(emptyList())
    val customers: StateFlow<List<Customer>> = _customers.asStateFlow()

    private val _isLoadingCustomers = MutableStateFlow(false)
    val isLoadingCustomers: StateFlow<Boolean> = _isLoadingCustomers.asStateFlow()

    // 4. Randevular State
    private val _appointments = MutableStateFlow<List<Appointment>>(emptyList())
    val appointments: StateFlow<List<Appointment>> = _appointments.asStateFlow()

    private val _isLoadingAppointments = MutableStateFlow(false)
    val isLoadingAppointments: StateFlow<Boolean> = _isLoadingAppointments.asStateFlow()

    // 5. Sözleşmeler State
    private val _contracts = MutableStateFlow<List<Contract>>(emptyList())
    val contracts: StateFlow<List<Contract>> = _contracts.asStateFlow()

    private val _isLoadingContracts = MutableStateFlow(false)
    val isLoadingContracts: StateFlow<Boolean> = _isLoadingContracts.asStateFlow()

    // 6. Danışmanlar & Personel Yönetimi State
    private val _consultants = MutableStateFlow<List<User>>(emptyList())
    val consultants: StateFlow<List<User>> = _consultants.asStateFlow()

    private val _staffUsers = MutableStateFlow<List<User>>(emptyList())
    val staffUsers: StateFlow<List<User>> = _staffUsers.asStateFlow()

    // 7. Favoriler & Bildirimler State
    private val _favoriteIds = MutableStateFlow<Set<String>>(emptySet())
    val favoriteIds: StateFlow<Set<String>> = _favoriteIds.asStateFlow()

    private val _notifications = MutableStateFlow<List<AppNotification>>(emptyList())
    val notifications: StateFlow<List<AppNotification>> = _notifications.asStateFlow()

    private val _reportSummary = MutableStateFlow<ReportSummary?>(null)
    val reportSummary: StateFlow<ReportSummary?> = _reportSummary.asStateFlow()

    // 8. Geliştirici 2 Modülleri State
    private val _valuationResult = MutableStateFlow<ValuationResult?>(null)
    val valuationResult: StateFlow<ValuationResult?> = _valuationResult.asStateFlow()

    private val _loanSimulation = MutableStateFlow<LoanSimulation?>(null)
    val loanSimulation: StateFlow<LoanSimulation?> = _loanSimulation.asStateFlow()

    private val _salesAnalytics = MutableStateFlow<SalesAnalytics?>(null)
    val salesAnalytics: StateFlow<SalesAnalytics?> = _salesAnalytics.asStateFlow()

    private val _marketAnalytics = MutableStateFlow<MarketAnalytics?>(null)
    val marketAnalytics: StateFlow<MarketAnalytics?> = _marketAnalytics.asStateFlow()

    private val _archiveSummary = MutableStateFlow<ArchiveSummary?>(null)
    val archiveSummary: StateFlow<ArchiveSummary?> = _archiveSummary.asStateFlow()

    // --- HATA AYIKLAMA YARDIMCISI ---
    private fun extractErrorMessage(e: Exception): String {
        return when (e) {
            is HttpException -> {
                val raw = try {
                    e.response()?.errorBody()?.string()
                } catch (_: Exception) {
                    null
                }
                val parsed = if (!raw.isNullOrBlank()) {
                    try {
                        gson.fromJson(raw, ApiResponse::class.java)?.message
                    } catch (_: Exception) {
                        null
                    }
                } else null
                parsed ?: "Sunucu hatası (HTTP ${e.code()})"
            }
            is IOException -> {
                "Sunucuya bağlanılamadı (${NetworkConfig.getBaseUrl()}). Backend sunucusunun çalıştığından ve ağ ayarlarının doğru olduğundan emin olun."
            }
            else -> e.localizedMessage ?: "Beklenmeyen bir hata oluştu."
        }
    }

    // --- OTURUM KONTROLÜ & KİMLİK DOĞRULAMA ---
    suspend fun checkSavedSession(): Boolean {
        val savedToken = sessionManager.getToken()
        val savedUser = sessionManager.getUser()

        if (savedToken.isNullOrBlank()) {
            RetrofitClient.authToken = null
            _currentUser.value = null
            _authChecked.value = true
            return false
        }

        RetrofitClient.authToken = savedToken
        return try {
            val response = RetrofitClient.authApi.getMe("Bearer $savedToken")
            if (response.success && response.data != null) {
                sessionManager.saveSession(savedToken, response.data)
                _currentUser.value = response.data
                _lastNetworkError.value = null
                loadAllData()
                _authChecked.value = true
                true
            } else {
                logout()
                _authChecked.value = true
                false
            }
        } catch (e: HttpException) {
            if (e.code() == 401 || e.code() == 403) {
                logout()
                _authChecked.value = true
                false
            } else if (savedUser != null) {
                _currentUser.value = savedUser
                _authChecked.value = true
                true
            } else {
                _authChecked.value = true
                false
            }
        } catch (e: Exception) {
            // Ağ kapalıysa ama kayıtlı kullanıcı varsa offline devam edebilir
            if (savedUser != null) {
                _currentUser.value = savedUser
                _lastNetworkError.value = extractErrorMessage(e)
                _authChecked.value = true
                true
            } else {
                _authChecked.value = true
                false
            }
        }
    }

    fun login(email: String, pass: String, onResult: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            try {
                val response = RetrofitClient.authApi.login(LoginRequest(email.trim(), pass))
                if (response.success && response.data != null) {
                    val token = response.data.token
                    val user = response.data.user
                    RetrofitClient.authToken = token
                    sessionManager.saveSession(token, user)
                    _currentUser.value = user
                    _lastNetworkError.value = null
                    loadAllData()
                    onResult(true, "Giriş başarılı. Hoş geldiniz, ${user.fullName}!")
                } else {
                    onResult(false, response.message ?: "Hatalı e-posta veya şifre.")
                }
            } catch (e: Exception) {
                onResult(false, extractErrorMessage(e))
            }
        }
    }

    fun register(request: RegisterRequest, onResult: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            try {
                val response = RetrofitClient.authApi.register(request)
                if (response.success && response.data != null) {
                    val token = response.data.token
                    val user = response.data.user
                    RetrofitClient.authToken = token
                    sessionManager.saveSession(token, user)
                    _currentUser.value = user
                    _lastNetworkError.value = null
                    loadAllData()
                    onResult(true, "Hesabınız başarıyla oluşturuldu!")
                } else {
                    onResult(false, response.message ?: "Hesap oluşturulamadı.")
                }
            } catch (e: Exception) {
                onResult(false, extractErrorMessage(e))
            }
        }
    }

    fun logout() {
        RetrofitClient.authToken = null
        sessionManager.clearSession()
        _currentUser.value = null
        _vehicles.value = emptyList()
        _customers.value = emptyList()
        _appointments.value = emptyList()
        _contracts.value = emptyList()
        _portfolioKpi.value = null
        _favoriteIds.value = emptySet()
        _notifications.value = emptyList()
    }

    fun updateProfile(
        context: android.content.Context,
        fullName: String,
        email: String,
        phone: String?,
        localAvatarUri: String? = null,
        removeAvatar: Boolean = false,
        onResult: (Boolean, String) -> Unit
    ) {
        viewModelScope.launch {
            try {
                val avatarBase64 = if (!removeAvatar && !localAvatarUri.isNullOrBlank()) {
                    com.example.carvo.data.util.PhotoHelper.encodeUriToBase64Jpeg(
                        context = context.applicationContext,
                        uriString = localAvatarUri,
                        maxDimension = 512
                    )
                } else null

                val res = RetrofitClient.authApi.updateProfile(
                    UpdateProfileRequest(
                        fullName = fullName.trim(),
                        email = email.trim(),
                        phone = phone?.trim(),
                        avatarBase64 = avatarBase64,
                        removeAvatar = if (removeAvatar) true else null
                    )
                )
                if (res.success && res.data != null) {
                    val token = sessionManager.getToken() ?: RetrofitClient.authToken
                    if (!token.isNullOrBlank()) {
                        sessionManager.saveSession(token, res.data)
                    }
                    _currentUser.value = res.data
                    onResult(true, res.message ?: "Profil bilgileriniz güncellendi")
                } else {
                    onResult(false, res.message ?: "Profil güncellenemedi")
                }
            } catch (e: Exception) {
                onResult(false, extractErrorMessage(e))
            }
        }
    }

    // --- AĞ YAPILANDIRMASI ---
    fun updateServerConfig(mode: ServerMode, customUrl: String) {
        NetworkConfig.setConfig(mode, customUrl)
        _serverMode.value = NetworkConfig.getMode()
        _serverUrl.value = NetworkConfig.getBaseUrl()
        _lastNetworkError.value = null
    }

    fun testServerConnection(urlToTest: String, onResult: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            try {
                val res = RetrofitClient.testUrlClient(urlToTest).checkHealth()
                if (res.status == "UP") {
                    onResult(true, "Bağlantı başarılı! Veritabanı: ${res.database ?: "CONNECTED"} (v${res.version ?: "2.0"})")
                } else {
                    onResult(false, "Sunucu yanıt verdi ancak durum beklenmedik: ${res.status}")
                }
            } catch (e: Exception) {
                onResult(false, "Bağlanılamadı: ${e.localizedMessage ?: "Zaman aşımı"}")
            }
        }
    }

    fun loadAllData() {
        val role = _currentUser.value?.role ?: return
        fetchConsultants()
        fetchVehicles()
        fetchAppointments()
        fetchFavorites()
        fetchNotifications()
        fetchReportSummary()
        if (role == "ADMIN") {
            fetchPortfolioKpi()
            fetchCustomers()
            fetchContracts()
            fetchStaffUsers()
        } else if (role == "CONSULTANT") {
            fetchCustomers()
            fetchContracts()
        }
    }

    // --- ARAÇ PORTFÖYÜ & KPI FONKSİYONLARI ---
    fun fetchVehicles(query: String? = null, status: String? = null) {
        viewModelScope.launch {
            _isLoadingVehicles.value = true
            try {
                val effectiveStatus = status ?: _portfolioStatusFilter.value
                val response = RetrofitClient.portfolioApi.getPortfolio(
                    q = query,
                    status = if (effectiveStatus == "ALL") null else effectiveStatus
                )
                if (response.success && response.data != null) {
                    _vehicles.value = response.data.vehicles
                    if (response.data.kpi != null) {
                        _portfolioKpi.value = response.data.kpi
                    }
                    _lastNetworkError.value = null
                }
            } catch (e: Exception) {
                _lastNetworkError.value = extractErrorMessage(e)
            } finally {
                _isLoadingVehicles.value = false
            }
        }
    }

    fun fetchReportSummary() {
        if (RetrofitClient.authToken == null) return
        viewModelScope.launch {
            try {
                val res = RetrofitClient.extrasApi.getReportsSummary()
                if (res.success && res.data != null) {
                    _reportSummary.value = res.data
                }
            } catch (_: Exception) {
            }
        }
    }

    fun fetchPortfolioKpi() {
        if (_currentUser.value?.role != "ADMIN") return
        viewModelScope.launch {
            try {
                val res = RetrofitClient.vehicleApi.getPortfolioKpi()
                if (res.success && res.data != null) {
                    _portfolioKpi.value = res.data
                }
            } catch (_: Exception) {
            }
        }
    }

    fun filterPortfolioByStatus(status: String) {
        _portfolioStatusFilter.value = status
        fetchVehicles(status = status)
    }

    fun approveVehicle(vehicleId: String, onResult: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            try {
                val token = RetrofitClient.authToken ?: ""
                val response = RetrofitClient.vehicleApi.approveVehicle(
                    token = "Bearer $token",
                    id = vehicleId
                )
                if (response.success) {
                    fetchVehicles()
                    fetchPortfolioKpi()
                    onResult(true, response.message ?: "İlan onaylandı!")
                } else {
                    onResult(false, response.message ?: "Onaylanamadı.")
                }
            } catch (e: Exception) {
                onResult(false, extractErrorMessage(e))
            }
        }
    }

    fun createVehicleWithPhotos(
        request: CreateVehicleRequest,
        photoUris: List<String>,
        selectedCoverIndex: Int,
        onResult: (success: Boolean, isNetworkError: Boolean, message: String) -> Unit
    ) {
        viewModelScope.launch {
            try {
                val uploadedUrls = mutableListOf<String>()
                for (uriStr in photoUris) {
                    if (uriStr.startsWith("http://") || uriStr.startsWith("https://") || uriStr.startsWith("/uploads/")) {
                        uploadedUrls.add(uriStr)
                    } else {
                        val b64 = PhotoHelper.encodeUriToBase64Jpeg(getApplication(), uriStr)
                        if (b64 != null) {
                            val uploadRes = RetrofitClient.vehicleApi.uploadPhoto(UploadPhotoRequest(imageBase64 = b64))
                            if (uploadRes.success && uploadRes.data != null) {
                                uploadedUrls.add(uploadRes.data.url)
                            }
                        }
                    }
                }

                val finalCover = uploadedUrls.getOrNull(selectedCoverIndex)
                    ?: uploadedUrls.firstOrNull()
                    ?: request.coverImageUrl
                val finalImagesJson = if (uploadedUrls.isNotEmpty()) gson.toJson(uploadedUrls) else request.imagesJson

                val finalReq = request.copy(
                    coverImageUrl = finalCover,
                    imagesJson = finalImagesJson
                )

                val token = RetrofitClient.authToken
                val response = RetrofitClient.vehicleApi.createVehicle(
                    token = token?.let { "Bearer $it" },
                    request = finalReq
                )

                if (response.success) {
                    _lastNetworkError.value = null
                    fetchVehicles()
                    fetchPortfolioKpi()
                    onResult(true, false, response.message ?: "İlan başarıyla oluşturuldu!")
                } else {
                    onResult(false, false, response.message ?: "İlan oluşturulamadı.")
                }
            } catch (e: Exception) {
                val isNetErr = e is IOException
                val msg = extractErrorMessage(e)
                if (isNetErr) {
                    _lastNetworkError.value = msg
                    _draftListings.value = draftManager.saveDraft(request, photoUris, msg)
                }
                onResult(false, isNetErr, msg)
            }
        }
    }

    fun retryDraftListing(draft: DraftVehicleListing, onResult: (Boolean, String) -> Unit) {
        createVehicleWithPhotos(
            request = draft.request,
            photoUris = draft.localPhotoUris,
            selectedCoverIndex = 0
        ) { success, _, msg ->
            if (success) {
                _draftListings.value = draftManager.removeDraft(draft.id)
            }
            onResult(success, msg)
        }
    }

    fun deleteDraftListing(draftId: String) {
        _draftListings.value = draftManager.removeDraft(draftId)
    }

    fun addVehicleExpense(
        vehicleId: String,
        category: String,
        amount: Double,
        description: String?,
        onResult: (Boolean, String) -> Unit
    ) {
        viewModelScope.launch {
            try {
                val res = RetrofitClient.portfolioApi.addExpense(
                    vehicleId,
                    CreateExpenseRequest(category, amount, description)
                )
                if (res.success && res.data != null) {
                    updateVehicleInList(res.data)
                    fetchPortfolioKpi()
                    onResult(true, res.message ?: "Masraf eklendi")
                } else {
                    onResult(false, res.message ?: "Masraf eklenemedi")
                }
            } catch (e: Exception) {
                onResult(false, extractErrorMessage(e))
            }
        }
    }

    fun updateVehiclePrice(
        vehicleId: String,
        newPrice: Double,
        onResult: (Boolean, String) -> Unit
    ) {
        viewModelScope.launch {
            try {
                val res = RetrofitClient.vehicleApi.updatePrice(vehicleId, UpdatePriceRequest(newPrice))
                if (res.success && res.data != null) {
                    updateVehicleInList(res.data)
                    fetchPortfolioKpi()
                    onResult(true, res.message ?: "Fiyat güncellendi")
                } else {
                    onResult(false, res.message ?: "Fiyat güncellenemedi")
                }
            } catch (e: Exception) {
                onResult(false, extractErrorMessage(e))
            }
        }
    }

    fun updateVehicleStatus(
        vehicleId: String,
        status: String,
        depositAmount: Double? = null,
        depositNote: String? = null,
        onResult: (Boolean, String) -> Unit
    ) {
        viewModelScope.launch {
            try {
                val res = RetrofitClient.vehicleApi.updateStatus(
                    vehicleId,
                    UpdateVehicleStatusRequest(status, depositAmount, depositNote)
                )
                if (res.success && res.data != null) {
                    updateVehicleInList(res.data)
                    fetchPortfolioKpi()
                    onResult(true, res.message ?: "Durum güncellendi")
                } else {
                    onResult(false, res.message ?: "Durum güncellenemedi")
                }
            } catch (e: Exception) {
                onResult(false, extractErrorMessage(e))
            }
        }
    }

    fun closeVehicleSale(
        vehicleId: String,
        request: CloseSaleRequest,
        onResult: (Boolean, String) -> Unit
    ) {
        viewModelScope.launch {
            try {
                val res = RetrofitClient.portfolioApi.closeSale(vehicleId, request)
                if (res.success && res.data != null) {
                    fetchVehicles()
                    fetchPortfolioKpi()
                    fetchReportSummary()
                    onResult(true, res.message ?: "Satış başarıyla kapatıldı!")
                } else {
                    onResult(false, res.message ?: "Satış kapatılamadı")
                }
            } catch (e: Exception) {
                onResult(false, extractErrorMessage(e))
            }
        }
    }

    private fun updateVehicleInList(updated: Vehicle) {
        _vehicles.value = _vehicles.value.map { if (it.id == updated.id) updated else it }
    }

    // --- SORGULAMA FONKSİYONLARI ---
    fun lookupVehicle(plate: String?, vin: String?) {
        viewModelScope.launch {
            _isLookupLoading.value = true
            _lookupError.value = null
            _lookupResult.value = null
            try {
                val response = RetrofitClient.vehicleApi.lookupVehicle(plate = plate, vin = vin)
                if (response.success && response.data != null) {
                    _lookupResult.value = response.data
                } else {
                    _lookupError.value = response.message ?: "Sorgulama sonucuna ulaşılamadı."
                }
            } catch (e: Exception) {
                _lookupError.value = extractErrorMessage(e)
            } finally {
                _isLookupLoading.value = false
            }
        }
    }

    fun clearLookup() {
        _lookupResult.value = null
        _lookupError.value = null
    }

    // --- MÜŞTERİ CRM FONKSİYONLARI ---
    fun fetchCustomers(search: String? = null) {
        viewModelScope.launch {
            _isLoadingCustomers.value = true
            try {
                val response = RetrofitClient.crmApi.getCustomers(search = search)
                if (response.success && response.data != null) {
                    _customers.value = response.data
                }
            } catch (_: Exception) {
            } finally {
                _isLoadingCustomers.value = false
            }
        }
    }

    fun createCustomer(request: CreateCustomerRequest, onResult: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            try {
                val token = RetrofitClient.authToken
                val response = RetrofitClient.crmApi.createCustomer(
                    token = token?.let { "Bearer $it" },
                    request = request
                )
                if (response.success) {
                    fetchCustomers()
                    onResult(true, response.message ?: "Müşteri kaydedildi!")
                } else {
                    onResult(false, response.message ?: "Müşteri kaydedilemedi.")
                }
            } catch (e: Exception) {
                onResult(false, extractErrorMessage(e))
            }
        }
    }

    fun updateCustomerLeadStatus(customerId: String, newStatus: String) {
        viewModelScope.launch {
            try {
                val response = RetrofitClient.crmApi.updateCustomerStatus(
                    id = customerId,
                    body = mapOf("lead_status" to newStatus)
                )
                if (response.success) {
                    fetchCustomers()
                }
            } catch (_: Exception) {
            }
        }
    }

    // --- RANDEVU FONKSİYONLARI ---
    fun fetchAppointments() {
        viewModelScope.launch {
            _isLoadingAppointments.value = true
            try {
                val response = if (_currentUser.value?.role == "ADMIN") {
                    RetrofitClient.appointmentApi.getAdminAppointments()
                } else {
                    RetrofitClient.appointmentApi.getAppointments()
                }
                if (response.success && response.data != null) {
                    _appointments.value = response.data
                }
            } catch (_: Exception) {
            } finally {
                _isLoadingAppointments.value = false
            }
        }
    }

    fun createAppointment(request: CreateAppointmentRequest, onResult: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            try {
                val token = RetrofitClient.authToken
                val response = RetrofitClient.appointmentApi.createAppointment(
                    token = token?.let { "Bearer $it" },
                    request = request
                )
                if (response.success) {
                    fetchAppointments()
                    fetchNotifications()
                    onResult(true, response.message ?: "Randevu oluşturuldu!")
                } else {
                    onResult(false, response.message ?: "Randevu kaydedilemedi.")
                }
            } catch (e: Exception) {
                onResult(false, extractErrorMessage(e))
            }
        }
    }

    fun updateAppointment(
        appointmentId: String,
        status: String? = null,
        consultantId: String? = null,
        notes: String? = null,
        onResult: (Boolean, String) -> Unit
    ) {
        viewModelScope.launch {
            try {
                val req = UpdateAppointmentRequest(status, consultantId, notes)
                val res = if (_currentUser.value?.role == "ADMIN") {
                    RetrofitClient.appointmentApi.updateAdminAppointment(appointmentId, req)
                } else {
                    RetrofitClient.appointmentApi.updateAppointment(appointmentId, req)
                }
                if (res.success) {
                    fetchAppointments()
                    fetchNotifications()
                    fetchReportSummary()
                    onResult(true, res.message ?: "Randevu güncellendi")
                } else {
                    onResult(false, res.message ?: "Randevu güncellenemedi")
                }
            } catch (e: Exception) {
                onResult(false, extractErrorMessage(e))
            }
        }
    }

    // --- DANIŞMAN & PERSONEL FONKSİYONLARI ---
    fun fetchConsultants() {
        viewModelScope.launch {
            try {
                val response = RetrofitClient.authApi.getConsultants()
                if (response.success && response.data != null) {
                    _consultants.value = response.data
                }
            } catch (_: Exception) {
            }
        }
    }

    fun fetchStaffUsers() {
        if (_currentUser.value?.role != "ADMIN") return
        viewModelScope.launch {
            try {
                val response = RetrofitClient.authApi.getAllUsers()
                if (response.success && response.data != null) {
                    _staffUsers.value = response.data
                }
            } catch (_: Exception) {
            }
        }
    }

    fun createStaffUser(request: RegisterRequest, onResult: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            try {
                val response = RetrofitClient.authApi.createStaff(request)
                if (response.success) {
                    fetchStaffUsers()
                    fetchConsultants()
                    onResult(true, response.message ?: "Personel eklendi")
                } else {
                    onResult(false, response.message ?: "Personel eklenemedi")
                }
            } catch (e: Exception) {
                onResult(false, extractErrorMessage(e))
            }
        }
    }

    // --- SÖZLEŞME FONKSİYONLARI ---
    fun fetchContracts() {
        viewModelScope.launch {
            _isLoadingContracts.value = true
            try {
                val response = RetrofitClient.contractApi.getContracts()
                if (response.success && response.data != null) {
                    _contracts.value = response.data
                }
            } catch (_: Exception) {
            } finally {
                _isLoadingContracts.value = false
            }
        }
    }

    fun createContract(request: CreateContractRequest, onResult: (Boolean, String, Contract?) -> Unit) {
        viewModelScope.launch {
            try {
                val response = RetrofitClient.contractApi.createContract(request)
                if (response.success && response.data != null) {
                    fetchContracts()
                    fetchVehicles()
                    fetchPortfolioKpi()
                    onResult(true, response.message ?: "Sözleşme başarıyla oluşturuldu!", response.data)
                } else {
                    onResult(false, response.message ?: "Sözleşme oluşturulamadı.", null)
                }
            } catch (e: Exception) {
                onResult(false, extractErrorMessage(e), null)
            }
        }
    }

    // --- FAVORİLER & BİLDİRİMLER ---
    fun fetchFavorites() {
        if (RetrofitClient.authToken == null) return
        viewModelScope.launch {
            try {
                val res = RetrofitClient.extrasApi.getFavorites()
                if (res.success && res.data != null) {
                    _favoriteIds.value = res.data.toSet()
                }
            } catch (_: Exception) {
            }
        }
    }

    fun toggleFavorite(vehicleId: String, onResult: ((Boolean, String) -> Unit)? = null) {
        viewModelScope.launch {
            try {
                val res = RetrofitClient.extrasApi.toggleFavorite(FavoriteToggleRequest(vehicleId))
                if (res.success && res.data != null) {
                    _favoriteIds.value = res.data.vehicleIds.toSet()
                    onResult?.invoke(true, res.message ?: "Favoriler güncellendi")
                } else {
                    onResult?.invoke(false, res.message ?: "Favori güncellenemedi")
                }
            } catch (e: Exception) {
                onResult?.invoke(false, extractErrorMessage(e))
            }
        }
    }

    fun fetchNotifications() {
        if (RetrofitClient.authToken == null) return
        viewModelScope.launch {
            try {
                val res = RetrofitClient.extrasApi.getNotifications()
                if (res.success && res.data != null) {
                    _notifications.value = res.data
                }
            } catch (_: Exception) {
            }
        }
    }

    fun markNotificationRead(id: String) {
        viewModelScope.launch {
            try {
                RetrofitClient.extrasApi.markNotificationRead(id)
                _notifications.value = _notifications.value.map {
                    if (it.id == id) it.copy(isRead = true) else it
                }
            } catch (_: Exception) {
            }
        }
    }

    fun markAllNotificationsRead() {
        viewModelScope.launch {
            try {
                RetrofitClient.extrasApi.markAllNotificationsRead()
                _notifications.value = _notifications.value.map { it.copy(isRead = true) }
            } catch (_: Exception) {
            }
        }
    }

    // --- GELİŞTİRİCİ 2 MODÜLLERİ ---
    fun calculateValuation(
        brand: String,
        model: String,
        year: Int,
        km: Int,
        damage: String,
        onResult: (Boolean, String) -> Unit
    ) {
        viewModelScope.launch {
            try {
                val res = RetrofitClient.dev2Api.calculateValuation(
                    ValuationRequest(brand, model, year, km, damage)
                )
                if (res.success && res.data != null) {
                    _valuationResult.value = res.data
                    onResult(true, res.message ?: "Değerleme hesaplandı")
                } else {
                    onResult(false, res.message ?: "Hesaplanamadı")
                }
            } catch (e: Exception) {
                onResult(false, extractErrorMessage(e))
            }
        }
    }

    fun simulateLoan(
        price: Double,
        downPayment: Double,
        termMonths: Int,
        interestRate: Double,
        onResult: (Boolean, String) -> Unit
    ) {
        viewModelScope.launch {
            try {
                val res = RetrofitClient.dev2Api.simulateLoan(
                    LoanRequest(price, downPayment, termMonths, interestRate)
                )
                if (res.success && res.data != null) {
                    _loanSimulation.value = res.data
                    onResult(true, res.message ?: "Kredi planı hazır")
                } else {
                    onResult(false, res.message ?: "Simüle edilemedi")
                }
            } catch (e: Exception) {
                onResult(false, extractErrorMessage(e))
            }
        }
    }

    fun sendAiMessage(message: String, onResult: (AiChatResponse?, String?) -> Unit) {
        viewModelScope.launch {
            try {
                val res = RetrofitClient.dev2Api.advisorChat(AiChatRequest(message))
                if (res.success && res.data != null) {
                    onResult(res.data, null)
                } else {
                    onResult(null, res.message ?: "Yanıt alınamadı")
                }
            } catch (e: Exception) {
                onResult(null, extractErrorMessage(e))
            }
        }
    }

    fun fetchSalesAnalytics() {
        viewModelScope.launch {
            try {
                val res = RetrofitClient.dev2Api.getSalesAnalytics()
                if (res.success && res.data != null) {
                    _salesAnalytics.value = res.data
                }
            } catch (_: Exception) {
            }
        }
    }

    fun fetchMarketAnalytics() {
        viewModelScope.launch {
            try {
                val res = RetrofitClient.dev2Api.getMarketAnalytics()
                if (res.success && res.data != null) {
                    _marketAnalytics.value = res.data
                }
            } catch (_: Exception) {
            }
        }
    }

    fun fetchArchive() {
        viewModelScope.launch {
            try {
                val res = RetrofitClient.dev2Api.getArchive()
                if (res.success && res.data != null) {
                    _archiveSummary.value = res.data
                }
            } catch (_: Exception) {
            }
        }
    }
}
