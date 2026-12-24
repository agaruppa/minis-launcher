package io.github.agaruppa.minislauncher.ui.settings

import android.net.Uri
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
import io.github.agaruppa.minislauncher.ui.theme.isDarkPalette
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

/**
 * Settings → Colors: the colour scheme of the whole launcher, the owner's own colours and the
 * desktop background (system wallpaper, solid colour or a picture, with dim and blur).
 */
@Composable
internal fun ColorsSettingsContent(
    homePrefs: HomePrefs,
    themeMode: ThemeMode,
    onOpenThemeDialog: () -> Unit,
    onSelectScheme: (String) -> Unit,
    onCustomColorsChange: (background: String, accent: String) -> Unit,
    onWallpaperBackgroundChange: (String) -> Unit,
    onWallpaperColorChange: (String) -> Unit,
    onWallpaperImagePicked: (Uri) -> Unit,
    onWallpaperImageClear: () -> Unit,
    onWallpaperBlurChangeFinished: (Int) -> Unit,
    onWallpaperDimChangeFinished: (Int) -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val selectedPreset = ColorSchemePreset.fromId(homePrefs.colorScheme)
    val custom = remember(homePrefs.customColorScheme) {
        CustomColorScheme.parse(homePrefs.customColorScheme)
    }
    val backgroundMode = WallpaperBackground.fromId(homePrefs.wallpaperBackground)

    SectionHeader(title = stringResource(R.string.settings_colors_section_schemes))
    SettingsAction(
        title = stringResource(R.string.settings_theme),
        subtitle = themeModeLabel(themeMode),
        onClick = onOpenThemeDialog,
    )
    ColorSchemePreset.entries.forEach { preset ->
        val palette = remember(preset, custom, themeMode, systemDark) {
            paletteFor(
                preset = preset,
                custom = custom,
                darkTheme = isDarkPalette(themeMode, preset, systemDark),
            )
        }
        SchemeRow(
            title = stringResource(preset.labelRes),
            subtitle = stringResource(presetDescriptionRes(preset)),
            palette = palette,
            selected = preset == selectedPreset,
            onClick = { onSelectScheme(preset.id) },
        )
    }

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

/** One scheme in the list: live preview swatch, name, description and a tick when picked. */
@Composable
private fun SchemeRow(
    title: String,
    subtitle: String,
    palette: AppPalette,
    selected: Boolean,
    onClick: () -> Unit,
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
