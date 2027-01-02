package com.anchor.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.anchor.app.service.AnchorAccessibilityService
import com.anchor.app.service.GuardKeepAliveService
import com.anchor.app.service.PanicShakeService
import com.anchor.app.service.UsageStatsHelper
import com.anchor.app.ui.navigation.AnchorNavGraph
import com.anchor.app.ui.screens.AppLockScreen
import com.anchor.app.ui.screens.LockoutActivity
import com.anchor.app.ui.screens.OnboardingScreen
import com.anchor.app.ui.theme.AnchorTheme
import com.anchor.app.ui.viewmodel.MainViewModel

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val app = application as AnchorApplication
        val openRoute = intent?.getStringExtra(EXTRA_OPEN_ROUTE)

        setContent {
            AnchorTheme {
                val vm: MainViewModel = viewModel()
                val loadedSettings by app.lockoutManager.settingsFlow.collectAsStateWithLifecycle(initialValue = null)
                val settings = loadedSettings
                var unlocked by remember { mutableStateOf(false) }
                var stoppedAtMillis by remember { mutableLongStateOf(0L) }
                val lifecycleOwner = LocalLifecycleOwner.current

                // Auto re-lock App Lock when returning after being in background > 3 seconds
                DisposableEffect(lifecycleOwner, settings?.appLockEnabled) {
                    val observer = LifecycleEventObserver { _, event ->
                        when (event) {
                            Lifecycle.Event.ON_STOP -> {
                                stoppedAtMillis = System.currentTimeMillis()
                            }
                            Lifecycle.Event.ON_START -> {
                                if (settings?.appLockEnabled == true && stoppedAtMillis > 0L &&
                                    System.currentTimeMillis() - stoppedAtMillis > 3_000L
                                ) {
                                    unlocked = false
                                }
                            }
                            else -> Unit
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
                }

                // Sync PanicShakeService (fallback when Accessibility off) and Keep-Alive service
                LaunchedEffect(settings?.panicShakeEnabled, settings?.guardKeepAliveEnabled) {
                    val s = settings ?: return@LaunchedEffect
                    if (s.panicShakeEnabled && !AnchorAccessibilityService.isRunning) {
                        PanicShakeService.start(this@MainActivity)
                    } else if (!s.panicShakeEnabled || AnchorAccessibilityService.isRunning) {
                        PanicShakeService.stop(this@MainActivity)
                    }
                    if (s.guardKeepAliveEnabled && UsageStatsHelper.isAccessibilityEnabled(this@MainActivity)) {
                        GuardKeepAliveService.start(this@MainActivity)
                    } else {
                        GuardKeepAliveService.stop(this@MainActivity)
                    }
                }

                // If SOS lockout is currently active, redirect immediately to Hard Lock screen
                LaunchedEffect(settings?.lockoutUntilMillis, settings?.lockoutMode) {
                    if (settings != null && settings.isSosLocked()) {
                        startActivity(
                            Intent(this@MainActivity, LockoutActivity::class.java).apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                                putExtra(LockoutActivity.EXTRA_LOCKOUT_UNTIL, settings.lockoutUntilMillis)
                                putExtra(LockoutActivity.EXTRA_LOCKOUT_MODE, settings.lockoutMode)
                            }
                        )
                    }
                }

                when {
                    settings == null -> Unit
                    settings.appLockEnabled && !unlocked -> {
                        AppLockScreen(
                            expectedPin = settings.appLockPin,
                            biometricEnabled = settings.biometricEnabled,
                            onUnlocked = { unlocked = true }
                        )
                    }
                    !settings.hasCompletedOnboarding -> {
                        OnboardingScreen(
                            initialSettings = settings,
                            onFinish = { name, whitelist ->
                                vm.updateSettings {
                                    it.copy(
                                        userName = name,
                                        sosWhitelist = whitelist,
                                        hasCompletedOnboarding = true
                                    )
                                }
                            }
                        )
                    }
                    else -> {
                        AnchorNavGraph(viewModel = vm, initialRoute = openRoute)
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
    }

    companion object {
        const val EXTRA_OPEN_ROUTE = "open_route"
    }
}
