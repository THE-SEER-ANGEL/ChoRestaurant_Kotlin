package com.chillrestaurant.backend

import com.chillrestaurant.backend.config.AppConfig
import com.chillrestaurant.backend.models.UserDto
import com.chillrestaurant.backend.models.UserRole
import com.chillrestaurant.backend.plugins.JwtManager
import com.chillrestaurant.backend.services.AuthService
import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import io.ktor.server.testing.*
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ApplicationTest {
    @Test
    fun `health check endpoint returns 200 OK`() = testApplication {
        val testConfig = AppConfig.load().copy(dbAutoConnect = false)
        application {
            module(testConfig)
        }

        val response = client.get("/api/health")
        assertEquals(HttpStatusCode.OK, response.status)
        assertContains(response.bodyAsText(), "Chill Restaurant Backend API")
    }

    @Test
    fun `protected auth me endpoint returns 401 without JWT token`() = testApplication {
        val testConfig = AppConfig.load().copy(dbAutoConnect = false)
        application {
            module(testConfig)
        }

        val response = client.get("/api/v1/auth/me")
        assertEquals(HttpStatusCode.Unauthorized, response.status)
    }

    @Test
    fun `BCrypt password hashing and JWT verification work accurately`() {
        val hash = AuthService.hashPassword("ChillPass123!")
        assertTrue(AuthService.verifyPassword("ChillPass123!", hash))
        assertFalse(AuthService.verifyPassword("WrongPassword", hash))

        val config = AppConfig.load()
        val jwtManager = JwtManager(config)
        val sampleUser = UserDto(
            id = 42L,
            email = "ada@chillrestaurant.com",
            fullName = "Ada Okafor",
            role = UserRole.CUSTOMER,
            isActive = true
        )

        val token = jwtManager.generateToken(sampleUser)
        val decoded = jwtManager.verifier.verify(token)
        assertEquals(42L, decoded.getClaim("userId").asLong())
        assertEquals("CUSTOMER", decoded.getClaim("role").asString())
    }

    @Test
    fun `staff menu availability endpoint rejects customer role with 403 Forbidden`() = testApplication {
        val testConfig = AppConfig.load().copy(dbAutoConnect = false)
        val jwtManager = JwtManager(testConfig)
        val customerToken = jwtManager.generateToken(
            UserDto(
                id = 10L,
                email = "customer@chillrestaurant.com",
                fullName = "Ada Customer",
                role = UserRole.CUSTOMER,
                isActive = true
            )
        )

        application {
            module(testConfig)
        }

        val response = client.patch("/api/v1/menu/items/1/availability") {
            header(HttpHeaders.Authorization, "Bearer $customerToken")
            contentType(ContentType.Application.Json)
            setBody("""{"isAvailable":false}""")
        }
        assertEquals(HttpStatusCode.Forbidden, response.status)
    }
}
