package io.github.agaruppa.minislauncher.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * The clock digits and the corner button must follow the colour scheme picked in
 * Settings → Colors: these tests pin the palette functions they read and guard the two
 * composables against a fixed "magic" colour creeping back in.
 */
class ClockAndButtonPaletteTest {

    private fun everyPalette(): List<Pair<String, AppPalette>> = buildList {
        ColorSchemePreset.entries.forEach { preset ->
            add("${preset.id}-dark" to AppPalettes.dark(preset))
            add("${preset.id}-light" to AppPalettes.light(preset))
        }
        add("custom" to paletteFromColors(Color(0xFF101820), Color(0xFF7CC4E8)))
        add("custom-light" to paletteFromColors(Color(0xFFFBF7F2), Color(0xFFA2561E)))
    }

    @Test
    fun `clock digits take the accent of every palette`() {
        everyPalette().forEach { (name, palette) ->
            val colors = clockColorsFor(palette)
            assertEquals("$name: clock accent", clockAccentFor(palette), colors.primary)
            assertEquals("$name: clock accent is the palette accent", palette.primary, colors.primary)
        }
    }

    @Test
    fun `changing the accent changes the clock`() {
        val base = AppPalettes.GraphiteDark
        val violet = base.copy(primary = Color(0xFFD0BCFF))
        val amber = base.copy(primary = Color(0xFFF0B27A))
        assertEquals(Color(0xFFD0BCFF), clockColorsFor(violet).primary)
        assertEquals(Color(0xFFF0B27A), clockColorsFor(amber).primary)
        assertNotEquals(clockColorsFor(violet).primary, clockColorsFor(amber).primary)
        assertNotEquals(clockColorsFor(violet).secondary, clockColorsFor(amber).secondary)
    }

    @Test
    fun `minutes are a softened accent, never the old fixed orange`() {
        everyPalette().forEach { (name, palette) ->
            val colors = clockColorsFor(palette)
            assertNotEquals("$name: minutes differ from hours", colors.primary, colors.secondary)
            // Softened towards the palette ink: the minutes stay inside the accent/ink range.
            val low = minOf(colors.primary.luminance(), palette.onBackground.luminance())
            val high = maxOf(colors.primary.luminance(), palette.onBackground.luminance())
            val mid = colors.secondary.luminance()
            assertTrue("$name: minutes sit between accent and ink", mid in (low - 0.001f)..(high + 0.001f))
        }
        val legacy = listOf(
            Color(0xFFF08A24), // ClockOrangeDark
            Color(0xFFC25E00), // ClockOrangeLight
            Color(0xFFFFDCC0), // NiagaraOrangePeach
        )
        everyPalette().forEach { (name, palette) ->
            val colors = clockColorsFor(palette)
            assertFalse("$name: no legacy orange", colors.primary in legacy)
        }
    }

    @Test
    fun `an accent that vanishes into the background falls back to the palette ink`() {
        val invisible = AppPalettes.MinisDark.copy(primary = AppPalettes.MinisDark.background)
        assertEquals(AppPalettes.MinisDark.onBackground, clockAccentFor(invisible))
        assertEquals(AppPalettes.MinisDark.onBackground, clockColorsFor(invisible).primary)
    }

    @Test
    fun `every built-in accent stays readable enough to paint the clock`() {
        everyPalette().forEach { (name, palette) ->
            val gap = kotlin.math.abs(palette.primary.luminance() - palette.background.luminance())
            assertTrue(
                "$name: accent contrast $gap is below $MIN_CLOCK_ACCENT_CONTRAST",
                gap >= MIN_CLOCK_ACCENT_CONTRAST,
            )
            assertEquals("$name: accent kept as is", palette.primary, clockAccentFor(palette))
        }
    }

    @Test
    fun `corner button paints the accent with the palette ink on it`() {
        // NiagaraButton: fill = palette.primary, content = palette.onPrimary.
        val legacyOrange = Color(0xFFE8A25F)
        everyPalette().forEach { (name, palette) ->
            assertNotEquals("$name: button is not the fixed orange", legacyOrange, palette.primary)
            assertNotEquals("$name: button ink differs from fill", palette.primary, palette.onPrimary)
        }
        // Two different accents give two different button fills.
        val violet = AppPalettes.MinisDark.copy(primary = Color(0xFFD0BCFF))
        val amber = AppPalettes.MinisDark.copy(primary = Color(0xFFF0B27A))
        assertNotEquals(violet.primary, amber.primary)
    }

    private fun source(fileName: String): File {
        var dir: File? = File(System.getProperty("user.dir") ?: ".").absoluteFile
        repeat(5) {
            val candidate = File(dir, "app/src/main/java/io/github/agaruppa/minislauncher/ui/components/$fileName")
            if (candidate.isFile) return candidate
            val flat = File(dir, "src/main/java/io/github/agaruppa/minislauncher/ui/components/$fileName")
            if (flat.isFile) return flat
            dir = dir?.parentFile
        }
        throw AssertionError("source of $fileName not found from ${System.getProperty("user.dir")}")
    }

    @Test
    fun `clock header has no magic colours and reads the palette`() {
        val text = source("ClockBatteryHeader.kt").readText()
        assertTrue("clock must read the palette", text.contains("LocalAppPalette.current"))
        assertTrue("clock must derive its colour from the palette", text.contains("clockColorsFor("))
        assertFalse("no hard-coded ARGB in the clock", text.contains("Color(0x"))
        assertFalse("no Niagara orange in the clock", text.contains("NiagaraOrange"))
        assertFalse("no fixed clock orange", text.contains("ClockOrange"))
    }

    @Test
    fun `corner button has no magic colours and reads the palette`() {
        val text = source("NiagaraButton.kt").readText()
        assertTrue("button must read the palette", text.contains("LocalAppPalette.current"))
        assertTrue("button fill is the accent", text.contains(".background(palette.primary)"))
        assertTrue("button ink is onPrimary", text.contains("palette.onPrimary"))
        assertFalse("no hard-coded ARGB in the button", text.contains("Color(0x"))
        assertFalse("no Niagara orange in the button", text.contains("NiagaraOrange"))
        assertFalse("no literal white in the button", text.contains("Color.White"))
    }
}
