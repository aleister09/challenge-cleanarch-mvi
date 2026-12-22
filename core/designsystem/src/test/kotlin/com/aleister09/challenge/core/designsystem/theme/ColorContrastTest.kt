package com.aleister09.challenge.core.designsystem.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.google.common.truth.Truth.assertWithMessage
import org.junit.Test

class ColorContrastTest {
    @Test
    fun `light text colors meet WCAG AA contrast`() = assertReadable(LightColors, LightExtendedColors)

    @Test
    fun `dark text colors meet WCAG AA contrast`() = assertReadable(DarkColors, DarkExtendedColors)

    private fun assertReadable(colors: ColorScheme, extended: ExtendedColors) {
        mapOf(
            "onPrimary" to (colors.onPrimary to colors.primary),
            "onPrimaryContainer" to (colors.onPrimaryContainer to colors.primaryContainer),
            "onSecondary" to (colors.onSecondary to colors.secondary),
            "onSecondaryContainer" to (colors.onSecondaryContainer to colors.secondaryContainer),
            "onTertiary" to (colors.onTertiary to colors.tertiary),
            "onTertiaryContainer" to (colors.onTertiaryContainer to colors.tertiaryContainer),
            "onError" to (colors.onError to colors.error),
            "onErrorContainer" to (colors.onErrorContainer to colors.errorContainer),
            "onSurface" to (colors.onSurface to colors.surface),
            "onSurfaceVariant" to (colors.onSurfaceVariant to colors.surface),
            "onSurfaceVariant on container" to (colors.onSurfaceVariant to colors.surfaceContainerHighest),
            "primary on surface" to (colors.primary to colors.surface),
            "error on surface" to (colors.error to colors.surface),
            "income on surface" to (extended.income to colors.surface),
        ).forEach { (name, pair) ->
            val (text, background) = pair
            assertWithMessage(name).that(contrast(text, background)).isAtLeast(MIN_CONTRAST)
        }
    }

    private fun contrast(first: Color, second: Color): Float {
        val lighter = maxOf(first.luminance(), second.luminance())
        val darker = minOf(first.luminance(), second.luminance())
        return (lighter + 0.05f) / (darker + 0.05f)
    }

    private companion object {
        const val MIN_CONTRAST = 4.5f
    }
}
