package com.chillrestaurant.backend.plugins

import com.auth0.jwt.JWT
import com.auth0.jwt.JWTVerifier
import com.auth0.jwt.algorithms.Algorithm
import com.chillrestaurant.backend.config.AppConfig
import com.chillrestaurant.backend.models.ErrorResponse
import com.chillrestaurant.backend.models.UserDto
import com.chillrestaurant.backend.models.UserRole
import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.auth.*
import io.ktor.server.auth.jwt.*
import io.ktor.server.response.*
import java.util.Date

/**
 * Domain exceptions mapped to proper HTTP status codes in `Application.kt`.
 */
class UnauthorizedException(message: String = "Authentication required.") : RuntimeException(message)
class ForbiddenException(message: String = "You do not have permission to perform this action.") : RuntimeException(message)
class ConflictException(message: String) : RuntimeException(message)
class NotFoundException(message: String) : RuntimeException(message)

/**
 * Represents the verified user identity extracted from a valid JWT token.
 */
data class AuthenticatedUser(
    val userId: Long,
    val email: String,
    val role: UserRole
)

/**
 * Handles JWT token creation and verification using HMAC256.
 */
class JwtManager(private val config: AppConfig) {
    private val algorithm = Algorithm.HMAC256(config.jwtSecret)

    val realm: String = config.jwtRealm
    val expirationSeconds: Long = config.jwtExpirationHours * 3600L

    val verifier: JWTVerifier = JWT
        .require(algorithm)
        .withIssuer(config.jwtIssuer)
        .withAudience(config.jwtAudience)
        .build()

    fun generateToken(user: UserDto): String {
        val nowMillis = System.currentTimeMillis()
        val expiresAt = Date(nowMillis + expirationSeconds * 1000L)

        return JWT.create()
            .withIssuer(config.jwtIssuer)
            .withAudience(config.jwtAudience)
            .withSubject(user.id.toString())
            .withClaim("userId", user.id)
            .withClaim("email", user.email)
            .withClaim("role", user.role.name)
            .withIssuedAt(Date(nowMillis))
            .withExpiresAt(expiresAt)
            .sign(algorithm)
    }
}

/**
 * Installs Ktor's JWT Authentication plugin under the name `"auth-jwt"`.
 */
fun Application.configureSecurity(jwtManager: JwtManager) {
    install(Authentication) {
        jwt("auth-jwt") {
            realm = jwtManager.realm
            verifier(jwtManager.verifier)

            validate { credential ->
                val userId = credential.payload.getClaim("userId").asLong()
                val email = credential.payload.getClaim("email").asString()
                val roleString = credential.payload.getClaim("role").asString()

                val validRole = roleString?.let {
                    runCatching { UserRole.valueOf(it) }.getOrNull()
                }

                if (userId != null && !email.isNullOrBlank() && validRole != null) {
                    JWTPrincipal(credential.payload)
                } else {
                    null
                }
            }

            challenge { _, _ ->
                call.respond(
                    HttpStatusCode.Unauthorized,
                    ErrorResponse(
                        error = "UNAUTHORIZED",
                        message = "Invalid or expired authentication token. Please log in again."
                    )
                )
            }
        }
    }
}

/**
 * Extracts the authenticated user from a protected route call.
 */
fun ApplicationCall.requireAuthenticatedUser(): AuthenticatedUser {
    val principal = principal<JWTPrincipal>()
        ?: throw UnauthorizedException("Missing or invalid JWT token.")

    val userId = principal.payload.getClaim("userId").asLong()
        ?: throw UnauthorizedException("Token is missing userId claim.")
    val email = principal.payload.getClaim("email").asString()
        ?: throw UnauthorizedException("Token is missing email claim.")
    val roleStr = principal.payload.getClaim("role").asString()
        ?: throw UnauthorizedException("Token is missing role claim.")

    val role = runCatching { UserRole.valueOf(roleStr) }.getOrElse {
        throw UnauthorizedException("Token contains an unrecognized user role.")
    }

    return AuthenticatedUser(userId = userId, email = email, role = role)
}

/**
 * Verifies that the authenticated user has one of the required roles.
 * Always enforced on the backend so the mobile app is never trusted for security.
 */
fun ApplicationCall.requireRole(vararg allowedRoles: UserRole): AuthenticatedUser {
    val user = requireAuthenticatedUser()
    if (user.role !in allowedRoles) {
        throw ForbiddenException(
            "Access denied. Required role: ${allowedRoles.joinToString(" or ")}, but your role is ${user.role}."
        )
    }
    return user
}
