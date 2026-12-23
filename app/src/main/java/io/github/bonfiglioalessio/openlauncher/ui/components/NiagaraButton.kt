package io.github.bonfiglioalessio.openlauncher.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.bonfiglioalessio.openlauncher.data.model.AppInfo
import io.github.bonfiglioalessio.openlauncher.ui.theme.NiagaraOrange

/**
 * Floating "Niagara Button": a round orange button in the bottom-right corner of Home.
 * A tap opens [primaryApp]; a swipe up on the button opens [swipeApp]. The gesture is handled
 * here (and consumed), so the Home swipe/double-tap detectors do not fire under the button.
 */
@Composable
fun NiagaraButton(
    primaryApp: AppInfo?,
    swipeApp: AppInfo?,
    onTap: () -> Unit,
    onSwipeUp: () -> Unit,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    size: Dp = 56.dp,
) {
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val swipeUpThresholdPx = with(density) { 24.dp.toPx() }
    val currentOnTap by rememberUpdatedState(onTap)
    val currentOnSwipeUp by rememberUpdatedState(onSwipeUp)
    val hasSwipeApp = swipeApp != null

    Box(
        modifier = modifier
            .size(size)
            .shadow(elevation = 6.dp, shape = CircleShape, clip = false)
            .clip(CircleShape)
            .background(NiagaraOrange)
            .then(
                if (contentDescription != null) {
                    Modifier.semantics { this.contentDescription = contentDescription }
                } else {
                    Modifier
                }
            )
            .pointerInput(hasSwipeApp, swipeUpThresholdPx) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    var totalDy = 0f
                    var firedSwipe = false
                    var released = false
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id }
                        if (change == null) {
                            released = true
                            break
                        }
                        if (change.pressed) {
                            totalDy += change.position.y - change.previousPosition.y
                        }
                        change.consume()
                        if (!firedSwipe && totalDy <= -swipeUpThresholdPx) {
                            firedSwipe = true
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            if (hasSwipeApp) currentOnSwipeUp()
                        }
                        if (!change.pressed) {
                            released = true
                            break
                        }
                    }
                    if (released && !firedSwipe) {
                        currentOnTap()
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        val app = primaryApp
        if (app != null) {
            AppIcon(app = app, size = size * 0.56f)
        } else {
            // No app bound yet: a plain white dot keeps the button recognisable.
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.9f)),
            )
        }
    }
}
