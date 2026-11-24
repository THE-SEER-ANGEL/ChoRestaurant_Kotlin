package com.chillrestaurant.app.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.chillrestaurant.app.data.model.AuthResponse
import com.chillrestaurant.app.data.model.UserDto
import com.chillrestaurant.app.data.model.UserRole
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

private val Context.dataStore by preferencesDataStore(name = "chill_restaurant_session")

/**
 * Represents the currently persisted authentication session on the Android device.
 */
data class UserSession(
    val isLoggedIn: Boolean = false,
    val token: String? = null,
    val user: UserDto? = null,
    val isDemoSession: Boolean = false
)

/**
 * Persists the logged-in user's JWT token and role using Jetpack DataStore.
 *
 * Also keeps an in-memory `currentToken` reference so our OkHttp `AuthInterceptor`
 * can attach the `Authorization: Bearer <token>` header without blocking threads.
 */
class SessionDataStore(private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    var currentToken: String? = null
        private set

    private object Keys {
        val TOKEN = stringPreferencesKey("jwt_token")
        val USER_ID = longPreferencesKey("user_id")
        val EMAIL = stringPreferencesKey("user_email")
        val PHONE = stringPreferencesKey("user_phone")
        val FULL_NAME = stringPreferencesKey("user_full_name")
        val ROLE = stringPreferencesKey("user_role")
        val DIETARY_PREFS = stringPreferencesKey("dietary_preferences")
        val LOYALTY_POINTS = intPreferencesKey("loyalty_points")
        val VEHICLE_TYPE = stringPreferencesKey("vehicle_type")
        val VEHICLE_PLATE = stringPreferencesKey("vehicle_plate")
        val IS_DEMO = booleanPreferencesKey("is_demo_session")
    }

    val sessionFlow: Flow<UserSession> = context.dataStore.data.map { prefs ->
        val token = prefs[Keys.TOKEN]
        val userId = prefs[Keys.USER_ID]
        val email = prefs[Keys.EMAIL]
        val fullName = prefs[Keys.FULL_NAME]
        val roleStr = prefs[Keys.ROLE]

        if (!token.isNullOrBlank() && userId != null && !email.isNullOrBlank() && !fullName.isNullOrBlank()) {
            val role = roleStr?.let {
                runCatching { UserRole.valueOf(it) }.getOrNull()
            } ?: UserRole.CUSTOMER

            UserSession(
                isLoggedIn = true,
                token = token,
                isDemoSession = prefs[Keys.IS_DEMO] ?: false,
                user = UserDto(
                    id = userId,
                    email = email,
                    phone = prefs[Keys.PHONE],
                    fullName = fullName,
                    role = role,
                    dietaryPreferences = prefs[Keys.DIETARY_PREFS],
                    loyaltyPoints = prefs[Keys.LOYALTY_POINTS] ?: 0,
                    vehicleType = prefs[Keys.VEHICLE_TYPE],
                    vehiclePlateNumber = prefs[Keys.VEHICLE_PLATE]
                )
            )
        } else {
            UserSession(isLoggedIn = false)
        }
    }

    init {
        scope.launch {
            sessionFlow.collectLatest { session ->
                currentToken = session.token
            }
        }
    }

    suspend fun saveSession(authResponse: AuthResponse, isDemo: Boolean = false) {
        currentToken = authResponse.token
        saveUserAndToken(authResponse.token, authResponse.user, isDemo)
    }

    suspend fun updateSavedUser(user: UserDto) {
        context.dataStore.edit { prefs ->
            prefs[Keys.FULL_NAME] = user.fullName
            if (user.phone != null) prefs[Keys.PHONE] = user.phone else prefs.remove(Keys.PHONE)
            if (user.dietaryPreferences != null) {
                prefs[Keys.DIETARY_PREFS] = user.dietaryPreferences
            }
            prefs[Keys.LOYALTY_POINTS] = user.loyaltyPoints
            if (user.vehicleType != null) prefs[Keys.VEHICLE_TYPE] = user.vehicleType
            if (user.vehiclePlateNumber != null) prefs[Keys.VEHICLE_PLATE] = user.vehiclePlateNumber
        }
    }

    private suspend fun saveUserAndToken(token: String, user: UserDto, isDemo: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.TOKEN] = token
            prefs[Keys.USER_ID] = user.id
            prefs[Keys.EMAIL] = user.email
            if (user.phone != null) prefs[Keys.PHONE] = user.phone else prefs.remove(Keys.PHONE)
            prefs[Keys.FULL_NAME] = user.fullName
            prefs[Keys.ROLE] = user.role.name
            if (user.dietaryPreferences != null) {
                prefs[Keys.DIETARY_PREFS] = user.dietaryPreferences
            } else {
                prefs.remove(Keys.DIETARY_PREFS)
            }
            prefs[Keys.LOYALTY_POINTS] = user.loyaltyPoints
            if (user.vehicleType != null) prefs[Keys.VEHICLE_TYPE] = user.vehicleType else prefs.remove(Keys.VEHICLE_TYPE)
            if (user.vehiclePlateNumber != null) prefs[Keys.VEHICLE_PLATE] = user.vehiclePlateNumber else prefs.remove(Keys.VEHICLE_PLATE)
            prefs[Keys.IS_DEMO] = isDemo
        }
    }

    suspend fun clearSession() {
        currentToken = null
        context.dataStore.edit { it.clear() }
    }
}
