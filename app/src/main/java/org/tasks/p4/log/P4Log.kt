package org.tasks.p4.log

import android.content.Context
import android.content.SharedPreferences
import android.os.Build
import android.util.Log
import androidx.annotation.StringRes
import androidx.core.content.edit
import org.tasks.BuildConfig
import org.tasks.R
import org.tasks.p4.P4App
import timber.log.Timber
import java.io.File
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.concurrent.Callable
import java.util.concurrent.Executors
import java.util.concurrent.ScheduledFuture
import java.util.concurrent.TimeUnit

enum class LogLevel(@StringRes val title: Int, val priority: Int) {
    OFF(R.string.p4_log_off, Int.MAX_VALUE),
    ERRORS(R.string.p4_log_errors, Log.ERROR),
    WARNINGS(R.string.p4_log_warnings, Log.WARN),
    EVENTS(R.string.p4_log_events, Log.INFO),
    ALL(R.string.p4_log_all, Log.VERBOSE),
}

/**
 * p4 fork: the log that the user can save to a file. It stays on the phone: the app never sends it.
 */
object P4Log : Timber.DebugTree() {
    class Size(val lines: Int, val bytes: Long)

    private const val LEVEL = "level"
    private const val WRITE_DELAY_MS = 1500L
    private val TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'").withZone(ZoneOffset.UTC)

    private val executor = Executors.newSingleThreadScheduledExecutor { Thread(it, "p4-log") }
    private val buffer = LogBuffer()
    private var file: File? = null
    private var prefs: SharedPreferences? = null
    private var pending: ScheduledFuture<*>? = null

    @Volatile
    var level = LogLevel.ALL
        private set

    fun start(context: Context) {
        val prefs = context.getSharedPreferences("p4_log", Context.MODE_PRIVATE)
        this.prefs = prefs
        level = LogLevel.entries.find { it.name == prefs.getString(LEVEL, null) } ?: LogLevel.ALL
        executor.execute {
            // The log of Tasks.org, which kept the names of the lists and the settings.
            File(context.cacheDir, "logs").deleteRecursively()
            File(context.cacheDir, "logs.zip").delete()
            val file = File(context.filesDir, "p4_log.txt")
            this.file = file
            try {
                if (file.exists()) buffer.load(file.readLines())
            } catch (e: Exception) {
                Log.e("P4Log", "Unable to read the log", e)
            }
        }
        Timber.plant(this)
        Timber.tag("App").i(
            "started: ${P4App.LABEL} (build ${BuildConfig.VERSION_CODE}), Android ${Build.VERSION.RELEASE}, " +
                    "${Build.MANUFACTURER} ${Build.MODEL}, log level $level"
        )
    }

    fun setLevel(level: LogLevel) {
        this.level = level
        prefs?.edit { putString(LEVEL, level.name) }
    }

    override fun isLoggable(tag: String?, priority: Int) = priority >= level.priority

    override fun log(priority: Int, tag: String?, message: String, t: Throwable?) {
        val now = Instant.now()
        val name = when (priority) {
            Log.ERROR, Log.ASSERT -> "ERROR"
            Log.WARN -> "WARN "
            Log.INFO -> "INFO "
            else -> "DEBUG"
        }
        val text = "$name [${tag.orEmpty()}] ${LogScrub.line(message, t)}"
        executor.execute {
            buffer.add(TIME.format(now), text)
            if (pending == null) {
                pending = executor.schedule(Runnable { write() }, WRITE_DELAY_MS, TimeUnit.MILLISECONDS)
            }
        }
    }

    /** Waits until everything is stored: the app is about to leave the screen or to crash. */
    fun flush() {
        try {
            executor.submit(Runnable { write() }).get(1, TimeUnit.SECONDS)
        } catch (e: Exception) {
            Log.e("P4Log", "Unable to store the log", e)
        }
    }

    fun size(): Size = executor.submit(Callable { Size(buffer.size, buffer.bytes) }).get()

    fun clear() {
        executor.submit(Runnable {
            buffer.clear()
            write()
        }).get()
    }

    /** The content of the file that the user saves. */
    fun text(): String = executor.submit(Callable {
        val lines = buffer.all()
        val header = "${P4App.LABEL} (build ${BuildConfig.VERSION_CODE}) log, ${lines.size} lines. Kept on this device only."
        (listOf(header) + lines).joinToString("\n", postfix = "\n")
    }).get()

    private fun write() {
        pending?.cancel(false)
        pending = null
        val file = file ?: return
        try {
            val copy = File(file.path + ".tmp")
            copy.bufferedWriter().use { out -> buffer.all().forEach { out.appendLine(it) } }
            copy.renameTo(file)
        } catch (e: Exception) {
            Log.e("P4Log", "Unable to store the log", e)
        }
    }
}
