package io.github.bonfiglioalessio.openlauncher.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.bonfiglioalessio.openlauncher.R
import io.github.bonfiglioalessio.openlauncher.data.category.AppCategory
import io.github.bonfiglioalessio.openlauncher.data.category.categoryForFolderName
import io.github.bonfiglioalessio.openlauncher.data.model.AppInfo
import io.github.bonfiglioalessio.openlauncher.ui.theme.LocalOverlayText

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
 * One icon per Home folder (Settings → Appearance → Home → Folder icon → Category icon).
 *
 * The folder's category comes from its name (the auto organiser names folders after
 * [AppCategory.displayName]); the glyph is tinted with [categoryAccent] inside the same rounded
 * box [FolderPreviewIcon] uses, so rows keep their height, alignment and badge offset.
 *
 * [boxSize] is the 38 dp default on a normal Home row and the shrunk box of
 * `folderIconBoxDp(rowSpacingExtra)` (down to 24 dp at -28 dp spacing) on a dense one; the
 * glyph (`boxSize * 0.58f`), the corner radius and the fallback app icon follow it, so both
 * folder styles shrink by the same amount and stay the same height as the row's text line.
 *
 * Fallbacks, never a crash: a folder whose name matches no category shows the icon of its first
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
