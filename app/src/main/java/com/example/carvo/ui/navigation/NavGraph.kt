package com.example.carvo.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel as composeViewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.example.carvo.ui.screens.*
import com.example.carvo.ui.screens.admin.*
import com.example.carvo.ui.screens.consultant.*
import com.example.carvo.ui.screens.customer.*
import com.example.carvo.ui.viewmodel.AdminViewModel
import com.example.carvo.ui.viewmodel.CarvoViewModel
import com.example.carvo.ui.viewmodel.ConsultantViewModel
import com.example.carvo.ui.viewmodel.CustomerViewModel
import com.example.carvo.ui.viewmodel.OperationsViewModel
import com.example.carvo.ui.viewmodel.TradeInViewModel

sealed class Screen(val route: String) {
    object Splash : Screen("splash")
    object Auth : Screen("auth")

    // Alt Gezinme Çubuğu Ana Sekmeleri
    object Home : Screen("home")
    object Favorites : Screen("favorites")
    object Reports : Screen("reports")
    object Messages : Screen("messages")
    object Notifications : Screen("notifications")
    object Profile : Screen("profile")
    object CustomerContracts : Screen("customer_contracts")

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
    object TeamPerformance : Screen("team_performance")
    object Showroom : Screen("showroom")
    object NearbyListings : Screen("nearby_listings")
    object SellTradeIn : Screen("sell_trade_in")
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

    // Yeni Operasyon & Müşteri Modülleri
    object VehicleCompare : Screen("vehicle_compare")
    object TasksReminders : Screen("tasks_reminders")
    object DocumentsCenter : Screen("documents_center")
    object TradeInOffers : Screen("trade_in_offers")
}

@Composable
fun CarvoNavGraph(
    navController: NavHostController,
    viewModel: CarvoViewModel
) {
    val currentUser by viewModel.currentUser.collectAsState()
    val userRole = currentUser?.role?.uppercase() ?: "CUSTOMER"
    val adminViewModel: AdminViewModel = composeViewModel()
    val consultantViewModel: ConsultantViewModel = composeViewModel()
    val customerViewModel: CustomerViewModel = composeViewModel()
    val operationsViewModel: OperationsViewModel = composeViewModel()
    val tradeInViewModel: TradeInViewModel = composeViewModel()

    val navigateToTab: (String) -> Unit = { tabRoute ->
        if (tabRoute == Screen.Home.route) {
            val popped = navController.popBackStack(Screen.Home.route, inclusive = false)
            if (!popped) {
                navController.navigate(Screen.Home.route) {
                    launchSingleTop = true
                }
            }
        } else {
            navController.navigate(tabRoute) {
                popUpTo(Screen.Home.route) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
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

        // 1. ANA SAYFA DASHBOARD (Rol Bazlı Yönlendirme: ADMIN / CONSULTANT / CUSTOMER)
        composable(Screen.Home.route) {
            val handleLogout: () -> Unit = {
                viewModel.logout()
                navController.navigate(Screen.Auth.route) {
                    popUpTo(0) { inclusive = true }
                }
            }
            when (userRole) {
                "ADMIN" -> AdminHomeScreen(
                    viewModel = viewModel,
                    adminViewModel = adminViewModel,
                    onNavigate = { route -> navController.navigate(route) },
                    onNavigateTab = navigateToTab,
                    onLogout = handleLogout
                )
                "CONSULTANT" -> ConsultantHomeScreen(
                    viewModel = viewModel,
                    consultantViewModel = consultantViewModel,
                    onNavigate = { route -> navController.navigate(route) },
                    onNavigateTab = navigateToTab,
                    onLogout = handleLogout
                )
                else -> CustomerHomeScreen(
                    viewModel = viewModel,
                    customerViewModel = customerViewModel,
                    onNavigate = { route -> navController.navigate(route) },
                    onNavigateTab = navigateToTab,
                    onNavigateToVehicleDetail = { vId ->
                        navController.navigate(Screen.VehicleDetail.createRoute(vId))
                    }
                )
            }
        }

        // 1.1 FAVORİLER SEKME EKRANI
        composable(Screen.Favorites.route) {
            if (userRole == "CUSTOMER") {
                CustomerFavoritesScreen(
                    customerViewModel = customerViewModel,
                    onNavigateTab = navigateToTab,
                    onNavigateToShowroom = { navController.navigate(Screen.Portfolio.route) },
                    onNavigateToVehicleDetail = { vId ->
                        navController.navigate(Screen.VehicleDetail.createRoute(vId))
                    },
                    onNavigateToAppointment = { vId ->
                        navController.navigate(Screen.CreateAppointment.createRoute(vId))
                    },
                    onNavigateToCompare = {
                        navController.navigate(Screen.VehicleCompare.route)
                    }
                )
            } else {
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
        }

        // 1.2 RAPORLARIM / RANDEVULARIM SEKME EKRANI (Rol Bazlı)
        composable(Screen.Reports.route) {
            when (userRole) {
                "ADMIN" -> AdminReportsScreen(
                    viewModel = viewModel,
                    adminViewModel = adminViewModel,
                    onNavigateTab = navigateToTab,
                    onNavigate = { route -> navController.navigate(route) }
                )
                "CONSULTANT" -> ConsultantReportsScreen(
                    viewModel = viewModel,
                    consultantViewModel = consultantViewModel,
                    onNavigateTab = navigateToTab,
                    onNavigate = { route -> navController.navigate(route) }
                )
                else -> CustomerAppointmentsScreen(
                    customerViewModel = customerViewModel,
                    onNavigateTab = navigateToTab,
                    onNavigate = { route -> navController.navigate(route) }
                )
            }
        }

        // 1.2.5 MESAJLARIM SEKME EKRANI (Müşteri <-> Satış Danışmanı)
        composable(Screen.Messages.route) {
            val customerNotifications by customerViewModel.notifications.collectAsState()
            val consultantNotifications by consultantViewModel.notifications.collectAsState()
            val unreadNotifCount = if (userRole == "CONSULTANT") {
                consultantNotifications.count { !it.isRead }
            } else {
                customerNotifications.count { !it.isRead }
            }
            MessagesScreen(
                userRole = userRole,
                customerViewModel = customerViewModel,
                unreadNotificationCount = unreadNotifCount,
                onNavigateTab = navigateToTab,
                onNavigateBack = { navigateToTab(Screen.Home.route) }
            )
        }

        // 1.2.6 MÜŞTERİ SÖZLEŞMELERİM EKRANI (PDF İndir & Paylaş)
        composable(Screen.CustomerContracts.route) {
            CustomerContractsScreen(
                customerViewModel = customerViewModel,
                onNavigateBack = { navController.popBackStack() },
                onNavigateTab = navigateToTab,
                onNavigateToShowroom = { navController.navigate(Screen.Portfolio.route) }
            )
        }

        // 1.3 BİLDİRİMLER SEKME EKRANI (Rol Bazlı)
        composable(Screen.Notifications.route) {
            when (userRole) {
                "ADMIN" -> AdminNotificationsScreen(
                    viewModel = viewModel,
                    adminViewModel = adminViewModel,
                    onNavigateTab = navigateToTab,
                    onNavigate = { route -> navController.navigate(route) }
                )
                "CONSULTANT" -> ConsultantNotificationsScreen(
                    viewModel = viewModel,
                    consultantViewModel = consultantViewModel,
                    onNavigateTab = navigateToTab,
                    onNavigate = { route -> navController.navigate(route) },
                    onNavigateBack = {
                        if (!navController.popBackStack()) {
                            navigateToTab(Screen.Home.route)
                        }
                    }
                )
                else -> CustomerNotificationsScreen(
                    customerViewModel = customerViewModel,
                    onNavigateTab = navigateToTab,
                    onNavigate = { route -> navController.navigate(route) },
                    onNavigateBack = {
                        if (!navController.popBackStack()) {
                            navigateToTab(Screen.Home.route)
                        }
                    }
                )
            }
        }

        // 1.4 PROFİL & AYARLAR SEKME EKRANI (Rol Bazlı)
        composable(Screen.Profile.route) {
            val handleLogout: () -> Unit = {
                viewModel.logout()
                navController.navigate(Screen.Auth.route) {
                    popUpTo(0) { inclusive = true }
                }
            }
            when (userRole) {
                "ADMIN" -> AdminProfileScreen(
                    viewModel = viewModel,
                    adminViewModel = adminViewModel,
                    onNavigateTab = navigateToTab,
                    onNavigate = { route -> navController.navigate(route) },
                    onLogout = handleLogout
                )
                "CONSULTANT" -> ConsultantProfileScreen(
                    viewModel = viewModel,
                    consultantViewModel = consultantViewModel,
                    onNavigateTab = navigateToTab,
                    onNavigate = { route -> navController.navigate(route) },
                    onLogout = handleLogout
                )
                else -> CustomerProfileScreen(
                    viewModel = viewModel,
                    customerViewModel = customerViewModel,
                    onNavigateTab = navigateToTab,
                    onLogout = handleLogout
                )
            }
        }

        // 2. ARAÇ PORTFÖYÜM / CARVO SHOWROOM (Rol Bazlı: ADMIN / CONSULTANT / CUSTOMER)
        composable(Screen.Portfolio.route) {
            when (userRole) {
                "ADMIN" -> AdminPortfolioScreen(
                    viewModel = viewModel,
                    adminViewModel = adminViewModel,
                    onNavigateBack = { navController.popBackStack() },
                    onNavigateToAddListing = { navController.navigate(Screen.AddListing.route) },
                    onNavigateToVehicleDetail = { vehicleId ->
                        navController.navigate(Screen.VehicleDetail.createRoute(vehicleId))
                    },
                    onNavigateToContract = {
                        navController.navigate(Screen.CreateContract.route)
                    }
                )
                "CONSULTANT" -> ConsultantPortfolioScreen(
                    viewModel = viewModel,
                    consultantViewModel = consultantViewModel,
                    onNavigateBack = {
                        if (!navController.popBackStack()) {
                            navigateToTab(Screen.Home.route)
                        }
                    },
                    onNavigateTab = navigateToTab,
                    onNavigateToAddListing = { navController.navigate(Screen.AddListing.route) },
                    onNavigateToVehicleDetail = { vehicleId ->
                        navController.navigate(Screen.VehicleDetail.createRoute(vehicleId))
                    }
                )
                else -> CustomerShowroomScreen(
                    customerViewModel = customerViewModel,
                    onNavigateBack = { navController.popBackStack() },
                    onNavigateToVehicleDetail = { vehicleId ->
                        navController.navigate(Screen.VehicleDetail.createRoute(vehicleId))
                    },
                    onNavigateToAppointment = { vehicleId ->
                        navController.navigate(Screen.CreateAppointment.createRoute(vehicleId))
                    },
                    onNavigateToCompare = {
                        navController.navigate(Screen.VehicleCompare.route)
                    }
                )
            }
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
                onNavigateBack = {
                    viewModel.fetchVehicles()
                    adminViewModel.loadVehicles()
                    consultantViewModel.fetchVehicles(status = "ALL")
                    navController.popBackStack()
                },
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
                },
                onNavigateToMessages = {
                    navigateToTab(Screen.Messages.route)
                },
                onNavigateToDocuments = {
                    navController.navigate(Screen.DocumentsCenter.route)
                }
            )
        }

        // 3. 3 ADIMLI AKILLI İLAN GİRİŞİ + 360° VİDEO TURU (ADMIN -> ACTIVE, CONSULTANT -> PENDING_APPROVAL)
        composable(Screen.AddListing.route) {
            when (userRole) {
                "ADMIN" -> ConsultantAddListingScreen(
                    viewModel = viewModel,
                    consultantViewModel = consultantViewModel,
                    onNavigateBack = {
                        adminViewModel.loadVehicles()
                        navController.popBackStack()
                    },
                    onNavigateToVehicleDetail = { vehicleId ->
                        adminViewModel.loadVehicles()
                        navController.navigate(Screen.VehicleDetail.createRoute(vehicleId)) {
                            popUpTo(Screen.AddListing.route) { inclusive = true }
                        }
                    }
                )
                "CONSULTANT" -> ConsultantAddListingScreen(
                    viewModel = viewModel,
                    consultantViewModel = consultantViewModel,
                    onNavigateBack = { navController.popBackStack() },
                    onNavigateToVehicleDetail = { vehicleId ->
                        consultantViewModel.fetchVehicles(status = "ALL")
                        navController.navigate(Screen.VehicleDetail.createRoute(vehicleId)) {
                            popUpTo(Screen.AddListing.route) { inclusive = true }
                        }
                    }
                )
                else -> AddListingScreen(
                    viewModel = viewModel,
                    onNavigateBack = { navController.popBackStack() }
                )
            }
        }

        // 4. ARAÇ VE TRAMER SORGULAMA (CUSTOMER için yalnızca Plaka ile sorgulama)
        composable(Screen.VehicleLookup.route) {
            if (userRole == "CUSTOMER") {
                CustomerVehicleLookupScreen(
                    viewModel = viewModel,
                    customerViewModel = customerViewModel,
                    onNavigateBack = { navController.popBackStack() },
                    onNavigateTab = navigateToTab
                )
            } else {
                VehicleLookupScreen(
                    viewModel = viewModel,
                    onNavigateBack = { navController.popBackStack() }
                )
            }
        }

        // 5. MÜŞTERİLERİM CRM (Rol Bazlı)
        composable(Screen.Customers.route) {
            when (userRole) {
                "ADMIN" -> AdminCustomersScreen(
                    viewModel = viewModel,
                    adminViewModel = adminViewModel,
                    onNavigateBack = { navController.popBackStack() }
                )
                "CONSULTANT" -> MyCustomersScreen(
                    viewModel = viewModel,
                    consultantViewModel = consultantViewModel,
                    onNavigateBack = { navController.popBackStack() }
                )
                else -> CustomersScreen(
                    viewModel = viewModel,
                    onNavigateBack = { navController.popBackStack() }
                )
            }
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
            if (userRole == "CUSTOMER") {
                CustomerCreateAppointmentScreen(
                    customerViewModel = customerViewModel,
                    preselectedVehicleId = vehicleId,
                    onNavigateBack = { navController.popBackStack() }
                )
            } else {
                CreateAppointmentScreen(
                    viewModel = viewModel,
                    preselectedVehicleId = vehicleId,
                    onNavigateBack = { navController.popBackStack() }
                )
            }
        }

        // 6.1 GELEN RANDEVULAR & TAKVİM (Rol Bazlı: ADMIN / CONSULTANT)
        composable(Screen.ManageAppointments.route) {
            when (userRole) {
                "ADMIN" -> AdminAppointmentsScreen(
                    viewModel = viewModel,
                    adminViewModel = adminViewModel,
                    onNavigateBack = { navController.popBackStack() }
                )
                "CONSULTANT" -> ConsultantAppointmentsScreen(
                    viewModel = viewModel,
                    consultantViewModel = consultantViewModel,
                    onNavigateBack = { navController.popBackStack() }
                )
                else -> ManageAppointmentsScreen(
                    viewModel = viewModel,
                    onNavigateBack = { navController.popBackStack() }
                )
            }
        }

        // 7. 4 ADIMLI SÖZLEŞME HAZIRLA
        composable(Screen.CreateContract.route) {
            CreateContractScreen(
                viewModel = viewModel,
                onNavigateBack = {
                    viewModel.clearPendingContractDraft()
                    viewModel.fetchVehicles()
                    adminViewModel.loadVehicles()
                    consultantViewModel.fetchVehicles(status = "ALL")
                    navController.popBackStack()
                }
            )
        }

        // 7.1 PERSONEL YÖNETİMİ (Sadece Patron / ADMIN — Düzenle & Sil destekli)
        composable(Screen.StaffManagement.route) {
            if (userRole == "ADMIN") {
                AdminStaffManagementScreen(
                    adminViewModel = adminViewModel,
                    onNavigateBack = { navController.popBackStack() }
                )
            } else {
                StaffManagementScreen(
                    viewModel = viewModel,
                    onNavigateBack = { navController.popBackStack() }
                )
            }
        }

        // 7.1.5 EKİP PERFORMANSI (Sadece Patron / ADMIN)
        composable(Screen.TeamPerformance.route) {
            AdminTeamPerformanceScreen(
                adminViewModel = adminViewModel,
                onNavigateBack = { navController.popBackStack() },
                onNavigateTab = navigateToTab
            )
        }

        // 7.2 CARVO SHOWROOM VİTRİN EKRANI (Satışta / ACTIVE araçlar)
        composable(Screen.Showroom.route) {
            CarvoShowroomScreen(
                adminViewModel = adminViewModel,
                onNavigateBack = { navController.popBackStack() },
                onNavigateToVehicleDetail = { vehicleId ->
                    navController.navigate(Screen.VehicleDetail.createRoute(vehicleId))
                }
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

        // 10. GELİŞTİRİCİ 2: E-DANIŞMAN YAPAY ZEKA (Rol Bazlı: ADMIN & CONSULTANT / CUSTOMER)
        composable(Screen.AiAdvisor.route) {
            when (userRole) {
                "ADMIN", "CONSULTANT" -> ConsultantAiAdvisorScreen(
                    viewModel = viewModel,
                    onNavigateBack = { navController.popBackStack() },
                    onNavigate = { route -> navController.navigate(route) },
                    onNavigateToVehicleDetail = { vId ->
                        navController.navigate(Screen.VehicleDetail.createRoute(vId))
                    }
                )
                "CUSTOMER" -> CustomerAiAdvisorScreen(
                    viewModel = viewModel,
                    onNavigateBack = { navController.popBackStack() },
                    onNavigate = { route -> navController.navigate(route) },
                    onNavigateToVehicleDetail = { vId ->
                        navController.navigate(Screen.VehicleDetail.createRoute(vId))
                    }
                )
                else -> AiAdvisorScreen(
                    viewModel = viewModel,
                    onNavigateBack = { navController.popBackStack() },
                    onNavigateToVehicleDetail = { vId ->
                        navController.navigate(Screen.VehicleDetail.createRoute(vId))
                    },
                    onNavigateToAppointment = { vId ->
                        navController.navigate(Screen.CreateAppointment.createRoute(vId))
                    },
                    onNavigateToLoan = {
                        navController.navigate(Screen.LoanCalculator.route)
                    }
                )
            }
        }

        // 11. GELİŞTİRİCİ 2: PİYASA ANALİZİ (ADMIN & CONSULTANT -> Canlı Grafikler / CUSTOMER)
        composable(Screen.MarketAnalysis.route) {
            when (userRole) {
                "ADMIN", "CONSULTANT" -> ConsultantMarketAnalysisScreen(
                    viewModel = viewModel,
                    consultantViewModel = consultantViewModel,
                    onNavigateBack = { navController.popBackStack() },
                    onNavigateTab = navigateToTab
                )
                "CUSTOMER" -> CustomerMarketAnalysisScreen(
                    viewModel = viewModel,
                    customerViewModel = customerViewModel,
                    onNavigateBack = { navController.popBackStack() },
                    onNavigateTab = navigateToTab
                )
                else -> MarketAnalysisScreen(
                    viewModel = viewModel,
                    onNavigateBack = { navController.popBackStack() }
                )
            }
        }

        // 12. GELİŞTİRİCİ 2: SATIŞ ANALİZİ (ADMIN & CONSULTANT -> Canlı Veritabanı Grafikleri)
        composable(Screen.SalesAnalysis.route) {
            if (userRole == "ADMIN" || userRole == "CONSULTANT") {
                ConsultantSalesAnalysisScreen(
                    viewModel = viewModel,
                    consultantViewModel = consultantViewModel,
                    onNavigateBack = { navController.popBackStack() },
                    onNavigateTab = navigateToTab
                )
            } else {
                SalesAnalysisScreen(
                    viewModel = viewModel,
                    onNavigateBack = { navController.popBackStack() }
                )
            }
        }

        // 13. ARŞİV (Rol Bazlı: ADMIN / CONSULTANT)
        composable(Screen.Archive.route) {
            when (userRole) {
                "ADMIN" -> AdminArchiveScreen(
                    viewModel = viewModel,
                    adminViewModel = adminViewModel,
                    onNavigateBack = { navController.popBackStack() }
                )
                "CONSULTANT" -> ConsultantArchiveScreen(
                    viewModel = viewModel,
                    consultantViewModel = consultantViewModel,
                    onNavigateBack = { navController.popBackStack() }
                )
                else -> ArchiveScreen(
                    viewModel = viewModel,
                    onNavigateBack = { navController.popBackStack() }
                )
            }
        }

        // 14. YAN YANA ARAÇ KARŞILAŞTIRMA (CUSTOMER)
        composable(Screen.VehicleCompare.route) {
            VehicleCompareScreen(
                customerViewModel = customerViewModel,
                onNavigateBack = { navController.popBackStack() },
                onNavigateToVehicleDetail = { vId ->
                    navController.navigate(Screen.VehicleDetail.createRoute(vId))
                },
                onNavigateToAppointment = { vId ->
                    navController.navigate(Screen.CreateAppointment.createRoute(vId))
                }
            )
        }

        // 15. GÖREV & OTOMATİK GECİKME HATIRLATICILARI (ADMIN & CONSULTANT)
        composable(Screen.TasksReminders.route) {
            TasksRemindersScreen(
                userRole = userRole,
                operationsViewModel = operationsViewModel,
                onNavigateBack = { navController.popBackStack() },
                onNavigateRoute = { route -> navController.navigate(route) }
            )
        }

        // 16. DİJİTAL EVRAK MERKEZİ & EVRAK YÜKLEME (ADMIN & CONSULTANT)
        composable(Screen.DocumentsCenter.route) {
            DocumentsCenterScreen(
                operationsViewModel = operationsViewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        // 17. ÇEVREMDEKİ İLANLARI GÖR (HARİTA — TÜM ROLLER: ADMIN, CONSULTANT, CUSTOMER)
        composable(Screen.NearbyListings.route) {
            NearbyListingsMapScreen(
                viewModel = viewModel,
                onNavigateBack = { navController.popBackStack() },
                onNavigateToVehicleDetail = { vehicleId ->
                    navController.navigate(Screen.VehicleDetail.createRoute(vehicleId))
                }
            )
        }

        // 18. ARACIMI SAT / TAKAS TEKLİFİ VER (MÜŞTERİ)
        composable(Screen.SellTradeIn.route) {
            SellTradeInScreen(
                viewModel = viewModel,
                customerViewModel = customerViewModel,
                tradeInViewModel = tradeInViewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        // 19. GELEN TAKAS & SATIŞ TEKLİFLERİ İNCELEME (ADMIN & CONSULTANT)
        composable(Screen.TradeInOffers.route) {
            TradeInReviewScreen(
                tradeInViewModel = tradeInViewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }
    }
}
