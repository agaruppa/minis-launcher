package io.github.bonfiglioalessio.openlauncher.util

import android.content.Context
import androidx.compose.ui.text.font.FontFamily
import io.github.bonfiglioalessio.openlauncher.ui.theme.JosefinSans
import io.github.bonfiglioalessio.openlauncher.ui.theme.WorkSans

/**
 * Launcher-wide font, offered next to the theme. [DEFAULT] keeps the built-in typography
 * (Josefin Sans for titles, Work Sans for body) so Home and Settings look exactly as before.
 * Every other entry reuses the fonts of [ClockFontPreset], including the imported custom file.
 */
enum class AppFontPreset(val id: String, val label: String) {
    DEFAULT("default", "Default"),
    JOSEFIN_BOLD("josefin_bold", "Josefin Bold"),
    JOSEFIN_LIGHT("josefin_light", "Josefin Light"),
    WORK_SANS("work_sans", "Work Sans"),
    SERIF("serif", "Serif"),
    MONO("mono", "Monospace"),
    CUSTOM("custom", "Custom");

    companion object {
        fun fromId(id: String?): AppFontPreset =
            entries.firstOrNull { it.id == id } ?: DEFAULT
    }
}

/**
 * Font family for the whole launcher, or null for the built-in typography.
 *
 * The custom file is the one the clock already imports ([customFontFile]); when it is missing
 * or unreadable the launcher falls back to the built-in fonts instead of a broken family.
 */
fun resolveAppFontFamily(context: Context, presetId: String?): FontFamily? =
    when (AppFontPreset.fromId(presetId)) {
        AppFontPreset.DEFAULT -> null
        AppFontPreset.JOSEFIN_BOLD,
        AppFontPreset.JOSEFIN_LIGHT,
        -> JosefinSans
        AppFontPreset.WORK_SANS -> WorkSans
        AppFontPreset.SERIF -> FontFamily.Serif
        AppFontPreset.MONO -> FontFamily.Monospace
        AppFontPreset.CUSTOM -> {
            val file = customFontFile(context)
            if (file.isFile && file.length() in 1L..MAX_CUSTOM_FONT_BYTES) {
                resolveClockFontSpec(context, ClockFontPreset.CUSTOM.id).fontFamily
            } else {
                null
            }
        }
    }

/**
 * Clock font preset id actually used on screen: the clock keeps its own choice, and only
 * [ClockFontPreset.INHERIT] ("Same as app font") follows the launcher-wide font. When the app
 * font is the built-in default, an inheriting clock falls back to Josefin Bold — the look it
 * has always had.
 */
fun effectiveClockFontPresetId(clockFontPreset: String?, appFontPreset: String?): String {
    val clock = ClockFontPreset.fromId(clockFontPreset)
    if (clock != ClockFontPreset.INHERIT) return clock.id
    val app = AppFontPreset.fromId(appFontPreset)
    return if (app == AppFontPreset.DEFAULT) ClockFontPreset.JOSEFIN_BOLD.id else app.id
}
