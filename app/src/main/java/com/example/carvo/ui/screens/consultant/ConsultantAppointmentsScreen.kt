package com.example.carvo.ui.screens.consultant

import androidx.compose.runtime.Composable
import com.example.carvo.ui.screens.ManageAppointmentsScreen
import com.example.carvo.ui.viewmodel.CarvoViewModel
import com.example.carvo.ui.viewmodel.ConsultantViewModel

/**
 * Satış Danışmanı (CONSULTANT) İzole Randevularım — Dosya Sahibi: Nehir Akca (feat/consultant-panel)
 */
@Composable
fun ConsultantAppointmentsScreen(
    viewModel: CarvoViewModel,
    consultantViewModel: ConsultantViewModel,
    onNavigateBack: () -> Unit
) {
    ManageAppointmentsScreen(
        viewModel = viewModel,
        onNavigateBack = onNavigateBack
    )
}
