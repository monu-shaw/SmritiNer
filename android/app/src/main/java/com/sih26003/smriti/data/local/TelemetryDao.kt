package com.sih26003.smriti.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TelemetryDao {
    @Query("DELETE FROM game_sessions") suspend fun clearSessions()
    @Query("DELETE FROM adaptive_state") suspend fun clearAdaptive()
    @Query("SELECT * FROM adaptive_state WHERE domain = :domain")
    suspend fun adaptiveState(domain: String): AdaptiveStateEntity?
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveAdaptiveState(state: AdaptiveStateEntity)
    @Query("SELECT * FROM game_sessions ORDER BY completedAtEpochMillis DESC")
    fun observeSessions(): Flow<List<GameSessionEntity>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertSession(session: GameSessionEntity)

    @Query("SELECT COUNT(*) FROM game_sessions")
    suspend fun sessionCount(): Int
}

@Dao
interface ReminderDao {
    @Query("DELETE FROM reminder_logs") suspend fun clearLogs()
    @Query("DELETE FROM reminder_alerts") suspend fun clearAlerts()
    @Query("SELECT * FROM reminders WHERE id = :id")
    suspend fun find(id: String): ReminderEntity?
    @Query("SELECT * FROM reminders WHERE id = :id")
    fun observe(id: String): Flow<ReminderEntity?>
    @Query("SELECT * FROM reminder_alerts WHERE reminderId = :id")
    suspend fun alert(id: String): ReminderAlertEntity?
    @Query("SELECT * FROM reminder_alerts WHERE reminderId = :id")
    fun observeAlert(id: String): Flow<ReminderAlertEntity?>
    @Query("SELECT * FROM reminder_alerts WHERE status IN ('RINGING', 'SNOOZED')")
    suspend fun pendingAlerts(): List<ReminderAlertEntity>
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveAlert(alert: ReminderAlertEntity)
    @Query("SELECT * FROM reminders")
    suspend fun all(): List<ReminderEntity>

    @Query("DELETE FROM reminders")
    suspend fun clear()
    @Query("SELECT * FROM reminders WHERE enabled = 1 ORDER BY dueLabel")
    fun observeReminders(): Flow<List<ReminderEntity>>

    @Query("SELECT COUNT(*) FROM reminders")
    suspend fun reminderCount(): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(reminders: List<ReminderEntity>)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertLog(log: ReminderLogEntity)
}

@Dao
interface PatientDao {
    @Query("DELETE FROM patient_profile") suspend fun clearProfile()
    @Query("SELECT * FROM game_configs")
    suspend fun configsSnapshot(): List<GameConfigEntity>
    @Query("SELECT * FROM family_cards")
    suspend fun familySnapshot(): List<FamilyCardEntity>
    @Query("SELECT * FROM patient_profile LIMIT 1")
    fun observeProfile(): Flow<PatientProfileEntity?>
    @Query("SELECT * FROM patient_profile LIMIT 1")
    suspend fun profile(): PatientProfileEntity?
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun save(profile: PatientProfileEntity)
    @Query("SELECT * FROM game_configs")
    fun observeConfigs(): Flow<List<GameConfigEntity>>
    @Query("SELECT * FROM family_cards")
    fun observeFamily(): Flow<List<FamilyCardEntity>>
    @Query("DELETE FROM game_configs")
    suspend fun clearConfigs()
    @Query("DELETE FROM family_cards")
    suspend fun clearFamily()
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun configs(rows: List<GameConfigEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun family(rows: List<FamilyCardEntity>)
}

@Dao
interface OutboxDao {
    @Query("SELECT * FROM sync_outbox WHERE patientId = :patientId ORDER BY createdAtEpochMillis, idempotencyKey LIMIT :limit")
    suspend fun nextBatch(patientId: String, limit: Int = 100): List<SyncOutboxEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun enqueue(event: SyncOutboxEntity)

    @Query("DELETE FROM sync_outbox WHERE idempotencyKey IN (:keys)")
    suspend fun deleteUploaded(keys: List<String>)

    @Query("SELECT COUNT(*) FROM sync_outbox WHERE patientId IN (SELECT patientId FROM patient_profile WHERE pairingCode != '')")
    fun observePendingCount(): Flow<Int>
}
