package com.amko.tailgate.models

data class ServerEntry(
    val id: String,
    val ip: String,
    val apiKey: String,
    val username: String,
    val password: String,
    val nickname: String = ip
)