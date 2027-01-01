package com.anchor.app.data.local

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.BufferedReader
import java.io.InputStreamReader

@Serializable
data class AnchorBackupPayload(
    val version: Int = 1,
    val exportedAt: Long = System.currentTimeMillis(),
    val settings: AnchorSettings,
    val triggerJournal: List<TriggerJournalEntity> = emptyList(),
    val timeCapsules: List<TimeCapsuleEntity> = emptyList(),
    val memoryVault: List<MemoryVaultEntity> = emptyList(),
    val dailyFocus: List<DailyFocusEntity> = emptyList(),
    val backlog: List<BacklogEntity> = emptyList(),
    val habits: List<HabitEntity> = emptyList(),
    val brainDump: List<BrainDumpEntity> = emptyList(),
    val competitions: List<CompetitionEntity> = emptyList(),
    val xpLogs: List<XpLogEntity> = emptyList(),
    val energyCheckIns: List<EnergyCheckInEntity> = emptyList(),
    val weeklyCheckpoints: List<WeeklyCheckpointEntity> = emptyList(),
    val dzikirLogs: List<DzikirLogEntity> = emptyList(),
    val companionMessages: List<CompanionMessageEntity> = emptyList()
)

class BackupManager(
    private val context: Context,
    private val db: AnchorDatabase,
    private val lockoutManager: LockoutManager
) {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    suspend fun exportToJsonString(): String {
        val payload = AnchorBackupPayload(
            settings = lockoutManager.getSettings(),
            triggerJournal = db.triggerJournalDao().getAll(),
            timeCapsules = db.timeCapsuleDao().getAll(),
            memoryVault = db.memoryVaultDao().getAll(),
            dailyFocus = db.dailyFocusDao().getAll(),
            backlog = db.backlogDao().getAll(),
            habits = db.habitDao().getAll(),
            brainDump = db.brainDumpDao().getAll(),
            competitions = db.competitionDao().getAll(),
            xpLogs = db.xpLogDao().getAll(),
            energyCheckIns = db.energyCheckInDao().getAll(),
            weeklyCheckpoints = db.weeklyCheckpointDao().getAll(),
            dzikirLogs = db.dzikirLogDao().getAll(),
            companionMessages = db.companionMessageDao().getAll()
        )
        return json.encodeToString(payload)
    }

    suspend fun exportToUri(uri: Uri): Result<Int> = runCatching {
        val content = exportToJsonString()
        context.contentResolver.openOutputStream(uri)?.use { out ->
            out.write(content.toByteArray(Charsets.UTF_8))
        } ?: error("Tidak bisa membuka lokasi file untuk menyimpan backup.")
        content.length
    }

    suspend fun importFromUri(uri: Uri): Result<String> = runCatching {
        val text = context.contentResolver.openInputStream(uri)?.use { input ->
            BufferedReader(InputStreamReader(input, Charsets.UTF_8)).readText()
        } ?: error("Tidak bisa membaca file backup.")
        importFromJsonString(text)
    }

    suspend fun importFromJsonString(rawJson: String): String {
        val payload = json.decodeFromString<AnchorBackupPayload>(rawJson)
        db.withTransaction {
            db.triggerJournalDao().clearAll()
            db.timeCapsuleDao().clearAll()
            db.memoryVaultDao().clearAll()
            db.dailyFocusDao().clearAll()
            db.backlogDao().clearAll()
            db.habitDao().clearAll()
            db.brainDumpDao().clearAll()
            db.competitionDao().clearAll()
            db.xpLogDao().clearAll()
            db.energyCheckInDao().clearAll()
            db.weeklyCheckpointDao().clearAll()
            db.dzikirLogDao().clearAll()
            db.companionMessageDao().clearAll()

            if (payload.triggerJournal.isNotEmpty()) db.triggerJournalDao().insertAll(payload.triggerJournal)
            if (payload.timeCapsules.isNotEmpty()) db.timeCapsuleDao().insertAll(payload.timeCapsules)
            if (payload.memoryVault.isNotEmpty()) db.memoryVaultDao().insertAll(payload.memoryVault)
            if (payload.dailyFocus.isNotEmpty()) db.dailyFocusDao().insertAll(payload.dailyFocus)
            if (payload.backlog.isNotEmpty()) db.backlogDao().insertAll(payload.backlog)
            if (payload.habits.isNotEmpty()) db.habitDao().insertAll(payload.habits)
            if (payload.brainDump.isNotEmpty()) db.brainDumpDao().insertAll(payload.brainDump)
            if (payload.competitions.isNotEmpty()) db.competitionDao().insertAll(payload.competitions)
            if (payload.xpLogs.isNotEmpty()) db.xpLogDao().insertAll(payload.xpLogs)
            if (payload.energyCheckIns.isNotEmpty()) db.energyCheckInDao().insertAll(payload.energyCheckIns)
            if (payload.weeklyCheckpoints.isNotEmpty()) db.weeklyCheckpointDao().insertAll(payload.weeklyCheckpoints)
            if (payload.dzikirLogs.isNotEmpty()) db.dzikirLogDao().insertAll(payload.dzikirLogs)
            if (payload.companionMessages.isNotEmpty()) db.companionMessageDao().insertAll(payload.companionMessages)
        }
        lockoutManager.saveSettings(
            payload.settings.copy(
                lockoutUntilMillis = 0L,
                lockoutMode = LockoutMode.NONE,
                focusSessionActive = false,
                focusSessionEndMillis = 0L,
                focusSessionMode = FocusSessionMode.NONE
            )
        )
        return "Restore berhasil: ${payload.memoryVault.size} memori, ${payload.competitions.size} lomba, ${payload.triggerJournal.size} jurnal, ${payload.habits.size} kebiasaan."
    }
}
