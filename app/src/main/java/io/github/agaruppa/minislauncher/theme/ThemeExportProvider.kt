package io.github.agaruppa.minislauncher.theme

import android.content.ComponentCallbacks
import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.content.res.Configuration
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.os.ParcelFileDescriptor
import io.github.agaruppa.minislauncher.data.repository.PrefsRepository
import io.github.agaruppa.minislauncher.ui.theme.ColorSchemePreset
import io.github.agaruppa.minislauncher.ui.theme.CustomColorScheme
import io.github.agaruppa.minislauncher.ui.theme.TextColorChoice
import io.github.agaruppa.minislauncher.ui.theme.paletteFor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileNotFoundException
import java.util.concurrent.atomic.AtomicReference

/**
 * Read-only export of the launcher's colours and font for the other apps of the suite
 * (`docs/THEME_CONTRACT.md`).
 *
 * The weather app and SysLine are separate packages, so they cannot read the launcher's
 * preferences; they ask this provider instead. Three paths, one authority:
 *
 * - `v1/theme` — one row of eleven columns: the scheme id, its polarity, the seven colour
 *   columns in `#AARRGGBB` and the text-colour mode.
 * - `v1/font` — one row of four columns: `font_id`, `font_name`, `font_hash` (sha256 of the TTF)
 *   and `updated_at`.
 * - `v1/font/file` — `openFile(uri, "r")` hands out the TTF itself; `system` (or a custom file
 *   that is gone) answers `FileNotFoundException`.
 *
 * Nothing personal — no app names, no wallpaper, no backup data — and no way to write anything
 * back: `insert`, `update` and `delete` all throw, and every mode but `"r"` is refused.
 *
 * The provider never blocks a binder thread on DataStore: [onCreate] starts one collector per
 * exported value, and each collector parks the value it just read in an [AtomicReference] that
 * `query` and `openFile` answer from. Until the very first emission (the first milliseconds of
 * the process) the provider answers the defaults below instead of waiting.
 */
class ThemeExportProvider : ContentProvider() {

    private lateinit var repository: PrefsRepository
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var configurationCallbacks: ComponentCallbacks? = null
    private var watcher: Job? = null
    private var fontWatcher: Job? = null

    /** The theme the launcher paints right now, as last read by the collector. */
    private val theme = AtomicReference<ThemeSnapshot?>(null)

    /** The font the launcher paints right now, with the place its bytes come from. */
    private val font = AtomicReference<ResolvedFont?>(null)

    /**
     * Test seam: a unit test may hand in a repository built on a temporary DataStore file, so
     * the provider is exercised without touching the app's own preferences.
     */
    internal var repositoryProvider: ((Context) -> PrefsRepository)? = null

    /**
     * Test seam for the bundled fonts: Robolectric serves no `res/font` through
     * `openRawResource`, so a unit test may hand in the very same .ttf from the source tree.
     * Production leaves it null and reads the platform raw resource.
     */
    internal var bundledFontOpener: ((Int) -> java.io.InputStream)? = null

    override fun onCreate(): Boolean {
        val context = context ?: return false
        repository = repositoryProvider?.invoke(context) ?: PrefsRepository(context)
        // A day/night switch under a living process arrives here, not in the preferences: the
        // provider's own Resources may still say "day", so the mask is pushed into the repository
        // and the signature (and with it the notification) follows.
        val app = context.applicationContext ?: context
        val callbacks = object : ComponentCallbacks {
            override fun onConfigurationChanged(newConfig: Configuration) {
                repository.updateSystemNightMode(newConfig.uiMode)
            }

            override fun onLowMemory() = Unit
        }
        configurationCallbacks = callbacks
        runCatching { app.registerComponentCallbacks(callbacks) }
        // Tell readers to read again whenever the theme changes. The collector reads the row
        // itself and stores it, so `query` never has to wait for DataStore.
        watcher = scope.launch {
            repository.themeSignature.collect {
                val snapshot = runCatching { repository.readThemeSnapshot() }.getOrNull()
                if (snapshot != null) {
                    theme.set(snapshot)
                    // The row itself and the authority root: a reader that watches everything
                    // re-reads the palette, one that watches the row reads it again.
                    context.contentResolver.notifyChange(URI, null)
                    context.contentResolver.notifyChange(ThemeExportContract.ROOT_URI, null)
                }
            }
        }
        // The same for the font: a preset or an imported file is a change the other apps wait
        // for, and the resolved font (row + bytes) is parked for `query` and `openFile`.
        fontWatcher = scope.launch {
            repository.appFont.collect { (presetId, customName) ->
                val resolved = runCatching {
                    resolveExportedFont(context, presetId, customName, bundledFontOpener)
                }.getOrNull()
                if (resolved != null) {
                    font.set(resolved)
                    ThemeExportContract.notifyFontChanged(context.contentResolver)
                }
            }
        }
        return true
    }

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?,
    ): Cursor? {
        if (isThemeUri(uri)) {
            val snapshot = theme.get() ?: defaultThemeSnapshot(context)
            return MatrixCursor(ThemeSnapshot.COLUMNS.toTypedArray()).apply {
                addRow(snapshot.row(System.currentTimeMillis()))
            }
        }
        if (isFontUri(uri)) {
            val snapshot = font.get()?.snapshot ?: FontSnapshot.SYSTEM
            return MatrixCursor(FontSnapshot.COLUMNS.toTypedArray()).apply {
                addRow(snapshot.row(System.currentTimeMillis()))
            }
        }
        return null
    }

    override fun getType(uri: Uri): String? = when {
        isThemeUri(uri) -> "vnd.android.cursor.item/v1.theme"
        isFontUri(uri) -> "vnd.android.cursor.item/v1.font"
        isFontFileUri(uri) -> "font/ttf"
        else -> null
    }

    /**
     * The font bytes. Only `"r"` is allowed — the launcher never hands out a writable handle to
     * its own font — and only for a font that really is a file: the bundled presets are copied
     * once into `cacheDir/font-export/`, the imported one is opened where it lives.
     */
    override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor? {
        if (!isFontFileUri(uri)) return null
        if (mode != "r") {
            throw SecurityException("Minis Launcher font export is read-only: mode must be \"r\"")
        }
        val context = context ?: throw FileNotFoundException("No provider context")
        val resolved = font.get() ?: ResolvedFont(FontSnapshot.SYSTEM, FontSource.None)
        return when (val source = resolved.source) {
            is FontSource.RawResource -> ParcelFileDescriptor.open(
                exportedResourceFile(context, source.resId, resolved.snapshot.fontHash),
                ParcelFileDescriptor.MODE_READ_ONLY,
            )
            is FontSource.LocalFile -> ParcelFileDescriptor.open(
                source.file,
                ParcelFileDescriptor.MODE_READ_ONLY,
            )
            FontSource.None -> throw FileNotFoundException(
                "The launcher paints the system font; there is no font file to export",
            )
        }
    }

    /** The theme and the font are read-only: the launcher never accepts colours from another app. */
    override fun insert(uri: Uri, values: ContentValues?): Uri? =
        throw UnsupportedOperationException("Minis Launcher theme is read-only")

    override fun update(
        uri: Uri,
        values: ContentValues?,
        selection: String?,
        selectionArgs: Array<out String>?,
    ): Int = throw UnsupportedOperationException("Minis Launcher theme is read-only")

    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int =
        throw UnsupportedOperationException("Minis Launcher theme is read-only")

    override fun shutdown() {
        configurationCallbacks?.let { callbacks ->
            runCatching { (context?.applicationContext ?: context)?.unregisterComponentCallbacks(callbacks) }
        }
        configurationCallbacks = null
        scope.cancel()
    }

    /** The theme as the collector last read it; null until the first emission (tests wait on it). */
    internal val cachedTheme: ThemeSnapshot?
        get() = theme.get()

    /** The font as the collector last resolved it; null until the first emission (tests wait on it). */
    internal val cachedFont: ResolvedFont?
        get() = font.get()

    /**
     * What the provider answers before the first collector emission: the default scheme (Minis)
     * in the system polarity with the automatic ink — the very palette a fresh install paints.
     * Cheap on purpose: no DataStore, no file reads, no wallpaper call.
     */
    private fun defaultThemeSnapshot(context: Context?): ThemeSnapshot {
        val nightMask = context?.resources?.configuration?.uiMode?.and(Configuration.UI_MODE_NIGHT_MASK)
        val dark = nightMask == Configuration.UI_MODE_NIGHT_YES
        val palette = paletteFor(
            preset = ColorSchemePreset.DEFAULT,
            custom = CustomColorScheme.DEFAULT,
            darkTheme = dark,
        )
        return ThemeSnapshot(
            preset = ColorSchemePreset.DEFAULT.id,
            dark = palette.isDark,
            palette = palette,
            textColorMode = TextColorChoice.AUTO.id,
        )
    }

    /** Cache file a bundled preset is copied to, keyed by content hash so APK updates never serve stale bytes. */
    @Synchronized
    private fun exportedResourceFile(context: Context, resId: Int, fontHash: String): File {
        val dir = File(context.cacheDir, "font-export").apply { mkdirs() }
        val key = fontHash.takeIf { it.isNotBlank() } ?: "res_$resId"
        val target = File(dir, "font_$key.ttf")
        if (target.isFile && target.length() > 0L) return target
        val temp = File(dir, "font_$key.ttf.tmp")
        val stream = bundledFontOpener?.invoke(resId) ?: context.resources.openRawResource(resId)
        stream.use { input ->
            temp.outputStream().use { output -> input.copyTo(output) }
        }
        if (!temp.renameTo(target)) {
            temp.copyTo(target, overwrite = true)
            temp.delete()
        }
        return target
    }

    private fun isThemeUri(uri: Uri): Boolean =
        uri.authority == AUTHORITY && uri.pathSegments == listOf("v1", "theme")

    private fun isFontUri(uri: Uri): Boolean =
        uri.authority == AUTHORITY && uri.pathSegments == listOf("v1", "font")

    private fun isFontFileUri(uri: Uri): Boolean =
        uri.authority == AUTHORITY && uri.pathSegments == listOf("v1", "font", "file")

    companion object {
        const val AUTHORITY = ThemeExportContract.AUTHORITY
        val URI: Uri = ThemeExportContract.THEME_URI
        val FONT_URI: Uri = ThemeExportContract.FONT_URI
        val FONT_FILE_URI: Uri = ThemeExportContract.FONT_FILE_URI

    }
}
