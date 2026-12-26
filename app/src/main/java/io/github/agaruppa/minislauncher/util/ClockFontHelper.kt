package io.github.agaruppa.minislauncher.util

import android.content.Context
import android.graphics.Typeface
import android.net.Uri
import android.provider.OpenableColumns
import androidx.annotation.StringRes
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.core.content.res.ResourcesCompat
import io.github.agaruppa.minislauncher.R
import io.github.agaruppa.minislauncher.theme.ThemeExportContract
import io.github.agaruppa.minislauncher.ui.theme.JosefinSans
import io.github.agaruppa.minislauncher.ui.theme.WorkSans
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

enum class ClockFontPreset(val id: String, val label: String) {
    JOSEFIN_BOLD("josefin_bold", "Josefin Bold"),
    JOSEFIN_LIGHT("josefin_light", "Josefin Light"),
    WORK_SANS("work_sans", "Work Sans"),
    SERIF("serif", "Serif"),
    MONO("mono", "Monospace"),
    CUSTOM("custom", "Custom"),

    /**
     * The clock follows the launcher-wide font ([AppFontPreset], stored as `ui_font`). Kept last
     * so the default lookup ([fromId] with an unknown or missing id) still lands on [JOSEFIN_BOLD].
     */
    INHERIT("inherit", "Same as app font");

    companion object {
        fun fromId(id: String?): ClockFontPreset =
            entries.firstOrNull { it.id == id } ?: JOSEFIN_BOLD
    }
}

/** How the Home clock and schedule times show hours. [SYSTEM] follows the phone's 24-hour setting. */
enum class ClockFormat(
    val id: String,
    @StringRes val labelRes: Int,
) {
    SYSTEM("system", R.string.clock_format_system),
    H24("24h", R.string.clock_format_24h),
    H12("12h", R.string.clock_format_12h);

    fun is24Hour(context: Context): Boolean = when (this) {
        SYSTEM -> android.text.format.DateFormat.is24HourFormat(context)
        H24 -> true
        H12 -> false
    }

    companion object {
        fun fromId(id: String?): ClockFormat =
            entries.firstOrNull { it.id == id } ?: SYSTEM
    }
}

data class ClockFontSpec(
    val fontFamily: FontFamily,
    val fontWeight: FontWeight,
)

enum class ClockStyle(
    val id: String,
    @StringRes val labelRes: Int,
    @StringRes val subtitleRes: Int,
) {
    CLASSIC("classic", R.string.clock_style_classic, R.string.clock_style_classic_desc),
    MINIMAL("minimal", R.string.clock_style_minimal, R.string.clock_style_minimal_desc),
    OUTLINE("outline", R.string.clock_style_outline, R.string.clock_style_outline_desc),
    STACKED("stacked", R.string.clock_style_stacked, R.string.clock_style_stacked_desc);

    companion object {
        fun fromId(id: String?): ClockStyle =
            entries.firstOrNull { it.id == id } ?: OUTLINE
    }
}

/** Range of the Home clock size, in sp, of the time digits. */
const val MIN_CLOCK_SIZE_SP = 40
const val MAX_CLOCK_SIZE_SP = 120

/** Size the built-in clock metrics were drawn for; every style matches it at this value. */
const val DEFAULT_CLOCK_SIZE_SP = 64

fun clampClockSizeSp(sp: Int): Int = sp.coerceIn(MIN_CLOCK_SIZE_SP, MAX_CLOCK_SIZE_SP)

/** Scale applied to the built-in clock metrics so that [sp] on screen is [DEFAULT_CLOCK_SIZE_SP]. */
fun clockScaleForSizeSp(sp: Int): Float = clampClockSizeSp(sp) / DEFAULT_CLOCK_SIZE_SP.toFloat()

const val MAX_CUSTOM_FONT_BYTES = 10L * 1024L * 1024L
private const val CUSTOM_FONT_FILENAME = "custom_clock_font.ttf"

private data class CachedCustomFont(
    val path: String,
    val lastModified: Long,
    val length: Long,
    val typeface: Typeface,
    val fontFamily: FontFamily,
)

private val customFontLock = Any()
private var cachedCustomFont: CachedCustomFont? = null

fun customFontFile(context: Context): File = File(context.filesDir, CUSTOM_FONT_FILENAME)

suspend fun importCustomFont(context: Context, uri: Uri): Result<String> = withContext(Dispatchers.IO) {
    val resolver = context.contentResolver
    val displayName = runCatching {
        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) cursor.getString(idx) else null
            } else {
                null
            }
        }
    }.getOrNull()?.takeIf { it.isNotBlank() } ?: "custom_font.ttf"

    val tempFile = File(context.filesDir, "${CUSTOM_FONT_FILENAME}.tmp")
    runCatching {
        val input = resolver.openInputStream(uri)
            ?: throw IllegalStateException(context.getString(R.string.font_error_open_failed))
        input.use { stream ->
            FileOutputStream(tempFile).use { out ->
                val buffer = ByteArray(8192)
                var totalBytes = 0L
                while (true) {
                    val read = stream.read(buffer)
                    if (read < 0) break
                    totalBytes += read
                    if (totalBytes > MAX_CUSTOM_FONT_BYTES) {
                        throw IllegalArgumentException(context.getString(R.string.font_error_too_large))
                    }
                    out.write(buffer, 0, read)
                }
                if (totalBytes == 0L) {
                    throw IllegalArgumentException(context.getString(R.string.font_error_empty))
                }
            }
        }
        // Validate actual font data before promoting
        val typeface = Typeface.createFromFile(tempFile)
            ?: throw IllegalArgumentException(context.getString(R.string.font_error_invalid))
        // Touch style to confirm native font table loaded
        typeface.style

        val target = customFontFile(context)
        if (!tempFile.renameTo(target)) {
            tempFile.copyTo(target, overwrite = true)
            tempFile.delete()
        }
        synchronized(customFontLock) {
            cachedCustomFont = CachedCustomFont(
                path = target.absolutePath,
                lastModified = target.lastModified(),
                length = target.length(),
                typeface = typeface,
                fontFamily = FontFamily(typeface),
            )
        }
        displayName
    }.onSuccess {
        // The imported file is also the launcher-wide custom font: tell the font export.
        ThemeExportContract.notifyFontChanged(context.contentResolver)
    }.onFailure {
        tempFile.delete()
    }
}

fun resolveClockFontSpec(context: Context, presetId: String?): ClockFontSpec {
    // "Same as app font" hands over an app font id (inter, jost, ...) that has no clock preset.
    appFontPresetOrNull(presetId)?.takeIf { it != AppFontPreset.CUSTOM }?.let { app ->
        return ClockFontSpec(resolveAppFontFamily(context, app.id), FontWeight.Bold)
    }
    return when (ClockFontPreset.fromId(presetId)) {
        ClockFontPreset.JOSEFIN_BOLD -> ClockFontSpec(JosefinSans, FontWeight.Bold)
        ClockFontPreset.JOSEFIN_LIGHT -> ClockFontSpec(JosefinSans, FontWeight.Light)
        ClockFontPreset.WORK_SANS -> ClockFontSpec(WorkSans, FontWeight.Medium)
        ClockFontPreset.SERIF -> ClockFontSpec(FontFamily.Serif, FontWeight.Bold)
        ClockFontPreset.MONO -> ClockFontSpec(FontFamily.Monospace, FontWeight.Bold)
        ClockFontPreset.CUSTOM -> {
            val file = customFontFile(context)
            val length = if (file.isFile) file.length() else 0L
            if (length in 1L..MAX_CUSTOM_FONT_BYTES) {
                val lastModified = file.lastModified()
                val path = file.absolutePath
                val cached = synchronized(customFontLock) {
                    cachedCustomFont?.takeIf {
                        it.path == path && it.lastModified == lastModified && it.length == length
                    }
                }
                if (cached != null) {
                    return ClockFontSpec(cached.fontFamily, FontWeight.Normal)
                }
                val customTypeface = runCatching { Typeface.createFromFile(file) }.getOrNull()
                if (customTypeface != null) {
                    val family = FontFamily(customTypeface)
                    synchronized(customFontLock) {
                        cachedCustomFont = CachedCustomFont(path, lastModified, length, customTypeface, family)
                    }
                    return ClockFontSpec(family, FontWeight.Normal)
                }
            } else {
                synchronized(customFontLock) { cachedCustomFont = null }
            }
            ClockFontSpec(JosefinSans, FontWeight.Bold)
        }
        // Callers resolve "inherit" against the app-wide font first (effectiveClockFontPresetId),
        // which hands over an app font id handled above; reaching here means "inherit" was passed
        // in directly (clock previews, tests) and keeps the historical Josefin Bold look.
        ClockFontPreset.INHERIT -> ClockFontSpec(JosefinSans, FontWeight.Bold)
    }
}

fun resolveClockOutlineTypeface(context: Context, presetId: String?): Typeface {
    val fallbackBold = runCatching {
        ResourcesCompat.getFont(context, R.font.josefin_sans_bold)
    }.getOrNull() ?: Typeface.DEFAULT_BOLD

    // An inheriting clock may have been handed an app font id (inter, jost, ...).
    appFontPresetOrNull(presetId)?.takeIf { it != AppFontPreset.CUSTOM }?.let { app ->
        if (app == AppFontPreset.SYSTEM) return Typeface.DEFAULT_BOLD
        appFontResourceId(app)?.let { res ->
            runCatching { ResourcesCompat.getFont(context, res) }.getOrNull()?.let { return it }
        }
    }

    return when (ClockFontPreset.fromId(presetId)) {
        ClockFontPreset.JOSEFIN_BOLD -> fallbackBold
        ClockFontPreset.JOSEFIN_LIGHT -> runCatching {
            ResourcesCompat.getFont(context, R.font.josefin_sans_medium)
        }.getOrNull() ?: fallbackBold
        ClockFontPreset.WORK_SANS -> runCatching {
            ResourcesCompat.getFont(context, R.font.work_sans_medium)
        }.getOrNull() ?: fallbackBold
        ClockFontPreset.SERIF -> Typeface.create(Typeface.SERIF, Typeface.BOLD)
        ClockFontPreset.MONO -> Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        ClockFontPreset.CUSTOM -> {
            val file = customFontFile(context)
            val length = if (file.isFile) file.length() else 0L
            if (length in 1L..MAX_CUSTOM_FONT_BYTES) {
                val lastModified = file.lastModified()
                val path = file.absolutePath
                val cached = synchronized(customFontLock) {
                    cachedCustomFont?.takeIf {
                        it.path == path && it.lastModified == lastModified && it.length == length
                    }
                }
                if (cached != null) return cached.typeface
                val customTypeface = runCatching { Typeface.createFromFile(file) }.getOrNull()
                if (customTypeface != null) {
                    val family = FontFamily(customTypeface)
                    synchronized(customFontLock) {
                        cachedCustomFont = CachedCustomFont(path, lastModified, length, customTypeface, family)
                    }
                    return customTypeface
                }
            } else {
                synchronized(customFontLock) { cachedCustomFont = null }
            }
            fallbackBold
        }
        // App font ids are handled above; a raw "inherit" keeps the historical Josefin Bold.
        ClockFontPreset.INHERIT -> fallbackBold
    }
}
