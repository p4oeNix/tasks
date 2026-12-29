package org.tasks.p4.messages

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.tasks.p4.messages.MessageKind.DRIVE_LOGIN
import org.tasks.p4.messages.MessageKind.EXACT_ALARMS

class MessageLogTest {
    private val now = 1_800_000_000_000L

    @Test
    fun keepsTheTimeOfAProblemThatRemains() = assertEquals(
        mapOf(EXACT_ALARMS to MessageRecord(5), DRIVE_LOGIN to MessageRecord(now)),
        MessageLog.update(mapOf(EXACT_ALARMS to MessageRecord(5)), setOf(EXACT_ALARMS, DRIVE_LOGIN), now),
    )

    @Test
    fun aSolvedProblemThatReturnsIsNotHidden() {
        val hidden = mapOf(DRIVE_LOGIN to MessageLog.hide(MessageRecord(5), now))
        val solved = MessageLog.update(hidden, emptySet(), now)
        assertTrue(solved.isEmpty())
        assertTrue(MessageLog.isVisible(MessageLog.update(solved, setOf(DRIVE_LOGIN), now).getValue(DRIVE_LOGIN), now))
    }

    @Test
    fun aHiddenMessageReturnsAfterAWeek() {
        val hidden = MessageLog.hide(MessageRecord(5), now)
        assertFalse(MessageLog.isVisible(hidden, now + MessageLog.WEEK_MS - 1))
        assertTrue(MessageLog.isVisible(hidden, now + MessageLog.WEEK_MS))
    }

    @Test
    fun notifiesOnceAWeekUnlessHidden() {
        assertTrue(MessageLog.mustNotify(MessageRecord(5), now))
        assertFalse(MessageLog.mustNotify(MessageRecord(5, notified = now), now + 1))
        assertTrue(MessageLog.mustNotify(MessageRecord(5, notified = now), now + MessageLog.WEEK_MS))
        assertFalse(MessageLog.mustNotify(MessageLog.hide(MessageRecord(5), now), now))
    }
}
