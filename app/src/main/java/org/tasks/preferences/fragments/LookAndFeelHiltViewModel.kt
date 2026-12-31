package org.tasks.preferences.fragments

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import com.google.android.material.color.DynamicColors
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import org.tasks.PlatformConfiguration
import org.tasks.R
import org.tasks.billing.Inventory
import org.tasks.broadcast.RefreshBroadcaster
import org.tasks.dialogs.ThemePickerDialog
import org.tasks.filters.FilterPreferenceCodec
import org.tasks.injection.ApplicationScope
import org.tasks.preferences.Preferences
import org.tasks.themes.BaseTheme
import org.tasks.themes.LauncherIcons
import org.tasks.viewmodel.LookAndFeelViewModel
import java.util.Locale
import javax.inject.Inject

@HiltViewModel
class LookAndFeelHiltViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val preferences: Preferences,
    private val inventory: Inventory,
    private val locale: Locale,
    platformConfiguration: PlatformConfiguration,
    refreshBroadcaster: RefreshBroadcaster,
    @ApplicationScope persistenceScope: CoroutineScope,
    filterCodec: FilterPreferenceCodec,
) : LookAndFeelViewModel(
    appPreferences = preferences,
    platformConfiguration = platformConfiguration,
    refreshBroadcaster = refreshBroadcaster,
    persistenceScope = persistenceScope,
    filterCodec = filterCodec,
) {
    private var currentThemeBaseIndex by mutableIntStateOf(preferences.themeBase)

    private var currentThemeColor by mutableIntStateOf(preferences.defaultThemeColor)

    private var currentLauncherIcon by mutableIntStateOf(storedLauncherIcon())

    override val themeIndex: Int get() = currentThemeBaseIndex

    override val themeColor: Int get() = currentThemeColor

    /** Position of the chosen icon in [LauncherIcons.all]. */
    val launcherIcon: Int get() = currentLauncherIcon

    override val dynamicColorAvailable: Boolean get() = DynamicColors.isDynamicColorAvailable()

    override val dynamicColorEnabled: Boolean
        get() = dynamicColorAvailable && inventory.hasPro && settings.dynamicColor

    override val dynamicColorProOnly: Boolean get() = dynamicColorAvailable && !inventory.hasPro

    override val localeName: String get() = locale.getDisplayName(locale)

    fun refreshState(themeBaseIndex: Int, themeColorPickerColor: Int) {
        currentThemeBaseIndex = themeBaseIndex
        currentThemeColor = themeColorPickerColor
        currentLauncherIcon = storedLauncherIcon()
        refreshState()
    }

    override fun setTheme(index: Int) {
        preferences.setInt(R.string.p_theme, index)
        refreshState()
    }

    override fun setThemeColor(color: Int) {
        preferences.setInt(R.string.p_theme_color, color)
        refreshState()
    }

    fun updateDynamicColor(enabled: Boolean) {
        if (!inventory.hasPro) {
            return
        }
        setDynamicColor(enabled)
    }

    fun setBaseTheme(index: Int): Boolean {
        setTheme(index)
        return currentThemeBaseIndex != index
    }

    fun handleThemePickerResult(selectedIndex: Int): ThemePickerResult =
        if (inventory.purchasedThemes() || BaseTheme.isFree(selectedIndex)) {
            ThemePickerResult.ApplyTheme(selectedIndex)
        } else {
            ThemePickerResult.PurchaseRequired
        }

    fun handlePurchaseResult(data: Intent?): Int =
        if (inventory.hasPro) {
            data?.getIntExtra(ThemePickerDialog.EXTRA_SELECTED, BaseTheme.DEFAULT)
                ?: currentThemeBaseIndex
        } else {
            preferences.themeBase
        }

    fun handleColorPickerResult(selectedColor: Int): Boolean {
        if (preferences.defaultThemeColor == selectedColor) {
            return false
        }
        setThemeColor(selectedColor)
        return true
    }

    fun handleLauncherPickerResult(context: Context, selectedIndex: Int) {
        setLauncherIcon(context, selectedIndex)
        preferences.setInt(R.string.p_theme_launcher, selectedIndex)
        currentLauncherIcon = selectedIndex
    }

    private fun storedLauncherIcon() =
        preferences.getInt(R.string.p_theme_launcher, LauncherIcons.DEFAULT)

    /** Shows exactly one icon; the new one is switched on before the old one is switched off. */
    private fun setLauncherIcon(context: Context, index: Int) {
        val packageManager = context.packageManager
        val selected = LauncherIcons.get(index)
        val changes = LauncherIcons.all
            .sortedByDescending { it === selected }
            .mapNotNull { icon ->
                val component = ComponentName(
                    context,
                    "com.todoroo.astrid.activity.TaskListActivity" + icon.alias
                )
                val enabled = when (packageManager.getComponentEnabledSetting(component)) {
                    PackageManager.COMPONENT_ENABLED_STATE_ENABLED -> true
                    PackageManager.COMPONENT_ENABLED_STATE_DEFAULT ->
                        icon === LauncherIcons.all[LauncherIcons.DEFAULT]
                    else -> false
                }
                when {
                    enabled == (icon === selected) -> null
                    enabled -> component to PackageManager.COMPONENT_ENABLED_STATE_DISABLED
                    else -> component to PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                }
            }
        if (changes.isEmpty()) {
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            packageManager.setComponentEnabledSettings(
                changes.map { (component, state) ->
                    PackageManager.ComponentEnabledSetting(
                        component,
                        state,
                        PackageManager.DONT_KILL_APP
                    )
                }
            )
        } else {
            changes.forEach { (component, state) ->
                packageManager.setComponentEnabledSetting(
                    component,
                    state,
                    PackageManager.DONT_KILL_APP
                )
            }
        }
    }

    sealed interface ThemePickerResult {
        data class ApplyTheme(val index: Int) : ThemePickerResult
        data object PurchaseRequired : ThemePickerResult
    }
}
