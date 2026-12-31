package org.tasks.themes

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import org.tasks.R

/**
 * Every launcher icon the app can wear. The position in [all] is what is stored in the settings,
 * so new icons may only be added at the end.
 */
object LauncherIcons {
    const val DEFAULT = 7

    /** Single-colour drawings, each of them exists in every one of [colors]. */
    enum class Drawing(val key: String, @StringRes val label: Int) {
        BRACKETS("brackets", R.string.p4_icon_brackets),
        P4("p4", R.string.p4_icon_p4),
        LIST("list", R.string.p4_icon_list),
        CHECK("check", R.string.p4_icon_check),
        NOTE("note", R.string.p4_icon_note),
        PENCIL("pencil", R.string.p4_icon_pencil),
    }

    /** [alias] is the end of the activity-alias name in the manifest. */
    class LauncherIcon(
        val alias: String,
        @DrawableRes val icon: Int,
        val drawing: Drawing? = null,
        @StringRes val color: Int = 0,
    )

    val colors = listOf(
        R.string.p4_icon_color_ink,
        R.string.p4_icon_color_white,
        R.string.p4_icon_color_silver,
        R.string.p4_icon_color_gray,
        R.string.p4_icon_color_lilac,
        R.string.p4_icon_color_rose,
    )

    private val aliasColors = listOf("Ink", "White", "Silver", "Gray", "Lilac", "Rose")

    private val monoIcons = mapOf(
        Drawing.BRACKETS to listOf(
            R.mipmap.ic_mono_brackets_ink,
            R.mipmap.ic_mono_brackets_white,
            R.mipmap.ic_mono_brackets_silver,
            R.mipmap.ic_mono_brackets_gray,
            R.mipmap.ic_mono_brackets_lilac,
            R.mipmap.ic_mono_brackets_rose,
        ),
        Drawing.P4 to listOf(
            R.mipmap.ic_mono_p4_ink,
            R.mipmap.ic_mono_p4_white,
            R.mipmap.ic_mono_p4_silver,
            R.mipmap.ic_mono_p4_gray,
            R.mipmap.ic_mono_p4_lilac,
            R.mipmap.ic_mono_p4_rose,
        ),
        Drawing.LIST to listOf(
            R.mipmap.ic_mono_list_ink,
            R.mipmap.ic_mono_list_white,
            R.mipmap.ic_mono_list_silver,
            R.mipmap.ic_mono_list_gray,
            R.mipmap.ic_mono_list_lilac,
            R.mipmap.ic_mono_list_rose,
        ),
        Drawing.CHECK to listOf(
            R.mipmap.ic_mono_check_ink,
            R.mipmap.ic_mono_check_white,
            R.mipmap.ic_mono_check_silver,
            R.mipmap.ic_mono_check_gray,
            R.mipmap.ic_mono_check_lilac,
            R.mipmap.ic_mono_check_rose,
        ),
        Drawing.NOTE to listOf(
            R.mipmap.ic_mono_note_ink,
            R.mipmap.ic_mono_note_white,
            R.mipmap.ic_mono_note_silver,
            R.mipmap.ic_mono_note_gray,
            R.mipmap.ic_mono_note_lilac,
            R.mipmap.ic_mono_note_rose,
        ),
        Drawing.PENCIL to listOf(
            R.mipmap.ic_mono_pencil_ink,
            R.mipmap.ic_mono_pencil_white,
            R.mipmap.ic_mono_pencil_silver,
            R.mipmap.ic_mono_pencil_gray,
            R.mipmap.ic_mono_pencil_lilac,
            R.mipmap.ic_mono_pencil_rose,
        ),
    )

    val all: List<LauncherIcon> =
        ThemeColor.LAUNCHERS.indices.map {
            LauncherIcon(alias = ThemeColor.LAUNCHERS[it], icon = ThemeColor.ICONS[it])
        } + Drawing.entries.flatMap { drawing ->
            monoIcons.getValue(drawing).mapIndexed { index, icon ->
                LauncherIcon(
                    alias = ".Mono" + drawing.key.replaceFirstChar { it.uppercaseChar() } + aliasColors[index],
                    icon = icon,
                    drawing = drawing,
                    color = colors[index],
                )
            }
        }

    /** The icon stored in the settings, or the usual one if the stored number is unknown. */
    fun get(index: Int): LauncherIcon = all.getOrNull(index) ?: all[DEFAULT]

    /** Shows exactly one icon; the new one is switched on before the old one is switched off. */
    fun show(context: Context, index: Int) {
        val packageManager = context.packageManager
        val selected = get(index)
        val changes = all
            .sortedByDescending { it === selected }
            .mapNotNull { icon ->
                val component = ComponentName(
                    context,
                    "com.todoroo.astrid.activity.TaskListActivity" + icon.alias
                )
                val enabled = when (packageManager.getComponentEnabledSetting(component)) {
                    PackageManager.COMPONENT_ENABLED_STATE_ENABLED -> true
                    PackageManager.COMPONENT_ENABLED_STATE_DEFAULT ->
                        icon === all[DEFAULT]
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
}
