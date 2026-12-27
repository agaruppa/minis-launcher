package io.github.agaruppa.minislauncher.ui.components

import android.os.Build
import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.agaruppa.minislauncher.R
import io.github.agaruppa.minislauncher.data.model.RailEntry
import io.github.agaruppa.minislauncher.ui.theme.LocalOverlayText
import io.github.agaruppa.minislauncher.ui.theme.OverlayInk
import io.github.agaruppa.minislauncher.ui.theme.WallpaperTextShadow
import io.github.agaruppa.minislauncher.ui.theme.OverlayCard
import io.github.agaruppa.minislauncher.util.HapticTicker
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

data class WaveTransform(
    val translationX: Float,
    val scale: Float,
    val alpha: Float,
)

fun computeWaveTransform(
    itemCenterY: Float,
    fingerY: Float,
    waveRadiusPx: Float,
    maxShiftPx: Float,
    leftHandMode: Boolean,
): WaveTransform {
    val dist = abs(itemCenterY - fingerY)
    if (waveRadiusPx <= 0f || dist >= waveRadiusPx) {
        return WaveTransform(translationX = 0f, scale = 1f, alpha = 0.68f)
    }
    val factor = 0.5f * (1f + cos(PI.toFloat() * (dist / waveRadiusPx)))
    val direction = if (leftHandMode) 1f else -1f
    return WaveTransform(
        translationX = maxShiftPx * factor * direction,
        scale = 1f + 0.45f * factor,
        alpha = 0.68f + 0.32f * factor,
    )
}

/** Reach of the wave along the rail, in slots: the finger's letter plus its two neighbours. */
const val RAIL_SPREAD_RADIUS_SLOTS = 3.2f

/** How far a neighbour slides away from the finger at the peak of the wave, in slots. */
const val RAIL_SPREAD_MAX_SLOTS = 0.45f

/** Depth of the resting arc, in dp: the middle of the alphabet bows away from the edge. */
const val RAIL_ARC_DEPTH_DP = 16f

/**
 * Horizontal offset of one letter in the resting arc: 0 at the two ends of the alphabet and
 * [arcDepthPx] in the middle, following a parabola so the letters trace one smooth bow. The
 * caller applies the side: the bow always points towards the middle of the screen.
 */
fun computeArcOffsetX(index: Int, count: Int, arcDepthPx: Float): Float {
    if (count <= 1 || arcDepthPx <= 0f) return 0f
    if (index < 0 || index >= count) return 0f
    val t = index.toFloat() / (count - 1)
    val bulge = 1f - (2f * t - 1f) * (2f * t - 1f)
    return arcDepthPx * bulge.coerceIn(0f, 1f)
}

/**
 * Slide of one letter along the rail while the finger rests at [focusY]: neighbours are pushed
 * away from the finger (positive below it, negative above it), while the letter right under the
 * finger stays put and only grows. Zero outside [radiusPx], so letters far away keep their slot.
 */
fun computeWaveSpreadY(
    itemCenterY: Float,
    focusY: Float,
    radiusPx: Float,
    maxSpreadPx: Float,
): Float {
    if (radiusPx <= 0f || maxSpreadPx <= 0f) return 0f
    if (itemCenterY.isNaN() || focusY.isNaN()) return 0f
    val delta = itemCenterY - focusY
    val dist = abs(delta)
    if (dist <= 0f || dist >= radiusPx) return 0f
    val factor = sin(PI.toFloat() * (dist / radiusPx))
    return if (delta > 0f) maxSpreadPx * factor else -maxSpreadPx * factor
}

/** Index of the rail slot nearest to [y] (rail coordinates): the letter the release snaps to. */
fun nearestRailIndex(y: Float, railTopPx: Float, railHeightPx: Float, count: Int): Int {
    if (count <= 0 || railHeightPx <= 0f) return -1
    if (y.isNaN() || railTopPx.isNaN()) return -1
    val slot = railHeightPx / count
    val raw = (y - railTopPx) / slot - 0.5f
    return raw.roundToInt().coerceIn(0, count - 1)
}

/** Centre of slot [index] in rail coordinates: where the release snap parks the wave. */
fun railSlotCenterY(index: Int, railTopPx: Float, railHeightPx: Float, count: Int): Float {
    if (count <= 0 || railHeightPx <= 0f) return Float.NaN
    val slot = railHeightPx / count
    return railTopPx + (index.coerceIn(0, count - 1) + 0.5f) * slot
}

/** Extra pop of the rail letter that sits exactly under the finger: 30 % on top of the wave. */
const val RAIL_FINGER_POP_MAX = 0.30f

/**
 * Niagara's finger pop on the alphabet rail: the wave lifts every letter near the finger, and
 * this adds a sharper peak to the one slot the finger is actually on. Returns 0 outside
 * [radiusPx] and 1 at the finger centre, following the same raised cosine as the wave.
 */
fun computeFingerPopFactor(distancePx: Float, radiusPx: Float): Float {
    if (radiusPx <= 0f || distancePx.isNaN() || radiusPx.isNaN()) return 0f
    val dist = abs(distancePx)
    if (dist >= radiusPx) return 0f
    return 0.5f * (1f + cos(PI.toFloat() * (dist / radiusPx)))
}

fun railIndexForY(y: Float, railHeightPx: Float, count: Int): Int {
    if (count <= 0 || railHeightPx <= 0f) return -1
    return ((y / railHeightPx) * count).toInt().coerceIn(0, count - 1)
}

fun computeInitialRailTop(
    downY: Float,
    currentRailTop: Float,
    isAlreadyVisible: Boolean,
    railHeightPx: Float,
    minTopPx: Float,
    maxTopPx: Float,
): Float {
    if (maxTopPx <= minTopPx) return minTopPx
    if (!isAlreadyVisible) {
        return (downY - railHeightPx * 0.45f).coerceIn(minTopPx, maxTopPx)
    }
    val clamped = currentRailTop.coerceIn(minTopPx, maxTopPx)
    return if (downY in clamped..(clamped + railHeightPx)) {
        clamped
    } else {
        computeDraggedRailTop(
            fingerY = downY,
            currentRailTop = clamped,
            railHeightPx = railHeightPx,
            count = 1,
            minTopPx = minTopPx,
            maxTopPx = maxTopPx,
        )
    }
}

fun computeDraggedRailTop(
    fingerY: Float,
    currentRailTop: Float,
    railHeightPx: Float,
    count: Int,
    minTopPx: Float,
    maxTopPx: Float,
): Float {
    if (maxTopPx <= minTopPx) return minTopPx
    val clamped = currentRailTop.coerceIn(minTopPx, maxTopPx)
    val halfRow = if (count > 0) (railHeightPx / count) * 0.5f else 0f
    return when {
        fingerY < clamped + halfRow -> (fingerY - halfRow).coerceIn(minTopPx, maxTopPx)
        fingerY > clamped + railHeightPx - halfRow -> (fingerY - railHeightPx + halfRow).coerceIn(minTopPx, maxTopPx)
        else -> clamped
    }
}

fun computeRestingRailTop(
    positionPercent: Int,
    minTopPx: Float,
    maxTopPx: Float,
): Float {
    if (maxTopPx <= minTopPx) return minTopPx
    val fraction = positionPercent.coerceIn(0, 100) / 100f
    return minTopPx + (maxTopPx - minTopPx) * fraction
}

fun computeDynamicWaveParams(
    distFromEdgePx: Float,
    baseShiftPx: Float,
    baseRadiusPx: Float,
    pullDeadzonePx: Float,
    maxTotalShiftPx: Float,
    pullDamping: Float = 0.65f,
): Pair<Float, Float> {
    val extraPull = ((distFromEdgePx - pullDeadzonePx) * pullDamping).coerceAtLeast(0f)
    val effectiveShift = (baseShiftPx + extraPull).coerceAtMost(maxTotalShiftPx.coerceAtLeast(baseShiftPx))
    val addedShift = (effectiveShift - baseShiftPx).coerceAtLeast(0f)
    val effectiveRadius = baseRadiusPx + addedShift * 0.85f
    return effectiveShift to effectiveRadius
}

data class RailMetrics(
    val railHeightDp: Float,
    val letterFontSizeDp: Float,
    val letterLineHeightDp: Float,
    val letterWidthDp: Float,
    val hitWidthDp: Float,
    val bubbleOuterSizeDp: Float,
    val bubbleInnerSizeDp: Float,
    val bubbleFontSizeDp: Float,
    val bubbleIconSizeDp: Float,
)

enum class RailSide {
    LEFT,
    RIGHT,
}

data class DualRailVisibility(
    val leftVisible: Boolean,
    val rightVisible: Boolean,
    val leftScrubbing: Boolean,
    val rightScrubbing: Boolean,
    val activeSide: RailSide,
)

fun resolveDualRailVisibility(
    leftHandMode: Boolean,
    alphabetOnBothSides: Boolean,
    showAlphabetOnHome: Boolean,
    isScrubbing: Boolean,
    isAlphabetBrowse: Boolean,
    activeScrubSide: RailSide?,
): DualRailVisibility {
    val preferredSide = if (leftHandMode) RailSide.LEFT else RailSide.RIGHT
    if (!alphabetOnBothSides) {
        val visible = showAlphabetOnHome || isAlphabetBrowse || isScrubbing
        return DualRailVisibility(
            leftVisible = leftHandMode && visible,
            rightVisible = !leftHandMode && visible,
            leftScrubbing = leftHandMode && isScrubbing,
            rightScrubbing = !leftHandMode && isScrubbing,
            activeSide = preferredSide,
        )
    }

    val activeSide = activeScrubSide ?: preferredSide
    return when {
        isScrubbing -> DualRailVisibility(
            leftVisible = activeSide == RailSide.LEFT,
            rightVisible = activeSide == RailSide.RIGHT,
            leftScrubbing = activeSide == RailSide.LEFT,
            rightScrubbing = activeSide == RailSide.RIGHT,
            activeSide = activeSide,
        )
        isAlphabetBrowse -> DualRailVisibility(
            leftVisible = activeSide == RailSide.LEFT,
            rightVisible = activeSide == RailSide.RIGHT,
            leftScrubbing = false,
            rightScrubbing = false,
            activeSide = activeSide,
        )
        else -> DualRailVisibility(
            leftVisible = showAlphabetOnHome && leftHandMode,
            rightVisible = showAlphabetOnHome && !leftHandMode,
            leftScrubbing = false,
            rightScrubbing = false,
            activeSide = activeSide,
        )
    }
}

fun computeRailMetrics(
    entryCount: Int,
    screenHeightDp: Float,
    systemFontScale: Float,
    leftHandMode: Boolean,
): RailMetrics {
    val clampedFontScale = systemFontScale.coerceIn(0.85f, 1.35f)
    val heightScale = clampedFontScale.coerceAtLeast(1f)
    val maxHeightFraction = (0.56f + (heightScale - 1f) * 0.52f).coerceIn(0.56f, 0.74f)
    val maxRailHeightDp = (screenHeightDp * maxHeightFraction).coerceAtLeast(140f)
    val desiredRowHeightDp = 19f * heightScale
    val railHeightDp = (entryCount.coerceAtLeast(0) * desiredRowHeightDp).coerceIn(140f, maxRailHeightDp)
    val slotHeightDp = if (entryCount > 0) railHeightDp / entryCount else desiredRowHeightDp

    val desiredLetterDp = 13f * clampedFontScale
    val maxLetterDp = (slotHeightDp * 0.84f).coerceAtLeast(9f)
    val letterFontSizeDp = desiredLetterDp.coerceAtMost(maxLetterDp)
    val letterLineHeightDp = (letterFontSizeDp + 1f).coerceAtMost(slotHeightDp.coerceAtLeast(letterFontSizeDp))
    val letterWidthDp = (letterFontSizeDp * 1.55f).coerceIn(22f, 28f)

    val baseHitWidthDp = 28f
    val hitWidthDp = maxOf(baseHitWidthDp, letterWidthDp + 6f)

    val bubbleScale = heightScale
    return RailMetrics(
        railHeightDp = railHeightDp,
        letterFontSizeDp = letterFontSizeDp,
        letterLineHeightDp = letterLineHeightDp,
        letterWidthDp = letterWidthDp,
        hitWidthDp = hitWidthDp,
        bubbleOuterSizeDp = 50f * bubbleScale,
        bubbleInnerSizeDp = 48f * bubbleScale,
        bubbleFontSizeDp = 23f * bubbleScale,
        bubbleIconSizeDp = 24f * bubbleScale,
    )
}

fun resolveAccessibilityRailIndex(
    entries: List<RailEntry>,
    currentEntry: RailEntry?,
): Int {
    if (entries.isEmpty()) return -1
    return currentEntry?.let { entries.indexOf(it) }?.takeIf { it >= 0 } ?: 0
}

fun resolveRailEntryForProgress(
    entries: List<RailEntry>,
    progressValue: Float,
): RailEntry? {
    if (entries.isEmpty()) return null
    val index = progressValue.roundToInt().coerceIn(0, entries.lastIndex)
    return entries[index]
}

@Composable
fun NiagaraWaveRail(
    entries: List<RailEntry>,
    isVisible: Boolean,
    isScrubbing: Boolean,
    activeEntry: RailEntry?,
    leftHandMode: Boolean,
    onScrubStart: (RailEntry) -> Unit,
    onScrubMove: (RailEntry) -> Unit,
    onScrubEnd: () -> Unit,
    modifier: Modifier = Modifier,
    allowSystemBackGesture: Boolean = isVisible,
    restingAlpha: Float = 0.78f,
    isOnHome: Boolean = !isVisible && !isScrubbing,
    restingPositionPercent: Int = 50,
    currentEntry: RailEntry? = activeEntry,
    exposeSemantics: Boolean = true,
    onAccessibilitySelect: (RailEntry) -> Unit = {},
    /** Tick of the rail: the caller wires it to the Vibration settings; null keeps the view haptic. */
    railHaptics: HapticTicker? = null,
) {
    val density = LocalDensity.current
    val view = LocalView.current
    val windowSize = LocalWindowInfo.current.containerSize
    val screenHeightDp = with(density) { windowSize.height.toDp().value }
    val screenWidthPx = windowSize.width.toFloat()
    val metrics = computeRailMetrics(
        entryCount = entries.size,
        screenHeightDp = screenHeightDp,
        systemFontScale = density.fontScale,
        leftHandMode = leftHandMode,
    )

    val baseWaveRadiusPx = with(density) { 140.dp.toPx() }
    val baseMaxShiftPx = with(density) { 68.dp.toPx() }
    val pullDeadzonePx = with(density) { 72.dp.toPx() }
    val maxTotalShiftPx = (screenWidthPx * 0.58f).coerceAtLeast(baseMaxShiftPx)
    val exclusionHeightPx = with(density) { 200.dp.toPx() }
    val minRailTopPx = with(density) { 48.dp.toPx() }
    val bottomMarginPx = with(density) { 36.dp.toPx() }
    val arcDepthPx = with(density) { RAIL_ARC_DEPTH_DP.dp.toPx() }
    // The bubble sits clear of the arc, so the bow never runs into the big letter.
    val badgeGapPx = with(density) { 38.dp.toPx() } + arcDepthPx
    val badgeHalfPx = with(density) { (metrics.bubbleOuterSizeDp * 0.5f).dp.toPx() }
    val badgeEdgeMarginPx = with(density) { 56.dp.toPx() }
    val visibleDragStartSlopPx = with(density) { 8.dp.toPx() }
    val hiddenDragStartSlopPx = with(density) { 8.dp.toPx() }
    val horizontalYieldSlopPx = with(density) { 14.dp.toPx() }
    val hiddenHoldActivationMs = 140L

    val compactHeightDp = metrics.railHeightDp.dp
    val defaultRailHeightPx = with(density) { compactHeightDp.toPx() }
    val letterFontSizeSp = with(density) { metrics.letterFontSizeDp.dp.toSp() }
    val letterLineHeightSp = with(density) { metrics.letterLineHeightDp.dp.toSp() }
    val bubbleFontSizeSp = with(density) { metrics.bubbleFontSizeDp.dp.toSp() }

    var containerHeightPx by remember { mutableIntStateOf(0) }
    var railHeightPx by remember { mutableIntStateOf(0) }
    val railTopState = remember { mutableFloatStateOf(Float.NaN) }
    val fingerYState = remember { mutableFloatStateOf(-10_000f) }
    val distFromEdgeState = remember { mutableFloatStateOf(0f) }
    // Letter the release snaps to: the wave settles there instead of jumping back from the finger.
    val snapFocusYState = remember { mutableFloatStateOf(Float.NaN) }

    val currentIsVisible by rememberUpdatedState(isVisible)
    val currentIsScrubbing by rememberUpdatedState(isScrubbing)
    val currentRailHaptics by rememberUpdatedState(railHaptics)
    val currentAllowSystemBackGesture by rememberUpdatedState(allowSystemBackGesture)
    val currentRestingAlpha by rememberUpdatedState(restingAlpha)
    val currentRestingPositionPercent by rememberUpdatedState(restingPositionPercent)
    val currentOnScrubStart by rememberUpdatedState(onScrubStart)
    val currentOnScrubMove by rememberUpdatedState(onScrubMove)
    val currentOnScrubEnd by rememberUpdatedState(onScrubEnd)
    val currentOnAccessibilitySelect by rememberUpdatedState(onAccessibilitySelect)

    val railAlphaState = animateFloatAsState(
        targetValue = if (isVisible || isScrubbing) 1f else 0f,
        animationSpec = tween(durationMillis = if (isVisible || isScrubbing) 130 else 190),
        label = "railAlpha",
    )
    val waveProgressState = animateFloatAsState(
        targetValue = if (isScrubbing) 1f else 0f,
        animationSpec = spring(
            stiffness = Spring.StiffnessMediumLow,
            dampingRatio = Spring.DampingRatioNoBouncy,
        ),
        label = "waveProgress",
    )

    val hitWidth = metrics.hitWidthDp.dp

    fun triggerHaptic(entry: RailEntry) {
        val ticker = currentRailHaptics
        if (ticker != null) {
            // Settings → Vibration owns the rail tick: amplitude and both switches live there.
            ticker.tick()
            return
        }
        val isBoundary = entry == RailEntry.Favorites || entry == RailEntry.Work ||
            entry == RailEntry.Private || entry == RailEntry.Launcher
        val constant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            if (isBoundary) {
                HapticFeedbackConstants.SEGMENT_TICK
            } else {
                HapticFeedbackConstants.SEGMENT_FREQUENT_TICK
            }
        } else {
            HapticFeedbackConstants.CLOCK_TICK
        }
        view.performHapticFeedback(constant)
    }

    fun resolveRailHeightPx(): Float =
        (if (railHeightPx > 0) railHeightPx.toFloat() else defaultRailHeightPx).coerceAtLeast(1f)

    fun resolveMaxTopPx(totalHeight: Float, railH: Float): Float =
        (totalHeight - bottomMarginPx - railH).coerceAtLeast(minRailTopPx)

    fun resolveRestingRailTop(totalHeight: Float, railH: Float): Float =
        computeRestingRailTop(
            positionPercent = currentRestingPositionPercent,
            minTopPx = minRailTopPx,
            maxTopPx = resolveMaxTopPx(totalHeight, railH),
        )

    fun resolveEffectiveRailTop(): Float {
        val railH = resolveRailHeightPx()
        val totalH = if (containerHeightPx > 0) containerHeightPx.toFloat() else railH + minRailTopPx + bottomMarginPx
        val maxTop = resolveMaxTopPx(totalH, railH)
        val raw = railTopState.floatValue
        return if (raw.isNaN()) resolveRestingRailTop(totalH, railH) else raw.coerceIn(minRailTopPx, maxTop)
    }

    /** Where the wave is centred: the finger while scrubbing, the snapped letter afterwards. */
    fun resolveFocusY(): Float {
        if (currentIsScrubbing) return fingerYState.floatValue
        val snap = snapFocusYState.floatValue
        return if (snap.isNaN()) fingerYState.floatValue else snap
    }

    LaunchedEffect(isOnHome, isScrubbing, restingPositionPercent, containerHeightPx, railHeightPx) {
        if (isOnHome && !isScrubbing && containerHeightPx > 0) {
            val railH = resolveRailHeightPx()
            val targetTop = resolveRestingRailTop(containerHeightPx.toFloat(), railH)
            val current = railTopState.floatValue
            if (current.isNaN()) {
                railTopState.floatValue = targetTop
            } else if (abs(current - targetTop) > 0.5f) {
                animate(
                    initialValue = current,
                    targetValue = targetTop,
                    animationSpec = spring(
                        stiffness = Spring.StiffnessMediumLow,
                        dampingRatio = Spring.DampingRatioNoBouncy,
                    ),
                ) { value, _ ->
                    railTopState.floatValue = value
                }
            }
        }
    }

    val exclusionModifier = if (!allowSystemBackGesture || isScrubbing) {
        Modifier.systemGestureExclusion { coords ->
            val w = coords.size.width.toFloat()
            val h = coords.size.height.toFloat()
            val railH = resolveRailHeightPx()
            val restingTop = resolveRestingRailTop(h, railH)
            val center = (restingTop + railH * 0.5f).coerceIn(0f, h)
            val top = (center - exclusionHeightPx * 0.5f).coerceAtLeast(0f)
            val bottom = (top + exclusionHeightPx).coerceAtMost(h)
            Rect(0f, top, w, bottom)
        }
    } else {
        Modifier
    }

    val railA11yLabel = stringResource(R.string.rail_a11y_label)
    val openAppsLabel = stringResource(R.string.rail_a11y_open_apps)
    val returnHomeLabel = stringResource(R.string.rail_a11y_return_home)
    val nextSectionLabel = stringResource(R.string.rail_a11y_next_section)
    val prevSectionLabel = stringResource(R.string.rail_a11y_prev_section)
    val jumpFavoritesLabel = stringResource(R.string.rail_a11y_jump_favorites)
    val jumpWorkLabel = stringResource(R.string.rail_a11y_jump_work)
    val jumpPrivateLabel = stringResource(R.string.rail_a11y_jump_private)
    val jumpLauncherLabel = stringResource(R.string.rail_a11y_jump_launcher)

    val a11yIndex = resolveAccessibilityRailIndex(entries, currentEntry)
    val resolvedA11yEntry = entries.getOrNull(a11yIndex)
    val a11yStateDesc = when (resolvedA11yEntry) {
        RailEntry.Favorites -> stringResource(R.string.rail_a11y_favorites)
        RailEntry.Work -> stringResource(R.string.rail_a11y_work)
        RailEntry.Private -> stringResource(R.string.rail_a11y_private)
        RailEntry.Launcher -> stringResource(R.string.rail_a11y_launcher)
        is RailEntry.Letter -> stringResource(R.string.rail_a11y_section, resolvedA11yEntry.char.toString())
        null -> ""
    }

    val semanticsModifier = if (entries.isEmpty() || !exposeSemantics) {
        Modifier.clearAndSetSemantics { hideFromAccessibility() }
    } else {
        Modifier.clearAndSetSemantics {
            contentDescription = railA11yLabel
            stateDescription = a11yStateDesc
            if (entries.size >= 2) {
                progressBarRangeInfo = ProgressBarRangeInfo(
                    current = a11yIndex.toFloat(),
                    range = 0f..entries.lastIndex.toFloat(),
                    steps = (entries.size - 2).coerceAtLeast(0),
                )
                setProgress { targetValue ->
                    val target = resolveRailEntryForProgress(entries, targetValue)
                        ?: return@setProgress false
                    if (target == resolvedA11yEntry) return@setProgress false
                    triggerHaptic(target)
                    currentOnAccessibilitySelect(target)
                    true
                }
            }
            onClick(label = if (isOnHome) openAppsLabel else returnHomeLabel) {
                val target = if (isOnHome) {
                    entries.firstOrNull {
                        it is RailEntry.Letter || it is RailEntry.Work || it is RailEntry.Private
                    } ?: entries.lastOrNull()
                } else {
                    RailEntry.Favorites
                } ?: return@onClick false
                triggerHaptic(target)
                currentOnAccessibilitySelect(target)
                true
            }
            val actions = buildList {
                if (a11yIndex + 1 < entries.size) {
                    add(
                        CustomAccessibilityAction(nextSectionLabel) {
                            val target = entries[a11yIndex + 1]
                            triggerHaptic(target)
                            currentOnAccessibilitySelect(target)
                            true
                        },
                    )
                }
                if (a11yIndex - 1 >= 0) {
                    add(
                        CustomAccessibilityAction(prevSectionLabel) {
                            val target = entries[a11yIndex - 1]
                            triggerHaptic(target)
                            currentOnAccessibilitySelect(target)
                            true
                        },
                    )
                }
                if (!isOnHome && RailEntry.Favorites in entries) {
                    add(
                        CustomAccessibilityAction(jumpFavoritesLabel) {
                            triggerHaptic(RailEntry.Favorites)
                            currentOnAccessibilitySelect(RailEntry.Favorites)
                            true
                        },
                    )
                }
                if (resolvedA11yEntry != RailEntry.Work && RailEntry.Work in entries) {
                    add(
                        CustomAccessibilityAction(jumpWorkLabel) {
                            triggerHaptic(RailEntry.Work)
                            currentOnAccessibilitySelect(RailEntry.Work)
                            true
                        },
                    )
                }
                if (resolvedA11yEntry != RailEntry.Private && RailEntry.Private in entries) {
                    add(
                        CustomAccessibilityAction(jumpPrivateLabel) {
                            triggerHaptic(RailEntry.Private)
                            currentOnAccessibilitySelect(RailEntry.Private)
                            true
                        },
                    )
                }
                if (resolvedA11yEntry != RailEntry.Launcher && RailEntry.Launcher in entries) {
                    add(
                        CustomAccessibilityAction(jumpLauncherLabel) {
                            triggerHaptic(RailEntry.Launcher)
                            currentOnAccessibilitySelect(RailEntry.Launcher)
                            true
                        },
                    )
                }
            }
            if (actions.isNotEmpty()) {
                customActions = actions
            }
        }
    }

    val activeTouchWidth = if (isVisible || isScrubbing) {
        // The arc draws the middle letters up to RAIL_ARC_DEPTH_DP inwards, so the touch
        // strip grows by the same amount only while the rail is actually visible.
        hitWidth + RAIL_ARC_DEPTH_DP.dp
    } else {
        // When hidden on Home, 32dp clears phone bezels and Android's back-gesture edge
        // while still being almost half the old 60dp wall.
        32.dp
    }

    Box(
        modifier = modifier
            .fillMaxHeight()
            .width(activeTouchWidth)
            .then(exclusionModifier)
            .then(semanticsModifier)
            .onSizeChanged { containerHeightPx = it.height }
            .pointerInput(entries, leftHandMode) {
                if (entries.isEmpty()) return@pointerInput
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val totalH = size.height.toFloat().coerceAtLeast(1f)
                    val railH = resolveRailHeightPx()
                    val maxTop = resolveMaxTopPx(totalH, railH)
                    val defaultTop = resolveRestingRailTop(totalH, railH)
                    val curTop = if (railTopState.floatValue.isNaN()) defaultTop else railTopState.floatValue

                    // When the rail is hidden on Home, only ignore touches in the very top
                    // status/header margin and bottom navigation margin.
                    if (!currentIsVisible) {
                        if (down.position.y < minRailTopPx || down.position.y > totalH - bottomMarginPx) {
                            return@awaitEachGesture
                        }
                    }

                    val initialTop = computeInitialRailTop(
                        downY = down.position.y,
                        currentRailTop = curTop,
                        isAlreadyVisible = currentIsVisible,
                        railHeightPx = railH,
                        minTopPx = minRailTopPx,
                        maxTopPx = maxTop,
                    )
                    val startIndex = railIndexForY(down.position.y - initialTop, railH, entries.size)
                    if (startIndex < 0) return@awaitEachGesture

                    var scrubbingStarted = false
                    var lastIndex = startIndex
                    val dragStartSlopPx = if (currentIsVisible) visibleDragStartSlopPx else hiddenDragStartSlopPx
                    val downUptimeMs = down.uptimeMillis

                    fun edgeDistance(posX: Float, width: Float): Float =
                        if (leftHandMode) posX.coerceAtLeast(0f) else (width - posX).coerceAtLeast(0f)

                    fun beginScrub(posX: Float, posY: Float, top: Float, index: Int) {
                        val width = size.width.toFloat().coerceAtLeast(1f)
                        railTopState.floatValue = top
                        fingerYState.floatValue = posY
                        distFromEdgeState.floatValue = edgeDistance(posX, width)
                        lastIndex = index
                        val entry = entries[index]
                        currentOnScrubStart(entry)
                        scrubbingStarted = true
                        triggerHaptic(entry)
                    }

                    try {
                        while (true) {
                            val event = if (!scrubbingStarted && !currentIsVisible) {
                                val remainingMs = (hiddenHoldActivationMs - (android.os.SystemClock.uptimeMillis() - downUptimeMs))
                                    .coerceAtLeast(1L)
                                withTimeoutOrNull(remainingMs) { awaitPointerEvent() }
                            } else {
                                awaitPointerEvent()
                            }
                            if (event == null) {
                                // Finger held still on the edge strip for hiddenHoldActivationMs:
                                // pop open the alphabet rail under the thumb.
                                beginScrub(down.position.x, down.position.y, initialTop, startIndex)
                                continue
                            }
                            val change = event.changes.firstOrNull { it.id == down.id }
                                ?: event.changes.firstOrNull()
                            if (change == null) break

                            if (!change.pressed) {
                                // Only allow a plain tap to jump when the rail is actually visible
                                // and the tap landed on the letters themselves.
                                if (!scrubbingStarted && change.changedToUp() && currentIsVisible &&
                                    down.position.y in initialTop..(initialTop + railH)
                                ) {
                                    beginScrub(down.position.x, down.position.y, initialTop, startIndex)
                                }
                                break
                            }

                            if (!scrubbingStarted) {
                                val dx = abs(change.position.x - down.position.x)
                                val dy = abs(change.position.y - down.position.y)
                                // Clearly horizontal swipe belongs to Home horizontal swipes or
                                // system Back — yield without consuming.
                                if (dx >= horizontalYieldSlopPx && dx > dy * 1.6f) {
                                    break
                                }
                                if (dy >= dragStartSlopPx && dy >= dx * 0.7f) {
                                    val curRailH = resolveRailHeightPx()
                                    val curMaxTop = resolveMaxTopPx(size.height.toFloat().coerceAtLeast(1f), curRailH)
                                    val movedTop = computeDraggedRailTop(
                                        fingerY = change.position.y,
                                        currentRailTop = initialTop,
                                        railHeightPx = curRailH,
                                        count = entries.size,
                                        minTopPx = minRailTopPx,
                                        maxTopPx = curMaxTop,
                                    )
                                    val movedIdx = railIndexForY(change.position.y - movedTop, curRailH, entries.size)
                                        .coerceIn(0, entries.size - 1)
                                    beginScrub(change.position.x, change.position.y, movedTop, movedIdx)
                                    change.consume()
                                }
                                continue
                            }

                            change.consume()
                            val curRailH = resolveRailHeightPx()
                            val curMaxTop = resolveMaxTopPx(size.height.toFloat().coerceAtLeast(1f), curRailH)
                            val newTop = computeDraggedRailTop(
                                fingerY = change.position.y,
                                currentRailTop = railTopState.floatValue,
                                railHeightPx = curRailH,
                                count = entries.size,
                                minTopPx = minRailTopPx,
                                maxTopPx = curMaxTop,
                            )
                            railTopState.floatValue = newTop
                            fingerYState.floatValue = change.position.y
                            distFromEdgeState.floatValue = edgeDistance(change.position.x, size.width.toFloat())

                            val nextIndex = railIndexForY(change.position.y - newTop, curRailH, entries.size)
                            if (nextIndex in entries.indices && nextIndex != lastIndex) {
                                lastIndex = nextIndex
                                val entry = entries[nextIndex]
                                triggerHaptic(entry)
                                currentOnScrubMove(entry)
                            }
                        }
                    } finally {
                        if (scrubbingStarted) {
                            // Release snap: remember the nearest letter so the wave settles on it.
                            val snapH = resolveRailHeightPx()
                            val snapTop = resolveEffectiveRailTop()
                            val snapIndex = nearestRailIndex(
                                y = fingerYState.floatValue,
                                railTopPx = snapTop,
                                railHeightPx = snapH,
                                count = entries.size,
                            )
                            val snapY = railSlotCenterY(snapIndex, snapTop, snapH, entries.size)
                            if (!snapY.isNaN()) snapFocusYState.floatValue = snapY
                            currentOnScrubEnd()
                        }
                    }
                }
            },
        contentAlignment = if (leftHandMode) Alignment.TopStart else Alignment.TopEnd,
    ) {
        Column(
            modifier = Modifier
                .width(hitWidth)
                .height(compactHeightDp)
                .onSizeChanged { railHeightPx = it.height }
                .graphicsLayer {
                    translationY = resolveEffectiveRailTop()
                }
                .padding(
                    start = if (leftHandMode) 12.dp else 0.dp,
                    end = if (leftHandMode) 0.dp else 12.dp,
                ),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = if (leftHandMode) Alignment.Start else Alignment.End,
        ) {
            val count = entries.size.coerceAtLeast(1)
            val typography = MaterialTheme.typography
            val railTextShadow = LocalOverlayText.current.shadow
            val railTextStyle = remember(typography, railTextShadow) {
                typography.labelSmall.copy(shadow = railTextShadow)
            }
            entries.forEachIndexed { index, entry ->
                val waveItemModifier = Modifier.graphicsLayer {
                    val progress = waveProgressState.value
                    val currentRailAlpha = railAlphaState.value
                    val railH = resolveRailHeightPx()
                    val effectiveTop = resolveEffectiveRailTop()
                    val (effectiveShift, effectiveRadius) = computeDynamicWaveParams(
                        distFromEdgePx = distFromEdgeState.floatValue,
                        baseShiftPx = baseMaxShiftPx,
                        baseRadiusPx = baseWaveRadiusPx,
                        pullDeadzonePx = pullDeadzonePx,
                        maxTotalShiftPx = maxTotalShiftPx,
                    )
                    val slotHeightPx = railH / count
                    val focusY = resolveFocusY()
                    val itemCenterY = effectiveTop + (index + 0.5f) * slotHeightPx
                    val wave = computeWaveTransform(
                        itemCenterY = itemCenterY,
                        fingerY = focusY,
                        waveRadiusPx = effectiveRadius,
                        maxShiftPx = effectiveShift,
                        leftHandMode = leftHandMode,
                    )
                    // Resting arc: the alphabet bows away from the edge, the ends stay put.
                    val direction = if (leftHandMode) 1f else -1f
                    val arcX = computeArcOffsetX(index, entries.size, arcDepthPx) * direction
                    translationX = arcX + wave.translationX * progress
                    // Wave: the letters around the finger slide apart along the rail, so the
                    // neighbours of the active letter make room for it to grow.
                    translationY = computeWaveSpreadY(
                        itemCenterY = itemCenterY,
                        focusY = focusY,
                        radiusPx = slotHeightPx * RAIL_SPREAD_RADIUS_SLOTS,
                        maxSpreadPx = slotHeightPx * RAIL_SPREAD_MAX_SLOTS,
                    ) * progress
                    val pop = computeFingerPopFactor(
                        distancePx = abs(itemCenterY - focusY),
                        radiusPx = slotHeightPx * 0.62f,
                    )
                    val scale = (1f + (wave.scale - 1f) * progress) * (1f + RAIL_FINGER_POP_MAX * pop * progress)
                    scaleX = scale
                    scaleY = scale
                    alpha = currentRailAlpha * (if (progress > 0.01f) wave.alpha else currentRestingAlpha)
                }

                if (entry == RailEntry.Work || entry == RailEntry.Private) {
                    Box(
                        modifier = Modifier
                            .width(metrics.letterWidthDp.dp)
                            .height(metrics.letterLineHeightDp.dp)
                            .then(waveItemModifier),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            painter = painterResource(
                                if (entry == RailEntry.Private) R.drawable.ic_lock else R.drawable.ic_work
                            ),
                            contentDescription = null,
                            tint = LocalOverlayText.current.text,
                            modifier = Modifier.size((metrics.letterFontSizeDp * 0.95f).dp),
                        )
                    }
                } else {
                    val label = when (entry) {
                        RailEntry.Favorites -> "☆"
                        is RailEntry.Letter -> entry.char.toString()
                        RailEntry.Launcher -> "°"
                        RailEntry.Work,
                        RailEntry.Private -> ""
                    }

                    Text(
                        text = label,
                        fontSize = letterFontSizeSp,
                        lineHeight = letterLineHeightSp,
                        maxLines = 1,
                        softWrap = false,
                        fontWeight = FontWeight.SemiBold,
                        color = LocalOverlayText.current.text,
                        textAlign = TextAlign.Center,
                        style = railTextStyle,
                        modifier = Modifier
                            .width(metrics.letterWidthDp.dp)
                            .then(waveItemModifier),
                    )
                }
            }
        }

        val currentActiveEntry = activeEntry
        Box(
            modifier = Modifier
                .size(metrics.bubbleOuterSizeDp.dp)
                .graphicsLayer {
                    val progress = waveProgressState.value
                    val entry = currentActiveEntry
                    if (entry == null || progress <= 0.01f) {
                        alpha = 0f
                        return@graphicsLayer
                    }
                    val railH = resolveRailHeightPx()
                    val effectiveTop = resolveEffectiveRailTop()
                    val (effectiveShift, _) = computeDynamicWaveParams(
                        distFromEdgePx = distFromEdgeState.floatValue,
                        baseShiftPx = baseMaxShiftPx,
                        baseRadiusPx = baseWaveRadiusPx,
                        pullDeadzonePx = pullDeadzonePx,
                        maxTotalShiftPx = maxTotalShiftPx,
                    )
                    val direction = if (leftHandMode) 1f else -1f
                    val maxBadgeShift = (screenWidthPx - badgeEdgeMarginPx).coerceAtLeast(baseMaxShiftPx)
                    val badgeShift = (effectiveShift + badgeGapPx).coerceAtMost(maxBadgeShift)
                    translationX = direction * badgeShift * progress
                    translationY = resolveFocusY()
                        .coerceIn(effectiveTop, effectiveTop + railH) - badgeHalfPx
                    // The big letter grows out of the rail instead of just fading in.
                    val bubbleScale = 0.72f + 0.28f * progress
                    scaleX = bubbleScale
                    scaleY = bubbleScale
                    alpha = progress
                },
            contentAlignment = Alignment.Center,
        ) {
            if (currentActiveEntry != null) {
                Box(
                    modifier = Modifier
                        .size(metrics.bubbleInnerSizeDp.dp)
                        .background(OverlayCard, CircleShape)
                        .border(1.dp, OverlayInk.copy(alpha = 0.28f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    when (currentActiveEntry) {
                        RailEntry.Favorites -> {
                            Text(
                                text = "☆",
                                fontSize = bubbleFontSizeSp,
                                maxLines = 1,
                                softWrap = false,
                                color = OverlayInk,
                            )
                        }
                        RailEntry.Work -> {
                            Icon(
                                painter = painterResource(R.drawable.ic_work),
                                contentDescription = null,
                                tint = OverlayInk,
                                modifier = Modifier.size(metrics.bubbleIconSizeDp.dp),
                            )
                        }
                        RailEntry.Private -> {
                            Icon(
                                painter = painterResource(R.drawable.ic_lock),
                                contentDescription = null,
                                tint = OverlayInk,
                                modifier = Modifier.size(metrics.bubbleIconSizeDp.dp),
                            )
                        }
                        RailEntry.Launcher -> {
                            Icon(
                                painter = painterResource(R.drawable.ic_settings),
                                contentDescription = null,
                                tint = OverlayInk,
                                modifier = Modifier.size(metrics.bubbleIconSizeDp.dp),
                            )
                        }
                        is RailEntry.Letter -> {
                            Text(
                                text = currentActiveEntry.char.toString(),
                                fontSize = bubbleFontSizeSp,
                                maxLines = 1,
                                softWrap = false,
                                fontWeight = FontWeight.SemiBold,
                                color = OverlayInk,
                            )
                        }
                    }
                }
            }
        }
    }
}
