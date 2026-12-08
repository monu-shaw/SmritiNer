package com.sih26003.smriti.data.local

import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow
import org.json.JSONObject
import java.util.UUID

class SmritiRepository(private val database: AppDatabase, private val requestSync: () -> Unit = {}) {
    suspend fun gameConfig(domain: String): GameConfigEntity? = database.patientDao().configsSnapshot().firstOrNull { it.domain == domain }
    suspend fun familyCards(): List<FamilyCardEntity> {
        val copies = mutableListOf<java.io.File>()
        try {
            return database.withTransaction { database.patientDao().familySnapshot().mapNotNull { row ->
                val source = java.io.File(row.localImagePath)
                if (!source.isFile) return@mapNotNull null
                // A quiz owns a snapshot; bundle reconciliation may replace/delete original photos.
                val directory = java.io.File(source.parentFile!!.parentFile, "quiz_photos").apply { mkdirs() }
                val snapshot = java.io.File.createTempFile("quiz-", ".img", directory)
                copies.add(snapshot)
                source.copyTo(snapshot, overwrite = true)
                row.copy(localImagePath = snapshot.absolutePath)
            } }
        } catch (e: Exception) { copies.forEach { it.delete() }; throw e }
    }
    suspend fun language(): String = database.patientDao().profile()?.preferredLanguage ?: "en"
    suspend fun difficulty(domain: String, initial: Int): AdaptiveStateEntity =
        database.telemetryDao().adaptiveState(domain) ?: AdaptiveStateEntity(domain, initial.coerceIn(1, 10), 0)

    suspend fun recordAnswer(domain: String, correct: Boolean, latencyMillis: Long, initialLevel: Int): AdaptiveStateEntity {
        val id = UUID.randomUUID().toString()
        val now = System.currentTimeMillis()
        val updated = database.withTransaction {
            val previous = difficulty(domain, initialLevel)
            val next = com.sih26003.smriti.ui.games.staircase(previous, correct)
            val latency = latencyMillis.coerceAtLeast(0)
            database.telemetryDao().insertSession(GameSessionEntity(id, domain, if (correct) 1 else 0, 1, now, latency, previous.difficultyLevel))
            database.telemetryDao().saveAdaptiveState(next)
            val patient = database.patientDao().profile()
            if (patient != null && patient.pairingCode.isNotEmpty()) {
                val payload = JSONObject().put("domain", domain).put("game_mode", domain).put("difficulty_level", previous.difficultyLevel)
                    .put("correct_answers", if (correct) 1 else 0).put("question_count", 1)
                    .put("accuracy", if (correct) 100 else 0).put("latency_ms", latency).put("completed_at_epoch_ms", now)
                database.outboxDao().enqueue(SyncOutboxEntity(id, "game_session.completed", payload.toString(), now, patient.patientId))
                if (next.difficultyLevel != previous.difficultyLevel) {
                    database.outboxDao().enqueue(SyncOutboxEntity(UUID.randomUUID().toString(), "adaptive_parameter.updated",
                        JSONObject().put("domain", domain).put("difficulty_level", next.difficultyLevel).toString(), now, patient.patientId))
                }
            }
            next
        }
        runCatching { requestSync() } // A scheduler failure must not turn a committed answer into a retry.
        return updated
    }

    suspend fun recordDelayedWordList(correct: Boolean, latency: Long, level: Int, mode: String = com.sih26003.smriti.ui.games.WORD_LIST_MODE) {
        val id = UUID.randomUUID().toString()
        val now = System.currentTimeMillis()
        database.withTransaction {
            val patient = database.patientDao().profile() ?: return@withTransaction
            database.telemetryDao().insertSession(GameSessionEntity(id, "MEMORY", if (correct) 1 else 0, 1, now, latency, level))
            database.telemetryDao().saveAdaptiveState(AdaptiveStateEntity(
                mode,
                if (mode == "NBACK_PICTURES_1") 1
                else if (mode == "PICTURES_FORWARD") com.sih26003.smriti.ui.games.nextPictureLevel(level, correct)
                else com.sih26003.smriti.ui.games.nextWordListLevel(level, correct), 0))
            if (patient.pairingCode.isNotEmpty()) {
                val payload = JSONObject().put("domain", "MEMORY").put("game_mode", mode)
                    .put("difficulty_level", level).put("correct_answers", if (correct) 1 else 0).put("question_count", 1)
                    .put("latency_ms", latency).put("completed_at_epoch_ms", now)
                database.outboxDao().enqueue(SyncOutboxEntity(id, "game_session.completed", payload.toString(), now, patient.patientId))
            }
        }
        runCatching { requestSync() }
    }
    val sessions: Flow<List<GameSessionEntity>> = database.telemetryDao().observeSessions()
    val reminders: Flow<List<ReminderEntity>> = database.reminderDao().observeReminders()
    val pendingSyncCount: Flow<Int> = database.outboxDao().observePendingCount()

    suspend fun initialize() {
        if (database.patientDao().profile()?.pairingCode != "") return
        val dao = database.reminderDao()
        if (dao.reminderCount() == 0) {
            dao.insertAll(
                listOf(
                    ReminderEntity("medicine-morning", "Morning medicine", "Take with breakfast", "Medicine", "8:00 AM"),
                    ReminderEntity("water-midday", "Have a glass of water", "A little sip is a good start", "Hydration", "12:00 PM"),
                    ReminderEntity("walk-afternoon", "Afternoon walk", "A short walk with family", "Daily activity", "3:30 PM"),
                    ReminderEntity("visit-friday", "Clinic appointment", "Family will go with you", "Appointment", "Friday · 10:00 AM"),
                ),
            )
        }
    }

    suspend fun recordSession(domain: String, correct: Int, total: Int, difficulty: Int = 1) {
        val id = UUID.randomUUID().toString()
        val completedAt = System.currentTimeMillis()
        val payload = JSONObject()
            .put("session_id", id)
            .put("domain", domain)
            .put("game_mode", domain)
            .put("difficulty_level", difficulty)
            .put("correct_answers", correct)
            .put("question_count", total)
            .put("completed_at_epoch_ms", completedAt)
            .toString()
        database.withTransaction {
            database.telemetryDao().insertSession(
                GameSessionEntity(id, domain, correct, total, completedAt),
            )
            if (!database.patientDao().profile()?.pairingCode.isNullOrEmpty()) database.outboxDao().enqueue(
                SyncOutboxEntity(id, "game_session.completed", payload, completedAt, database.patientDao().profile()!!.patientId),
            )
        }
        requestSync()
    }

    suspend fun completeReminder(reminder: ReminderEntity, eventId: String = UUID.randomUUID().toString()) {
        val id = eventId
        val completedAt = System.currentTimeMillis()
        val payload = JSONObject()
            .put("log_id", id)
            .put("reminder_id", reminder.id)
            .put("completed_at_epoch_ms", completedAt)
            .toString()
        database.withTransaction {
            if (database.reminderDao().find(reminder.id)?.enabled != true) return@withTransaction
            database.reminderDao().insertLog(ReminderLogEntity(id, reminder.id, completedAt))
            if (!database.patientDao().profile()?.pairingCode.isNullOrEmpty()) database.outboxDao().enqueue(
                SyncOutboxEntity(id, "reminder.completed", payload, completedAt, database.patientDao().profile()!!.patientId),
            )
        }
        runCatching { requestSync() }
    }
}
