package com.chillrestaurant.backend.models

import kotlinx.serialization.Serializable

/**
 * The four primary user roles supported by Chill Restaurant.
 */
@Serializable
enum class UserRole {
    CUSTOMER,
    STAFF,
    RIDER,
    ADMIN
}

/**
 * Lifecycle statuses for a customer order.
 */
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

/**
 * Supported payment methods at checkout.
 */
@Serializable
enum class PaymentMethod {
    PAYSTACK,
    CASH_ON_DELIVERY
}

/**
 * Payment status stored on an Order summary.
 */
@Serializable
enum class OrderPaymentStatus {
    PENDING,
    PAID,
    FAILED,
    REFUNDED
}

/**
 * Status of an individual payment transaction in the `payments` table.
 */
@Serializable
enum class PaymentTransactionStatus {
    PENDING,
    SUCCESS,
    FAILED,
    REFUNDED
}

/**
 * Status of a delivery assignment in the `deliveries` table.
 */
@Serializable
enum class DeliveryStatus {
    PENDING_ASSIGNMENT,
    ASSIGNED,
    ACCEPTED,
    PICKED_UP,
    IN_TRANSIT,
    DELIVERED,
    CANCELLED
}

/**
 * Availability status of a delivery rider in `rider_profiles`.
 */
@Serializable
enum class RiderAvailabilityStatus {
    OFFLINE,
    AVAILABLE,
    BUSY
}

/**
 * Discount calculation type for Campaigns and PromoCodes.
 */
@Serializable
enum class DiscountType {
    PERCENTAGE,
    FIXED_AMOUNT
}

/**
 * Notification event categories in `notifications`.
 */
@Serializable
enum class NotificationType {
    ORDER_RECEIVED,
    ORDER_CONFIRMED,
    ORDER_PREPARING,
    ORDER_READY,
    RIDER_ASSIGNED,
    ORDER_PICKED_UP,
    ORDER_DELIVERED,
    ORDER_CANCELLED,
    PAYMENT_CONFIRMATION,
    PROMOTION,
    SYSTEM
}

/**
 * Moderation states for customer reviews in `reviews`.
 */
@Serializable
enum class ReviewModerationStatus {
    PENDING,
    APPROVED,
    REJECTED
}
