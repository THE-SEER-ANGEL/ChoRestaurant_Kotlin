package com.chillrestaurant.app.data.model

import kotlinx.serialization.Serializable

@Serializable
enum class PaymentTransactionStatus {
    PENDING,
    SUCCESS,
    FAILED,
    REFUNDED
}

@Serializable
data class InitializePaymentRequest(
    val orderId: Long,
    val callbackUrl: String? = null
)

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
) {
    val formattedAmountNgn: String
        get() = "₦%,.0f".format(amountNgn)
}

@Serializable
data class VerifyPaymentRequest(
    val transactionReference: String
)

@Serializable
data class PaymentDto(
    val id: Long,
    val orderId: Long,
    val orderNumber: String,
    val userId: Long,
    val paymentMethod: PaymentMethod,
    val status: PaymentTransactionStatus,
    val amount: Double,
    val currency: String = "NGN",
    val transactionReference: String,
    val providerReference: String? = null,
    val verifiedAt: String? = null,
    val createdAt: String
) {
    val formattedAmount: String
        get() = "₦%,.0f".format(amount)
}
