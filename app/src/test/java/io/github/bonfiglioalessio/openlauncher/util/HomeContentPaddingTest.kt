package io.github.bonfiglioalessio.openlauncher.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeContentPaddingTest {

    @Test
    fun `defaults keep the current 24 dp on both sides`() {
        assertEquals(24, DEFAULT_HOME_CONTENT_PADDING_START_DP)
        assertEquals(24, DEFAULT_HOME_CONTENT_PADDING_END_DP)
        assertEquals(HomeContentPadding(24, 24), homeContentPadding(24, 24, 400))
    }

    @Test
    fun `range is 0 to 96 dp with a 4 dp step`() {
        assertEquals(0, MIN_HOME_CONTENT_PADDING_DP)
        assertEquals(96, MAX_HOME_CONTENT_PADDING_DP)
        assertEquals(4, HOME_CONTENT_PADDING_STEP_DP)
        assertEquals(0, DEFAULT_HOME_CONTENT_PADDING_START_DP % HOME_CONTENT_PADDING_STEP_DP)
        assertEquals(0, DEFAULT_HOME_CONTENT_PADDING_END_DP % HOME_CONTENT_PADDING_STEP_DP)
        assertEquals(
            0,
            (MAX_HOME_CONTENT_PADDING_DP - MIN_HOME_CONTENT_PADDING_DP) % HOME_CONTENT_PADDING_STEP_DP,
        )
    }

    @Test
    fun `stored values are clamped to the range`() {
        assertEquals(MIN_HOME_CONTENT_PADDING_DP, clampHomeContentPaddingDp(-9999))
        assertEquals(MAX_HOME_CONTENT_PADDING_DP, clampHomeContentPaddingDp(9999))
        assertEquals(48, clampHomeContentPaddingDp(48))
    }

    @Test
    fun `left padding can be pushed to the Niagara look on a phone screen`() {
        // 48 dp on the left like Niagara, 24 dp on the right: a 360 dp phone still has room.
        val pad = homeContentPadding(startDp = 48, endDp = 24, screenWidthDp = 360)
        assertEquals(48, pad.startDp)
        assertEquals(24, pad.endDp)
        assertTrue(pad.startDp + pad.endDp <= 360 - MIN_HOME_CONTENT_WIDTH_DP)
    }

    @Test
    fun `content never leaves the right edge whatever the owner sets`() {
        val widths = listOf(200, 280, 320, 360, 411, 480, 600, 800, 1280)
        val values = listOf(-9999, -4, 0, 24, 40, 64, 96, 9999)
        for (width in widths) {
            for (start in values) {
                for (end in values) {
                    val pad = homeContentPadding(start, end, width)
                    assertTrue("start must be >= 0", pad.startDp >= 0)
                    assertTrue("end must be >= 0 for start=$start end=$end width=$width", pad.endDp >= 0)
                    assertTrue(
                        "content must keep $MIN_HOME_CONTENT_WIDTH_DP dp for start=$start end=$end width=$width",
                        pad.startDp + pad.endDp <= (width - MIN_HOME_CONTENT_WIDTH_DP).coerceAtLeast(0),
                    )
                }
            }
        }
    }

    @Test
    fun `a narrow screen squeezes the pair instead of pushing the list off screen`() {
        val pad = homeContentPadding(startDp = 96, endDp = 96, screenWidthDp = 200)
        assertEquals(80, pad.startDp)
        assertEquals(0, pad.endDp)
    }

    @Test
    fun `alphabet rail keeps its 16 dp bump on the side it sits on`() {
        val left = homeContentPadding(
            startDp = 24,
            endDp = 24,
            screenWidthDp = 360,
            extraStartDp = HOME_ALPHABET_RAIL_PADDING_EXTRA_DP,
        )
        assertEquals(40, left.startDp)
        assertEquals(24, left.endDp)
        val right = homeContentPadding(
            startDp = 24,
            endDp = 24,
            screenWidthDp = 360,
            extraEndDp = HOME_ALPHABET_RAIL_PADDING_EXTRA_DP,
        )
        assertEquals(24, right.startDp)
        assertEquals(40, right.endDp)
    }

    @Test
    fun `rail bump is clamped too`() {
        val pad = homeContentPadding(
            startDp = 96,
            endDp = 96,
            screenWidthDp = 220,
            extraStartDp = HOME_ALPHABET_RAIL_PADDING_EXTRA_DP,
        )
        assertTrue(pad.startDp + pad.endDp <= 220 - MIN_HOME_CONTENT_WIDTH_DP)
        assertTrue(pad.endDp >= 0)
    }

    @Test
    fun `a degenerate width cannot produce a negative padding`() {
        val pad = homeContentPadding(48, 48, 0)
        assertEquals(HomeContentPadding(0, 0), pad)
        val tiny = homeContentPadding(48, 48, -50)
        assertEquals(HomeContentPadding(0, 0), tiny)
    }

    @Test
    fun `widget slack follows the resolved padding`() {
        // The widget box is limited to the list padding on each side, so a bigger left padding
        // also gives the widget more room to slide right, and the right slack stays non-negative.
        val pad = homeContentPadding(startDp = 48, endDp = 16, screenWidthDp = 360)
        assertEquals(16, widgetBoxOffsetXDp(32, slackStartDp = pad.startDp, slackEndDp = pad.endDp))
        assertEquals(-32, widgetBoxOffsetXDp(-32, slackStartDp = pad.startDp, slackEndDp = pad.endDp))
        val tight = homeContentPadding(startDp = 96, endDp = 96, screenWidthDp = 200)
        assertEquals(0, widgetBoxOffsetXDp(32, slackStartDp = tight.startDp, slackEndDp = tight.endDp))
    }
}
