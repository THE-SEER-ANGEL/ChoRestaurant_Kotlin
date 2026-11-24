package com.chillrestaurant.app.ui.screens.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.DeliveryDining
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.chillrestaurant.app.data.local.UserSession
import com.chillrestaurant.app.data.model.UserDto
import com.chillrestaurant.app.data.model.UserRole
import com.chillrestaurant.app.ui.components.ChillPrimaryButton
import com.chillrestaurant.app.ui.components.ChillSecondaryButton
import com.chillrestaurant.app.ui.components.ChillTextField
import com.chillrestaurant.app.ui.theme.ChillSpacing

/**
 * Top-level Auth & Account host screen.
 * - When logged out: displays the Login or Registration form (plus 1-tap Demo Role switcher for testing).
 * - When logged in: displays the Role-Aware Profile, editable user preferences, and Role Portal cards.
 */
@Composable
fun AccountPortalScreen(
    session: UserSession,
    uiState: AuthUiState,
    onFullNameChange: (String) -> Unit,
    onEmailChange: (String) -> Unit,
    onPhoneChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onConfirmPasswordChange: (String) -> Unit,
    onToggleAuthMode: () -> Unit,
    onSubmitLogin: () -> Unit,
    onSubmitRegistration: () -> Unit,
    onDemoRoleLogin: (UserRole) -> Unit,
    onUpdateProfile: (String, String, String) -> Unit,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (session.isLoggedIn && session.user != null) {
        AuthenticatedProfileScreen(
            user = session.user,
            isDemoSession = session.isDemoSession,
            uiState = uiState,
            onUpdateProfile = onUpdateProfile,
            onSwitchDemoRole = onDemoRoleLogin,
            onLogout = onLogout,
            modifier = modifier
        )
    } else {
        AuthFormScreen(
            uiState = uiState,
            onFullNameChange = onFullNameChange,
            onEmailChange = onEmailChange,
            onPhoneChange = onPhoneChange,
            onPasswordChange = onPasswordChange,
            onConfirmPasswordChange = onConfirmPasswordChange,
            onToggleAuthMode = onToggleAuthMode,
            onSubmitLogin = onSubmitLogin,
            onSubmitRegistration = onSubmitRegistration,
            onDemoRoleLogin = onDemoRoleLogin,
            modifier = modifier
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AuthFormScreen(
    uiState: AuthUiState,
    onFullNameChange: (String) -> Unit,
    onEmailChange: (String) -> Unit,
    onPhoneChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onConfirmPasswordChange: (String) -> Unit,
    onToggleAuthMode: () -> Unit,
    onSubmitLogin: () -> Unit,
    onSubmitRegistration: () -> Unit,
    onDemoRoleLogin: (UserRole) -> Unit,
    modifier: Modifier = Modifier
) {
    var passwordVisible by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = ChillSpacing.screenHorizontal, vertical = ChillSpacing.lg)
    ) {
        // Brand Badge
        Surface(
            color = MaterialTheme.colorScheme.primaryContainer,
            shape = RoundedCornerShape(50)
        ) {
            Text(
                text = "CHILL RESTAURANT ACCOUNT",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = if (uiState.isRegisterMode) "Create your customer account" else "Welcome back to Chill",
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onBackground
        )

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = if (uiState.isRegisterMode) {
                "Sign up to order flame-grilled meals, save delivery addresses, and earn loyalty rewards."
            } else {
                "Sign in with your Customer, Staff, Rider, or Admin credentials."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(20.dp))

        // Error or Success Banner
        if (!uiState.errorMessage.isNullOrBlank()) {
            Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = uiState.errorMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(14.dp)
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
        }

        // Form Card
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (uiState.isRegisterMode) {
                    ChillTextField(
                        value = uiState.fullName,
                        onValueChange = onFullNameChange,
                        label = "Full Name",
                        placeholder = "Ada Okafor",
                        leadingIcon = Icons.Default.Person
                    )
                }

                ChillTextField(
                    value = uiState.email,
                    onValueChange = onEmailChange,
                    label = "Email Address",
                    placeholder = "ada@example.com",
                    leadingIcon = Icons.Default.Email,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email)
                )

                if (uiState.isRegisterMode) {
                    ChillTextField(
                        value = uiState.phone,
                        onValueChange = onPhoneChange,
                        label = "Phone Number (Optional)",
                        placeholder = "+234 803 123 4567",
                        leadingIcon = Icons.Default.Phone,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
                    )
                }

                val passwordTransformation = if (passwordVisible) {
                    VisualTransformation.None
                } else {
                    PasswordVisualTransformation()
                }

                ChillTextField(
                    value = uiState.password,
                    onValueChange = onPasswordChange,
                    label = "Password",
                    placeholder = "At least 6 characters",
                    leadingIcon = Icons.Default.Lock,
                    visualTransformation = passwordTransformation,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    trailingIcon = {
                        IconButton(onClick = { passwordVisible = !passwordVisible }) {
                            Icon(
                                imageVector = if (passwordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = "Toggle password visibility"
                            )
                        }
                    }
                )

                if (uiState.isRegisterMode) {
                    ChillTextField(
                        value = uiState.confirmPassword,
                        onValueChange = onConfirmPasswordChange,
                        label = "Confirm Password",
                        leadingIcon = Icons.Default.Lock,
                        visualTransformation = passwordTransformation,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                ChillPrimaryButton(
                    text = if (uiState.isRegisterMode) "Create Customer Account" else "Sign In",
                    onClick = if (uiState.isRegisterMode) onSubmitRegistration else onSubmitLogin,
                    isLoading = uiState.isLoading
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (uiState.isRegisterMode) "Already have an account?" else "New to Chill Restaurant?",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    TextButton(onClick = onToggleAuthMode) {
                        Text(
                            text = if (uiState.isRegisterMode) "Sign In" else "Create Account",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
        Spacer(modifier = Modifier.height(16.dp))

        // Quick Role Preview Card for Learning & Offline Testing
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Quick Role Preview (Offline / Learning Mode)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Tap any role below to preview how the app adapts to Customer, Staff, Rider, and Admin sessions in Jetpack DataStore:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(10.dp))

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    UserRole.entries.forEach { role ->
                        AssistChip(
                            onClick = { onDemoRoleLogin(role) },
                            label = {
                                Text(
                                    text = role.name,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            },
                            colors = AssistChipDefaults.assistChipColors(
                                containerColor = MaterialTheme.colorScheme.surface,
                                labelColor = MaterialTheme.colorScheme.primary
                            )
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AuthenticatedProfileScreen(
    user: UserDto,
    isDemoSession: Boolean,
    uiState: AuthUiState,
    onUpdateProfile: (String, String, String) -> Unit,
    onSwitchDemoRole: (UserRole) -> Unit,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier
) {
    var fullName by remember(user.fullName) { mutableStateOf(user.fullName) }
    var phone by remember(user.phone) { mutableStateOf(user.phone.orEmpty()) }
    var dietaryPrefs by remember(user.dietaryPreferences) { mutableStateOf(user.dietaryPreferences.orEmpty()) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = ChillSpacing.screenHorizontal, vertical = ChillSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. User Header Card with Role Badge
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = user.fullName.take(1).uppercase(),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                Spacer(modifier = Modifier.width(16.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.primary,
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = user.role.name,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimary,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                            )
                        }
                        if (isDemoSession) {
                            Surface(
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                shape = RoundedCornerShape(50)
                            ) {
                                Text(
                                    text = "DEMO SESSION",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = user.fullName,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = user.email,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // 2. Role-Specific Workspace Card (Demonstrates Role Handling for CUSTOMER / STAFF / RIDER / ADMIN)
        RolePortalHighlightCard(user = user)

        // 3. Feedback Message Banner
        if (!uiState.successMessage.isNullOrBlank()) {
            Surface(
                color = MaterialTheme.colorScheme.tertiaryContainer,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = uiState.successMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(14.dp)
                )
            }
        }

        // 4. Edit Profile Card
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Profile Information",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )

                ChillTextField(
                    value = fullName,
                    onValueChange = { fullName = it },
                    label = "Full Name",
                    leadingIcon = Icons.Default.Person
                )

                ChillTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = "Phone Number",
                    leadingIcon = Icons.Default.Phone
                )

                if (user.role == UserRole.CUSTOMER) {
                    ChillTextField(
                        value = dietaryPrefs,
                        onValueChange = { dietaryPrefs = it },
                        label = "Dietary & Spice Preferences",
                        placeholder = "e.g., Medium spice, no peanuts"
                    )
                }

                ChillPrimaryButton(
                    text = "Save Profile Changes",
                    onClick = { onUpdateProfile(fullName, phone, dietaryPrefs) },
                    isLoading = uiState.isLoading
                )
            }
        }

        // 5. Role Switcher (when in Demo mode) & Logout
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Switch Active Role (Preview)",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    UserRole.entries.forEach { role ->
                        AssistChip(
                            onClick = { onSwitchDemoRole(role) },
                            label = {
                                Text(
                                    text = role.name,
                                    fontWeight = if (user.role == role) FontWeight.ExtraBold else FontWeight.Medium
                                )
                            }
                        )
                    }
                }
            }
        }

        ChillSecondaryButton(
            text = "Log Out",
            onClick = onLogout,
            leadingIcon = Icons.Default.Logout
        )
    }
}

@Composable
private fun RolePortalHighlightCard(user: UserDto) {
    val (icon, title, description) = when (user.role) {
        UserRole.CUSTOMER -> Triple(
            Icons.Default.VerifiedUser,
            "Customer Rewards & Ordering Active",
            "Loyalty Points: ${user.loyaltyPoints} pts • You can browse the menu, save delivery addresses, apply promo codes, and track deliveries."
        )
        UserRole.STAFF -> Triple(
            Icons.Default.Restaurant,
            "Restaurant Staff Kitchen Portal Authorized",
            "Your JWT role grants access to incoming kitchen orders, order acceptance/rejection, preparation status updates (CONFIRMED → PREPARING → READY), and food availability toggles."
        )
        UserRole.RIDER -> Triple(
            Icons.Default.DeliveryDining,
            "Delivery Rider Portal Authorized",
            "Vehicle: ${user.vehicleType ?: "MOTORBIKE"} (${user.vehiclePlateNumber ?: "Unassigned"}) • Status: ${user.availabilityStatus ?: "OFFLINE"} • Ready for assigned deliveries and privacy-safe active route sharing."
        )
        UserRole.ADMIN -> Triple(
            Icons.Default.AdminPanelSettings,
            "Administrator Console Authorized",
            "Full backend-verified permissions to manage users, categories, food items, prices, campaigns, promo codes, deliveries, reviews, and sales reports."
        )
    }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(18.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(28.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }
    }
}
