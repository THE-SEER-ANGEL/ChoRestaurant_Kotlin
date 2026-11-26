package com.chillrestaurant.app.ui.screens.menu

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.chillrestaurant.app.data.model.FoodItemDto
import com.chillrestaurant.app.data.model.UserRole
import com.chillrestaurant.app.ui.components.CategoryChip
import com.chillrestaurant.app.ui.components.ChillEmptyStateView
import com.chillrestaurant.app.ui.components.ChillPrimaryButton
import com.chillrestaurant.app.ui.components.ChillQuantitySelector
import com.chillrestaurant.app.ui.components.ChillSearchBar
import com.chillrestaurant.app.ui.components.ChillSecondaryButton
import com.chillrestaurant.app.ui.components.ChillTextField
import com.chillrestaurant.app.ui.components.MenuFoodItemCard
import com.chillrestaurant.app.ui.components.toCardUiModel
import com.chillrestaurant.app.ui.theme.ChillEmberPrimary
import com.chillrestaurant.app.ui.theme.ChillSpacing
import com.chillrestaurant.app.ui.theme.ChillStarGold
import com.chillrestaurant.app.ui.theme.StatusCancelledBg
import com.chillrestaurant.app.ui.theme.StatusCancelledText
import com.chillrestaurant.app.ui.theme.StatusReadyBg
import com.chillrestaurant.app.ui.theme.StatusReadyText

fun categoryEmojiForSlug(slug: String): String = when (slug) {
    "signature-grills" -> "🔥"
    "artisan-burgers" -> "🍔"
    "rice-and-bowls" -> "🍛"
    "chilled-drinks" -> "🍹"
    "desserts" -> "🍰"
    else -> "🍽️"
}

/**
 * Dedicated Menu Tab Screen (Phase 5):
 * - Search bar across meal titles, descriptions, and categories
 * - Horizontal Category selector chips
 * - Filter chips ("Available Only", "Fast Prep ≤ 20 min")
 * - Full food item listing with Coil image thumbnails
 * - Opens `FoodDetailScreen` when a customer taps any dish
 */
@Composable
fun MenuCatalogScreen(
    uiState: MenuUiState,
    currentUserRole: UserRole?,
    onSearchQueryChange: (String) -> Unit,
    onSelectCategory: (String) -> Unit,
    onToggleOnlyAvailable: () -> Unit,
    onToggleFastPrep: () -> Unit,
    onResetFilters: () -> Unit,
    onRefreshMenu: () -> Unit,
    onOpenFoodDetails: (Long) -> Unit,
    onCloseFoodDetails: () -> Unit,
    onUpdateDetailQuantity: (Int) -> Unit,
    onSpecialInstructionsChange: (String) -> Unit,
    onAddToCart: (FoodItemDto, Int, String) -> Unit,
    onToggleAvailability: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val selectedFood = uiState.selectedFoodItem
    if (selectedFood != null) {
        FoodDetailScreen(
            item = selectedFood,
            quantity = uiState.detailQuantity,
            specialInstructions = uiState.detailSpecialInstructions,
            currentUserRole = currentUserRole,
            statusMessage = uiState.statusMessage,
            onBackClick = onCloseFoodDetails,
            onIncrementQty = { onUpdateDetailQuantity(1) },
            onDecrementQty = { onUpdateDetailQuantity(-1) },
            onSpecialInstructionsChange = onSpecialInstructionsChange,
            onAddToCartClick = {
                onAddToCart(selectedFood, uiState.detailQuantity, uiState.detailSpecialInstructions)
                onCloseFoodDetails()
            },
            onToggleAvailability = { onToggleAvailability(selectedFood.id) },
            modifier = modifier
        )
        return
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 28.dp)
    ) {
        // 1. Header & Refresh Button
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = ChillSpacing.screenHorizontal,
                        vertical = ChillSpacing.md
                    ),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Chill Menu",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "${uiState.filteredItems.size} freshly prepared dishes",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                IconButton(onClick = onRefreshMenu) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Refresh menu",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        // 2. Search Bar
        item {
            ChillSearchBar(
                query = uiState.searchQuery,
                onQueryChange = onSearchQueryChange,
                modifier = Modifier.padding(horizontal = ChillSpacing.screenHorizontal)
            )
        }

        // 3. Category Chips Row
        item {
            Spacer(modifier = Modifier.height(ChillSpacing.md))
            LazyRow(
                contentPadding = PaddingValues(horizontal = ChillSpacing.screenHorizontal),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item(key = "all") {
                    CategoryChip(
                        name = "All",
                        emoji = "🍽️",
                        isSelected = uiState.selectedCategorySlug.equals("all", ignoreCase = true),
                        onClick = { onSelectCategory("all") }
                    )
                }
                items(uiState.categories, key = { it.id }) { category ->
                    CategoryChip(
                        name = category.name,
                        emoji = categoryEmojiForSlug(category.slug),
                        isSelected = uiState.selectedCategorySlug.equals(category.slug, ignoreCase = true),
                        onClick = { onSelectCategory(category.slug) }
                    )
                }
            }
        }

        // 4. Secondary Filter Chips (Available Only & Fast Prep <= 20 min)
        item {
            Spacer(modifier = Modifier.height(ChillSpacing.xs))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = ChillSpacing.screenHorizontal),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilterChip(
                    selected = uiState.onlyAvailableFilter,
                    onClick = onToggleOnlyAvailable,
                    label = { Text("In Stock Only") },
                    leadingIcon = if (uiState.onlyAvailableFilter) {
                        {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    } else null,
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.primary
                    )
                )

                FilterChip(
                    selected = uiState.fastPrepFilter,
                    onClick = onToggleFastPrep,
                    label = { Text("Fast Prep (≤ 20 min)") },
                    leadingIcon = if (uiState.fastPrepFilter) {
                        {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    } else null,
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.primary
                    )
                )
            }
            Spacer(modifier = Modifier.height(ChillSpacing.xs))
        }

        // 5. Filtered Food Item Cards or Empty State
        if (uiState.filteredItems.isEmpty()) {
            item {
                ChillEmptyStateView(
                    title = "No dishes match your filter",
                    subtitle = "Try clearing your search or turning off filters to view all Chill Restaurant specials.",
                    actionText = "Reset All Filters",
                    onActionClick = onResetFilters
                )
            }
        } else {
            items(uiState.filteredItems, key = { it.id }) { foodItem ->
                val cardModel = foodItem.toCardUiModel()
                MenuFoodItemCard(
                    item = cardModel,
                    onCardClick = { onOpenFoodDetails(foodItem.id) },
                    onAddToCartClick = { onAddToCart(foodItem, 1, "") },
                    modifier = Modifier.padding(
                        horizontal = ChillSpacing.screenHorizontal,
                        vertical = 6.dp
                    )
                )
            }
        }
    }
}

/**
 * Rich Food Details Screen (Phase 5):
 * - Displays high-resolution food photography via Coil `AsyncImage`
 * - Shows price, preparation time, calories, rating, review count, and spice level
 * - Lets customer customize quantity (`- 1 +`) and enter Special Kitchen Instructions
 * - When signed in as `STAFF` or `ADMIN`, provides a live Availability Toggle card
 */
@Composable
fun FoodDetailScreen(
    item: FoodItemDto,
    quantity: Int,
    specialInstructions: String,
    currentUserRole: UserRole?,
    statusMessage: String?,
    onBackClick: () -> Unit,
    onIncrementQty: () -> Unit,
    onDecrementQty: () -> Unit,
    onSpecialInstructionsChange: (String) -> Unit,
    onAddToCartClick: () -> Unit,
    onToggleAvailability: () -> Unit,
    modifier: Modifier = Modifier
) {
    val lineTotal = "GH₵%,.2f".format(item.price * quantity)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
    ) {
        // 1. Hero Food Photo Banner with Back Button & Badges
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(260.dp)
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(ChillEmberPrimary, Color(0xFF7C2D12))
                    )
                )
        ) {
            if (!item.imageUrl.isNullOrBlank()) {
                AsyncImage(
                    model = item.imageUrl,
                    contentDescription = item.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Back Button Top-Left
            IconButton(
                onClick = onBackClick,
                modifier = Modifier
                    .padding(16.dp)
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.9f))
                    .align(Alignment.TopStart)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back to menu",
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }

            // Availability Pill Top-Right
            Surface(
                color = if (item.isAvailable) StatusReadyBg else StatusCancelledBg,
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .padding(16.dp)
                    .align(Alignment.TopEnd)
            ) {
                Text(
                    text = if (item.isAvailable) "Available Now" else "Sold Out",
                    color = if (item.isAvailable) StatusReadyText else StatusCancelledText,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }

        // 2. Main Dish Information Content
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(ChillSpacing.screenHorizontal)
        ) {
            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = item.categoryName.uppercase(),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = item.formattedPrice,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 3. Attribute Badges Row (Rating, Prep Time, Calories, Spice Level)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Rating Pill
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = "Rating",
                            tint = ChillStarGold,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "${item.averageRating} (${item.reviewCount})",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Prep Time Pill
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Schedule,
                            contentDescription = "Preparation time",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "${item.estimatedPrepMinutes} mins",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                // Calories Pill
                if (item.calories != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = "${item.calories} kcal",
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }

                // Spice Level Pill
                if (item.spicyLevel > 0) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.LocalFireDepartment,
                                contentDescription = "Spicy",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(2.dp))
                            Text(
                                text = "Spice x${item.spicyLevel}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = "About this Dish",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = item.description,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(20.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
            Spacer(modifier = Modifier.height(16.dp))

            // 4. Special Kitchen Instructions & Quantity Control
            ChillTextField(
                value = specialInstructions,
                onValueChange = onSpecialInstructionsChange,
                label = "Special Kitchen Instructions (Optional)",
                placeholder = "e.g., Sauce on the side, extra crispy wedges",
                singleLine = false
            )

            Spacer(modifier = Modifier.height(18.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Quantity",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                ChillQuantitySelector(
                    quantity = quantity,
                    onIncrement = onIncrementQty,
                    onDecrement = onDecrementQty
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            ChillPrimaryButton(
                text = if (item.isAvailable) "Add $quantity to Cart • $lineTotal" else "Currently Sold Out",
                onClick = onAddToCartClick,
                enabled = item.isAvailable,
                leadingIcon = Icons.Default.ShoppingCart
            )

            // 5. Role-Protected Staff / Admin Availability Management Card
            if (currentUserRole == UserRole.STAFF || currentUserRole == UserRole.ADMIN) {
                Spacer(modifier = Modifier.height(24.dp))
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "${currentUserRole.name} Menu Control",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Authorized staff and admins can toggle live kitchen availability for this item:",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (!statusMessage.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = statusMessage,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        ChillSecondaryButton(
                            text = if (item.isAvailable) "Mark Dish as Sold Out" else "Mark Dish as Available",
                            onClick = onToggleAvailability
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(28.dp))
        }
    }
}
