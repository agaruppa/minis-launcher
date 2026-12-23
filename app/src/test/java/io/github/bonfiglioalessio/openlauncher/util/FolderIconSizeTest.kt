package io.github.bonfiglioalessio.openlauncher.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FolderIconSizeTest {

    private val spacings = (-28..32).toList()

    @Test
    fun `zero spacing keeps the built-in 38 dp folder box`() {
        assertEquals(38f, FOLDER_ICON_BOX_DP, 0.001f)
        assertEquals(38f, folderIconBoxDp(0), 0.001f)
        assertEquals(1f, folderIconScale(0), 0.001f)
        assertEquals(14f, folderIconCornerDp(0), 0.001f)
        assertEquals(14f, folderIconCellDp(0), 0.001f)
        assertEquals(2f, folderIconGapDp(0), 0.001f)
        assertEquals(14f, FOLDER_ICON_CORNER_DP, 0.001f)
        assertEquals(14f, FOLDER_ICON_GRID_CELL_DP, 0.001f)
        assertEquals(2f, FOLDER_ICON_GRID_GAP_DP, 0.001f)
    }

    @Test
    fun `positive spacing never changes the folder box`() {
        assertEquals(38f, folderIconBoxDp(2), 0.001f)
        assertEquals(38f, folderIconBoxDp(16), 0.001f)
        assertEquals(38f, folderIconBoxDp(32), 0.001f)
        assertEquals(38f, folderIconBoxDp(9999), 0.001f)
        assertEquals(1f, folderIconScale(32), 0.001f)
    }

    @Test
    fun `negative spacing shrinks the box by 1 dp per 2 dp of spacing`() {
        assertEquals(37f, folderIconBoxDp(-2), 0.001f)
        assertEquals(36f, folderIconBoxDp(-4), 0.001f)
        assertEquals(34f, folderIconBoxDp(-8), 0.001f)
        assertEquals(30f, folderIconBoxDp(-16), 0.001f)
        assertEquals(26f, folderIconBoxDp(-24), 0.001f)
        assertEquals(24f, folderIconBoxDp(-28), 0.001f)
    }

    @Test
    fun `the box rests at the 24 dp floor at the bottom of the slider and beyond`() {
        assertEquals(24f, FOLDER_ICON_MIN_BOX_DP, 0.001f)
        assertEquals(24f, folderIconBoxDp(MIN_HOME_ROW_SPACING_DP), 0.001f)
        assertEquals(24f, folderIconBoxDp(-9999), 0.001f)
        assertEquals(24f, folderIconBoxDp(Int.MIN_VALUE), 0.001f)
    }

    @Test
    fun `the box stays inside its bounds and never grows when the rows tighten`() {
        var previous = folderIconBoxDp(MAX_HOME_ROW_SPACING_DP)
        for (spacing in spacings.reversed()) {
            val box = folderIconBoxDp(spacing)
            assertTrue("box $box out of range at $spacing", box in FOLDER_ICON_MIN_BOX_DP..FOLDER_ICON_BOX_DP)
            assertTrue("box grew while tightening at $spacing", box <= previous + 0.0001f)
            previous = box
        }
        // Clamping keeps out-of-range values identical to the range ends.
        assertEquals(folderIconBoxDp(MIN_HOME_ROW_SPACING_DP), folderIconBoxDp(-9999), 0.001f)
        assertEquals(folderIconBoxDp(MAX_HOME_ROW_SPACING_DP), folderIconBoxDp(9999), 0.001f)
    }

    @Test
    fun `scale follows the box and stays inside zero to one`() {
        for (spacing in spacings) {
            val scale = folderIconScale(spacing)
            assertEquals(folderIconBoxDp(spacing) / 38f, scale, 0.001f)
            assertTrue("scale $scale out of range at $spacing", scale > 0f && scale <= 1f)
        }
        assertEquals(1f, folderIconScale(0), 0.001f)
        assertEquals(24f / 38f, folderIconScale(-28), 0.001f)
    }

    @Test
    fun `the 2x2 grid stays proportional and always fits inside the box`() {
        for (spacing in spacings) {
            val box = folderIconBoxDp(spacing)
            val cell = folderIconCellDp(spacing)
            val gap = folderIconGapDp(spacing)
            val corner = folderIconCornerDp(spacing)
            // Proportional: every inner size keeps the ratio it has at 38 dp.
            assertEquals(14f / 38f, cell / box, 0.001f)
            assertEquals(2f / 38f, gap / box, 0.001f)
            assertEquals(14f / 38f, corner / box, 0.001f)
            // Two cells and their gap fit in the box with the border and inner padding left over.
            val grid = cell * 2 + gap
            assertTrue("grid $grid does not fit in $box at $spacing", grid <= box - 2f)
            // A cell is still big enough to be recognisable as an app icon.
            assertTrue("cell $cell too small at $spacing", cell >= 8f)
            // The rounded corner never eats the whole side.
            assertTrue("corner $corner too round at $spacing", corner <= box / 2f)
        }
    }

    @Test
    fun `a dense folder row keeps a positive gap to its neighbours and never clips the box`() {
        for (spacing in spacings) {
            val box = folderIconBoxDp(spacing)
            val padding = homeRowVerticalPaddingDp(spacing)
            // The row is the box plus its padding, so the box is never clipped.
            val rowHeight = maxOf(box, 24f) + padding * 2
            assertTrue("box $box clipped by row $rowHeight at $spacing", rowHeight >= box)
            // Two stacked rows always leave the padding between their boxes (4 dp at the floor).
            assertTrue("no gap between rows at $spacing", padding * 2f >= 4f)
        }
        // At the bottom of the slider the box matches the text line, so rows shrink together.
        assertTrue(folderIconBoxDp(-28) <= 24f + 0.001f)
        // The shrink only happens on the icon side: padding and text-row floor stay as they were.
        assertEquals(2f, homeRowVerticalPaddingDp(-28), 0.001f)
        assertEquals(20f, homeTextRowMinHeightDp(-28), 0.001f)
    }
}
