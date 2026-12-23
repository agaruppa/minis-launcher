package io.github.agaruppa.minislauncher.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeListBottomPaddingTest {

    @Test
    fun `a short list that ends above the overlay gets no padding at all`() {
        // Five rows in a tall list area: nothing is hidden, so nothing to pad and nothing to scroll.
        assertEquals(0, homeListBottomPaddingPx(viewportHeightPx = 1400, contentHeightPx = 400, requiredBottomPx = 300))
        // Exactly touching the overlay top is still no padding.
        assertEquals(0, homeListBottomPaddingPx(viewportHeightPx = 1400, contentHeightPx = 1100, requiredBottomPx = 300))
    }

    @Test
    fun `a long list gets exactly the room the overlay needs`() {
        // Rows overflow the list area: the last row must be able to stop right above the overlay.
        assertEquals(300, homeListBottomPaddingPx(viewportHeightPx = 1400, contentHeightPx = 3000, requiredBottomPx = 300))
        // Rows that only reach into the overlay by a few pixels still get the full room, no more.
        assertEquals(300, homeListBottomPaddingPx(viewportHeightPx = 1400, contentHeightPx = 1101, requiredBottomPx = 300))
    }

    @Test
    fun `a hidden overlay adds nothing even on a long list`() {
        assertEquals(0, homeListBottomPaddingPx(viewportHeightPx = 1400, contentHeightPx = 3000, requiredBottomPx = 0))
        assertEquals(0, homeListBottomPaddingPx(viewportHeightPx = 1400, contentHeightPx = 3000, requiredBottomPx = -40))
    }

    @Test
    fun `smaller bottom elements give a smaller reserve`() {
        // No media widget, no chips row, no bottom bar: only the nav bar and a small comfort gap.
        assertEquals(56, homeListBottomPaddingPx(viewportHeightPx = 1400, contentHeightPx = 3000, requiredBottomPx = 56))
        // Media widget plus chips row plus the bottom bar.
        assertEquals(300, homeListBottomPaddingPx(viewportHeightPx = 1400, contentHeightPx = 3000, requiredBottomPx = 300))
    }

    @Test
    fun `an unmeasured list keeps the full reserve`() {
        // Before the first layout pass, and while the height is unknown (first or last row not laid out).
        assertEquals(300, homeListBottomPaddingPx(viewportHeightPx = 0, contentHeightPx = 0, requiredBottomPx = 300))
        assertEquals(300, homeListBottomPaddingPx(viewportHeightPx = 1400, contentHeightPx = 0, requiredBottomPx = 300))
        assertEquals(300, homeListBottomPaddingPx(viewportHeightPx = 1400, contentHeightPx = -1, requiredBottomPx = 300))
    }

    @Test
    fun `padding never grows past what the bottom elements need`() {
        val viewports = listOf(0, 1, 600, 1400, 2400)
        val contents = listOf(-1, 0, 1, 100, 700, 1100, 1400, 3000, 20000)
        val required = listOf(0, 1, 56, 120, 300, 800)
        for (v in viewports) {
            for (c in contents) {
                for (r in required) {
                    val pad = homeListBottomPaddingPx(v, c, r)
                    assertTrue("pad must be >= 0 for v=$v c=$c r=$r", pad >= 0)
                    assertTrue("pad must be <= r for v=$v c=$c r=$r", pad <= r.coerceAtLeast(0))
                    // Either nothing, or the full reserve: never a half measure that would still
                    // leave the last row under the overlay.
                    assertTrue(
                        "pad must be 0 or r for v=$v c=$c r=$r, got $pad",
                        pad == 0 || pad == r,
                    )
                }
            }
        }
    }

    @Test
    fun `a list that fits without padding never asks for a scroll`() {
        // Scroll extent of the list = content + padding - viewport. A short list must give 0.
        val viewport = 1400
        val required = 300
        val shortContent = 900
        val pad = homeListBottomPaddingPx(viewport, shortContent, required)
        assertEquals(0, pad)
        assertEquals(0, (shortContent + pad - viewport).coerceAtLeast(0))
        // And the last row stays above the overlay (viewport - required = 1100).
        assertTrue(shortContent <= viewport - required)
    }

    // --- the measure loop the owner saw: "I shortened the list, the screen still moves" --------

    @Test
    fun `the padding is decided once and stays put pass after pass`() {
        val viewport = 1400          // the list's own height, content padding excluded
        val required = 300
        // The threshold is viewport - required: below it the rows already clear the overlay.
        for ((content, expected) in listOf(
            (viewport - required - 1) to 0,       // one pixel short of the threshold
            (viewport - required) to 0,           // rows end exactly at the top of the overlay
            (viewport - required + 1) to required,
            (viewport - 1) to required,           // rows end just above the bottom of the viewport
            (viewport) to required,
            (viewport + 1) to required,
            (viewport + 500) to required,
        )) {
            var pad = 0
            repeat(5) {
                pad = homeListBottomPaddingPx(viewport, content, required)
                assertEquals("content=$content pass=$it", expected, pad)
            }
        }
    }

    @Test
    fun `the viewport that counted the padding did flip between zero and the reserve`() {
        // Regression note for the old call site: layoutInfo.viewportEndOffset - viewportStartOffset
        // also counts the content padding, so with a padding of `required` the test
        // content + required > viewport + required reduced to content > viewport and the padding
        // flipped on every measuring pass for any content inside the band.
        val viewport = 1400
        val required = 300
        val content = 1300               // viewport - required < content <= viewport
        var pad = 0
        val seen = mutableListOf<Int>()
        repeat(4) {
            pad = homeListBottomPaddingPx(viewport + pad, content, required)
            seen += pad
        }
        assertEquals(listOf(300, 0, 300, 0), seen)

        // The same rows with the list's own height as the viewport: one decision, no flip.
        repeat(4) { assertEquals(300, homeListBottomPaddingPx(viewport, content, required)) }
    }

    // --- the reserve itself -------------------------------------------------------------------

    @Test
    fun `the reserve is the measured overlay clearance plus a small gap`() {
        val density = 3                                  // 3x phone like the owner's
        val gapPx = (HOME_LIST_BOTTOM_GAP_DP * density).toInt()   // 4 dp
        for (navBarDp in listOf(24, 48)) {                // gesture navigation, three buttons
            for (textScale in listOf(1.0f, 1.3f)) {
                // What the overlay node measures: its own 2 x 18 dp paddings, the navigation bar
                // inset and the content (chips + media card + search bar), which grows with text.
                val contentDp = 192f * textScale
                val clearancePx = ((navBarDp + 36f + contentDp) * density).toInt()
                // The starting guess the screen uses before the first measurement.
                val fallbackPx = ((32f + navBarDp + 84f + 48f + 68f) * density).toInt()

                val reserve = homeListBottomReservePx(clearancePx, gapPx, fallbackPx)

                // The last row can be scrolled to `reserve` above the bottom of the list, the
                // first visible overlay pixel is `clearancePx` above it: the row clears the
                // buttons by the gap, at either navigation mode and either text scale.
                assertTrue(
                    "nav=$navBarDp scale=$textScale reserve=$reserve clearance=$clearancePx",
                    reserve >= clearancePx + gapPx,
                )
                assertTrue(
                    "reserve must not overshoot by more than the gap: $reserve vs $clearancePx",
                    reserve <= clearancePx + gapPx + 2,
                )
            }
        }
    }

    @Test
    fun `a hidden overlay only leaves the starting guess`() {
        assertEquals(200, homeListBottomReservePx(0, 12, 200))
        // A negative gap can never eat into the clearance.
        assertEquals(300, homeListBottomReservePx(300, -12, 0))
        assertEquals(0, homeListBottomReservePx(0, 12, 0))
    }
}
