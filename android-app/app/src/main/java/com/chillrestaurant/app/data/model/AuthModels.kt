package com.chillrestaurant.app.data.model

import kotlinx.serialization.Serializable

/**
 * The four user roles supported by Chill Restaurant.
 */
@Serializable
enum class UserRole {
    CUSTOMER,
    STAFF,
    RIDER,
    ADMIN
}

@Serializable
enum class RiderAvailabilityStatus {
    OFFLINE,
    AVAILABLE,
    BUSY
}

@Serializable
data class RegisterRequest(
    val fullName: String,
    val email: String,
    val phone: String? = null,
    val password: String
)

@Serializable
data class LoginRequest(
    val email: String,
    val password: String
)

@Serializable
data class UpdateProfileRequest(
    val fullName: String,
    val phone: String? = null,
    val avatarUrl: String? = null,
    val dietaryPreferences: String? = null,
    val vehicleType: String? = null,
    val vehiclePlateNumber: String? = null,
    val availabilityStatus: RiderAvailabilityStatus? = null
)

@Serializable
data class UserDto(
    val id: Long,
    val email: String,
    val phone: String? = null,
    val fullName: String,
    val role: UserRole,
    val isActive: Boolean = true,
    val avatarUrl: String? = null,
    val dietaryPreferences: String? = null,
    val loyaltyPoints: Int = 0,
    val vehicleType: String? = null,
    val vehiclePlateNumber: String? = null,
    val availabilityStatus: RiderAvailabilityStatus? = null
)

@Serializable
data class AuthResponse(
    val token: String,
    val expiresInSeconds: Long,
    val user: UserDto
)

@Serializable
data class MessageResponse(
    val message: String
)

@Serializable
data class ApiErrorResponse(
    val error: String = "ERROR",
    val message: String = "An unexpected error occurred."
)
