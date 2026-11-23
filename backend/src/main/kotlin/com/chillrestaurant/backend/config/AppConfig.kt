package com.chillrestaurant.backend.config

import java.io.File

/**
 * Strongly-typed configuration for the Chill Restaurant Backend.
 *
 * Values are loaded in priority order:
 * 1. OS Environment Variables
 * 2. Key-value pairs in a local `.env` file (if present during development)
 * 3. Safe local development fallback defaults
 */
data class AppConfig(
    val serverHost: String,
    val serverPort: Int,
    val appEnv: String,
    val dbUrl: String,
    val dbUser: String,
    val dbPassword: String,
    val dbMaxPoolSize: Int,
    val dbAutoConnect: Boolean,
    val jwtSecret: String,
    val jwtIssuer: String,
    val jwtAudience: String,
    val jwtRealm: String,
    val jwtExpirationHours: Long,
    val paystackSecretKey: String,
    val paystackBaseUrl: String
) {
    companion object {
        fun load(): AppConfig {
            val dotEnvMap = loadDotEnvFile()

            fun getSetting(key: String, default: String): String {
                return System.getenv(key)?.takeIf { it.isNotBlank() }
                    ?: dotEnvMap[key]?.takeIf { it.isNotBlank() }
                    ?: default
            }

            return AppConfig(
                serverHost = getSetting("SERVER_HOST", "0.0.0.0"),
                serverPort = getSetting("SERVER_PORT", "8080").toIntOrNull() ?: 8080,
                appEnv = getSetting("APP_ENV", "development"),
                dbUrl = getSetting("DB_URL", "jdbc:postgresql://localhost:5432/chill_restaurant"),
                dbUser = getSetting("DB_USER", "postgres"),
                dbPassword = getSetting("DB_PASSWORD", "postgres"),
                dbMaxPoolSize = getSetting("DB_MAX_POOL_SIZE", "10").toIntOrNull() ?: 10,
                dbAutoConnect = getSetting("DB_AUTO_CONNECT", "true").toBooleanStrictOrNull() ?: true,
                jwtSecret = getSetting("JWT_SECRET", "chill-restaurant-dev-only-jwt-secret-key-change-me"),
                jwtIssuer = getSetting("JWT_ISSUER", "chill-restaurant-api"),
                jwtAudience = getSetting("JWT_AUDIENCE", "chill-restaurant-mobile"),
                jwtRealm = getSetting("JWT_REALM", "Chill Restaurant Access"),
                jwtExpirationHours = getSetting("JWT_EXPIRATION_HOURS", "24").toLongOrNull() ?: 24L,
                paystackSecretKey = getSetting("PAYSTACK_SECRET_KEY", ""),
                paystackBaseUrl = getSetting("PAYSTACK_BASE_URL", "https://api.paystack.co")
            )
        }

        /**
         * Simple `.env` file parser so learners don't need an external library
         * just to read local development environment variables.
         */
        private fun loadDotEnvFile(): Map<String, String> {
            val candidates = listOf(File(".env"), File("backend/.env"))
            val envFile = candidates.firstOrNull { it.exists() && it.isFile } ?: return emptyMap()

            return envFile.readLines()
                .map { it.trim() }
                .filter { it.isNotEmpty() && !it.startsWith("#") && it.contains("=") }
                .associate { line ->
                    val key = line.substringBefore("=").trim()
                    val value = line.substringAfter("=").trim().removeSurrounding("\"")
                    key to value
                }
        }
    }
}
