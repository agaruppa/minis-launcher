package io.github.agaruppa.minislauncher.ui.home

import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import io.github.agaruppa.minislauncher.util.HomeRubberBand
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Rubber band of the Home list: holds the current stretch and springs it back to zero.
 *
 * The stretch is a plain snapshot float read inside the list's `offset { }` block, so a pull only
 * invalidates the placement of the list and never recomposes a row. The math lives in
 * [HomeRubberBand]; this class only owns the state and the way back.
 */
@Stable
class HomeRubberBandState(
    private val scope: CoroutineScope,
    private val limitPx: Float,
    private val coefficient: Float = HomeRubberBand.COEFFICIENT,
) {
    /**
     * Signed visual shift of the list in pixels: positive is a downward pull at the top edge,
     * negative an upward pull at the bottom edge. Zero means the list sits where it belongs.
     */
    var offsetPx by mutableFloatStateOf(0f)
        private set

    private var returnJob: Job? = null

    /** True while the list is away from its resting place. */
    val isStretched: Boolean get() = offsetPx != 0f

    /**
     * Leftover scroll the list could not use. Returns the part the stretch took (same sign as
     * [availableY]), so the caller can report it as consumed and keep the list still.
     *
     * When the stretch is not allowed the delta is dropped untouched (returns 0), which is what
     * keeps the swipe-up gesture free of the spring.
     */
    fun onScrollDelta(availableY: Float, allowed: Boolean): Float {
        if (!allowed) return 0f
        val step = HomeRubberBand.step(offsetPx, availableY, limitPx, coefficient)
        if (step.consumedPx == 0f) return 0f
        cancelReturn()
        offsetPx = step.stretchPx
        return step.consumedPx
    }

    /**
     * Finger coming back towards the content while the list is still stretched: the stretch is
     * given back before the list starts to scroll, so the rows do not run away under the finger.
     */
    fun unwindDelta(availableY: Float): Float {
        if (offsetPx == 0f) return 0f
        val step = HomeRubberBand.step(offsetPx, availableY, limitPx, coefficient)
        if (step.consumedPx == 0f) return 0f
        cancelReturn()
        offsetPx = step.stretchPx
        return step.consumedPx
    }

    /**
     * Finger up: the list springs back to where it was, with the leftover velocity of the release
     * so a fast pull bounces a little further instead of stopping dead.
     */
    fun release(initialVelocityPxPerSecond: Float = 0f) {
        val start = offsetPx
        if (start == 0f) {
            cancelReturn()
            return
        }
        // Already on its way back and no new velocity to give: keep the running spring, so the
        // safety call at the end of a gesture never restarts the bounce from the middle.
        if (initialVelocityPxPerSecond == 0f && returnJob?.isActive == true) return
        cancelReturn()
        returnJob = scope.launch {
            animate(
                initialValue = start,
                targetValue = 0f,
                initialVelocity = initialVelocityPxPerSecond,
                animationSpec = spring(
                    dampingRatio = HomeRubberBand.RETURN_DAMPING,
                    stiffness = HomeRubberBand.RETURN_STIFFNESS,
                ),
            ) { value, _ -> offsetPx = value }
            offsetPx = 0f
        }
    }

    /** Drops the stretch at once: the screen changed hands (a swipe fired, Home was left). */
    fun snapToRest() {
        cancelReturn()
        offsetPx = 0f
    }

    private fun cancelReturn() {
        returnJob?.cancel()
        returnJob = null
    }
}
