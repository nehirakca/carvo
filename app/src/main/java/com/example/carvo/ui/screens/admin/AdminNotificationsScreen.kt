package com.example.carvo.ui.screens.admin

import androidx.compose.runtime.Composable
import com.example.carvo.ui.screens.NotificationsScreen
import com.example.carvo.ui.viewmodel.AdminViewModel
import com.example.carvo.ui.viewmodel.CarvoViewModel

/**
 * İşletme Sahibi (ADMIN) Bildirimler — Dosya Sahibi: Nazife Boharalı (feat/admin-panel)
 */
@Composable
fun AdminNotificationsScreen(
    viewModel: CarvoViewModel,
    adminViewModel: AdminViewModel,
    onNavigateTab: (String) -> Unit,
    onNavigate: (String) -> Unit
) {
    NotificationsScreen(
        viewModel = viewModel,
        onNavigateTab = onNavigateTab,
        onNavigate = onNavigate
    )
}
