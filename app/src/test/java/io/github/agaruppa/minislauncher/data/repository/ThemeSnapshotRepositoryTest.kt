package io.github.agaruppa.minislauncher.data.repository

import androidx.compose.ui.graphics.Color
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import io.github.agaruppa.minislauncher.theme.ThemeSnapshot
import io.github.agaruppa.minislauncher.ui.theme.ColorSchemePreset
import io.github.agaruppa.minislauncher.ui.theme.TEXT_COLOR_LIGHT_HEX
import io.github.agaruppa.minislauncher.ui.theme.TextColorChoice
import io.github.agaruppa.minislauncher.ui.theme.parseHexColor
import io.github.agaruppa.minislauncher.util.ThemeMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * What the read-only theme provider reads out of the prefs: the resolved scheme, the polarity
 * and the text colour. Built without a context, so the system night mode counts as light.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class ThemeSnapshotRepositoryTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private fun createRepo(scope: CoroutineScope): PrefsRepository {
        val file = tempFolder.newFile("theme_prefs_${System.nanoTime()}.preferences_pb")
        return PrefsRepository(PreferenceDataStoreFactory.create(scope = scope, produceFile = { file }))
    }

    @Test
    fun `snapshot follows the stored scheme, polarity and text colour`() =
        runTest(UnconfinedTestDispatcher()) {
            val repo = createRepo(backgroundScope)

            // Defaults: theme mode "system", the Minis scheme, no text colour of its own.
            val initial = repo.readThemeSnapshot()
            assertEquals(ColorSchemePreset.MINIS.id, initial.preset)
            assertFalse(initial.dark)
            assertEquals("auto", initial.textColorMode)

            repo.setColorScheme(ColorSchemePreset.GRAPHITE.id)
            repo.setThemeMode(ThemeMode.DARK)
            val night = repo.readThemeSnapshot()
            assertEquals(ColorSchemePreset.GRAPHITE.id, night.preset)
            assertTrue(night.dark)
            assertEquals("auto", night.textColorMode)

            repo.setTextColor("light")
            val light = repo.readThemeSnapshot()
            assertEquals("light", light.textColorMode)
            assertEquals(parseHexColor(TEXT_COLOR_LIGHT_HEX), light.palette.onSurface)

            repo.setTextColor("#7CC4E8")
            val own = repo.readThemeSnapshot()
            assertEquals("custom", own.textColorMode)
            assertEquals(Color(0xFF7CC4E8), own.palette.onSurface)
            assertEquals(Color(0xFF7CC4E8), own.palette.onBackground)

            // A value this build cannot read falls back to auto, never to a broken colour.
            repo.setTextColor("not a colour")
            assertEquals("auto", repo.readThemeSnapshot().textColorMode)
        }

    @Test
    fun `custom scheme with a light background reads as light under the night theme`() =
        runTest(UnconfinedTestDispatcher()) {
            val repo = createRepo(backgroundScope)
            repo.setColorScheme(ColorSchemePreset.CUSTOM.id)
            repo.setThemeMode(ThemeMode.DARK)
            repo.setCustomColorScheme("#FBF7F2", "#2C6E9B")

            val snapshot = repo.readThemeSnapshot()
            assertEquals(ColorSchemePreset.CUSTOM.id, snapshot.preset)
            assertFalse(snapshot.palette.isDark)
            assertFalse(snapshot.dark)
            assertEquals(0, snapshot.row(updatedAt = 1L)[1])
        }

    @Test
    fun `the reset path puts the text colour back to auto`() =
        runTest(UnconfinedTestDispatcher()) {
            val repo = createRepo(backgroundScope)
            repo.setTextColor("#AABBCC")
            assertEquals("custom", repo.readThemeSnapshot().textColorMode)

            // What "Reset all colors" writes to the text colour.
            repo.setTextColor(TextColorChoice.AUTO.id)
            assertEquals("auto", repo.homePrefs.first().textColor)
            assertEquals("auto", repo.readThemeSnapshot().textColorMode)
        }

    @Test
    fun `homePrefs carries the text colour and the theme signature notices it`() =
        runTest(UnconfinedTestDispatcher()) {
            val repo = createRepo(backgroundScope)
            assertEquals("auto", repo.homePrefs.first().textColor)
            val before = repo.themeSignature.first()

            repo.setTextColor("#AABBCC")
            assertEquals("#AABBCC", repo.homePrefs.first().textColor)
            val after = repo.themeSignature.first()
            assertNotEquals(before, after)
        }

    @Test
    fun `the snapshot row is the eleven column contract`() =
        runTest(UnconfinedTestDispatcher()) {
            val repo = createRepo(backgroundScope)
            repo.setTextColor("#AABBCC")
            val snapshot = repo.readThemeSnapshot()
            val row = snapshot.row(updatedAt = 42L)
            assertEquals(ThemeSnapshot.COLUMNS.size, row.size)
            assertEquals(11, row.size)
            assertEquals("custom", row[9])
            assertEquals(42L, row[10])
            assertEquals("#FFAABBCC", row[8])
        }
}
