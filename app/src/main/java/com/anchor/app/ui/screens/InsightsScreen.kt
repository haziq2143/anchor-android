package com.anchor.app.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.anchor.app.data.local.*
import com.anchor.app.data.repository.AnchorRepository
import com.anchor.app.service.ProgressCardExporter
import com.anchor.app.ui.components.AddRewardDialog
import com.anchor.app.ui.components.AnchorCard
import com.anchor.app.ui.components.BreathingGlowOrb
import com.anchor.app.ui.components.CircularGauge
import com.anchor.app.ui.components.ClaimRewardDialog
import com.anchor.app.ui.components.DatePickerField
import com.anchor.app.ui.components.SectionHeader
import com.anchor.app.ui.components.StaggeredReveal
import com.anchor.app.ui.components.StatusPill
import com.anchor.app.ui.components.formatDate
import com.anchor.app.ui.components.formatDateTime
import com.anchor.app.ui.components.rewardCurrentValue
import com.anchor.app.ui.components.rewardUnitLabel
import com.anchor.app.ui.theme.AnchorColors
import java.io.File
import java.net.URLEncoder
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Calendar
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun InsightsScreen(
    settings: AnchorSettings,
    totalXp: Int,
    xpLogs: List<XpLogEntity>,
    triggerJournal: List<TriggerJournalEntity>,
    timeCapsules: List<TimeCapsuleEntity>,
    memories: List<MemoryVaultEntity>,
    weeklyCheckpoints: List<WeeklyCheckpointEntity>,
    dzikirLogs: List<DzikirLogEntity>,
    allDailyFocus: List<DailyFocusEntity>,
    onOpenQuickDzikir: () -> Unit,
    onLogTrigger: (String, String, Boolean) -> Unit,
    onDeleteTrigger: (TriggerJournalEntity) -> Unit,
    onAddCapsule: (String, String, Long?, Int?) -> Unit,
    onOpenCapsule: (TimeCapsuleEntity) -> Unit,
    onDeleteCapsule: (TimeCapsuleEntity) -> Unit,
    onAddMemory: (String, Uri?) -> Unit,
    onDeleteMemory: (MemoryVaultEntity) -> Unit,
    onSaveCheckpoint: (String, String, String) -> Unit,
    onAddReward: (title: String, targetType: String, targetValue: Int, note: String) -> Unit,
    onUpdateReward: (id: String, title: String, targetType: String, targetValue: Int, note: String) -> Unit,
    onClaimReward: (String) -> Unit,
    onDeleteReward: (String) -> Unit
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var showTriggerDialog by remember { mutableStateOf(false) }
    var showCapsuleDialog by remember { mutableStateOf(false) }
    var showMemoryDialog by remember { mutableStateOf(false) }
    var showCheckpointDialog by remember { mutableStateOf(false) }
    var showAddRewardDialog by remember { mutableStateOf(false) }
    var editRewardTarget by remember { mutableStateOf<MilestoneReward?>(null) }
    var deleteRewardTarget by remember { mutableStateOf<MilestoneReward?>(null) }
    var claimRewardTarget by remember { mutableStateOf<MilestoneReward?>(null) }
    var randomMemory by remember { mutableStateOf<MemoryVaultEntity?>(null) }
    var triggerFilter by remember { mutableStateOf("Semua") }

    val (level, levelProgress) = AnchorRepository.calculateLevel(totalXp)
    val cleanDays = ((System.currentTimeMillis() - settings.streakStartMillis).coerceAtLeast(0L) / 86_400_000L).toInt()
    val totalAstagh = dzikirLogs.sumOf { it.astaghfirullahCount }
    val totalSubhan = dzikirLogs.sumOf { it.subhanallahCount }
    val totalTahlil = dzikirLogs.sumOf { it.tahlilCount }
    val urgesDefeated = triggerJournal.count { !it.isRelapse }
    val totalFocusMinutes = remember(allDailyFocus) {
        allDailyFocus.filter { it.isCompleted }.sumOf { it.estimatedMinutes }
    }
    val totalWinDays = remember(allDailyFocus) {
        allDailyFocus.groupBy { it.dateKey }.count { (_, list) -> list.size >= 3 && list.all { it.isCompleted } }
    }
    val scroll = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scroll)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header + Amber "Ingatkan Aku" Pill
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Insights & Vault", style = MaterialTheme.typography.headlineLarge)
                Text("Refleksi progres & kenangan baik", style = MaterialTheme.typography.labelMedium)
            }
            Surface(
                shape = RoundedCornerShape(50),
                color = AnchorColors.Warm,
                modifier = Modifier.clickable(enabled = memories.isNotEmpty()) {
                    if (memories.isNotEmpty()) randomMemory = memories.random()
                }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(14.dp), tint = Color.White)
                    Text("Ingatkan Aku", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }
            }
        }

        // Hero XP Circular Gauge Card + Stat Pills
        StaggeredReveal(index = 0) {
        AnchorCard(cornerRadius = 26.dp, elevation = 8.dp) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    BreathingGlowOrb(color = AnchorColors.WarmLight, size = 88.dp)
                    CircularGauge(
                        progress = levelProgress,
                        modifier = Modifier.size(72.dp),
                        strokeWidth = 7.dp,
                        color = AnchorColors.Warm,
                        endColor = AnchorColors.WarmLight,
                        trackColor = AnchorColors.WarmDim
                    ) {
                        Text("Lv.$level", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = AnchorColors.TextPrimary)
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("$totalXp XP", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        "${200 - (levelProgress * 200).toInt()} XP lagi menuju Level ${level + 1}",
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(shape = RoundedCornerShape(14.dp), color = AnchorColors.PrimaryDim, modifier = Modifier.weight(1f)) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("Total Menit Fokus", style = MaterialTheme.typography.labelSmall, color = AnchorColors.Primary)
                        Text("${totalFocusMinutes}m", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    }
                }
                Surface(shape = RoundedCornerShape(14.dp), color = AnchorColors.WarmDim, modifier = Modifier.weight(1f)) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("Win Days", style = MaterialTheme.typography.labelSmall, color = AnchorColors.Warm)
                        Text("$totalWinDays Hari", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    }
                }
            }
            val weekCutoff = remember { System.currentTimeMillis() - 7L * 86_400_000L }
            val savedWeek = triggerJournal.count { !it.isRelapse && it.timestamp >= weekCutoff }
            val savedTotal = urgesDefeated
            Spacer(Modifier.height(8.dp))
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = AnchorColors.SkyDim,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Diselamatkan Anchor / Urge Dicegah",
                        style = MaterialTheme.typography.labelSmall,
                        color = AnchorColors.Sky,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        "${savedWeek}× minggu ini · ${savedTotal}× total",
                        style = MaterialTheme.typography.labelSmall,
                        color = AnchorColors.TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            OutlinedButton(
                onClick = {
                    val elapsed = (System.currentTimeMillis() - settings.streakStartMillis).coerceAtLeast(0L)
                    val days = elapsed / 86_400_000L
                    val hours = (elapsed % 86_400_000L) / 3_600_000L
                    ProgressCardExporter.shareProgressCard(
                        context = context,
                        userName = settings.userName,
                        cleanDays = days,
                        cleanHours = hours,
                        level = level,
                        totalXp = totalXp,
                        focusMinutes = totalFocusMinutes,
                        winDays = totalWinDays,
                        totalDzikir = totalAstagh + totalSubhan + totalTahlil
                    )
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(50)
            ) {
                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Bagikan Kartu Progres (PNG)", fontWeight = FontWeight.SemiBold)
            }
        }
        }

        // Milestone Badges Row
        StaggeredReveal(index = 1) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Lencana Milestone", style = MaterialTheme.typography.titleMedium)
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(1, 3, 7, 14, 30, 90).forEach { target ->
                    val unlocked = cleanDays >= target
                    val borderCol = if (unlocked) AnchorColors.Primary else AnchorColors.Border
                    val bgCol = if (unlocked) AnchorColors.PrimaryDim else AnchorColors.Surface
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = bgCol,
                        border = BorderStroke(1.2.dp, borderCol)
                    ) {
                        Text(
                            text = if (unlocked) "✓ ${target}h" else "${target}h",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (unlocked) AnchorColors.Primary else AnchorColors.TextSecondary,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                        )
                    }
                }
            }
        }
        }

        // Self-Reward Target Sendiri Card
        StaggeredReveal(index = 2) {
            val totalDzikirAll = totalAstagh + totalSubhan + totalTahlil
            AnchorCard(cornerRadius = 24.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.CardGiftcard, contentDescription = null, tint = AnchorColors.Warm, modifier = Modifier.size(20.dp))
                        Text("Self-Reward Target", style = MaterialTheme.typography.titleMedium)
                    }
                    TextButton(onClick = { showAddRewardDialog = true }) {
                        Text("+ Tambah", color = AnchorColors.Warm, fontWeight = FontWeight.SemiBold)
                    }
                }
                if (settings.milestoneRewards.isEmpty()) {
                    Text(
                        "Belum ada reward. Tambahkan hadiah kecil buatanmu sendiri saat mencapai target Hari Bersih, Level, atau Dzikir!",
                        style = MaterialTheme.typography.bodyMedium
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        settings.milestoneRewards.forEach { reward ->
                            val cur = rewardCurrentValue(reward, cleanDays, level, totalDzikirAll)
                            val reached = cur >= reward.targetValue
                            val pct = (cur.toFloat() / reward.targetValue.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = when {
                                    reward.isClaimed -> AnchorColors.PrimaryDim.copy(alpha = 0.65f)
                                    reached -> AnchorColors.WarmDim
                                    else -> AnchorColors.Bg
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(reward.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                            Text(
                                                "Target: ${reward.targetValue} ${rewardUnitLabel(reward.targetType)} • Saat ini: $cur",
                                                style = MaterialTheme.typography.labelSmall
                                            )
                                            if (reward.note.isNotBlank()) {
                                                Text(reward.note, style = MaterialTheme.typography.labelSmall, color = AnchorColors.TextSecondary)
                                            }
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            when {
                                                reward.isClaimed -> StatusPill("Diklaim ✓", AnchorColors.Primary, AnchorColors.Surface)
                                                reached -> TextButton(onClick = { claimRewardTarget = reward }) {
                                                    Text("Klaim!", fontWeight = FontWeight.Bold, color = AnchorColors.Warm)
                                                }
                                                else -> Text(
                                                    "${reward.targetValue - cur} lagi",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = AnchorColors.TextSecondary
                                                )
                                            }
                                            IconButton(onClick = { editRewardTarget = reward }, modifier = Modifier.size(26.dp)) {
                                                Icon(Icons.Default.Edit, contentDescription = "Edit", modifier = Modifier.size(15.dp), tint = AnchorColors.TextSecondary)
                                            }
                                            IconButton(onClick = { deleteRewardTarget = reward }, modifier = Modifier.size(26.dp)) {
                                                Icon(Icons.Default.Delete, contentDescription = "Hapus", modifier = Modifier.size(15.dp), tint = AnchorColors.TextMuted)
                                            }
                                        }
                                    }
                                    LinearProgressIndicator(
                                        progress = { pct },
                                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(50)),
                                        color = if (reward.isClaimed) AnchorColors.Primary else AnchorColors.Warm,
                                        trackColor = AnchorColors.SurfaceElevated
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Pill Sub-Tabs
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("Ringkasan", "Jurnal Pemicu", "Memory Vault", "Time Capsule", "Checkpoint").forEachIndexed { idx, label ->
                val selected = selectedTab == idx
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (selected) AnchorColors.Primary else AnchorColors.Surface,
                    border = BorderStroke(1.dp, if (selected) AnchorColors.Primary else AnchorColors.Border),
                    modifier = Modifier.clickable { selectedTab = idx }
                ) {
                    Text(
                        label,
                        fontSize = 12.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = if (selected) Color.White else AnchorColors.TextPrimary,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }
        }

        AnimatedContent(
            targetState = selectedTab,
            transitionSpec = {
                (fadeIn(tween(240)) + slideInHorizontally(tween(240, easing = FastOutSlowInEasing)) { if (targetState > initialState) it / 8 else -it / 8 }) togetherWith
                    (fadeOut(tween(160)) + slideOutHorizontally(tween(160)) { if (targetState > initialState) -it / 10 else it / 10 })
            },
            label = "insightsTabContent"
        ) { tab ->
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        when (tab) {
            0 -> {
                // XP vs Urge Chart
                AnchorCard(cornerRadius = 24.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("XP Produktif vs Dorongan", style = MaterialTheme.typography.titleMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            LegendDot(AnchorColors.Primary, "XP")
                            LegendDot(AnchorColors.Danger, "Urge")
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    CorrelationChart(xpLogs = xpLogs, triggers = triggerJournal)
                }

                // Heatmap
                AnchorCard(cornerRadius = 24.dp) {
                    Text("Peta Waktu Rawan (Jam × Hari)", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(10.dp))
                    TriggerHeatmap(triggers = triggerJournal)
                }

                // Dzikir Trio Pastel Cards (matching Stitch!)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DzikirStatTile("$totalAstagh", "Istighfar", AnchorColors.PrimaryDim, AnchorColors.Primary, Modifier.weight(1f))
                    DzikirStatTile("$totalSubhan", "Subhanallah", AnchorColors.SkyDim, AnchorColors.Sky, Modifier.weight(1f))
                    DzikirStatTile("$totalTahlil", "Tahlil", AnchorColors.WarmDim, AnchorColors.Warm, Modifier.weight(1f))
                }

                // Full-width Teal WhatsApp Weekly Summary Button
                Button(
                    onClick = {
                        val partner = settings.accountabilityName.ifBlank { "Partner" }
                        val phone = settings.accountabilityPhone.filter { it.isDigit() }
                        val msg = buildString {
                            append("Assalamualaikum / Halo $partner, laporan mingguan Anchor:\n")
                            append("• Clean Streak: $cleanDays hari\n")
                            append("• Total XP: $totalXp (Level $level)\n")
                            append("• Urge berhasil ditahan: $urgesDefeated×\n")
                            append("• Sesi Dzikir 99× tuntas: ${dzikirLogs.size}×\n")
                            append("Terima kasih sudah menemani & mendoakan!")
                        }
                        val encoded = URLEncoder.encode(msg, "UTF-8")
                        val uri = if (phone.isNotBlank()) Uri.parse("https://wa.me/$phone?text=$encoded") else Uri.parse("https://wa.me/?text=$encoded")
                        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, uri)) }
                    },
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = AnchorColors.Primary)
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Kirim Ringkasan Mingguan", fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = onOpenQuickDzikir,
                    modifier = Modifier.fillMaxWidth().height(46.dp),
                    shape = RoundedCornerShape(50)
                ) {
                    Text("Mulai Dzikir Mandiri 99× (+40 XP)", color = AnchorColors.Primary, fontWeight = FontWeight.SemiBold)
                }

                // Jejak Memory Vault preview with photo thumbnails
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Jejak Memory Vault", style = MaterialTheme.typography.titleMedium)
                    TextButton(onClick = { showMemoryDialog = true }) { Text("+ Tambah") }
                }
                if (memories.isEmpty()) {
                    AnchorCard(cornerRadius = 18.dp) {
                        Text("Belum ada momen tersimpan. Simpan 1 hal baik hari ini!", style = MaterialTheme.typography.bodyMedium)
                    }
                } else {
                    memories.take(3).forEach { mem ->
                        MemoryThumbCard(mem = mem, onDelete = { onDeleteMemory(mem) })
                    }
                }
            }

            1 -> {
                val filteredTriggers = remember(triggerJournal, triggerFilter) {
                    when (triggerFilter) {
                        "Urge" -> triggerJournal.filter { !it.isRelapse && !it.trigger.startsWith("Auto-Block") }
                        "Relapse" -> triggerJournal.filter { it.isRelapse }
                        "Auto-Block" -> triggerJournal.filter { it.trigger.startsWith("Auto-Block") }
                        else -> triggerJournal
                    }
                }
                AnchorCard(cornerRadius = 24.dp) {
                    SectionHeader(
                        title = "Log Pemicu (${filteredTriggers.size})",
                        trailing = { TextButton(onClick = { showTriggerDialog = true }) { Text("+ Catat") } }
                    )
                    Spacer(Modifier.height(6.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Semua", "Urge", "Relapse", "Auto-Block").forEach { f ->
                            FilterChip(selected = triggerFilter == f, onClick = { triggerFilter = f }, label = { Text(f) })
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    if (filteredTriggers.isEmpty()) {
                        Text("Belum ada catatan pada filter \"$triggerFilter\".", style = MaterialTheme.typography.bodyMedium)
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            filteredTriggers.forEach { entry ->
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (entry.isRelapse) AnchorColors.DangerDim else AnchorColors.Bg,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            StatusPill(
                                                text = if (entry.isRelapse) "Relapse" else "Urge Ditahan",
                                                color = if (entry.isRelapse) AnchorColors.Danger else AnchorColors.Primary,
                                                backgroundColor = AnchorColors.Surface
                                            )
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(formatDateTime(entry.timestamp), style = MaterialTheme.typography.labelSmall)
                                                IconButton(onClick = { onDeleteTrigger(entry) }, modifier = Modifier.size(24.dp)) {
                                                    Icon(Icons.Default.Delete, contentDescription = "Hapus", modifier = Modifier.size(16.dp), tint = AnchorColors.TextMuted)
                                                }
                                            }
                                        }
                                        Spacer(Modifier.height(4.dp))
                                        Text(entry.trigger, style = MaterialTheme.typography.titleMedium)
                                        if (entry.note.isNotBlank()) Text(entry.note, style = MaterialTheme.typography.bodyMedium)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            2 -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Semua Momen (${memories.size})", style = MaterialTheme.typography.titleMedium)
                    FilledTonalButton(onClick = { showMemoryDialog = true }) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Hal Baik")
                    }
                }
                if (memories.isEmpty()) {
                    AnchorCard(cornerRadius = 20.dp) {
                        Text("Belum ada momen tersimpan.", style = MaterialTheme.typography.bodyMedium)
                    }
                } else {
                    memories.forEach { mem ->
                        MemoryThumbCard(mem = mem, onDelete = { onDeleteMemory(mem) })
                    }
                }
            }

            3 -> {
                AnchorCard(cornerRadius = 24.dp) {
                    SectionHeader(
                        title = "Time Capsule (${timeCapsules.size})",
                        trailing = { TextButton(onClick = { showCapsuleDialog = true }) { Text("+ Surat") } }
                    )
                    if (timeCapsules.isEmpty()) {
                        Text("Tulis surat untuk dirimu di masa depan saat sedang termotivasi.", style = MaterialTheme.typography.bodyMedium)
                    } else {
                        val now = System.currentTimeMillis()
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            timeCapsules.forEach { cap ->
                                val unlocked = (cap.unlockAtMillis != null && now >= cap.unlockAtMillis) ||
                                    (cap.unlockStreakDays != null && cleanDays >= cap.unlockStreakDays) ||
                                    cap.isOpened
                                Surface(shape = RoundedCornerShape(14.dp), color = AnchorColors.Bg, modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Icon(if (unlocked) Icons.Default.LockOpen else Icons.Default.Lock, contentDescription = null, tint = if (unlocked) AnchorColors.Primary else AnchorColors.Warm, modifier = Modifier.size(18.dp))
                                                Text(cap.title, style = MaterialTheme.typography.titleMedium)
                                            }
                                            IconButton(onClick = { onDeleteCapsule(cap) }, modifier = Modifier.size(24.dp)) {
                                                Icon(Icons.Default.Delete, contentDescription = "Hapus", modifier = Modifier.size(16.dp), tint = AnchorColors.TextMuted)
                                            }
                                        }
                                        Spacer(Modifier.height(4.dp))
                                        if (unlocked) {
                                            Text(cap.content, style = MaterialTheme.typography.bodyMedium, color = AnchorColors.TextPrimary)
                                            if (!cap.isOpened) LaunchedEffect(cap.id) { onOpenCapsule(cap) }
                                        } else {
                                            val lockInfo = buildString {
                                                cap.unlockAtMillis?.let { append("Terbuka ${formatDate(it)}") }
                                                cap.unlockStreakDays?.let {
                                                    if (isNotEmpty()) append(" atau ")
                                                    append("saat streak $it hari (sekarang $cleanDays)")
                                                }
                                            }
                                            Text("Terkunci: $lockInfo", style = MaterialTheme.typography.labelSmall, color = AnchorColors.Warm)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            4 -> {
                AnchorCard(cornerRadius = 24.dp) {
                    SectionHeader(
                        title = "Checkpoint Mingguan",
                        trailing = { TextButton(onClick = { showCheckpointDialog = true }) { Text("+ Isi Refleksi") } }
                    )
                    if (weeklyCheckpoints.isEmpty()) {
                        Text("Diingatkan setiap Minggu malam untuk 3 pertanyaan refleksi singkat.", style = MaterialTheme.typography.bodyMedium)
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            weeklyCheckpoints.forEach { cp ->
                                Surface(shape = RoundedCornerShape(14.dp), color = AnchorColors.Bg, modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(cp.weekKey, style = MaterialTheme.typography.labelSmall, color = AnchorColors.Primary)
                                        Text("Kemenangan: ${cp.biggestWin}", style = MaterialTheme.typography.bodyMedium)
                                        Text("Tantangan: ${cp.hardestMoment}", style = MaterialTheme.typography.bodyMedium)
                                        Text("Rencana: ${cp.nextWeekPlan}", style = MaterialTheme.typography.bodyMedium)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        }
        }

        Spacer(Modifier.height(14.dp))
    }

    // Dialogs
    if (showTriggerDialog) {
        var trigger by remember { mutableStateOf("") }
        var note by remember { mutableStateOf("") }
        var isRelapse by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { showTriggerDialog = false },
            containerColor = AnchorColors.Surface,
            title = { Text("Catat Trigger Journal") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = !isRelapse, onClick = { isRelapse = false }, label = { Text("Urge Ditahan") })
                        FilterChip(selected = isRelapse, onClick = { isRelapse = true }, label = { Text("Relapse") })
                    }
                    OutlinedTextField(value = trigger, onValueChange = { trigger = it }, label = { Text("Pemicu") }, singleLine = true)
                    OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Catatan singkat") }, minLines = 2)
                }
            },
            confirmButton = {
                Button(onClick = { onLogTrigger(trigger, note, isRelapse); showTriggerDialog = false }, enabled = trigger.isNotBlank()) { Text("Simpan") }
            },
            dismissButton = { TextButton(onClick = { showTriggerDialog = false }) { Text("Batal") } }
        )
    }

    if (showCapsuleDialog) {
        var title by remember { mutableStateOf("") }
        var content by remember { mutableStateOf("") }
        var unlockDateMillis by remember { mutableStateOf<Long?>(null) }
        var streakTarget by remember { mutableStateOf("30") }
        AlertDialog(
            onDismissRequest = { showCapsuleDialog = false },
            containerColor = AnchorColors.Surface,
            title = { Text("Tulis Time Capsule") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Judul surat") }, singleLine = true)
                    OutlinedTextField(value = content, onValueChange = { content = it }, label = { Text("Isi pesan untuk dirimu nanti") }, minLines = 3)
                    DatePickerField("Tanggal Buka", unlockDateMillis, onDateSelected = { unlockDateMillis = it })
                    OutlinedTextField(value = streakTarget, onValueChange = { streakTarget = it.filter(Char::isDigit) }, label = { Text("Atau Target Streak (hari)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    enabled = title.isNotBlank() && content.isNotBlank(),
                    onClick = {
                        onAddCapsule(title, content, unlockDateMillis, streakTarget.toIntOrNull()?.takeIf { it > 0 })
                        showCapsuleDialog = false
                    }
                ) { Text("Kunci Surat") }
            },
            dismissButton = { TextButton(onClick = { showCapsuleDialog = false }) { Text("Batal") } }
        )
    }

    if (showMemoryDialog) {
        AddMemoryDialog(
            onDismiss = { showMemoryDialog = false },
            onSave = { content, uri -> onAddMemory(content, uri); showMemoryDialog = false }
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

    editRewardTarget?.let { reward ->
        AddRewardDialog(
            initial = reward,
            onDismiss = { editRewardTarget = null },
            onSave = { title, type, targetVal, note ->
                onUpdateReward(reward.id, title, type, targetVal, note)
                editRewardTarget = null
            }
        )
    }

    deleteRewardTarget?.let { reward ->
        AlertDialog(
            onDismissRequest = { deleteRewardTarget = null },
            containerColor = AnchorColors.Surface,
            title = { Text("Hapus Self-Reward?") },
            text = { Text("Yakin mau menghapus reward \"${reward.title}\"?") },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteReward(reward.id)
                    deleteRewardTarget = null
                }) { Text("Hapus", color = AnchorColors.Danger) }
            },
            dismissButton = {
                TextButton(onClick = { deleteRewardTarget = null }) { Text("Batal") }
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

    if (showCheckpointDialog) {
        var win by remember { mutableStateOf("") }
        var hardest by remember { mutableStateOf("") }
        var plan by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCheckpointDialog = false },
            containerColor = AnchorColors.Surface,
            title = { Text("Checkpoint Mingguan") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = win, onValueChange = { win = it }, label = { Text("1. Kemenangan terbesar minggu ini?") })
                    OutlinedTextField(value = hardest, onValueChange = { hardest = it }, label = { Text("2. Momen tersulit / pemicu?") })
                    OutlinedTextField(value = plan, onValueChange = { plan = it }, label = { Text("3. Fokus perbaikan minggu depan?") })
                }
            },
            confirmButton = {
                Button(enabled = win.isNotBlank() && plan.isNotBlank(), onClick = { onSaveCheckpoint(win, hardest, plan); showCheckpointDialog = false }) {
                    Text("Simpan (+50 XP)")
                }
            },
            dismissButton = { TextButton(onClick = { showCheckpointDialog = false }) { Text("Batal") } }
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
                    if (!mem.photoUri.isNullOrBlank() && File(mem.photoUri).exists()) {
                        AsyncImage(
                            model = File(mem.photoUri),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxWidth().height(150.dp).clip(RoundedCornerShape(12.dp))
                        )
                    }
                }
            },
            confirmButton = { Button(onClick = { randomMemory = null }) { Text("Tutup") } }
        )
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(color))
        Text(label, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun DzikirStatTile(value: String, label: String, bg: Color, fg: Color, modifier: Modifier = Modifier) {
    Surface(shape = RoundedCornerShape(18.dp), color = bg, modifier = modifier) {
        Column(modifier = Modifier.padding(vertical = 14.dp, horizontal = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = fg)
            Text(label, fontSize = 11.sp, color = AnchorColors.TextSecondary, maxLines = 1)
        }
    }
}

@Composable
private fun MemoryThumbCard(mem: MemoryVaultEntity, onDelete: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = AnchorColors.Surface,
        border = BorderStroke(1.dp, AnchorColors.Border),
        shadowElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (!mem.photoUri.isNullOrBlank() && File(mem.photoUri).exists()) {
                AsyncImage(
                    model = File(mem.photoUri),
                    contentDescription = "Foto memori",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(58.dp).clip(RoundedCornerShape(14.dp))
                )
            } else {
                Surface(shape = RoundedCornerShape(14.dp), color = AnchorColors.WarmDim, modifier = Modifier.size(58.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = AnchorColors.Warm)
                    }
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(formatDateTime(mem.createdAt), style = MaterialTheme.typography.labelSmall, color = AnchorColors.Warm)
                Text(mem.content, style = MaterialTheme.typography.bodyMedium, color = AnchorColors.TextPrimary)
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(26.dp)) {
                Icon(Icons.Default.Delete, contentDescription = "Hapus", modifier = Modifier.size(16.dp), tint = AnchorColors.TextMuted)
            }
        }
    }
}

@Composable
private fun CorrelationChart(
    xpLogs: List<XpLogEntity>,
    triggers: List<TriggerJournalEntity>
) {
    val days = remember { (6 downTo 0).map { LocalDate.now().minusDays(it.toLong()) } }
    val dayFmt = remember { DateTimeFormatter.ofPattern("E", Locale.forLanguageTag("id-ID")) }
    val xpByDay = remember(xpLogs) { xpLogs.groupBy { it.dateKey }.mapValues { it.value.sumOf { log -> log.amount } } }
    val urgeByDay = remember(triggers) {
        triggers.groupBy { Instant.ofEpochMilli(it.timestamp).atZone(ZoneId.systemDefault()).toLocalDate().toString() }.mapValues { it.value.size }
    }
    val maxXp = (days.maxOfOrNull { xpByDay[it.toString()] ?: 0 } ?: 100).coerceAtLeast(100)
    val maxUrge = (days.maxOfOrNull { urgeByDay[it.toString()] ?: 0 } ?: 2).coerceAtLeast(2)
    var chartEntered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { chartEntered = true }
    val growth by animateFloatAsState(
        targetValue = if (chartEntered) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessVeryLow),
        label = "chartGrowth"
    )

    Column {
        Canvas(modifier = Modifier.fillMaxWidth().height(126.dp).padding(horizontal = 4.dp)) {
            val slotW = size.width / days.size
            val barW = slotW * 0.24f
            days.forEachIndexed { idx, d ->
                val xpVal = xpByDay[d.toString()] ?: 0
                val urgeVal = urgeByDay[d.toString()] ?: 0
                val xpH = (xpVal.toFloat() / maxXp) * (size.height - 6f) * growth
                val urgeH = (urgeVal.toFloat() / maxUrge) * (size.height - 6f) * growth
                val cx = idx * slotW + slotW / 2f
                drawRoundRect(
                    color = AnchorColors.Primary,
                    topLeft = Offset(cx - barW - 3f, size.height - xpH.coerceAtLeast(10f)),
                    size = Size(barW, xpH.coerceAtLeast(10f)),
                    cornerRadius = CornerRadius(12f, 12f)
                )
                drawRoundRect(
                    color = AnchorColors.Danger,
                    topLeft = Offset(cx + 3f, size.height - urgeH.coerceAtLeast(10f)),
                    size = Size(barW, urgeH.coerceAtLeast(10f)),
                    cornerRadius = CornerRadius(12f, 12f)
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
            days.forEach { d -> Text(dayFmt.format(d).take(1).uppercase(), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold) }
        }
    }
}

@Composable
private fun TriggerHeatmap(triggers: List<TriggerJournalEntity>) {
    val grid = remember(triggers) {
        val counts = Array(3) { IntArray(7) }
        val cal = Calendar.getInstance()
        triggers.forEach { t ->
            cal.timeInMillis = t.timestamp
            val row = when (cal.get(Calendar.HOUR_OF_DAY)) {
                in 5..11 -> 0
                in 12..18 -> 1
                else -> 2
            }
            val dow = when (cal.get(Calendar.DAY_OF_WEEK)) {
                Calendar.MONDAY -> 0
                Calendar.TUESDAY -> 1
                Calendar.WEDNESDAY -> 2
                Calendar.THURSDAY -> 3
                Calendar.FRIDAY -> 4
                Calendar.SATURDAY -> 5
                else -> 6
            }
            counts[row][dow]++
        }
        counts
    }
    val maxCount = remember(grid) { grid.maxOf { row -> row.maxOrNull() ?: 0 }.coerceAtLeast(1) }
    val rowLabels = listOf("Pagi", "Siang", "Malam")
    val dayLabels = listOf("Sen", "Sel", "Rab", "Kam", "Jum", "Sab", "Min")

    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(modifier = Modifier.fillMaxWidth()) {
            Spacer(Modifier.width(44.dp))
            dayLabels.forEach { Text(it, style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1f)) }
        }
        rowLabels.forEachIndexed { r, lbl ->
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(lbl, style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(44.dp))
                for (c in 0..6) {
                    val count = grid[r][c]
                    val bg = if (count == 0) AnchorColors.SurfaceElevated else AnchorColors.Danger.copy(alpha = (0.3f + 0.7f * count / maxCount).coerceIn(0.3f, 1f))
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(24.dp)
                            .padding(2.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .background(bg)
                    )
                }
            }
        }
    }
}
