package com.anchor.app.ui.screens

import android.content.Context
import android.content.Intent
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.lifecycleScope
import coil.compose.AsyncImage
import com.anchor.app.AnchorApplication
import com.anchor.app.data.local.AnchorSettings
import com.anchor.app.data.local.LockoutMode
import com.anchor.app.service.CompanionChatEngine
import com.anchor.app.service.VoiceNoteManager
import com.anchor.app.ui.components.formatDurationMMSS
import com.anchor.app.ui.theme.AnchorColors
import com.anchor.app.ui.theme.AnchorTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File

class LockoutActivity : ComponentActivity(), SensorEventListener {

    private lateinit var voiceManager: VoiceNoteManager
    private var sensorManager: SensorManager? = null
    private var stepDetector: Sensor? = null
    private var stepCounter: Sensor? = null
    private var initialCounterSteps: Float? = null

    private val stepsWalked = mutableIntStateOf(0)
    private var isCompleted = false

    private val extraLockoutUntil = mutableLongStateOf(0L)
    private val extraLockoutMode = mutableStateOf<String?>(null)

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val until = intent.getLongExtra(EXTRA_LOCKOUT_UNTIL, 0L)
        if (until > 0L) extraLockoutUntil.longValue = until
        intent.getStringExtra(EXTRA_LOCKOUT_MODE)?.let { extraLockoutMode.value = it }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        extraLockoutUntil.longValue = intent.getLongExtra(EXTRA_LOCKOUT_UNTIL, 0L)
        extraLockoutMode.value = intent.getStringExtra(EXTRA_LOCKOUT_MODE)

        voiceManager = VoiceNoteManager(this)
        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        stepDetector = sensorManager?.getDefaultSensor(Sensor.TYPE_STEP_DETECTOR)
        stepCounter = sensorManager?.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)

        // Block back button while lockout is active
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (isCompleted) finish()
            }
        })

        val app = application as AnchorApplication

        setContent {
            AnchorTheme {
                val loadedSettings by app.lockoutManager.settingsFlow.collectAsState(initial = null)
                val settings = loadedSettings
                val effectiveUntil = maxOf(
                    settings?.lockoutUntilMillis ?: 0L,
                    extraLockoutUntil.longValue
                )
                val effectiveMode = when {
                    settings != null && settings.lockoutUntilMillis > 0L -> settings.lockoutMode
                    else -> extraLockoutMode.value ?: LockoutMode.SOS
                }

                var remainingSec by remember {
                    val initLeft = (effectiveUntil - System.currentTimeMillis()).coerceAtLeast(0L)
                    mutableIntStateOf(((initLeft + 999L) / 1000L).toInt())
                }
                var isPlayingVoice by remember { mutableStateOf(false) }

                // Persist dzikir completion per SOS lockout session so returning from whitelisted apps skips it
                val dzikirPrefs = remember { getSharedPreferences("anchor_dzikir_state", Context.MODE_PRIVATE) }
                var dzikirDoneForUntil by remember {
                    mutableLongStateOf(dzikirPrefs.getLong("completed_until", 0L))
                }
                val needsDzikir = effectiveMode != LockoutMode.RUN &&
                    effectiveUntil > System.currentTimeMillis() &&
                    dzikirDoneForUntil != effectiveUntil

                val randomNote = remember(settings?.selfNotes) {
                    (settings?.selfNotes ?: AnchorSettings.DEFAULT_SELF_NOTES).randomOrNull()
                        ?: "Tarik napas pelan. Dorongan ini cuma lewat sebentar."
                }

                // Wait until DataStore emits OR an explicit intent deadline is present before closing
                LaunchedEffect(settings, effectiveUntil) {
                    if (settings == null && extraLockoutUntil.longValue <= System.currentTimeMillis()) {
                        return@LaunchedEffect
                    }
                    while (true) {
                        val leftMs = effectiveUntil - System.currentTimeMillis()
                        if (leftMs <= 0L) {
                            remainingSec = 0
                            if (settings != null && settings.lockoutUntilMillis > 0L) {
                                app.lockoutManager.clearLockout()
                            }
                            isCompleted = true
                            finish()
                            break
                        }
                        remainingSec = ((leftMs + 999L) / 1000L).toInt()
                        delay(500L)
                    }
                }

                // Register step sensor if mini-quest enabled
                val miniQuestOn = settings?.miniQuestStepsEnabled ?: false
                val stepTarget = settings?.miniQuestStepTarget ?: 50
                DisposableEffect(miniQuestOn) {
                    if (miniQuestOn) {
                        val chosen = stepDetector ?: stepCounter
                        chosen?.let {
                            sensorManager?.registerListener(this@LockoutActivity, it, SensorManager.SENSOR_DELAY_UI)
                        }
                    }
                    onDispose {
                        sensorManager?.unregisterListener(this@LockoutActivity)
                    }
                }

                // Check step quest unlock
                LaunchedEffect(stepsWalked.intValue, stepTarget, miniQuestOn) {
                    if (miniQuestOn && stepsWalked.intValue >= stepTarget) {
                        app.lockoutManager.clearLockout()
                        app.repository.awardXp("Mini-Quest 50 Langkah Selesai", 30)
                        isCompleted = true
                        finish()
                    }
                }

                val allowedPackages = remember(effectiveMode, settings?.sosWhitelist, settings?.runWhitelist) {
                    val base = if (effectiveMode == LockoutMode.RUN) {
                        settings?.runWhitelist ?: AnchorSettings.DEFAULT_RUN_WHITELIST
                    } else {
                        settings?.sosWhitelist ?: AnchorSettings.DEFAULT_SOS_WHITELIST
                    }
                    base.toList()
                }

                AnimatedContent(
                    targetState = needsDzikir,
                    transitionSpec = {
                        (fadeIn(tween(500, easing = FastOutSlowInEasing)) +
                            slideInVertically(tween(500, easing = FastOutSlowInEasing)) { it / 12 } +
                            scaleIn(initialScale = 0.96f, animationSpec = tween(500))) togetherWith
                            (fadeOut(tween(350)) + slideOutVertically(tween(350)) { -it / 16 })
                    },
                    label = "dzikirToLockout"
                ) { showDzikir ->
                    if (showDzikir) {
                        DzikirGateScreen(
                            remainingSeconds = remainingSec,
                            cooldownEnabled = settings?.dzikirCooldownEnabled ?: true,
                            soundEnabledInitial = settings?.dzikirSoundEnabled ?: true,
                            onToggleSound = { enabled ->
                                lifecycleScope.launch {
                                    app.lockoutManager.updateSettings { it.copy(dzikirSoundEnabled = enabled) }
                                }
                            },
                            onCompleted = {
                                dzikirPrefs.edit().putLong("completed_until", effectiveUntil).apply()
                                dzikirDoneForUntil = effectiveUntil
                                lifecycleScope.launch {
                                    app.repository.logDzikirSession(source = "SOS")
                                }
                            }
                        )
                    } else {
                        var showCompanionInLockout by remember { mutableStateOf(false) }
                        var isSendingCompanion by remember { mutableStateOf(false) }
                        val companionMessages by app.repository.companionMessagesFlow.collectAsState(initial = emptyList())
                        val cleanDaysNow = remember(settings?.streakStartMillis) {
                            val start = settings?.streakStartMillis ?: System.currentTimeMillis()
                            ((System.currentTimeMillis() - start).coerceAtLeast(0L)) / 86_400_000L
                        }

                        if (showCompanionInLockout && settings != null) {
                            LaunchedEffect(Unit) {
                                val lastMsg = companionMessages.lastOrNull()
                                val recentEnough = lastMsg != null &&
                                    lastMsg.contextTag == "SOS Lockout" &&
                                    (System.currentTimeMillis() - lastMsg.createdAt) < 120_000L
                                if (!recentEnough) {
                                    val opener = CompanionChatEngine.buildLockoutOpener(
                                        settings = settings!!,
                                        cleanDays = cleanDaysNow,
                                        lockoutContext = "SOS Lockout aktif"
                                    )
                                    app.repository.addCompanionMessage(
                                        role = "assistant",
                                        content = opener,
                                        modeLabel = if (settings!!.companionApiKey.isNotBlank()) "Pembuka" else "Offline",
                                        contextTag = "SOS Lockout"
                                    )
                                }
                            }
                            CompanionChatScreen(
                                settings = settings!!,
                                messages = companionMessages,
                                isSending = isSendingCompanion,
                                isLockoutOverlay = true,
                                onClose = { showCompanionInLockout = false },
                                onOpenSettings = null,
                                onSendMessage = { msg ->
                                    if (!isSendingCompanion) {
                                        isSendingCompanion = true
                                        lifecycleScope.launch {
                                            try {
                                                val s = app.lockoutManager.getSettings()
                                                val recent = app.repository.getRecentCompanionMessages(10)
                                                app.repository.addCompanionMessage("user", msg, "User", "SOS Lockout")
                                                val reply = CompanionChatEngine.reply(
                                                    settings = s,
                                                    userMessage = msg,
                                                    history = recent,
                                                    cleanDays = cleanDaysNow,
                                                    energyPercent = null,
                                                    contextTag = "SOS Lockout",
                                                    lockoutReason = "User baru saja masuk ke SOS Hard Lock"
                                                )
                                                app.repository.addCompanionMessage("assistant", reply.text, reply.modeLabel, "SOS Lockout")
                                            } finally {
                                                isSendingCompanion = false
                                            }
                                        }
                                    }
                                },
                                onSummarizeToJournal = { asMemory ->
                                    lifecycleScope.launch {
                                        val s = app.lockoutManager.getSettings()
                                        val recent = app.repository.getRecentCompanionMessages(12)
                                        val summary = CompanionChatEngine.summarizeChat(s, recent, asMemory)
                                        if (asMemory) {
                                            app.repository.addMemory(summary, null)
                                        } else {
                                            app.repository.logTrigger("Curhat Lockout (${s.companionName})", summary, isRelapse = false)
                                        }
                                    }
                                },
                                onClearHistory = {
                                    lifecycleScope.launch { app.repository.clearCompanionMessages() }
                                }
                            )
                        } else {
                            LockoutScreenContent(
                                remainingSeconds = remainingSec,
                                isRunMode = effectiveMode == LockoutMode.RUN,
                                photoPath = settings?.lovedOnePhotoPath,
                                promiseText = randomNote,
                                voiceNotePath = settings?.voiceNotePath,
                                autoPlayVoiceNote = settings?.autoPlayVoiceNote ?: false,
                                isPlayingVoice = isPlayingVoice,
                                companionName = settings?.companionName ?: "Mentor Anchor",
                                dopamineMenu = settings?.dopamineMenu ?: AnchorSettings.DEFAULT_DOPAMINE_MENU,
                                onCompleteDopamine = { action ->
                                    lifecycleScope.launch {
                                        app.repository.awardXp("Dopamine Menu: $action", 15)
                                    }
                                },
                                onOpenCompanion = { showCompanionInLockout = true },
                                onToggleVoice = {
                                    val path = settings?.voiceNotePath ?: return@LockoutScreenContent
                                    if (isPlayingVoice) {
                                        voiceManager.stopPlaying()
                                        isPlayingVoice = false
                                    } else {
                                        isPlayingVoice = true
                                        voiceManager.play(path) { isPlayingVoice = false }
                                    }
                                },
                                onStartAutoVoice = {
                                    val path = settings?.voiceNotePath
                                    if (!path.isNullOrBlank() && File(path).exists() && !isPlayingVoice) {
                                        isPlayingVoice = true
                                        voiceManager.play(path) { isPlayingVoice = false }
                                    }
                                },
                                onRepeatDzikir = {
                                    dzikirPrefs.edit().remove("completed_until").apply()
                                    dzikirDoneForUntil = 0L
                                },
                                miniQuestEnabled = miniQuestOn,
                                hasStepSensor = stepDetector != null || stepCounter != null,
                                stepsWalked = stepsWalked.intValue,
                                stepTarget = stepTarget,
                                whitelistedPackages = allowedPackages
                            )
                        }
                    }
                }
            }
        }
    }

    companion object {
        const val EXTRA_LOCKOUT_UNTIL = "extra_lockout_until"
        const val EXTRA_LOCKOUT_MODE = "extra_lockout_mode"
    }

    override fun onSensorChanged(event: SensorEvent?) {
        event ?: return
        when (event.sensor.type) {
            Sensor.TYPE_STEP_DETECTOR -> {
                stepsWalked.intValue += 1
            }
            Sensor.TYPE_STEP_COUNTER -> {
                val total = event.values.firstOrNull() ?: return
                if (initialCounterSteps == null) {
                    initialCounterSteps = total
                } else {
                    stepsWalked.intValue = (total - initialCounterSteps!!).toInt().coerceAtLeast(0)
                }
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    override fun onDestroy() {
        super.onDestroy()
        sensorManager?.unregisterListener(this)
        voiceManager.release()
    }
}

@Composable
private fun LockoutScreenContent(
    remainingSeconds: Int,
    isRunMode: Boolean,
    photoPath: String?,
    promiseText: String,
    voiceNotePath: String?,
    autoPlayVoiceNote: Boolean,
    isPlayingVoice: Boolean,
    companionName: String,
    dopamineMenu: List<String>,
    onCompleteDopamine: (String) -> Unit,
    onOpenCompanion: () -> Unit,
    onToggleVoice: () -> Unit,
    onStartAutoVoice: () -> Unit,
    onRepeatDzikir: () -> Unit,
    miniQuestEnabled: Boolean,
    hasStepSensor: Boolean,
    stepsWalked: Int,
    stepTarget: Int,
    whitelistedPackages: List<String>
) {
    val context = LocalContext.current
    val pm = context.packageManager

    val launchableWhitelist = remember(whitelistedPackages) {
        whitelistedPackages.mapNotNull { pkg ->
            val launchIntent = pm.getLaunchIntentForPackage(pkg) ?: return@mapNotNull null
            val info = runCatching { pm.getApplicationInfo(pkg, 0) }.getOrNull() ?: return@mapNotNull null
            val label = pm.getApplicationLabel(info).toString()
            val icon = runCatching { pm.getApplicationIcon(info).toBitmap(96, 96) }.getOrNull()
            Triple(label, icon, launchIntent)
        }
    }

    val infinite = rememberInfiniteTransition(label = "lockoutBreathe")
    val haloScale by infinite.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(
            animation = tween(2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "haloScale"
    )
    var entered by remember { mutableStateOf(false) }
    var showBreathing by remember { mutableStateOf(false) }
    var breathingLeft by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        entered = true
        if (autoPlayVoiceNote && !isRunMode) {
            onStartAutoVoice()
        }
    }

    val calmingPrayers = remember {
        listOf(
            Triple("أَعُوذُ بِاللَّهِ مِنَ الشَّيْطَانِ الرَّجِيمِ", "A'udzu billahi minasy-syaithanir-rajim", "Aku berlindung kepada Allah dari godaan setan yang terkutuk."),
            Triple("حَسْبُنَا اللَّهُ وَنِعْمَ الْوَكِيلُ", "Hasbunallahu wa ni'mal wakil", "Cukuplah Allah menjadi penolong kami dan sebaik-baik pelindung."),
            Triple("يَا مُقَلِّبَ الْقُلُوبِ ثَبِّتْ قَلْبِي عَلَى دِينِكَ", "Ya Muqallibal qulub, tsabbit qalbi 'ala dinik", "Wahai Dzat yang membolak-balikkan hati, teguhkan hatiku di atas agama-Mu.")
        )
    }
    val prayer = remember { calmingPrayers.random() }
    LaunchedEffect(showBreathing) {
        if (showBreathing) {
            breathingLeft = 30
            while (breathingLeft > 0 && showBreathing) {
                delay(1000L)
                breathingLeft -= 1
            }
            showBreathing = false
        }
    }

    val animatedStepProgress by animateFloatAsState(
        targetValue = (stepsWalked.toFloat() / stepTarget.coerceAtLeast(1)).coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessLow),
        label = "stepProgress"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AnchorColors.Bg)
            .padding(horizontal = 24.dp, vertical = 32.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Top: Countdown
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Surface(
                shape = RoundedCornerShape(50),
                color = if (isRunMode) AnchorColors.PrimaryDim else AnchorColors.DangerDim
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        Icons.Default.Shield,
                        contentDescription = null,
                        tint = if (isRunMode) AnchorColors.Primary else AnchorColors.Danger,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = if (isRunMode) "MODE PERSIAPAN LARI" else "HARD LOCK AKTIF",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.1.sp,
                        color = if (isRunMode) AnchorColors.Primary else AnchorColors.Danger
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = formatDurationMMSS(remainingSeconds),
                style = MaterialTheme.typography.displayLarge.copy(fontSize = 58.sp),
                color = AnchorColors.TextPrimary
            )
            Text(
                text = "Tenang. Semua baik-baik saja. Tarik napas dalam.",
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center
            )
        }

        Spacer(Modifier.height(24.dp))

        // Middle: Photo + Promise + Voice Note
        AnimatedVisibility(
            visible = entered,
            enter = fadeIn(tween(550)) + slideInVertically(tween(550)) { it / 6 }
        ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(contentAlignment = Alignment.Center) {
                Box(
                    modifier = Modifier
                        .size(if (!photoPath.isNullOrBlank() && File(photoPath).exists()) 172.dp else 138.dp)
                        .scale(haloScale)
                        .clip(CircleShape)
                        .background(AnchorColors.Primary.copy(alpha = 0.14f))
                )
                if (!photoPath.isNullOrBlank() && File(photoPath).exists()) {
                    Surface(
                        shape = CircleShape,
                        border = BorderStroke(3.dp, AnchorColors.Surface),
                        shadowElevation = 6.dp,
                        modifier = Modifier.size(144.dp)
                    ) {
                        AsyncImage(
                            model = File(photoPath),
                            contentDescription = "Foto pengingat",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                } else {
                    Surface(
                        shape = CircleShape,
                        color = AnchorColors.Surface,
                        shadowElevation = 4.dp,
                        border = BorderStroke(1.5.dp, AnchorColors.Primary.copy(alpha = 0.3f)),
                        modifier = Modifier.size(116.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Default.Shield,
                                contentDescription = null,
                                tint = AnchorColors.Primary,
                                modifier = Modifier.size(48.dp)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(20.dp))

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = AnchorColors.Surface,
                    border = BorderStroke(1.dp, AnchorColors.Border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "\"$promiseText\"",
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontWeight = FontWeight.Medium,
                            lineHeight = 24.sp
                        ),
                        color = AnchorColors.TextPrimary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(18.dp)
                    )
                }

                if (!isRunMode) {
                    Spacer(Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = AnchorColors.PrimaryDim.copy(alpha = 0.65f),
                        border = BorderStroke(1.dp, AnchorColors.Primary.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = prayer.first,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = AnchorColors.TextPrimary,
                                textAlign = TextAlign.Center,
                                lineHeight = 26.sp
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = prayer.second,
                                style = MaterialTheme.typography.labelMedium,
                                color = AnchorColors.Primary,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = prayer.third,
                                style = MaterialTheme.typography.labelSmall,
                                color = AnchorColors.TextSecondary,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

            if (!voiceNotePath.isNullOrBlank() && File(voiceNotePath).exists()) {
                Spacer(Modifier.height(14.dp))
                val waveTransition = rememberInfiniteTransition(label = "wave")
                val wavePhase by waveTransition.animateFloat(
                    initialValue = 0f,
                    targetValue = 6.28f,
                    animationSpec = infiniteRepeatable(tween(1100), RepeatMode.Restart),
                    label = "wavePhase"
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = AnchorColors.Surface,
                    border = BorderStroke(1.dp, AnchorColors.Border),
                    shadowElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = AnchorColors.Primary,
                            modifier = Modifier.size(40.dp).clickable { onToggleVoice() }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    if (isPlayingVoice) Icons.Default.Pause else Icons.Default.PlayArrow,
                                    contentDescription = "Putar Voice Note",
                                    tint = Color.White
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.weight(1f).height(26.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            val baseHeights = listOf(0.35f, 0.7f, 0.5f, 0.95f, 0.6f, 0.85f, 0.4f, 0.75f, 0.55f, 0.9f, 0.45f, 0.65f, 0.35f, 0.55f)
                            baseHeights.forEachIndexed { i, base ->
                                val h = if (isPlayingVoice) {
                                    (0.25f + 0.7f * kotlin.math.abs(kotlin.math.sin(wavePhase + i * 0.55f))).coerceIn(0.2f, 1f)
                                } else base
                                Box(
                                    modifier = Modifier
                                        .width(3.5.dp)
                                        .fillMaxHeight(h)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(
                                            if (isPlayingVoice || i < 7) AnchorColors.Primary
                                            else AnchorColors.Primary.copy(alpha = 0.25f)
                                        )
                                )
                            }
                        }
                        Text(
                            if (isPlayingVoice) "Playing" else "Voice",
                            style = MaterialTheme.typography.labelSmall,
                            color = AnchorColors.TextSecondary,
                            modifier = Modifier.padding(end = 6.dp)
                        )
                    }
                }
            }

            if (!isRunMode) {
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(onClick = onRepeatDzikir, shape = RoundedCornerShape(50)) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Ulang Dzikir")
                    }
                    FilledTonalButton(onClick = { showBreathing = true }, shape = RoundedCornerShape(50)) {
                        Icon(Icons.Default.SelfImprovement, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Napas 4-4-4")
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onOpenCompanion,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.ChatBubbleOutline, contentDescription = null, modifier = Modifier.size(16.dp), tint = AnchorColors.Primary)
                    Spacer(Modifier.width(6.dp))
                    Text("Ngobrol dengan ${companionName.ifBlank { "Mentor" }}", color = AnchorColors.Primary, fontWeight = FontWeight.SemiBold)
                }
                if (dopamineMenu.isNotEmpty()) {
                    val doneItems = remember { mutableStateListOf<String>() }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "DOPAMINE MENU (+15 XP)",
                        style = MaterialTheme.typography.labelSmall,
                        letterSpacing = 0.8.sp,
                        color = AnchorColors.TextMuted
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        dopamineMenu.forEach { action ->
                            val isDone = action in doneItems
                            FilterChip(
                                selected = isDone,
                                onClick = {
                                    if (!isDone) {
                                        doneItems.add(action)
                                        onCompleteDopamine(action)
                                    }
                                },
                                leadingIcon = if (isDone) {
                                    { Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(14.dp)) }
                                } else null,
                                label = { Text(action, fontSize = 11.sp) }
                            )
                        }
                    }
                }
            }

            if (miniQuestEnabled && hasStepSensor && !isRunMode) {
                Spacer(Modifier.height(18.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = AnchorColors.SurfaceElevated,
                    border = BorderStroke(1.dp, AnchorColors.Border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.DirectionsWalk,
                                contentDescription = null,
                                tint = AnchorColors.Primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                "Mini-Quest: Jalan $stepsWalked / $stepTarget langkah",
                                style = MaterialTheme.typography.labelLarge,
                                color = AnchorColors.TextPrimary
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { animatedStepProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp)),
                            color = AnchorColors.Primary,
                            trackColor = AnchorColors.Bg
                        )
                    }
                }
            }
        }
        }

        Spacer(Modifier.height(24.dp))

        // Bottom: Whitelist App Grid
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "APLIKASI YANG DIIZINKAN",
                style = MaterialTheme.typography.labelSmall,
                letterSpacing = 1.2.sp,
                color = AnchorColors.TextMuted
            )
            Spacer(Modifier.height(10.dp))
            if (launchableWhitelist.isEmpty()) {
                Text(
                    "Belum ada aplikasi whitelist terpasang. Atur di Settings.",
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center
                )
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 78.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 190.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(launchableWhitelist) { (label, icon, launchIntent) ->
                        Column(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(AnchorColors.Surface)
                                .clickable {
                                    launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    runCatching { context.startActivity(launchIntent) }
                                }
                                .padding(vertical = 10.dp, horizontal = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            if (icon != null) {
                                Image(
                                    bitmap = icon.asImageBitmap(),
                                    contentDescription = label,
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                )
                            } else {
                                Icon(Icons.Default.Apps, contentDescription = label, modifier = Modifier.size(34.dp))
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                color = AnchorColors.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }
    }

    if (showBreathing) {
        val elapsed = 30 - breathingLeft
        val phase = (elapsed % 12) / 4
        val phaseText = when (phase) {
            0 -> "Tarik napas pelan (4 detik)"
            1 -> "Tahan lembut (4 detik)"
            else -> "Hembuskan perlahan (4 detik)"
        }
        AlertDialog(
            onDismissRequest = { showBreathing = false },
            containerColor = AnchorColors.Surface,
            title = { Text("Napas Tenang 4-4-4") },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "${breathingLeft}s",
                        style = MaterialTheme.typography.displayLarge,
                        color = AnchorColors.Primary
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(phaseText, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
                }
            },
            confirmButton = {
                Button(onClick = { showBreathing = false }) { Text("Selesai") }
            }
        )
    }
}
