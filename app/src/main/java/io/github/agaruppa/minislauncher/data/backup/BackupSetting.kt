package io.github.agaruppa.minislauncher.data.backup

import androidx.datastore.preferences.core.Preferences
import io.github.agaruppa.minislauncher.data.model.MAX_AREA_TEXT_SP
import io.github.agaruppa.minislauncher.data.model.MAX_TEXT_SCALE_PERCENT
import io.github.agaruppa.minislauncher.data.model.MAX_WIDGET_CORNER_RADIUS_DP
import io.github.agaruppa.minislauncher.data.model.MIN_AREA_TEXT_SP
import io.github.agaruppa.minislauncher.data.model.MIN_TEXT_SCALE_PERCENT
import io.github.agaruppa.minislauncher.data.model.WIDGET_CORNER_RADIUS_AUTO
import io.github.agaruppa.minislauncher.data.model.WidgetCarouselHeight
import io.github.agaruppa.minislauncher.data.repository.PrefsRepository
import io.github.agaruppa.minislauncher.util.BUILTIN_OUTLINE_ICON_PACK
import io.github.agaruppa.minislauncher.util.BottomBarMode
import io.github.agaruppa.minislauncher.util.AppFontPreset
import io.github.agaruppa.minislauncher.util.ClockFontPreset
import io.github.agaruppa.minislauncher.util.ClockFormat
import io.github.agaruppa.minislauncher.util.ClockStyle
import io.github.agaruppa.minislauncher.util.MAX_CLOCK_SIZE_SP
import io.github.agaruppa.minislauncher.util.MAX_DATE_TEXT_SIZE_SP
import io.github.agaruppa.minislauncher.util.MAX_WEATHER_TEXT_SIZE_SP
import io.github.agaruppa.minislauncher.util.MAX_WIDGET_SPACING_DP
import io.github.agaruppa.minislauncher.util.MAX_WIDGET_OFFSET_X_DP
import io.github.agaruppa.minislauncher.util.MAX_HOME_OFFSET_X_DP
import io.github.agaruppa.minislauncher.util.MAX_HOME_OFFSET_Y_DP
import io.github.agaruppa.minislauncher.util.MAX_HOME_CONTENT_PADDING_DP
import io.github.agaruppa.minislauncher.util.MIN_HOME_CONTENT_PADDING_DP
import io.github.agaruppa.minislauncher.util.MAX_HOME_ROW_SPACING_DP
import io.github.agaruppa.minislauncher.util.MIN_HOME_ROW_SPACING_DP
import io.github.agaruppa.minislauncher.util.MIN_CLOCK_SIZE_SP
import io.github.agaruppa.minislauncher.util.MIN_DATE_TEXT_SIZE_SP
import io.github.agaruppa.minislauncher.util.MIN_WEATHER_TEXT_SIZE_SP
import io.github.agaruppa.minislauncher.util.MIN_WIDGET_SPACING_DP
import io.github.agaruppa.minislauncher.util.MIN_WIDGET_OFFSET_X_DP
import io.github.agaruppa.minislauncher.util.MAX_QUICK_CHIPS_OFFSET_X_DP
import io.github.agaruppa.minislauncher.util.MIN_QUICK_CHIPS_OFFSET_X_DP
import io.github.agaruppa.minislauncher.util.QuickChipsPosition
import io.github.agaruppa.minislauncher.util.MIN_FOLDER_CARD_SIDE_INSET_DP
import io.github.agaruppa.minislauncher.util.MAX_FOLDER_CARD_SIDE_INSET_DP
import io.github.agaruppa.minislauncher.util.MIN_HOME_OFFSET_X_DP
import io.github.agaruppa.minislauncher.util.MIN_HOME_OFFSET_Y_DP
import io.github.agaruppa.minislauncher.util.MAX_BUTTON_URL_LABEL_LENGTH
import io.github.agaruppa.minislauncher.util.MAX_NIAGARA_BUTTON_OFFSET_X_DP
import io.github.agaruppa.minislauncher.util.MAX_NIAGARA_BUTTON_OFFSET_Y_DP
import io.github.agaruppa.minislauncher.util.MIN_NIAGARA_BUTTON_OFFSET_X_DP
import io.github.agaruppa.minislauncher.util.MIN_NIAGARA_BUTTON_OFFSET_Y_DP
import io.github.agaruppa.minislauncher.util.normalizeButtonUrl
import io.github.agaruppa.minislauncher.util.FavoritesDisplayMode
import io.github.agaruppa.minislauncher.util.FolderIconStyle
import io.github.agaruppa.minislauncher.util.ThemeMode
import io.github.agaruppa.minislauncher.util.WallpaperBackground
import io.github.agaruppa.minislauncher.util.isSafeFileName
import io.github.agaruppa.minislauncher.ui.theme.ColorSchemePreset
import io.github.agaruppa.minislauncher.ui.theme.CustomColorScheme
import io.github.agaruppa.minislauncher.ui.theme.PaletteOverrides
import io.github.agaruppa.minislauncher.ui.theme.TextColorChoice
import io.github.agaruppa.minislauncher.ui.theme.normalizeDesktopColorHex
import io.github.agaruppa.minislauncher.util.VibrationStrength
import io.github.agaruppa.minislauncher.util.WebSearchEngine

private const val MAX_FONT_NAME_LENGTH = 120

/**
 * Plain settings a backup carries, named after their DataStore keys. Settings that point at
 * apps (hidden apps, names, quick chips, gestures, corner button apps) are handled apart
 * because their app keys must be remapped. Widget ids and search history are never included;
 * widgets are only listed by package, the imported font file travels as base64.
 */
sealed class BackupSetting(val name: String) {
    class Flag(val key: Preferences.Key<Boolean>) : BackupSetting(key.name)

    class Number(val key: Preferences.Key<Int>, val range: IntRange) : BackupSetting(key.name)

    /** [normalize] returns the stored string, or null for a value this build does not accept. */
    class Choice(
        val key: Preferences.Key<String>,
        val normalize: (String) -> String?,
    ) : BackupSetting(key.name)

    companion object {
        val all: List<BackupSetting> = listOf(
            Flag(PrefsRepository.HIDE_STATUS_BAR),
            Flag(PrefsRepository.HIDE_NAV_BAR),
            Flag(PrefsRepository.LEFT_HAND_MODE),
            Flag(PrefsRepository.ALPHABET_ON_BOTH_SIDES),
            Flag(PrefsRepository.SHOW_MEDIA_WIDGET),
            Flag(PrefsRepository.SHOW_NOTIFICATION_PREVIEWS),
            Flag(PrefsRepository.INLINE_NOTIFICATIONS_FAVORITES),
            Flag(PrefsRepository.INLINE_NOTIFICATIONS_FOLDERS),
            Flag(PrefsRepository.INLINE_NOTIFICATIONS_APP_LIST),
            Flag(PrefsRepository.DOUBLE_TAP_TO_LOCK),
            Flag(PrefsRepository.SHOW_ALPHABET_ON_HOME),
            Flag(PrefsRepository.SHOW_HOME_WIDGETS),
            Flag(PrefsRepository.SHOW_QUICK_CHIPS),
            Flag(PrefsRepository.SHOW_FAVORITE_LABELS),
            Flag(PrefsRepository.WIDGET_MONOCHROME_THEME),
            Flag(PrefsRepository.SEPARATE_TEXT_SIZES),
            Flag(PrefsRepository.SEARCH_CONTACTS),
            Flag(PrefsRepository.NIAGARA_BUTTON_ENABLED),
            Flag(PrefsRepository.WEATHER_ENABLED),
            Flag(PrefsRepository.SHOW_BATTERY_PERCENT),
            Flag(PrefsRepository.HAPTICS_ENABLED),
            Flag(PrefsRepository.HAPTICS_RAIL_ENABLED),
            Flag(PrefsRepository.HAPTICS_HOME_ENABLED),
            Number(PrefsRepository.TEXT_SIZE_SCALE, MIN_TEXT_SCALE_PERCENT..MAX_TEXT_SCALE_PERCENT),
            Number(PrefsRepository.HOME_TEXT_SIZE_SP, MIN_AREA_TEXT_SP..MAX_AREA_TEXT_SP),
            Number(PrefsRepository.DRAWER_TEXT_SIZE_SP, MIN_AREA_TEXT_SP..MAX_AREA_TEXT_SP),
            Number(PrefsRepository.WALLPAPER_DIM_PERCENT, 0..70),
            Number(PrefsRepository.WALLPAPER_BLUR_PERCENT, 0..100),
            Number(PrefsRepository.CLOCK_SIZE_SP, MIN_CLOCK_SIZE_SP..MAX_CLOCK_SIZE_SP),
            Number(PrefsRepository.DATE_TEXT_SIZE_SP, MIN_DATE_TEXT_SIZE_SP..MAX_DATE_TEXT_SIZE_SP),
            Number(
                PrefsRepository.WEATHER_TEXT_SIZE_SP,
                MIN_WEATHER_TEXT_SIZE_SP..MAX_WEATHER_TEXT_SIZE_SP,
            ),
            Number(PrefsRepository.WIDGET_SPACING_TOP_DP, MIN_WIDGET_SPACING_DP..MAX_WIDGET_SPACING_DP),
            Number(PrefsRepository.WIDGET_SPACING_BOTTOM_DP, MIN_WIDGET_SPACING_DP..MAX_WIDGET_SPACING_DP),
            Number(PrefsRepository.WIDGET_OFFSET_X_DP, MIN_WIDGET_OFFSET_X_DP..MAX_WIDGET_OFFSET_X_DP),
            Number(
                PrefsRepository.QUICK_CHIPS_OFFSET_X_DP,
                MIN_QUICK_CHIPS_OFFSET_X_DP..MAX_QUICK_CHIPS_OFFSET_X_DP,
            ),
            Number(PrefsRepository.HOME_OFFSET_X_DP, MIN_HOME_OFFSET_X_DP..MAX_HOME_OFFSET_X_DP),
            Number(PrefsRepository.HOME_OFFSET_Y_DP, MIN_HOME_OFFSET_Y_DP..MAX_HOME_OFFSET_Y_DP),
            Number(PrefsRepository.HOME_ROW_SPACING_DP, MIN_HOME_ROW_SPACING_DP..MAX_HOME_ROW_SPACING_DP),
            Number(
                PrefsRepository.HOME_CONTENT_PADDING_START_DP,
                MIN_HOME_CONTENT_PADDING_DP..MAX_HOME_CONTENT_PADDING_DP,
            ),
            Number(
                PrefsRepository.HOME_CONTENT_PADDING_END_DP,
                MIN_HOME_CONTENT_PADDING_DP..MAX_HOME_CONTENT_PADDING_DP,
            ),
            Number(
                PrefsRepository.FOLDER_CARD_SIDE_INSET_DP,
                MIN_FOLDER_CARD_SIDE_INSET_DP..MAX_FOLDER_CARD_SIDE_INSET_DP,
            ),
            Number(
                PrefsRepository.NIAGARA_BUTTON_OFFSET_X_DP,
                MIN_NIAGARA_BUTTON_OFFSET_X_DP..MAX_NIAGARA_BUTTON_OFFSET_X_DP,
            ),
            Number(
                PrefsRepository.NIAGARA_BUTTON_OFFSET_Y_DP,
                MIN_NIAGARA_BUTTON_OFFSET_Y_DP..MAX_NIAGARA_BUTTON_OFFSET_Y_DP,
            ),
            Number(PrefsRepository.ALPHABET_RAIL_POSITION_PERCENT, 0..100),
            Number(PrefsRepository.WIDGET_CORNER_RADIUS_DP, WIDGET_CORNER_RADIUS_AUTO..MAX_WIDGET_CORNER_RADIUS_DP),
            Choice(PrefsRepository.HAPTICS_STRENGTH) { id ->
                VibrationStrength.entries.idOrNull(id) { it.id }
            },
            Choice(PrefsRepository.THEME_MODE) { id -> ThemeMode.entries.idOrNull(id) { it.id } },
            // Colors: the scheme id, the owner's own `#RRGGBB:#AABBCC` and the desktop background.
            Choice(PrefsRepository.COLOR_SCHEME) { id ->
                ColorSchemePreset.entries.idOrNull(id) { it.id }
            },
            Choice(PrefsRepository.COLOR_SCHEME_DARK) { id ->
                ColorSchemePreset.entries.idOrNull(id) { it.id }
            },
            Choice(PrefsRepository.PALETTE_OVERRIDES) { value -> PaletteOverrides.normalize(value) },
            Choice(PrefsRepository.CUSTOM_COLOR_SCHEME) { value ->
                CustomColorScheme.normalize(value)
            },
            Choice(PrefsRepository.TEXT_COLOR) { value -> TextColorChoice.normalize(value) },
            Choice(PrefsRepository.HOME_TEXT_COLOR) { value -> TextColorChoice.normalize(value) },
            Choice(PrefsRepository.WALLPAPER_BACKGROUND) { id ->
                WallpaperBackground.entries.idOrNull(id) { it.id }
            },
            Choice(PrefsRepository.WALLPAPER_COLOR) { value -> normalizeDesktopColorHex(value) },
            // Only the plain file name travels; the picture itself stays on the phone and a
            // missing file falls back to the solid colour after a restore.
            Choice(PrefsRepository.WALLPAPER_IMAGE) { name ->
                name.trim().takeIf { it.isSafeFileName() }
            },
            Choice(PrefsRepository.CLOCK_STYLE) { id -> ClockStyle.entries.idOrNull(id) { it.id } },
            Choice(PrefsRepository.CLOCK_FORMAT) { id -> ClockFormat.entries.idOrNull(id) { it.id } },
            Choice(PrefsRepository.CLOCK_FONT_PRESET) { id -> ClockFontPreset.entries.idOrNull(id) { it.id } },
            Choice(PrefsRepository.UI_FONT) { id -> AppFontPreset.entries.idOrNull(id) { it.id } },
            // Display names of the imported font file; the file itself rides along separately.
            Choice(PrefsRepository.CLOCK_FONT_CUSTOM_NAME) { name ->
                name.trim().take(MAX_FONT_NAME_LENGTH).takeIf { it.isNotEmpty() }
            },
            Choice(PrefsRepository.UI_FONT_CUSTOM_NAME) { name ->
                name.trim().take(MAX_FONT_NAME_LENGTH).takeIf { it.isNotEmpty() }
            },
            Choice(PrefsRepository.BOTTOM_BAR_MODE) { id -> BottomBarMode.entries.idOrNull(id) { it.id } },
            Choice(PrefsRepository.WEB_SEARCH_ENGINE) { id -> WebSearchEngine.entries.idOrNull(id) { it.id } },
            Choice(PrefsRepository.WIDGET_CAROUSEL_HEIGHT) { id ->
                WidgetCarouselHeight.entries.idOrNull(id) { it.id }
            },
            Choice(PrefsRepository.FAVORITES_DISPLAY_MODE) { id ->
                FavoritesDisplayMode.entries.idOrNull(id) { it.id }
            },
            Choice(PrefsRepository.FOLDER_ICON_STYLE) { id ->
                FolderIconStyle.entries.idOrNull(id) { it.id }
            },
            Choice(PrefsRepository.QUICK_CHIPS_POSITION) { id ->
                QuickChipsPosition.entries.idOrNull(id) { it.id }
            },
            Choice(PrefsRepository.ICON_PACK_PACKAGE) { id ->
                id.trim().takeIf { it == BUILTIN_OUTLINE_ICON_PACK || isPlausiblePackageName(it) }
            },
            // Niagara Button links: stored as plain text, validated on the way in and out.
            Choice(PrefsRepository.NIAGARA_BUTTON_URL) { id -> normalizeButtonUrl(id) },
            Choice(PrefsRepository.NIAGARA_BUTTON_URL_LABEL) { id ->
                id.trim().take(MAX_BUTTON_URL_LABEL_LENGTH).takeIf { it.isNotEmpty() }
            },
            Choice(PrefsRepository.NIAGARA_BUTTON_SWIPE_URL) { id -> normalizeButtonUrl(id) },
            Choice(PrefsRepository.NIAGARA_BUTTON_SWIPE_URL_LABEL) { id ->
                id.trim().take(MAX_BUTTON_URL_LABEL_LENGTH).takeIf { it.isNotEmpty() }
            },
        )
    }
}

private inline fun <T> List<T>.idOrNull(value: String, id: (T) -> String): String? =
    firstOrNull { id(it) == value }?.let(id)
