package com.anchor.app.service

import android.app.AlarmManager
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.anchor.app.AnchorApplication
import com.anchor.app.MainActivity
import com.anchor.app.R
import com.anchor.app.data.local.CompetitionEntity
import com.anchor.app.data.local.CompetitionStatus
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.concurrent.TimeUnit

object NotificationScheduler {

    fun schedulePeriodicCheckIns(context: Context) {
        val wm = WorkManager.getInstance(context)

        // Morning Check-in 07:00
        wm.enqueueUniquePeriodicWork(
            "anchor_morning_checkin",
            ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<MorningCheckInWorker>(1, TimeUnit.DAYS)
                .setInitialDelay(millisUntil(7, 0), TimeUnit.MILLISECONDS)
                .build()
        )

        // Night Check-in 21:00
        wm.enqueueUniquePeriodicWork(
            "anchor_night_checkin",
            ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<NightCheckInWorker>(1, TimeUnit.DAYS)
                .setInitialDelay(millisUntil(21, 0), TimeUnit.MILLISECONDS)
                .build()
        )

        // Weekly Checkpoint Sunday 20:00
        wm.enqueueUniquePeriodicWork(
            "anchor_weekly_checkpoint",
            ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<WeeklyCheckpointWorker>(7, TimeUnit.DAYS)
                .setInitialDelay(millisUntilDayOfWeek(Calendar.SUNDAY, 20, 0), TimeUnit.MILLISECONDS)
                .build()
        )

        // Monthly Backup Reminder (every 30 days)
        wm.enqueueUniquePeriodicWork(
            "anchor_monthly_backup",
            ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<BackupReminderWorker>(30, TimeUnit.DAYS)
                .setInitialDelay(30, TimeUnit.DAYS)
                .build()
        )

        // Smart Pre-Emptive Alert (checks hourly locally, sends at most 1x/day 15m before peak urge hour)
        wm.enqueueUniquePeriodicWork(
            "anchor_smart_alert",
            ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<SmartAlertWorker>(1, TimeUnit.HOURS)
                .setInitialDelay(15, TimeUnit.MINUTES)
                .build()
        )

        // Guard Health Check (every 15m): detects if OEM battery saver killed or froze Accessibility
        wm.enqueueUniquePeriodicWork(
            "anchor_guard_health",
            ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<GuardHealthWorker>(15, TimeUnit.MINUTES)
                .setInitialDelay(15, TimeUnit.MINUTES)
                .build()
        )
    }

    fun scheduleCompetitionReminders(context: Context, comp: CompetitionEntity) {
        val deadlines = listOfNotNull(
            comp.registrationDeadline?.let { "Pendaftaran" to it },
            comp.submissionDeadline?.let { "Pengumpulan Karya" to it }
        )
        if (comp.status == CompetitionStatus.COMPLETED) return
        val now = System.currentTimeMillis()
        for ((label, deadline) in deadlines) {
            for (daysBefore in listOf(7, 3, 1)) {
                val triggerAt = deadline - daysBefore * 86_400_000L
                if (triggerAt > now + 60_000L) {
                    val reqCode = ("comp_${comp.id}_${label}_$daysBefore").hashCode()
                    scheduleOneShot(
                        context = context,
                        requestCode = reqCode,
                        triggerAtMillis = triggerAt,
                        title = "Deadline Lomba H-$daysBefore: ${comp.name}",
                        body = "$label mendekat. Cek checklist dan progresmu di tab Lomba!"
                    )
                }
            }
        }
    }

    fun scheduleTimeBlockReminder(context: Context, taskId: Long, title: String, startTimeHHmm: String) {
        val parts = startTimeHHmm.split(":")
        val h = parts.getOrNull(0)?.toIntOrNull() ?: return
        val m = parts.getOrNull(1)?.toIntOrNull() ?: return
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, h)
            set(Calendar.MINUTE, m)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.MINUTE, -5)
        }
        if (cal.timeInMillis > System.currentTimeMillis()) {
            scheduleOneShot(
                context = context,
                requestCode = ("tb_$taskId").hashCode(),
                triggerAtMillis = cal.timeInMillis,
                title = "5 Menit Lagi: $title",
                body = "Siapkan meja, aktifkan mode fokus Anchor saat mulai."
            )
        }
    }

    fun scheduleHabitReminder(context: Context, habitId: Long, title: String, timeHHmm: String) {
        val parts = timeHHmm.split(":")
        val h = parts.getOrNull(0)?.toIntOrNull() ?: return
        val m = parts.getOrNull(1)?.toIntOrNull() ?: return
        val triggerAt = System.currentTimeMillis() + millisUntil(h, m)
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pi = PendingIntent.getBroadcast(
            context,
            ("habit_$habitId").hashCode(),
            Intent(context, ReminderReceiver::class.java).apply {
                putExtra(ReminderReceiver.EXTRA_TITLE, "Pengingat Habit: $title")
                putExtra(ReminderReceiver.EXTRA_BODY, "Waktunya menjaga streak kebiasaan baikmu hari ini!")
                putExtra(ReminderReceiver.EXTRA_ID, ("habit_$habitId").hashCode())
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        am.setInexactRepeating(AlarmManager.RTC_WAKEUP, triggerAt, AlarmManager.INTERVAL_DAY, pi)
    }

    private fun scheduleOneShot(
        context: Context,
        requestCode: Int,
        triggerAtMillis: Long,
        title: String,
        body: String
    ) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pi = PendingIntent.getBroadcast(
            context,
            requestCode,
            Intent(context, ReminderReceiver::class.java).apply {
                putExtra(ReminderReceiver.EXTRA_TITLE, title)
                putExtra(ReminderReceiver.EXTRA_BODY, body)
                putExtra(ReminderReceiver.EXTRA_ID, requestCode)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !am.canScheduleExactAlarms()) {
            am.set(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
        } else {
            runCatching { am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi) }
                .onFailure { am.set(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi) }
        }
    }

    private fun millisUntil(hour: Int, minute: Int): Long {
        val now = Calendar.getInstance()
        val target = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (before(now)) add(Calendar.DAY_OF_YEAR, 1)
        }
        return (target.timeInMillis - now.timeInMillis).coerceAtLeast(60_000L)
    }

    private fun millisUntilDayOfWeek(dayOfWeek: Int, hour: Int, minute: Int): Long {
        val now = Calendar.getInstance()
        val target = Calendar.getInstance().apply {
            set(Calendar.DAY_OF_WEEK, dayOfWeek)
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (before(now)) add(Calendar.DAY_OF_YEAR, 7)
        }
        return (target.timeInMillis - now.timeInMillis).coerceAtLeast(60_000L)
    }

    fun showNotification(context: Context, id: Int, title: String, body: String, channelId: String = AnchorApplication.CHANNEL_REMINDERS) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val openPi = PendingIntent.getActivity(
            context,
            id,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val n = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(openPi)
            .setAutoCancel(true)
            .build()
        runCatching { nm.notify(id, n) }
    }
}

class MorningCheckInWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        NotificationScheduler.showNotification(
            applicationContext,
            5001,
            "Selamat pagi! Cek energi & Top 3",
            "Buka Anchor sebentar untuk isi Energy Battery dan pilih maksimal 3 fokus utama hari ini."
        )
        return Result.success()
    }
}

class NightCheckInWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        NotificationScheduler.showNotification(
            applicationContext,
            5002,
            "Evaluasi malam & persiapan jam rawan",
            "Catat 1 hal baik di Memory Vault dan bersiap istirahat sebelum Night Guard aktif."
        )
        return Result.success()
    }
}

class WeeklyCheckpointWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        NotificationScheduler.showNotification(
            applicationContext,
            5003,
            "Checkpoint Mingguan Anchor",
            "Luangkan 3 menit untuk mengisi 3 pertanyaan refleksi mingguanmu di tab Insights."
        )
        return Result.success()
    }
}

class BackupReminderWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        NotificationScheduler.showNotification(
            applicationContext,
            5004,
            "Waktunya Backup Data Anchor",
            "Buka Settings → Export JSON agar Memory Vault, Trigger Journal, & data lomba tetap aman."
        )
        return Result.success()
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val title = intent.getStringExtra(EXTRA_TITLE) ?: "Pengingat Anchor"
        val body = intent.getStringExtra(EXTRA_BODY) ?: ""
        val id = intent.getIntExtra(EXTRA_ID, 5100)
        NotificationScheduler.showNotification(context, id, title, body)
    }

    companion object {
        const val EXTRA_TITLE = "title"
        const val EXTRA_BODY = "body"
        const val EXTRA_ID = "id"
    }
}

class SmartAlertWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        val app = applicationContext as AnchorApplication
        val settings = app.lockoutManager.getSettings()
        if (!settings.smartAlertEnabled) return Result.success()

        val nowCal = Calendar.getInstance()
        val todayKey = "${nowCal.get(Calendar.YEAR)}-${nowCal.get(Calendar.DAY_OF_YEAR)}"
        if (settings.lastSmartAlertDateKey == todayKey) return Result.success()

        val logs = app.database.triggerJournalDao().getAll()
        if (logs.size < 3) return Result.success()

        val currentHour = nowCal.get(Calendar.HOUR_OF_DAY)
        val currentMinute = nowCal.get(Calendar.MINUTE)
        val nowTotalMin = currentHour * 60 + currentMinute

        // Find peak urge hour across user's local history
        val hourCounts = IntArray(24)
        val tempCal = Calendar.getInstance()
        logs.forEach { entry ->
            tempCal.timeInMillis = entry.timestamp
            hourCounts[tempCal.get(Calendar.HOUR_OF_DAY)]++
        }
        val peakHour = hourCounts.indices.maxByOrNull { hourCounts[it] } ?: return Result.success()
        if (hourCounts[peakHour] < 2) return Result.success()

        // Notify ~15-60 min before peakHour (once per day)
        val peakStartMin = peakHour * 60
        var diffMin = peakStartMin - nowTotalMin
        if (diffMin < -10) diffMin += 24 * 60
        if (diffMin !in 5..75) return Result.success()

        val todayDateStr = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(nowCal.time)
        val energy = app.database.energyCheckInDao().getAll()
            .filter { it.dateKey == todayDateStr }
            .maxByOrNull { it.createdAt }
        val lowEnergy = (energy?.energyPercent ?: 100) < 40
        val peakLabel = peakHour.toString().padStart(2, '0') + ":00"
        val body = if (lowEnergy) {
            "Energi hari ini lagi rendah (${energy?.energyPercent}%) & biasanya sekitar jam $peakLabel adalah waktu rawanmu. Yuk siap-siap dulu!"
        } else {
            "Biasanya sekitar jam $peakLabel adalah waktu rawanmu. Mau dzikir sebentar atau kunci 15 menit sekarang?"
        }

        val dzikirPi = PendingIntent.getActivity(
            applicationContext,
            5011,
            Intent(applicationContext, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                putExtra(MainActivity.EXTRA_OPEN_ROUTE, "dzikir")
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val lockPi = PendingIntent.getBroadcast(
            applicationContext,
            5012,
            Intent(applicationContext, QuickActionReceiver::class.java).apply {
                action = QuickActionReceiver.ACTION_LOCK_15M
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val nm = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val n = NotificationCompat.Builder(applicationContext, AnchorApplication.CHANNEL_REMINDERS)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Peringatan Jam Rawan ($peakLabel)")
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(dzikirPi)
            .addAction(0, "Dzikir 33×", dzikirPi)
            .addAction(0, "Kunci 15 Menit", lockPi)
            .setAutoCancel(true)
            .build()
        runCatching { nm.notify(5010, n) }

        app.lockoutManager.updateSettings { it.copy(lastSmartAlertDateKey = todayKey) }
        return Result.success()
    }
}

class QuickActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_LOCK_15M) {
            val handled = AnchorAccessibilityService.triggerSosFromExternal(
                title = "Pre-Emptive Lock (15m)",
                note = "Dipicu dari tombol cepat peringatan jam rawan"
            )
            if (!handled) {
                val app = context.applicationContext as AnchorApplication
                val until = System.currentTimeMillis() + 15 * 60_000L
                val lockIntent = Intent(context, com.anchor.app.ui.screens.LockoutActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                    putExtra(com.anchor.app.ui.screens.LockoutActivity.EXTRA_LOCKOUT_UNTIL, until)
                    putExtra(com.anchor.app.ui.screens.LockoutActivity.EXTRA_LOCKOUT_MODE, com.anchor.app.data.local.LockoutMode.SOS)
                }
                kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
                    app.lockoutManager.startSosLockout(15, com.anchor.app.data.local.LockoutMode.SOS, until)
                }
                runCatching { context.startActivity(lockIntent) }
            }
        }
    }

    companion object {
        const val ACTION_LOCK_15M = "com.anchor.app.ACTION_LOCK_15M"
    }
}

class GuardHealthWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        val app = applicationContext as AnchorApplication
        val settings = app.lockoutManager.getSettings()
        if (!settings.hasCompletedOnboarding) return Result.success()

        val nm = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val a11yEnabled = UsageStatsHelper.isAccessibilityEnabled(applicationContext)
        val alive = AnchorAccessibilityService.isRunning

        if (a11yEnabled && alive) {
            nm.cancel(AnchorAccessibilityService.GUARD_LOST_NOTIFICATION_ID)
            return Result.success()
        }

        val title = if (a11yEnabled && !alive) {
            "Anchor Guard Tertidur (Perlu Restart)"
        } else {
            "Anchor Guard Sedang Mati!"
        }
        val body = if (a11yEnabled && !alive) {
            "Sistem HP menghentikan proses Anchor di latar belakang meski saklar masih ON. Buka Accessibility, matikan lalu nyalakan ulang Anchor Guard Service."
        } else {
            "Blokir Play Store, browser, & Panic Shake tidak aktif karena Accessibility mati. Ketuk untuk mengaktifkan ulang."
        }

        val openPi = PendingIntent.getActivity(
            applicationContext,
            AnchorAccessibilityService.GUARD_LOST_NOTIFICATION_ID,
            Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val n = NotificationCompat.Builder(applicationContext, AnchorApplication.CHANNEL_ALERTS)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(openPi)
            .setAutoCancel(true)
            .build()
        runCatching { nm.notify(AnchorAccessibilityService.GUARD_LOST_NOTIFICATION_ID, n) }
        return Result.success()
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED ||
            intent.action == Intent.ACTION_MY_PACKAGE_REPLACED
        ) {
            NotificationScheduler.schedulePeriodicCheckIns(context)
        }
    }
}
