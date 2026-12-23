package io.github.agaruppa.minislauncher.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.agaruppa.minislauncher.R
import io.github.agaruppa.minislauncher.data.category.AppCategory
import io.github.agaruppa.minislauncher.data.category.categoryForFolderName
import io.github.agaruppa.minislauncher.data.model.AppInfo
import io.github.agaruppa.minislauncher.ui.theme.LocalOverlayText
import io.github.agaruppa.minislauncher.util.AppIconCache
import io.github.agaruppa.minislauncher.util.BUILTIN_OUTLINE_ICON_PACK
import kotlin.math.roundToInt

/** 24 dp vector glyph drawn for a category folder; every category has its own. */
internal fun categoryIconRes(category: AppCategory): Int = when (category) {
    AppCategory.AI -> R.drawable.ic_category_ai
    AppCategory.INTERNET -> R.drawable.ic_category_internet
    AppCategory.MESSENGERS -> R.drawable.ic_category_messengers
    AppCategory.SOCIAL -> R.drawable.ic_category_social
    AppCategory.MAIL -> R.drawable.ic_category_mail
    AppCategory.BANKS -> R.drawable.ic_category_finance
    AppCategory.PHOTO -> R.drawable.ic_category_photo
    AppCategory.MUSIC -> R.drawable.ic_category_music
    AppCategory.VIDEO -> R.drawable.ic_category_video
    AppCategory.MAPS -> R.drawable.ic_category_maps
    AppCategory.SHOPPING -> R.drawable.ic_category_shopping
    AppCategory.FILES -> R.drawable.ic_folder
    AppCategory.GAMES -> R.drawable.ic_category_games
    AppCategory.UTILITIES -> R.drawable.ic_category_tools
    AppCategory.OTHER -> R.drawable.ic_apps
}

/** Tint of the category glyph, picked to read on both the dark and the light Home. */
internal fun categoryAccent(category: AppCategory): Color = when (category) {
    AppCategory.AI -> Color(0xFFA78BFA)
    AppCategory.INTERNET -> Color(0xFF38BDF8)
    AppCategory.MESSENGERS -> Color(0xFF34D399)
    AppCategory.SOCIAL -> Color(0xFFF472B6)
    AppCategory.MAIL -> Color(0xFF60A5FA)
    AppCategory.BANKS -> Color(0xFFFBBF24)
    AppCategory.PHOTO -> Color(0xFFFB7185)
    AppCategory.MUSIC -> Color(0xFFFB923C)
    AppCategory.VIDEO -> Color(0xFF818CF8)
    AppCategory.MAPS -> Color(0xFF2DD4BF)
    AppCategory.SHOPPING -> Color(0xFFE879F9)
    AppCategory.FILES -> Color(0xFF94A3B8)
    AppCategory.GAMES -> Color(0xFFF87171)
    AppCategory.UTILITIES -> Color(0xFF22D3EE)
    AppCategory.OTHER -> Color(0xFFCBD5E1)
}

/**
 * Whether the folder icon may draw with what it has right now.
 *
 * With no pack the coloured fallbacks are the right answer. With a pack the glyph has to be
 * there first — either the rendered bitmap or the pack's monochrome verdict — otherwise the row
 * would show one frame of the coloured stand-in and then swap to the pack, the flash the owner
 * reported. While this is false the icon draws an empty box.
 */
internal fun folderIconReady(
    packKey: String?,
    cachedGlyph: ImageBitmap?,
    knownMonochrome: Boolean?,
): Boolean = packKey == null || cachedGlyph != null || knownMonochrome != null

/**
 * One icon per Home folder (Settings → Icons → Folder icon → Category icon).
 *
 * The folder's category comes from its name (the auto organiser names folders after
 * [AppCategory.displayName]). With an icon pack selected the category icon comes from that pack,
 * so a folder looks like the apps inside it: the built-in outline pack renders the matching
 * outline glyph, a third-party pack is asked for a drawable with the category's name.
 *
 * With a monochrome pack (the built-in outline pack, or any pack whose glyphs carry no colour)
 * every folder looks the same, whatever its name:
 *  1. a known category → that category's outline glyph;
 *  2. a name that is not a category but matches a keyword ("News", "Work", "Phone", …) → the
 *     matching outline glyph;
 *  3. anything else (a freshly made folder such as "Moi") → the neutral folder outline glyph.
 * In all three cases the glyph is drawn white (inverted on a light theme) and never on the
 * accent plate. A coloured pack keeps the old behaviour: the pack drawable, otherwise the first
 * app's icon, otherwise the bundled vector on its accent plate.
 *
 * [boxSize] is the 38 dp default on a normal Home row and the shrunk box of
 * `folderIconBoxDp(rowSpacingExtra)` (down to 24 dp at -28 dp spacing) on a dense one; the
 * glyph (`boxSize * 0.58f`), the corner radius and the fallback app icon follow it, so both
 * folder styles shrink by the same amount and stay the same height as the row's text line.
 *
 * Fallbacks, never a crash: a folder with no category and no pack keeps the icon of its first
 * app; a folder with no apps at all shows the generic folder glyph in the neutral overlay tint.
 */
@Composable
fun FolderCategoryIcon(
    name: String,
    apps: List<AppInfo>,
    boxSize: Dp = 38.dp,
    cornerRadius: Dp = 14.dp,
    modifier: Modifier = Modifier,
) {
    val category = remember(name) { categoryForFolderName(name) }
    val firstApp = remember(apps) { apps.firstOrNull { !it.isPrivateSpace } ?: apps.firstOrNull() }
    val packKey = LocalIconPackKey.current
    val densityDpi = LocalContext.current.resources.displayMetrics.densityDpi
    val iconPx = with(LocalDensity.current) { (boxSize * 0.86f).roundToPx() }
    // Whatever the pack already rendered, read synchronously before the first frame: a folder
    // row that re-enters composition (scroll, back from Settings) shows its real icon at once.
    val knownGlyph = remember(category, packKey, iconPx, name) {
        when {
            packKey == null -> null
            category != null -> AppIconCache.peekCategoryIcon(category, iconPx) ?: AppIconCache.renderCategoryIconNow(category, iconPx)
            else -> AppIconCache.peekFolderOutlineGlyph(name, iconPx) ?: AppIconCache.renderFolderOutlineNow(name, iconPx)
        }
    }
    val knownMonochrome = remember(packKey) { if (packKey == null) null else AppIconCache.peekPackMonochrome() }
    var packIcon by remember(category, packKey, iconPx, name) { mutableStateOf(knownGlyph) }
    var monochromePack by remember(packKey) { mutableStateOf(knownMonochrome == true) }
    var resolved by remember(category, packKey, iconPx, name) {
        mutableStateOf(folderIconReady(packKey, knownGlyph, knownMonochrome))
    }
    LaunchedEffect(category, packKey, iconPx, name) {
        if (packKey == null) {
            packIcon = null
            monochromePack = false
            resolved = true
            return@LaunchedEffect
        }
        if (category != null) {
            val loaded = AppIconCache.loadCategoryIcon(category, iconPx, densityDpi)
            if (loaded != null) {
                packIcon = loaded
                monochromePack = false
            } else {
                packIcon = null
                monochromePack = AppIconCache.isActivePackMonochrome(densityDpi)
            }
        } else {
            val mono = AppIconCache.isActivePackMonochrome(densityDpi)
            monochromePack = mono
            packIcon = if (mono || packKey == BUILTIN_OUTLINE_ICON_PACK) {
                AppIconCache.loadFolderOutlineGlyph(name, iconPx, densityDpi)
            } else {
                null
            }
        }
        resolved = true
    }
    val packed = packIcon
    if (!resolved) {
        // The pack's glyph is still being resolved: an empty box for a frame is what the owner
        // asked for instead of the coloured stand-in that used to flash here.
        Box(modifier = modifier.size(boxSize))
        return
    }
    if (packed != null) {
        Box(modifier = modifier.size(boxSize), contentAlignment = Alignment.Center) {
            Image(
                bitmap = packed,
                contentDescription = null,
                colorFilter = if (packKey == BUILTIN_OUTLINE_ICON_PACK && LocalInvertOutlineIcons.current) {
                    InvertRgbColorFilter
                } else {
                    null
                },
                modifier = Modifier.size(boxSize),
            )
        }
        return
    }
    // Monochrome pack: white outline vector, never the accent plate. A folder with no category
    // and no keyword match gets the neutral folder glyph so every folder looks alike.
    if (monochromePack) {
        val tint = if (LocalInvertOutlineIcons.current) Color.Black else Color.White
        Box(modifier = modifier.size(boxSize), contentAlignment = Alignment.Center) {
            Icon(
                painter = painterResource(category?.let { categoryIconRes(it) } ?: R.drawable.ic_folder),
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(boxSize * 0.58f),
            )
        }
        return
    }
    if (category == null && firstApp != null) {
        AppIcon(app = firstApp, size = boxSize, modifier = modifier)
        return
    }
    val shape = RoundedCornerShape(cornerRadius)
    val accent = category?.let { categoryAccent(it) } ?: LocalOverlayText.current.text
    Box(
        modifier = modifier
            .size(boxSize)
            .clip(shape)
            .background(accent.copy(alpha = 0.16f))
            .border(width = 1.dp, color = accent.copy(alpha = 0.30f), shape = shape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(category?.let { categoryIconRes(it) } ?: R.drawable.ic_folder),
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(boxSize * 0.58f),
        )
    }
}
