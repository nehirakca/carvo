package com.example.carvo.ui.navigation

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
    object Auth : Screen("auth")

    // Alt Gezinme Çubuğu Ana Sekmeleri
    object Home : Screen("home")
    object Favorites : Screen("favorites")
    object Reports : Screen("reports")
    object Notifications : Screen("notifications")
    object Profile : Screen("profile")

    // Galeri & Operasyon Ekranları
    object Portfolio : Screen("portfolio")
    object AddListing : Screen("add_listing")
    object VehicleLookup : Screen("vehicle_lookup")
    object Customers : Screen("customers")
    object CreateAppointment : Screen("create_appointment?vehicleId={vehicleId}") {
        fun createRoute(vehicleId: String? = null) =
            if (vehicleId != null) "create_appointment?vehicleId=$vehicleId" else "create_appointment"
    }
    object ManageAppointments : Screen("manage_appointments")
    object CreateContract : Screen("create_contract")
    object StaffManagement : Screen("staff_management")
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
    val navigateToTab: (String) -> Unit = { tabRoute ->
        navController.navigate(tabRoute) {
            popUpTo(Screen.Home.route) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    NavHost(
        navController = navController,
        startDestination = Screen.Splash.route
    ) {
        // 0. AÇILIŞ ANİMASYONLU SPLASH EKRANI -> Oturum varsa Home, yoksa zorunlu Auth
        composable(Screen.Splash.route) {
            SplashScreen(
                viewModel = viewModel,
                onSplashComplete = { isAuthenticated ->
                    val dest = if (isAuthenticated) Screen.Home.route else Screen.Auth.route
                    navController.navigate(dest) {
                        popUpTo(Screen.Splash.route) { inclusive = true }
                    }
                }
            )
        }

        // 0.1 GİRİŞ YAP & HESAP EKLE EKRANI (Zorunlu Açılış / Yetkilendirme)
        composable(Screen.Auth.route) {
            val canGoBack = navController.previousBackStackEntry != null
            AuthScreen(
                viewModel = viewModel,
                canNavigateBack = canGoBack,
                onNavigateBack = { navController.popBackStack() },
                onAuthSuccess = {
                    navController.navigate(Screen.Home.route) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            )
        }

        // 1. ANA SAYFA DASHBOARD
        composable(Screen.Home.route) {
            HomeScreen(
                viewModel = viewModel,
                onNavigate = { route -> navController.navigate(route) },
                onNavigateTab = navigateToTab,
                onLogout = {
                    viewModel.logout()
                    navController.navigate(Screen.Auth.route) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            )
        }

        // 1.1 FAVORİLER SEKME EKRANI
        composable(Screen.Favorites.route) {
            FavoritesScreen(
                viewModel = viewModel,
                onNavigateTab = navigateToTab,
                onNavigateToPortfolio = { navController.navigate(Screen.Portfolio.route) },
                onNavigateToVehicleDetail = { vId ->
                    navController.navigate(Screen.VehicleDetail.createRoute(vId))
                },
                onNavigateToAppointment = { vId ->
                    navController.navigate(Screen.CreateAppointment.createRoute(vId))
                }
            )
        }

        // 1.2 RAPORLARIM SEKME EKRANI (Rol Bazlı)
        composable(Screen.Reports.route) {
            ReportsScreen(
                viewModel = viewModel,
                onNavigateTab = navigateToTab,
                onNavigate = { route -> navController.navigate(route) }
            )
        }

        // 1.3 BİLDİRİMLER SEKME EKRANI
        composable(Screen.Notifications.route) {
            NotificationsScreen(
                viewModel = viewModel,
                onNavigateTab = navigateToTab,
                onNavigate = { route -> navController.navigate(route) }
            )
        }

        // 1.4 PROFİL & AYARLAR SEKME EKRANI
        composable(Screen.Profile.route) {
            ProfileScreen(
                viewModel = viewModel,
                onNavigateTab = navigateToTab,
                onNavigate = { route -> navController.navigate(route) },
                onLogout = {
                    viewModel.logout()
                    navController.navigate(Screen.Auth.route) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            )
        }

        // 2. ARAÇ PORTFÖYÜM (5 Katmanlı Yönetim / Vitrin)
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

        // 2.1 ARAÇ DETAY EKRANI (13 Parça Ekspertiz, Konum Yol Tarifi, Danışman)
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
                },
                onNavigateToPortfolio = {
                    navController.navigate(Screen.Portfolio.route) {
                        launchSingleTop = true
                    }
                }
            )
        }

        // 3. 4 ADIMLI İLAN GİR (Kamera, Galeri, GPS, 13 Parça Ekspertiz, Maliyet)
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

        // 6. RANDEVU OLUŞTUR (Müşteri & Danışman)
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

        // 6.1 GELEN RANDEVULAR & TAKVİM (Sadece Patron / ADMIN)
        composable(Screen.ManageAppointments.route) {
            ManageAppointmentsScreen(
                viewModel = viewModel,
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

        // 7.1 PERSONEL YÖNETİMİ (Sadece Patron / ADMIN)
        composable(Screen.StaffManagement.route) {
            StaffManagementScreen(
                viewModel = viewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        // 8. GELİŞTİRİCİ 2: ARAÇ DEĞERLEME
        composable(Screen.Valuation.route) {
            ValuationScreen(
                viewModel = viewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        // 9. GELİŞTİRİCİ 2: TAŞIT KREDİSİ HESAPLAMA
        composable(Screen.LoanCalculator.route) {
            LoanCalculatorScreen(
                viewModel = viewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        // 10. GELİŞTİRİCİ 2: E-DANIŞMAN YAPAY ZEKA
        composable(Screen.AiAdvisor.route) {
            AiAdvisorScreen(
                viewModel = viewModel,
                onNavigateBack = { navController.popBackStack() },
                onNavigateToVehicleDetail = { vId ->
                    navController.navigate(Screen.VehicleDetail.createRoute(vId))
                }
            )
        }

        // 11. GELİŞTİRİCİ 2: PİYASA ANALİZİ
        composable(Screen.MarketAnalysis.route) {
            MarketAnalysisScreen(
                viewModel = viewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        // 12. GELİŞTİRİCİ 2: SATIŞ ANALİZİ
        composable(Screen.SalesAnalysis.route) {
            SalesAnalysisScreen(
                viewModel = viewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        // 13. GELİŞTİRİCİ 2: ARŞİV
        composable(Screen.Archive.route) {
            ArchiveScreen(
                viewModel = viewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }
    }
}
