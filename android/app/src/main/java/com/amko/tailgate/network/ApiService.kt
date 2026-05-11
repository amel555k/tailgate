package com.amko.tailgate.network

import retrofit2.http.*
import com.amko.tailgate.models.LoginRequest
import com.amko.tailgate.models.LoginResponse
import com.amko.tailgate.models.SystemStats
import com.amko.tailgate.models.ApiResponse

interface ApiService {
    @POST("auth/login")
    suspend fun login(@Body request: LoginRequest): LoginResponse

    @GET("system/stats")
    suspend fun getStats(@Header("Authorization") token: String, @Header("X-API-Key") apiKey: String): SystemStats

    @POST("system/suspend")
    suspend fun suspend(@Header("Authorization") token: String, @Header("X-API-Key") apiKey: String): ApiResponse

    @POST("system/shutdown")
    suspend fun shutdown(@Header("Authorization") token: String, @Header("X-API-Key") apiKey: String): ApiResponse

    @POST("system/reboot")
    suspend fun reboot(@Header("Authorization") token: String, @Header("X-API-Key") apiKey: String): ApiResponse

    @GET("system/info")
    suspend fun getSystemInfo(@Header("Authorization") token: String, @Header("X-API-Key") apiKey: String): Map<String, String>
}