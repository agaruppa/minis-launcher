package io.github.agaruppa.minislauncher.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
        // One pixel past the viewport is NOT an overflow any more: the overhang is taken out of the
        // header top step, so the list has nothing to scroll and gets no room.
        assertEquals(0, homeListBottomPaddingPx(viewportHeightPx = 1400, contentHeightPx = 1401, requiredBottomPx = 300))
        // Past the tolerance the room is handed out in full, exactly as before.
        assertEquals(300, homeListBottomPaddingPx(viewportHeightPx = 1400, contentHeightPx = 1400 + 13, requiredBottomPx = 300))
        assertEquals(300, homeListBottomPaddingPx(viewportHeightPx = 1400, contentHeightPx = 1400 + 40, requiredBottomPx = 300))
        // Rows that still fit - even if they end under the overlay - get nothing: a list that fits
        // must not become scrollable (1.0.12: 1316 px of rows in a 1371 px viewport stayed put).
        assertEquals(0, homeListBottomPaddingPx(viewportHeightPx = 1400, contentHeightPx = 1400, requiredBottomPx = 300))
        assertEquals(0, homeListBottomPaddingPx(viewportHeightPx = 1400, contentHeightPx = 1101, requiredBottomPx = 300))
    }

    // --- "chut chut ne vlezayut": a few pixels of overhang are not a long list -------------------

    @Test
    fun `the owner's seven pixel overhang is a fit and gets no padding`() {
        // Measured on the phone: 12 rows = 1316 px, list viewport = 1309 px, overlay reserve 245 px.
        val viewport = 1309
        val content = 1316
        val reserve = 245
        val pad = homeListBottomPaddingPx(viewport, content, reserve)
        assertEquals(0, pad)
        // No reserve, so no scroll extent: 1316 + 0 - 1309 <= 0 after the trim below.
        assertTrue(content + pad - viewport <= HOME_LIST_FIT_TOLERANCE_PX)
        // The snap agrees: a list that fits comes back to its first row.
        assertTrue(HomeListSnap.listFitsOnScreen(contentHeightPx = content, viewportHeightPx = viewport))
        // And the trim that pays for the overhang: 7 px plus one pixel of slack.
        assertEquals(8, homeListFitTrimPx(viewportHeightPx = viewport, contentHeightPx = content))
    }

    @Test
    fun `a forty pixel overhang is still a long list with the full reserve`() {
        val viewport = 1309
        val content = 1349
        val reserve = 245
        assertEquals(reserve, homeListBottomPaddingPx(viewport, content, reserve))
        assertFalse(HomeListSnap.listFitsOnScreen(contentHeightPx = content, viewportHeightPx = viewport))
        // Nothing is trimmed: the header keeps its whole top step and the list scrolls as before.
        assertEquals(0, homeListFitTrimPx(viewportHeightPx = viewport, contentHeightPx = content))
    }

    @Test
    fun `the last row is never cut when the list fits within the tolerance`() {
        // Every overhang the tolerance allows: the trim covers it, the last row ends inside the
        // viewport, the reserve stays 0 and the snap treats the list as fitting.
        val viewport = 1309
        val reserve = 245
        for (overhang in 1..HOME_LIST_FIT_TOLERANCE_PX) {
            val content = viewport + overhang
            val trim = homeListFitTrimPx(viewportHeightPx = viewport, contentHeightPx = content)
            assertEquals("overhang=$overhang", overhang + 1, trim)
            val trimmedViewport = viewport + trim
            assertTrue("overhang=$overhang last row must end inside", content <= trimmedViewport)
            assertEquals("overhang=$overhang", 0, homeListBottomPaddingPx(trimmedViewport, content, reserve))
            // Scroll extent of a list that fits: content + padding - viewport must be <= 0.
            assertTrue("overhang=$overhang", content + 0 - trimmedViewport <= 0)
            assertTrue(
                "overhang=$overhang",
                HomeListSnap.listFitsOnScreen(contentHeightPx = content, viewportHeightPx = trimmedViewport),
            )
        }
        // The first overhang past the tolerance is left alone: no trim, full reserve, scroll.
        val longContent = viewport + HOME_LIST_FIT_TOLERANCE_PX + 1
        assertEquals(0, homeListFitTrimPx(viewportHeightPx = viewport, contentHeightPx = longContent))
        assertEquals(reserve, homeListBottomPaddingPx(viewport, longContent, reserve))
        assertFalse(HomeListSnap.listFitsOnScreen(contentHeightPx = longContent, viewportHeightPx = viewport))
    }

    @Test
    fun `the trim is measured against the untrimmed viewport and never flickers`() {
        // The screen feeds back the viewport it measured minus the trim it applied, so both inputs
        // are independent of the trim: the same answer on every pass, no flip between 0 and 8.
        val baseViewport = 1309
        val content = 1316
        var applied = 0
        val seen = mutableListOf<Int>()
        repeat(5) {
            applied = homeListFitTrimPx(
                viewportHeightPx = baseViewport,   // measured 1317 - applied 8 = 1309
                contentHeightPx = content,
            )
            seen += applied
        }
        assertEquals(listOf(8, 8, 8, 8, 8), seen)
        // A list that fits gets no trim at all, so the header never moves in the normal case.
        assertEquals(0, homeListFitTrimPx(viewportHeightPx = 1309, contentHeightPx = 1100))
        assertEquals(0, homeListFitTrimPx(viewportHeightPx = 1309, contentHeightPx = 1309))
        // An unmeasured list is left alone as well.
        assertEquals(0, homeListFitTrimPx(viewportHeightPx = 0, contentHeightPx = 1316))
        assertEquals(0, homeListFitTrimPx(viewportHeightPx = 1309, contentHeightPx = 0))
    }

    @Test
    fun `a tolerance of zero brings back the strict rule`() {
        // The screen passes 0 while the trim has not been applied (or cannot be), so a list that
        // would be cut by the overhang keeps its reserve and its scroll instead.
        assertEquals(300, homeListBottomPaddingPx(1400, 1401, 300, tolerancePx = 0))
        assertEquals(0, homeListBottomPaddingPx(1400, 1400, 300, tolerancePx = 0))
        assertEquals(0, homeListFitTrimPx(1400, 1401, tolerancePx = 0))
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
            (viewport - required - 1) to 0,       // one pixel short of the overlay top
            (viewport - required) to 0,           // rows end exactly at the top of the overlay
            (viewport - 1) to 0,                  // still fits, so no room and no scroll
            (viewport) to 0,                      // fits exactly
            (viewport + 1) to 0,                  // a pixel of overhang: trimmed, not padded
            (viewport + HOME_LIST_FIT_TOLERANCE_PX) to 0,        // the edge of the tolerance
            (viewport + HOME_LIST_FIT_TOLERANCE_PX + 1) to required, // past it: a long list
            (viewport + 500) to required,
            (viewport + 5000) to required,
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
        // flipped on every measuring pass for any content inside the band
        // (viewport - required, viewport]. A list whose rows fit inside the viewport now gets no
        // room at all, so the band is gone: feeding the inflated viewport back gives the same
        // answer on every pass.
        val viewport = 1400
        val required = 300
        val content = 1300               // fits in the viewport
        var pad = 0
        val seen = mutableListOf<Int>()
        repeat(4) {
            pad = homeListBottomPaddingPx(viewport + pad, content, required)
            seen += pad
        }
        assertEquals(listOf(0, 0, 0, 0), seen)

        // A list that overflows keeps the full room, and the inflated viewport cannot talk it out
        // of it: it overflows even more, so the answer stays the full room, never a half measure.
        repeat(4) {
            assertEquals(required, homeListBottomPaddingPx(viewport + pad, 3000, required))
        }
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

    @Test
    fun `the owner's twelve rows fit and therefore get no padding`() {
        // Measured on the phone with 1.0.12 (MinisSnap log, density 408 dpi = 2.55):
        //   content=1316 viewport=1371 overlay=235 (nav bar inset 143 + the overlay's own
        //   2 x 18 dp = 92 px, no media card, no chips row, no bottom bar on screen)
        // gap = HOME_LIST_BOTTOM_GAP_DP = 4 dp = 10 px  ->  reserve = 245 px.
        val viewport = 1371
        val content = 1316
        val overlayPx = 235
        val gapPx = 10
        val reserve = homeListBottomReservePx(overlayPx, gapPx, fallbackPx = 653)

        assertEquals(overlayPx + gapPx, reserve)
        // 1.0.11 handed out the whole 245 px: 1316 + 245 - 1371 = 190 px of scroll extent, and the
        // snap parked the list at index=1 offset=82 - Gmail whole under the widget, Phone hidden.
        assertEquals(190, content + reserve - viewport)
        // 1.0.12: the rows fit, so no room, no scroll extent, the first row stays at the top.
        val pad = homeListBottomPaddingPx(viewport, content, reserve)
        assertEquals(0, pad)
        assertEquals(0, (content + pad - viewport).coerceAtLeast(0))
        // The same list once it grows past the viewport keeps the full measured room.
        assertEquals(reserve, homeListBottomPaddingPx(viewport, content + 500, reserve))
    }

    @Test
    fun `the measured overlay wins over a bigger starting guess`() {
        // The starting guess sums up every bottom element (media card, chips row, bottom bar)
        // whether or not it is on screen; the measured node is the truth. On the owner's phone
        // the overlay measures 235 px while the guess says 653 px.
        val gapPx = 10
        assertEquals(245, homeListBottomReservePx(235, gapPx, 653))
        // Before the first measurement the guess is all there is.
        assertEquals(653, homeListBottomReservePx(0, gapPx, 653))
    }
}
