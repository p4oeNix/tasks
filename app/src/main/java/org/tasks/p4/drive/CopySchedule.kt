package org.tasks.p4.drive

import java.util.Calendar
import java.util.TimeZone

/** When the automatic copies are due. */
internal object CopySchedule {
    private const val HOUR = 3
    private const val MINUTE = 10

    /** [last] is the time of the last automatic copy, or 0. An overdue copy is due [now]. */
    fun next(now: Long, last: Long, enabledAt: Long, days: Int, zone: TimeZone): Long {
        val due = Calendar.getInstance(zone)
        // A clock that was set back must not postpone the copies forever.
        due.timeInMillis = minOf(now, if (last == 0L) enabledAt else last)
        val start = due.timeInMillis
        due.set(Calendar.HOUR_OF_DAY, HOUR)
        due.set(Calendar.MINUTE, MINUTE)
        due.set(Calendar.SECOND, 0)
        due.set(Calendar.MILLISECOND, 0)
        if (last != 0L) {
            due.add(Calendar.DAY_OF_MONTH, days)
        } else if (due.timeInMillis <= start) {
            due.add(Calendar.DAY_OF_MONTH, 1)
        }
        return maxOf(now, due.timeInMillis)
    }
}
