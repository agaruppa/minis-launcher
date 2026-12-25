package io.github.agaruppa.minislauncher.theme

import android.app.Application
import android.content.Context
import android.content.res.Configuration
import android.net.Uri
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import io.github.agaruppa.minislauncher.data.repository.PrefsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.android.controller.ContentProviderController

/**
 * The provider answers `query` on `/v1/theme` with one row of eleven columns and refuses every
 * write, so the weather app can only ever read the colours. It also has to tell the readers when
 * the system flips day to night on its own: the owner keeps the launcher on "follow the system",
 * so nothing is written to the prefs and the configuration change is the only signal there is.
 */
@RunWith(RobolectricTestRunner::class)
class ThemeExportProviderTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    /** Typed as the Application: `onConfigurationChanged` is what the provider listens to. */
    private val app: Application = RuntimeEnvironment.getApplication()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @After
    fun tearDown() {
        scope.cancel()
    }

    private fun repository(): PrefsRepository {
        val file = tempFolder.newFile("theme_prefs_${System.nanoTime()}.preferences_pb")
        return PrefsRepository(
            PreferenceDataStoreFactory.create(scope = scope, produceFile = { file }),
            app,
        )
    }

    private fun provider(repo: PrefsRepository = repository()): ThemeExportProvider =
        ContentProviderController.of(ThemeExportProvider().apply { repositoryProvider = { repo } })
            .create(ThemeExportProvider.AUTHORITY)
            .get()

    /** The system configuration the phone hands the launcher when night falls. */
    private fun nightConfiguration(night: Int): Configuration =
        Configuration(app.resources.configuration).apply {
            uiMode = (uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or night
        }

    /** The provider notifies from a background coroutine, so a test has to wait for it. */
    private fun await(timeoutMs: Long = 10_000, condition: () -> Boolean) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            if (condition()) return
            Thread.sleep(20)
        }
        fail("The condition was not met within ${timeoutMs}ms")
    }

    /**
     * The provider answers `query` from the snapshot its collector parks, never by blocking on
     * DataStore: let the first emission arrive before reading the row.
     */
    private fun awaitTheme(provider: ThemeExportProvider) {
        await { provider.cachedTheme != null }
    }

    @Test
    fun `query returns the eleven column row`() {
        val provider = provider()
        awaitTheme(provider)
        val cursor = provider.query(ThemeExportProvider.URI, null, null, null, null)
        assertNotNull(cursor)
        cursor!!
        assertEquals(ThemeSnapshot.COLUMNS, cursor.columnNames.toList())
        assertEquals(11, cursor.columnCount)
        assertTrue(cursor.moveToFirst())
        assertEquals(1, cursor.count)
        assertEquals("vnd.android.cursor.item/v1.theme", provider.getType(ThemeExportProvider.URI))
        provider.shutdown()
    }

    @Test
    fun `query never blocks on the preferences and answers a default row first`() {
        // No onCreate: no collector, no repository, no DataStore — the provider must still answer
        // a complete row instead of waiting or throwing.
        val provider = ThemeExportProvider()
        val cursor = provider.query(ThemeExportProvider.URI, null, null, null, null)
        assertNotNull(cursor)
        cursor!!
        assertEquals(ThemeSnapshot.COLUMNS, cursor.columnNames.toList())
        assertTrue(cursor.moveToFirst())
        assertEquals("minis", cursor.getString(cursor.getColumnIndexOrThrow("preset")))
        assertEquals("auto", cursor.getString(cursor.getColumnIndexOrThrow("textColorMode")))
        assertTrue(cursor.getString(cursor.getColumnIndexOrThrow("background"))!!.startsWith("#"))
        cursor.close()

        val font = provider.query(ThemeExportContract.FONT_URI, null, null, null, null)
        assertNotNull(font)
        font!!
        assertTrue(font.moveToFirst())
        assertEquals("system", font.getString(font.getColumnIndexOrThrow("font_id")))
        assertEquals("", font.getString(font.getColumnIndexOrThrow("font_hash")))
        font.close()
    }

    @Test
    fun `another path is not answered`() {
        val provider = provider()
        val other = Uri.parse("content://${ThemeExportProvider.AUTHORITY}/v1/other")
        assertNull(provider.query(other, null, null, null, null))
        assertNull(provider.getType(other))
        provider.shutdown()
    }

    @Test
    fun `the theme is read only`() {
        val provider = provider()
        assertThrows(UnsupportedOperationException::class.java) {
            provider.insert(ThemeExportProvider.URI, null)
        }
        assertThrows(UnsupportedOperationException::class.java) {
            provider.update(ThemeExportProvider.URI, null, null, null)
        }
        assertThrows(UnsupportedOperationException::class.java) {
            provider.delete(ThemeExportProvider.URI, null, null)
        }
        provider.shutdown()
    }

    @Test
    @Suppress("DEPRECATION") // ShadowContentResolver.notifiedUris is the only window on notifyChange.
    fun `a day to night switch of the system notifies the theme readers`() {
        val provider = provider()
        val resolver = app.contentResolver
        fun notified(): List<Uri> = shadowOf(resolver).notifiedUris.map { it.uri }

        // The watcher emits once when it starts; let that one out before counting.
        await { notified().isNotEmpty() }
        val before = notified().size

        // Night falls: no preference is written, only the system configuration changes, and the
        // provider's own Resources still say "day" — the ComponentCallbacks is what sees it.
        app.onConfigurationChanged(nightConfiguration(Configuration.UI_MODE_NIGHT_YES))
        await { notified().drop(before).contains(ThemeExportContract.THEME_URI) }
        val afterNight = notified().drop(before)
        assertTrue(afterNight.contains(ThemeExportContract.ROOT_URI))

        // The row a reader asks for next is already the night palette.
        val cursor = provider.query(ThemeExportProvider.URI, null, null, null, null)
        assertNotNull(cursor)
        cursor!!
        assertTrue(cursor.moveToFirst())
        assertEquals(1, cursor.getInt(cursor.getColumnIndexOrThrow("dark")))
        cursor.close()

        // And the morning switch is a change of its own.
        val beforeDay = notified().size
        app.onConfigurationChanged(nightConfiguration(Configuration.UI_MODE_NIGHT_NO))
        await { notified().drop(beforeDay).contains(ThemeExportContract.THEME_URI) }
        val cursorDay = provider.query(ThemeExportProvider.URI, null, null, null, null)
        assertNotNull(cursorDay)
        cursorDay!!
        assertTrue(cursorDay.moveToFirst())
        assertEquals(0, cursorDay.getInt(cursorDay.getColumnIndexOrThrow("dark")))
        cursorDay.close()
        provider.shutdown()
    }
}
