package com.chillrestaurant.backend.models

import kotlinx.serialization.Serializable

/**
 * Request payload for `POST /api/v1/auth/register`.
 * Note: Public registration always assigns `UserRole.CUSTOMER` on the backend
 * so clients cannot self-assign privileged roles (`STAFF`, `RIDER`, `ADMIN`).
 */
@Serializable
data class RegisterRequest(
    val fullName: String,
    val email: String,
    val phone: String? = null,
    val password: String
)

/**
 * Request payload for `POST /api/v1/auth/login`.
 */
@Serializable
data class LoginRequest(
    val email: String,
    val password: String
)

/**
 * Request payload for `PUT /api/v1/auth/profile`.
 */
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

/**
 * Safe user representation returned by the API (never includes `passwordHash`).
 */
@Serializable
data class UserDto(
    val id: Long,
    val email: String,
    val phone: String? = null,
    val fullName: String,
    val role: UserRole,
    val isActive: Boolean,
    val avatarUrl: String? = null,
    val dietaryPreferences: String? = null,
    val loyaltyPoints: Int = 0,
    val vehicleType: String? = null,
    val vehiclePlateNumber: String? = null,
    val availabilityStatus: RiderAvailabilityStatus? = null
)

/**
 * Response returned after a successful login or registration.
 */
@Serializable
data class AuthResponse(
    val token: String,
    val expiresInSeconds: Long,
    val user: UserDto
)

/**
 * Simple message wrapper for actions like logout.
 */
@Serializable
data class MessageResponse(
    val message: String
)
