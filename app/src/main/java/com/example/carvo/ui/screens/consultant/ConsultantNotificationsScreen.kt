package com.example.carvo.ui.screens.consultant

import androidx.compose.runtime.Composable
import com.example.carvo.ui.screens.NotificationsScreen
import com.example.carvo.ui.viewmodel.CarvoViewModel
import com.example.carvo.ui.viewmodel.ConsultantViewModel

/**
 * Satış Danışmanı (CONSULTANT) Bildirimler — Dosya Sahibi: Nehir Akca (feat/consultant-panel)
 */
@Composable
fun ConsultantNotificationsScreen(
    viewModel: CarvoViewModel,
    consultantViewModel: ConsultantViewModel,
    onNavigateTab: (String) -> Unit,
    onNavigate: (String) -> Unit
) {
    NotificationsScreen(
        viewModel = viewModel,
        onNavigateTab = onNavigateTab,
        onNavigate = onNavigate
    )
}
