package com.chillrestaurant.backend.models

import kotlinx.serialization.Serializable

/**
 * Request payload for `POST /api/v1/cart/items`.
 */
@Serializable
data class AddToCartRequest(
    val foodItemId: Long,
    val quantity: Int = 1,
    val specialInstructions: String? = null
)

/**
 * Request payload for `PUT /api/v1/cart/items/{foodItemId}`.
 * Setting `quantity <= 0` removes the item from the cart.
 */
@Serializable
data class UpdateCartItemRequest(
    val quantity: Int,
    val specialInstructions: String? = null
)

/**
 * Request payload for `POST /api/v1/cart/promo`.
 */
@Serializable
data class ApplyPromoCodeRequest(
    val code: String
)

/**
 * Individual line item inside a customer's shopping cart.
 */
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
)

/**
 * Summary of the promotional discount currently applied to the cart.
 */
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
)

/**
 * Complete server-calculated shopping cart state returned by `/api/v1/cart`.
 * All prices, discounts, delivery fees, and totals are calculated on the backend.
 */
@Serializable
data class CartDto(
    val cartId: Long,
    val userId: Long,
    val items: List<CartItemDto>,
    val totalItemsCount: Int,
    val subtotalAmount: Double,
    val discountAmount: Double,
    val estimatedDeliveryFee: Double,
    val totalAmount: Double,
    val appliedPromo: AppliedPromoDto? = null
)
