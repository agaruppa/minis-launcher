package io.github.bonfiglioalessio.openlauncher.data.weather

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
class WeatherFormatTest {

    private val english = WeatherLabels(
        temperature = "%1\$s°",
        precipitation = "%1\$d%% rain",
        wind = "%1\$s km/h",
        feelsLike = "feels %1\$s°",
    )

    private val russian = WeatherLabels(
        temperature = "%1\$s°",
        precipitation = "%1\$d%% осадков",
        wind = "%1\$s км/ч",
        feelsLike = "ощущается %1\$s°",
    )

    private fun snapshot(
        temperature: Double? = 3.4,
        feels: Double? = 1.2,
        precip: Int? = 20,
        wind: Double? = 12.4,
        code: Int? = 3,
    ) = WeatherSnapshot(
        temperatureC = temperature,
        apparentC = feels,
        precipitationProbability = precip,
        windKmh = wind,
        weatherCode = code,
        fetchedAtMillis = 1_700_000_000_000L,
    )

    @Test
    fun `full reading prints all four values in order`() {
        assertEquals(
            "3° · 20% rain · 12 km/h · feels 1°",
            WeatherFormat.line(snapshot(), english, Locale.US),
        )
    }

    @Test
    fun `russian templates produce the localised line`() {
        assertEquals(
            "3° · 20% осадков · 12 км/ч · ощущается 1°",
            WeatherFormat.line(snapshot(), russian, Locale.forLanguageTag("ru")),
        )
    }

    @Test
    fun `negative temperatures keep the minus sign`() {
        assertEquals(
            "-7° · 20% rain · 12 km/h · feels -11°",
            WeatherFormat.line(snapshot(temperature = -6.6, feels = -10.7), english, Locale.US),
        )
    }

    @Test
    fun `missing rain chance and wind are dropped, not printed as null`() {
        assertEquals(
            "3° · feels 1°",
            WeatherFormat.line(snapshot(precip = null, wind = null), english, Locale.US),
        )
    }

    @Test
    fun `only a temperature still makes a line`() {
        assertEquals(
            "0°",
            WeatherFormat.line(
                snapshot(temperature = -0.2, feels = null, precip = null, wind = null),
                english,
                Locale.US,
            ),
        )
    }

    @Test
    fun `a snapshot with nothing to show returns null`() {
        assertNull(
            WeatherFormat.line(
                snapshot(temperature = null, feels = null, precip = null, wind = null, code = null),
                english,
                Locale.US,
            ),
        )
    }

    @Test
    fun `zero values are shown, not treated as missing`() {
        assertEquals(
            "0° · 0% rain · 0 km/h · feels 0°",
            WeatherFormat.line(snapshot(temperature = 0.0, feels = 0.0, precip = 0, wind = 0.0), english, Locale.US),
        )
    }

    @Test
    fun `parser reads the open-meteo current block`() {
        val body = """
            {"latitude":45.5,"longitude":-73.6,"current":{"time":"2026-12-23T05:00",
            "temperature_2m":-3.4,"apparent_temperature":-8.1,
            "precipitation_probability":20,"wind_speed_10m":12.6,"weather_code":71}}
        """.trimIndent()
        val parsed = WeatherParser.parse(body, 42L)
        assertEquals(-3.4, parsed?.temperatureC!!, 0.0001)
        assertEquals(-8.1, parsed.apparentC!!, 0.0001)
        assertEquals(20, parsed.precipitationProbability)
        assertEquals(12.6, parsed.windKmh!!, 0.0001)
        assertEquals(71, parsed.weatherCode)
        assertEquals(42L, parsed.fetchedAtMillis)
    }

    @Test
    fun `parser keeps null for a missing or null precipitation probability`() {
        val body = """
            {"current":{"temperature_2m":4.0,"apparent_temperature":2.0,
            "precipitation_probability":null,"wind_speed_10m":5.0}}
        """.trimIndent()
        val parsed = WeatherParser.parse(body, 7L)
        assertNull(parsed?.precipitationProbability)
        assertNull(parsed?.weatherCode)
        assertEquals(
            "4° · 5 km/h · feels 2°",
            WeatherFormat.line(parsed!!, english, Locale.US),
        )
    }

    @Test
    fun `parser rejects a body without a current block or values`() {
        assertNull(WeatherParser.parse("{}", 1L))
        assertNull(WeatherParser.parse("{\"current\":{}}", 1L))
        assertNull(WeatherParser.parse("not json", 1L))
    }
}
