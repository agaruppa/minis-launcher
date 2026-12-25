package io.github.agaruppa.minislauncher.data.weather

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import androidx.core.os.CancellationSignal
import androidx.core.util.Consumer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import kotlin.coroutines.resume

/**
 * Open-Meteo weather for the line under the date. Needs no API key and no Google Play Services:
 * only the network and a coarse location, taken from the platform [LocationManager].
 *
 * The last good response lives in its own SharedPreferences file, so it is not part of a
 * settings backup. Every failure (no permission, no fix, offline, bad JSON) falls back to
 * that cache, and a missing cache means the caller hides the line.
 */
object WeatherRepository {
    private const val PREFS_NAME = "openlauncher_weather"
    private const val KEY_BODY = "response_body"
    private const val KEY_FETCHED_AT = "fetched_at"
    private const val KEY_LOCATION = "location_key"

    /** A reading this fresh is reused without touching the network. */
    private const val CACHE_TTL_MS = 45 * 60_000L
    /** Never hit the network more often than this, however many ON_RESUME calls arrive. */
    private const val REFRESH_THROTTLE_MS = 10 * 60_000L
    /** A last-known fix older than this gets a fresh low-power request first. */
    private const val LOCATION_MAX_AGE_MS = 60 * 60_000L
    private const val CURRENT_LOCATION_TIMEOUT_MS = 8_000L
    private const val HTTP_TIMEOUT_MS = 10_000

    /**
     * Providers asked for a fix, cheapest first: the network one costs no GPS wake-up, GPS is
     * the fallback, PASSIVE only ever hands out a fix somebody else already paid for.
     */
    private val PROVIDER_ORDER = listOf(
        LocationManager.NETWORK_PROVIDER,
        LocationManager.GPS_PROVIDER,
        LocationManager.PASSIVE_PROVIDER,
    )

    private val mutex = Mutex()

    @Volatile
    private var lastAttemptMs = 0L

    fun hasLocationPermission(context: Context): Boolean {
        val coarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
        val fine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
        return coarse || fine
    }

    /** The last saved reading, or null when nothing has ever been fetched. */
    fun cached(context: Context): WeatherSnapshot? {
        val prefs = context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val body = prefs.getString(KEY_BODY, null) ?: return null
        val fetchedAt = prefs.getLong(KEY_FETCHED_AT, 0L)
        return WeatherParser.parse(body, fetchedAt)
    }

    /**
     * The best reading available: a fresh cache, a fresh fetch, or the stale cache when the
     * fetch fails. Never throws; returns null only when there is no cache and no fetch.
     */
    suspend fun load(context: Context, force: Boolean = false): WeatherSnapshot? {
        val app = context.applicationContext
        val start = System.currentTimeMillis()
        val cachedNow = cached(app)
        if (!force && cachedNow != null && start - cachedNow.fetchedAtMillis < CACHE_TTL_MS) return cachedNow
        if (!hasLocationPermission(app)) return cachedNow
        return mutex.withLock {
            val now = System.currentTimeMillis()
            val cachedLocked = cached(app)
            if (!force && cachedLocked != null && now - cachedLocked.fetchedAtMillis < CACHE_TTL_MS) {
                return@withLock cachedLocked
            }
            if (!force && now - lastAttemptMs < REFRESH_THROTTLE_MS) return@withLock cachedLocked
            lastAttemptMs = now
            try {
                val fix = withContext(Dispatchers.IO) { resolveLocation(app) } ?: return@withLock cachedLocked
                val key = locationKey(fix.first, fix.second)
                val prefs = app.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                if (!force && key == prefs.getString(KEY_LOCATION, null) &&
                    cachedLocked != null && now - cachedLocked.fetchedAtMillis < CACHE_TTL_MS
                ) {
                    return@withLock cachedLocked
                }
                val body = withContext(Dispatchers.IO) { fetch(fix.first, fix.second) }
                val snapshot = WeatherParser.parse(body, System.currentTimeMillis())
                    ?: return@withLock cachedLocked
                prefs.edit()
                    .putString(KEY_BODY, body)
                    .putLong(KEY_FETCHED_AT, snapshot.fetchedAtMillis)
                    .putString(KEY_LOCATION, key)
                    .apply()
                snapshot
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (_: Throwable) {
                cachedLocked
            }
        }
    }

    private fun locationKey(latitude: Double, longitude: Double): String =
        String.format(Locale.US, "%.2f,%.2f", latitude, longitude)

    /**
     * A recent last-known fix if there is one, otherwise one single low-power request, otherwise
     * the best stale fix — and null when the phone has no fix at all.
     */
    @SuppressLint("MissingPermission")
    private suspend fun resolveLocation(context: Context): Pair<Double, Double>? {
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            ?: return null
        val last = lastKnownFromManager(manager)
        if (last != null && isRecent(last)) return last.latitude to last.longitude
        val fresh = currentLocation(context, manager)
        if (fresh != null) return fresh.latitude to fresh.longitude
        return last?.let { it.latitude to it.longitude }
    }

    /** True when the fix is neither in the future nor older than [LOCATION_MAX_AGE_MS]. */
    private fun isRecent(location: Location): Boolean {
        val age = System.currentTimeMillis() - location.time
        return age in -60_000L..LOCATION_MAX_AGE_MS
    }

    /**
     * The best last-known fix of the enabled providers. A fresh one wins; when every fix is
     * stale the newest of them is still better than no coordinates at all.
     */
    @SuppressLint("MissingPermission")
    private fun lastKnownFromManager(manager: LocationManager): Location? {
        val fixes = runCatching {
            PROVIDER_ORDER.filter { provider ->
                runCatching { manager.isProviderEnabled(provider) }.getOrDefault(false)
            }.mapNotNull { provider ->
                runCatching { manager.getLastKnownLocation(provider) }.getOrNull()
            }
        }.getOrDefault(emptyList())
        if (fixes.isEmpty()) return null
        return fixes.filter(::isRecent).maxByOrNull { it.time } ?: fixes.maxByOrNull { it.time }
    }

    /**
     * One single fix from the cheapest enabled provider (network, then GPS, then passive),
     * through the platform compat call so it works from API 26 up. Returns null on timeout,
     * on a refusal from the system or when no provider is enabled.
     */
    @SuppressLint("MissingPermission")
    private suspend fun currentLocation(context: Context, manager: LocationManager): Location? {
        val provider = PROVIDER_ORDER.firstOrNull { candidate ->
            runCatching { manager.isProviderEnabled(candidate) }.getOrDefault(false)
        } ?: return null
        return withTimeoutOrNull(CURRENT_LOCATION_TIMEOUT_MS) {
            suspendCancellableCoroutine { continuation ->
                val signal = CancellationSignal()
                continuation.invokeOnCancellation { runCatching { signal.cancel() } }
                val consumer = Consumer<Location?> { location ->
                    if (continuation.isActive) continuation.resume(location)
                }
                val requested = runCatching {
                    LocationManagerCompat.getCurrentLocation(
                        manager,
                        provider,
                        signal,
                        ContextCompat.getMainExecutor(context),
                        consumer,
                    )
                }
                if (requested.isFailure && continuation.isActive) continuation.resume(null)
            }
        }
    }

    private fun fetch(latitude: Double, longitude: Double): String {
        val url = String.format(
            Locale.US,
            "https://api.open-meteo.com/v1/forecast?latitude=%.4f&longitude=%.4f" +
                "&current=temperature_2m,apparent_temperature,precipitation_probability," +
                "wind_speed_10m,weather_code&timezone=auto&forecast_days=1",
            latitude,
            longitude,
        )
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = HTTP_TIMEOUT_MS
            readTimeout = HTTP_TIMEOUT_MS
            setRequestProperty("Accept", "application/json")
        }
        try {
            val code = connection.responseCode
            if (code !in 200..299) throw IOException("Open-Meteo HTTP $code")
            return connection.inputStream.bufferedReader().use { it.readText() }
        } finally {
            runCatching { connection.disconnect() }
        }
    }
}
