package com.anchor.app.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TriggerJournalDao {
    @Query("SELECT * FROM trigger_journal ORDER BY timestamp DESC")
    fun observeAll(): Flow<List<TriggerJournalEntity>>

    @Query("SELECT * FROM trigger_journal ORDER BY timestamp DESC")
    suspend fun getAll(): List<TriggerJournalEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: TriggerJournalEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<TriggerJournalEntity>)

    @Delete
    suspend fun delete(item: TriggerJournalEntity)

    @Query("DELETE FROM trigger_journal")
    suspend fun clearAll()
}

@Dao
interface TimeCapsuleDao {
    @Query("SELECT * FROM time_capsule ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<TimeCapsuleEntity>>

    @Query("SELECT * FROM time_capsule ORDER BY createdAt DESC")
    suspend fun getAll(): List<TimeCapsuleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: TimeCapsuleEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<TimeCapsuleEntity>)

    @Update
    suspend fun update(item: TimeCapsuleEntity)

    @Delete
    suspend fun delete(item: TimeCapsuleEntity)

    @Query("DELETE FROM time_capsule")
    suspend fun clearAll()
}

@Dao
interface MemoryVaultDao {
    @Query("SELECT * FROM memory_vault ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<MemoryVaultEntity>>

    @Query("SELECT * FROM memory_vault ORDER BY createdAt DESC")
    suspend fun getAll(): List<MemoryVaultEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: MemoryVaultEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<MemoryVaultEntity>)

    @Delete
    suspend fun delete(item: MemoryVaultEntity)

    @Query("DELETE FROM memory_vault")
    suspend fun clearAll()
}

@Dao
interface DailyFocusDao {
    @Query("SELECT * FROM daily_focus WHERE dateKey = :dateKey ORDER BY slotOrder ASC, id ASC")
    fun observeByDate(dateKey: String): Flow<List<DailyFocusEntity>>

    @Query("SELECT * FROM daily_focus ORDER BY dateKey DESC, slotOrder ASC")
    fun observeAll(): Flow<List<DailyFocusEntity>>

    @Query("SELECT * FROM daily_focus")
    suspend fun getAll(): List<DailyFocusEntity>

    @Query("SELECT * FROM daily_focus WHERE dateKey = :dateKey")
    suspend fun getByDate(dateKey: String): List<DailyFocusEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: DailyFocusEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<DailyFocusEntity>)

    @Update
    suspend fun update(item: DailyFocusEntity)

    @Delete
    suspend fun delete(item: DailyFocusEntity)

    @Query("DELETE FROM daily_focus")
    suspend fun clearAll()
}

@Dao
interface BacklogDao {
    @Query("SELECT * FROM backlog ORDER BY isDone ASC, createdAt DESC")
    fun observeAll(): Flow<List<BacklogEntity>>

    @Query("SELECT * FROM backlog")
    suspend fun getAll(): List<BacklogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: BacklogEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<BacklogEntity>)

    @Update
    suspend fun update(item: BacklogEntity)

    @Delete
    suspend fun delete(item: BacklogEntity)

    @Query("DELETE FROM backlog")
    suspend fun clearAll()
}

@Dao
interface HabitDao {
    @Query("SELECT * FROM habits ORDER BY createdAt ASC")
    fun observeAll(): Flow<List<HabitEntity>>

    @Query("SELECT * FROM habits")
    suspend fun getAll(): List<HabitEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: HabitEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<HabitEntity>)

    @Update
    suspend fun update(item: HabitEntity)

    @Delete
    suspend fun delete(item: HabitEntity)

    @Query("DELETE FROM habits")
    suspend fun clearAll()
}

@Dao
interface BrainDumpDao {
    @Query("SELECT * FROM brain_dump ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<BrainDumpEntity>>

    @Query("SELECT * FROM brain_dump")
    suspend fun getAll(): List<BrainDumpEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: BrainDumpEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<BrainDumpEntity>)

    @Delete
    suspend fun delete(item: BrainDumpEntity)

    @Query("DELETE FROM brain_dump")
    suspend fun clearAll()
}

@Dao
interface CompetitionDao {
    @Query("SELECT * FROM competitions ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<CompetitionEntity>>

    @Query("SELECT * FROM competitions")
    suspend fun getAll(): List<CompetitionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: CompetitionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<CompetitionEntity>)

    @Update
    suspend fun update(item: CompetitionEntity)

    @Delete
    suspend fun delete(item: CompetitionEntity)

    @Query("DELETE FROM competitions")
    suspend fun clearAll()
}

@Dao
interface XpLogDao {
    @Query("SELECT * FROM xp_log ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<XpLogEntity>>

    @Query("SELECT COALESCE(SUM(amount), 0) FROM xp_log")
    fun observeTotalXp(): Flow<Int>

    @Query("SELECT * FROM xp_log")
    suspend fun getAll(): List<XpLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: XpLogEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<XpLogEntity>)

    @Query("DELETE FROM xp_log")
    suspend fun clearAll()
}

@Dao
interface EnergyCheckInDao {
    @Query("SELECT * FROM energy_check_in ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<EnergyCheckInEntity>>

    @Query("SELECT * FROM energy_check_in WHERE dateKey = :dateKey ORDER BY createdAt DESC LIMIT 1")
    fun observeByDate(dateKey: String): Flow<EnergyCheckInEntity?>

    @Query("SELECT * FROM energy_check_in")
    suspend fun getAll(): List<EnergyCheckInEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: EnergyCheckInEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<EnergyCheckInEntity>)

    @Query("DELETE FROM energy_check_in")
    suspend fun clearAll()
}

@Dao
interface WeeklyCheckpointDao {
    @Query("SELECT * FROM weekly_checkpoint ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<WeeklyCheckpointEntity>>

    @Query("SELECT * FROM weekly_checkpoint")
    suspend fun getAll(): List<WeeklyCheckpointEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: WeeklyCheckpointEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<WeeklyCheckpointEntity>)

    @Delete
    suspend fun delete(item: WeeklyCheckpointEntity)

    @Query("DELETE FROM weekly_checkpoint")
    suspend fun clearAll()
}

@Dao
interface DzikirLogDao {
    @Query("SELECT * FROM dzikir_log ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<DzikirLogEntity>>

    @Query("SELECT * FROM dzikir_log ORDER BY createdAt DESC")
    suspend fun getAll(): List<DzikirLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: DzikirLogEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<DzikirLogEntity>)

    @Query("DELETE FROM dzikir_log")
    suspend fun clearAll()
}

@Dao
interface CompanionMessageDao {
    @Query("SELECT * FROM companion_message ORDER BY createdAt ASC")
    fun observeAll(): Flow<List<CompanionMessageEntity>>

    @Query("SELECT * FROM companion_message ORDER BY createdAt DESC LIMIT :limit")
    suspend fun getRecent(limit: Int = 12): List<CompanionMessageEntity>

    @Query("SELECT * FROM companion_message ORDER BY createdAt ASC")
    suspend fun getAll(): List<CompanionMessageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: CompanionMessageEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<CompanionMessageEntity>)

    @Query("DELETE FROM companion_message")
    suspend fun clearAll()
}
