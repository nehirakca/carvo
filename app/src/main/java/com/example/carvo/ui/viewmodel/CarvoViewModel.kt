package com.example.carvo.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.carvo.data.api.RetrofitClient
import com.example.carvo.data.model.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class CarvoViewModel : ViewModel() {

    // Oturum & Kullanıcı Rolü (Varsayılan olarak ADMIN ile başlar)
    private val _currentUser = MutableStateFlow<User?>(
        User(
            id = "admin-1",
            fullName = "Nazife Boharalı (Yönetici)",
            email = "admin@carvo.com",
            phone = "05321112233",
            role = "ADMIN",
            branchId = "CRV-MERKEZ-01",
            avatarUrl = null,
            createdAt = null
        )
    )
    val currentUser: StateFlow<User?> = _currentUser.asStateFlow()

    // 1. Araç Portföyü State
    private val _vehicles = MutableStateFlow<List<Vehicle>>(emptyList())
    val vehicles: StateFlow<List<Vehicle>> = _vehicles.asStateFlow()

    private val _isLoadingVehicles = MutableStateFlow(false)
    val isLoadingVehicles: StateFlow<Boolean> = _isLoadingVehicles.asStateFlow()

    private val _portfolioStatusFilter = MutableStateFlow("ALL")
    val portfolioStatusFilter: StateFlow<String> = _portfolioStatusFilter.asStateFlow()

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

    // 6. Satış Danışmanları State
    private val _consultants = MutableStateFlow<List<User>>(emptyList())
    val consultants: StateFlow<List<User>> = _consultants.asStateFlow()

    init {
        // Oturum aç ve verileri çek
        loginAsAdmin()
    }

    fun login(email: String, pass: String, onResult: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            try {
                val response = RetrofitClient.authApi.login(LoginRequest(email.trim(), pass))
                if (response.success && response.data != null) {
                    RetrofitClient.authToken = response.data.token
                    _currentUser.value = response.data.user
                    loadAllData()
                    onResult(true, "Giriş başarılı. Hoş geldiniz!")
                } else {
                    onResult(false, response.message ?: "Hatalı e-posta veya şifre.")
                }
            } catch (e: Exception) {
                onResult(false, "Bağlantı hatası: ${e.localizedMessage}")
            }
        }
    }

    fun register(request: RegisterRequest, onResult: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            try {
                val response = RetrofitClient.authApi.register(request)
                if (response.success && response.data != null) {
                    RetrofitClient.authToken = response.data.token
                    _currentUser.value = response.data.user
                    loadAllData()
                    onResult(true, "Hesabınız başarıyla oluşturuldu!")
                } else {
                    onResult(false, response.message ?: "Hesap oluşturulamadı.")
                }
            } catch (e: Exception) {
                onResult(false, "Hata: ${e.localizedMessage}")
            }
        }
    }

    fun logout() {
        RetrofitClient.authToken = null
        _currentUser.value = null
    }

    fun fetchConsultants() {
        viewModelScope.launch {
            try {
                val response = RetrofitClient.authApi.getConsultants()
                if (response.success && response.data != null) {
                    _consultants.value = response.data
                }
            } catch (e: Exception) {
                // Fallback mock consultants if network fails
            }
        }
    }

    fun loginAsAdmin() {
        viewModelScope.launch {
            try {
                val response = RetrofitClient.authApi.login(
                    LoginRequest("admin@carvo.com", "admin123")
                )
                if (response.success && response.data != null) {
                    RetrofitClient.authToken = response.data.token
                    _currentUser.value = response.data.user
                }
            } catch (e: Exception) {
                // Emülatör bağlantısı yoksa yerel mock devam eder
            }
            loadAllData()
        }
    }

    fun switchUserRole(newRole: String) {
        val current = _currentUser.value ?: return
        _currentUser.value = current.copy(
            role = newRole,
            fullName = if (newRole == "ADMIN") "Nazife Boharalı (Yönetici)" else "Ahmet Yılmaz (Danışman)"
        )
    }

    fun loadAllData() {
        fetchConsultants()
        fetchVehicles()
        fetchCustomers()
        fetchAppointments()
        fetchContracts()
    }

    // --- ARAÇ PORTFÖYÜ FONKSİYONLARI ---
    fun fetchVehicles(query: String? = null, status: String? = null) {
        viewModelScope.launch {
            _isLoadingVehicles.value = true
            try {
                val response = RetrofitClient.vehicleApi.getVehicles(
                    q = query,
                    status = if (status == "ALL") null else status
                )
                if (response.success && response.data != null) {
                    _vehicles.value = response.data
                }
            } catch (e: Exception) {
                // Ağ hatası durumunda mevcut liste korunur
            } finally {
                _isLoadingVehicles.value = false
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
                    onResult(true, response.message ?: "İlan onaylandı!")
                } else {
                    onResult(false, response.message ?: "Onaylanamadı.")
                }
            } catch (e: Exception) {
                onResult(false, "Bağlantı hatası: ${e.localizedMessage}")
            }
        }
    }

    fun createVehicle(request: CreateVehicleRequest, onResult: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            try {
                val token = RetrofitClient.authToken
                val response = RetrofitClient.vehicleApi.createVehicle(
                    token = token?.let { "Bearer $it" },
                    request = request
                )
                if (response.success) {
                    fetchVehicles()
                    onResult(true, response.message ?: "İlan başarıyla oluşturuldu!")
                } else {
                    onResult(false, response.message ?: "İlan oluşturulamadı.")
                }
            } catch (e: Exception) {
                onResult(false, "Hata oluştu: ${e.localizedMessage}")
            }
        }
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
                _lookupError.value = "Sunucuya bağlanılamadı: ${e.localizedMessage}"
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
            } catch (e: Exception) {
                // Handle or log error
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
                onResult(false, "Hata: ${e.localizedMessage}")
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
            } catch (e: Exception) {
                // Log error
            }
        }
    }

    // --- RANDEVU FONKSİYONLARI ---
    fun fetchAppointments() {
        viewModelScope.launch {
            _isLoadingAppointments.value = true
            try {
                val response = RetrofitClient.appointmentApi.getAppointments()
                if (response.success && response.data != null) {
                    _appointments.value = response.data
                }
            } catch (e: Exception) {
                // Handle error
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
                    onResult(true, response.message ?: "Randevu oluşturuldu!")
                } else {
                    onResult(false, response.message ?: "Randevu kaydedilemedi.")
                }
            } catch (e: Exception) {
                onResult(false, "Randevu hatası: ${e.localizedMessage}")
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
            } catch (e: Exception) {
                // Handle error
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
                    fetchVehicles() // Araç statüsü de güncellendiği için yenile
                    onResult(true, response.message ?: "Sözleşme başarıyla oluşturuldu!", response.data)
                } else {
                    onResult(false, response.message ?: "Sözleşme oluşturulamadı.", null)
                }
            } catch (e: Exception) {
                onResult(false, "Sözleşme hatası: ${e.localizedMessage}", null)
            }
        }
    }
}
