package org.tasks.compose.settings

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import org.tasks.BuildConfig
import org.tasks.R
import org.tasks.data.entity.CaldavAccount
import org.tasks.p4.P4App
import org.tasks.themes.TasksIcons

@Composable
fun AndroidMainSettingsScreen(
    accounts: List<CaldavAccount>,
    proCardState: ProCardState?,
    environmentLabel: String? = null,
    showBackupWarning: Boolean,
    showWidgets: Boolean,
    isDebug: Boolean = BuildConfig.DEBUG,
    onAccountClick: (CaldavAccount) -> Unit,
    onAddAccountClick: () -> Unit,
    onSettingsClick: (SettingsDestination) -> Unit,
    onProCardClick: () -> Unit,
    showDesktopLinking: Boolean = false,
    onLinkDesktopClick: () -> Unit = {},
) {
    MainSettingsScreen(
        accounts = accounts,
        proCardState = proCardState,
        environmentLabel = environmentLabel,
        showBackupWarning = showBackupWarning,
        showWidgets = showWidgets,
        isDebug = isDebug,
        onAccountClick = onAccountClick,
        onAddAccountClick = onAddAccountClick,
        onSettingsClick = onSettingsClick,
        onProCardClick = onProCardClick,
        showDesktopLinking = showDesktopLinking,
        onLinkDesktopClick = onLinkDesktopClick,
        bottomContent = {
            // p4 fork: the version of the app and where it comes from
            val uriHandler = LocalUriHandler.current
            SettingsItemCard(modifier = Modifier.padding(horizontal = SettingsContentPadding)) {
                PreferenceRow(
                    title = P4App.LABEL,
                    summary = stringResource(R.string.p4_about_summary),
                    icon = TasksIcons.INFO,
                    onClick = { uriHandler.openUri("https://github.com/p4oeNix/tasks") },
                )
            }
            Spacer(modifier = Modifier.height(SettingsContentPadding))
            Spacer(modifier = Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
        },
    )
}
