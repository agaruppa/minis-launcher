package io.github.agaruppa.minislauncher.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.agaruppa.minislauncher.R
import io.github.agaruppa.minislauncher.data.model.AppInfo
import io.github.agaruppa.minislauncher.ui.theme.LocalAppPalette

/**
 * Floating "Niagara Button": a round button in the bottom-right corner of Home, painted with
 * the accent of the colour scheme picked in Settings → Colors (ink on it from the palette).
 * A tap opens [primaryApp] (or [primaryUrl]); a swipe up opens [swipeApp] (or [swipeUrl]).
 * The gesture is handled here (and consumed), so the Home swipe/double-tap detectors do not
 * fire under the button.
 */
@Composable
fun NiagaraButton(
    primaryApp: AppInfo?,
    swipeApp: AppInfo?,
    onTap: () -> Unit,
    onSwipeUp: () -> Unit,
    modifier: Modifier = Modifier,
    primaryUrl: String? = null,
    swipeUrl: String? = null,
    primaryUrlLabel: String? = null,
    contentDescription: String? = null,
    size: Dp = 56.dp,
) {
    val haptic = LocalHapticFeedback.current
    val palette = LocalAppPalette.current
    val density = LocalDensity.current
    val swipeUpThresholdPx = with(density) { 24.dp.toPx() }
    val currentOnTap by rememberUpdatedState(onTap)
    val currentOnSwipeUp by rememberUpdatedState(onSwipeUp)
    val hasSwipeTarget = swipeApp != null || swipeUrl != null

    Box(
        modifier = modifier
            .size(size)
            .shadow(elevation = 6.dp, shape = CircleShape, clip = false)
            .clip(CircleShape)
            .background(palette.primary)
            .semantics {
                role = Role.Button
                if (contentDescription != null) {
                    this.contentDescription = contentDescription
                }
                onClick {
                    currentOnTap()
                    true
                }
            }
            .pointerInput(hasSwipeTarget, swipeUpThresholdPx) {
                val touchSlop = viewConfiguration.touchSlop
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    val startPos = down.position
                    var totalDy = 0f
                    var movedBeyondSlop = false
                    var firedSwipe = false
                    var released = false
                    var withinBounds = true
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id }
                        if (change == null) {
                            released = true
                            break
                        }
                        if (change.pressed) {
                            totalDy += change.position.y - change.previousPosition.y
                            if ((change.position - startPos).getDistance() > touchSlop) {
                                movedBeyondSlop = true
                            }
                            withinBounds = change.position.x in 0f..this.size.width.toFloat() &&
                                change.position.y in 0f..this.size.height.toFloat()
                        }
                        change.consume()
                        if (!firedSwipe && totalDy <= -swipeUpThresholdPx) {
                            firedSwipe = true
                            if (hasSwipeTarget) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                currentOnSwipeUp()
                            }
                        }
                        if (!change.pressed) {
                            released = true
                            break
                        }
                    }
                    if (released && !firedSwipe && (!movedBeyondSlop || withinBounds)) {
                        currentOnTap()
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        val app = primaryApp
        val url = primaryUrl
        when {
            app != null -> AppIcon(
                app = app,
                size = size * 0.90f,
                modifier = Modifier.clip(CircleShape),
            )
            url != null -> {
                val label = primaryUrlLabel?.trim().orEmpty()
                if (label.isNotEmpty()) {
                    // A link has no launcher icon: show the first letter of its name.
                    Text(
                        text = label.take(1).uppercase(),
                        color = palette.onPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = (size.value * 0.42f).sp,
                    )
                } else {
                    Icon(
                        painter = painterResource(R.drawable.ic_open_in_new),
                        contentDescription = null,
                        tint = palette.onPrimary,
                        modifier = Modifier.size(size * 0.5f),
                    )
                }
            }
            else -> {
                // No target bound yet: a plain white dot keeps the button recognisable.
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(palette.onPrimary.copy(alpha = 0.9f)),
                )
            }
        }
    }
}
