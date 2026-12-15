package com.example.carvo.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.carvo.data.model.TradeInOfferDto
import com.example.carvo.data.model.TradeInStaffListResponse
import com.example.carvo.data.model.TradeInSubmitRequest
import com.example.carvo.data.model.Vehicle
import com.example.carvo.data.repository.TradeInRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Calendar

data class TradeInFormState(
    val offerType: String = "TRADE_IN", // "TRADE_IN" | "SELL"
    val brand: String = "",
    val seriesModel: String = "",
    val year: String = "2022",
    val km: String = "",
    val fuelType: String = "Benzin",
    val transmission: String = "Otomatik",
    val plate: String = "",
    val tramerAmount: String = "0",
    val replacedParts: Set<String> = emptySet(),
    val paintedParts: Set<String> = emptySet(),
    val expectedPrice: String = "",
    val contactPhone: String = "",
    val damageNotes: String = "",
    val targetVehicle: Vehicle? = null,
    val fieldErrors: Map<String, String> = emptyMap(),
    val isSubmitting: Boolean = false,
    val submitError: String? = null,
    val successMessage: String? = null
) {
    val expectedPriceDouble: Double?
        get() = expectedPrice.trim().toDoubleOrNull()?.takeIf { it > 0 }

    /**
     * Hedef aracın satış fiyatı - Kullanıcının talep ettiği takas bedeli:
     * > 0 => Üzerine Ödenecek Tutar
     * < 0 => Alıcıya Ödenecek Fark
     * = 0 => Birebir Takas (Fark Yok)
     */
    val priceDifference: Double?
        get() {
            val targetPrice = targetVehicle?.price ?: return null
            val offered = expectedPriceDouble ?: return null
            if (offerType != "TRADE_IN") return null
            return targetPrice - offered
        }
}

/**
 * Araç Takas Teklifi Ver + Durum Takibi + Danışman/Yönetici İnceleme ViewModel'i.
 */
class TradeInViewModel(
    private val repository: TradeInRepository = TradeInRepository()
) : ViewModel() {

    private val _formState = MutableStateFlow(TradeInFormState())
    val formState: StateFlow<TradeInFormState> = _formState.asStateFlow()

    private val _myOffers = MutableStateFlow<List<TradeInOfferDto>>(emptyList())
    val myOffers: StateFlow<List<TradeInOfferDto>> = _myOffers.asStateFlow()

    private val _isLoadingMyOffers = MutableStateFlow(false)
    val isLoadingMyOffers: StateFlow<Boolean> = _isLoadingMyOffers.asStateFlow()

    // Yönetici / Danışman inceleme listesi
    private val _staffOffersState = MutableStateFlow(TradeInStaffListResponse())
    val staffOffersState: StateFlow<TradeInStaffListResponse> = _staffOffersState.asStateFlow()

    private val _isLoadingStaffOffers = MutableStateFlow(false)
    val isLoadingStaffOffers: StateFlow<Boolean> = _isLoadingStaffOffers.asStateFlow()

    private val _staffActionLoadingId = MutableStateFlow<String?>(null)
    val staffActionLoadingId: StateFlow<String?> = _staffActionLoadingId.asStateFlow()

    fun setOfferType(type: String) = _formState.update {
        it.copy(offerType = type, fieldErrors = it.fieldErrors - "targetVehicle", submitError = null)
    }

    fun setBrand(value: String) = _formState.update {
        it.copy(brand = value, fieldErrors = it.fieldErrors - "brand", submitError = null)
    }

    fun setSeriesModel(value: String) = _formState.update {
        it.copy(seriesModel = value, fieldErrors = it.fieldErrors - "seriesModel", submitError = null)
    }

    fun setYear(value: String) = _formState.update {
        it.copy(year = value.filter(Char::isDigit).take(4), fieldErrors = it.fieldErrors - "year", submitError = null)
    }

    fun setKm(value: String) = _formState.update {
        it.copy(km = value.filter(Char::isDigit).take(7), fieldErrors = it.fieldErrors - "km", submitError = null)
    }

    fun setFuelType(value: String) = _formState.update { it.copy(fuelType = value) }
    fun setTransmission(value: String) = _formState.update { it.copy(transmission = value) }
    fun setPlate(value: String) = _formState.update { it.copy(plate = value.uppercase()) }

    fun setTramerAmount(value: String) = _formState.update {
        it.copy(tramerAmount = value.filter(Char::isDigit).take(8), fieldErrors = it.fieldErrors - "tramer")
    }

    fun setExpectedPrice(value: String) = _formState.update {
        it.copy(expectedPrice = value.filter(Char::isDigit).take(9), fieldErrors = it.fieldErrors - "expectedPrice", submitError = null)
    }

    fun setContactPhone(value: String) = _formState.update { it.copy(contactPhone = value) }
    fun setDamageNotes(value: String) = _formState.update { it.copy(damageNotes = value) }

    fun setTargetVehicle(vehicle: Vehicle?) = _formState.update {
        it.copy(targetVehicle = vehicle, fieldErrors = it.fieldErrors - "targetVehicle", submitError = null)
    }

    fun initPhoneIfEmpty(phone: String?) {
        if (!phone.isNullOrBlank() && _formState.value.contactPhone.isBlank()) {
            _formState.update { it.copy(contactPhone = phone) }
        }
    }

    fun toggleReplacedPart(part: String) = _formState.update { current ->
        val nextReplaced = if (current.replacedParts.contains(part)) current.replacedParts - part else current.replacedParts + part
        // Aynı parça hem değişen hem boyalı olamaz
        val nextPainted = current.paintedParts - part
        current.copy(replacedParts = nextReplaced, paintedParts = nextPainted)
    }

    fun togglePaintedPart(part: String) = _formState.update { current ->
        val nextPainted = if (current.paintedParts.contains(part)) current.paintedParts - part else current.paintedParts + part
        val nextReplaced = current.replacedParts - part
        current.copy(paintedParts = nextPainted, replacedParts = nextReplaced)
    }

    fun clearSuccessDialog() = _formState.update { it.copy(successMessage = null) }
    fun clearSubmitError() = _formState.update { it.copy(submitError = null) }

    fun validateAndSubmit() {
        val state = _formState.value
        val errors = mutableMapOf<String, String>()
        val currentYear = Calendar.getInstance().get(Calendar.YEAR)

        if (state.brand.trim().length < 2) {
            errors["brand"] = "Lütfen aracınızın markasını girin."
        }
        if (state.seriesModel.trim().isEmpty()) {
            errors["seriesModel"] = "Lütfen model/seri bilgisini girin."
        }

        val parsedYear = state.year.trim().toIntOrNull()
        if (parsedYear == null || parsedYear < 1970 || parsedYear > currentYear + 1) {
            errors["year"] = "Geçerli bir model yılı girin (1970 - ${currentYear + 1})."
        }

        val parsedKm = state.km.trim().toIntOrNull()
        if (state.km.isBlank() || parsedKm == null || parsedKm < 0 || parsedKm > 1_500_000) {
            errors["km"] = "Geçerli bir kilometre girin (0 - 1.500.000 km)."
        }

        val parsedPrice = state.expectedPrice.trim().toDoubleOrNull()
        if (parsedPrice == null || parsedPrice < 50_000 || parsedPrice > 100_000_000) {
            errors["expectedPrice"] = "Geçerli bir tahmini bedel girin (en az 50.000 ₺)."
        }

        val parsedTramer = state.tramerAmount.trim().ifBlank { "0" }.toDoubleOrNull()
        if (parsedTramer == null || parsedTramer < 0) {
            errors["tramer"] = "Tramer tutarı 0 veya daha büyük olmalıdır."
        }

        if (state.offerType == "TRADE_IN" && state.targetVehicle == null) {
            errors["targetVehicle"] = "Lütfen takas etmek istediğiniz Carvo aracını seçin."
        }

        if (errors.isNotEmpty()) {
            _formState.update {
                it.copy(
                    fieldErrors = errors,
                    submitError = errors.values.first()
                )
            }
            return
        }

        val targetV = state.targetVehicle
        val targetLabel = targetV?.let { "${it.year} ${it.brand} ${it.seriesModel} (${it.plate})" }

        val request = TradeInSubmitRequest(
            offerType = state.offerType,
            brand = state.brand.trim(),
            seriesModel = state.seriesModel.trim(),
            year = parsedYear!!,
            km = parsedKm,
            fuelType = state.fuelType,
            transmission = state.transmission,
            plate = state.plate.trim().ifBlank { null },
            tramerAmount = parsedTramer ?: 0.0,
            replacedParts = state.replacedParts.takeIf { it.isNotEmpty() }?.joinToString(", "),
            paintedParts = state.paintedParts.takeIf { it.isNotEmpty() }?.joinToString(", "),
            expectedPrice = parsedPrice,
            damageNotes = state.damageNotes.trim().ifBlank { null },
            contactPhone = state.contactPhone.trim().ifBlank { null },
            targetVehicleId = if (state.offerType == "TRADE_IN") targetV?.id else null,
            targetVehicleLabel = if (state.offerType == "TRADE_IN") targetLabel else null
        )

        viewModelScope.launch {
            _formState.update { it.copy(isSubmitting = true, submitError = null, fieldErrors = emptyMap()) }
            val result = repository.submitOffer(request)
            result.onSuccess { msg ->
                val savedPhone = _formState.value.contactPhone
                val savedType = _formState.value.offerType
                _formState.value = TradeInFormState(
                    offerType = savedType,
                    contactPhone = savedPhone,
                    successMessage = msg
                )
                fetchMyOffers()
            }.onFailure { err ->
                _formState.update {
                    it.copy(
                        isSubmitting = false,
                        submitError = err.localizedMessage ?: "Teklif gönderilemedi."
                    )
                }
            }
        }
    }

    fun fetchMyOffers() {
        viewModelScope.launch {
            _isLoadingMyOffers.value = true
            repository.getMyOffers().onSuccess { list ->
                _myOffers.value = list
            }
            _isLoadingMyOffers.value = false
        }
    }

    fun fetchStaffOffers(status: String? = null) {
        viewModelScope.launch {
            _isLoadingStaffOffers.value = true
            repository.getAllOffersForStaff(status).onSuccess { data ->
                _staffOffersState.value = data
            }
            _isLoadingStaffOffers.value = false
        }
    }

    fun reviewStaffOffer(
        offerId: String,
        status: String,
        counterOfferPrice: Double? = null,
        consultantNote: String? = null,
        onResult: (Boolean, String) -> Unit
    ) {
        viewModelScope.launch {
            _staffActionLoadingId.value = offerId
            val res = repository.reviewOffer(
                offerId = offerId,
                status = status,
                counterOfferPrice = counterOfferPrice,
                consultantNote = consultantNote
            )
            _staffActionLoadingId.value = null
            res.onSuccess { msg ->
                fetchStaffOffers()
                onResult(true, msg)
            }.onFailure { err ->
                onResult(false, err.localizedMessage ?: "İşlem başarısız.")
            }
        }
    }
}
