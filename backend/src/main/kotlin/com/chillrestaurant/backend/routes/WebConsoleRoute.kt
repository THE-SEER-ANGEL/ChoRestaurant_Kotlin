package com.chillrestaurant.backend.routes

import io.ktor.http.*
import io.ktor.server.response.*
import io.ktor.server.routing.*

/**
 * Serves the live interactive Web Client at http://localhost:8080/ directly from the Ktor server.
 */
fun Route.webConsoleRoute() {
    get("/") {
        val htmlText = object {}.javaClass.getResource("/web/index.html")?.readText(Charsets.UTF_8)
            ?: "<h1>Chill Restaurant Ktor Server is running</h1>"
        call.respondText(
            contentType = ContentType.Text.Html.withCharset(Charsets.UTF_8),
            text = htmlText
        )
    }
}
