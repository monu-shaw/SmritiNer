package com.sih26003.smriti.data.alarm

import android.app.*
import android.content.*
import android.net.Uri
import android.os.Build
import androidx.room.withTransaction
import com.sih26003.smriti.SmritiApplication
import com.sih26003.smriti.data.local.*

class ReminderAlarmScheduler(private val context: Context) {
    private val alarms = context.getSystemService(AlarmManager::class.java)
    private val db get() = (context.applicationContext as SmritiApplication).database

    private fun pending(id: String, snooze: Boolean = false, at: Long = 0, occurrence: String = ""): PendingIntent =
        PendingIntent.getBroadcast(context, 0, Intent(context, AlarmReceiver::class.java)
            .setData(Uri.parse("smriti://alarm/${Uri.encode(id)}/${if (snooze) "snooze" else "regular"}"))
            .putExtra("id", id).putExtra("at", at).putExtra("occurrence", occurrence).putExtra("snooze", snooze),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

    fun exactAllowed(): Boolean = Build.VERSION.SDK_INT < 31 || alarms.canScheduleExactAlarms()

    private fun set(at: Long, pending: PendingIntent) {
        if (exactAllowed()) {
            try { alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending); return }
            catch (_: SecurityException) { /* Permission may be revoked between check and scheduling. */ }
        }
        alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending)
    }

    fun schedule(row: ReminderEntity) {
        val next = nextReminderTime(row)?.toInstant()?.toEpochMilli() ?: return
        set(next, pending(row.id, at = next))
    }

    fun scheduleSnooze(alert: ReminderAlertEntity) {
        set(alert.snoozeUntil.coerceAtLeast(System.currentTimeMillis() + 1000),
            pending(alert.reminderId, true, alert.snoozeUntil, alert.occurrenceId))
    }

    fun cancelSnooze(id: String) { alarms.cancel(pending(id, true)) }

    suspend fun replace(old: List<ReminderEntity>, rows: List<ReminderEntity>) {
        db.withTransaction {
        // Re-read inside the transaction so a startup/settings callback cannot restore a logged-out patient's alarms.
        val currentRows = db.reminderDao().all()
        old.forEach { row ->
            alarms.cancel(pending(row.id))
            // Cancel PendingIntents created by app versions before the new scheduler.
            val legacy = PendingIntent.getBroadcast(context, 0,
                Intent(context, com.sih26003.smriti.data.ReminderReceiver::class.java).setData(Uri.parse("smriti://reminder/${row.id}")),
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE)
            legacy?.let { alarms.cancel(it); it.cancel() }
        }
        currentRows.forEach(::schedule)
        db.reminderDao().pendingAlerts().forEach { alert ->
            if (currentRows.none { it.id == alert.reminderId && it.enabled }) {
                cancelSnooze(alert.reminderId)
                db.reminderDao().saveAlert(alert.copy(status = "CANCELLED"))
                ReminderNotifications.cancel(context, alert.reminderId)
            } else if (alert.status == "SNOOZED") scheduleSnooze(alert)
        }
        }
    }
}
