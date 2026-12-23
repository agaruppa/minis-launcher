package io.github.bonfiglioalessio.openlauncher.util

import org.junit.Assert.assertEquals
import org.junit.Test

class HomeRowSpacingTest {

    @Test
    fun `zero spacing keeps the built-in 10 dp row padding`() {
        assertEquals(0, DEFAULT_HOME_ROW_SPACING_DP)
        assertEquals(10f, homeRowVerticalPaddingDp(0), 0.001f)
        assertEquals(10f, BASE_HOME_ROW_VERTICAL_PADDING_DP, 0.001f)
    }

    @Test
    fun `positive spacing loosens the list by half the step on each side`() {
        assertEquals(11f, homeRowVerticalPaddingDp(2), 0.001f)
        assertEquals(12f, homeRowVerticalPaddingDp(4), 0.001f)
        assertEquals(26f, homeRowVerticalPaddingDp(32), 0.001f)
    }

    @Test
    fun `negative spacing tightens the list and never goes below zero`() {
        assertEquals(9f, homeRowVerticalPaddingDp(-2), 0.001f)
        assertEquals(6f, homeRowVerticalPaddingDp(-8), 0.001f)
        assertEquals(6f, homeRowVerticalPaddingDp(-9999), 0.001f)
        // Even a value far past the range cannot produce a negative padding.
        assertEquals(true, homeRowVerticalPaddingDp(Int.MIN_VALUE) >= 0f)
    }

    @Test
    fun `out of range values are clamped`() {
        assertEquals(MIN_HOME_ROW_SPACING_DP, clampHomeRowSpacingDp(-9999))
        assertEquals(MAX_HOME_ROW_SPACING_DP, clampHomeRowSpacingDp(9999))
        assertEquals(0, clampHomeRowSpacingDp(0))
        assertEquals(26f, homeRowVerticalPaddingDp(9999), 0.001f)
    }

    @Test
    fun `the range spans the documented -8 to 32 dp in 2 dp steps`() {
        assertEquals(-8, MIN_HOME_ROW_SPACING_DP)
        assertEquals(32, MAX_HOME_ROW_SPACING_DP)
        assertEquals(2, HOME_ROW_SPACING_STEP_DP)
        assertEquals(0, DEFAULT_HOME_ROW_SPACING_DP % HOME_ROW_SPACING_STEP_DP)
        assertEquals(0, (MAX_HOME_ROW_SPACING_DP - MIN_HOME_ROW_SPACING_DP) % HOME_ROW_SPACING_STEP_DP)
    }
}
