package com.chillrestaurant.backend

import com.chillrestaurant.backend.config.AppConfig
import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import io.ktor.server.testing.*
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals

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
}
