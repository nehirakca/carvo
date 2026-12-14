package com.example.carvo.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.carvo.data.api.RetrofitClient
import com.example.carvo.data.model.CreateTaskRequest
import com.example.carvo.data.model.DocumentsCenterResponse
import com.example.carvo.data.model.TasksDashboardResponse
import com.example.carvo.data.model.UpdateTaskRequest
import com.example.carvo.data.model.UploadDocumentRequest
import com.example.carvo.data.model.VehicleDocumentItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.json.JSONObject
import retrofit2.HttpException
import java.io.IOException

/**
 * Görev & Gecikme Hatırlatıcıları + Dijital Evrak Merkezi ViewModel
 * Yönetici (ADMIN) ve Satış Danışmanı (CONSULTANT) için ortak modül.
 */
class OperationsViewModel : ViewModel() {

    private val api get() = RetrofitClient.operationsApi

    // --- GÖREVLER & OTOMATİK GECİKME HATIRLATICILARI ---
    private val _tasksDashboard = MutableStateFlow(TasksDashboardResponse())
    val tasksDashboard: StateFlow<TasksDashboardResponse> = _tasksDashboard.asStateFlow()

    private val _isLoadingTasks = MutableStateFlow(false)
    val isLoadingTasks: StateFlow<Boolean> = _isLoadingTasks.asStateFlow()

    // --- DİJİTAL EVRAK MERKEZİ ---
    private val _documentsCenter = MutableStateFlow(DocumentsCenterResponse())
    val documentsCenter: StateFlow<DocumentsCenterResponse> = _documentsCenter.asStateFlow()

    private val _isLoadingDocuments = MutableStateFlow(false)
    val isLoadingDocuments: StateFlow<Boolean> = _isLoadingDocuments.asStateFlow()

    private val _vehicleDocuments = MutableStateFlow<List<VehicleDocumentItem>>(emptyList())
    val vehicleDocuments: StateFlow<List<VehicleDocumentItem>> = _vehicleDocuments.asStateFlow()

    fun fetchTasksDashboard() {
        viewModelScope.launch {
            _isLoadingTasks.value = true
            try {
                val res = api.getTasksDashboard()
                if (res.success && res.data != null) {
                    _tasksDashboard.value = res.data
                }
            } catch (_: Exception) {
            } finally {
                _isLoadingTasks.value = false
            }
        }
    }

    fun createTask(
        request: CreateTaskRequest,
        onResult: (Boolean, String) -> Unit
    ) {
        viewModelScope.launch {
            try {
                val res = api.createTask(request)
                if (res.success) {
                    fetchTasksDashboard()
                    onResult(true, res.message ?: "Görev oluşturuldu.")
                } else {
                    onResult(false, res.message ?: "Görev oluşturulamadı.")
                }
            } catch (e: Exception) {
                onResult(false, extractErrorMessage(e, "Görev oluşturulamadı."))
            }
        }
    }

    fun updateTaskStatus(
        taskId: String,
        newStatus: String,
        onResult: (Boolean, String) -> Unit
    ) {
        viewModelScope.launch {
            try {
                val res = api.updateTask(taskId, UpdateTaskRequest(status = newStatus))
                if (res.success) {
                    fetchTasksDashboard()
                    onResult(true, res.message ?: "Görev güncellendi.")
                } else {
                    onResult(false, res.message ?: "Görev güncellenemedi.")
                }
            } catch (e: Exception) {
                onResult(false, extractErrorMessage(e, "Görev güncellenemedi."))
            }
        }
    }

    fun deleteTask(
        taskId: String,
        onResult: (Boolean, String) -> Unit
    ) {
        viewModelScope.launch {
            try {
                val res = api.deleteTask(taskId)
                if (res.success) {
                    fetchTasksDashboard()
                    onResult(true, res.message ?: "Görev silindi.")
                } else {
                    onResult(false, res.message ?: "Görev silinemedi.")
                }
            } catch (e: Exception) {
                onResult(false, extractErrorMessage(e, "Görev silinemedi."))
            }
        }
    }

    fun fetchDocuments(
        vehicleId: String? = null,
        docType: String = "ALL",
        q: String? = null
    ) {
        viewModelScope.launch {
            _isLoadingDocuments.value = true
            try {
                val res = api.getDocuments(
                    vehicleId = vehicleId?.takeIf { it.isNotBlank() },
                    docType = docType.takeIf { it != "ALL" },
                    q = q?.trim()?.takeIf { it.isNotEmpty() }
                )
                if (res.success && res.data != null) {
                    _documentsCenter.value = res.data
                }
            } catch (_: Exception) {
            } finally {
                _isLoadingDocuments.value = false
            }
        }
    }

    fun fetchDocumentsForVehicle(vehicleId: String) {
        viewModelScope.launch {
            try {
                val res = api.getDocuments(vehicleId = vehicleId)
                if (res.success && res.data != null) {
                    _vehicleDocuments.value = res.data.documents
                } else {
                    _vehicleDocuments.value = emptyList()
                }
            } catch (_: Exception) {
                _vehicleDocuments.value = emptyList()
            }
        }
    }

    fun uploadDocument(
        request: UploadDocumentRequest,
        onResult: (Boolean, String) -> Unit
    ) {
        viewModelScope.launch {
            try {
                val res = api.uploadDocument(request)
                if (res.success) {
                    fetchDocuments()
                    request.vehicleId?.let { fetchDocumentsForVehicle(it) }
                    onResult(true, res.message ?: "Evrak başarıyla yüklendi.")
                } else {
                    onResult(false, res.message ?: "Evrak yüklenemedi.")
                }
            } catch (e: Exception) {
                onResult(false, extractErrorMessage(e, "Evrak yüklenemedi."))
            }
        }
    }

    fun deleteDocument(
        documentId: String,
        vehicleId: String? = null,
        onResult: (Boolean, String) -> Unit
    ) {
        viewModelScope.launch {
            try {
                val res = api.deleteDocument(documentId)
                if (res.success) {
                    fetchDocuments()
                    vehicleId?.let { fetchDocumentsForVehicle(it) }
                    onResult(true, res.message ?: "Evrak silindi.")
                } else {
                    onResult(false, res.message ?: "Evrak silinemedi.")
                }
            } catch (e: Exception) {
                onResult(false, extractErrorMessage(e, "Evrak silinemedi."))
            }
        }
    }

    private fun extractErrorMessage(e: Exception, fallback: String): String {
        if (e is HttpException) {
            val raw = runCatching { e.response()?.errorBody()?.string() }.getOrNull()
            if (!raw.isNullOrBlank()) {
                val parsed = runCatching { JSONObject(raw).optString("message") }.getOrNull()
                if (!parsed.isNullOrBlank()) return parsed
            }
            return "$fallback (HTTP ${e.code()})"
        }
        if (e is IOException) {
            return "Sunucuya erişilemedi. Bağlantıyı kontrol edin."
        }
        return e.localizedMessage ?: fallback
    }
}
