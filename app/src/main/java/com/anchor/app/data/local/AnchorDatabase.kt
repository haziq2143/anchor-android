package com.anchor.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        TriggerJournalEntity::class,
        TimeCapsuleEntity::class,
        MemoryVaultEntity::class,
        DailyFocusEntity::class,
        BacklogEntity::class,
        HabitEntity::class,
        BrainDumpEntity::class,
        CompetitionEntity::class,
        XpLogEntity::class,
        EnergyCheckInEntity::class,
        WeeklyCheckpointEntity::class,
        DzikirLogEntity::class,
        CompanionMessageEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class AnchorDatabase : RoomDatabase() {
    abstract fun triggerJournalDao(): TriggerJournalDao
    abstract fun timeCapsuleDao(): TimeCapsuleDao
    abstract fun memoryVaultDao(): MemoryVaultDao
    abstract fun dailyFocusDao(): DailyFocusDao
    abstract fun backlogDao(): BacklogDao
    abstract fun habitDao(): HabitDao
    abstract fun brainDumpDao(): BrainDumpDao
    abstract fun competitionDao(): CompetitionDao
    abstract fun xpLogDao(): XpLogDao
    abstract fun energyCheckInDao(): EnergyCheckInDao
    abstract fun weeklyCheckpointDao(): WeeklyCheckpointDao
    abstract fun dzikirLogDao(): DzikirLogDao
    abstract fun companionMessageDao(): CompanionMessageDao

    companion object {
        @Volatile
        private var INSTANCE: AnchorDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `dzikir_log` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `astaghfirullahCount` INTEGER NOT NULL,
                        `subhanallahCount` INTEGER NOT NULL,
                        `tahlilCount` INTEGER NOT NULL,
                        `source` TEXT NOT NULL,
                        `dateKey` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `companion_message` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `role` TEXT NOT NULL,
                        `content` TEXT NOT NULL,
                        `modeLabel` TEXT NOT NULL,
                        `contextTag` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): AnchorDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AnchorDatabase::class.java,
                    "anchor.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .fallbackToDestructiveMigration(true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
