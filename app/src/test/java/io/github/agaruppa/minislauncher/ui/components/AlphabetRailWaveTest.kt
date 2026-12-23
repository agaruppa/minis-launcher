package io.github.agaruppa.minislauncher.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The resting arc, the finger wave and the release snap of the alphabet rail. */
class AlphabetRailWaveTest {

    @Test
    fun `the resting arc is flat at both ends and deepest in the middle`() {
        assertEquals(0f, computeArcOffsetX(0, 27, 16f), 0.0001f)
        assertEquals(0f, computeArcOffsetX(26, 27, 16f), 0.0001f)
        assertEquals(16f, computeArcOffsetX(13, 27, 16f), 0.0001f)
        // Odd counts: the deepest letter sits one step off the middle, still close to the depth.
        assertTrue(computeArcOffsetX(13, 26, 16f) > 15.9f)
    }

    @Test
    fun `the arc is symmetric and never leaves the depth`() {
        for (index in 0 until 27) {
            val mirror = computeArcOffsetX(26 - index, 27, 16f)
            assertEquals(computeArcOffsetX(index, 27, 16f), mirror, 0.0001f)
            assertTrue(computeArcOffsetX(index, 27, 16f) in 0f..16f + 0.0001f)
        }
    }

    @Test
    fun `a single letter or a zero depth has no arc`() {
        assertEquals(0f, computeArcOffsetX(0, 1, 16f), 0.0001f)
        assertEquals(0f, computeArcOffsetX(5, 27, 0f), 0.0001f)
        assertEquals(0f, computeArcOffsetX(-1, 27, 16f), 0.0001f)
        assertEquals(0f, computeArcOffsetX(27, 27, 16f), 0.0001f)
    }

    @Test
    fun `the letter under the finger stays put and its neighbours slide away`() {
        val radius = 320f
        val maxSpread = 45f
        assertEquals(0f, computeWaveSpreadY(400f, 400f, radius, maxSpread), 0.0001f)

        val below = computeWaveSpreadY(500f, 400f, radius, maxSpread)
        val above = computeWaveSpreadY(300f, 400f, radius, maxSpread)
        assertTrue(below > 0f)
        assertTrue(above < 0f)
        assertEquals(below, -above, 0.0001f)
    }

    @Test
    fun `the wave fades out to nothing at its radius`() {
        val radius = 320f
        assertEquals(0f, computeWaveSpreadY(400f + radius, 400f, radius, 45f), 0.0001f)
        assertEquals(0f, computeWaveSpreadY(400f - radius, 400f, radius, 45f), 0.0001f)
        assertEquals(0f, computeWaveSpreadY(900f, 400f, radius, 45f), 0.0001f)
        assertEquals(0f, computeWaveSpreadY(400f + radius, 400f, 0f, 45f), 0.0001f)
        assertEquals(0f, computeWaveSpreadY(Float.NaN, 400f, radius, 45f), 0.0001f)
        assertEquals(0f, computeWaveSpreadY(500f, Float.NaN, radius, 45f), 0.0001f)
    }

    @Test
    fun `neighbours of the finger never overtake each other`() {
        val slot = 24f
        val radius = slot * RAIL_SPREAD_RADIUS_SLOTS
        val maxSpread = slot * RAIL_SPREAD_MAX_SLOTS
        val railTop = 100f
        val count = 27
        val focusY = railTop + (10 + 0.5f) * slot
        var previous = Float.NEGATIVE_INFINITY
        for (index in 0 until count) {
            val center = railTop + (index + 0.5f) * slot
            val shifted = center + computeWaveSpreadY(center, focusY, radius, maxSpread)
            assertTrue("letter $index overtook its neighbour", shifted > previous)
            previous = shifted
        }
    }

    @Test
    fun `the release snap picks the nearest letter`() {
        val railTop = 200f
        val railHeight = 27 * 24f
        val count = 27
        val slot = railHeight / count

        for (index in 0 until count) {
            val center = railSlotCenterY(index, railTop, railHeight, count)
            assertEquals(index, nearestRailIndex(center, railTop, railHeight, count))
            // A finger one pixel off the centre still snaps to the same letter.
            assertEquals(index, nearestRailIndex(center + 1f, railTop, railHeight, count))
            assertEquals(index, nearestRailIndex(center - 1f, railTop, railHeight, count))
        }
        // Above the first letter and below the last one the snap stays inside the alphabet.
        assertEquals(0, nearestRailIndex(railTop - 500f, railTop, railHeight, count))
        assertEquals(count - 1, nearestRailIndex(railTop + railHeight + 500f, railTop, railHeight, count))
        // The midpoint between two letters belongs to exactly one of them.
        val boundary = railTop + slot
        assertEquals(1, nearestRailIndex(boundary, railTop, railHeight, count))
        assertEquals(0, nearestRailIndex(boundary - 0.5f, railTop, railHeight, count))
    }

    @Test
    fun `the snap has nothing to pick from without a rail`() {
        assertEquals(-1, nearestRailIndex(100f, 0f, 0f, 27))
        assertEquals(-1, nearestRailIndex(100f, 0f, 100f, 0))
        assertEquals(-1, nearestRailIndex(Float.NaN, 0f, 100f, 27))
        assertTrue(railSlotCenterY(3, 0f, 0f, 27).isNaN())
    }

    @Test
    fun `the snapped slot centre is the centre of that letter`() {
        val railTop = 60f
        val railHeight = 270f
        assertEquals(65f, railSlotCenterY(0, railTop, railHeight, 27), 0.0001f)
        assertEquals(60f + 14.5f * 10f, railSlotCenterY(14, railTop, railHeight, 27), 0.0001f)
        assertEquals(60f + 26.5f * 10f, railSlotCenterY(99, railTop, railHeight, 27), 0.0001f)
    }
}
