package com.amko.tailgate.routes

import com.amko.tailgate.config.ServerConfig
import com.amko.tailgate.models.LoginRequest
import com.amko.tailgate.models.LoginResponse
import com.auth0.jwt.JWT
import com.auth0.jwt.algorithms.Algorithm
import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import java.util.Date

fun Route.authRoutes(config: ServerConfig) {
    post("/auth/login") {
        val request = call.receive<LoginRequest>()

        if (request.username != config.username || request.password != config.password) {
            call.respond(HttpStatusCode.Unauthorized, "Invalid credentials")
            return@post
        }

        val token = JWT.create()
            .withSubject(request.username)
            .withExpiresAt(Date(System.currentTimeMillis() + 24 * 60 * 60 * 1000))
            .sign(Algorithm.HMAC256(config.jwtSecret))

        call.respond(LoginResponse(token = token))
    }
}