package com.example.carvo.ui.screens.admin

import androidx.compose.runtime.Composable
import com.example.carvo.ui.screens.CustomersScreen
import com.example.carvo.ui.viewmodel.AdminViewModel
import com.example.carvo.ui.viewmodel.CarvoViewModel

/**
 * İşletme Sahibi (ADMIN) Müşterilerim — Dosya Sahibi: Nazife Boharalı (feat/admin-panel)
 */
@Composable
fun AdminCustomersScreen(
    viewModel: CarvoViewModel,
    adminViewModel: AdminViewModel,
    onNavigateBack: () -> Unit
) {
    CustomersScreen(
        viewModel = viewModel,
        onNavigateBack = onNavigateBack
    )
}
