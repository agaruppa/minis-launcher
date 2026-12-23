package io.github.bonfiglioalessio.openlauncher.util

import org.junit.Assert.assertEquals
import org.junit.Test

class WidgetSpacingTest {

    @Test
    fun `default spacing keeps the built-in 14 dp gap`() {
        assertEquals(14, widgetSpacingDp(0))
        assertEquals(0, widgetBoxShrinkDp(0, 0))
    }

    @Test
    fun `positive spacing grows the gap and never shrinks the box`() {
        assertEquals(134, widgetSpacingDp(120))
        assertEquals(0, widgetBoxShrinkDp(120, 120))
    }

    @Test
    fun `negative spacing closes the gap but never goes below zero`() {
        assertEquals(0, widgetSpacingDp(-14))
        assertEquals(0, widgetSpacingDp(-120))
        assertEquals(-120, widgetBoxShrinkDp(-120, 0))
        assertEquals(-240, widgetBoxShrinkDp(-120, -120))
    }

    @Test
    fun `out of range values are clamped`() {
        assertEquals(MIN_WIDGET_SPACING_DP, clampWidgetSpacingDp(-9999))
        assertEquals(MAX_WIDGET_SPACING_DP, clampWidgetSpacingDp(9999))
        assertEquals(134, widgetSpacingDp(9999))
        assertEquals(0, widgetBoxShrinkDp(9999, 9999))
    }
}
