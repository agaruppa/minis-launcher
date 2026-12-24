package io.github.agaruppa.minislauncher.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/** The palette picked in Settings → Colors; the theme provides it for the whole launcher. */
val LocalAppPalette = staticCompositionLocalOf { AppPalettes.MinisDark }

/** Card drawn over the desktop background, from the current palette. */
val OverlayCard: Color
    @Composable @ReadOnlyComposable get() = LocalOverlayText.current.card

/** Heavier overlay card (unread hub chip, search panel). */
val OverlayCardStrong: Color
    @Composable @ReadOnlyComposable get() = LocalOverlayText.current.cardStrong

/** Hairline border of [OverlayCard]. */
val OverlayCardBorder: Color
    @Composable @ReadOnlyComposable get() = LocalOverlayText.current.cardBorder

/** Highlighted border of [OverlayCard]. */
val OverlayCardBorderStrong: Color
    @Composable @ReadOnlyComposable get() = LocalOverlayText.current.cardBorderStrong

/** Text colour of the current palette over the desktop background. */
val OverlayInk: Color
    @Composable @ReadOnlyComposable get() = LocalOverlayText.current.text

/** Secondary text colour of the current palette over the desktop background. */
val OverlayInkDim: Color
    @Composable @ReadOnlyComposable get() = LocalOverlayText.current.textDim

/** Accent colour of the current palette. */
val PaletteAccent: Color
    @Composable @ReadOnlyComposable get() = LocalAppPalette.current.primary
