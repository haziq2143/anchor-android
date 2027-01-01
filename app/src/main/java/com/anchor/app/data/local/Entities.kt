package com.anchor.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Serializable
@Entity(tableName = "trigger_journal")
data class TriggerJournalEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val trigger: String,
    val note: String,
    val isRelapse: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
)

@Serializable
@Entity(tableName = "time_capsule")
data class TimeCapsuleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val content: String,
    val unlockAtMillis: Long? = null,
    val unlockStreakDays: Int? = null,
    val isOpened: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(tableName = "memory_vault")
data class MemoryVaultEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val content: String,
    val photoUri: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(tableName = "daily_focus")
data class DailyFocusEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val estimatedMinutes: Int = 25,
    val startTime: String? = null,
    val endTime: String? = null,
    val dateKey: String,
    val isCompleted: Boolean = false,
    val linkedCompetitionId: Long? = null,
    val slotOrder: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(tableName = "backlog")
data class BacklogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val note: String = "",
    val estimatedMinutes: Int = 25,
    val isDone: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(tableName = "habits")
data class HabitEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val currentStreak: Int = 0,
    val bestStreak: Int = 0,
    val lastCompletedDate: String? = null,
    val restDaysUsedThisWeek: Int = 0,
    val restWeekKey: String = "",
    val lastRestDate: String? = null,
    val reminderTime: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(tableName = "brain_dump")
data class BrainDumpEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val content: String,
    val createdAt: Long = System.currentTimeMillis()
)

object CompetitionStatus {
    const val WISHLIST = "WISHLIST"
    const val ACTIVE = "ACTIVE"
    const val PENDING_RESULT = "PENDING_RESULT"
    const val COMPLETED = "COMPLETED"
}

@Serializable
@Entity(tableName = "competitions")
data class CompetitionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val category: String = "",
    val registrationDeadline: Long? = null,
    val submissionDeadline: Long? = null,
    val registrationFee: Long? = null,
    val isFeePaid: Boolean = false,
    val prizeInfo: String? = null,
    val selfReward: String? = null,
    val isRewardClaimed: Boolean = false,
    val guideUrl: String? = null,
    val checklistJson: String = "[]",
    val progressPercent: Int = 0,
    val teamNotes: String = "",
    val importantLinks: String? = null,
    val status: String = CompetitionStatus.WISHLIST,
    val result: String? = null,
    val evaluation: String = "",
    val certificateUrl: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(tableName = "xp_log")
data class XpLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val source: String,
    val amount: Int,
    val dateKey: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(tableName = "energy_check_in")
data class EnergyCheckInEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateKey: String,
    val energyPercent: Int,
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(tableName = "weekly_checkpoint")
data class WeeklyCheckpointEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val weekKey: String,
    val biggestWin: String,
    val hardestMoment: String,
    val nextWeekPlan: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Serializable
data class ChecklistItem(
    val text: String,
    val done: Boolean = false
)

@Serializable
@Entity(tableName = "dzikir_log")
data class DzikirLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val astaghfirullahCount: Int = 33,
    val subhanallahCount: Int = 33,
    val tahlilCount: Int = 33,
    val source: String = "SOS",
    val dateKey: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(tableName = "companion_message")
data class CompanionMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val role: String, // "user" or "assistant"
    val content: String,
    val modeLabel: String = "Offline", // "Offline", "Gemini", "Groq"
    val contextTag: String = "Home", // "Home" or "SOS Lockout"
    val createdAt: Long = System.currentTimeMillis()
)
