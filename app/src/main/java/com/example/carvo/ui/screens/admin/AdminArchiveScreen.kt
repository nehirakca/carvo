package com.example.carvo.ui.screens.admin

import androidx.compose.runtime.Composable
import com.example.carvo.ui.screens.ArchiveScreen
import com.example.carvo.ui.viewmodel.AdminViewModel
import com.example.carvo.ui.viewmodel.CarvoViewModel

/**
 * İşletme Sahibi (ADMIN) Arşiv (3 Sekme) — Dosya Sahibi: Nazife Boharalı (feat/admin-panel)
 */
@Composable
fun AdminArchiveScreen(
    viewModel: CarvoViewModel,
    adminViewModel: AdminViewModel,
    onNavigateBack: () -> Unit
) {
    ArchiveScreen(
        viewModel = viewModel,
        onNavigateBack = onNavigateBack
    )
}
