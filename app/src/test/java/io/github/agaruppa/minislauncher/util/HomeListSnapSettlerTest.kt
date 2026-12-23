package io.github.agaruppa.minislauncher.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeListSnapSettlerTest {

    private val delay = HomeListSnap.SETTLE_DELAY_MS

    @Test
    fun `the settle delay is five seconds`() {
        assertEquals(5_000L, delay)
    }

    @Test
    fun `no snap before the whole delay has passed`() {
        val settler = HomeListSnapSettler()
        settler.onQuiet(1_000L)
        assertTrue(settler.isPending())
        assertEquals(5_000L, settler.remainingMs(1_000L))
        assertEquals(1L, settler.remainingMs(5_999L))
        // Only here, five full seconds after the list stopped, may the snap run.
        assertEquals(0L, settler.remainingMs(6_000L))
    }

    @Test
    fun `a new touch resets the countdown`() {
        val settler = HomeListSnapSettler()
        settler.onQuiet(0L)
        assertEquals(1L, settler.remainingMs(4_999L))
        // A finger lands on the list just before the delay runs out.
        settler.onActivity()
        assertFalse(settler.isPending())
        assertNull(settler.remainingMs(5_000L))
        // The list stops again: the full delay starts over.
        settler.onQuiet(5_000L)
        assertEquals(delay, settler.remainingMs(5_000L))
        assertEquals(1L, settler.remainingMs(9_999L))
        assertEquals(0L, settler.remainingMs(10_000L))
    }

    @Test
    fun `repeated quiet calls keep the first start`() {
        val settler = HomeListSnapSettler()
        settler.onQuiet(0L)
        settler.onQuiet(2_000L)
        settler.onQuiet(4_000L)
        // Still counted from the first quiet moment, not from the last look at the list.
        assertEquals(0L, settler.remainingMs(5_000L))
    }

    @Test
    fun `a finished snap needs a new quiet stretch`() {
        val settler = HomeListSnapSettler()
        settler.onQuiet(0L)
        assertEquals(0L, settler.remainingMs(5_000L))
        settler.onSnapped()
        assertFalse(settler.isPending())
        assertNull(settler.remainingMs(5_000L))
    }

    @Test
    fun `nothing is pending before the list goes quiet`() {
        val settler = HomeListSnapSettler()
        assertFalse(settler.isPending())
        assertNull(settler.remainingMs(0L))
    }
}
