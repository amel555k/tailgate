package com.amko.tailgate.viewmodels

import androidx.compose.runtime.mutableStateListOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.amko.tailgate.models.LoginRequest
import com.amko.tailgate.models.ServerEntry
import com.amko.tailgate.network.ApiClient
import io.ktor.client.*
import io.ktor.client.engine.okhttp.*
import io.ktor.client.plugins.websocket.*
import io.ktor.websocket.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class TerminalViewModel : ViewModel() {
    val lines = mutableStateListOf<String>()

    private val _isRunning = MutableStateFlow(false)
    val isRunning: StateFlow<Boolean> = _isRunning

    private var wsSession: DefaultClientWebSocketSession? = null
    private var currentServer: ServerEntry? = null
    private var token: String = ""

    private val client = HttpClient(OkHttp) {
        install(WebSockets)
    }

    fun setServer(server: ServerEntry) {
        currentServer = server
    }

    fun clearTerminal() {
        lines.clear()
    }

    fun connect(initialToken: String) {
        val server = currentServer ?: return
        if (wsSession != null) return

        viewModelScope.launch {
            try {
                if (token.isEmpty()) {
                    token = if (initialToken.isNotEmpty()) {
                        initialToken
                    } else {
                        val svc = ApiClient.buildService(server.ip)
                        val response = svc.login(LoginRequest(server.username, server.password))
                        response.token
                    }
                }

                client.webSocket(
                    host = server.ip,
                    port = 8080,
                    path = "/terminal/stream",
                    request = {
                        headers.append("Authorization", "Bearer $token")
                        headers.append("X-API-Key", server.apiKey)
                    }
                ) {
                    wsSession = this
                    lines.add("Connected to ${server.ip}")

                    for (frame in incoming) {
                        if (frame is Frame.Text) {
                            val text = frame.readText()
                            if (text == "__DONE__") {
                                _isRunning.value = false
                            } else {
                                lines.add(text)
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                lines.add("Connection error: ${e.message}")
                _isRunning.value = false
                wsSession = null
            }
        }
    }

    fun sendCommand(command: String) {
        val cmd = command.trim()
        if (cmd.isEmpty()) return

        if (cmd.lowercase() == "clear") {
            clearTerminal()
            return
        }

        if (wsSession == null) {
            lines.add("Error: No active session. Reconnecting...")
            _isRunning.value = false
            connect(token)
            return
        }

        lines.add("$ $cmd")
        _isRunning.value = true

        viewModelScope.launch {
            try {
                wsSession?.send(Frame.Text(cmd))
            } catch (e: Exception) {
                lines.add("Connection lost: ${e.message}")
                wsSession = null
                _isRunning.value = false
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        wsSession = null
        client.close()
    }
}