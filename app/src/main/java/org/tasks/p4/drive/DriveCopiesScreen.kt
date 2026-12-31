package org.tasks.p4.drive

import android.text.format.Formatter
import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.tasks.R
import org.tasks.compose.settings.CardPosition
import org.tasks.compose.settings.PreferenceRow
import org.tasks.compose.settings.SectionHeader
import org.tasks.compose.settings.SettingsCardGap
import org.tasks.compose.settings.SettingsContentPadding
import org.tasks.compose.settings.SettingsItemCard
import org.tasks.compose.settings.SwitchPreferenceRow
import org.tasks.p4.drive.DriveCopiesViewModel.CopyList
import org.tasks.themes.TasksIcons

private val frequencies = listOf(
    1 to R.string.p4_drive_every_day,
    3 to R.string.p4_drive_every_3_days,
    7 to R.string.p4_drive_every_week,
)

@Composable
fun DriveCopiesScreen(viewModel: DriveCopiesViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val list = viewModel.list
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            .verticalScroll(rememberScrollState())
    ) {
        Spacer(modifier = Modifier.height(SettingsContentPadding))
        when {
            state.account == null -> NotConnected(viewModel)
            list != null -> Restoration(viewModel, list)
            else -> Connected(viewModel, state)
        }
        Spacer(modifier = Modifier.height(SettingsContentPadding))
        Spacer(modifier = Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
    }
    if (viewModel.connecting) Progress(stringResource(R.string.p4_drive_connecting))
    if (viewModel.restoring) Progress(stringResource(R.string.p4_drive_restoring))
    viewModel.restored?.let { result ->
        AlertDialog(
            onDismissRequest = { viewModel.restored = null },
            title = { Text(stringResource(R.string.p4_drive_restored)) },
            text = {
                Text(stringResource(R.string.p4_drive_restored_text, result.importCount, result.skipCount))
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.restored = null
                    viewModel.hideList()
                }) { Text(stringResource(android.R.string.ok)) }
            },
        )
    }
}

@Composable
private fun NotConnected(viewModel: DriveCopiesViewModel) {
    Group {
        SettingsItemCard {
            PreferenceRow(
                title = stringResource(R.string.p4_drive_connect),
                summary = stringResource(R.string.p4_drive_connect_summary),
                icon = TasksIcons.CLOUD_UPLOAD,
                titleMaxLines = 2,
                onClick = { viewModel.connect() },
            )
        }
    }
    Header(R.string.p4_drive_content_category)
    Group {
        SettingsItemCard {
            PreferenceRow(
                title = stringResource(R.string.p4_drive_content),
                summary = stringResource(R.string.p4_drive_content_summary),
                titleMaxLines = 3,
                summaryMaxLines = 4,
                indent = false,
            )
        }
    }
}

@Composable
private fun Connected(viewModel: DriveCopiesViewModel, state: DriveCopies.State) {
    var choosingFrequency by rememberSaveable { mutableStateOf(false) }
    var disconnecting by rememberSaveable { mutableStateOf(false) }
    val percent = state.percent
    val last = viewModel.lastCopy(state.last)
    Group {
        SettingsItemCard {
            PreferenceRow(
                title = stringResource(R.string.p4_drive_now),
                summary = when {
                    percent != null && percent >= 100 -> stringResource(R.string.p4_drive_checking)
                    percent != null -> stringResource(R.string.p4_drive_sending, percent)
                    state.problem != null -> stringResource(DriveCopies.message(state.problem)) + "\n" + last
                    else -> last
                },
                summaryMaxLines = 5,
                titleMaxLines = 2,
                icon = TasksIcons.CLOUD_UPLOAD,
                enabled = percent == null,
                showError = state.problem != null && percent == null,
                onClick = { viewModel.copyNow() },
            )
        }
    }
    Header(R.string.p4_drive_auto_category)
    Group {
        SettingsItemCard(position = CardPosition.First) {
            SwitchPreferenceRow(
                title = stringResource(R.string.p4_drive_auto),
                summary = stringResource(R.string.p4_drive_auto_summary),
                checked = state.automatic,
                onCheckedChange = { viewModel.setAutomatic(it) },
                indent = false,
            )
        }
        SettingsItemCard(position = CardPosition.Middle) {
            PreferenceRow(
                title = stringResource(R.string.p4_drive_frequency),
                summary = stringResource(frequencies.first { it.first == state.days }.second),
                enabled = state.automatic,
                indent = false,
                onClick = { choosingFrequency = true },
            )
        }
        SettingsItemCard(position = CardPosition.Last) {
            SwitchPreferenceRow(
                title = stringResource(R.string.p4_drive_report),
                summary = stringResource(R.string.p4_drive_report_summary),
                enabled = state.automatic,
                checked = state.report,
                onCheckedChange = { viewModel.setReport(it) },
                indent = false,
            )
        }
    }
    Header(R.string.p4_drive_name)
    Group {
        SettingsItemCard(position = CardPosition.First) {
            PreferenceRow(
                title = stringResource(R.string.p4_drive_restore),
                summary = if (state.count < 0) stringResource(R.string.p4_drive_restore_summary)
                else pluralStringResource(R.plurals.p4_drive_count, state.count, state.count),
                indent = false,
                onClick = { viewModel.showList() },
            )
        }
        SettingsItemCard(position = CardPosition.Last) {
            PreferenceRow(
                title = stringResource(R.string.p4_drive_account),
                summary = stringResource(R.string.p4_drive_account_summary, state.account.orEmpty()),
                indent = false,
                onClick = { disconnecting = true },
            )
        }
    }
    if (choosingFrequency) {
        AlertDialog(
            onDismissRequest = { choosingFrequency = false },
            title = { Text(stringResource(R.string.p4_drive_frequency)) },
            text = {
                Column {
                    frequencies.forEach { (days, title) ->
                        val choose = {
                            viewModel.setDays(days)
                            choosingFrequency = false
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable(onClick = choose),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(selected = days == state.days, onClick = choose)
                            Text(stringResource(title))
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { choosingFrequency = false }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
    if (disconnecting) {
        Confirmation(
            title = stringResource(R.string.p4_drive_disconnect_title),
            text = stringResource(R.string.p4_drive_disconnect_message),
            button = stringResource(R.string.p4_drive_disconnect_button),
            onDismiss = { disconnecting = false },
            onConfirm = { viewModel.disconnect() },
        )
    }
}

@Composable
private fun Restoration(viewModel: DriveCopiesViewModel, list: CopyList) {
    val context = LocalContext.current
    var chosen by remember { mutableStateOf<RemoteCopy?>(null) }
    BackHandler { viewModel.hideList() }
    Header(R.string.p4_drive_restore)
    when (list) {
        CopyList.Loading -> Message(stringResource(R.string.p4_drive_loading))
        is CopyList.Failed -> Message(
            list.message + "\n" + stringResource(R.string.p4_drive_tap_to_retry),
        ) { viewModel.showList() }
        is CopyList.Loaded -> if (list.copies.isEmpty()) {
            Message(stringResource(R.string.p4_drive_empty))
        } else {
            Group {
                list.copies.forEachIndexed { index, copy ->
                    SettingsItemCard(
                        position = when {
                            list.copies.size == 1 -> CardPosition.Only
                            index == 0 -> CardPosition.First
                            index == list.copies.lastIndex -> CardPosition.Last
                            else -> CardPosition.Middle
                        },
                    ) {
                        PreferenceRow(
                            title = viewModel.formatTime(copy.time),
                            summary = listOf(
                                copy.app,
                                stringResource(
                                    if (copy.automatic) R.string.p4_drive_kind_automatic else R.string.p4_drive_kind_manual
                                ),
                                Formatter.formatShortFileSize(context, copy.size),
                            ).filter { it.isNotEmpty() }.joinToString(" · "),
                            indent = false,
                            onClick = { chosen = copy },
                        )
                    }
                }
            }
        }
    }
    chosen?.let { copy ->
        Confirmation(
            title = stringResource(R.string.p4_drive_restore_question, viewModel.formatTime(copy.time)),
            text = stringResource(R.string.p4_drive_restore_warning),
            button = stringResource(R.string.p4_drive_restore_button),
            onDismiss = { chosen = null },
            onConfirm = { viewModel.restore(copy) },
        )
    }
}

@Composable
private fun Message(text: String, onClick: (() -> Unit)? = null) = Group {
    SettingsItemCard {
        PreferenceRow(title = text, titleMaxLines = 4, indent = false, onClick = onClick)
    }
}

@Composable
private fun Confirmation(
    title: String,
    text: String,
    button: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) = AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(title) },
    text = { Text(text) },
    confirmButton = {
        TextButton(onClick = {
            onDismiss()
            onConfirm()
        }) { Text(button) }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
)

@Composable
private fun Progress(text: String) = AlertDialog(
    onDismissRequest = {},
    confirmButton = {},
    properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false),
    text = {
        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CircularProgressIndicator()
            Text(text)
        }
    },
)

@Composable
private fun Header(@StringRes title: Int) =
    SectionHeader(title, modifier = Modifier.padding(horizontal = SettingsContentPadding))

@Composable
private fun Group(content: @Composable ColumnScope.() -> Unit) = Column(
    modifier = Modifier.padding(horizontal = SettingsContentPadding),
    verticalArrangement = Arrangement.spacedBy(SettingsCardGap),
    content = content,
)
