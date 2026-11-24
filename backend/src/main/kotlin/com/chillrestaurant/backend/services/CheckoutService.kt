package com.chillrestaurant.backend.services

import com.chillrestaurant.backend.config.DatabaseFactory
import com.chillrestaurant.backend.config.DatabaseFactory.dbQuery
import com.chillrestaurant.backend.database.AddressesTable
import com.chillrestaurant.backend.database.CartItemsTable
import com.chillrestaurant.backend.database.CartsTable
import com.chillrestaurant.backend.database.DeliveriesTable
import com.chillrestaurant.backend.database.FoodItemsTable
import com.chillrestaurant.backend.database.NotificationsTable
import com.chillrestaurant.backend.database.OrderItemsTable
import com.chillrestaurant.backend.database.OrderStatusHistoryTable
import com.chillrestaurant.backend.database.OrdersTable
import com.chillrestaurant.backend.database.PaymentsTable
import com.chillrestaurant.backend.database.PromoCodesTable
import com.chillrestaurant.backend.models.CheckoutLineItemInput
import com.chillrestaurant.backend.models.DeliveryStatus
import com.chillrestaurant.backend.models.DiscountType
import com.chillrestaurant.backend.models.NotificationType
import com.chillrestaurant.backend.models.OrderDto
import com.chillrestaurant.backend.models.OrderItemDto
import com.chillrestaurant.backend.models.OrderPaymentStatus
import com.chillrestaurant.backend.models.OrderStatus
import com.chillrestaurant.backend.models.OrderStatusHistoryDto
import com.chillrestaurant.backend.models.PaymentTransactionStatus
import com.chillrestaurant.backend.models.PlaceOrderRequest
import com.chillrestaurant.backend.plugins.NotFoundException
import org.jetbrains.exposed.sql.SortOrder
import org.jetbrains.exposed.sql.SqlExpressionBuilder.eq
import org.jetbrains.exposed.sql.and
import org.jetbrains.exposed.sql.deleteWhere
import org.jetbrains.exposed.sql.insert
import org.jetbrains.exposed.sql.lowerCase
import org.jetbrains.exposed.sql.selectAll
import org.jetbrains.exposed.sql.update
import java.math.BigDecimal
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter
import java.util.UUID

/**
 * Handles atomic order creation at Checkout (Phase 7):
 * - Verifies address ownership and snapshots recipient/address/delivery fee
 * - Looks up authoritative food prices in PostgreSQL and snapshots `food_name_snapshot` & `unit_price_snapshot`
 * - Validates and snapshots promotional code discounts
 * - Creates rows in `orders`, `order_items`, `order_status_history`, `payments`, `deliveries`, and `notifications`
 * - Clears the customer's cart inside the same database transaction
 */
class CheckoutService {

    suspend fun placeOrder(userId: Long, request: PlaceOrderRequest): OrderDto {
        ensureDatabaseConnected()

        return dbQuery {
            val now = OffsetDateTime.now()

            // 1. Verify Delivery Address belongs to the customer
            val addressRow = AddressesTable
                .selectAll()
                .where {
                    (AddressesTable.id eq request.deliveryAddressId) and
                        (AddressesTable.userId eq userId) and
                        (AddressesTable.isArchived eq false)
                }
                .firstOrNull()
                ?: throw NotFoundException("Selected delivery address was not found.")

            val addressSnapshot = AddressService.formatAddressSnapshot(
                label = addressRow[AddressesTable.label],
                streetAddress = addressRow[AddressesTable.streetAddress],
                city = addressRow[AddressesTable.city],
                state = addressRow[AddressesTable.state],
                landmark = addressRow[AddressesTable.landmark],
                deliveryInstructions = addressRow[AddressesTable.deliveryInstructions]
            )
            val recipientNameSnapshot = addressRow[AddressesTable.recipientName]
            val recipientPhoneSnapshot = addressRow[AddressesTable.recipientPhone]
            val deliveryFeeSnapshot = AddressService.calculateDeliveryFeeForLocation(
                city = addressRow[AddressesTable.city],
                streetAddress = addressRow[AddressesTable.streetAddress]
            )

            // 2. Resolve Line Items (from server Cart or explicit item IDs) & verify current DB prices
            val cartRow = CartsTable
                .selectAll()
                .where { CartsTable.userId eq userId }
                .firstOrNull()

            val requestedLineItems: List<CheckoutLineItemInput> = if (!request.items.isNullOrEmpty()) {
                request.items
            } else if (cartRow != null) {
                CartItemsTable
                    .selectAll()
                    .where { CartItemsTable.cartId eq cartRow[CartsTable.id] }
                    .map { row ->
                        CheckoutLineItemInput(
                            foodItemId = row[CartItemsTable.foodItemId],
                            quantity = row[CartItemsTable.quantity],
                            specialInstructions = row[CartItemsTable.specialInstructions]
                        )
                    }
            } else {
                emptyList()
            }

            require(requestedLineItems.isNotEmpty()) {
                "Your cart is empty. Please add at least one meal before placing an order."
            }

            data class VerifiedOrderItem(
                val foodItemId: Long,
                val foodNameSnapshot: String,
                val unitPriceSnapshot: Double,
                val quantity: Int,
                val lineTotal: Double,
                val prepMinutes: Int,
                val specialInstructions: String?
            )

            val verifiedItems = requestedLineItems.map { input ->
                require(input.quantity in 1..50) { "Item quantity must be between 1 and 50." }
                val foodRow = FoodItemsTable
                    .selectAll()
                    .where { FoodItemsTable.id eq input.foodItemId }
                    .firstOrNull()
                    ?: throw NotFoundException("Food item with ID ${input.foodItemId} was not found.")

                require(foodRow[FoodItemsTable.isAvailable]) {
                    "${foodRow[FoodItemsTable.name]} is currently sold out."
                }

                val unitPrice = foodRow[FoodItemsTable.price].toDouble()
                val lineTotal = CartService.roundCurrency(unitPrice * input.quantity)

                VerifiedOrderItem(
                    foodItemId = foodRow[FoodItemsTable.id],
                    foodNameSnapshot = foodRow[FoodItemsTable.name],
                    unitPriceSnapshot = unitPrice,
                    quantity = input.quantity,
                    lineTotal = lineTotal,
                    prepMinutes = foodRow[FoodItemsTable.estimatedPrepMinutes],
                    specialInstructions = input.specialInstructions?.trim()?.takeIf { it.isNotEmpty() }
                )
            }

            val subtotalAmount = CartService.roundCurrency(verifiedItems.sumOf { it.lineTotal })

            // 3. Validate Promo Code (if provided in request or attached to Cart)
            val rawPromoCode = request.promoCode?.trim()?.takeIf { it.isNotEmpty() }
            val promoRow = when {
                rawPromoCode != null -> {
                    PromoCodesTable
                        .selectAll()
                        .where { PromoCodesTable.code.lowerCase() eq rawPromoCode.lowercase() }
                        .firstOrNull()
                        ?: throw IllegalArgumentException("Promo code '$rawPromoCode' is invalid.")
                }
                cartRow?.get(CartsTable.promoCodeId) != null -> {
                    val cartPromoId = cartRow[CartsTable.promoCodeId]!!
                    PromoCodesTable
                        .selectAll()
                        .where { PromoCodesTable.id eq cartPromoId }
                        .firstOrNull()
                }
                else -> null
            }

            var appliedPromoId: Long? = null
            var appliedPromoCodeSnapshot: String? = null
            var discountAmount = 0.0

            if (promoRow != null) {
                val code = promoRow[PromoCodesTable.code]
                require(promoRow[PromoCodesTable.isActive]) { "Promo code '$code' is not active." }
                require(!now.isBefore(promoRow[PromoCodesTable.startAt]) && !now.isAfter(promoRow[PromoCodesTable.endAt])) {
                    "Promo code '$code' is expired or not yet active."
                }

                val usageLimit = promoRow[PromoCodesTable.usageLimit]
                val usedCount = promoRow[PromoCodesTable.usedCount]
                if (usageLimit != null) {
                    require(usedCount < usageLimit) { "Promo code '$code' has reached its usage limit." }
                }

                val perUserLimit = promoRow[PromoCodesTable.perUserLimit]
                val userRedemptions = OrdersTable
                    .selectAll()
                    .where {
                        (OrdersTable.customerId eq userId) and
                            (OrdersTable.promoCodeId eq promoRow[PromoCodesTable.id])
                    }
                    .count()
                require(userRedemptions < perUserLimit) {
                    "You have already used promo code '$code' the maximum number of times ($perUserLimit)."
                }

                val minOrder = promoRow[PromoCodesTable.minOrderAmount].toDouble()
                require(subtotalAmount >= minOrder) {
                    "Promo code '$code' requires a minimum subtotal of ₦%,.0f.".format(minOrder)
                }

                discountAmount = CartService.calculatePromoDiscount(
                    subtotal = subtotalAmount,
                    discountType = DiscountType.valueOf(promoRow[PromoCodesTable.discountType]),
                    discountValue = promoRow[PromoCodesTable.discountValue].toDouble(),
                    minOrderAmount = minOrder,
                    maxDiscountAmount = promoRow[PromoCodesTable.maxDiscountAmount]?.toDouble()
                )
                appliedPromoId = promoRow[PromoCodesTable.id]
                appliedPromoCodeSnapshot = code

                // Increment used_count atomically
                PromoCodesTable.update({ PromoCodesTable.id eq appliedPromoId }) { row ->
                    row[PromoCodesTable.usedCount] = usedCount + 1
                    row[updatedAt] = now
                }
            }

            val totalAmount = CartService.roundCurrency(
                (subtotalAmount - discountAmount).coerceAtLeast(0.0) + deliveryFeeSnapshot
            )

            // 4. Generate Unique Order Number & Estimated Delivery Time
            val datePrefix = now.format(DateTimeFormatter.ofPattern("yyyyMMdd"))
            val shortSuffix = UUID.randomUUID().toString().take(6).uppercase()
            val orderNumber = "CHL-$datePrefix-$shortSuffix"
            val maxPrepMinutes = verifiedItems.maxOfOrNull { it.prepMinutes } ?: 25
            val estimatedDelivery = now.plusMinutes((maxPrepMinutes + 20).toLong())

            // 5. Insert Master Order Row with Snapshots
            val insertedOrder = OrdersTable.insert { row ->
                row[OrdersTable.orderNumber] = orderNumber
                row[customerId] = userId
                row[deliveryAddressId] = addressRow[AddressesTable.id]
                row[deliveryAddressSnapshot] = addressSnapshot
                row[OrdersTable.recipientNameSnapshot] = recipientNameSnapshot
                row[OrdersTable.recipientPhoneSnapshot] = recipientPhoneSnapshot
                row[status] = OrderStatus.PENDING.name
                row[paymentMethod] = request.paymentMethod.name
                row[paymentStatus] = OrderPaymentStatus.PENDING.name
                row[OrdersTable.subtotalAmount] = BigDecimal.valueOf(subtotalAmount)
                row[OrdersTable.discountAmount] = BigDecimal.valueOf(discountAmount)
                row[OrdersTable.deliveryFeeSnapshot] = BigDecimal.valueOf(deliveryFeeSnapshot)
                row[OrdersTable.totalAmount] = BigDecimal.valueOf(totalAmount)
                row[promoCodeId] = appliedPromoId
                row[promoCodeSnapshot] = appliedPromoCodeSnapshot
                row[customerNotes] = request.customerNotes?.trim()?.takeIf { it.isNotEmpty() }
                row[estimatedDeliveryAt] = estimatedDelivery
                row[createdAt] = now
                row[updatedAt] = now
            }
            val newOrderId = insertedOrder[OrdersTable.id]

            // 6. Insert Immutable OrderItem Snapshots
            verifiedItems.forEach { item ->
                OrderItemsTable.insert { row ->
                    row[orderId] = newOrderId
                    row[foodItemId] = item.foodItemId
                    row[foodNameSnapshot] = item.foodNameSnapshot
                    row[unitPriceSnapshot] = BigDecimal.valueOf(item.unitPriceSnapshot)
                    row[quantity] = item.quantity
                    row[lineTotal] = BigDecimal.valueOf(item.lineTotal)
                    row[specialInstructions] = item.specialInstructions
                    row[createdAt] = now
                }
            }

            // 7. Record Initial OrderStatusHistory Entry
            OrderStatusHistoryTable.insert { row ->
                row[orderId] = newOrderId
                row[previousStatus] = null
                row[newStatus] = OrderStatus.PENDING.name
                row[changedByUserId] = userId
                row[note] = "Order placed by customer (${request.paymentMethod.name})"
                row[createdAt] = now
            }

            // 8. Create Initial Payment Record (ready for Phase 8 Paystack verification or COD collection)
            val paymentReference = "PAY-$orderNumber"
            PaymentsTable.insert { row ->
                row[orderId] = newOrderId
                row[PaymentsTable.userId] = userId
                row[paymentMethod] = request.paymentMethod.name
                row[status] = PaymentTransactionStatus.PENDING.name
                row[amount] = BigDecimal.valueOf(totalAmount)
                row[currency] = "NGN"
                row[transactionReference] = paymentReference
                row[createdAt] = now
                row[updatedAt] = now
            }

            // 9. Create Delivery Record (ready for Phase 10 Rider Assignment)
            DeliveriesTable.insert { row ->
                row[orderId] = newOrderId
                row[status] = DeliveryStatus.PENDING_ASSIGNMENT.name
                row[pickupAddress] = "Chill Restaurant Flagship Kitchen, Victoria Island, Lagos"
                row[destinationAddress] = addressSnapshot
                row[destinationLatitude] = addressRow[AddressesTable.latitude]
                row[destinationLongitude] = addressRow[AddressesTable.longitude]
                row[deliveryFee] = BigDecimal.valueOf(deliveryFeeSnapshot)
                row[deliveryNotes] = request.customerNotes?.trim()?.takeIf { it.isNotEmpty() }
                row[createdAt] = now
                row[updatedAt] = now
            }

            // 10. Create ORDER_RECEIVED Customer Notification
            NotificationsTable.insert { row ->
                row[NotificationsTable.userId] = userId
                row[orderId] = newOrderId
                row[type] = NotificationType.ORDER_RECEIVED.name
                row[title] = "Order $orderNumber Received"
                row[message] = "We've received your Chill Restaurant order totaling ₦%,.0f.".format(totalAmount)
                row[isRead] = false
                row[createdAt] = now
            }

            // 11. Clear Customer's Shopping Cart
            if (cartRow != null) {
                val cartId = cartRow[CartsTable.id]
                CartItemsTable.deleteWhere { CartItemsTable.cartId eq cartId }
                CartsTable.update({ CartsTable.id eq cartId }) { row ->
                    row[promoCodeId] = null
                    row[updatedAt] = now
                }
            }

            loadOrderDtoInTransaction(newOrderId, paymentReference)
        }
    }

    private fun loadOrderDtoInTransaction(orderId: Long, paymentReference: String? = null): OrderDto {
        val orderRow = OrdersTable
            .selectAll()
            .where { OrdersTable.id eq orderId }
            .first()

        val items = OrderItemsTable
            .selectAll()
            .where { OrderItemsTable.orderId eq orderId }
            .orderBy(OrderItemsTable.id to SortOrder.ASC)
            .map { row ->
                OrderItemDto(
                    id = row[OrderItemsTable.id],
                    foodItemId = row[OrderItemsTable.foodItemId],
                    foodNameSnapshot = row[OrderItemsTable.foodNameSnapshot],
                    unitPriceSnapshot = row[OrderItemsTable.unitPriceSnapshot].toDouble(),
                    quantity = row[OrderItemsTable.quantity],
                    lineTotal = row[OrderItemsTable.lineTotal].toDouble(),
                    specialInstructions = row[OrderItemsTable.specialInstructions]
                )
            }

        val history = OrderStatusHistoryTable
            .selectAll()
            .where { OrderStatusHistoryTable.orderId eq orderId }
            .orderBy(OrderStatusHistoryTable.createdAt to SortOrder.ASC)
            .map { row ->
                OrderStatusHistoryDto(
                    id = row[OrderStatusHistoryTable.id],
                    previousStatus = row[OrderStatusHistoryTable.previousStatus]?.let { OrderStatus.valueOf(it) },
                    newStatus = OrderStatus.valueOf(row[OrderStatusHistoryTable.newStatus]),
                    changedByUserId = row[OrderStatusHistoryTable.changedByUserId],
                    note = row[OrderStatusHistoryTable.note],
                    createdAt = row[OrderStatusHistoryTable.createdAt].toString()
                )
            }

        return OrderDto(
            id = orderRow[OrdersTable.id],
            orderNumber = orderRow[OrdersTable.orderNumber],
            customerId = orderRow[OrdersTable.customerId],
            deliveryAddressId = orderRow[OrdersTable.deliveryAddressId],
            deliveryAddressSnapshot = orderRow[OrdersTable.deliveryAddressSnapshot],
            recipientNameSnapshot = orderRow[OrdersTable.recipientNameSnapshot],
            recipientPhoneSnapshot = orderRow[OrdersTable.recipientPhoneSnapshot],
            status = OrderStatus.valueOf(orderRow[OrdersTable.status]),
            paymentMethod = com.chillrestaurant.backend.models.PaymentMethod.valueOf(orderRow[OrdersTable.paymentMethod]),
            paymentStatus = OrderPaymentStatus.valueOf(orderRow[OrdersTable.paymentStatus]),
            subtotalAmount = orderRow[OrdersTable.subtotalAmount].toDouble(),
            discountAmount = orderRow[OrdersTable.discountAmount].toDouble(),
            deliveryFeeSnapshot = orderRow[OrdersTable.deliveryFeeSnapshot].toDouble(),
            totalAmount = orderRow[OrdersTable.totalAmount].toDouble(),
            promoCodeSnapshot = orderRow[OrdersTable.promoCodeSnapshot],
            customerNotes = orderRow[OrdersTable.customerNotes],
            cancellationReason = orderRow[OrdersTable.cancellationReason],
            estimatedDeliveryAt = orderRow[OrdersTable.estimatedDeliveryAt]?.toString(),
            createdAt = orderRow[OrdersTable.createdAt].toString(),
            items = items,
            statusHistory = history,
            paymentReference = paymentReference
        )
    }

    private fun ensureDatabaseConnected() {
        check(DatabaseFactory.isConnected) {
            "PostgreSQL database is not connected (${DatabaseFactory.statusMessage}). " +
                "Please start PostgreSQL or review docs/setup.md."
        }
    }
}
