package com.sih26003.smriti

import android.app.Application
import androidx.room.Room
import com.sih26003.smriti.data.local.AppDatabase
import com.sih26003.smriti.data.local.SmritiRepository
import kotlinx.coroutines.*

class SmritiApplication : Application() {
    lateinit var database: AppDatabase
        private set
    lateinit var patientSync: com.sih26003.smriti.data.PatientSync
        private set
    lateinit var repository: SmritiRepository
        private set

    override fun onCreate() {
        super.onCreate()
        database = Room.databaseBuilder(this, AppDatabase::class.java, "smriti-local.db")
            .addMigrations(AppDatabase.MIGRATION_1_2, AppDatabase.MIGRATION_2_3, AppDatabase.MIGRATION_3_4).build()
        patientSync = com.sih26003.smriti.data.PatientSync(this, database)
        repository = SmritiRepository(database) { com.sih26003.smriti.data.OutboxSyncWorker.enqueue(this) }
        com.sih26003.smriti.data.OutboxSyncWorker.schedule(this)
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            // Reclaim abandoned quiz snapshots left by process death, never an active session.
            java.io.File(filesDir, "quiz_photos").listFiles()?.filter {
                it.lastModified() < System.currentTimeMillis() - 24 * 60 * 60 * 1000L
            }?.forEach { it.delete() }
            val reminders = database.reminderDao().all()
            com.sih26003.smriti.data.alarm.ReminderAlarmScheduler(this@SmritiApplication).replace(reminders, reminders)
        }
    }
}
