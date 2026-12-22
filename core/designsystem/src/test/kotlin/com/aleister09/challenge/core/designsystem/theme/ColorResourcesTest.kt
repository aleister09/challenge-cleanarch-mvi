package com.aleister09.challenge.core.designsystem.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.google.common.truth.Truth.assertThat
import java.io.File
import org.junit.Test

/** The XML colors are copies, so a change in the theme must reach them too. */
class ColorResourcesTest {
    @Test
    fun `light resources match the theme`() = assertMatches("values", LightColors)

    @Test
    fun `dark resources match the theme`() = assertMatches("values-night", DarkColors)

    private fun assertMatches(folder: String, colors: ColorScheme) {
        // Gradle runs the tests of a module from the folder of that module.
        val xml = File("src/main/res/$folder/colors.xml").readText()
        val resources = COLOR.findAll(xml).associate { it.groupValues[1] to it.groupValues[2] }

        assertThat(resources).containsExactly(
            "designsystem_surface",
            colors.surface.toHex(),
            "designsystem_primary",
            colors.primary.toHex(),
        )
    }

    private fun Color.toHex() = "%06X".format(toArgb() and 0xFFFFFF)

    private companion object {
        val COLOR = Regex("""<color name="(\w+)">#(\w{6})</color>""")
    }
}
