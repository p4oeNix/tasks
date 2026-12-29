package org.tasks.p4.drive

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.fragment.compose.content
import dagger.hilt.android.AndroidEntryPoint
import org.tasks.R
import org.tasks.preferences.fragments.SettingsTheme
import org.tasks.extensions.Context.toast
import org.tasks.preferences.BasePreferences
import org.tasks.themes.Theme
import javax.inject.Inject

/** p4 fork: copies of the tasks and settings on Google Drive. */
@AndroidEntryPoint
class DriveCopiesFragment : Fragment() {

    @Inject lateinit var theme: Theme

    private val viewModel: DriveCopiesViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState != null) return
        when (arguments?.getString(DriveCopies.EXTRA_ACTION)) {
            DriveCopies.ACTION_COPY -> viewModel.copyNow()
            DriveCopies.ACTION_CONNECT -> viewModel.connect(viewModel.state.value.account)
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ) = content {
        SettingsTheme(theme) {
            val context = LocalContext.current
            LaunchedEffect(Unit) {
                viewModel.messages.collect { context.toast(it) }
            }
            DriveCopiesScreen(viewModel)
        }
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

    companion object {
        fun newInstance(action: String) = DriveCopiesFragment().apply {
            arguments = bundleOf(DriveCopies.EXTRA_ACTION to action)
        }
    }
}
