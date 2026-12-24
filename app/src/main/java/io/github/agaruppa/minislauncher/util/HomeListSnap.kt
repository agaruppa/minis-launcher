package io.github.agaruppa.minislauncher.util

/**
 * Snap-to-row of the Home list.
 *
 * The owner's complaint: the list could come to rest with its top row half cut under the widget
 * and the header, and there is no way to cancel a scroll on a long list. So once the list has
 * been quiet for a while, the first visible row is measured and the list is glided a little
 * further:
 *
 *  - less than half of the row is on screen: the row is finished off upwards, the next row takes
 *    the top of the list;
 *  - half or more of the row is on screen: the row is brought back whole.
 *
 * The list is deliberately left alone for [SETTLE_DELAY_MS] after it stops: the owner may still
 * be leafing further down the list, and an instant "return" would fight him. A new touch, a new
 * scroll, the rubber band or the alphabet rail drops the countdown ([HomeListSnapSettler]).
 *
 * All of it is pure arithmetic on pixels and milliseconds, so the choice of the target and the
 * timing are covered by plain unit tests; the screen only owns the trigger and the short glide.
 */
object HomeListSnap {

    /** Length of the glide to the whole row. Short: the list must not feel like it is running. */
    const val DURATION_MS = 180

    /**
     * How long the list has to stay quiet (at rest, no finger on it, no gesture) before the snap
     * may run. The owner asked for five seconds: he keeps leafing through the list without
     * interruption, and only a real pause means he has stopped at a row.
     */
    const val SETTLE_DELAY_MS = 5_000L

    /** Step of the quiet re-check while the settle delay is running. */
    const val SETTLE_STEP_MS = 100L

    /**
     * A row that is cut by a pixel or less is already whole: the snap would only fight rounding
     * and could bounce between two offsets forever.
     */
    const val TOLERANCE_PX = 1

    /**
     * How far the rows may overhang the list viewport and the list still counts as fitting: the
     * same small tolerance the bottom padding is decided on ([HOME_LIST_FIT_TOLERANCE_PX]). The
     * overhang itself is taken out of the header's top step, so a list inside this band has no
     * scroll extent at all and is brought back to its first row instead of resting scrolled.
     */
    const val FIT_TOLERANCE_PX = HOME_LIST_FIT_TOLERANCE_PX

    /** What the list should do about the row that is cut at the top. */
    enum class Mode {
        /** Leave the list alone. */
        NONE,

        /** Bring the cut row back so its top edge sits at the top of the list. */
        SHOW_FULL_ROW,

        /** Finish the row off upwards, so the next row becomes the first whole row. */
        PUSH_ROW_UP,

        /**
         * Bring the whole list back to its very first row. Used when the list is at its end and
         * rows are hidden entirely above the widget, while the way back is short: the list fits
         * on screen, or the rows above are fewer than one row height.
         */
        BACK_TO_START,
    }

    /**
     * Result of [resolve]: [deltaPx] is what to hand to `LazyListState.animateScrollBy(deltaPx)`:
     * positive scrolls forward (towards the end of the list), negative scrolls back. Either way it
     * lands the list exactly on the chosen row.
     */
    data class Target(val mode: Mode, val deltaPx: Int) {
        val shouldAnimate: Boolean get() = mode != Mode.NONE && deltaPx != 0
    }

    /**
     * Whether the list counts as quiet for the snap at this instant.
     *
     * [snapping] is the snap's own glide: `animateScrollBy` runs inside `ScrollableState.scroll`,
     * so the list reports `isScrollInProgress == true` for the whole 180 ms of the glide. That is
     * the snap moving the list, not the owner, so it must not count as activity - otherwise the
     * quiet flow re-emits `false` the moment the glide starts, `collectLatest` cancels the very
     * coroutine that is running the glide, and the row never gets to its place (the list only
     * twitches every five seconds). A finger on the list, the rubber band, a swipe or another
     * screen still drop the snap, glide or no glide.
     */
    fun isQuiet(
        scrollInProgress: Boolean,
        fingerPressed: Boolean,
        rubberBandStretched: Boolean,
        isHomeMode: Boolean,
        snapping: Boolean = false,
    ): Boolean = isHomeMode &&
        !fingerPressed &&
        !rubberBandStretched &&
        (!scrollInProgress || snapping)

    private val NONE = Target(Mode.NONE, 0)

    /**
     * Target of the snap for the current list geometry.
     *
     * @param firstVisibleItemScrollOffset how much of the first visible row is hidden above the
     *   top of the list viewport, in pixels.
     * @param firstVisibleRowHeightPx measured height of that row, in pixels.
     * @param rowCount total number of rows in the list.
     * @param hasNextRow whether there is a row below the first visible one.
     * @param canScrollForward whether the list can still scroll towards its end.
     * @param tolerancePx cut below this size is treated as whole.
     * @param firstVisibleItemIndex index of the first visible row: 0 means no row is hidden
     *   entirely above the widget.
     * @param listFitsOnScreen whether the whole list of rows fits in the list viewport, so the
     *   list has no reason to be scrolled at all.
     */
    fun resolve(
        firstVisibleItemScrollOffset: Int,
        firstVisibleRowHeightPx: Int,
        rowCount: Int,
        hasNextRow: Boolean,
        canScrollForward: Boolean,
        tolerancePx: Int = TOLERANCE_PX,
        firstVisibleItemIndex: Int = 0,
        listFitsOnScreen: Boolean = false,
    ): Target {
        // An empty or a one-row list has nothing to align to.
        if (rowCount <= 1) return NONE
        if (firstVisibleRowHeightPx <= 0) return NONE
        val hidden = firstVisibleItemScrollOffset
        // The list is at its end, yet rows are hidden entirely above the widget (the owner's
        // case: the first row sits under the widget while the last row is already at its stop).
        // When the way back is short - the list fits on screen, or there are fewer rows above
        // than one row height - the list is brought back to its very first row instead of
        // resting scrolled: a list that fits has no reason to be scrolled at all. A long list
        // keeps the old behaviour below: only the cut row is finished, never a jump to the top.
        val scrolledBackPx = firstVisibleItemIndex * firstVisibleRowHeightPx + hidden
        if (!canScrollForward &&
            firstVisibleItemIndex > 0 &&
            (listFitsOnScreen || scrolledBackPx < firstVisibleRowHeightPx)
        ) {
            return Target(Mode.BACK_TO_START, -scrolledBackPx)
        }
        if (hidden <= tolerancePx) return NONE
        // The row is gone entirely: there is nothing to bring back or to finish off.
        if (hidden >= firstVisibleRowHeightPx) return NONE
        val visible = firstVisibleRowHeightPx - hidden
        // Less than half of the row is on screen: send it up and let the next row take the top.
        // Without a next row, or at the very end of the list where nothing is left below to
        // take its place, the row is shown whole instead.
        if (hasNextRow && canScrollForward && visible * 2 < firstVisibleRowHeightPx) {
            return Target(Mode.PUSH_ROW_UP, visible)
        }
        // The row is more than half on screen: bring it back whole, so the list scrolls back by
        // the hidden part (negative: towards the top of the list).
        return Target(Mode.SHOW_FULL_ROW, -hidden)
    }

    /**
     * How long to stay quiet before the snap. A list that cannot scroll forward has nothing left
     * below to show: a cut top row is brought back at once instead of after the settle delay,
     * so the list rests with its first row whole. The delay still applies while there is more
     * content below to scroll into.
     */
    fun settleDelayMs(canScrollForward: Boolean, baseDelayMs: Long = SETTLE_DELAY_MS): Long =
        if (canScrollForward) baseDelayMs else 0L

    /**
     * Whether the whole list of rows fits in the list viewport. Both values are the list's own
     * pixels, the content padding excluded: [contentHeightPx] is the height of all rows and
     * [viewportHeightPx] the height the list was measured at. An unknown geometry (0 or less)
     * answers false, so the snap never assumes a short list it has not measured.
     *
     * [tolerancePx] is the small overhang that still counts as a fit - the 7 px of the owner's
     * twelve rows are covered by the header top step, so that list has nothing to scroll and must
     * come back to its first row. Past the tolerance the list is a long one and keeps the old
     * behaviour.
     */
    fun listFitsOnScreen(
        contentHeightPx: Int,
        viewportHeightPx: Int,
        tolerancePx: Int = FIT_TOLERANCE_PX,
    ): Boolean = viewportHeightPx > 0 &&
        contentHeightPx > 0 &&
        contentHeightPx <= viewportHeightPx + tolerancePx.coerceAtLeast(0)
}

/**
 * Settle timer of the snap-to-row. Time is passed in, so the whole countdown is a plain unit
 * test: the snap may not run before the list has been quiet for [settleDelayMs], and any new
 * touch, scroll, swipe or alphabet rail drops the countdown to nothing.
 */
class HomeListSnapSettler(
    private val settleDelayMs: Long = HomeListSnap.SETTLE_DELAY_MS,
) {
    /** When the current quiet stretch started, or null when there is no countdown. */
    private var quietSinceMs: Long? = null

    /** Something is happening on the list: the countdown is dropped. */
    fun onActivity() {
        quietSinceMs = null
    }

    /** The list is quiet at [nowMs]. The first quiet call starts the countdown, later ones keep it. */
    fun onQuiet(nowMs: Long) {
        if (quietSinceMs == null) quietSinceMs = nowMs
    }

    /** True while a countdown is running. */
    fun isPending(): Boolean = quietSinceMs != null

    /**
     * Milliseconds still to wait before the snap at [nowMs], or null when no countdown is
     * running. Zero means the list has been quiet long enough and the snap may go.
     */
    fun remainingMs(nowMs: Long): Long? {
        val since = quietSinceMs ?: return null
        val elapsed = nowMs - since
        if (elapsed < 0L) return settleDelayMs
        return (settleDelayMs - elapsed).coerceAtLeast(0L)
    }

    /** The snap ran: the next one needs its own quiet stretch. */
    fun onSnapped() {
        quietSinceMs = null
    }
}
