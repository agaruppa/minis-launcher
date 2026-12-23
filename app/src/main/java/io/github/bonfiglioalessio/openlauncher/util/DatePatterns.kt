package io.github.bonfiglioalessio.openlauncher.util

import android.text.format.DateFormat
import java.util.Locale

/**
 * Resolves a locale-aware SimpleDateFormat pattern for the given CLDR skeleton
 * (for example "MMMMy", "EEEEdMMM", "EEEEdMMMM", "EEEdMMM").
 *
 * Falls back to [fallback] when the platform cannot produce a pattern, so a
 * broken skeleton can never crash a formatter.
 */
fun localizedDatePattern(locale: Locale, skeleton: String, fallback: String): String {
    val pattern = runCatching { DateFormat.getBestDateTimePattern(locale, skeleton) }.getOrNull()
    return if (pattern.isNullOrBlank()) fallback else pattern
}
