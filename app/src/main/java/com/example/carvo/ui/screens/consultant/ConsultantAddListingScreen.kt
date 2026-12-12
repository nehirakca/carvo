package com.example.carvo.ui.screens.consultant

import androidx.compose.runtime.Composable
import com.example.carvo.ui.screens.AddListingScreen
import com.example.carvo.ui.viewmodel.CarvoViewModel
import com.example.carvo.ui.viewmodel.ConsultantViewModel

/**
 * Satış Danışmanı (CONSULTANT) Akıllı İlan Girişi (PENDING_APPROVAL) — Dosya Sahibi: Nehir Akca (feat/consultant-panel)
 */
@Composable
fun ConsultantAddListingScreen(
    viewModel: CarvoViewModel,
    consultantViewModel: ConsultantViewModel,
    onNavigateBack: () -> Unit
) {
    AddListingScreen(
        viewModel = viewModel,
        onNavigateBack = onNavigateBack
    )
}
