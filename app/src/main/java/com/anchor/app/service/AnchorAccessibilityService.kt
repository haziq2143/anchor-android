package com.anchor.app.service

import android.accessibilityservice.AccessibilityService
import android.app.ActivityOptions
import android.app.PendingIntent
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import com.anchor.app.AnchorApplication
import com.anchor.app.data.local.AnchorSettings
import com.anchor.app.data.local.FocusSessionMode
import com.anchor.app.data.local.LockoutMode
import com.anchor.app.ui.screens.FrictionActivity
import com.anchor.app.ui.screens.FrictionMode
import com.anchor.app.ui.screens.LockoutActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

import java.lang.ref.WeakReference
import java.net.URLDecoder
import kotlin.math.sqrt

class AnchorAccessibilityService : AccessibilityService(), SensorEventListener {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    @Volatile
    private var cachedSettings: AnchorSettings = AnchorSettings()

    private var lastInterceptMillis: Long = 0L
    private var lastInterceptPkg: String = ""
    private var lastAutoBlockMillis: Long = 0L
    private var lastStoreContentScanMillis: Long = 0L
    private var sosWatchdogJob: Job? = null

    private var windowManager: WindowManager? = null
    private var shieldOverlay: View? = null
    private var shieldTimerText: TextView? = null
    private var shieldReasonText: TextView? = null
    private var frictionOverlay: View? = null
    private var frictionCountdownJob: Job? = null

    private var sensorManager: SensorManager? = null
    private var accelerometer: Sensor? = null
    private var shakeRegistered: Boolean = false
    private val shakeTimestamps = ArrayDeque<Long>()

    private val browserPackages = setOf(
        "com.android.chrome",
        "com.chrome.beta",
        "com.chrome.dev",
        "com.brave.browser",
        "org.mozilla.firefox",
        "org.mozilla.fenix",
        "com.microsoft.emmx",
        "com.opera.browser",
        "com.opera.mini.native",
        "com.opera.gx",
        "com.sec.android.app.sbrowser",
        "com.duckduckgo.mobile.android",
        "com.vivaldi.browser",
        "com.google.android.googlequicksearchbox",
        "com.android.browser",
        "com.mi.globalbrowser",
        "com.heytap.browser",
        "com.coloros.browser",
        "com.vivo.browser",
        "com.UCMobile.intl",
        "com.yandex.browser",
        "com.kiwibrowser.browser",
        "com.transsion.phoenix"
    )

    private val searchMonitoredPackages = setOf(
        "com.google.android.youtube",
        "com.twitter.android",
        "org.telegram.messenger",
        "com.reddit.frontpage"
    )

    private val packageInstallerPackages = setOf(
        "com.google.android.packageinstaller",
        "com.android.packageinstaller",
        "com.miui.packageinstaller",
        "com.samsung.android.packageinstaller",
        "com.oplus.packageinstaller",
        "com.coloros.packageinstaller",
        "com.vivo.packageinstaller",
        "com.transsion.installer",
        "com.transsion.packageinstaller"
    )

    private val appStorePackages = setOf(
        "com.android.vending",
        "com.xiaomi.mipicks",
        "com.sec.android.app.samsungapps",
        "com.heytap.market",
        "com.oppo.market",
        "com.bbk.appstore",
        "com.vivo.appstore",
        "com.huawei.appmarket",
        "com.hihonor.appmarket",
        "com.transsnet.store",
        "com.transsion.palmstore",
        "com.afmobi.palmstore",
        "com.transsion.appstore",
        "com.apkpure.aegon",
        "com.uptodown",
        "com.taptap"
    )

    private fun isAppStorePackage(pkg: String): Boolean {
        if (pkg in appStorePackages) return true
        val lower = pkg.lowercase()
        return lower.contains("palmstore") ||
            lower.contains("appmarket") ||
            lower.contains("appstore") ||
            lower.contains("getapps") ||
            lower.contains("vappstore")
    }

    private fun isPackageInstallerPackage(pkg: String): Boolean {
        if (pkg in packageInstallerPackages) return true
        val lower = pkg.lowercase()
        return lower.contains("packageinstaller")
    }

    private val browserUrlBarIds = listOf(
        "com.android.chrome:id/url_bar",
        "com.android.chrome:id/search_box_text",
        "com.brave.browser:id/url_bar",
        "com.brave.browser:id/search_box_text",
        "com.microsoft.emmx:id/url_bar",
        "com.microsoft.emmx:id/search_box_text",
        "com.sec.android.app.sbrowser:id/location_bar_edit_text",
        "org.mozilla.firefox:id/mozac_browser_toolbar_url_view",
        "org.mozilla.fenix:id/mozac_browser_toolbar_url_view",
        "com.opera.browser:id/url_field",
        "com.duckduckgo.mobile.android:id/omnibarTextInput",
        "com.vivaldi.browser:id/url_bar",
        "com.google.android.googlequicksearchbox:id/googleapp_search_box",
        "com.google.android.googlequicksearchbox:id/search_plate",
        "com.mi.globalbrowser:id/url_text",
        "com.android.browser:id/url"
    )

    private val systemSafePackages = setOf(
        "com.android.systemui",
        "com.google.android.inputmethod.latin",
        "com.samsung.android.honeyboard",
        "com.touchtype.swiftkey",
        "com.android.inputmethod.latin",
        "com.transsion.keyboard",
        "com.emoji.keyboard.touchpal",
        "com.cootek.smartinputv5",
        "com.kikao.keyboard",
        "com.facemoji.lite.xiaomi",
        "com.preff.kb.xm",
        "com.simejikeyboard",
        "com.jb.emoji.gokeyboard",
        "com.google.android.tts",
        "android"
    )

    @Volatile
    private var imePackages: Set<String> = emptySet()

    private fun refreshImePackages() {
        runCatching {
            val imm = getSystemService(INPUT_METHOD_SERVICE) as? InputMethodManager
            val enabled = imm?.enabledInputMethodList?.map { it.packageName }.orEmpty()
            val all = imm?.inputMethodList?.map { it.packageName }.orEmpty()
            val defaultIme = android.provider.Settings.Secure.getString(
                contentResolver,
                android.provider.Settings.Secure.DEFAULT_INPUT_METHOD
            )?.substringBefore('/')
            val combined = (enabled + all + listOfNotNull(defaultIme)).filter { it.isNotBlank() }.toSet()
            imePackages = combined
        }
    }

    private fun isSafeSystemOrIme(pkg: String): Boolean {
        return pkg in systemSafePackages || pkg in imePackages
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instanceRef = WeakReference(this)
        refreshImePackages()
        sensorManager = getSystemService(SENSOR_SERVICE) as? SensorManager
        accelerometer = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val app = applicationContext as AnchorApplication
        // Cancel any "Guard disconnected" warning notification now that service is alive
        runCatching {
            val nm = getSystemService(NOTIFICATION_SERVICE) as android.app.NotificationManager
            nm.cancel(GUARD_LOST_NOTIFICATION_ID)
        }
        scope.launch {
            while (true) {
                runCatching {
                    cachedSettings = app.lockoutManager.getSettings()
                    updateShakeSensor(cachedSettings.panicShakeEnabled)
                    if (cachedSettings.guardKeepAliveEnabled) {
                        GuardKeepAliveService.start(this@AnchorAccessibilityService)
                    } else {
                        GuardKeepAliveService.stop(this@AnchorAccessibilityService)
                    }
                    app.lockoutManager.settingsFlow.collect { s ->
                        cachedSettings = s
                        updateShakeSensor(s.panicShakeEnabled)
                        if (s.guardKeepAliveEnabled) {
                            GuardKeepAliveService.start(this@AnchorAccessibilityService)
                        } else {
                            GuardKeepAliveService.stop(this@AnchorAccessibilityService)
                        }
                        if (s.isSosLocked()) {
                            refreshImePackages()
                            ensureSosWatchdogRunning()
                        }
                    }
                }
                delay(2_000L)
            }
        }
        isRunning = true
        lastConnectedMillis = System.currentTimeMillis()
        PanicShakeService.stop(this)
    }

    override fun onUnbind(intent: Intent?): Boolean {
        isRunning = false
        if (instanceRef?.get() === this) instanceRef = null
        if (!UsageStatsHelper.isAccessibilityEnabled(this)) {
            GuardKeepAliveService.stop(this)
        }
        notifyGuardDisconnectedIfNeeded()
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        super.onDestroy()
        isRunning = false
        if (instanceRef?.get() === this) instanceRef = null
        updateShakeSensor(false)
        sosWatchdogJob?.cancel()
        hideShieldOverlay()
        hideFrictionOverlay()
        notifyGuardDisconnectedIfNeeded()
        scope.cancel()
    }

    private fun notifyGuardDisconnectedIfNeeded() {
        runCatching {
            if (!cachedSettings.hasCompletedOnboarding) return
            val openPi = PendingIntent.getActivity(
                this,
                GUARD_LOST_NOTIFICATION_ID,
                Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val nm = getSystemService(NOTIFICATION_SERVICE) as android.app.NotificationManager
            val n = androidx.core.app.NotificationCompat.Builder(this, AnchorApplication.CHANNEL_ALERTS)
                .setSmallIcon(com.anchor.app.R.drawable.ic_launcher_foreground)
                .setContentTitle("Anchor Guard Terputus!")
                .setContentText("Layanan penjaga dihentikan sistem HP. Ketuk untuk aktifkan ulang.")
                .setStyle(
                    androidx.core.app.NotificationCompat.BigTextStyle()
                        .bigText("Anchor Guard dihentikan oleh penghemat baterai / sistem HP sehingga blokir Play Store & browser tidak aktif. Ketuk untuk membuka Accessibility dan aktifkan ulang.")
                )
                .setPriority(androidx.core.app.NotificationCompat.PRIORITY_HIGH)
                .setContentIntent(openPi)
                .setAutoCancel(true)
                .build()
            nm.notify(GUARD_LOST_NOTIFICATION_ID, n)
        }
    }

    private fun updateShakeSensor(enabled: Boolean) {
        val sm = sensorManager ?: return
        val accel = accelerometer ?: return
        if (enabled && !shakeRegistered) {
            runCatching {
                // SENSOR_DELAY_UI (~15Hz) uses ~70% less CPU/battery than GAME (~50Hz),
                // preventing OEM battery managers (Infinix/Xiaomi/Oppo) from killing the service.
                sm.registerListener(this, accel, SensorManager.SENSOR_DELAY_UI)
                shakeRegistered = true
            }
        } else if (!enabled && shakeRegistered) {
            runCatching { sm.unregisterListener(this) }
            shakeRegistered = false
            shakeTimestamps.clear()
        }
    }

    override fun onSensorChanged(event: SensorEvent?) {
        event ?: return
        if (event.sensor.type != Sensor.TYPE_ACCELEROMETER) return
        val settings = cachedSettings
        if (!settings.panicShakeEnabled) return
        val now = System.currentTimeMillis()
        if (settings.isSosLocked(now)) return

        val x = event.values[0]
        val y = event.values[1]
        val z = event.values[2]
        val gForce = sqrt(x * x + y * y + z * z) / SensorManager.GRAVITY_EARTH
        if (gForce > SHAKE_G_THRESHOLD) {
            if (shakeTimestamps.isEmpty() || now - shakeTimestamps.last() > SHAKE_MIN_GAP_MS) {
                shakeTimestamps.addLast(now)
            }
            while (shakeTimestamps.isNotEmpty() && now - shakeTimestamps.first() > SHAKE_WINDOW_MS) {
                shakeTimestamps.removeFirst()
            }
            if (shakeTimestamps.size >= 3 && now - lastGlobalShakeTriggerMillis > 10_000L) {
                lastGlobalShakeTriggerMillis = now
                shakeTimestamps.clear()
                vibrateBrief()
                triggerAutoBlock(
                    pkg = packageName,
                    now = now,
                    title = "Panic Shake SOS",
                    note = "Dipicu dari goyangan cepat 3x"
                )
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        // No-op
    }

    private fun vibrateBrief() {
        runCatching {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (getSystemService(VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                getSystemService(VIBRATOR_SERVICE) as Vibrator
            }
            vibrator.vibrate(VibrationEffect.createOneShot(250L, VibrationEffect.DEFAULT_AMPLITUDE))
        }
    }

    /**
     * Continuously checks the foreground window every 450ms while SOS/Run lockout is active,
     * keeping the instant full-screen Accessibility Overlay shield up whenever the user is on
     * Home, Recents, Play Store, or any non-whitelisted app — and hiding it inside Anchor or
     * whitelisted apps like WhatsApp.
     */
    private fun ensureSosWatchdogRunning() {
        if (sosWatchdogJob?.isActive == true) return
        sosWatchdogJob = scope.launch {
            while (true) {
                val settings = cachedSettings
                val now = System.currentTimeMillis()
                if (!settings.isSosLocked(now)) {
                    hideShieldOverlay()
                    break
                }

                updateShieldTimer(settings.lockoutUntilMillis, now)

                val activePkg = rootInActiveWindow?.packageName?.toString()
                if (activePkg == packageName) {
                    hideShieldOverlay()
                } else if (!activePkg.isNullOrBlank() && !isSafeSystemOrIme(activePkg)) {
                    val allowed = when (settings.lockoutMode) {
                        LockoutMode.RUN -> settings.runWhitelist
                        else -> settings.sosWhitelist
                    }
                    if (activePkg in allowed) {
                        hideShieldOverlay()
                    } else {
                        showShieldOverlay(
                            untilMillis = settings.lockoutUntilMillis,
                            mode = settings.lockoutMode,
                            reason = "Akses terkunci sementara selama sesi SOS aktif."
                        )
                    }
                }
                delay(450L)
            }
        }
    }

    override fun onInterrupt() {
        // No-op
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        runCatching {
            handleAccessibilityEventSafe(event)
        }
    }

    private fun handleAccessibilityEventSafe(event: AccessibilityEvent?) {
        event ?: return
        lastConnectedMillis = System.currentTimeMillis()
        val pkg = event.packageName?.toString() ?: return
        if (pkg == packageName) {
            hideShieldOverlay()
            return
        }
        if (isSafeSystemOrIme(pkg)) return

        val settings = cachedSettings
        val now = System.currentTimeMillis()

        // 1. Hard Lock SOS / Run Mode
        if (settings.isSosLocked(now)) {
            ensureSosWatchdogRunning()
            val allowed = when (settings.lockoutMode) {
                LockoutMode.RUN -> settings.runWhitelist
                else -> settings.sosWhitelist
            }
            if (pkg in allowed) {
                hideShieldOverlay()
            } else {
                // If any Play Store / OEM app store is still open, attempt to cancel any active download
                if (isAppStorePackage(pkg)) {
                    tryCancelPlayStoreDownload(findWindowRootForPackage(pkg) ?: rootInActiveWindow)
                }
                showShieldOverlay(
                    untilMillis = settings.lockoutUntilMillis,
                    mode = settings.lockoutMode,
                    reason = "Aplikasi ini terkunci selama sesi SOS aktif."
                )
                forceReturnToLockout(pkg, now)
            }
            return
        }

        // 2. Anti-Bypass Anchor Settings (24/7 toggle OR Night Guard active)
        val nightActive = settings.isNightGuardActive(nowMillis = now)
        val pkgLower = pkg.lowercase()
        val isSettingsApp = pkgLower == "com.android.settings" ||
            pkgLower == "com.samsung.android.settings" ||
            pkgLower == "com.miui.securitycenter" ||
            pkgLower == "com.transsion.phonemaster" ||
            pkgLower == "com.transsion.settings" ||
            pkgLower == "com.coloros.safecenter" ||
            pkgLower == "com.oplus.safecenter" ||
            pkgLower == "com.iqoo.secure" ||
            pkgLower == "com.vivo.permissionmanager" ||
            pkgLower == "com.huawei.systemmanager" ||
            (pkgLower.endsWith(".settings") && pkg != packageName) ||
            pkgLower.contains("securitycenter") ||
            pkgLower.contains("safecenter") ||
            pkgLower.contains("phonemaster")
        if (isSettingsApp && (nightActive || (settings.alwaysProtectAppInfo && settings.nightGuardBypassUntilMillis <= now))) {
            val screenText = collectVisibleText(rootInActiveWindow).lowercase()
            val sensitiveWords = listOf(
                "accessibility", "aksesibilitas", "anchor", "app info",
                "info aplikasi", "uninstall", "hapus instalan", "force stop",
                "paksa berhenti", "device admin", "admin perangkat", "hapus data", "clear storage"
            )
            val protectsAnchor = screenText.contains("anchor") ||
                (nightActive && sensitiveWords.any { screenText.contains(it) })
            if (protectsAnchor && sensitiveWords.any { screenText.contains(it) }) {
                performGlobalAction(GLOBAL_ACTION_HOME)
                launchFriction(pkg, FrictionMode.NIGHT_GUARD_BYPASS, settings.frictionDelaySeconds, now)
                return
            }
        }
        if (nightActive && settings.nightGuardWhitelistOnly && pkg !in settings.sosWhitelist && !isLauncherPackage(pkg)) {
            launchFriction(pkg, FrictionMode.NIGHT_GUARD_BYPASS, settings.frictionDelaySeconds, now)
            return
        }

        // 3. Auto-Trigger URL, Search Bar, Incognito & Keyword Blocker in browsers (incl. Google Search app & OEM browsers)
        if (pkg in browserPackages && now - lastAutoBlockMillis > 3_500L) {
            if (settings.blockIncognito) {
                val visible = collectVisibleText(rootInActiveWindow, depth = 0, maxDepth = 5).lowercase()
                val incognitoPhrases = listOf(
                    "you’ve gone incognito", "you've gone incognito",
                    "anda dalam mode samaran", "mode samaran", "tab samaran baru",
                    "new incognito tab", "private browsing", "penjelajahan pribadi"
                )
                if (incognitoPhrases.any { visible.contains(it) }) {
                    triggerAutoBlock(
                        pkg = pkg,
                        now = now,
                        title = "Auto-Block Incognito",
                        note = "Mode Incognito / Tab Samaran diblokir di $pkg"
                    )
                    return
                }
            }

            val allTerms = (settings.blockedKeywords + settings.blockedPlayStoreKeywords)
                .map { it.trim().lowercase() }
                .filter { it.length >= 2 }
                .distinct()

            if (allTerms.isNotEmpty()) {
                val urlRaw = extractBrowserUrlText(rootInActiveWindow).orEmpty()
                val urlDecoded = decodeUrlSafely(urlRaw).replace('+', ' ')
                val eventText = event.text.joinToString(" ")
                val sourceText = event.source?.text?.toString().orEmpty()
                val editableText = collectEditableText(rootInActiveWindow)
                val combined = "$urlRaw $urlDecoded $eventText $sourceText $editableText".lowercase()

                if (combined.isNotBlank()) {
                    val matched = allTerms.firstOrNull { kw ->
                        // Check raw substring for domains/long terms (>=5 chars), strict word boundary for short words
                        if (kw.contains(".") || kw.length >= 5) {
                            combined.contains(kw)
                        } else {
                            Regex("(?<![a-z0-9])${Regex.escape(kw)}(?![a-z0-9])").containsMatchIn(combined)
                        }
                    }
                    if (matched != null) {
                        triggerAutoBlock(
                            pkg = pkg,
                            now = now,
                            title = "Auto-Block Browser ($matched)",
                            note = "Terdeteksi URL/pencarian \"$matched\" di $pkg"
                        )
                        return
                    }
                }
            }
        }

        // 3b. Auto-Trigger Play Store & OEM App Store Blocked App / Search Blocker (checks BOTH lists!)
        // - Blocks instantly (0ms) when the user TAPS a forbidden suggestion/card or Install button
        // - Blocks instantly when typing a forbidden keyword in the search bar
        // - Blocks search-result / listing / download screens (detecting exact/prefix action labels & metadata)
        // - Still ignores passive recent search-history items when the search box is simply opened & empty!
        if (isAppStorePackage(pkg) && now - lastAutoBlockMillis > 2_500L) {
            val allBlockedTerms = (settings.blockedPlayStoreKeywords + settings.blockedKeywords)
                .map { it.trim().lowercase() }
                .filter { it.length >= 2 }
                .distinct()
            if (allBlockedTerms.isNotEmpty()) {
                val storeRoot = findWindowRootForPackage(pkg) ?: rootInActiveWindow

                // 0) Instant 0ms intercept when tapping a forbidden item (e.g., tapping "michat" in history or "Install MiChat")
                if (event.eventType == AccessibilityEvent.TYPE_VIEW_CLICKED) {
                    val clickedText = buildString {
                        append(event.text.joinToString(" ")).append(' ')
                        event.contentDescription?.let { append(it).append(' ') }
                        event.source?.let { src ->
                            src.text?.let { append(it).append(' ') }
                            src.contentDescription?.let { append(it).append(' ') }
                            src.parent?.let { p ->
                                append(collectVisibleText(p, depth = 0, maxDepth = 2))
                            }
                        }
                    }.lowercase()
                    val matchedClick = if (clickedText.isNotBlank()) {
                        matchKeywordList(clickedText, allBlockedTerms)
                    } else null
                    if (matchedClick != null) {
                        triggerAutoBlock(
                            pkg = pkg,
                            now = now,
                            title = "Auto-Block Store ($matchedClick)",
                            note = "Percobaan membuka/install \"$matchedClick\" di $pkg langsung dicegah"
                        )
                        return
                    }
                }

                val editableText = collectEditableText(storeRoot, maxDepth = 20).lowercase()
                val eventText = if (event.eventType == AccessibilityEvent.TYPE_VIEW_TEXT_CHANGED) {
                    event.text.joinToString(" ").lowercase()
                } else ""
                val typedCombined = "$eventText $editableText".trim()

                // 1) Block immediately if the user is actively typing a forbidden word in the search bar
                val matchedTyped = if (typedCombined.isNotBlank()) {
                    matchKeywordList(typedCombined, allBlockedTerms)
                } else null

                if (matchedTyped != null) {
                    triggerAutoBlock(
                        pkg = pkg,
                        now = now,
                        title = "Auto-Block Store ($matchedTyped)",
                        note = "Terdeteksi pencarian \"$matchedTyped\" di $pkg"
                    )
                    return
                }

                // 2) Detect a real app-listing, search-results, or active-download screen WITHOUT falsely
                // locking on the Play Store Home / Browse feed (ads & recommended carousels often show
                // "Install", "TikTok", "Litmatch", "Slot", etc. right when opening Play Store!).
                // Throttle pure content-change full-tree scans to every 220ms so Play Store doesn't choke the binder;
                // taps (TYPE_VIEW_CLICKED) and typing (TYPE_VIEW_TEXT_CHANGED) stay 0ms instant above!
                if (event.eventType == AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED &&
                    now - lastStoreContentScanMillis < 220L
                ) {
                    return
                }
                lastStoreContentScanMillis = now

                val visibleText = collectVisibleText(storeRoot, depth = 0, maxDepth = 20, maxChars = 10000).lowercase()

                // Strong app-detail / listing page markers (excluded: generic "reviews"/"ulasan"/"star rating"
                // which can appear on Home feed cards & sponsored ads)
                val hasListingMeta = visibleText.contains("about this app") ||
                    visibleText.contains("tentang aplikasi ini") ||
                    visibleText.contains("ratings and reviews") ||
                    visibleText.contains("rating dan ulasan") ||
                    visibleText.contains("data safety") ||
                    visibleText.contains("keamanan data")

                val activeDownloadKeywords = listOf(
                    "cancel", "batal", "batalkan", "pending", "menunggu",
                    "downloading", "mengunduh", "installing", "menginstal"
                )
                val hasActiveDownload = hasMatchingActionNode(storeRoot, activeDownloadKeywords, maxDepth = 20) ||
                    visibleText.contains("pending...") || visibleText.contains("menunggu...")

                val isStoreHomeOrBrowseFeed = visibleText.contains("for you") ||
                    visibleText.contains("untuk anda") ||
                    visibleText.contains("top charts") ||
                    visibleText.contains("tangga teratas") ||
                    visibleText.contains("editors' choice") ||
                    visibleText.contains("pilihan editor") ||
                    visibleText.contains("top free") ||
                    visibleText.contains("gratis teratas") ||
                    visibleText.contains("recommended for you") ||
                    visibleText.contains("disarankan untuk anda")

                // Only skip passive Home feed scan when NOT on an app listing and NOT actively downloading.
                // Taps (step 0) and search typing (step 1) still block at 0ms even from the Home screen!
                if (isStoreHomeOrBrowseFeed && !hasListingMeta && !hasActiveDownload) {
                    return
                }

                val actionKeywords = listOf(
                    "install", "instal", "download", "unduh",
                    "cancel", "batal", "batalkan", "uninstall", "uninstal",
                    "pending", "menunggu"
                )
                val hasStoreAction = hasActiveDownload || hasMatchingActionNode(storeRoot, actionKeywords, maxDepth = 20)

                if (hasActiveDownload || hasListingMeta || (hasStoreAction && editableText.isNotBlank())) {
                    val matchedPage = matchKeywordList(visibleText, allBlockedTerms)
                    if (matchedPage != null) {
                        triggerAutoBlock(
                            pkg = pkg,
                            now = now,
                            title = "Auto-Block Store ($matchedPage)",
                            note = "Terdeteksi halaman/hasil aplikasi \"$matchedPage\" di $pkg"
                        )
                        return
                    }
                }
            }
        }

        // 3c. Sideload APK Installer Blocker (checks BOTH lists with deep tree scan)
        if (isPackageInstallerPackage(pkg) && now - lastAutoBlockMillis > 3_000L) {
            val allBlockedTerms = (settings.blockedPlayStoreKeywords + settings.blockedKeywords)
                .map { it.trim().lowercase() }
                .filter { it.length >= 2 }
                .distinct()
            if (allBlockedTerms.isNotEmpty()) {
                val screenText = collectVisibleText(rootInActiveWindow, depth = 0, maxDepth = 14).lowercase()
                if (screenText.isNotBlank()) {
                    val matched = matchKeywordList(screenText, allBlockedTerms)
                    if (matched != null) {
                        triggerAutoBlock(
                            pkg = pkg,
                            now = now,
                            title = "Auto-Block APK Installer ($matched)",
                            note = "Percobaan instal APK \"$matched\" dari luar Play Store diblokir"
                        )
                        return
                    }
                }
            }
        }

        // 3d. Search-Query Blocker inside YouTube, X, Telegram, Reddit
        if (pkg in searchMonitoredPackages && now - lastAutoBlockMillis > 3_500L) {
            val eventText = event.text.joinToString(" ")
            val sourceText = event.source?.text?.toString().orEmpty()
            val editableText = collectEditableText(rootInActiveWindow)
            val combined = "$eventText $sourceText $editableText".lowercase()
            if (combined.isNotBlank()) {
                val allTerms = (settings.blockedKeywords + settings.blockedPlayStoreKeywords).distinct()
                val matched = matchKeywordList(combined, allTerms)
                if (matched != null) {
                    triggerAutoBlock(
                        pkg = pkg,
                        now = now,
                        title = "Auto-Block Search ($matched)",
                        note = "Kata kunci pencarian \"$matched\" terdeteksi di $pkg"
                    )
                    return
                }
            }
        }

        // Only apply window-change locks for app openings
        if (event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        if (isLauncherPackage(pkg)) return

        // 3e. Block already-installed forbidden apps (package name or label matches either blocked list)
        val allInstallBlocked = (settings.blockedPlayStoreKeywords + settings.blockedKeywords)
            .map { it.trim().lowercase() }
            .filter { it.length >= 2 }
            .distinct()
        if (allInstallBlocked.isNotEmpty() &&
            pkg !in settings.sosWhitelist &&
            pkg !in browserPackages &&
            pkg !in appStorePackages &&
            pkg !in packageInstallerPackages &&
            now - lastAutoBlockMillis > 3_000L
        ) {
            val appLabel = runCatching {
                val info = packageManager.getApplicationInfo(pkg, 0)
                packageManager.getApplicationLabel(info).toString().lowercase()
            }.getOrDefault("")
            val identity = "${pkg.lowercase()} $appLabel"
            val matchedApp = matchKeywordList(identity, allInstallBlocked)
            if (matchedApp != null) {
                triggerAutoBlock(
                    pkg = pkg,
                    now = now,
                    title = "Auto-Block App Terpasang ($matchedApp)",
                    note = "Aplikasi \"$appLabel\" masuk daftar blokir Anchor."
                )
                return
            }
        }

        // 4. Focus Session Soft Lock
        if (settings.focusSessionActive && settings.focusSessionEndMillis > now &&
            (settings.focusSessionMode == FocusSessionMode.FOCUS ||
                settings.focusSessionMode == FocusSessionMode.ANTI_MAGER ||
                settings.focusSessionMode == FocusSessionMode.RUN_PREP)
        ) {
            val allowed = if (settings.focusSessionMode == FocusSessionMode.RUN_PREP) {
                settings.runWhitelist
            } else {
                settings.focusWhitelist
            }
            if (pkg !in allowed) {
                scope.launch {
                    val app = applicationContext as AnchorApplication
                    if (!app.lockoutManager.hasTemporaryAppPass(pkg)) {
                        launchFriction(pkg, FrictionMode.FOCUS_LOCK, settings.frictionDelaySeconds, now)
                    }
                }
                return
            }
        }

        // 5. Screen Time Budget & Delay / Friction Screen for Trigger Apps
        if (pkg in settings.triggerApps) {
            val app = applicationContext as AnchorApplication
            scope.launch {
                val budgetMin = settings.appDailyBudgets[pkg]
                if (budgetMin != null && budgetMin > 0 && UsageStatsHelper.hasUsageStatsPermission(this@AnchorAccessibilityService)) {
                    val usedMin = UsageStatsHelper.getTodayUsageMinutes(this@AnchorAccessibilityService, pkg)
                    if (usedMin >= budgetMin && !app.lockoutManager.hasBudgetBypass(pkg)) {
                        launchFriction(pkg, FrictionMode.BUDGET_EXCEEDED, settings.frictionDelaySeconds, now)
                        return@launch
                    }
                }
                if (settings.frictionEnabled && !app.lockoutManager.hasTemporaryAppPass(pkg)) {
                    launchFriction(pkg, FrictionMode.DELAY, settings.frictionDelaySeconds, now)
                }
            }
        }
    }

    private fun triggerAutoBlock(pkg: String, now: Long, title: String, note: String) {
        lastAutoBlockMillis = now

        // 1. Try cancelling any active Play Store / app store download (reads real store window even under overlay!)
        val isStore = isAppStorePackage(pkg)
        if (isStore) {
            tryCancelPlayStoreDownload(findWindowRootForPackage(pkg) ?: rootInActiveWindow)
            scope.launch {
                for (waitMs in listOf(250L, 350L, 500L)) {
                    delay(waitMs)
                    tryCancelPlayStoreDownload(findWindowRootForPackage(pkg) ?: rootInActiveWindow)
                }
            }
        } else if (pkg in browserPackages) {
            performGlobalAction(GLOBAL_ACTION_BACK)
            scope.launch {
                delay(180L)
                performGlobalAction(GLOBAL_ACTION_BACK)
            }
        }

        // 2. Update cachedSettings SYNCHRONOUSLY in memory so watchdog/events lock immediately
        val mins = cachedSettings.lockoutDurationMinutes
        val until = System.currentTimeMillis() + mins * 60_000L
        cachedSettings = cachedSettings.copy(
            lockoutUntilMillis = until,
            lockoutMode = LockoutMode.SOS
        )

        // 3. Immediately display impenetrable full-screen TYPE_ACCESSIBILITY_OVERLAY shield (0ms!)
        showShieldOverlay(
            untilMillis = until,
            mode = LockoutMode.SOS,
            reason = note
        )
        ensureSosWatchdogRunning()

        // 4. Persist to DataStore + Trigger Journal and also try bringing LockoutActivity forward
        // For app stores, wait briefly behind the 0ms shield so tryCancelPlayStoreDownload can tap Cancel
        // before LockoutActivity pushes Play Store into the background.
        val app = applicationContext as AnchorApplication
        scope.launch {
            app.lockoutManager.startSosLockout(mins, mode = LockoutMode.SOS, untilOverrideMillis = until)
            app.repository.logTrigger(trigger = title, note = note, isRelapse = false)
            if (isStore) delay(650L)
            forceReturnToLockout(pkg, System.currentTimeMillis(), bypassThrottle = true, untilOverride = until)
        }
    }

    /**
     * Attempts to tap "Cancel" / "Batal" / "Stop" buttons inside Google Play Store when a blocked
     * app download is detected so the download does not continue silently in the background.
     */
    private fun findWindowRootForPackage(targetPkg: String): AccessibilityNodeInfo? {
        return runCatching {
            windows?.firstOrNull { it.root?.packageName?.toString() == targetPkg }?.root
        }.getOrNull()
    }

    private fun hasMatchingActionNode(
        node: AccessibilityNodeInfo?,
        prefixes: List<String>,
        depth: Int = 0,
        maxDepth: Int = 20,
        visited: IntArray = IntArray(1),
        maxNodes: Int = 350
    ): Boolean {
        if (node == null || depth > maxDepth || visited[0] >= maxNodes) return false
        visited[0]++
        val t = node.text?.toString()?.trim()?.lowercase().orEmpty()
        val d = node.contentDescription?.toString()?.trim()?.lowercase().orEmpty()
        if (t.isNotEmpty() && prefixes.any { t == it || t.startsWith("$it ") }) return true
        if (d.isNotEmpty() && prefixes.any { d == it || d.startsWith("$it ") }) return true
        for (i in 0 until node.childCount) {
            if (visited[0] >= maxNodes) break
            if (hasMatchingActionNode(node.getChild(i), prefixes, depth + 1, maxDepth, visited, maxNodes)) return true
        }
        return false
    }

    private fun tryCancelPlayStoreDownload(root: AccessibilityNodeInfo?, depth: Int = 0): Boolean {
        if (root == null || depth > 22) return false
        val cancelExact = setOf("cancel", "batal", "batalkan", "stop", "hentikan", "berhenti")
        val text = root.text?.toString()?.trim()?.lowercase().orEmpty()
        val desc = root.contentDescription?.toString()?.trim()?.lowercase().orEmpty()
        val isCancelMatch = text in cancelExact ||
            text.startsWith("cancel ") ||
            text.startsWith("batal ") ||
            text.startsWith("batalkan") ||
            desc in cancelExact ||
            desc.contains("cancel ") ||
            desc.contains("batal ") ||
            desc.contains("batalkan")

        if (isCancelMatch) {
            var target: AccessibilityNodeInfo? = root
            repeat(5) {
                if (target != null && target!!.isClickable) {
                    return target!!.performAction(AccessibilityNodeInfo.ACTION_CLICK)
                }
                target = target?.parent
            }
        }
        for (i in 0 until root.childCount) {
            if (tryCancelPlayStoreDownload(root.getChild(i), depth + 1)) return true
        }
        return false
    }

    private fun dp(value: Int): Int =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value.toFloat(), resources.displayMetrics).toInt()

    private fun showShieldOverlay(untilMillis: Long, mode: String, reason: String) {
        if (shieldOverlay != null) {
            shieldReasonText?.text = reason
            updateShieldTimer(untilMillis, System.currentTimeMillis())
            return
        }
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(Color.parseColor("#F4F7F6"))
            setPadding(dp(28), dp(48), dp(28), dp(48))
        }

        val badge = TextView(this).apply {
            text = if (mode == LockoutMode.RUN) "MODE LARI AKTIF" else "SOS HARD LOCK AKTIF"
            setTextColor(Color.parseColor(if (mode == LockoutMode.RUN) "#2A8C7A" else "#C94A4A"))
            textSize = 12f
            typeface = Typeface.DEFAULT_BOLD
            letterSpacing = 0.14f
            gravity = Gravity.CENTER
        }

        val timer = TextView(this).apply {
            setTextColor(Color.parseColor("#172226"))
            textSize = 54f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(0, dp(10), 0, dp(10))
        }
        shieldTimerText = timer

        val reasonTv = TextView(this).apply {
            text = reason
            setTextColor(Color.parseColor("#52626A"))
            textSize = 15f
            gravity = Gravity.CENTER
            setPadding(0, dp(4), 0, dp(28))
        }
        shieldReasonText = reasonTv

        val btnBg = GradientDrawable().apply {
            setColor(Color.parseColor("#2A8C7A"))
            cornerRadius = dp(16).toFloat()
        }
        val openBtn = Button(this).apply {
            text = if (mode == LockoutMode.RUN) "Kembali ke Mode Lari" else "Buka Layar Dzikir & Lockout"
            setTextColor(Color.WHITE)
            background = btnBg
            textSize = 15f
            typeface = Typeface.DEFAULT_BOLD
            isAllCaps = false
            setPadding(dp(24), dp(14), dp(24), dp(14))
            setOnClickListener {
                // Direct user tap inside Accessibility Overlay ALWAYS bypasses Android BAL limits!
                val intent = Intent(this@AnchorAccessibilityService, LockoutActivity::class.java).apply {
                    addFlags(
                        Intent.FLAG_ACTIVITY_NEW_TASK or
                            Intent.FLAG_ACTIVITY_SINGLE_TOP or
                            Intent.FLAG_ACTIVITY_CLEAR_TOP or
                            Intent.FLAG_ACTIVITY_REORDER_TO_FRONT
                    )
                    putExtra(LockoutActivity.EXTRA_LOCKOUT_UNTIL, cachedSettings.lockoutUntilMillis)
                    putExtra(LockoutActivity.EXTRA_LOCKOUT_MODE, cachedSettings.lockoutMode)
                }
                hideShieldOverlay()
                runCatching { startActivity(intent) }
            }
        }

        container.addView(badge)
        container.addView(timer)
        container.addView(reasonTv)
        container.addView(
            openBtn,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        )

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON,
            PixelFormat.OPAQUE
        )

        runCatching {
            windowManager?.addView(container, params)
            shieldOverlay = container
            updateShieldTimer(untilMillis, System.currentTimeMillis())
        }
    }

    private fun updateShieldTimer(untilMillis: Long, now: Long) {
        val leftSec = (((untilMillis - now).coerceAtLeast(0L) + 999L) / 1000L).toInt()
        val m = leftSec / 60
        val s = leftSec % 60
        shieldTimerText?.text = "${m.toString().padStart(2, '0')}:${s.toString().padStart(2, '0')}"
    }

    private fun hideShieldOverlay() {
        shieldOverlay?.let { view ->
            runCatching { windowManager?.removeView(view) }
            shieldOverlay = null
            shieldTimerText = null
            shieldReasonText = null
        }
    }

    private fun matchKeywordList(textLower: String, keywords: List<String>): String? {
        return keywords.firstOrNull { raw ->
            val kw = raw.trim().lowercase()
            if (kw.length < 2) false
            else if (kw.contains(".") || kw.length >= 5) textLower.contains(kw)
            else Regex("(?<![a-z0-9])${Regex.escape(kw)}(?![a-z0-9])").containsMatchIn(textLower)
        }
    }

    private fun decodeUrlSafely(raw: String): String {
        if (raw.isBlank()) return ""
        return runCatching { URLDecoder.decode(raw, "UTF-8") }.getOrDefault(raw)
    }

    private fun collectEditableText(
        node: AccessibilityNodeInfo?,
        depth: Int = 0,
        maxDepth: Int = 10,
        sb: StringBuilder = StringBuilder(),
        visited: IntArray = IntArray(1),
        maxNodes: Int = 250
    ): String {
        if (node == null || depth > maxDepth || sb.length > 2000 || visited[0] >= maxNodes) {
            return if (depth == 0) sb.toString() else ""
        }
        visited[0]++
        if (node.isEditable || node.className?.toString()?.contains("EditText", ignoreCase = true) == true) {
            node.text?.let { sb.append(it).append(' ') }
        }
        for (i in 0 until node.childCount) {
            if (sb.length > 2000 || visited[0] >= maxNodes) break
            collectEditableText(node.getChild(i), depth + 1, maxDepth, sb, visited, maxNodes)
        }
        return if (depth == 0) sb.toString() else ""
    }

    private fun forceReturnToLockout(
        pkg: String,
        now: Long,
        bypassThrottle: Boolean = false,
        untilOverride: Long? = null
    ) {
        if (!bypassThrottle && pkg == lastInterceptPkg && now - lastInterceptMillis < 550L) return
        lastInterceptPkg = pkg
        lastInterceptMillis = now
        val intent = Intent(this, LockoutActivity::class.java).apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_REORDER_TO_FRONT
            )
            putExtra(LockoutActivity.EXTRA_LOCKOUT_UNTIL, untilOverride ?: cachedSettings.lockoutUntilMillis)
            putExtra(
                LockoutActivity.EXTRA_LOCKOUT_MODE,
                if (untilOverride != null) LockoutMode.SOS else cachedSettings.lockoutMode
            )
        }
        // Use PendingIntent with background-activity-start exemption to bypass Android's 5s Home cooldown
        val pi = PendingIntent.getActivity(
            this,
            9901,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                val bgMode = if (Build.VERSION.SDK_INT >= 36) {
                    ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOW_ALWAYS
                } else {
                    @Suppress("DEPRECATION")
                    ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED
                }
                val opts = ActivityOptions.makeBasic()
                    .setPendingIntentBackgroundActivityStartMode(bgMode)
                pi.send(this, 0, null, null, null, null, opts.toBundle())
            } else {
                pi.send()
            }
        }.onFailure {
            runCatching { startActivity(intent) }
        }
    }

    private fun launchFriction(pkg: String, mode: String, delaySeconds: Int, now: Long) {
        if (pkg == lastInterceptPkg && now - lastInterceptMillis < 1500L) return
        lastInterceptPkg = pkg
        lastInterceptMillis = now
        if (mode == FrictionMode.DELAY) {
            showFrictionOverlay(pkg, delaySeconds.coerceIn(5, 30))
            return
        }
        val intent = Intent(this, FrictionActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            putExtra(FrictionActivity.EXTRA_TARGET_PACKAGE, pkg)
            putExtra(FrictionActivity.EXTRA_MODE, mode)
            putExtra(FrictionActivity.EXTRA_DELAY_SECONDS, delaySeconds)
        }
        runCatching { startActivity(intent) }
    }

    private fun showFrictionOverlay(pkg: String, delaySeconds: Int) {
        hideFrictionOverlay()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        val appLabel = runCatching {
            val info = packageManager.getApplicationInfo(pkg, 0)
            packageManager.getApplicationLabel(info).toString()
        }.getOrDefault("aplikasi ini")

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(Color.parseColor("#F4F7F6"))
            setPadding(dp(28), dp(48), dp(28), dp(48))
        }
        val titleTv = TextView(this).apply {
            text = "Yakin mau buka $appLabel?"
            setTextColor(Color.parseColor("#172226"))
            textSize = 22f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        }
        val subTv = TextView(this).apply {
            text = "Atau lagi bosan dan capek doang? Tarik napas pelan dulu."
            setTextColor(Color.parseColor("#52626A"))
            textSize = 14f
            gravity = Gravity.CENTER
            setPadding(0, dp(8), 0, dp(22))
        }
        val countTv = TextView(this).apply {
            text = "$delaySeconds"
            setTextColor(Color.parseColor("#B87A24"))
            textSize = 62f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(0, dp(6), 0, dp(28))
        }
        val cancelBtn = Button(this).apply {
            text = "Tidak jadi, kembali"
            setTextColor(Color.WHITE)
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#2A8C7A"))
                cornerRadius = dp(14).toFloat()
            }
            isAllCaps = false
            textSize = 15f
            typeface = Typeface.DEFAULT_BOLD
            setPadding(dp(20), dp(14), dp(20), dp(14))
            setOnClickListener {
                hideFrictionOverlay()
                performGlobalAction(GLOBAL_ACTION_HOME)
            }
        }
        val passMins = cachedSettings.frictionPassMinutes.coerceIn(1, 180)
        val proceedBtn = Button(this).apply {
            text = "Tunggu $delaySeconds detik..."
            isEnabled = false
            alpha = 0.5f
            setTextColor(Color.parseColor("#172226"))
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#FFFFFF"))
                setStroke(dp(1), Color.parseColor("#D6E0DD"))
                cornerRadius = dp(14).toFloat()
            }
            isAllCaps = false
            textSize = 14f
            setPadding(dp(20), dp(12), dp(20), dp(12))
            setOnClickListener {
                val app = applicationContext as AnchorApplication
                scope.launch { app.lockoutManager.grantTemporaryAppPass(pkg, passMins) }
                hideFrictionOverlay()
            }
        }

        container.addView(titleTv)
        container.addView(subTv)
        container.addView(countTv)
        container.addView(cancelBtn, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        val spacer = View(this)
        container.addView(spacer, LinearLayout.LayoutParams(1, dp(10)))
        container.addView(proceedBtn, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.OPAQUE
        )
        runCatching {
            windowManager?.addView(container, params)
            frictionOverlay = container
            frictionCountdownJob = scope.launch {
                for (left in delaySeconds downTo 1) {
                    countTv.text = "$left"
                    proceedBtn.text = "Tunggu $left detik..."
                    delay(1000L)
                }
                countTv.text = "✓"
                countTv.setTextColor(Color.parseColor("#2A8C7A"))
                proceedBtn.isEnabled = true
                proceedBtn.alpha = 1f
                proceedBtn.text = "Tetap buka ($passMins menit)"
            }
        }
    }

    private fun hideFrictionOverlay() {
        frictionCountdownJob?.cancel()
        frictionCountdownJob = null
        frictionOverlay?.let { view ->
            runCatching { windowManager?.removeView(view) }
            frictionOverlay = null
        }
    }

    private fun extractBrowserUrlText(root: AccessibilityNodeInfo?): String? {
        root ?: return null
        for (viewId in browserUrlBarIds) {
            val nodes = root.findAccessibilityNodeInfosByViewId(viewId)
            if (!nodes.isNullOrEmpty()) {
                for (n in nodes) {
                    val t = n.text?.toString()
                    if (!t.isNullOrBlank()) return t
                }
            }
        }
        return null
    }

    private fun collectVisibleText(
        node: AccessibilityNodeInfo?,
        depth: Int = 0,
        maxDepth: Int = 5,
        maxChars: Int = 6000,
        sb: StringBuilder = StringBuilder(),
        visited: IntArray = IntArray(1),
        maxNodes: Int = 350
    ): String {
        if (node == null || depth > maxDepth || sb.length > maxChars || visited[0] >= maxNodes) {
            return if (depth == 0) sb.toString() else ""
        }
        visited[0]++
        node.text?.let { sb.append(it).append(' ') }
        node.contentDescription?.let { sb.append(it).append(' ') }
        for (i in 0 until node.childCount) {
            if (sb.length > maxChars || visited[0] >= maxNodes) break
            collectVisibleText(node.getChild(i), depth + 1, maxDepth, maxChars, sb, visited, maxNodes)
        }
        return if (depth == 0) sb.toString() else ""
    }

    private fun isLauncherPackage(pkg: String): Boolean {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val res = packageManager.resolveActivity(intent, 0)
        return res?.activityInfo?.packageName == pkg
    }

    companion object {
        const val GUARD_LOST_NOTIFICATION_ID = 4199
        private const val SHAKE_G_THRESHOLD = 2.3f
        private const val SHAKE_MIN_GAP_MS = 280L
        private const val SHAKE_WINDOW_MS = 2_400L

        @Volatile
        var isRunning: Boolean = false

        @Volatile
        var lastConnectedMillis: Long = 0L

        @Volatile
        var lastGlobalShakeTriggerMillis: Long = 0L

        @Volatile
        private var instanceRef: WeakReference<AnchorAccessibilityService>? = null

        fun triggerSosFromExternal(title: String, note: String): Boolean {
            val svc = instanceRef?.get() ?: return false
            val now = System.currentTimeMillis()
            svc.scope.launch {
                svc.triggerAutoBlock(
                    pkg = svc.packageName,
                    now = now,
                    title = title,
                    note = note
                )
            }
            return true
        }
    }
}
