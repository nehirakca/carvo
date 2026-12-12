package com.example.carvo.ui.screens.admin

import androidx.compose.runtime.Composable
import com.example.carvo.ui.screens.ProfileScreen
import com.example.carvo.ui.viewmodel.AdminViewModel
import com.example.carvo.ui.viewmodel.CarvoViewModel

/**
 * İşletme Sahibi (ADMIN) Profil — Dosya Sahibi: Nazife Boharalı (feat/admin-panel)
 */
@Composable
fun AdminProfileScreen(
    viewModel: CarvoViewModel,
    adminViewModel: AdminViewModel,
    onNavigateTab: (String) -> Unit,
    onNavigate: (String) -> Unit,
    onLogout: () -> Unit
) {
    ProfileScreen(
        viewModel = viewModel,
        onNavigateTab = onNavigateTab,
        onNavigate = onNavigate,
        onLogout = onLogout
    )
}
