package com.example.carvo.ui.viewmodel

import androidx.lifecycle.ViewModel
import com.example.carvo.data.api.RetrofitClient

/**
 * İşletme Sahibi (ADMIN) Modülü ViewModel.
 * Dosya Sahibi: Nazife Boharalı (feat/admin-panel)
 */
class AdminViewModel : ViewModel() {
    val api get() = RetrofitClient.adminApi
}
