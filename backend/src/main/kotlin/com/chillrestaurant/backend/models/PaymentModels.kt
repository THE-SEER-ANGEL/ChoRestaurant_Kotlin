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
 * Response returned when the backend initializes a Paystack transaction.
 * Notice: Only the public `authorizationUrl`, `accessCode`, and `transactionReference`
 * are sent to the Android client — never the Paystack secret key.
 */
@Serializable
data class InitializePaymentResponse(
    val paymentId: Long,
    val orderId: Long,
    val orderNumber: String,
    val transactionReference: String,
    val amountNgn: Double,
    val amountKobo: Long,
    val currency: String = "NGN",
    val authorizationUrl: String,
    val accessCode: String,
    val isSimulatedTestMode: Boolean = false
)

/**
 * Request payload for `POST /api/v1/payments/verify`.
 * The client only submits the `transactionReference`; the backend verifies the payment
 * directly with Paystack using `PAYSTACK_SECRET_KEY`.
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
    val currency: String,
    val transactionReference: String,
    val providerReference: String? = null,
    val verifiedAt: String? = null,
    val createdAt: String
)
