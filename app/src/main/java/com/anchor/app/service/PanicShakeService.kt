package com.anchor.app.service

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.IBinder
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import com.anchor.app.AnchorApplication
import com.anchor.app.MainActivity
import com.anchor.app.R
import com.anchor.app.data.local.LockoutMode
import com.anchor.app.ui.screens.LockoutActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlin.math.sqrt

class PanicShakeService : Service(), SensorEventListener {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var sensorManager: SensorManager? = null
    private var accelerometer: Sensor? = null

    private val shakeTimestamps = ArrayDeque<Long>()

    override fun onCreate() {
        super.onCreate()
        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        accelerometer = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        accelerometer?.let {
            sensorManager?.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME)
        }
        startForeground(NOTIFICATION_ID, buildNotification())
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        return START_STICKY
    }

    override fun onDestroy() {
        super.onDestroy()
        sensorManager?.unregisterListener(this)
        scope.cancel()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onSensorChanged(event: SensorEvent?) {
        event ?: return
        if (event.sensor.type != Sensor.TYPE_ACCELEROMETER) return
        val x = event.values[0]
        val y = event.values[1]
        val z = event.values[2]
        val gForce = sqrt(x * x + y * y + z * z) / SensorManager.GRAVITY_EARTH
        val now = System.currentTimeMillis()

        if (gForce > SHAKE_G_THRESHOLD) {
            if (shakeTimestamps.isEmpty() || now - shakeTimestamps.last() > SHAKE_MIN_GAP_MS) {
                shakeTimestamps.addLast(now)
            }
            while (shakeTimestamps.isNotEmpty() && now - shakeTimestamps.first() > SHAKE_WINDOW_MS) {
                shakeTimestamps.removeFirst()
            }
            if (shakeTimestamps.size >= 3 && now - AnchorAccessibilityService.lastGlobalShakeTriggerMillis > 10_000L) {
                AnchorAccessibilityService.lastGlobalShakeTriggerMillis = now
                shakeTimestamps.clear()
                triggerSos()
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    private fun triggerSos() {
        vibrateBrief()
        val app = applicationContext as AnchorApplication
        scope.launch {
            val settings = app.lockoutManager.getSettings()
            if (!settings.panicShakeEnabled) return@launch
            if (settings.isSosLocked()) return@launch
            if (AnchorAccessibilityService.triggerSosFromExternal(
                    title = "Panic Shake SOS",
                    note = "Dipicu dari goyangan cepat 3x"
                )
            ) {
                return@launch
            }
            val mins = settings.lockoutDurationMinutes
            val until = System.currentTimeMillis() + mins * 60_000L
            app.lockoutManager.startSosLockout(mins, mode = LockoutMode.SOS, untilOverrideMillis = until)
            app.repository.logTrigger("Panic Shake SOS", "Dipicu dari goyangan cepat 3x", isRelapse = false)
            val intent = Intent(this@PanicShakeService, LockoutActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                putExtra(LockoutActivity.EXTRA_LOCKOUT_UNTIL, until)
                putExtra(LockoutActivity.EXTRA_LOCKOUT_MODE, LockoutMode.SOS)
            }
            runCatching { startActivity(intent) }
        }
    }

    private fun vibrateBrief() {
        runCatching {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            }
            vibrator.vibrate(VibrationEffect.createOneShot(250L, VibrationEffect.DEFAULT_AMPLITUDE))
        }
    }

    private fun buildNotification(): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, AnchorApplication.CHANNEL_GUARDIAN)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Anchor Guard Aktif")
            .setContentText("Panic Shake siap — goyang kuat 3x untuk SOS Lockout.")
            .setContentIntent(openIntent)
            .setOngoing(true)
            .setSilent(true)
            .build()
    }

    companion object {
        private const val NOTIFICATION_ID = 4101
        private const val SHAKE_G_THRESHOLD = 2.3f
        private const val SHAKE_MIN_GAP_MS = 280L
        private const val SHAKE_WINDOW_MS = 2_400L

        fun start(context: Context) {
            runCatching {
                val intent = Intent(context, PanicShakeService::class.java)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
            }
        }

        fun stop(context: Context) {
            runCatching {
                context.stopService(Intent(context, PanicShakeService::class.java))
            }
        }
    }
}
