package org.tasks.p4.messages

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.compose.content
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import org.tasks.R
import org.tasks.extensions.Context.openAppNotificationSettings
import org.tasks.extensions.Context.openReminderSettings
import org.tasks.p4.drive.DriveCopies
import org.tasks.preferences.BasePreferences
import org.tasks.preferences.MainPreferences
import org.tasks.preferences.fragments.SettingsTheme
import org.tasks.themes.Theme
import javax.inject.Inject

/** p4 fork: the screen behind the bell of the task list. */
@AndroidEntryPoint
class ImportantMessagesFragment : Fragment() {

    @Inject lateinit var theme: Theme
    @Inject lateinit var messages: ImportantMessages

    private val requestNotifications =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            messages.refresh()
            // Android does not ask again after two refusals: only its settings are left.
            if (!granted && !shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS)) {
                requireContext().openAppNotificationSettings()
            }
        }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ) = content {
        SettingsTheme(theme) {
            val list by messages.messages.collectAsStateWithLifecycle()
            val hidden by messages.hidden.collectAsStateWithLifecycle()
            ImportantMessagesScreen(
                messages = list,
                hasHidden = hidden,
                solve = ::solve,
                hide = { messages.hide(it) },
            )
        }
    }

    private fun solve(kind: MessageKind) {
        val context = requireContext()
        when (kind) {
            MessageKind.NOTIFICATIONS ->
                if (Build.VERSION.SDK_INT >= 33 &&
                    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                ) {
                    requestNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    context.openAppNotificationSettings()
                }
            MessageKind.EXACT_ALARMS -> context.openReminderSettings()
            MessageKind.DRIVE_LOGIN -> openDrive(DriveCopies.ACTION_CONNECT)
            MessageKind.DRIVE_COPY -> openDrive(DriveCopies.ACTION_COPY)
        }
    }

    private fun openDrive(action: String) = startActivity(
        Intent(requireContext(), MainPreferences::class.java).putExtra(DriveCopies.EXTRA_ACTION, action)
    )

    override fun onResume() {
        super.onResume()
        messages.refresh()
        setToolbarColor(theme.themeBase.getSettingsSurfaceColor(requireActivity()))
    }

    override fun onDestroyView() {
        super.onDestroyView()
        setToolbarColor(ContextCompat.getColor(requireContext(), R.color.content_background))
    }

    private fun setToolbarColor(color: Int) {
        (activity as? BasePreferences)?.toolbar?.let { toolbar ->
            toolbar.setBackgroundColor(color)
            (toolbar.parent as? View)?.setBackgroundColor(color)
        }
    }
}
