package com.example.carvo.ui.viewmodel

import androidx.lifecycle.ViewModel
import com.example.carvo.data.api.RetrofitClient

/**
 * Satış Danışmanı (CONSULTANT) Modülü ViewModel.
 * Dosya Sahibi: Nehir Akca (feat/consultant-panel)
 */
class ConsultantViewModel : ViewModel() {
    val api get() = RetrofitClient.consultantApi
}
