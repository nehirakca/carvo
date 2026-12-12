package com.example.carvo.ui.screens.consultant

import androidx.compose.runtime.Composable
import com.example.carvo.ui.screens.HomeScreen
import com.example.carvo.ui.viewmodel.CarvoViewModel
import com.example.carvo.ui.viewmodel.ConsultantViewModel

/**
 * Satış Danışmanı (CONSULTANT) Ana Ekranı — Dosya Sahibi: Nehir Akca (feat/consultant-panel)
 */
@Composable
fun ConsultantHomeScreen(
    viewModel: CarvoViewModel,
    consultantViewModel: ConsultantViewModel,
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
