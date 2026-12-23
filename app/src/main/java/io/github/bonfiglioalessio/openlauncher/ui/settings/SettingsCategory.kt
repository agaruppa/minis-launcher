package io.github.bonfiglioalessio.openlauncher.ui.settings

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import io.github.bonfiglioalessio.openlauncher.R

internal enum class SettingsCategory(
    @param:StringRes val titleRes: Int,
    @param:StringRes val subtitleRes: Int,
    @param:DrawableRes val iconRes: Int,
) {
    HOME(
        titleRes = R.string.settings_category_home,
        subtitleRes = R.string.settings_category_home_desc,
        iconRes = R.drawable.ic_home,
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
    SettingsCategory.HOME,
    SettingsCategory.APPEARANCE,
    SettingsCategory.SYSTEM_AND_BACKUP,
    -> false
}
