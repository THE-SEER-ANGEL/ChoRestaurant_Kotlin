package com.chillrestaurant.app.data.api

import com.chillrestaurant.app.data.model.AuthResponse
import com.chillrestaurant.app.data.model.LoginRequest
import com.chillrestaurant.app.data.model.MessageResponse
import com.chillrestaurant.app.data.model.RegisterRequest
import com.chillrestaurant.app.data.model.UpdateProfileRequest
import com.chillrestaurant.app.data.model.UserDto
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT

/**
 * Retrofit REST API interface for communicating with the Ktor Backend.
 * Base URL defaults to `http://10.0.2.2:8080/api/` in `BuildConfig.BASE_API_URL`.
 */
interface ChillApiService {

    @POST("v1/auth/register")
    suspend fun registerCustomer(@Body request: RegisterRequest): AuthResponse

    @POST("v1/auth/login")
    suspend fun login(@Body request: LoginRequest): AuthResponse

    @GET("v1/auth/me")
    suspend fun getCurrentUser(): UserDto

    @PUT("v1/auth/profile")
    suspend fun updateProfile(@Body request: UpdateProfileRequest): UserDto

    @POST("v1/auth/logout")
    suspend fun logout(): MessageResponse
}
