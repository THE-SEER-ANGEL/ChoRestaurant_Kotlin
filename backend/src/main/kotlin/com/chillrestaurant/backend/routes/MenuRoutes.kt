package com.chillrestaurant.backend.routes

import com.chillrestaurant.backend.models.UpdateAvailabilityRequest
import com.chillrestaurant.backend.models.UserRole
import com.chillrestaurant.backend.plugins.requireRole
import com.chillrestaurant.backend.services.MenuService
import io.ktor.http.*
import io.ktor.server.auth.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*

/**
 * REST endpoints for Menu browsing, searching, filtering, food details,
 * and Staff/Admin food availability management (`/api/v1/menu/...`).
 */
fun Route.menuRoutes(menuService: MenuService) {
    route("/api/v1/menu") {

        // 1. Consolidated Customer Home Feed (Categories, Featured Specials, Popular Items, Active Campaign)
        get("/home") {
            val feed = menuService.getHomeFeed()
            call.respond(HttpStatusCode.OK, feed)
        }

        // 2. List Active Food Categories
        get("/categories") {
            val categories = menuService.listCategories(includeInactive = false)
            call.respond(HttpStatusCode.OK, categories)
        }

        // 3. Search & Filter Menu Food Items
        get("/items") {
            val categoryId = call.request.queryParameters["categoryId"]?.toLongOrNull()
            val categorySlug = call.request.queryParameters["categorySlug"]
            val search = call.request.queryParameters["search"]
            val availableOnly = call.request.queryParameters["availableOnly"]?.toBooleanStrictOrNull() ?: false
            val featuredOnly = call.request.queryParameters["featuredOnly"]?.toBooleanStrictOrNull() ?: false
            val maxPrice = call.request.queryParameters["maxPrice"]?.toDoubleOrNull()
            val maxPrepMinutes = call.request.queryParameters["maxPrepMinutes"]?.toIntOrNull()

            val items = menuService.listFoodItems(
                categoryId = categoryId,
                categorySlug = categorySlug,
                searchQuery = search,
                onlyAvailable = availableOnly,
                onlyFeatured = featuredOnly,
                maxPrice = maxPrice,
                maxPrepMinutes = maxPrepMinutes
            )
            call.respond(HttpStatusCode.OK, items)
        }

        // 4. Get Single Food Item Details by ID
        get("/items/{id}") {
            val foodItemId = call.parameters["id"]?.toLongOrNull()
                ?: throw IllegalArgumentException("Invalid food item ID.")
            val item = menuService.getFoodItemById(foodItemId)
            call.respond(HttpStatusCode.OK, item)
        }

        // 5. Staff & Admin Only: Toggle Food Item Availability
        authenticate("auth-jwt") {
            patch("/items/{id}/availability") {
                call.requireRole(UserRole.STAFF, UserRole.ADMIN)
                val foodItemId = call.parameters["id"]?.toLongOrNull()
                    ?: throw IllegalArgumentException("Invalid food item ID.")
                val request = call.receive<UpdateAvailabilityRequest>()
                val updated = menuService.updateFoodAvailability(foodItemId, request.isAvailable)
                call.respond(HttpStatusCode.OK, updated)
            }
        }
    }
}
