package com.chillrestaurant.backend

import com.chillrestaurant.backend.config.AppConfig
import com.chillrestaurant.backend.config.DatabaseFactory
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

@Serializable
data class ErrorResponse(
    val error: String,
    val message: String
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

    // 2. JSON Serialization plugin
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

    // 3. Request Logging
    install(CallLogging)

    // 4. CORS Configuration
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

    // 5. Consistent JSON error responses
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

    // 6. Base Routes (Phase 1 Health Check)
    routing {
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
    }
}
