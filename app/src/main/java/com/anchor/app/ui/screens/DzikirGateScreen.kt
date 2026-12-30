package com.anchor.app.ui.screens

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.anchor.app.service.TasbihSoundPlayer
import com.anchor.app.ui.components.formatDurationMMSS
import com.anchor.app.ui.theme.AnchorColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

data class DzikirStage(
    val arabic: String,
    val title: String,
    val meaning: String,
    val target: Int,
    val accent: Color,
    val softTint: Color
)

private val DZIKIR_STAGES = listOf(
    DzikirStage(
        arabic = "أَسْتَغْفِرُ اللَّهَ",
        title = "Astaghfirullah",
        meaning = "Aku memohon ampun kepada Allah",
        target = 33,
        accent = Color(0xFF2A8C7A),
        softTint = Color(0xFFE7F4F1)
    ),
    DzikirStage(
        arabic = "سُبْحَانَ اللَّهِ",
        title = "Subhanallah",
        meaning = "Maha Suci Allah",
        target = 33,
        accent = Color(0xFF2B779B),
        softTint = Color(0xFFE6F2F8)
    ),
    DzikirStage(
        arabic = "لَا إِلَٰهَ إِلَّا اللَّهُ",
        title = "La ilaha illallah",
        meaning = "Tiada Tuhan selain Allah",
        target = 33,
        accent = Color(0xFFB87A24),
        softTint = Color(0xFFFBF2E2)
    )
)

@Composable
fun DzikirGateScreen(
    remainingSeconds: Int,
    cooldownEnabled: Boolean = true,
    soundEnabledInitial: Boolean = true,
    standaloneMode: Boolean = false,
    onCloseStandalone: () -> Unit = {},
    onToggleSound: (Boolean) -> Unit = {},
    onCompleted: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val soundPlayer = remember { TasbihSoundPlayer() }

    var stageIndex by remember { mutableIntStateOf(0) }
    var count by remember { mutableIntStateOf(0) }
    var isTransitioning by remember { mutableStateOf(false) }
    var allDone by remember { mutableStateOf(false) }
    var soundEnabled by remember(soundEnabledInitial) { mutableStateOf(soundEnabledInitial) }
    var lastTapMillis by remember { mutableLongStateOf(0L) }
    var tooFastHint by remember { mutableStateOf(false) }

    val stage = DZIKIR_STAGES[stageIndex.coerceIn(0, DZIKIR_STAGES.lastIndex)]
    val accentColor by animateColorAsState(stage.accent, tween(650), label = "accent")
    val softTintColor by animateColorAsState(stage.softTint, tween(700), label = "softTint")

    val targetProgress = (count.toFloat() / stage.target).coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessLow),
        label = "progress"
    )

    // Press bounce animation
    val pressScale = remember { Animatable(1f) }
    // Expanding pulse ripple on each tap
    val pulseRadius = remember { Animatable(0f) }
    val pulseAlpha = remember { Animatable(0f) }

    // Continuous calm breathing halo
    val infinite = rememberInfiniteTransition(label = "breathe")
    val breatheScale by infinite.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breatheScale"
    )
    val breatheAlpha by infinite.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.55f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breatheAlpha"
    )

    val handleTap: () -> Unit = {
        if (!isTransitioning && !allDone) {
            val now = System.currentTimeMillis()
            if (cooldownEnabled && now - lastTapMillis < 400L) {
                tooFastHint = true
                scope.launch {
                    delay(1200L)
                    if (System.currentTimeMillis() - lastTapMillis >= 390L) tooFastHint = false
                }
            } else {
                lastTapMillis = now
                tooFastHint = false
                val next = count + 1
                count = next

                // Tactile haptic, wooden tasbih sound & spring bounce
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                if (soundEnabled) {
                    if (next >= stage.target) soundPlayer.playStageChime()
                    else soundPlayer.playBeadClick()
                }
                scope.launch {
                    pressScale.snapTo(0.90f)
                    pressScale.animateTo(
                        targetValue = 1f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium
                        )
                    )
                }
                scope.launch {
                    pulseRadius.snapTo(0.55f)
                    pulseAlpha.snapTo(0.45f)
                    launch {
                        pulseRadius.animateTo(1.22f, tween(520, easing = FastOutSlowInEasing))
                    }
                    pulseAlpha.animateTo(0f, tween(520, easing = FastOutSlowInEasing))
                }

                if (next >= stage.target) {
                    isTransitioning = true
                    vibrateStageDone(context)
                    scope.launch {
                        delay(520L)
                        if (stageIndex < DZIKIR_STAGES.lastIndex) {
                            stageIndex += 1
                            count = 0
                            isTransitioning = false
                        } else {
                            allDone = true
                            delay(720L)
                            onCompleted()
                        }
                    }
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(softTintColor, AnchorColors.Bg, AnchorColors.Bg)
                )
            )
            .padding(horizontal = 24.dp, vertical = 28.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top bar: SOS active pill + Stage step indicator
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = AnchorColors.Surface,
                        border = BorderStroke(1.dp, AnchorColors.Border)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                Icons.Default.Shield,
                                contentDescription = null,
                                tint = if (standaloneMode) accentColor else AnchorColors.Danger,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = if (standaloneMode) "DZIKIR MANDIRI" else "SOS AKTIF · ${formatDurationMMSS(remainingSeconds)}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = AnchorColors.TextPrimary
                            )
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = AnchorColors.Surface,
                        border = BorderStroke(1.dp, AnchorColors.Border)
                    ) {
                        IconButton(
                            onClick = {
                                val next = !soundEnabled
                                soundEnabled = next
                                onToggleSound(next)
                            },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                if (soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                                contentDescription = "Suara Tasbih",
                                tint = if (soundEnabled) accentColor else AnchorColors.TextMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    if (standaloneMode) {
                        Surface(
                            shape = CircleShape,
                            color = AnchorColors.Surface,
                            border = BorderStroke(1.dp, AnchorColors.Border)
                        ) {
                            IconButton(
                                onClick = onCloseStandalone,
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    Icons.Default.Close,
                                    contentDescription = "Tutup",
                                    tint = AnchorColors.TextSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                // 3-step segmented pill bar (matching Stitch: 1. Istighfar | 2. Tasbih | 3. Tahlil)
                val shortLabels = listOf("1. Istighfar", "2. Tasbih", "3. Tahlil")
                Surface(
                    shape = RoundedCornerShape(50),
                    color = AnchorColors.Surface,
                    border = BorderStroke(1.dp, AnchorColors.Border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        DZIKIR_STAGES.forEachIndexed { idx, s ->
                            val completed = idx < stageIndex || (idx == stageIndex && allDone)
                            val active = idx == stageIndex && !allDone
                            val pillBg by animateColorAsState(
                                targetValue = when {
                                    active -> s.softTint
                                    completed -> s.softTint.copy(alpha = 0.65f)
                                    else -> Color.Transparent
                                },
                                tween(300),
                                label = "segBg"
                            )
                            val fgColor by animateColorAsState(
                                targetValue = when {
                                    active || completed -> s.accent
                                    else -> AnchorColors.TextSecondary
                                },
                                tween(300),
                                label = "segFg"
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(50))
                                    .background(pillBg)
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (completed) "✓ ${shortLabels[idx].substringAfter(". ")}" else shortLabels[idx],
                                    fontSize = 11.sp,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    color = fgColor,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            // Animated Dzikir Text (Arabic + Transliteration + Meaning)
            AnimatedContent(
                targetState = if (allDone) -1 else stageIndex,
                transitionSpec = {
                    (slideInHorizontally(tween(420, easing = FastOutSlowInEasing)) { it / 3 } +
                        fadeIn(tween(380))) togetherWith
                        (slideOutHorizontally(tween(320, easing = FastOutSlowInEasing)) { -it / 3 } +
                            fadeOut(tween(260)))
                },
                label = "dzikirHeader"
            ) { idx ->
                    if (idx == -1) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "Alhamdulillah",
                                style = MaterialTheme.typography.headlineLarge,
                                color = accentColor
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = if (standaloneMode) {
                                    "99× dzikir selesai. (+40 XP)"
                                } else {
                                    "99x dzikir selesai. Mengarahkan ke layar Lockout..."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                textAlign = TextAlign.Center
                            )
                        }
                    } else {
                    val s = DZIKIR_STAGES[idx]
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = s.arabic,
                            fontSize = 40.sp,
                            fontWeight = FontWeight.Bold,
                            color = AnchorColors.TextPrimary,
                            textAlign = TextAlign.Center,
                            lineHeight = 52.sp
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = s.title,
                            style = MaterialTheme.typography.headlineMedium,
                            color = accentColor,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = s.meaning,
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            // Central Animated Tasbih Orb
            Box(
                modifier = Modifier
                    .size(270.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = handleTap
                    ),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val baseRadius = size.minDimension * 0.38f

                    // Soft breathing ambient halo
                    drawCircle(
                        color = accentColor.copy(alpha = breatheAlpha * 0.28f),
                        radius = baseRadius * 1.24f * breatheScale,
                        center = center
                    )

                    // Expanding tap ripple ring
                    if (pulseAlpha.value > 0.01f) {
                        drawCircle(
                            color = accentColor.copy(alpha = pulseAlpha.value),
                            radius = baseRadius * pulseRadius.value,
                            center = center,
                            style = Stroke(width = 6.dp.toPx())
                        )
                    }

                    // Progress track ring
                    val ringRadius = baseRadius * 1.07f
                    val ringSize = Size(ringRadius * 2f, ringRadius * 2f)
                    val topLeft = Offset(center.x - ringRadius, center.y - ringRadius)
                    drawArc(
                        color = accentColor.copy(alpha = 0.16f),
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = ringSize,
                        style = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round)
                    )
                    // Active progress arc
                    drawArc(
                        color = accentColor,
                        startAngle = -90f,
                        sweepAngle = 360f * animatedProgress,
                        useCenter = false,
                        topLeft = topLeft,
                        size = ringSize,
                        style = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round)
                    )
                }

                // Inner tactile button surface
                Surface(
                    modifier = Modifier
                        .size(182.dp)
                        .scale(pressScale.value),
                    shape = CircleShape,
                    color = AnchorColors.Surface,
                    shadowElevation = 6.dp,
                    border = BorderStroke(1.5.dp, accentColor.copy(alpha = 0.28f))
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        if (allDone || isTransitioning) {
                            Icon(
                                Icons.Default.Check,
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(56.dp)
                            )
                        } else {
                            AnimatedContent(
                                targetState = count,
                                transitionSpec = {
                                    (slideInVertically(tween(190)) { it / 2 } + fadeIn(tween(160)) + scaleIn(initialScale = 0.85f)) togetherWith
                                        (slideOutVertically(tween(150)) { -it / 2 } + fadeOut(tween(120)))
                                },
                                label = "tasbihCount"
                            ) { c ->
                                Text(
                                    text = "$c",
                                    fontSize = 54.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = accentColor
                                )
                            }
                            Text(
                                text = "/ ${stage.target}",
                                style = MaterialTheme.typography.titleMedium,
                                color = AnchorColors.TextMuted
                            )
                        }
                    }
                }
            }

            // Bottom card: Total Dzikir Sesi Ini (X / 99) + Ulangi (matching Stitch!)
            val totalDone = (stageIndex * 33 + count).coerceAtMost(99)
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = AnchorColors.Surface,
                border = BorderStroke(1.dp, AnchorColors.Border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = when {
                                tooFastHint -> "Pelan-pelan ya, hayati bacaannya..."
                                allDone -> "Alhamdulillah, tuntas!"
                                isTransitioning -> "Lanjut ke dzikir berikutnya..."
                                else -> "Total Dzikir Sesi Ini"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (tooFastHint) accentColor else AnchorColors.TextSecondary
                        )
                        Text(
                            text = "$totalDone / 99",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = AnchorColors.TextPrimary
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = AnchorColors.Bg,
                        border = BorderStroke(1.dp, AnchorColors.Border),
                        modifier = Modifier.clickable {
                            if (!isTransitioning && !allDone) {
                                count = 0
                                tooFastHint = false
                            }
                        }
                    ) {
                        Text(
                            "Ulangi",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = AnchorColors.TextPrimary,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }
    }
}

private fun vibrateStageDone(context: Context) {
    runCatching {
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }
        vibrator.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 70, 80, 110), -1))
    }
}
