package org.tasks.p4.drive

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.TimeZone

class CopyScheduleTest {
    private val zone = "America/Argentina/Buenos_Aires"

    private fun time(text: String) = LocalDateTime.parse(text).atZone(ZoneId.of(zone)).toInstant().toEpochMilli()

    private fun check(expected: String, now: String, last: String?, enabled: String, days: Int) = assertEquals(
        time(expected),
        CopySchedule.next(time(now), last?.let(::time) ?: 0, time(enabled), days, TimeZone.getTimeZone(zone)),
    )

    @Test
    fun firstCopyIsNextNight() =
        check("2026-12-30T03:10", "2026-12-29T10:00", null, "2026-12-29T10:00", 1)

    @Test
    fun firstCopyIsTheSameNight() =
        check("2026-12-29T03:10", "2026-12-29T01:00", null, "2026-12-29T01:00", 3)

    @Test
    fun missedFirstCopyIsDueNow() =
        check("2026-12-30T12:00", "2026-12-30T12:00", null, "2026-12-29T10:00", 1)

    @Test
    fun everyDay() =
        check("2026-12-31T03:10", "2026-12-30T14:01", "2026-12-30T14:00", "2026-12-29T10:00", 1)

    @Test
    fun everyWeek() =
        check("2027-01-06T03:10", "2026-12-30T03:12", "2026-12-30T03:11", "2026-12-29T10:00", 7)

    @Test
    fun clockSetBack() =
        check("2026-12-21T03:10", "2026-12-20T10:00", "2026-12-30T03:11", "2026-12-29T10:00", 1)
}
