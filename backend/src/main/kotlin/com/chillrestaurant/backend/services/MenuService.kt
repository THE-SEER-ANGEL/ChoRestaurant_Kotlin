package com.chillrestaurant.backend.services

import com.chillrestaurant.backend.config.DatabaseFactory
import com.chillrestaurant.backend.config.DatabaseFactory.dbQuery
import com.chillrestaurant.backend.database.CampaignsTable
import com.chillrestaurant.backend.database.CategoriesTable
import com.chillrestaurant.backend.database.FoodItemsTable
import com.chillrestaurant.backend.database.PromoCodesTable
import com.chillrestaurant.backend.models.ActiveCampaignBannerDto
import com.chillrestaurant.backend.models.CategoryDto
import com.chillrestaurant.backend.models.DiscountType
import com.chillrestaurant.backend.models.FoodItemDto
import com.chillrestaurant.backend.models.MenuHomeFeedDto
import com.chillrestaurant.backend.plugins.NotFoundException
import org.jetbrains.exposed.sql.Op
import org.jetbrains.exposed.sql.ResultRow
import org.jetbrains.exposed.sql.SortOrder
import org.jetbrains.exposed.sql.SqlExpressionBuilder.eq
import org.jetbrains.exposed.sql.SqlExpressionBuilder.lessEq
import org.jetbrains.exposed.sql.SqlExpressionBuilder.like
import org.jetbrains.exposed.sql.and
import org.jetbrains.exposed.sql.lowerCase
import org.jetbrains.exposed.sql.or
import org.jetbrains.exposed.sql.selectAll
import org.jetbrains.exposed.sql.update
import java.math.BigDecimal
import java.time.OffsetDateTime

/**
 * Business logic for browsing food categories, searching/filtering menu items,
 * fetching food details, and updating food item availability.
 */
class MenuService {

    /**
     * Lists all active food categories ordered by `display_order`, including count of available meals.
     */
    suspend fun listCategories(includeInactive: Boolean = false): List<CategoryDto> {
        ensureDatabaseConnected()

        return dbQuery {
            val availableCountsByCategoryId = FoodItemsTable
                .selectAll()
                .where { FoodItemsTable.isAvailable eq true }
                .groupBy { it[FoodItemsTable.categoryId] }
                .mapValues { (_, rows) -> rows.size }

            val query = if (includeInactive) {
                CategoriesTable.selectAll()
            } else {
                CategoriesTable.selectAll().where { CategoriesTable.isActive eq true }
            }

            query
                .orderBy(CategoriesTable.displayOrder to SortOrder.ASC, CategoriesTable.name to SortOrder.ASC)
                .map { row ->
                    val catId = row[CategoriesTable.id]
                    CategoryDto(
                        id = catId,
                        name = row[CategoriesTable.name],
                        slug = row[CategoriesTable.slug],
                        description = row[CategoriesTable.description],
                        imageUrl = row[CategoriesTable.imageUrl],
                        displayOrder = row[CategoriesTable.displayOrder],
                        isActive = row[CategoriesTable.isActive],
                        availableItemCount = availableCountsByCategoryId[catId] ?: 0
                    )
                }
        }
    }

    /**
     * Lists menu items with optional filtering by category, search keyword, availability,
     * featured flag, maximum price, and maximum preparation time.
     */
    suspend fun listFoodItems(
        categoryId: Long? = null,
        categorySlug: String? = null,
        searchQuery: String? = null,
        onlyAvailable: Boolean = false,
        onlyFeatured: Boolean = false,
        maxPrice: Double? = null,
        maxPrepMinutes: Int? = null
    ): List<FoodItemDto> {
        ensureDatabaseConnected()

        return dbQuery {
            var condition: Op<Boolean> = CategoriesTable.isActive eq true

            if (categoryId != null) {
                condition = condition and (FoodItemsTable.categoryId eq categoryId)
            }
            if (!categorySlug.isNullOrBlank() && !categorySlug.equals("all", ignoreCase = true)) {
                condition = condition and (CategoriesTable.slug.lowerCase() eq categorySlug.trim().lowercase())
            }
            if (onlyAvailable) {
                condition = condition and (FoodItemsTable.isAvailable eq true)
            }
            if (onlyFeatured) {
                condition = condition and (FoodItemsTable.isFeatured eq true)
            }
            if (maxPrice != null && maxPrice > 0) {
                condition = condition and (FoodItemsTable.price lessEq BigDecimal.valueOf(maxPrice))
            }
            if (maxPrepMinutes != null && maxPrepMinutes > 0) {
                condition = condition and (FoodItemsTable.estimatedPrepMinutes lessEq maxPrepMinutes)
            }
            if (!searchQuery.isNullOrBlank()) {
                val pattern = "%${searchQuery.trim().lowercase()}%"
                val searchCondition = (FoodItemsTable.name.lowerCase() like pattern) or
                    (FoodItemsTable.description.lowerCase() like pattern) or
                    (CategoriesTable.name.lowerCase() like pattern)
                condition = condition and searchCondition
            }

            (FoodItemsTable innerJoin CategoriesTable)
                .selectAll()
                .where { condition }
                .orderBy(
                    FoodItemsTable.isAvailable to SortOrder.DESC,
                    FoodItemsTable.isFeatured to SortOrder.DESC,
                    FoodItemsTable.averageRating to SortOrder.DESC,
                    FoodItemsTable.name to SortOrder.ASC
                )
                .map { mapToFoodItemDto(it) }
        }
    }

    /**
     * Retrieves full details for a single food item by its ID.
     */
    suspend fun getFoodItemById(foodItemId: Long): FoodItemDto {
        ensureDatabaseConnected()

        return dbQuery {
            val row = (FoodItemsTable innerJoin CategoriesTable)
                .selectAll()
                .where { FoodItemsTable.id eq foodItemId }
                .firstOrNull()
                ?: throw NotFoundException("Food item with ID $foodItemId was not found.")

            mapToFoodItemDto(row)
        }
    }

    /**
     * Builds the consolidated Customer Home Feed in one database transaction.
     */
    suspend fun getHomeFeed(): MenuHomeFeedDto {
        ensureDatabaseConnected()

        val categories = listCategories(includeInactive = false)
        val allItems = listFoodItems()
        val featured = allItems.filter { it.isFeatured && it.isAvailable }
        val activeCampaign = dbQuery {
            val now = OffsetDateTime.now()
            val campaignRow = CampaignsTable
                .selectAll()
                .where { CampaignsTable.isActive eq true }
                .firstOrNull { row ->
                    val start = row[CampaignsTable.startAt]
                    val end = row[CampaignsTable.endAt]
                    !now.isBefore(start) && !now.isAfter(end)
                }

            if (campaignRow != null) {
                val campaignId = campaignRow[CampaignsTable.id]
                val linkedPromo = PromoCodesTable
                    .selectAll()
                    .where { (PromoCodesTable.campaignId eq campaignId) and (PromoCodesTable.isActive eq true) }
                    .firstOrNull()
                    ?.get(PromoCodesTable.code)

                ActiveCampaignBannerDto(
                    id = campaignId,
                    title = campaignRow[CampaignsTable.title],
                    description = campaignRow[CampaignsTable.description] ?: "",
                    bannerImageUrl = campaignRow[CampaignsTable.bannerImageUrl],
                    discountType = DiscountType.valueOf(campaignRow[CampaignsTable.discountType]),
                    discountValue = campaignRow[CampaignsTable.discountValue].toDouble(),
                    promoCode = linkedPromo
                )
            } else null
        }

        return MenuHomeFeedDto(
            categories = categories,
            featuredItems = featured,
            popularItems = allItems,
            activeCampaign = activeCampaign
        )
    }

    /**
     * Allows authorized Staff and Administrators to toggle whether a food item is available or sold out.
     */
    suspend fun updateFoodAvailability(foodItemId: Long, isAvailable: Boolean): FoodItemDto {
        ensureDatabaseConnected()

        dbQuery {
            val updatedRows = FoodItemsTable.update({ FoodItemsTable.id eq foodItemId }) { row ->
                row[FoodItemsTable.isAvailable] = isAvailable
                row[updatedAt] = OffsetDateTime.now()
            }
            if (updatedRows == 0) {
                throw NotFoundException("Food item with ID $foodItemId was not found.")
            }
        }

        return getFoodItemById(foodItemId)
    }

    private fun mapToFoodItemDto(row: ResultRow): FoodItemDto {
        return FoodItemDto(
            id = row[FoodItemsTable.id],
            categoryId = row[FoodItemsTable.categoryId],
            categoryName = row[CategoriesTable.name],
            categorySlug = row[CategoriesTable.slug],
            name = row[FoodItemsTable.name],
            slug = row[FoodItemsTable.slug],
            description = row[FoodItemsTable.description],
            imageUrl = row[FoodItemsTable.imageUrl],
            price = row[FoodItemsTable.price].toDouble(),
            estimatedPrepMinutes = row[FoodItemsTable.estimatedPrepMinutes],
            isAvailable = row[FoodItemsTable.isAvailable],
            isFeatured = row[FoodItemsTable.isFeatured],
            calories = row[FoodItemsTable.calories],
            spicyLevel = row[FoodItemsTable.spicyLevel],
            averageRating = row[FoodItemsTable.averageRating].toDouble(),
            reviewCount = row[FoodItemsTable.reviewCount]
        )
    }

    private fun ensureDatabaseConnected() {
        check(DatabaseFactory.isConnected) {
            "PostgreSQL database is not connected (${DatabaseFactory.statusMessage}). " +
                "Please start PostgreSQL or review docs/setup.md."
        }
    }
}
