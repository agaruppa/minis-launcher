package io.github.bonfiglioalessio.openlauncher.ui.components

import android.content.ComponentName
import android.os.Process
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.bonfiglioalessio.openlauncher.data.model.HomeEntry
import io.github.bonfiglioalessio.openlauncher.data.notification.formatNotificationBadge
import io.github.bonfiglioalessio.openlauncher.ui.theme.LocalOverlayText
import io.github.bonfiglioalessio.openlauncher.util.AppIconCache
import io.github.bonfiglioalessio.openlauncher.util.AppIconOverride
import io.github.bonfiglioalessio.openlauncher.util.IconBoundsTarget
import io.github.bonfiglioalessio.openlauncher.util.LocalIconTransitionHost
import io.github.bonfiglioalessio.openlauncher.util.LocalIsHomeSurface
import kotlin.math.roundToInt

/**
 * Column count of the compact Home grid. Four columns keep the auto-organised category folders
 * (and any pinned favourites) on a single 1080x2400 screen without scrolling.
 */
const val HOME_TILE_COLUMNS = 4

/** Folder / app icon box inside one Home grid tile. */
val HomeTileIconSize: Dp = 36.dp

/** Inner icon size of the 2x2 folder preview. */
private val HomeTileFolderInnerIcon: Dp = 12.dp

/**
 * One compact Home cell: icon on top, single-line label underneath.
 * Used for folders, pinned apps and shortcuts so the whole Home list fits on screen.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeEntryTile(
    entry: HomeEntry,
    notificationCount: Int = 0,
    showIcon: Boolean = true,
    showLabel: Boolean = true,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val overlayText = LocalOverlayText.current
    val interactionSource = remember { MutableInteractionSource() }
    val rippleIndication = remember(overlayText) { ripple(color = overlayText.text.copy(alpha = 0.2f)) }
    val typography = MaterialTheme.typography
    val labelStyle = remember(typography, overlayText) {
        typography.bodySmall.copy(
            fontSize = 11.sp,
            lineHeight = 13.sp,
            fontWeight = FontWeight.Medium,
            letterSpacing = 0.sp,
            textAlign = TextAlign.Center,
            shadow = overlayText.shadow,
        )
    }
    val badgeStyle = remember(typography) {
        typography.labelSmall.copy(
            fontSize = 10.sp,
            lineHeight = 10.sp,
            fontWeight = FontWeight.Bold,
            fontFeatureSettings = "tnum",
        )
    }
    val badgeLabel = formatNotificationBadge(notificationCount)
    val label = when (entry) {
        is HomeEntry.App -> entry.appInfo.appLabel
        is HomeEntry.Folder -> entry.name
        is HomeEntry.Shortcut -> entry.label
    }
    val dimmed = entry is HomeEntry.Shortcut && !entry.isEnabled
    val transitionHost = LocalIconTransitionHost.current
    val isHomeSurface = LocalIsHomeSurface.current
    val hostView = LocalView.current
    val density = LocalDensity.current
    val iconSizePx = with(density) { HomeTileIconSize.roundToPx() }
    val currentThumbnailProvider by rememberUpdatedState {
        when (entry) {
            is HomeEntry.App -> AppIconCache.getIfCached(
                packageName = entry.appInfo.packageName,
                userSerialNumber = entry.appInfo.userSerialNumber,
                sizePx = iconSizePx,
                iconOverrideId = AppIconOverride.parse(entry.appInfo.iconOverrideId)?.id,
            )?.asAndroidBitmap()
            else -> null
        }
    }
    // Keeps the shared-element launch animation working from a tile, as it did from a row.
    val iconTarget = remember(transitionHost, entry.stableKey, isHomeSurface, hostView) {
        val apps = when (entry) {
            is HomeEntry.App -> listOf(entry.appInfo)
            is HomeEntry.Folder -> entry.apps.filterNot { it.isPrivateSpace }
            is HomeEntry.Shortcut -> listOf(entry.app)
        }.filterNot { it.isPrivateSpace }
        if (transitionHost == null || apps.isEmpty()) {
            null
        } else {
            IconBoundsTarget(
                appKeys = apps.mapTo(HashSet()) { it.appKey },
                components = apps.mapNotNull { app ->
                    app.activityClassName?.let { ComponentName(app.packageName, it) }
                },
                userHandle = if (entry is HomeEntry.Folder) Process.myUserHandle() else apps.first().userHandle,
                isHomeSurface = isHomeSurface,
                isFolder = entry is HomeEntry.Folder,
                view = hostView,
                thumbnailProvider = { currentThumbnailProvider() },
            )
        }
    }
    if (transitionHost != null && iconTarget != null) {
        DisposableEffect(transitionHost, iconTarget) {
            transitionHost.register(iconTarget)
            onDispose { transitionHost.unregister(iconTarget) }
        }
    }
    val boundsModifier = if (iconTarget != null) {
        Modifier.onGloballyPositioned { coords ->
            val rect = coords.boundsInWindow()
            iconTarget.boundsInWindow.set(
                rect.left.roundToInt(),
                rect.top.roundToInt(),
                rect.right.roundToInt(),
                rect.bottom.roundToInt(),
            )
        }
    } else {
        Modifier
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .combinedClickable(
                interactionSource = interactionSource,
                indication = rippleIndication,
                onClick = onClick,
                onLongClick = onLongClick,
            )
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = boundsModifier,
        ) {
            Box(
                modifier = Modifier.alpha(if (dimmed) 0.45f else 1f),
                contentAlignment = Alignment.Center,
            ) {
                when (entry) {
                    is HomeEntry.App -> if (showIcon) {
                        AppIcon(app = entry.appInfo, size = HomeTileIconSize)
                    }
                    is HomeEntry.Folder -> if (showIcon) {
                        FolderPreviewIcon(
                            apps = entry.apps,
                            boxSize = HomeTileIconSize,
                            iconSize = HomeTileFolderInnerIcon,
                            cornerRadius = 12.dp,
                        )
                    }
                    is HomeEntry.Shortcut -> if (showIcon) {
                        ShortcutIcon(
                            app = entry.app,
                            shortcutId = entry.shortcut.shortcutId,
                            size = HomeTileIconSize,
                            showAppBadge = true,
                        )
                    }
                }
                if (!showIcon) {
                    Spacer(modifier = Modifier.size(0.dp))
                }
            }
            if (badgeLabel != null) {
                NotificationCountBadge(
                    badgeLabel = badgeLabel,
                    badgeStyle = badgeStyle,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 5.dp, y = (-4).dp),
                )
            }
        }
        if (showLabel || !showIcon) {
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = label,
                style = labelStyle,
                color = overlayText.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
