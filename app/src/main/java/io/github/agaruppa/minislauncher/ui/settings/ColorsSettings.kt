package io.github.agaruppa.minislauncher.ui.settings

import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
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
import io.github.agaruppa.minislauncher.ui.theme.DEFAULT_SCRIM_PERCENT
import io.github.agaruppa.minislauncher.ui.theme.MAX_SCRIM_PERCENT
import io.github.agaruppa.minislauncher.ui.theme.MIN_CARD_ACCENT_CONTRAST
import io.github.agaruppa.minislauncher.ui.theme.MIN_TEXT_COLOR_SAVE_CONTRAST
import io.github.agaruppa.minislauncher.ui.theme.MIN_TEXT_COLOR_WARN_CONTRAST
import io.github.agaruppa.minislauncher.ui.theme.OverrideSlot
import io.github.agaruppa.minislauncher.ui.theme.PaletteOverrides
import io.github.agaruppa.minislauncher.ui.theme.SheetAccent
import io.github.agaruppa.minislauncher.ui.theme.TextColorChoice
import io.github.agaruppa.minislauncher.ui.theme.textColorInk
import io.github.agaruppa.minislauncher.ui.theme.contrastRatio
import io.github.agaruppa.minislauncher.ui.theme.paletteFor
import io.github.agaruppa.minislauncher.ui.theme.parseHexColor
import io.github.agaruppa.minislauncher.ui.theme.resolveColorScheme
import io.github.agaruppa.minislauncher.ui.theme.toHex
import io.github.agaruppa.minislauncher.util.ThemeMode
import io.github.agaruppa.minislauncher.util.WallpaperBackground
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
 * Settings → Colors, one place for everything that paints the launcher: the live preview, the
 * theme (system / day / night), a single scheme list with a day/night polarity switch, the
 * tuning of the picked scheme, and the desktop background. Every change is written at once, so
 * there is no Save button; the only explicit action is "Reset all colors" at the bottom.
 */
@Composable
internal fun ColorsSettingsContent(
    homePrefs: HomePrefs,
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit,
    onSelectDayScheme: (String) -> Unit,
    onSelectNightScheme: (String) -> Unit,
    onPaletteOverride: (presetId: String, dark: Boolean, slot: OverrideSlot, value: String?) -> Unit,
    onTextColorChange: (String) -> Unit,
    onClearPaletteOverrides: (presetId: String, dark: Boolean) -> Unit,
    onCustomColorsChange: (background: String, accent: String) -> Unit,
    onWallpaperBackgroundChange: (String) -> Unit,
    onWallpaperColorChange: (String) -> Unit,
    onWallpaperImagePicked: (Uri) -> Unit,
    onWallpaperImageClear: () -> Unit,
    onWallpaperBlurChangeFinished: (Int) -> Unit,
    onWallpaperDimChangeFinished: (Int) -> Unit,
    onResetAllColors: () -> Unit,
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
    val resolved = remember(themeMode, dayPreset, nightPreset, systemDark) {
        resolveColorScheme(themeMode, dayPreset, nightPreset, systemDark)
    }
    val previewOverride = overrides.forPreset(resolved.preset.id, resolved.dark)
    val previewDynamic = if (resolved.preset == ColorSchemePreset.DYNAMIC) {
        io.github.agaruppa.minislauncher.ui.theme.rememberDynamicPalette(resolved.dark)
    } else {
        null
    }
    val previewPalette = remember(resolved, custom, previewDynamic, previewOverride, homePrefs.textColor) {
        paletteFor(
            preset = resolved.preset,
            custom = custom,
            darkTheme = resolved.dark,
            dynamic = previewDynamic,
            overrides = previewOverride,
            textColor = homePrefs.textColor,
        )
    }
    // The list edits one polarity at a time; it starts on the polarity that is on screen now.
    var editingDark by remember(resolved.dark) { mutableStateOf(resolved.dark) }
    val activePreset = if (editingDark) nightPreset else dayPreset

    SectionHeader(title = stringResource(R.string.settings_colors_preview))
    FolderCardPreview(
        palette = previewPalette,
        label = schemeLabel(resolved.preset, resolved.dark),
    )

    SectionHeader(title = stringResource(R.string.settings_colors_section_theme))
    ThemeModeSegment(mode = themeMode, onSelect = onThemeModeChange)

    SectionHeader(title = stringResource(R.string.settings_colors_scheme_title))
    Text(
        text = stringResource(
            R.string.settings_colors_scheme_active,
            schemeLabel(resolved.preset, resolved.dark),
        ),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
    )
    PolaritySegment(
        dark = editingDark,
        onSelect = { dark -> editingDark = dark },
    )
    val familyPresets = if (editingDark) DarkPresets else LightPresets
    // The scheme picked for this polarity stays visible even when it comes from the other family.
    val shownFamily = if (activePreset in familyPresets || activePreset in SystemPresets) {
        familyPresets
    } else {
        familyPresets + activePreset
    }
    val groups = listOf(
        (if (editingDark) {
            R.string.settings_colors_group_dark
        } else {
            R.string.settings_colors_group_light
        }) to shownFamily,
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
            val override = overrides.forPreset(option.id, editingDark)
            val dynamicForOption = if (option == ColorSchemePreset.DYNAMIC) {
                io.github.agaruppa.minislauncher.ui.theme.rememberDynamicPalette(editingDark)
            } else {
                null
            }
            val palette = remember(option, custom, editingDark, dynamicForOption, override, homePrefs.textColor) {
                paletteFor(
                    preset = option,
                    custom = custom,
                    darkTheme = editingDark,
                    dynamic = dynamicForOption,
                    overrides = override,
                    textColor = homePrefs.textColor,
                )
            }
            val dynamicUnavailable = option == ColorSchemePreset.DYNAMIC &&
                Build.VERSION.SDK_INT < Build.VERSION_CODES.S
            val familyMatches = option in SystemPresets || option in familyPresets
            val description = when {
                dynamicUnavailable -> stringResource(R.string.settings_colors_dynamic_unavailable)
                familyMatches -> stringResource(presetDescriptionRes(option))
                // A scheme carried over from the other family: its text describes that family.
                else -> ""
            }
            SchemeRow(
                title = stringResource(option.labelRes),
                subtitle = description,
                palette = palette,
                selected = option == activePreset,
                modified = overrides.isModified(option.id, editingDark),
                onClick = {
                    if (editingDark) onSelectNightScheme(option.id) else onSelectDayScheme(option.id)
                },
            )
        }
    }
    SchemeTuning(
        preset = activePreset,
        dark = editingDark,
        custom = custom,
        overrides = overrides,
        onPaletteOverride = onPaletteOverride,
        onClearPaletteOverrides = onClearPaletteOverrides,
        onCustomColorsChange = onCustomColorsChange,
    )

    SectionHeader(title = stringResource(R.string.settings_colors_text_title))
    TextColorSection(
        stored = homePrefs.textColor,
        background = previewPalette.background,
        onPick = onTextColorChange,
    )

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
    if (backgroundMode == WallpaperBackground.IMAGE) {
        var blurSlider by remember(homePrefs.wallpaperBlurPercent) {
            mutableFloatStateOf(homePrefs.wallpaperBlurPercent.toFloat())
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
    }
    var dimSlider by remember(homePrefs.wallpaperDimPercent) {
        mutableFloatStateOf(homePrefs.wallpaperDimPercent.toFloat())
    }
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

    ResetAllColorsRow(onClick = onResetAllColors)
}

/** Swatches offered for the owner's own text colour, next to the free HEX field. */
internal val TextColorSwatches = listOf(
    "#FFFFFF", "#F3F1F6", "#E0E0E0", "#BDBDBD", "#8A8A8A", "#5C5C5C",
    "#14121A", "#000000", "#FFD54F", "#7CC4E8", "#FF8A80", "#A5D6A7",
)

/**
 * Text colour of the launcher: Auto keeps the ink that comes with the scheme, Light and Dark
 * force one, "Own" opens the swatches and the HEX field. Any picked ink that would be
 * invisible on the current background (contrast below [MIN_TEXT_COLOR_SAVE_CONTRAST]) is not
 * saved — the Light and Dark segments are held to the same rule as the owner's own hex — and
 * a weak or refused colour is called out under the control.
 */
@Composable
private fun TextColorSection(stored: String, background: Color, onPick: (String) -> Unit) {
    val mode = TextColorChoice.modeOf(stored)
    val storedHex = textColorInk(stored)?.toHex()
    var hexText by remember(stored) { mutableStateOf(storedHex ?: TextColorSwatches.first()) }
    // Set when the last pick was refused, so the warning appears instead of a silent no-op.
    var refused by remember(stored) { mutableStateOf(false) }
    val pickChoice: (Color, String) -> Unit = { ink, storedValue ->
        if (contrastRatio(ink, background) >= MIN_TEXT_COLOR_SAVE_CONTRAST) {
            refused = false
            onPick(storedValue)
        } else {
            refused = true
        }
    }
    val pickInk: (Color) -> Unit = { ink -> pickChoice(ink, ink.toHex()) }
    val pickHex: (String) -> Unit = { value ->
        hexText = value
        parseHexColor(value)?.let(pickInk)
    }
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp)) {
        Text(
            text = stringResource(R.string.settings_colors_text_desc),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            TextColorChoice.entries.forEach { choice ->
                SegmentButton(
                    label = stringResource(textColorChoiceLabelRes(choice)),
                    selected = mode == choice,
                    modifier = Modifier.weight(1f),
                ) {
                    when (choice) {
                        TextColorChoice.AUTO -> {
                            refused = false
                            onPick(TextColorChoice.AUTO.id)
                        }
                        TextColorChoice.LIGHT ->
                            textColorInk(TextColorChoice.LIGHT.id)?.let { ink ->
                                pickChoice(ink, TextColorChoice.LIGHT.id)
                            }
                        TextColorChoice.DARK ->
                            textColorInk(TextColorChoice.DARK.id)?.let { ink ->
                                pickChoice(ink, TextColorChoice.DARK.id)
                            }
                        TextColorChoice.CUSTOM -> parseHexColor(hexText)?.let(pickInk)
                    }
                }
            }
        }
        if (mode == TextColorChoice.CUSTOM) {
            Spacer(modifier = Modifier.height(4.dp))
            ColorFieldRow(
                title = stringResource(R.string.settings_colors_text_custom),
                swatches = TextColorSwatches,
                hex = hexText,
                onHexChange = pickHex,
                onSwatch = pickHex,
            )
        }
        val ink = textColorInk(stored)
        val weak = ink != null && contrastRatio(ink, background) < MIN_TEXT_COLOR_WARN_CONTRAST
        val tooLow = parseHexColor(hexText)?.let { contrastRatio(it, background) }?.let {
            mode == TextColorChoice.CUSTOM && it < MIN_TEXT_COLOR_SAVE_CONTRAST
        } ?: false
        if (weak || tooLow || refused) {
            Text(
                text = stringResource(R.string.settings_colors_text_low_contrast),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(top = 6.dp),
            )
        }
    }
}

private fun textColorChoiceLabelRes(choice: TextColorChoice): Int = when (choice) {
    TextColorChoice.AUTO -> R.string.text_color_auto
    TextColorChoice.LIGHT -> R.string.text_color_light
    TextColorChoice.DARK -> R.string.text_color_dark
    TextColorChoice.CUSTOM -> R.string.text_color_custom
}

/** Scheme name with its polarity, e.g. "Graphite · night". */
@Composable
private fun schemeLabel(preset: ColorSchemePreset, dark: Boolean): String =
    "${stringResource(preset.labelRes)} · ${polarityLabel(dark)}"

@Composable
private fun polarityLabel(dark: Boolean): String = stringResource(
    if (dark) R.string.settings_colors_polarity_night else R.string.settings_colors_polarity_day,
)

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

/** One of the three theme modes: follow the system, day or night. */
@Composable
private fun ThemeModeSegment(mode: ThemeMode, onSelect: (ThemeMode) -> Unit) {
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
            label = stringResource(R.string.settings_colors_theme_system),
            selected = mode == ThemeMode.SYSTEM,
            modifier = Modifier.weight(1f),
        ) { onSelect(ThemeMode.SYSTEM) }
        SegmentButton(
            label = stringResource(R.string.settings_colors_day),
            selected = mode == ThemeMode.LIGHT,
            modifier = Modifier.weight(1f),
        ) { onSelect(ThemeMode.LIGHT) }
        SegmentButton(
            label = stringResource(R.string.settings_colors_night),
            selected = mode == ThemeMode.DARK,
            modifier = Modifier.weight(1f),
        ) { onSelect(ThemeMode.DARK) }
    }
}

/** Which polarity the scheme list edits: the day scheme or the night one. */
@Composable
private fun PolaritySegment(dark: Boolean, onSelect: (Boolean) -> Unit) {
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
            selected = !dark,
            modifier = Modifier.weight(1f),
        ) { onSelect(false) }
        SegmentButton(
            label = stringResource(R.string.settings_colors_night),
            selected = dark,
            modifier = Modifier.weight(1f),
        ) { onSelect(true) }
    }
}

@Composable
private fun SegmentButton(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) MaterialTheme.colorScheme.primary else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (selected) {
                MaterialTheme.colorScheme.onPrimary
            } else {
                MaterialTheme.colorScheme.onSurface
            },
        )
    }
}

/**
 * Colour tweaks of the scheme picked for the shown polarity. Collapsed by default; the header
 * names the scheme with its polarity and carries the only "reset the whole scheme" button.
 */
@Composable
private fun SchemeTuning(
    preset: ColorSchemePreset,
    dark: Boolean,
    custom: CustomColorScheme,
    overrides: PaletteOverrides,
    onPaletteOverride: (String, Boolean, OverrideSlot, String?) -> Unit,
    onClearPaletteOverrides: (String, Boolean) -> Unit,
    onCustomColorsChange: (String, String) -> Unit,
) {
    val override = overrides.forPreset(preset.id, dark)
    val basePalette = remember(preset, custom, dark) { paletteFor(preset, custom, dark) }
    val modified = overrides.isModified(preset.id, dark)
    val customScheme = preset == ColorSchemePreset.CUSTOM
    var expanded by remember(preset.id, dark) { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 8.dp)
            .clip(RoundedCornerShape(14.dp))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .clickable { expanded = !expanded }
                .padding(horizontal = 14.dp, vertical = 12.dp),
        ) {
            Text(
                text = schemeLabel(preset, dark),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = if (modified) {
                    stringResource(R.string.settings_colors_scheme_modified_polarity, polarityLabel(dark))
                } else {
                    stringResource(R.string.settings_colors_overrides_title)
                },
                style = MaterialTheme.typography.bodySmall,
                color = if (modified) {
                    SheetAccent
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
        }
        if (modified) {
            Text(
                text = stringResource(
                    R.string.settings_colors_override_reset_scheme,
                    polarityLabel(dark),
                ),
                style = MaterialTheme.typography.labelLarge,
                color = SheetAccent,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onClearPaletteOverrides(preset.id, dark) }
                    .padding(horizontal = 10.dp, vertical = 10.dp),
            )
        }
        Text(
            text = if (expanded) "▾" else "▸",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .clickable { expanded = !expanded }
                .padding(horizontal = 12.dp, vertical = 12.dp),
        )
    }

    if (!expanded) return

    Text(
        text = stringResource(R.string.settings_colors_overrides_desc),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
    )
    if (customScheme) {
        Text(
            text = stringResource(R.string.settings_colors_custom_title),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
        )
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
    OverrideColorRow(
        title = stringResource(R.string.settings_colors_override_card),
        base = basePalette.cardContainer,
        current = override.cardContainer,
        swatches = CustomSwatches,
        onPick = { onPaletteOverride(preset.id, dark, OverrideSlot.CARD, it) },
    )
    if (!customScheme) {
        OverrideColorRow(
            title = stringResource(R.string.settings_colors_override_background),
            base = basePalette.background,
            current = override.background,
            swatches = CustomSwatches,
            onPick = { onPaletteOverride(preset.id, dark, OverrideSlot.BACKGROUND, it) },
        )
    }
    OverrideColorRow(
        title = stringResource(R.string.settings_colors_override_surface),
        base = basePalette.surface,
        current = override.surface,
        swatches = CustomSwatches,
        onPick = { onPaletteOverride(preset.id, dark, OverrideSlot.SURFACE, it) },
    )
    if (!customScheme) {
        OverrideColorRow(
            title = stringResource(R.string.settings_colors_override_accent),
            base = basePalette.primary,
            current = override.accent,
            swatches = AccentSwatches,
            onPick = { onPaletteOverride(preset.id, dark, OverrideSlot.ACCENT, it) },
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
                .clickable { expanded = !expanded }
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
            if (current != null) {
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "✕",
                    style = MaterialTheme.typography.bodySmall,
                    color = SheetAccent,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onPick(null) }
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                )
                Text(
                    text = current?.toHex() ?: stringResource(R.string.settings_colors_override_default),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (expanded) {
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
            text = "✕",
            style = MaterialTheme.typography.bodyMedium,
            color = SheetAccent,
            modifier = Modifier
                .padding(horizontal = 4.dp)
                .clip(RoundedCornerShape(8.dp))
                .clickable { onPick(null) }
                .padding(horizontal = 10.dp, vertical = 6.dp),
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
            if (subtitle.isNotEmpty()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (modified) {
            Text(
                text = stringResource(R.string.settings_colors_scheme_modified),
                style = MaterialTheme.typography.labelSmall,
                color = SheetAccent,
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

/**
 * The owner's own background and accent: swatches for a quick pick plus a free HEX field.
 * Every valid pick is written straight away, so there is no Apply button.
 */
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
    val applyBackground: (String) -> Unit = { value ->
        backgroundText = value
        val picked = parseHexColor(value)
        if (picked != null && accent != null) onApply(picked.toHex(), accent.toHex())
    }
    val applyAccent: (String) -> Unit = { value ->
        accentText = value
        val picked = parseHexColor(value)
        if (picked != null && background != null) onApply(background.toHex(), picked.toHex())
    }
    ColorFieldRow(
        title = stringResource(R.string.settings_colors_custom_background),
        swatches = CustomSwatches,
        hex = backgroundText,
        onHexChange = applyBackground,
        onSwatch = applyBackground,
    )
    ColorFieldRow(
        title = stringResource(R.string.settings_colors_custom_accent),
        swatches = AccentSwatches,
        hex = accentText,
        onHexChange = applyAccent,
        onSwatch = applyAccent,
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
}

@Composable
internal fun ColorFieldRow(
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

/** Solid desktop colour: swatches plus a free HEX field, both written straight away. */
@Composable
private fun DesktopColorPicker(initial: String, onApply: (String) -> Unit) {
    var text by remember(initial) { mutableStateOf(initial) }
    val pick: (String) -> Unit = { value ->
        text = value
        parseHexColor(value)?.let { onApply(it.toHex()) }
    }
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
                    pick(value)
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CustomSwatches.drop(6).forEach { value ->
                SwatchDot(hex = value, selected = value.equals(text.trim(), ignoreCase = true)) {
                    pick(value)
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(
            value = text,
            onValueChange = pick,
            singleLine = true,
            isError = parseHexColor(text) == null,
            modifier = Modifier.fillMaxWidth(),
            textStyle = MaterialTheme.typography.bodyMedium,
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

/** The one explicit action of the screen: put every colour and the desktop back to defaults. */
@Composable
private fun ResetAllColorsRow(onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 12.dp)
            .clip(RoundedCornerShape(14.dp))
            .border(
                1.dp,
                MaterialTheme.colorScheme.error.copy(alpha = 0.55f),
                RoundedCornerShape(14.dp),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "⟲",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.error,
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.settings_colors_reset_all_title),
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.error,
            )
            Text(
                text = stringResource(R.string.settings_colors_reset_all_desc),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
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
