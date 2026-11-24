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
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.chillrestaurant.app.data.model.FoodItemDto
import com.chillrestaurant.app.ui.components.CategoryChip
import com.chillrestaurant.app.ui.components.ChillEmptyStateView
import com.chillrestaurant.app.ui.components.ChillSearchBar
import com.chillrestaurant.app.ui.components.FeaturedMealCard
import com.chillrestaurant.app.ui.components.MenuFoodItemCard
import com.chillrestaurant.app.ui.components.PromoCampaignBannerCard
import com.chillrestaurant.app.ui.components.toCardUiModel
import com.chillrestaurant.app.ui.screens.menu.MenuUiState
import com.chillrestaurant.app.ui.screens.menu.categoryEmojiForSlug
import com.chillrestaurant.app.ui.theme.ChillSpacing
import kotlinx.coroutines.launch

/**
 * Customer Home Screen connected to `MenuViewModel` (Phases 3 & 5).
 */
@Composable
fun HomeScreen(
    menuUiState: MenuUiState,
    onSearchQueryChange: (String) -> Unit,
    onSelectCategory: (String) -> Unit,
    onResetFilters: () -> Unit,
    onNavigateToMenu: () -> Unit,
    onOpenFoodDetails: (Long) -> Unit,
    onAddItemToCart: (FoodItemDto) -> Unit,
    modifier: Modifier = Modifier
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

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
                        query = menuUiState.searchQuery,
                        onQueryChange = onSearchQueryChange
                    )
                }
            }

            // 3. Promotional Campaign Hero Card
            val campaign = menuUiState.activeCampaign
            if (campaign != null) {
                item {
                    Spacer(modifier = Modifier.height(ChillSpacing.md))
                    PromoCampaignBannerCard(
                        badgeText = "WEEKEND CHILL FEAST • LIMITED TIME",
                        title = campaign.title,
                        subtitle = campaign.description,
                        promoCode = campaign.promoCode ?: "CHILL20",
                        onBannerClick = onNavigateToMenu,
                        modifier = Modifier.padding(horizontal = ChillSpacing.screenHorizontal)
                    )
                }
            }

            // 4. Horizontal Category Selector Chips
            item {
                Spacer(modifier = Modifier.height(ChillSpacing.lg))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = ChillSpacing.screenHorizontal),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item(key = "all") {
                        CategoryChip(
                            name = "All",
                            emoji = "🍽️",
                            isSelected = menuUiState.selectedCategorySlug.equals("all", ignoreCase = true),
                            onClick = { onSelectCategory("all") }
                        )
                    }
                    items(menuUiState.categories, key = { it.id }) { category ->
                        CategoryChip(
                            name = category.name,
                            emoji = categoryEmojiForSlug(category.slug),
                            isSelected = menuUiState.selectedCategorySlug.equals(category.slug, ignoreCase = true),
                            onClick = { onSelectCategory(category.slug) }
                        )
                    }
                }
            }

            // 5. Chef's Featured Specials Carousel
            if (menuUiState.searchQuery.isBlank() && menuUiState.selectedCategorySlug.equals("all", ignoreCase = true)) {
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
                        items(menuUiState.featuredItems, key = { it.id }) { meal ->
                            FeaturedMealCard(
                                item = meal.toCardUiModel(),
                                onCardClick = { onOpenFoodDetails(meal.id) },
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
                val selectedCategoryTitle = menuUiState.categories
                    .firstOrNull { it.slug.equals(menuUiState.selectedCategorySlug, ignoreCase = true) }
                    ?.name ?: "Popular Menu Items"
                SectionHeaderRow(
                    title = selectedCategoryTitle,
                    actionText = "Full Menu",
                    onActionClick = onNavigateToMenu,
                    modifier = Modifier.padding(horizontal = ChillSpacing.screenHorizontal)
                )
                Spacer(modifier = Modifier.height(ChillSpacing.xs))
            }

            // 7. Filtered Menu Items or Empty State
            if (menuUiState.filteredItems.isEmpty()) {
                item {
                    ChillEmptyStateView(
                        title = "No matching meals found",
                        subtitle = "Try clearing your search or choosing another food category.",
                        actionText = "Reset Filters",
                        onActionClick = onResetFilters
                    )
                }
            } else {
                items(menuUiState.filteredItems, key = { it.id }) { meal ->
                    MenuFoodItemCard(
                        item = meal.toCardUiModel(),
                        onCardClick = { onOpenFoodDetails(meal.id) },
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
