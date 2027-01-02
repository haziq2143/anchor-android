package com.anchor.app.ui.screens

import android.Manifest
import android.app.admin.DevicePolicyManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.anchor.app.BuildConfig
import com.anchor.app.data.local.AnchorSettings
import com.anchor.app.data.local.BlocklistPresets
import com.anchor.app.data.local.CompanionProvider
import com.anchor.app.data.local.CompanionTone
import com.anchor.app.data.local.StrictChangeType
import com.anchor.app.service.AnchorAccessibilityService
import com.anchor.app.service.AnchorDeviceAdminReceiver
import com.anchor.app.service.CompanionChatEngine
import com.anchor.app.service.NotificationScheduler
import com.anchor.app.service.UpdateChecker
import com.anchor.app.service.UpdateInfo
import com.anchor.app.service.UsageStatsHelper
import com.anchor.app.service.VoiceNoteManager
import com.anchor.app.ui.components.AnchorCard
import com.anchor.app.ui.components.AppPickerDialog
import com.anchor.app.ui.components.SectionHeader
import com.anchor.app.ui.components.StaggeredReveal
import com.anchor.app.ui.components.TimePickerField
import com.anchor.app.ui.theme.AnchorColors
import kotlinx.coroutines.launch
import java.io.File

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: AnchorSettings,
    onUpdateSettings: ((AnchorSettings) -> AnchorSettings) -> Unit,
    onPickPhoto: (Uri) -> Unit,
    onPickCompanionAvatar: (Uri) -> Unit,
    onPickVoice: (Uri) -> Unit,
    onSetVoicePath: (String) -> Unit,
    onTogglePanicShake: (Boolean) -> Unit,
    onRequestStrictChange: (type: String, value: String, label: String) -> Unit,
    onCancelStrictChange: (id: String) -> Unit,
    onApplyDueStrictChange: (id: String) -> Unit,
    onShowMessage: (String) -> Unit,
    onExportBackup: (Uri) -> Unit,
    onImportBackup: (Uri) -> Unit
) {
    val context = LocalContext.current
    val clipboard = remember { context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager }
    val uiScope = rememberCoroutineScope()
    val voiceManager = remember { VoiceNoteManager(context) }
    DisposableEffect(Unit) { onDispose { voiceManager.release() } }

    var isCheckingUpdate by remember { mutableStateOf(false) }
    var updateInfo by remember { mutableStateOf<UpdateInfo?>(null) }
    var updateError by remember { mutableStateOf<String?>(null) }
    var showImportCodeDialog by remember { mutableStateOf(false) }
    var importCodeDraft by remember { mutableStateOf("") }
    var testKeywordInput by remember { mutableStateOf("") }
    var newDopamineItem by remember { mutableStateOf("") }
    var showApiTutorialDialog by remember { mutableStateOf(false) }
    var compNameInput by remember(settings.companionName) { mutableStateOf(settings.companionName) }
    var compPersonaInput by remember(settings.companionPersonaPrompt) { mutableStateOf(settings.companionPersonaPrompt) }
    var compKeyInput by remember(settings.companionApiKey) { mutableStateOf(settings.companionApiKey) }
    var compModelInput by remember(settings.companionModel) { mutableStateOf(settings.companionModel) }
    var isTestingApi by remember { mutableStateOf(false) }
    var apiTestMessage by remember { mutableStateOf<String?>(null) }
    var apiTestOk by remember { mutableStateOf(false) }

    var isRecording by remember { mutableStateOf(false) }
    var isPlaying by remember { mutableStateOf(false) }

    var nameInput by remember(settings.userName) { mutableStateOf(settings.userName) }
    var hoursInput by remember(settings.estimatedHoursSavedPerDay) { mutableStateOf(settings.estimatedHoursSavedPerDay.toString()) }
    var moneyInput by remember(settings.estimatedMoneySavedPerDay) { mutableStateOf(settings.estimatedMoneySavedPerDay.toString()) }
    var partnerName by remember(settings.accountabilityName) { mutableStateOf(settings.accountabilityName) }
    var partnerPhone by remember(settings.accountabilityPhone) { mutableStateOf(settings.accountabilityPhone) }
    var newQuote by remember { mutableStateOf("") }
    var newKeyword by remember { mutableStateOf("") }
    var newPlayStoreKeyword by remember { mutableStateOf("") }
    var pinDraft by remember(settings.appLockPin) { mutableStateOf(settings.appLockPin) }
    var budgetAppPkg by remember { mutableStateOf("") }
    var budgetMinutes by remember { mutableStateOf("20") }

    var activePicker by remember { mutableStateOf<String?>(null) }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) onPickPhoto(uri)
    }
    val avatarPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) onPickCompanionAvatar(uri)
    }
    val audioPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) onPickVoice(uri)
    }
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) onExportBackup(uri)
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onImportBackup(uri)
    }
    val micPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            voiceManager.startRecording()
            isRecording = true
        }
    }
    val runtimePermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}

    val scroll = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scroll)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Column {
            Text("Settings & Proteksi", style = MaterialTheme.typography.headlineLarge)
            Text("Atur pengaman, whitelist, & media pengingat • v${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.labelMedium)
        }

        // Strict Mode Pending Cooldown Banner (only shown when items are waiting)
        if (settings.pendingStrictChanges.isNotEmpty()) {
            AnchorCard(borderColor = AnchorColors.Warm.copy(alpha = 0.55f)) {
                Text("Perubahan Menunggu Cooldown (24 Jam)", style = MaterialTheme.typography.titleMedium, color = AnchorColors.Warm)
                Spacer(Modifier.height(6.dp))
                val nowMs = System.currentTimeMillis()
                settings.pendingStrictChanges.forEach { ch ->
                    val leftMs = (ch.executeAfterMillis - nowMs).coerceAtLeast(0L)
                    val due = leftMs == 0L
                    val leftHours = leftMs / 3_600_000L
                    val leftMins = (leftMs % 3_600_000L) / 60_000L
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = AnchorColors.WarmDim,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(ch.label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = AnchorColors.TextPrimary)
                            Text(
                                if (due) "Cooldown selesai — siap diterapkan." else "Sisa ${leftHours}j ${leftMins}m",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (due) AnchorColors.Primary else AnchorColors.Warm
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextButton(onClick = { onCancelStrictChange(ch.id) }) {
                                    Text("Batalkan", color = AnchorColors.Primary)
                                }
                                if (due) {
                                    TextButton(onClick = { onApplyDueStrictChange(ch.id) }) {
                                        Text("Terapkan", color = AnchorColors.Danger)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // In-App GitHub Update Checker Card
        AnchorCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Pembaruan Anchor", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Versi terpasang: v${BuildConfig.VERSION_NAME}",
                        style = MaterialTheme.typography.labelSmall
                    )
                }
                FilledTonalButton(
                    onClick = {
                        if (!isCheckingUpdate) {
                            isCheckingUpdate = true
                            updateError = null
                            uiScope.launch {
                                UpdateChecker.checkForUpdate(BuildConfig.VERSION_NAME)
                                    .onSuccess { info -> updateInfo = info }
                                    .onFailure { err -> updateError = err.message ?: "Gagal cek update" }
                                isCheckingUpdate = false
                            }
                        }
                    },
                    enabled = !isCheckingUpdate
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (isCheckingUpdate) "Cek..." else "Cek Update")
                }
            }
            updateError?.let { msg ->
                Spacer(Modifier.height(6.dp))
                Text(msg, style = MaterialTheme.typography.labelSmall, color = AnchorColors.Danger)
            }
            updateInfo?.let { info ->
                Spacer(Modifier.height(8.dp))
                if (info.hasUpdate) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = AnchorColors.PrimaryDim,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                "Update baru tersedia: v${info.latestVersion}",
                                fontWeight = FontWeight.Bold,
                                color = AnchorColors.Primary,
                                fontSize = 13.sp
                            )
                            if (info.notes.isNotBlank()) {
                                Text(info.notes.take(180), style = MaterialTheme.typography.labelSmall, color = AnchorColors.TextSecondary)
                            }
                            Button(
                                onClick = {
                                    val target = info.apkDownloadUrl ?: info.releaseUrl
                                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(target))) }
                                },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(50)
                            ) {
                                Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (info.apkDownloadUrl != null) "Download APK v${info.latestVersion}" else "Buka Halaman Release")
                            }
                        }
                    }
                } else {
                    Text("✓ Kamu sudah memakai versi terbaru (v${info.latestVersion}).", style = MaterialTheme.typography.labelSmall, color = AnchorColors.Primary)
                }
            }
            Spacer(Modifier.height(4.dp))
            Text("Catatan: Internet hanya dipakai saat kamu menekan Cek Update. Semua data & blokir tetap 100% lokal.", style = MaterialTheme.typography.labelSmall)
        }

        // Personal Profile & Recovery
        StaggeredReveal(index = 0) {
        AnchorCard {
            Text("Profil & Estimasi Recovery", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(value = nameInput, onValueChange = { nameInput = it }, label = { Text("Nama sapaan") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = hoursInput,
                    onValueChange = { hoursInput = it },
                    label = { Text("Jam/hari") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = moneyInput,
                    onValueChange = { moneyInput = it.filter(Char::isDigit) },
                    label = { Text("Uang/hari (Rp)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = {
                    onUpdateSettings {
                        it.copy(
                            userName = nameInput.trim().ifBlank { "Kawan" },
                            estimatedHoursSavedPerDay = hoursInput.toDoubleOrNull() ?: 1.5,
                            estimatedMoneySavedPerDay = moneyInput.toLongOrNull() ?: 0L
                        )
                    }
                },
                modifier = Modifier.align(Alignment.End)
            ) { Text("Simpan Profil") }
        }
        }

        // SOS Media & Self-Notes
        StaggeredReveal(index = 1) {
        AnchorCard {
            Text("Media Pengingat SOS Lockout", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { photoPicker.launch("image/*") }, modifier = Modifier.weight(1f)) {
                    Text(if (settings.lovedOnePhotoPath != null) "Ganti Foto ✓" else "Pilih Foto")
                }
                OutlinedButton(onClick = { audioPicker.launch("audio/*") }, modifier = Modifier.weight(1f)) {
                    Text("Pilih Audio")
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(
                    onClick = {
                        if (isRecording) {
                            val saved = voiceManager.stopRecording()
                            isRecording = false
                            if (saved != null) onSetVoicePath(saved)
                        } else {
                            if (UsageStatsHelper.hasPermission(context, Manifest.permission.RECORD_AUDIO)) {
                                voiceManager.startRecording()
                                isRecording = true
                            } else {
                                micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        }
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(if (isRecording) Icons.Default.Stop else Icons.Default.Mic, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (isRecording) "Stop Rekam" else "Rekam (maks 20d)")
                }
                if (!settings.voiceNotePath.isNullOrBlank() && File(settings.voiceNotePath).exists()) {
                    OutlinedButton(
                        onClick = {
                            if (isPlaying) {
                                voiceManager.stopPlaying(); isPlaying = false
                            } else {
                                isPlaying = true
                                voiceManager.play(settings.voiceNotePath) { isPlaying = false }
                            }
                        }
                    ) {
                        Icon(if (isPlaying) Icons.Default.Stop else Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (isPlaying) "Stop" else "Putar")
                    }
                }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = AnchorColors.Border)
            Text("Daftar Kata-Kata Janji (Acak di SOS)", style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(
                    value = newQuote,
                    onValueChange = { newQuote = it },
                    placeholder = { Text("Tambah kalimat pengingat...") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = {
                    val trimmed = newQuote.trim()
                    if (trimmed.isNotEmpty()) {
                        val ts = System.currentTimeMillis()
                        onUpdateSettings {
                            it.copy(
                                selfNotes = (it.selfNotes + trimmed).filter { n -> n.isNotBlank() },
                                recentAddedTimestamps = it.recentAddedTimestamps + ("note:$trimmed" to ts)
                            )
                        }
                        newQuote = ""
                    }
                }) { Icon(Icons.Default.Add, contentDescription = "Tambah", tint = AnchorColors.Primary) }
            }
            settings.selfNotes.forEachIndexed { idx, q ->
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("• $q", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    if (settings.selfNotes.size > 1) {
                        IconButton(onClick = {
                            onRequestStrictChange(
                                StrictChangeType.REMOVE_SELF_NOTE,
                                q,
                                "Hapus kalimat janji"
                            )
                        }, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Default.Delete, contentDescription = "Hapus", modifier = Modifier.size(16.dp), tint = AnchorColors.TextMuted)
                        }
                    }
                }
            }
        }
        }

        // Lockout Duration, Panic Shake & Mini-Quest
        StaggeredReveal(index = 2) {
        AnchorCard {
            Text("Kontrol SOS & Sensor", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            Text("Durasi SOS Lockout default:", style = MaterialTheme.typography.labelMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(5, 10, 15, 30).forEach { m ->
                    FilterChip(
                        selected = settings.lockoutDurationMinutes == m,
                        onClick = { onUpdateSettings { it.copy(lockoutDurationMinutes = m) } },
                        label = { Text("${m}m") }
                    )
                }
            }
            SwitchRow("Strict Mode (Cooldown 24j untuk hapus/matikan proteksi)", settings.strictModeEnabled) { enabled ->
                if (enabled) {
                    onUpdateSettings { it.copy(strictModeEnabled = true) }
                    onShowMessage("Strict Mode aktif! Masa tenggang salah ketik: 2 menit.")
                } else {
                    onRequestStrictChange(
                        StrictChangeType.DISABLE_STRICT_MODE,
                        "",
                        "Matikan Strict Mode"
                    )
                }
            }
            Text(
                "Menambah blokir tetap instan. Kata yang baru ditambah bisa dihapus dalam 2 menit (grace period). Setelah itu, pelemahan proteksi menunggu 24 jam.",
                style = MaterialTheme.typography.labelSmall
            )
            SwitchRow("Smart Alert Jam Rawan (15m sebelum pola puncak)", settings.smartAlertEnabled) { enabled ->
                onUpdateSettings { it.copy(smartAlertEnabled = enabled) }
            }
            SwitchRow("Panic Shake (Goyang kuat 3x → SOS)", settings.panicShakeEnabled) { enabled ->
                if (enabled) {
                    onTogglePanicShake(true)
                } else {
                    onRequestStrictChange(
                        StrictChangeType.DISABLE_PANIC_SHAKE,
                        "",
                        "Matikan Panic Shake"
                    )
                }
            }
            SwitchRow("Mini-Quest 50 Langkah (buka lebih awal)", settings.miniQuestStepsEnabled) { enabled ->
                onUpdateSettings { it.copy(miniQuestStepsEnabled = enabled) }
            }
            SwitchRow("Proteksi Uninstall / App Info Anchor 24 Jam", settings.alwaysProtectAppInfo) { enabled ->
                if (enabled) {
                    onUpdateSettings { it.copy(alwaysProtectAppInfo = true) }
                } else {
                    onRequestStrictChange(
                        StrictChangeType.DISABLE_APP_INFO_PROTECT,
                        "",
                        "Matikan Proteksi App Info"
                    )
                }
            }
            SwitchRow("Anti-Spam Cooldown Dzikir (400ms/ketuk)", settings.dzikirCooldownEnabled) { enabled ->
                onUpdateSettings { it.copy(dzikirCooldownEnabled = enabled) }
            }
            SwitchRow("Suara Tasbih & Chime Dzikir Offline", settings.dzikirSoundEnabled) { enabled ->
                onUpdateSettings { it.copy(dzikirSoundEnabled = enabled) }
            }
            SwitchRow("Putar Otomatis Voice Note saat Lockout", settings.autoPlayVoiceNote) { enabled ->
                onUpdateSettings { it.copy(autoPlayVoiceNote = enabled) }
            }
            SwitchRow("Blokir Mode Incognito / Tab Samaran", settings.blockIncognito) { enabled ->
                onUpdateSettings { it.copy(blockIncognito = enabled) }
            }
        }
        }

        // Whitelists & Trigger Apps
        AnchorCard {
            Text("Whitelist & Aplikasi Pemicu", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { activePicker = "sos" }, modifier = Modifier.weight(1f)) {
                    Text("SOS (${settings.sosWhitelist.size})", maxLines = 1)
                }
                OutlinedButton(onClick = { activePicker = "focus" }, modifier = Modifier.weight(1f)) {
                    Text("Focus (${settings.focusWhitelist.size})", maxLines = 1)
                }
                OutlinedButton(onClick = { activePicker = "run" }, modifier = Modifier.weight(1f)) {
                    Text("Lari (${settings.runWhitelist.size})", maxLines = 1)
                }
            }
            Spacer(Modifier.height(8.dp))
            FilledTonalButton(onClick = { activePicker = "trigger" }, modifier = Modifier.fillMaxWidth()) {
                Text("Aplikasi Pemicu / Friction (${settings.triggerApps.size})")
            }
            Spacer(Modifier.height(6.dp))
            SwitchRow("Layar Jeda (Friction) Aplikasi Pemicu", settings.frictionEnabled) { enabled ->
                if (enabled) {
                    onUpdateSettings { it.copy(frictionEnabled = true) }
                } else {
                    onRequestStrictChange(
                        StrictChangeType.DISABLE_FRICTION,
                        "",
                        "Matikan Friction Screen"
                    )
                }
            }
            if (settings.frictionEnabled) {
                Text("Durasi jeda tunggu:", style = MaterialTheme.typography.labelSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(5, 10, 15, 30).forEach { s ->
                        FilterChip(
                            selected = settings.frictionDelaySeconds == s,
                            onClick = { onUpdateSettings { it.copy(frictionDelaySeconds = s) } },
                            label = { Text("${s}d") }
                        )
                    }
                }
                Text("Durasi izin buka setelah jeda:", style = MaterialTheme.typography.labelSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(5, 15, 30, 60).forEach { m ->
                        FilterChip(
                            selected = settings.frictionPassMinutes == m,
                            onClick = { onUpdateSettings { it.copy(frictionPassMinutes = m) } },
                            label = { Text("${m}m") }
                        )
                    }
                }
            }
            Text(
                "Tip: Kalau cuma mau matikan untuk IG saja, ketuk \"Aplikasi Pemicu\" di atas lalu hilangkan centang Instagram.",
                style = MaterialTheme.typography.labelSmall
            )

            HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = AnchorColors.Border)
            Text("Screen Time Budget Harian (menit/hari)", style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = budgetAppPkg,
                    onValueChange = { budgetAppPkg = it },
                    placeholder = { Text("Package (mis. com.instagram.android)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = budgetMinutes,
                    onValueChange = { budgetMinutes = it.filter(Char::isDigit) },
                    label = { Text("Mnt") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.width(68.dp)
                )
                IconButton(onClick = {
                    val mins = budgetMinutes.toIntOrNull() ?: return@IconButton
                    val pkg = budgetAppPkg.trim()
                    if (pkg.isNotEmpty() && mins > 0) {
                        onUpdateSettings {
                            it.copy(
                                triggerApps = it.triggerApps + pkg,
                                appDailyBudgets = it.appDailyBudgets + (pkg to mins)
                            )
                        }
                        budgetAppPkg = ""
                    }
                }) { Icon(Icons.Default.Add, contentDescription = "Tambah", tint = AnchorColors.Primary) }
            }
            settings.appDailyBudgets.forEach { (pkg, mins) ->
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("$pkg → maks $mins mnt/hari", style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1f))
                    IconButton(onClick = {
                        onUpdateSettings { it.copy(appDailyBudgets = it.appDailyBudgets - pkg) }
                    }, modifier = Modifier.size(26.dp)) {
                        Icon(Icons.Default.Delete, contentDescription = "Hapus", modifier = Modifier.size(15.dp), tint = AnchorColors.TextMuted)
                    }
                }
            }
        }

        // URL Blocked Keywords & Night Guard
        AnchorCard {
            Text("Blokir Kata Kunci URL & Night Guard", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(
                    value = newKeyword,
                    onValueChange = { newKeyword = it },
                    placeholder = { Text("Tambah domain/kata kunci...") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = {
                    val items = newKeyword.split(',', '\n')
                        .map { it.trim().lowercase() }
                        .filter { it.isNotBlank() }
                        .distinct()
                    if (items.isNotEmpty()) {
                        val ts = System.currentTimeMillis()
                        onUpdateSettings {
                            it.copy(
                                blockedKeywords = (it.blockedKeywords.filter { k -> k.isNotBlank() } + items).distinct(),
                                recentAddedTimestamps = it.recentAddedTimestamps + items.associate { k -> "url:$k" to ts }
                            )
                        }
                        newKeyword = ""
                    }
                }) { Icon(Icons.Default.Add, contentDescription = "Tambah", tint = AnchorColors.Primary) }
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                settings.blockedKeywords.filter { it.isNotBlank() }.forEach { kw ->
                    InputChip(
                        selected = false,
                        onClick = {
                            onRequestStrictChange(
                                StrictChangeType.REMOVE_URL_KW,
                                kw,
                                "Hapus blokir URL: $kw"
                            )
                        },
                        label = { Text(kw, fontSize = 11.sp) },
                        trailingIcon = {
                            Icon(
                                Icons.Default.Delete,
                                contentDescription = "Hapus $kw",
                                modifier = Modifier.size(13.dp),
                                tint = AnchorColors.TextMuted
                            )
                        }
                    )
                }
            }

            Spacer(Modifier.height(8.dp))
            Text("Preset Kategori 1-Tap & Kode Berbagi", style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(4.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                BlocklistPresets.all.forEach { preset ->
                    AssistChip(
                        onClick = {
                            val ts = System.currentTimeMillis()
                            onUpdateSettings { s ->
                                val newUrl = (s.blockedKeywords + preset.urlKeywords).distinct()
                                val newStore = (s.blockedPlayStoreKeywords + preset.storeKeywords).distinct()
                                val rec = preset.urlKeywords.associate { "url:$it" to ts } +
                                    preset.storeKeywords.associate { "store:$it" to ts }
                                s.copy(
                                    blockedKeywords = newUrl,
                                    blockedPlayStoreKeywords = newStore,
                                    recentAddedTimestamps = s.recentAddedTimestamps + rec
                                )
                            }
                            onShowMessage("Preset \"${preset.title}\" ditambahkan!")
                        },
                        label = { Text("+ ${preset.title}", fontSize = 11.sp) }
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        val code = BlocklistPresets.encodeShareCode(settings.blockedKeywords, settings.blockedPlayStoreKeywords)
                        clipboard.setPrimaryClip(ClipData.newPlainText("Anchor Blocklist", code))
                        onShowMessage("Kode daftar blokir disalin! Kirim ke temanmu.")
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Salin Kode", fontSize = 12.sp)
                }
                OutlinedButton(
                    onClick = { showImportCodeDialog = true },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Import Kode", fontSize = 12.sp)
                }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = AnchorColors.Border)
            Text("Blokir Pencarian & Install Play Store / OEM Store", style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(4.dp))
            Text(
                "Saat kata kunci ini diketik/dibuka di Play Store, Palm Store, atau installer APK, otomatis langsung masuk ke Dzikir & SOS Lockout.",
                style = MaterialTheme.typography.labelSmall
            )
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(
                    value = newPlayStoreKeyword,
                    onValueChange = { newPlayStoreKeyword = it },
                    placeholder = { Text("Misal: michat, bigo, ometv...") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = {
                    val items = newPlayStoreKeyword.split(',', '\n')
                        .map { it.trim().lowercase() }
                        .filter { it.isNotBlank() }
                        .distinct()
                    if (items.isNotEmpty()) {
                        val ts = System.currentTimeMillis()
                        onUpdateSettings {
                            it.copy(
                                blockedPlayStoreKeywords = (it.blockedPlayStoreKeywords.filter { k -> k.isNotBlank() } + items).distinct(),
                                recentAddedTimestamps = it.recentAddedTimestamps + items.associate { k -> "store:$k" to ts }
                            )
                        }
                        newPlayStoreKeyword = ""
                    }
                }) { Icon(Icons.Default.Add, contentDescription = "Tambah", tint = AnchorColors.Primary) }
            }
            settings.blockedPlayStoreKeywords.filter { it.isNotBlank() }.forEach { kw ->
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("• $kw", style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1f))
                    IconButton(
                        onClick = {
                            onRequestStrictChange(
                                StrictChangeType.REMOVE_PLAYSTORE_KW,
                                kw,
                                "Hapus blokir store: $kw"
                            )
                        },
                        modifier = Modifier.size(24.dp)
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = "Hapus", modifier = Modifier.size(14.dp), tint = AnchorColors.TextMuted)
                    }
                }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = AnchorColors.Border)
            Text("Tes Kata Kunci / URL (Dry-Run Aman)", style = MaterialTheme.typography.labelLarge)
            Text(
                "Cek apakah suatu kata atau URL akan terblokir tanpa perlu membukanya.",
                style = MaterialTheme.typography.labelSmall
            )
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(
                value = testKeywordInput,
                onValueChange = { testKeywordInput = it },
                placeholder = { Text("Ketik contoh kata/URL (mis. michat, pornhub.com)...") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            if (testKeywordInput.trim().length >= 2) {
                val hit = BlocklistPresets.testKeywordMatch(
                    sampleInput = testKeywordInput,
                    urlKeywords = settings.blockedKeywords,
                    storeKeywords = settings.blockedPlayStoreKeywords
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = if (hit != null) {
                        "✓ AKAN DIBLOKIR di ${hit.first} (cocok: \"${hit.second}\")"
                    } else {
                        "✕ Tidak terblokir oleh daftar saat ini"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = if (hit != null) AnchorColors.Primary else AnchorColors.TextSecondary
                )
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = AnchorColors.Border)
            Text("Dopamine Menu (Aktivitas Pengganti +15 XP)", style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(
                    value = newDopamineItem,
                    onValueChange = { newDopamineItem = it },
                    placeholder = { Text("Mis. Push-up 20×, minum teh hangat...") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = {
                    val clean = newDopamineItem.trim()
                    if (clean.isNotEmpty()) {
                        onUpdateSettings { it.copy(dopamineMenu = (it.dopamineMenu + clean).distinct()) }
                        newDopamineItem = ""
                    }
                }) { Icon(Icons.Default.Add, contentDescription = "Tambah", tint = AnchorColors.Primary) }
            }
            settings.dopamineMenu.forEach { item ->
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("• $item", style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1f))
                    if (settings.dopamineMenu.size > 1) {
                        IconButton(
                            onClick = { onUpdateSettings { it.copy(dopamineMenu = it.dopamineMenu - item) } },
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = "Hapus", modifier = Modifier.size(14.dp), tint = AnchorColors.TextMuted)
                        }
                    }
                }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = AnchorColors.Border)
            val startStr = "${settings.nightGuardStartHour.toString().padStart(2, '0')}:${settings.nightGuardStartMinute.toString().padStart(2, '0')}"
            val endStr = "${settings.nightGuardEndHour.toString().padStart(2, '0')}:${settings.nightGuardEndMinute.toString().padStart(2, '0')}"
            SwitchRow("Night Guard (Jam Rawan $startStr–$endStr)", settings.nightGuardEnabled) { enabled ->
                if (enabled) {
                    onUpdateSettings { it.copy(nightGuardEnabled = true) }
                } else {
                    onRequestStrictChange(
                        StrictChangeType.DISABLE_NIGHT_GUARD,
                        "",
                        "Matikan Night Guard"
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TimePickerField(
                    label = "Mulai",
                    timeHHmm = startStr,
                    onTimeSelected = { hhmm ->
                        val p = hhmm.split(":")
                        val h = p.getOrNull(0)?.toIntOrNull() ?: return@TimePickerField
                        val m = p.getOrNull(1)?.toIntOrNull() ?: return@TimePickerField
                        onUpdateSettings { it.copy(nightGuardStartHour = h, nightGuardStartMinute = m) }
                    },
                    modifier = Modifier.weight(1f)
                )
                TimePickerField(
                    label = "Selesai",
                    timeHHmm = endStr,
                    onTimeSelected = { hhmm ->
                        val p = hhmm.split(":")
                        val h = p.getOrNull(0)?.toIntOrNull() ?: return@TimePickerField
                        val m = p.getOrNull(1)?.toIntOrNull() ?: return@TimePickerField
                        onUpdateSettings { it.copy(nightGuardEndHour = h, nightGuardEndMinute = m) }
                    },
                    modifier = Modifier.weight(1f)
                )
            }
            SwitchRow("Otomatis Whitelist-Only saat Night Guard", settings.nightGuardWhitelistOnly) { enabled ->
                onUpdateSettings { it.copy(nightGuardWhitelistOnly = enabled) }
            }
        }

        // Pendamping Konsultasi (AI Hybrid: Offline + BYOK Gemini/Groq)
        AnchorCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Pendamping Konsultasi (AI Hybrid)", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                TextButton(onClick = { showApiTutorialDialog = true }) {
                    Text("Panduan API", fontSize = 11.sp, color = AnchorColors.Primary, fontWeight = FontWeight.SemiBold)
                }
            }
            Text(
                "Tanpa API key tetap jalan 100% offline. Isi API key gratis (Gemini/Groq) jika ingin ngobrol dengan AI asli sesuai karakter pilihanmu.",
                style = MaterialTheme.typography.labelSmall
            )
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CompanionAvatar(name = compNameInput, photoPath = settings.companionAvatarPath, sizeDp = 44)
                OutlinedTextField(
                    value = compNameInput,
                    onValueChange = { compNameInput = it },
                    label = { Text("Nama karakter (mis. Mikasa)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(6.dp))
            OutlinedButton(onClick = { avatarPicker.launch("image/*") }, modifier = Modifier.fillMaxWidth()) {
                Text(if (settings.companionAvatarPath != null) "Ganti Foto Avatar Karakter ✓" else "Pilih Foto Avatar Karakter")
            }
            Spacer(Modifier.height(6.dp))
            Text("Gaya Bicara:", style = MaterialTheme.typography.labelSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(
                    CompanionTone.FIRM to "Tegas",
                    CompanionTone.WARM to "Lembut",
                    CompanionTone.ISLAMIC to "Religius"
                ).forEach { (tone, label) ->
                    FilterChip(
                        selected = settings.companionTone == tone,
                        onClick = { onUpdateSettings { it.copy(companionTone = tone) } },
                        label = { Text(label, fontSize = 12.sp) }
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            Text("Preset Karakter Cepat:", style = MaterialTheme.typography.labelSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                AssistChip(
                    onClick = {
                        compNameInput = "Mikasa"
                        compPersonaInput = "Tegas, tenang, pelindung, kalimat singkat, peduli tapi tidak memanjakan. Selalu ingatkan user menjaga fokus dan harga dirinya."
                        onUpdateSettings { it.copy(companionTone = CompanionTone.FIRM) }
                    },
                    label = { Text("Mikasa (Tegas)", fontSize = 11.sp) }
                )
                AssistChip(
                    onClick = {
                        compNameInput = "Teman Tenang"
                        compPersonaInput = "Hangat, empatik, tidak menghakimi, mengajak tarik napas pelan dan satu langkah kecil hari ini."
                        onUpdateSettings { it.copy(companionTone = CompanionTone.WARM) }
                    },
                    label = { Text("Teman Lembut", fontSize = 11.sp) }
                )
                AssistChip(
                    onClick = {
                        compNameInput = "Mentor Hijrah"
                        compPersonaInput = "Menenangkan secara Islami, penuh harap akan rahmat Allah, sesekali ingatkan istighfar, wudhu, atau shalat."
                        onUpdateSettings { it.copy(companionTone = CompanionTone.ISLAMIC) }
                    },
                    label = { Text("Mentor Islami", fontSize = 11.sp) }
                )
            }
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(
                value = compPersonaInput,
                onValueChange = { compPersonaInput = it },
                label = { Text("Instruksi / Sifat Karakter (Custom)") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(6.dp))
            Text("Provider AI (opsional, untuk mode Online):", style = MaterialTheme.typography.labelSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = settings.companionProvider == CompanionProvider.GEMINI,
                    onClick = { onUpdateSettings { it.copy(companionProvider = CompanionProvider.GEMINI) } },
                    label = { Text("Google Gemini") }
                )
                FilterChip(
                    selected = settings.companionProvider == CompanionProvider.GROQ,
                    onClick = { onUpdateSettings { it.copy(companionProvider = CompanionProvider.GROQ) } },
                    label = { Text("Groq (Cepat)") }
                )
            }
            OutlinedTextField(
                value = compKeyInput,
                onValueChange = { compKeyInput = it },
                label = { Text("API Key (kosongkan untuk Mode Offline)") },
                visualTransformation = PasswordVisualTransformation(),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(4.dp))
            OutlinedTextField(
                value = compModelInput,
                onValueChange = { compModelInput = it },
                label = {
                    val def = if (settings.companionProvider == CompanionProvider.GROQ) {
                        CompanionChatEngine.DEFAULT_GROQ_MODEL
                    } else {
                        CompanionChatEngine.DEFAULT_GEMINI_MODEL
                    }
                    Text("Model (opsional, default: $def)")
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            SwitchRow("Sertakan Hari Bersih & Energi ke AI (konteks)", settings.companionShareContext) { enabled ->
                onUpdateSettings { it.copy(companionShareContext = enabled) }
            }
            apiTestMessage?.let { msg ->
                Text(
                    msg,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (apiTestOk) AnchorColors.Primary else AnchorColors.Danger
                )
                Spacer(Modifier.height(4.dp))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        val candidate = settings.copy(
                            companionApiKey = compKeyInput.trim(),
                            companionModel = compModelInput.trim()
                        )
                        isTestingApi = true
                        apiTestMessage = null
                        uiScope.launch {
                            CompanionChatEngine.testConnection(candidate)
                                .onSuccess { sample ->
                                    apiTestOk = true
                                    apiTestMessage = "✓ Terhubung! Respons: $sample"
                                }
                                .onFailure { err ->
                                    apiTestOk = false
                                    apiTestMessage = "Gagal: ${err.message}"
                                }
                            isTestingApi = false
                        }
                    },
                    enabled = compKeyInput.isNotBlank() && !isTestingApi,
                    modifier = Modifier.weight(1f)
                ) { Text(if (isTestingApi) "Mengetes..." else "Tes Koneksi") }
                Button(
                    onClick = {
                        onUpdateSettings {
                            it.copy(
                                companionName = compNameInput.trim().ifBlank { "Mentor Anchor" },
                                companionPersonaPrompt = compPersonaInput.trim(),
                                companionApiKey = compKeyInput.trim(),
                                companionModel = compModelInput.trim()
                            )
                        }
                        onShowMessage("Pengaturan karakter pendamping tersimpan!")
                    },
                    modifier = Modifier.weight(1f)
                ) { Text("Simpan Karakter") }
            }
        }

        // Accountability Partner & App Lock
        AnchorCard {
            Text("Accountability Partner & App Lock", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = partnerName, onValueChange = { partnerName = it }, label = { Text("Nama Partner") }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(value = partnerPhone, onValueChange = { partnerPhone = it }, label = { Text("No. WA (628...)") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), modifier = Modifier.weight(1f))
            }
            Spacer(Modifier.height(6.dp))
            TextButton(onClick = {
                onUpdateSettings { it.copy(accountabilityName = partnerName.trim(), accountabilityPhone = partnerPhone.trim()) }
            }) { Text("Simpan Partner", color = AnchorColors.Primary) }

            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = AnchorColors.Border)
            SwitchRow("Kunci Aplikasi Anchor (PIN / Biometrik)", settings.appLockEnabled) { enabled ->
                onUpdateSettings { it.copy(appLockEnabled = enabled) }
            }
            SwitchRow("Gunakan Sidik Jari (BiometricPrompt)", settings.biometricEnabled) { enabled ->
                onUpdateSettings { it.copy(biometricEnabled = enabled) }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = pinDraft,
                    onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) pinDraft = it },
                    label = { Text("PIN 4 Digit") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    modifier = Modifier.width(150.dp)
                )
                FilledTonalButton(
                    onClick = { onUpdateSettings { it.copy(appLockPin = pinDraft, appLockEnabled = true) } },
                    enabled = pinDraft.length == 4
                ) { Text("Setel PIN") }
            }
        }

        // Permissions Dashboard + Diagnostics Self-Test Card
        AnchorCard {
            val a11yOn = UsageStatsHelper.isAccessibilityEnabled(context)
            val guardAlive = AnchorAccessibilityService.isRunning
            val lastBeat = AnchorAccessibilityService.lastConnectedMillis
            val lastBeatText = if (lastBeat <= 0L) {
                "Belum ada aktivitas sejak aplikasi dibuka"
            } else {
                val secAgo = ((System.currentTimeMillis() - lastBeat) / 1000L).coerceAtLeast(0L)
                when {
                    secAgo < 10 -> "Baru saja (${secAgo} dtk lalu)"
                    secAgo < 60 -> "$secAgo detik lalu"
                    secAgo < 3600 -> "${secAgo / 60} menit lalu"
                    else -> "${secAgo / 3600} jam lalu"
                }
            }
            Text("Diagnostik & Tes Proteksi", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(6.dp))
            Text(
                "Status Guard: " + when {
                    a11yOn && guardAlive -> "Aktif ✓"
                    a11yOn && !guardAlive -> "Tertidur (Zombie) — perlu restart"
                    else -> "Mati"
                },
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = when {
                    a11yOn && guardAlive -> AnchorColors.Primary
                    else -> AnchorColors.Danger
                }
            )
            Text("Aktivitas terakhir penjaga: $lastBeatText", style = MaterialTheme.typography.labelSmall)
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(
                    onClick = {
                        NotificationScheduler.showNotification(
                            context = context,
                            id = 9101,
                            title = "Tes Notifikasi Anchor Berhasil ✓",
                            body = "Notifikasi peringatan & pengingat di HP ini berfungsi normal.",
                            channelId = com.anchor.app.AnchorApplication.CHANNEL_ALERTS
                        )
                        onShowMessage("Notifikasi tes dikirim! Cek panel notifikasi.")
                    },
                    modifier = Modifier.weight(1f)
                ) { Text("Tes Notifikasi", fontSize = 12.sp) }
                OutlinedButton(
                    onClick = {
                        runCatching { context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
                    },
                    modifier = Modifier.weight(1f)
                ) { Text("Restart Guard", fontSize = 12.sp) }
            }
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        runCatching {
                            context.startActivity(
                                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}"))
                            )
                        }
                    },
                    modifier = Modifier.weight(1f)
                ) { Text("Info Aplikasi", fontSize = 12.sp) }
                OutlinedButton(
                    onClick = {
                        runCatching { context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)) }
                    },
                    modifier = Modifier.weight(1f)
                ) { Text("Setelan Baterai", fontSize = 12.sp) }
            }
            Spacer(Modifier.height(6.dp))
            SwitchRow("Mode Anti-Kill (Keep-Alive Senyap)", settings.guardKeepAliveEnabled) { enabled ->
                onUpdateSettings { it.copy(guardKeepAliveEnabled = enabled) }
                if (enabled) {
                    com.anchor.app.service.GuardKeepAliveService.start(context)
                } else {
                    com.anchor.app.service.GuardKeepAliveService.stop(context)
                }
            }
            Text(
                "Menahan prioritas proses Anchor dengan notifikasi senyap (0% CPU) agar lebih tahan dari battery-killer. Tetap gembok Anchor di Recent Apps & matikan pembatasan baterai.",
                style = MaterialTheme.typography.labelSmall
            )
        }

        AnchorCard {
            Text("Status Izin Sistem", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            PermissionRow("Accessibility Service", UsageStatsHelper.isAccessibilityEnabled(context)) {
                context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            }
            PermissionRow("Overlay (Safe Mode)", UsageStatsHelper.hasOverlayPermission(context)) {
                context.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${context.packageName}")))
            }
            PermissionRow("Usage Stats (Budget)", UsageStatsHelper.hasUsageStatsPermission(context)) {
                context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
            }
            PermissionRow("Device Admin (Anti-Bypass)", UsageStatsHelper.isDeviceAdminActive(context)) {
                val intent = Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
                    putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, ComponentName(context, AnchorDeviceAdminReceiver::class.java))
                    putExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION, "Aktifkan agar Anchor lebih sulit dihapus secara impulsif.")
                }
                runCatching { context.startActivity(intent) }
            }
            PermissionRow("Abaikan Optimasi Baterai (Anti-Killed)", UsageStatsHelper.isIgnoringBatteryOptimizations(context)) {
                val intent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                runCatching { context.startActivity(intent) }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                PermissionRow("Activity Recognition (50 Langkah)", UsageStatsHelper.hasPermission(context, Manifest.permission.ACTIVITY_RECOGNITION)) {
                    runtimePermLauncher.launch(Manifest.permission.ACTIVITY_RECOGNITION)
                }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                PermissionRow("Notifikasi", UsageStatsHelper.hasPermission(context, Manifest.permission.POST_NOTIFICATIONS)) {
                    runtimePermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
        }

        // Private DNS Guide + Backup & Restore JSON
        AnchorCard {
            Text("Panduan Private DNS (Proteksi Level Jaringan)", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(6.dp))
            Text(
                "Buka Settings Android → Jaringan & Internet → Private DNS → pilih Hostname penyedia Private DNS, lalu masukkan:\nfamily.cloudflare-dns.com",
                style = MaterialTheme.typography.bodyMedium
            )
            HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = AnchorColors.Border)
            Text("Backup & Restore Lokal (JSON)", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(
                    onClick = { exportLauncher.launch("anchor_backup.json") },
                    modifier = Modifier.weight(1f)
                ) { Text("Export JSON") }
                OutlinedButton(
                    onClick = { importLauncher.launch(arrayOf("application/json", "*/*")) },
                    modifier = Modifier.weight(1f)
                ) { Text("Import JSON") }
            }
        }

        Spacer(Modifier.height(14.dp))
    }

    when (activePicker) {
        "sos" -> AppPickerDialog(
            title = "Whitelist SOS Lockout",
            selectedPackages = settings.sosWhitelist,
            onDismiss = { activePicker = null },
            onSave = { set -> onUpdateSettings { it.copy(sosWhitelist = set) }; activePicker = null }
        )
        "focus" -> AppPickerDialog(
            title = "Whitelist Mode Fokus",
            selectedPackages = settings.focusWhitelist,
            onDismiss = { activePicker = null },
            onSave = { set -> onUpdateSettings { it.copy(focusWhitelist = set) }; activePicker = null }
        )
        "run" -> AppPickerDialog(
            title = "Whitelist Mode Lari / Olahraga",
            selectedPackages = settings.runWhitelist,
            onDismiss = { activePicker = null },
            onSave = { set -> onUpdateSettings { it.copy(runWhitelist = set) }; activePicker = null }
        )
        "trigger" -> AppPickerDialog(
            title = "Aplikasi Pemicu (Friction Screen)",
            selectedPackages = settings.triggerApps,
            onDismiss = { activePicker = null },
            onSave = { set -> onUpdateSettings { it.copy(triggerApps = set) }; activePicker = null }
        )
    }

    if (showImportCodeDialog) {
        AlertDialog(
            onDismissRequest = { showImportCodeDialog = false },
            title = { Text("Import Kode Daftar Blokir") },
            text = {
                OutlinedTextField(
                    value = importCodeDraft,
                    onValueChange = { importCodeDraft = it },
                    placeholder = { Text("Tempel kode ANCHOR-BLK:...") },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    BlocklistPresets.decodeShareCode(importCodeDraft)
                        .onSuccess { (urls, stores) ->
                            val ts = System.currentTimeMillis()
                            onUpdateSettings { s ->
                                val rec = urls.associate { "url:$it" to ts } + stores.associate { "store:$it" to ts }
                                s.copy(
                                    blockedKeywords = (s.blockedKeywords + urls).distinct(),
                                    blockedPlayStoreKeywords = (s.blockedPlayStoreKeywords + stores).distinct(),
                                    recentAddedTimestamps = s.recentAddedTimestamps + rec
                                )
                            }
                            onShowMessage("Berhasil import ${urls.size} URL & ${stores.size} kata store!")
                            importCodeDraft = ""
                            showImportCodeDialog = false
                        }
                        .onFailure { err ->
                            onShowMessage(err.message ?: "Kode tidak valid.")
                        }
                }) { Text("Import") }
            },
            dismissButton = {
                TextButton(onClick = { showImportCodeDialog = false }) { Text("Batal") }
            }
        )
    }

    if (showApiTutorialDialog) {
        AlertDialog(
            onDismissRequest = { showApiTutorialDialog = false },
            containerColor = AnchorColors.Surface,
            title = { Text("Panduan API Key AI Gratis (1 Menit)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Tanpa API key, Pendamping Konsultasi tetap bisa dipakai 100% offline. Kalau mau jawaban AI asli yang jauh lebih natural:",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        "1. Pilih provider:\n   • Google Gemini (paling mudah)\n   • Groq (sangat cepat)\n2. Ketuk tombol di bawah untuk membuka halaman resminya.\n3. Login akun Google → klik \"Create API Key\" → Copy kodenya.\n4. Tempel di kolom API Key di Anchor → ketuk \"Simpan Karakter\" → \"Tes Koneksi\".",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        "Catatan keamanan: API Key hanya disimpan lokal di HP-mu sendiri (tidak pernah dikirim ke server Anchor). Kuota & aturan free tier mengikuti penyedia AI.",
                        style = MaterialTheme.typography.labelSmall,
                        color = AnchorColors.TextSecondary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalButton(
                            onClick = {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://aistudio.google.com/apikey")))
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("Buka Gemini", fontSize = 11.sp) }
                        OutlinedButton(
                            onClick = {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://console.groq.com/keys")))
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("Buka Groq", fontSize = 11.sp) }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showApiTutorialDialog = false }) { Text("Mengerti") }
            }
        )
    }
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = AnchorColors.TextPrimary, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = AnchorColors.Surface,
                checkedTrackColor = AnchorColors.Primary,
                uncheckedThumbColor = AnchorColors.Surface,
                uncheckedTrackColor = AnchorColors.Border
            )
        )
    }
}

@Composable
private fun PermissionRow(label: String, granted: Boolean, onOpen: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
            Icon(
                if (granted) Icons.Default.CheckCircle else Icons.Default.ErrorOutline,
                contentDescription = null,
                tint = if (granted) AnchorColors.Primary else AnchorColors.Warm,
                modifier = Modifier.size(18.dp)
            )
            Text(label, style = MaterialTheme.typography.bodyMedium, color = AnchorColors.TextPrimary)
        }
        TextButton(onClick = onOpen) {
            Text(if (granted) "Aktif" else "Atur", fontWeight = FontWeight.SemiBold, color = if (granted) AnchorColors.Primary else AnchorColors.Warm)
        }
    }
}
