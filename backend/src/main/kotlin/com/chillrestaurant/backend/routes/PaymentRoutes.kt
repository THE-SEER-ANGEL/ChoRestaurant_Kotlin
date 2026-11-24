package com.chillrestaurant.backend.routes

import com.chillrestaurant.backend.models.InitializePaymentRequest
import com.chillrestaurant.backend.models.UserRole
import com.chillrestaurant.backend.models.VerifyPaymentRequest
import com.chillrestaurant.backend.plugins.requireAuthenticatedUser
import com.chillrestaurant.backend.plugins.requireRole
import com.chillrestaurant.backend.services.PaymentService
import io.ktor.http.*
import io.ktor.server.auth.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*

/**
 * Protected REST endpoints for Paystack payment initialization, backend secret-key verification,
 * Cash on Delivery collection confirmation, and payment audit records (`/api/v1/payments/...`).
 */
fun Route.paymentRoutes(paymentService: PaymentService) {
    authenticate("auth-jwt") {
        route("/api/v1/payments") {

            // 1. Initialize a Paystack Transaction for an Order
            post("/initialize") {
                val user = call.requireAuthenticatedUser()
                val request = call.receive<InitializePaymentRequest>()
                val response = paymentService.initializePayment(user.userId, user.role, request)
                call.respond(HttpStatusCode.OK, response)
            }

            // 2. Verify a Payment Transaction Reference on the Backend
            post("/verify") {
                val user = call.requireAuthenticatedUser()
                val request = call.receive<VerifyPaymentRequest>()
                val verifiedPayment = paymentService.verifyPayment(
                    userId = user.userId,
                    userRole = user.role,
                    transactionReference = request.transactionReference
                )
                call.respond(HttpStatusCode.OK, verifiedPayment)
            }

            // 3. Staff, Rider, or Admin Only: Confirm Cash on Delivery Collection
            post("/cod/{orderId}/collect") {
                val actor = call.requireRole(UserRole.STAFF, UserRole.RIDER, UserRole.ADMIN)
                val orderId = call.parameters["orderId"]?.toLongOrNull()
                    ?: throw IllegalArgumentException("Invalid orderId parameter.")
                val payment = paymentService.confirmCashOnDeliveryCollection(actor.userId, orderId)
                call.respond(HttpStatusCode.OK, payment)
            }

            // 4. List Payment Records for a Specific Order
            get("/order/{orderId}") {
                val user = call.requireAuthenticatedUser()
                val orderId = call.parameters["orderId"]?.toLongOrNull()
                    ?: throw IllegalArgumentException("Invalid orderId parameter.")
                val payments = paymentService.getPaymentsForOrder(user.userId, user.role, orderId)
                call.respond(HttpStatusCode.OK, payments)
            }

            // 5. List All Payment Records for the Authenticated User
            get("/my") {
                val user = call.requireAuthenticatedUser()
                val payments = paymentService.listMyPayments(user.userId)
                call.respond(HttpStatusCode.OK, payments)
            }
        }
    }
}
