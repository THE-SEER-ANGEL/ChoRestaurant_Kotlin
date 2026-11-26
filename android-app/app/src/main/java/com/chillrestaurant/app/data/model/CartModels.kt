package com.chillrestaurant.app.data.model

import kotlinx.serialization.Serializable

@Serializable
data class AddToCartRequest(
    val foodItemId: Long,
    val quantity: Int = 1,
    val specialInstructions: String? = null
)

@Serializable
data class UpdateCartItemRequest(
    val quantity: Int,
    val specialInstructions: String? = null
)

@Serializable
data class ApplyPromoCodeRequest(
    val code: String
)

@Serializable
data class CartItemDto(
    val id: Long,
    val foodItemId: Long,
    val foodName: String,
    val categoryName: String,
    val imageUrl: String? = null,
    val unitPrice: Double,
    val quantity: Int,
    val lineTotal: Double,
    val isAvailable: Boolean = true,
    val estimatedPrepMinutes: Int = 20,
    val specialInstructions: String? = null
) {
    val formattedUnitPrice: String
        get() = "GH₵%,.2f".format(unitPrice)

    val formattedLineTotal: String
        get() = "GH₵%,.2f".format(lineTotal)
}

@Serializable
data class AppliedPromoDto(
    val promoCodeId: Long,
    val code: String,
    val description: String? = null,
    val discountType: DiscountType,
    val discountValue: Double,
    val minOrderAmount: Double = 0.0,
    val maxDiscountAmount: Double? = null,
    val discountAmount: Double
) {
    val formattedDiscount: String
        get() = "-GH₵%,.2f".format(discountAmount)
}

@Serializable
data class CartDto(
    val cartId: Long = 1L,
    val userId: Long = 0L,
    val items: List<CartItemDto> = emptyList(),
    val totalItemsCount: Int = 0,
    val subtotalAmount: Double = 0.0,
    val discountAmount: Double = 0.0,
    val estimatedDeliveryFee: Double = 0.0,
    val totalAmount: Double = 0.0,
    val appliedPromo: AppliedPromoDto? = null
) {
    val formattedSubtotal: String
        get() = "GH₵%,.2f".format(subtotalAmount)

    val formattedDiscount: String
        get() = "-GH₵%,.2f".format(discountAmount)

    val formattedDeliveryFee: String
        get() = "GH₵%,.2f".format(estimatedDeliveryFee)

    val formattedTotal: String
        get() = "GH₵%,.2f".format(totalAmount)
}
