package io.github.agaruppa.minislauncher.ui.home

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos

/** Peak scale of the Home row that sits under the finger: 9 % up, neighbours fade to 1. */
const val HOME_ROW_MAGNIFY_MAX_SCALE = 1.09f

/** Reach of the Home row magnifier, in dp: the row under the finger plus its neighbours. */
const val HOME_ROW_MAGNIFY_RADIUS_DP = 96f

/**
 * Visual scale of one Home row, as Niagara's finger lens does it: the row whose centre is under
 * the finger reaches [maxScale], rows further away fall back to 1.0 with a raised cosine, and
 * anything outside [radiusPx] is left alone. Purely visual - it never takes part in layout, so
 * the row height and the list geometry stay exactly as they were.
 */
fun computeHomeRowMagnifyScale(
    rowCenterY: Float,
    fingerY: Float,
    radiusPx: Float,
    maxScale: Float = HOME_ROW_MAGNIFY_MAX_SCALE,
): Float {
    if (radiusPx <= 0f || maxScale <= 1f) return 1f
    if (rowCenterY.isNaN() || fingerY.isNaN()) return 1f
    val dist = abs(rowCenterY - fingerY)
    if (dist >= radiusPx) return 1f
    val factor = 0.5f * (1f + cos(PI.toFloat() * (dist / radiusPx)))
    return 1f + (maxScale - 1f) * factor
}

/** Finger travel past the midpoint between two rows before the magnified row changes, in dp. */
const val HOME_ROW_SWITCH_HYSTERESIS_DP = 10f

/**
 * Row the finger is on: the row whose centre is nearest [fingerY]. [previousCenter] is the centre
 * of the row that was magnified before, and the switch away from it needs the finger to pass the
 * midpoint between the two rows by [hysteresisPx]. The hysteresis is per row, not per pixel, so a
 * finger resting on the boundary does not flap between the two rows.
 *
 * Returns the index into [centers], or -1 when there is nothing to pick from.
 */
fun resolveMagnifiedRowIndex(
    centers: List<Float>,
    fingerY: Float,
    previousCenter: Float,
    hysteresisPx: Float,
): Int {
    if (centers.isEmpty() || fingerY.isNaN()) return -1
    var nearest = -1
    var nearestDist = Float.MAX_VALUE
    for (i in centers.indices) {
        val center = centers[i]
        if (center.isNaN() || center == Float.POSITIVE_INFINITY || center == Float.NEGATIVE_INFINITY) continue
        val dist = abs(center - fingerY)
        if (dist < nearestDist) {
            nearestDist = dist
            nearest = i
        }
    }
    if (nearest < 0) return -1
    if (previousCenter.isNaN()) return nearest
    val previous = centers.indexOfFirst { it == previousCenter }
    if (previous < 0 || previous == nearest) return nearest
    val previousDist = abs(centers[previous] - fingerY)
    return if (previousDist - nearestDist < hysteresisPx.coerceAtLeast(0f)) previous else nearest
}

/**
 * Per-row scratch holder: the row centre in root coordinates, refreshed on every placement
 * (including the ones caused by scrolling). Deliberately not snapshot state - the value is read
 * inside the layer block only, so scrolling never recomposes a row.
 */
@Stable
class HomeRowMagnifySlot {
    var centerY: Float = Float.NaN
}

/**
 * Finger position for the Home list. The pointer observer of the list writes it, every row reads
 * it in its graphics layer, so a finger moving over the list invalidates layers only and never
 * recomposes the rows.
 */
@Stable
class HomeRowMagnifier {
    /** Root Y of the list's top edge, refreshed on placement; only used to convert touches. */
    var listOriginY: Float = 0f

    /** Root Y of the finger while it is on the list; kept after release to fade the scale out. */
    var fingerY by mutableFloatStateOf(Float.NaN)
        private set

    /** True while a finger touches the list; drives the spring that fades the scale in and out. */
    var pressed by mutableStateOf(false)
        private set

    /**
     * Called when the finger moves on to another row. Plain callback, not snapshot state: the
     * screen wires it to the Home tick of the Vibration settings.
     */
    var onRowChange: (() -> Unit)? = null

    /** Rows that are currently placed, each with its centre in root coordinates. */
    private val rows = ArrayList<HomeRowMagnifySlot>()

    /** Centre of the row that is magnified right now; NaN until the first row is picked. */
    private var activeRowCenter = Float.NaN

    /** Hysteresis of the row switch, in pixels; set by the screen from dp. */
    var rowSwitchHysteresisPx: Float = 0f

    fun attachRow(slot: HomeRowMagnifySlot) {
        if (rows.none { it === slot }) rows.add(slot)
    }

    fun detachRow(slot: HomeRowMagnifySlot) {
        rows.removeAll { it === slot }
        // The row that was magnified is gone: forget it, so the next finger position is silent.
        if (slot.centerY == activeRowCenter) activeRowCenter = Float.NaN
    }

    fun onFingerDown(localY: Float) {
        pressed = true
        fingerY = listOriginY + localY
        // The row under the finger at touch-down is picked silently: only a move to another row ticks.
        activeRowCenter = nearestRowCenter(fingerY)
    }

    fun onFingerMove(localY: Float) {
        fingerY = listOriginY + localY
        notifyRowChange(fingerY)
    }

    /** Ticks when the finger has clearly moved on to another row. */
    private fun notifyRowChange(rootY: Float) {
        val centers = rows.map { it.centerY }
        val index = resolveMagnifiedRowIndex(
            centers = centers,
            fingerY = rootY,
            previousCenter = activeRowCenter,
            hysteresisPx = rowSwitchHysteresisPx,
        )
        if (index < 0) return
        val picked = centers[index]
        if (picked == activeRowCenter) return
        val hadRow = !activeRowCenter.isNaN()
        activeRowCenter = picked
        if (hadRow) onRowChange?.invoke()
    }

    private fun nearestRowCenter(rootY: Float): Float {
        val centers = rows.map { it.centerY }.filter { it.isFinite() }
        val index = resolveMagnifiedRowIndex(centers, rootY, Float.NaN, 0f)
        return if (index < 0) Float.NaN else centers[index]
    }

    /** Finger up or cancelled: the last position stays so the scale springs back instead of snapping. */
    fun onFingerUp() {
        pressed = false
    }

    /** Hard reset for disposal: forgets the position so no stale lens is left behind. */
    fun reset() {
        pressed = false
        fingerY = Float.NaN
        activeRowCenter = Float.NaN
    }
}

/**
 * Graphics-layer modifier of one Home row: it reports its own centre and scales about it. The
 * scale is read in the draw phase, so the row keeps its measured height and the LazyColumn never
 * re-measures because of the effect.
 */
@Composable
fun rememberHomeRowMagnifierModifier(
    magnifier: HomeRowMagnifier,
    slot: HomeRowMagnifySlot,
    radiusPx: Float,
    maxScale: Float = HOME_ROW_MAGNIFY_MAX_SCALE,
): Modifier {
    val strengthState = animateFloatAsState(
        targetValue = if (magnifier.pressed) 1f else 0f,
        animationSpec = spring(
            stiffness = Spring.StiffnessMediumLow,
            dampingRatio = Spring.DampingRatioNoBouncy,
        ),
        label = "homeRowMagnify",
    )
    DisposableEffect(magnifier, slot) {
        magnifier.attachRow(slot)
        onDispose { magnifier.detachRow(slot) }
    }
    return remember(magnifier, slot, radiusPx, maxScale, strengthState) {
        Modifier
            .onGloballyPositioned { coordinates ->
                slot.centerY = coordinates.boundsInRoot().center.y
            }
            .graphicsLayer {
                val eased = strengthState.value
                val finger = magnifier.fingerY
                val target = if (eased <= 0.001f) {
                    1f
                } else {
                    computeHomeRowMagnifyScale(
                        rowCenterY = slot.centerY,
                        fingerY = finger,
                        radiusPx = radiusPx,
                        maxScale = maxScale,
                    )
                }
                val scale = 1f + (target - 1f) * eased
                scaleX = scale
                scaleY = scale
            }
    }
}
