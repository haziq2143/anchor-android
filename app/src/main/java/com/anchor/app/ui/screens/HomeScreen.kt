package com.anchor.app.ui.screens

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Mood
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SentimentDissatisfied
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.anchor.app.service.AnchorAccessibilityService
import com.anchor.app.service.UsageStatsHelper
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.anchor.app.data.local.AnchorSettings
import com.anchor.app.data.local.CompanionProvider
import com.anchor.app.data.local.DailyFocusEntity
import com.anchor.app.data.local.EnergyCheckInEntity
import com.anchor.app.data.local.MemoryVaultEntity
import com.anchor.app.data.local.MilestoneReward
import com.anchor.app.data.repository.AnchorRepository
import com.anchor.app.ui.components.AddRewardDialog
import com.anchor.app.ui.components.AnchorCard
import com.anchor.app.ui.components.AnimatedCheckCircle
import com.anchor.app.ui.components.AnimatedDigitTile
import com.anchor.app.ui.components.BreathingGlowOrb
import com.anchor.app.ui.components.CircularGauge
import com.anchor.app.ui.components.ClaimRewardDialog
import com.anchor.app.ui.components.DatePickerField
import com.anchor.app.ui.components.StaggeredReveal
import com.anchor.app.ui.components.TimePickerField
import com.anchor.app.ui.components.formatDate
import com.anchor.app.ui.components.formatRupiah
import com.anchor.app.ui.components.rewardCurrentValue
import com.anchor.app.ui.components.rewardUnitLabel
import com.anchor.app.ui.theme.AnchorColors
import kotlinx.coroutines.delay
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun HomeScreen(
    settings: AnchorSettings,
    todayEnergy: EnergyCheckInEntity?,
    todayFocus: List<DailyFocusEntity>,
    memories: List<MemoryVaultEntity>,
    totalXp: Int,
    totalDzikir: Int,
    onSaveEnergy: (Int) -> Unit,
    onTriggerSos: () -> Unit,
    onToggleSafeMode: (Boolean) -> Unit,
    onResetStreak: (String, String) -> Unit,
    onUpdateStreakStart: (Long) -> Unit,
    onAddMemory: (String, Uri?) -> Unit,
    onAddReward: (title: String, targetType: String, targetValue: Int, note: String) -> Unit,
    onClaimReward: (String) -> Unit,
    onUpdateWhy: (title: String, targetLabel: String, targetDateMillis: Long?) -> Unit,
    onToggleFocus: (DailyFocusEntity) -> Unit,
    onNavigateToTab: (String) -> Unit
) {
    val context = LocalContext.current
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(1_000L)
        }
    }

    val elapsedMs = (nowMillis - settings.streakStartMillis).coerceAtLeast(0L)
    val cleanDays = elapsedMs / 86_400_000L
    val cleanHours = (elapsedMs % 86_400_000L) / 3_600_000L
    val cleanMinutes = (elapsedMs % 3_600_000L) / 60_000L
    val cleanSeconds = (elapsedMs % 60_000L) / 1_000L
    val totalDaysFloat = elapsedMs / 86_400_000.0
    val savedHours = totalDaysFloat * settings.estimatedHoursSavedPerDay
    val savedMoney = (totalDaysFloat * settings.estimatedMoneySavedPerDay).toLong()

    val milestoneDays = listOf(1L, 3L, 7L, 14L, 30L, 60L, 90L, 180L, 365L)
    val nextMilestone = milestoneDays.firstOrNull { cleanDays < it } ?: ((cleanDays / 30L + 1L) * 30L)
    val milestoneProgress = (totalDaysFloat / nextMilestone.toDouble()).toFloat().coerceIn(0f, 1f)

    val (level, levelProgress) = AnchorRepository.calculateLevel(totalXp)
    val dateHeader = remember {
        SimpleDateFormat("EEEE, dd MMMM", Locale.forLanguageTag("id-ID")).format(Date())
    }

    var energySlider by remember(todayEnergy?.energyPercent) {
        mutableFloatStateOf((todayEnergy?.energyPercent ?: 72).toFloat())
    }
    var showResetDialog by remember { mutableStateOf(false) }
    var showBackdateDialog by remember { mutableStateOf(false) }
    var showMemoryDialog by remember { mutableStateOf(false) }
    var showAddRewardDialog by remember { mutableStateOf(false) }
    var showWhyDialog by remember { mutableStateOf(false) }
    var claimRewardTarget by remember { mutableStateOf<MilestoneReward?>(null) }
    var randomMemory by remember { mutableStateOf<MemoryVaultEntity?>(null) }

    // Live Guard Health check (refreshes every time user returns from Accessibility settings!)
    val lifecycleOwner = LocalLifecycleOwner.current
    var a11yEnabled by remember { mutableStateOf(UsageStatsHelper.isAccessibilityEnabled(context)) }
    var guardAlive by remember { mutableStateOf(AnchorAccessibilityService.isRunning) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                a11yEnabled = UsageStatsHelper.isAccessibilityEnabled(context)
                guardAlive = AnchorAccessibilityService.isRunning
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(Unit) {
        while (true) {
            delay(2_000L)
            a11yEnabled = UsageStatsHelper.isAccessibilityEnabled(context)
            guardAlive = AnchorAccessibilityService.isRunning
        }
    }

    val scroll = rememberScrollState()
    val isNightGuardNow = settings.isNightGuardActive(nowMillis = nowMillis)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scroll)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header: Date + Greeting + Guard + Mini Level Ring Pill
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(dateHeader, style = MaterialTheme.typography.labelMedium, color = AnchorColors.TextMuted)
                Text("Halo, ${settings.userName}", style = MaterialTheme.typography.headlineLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (isNightGuardNow) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = AnchorColors.SurfaceElevated,
                        border = BorderStroke(1.dp, AnchorColors.Border)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Default.DarkMode, contentDescription = null, modifier = Modifier.size(13.dp), tint = AnchorColors.TextSecondary)
                            Text("Guard", style = MaterialTheme.typography.labelSmall, color = AnchorColors.TextPrimary, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = AnchorColors.Surface,
                    border = BorderStroke(1.dp, AnchorColors.Border),
                    modifier = Modifier.clickable { onNavigateToTab("insights") }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CircularGauge(
                            progress = levelProgress,
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.8.dp,
                            color = AnchorColors.Warm
                        ) {}
                        Text(
                            "Lv.$level · $totalXp XP",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = AnchorColors.TextPrimary
                        )
                    }
                }
            }
        }

        // Guard Health Warning Banner (catches BOTH disabled & OEM-killed zombie Accessibility states!)
        if (!a11yEnabled || !guardAlive) {
            val isZombie = a11yEnabled && !guardAlive
            AnchorCard(
                cornerRadius = 20.dp,
                containerColor = AnchorColors.DangerDim,
                borderColor = AnchorColors.Danger.copy(alpha = 0.4f)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            if (isZombie) "Anchor Guard Tertidur!" else "Anchor Guard Belum Aktif",
                            style = MaterialTheme.typography.titleMedium,
                            color = AnchorColors.Danger,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            if (isZombie) {
                                "HP mematikan layanan di belakang layar. Matikan lalu nyalakan ulang Anchor Guard Service di Accessibility."
                            } else {
                                "Blokir Play Store, browser & Panic Shake belum berjalan sebelum Accessibility aktif."
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = AnchorColors.TextPrimary
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = {
                            runCatching {
                                context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = AnchorColors.Danger),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(if (isZombie) "Restart" else "Aktifkan", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
            }
        }

        // HERO CARD: Circular Timer Bebas PMO + Live HH:MM:SS Tiles
        StaggeredReveal(index = 0) {
        AnchorCard(cornerRadius = 28.dp, elevation = 10.dp) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = AnchorColors.PrimaryDim
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(AnchorColors.Primary))
                        Text(
                            "TIMER BEBAS PMO",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                            color = AnchorColors.Primary
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        shape = CircleShape,
                        color = AnchorColors.Bg,
                        border = BorderStroke(1.dp, AnchorColors.Border),
                        modifier = Modifier.size(34.dp).clickable { showBackdateDialog = true }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.History, contentDescription = "Atur Mulai", modifier = Modifier.size(17.dp), tint = AnchorColors.TextSecondary)
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = AnchorColors.Bg,
                        border = BorderStroke(1.dp, AnchorColors.Border),
                        modifier = Modifier.size(34.dp).clickable { showResetDialog = true }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Refresh, contentDescription = "Reset Streak", modifier = Modifier.size(17.dp), tint = AnchorColors.TextSecondary)
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // Central Circular Progress Ring with Breathing Ambient Glow + Gradient Arc
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                BreathingGlowOrb(color = AnchorColors.PrimaryLight, size = 228.dp)
                CircularGauge(
                    progress = milestoneProgress,
                    modifier = Modifier.size(198.dp),
                    strokeWidth = 13.dp,
                    color = AnchorColors.Primary,
                    endColor = AnchorColors.PrimaryLight,
                    trackColor = AnchorColors.SurfaceElevated
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "$cleanDays",
                            fontSize = 52.sp,
                            fontWeight = FontWeight.Bold,
                            color = AnchorColors.TextPrimary,
                            lineHeight = 54.sp
                        )
                        Text(
                            text = "Hari Bersih",
                            style = MaterialTheme.typography.titleMedium,
                            color = AnchorColors.Primary
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "Target: $nextMilestone hari (${(milestoneProgress * 100).toInt()}%)",
                            style = MaterialTheme.typography.labelSmall,
                            color = AnchorColors.TextMuted
                        )
                    }
                }
            }

            Spacer(Modifier.height(18.dp))

            // Animated Digital Live Timer Boxes (JJ : MM : DD)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AnimatedDigitTile(cleanHours.toString().padStart(2, '0'), "JAM", highlighted = false)
                Text(":", fontWeight = FontWeight.Bold, color = AnchorColors.TextMuted, fontSize = 18.sp)
                AnimatedDigitTile(cleanMinutes.toString().padStart(2, '0'), "MENIT", highlighted = false)
                Text(":", fontWeight = FontWeight.Bold, color = AnchorColors.TextMuted, fontSize = 18.sp)
                AnimatedDigitTile(cleanSeconds.toString().padStart(2, '0'), "DETIK", highlighted = true)
            }

            if (savedHours >= 0.1 || settings.estimatedMoneySavedPerDay > 0L) {
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    Text(
                        "⏱ ${String.format(Locale.forLanguageTag("id-ID"), "%.1f jam", savedHours)} diselamatkan",
                        style = MaterialTheme.typography.labelSmall,
                        color = AnchorColors.TextSecondary
                    )
                    if (settings.estimatedMoneySavedPerDay > 0L) {
                        Text(
                            "💰 ${formatRupiah(savedMoney)} hemat",
                            style = MaterialTheme.typography.labelSmall,
                            color = AnchorColors.Warm
                        )
                    }
                }
            }
        }
        }

        // Action Pills Row: Gradient SOS Hard Lock + Dzikir 99×
        StaggeredReveal(index = 1) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1.12f)
                    .height(54.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Brush.horizontalGradient(listOf(AnchorColors.Danger, AnchorColors.DangerLight)))
                    .clickable { onTriggerSos() },
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Shield, contentDescription = null, modifier = Modifier.size(19.dp), tint = Color.White)
                    Spacer(Modifier.width(7.dp))
                    Text("SOS Hard Lock", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color.White, maxLines = 1)
                }
            }
            FilledTonalButton(
                onClick = { onNavigateToTab("dzikir") },
                modifier = Modifier.weight(0.88f).height(54.dp),
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = AnchorColors.PrimaryDim,
                    contentColor = AnchorColors.TextPrimary
                )
            ) {
                Icon(Icons.Default.Spa, contentDescription = null, modifier = Modifier.size(19.dp), tint = AnchorColors.Primary)
                Spacer(Modifier.width(6.dp))
                Text("Dzikir 99×", fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1)
            }
        }
        Surface(
            shape = RoundedCornerShape(50),
            color = AnchorColors.SkyDim,
            border = BorderStroke(1.dp, AnchorColors.Sky.copy(alpha = 0.25f)),
            modifier = Modifier.fillMaxWidth().clickable { onNavigateToTab("urge") }
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp), tint = AnchorColors.Sky)
                Spacer(Modifier.width(6.dp))
                Text(
                    "Urge Surfing 5 Menit — Lewati gelombang dorongan",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = AnchorColors.Sky
                )
            }
        }
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = AnchorColors.Surface,
            border = BorderStroke(1.dp, AnchorColors.Border),
            modifier = Modifier.fillMaxWidth().clickable { onNavigateToTab("companion") }
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CompanionAvatar(
                    name = settings.companionName,
                    photoPath = settings.companionAvatarPath,
                    sizeDp = 38
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Curhat ke ${settings.companionName.ifBlank { "Mentor Anchor" }}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        if (settings.companionApiKey.isNotBlank()) {
                            "Siap ngobrol (${if (settings.companionProvider == CompanionProvider.GROQ) "Groq AI" else "Gemini AI"})"
                        } else {
                            "Mode Offline aktif — ketuk untuk konsultasi"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = AnchorColors.TextSecondary
                    )
                }
                Icon(Icons.Default.ChatBubbleOutline, contentDescription = null, modifier = Modifier.size(18.dp), tint = AnchorColors.Primary)
            }
        }
        }
        }

        // Daily Energy Battery Card (Fluid Bar + Slider)
        val energyInt = energySlider.toInt()
        val lowEnergy = energyInt < 40
        val energyColor by animateColorAsState(if (lowEnergy) AnchorColors.Warm else AnchorColors.Primary, tween(280), label = "eColor")
        val energyLight by animateColorAsState(if (lowEnergy) AnchorColors.WarmLight else AnchorColors.PrimaryLight, tween(280), label = "eLight")
        val barProgress by animateFloatAsState(energyInt / 100f, spring(dampingRatio = 0.72f), label = "eBar")
        val sheenTransition = rememberInfiniteTransition(label = "eSheen")
        val sheenShift by sheenTransition.animateFloat(
            initialValue = -0.3f,
            targetValue = 1.3f,
            animationSpec = infiniteRepeatable(tween(2400, easing = FastOutSlowInEasing), RepeatMode.Restart),
            label = "sheenShift"
        )

        StaggeredReveal(index = 2) {
        AnchorCard(
            cornerRadius = 24.dp,
            borderColor = if (lowEnergy) AnchorColors.Warm.copy(alpha = 0.45f) else AnchorColors.Border
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(
                        if (lowEnergy) Icons.Default.SentimentDissatisfied else Icons.Default.Mood,
                        contentDescription = null,
                        tint = energyColor,
                        modifier = Modifier.size(26.dp)
                    )
                    Column {
                        Text("Baterai Energi Harian", style = MaterialTheme.typography.titleMedium)
                        Text(
                            if (lowEnergy) "Lagi capek? Fokus 1 hal & waspada" else "Stabil & siap fokus",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (lowEnergy) AnchorColors.Warm else AnchorColors.TextSecondary
                        )
                    }
                }
                Text(
                    "$energyInt%",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = energyColor
                )
            }
            Spacer(Modifier.height(12.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(14.dp)
                    .clip(RoundedCornerShape(50))
                    .background(AnchorColors.SurfaceElevated)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(barProgress.coerceIn(0.04f, 1f))
                        .clip(RoundedCornerShape(50))
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(energyColor, energyLight, energyColor),
                                startX = sheenShift * 300f - 180f,
                                endX = sheenShift * 300f + 180f
                            )
                        )
                )
            }
            Slider(
                value = energySlider,
                onValueChange = { energySlider = it },
                onValueChangeFinished = { onSaveEnergy(energySlider.toInt()) },
                valueRange = 1f..100f,
                colors = SliderDefaults.colors(
                    thumbColor = energyColor,
                    activeTrackColor = energyColor,
                    inactiveTrackColor = AnchorColors.SurfaceElevated
                )
            )
            if (lowEnergy) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = AnchorColors.WarmDim,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "Lagi capek ya? Cukup beresin 1 tugas prioritas hari ini dan ekstra waspada jam rawan.",
                        style = MaterialTheme.typography.labelMedium,
                        color = AnchorColors.TextPrimary,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }
        }

        // Two-Column Quick Cards: Safe Mode Switch + Lapor Jujur WA
        StaggeredReveal(index = 3) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            AnchorCard(
                modifier = Modifier.weight(1f),
                cornerRadius = 22.dp,
                containerColor = if (settings.safeModeEnabled) AnchorColors.PrimaryDim else AnchorColors.Surface
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (settings.safeModeEnabled) AnchorColors.Surface else AnchorColors.Bg,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.VisibilityOff, contentDescription = null, modifier = Modifier.size(18.dp), tint = if (settings.safeModeEnabled) AnchorColors.Primary else AnchorColors.TextSecondary)
                        }
                    }
                    Switch(
                        checked = settings.safeModeEnabled,
                        onCheckedChange = { next ->
                            if (next && !Settings.canDrawOverlays(context)) {
                                context.startActivity(
                                    Intent(
                                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                        Uri.parse("package:${context.packageName}")
                                    )
                                )
                            } else {
                                onToggleSafeMode(next)
                            }
                        }
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text("Safe Mode", style = MaterialTheme.typography.titleMedium)
                Text(
                    if (settings.safeModeEnabled) "Layar diredupkan" else "Redupkan layar publik",
                    style = MaterialTheme.typography.labelSmall
                )
            }

            AnchorCard(
                modifier = Modifier.weight(1f),
                cornerRadius = 22.dp,
                onClick = {
                    val phone = settings.accountabilityPhone.filter { it.isDigit() }
                    val partner = settings.accountabilityName.ifBlank { "Partner" }
                    val msg = "Halo $partner, update jujur dari Anchor: Bebas PMO saat ini $cleanDays hari $cleanHours jam. Mohon dukungannya ya!"
                    val encoded = URLEncoder.encode(msg, "UTF-8")
                    val uri = if (phone.isNotBlank()) Uri.parse("https://wa.me/$phone?text=$encoded") else Uri.parse("https://wa.me/?text=$encoded")
                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, uri)) }
                }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(shape = CircleShape, color = AnchorColors.Bg, modifier = Modifier.size(34.dp)) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.ChatBubbleOutline, contentDescription = null, modifier = Modifier.size(17.dp), tint = AnchorColors.Primary)
                        }
                    }
                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp), tint = AnchorColors.TextMuted)
                }
                Spacer(Modifier.height(10.dp))
                Text("Lapor Jujur", style = MaterialTheme.typography.titleMedium)
                Text(
                    settings.accountabilityName.ifBlank { "Check-in WhatsApp" },
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        }

        // Alasan Utama Saya (Why Card) + Hitung Mundur Target Besar
        StaggeredReveal(index = 4) {
            val hasWhy = settings.whyTitle.isNotBlank()
            val daysLeftToTarget = settings.whyTargetDateMillis?.let { targetMs ->
                ((targetMs - nowMillis) / 86_400_000L).coerceAtLeast(0L)
            }
            AnchorCard(
                cornerRadius = 22.dp,
                containerColor = AnchorColors.PrimaryDim.copy(alpha = 0.55f),
                borderColor = AnchorColors.Primary.copy(alpha = 0.25f),
                onClick = { showWhyDialog = true }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "ALASAN UTAMA SAYA",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                            color = AnchorColors.Primary
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            if (hasWhy) settings.whyTitle else "Ketuk untuk tulis alasan terkuatmu memulai Anchor",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = if (hasWhy) FontWeight.SemiBold else FontWeight.Normal,
                            color = AnchorColors.TextPrimary
                        )
                        if (daysLeftToTarget != null && settings.whyTargetLabel.isNotBlank()) {
                            Spacer(Modifier.height(3.dp))
                            Text(
                                if (daysLeftToTarget == 0L) "Hari ini: ${settings.whyTargetLabel}!"
                                else "H-$daysLeftToTarget menuju ${settings.whyTargetLabel}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = AnchorColors.Warm
                            )
                        }
                    }
                    Text(
                        if (hasWhy) "Edit" else "Atur",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = AnchorColors.Primary
                    )
                }
            }
        }

        // Self-Reward Target Card (shows nearest unclaimed reward or quick add!)
        StaggeredReveal(index = 4) {
            val unclaimedRewards = settings.milestoneRewards.filter { !it.isClaimed }
            val readyReward = unclaimedRewards.firstOrNull { r ->
                rewardCurrentValue(r, cleanDays.toInt(), level, totalDzikir) >= r.targetValue
            }
            val featuredReward = readyReward ?: unclaimedRewards.minByOrNull { r ->
                val cur = rewardCurrentValue(r, cleanDays.toInt(), level, totalDzikir)
                (1f - (cur.toFloat() / r.targetValue.coerceAtLeast(1).toFloat())).coerceAtLeast(0f)
            }
            AnchorCard(
                cornerRadius = 24.dp,
                containerColor = if (readyReward != null) AnchorColors.WarmDim else AnchorColors.Surface,
                borderColor = if (readyReward != null) AnchorColors.Warm.copy(alpha = 0.55f) else AnchorColors.Border
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.CardGiftcard, contentDescription = null, tint = AnchorColors.Warm, modifier = Modifier.size(20.dp))
                        Column {
                            Text(
                                if (featuredReward == null) "Self-Reward Target"
                                else if (readyReward != null) "Reward Siap Diklaim!"
                                else "Reward: ${featuredReward.title}",
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                if (featuredReward == null) "Bikin hadiah sendiri saat capai target"
                                else {
                                    val cur = rewardCurrentValue(featuredReward, cleanDays.toInt(), level, totalDzikir)
                                    "$cur / ${featuredReward.targetValue} ${rewardUnitLabel(featuredReward.targetType)}"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (readyReward != null) AnchorColors.Warm else AnchorColors.TextSecondary
                            )
                        }
                    }
                    if (readyReward != null) {
                        Button(
                            onClick = { claimRewardTarget = readyReward },
                            colors = ButtonDefaults.buttonColors(containerColor = AnchorColors.Warm),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                            shape = RoundedCornerShape(50)
                        ) { Text("Klaim!", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White) }
                    } else {
                        TextButton(onClick = { showAddRewardDialog = true }) {
                            Text("+ Target", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = AnchorColors.Warm)
                        }
                    }
                }
                if (featuredReward != null) {
                    val cur = rewardCurrentValue(featuredReward, cleanDays.toInt(), level, totalDzikir)
                    val pct = (cur.toFloat() / featuredReward.targetValue.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
                    Spacer(Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { pct },
                        modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(50)),
                        color = AnchorColors.Warm,
                        trackColor = AnchorColors.WarmDim
                    )
                }
            }
        }

        // Warm Cream Memory Vault Card
        StaggeredReveal(index = 4) {
        AnchorCard(
            cornerRadius = 24.dp,
            containerColor = AnchorColors.WarmDim,
            borderColor = AnchorColors.Warm.copy(alpha = 0.22f)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Memory Vault", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("Simpan momen syukur hari ini", style = MaterialTheme.typography.labelSmall)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = AnchorColors.Surface,
                        modifier = Modifier.clickable { showMemoryDialog = true }
                    ) {
                        Text(
                            "+ 1 Hal Baik",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = AnchorColors.TextPrimary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = AnchorColors.Warm,
                        modifier = Modifier.clickable(enabled = memories.isNotEmpty()) {
                            if (memories.isNotEmpty()) randomMemory = memories.random()
                        }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(13.dp), tint = Color.White)
                            Text("Ingatkan", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }
                }
            }
        }
        }

        // Top 3 Fokus Hari Ini Card (with Animated Circular Checkboxes)
        StaggeredReveal(index = 5) {
        AnchorCard(cornerRadius = 24.dp) {
            val doneCount = todayFocus.count { it.isCompleted }
            val isWinDay = todayFocus.size == 3 && doneCount == 3
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Top 3 Fokus Hari Ini", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        if (isWinDay) "Luar biasa! WIN DAY tercapai" else "Selesaikan 3 hal untuk WIN DAY",
                        style = MaterialTheme.typography.labelSmall
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (isWinDay) AnchorColors.PrimaryDim else AnchorColors.Bg,
                    modifier = Modifier.clickable { onNavigateToTab("focus") }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            Icons.Default.EmojiEvents,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                            tint = if (isWinDay) AnchorColors.Primary else AnchorColors.TextSecondary
                        )
                        Text(
                            if (isWinDay) "WIN DAY" else "$doneCount / 3",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isWinDay) AnchorColors.Primary else AnchorColors.TextPrimary
                        )
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            if (todayFocus.isEmpty()) {
                OutlinedButton(onClick = { onNavigateToTab("focus") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Pilih Fokus Utama Hari Ini")
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    todayFocus.forEach { task ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (task.isCompleted) AnchorColors.PrimaryDim.copy(alpha = 0.45f) else AnchorColors.Bg,
                            border = BorderStroke(1.dp, AnchorColors.Border),
                            modifier = Modifier.fillMaxWidth().clickable { onToggleFocus(task) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                AnimatedCheckCircle(
                                    checked = task.isCompleted,
                                    onToggle = { onToggleFocus(task) }
                                )
                                Text(
                                    text = task.title,
                                    style = MaterialTheme.typography.bodyLarge,
                                    textDecoration = if (task.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                                    color = if (task.isCompleted) AnchorColors.TextSecondary else AnchorColors.TextPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }
        }

        Spacer(Modifier.height(12.dp))
    }

    // Cooldown Reset Streak Dialog
    if (showResetDialog) {
        var trigger by remember { mutableStateOf("") }
        var reflection by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            containerColor = AnchorColors.Surface,
            title = { Text("Evaluasi Sebelum Reset Streak") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Jangan menyalahkan diri sendiri. Tulis 1 kalimat evaluasi jujur — otomatis masuk ke Trigger Journal.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    OutlinedTextField(
                        value = trigger,
                        onValueChange = { trigger = it },
                        label = { Text("Pemicu utama") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = reflection,
                        onValueChange = { reflection = it },
                        label = { Text("Apa pemicunya & gimana besok biar nggak keulang?") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onResetStreak(trigger, reflection)
                        showResetDialog = false
                    },
                    enabled = reflection.trim().length >= 8,
                    colors = ButtonDefaults.buttonColors(containerColor = AnchorColors.Danger)
                ) { Text("Simpan & Reset") }
            },
            dismissButton = { TextButton(onClick = { showResetDialog = false }) { Text("Batal") } }
        )
    }

    // Backdate Streak Start Dialog
    if (showBackdateDialog) {
        var selectedDate by remember { mutableStateOf<Long?>(settings.streakStartMillis) }
        var selectedTime by remember {
            val c = Calendar.getInstance().apply { timeInMillis = settings.streakStartMillis }
            mutableStateOf("${c.get(Calendar.HOUR_OF_DAY).toString().padStart(2, '0')}:${c.get(Calendar.MINUTE).toString().padStart(2, '0')}")
        }
        AlertDialog(
            onDismissRequest = { showBackdateDialog = false },
            containerColor = AnchorColors.Surface,
            title = { Text("Atur Waktu Awal Bersih") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Sudah mulai bersih sebelum install Anchor? Atur tanggal & jam mulainya di sini.", style = MaterialTheme.typography.bodyMedium)
                    DatePickerField("Tanggal Mulai", selectedDate, onDateSelected = { selectedDate = it })
                    TimePickerField("Jam Mulai", selectedTime, { selectedTime = it }, Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val base = selectedDate ?: System.currentTimeMillis()
                        val cal = Calendar.getInstance().apply { timeInMillis = base }
                        val p = selectedTime.split(":")
                        cal.set(Calendar.HOUR_OF_DAY, p.getOrNull(0)?.toIntOrNull()?.coerceIn(0, 23) ?: 0)
                        cal.set(Calendar.MINUTE, p.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 59) ?: 0)
                        cal.set(Calendar.SECOND, 0)
                        val clamped = cal.timeInMillis.coerceAtMost(System.currentTimeMillis())
                        onUpdateStreakStart(clamped)
                        showBackdateDialog = false
                    }
                ) { Text("Simpan") }
            },
            dismissButton = { TextButton(onClick = { showBackdateDialog = false }) { Text("Batal") } }
        )
    }

    if (showMemoryDialog) {
        AddMemoryDialog(
            onDismiss = { showMemoryDialog = false },
            onSave = { content, uri ->
                onAddMemory(content, uri)
                showMemoryDialog = false
            }
        )
    }

    randomMemory?.let { mem ->
        AlertDialog(
            onDismissRequest = { randomMemory = null },
            containerColor = AnchorColors.Surface,
            title = { Text("Ingat Momen Baik Ini") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(formatDate(mem.createdAt), style = MaterialTheme.typography.labelSmall, color = AnchorColors.Warm)
                    Text(mem.content, style = MaterialTheme.typography.bodyLarge)
                }
            },
            confirmButton = { Button(onClick = { randomMemory = null }) { Text("Terima kasih") } }
        )
    }

    if (showAddRewardDialog) {
        AddRewardDialog(
            onDismiss = { showAddRewardDialog = false },
            onSave = { title, type, targetVal, note ->
                onAddReward(title, type, targetVal, note)
                showAddRewardDialog = false
            }
        )
    }

    claimRewardTarget?.let { reward ->
        ClaimRewardDialog(
            reward = reward,
            onDismiss = { claimRewardTarget = null },
            onClaim = {
                onClaimReward(reward.id)
                claimRewardTarget = null
            }
        )
    }

    if (showWhyDialog) {
        var whyInput by remember { mutableStateOf(settings.whyTitle) }
        var targetLabelInput by remember { mutableStateOf(settings.whyTargetLabel) }
        var targetDateMs by remember { mutableStateOf(settings.whyTargetDateMillis) }
        AlertDialog(
            onDismissRequest = { showWhyDialog = false },
            containerColor = AnchorColors.Surface,
            title = { Text("Alasan Utama Saya") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = whyInput,
                        onValueChange = { whyInput = it },
                        label = { Text("Kenapa kamu mau bertahan?") },
                        placeholder = { Text("Mis. Demi ketenangan hati, keluarga & masa depan") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = targetLabelInput,
                        onValueChange = { targetLabelInput = it },
                        label = { Text("Target besar (opsional)") },
                        placeholder = { Text("Mis. Ujian Akhir / Final Lomba") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    DatePickerField(
                        label = "Tanggal Target (opsional)",
                        dateMillis = targetDateMs,
                        onDateSelected = { targetDateMs = it }
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateWhy(whyInput, targetLabelInput, targetDateMs)
                    showWhyDialog = false
                }) { Text("Simpan") }
            },
            dismissButton = {
                TextButton(onClick = { showWhyDialog = false }) { Text("Batal") }
            }
        )
    }
}

@Composable
private fun TimerUnitTile(value: String, unit: String, highlighted: Boolean) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (highlighted) AnchorColors.PrimaryDim else AnchorColors.Bg,
        border = BorderStroke(1.dp, if (highlighted) AnchorColors.Primary.copy(alpha = 0.2f) else AnchorColors.Border),
        modifier = Modifier.width(72.dp)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = if (highlighted) AnchorColors.Primary else AnchorColors.TextPrimary
            )
            Text(
                text = unit,
                fontSize = 9.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.8.sp,
                color = if (highlighted) AnchorColors.Primary.copy(alpha = 0.8f) else AnchorColors.TextMuted
            )
        }
    }
}

@Composable
fun AddMemoryDialog(
    onDismiss: () -> Unit,
    onSave: (String, Uri?) -> Unit
) {
    var content by remember { mutableStateOf("") }
    var photoUri by remember { mutableStateOf<Uri?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        photoUri = uri
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AnchorColors.Surface,
        title = { Text("1 Hal Baik Hari Ini") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = { Text("Apa momen baik atau syukur hari ini?") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(onClick = { picker.launch("image/*") }, modifier = Modifier.fillMaxWidth()) {
                    Text(if (photoUri == null) "Tambah Foto Opsional" else "Foto Dipilih ✓")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(content, photoUri) },
                enabled = content.isNotBlank()
            ) { Text("Simpan") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}
