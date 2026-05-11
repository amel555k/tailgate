package com.amko.tailgate.routes

import com.amko.tailgate.config.ServerConfig
import io.ktor.server.routing.*
import io.ktor.server.websocket.*
import io.ktor.websocket.*
import kotlinx.coroutines.*
import java.io.BufferedReader
import java.io.InputStreamReader

fun String.stripAnsi(): String {
    return this.replace(Regex("\u001B\\[[;\\d]*[mGKHF]"), "")
        .replace(Regex("\u001B\\[[\\d]+[A-Za-z]"), "")
        .replace(Regex("\u001B\\[\\?[\\d]+[hl]"), "")
}

fun Route.terminalRoutes(config: ServerConfig) {
    webSocket("/terminal/stream") {
        for (frame in incoming) {
            if (frame is Frame.Text) {
                val command = frame.readText().trim()

                val isSudo = command.startsWith("sudo")

                if (isSudo) {
                    val sudoCommand = command.removePrefix("sudo").trim()
                    val isWhitelisted = config.allowedCommands.any { allowed ->
                        sudoCommand == allowed || sudoCommand.startsWith("$allowed ")
                    }
                    if (!isWhitelisted) {
                        send(Frame.Text("ERROR: sudo command not whitelisted: $sudoCommand"))
                        continue
                    }
                }

                val parts = command.split("\\s+".toRegex())
                val process = ProcessBuilder(parts)
                    .redirectErrorStream(true)
                    .start()

                val reader = BufferedReader(InputStreamReader(process.inputStream))

                launch {
                    try {
                        var line: String?
                        while (reader.readLine().also { line = it } != null) {
                            send(Frame.Text(line!!.stripAnsi()))
                        }
                        process.waitFor()
                        send(Frame.Text("__DONE__"))
                    } catch (e: Exception) {
                        send(Frame.Text("ERROR: ${e.message}"))
                    }
                }
            }
        }
    }
}