package org.tasks.p4

import org.tasks.TasksBuildConfig
import org.tasks.time.DateTime

/** p4 fork: the name and version of the app, written in the same way everywhere. */
object P4App {
    const val NAME = "to do [p4]"

    /** For the screen: "to do [p4] 0.9". */
    val LABEL = "$NAME ${TasksBuildConfig.VERSION_NAME}"

    /** For file names, as in the name of the APK: "to-do-p4-0.9". */
    val FILE_PREFIX = "$FILE_NAME-${TasksBuildConfig.VERSION_NAME}"

    const val FILE_NAME = "to-do-p4"

    /** "to-do-p4-0.9-backup-settings-2026-12-31-103045.json", in local time. */
    fun fileName(kind: String, time: Long, extension: String): String =
        "$FILE_PREFIX-$kind-${DateTime(time).toString("yyyy-MM-dd'-'HHmmss")}.$extension"
}
