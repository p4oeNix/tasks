package org.tasks.p4

import android.content.Context
import android.content.Intent
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.content.FileProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.tasks.BuildConfig
import org.tasks.R
import timber.log.Timber
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/** p4 fork: update file provider, separate from the app's own file provider. */
class P4UpdateFileProvider : FileProvider()

data class P4Update(val version: String, val url: String)

/**
 * p4 fork: self-update from the GitHub releases of the fork.
 * Builds are tagged p4-0.N and carry one APK each.
 */
object P4Updater {
    private const val RELEASES = "https://api.github.com/repos/p4oeNix/tasks/releases?per_page=10"

    private fun buildNumber(version: String): Int =
        version.substringAfter("0.", "").toIntOrNull() ?: -1

    /** Returns null if there is nothing newer or the check failed. */
    suspend fun check(): P4Update? = try {
        find()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Timber.e(e, "p4 update check failed")
        null
    }

    /** Returns null if there is nothing newer. */
    suspend fun find(): P4Update? = withContext(Dispatchers.IO) {
        val connection = URL(RELEASES).openConnection() as HttpURLConnection
        connection.connectTimeout = 10_000
        connection.readTimeout = 10_000
        connection.setRequestProperty("Accept", "application/vnd.github+json")
        val body = connection.inputStream.bufferedReader().use { it.readText() }
        val releases = JSONArray(body)
        var best: P4Update? = null
        var bestNumber = buildNumber(BuildConfig.VERSION_NAME)
        for (i in 0 until releases.length()) {
            val release = releases.getJSONObject(i)
            val tag = release.optString("tag_name")
            if (!tag.startsWith("p4-0.")) continue
            val version = tag.removePrefix("p4-")
            val number = buildNumber(version)
            if (number <= bestNumber) continue
            val assets = release.optJSONArray("assets") ?: continue
            for (j in 0 until assets.length()) {
                val asset = assets.getJSONObject(j)
                if (asset.optString("name").endsWith(".apk")) {
                    best = P4Update(version, asset.getString("browser_download_url"))
                    bestNumber = number
                    break
                }
            }
        }
        best
    }

    suspend fun download(
        context: Context,
        update: P4Update,
        onProgress: (Int) -> Unit,
    ): File = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "p4-update")
        dir.mkdirs()
        dir.listFiles()?.forEach { it.delete() }
        val file = File(dir, "to-do-p4-${update.version}.apk")
        val connection = URL(update.url).openConnection() as HttpURLConnection
        connection.connectTimeout = 15_000
        connection.readTimeout = 30_000
        connection.instanceFollowRedirects = true
        val total = connection.contentLengthLong
        connection.inputStream.use { input ->
            file.outputStream().use { output ->
                val buffer = ByteArray(64 * 1024)
                var done = 0L
                var lastPercent = -1
                while (true) {
                    val read = input.read(buffer)
                    if (read < 0) break
                    output.write(buffer, 0, read)
                    done += read
                    if (total > 0) {
                        val percent = (done * 100 / total).toInt()
                        if (percent != lastPercent) {
                            lastPercent = percent
                            onProgress(percent)
                        }
                    }
                }
            }
        }
        file
    }

    fun install(context: Context, file: File) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.p4update", file)
        val intent = Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, "application/vnd.android.package-archive")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }
}

/** Checks for a newer build when the app opens and offers to install it. */
@Composable
fun P4UpdatePrompt() {
    var update by remember { mutableStateOf<P4Update?>(null) }
    LaunchedEffect(Unit) {
        update = P4Updater.check()
    }
    update?.let { P4UpdateDialog(it) { update = null } }
}

@Composable
fun P4UpdateDialog(available: P4Update, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var progress by remember { mutableStateOf<Int?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    val downloading = progress != null
    AlertDialog(
        onDismissRequest = { if (!downloading) onDismiss() },
        title = { Text(text = stringResource(R.string.p4_update_title, "${P4App.NAME} ${available.version}")) },
        text = {
            Text(
                text = when {
                    error != null -> stringResource(R.string.p4_update_failed, error.orEmpty())
                    downloading -> stringResource(R.string.p4_update_downloading, progress ?: 0)
                    else -> stringResource(R.string.p4_update_question, P4App.LABEL)
                }
            )
        },
        confirmButton = {
            TextButton(
                enabled = !downloading,
                onClick = {
                    error = null
                    progress = 0
                    scope.launch {
                        try {
                            val file = P4Updater.download(context, available) { progress = it }
                            progress = null
                            onDismiss()
                            P4Updater.install(context, file)
                        } catch (e: Exception) {
                            Timber.e(e, "p4 update failed")
                            progress = null
                            error = e.message ?: e.toString()
                        }
                    }
                },
            ) {
                Text(text = stringResource(if (error != null) R.string.p4_drive_retry else R.string.p4_update_install))
            }
        },
        dismissButton = {
            TextButton(enabled = !downloading, onClick = onDismiss) {
                Text(text = stringResource(R.string.p4_update_later))
            }
        },
    )
}
