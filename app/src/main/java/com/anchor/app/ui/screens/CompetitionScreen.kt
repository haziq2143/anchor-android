package com.anchor.app.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.anchor.app.data.local.ChecklistItem
import com.anchor.app.data.local.CompetitionEntity
import com.anchor.app.data.local.CompetitionStatus
import com.anchor.app.ui.components.AnchorCard
import com.anchor.app.ui.components.AnimatedCheckCircle
import com.anchor.app.ui.components.CircularGauge
import com.anchor.app.ui.components.DatePickerField
import com.anchor.app.ui.components.StaggeredReveal
import com.anchor.app.ui.components.StatusPill
import com.anchor.app.ui.components.daysUntil
import com.anchor.app.ui.components.formatRupiah
import com.anchor.app.ui.theme.AnchorColors
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Composable
fun CompetitionScreen(
    competitions: List<CompetitionEntity>,
    onSaveCompetition: (CompetitionEntity) -> Unit,
    onDeleteCompetition: (CompetitionEntity) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val clipboard = LocalClipboardManager.current
    val json = remember { Json { ignoreUnknownKeys = true } }

    val tabs = listOf(
        CompetitionStatus.ACTIVE to "Aktif",
        CompetitionStatus.WISHLIST to "Wishlist",
        CompetitionStatus.PENDING_RESULT to "Menunggu",
        CompetitionStatus.COMPLETED to "Selesai"
    )
    var selectedTab by remember { mutableIntStateOf(0) }
    var editingComp by remember { mutableStateOf<CompetitionEntity?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }
    var celebrationComp by remember { mutableStateOf<CompetitionEntity?>(null) }

    val currentStatus = tabs[selectedTab].first
    val filtered = competitions.filter { it.status == currentStatus }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        // Header + Circular Mint '+' Button
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Tracker Lomba", style = MaterialTheme.typography.headlineLarge)
                Text("Karya nyata & portofolio terukur", style = MaterialTheme.typography.labelMedium)
            }
            Surface(
                shape = CircleShape,
                color = AnchorColors.PrimaryDim,
                modifier = Modifier.size(44.dp).clickable { showAddDialog = true }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Add, contentDescription = "Tambah Lomba", tint = AnchorColors.Primary)
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        // Horizontal Pill Status Tabs
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            tabs.forEachIndexed { idx, (st, label) ->
                val count = competitions.count { it.status == st }
                val selected = selectedTab == idx
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (selected) AnchorColors.Primary else AnchorColors.Surface,
                    border = BorderStroke(1.dp, if (selected) AnchorColors.Primary else AnchorColors.Border),
                    modifier = Modifier.clickable { selectedTab = idx }
                ) {
                    Text(
                        text = "$label ($count)",
                        fontSize = 12.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = if (selected) Color.White else AnchorColors.TextPrimary,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        AnimatedContent(
            targetState = selectedTab,
            transitionSpec = {
                (fadeIn(tween(240)) + slideInHorizontally(tween(240, easing = FastOutSlowInEasing)) { if (targetState > initialState) it / 8 else -it / 8 }) togetherWith
                    (fadeOut(tween(160)) + slideOutHorizontally(tween(160)) { if (targetState > initialState) -it / 10 else it / 10 })
            },
            label = "compTabContent"
        ) { tabIdx ->
            val st = tabs[tabIdx].first
            val tabItems = competitions.filter { it.status == st }
            if (tabItems.isEmpty()) {
                AnchorCard(cornerRadius = 22.dp) {
                    Text("Belum ada lomba di status \"${tabs[tabIdx].second}\". Ketuk tombol + di kanan atas.", style = MaterialTheme.typography.bodyMedium)
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    items(tabItems, key = { it.id }) { comp ->
                        StaggeredReveal(index = 0) {
                        CompetitionCard(
                            comp = comp,
                            json = json,
                            onEdit = { editingComp = comp },
                            onDelete = { onDeleteCompetition(comp) },
                            onToggleChecklist = { updatedChecklist ->
                                val newJson = json.encodeToString(updatedChecklist)
                                onSaveCompetition(comp.copy(checklistJson = newJson))
                            },
                            onCopyCv = {
                                val summary = buildString {
                                    append("• ${comp.name}")
                                    if (comp.category.isNotBlank()) append(" (${comp.category})")
                                    if (!comp.result.isNullOrBlank()) append(" — ${comp.result}")
                                    append("\n  Status: Selesai")
                                    if (!comp.prizeInfo.isNullOrBlank()) append(" | Hadiah/Apresiasi: ${comp.prizeInfo}")
                                    if (!comp.certificateUrl.isNullOrBlank()) append("\n  Sertifikat: ${comp.certificateUrl}")
                                    if (comp.evaluation.isNotBlank()) append("\n  Catatan: ${comp.evaluation}")
                                }
                                clipboard.setText(AnnotatedString(summary))
                                onShowMessage("Ringkasan CV / LinkedIn disalin ke clipboard!")
                            },
                            onOpenCelebration = { celebrationComp = comp }
                        )
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog || editingComp != null) {
        CompetitionEditorDialog(
            initial = editingComp ?: CompetitionEntity(name = "", status = currentStatus),
            json = json,
            onDismiss = { showAddDialog = false; editingComp = null },
            onSave = { saved ->
                onSaveCompetition(saved)
                showAddDialog = false
                editingComp = null
                if (saved.status == CompetitionStatus.COMPLETED &&
                    (saved.result == "Juara" || saved.result == "Finalis") &&
                    !saved.selfReward.isNullOrBlank() &&
                    !saved.isRewardClaimed
                ) {
                    celebrationComp = saved
                }
            }
        )
    }

    celebrationComp?.let { comp ->
        var claimed by remember(comp.id) { mutableStateOf(comp.isRewardClaimed) }
        AlertDialog(
            onDismissRequest = { celebrationComp = null },
            containerColor = AnchorColors.Surface,
            icon = { Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = AnchorColors.Warm, modifier = Modifier.size(40.dp)) },
            title = { Text("Selamat atas ${comp.result ?: "Pencapaianmu"}!") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Kamu berhasil menuntaskan ${comp.name}. Waktunya klaim self-reward:", style = MaterialTheme.typography.bodyMedium)
                    Surface(shape = RoundedCornerShape(12.dp), color = AnchorColors.WarmDim, modifier = Modifier.fillMaxWidth()) {
                        Text(comp.selfReward.orEmpty(), style = MaterialTheme.typography.titleMedium, color = AnchorColors.Warm, modifier = Modifier.padding(12.dp))
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = claimed, onCheckedChange = { claimed = it })
                        Text("Sudah Diklaim")
                    }
                }
            },
            confirmButton = {
                Button(onClick = { onSaveCompetition(comp.copy(isRewardClaimed = claimed)); celebrationComp = null }) { Text("Simpan") }
            }
        )
    }
}

@Composable
private fun CompetitionCard(
    comp: CompetitionEntity,
    json: Json,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onToggleChecklist: (List<ChecklistItem>) -> Unit,
    onCopyCv: () -> Unit,
    onOpenCelebration: () -> Unit
) {
    val checklist = remember(comp.checklistJson) {
        runCatching { json.decodeFromString<List<ChecklistItem>>(comp.checklistJson) }.getOrDefault(emptyList())
    }
    val subDays = daysUntil(comp.submissionDeadline ?: comp.registrationDeadline)
    val gaugePct = if (checklist.isNotEmpty() && comp.status == CompetitionStatus.WISHLIST) {
        checklist.count { it.done }.toFloat() / checklist.size
    } else (comp.progressPercent / 100f).coerceIn(0f, 1f)

    AnchorCard(cornerRadius = 24.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                // Top Pills: H-X + Lunas/Gratis
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (subDays != null && comp.status != CompetitionStatus.COMPLETED) {
                        val urgent = subDays <= 3
                        StatusPill(
                            text = "H-${subDays.coerceAtLeast(0)}",
                            color = if (urgent) AnchorColors.Danger else AnchorColors.Warm,
                            backgroundColor = if (urgent) AnchorColors.DangerDim else AnchorColors.WarmDim
                        )
                    }
                    val feePill = when {
                        comp.registrationFee == null || comp.registrationFee == 0L -> "Gratis"
                        comp.isFeePaid -> "Lunas"
                        else -> formatRupiah(comp.registrationFee)
                    }
                    StatusPill(
                        text = feePill,
                        color = if (feePill == "Lunas" || feePill == "Gratis") AnchorColors.Primary else AnchorColors.TextSecondary,
                        backgroundColor = if (feePill == "Lunas" || feePill == "Gratis") AnchorColors.PrimaryDim else AnchorColors.SurfaceElevated
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(comp.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                if (comp.category.isNotBlank()) {
                    Text(comp.category, style = MaterialTheme.typography.labelMedium, color = AnchorColors.TextSecondary)
                }
            }

            // Right Circular Completion Gauge
            CircularGauge(
                progress = gaugePct,
                modifier = Modifier.size(56.dp),
                strokeWidth = 5.5.dp,
                color = AnchorColors.Primary,
                endColor = AnchorColors.PrimaryLight
            ) {
                Text("${(gaugePct * 100).toInt()}%", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = AnchorColors.TextPrimary)
            }
        }

        // Amber Prize + Self-Reward Strip
        if (!comp.prizeInfo.isNullOrBlank() || !comp.selfReward.isNullOrBlank()) {
            Spacer(Modifier.height(10.dp))
            val rewardText = buildString {
                if (!comp.prizeInfo.isNullOrBlank()) append("Hadiah ${comp.prizeInfo}")
                if (!comp.selfReward.isNullOrBlank()) {
                    if (isNotEmpty()) append(" · ")
                    append("Reward: ${comp.selfReward}")
                }
            }
            Surface(shape = RoundedCornerShape(10.dp), color = AnchorColors.WarmDim, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Default.EmojiEvents, contentDescription = null, modifier = Modifier.size(14.dp), tint = AnchorColors.Warm)
                    Text(rewardText, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = AnchorColors.Warm)
                }
            }
        }

        if (comp.status == CompetitionStatus.ACTIVE) {
            Spacer(Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { gaugePct },
                modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp)),
                color = AnchorColors.Primary,
                trackColor = AnchorColors.SurfaceElevated
            )
            if (comp.teamNotes.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text("Tim: ${comp.teamNotes}", style = MaterialTheme.typography.bodyMedium)
            }
            if (!comp.importantLinks.isNullOrBlank()) {
                Text("Link: ${comp.importantLinks}", style = MaterialTheme.typography.labelSmall, color = AnchorColors.Primary)
            }
        }

        if (checklist.isNotEmpty() && comp.status != CompetitionStatus.COMPLETED) {
            Spacer(Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                checklist.forEachIndexed { idx, item ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.clickable {
                            val updated = checklist.toMutableList()
                            updated[idx] = item.copy(done = !item.done)
                            onToggleChecklist(updated)
                        }
                    ) {
                        AnimatedCheckCircle(
                            checked = item.done,
                            size = 20.dp,
                            onToggle = {
                                val updated = checklist.toMutableList()
                                updated[idx] = item.copy(done = !item.done)
                                onToggleChecklist(updated)
                            }
                        )
                        Text(
                            item.text,
                            style = MaterialTheme.typography.bodyMedium,
                            textDecoration = if (item.done) TextDecoration.LineThrough else TextDecoration.None
                        )
                    }
                }
            }
        }

        if (comp.status == CompetitionStatus.COMPLETED) {
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                StatusPill(
                    text = comp.result ?: "Peserta",
                    color = if (comp.result == "Juara" || comp.result == "Finalis") AnchorColors.Primary else AnchorColors.TextSecondary,
                    backgroundColor = if (comp.result == "Juara" || comp.result == "Finalis") AnchorColors.PrimaryDim else AnchorColors.SurfaceElevated
                )
                if ((comp.result == "Juara" || comp.result == "Finalis") && !comp.selfReward.isNullOrBlank() && !comp.isRewardClaimed) {
                    TextButton(onClick = onOpenCelebration) { Text("Klaim Reward!", color = AnchorColors.Warm) }
                }
            }
            if (comp.evaluation.isNotBlank()) Text("Evaluasi: ${comp.evaluation}", style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(8.dp))
            OutlinedButton(onClick = onCopyCv, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(50)) {
                Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Copy Ringkasan CV / LinkedIn")
            }
        }

        Spacer(Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            IconButton(onClick = onEdit, modifier = Modifier.size(30.dp)) {
                Icon(Icons.Default.Edit, contentDescription = "Edit", modifier = Modifier.size(17.dp), tint = AnchorColors.TextSecondary)
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(30.dp)) {
                Icon(Icons.Default.Delete, contentDescription = "Hapus", modifier = Modifier.size(17.dp), tint = AnchorColors.TextMuted)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CompetitionEditorDialog(
    initial: CompetitionEntity,
    json: Json,
    onDismiss: () -> Unit,
    onSave: (CompetitionEntity) -> Unit
) {
    var name by remember { mutableStateOf(initial.name) }
    var category by remember { mutableStateOf(initial.category) }
    var status by remember { mutableStateOf(initial.status) }
    var regDeadlineMillis by remember { mutableStateOf(initial.registrationDeadline) }
    var subDeadlineMillis by remember { mutableStateOf(initial.submissionDeadline) }
    var feeStr by remember { mutableStateOf(initial.registrationFee?.toString().orEmpty()) }
    var isFeePaid by remember { mutableStateOf(initial.isFeePaid) }
    var prizeInfo by remember { mutableStateOf(initial.prizeInfo.orEmpty()) }
    var selfReward by remember { mutableStateOf(initial.selfReward.orEmpty()) }
    var guideUrl by remember { mutableStateOf(initial.guideUrl.orEmpty()) }
    var importantLinks by remember { mutableStateOf(initial.importantLinks.orEmpty()) }
    var progress by remember { mutableFloatStateOf(initial.progressPercent.toFloat()) }
    var teamNotes by remember { mutableStateOf(initial.teamNotes) }
    var checklistRaw by remember {
        val list = runCatching { json.decodeFromString<List<ChecklistItem>>(initial.checklistJson) }.getOrDefault(emptyList())
        mutableStateOf(list.joinToString("\n") { it.text })
    }
    var result by remember { mutableStateOf(initial.result ?: "Peserta") }
    var evaluation by remember { mutableStateOf(initial.evaluation) }
    var certificateUrl by remember { mutableStateOf(initial.certificateUrl.orEmpty()) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth().fillMaxHeight(0.88f),
            shape = RoundedCornerShape(24.dp),
            color = AnchorColors.Surface,
            border = BorderStroke(1.dp, AnchorColors.Border)
        ) {
            Column(
                modifier = Modifier.padding(18.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(if (initial.id == 0L) "Tambah Lomba" else "Edit Lomba", style = MaterialTheme.typography.titleLarge)
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nama lomba *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Kategori / bidang") }, singleLine = true, modifier = Modifier.fillMaxWidth())

                Text("Status Lomba:", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        CompetitionStatus.ACTIVE to "Aktif",
                        CompetitionStatus.WISHLIST to "Wishlist",
                        CompetitionStatus.PENDING_RESULT to "Menunggu",
                        CompetitionStatus.COMPLETED to "Selesai"
                    ).forEach { (st, lbl) ->
                        FilterChip(selected = status == st, onClick = { status = st }, label = { Text(lbl) })
                    }
                }

                DatePickerField("Deadline Daftar", regDeadlineMillis, onDateSelected = { regDeadlineMillis = it })
                DatePickerField("Deadline Karya", subDeadlineMillis, onDateSelected = { subDeadlineMillis = it })
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = feeStr,
                        onValueChange = { feeStr = it.filter(Char::isDigit) },
                        label = { Text("Biaya Rp (opsional)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = isFeePaid, onCheckedChange = { isFeePaid = it })
                        Text("Lunas")
                    }
                }
                OutlinedTextField(value = prizeInfo, onValueChange = { prizeInfo = it }, label = { Text("Nominal / info hadiah (opsional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = selfReward, onValueChange = { selfReward = it }, label = { Text("Self-Reward jika menang (opsional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = guideUrl, onValueChange = { guideUrl = it }, label = { Text("Link panduan / pendaftaran") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = importantLinks, onValueChange = { importantLinks = it }, label = { Text("Arsip link penting (Drive/Figma/GitHub)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = checklistRaw, onValueChange = { checklistRaw = it }, label = { Text("Checklist berkas (1 baris per item)") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("KTM / KTP", "Twibbon & Follow", "Proposal / Deck", "Video Demo", "Source Code", "Bukti Bayar").forEach { preset ->
                        AssistChip(
                            onClick = {
                                val existing = checklistRaw.lines().map { it.trim() }.filter { it.isNotEmpty() }
                                if (preset !in existing) checklistRaw = (existing + preset).joinToString("\n")
                            },
                            label = { Text("+ $preset") }
                        )
                    }
                }

                if (status == CompetitionStatus.ACTIVE) {
                    Text("Progres pengerjaan: ${progress.toInt()}%", style = MaterialTheme.typography.labelMedium)
                    Slider(value = progress, onValueChange = { progress = it }, valueRange = 0f..100f)
                    OutlinedTextField(value = teamNotes, onValueChange = { teamNotes = it }, label = { Text("Catatan tim") }, modifier = Modifier.fillMaxWidth())
                }
                if (status == CompetitionStatus.COMPLETED) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Juara", "Finalis", "Peserta").forEach { res ->
                            FilterChip(selected = result == res, onClick = { result = res }, label = { Text(res) })
                        }
                    }
                    OutlinedTextField(value = evaluation, onValueChange = { evaluation = it }, label = { Text("Evaluasi singkat") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = certificateUrl, onValueChange = { certificateUrl = it }, label = { Text("Link sertifikat") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("Batal") }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        enabled = name.isNotBlank(),
                        onClick = {
                            val items = checklistRaw.lines().map { it.trim() }.filter { it.isNotEmpty() }.map { ChecklistItem(it) }
                            onSave(
                                initial.copy(
                                    name = name.trim(),
                                    category = category.trim(),
                                    status = status,
                                    registrationDeadline = regDeadlineMillis,
                                    submissionDeadline = subDeadlineMillis,
                                    registrationFee = feeStr.toLongOrNull(),
                                    isFeePaid = isFeePaid,
                                    prizeInfo = prizeInfo.trim().ifBlank { null },
                                    selfReward = selfReward.trim().ifBlank { null },
                                    guideUrl = guideUrl.trim().ifBlank { null },
                                    importantLinks = importantLinks.trim().ifBlank { null },
                                    checklistJson = json.encodeToString(items),
                                    progressPercent = progress.toInt(),
                                    teamNotes = teamNotes.trim(),
                                    result = if (status == CompetitionStatus.COMPLETED) result else initial.result,
                                    evaluation = evaluation.trim(),
                                    certificateUrl = certificateUrl.trim().ifBlank { null }
                                )
                            )
                        }
                    ) { Text("Simpan") }
                }
            }
        }
    }
}
