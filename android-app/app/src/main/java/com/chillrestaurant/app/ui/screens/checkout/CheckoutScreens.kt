package com.chillrestaurant.app.ui.screens.checkout

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddLocationAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.chillrestaurant.app.data.model.AddressDto
import com.chillrestaurant.app.data.model.CartDto
import com.chillrestaurant.app.data.model.OrderDto
import com.chillrestaurant.app.data.model.PaymentMethod
import com.chillrestaurant.app.ui.components.ChillPrimaryButton
import com.chillrestaurant.app.ui.components.ChillSecondaryButton
import com.chillrestaurant.app.ui.components.ChillTextField
import com.chillrestaurant.app.ui.components.OrderStatusBadge
import com.chillrestaurant.app.ui.theme.ChillSpacing

/**
 * Phase 7 Checkout Screen:
 * 1. Saved Delivery Address Selector (with zone delivery fee badge & expandable "+ Add Address" form)
 * 2. Payment Method Selector (`PAYSTACK` or `CASH_ON_DELIVERY`)
 * 3. Customer Delivery / Kitchen Notes
 * 4. Final Snapshot Summary & "Place Order" button
 */
@Composable
fun CheckoutScreen(
    cart: CartDto,
    uiState: CheckoutUiState,
    onBackToCartClick: () -> Unit,
    onSelectAddress: (Long) -> Unit,
    onToggleAddAddressForm: () -> Unit,
    onNewAddressLabelChange: (String) -> Unit,
    onNewRecipientNameChange: (String) -> Unit,
    onNewRecipientPhoneChange: (String) -> Unit,
    onNewStreetAddressChange: (String) -> Unit,
    onNewCityChange: (String) -> Unit,
    onNewLandmarkChange: (String) -> Unit,
    onNewDeliveryInstructionsChange: (String) -> Unit,
    onSaveNewAddress: () -> Unit,
    onSelectPaymentMethod: (PaymentMethod) -> Unit,
    onCustomerNotesChange: (String) -> Unit,
    onPlaceOrderClick: () -> Unit,
    onViewOrdersClick: () -> Unit,
    onBackToHomeClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val placedOrder = uiState.latestPlacedOrder
    if (placedOrder != null) {
        OrderConfirmationScreen(
            order = placedOrder,
            onViewOrdersClick = onViewOrdersClick,
            onBackToHomeClick = onBackToHomeClick,
            modifier = modifier
        )
        return
    }

    val selectedAddress = uiState.selectedAddress
    val deliveryFee = selectedAddress?.estimatedDeliveryFee ?: cart.estimatedDeliveryFee
    val finalTotal = (cart.subtotalAmount - cart.discountAmount).coerceAtLeast(0.0) + deliveryFee
    val formattedTotal = "₦%,.0f".format(finalTotal)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = ChillSpacing.screenHorizontal, vertical = ChillSpacing.md),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Top Bar with Back to Cart Button
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            IconButton(
                onClick = onBackToCartClick,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back to Cart"
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = "Checkout",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "Review your delivery address, payment method, and order total",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (!uiState.errorMessage.isNullOrBlank()) {
            Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = uiState.errorMessage,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(14.dp)
                )
            }
        }

        // 2. Delivery Address Selection Section
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.LocationOn,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "1. Delivery Address",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    TextButton(onClick = onToggleAddAddressForm) {
                        Icon(
                            imageVector = Icons.Default.AddLocationAlt,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (uiState.isAddingNewAddress) "Cancel" else "Add New",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                if (uiState.isAddingNewAddress) {
                    NewAddressForm(
                        uiState = uiState,
                        onLabelChange = onNewAddressLabelChange,
                        onRecipientNameChange = onNewRecipientNameChange,
                        onRecipientPhoneChange = onNewRecipientPhoneChange,
                        onStreetAddressChange = onNewStreetAddressChange,
                        onCityChange = onNewCityChange,
                        onLandmarkChange = onNewLandmarkChange,
                        onDeliveryInstructionsChange = onNewDeliveryInstructionsChange,
                        onSaveClick = onSaveNewAddress
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                }

                uiState.addresses.forEach { address ->
                    AddressOptionCard(
                        address = address,
                        isSelected = address.id == uiState.selectedAddress?.id,
                        onClick = { onSelectAddress(address.id) }
                    )
                }
            }
        }

        // 3. Payment Method Selection Section
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Payments,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "2. Payment Method",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                PaymentMethod.entries.forEach { method ->
                    val selected = uiState.selectedPaymentMethod == method
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onSelectPaymentMethod(method) },
                        shape = RoundedCornerShape(16.dp),
                        color = if (selected) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                        },
                        border = if (selected) {
                            BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                        } else null
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = selected,
                                onClick = { onSelectPaymentMethod(method) }
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = method.displayTitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = method.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(
                                imageVector = Icons.Default.CreditCard,
                                contentDescription = null,
                                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // 4. Customer Delivery & Kitchen Notes
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "3. Order & Delivery Notes (Optional)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                ChillTextField(
                    value = uiState.customerNotes,
                    onValueChange = onCustomerNotesChange,
                    label = "Note for Kitchen or Rider",
                    placeholder = "e.g., Pack extra napkins, call when arriving",
                    singleLine = false
                )
            }
        }

        // 5. Final Snapshot Order Summary
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "4. Final Order Breakdown",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )

                cart.items.forEach { item ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${item.quantity}x ${item.foodName}",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = item.formattedLineTotal,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Subtotal", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(cart.formattedSubtotal, fontWeight = FontWeight.Bold)
                }

                if (cart.discountAmount > 0.0) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Promo Discount (${cart.appliedPromo?.code ?: "PROMO"})",
                            color = MaterialTheme.colorScheme.tertiary
                        )
                        Text(
                            text = cart.formattedDiscount,
                            color = MaterialTheme.colorScheme.tertiary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Zone Delivery Fee (${selectedAddress?.city ?: "Lagos"})",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "₦%,.0f".format(deliveryFee),
                        fontWeight = FontWeight.Bold
                    )
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Total to Pay",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = formattedTotal,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }

        ChillPrimaryButton(
            text = "Place Order • $formattedTotal",
            onClick = onPlaceOrderClick,
            isLoading = uiState.isSubmitting
        )

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun AddressOptionCard(
    address: AddressDto,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = if (isSelected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
        },
        border = if (isSelected) {
            BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
        } else null
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.Top
        ) {
            RadioButton(
                selected = isSelected,
                onClick = onClick
            )
            Spacer(modifier = Modifier.width(6.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primary,
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = address.label.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimary,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }

                    Text(
                        text = "Fee: ${address.formattedDeliveryFee}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = "${address.recipientName} • ${address.recipientPhone}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = address.fullAddressLine,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun NewAddressForm(
    uiState: CheckoutUiState,
    onLabelChange: (String) -> Unit,
    onRecipientNameChange: (String) -> Unit,
    onRecipientPhoneChange: (String) -> Unit,
    onStreetAddressChange: (String) -> Unit,
    onCityChange: (String) -> Unit,
    onLandmarkChange: (String) -> Unit,
    onDeliveryInstructionsChange: (String) -> Unit,
    onSaveClick: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = "New Delivery Address",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        ChillTextField(
            value = uiState.newAddressLabel,
            onValueChange = onLabelChange,
            label = "Address Label (e.g., Home, Office)"
        )
        ChillTextField(
            value = uiState.newRecipientName,
            onValueChange = onRecipientNameChange,
            label = "Recipient Full Name",
            placeholder = "Ada Okafor"
        )
        ChillTextField(
            value = uiState.newRecipientPhone,
            onValueChange = onRecipientPhoneChange,
            label = "Recipient Phone Number",
            placeholder = "+234 803 111 2233"
        )
        ChillTextField(
            value = uiState.newStreetAddress,
            onValueChange = onStreetAddressChange,
            label = "Street Address & House Number",
            placeholder = "14 Adeola Odeku Street"
        )
        ChillTextField(
            value = uiState.newCity,
            onValueChange = onCityChange,
            label = "City / Area (Determines Zone Delivery Fee)",
            placeholder = "Victoria Island, Ikeja, Lekki, Ajah..."
        )
        ChillTextField(
            value = uiState.newLandmark,
            onValueChange = onLandmarkChange,
            label = "Nearest Landmark (Optional)",
            placeholder = "Opposite Mega Plaza"
        )
        ChillTextField(
            value = uiState.newDeliveryInstructions,
            onValueChange = onDeliveryInstructionsChange,
            label = "Delivery Instructions (Optional)",
            placeholder = "Ring security intercom at Gate B"
        )
        ChillSecondaryButton(
            text = "Save & Select Address",
            onClick = onSaveClick
        )
    }
}

/**
 * Order Confirmation Screen shown immediately after an order is created in Phase 7.
 * Displays all immutable snapshots (`orderNumber`, `deliveryAddressSnapshot`, `foodNameSnapshot`,
 * `unitPriceSnapshot`, `deliveryFeeSnapshot`, `promoCodeSnapshot`, and `statusHistory`).
 */
@Composable
fun OrderConfirmationScreen(
    order: OrderDto,
    onViewOrdersClick: () -> Unit,
    onBackToHomeClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = ChillSpacing.screenHorizontal, vertical = ChillSpacing.lg),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Box(
            modifier = Modifier
                .size(76.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.tertiaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = "Order Confirmed",
                tint = MaterialTheme.colorScheme.tertiary,
                modifier = Modifier.size(44.dp)
            )
        }

        Text(
            text = "Order Placed Successfully!",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.ExtraBold
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(50)
            ) {
                Text(
                    text = order.orderNumber,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
            OrderStatusBadge(status = order.status.name)
        }

        // Snapshot Receipt Card
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Order Receipt & Snapshots",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = "Delivering To: ${order.recipientNameSnapshot} (${order.recipientPhoneSnapshot})",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = order.deliveryAddressSnapshot,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))

                order.items.forEach { item ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${item.quantity}x ${item.foodNameSnapshot}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${item.formattedUnitPrice} unit snapshot",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = item.formattedLineTotal,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Subtotal Snapshot")
                    Text(order.formattedSubtotal, fontWeight = FontWeight.Bold)
                }

                if (order.discountAmount > 0.0) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Promo Snapshot (${order.promoCodeSnapshot ?: "PROMO"})",
                            color = MaterialTheme.colorScheme.tertiary
                        )
                        Text(
                            text = order.formattedDiscount,
                            color = MaterialTheme.colorScheme.tertiary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Delivery Fee Snapshot")
                    Text(order.formattedDeliveryFee, fontWeight = FontWeight.Bold)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Total (${order.paymentMethod.name})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = order.formattedTotal,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }

        ChillPrimaryButton(
            text = "View Order Progress & Payment",
            onClick = onViewOrdersClick,
            leadingIcon = Icons.Default.ReceiptLong
        )

        ChillSecondaryButton(
            text = "Back to Home",
            onClick = onBackToHomeClick
        )
    }
}
