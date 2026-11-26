package com.chillrestaurant.backend

import com.chillrestaurant.backend.config.AppConfig
import com.chillrestaurant.backend.models.AppliedPromoDto
import com.chillrestaurant.backend.models.CartItemDto
import com.chillrestaurant.backend.models.DiscountType
import com.chillrestaurant.backend.models.UserDto
import com.chillrestaurant.backend.models.UserRole
import com.chillrestaurant.backend.plugins.JwtManager
import com.chillrestaurant.backend.services.AddressService
import com.chillrestaurant.backend.services.AuthService
import com.chillrestaurant.backend.services.CartService
import com.chillrestaurant.backend.services.PaymentService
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

    @Test
    fun `server cart pricing accurately calculates subtotal, CHILL20 discount cap, delivery fee, and total in GHS`() {
        val items = listOf(
            CartItemDto(
                id = 1L,
                foodItemId = 1L,
                foodName = "Smoky Peri-Peri Half Chicken",
                categoryName = "Signature Grills",
                unitPrice = 85.0,
                quantity = 2,
                lineTotal = 170.0
            ),
            CartItemDto(
                id = 2L,
                foodItemId = 4L,
                foodName = "Passionfruit & Mint Cooler",
                categoryName = "Chilled Drinks",
                unitPrice = 28.0,
                quantity = 1,
                lineTotal = 28.0
            )
        )

        // 20% off with a max cap of GH₵35.00 (20% of GH₵198.00 is GH₵39.60 -> capped at GH₵35.00)
        val promo = AppliedPromoDto(
            promoCodeId = 1L,
            code = "CHILL20",
            description = "20% off orders above GH₵100.00 (max GH₵35.00)",
            discountType = DiscountType.PERCENTAGE,
            discountValue = 20.0,
            minOrderAmount = 100.0,
            maxDiscountAmount = 35.0,
            discountAmount = 0.0
        )

        val cart = CartService.calculateCartPricing(
            cartId = 10L,
            userId = 101L,
            items = items,
            appliedPromo = promo,
            deliveryFee = 15.0
        )

        assertEquals(3, cart.totalItemsCount)
        assertEquals(198.0, cart.subtotalAmount)
        assertEquals(35.0, cart.discountAmount)
        assertEquals(15.0, cart.estimatedDeliveryFee)
        assertEquals(178.0, cart.totalAmount)
    }

    @Test
    fun `zone delivery fee calculation and address snapshot formatting work accurately for Accra`() {
        assertEquals(15.0, AddressService.calculateDeliveryFeeForLocation("East Legon", "14 Lagos Avenue"))
        assertEquals(20.0, AddressService.calculateDeliveryFeeForLocation("Spintex", "22 Barnes Road"))
        assertEquals(25.0, AddressService.calculateDeliveryFeeForLocation("Tema", "Community 11"))

        val snapshot = AddressService.formatAddressSnapshot(
            label = "Home",
            streetAddress = "14 Lagos Avenue",
            city = "East Legon",
            state = "Greater Accra",
            landmark = "Opposite A&C Mall",
            deliveryInstructions = "Call at the gate"
        )
        assertContains(snapshot, "[Home] 14 Lagos Avenue, East Legon")
        assertContains(snapshot, "Landmark: Opposite A&C Mall")
    }

    @Test
    fun `Paystack pesewas conversion and secret key validation work accurately`() {
        assertEquals(17800L, PaymentService.convertGhsToPesewas(178.0))
        assertEquals(8550L, PaymentService.convertGhsToPesewas(85.50))

        assertFalse(PaymentService.hasConfiguredPaystackSecretKey(""))
        assertFalse(PaymentService.hasConfiguredPaystackSecretKey("sk_test_replace_with_your_paystack_secret_key"))
        assertTrue(PaymentService.hasConfiguredPaystackSecretKey("sk_test_9a8b7c6d5e4f3a2b1c0d"))
    }

    @Test
    fun `COD payment collection endpoint rejects customer role with 403 Forbidden`() = testApplication {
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

        val response = client.post("/api/v1/payments/cod/1/collect") {
            header(HttpHeaders.Authorization, "Bearer $customerToken")
        }
        assertEquals(HttpStatusCode.Forbidden, response.status)
    }
}
