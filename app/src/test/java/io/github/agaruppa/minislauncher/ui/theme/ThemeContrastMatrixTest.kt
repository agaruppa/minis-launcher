package io.github.agaruppa.minislauncher.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import io.github.agaruppa.minislauncher.theme.ThemeSnapshot
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Contrast matrix of every pair the launcher paints: a filled control and the content on it, a
 * surface and its ink. It runs over every built-in scheme, both polarities, every text-colour
 * mode (auto, the two presets and an own colour) and the owner's overrides, because the white
 * pill with white text on the "Home widgets" sheet came from a pair nobody had checked: the pill
 * was filled with [SheetColors.ink] while its content was the accent ink of another colour.
 *
 * Limits are the WCAG ones: 4.5 for text, 3.0 for icons and large marks.
 */
class ThemeContrastMatrixTest {

    private val textModes: List<Pair<String, String?>> = listOf(
        "auto" to "auto",
        "light" to "light",
        "dark" to "dark",
        "own-light" to "#7CC4E8",
        "own-mid" to "#8A8A8A",
        "own-dark" to "#1A2330",
    )

    /** Every palette the launcher can paint: schemes × polarity × text colour × overrides. */
    private fun everyPalette(): List<Pair<String, AppPalette>> = buildList {
        ColorSchemePreset.entries.forEach { preset ->
            listOf(true, false).forEach { dark ->
                textModes.forEach { (modeName, mode) ->
                    add(
                        "${preset.id}-${if (dark) "dark" else "light"}-$modeName" to paletteFor(
                            preset = preset,
                            custom = CustomColorScheme.DEFAULT,
                            darkTheme = dark,
                            dynamic = null,
                            overrides = PaletteOverride.NONE,
                            textColor = mode,
                        ),
                    )
                }
            }
        }
        // Owner's own background + accent, including the hostile combinations.
        customSchemes().forEach { (name, scheme) ->
            textModes.forEach { (modeName, mode) ->
                add(
                    "custom-$name-$modeName" to paletteFor(
                        preset = ColorSchemePreset.CUSTOM,
                        custom = scheme,
                        darkTheme = scheme.background.luminance() < 0.5f,
                        dynamic = null,
                        overrides = PaletteOverride.NONE,
                        textColor = mode,
                    ),
                )
            }
        }
        // Owner's overrides on top of a built-in scheme.
        overrides().forEach { (name, case) ->
            val (preset, dark, override) = case
            textModes.forEach { (modeName, mode) ->
                add(
                    "override-$name-$modeName" to paletteFor(
                        preset = preset,
                        custom = CustomColorScheme.DEFAULT,
                        darkTheme = dark,
                        dynamic = null,
                        overrides = override,
                        textColor = mode,
                    ),
                )
            }
        }
    }

    private fun customSchemes(): List<Pair<String, CustomColorScheme>> = listOf(
        "dark-bg-dark-accent" to CustomColorScheme(Color(0xFF141318), Color(0xFF1E2A5A)),
        "dark-bg-light-accent" to CustomColorScheme(Color(0xFF141318), Color(0xFFD0BCFF)),
        "dark-bg-mid-accent" to CustomColorScheme(Color(0xFF141318), Color(0xFF808080)),
        "light-bg-light-accent" to CustomColorScheme(Color(0xFFFBF7F2), Color(0xFFF3F1F6)),
        "light-bg-dark-accent" to CustomColorScheme(Color(0xFFFBF7F2), Color(0xFFA2561E)),
        "light-bg-mid-accent" to CustomColorScheme(Color(0xFFFBF7F2), Color(0xFF9A9A9A)),
        "mid-grey-bg" to CustomColorScheme(Color(0xFF808080), Color(0xFF7F7F7F)),
    )

    private fun overrides(): List<Pair<String, Triple<ColorSchemePreset, Boolean, PaletteOverride>>> = listOf(
        "dark-accent" to Triple(
            ColorSchemePreset.MINIS,
            true,
            PaletteOverride(accent = Color(0xFF1E2A5A)),
        ),
        "light-accent-on-dark" to Triple(
            ColorSchemePreset.GRAPHITE,
            true,
            PaletteOverride(accent = Color(0xFFF0F0F0)),
        ),
        "light-background-on-dark" to Triple(
            ColorSchemePreset.GRAPHITE,
            true,
            PaletteOverride(background = Color(0xFFEFEFEF)),
        ),
        "light-surface-on-dark" to Triple(
            ColorSchemePreset.MIDNIGHT,
            true,
            PaletteOverride(surface = Color(0xFFF5F5F5)),
        ),
        "dark-background-on-light" to Triple(
            ColorSchemePreset.WARM,
            false,
            PaletteOverride(background = Color(0xFF16171A)),
        ),
        "light-card-on-dark" to Triple(
            ColorSchemePreset.OLED,
            true,
            PaletteOverride(cardContainer = Color(0xFFF5F5F5), scrimPercent = 70),
        ),
    )

    /** The sheet container as the eye sees it: translucent on dark palettes, over the window. */
    private fun sheetBackdrop(palette: AppPalette): Color =
        palette.sheetContainer.compositeOverOpaque(
            if (palette.isDark) palette.background else palette.surfaceVariant,
        )

    private fun assertContrast(name: String, label: String, fg: Color, bg: Color, limit: Float) {
        val ratio = contrastRatio(fg.compositeOverOpaque(bg), bg)
        assertTrue(
            "$name: $label contrast ${"%.2f".format(ratio)} is below $limit " +
                "(fg=${fg.toHex()} bg=${bg.toHex()})",
            ratio >= limit,
        )
    }

    @Test
    fun `pills and buttons keep their content readable on every palette`() {
        everyPalette().forEach { (name, palette) ->
            val sheets = palette.toSheetColors()
            // SheetInk-filled pills (AddToFolder, EditFolder, FolderPopup, EditWidgets,
            // EditQuickChips, SchedulePickers): fill = ink, content = onInk.
            assertContrast(name, "onInk on ink pill", sheets.onInk, sheets.ink, MIN_TEXT_CONTRAST)
            // The accent-filled controls (SegmentButton, Switch, corner button): fill = primary,
            // content = onPrimary. The built-in presets keep their designed accent ink (graphite
            // light reaches 4.26), the painted Material scheme is guarded to the full 4.5 below.
            assertContrast(name, "onPrimary on primary (palette)", palette.onPrimary, palette.primary, MIN_ICON_CONTRAST)
        }
    }

    @Test
    fun `sheet ink reads on the container the dialog surface and the well`() {
        everyPalette().forEach { (name, palette) ->
            val sheets = palette.toSheetColors()
            val backdrop = sheetBackdrop(palette)
            assertContrast(name, "ink on sheet container", sheets.ink, backdrop, MIN_TEXT_CONTRAST)
            assertContrast(name, "ink on sheet surface", sheets.ink, sheets.surface, MIN_TEXT_CONTRAST)
            assertContrast(name, "ink on well", sheets.ink, sheets.well.compositeOverOpaque(backdrop), MIN_TEXT_CONTRAST)
            assertContrast(name, "accent label on container", sheets.accent, backdrop, MIN_TEXT_CONTRAST)
            assertContrast(name, "accent label on surface", sheets.accent, sheets.surface, MIN_TEXT_CONTRAST)
            // Destructive actions are icons and labels: icons need 3.0, text reads better.
            assertContrast(name, "danger on container", sheets.danger, backdrop, MIN_ICON_CONTRAST)
            assertContrast(name, "card ink on card", sheets.cardInk, sheets.cardContainer, MIN_TEXT_CONTRAST)
            assertContrast(name, "card accent on card", sheets.cardAccent, sheets.cardContainer, MIN_TEXT_CONTRAST)
        }
    }

    @Test
    fun `material inks read on every surface they are painted on`() {
        everyPalette().forEach { (name, palette) ->
            val scheme = palette.toMaterialColorScheme()
            assertContrast(name, "onSurface on surface", scheme.onSurface, scheme.surface, MIN_TEXT_CONTRAST)
            assertContrast(name, "onBackground on background", scheme.onBackground, scheme.background, MIN_TEXT_CONTRAST)
            assertContrast(name, "onSurface on surfaceVariant", scheme.onSurface, scheme.surfaceVariant, MIN_TEXT_CONTRAST)
            assertContrast(
                name,
                "onSurfaceVariant on surfaceVariant",
                scheme.onSurfaceVariant,
                scheme.surfaceVariant,
                MIN_TEXT_CONTRAST,
            )
            assertContrast(
                name,
                "onSurfaceVariant on surface",
                scheme.onSurfaceVariant,
                scheme.surface,
                MIN_TEXT_CONTRAST,
            )
            assertContrast(name, "onPrimary on primary", scheme.onPrimary, scheme.primary, MIN_TEXT_CONTRAST)
            assertContrast(
                name,
                "onPrimaryContainer on primaryContainer",
                scheme.onPrimaryContainer,
                scheme.primaryContainer,
                MIN_TEXT_CONTRAST,
            )
            assertContrast(
                name,
                "onSecondaryContainer on secondaryContainer",
                scheme.onSecondaryContainer,
                scheme.secondaryContainer,
                MIN_TEXT_CONTRAST,
            )
            assertContrast(name, "onError on error", scheme.onError, scheme.error, MIN_ICON_CONTRAST)
            assertContrast(name, "error on surface", scheme.error, scheme.surface, MIN_TEXT_CONTRAST)
        }
    }

    @Test
    fun `the theme export keeps the fields the weather app reads`() {
        // Same eleven columns, same order, and the text colour it reports is the one on screen.
        val expected = listOf(
            "preset", "dark", "background", "surface", "surfaceVariant", "primary", "onPrimary",
            "cardContainer", "textColor", "textColorMode", "updatedAt",
        )
        assertTrue(ThemeSnapshot.COLUMNS == expected)

        val palette = paletteFor(
            preset = ColorSchemePreset.MINIS,
            custom = CustomColorScheme.DEFAULT,
            darkTheme = true,
            dynamic = null,
            overrides = PaletteOverride.NONE,
            textColor = "dark",
        )
        // The export reports the colours the owner picked, verbatim: the weather app reads the
        // raw text colour, even when the launcher refuses to paint it (see the fallback test).
        assertTrue(palette.onSurface == Color(0xFF14121A))
        // What the launcher paints on that same palette is the guarded ink and it reads.
        assertContrast(
            "export",
            "painted sheet ink on exported background",
            palette.toSheetColors().ink,
            palette.background,
            MIN_TEXT_CONTRAST,
        )
        assertContrast(
            "export",
            "painted onPrimary on exported primary",
            palette.toMaterialColorScheme().onPrimary,
            palette.primary,
            MIN_TEXT_CONTRAST,
        )
    }

    @Test
    fun `a light ink on a light scheme and a dark ink on a dark one are not painted`() {
        // The owner's choice stays in the palette (it is what the theme export reports), but a
        // light ink on a light scheme and a dark ink on a dark one are never painted: sheets,
        // dialogs and Material widgets get the ink that reads instead.
        val lightOnLight = AppPalettes.MinisLight.withTextColor("light")
        assertTrue(lightOnLight.onSurface == textColorInk("light"))
        val sheets = lightOnLight.toSheetColors()
        assertContrast("light-on-light", "sheet ink", sheets.ink, sheets.container, MIN_TEXT_CONTRAST)
        assertContrast("light-on-light", "onInk", sheets.onInk, sheets.ink, MIN_TEXT_CONTRAST)
        val scheme = lightOnLight.toMaterialColorScheme()
        assertContrast("light-on-light", "onSurface", scheme.onSurface, scheme.surface, MIN_TEXT_CONTRAST)

        val darkOnDark = AppPalettes.MinisDark.withTextColor("dark")
        assertTrue(darkOnDark.onSurface == textColorInk("dark"))
        val darkSheets = darkOnDark.toSheetColors()
        assertContrast("dark-on-dark", "sheet ink", darkSheets.ink, darkSheets.container, MIN_TEXT_CONTRAST)
        assertContrast("dark-on-dark", "onInk", darkSheets.onInk, darkSheets.ink, MIN_TEXT_CONTRAST)
        val darkScheme = darkOnDark.toMaterialColorScheme()
        assertContrast("dark-on-dark", "onSurface", darkScheme.onSurface, darkScheme.surface, MIN_TEXT_CONTRAST)

        // An ink that does read is still the owner's own, untouched.
        val custom = AppPalettes.MinisDark.withTextColor("#7CC4E8")
        assertTrue(custom.onSurface == Color(0xFF7CC4E8))
        assertTrue(custom.toSheetColors().ink == Color(0xFF7CC4E8))
    }

    @Test
    fun `the reported defect - a light pill on a dark scheme keeps readable text`() {
        // Dark scheme with an accent that is dark: the pill is filled with the light sheet ink,
        // its content used to be onPrimary, which is white here as well.
        val palette = paletteFor(
            preset = ColorSchemePreset.MINIS,
            custom = CustomColorScheme.DEFAULT,
            darkTheme = true,
            dynamic = null,
            overrides = PaletteOverride(accent = Color(0xFF1E2A5A)),
            textColor = "light",
        )
        val sheets = palette.toSheetColors()
        assertTrue(sheets.ink.luminance() > 0.5f)
        assertContrast("minis-dark-dark-accent", "onInk on ink pill", sheets.onInk, sheets.ink, MIN_TEXT_CONTRAST)
    }
}
