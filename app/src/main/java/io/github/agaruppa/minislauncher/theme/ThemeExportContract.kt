package io.github.agaruppa.minislauncher.theme

import android.content.ContentResolver
import android.net.Uri

/**
 * The public, read-only contract of the launcher's theme export: one authority, three paths.
 *
 * - `v1/theme` — one row of eleven columns with the colours painted right now.
 * - `v1/font` — one row of four columns with the launcher-wide font: its id, its name and the
 *   sha256 of the TTF that is painted.
 * - `v1/font/file` — `openFile()` on the TTF itself, so another app (Minis Weather, SysLine) can
 *   paint with the very font the launcher uses.
 *
 * Every URI is served by [ThemeExportProvider], which the manifest exports without a permission
 * (the same model the colour export has always had): any app on the phone may read, nothing may
 * write.
 */
object ThemeExportContract {

    const val AUTHORITY = "io.github.agaruppa.minislauncher.theme"

    /** The whole authority: a change here means "read everything again". */
    val ROOT_URI: Uri = Uri.parse("content://$AUTHORITY")

    /** The eleven colour columns. */
    val THEME_URI: Uri = Uri.parse("content://$AUTHORITY/v1/theme")

    /** The four font columns. */
    val FONT_URI: Uri = Uri.parse("content://$AUTHORITY/v1/font")

    /** The TTF of the current font, through `openFile()`. */
    val FONT_FILE_URI: Uri = Uri.parse("content://$AUTHORITY/v1/font/file")

    /**
     * Tells every reader that the launcher-wide font changed: the general authority, the font
     * row and the font file. Called wherever the font is written (`setAppFont`, a re-import of
     * the custom file) and from the provider's own watcher.
     */
    fun notifyFontChanged(resolver: ContentResolver) {
        resolver.notifyChange(ROOT_URI, null)
        resolver.notifyChange(FONT_URI, null)
        resolver.notifyChange(FONT_FILE_URI, null)
    }
}
