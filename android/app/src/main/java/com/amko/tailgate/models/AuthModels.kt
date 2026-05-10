package com.amko.tailgate.models

data class LoginRequest(val username: String, val password: String)
data class LoginResponse(val token: String)
data class ApiResponse(val success: Boolean, val message: String)