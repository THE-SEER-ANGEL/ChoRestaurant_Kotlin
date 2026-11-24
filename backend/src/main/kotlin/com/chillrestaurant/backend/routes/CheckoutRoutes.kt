package com.chillrestaurant.backend.routes

import com.chillrestaurant.backend.models.MessageResponse
import com.chillrestaurant.backend.models.PlaceOrderRequest
import com.chillrestaurant.backend.models.SaveAddressRequest
import com.chillrestaurant.backend.plugins.requireAuthenticatedUser
import com.chillrestaurant.backend.services.AddressService
import com.chillrestaurant.backend.services.CheckoutService
import io.ktor.http.*
import io.ktor.server.auth.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*

/**
 * Protected REST endpoints for Delivery Addresses (`/api/v1/addresses`)
 * and Checkout Order Creation (`/api/v1/checkout/orders`).
 */
fun Route.checkoutRoutes(
    addressService: AddressService,
    checkoutService: CheckoutService
) {
    authenticate("auth-jwt") {

        // --- Customer Delivery Addresses ---
        route("/api/v1/addresses") {
            get {
                val user = call.requireAuthenticatedUser()
                val addresses = addressService.listAddresses(user.userId)
                call.respond(HttpStatusCode.OK, addresses)
            }

            post {
                val user = call.requireAuthenticatedUser()
                val request = call.receive<SaveAddressRequest>()
                val created = addressService.createAddress(user.userId, request)
                call.respond(HttpStatusCode.Created, created)
            }

            put("/{id}") {
                val user = call.requireAuthenticatedUser()
                val addressId = call.parameters["id"]?.toLongOrNull()
                    ?: throw IllegalArgumentException("Invalid address ID.")
                val request = call.receive<SaveAddressRequest>()
                val updated = addressService.updateAddress(user.userId, addressId, request)
                call.respond(HttpStatusCode.OK, updated)
            }

            delete("/{id}") {
                val user = call.requireAuthenticatedUser()
                val addressId = call.parameters["id"]?.toLongOrNull()
                    ?: throw IllegalArgumentException("Invalid address ID.")
                addressService.deleteAddress(user.userId, addressId)
                call.respond(HttpStatusCode.OK, MessageResponse("Delivery address removed."))
            }
        }

        // --- Checkout & Atomic Order Creation ---
        route("/api/v1/checkout") {
            post("/orders") {
                val user = call.requireAuthenticatedUser()
                val request = call.receive<PlaceOrderRequest>()
                val order = checkoutService.placeOrder(user.userId, request)
                call.respond(HttpStatusCode.Created, order)
            }
        }
    }
}
