package com.chillrestaurant.backend.routes

import com.chillrestaurant.backend.models.AddToCartRequest
import com.chillrestaurant.backend.models.ApplyPromoCodeRequest
import com.chillrestaurant.backend.models.UpdateCartItemRequest
import com.chillrestaurant.backend.plugins.requireAuthenticatedUser
import com.chillrestaurant.backend.services.CartService
import io.ktor.http.*
import io.ktor.server.auth.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*

/**
 * Protected REST endpoints for customer shopping cart operations (`/api/v1/cart/...`).
 */
fun Route.cartRoutes(cartService: CartService) {
    authenticate("auth-jwt") {
        route("/api/v1/cart") {

            // 1. Get Current Cart & Server-Calculated Totals
            get {
                val user = call.requireAuthenticatedUser()
                val cart = cartService.getCart(user.userId)
                call.respond(HttpStatusCode.OK, cart)
            }

            // 2. Add Item to Cart (or increment quantity if already in cart)
            post("/items") {
                val user = call.requireAuthenticatedUser()
                val request = call.receive<AddToCartRequest>()
                val cart = cartService.addItem(user.userId, request)
                call.respond(HttpStatusCode.OK, cart)
            }

            // 3. Update Cart Item Quantity or Special Instructions
            put("/items/{foodItemId}") {
                val user = call.requireAuthenticatedUser()
                val foodItemId = call.parameters["foodItemId"]?.toLongOrNull()
                    ?: throw IllegalArgumentException("Invalid foodItemId parameter.")
                val request = call.receive<UpdateCartItemRequest>()
                val cart = cartService.updateItem(user.userId, foodItemId, request)
                call.respond(HttpStatusCode.OK, cart)
            }

            // 4. Remove a Single Item from Cart
            delete("/items/{foodItemId}") {
                val user = call.requireAuthenticatedUser()
                val foodItemId = call.parameters["foodItemId"]?.toLongOrNull()
                    ?: throw IllegalArgumentException("Invalid foodItemId parameter.")
                val cart = cartService.removeItem(user.userId, foodItemId)
                call.respond(HttpStatusCode.OK, cart)
            }

            // 5. Clear All Items from Cart
            delete {
                val user = call.requireAuthenticatedUser()
                val cart = cartService.clearCart(user.userId)
                call.respond(HttpStatusCode.OK, cart)
            }

            // 6. Validate and Apply a Promotional Discount Code
            post("/promo") {
                val user = call.requireAuthenticatedUser()
                val request = call.receive<ApplyPromoCodeRequest>()
                val cart = cartService.applyPromoCode(user.userId, request.code)
                call.respond(HttpStatusCode.OK, cart)
            }

            // 7. Remove Currently Applied Promotional Code
            delete("/promo") {
                val user = call.requireAuthenticatedUser()
                val cart = cartService.removePromoCode(user.userId)
                call.respond(HttpStatusCode.OK, cart)
            }
        }
    }
}
