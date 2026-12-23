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
