package com.example.carvo.ui.screens.admin

import androidx.compose.runtime.Composable
import com.example.carvo.ui.screens.HomeScreen
import com.example.carvo.ui.viewmodel.AdminViewModel
import com.example.carvo.ui.viewmodel.CarvoViewModel

/**
 * İşletme Sahibi (ADMIN) Ana Ekranı — Dosya Sahibi: Nazife Boharalı (feat/admin-panel)
 */
@Composable
fun AdminHomeScreen(
    viewModel: CarvoViewModel,
    adminViewModel: AdminViewModel,
    onNavigate: (String) -> Unit,
    onNavigateTab: (String) -> Unit,
    onLogout: () -> Unit
) {
    HomeScreen(
        viewModel = viewModel,
        onNavigate = onNavigate,
        onNavigateTab = onNavigateTab,
        onLogout = onLogout
    )
}
