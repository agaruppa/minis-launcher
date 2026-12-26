package io.github.agaruppa.minislauncher.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.provider.OpenableColumns
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max

/**
 * Keeps the desktop picture the owner picked inside the launcher's private storage, so the
 * background survives a restart and does not depend on the gallery's permission any more.
 * The stored preference holds only the plain file name; the picture itself never leaves
 * `filesDir/wallpaper`.
 */
object WallpaperImageStore {
    private const val DIR_NAME = "wallpaper"
    private const val FILE_NAME = "desktop.jpg"
    private const val MAX_BYTES = 32L * 1024 * 1024
    private const val MAX_DECODE_EDGE_PX = 2048

    /** Plain file name kept in the preference; null when the user never picked a picture. */
    const val STORED_NAME: String = FILE_NAME

    private fun dir(context: Context): File = File(context.filesDir, DIR_NAME).apply { mkdirs() }

    fun file(context: Context, name: String? = STORED_NAME): File? {
        val safe = name?.takeIf { it.isSafeFileName() } ?: return null
        return File(dir(context), safe).takeIf { it.isFile && it.length() > 0L }
    }

    fun exists(context: Context, name: String? = STORED_NAME): Boolean = file(context, name) != null

    /**
     * Copies [uri] into private storage under a unique filename so replacing an existing picture
     * produces a new preference value and triggers immediate reload on Home.
     * Returns the stored file name, or null when the copy failed.
     */
    fun import(context: Context, uri: Uri): String? {
        val nextName = "desktop_${System.currentTimeMillis()}.jpg"
        val target = File(dir(context), nextName)
        val temp = File(dir(context), "$nextName.tmp")
        return try {
            val input = context.contentResolver.openInputStream(uri) ?: return null
            input.use { source ->
                FileOutputStream(temp).use { sink ->
                    val buffer = ByteArray(64 * 1024)
                    var total = 0L
                    while (true) {
                        val read = source.read(buffer)
                        if (read <= 0) break
                        total += read
                        if (total > MAX_BYTES) {
                            temp.delete()
                            return null
                        }
                        sink.write(buffer, 0, read)
                    }
                    sink.flush()
                }
            }
            if (temp.length() == 0L) {
                temp.delete()
                return null
            }
            // Decodable check: a file the platform cannot decode would draw an empty Home.
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(temp.absolutePath, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                temp.delete()
                return null
            }
            if (!temp.renameTo(target)) {
                temp.delete()
                return null
            }
            nextName
        } catch (_: Throwable) {
            temp.delete()
            null
        }
    }

    fun clear(context: Context, name: String? = STORED_NAME) {
        file(context, name)?.delete()
    }

    /** Display name of a picked document, for the summary line of the setting. */
    fun displayName(context: Context, uri: Uri): String? = try {
        context.contentResolver
            .query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }
    } catch (_: Exception) {
        null
    }

    /**
     * Decodes the stored picture for the screen. [blurPercent] lowers the decode resolution:
     * the coarser the sample, the softer the picture once it is stretched over the screen, and
     * it costs nothing on phones without a render blur.
     */
    fun loadBitmap(
        context: Context,
        name: String? = STORED_NAME,
        blurPercent: Int = 0,
    ): Bitmap? {
        val source = file(context, name) ?: return null
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(source.absolutePath, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
            val blur = blurPercent.coerceIn(0, 100)
            val edge = max(bounds.outWidth, bounds.outHeight)
            val cap = if (blur <= 0) MAX_DECODE_EDGE_PX else max(24, MAX_DECODE_EDGE_PX * (100 - blur) / 100)
            var sample = 1
            while (edge / sample > cap) sample *= 2
            val options = BitmapFactory.Options().apply {
                inSampleSize = sample.coerceAtLeast(1)
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val decoded = BitmapFactory.decodeFile(source.absolutePath, options) ?: return null
            applyExifOrientation(source, decoded)
        } catch (_: Throwable) {
            null
        }
    }

    private fun applyExifOrientation(file: File, bitmap: Bitmap): Bitmap {
        val orientation = runCatching {
            ExifInterface(file.absolutePath).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL,
            )
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.postRotate(90f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.postRotate(270f)
                matrix.postScale(-1f, 1f)
            }
            else -> return bitmap
        }
        return runCatching {
            val rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
            if (rotated !== bitmap) bitmap.recycle()
            rotated
        }.getOrDefault(bitmap)
    }
}

/** Only a plain `name.ext` inside the wallpaper folder is ever opened. */
fun String.isSafeFileName(): Boolean =
    isNotEmpty() && length <= 64 && !contains('/') && !contains('\\') && !startsWith(".") &&
        all { it.isLetterOrDigit() || it == '.' || it == '_' || it == '-' }
