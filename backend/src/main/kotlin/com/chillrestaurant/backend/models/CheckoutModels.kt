package com.chillrestaurant.backend.models

import kotlinx.serialization.Serializable

/**
 * Customer delivery address representation returned by `/api/v1/addresses`.
 */
@Serializable
data class AddressDto(
    val id: Long,
    val userId: Long,
    val label: String,
    val recipientName: String,
    val recipientPhone: String,
    val streetAddress: String,
    val city: String,
    val state: String? = null,
    val postalCode: String? = null,
    val landmark: String? = null,
    val deliveryInstructions: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val isDefault: Boolean = false,
    val estimatedDeliveryFee: Double = 1200.0
)

/**
 * Request payload for creating or updating a customer delivery address.
 */
@Serializable
data class SaveAddressRequest(
    val label: String,
    val recipientName: String,
    val recipientPhone: String,
    val streetAddress: String,
    val city: String,
    val state: String? = null,
    val postalCode: String? = null,
    val landmark: String? = null,
    val deliveryInstructions: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val isDefault: Boolean = false
)

/**
 * Optional line item input when placing an order.
 * Notice: NO price field exists here. The backend always looks up the authoritative price
 * from `food_items` in PostgreSQL.
 */
@Serializable
data class CheckoutLineItemInput(
    val foodItemId: Long,
    val quantity: Int,
    val specialInstructions: String? = null
)

/**
 * Request payload for `POST /api/v1/checkout/orders`.
 */
@Serializable
data class PlaceOrderRequest(
    val deliveryAddressId: Long,
    val paymentMethod: PaymentMethod,
    val promoCode: String? = null,
    val customerNotes: String? = null,
    val items: List<CheckoutLineItemInput>? = null
)

/**
 * Historical order item snapshot returned inside `OrderDto`.
 */
@Serializable
data class OrderItemDto(
    val id: Long,
    val foodItemId: Long? = null,
    val foodNameSnapshot: String,
    val unitPriceSnapshot: Double,
    val quantity: Int,
    val lineTotal: Double,
    val specialInstructions: String? = null
)

/**
 * Status transition log entry from `order_status_history`.
 */
@Serializable
data class OrderStatusHistoryDto(
    val id: Long,
    val previousStatus: OrderStatus? = null,
    val newStatus: OrderStatus,
    val changedByUserId: Long? = null,
    val note: String? = null,
    val createdAt: String
)

/**
 * Complete Order representation with immutable price, delivery fee, promo, and address snapshots.
 */
@Serializable
data class OrderDto(
    val id: Long,
    val orderNumber: String,
    val customerId: Long,
    val deliveryAddressId: Long? = null,
    val deliveryAddressSnapshot: String,
    val recipientNameSnapshot: String,
    val recipientPhoneSnapshot: String,
    val status: OrderStatus,
    val paymentMethod: PaymentMethod,
    val paymentStatus: OrderPaymentStatus,
    val subtotalAmount: Double,
    val discountAmount: Double,
    val deliveryFeeSnapshot: Double,
    val totalAmount: Double,
    val promoCodeSnapshot: String? = null,
    val customerNotes: String? = null,
    val cancellationReason: String? = null,
    val estimatedDeliveryAt: String? = null,
    val createdAt: String,
    val items: List<OrderItemDto> = emptyList(),
    val statusHistory: List<OrderStatusHistoryDto> = emptyList(),
    val paymentReference: String? = null
)
