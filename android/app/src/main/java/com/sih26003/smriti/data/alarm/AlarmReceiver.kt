package com.sih26003.smriti.data.alarm

import android.content.*
import androidx.room.withTransaction
import com.sih26003.smriti.SmritiApplication
import com.sih26003.smriti.data.local.ReminderAlertEntity
import kotlinx.coroutines.*
import java.time.*

open class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getStringExtra("id") ?: return
        val pending = goAsync()
        val wake = context.getSystemService(android.os.PowerManager::class.java)
            .newWakeLock(android.os.PowerManager.PARTIAL_WAKE_LOCK, "smriti:alarm-delivery").apply { acquire(10_000L) }
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val db = (context.applicationContext as SmritiApplication).database
                val row = db.reminderDao().find(id)?.takeIf { it.enabled } ?: return@launch
                val at = intent.getLongExtra("at", System.currentTimeMillis())
                db.withTransaction {
                    if (db.reminderDao().find(id)?.enabled != true) return@withTransaction null
                    val previous = db.reminderDao().alert(id)
                    if (intent.getBooleanExtra("snooze", false)) {
                        if (previous?.status != "SNOOZED" || previous.occurrenceId != intent.getStringExtra("occurrence") || previous.snoozeUntil != at) return@withTransaction null
                        previous.copy(status = "RINGING", snoozeUntil = 0)
                    } else {
                        val candidate = Instant.ofEpochMilli(at).atZone(ZoneId.systemDefault())
                        // Ignore obsolete deliveries if a caregiver changed the schedule.
                        if (nextReminderTime(row, candidate.minusNanos(1))?.toInstant()?.toEpochMilli() != at) return@withTransaction null
                        val occurrence = occurrenceId(id, at)
                        if (previous?.occurrenceId == occurrence) return@withTransaction null
                        ReminderAlertEntity(id, occurrence, at)
                    }?.also {
                        db.reminderDao().saveAlert(it)
                        ReminderNotifications.show(context, row, it)
                    }.also { ReminderAlarmScheduler(context).schedule(row) }
                }
                // Re-arm the next recurring occurrence without waiting for network or acknowledgement.
            } catch (e: Exception) {
                android.util.Log.e("SmritiAlarm", "Alarm delivery failed: ${e.javaClass.simpleName}")
            } finally { if (wake.isHeld) wake.release(); pending.finish() }
        }
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action !in setOf(Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED,
                Intent.ACTION_TIME_CHANGED, Intent.ACTION_TIMEZONE_CHANGED, android.app.AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED)) return
        val pending = goAsync()
        val wake = context.getSystemService(android.os.PowerManager::class.java)
            .newWakeLock(android.os.PowerManager.PARTIAL_WAKE_LOCK, "smriti:alarm-restore").apply { acquire(10_000L) }
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val db = (context.applicationContext as SmritiApplication).database
                db.withTransaction {
                val rows = db.reminderDao().all()
                ReminderAlarmScheduler(context).replace(rows, rows)
                // Retain unresolved alerts across process death/reboot, as well as snoozes.
                db.reminderDao().pendingAlerts().filter { it.status == "RINGING" }.forEach { alert ->
                    rows.firstOrNull { it.id == alert.reminderId && it.enabled }?.let { ReminderNotifications.show(context, it, alert) }
                }
                }
            } catch (e: Exception) {
                android.util.Log.e("SmritiAlarm", "Alarm restore failed: ${e.javaClass.simpleName}")
            } finally { if (wake.isHeld) wake.release(); pending.finish() }
        }
    }
}
