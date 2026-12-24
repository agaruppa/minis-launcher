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

    @Test
    fun `palette overrides serialize compactly and parse back to the same model`() {
        val overrides = PaletteOverrides.NONE
            .with("graphite", dark = true, slot = OverrideSlot.CARD, value = "#2a2e35")
            .with("minis", dark = false, slot = OverrideSlot.SCRIM, value = "40")
        assertEquals("graphite.d.card=#2A2E35;minis.l.scrim=40", overrides.serialize())
        assertEquals(overrides, PaletteOverrides.parse(overrides.serialize()))
        assertEquals("#2A2E35", overrides.forPreset("graphite", dark = true).cardContainer?.toHex())
        assertNull(overrides.forPreset("graphite", dark = false).cardContainer)
        assertEquals(40, overrides.forPreset("minis", dark = false).scrimPercent)
        assertTrue(overrides.isModified("graphite", dark = true))
        assertFalse(overrides.isModified("graphite", dark = false))
        assertTrue(overrides.isModified("minis", dark = false))
        assertFalse(overrides.isModified("minis", dark = true))
        assertFalse(overrides.isModified("warm", dark = false))
    }

    @Test
    fun `palette overrides parsing is lenient and normalize returns the canonical string`() {
        val parsed = PaletteOverrides.parse(
            " graphite.d.bg=#101010 ; junk ; minis.x.card=#FFFFFF; warm.l.accent=oops; cool.l.surface=#F3F7FA;",
        )
        assertEquals("cool.l.surface=#F3F7FA;graphite.d.bg=#101010", parsed.serialize())
        assertEquals("minis.l.scrim=80", PaletteOverrides.normalize("minis.l.scrim=999"))
        assertEquals("minis.d.card=#2A2E35", PaletteOverrides.normalize("MINIS.DARK.CARD= #2a2e35 "))
        assertNull(PaletteOverrides.normalize("nonsense"))
        assertNull(PaletteOverrides.normalize(""))
        assertNull(PaletteOverrides.normalize(null))
        assertEquals(PaletteOverrides.NONE, PaletteOverrides.parse(null))
    }

    @Test
    fun `clearing a scheme drops only the picked polarity and an empty override returns to the scheme`() {
        val overrides = PaletteOverrides.NONE
            .with("minis", dark = true, slot = OverrideSlot.ACCENT, value = "#8AB4F8")
            .with("minis", dark = false, slot = OverrideSlot.SURFACE, value = "#FFFFFF")
        assertTrue(overrides.isModified("minis", dark = true))
        assertTrue(overrides.isModified("minis", dark = false))

        val nightCleared = overrides.cleared("minis", dark = true)
        assertFalse(nightCleared.isModified("minis", dark = true))
        assertTrue(nightCleared.isModified("minis", dark = false))
        assertEquals("minis.l.surface=#FFFFFF", nightCleared.serialize())

        val bothCleared = nightCleared.cleared("minis", dark = false)
        assertFalse(bothCleared.isModified("minis", dark = false))
        assertEquals("", bothCleared.serialize())

        // Clearing a scheme that has no overrides leaves the rest untouched.
        val untouched = overrides.cleared("warm", dark = true)
        assertEquals(overrides.serialize(), untouched.serialize())

        val reset = overrides.with("minis", dark = true, slot = OverrideSlot.ACCENT, value = null)
        assertNull(reset.forPreset("minis", dark = true).accent)
        assertFalse(reset.isModified("minis", dark = true))
        assertTrue(reset.isModified("minis", dark = false))
    }

    @Test
    fun `the modified badge of a scheme belongs to one polarity only`() {
        val overrides = PaletteOverrides.NONE
            .with("graphite", dark = true, slot = OverrideSlot.CARD, value = "#2A2E35")
        assertTrue(overrides.isModified("graphite", dark = true))
        assertFalse(overrides.isModified("graphite", dark = false))
        assertFalse(PaletteOverrides.NONE.isModified("graphite", dark = true))
        assertFalse(PaletteOverrides.NONE.isModified("graphite", dark = false))
    }

    @Test
    fun `clearing one polarity keeps the other one and the stored text stays canonical`() {
        val parsed = PaletteOverrides.parse("graphite.d.card=#2A2E35;graphite.l.accent=#3D7FB8")
        assertEquals("graphite.d.card=#2A2E35", parsed.cleared("graphite", dark = false).serialize())
        assertEquals("graphite.l.accent=#3D7FB8", parsed.cleared("graphite", dark = true).serialize())
        assertEquals(parsed, PaletteOverrides.parse(parsed.serialize()))
        assertEquals("", parsed.cleared("graphite", dark = true).cleared("graphite", dark = false).serialize())
    }

    @Test
    fun `apply overrides paints the slots and keeps ink readable`() {
        val base = AppPalettes.GraphiteDark
        val override = PaletteOverride(
            cardContainer = Color(0xFFF0F0F0),
            surface = Color(0xFF20242A),
            background = Color(0xFFEFEFEF),
            accent = Color(0xFF1A56A8),
            scrimPercent = 20,
        )
        val palette = base.applyOverrides(override)
        assertEquals(Color(0xFFEFEFEF), palette.background)
        assertEquals(Color(0xFF20242A), palette.surface)
        assertEquals(Color(0xFF1A56A8), palette.primary)
        assertEquals(Color(0xFFF0F0F0), palette.cardContainer)
        assertEquals(20, palette.scrimPercent)
        assertTrue(palette.onBackground.luminance() < 0.5f)
        assertTrue(palette.onSurface.luminance() > 0.5f)
        assertEquals(base, base.applyOverrides(null))
        assertEquals(base, base.applyOverrides(PaletteOverride()))
    }

    @Test
    fun `sheet colours carry scrim, card ink and a contrast guard for the accent`() {
        val dark = AppPalettes.GraphiteDark
        val darkSheets = dark.toSheetColors()
        assertEquals(0.5f, darkSheets.scrim.alpha, 0.01f)
        assertEquals(dark.onSurface, darkSheets.cardInk)
        val lightCard = dark.applyOverrides(PaletteOverride(cardContainer = Color(0xFFF5F5F5), scrimPercent = 80))
        val lightCardSheets = lightCard.toSheetColors()
        assertTrue(lightCardSheets.cardInk.luminance() < 0.5f)
        assertEquals(0.8f, lightCardSheets.scrim.alpha, 0.01f)
        val invisibleAccent = dark.applyOverrides(
            PaletteOverride(cardContainer = Color(0xFF20242A), accent = Color(0xFF23272D)),
        ).toSheetColors()
        assertEquals(invisibleAccent.cardInk, invisibleAccent.cardAccent)
        assertTrue(contrast(invisibleAccent.cardAccent, invisibleAccent.cardContainer) >= 2.0)
    }

    @Test
    fun `day and night schemes follow the theme mode and the system`() {
        val day = ColorSchemePreset.WARM
        val night = ColorSchemePreset.MIDNIGHT
        assertEquals(
            ResolvedColorScheme(night, dark = true),
            resolveColorScheme(ThemeMode.SYSTEM, day, night, systemDark = true),
        )
        assertEquals(
            ResolvedColorScheme(day, dark = false),
            resolveColorScheme(ThemeMode.SYSTEM, day, night, systemDark = false),
        )
        assertEquals(
            ResolvedColorScheme(night, dark = true),
            resolveColorScheme(ThemeMode.DARK, day, night, systemDark = false),
        )
        assertEquals(
            ResolvedColorScheme(day, dark = false),
            resolveColorScheme(ThemeMode.LIGHT, day, night, systemDark = true),
        )
    }

    @Test
    fun `day and night palettes apply their own overrides only`() {
        val overrides = PaletteOverrides.NONE
            .with("minis", dark = true, slot = OverrideSlot.BACKGROUND, value = "#101014")
            .with("minis", dark = false, slot = OverrideSlot.BACKGROUND, value = "#FAFAFC")
        val custom = CustomColorScheme.DEFAULT
        val night = paletteFor(
            ColorSchemePreset.MINIS,
            custom,
            darkTheme = true,
            overrides = overrides.forPreset("minis", dark = true),
        )
        val day = paletteFor(
            ColorSchemePreset.MINIS,
            custom,
            darkTheme = false,
            overrides = overrides.forPreset("minis", dark = false),
        )
        assertEquals(Color(0xFF101014), night.background)
        assertEquals(Color(0xFFFAFAFC), day.background)
        assertTrue(night.isDark)
        assertFalse(day.isDark)
        val untouched = paletteFor(
            ColorSchemePreset.WARM,
            custom,
            darkTheme = false,
            overrides = overrides.forPreset("warm", dark = false),
        )
        assertEquals(AppPalettes.WarmLight.background, untouched.background)
    }
}
