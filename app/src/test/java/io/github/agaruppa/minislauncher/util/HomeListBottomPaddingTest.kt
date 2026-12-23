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
}
