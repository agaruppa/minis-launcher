package io.github.agaruppa.minislauncher.ui.settings

import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.agaruppa.minislauncher.ui.theme.toHex
import io.github.agaruppa.minislauncher.R
import io.github.agaruppa.minislauncher.data.model.MAX_TEXT_SCALE_PERCENT
import io.github.agaruppa.minislauncher.data.model.MIN_TEXT_SCALE_PERCENT
import io.github.agaruppa.minislauncher.data.model.WidgetCarouselHeight
import io.github.agaruppa.minislauncher.data.repository.HomePrefs
import io.github.agaruppa.minislauncher.ui.home.widgetHeightLabelRes
import io.github.agaruppa.minislauncher.ui.theme.SheetAccent
import io.github.agaruppa.minislauncher.util.BottomBarMode
import io.github.agaruppa.minislauncher.util.ClockFormat
import io.github.agaruppa.minislauncher.util.ClockStyle
import io.github.agaruppa.minislauncher.util.MAX_CLOCK_SIZE_SP
import io.github.agaruppa.minislauncher.util.MAX_DATE_TEXT_SIZE_SP
import io.github.agaruppa.minislauncher.util.MAX_WEATHER_TEXT_SIZE_SP
import io.github.agaruppa.minislauncher.util.MAX_WIDGET_SPACING_DP
import io.github.agaruppa.minislauncher.util.MAX_QUICK_CHIPS_OFFSET_X_DP
import io.github.agaruppa.minislauncher.util.MAX_WIDGET_OFFSET_X_DP
import io.github.agaruppa.minislauncher.util.MIN_QUICK_CHIPS_OFFSET_X_DP
import io.github.agaruppa.minislauncher.util.QUICK_CHIPS_OFFSET_X_STEP_DP
import io.github.agaruppa.minislauncher.util.QuickChipsPosition
import io.github.agaruppa.minislauncher.util.FOLDER_CARD_SIDE_INSET_STEP_DP
import io.github.agaruppa.minislauncher.util.MAX_FOLDER_CARD_SIDE_INSET_DP
import io.github.agaruppa.minislauncher.util.MAX_HOME_OFFSET_X_DP
import io.github.agaruppa.minislauncher.util.MAX_HOME_OFFSET_Y_DP
import io.github.agaruppa.minislauncher.util.MAX_HOME_ROW_SPACING_DP
import io.github.agaruppa.minislauncher.util.MIN_HOME_ROW_SPACING_DP
import io.github.agaruppa.minislauncher.util.HOME_ROW_SPACING_STEP_DP
import io.github.agaruppa.minislauncher.util.HOME_CONTENT_PADDING_STEP_DP
import io.github.agaruppa.minislauncher.util.MAX_HOME_CONTENT_PADDING_DP
import io.github.agaruppa.minislauncher.util.MIN_HOME_CONTENT_PADDING_DP
import io.github.agaruppa.minislauncher.util.DEFAULT_HOME_CONTENT_PADDING_START_DP
import io.github.agaruppa.minislauncher.util.DEFAULT_HOME_CONTENT_PADDING_END_DP
import io.github.agaruppa.minislauncher.util.MIN_CLOCK_SIZE_SP
import io.github.agaruppa.minislauncher.util.MIN_DATE_TEXT_SIZE_SP
import io.github.agaruppa.minislauncher.util.MIN_WEATHER_TEXT_SIZE_SP
import io.github.agaruppa.minislauncher.util.DEFAULT_WEATHER_TEXT_SIZE_SP
import io.github.agaruppa.minislauncher.util.MIN_WIDGET_SPACING_DP
import io.github.agaruppa.minislauncher.util.MIN_WIDGET_OFFSET_X_DP
import io.github.agaruppa.minislauncher.util.MIN_FOLDER_CARD_SIDE_INSET_DP
import io.github.agaruppa.minislauncher.util.MIN_HOME_OFFSET_X_DP
import io.github.agaruppa.minislauncher.util.MIN_HOME_OFFSET_Y_DP
import io.github.agaruppa.minislauncher.util.MAX_NIAGARA_BUTTON_OFFSET_X_DP
import io.github.agaruppa.minislauncher.util.MAX_NIAGARA_BUTTON_OFFSET_Y_DP
import io.github.agaruppa.minislauncher.util.MIN_NIAGARA_BUTTON_OFFSET_X_DP
import io.github.agaruppa.minislauncher.util.MIN_NIAGARA_BUTTON_OFFSET_Y_DP
import io.github.agaruppa.minislauncher.util.WIDGET_OFFSET_X_STEP_DP
import io.github.agaruppa.minislauncher.util.WebSearchEngine
import kotlin.math.roundToInt

@Composable
internal fun SettingsHubContent(
    notifAccessMissing: Boolean,
    accessibilityMissing: Boolean,
    contactsPermissionMissing: Boolean,
    onSelectCategory: (SettingsCategory) -> Unit,
) {
    SettingsCategory.entries.forEach { category ->
        SettingsCategoryRow(
            iconRes = category.iconRes,
            title = stringResource(category.titleRes),
            subtitle = stringResource(category.subtitleRes),
            showAttentionDot = category.needsAttention(
                notifAccessMissing = notifAccessMissing,
                accessibilityMissing = accessibilityMissing,
                contactsPermissionMissing = contactsPermissionMissing,
            ),
            onClick = { onSelectCategory(category) },
        )
    }
    SettingsFooter()
}

@Composable
internal fun VibrationSettingsContent(
    homePrefs: HomePrefs,
    onHapticsEnabledChange: (Boolean) -> Unit,
    onOpenStrengthDialog: () -> Unit,
    onRailHapticsChange: (Boolean) -> Unit,
    onHomeHapticsChange: (Boolean) -> Unit,
) {
    SectionHeader(title = stringResource(R.string.settings_section_vibration))
    SettingsToggle(
        title = stringResource(R.string.settings_haptics_enabled),
        subtitle = stringResource(R.string.settings_haptics_enabled_desc),
        checked = homePrefs.hapticsEnabled,
        onCheckedChange = onHapticsEnabledChange,
    )
    SettingsAction(
        title = stringResource(R.string.settings_haptics_strength),
        subtitle = vibrationStrengthLabel(homePrefs.resolvedHapticsStrength),
        onClick = onOpenStrengthDialog,
    )
    SectionHeader(title = stringResource(R.string.settings_haptics_surfaces))
    SettingsToggle(
        title = stringResource(R.string.settings_haptics_rail),
        subtitle = stringResource(R.string.settings_haptics_rail_desc),
        checked = homePrefs.hapticsRailEnabled,
        onCheckedChange = onRailHapticsChange,
    )
    SettingsToggle(
        title = stringResource(R.string.settings_haptics_home),
        subtitle = stringResource(R.string.settings_haptics_home_desc),
        checked = homePrefs.hapticsHomeEnabled,
        onCheckedChange = onHomeHapticsChange,
    )
}

@Composable
internal fun LanguageSettingsContent(
    selectedLanguageLabel: String,
    onOpenLanguageDialog: () -> Unit,
) {
    SettingsAction(
        title = stringResource(R.string.settings_language),
        subtitle = selectedLanguageLabel,
        onClick = onOpenLanguageDialog,
    )
}

@Composable
internal fun HomeSettingsContent(
    homePrefs: HomePrefs,
    homeItemsCount: Int,
    onOpenHomeTextColorDialog: () -> Unit = {},
    onOpenEditFavorites: () -> Unit,
    onOpenFavoritesDisplayModeDialog: () -> Unit,
    onHomeOffsetXChangeFinished: (Int) -> Unit,
    onHomeOffsetYChangeFinished: (Int) -> Unit,
    onHomeRowSpacingChangeFinished: (Int) -> Unit = {},
    onHomeContentPaddingStartChangeFinished: (Int) -> Unit = {},
    onHomeContentPaddingEndChangeFinished: (Int) -> Unit = {},
) {
    var homeOffsetXSlider by remember(homePrefs.homeOffsetXDp) {
        mutableFloatStateOf(homePrefs.homeOffsetXDp.toFloat())
    }
    var homeOffsetYSlider by remember(homePrefs.homeOffsetYDp) {
        mutableFloatStateOf(homePrefs.homeOffsetYDp.toFloat())
    }
    var homeRowSpacingSlider by remember(homePrefs.homeRowSpacingDp) {
        mutableFloatStateOf(homePrefs.homeRowSpacingDp.toFloat())
    }
    var homePaddingStartSlider by remember(homePrefs.homeContentPaddingStartDp) {
        mutableFloatStateOf(homePrefs.homeContentPaddingStartDp.toFloat())
    }
    var homePaddingEndSlider by remember(homePrefs.homeContentPaddingEndDp) {
        mutableFloatStateOf(homePrefs.homeContentPaddingEndDp.toFloat())
    }

    SettingsAction(
        title = stringResource(R.string.settings_home_text_color),
        subtitle = homeTextColorLabel(homePrefs.homeTextColor),
        onClick = onOpenHomeTextColorDialog,
    )
    val offsetX = homeOffsetXSlider.roundToInt()
    val offsetY = homeOffsetYSlider.roundToInt()
    DpValueSlider(
        title = stringResource(R.string.settings_home_offset_x),
        subtitle = stringResource(R.string.settings_home_offset_desc),
        value = homeOffsetXSlider,
        onValueChange = { homeOffsetXSlider = it },
        onValueChangeFinished = { onHomeOffsetXChangeFinished(homeOffsetXSlider.roundToInt()) },
        minDp = MIN_HOME_OFFSET_X_DP,
        maxDp = MAX_HOME_OFFSET_X_DP,
    )
    DpValueSlider(
        title = stringResource(R.string.settings_home_offset_y),
        subtitle = stringResource(R.string.settings_home_offset_desc),
        value = homeOffsetYSlider,
        onValueChange = { homeOffsetYSlider = it },
        onValueChangeFinished = { onHomeOffsetYChangeFinished(homeOffsetYSlider.roundToInt()) },
        minDp = MIN_HOME_OFFSET_Y_DP,
        maxDp = MAX_HOME_OFFSET_Y_DP,
    )
    if (offsetX != 0 || offsetY != 0) {
        SettingsAction(
            title = stringResource(R.string.settings_home_offset_reset),
            subtitle = stringResource(R.string.settings_home_offset_reset_desc),
            onClick = {
                homeOffsetXSlider = 0f
                homeOffsetYSlider = 0f
                onHomeOffsetXChangeFinished(0)
                onHomeOffsetYChangeFinished(0)
            },
        )
    }
    val rowSpacing = homeRowSpacingSlider.roundToInt()
    DpValueSlider(
        title = stringResource(R.string.settings_home_row_spacing),
        subtitle = stringResource(R.string.settings_home_row_spacing_desc),
        value = homeRowSpacingSlider,
        onValueChange = { homeRowSpacingSlider = it },
        onValueChangeFinished = {
            onHomeRowSpacingChangeFinished(homeRowSpacingSlider.roundToInt())
        },
        minDp = MIN_HOME_ROW_SPACING_DP,
        maxDp = MAX_HOME_ROW_SPACING_DP,
        stepDp = HOME_ROW_SPACING_STEP_DP,
    )
    if (rowSpacing != 0) {
        SettingsAction(
            title = stringResource(R.string.settings_home_row_spacing_reset),
            subtitle = stringResource(R.string.settings_home_row_spacing_reset_desc),
            onClick = {
                homeRowSpacingSlider = 0f
                onHomeRowSpacingChangeFinished(0)
            },
        )
    }
    val paddingStart = homePaddingStartSlider.roundToInt()
    val paddingEnd = homePaddingEndSlider.roundToInt()
    DpValueSlider(
        title = stringResource(R.string.settings_home_padding_start),
        subtitle = stringResource(R.string.settings_home_padding_desc),
        value = homePaddingStartSlider,
        onValueChange = { homePaddingStartSlider = it },
        onValueChangeFinished = {
            onHomeContentPaddingStartChangeFinished(homePaddingStartSlider.roundToInt())
        },
        minDp = MIN_HOME_CONTENT_PADDING_DP,
        maxDp = MAX_HOME_CONTENT_PADDING_DP,
        stepDp = HOME_CONTENT_PADDING_STEP_DP,
    )
    DpValueSlider(
        title = stringResource(R.string.settings_home_padding_end),
        subtitle = stringResource(R.string.settings_home_padding_desc),
        value = homePaddingEndSlider,
        onValueChange = { homePaddingEndSlider = it },
        onValueChangeFinished = {
            onHomeContentPaddingEndChangeFinished(homePaddingEndSlider.roundToInt())
        },
        minDp = MIN_HOME_CONTENT_PADDING_DP,
        maxDp = MAX_HOME_CONTENT_PADDING_DP,
        stepDp = HOME_CONTENT_PADDING_STEP_DP,
    )
    if (paddingStart != DEFAULT_HOME_CONTENT_PADDING_START_DP ||
        paddingEnd != DEFAULT_HOME_CONTENT_PADDING_END_DP
    ) {
        SettingsAction(
            title = stringResource(R.string.settings_home_padding_reset),
            subtitle = stringResource(R.string.settings_home_padding_reset_desc),
            onClick = {
                homePaddingStartSlider = DEFAULT_HOME_CONTENT_PADDING_START_DP.toFloat()
                homePaddingEndSlider = DEFAULT_HOME_CONTENT_PADDING_END_DP.toFloat()
                onHomeContentPaddingStartChangeFinished(DEFAULT_HOME_CONTENT_PADDING_START_DP)
                onHomeContentPaddingEndChangeFinished(DEFAULT_HOME_CONTENT_PADDING_END_DP)
            },
        )
    }

    SettingsAction(
        title = stringResource(R.string.settings_manage_favorites),
        subtitle = pluralStringResource(
            R.plurals.settings_favorites_count,
            homeItemsCount,
            homeItemsCount,
        ),
        onClick = onOpenEditFavorites,
    )
    SettingsAction(
        title = stringResource(R.string.settings_favorites_display_mode),
        subtitle = favoritesDisplayModeLabel(homePrefs.resolvedFavoritesDisplayMode),
        onClick = onOpenFavoritesDisplayModeDialog,
    )
}

@Composable
internal fun homeTextColorLabel(stored: String): String {
    val mode = io.github.agaruppa.minislauncher.ui.theme.TextColorChoice.modeOf(stored)
    return when (mode) {
        io.github.agaruppa.minislauncher.ui.theme.TextColorChoice.AUTO ->
            stringResource(R.string.settings_home_text_color_auto)
        io.github.agaruppa.minislauncher.ui.theme.TextColorChoice.LIGHT ->
            stringResource(R.string.text_color_light)
        io.github.agaruppa.minislauncher.ui.theme.TextColorChoice.DARK ->
            stringResource(R.string.text_color_dark)
        io.github.agaruppa.minislauncher.ui.theme.TextColorChoice.CUSTOM ->
            io.github.agaruppa.minislauncher.ui.theme.textColorInk(stored)?.toHex()
                ?: stringResource(R.string.text_color_custom)
    }
}

@Composable
internal fun ClockWeatherSettingsContent(
    homePrefs: HomePrefs,
    selectedClockStyle: ClockStyle,
    selectedClockFontLabel: String,
    selectedClockFormat: ClockFormat,
    onOpenClockDialog: () -> Unit,
    onClockSizeSpChangeFinished: (Int) -> Unit,
    onDateTextSizeSpChangeFinished: (Int) -> Unit,
    onWeatherTextSizeSpChangeFinished: (Int) -> Unit = {},
    onWeatherEnabledChange: (Boolean) -> Unit,
    onShowBatteryPercentChange: (Boolean) -> Unit = {},
    onRequestLocationPermission: () -> Unit,
    locationPermissionMissing: Boolean = false,
) {
    var clockSizeSlider by remember(homePrefs.clockSizeSp) {
        mutableFloatStateOf(homePrefs.clockSizeSp.toFloat())
    }
    var dateSizeSlider by remember(homePrefs.dateTextSizeSp) {
        mutableFloatStateOf(homePrefs.dateTextSizeSp.toFloat())
    }
    var weatherSizeSlider by remember(homePrefs.weatherTextSizeSp) {
        mutableFloatStateOf(homePrefs.weatherTextSizeSp.toFloat())
    }

    SettingsAction(
        title = stringResource(R.string.settings_clock_title),
        subtitle = "${stringResource(selectedClockStyle.labelRes)} · $selectedClockFontLabel · ${
            stringResource(selectedClockFormat.labelRes)
        }",
        onClick = onOpenClockDialog,
    )
    TextSizeSpSlider(
        title = stringResource(R.string.settings_clock_size),
        subtitle = stringResource(R.string.settings_clock_size_desc),
        value = clockSizeSlider,
        onValueChange = { clockSizeSlider = it },
        onValueChangeFinished = { onClockSizeSpChangeFinished(clockSizeSlider.roundToInt()) },
        minSp = MIN_CLOCK_SIZE_SP,
        maxSp = MAX_CLOCK_SIZE_SP,
        maxPreviewSp = 28,
    )
    TextSizeSpSlider(
        title = stringResource(R.string.settings_date_text_size),
        subtitle = stringResource(R.string.settings_date_text_size_desc),
        value = dateSizeSlider,
        onValueChange = { dateSizeSlider = it },
        onValueChangeFinished = { onDateTextSizeSpChangeFinished(dateSizeSlider.roundToInt()) },
        minSp = MIN_DATE_TEXT_SIZE_SP,
        maxSp = MAX_DATE_TEXT_SIZE_SP,
        maxPreviewSp = MAX_DATE_TEXT_SIZE_SP,
    )
    TextSizeSpSlider(
        title = stringResource(R.string.settings_weather_text_size),
        subtitle = stringResource(R.string.settings_weather_text_size_desc),
        value = weatherSizeSlider,
        onValueChange = { weatherSizeSlider = it },
        onValueChangeFinished = { onWeatherTextSizeSpChangeFinished(weatherSizeSlider.roundToInt()) },
        minSp = MIN_WEATHER_TEXT_SIZE_SP,
        maxSp = MAX_WEATHER_TEXT_SIZE_SP,
        maxPreviewSp = MAX_WEATHER_TEXT_SIZE_SP,
    )
    if (weatherSizeSlider.roundToInt() != DEFAULT_WEATHER_TEXT_SIZE_SP) {
        SettingsAction(
            title = stringResource(R.string.settings_weather_text_size_reset),
            subtitle = stringResource(R.string.settings_weather_text_size_reset_desc),
            onClick = {
                weatherSizeSlider = DEFAULT_WEATHER_TEXT_SIZE_SP.toFloat()
                onWeatherTextSizeSpChangeFinished(DEFAULT_WEATHER_TEXT_SIZE_SP)
            },
        )
    }

    SettingsToggle(
        title = stringResource(R.string.settings_weather_enabled),
        subtitle = stringResource(R.string.settings_weather_enabled_desc),
        checked = homePrefs.weatherEnabled,
        onCheckedChange = onWeatherEnabledChange,
    )
    SettingsToggle(
        title = stringResource(R.string.settings_show_battery),
        subtitle = stringResource(R.string.settings_show_battery_desc),
        checked = homePrefs.showBatteryPercent,
        onCheckedChange = onShowBatteryPercentChange,
    )
    if (homePrefs.weatherEnabled && locationPermissionMissing) {
        SettingsAction(
            title = stringResource(R.string.settings_weather_needs_location),
            subtitle = stringResource(R.string.settings_weather_needs_location_desc),
            onClick = onRequestLocationPermission,
        )
    }
}

@Composable
internal fun WidgetsSettingsContent(
    homePrefs: HomePrefs,
    isCalendarGranted: Boolean,
    onShowHomeWidgetsChange: (Boolean) -> Unit,
    onOpenEditWidgets: () -> Unit,
    onOpenEditQuickChips: () -> Unit,
    onShowMediaWidgetChange: (Boolean) -> Unit,
    onRequestCalendarAccess: () -> Unit,
    onWidgetSpacingTopChangeFinished: (Int) -> Unit = {},
    onWidgetSpacingBottomChangeFinished: (Int) -> Unit = {},
    onWidgetOffsetXChangeFinished: (Int) -> Unit = {},
    onOpenQuickChipsPositionDialog: () -> Unit = {},
    onQuickChipsOffsetXChangeFinished: (Int) -> Unit = {},
) {
    var widgetTopSlider by remember(homePrefs.widgetSpacingTopDp) {
        mutableFloatStateOf(homePrefs.widgetSpacingTopDp.toFloat())
    }
    var widgetBottomSlider by remember(homePrefs.widgetSpacingBottomDp) {
        mutableFloatStateOf(homePrefs.widgetSpacingBottomDp.toFloat())
    }
    var widgetOffsetXSlider by remember(homePrefs.widgetOffsetXDp) {
        mutableFloatStateOf(homePrefs.widgetOffsetXDp.toFloat())
    }
    var chipsOffsetXSlider by remember(homePrefs.quickChipsOffsetXDp) {
        mutableFloatStateOf(homePrefs.quickChipsOffsetXDp.toFloat())
    }

    SettingsToggle(
        title = stringResource(R.string.settings_show_home_widgets),
        subtitle = stringResource(R.string.settings_show_home_widgets_desc),
        checked = homePrefs.showHomeWidgets,
        onCheckedChange = onShowHomeWidgetsChange,
    )
    if (homePrefs.showHomeWidgets) {
        SettingsAction(
            title = stringResource(R.string.settings_calendar_access),
            subtitle = stringResource(
                if (isCalendarGranted) R.string.settings_calendar_granted else R.string.settings_calendar_not_granted,
            ),
            onClick = {
                if (!isCalendarGranted) {
                    onRequestCalendarAccess()
                }
            },
        )
    }
    val carouselHeightPreset = WidgetCarouselHeight.fromId(homePrefs.widgetCarouselHeight)
    val carouselHeightLabel = stringResource(widgetHeightLabelRes(carouselHeightPreset))
    SettingsAction(
        title = stringResource(R.string.settings_widget_carousel),
        subtitle = if (homePrefs.homeWidgets.isEmpty()) {
            stringResource(R.string.settings_widget_carousel_empty)
        } else {
            pluralStringResource(
                R.plurals.settings_widget_carousel_summary,
                homePrefs.homeWidgets.size,
                homePrefs.homeWidgets.size,
                carouselHeightLabel,
            )
        },
        onClick = onOpenEditWidgets,
    )

    if (homePrefs.showHomeWidgets) {
        val widgetTop = widgetTopSlider.roundToInt()
        val widgetBottom = widgetBottomSlider.roundToInt()
        val widgetOffsetX = widgetOffsetXSlider.roundToInt()
        DpValueSlider(
            title = stringResource(R.string.settings_widget_spacing_top),
            subtitle = stringResource(R.string.settings_widget_spacing_desc),
            value = widgetTopSlider,
            onValueChange = { widgetTopSlider = it },
            onValueChangeFinished = {
                onWidgetSpacingTopChangeFinished(widgetTopSlider.roundToInt())
            },
            minDp = MIN_WIDGET_SPACING_DP,
            maxDp = MAX_WIDGET_SPACING_DP,
            stepDp = WIDGET_SPACING_STEP_DP,
        )
        DpValueSlider(
            title = stringResource(R.string.settings_widget_spacing_bottom),
            subtitle = stringResource(R.string.settings_widget_spacing_desc),
            value = widgetBottomSlider,
            onValueChange = { widgetBottomSlider = it },
            onValueChangeFinished = {
                onWidgetSpacingBottomChangeFinished(widgetBottomSlider.roundToInt())
            },
            minDp = MIN_WIDGET_SPACING_DP,
            maxDp = MAX_WIDGET_SPACING_DP,
            stepDp = WIDGET_SPACING_STEP_DP,
        )
        DpValueSlider(
            title = stringResource(R.string.settings_widget_offset_x),
            subtitle = stringResource(R.string.settings_widget_offset_x_desc),
            value = widgetOffsetXSlider,
            onValueChange = { widgetOffsetXSlider = it },
            onValueChangeFinished = {
                onWidgetOffsetXChangeFinished(widgetOffsetXSlider.roundToInt())
            },
            minDp = MIN_WIDGET_OFFSET_X_DP,
            maxDp = MAX_WIDGET_OFFSET_X_DP,
            stepDp = WIDGET_OFFSET_X_STEP_DP,
        )
        if (widgetTop != 0 || widgetBottom != 0 || widgetOffsetX != 0) {
            SettingsAction(
                title = stringResource(R.string.settings_widget_spacing_reset),
                subtitle = stringResource(R.string.settings_widget_spacing_reset_desc),
                onClick = {
                    widgetTopSlider = 0f
                    widgetBottomSlider = 0f
                    widgetOffsetXSlider = 0f
                    onWidgetSpacingTopChangeFinished(0)
                    onWidgetSpacingBottomChangeFinished(0)
                    onWidgetOffsetXChangeFinished(0)
                },
            )
        }
    }

    SettingsAction(
        title = stringResource(R.string.settings_quick_chips_title),
        subtitle = if (!homePrefs.showQuickChips) {
            stringResource(R.string.settings_off)
        } else {
            pluralStringResource(
                R.plurals.settings_quick_chips_on_summary,
                homePrefs.quickChips.size,
                homePrefs.quickChips.size,
            )
        },
        onClick = onOpenEditQuickChips,
    )
    val chipsPosition = QuickChipsPosition.fromId(homePrefs.quickChipsPosition)
    SettingsAction(
        title = stringResource(R.string.settings_quick_chips_position),
        subtitle = quickChipsPositionLabel(chipsPosition),
        onClick = onOpenQuickChipsPositionDialog,
    )
    DpValueSlider(
        title = stringResource(R.string.settings_quick_chips_offset_x),
        subtitle = stringResource(R.string.settings_quick_chips_offset_x_desc),
        value = chipsOffsetXSlider,
        onValueChange = { chipsOffsetXSlider = it },
        onValueChangeFinished = {
            onQuickChipsOffsetXChangeFinished(chipsOffsetXSlider.roundToInt())
        },
        minDp = MIN_QUICK_CHIPS_OFFSET_X_DP,
        maxDp = MAX_QUICK_CHIPS_OFFSET_X_DP,
        stepDp = QUICK_CHIPS_OFFSET_X_STEP_DP,
    )
    if (chipsOffsetXSlider.roundToInt() != 0) {
        SettingsAction(
            title = stringResource(R.string.settings_quick_chips_offset_reset),
            subtitle = stringResource(R.string.settings_quick_chips_offset_reset_desc),
            onClick = {
                chipsOffsetXSlider = 0f
                onQuickChipsOffsetXChangeFinished(0)
            },
        )
    }
    SettingsToggle(
        title = stringResource(R.string.settings_media_widget),
        subtitle = stringResource(R.string.settings_media_widget_desc),
        checked = homePrefs.showMediaWidget,
        onCheckedChange = onShowMediaWidgetChange,
    )
}

@Composable
internal fun IconsSettingsContent(
    homePrefs: HomePrefs,
    selectedPackLabel: String,
    onOpenIconPackDialog: () -> Unit,
    onOpenFolderIconStyleDialog: () -> Unit,
) {
    SettingsAction(
        title = stringResource(R.string.settings_icon_pack),
        subtitle = selectedPackLabel,
        onClick = onOpenIconPackDialog,
    )
    SettingsAction(
        title = stringResource(R.string.settings_folder_icon_style),
        subtitle = folderIconStyleLabel(homePrefs.resolvedFolderIconStyle),
        onClick = onOpenFolderIconStyleDialog,
    )
}

@Composable
internal fun FoldersSettingsContent(
    homePrefs: HomePrefs,
    organizeSubtitle: String? = null,
    onOrganizeIntoFolders: () -> Unit = {},
    onFolderCardSideInsetChangeFinished: (Int) -> Unit = {},
) {
    var folderCardInsetSlider by remember(homePrefs.folderCardSideInsetDp) {
        mutableFloatStateOf(homePrefs.folderCardSideInsetDp.toFloat())
    }

    SettingsAction(
        title = stringResource(R.string.settings_organize_folders),
        subtitle = organizeSubtitle ?: stringResource(R.string.settings_organize_folders_desc),
        onClick = onOrganizeIntoFolders,
    )
    DpValueSlider(
        title = stringResource(R.string.settings_folder_card_side_inset),
        subtitle = stringResource(R.string.settings_folder_card_side_inset_desc),
        value = folderCardInsetSlider,
        onValueChange = { folderCardInsetSlider = it },
        onValueChangeFinished = {
            onFolderCardSideInsetChangeFinished(folderCardInsetSlider.roundToInt())
        },
        minDp = MIN_FOLDER_CARD_SIDE_INSET_DP,
        maxDp = MAX_FOLDER_CARD_SIDE_INSET_DP,
        stepDp = FOLDER_CARD_SIDE_INSET_STEP_DP,
    )
}

@Composable
internal fun NiagaraButtonSettingsContent(
    homePrefs: HomePrefs,
    niagaraTapAppLabel: String = "",
    niagaraSwipeAppLabel: String = "",
    onNiagaraButtonEnabledChange: (Boolean) -> Unit = {},
    onOpenNiagaraTapAppPicker: () -> Unit = {},
    onOpenNiagaraSwipeAppPicker: () -> Unit = {},
    onNiagaraButtonOffsetXChangeFinished: (Int) -> Unit = {},
    onNiagaraButtonOffsetYChangeFinished: (Int) -> Unit = {},
) {
    var niagaraOffsetXSlider by remember(homePrefs.niagaraButtonOffsetXDp) {
        mutableFloatStateOf(homePrefs.niagaraButtonOffsetXDp.toFloat())
    }
    var niagaraOffsetYSlider by remember(homePrefs.niagaraButtonOffsetYDp) {
        mutableFloatStateOf(homePrefs.niagaraButtonOffsetYDp.toFloat())
    }

    SettingsToggle(
        title = stringResource(R.string.settings_niagara_button),
        subtitle = stringResource(R.string.settings_niagara_button_desc),
        checked = homePrefs.niagaraButtonEnabled,
        onCheckedChange = onNiagaraButtonEnabledChange,
    )
    if (homePrefs.niagaraButtonEnabled) {
        SettingsAction(
            title = stringResource(R.string.settings_niagara_button_tap_app),
            subtitle = niagaraTapAppLabel,
            onClick = onOpenNiagaraTapAppPicker,
        )
        SettingsAction(
            title = stringResource(R.string.settings_niagara_button_swipe_app),
            subtitle = niagaraSwipeAppLabel,
            onClick = onOpenNiagaraSwipeAppPicker,
        )
        val buttonOffsetX = niagaraOffsetXSlider.roundToInt()
        val buttonOffsetY = niagaraOffsetYSlider.roundToInt()
        DpValueSlider(
            title = stringResource(R.string.settings_niagara_button_offset_x),
            subtitle = stringResource(R.string.settings_niagara_button_offset_desc),
            value = niagaraOffsetXSlider,
            onValueChange = { niagaraOffsetXSlider = it },
            onValueChangeFinished = {
                onNiagaraButtonOffsetXChangeFinished(niagaraOffsetXSlider.roundToInt())
            },
            minDp = MIN_NIAGARA_BUTTON_OFFSET_X_DP,
            maxDp = MAX_NIAGARA_BUTTON_OFFSET_X_DP,
            stepDp = NIAGARA_BUTTON_OFFSET_STEP_DP,
        )
        DpValueSlider(
            title = stringResource(R.string.settings_niagara_button_offset_y),
            subtitle = stringResource(R.string.settings_niagara_button_offset_desc),
            value = niagaraOffsetYSlider,
            onValueChange = { niagaraOffsetYSlider = it },
            onValueChangeFinished = {
                onNiagaraButtonOffsetYChangeFinished(niagaraOffsetYSlider.roundToInt())
            },
            minDp = MIN_NIAGARA_BUTTON_OFFSET_Y_DP,
            maxDp = MAX_NIAGARA_BUTTON_OFFSET_Y_DP,
            stepDp = NIAGARA_BUTTON_OFFSET_STEP_DP,
        )
        if (buttonOffsetX != 0 || buttonOffsetY != 0) {
            SettingsAction(
                title = stringResource(R.string.settings_niagara_button_offset_reset),
                subtitle = stringResource(R.string.settings_niagara_button_offset_reset_desc),
                onClick = {
                    niagaraOffsetXSlider = 0f
                    niagaraOffsetYSlider = 0f
                    onNiagaraButtonOffsetXChangeFinished(0)
                    onNiagaraButtonOffsetYChangeFinished(0)
                },
            )
        }
    }
}

/** 2 dp steps: enough precision for a gap, few enough ticks to look calm. */
private const val WIDGET_SPACING_STEP_DP = 2

@Composable
internal fun AppearanceSettingsContent(
    homePrefs: HomePrefs,
    selectedAppFontLabel: String = "",
    onOpenAppFontDialog: () -> Unit = {},
    onTextScaleChangeFinished: (Int) -> Unit,
    onSeparateTextSizesChange: (Boolean) -> Unit,
    onHomeTextSpChangeFinished: (Int) -> Unit,
    onDrawerTextSpChangeFinished: (Int) -> Unit,
    onHideStatusBarChange: (Boolean) -> Unit,
    onHideNavBarChange: (Boolean) -> Unit,
) {
    var textScaleSlider by remember(homePrefs.textSizeScale) {
        mutableFloatStateOf(homePrefs.textSizeScale)
    }
    var homeTextSpSlider by remember(homePrefs.homeTextSizeSp) {
        mutableFloatStateOf(homePrefs.homeTextSizeSp.toFloat())
    }
    var drawerTextSpSlider by remember(homePrefs.drawerTextSizeSp) {
        mutableFloatStateOf(homePrefs.drawerTextSizeSp.toFloat())
    }
    SettingsAction(
        title = stringResource(R.string.settings_app_font),
        subtitle = selectedAppFontLabel,
        onClick = onOpenAppFontDialog,
    )

    SettingsSliderRow(
        title = stringResource(R.string.settings_text_size),
        valueLabel = "${(textScaleSlider * 100).roundToInt()}%",
        value = textScaleSlider,
        onValueChange = { textScaleSlider = it },
        onValueChangeFinished = { onTextScaleChangeFinished((textScaleSlider * 100).roundToInt()) },
        valueRange = MIN_TEXT_SCALE_PERCENT / 100f..MAX_TEXT_SCALE_PERCENT / 100f,
        steps = (MAX_TEXT_SCALE_PERCENT - MIN_TEXT_SCALE_PERCENT) / 5 - 1,
    )
    SettingsToggle(
        title = stringResource(R.string.settings_separate_text_sizes),
        subtitle = stringResource(R.string.settings_separate_text_sizes_desc),
        checked = homePrefs.separateTextSizes,
        onCheckedChange = onSeparateTextSizesChange,
    )
    if (homePrefs.separateTextSizes) {
        TextSizeSpSlider(
            title = stringResource(R.string.settings_home_text_size),
            value = homeTextSpSlider,
            onValueChange = { homeTextSpSlider = it },
            onValueChangeFinished = { onHomeTextSpChangeFinished(homeTextSpSlider.roundToInt()) },
        )
        TextSizeSpSlider(
            title = stringResource(R.string.settings_drawer_text_size),
            value = drawerTextSpSlider,
            onValueChange = { drawerTextSpSlider = it },
            onValueChangeFinished = { onDrawerTextSpChangeFinished(drawerTextSpSlider.roundToInt()) },
        )
    }

    SettingsToggle(
        title = stringResource(R.string.settings_hide_status_bar),
        subtitle = stringResource(R.string.settings_hide_status_bar_desc),
        checked = homePrefs.hideStatusBar,
        onCheckedChange = onHideStatusBarChange,
    )
    SettingsToggle(
        title = stringResource(R.string.settings_hide_nav_bar),
        subtitle = stringResource(R.string.settings_hide_nav_bar_desc),
        checked = homePrefs.hideNavBar,
        onCheckedChange = onHideNavBarChange,
    )
}

@Composable
internal fun NotificationsSettingsContent(
    homePrefs: HomePrefs,
    notifAccessMissing: Boolean,
    onOpenNotifAccess: () -> Unit,
    onShowNotificationPreviewsChange: (Boolean) -> Unit,
    onOpenInlineNotificationsDialog: () -> Unit,
) {
    if (notifAccessMissing) {
        SettingsAction(
            title = stringResource(R.string.settings_enable_notif_access),
            subtitle = stringResource(R.string.settings_enable_notif_access_hub_desc),
            onClick = onOpenNotifAccess,
        )
    }
    SettingsToggle(
        title = stringResource(R.string.settings_notif_badges),
        subtitle = stringResource(R.string.settings_notif_badges_desc),
        checked = homePrefs.showNotificationPreviews,
        onCheckedChange = onShowNotificationPreviewsChange,
    )
    SettingsAction(
        title = stringResource(R.string.settings_inline_notif_title),
        subtitle = formatInlineNotificationsSummary(
            favorites = homePrefs.inlineNotificationsFavorites,
            folders = homePrefs.inlineNotificationsFolders,
            appList = homePrefs.inlineNotificationsAppList,
            favoritesLabel = stringResource(R.string.settings_inline_notif_favorites),
            foldersLabel = stringResource(R.string.settings_inline_notif_folders),
            appListLabel = stringResource(R.string.settings_inline_notif_app_list),
            offLabel = stringResource(R.string.settings_off),
        ),
        onClick = onOpenInlineNotificationsDialog,
    )
}

/** Coarse step for the Niagara Button sliders: a 5 dp nudge is fine for placing a 56 dp button. */
private const val NIAGARA_BUTTON_OFFSET_STEP_DP = 5

@Composable
internal fun NavigationAndSearchSettingsContent(
    homePrefs: HomePrefs,
    selectedBottomBarMode: BottomBarMode,
    selectedWebSearchEngine: WebSearchEngine,
    isContactsGranted: Boolean,
    swipeRightSubtitle: String,
    swipeLeftSubtitle: String,
    swipeUpSubtitle: String,
    isAccessibilityEnabled: Boolean,
    hiddenAppsCount: Int,
    onOpenBottomBarDialog: () -> Unit,
    onOpenSearchEngineDialog: () -> Unit,
    onSearchContactsChange: (Boolean) -> Unit,
    onEditSwipeRight: () -> Unit,
    onEditSwipeLeft: () -> Unit,
    onEditSwipeUp: () -> Unit,
    onDoubleTapToLockChange: (Boolean) -> Unit,
    onOpenAccessibilityDisclosure: () -> Unit,
    onOpenHiddenApps: () -> Unit,
    onLeftHandModeChange: (Boolean) -> Unit,
    onAlphabetOnBothSidesChange: (Boolean) -> Unit,
    onShowAlphabetOnHomeChange: (Boolean) -> Unit,
    onAlphabetPosChangeFinished: (Int) -> Unit,
) {
    var alphabetPosSlider by remember(homePrefs.alphabetRailPositionPercent) {
        mutableFloatStateOf(homePrefs.alphabetRailPositionPercent.toFloat())
    }

    SettingsAction(
        title = stringResource(R.string.settings_bottom_bar),
        subtitle = when (selectedBottomBarMode) {
            BottomBarMode.NONE -> stringResource(R.string.bottom_bar_off)
            BottomBarMode.SEARCH -> stringResource(R.string.bottom_bar_search)
            BottomBarMode.GEMINI -> stringResource(R.string.bottom_bar_gemini)
        },
        onClick = onOpenBottomBarDialog,
    )
    SettingsAction(
        title = stringResource(R.string.settings_web_search_engine),
        subtitle = selectedWebSearchEngine.label,
        onClick = onOpenSearchEngineDialog,
    )
    SettingsToggle(
        title = stringResource(R.string.settings_search_contacts),
        subtitle = stringResource(
            if (homePrefs.searchContacts && !isContactsGranted) {
                R.string.settings_search_contacts_needs_permission
            } else {
                R.string.settings_search_contacts_desc
            },
        ),
        checked = homePrefs.searchContacts && isContactsGranted,
        onCheckedChange = onSearchContactsChange,
    )

    SettingsAction(
        title = stringResource(R.string.settings_swipe_right),
        subtitle = swipeRightSubtitle,
        onClick = onEditSwipeRight,
    )
    SettingsAction(
        title = stringResource(R.string.settings_swipe_left),
        subtitle = swipeLeftSubtitle,
        onClick = onEditSwipeLeft,
    )
    SettingsAction(
        title = stringResource(R.string.settings_swipe_up),
        subtitle = swipeUpSubtitle,
        onClick = onEditSwipeUp,
    )
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        SettingsToggle(
            title = stringResource(R.string.settings_double_tap_lock),
            subtitle = stringResource(R.string.settings_double_tap_lock_desc),
            checked = homePrefs.doubleTapToLock,
            onCheckedChange = onDoubleTapToLockChange,
        )
        // Always reachable: Recents on swipe up and double-tap to lock both need the service,
        // so the row stays visible and states whether it is on, whatever the toggle says.
        SettingsAction(
            title = stringResource(R.string.settings_enable_accessibility),
            subtitle = stringResource(R.string.settings_enable_accessibility_desc) + " · " +
                stringResource(
                    if (isAccessibilityEnabled) {
                        R.string.settings_accessibility_status_on
                    } else {
                        R.string.settings_accessibility_status_off
                    },
                ),
            onClick = onOpenAccessibilityDisclosure,
        )
    }

    SettingsAction(
        title = stringResource(R.string.settings_hidden_apps),
        subtitle = if (hiddenAppsCount == 0) {
            stringResource(R.string.settings_hidden_apps_none)
        } else {
            pluralStringResource(
                R.plurals.settings_hidden_apps_count,
                hiddenAppsCount,
                hiddenAppsCount,
            )
        },
        onClick = onOpenHiddenApps,
    )
    SettingsToggle(
        title = stringResource(R.string.settings_left_hand_mode),
        subtitle = stringResource(R.string.settings_left_hand_mode_desc),
        checked = homePrefs.leftHandMode,
        onCheckedChange = onLeftHandModeChange,
    )
    SettingsToggle(
        title = stringResource(R.string.settings_alphabet_both_sides),
        subtitle = stringResource(R.string.settings_alphabet_both_sides_desc),
        checked = homePrefs.alphabetOnBothSides,
        onCheckedChange = onAlphabetOnBothSidesChange,
    )
    SettingsToggle(
        title = stringResource(R.string.settings_show_alphabet_home),
        subtitle = stringResource(R.string.settings_show_alphabet_home_desc),
        checked = homePrefs.showAlphabetOnHome,
        onCheckedChange = onShowAlphabetOnHomeChange,
    )
    val posRounded = alphabetPosSlider.roundToInt()
    SettingsSliderRow(
        title = stringResource(R.string.settings_alphabet_position),
        valueLabel = "$posRounded%",
        subtitle = stringResource(R.string.settings_alphabet_position_desc),
        value = alphabetPosSlider,
        onValueChange = { alphabetPosSlider = it },
        onValueChangeFinished = { onAlphabetPosChangeFinished(alphabetPosSlider.roundToInt()) },
        valueRange = 0f..100f,
        steps = 19,
    )
}

@Composable
internal fun SystemAndBackupSettingsContent(
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    onRefreshApps: () -> Unit,
    onOpenDefaultLauncher: () -> Unit,
) {
    SettingsAction(
        title = stringResource(R.string.settings_refresh_apps),
        subtitle = stringResource(R.string.settings_refresh_apps_desc),
        onClick = onRefreshApps,
    )
    SettingsAction(
        title = stringResource(R.string.settings_default_launcher),
        subtitle = stringResource(R.string.settings_default_launcher_desc),
        onClick = onOpenDefaultLauncher,
    )
    SettingsAction(
        title = stringResource(R.string.settings_backup_export),
        subtitle = stringResource(R.string.settings_backup_export_desc),
        onClick = onExportBackup,
    )
    SettingsAction(
        title = stringResource(R.string.settings_backup_import),
        subtitle = stringResource(R.string.settings_backup_import_desc),
        onClick = onImportBackup,
    )
}

@Composable
internal fun SettingsFooter() {
    val context = LocalContext.current
    val appVersion = remember(context) {
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull().orEmpty().ifBlank { "1.0.0" }
    }
    Spacer(modifier = Modifier.height(28.dp))
    HorizontalDivider(
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
    )
    Spacer(modifier = Modifier.height(20.dp))
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = stringResource(
                R.string.settings_footer_version,
                stringResource(R.string.app_name),
                appVersion,
            ),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(R.string.settings_footer_license),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(R.string.settings_footer_repo),
            style = MaterialTheme.typography.bodySmall,
            color = SheetAccent,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .clickable {
                    runCatching {
                        context.startActivity(
                            Intent(
                                Intent.ACTION_VIEW,
                                Uri.parse("https://github.com/agaruppa/minis-launcher"),
                            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                        )
                    }
                }
                .padding(horizontal = 8.dp, vertical = 4.dp),
        )
        Text(
            text = stringResource(R.string.settings_footer_privacy),
            style = MaterialTheme.typography.bodySmall,
            color = SheetAccent,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .clickable {
                    runCatching {
                        context.startActivity(
                            Intent(
                                Intent.ACTION_VIEW,
                                Uri.parse("https://github.com/agaruppa/minis-launcher/blob/main/docs/privacy-policy.html"),
                            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                        )
                    }
                }
                .padding(horizontal = 8.dp, vertical = 4.dp),
        )
    }
}
