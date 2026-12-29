package com.dokansuite.app

import android.app.Application
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.dokansuite.app.ui.screens.AboutScreen
import com.dokansuite.app.ui.screens.AddEditTransactionScreen
import com.dokansuite.app.ui.screens.BusinessAccountScreen
import com.dokansuite.app.ui.screens.CustomerDetailScreen
import com.dokansuite.app.ui.screens.HomeScreen
import com.dokansuite.app.ui.screens.OldPurchaseListsScreen
import com.dokansuite.app.ui.screens.ProductListScreen
import com.dokansuite.app.ui.screens.PurchaseListScreen
import com.dokansuite.app.ui.screens.SettingsScreen
import com.dokansuite.app.ui.screens.ProductUnitsScreen
import com.dokansuite.app.ui.theme.DokanSuiteTheme
import com.dokansuite.app.viewmodel.BusinessAccountViewModel
import com.dokansuite.app.viewmodel.CustomerDetailViewModel
import com.dokansuite.app.viewmodel.HomeViewModel
import com.dokansuite.app.viewmodel.ProductViewModel
import com.dokansuite.app.viewmodel.PurchaseListViewModel
import com.dokansuite.app.viewmodel.SettingsViewModel

class MainActivity : ComponentActivity() {
    private var isReady = false

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)

        splashScreen.setKeepOnScreenCondition { !isReady }

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(
                android.graphics.Color.TRANSPARENT
            )
        )
        setContent {
            val settingsViewModel: SettingsViewModel = viewModel()
            val darkMode by settingsViewModel.darkMode.collectAsStateWithLifecycle()

            LaunchedEffect(Unit) {
                isReady = true
            }

            DokanSuiteTheme(darkTheme = darkMode) {
                DokanSuiteApp(settingsViewModel = settingsViewModel)
            }
        }
    }
}

private const val TAB_TRANSITION_MS = 150
private const val SCREEN_TRANSITION_MS = 150

sealed class Screen(val route: String, val title: String, val icon: ImageVector) {
    object Home : Screen("home", "হোম", Icons.Default.Home)
    object BusinessAccount : Screen("business_account", "হিসাব", Icons.Default.Analytics)
    object Products : Screen("products", "পণ্য", Icons.Default.Inventory2)
    object PurchaseList : Screen("purchase_list", "বাজার লিস্ট", Icons.Default.Receipt)
    object Settings : Screen("settings", "সেটিংস", Icons.Default.Settings)
}

@Composable
fun DokanSuiteApp(settingsViewModel: SettingsViewModel) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val homeViewModel: HomeViewModel = viewModel()

    val context = LocalContext.current
    val app = context.applicationContext as Application

    val bottomNavItems = remember {
        listOf(
            Screen.Home,
            Screen.BusinessAccount,
            Screen.Products,
            Screen.PurchaseList,
            Screen.Settings
        )
    }
    val bottomNavRoutes = remember { bottomNavItems.map { it.route } }
    val density = androidx.compose.ui.platform.LocalDensity.current
    val isKeyboardOpen = androidx.compose.foundation.layout.WindowInsets.ime.getBottom(density) > 0
    val showBottomBar = currentRoute in bottomNavRoutes && !isKeyboardOpen

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                ) {
                    bottomNavItems.forEach { screen ->
                        val selected = currentRoute == screen.route
                        NavigationBarItem(
                            icon = { Icon(screen.icon, contentDescription = screen.title) },
                            label = { Text(screen.title, fontWeight = FontWeight.Bold) },
                            selected = selected,
                            onClick = {
                                if (!selected) {
                                    navController.navigate(screen.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                selectedTextColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                indicatorColor = MaterialTheme.colorScheme.secondaryContainer
                            )
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Screen.Home.route,
            modifier = Modifier
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding),
            enterTransition = { fadeIn(animationSpec = tween(SCREEN_TRANSITION_MS)) },
            exitTransition = { fadeOut(animationSpec = tween(SCREEN_TRANSITION_MS)) },
            popEnterTransition = { fadeIn(animationSpec = tween(SCREEN_TRANSITION_MS)) },
            popExitTransition = { fadeOut(animationSpec = tween(SCREEN_TRANSITION_MS)) }
        ) {
            composable(
                route = Screen.Home.route,
                enterTransition = { fadeIn(tween(TAB_TRANSITION_MS)) },
                exitTransition = { fadeOut(tween(TAB_TRANSITION_MS)) },
                popEnterTransition = { fadeIn(tween(TAB_TRANSITION_MS)) },
                popExitTransition = { fadeOut(tween(TAB_TRANSITION_MS)) }
            ) {
                HomeScreen(
                    viewModel = homeViewModel,
                    onCustomerClick = { customerId ->
                        navController.navigate("customer_detail/$customerId")
                    }
                )
            }

            composable(
                route = Screen.BusinessAccount.route,
                enterTransition = { fadeIn(tween(TAB_TRANSITION_MS)) },
                exitTransition = { fadeOut(tween(TAB_TRANSITION_MS)) },
                popEnterTransition = { fadeIn(tween(TAB_TRANSITION_MS)) },
                popExitTransition = { fadeOut(tween(TAB_TRANSITION_MS)) }
            ) {
                val businessAccountViewModel: BusinessAccountViewModel = viewModel()
                BusinessAccountScreen(
                    viewModel = businessAccountViewModel
                )
            }

            composable(
                route = Screen.Products.route,
                enterTransition = { fadeIn(tween(TAB_TRANSITION_MS)) },
                exitTransition = { fadeOut(tween(TAB_TRANSITION_MS)) },
                popEnterTransition = { fadeIn(tween(TAB_TRANSITION_MS)) },
                popExitTransition = { fadeOut(tween(TAB_TRANSITION_MS)) }
            ) {
                val productViewModel: ProductViewModel = viewModel()
                ProductListScreen(
                    viewModel = productViewModel
                )
            }

            composable(
                route = Screen.PurchaseList.route,
                enterTransition = { fadeIn(tween(TAB_TRANSITION_MS)) },
                exitTransition = { fadeOut(tween(TAB_TRANSITION_MS)) },
                popEnterTransition = { fadeIn(tween(TAB_TRANSITION_MS)) },
                popExitTransition = { fadeOut(tween(TAB_TRANSITION_MS)) }
            ) { backStackEntry ->
                val purchaseListViewModel: PurchaseListViewModel = viewModel(backStackEntry)
                PurchaseListScreen(
                    viewModel = purchaseListViewModel,
                    onOpenOldLists = { navController.navigate("old_purchase_lists") }
                )
            }

            composable(
                route = "old_purchase_lists"
            ) { backStackEntry ->
                val parentEntry = remember(backStackEntry) {
                    try {
                        navController.getBackStackEntry(Screen.PurchaseList.route)
                    } catch (_: Exception) {
                        backStackEntry
                    }
                }
                val purchaseListViewModel: PurchaseListViewModel = viewModel(parentEntry)
                OldPurchaseListsScreen(
                    viewModel = purchaseListViewModel,
                    onBack = { navController.popBackStack() },
                    onListOpened = { navController.popBackStack() }
                )
            }

            composable(
                route = "customer_detail/{customerId}",
                arguments = listOf(navArgument("customerId") { type = NavType.LongType })
            ) { backStackEntry ->
                val customerId = backStackEntry.arguments?.getLong("customerId") ?: 0L
                val customerDetailViewModel: CustomerDetailViewModel = viewModel(
                    key = "customer_$customerId",
                    factory = customerDetailViewModelFactory(app, customerId)
                )
                CustomerDetailScreen(
                    viewModel = customerDetailViewModel,
                    onBackClick = { navController.popBackStack() },
                    onAddEditTransaction = { type, transactionId ->
                        if (transactionId != null && transactionId > 0) {
                            navController.navigate("add_edit_transaction/$customerId/$type?transactionId=$transactionId")
                        } else {
                            navController.navigate("add_edit_transaction/$customerId/$type")
                        }
                    }
                )
            }

            composable(
                route = "add_edit_transaction/{customerId}/{type}?transactionId={transactionId}",
                arguments = listOf(
                    navArgument("customerId") { type = NavType.LongType },
                    navArgument("type") { type = NavType.StringType },
                    navArgument("transactionId") {
                        type = NavType.LongType
                        defaultValue = -1L
                    }
                )
            ) { backStackEntry ->
                val customerId = backStackEntry.arguments?.getLong("customerId") ?: 0L
                val initialType = backStackEntry.arguments?.getString("type") ?: "DUE"
                val transactionId = backStackEntry.arguments?.getLong("transactionId") ?: -1L
                val customerDetailViewModel: CustomerDetailViewModel = viewModel(
                    key = "customer_$customerId",
                    factory = customerDetailViewModelFactory(app, customerId)
                )
                AddEditTransactionScreen(
                    viewModel = customerDetailViewModel,
                    initialType = initialType,
                    transactionId = transactionId,
                    onBackClick = { navController.popBackStack() }
                )
            }

            composable(
                route = Screen.Settings.route,
                enterTransition = { fadeIn(tween(TAB_TRANSITION_MS)) },
                exitTransition = { fadeOut(tween(TAB_TRANSITION_MS)) },
                popEnterTransition = { fadeIn(tween(TAB_TRANSITION_MS)) },
                popExitTransition = { fadeOut(tween(TAB_TRANSITION_MS)) }
            ) {
                SettingsScreen(
                    viewModel = settingsViewModel,
                    onNavigateToUnits = { navController.navigate("product_units") },
                    onNavigateToAbout = { navController.navigate("about_app") }
                )
            }

            composable(
                route = "about_app"
            ) {
                AboutScreen(
                    onBack = { navController.popBackStack() }
                )
            }

            composable(
                route = "product_units"
            ) {
                ProductUnitsScreen(
                    viewModel = settingsViewModel,
                    onBackClick = { navController.popBackStack() }
                )
            }
        }
    }
}

private fun customerDetailViewModelFactory(
    app: Application,
    customerId: Long
): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        @Suppress("UNCHECKED_CAST")
        return CustomerDetailViewModel(app, customerId) as T
    }
}
