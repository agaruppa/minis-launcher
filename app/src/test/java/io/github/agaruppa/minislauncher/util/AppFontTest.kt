package io.github.agaruppa.minislauncher.util

import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import io.github.agaruppa.minislauncher.ui.theme.AtkinsonHyperlegible
import io.github.agaruppa.minislauncher.ui.theme.Inter
import io.github.agaruppa.minislauncher.ui.theme.JosefinSans
import io.github.agaruppa.minislauncher.ui.theme.Jost
import io.github.agaruppa.minislauncher.ui.theme.Literata
import io.github.agaruppa.minislauncher.ui.theme.OpenLauncherTypography
import io.github.agaruppa.minislauncher.ui.theme.Poppins
import io.github.agaruppa.minislauncher.ui.theme.scaledTypography
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class AppFontTest {

    @Test
    fun `fromId resolves the modern presets and defaults to Inter`() {
        assertEquals(AppFontPreset.INTER, AppFontPreset.fromId("inter"))
        assertEquals(AppFontPreset.JOST, AppFontPreset.fromId("jost"))
        assertEquals(AppFontPreset.POPPINS, AppFontPreset.fromId("poppins"))
        assertEquals(AppFontPreset.LITERATA, AppFontPreset.fromId("literata"))
        assertEquals(AppFontPreset.ATKINSON, AppFontPreset.fromId("atkinson"))
        assertEquals(AppFontPreset.SYSTEM, AppFontPreset.fromId("system"))
        assertEquals(AppFontPreset.CUSTOM, AppFontPreset.fromId("custom"))
        assertEquals("inter", AppFontPreset.DEFAULT.id)
        assertEquals(AppFontPreset.INTER, AppFontPreset.DEFAULT)
    }

    @Test
    fun `ids that shipped before the modern fonts fall back to Inter`() {
        listOf("default", "josefin_bold", "josefin_light", "work_sans", "serif", "mono", "missing", "")
            .forEach { legacy -> assertEquals(AppFontPreset.INTER, AppFontPreset.fromId(legacy)) }
        assertEquals(AppFontPreset.INTER, AppFontPreset.fromId(null))
    }

    @Test
    fun `every bundled preset has a font file and only system and custom do not`() {
        assertEquals(
            setOf(
                AppFontPreset.INTER,
                AppFontPreset.JOST,
                AppFontPreset.POPPINS,
                AppFontPreset.LITERATA,
                AppFontPreset.ATKINSON,
            ),
            AppFontPreset.entries.filter { appFontResourceId(it) != null }.toSet(),
        )
        assertNull(appFontResourceId(AppFontPreset.SYSTEM))
        assertNull(appFontResourceId(AppFontPreset.CUSTOM))
    }

    @Test
    fun `bundled app fonts are not clock presets so the app font path owns them`() {
        AppFontPreset.entries
            .filter { it != AppFontPreset.CUSTOM && it != AppFontPreset.SYSTEM }
            .forEach { preset ->
                assertEquals(preset, appFontPresetOrNull(preset.id))
                // A clock preset id never collides with an app font id.
                assertEquals(null, ClockFontPreset.entries.firstOrNull { it.id == preset.id })
            }
        assertNull(appFontPresetOrNull("josefin_bold"))
        assertNull(appFontPresetOrNull(null))
    }

    @Test
    fun `resolveAppFontFamily maps every preset to its family`() {
        val context = RuntimeEnvironment.getApplication()
        customFontFile(context).delete()

        assertEquals(Inter, resolveAppFontFamily(context, AppFontPreset.INTER.id))
        assertEquals(Jost, resolveAppFontFamily(context, AppFontPreset.JOST.id))
        assertEquals(Poppins, resolveAppFontFamily(context, AppFontPreset.POPPINS.id))
        assertEquals(Literata, resolveAppFontFamily(context, AppFontPreset.LITERATA.id))
        assertEquals(AtkinsonHyperlegible, resolveAppFontFamily(context, AppFontPreset.ATKINSON.id))
        assertEquals(FontFamily.Default, resolveAppFontFamily(context, AppFontPreset.SYSTEM.id))
        // Unknown and missing ids land on Inter, never on a broken family.
        assertEquals(Inter, resolveAppFontFamily(context, "missing"))
        assertEquals(Inter, resolveAppFontFamily(context, null))
        // No imported file yet: fall back to Inter rather than a broken family.
        assertEquals(Inter, resolveAppFontFamily(context, AppFontPreset.CUSTOM.id))
    }

    @Test
    fun `effectiveClockFontPresetId keeps the clock font unless it inherits`() {
        assertEquals(
            ClockFontPreset.JOSEFIN_BOLD.id,
            effectiveClockFontPresetId(ClockFontPreset.JOSEFIN_BOLD.id, AppFontPreset.LITERATA.id),
        )
        assertEquals(
            ClockFontPreset.MONO.id,
            effectiveClockFontPresetId(ClockFontPreset.MONO.id, AppFontPreset.LITERATA.id),
        )
        assertEquals(
            AppFontPreset.LITERATA.id,
            effectiveClockFontPresetId(ClockFontPreset.INHERIT.id, AppFontPreset.LITERATA.id),
        )
        assertEquals(
            AppFontPreset.INTER.id,
            effectiveClockFontPresetId(ClockFontPreset.INHERIT.id, AppFontPreset.DEFAULT.id),
        )
        assertEquals(
            AppFontPreset.INTER.id,
            effectiveClockFontPresetId(ClockFontPreset.INHERIT.id, null),
        )
        // An imported app font is the clock's own custom file.
        assertEquals(
            ClockFontPreset.CUSTOM.id,
            effectiveClockFontPresetId(ClockFontPreset.INHERIT.id, AppFontPreset.CUSTOM.id),
        )
        // Unknown clock id still defaults to Josefin Bold, not to inherit.
        assertEquals(
            ClockFontPreset.JOSEFIN_BOLD.id,
            effectiveClockFontPresetId("unknown", AppFontPreset.LITERATA.id),
        )
    }

    @Test
    fun `an inheriting clock resolves an app font id to that family`() {
        val context = RuntimeEnvironment.getApplication()
        val inherited = effectiveClockFontPresetId(ClockFontPreset.INHERIT.id, AppFontPreset.JOST.id)

        assertEquals(ClockFontSpec(Jost, FontWeight.Bold), resolveClockFontSpec(context, inherited))
        assertEquals(
            ClockFontSpec(Poppins, FontWeight.Bold),
            resolveClockFontSpec(context, AppFontPreset.POPPINS.id),
        )
        assertEquals(
            ClockFontSpec(FontFamily.Default, FontWeight.Bold),
            resolveClockFontSpec(context, AppFontPreset.SYSTEM.id),
        )
        assertNotNull(resolveClockFontSpec(context, AppFontPreset.INTER.id))
    }

    @Test
    fun `scaledTypography applies the app font family to every style and keeps base when null`() {
        val plain = scaledTypography(1f)
        assertEquals(OpenLauncherTypography, plain)

        val inter = scaledTypography(1f, Inter)
        assertEquals(Inter, inter.displayLarge.fontFamily)
        assertEquals(Inter, inter.titleMedium.fontFamily)
        assertEquals(Inter, inter.bodyLarge.fontFamily)
        assertEquals(Inter, inter.labelSmall.fontFamily)
        // Sizes are untouched at scale 1.
        assertEquals(OpenLauncherTypography.bodyLarge.fontSize, inter.bodyLarge.fontSize)

        val scaled = scaledTypography(1.5f, Literata)
        assertEquals(Literata, scaled.bodyMedium.fontFamily)
        assertEquals(Literata, scaled.titleLarge.fontFamily)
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
