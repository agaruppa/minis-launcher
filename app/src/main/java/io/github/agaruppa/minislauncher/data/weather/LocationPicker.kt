package io.github.agaruppa.minislauncher.data.weather

/**
 * The pure half of the weather location path: which provider to ask for a fix and which
 * last-known fix to trust. Nothing here touches the platform `Location` or a `Context`, so the
 * rules are covered by plain JVM tests ([LocationPickerTest]) instead of a Robolectric run.
 *
 * [WeatherRepository] keeps the Android side — `LocationManager`, permissions, the one-shot
 * request — and asks this object for the decisions.
 */
data class LocationFix(
    val latitude: Double,
    val longitude: Double,
    val timeMillis: Long,
)

object LocationPicker {

    /** A last-known fix older than this gets a fresh low-power request first. */
    const val LOCATION_MAX_AGE_MS = 60 * 60_000L

    /** A fix stamped slightly in the future is still taken: that is clock skew, not a bogus fix. */
    const val FUTURE_SKEW_MS = 60_000L

    /**
     * Providers asked for a fix, cheapest first: the network one costs no GPS wake-up, GPS is
     * the fallback, PASSIVE only ever hands out a fix somebody else already paid for.
     *
     * The strings are the values of `LocationManager.NETWORK_PROVIDER`, `GPS_PROVIDER` and
     * `PASSIVE_PROVIDER`; they are spelled out here so the list stays free of Android classes.
     */
    val PROVIDER_ORDER: List<String> = listOf("network", "gps", "passive")

    /** True when the fix is neither in the future nor older than [LOCATION_MAX_AGE_MS]. */
    fun isRecent(fix: LocationFix, nowMillis: Long): Boolean {
        val age = nowMillis - fix.timeMillis
        return age in -FUTURE_SKEW_MS..LOCATION_MAX_AGE_MS
    }

    /**
     * The best fix of the list. A recent one wins; among equally recent ones the newest stamp
     * does, and when the stamps are equal the fix that came first in the list wins — the caller
     * builds the list in [PROVIDER_ORDER]. When every fix is stale the newest of them is still
     * better than no coordinates at all. An empty list has no fix: null.
     */
    fun pickBest(fixes: List<LocationFix>, nowMillis: Long): LocationFix? {
        if (fixes.isEmpty()) return null
        val recent = fixes.filter { isRecent(it, nowMillis) }
        return recent.maxByOrNull { it.timeMillis } ?: fixes.maxByOrNull { it.timeMillis }
    }

    /**
     * The first provider of [order] the system reports as enabled, or null when none is — the
     * "no coordinates" path of the weather fetch.
     */
    fun pickProvider(
        enabledProviders: Collection<String>,
        order: List<String> = PROVIDER_ORDER,
    ): String? = order.firstOrNull { it in enabledProviders }

    /** The permission rule of the weather fetch: a coarse or a fine grant is enough. */
    fun hasLocationPermission(coarseGranted: Boolean, fineGranted: Boolean): Boolean =
        coarseGranted || fineGranted
}
