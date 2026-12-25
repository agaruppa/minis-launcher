package io.github.agaruppa.minislauncher.ui.theme

/**
 * Text colour picked in Settings → Colors → Text, stored under the `text_color` preference as
 * `auto`, `light`, `dark` or a `#RRGGBB` value. There is no stored "custom" marker: any hex is
 * the owner's own colour, [CUSTOM] only names that state for the settings control and for the
 * theme provider.
 */
enum class TextColorChoice(val id: String) {
    /** Ink that comes with the scheme, picked by contrast with the background. */
    AUTO("auto"),
    /** Always light ink, whatever the scheme says. */
    LIGHT("light"),
    /** Always dark ink. */
    DARK("dark"),
    /** The owner's own `#RRGGBB`; never stored as the word itself. */
    CUSTOM("custom");

    companion object {
        fun fromId(raw: String?): TextColorChoice =
            entries.firstOrNull { it.id == raw?.trim()?.lowercase() } ?: AUTO

        /**
         * Stored form of a value: `auto`, `light`, `dark` or a `#RRGGBB` hex, or null when this
         * build cannot read it. Used by the prefs setter and by the backup's Choice setting.
         */
        fun normalize(raw: String?): String? {
            if (raw.isNullOrBlank()) return null
            val text = raw.trim()
            when (text.lowercase()) {
                AUTO.id -> return AUTO.id
                LIGHT.id -> return LIGHT.id
                DARK.id -> return DARK.id
            }
            return parseHexColor(text)?.toHex()
        }

        /** Which segment of the settings control a stored value belongs to. */
        fun modeOf(raw: String?): TextColorChoice = when (val stored = normalize(raw)) {
            null, AUTO.id -> AUTO
            LIGHT.id -> LIGHT
            DARK.id -> DARK
            else -> CUSTOM
        }
    }
}

/** Ink of the "Light" choice: soft white, readable on every dark scheme. */
const val TEXT_COLOR_LIGHT_HEX: String = "#F3F1F6"

/** Ink of the "Dark" choice: near-black, readable on every light scheme. */
const val TEXT_COLOR_DARK_HEX: String = "#14121A"

/** Opacity of the dimmed ink (`onSurfaceVariant`) when the text colour is set by hand. */
const val TEXT_COLOR_DIM_ALPHA: Float = 0.78f

/** Contrast at which a hand-picked text colour is still allowed to be saved. */
const val MIN_TEXT_COLOR_SAVE_CONTRAST: Float = 1.5f

/** Contrast below which the settings screen warns about a hand-picked text colour. */
const val MIN_TEXT_COLOR_WARN_CONTRAST: Float = 3.0f

/**
 * Ink the owner asked for, or null when the scheme keeps its own text colours. `auto` and any
 * value this build cannot read leave the palette untouched.
 */
fun textColorInk(choice: String?): androidx.compose.ui.graphics.Color? =
    when (val stored = TextColorChoice.normalize(choice)) {
        null, TextColorChoice.AUTO.id -> null
        TextColorChoice.LIGHT.id -> parseHexColor(TEXT_COLOR_LIGHT_HEX)
        TextColorChoice.DARK.id -> parseHexColor(TEXT_COLOR_DARK_HEX)
        else -> parseHexColor(stored)
    }
