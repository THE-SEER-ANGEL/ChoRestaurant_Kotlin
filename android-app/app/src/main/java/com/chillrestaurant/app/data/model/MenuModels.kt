package com.chillrestaurant.app.data.model

import kotlinx.serialization.Serializable

@Serializable
enum class DiscountType {
    PERCENTAGE,
    FIXED_AMOUNT
}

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
) {
    val formattedPrice: String
        get() = "₦%,.0f".format(price)
}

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

@Serializable
data class MenuHomeFeedDto(
    val categories: List<CategoryDto>,
    val featuredItems: List<FoodItemDto>,
    val popularItems: List<FoodItemDto>,
    val activeCampaign: ActiveCampaignBannerDto? = null
)

@Serializable
data class UpdateAvailabilityRequest(
    val isAvailable: Boolean
)

/**
 * Fallback catalog matching `database/seed/seed_sample_data.sql` so the Android app
 * remains 100% browsable and testable even when the local PostgreSQL server is offline.
 */
object SampleMenuCatalog {
    val categories = listOf(
        CategoryDto(1L, "Signature Grills", "signature-grills", "Charcoal-grilled platters, ribs, and smoky chicken", null, 1, true, 2),
        CategoryDto(2L, "Artisan Burgers", "artisan-burgers", "Handcrafted gourmet burgers on toasted brioche buns", null, 2, true, 2),
        CategoryDto(3L, "Rice & Bowls", "rice-and-bowls", "Spiced jollof rice, fried rice, and hearty protein bowls", null, 3, true, 2),
        CategoryDto(4L, "Chilled Drinks", "chilled-drinks", "Fresh fruit mocktails, smoothies, and artisanal sodas", null, 4, true, 1),
        CategoryDto(5L, "Desserts", "desserts", "Warm chocolate lava cakes, waffles, and gelato", null, 5, true, 1)
    )

    val foodItems = listOf(
        FoodItemDto(
            id = 1L,
            categoryId = 1L,
            categoryName = "Signature Grills",
            categorySlug = "signature-grills",
            name = "Smoky Peri-Peri Half Chicken",
            slug = "smoky-peri-peri-half-chicken",
            description = "Flame-grilled half chicken marinated for 24 hours in our house herb & peri-peri glaze, served with seasoned potato wedges and charred lemon.",
            imageUrl = "https://images.unsplash.com/photo-1598515214211-89d3c73ae83b?auto=format&fit=crop&w=900&q=80",
            price = 8500.0,
            estimatedPrepMinutes = 25,
            isAvailable = true,
            isFeatured = true,
            calories = 780,
            spicyLevel = 2,
            averageRating = 4.9,
            reviewCount = 128
        ),
        FoodItemDto(
            id = 2L,
            categoryId = 2L,
            categoryName = "Artisan Burgers",
            categorySlug = "artisan-burgers",
            name = "Double Smash Truffle Burger",
            slug = "double-smash-truffle-burger",
            description = "Two seared prime beef patties, aged cheddar, caramelized onions, crispy shallots, and black truffle aioli on a warm toasted brioche bun.",
            imageUrl = "https://images.unsplash.com/photo-1568901346375-23c9450c58cd?auto=format&fit=crop&w=900&q=80",
            price = 7200.0,
            estimatedPrepMinutes = 18,
            isAvailable = true,
            isFeatured = true,
            calories = 840,
            spicyLevel = 0,
            averageRating = 4.8,
            reviewCount = 94
        ),
        FoodItemDto(
            id = 3L,
            categoryId = 3L,
            categoryName = "Rice & Bowls",
            categorySlug = "rice-and-bowls",
            name = "Firewood Jollof & Grilled Prawns Bowl",
            slug = "firewood-jollof-grilled-prawns-bowl",
            description = "Classic smoky party jollof rice topped with garlic-butter tiger prawns, sweet fried plantain, and crunchy house slaw.",
            imageUrl = "https://images.unsplash.com/photo-1512058564366-18510be2db19?auto=format&fit=crop&w=900&q=80",
            price = 9800.0,
            estimatedPrepMinutes = 22,
            isAvailable = true,
            isFeatured = true,
            calories = 690,
            spicyLevel = 2,
            averageRating = 4.9,
            reviewCount = 215
        ),
        FoodItemDto(
            id = 4L,
            categoryId = 4L,
            categoryName = "Chilled Drinks",
            categorySlug = "chilled-drinks",
            name = "Passionfruit & Mint Cooler",
            slug = "passionfruit-mint-cooler",
            description = "Freshly pressed passionfruit juice infused with muddled garden mint, lime zest, and sparkling water over crushed ice.",
            imageUrl = "https://images.unsplash.com/photo-1513558161293-cdaf765ed2fd?auto=format&fit=crop&w=900&q=80",
            price = 2800.0,
            estimatedPrepMinutes = 8,
            isAvailable = true,
            isFeatured = false,
            calories = 140,
            spicyLevel = 0,
            averageRating = 4.7,
            reviewCount = 62
        ),
        FoodItemDto(
            id = 5L,
            categoryId = 1L,
            categoryName = "Signature Grills",
            categorySlug = "signature-grills",
            name = "Honey-Bourbon Glazed Short Ribs",
            slug = "honey-bourbon-glazed-short-ribs",
            description = "Slow-braised and char-finished beef short ribs basted in smoky honey glaze with charred sweet corn and herb butter.",
            imageUrl = "https://images.unsplash.com/photo-1544025162-d76694265947?auto=format&fit=crop&w=900&q=80",
            price = 12500.0,
            estimatedPrepMinutes = 30,
            isAvailable = true,
            isFeatured = false,
            calories = 920,
            spicyLevel = 1,
            averageRating = 5.0,
            reviewCount = 77
        ),
        FoodItemDto(
            id = 6L,
            categoryId = 5L,
            categoryName = "Desserts",
            categorySlug = "desserts",
            name = "Belgian Dark Chocolate Lava Cake",
            slug = "belgian-dark-chocolate-lava-cake",
            description = "Warm molten dark chocolate cake with a liquid ganache center, topped with Madagascar vanilla bean gelato.",
            imageUrl = "https://images.unsplash.com/photo-1606313564200-e75d5e30476c?auto=format&fit=crop&w=900&q=80",
            price = 4500.0,
            estimatedPrepMinutes = 15,
            isAvailable = true,
            isFeatured = false,
            calories = 540,
            spicyLevel = 0,
            averageRating = 4.9,
            reviewCount = 88
        )
    )

    val defaultCampaign = ActiveCampaignBannerDto(
        id = 1L,
        title = "20% OFF Signature Grills",
        description = "Flame-grilled platters & jollof bowls delivered hot to your door.",
        discountType = DiscountType.PERCENTAGE,
        discountValue = 20.0,
        promoCode = "CHILL20"
    )
}
