package com.chillrestaurant.backend.routes

import com.chillrestaurant.backend.models.LoginRequest
import com.chillrestaurant.backend.models.MessageResponse
import com.chillrestaurant.backend.models.RegisterRequest
import com.chillrestaurant.backend.models.UpdateProfileRequest
import com.chillrestaurant.backend.plugins.requireAuthenticatedUser
import com.chillrestaurant.backend.services.AuthService
import io.ktor.http.*
import io.ktor.server.auth.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*

/**
 * REST endpoints for authentication and profile management (`/api/v1/auth/...`).
 */
fun Route.authRoutes(authService: AuthService) {
    route("/api/v1/auth") {

        // 1. Customer Registration (Public)
        post("/register") {
            val request = call.receive<RegisterRequest>()
            val response = authService.registerCustomer(request)
            call.respond(HttpStatusCode.Created, response)
        }

        // 2. User Login for all roles: CUSTOMER, STAFF, RIDER, ADMIN (Public)
        post("/login") {
            val request = call.receive<LoginRequest>()
            val response = authService.login(request)
            call.respond(HttpStatusCode.OK, response)
        }

        // Protected endpoints requiring a valid Bearer JWT token
        authenticate("auth-jwt") {

            // 3. Get Current Authenticated User Profile
            get("/me") {
                val authUser = call.requireAuthenticatedUser()
                val profile = authService.getUserProfile(authUser.userId)
                call.respond(HttpStatusCode.OK, profile)
            }

            // 4. Update Current Authenticated User Profile
            put("/profile") {
                val authUser = call.requireAuthenticatedUser()
                val request = call.receive<UpdateProfileRequest>()
                val updatedProfile = authService.updateUserProfile(authUser.userId, request)
                call.respond(HttpStatusCode.OK, updatedProfile)
            }

            // 5. Logout Acknowledgement
            post("/logout") {
                call.requireAuthenticatedUser()
                call.respond(
                    HttpStatusCode.OK,
                    MessageResponse(message = "Logged out successfully. Client should discard local JWT token.")
                )
            }
        }
    }
}
