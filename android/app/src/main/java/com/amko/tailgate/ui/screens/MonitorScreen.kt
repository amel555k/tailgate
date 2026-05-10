package com.amko.tailgate.ui.screens

import android.content.Intent
import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.amko.tailgate.R
import com.amko.tailgate.models.LoginRequest
import com.amko.tailgate.models.SystemStats
import com.amko.tailgate.network.ApiClient
import com.amko.tailgate.network.AppConfig
import com.amko.tailgate.service.MonitoringService
import com.amko.tailgate.ui.components.StatCard
import kotlinx.coroutines.delay
import android.content.BroadcastReceiver
import android.content.IntentFilter
import androidx.compose.runtime.DisposableEffect
import androidx.core.content.ContextCompat
import android.content.Context
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MonitorScreen(
    navController: NavController,
    token: String,
    onTokenReceived: (String) -> Unit
) {
    val context = LocalContext.current
    var currentToken by remember { mutableStateOf(token) }
    var stats by remember { mutableStateOf<SystemStats?>(null) }
    var errorMsg by remember { mutableStateOf("") }
    var isServiceRunning by remember { mutableStateOf(false) }


    DisposableEffect(Unit) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                isServiceRunning = false
            }
        }
        ContextCompat.registerReceiver(
            context,
            receiver,
            IntentFilter("com.amko.tailgate.SERVICE_STOPPED"),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        onDispose {
            context.unregisterReceiver(receiver)
        }
    }

    LaunchedEffect(Unit) {
        while (true) {
            val manager = context.getSystemService(Context.ACTIVITY_SERVICE) as android.app.ActivityManager
            @Suppress("DEPRECATION")
            val running = manager.getRunningServices(Int.MAX_VALUE)
                .any { it.service.className == MonitoringService::class.java.name }
            isServiceRunning = running
            delay(1000)
        }
    }

    LaunchedEffect(Unit) {
        if (currentToken.isEmpty()) {
            try {
                val response = ApiClient.service.login(
                    LoginRequest(AppConfig.USERNAME, AppConfig.PASSWORD)
                )
                onTokenReceived(response.token)
                currentToken = response.token
            } catch (e: Exception) {
                errorMsg = "Login failed: ${e.message}"
                return@LaunchedEffect
            }
        }

        while (true) {
            try {
                stats = ApiClient.service.getStats("Bearer $currentToken", ApiClient.API_KEY)
                errorMsg = ""
            } catch (e: Exception) {
                errorMsg = "Error: ${e.message}"
            }
            delay(3000)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Monitoring") },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            if (isServiceRunning) {
                                val intent = Intent(context, MonitoringService::class.java).apply {
                                    action = MonitoringService.ACTION_STOP
                                }
                                context.stopService(intent)
                                isServiceRunning = false
                            } else {
                                val intent = Intent(context, MonitoringService::class.java).apply {
                                    action = MonitoringService.ACTION_START
                                    putExtra(MonitoringService.EXTRA_TOKEN, currentToken)
                                }
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                    context.startForegroundService(intent)
                                } else {
                                    context.startService(intent)
                                }
                                isServiceRunning = true
                            }
                        }
                    ) {
                        Icon(
                            painter = painterResource(
                                id = if (isServiceRunning) {
                                    R.drawable.ic_notification_off
                                } else {
                                    R.drawable.ic_notification
                                }
                            ),
                            contentDescription = if (isServiceRunning) {
                                "Stop notification"
                            } else {
                                "Start notification"
                            }
                        )
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (errorMsg.isNotEmpty()) {
                Text(
                    text = errorMsg,
                    color = MaterialTheme.colorScheme.error
                )
            }

            stats?.let { s: SystemStats ->
                StatCard(
                    label = "CPU Usage",
                    value = "${String.format("%.1f", s.cpuUsage)}%",
                    progress = (s.cpuUsage / 100).toFloat()
                )
                StatCard(
                    label = "RAM",
                    value = "${formatBytes(s.ramUsed)} / ${formatBytes(s.ramTotal)}",
                    progress = s.ramUsed.toFloat() / s.ramTotal.toFloat()
                )
                StatCard(
                    label = "Disk",
                    value = "${formatBytes(s.diskUsed)} / ${formatBytes(s.diskTotal)}",
                    progress = s.diskUsed.toFloat() / s.diskTotal.toFloat()
                )
            } ?: run {
                if (errorMsg.isEmpty()) {
                    CircularProgressIndicator()
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Loading...")
                }
            }
        }
    }
}

fun formatBytes(kb: Long): String {
    return when {
        kb >= 1024 * 1024 -> String.format("%.1f GB", kb / (1024.0 * 1024.0))
        kb >= 1024 -> String.format("%.1f MB", kb / 1024.0)
        else -> "$kb KB"
    }
}