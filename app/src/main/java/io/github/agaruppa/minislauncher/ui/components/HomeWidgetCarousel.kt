package io.github.agaruppa.minislauncher.ui.components

import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetProviderInfo
import android.content.ComponentName
import android.widget.FrameLayout
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import io.github.agaruppa.minislauncher.ui.theme.LocalOverlayText
import io.github.agaruppa.minislauncher.data.model.CarouselSlot
import io.github.agaruppa.minislauncher.data.model.WIDGET_CORNER_RADIUS_AUTO
import io.github.agaruppa.minislauncher.data.model.WidgetCarouselHeight
import io.github.agaruppa.minislauncher.data.model.buildCarouselSlots
import io.github.agaruppa.minislauncher.data.widget.HomeWidgetHostManager
import io.github.agaruppa.minislauncher.data.widget.OpenLauncherAppWidgetHostView
import io.github.agaruppa.minislauncher.ui.home.ResolvedHomeWidget
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.absoluteValue
import kotlin.math.roundToInt
import io.github.agaruppa.minislauncher.util.MIN_WIDGET_CAROUSEL_HEIGHT_DP

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeWidgetCarousel(
    hasGlanceContent: Boolean,
    glanceContent: @Composable () -> Unit,
    widgets: List<ResolvedHomeWidget>,
    hostManager: HomeWidgetHostManager,
    carouselHeight: WidgetCarouselHeight,
    /**
     * Adjustment of the widget box height in dp (0 or negative), so tightening the spacing
     * really shrinks the box the widget host view is stretched to. Never below
     * [MIN_WIDGET_CAROUSEL_HEIGHT_DP].
     */
    extraHeightDp: Int = 0,
    /**
     * Horizontal shift of the widget box in dp (left is negative), so the owner can line the
     * widget text up with the date and the app rows. Only the box moves: its size and the
     * widget layout stay the same, the value is already clamped to the room the list padding
     * leaves (see `widgetBoxOffsetXDp`).
     */
    offsetXDp: Int = 0,
    onOpenWidgetManager: () -> Unit,
    onBoundsChanged: (Rect) -> Unit,
    modifier: Modifier = Modifier,
    monochromeTheme: Boolean = true,
    cornerRadiusDp: Int = WIDGET_CORNER_RADIUS_AUTO,
    dotsContentDescription: String? = null,
) {
    val slots = remember(hasGlanceContent, widgets) {
        buildCarouselSlots(
            hasGlanceContent = hasGlanceContent,
            activeWidgetIds = widgets.map { it.stored.appWidgetId },
        )
    }

    DisposableEffect(Unit) {
        onDispose { onBoundsChanged(Rect.Zero) }
    }

    if (slots.isEmpty()) {
        LaunchedEffect(Unit) { onBoundsChanged(Rect.Zero) }
        return
    }

    val widgetsById = remember(widgets) {
        widgets.associateBy { it.stored.appWidgetId }
    }
    val pagerState = rememberPagerState(initialPage = 0) { slots.size }
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val latestOpenWidgetManager by rememberUpdatedState(onOpenWidgetManager)
    val latestSlots by rememberUpdatedState(slots)

    LaunchedEffect(slots.size) {
        if (slots.isNotEmpty() && pagerState.currentPage >= slots.size) {
            pagerState.scrollToPage(slots.lastIndex)
        }
    }

    val boxHeightDp = (carouselHeight.heightDp + extraHeightDp)
        .coerceAtLeast(MIN_WIDGET_CAROUSEL_HEIGHT_DP)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .onGloballyPositioned { onBoundsChanged(it.boundsInRoot()) },
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(boxHeightDp.dp)
                .pointerInput(pagerState) {
                    val slop = viewConfiguration.touchSlop
                    val timeoutMs = maxOf(viewConfiguration.longPressTimeoutMillis, 550L)
                    awaitEachGesture {
                        val down = awaitFirstDown(
                            requireUnconsumed = false,
                            pass = PointerEventPass.Initial,
                        )
                        if (pagerState.isScrollInProgress) return@awaitEachGesture
                        if (latestSlots.getOrNull(pagerState.currentPage) !is CarouselSlot.Widget) {
                            return@awaitEachGesture
                        }
                        val startPos = down.position
                        var cancelled = false
                        val timedOut = withTimeoutOrNull(timeoutMs) {
                            while (true) {
                                val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                                if (event.changes.size > 1 || pagerState.isScrollInProgress) {
                                    cancelled = true
                                    break
                                }
                                val change = event.changes.firstOrNull { it.id == down.id }
                                if (change == null || !change.pressed ||
                                    (change.position - startPos).getDistance() > slop
                                ) {
                                    cancelled = true
                                    break
                                }
                            }
                        }
                        if (timedOut == null && !cancelled && !pagerState.isScrollInProgress &&
                            latestSlots.getOrNull(pagerState.currentPage) is CarouselSlot.Widget
                        ) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            latestOpenWidgetManager()
                            // Consume remaining pointer events until release so the child
                            // AppWidgetHostView receives ACTION_CANCEL instead of ACTION_UP.
                            while (true) {
                                val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                                event.changes.forEach { it.consume() }
                                if (event.changes.none { it.pressed }) break
                            }
                        }
                    }
                },
        ) {
            HorizontalPager(
                state = pagerState,
                pageSpacing = 16.dp,
                // Keep only the neighbouring page composed: every page is a real AndroidView
                // (remote widget host), so composing them all made swiping and Home recomposition
                // heavy. One page ahead/behind is enough for a smooth swipe without flicker.
                beyondViewportPageCount = 1,
                key = { index ->
                    when (val slot = slots[index]) {
                        CarouselSlot.Glance -> "glance"
                        is CarouselSlot.Widget -> "widget:${slot.appWidgetId}"
                    }
                },
                modifier = Modifier
                    .fillMaxSize()
                    // Shift only the widget box; the dots row below stays centred.
                    .offset(x = offsetXDp.dp),
            ) { pageIndex ->
                val pageMotionModifier = Modifier.graphicsLayer {
                    val pageOffset = pagerState.getOffsetDistanceInPages(pageIndex).absoluteValue.coerceIn(0f, 1f)
                    val scale = 1f - (0.04f * pageOffset)
                    scaleX = scale
                    scaleY = scale
                    alpha = 1f - (0.18f * pageOffset)
                }
                when (val slot = slots[pageIndex]) {
                    CarouselSlot.Glance -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .then(pageMotionModifier)
                                .verticalScroll(rememberScrollState()),
                        ) {
                            glanceContent()
                        }
                    }
                    is CarouselSlot.Widget -> {
                        val resolved = widgetsById[slot.appWidgetId]
                        if (resolved != null) {
                            var widthDp by remember(resolved.stored.appWidgetId) { mutableIntStateOf(0) }
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .then(pageMotionModifier)
                                    .onSizeChanged { size ->
                                        val wDp = with(density) { size.width.toDp().value.roundToInt() }
                                        if (wDp > 0 && wDp != widthDp) {
                                            widthDp = wDp
                                        }
                                    },
                            ) {
                                // One sync helper per widget slot: it remembers what was already
                                // applied to the host view and returns early, so a recomposition
                                // that changed nothing no longer re-runs getOrCreate/attach/
                                // applyTheme/applyCornerRadius/updateHostViewSize.
                                val latestInfo = rememberUpdatedState(resolved.info)
                                val latestTheme = rememberUpdatedState(monochromeTheme)
                                val latestRadius = rememberUpdatedState(cornerRadiusDp)
                                val latestWidthDp = rememberUpdatedState(widthDp)
                                val latestHeightDp = rememberUpdatedState(boxHeightDp)
                                val latestAppWidgetId = rememberUpdatedState(resolved.stored.appWidgetId)
                                val hostSync = remember(hostManager) {
                                    WidgetHostSync(hostManager)
                                }
                                val syncHostView: (FrameLayout) -> Unit = remember(hostSync) {
                                    { container ->
                                        hostSync.sync(
                                            container = container,
                                            appWidgetId = latestAppWidgetId.value,
                                            info = latestInfo.value,
                                            monochromeTheme = latestTheme.value,
                                            cornerRadiusDp = latestRadius.value,
                                            widthDp = latestWidthDp.value,
                                            heightDp = latestHeightDp.value,
                                        )
                                    }
                                }
                                AndroidView(
                                    factory = { ctx ->
                                        FrameLayout(ctx).also(syncHostView)
                                    },
                                    update = syncHostView,
                                    onReset = { container ->
                                        hostManager.detachHostViewFromContainer(container)
                                    },
                                    onRelease = { container ->
                                        hostManager.detachHostViewFromContainer(container)
                                    },
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                        }
                    }
                }
            }
        }

        if (slots.size > 1) {
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .then(
                        if (!dotsContentDescription.isNullOrBlank()) {
                            Modifier.semantics(mergeDescendants = true) {
                                contentDescription = dotsContentDescription
                            }
                        } else {
                            Modifier
                        }
                    )
                    .combinedClickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {
                            val next = (pagerState.currentPage + 1) % slots.size
                            scope.launch { pagerState.animateScrollToPage(next) }
                        },
                        onLongClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onOpenWidgetManager()
                        },
                    )
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                repeat(slots.size) { index ->
                    val isCurrent = index == pagerState.currentPage
                    // Only the current dot and its neighbours take part in the pill animation:
                    // every animated dot is a separate animation + recomposition, and dots
                    // further away always rest at the small width anyway.
                    val animated = (index - pagerState.currentPage).absoluteValue <= 1
                    val pillWidth = if (animated) {
                        animateDpAsState(
                            targetValue = if (isCurrent) 18.dp else 5.dp,
                            animationSpec = tween(220),
                            label = "widgetPillWidth",
                        ).value
                    } else {
                        5.dp
                    }
                    Box(
                        modifier = Modifier
                            .width(pillWidth)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(
                                LocalOverlayText.current.text.copy(alpha = if (isCurrent) 0.90f else 0.28f),
                            ),
                    )
                }
            }
        }
    }
}

/**
 * Applies the host view configuration to an [AndroidView] container only when something
 * actually changed. [HomeWidgetHostManager] already de-duplicates theme/size internally, but
 * `getOrCreateHostView`/`attachHostViewToContainer` and the layout work still ran on every
 * recomposition of the carousel page. Keeping the last applied values here lets a no-op
 * recomposition return immediately.
 */
private class WidgetHostSync(private val hostManager: HomeWidgetHostManager) {

    private var container: FrameLayout? = null
    private var hostView: AppWidgetHostView? = null
    private var appWidgetId: Int = -1
    private var provider: ComponentName? = null
    private var theme: Boolean? = null
    private var cornerRadiusDp: Int? = null
    private var widthDp: Int = -1
    private var heightDp: Int = -1

    fun sync(
        container: FrameLayout,
        appWidgetId: Int,
        info: AppWidgetProviderInfo,
        monochromeTheme: Boolean,
        cornerRadiusDp: Int,
        widthDp: Int,
        heightDp: Int,
    ) {
        val attached = this.container === container &&
            hostView?.parent === container &&
            this.appWidgetId == appWidgetId &&
            this.provider == info.provider

        if (attached &&
            theme == monochromeTheme &&
            this.cornerRadiusDp == cornerRadiusDp &&
            this.widthDp == widthDp &&
            this.heightDp == heightDp
        ) {
            return
        }

        val view = if (attached) {
            hostView!!
        } else {
            hostManager.getOrCreateHostView(
                appWidgetId = appWidgetId,
                info = info,
                detachFromExistingParent = false,
            ).also { created ->
                hostManager.attachHostViewToContainer(container, created)
                (created as? OpenLauncherAppWidgetHostView)?.onLongPressWidget = null
            }
        }

        if (theme != monochromeTheme) {
            hostManager.applyHostViewTheme(view, monochromeTheme)
        }
        if (this.cornerRadiusDp != cornerRadiusDp) {
            hostManager.applyHostViewCornerRadius(view, cornerRadiusDp)
        }
        // The overflow policy follows the provider package and the host view keeps it, so a
        // rebind or a resize does not reset it; this sync only runs when something changed.
        hostManager.applyHostViewOverflow(view, info.provider.packageName)
        if (widthDp > 0 && (this.widthDp != widthDp || this.heightDp != heightDp)) {
            hostManager.updateHostViewSize(
                view = view,
                widthDp = widthDp,
                heightDp = heightDp,
            )
        }

        this.container = container
        this.hostView = view
        this.appWidgetId = appWidgetId
        this.provider = info.provider
        this.theme = monochromeTheme
        this.cornerRadiusDp = cornerRadiusDp
        this.widthDp = widthDp
        this.heightDp = heightDp
    }
}
