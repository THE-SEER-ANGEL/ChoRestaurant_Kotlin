package com.chillrestaurant.app.ui.screens.cart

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.chillrestaurant.app.data.model.CartDto
import com.chillrestaurant.app.data.model.CartItemDto
import com.chillrestaurant.app.ui.components.ChillEmptyStateView
import com.chillrestaurant.app.ui.components.ChillPrimaryButton
import com.chillrestaurant.app.ui.components.ChillQuantitySelector
import com.chillrestaurant.app.ui.components.ChillTextField
import com.chillrestaurant.app.ui.theme.ChillEmberPrimary
import com.chillrestaurant.app.ui.theme.ChillSpacing

/**
 * Shopping Cart Screen (Phase 6):
 * - Displays all added cart items with quantity controls (`- 1 +`), special instructions, and delete buttons
 * - Supports promo code validation (`CHILL20`, `WELCOME1000`) with 1-tap quick chips
 * - Shows a clear financial summary (Subtotal, Promo Discount, Estimated Delivery Fee, and Total Amount)
 */
@Composable
fun CartScreen(
    uiState: CartUiState,
    onUpdateQuantity: (Long, Int) -> Unit,
    onRemoveItem: (Long) -> Unit,
    onClearCart: () -> Unit,
    onPromoInputChange: (String) -> Unit,
    onApplyPromoCode: (String?) -> Unit,
    onRemovePromoCode: () -> Unit,
    onBrowseMenuClick: () -> Unit,
    onProceedToCheckoutClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cart = uiState.cart

    if (cart.items.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
            contentAlignment = Alignment.Center
        ) {
            ChillEmptyStateView(
                title = "Your Chill Cart is Empty",
                subtitle = "Explore our flame-grilled chicken, burgers, jollof bowls, and chilled drinks to start your order.",
                icon = Icons.Default.ShoppingCart,
                actionText = "Explore Menu",
                onActionClick = onBrowseMenuClick
            )
        }
        return
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(
            start = ChillSpacing.screenHorizontal,
            end = ChillSpacing.screenHorizontal,
            top = ChillSpacing.md,
            bottom = 32.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Header Row with Item Count & Clear Cart Action
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Your Order Cart",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "${cart.totalItemsCount} item(s) ready for checkout",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                TextButton(onClick = onClearCart) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = "Clear cart",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Clear",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // 2. Cart Line Items
        items(cart.items, key = { it.foodItemId }) { item ->
            CartLineItemCard(
                item = item,
                onIncrement = { onUpdateQuantity(item.foodItemId, item.quantity + 1) },
                onDecrement = { onUpdateQuantity(item.foodItemId, item.quantity - 1) },
                onRemove = { onRemoveItem(item.foodItemId) }
            )
        }

        // 3. Promotional Code Card
        item {
            Spacer(modifier = Modifier.height(4.dp))
            PromoCodeSectionCard(
                uiState = uiState,
                onPromoInputChange = onPromoInputChange,
                onApplyPromoCode = onApplyPromoCode,
                onRemovePromoCode = onRemovePromoCode
            )
        }

        // 4. Financial Breakdown Summary Card (Subtotal, Discount, Delivery Fee, Total)
        item {
            CartFinancialSummaryCard(cart = cart)
        }

        // 5. Proceed to Checkout CTA Button
        item {
            Spacer(modifier = Modifier.height(4.dp))
            ChillPrimaryButton(
                text = "Proceed to Checkout • ${cart.formattedTotal}",
                onClick = onProceedToCheckoutClick,
                leadingIcon = Icons.Default.ShoppingBag
            )
        }
    }
}

@Composable
private fun CartLineItemCard(
    item: CartItemDto,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Dish Thumbnail
            Box(
                modifier = Modifier
                    .size(80.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        brush = Brush.linearGradient(
                            colors = listOf(ChillEmberPrimary, Color(0xFFB45309))
                        )
                    )
            ) {
                if (!item.imageUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = item.imageUrl,
                        contentDescription = item.foodName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.foodName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${item.formattedUnitPrice} each • ${item.estimatedPrepMinutes}m prep",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    IconButton(
                        onClick = onRemove,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Remove item",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                if (!item.specialInstructions.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "Note: ${item.specialInstructions}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = item.formattedLineTotal,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.ExtraBold
                    )

                    ChillQuantitySelector(
                        quantity = item.quantity,
                        onIncrement = onIncrement,
                        onDecrement = onDecrement
                    )
                }
            }
        }
    }
}

@Composable
private fun PromoCodeSectionCard(
    uiState: CartUiState,
    onPromoInputChange: (String) -> Unit,
    onApplyPromoCode: (String?) -> Unit,
    onRemovePromoCode: () -> Unit,
    modifier: Modifier = Modifier
) {
    val appliedPromo = uiState.cart.appliedPromo

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.LocalOffer,
                    contentDescription = "Promo code",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Promotional Code",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (appliedPromo != null) {
                Surface(
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${appliedPromo.code} APPLIED (${appliedPromo.formattedDiscount})",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.tertiary,
                                fontWeight = FontWeight.ExtraBold
                            )
                            if (!appliedPromo.description.isNullOrBlank()) {
                                Text(
                                    text = appliedPromo.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            }
                        }
                        IconButton(onClick = onRemovePromoCode) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Remove promo code",
                                tint = MaterialTheme.colorScheme.tertiary
                            )
                        }
                    }
                }
            } else {
                ChillTextField(
                    value = uiState.promoCodeInput,
                    onValueChange = onPromoInputChange,
                    label = "Enter Promo Code",
                    placeholder = "e.g., CHILL20 or WELCOME1000",
                    errorMessage = uiState.errorMessage,
                    trailingIcon = {
                        TextButton(
                            onClick = { onApplyPromoCode(null) },
                            modifier = Modifier.padding(end = 4.dp)
                        ) {
                            Text(
                                text = "APPLY",
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AssistChip(
                        onClick = { onApplyPromoCode("CHILL20") },
                        label = {
                            Text(
                                text = "Tap: CHILL20 (20% OFF)",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                        },
                        colors = AssistChipDefaults.assistChipColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            labelColor = MaterialTheme.colorScheme.primary
                        )
                    )

                    AssistChip(
                        onClick = { onApplyPromoCode("WELCOME1000") },
                        label = {
                            Text(
                                text = "Tap: WELCOME1000 (-₦1,000)",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                        },
                        colors = AssistChipDefaults.assistChipColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun CartFinancialSummaryCard(
    cart: CartDto,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Order Summary",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            SummaryLineRow(
                label = "Subtotal (${cart.totalItemsCount} items)",
                value = cart.formattedSubtotal
            )

            if (cart.discountAmount > 0.0) {
                SummaryLineRow(
                    label = "Promo Discount (${cart.appliedPromo?.code ?: "PROMO"})",
                    value = cart.formattedDiscount,
                    valueColor = MaterialTheme.colorScheme.tertiary
                )
            }

            SummaryLineRow(
                label = "Estimated Delivery Fee",
                value = cart.formattedDeliveryFee
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Total Amount",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = cart.formattedTotal,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}

@Composable
private fun SummaryLineRow(
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Bold,
            color = valueColor
        )
    }
}
