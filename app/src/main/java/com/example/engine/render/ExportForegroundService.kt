package com.example.engine.render

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R

/**
 * Play-Policy compliant foreground service (`dataSync`) that protects long 720p/1080p MP4
 * rendering jobs if the user switches apps or locks the screen during export.
 */
class ExportForegroundService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        ensureNotificationChannel()
        val action = intent?.action
        when (action) {
            ACTION_STOP -> {
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_COMPLETE -> {
                val fileName = intent.getStringExtra(EXTRA_STATUS).orEmpty().ifBlank { "MP4 listo" }
                val notification = buildNotification(
                    title = "NEXA17 · Exportación completada",
                    content = fileName,
                    progress = 100,
                    indeterminate = false,
                    ongoing = false
                )
                stopForeground(STOP_FOREGROUND_DETACH)
                val mgr = getSystemService(NotificationManager::class.java)
                mgr?.notify(NOTIFICATION_ID_DONE, notification)
                stopSelf()
                return START_NOT_STICKY
            }
            else -> {
                val progress = intent?.getIntExtra(EXTRA_PROGRESS, 0)?.coerceIn(0, 100) ?: 0
                val status = intent?.getStringExtra(EXTRA_STATUS)
                    ?.takeIf { it.isNotBlank() }
                    ?: "Renderizando video MP4..."
                val notification = buildNotification(
                    title = "NEXA17 · Exportando MP4 ($progress%)",
                    content = status,
                    progress = progress,
                    indeterminate = progress <= 0,
                    ongoing = true
                )
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    startForeground(
                        NOTIFICATION_ID,
                        notification,
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
                    )
                } else {
                    startForeground(NOTIFICATION_ID, notification)
                }
            }
        }
        return START_NOT_STICKY
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val mgr = getSystemService(NotificationManager::class.java) ?: return
            if (mgr.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Exportación de video MP4",
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = "Progreso de renderizado MP4 en segundo plano"
                    setShowBadge(false)
                }
                mgr.createNotificationChannel(channel)
            }
        }
    }

    private fun buildNotification(
        title: String,
        content: String,
        progress: Int,
        indeterminate: Boolean,
        ongoing: Boolean
    ) = NotificationCompat.Builder(this, CHANNEL_ID)
        .setSmallIcon(R.mipmap.ic_launcher)
        .setContentTitle(title)
        .setContentText(content)
        .setOnlyAlertOnce(true)
        .setOngoing(ongoing)
        .setAutoCancel(!ongoing)
        .apply {
            val launchIntent = Intent(this@ExportForegroundService, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pending = PendingIntent.getActivity(
                this@ExportForegroundService,
                0,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            setContentIntent(pending)
            if (ongoing) {
                setProgress(100, progress, indeterminate)
            }
        }
        .build()

    companion object {
        private const val CHANNEL_ID = "nexa17_export_channel"
        private const val NOTIFICATION_ID = 1701
        private const val NOTIFICATION_ID_DONE = 1702
        private const val ACTION_UPDATE = "com.example.action.EXPORT_UPDATE"
        private const val ACTION_COMPLETE = "com.example.action.EXPORT_COMPLETE"
        private const val ACTION_STOP = "com.example.action.EXPORT_STOP"
        private const val EXTRA_PROGRESS = "extra_progress"
        private const val EXTRA_STATUS = "extra_status"

        fun startOrUpdate(context: Context, progressPercent: Int, statusText: String) {
            val intent = Intent(context, ExportForegroundService::class.java).apply {
                action = ACTION_UPDATE
                putExtra(EXTRA_PROGRESS, progressPercent)
                putExtra(EXTRA_STATUS, statusText)
            }
            runCatching {
                ContextCompat.startForegroundService(context, intent)
            }
        }

        fun notifyCompleted(context: Context, fileName: String) {
            val intent = Intent(context, ExportForegroundService::class.java).apply {
                action = ACTION_COMPLETE
                putExtra(EXTRA_STATUS, "Listo: $fileName")
            }
            runCatching {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            val intent = Intent(context, ExportForegroundService::class.java).apply {
                action = ACTION_STOP
            }
            runCatching {
                context.stopService(intent)
            }
        }
    }
}
