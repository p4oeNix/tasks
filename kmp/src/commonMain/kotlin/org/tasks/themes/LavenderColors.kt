package org.tasks.themes

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

/**
 * p4 fork: the default colors, the same as in alarm [p4]. The neutral ones are shared by all theme colors.
 */
object LavenderColors {
    const val PRIMARY_LIGHT = 0xFF565A92.toInt()
    const val PRIMARY_DARK = 0xFFBEC2FF.toInt()

    /** The gray-blue seed of the chips of lists and tags without their own color. */
    const val CHIP_SEED = 0xFFC5C4DD.toInt()

    const val TOOLBAR_DARK = 0xFF444559.toInt()
    const val TOOLBAR_LIGHT = 0xFFE1E0F9.toInt()
    const val FAB_DARK = 0xFF5E3C52.toInt()
    const val FAB_LIGHT = 0xFFFFD8EE.toInt()
    const val ON_FAB_DARK = 0xFFFFD8EE.toInt()
    const val ON_FAB_LIGHT = 0xFF2E1125.toInt()

    val backgroundDark = Color(0xFF131318)
    val cardDark = Color(0xFF2A292F)
    val backgroundLight = Color(0xFFFBF8FF)
    val surfaceLight = Color(0xFFEFEDF4)

    /** Whether the color of the app is the default one, already adjusted to the light or dark theme. */
    fun isDefault(primary: Int) = primary == PRIMARY_LIGHT || primary == PRIMARY_DARK

    fun scheme(isDark: Boolean): ColorScheme = if (isDark) dark else light

    private val dark = darkColorScheme(
        primary = Color(PRIMARY_DARK),
        onPrimary = Color(0xFF272B60),
        primaryContainer = Color(0xFF3E4278),
        onPrimaryContainer = Color(0xFFE0E0FF),
        inversePrimary = Color(PRIMARY_LIGHT),
        secondary = Color(0xFFC5C4DD),
        onSecondary = Color(0xFF2E2F42),
        secondaryContainer = Color(TOOLBAR_DARK),
        onSecondaryContainer = Color(0xFFE1E0F9),
        tertiary = Color(0xFFE8B9D5),
        onTertiary = Color(0xFF46263B),
        tertiaryContainer = Color(FAB_DARK),
        onTertiaryContainer = Color(ON_FAB_DARK),
        background = backgroundDark,
        onBackground = Color(0xFFE5E1E9),
        surface = backgroundDark,
        onSurface = Color(0xFFE5E1E9),
        surfaceVariant = Color(0xFF46464F),
        onSurfaceVariant = Color(0xFFC7C5D0),
        surfaceTint = Color(PRIMARY_DARK),
        inverseSurface = Color(0xFFE5E1E9),
        inverseOnSurface = Color(0xFF303036),
        error = Color(0xFFFFB4AB),
        onError = Color(0xFF690005),
        errorContainer = Color(0xFF93000A),
        onErrorContainer = Color(0xFFFFDAD6),
        outline = Color(0xFF918F9A),
        outlineVariant = Color(0xFF46464F),
        surfaceBright = Color(0xFF39383F),
        surfaceDim = backgroundDark,
        surfaceContainerLowest = cardDark,
        surfaceContainerLow = Color(0xFF1B1B21),
        surfaceContainer = Color(0xFF1F1F25),
        surfaceContainerHigh = cardDark,
        surfaceContainerHighest = Color(0xFF35343A),
    )

    private val light = lightColorScheme(
        primary = Color(PRIMARY_LIGHT),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFE0E0FF),
        onPrimaryContainer = Color(0xFF11144B),
        inversePrimary = Color(PRIMARY_DARK),
        secondary = Color(0xFF5C5D72),
        onSecondary = Color.White,
        secondaryContainer = Color(TOOLBAR_LIGHT),
        onSecondaryContainer = Color(0xFF191A2C),
        tertiary = Color(0xFF78536A),
        onTertiary = Color.White,
        tertiaryContainer = Color(FAB_LIGHT),
        onTertiaryContainer = Color(ON_FAB_LIGHT),
        background = backgroundLight,
        onBackground = Color(0xFF1B1B21),
        surface = surfaceLight,
        onSurface = Color(0xFF1B1B21),
        surfaceVariant = Color(0xFFE4E1EC),
        onSurfaceVariant = Color(0xFF46464F),
        surfaceTint = Color(PRIMARY_LIGHT),
        inverseSurface = Color(0xFF303036),
        inverseOnSurface = Color(0xFFF2EFF7),
        error = Color(0xFFBA1A1A),
        onError = Color.White,
        errorContainer = Color(0xFFFFDAD6),
        onErrorContainer = Color(0xFF410002),
        outline = Color(0xFF777680),
        outlineVariant = Color(0xFFC7C5D0),
        surfaceBright = backgroundLight,
        surfaceDim = Color(0xFFDBD9E0),
        surfaceContainerLowest = Color.White,
        surfaceContainerLow = Color(0xFFF5F2FA),
        surfaceContainer = Color(0xFFEFEDF4),
        surfaceContainerHigh = Color(0xFFE9E7EF),
        surfaceContainerHighest = Color(0xFFE4E1E9),
    )
}
