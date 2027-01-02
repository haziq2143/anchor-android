package com.anchor.app.service

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.anchor.app.AnchorApplication
import com.anchor.app.MainActivity
import com.anchor.app.R

/**
 * Zero-CPU silent foreground service that keeps the Anchor process at Foreground OOM priority
 * so aggressive OEM battery managers (Infinix/Xiaomi/Oppo/Vivo/Samsung) are far less likely
 * to kill AnchorAccessibilityService after a few hours.
 */
class GuardKeepAliveService : Service() {

    override fun onCreate() {
        super.onCreate()
        startForeground(NOTIFICATION_ID, buildSilentNotification())
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun buildSilentNotification(): Notification {
        val openPi = PendingIntent.getActivity(
            this,
            NOTIFICATION_ID,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, AnchorApplication.CHANNEL_KEEPALIVE)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Anchor Guard Aktif")
            .setContentText("Proteksi latar belakang sedang berjalan.")
            .setContentIntent(openPi)
            .setOngoing(true)
            .setSilent(true)
            .setShowWhen(false)
            .setPriority(NotificationCompat.PRIORITY_MIN)
            .build()
    }

    companion object {
        private const val NOTIFICATION_ID = 4102

        fun start(context: Context) {
            runCatching {
                val intent = Intent(context, GuardKeepAliveService::class.java)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
            }
        }

        fun stop(context: Context) {
            runCatching {
                context.stopService(Intent(context, GuardKeepAliveService::class.java))
            }
        }
    }
}
