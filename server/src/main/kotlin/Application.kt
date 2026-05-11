package com.amko.tailgate

import com.amko.tailgate.config.ConfigLoader
import com.amko.tailgate.routes.authRoutes
import com.amko.tailgate.routes.fileRoutes
import com.amko.tailgate.routes.systemRoutes
import com.amko.tailgate.routes.terminalRoutes
import com.auth0.jwt.JWT
import com.auth0.jwt.algorithms.Algorithm
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import io.ktor.server.application.*
import io.ktor.server.auth.*
import io.ktor.server.auth.jwt.*
import io.ktor.server.plugins.contentnegotiation.*
import io.ktor.server.plugins.cors.routing.*
import io.ktor.server.plugins.statuspages.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import io.ktor.server.websocket.*
import java.time.Duration

fun Application.module() {
    val config = ConfigLoader.load()

    install(ContentNegotiation) {
        json()
    }

    install(WebSockets) {
        pingPeriod = Duration.ofSeconds(15)
        timeout = Duration.ofSeconds(15)
        maxFrameSize = Long.MAX_VALUE
        masking = false
    }

    install(CORS) {
        anyHost()
        allowHeader(HttpHeaders.ContentType)
        allowHeader("X-API-Key")
        allowHeader(HttpHeaders.Authorization)
        allowMethod(HttpMethod.Get)
        allowMethod(HttpMethod.Post)
    }

    install(StatusPages) {
        exception<Throwable> { call, cause ->
            call.respond(HttpStatusCode.InternalServerError, cause.message ?: "Unknown error")
        }
    }

    install(Authentication) {
        jwt("auth-jwt") {
            verifier(
                JWT.require(Algorithm.HMAC256(config.jwtSecret)).build()
            )
            validate { credential ->
                if (credential.payload.subject != null) JWTPrincipal(credential.payload) else null
            }
            challenge { _, _ ->
                call.respond(HttpStatusCode.Unauthorized, "Invalid or expired token")
            }
        }
    }

    routing {
        intercept(ApplicationCallPipeline.Plugins) {
            val path = call.request.local.uri
            if (!path.startsWith("/auth")) {
                val apiKey = call.request.headers["X-API-Key"]
                if (apiKey != config.apiKey) {
                    call.respond(HttpStatusCode.Unauthorized, "Invalid API Key")
                    finish()
                }
            }
        }

        authRoutes(config)

        authenticate("auth-jwt") {
            fileRoutes(config)
            systemRoutes()
            terminalRoutes(config)
        }
    }
}