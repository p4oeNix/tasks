package org.tasks.p4.about

import android.content.ActivityNotFoundException
import android.text.format.Formatter
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.tasks.R
import org.tasks.compose.settings.CardPosition
import org.tasks.compose.settings.PreferenceRow
import org.tasks.compose.settings.SectionHeader
import org.tasks.compose.settings.SettingsCardGap
import org.tasks.compose.settings.SettingsContentPadding
import org.tasks.compose.settings.SettingsItemCard
import org.tasks.extensions.Context.toast
import org.tasks.files.FileHelper
import org.tasks.p4.P4App
import org.tasks.p4.P4Update
import org.tasks.p4.P4UpdateDialog
import org.tasks.p4.P4Updater
import org.tasks.p4.log.LogLevel
import org.tasks.p4.log.P4Log
import timber.log.Timber

private const val SOURCE_CODE = "https://github.com/p4oeNix/tasks"

@Composable
fun AboutScreen() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            .verticalScroll(rememberScrollState())
    ) {
        Header(R.string.p4_about_version)
        Version()
        Header(R.string.p4_log)
        LogRows()
        Spacer(modifier = Modifier.height(SettingsContentPadding))
        Spacer(modifier = Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
    }
}

@Composable
private fun Version() {
    val uriHandler = LocalUriHandler.current
    val scope = rememberCoroutineScope()
    var update by remember { mutableStateOf<P4Update?>(null) }
    var checking by remember { mutableStateOf(false) }
    var result by remember { mutableIntStateOf(R.string.p4_about_check_summary) }
    Group {
        SettingsItemCard(position = CardPosition.First) {
            PreferenceRow(
                title = P4App.LABEL,
                summary = stringResource(R.string.p4_about_summary),
                summaryMaxLines = 4,
                indent = false,
                onClick = { uriHandler.openUri(SOURCE_CODE) },
            )
        }
        SettingsItemCard(position = CardPosition.Last) {
            PreferenceRow(
                title = stringResource(R.string.p4_about_check),
                summary = stringResource(if (checking) R.string.p4_about_checking else result),
                indent = false,
                onClick = {
                    if (!checking) {
                        checking = true
                        scope.launch {
                            try {
                                update = P4Updater.find()
                                result = if (update == null) R.string.p4_about_latest else R.string.p4_about_available
                            } catch (e: CancellationException) {
                                throw e
                            } catch (e: Exception) {
                                Timber.e(e, "Unable to look for updates")
                                result = R.string.p4_about_check_failed
                            } finally {
                                checking = false
                            }
                        }
                    }
                },
            )
        }
    }
    update?.let { P4UpdateDialog(it) { update = null } }
}

@Composable
private fun LogRows() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var level by remember { mutableStateOf(P4Log.level) }
    var choosingLevel by remember { mutableStateOf(false) }
    var size by remember { mutableStateOf<P4Log.Size?>(null) }
    var changes by remember { mutableIntStateOf(0) }
    LaunchedEffect(changes) {
        size = withContext(Dispatchers.IO) { P4Log.size() }
    }
    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
        if (uri != null) {
            scope.launch {
                val message = withContext(Dispatchers.IO) {
                    try {
                        val text = P4Log.text()
                        context.contentResolver.openOutputStream(uri, "wt")!!.use { it.write(text.toByteArray()) }
                        context.getString(R.string.p4_log_saved, FileHelper.getFilename(context, uri).orEmpty())
                    } catch (e: Exception) {
                        Timber.e(e, "Unable to save the log")
                        context.getString(R.string.p4_file_not_saved)
                    }
                }
                context.toast(message)
                changes++
            }
        }
    }
    Group {
        SettingsItemCard(position = CardPosition.First) {
            PreferenceRow(
                title = stringResource(R.string.p4_log_level),
                summary = stringResource(level.title),
                indent = false,
                onClick = { choosingLevel = true },
            )
        }
        SettingsItemCard(position = CardPosition.Middle) {
            PreferenceRow(
                title = stringResource(R.string.p4_log_save),
                summary = stringResource(R.string.p4_log_save_summary),
                summaryMaxLines = 4,
                indent = false,
                onClick = {
                    try {
                        save.launch(P4App.fileName("log", System.currentTimeMillis(), "txt"))
                    } catch (e: ActivityNotFoundException) {
                        Timber.e(e, "No window to choose a folder")
                        context.toast(context.getString(R.string.p4_file_not_saved))
                    }
                },
            )
        }
        SettingsItemCard(position = CardPosition.Last) {
            PreferenceRow(
                title = stringResource(R.string.p4_log_clear),
                summary = size?.let {
                    pluralStringResource(
                        R.plurals.p4_log_size, it.lines, it.lines, Formatter.formatShortFileSize(context, it.bytes),
                    )
                },
                indent = false,
                onClick = {
                    scope.launch {
                        withContext(Dispatchers.IO) { P4Log.clear() }
                        changes++
                    }
                },
            )
        }
    }
    if (choosingLevel) {
        AlertDialog(
            onDismissRequest = { choosingLevel = false },
            title = { Text(stringResource(R.string.p4_log_level)) },
            text = {
                Column {
                    LogLevel.entries.forEach { option ->
                        val choose = {
                            P4Log.setLevel(option)
                            level = option
                            choosingLevel = false
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable(onClick = choose),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(selected = option == level, onClick = choose)
                            Text(stringResource(option.title))
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { choosingLevel = false }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
}

@Composable
private fun Header(title: Int) =
    SectionHeader(stringResource(title), modifier = Modifier.padding(horizontal = SettingsContentPadding))

@Composable
private fun Group(content: @Composable ColumnScope.() -> Unit) = Column(
    modifier = Modifier.padding(horizontal = SettingsContentPadding),
    verticalArrangement = Arrangement.spacedBy(SettingsCardGap),
    content = content,
)
