package io.github.agaruppa.minislauncher.util

import android.content.Context
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean

private const val MAX_LOG_BYTES = 64 * 1024 // 64 KB

/**
 * Writes uncaught exceptions to <filesDir>/crash_log.txt before delegating
 * to the default handler (so the OS crash dialog / process kill still fires).
 *
 * Retrieve on device (debug builds):
 *   adb shell "run-as io.github.agaruppa.minislauncher cat files/crash_log.txt"
 */
class CrashHandler(
    private val context: Context,
    private val defaultHandler: Thread.UncaughtExceptionHandler?,
) : Thread.UncaughtExceptionHandler {

    private val handling = AtomicBoolean(false)

    override fun uncaughtException(t: Thread, e: Throwable) {
        try {
            if (handling.compareAndSet(false, true)) {
                val file = File(context.filesDir, "crash_log.txt")
                val timestamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
                val body = if (e is OutOfMemoryError) {
                    "OutOfMemoryError: ${e.message.orEmpty()}\n"
                } else {
                    e.stackTraceToString() + "\n"
                }
                file.appendText("=== $timestamp [${t.name}] ===\n$body")
                if (e !is OutOfMemoryError) {
                    trimLog(file)
                }
            }
        } catch (_: Throwable) {
            // Never let the crash handler itself crash or suppress defaultHandler
        } finally {
            defaultHandler?.uncaughtException(t, e)
        }
    }

    private fun trimLog(file: File) {
        val length = file.length()
        if (length <= MAX_LOG_BYTES) return
        val bytes = file.readBytes()
        val start = (bytes.size - MAX_LOG_BYTES).coerceAtLeast(0)
        file.writeBytes(bytes.copyOfRange(start, bytes.size))
    }
}
