package io.github.agaruppa.minislauncher.theme

import android.content.Context
import android.net.Uri
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import io.github.agaruppa.minislauncher.R
import io.github.agaruppa.minislauncher.data.repository.PrefsRepository
import io.github.agaruppa.minislauncher.util.AppFontPreset
import io.github.agaruppa.minislauncher.util.customFontFile
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.Shadows.shadowOf
import org.robolectric.android.controller.ContentProviderController
import java.io.File
import java.io.FileInputStream
import java.io.FileNotFoundException

/**
 * The font half of the theme export: the row on `v1/font`, the TTF on `v1/font/file` and the
 * notification the other apps wait for. The expected hash is always taken from the .ttf on disk,
 * never from the provider itself, so the test would catch a wrong resource or a re-encoded file.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class FontExportProviderTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private val app: Context = RuntimeEnvironment.getApplication()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @After
    fun tearDown() {
        scope.cancel()
    }

    private fun repository(): PrefsRepository {
        val file = tempFolder.newFile("font_prefs_${System.nanoTime()}.preferences_pb")
        return PrefsRepository(
            PreferenceDataStoreFactory.create(scope = scope, produceFile = { file }),
            app,
        )
    }

    private fun provider(repo: PrefsRepository): ThemeExportProvider {
        val provider = ThemeExportProvider()
        provider.repositoryProvider = { repo }
        // Robolectric serves no res/font through openRawResource: hand in the same .ttf from
        // the source tree, mapped through the very resource id the launcher uses.
        provider.bundledFontOpener = { resId -> FileInputStream(fileForFontResource(resId)) }
        return ContentProviderController.of(provider)
            .create(ThemeExportContract.AUTHORITY)
            .get()
    }

    /**
     * Waits until the provider's font collector has caught up with the repository: the provider
     * answers `query` from a snapshot the collector parks, so a test must let it arrive instead
     * of reading the value the previous test left behind.
     */
    private fun awaitFont(provider: ThemeExportProvider, repo: PrefsRepository) {
        val expected = runBlocking {
            val (preset, name) = repo.readAppFont()
            resolveExportedFont(app, preset, name) { resId ->
                FileInputStream(fileForFontResource(resId))
            }.snapshot
        }
        val deadline = System.currentTimeMillis() + 5_000L
        while (System.currentTimeMillis() < deadline) {
            if (provider.cachedFont?.snapshot == expected) return
            Thread.sleep(10)
        }
        error("the font collector never reported $expected (still ${provider.cachedFont})")
    }

    private fun row(provider: ThemeExportProvider, repo: PrefsRepository): Map<String, Any?> {
        awaitFont(provider, repo)
        val cursor = provider.query(ThemeExportContract.FONT_URI, null, null, null, null)
        assertNotNull(cursor)
        cursor!!
        assertEquals(FontSnapshot.COLUMNS, cursor.columnNames.toList())
        assertEquals(4, cursor.columnCount)
        assertTrue(cursor.moveToFirst())
        assertEquals(1, cursor.count)
        val values = FontSnapshot.COLUMNS.indices.associate { cursor.getColumnName(it) to cursor.getString(it) }
        cursor.close()
        return values
    }

    /** The bundled .ttf as it sits in the source tree, the reference for every hash below. */
    private fun bundledFont(name: String): File {
        val candidates = listOf(
            File("src/main/res/font/$name"),
            File("app/src/main/res/font/$name"),
        )
        return candidates.firstOrNull { it.isFile }
            ?: error("bundled font $name not found in ${candidates.joinToString()}")
    }

    /**
     * The .ttf behind a bundled font resource id: the test reads the same file the launcher
     * ships, through the same id [appFontResourceId] hands the provider. An unknown id fails
     * the test instead of silently falling back to the system font.
     */
    private fun fileForFontResource(resId: Int): File = when (resId) {
        R.font.inter -> bundledFont("inter.ttf")
        R.font.jost -> bundledFont("jost.ttf")
        R.font.poppins -> bundledFont("poppins.ttf")
        R.font.literata -> bundledFont("literata.ttf")
        R.font.atkinson_hyperlegible -> bundledFont("atkinson_hyperlegible.ttf")
        else -> error("unexpected bundled font resource id $resId")
    }

    private fun sha256Of(file: File): String = FileInputStream(file).use { sha256(it) }

    private fun installCustomFont(name: String = "jost.ttf"): File {
        val target = customFontFile(app)
        bundledFont(name).copyTo(target, overwrite = true)
        return target
    }

    @Test
    fun `a preset row carries the id, the label and the sha256 of the bundled ttf`() {
        val repo = repository()
        val provider = provider(repo)
        runBlocking { repo.setAppFont(AppFontPreset.POPPINS.id) }

        val row = row(provider, repo)
        assertEquals("poppins", row["font_id"])
        assertEquals("Poppins", row["font_name"])
        assertEquals(sha256Of(bundledFont("poppins.ttf")), row["font_hash"])
        assertEquals(64, (row["font_hash"] as String).length)
        assertTrue((row["updated_at"] as String).toLong() > 0L)
        assertEquals("vnd.android.cursor.item/v1.font", provider.getType(ThemeExportContract.FONT_URI))
        provider.shutdown()
    }

    @Test
    fun `the default font is Inter and its hash matches the bundled file`() {
        val repo = repository()
        val provider = provider(repo)

        val row = row(provider, repo)
        assertEquals("inter", row["font_id"])
        assertEquals("Inter", row["font_name"])
        assertEquals(sha256Of(bundledFont("inter.ttf")), row["font_hash"])
        provider.shutdown()
    }

    @Test
    fun `the system font has an empty hash and no file to open`() {
        val repo = repository()
        val provider = provider(repo)
        runBlocking { repo.setAppFont(AppFontPreset.SYSTEM.id) }

        val row = row(provider, repo)
        assertEquals("system", row["font_id"])
        assertEquals("System", row["font_name"])
        assertEquals("", row["font_hash"])
        awaitFont(provider, repo)
        assertThrows(FileNotFoundException::class.java) {
            provider.openFile(ThemeExportContract.FONT_FILE_URI, "r")
        }
        provider.shutdown()
    }

    @Test
    fun `a custom font reports its display name and the hash of the imported file`() {
        val repo = repository()
        val provider = provider(repo)
        val file = installCustomFont()
        runBlocking { repo.setAppFont(AppFontPreset.CUSTOM.id, "  My Font.ttf  ") }

        val row = row(provider, repo)
        assertEquals("custom", row["font_id"])
        assertEquals("My Font.ttf", row["font_name"])
        assertEquals(sha256Of(file), row["font_hash"])
        provider.shutdown()
    }

    @Test
    fun `a custom font without a display name falls back to the file name`() {
        val repo = repository()
        val provider = provider(repo)
        installCustomFont()
        runBlocking { repo.setAppFont(AppFontPreset.CUSTOM.id) }

        val row = row(provider, repo)
        assertEquals("custom", row["font_id"])
        assertEquals("custom_clock_font.ttf", row["font_name"])
        provider.shutdown()
    }

    @Test
    fun `a missing custom file reads as the system font instead of crashing`() {
        val repo = repository()
        val provider = provider(repo)
        runBlocking { repo.setAppFont(AppFontPreset.CUSTOM.id, "Gone.ttf") }
        customFontFile(app).delete()

        val row = row(provider, repo)
        assertEquals("system", row["font_id"])
        assertEquals("System", row["font_name"])
        assertEquals("", row["font_hash"])
        awaitFont(provider, repo)
        assertThrows(FileNotFoundException::class.java) {
            provider.openFile(ThemeExportContract.FONT_FILE_URI, "r")
        }
        provider.shutdown()
    }

    @Test
    fun `a custom file that is not a font reads as the system font`() {
        val repo = repository()
        val provider = provider(repo)
        customFontFile(app).writeText("not a font at all, just text")
        runBlocking { repo.setAppFont(AppFontPreset.CUSTOM.id, "Broken.ttf") }

        val row = row(provider, repo)
        assertEquals("system", row["font_id"])
        assertEquals("", row["font_hash"])
        awaitFont(provider, repo)
        assertThrows(FileNotFoundException::class.java) {
            provider.openFile(ThemeExportContract.FONT_FILE_URI, "r")
        }
        provider.shutdown()
    }

    @Test
    fun `openFile hands out the bytes of the bundled preset`() {
        val repo = repository()
        val provider = provider(repo)
        runBlocking { repo.setAppFont(AppFontPreset.ATKINSON.id) }
        val expected = sha256Of(bundledFont("atkinson_hyperlegible.ttf"))
        awaitFont(provider, repo)

        val pfd = provider.openFile(ThemeExportContract.FONT_FILE_URI, "r")
        assertNotNull(pfd)
        val bytes = pfd!!.use { sha256(FileInputStream(it.fileDescriptor)) }
        assertEquals(expected, bytes)
        assertEquals(row(provider, repo)["font_hash"], bytes)
        assertEquals("font/ttf", provider.getType(ThemeExportContract.FONT_FILE_URI))
        provider.shutdown()
    }

    @Test
    fun `openFile hands out the bytes of the custom file`() {
        val repo = repository()
        val provider = provider(repo)
        val file = installCustomFont("literata.ttf")
        runBlocking { repo.setAppFont(AppFontPreset.CUSTOM.id, "Literata.ttf") }
        awaitFont(provider, repo)

        val pfd = provider.openFile(ThemeExportContract.FONT_FILE_URI, "r")
        assertNotNull(pfd)
        val bytes = pfd!!.use { sha256(FileInputStream(it.fileDescriptor)) }
        assertEquals(sha256Of(file), bytes)
        assertEquals(row(provider, repo)["font_hash"], bytes)
        provider.shutdown()
    }

    @Test
    fun `only the read mode is allowed on the font file`() {
        val repo = repository()
        val provider = provider(repo)
        runBlocking { repo.setAppFont(AppFontPreset.JOST.id) }
        awaitFont(provider, repo)

        listOf("w", "rw", "wt", "rwt", "").forEach { mode ->
            assertThrows(SecurityException::class.java) {
                provider.openFile(ThemeExportContract.FONT_FILE_URI, mode)
            }
        }
        provider.shutdown()
    }

    @Test
    fun `the font provider answers nothing else and accepts no writes`() {
        val provider = provider(repository())
        assertNull(provider.query(ThemeExportContract.FONT_FILE_URI, null, null, null, null))
        assertNull(provider.query(Uri.parse("content://${ThemeExportContract.AUTHORITY}/v1/other"), null, null, null, null))
        assertNull(provider.openFile(ThemeExportContract.FONT_URI, "r"))
        assertNull(provider.openFile(Uri.parse("content://${ThemeExportContract.AUTHORITY}/v1/other"), "r"))
        assertThrows(UnsupportedOperationException::class.java) {
            provider.insert(ThemeExportContract.FONT_URI, null)
        }
        assertThrows(UnsupportedOperationException::class.java) {
            provider.update(ThemeExportContract.FONT_URI, null, null, null)
        }
        assertThrows(UnsupportedOperationException::class.java) {
            provider.delete(ThemeExportContract.FONT_URI, null, null)
        }
        provider.shutdown()
    }

    @Test
    @Suppress("DEPRECATION") // ShadowContentResolver.notifiedUris is the only window on notifyChange.
    fun `changing the font notifies the readers`() {
        val repo = repository()
        val resolver = app.contentResolver
        fun notified(): List<Uri> = shadowOf(resolver).notifiedUris.map { it.uri }

        val before = notified().size
        runBlocking { repo.setAppFont(AppFontPreset.JOST.id) }
        val afterPreset = notified().drop(before)
        assertTrue(afterPreset.contains(ThemeExportContract.FONT_URI))
        assertTrue(afterPreset.contains(ThemeExportContract.ROOT_URI))
        assertTrue(afterPreset.contains(ThemeExportContract.FONT_FILE_URI))

        // An imported file is a change of its own, even when the preset stays "custom".
        val beforeCustom = notified().size
        installCustomFont()
        runBlocking { repo.setAppFont(AppFontPreset.CUSTOM.id, "My Font.ttf") }
        assertTrue(notified().drop(beforeCustom).contains(ThemeExportContract.FONT_URI))

        // And so is the reset back to the system typeface.
        val beforeSystem = notified().size
        runBlocking { repo.setAppFont(AppFontPreset.SYSTEM.id) }
        assertTrue(notified().drop(beforeSystem).contains(ThemeExportContract.FONT_URI))
    }
}
