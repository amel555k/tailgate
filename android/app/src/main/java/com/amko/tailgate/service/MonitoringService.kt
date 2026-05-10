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
import com.amko.tailgate.models.SystemStats
import com.amko.tailgate.network.ApiClient
import com.amko.tailgate.network.AppConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class MonitoringService : Service() {
    private val serviceScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private var token: String = ""
    private val CHANNEL_ID = "monitoring_channel"
    private val NOTIFICATION_ID = 1

    companion object {
        const val ACTION_START = "ACTION_START"
        const val ACTION_STOP = "ACTION_STOP"
        const val EXTRA_TOKEN = "EXTRA_TOKEN"
    }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                token = intent.getStringExtra(EXTRA_TOKEN) ?: ""
                startForeground(NOTIFICATION_ID, createNotification("System Monitor", "Starting..."))
                startMonitoring()
            }
            ACTION_STOP -> {
                stopSelf()
            }
        }
        return START_NOT_STICKY
    }

    private fun startMonitoring() {
        serviceScope.launch {
            if (token.isEmpty()) {
                try {
                    val response = ApiClient.service.login(
                        LoginRequest(AppConfig.USERNAME, AppConfig.PASSWORD)
                    )
                    token = response.token
                } catch (e: Exception) {
                    updateNotification("System Monitor", "Login failed: ${e.message ?: "Unknown error"}")
                    return@launch
                }
            }

            while (isActive) {
                try {
                    val stats = ApiClient.service.getStats("Bearer $token", ApiClient.API_KEY)
                    updateNotification("System Monitor", formatStats(stats))
                } catch (e: Exception) {
                    updateNotification("System Monitor", "Error: ${e.message ?: "Connection failed"}")
                }
                delay(3000)
            }
        }
    }

    private fun formatStats(stats: SystemStats): String {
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
        val notification = createNotification(title, text)
        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify(NOTIFICATION_ID, notification)
    }

    private fun createNotification(title: String, text: String): Notification {
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val stopIntent = Intent(this, MonitoringService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPendingIntent = PendingIntent.getService(
            this,
            0,
            stopIntent,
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
                CHANNEL_ID,
                "System Monitoring",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Real-time system statistics"
            }
            val notificationManager = getSystemService(NotificationManager::class.java)
            notificationManager.createNotificationChannel(channel)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
        sendBroadcast(Intent("com.amko.tailgate.SERVICE_STOPPED"))
    }

    override fun onBind(intent: Intent?): IBinder? = null
}