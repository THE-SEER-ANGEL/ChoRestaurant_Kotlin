package com.chillrestaurant.app.data.api

import com.chillrestaurant.app.data.model.AuthResponse
import com.chillrestaurant.app.data.model.CategoryDto
import com.chillrestaurant.app.data.model.FoodItemDto
import com.chillrestaurant.app.data.model.LoginRequest
import com.chillrestaurant.app.data.model.MenuHomeFeedDto
import com.chillrestaurant.app.data.model.MessageResponse
import com.chillrestaurant.app.data.model.RegisterRequest
import com.chillrestaurant.app.data.model.UpdateAvailabilityRequest
import com.chillrestaurant.app.data.model.UpdateProfileRequest
import com.chillrestaurant.app.data.model.UserDto
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * Retrofit REST API interface for communicating with the Ktor Backend.
 * Base URL defaults to `http://10.0.2.2:8080/api/` in `BuildConfig.BASE_API_URL`.
 */
interface ChillApiService {

    // --- Phase 4: Authentication & Profile ---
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

    // --- Phase 5: Menu Categories, Food Listings, Search, and Details ---
    @GET("v1/menu/home")
    suspend fun getMenuHomeFeed(): MenuHomeFeedDto

    @GET("v1/menu/categories")
    suspend fun getCategories(): List<CategoryDto>

    @GET("v1/menu/items")
    suspend fun getMenuItems(
        @Query("categoryId") categoryId: Long? = null,
        @Query("categorySlug") categorySlug: String? = null,
        @Query("search") search: String? = null,
        @Query("availableOnly") availableOnly: Boolean? = null,
        @Query("featuredOnly") featuredOnly: Boolean? = null,
        @Query("maxPrice") maxPrice: Double? = null,
        @Query("maxPrepMinutes") maxPrepMinutes: Int? = null
    ): List<FoodItemDto>

    @GET("v1/menu/items/{id}")
    suspend fun getMenuItemById(@Path("id") id: Long): FoodItemDto

    @PATCH("v1/menu/items/{id}/availability")
    suspend fun updateFoodAvailability(
        @Path("id") id: Long,
        @Body request: UpdateAvailabilityRequest
    ): FoodItemDto
}
