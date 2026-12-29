package org.tasks.p4.messages

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.edit
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequest
import androidx.work.WorkManager
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import org.tasks.R
import org.tasks.extensions.Context.canScheduleExactAlarms
import org.tasks.injection.ApplicationScope
import org.tasks.notifications.NotificationManager.Companion.NOTIFICATION_CHANNEL_DEFAULT
import org.tasks.p4.drive.DriveCopies
import org.tasks.p4.drive.DriveProblem
import org.tasks.preferences.MainPreferences
import org.tasks.scheduling.NotificationSchedulerWork
import org.tasks.time.DateTimeUtils2.currentTimeMillis
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/**
 * p4 fork: the messages behind the bell of the task list. They tell that the app lost an access it
 * needs, and disappear by themselves when the access is back.
 */
@Singleton
class ImportantMessages @Inject constructor(
    @ApplicationContext private val context: Context,
    private val driveCopies: DriveCopies,
    @ApplicationScope scope: CoroutineScope,
) {
    data class Message(val kind: MessageKind, val time: Long, val title: String, val text: String, val button: String)

    private val prefs = context.getSharedPreferences("p4_messages", Context.MODE_PRIVATE)
    private val _messages = MutableStateFlow<List<Message>>(emptyList())
    val messages: StateFlow<List<Message>> = _messages

    /** Whether some problems remain that the user chose to hide. */
    private val _hidden = MutableStateFlow(false)
    val hidden: StateFlow<Boolean> = _hidden

    init {
        refresh()
        scope.launch {
            driveCopies.state.collect { if (it.percent == null) refresh() }
        }
    }

    /** Android does not tell when a permission is taken away, so this is called whenever it may matter. */
    @Synchronized
    fun refresh() {
        val now = currentTimeMillis()
        val old = read()
        val records = MessageLog.update(old, problems(), now)
        if (records != old) write(records)
        val solved = old.keys - records.keys
        if (MessageKind.EXACT_ALARMS in solved) {
            NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID)
        }
        if (MessageKind.EXACT_ALARMS in solved || MessageKind.NOTIFICATIONS in solved) {
            // The reminders were not planned without the permission.
            NotificationSchedulerWork.enqueueWork(context)
        }
        _hidden.value = records.values.any { !MessageLog.isVisible(it, now) }
        _messages.value = records
            .filterValues { MessageLog.isVisible(it, now) }
            .map { (kind, record) -> message(kind, record) }
            .sortedBy { it.kind }
    }

    @Synchronized
    fun hide(kind: MessageKind) {
        val records = read()
        val record = records[kind] ?: return
        write(records + (kind to MessageLog.hide(record, currentTimeMillis())))
        refresh()
    }

    /** The failed copies have their own notification, and without the permission none can be shown. */
    @Synchronized
    fun notifyIfNeeded() {
        refresh()
        val now = currentTimeMillis()
        val records = read()
        val record = records[MessageKind.EXACT_ALARMS] ?: return
        if (MessageKind.NOTIFICATIONS in records || !MessageLog.mustNotify(record, now)) return
        write(records + (MessageKind.EXACT_ALARMS to record.copy(notified = now)))
        post(message(MessageKind.EXACT_ALARMS, record))
    }

    fun scheduleChecks() {
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            WORK,
            ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequest.Builder(AccessCheckWorker::class.java, 1, TimeUnit.DAYS)
                .setInitialDelay(1, TimeUnit.DAYS)
                .build(),
        )
    }

    private fun problems(): Set<MessageKind> = buildSet {
        if (!canShowReminders()) add(MessageKind.NOTIFICATIONS)
        if (!context.canScheduleExactAlarms()) add(MessageKind.EXACT_ALARMS)
        val drive = driveCopies.state.value
        when {
            drive.account == null -> {}
            drive.problem == DriveProblem.LOGIN -> add(MessageKind.DRIVE_LOGIN)
            // Without a connection the copy is attempted again: only a long failure matters.
            drive.problem != null && drive.problem != DriveProblem.NETWORK -> add(MessageKind.DRIVE_COPY)
            driveCopies.isStale() -> add(MessageKind.DRIVE_COPY)
        }
    }

    private fun canShowReminders(): Boolean =
        NotificationManagerCompat.from(context).areNotificationsEnabled() &&
            context.getSystemService(NotificationManager::class.java)
                .getNotificationChannel(NOTIFICATION_CHANNEL_DEFAULT)
                ?.importance != NotificationManager.IMPORTANCE_NONE

    private fun message(kind: MessageKind, record: MessageRecord): Message {
        val drive = driveCopies.state.value
        val driveTime = drive.failedAt.takeIf { it > 0 } ?: record.since
        fun text(id: Int) = context.getString(id)
        return when (kind) {
            MessageKind.NOTIFICATIONS -> Message(
                kind, record.since,
                text(R.string.p4_messages_notifications),
                text(R.string.p4_messages_notifications_text),
                text(R.string.p4_messages_allow),
            )
            MessageKind.EXACT_ALARMS -> Message(
                kind, record.since,
                text(R.string.p4_messages_alarms),
                text(R.string.p4_messages_alarms_text),
                text(R.string.p4_messages_allow),
            )
            MessageKind.DRIVE_LOGIN -> Message(
                kind, driveTime,
                text(R.string.p4_messages_drive_login),
                text(R.string.p4_messages_drive_login_text) + "\n" + driveCopies.lastCopy(drive.last),
                text(R.string.p4_drive_sign_in),
            )
            MessageKind.DRIVE_COPY -> Message(
                kind, driveTime,
                text(R.string.p4_drive_failed),
                text(DriveCopies.message(drive.problem ?: DriveProblem.NETWORK)) + "\n" + driveCopies.lastCopy(drive.last),
                text(R.string.p4_drive_retry),
            )
        }
    }

    private fun post(message: Message) {
        val notificationManager = context.getSystemService(NotificationManager::class.java)
        notificationManager.createNotificationChannel(
            NotificationChannel(CHANNEL, context.getString(R.string.p4_messages_title), NotificationManager.IMPORTANCE_DEFAULT)
        )
        val open = PendingIntent.getActivity(
            context,
            NOTIFICATION_ID,
            openIntent(context).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        notificationManager.notify(
            NOTIFICATION_ID,
            NotificationCompat.Builder(context, CHANNEL)
                .setSmallIcon(R.drawable.ic_outline_notifications_24px)
                .setContentTitle(message.title)
                .setContentText(message.text)
                .setStyle(NotificationCompat.BigTextStyle().bigText(message.text))
                .setContentIntent(open)
                .addAction(0, message.button, open)
                .setAutoCancel(true)
                .build(),
        )
    }

    private fun read(): Map<MessageKind, MessageRecord> = MessageKind.entries
        .filter { prefs.contains(SINCE + it.name) }
        .associateWith {
            MessageRecord(
                since = prefs.getLong(SINCE + it.name, 0),
                hiddenUntil = prefs.getLong(HIDDEN + it.name, 0),
                notified = prefs.getLong(NOTIFIED + it.name, 0),
            )
        }

    private fun write(records: Map<MessageKind, MessageRecord>) = prefs.edit {
        clear()
        records.forEach { (kind, record) ->
            putLong(SINCE + kind.name, record.since)
            putLong(HIDDEN + kind.name, record.hiddenUntil)
            putLong(NOTIFIED + kind.name, record.notified)
        }
    }

    companion object {
        /** Opens the messages in [MainPreferences]. */
        const val EXTRA_MESSAGES = "p4_messages"

        fun openIntent(context: Context): Intent =
            Intent(context, MainPreferences::class.java).putExtra(EXTRA_MESSAGES, true)

        private const val WORK = "p4_access_check"
        private const val CHANNEL = "p4_messages"
        private const val NOTIFICATION_ID = 0x70340002
        private const val SINCE = "since_"
        private const val HIDDEN = "hidden_"
        private const val NOTIFIED = "notified_"
    }
}
