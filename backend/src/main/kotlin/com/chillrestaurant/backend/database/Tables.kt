package com.chillrestaurant.backend.database

import org.jetbrains.exposed.sql.ReferenceOption
import org.jetbrains.exposed.sql.Table
import org.jetbrains.exposed.sql.javatime.CurrentTimestampWithTimeZone
import org.jetbrains.exposed.sql.javatime.timestampWithTimeZone
import java.math.BigDecimal

/**
 * JetBrains Exposed SQL DSL table definitions matching `database/migrations/V1__init_schema.sql`.
 * Keeping all 19 tables in one clear, well-documented file makes relationships easy to read and trace.
 */

// 1. Users
object UsersTable : Table("users") {
    val id = long("id").autoIncrement()
    val email = varchar("email", 255).uniqueIndex()
    val phone = varchar("phone", 30).nullable().uniqueIndex()
    val passwordHash = varchar("password_hash", 255)
    val fullName = varchar("full_name", 150)
    val role = varchar("role", 20)
    val isActive = bool("is_active").default(true)
    val createdAt = timestampWithTimeZone("created_at").defaultExpression(CurrentTimestampWithTimeZone)
    val updatedAt = timestampWithTimeZone("updated_at").defaultExpression(CurrentTimestampWithTimeZone)

    override val primaryKey = PrimaryKey(id)
}

// 2. Addresses
object AddressesTable : Table("addresses") {
    val id = long("id").autoIncrement()
    val userId = long("user_id").references(UsersTable.id, onDelete = ReferenceOption.CASCADE)
    val label = varchar("label", 60)
    val recipientName = varchar("recipient_name", 150)
    val recipientPhone = varchar("recipient_phone", 30)
    val streetAddress = text("street_address")
    val city = varchar("city", 100)
    val state = varchar("state", 100).nullable()
    val postalCode = varchar("postal_code", 30).nullable()
    val landmark = text("landmark").nullable()
    val deliveryInstructions = text("delivery_instructions").nullable()
    val latitude = decimal("latitude", 10, 7).nullable()
    val longitude = decimal("longitude", 10, 7).nullable()
    val isDefault = bool("is_default").default(false)
    val isArchived = bool("is_archived").default(false)
    val createdAt = timestampWithTimeZone("created_at").defaultExpression(CurrentTimestampWithTimeZone)
    val updatedAt = timestampWithTimeZone("updated_at").defaultExpression(CurrentTimestampWithTimeZone)

    override val primaryKey = PrimaryKey(id)
}

// 3. CustomerProfiles
object CustomerProfilesTable : Table("customer_profiles") {
    val id = long("id").autoIncrement()
    val userId = long("user_id").references(UsersTable.id, onDelete = ReferenceOption.CASCADE).uniqueIndex()
    val avatarUrl = text("avatar_url").nullable()
    val dietaryPreferences = text("dietary_preferences").nullable()
    val loyaltyPoints = integer("loyalty_points").default(0)
    val defaultAddressId = long("default_address_id")
        .references(AddressesTable.id, onDelete = ReferenceOption.SET_NULL)
        .nullable()
    val createdAt = timestampWithTimeZone("created_at").defaultExpression(CurrentTimestampWithTimeZone)
    val updatedAt = timestampWithTimeZone("updated_at").defaultExpression(CurrentTimestampWithTimeZone)

    override val primaryKey = PrimaryKey(id)
}

// 4. RiderProfiles
object RiderProfilesTable : Table("rider_profiles") {
    val id = long("id").autoIncrement()
    val userId = long("user_id").references(UsersTable.id, onDelete = ReferenceOption.CASCADE).uniqueIndex()
    val vehicleType = varchar("vehicle_type", 50)
    val vehiclePlateNumber = varchar("vehicle_plate_number", 40).nullable()
    val licenseNumber = varchar("license_number", 60).nullable()
    val availabilityStatus = varchar("availability_status", 20).default("OFFLINE")
    val isVerified = bool("is_verified").default(false)
    val totalDeliveries = integer("total_deliveries").default(0)
    val createdAt = timestampWithTimeZone("created_at").defaultExpression(CurrentTimestampWithTimeZone)
    val updatedAt = timestampWithTimeZone("updated_at").defaultExpression(CurrentTimestampWithTimeZone)

    override val primaryKey = PrimaryKey(id)
}

// 5. Categories
object CategoriesTable : Table("categories") {
    val id = long("id").autoIncrement()
    val name = varchar("name", 100).uniqueIndex()
    val slug = varchar("slug", 120).uniqueIndex()
    val description = text("description").nullable()
    val imageUrl = text("image_url").nullable()
    val displayOrder = integer("display_order").default(0)
    val isActive = bool("is_active").default(true)
    val createdAt = timestampWithTimeZone("created_at").defaultExpression(CurrentTimestampWithTimeZone)
    val updatedAt = timestampWithTimeZone("updated_at").defaultExpression(CurrentTimestampWithTimeZone)

    override val primaryKey = PrimaryKey(id)
}

// 6. FoodItems
object FoodItemsTable : Table("food_items") {
    val id = long("id").autoIncrement()
    val categoryId = long("category_id").references(CategoriesTable.id, onDelete = ReferenceOption.RESTRICT)
    val name = varchar("name", 150)
    val slug = varchar("slug", 170).uniqueIndex()
    val description = text("description")
    val imageUrl = text("image_url").nullable()
    val price = decimal("price", 12, 2)
    val estimatedPrepMinutes = integer("estimated_prep_minutes").default(20)
    val isAvailable = bool("is_available").default(true)
    val isFeatured = bool("is_featured").default(false)
    val calories = integer("calories").nullable()
    val spicyLevel = integer("spicy_level").default(0)
    val averageRating = decimal("average_rating", 3, 2).default(BigDecimal("0.00"))
    val reviewCount = integer("review_count").default(0)
    val createdAt = timestampWithTimeZone("created_at").defaultExpression(CurrentTimestampWithTimeZone)
    val updatedAt = timestampWithTimeZone("updated_at").defaultExpression(CurrentTimestampWithTimeZone)

    override val primaryKey = PrimaryKey(id)
}

// 7. Campaigns
object CampaignsTable : Table("campaigns") {
    val id = long("id").autoIncrement()
    val title = varchar("title", 150)
    val description = text("description").nullable()
    val bannerImageUrl = text("banner_image_url").nullable()
    val discountType = varchar("discount_type", 20)
    val discountValue = decimal("discount_value", 12, 2)
    val startAt = timestampWithTimeZone("start_at")
    val endAt = timestampWithTimeZone("end_at")
    val isActive = bool("is_active").default(true)
    val createdByUserId = long("created_by_user_id")
        .references(UsersTable.id, onDelete = ReferenceOption.SET_NULL)
        .nullable()
    val createdAt = timestampWithTimeZone("created_at").defaultExpression(CurrentTimestampWithTimeZone)
    val updatedAt = timestampWithTimeZone("updated_at").defaultExpression(CurrentTimestampWithTimeZone)

    override val primaryKey = PrimaryKey(id)
}

// 8. CampaignItems
object CampaignItemsTable : Table("campaign_items") {
    val id = long("id").autoIncrement()
    val campaignId = long("campaign_id").references(CampaignsTable.id, onDelete = ReferenceOption.CASCADE)
    val foodItemId = long("food_item_id").references(FoodItemsTable.id, onDelete = ReferenceOption.CASCADE)
    val promotionalPrice = decimal("promotional_price", 12, 2).nullable()
    val createdAt = timestampWithTimeZone("created_at").defaultExpression(CurrentTimestampWithTimeZone)

    override val primaryKey = PrimaryKey(id)

    init {
        uniqueIndex(campaignId, foodItemId)
    }
}

// 9. PromoCodes
object PromoCodesTable : Table("promo_codes") {
    val id = long("id").autoIncrement()
    val code = varchar("code", 50).uniqueIndex()
    val description = text("description").nullable()
    val campaignId = long("campaign_id")
        .references(CampaignsTable.id, onDelete = ReferenceOption.SET_NULL)
        .nullable()
    val discountType = varchar("discount_type", 20)
    val discountValue = decimal("discount_value", 12, 2)
    val minOrderAmount = decimal("min_order_amount", 12, 2).default(BigDecimal("0.00"))
    val maxDiscountAmount = decimal("max_discount_amount", 12, 2).nullable()
    val usageLimit = integer("usage_limit").nullable()
    val perUserLimit = integer("per_user_limit").default(1)
    val usedCount = integer("used_count").default(0)
    val startAt = timestampWithTimeZone("start_at")
    val endAt = timestampWithTimeZone("end_at")
    val isActive = bool("is_active").default(true)
    val createdAt = timestampWithTimeZone("created_at").defaultExpression(CurrentTimestampWithTimeZone)
    val updatedAt = timestampWithTimeZone("updated_at").defaultExpression(CurrentTimestampWithTimeZone)

    override val primaryKey = PrimaryKey(id)
}

// 10. Carts
object CartsTable : Table("carts") {
    val id = long("id").autoIncrement()
    val userId = long("user_id").references(UsersTable.id, onDelete = ReferenceOption.CASCADE).uniqueIndex()
    val promoCodeId = long("promo_code_id")
        .references(PromoCodesTable.id, onDelete = ReferenceOption.SET_NULL)
        .nullable()
    val createdAt = timestampWithTimeZone("created_at").defaultExpression(CurrentTimestampWithTimeZone)
    val updatedAt = timestampWithTimeZone("updated_at").defaultExpression(CurrentTimestampWithTimeZone)

    override val primaryKey = PrimaryKey(id)
}

// 11. CartItems
object CartItemsTable : Table("cart_items") {
    val id = long("id").autoIncrement()
    val cartId = long("cart_id").references(CartsTable.id, onDelete = ReferenceOption.CASCADE)
    val foodItemId = long("food_item_id").references(FoodItemsTable.id, onDelete = ReferenceOption.CASCADE)
    val quantity = integer("quantity")
    val specialInstructions = text("special_instructions").nullable()
    val createdAt = timestampWithTimeZone("created_at").defaultExpression(CurrentTimestampWithTimeZone)
    val updatedAt = timestampWithTimeZone("updated_at").defaultExpression(CurrentTimestampWithTimeZone)

    override val primaryKey = PrimaryKey(id)

    init {
        uniqueIndex(cartId, foodItemId)
    }
}

// 12. Orders
object OrdersTable : Table("orders") {
    val id = long("id").autoIncrement()
    val orderNumber = varchar("order_number", 40).uniqueIndex()
    val customerId = long("customer_id").references(UsersTable.id, onDelete = ReferenceOption.RESTRICT)
    val deliveryAddressId = long("delivery_address_id")
        .references(AddressesTable.id, onDelete = ReferenceOption.SET_NULL)
        .nullable()
    val deliveryAddressSnapshot = text("delivery_address_snapshot")
    val recipientNameSnapshot = varchar("recipient_name_snapshot", 150)
    val recipientPhoneSnapshot = varchar("recipient_phone_snapshot", 30)
    val status = varchar("status", 25).default("PENDING")
    val paymentMethod = varchar("payment_method", 25)
    val paymentStatus = varchar("payment_status", 25).default("PENDING")
    val subtotalAmount = decimal("subtotal_amount", 12, 2)
    val discountAmount = decimal("discount_amount", 12, 2).default(BigDecimal("0.00"))
    val deliveryFeeSnapshot = decimal("delivery_fee_snapshot", 12, 2).default(BigDecimal("0.00"))
    val totalAmount = decimal("total_amount", 12, 2)
    val promoCodeId = long("promo_code_id")
        .references(PromoCodesTable.id, onDelete = ReferenceOption.SET_NULL)
        .nullable()
    val promoCodeSnapshot = varchar("promo_code_snapshot", 50).nullable()
    val customerNotes = text("customer_notes").nullable()
    val cancellationReason = text("cancellation_reason").nullable()
    val confirmedByStaffId = long("confirmed_by_staff_id")
        .references(UsersTable.id, onDelete = ReferenceOption.SET_NULL)
        .nullable()
    val estimatedDeliveryAt = timestampWithTimeZone("estimated_delivery_at").nullable()
    val deliveredAt = timestampWithTimeZone("delivered_at").nullable()
    val cancelledAt = timestampWithTimeZone("cancelled_at").nullable()
    val createdAt = timestampWithTimeZone("created_at").defaultExpression(CurrentTimestampWithTimeZone)
    val updatedAt = timestampWithTimeZone("updated_at").defaultExpression(CurrentTimestampWithTimeZone)

    override val primaryKey = PrimaryKey(id)
}

// 13. OrderItems
object OrderItemsTable : Table("order_items") {
    val id = long("id").autoIncrement()
    val orderId = long("order_id").references(OrdersTable.id, onDelete = ReferenceOption.CASCADE)
    val foodItemId = long("food_item_id")
        .references(FoodItemsTable.id, onDelete = ReferenceOption.SET_NULL)
        .nullable()
    val foodNameSnapshot = varchar("food_name_snapshot", 150)
    val unitPriceSnapshot = decimal("unit_price_snapshot", 12, 2)
    val quantity = integer("quantity")
    val lineTotal = decimal("line_total", 12, 2)
    val specialInstructions = text("special_instructions").nullable()
    val createdAt = timestampWithTimeZone("created_at").defaultExpression(CurrentTimestampWithTimeZone)

    override val primaryKey = PrimaryKey(id)
}

// 14. OrderStatusHistory
object OrderStatusHistoryTable : Table("order_status_history") {
    val id = long("id").autoIncrement()
    val orderId = long("order_id").references(OrdersTable.id, onDelete = ReferenceOption.CASCADE)
    val previousStatus = varchar("previous_status", 25).nullable()
    val newStatus = varchar("new_status", 25)
    val changedByUserId = long("changed_by_user_id")
        .references(UsersTable.id, onDelete = ReferenceOption.SET_NULL)
        .nullable()
    val note = text("note").nullable()
    val createdAt = timestampWithTimeZone("created_at").defaultExpression(CurrentTimestampWithTimeZone)

    override val primaryKey = PrimaryKey(id)
}

// 15. Payments
object PaymentsTable : Table("payments") {
    val id = long("id").autoIncrement()
    val orderId = long("order_id").references(OrdersTable.id, onDelete = ReferenceOption.RESTRICT)
    val userId = long("user_id").references(UsersTable.id, onDelete = ReferenceOption.RESTRICT)
    val paymentMethod = varchar("payment_method", 25)
    val status = varchar("status", 25).default("PENDING")
    val amount = decimal("amount", 12, 2)
    val currency = varchar("currency", 10).default("GHS")
    val transactionReference = varchar("transaction_reference", 120).uniqueIndex()
    val providerReference = varchar("provider_reference", 120).nullable()
    val providerResponseJson = text("provider_response_json").nullable()
    val verifiedAt = timestampWithTimeZone("verified_at").nullable()
    val createdAt = timestampWithTimeZone("created_at").defaultExpression(CurrentTimestampWithTimeZone)
    val updatedAt = timestampWithTimeZone("updated_at").defaultExpression(CurrentTimestampWithTimeZone)

    override val primaryKey = PrimaryKey(id)
}

// 16. Deliveries
object DeliveriesTable : Table("deliveries") {
    val id = long("id").autoIncrement()
    val orderId = long("order_id").references(OrdersTable.id, onDelete = ReferenceOption.RESTRICT).uniqueIndex()
    val riderId = long("rider_id")
        .references(UsersTable.id, onDelete = ReferenceOption.SET_NULL)
        .nullable()
    val assignedByUserId = long("assigned_by_user_id")
        .references(UsersTable.id, onDelete = ReferenceOption.SET_NULL)
        .nullable()
    val status = varchar("status", 25).default("PENDING_ASSIGNMENT")
    val pickupAddress = text("pickup_address")
    val destinationAddress = text("destination_address")
    val destinationLatitude = decimal("destination_latitude", 10, 7).nullable()
    val destinationLongitude = decimal("destination_longitude", 10, 7).nullable()
    val deliveryFee = decimal("delivery_fee", 12, 2).default(BigDecimal("0.00"))
    val assignedAt = timestampWithTimeZone("assigned_at").nullable()
    val acceptedAt = timestampWithTimeZone("accepted_at").nullable()
    val pickedUpAt = timestampWithTimeZone("picked_up_at").nullable()
    val deliveredAt = timestampWithTimeZone("delivered_at").nullable()
    val deliveryNotes = text("delivery_notes").nullable()
    val createdAt = timestampWithTimeZone("created_at").defaultExpression(CurrentTimestampWithTimeZone)
    val updatedAt = timestampWithTimeZone("updated_at").defaultExpression(CurrentTimestampWithTimeZone)

    override val primaryKey = PrimaryKey(id)
}

// 17. RiderLocations
object RiderLocationsTable : Table("rider_locations") {
    val id = long("id").autoIncrement()
    val riderId = long("rider_id").references(UsersTable.id, onDelete = ReferenceOption.CASCADE)
    val deliveryId = long("delivery_id").references(DeliveriesTable.id, onDelete = ReferenceOption.CASCADE)
    val latitude = decimal("latitude", 10, 7)
    val longitude = decimal("longitude", 10, 7)
    val heading = decimal("heading", 6, 2).nullable()
    val speedKmh = decimal("speed_kmh", 6, 2).nullable()
    val recordedAt = timestampWithTimeZone("recorded_at").defaultExpression(CurrentTimestampWithTimeZone)

    override val primaryKey = PrimaryKey(id)
}

// 18. Notifications
object NotificationsTable : Table("notifications") {
    val id = long("id").autoIncrement()
    val userId = long("user_id").references(UsersTable.id, onDelete = ReferenceOption.CASCADE)
    val orderId = long("order_id")
        .references(OrdersTable.id, onDelete = ReferenceOption.SET_NULL)
        .nullable()
    val type = varchar("type", 30)
    val title = varchar("title", 160)
    val message = text("message")
    val isRead = bool("is_read").default(false)
    val readAt = timestampWithTimeZone("read_at").nullable()
    val createdAt = timestampWithTimeZone("created_at").defaultExpression(CurrentTimestampWithTimeZone)

    override val primaryKey = PrimaryKey(id)
}

// 19. Reviews
object ReviewsTable : Table("reviews") {
    val id = long("id").autoIncrement()
    val orderId = long("order_id").references(OrdersTable.id, onDelete = ReferenceOption.CASCADE)
    val customerId = long("customer_id").references(UsersTable.id, onDelete = ReferenceOption.CASCADE)
    val foodItemId = long("food_item_id")
        .references(FoodItemsTable.id, onDelete = ReferenceOption.SET_NULL)
        .nullable()
    val rating = integer("rating")
    val comment = text("comment").nullable()
    val moderationStatus = varchar("moderation_status", 20).default("APPROVED")
    val moderatedByUserId = long("moderated_by_user_id")
        .references(UsersTable.id, onDelete = ReferenceOption.SET_NULL)
        .nullable()
    val moderationNote = text("moderation_note").nullable()
    val createdAt = timestampWithTimeZone("created_at").defaultExpression(CurrentTimestampWithTimeZone)
    val updatedAt = timestampWithTimeZone("updated_at").defaultExpression(CurrentTimestampWithTimeZone)

    override val primaryKey = PrimaryKey(id)
}
