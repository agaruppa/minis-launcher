package io.github.agaruppa.minislauncher.data.backup

import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.mutablePreferencesOf
import io.github.agaruppa.minislauncher.data.model.AppInfo
import io.github.agaruppa.minislauncher.data.model.FavoriteApp
import io.github.agaruppa.minislauncher.data.model.HomeShortcut
import io.github.agaruppa.minislauncher.data.model.StoredHomeWidget
import io.github.agaruppa.minislauncher.data.model.serializeStoredHomeWidgets
import io.github.agaruppa.minislauncher.data.repository.PrefsRepository
import io.github.agaruppa.minislauncher.util.AppFontPreset
import io.github.agaruppa.minislauncher.util.AppLocale
import io.github.agaruppa.minislauncher.util.ClockFontPreset
import io.github.agaruppa.minislauncher.util.VibrationStrength
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

/**
 * Guards the backup against forgetting a setting: every DataStore key is either carried by a
 * backup or named here as a deliberate exception, and the list of keys in [PrefsRepository]
 * itself is checked against the source, so a newly declared key cannot slip through.
 */
@RunWith(RobolectricTestRunner::class)
class BackupParityTest {

    /** Keys a backup leaves out on purpose, each for a reason that is written down here. */
    private val exempt: Map<String, String> = mapOf(
        PrefsRepository.AUTO_ORGANIZE_V1_DONE.name to "one-shot migration flag, true only on an old install",
        PrefsRepository.AUTO_ORGANIZE_V2_DONE.name to "one-shot migration flag, true only on an old install",
        PrefsRepository.HOME_WIDGETS_RAW.name to
            "widget ids belong to the device; widgets are listed in the file by package instead",
    )

    private val BackupSetting.prefKey: Preferences.Key<*>
        get() = when (this) {
            is BackupSetting.Flag -> key
            is BackupSetting.Number -> key
            is BackupSetting.Choice -> key
        }

    private fun resDir(): File? {
        var dir: File? = File(System.getProperty("user.dir") ?: ".").absoluteFile
        repeat(4) {
            val candidate = File(dir, "src/main/java/io/github/agaruppa/minislauncher/data/repository/PrefsRepository.kt")
            if (candidate.isFile) return candidate
            dir = dir?.parentFile ?: return null
        }
        return null
    }

    @Test
    fun `every DataStore key is carried by a backup or listed as exempt`() {
        val all = PrefsRepository.ALL_KEYS.map { it.name }.toSet()
        val carried = (BackupSetting.all.map { it.prefKey.name } + RESTORED_PREF_KEYS.map { it.name }).toSet()

        assertEquals("keys missing from the backup", emptySet<String>(), all - carried - exempt.keys)
        assertEquals("keys in the backup that no longer exist", emptySet<String>(), carried - all)
        assertEquals("exempt keys that no longer exist", emptySet<String>(), exempt.keys - all)
        // No key may be both carried and exempt: an exception must be a real exception.
        assertEquals(emptySet<String>(), exempt.keys intersect carried)
    }

    @Test
    fun `ALL_KEYS matches the keys declared in PrefsRepository`() {
        val source = resDir() ?: return
        val declared = Regex("""(?:boolean|int|long|float|double|string|stringSet)PreferencesKey\("([^"]+)"\)""")
            .findAll(source.readText())
            .map { it.groupValues[1] }
            .toSet()
        assertTrue("no keys found in PrefsRepository.kt", declared.isNotEmpty())
        assertEquals(declared, PrefsRepository.ALL_KEYS.map { it.name }.toSet())
    }

    private val phone = ProfileSerials(personal = 0L, work = 10L)

    private fun app(pkg: String, serial: Long = 0L) = AppInfo(
        appLabel = pkg.substringAfterLast('.').replaceFirstChar { it.uppercase() },
        packageName = pkg,
        activityClassName = "$pkg.Main",
        userHandle = android.os.Process.myUserHandle(),
        userSerialNumber = serial,
        isWorkProfile = serial == 10L,
        isPrivateSpace = false,
    )

    private fun target(apps: List<AppInfo>, hasCustomFont: Boolean = false) = RestoreTarget(
        profiles = phone,
        installedApps = apps.associateBy { it.appKey },
        isIconPackAvailable = { false },
        hasCustomFont = hasCustomFont,
        availableLanguages = setOf(AppLocale.SYSTEM, "en"),
        folderFallbackName = "Folder",
    )

    @Test
    fun `ui font choice carries every bundled font and drops unknown ids`() {
        listOf("inter", "jost", "poppins", "literata", "atkinson", "system", "custom").forEach { id ->
            val settings = exportSettings(
                mutablePreferencesOf(PrefsRepository.UI_FONT to id),
                phone,
            )
            assertEquals(id, settings.choices["ui_font"])

            val plan = planRestore(
                LauncherBackup(
                    appVersion = "1.0.15",
                    language = "en",
                    settings = settings,
                    home = emptyList(),
                    todos = null,
                    shortcuts = null,
                    fontFile = null,
                ),
                target(emptyList(), hasCustomFont = true),
            )
            assertEquals(id, plan.prefValues[PrefsRepository.UI_FONT])
        }

        val junk = exportSettings(
            mutablePreferencesOf(PrefsRepository.UI_FONT to "comic_sans"),
            phone,
        )
        assertNull(junk.choices["ui_font"])
    }

    private fun roundTrip(backup: LauncherBackup): LauncherBackup =
        (decodeLauncherBackup(encodeLauncherBackup(backup)) as BackupDecodeResult.Success).backup

    @Test
    fun `corner button apps, shortcuts, widgets and the font round-trip`() {
        val prefs = mutablePreferencesOf(
            PrefsRepository.NIAGARA_BUTTON_APP_KEY to "com.mail.app|0",
            PrefsRepository.NIAGARA_BUTTON_SWIPE_APP_KEY to "com.chat.app|10",
            PrefsRepository.CLOCK_FONT_PRESET to ClockFontPreset.CUSTOM.id,
            PrefsRepository.CLOCK_FONT_CUSTOM_NAME to "My Clock.ttf",
            PrefsRepository.UI_FONT to AppFontPreset.LITERATA.id,
            PrefsRepository.UI_FONT_CUSTOM_NAME to "My Clock.ttf",
            PrefsRepository.HOME_WIDGETS_RAW to serializeStoredHomeWidgets(
                listOf(
                    StoredHomeWidget(appWidgetId = 5, packageName = "com.weather.app", userSerialNumber = 0L),
                    StoredHomeWidget(appWidgetId = 6, packageName = "com.clock.app", userSerialNumber = 10L),
                    StoredHomeWidget(appWidgetId = 7, packageName = "com.private.app", userSerialNumber = 99L),
                ),
            ),
        )
        val settings = exportSettings(prefs, phone)
        assertEquals("app:com.mail.app|personal", settings.niagaraTapApp)
        assertEquals("app:com.chat.app|work", settings.niagaraSwipeApp)
        assertEquals(
            listOf(
                PortableAppKey("com.weather.app", BackupProfile.PERSONAL),
                PortableAppKey("com.clock.app", BackupProfile.WORK),
            ),
            settings.homeWidgets,
        )

        val backup = roundTrip(
            LauncherBackup(
                appVersion = "1.0.2",
                language = "en",
                settings = settings,
                home = listOf(
                    BackupHomeEntry.App(BackupApp(PortableAppKey("com.mail.app", BackupProfile.PERSONAL), null, "Mail")),
                ),
                todos = null,
                shortcuts = exportShortcuts(
                    listOf(
                        HomeShortcut(position = 3, packageName = "com.chat.app", shortcutId = "new_chat", label = "New chat", userHandleString = "10"),
                        HomeShortcut(position = 1, packageName = "com.mail.app", shortcutId = "compose", label = "Compose", userHandleString = "0"),
                        HomeShortcut(position = 2, packageName = "com.gone.app", shortcutId = "x", label = "X", userHandleString = "0"),
                    ),
                    phone,
                ),
                fontFile = "AAECAwQ=",
            ),
        )

        assertEquals("AAECAwQ=", backup.fontFile)
        assertEquals("My Clock.ttf", backup.settings.choices[PrefsRepository.CLOCK_FONT_CUSTOM_NAME.name])
        assertEquals("literata", backup.settings.choices[PrefsRepository.UI_FONT.name])
        assertEquals("My Clock.ttf", backup.settings.choices[PrefsRepository.UI_FONT_CUSTOM_NAME.name])
        assertEquals(2, backup.settings.homeWidgets.size)
        assertEquals(listOf("compose", "x", "new_chat"), backup.shortcuts?.map { it.shortcutId })

        val installed = listOf(app("com.mail.app"), app("com.chat.app", serial = 10L))
        val plan = planRestore(backup, target(installed, hasCustomFont = true))
        assertEquals("com.mail.app|0", plan.prefValues[PrefsRepository.NIAGARA_BUTTON_APP_KEY])
        assertEquals("com.chat.app|10", plan.prefValues[PrefsRepository.NIAGARA_BUTTON_SWIPE_APP_KEY])
        assertEquals(ClockFontPreset.CUSTOM.id, plan.prefValues[PrefsRepository.CLOCK_FONT_PRESET])
        assertEquals("My Clock.ttf", plan.prefValues[PrefsRepository.CLOCK_FONT_CUSTOM_NAME])
        assertEquals(AppFontPreset.LITERATA.id, plan.prefValues[PrefsRepository.UI_FONT])
        assertEquals("My Clock.ttf", plan.prefValues[PrefsRepository.UI_FONT_CUSTOM_NAME])
        // Widgets are only listed in the file: import never rewrites the widget list.
        assertFalse(PrefsRepository.HOME_WIDGETS_RAW in plan.prefValues)
        assertEquals(
            listOf("com.mail.app|0|compose", "com.chat.app|10|new_chat"),
            plan.shortcuts?.map { it.shortcutKey },
        )
        // The uninstalled app of a shortcut is counted like any other skipped app.
        assertEquals(1, plan.skippedApps)

        // Without the font file the font preset falls back to the default, as before.
        val noFont = planRestore(backup, target(installed, hasCustomFont = false))
        assertFalse(PrefsRepository.CLOCK_FONT_PRESET in noFont.prefValues)
    }

    @Test
    fun `the vibration switches and strength survive a backup round-trip`() {
        val prefs = mutablePreferencesOf(
            PrefsRepository.HAPTICS_ENABLED to false,
            PrefsRepository.HAPTICS_RAIL_ENABLED to true,
            PrefsRepository.HAPTICS_HOME_ENABLED to false,
            PrefsRepository.HAPTICS_STRENGTH to VibrationStrength.STRONG.id,
        )
        val settings = exportSettings(prefs, phone)
        assertEquals(false, settings.flags[PrefsRepository.HAPTICS_ENABLED.name])
        assertEquals(true, settings.flags[PrefsRepository.HAPTICS_RAIL_ENABLED.name])
        assertEquals(false, settings.flags[PrefsRepository.HAPTICS_HOME_ENABLED.name])
        assertEquals(VibrationStrength.STRONG.id, settings.choices[PrefsRepository.HAPTICS_STRENGTH.name])

        val backup = roundTrip(
            LauncherBackup(
                appVersion = "1.0.6",
                language = "en",
                settings = settings,
                home = emptyList(),
                todos = null,
            ),
        )
        val plan = planRestore(backup, target(emptyList()))
        assertEquals(false, plan.prefValues[PrefsRepository.HAPTICS_ENABLED])
        assertEquals(true, plan.prefValues[PrefsRepository.HAPTICS_RAIL_ENABLED])
        assertEquals(false, plan.prefValues[PrefsRepository.HAPTICS_HOME_ENABLED])
        assertEquals(VibrationStrength.STRONG.id, plan.prefValues[PrefsRepository.HAPTICS_STRENGTH])
    }

    @Test
    fun `a vibration strength the build does not know is dropped instead of restored`() {
        val prefs = mutablePreferencesOf(
            PrefsRepository.HAPTICS_STRENGTH to "shiver",
            PrefsRepository.HAPTICS_ENABLED to true,
        )
        val settings = exportSettings(prefs, phone)
        assertNull(settings.choices[PrefsRepository.HAPTICS_STRENGTH.name])
        assertEquals(true, settings.flags[PrefsRepository.HAPTICS_ENABLED.name])

        val backup = roundTrip(
            LauncherBackup(
                appVersion = "1.0.6",
                language = "en",
                settings = BackupSettingValues(
                    flags = mapOf(PrefsRepository.HAPTICS_ENABLED.name to true),
                    choices = mapOf(PrefsRepository.HAPTICS_STRENGTH.name to "shiver"),
                ),
                home = emptyList(),
                todos = null,
            ),
        )
        val plan = planRestore(backup, target(emptyList()))
        assertNull(plan.prefValues[PrefsRepository.HAPTICS_STRENGTH])
    }

    @Test
    fun `an app bound to the corner button that is gone is dropped`() {
        val backup = LauncherBackup(
            appVersion = null,
            language = null,
            settings = BackupSettingValues(
                niagaraTapApp = "app:com.gone.app|personal",
                niagaraSwipeApp = "app:com.gone.app|work",
            ),
            home = emptyList(),
            todos = null,
        )
        val plan = planRestore(backup, target(listOf(app("com.mail.app"))))
        assertNull(plan.prefValues[PrefsRepository.NIAGARA_BUTTON_APP_KEY])
        assertNull(plan.prefValues[PrefsRepository.NIAGARA_BUTTON_SWIPE_APP_KEY])
        assertEquals(2, plan.skippedApps)
    }

    @Test
    fun `a file written before shortcuts, font and corner button apps still imports`() {
        val old = """
            {
              "format": "$BACKUP_FORMAT",
              "version": 1,
              "appVersion": "1.0.1",
              "language": "en",
              "settings": {
                "left_hand_mode": true,
                "swipe_right_action": "app:com.mail.app|personal",
                "muted_hub_packages": ["com.chat.app"]
              },
              "home": [
                {"type": "app", "package": "com.mail.app", "profile": "personal", "name": "Mail"}
              ],
              "todos": []
            }
        """.trimIndent()
        val backup = (decodeLauncherBackup(old) as BackupDecodeResult.Success).backup

        assertNull("an old file has no shortcuts section", backup.shortcuts)
        assertNull(backup.fontFile)
        assertTrue(backup.settings.homeWidgets.isEmpty())
        assertNull(backup.settings.niagaraTapApp)
        assertEquals(true, backup.settings.flags[PrefsRepository.LEFT_HAND_MODE.name])

        val plan = planRestore(backup, target(listOf(app("com.mail.app"))))
        assertNull("no shortcuts section keeps the current shortcuts", plan.shortcuts)
        assertEquals(true, plan.prefValues[PrefsRepository.LEFT_HAND_MODE])
        assertEquals("app:com.mail.app|0", plan.prefValues[PrefsRepository.SWIPE_RIGHT_ACTION])
        assertEquals(1, plan.favorites.size)

        // An empty section is a real answer: it clears the shortcuts.
        val empty = (decodeLauncherBackup(old.replace("\"todos\": []", "\"shortcuts\": [], \"todos\": []")) as
            BackupDecodeResult.Success).backup
        assertEquals(emptyList<BackupShortcut>(), empty.shortcuts)
        assertEquals(emptyList<HomeShortcut>(), planRestore(empty, target(listOf(app("com.mail.app")))).shortcuts)
    }

    @Test
    fun `broken font data and broken shortcut entries are dropped one by one`() {
        val json = """
            {
              "format": "$BACKUP_FORMAT",
              "version": 1,
              "settings": {
                "niagara_button_app_key": "not an app",
                "home_widgets": ["com.weather.app|personal", "../etc|personal", "com.weather.app|private", 7]
              },
              "home": [],
              "shortcuts": [
                {"package": "com.mail.app", "profile": "personal", "id": "compose", "name": "Compose"},
                {"package": "com.mail.app", "profile": "private", "id": "x", "name": "X"},
                {"package": "not a package", "profile": "personal", "id": "y", "name": "Y"},
                {"package": "com.mail.app", "profile": "personal", "id": ""},
                "junk"
              ],
              "fontFile": "this is not base64 !!!"
            }
        """.trimIndent()
        val backup = (decodeLauncherBackup(json) as BackupDecodeResult.Success).backup

        assertNull(backup.settings.niagaraTapApp)
        assertEquals(listOf(PortableAppKey("com.weather.app", BackupProfile.PERSONAL)), backup.settings.homeWidgets)
        assertEquals(listOf("compose"), backup.shortcuts?.map { it.shortcutId })
        assertNull(backup.fontFile)
    }

    @Test
    fun `the show-battery switch is carried by a backup and restored`() {
        // The key has to be in the allow-list, otherwise the parity test above fails.
        assertTrue(
            BackupSetting.all.any { it.name == PrefsRepository.SHOW_BATTERY_PERCENT.name },
        )
        assertTrue(RESTORED_PREF_KEYS.any { it.name == PrefsRepository.SHOW_BATTERY_PERCENT.name })

        val prefs = mutablePreferencesOf(PrefsRepository.SHOW_BATTERY_PERCENT to false)
        val settings = exportSettings(prefs, phone)
        assertEquals(false, settings.flags[PrefsRepository.SHOW_BATTERY_PERCENT.name])

        val backup = roundTrip(
            LauncherBackup(
                appVersion = "1.0.14",
                language = "en",
                settings = settings,
                home = emptyList(),
                todos = null,
            ),
        )
        val plan = planRestore(backup, target(emptyList()))
        assertEquals(false, plan.prefValues[PrefsRepository.SHOW_BATTERY_PERCENT])
    }

}
