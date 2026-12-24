package io.github.agaruppa.minislauncher.ui.settings

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.agaruppa.minislauncher.R
import io.github.agaruppa.minislauncher.data.model.AppInfo
import io.github.agaruppa.minislauncher.data.model.MAX_AREA_TEXT_SP
import io.github.agaruppa.minislauncher.data.model.MIN_AREA_TEXT_SP
import io.github.agaruppa.minislauncher.ui.components.AppIcon
import io.github.agaruppa.minislauncher.ui.theme.SheetInk
import io.github.agaruppa.minislauncher.util.FavoritesDisplayMode
import io.github.agaruppa.minislauncher.util.FolderIconStyle
import io.github.agaruppa.minislauncher.util.QuickChipsPosition
import io.github.agaruppa.minislauncher.util.ThemeMode
import io.github.agaruppa.minislauncher.util.VibrationStrength
import kotlin.math.roundToInt

@Composable
internal fun PickerOptionRow(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    titleFontFamily: FontFamily? = null,
    trailingContent: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                style = if (titleFontFamily != null) {
                    MaterialTheme.typography.bodyLarge.copy(fontFamily = titleFontFamily)
                } else {
                    MaterialTheme.typography.bodyLarge
                },
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                color = SheetInk,
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = SheetInk.copy(alpha = 0.62f),
                )
            }
        }
        if (trailingContent != null) {
            trailingContent()
            Spacer(modifier = Modifier.width(12.dp))
        }
        Text(
            text = if (selected) "✓" else "",
            style = MaterialTheme.typography.bodyLarge,
            color = SheetInk,
        )
    }
}

@Composable
internal fun HiddenAppRow(
    app: AppInfo,
    onShow: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val showLabel = stringResource(R.string.show_in_drawer)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClickLabel = showLabel, onClick = onShow)
            .padding(vertical = 10.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppIcon(app = app, size = 32.dp)
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = app.appLabel,
                style = MaterialTheme.typography.bodyLarge,
                color = SheetInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (app.isWorkProfile) {
                Text(
                    text = stringResource(R.string.work_section_title),
                    style = MaterialTheme.typography.bodySmall,
                    color = SheetInk.copy(alpha = 0.62f),
                )
            }
        }
        Icon(
            painter = painterResource(R.drawable.ic_visibility),
            contentDescription = null,
            tint = SheetInk.copy(alpha = 0.8f),
            modifier = Modifier.size(22.dp),
        )
    }
}

@Composable
internal fun SettingsTopBar(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.fillMaxWidth(),
    ) {
        IconButton(onClick = onBack) {
            Icon(
                painter = painterResource(R.drawable.ic_arrow_back),
                contentDescription = stringResource(R.string.action_back),
                modifier = Modifier.size(22.dp),
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
internal fun SettingsCategoryRow(
    @DrawableRes iconRes: Int,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    showAttentionDot: Boolean = false,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 14.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.size(40.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    painter = painterResource(iconRes),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (showAttentionDot) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .background(MaterialTheme.colorScheme.error, CircleShape),
            )
            Spacer(modifier = Modifier.width(8.dp))
        }
        Icon(
            painter = painterResource(R.drawable.ic_chevron_right),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
internal fun SettingsSliderRow(
    title: String,
    valueLabel: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    steps: Int,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
) {
    Column(modifier = modifier.padding(vertical = 10.dp, horizontal = 4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
            )
            Text(
                text = valueLabel,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (subtitle != null) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            onValueChangeFinished = onValueChangeFinished,
            valueRange = valueRange,
            steps = steps,
        )
    }
}

@Composable
internal fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.padding(horizontal = 4.dp, vertical = 4.dp),
    )
}

@Composable
internal fun SettingsToggle(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 12.dp, horizontal = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 16.dp)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

/** Slider for an app-name size in sp, previewing the size in its own label. */
@Composable
internal fun TextSizeSpSlider(
    title: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit,
    modifier: Modifier = Modifier,
    minSp: Int = MIN_AREA_TEXT_SP,
    maxSp: Int = MAX_AREA_TEXT_SP,
    /** The value label previews the size, capped so a 120 sp clock does not blow up the row. */
    maxPreviewSp: Int = MAX_AREA_TEXT_SP,
    subtitle: String? = null,
    /** Unit shown next to the value: sp for text sizes, dp for the Home shift. */
    @StringRes valueLabelRes: Int = R.string.settings_text_size_sp_value,
) {
    val sp = value.roundToInt()
    // Clamp to a positive size: this component must never feed a non-positive fontSize/
    // lineHeight into Compose text (lineHeight = previewSp + 6).
    val previewSp = sp.coerceAtMost(maxPreviewSp).coerceAtLeast(1)
    Column(modifier = modifier.padding(vertical = 10.dp, horizontal = 4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
            )
            Text(
                text = stringResource(valueLabelRes, sp),
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = previewSp.sp,
                    lineHeight = (previewSp + 6).sp,
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (subtitle != null) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            onValueChangeFinished = onValueChangeFinished,
            valueRange = minSp.toFloat()..maxSp.toFloat(),
            steps = maxSp - minSp - 1,
        )
    }
}

/**
 * Slider for a value measured in dp (the Home content shift).
 *
 * Deliberately NOT [TextSizeSpSlider]: that component scales the value label's fontSize and
 * lineHeight with the value, which makes no sense for an offset and crashes Compose text as
 * soon as the value is negative ("IllegalStateException: lineHeight can't be negative").
 * Here the label keeps the plain bodyMedium style and only the unit in the text changes.
 */
@Composable
internal fun DpValueSlider(
    title: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit,
    minDp: Int,
    maxDp: Int,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    stepDp: Int = 1,
    @StringRes valueLabelRes: Int = R.string.settings_offset_dp_value,
) {
    val dp = value.roundToInt()
    val step = stepDp.coerceAtLeast(1)
    Column(modifier = modifier.padding(vertical = 10.dp, horizontal = 4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
            )
            Text(
                text = stringResource(valueLabelRes, dp),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (subtitle != null) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
            )
        }
        Slider(
            value = value,
            onValueChange = { raw ->
                // Snap to the step so a wide range (the button shift) stays easy to land on.
                onValueChange(if (step == 1) raw else (raw / step).roundToInt() * step.toFloat())
            },
            onValueChangeFinished = onValueChangeFinished,
            valueRange = minDp.toFloat()..maxDp.toFloat(),
            steps = ((maxDp - minDp) / step - 1).coerceAtLeast(0),
        )
    }
}

@Composable
internal fun SettingsAction(
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 4.dp),
    ) {
        Text(text = title, style = MaterialTheme.typography.bodyLarge)
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
internal fun vibrationStrengthLabel(strength: VibrationStrength): String = when (strength) {
    VibrationStrength.LIGHT -> stringResource(R.string.settings_haptics_strength_light)
    VibrationStrength.MEDIUM -> stringResource(R.string.settings_haptics_strength_medium)
    VibrationStrength.STRONG -> stringResource(R.string.settings_haptics_strength_strong)
}

@Composable
internal fun vibrationStrengthDesc(strength: VibrationStrength): String = when (strength) {
    VibrationStrength.LIGHT -> stringResource(R.string.settings_haptics_strength_light_desc)
    VibrationStrength.MEDIUM -> stringResource(R.string.settings_haptics_strength_medium_desc)
    VibrationStrength.STRONG -> stringResource(R.string.settings_haptics_strength_strong_desc)
}

@Composable
internal fun themeModeLabel(mode: ThemeMode): String = when (mode) {
    ThemeMode.SYSTEM -> stringResource(R.string.theme_system)
    ThemeMode.DARK -> stringResource(R.string.theme_dark)
    ThemeMode.LIGHT -> stringResource(R.string.theme_light)
}

@Composable
internal fun favoritesDisplayModeLabel(mode: FavoritesDisplayMode): String = when (mode) {
    FavoritesDisplayMode.DEFAULT -> stringResource(R.string.favorites_display_default)
    FavoritesDisplayMode.ICONS_ONLY -> stringResource(R.string.favorites_display_icons_only)
    FavoritesDisplayMode.NAMES_ONLY -> stringResource(R.string.favorites_display_names_only)
}

@Composable
internal fun folderIconStyleLabel(style: FolderIconStyle): String = when (style) {
    FolderIconStyle.GRID -> stringResource(R.string.folder_icon_style_grid)
    FolderIconStyle.CATEGORY -> stringResource(R.string.folder_icon_style_category)
}

@Composable
internal fun folderIconStyleDesc(style: FolderIconStyle): String = when (style) {
    FolderIconStyle.GRID -> stringResource(R.string.folder_icon_style_grid_desc)
    FolderIconStyle.CATEGORY -> stringResource(R.string.folder_icon_style_category_desc)
}

@Composable
internal fun favoritesDisplayModeDesc(mode: FavoritesDisplayMode): String = when (mode) {
    FavoritesDisplayMode.DEFAULT -> stringResource(R.string.favorites_display_default_desc)
    FavoritesDisplayMode.ICONS_ONLY -> stringResource(R.string.favorites_display_icons_only_desc)
    FavoritesDisplayMode.NAMES_ONLY -> stringResource(R.string.favorites_display_names_only_desc)
}

@Composable
internal fun quickChipsPositionLabel(position: QuickChipsPosition): String = when (position) {
    QuickChipsPosition.BOTTOM -> stringResource(R.string.settings_quick_chips_position_bottom)
    QuickChipsPosition.UNDER_WEATHER -> stringResource(R.string.settings_quick_chips_position_under_weather)
    QuickChipsPosition.UNDER_WIDGET -> stringResource(R.string.settings_quick_chips_position_under_widget)
}

@Composable
internal fun quickChipsPositionDesc(position: QuickChipsPosition): String = when (position) {
    QuickChipsPosition.BOTTOM -> stringResource(R.string.settings_quick_chips_position_bottom_desc)
    QuickChipsPosition.UNDER_WEATHER ->
        stringResource(R.string.settings_quick_chips_position_under_weather_desc)
    QuickChipsPosition.UNDER_WIDGET ->
        stringResource(R.string.settings_quick_chips_position_under_widget_desc)
}

@Composable
internal fun SheetSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        color = SheetInk.copy(alpha = 0.62f),
        modifier = modifier.padding(horizontal = 4.dp, vertical = 4.dp),
    )
}

@Composable
internal fun SheetToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 12.dp, horizontal = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = SheetInk,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = SheetInk.copy(alpha = 0.62f),
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

internal fun formatInlineNotificationsSummary(
    favorites: Boolean,
    folders: Boolean,
    appList: Boolean,
    favoritesLabel: String,
    foldersLabel: String,
    appListLabel: String,
    offLabel: String,
): String {
    val enabled = buildList {
        if (favorites) add(favoritesLabel)
        if (folders) add(foldersLabel)
        if (appList) add(appListLabel)
    }
    return if (enabled.isEmpty()) offLabel else enabled.joinToString(", ")
}
