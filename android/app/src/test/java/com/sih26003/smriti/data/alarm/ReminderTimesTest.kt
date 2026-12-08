package com.sih26003.smriti.data.alarm

import com.sih26003.smriti.data.local.ReminderEntity
import org.junit.Assert.*
import org.junit.Test
import java.time.*

class ReminderTimesTest {
    private fun row(time: String = "08:00", days: String = "1,2,3,4,5,6,7", enabled: Boolean = true) =
        ReminderEntity("reminder", "Have water", "A glass of water", "HYDRATION", time, enabled, days)
    private val zone = ZoneId.of("Asia/Kolkata")
    private fun at(value: String) = LocalDateTime.parse(value).atZone(zone)

    @Test fun beforeDueSchedulesTodayAndAfterDueSchedulesTomorrow() {
        assertEquals(at("2026-12-07T08:00"), nextReminderTime(row(), at("2026-12-07T07:30")))
        assertEquals(at("2026-12-08T08:00"), nextReminderTime(row(), at("2026-12-07T08:00")))
    }

    @Test fun weekdayMaskUsesMondayOneAndSundaySeven() {
        assertEquals(at("2026-12-13T08:00"), nextReminderTime(row(days = "7"), at("2026-12-07T09:00")))
        assertEquals(at("2026-12-14T08:00"), nextReminderTime(row(days = "1"), at("2026-12-07T09:00")))
    }

    @Test fun disabledEmptyAndInvalidSchedulesDoNotCreateAlarms() {
        val now = at("2026-12-07T07:30")
        assertNull(nextReminderTime(row(enabled = false), now))
        assertNull(nextReminderTime(row(days = ""), now))
        assertNull(nextReminderTime(row(days = "0,8"), now))
        assertNull(nextReminderTime(row(time = "25:99"), now))
    }

    @Test fun springForwardUsesLocalWallClockWithDstAdjustment() {
        val now = ZonedDateTime.of(2026, 3, 8, 1, 0, 0, 0, ZoneId.of("America/New_York"))
        val next = nextReminderTime(row(time = "02:30", days = "7"), now)!!
        assertEquals(3, next.hour)
        assertEquals(30, next.minute)
        assertTrue(next.isAfter(now))
    }

    @Test fun occurrenceKeysAreStableAndDifferentForEachReminderAndTime() {
        val first = occurrenceId("water", 1000)
        assertEquals(first, occurrenceId("water", 1000))
        assertNotEquals(first, occurrenceId("water", 2000))
        assertNotEquals(first, occurrenceId("medicine", 1000))
        assertEquals(first, java.util.UUID.fromString(first).toString())
    }
}
