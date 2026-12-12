package com.example.carvo.ui.screens.consultant

import androidx.compose.runtime.Composable
import com.example.carvo.ui.screens.PortfolioScreen
import com.example.carvo.ui.viewmodel.CarvoViewModel
import com.example.carvo.ui.viewmodel.ConsultantViewModel

/**
 * Satış Danışmanı (CONSULTANT) İzole Araç Portföyü — Dosya Sahibi: Nehir Akca (feat/consultant-panel)
 */
@Composable
fun ConsultantPortfolioScreen(
    viewModel: CarvoViewModel,
    consultantViewModel: ConsultantViewModel,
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
