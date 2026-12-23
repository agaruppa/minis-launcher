package io.github.bonfiglioalessio.openlauncher.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class QuickChipsPositionTest {

    @Test
    fun `default position keeps the row in the bottom overlay`() {
        assertEquals("bottom", QuickChipsPosition.BOTTOM.id)
        assertEquals(QuickChipsPosition.BOTTOM, QuickChipsPosition.fromId(null))
        assertEquals(QuickChipsPosition.BOTTOM, QuickChipsPosition.fromId(""))
        assertEquals(QuickChipsPosition.BOTTOM, QuickChipsPosition.fromId("nonsense"))
    }

    @Test
    fun `every stored id maps back to its position`() {
        assertEquals("under_weather", QuickChipsPosition.UNDER_WEATHER.id)
        assertEquals("under_widget", QuickChipsPosition.UNDER_WIDGET.id)
        for (position in QuickChipsPosition.entries) {
            assertEquals(position, QuickChipsPosition.fromId(position.id))
        }
        assertEquals(3, QuickChipsPosition.entries.size)
    }

    @Test
    fun `shift range is -96 to 96 dp with a 4 dp step and a 0 default`() {
        assertEquals(-96, MIN_QUICK_CHIPS_OFFSET_X_DP)
        assertEquals(96, MAX_QUICK_CHIPS_OFFSET_X_DP)
        assertEquals(0, DEFAULT_QUICK_CHIPS_OFFSET_X_DP)
        assertEquals(4, QUICK_CHIPS_OFFSET_X_STEP_DP)
        assertEquals(
            0,
            (MAX_QUICK_CHIPS_OFFSET_X_DP - MIN_QUICK_CHIPS_OFFSET_X_DP) % QUICK_CHIPS_OFFSET_X_STEP_DP,
        )
        assertEquals(0, DEFAULT_QUICK_CHIPS_OFFSET_X_DP % QUICK_CHIPS_OFFSET_X_STEP_DP)
    }

    @Test
    fun `stored values are clamped to the range`() {
        assertEquals(MIN_QUICK_CHIPS_OFFSET_X_DP, clampQuickChipsOffsetXDp(-9999))
        assertEquals(MAX_QUICK_CHIPS_OFFSET_X_DP, clampQuickChipsOffsetXDp(9999))
        assertEquals(0, clampQuickChipsOffsetXDp(0))
        assertEquals(48, clampQuickChipsOffsetXDp(48))
        assertEquals(-48, clampQuickChipsOffsetXDp(-48))
    }

    @Test
    fun `shift is kept as is on a normal phone screen`() {
        // 360 dp wide: 96 dp of shift still leaves 264 dp of the row on screen.
        for (value in listOf(-96, -48, -4, 0, 4, 48, 96)) {
            assertEquals(value, quickChipsOffsetXDp(value, 360))
        }
    }

    @Test
    fun `shift never pushes the row further than the screen allows`() {
        // A very narrow window leaves less room than the 96 dp range.
        val room = 160 - MIN_QUICK_CHIPS_VISIBLE_WIDTH_DP
        assertEquals(room, quickChipsOffsetXDp(96, 160))
        assertEquals(-room, quickChipsOffsetXDp(-96, 160))
        // Degenerate width: no room at all, the row stays put.
        assertEquals(0, quickChipsOffsetXDp(96, 40))
        assertEquals(0, quickChipsOffsetXDp(-96, 40))
        assertEquals(0, quickChipsOffsetXDp(64, 0))
    }

    @Test
    fun `the row always keeps the minimum visible width`() {
        val widths = listOf(40, 120, 200, 280, 320, 360, 411, 480, 800, 1280)
        val values = listOf(-9999, -96, -48, -4, 0, 4, 48, 96, 9999)
        for (width in widths) {
            for (value in values) {
                val shift = quickChipsOffsetXDp(value, width)
                assertTrue(
                    "shift $shift out of range for width=$width value=$value",
                    shift in MIN_QUICK_CHIPS_OFFSET_X_DP..MAX_QUICK_CHIPS_OFFSET_X_DP,
                )
                assertTrue(
                    "row leaves the screen for width=$width value=$value",
                    width - kotlin.math.abs(shift) >= MIN_QUICK_CHIPS_VISIBLE_WIDTH_DP ||
                        shift == 0,
                )
            }
        }
    }
}
