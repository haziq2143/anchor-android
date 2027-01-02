package com.anchor.app.ui.viewmodel

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.anchor.app.AnchorApplication
import com.anchor.app.data.local.*
import com.anchor.app.data.repository.AnchorRepository
import com.anchor.app.service.AmbientSound
import com.anchor.app.service.AmbientSoundPlayer
import com.anchor.app.service.AnchorAccessibilityService
import com.anchor.app.service.CompanionChatEngine
import com.anchor.app.service.NotificationScheduler
import com.anchor.app.service.PanicShakeService
import com.anchor.app.service.SafeModeOverlayService
import com.anchor.app.ui.screens.LockoutActivity
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class FocusTimerUiState(
    val isRunning: Boolean = false,
    val isPaused: Boolean = false,
    val mode: String = FocusSessionMode.NONE,
    val remainingSeconds: Int = 25 * 60,
    val totalSeconds: Int = 25 * 60,
    val linkedTaskTitle: String? = null,
    val antiMagerFinishedPrompt: Boolean = false,
    val groundingSecondsLeft: Int = 0,
    val ambientSound: AmbientSound = AmbientSound.NONE
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as AnchorApplication
    private val repo: AnchorRepository = app.repository
    val lockoutManager: LockoutManager = app.lockoutManager
    val backupManager: BackupManager = app.backupManager
    private val ambientPlayer = AmbientSoundPlayer()

    val settings: StateFlow<AnchorSettings> = repo.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AnchorSettings())

    val todayFocus: StateFlow<List<DailyFocusEntity>> = repo.observeTodayFocus()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allDailyFocus: StateFlow<List<DailyFocusEntity>> = repo.allDailyFocusFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val backlog: StateFlow<List<BacklogEntity>> = repo.backlogFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val habits: StateFlow<List<HabitEntity>> = repo.habitsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val brainDump: StateFlow<List<BrainDumpEntity>> = repo.brainDumpFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val competitions: StateFlow<List<CompetitionEntity>> = repo.competitionsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val triggerJournal: StateFlow<List<TriggerJournalEntity>> = repo.triggerJournalFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val timeCapsules: StateFlow<List<TimeCapsuleEntity>> = repo.timeCapsulesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val memoryVault: StateFlow<List<MemoryVaultEntity>> = repo.memoryVaultFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val totalXp: StateFlow<Int> = repo.totalXpFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val xpLogs: StateFlow<List<XpLogEntity>> = repo.xpLogsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val todayEnergy: StateFlow<EnergyCheckInEntity?> = repo.observeTodayEnergy()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val weeklyCheckpoints: StateFlow<List<WeeklyCheckpointEntity>> = repo.weeklyCheckpointsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val dzikirLogs: StateFlow<List<DzikirLogEntity>> = repo.dzikirLogsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val companionMessages: StateFlow<List<CompanionMessageEntity>> = repo.companionMessagesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _isCompanionTyping = MutableStateFlow(false)
    val isCompanionTyping: StateFlow<Boolean> = _isCompanionTyping.asStateFlow()

    private val _focusTimer = MutableStateFlow(FocusTimerUiState())
    val focusTimer: StateFlow<FocusTimerUiState> = _focusTimer.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private var timerJob: Job? = null
    private var groundingJob: Job? = null

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun showMessage(msg: String) {
        _statusMessage.value = msg
    }

    // ---- Protection & Dashboard ----
    fun saveEnergyCheckIn(percent: Int, note: String = "") = viewModelScope.launch {
        repo.saveEnergyCheckIn(percent, note)
        _statusMessage.value = "Energy Battery diperbarui ke $percent% (+10 XP)"
    }

    fun logDzikirSession(source: String = "Manual") = viewModelScope.launch {
        repo.logDzikirSession(source = source)
        _statusMessage.value = "Alhamdulillah! 99× dzikir tercatat (+40 XP)"
    }

    fun logUrgeSurfComplete() = viewModelScope.launch {
        repo.awardXp("Urge Surfing 5 Menit Berhasil", 30)
        _statusMessage.value = "Hebat! Gelombang urge terlewati (+30 XP)"
    }

    fun completeDopamineAction(actionLabel: String) = viewModelScope.launch {
        repo.awardXp("Dopamine Menu: $actionLabel", 15)
        _statusMessage.value = "Keren! \"$actionLabel\" selesai (+15 XP)"
    }

    fun updateWhyCard(title: String, targetLabel: String, targetDateMillis: Long?) = viewModelScope.launch {
        lockoutManager.updateSettings {
            it.copy(
                whyTitle = title.trim(),
                whyTargetLabel = targetLabel.trim(),
                whyTargetDateMillis = targetDateMillis
            )
        }
        _statusMessage.value = "Alasan Utama tersimpan!"
    }

    fun summarizeChatToJournal(asMemory: Boolean) = viewModelScope.launch {
        val s = lockoutManager.getSettings()
        val recent = repo.getRecentCompanionMessages(12)
        val summary = CompanionChatEngine.summarizeChat(s, recent, asMemory)
        if (asMemory) {
            repo.addMemory(summary, null)
            _statusMessage.value = "Ringkasan chat tersimpan ke Memory Vault (+15 XP)"
        } else {
            repo.logTrigger("Curhat ${s.companionName}", summary, isRelapse = false)
            _statusMessage.value = "Ringkasan chat tersimpan ke Trigger Journal (+20 XP)"
        }
    }

    fun addMilestoneReward(title: String, targetType: String, targetValue: Int, note: String) = viewModelScope.launch {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty() || targetValue <= 0) return@launch
        val reward = MilestoneReward(
            id = "rw_${System.currentTimeMillis()}_${(100..999).random()}",
            title = cleanTitle,
            targetType = targetType,
            targetValue = targetValue,
            note = note.trim()
        )
        lockoutManager.updateSettings { s ->
            s.copy(milestoneRewards = s.milestoneRewards + reward)
        }
        _statusMessage.value = "Self-reward \"$cleanTitle\" ditambahkan!"
    }

    fun claimMilestoneReward(rewardId: String) = viewModelScope.launch {
        var rewardTitle = ""
        var newlyClaimed = false
        lockoutManager.updateSettings { s ->
            s.copy(
                milestoneRewards = s.milestoneRewards.map { r ->
                    if (r.id == rewardId && !r.isClaimed) {
                        rewardTitle = r.title
                        newlyClaimed = true
                        r.copy(isClaimed = true)
                    } else r
                }
            )
        }
        if (newlyClaimed) {
            repo.awardXp("Klaim Self-Reward: $rewardTitle", 25)
            _statusMessage.value = "Selamat! Reward \"$rewardTitle\" diklaim (+25 XP)"
        }
    }

    fun deleteMilestoneReward(rewardId: String) = viewModelScope.launch {
        lockoutManager.updateSettings { s ->
            s.copy(milestoneRewards = s.milestoneRewards.filterNot { it.id == rewardId })
        }
        _statusMessage.value = "Reward dihapus."
    }

    fun updateMilestoneReward(
        rewardId: String,
        title: String,
        targetType: String,
        targetValue: Int,
        note: String
    ) = viewModelScope.launch {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty() || targetValue <= 0) return@launch
        lockoutManager.updateSettings { s ->
            s.copy(
                milestoneRewards = s.milestoneRewards.map { r ->
                    if (r.id == rewardId) {
                        r.copy(
                            title = cleanTitle,
                            targetType = targetType,
                            targetValue = targetValue,
                            note = note.trim()
                        )
                    } else r
                }
            )
        }
        _statusMessage.value = "Reward \"$cleanTitle\" diperbarui!"
    }

    fun triggerSosLockout(durationMinutes: Int? = null, mode: String = LockoutMode.SOS) = viewModelScope.launch {
        val mins = durationMinutes ?: lockoutManager.getSettings().lockoutDurationMinutes
        val until = System.currentTimeMillis() + mins * 60_000L
        lockoutManager.startSosLockout(mins, mode)
        repo.awardXp("Berani Mengaktifkan SOS", 25)
        val intent = Intent(app, LockoutActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            putExtra(LockoutActivity.EXTRA_LOCKOUT_UNTIL, until)
            putExtra(LockoutActivity.EXTRA_LOCKOUT_MODE, mode)
        }
        app.startActivity(intent)
    }

    fun toggleSafeMode(enabled: Boolean) = viewModelScope.launch {
        lockoutManager.updateSettings { it.copy(safeModeEnabled = enabled) }
        if (enabled) {
            SafeModeOverlayService.start(app)
        } else {
            SafeModeOverlayService.stop(app)
        }
    }

    fun resetStreakWithReflection(trigger: String, reflection: String) = viewModelScope.launch {
        repo.resetStreakWithJournal(trigger, reflection)
        _statusMessage.value = "Evaluasi tersimpan di Trigger Journal. Bangkit lagi mulai detik ini."
    }

    // ---- Trigger Journal / Time Capsule / Memory Vault / Weekly Checkpoint ----
    fun logTrigger(trigger: String, note: String, isRelapse: Boolean) = viewModelScope.launch {
        repo.logTrigger(trigger, note, isRelapse)
        _statusMessage.value = if (isRelapse) "Dicatat di Trigger Journal." else "Urge tercatat (+20 XP)"
    }

    fun deleteTrigger(item: TriggerJournalEntity) = viewModelScope.launch { repo.deleteTrigger(item) }

    fun addTimeCapsule(title: String, content: String, unlockAtMillis: Long?, unlockStreakDays: Int?) = viewModelScope.launch {
        repo.addTimeCapsule(title, content, unlockAtMillis, unlockStreakDays)
        _statusMessage.value = "Time Capsule dikunci (+15 XP)"
    }

    fun openTimeCapsule(item: TimeCapsuleEntity) = viewModelScope.launch { repo.markCapsuleOpened(item) }
    fun deleteTimeCapsule(item: TimeCapsuleEntity) = viewModelScope.launch { repo.deleteCapsule(item) }

    fun addMemory(content: String, photoUri: Uri?) = viewModelScope.launch {
        val localPath = photoUri?.let {
            LocalMediaStorage.copyUriToInternal(app, it, "memory", "jpg")
        }
        repo.addMemory(content, localPath)
        _statusMessage.value = "Momen baik tersimpan di Memory Vault (+15 XP)"
    }

    fun deleteMemory(item: MemoryVaultEntity) = viewModelScope.launch {
        LocalMediaStorage.deleteFileIfExists(item.photoUri)
        repo.deleteMemory(item)
    }

    fun saveWeeklyCheckpoint(win: String, hardest: String, plan: String) = viewModelScope.launch {
        repo.saveWeeklyCheckpoint(win, hardest, plan)
        _statusMessage.value = "Checkpoint mingguan tersimpan (+50 XP)"
    }

    // ---- Focus, Run Mode, Anti-Mager, Grounding, Ambient ----
    fun startFocusSession(
        durationMinutes: Int,
        mode: String = FocusSessionMode.FOCUS,
        taskId: Long? = null,
        taskTitle: String? = null,
        competitionId: Long? = null
    ) {
        timerJob?.cancel()
        val totalSec = durationMinutes.coerceAtLeast(1) * 60
        val endMillis = System.currentTimeMillis() + totalSec * 1000L
        _focusTimer.value = _focusTimer.value.copy(
            isRunning = true,
            isPaused = false,
            mode = mode,
            remainingSeconds = totalSec,
            totalSeconds = totalSec,
            linkedTaskTitle = taskTitle,
            antiMagerFinishedPrompt = false
        )
        viewModelScope.launch {
            lockoutManager.setFocusSession(true, endMillis, mode, taskId, competitionId)
        }
        runTimerLoop()
    }

    fun startRunPrepMode() {
        startFocusSession(
            durationMinutes = 15,
            mode = FocusSessionMode.RUN_PREP,
            taskTitle = "Persiapan Lari / Olahraga"
        )
        _statusMessage.value = "Mode Lari aktif 15 menit! Sosmed terkunci, aplikasi olahraga tetap terbuka."
    }

    fun startAntiMager() {
        startFocusSession(
            durationMinutes = 5,
            mode = FocusSessionMode.ANTI_MAGER,
            taskTitle = "Rule 5 Menit — Anti-Mager"
        )
    }

    fun pauseOrResumeFocus() {
        val st = _focusTimer.value
        if (!st.isRunning) return
        if (st.isPaused) {
            _focusTimer.value = st.copy(isPaused = false)
            runTimerLoop()
        } else {
            timerJob?.cancel()
            _focusTimer.value = st.copy(isPaused = true)
        }
    }

    fun stopFocusSession() {
        timerJob?.cancel()
        _focusTimer.value = _focusTimer.value.copy(
            isRunning = false,
            isPaused = false,
            mode = FocusSessionMode.NONE,
            antiMagerFinishedPrompt = false
        )
        viewModelScope.launch {
            lockoutManager.setFocusSession(false)
        }
    }

    fun dismissAntiMagerPrompt() {
        _focusTimer.value = _focusTimer.value.copy(antiMagerFinishedPrompt = false)
    }

    fun startGrounding() {
        groundingJob?.cancel()
        if (_focusTimer.value.isRunning && !_focusTimer.value.isPaused) {
            timerJob?.cancel()
            _focusTimer.value = _focusTimer.value.copy(isPaused = true)
        }
        _focusTimer.value = _focusTimer.value.copy(groundingSecondsLeft = 30)
        groundingJob = viewModelScope.launch {
            for (s in 29 downTo 0) {
                delay(1000L)
                _focusTimer.value = _focusTimer.value.copy(groundingSecondsLeft = s)
            }
        }
    }

    fun stopGrounding() {
        groundingJob?.cancel()
        _focusTimer.value = _focusTimer.value.copy(groundingSecondsLeft = 0)
    }

    fun setAmbientSound(sound: AmbientSound) {
        ambientPlayer.play(sound)
        _focusTimer.value = _focusTimer.value.copy(ambientSound = sound)
    }

    private fun runTimerLoop() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (_focusTimer.value.isRunning && !_focusTimer.value.isPaused && _focusTimer.value.remainingSeconds > 0) {
                delay(1000L)
                val next = _focusTimer.value.remainingSeconds - 1
                _focusTimer.value = _focusTimer.value.copy(remainingSeconds = next)
            }
            if (_focusTimer.value.remainingSeconds <= 0 && _focusTimer.value.isRunning) {
                val finishedMode = _focusTimer.value.mode
                lockoutManager.setFocusSession(false)
                if (finishedMode == FocusSessionMode.ANTI_MAGER) {
                    repo.awardXp("Anti-Mager 5 Menit Berhasil", 15)
                    _focusTimer.value = _focusTimer.value.copy(
                        isRunning = false,
                        isPaused = false,
                        antiMagerFinishedPrompt = true
                    )
                } else {
                    repo.awardXp("Sesi Fokus Selesai", 35)
                    _statusMessage.value = "Sesi selesai! Kerja bagus (+35 XP)"
                    _focusTimer.value = _focusTimer.value.copy(
                        isRunning = false,
                        isPaused = false,
                        mode = FocusSessionMode.NONE
                    )
                }
            }
        }
    }

    // ---- Top 3, Backlog, Brain Dump, Habits ----
    fun addDailyFocus(
        title: String,
        estimatedMinutes: Int,
        startTime: String?,
        endTime: String?,
        linkedCompetitionId: Long?
    ) = viewModelScope.launch {
        val id = repo.addDailyFocus(title, estimatedMinutes, startTime, endTime, linkedCompetitionId)
        if (id < 0L) {
            _statusMessage.value = "Maksimal 3 tugas prioritas hari ini."
        } else if (!startTime.isNullOrBlank()) {
            NotificationScheduler.scheduleTimeBlockReminder(app, id, title, startTime)
        }
    }

    fun toggleDailyFocus(item: DailyFocusEntity) = viewModelScope.launch { repo.toggleDailyFocus(item) }
    fun deleteDailyFocus(item: DailyFocusEntity) = viewModelScope.launch { repo.deleteDailyFocus(item) }

    fun addBacklog(title: String, note: String, minutes: Int) = viewModelScope.launch {
        repo.addBacklog(title, note, minutes)
    }

    fun toggleBacklog(item: BacklogEntity) = viewModelScope.launch { repo.toggleBacklog(item) }
    fun deleteBacklog(item: BacklogEntity) = viewModelScope.launch { repo.deleteBacklog(item) }

    fun addBrainDump(content: String) = viewModelScope.launch { repo.addBrainDump(content) }
    fun deleteBrainDump(item: BrainDumpEntity) = viewModelScope.launch { repo.deleteBrainDump(item) }

    fun addHabit(title: String, reminderTime: String?) = viewModelScope.launch {
        if (habits.value.size >= 7) {
            _statusMessage.value = "Maksimal 7 kebiasaan harian agar tetap fokus & ringan."
            return@launch
        }
        repo.addHabit(title, reminderTime)
    }

    fun toggleHabitToday(item: HabitEntity) = viewModelScope.launch { repo.toggleHabitToday(item) }

    fun useHabitRestDay(item: HabitEntity) = viewModelScope.launch {
        val max = settings.value.maxHabitRestDaysPerWeek
        val ok = repo.useHabitRestDay(item, max)
        _statusMessage.value = if (ok) {
            "Rest Day dipakai untuk \"${item.title}\". Istirahat yang baik!"
        } else {
            "Kuota Rest Day minggu ini habis atau sudah ditandai hari ini."
        }
    }

    fun deleteHabit(item: HabitEntity) = viewModelScope.launch { repo.deleteHabit(item) }

    // ---- Competitions ----
    fun saveCompetition(comp: CompetitionEntity) = viewModelScope.launch {
        val id = repo.saveCompetition(comp)
        val saved = if (comp.id == 0L) comp.copy(id = id) else comp
        NotificationScheduler.scheduleCompetitionReminders(app, saved)
        _statusMessage.value = "Data lomba tersimpan."
    }

    fun deleteCompetition(comp: CompetitionEntity) = viewModelScope.launch { repo.deleteCompetition(comp) }

    // ---- Settings & Media ----
    fun updateSettings(transform: (AnchorSettings) -> AnchorSettings) = viewModelScope.launch {
        lockoutManager.updateSettings(transform)
    }

    fun setLovedOnePhoto(uri: Uri) = viewModelScope.launch {
        val path = LocalMediaStorage.copyUriToInternal(app, uri, "loved_one", "jpg")
        if (path != null) {
            val old = settings.value.lovedOnePhotoPath
            LocalMediaStorage.deleteFileIfExists(old)
            lockoutManager.updateSettings { it.copy(lovedOnePhotoPath = path) }
            _statusMessage.value = "Foto tersimpan lokal."
        }
    }

    fun setCompanionAvatar(uri: Uri) = viewModelScope.launch {
        val path = LocalMediaStorage.copyUriToInternal(app, uri, "companion_avatar", "jpg")
        if (path != null) {
            val old = settings.value.companionAvatarPath
            LocalMediaStorage.deleteFileIfExists(old)
            lockoutManager.updateSettings { it.copy(companionAvatarPath = path) }
            _statusMessage.value = "Avatar karakter tersimpan."
        }
    }

    fun sendCompanionMessage(
        text: String,
        contextTag: String = "Home",
        lockoutReason: String? = null
    ) = viewModelScope.launch {
        val clean = text.trim()
        if (clean.isEmpty() || _isCompanionTyping.value) return@launch
        val s = lockoutManager.getSettings()
        val recentHistory = repo.getRecentCompanionMessages(10)
        repo.addCompanionMessage("user", clean, "User", contextTag)
        _isCompanionTyping.value = true
        try {
            val cleanDays = ((System.currentTimeMillis() - s.streakStartMillis).coerceAtLeast(0L)) / 86_400_000L
            val reply = CompanionChatEngine.reply(
                settings = s,
                userMessage = clean,
                history = recentHistory,
                cleanDays = cleanDays,
                energyPercent = todayEnergy.value?.energyPercent,
                contextTag = contextTag,
                lockoutReason = lockoutReason
            )
            repo.addCompanionMessage("assistant", reply.text, reply.modeLabel, contextTag)
            if (reply.fellBackFromError != null) {
                _statusMessage.value = "AI tidak terjangkau (${reply.fellBackFromError.take(40)}), beralih ke mode Offline."
            }
        } finally {
            _isCompanionTyping.value = false
        }
    }

    fun clearCompanionHistory() = viewModelScope.launch {
        repo.clearCompanionMessages()
        _statusMessage.value = "Riwayat chat dibersihkan."
    }

    fun setVoiceNoteFromUri(uri: Uri) = viewModelScope.launch {
        val path = LocalMediaStorage.copyUriToInternal(app, uri, "voice_note", "m4a")
        if (path != null) {
            val old = settings.value.voiceNotePath
            LocalMediaStorage.deleteFileIfExists(old)
            lockoutManager.updateSettings { it.copy(voiceNotePath = path) }
            _statusMessage.value = "Voice note tersimpan lokal."
        }
    }

    fun setVoiceNotePath(path: String) = viewModelScope.launch {
        val old = settings.value.voiceNotePath
        if (old != path) LocalMediaStorage.deleteFileIfExists(old)
        lockoutManager.updateSettings { it.copy(voiceNotePath = path) }
        _statusMessage.value = "Rekaman voice note tersimpan."
    }

    fun setPanicShakeEnabled(enabled: Boolean) = viewModelScope.launch {
        lockoutManager.updateSettings { it.copy(panicShakeEnabled = enabled) }
        if (enabled && !AnchorAccessibilityService.isRunning) {
            PanicShakeService.start(app)
        } else {
            PanicShakeService.stop(app)
        }
    }

    fun requestStrictChange(type: String, value: String = "", label: String) = viewModelScope.launch {
        val current = lockoutManager.getSettings()
        val now = System.currentTimeMillis()
        // Check 2-minute grace period for freshly added keywords/notes
        val inGrace = value.isNotBlank() && when (type) {
            StrictChangeType.REMOVE_PLAYSTORE_KW -> {
                val ts = current.recentAddedTimestamps["store:$value"] ?: 0L
                ts > 0L && now - ts < StrictChangeType.GRACE_PERIOD_MS
            }
            StrictChangeType.REMOVE_URL_KW -> {
                val ts = current.recentAddedTimestamps["url:$value"] ?: 0L
                ts > 0L && now - ts < StrictChangeType.GRACE_PERIOD_MS
            }
            StrictChangeType.REMOVE_SELF_NOTE -> {
                val ts = current.recentAddedTimestamps["note:$value"] ?: 0L
                ts > 0L && now - ts < StrictChangeType.GRACE_PERIOD_MS
            }
            else -> false
        }

        if (!current.strictModeEnabled || inGrace) {
            lockoutManager.updateSettings { s -> applyStrictChangeToSettings(s, type, value) }
            if (type == StrictChangeType.DISABLE_PANIC_SHAKE) PanicShakeService.stop(app)
            if (inGrace) {
                _statusMessage.value = "Dihapus langsung (dalam masa tenggang 2 menit)."
            }
            return@launch
        }

        val id = "$type|$value"
        val existing = current.pendingStrictChanges.any { it.id == id }
        if (existing) {
            _statusMessage.value = "Perubahan ini sudah menunggu cooldown 24 jam."
            return@launch
        }
        val pending = PendingStrictChange(
            id = id,
            type = type,
            value = value,
            label = label,
            executeAfterMillis = now + StrictChangeType.COOLDOWN_MS
        )
        lockoutManager.updateSettings { s ->
            s.copy(pendingStrictChanges = s.pendingStrictChanges + pending)
        }
        _statusMessage.value = "Strict Mode: \"$label\" dijadwalkan menunggu 24 jam."
    }

    fun cancelStrictChange(id: String) = viewModelScope.launch {
        lockoutManager.updateSettings { s ->
            s.copy(pendingStrictChanges = s.pendingStrictChanges.filterNot { it.id == id })
        }
        _statusMessage.value = "Perubahan dibatalkan — proteksi tetap aktif!"
    }

    fun applyDueStrictChange(id: String) = viewModelScope.launch {
        val current = lockoutManager.getSettings()
        val change = current.pendingStrictChanges.firstOrNull { it.id == id } ?: return@launch
        if (System.currentTimeMillis() < change.executeAfterMillis) {
            _statusMessage.value = "Belum mencapai 24 jam."
            return@launch
        }
        lockoutManager.updateSettings { s ->
            applyStrictChangeToSettings(
                s.copy(pendingStrictChanges = s.pendingStrictChanges.filterNot { it.id == id }),
                change.type,
                change.value
            )
        }
        if (change.type == StrictChangeType.DISABLE_PANIC_SHAKE) PanicShakeService.stop(app)
        _statusMessage.value = "Perubahan diterapkan: ${change.label}"
    }

    private fun applyStrictChangeToSettings(
        s: AnchorSettings,
        type: String,
        value: String
    ): AnchorSettings = when (type) {
        StrictChangeType.REMOVE_PLAYSTORE_KW -> s.copy(blockedPlayStoreKeywords = s.blockedPlayStoreKeywords - value)
        StrictChangeType.REMOVE_URL_KW -> s.copy(blockedKeywords = s.blockedKeywords - value)
        StrictChangeType.REMOVE_SELF_NOTE -> s.copy(
            selfNotes = if (s.selfNotes.size > 1) s.selfNotes - value else s.selfNotes
        )
        StrictChangeType.DISABLE_NIGHT_GUARD -> s.copy(nightGuardEnabled = false)
        StrictChangeType.DISABLE_PANIC_SHAKE -> s.copy(panicShakeEnabled = false)
        StrictChangeType.DISABLE_FRICTION -> s.copy(frictionEnabled = false)
        StrictChangeType.DISABLE_APP_INFO_PROTECT -> s.copy(alwaysProtectAppInfo = false)
        StrictChangeType.DISABLE_STRICT_MODE -> s.copy(strictModeEnabled = false, pendingStrictChanges = emptyList())
        else -> s
    }

    fun exportBackup(uri: Uri) = viewModelScope.launch {
        backupManager.exportToUri(uri)
            .onSuccess { bytes -> _statusMessage.value = "Backup JSON berhasil disimpan ($bytes bytes)." }
            .onFailure { _statusMessage.value = "Gagal export: ${it.message}" }
    }

    fun importBackup(uri: Uri) = viewModelScope.launch {
        backupManager.importFromUri(uri)
            .onSuccess { msg -> _statusMessage.value = msg }
            .onFailure { _statusMessage.value = "Gagal import: ${it.message}" }
    }

    override fun onCleared() {
        super.onCleared()
        ambientPlayer.stop()
        timerJob?.cancel()
        groundingJob?.cancel()
    }
}
