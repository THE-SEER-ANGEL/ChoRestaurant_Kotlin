package com.chillrestaurant.backend.services

import com.chillrestaurant.backend.config.AppConfig
import com.chillrestaurant.backend.config.DatabaseFactory
import com.chillrestaurant.backend.config.DatabaseFactory.dbQuery
import com.chillrestaurant.backend.database.NotificationsTable
import com.chillrestaurant.backend.database.OrderStatusHistoryTable
import com.chillrestaurant.backend.database.OrdersTable
import com.chillrestaurant.backend.database.PaymentsTable
import com.chillrestaurant.backend.database.UsersTable
import com.chillrestaurant.backend.models.InitializePaymentRequest
import com.chillrestaurant.backend.models.InitializePaymentResponse
import com.chillrestaurant.backend.models.NotificationType
import com.chillrestaurant.backend.models.OrderPaymentStatus
import com.chillrestaurant.backend.models.OrderStatus
import com.chillrestaurant.backend.models.PaymentDto
import com.chillrestaurant.backend.models.PaymentMethod
import com.chillrestaurant.backend.models.PaymentTransactionStatus
import com.chillrestaurant.backend.models.UserRole
import com.chillrestaurant.backend.plugins.ForbiddenException
import com.chillrestaurant.backend.plugins.NotFoundException
import io.ktor.client.*
import io.ktor.client.engine.cio.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import org.jetbrains.exposed.sql.ResultRow
import org.jetbrains.exposed.sql.SortOrder
import org.jetbrains.exposed.sql.SqlExpressionBuilder.eq
import org.jetbrains.exposed.sql.insert
import org.jetbrains.exposed.sql.selectAll
import org.jetbrains.exposed.sql.update
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.OffsetDateTime
import java.util.UUID

/**
 * Handles Paystack transaction initialization in Ghana Cedis (GHS / Pesewas),
 * backend-only secret key verification, Cash on Delivery collection confirmation,
 * and payment audit records (Phase 8).
 */
class PaymentService(private val config: AppConfig) {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    private val httpClient = HttpClient(CIO) {
        install(ContentNegotiation) {
            json(json)
        }
    }

    @Serializable
    private data class PaystackInitPayload(
        val email: String,
        val amount: Long,
        val reference: String,
        val currency: String = "GHS",
        val callback_url: String? = null
    )

    /**
     * Initializes a Paystack payment transaction for an order in Ghana Cedis (GHS).
     */
    suspend fun initializePayment(userId: Long, userRole: UserRole, request: InitializePaymentRequest): InitializePaymentResponse {
        ensureDatabaseConnected()

        data class OrderPaymentContext(
            val paymentId: Long,
            val orderId: Long,
            val orderNumber: String,
            val customerEmail: String,
            val totalAmountGhs: Double,
            val amountPesewas: Long,
            val transactionReference: String
        )

        val ctx = dbQuery {
            val orderRow = OrdersTable
                .selectAll()
                .where { OrdersTable.id eq request.orderId }
                .firstOrNull()
                ?: throw NotFoundException("Order with ID ${request.orderId} was not found.")

            val customerId = orderRow[OrdersTable.customerId]
            if (customerId != userId && userRole != UserRole.ADMIN) {
                throw ForbiddenException("You are not authorized to initialize payment for this order.")
            }

            val orderStatus = OrderStatus.valueOf(orderRow[OrdersTable.status])
            require(orderStatus != OrderStatus.CANCELLED) {
                "Cannot pay for a cancelled order."
            }

            val paymentStatus = OrderPaymentStatus.valueOf(orderRow[OrdersTable.paymentStatus])
            require(paymentStatus != OrderPaymentStatus.PAID) {
                "Order ${orderRow[OrdersTable.orderNumber]} has already been paid."
            }

            val userRow = UsersTable
                .selectAll()
                .where { UsersTable.id eq customerId }
                .first()

            val orderNumber = orderRow[OrdersTable.orderNumber]
            val totalGhs = orderRow[OrdersTable.totalAmount].toDouble()
            val amountPesewas = convertGhsToPesewas(totalGhs)

            val existingPayment = PaymentsTable
                .selectAll()
                .where { PaymentsTable.orderId eq request.orderId }
                .orderBy(PaymentsTable.createdAt to SortOrder.DESC)
                .firstOrNull()

            val now = OffsetDateTime.now()
            val (paymentId, reference) = if (existingPayment != null &&
                existingPayment[PaymentsTable.status] == PaymentTransactionStatus.PENDING.name
            ) {
                existingPayment[PaymentsTable.id] to existingPayment[PaymentsTable.transactionReference]
            } else {
                val newRef = "PAY-$orderNumber-${UUID.randomUUID().toString().take(4).uppercase()}"
                val inserted = PaymentsTable.insert { row ->
                    row[orderId] = request.orderId
                    row[PaymentsTable.userId] = customerId
                    row[paymentMethod] = PaymentMethod.PAYSTACK.name
                    row[status] = PaymentTransactionStatus.PENDING.name
                    row[amount] = BigDecimal.valueOf(totalGhs)
                    row[currency] = "GHS"
                    row[transactionReference] = newRef
                    row[createdAt] = now
                    row[updatedAt] = now
                }
                inserted[PaymentsTable.id] to newRef
            }

            OrderPaymentContext(
                paymentId = paymentId,
                orderId = request.orderId,
                orderNumber = orderNumber,
                customerEmail = userRow[UsersTable.email],
                totalAmountGhs = totalGhs,
                amountPesewas = amountPesewas,
                transactionReference = reference
            )
        }

        if (hasConfiguredPaystackSecretKey(config.paystackSecretKey)) {
            val response: HttpResponse = httpClient.post("${config.paystackBaseUrl.trimEnd('/')}/transaction/initialize") {
                header(HttpHeaders.Authorization, "Bearer ${config.paystackSecretKey}")
                contentType(ContentType.Application.Json)
                setBody(
                    PaystackInitPayload(
                        email = ctx.customerEmail,
                        amount = ctx.amountPesewas,
                        reference = ctx.transactionReference,
                        currency = "GHS",
                        callback_url = request.callbackUrl
                    )
                )
            }

            val rawBody = response.bodyAsText()
            val rootObj = runCatching { json.parseToJsonElement(rawBody).jsonObject }.getOrNull()
            val isOk = rootObj?.get("status")?.jsonPrimitive?.booleanOrNull == true
            val dataObj = rootObj?.get("data")?.jsonObject

            if (response.status.isSuccess() && isOk && dataObj != null) {
                val authUrl = dataObj["authorization_url"]?.jsonPrimitive?.content ?: ""
                val accessCode = dataObj["access_code"]?.jsonPrimitive?.content ?: ""
                return InitializePaymentResponse(
                    paymentId = ctx.paymentId,
                    orderId = ctx.orderId,
                    orderNumber = ctx.orderNumber,
                    transactionReference = ctx.transactionReference,
                    amountGhs = ctx.totalAmountGhs,
                    amountPesewas = ctx.amountPesewas,
                    currency = "GHS",
                    authorizationUrl = authUrl,
                    accessCode = accessCode,
                    isSimulatedTestMode = false
                )
            } else {
                val msg = rootObj?.get("message")?.jsonPrimitive?.content ?: "Paystack initialization failed."
                throw IllegalStateException("Paystack error: $msg")
            }
        }

        val simulatedAccessCode = "ACCESS_DEV_${ctx.transactionReference}"
        val simulatedAuthUrl = "https://checkout.paystack.com/$simulatedAccessCode"
        return InitializePaymentResponse(
            paymentId = ctx.paymentId,
            orderId = ctx.orderId,
            orderNumber = ctx.orderNumber,
            transactionReference = ctx.transactionReference,
            amountGhs = ctx.totalAmountGhs,
            amountPesewas = ctx.amountPesewas,
            currency = "GHS",
            authorizationUrl = simulatedAuthUrl,
            accessCode = simulatedAccessCode,
            isSimulatedTestMode = true
        )
    }

    /**
     * Verifies a Paystack transaction reference on the backend before marking the order as PAID.
     */
    suspend fun verifyPayment(
        userId: Long,
        userRole: UserRole,
        transactionReference: String
    ): PaymentDto {
        val cleanRef = transactionReference.trim()
        require(cleanRef.isNotEmpty()) { "Transaction reference is required." }
        ensureDatabaseConnected()

        data class PendingVerificationContext(
            val paymentId: Long,
            val orderId: Long,
            val orderNumber: String,
            val customerId: Long,
            val expectedAmountGhs: Double,
            val expectedAmountPesewas: Long,
            val alreadyVerified: Boolean
        )

        val ctx = dbQuery {
            val row = (PaymentsTable innerJoin OrdersTable)
                .selectAll()
                .where { PaymentsTable.transactionReference eq cleanRef }
                .firstOrNull()
                ?: throw NotFoundException("Payment transaction '$cleanRef' was not found.")

            val customerId = row[OrdersTable.customerId]
            if (customerId != userId && userRole != UserRole.ADMIN && userRole != UserRole.STAFF) {
                throw ForbiddenException("You do not have permission to verify this payment.")
            }

            val expectedGhs = row[PaymentsTable.amount].toDouble()
            PendingVerificationContext(
                paymentId = row[PaymentsTable.id],
                orderId = row[OrdersTable.id],
                orderNumber = row[OrdersTable.orderNumber],
                customerId = customerId,
                expectedAmountGhs = expectedGhs,
                expectedAmountPesewas = convertGhsToPesewas(expectedGhs),
                alreadyVerified = row[PaymentsTable.status] == PaymentTransactionStatus.SUCCESS.name
            )
        }

        if (ctx.alreadyVerified) {
            return getPaymentById(ctx.paymentId)
        }

        val providerReference: String
        val providerResponseJson: String

        if (hasConfiguredPaystackSecretKey(config.paystackSecretKey)) {
            val response: HttpResponse = httpClient.get(
                "${config.paystackBaseUrl.trimEnd('/')}/transaction/verify/$cleanRef"
            ) {
                header(HttpHeaders.Authorization, "Bearer ${config.paystackSecretKey}")
            }

            providerResponseJson = response.bodyAsText()
            val rootObj = runCatching { json.parseToJsonElement(providerResponseJson).jsonObject }.getOrNull()
            val apiStatus = rootObj?.get("status")?.jsonPrimitive?.booleanOrNull == true
            val dataObj = rootObj?.get("data")?.jsonObject
            val gatewayStatus = dataObj?.get("status")?.jsonPrimitive?.content
            val paidPesewas = dataObj?.get("amount")?.jsonPrimitive?.longOrNull ?: 0L
            providerReference = dataObj?.get("id")?.jsonPrimitive?.content ?: cleanRef

            if (!response.status.isSuccess() || !apiStatus || gatewayStatus != "success") {
                markPaymentFailed(ctx.paymentId, ctx.orderId, providerResponseJson)
                throw IllegalArgumentException("Paystack verification failed: transaction status is '${gatewayStatus ?: "unverified"}'.")
            }

            if (paidPesewas < ctx.expectedAmountPesewas) {
                markPaymentFailed(ctx.paymentId, ctx.orderId, providerResponseJson)
                throw IllegalArgumentException(
                    "Paystack verified amount ($paidPesewas pesewas) is less than order total (${ctx.expectedAmountPesewas} pesewas)."
                )
            }
        } else {
            providerReference = "PSK-SANDBOX-$cleanRef"
            providerResponseJson = """{"status":true,"message":"Verification successful (Local Sandbox)","data":{"reference":"$cleanRef","status":"success","amount":${ctx.expectedAmountPesewas},"currency":"GHS"}}"""
        }

        return dbQuery {
            val now = OffsetDateTime.now()

            PaymentsTable.update({ PaymentsTable.id eq ctx.paymentId }) { row ->
                row[status] = PaymentTransactionStatus.SUCCESS.name
                row[PaymentsTable.providerReference] = providerReference
                row[PaymentsTable.providerResponseJson] = providerResponseJson
                row[verifiedAt] = now
                row[updatedAt] = now
            }

            val orderRow = OrdersTable
                .selectAll()
                .where { OrdersTable.id eq ctx.orderId }
                .first()
            val currentOrderStatus = OrderStatus.valueOf(orderRow[OrdersTable.status])
            val nextOrderStatus = if (currentOrderStatus == OrderStatus.PENDING) {
                OrderStatus.CONFIRMED
            } else {
                currentOrderStatus
            }

            OrdersTable.update({ OrdersTable.id eq ctx.orderId }) { row ->
                row[paymentStatus] = OrderPaymentStatus.PAID.name
                row[status] = nextOrderStatus.name
                row[updatedAt] = now
            }

            if (currentOrderStatus != nextOrderStatus) {
                OrderStatusHistoryTable.insert { row ->
                    row[orderId] = ctx.orderId
                    row[previousStatus] = currentOrderStatus.name
                    row[newStatus] = nextOrderStatus.name
                    row[changedByUserId] = userId
                    row[note] = "Paystack payment verified by backend (Ref: $cleanRef)"
                    row[createdAt] = now
                }
            }

            NotificationsTable.insert { row ->
                row[NotificationsTable.userId] = ctx.customerId
                row[orderId] = ctx.orderId
                row[type] = NotificationType.PAYMENT_CONFIRMATION.name
                row[title] = "Payment Confirmed for ${ctx.orderNumber}"
                row[message] = "Your payment of GH₵%,.2f (Ref: $cleanRef) has been verified and your order is confirmed!"
                    .format(ctx.expectedAmountGhs)
                row[isRead] = false
                row[createdAt] = now
            }

            loadPaymentDtoInTransaction(ctx.paymentId)
        }
    }

    /**
     * Allows Staff, Rider, or Admin to confirm Cash/POS on Delivery collection.
     */
    suspend fun confirmCashOnDeliveryCollection(
        actorUserId: Long,
        orderId: Long
    ): PaymentDto {
        ensureDatabaseConnected()

        return dbQuery {
            val now = OffsetDateTime.now()
            val orderRow = OrdersTable
                .selectAll()
                .where { OrdersTable.id eq orderId }
                .firstOrNull()
                ?: throw NotFoundException("Order $orderId not found.")

            val paymentRow = PaymentsTable
                .selectAll()
                .where { PaymentsTable.orderId eq orderId }
                .orderBy(PaymentsTable.createdAt to SortOrder.DESC)
                .firstOrNull()
                ?: throw NotFoundException("Payment record for order $orderId not found.")

            val paymentId = paymentRow[PaymentsTable.id]

            PaymentsTable.update({ PaymentsTable.id eq paymentId }) { row ->
                row[status] = PaymentTransactionStatus.SUCCESS.name
                row[providerReference] = "COD-COLLECTED-BY-$actorUserId"
                row[verifiedAt] = now
                row[updatedAt] = now
            }

            OrdersTable.update({ OrdersTable.id eq orderId }) { row ->
                row[paymentStatus] = OrderPaymentStatus.PAID.name
                row[updatedAt] = now
            }

            NotificationsTable.insert { row ->
                row[userId] = orderRow[OrdersTable.customerId]
                row[NotificationsTable.orderId] = orderId
                row[type] = NotificationType.PAYMENT_CONFIRMATION.name
                row[title] = "Cash on Delivery Received"
                row[message] = "Payment for order ${orderRow[OrdersTable.orderNumber]} has been marked as received."
                row[isRead] = false
                row[createdAt] = now
            }

            loadPaymentDtoInTransaction(paymentId)
        }
    }

    suspend fun getPaymentsForOrder(userId: Long, userRole: UserRole, orderId: Long): List<PaymentDto> {
        ensureDatabaseConnected()

        return dbQuery {
            val orderRow = OrdersTable
                .selectAll()
                .where { OrdersTable.id eq orderId }
                .firstOrNull()
                ?: throw NotFoundException("Order $orderId not found.")

            if (orderRow[OrdersTable.customerId] != userId &&
                userRole !in listOf(UserRole.STAFF, UserRole.RIDER, UserRole.ADMIN)
            ) {
                throw ForbiddenException("You do not have permission to view payments for this order.")
            }

            (PaymentsTable innerJoin OrdersTable)
                .selectAll()
                .where { PaymentsTable.orderId eq orderId }
                .orderBy(PaymentsTable.createdAt to SortOrder.DESC)
                .map { mapToPaymentDto(it) }
        }
    }

    suspend fun listMyPayments(userId: Long): List<PaymentDto> {
        ensureDatabaseConnected()

        return dbQuery {
            (PaymentsTable innerJoin OrdersTable)
                .selectAll()
                .where { PaymentsTable.userId eq userId }
                .orderBy(PaymentsTable.createdAt to SortOrder.DESC)
                .map { mapToPaymentDto(it) }
        }
    }

    private suspend fun markPaymentFailed(paymentId: Long, orderId: Long, rawResponse: String) {
        dbQuery {
            val now = OffsetDateTime.now()
            PaymentsTable.update({ PaymentsTable.id eq paymentId }) { row ->
                row[status] = PaymentTransactionStatus.FAILED.name
                row[providerResponseJson] = rawResponse
                row[updatedAt] = now
            }
            OrdersTable.update({ OrdersTable.id eq orderId }) { row ->
                row[paymentStatus] = OrderPaymentStatus.FAILED.name
                row[updatedAt] = now
            }
        }
    }

    private suspend fun getPaymentById(paymentId: Long): PaymentDto = dbQuery {
        loadPaymentDtoInTransaction(paymentId)
    }

    private fun loadPaymentDtoInTransaction(paymentId: Long): PaymentDto {
        val row = (PaymentsTable innerJoin OrdersTable)
            .selectAll()
            .where { PaymentsTable.id eq paymentId }
            .first()
        return mapToPaymentDto(row)
    }

    private fun mapToPaymentDto(row: ResultRow): PaymentDto {
        return PaymentDto(
            id = row[PaymentsTable.id],
            orderId = row[PaymentsTable.orderId],
            orderNumber = row[OrdersTable.orderNumber],
            userId = row[PaymentsTable.userId],
            paymentMethod = PaymentMethod.valueOf(row[PaymentsTable.paymentMethod]),
            status = PaymentTransactionStatus.valueOf(row[PaymentsTable.status]),
            amount = row[PaymentsTable.amount].toDouble(),
            currency = row[PaymentsTable.currency],
            transactionReference = row[PaymentsTable.transactionReference],
            providerReference = row[PaymentsTable.providerReference],
            verifiedAt = row[PaymentsTable.verifiedAt]?.toString(),
            createdAt = row[PaymentsTable.createdAt].toString()
        )
    }

    private fun ensureDatabaseConnected() {
        check(DatabaseFactory.isConnected) {
            "PostgreSQL database is not connected (${DatabaseFactory.statusMessage}). " +
                "Please start PostgreSQL or review docs/setup.md."
        }
    }

    companion object {
        /**
         * Paystack requires Ghana Cedi amounts in Pesewas (1 GHS = 100 Pesewas).
         */
        fun convertGhsToPesewas(amountGhs: Double): Long {
            require(amountGhs >= 0.0) { "Payment amount cannot be negative." }
            return BigDecimal.valueOf(amountGhs)
                .multiply(BigDecimal(100))
                .setScale(0, RoundingMode.HALF_UP)
                .toLong()
        }

        fun hasConfiguredPaystackSecretKey(secretKey: String): Boolean {
            val trimmed = secretKey.trim()
            return trimmed.isNotEmpty() &&
                (trimmed.startsWith("sk_test_") || trimmed.startsWith("sk_live_")) &&
                !trimmed.contains("replace_with_your", ignoreCase = true)
        }
    }
}
