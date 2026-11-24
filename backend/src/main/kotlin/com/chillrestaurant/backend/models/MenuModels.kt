package com.chillrestaurant.backend.models

import kotlinx.serialization.Serializable

/**
 * Food category representation returned by `/api/v1/menu/categories` and `/api/v1/menu/home`.
 */
@Serializable
data class CategoryDto(
    val id: Long,
    val name: String,
    val slug: String,
    val description: String? = null,
    val imageUrl: String? = null,
    val displayOrder: Int = 0,
    val isActive: Boolean = true,
    val availableItemCount: Int = 0
)

/**
 * Detailed food item representation returned by `/api/v1/menu/items` and `/api/v1/menu/items/{id}`.
 */
@Serializable
data class FoodItemDto(
    val id: Long,
    val categoryId: Long,
    val categoryName: String,
    val categorySlug: String,
    val name: String,
    val slug: String,
    val description: String,
    val imageUrl: String? = null,
    val price: Double,
    val estimatedPrepMinutes: Int,
    val isAvailable: Boolean = true,
    val isFeatured: Boolean = false,
    val calories: Int? = null,
    val spicyLevel: Int = 0,
    val averageRating: Double = 0.0,
    val reviewCount: Int = 0
)

/**
 * Active promotional campaign banner displayed on the Customer Home screen.
 */
@Serializable
data class ActiveCampaignBannerDto(
    val id: Long,
    val title: String,
    val description: String,
    val bannerImageUrl: String? = null,
    val discountType: DiscountType,
    val discountValue: Double,
    val promoCode: String? = null
)

/**
 * Combined payload for the Customer Home screen (`GET /api/v1/menu/home`).
 */
@Serializable
data class MenuHomeFeedDto(
    val categories: List<CategoryDto>,
    val featuredItems: List<FoodItemDto>,
    val popularItems: List<FoodItemDto>,
    val activeCampaign: ActiveCampaignBannerDto? = null
)

/**
 * Request payload for `PATCH /api/v1/menu/items/{id}/availability` (Staff & Admin only).
 */
@Serializable
data class UpdateAvailabilityRequest(
    val isAvailable: Boolean
)
