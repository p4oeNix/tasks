package org.tasks.p4.drive

import android.content.Context
import android.net.Uri
import androidx.core.net.toUri
import dagger.hilt.android.qualifiers.ApplicationContext
import org.json.JSONObject
import org.tasks.R
import org.tasks.backup.TasksJsonExporter
import org.tasks.backup.TasksJsonImporter
import org.tasks.data.dao.TaskAttachmentDao
import org.tasks.data.dao.TaskDao
import org.tasks.data.dao.UserActivityDao
import org.tasks.files.FileHelper
import org.tasks.preferences.Preferences
import timber.log.Timber
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FilterOutputStream
import java.io.IOException
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream
import javax.inject.Inject

/**
 * p4 fork: a zip with the tasks and settings, as in the backup files of the app, and with the
 * attached files, which those backup files leave out.
 */
class CopyArchive @Inject constructor(
    @ApplicationContext private val context: Context,
    private val exporter: TasksJsonExporter,
    private val importer: TasksJsonImporter,
    private val taskDao: TaskDao,
    private val attachmentDao: TaskAttachmentDao,
    private val userActivityDao: UserActivityDao,
    private val preferences: Preferences,
) {
    class Content(val tasks: Int, val missingFiles: Int)

    suspend fun write(file: File): Content {
        val tasks = taskDao.getAllTaskIds()
        val uris = attachmentDao.getAttachments().map { it.uri }
            .plus(userActivityDao.getComments().mapNotNull { it.picture })
            .filter { it.isNotBlank() }
            .distinct()
        var missing = 0
        ZipOutputStream(file.outputStream()).use { zip ->
            zip.putNextEntry(ZipEntry(TASKS))
            exporter.doTasksExport(object : FilterOutputStream(zip) {
                override fun write(b: ByteArray, off: Int, len: Int) = zip.write(b, off, len)
                // The exporter closes its stream, but the files come next.
                override fun close() = flush()
            }, tasks)
            zip.closeEntry()
            val index = JSONObject()
            uris.forEachIndexed { i, uri ->
                val input = open(uri)
                if (input == null) {
                    missing++
                    return@forEachIndexed
                }
                val entry = "files/$i"
                zip.putNextEntry(ZipEntry(entry))
                input.use { it.copyTo(zip) }
                zip.closeEntry()
                index.put(
                    entry,
                    JSONObject()
                        .put("uri", uri)
                        .put("name", FileHelper.getFilename(context, uri.toUri()) ?: "file")
                        .put("mime", FileHelper.getMimeType(context, uri.toUri()) ?: "application/octet-stream"),
                )
            }
            zip.putNextEntry(ZipEntry(INDEX))
            zip.write(index.toString().toByteArray())
            zip.closeEntry()
        }
        return Content(tasks.size, missing)
    }

    /** Adds the tasks that are not in the app yet, and replaces the settings. */
    suspend fun restore(file: File): TasksJsonImporter.ImportResult = ZipFile(file).use { zip ->
        var tasks = zip.text(TASKS)
        val expected = JSONObject(tasks).getJSONObject("data").getJSONArray("tasks").length()
        val index = JSONObject(zip.text(INDEX))
        // Folders chosen on another phone cannot be used here.
        val folders = listOf(R.string.p_backup_dir, R.string.p_attachment_dir)
            .associateWith { preferences.getStringValue(it) }
        val restored = context.getSharedPreferences("p4_drive_files", Context.MODE_PRIVATE)
        for (entry in index.keys()) {
            val info = index.getJSONObject(entry)
            val uri = info.getString("uri")
            if (isReadable(uri)) continue
            val target = restored.getString(uri, null)?.takeIf { isReadable(it) }
                ?: extract(zip, entry, info).also { restored.edit().putString(uri, it).apply() }
            tasks = tasks.replace(JSONObject.quote(uri).replace("\\/", "/"), "\"$target\"")
        }
        val json = File.createTempFile("drive_tasks_", ".json", context.cacheDir)
        try {
            json.writeText(tasks)
            val result = importer.importTasks(context, Uri.fromFile(json))
            if (result.taskCount != expected) {
                throw IOException("Read ${result.taskCount} tasks of $expected")
            }
            result
        } finally {
            json.delete()
            folders.forEach { (key, value) ->
                if (value == null) preferences.remove(key) else preferences.setString(key, value)
            }
        }
    }

    private suspend fun extract(zip: ZipFile, entry: String, info: JSONObject): String {
        val name = info.getString("name")
        val uri = FileHelper.newFile(
            context,
            preferences.attachmentsDirectory!!,
            info.getString("mime"),
            name.substringBeforeLast('.'),
            name.substringAfterLast('.', "").takeIf { it.isNotEmpty() }?.let { ".$it" },
        )
        zip.getInputStream(zip.getEntry(entry)).use { input ->
            context.contentResolver.openOutputStream(uri)!!.use { input.copyTo(it) }
        }
        return uri.toString()
    }

    private fun ZipFile.text(name: String): String =
        getInputStream(getEntry(name) ?: throw IOException("No $name")).use { input ->
            ByteArrayOutputStream().also { input.copyTo(it) }.toString("UTF-8")
        }

    private fun isReadable(uri: String) = open(uri)?.use { true } ?: false

    private fun open(uri: String) = try {
        context.contentResolver.openInputStream(uri.toUri())
    } catch (e: Exception) {
        Timber.w(e, "Cannot read an attached file")
        null
    }

    companion object {
        private const val TASKS = "tasks.json"
        private const val INDEX = "files.json"
    }
}
