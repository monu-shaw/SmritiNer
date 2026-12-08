package com.sih26003.smriti.data.alarm

import com.sih26003.smriti.data.local.ReminderEntity
import java.time.*

fun nextReminderTime(reminder: ReminderEntity, now: ZonedDateTime = ZonedDateTime.now()): ZonedDateTime? {
    if (!reminder.enabled) return null
    val time = runCatching { LocalTime.parse(reminder.dueLabel) }.getOrNull() ?: return null
    val days = reminder.daysOfWeek.split(',').mapNotNull { it.toIntOrNull() }.filter { it in 1..7 }.toSet()
    return (0..7).asSequence().map { now.toLocalDate().plusDays(it.toLong()).atTime(time).atZone(now.zone) }
        .firstOrNull { it.isAfter(now) && it.dayOfWeek.value in days }
}

fun occurrenceId(reminderId: String, at: Long): String = java.util.UUID.nameUUIDFromBytes("$reminderId:$at".toByteArray(Charsets.UTF_8)).toString()
