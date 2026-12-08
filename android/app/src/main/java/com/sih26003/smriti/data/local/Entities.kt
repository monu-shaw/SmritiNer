package com.sih26003.smriti.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "game_sessions")
data class GameSessionEntity(
    @PrimaryKey val id: String,
    val domain: String,
    val correctAnswers: Int,
    val questionCount: Int,
    val completedAtEpochMillis: Long,
    @androidx.room.ColumnInfo(defaultValue = "0") val totalLatencyMillis: Long = 0,
    @androidx.room.ColumnInfo(defaultValue = "1") val difficultyLevel: Int = 1,
)

@Entity(tableName = "adaptive_state")
data class AdaptiveStateEntity(@PrimaryKey val domain: String, val difficultyLevel: Int, val consecutiveCorrect: Int)

@Entity(tableName = "reminders")
data class ReminderEntity(
    @PrimaryKey val id: String,
    val title: String,
    val detail: String,
    val category: String,
    val dueLabel: String,
    val enabled: Boolean = true,
    @androidx.room.ColumnInfo(defaultValue = "'1,2,3,4,5,6,7'") val daysOfWeek: String = "1,2,3,4,5,6,7",
    @androidx.room.ColumnInfo(defaultValue = "'en'") val locale: String = "en",
)

@Entity(tableName = "reminder_alerts")
data class ReminderAlertEntity(
    @PrimaryKey val reminderId: String,
    val occurrenceId: String,
    val triggeredAt: Long,
    val snoozeUntil: Long = 0,
    val status: String = "RINGING",
)

@Entity(tableName = "patient_profile")
data class PatientProfileEntity(
    @PrimaryKey val patientId: String,
    val fullName: String,
    val pairingCode: String,
    val preferredLanguage: String,
    val lastSyncedAt: Long,
)

@Entity(tableName = "game_configs")
data class GameConfigEntity(@PrimaryKey val id: String, val domain: String, val difficultyLevel: Int, val payload: String)

@Entity(tableName = "family_cards")
data class FamilyCardEntity(@PrimaryKey val id: String, val personName: String, val relationship: String, val localImagePath: String, val distractorOptions: String)

@Entity(tableName = "reminder_logs")
data class ReminderLogEntity(
    @PrimaryKey val id: String,
    val reminderId: String,
    val completedAtEpochMillis: Long,
)

@Entity(tableName = "sync_outbox")
data class SyncOutboxEntity(
    @PrimaryKey val idempotencyKey: String,
    val eventType: String,
    val payload: String,
    val createdAtEpochMillis: Long,
    @androidx.room.ColumnInfo(defaultValue = "''") val patientId: String = "",
)
