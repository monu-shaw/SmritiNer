package com.sih26003.smriti.data.alarm

import android.content.Context
import androidx.room.withTransaction
import com.sih26003.smriti.SmritiApplication

class ReminderAlarmActions(private val context: Context) {
    private val app = context.applicationContext as SmritiApplication

    suspend fun done(id: String, occurrence: String) {
        val changed = app.database.withTransaction {
            val dao = app.database.reminderDao()
            val alert = dao.alert(id) ?: return@withTransaction false
            if (alert.occurrenceId != occurrence || alert.status != "RINGING") return@withTransaction false
            val row = dao.find(id)?.takeIf { it.enabled } ?: return@withTransaction false
            app.repository.completeReminder(row, occurrence)
            dao.saveAlert(alert.copy(status = "DONE", snoozeUntil = 0))
            true
        }
        if (changed) {
            ReminderAlarmScheduler(context).cancelSnooze(id)
            ReminderNotifications.cancel(context, id)
        }
    }

    suspend fun snooze(id: String, occurrence: String) {
        val saved = app.database.withTransaction {
            val dao = app.database.reminderDao()
            val alert = dao.alert(id) ?: return@withTransaction null
            if (alert.occurrenceId != occurrence || alert.status != "RINGING" || dao.find(id)?.enabled != true) return@withTransaction null
            alert.copy(status = "SNOOZED", snoozeUntil = System.currentTimeMillis() + 10 * 60_000L).also { dao.saveAlert(it) }
        }
        if (saved != null) {
            ReminderAlarmScheduler(context).scheduleSnooze(saved)
            ReminderNotifications.cancel(context, id)
        }
    }
}
