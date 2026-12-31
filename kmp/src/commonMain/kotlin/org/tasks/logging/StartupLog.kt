package org.tasks.logging

import co.touchlab.kermit.Logger
import org.tasks.TasksBuildConfig
import org.tasks.kmp.osDescription
import org.tasks.p4.P4App

private const val TAG = "Startup"

fun logStartup() = Logger.i(TAG) { startupMessage() }

internal fun startupMessage(): String {
    val buildType = if (TasksBuildConfig.DEBUG) "debug" else "release"
    return "${P4App.LABEL} " +
            "(build ${TasksBuildConfig.VERSION_CODE}, $buildType) " +
            "on ${osDescription()}"
}
