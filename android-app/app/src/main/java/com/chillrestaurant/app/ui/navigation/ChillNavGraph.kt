package com.chillrestaurant.app.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import com.chillrestaurant.app.ui.screens.checkout.CheckoutScreen
import com.chillrestaurant.app.ui.screens.checkout.CheckoutViewModel
import com.chillrestaurant.app.ui.screens.home.HomeScreen
import com.chillrestaurant.app.ui.screens.menu.MenuCatalogScreen
import com.chillrestaurant.app.ui.screens.menu.MenuViewModel
import com.chillrestaurant.app.ui.theme.ChillSpacing

private const val ROUTE_CHECKOUT = "checkout"

/**
 * Main Navigation Compose host with Material 3 bottom navigation bar.
 *
 * Connects:
 * - HomeScreen (Phases 3 & 5)
 * - MenuCatalogScreen & FoodDetailScreen (Phase 5)
 * - CartScreen & CartViewModel (Phase 6)
 * - CheckoutScreen & OrderConfirmationScreen (Phase 7)
 * - AccountPortalScreen / AuthViewModel (Phase 4)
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

    val checkoutViewModel: CheckoutViewModel = viewModel(
        factory = CheckoutViewModel.provideFactory(
            apiService = appContainer.apiService,
            sessionDataStore = appContainer.sessionDataStore
        )
    )
    val checkoutUiState by checkoutViewModel.uiState.collectAsStateWithLifecycle()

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
                    val selected = currentRoute == tab.route ||
                        (tab == ChillBottomTab.CART && currentRoute == ROUTE_CHECKOUT)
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
                        checkoutViewModel.clearConfirmation()
                        checkoutViewModel.loadAddresses()
                        navController.navigate(ROUTE_CHECKOUT)
                    }
                )
            }

            composable(ROUTE_CHECKOUT) {
                CheckoutScreen(
                    cart = cartUiState.cart,
                    uiState = checkoutUiState,
                    onBackToCartClick = { navController.popBackStack() },
                    onSelectAddress = checkoutViewModel::selectAddress,
                    onToggleAddAddressForm = checkoutViewModel::toggleAddAddressForm,
                    onNewAddressLabelChange = checkoutViewModel::onNewAddressLabelChange,
                    onNewRecipientNameChange = checkoutViewModel::onNewRecipientNameChange,
                    onNewRecipientPhoneChange = checkoutViewModel::onNewRecipientPhoneChange,
                    onNewStreetAddressChange = checkoutViewModel::onNewStreetAddressChange,
                    onNewCityChange = checkoutViewModel::onNewCityChange,
                    onNewLandmarkChange = checkoutViewModel::onNewLandmarkChange,
                    onNewDeliveryInstructionsChange = checkoutViewModel::onNewDeliveryInstructionsChange,
                    onSaveNewAddress = checkoutViewModel::saveNewAddress,
                    onSelectPaymentMethod = checkoutViewModel::selectPaymentMethod,
                    onCustomerNotesChange = checkoutViewModel::onCustomerNotesChange,
                    onPlaceOrderClick = {
                        checkoutViewModel.placeOrder(
                            cart = cartUiState.cart,
                            onOrderPlacedSuccess = {
                                cartViewModel.clearCart()
                            }
                        )
                    },
                    onInitializePaystackClick = checkoutViewModel::initializePaystackPayment,
                    onVerifyPaystackClick = checkoutViewModel::verifyPaystackPayment,
                    onViewOrdersClick = {
                        checkoutViewModel.clearConfirmation()
                        navController.navigate(ChillBottomTab.ORDERS.route) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                        }
                    },
                    onBackToHomeClick = {
                        checkoutViewModel.clearConfirmation()
                        navController.navigate(ChillBottomTab.HOME.route) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                        }
                    }
                )
            }

            composable(ChillBottomTab.ORDERS.route) {
                val recentOrders = checkoutUiState.placedOrdersHistory
                if (recentOrders.isEmpty()) {
                    ChillEmptyStateView(
                        title = "No Orders Placed Yet",
                        subtitle = "Add your favorite meals to the cart and complete checkout to track your orders here. Full Paystack payment verification & Order lifecycle tracking arrive in Phases 8 & 9.",
                        icon = ChillBottomTab.ORDERS.icon,
                        actionText = "Browse Menu",
                        onActionClick = { navController.navigate(ChillBottomTab.MENU.route) },
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.background),
                        contentPadding = PaddingValues(
                            horizontal = ChillSpacing.screenHorizontal,
                            vertical = ChillSpacing.md
                        ),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            Text(
                                text = "Your Orders",
                                style = MaterialTheme.typography.headlineLarge,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        items(recentOrders, key = { it.orderNumber }) { order ->
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = order.orderNumber,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                        OrderStatusBadge(status = order.status.name)
                                    }
                                    Text(
                                        text = "${order.items.sumOf { it.quantity }} item(s) • ${order.formattedTotal} (${order.paymentMethod.name})",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = order.deliveryAddressSnapshot,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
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
