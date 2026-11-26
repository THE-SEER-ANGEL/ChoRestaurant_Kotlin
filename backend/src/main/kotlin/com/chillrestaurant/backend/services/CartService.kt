package com.chillrestaurant.backend.services

import com.chillrestaurant.backend.config.DatabaseFactory
import com.chillrestaurant.backend.config.DatabaseFactory.dbQuery
import com.chillrestaurant.backend.database.CartItemsTable
import com.chillrestaurant.backend.database.CartsTable
import com.chillrestaurant.backend.database.CategoriesTable
import com.chillrestaurant.backend.database.FoodItemsTable
import com.chillrestaurant.backend.database.PromoCodesTable
import com.chillrestaurant.backend.models.AddToCartRequest
import com.chillrestaurant.backend.models.AppliedPromoDto
import com.chillrestaurant.backend.models.CartDto
import com.chillrestaurant.backend.models.CartItemDto
import com.chillrestaurant.backend.models.DiscountType
import com.chillrestaurant.backend.models.UpdateCartItemRequest
import com.chillrestaurant.backend.plugins.NotFoundException
import org.jetbrains.exposed.sql.ResultRow
import org.jetbrains.exposed.sql.SortOrder
import org.jetbrains.exposed.sql.SqlExpressionBuilder.eq
import org.jetbrains.exposed.sql.and
import org.jetbrains.exposed.sql.deleteWhere
import org.jetbrains.exposed.sql.insert
import org.jetbrains.exposed.sql.lowerCase
import org.jetbrains.exposed.sql.selectAll
import org.jetbrains.exposed.sql.update
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.OffsetDateTime

/**
 * Server-side shopping cart management and pricing calculations.
 *
 * Security rule: The backend never trusts prices or totals sent by the mobile app.
 * Every cart calculation queries the current `food_items.price` and `promo_codes` rules
 * from PostgreSQL and computes the subtotal, discount, delivery fee, and final total.
 */
class CartService {

    /**
     * Retrieves the authenticated user's cart with all items and server-verified totals.
     */
    suspend fun getCart(userId: Long): CartDto {
        ensureDatabaseConnected()
        return dbQuery {
            val cartId = getOrCreateCartIdInTransaction(userId)
            buildCartDtoInTransaction(userId, cartId)
        }
    }

    /**
     * Adds a food item to the user's cart (or increments quantity if already present).
     */
    suspend fun addItem(userId: Long, request: AddToCartRequest): CartDto {
        require(request.quantity in 1..50) { "Item quantity must be between 1 and 50." }
        ensureDatabaseConnected()

        return dbQuery {
            val foodRow = FoodItemsTable
                .selectAll()
                .where { FoodItemsTable.id eq request.foodItemId }
                .firstOrNull()
                ?: throw NotFoundException("Food item with ID ${request.foodItemId} was not found.")

            require(foodRow[FoodItemsTable.isAvailable]) {
                "${foodRow[FoodItemsTable.name]} is currently sold out and cannot be added to the cart."
            }

            val cartId = getOrCreateCartIdInTransaction(userId)
            val now = OffsetDateTime.now()
            val cleanNotes = request.specialInstructions?.trim()?.takeIf { it.isNotEmpty() }

            val existingCartItem = CartItemsTable
                .selectAll()
                .where { (CartItemsTable.cartId eq cartId) and (CartItemsTable.foodItemId eq request.foodItemId) }
                .firstOrNull()

            if (existingCartItem != null) {
                val newQty = (existingCartItem[CartItemsTable.quantity] + request.quantity).coerceAtMost(50)
                CartItemsTable.update({
                    (CartItemsTable.cartId eq cartId) and (CartItemsTable.foodItemId eq request.foodItemId)
                }) { row ->
                    row[quantity] = newQty
                    if (cleanNotes != null) {
                        row[specialInstructions] = cleanNotes
                    }
                    row[updatedAt] = now
                }
            } else {
                CartItemsTable.insert { row ->
                    row[CartItemsTable.cartId] = cartId
                    row[foodItemId] = request.foodItemId
                    row[quantity] = request.quantity
                    row[specialInstructions] = cleanNotes
                }
            }

            CartsTable.update({ CartsTable.id eq cartId }) { row ->
                row[updatedAt] = now
            }

            buildCartDtoInTransaction(userId, cartId)
        }
    }

    /**
     * Updates a cart item's quantity or special instructions.
     * If `quantity <= 0`, removes the item from the cart.
     */
    suspend fun updateItem(userId: Long, foodItemId: Long, request: UpdateCartItemRequest): CartDto {
        require(request.quantity <= 50) { "Quantity cannot exceed 50 per item." }
        ensureDatabaseConnected()

        return dbQuery {
            val cartId = getOrCreateCartIdInTransaction(userId)
            val now = OffsetDateTime.now()

            if (request.quantity <= 0) {
                CartItemsTable.deleteWhere {
                    (CartItemsTable.cartId eq cartId) and (CartItemsTable.foodItemId eq foodItemId)
                }
            } else {
                val updatedCount = CartItemsTable.update({
                    (CartItemsTable.cartId eq cartId) and (CartItemsTable.foodItemId eq foodItemId)
                }) { row ->
                    row[quantity] = request.quantity
                    if (request.specialInstructions != null) {
                        row[specialInstructions] = request.specialInstructions.trim().takeIf { it.isNotEmpty() }
                    }
                    row[updatedAt] = now
                }

                if (updatedCount == 0) {
                    throw NotFoundException("Food item $foodItemId is not in your cart.")
                }
            }

            CartsTable.update({ CartsTable.id eq cartId }) { row ->
                row[updatedAt] = now
            }

            buildCartDtoInTransaction(userId, cartId)
        }
    }

    /**
     * Removes a single food item from the user's cart.
     */
    suspend fun removeItem(userId: Long, foodItemId: Long): CartDto {
        ensureDatabaseConnected()

        return dbQuery {
            val cartId = getOrCreateCartIdInTransaction(userId)
            CartItemsTable.deleteWhere {
                (CartItemsTable.cartId eq cartId) and (CartItemsTable.foodItemId eq foodItemId)
            }
            CartsTable.update({ CartsTable.id eq cartId }) { row ->
                row[updatedAt] = OffsetDateTime.now()
            }
            buildCartDtoInTransaction(userId, cartId)
        }
    }

    /**
     * Clears all items and any applied promo code from the user's cart.
     */
    suspend fun clearCart(userId: Long): CartDto {
        ensureDatabaseConnected()

        return dbQuery {
            val cartId = getOrCreateCartIdInTransaction(userId)
            CartItemsTable.deleteWhere { CartItemsTable.cartId eq cartId }
            CartsTable.update({ CartsTable.id eq cartId }) { row ->
                row[promoCodeId] = null
                row[updatedAt] = OffsetDateTime.now()
            }
            buildCartDtoInTransaction(userId, cartId)
        }
    }

    /**
     * Validates a promotional code against active dates, usage limits, and minimum order amount,
     * and attaches it to the user's cart.
     */
    suspend fun applyPromoCode(userId: Long, rawCode: String): CartDto {
        val cleanCode = rawCode.trim().uppercase()
        require(cleanCode.isNotEmpty()) { "Please enter a promotional code." }
        ensureDatabaseConnected()

        return dbQuery {
            val cartId = getOrCreateCartIdInTransaction(userId)
            val currentCart = buildCartDtoInTransaction(userId, cartId)

            require(currentCart.items.isNotEmpty()) {
                "Add at least one meal to your cart before applying a promo code."
            }

            val promoRow = PromoCodesTable
                .selectAll()
                .where { PromoCodesTable.code.lowerCase() eq cleanCode.lowercase() }
                .firstOrNull()
                ?: throw IllegalArgumentException("Promo code '$cleanCode' is invalid.")

            validatePromoRow(promoRow, currentCart.subtotalAmount)

            CartsTable.update({ CartsTable.id eq cartId }) { row ->
                row[promoCodeId] = promoRow[PromoCodesTable.id]
                row[updatedAt] = OffsetDateTime.now()
            }

            buildCartDtoInTransaction(userId, cartId)
        }
    }

    /**
     * Removes the applied promotional code from the user's cart.
     */
    suspend fun removePromoCode(userId: Long): CartDto {
        ensureDatabaseConnected()

        return dbQuery {
            val cartId = getOrCreateCartIdInTransaction(userId)
            CartsTable.update({ CartsTable.id eq cartId }) { row ->
                row[promoCodeId] = null
                row[updatedAt] = OffsetDateTime.now()
            }
            buildCartDtoInTransaction(userId, cartId)
        }
    }

    private fun getOrCreateCartIdInTransaction(userId: Long): Long {
        val existing = CartsTable
            .selectAll()
            .where { CartsTable.userId eq userId }
            .firstOrNull()

        if (existing != null) {
            return existing[CartsTable.id]
        }

        val inserted = CartsTable.insert { row ->
            row[CartsTable.userId] = userId
        }
        return inserted[CartsTable.id]
    }

    private fun buildCartDtoInTransaction(userId: Long, cartId: Long): CartDto {
        val cartRow = CartsTable
            .selectAll()
            .where { CartsTable.id eq cartId }
            .first()

        val items = (CartItemsTable innerJoin FoodItemsTable innerJoin CategoriesTable)
            .selectAll()
            .where { CartItemsTable.cartId eq cartId }
            .orderBy(CartItemsTable.createdAt to SortOrder.ASC)
            .map { row ->
                val unitPrice = row[FoodItemsTable.price].toDouble()
                val qty = row[CartItemsTable.quantity]
                val lineTotal = roundCurrency(unitPrice * qty)

                CartItemDto(
                    id = row[CartItemsTable.id],
                    foodItemId = row[FoodItemsTable.id],
                    foodName = row[FoodItemsTable.name],
                    categoryName = row[CategoriesTable.name],
                    imageUrl = row[FoodItemsTable.imageUrl],
                    unitPrice = unitPrice,
                    quantity = qty,
                    lineTotal = lineTotal,
                    isAvailable = row[FoodItemsTable.isAvailable],
                    estimatedPrepMinutes = row[FoodItemsTable.estimatedPrepMinutes],
                    specialInstructions = row[CartItemsTable.specialInstructions]
                )
            }

        val linkedPromoId = cartRow[CartsTable.promoCodeId]
        val promoRow = if (linkedPromoId != null) {
            PromoCodesTable
                .selectAll()
                .where { PromoCodesTable.id eq linkedPromoId }
                .firstOrNull()
        } else null

        val subtotal = roundCurrency(items.sumOf { it.lineTotal })
        val validPromo = if (promoRow != null && isPromoEligibleForSubtotal(promoRow, subtotal)) {
            val discountType = DiscountType.valueOf(promoRow[PromoCodesTable.discountType])
            val discountValue = promoRow[PromoCodesTable.discountValue].toDouble()
            val minOrder = promoRow[PromoCodesTable.minOrderAmount].toDouble()
            val maxDiscount = promoRow[PromoCodesTable.maxDiscountAmount]?.toDouble()

            val discountAmount = calculatePromoDiscount(
                subtotal = subtotal,
                discountType = discountType,
                discountValue = discountValue,
                minOrderAmount = minOrder,
                maxDiscountAmount = maxDiscount
            )

            AppliedPromoDto(
                promoCodeId = promoRow[PromoCodesTable.id],
                code = promoRow[PromoCodesTable.code],
                description = promoRow[PromoCodesTable.description],
                discountType = discountType,
                discountValue = discountValue,
                minOrderAmount = minOrder,
                maxDiscountAmount = maxDiscount,
                discountAmount = discountAmount
            )
        } else null

        return calculateCartPricing(
            cartId = cartId,
            userId = userId,
            items = items,
            appliedPromo = validPromo
        )
    }

    private fun validatePromoRow(promoRow: ResultRow, subtotal: Double) {
        val code = promoRow[PromoCodesTable.code]
        require(promoRow[PromoCodesTable.isActive]) {
            "Promo code '$code' is no longer active."
        }

        val now = OffsetDateTime.now()
        require(!now.isBefore(promoRow[PromoCodesTable.startAt]) && !now.isAfter(promoRow[PromoCodesTable.endAt])) {
            "Promo code '$code' is outside its valid campaign period."
        }

        val usageLimit = promoRow[PromoCodesTable.usageLimit]
        val usedCount = promoRow[PromoCodesTable.usedCount]
        if (usageLimit != null) {
            require(usedCount < usageLimit) {
                "Promo code '$code' has reached its maximum usage limit."
            }
        }

        val minOrder = promoRow[PromoCodesTable.minOrderAmount].toDouble()
        require(subtotal >= minOrder) {
            "Promo code '$code' requires a minimum subtotal of GH₵ %,.2f (current subtotal: GH₵ %,.2f)."
                .format(minOrder, subtotal)
        }
    }

    private fun isPromoEligibleForSubtotal(promoRow: ResultRow, subtotal: Double): Boolean {
        if (!promoRow[PromoCodesTable.isActive] || subtotal <= 0.0) return false
        val now = OffsetDateTime.now()
        if (now.isBefore(promoRow[PromoCodesTable.startAt]) || now.isAfter(promoRow[PromoCodesTable.endAt])) {
            return false
        }
        val usageLimit = promoRow[PromoCodesTable.usageLimit]
        if (usageLimit != null && promoRow[PromoCodesTable.usedCount] >= usageLimit) {
            return false
        }
        return subtotal >= promoRow[PromoCodesTable.minOrderAmount].toDouble()
    }

    private fun ensureDatabaseConnected() {
        check(DatabaseFactory.isConnected) {
            "PostgreSQL database is not connected (${DatabaseFactory.statusMessage}). " +
                "Please start PostgreSQL or review docs/setup.md."
        }
    }

    companion object {
        const val DEFAULT_DELIVERY_FEE = 15.0

        fun roundCurrency(value: Double): Double =
            BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP).toDouble()

        /**
         * Pure function that computes a promo code discount amount safely.
         */
        fun calculatePromoDiscount(
            subtotal: Double,
            discountType: DiscountType,
            discountValue: Double,
            minOrderAmount: Double = 0.0,
            maxDiscountAmount: Double? = null
        ): Double {
            if (subtotal <= 0.0 || subtotal < minOrderAmount) return 0.0

            val rawDiscount = when (discountType) {
                DiscountType.PERCENTAGE -> subtotal * (discountValue / 100.0)
                DiscountType.FIXED_AMOUNT -> discountValue
            }

            val cappedByMax = if (maxDiscountAmount != null && maxDiscountAmount > 0.0) {
                rawDiscount.coerceAtMost(maxDiscountAmount)
            } else {
                rawDiscount
            }

            return roundCurrency(cappedByMax.coerceIn(0.0, subtotal))
        }

        /**
         * Pure function that aggregates cart line items, discount, delivery fee, and final total.
         */
        fun calculateCartPricing(
            cartId: Long,
            userId: Long,
            items: List<CartItemDto>,
            appliedPromo: AppliedPromoDto? = null,
            deliveryFee: Double = DEFAULT_DELIVERY_FEE
        ): CartDto {
            val totalItemsCount = items.sumOf { it.quantity }
            val subtotal = roundCurrency(items.sumOf { roundCurrency(it.unitPrice * it.quantity) })

            val activePromo = if (appliedPromo != null && subtotal >= appliedPromo.minOrderAmount && subtotal > 0.0) {
                val recomputedDiscount = calculatePromoDiscount(
                    subtotal = subtotal,
                    discountType = appliedPromo.discountType,
                    discountValue = appliedPromo.discountValue,
                    minOrderAmount = appliedPromo.minOrderAmount,
                    maxDiscountAmount = appliedPromo.maxDiscountAmount
                )
                appliedPromo.copy(discountAmount = recomputedDiscount)
            } else null

            val discountAmount = activePromo?.discountAmount ?: 0.0
            val effectiveDeliveryFee = if (items.isNotEmpty()) roundCurrency(deliveryFee) else 0.0
            val totalAmount = roundCurrency((subtotal - discountAmount).coerceAtLeast(0.0) + effectiveDeliveryFee)

            return CartDto(
                cartId = cartId,
                userId = userId,
                items = items,
                totalItemsCount = totalItemsCount,
                subtotalAmount = subtotal,
                discountAmount = discountAmount,
                estimatedDeliveryFee = effectiveDeliveryFee,
                totalAmount = totalAmount,
                appliedPromo = activePromo
            )
        }
    }
}
