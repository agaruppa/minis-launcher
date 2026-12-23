package io.github.agaruppa.minislauncher.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeSwipeDownGateTest {

    // --- systemEdgePx -------------------------------------------------------

    @Test
    fun `a real status bar inset is kept as it is`() {
        val density = 2.75f
        val statusBar = 36f * density
        assertEquals(statusBar, HomeSwipeDownGate.systemEdgePx(statusBar, density), 0.01f)
    }

    @Test
    fun `a hidden status bar still leaves the standard top edge to the system`() {
        val density = 2.75f
        assertEquals(
            HomeSwipeDownGate.MIN_EDGE_DP * density,
            HomeSwipeDownGate.systemEdgePx(0f, density),
            0.01f,
        )
    }

    @Test
    fun `a tiny inset is lifted to the minimum`() {
        val density = 3f
        assertEquals(
            HomeSwipeDownGate.MIN_EDGE_DP * density,
            HomeSwipeDownGate.systemEdgePx(4f * density, density),
            0.01f,
        )
    }

    @Test
    fun `a huge inset is capped so the strip never eats the list`() {
        val density = 2f
        assertEquals(
            HomeSwipeDownGate.MAX_EDGE_DP * density,
            HomeSwipeDownGate.systemEdgePx(200f * density, density),
            0.01f,
        )
    }

    @Test
    fun `a broken density falls back to the default strip`() {
        assertEquals(HomeSwipeDownGate.FALLBACK_EDGE_DP, HomeSwipeDownGate.systemEdgePx(80f, 0f), 0.01f)
        assertEquals(HomeSwipeDownGate.FALLBACK_EDGE_DP, HomeSwipeDownGate.systemEdgePx(80f, -2f), 0.01f)
        assertEquals(
            HomeSwipeDownGate.FALLBACK_EDGE_DP,
            HomeSwipeDownGate.systemEdgePx(80f, Float.NaN),
            0.01f,
        )
    }

    @Test
    fun `a non finite inset does not poison the strip`() {
        val density = 2.75f
        assertEquals(
            HomeSwipeDownGate.MIN_EDGE_DP * density,
            HomeSwipeDownGate.systemEdgePx(Float.NaN, density),
            0.01f,
        )
    }

    // --- launcherOwnsDownDrag ----------------------------------------------

    @Test
    fun `a drag that starts on the status bar strip belongs to the system`() {
        val density = 2.75f
        val edge = HomeSwipeDownGate.systemEdgePx(32f * density, density)
        assertFalse(HomeSwipeDownGate.launcherOwnsDownDrag(0f, edge))
        assertFalse(HomeSwipeDownGate.launcherOwnsDownDrag(edge / 2f, edge))
        assertFalse(HomeSwipeDownGate.launcherOwnsDownDrag(edge - 1f, edge))
    }

    @Test
    fun `a drag that starts on the last pixel of the strip already belongs to the launcher`() {
        val density = 2.75f
        val edge = HomeSwipeDownGate.systemEdgePx(32f * density, density)
        assertTrue(HomeSwipeDownGate.launcherOwnsDownDrag(edge, edge))
        assertTrue(HomeSwipeDownGate.launcherOwnsDownDrag(edge + 1f, edge))
    }

    @Test
    fun `the list area and the empty space under it are the launcher's`() {
        val density = 2.75f
        val edge = HomeSwipeDownGate.systemEdgePx(32f * density, density)
        val screenHeightPx = 2400f
        // Just under the status bar, the middle of the list and the bottom of the screen.
        assertTrue(HomeSwipeDownGate.launcherOwnsDownDrag(edge + 1f, edge))
        assertTrue(HomeSwipeDownGate.launcherOwnsDownDrag(screenHeightPx / 2f, edge))
        assertTrue(HomeSwipeDownGate.launcherOwnsDownDrag(screenHeightPx - 1f, edge))
    }

    @Test
    fun `a zero strip means the whole screen is the launcher's`() {
        assertTrue(HomeSwipeDownGate.launcherOwnsDownDrag(0f, 0f))
        assertTrue(HomeSwipeDownGate.launcherOwnsDownDrag(500f, 0f))
    }

    @Test
    fun `a non finite start position is never claimed by the launcher`() {
        val density = 2.75f
        val edge = HomeSwipeDownGate.systemEdgePx(32f * density, density)
        assertFalse(HomeSwipeDownGate.launcherOwnsDownDrag(Float.NaN, edge))
        assertFalse(HomeSwipeDownGate.launcherOwnsDownDrag(Float.POSITIVE_INFINITY, Float.NaN))
    }

    @Test
    fun `a non finite strip falls back to the whole screen being the launcher's`() {
        assertTrue(HomeSwipeDownGate.launcherOwnsDownDrag(10f, Float.NaN))
    }
}
