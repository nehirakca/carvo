package com.example.carvo.ui.screens.consultant

import androidx.compose.runtime.Composable
import com.example.carvo.ui.screens.CustomersScreen
import com.example.carvo.ui.viewmodel.CarvoViewModel
import com.example.carvo.ui.viewmodel.ConsultantViewModel

/**
 * Satış Danışmanı (CONSULTANT) İzole Müşterilerim — Dosya Sahibi: Nehir Akca (feat/consultant-panel)
 */
@Composable
fun MyCustomersScreen(
    viewModel: CarvoViewModel,
    consultantViewModel: ConsultantViewModel,
    onNavigateBack: () -> Unit
) {
    CustomersScreen(
        viewModel = viewModel,
        onNavigateBack = onNavigateBack
    )
}
