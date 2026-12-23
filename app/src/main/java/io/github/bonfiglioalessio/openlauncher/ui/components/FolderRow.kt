package io.github.bonfiglioalessio.openlauncher.ui.components

import android.content.ComponentName
import android.os.Process
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.bonfiglioalessio.openlauncher.R
import io.github.bonfiglioalessio.openlauncher.data.model.AppInfo
import io.github.bonfiglioalessio.openlauncher.data.model.HomeEntry
import io.github.bonfiglioalessio.openlauncher.data.notification.formatNotificationBadge
import io.github.bonfiglioalessio.openlauncher.ui.theme.LocalOverlayText
import io.github.bonfiglioalessio.openlauncher.util.FolderIconStyle
import io.github.bonfiglioalessio.openlauncher.util.folderIconBoxDp
import io.github.bonfiglioalessio.openlauncher.util.folderIconCellDp
import io.github.bonfiglioalessio.openlauncher.util.folderIconCornerDp
import io.github.bonfiglioalessio.openlauncher.util.folderIconGapDp
import io.github.bonfiglioalessio.openlauncher.util.folderIconScale
import io.github.bonfiglioalessio.openlauncher.ui.theme.HomeTextColor
import io.github.bonfiglioalessio.openlauncher.ui.theme.WallpaperTextShadow
import io.github.bonfiglioalessio.openlauncher.util.IconBoundsTarget
import io.github.bonfiglioalessio.openlauncher.util.LocalIconTransitionHost
import io.github.bonfiglioalessio.openlauncher.util.LocalIsHomeSurface
import kotlin.math.roundToInt

@Composable
fun FolderPreviewIcon(
    apps: List<AppInfo>,
    boxSize: Dp = 38.dp,
    iconSize: Dp = 14.dp,
    cornerRadius: Dp = 14.dp,
    /** Gap between the 2x2 cells; scales with the box on dense Home rows. */
    cellGap: Dp = 2.dp,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .size(boxSize)
            .clip(shape)
            .background(LocalOverlayText.current.text.copy(alpha = 0.08f))
            .border(width = 1.dp, color = LocalOverlayText.current.text.copy(alpha = 0.14f), shape = shape),
        contentAlignment = Alignment.Center,
    ) {
        val previewApps = apps.take(4)
        if (previewApps.isEmpty()) {
            Icon(
                painter = painterResource(R.drawable.ic_folder),
                contentDescription = null,
                tint = LocalOverlayText.current.text.copy(alpha = 0.72f),
                modifier = Modifier.size(boxSize * 0.52f),
            )
        } else {
            Column(
                verticalArrangement = Arrangement.spacedBy(cellGap),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                for (rowIdx in 0 until 2) {
                    val first = previewApps.getOrNull(rowIdx * 2)
                    val second = previewApps.getOrNull(rowIdx * 2 + 1)
                    if (first != null || second != null) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(cellGap),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            MiniFolderSlot(first, iconSize)
                            MiniFolderSlot(second, iconSize)
                        }
                    } else {
                        Spacer(modifier = Modifier.size(iconSize))
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniFolderSlot(
    app: AppInfo?,
    iconSize: Dp,
) {
    if (app != null) {
        AppIcon(app = app, size = iconSize)
    } else {
        Spacer(modifier = Modifier.size(iconSize))
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FolderRow(
    folder: HomeEntry.Folder,
    notificationCount: Int = 0,
    showIcon: Boolean = true,
    showLabel: Boolean = true,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onSwipeAction: (() -> Unit)? = null,
    swipeDirection: Float = 1f,
    onBounds: ((Rect) -> Unit)? = null,
    modifier: Modifier = Modifier,
    /** Padding above and below the row, in dp: 10 dp by default, Home widens it with its row spacing. */
    rowVerticalPadding: Dp = 10.dp,
    /** Minimum height of the row when the icon is hidden (text-only list): 48 dp unless Home lowers it. */
    rowMinHeight: Dp = 48.dp,
    /** Folder icon style: 2x2 app preview (default) or one icon of the folder category. */
    iconStyle: FolderIconStyle = FolderIconStyle.GRID,
    /**
     * The owner's Home row spacing step, in dp. Negative values tighten the rows, so the folder
     * box (both styles) shrinks with them through [folderIconBoxDp] instead of sticking out of
     * the row; 0 and positive values keep the built-in 38 dp look.
     */
    rowSpacingExtra: Int = 0,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val overlayText = LocalOverlayText.current
    val rippleIndication = remember(overlayText) { ripple(color = overlayText.text.copy(alpha = 0.2f)) }
    val typography = MaterialTheme.typography
    val labelStyle = remember(typography, overlayText) {
        typography.bodyLarge.copy(shadow = overlayText.shadow)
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
    val swipeOffsetPx = remember { mutableFloatStateOf(0f) }
    val effectiveShowLabel = showLabel || !showIcon
    val iconOnly = showIcon && !effectiveShowLabel
    val transitionHost = LocalIconTransitionHost.current
    val isHomeSurface = LocalIsHomeSurface.current
    val hostView = LocalView.current
    val publicFolderApps = remember(folder.apps) { folder.apps.filterNot { it.isPrivateSpace } }
    val folderTarget = remember(transitionHost, folder.id, publicFolderApps, isHomeSurface, hostView) {
        if (transitionHost == null || publicFolderApps.isEmpty()) {
            null
        } else {
            IconBoundsTarget(
                appKeys = publicFolderApps.map { it.appKey }.toSet(),
                components = publicFolderApps.mapNotNull { app ->
                    app.activityClassName?.let { ComponentName(app.packageName, it) }
                },
                userHandle = Process.myUserHandle(),
                isHomeSurface = isHomeSurface,
                isFolder = true,
                view = hostView,
            )
        }
    }
    if (transitionHost != null && folderTarget != null) {
        DisposableEffect(transitionHost, folderTarget) {
            transitionHost.register(folderTarget)
            onDispose { transitionHost.unregister(folderTarget) }
        }
    }

    val boundsModifier = if (folderTarget != null) {
        Modifier.onGloballyPositioned { coords ->
            val rect = coords.boundsInWindow()
            folderTarget.boundsInWindow.set(
                rect.left.roundToInt(),
                rect.top.roundToInt(),
                rect.right.roundToInt(),
                rect.bottom.roundToInt(),
            )
        }
    } else {
        Modifier
    }

    Row(
        modifier = modifier
            .then(
                when {
                    iconOnly -> Modifier.defaultMinSize(minWidth = 48.dp)
                    !showIcon -> Modifier.fillMaxWidth().defaultMinSize(minHeight = rowMinHeight)
                    else -> Modifier.fillMaxWidth()
                },
            )
            .then(if (!showIcon) boundsModifier else Modifier)
            .then(
                if (onBounds != null) {
                    Modifier.onGloballyPositioned { coords -> onBounds(coords.boundsInWindow()) }
                } else {
                    Modifier
                },
            )
            .graphicsLayer {
                translationX = swipeOffsetPx.floatValue
            }
            .then(if (iconOnly) Modifier.clip(RoundedCornerShape(12.dp)) else Modifier)
            .then(if (!effectiveShowLabel) Modifier.semantics { contentDescription = folder.name } else Modifier)
            .combinedClickable(
                interactionSource = interactionSource,
                indication = rippleIndication,
                onClick = onClick,
                onLongClick = onLongClick,
            )
            .horizontalSwipeNudge(
                swipeOffsetPx = swipeOffsetPx,
                onSwipeAction = onSwipeAction,
                swipeDirection = swipeDirection,
            )
            .padding(
                top = rowVerticalPadding,
                bottom = rowVerticalPadding,
                end = if (iconOnly) 16.dp else 0.dp,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (showIcon) {
            // 38 dp at 0 dp spacing and for every positive value; negative spacing shrinks the
            // box (and everything inside it) down to 24 dp at -28 dp, so dense rows never get a
            // folder icon taller than their own text line.
            val iconBox = folderIconBoxDp(rowSpacingExtra).dp
            val iconCorner = folderIconCornerDp(rowSpacingExtra).dp
            val iconCell = folderIconCellDp(rowSpacingExtra).dp
            val iconGap = folderIconGapDp(rowSpacingExtra).dp
            val badgeShift = folderIconScale(rowSpacingExtra)
            Box(
                contentAlignment = Alignment.Center,
                modifier = boundsModifier,
            ) {
                if (iconStyle == FolderIconStyle.CATEGORY) {
                    FolderCategoryIcon(
                        name = folder.name,
                        apps = folder.apps,
                        boxSize = iconBox,
                        cornerRadius = iconCorner,
                    )
                } else {
                    FolderPreviewIcon(
                        apps = folder.apps,
                        boxSize = iconBox,
                        iconSize = iconCell,
                        cornerRadius = iconCorner,
                        cellGap = iconGap,
                    )
                }
                if (badgeLabel != null) {
                    NotificationCountBadge(
                        badgeLabel = badgeLabel,
                        badgeStyle = badgeStyle,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            // The 5 dp / -4 dp overhang follows the box, so a 24 dp folder keeps
                            // its badge on the corner instead of hanging off a shrunken icon.
                            .offset(x = (5f * badgeShift).dp, y = (-4f * badgeShift).dp),
                    )
                }
            }
        }

        if (effectiveShowLabel) {
            if (showIcon) {
                Spacer(modifier = Modifier.width(18.dp))
            }
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = folder.name,
                    style = labelStyle,
                    color = LocalOverlayText.current.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (!showIcon && badgeLabel != null) {
                    Spacer(modifier = Modifier.width(8.dp))
                    NotificationCountBadge(
                        badgeLabel = badgeLabel,
                        badgeStyle = badgeStyle,
                    )
                }
            }
        }
    }
}
