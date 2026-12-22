package com.aleister09.challenge.core.designsystem.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

internal val LightColors = lightColorScheme(
    primary = Color(0xFF1F3A5F),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD5E3F7),
    onPrimaryContainer = Color(0xFF0B1D33),
    inversePrimary = Color(0xFFA9C7EE),
    secondary = Color(0xFF4A6178),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFD9E4EF),
    onSecondaryContainer = Color(0xFF16232F),
    tertiary = Color(0xFF0F766E),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFCFEFEA),
    onTertiaryContainer = Color(0xFF06302C),
    error = Color(0xFFB3261E),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFF9DEDC),
    onErrorContainer = Color(0xFF410E0B),
    background = Color(0xFFF8FAFC),
    onBackground = Color(0xFF17202A),
    surface = Color(0xFFF8FAFC),
    onSurface = Color(0xFF17202A),
    surfaceVariant = Color(0xFFE3E8EE),
    onSurfaceVariant = Color(0xFF47525E),
    surfaceTint = Color(0xFF1F3A5F),
    inverseSurface = Color(0xFF2C3640),
    inverseOnSurface = Color(0xFFEFF3F7),
    outline = Color(0xFF6B7783),
    outlineVariant = Color(0xFFC5CDD6),
    surfaceBright = Color(0xFFF8FAFC),
    surfaceDim = Color(0xFFD8DEE4),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF2F5F8),
    surfaceContainer = Color(0xFFECF0F4),
    surfaceContainerHigh = Color(0xFFE6EBF0),
    surfaceContainerHighest = Color(0xFFE0E6EC),
)

internal val DarkColors = darkColorScheme(
    primary = Color(0xFFA9C7EE),
    onPrimary = Color(0xFF0E2743),
    primaryContainer = Color(0xFF2B4B74),
    onPrimaryContainer = Color(0xFFD9E6F9),
    inversePrimary = Color(0xFF1F3A5F),
    secondary = Color(0xFFB5C8DB),
    onSecondary = Color(0xFF203240),
    secondaryContainer = Color(0xFF374A5C),
    onSecondaryContainer = Color(0xFFD5E3F1),
    tertiary = Color(0xFF7FD3C8),
    onTertiary = Color(0xFF06302C),
    tertiaryContainer = Color(0xFF17524C),
    onTertiaryContainer = Color(0xFFCFEFEA),
    error = Color(0xFFF2B8B5),
    onError = Color(0xFF601410),
    errorContainer = Color(0xFF8C1D18),
    onErrorContainer = Color(0xFFF9DEDC),
    background = Color(0xFF10161D),
    onBackground = Color(0xFFE2E8EE),
    surface = Color(0xFF10161D),
    onSurface = Color(0xFFE2E8EE),
    surfaceVariant = Color(0xFF3D4752),
    onSurfaceVariant = Color(0xFFC1CAD4),
    surfaceTint = Color(0xFFA9C7EE),
    inverseSurface = Color(0xFFE2E8EE),
    inverseOnSurface = Color(0xFF2C3640),
    outline = Color(0xFF8B96A2),
    outlineVariant = Color(0xFF3D4752),
    surfaceBright = Color(0xFF353D46),
    surfaceDim = Color(0xFF10161D),
    surfaceContainerLowest = Color(0xFF0B1016),
    surfaceContainerLow = Color(0xFF171E26),
    surfaceContainer = Color(0xFF1B232B),
    surfaceContainerHigh = Color(0xFF252D36),
    surfaceContainerHighest = Color(0xFF303842),
)

/** Colors with a meaning that Material 3 does not cover. */
@Immutable
data class ExtendedColors(
    /** Amount of money that enters the account. */
    val income: Color,
)

internal val LightExtendedColors = ExtendedColors(income = Color(0xFF1B6E3C))

internal val DarkExtendedColors = ExtendedColors(income = Color(0xFF8BD8A5))

internal val LocalExtendedColors = staticCompositionLocalOf { LightExtendedColors }
