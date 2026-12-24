package io.github.agaruppa.minislauncher.ui.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsCategoryTest {

    @Test
    fun `categories are ordered into thirteen distinct groups with unique resources`() {
        val entries = SettingsCategory.entries
        assertEquals(
            listOf(
                SettingsCategory.LANGUAGE,
                SettingsCategory.HOME,
                SettingsCategory.CLOCK_AND_WEATHER,
                SettingsCategory.WIDGETS,
                SettingsCategory.ICONS,
                SettingsCategory.FOLDERS,
                SettingsCategory.NIAGARA_BUTTON,
                SettingsCategory.COLORS,
                SettingsCategory.APPEARANCE,
                SettingsCategory.NOTIFICATIONS,
                SettingsCategory.NAVIGATION_AND_SEARCH,
                SettingsCategory.VIBRATION,
                SettingsCategory.SYSTEM_AND_BACKUP,
            ),
            entries,
        )
        assertEquals(entries.size, entries.map { it.titleRes }.toSet().size)
        assertEquals(entries.size, entries.map { it.subtitleRes }.toSet().size)
        assertEquals(entries.size, entries.map { it.iconRes }.toSet().size)
    }

    @Test
    fun `language is the first category of the hub`() {
        assertEquals(SettingsCategory.LANGUAGE, SettingsCategory.entries.first())
    }

    @Test
    fun `needsAttention is false for every category when no permissions are missing`() {
        SettingsCategory.entries.forEach { category ->
            assertFalse(
                category.needsAttention(
                    notifAccessMissing = false,
                    accessibilityMissing = false,
                    contactsPermissionMissing = false,
                ),
            )
        }
    }

    @Test
    fun `needsAttention flags only Notifications when notification access is missing`() {
        assertTrue(
            SettingsCategory.NOTIFICATIONS.needsAttention(
                notifAccessMissing = true,
                accessibilityMissing = false,
                contactsPermissionMissing = false,
            ),
        )
        SettingsCategory.entries
            .filter { it != SettingsCategory.NOTIFICATIONS }
            .forEach { category ->
                assertFalse(
                    category.name,
                    category.needsAttention(
                        notifAccessMissing = true,
                        accessibilityMissing = false,
                        contactsPermissionMissing = false,
                    ),
                )
            }
    }

    @Test
    fun `needsAttention flags Navigation and Search when accessibility or contacts permission is missing`() {
        assertTrue(
            SettingsCategory.NAVIGATION_AND_SEARCH.needsAttention(
                notifAccessMissing = false,
                accessibilityMissing = true,
                contactsPermissionMissing = false,
            ),
        )
        assertTrue(
            SettingsCategory.NAVIGATION_AND_SEARCH.needsAttention(
                notifAccessMissing = false,
                accessibilityMissing = false,
                contactsPermissionMissing = true,
            ),
        )
        SettingsCategory.entries
            .filter { it != SettingsCategory.NAVIGATION_AND_SEARCH }
            .forEach { category ->
                assertFalse(
                    category.name,
                    category.needsAttention(
                        notifAccessMissing = false,
                        accessibilityMissing = true,
                        contactsPermissionMissing = true,
                    ),
                )
            }
    }

    @Test
    fun `formatInlineNotificationsSummary returns Off when none enabled`() {
        assertEquals(
            "Off",
            formatInlineNotificationsSummary(
                favorites = false,
                folders = false,
                appList = false,
                favoritesLabel = "Favorites",
                foldersLabel = "Folders",
                appListLabel = "App list",
                offLabel = "Off",
            ),
        )
    }

    @Test
    fun `formatInlineNotificationsSummary joins enabled surfaces in order`() {
        assertEquals(
            "Folders",
            formatInlineNotificationsSummary(
                favorites = false,
                folders = true,
                appList = false,
                favoritesLabel = "Favorites",
                foldersLabel = "Folders",
                appListLabel = "App list",
                offLabel = "Off",
            ),
        )
        assertEquals(
            "Favorites, Folders, App list",
            formatInlineNotificationsSummary(
                favorites = true,
                folders = true,
                appList = true,
                favoritesLabel = "Favorites",
                foldersLabel = "Folders",
                appListLabel = "App list",
                offLabel = "Off",
            ),
        )
    }
}
