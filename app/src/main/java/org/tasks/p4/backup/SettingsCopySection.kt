package org.tasks.p4.backup

import android.content.ActivityNotFoundException
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import org.tasks.R
import org.tasks.compose.settings.CardPosition
import org.tasks.compose.settings.PreferenceRow
import org.tasks.compose.settings.SectionHeader
import org.tasks.compose.settings.SettingsCardGap
import org.tasks.compose.settings.SettingsContentPadding
import org.tasks.compose.settings.SettingsItemCard
import org.tasks.extensions.Context.toast
import org.tasks.p4.P4App
import timber.log.Timber
import java.text.DateFormat
import java.util.Date

@Composable
fun SettingsCopySection(viewModel: SettingsCopyViewModel, import: (Uri) -> Unit) {
    val context = LocalContext.current
    var exporting by rememberSaveable { mutableStateOf(false) }
    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        uri?.let { viewModel.export(it) }
    }
    val open = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let { viewModel.read(it) }
    }
    SectionHeader(
        stringResource(R.string.p4_copy_title),
        modifier = Modifier.padding(horizontal = SettingsContentPadding),
    )
    Column(
        modifier = Modifier.padding(horizontal = SettingsContentPadding),
        verticalArrangement = Arrangement.spacedBy(SettingsCardGap),
    ) {
        SettingsItemCard(position = CardPosition.First) {
            PreferenceRow(
                title = stringResource(R.string.p4_copy_export),
                summary = stringResource(R.string.p4_copy_export_summary),
                summaryMaxLines = 3,
                indent = false,
                onClick = {
                    viewModel.prepareExport()
                    exporting = true
                },
            )
        }
        SettingsItemCard(position = CardPosition.Last) {
            PreferenceRow(
                title = stringResource(R.string.p4_copy_import),
                summary = stringResource(R.string.p4_copy_import_summary),
                summaryMaxLines = 3,
                indent = false,
                onClick = {
                    try {
                        open.launch(arrayOf("*/*"))
                    } catch (e: ActivityNotFoundException) {
                        Timber.e(e, "No window to choose a file")
                    }
                },
            )
        }
    }
    if (exporting) {
        AlertDialog(
            onDismissRequest = { exporting = false },
            title = { Text(stringResource(R.string.p4_copy_what)) },
            text = {
                Column {
                    Choice(stringResource(R.string.p4_copy_tasks, viewModel.taskCount), viewModel.tasks) {
                        viewModel.tasks = it
                    }
                    Choice(stringResource(R.string.p4_copy_settings), viewModel.settings) { viewModel.settings = it }
                    Text(stringResource(R.string.p4_copy_no_files), modifier = Modifier.padding(top = 12.dp))
                }
            },
            confirmButton = {
                TextButton(
                    enabled = viewModel.tasks || viewModel.settings,
                    onClick = {
                        exporting = false
                        try {
                            save.launch(P4App.fileName("backup-settings", System.currentTimeMillis(), "json"))
                        } catch (e: ActivityNotFoundException) {
                            Timber.e(e, "No window to choose a folder")
                            context.toast(context.getString(R.string.p4_file_not_saved))
                        }
                    },
                ) { Text(stringResource(R.string.p4_copy_export)) }
            },
            dismissButton = {
                TextButton(onClick = { exporting = false }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
    viewModel.chosen?.let { file ->
        AlertDialog(
            onDismissRequest = { viewModel.chosen = null },
            title = { Text(stringResource(R.string.p4_copy_question)) },
            text = { Text(description(file)) },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.chosen = null
                    import(file.uri)
                }) { Text(stringResource(R.string.p4_copy_import)) }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.chosen = null }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
}

@Composable
private fun description(file: SettingsCopyViewModel.Chosen): String {
    val contents = file.contents
    val origin = listOfNotNull(
        contents.app,
        contents.time?.let { DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(it)) },
    ).joinToString(", ")
    return listOfNotNull(
        listOf(file.name, origin).filter { it.isNotEmpty() }.joinToString("\n"),
        contents.tasks?.let { stringResource(R.string.p4_copy_adds_tasks, it) },
        if (contents.hasSettings) stringResource(R.string.p4_copy_replaces_settings) else null,
    ).joinToString("\n\n")
}

@Composable
private fun Choice(title: String, checked: Boolean, onChange: (Boolean) -> Unit) = Row(
    modifier = Modifier.fillMaxWidth().clickable { onChange(!checked) },
    verticalAlignment = Alignment.CenterVertically,
) {
    Checkbox(checked = checked, onCheckedChange = onChange)
    Text(title)
}
