package io.github.agaruppa.minislauncher.ui.settings

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import io.github.agaruppa.minislauncher.R

internal enum class SettingsCategory(
    @param:StringRes val titleRes: Int,
    @param:StringRes val subtitleRes: Int,
    @param:DrawableRes val iconRes: Int,
) {
    LANGUAGE(
        titleRes = R.string.settings_language,
        subtitleRes = R.string.settings_category_language_desc,
        iconRes = R.drawable.ic_keyboard,
    ),
    HOME(
        titleRes = R.string.settings_category_home,
        subtitleRes = R.string.settings_category_home_desc,
        iconRes = R.drawable.ic_home,
    ),
    CLOCK_AND_WEATHER(
        titleRes = R.string.settings_category_clock_weather,
        subtitleRes = R.string.settings_category_clock_weather_desc,
        iconRes = R.drawable.ic_history,
    ),
    WIDGETS(
        titleRes = R.string.settings_category_widgets,
        subtitleRes = R.string.settings_category_widgets_desc,
        iconRes = R.drawable.ic_checklist,
    ),
    ICONS(
        titleRes = R.string.settings_category_icons,
        subtitleRes = R.string.settings_category_icons_desc,
        iconRes = R.drawable.ic_apps,
    ),
    FOLDERS(
        titleRes = R.string.settings_section_folders,
        subtitleRes = R.string.settings_category_folders_desc,
        iconRes = R.drawable.ic_folder,
    ),
    NIAGARA_BUTTON(
        titleRes = R.string.settings_section_niagara_button,
        subtitleRes = R.string.settings_category_niagara_button_desc,
        iconRes = R.drawable.ic_add,
    ),
    COLORS(
        titleRes = R.string.settings_section_colors,
        subtitleRes = R.string.settings_category_colors_desc,
        iconRes = R.drawable.ic_colors,
    ),
    APPEARANCE(
        titleRes = R.string.settings_section_appearance,
        subtitleRes = R.string.settings_category_appearance_desc,
        iconRes = R.drawable.ic_palette,
    ),
    NOTIFICATIONS(
        titleRes = R.string.settings_section_notifications,
        subtitleRes = R.string.settings_category_notifications_desc,
        iconRes = R.drawable.ic_notifications,
    ),
    NAVIGATION_AND_SEARCH(
        titleRes = R.string.settings_category_navigation_search,
        subtitleRes = R.string.settings_category_navigation_search_desc,
        iconRes = R.drawable.ic_search,
    ),
    VIBRATION(
        titleRes = R.string.settings_section_vibration,
        subtitleRes = R.string.settings_category_vibration_desc,
        iconRes = R.drawable.ic_voice_wave,
    ),
    SYSTEM_AND_BACKUP(
        titleRes = R.string.settings_category_system_backup,
        subtitleRes = R.string.settings_category_system_backup_desc,
        iconRes = R.drawable.ic_settings,
    ),
}

internal fun SettingsCategory.needsAttention(
    notifAccessMissing: Boolean,
    accessibilityMissing: Boolean,
    contactsPermissionMissing: Boolean,
): Boolean = when (this) {
    SettingsCategory.NOTIFICATIONS -> notifAccessMissing
    SettingsCategory.NAVIGATION_AND_SEARCH -> accessibilityMissing || contactsPermissionMissing
    SettingsCategory.LANGUAGE,
    SettingsCategory.HOME,
    SettingsCategory.CLOCK_AND_WEATHER,
    SettingsCategory.WIDGETS,
    SettingsCategory.ICONS,
    SettingsCategory.FOLDERS,
    SettingsCategory.NIAGARA_BUTTON,
    SettingsCategory.COLORS,
    SettingsCategory.APPEARANCE,
    SettingsCategory.VIBRATION,
    SettingsCategory.SYSTEM_AND_BACKUP,
    -> false
}
