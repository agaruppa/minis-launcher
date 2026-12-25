package io.github.agaruppa.minislauncher.theme

import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import io.github.agaruppa.minislauncher.data.repository.PrefsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking

/**
 * Read-only export of the launcher's colours for the weather app (DESIGN.md §8.2).
 *
 * The weather app is a separate package, so it cannot read the launcher's preferences; it asks
 * this provider instead. Only `query` is answered, and only one row with eleven columns comes
 * out: the scheme id, its polarity, the seven colour columns in `#AARRGGBB` and the
 * text-colour mode.
 * Nothing personal — no app names, no wallpaper, no backup data — and no way to write anything
 * back: `insert`, `update` and `delete` all throw.
 *
 * `content://io.github.agaruppa.minislauncher.theme/v1/theme`
 */
class ThemeExportProvider : ContentProvider() {

    private lateinit var repository: PrefsRepository
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var watcher: Job? = null

    override fun onCreate(): Boolean {
        val context = context ?: return false
        repository = PrefsRepository(context)
        // Tell readers to read again whenever the theme changes; the query is cheap, so the
        // provider never caches the row itself.
        watcher = scope.launch {
            repository.themeSignature.collect { context.contentResolver.notifyChange(URI, null) }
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
        if (!isThemeUri(uri)) return null
        val snapshot = runBlocking { repository.readThemeSnapshot() }
        return MatrixCursor(ThemeSnapshot.COLUMNS.toTypedArray()).apply {
            addRow(snapshot.row(System.currentTimeMillis()))
        }
    }

    override fun getType(uri: Uri): String? =
        if (isThemeUri(uri)) "vnd.android.cursor.item/v1.theme" else null

    /** The theme is read-only: the launcher never accepts a colour from another app. */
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
        scope.cancel()
    }

    private fun isThemeUri(uri: Uri): Boolean =
        uri.authority == AUTHORITY && uri.pathSegments == listOf("v1", "theme")

    companion object {
        const val AUTHORITY = "io.github.agaruppa.minislauncher.theme"
        val URI: Uri = Uri.parse("content://$AUTHORITY/v1/theme")
    }
}
