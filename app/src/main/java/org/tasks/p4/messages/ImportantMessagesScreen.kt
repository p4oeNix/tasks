package org.tasks.p4.messages

import android.text.format.DateUtils
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import org.tasks.R
import org.tasks.compose.settings.SettingsContentPadding
import org.tasks.compose.settings.SettingsItemCard

@Composable
fun ImportantMessagesScreen(
    messages: List<ImportantMessages.Message>,
    hasHidden: Boolean,
    solve: (MessageKind) -> Unit,
    hide: (MessageKind) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            .verticalScroll(rememberScrollState())
            .padding(SettingsContentPadding),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (messages.isEmpty()) Nothing(hasHidden)
        messages.forEach { MessageCard(it, solve, hide) }
        Spacer(modifier = Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
    }
}

@Composable
private fun MessageCard(
    message: ImportantMessages.Message,
    solve: (MessageKind) -> Unit,
    hide: (MessageKind) -> Unit,
) {
    val time = DateUtils.formatDateTime(
        LocalContext.current, message.time, DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_SHOW_TIME,
    )
    SettingsItemCard {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            val dim = MaterialTheme.colorScheme.onSurfaceVariant
            Text(text = time, style = MaterialTheme.typography.bodySmall, color = dim)
            Text(text = message.title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            Text(text = message.text, style = MaterialTheme.typography.bodyMedium, color = dim)
            Row(
                modifier = Modifier.padding(top = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(onClick = { solve(message.kind) }) { Text(message.button) }
                TextButton(onClick = { hide(message.kind) }) { Text(stringResource(R.string.p4_messages_hide)) }
            }
        }
    }
}

@Composable
private fun Nothing(hasHidden: Boolean) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 160.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        val dim = MaterialTheme.colorScheme.onSurfaceVariant
        Icon(
            painter = painterResource(R.drawable.ic_outline_notifications_24px),
            contentDescription = null,
            modifier = Modifier.size(44.dp),
            tint = dim,
        )
        Text(
            text = stringResource(if (hasHidden) R.string.p4_messages_only_hidden else R.string.p4_messages_none),
            style = MaterialTheme.typography.bodyLarge,
            color = dim,
            textAlign = TextAlign.Center,
        )
    }
}
