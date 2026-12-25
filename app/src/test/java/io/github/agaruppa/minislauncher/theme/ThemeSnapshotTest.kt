package io.github.agaruppa.minislauncher.theme

import androidx.compose.ui.graphics.Color
import io.github.agaruppa.minislauncher.ui.theme.ColorSchemePreset
import io.github.agaruppa.minislauncher.ui.theme.CustomColorScheme
import io.github.agaruppa.minislauncher.ui.theme.paletteFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The row the theme provider hands to the weather app: eleven columns in the agreed order,
 * every colour as `#AARRGGBB` (DESIGN.md §8.2).
 */
class ThemeSnapshotTest {

    private val hex = Regex("^#[0-9A-F]{8}$")

    private fun snapshot(textColor: String = "auto"): ThemeSnapshot {
        val palette = paletteFor(
            preset = ColorSchemePreset.GRAPHITE,
            custom = CustomColorScheme.DEFAULT,
            darkTheme = true,
            dynamic = null,
            overrides = null,
            textColor = textColor,
        )
        return ThemeSnapshot(
            preset = ColorSchemePreset.GRAPHITE.id,
            dark = true,
            palette = palette,
            textColorMode = "auto",
        )
    }

    @Test
    fun `columns match the contract`() {
        assertEquals(
            listOf(
                "preset",
                "dark",
                "background",
                "surface",
                "surfaceVariant",
                "primary",
                "onPrimary",
                "cardContainer",
                "textColor",
                "textColorMode",
                "updatedAt",
            ),
            ThemeSnapshot.COLUMNS,
        )
        assertEquals(11, ThemeSnapshot.COLUMNS.size)
    }

    @Test
    fun `row has one value per column and colours are AARRGGBB`() {
        val snapshot = snapshot()
        val row = snapshot.row(updatedAt = 1798197000000L)
        assertEquals(ThemeSnapshot.COLUMNS.size, row.size)
        assertEquals("graphite", row[0])
        assertEquals(1, row[1])
        listOf(2, 3, 4, 5, 6, 7, 8).forEach { index ->
            val value = row[index] as String
            assertTrue("column ${ThemeSnapshot.COLUMNS[index]} is $value", hex.matches(value))
        }
        assertEquals(hexArgb(snapshot.palette.background), row[2])
        assertEquals(hexArgb(snapshot.palette.onSurface), row[8])
        assertEquals("auto", row[9])
        assertEquals(1798197000000L, row[10])
    }

    @Test
    fun `light polarity is reported as zero and the text colour reaches the row`() {
        val palette = paletteFor(ColorSchemePreset.WARM, CustomColorScheme.DEFAULT, false)
        val snapshot = ThemeSnapshot("warm", dark = false, palette = palette, textColorMode = "light")
        val row = snapshot.row(updatedAt = 1L)
        assertEquals(0, row[1])
        assertEquals("light", row[9])
        assertEquals(hexArgb(palette.onSurface), row[8])
    }

    @Test
    fun `hexArgb keeps the alpha channel`() {
        assertEquals("#FF000000", hexArgb(Color(0xFF000000)))
        assertEquals("#80FF0000", hexArgb(Color(0x80FF0000)))
        assertEquals("#00FFFFFF", hexArgb(Color(0x00FFFFFF)))
    }
}
