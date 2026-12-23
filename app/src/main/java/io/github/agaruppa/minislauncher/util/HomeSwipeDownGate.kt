package io.github.agaruppa.minislauncher.util

/**
 * Where a downward drag on Home belongs: to the launcher or to the system.
 *
 * The shade gesture of the system starts at the very top of the screen, on the status bar strip,
 * and that strip is the system's: a drag that began there is never consumed by the launcher, so
 * the standard pull-down for the notification shade keeps working exactly as it always did.
 * Everything below the strip belongs to the launcher: the list answers the drag with its rubber
 * band and springs back, and nothing on Home asks the system for the shade.
 *
 * Why this exists: Home used to call `expandNotificationsPanel` on any downward drag that reached
 * its threshold. While the list scrolled, the list ate the drag first and the call almost never
 * ran; once a short list stopped scrolling at all, the drag reached the handler every time and
 * the shade opened from anywhere on the screen, bottom half included.
 *
 * Pure arithmetic on pixels, so both the strip and the ownership rule are covered by plain unit
 * tests.
 */
object HomeSwipeDownGate {

    /** Smallest strip that still counts as the system shade area, in dp. */
    const val MIN_EDGE_DP = 24f

    /**
     * Largest strip, in dp. A tall status bar (a cut-out, a big text scale) must not grow the
     * system strip far enough to swallow the top of the Home list.
     */
    const val MAX_EDGE_DP = 48f

    /** Strip used when the window reports no usable status bar inset, in dp. */
    const val FALLBACK_EDGE_DP = 24f

    /**
     * Height of the system strip in pixels, from the status bar inset the window reports.
     *
     * Clamped to [MIN_EDGE_DP]..[MAX_EDGE_DP] so a zero inset (immersive mode, hidden status bar)
     * still leaves the standard top edge to the system and an oversized one never grows past the
     * clamp. A broken density falls back to [FALLBACK_EDGE_DP] at density 1 rather than throwing.
     */
    fun systemEdgePx(statusBarInsetPx: Float, density: Float): Float {
        if (!density.isFinite() || density <= 0f) return FALLBACK_EDGE_DP
        val inset = if (statusBarInsetPx.isFinite()) statusBarInsetPx else 0f
        return inset.coerceIn(MIN_EDGE_DP * density, MAX_EDGE_DP * density)
    }

    /**
     * True when the launcher owns a downward drag that started at [startY] (root pixels): the
     * drag is consumed, the list rubber band answers it and nothing else reacts to it.
     *
     * False inside the system strip, where the drag is left alone so the system opens the shade.
     */
    fun launcherOwnsDownDrag(startY: Float, systemEdgePx: Float): Boolean {
        if (!startY.isFinite()) return false
        if (!systemEdgePx.isFinite() || systemEdgePx <= 0f) return true
        return startY >= systemEdgePx
    }
}
