package com.example.carvo.ui.screens.admin

import androidx.compose.runtime.Composable
import com.example.carvo.ui.screens.ReportsScreen
import com.example.carvo.ui.viewmodel.AdminViewModel
import com.example.carvo.ui.viewmodel.CarvoViewModel

/**
 * İşletme Sahibi (ADMIN) Yönetici Raporları — Dosya Sahibi: Nazife Boharalı (feat/admin-panel)
 */
@Composable
fun AdminReportsScreen(
    viewModel: CarvoViewModel,
    adminViewModel: AdminViewModel,
    onNavigateTab: (String) -> Unit,
    onNavigate: (String) -> Unit
) {
    ReportsScreen(
        viewModel = viewModel,
        onNavigateTab = onNavigateTab,
        onNavigate = onNavigate
    )
}
