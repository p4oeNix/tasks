package org.tasks.backup

import androidx.documentfile.provider.DocumentFile
import com.google.api.services.drive.model.File
import org.tasks.p4.P4App
import org.tasks.time.DateTime

object BackupConstants {
    const val INTERNAL_BACKUP = "backup.json"

    /** Names used before to do [p4] 0.9. Those files are still found, restored and cleaned up. */
    private val OLD_NAME = Regex("""(auto|user)\.(\d{2,4})(\d{2})(\d{2})[T-](\d{2})(\d{2})\.json""")
    private val NAME = Regex(
        """${P4App.FILE_NAME}-[\w.]+?-backup-settings(-auto)?-(\d{4})-(\d{2})-(\d{2})-(\d{2})(\d{2})(\d{2})\.json"""
    )

    /** Only the automatic files are ever deleted, so their names are different. */
    fun fileName(automatic: Boolean, time: Long): String =
        P4App.fileName(if (automatic) "backup-settings-auto" else "backup-settings", time, "json")

    fun isAutomatic(name: String?): Boolean =
        name != null &&
                (NAME.matchEntire(name)?.let { it.groupValues[1].isNotEmpty() }
                    ?: (OLD_NAME.matches(name) && name.startsWith("auto.")))

    fun isBackupFile(name: String?) = name != null && (NAME.matches(name) || OLD_NAME.matches(name))

    fun getTimestamp(file: java.io.File): Long {
        return getTimestampFromFilename(file.name) ?: file.lastModified()
    }

    fun getTimestamp(file: File): Long? {
        return getTimestampFromFilename(file.name) ?: file.modifiedTime?.value
    }

    fun getTimestamp(file: DocumentFile): Long {
        return file.name?.let { getTimestampFromFilename(it) } ?: file.lastModified()
    }

    internal fun getTimestampFromFilename(name: String): Long? {
        val parts = (NAME.matchEntire(name) ?: OLD_NAME.matchEntire(name))
            ?.groupValues
            ?.drop(2)
            ?.map { it.toInt() }
            ?: return null
        val year = parts[0].let { if (it > 2000) it else it + 2000 }
        return DateTime(year, parts[1], parts[2], parts[3], parts[4], parts.getOrElse(5) { 0 }).millis
    }
}
