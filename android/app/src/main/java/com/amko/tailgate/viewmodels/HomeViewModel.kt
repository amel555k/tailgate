package com.amko.tailgate.viewmodels

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.amko.tailgate.models.LoginRequest
import com.amko.tailgate.models.ServerEntry
import com.amko.tailgate.network.ApiClient
import com.amko.tailgate.network.ApiService
import com.amko.tailgate.storage.ServerStorage
import com.amko.tailgate.ui.theme.ThemeManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class HomeViewModel : ViewModel() {
    private val _token = MutableStateFlow("")
    val token: StateFlow<String> = _token

    private val _errorMsg = MutableStateFlow("")
    val errorMsg: StateFlow<String> = _errorMsg

    private val _systemInfo = MutableStateFlow("")
    val systemInfo: StateFlow<String> = _systemInfo

    private val _detectedDistro = MutableStateFlow("default")
    val detectedDistro: StateFlow<String> = _detectedDistro

    private val _showInfoDialog = MutableStateFlow(false)
    val showInfoDialog: StateFlow<Boolean> = _showInfoDialog

    private var currentServer: ServerEntry? = null
    private var service: ApiService? = null

    fun setServer(server: ServerEntry) {
        currentServer = server
        service = ApiClient.buildService(server.ip)
    }

    fun dismissInfoDialog() {
        _showInfoDialog.value = false
    }

    fun applyTheme(context: Context, distro: String) {
        ThemeManager.applyDistro(distro)
        ThemeManager.themeApplied.value = true
        ServerStorage.saveTheme(context, distro)
        _showInfoDialog.value = false
    }

    fun loadSystemInfo(context: Context) {
        val savedTheme = ServerStorage.loadTheme(context)
        if (savedTheme != null) {
            ThemeManager.applyDistro(savedTheme)
            ThemeManager.themeApplied.value = true
        }

        viewModelScope.launch {
            try {
                val server = currentServer ?: return@launch
                val svc = service ?: return@launch

                if (_token.value.isEmpty()) {
                    val loginRes = svc.login(LoginRequest(server.username, server.password))
                    _token.value = loginRes.token
                }

                val authHeader = "Bearer ${_token.value}"
                val info = svc.getSystemInfo(authHeader, server.apiKey)

                _systemInfo.value = info["name"] ?: "Unknown"
                _detectedDistro.value = info["distro"] ?: "default"

                if (!ThemeManager.themeApplied.value) {
                    _showInfoDialog.value = true
                }
            } catch (e: Exception) {
                _errorMsg.value = "Auth failed: ${e.message}"
            }
        }
    }

    fun executePowerAction(action: String) {
        viewModelScope.launch {
            try {
                val server = currentServer ?: return@launch
                val svc = service ?: return@launch
                val authHeader = "Bearer ${_token.value}"

                when (action) {
                    "suspend" -> svc.suspend(authHeader, server.apiKey)
                    "shutdown" -> svc.shutdown(authHeader, server.apiKey)
                    "reboot" -> svc.reboot(authHeader, server.apiKey)
                }
            } catch (e: Exception) {
                _errorMsg.value = e.message ?: "Error"
            }
        }
    }
}