package io.github.agaruppa.minislauncher.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * Colors for surfaces the launcher draws itself (bottom sheets, pickers, dialogs).
 * They come from the palette picked in Settings → Colors; content drawn straight over the
 * wallpaper (Home, drawer, clock) does not use these and stays wallpaper-driven.
 */
@Immutable
data class SheetColors(
    val isLight: Boolean,
    /** Translucent bottom-sheet container. */
    val container: Color,
    /** Opaque surface for dialogs opened from a sheet (date/time pickers). */
    val surface: Color,
    /** Primary content: text, icons, outlines and translucent overlays via `.copy(alpha)`. */
    val ink: Color,
    /** Content placed on an [ink]-filled pill or button; always contrasts [ink]. */
    val onInk: Color,
    /** Accent ink for labels, links and small marks drawn on the sheet surfaces. */
    val accent: Color,
    /** Recessed well behind previews (e.g. widget previews). */
    val well: Color,
    /** Destructive action accent. */
    val danger: Color,
    /** Container of the anchored folder card that opens in place of a Home folder row. */
    val cardContainer: Color,
    /** Text and icons on the folder card, kept readable on [cardContainer]. */
    val cardInk: Color,
    /** Folder card title accent, falls back to [cardInk] when it would not read. */
    val cardAccent: Color,
    /** Dimming behind sheets and the folder card, opacity from Settings → Colors. */
    val scrim: Color,
)

val LocalSheetColors = staticCompositionLocalOf { AppPalettes.MinisDark.toSheetColors() }

/** Shorthand for [SheetColors.ink] of the current theme. */
val SheetInk: Color
    @Composable @ReadOnlyComposable get() = LocalSheetColors.current.ink

/** Shorthand for [SheetColors.onInk] of the current theme. */
val SheetOnInk: Color
    @Composable @ReadOnlyComposable get() = LocalSheetColors.current.onInk

/** Shorthand for [SheetColors.accent] of the current theme. */
val SheetAccent: Color
    @Composable @ReadOnlyComposable get() = LocalSheetColors.current.accent
