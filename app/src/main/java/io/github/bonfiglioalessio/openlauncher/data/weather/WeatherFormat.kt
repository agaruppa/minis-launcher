package io.github.bonfiglioalessio.openlauncher.data.weather

import org.json.JSONObject
import java.util.Locale
import kotlin.math.roundToInt

/** One Open-Meteo reading; `null` means the API had no value for that field. */
data class WeatherSnapshot(
    val temperatureC: Double? = null,
    val apparentC: Double? = null,
    val precipitationProbability: Int? = null,
    val windKmh: Double? = null,
    val weatherCode: Int? = null,
    val fetchedAtMillis: Long = 0L,
)

/**
 * Localised templates for the four values. Each one is a format string with a single
 * argument (`%1$s` for degrees and wind, `%1$d` for the rain chance) that
 * [WeatherFormat.line] fills in.
 */
data class WeatherLabels(
    val temperature: String,
    val precipitation: String,
    val wind: String,
    val feelsLike: String,
)

/** Pure parsing and formatting of the weather line, so both can be unit tested without Android. */
object WeatherFormat {
    private const val SEPARATOR = " · "

    /** Whole degrees: `3`, `0`, `-4`. */
    fun degrees(value: Double): String = value.roundToInt().toString()

    /** Whole km/h. */
    fun wind(value: Double): String = value.roundToInt().toString()

    /**
     * The line under the date, e.g. `3° · 20% rain · 12 km/h · feels 1°`.
     * Missing values are left out, so a null rain chance or wind never prints "null".
     * Returns null when there is nothing to show at all.
     */
    fun line(
        snapshot: WeatherSnapshot,
        labels: WeatherLabels,
        locale: Locale = Locale.getDefault(),
    ): String? {
        val parts = ArrayList<String>(4)
        snapshot.temperatureC?.let { parts += fill(labels.temperature, locale, degrees(it)) }
        snapshot.precipitationProbability?.let { parts += fill(labels.precipitation, locale, it) }
        snapshot.windKmh?.let { parts += fill(labels.wind, locale, wind(it)) }
        snapshot.apparentC?.let { parts += fill(labels.feelsLike, locale, degrees(it)) }
        return if (parts.isEmpty()) null else parts.joinToString(SEPARATOR)
    }

    private fun fill(template: String, locale: Locale, vararg args: Any): String =
        runCatching { String.format(locale, template, *args) }.getOrElse { template }
}

/** Reads the Open-Meteo `current` block. */
object WeatherParser {
    fun parse(body: String, fetchedAtMillis: Long): WeatherSnapshot? {
        val current = runCatching { JSONObject(body).optJSONObject("current") }.getOrNull() ?: return null
        val snapshot = WeatherSnapshot(
            temperatureC = current.doubleOrNull("temperature_2m"),
            apparentC = current.doubleOrNull("apparent_temperature"),
            precipitationProbability = current.intOrNull("precipitation_probability"),
            windKmh = current.doubleOrNull("wind_speed_10m"),
            weatherCode = current.intOrNull("weather_code"),
            fetchedAtMillis = fetchedAtMillis,
        )
        // A body without a single usable value is treated as a failed fetch.
        if (snapshot.temperatureC == null &&
            snapshot.apparentC == null &&
            snapshot.precipitationProbability == null &&
            snapshot.windKmh == null
        ) {
            return null
        }
        return snapshot
    }

    private fun JSONObject.doubleOrNull(name: String): Double? {
        if (!has(name) || isNull(name)) return null
        val value = optDouble(name)
        return if (value.isNaN()) null else value
    }

    private fun JSONObject.intOrNull(name: String): Int? {
        if (!has(name) || isNull(name)) return null
        val value = optDouble(name)
        return if (value.isNaN()) null else value.roundToInt()
    }
}
