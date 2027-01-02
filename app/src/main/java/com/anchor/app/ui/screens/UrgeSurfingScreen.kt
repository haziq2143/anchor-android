package com.anchor.app.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.anchor.app.ui.components.AnchorCard
import com.anchor.app.ui.theme.AnchorColors
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun UrgeSurfingScreen(
    dopamineMenu: List<String> = emptyList(),
    onCompleteDopamine: (String) -> Unit = {},
    onClose: () -> Unit,
    onCompleted: () -> Unit
) {
    val totalSeconds = 5 * 60
    var remainingSec by remember { mutableIntStateOf(totalSeconds) }
    var isRunning by remember { mutableStateOf(true) }
    var finished by remember { mutableStateOf(false) }
    val doneActions = remember { mutableStateListOf<String>() }

    LaunchedEffect(isRunning, finished) {
        while (isRunning && !finished && remainingSec > 0) {
            delay(1_000L)
            remainingSec -= 1
            if (remainingSec <= 0) {
                finished = true
                isRunning = false
                onCompleted()
            }
        }
    }

    val elapsed = totalSeconds - remainingSec
    val progress = (elapsed.toFloat() / totalSeconds.toFloat()).coerceIn(0f, 1f)
    // Bell-like urge intensity curve (rises -> peaks around 1:45 -> subsides!)
    val waveIntensity = sin(progress * PI).toFloat().coerceIn(0.18f, 1f)

    val phaseText = when {
        finished -> "Gelombang telah reda! Kamu menang."
        progress < 0.25f -> "Dorongan mulai naik — tarik napas pelan."
        progress < 0.55f -> "Puncak gelombang — cukup amati, jangan dilawan panik."
        progress < 0.85f -> "Mulai mereda — tetap tenang, kamu memegang kendali."
        else -> "Hampir selesai — pikiran kembali jernih."
    }

    val breathPhase = (elapsed % 12)
    val breathLabel = when {
        finished -> "Alhamdulillah"
        breathPhase < 4 -> "Tarik napas (${4 - breathPhase})"
        breathPhase < 8 -> "Tahan lembut (${8 - breathPhase})"
        else -> "Hembuskan (${12 - breathPhase})"
    }

    val infinite = rememberInfiniteTransition(label = "waveAnim")
    val waveShift by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(3200, easing = LinearEasing), RepeatMode.Restart),
        label = "waveShift"
    )

    val mm = (remainingSec / 60).toString().padStart(2, '0')
    val ss = (remainingSec % 60).toString().padStart(2, '0')

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(AnchorColors.Bg, AnchorColors.PrimaryDim.copy(alpha = 0.65f), AnchorColors.BgBottom)))
            .padding(horizontal = 20.dp, vertical = 18.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = AnchorColors.Surface,
                    modifier = Modifier.size(42.dp)
                ) {
                    IconButton(onClick = onClose) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali", tint = AnchorColors.TextPrimary)
                    }
                }
                Surface(shape = RoundedCornerShape(50), color = AnchorColors.PrimaryDim) {
                    Text(
                        "URGE SURFING • 5 MENIT",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = AnchorColors.Primary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
                Spacer(Modifier.size(42.dp))
            }

            // Center Wave Card
            AnchorCard(cornerRadius = 30.dp, elevation = 10.dp) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        "$mm:$ss",
                        fontSize = 54.sp,
                        fontWeight = FontWeight.Bold,
                        color = AnchorColors.TextPrimary
                    )
                    Text(
                        breathLabel,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = AnchorColors.Primary
                    )
                    Spacer(Modifier.height(16.dp))

                    // Animated Ocean Wave Canvas
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(160.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(AnchorColors.PrimaryDim.copy(alpha = 0.45f))
                    ) {
                        val w = size.width
                        val h = size.height
                        val baseline = h * (0.72f - waveIntensity * 0.25f)
                        val amp = 12f + waveIntensity * 28f

                        val fillPath = Path().apply {
                            moveTo(0f, h)
                            var x = 0f
                            while (x <= w) {
                                val y = baseline + sin(x / 95f + waveShift) * amp +
                                    sin(x / 48f - waveShift * 0.7f) * (amp * 0.35f)
                                lineTo(x, y)
                                x += 8f
                            }
                            lineTo(w, h)
                            close()
                        }
                        drawPath(
                            path = fillPath,
                            brush = Brush.verticalGradient(
                                listOf(
                                    AnchorColors.PrimaryLight.copy(alpha = 0.52f),
                                    AnchorColors.Primary.copy(alpha = 0.85f)
                                ),
                                startY = baseline - amp,
                                endY = h
                            )
                        )

                        val linePath = Path().apply {
                            var x = 0f
                            while (x <= w) {
                                val y = baseline - 8f + sin(x / 95f + waveShift + 0.6f) * (amp * 0.6f)
                                if (x == 0f) moveTo(x, y) else lineTo(x, y)
                                x += 8f
                            }
                        }
                        drawPath(
                            path = linePath,
                            color = Color.White.copy(alpha = 0.65f),
                            style = Stroke(width = 4f, cap = StrokeCap.Round)
                        )

                        // Surfer progress dot
                        val dotX = (w * progress).coerceIn(14f, w - 14f)
                        val dotY = baseline + sin(dotX / 95f + waveShift) * amp
                        drawCircle(Color.White, radius = 13f, center = Offset(dotX, dotY))
                        drawCircle(AnchorColors.Primary, radius = 7f, center = Offset(dotX, dotY))
                    }

                    Spacer(Modifier.height(14.dp))
                    Text(
                        phaseText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = AnchorColors.TextPrimary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(10.dp))
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50)),
                        color = AnchorColors.Primary,
                        trackColor = AnchorColors.SurfaceElevated
                    )
                }
            }

            // Dopamine Menu quick healthy swaps
            if (dopamineMenu.isNotEmpty()) {
                Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        "Dopamine Menu (Aktivitas Pengganti • +15 XP)",
                        style = MaterialTheme.typography.labelSmall,
                        color = AnchorColors.TextSecondary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        dopamineMenu.forEach { action ->
                            val isDone = action in doneActions
                            FilterChip(
                                selected = isDone,
                                onClick = {
                                    if (!isDone) {
                                        doneActions.add(action)
                                        onCompleteDopamine(action)
                                    }
                                },
                                leadingIcon = if (isDone) {
                                    { Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(15.dp)) }
                                } else null,
                                label = { Text(action, fontSize = 11.sp) }
                            )
                        }
                    }
                }
            }

            // Bottom Controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        remainingSec = totalSeconds
                        finished = false
                        isRunning = true
                    },
                    modifier = Modifier.weight(1f).height(52.dp),
                    shape = RoundedCornerShape(50)
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Ulang")
                }
                Button(
                    onClick = {
                        if (finished) onClose() else isRunning = !isRunning
                    },
                    modifier = Modifier.weight(1.4f).height(52.dp),
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = AnchorColors.Primary)
                ) {
                    Icon(
                        if (finished || !isRunning) Icons.Default.PlayArrow else Icons.Default.Pause,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(if (finished) "Selesai" else if (isRunning) "Jeda" else "Lanjut", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
