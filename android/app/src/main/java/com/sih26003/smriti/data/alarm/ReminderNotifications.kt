package com.sih26003.smriti.data.alarm

import android.Manifest
import android.app.*
import android.content.*
import android.content.pm.PackageManager
import android.media.*
import android.net.Uri
import android.os.Build
import com.sih26003.smriti.data.local.*
import com.sih26003.smriti.ui.reminders.ReminderAlarmActivity

object ReminderNotifications {
    const val CHANNEL = "patient-alarms-v2"
    fun fullScreenAllowed(context: Context): Boolean = Build.VERSION.SDK_INT < 34 || context.getSystemService(NotificationManager::class.java).canUseFullScreenIntent()

    fun createChannel(context: Context) {
        val channel = NotificationChannel(CHANNEL, "Patient reminder alarms", NotificationManager.IMPORTANCE_HIGH).apply {
            description = "Offline medicine, hydration, daily activity and appointment alarms"
            setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM), AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build())
            enableVibration(true)
            lockscreenVisibility = Notification.VISIBILITY_PRIVATE
        }
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    fun show(context: Context, row: ReminderEntity, alert: ReminderAlertEntity, fullScreen: Boolean = true) {
        createChannel(context)
        if (Build.VERSION.SDK_INT >= 33 && context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
        val open = PendingIntent.getActivity(context, 0,
            Intent(context, ReminderAlarmActivity::class.java).setData(Uri.parse("smriti://alert/${Uri.encode(row.id)}/${alert.occurrenceId}"))
                .putExtra("id", row.id).putExtra("occurrence", alert.occurrenceId)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val builder = androidx.core.app.NotificationCompat.Builder(context, CHANNEL).setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(row.title).setContentText(row.detail.ifBlank { row.title })
            .setCategory(androidx.core.app.NotificationCompat.CATEGORY_ALARM).setVisibility(androidx.core.app.NotificationCompat.VISIBILITY_PRIVATE)
            .setContentIntent(open).setOngoing(true).setAutoCancel(false).setOnlyAlertOnce(true).setTimeoutAfter(5 * 60_000L)
        if (!fullScreen) builder.setSilent(true)
        if (fullScreen && fullScreenAllowed(context)) builder.setFullScreenIntent(open, true)
        val notification = builder.build()
        if (fullScreen) notification.flags = notification.flags or Notification.FLAG_INSISTENT
        try { context.getSystemService(NotificationManager::class.java).notify(row.id, 0, notification) }
        catch (_: SecurityException) { /* Keep the pending alert in Room until notifications are enabled. */ }
    }

    fun cancel(context: Context, id: String) { context.getSystemService(NotificationManager::class.java).cancel(id, 0) }
}
