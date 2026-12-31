package org.tasks.p4.backup

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.tasks.R
import org.tasks.backup.TasksJsonExporter
import org.tasks.data.dao.TaskDao
import org.tasks.extensions.Context.toast
import org.tasks.files.FileHelper
import timber.log.Timber
import javax.inject.Inject

/** p4 fork: a backup file that the user saves and restores through the windows of Android. */
@HiltViewModel
class SettingsCopyViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val exporter: TasksJsonExporter,
    private val taskDao: TaskDao,
) : ViewModel() {

    class Chosen(val uri: Uri, val name: String, val contents: BackupContents)

    var tasks by mutableStateOf(true)
    var settings by mutableStateOf(true)
    var taskCount by mutableStateOf(0)
        private set
    var working by mutableStateOf(false)
        private set

    /** The file that waits for the answer of the user. */
    var chosen by mutableStateOf<Chosen?>(null)

    fun prepareExport() {
        tasks = true
        settings = true
        viewModelScope.launch { taskCount = taskDao.getAllTaskIds().size }
    }

    fun export(uri: Uri) = work(R.string.p4_file_not_saved) {
        val output = context.contentResolver.openOutputStream(uri, "wt")!!
        output.use {
            if (tasks) exporter.doTasksExport(it, taskDao.getAllTaskIds(), includePreferences = settings)
            else exporter.doSettingsExport(it)
        }
        Timber.i("backup file saved, tasks $tasks, settings $settings")
        context.getString(R.string.p4_copy_saved, FileHelper.getFilename(context, uri).orEmpty())
    }

    fun read(uri: Uri) = work(R.string.p4_copy_not_ours) {
        val length = context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { it.length } ?: 0
        require(length < MAX_LENGTH) { "Too long for a backup" }
        val text = context.contentResolver.openInputStream(uri)!!.bufferedReader().use { it.readText() }
        val contents = BackupContents.read(text)
        if (contents.isEmpty) {
            context.getString(R.string.p4_copy_empty)
        } else {
            chosen = Chosen(uri, FileHelper.getFilename(context, uri).orEmpty(), contents)
            null
        }
    }

    /** The block returns what to tell the user. */
    private fun work(failure: Int, block: suspend () -> String?) {
        if (working) return
        working = true
        viewModelScope.launch {
            try {
                withContext(NonCancellable + Dispatchers.IO) { block() }?.let { context.toast(it) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Timber.e(e, "Backup file")
                context.toast(context.getString(failure))
            } finally {
                working = false
            }
        }
    }

    companion object {
        private const val MAX_LENGTH = 100L * 1024 * 1024
    }
}
