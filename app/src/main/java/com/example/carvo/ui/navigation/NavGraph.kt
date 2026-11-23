package com.example.carvo.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.example.carvo.ui.screens.*
import com.example.carvo.ui.viewmodel.CarvoViewModel

sealed class Screen(val route: String) {
    object Splash : Screen("splash")
    object Home : Screen("home")
    object Portfolio : Screen("portfolio")
    object AddListing : Screen("add_listing")
    object VehicleLookup : Screen("vehicle_lookup")
    object Customers : Screen("customers")
    object CreateAppointment : Screen("create_appointment?vehicleId={vehicleId}") {
        fun createRoute(vehicleId: String? = null) = if (vehicleId != null) "create_appointment?vehicleId=$vehicleId" else "create_appointment"
    }
    object CreateContract : Screen("create_contract")
    object Auth : Screen("auth")
    object VehicleDetail : Screen("vehicle_detail/{vehicleId}") {
        fun createRoute(vehicleId: String) = "vehicle_detail/$vehicleId"
    }

    // Geliştirici 2 (Paket B) Rotaları
    object Valuation : Screen("valuation")
    object LoanCalculator : Screen("loan_calculator")
    object AiAdvisor : Screen("ai_advisor")
    object MarketAnalysis : Screen("market_analysis")
    object SalesAnalysis : Screen("sales_analysis")
    object Archive : Screen("archive")
}

@Composable
fun CarvoNavGraph(
    navController: NavHostController,
    viewModel: CarvoViewModel
) {
    NavHost(
        navController = navController,
        startDestination = Screen.Splash.route
    ) {
        // 0. AÇILIŞ ANİMASYONLU SPLASH EKRANI (CARVO LOGO)
        composable(Screen.Splash.route) {
            SplashScreen(
                onSplashComplete = {
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.Splash.route) { inclusive = true }
                    }
                }
            )
        }

        // 1. ANA SAYFA DASHBOARD
        composable(Screen.Home.route) {
            HomeScreen(
                viewModel = viewModel,
                onNavigate = { route -> navController.navigate(route) }
            )
        }

        // 2. ARAÇ PORTFÖYÜM
        composable(Screen.Portfolio.route) {
            PortfolioScreen(
                viewModel = viewModel,
                onNavigateBack = { navController.popBackStack() },
                onNavigateToAddListing = { navController.navigate(Screen.AddListing.route) },
                onNavigateToVehicleDetail = { vehicleId ->
                    navController.navigate(Screen.VehicleDetail.createRoute(vehicleId))
                }
            )
        }

        // 2.1 ARAÇ DETAY EKRANI (Hasar, Tramer, Ekspertiz ve Özellikler)
        composable(
            route = Screen.VehicleDetail.route,
            arguments = listOf(
                navArgument("vehicleId") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val vehicleId = backStackEntry.arguments?.getString("vehicleId") ?: ""
            VehicleDetailScreen(
                vehicleId = vehicleId,
                viewModel = viewModel,
                onNavigateBack = { navController.popBackStack() },
                onNavigateToAppointment = { vId ->
                    navController.navigate(Screen.CreateAppointment.createRoute(vId))
                },
                onNavigateToContract = {
                    navController.navigate(Screen.CreateContract.route)
                }
            )
        }

        // 2.2 GİRİŞ YAP & HESAP EKLE EKRANI
        composable(Screen.Auth.route) {
            AuthScreen(
                viewModel = viewModel,
                onNavigateBack = { navController.popBackStack() },
                onAuthSuccess = { navController.popBackStack() }
            )
        }

        // 3. 4 ADIMLI İLAN GİR
        composable(Screen.AddListing.route) {
            AddListingScreen(
                viewModel = viewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        // 4. ARAÇ VE TRAMER SORGULAMA
        composable(Screen.VehicleLookup.route) {
            VehicleLookupScreen(
                viewModel = viewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        // 5. MÜŞTERİLERİM CRM
        composable(Screen.Customers.route) {
            CustomersScreen(
                viewModel = viewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        // 6. RANDEVU OLUŞTUR (Opsiyonel vehicleId parametresiyle)
        composable(
            route = Screen.CreateAppointment.route,
            arguments = listOf(
                navArgument("vehicleId") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                }
            )
        ) { backStackEntry ->
            val vehicleId = backStackEntry.arguments?.getString("vehicleId")
            CreateAppointmentScreen(
                viewModel = viewModel,
                preselectedVehicleId = vehicleId,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        // 7. 4 ADIMLI SÖZLEŞME HAZIRLA
        composable(Screen.CreateContract.route) {
            CreateContractScreen(
                viewModel = viewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        // 8. GELİŞTİRİCİ 2: ARAÇ DEĞERLEME
        composable(Screen.Valuation.route) {
            Dev2ModuleScreen(
                title = "Yapay Zeka Destekli Araç Değerleme",
                icon = Icons.Default.PriceCheck,
                endpoint = "POST /api/valuations/calculate",
                description = "Makine öğrenimi algoritmaları ve güncel pazar verileriyle anlık araç ekspertiz değerleme modülü.",
                onNavigateBack = { navController.popBackStack() }
            )
        }

        // 9. GELİŞTİRİCİ 2: TAŞIT KREDİSİ HESAPLAMA
        composable(Screen.LoanCalculator.route) {
            Dev2ModuleScreen(
                title = "Taşıt Kredisi Simülasyonu",
                icon = Icons.Default.Calculate,
                endpoint = "POST /api/loans/simulate",
                description = "Anlaşmalı bankaların faiz oranlarıyla aylık taksit ve ödeme planı hesaplama modülü.",
                onNavigateBack = { navController.popBackStack() }
            )
        }

        // 10. GELİŞTİRİCİ 2: E-DANIŞMAN YAPAY ZEKA
        composable(Screen.AiAdvisor.route) {
            Dev2ModuleScreen(
                title = "e-Danışman Yapay Zeka",
                icon = Icons.Default.SmartToy,
                endpoint = "POST /api/ai/advisor-chat",
                description = "Müşterilere araç önerisi yapan ve randevu yönlendirmesi sağlayan akıllı asistan.",
                onNavigateBack = { navController.popBackStack() }
            )
        }

        // 11. GELİŞTİRİCİ 2: PİYASA ANALİZİ
        composable(Screen.MarketAnalysis.route) {
            Dev2ModuleScreen(
                title = "Piyasa ve Likidite Analizi",
                icon = Icons.Default.TrendingUp,
                endpoint = "GET /api/analytics/market",
                description = "İkinci el otomotiv pazar trendleri ve marka bazlı değer değişim grafikleri.",
                onNavigateBack = { navController.popBackStack() }
            )
        }

        // 12. GELİŞTİRİCİ 2: SATIŞ ANALİZİ
        composable(Screen.SalesAnalysis.route) {
            Dev2ModuleScreen(
                title = "Galeri Satış Performans Analizi",
                icon = Icons.Default.BarChart,
                endpoint = "GET /api/analytics/sales",
                description = "Aylık ciro, danışman başarı grafikleri ve ortalama stok devir hızı raporu.",
                onNavigateBack = { navController.popBackStack() }
            )
        }

        // 13. GELİŞTİRİCİ 2: ARŞİV
        composable(Screen.Archive.route) {
            Dev2ModuleScreen(
                title = "Satılan Araçlar & Sözleşme Arşivi",
                icon = Icons.Default.Archive,
                endpoint = "GET /api/archive",
                description = "Geçmiş satışlar, noter evrakları ve kapalı müşteri kayıtları arşivi.",
                onNavigateBack = { navController.popBackStack() }
            )
        }
    }
}
