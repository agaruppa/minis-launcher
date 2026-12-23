package io.github.agaruppa.minislauncher.ui.home

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeRowMagnifierTest {

    @Test
    fun `row under the finger reaches the peak scale`() {
        val scale = computeHomeRowMagnifyScale(
            rowCenterY = 400f,
            fingerY = 400f,
            radiusPx = 200f,
            maxScale = 1.09f,
        )
        assertEquals(1.09f, scale, 0.0001f)
    }

    @Test
    fun `rows outside the radius keep their normal size`() {
        assertEquals(
            1f,
            computeHomeRowMagnifyScale(500f, 400f, radiusPx = 100f, maxScale = 1.09f),
            0.0001f,
        )
        assertEquals(
            1f,
            computeHomeRowMagnifyScale(-900f, 400f, radiusPx = 100f, maxScale = 1.09f),
            0.0001f,
        )
        assertEquals(
            1f,
            computeHomeRowMagnifyScale(400f, 400f, radiusPx = 100f, maxScale = 1f),
            0.0001f,
        )
        assertEquals(
            1f,
            computeHomeRowMagnifyScale(400f, 400f, radiusPx = 0f, maxScale = 1.09f),
            0.0001f,
        )
    }

    @Test
    fun `scale follows a raised cosine half way out`() {
        // Half the radius: factor = 0.5 -> 1 + 0.09 * 0.5
        val mid = computeHomeRowMagnifyScale(400f, 300f, radiusPx = 200f, maxScale = 1.09f)
        assertEquals(1.045f, mid, 0.0001f)
        // A quarter of the radius: factor = 0.5 * (1 + cos(pi / 4)) = 0.853553
        val near = computeHomeRowMagnifyScale(350f, 300f, radiusPx = 200f, maxScale = 1.09f)
        assertEquals(1f + 0.09f * 0.853553f, near, 0.0001f)
    }

    @Test
    fun `scale is symmetric around the finger and never shrinks a row`() {
        val above = computeHomeRowMagnifyScale(360f, 400f, radiusPx = 200f, maxScale = 1.09f)
        val below = computeHomeRowMagnifyScale(440f, 400f, radiusPx = 200f, maxScale = 1.09f)
        assertEquals(above, below, 0.0001f)
        var previous = 1.09f
        for (distance in 0..200 step 10) {
            val scale = computeHomeRowMagnifyScale(
                rowCenterY = 400f + distance,
                fingerY = 400f,
                radiusPx = 200f,
                maxScale = 1.09f,
            )
            assertTrue(scale in 1f..1.09f + 0.0001f)
            assertTrue(scale <= previous + 0.0001f)
            previous = scale
        }
    }

    @Test
    fun `missing coordinates leave the row untouched`() {
        assertEquals(
            1f,
            computeHomeRowMagnifyScale(Float.NaN, 400f, radiusPx = 200f, maxScale = 1.09f),
            0.0001f,
        )
        assertEquals(
            1f,
            computeHomeRowMagnifyScale(400f, Float.NaN, radiusPx = 200f, maxScale = 1.09f),
            0.0001f,
        )
    }

    @Test
    fun `the magnified row is the one whose centre is nearest the finger`() {
        val centers = listOf(100f, 220f, 340f, 460f)
        assertEquals(0, resolveMagnifiedRowIndex(centers, fingerY = 90f, previousCenter = Float.NaN, hysteresisPx = 0f))
        assertEquals(1, resolveMagnifiedRowIndex(centers, fingerY = 200f, previousCenter = Float.NaN, hysteresisPx = 0f))
        assertEquals(2, resolveMagnifiedRowIndex(centers, fingerY = 350f, previousCenter = Float.NaN, hysteresisPx = 0f))
        assertEquals(3, resolveMagnifiedRowIndex(centers, fingerY = 900f, previousCenter = Float.NaN, hysteresisPx = 0f))
        assertEquals(-1, resolveMagnifiedRowIndex(emptyList(), fingerY = 90f, previousCenter = Float.NaN, hysteresisPx = 0f))
        assertEquals(-1, resolveMagnifiedRowIndex(centers, fingerY = Float.NaN, previousCenter = Float.NaN, hysteresisPx = 0f))
    }

    @Test
    fun `the row switch needs the finger to pass the midpoint by the hysteresis`() {
        val centers = listOf(100f, 220f, 340f)
        // Midpoint between row 0 and row 1 is 160; the switch needs 10px past it.
        assertEquals(0, resolveMagnifiedRowIndex(centers, fingerY = 160f, previousCenter = 100f, hysteresisPx = 10f))
        assertEquals(0, resolveMagnifiedRowIndex(centers, fingerY = 164f, previousCenter = 100f, hysteresisPx = 10f))
        assertEquals(1, resolveMagnifiedRowIndex(centers, fingerY = 166f, previousCenter = 100f, hysteresisPx = 10f))
        // Coming back from row 1 needs the same margin on the other side.
        assertEquals(1, resolveMagnifiedRowIndex(centers, fingerY = 156f, previousCenter = 220f, hysteresisPx = 10f))
        assertEquals(0, resolveMagnifiedRowIndex(centers, fingerY = 154f, previousCenter = 220f, hysteresisPx = 10f))
    }

    @Test
    fun `a finger trembling around the midpoint never flaps between two rows`() {
        val centers = listOf(100f, 220f, 340f)
        var current = resolveMagnifiedRowIndex(centers, fingerY = 150f, previousCenter = Float.NaN, hysteresisPx = 10f)
        assertEquals(0, current)
        var switches = 0
        // One pixel of jitter either side of the midpoint.
        for (step in 0 until 40) {
            val y = if (step % 2 == 0) 161f else 159f
            val next = resolveMagnifiedRowIndex(
                centers = centers,
                fingerY = y,
                previousCenter = centers[current],
                hysteresisPx = 10f,
            )
            if (next != current) switches++
            current = next
        }
        assertEquals(0, switches)
    }

    @Test
    fun `the magnifier ticks once when the finger moves to another row`() {
        val magnifier = HomeRowMagnifier()
        magnifier.listOriginY = 0f
        magnifier.rowSwitchHysteresisPx = 10f
        val slots = listOf(HomeRowMagnifySlot(), HomeRowMagnifySlot(), HomeRowMagnifySlot())
        slots.forEachIndexed { index, slot ->
            slot.centerY = 100f + index * 120f
            magnifier.attachRow(slot)
        }
        var ticks = 0
        magnifier.onRowChange = { ticks++ }

        // Touch-down on the first row is silent: it is not a transition yet.
        magnifier.onFingerDown(localY = 100f)
        assertEquals(0, ticks)

        magnifier.onFingerMove(localY = 230f)
        assertEquals(1, ticks)

        // Small moves inside the same row and around its boundary do not tick again.
        magnifier.onFingerMove(localY = 240f)
        magnifier.onFingerMove(localY = 225f)
        assertEquals(1, ticks)

        magnifier.onFingerMove(localY = 350f)
        assertEquals(2, ticks)

        // A detached row is forgotten, so its stale centre cannot fire a tick later.
        magnifier.detachRow(slots[2])
        magnifier.onFingerMove(localY = 355f)
        assertEquals(2, ticks)
    }

    @Test
    fun `magnifier state keeps the finger position after release and forgets it on reset`() {
        val magnifier = HomeRowMagnifier()
        magnifier.listOriginY = 120f
        assertEquals(Float.NaN, magnifier.fingerY, 0f)

        magnifier.onFingerDown(localY = 300f)
        assertTrue(magnifier.pressed)
        assertEquals(420f, magnifier.fingerY, 0.0001f)

        magnifier.onFingerMove(localY = 340f)
        assertEquals(460f, magnifier.fingerY, 0.0001f)

        // Release keeps the position so the rows spring back instead of snapping.
        magnifier.onFingerUp()
        assertTrue(!magnifier.pressed)
        assertEquals(460f, magnifier.fingerY, 0.0001f)

        magnifier.reset()
        assertTrue(!magnifier.pressed)
        assertEquals(Float.NaN, magnifier.fingerY, 0f)
    }
}
