package io.github.agaruppa.minislauncher.util

import android.content.Context
import androidx.annotation.FontRes
import androidx.compose.ui.text.font.FontFamily
import io.github.agaruppa.minislauncher.R
import io.github.agaruppa.minislauncher.ui.theme.AtkinsonHyperlegible
import io.github.agaruppa.minislauncher.ui.theme.Inter
import io.github.agaruppa.minislauncher.ui.theme.Jost
import io.github.agaruppa.minislauncher.ui.theme.Literata
import io.github.agaruppa.minislauncher.ui.theme.Poppins

/**
 * Launcher-wide font (Settings → Appearance → Font), stored under the `ui_font` preference.
 * [INTER] is the default and paints the whole launcher; [SYSTEM] keeps the Android system
 * typeface, and [CUSTOM] reuses the .ttf/.otf file imported for the clock ([customFontFile]).
 */
enum class AppFontPreset(val id: String, val label: String) {
    INTER("inter", "Inter"),
    JOST("jost", "Jost"),
    POPPINS("poppins", "Poppins"),
    LITERATA("literata", "Literata"),
    ATKINSON("atkinson", "Atkinson Hyperlegible"),
    SYSTEM("system", "System"),
    CUSTOM("custom", "Custom");

    companion object {
        /** Inter is the launcher's default typeface. */
        val DEFAULT = INTER

        fun fromId(id: String?): AppFontPreset =
            entries.firstOrNull { it.id == id } ?: DEFAULT
    }
}

/** Preset that owns [id], or null when the id belongs to no app font. */
fun appFontPresetOrNull(id: String?): AppFontPreset? =
    AppFontPreset.entries.firstOrNull { it.id == id }

/**
 * Font family for the whole launcher. Every built-in preset resolves to a bundled OFL family,
 * [AppFontPreset.SYSTEM] to the platform default, and an unreadable custom file falls back to
 * [Inter] instead of a broken family.
 */
fun resolveAppFontFamily(context: Context, presetId: String?): FontFamily =
    when (AppFontPreset.fromId(presetId)) {
        AppFontPreset.INTER -> Inter
        AppFontPreset.JOST -> Jost
        AppFontPreset.POPPINS -> Poppins
        AppFontPreset.LITERATA -> Literata
        AppFontPreset.ATKINSON -> AtkinsonHyperlegible
        AppFontPreset.SYSTEM -> FontFamily.Default
        AppFontPreset.CUSTOM -> {
            val file = customFontFile(context)
            if (file.isFile && file.length() in 1L..MAX_CUSTOM_FONT_BYTES) {
                resolveClockFontSpec(context, ClockFontPreset.CUSTOM.id).fontFamily
            } else {
                Inter
            }
        }
    }

/**
 * Font resource behind [preset], for the drawing paths that need a platform [android.graphics.Typeface]
 * (the outline clock). Null for [AppFontPreset.SYSTEM] and [AppFontPreset.CUSTOM], which have no
 * single bundled file.
 */
@FontRes
fun appFontResourceId(preset: AppFontPreset): Int? = when (preset) {
    AppFontPreset.INTER -> R.font.inter
    AppFontPreset.JOST -> R.font.jost
    AppFontPreset.POPPINS -> R.font.poppins
    AppFontPreset.LITERATA -> R.font.literata
    AppFontPreset.ATKINSON -> R.font.atkinson_hyperlegible
    AppFontPreset.SYSTEM,
    AppFontPreset.CUSTOM,
    -> null
}

/**
 * Clock font preset id actually used on screen: the clock keeps its own choice, and only
 * [ClockFontPreset.INHERIT] ("Same as app font") follows the launcher-wide font. An inheriting
 * clock gets the app font id itself (`inter`, `jost`, …), which [resolveClockFontSpec] knows how
 * to resolve; an imported app font is the clock's own custom file.
 */
fun effectiveClockFontPresetId(clockFontPreset: String?, appFontPreset: String?): String {
    val clock = ClockFontPreset.fromId(clockFontPreset)
    if (clock != ClockFontPreset.INHERIT) return clock.id
    val app = AppFontPreset.fromId(appFontPreset)
    return if (app == AppFontPreset.CUSTOM) ClockFontPreset.CUSTOM.id else app.id
}
