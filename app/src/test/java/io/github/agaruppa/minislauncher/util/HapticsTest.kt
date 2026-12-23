package io.github.agaruppa.minislauncher.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HapticsTest {

    @Test
    fun `light is the default strength and unknown ids fall back to it`() {
        assertEquals(VibrationStrength.LIGHT, VibrationStrength.DEFAULT)
        assertEquals(VibrationStrength.LIGHT, VibrationStrength.fromId(null))
        assertEquals(VibrationStrength.LIGHT, VibrationStrength.fromId(""))
        assertEquals(VibrationStrength.LIGHT, VibrationStrength.fromId("nonsense"))
        assertEquals(VibrationStrength.MEDIUM, VibrationStrength.fromId("medium"))
        assertEquals(VibrationStrength.STRONG, VibrationStrength.fromId("strong"))
    }

    @Test
    fun `every strength id round-trips`() {
        for (strength in VibrationStrength.entries) {
            assertEquals(strength, VibrationStrength.fromId(strength.id))
        }
    }

    @Test
    fun `amplitude grows with the level and stays inside the platform range`() {
        val light = vibrationAmplitude(VibrationStrength.LIGHT, enabled = true)
        val medium = vibrationAmplitude(VibrationStrength.MEDIUM, enabled = true)
        val strong = vibrationAmplitude(VibrationStrength.STRONG, enabled = true)

        assertTrue(light < medium)
        assertTrue(medium < strong)
        for (amplitude in listOf(light, medium, strong)) {
            assertTrue(amplitude in VIBRATION_MIN_AMPLITUDE..VIBRATION_MAX_AMPLITUDE)
        }
    }

    @Test
    fun `a switched off tick has no amplitude at all`() {
        for (strength in VibrationStrength.entries) {
            assertEquals(0, vibrationAmplitude(strength, enabled = false))
        }
    }

    @Test
    fun `a tick is short enough to feel like a tap and never a buzz`() {
        assertTrue(VIBRATION_TICK_MS in 1L..20L)
    }
}
