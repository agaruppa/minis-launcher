package io.github.agaruppa.minislauncher.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance

/** One colour slot of a scheme the owner can override in Settings → Colors. */
enum class OverrideSlot(val id: String) {
    /** Card container behind the folder preview row. */
    CARD("card"),
    /** Opaque surface of dialogs and cards. */
    SURFACE("surface"),
    /** Desktop / window background. */
    BACKGROUND("bg"),
    /** Accent colour. */
    ACCENT("accent"),
    /** Opacity of the scrim behind sheets and the folder card, in percent. */
    SCRIM("scrim");

    companion object {
        fun fromId(id: String?): OverrideSlot? = entries.firstOrNull { it.id == id }
    }
}

/** What the owner changed on one palette; null fields keep the built-in value. */
@Immutable
data class PaletteOverride(
    val cardContainer: Color? = null,
    val surface: Color? = null,
    val background: Color? = null,
    val accent: Color? = null,
    val scrimPercent: Int? = null,
) {
    val isEmpty: Boolean
        get() = cardContainer == null && surface == null && background == null &&
            accent == null && scrimPercent == null

    /** Stored value of [slot], or null when the slot still follows the scheme. */
    fun valueOf(slot: OverrideSlot): String? = when (slot) {
        OverrideSlot.CARD -> cardContainer?.toHex()
        OverrideSlot.SURFACE -> surface?.toHex()
        OverrideSlot.BACKGROUND -> background?.toHex()
        OverrideSlot.ACCENT -> accent?.toHex()
        OverrideSlot.SCRIM -> scrimPercent?.toString()
    }

    companion object {
        val NONE = PaletteOverride()
    }
}

/**
 * Per-scheme colour overrides, stored under `palette_overrides` as compact text without JSON:
 * `preset.polarity.slot=value` entries joined by `;`, e.g. `graphite.d.card=#2A2E35;minis.l.scrim=40`.
 * Polarity is `d` (dark) or `l` (light), slots are `card|surface|bg|accent|scrim`, values are
 * `#RRGGBB` (scrim: percent 0..80). The pair of a preset is `light to dark`.
 */
@Immutable
data class PaletteOverrides(private val byPreset: Map<String, Pair<PaletteOverride, PaletteOverride>>) {

    fun forPreset(preset: String, dark: Boolean): PaletteOverride {
        val pair = byPreset[preset] ?: return PaletteOverride.NONE
        return if (dark) pair.second else pair.first
    }

    /** True when [preset] has any tweak for this polarity only. */
    fun isModified(preset: String, dark: Boolean): Boolean = !forPreset(preset, dark).isEmpty

    /** Sets (or clears, when [value] is null or unreadable) one slot of one polarity. */
    fun with(preset: String, dark: Boolean, slot: OverrideSlot, value: String?): PaletteOverrides {
        val normalized = normalizeValue(slot, value)
        val current = forPreset(preset, dark)
        val updated = when (slot) {
            OverrideSlot.CARD -> current.copy(cardContainer = normalized?.let(::parseHexColor))
            OverrideSlot.SURFACE -> current.copy(surface = normalized?.let(::parseHexColor))
            OverrideSlot.BACKGROUND -> current.copy(background = normalized?.let(::parseHexColor))
            OverrideSlot.ACCENT -> current.copy(accent = normalized?.let(::parseHexColor))
            OverrideSlot.SCRIM -> current.copy(scrimPercent = normalized?.toIntOrNull())
        }
        val pair = byPreset[preset] ?: (PaletteOverride.NONE to PaletteOverride.NONE)
        val newPair = if (dark) pair.first to updated else updated to pair.second
        val map = byPreset.toMutableMap()
        if (newPair.first.isEmpty && newPair.second.isEmpty) map.remove(preset) else map[preset] = newPair
        return PaletteOverrides(map)
    }

    /** Drops the overrides of [preset] for one polarity, leaving the other one alone. */
    fun cleared(preset: String, dark: Boolean): PaletteOverrides {
        val pair = byPreset[preset] ?: return this
        val newPair = if (dark) {
            pair.first to PaletteOverride.NONE
        } else {
            PaletteOverride.NONE to pair.second
        }
        val map = byPreset.toMutableMap()
        if (newPair.first.isEmpty && newPair.second.isEmpty) {
            map.remove(preset)
        } else {
            map[preset] = newPair
        }
        return PaletteOverrides(map)
    }

    /** Canonical text form; empty string when nothing is overridden. */
    fun serialize(): String {
        val parts = mutableListOf<String>()
        byPreset.keys.sorted().forEach { preset ->
            val pair = byPreset.getValue(preset)
            listOf(false to pair.first, true to pair.second).forEach { (dark, entry) ->
                OverrideSlot.entries.forEach { slot ->
                    val value = entry.valueOf(slot) ?: return@forEach
                    parts += "$preset.${if (dark) "d" else "l"}.${slot.id}=$value"
                }
            }
        }
        return parts.joinToString(";")
    }

    companion object {
        val NONE = PaletteOverrides(emptyMap())

        /** Lenient parse: entries this build does not understand are dropped, never thrown. */
        fun parse(raw: String?): PaletteOverrides {
            if (raw.isNullOrBlank()) return NONE
            var result = NONE
            raw.split(';', ',', '\n').forEach { entry ->
                val text = entry.trim()
                if (text.isEmpty()) return@forEach
                val eq = text.indexOf('=')
                if (eq <= 0) return@forEach
                val key = text.substring(0, eq).trim()
                val value = text.substring(eq + 1).trim()
                val parts = key.split('.')
                if (parts.size != 3) return@forEach
                val preset = ColorSchemePreset.entries.firstOrNull { it.id == parts[0].lowercase() }
                    ?: return@forEach
                val dark = when (parts[1].lowercase()) {
                    "d", "dark" -> true
                    "l", "light" -> false
                    else -> return@forEach
                }
                val slot = OverrideSlot.fromId(parts[2].lowercase()) ?: return@forEach
                val normalized = normalizeValue(slot, value) ?: return@forEach
                result = result.with(preset.id, dark, slot, normalized)
            }
            return result
        }

        /** Canonical form for the backup's Choice setting, or null when nothing usable is left. */
        fun normalize(raw: String?): String? = parse(raw).serialize().takeIf { it.isNotEmpty() }

        private fun normalizeValue(slot: OverrideSlot, value: String?): String? {
            if (value.isNullOrBlank()) return null
            return when (slot) {
                OverrideSlot.SCRIM -> value.trim().toIntOrNull()?.coerceIn(0, MAX_SCRIM_PERCENT)?.toString()
                else -> parseHexColor(value)?.toHex()
            }
        }
    }
}

/** Largest scrim opacity the owner can pick, in percent. */
const val MAX_SCRIM_PERCENT: Int = 80

/** Default scrim opacity, in percent (the value the launcher used before it became a setting). */
const val DEFAULT_SCRIM_PERCENT: Int = 50

/** Applies the owner's overrides on top of a palette, keeping text readable on every new colour. */
fun AppPalette.applyOverrides(o: PaletteOverride?): AppPalette {
    if (o == null || o.isEmpty) return this
    var p = this
    o.background?.let { bg ->
        // The surfaces follow the new background, so the window, the sheets and the dialogs stay
        // in one polarity and a single ink can read on all of them.
        val dark = bg.luminance() < 0.5f
        val surface = if (dark) lerp(bg, Color.White, 0.07f) else lerp(bg, Color.Black, 0.04f)
        val variant = if (dark) lerp(bg, Color.White, 0.13f) else lerp(bg, Color.Black, 0.10f)
        p = p.copy(
            isDark = dark,
            background = bg,
            surface = surface,
            surfaceVariant = variant,
            onBackground = readableInk(p.onBackground, bg),
            onSurface = readableInk(p.onSurface, surface),
        )
    }
    o.surface?.let { s ->
        // Same for the variant surface: an override must not leave surface and surfaceVariant in
        // opposite polarities, where no ink at all could read on both.
        val dark = s.luminance() < 0.5f
        val variant = if (dark == (p.surfaceVariant.luminance() < 0.5f)) {
            p.surfaceVariant
        } else {
            if (dark) lerp(s, Color.White, 0.13f) else lerp(s, Color.Black, 0.10f)
        }
        p = p.copy(surface = s, surfaceVariant = variant, onSurface = readableInk(p.onSurface, s))
    }
    o.accent?.let { a ->
        p = p.copy(primary = a, onPrimary = inkOn(a))
    }
    if (o.cardContainer != null || o.scrimPercent != null) {
        p = p.copy(
            cardContainerOverride = o.cardContainer ?: p.cardContainerOverride,
            scrimPercent = (o.scrimPercent ?: p.scrimPercent).coerceIn(0, MAX_SCRIM_PERCENT),
        )
    }
    return p
}

/**
 * Keeps [ink] while it reaches [MIN_TEXT_CONTRAST] on [background], otherwise switches to the
 * built-in dark or light ink that does (the same guard every other token goes through).
 */
internal fun readableInk(ink: Color, background: Color): Color =
    readableInkOn(backgrounds = listOf(background), preferred = ink)
