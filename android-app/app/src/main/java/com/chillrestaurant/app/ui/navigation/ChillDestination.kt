package com.chillrestaurant.app.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * Top-level navigation destinations for the Chill Restaurant app.
 */
enum class ChillBottomTab(
    val route: String,
    val label: String,
    val icon: ImageVector
) {
    HOME(
        route = "home",
        label = "Home",
        icon = Icons.Default.Home
    ),
    MENU(
        route = "menu",
        label = "Menu",
        icon = Icons.Default.RestaurantMenu
    ),
    CART(
        route = "cart",
        label = "Cart",
        icon = Icons.Default.ShoppingCart
    ),
    ORDERS(
        route = "orders",
        label = "Orders",
        icon = Icons.Default.ReceiptLong
    ),
    PROFILE(
        route = "profile",
        label = "Profile",
        icon = Icons.Default.Person
    )
}
