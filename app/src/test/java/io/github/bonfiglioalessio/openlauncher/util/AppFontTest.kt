package io.github.bonfiglioalessio.openlauncher.util

import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import io.github.bonfiglioalessio.openlauncher.ui.theme.JosefinSans
import io.github.bonfiglioalessio.openlauncher.ui.theme.OpenLauncherTypography
import io.github.bonfiglioalessio.openlauncher.ui.theme.WorkSans
import io.github.bonfiglioalessio.openlauncher.ui.theme.scaledTypography
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class AppFontTest {

    @Test
    fun `fromId resolves known presets and defaults unknown ids to the built-in font`() {
        assertEquals(AppFontPreset.DEFAULT, AppFontPreset.fromId("default"))
        assertEquals(AppFontPreset.JOSEFIN_BOLD, AppFontPreset.fromId("josefin_bold"))
        assertEquals(AppFontPreset.JOSEFIN_LIGHT, AppFontPreset.fromId("josefin_light"))
        assertEquals(AppFontPreset.WORK_SANS, AppFontPreset.fromId("work_sans"))
        assertEquals(AppFontPreset.SERIF, AppFontPreset.fromId("serif"))
        assertEquals(AppFontPreset.MONO, AppFontPreset.fromId("mono"))
        assertEquals(AppFontPreset.CUSTOM, AppFontPreset.fromId("custom"))
        assertEquals(AppFontPreset.DEFAULT, AppFontPreset.fromId("missing"))
        assertEquals(AppFontPreset.DEFAULT, AppFontPreset.fromId(null))
        assertEquals("default", AppFontPreset.DEFAULT.id)
    }

    @Test
    fun `every app font id matches a clock font id so the shared resolver can be reused`() {
        AppFontPreset.entries
            .filterNot { it == AppFontPreset.DEFAULT }
            .forEach { preset ->
                assertEquals(preset.id, ClockFontPreset.fromId(preset.id).id)
            }
    }

    @Test
    fun `resolveAppFontFamily keeps the built-in typography for default and maps the rest`() {
        val context = RuntimeEnvironment.getApplication()
        customFontFile(context).delete()

        assertNull(resolveAppFontFamily(context, AppFontPreset.DEFAULT.id))
        assertNull(resolveAppFontFamily(context, "missing"))
        assertNull(resolveAppFontFamily(context, null))
        assertEquals(JosefinSans, resolveAppFontFamily(context, AppFontPreset.JOSEFIN_BOLD.id))
        assertEquals(JosefinSans, resolveAppFontFamily(context, AppFontPreset.JOSEFIN_LIGHT.id))
        assertEquals(WorkSans, resolveAppFontFamily(context, AppFontPreset.WORK_SANS.id))
        assertEquals(FontFamily.Serif, resolveAppFontFamily(context, AppFontPreset.SERIF.id))
        assertEquals(FontFamily.Monospace, resolveAppFontFamily(context, AppFontPreset.MONO.id))
        // No imported file yet: fall back to the built-in fonts rather than a broken family.
        assertNull(resolveAppFontFamily(context, AppFontPreset.CUSTOM.id))
    }

    @Test
    fun `effectiveClockFontPresetId keeps the clock font unless it inherits`() {
        assertEquals(
            ClockFontPreset.JOSEFIN_BOLD.id,
            effectiveClockFontPresetId(ClockFontPreset.JOSEFIN_BOLD.id, AppFontPreset.SERIF.id),
        )
        assertEquals(
            ClockFontPreset.MONO.id,
            effectiveClockFontPresetId(ClockFontPreset.MONO.id, AppFontPreset.SERIF.id),
        )
        assertEquals(
            AppFontPreset.SERIF.id,
            effectiveClockFontPresetId(ClockFontPreset.INHERIT.id, AppFontPreset.SERIF.id),
        )
        // Inheriting with the built-in app font is the clock's historical Josefin Bold look.
        assertEquals(
            ClockFontPreset.JOSEFIN_BOLD.id,
            effectiveClockFontPresetId(ClockFontPreset.INHERIT.id, AppFontPreset.DEFAULT.id),
        )
        assertEquals(
            ClockFontPreset.JOSEFIN_BOLD.id,
            effectiveClockFontPresetId(ClockFontPreset.INHERIT.id, null),
        )
        // Unknown clock id still defaults to Josefin Bold, not to inherit.
        assertEquals(
            ClockFontPreset.JOSEFIN_BOLD.id,
            effectiveClockFontPresetId("unknown", AppFontPreset.SERIF.id),
        )
    }

    @Test
    fun `scaledTypography applies the app font family to every style and keeps base when null`() {
        val plain = scaledTypography(1f)
        assertEquals(OpenLauncherTypography, plain)

        val serif = scaledTypography(1f, FontFamily.Serif)
        assertEquals(FontFamily.Serif, serif.displayLarge.fontFamily)
        assertEquals(FontFamily.Serif, serif.titleMedium.fontFamily)
        assertEquals(FontFamily.Serif, serif.bodyLarge.fontFamily)
        assertEquals(FontFamily.Serif, serif.labelSmall.fontFamily)
        // Sizes are untouched at scale 1.
        assertEquals(OpenLauncherTypography.bodyLarge.fontSize, serif.bodyLarge.fontSize)

        val scaled = scaledTypography(1.5f, FontFamily.Monospace)
        assertEquals(FontFamily.Monospace, scaled.bodyMedium.fontFamily)
        assertEquals(FontFamily.Monospace, scaled.titleLarge.fontFamily)
        assertEquals(OpenLauncherTypography.bodyMedium.fontSize * 1.5f, scaled.bodyMedium.fontSize)
    }

    @Test
    fun `inherit clock preset resolves to Josefin Bold when called directly`() {
        val context = RuntimeEnvironment.getApplication()
        assertEquals(
            ClockFontSpec(JosefinSans, FontWeight.Bold),
            resolveClockFontSpec(context, ClockFontPreset.INHERIT.id),
        )
        assertEquals(ClockFontPreset.INHERIT, ClockFontPreset.fromId("inherit"))
    }
}
