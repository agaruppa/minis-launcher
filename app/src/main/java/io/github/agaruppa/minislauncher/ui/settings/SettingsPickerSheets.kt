package io.github.agaruppa.minislauncher.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.agaruppa.minislauncher.R
import io.github.agaruppa.minislauncher.data.model.AppInfo
import io.github.agaruppa.minislauncher.ui.components.ClockTimeText
import io.github.agaruppa.minislauncher.ui.components.LocalIconPackKey
import io.github.agaruppa.minislauncher.ui.components.NiagaraBottomSheet
import io.github.agaruppa.minislauncher.ui.theme.LocalAppFontPreset
import io.github.agaruppa.minislauncher.ui.theme.SheetInk
import io.github.agaruppa.minislauncher.ui.theme.toHex
import io.github.agaruppa.minislauncher.util.AppLocale
import io.github.agaruppa.minislauncher.util.BUILTIN_OUTLINE_ICON_PACK
import io.github.agaruppa.minislauncher.util.BottomBarMode
import io.github.agaruppa.minislauncher.util.AppFontPreset
import io.github.agaruppa.minislauncher.util.ClockFontPreset
import io.github.agaruppa.minislauncher.util.ClockFontSpec
import io.github.agaruppa.minislauncher.util.ClockFormat
import io.github.agaruppa.minislauncher.util.ClockStyle
import io.github.agaruppa.minislauncher.util.FavoritesDisplayMode
import io.github.agaruppa.minislauncher.util.FolderIconStyle
import io.github.agaruppa.minislauncher.util.VibrationStrength
import io.github.agaruppa.minislauncher.util.HomeSwipeUpAction
import io.github.agaruppa.minislauncher.util.IconPackInfo
import io.github.agaruppa.minislauncher.util.QuickChipsPosition
import io.github.agaruppa.minislauncher.util.WebSearchEngine
import io.github.agaruppa.minislauncher.util.customFontFile
import io.github.agaruppa.minislauncher.util.effectiveClockFontPresetId
import io.github.agaruppa.minislauncher.util.resolveAppFontFamily
import io.github.agaruppa.minislauncher.util.resolveClockFontSpec

@Composable
internal fun HiddenAppsSheet(
    iconPackPackage: String?,
    hiddenApps: List<AppInfo>,
    onShowApp: (AppInfo) -> Unit,
    onDismiss: () -> Unit,
) {
    NiagaraBottomSheet(onDismiss = onDismiss) {
        CompositionLocalProvider(LocalIconPackKey provides iconPackPackage) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 6.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                Text(
                    text = stringResource(R.string.settings_hidden_apps),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = SheetInk,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.settings_hidden_apps_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = SheetInk.copy(alpha = 0.62f),
                )
                Spacer(modifier = Modifier.height(10.dp))
                if (hiddenApps.isEmpty()) {
                    Text(
                        text = stringResource(R.string.settings_hidden_apps_none),
                        style = MaterialTheme.typography.bodyLarge,
                        color = SheetInk.copy(alpha = 0.62f),
                        modifier = Modifier.padding(vertical = 12.dp, horizontal = 4.dp),
                    )
                }
                hiddenApps.forEach { app ->
                    HiddenAppRow(
                        app = app,
                        onShow = { onShowApp(app) },
                    )
                }
            }
        }
    }
}

@Composable
internal fun IconPackPickerSheet(
    selectedPackage: String?,
    installedIconPacks: List<IconPackInfo>,
    onSelect: (String?) -> Unit,
    onDismiss: () -> Unit,
) {
    NiagaraBottomSheet(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 6.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            Text(
                text = stringResource(R.string.settings_icon_pack),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = SheetInk,
            )
            Spacer(modifier = Modifier.height(10.dp))
            PickerOptionRow(
                title = stringResource(R.string.icon_pack_system_default),
                selected = selectedPackage == null,
                onClick = { onSelect(null) },
            )
            PickerOptionRow(
                title = stringResource(R.string.icon_pack_builtin_outline),
                subtitle = stringResource(R.string.icon_pack_builtin_outline_desc),
                selected = selectedPackage == BUILTIN_OUTLINE_ICON_PACK,
                onClick = { onSelect(BUILTIN_OUTLINE_ICON_PACK) },
            )
            if (installedIconPacks.isEmpty()) {
                Text(
                    text = stringResource(R.string.icon_pack_external_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = SheetInk.copy(alpha = 0.62f),
                    modifier = Modifier.padding(vertical = 10.dp),
                )
            } else {
                installedIconPacks.forEach { pack ->
                    PickerOptionRow(
                        title = pack.label,
                        selected = selectedPackage == pack.packageName,
                        onClick = { onSelect(pack.packageName) },
                    )
                }
            }
        }
    }
}

@Composable
internal fun ClockSettingsSheet(
    selectedStyle: ClockStyle,
    selectedFormat: ClockFormat,
    selectedPresetId: String,
    currentClockFontSpec: ClockFontSpec,
    customFontName: String?,
    onSelectStyle: (ClockStyle) -> Unit,
    onSelectFormat: (ClockFormat) -> Unit,
    onSelectPreset: (ClockFontPreset) -> Unit,
    onSelectCustom: () -> Unit,
    onImportFont: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val appFontPresetId = LocalAppFontPreset.current
    val inheritLabel = stringResource(R.string.clock_font_inherit)
    val hasImportedCustom = remember(customFontName) {
        customFontFile(context).isFile
    }
    NiagaraBottomSheet(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 6.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            Text(
                text = stringResource(R.string.settings_clock_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = SheetInk,
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                ClockTimeText(
                    hours = if (selectedFormat.is24Hour(context)) "13" else "1",
                    minutes = "45",
                    fontSpec = currentClockFontSpec,
                    style = selectedStyle,
                    scale = 0.72f,
                    clockFontPreset = selectedPresetId,
                    clockFontCustomName = customFontName,
                )
            }

            HorizontalDivider(
                color = SheetInk.copy(alpha = 0.10f),
                modifier = Modifier.padding(vertical = 8.dp),
            )
            SheetSectionHeader(stringResource(R.string.settings_clock_style))
            ClockStyle.entries.forEach { style ->
                PickerOptionRow(
                    title = stringResource(style.labelRes),
                    subtitle = stringResource(style.subtitleRes),
                    selected = selectedStyle == style,
                    trailingContent = {
                        ClockTimeText(
                            hours = "12",
                            minutes = "39",
                            fontSpec = currentClockFontSpec,
                            style = style,
                            scale = 0.36f,
                            clockFontPreset = selectedPresetId,
                            clockFontCustomName = customFontName,
                        )
                    },
                    onClick = { onSelectStyle(style) },
                )
            }

            HorizontalDivider(
                color = SheetInk.copy(alpha = 0.10f),
                modifier = Modifier.padding(vertical = 8.dp),
            )
            SheetSectionHeader(stringResource(R.string.settings_clock_font))
            ClockFontPreset.entries
                .filterNot { it == ClockFontPreset.CUSTOM }
                .forEach { preset ->
                    val effectiveId = effectiveClockFontPresetId(preset.id, appFontPresetId)
                    val previewSpec = remember(preset, effectiveId) {
                        resolveClockFontSpec(context, effectiveId)
                    }
                    PickerOptionRow(
                        title = if (preset == ClockFontPreset.INHERIT) inheritLabel else preset.label,
                        selected = selectedPresetId == preset.id,
                        trailingContent = {
                            ClockTimeText(
                                hours = "12",
                                minutes = "39",
                                fontSpec = previewSpec,
                                style = selectedStyle,
                                scale = 0.36f,
                                clockFontPreset = preset.id,
                            )
                        },
                        onClick = { onSelectPreset(preset) },
                    )
                }
            if (hasImportedCustom) {
                val customPreviewSpec = remember(customFontName) {
                    resolveClockFontSpec(context, ClockFontPreset.CUSTOM.id)
                }
                PickerOptionRow(
                    title = stringResource(
                        R.string.clock_font_custom_named,
                        customFontName ?: "font.ttf",
                    ),
                    selected = selectedPresetId == ClockFontPreset.CUSTOM.id,
                    trailingContent = {
                        ClockTimeText(
                            hours = "12",
                            minutes = "39",
                            fontSpec = customPreviewSpec,
                            style = selectedStyle,
                            scale = 0.36f,
                            clockFontPreset = ClockFontPreset.CUSTOM.id,
                            clockFontCustomName = customFontName,
                        )
                    },
                    onClick = onSelectCustom,
                )
            }
            Text(
                text = stringResource(R.string.clock_font_import),
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = SheetInk,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onImportFont)
                    .padding(vertical = 12.dp, horizontal = 4.dp),
            )

            HorizontalDivider(
                color = SheetInk.copy(alpha = 0.10f),
                modifier = Modifier.padding(vertical = 8.dp),
            )
            SheetSectionHeader(stringResource(R.string.settings_clock_format))
            ClockFormat.entries.forEach { format ->
                val example = if (format.is24Hour(context)) "13:45" else "1:45"
                PickerOptionRow(
                    title = stringResource(format.labelRes),
                    subtitle = if (format == ClockFormat.SYSTEM) {
                        stringResource(R.string.clock_format_system_desc, example)
                    } else {
                        example
                    },
                    selected = selectedFormat == format,
                    onClick = { onSelectFormat(format) },
                )
            }
        }
    }
}

@Composable
internal fun InlineNotificationsSheet(
    favorites: Boolean,
    folders: Boolean,
    appList: Boolean,
    onFavoritesChange: (Boolean) -> Unit,
    onFoldersChange: (Boolean) -> Unit,
    onAppListChange: (Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    NiagaraBottomSheet(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 6.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            Text(
                text = stringResource(R.string.settings_inline_notif_where),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = SheetInk,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.settings_inline_notif_where_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = SheetInk.copy(alpha = 0.62f),
            )
            Spacer(modifier = Modifier.height(10.dp))
            SheetToggleRow(
                title = stringResource(R.string.settings_inline_notif_favorites),
                subtitle = stringResource(R.string.settings_inline_notif_favorites_desc),
                checked = favorites,
                onCheckedChange = onFavoritesChange,
            )
            SheetToggleRow(
                title = stringResource(R.string.settings_inline_notif_folders),
                subtitle = stringResource(R.string.settings_inline_notif_folders_desc),
                checked = folders,
                onCheckedChange = onFoldersChange,
            )
            SheetToggleRow(
                title = stringResource(R.string.settings_inline_notif_app_list),
                subtitle = stringResource(R.string.settings_inline_notif_app_list_desc),
                checked = appList,
                onCheckedChange = onAppListChange,
            )
        }
    }
}

@Composable
internal fun BottomBarPickerSheet(
    selectedMode: BottomBarMode,
    onSelect: (BottomBarMode) -> Unit,
    onDismiss: () -> Unit,
) {
    NiagaraBottomSheet(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 6.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            Text(
                text = stringResource(R.string.settings_bottom_bar),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = SheetInk,
            )
            Spacer(modifier = Modifier.height(10.dp))
            PickerOptionRow(
                title = stringResource(R.string.bottom_bar_off),
                selected = selectedMode == BottomBarMode.NONE,
                onClick = { onSelect(BottomBarMode.NONE) },
            )
            PickerOptionRow(
                title = stringResource(R.string.bottom_bar_search),
                subtitle = stringResource(R.string.bottom_bar_search_desc),
                selected = selectedMode == BottomBarMode.SEARCH,
                onClick = { onSelect(BottomBarMode.SEARCH) },
            )
            PickerOptionRow(
                title = stringResource(R.string.bottom_bar_gemini),
                subtitle = stringResource(R.string.bottom_bar_gemini_desc),
                selected = selectedMode == BottomBarMode.GEMINI,
                onClick = { onSelect(BottomBarMode.GEMINI) },
            )
        }
    }
}

@Composable
internal fun SwipeUpActionPickerSheet(
    selectedAction: HomeSwipeUpAction,
    onSelect: (HomeSwipeUpAction) -> Unit,
    onDismiss: () -> Unit,
) {
    NiagaraBottomSheet(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 6.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            Text(
                text = stringResource(R.string.settings_swipe_up),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = SheetInk,
            )
            Spacer(modifier = Modifier.height(10.dp))
            PickerOptionRow(
                title = stringResource(R.string.swipe_up_action_recents),
                subtitle = stringResource(R.string.swipe_up_action_recents_desc),
                selected = selectedAction == HomeSwipeUpAction.Default ||
                    selectedAction == HomeSwipeUpAction.Recents,
                onClick = { onSelect(HomeSwipeUpAction.Recents) },
            )
            PickerOptionRow(
                title = stringResource(R.string.swipe_up_action_search),
                subtitle = stringResource(R.string.swipe_up_action_search_desc),
                selected = selectedAction == HomeSwipeUpAction.Search,
                onClick = { onSelect(HomeSwipeUpAction.Search) },
            )
            PickerOptionRow(
                title = stringResource(R.string.settings_off),
                selected = selectedAction == HomeSwipeUpAction.None,
                onClick = { onSelect(HomeSwipeUpAction.None) },
            )
        }
    }
}

@Composable
internal fun FavoritesDisplayModePickerSheet(
    selectedMode: FavoritesDisplayMode,
    onSelect: (FavoritesDisplayMode) -> Unit,
    onDismiss: () -> Unit,
) {
    NiagaraBottomSheet(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 6.dp),
        ) {
            Text(
                text = stringResource(R.string.settings_favorites_display_mode),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = SheetInk,
            )
            Spacer(modifier = Modifier.height(10.dp))
            FavoritesDisplayMode.entries.forEach { mode ->
                PickerOptionRow(
                    title = favoritesDisplayModeLabel(mode),
                    subtitle = favoritesDisplayModeDesc(mode),
                    selected = selectedMode == mode,
                    onClick = { onSelect(mode) },
                )
            }
        }
    }
}

@Composable
internal fun FolderIconStylePickerSheet(
    selectedStyle: FolderIconStyle,
    onSelect: (FolderIconStyle) -> Unit,
    onDismiss: () -> Unit,
) {
    NiagaraBottomSheet(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 6.dp),
        ) {
            Text(
                text = stringResource(R.string.settings_folder_icon_style),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = SheetInk,
            )
            Text(
                text = stringResource(R.string.settings_folder_icon_style_desc),
                style = MaterialTheme.typography.bodySmall,
                color = SheetInk.copy(alpha = 0.7f),
                modifier = Modifier.padding(top = 4.dp),
            )
            Spacer(modifier = Modifier.height(10.dp))
            FolderIconStyle.entries.forEach { style ->
                PickerOptionRow(
                    title = folderIconStyleLabel(style),
                    subtitle = folderIconStyleDesc(style),
                    selected = selectedStyle == style,
                    onClick = { onSelect(style) },
                )
            }
        }
    }
}

@Composable
internal fun VibrationStrengthPickerSheet(
    selectedStrength: VibrationStrength,
    onSelect: (VibrationStrength) -> Unit,
    onDismiss: () -> Unit,
) {
    NiagaraBottomSheet(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 6.dp),
        ) {
            Text(
                text = stringResource(R.string.settings_haptics_strength),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = SheetInk,
            )
            Text(
                text = stringResource(R.string.settings_haptics_strength_desc),
                style = MaterialTheme.typography.bodySmall,
                color = SheetInk.copy(alpha = 0.7f),
                modifier = Modifier.padding(top = 4.dp),
            )
            Spacer(modifier = Modifier.height(10.dp))
            VibrationStrength.entries.forEach { strength ->
                PickerOptionRow(
                    title = vibrationStrengthLabel(strength),
                    subtitle = vibrationStrengthDesc(strength),
                    selected = selectedStrength == strength,
                    onClick = { onSelect(strength) },
                )
            }
        }
    }
}

@Composable
internal fun QuickChipsPositionPickerSheet(
    selectedPosition: QuickChipsPosition,
    onSelect: (QuickChipsPosition) -> Unit,
    onDismiss: () -> Unit,
) {
    NiagaraBottomSheet(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 6.dp),
        ) {
            Text(
                text = stringResource(R.string.settings_quick_chips_position),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = SheetInk,
            )
            Text(
                text = stringResource(R.string.settings_quick_chips_position_desc),
                style = MaterialTheme.typography.bodySmall,
                color = SheetInk.copy(alpha = 0.7f),
                modifier = Modifier.padding(top = 4.dp),
            )
            Spacer(modifier = Modifier.height(10.dp))
            QuickChipsPosition.entries.forEach { position ->
                PickerOptionRow(
                    title = quickChipsPositionLabel(position),
                    subtitle = quickChipsPositionDesc(position),
                    selected = selectedPosition == position,
                    onClick = { onSelect(position) },
                )
            }
        }
    }
}

@Composable
internal fun SearchEnginePickerSheet(
    selectedEngine: WebSearchEngine,
    onSelect: (WebSearchEngine) -> Unit,
    onDismiss: () -> Unit,
) {
    NiagaraBottomSheet(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 6.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            Text(
                text = stringResource(R.string.settings_web_search_engine),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = SheetInk,
            )
            Spacer(modifier = Modifier.height(10.dp))
            WebSearchEngine.entries.forEach { engine ->
                PickerOptionRow(
                    title = engine.label,
                    selected = selectedEngine == engine,
                    onClick = { onSelect(engine) },
                )
            }
        }
    }
}

@Composable
internal fun LanguagePickerSheet(
    selectedTag: String,
    systemLabel: String,
    languageTags: List<String>,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    NiagaraBottomSheet(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 6.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            Text(
                text = stringResource(R.string.settings_language),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = SheetInk,
            )
            Spacer(modifier = Modifier.height(10.dp))
            PickerOptionRow(
                title = systemLabel,
                subtitle = stringResource(R.string.settings_language_system_desc),
                selected = selectedTag == AppLocale.SYSTEM,
                onClick = { onSelect(AppLocale.SYSTEM) },
            )
            languageTags.forEach { tag ->
                PickerOptionRow(
                    title = AppLocale.languageName(tag),
                    selected = selectedTag == tag,
                    onClick = { onSelect(tag) },
                )
            }
        }
    }
}

/**
 * Launcher-wide font picker (Settings → Appearance → Font). Lists the bundled OFL families
 * (Inter first, the default), the platform "System" entry and the imported custom .ttf/.otf file
 * the clock already uses. Every name is drawn in its own font so the row is the preview.
 */
@Composable
internal fun AppFontPickerSheet(
    selectedPresetId: String,
    customFontName: String?,
    onSelectPreset: (AppFontPreset) -> Unit,
    onSelectCustom: () -> Unit,
    onImportFont: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val systemLabel = stringResource(R.string.app_font_system)
    val hasImportedCustom = remember(customFontName) {
        customFontFile(context).isFile
    }
    NiagaraBottomSheet(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 6.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            Text(
                text = stringResource(R.string.settings_app_font),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = SheetInk,
            )
            Text(
                text = stringResource(R.string.settings_app_font_desc),
                style = MaterialTheme.typography.bodySmall,
                color = SheetInk.copy(alpha = 0.62f),
                modifier = Modifier.padding(top = 4.dp, bottom = 8.dp),
            )
            HorizontalDivider(
                color = SheetInk.copy(alpha = 0.10f),
                modifier = Modifier.padding(vertical = 8.dp),
            )
            AppFontPreset.entries
                .filterNot { it == AppFontPreset.CUSTOM }
                .forEach { preset ->
                    val previewFamily = remember(preset) {
                        resolveAppFontFamily(context, preset.id)
                    }
                    PickerOptionRow(
                        title = if (preset == AppFontPreset.SYSTEM) systemLabel else preset.label,
                        selected = selectedPresetId == preset.id,
                        titleFontFamily = previewFamily,
                        trailingContent = {
                            Text(
                                text = "Aa",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = previewFamily,
                                ),
                                color = SheetInk,
                            )
                        },
                        onClick = { onSelectPreset(preset) },
                    )
                }
            if (hasImportedCustom) {
                val customFamily = remember(customFontName) {
                    resolveAppFontFamily(context, AppFontPreset.CUSTOM.id)
                }
                PickerOptionRow(
                    title = stringResource(
                        R.string.clock_font_custom_named,
                        customFontName ?: "font.ttf",
                    ),
                    selected = selectedPresetId == AppFontPreset.CUSTOM.id,
                    titleFontFamily = customFamily,
                    trailingContent = {
                        Text(
                            text = "Aa",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = customFamily,
                            ),
                            color = SheetInk,
                        )
                    },
                    onClick = onSelectCustom,
                )
            }
            Text(
                text = stringResource(R.string.clock_font_import),
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = SheetInk,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onImportFont)
                    .padding(vertical = 12.dp, horizontal = 4.dp),
            )
        }
    }
}

@Composable
internal fun HomeTextColorSheet(
    stored: String,
    onPick: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val mode = io.github.agaruppa.minislauncher.ui.theme.TextColorChoice.modeOf(stored)
    val storedHex = io.github.agaruppa.minislauncher.ui.theme.textColorInk(stored)?.toHex()
    var hexText by remember(stored) {
        mutableStateOf(storedHex ?: TextColorSwatches.first())
    }
    NiagaraBottomSheet(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 6.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            Text(
                text = stringResource(R.string.settings_home_text_color),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = SheetInk,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.settings_home_text_color_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = SheetInk.copy(alpha = 0.62f),
            )
            Spacer(modifier = Modifier.height(10.dp))
            PickerOptionRow(
                title = stringResource(R.string.settings_home_text_color_auto),
                selected = mode == io.github.agaruppa.minislauncher.ui.theme.TextColorChoice.AUTO,
                onClick = {
                    onPick(io.github.agaruppa.minislauncher.ui.theme.TextColorChoice.AUTO.id)
                    onDismiss()
                },
            )
            PickerOptionRow(
                title = stringResource(R.string.text_color_light),
                selected = mode == io.github.agaruppa.minislauncher.ui.theme.TextColorChoice.LIGHT,
                onClick = {
                    onPick(io.github.agaruppa.minislauncher.ui.theme.TextColorChoice.LIGHT.id)
                    onDismiss()
                },
            )
            PickerOptionRow(
                title = stringResource(R.string.text_color_dark),
                selected = mode == io.github.agaruppa.minislauncher.ui.theme.TextColorChoice.DARK,
                onClick = {
                    onPick(io.github.agaruppa.minislauncher.ui.theme.TextColorChoice.DARK.id)
                    onDismiss()
                },
            )
            PickerOptionRow(
                title = stringResource(R.string.text_color_custom),
                selected = mode == io.github.agaruppa.minislauncher.ui.theme.TextColorChoice.CUSTOM,
                onClick = {
                    val parsed = io.github.agaruppa.minislauncher.ui.theme.parseHexColor(hexText)
                        ?: io.github.agaruppa.minislauncher.ui.theme.parseHexColor(TextColorSwatches.first())
                    if (parsed != null) {
                        onPick(parsed.toHex())
                    }
                },
            )
            if (mode == io.github.agaruppa.minislauncher.ui.theme.TextColorChoice.CUSTOM) {
                Spacer(modifier = Modifier.height(6.dp))
                ColorFieldRow(
                    title = stringResource(R.string.settings_colors_text_custom),
                    swatches = TextColorSwatches,
                    hex = hexText,
                    onHexChange = { value ->
                        hexText = value
                        io.github.agaruppa.minislauncher.ui.theme.parseHexColor(value)?.let { ink ->
                            onPick(ink.toHex())
                        }
                    },
                    onSwatch = { value ->
                        hexText = value
                        io.github.agaruppa.minislauncher.ui.theme.parseHexColor(value)?.let { ink ->
                            onPick(ink.toHex())
                        }
                    },
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}
