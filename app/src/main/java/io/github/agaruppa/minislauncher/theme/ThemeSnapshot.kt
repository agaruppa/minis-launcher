package io.github.agaruppa.minislauncher.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import io.github.agaruppa.minislauncher.ui.theme.AppPalette

/**
 * One row of the read-only theme export: the colours the launcher paints right now plus the
 * mode of the text colour. Nothing personal is in here — no app names, no wallpaper picture,
 * no settings beyond the theme itself.
 *
 * The column order and the `#AARRGGBB` form are the contract with the weather app
 * (`docs/THEME_CONTRACT.md`); both sides read it as it is.
 */
@Immutable
data class ThemeSnapshot(
    /** Effective scheme id: minis, graphite, midnight, oled, warm, cool, dynamic, custom. */
    val preset: String,
    /**
     * True when the palette on screen is the night one. This is the polarity of [palette],
     * not the theme that was asked for: the owner's own scheme keeps the polarity of its
     * background even under the night theme.
     */
    val dark: Boolean,
    val palette: AppPalette,
    /** How the ink was picked: `auto`, `light`, `dark` or `custom`. */
    val textColorMode: String,
) {
    /** The row as the provider hands it out; [updatedAt] is the moment of the query. */
    fun row(updatedAt: Long): Array<Any> = arrayOf(
        preset,
        // The column reports the palette that is really painted, so a light custom
        // background under the night theme reads as light.
        if (palette.isDark) 1 else 0,
        hexArgb(palette.background),
        hexArgb(palette.surface),
        hexArgb(palette.surfaceVariant),
        hexArgb(palette.primary),
        hexArgb(palette.onPrimary),
        hexArgb(palette.cardContainer),
        hexArgb(palette.onSurface),
        textColorMode,
        updatedAt,
    )

    companion object {
        /** Column names, in the order [row] fills them. */
        val COLUMNS: List<String> = listOf(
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
        )
    }
}

/** Opaque colour as `#AARRGGBB`, the form the weather app parses. */
fun hexArgb(color: Color): String {
    val a = (color.alpha * 255f + 0.5f).toInt().coerceIn(0, 255)
    val r = (color.red * 255f + 0.5f).toInt().coerceIn(0, 255)
    val g = (color.green * 255f + 0.5f).toInt().coerceIn(0, 255)
    val b = (color.blue * 255f + 0.5f).toInt().coerceIn(0, 255)
    return "#%02X%02X%02X%02X".format(a, r, g, b)
}
