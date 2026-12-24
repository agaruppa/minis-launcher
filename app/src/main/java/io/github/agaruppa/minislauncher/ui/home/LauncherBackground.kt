package io.github.agaruppa.minislauncher.ui.home

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import io.github.agaruppa.minislauncher.ui.theme.AppPalette
import io.github.agaruppa.minislauncher.ui.theme.DEFAULT_DESKTOP_COLOR_HEX
import io.github.agaruppa.minislauncher.ui.theme.parseHexColor
import io.github.agaruppa.minislauncher.util.WallpaperBackground
import io.github.agaruppa.minislauncher.util.WallpaperImageStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Desktop background chosen in Settings → Colors, as the launcher needs it. */
@Immutable
data class DesktopBackground(
    val mode: WallpaperBackground = WallpaperBackground.SYSTEM,
    val colorHex: String = DEFAULT_DESKTOP_COLOR_HEX,
    val imageName: String? = null,
    val blurPercent: Int = 0,
) {
    /** The colour drawn for [WallpaperBackground.COLOR], with the default for a bad value. */
    val color: Color
        get() = parseHexColor(colorHex) ?: parseHexColor(DEFAULT_DESKTOP_COLOR_HEX)!!

    /** True when the launcher paints the background itself instead of the system wallpaper. */
    val drawnByLauncher: Boolean get() = mode != WallpaperBackground.SYSTEM
}

/**
 * Home text polarity over a launcher-drawn background: a light solid colour asks for dark ink,
 * a picture follows the palette (its dim slider darkens it). The system wallpaper keeps the
 * platform's own contrast hint instead — see `shouldUseDarkHomeText`.
 */
fun desktopPrefersDarkText(background: DesktopBackground, palette: AppPalette): Boolean =
    when (background.mode) {
        WallpaperBackground.COLOR -> background.color.luminance() > 0.5f
        WallpaperBackground.IMAGE -> !palette.isDark
        WallpaperBackground.SYSTEM -> !palette.isDark
    }

/**
 * The desktop background layer: nothing at all for the system wallpaper, a solid colour, or the
 * picture the owner picked from the gallery (private copy, dimmed by the Home scrim and blurred
 * by a coarser decode). Drawn behind every Home element, so widgets, folders, cards and labels
 * keep working exactly as before.
 */
@Composable
fun LauncherBackground(
    background: DesktopBackground,
    palette: AppPalette,
    modifier: Modifier = Modifier,
) {
    when (background.mode) {
        WallpaperBackground.SYSTEM -> Unit
        WallpaperBackground.COLOR -> Box(
            modifier = modifier
                .fillMaxSize()
                .background(background.color),
        )
        WallpaperBackground.IMAGE -> {
            val context = LocalContext.current
            val bitmap by produceState<Bitmap?>(
                initialValue = null,
                background.imageName,
                background.blurPercent,
            ) {
                value = withContext(Dispatchers.IO) {
                    WallpaperImageStore.loadBitmap(
                        context = context.applicationContext,
                        name = background.imageName ?: WallpaperImageStore.STORED_NAME,
                        blurPercent = background.blurPercent,
                    )
                }
            }
            val picture = bitmap
            if (picture != null) {
                Image(
                    bitmap = picture.asImageBitmap(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    filterQuality = FilterQuality.High,
                    modifier = modifier.fillMaxSize(),
                )
            } else {
                // A missing or unreadable picture never leaves Home empty: the palette fills in.
                Box(
                    modifier = modifier
                        .fillMaxSize()
                        .background(palette.background),
                )
            }
        }
    }
}
