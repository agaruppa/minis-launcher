package io.github.agaruppa.minislauncher.data.weather

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
            "+3° · 20% rain · 12 km/h · feels +1°",
            WeatherFormat.line(snapshot(), english, Locale.US),
        )
    }

    @Test
    fun `russian templates produce the localised line`() {
        assertEquals(
            "+3° · 20% осадков · 12 км/ч · ощущается +1°",
            WeatherFormat.line(snapshot(), russian, Locale.forLanguageTag("ru")),
        )
    }

    @Test
    fun `negative temperatures keep the minus sign`() {
        assertEquals(
            "\u22127° · 20% rain · 12 km/h · feels \u221211°",
            WeatherFormat.line(snapshot(temperature = -6.6, feels = -10.7), english, Locale.US),
        )
    }

    @Test
    fun `missing rain chance and wind are dropped, not printed as null`() {
        assertEquals(
            "+3° · feels +1°",
            WeatherFormat.line(snapshot(precip = null, wind = null), english, Locale.US),
        )
    }

    @Test
    fun `only a temperature still makes a line`() {
        assertEquals(
            "+0°",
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
            "+0° · 0% rain · 0 km/h · feels +0°",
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
            "+4° · 5 km/h · feels +2°",
            WeatherFormat.line(parsed!!, english, Locale.US),
        )
    }

    @Test
    fun `parser rejects a body without a current block or values`() {
        assertNull(WeatherParser.parse("{}", 1L))
        assertNull(WeatherParser.parse("{\"current\":{}}", 1L))
        assertNull(WeatherParser.parse("not json", 1L))
    }
    @Test
    fun `positive temperatures carry a plus and a degree sign with no space`() {
        assertEquals("+2°", "${WeatherFormat.degrees(2.4)}°")
        assertEquals("+2\u00B0", "${WeatherFormat.degrees(1.6)}\u00B0")
        assertEquals("+12°", "${WeatherFormat.degrees(12.0)}°")
    }

    @Test
    fun `negative temperatures use the typographic minus, not a hyphen`() {
        val minus = WeatherFormat.degrees(-3.4)
        assertEquals("\u22123", minus)
        assertFalse("a plain hyphen must not sneak in", minus.contains('-'))
        assertEquals("\u22123°", "$minus°")
        // Rounding happens before the sign is chosen: -0.4 is zero, not a minus zero.
        assertEquals("+0", WeatherFormat.degrees(-0.4))
    }

    @Test
    fun `zero is written as plus zero`() {
        assertEquals("+0", WeatherFormat.degrees(0.0))
        assertEquals("+0", WeatherFormat.degrees(-0.0))
        assertEquals("+0°", "${WeatherFormat.degrees(0.0)}°")
    }

    @Test
    fun `the weather line prints signed temperatures and no leading t`() {
        assertEquals(
            "+2° · 20% rain · 12 km/h · feels \u22123°",
            WeatherFormat.line(snapshot(temperature = 2.2, feels = -2.8), english, Locale.US),
        )
        assertFalse(
            WeatherFormat.line(snapshot(temperature = 2.2), english, Locale.US)!!.startsWith("t"),
        )
    }

    @Test
    fun `weather codes map to the right glyph and unknown codes to nothing`() {
        assertEquals(WeatherIconKind.SUN, WeatherIcons.kindFor(0))
        assertEquals(WeatherIconKind.SUN_CLOUD, WeatherIcons.kindFor(1))
        assertEquals(WeatherIconKind.SUN_CLOUD, WeatherIcons.kindFor(2))
        assertEquals(WeatherIconKind.CLOUD, WeatherIcons.kindFor(3))
        assertEquals(WeatherIconKind.FOG, WeatherIcons.kindFor(45))
        assertEquals(WeatherIconKind.FOG, WeatherIcons.kindFor(48))
        for (code in listOf(51, 53, 55, 56, 57, 61, 63, 65, 66, 67, 80, 81, 82)) {
            assertEquals("code $code is rain", WeatherIconKind.RAIN, WeatherIcons.kindFor(code))
        }
        for (code in listOf(71, 73, 75, 77, 85, 86)) {
            assertEquals("code $code is snow", WeatherIconKind.SNOW, WeatherIcons.kindFor(code))
        }
        for (code in listOf(95, 96, 99)) {
            assertEquals("code $code is a thunderstorm", WeatherIconKind.THUNDERSTORM, WeatherIcons.kindFor(code))
        }
        // No reading, an unknown code or a nonsense value draws no icon at all.
        assertNull(WeatherIcons.kindFor(null as Int?))
        assertNull(WeatherIcons.kindFor(-1))
        assertNull(WeatherIcons.kindFor(4))
        assertNull(WeatherIcons.kindFor(100))
    }

    @Test
    fun `a snapshot without a weather code has no icon but still has its line`() {
        assertNull(WeatherIcons.kindFor(snapshot(code = null)))
        assertEquals(WeatherIconKind.SNOW, WeatherIcons.kindFor(snapshot(code = 71)))
        assertNull(WeatherIcons.kindFor(null as WeatherSnapshot?))
    }
}
