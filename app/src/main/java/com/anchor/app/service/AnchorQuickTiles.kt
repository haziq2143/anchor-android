package com.anchor.app.service

import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.anchor.app.AnchorApplication
import com.anchor.app.MainActivity
import com.anchor.app.data.local.LockoutMode
import com.anchor.app.ui.screens.LockoutActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class SosTileService : TileService() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onStartListening() {
        super.onStartListening()
        val app = applicationContext as AnchorApplication
        scope.launch {
            val active = app.lockoutManager.getSettings().isSosLocked()
            qsTile?.apply {
                state = if (active) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
                label = "Anchor SOS"
                updateTile()
            }
        }
    }

    override fun onClick() {
        super.onClick()
        val app = applicationContext as AnchorApplication
        scope.launch {
            val settings = app.lockoutManager.getSettings()
            val mins = settings.lockoutDurationMinutes
            val until = System.currentTimeMillis() + mins * 60_000L
            val handled = AnchorAccessibilityService.triggerSosFromExternal(
                title = "SOS Quick Tile",
                note = "Dipicu dari panel Quick Settings Android"
            )
            if (!handled) {
                app.lockoutManager.startSosLockout(mins, mode = LockoutMode.SOS, untilOverrideMillis = until)
                app.repository.awardXp("Berani Mengaktifkan SOS", 25)
            }
            val intent = Intent(this@SosTileService, LockoutActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                putExtra(LockoutActivity.EXTRA_LOCKOUT_UNTIL, until)
                putExtra(LockoutActivity.EXTRA_LOCKOUT_MODE, LockoutMode.SOS)
            }
            openActivitySafely(intent)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        scope.cancel()
    }
}

class SafeModeTileService : TileService() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onStartListening() {
        super.onStartListening()
        val app = applicationContext as AnchorApplication
        scope.launch {
            val on = app.lockoutManager.getSettings().safeModeEnabled
            qsTile?.apply {
                state = if (on) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
                label = "Safe Mode"
                updateTile()
            }
        }
    }

    override fun onClick() {
        super.onClick()
        val app = applicationContext as AnchorApplication
        scope.launch {
            val current = app.lockoutManager.getSettings().safeModeEnabled
            val next = !current
            app.lockoutManager.updateSettings { it.copy(safeModeEnabled = next) }
            if (next) {
                SafeModeOverlayService.start(applicationContext)
            } else {
                SafeModeOverlayService.stop(applicationContext)
            }
            qsTile?.apply {
                state = if (next) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
                updateTile()
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        scope.cancel()
    }
}

class FocusTileService : TileService() {
    override fun onClick() {
        super.onClick()
        val intent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            putExtra(MainActivity.EXTRA_OPEN_ROUTE, "focus")
        }
        openActivitySafely(intent)
    }
}

private fun TileService.openActivitySafely(intent: Intent) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        val pi = PendingIntent.getActivity(
            this,
            intent.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        runCatching { startActivityAndCollapse(pi) }
    } else {
        @Suppress("DEPRECATION")
        runCatching { startActivityAndCollapse(intent) }
    }
}
