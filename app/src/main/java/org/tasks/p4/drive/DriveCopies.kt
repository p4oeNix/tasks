package org.tasks.p4.drive

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.text.format.DateFormat
import android.text.format.Formatter
import androidx.annotation.StringRes
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequest
import androidx.work.WorkManager
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.tasks.R
import org.tasks.backup.TasksJsonImporter
import org.tasks.preferences.MainPreferences
import org.tasks.p4.P4App
import org.tasks.time.DateTimeUtils2.currentTimeMillis
import timber.log.Timber
import java.io.File
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/**
 * p4 fork: saves the tasks and settings to the user's Google Drive, on demand and automatically.
 *
 * Its own settings are in a separate file, which is not part of the copies: they say what this
 * phone does.
 */
@Singleton
class DriveCopies @Inject constructor(
    @ApplicationContext private val context: Context,
    private val archive: CopyArchive,
) {
    data class State(
        val account: String?,
        val automatic: Boolean,
        val days: Int,
        val report: Boolean,
        val last: Long,
        /** Number of copies on Google Drive when it was last read, or -1. */
        val count: Int,
        val problem: DriveProblem?,
        /** When the last copy failed, or 0 if it was successful. */
        val failedAt: Long,
        /** Share of the file that was sent, or null if no copy is being made. */
        val percent: Int? = null,
    )

    private val prefs = context.getSharedPreferences("p4_drive", Context.MODE_PRIVATE)
    private val mutex = Mutex()
    private val _state = MutableStateFlow(read())
    val state: StateFlow<State> = _state

    private fun read(percent: Int? = null) = State(
        account = prefs.getString(ACCOUNT, null),
        automatic = prefs.getBoolean(AUTO, true),
        days = prefs.getInt(DAYS, 1),
        report = prefs.getBoolean(REPORT, true),
        last = prefs.getLong(LAST, 0),
        count = prefs.getInt(COUNT, -1),
        problem = prefs.getString(PROBLEM, null)?.let { name -> DriveProblem.entries.find { it.name == name } },
        failedAt = prefs.getLong(FAILED_AT, 0),
        percent = percent,
    )

    private fun refresh() = _state.update { read(it.percent) }

    /** The automatic copies are on until the user turns them off. */
    fun connect(account: String) {
        val changed = account != prefs.getString(ACCOUNT, null)
        prefs.edit {
            putString(ACCOUNT, account)
            remove(PROBLEM)
            remove(FAILED_AT)
            if (changed) {
                // Nothing has been saved to this account yet.
                remove(LAST)
                remove(LAST_AUTO)
                remove(COUNT)
                putLong(AUTO_SINCE, currentTimeMillis())
            }
        }
        NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID)
        refresh()
        schedule()
    }

    /** Forgets the account. The copies stay on Google Drive. */
    fun disconnect() {
        prefs.edit {
            listOf(ACCOUNT, PROBLEM, FAILED_AT, LAST, LAST_AUTO, COUNT).forEach { remove(it) }
        }
        refresh()
        schedule()
    }

    fun setAutomatic(automatic: Boolean) {
        prefs.edit {
            putBoolean(AUTO, automatic)
            putLong(AUTO_SINCE, currentTimeMillis())
        }
        refresh()
        schedule()
    }

    fun setDays(days: Int) {
        prefs.edit { putInt(DAYS, days) }
        refresh()
        schedule()
    }

    fun setReport(report: Boolean) {
        prefs.edit { putBoolean(REPORT, report) }
        refresh()
    }

    /** Returns null if the copy is on Google Drive and identical to the local one. */
    suspend fun copyNow(): DriveProblem? = copy(automatic = false)

    /** Returns whether the copy must be attempted again soon. */
    suspend fun runAutomatic(): Boolean {
        val state = read()
        if (state.account == null || !state.automatic) return false
        return when (copy(automatic = true)) {
            DriveProblem.NETWORK -> {
                warnIfStale()
                true
            }
            DriveProblem.DAMAGED -> true
            else -> false
        }
    }

    private suspend fun copy(automatic: Boolean): DriveProblem? = mutex.withLock {
        withContext(Dispatchers.IO) {
            val account = prefs.getString(ACCOUNT, null) ?: return@withContext DriveProblem.LOGIN
            val time = currentTimeMillis()
            _state.update { read(percent = 0) }
            var file: File? = null
            try {
                file = File.createTempFile("drive_copy_", ".zip", context.cacheDir)
                val content = archive.write(file)
                val drive = DriveClient(context, account)
                val name = P4App.FILE_PREFIX + "_backup_" + SimpleDateFormat("yyyy-MM-dd_HH-mm-ss", Locale.US).format(Date(time)) + ".zip"
                online {
                    drive.upload(file, name, automatic, time) { percent -> _state.update { it.copy(percent = percent) } }
                }
                prefs.edit {
                    putLong(LAST, time)
                    if (automatic) putLong(LAST_AUTO, time)
                    remove(PROBLEM)
                    remove(FAILED_AT)
                    remove(STALE_WARNING)
                }
                if (!automatic || prefs.getBoolean(REPORT, true)) {
                    notifySuccess(content, file.length())
                } else {
                    // An older problem is solved.
                    NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID)
                }
                removeOldCopies(drive)
                null
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val problem = problem(e)
                prefs.edit {
                    putString(PROBLEM, problem.name)
                    putLong(FAILED_AT, currentTimeMillis())
                }
                // Without a connection the automatic copy is simply attempted again.
                if (!automatic || problem != DriveProblem.NETWORK) notifyProblem(problem)
                problem
            } finally {
                file?.delete()
                _state.value = read()
            }
        }
    }

    private fun removeOldCopies(drive: DriveClient) {
        try {
            val copies = drive.list()
            val old = copies.filter { it.automatic }.drop(KEPT_AUTOMATIC_COPIES)
            old.forEach { drive.trash(it) }
            prefs.edit { putInt(COUNT, copies.size - old.size) }
        } catch (e: Exception) {
            // The new copy is safe. The old ones are removed next time.
            Timber.e(e, "Unable to remove the old copies")
        }
    }

    /** Throws [DriveException] or [IOException]. */
    suspend fun list(): List<RemoteCopy> = withContext(Dispatchers.IO) {
        online { client().list() }
            .also { prefs.edit { putInt(COUNT, it.size) } }
            .also { refresh() }
    }

    suspend fun restore(copy: RemoteCopy): TasksJsonImporter.ImportResult = mutex.withLock {
        withContext(Dispatchers.IO) {
            val file = File.createTempFile("drive_restore_", ".zip", context.cacheDir)
            try {
                online { client().download(copy, file) }
                archive.restore(file)
            } finally {
                file.delete()
            }
        }
    }

    private fun client() =
        DriveClient(context, prefs.getString(ACCOUNT, null) ?: throw DriveException(DriveProblem.LOGIN, "No account"))

    private inline fun <T> online(block: () -> T): T = try {
        block()
    } catch (e: DriveException) {
        throw e
    } catch (e: IOException) {
        throw DriveException(DriveProblem.NETWORK, e.toString())
    }

    fun problem(e: Exception): DriveProblem {
        Timber.e(e, "Google Drive copy failed")
        return (e as? DriveException)?.problem ?: DriveProblem.OTHER
    }

    /** Plans the next automatic copy, or cancels it if it is not wanted anymore. */
    fun schedule(policy: ExistingWorkPolicy = ExistingWorkPolicy.REPLACE) {
        val state = read()
        val workManager = WorkManager.getInstance(context)
        if (state.account == null || !state.automatic) {
            workManager.cancelUniqueWork(WORK)
            return
        }
        val now = currentTimeMillis()
        var next = CopySchedule.next(
            now, prefs.getLong(LAST_AUTO, 0), prefs.getLong(AUTO_SINCE, now), state.days, TimeZone.getDefault(),
        )
        if (state.problem != null && state.problem != DriveProblem.NETWORK) {
            // Only the user can solve it: remind it once a day at most.
            next = maxOf(next, now + DAY_MS)
        }
        workManager.enqueueUniqueWork(
            WORK,
            policy,
            OneTimeWorkRequest.Builder(DriveCopyWorker::class.java)
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .setInitialDelay(next - now, TimeUnit.MILLISECONDS)
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 15, TimeUnit.MINUTES)
                .build(),
        )
    }

    /** Repairs the schedule if it was lost, and warns if there has been no copy for too long. */
    fun onAppOpened() {
        val state = _state.value
        if (state.account == null || !state.automatic || state.percent != null) return
        schedule(ExistingWorkPolicy.KEEP)
        warnIfStale()
    }

    /** Whether the automatic copies have been failing for days. */
    fun isStale(): Boolean {
        val now = currentTimeMillis()
        val state = read()
        val last = maxOf(prefs.getLong(LAST_AUTO, 0), prefs.getLong(AUTO_SINCE, now))
        return state.account != null && state.automatic && now - last > (state.days + 2) * DAY_MS
    }

    private fun warnIfStale() {
        val now = currentTimeMillis()
        val state = read()
        if (isStale() && now - prefs.getLong(STALE_WARNING, 0) > DAY_MS) {
            prefs.edit { putLong(STALE_WARNING, now) }
            notifyProblem(state.problem ?: DriveProblem.NETWORK)
        }
    }

    fun formatTime(time: Long): String = Date(time).let {
        "${DateFormat.getMediumDateFormat(context).format(it)}, ${DateFormat.getTimeFormat(context).format(it)}"
    }

    fun lastCopy(last: Long): String =
        if (last == 0L) context.getString(R.string.p4_drive_never)
        else context.getString(R.string.p4_drive_last, formatTime(last))

    private fun notifySuccess(content: CopyArchive.Content, size: Long) {
        val resources = context.resources
        var text = P4App.LABEL + ". " + resources.getQuantityString(
            R.plurals.p4_drive_success_text, content.tasks, content.tasks, Formatter.formatShortFileSize(context, size),
        )
        if (content.missingFiles > 0) {
            text += "\n" + resources.getQuantityString(
                R.plurals.p4_drive_missing_files, content.missingFiles, content.missingFiles,
            )
        }
        post(CHANNEL_REPORT, R.string.p4_drive_success, text, ACTION_NONE, 0)
    }

    private fun notifyProblem(problem: DriveProblem) {
        val text = context.getString(message(problem)) + "\n" + lastCopy(prefs.getLong(LAST, 0))
        if (problem == DriveProblem.LOGIN) {
            post(CHANNEL_PROBLEM, R.string.p4_drive_failed, text, ACTION_CONNECT, R.string.p4_drive_sign_in)
        } else {
            post(CHANNEL_PROBLEM, R.string.p4_drive_failed, text, ACTION_COPY, R.string.p4_drive_retry)
        }
    }

    private fun post(channel: String, @StringRes title: Int, text: String, action: String, @StringRes actionTitle: Int) {
        context.getSystemService(NotificationManager::class.java).createNotificationChannels(
            listOf(
                NotificationChannel(
                    CHANNEL_REPORT, context.getString(R.string.p4_drive_channel_report), NotificationManager.IMPORTANCE_LOW,
                ).apply { setShowBadge(false) },
                NotificationChannel(
                    CHANNEL_PROBLEM, context.getString(R.string.p4_drive_channel_problem), NotificationManager.IMPORTANCE_DEFAULT,
                ),
            )
        )
        if (android.os.Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        val builder = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.p4_ic_drive)
            .setContentTitle(context.getString(title))
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(openSettings(ACTION_NONE))
            .setAutoCancel(true)
        if (actionTitle != 0) {
            builder.addAction(0, context.getString(actionTitle), openSettings(action))
        }
        NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, builder.build())
    }

    private fun openSettings(action: String): PendingIntent = PendingIntent.getActivity(
        context,
        action.hashCode(),
        Intent(context, MainPreferences::class.java)
            .putExtra(EXTRA_ACTION, action)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    companion object {
        /** Opens the screen of the copies in [MainPreferences], with one of the actions below. */
        const val EXTRA_ACTION = "p4_drive_action"
        const val ACTION_NONE = "none"
        const val ACTION_COPY = "copy"
        const val ACTION_CONNECT = "connect"

        /** Number of automatic copies kept on Google Drive. Those made by hand are never removed. */
        private const val KEPT_AUTOMATIC_COPIES = 30
        private const val WORK = "p4_drive_copy"
        private const val NOTIFICATION_ID = 0x70340001
        private const val CHANNEL_REPORT = "p4_drive_report"
        private const val CHANNEL_PROBLEM = "p4_drive_problem"
        private const val DAY_MS = 24L * 60 * 60 * 1000

        private const val ACCOUNT = "account"
        private const val AUTO = "auto"
        private const val AUTO_SINCE = "auto_since"
        private const val DAYS = "days"
        private const val REPORT = "report"
        private const val LAST = "last"
        private const val LAST_AUTO = "last_auto"
        private const val COUNT = "count"
        private const val PROBLEM = "problem"
        private const val FAILED_AT = "failed_at"
        private const val STALE_WARNING = "stale_warning"

        @StringRes
        fun message(problem: DriveProblem): Int = when (problem) {
            DriveProblem.NETWORK -> R.string.p4_drive_error_network
            DriveProblem.LOGIN -> R.string.p4_drive_error_login
            DriveProblem.NOT_REGISTERED -> R.string.p4_drive_error_not_registered
            DriveProblem.NO_SPACE -> R.string.p4_drive_error_space
            DriveProblem.DAMAGED -> R.string.p4_drive_error_damaged
            DriveProblem.OTHER -> R.string.p4_drive_error_other
        }
    }
}
