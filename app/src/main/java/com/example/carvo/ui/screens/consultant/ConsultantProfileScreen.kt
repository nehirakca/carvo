package com.example.carvo.ui.screens.consultant

import androidx.compose.runtime.Composable
import com.example.carvo.ui.screens.ProfileScreen
import com.example.carvo.ui.viewmodel.CarvoViewModel
import com.example.carvo.ui.viewmodel.ConsultantViewModel

/**
 * Satış Danışmanı (CONSULTANT) Profil — Dosya Sahibi: Nehir Akca (feat/consultant-panel)
 */
@Composable
fun ConsultantProfileScreen(
    viewModel: CarvoViewModel,
    consultantViewModel: ConsultantViewModel,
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
