package io.github.bonfiglioalessio.openlauncher.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.isSpecified
import io.github.bonfiglioalessio.openlauncher.util.AppFontPreset

/**
 * Launcher-wide font chosen in Settings → Appearance → Font, or null for the built-in
 * typography. Read by the theme ([scaledTypography]) and by the clock, whose "Same as app font"
 * option follows it.
 */
val LocalAppFontFamily = staticCompositionLocalOf<FontFamily?> { null }

/** Stored id behind [LocalAppFontFamily], so the clock can resolve "inherit" to a preset id. */
val LocalAppFontPreset = staticCompositionLocalOf { AppFontPreset.DEFAULT.id }

private val LightColorScheme = lightColorScheme(
    primary = AccentBlueDark,
    onPrimary = Color.White,
    secondary = AccentBlueDark,
    onSecondary = Color.White,
    background = LightBackground,
    onBackground = LightOnBackground,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    outlineVariant = DividerLight,
)

private val DarkColorScheme = darkColorScheme(
    primary = AccentBlue,
    onPrimary = Color(0xFF0F1114),
    secondary = AccentBlue,
    onSecondary = Color(0xFF0F1114),
    background = DarkBackground,
    onBackground = DarkOnBackground,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    outlineVariant = DividerDark,
)

@Composable
fun OpenLauncherTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    fontScale: Float = 1f,
    /** Launcher-wide font; null keeps the built-in Josefin Sans / Work Sans typography. */
    fontFamily: FontFamily? = null,
    /** Stored [AppFontPreset] id matching [fontFamily], exposed for the clock. */
    fontPresetId: String = AppFontPreset.DEFAULT.id,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    val typography = remember(fontScale, fontFamily) { scaledTypography(fontScale, fontFamily) }

    CompositionLocalProvider(
        LocalSheetColors provides if (darkTheme) DarkSheetColors else LightSheetColors,
        LocalAppFontFamily provides fontFamily,
        LocalAppFontPreset provides fontPresetId,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
        ) {
            // Texts that rely on the default style (no typography slot picked) still take the
            // app font; with the built-in font nothing changes at all.
            if (fontFamily == null) {
                content()
            } else {
                CompositionLocalProvider(
                    LocalTextStyle provides LocalTextStyle.current.copy(fontFamily = fontFamily),
                    content = content,
                )
            }
        }
    }
}

/**
 * Gives [content] the app typography at [scale], measured from the base sizes rather than
 * the app text size, so Home and the drawer can have their own size.
 */
@Composable
fun AreaTextScale(
    scale: Float,
    content: @Composable () -> Unit,
) {
    val fontFamily = LocalAppFontFamily.current
    val typography = remember(scale, fontFamily) { scaledTypography(scale, fontFamily) }
    MaterialTheme(
        colorScheme = MaterialTheme.colorScheme,
        shapes = MaterialTheme.shapes,
        typography = typography,
        content = content,
    )
}

/** [OpenLauncherTypography] with every font size and line height multiplied by [scale]. */
internal fun scaledTypography(scale: Float, fontFamily: FontFamily? = null): Typography {
    val base = OpenLauncherTypography.withFontFamily(fontFamily)
    if (scale == 1f) return base
    return base.copy(
        displayLarge = base.displayLarge.scaled(scale),
        displayMedium = base.displayMedium.scaled(scale),
        displaySmall = base.displaySmall.scaled(scale),
        headlineLarge = base.headlineLarge.scaled(scale),
        headlineMedium = base.headlineMedium.scaled(scale),
        headlineSmall = base.headlineSmall.scaled(scale),
        titleLarge = base.titleLarge.scaled(scale),
        titleMedium = base.titleMedium.scaled(scale),
        titleSmall = base.titleSmall.scaled(scale),
        bodyLarge = base.bodyLarge.scaled(scale),
        bodyMedium = base.bodyMedium.scaled(scale),
        bodySmall = base.bodySmall.scaled(scale),
        labelLarge = base.labelLarge.scaled(scale),
        labelMedium = base.labelMedium.scaled(scale),
        labelSmall = base.labelSmall.scaled(scale),
    )
}

/** [this] typography with every slot on [fontFamily]; null returns it untouched. */
internal fun Typography.withFontFamily(fontFamily: FontFamily?): Typography {
    if (fontFamily == null) return this
    return copy(
        displayLarge = displayLarge.copy(fontFamily = fontFamily),
        displayMedium = displayMedium.copy(fontFamily = fontFamily),
        displaySmall = displaySmall.copy(fontFamily = fontFamily),
        headlineLarge = headlineLarge.copy(fontFamily = fontFamily),
        headlineMedium = headlineMedium.copy(fontFamily = fontFamily),
        headlineSmall = headlineSmall.copy(fontFamily = fontFamily),
        titleLarge = titleLarge.copy(fontFamily = fontFamily),
        titleMedium = titleMedium.copy(fontFamily = fontFamily),
        titleSmall = titleSmall.copy(fontFamily = fontFamily),
        bodyLarge = bodyLarge.copy(fontFamily = fontFamily),
        bodyMedium = bodyMedium.copy(fontFamily = fontFamily),
        bodySmall = bodySmall.copy(fontFamily = fontFamily),
        labelLarge = labelLarge.copy(fontFamily = fontFamily),
        labelMedium = labelMedium.copy(fontFamily = fontFamily),
        labelSmall = labelSmall.copy(fontFamily = fontFamily),
    )
}

private fun TextStyle.scaled(scale: Float): TextStyle = copy(
    fontSize = if (fontSize.isSpecified) fontSize * scale else fontSize,
    lineHeight = if (lineHeight.isSpecified) lineHeight * scale else lineHeight,
)
