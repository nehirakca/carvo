package com.example.carvo.ui.screens.admin

import androidx.compose.runtime.Composable
import com.example.carvo.ui.screens.PortfolioScreen
import com.example.carvo.ui.viewmodel.AdminViewModel
import com.example.carvo.ui.viewmodel.CarvoViewModel

/**
 * İşletme Sahibi (ADMIN) Araç Portföyü — Dosya Sahibi: Nazife Boharalı (feat/admin-panel)
 */
@Composable
fun AdminPortfolioScreen(
    viewModel: CarvoViewModel,
    adminViewModel: AdminViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToAddListing: () -> Unit,
    onNavigateToVehicleDetail: (String) -> Unit
) {
    PortfolioScreen(
        viewModel = viewModel,
        onNavigateBack = onNavigateBack,
        onNavigateToAddListing = onNavigateToAddListing,
        onNavigateToVehicleDetail = onNavigateToVehicleDetail
    )
}
