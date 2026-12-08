package com.sih26003.smriti.data

import android.content.Context
import androidx.room.withTransaction
import com.sih26003.smriti.BuildConfig
import com.sih26003.smriti.data.local.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URI
import java.time.Instant
import java.util.Locale

/** Never log URLs or response bodies: the pairing code is a bearer credential. */
class PatientSync(private val context: Context, private val db: AppDatabase) {
    private val mutex = Mutex()
    val profile = db.patientDao().observeProfile()
    val configs = db.patientDao().observeConfigs()
    val family = db.patientDao().observeFamily()

    suspend fun logout() = withContext(Dispatchers.IO) {
        // Serialize with pairing/network sync: an in-flight bundle cannot restore the old profile.
        mutex.withLock {
            db.withTransaction {
                // Complete media cleanup before removing the profile, so failures remain retryable on the caregiver screen.
                listOf("family_photos", "quiz_photos").forEach { directory ->
                    File(context.filesDir, directory).listFiles()?.filter { it.isFile }?.forEach { file ->
                        check(file.delete() || !file.exists()) { "Could not clear cached photos" }
                    }
                }
                val old = db.reminderDao().all()
                db.patientDao().clearProfile()
                db.reminderDao().clear()
                com.sih26003.smriti.data.alarm.ReminderAlarmScheduler(context).replace(old, emptyList())
                db.reminderDao().clearAlerts()
                db.reminderDao().clearLogs()
                db.telemetryDao().clearSessions()
                db.telemetryDao().clearAdaptive()
                db.patientDao().clearConfigs()
                db.patientDao().clearFamily()
                context.getSystemService(android.app.NotificationManager::class.java).cancelAll()
                // Outbox rows retain their original patientId and are never assigned to a new patient.
            }
        }
    }

    private fun request(path: String, body: JSONObject? = null): JSONObject {
        val connection = URI(BuildConfig.BASE_URL + path).toURL().openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = 15_000
            connection.readTimeout = 30_000
            connection.instanceFollowRedirects = false
            if (body != null) {
                connection.requestMethod = "POST"
                connection.doOutput = true
                connection.setRequestProperty("Content-Type", "application/json")
                connection.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            }
            val status = connection.responseCode
            if (status !in 200..299) throw java.io.IOException("Backend request failed ($status)")
            return connection.inputStream.bufferedReader().use { JSONObject(it.readText()) }
        } finally { connection.disconnect() }
    }

    suspend fun pair(rawCode: String) = withContext(Dispatchers.IO) {
        mutex.withLock {
            check(db.patientDao().profile() == null) { "This tablet is already configured." }
            val code = rawCode.trim().uppercase(Locale.ROOT)
            require(code.matches(Regex("[A-Z0-9]{6}")))
            val patient = request("/api/patient/pair", JSONObject().put("pairing_code", code)).getJSONObject("patient")
            cacheBundle(code, patient.getString("id"))
            OutboxSyncWorker.enqueue(context)
        }
    }

    suspend fun sync() = withContext(Dispatchers.IO) {
        mutex.withLock {
            val patient = db.patientDao().profile() ?: return@withLock
            if (patient.pairingCode.isEmpty()) return@withLock
            try {
            while (true) {
                val batch = db.outboxDao().nextBatch(patient.patientId)
                if (batch.isEmpty()) break
                val games = JSONArray()
                val reminders = JSONArray()
                val adaptive = linkedMapOf<String, JSONObject>()
                batch.forEach { event ->
                    val old = JSONObject(event.payload)
                    when (event.eventType) {
                        "adaptive_parameter.updated" -> adaptive[old.getString("domain")] = JSONObject()
                            .put("domain", old.getString("domain")).put("difficulty_level", old.getInt("difficulty_level"))
                        "game_session.completed" -> {
                            val domain = when (old.getString("domain")) {
                                "Memory" -> "MEMORY"; "Attention" -> "ATTENTION"
                                "Daily routine" -> "ROUTINE"; "Patterns" -> "PATTERN"
                                else -> old.getString("domain")
                            }
                            val score = old.getInt("correct_answers") * 100.0 / old.getInt("question_count").coerceAtLeast(1)
                            games.put(JSONObject().put("idempotency_key", event.idempotencyKey)
                                .put("domain", domain).put("difficulty_level", old.optInt("difficulty_level", 1))
                                .put("game_mode", if (old.has("game_mode")) old.getString("game_mode") else JSONObject.NULL)
                                .put("latency_ms", if (old.has("latency_ms")) old.getLong("latency_ms") else JSONObject.NULL)
                                .put("accuracy", score).put("domain_score", score).put("hints_used", 0)
                                .put("played_at", Instant.ofEpochMilli(event.createdAtEpochMillis).toString()))
                        }
                        "reminder.completed" -> reminders.put(JSONObject().put("id", event.idempotencyKey)
                            .put("reminder_id", old.getString("reminder_id"))
                            .put("completed_at", Instant.ofEpochMilli(event.createdAtEpochMillis).toString()))
                        else -> error("Unsupported outbox event")
                    }
                }
                val response = request("/api/patient/${patient.pairingCode}/sync", JSONObject()
                    .put("game_sessions", games).put("reminder_acknowledgements", reminders)
                    .put("adaptive_parameters", JSONArray(adaptive.values.toList())))
                check(response.getString("patient_id") == patient.patientId)
                response.getJSONObject("accepted")
                // Only the exact acknowledged snapshot is removed. Retries reuse stable UUIDs.
                db.outboxDao().deleteUploaded(batch.map { it.idempotencyKey })
            }
            } finally {
                // Pull even with an empty or rejected outbox; media failures cannot block uploads.
                cacheBundle(patient.pairingCode, patient.patientId)
            }
        }
    }

    private suspend fun cacheBundle(code: String, expectedId: String) {
        val staged = mutableListOf<File>()
        var committed = false
        try {
        val bundle = request("/api/patient/$code/bundle")
        val patient = bundle.getJSONObject("patient")
        check(patient.getString("id") == expectedId)
        val reminders = bundle.getJSONArray("reminders").objects().map {
            ReminderEntity(it.getString("id"), it.getString("title"), it.getString("voice_text"),
                it.getString("category"), it.getString("time_hhmm"), it.getBoolean("is_active"),
                it.getJSONArray("days_of_week").let { days -> (0 until days.length()).joinToString(",") { n -> days.getInt(n).toString() } }, it.getString("locale"))
        }
        val configs = bundle.getJSONArray("game_configs").objects().map {
            GameConfigEntity(it.getString("id"), it.getString("domain"), it.getInt("difficulty_level"), it.getJSONObject("ai_generated_payload").toString())
        }
        val photoDir = File(context.filesDir, "family_photos").apply { mkdirs() }
        val family = bundle.getJSONArray("family_cards").objects().map { card ->
            val id = java.util.UUID.fromString(card.getString("id")).toString()
            // New file per snapshot: failed downloads never corrupt the currently displayed image.
            val photo = File.createTempFile("$id-", ".img", photoDir)
            staged.add(photo)
            val connection = URI(card.getString("image_url")).toURL().openConnection() as HttpURLConnection
            try {
                connection.connectTimeout = 15_000; connection.readTimeout = 30_000
                check(connection.responseCode in 200..299)
                connection.inputStream.use { input -> photo.outputStream().use { input.copyTo(it) } }
                check(photo.length() > 0)
                val bounds = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
                android.graphics.BitmapFactory.decodeFile(photo.absolutePath, bounds)
                check(bounds.outWidth > 0 && bounds.outHeight > 0) { "Invalid family photo" }
            } catch (e: Exception) { photo.delete(); throw e }
            finally { connection.disconnect() }
            FamilyCardEntity(id, card.getString("person_name"), card.getString("relationship"), photo.absolutePath, card.getJSONObject("distractor_options").toString())
        }
        val oldReminders = db.reminderDao().all()
        db.withTransaction {
            db.reminderDao().clear(); db.reminderDao().insertAll(reminders)
            db.patientDao().clearConfigs(); db.patientDao().configs(configs)
            db.patientDao().clearFamily(); db.patientDao().family(family)
            db.patientDao().save(PatientProfileEntity(expectedId, patient.getString("full_name"), code,
                patient.getString("preferred_language"), System.currentTimeMillis()))
        }
        committed = true
        com.sih26003.smriti.data.alarm.ReminderAlarmScheduler(context).replace(oldReminders, reminders)
        val retained = family.map { it.localImagePath }.toSet()
        photoDir.listFiles()?.filter { it.absolutePath !in retained }?.forEach { it.delete() }
        } finally {
            if (!committed) staged.forEach { it.delete() }
        }
    }

    suspend fun demo() = withContext(Dispatchers.IO) {
        mutex.withLock {
            check(db.patientDao().profile() == null)
            db.patientDao().save(PatientProfileEntity("offline-demo", "Offline Demo", "", "en", 0))
        }
    }
}

private fun JSONArray.objects(): List<JSONObject> = (0 until length()).map { getJSONObject(it) }
