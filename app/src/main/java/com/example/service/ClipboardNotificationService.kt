package com.example.service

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
import com.example.CaptureActivity
import com.example.MainActivity
import com.example.R

class ClipboardNotificationService : Service() {

    companion object {
        const val CHANNEL_ID = "clipsync_notification_channel"
        const val NOTIFICATION_ID = 1001

        fun startService(context: Context) {
            val intent = Intent(context, ClipboardNotificationService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        createNotificationChannel()
        startForeground(NOTIFICATION_ID, buildNotification())
        return START_STICKY
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "ClipSync Barra Rápida",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Controles rápidos de copia de texto y pantalla"
                setShowBadge(false)
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager?.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val openPendingIntent = PendingIntent.getActivity(
            this, 0, openIntent, PendingIntent.FLAG_IMMUTABLE
        )

        // 1. Capture clipboard with focused Activity to bypass Android 10-14 background restrictions
        val captureIntent = Intent(this, CaptureActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        val capturePendingIntent = PendingIntent.getActivity(
            this, 1, captureIntent, PendingIntent.FLAG_IMMUTABLE
        )

        // 2. Extract visible screen text using AccessibilityService
        val screenIntent = Intent(this, ScreenTextService::class.java).apply {
            action = ScreenTextService.ACTION_EXTRACT_SCREEN_TEXT
        }
        val screenPendingIntent = PendingIntent.getService(
            this, 2, screenIntent, PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("ClipSync: Barra de Copia Rápida")
            .setContentText("Toca para abrir o usa los botones para copiar")
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentIntent(openPendingIntent)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .addAction(android.R.drawable.ic_menu_save, "📋 Copiar Portapapeles", capturePendingIntent)
            .addAction(android.R.drawable.ic_menu_view, "👁️ Copiar Pantalla", screenPendingIntent)
            .build()
    }
}
