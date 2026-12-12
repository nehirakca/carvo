package com.example.carvo.ui.screens.admin

import androidx.compose.runtime.Composable
import com.example.carvo.ui.screens.ManageAppointmentsScreen
import com.example.carvo.ui.viewmodel.AdminViewModel
import com.example.carvo.ui.viewmodel.CarvoViewModel

/**
 * İşletme Sahibi (ADMIN) Randevularım — Dosya Sahibi: Nazife Boharalı (feat/admin-panel)
 */
@Composable
fun AdminAppointmentsScreen(
    viewModel: CarvoViewModel,
    adminViewModel: AdminViewModel,
    onNavigateBack: () -> Unit
) {
    ManageAppointmentsScreen(
        viewModel = viewModel,
        onNavigateBack = onNavigateBack
    )
}
