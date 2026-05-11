package com.amko.tailgate.config

data class ServerConfig(
    val username: String,
    val password: String,
    val apiKey: String,
    val jwtSecret: String,
    val rootPath: String,
    val allowedCommands: List<String>
)

object ConfigLoader {
    fun load(): ServerConfig {
        val props = java.util.Properties()
        val configFile = java.io.File("config/server.properties")

        if (configFile.exists()) {
            props.load(configFile.inputStream())
        }

        return ServerConfig(
            username = props.getProperty("USERNAME", "admin"),
            password = props.getProperty("PASSWORD", "changeme"),
            apiKey = props.getProperty("API_KEY", "changeme-api-key"),
            jwtSecret = props.getProperty("JWT_SECRET", "changeme-jwt-secret-min-32-chars!!"),
            rootPath = props.getProperty("ROOT_PATH", "/"),
            allowedCommands = props.getProperty("ALLOWED_COMMANDS", "ls,df -h,free -h")
                .split(",")
                .map { it.trim() }
        )
    }
}