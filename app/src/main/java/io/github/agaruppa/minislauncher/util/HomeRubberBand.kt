package io.github.agaruppa.minislauncher.util

import kotlin.math.abs

/**
 * Rubber-band math of the Home list: the list is pulled a little past its edge and springs back
 * when the finger lets go, instead of the platform stretch that paints the rows over the header.
 *
 * All of it is pure arithmetic on pixels, so the shape of the curve, the hard ceiling and the
 * "give the finger back first" behaviour are covered by plain unit tests.
 */
object HomeRubberBand {

    /**
     * How much of the finger travel turns into stretch. The curve below starts at this share and
     * the resistance grows with the pull, so the very first pixels follow the finger and a long
     * pull stops dead. 0.55 is the usual iOS-like value: moderate, neither stiff nor noodly.
     */
    const val COEFFICIENT = 0.55f

    /** Hard ceiling of the visual stretch, in dp. The list never moves further than this. */
    const val LIMIT_DP = 64f

    /**
     * Spring of the way back: slightly under-damped, so the list settles with one small overshoot
     * instead of snapping. Medium-low stiffness keeps the return calm.
     */
    const val RETURN_DAMPING = 0.75f
    const val RETURN_STIFFNESS = 400f

    /**
     * Visual stretch, in pixels, for [rawPullPx] pixels of finger travel past the edge.
     *
     * `stretch = limit * (1 - 1 / (rawPull * coefficient / limit + 1))`: monotonic, always shorter
     * than the finger, and it approaches [limitPx] from below without ever reaching it.
     */
    fun stretchFor(
        rawPullPx: Float,
        limitPx: Float,
        coefficient: Float = COEFFICIENT,
    ): Float {
        if (limitPx <= 0f || coefficient <= 0f) return 0f
        if (!rawPullPx.isFinite() || rawPullPx == 0f) return 0f
        val pull = abs(rawPullPx)
        val stretch = limitPx * (1f - 1f / (pull * coefficient / limitPx + 1f))
        return stretch.coerceIn(0f, limitPx) * sign(rawPullPx)
    }

    /**
     * Finger travel that produced [stretchPx]: the inverse of [stretchFor]. Used to keep pulling
     * along the same curve after a pause in the middle of a drag.
     */
    fun rawPullFor(
        stretchPx: Float,
        limitPx: Float,
        coefficient: Float = COEFFICIENT,
    ): Float {
        if (limitPx <= 0f || coefficient <= 0f) return 0f
        if (!stretchPx.isFinite() || stretchPx == 0f) return 0f
        val stretch = abs(stretchPx).coerceAtMost(limitPx * 0.999f)
        return (limitPx / coefficient) * (stretch / (limitPx - stretch)) * sign(stretchPx)
    }

    /**
     * One finger delta fed into the stretch.
     *
     *  - the delta goes the same way as the current stretch (the finger digs deeper): the stretch
     *    grows along the resistance curve of [stretchFor], so it takes more and more finger travel
     *    for the same pixels;
     *  - the delta goes back towards the content: the stretch is given back one-to-one with the
     *    finger, and once it is gone the rest of the delta is left for the list to scroll;
     *  - nothing is stretched yet: the delta starts the stretch.
     *
     * [RubberBandStep.consumedPx] is the part of the delta the stretch took (same sign as the
     * delta), so the caller can report it as consumed scroll and keep the list itself still.
     */
    fun step(
        currentStretchPx: Float,
        deltaY: Float,
        limitPx: Float,
        coefficient: Float = COEFFICIENT,
    ): RubberBandStep {
        if (limitPx <= 0f || !deltaY.isFinite() || deltaY == 0f) {
            return RubberBandStep(currentStretchPx, 0f)
        }
        if (currentStretchPx == 0f) {
            val next = stretchFor(deltaY, limitPx, coefficient)
            return RubberBandStep(next, next)
        }
        if (currentStretchPx * deltaY > 0f) {
            val raw = rawPullFor(currentStretchPx, limitPx, coefficient) + deltaY
            val next = stretchFor(raw, limitPx, coefficient)
            return RubberBandStep(next, next - currentStretchPx)
        }
        // The finger is going back: give the stretch back first, then let the list have the rest.
        val next = currentStretchPx + deltaY
        if (next * currentStretchPx > 0f) {
            return RubberBandStep(next, deltaY)
        }
        return RubberBandStep(0f, -currentStretchPx)
    }

    /**
     * Whether a leftover vertical scroll may stretch the list instead of being dropped.
     *
     * `availableY > 0` is a downward pull at the top edge, `availableY < 0` an upward pull at the
     * bottom edge. The upward pull is refused while the swipe-up gesture of this very touch is
     * armed, so Recents / Search fires exactly as before: the list never stretches first and
     * never holds the finger back. The owner asked for that priority explicitly.
     */
    fun allowsStretch(availableY: Float, upSwipeArmed: Boolean): Boolean {
        if (!availableY.isFinite() || availableY == 0f) return false
        if (availableY > 0f) return true
        return !upSwipeArmed
    }

    private fun sign(value: Float): Float = if (value < 0f) -1f else 1f
}

/** Result of feeding one finger delta into the rubber band. */
data class RubberBandStep(val stretchPx: Float, val consumedPx: Float)
