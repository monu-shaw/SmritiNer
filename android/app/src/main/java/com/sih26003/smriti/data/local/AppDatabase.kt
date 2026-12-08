package com.sih26003.smriti.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [GameSessionEntity::class, ReminderEntity::class, ReminderLogEntity::class, SyncOutboxEntity::class, PatientProfileEntity::class, GameConfigEntity::class, FamilyCardEntity::class, AdaptiveStateEntity::class, ReminderAlertEntity::class],
    version = 4,
    exportSchema = true,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun patientDao(): PatientDao
    abstract fun telemetryDao(): TelemetryDao
    abstract fun reminderDao(): ReminderDao
    abstract fun outboxDao(): OutboxDao
    companion object {
        val MIGRATION_3_4 = object : androidx.room.migration.Migration(3, 4) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE reminders ADD COLUMN locale TEXT NOT NULL DEFAULT 'en'")
                db.execSQL("CREATE TABLE IF NOT EXISTS reminder_alerts (reminderId TEXT NOT NULL PRIMARY KEY, occurrenceId TEXT NOT NULL, triggeredAt INTEGER NOT NULL, snoozeUntil INTEGER NOT NULL, status TEXT NOT NULL)")
            }
        }
        val MIGRATION_2_3 = object : androidx.room.migration.Migration(2, 3) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE game_sessions ADD COLUMN totalLatencyMillis INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE game_sessions ADD COLUMN difficultyLevel INTEGER NOT NULL DEFAULT 1")
                db.execSQL("CREATE TABLE IF NOT EXISTS adaptive_state (domain TEXT NOT NULL PRIMARY KEY, difficultyLevel INTEGER NOT NULL, consecutiveCorrect INTEGER NOT NULL)")
            }
        }
        val MIGRATION_1_2 = object : androidx.room.migration.Migration(1, 2) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE reminders ADD COLUMN daysOfWeek TEXT NOT NULL DEFAULT '1,2,3,4,5,6,7'")
                db.execSQL("ALTER TABLE sync_outbox ADD COLUMN patientId TEXT NOT NULL DEFAULT ''")
                db.execSQL("CREATE TABLE IF NOT EXISTS patient_profile (patientId TEXT NOT NULL PRIMARY KEY, fullName TEXT NOT NULL, pairingCode TEXT NOT NULL, preferredLanguage TEXT NOT NULL, lastSyncedAt INTEGER NOT NULL)")
                db.execSQL("CREATE TABLE IF NOT EXISTS game_configs (id TEXT NOT NULL PRIMARY KEY, domain TEXT NOT NULL, difficultyLevel INTEGER NOT NULL, payload TEXT NOT NULL)")
                db.execSQL("CREATE TABLE IF NOT EXISTS family_cards (id TEXT NOT NULL PRIMARY KEY, personName TEXT NOT NULL, relationship TEXT NOT NULL, localImagePath TEXT NOT NULL, distractorOptions TEXT NOT NULL)")
            }
        }
    }
}
