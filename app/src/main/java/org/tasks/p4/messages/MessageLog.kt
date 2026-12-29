package org.tasks.p4.messages

enum class MessageKind { NOTIFICATIONS, EXACT_ALARMS, DRIVE_LOGIN, DRIVE_COPY }

/** When a problem was found, until when it is hidden and when it was last notified, or 0. */
data class MessageRecord(
    val since: Long,
    val hiddenUntil: Long = 0,
    val notified: Long = 0,
)

/** The rules for the important messages, without any Android code. */
object MessageLog {
    const val WEEK_MS = 7L * 24 * 60 * 60 * 1000

    /** Keeps the records of the problems that remain, adds the new ones, forgets the solved ones. */
    fun update(
        records: Map<MessageKind, MessageRecord>,
        problems: Set<MessageKind>,
        now: Long,
    ): Map<MessageKind, MessageRecord> = problems.associateWith { records[it] ?: MessageRecord(since = now) }

    /** A hidden message comes back after a week if its problem is still there. */
    fun hide(record: MessageRecord, now: Long) = record.copy(hiddenUntil = now + WEEK_MS)

    fun isVisible(record: MessageRecord, now: Long) = now >= record.hiddenUntil

    /** A visible problem is notified once a week at most. */
    fun mustNotify(record: MessageRecord, now: Long) =
        isVisible(record, now) && (record.notified == 0L || now - record.notified >= WEEK_MS)
}
