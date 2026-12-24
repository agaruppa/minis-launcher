package io.github.agaruppa.minislauncher.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow

// Shared text shadow for crisp readability over any wallpaper
val WallpaperTextShadow = Shadow(
    color = Color.Black.copy(alpha = 0.65f),
    offset = Offset(1f, 1f),
    blurRadius = 5f,
)

// Home screen text (renders over wallpaper — always white with shadow)
val HomeTextColor = Color.White
val HomeTextColorDim = Color(0xBDFFFFFF)

/**
 * Text colors for Home components (app rows, clock) that may also be shown inside a sheet:
 * white with a shadow over the wallpaper, overridden by light sheets via [LocalOverlayText].
 */
@Immutable
data class OverlayTextColors(
    val text: Color,
    val textDim: Color,
    /** Null on opaque surfaces, where no shadow is needed. */
    val shadow: Shadow?,
    /** Light veil behind full-screen lists drawn over the wallpaper (A–Z drawer). */
    val listScrim: Color = Color.Black.copy(alpha = 0.16f),
    /** True when the text is dark (light wallpaper or light sheet). */
    val isDarkText: Boolean = false,
    /** Translucent card drawn straight over the desktop background (glance cards, chips). */
    val card: Color = Color(0xCC16161A),
    /** Heavier card: an unread hub chip, a search result panel. */
    val cardStrong: Color = Color(0xE0222228),
    /** Hairline border of [card]. */
    val cardBorder: Color = Color.White.copy(alpha = 0.14f),
    /** Highlighted border (due task, unread chip, highlighted card). */
    val cardBorderStrong: Color = Color.White.copy(alpha = 0.55f),
)

val WallpaperOverlayText = OverlayTextColors(
    text = HomeTextColor,
    textDim = HomeTextColorDim,
    shadow = WallpaperTextShadow,
)

/** Dark text for light wallpapers, with a soft light halo instead of the dark drop shadow. */
val LightWallpaperOverlayText = OverlayTextColors(
    text = Color(0xFF161618),
    textDim = Color(0xBA161618),
    shadow = Shadow(
        color = Color.White.copy(alpha = 0.55f),
        offset = Offset(0f, 1f),
        blurRadius = 4f,
    ),
    listScrim = Color.White.copy(alpha = 0.20f),
    isDarkText = true,
)

val LocalOverlayText = staticCompositionLocalOf { WallpaperOverlayText }

/** Whether Home should use dark text/icons because the wallpaper is light (see MainActivity). */
val LocalHomeDarkText = staticCompositionLocalOf { false }

/** 24-hour times on Home surfaces, from Settings → Clock format; null outside Home (follow the phone). */
val LocalUse24hClock = staticCompositionLocalOf<Boolean?> { null }

// Single accent colour (Niagara-style calm blue, used for highlights and active controls)
val AccentBlue = Color(0xFF7FB3E8)
val AccentBlueDark = Color(0xFF3D7FB8)

// Niagara Launcher orange accent, sampled from the reference screenshot
// (clock digits #DC7606 / #FFDCC0, floating button #E8A25F).
val NiagaraOrange = Color(0xFFE8A25F)
val NiagaraOrangeDeep = Color(0xFFDC7606)
val NiagaraOrangePeach = Color(0xFFFFDCC0)

/** Clock colour over a dark wallpaper: bright enough to stay readable on black. */
val ClockOrangeDark = Color(0xFFF08A24)

/** Clock colour on a light wallpaper / light sheet: the deeper sample orange. */
val ClockOrangeLight = Color(0xFFC25E00)

// Light theme
val LightBackground = Color(0xFFF6F7F9)
val LightOnBackground = Color(0xFF15171A)
val LightSurface = Color(0xFFFFFFFF)
val LightOnSurface = Color(0xFF15171A)
val LightSurfaceVariant = Color(0xFFE8EAEE)
val LightOnSurfaceVariant = Color(0xFF565C66)

// Dark theme — deep graphite, never pure black (Niagara-like)
val DarkBackground = Color(0xFF17191D)
val DarkOnBackground = Color(0xFFF1F3F6)
val DarkSurface = Color(0xFF1F2227)
val DarkOnSurface = Color(0xFFF1F3F6)
val DarkSurfaceVariant = Color(0xFF2A2E35)
val DarkOnSurfaceVariant = Color(0xFFA8B0BC)
/** Hairline dividers between list rows. */
val DividerDark = Color(0x14FFFFFF)
val DividerLight = Color(0x1415171A)
