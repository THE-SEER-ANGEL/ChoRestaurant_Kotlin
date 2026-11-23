package com.chillrestaurant.app.ui.screens.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.chillrestaurant.app.ui.components.CategoryChip
import com.chillrestaurant.app.ui.components.ChillEmptyStateView
import com.chillrestaurant.app.ui.components.ChillSearchBar
import com.chillrestaurant.app.ui.components.FeaturedMealCard
import com.chillrestaurant.app.ui.components.FoodCardUiModel
import com.chillrestaurant.app.ui.components.MenuFoodItemCard
import com.chillrestaurant.app.ui.components.PromoCampaignBannerCard
import com.chillrestaurant.app.ui.theme.ChillSpacing
import kotlinx.coroutines.launch

private data class CategoryChipModel(
    val id: String,
    val name: String,
    val emoji: String
)

private val sampleCategories = listOf(
    CategoryChipModel("all", "All", "🍽️"),
    CategoryChipModel("signature-grills", "Signature Grills", "🔥"),
    CategoryChipModel("artisan-burgers", "Artisan Burgers", "🍔"),
    CategoryChipModel("rice-and-bowls", "Rice & Bowls", "🍛"),
    CategoryChipModel("chilled-drinks", "Chilled Drinks", "🍹"),
    CategoryChipModel("desserts", "Desserts", "🍰")
)

private val sampleMeals = listOf(
    FoodCardUiModel(
        id = 1L,
        name = "Smoky Peri-Peri Half Chicken",
        categoryName = "Signature Grills",
        description = "Flame-grilled half chicken marinated for 24 hours in our house herb & peri-peri glaze with seasoned wedges.",
        priceFormatted = "₦8,500",
        prepTimeMinutes = 25,
        rating = 4.9,
        reviewCount = 128,
        calories = 780,
        spicyLevel = 2,
        isAvailable = true,
        isFeatured = true,
        accentColorHex = 0xFFD84315
    ),
    FoodCardUiModel(
        id = 2L,
        name = "Double Smash Truffle Burger",
        categoryName = "Artisan Burgers",
        description = "Two seared prime beef patties, aged cheddar, caramelized onions, crispy shallots, and black truffle aioli on brioche.",
        priceFormatted = "₦7,200",
        prepTimeMinutes = 18,
        rating = 4.8,
        reviewCount = 94,
        calories = 840,
        spicyLevel = 0,
        isAvailable = true,
        isFeatured = true,
        accentColorHex = 0xFFB45309
    ),
    FoodCardUiModel(
        id = 3L,
        name = "Firewood Jollof & Grilled Prawns",
        categoryName = "Rice & Bowls",
        description = "Classic smoky party jollof rice topped with garlic-butter tiger prawns, sweet fried plantain, and fresh slaw.",
        priceFormatted = "₦9,800",
        prepTimeMinutes = 22,
        rating = 4.9,
        reviewCount = 215,
        calories = 690,
        spicyLevel = 2,
        isAvailable = true,
        isFeatured = true,
        accentColorHex = 0xFFC2410C
    ),
    FoodCardUiModel(
        id = 4L,
        name = "Passionfruit & Mint Cooler",
        categoryName = "Chilled Drinks",
        description = "Freshly pressed passionfruit juice infused with muddled garden mint, lime zest, and sparkling water over crushed ice.",
        priceFormatted = "₦2,800",
        prepTimeMinutes = 8,
        rating = 4.7,
        reviewCount = 62,
        calories = 140,
        spicyLevel = 0,
        isAvailable = true,
        isFeatured = false,
        accentColorHex = 0xFF2E7D32
    ),
    FoodCardUiModel(
        id = 5L,
        name = "Honey-Bourbon Glazed Short Ribs",
        categoryName = "Signature Grills",
        description = "Slow-braised and char-finished beef short ribs basted in smoky honey glaze with charred corn.",
        priceFormatted = "₦12,500",
        prepTimeMinutes = 30,
        rating = 5.0,
        reviewCount = 77,
        calories = 920,
        spicyLevel = 1,
        isAvailable = false,
        isFeatured = false,
        accentColorHex = 0xFF7C2D12
    )
)

/**
 * Customer Home Screen built on the Phase 3 Chill Restaurant Design System.
 *
 * Showcases:
 * - Top delivery address bar & notification badge
 * - Search bar with live filtering
 * - Promotional Campaign Banner card
 * - Category filter chips
 * - Horizontal "Chef's Featured Specials" carousel
 * - Vertical "Popular Menu Items" list
 */
@Composable
fun HomeScreen(
    onNavigateToMenu: () -> Unit,
    onAddItemToCart: (FoodCardUiModel) -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategoryName by remember { mutableStateOf("All") }
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    val filteredMeals = remember(searchQuery, selectedCategoryName) {
        sampleMeals.filter { meal ->
            val matchesCategory = selectedCategoryName == "All" ||
                meal.categoryName.equals(selectedCategoryName, ignoreCase = true)
            val matchesSearch = searchQuery.isBlank() ||
                meal.name.contains(searchQuery, ignoreCase = true) ||
                meal.description.contains(searchQuery, ignoreCase = true) ||
                meal.categoryName.contains(searchQuery, ignoreCase = true)
            matchesCategory && matchesSearch
        }
    }

    val featuredMeals = remember { sampleMeals.filter { it.isFeatured } }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(bottom = 28.dp)
        ) {
            // 1. Top Header: Delivery Location Pill + Notification Icon
            item {
                HomeTopBar(
                    currentAddressLabel = "Victoria Island, Lagos",
                    unreadNotifications = 2,
                    modifier = Modifier.padding(
                        horizontal = ChillSpacing.screenHorizontal,
                        vertical = ChillSpacing.md
                    )
                )
            }

            // 2. Brand Greeting & Search Bar
            item {
                Column(
                    modifier = Modifier.padding(horizontal = ChillSpacing.screenHorizontal)
                ) {
                    Text(
                        text = "Craving something smoky & fresh?",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    ChillSearchBar(
                        query = searchQuery,
                        onQueryChange = { searchQuery = it }
                    )
                }
            }

            // 3. Promotional Campaign Hero Card
            item {
                Spacer(modifier = Modifier.height(ChillSpacing.md))
                PromoCampaignBannerCard(
                    badgeText = "WEEKEND CHILL FEAST • LIMITED TIME",
                    title = "20% OFF Signature Grills",
                    subtitle = "Flame-grilled platters & jollof bowls delivered hot to your door.",
                    promoCode = "CHILL20",
                    onBannerClick = onNavigateToMenu,
                    modifier = Modifier.padding(horizontal = ChillSpacing.screenHorizontal)
                )
            }

            // 4. Horizontal Category Selector Chips
            item {
                Spacer(modifier = Modifier.height(ChillSpacing.lg))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = ChillSpacing.screenHorizontal),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(sampleCategories, key = { it.id }) { category ->
                        CategoryChip(
                            name = category.name,
                            emoji = category.emoji,
                            isSelected = selectedCategoryName == category.name,
                            onClick = { selectedCategoryName = category.name }
                        )
                    }
                }
            }

            // 5. Chef's Featured Specials Carousel (shown when no search query is active)
            if (searchQuery.isBlank() && selectedCategoryName == "All") {
                item {
                    Spacer(modifier = Modifier.height(ChillSpacing.lg))
                    SectionHeaderRow(
                        title = "Chef's Featured Specials",
                        actionText = "See All",
                        onActionClick = onNavigateToMenu,
                        modifier = Modifier.padding(horizontal = ChillSpacing.screenHorizontal)
                    )
                    Spacer(modifier = Modifier.height(ChillSpacing.xs))
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = ChillSpacing.screenHorizontal),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        items(featuredMeals, key = { it.id }) { meal ->
                            FeaturedMealCard(
                                item = meal,
                                onCardClick = {},
                                onAddToCartClick = {
                                    onAddItemToCart(meal)
                                    coroutineScope.launch {
                                        snackbarHostState.showSnackbar("Added ${meal.name} to cart")
                                    }
                                }
                            )
                        }
                    }
                }
            }

            // 6. Popular Menu Section Header
            item {
                Spacer(modifier = Modifier.height(ChillSpacing.lg))
                SectionHeaderRow(
                    title = if (selectedCategoryName == "All") "Popular Menu Items" else selectedCategoryName,
                    actionText = "Full Menu",
                    onActionClick = onNavigateToMenu,
                    modifier = Modifier.padding(horizontal = ChillSpacing.screenHorizontal)
                )
                Spacer(modifier = Modifier.height(ChillSpacing.xs))
            }

            // 7. Filtered Menu Items or Empty State
            if (filteredMeals.isEmpty()) {
                item {
                    ChillEmptyStateView(
                        title = "No matching meals found",
                        subtitle = "Try clearing your search or choosing another food category.",
                        actionText = "Reset Filters",
                        onActionClick = {
                            searchQuery = ""
                            selectedCategoryName = "All"
                        }
                    )
                }
            } else {
                items(filteredMeals, key = { it.id }) { meal ->
                    MenuFoodItemCard(
                        item = meal,
                        onCardClick = {},
                        onAddToCartClick = {
                            onAddItemToCart(meal)
                            coroutineScope.launch {
                                snackbarHostState.showSnackbar("Added ${meal.name} to cart")
                            }
                        },
                        modifier = Modifier.padding(
                            horizontal = ChillSpacing.screenHorizontal,
                            vertical = 6.dp
                        )
                    )
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}

@Composable
private fun HomeTopBar(
    currentAddressLabel: String,
    unreadNotifications: Int,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(
                text = "DELIVERING TO",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.LocationOn,
                    contentDescription = "Location",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = currentAddressLabel,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Icon(
                    imageVector = Icons.Default.KeyboardArrowDown,
                    contentDescription = "Change address",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        Surface(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape),
            color = MaterialTheme.colorScheme.surfaceVariant,
            shape = CircleShape
        ) {
            IconButton(onClick = {}) {
                BadgedBox(
                    badge = {
                        if (unreadNotifications > 0) {
                            Badge(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ) {
                                Text(text = unreadNotifications.toString())
                            }
                        }
                    }
                ) {
                    Icon(
                        imageVector = Icons.Default.NotificationsNone,
                        contentDescription = "Notifications",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionHeaderRow(
    title: String,
    actionText: String,
    onActionClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground
        )
        TextButton(onClick = onActionClick) {
            Text(
                text = actionText,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
