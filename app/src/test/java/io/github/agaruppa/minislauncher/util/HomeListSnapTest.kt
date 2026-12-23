package io.github.agaruppa.minislauncher.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class HomeListSnapTest {

    private val row = 120

    private fun resolve(
        offset: Int,
        rowHeight: Int = row,
        rowCount: Int = 40,
        hasNextRow: Boolean = true,
        canScrollForward: Boolean = true,
    ) = HomeListSnap.resolve(
        firstVisibleItemScrollOffset = offset,
        firstVisibleRowHeightPx = rowHeight,
        rowCount = rowCount,
        hasNextRow = hasNextRow,
        canScrollForward = canScrollForward,
    )

    @Test
    fun `a whole row at the top needs no snap`() {
        val target = resolve(offset = 0)
        assertEquals(HomeListSnap.Mode.NONE, target.mode)
        assertEquals(0, target.deltaPx)
        assertFalse(target.shouldAnimate)
    }

    @Test
    fun `a cut of one pixel is rounding, not a cut row`() {
        assertFalse(resolve(offset = 1).shouldAnimate)
        assertTrue(resolve(offset = 2).shouldAnimate)
    }

    @Test
    fun `a sliver of a row is finished off upwards`() {
        // 100 of 120 px hidden: only 20 px of the row is on screen.
        val target = resolve(offset = 100)
        assertEquals(HomeListSnap.Mode.PUSH_ROW_UP, target.mode)
        // Scrolling 20 px forward brings the row's bottom to the top, the next row becomes first.
        assertEquals(20, target.deltaPx)
    }

    @Test
    fun `a row that is more than half visible is brought back whole`() {
        // 30 of 120 px hidden: 90 px visible, the row must come back, so the list scrolls back.
        val target = resolve(offset = 30)
        assertEquals(HomeListSnap.Mode.SHOW_FULL_ROW, target.mode)
        assertEquals(-30, target.deltaPx)
    }

    @Test
    fun `exactly half visible is brought back whole`() {
        val target = resolve(offset = 60)
        assertEquals(HomeListSnap.Mode.SHOW_FULL_ROW, target.mode)
        assertEquals(-60, target.deltaPx)
    }

    @Test
    fun `the last row is never pushed up out of the list`() {
        val target = resolve(offset = 110, hasNextRow = false)
        assertEquals(HomeListSnap.Mode.SHOW_FULL_ROW, target.mode)
        assertEquals(-110, target.deltaPx)
    }

    @Test
    fun `an empty or a one-row list is left alone`() {
        assertFalse(resolve(offset = 40, rowCount = 0).shouldAnimate)
        assertFalse(resolve(offset = 40, rowCount = 1).shouldAnimate)
    }

    @Test
    fun `a list at its end still brings the cut row back`() {
        // The owner's case: 92 of a 108 px row hidden, nothing more to scroll into.
        val target = resolve(offset = 92, rowHeight = 108, rowCount = 12, canScrollForward = false)
        assertEquals(HomeListSnap.Mode.SHOW_FULL_ROW, target.mode)
        assertEquals(-92, target.deltaPx)
    }

    @Test
    fun `a list at its end brings back even a row with less than half on screen`() {
        // Pushing the row up would need content below it, and at the end there is none.
        val target = resolve(offset = 100, rowHeight = 108, rowCount = 12, canScrollForward = false)
        assertEquals(HomeListSnap.Mode.SHOW_FULL_ROW, target.mode)
        assertEquals(-100, target.deltaPx)
    }

    @Test
    fun `the same cut pushes the row up while content is still below`() {
        val target = resolve(offset = 100, rowHeight = 108, rowCount = 12, canScrollForward = true)
        assertEquals(HomeListSnap.Mode.PUSH_ROW_UP, target.mode)
        assertEquals(8, target.deltaPx)
    }

    @Test
    fun `the settle delay is dropped when the list cannot scroll forward`() {
        assertEquals(0L, HomeListSnap.settleDelayMs(canScrollForward = false))
        assertEquals(HomeListSnap.SETTLE_DELAY_MS, HomeListSnap.settleDelayMs(canScrollForward = true))
        assertEquals(5000L, HomeListSnap.settleDelayMs(canScrollForward = true, baseDelayMs = 5000L))
    }

    @Test
    fun `no snap when the row height is unknown`() {
        assertFalse(resolve(offset = 40, rowHeight = 0).shouldAnimate)
        assertFalse(resolve(offset = 40, rowHeight = -5).shouldAnimate)
    }

    @Test
    fun `a row that is hidden entirely is not chased`() {
        assertFalse(resolve(offset = 120).shouldAnimate)
        assertFalse(resolve(offset = 400).shouldAnimate)
    }

    @Test
    fun `the snap always moves by less than one row and lands on a row edge`() {
        for (offset in 2 until row) {
            val target = resolve(offset = offset)
            assertTrue("offset=$offset must animate", target.shouldAnimate)
            assertTrue("offset=$offset must stay inside one row", abs(target.deltaPx) <= row)
            // The direction follows the mode: a sliver goes up, a half-visible row comes back.
            if (target.mode == HomeListSnap.Mode.PUSH_ROW_UP) {
                assertTrue("offset=$offset must move forward", target.deltaPx > 0)
            } else {
                assertTrue("offset=$offset must move back", target.deltaPx < 0)
            }
        }
    }

    @Test
    fun `the target row is always a whole row afterwards`() {
        // Whatever the cut, after the snap the top of the list is the top edge of a row:
        // either the same row (offset 0) or the next one (offset 0 again). The delta is what is
        // handed to animateScrollBy, so it is added to the hidden part.
        for (offset in 0 until row) {
            val target = resolve(offset = offset)
            val hiddenAfter = when (target.mode) {
                HomeListSnap.Mode.NONE -> offset
                HomeListSnap.Mode.SHOW_FULL_ROW -> offset + target.deltaPx
                HomeListSnap.Mode.PUSH_ROW_UP -> (offset + target.deltaPx) - row
            }
            val allowed = if (target.mode == HomeListSnap.Mode.NONE) HomeListSnap.TOLERANCE_PX else 0
            assertTrue("offset=$offset lands on $hiddenAfter hidden", hiddenAfter in 0..allowed)
        }
    }

    // --- the quiet condition ----------------------------------------------------------------

    @Test
    fun `a resting home list with no finger on it is quiet`() {
        assertTrue(
            HomeListSnap.isQuiet(
                scrollInProgress = false,
                fingerPressed = false,
                rubberBandStretched = false,
                isHomeMode = true,
            )
        )
    }

    @Test
    fun `the snap's own glide does not count as the owner scrolling`() {
        // animateScrollBy runs inside ScrollableState.scroll, so isScrollInProgress is true for
        // the whole glide. Without the snapping flag the quiet flow re-emits false the moment the
        // glide starts and collectLatest cancels the glide itself: the row never gets its place.
        assertTrue(
            HomeListSnap.isQuiet(
                scrollInProgress = true,
                fingerPressed = false,
                rubberBandStretched = false,
                isHomeMode = true,
                snapping = true,
            )
        )
        // Without the flag the same scroll is the owner and the snap must stay away.
        assertFalse(
            HomeListSnap.isQuiet(
                scrollInProgress = true,
                fingerPressed = false,
                rubberBandStretched = false,
                isHomeMode = true,
                snapping = false,
            )
        )
    }

    @Test
    fun `a finger, the rubber band or another screen still drop the snap mid-glide`() {
        assertFalse(
            HomeListSnap.isQuiet(
                scrollInProgress = true,
                fingerPressed = true,
                rubberBandStretched = false,
                isHomeMode = true,
                snapping = true,
            )
        )
        assertFalse(
            HomeListSnap.isQuiet(
                scrollInProgress = false,
                fingerPressed = false,
                rubberBandStretched = true,
                isHomeMode = true,
                snapping = true,
            )
        )
        assertFalse(
            HomeListSnap.isQuiet(
                scrollInProgress = false,
                fingerPressed = false,
                rubberBandStretched = false,
                isHomeMode = false,
                snapping = true,
            )
        )
    }
}
