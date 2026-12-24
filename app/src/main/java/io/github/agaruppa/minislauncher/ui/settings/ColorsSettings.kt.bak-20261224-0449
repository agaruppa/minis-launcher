package io.github.agaruppa.minislauncher.ui.settings

import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.agaruppa.minislauncher.R
import io.github.agaruppa.minislauncher.data.repository.HomePrefs
import io.github.agaruppa.minislauncher.ui.theme.AppPalette
import io.github.agaruppa.minislauncher.ui.theme.ColorSchemePreset
import io.github.agaruppa.minislauncher.ui.theme.CustomColorScheme
import io.github.agaruppa.minislauncher.ui.theme.DEFAULT_DESKTOP_COLOR_HEX
import io.github.agaruppa.minislauncher.ui.theme.DEFAULT_SCRIM_PERCENT
import io.github.agaruppa.minislauncher.ui.theme.MAX_SCRIM_PERCENT
import io.github.agaruppa.minislauncher.ui.theme.MIN_CARD_ACCENT_CONTRAST
import io.github.agaruppa.minislauncher.ui.theme.OverrideSlot
import io.github.agaruppa.minislauncher.ui.theme.PaletteOverrides
import io.github.agaruppa.minislauncher.ui.theme.applyOverrides
import io.github.agaruppa.minislauncher.ui.theme.contrastRatio
import io.github.agaruppa.minislauncher.ui.theme.resolveColorScheme
import io.github.agaruppa.minislauncher.ui.theme.paletteFor
import io.github.agaruppa.minislauncher.ui.theme.parseHexColor
import io.github.agaruppa.minislauncher.ui.theme.toHex
import io.github.agaruppa.minislauncher.util.ThemeMode
import io.github.agaruppa.minislauncher.util.WallpaperBackground
import io.github.agaruppa.minislauncher.util.WallpaperImageStore
import kotlin.math.roundToInt

/** Swatches offered for the custom background and accent, next to the free HEX field. */
private val CustomSwatches = listOf(
    "#141318", "#0B1220", "#101820", "#1B1B1F", "#000000", "#231A2E",
    "#FBF7F2", "#F3F7FA", "#FFFFFF", "#FEF7FF", "#EDEAF2", "#2B2930",
)

private val AccentSwatches = listOf(
    "#D0BCFF", "#8AB4F8", "#A8C7FA", "#7CC4E8", "#F0B27A", "#FFB4AB",
    "#6750A4", "#1A56A8", "#2C6E9B", "#A2561E", "#3D7FB8", "#1B1B1F",
)

/** Order of the presets inside each group of the day and night scheme lists. */
private val DarkPresets = listOf(
    ColorSchemePreset.MINIS,
    ColorSchemePreset.GRAPHITE,
    ColorSchemePreset.MIDNIGHT,
    ColorSchemePreset.OLED,
)

private val LightPresets = listOf(ColorSchemePreset.WARM, ColorSchemePreset.COOL)

private val SystemPresets = listOf(ColorSchemePreset.DYNAMIC, ColorSchemePreset.CUSTOM)

/**
 * Settings → Colors: theme mode (follow the system or pick day/night), a separate scheme for
 * day and night with per-scheme colour tweaks, the owner's own colours and the desktop
 * background (system wallpaper, solid colour or a picture, with dim and blur).
 */
@Composable
internal fun ColorsSettingsContent(
    homePrefs: HomePrefs,
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit,
    onSelectDayScheme: (String) -> Unit,
    onSelectNightScheme: (String) -> Unit,
    onPaletteOverride: (presetId: String, dark: Boolean, slot: OverrideSlot, value: String?) -> Unit,
    onClearPaletteOverrides: (presetId: String) -> Unit,
    onCustomColorsChange: (background: String, accent: String) -> Unit,
    onWallpaperBackgroundChange: (String) -> Unit,
    onWallpaperColorChange: (String) -> Unit,
    onWallpaperImagePicked: (Uri) -> Unit,
    onWallpaperImageClear: () -> Unit,
    onWallpaperBlurChangeFinished: (Int) -> Unit,
    onWallpaperDimChangeFinished: (Int) -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val dayPreset = ColorSchemePreset.fromId(homePrefs.colorScheme)
    // No night scheme picked yet: the day scheme is used for the night too.
    val nightPreset = ColorSchemePreset.fromId(homePrefs.colorSchemeDark ?: homePrefs.colorScheme)
    val custom = remember(homePrefs.customColorScheme) {
        CustomColorScheme.parse(homePrefs.customColorScheme)
    }
    val overrides = remember(homePrefs.paletteOverrides) {
        PaletteOverrides.parse(homePrefs.paletteOverrides)
    }
    val backgroundMode = WallpaperBackground.fromId(homePrefs.wallpaperBackground)
    val followSystem = themeMode == ThemeMode.SYSTEM
    val resolved = remember(themeMode, dayPreset, nightPreset, systemDark) {
        resolveColorScheme(themeMode, dayPreset, nightPreset, systemDark)
    }
    val previewOverride = overrides.forPreset(resolved.preset.id, resolved.dark)
    val previewPalette = remember(resolved, custom, previewOverride) {
        paletteFor(resolved.preset, custom, resolved.dark, null, previewOverride)
    }

    SectionHeader(title = stringResource(R.string.settings_colors_preview))
    FolderCardPreview(
        palette = previewPalette,
        label = stringResource(resolved.preset.labelRes),
    )

    SectionHeader(title = stringResource(R.string.settings_colors_section_theme))
    SettingsToggle(
        title = stringResource(R.string.settings_colors_follow_system),
        subtitle = stringResource(R.string.settings_theme_desc),
        checked = followSystem,
        onCheckedChange = { follow ->
            onThemeModeChange(
                if (follow) ThemeMode.SYSTEM else if (systemDark) ThemeMode.DARK else ThemeMode.LIGHT,
            )
        },
    )
    DayNightSegment(
        night = themeMode == ThemeMode.DARK,
        enabled = !followSystem,
        onSelect = { night -> onThemeModeChange(if (night) ThemeMode.DARK else ThemeMode.LIGHT) },
    )

    SchemeBlock(
        title = stringResource(R.string.settings_colors_scheme_day),
        preset = dayPreset,
        dark = false,
        custom = custom,
        overrides = overrides,
        onSelect = onSelectDayScheme,
        onPaletteOverride = onPaletteOverride,
        onClearPaletteOverrides = onClearPaletteOverrides,
    )
    SchemeBlock(
        title = stringResource(R.string.settings_colors_scheme_night),
        preset = nightPreset,
        dark = true,
        custom = custom,
        overrides = overrides,
        onSelect = onSelectNightScheme,
        onPaletteOverride = onPaletteOverride,
        onClearPaletteOverrides = onClearPaletteOverrides,
    )

    if (dayPreset == ColorSchemePreset.CUSTOM || nightPreset == ColorSchemePreset.CUSTOM) {
        SectionHeader(title = stringResource(R.string.settings_colors_custom_title))
        Text(
            text = stringResource(R.string.settings_colors_custom_desc),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
        )
        CustomColorEditor(
            initial = custom,
            onApply = onCustomColorsChange,
        )
    }

    SectionHeader(title = stringResource(R.string.settings_colors_desktop_title))
    WallpaperBackground.entries.forEach { mode ->
        PickerOptionRow(
            title = stringResource(wallpaperBackgroundLabelRes(mode)),
            subtitle = wallpaperBackgroundSummary(mode, homePrefs),
            selected = mode == backgroundMode,
            onClick = { onWallpaperBackgroundChange(mode.id) },
        )
    }
    if (backgroundMode == WallpaperBackground.COLOR) {
        DesktopColorPicker(
            initial = homePrefs.wallpaperColor,
            onApply = onWallpaperColorChange,
        )
    }
    if (backgroundMode == WallpaperBackground.IMAGE) {
        WallpaperPicturePicker(
            storedName = homePrefs.wallpaperImage,
            onPicked = onWallpaperImagePicked,
            onClear = onWallpaperImageClear,
        )
    }
    if (backgroundMode != WallpaperBackground.SYSTEM) {
        var blurSlider by remember(homePrefs.wallpaperBlurPercent) {
            mutableFloatStateOf(homePrefs.wallpaperBlurPercent.toFloat())
        }
        var dimSlider by remember(homePrefs.wallpaperDimPercent) {
            mutableFloatStateOf(homePrefs.wallpaperDimPercent.toFloat())
        }
        val blur = blurSlider.roundToInt()
        SettingsSliderRow(
            title = stringResource(R.string.settings_wallpaper_blur),
            valueLabel = if (blur == 0) stringResource(R.string.settings_off) else "$blur%",
            subtitle = stringResource(R.string.settings_wallpaper_blur_desc),
            value = blurSlider,
            onValueChange = { blurSlider = it },
            onValueChangeFinished = { onWallpaperBlurChangeFinished(blurSlider.roundToInt()) },
            valueRange = 0f..100f,
            steps = 9,
        )
        val dim = dimSlider.roundToInt()
        SettingsSliderRow(
            title = stringResource(R.string.settings_wallpaper_dim),
            valueLabel = if (dim == 0) stringResource(R.string.settings_off) else "$dim%",
            subtitle = stringResource(R.string.settings_wallpaper_dim_desc),
            value = dimSlider,
            onValueChange = { dimSlider = it },
            onValueChangeFinished = { onWallpaperDimChangeFinished(dimSlider.roundToInt()) },
            valueRange = 0f..70f,
            steps = 13,
        )
    }
}

/** Preview of the scheme that is on screen right now: a folder card over its own background. */
@Composable
private fun FolderCardPreview(palette: AppPalette, label: String) {
    val card = palette.cardContainer
    val cardInk = if (card.luminance() > 0.5f) Color(0xFF161618) else palette.onSurface
    val cardAccent = if (contrastRatio(palette.primary, card) >= MIN_CARD_ACCENT_CONTRAST) {
        palette.primary
    } else {
        cardInk
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(palette.background)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
            .padding(14.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(card)
                .padding(horizontal = 14.dp, vertical = 12.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = cardAccent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.settings_colors_preview),
                style = MaterialTheme.typography.bodySmall,
                color = cardInk.copy(alpha = 0.74f),
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                repeat(3) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(palette.surface),
                    )
                }
            }
        }
    }
}

/** Day / night segmented switch; only active while the theme does not follow the system. */
@Composable
private fun DayNightSegment(night: Boolean, enabled: Boolean, onSelect: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        SegmentButton(
            label = stringResource(R.string.settings_colors_day),
            selected = !night,
            enabled = enabled,
            modifier = Modifier.weight(1f),
        ) { onSelect(false) }
        SegmentButton(
            label = stringResource(R.string.settings_colors_night),
            selected = night,
            enabled = enabled,
            modifier = Modifier.weight(1f),
        ) { onSelect(true) }
    }
}

@Composable
private fun SegmentButton(
    label: String,
    selected: Boolean,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) MaterialTheme.colorScheme.primary else Color.Transparent)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = when {
                !enabled -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                selected -> MaterialTheme.colorScheme.onPrimary
                else -> MaterialTheme.colorScheme.onSurface
            },
        )
    }
}

/** One scheme list (day or night): presets grouped by family plus its colour tweaks. */
@Composable
private fun SchemeBlock(
    title: String,
    preset: ColorSchemePreset,
    dark: Boolean,
    custom: CustomColorScheme,
    overrides: PaletteOverrides,
    onSelect: (String) -> Unit,
    onPaletteOverride: (String, Boolean, OverrideSlot, String?) -> Unit,
    onClearPaletteOverrides: (String) -> Unit,
) {
    SectionHeader(title = title)
    val groups = listOf(
        R.string.settings_colors_group_dark to DarkPresets,
        R.string.settings_colors_group_light to LightPresets,
        R.string.settings_colors_group_system to SystemPresets,
    )
    groups.forEach { (groupRes, presets) ->
        Text(
            text = stringResource(groupRes),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
        )
        presets.forEach { option ->
            val override = overrides.forPreset(option.id, dark)
            val palette = remember(option, custom, dark, override) {
                paletteFor(option, custom, dark, null, override)
            }
            val dynamicUnavailable = option == ColorSchemePreset.DYNAMIC &&
                Build.VERSION.SDK_INT < Build.VERSION_CODES.S
            val description = if (dynamicUnavailable) {
                stringResource(R.string.settings_colors_dynamic_unavailable)
            } else {
                stringResource(presetDescriptionRes(option))
            }
            SchemeRow(
                title = stringResource(option.labelRes),
                subtitle = description,
                palette = palette,
                selected = option == preset,
                modified = overrides.isModified(option.id),
                onClick = { onSelect(option.id) },
            )
        }
    }
    OverrideEditor(
        preset = preset,
        dark = dark,
        custom = custom,
        overrides = overrides,
        onPaletteOverride = onPaletteOverride,
        onClearPaletteOverrides = onClearPaletteOverrides,
    )
}

/** Colour tweaks of the picked scheme: card, background, surface, accent and scrim opacity. */
@Composable
private fun OverrideEditor(
    preset: ColorSchemePreset,
    dark: Boolean,
    custom: CustomColorScheme,
    overrides: PaletteOverrides,
    onPaletteOverride: (String, Boolean, OverrideSlot, String?) -> Unit,
    onClearPaletteOverrides: (String) -> Unit,
) {
    val override = overrides.forPreset(preset.id, dark)
    val basePalette = remember(preset, custom, dark) { paletteFor(preset, custom, dark) }
    val modified = !override.isEmpty
    val customScheme = preset == ColorSchemePreset.CUSTOM
    val schemeName = stringResource(preset.labelRes)
    val header = if (modified) {
        "$schemeName (${stringResource(R.string.settings_colors_scheme_modified)})"
    } else {
        schemeName
    }

    SectionHeader(title = stringResource(R.string.settings_colors_overrides_title))
    Text(
        text = stringResource(R.string.settings_colors_overrides_desc),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
    )
    Text(
        text = stringResource(R.string.settings_colors_override_polarity_hint),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
    )
    Text(
        text = header,
        style = MaterialTheme.typography.titleSmall,
        modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
    )
    if (modified) {
        SettingsAction(
            title = stringResource(R.string.settings_colors_override_reset_all),
            subtitle = stringResource(R.string.settings_colors_override_reset_all_desc),
            onClick = { onClearPaletteOverrides(preset.id) },
        )
    }
    OverrideColorRow(
        title = stringResource(R.string.settings_colors_override_card),
        base = basePalette.cardContainer,
        current = override.cardContainer,
        swatches = CustomSwatches,
        onPick = { onPaletteOverride(preset.id, dark, OverrideSlot.CARD, it) },
    )
    OverrideColorRow(
        title = stringResource(R.string.settings_colors_override_background),
        base = basePalette.background,
        current = override.background,
        enabled = !customScheme,
        swatches = CustomSwatches,
        onPick = { onPaletteOverride(preset.id, dark, OverrideSlot.BACKGROUND, it) },
    )
    OverrideColorRow(
        title = stringResource(R.string.settings_colors_override_surface),
        base = basePalette.surface,
        current = override.surface,
        swatches = CustomSwatches,
        onPick = { onPaletteOverride(preset.id, dark, OverrideSlot.SURFACE, it) },
    )
    OverrideColorRow(
        title = stringResource(R.string.settings_colors_override_accent),
        base = basePalette.primary,
        current = override.accent,
        enabled = !customScheme,
        swatches = AccentSwatches,
        onPick = { onPaletteOverride(preset.id, dark, OverrideSlot.ACCENT, it) },
    )
    if (customScheme) {
        Text(
            text = stringResource(R.string.settings_colors_override_custom_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
        )
    }
    OverrideScrimRow(
        value = override.scrimPercent ?: DEFAULT_SCRIM_PERCENT,
        modified = override.scrimPercent != null,
        onPick = { onPaletteOverride(preset.id, dark, OverrideSlot.SCRIM, it) },
    )
}

/** One colour slot: shows the scheme colour or the override, expands into the HEX editor. */
@Composable
private fun OverrideColorRow(
    title: String,
    base: Color,
    current: Color?,
    swatches: List<String>,
    enabled: Boolean = true,
    onPick: (String?) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    var hexText by remember(current == null, expanded) {
        mutableStateOf((current ?: base).toHex())
    }
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = enabled) { expanded = !expanded }
                .padding(vertical = 10.dp, horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(current ?: base)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (enabled) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
                Text(
                    text = current?.toHex() ?: stringResource(R.string.settings_colors_override_default),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (current != null && enabled) {
                Text(
                    text = stringResource(R.string.settings_colors_override_reset),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onPick(null) }
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                )
            }
        }
        if (expanded && enabled) {
            ColorFieldRow(
                title = title,
                swatches = swatches,
                hex = hexText,
                onHexChange = { text ->
                    hexText = text
                    parseHexColor(text)?.let { onPick(it.toHex()) }
                },
                onSwatch = { value ->
                    hexText = value
                    onPick(value)
                },
            )
        }
    }
}

/** Scrim opacity of the scheme, 0..80 percent. */
@Composable
private fun OverrideScrimRow(value: Int, modified: Boolean, onPick: (String?) -> Unit) {
    var slider by remember(value) { mutableFloatStateOf(value.toFloat()) }
    val percent = slider.roundToInt()
    SettingsSliderRow(
        title = stringResource(R.string.settings_colors_override_scrim),
        valueLabel = "$percent%",
        subtitle = if (modified) {
            stringResource(R.string.settings_colors_scheme_modified)
        } else {
            stringResource(R.string.settings_colors_override_default)
        },
        value = slider,
        onValueChange = { slider = it },
        onValueChangeFinished = { onPick(slider.roundToInt().toString()) },
        valueRange = 0f..MAX_SCRIM_PERCENT.toFloat(),
        steps = 15,
    )
    if (modified) {
        Text(
            text = stringResource(R.string.settings_colors_override_reset),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .padding(horizontal = 4.dp)
                .clip(RoundedCornerShape(8.dp))
                .clickable { onPick(null) }
                .padding(horizontal = 8.dp, vertical = 6.dp),
        )
    }
}

/** One scheme in the list: live preview swatch, name, description and a tick when picked. */
@Composable
private fun SchemeRow(
    title: String,
    subtitle: String,
    palette: AppPalette,
    selected: Boolean,
    onClick: () -> Unit,
    modified: Boolean = false,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SchemeSwatch(palette = palette)
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (modified) {
            Text(
                text = stringResource(R.string.settings_colors_scheme_modified),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
            )
            Spacer(modifier = Modifier.width(6.dp))
        }
        Text(
            text = if (selected) "✓" else "",
            style = MaterialTheme.typography.bodyLarge,
        )
    }
}

/** Miniature of a palette: background, a surface card, the accent pill and ink lines. */
@Composable
private fun SchemeSwatch(palette: AppPalette, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(width = 52.dp, height = 36.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(palette.background)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(10.dp)),
    ) {
        Box(
            modifier = Modifier
                .padding(start = 6.dp, top = 6.dp)
                .size(width = 26.dp, height = 12.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(palette.surface),
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 6.dp, bottom = 6.dp)
                .size(width = 16.dp, height = 6.dp)
                .clip(CircleShape)
                .background(palette.primary),
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 6.dp, bottom = 7.dp)
                .size(width = 14.dp, height = 4.dp)
                .clip(CircleShape)
                .background(palette.onBackground.copy(alpha = 0.75f)),
        )
    }
}

/** Custom background and accent: swatches for a quick pick plus a free HEX field. */
@Composable
private fun CustomColorEditor(
    initial: CustomColorScheme,
    onApply: (background: String, accent: String) -> Unit,
) {
    var backgroundText by remember(initial.background) { mutableStateOf(initial.background.toHex()) }
    var accentText by remember(initial.accent) { mutableStateOf(initial.accent.toHex()) }
    val background = parseHexColor(backgroundText)
    val accent = parseHexColor(accentText)
    val invalidLabel = stringResource(R.string.settings_colors_custom_invalid)
    val preview = remember(background, accent) {
        if (background != null && accent != null) {
            CustomColorScheme(background, accent).toPalette()
        } else {
            null
        }
    }
    ColorFieldRow(
        title = stringResource(R.string.settings_colors_custom_background),
        swatches = CustomSwatches,
        hex = backgroundText,
        onHexChange = { backgroundText = it },
        onSwatch = { backgroundText = it },
    )
    ColorFieldRow(
        title = stringResource(R.string.settings_colors_custom_accent),
        swatches = AccentSwatches,
        hex = accentText,
        onHexChange = { accentText = it },
        onSwatch = { accentText = it },
    )
    if (preview != null) {
        Row(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SchemeSwatch(palette = preview)
            Spacer(modifier = Modifier.width(14.dp))
            Text(
                text = stringResource(R.string.settings_colors_custom_preview),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    } else {
        Text(
            text = invalidLabel,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
        )
    }
    SettingsAction(
        title = stringResource(R.string.settings_colors_custom_apply),
        subtitle = stringResource(R.string.settings_colors_custom_apply_desc),
        onClick = {
            if (background != null && accent != null) {
                onApply(background.toHex(), accent.toHex())
            }
        },
    )
}

@Composable
private fun ColorFieldRow(
    title: String,
    swatches: List<String>,
    hex: String,
    onHexChange: (String) -> Unit,
    onSwatch: (String) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp, horizontal = 4.dp)) {
        Text(text = title, style = MaterialTheme.typography.bodyMedium)
        Spacer(modifier = Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            swatches.take(6).forEach { value ->
                SwatchDot(hex = value, selected = value.equals(hex.trim(), ignoreCase = true)) {
                    onSwatch(value)
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            swatches.drop(6).forEach { value ->
                SwatchDot(hex = value, selected = value.equals(hex.trim(), ignoreCase = true)) {
                    onSwatch(value)
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(
            value = hex,
            onValueChange = onHexChange,
            singleLine = true,
            isError = parseHexColor(hex) == null,
            modifier = Modifier.fillMaxWidth(),
            textStyle = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
private fun SwatchDot(hex: String, selected: Boolean, onClick: () -> Unit) {
    val color = parseHexColor(hex) ?: Color.Gray
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(color)
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.outlineVariant
                },
                shape = CircleShape,
            )
            .clickable(onClick = onClick),
    )
}

/** Solid desktop colour: swatches plus a free HEX field. */
@Composable
private fun DesktopColorPicker(initial: String, onApply: (String) -> Unit) {
    var text by remember(initial) { mutableStateOf(initial) }
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp)) {
        Text(
            text = stringResource(R.string.settings_wallpaper_color),
            style = MaterialTheme.typography.bodyMedium,
        )
        Text(
            text = stringResource(R.string.settings_wallpaper_color_desc),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CustomSwatches.take(6).forEach { value ->
                SwatchDot(hex = value, selected = value.equals(text.trim(), ignoreCase = true)) {
                    text = value
                    onApply(value)
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CustomSwatches.drop(6).forEach { value ->
                SwatchDot(hex = value, selected = value.equals(text.trim(), ignoreCase = true)) {
                    text = value
                    onApply(value)
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(
            value = text,
            onValueChange = { text = it },
            singleLine = true,
            isError = parseHexColor(text) == null,
            modifier = Modifier.fillMaxWidth(),
            textStyle = MaterialTheme.typography.bodyMedium,
        )
        SettingsAction(
            title = stringResource(R.string.settings_colors_custom_apply),
            subtitle = stringResource(R.string.settings_wallpaper_color_apply_desc),
            onClick = { if (parseHexColor(text) != null) onApply(text.trim()) },
        )
    }
}

/** Picture picker: system document picker, the picture is copied into private storage. */
@Composable
private fun WallpaperPicturePicker(
    storedName: String?,
    onPicked: (Uri) -> Unit,
    onClear: () -> Unit,
) {
    val pickLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri -> if (uri != null) onPicked(uri) }
    SettingsAction(
        title = stringResource(R.string.settings_wallpaper_pick_image),
        subtitle = storedName?.let { stringResource(R.string.settings_wallpaper_image_stored, it) }
            ?: stringResource(R.string.settings_wallpaper_image_missing),
        onClick = { pickLauncher.launch(arrayOf("image/*")) },
    )
    if (storedName != null) {
        SettingsAction(
            title = stringResource(R.string.settings_wallpaper_remove_image),
            subtitle = stringResource(R.string.settings_wallpaper_remove_image_desc),
            onClick = onClear,
        )
    }
}

@Composable
private fun wallpaperBackgroundSummary(mode: WallpaperBackground, homePrefs: HomePrefs): String =
    when (mode) {
        WallpaperBackground.SYSTEM -> stringResource(R.string.wallpaper_background_system_desc)
        WallpaperBackground.COLOR -> homePrefs.wallpaperColor
        WallpaperBackground.IMAGE -> homePrefs.wallpaperImage
            ?: stringResource(R.string.settings_wallpaper_image_missing)
    }

private fun wallpaperBackgroundLabelRes(mode: WallpaperBackground): Int = when (mode) {
    WallpaperBackground.SYSTEM -> R.string.wallpaper_background_system
    WallpaperBackground.COLOR -> R.string.wallpaper_background_color
    WallpaperBackground.IMAGE -> R.string.wallpaper_background_image
}

private fun presetDescriptionRes(preset: ColorSchemePreset): Int = when (preset) {
    ColorSchemePreset.MINIS -> R.string.color_scheme_minis_desc
    ColorSchemePreset.GRAPHITE -> R.string.color_scheme_graphite_desc
    ColorSchemePreset.MIDNIGHT -> R.string.color_scheme_midnight_desc
    ColorSchemePreset.OLED -> R.string.color_scheme_oled_desc
    ColorSchemePreset.WARM -> R.string.color_scheme_warm_desc
    ColorSchemePreset.COOL -> R.string.color_scheme_cool_desc
    ColorSchemePreset.DYNAMIC -> R.string.color_scheme_dynamic_desc
    ColorSchemePreset.CUSTOM -> R.string.color_scheme_custom_desc
}
