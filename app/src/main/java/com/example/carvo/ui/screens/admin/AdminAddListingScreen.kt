package com.example.carvo.ui.screens.admin

import androidx.compose.runtime.Composable
import com.example.carvo.ui.screens.AddListingScreen
import com.example.carvo.ui.viewmodel.AdminViewModel
import com.example.carvo.ui.viewmodel.CarvoViewModel

/**
 * İşletme Sahibi (ADMIN) Akıllı İlan Girişi — Dosya Sahibi: Nazife Boharalı (feat/admin-panel)
 */
@Composable
fun AdminAddListingScreen(
    viewModel: CarvoViewModel,
    adminViewModel: AdminViewModel,
    onNavigateBack: () -> Unit
) {
    AddListingScreen(
        viewModel = viewModel,
        onNavigateBack = onNavigateBack
    )
}
