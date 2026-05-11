package com.amko.tailgate.ui.screens

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.amko.tailgate.R
import com.amko.tailgate.service.MonitoringService
import com.amko.tailgate.ui.components.StatCard
import com.amko.tailgate.viewmodels.MonitorViewModel
import kotlinx.coroutines.delay
import com.amko.tailgate.models.ServerEntry

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MonitorScreen(
    navController: NavController,
    token: String,
    onTokenReceived: (String) -> Unit,
    server: ServerEntry? = null,
    vm: MonitorViewModel = viewModel()
) {
    LaunchedEffect(server) {
        server?.let { vm.setServer(it) }
    }

    val context = LocalContext.current
    val stats by vm.stats.collectAsState()
    val errorMsg by vm.errorMsg.collectAsState()
    val vmToken by vm.token.collectAsState()
    var isServiceRunning by remember { mutableStateOf(false) }

    LaunchedEffect(vmToken) {
        if (vmToken.isNotEmpty()) onTokenReceived(vmToken)
    }

    LaunchedEffect(Unit) {
        vm.startMonitoring(token)
    }

    DisposableEffect(Unit) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                isServiceRunning = false
            }
        }
        ContextCompat.registerReceiver(
            context, receiver,
            IntentFilter("com.amko.tailgate.SERVICE_STOPPED"),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        onDispose { context.unregisterReceiver(receiver) }
    }

    LaunchedEffect(Unit) {
        while (true) {
            val manager = context.getSystemService(Context.ACTIVITY_SERVICE) as android.app.ActivityManager
            @Suppress("DEPRECATION")
            isServiceRunning = manager.getRunningServices(Int.MAX_VALUE)
                .any { it.service.className == MonitoringService::class.java.name }
            delay(1000)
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
                    IconButton(onClick = {
                        if (isServiceRunning) {
                            context.stopService(Intent(context, MonitoringService::class.java).apply {
                                action = MonitoringService.ACTION_STOP
                            })
                            isServiceRunning = false
                        } else {
                            val currentToken = vmToken.ifEmpty { token }
                            val intent = Intent(context, MonitoringService::class.java).apply {
                                action = MonitoringService.ACTION_START
                                putExtra(MonitoringService.EXTRA_IP, server?.ip ?: "")
                                putExtra(MonitoringService.EXTRA_API_KEY, server?.apiKey ?: "")
                                putExtra(MonitoringService.EXTRA_TOKEN, currentToken)
                                putExtra(MonitoringService.EXTRA_USERNAME, server?.username ?: "")
                                putExtra(MonitoringService.EXTRA_PASSWORD, server?.password ?: "")
                            }
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                context.startForegroundService(intent)
                            } else {
                                context.startService(intent)
                            }
                            isServiceRunning = true
                        }
                    }) {
                        Icon(
                            painter = painterResource(if (isServiceRunning) R.drawable.ic_notification_off else R.drawable.ic_notification),
                            contentDescription = if (isServiceRunning) "Stop notification" else "Start notification"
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
                Text(text = errorMsg, color = MaterialTheme.colorScheme.error)
            }

            stats?.let { s ->
                StatCard(label = "CPU Usage", value = "${String.format("%.1f", s.cpuUsage)}%", progress = (s.cpuUsage / 100).toFloat())
                StatCard(label = "RAM", value = "${formatBytes(s.ramUsed)} / ${formatBytes(s.ramTotal)}", progress = s.ramUsed.toFloat() / s.ramTotal.toFloat())
                StatCard(label = "Disk", value = "${formatBytes(s.diskUsed)} / ${formatBytes(s.diskTotal)}", progress = s.diskUsed.toFloat() / s.diskTotal.toFloat())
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