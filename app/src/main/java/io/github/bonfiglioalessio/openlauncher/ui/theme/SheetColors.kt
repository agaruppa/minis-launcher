package io.github.bonfiglioalessio.openlauncher.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * Colors for surfaces the launcher draws itself (bottom sheets, pickers, dialogs).
 * They follow the system light/dark theme; content drawn straight over the wallpaper
 * (Home, drawer, clock) does not use these and stays wallpaper-driven.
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
    /** Content placed on an [ink]-filled pill or button. */
    val onInk: Color,
    /** Recessed well behind previews (e.g. widget previews). */
    val well: Color,
    /** Destructive action accent. */
    val danger: Color,
    /** Warm container of the anchored folder card that opens in place of a Home folder row. */
    val cardContainer: Color,
    /** Folder card title accent. */
    val cardAccent: Color,
)

val DarkSheetColors = SheetColors(
    isLight = false,
    container = Color(0xF717191D),
    surface = Color(0xFF1F2227),
    ink = Color(0xFFF1F3F6),
    onInk = Color(0xFF0F1114),
    well = Color.Black.copy(alpha = 0.25f),
    danger = Color(0xFFFF7A7A),
    cardContainer = Color(0xF7241D18),
    cardAccent = NiagaraOrange,
)

val LightSheetColors = SheetColors(
    isLight = true,
    // Opaque: on light surfaces a translucent sheet lets the text underneath show through.
    container = Color(0xFFF2F3F6),
    surface = Color(0xFFFFFFFF),
    ink = Color(0xFF15171A),
    onInk = Color.White,
    well = Color.Black.copy(alpha = 0.06f),
    danger = Color(0xFFC62828),
    cardContainer = Color(0xFFF5EFE9),
    cardAccent = NiagaraOrange,
)

val LocalSheetColors = staticCompositionLocalOf { DarkSheetColors }

/** Shorthand for [SheetColors.ink] of the current theme. */
val SheetInk: Color
    @Composable @ReadOnlyComposable get() = LocalSheetColors.current.ink

/** Shorthand for [SheetColors.onInk] of the current theme. */
val SheetOnInk: Color
    @Composable @ReadOnlyComposable get() = LocalSheetColors.current.onInk
