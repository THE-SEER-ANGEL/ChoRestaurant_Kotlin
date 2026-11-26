package com.chillrestaurant.backend

import com.chillrestaurant.backend.config.AppConfig
import com.chillrestaurant.backend.config.DatabaseFactory
import com.chillrestaurant.backend.models.ErrorResponse
import com.chillrestaurant.backend.plugins.ConflictException
import com.chillrestaurant.backend.plugins.ForbiddenException
import com.chillrestaurant.backend.plugins.JwtManager
import com.chillrestaurant.backend.plugins.NotFoundException
import com.chillrestaurant.backend.plugins.UnauthorizedException
import com.chillrestaurant.backend.plugins.configureSecurity
import com.chillrestaurant.backend.routes.authRoutes
import com.chillrestaurant.backend.routes.cartRoutes
import com.chillrestaurant.backend.routes.checkoutRoutes
import com.chillrestaurant.backend.routes.menuRoutes
import com.chillrestaurant.backend.routes.paymentRoutes
import com.chillrestaurant.backend.routes.webConsoleRoute
import com.chillrestaurant.backend.services.AddressService
import com.chillrestaurant.backend.services.AuthService
import com.chillrestaurant.backend.services.CartService
import com.chillrestaurant.backend.services.CheckoutService
import com.chillrestaurant.backend.services.MenuService
import com.chillrestaurant.backend.services.PaymentService
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import io.ktor.server.application.*
import io.ktor.server.engine.*
import io.ktor.server.netty.*
import io.ktor.server.plugins.calllogging.*
import io.ktor.server.plugins.contentnegotiation.*
import io.ktor.server.plugins.cors.routing.*
import io.ktor.server.plugins.statuspages.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class HealthResponse(
    val service: String,
    val status: String,
    val environment: String,
    val databaseConnected: Boolean,
    val databaseStatus: String
)

fun main() {
    val config = AppConfig.load()
    embeddedServer(
        factory = Netty,
        port = config.serverPort,
        host = config.serverHost,
        module = { module(config) }
    ).start(wait = true)
}

fun Application.module(config: AppConfig = AppConfig.load()) {
    // 1. Initialize PostgreSQL connection pool (graceful if Postgres isn't running yet)
    DatabaseFactory.init(config)

    // 2. Initialize JWT Manager & Services
    val jwtManager = JwtManager(config)
    val authService = AuthService(jwtManager)
    val menuService = MenuService()
    val cartService = CartService()
    val addressService = AddressService()
    val checkoutService = CheckoutService()
    val paymentService = PaymentService(config)

    // 3. Configure JWT Authentication Plugin
    configureSecurity(jwtManager)

    // 4. JSON Serialization plugin
    install(ContentNegotiation) {
        json(
            Json {
                prettyPrint = true
                isLenient = false
                ignoreUnknownKeys = true
                encodeDefaults = true
            }
        )
    }

    // 5. Request Logging
    install(CallLogging)

    // 6. CORS Configuration
    install(CORS) {
        anyHost()
        allowHeader(HttpHeaders.ContentType)
        allowHeader(HttpHeaders.Authorization)
        allowMethod(HttpMethod.Get)
        allowMethod(HttpMethod.Post)
        allowMethod(HttpMethod.Put)
        allowMethod(HttpMethod.Patch)
        allowMethod(HttpMethod.Delete)
    }

    // 7. Consistent JSON error responses across all endpoints
    install(StatusPages) {
        exception<IllegalArgumentException> { call, cause ->
            call.respond(
                HttpStatusCode.BadRequest,
                ErrorResponse(
                    error = "BAD_REQUEST",
                    message = cause.message ?: "Invalid request parameters."
                )
            )
        }
        exception<UnauthorizedException> { call, cause ->
            call.respond(
                HttpStatusCode.Unauthorized,
                ErrorResponse(
                    error = "UNAUTHORIZED",
                    message = cause.message ?: "Authentication required."
                )
            )
        }
        exception<ForbiddenException> { call, cause ->
            call.respond(
                HttpStatusCode.Forbidden,
                ErrorResponse(
                    error = "FORBIDDEN",
                    message = cause.message ?: "Access denied."
                )
            )
        }
        exception<NotFoundException> { call, cause ->
            call.respond(
                HttpStatusCode.NotFound,
                ErrorResponse(
                    error = "NOT_FOUND",
                    message = cause.message ?: "Requested resource was not found."
                )
            )
        }
        exception<ConflictException> { call, cause ->
            call.respond(
                HttpStatusCode.Conflict,
                ErrorResponse(
                    error = "CONFLICT",
                    message = cause.message ?: "Resource conflict."
                )
            )
        }
        exception<IllegalStateException> { call, cause ->
            call.respond(
                HttpStatusCode.ServiceUnavailable,
                ErrorResponse(
                    error = "SERVICE_UNAVAILABLE",
                    message = cause.message ?: "Service dependency is currently unavailable."
                )
            )
        }
        exception<Throwable> { call, cause ->
            call.application.environment.log.error("Unhandled server error", cause)
            call.respond(
                HttpStatusCode.InternalServerError,
                ErrorResponse(
                    error = "INTERNAL_SERVER_ERROR",
                    message = "An unexpected server error occurred."
                )
            )
        }
    }

    // 8. Register API Routes
    routing {
        // Live Interactive Web Console served directly by Ktor at http://localhost:8080/
        webConsoleRoute()

        get("/api/health") {
            call.respond(
                HttpStatusCode.OK,
                HealthResponse(
                    service = "Chill Restaurant Backend API",
                    status = "UP",
                    environment = config.appEnv,
                    databaseConnected = DatabaseFactory.isConnected,
                    databaseStatus = DatabaseFactory.statusMessage
                )
            )
        }

        // Phase 4: Authentication & Profile Endpoints
        authRoutes(authService)

        // Phase 5: Menu Categories, Food Listings, Search, Details, and Staff Availability Toggle
        menuRoutes(menuService)

        // Phase 6: Shopping Cart & Server-Side Pricing Calculations
        cartRoutes(cartService)

        // Phase 7: Delivery Addresses & Checkout Order Creation
        checkoutRoutes(addressService, checkoutService)

        // Phase 8: Paystack Payment Initialization, Backend Verification, and Payment Records
        paymentRoutes(paymentService)
    }
}
