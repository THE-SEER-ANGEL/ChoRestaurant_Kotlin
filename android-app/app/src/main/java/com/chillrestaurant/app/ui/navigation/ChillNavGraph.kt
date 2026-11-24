package com.chillrestaurant.app.ui.navigation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.chillrestaurant.app.ChillApplication
import com.chillrestaurant.app.ui.components.ChillEmptyStateView
import com.chillrestaurant.app.ui.components.OrderStatusBadge
import com.chillrestaurant.app.ui.screens.auth.AccountPortalScreen
import com.chillrestaurant.app.ui.screens.auth.AuthViewModel
import com.chillrestaurant.app.ui.screens.cart.CartScreen
import com.chillrestaurant.app.ui.screens.cart.CartViewModel
import com.chillrestaurant.app.ui.screens.home.HomeScreen
import com.chillrestaurant.app.ui.screens.menu.MenuCatalogScreen
import com.chillrestaurant.app.ui.screens.menu.MenuViewModel

/**
 * Main Navigation Compose host with Material 3 bottom navigation bar.
 *
 * Connects:
 * - HomeScreen (Phases 3 & 5)
 * - MenuCatalogScreen & FoodDetailScreen (Phase 5)
 * - CartScreen & CartViewModel (Phase 6)
 * - AccountPortalScreen / AuthViewModel (Phase 4)
 * - Upcoming destinations for Checkout (Phase 7) and Orders (Phase 9)
 */
@Composable
fun ChillNavGraph(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val appContainer = remember(context) {
        (context.applicationContext as ChillApplication).container
    }

    val authViewModel: AuthViewModel = viewModel(
        factory = AuthViewModel.provideFactory(
            apiService = appContainer.apiService,
            sessionDataStore = appContainer.sessionDataStore,
            json = appContainer.json
        )
    )
    val session by authViewModel.sessionState.collectAsStateWithLifecycle()
    val authUiState by authViewModel.uiState.collectAsStateWithLifecycle()

    val menuViewModel: MenuViewModel = viewModel(
        factory = MenuViewModel.provideFactory(apiService = appContainer.apiService)
    )
    val menuUiState by menuViewModel.uiState.collectAsStateWithLifecycle()

    val cartViewModel: CartViewModel = viewModel(
        factory = CartViewModel.provideFactory(
            apiService = appContainer.apiService,
            sessionDataStore = appContainer.sessionDataStore
        )
    )
    val cartUiState by cartViewModel.uiState.collectAsStateWithLifecycle()
    val totalCartItems = cartUiState.cart.totalItemsCount

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: ChillBottomTab.HOME.route

    Scaffold(
        modifier = modifier.fillMaxSize(),
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                tonalElevation = 8.dp
            ) {
                ChillBottomTab.entries.forEach { tab ->
                    val selected = currentRoute == tab.route
                    val tabLabel = if (tab == ChillBottomTab.PROFILE && session.isLoggedIn) {
                        session.user?.role?.name?.lowercase()?.replaceFirstChar { it.uppercase() } ?: "Profile"
                    } else {
                        tab.label
                    }

                    NavigationBarItem(
                        selected = selected,
                        onClick = {
                            navController.navigate(tab.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = {
                            if (tab == ChillBottomTab.CART && totalCartItems > 0) {
                                BadgedBox(
                                    badge = {
                                        Badge(
                                            containerColor = MaterialTheme.colorScheme.primary,
                                            contentColor = MaterialTheme.colorScheme.onPrimary
                                        ) {
                                            Text(text = totalCartItems.toString())
                                        }
                                    }
                                ) {
                                    Icon(imageVector = tab.icon, contentDescription = tabLabel)
                                }
                            } else {
                                Icon(imageVector = tab.icon, contentDescription = tabLabel)
                            }
                        },
                        label = {
                            Text(
                                text = tabLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.primary,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = ChillBottomTab.HOME.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(ChillBottomTab.HOME.route) {
                HomeScreen(
                    menuUiState = menuUiState,
                    onSearchQueryChange = menuViewModel::onSearchQueryChange,
                    onSelectCategory = menuViewModel::selectCategory,
                    onResetFilters = menuViewModel::resetFilters,
                    onNavigateToMenu = {
                        menuViewModel.closeFoodDetails()
                        navController.navigate(ChillBottomTab.MENU.route)
                    },
                    onOpenFoodDetails = { foodId ->
                        menuViewModel.openFoodDetails(foodId)
                        navController.navigate(ChillBottomTab.MENU.route)
                    },
                    onAddItemToCart = { foodItem ->
                        cartViewModel.addItemToCart(food = foodItem, quantity = 1)
                    }
                )
            }

            composable(ChillBottomTab.MENU.route) {
                MenuCatalogScreen(
                    uiState = menuUiState,
                    currentUserRole = session.user?.role,
                    onSearchQueryChange = menuViewModel::onSearchQueryChange,
                    onSelectCategory = menuViewModel::selectCategory,
                    onToggleOnlyAvailable = menuViewModel::toggleOnlyAvailableFilter,
                    onToggleFastPrep = menuViewModel::toggleFastPrepFilter,
                    onResetFilters = menuViewModel::resetFilters,
                    onRefreshMenu = menuViewModel::refreshMenu,
                    onOpenFoodDetails = menuViewModel::openFoodDetails,
                    onCloseFoodDetails = menuViewModel::closeFoodDetails,
                    onUpdateDetailQuantity = menuViewModel::updateDetailQuantity,
                    onSpecialInstructionsChange = menuViewModel::onSpecialInstructionsChange,
                    onAddToCart = { foodItem, qty, notes ->
                        cartViewModel.addItemToCart(
                            food = foodItem,
                            quantity = qty,
                            specialInstructions = notes
                        )
                    },
                    onToggleAvailability = menuViewModel::toggleFoodItemAvailability
                )
            }

            composable(ChillBottomTab.CART.route) {
                CartScreen(
                    uiState = cartUiState,
                    onUpdateQuantity = cartViewModel::updateItemQuantity,
                    onRemoveItem = cartViewModel::removeItem,
                    onClearCart = cartViewModel::clearCart,
                    onPromoInputChange = cartViewModel::onPromoCodeInputChange,
                    onApplyPromoCode = cartViewModel::applyPromoCode,
                    onRemovePromoCode = cartViewModel::removePromoCode,
                    onBrowseMenuClick = {
                        navController.navigate(ChillBottomTab.MENU.route)
                    },
                    onProceedToCheckoutClick = {
                        // Connects directly to Phase 7 Checkout screen next
                        navController.navigate(ChillBottomTab.ORDERS.route)
                    }
                )
            }

            composable(ChillBottomTab.ORDERS.route) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    OrderStatusBadge(status = "PREPARING")
                    Spacer(modifier = Modifier.height(12.dp))
                    ChillEmptyStateView(
                        title = "Checkout & Orders (Phases 7–9)",
                        subtitle = "Next up in Phase 7: Delivery address selection, delivery fee rules, promo snapshot, and placing an order.",
                        icon = ChillBottomTab.ORDERS.icon
                    )
                }
            }

            composable(ChillBottomTab.PROFILE.route) {
                AccountPortalScreen(
                    session = session,
                    uiState = authUiState,
                    onFullNameChange = authViewModel::onFullNameChange,
                    onEmailChange = authViewModel::onEmailChange,
                    onPhoneChange = authViewModel::onPhoneChange,
                    onPasswordChange = authViewModel::onPasswordChange,
                    onConfirmPasswordChange = authViewModel::onConfirmPasswordChange,
                    onToggleAuthMode = authViewModel::toggleAuthMode,
                    onSubmitLogin = authViewModel::submitLogin,
                    onSubmitRegistration = authViewModel::submitRegistration,
                    onDemoRoleLogin = authViewModel::signInWithDemoRole,
                    onUpdateProfile = authViewModel::updateProfile,
                    onLogout = authViewModel::logout
                )
            }
        }
    }
}
