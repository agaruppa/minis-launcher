package io.github.agaruppa.minislauncher.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import io.github.agaruppa.minislauncher.util.ThemeMode
import io.github.agaruppa.minislauncher.util.WallpaperBackground
import io.github.agaruppa.minislauncher.util.isSafeFileName
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/** Pure-JVM tests of the colour scheme model: parsing, serialisation, derivation and contrast. */
class AppColorSchemeTest {

    private fun contrast(a: Color, b: Color): Double {
        val la = a.luminance().toDouble() + 0.05
        val lb = b.luminance().toDouble() + 0.05
        return max(la, lb) / min(la, lb)
    }

    @Test
    fun `hex parses in every accepted shape and rejects garbage`() {
        assertEquals(Color(0xFF141318), parseHexColor("#141318"))
        assertEquals(Color(0xFF141318), parseHexColor("141318"))
        assertEquals(Color(0xFF141318), parseHexColor(" #141318 "))
        assertEquals(Color(0xFF141318), parseHexColor("#FF141318"))
        assertNull(parseHexColor(""))
        assertNull(parseHexColor(null))
        assertNull(parseHexColor("#12345"))
        assertNull(parseHexColor("not a colour"))
        assertNull(parseHexColor("#GGGGGG"))
    }

    @Test
    fun `colour to hex keeps six digits`() {
        assertEquals("#141318", Color(0xFF141318).toHex())
        assertEquals("#FFFFFF", Color.White.toHex())
        assertEquals("#000000", Color.Black.toHex())
    }

    @Test
    fun `desktop colour is normalised or dropped`() {
        assertEquals("#141318", normalizeDesktopColorHex("141318"))
        assertEquals("#AABBCC", normalizeDesktopColorHex("#ffaabbcc"))
        assertNull(normalizeDesktopColorHex("oops"))
        assertNull(normalizeDesktopColorHex(null))
    }

    @Test
    fun `custom scheme round trips through its serialised form`() {
        val scheme = CustomColorScheme(Color(0xFF101820), Color(0xFF7CC4E8))
        val serialized = scheme.serialize()
        assertEquals("#101820:#7CC4E8", serialized)
        val parsed = CustomColorScheme.parse(serialized)
        assertEquals(scheme, parsed)
        assertEquals(serialized, parsed.serialize())
    }

    @Test
    fun `custom scheme parse is lenient and never crashes`() {
        assertEquals(CustomColorScheme.DEFAULT, CustomColorScheme.parse(null))
        assertEquals(CustomColorScheme.DEFAULT, CustomColorScheme.parse(""))
        // Only the background: the accent falls back to the default one.
        val backgroundOnly = CustomColorScheme.parse("#FBF7F2")
        assertEquals(Color(0xFFFBF7F2), backgroundOnly.background)
        assertEquals(CustomColorScheme.DEFAULT.accent, backgroundOnly.accent)
        // Unreadable parts fall back to the default scheme.
        assertEquals(CustomColorScheme.DEFAULT, CustomColorScheme.parse("zzz:qqq"))
        // Legacy separators are still understood.
        assertEquals("#141318:#D0BCFF", CustomColorScheme.normalize("#141318|#D0BCFF"))
        assertNull(CustomColorScheme.normalize("zzz:qqq"))
        assertNull(CustomColorScheme.normalize(null))
    }

    @Test
    fun `presets have unique ids and Minis is the default`() {
        val ids = ColorSchemePreset.entries.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
        assertEquals(ColorSchemePreset.MINIS, ColorSchemePreset.DEFAULT)
        assertEquals(ColorSchemePreset.MINIS, ColorSchemePreset.entries.first())
        assertEquals(ColorSchemePreset.MINIS, ColorSchemePreset.fromId(null))
        assertEquals(ColorSchemePreset.MINIS, ColorSchemePreset.fromId("nope"))
        ColorSchemePreset.entries.forEach { preset ->
            assertEquals(preset, ColorSchemePreset.fromId(preset.id))
            assertTrue("label of ${preset.id}", preset.labelRes != 0)
        }
        assertTrue("at least six presets", ColorSchemePreset.entries.size >= 6)
    }

    @Test
    fun `Minis dark is the measured almost black violet background`() {
        val palette = AppPalettes.MinisDark
        assertTrue(palette.isDark)
        assertEquals("#141318", palette.background.toHex())
        assertEquals("#1D1B20", palette.surface.toHex())
        assertEquals("#D0BCFF", palette.primary.toHex())
        assertEquals("#E6E0E9", palette.onBackground.toHex())
        // Labels on the desktop background must stay readable.
        assertTrue(
            "ink contrast on the Minis background",
            contrast(palette.onBackground, palette.background) >= 7.0,
        )
        assertTrue(
            "accent contrast on the Minis background",
            contrast(palette.primary, palette.background) >= 4.5,
        )
    }

    @Test
    fun `every preset keeps its own ink readable on its own background`() {
        ColorSchemePreset.entries
            .filter { it != ColorSchemePreset.DYNAMIC && it != ColorSchemePreset.CUSTOM }
            .forEach { preset ->
                listOf(AppPalettes.dark(preset), AppPalettes.light(preset)).forEach { palette ->
                    assertTrue(
                        "ink on background of ${preset.id} (dark=${palette.isDark})",
                        contrast(palette.onBackground, palette.background) >= 4.5,
                    )
                    assertTrue(
                        "ink on surface of ${preset.id} (dark=${palette.isDark})",
                        contrast(palette.onSurface, palette.surface) >= 4.5,
                    )
                    assertTrue(
                        "onPrimary on primary of ${preset.id} (dark=${palette.isDark})",
                        contrast(palette.onPrimary, palette.primary) >= 3.0,
                    )
                }
            }
    }

    @Test
    fun `palette follows the theme mode and the preset polarity`() {
        // Dark theme always wins.
        assertEquals(
            AppPalettes.MinisDark,
            paletteFor(ColorSchemePreset.MINIS, CustomColorScheme.DEFAULT, darkTheme = true),
        )
        // With "System" a light scheme stays light, the Minis scheme stays dark.
        assertFalse(isDarkPalette(ThemeMode.SYSTEM, ColorSchemePreset.WARM, systemDark = true))
        assertTrue(isDarkPalette(ThemeMode.SYSTEM, ColorSchemePreset.MINIS, systemDark = false))
        assertFalse(isDarkPalette(ThemeMode.SYSTEM, ColorSchemePreset.COOL, systemDark = true))
        // Explicit theme modes override the preset polarity.
        assertTrue(isDarkPalette(ThemeMode.DARK, ColorSchemePreset.WARM, systemDark = false))
        assertFalse(isDarkPalette(ThemeMode.LIGHT, ColorSchemePreset.MINIS, systemDark = true))
        // Dynamic and custom follow the system, the wallpaper and the owner's background decide.
        assertEquals(
            isDarkPalette(ThemeMode.SYSTEM, ColorSchemePreset.DYNAMIC, systemDark = true),
            true,
        )
        assertEquals(
            isDarkPalette(ThemeMode.SYSTEM, ColorSchemePreset.DYNAMIC, systemDark = false),
            false,
        )
        assertEquals(
            AppPalettes.WarmLight,
            paletteFor(
                ColorSchemePreset.WARM,
                CustomColorScheme.DEFAULT,
                darkTheme = isDarkPalette(ThemeMode.SYSTEM, ColorSchemePreset.WARM, systemDark = true),
            ),
        )
    }

    @Test
    fun `dynamic preset falls back to Minis before Android 12`() {
        assertEquals(
            AppPalettes.MinisDark,
            paletteFor(ColorSchemePreset.DYNAMIC, CustomColorScheme.DEFAULT, darkTheme = true),
        )
        assertEquals(
            AppPalettes.MinisLight,
            paletteFor(ColorSchemePreset.DYNAMIC, CustomColorScheme.DEFAULT, darkTheme = false),
        )
        val dynamic = AppPalettes.MidnightDark
        assertEquals(
            dynamic,
            paletteFor(ColorSchemePreset.DYNAMIC, CustomColorScheme.DEFAULT, true, dynamic),
        )
    }

    @Test
    fun `custom scheme derives surfaces and polarity from the background`() {
        val dark = CustomColorScheme(Color(0xFF101820), Color(0xFF7CC4E8)).toPalette()
        assertTrue(dark.isDark)
        assertEquals(Color(0xFF101820), dark.background)
        assertEquals(Color(0xFF7CC4E8), dark.primary)
        assertTrue("surface is lighter than the background", dark.surface.luminance() > dark.background.luminance())
        assertTrue("ink is readable", contrast(dark.onBackground, dark.background) >= 7.0)
        assertTrue("accent is readable", contrast(dark.primary, dark.background) >= 4.5)

        val light = CustomColorScheme(Color(0xFFFBF7F2), Color(0xFFA2561E)).toPalette()
        assertFalse(light.isDark)
        assertEquals(Color(0xFFFBF7F2), light.background)
        assertTrue("surface is darker than the background", light.surface.luminance() < light.background.luminance())
        assertTrue("ink is readable", contrast(light.onBackground, light.background) >= 7.0)
        assertTrue("accent is readable", contrast(light.primary, light.background) >= 4.5)
        // A custom scheme ignores the theme mode: its own background decides.
        assertEquals(
            dark,
            paletteFor(ColorSchemePreset.CUSTOM, CustomColorScheme(Color(0xFF101820), Color(0xFF7CC4E8)), false),
        )
    }

    @Test
    fun `overlay text and cards follow the palette`() {
        val darkText = AppPalettes.MinisDark.toOverlayTextColors(darkText = false)
        assertEquals(AppPalettes.MinisDark.onBackground, darkText.text)
        assertFalse(darkText.isDarkText)
        val lightText = AppPalettes.WarmLight.toOverlayTextColors(darkText = true)
        assertEquals(AppPalettes.WarmLight.onBackground, lightText.text)
        assertTrue(lightText.isDarkText)
        // Dark ink over a light wallpaper inside a dark palette keeps the old white-free look.
        val forced = AppPalettes.MinisDark.toOverlayTextColors(darkText = true)
        assertTrue(forced.isDarkText)
        assertTrue(forced.text.luminance() < 0.5f)
    }

    @Test
    fun `sheets and the material scheme come from the palette`() {
        val palette = AppPalettes.MinisDark
        val sheets = palette.toSheetColors()
        assertFalse(sheets.isLight)
        assertEquals(palette.onSurface, sheets.ink)
        assertEquals(palette.primary, sheets.cardAccent)
        val material = palette.toMaterialColorScheme()
        assertEquals(palette.background, material.background)
        assertEquals(palette.surface, material.surface)
        assertEquals(palette.primary, material.primary)
        assertEquals(palette.onSurface, material.onSurface)
        assertEquals(palette.danger, material.error)
        val light = AppPalettes.WarmLight.toMaterialColorScheme()
        assertEquals(AppPalettes.WarmLight.background, light.background)
        assertEquals(AppPalettes.WarmLight.primary, light.primary)
    }

    @Test
    fun `wallpaper modes parse and unknown values fall back to the system wallpaper`() {
        assertEquals(WallpaperBackground.SYSTEM, WallpaperBackground.DEFAULT)
        WallpaperBackground.entries.forEach { mode ->
            assertEquals(mode, WallpaperBackground.fromId(mode.id))
        }
        assertEquals(WallpaperBackground.SYSTEM, WallpaperBackground.fromId(null))
        assertEquals(WallpaperBackground.SYSTEM, WallpaperBackground.fromId("video"))
    }

    @Test
    fun `only plain file names are accepted for the stored picture`() {
        assertTrue("desktop.jpg".isSafeFileName())
        assertTrue("my_picture-2.png".isSafeFileName())
        assertFalse("../secret".isSafeFileName())
        assertFalse("a/b.jpg".isSafeFileName())
        assertFalse("a\\b.jpg".isSafeFileName())
        assertFalse(".hidden".isSafeFileName())
        assertFalse("".isSafeFileName())
        assertFalse("x".repeat(65).isSafeFileName())
        assertNotNull(CustomColorScheme.normalize("#141318:#D0BCFF"))
    }
}
