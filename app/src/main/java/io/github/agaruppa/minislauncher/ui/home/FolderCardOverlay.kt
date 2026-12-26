package io.github.agaruppa.minislauncher.ui.home

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import io.github.agaruppa.minislauncher.R
import io.github.agaruppa.minislauncher.data.model.HomeEntry
import io.github.agaruppa.minislauncher.ui.components.LocalInvertOutlineIcons
import io.github.agaruppa.minislauncher.ui.theme.LocalOverlayText
import io.github.agaruppa.minislauncher.ui.theme.LocalSheetColors
import io.github.agaruppa.minislauncher.ui.theme.OverlayTextColors
import io.github.agaruppa.minislauncher.ui.theme.WallpaperOverlayText
import io.github.agaruppa.minislauncher.util.DEFAULT_FOLDER_CARD_SIDE_INSET_DP
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

private val CardEnterEasing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)
private val CardExitEasing = CubicBezierEasing(0.3f, 0f, 0.8f, 0.15f)
private const val CARD_ENTER_MS = 300
private const val CARD_EXIT_MS = 200
private const val CARD_SETTLE_MS = 180
private const val CARD_DISMISS_FRACTION = 0.25f
private const val CARD_DISMISS_VELOCITY = 1_400f

internal val FolderCardGap = 8.dp

/** Vertical breathing room between the card and the safe areas; also the row gap anchor. */
internal val FolderCardMargin = 16.dp

/**
 * Ceiling of the card width: on a tablet the card follows the side inset only up to this
 * width, so it never stretches across the whole screen.
 */
internal val FolderCardMaxWidth = 400.dp

/** The card never gets narrower than this, whatever the side inset on a tiny screen. */
internal val FolderCardMinWidth = 200.dp

internal val FolderCardMaxHeight = 420.dp
internal val FolderCardCorner = 24.dp

/**
 * Width of the folder card: the screen minus [sideInset] on both sides (the setting in
 * Settings -> Home -> Folders), clamped between [FolderCardMinWidth] and [maxWidth].
 * Pure so it can be unit-tested without a layout.
 */
internal fun folderCardWidth(
    containerWidth: Dp,
    sideInset: Dp,
    maxWidth: Dp = FolderCardMaxWidth,
): Dp = minOf(maxWidth, (containerWidth - sideInset * 2).coerceAtLeast(FolderCardMinWidth))

/**
 * Where the anchored folder card goes: right under the folder row ([anchor]), or above it
 * when it does not fit below, otherwise clamped inside the safe area. Pure so it can be
 * unit-tested without a layout.
 *
 * @param anchor bounds of the tapped folder row in container coordinates.
 * @param sideMargin horizontal margin used to keep the card inside the container; defaults
 *   to [margin]. The card is centred, so with a width of `screenWidth - 2 * inset` this is
 *   the side inset itself.
 * @return top-left corner of the card in container coordinates.
 */
internal fun placeFolderCard(
    anchor: Rect?,
    containerSize: Size,
    cardSize: Size,
    topInset: Float,
    bottomInset: Float,
    gap: Float,
    margin: Float,
    sideMargin: Float = margin,
): Offset {
    val minX = sideMargin
    val maxX = (containerSize.width - cardSize.width - sideMargin).coerceAtLeast(minX)
    val x = ((containerSize.width - cardSize.width) / 2f).coerceIn(minX, maxX)
    val minY = topInset + margin
    val maxY = (containerSize.height - bottomInset - margin - cardSize.height).coerceAtLeast(minY)
    val y = if (anchor == null) {
        ((containerSize.height - cardSize.height) / 2f).coerceIn(minY, maxY)
    } else {
        val below = anchor.bottom + gap
        val above = anchor.top - gap - cardSize.height
        when {
            below <= maxY -> below.coerceAtLeast(minY)
            above >= minY -> above.coerceAtMost(maxY)
            else -> maxY
        }
    }
    return Offset(x, y)
}

/**
 * Folder "pop-up card" drawn in place of the tapped Home folder row: a warm, rounded card
 * anchored under the row (or above it when it does not fit), over a scrim that freezes the
 * Home list behind it. Lives in the caller's window (a child of Home's root `Box`), so it
 * inherits the theme and icon pack and costs no extra window.
 *
 * Shown while [item] is non-null; the last item stays on screen during the exit animation.
 * Dismiss: scrim tap, Back, a downward drag/fling on the card, or a pull past the top of an
 * inner list. Scale, alpha and slide are read only inside `graphicsLayer`, so the entrance
 * and the drag never recompose the card.
 */
@Composable
fun BoxScope.FolderCardOverlay(
    item: HomeEntry.Folder?,
    anchor: Rect?,
    onDismiss: () -> Unit,
    sideInset: Dp = DEFAULT_FOLDER_CARD_SIDE_INSET_DP.dp,
    maxWidth: Dp = FolderCardMaxWidth,
    content: @Composable ColumnScope.(HomeEntry.Folder) -> Unit,
) {
    val visible = item != null
    // Plain holders, not state: only read while composing [item] or the exit frames.
    val lastItem = remember { arrayOfNulls<Any>(1) }
    if (item != null) lastItem[0] = item
    val lastAnchor = remember { object { var rect: Rect? = null } }
    if (item != null) lastAnchor.rect = anchor
    var mounted by remember { mutableStateOf(false) }
    val progress = remember { Animatable(0f) }
    val dragOffset = remember { mutableFloatStateOf(0f) }
    val cardHeight = remember { IntArray(1) }
    var containerSize by remember { mutableStateOf(IntSize.Zero) }
    var cardSize by remember { mutableStateOf(IntSize.Zero) }
    val scope = rememberCoroutineScope()
    val currentOnDismiss by rememberUpdatedState(onDismiss)
    val density = LocalDensity.current
    val focusRequester = remember { FocusRequester() }
    val view = LocalView.current

    LaunchedEffect(visible) {
        if (visible) {
            mounted = true
            dragOffset.floatValue = 0f
            progress.animateTo(1f, tween(CARD_ENTER_MS, easing = CardEnterEasing))
        } else {
            progress.animateTo(0f, tween(CARD_EXIT_MS, easing = CardExitEasing))
            mounted = false
            lastItem[0] = null
            lastAnchor.rect = null
        }
    }

    if (!visible && !mounted) return
    @Suppress("UNCHECKED_CAST")
    val shown = (item ?: lastItem[0]) as? HomeEntry.Folder ?: return

    LaunchedEffect(shown.id) {
        runCatching { focusRequester.requestFocus() }
        runCatching { view.announceForAccessibility(shown.name) }
    }

    BackHandler(enabled = visible) { currentOnDismiss() }

    fun settle(velocity: Float) {
        val height = cardHeight[0].toFloat()
        val pulled = dragOffset.floatValue
        if (height > 0f && (pulled > height * CARD_DISMISS_FRACTION || (pulled > 0f && velocity > CARD_DISMISS_VELOCITY))) {
            currentOnDismiss()
        } else if (pulled > 0f) {
            scope.launch {
                animate(pulled, 0f, animationSpec = tween(CARD_SETTLE_MS, easing = CardEnterEasing)) { value, _ ->
                    dragOffset.floatValue = value
                }
            }
        }
    }

    val dragState = rememberDraggableState { delta ->
        dragOffset.floatValue = (dragOffset.floatValue + delta).coerceAtLeast(0f)
    }
    val nestedScroll = remember {
        object : NestedScrollConnection {
            // Pushing up while the card is pulled down: lift the card back first.
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                val pulled = dragOffset.floatValue
                if (available.y < 0f && pulled > 0f) {
                    val used = maxOf(available.y, -pulled)
                    dragOffset.floatValue = pulled + used
                    return Offset(0f, used)
                }
                return Offset.Zero
            }

            // A list already at its top hands the leftover downward drag to the card.
            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput && available.y > 0f) {
                    dragOffset.floatValue += available.y
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (dragOffset.floatValue > 0f) {
                    settle(available.y)
                    return available
                }
                return Velocity.Zero
            }
        }
    }

    val colors = LocalSheetColors.current
    val closeLabel = stringResource(R.string.sheet_close_cd)
    val gapPx = with(density) { FolderCardGap.toPx() }
    val marginPx = with(density) { FolderCardMargin.toPx() }
    val topInsetPx = WindowInsets.statusBars
        .union(WindowInsets.displayCutout)
        .getTop(density)
        .toFloat()
    val bottomInsetPx = WindowInsets.navigationBars
        .union(WindowInsets.ime)
        .getBottom(density)
        .toFloat()

    Box(
        modifier = Modifier
            .matchParentSize()
            .onSizeChanged { containerSize = it },
    ) {
        // Scrim: dims and freezes the Home list behind the card; a tap closes the card.
        Box(
            modifier = Modifier
                .matchParentSize()
                .graphicsLayer { alpha = progress.value }
                .background(colors.scrim)
                .pointerInput(Unit) { detectTapGestures { currentOnDismiss() } }
                .semantics {
                    contentDescription = closeLabel
                    onClick { currentOnDismiss(); true }
                },
        )

        val containerDp = with(density) { containerSize.width.toDp() }
        val cardWidth = folderCardWidth(containerDp, sideInset, maxWidth)
        // Centre the card exactly: whatever the min/max clamps did to its width, the gap left
        // on both sides stays equal and never lets the card poke out of the container.
        val cardSideMarginPx = with(density) { ((containerDp - cardWidth) / 2).coerceAtLeast(0.dp).toPx() }
        val availableHeight = with(density) {
            (containerSize.height - topInsetPx - bottomInsetPx - marginPx * 2).toDp()
        }.coerceAtLeast(160.dp)
        val cardMaxHeight = minOf(FolderCardMaxHeight, availableHeight)
        val placedOffset = if (containerSize != IntSize.Zero && cardSize != IntSize.Zero) {
            placeFolderCard(
                anchor = lastAnchor.rect,
                containerSize = Size(containerSize.width.toFloat(), containerSize.height.toFloat()),
                cardSize = Size(cardSize.width.toFloat(), cardSize.height.toFloat()),
                topInset = topInsetPx,
                bottomInset = bottomInsetPx,
                gap = gapPx,
                margin = marginPx,
                sideMargin = cardSideMarginPx,
            )
        } else {
            null
        }
        val placed = placedOffset != null
        val offsetX = placedOffset?.x ?: 0f
        val offsetY = placedOffset?.y ?: 0f

        Column(
            modifier = Modifier
                .align(Alignment.TopStart)
                .offset { IntOffset(offsetX.roundToInt(), offsetY.roundToInt()) }
                .width(cardWidth)
                .heightIn(max = cardMaxHeight)
                .onSizeChanged {
                    cardSize = it
                    cardHeight[0] = it.height
                }
                .focusRequester(focusRequester)
                .focusable()
                .semantics {
                    paneTitle = shown.name
                    isTraversalGroup = true
                }
                .graphicsLayer {
                    val p = progress.value
                    val h = cardHeight[0].toFloat()
                    val anchorCenterY = lastAnchor.rect?.center?.y ?: (offsetY + h / 2f)
                    val cardCenterY = offsetY + h / 2f
                    val s = 0.86f + 0.14f * p
                    scaleX = s
                    scaleY = s
                    translationY = (anchorCenterY - cardCenterY) * (1f - p) * 0.6f + dragOffset.floatValue
                    alpha = if (placed) p else 0f
                }
                .clip(RoundedCornerShape(FolderCardCorner))
                .background(colors.cardContainer)
                .nestedScroll(nestedScroll)
                .draggable(
                    state = dragState,
                    orientation = Orientation.Vertical,
                    enabled = visible,
                    onDragStopped = { velocity -> settle(velocity) },
                ),
        ) {
            // The card can be lighter or darker than the scheme around it (Settings → Colors),
            // so its ink and outline icons follow the card itself.
            val cardInk = colors.cardInk
            val darkCardInk = cardInk.luminance() < 0.5f
            val overlayText = if (darkCardInk) {
                OverlayTextColors(
                    text = cardInk,
                    textDim = cardInk.copy(alpha = 0.74f),
                    shadow = null,
                    isDarkText = true,
                )
            } else {
                WallpaperOverlayText.copy(
                    text = cardInk,
                    textDim = cardInk.copy(alpha = 0.74f),
                )
            }
            CompositionLocalProvider(
                LocalInvertOutlineIcons provides darkCardInk,
                LocalOverlayText provides overlayText,
                LocalContentColor provides cardInk,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                ) {
                    content(shown)
                }
            }
        }
    }
}
