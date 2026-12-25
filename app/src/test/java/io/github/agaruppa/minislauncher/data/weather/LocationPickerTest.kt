package io.github.agaruppa.minislauncher.data.weather

import android.location.LocationManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Plain JVM tests (no Robolectric): the weather location rules — which provider is asked and
 * which last-known fix is trusted — pulled out of [WeatherRepository] into [LocationPicker].
 */
class LocationPickerTest {

    private val now = 1_800_000_000_000L

    private fun fix(lat: Double, lon: Double, ageMs: Long) = LocationFix(lat, lon, now - ageMs)

    private val fresh = fix(45.5, -73.6, 5 * 60_000L)
    private val stale = fix(45.0, -74.0, 3 * 60 * 60_000L)

    @Test
    fun `a fresh fix is preferred over a stale one, whatever the order`() {
        assertEquals(fresh, LocationPicker.pickBest(listOf(fresh, stale), now))
        assertEquals(fresh, LocationPicker.pickBest(listOf(stale, fresh), now))
    }

    @Test
    fun `among recent fixes the newest stamp wins`() {
        val older = fix(45.1, -73.1, 40 * 60_000L)
        val newer = fix(45.2, -73.2, 10 * 60_000L)
        assertEquals(newer, LocationPicker.pickBest(listOf(older, newer), now))
    }

    @Test
    fun `with equal freshness the provider order decides`() {
        // The caller builds the list in LocationPicker.PROVIDER_ORDER, so the first of two
        // fixes with the same stamp is the cheaper provider: network before gps before passive.
        val network = fix(45.5, -73.6, 60_000L)
        val gps = fix(46.5, -72.6, 60_000L)
        assertSame(network, LocationPicker.pickBest(listOf(network, gps), now))
        assertSame(gps, LocationPicker.pickBest(listOf(gps, network), now))
    }

    @Test
    fun `an empty list of fixes has no coordinates at all`() {
        assertNull(LocationPicker.pickBest(emptyList(), now))
    }

    @Test
    fun `when every fix is stale the newest one is still better than nothing`() {
        val staleOld = fix(44.0, -75.0, 5 * 60 * 60_000L)
        val staleNew = fix(45.0, -74.0, 2 * 60 * 60_000L)
        assertEquals(staleNew, LocationPicker.pickBest(listOf(staleOld, staleNew), now))
    }

    @Test
    fun `the freshness window is an hour back and a minute of clock skew ahead`() {
        assertTrue(LocationPicker.isRecent(fix(45.5, -73.6, 0L), now))
        assertTrue("exactly at the limit is still recent", LocationPicker.isRecent(fix(45.5, -73.6, LocationPicker.LOCATION_MAX_AGE_MS), now))
        assertFalse("one millisecond past the limit is stale", LocationPicker.isRecent(fix(45.5, -73.6, LocationPicker.LOCATION_MAX_AGE_MS + 1), now))
        assertTrue("a stamp in the near future is clock skew", LocationPicker.isRecent(fix(45.5, -73.6, -LocationPicker.FUTURE_SKEW_MS), now))
        assertFalse("a stamp far in the future is a bogus fix", LocationPicker.isRecent(fix(45.5, -73.6, -(LocationPicker.FUTURE_SKEW_MS + 1)), now))
    }

    @Test
    fun `the provider order is network, gps, passive and matches the platform names`() {
        assertEquals(
            listOf(
                LocationManager.NETWORK_PROVIDER,
                LocationManager.GPS_PROVIDER,
                LocationManager.PASSIVE_PROVIDER,
            ),
            LocationPicker.PROVIDER_ORDER,
        )
        assertEquals(listOf("network", "gps", "passive"), LocationPicker.PROVIDER_ORDER)
    }

    @Test
    fun `the cheapest enabled provider is asked, in the documented order`() {
        assertEquals("network", LocationPicker.pickProvider(listOf("network", "gps", "passive")))
        assertEquals("gps", LocationPicker.pickProvider(listOf("gps", "passive")))
        assertEquals("gps", LocationPicker.pickProvider(listOf("passive", "gps")))
        assertEquals("passive", LocationPicker.pickProvider(listOf("passive")))
    }

    @Test
    fun `no enabled provider means no coordinates`() {
        assertNull(LocationPicker.pickProvider(emptyList()))
        assertNull(LocationPicker.pickProvider(listOf("fused", "unknown")))
    }

    @Test
    fun `no location permission is the null path of the weather fetch`() {
        // WeatherRepository.load returns the cache (or null without one) and never calls
        // resolveLocation when neither grant is present; this is the pure form of that rule.
        assertFalse(LocationPicker.hasLocationPermission(coarseGranted = false, fineGranted = false))
        assertTrue(LocationPicker.hasLocationPermission(coarseGranted = true, fineGranted = false))
        assertTrue(LocationPicker.hasLocationPermission(coarseGranted = false, fineGranted = true))
        assertTrue(LocationPicker.hasLocationPermission(coarseGranted = true, fineGranted = true))
    }
}
