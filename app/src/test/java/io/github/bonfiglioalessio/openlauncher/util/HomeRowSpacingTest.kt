package io.github.bonfiglioalessio.openlauncher.util

import org.junit.Assert.assertEquals
import org.junit.Test

class HomeRowSpacingTest {

    @Test
    fun `zero spacing keeps the built-in 10 dp row padding`() {
        assertEquals(0, DEFAULT_HOME_ROW_SPACING_DP)
        assertEquals(10f, homeRowVerticalPaddingDp(0), 0.001f)
        assertEquals(10f, BASE_HOME_ROW_VERTICAL_PADDING_DP, 0.001f)
        assertEquals(10f, homeTextRowVerticalPaddingDp(0), 0.001f)
    }

    @Test
    fun `positive spacing loosens the list by half the step on each side`() {
        assertEquals(11f, homeRowVerticalPaddingDp(2), 0.001f)
        assertEquals(12f, homeRowVerticalPaddingDp(4), 0.001f)
        assertEquals(26f, homeRowVerticalPaddingDp(32), 0.001f)
        assertEquals(26f, homeTextRowVerticalPaddingDp(32), 0.001f)
    }

    @Test
    fun `negative spacing tightens the icon rows down to a 2 dp floor`() {
        assertEquals(9f, homeRowVerticalPaddingDp(-2), 0.001f)
        assertEquals(6f, homeRowVerticalPaddingDp(-8), 0.001f)
        assertEquals(4f, homeRowVerticalPaddingDp(-12), 0.001f)
        // From -16 dp on the padding rests at its 2 dp floor: icons never touch.
        assertEquals(2f, homeRowVerticalPaddingDp(-16), 0.001f)
        assertEquals(2f, homeRowVerticalPaddingDp(-28), 0.001f)
        assertEquals(2f, homeRowVerticalPaddingDp(-9999), 0.001f)
        assertEquals(2f, MIN_HOME_ROW_VERTICAL_PADDING_DP, 0.001f)
        // Even a value far past the range cannot produce a negative padding.
        assertEquals(true, homeRowVerticalPaddingDp(Int.MIN_VALUE) >= 0f)
    }

    @Test
    fun `negative spacing collapses the text-only row padding to zero`() {
        assertEquals(9f, homeTextRowVerticalPaddingDp(-2), 0.001f)
        assertEquals(6f, homeTextRowVerticalPaddingDp(-8), 0.001f)
        assertEquals(4f, homeTextRowVerticalPaddingDp(-12), 0.001f)
        assertEquals(2f, homeTextRowVerticalPaddingDp(-16), 0.001f)
        assertEquals(0f, homeTextRowVerticalPaddingDp(-20), 0.001f)
        assertEquals(0f, homeTextRowVerticalPaddingDp(-28), 0.001f)
        assertEquals(0f, homeTextRowVerticalPaddingDp(-9999), 0.001f)
        // The text-only branch is never wider than the icon branch at the same value.
        assertEquals(
            true,
            homeTextRowVerticalPaddingDp(-28) < homeRowVerticalPaddingDp(-28),
        )
    }

    @Test
    fun `out of range values are clamped`() {
        assertEquals(MIN_HOME_ROW_SPACING_DP, clampHomeRowSpacingDp(-9999))
        assertEquals(MAX_HOME_ROW_SPACING_DP, clampHomeRowSpacingDp(9999))
        assertEquals(0, clampHomeRowSpacingDp(0))
        assertEquals(26f, homeRowVerticalPaddingDp(9999), 0.001f)
    }

    @Test
    fun `text-only row minimum height follows the spacing down to a 20 dp floor`() {
        // 0 dp keeps the historical 48 dp minimum of the icon-less row.
        assertEquals(48f, homeTextRowMinHeightDp(0), 0.001f)
        assertEquals(48f, BASE_HOME_TEXT_ROW_MIN_HEIGHT_DP, 0.001f)
        // Negative spacing lowers the floor step by step, with no 44 dp tap-target floor.
        assertEquals(46f, homeTextRowMinHeightDp(-2), 0.001f)
        assertEquals(44f, homeTextRowMinHeightDp(-4), 0.001f)
        assertEquals(36f, homeTextRowMinHeightDp(-12), 0.001f)
        assertEquals(28f, homeTextRowMinHeightDp(-20), 0.001f)
        // -28 dp is the bottom of the slider: 48 - 28 = 20 dp, the floor.
        assertEquals(20f, homeTextRowMinHeightDp(-28), 0.001f)
        assertEquals(20f, homeTextRowMinHeightDp(-9999), 0.001f)
        assertEquals(20f, MIN_HOME_TEXT_ROW_MIN_HEIGHT_DP, 0.001f)
        // Positive spacing raises it, matching the padding growth of the icon rows.
        assertEquals(50f, homeTextRowMinHeightDp(2), 0.001f)
        assertEquals(80f, homeTextRowMinHeightDp(32), 0.001f)
        assertEquals(80f, homeTextRowMinHeightDp(9999), 0.001f)
        // -28 dp is strictly shorter than the default, so the slider has a visible effect.
        assertEquals(true, homeTextRowMinHeightDp(-28) < homeTextRowMinHeightDp(0))
        assertEquals(true, homeTextRowMinHeightDp(-28) < homeTextRowMinHeightDp(-8))
    }

    @Test
    fun `the range spans the documented -28 to 32 dp in 2 dp steps`() {
        assertEquals(-28, MIN_HOME_ROW_SPACING_DP)
        assertEquals(32, MAX_HOME_ROW_SPACING_DP)
        assertEquals(2, HOME_ROW_SPACING_STEP_DP)
        assertEquals(0, DEFAULT_HOME_ROW_SPACING_DP % HOME_ROW_SPACING_STEP_DP)
        assertEquals(0, (MAX_HOME_ROW_SPACING_DP - MIN_HOME_ROW_SPACING_DP) % HOME_ROW_SPACING_STEP_DP)
        // The bottom of the slider lands exactly on the text-row floor.
        assertEquals(20f, homeTextRowMinHeightDp(MIN_HOME_ROW_SPACING_DP), 0.001f)
    }
}
