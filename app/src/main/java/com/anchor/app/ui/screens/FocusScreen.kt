package com.anchor.app.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.anchor.app.data.local.*
import com.anchor.app.data.repository.AnchorRepository
import com.anchor.app.service.AmbientSound
import com.anchor.app.ui.components.AnchorCard
import com.anchor.app.ui.components.AnimatedCheckCircle
import com.anchor.app.ui.components.BreathingGlowOrb
import com.anchor.app.ui.components.CircularGauge
import com.anchor.app.ui.components.StaggeredReveal
import com.anchor.app.ui.components.StatusPill
import com.anchor.app.ui.components.TimePickerField
import com.anchor.app.ui.components.formatDurationMMSS
import com.anchor.app.ui.theme.AnchorColors
import com.anchor.app.ui.viewmodel.FocusTimerUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FocusScreen(
    settings: AnchorSettings,
    timerState: FocusTimerUiState,
    todayFocus: List<DailyFocusEntity>,
    backlog: List<BacklogEntity>,
    habits: List<HabitEntity>,
    brainDump: List<BrainDumpEntity>,
    competitions: List<CompetitionEntity>,
    onStartFocus: (Int, Long?, String?, Long?) -> Unit,
    onStartRunMode: () -> Unit,
    onStartAntiMager: () -> Unit,
    onPauseResume: () -> Unit,
    onStopFocus: () -> Unit,
    onDismissAntiMager: () -> Unit,
    onStartGrounding: () -> Unit,
    onStopGrounding: () -> Unit,
    onSelectAmbient: (AmbientSound) -> Unit,
    onAddDailyFocus: (String, Int, String?, String?, Long?) -> Unit,
    onToggleDailyFocus: (DailyFocusEntity) -> Unit,
    onDeleteDailyFocus: (DailyFocusEntity) -> Unit,
    onAddBacklog: (String, String, Int) -> Unit,
    onToggleBacklog: (BacklogEntity) -> Unit,
    onDeleteBacklog: (BacklogEntity) -> Unit,
    onAddHabit: (String, String?) -> Unit,
    onToggleHabit: (HabitEntity) -> Unit,
    onUseHabitRest: (HabitEntity) -> Unit,
    onDeleteHabit: (HabitEntity) -> Unit,
    onAddBrainDump: (String) -> Unit,
    onDeleteBrainDump: (BrainDumpEntity) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var selectedPresetMinutes by remember { mutableIntStateOf(25) }
    var brainInput by remember { mutableStateOf("") }
    var showAddFocus by remember { mutableStateOf(false) }
    var showAddBacklog by remember { mutableStateOf(false) }
    var showAddHabit by remember { mutableStateOf(false) }

    val today = AnchorRepository.todayKey()
    val week = AnchorRepository.currentWeekKey()
    val scroll = rememberScrollState()

    val ringProgress = if (timerState.isRunning && timerState.totalSeconds > 0) {
        (timerState.remainingSeconds.toFloat() / timerState.totalSeconds).coerceIn(0f, 1f)
    } else 0.72f

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scroll)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header + Grounding 30s pill
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Fokus & Kebiasaan", style = MaterialTheme.typography.headlineLarge)
                Text("Ritme kerja tenang tanpa distraksi", style = MaterialTheme.typography.labelMedium)
            }
            Surface(
                shape = RoundedCornerShape(50),
                color = AnchorColors.Surface,
                border = BorderStroke(1.dp, AnchorColors.Border),
                modifier = Modifier.clickable { onStartGrounding() }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(Icons.Default.SelfImprovement, contentDescription = null, modifier = Modifier.size(15.dp), tint = AnchorColors.Primary)
                    Text("Grounding 30s", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = AnchorColors.TextPrimary)
                }
            }
        }

        // HERO CARD: Presets + Giant Circular Pomodoro Ring
        StaggeredReveal(index = 0) {
        AnchorCard(cornerRadius = 28.dp, elevation = 10.dp) {
            if (!timerState.isRunning) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PresetPill("25/5", selectedPresetMinutes == 25) { selectedPresetMinutes = 25 }
                    PresetPill("50/10", selectedPresetMinutes == 50) { selectedPresetMinutes = 50 }
                    PresetPill("5m Anti-Mager", false) { onStartAntiMager() }
                    PresetPill("15m Lari", false) { onStartRunMode() }
                }
            } else {
                Text(
                    text = when (timerState.mode) {
                        FocusSessionMode.RUN_PREP -> "MODE PERSIAPAN LARI"
                        FocusSessionMode.ANTI_MAGER -> "ANTI-MAGER 5 MENIT"
                        else -> timerState.linkedTaskTitle ?: "SESI FOKUS AKTIF"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = AnchorColors.Primary,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(Modifier.height(18.dp))

            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                BreathingGlowOrb(
                    color = if (timerState.isRunning && !timerState.isPaused) AnchorColors.PrimaryLight else AnchorColors.Primary.copy(alpha = 0.5f),
                    size = 236.dp
                )
                CircularGauge(
                    progress = ringProgress,
                    modifier = Modifier.size(204.dp),
                    strokeWidth = 12.dp,
                    color = AnchorColors.Primary,
                    endColor = AnchorColors.PrimaryLight,
                    trackColor = AnchorColors.SurfaceElevated
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = if (timerState.isRunning) {
                                formatDurationMMSS(timerState.remainingSeconds)
                            } else {
                                formatDurationMMSS(selectedPresetMinutes * 60)
                            },
                            fontSize = 42.sp,
                            fontWeight = FontWeight.Bold,
                            color = AnchorColors.TextPrimary
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(
                                shape = CircleShape,
                                color = AnchorColors.Primary,
                                shadowElevation = 4.dp,
                                modifier = Modifier
                                    .size(50.dp)
                                    .clickable {
                                        if (timerState.isRunning) onPauseResume()
                                        else onStartFocus(selectedPresetMinutes, null, null, null)
                                    }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        if (timerState.isRunning && !timerState.isPaused) Icons.Default.Pause else Icons.Default.PlayArrow,
                                        contentDescription = "Mulai/Jeda",
                                        tint = Color.White,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                            }
                            if (timerState.isRunning) {
                                Surface(
                                    shape = CircleShape,
                                    color = AnchorColors.DangerDim,
                                    modifier = Modifier
                                        .size(50.dp)
                                        .clickable { onStopFocus() }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Default.Stop, contentDescription = "Selesai", tint = AnchorColors.Danger)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        }

        // Offline Ambient Sound Cards (3-card horizontal row with live animated bars)
        StaggeredReveal(index = 1) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Suara Latar Offline", style = MaterialTheme.typography.titleMedium)
        val eqInfinite = rememberInfiniteTransition(label = "eq")
        val eqPhase by eqInfinite.animateFloat(
            initialValue = 0f,
            targetValue = 6.28f,
            animationSpec = infiniteRepeatable(tween(900), RepeatMode.Restart),
            label = "eqPhase"
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                Triple(AmbientSound.RAIN, "Hujan", Icons.Default.WaterDrop),
                Triple(AmbientSound.WHITE_NOISE, "White Noise", Icons.Default.GraphicEq),
                Triple(AmbientSound.LOFI, "Lo-fi Tenang", Icons.Default.Headphones)
            ).forEach { (sound, label, icon) ->
                val active = timerState.ambientSound == sound
                val bg by animateColorAsState(if (active) AnchorColors.PrimaryDim else AnchorColors.Surface, tween(220), label = "ambBg")
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = bg,
                    border = BorderStroke(1.dp, if (active) AnchorColors.Primary.copy(alpha = 0.5f) else AnchorColors.Border),
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onSelectAmbient(if (active) AmbientSound.NONE else sound) }
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(icon, contentDescription = null, modifier = Modifier.size(19.dp), tint = if (active) AnchorColors.Primary else AnchorColors.TextSecondary)
                            if (active) {
                                Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.Bottom, modifier = Modifier.height(14.dp)) {
                                    repeat(3) { i ->
                                        val h = (0.3f + 0.65f * kotlin.math.abs(kotlin.math.sin(eqPhase + i * 1.1f))).coerceIn(0.25f, 1f)
                                        Box(modifier = Modifier.width(3.dp).fillMaxHeight(h).clip(RoundedCornerShape(2.dp)).background(AnchorColors.Primary))
                                    }
                                }
                            } else {
                                Icon(Icons.Default.Pause, contentDescription = null, modifier = Modifier.size(14.dp), tint = AnchorColors.TextMuted)
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = AnchorColors.TextPrimary, maxLines = 1)
                    }
                }
            }
        }
        }
        }

        // Segmented Pill Tab Bar: Top 3 Focus | Backlog | Habits
        Surface(
            shape = RoundedCornerShape(50),
            color = AnchorColors.SurfaceElevated,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(modifier = Modifier.padding(4.dp)) {
                listOf("Top 3 Focus", "Backlog", "Habits").forEachIndexed { idx, label ->
                    val selected = selectedTab == idx
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (selected) AnchorColors.Surface else Color.Transparent,
                        shadowElevation = if (selected) 2.dp else 0.dp,
                        modifier = Modifier
                            .weight(1f)
                            .clickable { selectedTab = idx }
                    ) {
                        Box(modifier = Modifier.padding(vertical = 9.dp), contentAlignment = Alignment.Center) {
                            Text(
                                label,
                                fontSize = 12.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) AnchorColors.TextPrimary else AnchorColors.TextSecondary
                            )
                        }
                    }
                }
            }
        }

        AnimatedContent(
            targetState = selectedTab,
            transitionSpec = {
                (fadeIn(tween(240)) + slideInHorizontally(tween(240, easing = FastOutSlowInEasing)) { if (targetState > initialState) it / 8 else -it / 8 }) togetherWith
                    (fadeOut(tween(160)) + slideOutHorizontally(tween(160)) { if (targetState > initialState) -it / 10 else it / 10 })
            },
            label = "focusTabContent"
        ) { tab ->
        when (tab) {
            0 -> {
                val isWinDay = todayFocus.size == 3 && todayFocus.all { it.isCompleted }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (isWinDay) StatusPill("WIN DAY", AnchorColors.Primary, AnchorColors.PrimaryDim)
                        else Text("${todayFocus.size}/3 tugas prioritas hari ini", style = MaterialTheme.typography.labelSmall)
                        if (todayFocus.size < 3) {
                            TextButton(onClick = { showAddFocus = true }) { Text("+ Tambah") }
                        }
                    }
                    if (todayFocus.isEmpty()) {
                        AnchorCard(cornerRadius = 18.dp) {
                            Text("Belum ada fokus hari ini. Pilih maksimal 3 tugas terpenting.", style = MaterialTheme.typography.bodyMedium)
                        }
                    } else {
                        todayFocus.forEach { task ->
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = AnchorColors.Surface,
                                border = BorderStroke(1.dp, AnchorColors.Border),
                                shadowElevation = 1.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = AnchorColors.PrimaryDim
                                    ) {
                                        Text(
                                            text = task.startTime ?: "${task.estimatedMinutes}m",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = AnchorColors.Primary,
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                                        )
                                    }
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable {
                                                onStartFocus(task.estimatedMinutes, task.id, task.title, task.linkedCompetitionId)
                                            }
                                    ) {
                                        Text(
                                            task.title,
                                            style = MaterialTheme.typography.bodyLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            textDecoration = if (task.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                                        )
                                        Text("${task.estimatedMinutes} menit · Ketuk untuk fokus", style = MaterialTheme.typography.labelSmall)
                                    }
                                    AnimatedCheckCircle(checked = task.isCompleted, onToggle = { onToggleDailyFocus(task) })
                                    IconButton(onClick = { onDeleteDailyFocus(task) }, modifier = Modifier.size(26.dp)) {
                                        Icon(Icons.Default.Delete, contentDescription = "Hapus", modifier = Modifier.size(16.dp), tint = AnchorColors.TextMuted)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = { showAddBacklog = true }) { Text("+ Tambah Backlog") }
                    }
                    if (backlog.isEmpty()) {
                        AnchorCard(cornerRadius = 18.dp) {
                            Text("Parkirkan ide kecil atau rencana besok di sini.", style = MaterialTheme.typography.bodyMedium)
                        }
                    } else {
                        backlog.forEach { item ->
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = AnchorColors.Surface,
                                border = BorderStroke(1.dp, AnchorColors.Border),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    AnimatedCheckCircle(checked = item.isDone, onToggle = { onToggleBacklog(item) })
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(item.title, style = MaterialTheme.typography.bodyLarge, textDecoration = if (item.isDone) TextDecoration.LineThrough else TextDecoration.None)
                                        if (item.note.isNotBlank()) Text(item.note, style = MaterialTheme.typography.labelSmall)
                                    }
                                    IconButton(onClick = { onDeleteBacklog(item) }, modifier = Modifier.size(28.dp)) {
                                        Icon(Icons.Default.Delete, contentDescription = "Hapus", modifier = Modifier.size(16.dp), tint = AnchorColors.TextMuted)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            2 -> {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Rest Day maks ${settings.maxHabitRestDaysPerWeek}×/minggu", style = MaterialTheme.typography.labelSmall)
                        if (habits.size < 7) TextButton(onClick = { showAddHabit = true }) { Text("+ Tambah Habit") }
                    }
                    if (habits.isEmpty()) {
                        AnchorCard(cornerRadius = 18.dp) {
                            Text("Tambahkan 1–7 kebiasaan baik harian.", style = MaterialTheme.typography.bodyMedium)
                        }
                    } else {
                        habits.forEach { habit ->
                            val doneToday = habit.lastCompletedDate == today
                            val restedToday = habit.lastRestDate == today
                            val restUsed = if (habit.restWeekKey == week) habit.restDaysUsedThisWeek else 0
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = AnchorColors.Surface,
                                border = BorderStroke(1.dp, AnchorColors.Border),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    AnimatedCheckCircle(checked = doneToday, onToggle = { onToggleHabit(habit) })
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(habit.title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                                        Text(
                                            "Streak ${habit.currentStreak}h · Rest $restUsed/${settings.maxHabitRestDaysPerWeek}" +
                                                if (restedToday) " · Istirahat" else "",
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    }
                                    IconButton(
                                        onClick = { onUseHabitRest(habit) },
                                        enabled = !doneToday && !restedToday && restUsed < settings.maxHabitRestDaysPerWeek
                                    ) { Icon(Icons.Default.AcUnit, contentDescription = "Rest Day", tint = AnchorColors.Warm) }
                                    IconButton(onClick = { onDeleteHabit(habit) }, modifier = Modifier.size(28.dp)) {
                                        Icon(Icons.Default.Delete, contentDescription = "Hapus", modifier = Modifier.size(16.dp), tint = AnchorColors.TextMuted)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        }

        // Bottom Quick Brain Dump Pill (matching Stitch!)
        Surface(
            shape = RoundedCornerShape(50),
            color = AnchorColors.Surface,
            border = BorderStroke(1.dp, AnchorColors.Border),
            shadowElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 5.dp, bottom = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.Lightbulb, contentDescription = null, modifier = Modifier.size(18.dp), tint = AnchorColors.TextMuted)
                androidx.compose.foundation.text.BasicTextField(
                    value = brainInput,
                    onValueChange = { brainInput = it },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = AnchorColors.TextPrimary),
                    modifier = Modifier.weight(1f),
                    decorationBox = { inner ->
                        if (brainInput.isEmpty()) Text("Brain dump cepat pikiranmu...", style = MaterialTheme.typography.bodyMedium, color = AnchorColors.TextMuted)
                        inner()
                    }
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = AnchorColors.PrimaryDim,
                    modifier = Modifier.clickable {
                        if (brainInput.isNotBlank()) {
                            onAddBrainDump(brainInput)
                            brainInput = ""
                        }
                    }
                ) {
                    Text("Simpan", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = AnchorColors.Primary, modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp))
                }
            }
        }

        if (brainDump.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                brainDump.take(4).forEach { note ->
                    Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("• ${note.content}", style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1f))
                        IconButton(onClick = { onDeleteBrainDump(note) }, modifier = Modifier.size(22.dp)) {
                            Icon(Icons.Default.Delete, contentDescription = "Hapus", modifier = Modifier.size(14.dp), tint = AnchorColors.TextMuted)
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))
    }

    // Dialogs (Anti-Mager, Grounding, Add Focus/Backlog/Habit)
    if (timerState.antiMagerFinishedPrompt) {
        AlertDialog(
            onDismissRequest = onDismissAntiMager,
            containerColor = AnchorColors.Surface,
            title = { Text("5 Menit Pertama Berhasil!") },
            text = { Text("Momentum sudah terbentuk (+15 XP). Mau lanjut ke sesi fokus penuh ${settings.focusDurationMinutes} menit?") },
            confirmButton = {
                Button(onClick = { onStartFocus(settings.focusDurationMinutes, null, "Lanjut Fokus Penuh", null) }) {
                    Text("Lanjut ${settings.focusDurationMinutes} Menit")
                }
            },
            dismissButton = { TextButton(onClick = onDismissAntiMager) { Text("Berhenti Dulu") } }
        )
    }

    if (timerState.groundingSecondsLeft > 0) {
        val elapsed = 30 - timerState.groundingSecondsLeft
        val phase = (elapsed % 12) / 4
        val phaseText = when (phase) {
            0 -> "Tarik napas pelan (4 detik)"
            1 -> "Tahan lembut (4 detik)"
            else -> "Hembuskan perlahan (4 detik)"
        }
        AlertDialog(
            onDismissRequest = onStopGrounding,
            containerColor = AnchorColors.Surface,
            title = { Text("Pause & Grounding 4-4-4") },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    Text("${timerState.groundingSecondsLeft}s", style = MaterialTheme.typography.displayLarge, color = AnchorColors.Primary)
                    Spacer(Modifier.height(8.dp))
                    Text(phaseText, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
                }
            },
            confirmButton = { Button(onClick = onStopGrounding) { Text("Siap Lanjut") } }
        )
    }

    if (showAddFocus) {
        var title by remember { mutableStateOf("") }
        var mins by remember { mutableStateOf("25") }
        var start by remember { mutableStateOf("") }
        var end by remember { mutableStateOf("") }
        var linkedCompId by remember { mutableStateOf<Long?>(null) }
        AlertDialog(
            onDismissRequest = { showAddFocus = false },
            containerColor = AnchorColors.Surface,
            title = { Text("Tambah Top 3 Focus") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Tugas utama") }, singleLine = true)
                    OutlinedTextField(value = mins, onValueChange = { mins = it.filter(Char::isDigit) }, label = { Text("Estimasi menit") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TimePickerField(label = "Mulai", timeHHmm = start, onTimeSelected = { start = it }, modifier = Modifier.weight(1f))
                        TimePickerField(label = "Selesai", timeHHmm = end, onTimeSelected = { end = it }, modifier = Modifier.weight(1f))
                    }
                    if (competitions.isNotEmpty()) {
                        Text("Hubungkan ke Lomba (opsional):", style = MaterialTheme.typography.labelSmall)
                        competitions.take(3).forEach { c ->
                            FilterChip(selected = linkedCompId == c.id, onClick = { linkedCompId = if (linkedCompId == c.id) null else c.id }, label = { Text(c.name, maxLines = 1) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onAddDailyFocus(title, mins.toIntOrNull() ?: 25, start.ifBlank { null }, end.ifBlank { null }, linkedCompId)
                        showAddFocus = false
                    },
                    enabled = title.isNotBlank()
                ) { Text("Simpan") }
            },
            dismissButton = { TextButton(onClick = { showAddFocus = false }) { Text("Batal") } }
        )
    }

    if (showAddBacklog) {
        var title by remember { mutableStateOf("") }
        var note by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddBacklog = false },
            containerColor = AnchorColors.Surface,
            title = { Text("Tambah Backlog") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Judul tugas / ide") }, singleLine = true)
                    OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Catatan singkat") })
                }
            },
            confirmButton = {
                Button(onClick = { onAddBacklog(title, note, 25); showAddBacklog = false }, enabled = title.isNotBlank()) { Text("Simpan") }
            },
            dismissButton = { TextButton(onClick = { showAddBacklog = false }) { Text("Batal") } }
        )
    }

    if (showAddHabit) {
        var title by remember { mutableStateOf("") }
        var reminder by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddHabit = false },
            containerColor = AnchorColors.Surface,
            title = { Text("Tambah Habit Harian") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Nama kebiasaan") }, singleLine = true)
                    TimePickerField(label = "Jam Pengingat (opsional)", timeHHmm = reminder, onTimeSelected = { reminder = it }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = { onAddHabit(title, reminder.ifBlank { null }); showAddHabit = false }, enabled = title.isNotBlank()) { Text("Simpan") }
            },
            dismissButton = { TextButton(onClick = { showAddHabit = false }) { Text("Batal") } }
        )
    }
}

@Composable
private fun PresetPill(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(50),
        color = if (selected) AnchorColors.PrimaryDim else AnchorColors.Bg,
        modifier = Modifier.clickable { onClick() }
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) AnchorColors.Primary else AnchorColors.TextSecondary,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}
