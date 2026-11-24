package com.chillrestaurant.app.ui.screens.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.chillrestaurant.app.data.api.ChillApiService
import com.chillrestaurant.app.data.local.SessionDataStore
import com.chillrestaurant.app.data.local.UserSession
import com.chillrestaurant.app.data.model.ApiErrorResponse
import com.chillrestaurant.app.data.model.AuthResponse
import com.chillrestaurant.app.data.model.LoginRequest
import com.chillrestaurant.app.data.model.RegisterRequest
import com.chillrestaurant.app.data.model.RiderAvailabilityStatus
import com.chillrestaurant.app.data.model.UpdateProfileRequest
import com.chillrestaurant.app.data.model.UserDto
import com.chillrestaurant.app.data.model.UserRole
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import retrofit2.HttpException

data class AuthUiState(
    val isRegisterMode: Boolean = false,
    val fullName: String = "",
    val email: String = "",
    val phone: String = "",
    val password: String = "",
    val confirmPassword: String = "",
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val successMessage: String? = null
)

/**
 * ViewModel managing authentication state (Registration, Login, Profile Updates, Logout, and Role session).
 */
class AuthViewModel(
    private val apiService: ChillApiService,
    private val sessionDataStore: SessionDataStore,
    private val json: Json
) : ViewModel() {

    val sessionState: StateFlow<UserSession> = sessionDataStore.sessionFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = UserSession()
        )

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    fun toggleAuthMode() {
        _uiState.update {
            it.copy(
                isRegisterMode = !it.isRegisterMode,
                errorMessage = null,
                successMessage = null
            )
        }
    }

    fun onFullNameChange(value: String) {
        _uiState.update { it.copy(fullName = value, errorMessage = null) }
    }

    fun onEmailChange(value: String) {
        _uiState.update { it.copy(email = value, errorMessage = null) }
    }

    fun onPhoneChange(value: String) {
        _uiState.update { it.copy(phone = value, errorMessage = null) }
    }

    fun onPasswordChange(value: String) {
        _uiState.update { it.copy(password = value, errorMessage = null) }
    }

    fun onConfirmPasswordChange(value: String) {
        _uiState.update { it.copy(confirmPassword = value, errorMessage = null) }
    }

    fun clearMessages() {
        _uiState.update { it.copy(errorMessage = null, successMessage = null) }
    }

    /**
     * Calls `POST /api/v1/auth/login` on the Ktor backend and persists the returned JWT & role.
     */
    fun submitLogin() {
        val state = _uiState.value
        val email = state.email.trim()
        val password = state.password

        if (!email.contains("@") || password.isEmpty()) {
            _uiState.update { it.copy(errorMessage = "Please enter a valid email address and password.") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, successMessage = null) }
            try {
                val response = apiService.login(LoginRequest(email = email, password = password))
                sessionDataStore.saveSession(response, isDemo = false)
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        password = "",
                        successMessage = "Welcome back, ${response.user.fullName}!"
                    )
                }
            } catch (ex: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = parseApiError(ex)
                    )
                }
            }
        }
    }

    /**
     * Calls `POST /api/v1/auth/register` on the Ktor backend and signs the new customer in.
     */
    fun submitRegistration() {
        val state = _uiState.value
        val fullName = state.fullName.trim()
        val email = state.email.trim()
        val phone = state.phone.trim().takeIf { it.isNotEmpty() }
        val password = state.password

        if (fullName.length < 2) {
            _uiState.update { it.copy(errorMessage = "Full name must be at least 2 characters.") }
            return
        }
        if (!email.contains("@") || !email.contains(".")) {
            _uiState.update { it.copy(errorMessage = "Please enter a valid email address.") }
            return
        }
        if (password.length < 6) {
            _uiState.update { it.copy(errorMessage = "Password must be at least 6 characters.") }
            return
        }
        if (password != state.confirmPassword) {
            _uiState.update { it.copy(errorMessage = "Passwords do not match.") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, successMessage = null) }
            try {
                val response = apiService.registerCustomer(
                    RegisterRequest(
                        fullName = fullName,
                        email = email,
                        phone = phone,
                        password = password
                    )
                )
                sessionDataStore.saveSession(response, isDemo = false)
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        password = "",
                        confirmPassword = "",
                        successMessage = "Account created for ${response.user.fullName}!"
                    )
                }
            } catch (ex: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = parseApiError(ex)
                    )
                }
            }
        }
    }

    /**
     * Updates the current user's profile via `PUT /api/v1/auth/profile` (or locally in demo mode).
     */
    fun updateProfile(fullName: String, phone: String, dietaryPreferences: String) {
        val currentSession = sessionState.value
        val currentUser = currentSession.user ?: return

        if (fullName.trim().length < 2) {
            _uiState.update { it.copy(errorMessage = "Full name must be at least 2 characters.") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, successMessage = null) }
            if (currentSession.isDemoSession) {
                val updated = currentUser.copy(
                    fullName = fullName.trim(),
                    phone = phone.trim().takeIf { it.isNotEmpty() },
                    dietaryPreferences = dietaryPreferences.trim().takeIf { it.isNotEmpty() }
                )
                sessionDataStore.updateSavedUser(updated)
                _uiState.update {
                    it.copy(isLoading = false, successMessage = "Profile updated locally (Demo Session).")
                }
                return@launch
            }

            try {
                val updatedUser = apiService.updateProfile(
                    UpdateProfileRequest(
                        fullName = fullName.trim(),
                        phone = phone.trim().takeIf { it.isNotEmpty() },
                        dietaryPreferences = dietaryPreferences.trim().takeIf { it.isNotEmpty() }
                    )
                )
                sessionDataStore.updateSavedUser(updatedUser)
                _uiState.update {
                    it.copy(isLoading = false, successMessage = "Profile updated successfully!")
                }
            } catch (ex: Exception) {
                _uiState.update {
                    it.copy(isLoading = false, errorMessage = parseApiError(ex))
                }
            }
        }
    }

    /**
     * Logs the user out, calling `POST /api/v1/auth/logout` when connected and clearing DataStore.
     */
    fun logout() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, successMessage = null) }
            try {
                if (!sessionState.value.isDemoSession) {
                    runCatching { apiService.logout() }
                }
            } finally {
                sessionDataStore.clearSession()
                _uiState.update {
                    AuthUiState(successMessage = "You have been logged out.")
                }
            }
        }
    }

    /**
     * Learner/Testing Helper: Signs in with a local demo role session (`CUSTOMER`, `STAFF`, `RIDER`, `ADMIN`)
     * so you can inspect role-specific UI portals on Android even before PostgreSQL is running.
     */
    fun signInWithDemoRole(role: UserRole) {
        viewModelScope.launch {
            val demoUser = when (role) {
                UserRole.CUSTOMER -> UserDto(
                    id = 101L,
                    email = "customer@chillrestaurant.com",
                    phone = "+234 803 111 2233",
                    fullName = "Ada Okafor",
                    role = UserRole.CUSTOMER,
                    dietaryPreferences = "Medium Spice, Extra Plantain",
                    loyaltyPoints = 240
                )
                UserRole.STAFF -> UserDto(
                    id = 202L,
                    email = "kitchen.staff@chillrestaurant.com",
                    phone = "+234 803 222 3344",
                    fullName = "Chef Tunde Bakare",
                    role = UserRole.STAFF
                )
                UserRole.RIDER -> UserDto(
                    id = 303L,
                    email = "rider@chillrestaurant.com",
                    phone = "+234 803 444 5566",
                    fullName = "Musa Ibrahim",
                    role = UserRole.RIDER,
                    vehicleType = "MOTORBIKE",
                    vehiclePlateNumber = "LAG-482-CR",
                    availabilityStatus = RiderAvailabilityStatus.AVAILABLE
                )
                UserRole.ADMIN -> UserDto(
                    id = 404L,
                    email = "admin@chillrestaurant.com",
                    phone = "+234 803 999 0000",
                    fullName = "Emmanuel (Restaurant Admin)",
                    role = UserRole.ADMIN
                )
            }

            sessionDataStore.saveSession(
                authResponse = AuthResponse(
                    token = "demo-jwt-token-${role.name.lowercase()}",
                    expiresInSeconds = 86400L,
                    user = demoUser
                ),
                isDemo = true
            )
            _uiState.update {
                it.copy(
                    errorMessage = null,
                    successMessage = "Signed in as ${demoUser.fullName} (${role.name})"
                )
            }
        }
    }

    private fun parseApiError(ex: Exception): String {
        if (ex is HttpException) {
            val errorBody = ex.response()?.errorBody()?.string()
            if (!errorBody.isNullOrBlank()) {
                val parsed = runCatching {
                    json.decodeFromString<ApiErrorResponse>(errorBody)
                }.getOrNull()
                if (parsed != null && parsed.message.isNotBlank()) {
                    return parsed.message
                }
            }
            return "Server returned HTTP ${ex.code()}."
        }
        return "Could not reach the Chill Restaurant Ktor server (${ex.localizedMessage ?: "Network Error"}). " +
            "Make sure the backend is running, or use Quick Role Preview below to test the UI."
    }

    companion object {
        fun provideFactory(
            apiService: ChillApiService,
            sessionDataStore: SessionDataStore,
            json: Json
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return AuthViewModel(apiService, sessionDataStore, json) as T
            }
        }
    }
}
