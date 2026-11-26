package com.chillrestaurant.app.data.model

import kotlinx.serialization.Serializable

@Serializable
enum class PaymentMethod(val displayTitle: String, val subtitle: String) {
    PAYSTACK(
        displayTitle = "Paystack (Card, Mobile Money, Bank)",
        subtitle = "Instant online payment in GH₵ verified securely by the backend"
    ),
    CASH_ON_DELIVERY(
        displayTitle = "Cash / MoMo on Delivery",
        subtitle = "Pay our Chill Rider when your order arrives at your door"
    )
}

@Serializable
enum class OrderStatus {
    PENDING,
    CONFIRMED,
    PREPARING,
    READY,
    ASSIGNED,
    PICKED_UP,
    DELIVERED,
    CANCELLED
}

@Serializable
enum class OrderPaymentStatus {
    PENDING,
    PAID,
    FAILED,
    REFUNDED
}

@Serializable
data class AddressDto(
    val id: Long,
    val userId: Long = 101L,
    val label: String,
    val recipientName: String,
    val recipientPhone: String,
    val streetAddress: String,
    val city: String,
    val state: String? = "Greater Accra",
    val postalCode: String? = null,
    val landmark: String? = null,
    val deliveryInstructions: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val isDefault: Boolean = false,
    val estimatedDeliveryFee: Double = 15.0
) {
    val formattedDeliveryFee: String
        get() = "GH₵%,.2f".format(estimatedDeliveryFee)

    val fullAddressLine: String
        get() = buildList {
            add("$streetAddress, $city")
            if (!state.isNullOrBlank()) add(state)
            if (!landmark.isNullOrBlank()) add("Landmark: $landmark")
        }.joinToString(" • ")
}

@Serializable
data class SaveAddressRequest(
    val label: String,
    val recipientName: String,
    val recipientPhone: String,
    val streetAddress: String,
    val city: String,
    val state: String? = "Greater Accra",
    val postalCode: String? = null,
    val landmark: String? = null,
    val deliveryInstructions: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val isDefault: Boolean = false
)

@Serializable
data class CheckoutLineItemInput(
    val foodItemId: Long,
    val quantity: Int,
    val specialInstructions: String? = null
)

@Serializable
data class PlaceOrderRequest(
    val deliveryAddressId: Long,
    val paymentMethod: PaymentMethod,
    val promoCode: String? = null,
    val customerNotes: String? = null,
    val items: List<CheckoutLineItemInput>? = null
)

@Serializable
data class OrderItemDto(
    val id: Long,
    val foodItemId: Long? = null,
    val foodNameSnapshot: String,
    val unitPriceSnapshot: Double,
    val quantity: Int,
    val lineTotal: Double,
    val specialInstructions: String? = null
) {
    val formattedUnitPrice: String
        get() = "GH₵%,.2f".format(unitPriceSnapshot)

    val formattedLineTotal: String
        get() = "GH₵%,.2f".format(lineTotal)
}

@Serializable
data class OrderStatusHistoryDto(
    val id: Long,
    val previousStatus: OrderStatus? = null,
    val newStatus: OrderStatus,
    val changedByUserId: Long? = null,
    val note: String? = null,
    val createdAt: String
)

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
) {
    val formattedSubtotal: String
        get() = "GH₵%,.2f".format(subtotalAmount)

    val formattedDiscount: String
        get() = "-GH₵%,.2f".format(discountAmount)

    val formattedDeliveryFee: String
        get() = "GH₵%,.2f".format(deliveryFeeSnapshot)

    val formattedTotal: String
        get() = "GH₵%,.2f".format(totalAmount)
}
