package com.chillrestaurant.backend.services

import at.favre.lib.crypto.bcrypt.BCrypt
import com.chillrestaurant.backend.config.DatabaseFactory
import com.chillrestaurant.backend.config.DatabaseFactory.dbQuery
import com.chillrestaurant.backend.database.CartsTable
import com.chillrestaurant.backend.database.CustomerProfilesTable
import com.chillrestaurant.backend.database.RiderProfilesTable
import com.chillrestaurant.backend.database.UsersTable
import com.chillrestaurant.backend.models.AuthResponse
import com.chillrestaurant.backend.models.LoginRequest
import com.chillrestaurant.backend.models.RegisterRequest
import com.chillrestaurant.backend.models.RiderAvailabilityStatus
import com.chillrestaurant.backend.models.UpdateProfileRequest
import com.chillrestaurant.backend.models.UserDto
import com.chillrestaurant.backend.models.UserRole
import com.chillrestaurant.backend.plugins.ConflictException
import com.chillrestaurant.backend.plugins.ForbiddenException
import com.chillrestaurant.backend.plugins.JwtManager
import com.chillrestaurant.backend.plugins.NotFoundException
import com.chillrestaurant.backend.plugins.UnauthorizedException
import org.jetbrains.exposed.sql.ResultRow
import org.jetbrains.exposed.sql.SqlExpressionBuilder.eq
import org.jetbrains.exposed.sql.and
import org.jetbrains.exposed.sql.insert
import org.jetbrains.exposed.sql.lowerCase
import org.jetbrains.exposed.sql.or
import org.jetbrains.exposed.sql.selectAll
import org.jetbrains.exposed.sql.update
import java.time.OffsetDateTime

/**
 * Handles user registration, login, BCrypt password hashing, and role profile loading.
 */
class AuthService(private val jwtManager: JwtManager) {

    /**
     * Registers a new customer account.
     * Creates rows in `users`, `customer_profiles`, and `carts` inside a single SQL transaction.
     */
    suspend fun registerCustomer(request: RegisterRequest): AuthResponse {
        val cleanName = request.fullName.trim()
        val cleanEmail = request.email.trim().lowercase()
        val cleanPhone = request.phone?.trim()?.takeIf { it.isNotEmpty() }

        require(cleanName.length >= 2) { "Full name must be at least 2 characters." }
        require(cleanEmail.contains("@") && cleanEmail.contains(".")) { "Please enter a valid email address." }
        require(request.password.length >= 6) { "Password must be at least 6 characters long." }

        ensureDatabaseConnected()

        val userDto = dbQuery {
            // 1. Check if email or phone is already registered
            val existingUser = UsersTable
                .selectAll()
                .where {
                    val emailMatch = UsersTable.email.lowerCase() eq cleanEmail
                    if (cleanPhone != null) {
                        emailMatch or (UsersTable.phone eq cleanPhone)
                    } else {
                        emailMatch
                    }
                }
                .firstOrNull()

            if (existingUser != null) {
                throw ConflictException("An account with this email or phone number already exists.")
            }

            // 2. Hash password with BCrypt (cost factor 12)
            val passwordHash = hashPassword(request.password)

            // 3. Insert into users with role = CUSTOMER
            val insertStatement = UsersTable.insert { row ->
                row[email] = cleanEmail
                row[phone] = cleanPhone
                row[UsersTable.passwordHash] = passwordHash
                row[fullName] = cleanName
                row[role] = UserRole.CUSTOMER.name
                row[isActive] = true
            }
            val newUserId = insertStatement[UsersTable.id]

            // 4. Create the 1-to-1 CustomerProfile record
            CustomerProfilesTable.insert { row ->
                row[userId] = newUserId
                row[loyaltyPoints] = 0
            }

            // 5. Create an active shopping cart for the customer
            CartsTable.insert { row ->
                row[userId] = newUserId
            }

            loadUserDtoInTransaction(newUserId)
                ?: error("Failed to load newly created user account.")
        }

        val token = jwtManager.generateToken(userDto)
        return AuthResponse(
            token = token,
            expiresInSeconds = jwtManager.expirationSeconds,
            user = userDto
        )
    }

    /**
     * Authenticates a user (Customer, Staff, Rider, or Admin) by email and password.
     */
    suspend fun login(request: LoginRequest): AuthResponse {
        val cleanEmail = request.email.trim().lowercase()
        require(cleanEmail.isNotEmpty() && request.password.isNotEmpty()) {
            "Email and password are required."
        }

        ensureDatabaseConnected()

        val userDto = dbQuery {
            val userRow = UsersTable
                .selectAll()
                .where { UsersTable.email.lowerCase() eq cleanEmail }
                .firstOrNull()
                ?: throw UnauthorizedException("Invalid email or password.")

            if (!userRow[UsersTable.isActive]) {
                throw ForbiddenException("This account has been deactivated. Please contact support.")
            }

            val storedHash = userRow[UsersTable.passwordHash]
            if (!verifyPassword(request.password, storedHash)) {
                throw UnauthorizedException("Invalid email or password.")
            }

            val userId = userRow[UsersTable.id]
            loadUserDtoInTransaction(userId)
                ?: throw NotFoundException("User account not found.")
        }

        val token = jwtManager.generateToken(userDto)
        return AuthResponse(
            token = token,
            expiresInSeconds = jwtManager.expirationSeconds,
            user = userDto
        )
    }

    /**
     * Fetches the current profile for an authenticated user ID.
     */
    suspend fun getUserProfile(userId: Long): UserDto {
        ensureDatabaseConnected()
        return dbQuery {
            loadUserDtoInTransaction(userId)
                ?: throw NotFoundException("User profile not found.")
        }
    }

    /**
     * Updates the current user's profile and role-specific metadata inside a transaction.
     */
    suspend fun updateUserProfile(userId: Long, request: UpdateProfileRequest): UserDto {
        val cleanName = request.fullName.trim()
        val cleanPhone = request.phone?.trim()?.takeIf { it.isNotEmpty() }
        require(cleanName.length >= 2) { "Full name must be at least 2 characters." }

        ensureDatabaseConnected()

        return dbQuery {
            val currentRow = UsersTable
                .selectAll()
                .where { UsersTable.id eq userId }
                .firstOrNull()
                ?: throw NotFoundException("User not found.")

            // Check phone uniqueness if changed
            if (cleanPhone != null && cleanPhone != currentRow[UsersTable.phone]) {
                val phoneTaken = UsersTable
                    .selectAll()
                    .where { (UsersTable.phone eq cleanPhone) and (UsersTable.id neq userId) }
                    .firstOrNull() != null
                if (phoneTaken) {
                    throw ConflictException("That phone number is already used by another account.")
                }
            }

            val now = OffsetDateTime.now()
            UsersTable.update({ UsersTable.id eq userId }) { row ->
                row[fullName] = cleanName
                row[phone] = cleanPhone
                row[updatedAt] = now
            }

            val role = UserRole.valueOf(currentRow[UsersTable.role])
            if (role == UserRole.CUSTOMER) {
                CustomerProfilesTable.update({ CustomerProfilesTable.userId eq userId }) { row ->
                    if (request.avatarUrl != null) row[avatarUrl] = request.avatarUrl
                    if (request.dietaryPreferences != null) row[dietaryPreferences] = request.dietaryPreferences
                    row[updatedAt] = now
                }
            } else if (role == UserRole.RIDER) {
                RiderProfilesTable.update({ RiderProfilesTable.userId eq userId }) { row ->
                    if (request.vehicleType != null) row[vehicleType] = request.vehicleType
                    if (request.vehiclePlateNumber != null) row[vehiclePlateNumber] = request.vehiclePlateNumber
                    if (request.availabilityStatus != null) row[availabilityStatus] = request.availabilityStatus.name
                    row[updatedAt] = now
                }
            }

            loadUserDtoInTransaction(userId)
                ?: throw NotFoundException("User profile not found after update.")
        }
    }

    private fun loadUserDtoInTransaction(userId: Long): UserDto? {
        val userRow = UsersTable
            .selectAll()
            .where { UsersTable.id eq userId }
            .firstOrNull() ?: return null

        val role = UserRole.valueOf(userRow[UsersTable.role])

        val customerRow = if (role == UserRole.CUSTOMER) {
            CustomerProfilesTable
                .selectAll()
                .where { CustomerProfilesTable.userId eq userId }
                .firstOrNull()
        } else null

        val riderRow = if (role == UserRole.RIDER) {
            RiderProfilesTable
                .selectAll()
                .where { RiderProfilesTable.userId eq userId }
                .firstOrNull()
        } else null

        return mapToUserDto(userRow, role, customerRow, riderRow)
    }

    private fun mapToUserDto(
        userRow: ResultRow,
        role: UserRole,
        customerRow: ResultRow?,
        riderRow: ResultRow?
    ): UserDto {
        val riderAvailability = riderRow?.get(RiderProfilesTable.availabilityStatus)?.let {
            runCatching { RiderAvailabilityStatus.valueOf(it) }.getOrNull()
        }

        return UserDto(
            id = userRow[UsersTable.id],
            email = userRow[UsersTable.email],
            phone = userRow[UsersTable.phone],
            fullName = userRow[UsersTable.fullName],
            role = role,
            isActive = userRow[UsersTable.isActive],
            avatarUrl = customerRow?.get(CustomerProfilesTable.avatarUrl),
            dietaryPreferences = customerRow?.get(CustomerProfilesTable.dietaryPreferences),
            loyaltyPoints = customerRow?.get(CustomerProfilesTable.loyaltyPoints) ?: 0,
            vehicleType = riderRow?.get(RiderProfilesTable.vehicleType),
            vehiclePlateNumber = riderRow?.get(RiderProfilesTable.vehiclePlateNumber),
            availabilityStatus = riderAvailability
        )
    }

    private fun ensureDatabaseConnected() {
        check(DatabaseFactory.isConnected) {
            "PostgreSQL database is not connected (${DatabaseFactory.statusMessage}). " +
                "Please start PostgreSQL or review docs/setup.md."
        }
    }

    companion object {
        fun hashPassword(plainPassword: String): String =
            BCrypt.withDefaults().hashToString(12, plainPassword.toCharArray())

        fun verifyPassword(plainPassword: String, passwordHash: String): Boolean =
            BCrypt.verifyer().verify(plainPassword.toCharArray(), passwordHash).verified
    }
}
