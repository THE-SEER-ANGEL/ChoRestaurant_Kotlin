package com.chillrestaurant.backend.models

import kotlinx.serialization.Serializable

/**
 * Standard JSON error structure returned by the Chill Restaurant Ktor Backend.
 */
@Serializable
data class ErrorResponse(
    val error: String,
    val message: String
)
