package com.amko.tailgate.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.amko.tailgate.models.LoginRequest
import com.amko.tailgate.models.ServerEntry
import com.amko.tailgate.models.SystemStats
import com.amko.tailgate.network.ApiClient
import com.amko.tailgate.network.ApiService
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class MonitorViewModel : ViewModel() {
    private val _stats = MutableStateFlow<SystemStats?>(null)
    val stats: StateFlow<SystemStats?> = _stats

    private val _errorMsg = MutableStateFlow("")
    val errorMsg: StateFlow<String> = _errorMsg

    private val _token = MutableStateFlow("")
    val token: StateFlow<String> = _token

    private var currentServer: ServerEntry? = null
    private var service: ApiService? = null

    fun setServer(server: ServerEntry) {
        currentServer = server
        service = ApiClient.buildService(server.ip)
    }

    fun startMonitoring(initialToken: String) {
        viewModelScope.launch {
            val server = currentServer ?: return@launch
            val svc = service ?: return@launch
            try {
                if (initialToken.isNotEmpty()) {
                    _token.value = initialToken
                } else {
                    val response = svc.login(LoginRequest(server.username, server.password))
                    _token.value = response.token
                }
            } catch (e: Exception) {
                _errorMsg.value = "Login failed: ${e.message}"
                return@launch
            }
            while (true) {
                try {
                    _stats.value = svc.getStats("Bearer ${_token.value}", server.apiKey)
                    _errorMsg.value = ""
                } catch (e: Exception) {
                    _errorMsg.value = "Error: ${e.message}"
                }
                delay(3000)
            }
        }
    }
}