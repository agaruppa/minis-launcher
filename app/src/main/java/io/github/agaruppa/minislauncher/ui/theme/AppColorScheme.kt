package io.github.agaruppa.minislauncher.ui.theme

import android.os.Build
import androidx.annotation.StringRes
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import io.github.agaruppa.minislauncher.R
import io.github.agaruppa.minislauncher.util.ThemeMode
import kotlin.math.abs
import kotlin.math.max

/**
 * Launcher colour scheme picked in Settings → Colors, stored under the `color_scheme`
 * preference. Every preset carries a dark and a light palette; which one is shown follows the
 * launcher theme mode (Settings → Appearance → Theme: System, Dark or Light), so the same
 * choice works in both polarities. [CUSTOM] reads its colours from `custom_color_scheme`.
 */
enum class ColorSchemePreset(
    val id: String,
    @param:StringRes val labelRes: Int,
    /** True for presets whose dark palette is the one the owner expects to see. */
    val darkFirst: Boolean,
) {
    /** Minis: almost black with a violet cast, light violet accent (the app's own dark theme). */
    MINIS("minis", R.string.color_scheme_minis, true),
    /** Graphite: neutral dark grey, calm blue accent (the launcher's previous look). */
    GRAPHITE("graphite", R.string.color_scheme_graphite, true),
    /** Midnight: deep navy blue. */
    MIDNIGHT("midnight", R.string.color_scheme_midnight, true),
    /** OLED: pure black background for OLED panels. */
    OLED("oled", R.string.color_scheme_oled, true),
    /** Warm light: paper-like warm white, amber accent. */
    WARM("warm", R.string.color_scheme_warm, false),
    /** Cool light: cool white, steel blue accent. */
    COOL("cool", R.string.color_scheme_cool, false),
    /** Material You: colours taken from the wallpaper (Android 12+), MINIS palette before that. */
    DYNAMIC("dynamic", R.string.color_scheme_dynamic, true),
    /** The owner's own accent and background, see [CustomColorScheme]. */
    CUSTOM("custom", R.string.color_scheme_custom, true);

    companion object {
        val DEFAULT = MINIS

        fun fromId(id: String?): ColorSchemePreset =
            entries.firstOrNull { it.id == id } ?: DEFAULT
    }
}

/**
 * One complete, immutable launcher palette. Everything the launcher paints is derived from
 * these colours: the Material scheme of Settings and dialogs, the sheet colours and the text
 * and cards drawn straight over the desktop background.
 */
@Immutable
data class AppPalette(
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceVariant: Color,
    val primary: Color,
    val onPrimary: Color,
    val onBackground: Color,
    val onSurface: Color,
    val onSurfaceVariant: Color,
    val outlineVariant: Color,
    val danger: Color,
    /** Card container picked in Settings → Colors, or null to derive it from the palette. */
    val cardContainerOverride: Color? = null,
    /** Opacity of the scrim behind sheets and the folder card, percent 0..80. */
    val scrimPercent: Int = DEFAULT_SCRIM_PERCENT,
) {
    /** Translucent bottom-sheet container; opaque on light palettes so text behind cannot show. */
    val sheetContainer: Color
        get() = if (isDark) background.copy(alpha = 0.97f) else surfaceVariant

    val sheetSurface: Color get() = surface

    /** Translucent card drawn straight over the desktop background. */
    val overlayCard: Color
        get() = if (isDark) surface.copy(alpha = 0.80f) else surface.copy(alpha = 0.86f)

    /** Heavier card (a row of an unread hub chip, a search result panel). */
    val overlayCardStrong: Color
        get() = if (isDark) surfaceVariant.copy(alpha = 0.88f) else surfaceVariant.copy(alpha = 0.94f)

    val overlayCardBorder: Color
        get() = if (isDark) onSurface.copy(alpha = 0.14f) else onSurface.copy(alpha = 0.12f)

    val overlayCardBorderStrong: Color
        get() = if (isDark) onSurface.copy(alpha = 0.55f) else onSurface.copy(alpha = 0.45f)

    /** Card behind the folder preview row (was a warm container in the graphite palette). */
    val cardContainer: Color
        get() = cardContainerOverride
            ?: if (isDark) lerp(surface, primary, 0.10f) else lerp(surface, primary, 0.08f)

    /**
     * The Material scheme of the palette, with every ink re-checked against the surface it is
     * painted on, so Settings, dialogs and Material widgets never get ink that vanished after an
     * owner override or a hand-picked text colour.
     */
    fun toMaterialColorScheme(): ColorScheme = withReadableInk().materialColorScheme()

    private fun materialColorScheme(): ColorScheme {
        // error doubles as a content colour (destructive labels on surfaces), so it has to read
        // there; onError then pairs with the error fill it ended up with.
        val errorInk = readableInkOn(listOf(surface), danger)
        val base = if (isDark) {
            darkColorScheme(
                primary = primary,
                onPrimary = onPrimary,
                primaryContainer = surfaceVariant,
                onPrimaryContainer = readableInkOn(listOf(surfaceVariant), onSurface),
                secondary = primary,
                onSecondary = onPrimary,
                secondaryContainer = surfaceVariant,
                onSecondaryContainer = readableInkOn(listOf(surfaceVariant), onSurface),
                tertiary = primary,
                onTertiary = onPrimary,
                background = background,
                onBackground = onBackground,
                surface = surface,
                onSurface = onSurface,
                surfaceVariant = surfaceVariant,
                onSurfaceVariant = onSurfaceVariant,
                surfaceContainerLowest = background,
                surfaceContainerLow = surface,
                surfaceContainer = surface,
                surfaceContainerHigh = surfaceVariant,
                surfaceContainerHighest = surfaceVariant,
                outline = onSurfaceVariant,
                outlineVariant = outlineVariant,
                error = errorInk,
                onError = readableInkOn(
                    backgrounds = listOf(errorInk),
                    preferred = if (errorInk.luminance() > 0.5f) Color(0xFF3B0908) else Color.White,
                ),
            )
        } else {
            lightColorScheme(
                primary = primary,
                onPrimary = onPrimary,
                primaryContainer = surfaceVariant,
                onPrimaryContainer = readableInkOn(listOf(surfaceVariant), onSurface),
                secondary = primary,
                onSecondary = onPrimary,
                secondaryContainer = surfaceVariant,
                onSecondaryContainer = readableInkOn(listOf(surfaceVariant), onSurface),
                tertiary = primary,
                onTertiary = onPrimary,
                background = background,
                onBackground = onBackground,
                surface = surface,
                onSurface = onSurface,
                surfaceVariant = surfaceVariant,
                onSurfaceVariant = onSurfaceVariant,
                surfaceContainerLowest = surface,
                surfaceContainerLow = surface,
                surfaceContainer = surface,
                surfaceContainerHigh = surfaceVariant,
                surfaceContainerHighest = surfaceVariant,
                outline = onSurfaceVariant,
                outlineVariant = outlineVariant,
                error = errorInk,
                onError = readableInkOn(
                    backgrounds = listOf(errorInk),
                    preferred = if (errorInk.luminance() > 0.5f) Color(0xFF3B0908) else Color.White,
                ),
            )
        }
        return base
    }

    fun toSheetColors(): SheetColors {
        val card = cardContainer
        // The sheet container is translucent on dark palettes: judge the ink on what the eye
        // sees, i.e. the container painted over the window background.
        val opaqueContainer = sheetContainer.compositeOverOpaque(if (isDark) background else surfaceVariant)
        val wellAlpha = if (isDark) 0.25f else 0.06f
        val wellTint = Color.Black.copy(alpha = wellAlpha)
        val wellColor = wellTint.compositeOverOpaque(opaqueContainer)
        // An override may leave the window background and the surface in opposite polarities; a
        // dialog opened from a sheet follows the sheet, so both surfaces keep one polarity.
        val dialogSurface = if ((opaqueContainer.luminance() < 0.5f) == (sheetSurface.luminance() < 0.5f)) {
            sheetSurface
        } else if (opaqueContainer.luminance() < 0.5f) {
            lerp(opaqueContainer, Color.White, 0.07f)
        } else {
            lerp(opaqueContainer, Color.Black, 0.04f)
        }
        // One ink paints the container, the dialog surface and the recessed well, so it has to
        // read on all three. An owner's background, accent or text colour can leave the scheme's
        // own ink invisible (a light ink on a light sheet, a dark ink on a dark one): fall back
        // to the built-in ink that does read instead of painting text nobody can see.
        val ink = readableInkOn(
            backgrounds = listOf(opaqueContainer, dialogSurface),
            preferred = onSurface,
        )
        // On a mid-tone background the recessed well can be darker than any ink can survive: keep
        // the recess only as deep as the ink still reads on it.
        val safeWellTint = if (contrastRatio(ink, wellColor) >= MIN_TEXT_CONTRAST) {
            wellTint
        } else {
            var alpha = wellAlpha
            while (alpha > 0f && contrastRatio(ink, Color.Black.copy(alpha = alpha).compositeOverOpaque(opaqueContainer)) < MIN_TEXT_CONTRAST) {
                alpha -= 0.01f
            }
            Color.Black.copy(alpha = alpha.coerceAtLeast(0f))
        }
        // Pills and buttons are filled with [ink], so their content pairs with that fill and not
        // with the accent: [SheetColors.onInk] must always contrast [SheetColors.ink].
        val onInk = inkOn(ink)
        // A light card inside a dark scheme (or the other way round) gets ink that reads on it.
        val cardInk = readableInkOn(backgrounds = listOf(card), preferred = onSurface)
        val cardAccent = if (minContrast(listOf(card), primary) >= MIN_CARD_ACCENT_CONTRAST) {
            primary
        } else {
            cardInk
        }
        // Labels and links painted in the accent sit on the sheet surfaces: keep the accent while
        // it reads there, otherwise the ink that does.
        val accent = readableInkOn(listOf(opaqueContainer, dialogSurface), primary)
        // Destructive labels are text too: a mid-tone scheme that cannot carry red at 4.5 drops
        // the red for a readable ink rather than painting a warning nobody can read.
        val safeDanger = readableInkOn(listOf(opaqueContainer, dialogSurface), danger)
        return SheetColors(
            isLight = !isDark,
            container = sheetContainer,
            surface = dialogSurface,
            ink = ink,
            onInk = onInk,
            accent = accent,
            well = safeWellTint,
            danger = safeDanger,
            cardContainer = card,
            cardInk = cardInk,
            cardAccent = cardAccent,
            scrim = Color.Black.copy(alpha = scrimPercent.coerceIn(0, MAX_SCRIM_PERCENT) / 100f),
        )
    }

    /**
     * Text, shadow and cards for content drawn straight over the desktop background.
     * [darkText] keeps the old wallpaper-contrast behaviour for the system wallpaper: dark ink
     * over a light wallpaper even in a dark palette.
     */
    fun toOverlayTextColors(
        darkText: Boolean,
        homeTextColor: String = TextColorChoice.AUTO.id,
    ): OverlayTextColors {
        val customInk = textColorInk(homeTextColor)
        if (customInk != null) {
            val isDarkInk = customInk.luminance() < 0.45f
            return OverlayTextColors(
                text = customInk,
                textDim = customInk.copy(alpha = 0.74f),
                shadow = if (isDarkInk) {
                    androidx.compose.ui.graphics.Shadow(
                        color = Color.White.copy(alpha = 0.55f),
                        offset = androidx.compose.ui.geometry.Offset(0f, 1f),
                        blurRadius = 4f,
                    )
                } else {
                    WallpaperTextShadow
                },
                listScrim = if (isDarkInk) Color.White.copy(alpha = 0.20f) else Color.Black.copy(alpha = 0.16f),
                isDarkText = isDarkInk,
                card = overlayCardFor(darkText = isDarkInk),
                cardStrong = overlayCardStrongFor(darkText = isDarkInk),
                cardBorder = customInk.copy(alpha = 0.14f),
                cardBorderStrong = customInk.copy(alpha = if (isDarkInk) 0.45f else 0.55f),
            )
        }
        val lightInk = if (isDark) onBackground else Color.White
        val darkInk = if (isDark) Color(0xFF161618) else onBackground
        return if (darkText) {
            OverlayTextColors(
                text = darkInk,
                textDim = darkInk.copy(alpha = 0.73f),
                shadow = androidx.compose.ui.graphics.Shadow(
                    color = Color.White.copy(alpha = 0.55f),
                    offset = androidx.compose.ui.geometry.Offset(0f, 1f),
                    blurRadius = 4f,
                ),
                listScrim = Color.White.copy(alpha = 0.20f),
                isDarkText = true,
                card = overlayCardFor(darkText = true),
                cardStrong = overlayCardStrongFor(darkText = true),
                cardBorder = darkInk.copy(alpha = 0.14f),
                cardBorderStrong = darkInk.copy(alpha = 0.45f),
            )
        } else {
            OverlayTextColors(
                text = lightInk,
                textDim = lightInk.copy(alpha = 0.74f),
                shadow = WallpaperTextShadow,
                listScrim = Color.Black.copy(alpha = 0.16f),
                isDarkText = false,
                card = overlayCardFor(darkText = false),
                cardStrong = overlayCardStrongFor(darkText = false),
                cardBorder = lightInk.copy(alpha = 0.14f),
                cardBorderStrong = lightInk.copy(alpha = 0.55f),
            )
        }
    }

    private fun overlayCardFor(darkText: Boolean): Color =
        if (darkText) Color(0xCCF7F7FA) else overlayCard

    private fun overlayCardStrongFor(darkText: Boolean): Color =
        if (darkText) Color(0xE6FFFFFF) else overlayCardStrong
}

/** Solid desktop colour of the default Minis scheme (measured on the Minis dark theme). */
const val DEFAULT_DESKTOP_COLOR_HEX: String = "#141318"

/** The launcher's built-in palettes, one dark and one light variant per preset. */
object AppPalettes {

    val MinisDark = AppPalette(
        isDark = true,
        // Measured on the dark theme of the Minis app: almost black with a violet cast.
        background = Color(0xFF141318),
        surface = Color(0xFF1D1B20),
        surfaceVariant = Color(0xFF2B2930),
        primary = Color(0xFFD0BCFF),
        onPrimary = Color(0xFF381E72),
        onBackground = Color(0xFFE6E0E9),
        onSurface = Color(0xFFE6E0E9),
        onSurfaceVariant = Color(0xFFCAC4D0),
        outlineVariant = Color(0x1FFFFFFF),
        danger = Color(0xFFFFB4AB),
    )

    val MinisLight = AppPalette(
        isDark = false,
        background = Color(0xFFFEF7FF),
        surface = Color(0xFFF7F2FA),
        surfaceVariant = Color(0xFFE8DEF8),
        primary = Color(0xFF6750A4),
        onPrimary = Color(0xFFFFFFFF),
        onBackground = Color(0xFF1D1B20),
        onSurface = Color(0xFF1D1B20),
        onSurfaceVariant = Color(0xFF49454F),
        outlineVariant = Color(0x1F1D1B20),
        danger = Color(0xFFB3261E),
    )

    val GraphiteDark = AppPalette(
        isDark = true,
        background = Color(0xFF17191D),
        surface = Color(0xFF1F2227),
        surfaceVariant = Color(0xFF2A2E35),
        primary = Color(0xFF7FB3E8),
        onPrimary = Color(0xFF0F1114),
        onBackground = Color(0xFFF1F3F6),
        onSurface = Color(0xFFF1F3F6),
        onSurfaceVariant = Color(0xFFA8B0BC),
        outlineVariant = Color(0x14FFFFFF),
        danger = Color(0xFFFF7A7A),
    )

    val GraphiteLight = AppPalette(
        isDark = false,
        background = Color(0xFFF6F7F9),
        surface = Color(0xFFFFFFFF),
        surfaceVariant = Color(0xFFE8EAEE),
        primary = Color(0xFF3D7FB8),
        onPrimary = Color(0xFFFFFFFF),
        onBackground = Color(0xFF15171A),
        onSurface = Color(0xFF15171A),
        onSurfaceVariant = Color(0xFF565C66),
        outlineVariant = Color(0x1415171A),
        danger = Color(0xFFC62828),
    )

    val MidnightDark = AppPalette(
        isDark = true,
        background = Color(0xFF0B1220),
        surface = Color(0xFF131B2A),
        surfaceVariant = Color(0xFF1D2838),
        primary = Color(0xFF8AB4F8),
        onPrimary = Color(0xFF06214A),
        onBackground = Color(0xFFE3E9F5),
        onSurface = Color(0xFFE3E9F5),
        onSurfaceVariant = Color(0xFFA9B6CC),
        outlineVariant = Color(0x1FFFFFFF),
        danger = Color(0xFFFFB4AB),
    )

    val MidnightLight = AppPalette(
        isDark = false,
        background = Color(0xFFF2F6FC),
        surface = Color(0xFFFFFFFF),
        surfaceVariant = Color(0xFFDDE6F3),
        primary = Color(0xFF1A56A8),
        onPrimary = Color(0xFFFFFFFF),
        onBackground = Color(0xFF0E1626),
        onSurface = Color(0xFF0E1626),
        onSurfaceVariant = Color(0xFF44506A),
        outlineVariant = Color(0x1F0E1626),
        danger = Color(0xFFB3261E),
    )

    val OledDark = AppPalette(
        isDark = true,
        background = Color(0xFF000000),
        surface = Color(0xFF0A0A0C),
        surfaceVariant = Color(0xFF16161A),
        primary = Color(0xFFA8C7FA),
        onPrimary = Color(0xFF00315F),
        onBackground = Color(0xFFF2F2F5),
        onSurface = Color(0xFFF2F2F5),
        onSurfaceVariant = Color(0xFFB8B8C0),
        outlineVariant = Color(0x24FFFFFF),
        danger = Color(0xFFFF8A80),
    )

    val OledLight = AppPalette(
        isDark = false,
        background = Color(0xFFFFFFFF),
        surface = Color(0xFFFFFFFF),
        surfaceVariant = Color(0xFFF0F0F3),
        primary = Color(0xFF1B1B1F),
        onPrimary = Color(0xFFFFFFFF),
        onBackground = Color(0xFF0A0A0C),
        onSurface = Color(0xFF0A0A0C),
        onSurfaceVariant = Color(0xFF4A4A52),
        outlineVariant = Color(0x14000000),
        danger = Color(0xFFB3261E),
    )

    val WarmDark = AppPalette(
        isDark = true,
        background = Color(0xFF1A1613),
        surface = Color(0xFF221D19),
        surfaceVariant = Color(0xFF2E2722),
        primary = Color(0xFFF0B27A),
        onPrimary = Color(0xFF4A2A00),
        onBackground = Color(0xFFF3E9DE),
        onSurface = Color(0xFFF3E9DE),
        onSurfaceVariant = Color(0xFFCFC0B2),
        outlineVariant = Color(0x1FFFFFFF),
        danger = Color(0xFFFFB59A),
    )

    val WarmLight = AppPalette(
        isDark = false,
        background = Color(0xFFFBF7F2),
        surface = Color(0xFFFFFDF9),
        surfaceVariant = Color(0xFFF0E7DC),
        primary = Color(0xFFA2561E),
        onPrimary = Color(0xFFFFFFFF),
        onBackground = Color(0xFF221A14),
        onSurface = Color(0xFF221A14),
        onSurfaceVariant = Color(0xFF6B5B4E),
        outlineVariant = Color(0x1F221A14),
        danger = Color(0xFFB3261E),
    )

    val CoolDark = AppPalette(
        isDark = true,
        background = Color(0xFF0F161B),
        surface = Color(0xFF162027),
        surfaceVariant = Color(0xFF1F2C35),
        primary = Color(0xFF7CC4E8),
        onPrimary = Color(0xFF00344A),
        onBackground = Color(0xFFE4EDF3),
        onSurface = Color(0xFFE4EDF3),
        onSurfaceVariant = Color(0xFFA9BAC6),
        outlineVariant = Color(0x1FFFFFFF),
        danger = Color(0xFFFFB4AB),
    )

    val CoolLight = AppPalette(
        isDark = false,
        background = Color(0xFFF3F7FA),
        surface = Color(0xFFFFFFFF),
        surfaceVariant = Color(0xFFDFEAF1),
        primary = Color(0xFF2C6E9B),
        onPrimary = Color(0xFFFFFFFF),
        onBackground = Color(0xFF10191F),
        onSurface = Color(0xFF10191F),
        onSurfaceVariant = Color(0xFF4A5C68),
        outlineVariant = Color(0x1F10191F),
        danger = Color(0xFFB3261E),
    )

    /** Dark and light variant of every preset, keyed by [ColorSchemePreset]. */
    fun dark(preset: ColorSchemePreset): AppPalette = when (preset) {
        ColorSchemePreset.MINIS -> MinisDark
        ColorSchemePreset.GRAPHITE -> GraphiteDark
        ColorSchemePreset.MIDNIGHT -> MidnightDark
        ColorSchemePreset.OLED -> OledDark
        ColorSchemePreset.WARM -> WarmDark
        ColorSchemePreset.COOL -> CoolDark
        ColorSchemePreset.DYNAMIC -> MinisDark
        ColorSchemePreset.CUSTOM -> MinisDark
    }

    fun light(preset: ColorSchemePreset): AppPalette = when (preset) {
        ColorSchemePreset.MINIS -> MinisLight
        ColorSchemePreset.GRAPHITE -> GraphiteLight
        ColorSchemePreset.MIDNIGHT -> MidnightLight
        ColorSchemePreset.OLED -> OledLight
        ColorSchemePreset.WARM -> WarmLight
        ColorSchemePreset.COOL -> CoolLight
        ColorSchemePreset.DYNAMIC -> MinisLight
        ColorSchemePreset.CUSTOM -> MinisLight
    }
}

/**
 * The owner's own scheme: a background and an accent colour, stored under
 * `custom_color_scheme` as `#RRGGBB:#AABBCC` (background first). Everything else — surfaces,
 * text, dividers — is computed from those two, and the dark/light polarity follows the
 * luminance of the background.
 */
@Immutable
data class CustomColorScheme(
    val background: Color,
    val accent: Color,
) {
    fun toPalette(): AppPalette = paletteFromColors(background = background, accent = accent)

    fun serialize(): String = "${background.toHex()}:${accent.toHex()}"

    companion object {
        val DEFAULT = CustomColorScheme(
            background = AppPalettes.MinisDark.background,
            accent = AppPalettes.MinisDark.primary,
        )

        /** Lenient parse: `#RRGGBB:#AABBCC`, missing parts fall back to [DEFAULT]. */
        fun parse(raw: String?): CustomColorScheme {
            if (raw.isNullOrBlank()) return DEFAULT
            val parts = raw.split(':', '|', ';')
            val background = parseHexColor(parts.getOrNull(0)) ?: DEFAULT.background
            val accent = parseHexColor(parts.getOrNull(1)) ?: DEFAULT.accent
            return CustomColorScheme(background = background, accent = accent)
        }

        /** Keeps only a value this build understands, for the backup's Choice setting. */
        fun normalize(raw: String?): String? {
            if (raw.isNullOrBlank()) return null
            val parts = raw.split(':', '|', ';')
            val background = parseHexColor(parts.getOrNull(0)) ?: return null
            val accent = parseHexColor(parts.getOrNull(1)) ?: return null
            return CustomColorScheme(background, accent).serialize()
        }
    }
}

/** `#RRGGBB` (or `#AARRGGBB`, or bare hex) to an opaque [Color], or null when unreadable. */
fun parseHexColor(raw: String?): Color? {
    if (raw == null) return null
    val text = raw.trim().removePrefix("#").trim()
    val hex = when (text.length) {
        6 -> "FF$text"
        8 -> text
        else -> return null
    }
    if (hex.any { it.digitToIntOrNull(16) == null }) return null
    return Color(hex.toLong(16) and 0xFFFFFFFFL)
}

/** Opaque colour to `#RRGGBB`. */
fun Color.toHex(): String {
    val r = (red * 255f + 0.5f).toInt().coerceIn(0, 255)
    val g = (green * 255f + 0.5f).toInt().coerceIn(0, 255)
    val b = (blue * 255f + 0.5f).toInt().coerceIn(0, 255)
    return "#%02X%02X%02X".format(r, g, b)
}

/**
 * Builds a full palette out of a background and an accent. Surfaces step away from the
 * background, text is picked by the background's luminance, dividers follow the text.
 */
fun paletteFromColors(background: Color, accent: Color): AppPalette {
    val dark = background.luminance() < 0.5f
    val ink = if (dark) Color(0xFFEDEAF2) else Color(0xFF14121A)
    val surface = if (dark) {
        lerp(background, Color.White, 0.07f)
    } else {
        lerp(background, Color.Black, 0.04f)
    }
    val surfaceVariant = if (dark) {
        lerp(background, Color.White, 0.13f)
    } else {
        lerp(background, Color.Black, 0.10f)
    }
    val onPrimary = inkOn(accent)
    val danger = if (dark) Color(0xFFFFB4AB) else Color(0xFFB3261E)
    return AppPalette(
        isDark = dark,
        background = background,
        surface = surface,
        surfaceVariant = surfaceVariant,
        primary = accent,
        onPrimary = onPrimary,
        onBackground = ink,
        onSurface = ink,
        onSurfaceVariant = lerp(ink, background, 0.35f),
        outlineVariant = ink.copy(alpha = 0.16f),
        danger = danger,
    ).withReadableInk()
}

/**
 * Whether the launcher paints a dark palette for the stored theme mode and scheme.
 * With "System" the named presets keep their own polarity (a light scheme stays light, the
 * Minis scheme stays dark); Dynamic and Custom follow the system, because the wallpaper or
 * the owner's own background decides them.
 */
fun isDarkPalette(themeMode: ThemeMode, preset: ColorSchemePreset, systemDark: Boolean): Boolean =
    when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> when (preset) {
            ColorSchemePreset.DYNAMIC, ColorSchemePreset.CUSTOM -> systemDark
            else -> preset.darkFirst
        }
    }

/**
 * Palette for the stored settings, without any Android dependency: [dynamic] is the Material
 * You palette of the wallpaper, or null when the platform has none (before Android 12);
 * [overrides] are the owner's colour tweaks for this scheme and polarity; [textColor] is the
 * hand-picked text colour (`auto|light|dark|#RRGGBB`), null and `auto` keep the scheme's own ink.
 */
fun paletteFor(
    preset: ColorSchemePreset,
    custom: CustomColorScheme,
    darkTheme: Boolean,
    dynamic: AppPalette? = null,
    overrides: PaletteOverride? = null,
    textColor: String? = null,
): AppPalette = when (preset) {
    ColorSchemePreset.CUSTOM -> custom.toPalette()
    ColorSchemePreset.DYNAMIC -> dynamic ?: if (darkTheme) {
        AppPalettes.MinisDark
    } else {
        AppPalettes.MinisLight
    }
    else -> if (darkTheme) AppPalettes.dark(preset) else AppPalettes.light(preset)
}.applyOverrides(overrides).withTextColor(textColor)

/**
 * The owner's text colour (Settings → Colors → Text) painted over the scheme. `auto` and any
 * value this build cannot read keep the palette untouched; a colour replaces the ink of the
 * scheme, and the dimmed ink follows it, so `toMaterialColorScheme()` picks it up everywhere.
 */
fun AppPalette.withTextColor(choice: String?): AppPalette {
    val ink = textColorInk(choice) ?: return this
    return copy(
        onSurface = ink,
        onBackground = ink,
        onSurfaceVariant = ink.copy(alpha = TEXT_COLOR_DIM_ALPHA),
    )
}

/** The scheme and polarity the launcher paints for the stored theme mode. */
@Immutable
data class ResolvedColorScheme(val preset: ColorSchemePreset, val dark: Boolean)

/**
 * Day/night selection: with "System" the phone decides — dark picks the night scheme, light the
 * day scheme; a manual mode picks the matching scheme and polarity directly. [nightPreset] is
 * already the effective night scheme (the day one when the owner never picked a night scheme).
 */
fun resolveColorScheme(
    themeMode: ThemeMode,
    dayPreset: ColorSchemePreset,
    nightPreset: ColorSchemePreset,
    systemDark: Boolean,
): ResolvedColorScheme {
    val dark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> systemDark
    }
    return ResolvedColorScheme(preset = if (dark) nightPreset else dayPreset, dark = dark)
}

/** Smallest contrast ratio at which the accent still reads as a folder-card title. */
const val MIN_CARD_ACCENT_CONTRAST: Float = 4.5f

/** WCAG contrast ratio of two opaque colours. */
fun contrastRatio(a: Color, b: Color): Float {
    val la = a.luminance() + 0.05f
    val lb = b.luminance() + 0.05f
    return if (la > lb) la / lb else lb / la
}

/** Smallest contrast at which body text still reads on its background (WCAG AA). */
const val MIN_TEXT_CONTRAST: Float = 4.5f

/** Smallest contrast for icons, large text and accent ink (WCAG AA non-text). */
const val MIN_ICON_CONTRAST: Float = 3.0f

/** Light ink the launcher falls back to when a background needs light content. */
internal val LightInkFallback = Color(0xFFF3F1F6)

/** Dark ink the launcher falls back to when a background needs dark content. */
internal val DarkInkFallback = Color(0xFF14121A)

/**
 * [this] painted over the opaque [background], as an opaque colour. Needed because Compose
 * ignores alpha when it computes [luminance], while the eye sees the blended colour.
 */
fun Color.compositeOverOpaque(background: Color): Color {
    val a = alpha.coerceIn(0f, 1f)
    return Color(
        red = red * a + background.red * (1f - a),
        green = green * a + background.green * (1f - a),
        blue = blue * a + background.blue * (1f - a),
        alpha = 1f,
    )
}

/** Lowest contrast [colour] reaches against any of [backgrounds]. */
fun minContrast(backgrounds: List<Color>, colour: Color): Float =
    backgrounds.minOf { contrastRatio(colour.compositeOverOpaque(it), it) }

/**
 * Content colour that reads on every one of [backgrounds]: [preferred] while it keeps at least
 * [minContrast] on all of them, otherwise the built-in light or dark ink that scores best.
 *
 * This is the single guard behind [SheetColors.onInk], [SheetColors.ink], [SheetColors.cardInk]
 * and the Material inks: whatever the scheme, the polarity, an owner override or a hand-picked
 * text colour did to the palette, a filled pill and the text on it never end up the same colour.
 * One of pure light or pure dark always reaches a contrast of about 4.6, so the fallback always
 * finds a readable ink.
 */
fun readableInkOn(
    backgrounds: List<Color>,
    preferred: Color,
    minContrast: Float = MIN_TEXT_CONTRAST,
): Color {
    // A mid-tone fill (the graphite accent, a grey background) can miss 4.5 against both brand
    // inks; pure black or pure white then reaches it, so they are the last resort.
    val candidates = listOf(preferred, DarkInkFallback, LightInkFallback, Color.Black, Color.White)
    candidates.firstOrNull { minContrast(backgrounds, it) >= minContrast }?.let { return it }
    return candidates.maxByOrNull { minContrast(backgrounds, it) } ?: preferred
}

/** Content colour for a filled control (a pill, a button, a badge) of [fill]. */
fun inkOn(fill: Color): Color = readableInkOn(
    backgrounds = listOf(fill),
    preferred = if (fill.luminance() > 0.5f) DarkInkFallback else LightInkFallback,
)

/**
 * The palette with every ink re-checked against the surface it is painted on. `auto` palettes
 * and the built-in schemes already pass and come back unchanged; a palette whose ink was set by
 * hand (or by an override that moved a surface) gets the built-in ink that reads instead of one
 * that vanished into its own background.
 */
fun AppPalette.withReadableInk(): AppPalette {
    // Material paints the surface ink on the surface and on surfaceVariant (primaryContainer,
    // surfaceContainerHigh, the filled text fields), and the background ink on the window
    // background. An override may move one of them to the other polarity, so each ink is judged
    // against the surfaces it is really painted on, never against a mix of the two.
    val surfaceGroup = if ((surface.luminance() < 0.5f) == (surfaceVariant.luminance() < 0.5f)) {
        listOf(surface, surfaceVariant)
    } else {
        listOf(surface)
    }
    val onBg = readableInkOn(listOf(background), onBackground)
    val onSf = readableInkOn(surfaceGroup, onSurface)
    val variantSeen = onSurfaceVariant.compositeOverOpaque(surfaceVariant)
    val variantInk = if (minContrast(surfaceGroup, variantSeen) >= MIN_TEXT_CONTRAST) {
        onSurfaceVariant
    } else {
        readableInkOn(surfaceGroup, onSf)
    }
    val primaryInk = readableInkOn(listOf(primary), onPrimary)
    if (onBg == onBackground && onSf == onSurface && variantInk == onSurfaceVariant &&
        primaryInk == onPrimary
    ) {
        return this
    }
    return copy(
        onBackground = onBg,
        onSurface = onSf,
        onSurfaceVariant = variantInk,
        onPrimary = primaryInk,
    )
}

/** Material You palette of the wallpaper as an [AppPalette], or null before Android 12. */
@Composable
fun rememberDynamicPalette(darkTheme: Boolean): AppPalette? {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return null
    val context = LocalContext.current
    return remember(context, darkTheme) { dynamicPaletteFor(context, darkTheme) }
}

/**
 * The same Material You palette outside composition (the theme provider reads it on a binder
 * thread); null before Android 12.
 */
fun dynamicPaletteFor(context: android.content.Context, darkTheme: Boolean): AppPalette? {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return null
    val scheme = if (darkTheme) {
        dynamicDarkColorScheme(context)
    } else {
        dynamicLightColorScheme(context)
    }
    return AppPalette(
        isDark = darkTheme,
        background = scheme.background,
        surface = scheme.surface,
        surfaceVariant = scheme.surfaceVariant,
        primary = scheme.primary,
        onPrimary = scheme.onPrimary,
        onBackground = scheme.onBackground,
        onSurface = scheme.onSurface,
        onSurfaceVariant = scheme.onSurfaceVariant,
        outlineVariant = scheme.outlineVariant,
        danger = scheme.error,
    )
}

/** True when the system is in dark mode; kept so previews can follow the phone. */
@Composable
fun systemDarkTheme(): Boolean = isSystemInDarkTheme()

/** Readable preview swatch colours of a palette, used by the Colors screen. */
@Immutable
data class PalettePreview(
    val background: Color,
    val surface: Color,
    val accent: Color,
    val ink: Color,
)

fun AppPalette.preview(): PalettePreview = PalettePreview(
    background = background,
    surface = surface,
    accent = primary,
    ink = onBackground,
)

/**
 * Colours of the clock digits, taken from the palette picked in Settings → Colors: the accent
 * paints the time, a softened accent the minutes, so every scheme (and the owner's own accent)
 * recolours the clock instead of a fixed Niagara orange.
 */
@Immutable
data class ClockPaletteColors(val primary: Color, val secondary: Color)

/**
 * Smallest luminance gap between the accent and the palette background at which the accent is
 * still readable as clock ink; below it the palette's own ink is used instead.
 */
const val MIN_CLOCK_ACCENT_CONTRAST: Float = 0.08f

/** The accent that paints the clock: the palette accent, or its ink when the accent is invisible. */
fun clockAccentFor(palette: AppPalette): Color {
    val accent = palette.primary
    val gap = abs(accent.luminance() - palette.background.luminance())
    return if (gap < MIN_CLOCK_ACCENT_CONTRAST) palette.onBackground else accent
}

/** Hours (and the whole outline clock) in [clockAccentFor], minutes in a softened accent. */
fun clockColorsFor(palette: AppPalette): ClockPaletteColors {
    val accent = clockAccentFor(palette)
    return ClockPaletteColors(
        primary = accent,
        secondary = lerp(accent, palette.onBackground, 0.35f),
    )
}

/** Relative luminance helper for tests and the contrast guard on custom colours. */
fun Color.relativeLuminance(): Float = max(luminance(), 0f)

/** Keeps only a readable `#RRGGBB` for the solid desktop colour; null when unusable. */
fun normalizeDesktopColorHex(raw: String?): String? = parseHexColor(raw)?.toHex()
