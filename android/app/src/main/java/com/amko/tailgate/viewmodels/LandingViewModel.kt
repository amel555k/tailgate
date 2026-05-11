package com.amko.tailgate.viewmodels

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.amko.tailgate.models.LoginRequest
import com.amko.tailgate.models.ServerEntry
import com.amko.tailgate.network.ApiClient
import com.amko.tailgate.storage.ServerStorage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.util.UUID

class LandingViewModel : ViewModel() {

    private val _servers = MutableStateFlow<List<ServerEntry>>(emptyList())
    val servers: StateFlow<List<ServerEntry>> = _servers

    private val _isConnecting = MutableStateFlow(false)
    val isConnecting: StateFlow<Boolean> = _isConnecting

    private val _connectionError = MutableStateFlow<String?>(null)
    val connectionError: StateFlow<String?> = _connectionError

    fun loadServers(context: Context) {
        _servers.value = ServerStorage.loadServers(context)
    }

    fun addServer(
        context: Context,
        ip: String,
        apiKey: String,
        username: String,
        password: String,
        nickname: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _isConnecting.value = true
            _connectionError.value = null
            try {
                val service = ApiClient.buildService(ip)
                val response = service.login(LoginRequest(username, password))
                if (response.token.isBlank()) throw Exception("Empty token")
                val entry = ServerEntry(
                    id = UUID.randomUUID().toString(),
                    ip = ip,
                    apiKey = apiKey,
                    username = username,
                    password = password,
                    nickname = nickname.ifBlank { ip }
                )
                val updated = _servers.value + entry
                _servers.value = updated
                ServerStorage.saveServers(context, updated)
                onSuccess()
            } catch (e: Exception) {
                val msg = e.message ?: ""
                _connectionError.value = when {
                    msg.contains("Unable to resolve host") ||
                            msg.contains("failed to connect", ignoreCase = true) ||
                            msg.contains("Connection refused", ignoreCase = true) ->
                        "Server not responding at $ip"
                    msg.contains("401") || msg.contains("403") ||
                            msg.contains("Unauthorized", ignoreCase = true) ->
                        "Invalid credentials or API key"
                    msg.contains("timeout", ignoreCase = true) ->
                        "Connection timed out"
                    else -> "Could not connect: $msg"
                }
            } finally {
                _isConnecting.value = false
            }
        }
    }

    fun updateServer(
        context: Context,
        id: String,
        ip: String,
        apiKey: String,
        username: String,
        password: String,
        nickname: String,
        onSuccess: () -> Unit
    ) {
        val updated = _servers.value.map {
            if (it.id == id) {
                it.copy(
                    ip = ip,
                    apiKey = apiKey,
                    username = username,
                    password = password,
                    nickname = nickname.ifBlank { ip }
                )
            } else it
        }
        _servers.value = updated
        ServerStorage.saveServers(context, updated)
        onSuccess()
    }

    fun removeServer(context: Context, server: ServerEntry) {
        val updated = _servers.value.filter { it.id != server.id }
        _servers.value = updated
        ServerStorage.saveServers(context, updated)
    }

    fun clearError() {
        _connectionError.value = null
    }
}