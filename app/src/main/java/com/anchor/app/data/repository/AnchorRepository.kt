package com.anchor.app.data.repository

import com.anchor.app.data.local.*
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.time.temporal.WeekFields
import java.util.Locale

class AnchorRepository(
    val db: AnchorDatabase,
    val lockoutManager: LockoutManager
) {
    val settingsFlow: Flow<AnchorSettings> = lockoutManager.settingsFlow
    val triggerJournalFlow: Flow<List<TriggerJournalEntity>> = db.triggerJournalDao().observeAll()
    val timeCapsulesFlow: Flow<List<TimeCapsuleEntity>> = db.timeCapsuleDao().observeAll()
    val memoryVaultFlow: Flow<List<MemoryVaultEntity>> = db.memoryVaultDao().observeAll()
    val allDailyFocusFlow: Flow<List<DailyFocusEntity>> = db.dailyFocusDao().observeAll()
    val backlogFlow: Flow<List<BacklogEntity>> = db.backlogDao().observeAll()
    val habitsFlow: Flow<List<HabitEntity>> = db.habitDao().observeAll()
    val brainDumpFlow: Flow<List<BrainDumpEntity>> = db.brainDumpDao().observeAll()
    val competitionsFlow: Flow<List<CompetitionEntity>> = db.competitionDao().observeAll()
    val xpLogsFlow: Flow<List<XpLogEntity>> = db.xpLogDao().observeAll()
    val totalXpFlow: Flow<Int> = db.xpLogDao().observeTotalXp()
    val energyCheckInsFlow: Flow<List<EnergyCheckInEntity>> = db.energyCheckInDao().observeAll()
    val weeklyCheckpointsFlow: Flow<List<WeeklyCheckpointEntity>> = db.weeklyCheckpointDao().observeAll()
    val dzikirLogsFlow: Flow<List<DzikirLogEntity>> = db.dzikirLogDao().observeAll()
    val companionMessagesFlow: Flow<List<CompanionMessageEntity>> = db.companionMessageDao().observeAll()

    fun observeTodayFocus(dateKey: String = todayKey()): Flow<List<DailyFocusEntity>> =
        db.dailyFocusDao().observeByDate(dateKey)

    fun observeTodayEnergy(dateKey: String = todayKey()): Flow<EnergyCheckInEntity?> =
        db.energyCheckInDao().observeByDate(dateKey)

    suspend fun awardXp(source: String, amount: Int, dateKey: String = todayKey()) {
        db.xpLogDao().insert(XpLogEntity(source = source, amount = amount, dateKey = dateKey))
    }

    suspend fun logDzikirSession(
        astaghfirullah: Int = 33,
        subhanallah: Int = 33,
        tahlil: Int = 33,
        source: String = "SOS"
    ) {
        db.dzikirLogDao().insert(
            DzikirLogEntity(
                astaghfirullahCount = astaghfirullah,
                subhanallahCount = subhanallah,
                tahlilCount = tahlil,
                source = source,
                dateKey = todayKey()
            )
        )
        awardXp("Dzikir 99× ($source)", 40)
    }

    suspend fun addCompanionMessage(
        role: String,
        content: String,
        modeLabel: String,
        contextTag: String
    ) {
        db.companionMessageDao().insert(
            CompanionMessageEntity(
                role = role,
                content = content.trim(),
                modeLabel = modeLabel,
                contextTag = contextTag
            )
        )
    }

    suspend fun getRecentCompanionMessages(limit: Int = 12): List<CompanionMessageEntity> =
        db.companionMessageDao().getRecent(limit).reversed()

    suspend fun clearCompanionMessages() = db.companionMessageDao().clearAll()

    suspend fun saveEnergyCheckIn(percent: Int, note: String = "", dateKey: String = todayKey()) {
        db.energyCheckInDao().insert(
            EnergyCheckInEntity(
                dateKey = dateKey,
                energyPercent = percent.coerceIn(1, 100),
                note = note.trim()
            )
        )
        awardXp("Energy Check-in", 10, dateKey)
    }

    suspend fun logTrigger(trigger: String, note: String, isRelapse: Boolean) {
        db.triggerJournalDao().insert(
            TriggerJournalEntity(
                trigger = trigger.trim(),
                note = note.trim(),
                isRelapse = isRelapse
            )
        )
        if (!isRelapse) awardXp("Mencatat & Menahan Urge", 20)
    }

    suspend fun resetStreakWithJournal(trigger: String, reflection: String) {
        db.triggerJournalDao().insert(
            TriggerJournalEntity(
                trigger = trigger.ifBlank { "Relapse" },
                note = reflection.trim(),
                isRelapse = true
            )
        )
        lockoutManager.resetStreak()
    }

    suspend fun deleteTrigger(item: TriggerJournalEntity) = db.triggerJournalDao().delete(item)

    suspend fun addTimeCapsule(title: String, content: String, unlockAtMillis: Long?, unlockStreakDays: Int?) {
        db.timeCapsuleDao().insert(
            TimeCapsuleEntity(
                title = title.trim(),
                content = content.trim(),
                unlockAtMillis = unlockAtMillis,
                unlockStreakDays = unlockStreakDays
            )
        )
        awardXp("Menulis Time Capsule", 15)
    }

    suspend fun markCapsuleOpened(item: TimeCapsuleEntity) {
        db.timeCapsuleDao().update(item.copy(isOpened = true))
    }

    suspend fun deleteCapsule(item: TimeCapsuleEntity) = db.timeCapsuleDao().delete(item)

    suspend fun addMemory(content: String, photoPath: String?) {
        db.memoryVaultDao().insert(
            MemoryVaultEntity(
                content = content.trim(),
                photoUri = photoPath
            )
        )
        awardXp("Memory Vault", 15)
    }

    suspend fun deleteMemory(item: MemoryVaultEntity) = db.memoryVaultDao().delete(item)

    suspend fun addDailyFocus(
        title: String,
        estimatedMinutes: Int,
        startTime: String?,
        endTime: String?,
        linkedCompetitionId: Long?,
        dateKey: String = todayKey()
    ): Long {
        val existing = db.dailyFocusDao().getByDate(dateKey)
        if (existing.size >= 3) return -1L
        return db.dailyFocusDao().insert(
            DailyFocusEntity(
                title = title.trim(),
                estimatedMinutes = estimatedMinutes,
                startTime = startTime?.takeIf { it.isNotBlank() },
                endTime = endTime?.takeIf { it.isNotBlank() },
                dateKey = dateKey,
                linkedCompetitionId = linkedCompetitionId,
                slotOrder = existing.size
            )
        )
    }

    suspend fun toggleDailyFocus(item: DailyFocusEntity) {
        val updated = item.copy(isCompleted = !item.isCompleted)
        db.dailyFocusDao().update(updated)
        if (updated.isCompleted) {
            awardXp("Top 3 Focus Selesai", 40, item.dateKey)
            val allToday = db.dailyFocusDao().getByDate(item.dateKey)
            if (allToday.size == 3 && allToday.all { it.isCompleted }) {
                awardXp("Win Day Bonus!", 60, item.dateKey)
            }
        }
    }

    suspend fun deleteDailyFocus(item: DailyFocusEntity) = db.dailyFocusDao().delete(item)

    suspend fun addBacklog(title: String, note: String, estimatedMinutes: Int) {
        db.backlogDao().insert(
            BacklogEntity(title = title.trim(), note = note.trim(), estimatedMinutes = estimatedMinutes)
        )
    }

    suspend fun toggleBacklog(item: BacklogEntity) = db.backlogDao().update(item.copy(isDone = !item.isDone))
    suspend fun deleteBacklog(item: BacklogEntity) = db.backlogDao().delete(item)

    suspend fun addHabit(title: String, reminderTime: String?) {
        db.habitDao().insert(
            HabitEntity(
                title = title.trim(),
                restWeekKey = currentWeekKey(),
                reminderTime = reminderTime?.takeIf { it.isNotBlank() }
            )
        )
    }

    suspend fun toggleHabitToday(item: HabitEntity, today: String = todayKey()) {
        val yesterday = LocalDate.now().minusDays(1).toString()
        val week = currentWeekKey()
        val usedThisWeek = if (item.restWeekKey == week) item.restDaysUsedThisWeek else 0

        if (item.lastCompletedDate == today) {
            val rolledBack = (item.currentStreak - 1).coerceAtLeast(0)
            db.habitDao().update(
                item.copy(
                    currentStreak = rolledBack,
                    lastCompletedDate = null,
                    restWeekKey = week,
                    restDaysUsedThisWeek = usedThisWeek
                )
            )
        } else {
            val continued = item.lastCompletedDate == yesterday || item.lastRestDate == yesterday
            val newStreak = if (continued) item.currentStreak + 1 else 1
            db.habitDao().update(
                item.copy(
                    currentStreak = newStreak,
                    bestStreak = maxOf(item.bestStreak, newStreak),
                    lastCompletedDate = today,
                    restWeekKey = week,
                    restDaysUsedThisWeek = usedThisWeek
                )
            )
            awardXp("Habit Selesai: ${item.title}", 20, today)
        }
    }

    suspend fun useHabitRestDay(item: HabitEntity, maxPerWeek: Int): Boolean {
        val week = currentWeekKey()
        val today = todayKey()
        val used = if (item.restWeekKey == week) item.restDaysUsedThisWeek else 0
        if (used >= maxPerWeek || item.lastRestDate == today || item.lastCompletedDate == today) {
            return false
        }
        db.habitDao().update(
            item.copy(
                restWeekKey = week,
                restDaysUsedThisWeek = used + 1,
                lastRestDate = today
            )
        )
        return true
    }

    suspend fun deleteHabit(item: HabitEntity) = db.habitDao().delete(item)

    suspend fun addBrainDump(content: String) {
        if (content.isBlank()) return
        db.brainDumpDao().insert(BrainDumpEntity(content = content.trim()))
    }

    suspend fun deleteBrainDump(item: BrainDumpEntity) = db.brainDumpDao().delete(item)

    suspend fun saveCompetition(item: CompetitionEntity): Long {
        val id = db.competitionDao().insert(item)
        if (item.id == 0L) awardXp("Tambah Target Lomba", 25)
        return id
    }

    suspend fun updateCompetition(item: CompetitionEntity) = db.competitionDao().update(item)
    suspend fun deleteCompetition(item: CompetitionEntity) = db.competitionDao().delete(item)

    suspend fun saveWeeklyCheckpoint(biggestWin: String, hardestMoment: String, nextWeekPlan: String) {
        db.weeklyCheckpointDao().insert(
            WeeklyCheckpointEntity(
                weekKey = currentWeekKey(),
                biggestWin = biggestWin.trim(),
                hardestMoment = hardestMoment.trim(),
                nextWeekPlan = nextWeekPlan.trim()
            )
        )
        awardXp("Checkpoint Mingguan", 50)
    }

    companion object {
        fun todayKey(): String = LocalDate.now().toString()

        fun currentWeekKey(): String {
            val now = LocalDate.now()
            val wf = WeekFields.of(Locale.getDefault())
            val week = now.get(wf.weekOfWeekBasedYear())
            val year = now.get(wf.weekBasedYear())
            return "$year-W${week.toString().padStart(2, '0')}"
        }

        fun calculateLevel(totalXp: Int): Pair<Int, Float> {
            // 200 XP per level, progressively increasing slightly
            val level = (totalXp / 200) + 1
            val progress = (totalXp % 200) / 200f
            return level to progress
        }
    }
}
