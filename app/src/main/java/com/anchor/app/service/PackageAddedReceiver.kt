package com.anchor.app.service

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.net.Uri
import androidx.core.app.NotificationCompat
import com.anchor.app.AnchorApplication
import com.anchor.app.R
import com.anchor.app.data.local.LockoutMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class PackageAddedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_PACKAGE_ADDED) return
        if (intent.getBooleanExtra(Intent.EXTRA_REPLACING, false)) return
        val pkg = intent.data?.schemeSpecificPart ?: return
        if (pkg == context.packageName) return

        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val pm = context.packageManager
                val appInfo = runCatching { pm.getApplicationInfo(pkg, 0) }.getOrNull() ?: return@launch
                // Skip system apps to avoid false positives on vendor packages
                if ((appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0) return@launch
                val appLabel = runCatching { pm.getApplicationLabel(appInfo).toString() }.getOrDefault(pkg)

                val app = context.applicationContext as AnchorApplication
                val settings = app.lockoutManager.getSettings()
                val blockedTerms = (settings.blockedPlayStoreKeywords + settings.blockedKeywords)
                    .map { it.trim().lowercase() }
                    .filter { it.length >= 3 }
                    .distinct()
                if (blockedTerms.isEmpty()) return@launch

                val haystack = "${appLabel.lowercase()} ${pkg.lowercase().replace('.', ' ').replace('_', ' ')}"
                val matched = blockedTerms.firstOrNull { term ->
                    val regex = Regex("(?<![a-z0-9])${Regex.escape(term)}(?![a-z0-9])")
                    regex.containsMatchIn(haystack)
                } ?: return@launch

                val title = "Aplikasi Terlarang Terdeteksi: $appLabel"
                val note = "Instalasi baru \"$appLabel\" ($pkg) cocok dengan blokir \"$matched\"."
                app.repository.logTrigger(trigger = title, note = note, isRelapse = false)

                val handled = AnchorAccessibilityService.triggerSosFromExternal(
                    title = "Auto-Block Install Baru ($matched)",
                    note = note
                )
                if (!handled) {
                    app.lockoutManager.startSosLockout(settings.lockoutDurationMinutes, mode = LockoutMode.SOS)
                }

                // Show high-priority notification with direct Uninstall button (official Android dialog)
                val uninstallIntent = Intent(Intent.ACTION_DELETE, Uri.parse("package:$pkg")).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                val uninstallPi = PendingIntent.getActivity(
                    context,
                    pkg.hashCode(),
                    uninstallIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                val notification = NotificationCompat.Builder(context, AnchorApplication.CHANNEL_ALERTS)
                    .setSmallIcon(R.drawable.ic_launcher_foreground)
                    .setContentTitle(title)
                    .setContentText("Ketuk untuk langsung uninstall sebelum sempat dipakai.")
                    .setStyle(NotificationCompat.BigTextStyle().bigText("$note\nKetuk tombol di bawah untuk membuka dialog Uninstall Android."))
                    .setPriority(NotificationCompat.PRIORITY_HIGH)
                    .setContentIntent(uninstallPi)
                    .addAction(0, "Uninstall Sekarang", uninstallPi)
                    .setAutoCancel(true)
                    .build()
                runCatching { nm.notify(7100 + (pkg.hashCode() and 0x7FF), notification) }
            } finally {
                pending.finish()
            }
        }
    }
}
