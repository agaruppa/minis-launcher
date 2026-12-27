package io.github.agaruppa.minislauncher.data.repository

import android.content.Context
import android.content.res.Configuration
import androidx.compose.runtime.Immutable
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import io.github.agaruppa.minislauncher.data.model.APP_LABEL_BASE_SP
import io.github.agaruppa.minislauncher.data.model.DEFAULT_QUICK_CHIPS
import io.github.agaruppa.minislauncher.data.model.DEFAULT_TEXT_SCALE_PERCENT
import io.github.agaruppa.minislauncher.data.model.WIDGET_CORNER_RADIUS_AUTO
import io.github.agaruppa.minislauncher.data.model.areaTextSpForScale
import io.github.agaruppa.minislauncher.data.model.clampAreaTextSp
import io.github.agaruppa.minislauncher.data.model.clampTextScalePercent
import io.github.agaruppa.minislauncher.data.model.clampWidgetCornerRadiusDp
import io.github.agaruppa.minislauncher.data.model.textScaleForAreaSp
import io.github.agaruppa.minislauncher.data.model.decodeAppKeyValues
import io.github.agaruppa.minislauncher.data.model.decodeCustomAppLabels
import io.github.agaruppa.minislauncher.data.model.encodeAppKeyValues
import io.github.agaruppa.minislauncher.data.model.encodeCustomAppLabels
import io.github.agaruppa.minislauncher.data.model.sanitizeCustomAppLabel
import io.github.agaruppa.minislauncher.data.model.MAX_HOME_WIDGETS
import io.github.agaruppa.minislauncher.data.model.QuickChip
import io.github.agaruppa.minislauncher.data.model.StoredHomeWidget
import io.github.agaruppa.minislauncher.data.model.WidgetCarouselHeight
import io.github.agaruppa.minislauncher.data.model.parseQuickChips
import io.github.agaruppa.minislauncher.data.model.parseStoredHomeWidgets
import io.github.agaruppa.minislauncher.data.model.serializeQuickChips
import io.github.agaruppa.minislauncher.data.model.serializeStoredHomeWidgets
import io.github.agaruppa.minislauncher.util.BottomBarMode
import io.github.agaruppa.minislauncher.util.AppFontPreset
import io.github.agaruppa.minislauncher.util.ClockFontPreset
import io.github.agaruppa.minislauncher.util.ClockFormat
import io.github.agaruppa.minislauncher.util.ClockStyle
import io.github.agaruppa.minislauncher.util.DEFAULT_CLOCK_SIZE_SP
import io.github.agaruppa.minislauncher.util.DEFAULT_DATE_TEXT_SIZE_SP
import io.github.agaruppa.minislauncher.util.DEFAULT_WEATHER_TEXT_SIZE_SP
import io.github.agaruppa.minislauncher.util.DEFAULT_FOLDER_CARD_SIDE_INSET_DP
import io.github.agaruppa.minislauncher.util.DEFAULT_HOME_CONTENT_PADDING_END_DP
import io.github.agaruppa.minislauncher.util.DEFAULT_HOME_CONTENT_PADDING_START_DP
import io.github.agaruppa.minislauncher.util.DEFAULT_HOME_ROW_SPACING_DP
import io.github.agaruppa.minislauncher.util.DEFAULT_WIDGET_SPACING_DP
import io.github.agaruppa.minislauncher.util.DEFAULT_QUICK_CHIPS_OFFSET_X_DP
import io.github.agaruppa.minislauncher.util.DEFAULT_WIDGET_OFFSET_X_DP
import io.github.agaruppa.minislauncher.util.QuickChipsPosition
import io.github.agaruppa.minislauncher.util.clampQuickChipsOffsetXDp
import io.github.agaruppa.minislauncher.util.FavoritesDisplayMode
import io.github.agaruppa.minislauncher.util.FolderIconStyle
import io.github.agaruppa.minislauncher.util.HomeSwipeAction
import io.github.agaruppa.minislauncher.util.HomeSwipeUpAction
import io.github.agaruppa.minislauncher.util.ThemeMode
import io.github.agaruppa.minislauncher.util.WallpaperBackground
import io.github.agaruppa.minislauncher.theme.ThemeExportContract
import io.github.agaruppa.minislauncher.ui.theme.ColorSchemePreset
import io.github.agaruppa.minislauncher.ui.theme.OverrideSlot
import io.github.agaruppa.minislauncher.ui.theme.PaletteOverrides
import io.github.agaruppa.minislauncher.ui.theme.CustomColorScheme
import io.github.agaruppa.minislauncher.ui.theme.DEFAULT_DESKTOP_COLOR_HEX
import io.github.agaruppa.minislauncher.ui.theme.TextColorChoice
import io.github.agaruppa.minislauncher.ui.theme.dynamicPaletteFor
import io.github.agaruppa.minislauncher.ui.theme.normalizeDesktopColorHex
import io.github.agaruppa.minislauncher.ui.theme.paletteFor
import io.github.agaruppa.minislauncher.ui.theme.resolveColorScheme
import io.github.agaruppa.minislauncher.theme.ThemeSnapshot
import io.github.agaruppa.minislauncher.util.VibrationStrength
import io.github.agaruppa.minislauncher.util.WebSearchEngine
import io.github.agaruppa.minislauncher.util.clampClockSizeSp
import io.github.agaruppa.minislauncher.util.clampDateTextSizeSp
import io.github.agaruppa.minislauncher.util.clampWeatherTextSizeSp
import io.github.agaruppa.minislauncher.util.clampWidgetSpacingDp
import io.github.agaruppa.minislauncher.util.clampWidgetOffsetXDp
import io.github.agaruppa.minislauncher.util.clampFolderCardSideInsetDp
import io.github.agaruppa.minislauncher.util.clampHomeOffsetXDp
import io.github.agaruppa.minislauncher.util.clampHomeContentPaddingDp
import io.github.agaruppa.minislauncher.util.clampHomeRowSpacingDp
import io.github.agaruppa.minislauncher.util.clampHomeOffsetYDp
import io.github.agaruppa.minislauncher.util.clampNiagaraButtonOffsetXDp
import io.github.agaruppa.minislauncher.util.clampNiagaraButtonOffsetYDp
import io.github.agaruppa.minislauncher.util.normalizeButtonUrl
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Immutable
data class HomePrefs(
    val hideStatusBar: Boolean = true,
    val hideNavBar: Boolean = true,
    val leftHandMode: Boolean = false,
    val alphabetOnBothSides: Boolean = false,
    val textSizeScale: Float = 1f,
    /** When true, Home and the drawer use [homeTextSizeSp] and [drawerTextSizeSp] instead of [textSizeScale]. */
    val separateTextSizes: Boolean = false,
    val homeTextSizeSp: Int = APP_LABEL_BASE_SP,
    val drawerTextSizeSp: Int = APP_LABEL_BASE_SP,
    val showMediaWidget: Boolean = true,
    val iconPackPackage: String? = null,
    val clockFontPreset: String = ClockFontPreset.JOSEFIN_BOLD.id,
    val clockFontCustomName: String? = null,
    /** Launcher-wide font (`ui_font`); [AppFontPreset.DEFAULT] is Inter. */
    val appFontPreset: String = AppFontPreset.DEFAULT.id,
    val appFontCustomName: String? = null,
    val showNotificationPreviews: Boolean = true,
    /** Tapping an app's badge expands its notifications under the row, per surface. */
    val inlineNotificationsFavorites: Boolean = false,
    val inlineNotificationsFolders: Boolean = false,
    val inlineNotificationsAppList: Boolean = false,
    val wallpaperDimPercent: Int = 0,
    /** Colour scheme of the whole launcher (Settings → Colors), as [ColorSchemePreset.id]. */
    val colorScheme: String = ColorSchemePreset.DEFAULT.id,
    /**
     * Night colour scheme; null keeps [colorScheme] for the night too, exactly like before
     * day and night became separate settings.
     */
    val colorSchemeDark: String? = null,
    /** Colour tweaks of the schemes, see [PaletteOverrides]; empty when nothing is overridden. */
    val paletteOverrides: String = "",
    /** The owner's own scheme, `#RRGGBB:#AABBCC`; only read when [colorScheme] is "custom". */
    val customColorScheme: String = CustomColorScheme.DEFAULT.serialize(),
    /**
     * Text colour (Settings → Colors → Text): `auto`, `light`, `dark` or a `#RRGGBB` value;
     * `auto` keeps the ink that comes with the scheme.
     */
    val textColor: String = TextColorChoice.AUTO.id,
    /**
     * Home screen text colour (Settings → Home): `auto`, `light`, `dark` or a `#RRGGBB` value;
     * `auto` follows the wallpaper brightness and colour scheme.
     */
    val homeTextColor: String = TextColorChoice.AUTO.id,
    /** What fills Home behind the content: "system", "color" or "image". */
    val wallpaperBackground: String = WallpaperBackground.DEFAULT.id,
    /** Solid desktop colour, `#RRGGBB`; the default is the Minis dark background. */
    val wallpaperColor: String = DEFAULT_DESKTOP_COLOR_HEX,
    /** File name of the picked desktop picture inside the launcher's private storage. */
    val wallpaperImage: String? = null,
    /** Softness of the desktop picture, in percent; 0 keeps it sharp. */
    val wallpaperBlurPercent: Int = 0,
    val clockStyle: String = ClockStyle.OUTLINE.id,
    val clockFormat: String = ClockFormat.SYSTEM.id,
    /** Size of the Home clock digits, in sp; every clock style scales with it. */
    val clockSizeSp: Int = DEFAULT_CLOCK_SIZE_SP,
    /** Size of the date line under the clock, in sp. */
    val dateTextSizeSp: Int = DEFAULT_DATE_TEXT_SIZE_SP,
    /** Size of the weather line under the date, in sp. */
    val weatherTextSizeSp: Int = DEFAULT_WEATHER_TEXT_SIZE_SP,
    /** Weather line under the date (Open-Meteo); needs the location permission. */
    val weatherEnabled: Boolean = true,
    /** Battery percentage at the end of the date line; off leaves just the date. */
    val showBatteryPercent: Boolean = true,
    /** Extra gap above the Home widget, in dp, on top of the built-in 14 dp. */
    val widgetSpacingTopDp: Int = DEFAULT_WIDGET_SPACING_DP,
    /** Extra gap below the Home widget, in dp, on top of the built-in 14 dp. */
    val widgetSpacingBottomDp: Int = DEFAULT_WIDGET_SPACING_DP,
    /** Horizontal shift of the Home widget box, in dp (left is negative). */
    val widgetOffsetXDp: Int = DEFAULT_WIDGET_OFFSET_X_DP,
    /** Shift of the whole Home content (clock, date, rows), in dp, on top of the safe insets. */
    val homeOffsetXDp: Int = 0,
    val homeOffsetYDp: Int = 0,
    /** Extra vertical step between the Home list rows, in dp; 0 keeps the default look. */
    val homeRowSpacingDp: Int = DEFAULT_HOME_ROW_SPACING_DP,
    /** Left padding of the Home list, in dp; 24 keeps the default look. */
    val homeContentPaddingStartDp: Int = DEFAULT_HOME_CONTENT_PADDING_START_DP,
    /** Right padding of the Home list, in dp; 24 keeps the default look. */
    val homeContentPaddingEndDp: Int = DEFAULT_HOME_CONTENT_PADDING_END_DP,
    /** Side inset of the Home folder card, in dp: the card is `screenWidth - 2 * inset` wide. */
    val folderCardSideInsetDp: Int = DEFAULT_FOLDER_CARD_SIDE_INSET_DP,
    /** Floating Niagara Button in the bottom-right corner of Home. */
    val niagaraButtonEnabled: Boolean = true,
    /** App the button opens on a tap. Mutually exclusive with [niagaraButtonUrl]. */
    val niagaraButtonAppKey: String? = null,
    /** App the button opens on a swipe up. Mutually exclusive with [niagaraButtonSwipeUrl]. */
    val niagaraButtonSwipeAppKey: String? = null,
    /** Link the button opens on a tap; set instead of an app. */
    val niagaraButtonUrl: String? = null,
    /** Optional name for [niagaraButtonUrl]; the host is shown when it is empty. */
    val niagaraButtonUrlLabel: String? = null,
    /** Link the button opens on a swipe up; set instead of an app. */
    val niagaraButtonSwipeUrl: String? = null,
    /** Optional name for [niagaraButtonSwipeUrl]. */
    val niagaraButtonSwipeUrlLabel: String? = null,
    /** Shift of the Niagara Button only, in dp, on top of the corner placement and the safe areas. */
    val niagaraButtonOffsetXDp: Int = 0,
    val niagaraButtonOffsetYDp: Int = 0,
    val showGeminiBar: Boolean = false,
    val doubleTapToLock: Boolean = false,
    val showAlphabetOnHome: Boolean = false,
    val alphabetRailPositionPercent: Int = 50,
    /** Master switch of the tactile feedback: the alphabet rail and the Home rows. */
    val hapticsEnabled: Boolean = true,
    /** Strength of the tactile ticks, as [VibrationStrength.id]. */
    val hapticsStrength: String = VibrationStrength.DEFAULT.id,
    /** Tick when the alphabet rail moves to another letter. */
    val hapticsRailEnabled: Boolean = true,
    /** Tick when the magnified Home row under the finger changes. */
    val hapticsHomeEnabled: Boolean = true,
    val bottomBarMode: String = BottomBarMode.NONE.id,
    val webSearchEngine: String = WebSearchEngine.DUCKDUCKGO.id,
    /** Search lists matching contacts; also needs READ_CONTACTS. */
    val searchContacts: Boolean = false,
    val swipeRightAction: String? = null,
    val swipeLeftAction: String? = null,
    /** What a swipe up on Home does: null keeps Recents, "recents", "search" or "none". */
    val swipeUpAction: String? = null,
    val showHomeWidgets: Boolean = true,
    val showQuickChips: Boolean = false,
    val quickChips: List<QuickChip> = DEFAULT_QUICK_CHIPS,
    /** Where the quick chips row sits on Home: bottom overlay, under the weather or under the widget. */
    val quickChipsPosition: String = QuickChipsPosition.BOTTOM.id,
    /** Horizontal shift of the quick chips row, in dp (left is negative). */
    val quickChipsOffsetXDp: Int = DEFAULT_QUICK_CHIPS_OFFSET_X_DP,
    val mutedHubPackages: Set<String> = emptySet(),
    val showFavoriteLabels: Boolean = true,
    val favoritesDisplayMode: String = FavoritesDisplayMode.DEFAULT.id,
    /** One icon per folder: 2x2 app preview (default) or the folder category glyph. */
    val folderIconStyle: String = FolderIconStyle.GRID.id,
    val homeWidgets: List<StoredHomeWidget> = emptyList(),
    val widgetCarouselHeight: String = WidgetCarouselHeight.MEDIUM.id,
    val widgetMonochromeTheme: Boolean = true,
    val widgetCornerRadiusDp: Int = WIDGET_CORNER_RADIUS_AUTO,
) {
    val resolvedFavoritesDisplayMode: FavoritesDisplayMode
        get() = FavoritesDisplayMode.fromId(favoritesDisplayMode)

    val showFavoriteIcons: Boolean
        get() = resolvedFavoritesDisplayMode.showIcon

    val resolvedFolderIconStyle: FolderIconStyle
        get() = FolderIconStyle.fromId(folderIconStyle)

    /** True when at least one surface shows notifications inline, so their texts must be read. */
    val anyInlineNotifications: Boolean
        get() = inlineNotificationsFavorites || inlineNotificationsFolders || inlineNotificationsAppList

    /** Strength of the tactile ticks, with the default for unknown values. */
    val resolvedHapticsStrength: VibrationStrength
        get() = VibrationStrength.fromId(hapticsStrength)

    /** True when the alphabet rail is allowed to tick. */
    val railHapticsEnabled: Boolean
        get() = hapticsEnabled && hapticsRailEnabled

    /** True when the Home rows are allowed to tick. */
    val homeHapticsEnabled: Boolean
        get() = hapticsEnabled && hapticsHomeEnabled

    /** Typography scale for the Home screen. */
    val homeTextScale: Float
        get() = if (separateTextSizes) textScaleForAreaSp(homeTextSizeSp) else textSizeScale

    /** Typography scale for the app drawer: A–Z list, recent installs and search. */
    val drawerTextScale: Float
        get() = if (separateTextSizes) textScaleForAreaSp(drawerTextSizeSp) else textSizeScale
}

/**
 * The polarity the launcher paints for [themeMode] under the system night mask [uiMode]:
 * `system` (the default, also called `auto`) follows the system night, `light` stays light and
 * `dark` stays dark. The one place the day/night decision is made, so the theme signature, the
 * theme snapshot and the notification cannot disagree.
 */
fun resolvedNightPolarity(themeMode: ThemeMode, uiMode: Int): Boolean = when (themeMode) {
    ThemeMode.DARK -> true
    ThemeMode.LIGHT -> false
    ThemeMode.SYSTEM -> (uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
}

/** `UI_MODE_NIGHT_MASK` of a context's configuration; light when there is no context at all. */
private fun Context.nightMask(): Int =
    resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "openlauncher_prefs")

@Singleton
class PrefsRepository internal constructor(
    private val dataStore: DataStore<Preferences>,
    /**
     * Kept only for [readThemeSnapshot], which needs the system night mode and the wallpaper's
     * Material You palette; unit tests build the repository without a context and get the
     * light-mode answer.
     */
    private val appContext: Context? = null,
) {
    @Inject
    constructor(@ApplicationContext context: Context) : this(context.dataStore, context)

    companion object Keys {
        val HIDE_STATUS_BAR = booleanPreferencesKey("hide_status_bar")
        val HIDE_NAV_BAR = booleanPreferencesKey("hide_nav_bar")
        val LEFT_HAND_MODE = booleanPreferencesKey("left_hand_mode")
        val ALPHABET_ON_BOTH_SIDES = booleanPreferencesKey("alphabet_on_both_sides")
        val TEXT_SIZE_SCALE = intPreferencesKey("text_size_scale")
        val SEPARATE_TEXT_SIZES = booleanPreferencesKey("separate_text_sizes")
        /** App-name size on Home, in sp; unset follows [TEXT_SIZE_SCALE]. */
        val HOME_TEXT_SIZE_SP = intPreferencesKey("home_text_size_sp")
        /** App-name size in the drawer, in sp; unset follows [TEXT_SIZE_SCALE]. */
        val DRAWER_TEXT_SIZE_SP = intPreferencesKey("drawer_text_size_sp")
        val SHOW_MEDIA_WIDGET = booleanPreferencesKey("show_media_widget")
        val ICON_PACK_PACKAGE = stringPreferencesKey("icon_pack_package")
        val CLOCK_FONT_PRESET = stringPreferencesKey("clock_font_preset")
        val CLOCK_FONT_CUSTOM_NAME = stringPreferencesKey("clock_font_custom_name")
        val UI_FONT = stringPreferencesKey("ui_font")
        val UI_FONT_CUSTOM_NAME = stringPreferencesKey("ui_font_custom_name")
        val SHOW_NOTIFICATION_PREVIEWS = booleanPreferencesKey("show_notification_previews")
        val INLINE_NOTIFICATIONS_FAVORITES = booleanPreferencesKey("inline_notifications_favorites")
        val INLINE_NOTIFICATIONS_FOLDERS = booleanPreferencesKey("inline_notifications_folders")
        val INLINE_NOTIFICATIONS_APP_LIST = booleanPreferencesKey("inline_notifications_app_list")
        val WALLPAPER_DIM_PERCENT = intPreferencesKey("wallpaper_dim_percent")
        /** Launcher colour scheme: "minis", "graphite", "midnight", "oled", "warm", "cool", "dynamic" or "custom". */
        val COLOR_SCHEME = stringPreferencesKey("color_scheme")
        /** Night scheme (Settings → Colors); unset keeps [COLOR_SCHEME] for the night too. */
        val COLOR_SCHEME_DARK = stringPreferencesKey("color_scheme_dark")
        /** Per-scheme colour overrides, `preset.polarity.slot=value` entries joined by ';'. */
        val PALETTE_OVERRIDES = stringPreferencesKey("palette_overrides")
        /** The owner's own colours, `#RRGGBB:#AABBCC` (background first). */
        val CUSTOM_COLOR_SCHEME = stringPreferencesKey("custom_color_scheme")
        /** Text colour: "auto", "light", "dark" or a `#RRGGBB` value. */
        val TEXT_COLOR = stringPreferencesKey("text_color")
        /** Home screen text colour: "auto", "light", "dark" or a `#RRGGBB` value. */
        val HOME_TEXT_COLOR = stringPreferencesKey("home_text_color")
        /** Desktop background: "system", "color" or "image". */
        val WALLPAPER_BACKGROUND = stringPreferencesKey("wallpaper_background")
        /** Solid desktop colour, `#RRGGBB`. */
        val WALLPAPER_COLOR = stringPreferencesKey("wallpaper_color")
        /** File name of the picked desktop picture in `filesDir/wallpaper`. */
        val WALLPAPER_IMAGE = stringPreferencesKey("wallpaper_image")
        /** Blur of the desktop picture, percent 0..100. */
        val WALLPAPER_BLUR_PERCENT = intPreferencesKey("wallpaper_blur_percent")
        val CLOCK_STYLE = stringPreferencesKey("clock_style")
        val CLOCK_FORMAT = stringPreferencesKey("clock_format")
        /** Home clock digit size, in sp. */
        val CLOCK_SIZE_SP = intPreferencesKey("clock_size_sp")
        /** Size of the date line under the clock, in sp. */
        val DATE_TEXT_SIZE_SP = intPreferencesKey("date_text_size_sp")
        /** Size of the weather line under the date, in sp. */
        val WEATHER_TEXT_SIZE_SP = intPreferencesKey("weather_text_size_sp")
        /** Weather line under the date; the reading itself is cached outside DataStore. */
        val WEATHER_ENABLED = booleanPreferencesKey("weather_enabled")
        /** Battery percentage at the end of the date line (`Tuesday 22 December · 85%`). */
        val SHOW_BATTERY_PERCENT = booleanPreferencesKey("show_battery_percent")
        /** Extra gap above the Home widget, in dp. */
        val WIDGET_SPACING_TOP_DP = intPreferencesKey("widget_spacing_top_dp")
        /** Extra gap below the Home widget, in dp. */
        val WIDGET_SPACING_BOTTOM_DP = intPreferencesKey("widget_spacing_bottom_dp")
        /** Horizontal shift of the Home widget box, in dp. */
        val WIDGET_OFFSET_X_DP = intPreferencesKey("widget_offset_x_dp")
        /** Shift of the whole Home content, in dp. */
        val HOME_OFFSET_X_DP = intPreferencesKey("home_offset_x_dp")
        val HOME_OFFSET_Y_DP = intPreferencesKey("home_offset_y_dp")
        /** Extra vertical step between the Home list rows, in dp. */
        val HOME_ROW_SPACING_DP = intPreferencesKey("home_row_spacing_dp")
        /** Left padding of the Home list, in dp. */
        val HOME_CONTENT_PADDING_START_DP = intPreferencesKey("home_content_padding_start_dp")
        /** Right padding of the Home list, in dp. */
        val HOME_CONTENT_PADDING_END_DP = intPreferencesKey("home_content_padding_end_dp")
        /** Side inset of the Home folder card, in dp. */
        val FOLDER_CARD_SIDE_INSET_DP = intPreferencesKey("folder_card_side_inset_dp")
        val NIAGARA_BUTTON_ENABLED = booleanPreferencesKey("niagara_button_enabled")
        /** `AppInfo.appKey` the Niagara Button opens on a tap. */
        val NIAGARA_BUTTON_APP_KEY = stringPreferencesKey("niagara_button_app_key")
        /** `AppInfo.appKey` the Niagara Button opens on a swipe up. */
        val NIAGARA_BUTTON_SWIPE_APP_KEY = stringPreferencesKey("niagara_button_swipe_app_key")
        /** Link the Niagara Button opens on a tap, when no app is bound to the tap. */
        val NIAGARA_BUTTON_URL = stringPreferencesKey("niagara_button_app_url")
        /** Name shown for [NIAGARA_BUTTON_URL]; optional. */
        val NIAGARA_BUTTON_URL_LABEL = stringPreferencesKey("niagara_button_app_url_label")
        /** Link the Niagara Button opens on a swipe up. */
        val NIAGARA_BUTTON_SWIPE_URL = stringPreferencesKey("niagara_button_swipe_app_url")
        /** Name shown for [NIAGARA_BUTTON_SWIPE_URL]; optional. */
        val NIAGARA_BUTTON_SWIPE_URL_LABEL = stringPreferencesKey("niagara_button_swipe_app_url_label")
        /** Shift of the Niagara Button, in dp. */
        val NIAGARA_BUTTON_OFFSET_X_DP = intPreferencesKey("niagara_button_offset_x_dp")
        val NIAGARA_BUTTON_OFFSET_Y_DP = intPreferencesKey("niagara_button_offset_y_dp")
        val SHOW_GEMINI_BAR = booleanPreferencesKey("show_gemini_bar")
        val DOUBLE_TAP_TO_LOCK = booleanPreferencesKey("double_tap_to_lock")
        val SHOW_ALPHABET_ON_HOME = booleanPreferencesKey("show_alphabet_on_home")
        val ALPHABET_RAIL_POSITION_PERCENT = intPreferencesKey("alphabet_rail_position_percent")
        /** Master switch of the tactile feedback. */
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        /** Strength of the tactile ticks: "light", "medium" or "strong". */
        val HAPTICS_STRENGTH = stringPreferencesKey("haptics_strength")
        /** Tick when the alphabet rail moves to another letter. */
        val HAPTICS_RAIL_ENABLED = booleanPreferencesKey("haptics_rail_enabled")
        /** Tick when the magnified Home row under the finger changes. */
        val HAPTICS_HOME_ENABLED = booleanPreferencesKey("haptics_home_enabled")
        val BOTTOM_BAR_MODE = stringPreferencesKey("bottom_bar_mode")
        val WEB_SEARCH_ENGINE = stringPreferencesKey("web_search_engine")
        val SEARCH_CONTACTS = booleanPreferencesKey("search_contacts")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val SWIPE_RIGHT_ACTION = stringPreferencesKey("swipe_right_action")
        val SWIPE_LEFT_ACTION = stringPreferencesKey("swipe_left_action")
        val SWIPE_UP_ACTION = stringPreferencesKey("swipe_up_action")
        /** `AppInfo.appKey`s (`package|userSerial`) the user hid from the drawer. */
        val HIDDEN_APP_KEYS = stringSetPreferencesKey("hidden_app_keys")
        /** Names the user gave apps, as `appKey` + separator + label entries. */
        val CUSTOM_APP_LABELS = stringSetPreferencesKey("custom_app_labels")
        /** Icons the user picked, as `appKey` + separator + `AppIconOverride.id` entries. */
        val CUSTOM_APP_ICONS = stringSetPreferencesKey("custom_app_icons")
        val SHOW_HOME_WIDGETS = booleanPreferencesKey("show_home_widgets")
        val SHOW_QUICK_CHIPS = booleanPreferencesKey("show_quick_chips")
        val QUICK_CHIPS_RAW = stringPreferencesKey("quick_chips_raw")
        /** Where the quick chips row sits on Home: "bottom", "under_weather" or "under_widget". */
        val QUICK_CHIPS_POSITION = stringPreferencesKey("quick_chips_position")
        /** Horizontal shift of the quick chips row, in dp. */
        val QUICK_CHIPS_OFFSET_X_DP = intPreferencesKey("quick_chips_offset_x_dp")
        val MUTED_HUB_PACKAGES = stringSetPreferencesKey("muted_hub_packages")
        val SHOW_FAVORITE_LABELS = booleanPreferencesKey("show_favorite_labels")
        val FAVORITES_DISPLAY_MODE = stringPreferencesKey("favorites_display_mode")
        /** Folder icon style on Home: "grid" (2x2 preview) or "category" (one icon). */
        val FOLDER_ICON_STYLE = stringPreferencesKey("folder_icon_style")
        val HOME_WIDGETS_RAW = stringPreferencesKey("home_widgets_raw")
        val WIDGET_CAROUSEL_HEIGHT = stringPreferencesKey("widget_carousel_height")
        val WIDGET_MONOCHROME_THEME = booleanPreferencesKey("widget_monochrome_theme")
        val WIDGET_CORNER_RADIUS_DP = intPreferencesKey("widget_corner_radius_dp")
        /** Set once the one-shot "sort apps into category folders" pass has run. */
        val AUTO_ORGANIZE_V1_DONE = booleanPreferencesKey("auto_organize_v1_done")
        /** Set once the post-update re-organisation pass (English folder names) has run. */
        val AUTO_ORGANIZE_V2_DONE = booleanPreferencesKey("auto_organize_v2_done")

        /**
         * Every key this class declares, so a test can prove that a backup either carries a key
         * or lists it as a deliberate exception. Add new keys here and in the backup together.
         */
        internal val ALL_KEYS: List<Preferences.Key<*>> = listOf(
            HIDE_STATUS_BAR,
            HIDE_NAV_BAR,
            LEFT_HAND_MODE,
            ALPHABET_ON_BOTH_SIDES,
            TEXT_SIZE_SCALE,
            SEPARATE_TEXT_SIZES,
            HOME_TEXT_SIZE_SP,
            DRAWER_TEXT_SIZE_SP,
            SHOW_MEDIA_WIDGET,
            ICON_PACK_PACKAGE,
            CLOCK_FONT_PRESET,
            CLOCK_FONT_CUSTOM_NAME,
            UI_FONT,
            UI_FONT_CUSTOM_NAME,
            SHOW_NOTIFICATION_PREVIEWS,
            INLINE_NOTIFICATIONS_FAVORITES,
            INLINE_NOTIFICATIONS_FOLDERS,
            INLINE_NOTIFICATIONS_APP_LIST,
            WALLPAPER_DIM_PERCENT,
            COLOR_SCHEME,
            COLOR_SCHEME_DARK,
            PALETTE_OVERRIDES,
            CUSTOM_COLOR_SCHEME,
            TEXT_COLOR,
            HOME_TEXT_COLOR,
            WALLPAPER_BACKGROUND,
            WALLPAPER_COLOR,
            WALLPAPER_IMAGE,
            WALLPAPER_BLUR_PERCENT,
            CLOCK_STYLE,
            CLOCK_FORMAT,
            CLOCK_SIZE_SP,
            DATE_TEXT_SIZE_SP,
            WEATHER_TEXT_SIZE_SP,
            WEATHER_ENABLED,
            SHOW_BATTERY_PERCENT,
            WIDGET_SPACING_TOP_DP,
            WIDGET_SPACING_BOTTOM_DP,
            WIDGET_OFFSET_X_DP,
            HOME_OFFSET_X_DP,
            HOME_OFFSET_Y_DP,
            HOME_ROW_SPACING_DP,
            HOME_CONTENT_PADDING_START_DP,
            HOME_CONTENT_PADDING_END_DP,
            FOLDER_CARD_SIDE_INSET_DP,
            NIAGARA_BUTTON_ENABLED,
            NIAGARA_BUTTON_APP_KEY,
            NIAGARA_BUTTON_SWIPE_APP_KEY,
            NIAGARA_BUTTON_URL,
            NIAGARA_BUTTON_URL_LABEL,
            NIAGARA_BUTTON_SWIPE_URL,
            NIAGARA_BUTTON_SWIPE_URL_LABEL,
            NIAGARA_BUTTON_OFFSET_X_DP,
            NIAGARA_BUTTON_OFFSET_Y_DP,
            SHOW_GEMINI_BAR,
            DOUBLE_TAP_TO_LOCK,
            SHOW_ALPHABET_ON_HOME,
            ALPHABET_RAIL_POSITION_PERCENT,
            HAPTICS_ENABLED,
            HAPTICS_STRENGTH,
            HAPTICS_RAIL_ENABLED,
            HAPTICS_HOME_ENABLED,
            BOTTOM_BAR_MODE,
            WEB_SEARCH_ENGINE,
            SEARCH_CONTACTS,
            THEME_MODE,
            SWIPE_RIGHT_ACTION,
            SWIPE_LEFT_ACTION,
            SWIPE_UP_ACTION,
            HIDDEN_APP_KEYS,
            CUSTOM_APP_LABELS,
            CUSTOM_APP_ICONS,
            SHOW_HOME_WIDGETS,
            SHOW_QUICK_CHIPS,
            QUICK_CHIPS_RAW,
            QUICK_CHIPS_POSITION,
            QUICK_CHIPS_OFFSET_X_DP,
            MUTED_HUB_PACKAGES,
            SHOW_FAVORITE_LABELS,
            FAVORITES_DISPLAY_MODE,
            FOLDER_ICON_STYLE,
            HOME_WIDGETS_RAW,
            WIDGET_CAROUSEL_HEIGHT,
            WIDGET_MONOCHROME_THEME,
            WIDGET_CORNER_RADIUS_DP,
            AUTO_ORGANIZE_V1_DONE,
            AUTO_ORGANIZE_V2_DONE,
        )
    }

    /** True after the first launch that ran the automatic folder organisation. */
    suspend fun isAutoOrganizeV1Done(): Boolean =
        dataStore.data.first()[AUTO_ORGANIZE_V1_DONE] ?: false

    suspend fun setAutoOrganizeV1Done(done: Boolean = true) {
        dataStore.edit { it[AUTO_ORGANIZE_V1_DONE] = done }
    }

    /** True after the update pass that renamed legacy (Russian) category folders to English. */
    suspend fun isAutoOrganizeV2Done(): Boolean =
        dataStore.data.first()[AUTO_ORGANIZE_V2_DONE] ?: false

    suspend fun setAutoOrganizeV2Done(done: Boolean = true) {
        dataStore.edit { it[AUTO_ORGANIZE_V2_DONE] = done }
    }

    /** Apps hidden from the drawer (A–Z, Work, recent installs); search shows them only on an exact full-name match. */
    val hiddenAppKeys: Flow<Set<String>> = dataStore.data
        .map { it[HIDDEN_APP_KEYS] ?: emptySet() }
        .distinctUntilChanged()

    /** `appKey -> name` for apps the user renamed. */
    val customAppLabels: Flow<Map<String, String>> = dataStore.data
        .map { decodeCustomAppLabels(it[CUSTOM_APP_LABELS] ?: emptySet()) }
        .distinctUntilChanged()

    /** `appKey -> AppIconOverride.id` for apps with a picked icon. */
    val customAppIcons: Flow<Map<String, String>> = dataStore.data
        .map { decodeAppKeyValues(it[CUSTOM_APP_ICONS] ?: emptySet()) }
        .distinctUntilChanged()

    val themeMode: Flow<ThemeMode> = dataStore.data
        .map { ThemeMode.fromId(it[THEME_MODE]) }
        .distinctUntilChanged()

    /**
     * Launcher-wide font as `preset id to custom file name`. The pair keeps a re-import of the
     * custom .ttf observable even when the preset id stays "custom".
     */
    val appFont: Flow<Pair<String, String?>> = dataStore.data
        .map { prefs ->
            AppFontPreset.fromId(prefs[UI_FONT]).id to
                prefs[UI_FONT_CUSTOM_NAME]?.takeIf { it.isNotBlank() }
        }
        .distinctUntilChanged()

    suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { it[THEME_MODE] = mode.id }
    }

    val textSizeScale: Flow<Float> = dataStore.data.map { prefs ->
        textScaleOf(prefs)
    }.distinctUntilChanged()

    private fun textScaleOf(prefs: Preferences): Float =
        clampTextScalePercent(prefs[TEXT_SIZE_SCALE] ?: DEFAULT_TEXT_SCALE_PERCENT) / 100f

    val homePrefs: Flow<HomePrefs> = dataStore.data.map { p ->
        val resolvedBottomBarMode = p[BOTTOM_BAR_MODE]?.let { BottomBarMode.fromId(it).id }
            ?: if (p[SHOW_GEMINI_BAR] == true) BottomBarMode.GEMINI.id else BottomBarMode.NONE.id
        val resolvedFavoritesDisplayMode = p[FAVORITES_DISPLAY_MODE]?.let { FavoritesDisplayMode.fromId(it) }
            ?: if (p[SHOW_FAVORITE_LABELS] == false) FavoritesDisplayMode.ICONS_ONLY else FavoritesDisplayMode.DEFAULT
        val textScale = textScaleOf(p)
        HomePrefs(
            hideStatusBar = p[HIDE_STATUS_BAR] ?: true,
            hideNavBar = p[HIDE_NAV_BAR] ?: true,
            leftHandMode = p[LEFT_HAND_MODE] ?: false,
            alphabetOnBothSides = p[ALPHABET_ON_BOTH_SIDES] ?: false,
            textSizeScale = textScale,
            separateTextSizes = p[SEPARATE_TEXT_SIZES] ?: false,
            homeTextSizeSp = p[HOME_TEXT_SIZE_SP]?.let(::clampAreaTextSp) ?: areaTextSpForScale(textScale),
            drawerTextSizeSp = p[DRAWER_TEXT_SIZE_SP]?.let(::clampAreaTextSp) ?: areaTextSpForScale(textScale),
            showMediaWidget = p[SHOW_MEDIA_WIDGET] ?: true,
            iconPackPackage = p[ICON_PACK_PACKAGE]?.takeIf { it.isNotBlank() },
            clockFontPreset = p[CLOCK_FONT_PRESET] ?: ClockFontPreset.JOSEFIN_BOLD.id,
            clockFontCustomName = p[CLOCK_FONT_CUSTOM_NAME]?.takeIf { it.isNotBlank() },
            appFontPreset = AppFontPreset.fromId(p[UI_FONT]).id,
            appFontCustomName = p[UI_FONT_CUSTOM_NAME]?.takeIf { it.isNotBlank() },
            showNotificationPreviews = p[SHOW_NOTIFICATION_PREVIEWS] ?: true,
            inlineNotificationsFavorites = p[INLINE_NOTIFICATIONS_FAVORITES] ?: false,
            inlineNotificationsFolders = p[INLINE_NOTIFICATIONS_FOLDERS] ?: false,
            inlineNotificationsAppList = p[INLINE_NOTIFICATIONS_APP_LIST] ?: false,
            wallpaperDimPercent = (p[WALLPAPER_DIM_PERCENT] ?: 0).coerceIn(0, 70),
            colorScheme = ColorSchemePreset.fromId(p[COLOR_SCHEME]).id,
            colorSchemeDark = p[COLOR_SCHEME_DARK]?.let { ColorSchemePreset.fromId(it).id },
            paletteOverrides = PaletteOverrides.parse(p[PALETTE_OVERRIDES]).serialize(),
            customColorScheme = CustomColorScheme.parse(p[CUSTOM_COLOR_SCHEME]).serialize(),
            textColor = TextColorChoice.normalize(p[TEXT_COLOR]) ?: TextColorChoice.AUTO.id,
            homeTextColor = TextColorChoice.normalize(p[HOME_TEXT_COLOR]) ?: TextColorChoice.AUTO.id,
            wallpaperBackground = WallpaperBackground.fromId(p[WALLPAPER_BACKGROUND]).id,
            wallpaperColor = normalizeDesktopColorHex(p[WALLPAPER_COLOR]) ?: DEFAULT_DESKTOP_COLOR_HEX,
            wallpaperImage = p[WALLPAPER_IMAGE]?.takeIf { it.isNotBlank() },
            wallpaperBlurPercent = (p[WALLPAPER_BLUR_PERCENT] ?: 0).coerceIn(0, 100),
            clockStyle = p[CLOCK_STYLE] ?: ClockStyle.OUTLINE.id,
            clockFormat = ClockFormat.fromId(p[CLOCK_FORMAT]).id,
            clockSizeSp = p[CLOCK_SIZE_SP]?.let(::clampClockSizeSp) ?: DEFAULT_CLOCK_SIZE_SP,
            dateTextSizeSp = p[DATE_TEXT_SIZE_SP]?.let(::clampDateTextSizeSp) ?: DEFAULT_DATE_TEXT_SIZE_SP,
            weatherTextSizeSp = p[WEATHER_TEXT_SIZE_SP]?.let(::clampWeatherTextSizeSp)
                ?: DEFAULT_WEATHER_TEXT_SIZE_SP,
            weatherEnabled = p[WEATHER_ENABLED] ?: true,
            showBatteryPercent = p[SHOW_BATTERY_PERCENT] ?: true,
            widgetSpacingTopDp = p[WIDGET_SPACING_TOP_DP]?.let(::clampWidgetSpacingDp) ?: DEFAULT_WIDGET_SPACING_DP,
            widgetSpacingBottomDp = p[WIDGET_SPACING_BOTTOM_DP]?.let(::clampWidgetSpacingDp) ?: DEFAULT_WIDGET_SPACING_DP,
            widgetOffsetXDp = p[WIDGET_OFFSET_X_DP]?.let(::clampWidgetOffsetXDp) ?: DEFAULT_WIDGET_OFFSET_X_DP,
            homeOffsetXDp = p[HOME_OFFSET_X_DP]?.let(::clampHomeOffsetXDp) ?: 0,
            homeOffsetYDp = p[HOME_OFFSET_Y_DP]?.let(::clampHomeOffsetYDp) ?: 0,
            homeRowSpacingDp = p[HOME_ROW_SPACING_DP]?.let(::clampHomeRowSpacingDp)
                ?: DEFAULT_HOME_ROW_SPACING_DP,
            homeContentPaddingStartDp = p[HOME_CONTENT_PADDING_START_DP]?.let(::clampHomeContentPaddingDp)
                ?: DEFAULT_HOME_CONTENT_PADDING_START_DP,
            homeContentPaddingEndDp = p[HOME_CONTENT_PADDING_END_DP]?.let(::clampHomeContentPaddingDp)
                ?: DEFAULT_HOME_CONTENT_PADDING_END_DP,
            folderCardSideInsetDp = p[FOLDER_CARD_SIDE_INSET_DP]?.let(::clampFolderCardSideInsetDp)
                ?: DEFAULT_FOLDER_CARD_SIDE_INSET_DP,
            niagaraButtonEnabled = p[NIAGARA_BUTTON_ENABLED] ?: true,
            niagaraButtonAppKey = p[NIAGARA_BUTTON_APP_KEY]?.takeIf { it.isNotBlank() },
            niagaraButtonSwipeAppKey = p[NIAGARA_BUTTON_SWIPE_APP_KEY]?.takeIf { it.isNotBlank() },
            niagaraButtonUrl = normalizeButtonUrl(p[NIAGARA_BUTTON_URL]),
            niagaraButtonUrlLabel = p[NIAGARA_BUTTON_URL_LABEL]?.trim()?.takeIf { it.isNotEmpty() },
            niagaraButtonSwipeUrl = normalizeButtonUrl(p[NIAGARA_BUTTON_SWIPE_URL]),
            niagaraButtonSwipeUrlLabel = p[NIAGARA_BUTTON_SWIPE_URL_LABEL]?.trim()?.takeIf { it.isNotEmpty() },
            niagaraButtonOffsetXDp = p[NIAGARA_BUTTON_OFFSET_X_DP]?.let(::clampNiagaraButtonOffsetXDp) ?: 0,
            niagaraButtonOffsetYDp = p[NIAGARA_BUTTON_OFFSET_Y_DP]?.let(::clampNiagaraButtonOffsetYDp) ?: 0,
            showGeminiBar = resolvedBottomBarMode == BottomBarMode.GEMINI.id,
            doubleTapToLock = p[DOUBLE_TAP_TO_LOCK] ?: false,
            showAlphabetOnHome = p[SHOW_ALPHABET_ON_HOME] ?: false,
            alphabetRailPositionPercent = (p[ALPHABET_RAIL_POSITION_PERCENT] ?: 50).coerceIn(0, 100),
            hapticsEnabled = p[HAPTICS_ENABLED] ?: true,
            hapticsStrength = VibrationStrength.fromId(p[HAPTICS_STRENGTH]).id,
            hapticsRailEnabled = p[HAPTICS_RAIL_ENABLED] ?: true,
            hapticsHomeEnabled = p[HAPTICS_HOME_ENABLED] ?: true,
            bottomBarMode = resolvedBottomBarMode,
            webSearchEngine = WebSearchEngine.fromId(p[WEB_SEARCH_ENGINE]).id,
            searchContacts = p[SEARCH_CONTACTS] ?: false,
            swipeRightAction = HomeSwipeAction.fromStorageValue(p[SWIPE_RIGHT_ACTION]).toStorageValue(),
            swipeLeftAction = HomeSwipeAction.fromStorageValue(p[SWIPE_LEFT_ACTION]).toStorageValue(),
            swipeUpAction = HomeSwipeUpAction.fromStorageValue(p[SWIPE_UP_ACTION]).toStorageValue(),
            showHomeWidgets = p[SHOW_HOME_WIDGETS] ?: true,
            showQuickChips = p[SHOW_QUICK_CHIPS] ?: false,
            quickChips = parseQuickChips(p[QUICK_CHIPS_RAW]),
            quickChipsPosition = QuickChipsPosition.fromId(p[QUICK_CHIPS_POSITION]).id,
            quickChipsOffsetXDp = p[QUICK_CHIPS_OFFSET_X_DP]?.let(::clampQuickChipsOffsetXDp)
                ?: DEFAULT_QUICK_CHIPS_OFFSET_X_DP,
            mutedHubPackages = p[MUTED_HUB_PACKAGES] ?: emptySet(),
            showFavoriteLabels = resolvedFavoritesDisplayMode.showLabel,
            favoritesDisplayMode = resolvedFavoritesDisplayMode.id,
            folderIconStyle = p[FOLDER_ICON_STYLE]?.let(FolderIconStyle::fromId)?.id
                ?: FolderIconStyle.GRID.id,
            homeWidgets = parseStoredHomeWidgets(p[HOME_WIDGETS_RAW]),
            widgetCarouselHeight = WidgetCarouselHeight.fromId(p[WIDGET_CAROUSEL_HEIGHT]).id,
            widgetMonochromeTheme = p[WIDGET_MONOCHROME_THEME] ?: true,
            widgetCornerRadiusDp = p[WIDGET_CORNER_RADIUS_DP]?.let(::clampWidgetCornerRadiusDp)
                ?: WIDGET_CORNER_RADIUS_AUTO,
        )
    }.distinctUntilChanged()

    suspend fun setHideStatusBar(hide: Boolean) {
        dataStore.edit { it[HIDE_STATUS_BAR] = hide }
    }

    suspend fun setHideNavBar(hide: Boolean) {
        dataStore.edit { it[HIDE_NAV_BAR] = hide }
    }

    suspend fun setLeftHandMode(enabled: Boolean) {
        dataStore.edit { it[LEFT_HAND_MODE] = enabled }
    }

    suspend fun setAlphabetOnBothSides(enabled: Boolean) {
        dataStore.edit { it[ALPHABET_ON_BOTH_SIDES] = enabled }
    }

    suspend fun setTextSizeScale(scalePercent: Int) {
        dataStore.edit { it[TEXT_SIZE_SCALE] = clampTextScalePercent(scalePercent) }
    }

    /**
     * Turning separate sizes on saves the sizes Home and the drawer show at that moment, so
     * nothing changes on screen and later app text changes no longer move them.
     */
    suspend fun setSeparateTextSizes(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[SEPARATE_TEXT_SIZES] = enabled
            if (enabled) {
                val current = areaTextSpForScale(textScaleOf(prefs))
                if (prefs[HOME_TEXT_SIZE_SP] == null) prefs[HOME_TEXT_SIZE_SP] = current
                if (prefs[DRAWER_TEXT_SIZE_SP] == null) prefs[DRAWER_TEXT_SIZE_SP] = current
            }
        }
    }

    suspend fun setHomeTextSizeSp(sp: Int) {
        dataStore.edit { it[HOME_TEXT_SIZE_SP] = clampAreaTextSp(sp) }
    }

    suspend fun setDrawerTextSizeSp(sp: Int) {
        dataStore.edit { it[DRAWER_TEXT_SIZE_SP] = clampAreaTextSp(sp) }
    }

    suspend fun setShowMediaWidget(show: Boolean) {
        dataStore.edit { it[SHOW_MEDIA_WIDGET] = show }
    }

    suspend fun setIconPackPackage(packageName: String?) {
        dataStore.edit { prefs ->
            val trimmed = packageName?.trim().orEmpty()
            if (trimmed.isEmpty()) {
                prefs.remove(ICON_PACK_PACKAGE)
            } else {
                prefs[ICON_PACK_PACKAGE] = trimmed
            }
        }
    }

    suspend fun setClockFont(presetId: String, customName: String? = null) {
        dataStore.edit { prefs ->
            prefs[CLOCK_FONT_PRESET] = presetId
            val trimmedCustom = customName?.trim().orEmpty()
            if (trimmedCustom.isNotEmpty()) {
                prefs[CLOCK_FONT_CUSTOM_NAME] = trimmedCustom
            } else if (presetId != ClockFontPreset.CUSTOM.id) {
                // Preserve existing custom font display name unless switching away only leaves it untouched
            }
        }
    }

    /** Launcher-wide font: same storage shape as the clock font, so the custom file is shared. */
    suspend fun setAppFont(presetId: String, customName: String? = null) {
        dataStore.edit { prefs ->
            prefs[UI_FONT] = AppFontPreset.fromId(presetId).id
            val trimmedCustom = customName?.trim().orEmpty()
            if (trimmedCustom.isNotEmpty()) {
                prefs[UI_FONT_CUSTOM_NAME] = trimmedCustom
            }
        }
        // The other apps of the suite read the font through the theme export: tell them it
        // changed (preset, imported file, reset to the system typeface).
        appContext?.contentResolver?.let { ThemeExportContract.notifyFontChanged(it) }
    }

    /**
     * The launcher-wide font the owner picked: the preset id and the display name of the
     * imported file (null unless the preset is [AppFontPreset.CUSTOM]). Read by the font export
     * of the theme provider, never written anywhere.
     */
    suspend fun readAppFont(): Pair<String, String?> {
        val p = dataStore.data.first()
        return AppFontPreset.fromId(p[UI_FONT]).id to p[UI_FONT_CUSTOM_NAME]?.takeIf { it.isNotBlank() }
    }

    suspend fun setShowNotificationPreviews(show: Boolean) {
        dataStore.edit { it[SHOW_NOTIFICATION_PREVIEWS] = show }
    }

    suspend fun setInlineNotificationsFavorites(enabled: Boolean) {
        dataStore.edit { it[INLINE_NOTIFICATIONS_FAVORITES] = enabled }
    }

    suspend fun setInlineNotificationsFolders(enabled: Boolean) {
        dataStore.edit { it[INLINE_NOTIFICATIONS_FOLDERS] = enabled }
    }

    suspend fun setInlineNotificationsAppList(enabled: Boolean) {
        dataStore.edit { it[INLINE_NOTIFICATIONS_APP_LIST] = enabled }
    }

    suspend fun setWallpaperDimPercent(percent: Int) {
        dataStore.edit { it[WALLPAPER_DIM_PERCENT] = percent.coerceIn(0, 70) }
    }

    /** Launcher colour scheme (Settings → Colors). Unknown ids fall back to Minis. */
    /** Night colour scheme, picked separately from the day one (Settings → Colors). */
    suspend fun setColorSchemeDark(presetId: String) {
        val id = ColorSchemePreset.fromId(presetId).id
        dataStore.edit { it[COLOR_SCHEME_DARK] = id }
    }

    /**
     * Changes one colour slot of one scheme and polarity; a null or unreadable [value] puts
     * the slot back to the scheme's own colour.
     */
    suspend fun setPaletteOverride(presetId: String, dark: Boolean, slot: OverrideSlot, value: String?) {
        val id = ColorSchemePreset.fromId(presetId).id
        dataStore.edit { prefs ->
            val updated = PaletteOverrides.parse(prefs[PALETTE_OVERRIDES]).with(id, dark, slot, value)
            val text = updated.serialize()
            if (text.isEmpty()) prefs.remove(PALETTE_OVERRIDES) else prefs[PALETTE_OVERRIDES] = text
        }
    }

    /** Drops the colour overrides of [presetId] for one polarity; the other one is kept. */
    suspend fun clearPaletteOverrides(presetId: String, dark: Boolean) {
        val id = ColorSchemePreset.fromId(presetId).id
        dataStore.edit { prefs ->
            val updated = PaletteOverrides.parse(prefs[PALETTE_OVERRIDES]).cleared(id, dark)
            val text = updated.serialize()
            if (text.isEmpty()) prefs.remove(PALETTE_OVERRIDES) else prefs[PALETTE_OVERRIDES] = text
        }
    }

    /** Drops every colour override of every scheme and polarity (Reset all colors). */
    suspend fun clearAllPaletteOverrides() {
        dataStore.edit { it.remove(PALETTE_OVERRIDES) }
    }

    suspend fun setColorScheme(presetId: String) {
        val id = ColorSchemePreset.fromId(presetId).id
        dataStore.edit { it[COLOR_SCHEME] = id }
    }

    /** The owner's own colours, stored as `#RRGGBB:#AABBCC`. */
    suspend fun setCustomColorScheme(background: String, accent: String) {
        val normalized = CustomColorScheme.normalize("$background:$accent") ?: return
        dataStore.edit { it[CUSTOM_COLOR_SCHEME] = normalized }
    }

    /**
     * Text colour of the launcher (Settings → Colors → Text): `auto`, `light`, `dark` or a
     * `#RRGGBB` value; a value this build cannot read puts the choice back to `auto`.
     */
    suspend fun setTextColor(value: String?) {
        val normalized = TextColorChoice.normalize(value) ?: TextColorChoice.AUTO.id
        dataStore.edit { it[TEXT_COLOR] = normalized }
    }

    /**
     * Home screen text colour (Settings → Home): `auto`, `light`, `dark` or a `#RRGGBB` value;
     * independent of the Settings theme background so any wallpaper stays readable.
     */
    suspend fun setHomeTextColor(value: String?) {
        val normalized = TextColorChoice.normalize(value) ?: TextColorChoice.AUTO.id
        dataStore.edit { it[HOME_TEXT_COLOR] = normalized }
    }

    /**
     * System night mode this process last saw, as a `UI_MODE_NIGHT_MASK` value.
     *
     * A launcher process that lives through a day/night switch is not guaranteed to hand out a
     * fresh `resources.configuration` to a reader, so the mask is kept here and pushed in from
     * the theme provider's `ComponentCallbacks.onConfigurationChanged`
     * ([updateSystemNightMode]). It starts from the configuration the process was built with.
     */
    private val systemNightMask = MutableStateFlow(appContext?.nightMask() ?: Configuration.UI_MODE_NIGHT_NO)

    /** The system night mask this process last saw; see [systemNightMask]. */
    val systemNightMode: StateFlow<Int> = systemNightMask.asStateFlow()

    /**
     * The theme provider's hook into the system configuration: a day/night switch under a living
     * process arrives here, the signature below changes with it and the readers are notified.
     */
    fun updateSystemNightMode(uiMode: Int) {
        systemNightMask.value = uiMode and Configuration.UI_MODE_NIGHT_MASK
    }

    /**
     * Changes whenever anything that paints the launcher changes, so the read-only theme
     * provider can tell the weather app to read the theme again.
     *
     * The polarity the launcher paints right now is part of the signature: under `system` (the
     * default) a switch from day to night changes the palette without a single preference being
     * written, and a reader that caches the palette (Minis Weather keeps it for 12 hours) would
     * otherwise never hear about it. With a fixed mode (`light` or `dark`) the system night is
     * ignored, so it does not fire a notification nobody needs.
     */
    val themeSignature: Flow<String> = combine(dataStore.data, systemNightMask) { p, nightMask ->
        val mode = ThemeMode.fromId(p[THEME_MODE])
        listOf(
            p[THEME_MODE].toString(),
            // The polarity the launcher paints right now: system night for `system`, fixed otherwise.
            resolvedNightPolarity(mode, nightMask).toString(),
            p[COLOR_SCHEME].toString(),
            p[COLOR_SCHEME_DARK].toString(),
            p[PALETTE_OVERRIDES].toString(),
            p[CUSTOM_COLOR_SCHEME].toString(),
            p[TEXT_COLOR].toString(),
        ).joinToString("|")
    }.distinctUntilChanged()

    /**
     * The theme the launcher paints right now, already resolved to one palette: the theme mode
     * and the system night mode pick the scheme and the polarity, the owner's overrides and the
     * text colour are painted on top. Read by the theme provider, never written anywhere.
     */
    suspend fun readThemeSnapshot(): ThemeSnapshot {
        val p = dataStore.data.first()
        val context = appContext
        // The night mask this process last saw (see [systemNightMask]), not a fresh read of
        // `resources.configuration`: the provider's own Resources may still carry yesterday's
        // uiMode after a day/night switch.
        val systemDark = resolvedNightPolarity(ThemeMode.fromId(p[THEME_MODE]), systemNightMask.value)
        val dayPreset = ColorSchemePreset.fromId(p[COLOR_SCHEME])
        // No night scheme stored: the day scheme is used for the night too.
        val nightPreset = ColorSchemePreset.fromId(p[COLOR_SCHEME_DARK] ?: p[COLOR_SCHEME])
        val resolved = resolveColorScheme(ThemeMode.fromId(p[THEME_MODE]), dayPreset, nightPreset, systemDark)
        val override = PaletteOverrides.parse(p[PALETTE_OVERRIDES]).forPreset(resolved.preset.id, resolved.dark)
        val dynamic = if (resolved.preset == ColorSchemePreset.DYNAMIC && context != null) {
            dynamicPaletteFor(context, resolved.dark)
        } else {
            null
        }
        val textColor = TextColorChoice.normalize(p[TEXT_COLOR]) ?: TextColorChoice.AUTO.id
        val palette = paletteFor(
            preset = resolved.preset,
            custom = CustomColorScheme.parse(p[CUSTOM_COLOR_SCHEME]),
            darkTheme = resolved.dark,
            dynamic = dynamic,
            overrides = override,
            textColor = textColor,
        )
        return ThemeSnapshot(
            preset = resolved.preset.id,
            // The polarity of the palette that is really painted, not the theme that was asked
            // for: the owner's own scheme keeps the polarity of its background.
            dark = palette.isDark,
            palette = palette,
            textColorMode = TextColorChoice.modeOf(textColor).id,
        )
    }

    /** Desktop background: system wallpaper, solid colour or a picture. */
    suspend fun setWallpaperBackground(modeId: String) {
        val id = WallpaperBackground.fromId(modeId).id
        dataStore.edit { it[WALLPAPER_BACKGROUND] = id }
    }

    /** Solid desktop colour; a value the launcher cannot read is ignored. */
    suspend fun setWallpaperColor(hex: String) {
        val normalized = normalizeDesktopColorHex(hex) ?: return
        dataStore.edit {
            it[WALLPAPER_COLOR] = normalized
            it[WALLPAPER_BACKGROUND] = WallpaperBackground.COLOR.id
        }
    }

    /** File name of the picked desktop picture inside `filesDir/wallpaper`, or null to drop it. */
    suspend fun setWallpaperImage(name: String?) {
        dataStore.edit {
            if (name.isNullOrBlank()) {
                it.remove(WALLPAPER_IMAGE)
            } else {
                it[WALLPAPER_IMAGE] = name
                it[WALLPAPER_BACKGROUND] = WallpaperBackground.IMAGE.id
            }
        }
    }

    /** Blur of the desktop picture, percent. */
    suspend fun setWallpaperBlurPercent(percent: Int) {
        dataStore.edit { it[WALLPAPER_BLUR_PERCENT] = percent.coerceIn(0, 100) }
    }

    suspend fun setClockStyle(styleId: String) {
        dataStore.edit { it[CLOCK_STYLE] = ClockStyle.fromId(styleId).id }
    }

    suspend fun setClockFormat(formatId: String) {
        dataStore.edit { it[CLOCK_FORMAT] = ClockFormat.fromId(formatId).id }
    }

    suspend fun setDateTextSizeSp(sp: Int) {
        dataStore.edit { it[DATE_TEXT_SIZE_SP] = clampDateTextSizeSp(sp) }
    }

    suspend fun setWeatherTextSizeSp(sp: Int) {
        dataStore.edit { it[WEATHER_TEXT_SIZE_SP] = clampWeatherTextSizeSp(sp) }
    }

    suspend fun setWeatherEnabled(enabled: Boolean) {
        dataStore.edit { it[WEATHER_ENABLED] = enabled }
    }

    suspend fun setShowBatteryPercent(enabled: Boolean) {
        dataStore.edit { it[SHOW_BATTERY_PERCENT] = enabled }
    }

    suspend fun setWidgetSpacingTopDp(dp: Int) {
        dataStore.edit { it[WIDGET_SPACING_TOP_DP] = clampWidgetSpacingDp(dp) }
    }

    suspend fun setWidgetSpacingBottomDp(dp: Int) {
        dataStore.edit { it[WIDGET_SPACING_BOTTOM_DP] = clampWidgetSpacingDp(dp) }
    }

    suspend fun setWidgetOffsetXDp(dp: Int) {
        dataStore.edit { it[WIDGET_OFFSET_X_DP] = clampWidgetOffsetXDp(dp) }
    }

    suspend fun setClockSizeSp(sp: Int) {
        dataStore.edit { it[CLOCK_SIZE_SP] = clampClockSizeSp(sp) }
    }

    suspend fun setHomeOffsetXDp(dp: Int) {
        dataStore.edit { it[HOME_OFFSET_X_DP] = clampHomeOffsetXDp(dp) }
    }

    suspend fun setHomeOffsetYDp(dp: Int) {
        dataStore.edit { it[HOME_OFFSET_Y_DP] = clampHomeOffsetYDp(dp) }
    }

    suspend fun setHomeRowSpacingDp(dp: Int) {
        dataStore.edit { it[HOME_ROW_SPACING_DP] = clampHomeRowSpacingDp(dp) }
    }

    suspend fun setHomeContentPaddingStartDp(dp: Int) {
        dataStore.edit { it[HOME_CONTENT_PADDING_START_DP] = clampHomeContentPaddingDp(dp) }
    }

    suspend fun setHomeContentPaddingEndDp(dp: Int) {
        dataStore.edit { it[HOME_CONTENT_PADDING_END_DP] = clampHomeContentPaddingDp(dp) }
    }

    suspend fun setFolderCardSideInsetDp(dp: Int) {
        dataStore.edit { it[FOLDER_CARD_SIDE_INSET_DP] = clampFolderCardSideInsetDp(dp) }
    }

    suspend fun setNiagaraButtonEnabled(enabled: Boolean) {
        dataStore.edit { it[NIAGARA_BUTTON_ENABLED] = enabled }
    }

    /** App the Niagara Button opens on a tap; null or blank clears the binding. */
    suspend fun setNiagaraButtonAppKey(appKey: String?) {
        setNiagaraAppKey(NIAGARA_BUTTON_APP_KEY, appKey, swipe = false)
    }

    /** App the Niagara Button opens on a swipe up; null or blank clears the binding. */
    suspend fun setNiagaraButtonSwipeAppKey(appKey: String?) {
        setNiagaraAppKey(NIAGARA_BUTTON_SWIPE_APP_KEY, appKey, swipe = true)
    }

    private suspend fun setNiagaraAppKey(
        key: Preferences.Key<String>,
        appKey: String?,
        swipe: Boolean,
    ) {
        val trimmed = appKey?.trim().orEmpty()
        dataStore.edit { prefs ->
            if (trimmed.isEmpty()) {
                prefs.remove(key)
            } else {
                prefs[key] = trimmed
                prefs.remove(if (swipe) NIAGARA_BUTTON_SWIPE_URL else NIAGARA_BUTTON_URL)
                prefs.remove(if (swipe) NIAGARA_BUTTON_SWIPE_URL_LABEL else NIAGARA_BUTTON_URL_LABEL)
            }
        }
    }

    /**
     * Link the Niagara Button opens on a tap; a blank URL clears it. A link and an app are
     * mutually exclusive, so binding a link drops the tap app.
     */
    suspend fun setNiagaraButtonUrl(url: String?, label: String?) {
        setNiagaraLink(url, label, swipe = false)
    }

    /** Link the Niagara Button opens on a swipe up; a blank URL clears it. */
    suspend fun setNiagaraButtonSwipeUrl(url: String?, label: String?) {
        setNiagaraLink(url, label, swipe = true)
    }

    suspend fun setNiagaraButtonOffsetXDp(dp: Int) {
        dataStore.edit { it[NIAGARA_BUTTON_OFFSET_X_DP] = clampNiagaraButtonOffsetXDp(dp) }
    }

    suspend fun setNiagaraButtonOffsetYDp(dp: Int) {
        dataStore.edit { it[NIAGARA_BUTTON_OFFSET_Y_DP] = clampNiagaraButtonOffsetYDp(dp) }
    }

    private suspend fun setNiagaraLink(url: String?, label: String?, swipe: Boolean) {
        val normalized = normalizeButtonUrl(url)
        val cleanLabel = label?.trim().orEmpty()
        dataStore.edit { prefs ->
            if (normalized == null) {
                prefs.remove(if (swipe) NIAGARA_BUTTON_SWIPE_URL else NIAGARA_BUTTON_URL)
                prefs.remove(if (swipe) NIAGARA_BUTTON_SWIPE_URL_LABEL else NIAGARA_BUTTON_URL_LABEL)
            } else {
                prefs[if (swipe) NIAGARA_BUTTON_SWIPE_URL else NIAGARA_BUTTON_URL] = normalized
                val labelKey = if (swipe) NIAGARA_BUTTON_SWIPE_URL_LABEL else NIAGARA_BUTTON_URL_LABEL
                if (cleanLabel.isEmpty()) prefs.remove(labelKey) else prefs[labelKey] = cleanLabel
                prefs.remove(if (swipe) NIAGARA_BUTTON_SWIPE_APP_KEY else NIAGARA_BUTTON_APP_KEY)
            }
        }
    }

    private suspend fun clearNiagaraLink(swipe: Boolean) {
        dataStore.edit { prefs ->
            prefs.remove(if (swipe) NIAGARA_BUTTON_SWIPE_URL else NIAGARA_BUTTON_URL)
            prefs.remove(if (swipe) NIAGARA_BUTTON_SWIPE_URL_LABEL else NIAGARA_BUTTON_URL_LABEL)
        }
    }

    private suspend fun setOptionalAppKey(key: Preferences.Key<String>, appKey: String?) {
        val trimmed = appKey?.trim().orEmpty()
        dataStore.edit { prefs ->
            if (trimmed.isEmpty()) {
                prefs.remove(key)
            } else {
                prefs[key] = trimmed
            }
        }
    }

    suspend fun setShowGeminiBar(show: Boolean) {
        dataStore.edit {
            it[SHOW_GEMINI_BAR] = show
            it[BOTTOM_BAR_MODE] = if (show) BottomBarMode.GEMINI.id else BottomBarMode.NONE.id
        }
    }

    suspend fun setSearchContacts(enabled: Boolean) {
        dataStore.edit { it[SEARCH_CONTACTS] = enabled }
    }

    suspend fun setDoubleTapToLock(enabled: Boolean) {
        dataStore.edit { it[DOUBLE_TAP_TO_LOCK] = enabled }
    }

    suspend fun setShowAlphabetOnHome(show: Boolean) {
        dataStore.edit { it[SHOW_ALPHABET_ON_HOME] = show }
    }

    suspend fun setAlphabetRailPositionPercent(percent: Int) {
        dataStore.edit { it[ALPHABET_RAIL_POSITION_PERCENT] = percent.coerceIn(0, 100) }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        dataStore.edit { it[HAPTICS_ENABLED] = enabled }
    }

    suspend fun setHapticsStrength(strength: VibrationStrength) {
        dataStore.edit { it[HAPTICS_STRENGTH] = strength.id }
    }

    suspend fun setHapticsRailEnabled(enabled: Boolean) {
        dataStore.edit { it[HAPTICS_RAIL_ENABLED] = enabled }
    }

    suspend fun setHapticsHomeEnabled(enabled: Boolean) {
        dataStore.edit { it[HAPTICS_HOME_ENABLED] = enabled }
    }

    suspend fun setBottomBarMode(modeId: String) {
        val resolved = BottomBarMode.fromId(modeId)
        dataStore.edit {
            it[BOTTOM_BAR_MODE] = resolved.id
            it[SHOW_GEMINI_BAR] = resolved == BottomBarMode.GEMINI
        }
    }

    suspend fun setWebSearchEngine(engineId: String) {
        dataStore.edit { it[WEB_SEARCH_ENGINE] = WebSearchEngine.fromId(engineId).id }
    }

    suspend fun setSwipeRightAction(action: HomeSwipeAction) {
        setSwipeAction(SWIPE_RIGHT_ACTION, action)
    }

    suspend fun setSwipeLeftAction(action: HomeSwipeAction) {
        setSwipeAction(SWIPE_LEFT_ACTION, action)
    }

    suspend fun setSwipeUpAction(action: HomeSwipeUpAction) {
        dataStore.edit { prefs ->
            val value = action.toStorageValue()
            if (value == null) {
                prefs.remove(SWIPE_UP_ACTION)
            } else {
                prefs[SWIPE_UP_ACTION] = value
            }
        }
    }

    private suspend fun setSwipeAction(
        key: Preferences.Key<String>,
        action: HomeSwipeAction,
    ) {
        dataStore.edit { prefs ->
            val value = action.toStorageValue()
            if (value == null) {
                prefs.remove(key)
            } else {
                prefs[key] = value
            }
        }
    }

    suspend fun setAppHidden(appKey: String, hidden: Boolean) {
        if (appKey.isBlank()) return
        dataStore.edit { prefs ->
            val current = prefs[HIDDEN_APP_KEYS] ?: emptySet()
            val updated = if (hidden) current + appKey else current - appKey
            if (updated.isEmpty()) {
                prefs.remove(HIDDEN_APP_KEYS)
            } else {
                prefs[HIDDEN_APP_KEYS] = updated
            }
        }
    }

    /** Saves [label] as the name of [appKey]; a blank label restores the system name. */
    suspend fun setCustomAppLabel(appKey: String, label: String?) {
        if (appKey.isBlank()) return
        val clean = label?.let(::sanitizeCustomAppLabel).orEmpty()
        dataStore.edit { prefs ->
            val current = decodeCustomAppLabels(prefs[CUSTOM_APP_LABELS] ?: emptySet())
            val updated = if (clean.isEmpty()) current - appKey else current + (appKey to clean)
            if (updated.isEmpty()) {
                prefs.remove(CUSTOM_APP_LABELS)
            } else {
                prefs[CUSTOM_APP_LABELS] = encodeCustomAppLabels(updated)
            }
        }
    }

    /** Saves the icon picked for [appKey]; null goes back to the icon pack default. */
    suspend fun setCustomAppIcon(appKey: String, overrideId: String?) {
        if (appKey.isBlank()) return
        dataStore.edit { prefs ->
            val current = decodeAppKeyValues(prefs[CUSTOM_APP_ICONS] ?: emptySet())
            val updated = if (overrideId.isNullOrBlank()) current - appKey else current + (appKey to overrideId)
            if (updated.isEmpty()) {
                prefs.remove(CUSTOM_APP_ICONS)
            } else {
                prefs[CUSTOM_APP_ICONS] = encodeAppKeyValues(updated)
            }
        }
    }

    suspend fun setShowHomeWidgets(show: Boolean) {
        dataStore.edit { it[SHOW_HOME_WIDGETS] = show }
    }

    suspend fun setShowQuickChips(show: Boolean) {
        dataStore.edit { it[SHOW_QUICK_CHIPS] = show }
    }

    suspend fun setQuickChips(chips: List<QuickChip>) {
        dataStore.edit { it[QUICK_CHIPS_RAW] = serializeQuickChips(chips) }
    }

    suspend fun setQuickChipsPosition(position: QuickChipsPosition) {
        dataStore.edit { it[QUICK_CHIPS_POSITION] = position.id }
    }

    suspend fun setQuickChipsOffsetXDp(dp: Int) {
        dataStore.edit { it[QUICK_CHIPS_OFFSET_X_DP] = clampQuickChipsOffsetXDp(dp) }
    }

    suspend fun setHubPackageMuted(packageName: String, muted: Boolean) {
        if (packageName.isBlank()) return
        dataStore.edit { prefs ->
            val current = prefs[MUTED_HUB_PACKAGES] ?: emptySet()
            val updated = if (muted) current + packageName else current - packageName
            if (updated.isEmpty()) {
                prefs.remove(MUTED_HUB_PACKAGES)
            } else {
                prefs[MUTED_HUB_PACKAGES] = updated
            }
        }
    }

    suspend fun setFavoritesDisplayMode(mode: FavoritesDisplayMode) {
        dataStore.edit { prefs ->
            prefs[FAVORITES_DISPLAY_MODE] = mode.id
            prefs[SHOW_FAVORITE_LABELS] = mode.showLabel
        }
    }

    suspend fun setFolderIconStyle(style: FolderIconStyle) {
        dataStore.edit { prefs -> prefs[FOLDER_ICON_STYLE] = style.id }
    }

    suspend fun setShowFavoriteLabels(show: Boolean) {
        setFavoritesDisplayMode(if (show) FavoritesDisplayMode.DEFAULT else FavoritesDisplayMode.ICONS_ONLY)
    }

    suspend fun setHomeWidgets(widgets: List<StoredHomeWidget>) {
        dataStore.edit { prefs ->
            val serialized = serializeStoredHomeWidgets(widgets)
            if (serialized.isEmpty()) {
                prefs.remove(HOME_WIDGETS_RAW)
            } else {
                prefs[HOME_WIDGETS_RAW] = serialized
            }
        }
    }

    suspend fun addHomeWidget(widget: StoredHomeWidget) {
        if (widget.appWidgetId <= 0 || widget.packageName.isBlank()) return
        dataStore.edit { prefs ->
            val current = parseStoredHomeWidgets(prefs[HOME_WIDGETS_RAW])
            if (current.any { it.appWidgetId == widget.appWidgetId } || current.size >= MAX_HOME_WIDGETS) {
                return@edit
            }
            prefs[HOME_WIDGETS_RAW] = serializeStoredHomeWidgets(current + widget)
        }
    }

    suspend fun removeHomeWidget(appWidgetId: Int) {
        dataStore.edit { prefs ->
            val updated = parseStoredHomeWidgets(prefs[HOME_WIDGETS_RAW])
                .filterNot { it.appWidgetId == appWidgetId }
            val serialized = serializeStoredHomeWidgets(updated)
            if (serialized.isEmpty()) {
                prefs.remove(HOME_WIDGETS_RAW)
            } else {
                prefs[HOME_WIDGETS_RAW] = serialized
            }
        }
    }

    suspend fun setWidgetCarouselHeight(heightId: String) {
        dataStore.edit { it[WIDGET_CAROUSEL_HEIGHT] = WidgetCarouselHeight.fromId(heightId).id }
    }

    suspend fun setWidgetMonochromeTheme(enabled: Boolean) {
        dataStore.edit { it[WIDGET_MONOCHROME_THEME] = enabled }
    }

    suspend fun setWidgetCornerRadiusDp(radiusDp: Int) {
        dataStore.edit { it[WIDGET_CORNER_RADIUS_DP] = clampWidgetCornerRadiusDp(radiusDp) }
    }

    /** The stored values as they are now, for a backup. */
    suspend fun snapshot(): Preferences = dataStore.data.first()

    /**
     * Restores a backup in one edit: every key in [ownedKeys] is cleared, then [values] are written,
     * so settings the backup does not set go back to their defaults.
     */
    suspend fun replaceValues(
        ownedKeys: Collection<Preferences.Key<*>>,
        values: Map<Preferences.Key<*>, Any>,
    ) {
        dataStore.edit { prefs ->
            ownedKeys.forEach { prefs -= it }
            values.forEach { (key, value) ->
                @Suppress("UNCHECKED_CAST")
                prefs[key as Preferences.Key<Any>] = value
            }
        }
    }
}
