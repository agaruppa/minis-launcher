package io.github.agaruppa.minislauncher.theme

import android.annotation.SuppressLint
import android.content.Context
import androidx.annotation.FontRes
import androidx.compose.runtime.Immutable
import io.github.agaruppa.minislauncher.util.AppFontPreset
import io.github.agaruppa.minislauncher.util.MAX_CUSTOM_FONT_BYTES
import io.github.agaruppa.minislauncher.util.appFontResourceId
import io.github.agaruppa.minislauncher.util.customFontFile
import java.io.File
import java.io.FileInputStream
import java.io.InputStream
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap

/**
 * One row of the read-only font export: the launcher-wide font the owner picked, as an id, a
 * human name and the sha256 of the TTF bytes that are really painted.
 *
 * The hash lets a reader cache the file: same hash, same font, no need to open the stream again.
 * A `system` font has no file of its own, so its hash is an empty string and
 * `v1/font/file` answers `FileNotFoundException`.
 */
@Immutable
data class FontSnapshot(
    /** Preset id: `inter`, `jost`, `poppins`, `literata`, `atkinson`, `system` or `custom`. */
    val fontId: String,
    /** Human-readable name: the preset label, the imported file name, or `System`. */
    val fontName: String,
    /** Lower-case hex sha256 of the TTF, or an empty string for [SYSTEM_ID]. */
    val fontHash: String,
) {
    /** The row as the provider hands it out; [updatedAt] is the moment of the query. */
    fun row(updatedAt: Long): Array<Any> = arrayOf(fontId, fontName, fontHash, updatedAt)

    companion object {
        const val SYSTEM_ID = "system"
        const val SYSTEM_NAME = "System"

        /** What the export answers when the launcher paints the platform typeface. */
        val SYSTEM = FontSnapshot(SYSTEM_ID, SYSTEM_NAME, "")

        /** Column names, in the order [row] fills them. */
        val COLUMNS: List<String> = listOf("font_id", "font_name", "font_hash", "updated_at")
    }
}

/** Where the bytes behind a [FontSnapshot] live. */
sealed interface FontSource {
    /** A bundled OFL family, read through `openRawResource` and cached in `cacheDir`. */
    data class RawResource(@FontRes val resId: Int) : FontSource

    /** The .ttf/.otf the owner imported; shared with the clock font. */
    data class LocalFile(val file: File) : FontSource

    /** The platform typeface: nothing to hand out. */
    data object None : FontSource
}

/** The font the launcher paints right now, plus the place its bytes come from. */
data class ResolvedFont(val snapshot: FontSnapshot, val source: FontSource)

/**
 * Opens the bytes of a bundled font by its resource id. Production reads the platform raw
 * resource; a unit test (Robolectric does not serve `res/font` through `openRawResource`) may
 * hand in the same .ttf from the source tree.
 */
typealias BundledFontOpener = (Int) -> InputStream

private const val HASH_CACHE_LIMIT = 32
private val hashCache = ConcurrentHashMap<String, String>()

/**
 * The launcher-wide font as the provider exports it.
 *
 * Never throws and never crashes: an unknown id lands on Inter, and a custom file that is gone,
 * empty, too large or not a font at all (no sfnt/OTF header) falls back to
 * [FontSnapshot.SYSTEM] — id `system`, empty hash, no file to open.
 */
fun resolveExportedFont(
    context: Context,
    presetId: String?,
    customName: String?,
    openBundled: BundledFontOpener? = null,
): ResolvedFont {
    val preset = AppFontPreset.fromId(presetId)
    if (preset == AppFontPreset.SYSTEM) return ResolvedFont(FontSnapshot.SYSTEM, FontSource.None)

    if (preset == AppFontPreset.CUSTOM) {
        val file = customFontFile(context)
        if (!isUsableFontFile(file)) return ResolvedFont(FontSnapshot.SYSTEM, FontSource.None)
        val hash = fileFontHash(file)
        if (hash.isEmpty()) return ResolvedFont(FontSnapshot.SYSTEM, FontSource.None)
        val name = customName?.trim()?.takeIf { it.isNotEmpty() } ?: file.name
        return ResolvedFont(
            FontSnapshot(AppFontPreset.CUSTOM.id, name, hash),
            FontSource.LocalFile(file),
        )
    }

    val resId = appFontResourceId(preset)
    if (resId != null) {
        val hash = resourceFontHash(context, resId, openBundled)
        if (hash.isNotEmpty()) {
            return ResolvedFont(
                FontSnapshot(preset.id, preset.label, hash),
                FontSource.RawResource(resId),
            )
        }
    }
    // A preset whose bundled file cannot be read is reported as the system font, not as a
    // font the reader would fail to open.
    return ResolvedFont(FontSnapshot.SYSTEM, FontSource.None)
}

/** sha256 of a bundled font, cached for the life of the process (the bytes never change). */
@SuppressLint("ResourceType")
private fun resourceFontHash(context: Context, @FontRes resId: Int, openBundled: BundledFontOpener?): String {
    hashCache["res:$resId"]?.let { return it }
    val hash = runCatching {
        val stream = openBundled?.invoke(resId) ?: context.resources.openRawResource(resId)
        stream.use { sha256(it) }
    }.getOrDefault("")
    if (hash.isNotEmpty() && hashCache.size < HASH_CACHE_LIMIT) hashCache["res:$resId"] = hash
    return hash
}

/** sha256 of the imported file, cached on its path, length and mtime. */
private fun fileFontHash(file: File): String {
    val key = "file:${file.absolutePath}:${file.length()}:${file.lastModified()}"
    hashCache[key]?.let { return it }
    val hash = runCatching {
        FileInputStream(file).use { sha256(it) }
    }.getOrDefault("")
    if (hash.isNotEmpty() && hashCache.size < HASH_CACHE_LIMIT) hashCache[key] = hash
    return hash
}

private fun isUsableFontFile(file: File): Boolean {
    if (!file.isFile) return false
    if (file.length() !in 1L..MAX_CUSTOM_FONT_BYTES) return false
    return runCatching { FileInputStream(file).use { looksLikeFont(it) } }.getOrDefault(false)
}

/**
 * True when the stream starts with one of the sfnt/OpenType headers: `0x00010000` (TrueType),
 * `OTTO` (CFF outlines), `ttcf` (collection) or `true`/`typ1`. A truncated or renamed file that
 * fails this is treated as missing, so the reader is never handed bytes no font engine accepts.
 */
private fun looksLikeFont(input: InputStream): Boolean {
    val head = ByteArray(4)
    var read = 0
    while (read < 4) {
        val n = input.read(head, read, 4 - read)
        if (n < 0) return false
        read += n
    }
    val tag = String(head, Charsets.US_ASCII)
    val sfnt = (head[0].toInt() and 0xFF) == 0x00 && (head[1].toInt() and 0xFF) == 0x01 &&
        (head[2].toInt() and 0xFF) == 0x00 && (head[3].toInt() and 0xFF) == 0x00
    return sfnt || tag == "OTTO" || tag == "ttcf" || tag == "true" || tag == "typ1"
}

/** Lower-case hex sha256 of [input], read to the end. */
fun sha256(input: InputStream): String {
    val digest = MessageDigest.getInstance("SHA-256")
    val buffer = ByteArray(16 * 1024)
    while (true) {
        val read = input.read(buffer)
        if (read < 0) break
        digest.update(buffer, 0, read)
    }
    return digest.digest().joinToString("") { "%02x".format(it) }
}
