package io.github.agaruppa.minislauncher.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeRubberBandTest {

    private val limit = 192f // 64 dp at density 3

    private fun createController() = HomeBoundarySwipeController(
        staticPullThresholdPx = 48f,
        scrollablePullThresholdPx = 80f,
        flingVelocityThresholdPx = 1500f,
        minFlickPullPx = 12f,
    )

    @Test
    fun `nothing is stretched without a pull`() {
        assertEquals(0f, HomeRubberBand.stretchFor(0f, limit), 0.001f)
        assertEquals(0f, HomeRubberBand.stretchFor(120f, 0f), 0.001f)
        assertEquals(0f, HomeRubberBand.stretchFor(Float.NaN, limit), 0.001f)
        assertEquals(0f, HomeRubberBand.stretchFor(Float.POSITIVE_INFINITY, limit), 0.001f)
    }

    @Test
    fun `the stretch always follows the finger but stays shorter`() {
        var previous = 0f
        for (pull in listOf(1f, 10f, 40f, 100f, 200f, 400f, 1000f, 100_000f)) {
            val stretch = HomeRubberBand.stretchFor(pull, limit)
            assertTrue("stretch must be positive for pull=$pull", stretch > 0f)
            assertTrue("stretch must stay below the pull ($pull): $stretch", stretch < pull)
            assertTrue("stretch must grow with the pull ($pull)", stretch > previous)
            previous = stretch
        }
    }

    @Test
    fun `the stretch never passes its ceiling`() {
        // Hard limit: no pull, however long, moves the list further than LIMIT_DP.
        for (pull in listOf(100f, 1000f, 10_000f, 1_000_000f, Float.MAX_VALUE)) {
            val stretch = HomeRubberBand.stretchFor(pull, limit)
            assertTrue("stretch $stretch must not pass $limit", stretch <= limit)
        }
        // And it really gets close to the ceiling on a long pull.
        assertTrue(HomeRubberBand.stretchFor(100_000f, limit) > limit * 0.9f)
    }

    @Test
    fun `resistance grows with the pull`() {
        // Same finger delta, different starting stretch: the deeper the pull, the less it gives.
        val first = HomeRubberBand.stretchFor(20f, limit)
        val second = HomeRubberBand.stretchFor(40f, limit) - first
        val third = HomeRubberBand.stretchFor(60f, limit) - HomeRubberBand.stretchFor(40f, limit)
        assertTrue("second 20 px must add less than the first ($first vs $second)", second < first)
        assertTrue("third 20 px must add less than the second ($second vs $third)", third < second)
    }

    @Test
    fun `both edges stretch the same way`() {
        assertEquals(
            HomeRubberBand.stretchFor(120f, limit),
            -HomeRubberBand.stretchFor(-120f, limit),
            0.001f,
        )
        // A moderate pull: a bit more than a fifth of the limit, never a jump.
        val moderate = HomeRubberBand.stretchFor(120f, limit)
        assertTrue(moderate > limit * 0.15f && moderate < limit * 0.4f)
    }

    @Test
    fun `the inverse curve returns the same pull`() {
        for (pull in listOf(5f, 30f, 120f, 500f, 3000f)) {
            val stretch = HomeRubberBand.stretchFor(pull, limit)
            assertEquals(pull, HomeRubberBand.rawPullFor(stretch, limit), 0.01f * pull + 0.01f)
        }
    }

    @Test
    fun `a pull starts the stretch and deeper pulls add less and less`() {
        val first = HomeRubberBand.step(0f, 30f, limit)
        assertEquals(first.stretchPx, first.consumedPx, 0.001f)
        assertTrue(first.stretchPx > 0f)

        val second = HomeRubberBand.step(first.stretchPx, 30f, limit)
        assertTrue("deeper pull must still grow", second.stretchPx > first.stretchPx)
        val firstGain = first.stretchPx
        val secondGain = second.stretchPx - first.stretchPx
        assertTrue("second 30 px must give less than the first", secondGain < firstGain)
        assertEquals(second.stretchPx - first.stretchPx, second.consumedPx, 0.001f)
    }

    @Test
    fun `the finger coming back gives the stretch back one to one`() {
        val stretched = HomeRubberBand.step(0f, 200f, limit).stretchPx
        val back = HomeRubberBand.step(stretched, -40f, limit)
        assertEquals(stretched - 40f, back.stretchPx, 0.001f)
        assertEquals(-40f, back.consumedPx, 0.001f)
    }

    @Test
    fun `the rest of a returning finger goes to the list, not into the stretch`() {
        val stretched = 50f
        val step = HomeRubberBand.step(stretched, -80f, limit)
        // The stretch stops at zero and only 50 of the 80 px were taken from the list.
        assertEquals(0f, step.stretchPx, 0.001f)
        assertEquals(-50f, step.consumedPx, 0.001f)
    }

    @Test
    fun `a list without a limit never stretches`() {
        val step = HomeRubberBand.step(0f, 200f, 0f)
        assertEquals(0f, step.stretchPx, 0.001f)
        assertEquals(0f, step.consumedPx, 0.001f)
    }

    @Test
    fun `the top edge stretches on every pull`() {
        // Finger dragging down at the top of the list: no gesture competes with it.
        assertTrue(HomeRubberBand.allowsStretch(availableY = 40f, upSwipeArmed = true))
        assertTrue(HomeRubberBand.allowsStretch(availableY = 40f, upSwipeArmed = false))
        assertTrue(HomeRubberBand.allowsStretch(availableY = 1f, upSwipeArmed = true))
    }

    @Test
    fun `the bottom edge stays still while the swipe up is armed`() {
        // Finger dragging up at the bottom edge with Recents / Search armed for this touch:
        // no stretch at all, the swipe gets the gesture untouched.
        assertFalse(HomeRubberBand.allowsStretch(availableY = -40f, upSwipeArmed = true))
        assertFalse(HomeRubberBand.allowsStretch(availableY = -1f, upSwipeArmed = true))
        assertFalse(HomeRubberBand.allowsStretch(availableY = -1000f, upSwipeArmed = true))
        // Nothing armed (the touch caught a fling, or the swipe up action is off): it stretches.
        assertTrue(HomeRubberBand.allowsStretch(availableY = -40f, upSwipeArmed = false))
    }

    @Test
    fun `no delta means no stretch and no consumption`() {
        assertFalse(HomeRubberBand.allowsStretch(0f, upSwipeArmed = false))
        assertFalse(HomeRubberBand.allowsStretch(Float.NaN, upSwipeArmed = false))
    }

    @Test
    fun `swipe up from rest at the bottom never stretches the list`() {
        // The owner's scenario: a long list resting at its bottom edge, finger goes up.
        val controller = createController()
        controller.onGestureStart(
            isScrollInProgress = false,
            canScrollForward = false,
            canScrollBackward = true,
        )
        assertTrue("the swipe up is armed for this touch", controller.isUpSwipeArmed)

        var stretch = 0f
        var consumedByStretch = 0f
        var hapticPass = -1
        for ((index, delta) in listOf(-10f, -20f, -30f, -40f).withIndex()) {
            if (controller.onPostScroll(
                    consumedY = 0f,
                    availableY = delta,
                    canScrollForward = false,
                    canScrollBackward = true,
                )
            ) {
                hapticPass = index
            }
            val allowed = HomeRubberBand.allowsStretch(delta, controller.isUpSwipeArmed)
            assertFalse("delta $delta must not stretch the list", allowed)
            if (allowed) {
                val step = HomeRubberBand.step(stretch, delta, limit)
                stretch = step.stretchPx
                consumedByStretch += step.consumedPx
            }
        }
        // The list stayed exactly where it was: nothing pulled away before the swipe.
        assertEquals(0f, stretch, 0.001f)
        assertEquals(0f, consumedByStretch, 0.001f)

        // The haptic cue of the swipe up still comes on the pass that crosses the 80 px pull
        // (-10 -20 -30 -40 = -100), exactly as before the rubber band existed.
        assertEquals(3, hapticPass)

        // And the swipe up still fires on the release, at the same 80 px threshold as before.
        assertEquals(
            SwipeDirection.UP,
            controller.onPreFling(velocityY = -3000f, canScrollForward = false, canScrollBackward = true),
        )
    }

    @Test
    fun `the bottom edge stretches once the same touch has scrolled to the end`() {
        // Touch starts mid-list: the swipe up is not armed for it, so when the rows run out the
        // leftover pull stretches the list instead of doing nothing.
        val controller = createController()
        controller.onGestureStart(
            isScrollInProgress = false,
            canScrollForward = true,
            canScrollBackward = true,
        )
        assertFalse(controller.isUpSwipeArmed)

        // The list scrolls to its end inside the same gesture.
        assertFalse(controller.onPostScroll(consumedY = -120f, availableY = 0f, canScrollForward = false, canScrollBackward = true))
        // Leftover upward pull at the bottom edge.
        val delta = -60f
        assertTrue(HomeRubberBand.allowsStretch(delta, controller.isUpSwipeArmed))
        val step = HomeRubberBand.step(0f, delta, limit)
        assertTrue("the list must stretch", step.stretchPx < 0f)
        assertTrue("and it must be shorter than the finger", -step.stretchPx < -delta)
        assertEquals(step.stretchPx, step.consumedPx, 0.001f)
    }

    @Test
    fun `a short list still stretches on a pull but is never left scrollable`() {
        // Nothing to scroll: the pull is leftover from the first pixel, and the stretch is the
        // only reaction — the list itself gets no scroll room out of it.
        val controller = createController()
        controller.onGestureStart(
            isScrollInProgress = false,
            canScrollForward = false,
            canScrollBackward = false,
        )
        // Downward pull at the top of a short list: allowed, and it only moves the picture.
        val down = 80f
        assertTrue(HomeRubberBand.allowsStretch(down, controller.isUpSwipeArmed))
        val step = HomeRubberBand.step(0f, down, limit)
        assertTrue(step.stretchPx > 0f && step.stretchPx < down)
        // Releasing brings the same list back to exactly zero.
        val back = HomeRubberBand.step(step.stretchPx, -step.stretchPx, limit)
        assertEquals(0f, back.stretchPx, 0.001f)
    }
}
