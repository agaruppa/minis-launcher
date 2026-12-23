package io.github.agaruppa.minislauncher.util

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

/** Shortest amplitude the platform accepts for a one-shot vibration effect. */
const val VIBRATION_MIN_AMPLITUDE = 1

/** Longest amplitude the platform accepts; 255 is "full motor power". */
const val VIBRATION_MAX_AMPLITUDE = 255

/** Length of one tactile tick, in milliseconds: a tap, not a buzz. */
const val VIBRATION_TICK_MS = 12L

/**
 * Strength of the tactile feedback, chosen in Settings → Vibration. The amplitude is what the
 * motor is asked for; devices without amplitude control fall back to the platform default.
 */
enum class VibrationStrength(val id: String, val amplitude: Int) {
    LIGHT("light", 56),
    MEDIUM("medium", 128),
    STRONG("strong", 220),
    ;

    companion object {
        val DEFAULT = LIGHT

        /** Unknown or missing ids fall back to [DEFAULT], so a stale backup cannot break a tick. */
        fun fromId(id: String?): VibrationStrength = entries.firstOrNull { it.id == id } ?: DEFAULT
    }
}

/**
 * Amplitude to hand to the vibrator for one tick: 0 means "do not vibrate at all". Pure, so the
 * mapping from the settings to the motor can be checked without a device.
 */
fun vibrationAmplitude(strength: VibrationStrength, enabled: Boolean): Int =
    if (!enabled) 0 else strength.amplitude.coerceIn(VIBRATION_MIN_AMPLITUDE, VIBRATION_MAX_AMPLITUDE)

/**
 * Plays the short tick of the rail and of the Home rows. Holds no state and never throws: a
 * device without a vibrator, or a motor that refuses the request, simply stays silent.
 */
class HapticTicker(
    private val vibrator: Vibrator?,
    private val enabled: Boolean,
    private val strength: VibrationStrength,
) {
    /** True when a tick would actually reach the motor. */
    val isActive: Boolean get() = vibrationAmplitude(strength, enabled) > 0 && vibrator != null

    fun tick() {
        val amplitude = vibrationAmplitude(strength, enabled)
        if (amplitude <= 0) return
        val device = vibrator ?: return
        runCatching {
            val effectAmplitude = if (device.hasAmplitudeControl()) {
                amplitude
            } else {
                VibrationEffect.DEFAULT_AMPLITUDE
            }
            device.vibrate(VibrationEffect.createOneShot(VIBRATION_TICK_MS, effectAmplitude))
        }
    }
}

/** The system vibrator of the device, or null when it has none (or the lookup fails). */
fun resolveVibrator(context: Context): Vibrator? = runCatching {
    val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
        manager?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }
    vibrator?.takeIf { it.hasVibrator() }
}.getOrNull()

/** Ticker wired to the device vibrator, rebuilt whenever the settings change. */
@Composable
fun rememberHapticTicker(enabled: Boolean, strength: VibrationStrength): HapticTicker {
    val context = LocalContext.current
    return remember(context, enabled, strength) {
        HapticTicker(resolveVibrator(context), enabled, strength)
    }
}
