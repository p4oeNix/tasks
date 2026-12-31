package org.tasks.p4.about

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.compose.content
import dagger.hilt.android.AndroidEntryPoint
import org.tasks.R
import org.tasks.preferences.BasePreferences
import org.tasks.preferences.fragments.SettingsTheme
import org.tasks.themes.Theme
import javax.inject.Inject

/** p4 fork: name and version of the app, updates and log. */
@AndroidEntryPoint
class AboutFragment : Fragment() {

    @Inject lateinit var theme: Theme

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ) = content {
        SettingsTheme(theme) { AboutScreen() }
    }

    override fun onResume() {
        super.onResume()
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
