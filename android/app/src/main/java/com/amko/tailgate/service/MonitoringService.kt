package com.amko.tailgate.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.amko.tailgate.MainActivity
import com.amko.tailgate.R
import com.amko.tailgate.models.LoginRequest
import com.amko.tailgate.network.ApiClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import retrofit2.HttpException

class MonitoringService : Service() {
    private val serviceScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val CHANNEL_ID = "monitoring_channel"
    private val NOTIFICATION_ID = 1

    companion object {
        const val ACTION_START = "ACTION_START"
        const val ACTION_STOP = "ACTION_STOP"
        const val EXTRA_IP = "EXTRA_IP"
        const val EXTRA_API_KEY = "EXTRA_API_KEY"
        const val EXTRA_TOKEN = "EXTRA_TOKEN"
        const val EXTRA_USERNAME = "EXTRA_USERNAME"
        const val EXTRA_PASSWORD = "EXTRA_PASSWORD"
    }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                val ip = intent.getStringExtra(EXTRA_IP) ?: ""
                val apiKey = intent.getStringExtra(EXTRA_API_KEY) ?: ""
                val token = intent.getStringExtra(EXTRA_TOKEN) ?: ""
                val username = intent.getStringExtra(EXTRA_USERNAME) ?: ""
                val password = intent.getStringExtra(EXTRA_PASSWORD) ?: ""
                startForeground(NOTIFICATION_ID, createNotification("System Monitor", "Starting..."))
                startMonitoring(ip, apiKey, token, username, password)
            }
            ACTION_STOP -> stopSelf()
        }
        return START_NOT_STICKY
    }

    private fun startMonitoring(
        ip: String,
        apiKey: String,
        initialToken: String,
        username: String,
        password: String
    ) {
        val svc = ApiClient.buildService(ip)
        serviceScope.launch {
            var activeToken = initialToken

            if (activeToken.isEmpty()) {
                try {
                    val response = svc.login(LoginRequest(username, password))
                    activeToken = response.token
                } catch (e: Exception) {
                    updateNotification("System Monitor", "Login failed: ${e.message}")
                    stopSelf()
                    return@launch
                }
            }

            while (isActive) {
                try {
                    val stats = svc.getStats("Bearer $activeToken", apiKey)
                    updateNotification("System Monitor", formatStats(stats))
                } catch (e: HttpException) {
                    if (e.code() == 401) {
                        try {
                            val response = svc.login(LoginRequest(username, password))
                            activeToken = response.token
                        } catch (loginEx: Exception) {
                            updateNotification("System Monitor", "Re-login failed: ${loginEx.message}")
                        }
                    } else {
                        updateNotification("System Monitor", "HTTP error: ${e.code()}")
                    }
                } catch (e: Exception) {
                    updateNotification("System Monitor", "Error: ${e.message}")
                }
                delay(3000)
            }
        }
    }

    private fun formatStats(stats: com.amko.tailgate.models.SystemStats): String {
        return "CPU: ${String.format("%.1f", stats.cpuUsage)}% | " +
                "RAM: ${formatBytes(stats.ramUsed)}/${formatBytes(stats.ramTotal)} | " +
                "Disk: ${formatBytes(stats.diskUsed)}/${formatBytes(stats.diskTotal)}"
    }

    private fun formatBytes(kb: Long): String {
        return when {
            kb >= 1024 * 1024 -> String.format("%.1f GB", kb / (1024.0 * 1024.0))
            kb >= 1024 -> String.format("%.1f MB", kb / 1024.0)
            else -> "$kb KB"
        }
    }

    private fun updateNotification(title: String, text: String) {
        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify(NOTIFICATION_ID, createNotification(title, text))
    }

    private fun createNotification(title: String, text: String): Notification {
        val pendingIntent = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val stopPendingIntent = PendingIntent.getService(
            this, 0,
            Intent(this, MonitoringService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(title)
            .setContentText(text)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .addAction(R.drawable.ic_stop, "Stop", stopPendingIntent)
            .build()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID, "System Monitoring", NotificationManager.IMPORTANCE_LOW
            ).apply { description = "Real-time system statistics" }
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
        sendBroadcast(Intent("com.amko.tailgate.SERVICE_STOPPED"))
    }

    override fun onBind(intent: Intent?): IBinder? = null
}