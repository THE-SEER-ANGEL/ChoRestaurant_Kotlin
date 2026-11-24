package com.chillrestaurant.app.di

import android.content.Context
import com.chillrestaurant.app.BuildConfig
import com.chillrestaurant.app.data.api.ChillApiService
import com.chillrestaurant.app.data.local.SessionDataStore
import kotlinx.serialization.json.Json
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit

/**
 * Simple, explicit dependency container for the Chill Restaurant Android app.
 *
 * Instead of using annotation processors like Dagger/Hilt that generate hidden classes,
 * this file shows clearly how DataStore, OkHttp, Retrofit, and our API client are created.
 */
class AppContainer(context: Context) {

    val sessionDataStore: SessionDataStore = SessionDataStore(context.applicationContext)

    val json: Json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        encodeDefaults = true
    }

    /**
     * Automatically attaches `Authorization: Bearer <jwt_token>` to outgoing API requests
     * whenever the user is logged in.
     */
    private val authInterceptor = Interceptor { chain ->
        val originalRequest = chain.request()
        val token = sessionDataStore.currentToken

        val requestWithAuth = if (!token.isNullOrBlank()) {
            originalRequest.newBuilder()
                .header("Authorization", "Bearer $token")
                .build()
        } else {
            originalRequest
        }
        chain.proceed(requestWithAuth)
    }

    private val loggingInterceptor = HttpLoggingInterceptor().apply {
        level = HttpLoggingInterceptor.Level.BODY
    }

    private val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .addInterceptor(authInterceptor)
        .addInterceptor(loggingInterceptor)
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    private val retrofit: Retrofit = Retrofit.Builder()
        .baseUrl(BuildConfig.BASE_API_URL)
        .client(okHttpClient)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()

    val apiService: ChillApiService = retrofit.create(ChillApiService::class.java)
}
