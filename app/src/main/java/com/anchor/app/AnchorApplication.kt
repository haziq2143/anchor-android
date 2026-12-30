package com.anchor.app

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import com.anchor.app.data.local.AnchorDatabase
import com.anchor.app.data.local.BackupManager
import com.anchor.app.data.local.LockoutManager
import com.anchor.app.data.repository.AnchorRepository
import com.anchor.app.service.NotificationScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AnchorApplication : Application() {

    lateinit var database: AnchorDatabase
        private set
    lateinit var lockoutManager: LockoutManager
        private set
    lateinit var repository: AnchorRepository
        private set
    lateinit var backupManager: BackupManager
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        database = AnchorDatabase.getInstance(this)
        lockoutManager = LockoutManager(this)
        repository = AnchorRepository(database, lockoutManager)
        backupManager = BackupManager(this, database, lockoutManager)

        createNotificationChannels()
        appScope.launch {
            lockoutManager.ensureInitialized()
        }
        NotificationScheduler.schedulePeriodicCheckIns(this)
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(NotificationManager::class.java) ?: return
            val guardian = NotificationChannel(
                CHANNEL_GUARDIAN,
                "Anchor Guard & SOS",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Status layanan penjaga Panic Shake dan Safe Mode."
            }
            val reminders = NotificationChannel(
                CHANNEL_REMINDERS,
                "Pengingat Anchor",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Check-in pagi/malam, checkpoint mingguan, time-block, habit, dan deadline lomba."
            }
            val alerts = NotificationChannel(
                CHANNEL_ALERTS,
                "Peringatan Kunci & Deadlines",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Peringatan mendesak saat SOS aktif atau deadline penting mendekat."
            }
            nm.createNotificationChannels(listOf(guardian, reminders, alerts))
        }
    }

    companion object {
        const val CHANNEL_GUARDIAN = "anchor_guardian"
        const val CHANNEL_REMINDERS = "anchor_reminders"
        const val CHANNEL_ALERTS = "anchor_alerts"
    }
}
