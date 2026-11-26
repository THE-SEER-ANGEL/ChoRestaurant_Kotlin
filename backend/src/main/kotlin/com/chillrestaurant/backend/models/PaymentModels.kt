package com.chillrestaurant.backend.models

import kotlinx.serialization.Serializable

/**
 * Request payload for `POST /api/v1/payments/initialize`.
 */
@Serializable
data class InitializePaymentRequest(
    val orderId: Long,
    val callbackUrl: String? = null
)

/**
 * Response returned when the backend initializes a Paystack transaction in Ghana Cedis (GHS).
 * Paystack amounts for GHS are transmitted in Pesewas (1 GHS = 100 Pesewas).
 */
@Serializable
data class InitializePaymentResponse(
    val paymentId: Long,
    val orderId: Long,
    val orderNumber: String,
    val transactionReference: String,
    val amountGhs: Double,
    val amountPesewas: Long,
    val currency: String = "GHS",
    val authorizationUrl: String,
    val accessCode: String,
    val isSimulatedTestMode: Boolean = false
)

/**
 * Request payload for `POST /api/v1/payments/verify`.
 */
@Serializable
data class VerifyPaymentRequest(
    val transactionReference: String
)

/**
 * Payment record representation returned by `/api/v1/payments/...`.
 */
@Serializable
data class PaymentDto(
    val id: Long,
    val orderId: Long,
    val orderNumber: String,
    val userId: Long,
    val paymentMethod: PaymentMethod,
    val status: PaymentTransactionStatus,
    val amount: Double,
    val currency: String = "GHS",
    val transactionReference: String,
    val providerReference: String? = null,
    val verifiedAt: String? = null,
    val createdAt: String
)
