package io.github.agaruppa.minislauncher.ui.theme

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The text colour setting: stored forms, the segment it belongs to and how it paints a palette. */
class TextColorChoiceTest {

    @Test
    fun `stored forms are auto light dark or a hex colour`() {
        assertEquals("auto", TextColorChoice.normalize("auto"))
        assertEquals("auto", TextColorChoice.normalize(" AUTO "))
        assertEquals("light", TextColorChoice.normalize("light"))
        assertEquals("dark", TextColorChoice.normalize("Dark"))
        assertEquals("#AABBCC", TextColorChoice.normalize("#aabbcc"))
        assertEquals("#AABBCC", TextColorChoice.normalize("AABBCC"))
        assertEquals("#AABBCC", TextColorChoice.normalize("#FFAABBCC"))
        // Unreadable values never reach the prefs or a backup.
        assertNull(TextColorChoice.normalize(null))
        assertNull(TextColorChoice.normalize(""))
        assertNull(TextColorChoice.normalize("custom"))
        assertNull(TextColorChoice.normalize("#12345"))
        assertNull(TextColorChoice.normalize("not a colour"))
    }

    @Test
    fun `mode names the segment of the settings control`() {
        assertEquals(TextColorChoice.AUTO, TextColorChoice.modeOf(null))
        assertEquals(TextColorChoice.AUTO, TextColorChoice.modeOf("auto"))
        assertEquals(TextColorChoice.AUTO, TextColorChoice.modeOf("garbage"))
        assertEquals(TextColorChoice.LIGHT, TextColorChoice.modeOf("light"))
        assertEquals(TextColorChoice.DARK, TextColorChoice.modeOf("dark"))
        assertEquals(TextColorChoice.CUSTOM, TextColorChoice.modeOf("#7CC4E8"))
        // "custom" itself is never stored, so it reads back as the default choice.
        assertEquals(TextColorChoice.AUTO, TextColorChoice.modeOf("custom"))
    }

    @Test
    fun `auto keeps the scheme ink and the two presets force their own`() {
        val base = AppPalettes.MinisDark
        assertEquals(base, base.withTextColor(null))
        assertEquals(base, base.withTextColor("auto"))
        assertEquals(base, base.withTextColor("garbage"))

        val light = base.withTextColor("light")
        assertEquals(parseHexColor(TEXT_COLOR_LIGHT_HEX), light.onSurface)
        assertEquals(light.onSurface, light.onBackground)
        assertEquals(TEXT_COLOR_DIM_ALPHA, light.onSurfaceVariant.alpha, 0.005f)
        // Everything that is not ink stays exactly as the scheme painted it.
        assertEquals(base.background, light.background)
        assertEquals(base.primary, light.primary)

        val dark = AppPalettes.MinisLight.withTextColor("dark")
        assertEquals(parseHexColor(TEXT_COLOR_DARK_HEX), dark.onSurface)
    }

    @Test
    fun `own colour paints the ink and paletteFor applies it last`() {
        val custom = "#7CC4E8"
        val palette = paletteFor(
            preset = ColorSchemePreset.MINIS,
            custom = CustomColorScheme.DEFAULT,
            darkTheme = true,
            dynamic = null,
            overrides = PaletteOverride.NONE,
            textColor = custom,
        )
        assertEquals(Color(0xFF7CC4E8), palette.onSurface)
        assertEquals(Color(0xFF7CC4E8), palette.onBackground)

        // Without the argument the palette is exactly the one the launcher had before.
        val untouched = paletteFor(ColorSchemePreset.MINIS, CustomColorScheme.DEFAULT, true)
        assertNotEquals(palette.onSurface, untouched.onSurface)
        assertTrue(untouched.onSurface == AppPalettes.MinisDark.onSurface)
    }

    @Test
    fun `the light and dark inks are held to the save threshold like an own colour`() {
        val lightInk = textColorInk(TextColorChoice.LIGHT.id)!!
        val darkInk = textColorInk(TextColorChoice.DARK.id)!!
        // Light ink on a light scheme and dark ink on a dark one would be invisible, so the
        // settings control refuses them by the same threshold it uses for an own hex.
        assertTrue(
            contrastRatio(lightInk, AppPalettes.WarmLight.background) < MIN_TEXT_COLOR_SAVE_CONTRAST,
        )
        assertTrue(
            contrastRatio(darkInk, AppPalettes.MinisDark.background) < MIN_TEXT_COLOR_SAVE_CONTRAST,
        )
        // On the schemes they are meant for they pass.
        assertTrue(
            contrastRatio(lightInk, AppPalettes.MinisDark.background) >= MIN_TEXT_COLOR_SAVE_CONTRAST,
        )
        assertTrue(
            contrastRatio(darkInk, AppPalettes.WarmLight.background) >= MIN_TEXT_COLOR_SAVE_CONTRAST,
        )
    }

    @Test
    fun `normalize is what the backup carries`() {
        // The backup's Choice setting stores exactly what normalize returns, so a value that
        // normalizes to null is dropped on restore instead of poisoning the prefs.
        assertEquals("#AABBCC", TextColorChoice.normalize("#aabbcc"))
        assertEquals("dark", TextColorChoice.normalize("dark"))
        assertEquals(null, TextColorChoice.normalize("custom"))
    }

    @Test
    fun `home text color overrides overlay text independently of wallpaper and theme polarity`() {
        val darkScheme = AppPalettes.MinisDark
        // AUTO preserves existing wallpaper polarity behavior
        val autoOnDarkWall = darkScheme.toOverlayTextColors(darkText = false, homeTextColor = TextColorChoice.AUTO.id)
        assertEquals(false, autoOnDarkWall.isDarkText)
        val autoOnLightWall = darkScheme.toOverlayTextColors(darkText = true, homeTextColor = TextColorChoice.AUTO.id)
        assertEquals(true, autoOnLightWall.isDarkText)

        // DARK works even on a dark theme / dark wallpaper flag
        val forcedDark = darkScheme.toOverlayTextColors(darkText = false, homeTextColor = TextColorChoice.DARK.id)
        assertEquals(textColorInk(TextColorChoice.DARK.id), forcedDark.text)
        assertEquals(true, forcedDark.isDarkText)

        // LIGHT works even on a light theme / light wallpaper flag
        val forcedLight = AppPalettes.WarmLight.toOverlayTextColors(darkText = true, homeTextColor = TextColorChoice.LIGHT.id)
        assertEquals(textColorInk(TextColorChoice.LIGHT.id), forcedLight.text)
        assertEquals(false, forcedLight.isDarkText)

        // Custom HEX picks exact ink and chooses shadow polarity by luminance
        val gold = darkScheme.toOverlayTextColors(darkText = true, homeTextColor = "#FFD54F")
        assertEquals(Color(0xFFFFD54F), gold.text)
        assertEquals(false, gold.isDarkText)

        val navy = darkScheme.toOverlayTextColors(darkText = false, homeTextColor = "#14121A")
        assertEquals(Color(0xFF14121A), navy.text)
        assertEquals(true, navy.isDarkText)
    }
}
