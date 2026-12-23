package io.github.agaruppa.minislauncher.util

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
    fun `the list keeps a floor gap under the widget whatever the spacing is`() {
        assertEquals(WIDGET_LIST_MIN_GAP_DP, WIDGET_LIST_MIN_GAP_DP)
        // Default spacing keeps its built-in 14 dp gap, the floor never shortens it.
        assertEquals(14, widgetListGapDp(0))
        // A positive setting grows the gap as before.
        assertEquals(134, widgetListGapDp(120))
        // A negative setting closes the widget box, but the list keeps the floor.
        assertEquals(WIDGET_LIST_MIN_GAP_DP, widgetListGapDp(-14))
        assertEquals(WIDGET_LIST_MIN_GAP_DP, widgetListGapDp(-120))
        assertEquals(WIDGET_LIST_MIN_GAP_DP, widgetListGapDp(-9999))
        // The floor is smaller than the built-in gap, so the default look is untouched.
        assertEquals(true, WIDGET_LIST_MIN_GAP_DP < BASE_WIDGET_SPACING_DP)
    }

    @Test
    fun `out of range values are clamped`() {
        assertEquals(MIN_WIDGET_SPACING_DP, clampWidgetSpacingDp(-9999))
        assertEquals(MAX_WIDGET_SPACING_DP, clampWidgetSpacingDp(9999))
        assertEquals(134, widgetSpacingDp(9999))
        assertEquals(0, widgetBoxShrinkDp(9999, 9999))
    }

    @Test
    fun `zero horizontal shift keeps the widget where it is today`() {
        assertEquals(0, DEFAULT_WIDGET_OFFSET_X_DP)
        assertEquals(0, clampWidgetOffsetXDp(0))
        assertEquals(0, widgetBoxOffsetXDp(0, 24, 24))
    }

    @Test
    fun `negative horizontal shift moves the box left to line up with the text`() {
        assertEquals(-8, widgetBoxOffsetXDp(-8, 24, 24))
        assertEquals(-24, widgetBoxOffsetXDp(-24, 24, 24))
        assertEquals(6, widgetBoxOffsetXDp(6, 24, 24))
    }

    @Test
    fun `horizontal shift never pushes the box out of the list padding`() {
        // 24 dp is the list padding: past that the box would be clipped at the screen edge.
        assertEquals(-24, widgetBoxOffsetXDp(-32, 24, 24))
        assertEquals(24, widgetBoxOffsetXDp(32, 24, 24))
        // No room at all: the setting is a no-op instead of clipping the widget.
        assertEquals(0, widgetBoxOffsetXDp(-16, 0, 0))
        // Left hand / alphabet layout has a wider inset on one side only.
        assertEquals(-16, widgetBoxOffsetXDp(-16, 40, 24))
        assertEquals(16, widgetBoxOffsetXDp(16, 40, 24))
        assertEquals(24, widgetBoxOffsetXDp(32, 40, 24))
    }

    @Test
    fun `out of range horizontal shift is clamped twice`() {
        assertEquals(MIN_WIDGET_OFFSET_X_DP, clampWidgetOffsetXDp(-9999))
        assertEquals(MAX_WIDGET_OFFSET_X_DP, clampWidgetOffsetXDp(9999))
        assertEquals(MIN_WIDGET_OFFSET_X_DP, widgetBoxOffsetXDp(-9999, 200, 200))
        assertEquals(MAX_WIDGET_OFFSET_X_DP, widgetBoxOffsetXDp(9999, 200, 200))
    }
}
