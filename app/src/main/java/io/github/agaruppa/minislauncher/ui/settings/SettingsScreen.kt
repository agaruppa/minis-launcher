package io.github.agaruppa.minislauncher.ui.settings

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.agaruppa.minislauncher.LocalWidgetActionController
import io.github.agaruppa.minislauncher.MainActivity
import io.github.agaruppa.minislauncher.R
import io.github.agaruppa.minislauncher.data.backup.BACKUP_FILE_NAME_PREFIX
import io.github.agaruppa.minislauncher.data.backup.BackupReadResult
import io.github.agaruppa.minislauncher.data.backup.LauncherBackup
import io.github.agaruppa.minislauncher.data.model.AppInfo
import io.github.agaruppa.minislauncher.data.model.QuickChip
import io.github.agaruppa.minislauncher.data.model.QuickChipAction
import io.github.agaruppa.minislauncher.util.QuickChipsPosition
import io.github.agaruppa.minislauncher.data.model.WidgetCarouselHeight
import io.github.agaruppa.minislauncher.data.widget.WidgetProviderItem
import io.github.agaruppa.minislauncher.service.MediaNotificationListener
import io.github.agaruppa.minislauncher.service.ScreenLockAccessibilityService
import io.github.agaruppa.minislauncher.ui.components.AccessibilityDisclosureDialog
import io.github.agaruppa.minislauncher.ui.components.LocalIconPackKey
import io.github.agaruppa.minislauncher.ui.components.NiagaraBottomSheet
import io.github.agaruppa.minislauncher.ui.home.EditFavoritesSheet
import io.github.agaruppa.minislauncher.ui.home.EditQuickChipsSheet
import io.github.agaruppa.minislauncher.ui.home.EditWidgetsSheet
import io.github.agaruppa.minislauncher.ui.theme.LocalAppFontPreset
import io.github.agaruppa.minislauncher.ui.theme.LocalHomeDarkText
import io.github.agaruppa.minislauncher.ui.theme.LocalSheetColors
import io.github.agaruppa.minislauncher.ui.theme.ColorSchemePreset
import io.github.agaruppa.minislauncher.ui.theme.CustomColorScheme
import io.github.agaruppa.minislauncher.ui.theme.DEFAULT_DESKTOP_COLOR_HEX
import io.github.agaruppa.minislauncher.ui.theme.TextColorChoice
import io.github.agaruppa.minislauncher.util.WallpaperBackground
import io.github.agaruppa.minislauncher.util.WallpaperImageStore
import io.github.agaruppa.minislauncher.util.AppLocale
import io.github.agaruppa.minislauncher.util.BUILTIN_OUTLINE_ICON_PACK
import io.github.agaruppa.minislauncher.util.BottomBarMode
import io.github.agaruppa.minislauncher.util.AppFontPreset
import io.github.agaruppa.minislauncher.util.ClockFontPreset
import io.github.agaruppa.minislauncher.util.ClockFormat
import io.github.agaruppa.minislauncher.util.ClockStyle
import io.github.agaruppa.minislauncher.util.HomeSwipeAction
import io.github.agaruppa.minislauncher.util.HomeSwipeUpAction
import io.github.agaruppa.minislauncher.util.HorizontalSwipeDirection
import io.github.agaruppa.minislauncher.util.IconPackInfo
import io.github.agaruppa.minislauncher.util.IconPackManager
import io.github.agaruppa.minislauncher.util.WebSearchEngine
import io.github.agaruppa.minislauncher.util.importCustomFont
import io.github.agaruppa.minislauncher.util.openAppInfo
import io.github.agaruppa.minislauncher.util.openDefaultLauncherSettings
import io.github.agaruppa.minislauncher.util.effectiveClockFontPresetId
import io.github.agaruppa.minislauncher.util.resolveClockFontSpec
import io.github.agaruppa.minislauncher.util.resolveHomeSwipeAction
import io.github.agaruppa.minislauncher.util.buttonUrlLabel
import io.github.agaruppa.minislauncher.util.normalizeButtonUrl
import io.github.agaruppa.minislauncher.util.MAX_BUTTON_URL_LABEL_LENGTH
import io.github.agaruppa.minislauncher.util.showToast
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val widgetController = LocalWidgetActionController.current
    val prefsRepository = viewModel.prefsRepository
    val widgetHostManager = viewModel.widgetHostManager
    val backupRepository = viewModel.backupRepository

    val homePrefs by viewModel.homePrefs.collectAsStateWithLifecycle()
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()
    val folders by viewModel.folders.collectAsStateWithLifecycle()
    val folderAppsByFolderId by viewModel.folderAppsByFolderId.collectAsStateWithLifecycle()
    val homeShortcuts by viewModel.homeShortcuts.collectAsStateWithLifecycle()
    val appList by viewModel.appList.collectAsStateWithLifecycle()
    val hiddenApps by viewModel.hiddenApps.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current

    var selectedCategory by rememberSaveable { mutableStateOf<SettingsCategory?>(null) }
    BackHandler(enabled = selectedCategory != null) {
        selectedCategory = null
    }

    var showEditFavorites by remember { mutableStateOf(false) }
    var showEditQuickChips by remember { mutableStateOf(false) }
    var showEditWidgets by remember { mutableStateOf(false) }
    var widgetProviders by remember { mutableStateOf<List<WidgetProviderItem>>(emptyList()) }
    var widgetPrivateProfileSerials by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var isLoadingWidgetProviders by remember { mutableStateOf(false) }
    var showHiddenApps by remember { mutableStateOf(false) }
    var showIconPackDialog by remember { mutableStateOf(false) }
    var showClockDialog by remember { mutableStateOf(false) }
    var showAppFontDialog by remember { mutableStateOf(false) }
    var showInlineNotificationsDialog by remember { mutableStateOf(false) }
    var showBottomBarDialog by remember { mutableStateOf(false) }
    var showSearchEngineDialog by remember { mutableStateOf(false) }
    var showFavoritesDisplayModeDialog by remember { mutableStateOf(false) }
    var showHomeTextColorDialog by remember { mutableStateOf(false) }
    var showFolderIconStyleDialog by remember { mutableStateOf(false) }
    var showVibrationStrengthDialog by remember { mutableStateOf(false) }
    var showQuickChipsPositionDialog by remember { mutableStateOf(false) }
    var showLanguageDialog by remember { mutableStateOf(false) }
    var showAccessibilityDisclosure by remember { mutableStateOf(false) }
    var editingSwipeDirection by remember { mutableStateOf<HorizontalSwipeDirection?>(null) }
    var showSwipeUpPicker by remember { mutableStateOf(false) }
    var showNiagaraTapPicker by remember { mutableStateOf(false) }
    var showNiagaraSwipePicker by remember { mutableStateOf(false) }
    var organizeSubtitle by remember { mutableStateOf<String?>(null) }
    val failedLabel = stringResource(R.string.settings_organize_folders_failed)
    val doneLabel = stringResource(R.string.settings_organize_folders_done)

    var isNotifAccessEnabled by remember {
        mutableStateOf(MediaNotificationListener.isEnabled(context))
    }
    var isCalendarGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var isContactsGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var pendingEnableContacts by remember { mutableStateOf(false) }
    val contactsPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        isContactsGranted = granted
        if (granted) {
            pendingEnableContacts = false
            scope.launch { prefsRepository.setSearchContacts(true) }
        } else {
            val activity = context as? Activity
            if (activity != null && !ActivityCompat.shouldShowRequestPermissionRationale(
                    activity,
                    Manifest.permission.READ_CONTACTS,
                )
            ) {
                pendingEnableContacts = true
                context.openAppInfo(context.packageName)
            }
        }
    }
    var isLocationGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
                PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    val locationPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        isLocationGranted = granted ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        if (isLocationGranted) {
            scope.launch { prefsRepository.setWeatherEnabled(true) }
        } else {
            val activity = context as? Activity
            if (activity != null && !ActivityCompat.shouldShowRequestPermissionRationale(
                    activity,
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                )
            ) {
                context.openAppInfo(context.packageName)
            }
        }
    }
    var isAccessibilityEnabled by remember {
        mutableStateOf(ScreenLockAccessibilityService.isEnabled(context))
    }
    val calendarPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        isCalendarGranted = granted
        if (!granted) {
            val activity = context as? Activity
            if (activity != null && !ActivityCompat.shouldShowRequestPermissionRationale(
                    activity,
                    Manifest.permission.READ_CALENDAR,
                )
            ) {
                context.openAppInfo(context.packageName)
            }
        }
    }

    val installedIconPacks by produceState<List<IconPackInfo>>(
        initialValue = emptyList(),
        showIconPackDialog,
        homePrefs.iconPackPackage,
    ) {
        value = withContext(Dispatchers.IO) {
            IconPackManager.queryInstalledIconPacks(context.packageManager)
        }
    }
    val systemDefaultLabel = stringResource(R.string.icon_pack_system_default)
    val builtInOutlineLabel = stringResource(R.string.icon_pack_builtin_outline)
    val selectedPackLabel = remember(
        homePrefs.iconPackPackage,
        installedIconPacks,
        systemDefaultLabel,
        builtInOutlineLabel,
    ) {
        when (val pkg = homePrefs.iconPackPackage) {
            null -> systemDefaultLabel
            BUILTIN_OUTLINE_ICON_PACK -> builtInOutlineLabel
            else -> installedIconPacks.firstOrNull { it.packageName == pkg }?.label ?: pkg
        }
    }
    val selectedClockStyle = remember(homePrefs.clockStyle) {
        ClockStyle.fromId(homePrefs.clockStyle)
    }
    val selectedClockFormat = remember(homePrefs.clockFormat) {
        ClockFormat.fromId(homePrefs.clockFormat)
    }
    val appFontPresetId = LocalAppFontPreset.current
    val currentClockFontSpec = remember(
        homePrefs.clockFontPreset,
        homePrefs.clockFontCustomName,
        appFontPresetId,
    ) {
        resolveClockFontSpec(
            context,
            effectiveClockFontPresetId(homePrefs.clockFontPreset, appFontPresetId),
        )
    }
    val customClockFontLabel = stringResource(R.string.clock_font_custom)
    val clockFontInheritLabel = stringResource(R.string.clock_font_inherit)
    val selectedClockFontLabel = remember(
        homePrefs.clockFontPreset,
        homePrefs.clockFontCustomName,
        customClockFontLabel,
        clockFontInheritLabel,
    ) {
        val preset = ClockFontPreset.fromId(homePrefs.clockFontPreset)
        when (preset) {
            ClockFontPreset.CUSTOM -> homePrefs.clockFontCustomName ?: customClockFontLabel
            ClockFontPreset.INHERIT -> clockFontInheritLabel
            else -> preset.label
        }
    }
    val appFontSystemLabel = stringResource(R.string.app_font_system)
    val customAppFontLabel = stringResource(R.string.clock_font_custom)
    val selectedAppFontLabel = remember(
        homePrefs.appFontPreset,
        homePrefs.appFontCustomName,
        appFontSystemLabel,
        customAppFontLabel,
    ) {
        val appFont = AppFontPreset.fromId(homePrefs.appFontPreset)
        when (appFont) {
            AppFontPreset.SYSTEM -> appFontSystemLabel
            AppFontPreset.CUSTOM -> homePrefs.appFontCustomName ?: customAppFontLabel
            else -> appFont.label
        }
    }
    val selectedBottomBarMode = remember(homePrefs.bottomBarMode) {
        BottomBarMode.fromId(homePrefs.bottomBarMode)
    }
    val selectedWebSearchEngine = remember(homePrefs.webSearchEngine) {
        WebSearchEngine.fromId(homePrefs.webSearchEngine)
    }
    val appLanguageTag = remember { AppLocale.selectedTag(context) }
    val languageSystemLabel = stringResource(R.string.settings_language_system)
    val languageTags = remember(context) { AppLocale.availableTags(context) }
    val selectedLanguageLabel = if (appLanguageTag == AppLocale.SYSTEM) {
        languageSystemLabel
    } else {
        AppLocale.languageName(appLanguageTag)
    }
    val applyLanguage: (String) -> Unit = { tag ->
        showLanguageDialog = false
        if (tag != appLanguageTag) {
            AppLocale.select(context, tag)
            // `Activity.recreate()` fails on MIUI: `handleRelaunchActivityLocally`
            // throws a ClassCastException in onResume, the window is left without
            // focus and the system retries the relaunch until it reports an ANR.
            // An explicit start applies the language without that code path.
            (context as? Activity)?.let { activity ->
                activity.startActivity(
                    Intent(activity, MainActivity::class.java).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                        putExtra(MainActivity.EXTRA_OPEN_SETTINGS, true)
                    },
                )
            }
        }
    }
    val resolvedSwipeRight = remember(homePrefs.swipeRightAction, homePrefs.leftHandMode) {
        resolveHomeSwipeAction(
            direction = HorizontalSwipeDirection.RIGHT,
            configured = HomeSwipeAction.fromStorageValue(homePrefs.swipeRightAction),
            leftHandMode = homePrefs.leftHandMode,
        )
    }
    val resolvedSwipeLeft = remember(homePrefs.swipeLeftAction, homePrefs.leftHandMode) {
        resolveHomeSwipeAction(
            direction = HorizontalSwipeDirection.LEFT,
            configured = HomeSwipeAction.fromStorageValue(homePrefs.swipeLeftAction),
            leftHandMode = homePrefs.leftHandMode,
        )
    }
    val swipeOffLabel = stringResource(R.string.settings_off)
    val swipeAllAppsLabel = stringResource(R.string.swipe_action_all_apps)
    val resolvedSwipeUp = remember(homePrefs.swipeUpAction) {
        HomeSwipeUpAction.fromStorageValue(homePrefs.swipeUpAction)
    }
    val swipeUpRecentsLabel = stringResource(R.string.swipe_up_action_recents)
    val swipeUpSearchLabel = stringResource(R.string.swipe_up_action_search)
    val swipeUpSubtitle = when (resolvedSwipeUp) {
        HomeSwipeUpAction.Default, HomeSwipeUpAction.Recents -> swipeUpRecentsLabel
        HomeSwipeUpAction.Search -> swipeUpSearchLabel
        HomeSwipeUpAction.None -> swipeOffLabel
    }
    val formatSwipeSubtitle: (HomeSwipeAction) -> String = { action ->
        when (action) {
            HomeSwipeAction.None,
            HomeSwipeAction.Default -> swipeOffLabel
            HomeSwipeAction.AllApps -> swipeAllAppsLabel
            is HomeSwipeAction.LaunchApp -> {
                appList.firstOrNull { it.appKey == action.appKey }?.appLabel
                    ?: action.appKey.substringBefore('|')
            }
        }
    }
    val formatAppKeyLabel: (String?) -> String = { key ->
        val trimmedKey = key?.trim().orEmpty()
        if (trimmedKey.isEmpty()) {
            swipeOffLabel
        } else {
            appList.firstOrNull { it.appKey == trimmedKey }?.appLabel
                ?: trimmedKey.substringBefore('|')
        }
    }
    // Niagara Button targets are either an app or a link, never both: show whichever is bound.
    val formatNiagaraTargetLabel: (String?, String?, String?) -> String = { url, urlLabel, appKey ->
        if (!url.isNullOrBlank()) {
            resources.getString(
                R.string.settings_niagara_button_link_value,
                buttonUrlLabel(url, urlLabel),
            )
        } else {
            formatAppKeyLabel(appKey)
        }
    }
    val fontPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val res = importCustomFont(context, uri)
                res.onSuccess { fileName ->
                    prefsRepository.setClockFont(ClockFontPreset.CUSTOM.id, fileName)
                    context.showToast(resources.getString(R.string.clock_font_applied, fileName))
                }.onFailure { err ->
                    context.showToast(err.message ?: resources.getString(R.string.clock_font_invalid))
                }
            }
        }
    }

    val appFontPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val res = importCustomFont(context, uri)
                res.onSuccess { fileName ->
                    prefsRepository.setAppFont(AppFontPreset.CUSTOM.id, fileName)
                    context.showToast(resources.getString(R.string.clock_font_applied, fileName))
                }.onFailure { err ->
                    context.showToast(err.message ?: resources.getString(R.string.clock_font_invalid))
                }
            }
        }
    }

    var showExportBackup by remember { mutableStateOf(false) }
    var exportIncludeTodos by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    var pendingRestore by remember { mutableStateOf<LauncherBackup?>(null) }
    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val saved = backupRepository.export(uri, includeTodos = exportIncludeTodos)
                context.showToast(
                    resources.getString(if (saved) R.string.backup_export_done else R.string.backup_export_failed),
                )
            }
        }
    }
    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                when (val result = backupRepository.read(uri)) {
                    is BackupReadResult.Valid -> pendingRestore = result.backup
                    BackupReadResult.NotABackup ->
                        context.showToast(resources.getString(R.string.backup_import_invalid))
                    BackupReadResult.NewerVersion ->
                        context.showToast(resources.getString(R.string.backup_import_newer))
                    BackupReadResult.ReadFailed ->
                        context.showToast(resources.getString(R.string.backup_import_read_failed))
                }
            }
        }
    }

    LaunchedEffect(showEditWidgets) {
        if (showEditWidgets) {
            isLoadingWidgetProviders = true
            val (privateSerials, providers) = viewModel.loadWidgetProvidersWithPrivateSerials()
            widgetPrivateProfileSerials = privateSerials
            widgetProviders = providers
            isLoadingWidgetProviders = false
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                isNotifAccessEnabled = MediaNotificationListener.isEnabled(context)
                isCalendarGranted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.READ_CALENDAR,
                ) == PackageManager.PERMISSION_GRANTED
                isAccessibilityEnabled = ScreenLockAccessibilityService.isEnabled(context)
                isContactsGranted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.READ_CONTACTS,
                ) == PackageManager.PERMISSION_GRANTED
                isLocationGranted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                ) == PackageManager.PERMISSION_GRANTED ||
                    ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.ACCESS_FINE_LOCATION,
                    ) == PackageManager.PERMISSION_GRANTED
                if (pendingEnableContacts) {
                    pendingEnableContacts = false
                    if (isContactsGranted) {
                        scope.launch { prefsRepository.setSearchContacts(true) }
                    }
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val hasHubChip = homePrefs.showQuickChips &&
        homePrefs.quickChips.any { it == QuickChip.Action(QuickChipAction.HUB) }
    val needsNotifAccess = homePrefs.showMediaWidget || homePrefs.showNotificationPreviews ||
        hasHubChip || homePrefs.anyInlineNotifications
    val notifAccessMissing = needsNotifAccess && !isNotifAccessEnabled
    val accessibilityMissing = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P &&
        homePrefs.doubleTapToLock &&
        !isAccessibilityEnabled
    val contactsPermissionMissing = homePrefs.searchContacts && !isContactsGranted

    // Restore system bars while inside Settings, with icons that contrast with its themed
    // background; on leave, hand back Home's wallpaper-driven icon color.
    val lightSettingsBackground = with(MaterialTheme.colorScheme.background) {
        (0.2126f * red + 0.7152f * green + 0.0722f * blue) > 0.5f
    }
    val homeDarkText = LocalHomeDarkText.current
    DisposableEffect(lightSettingsBackground, homeDarkText) {
        val window = (context as? Activity)?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        controller?.show(WindowInsetsCompat.Type.systemBars())
        controller?.isAppearanceLightStatusBars = lightSettingsBackground
        controller?.isAppearanceLightNavigationBars = lightSettingsBackground
        onDispose {
            controller?.isAppearanceLightStatusBars = homeDarkText
            controller?.isAppearanceLightNavigationBars = homeDarkText
        }
    }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            SettingsTopBar(
                title = stringResource(selectedCategory?.titleRes ?: R.string.settings),
                onBack = {
                    if (selectedCategory != null) {
                        selectedCategory = null
                    } else {
                        onBack()
                    }
                },
                modifier = Modifier.padding(start = 12.dp, end = 20.dp, top = 8.dp, bottom = 4.dp),
            )

            AnimatedContent(
                targetState = selectedCategory,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                transitionSpec = {
                    val enteringSubScreen = initialState == null && targetState != null
                    val offsetSpec = tween<IntOffset>(durationMillis = 200)
                    val fadeSpec = tween<Float>(durationMillis = 200)
                    if (enteringSubScreen) {
                        (slideInHorizontally(offsetSpec) { it / 4 } + fadeIn(fadeSpec)) togetherWith
                            (slideOutHorizontally(offsetSpec) { -it / 4 } + fadeOut(fadeSpec))
                    } else {
                        (slideInHorizontally(offsetSpec) { -it / 4 } + fadeIn(fadeSpec)) togetherWith
                            (slideOutHorizontally(offsetSpec) { it / 4 } + fadeOut(fadeSpec))
                    }
                },
                label = "settings_category",
            ) { category ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                ) {
                    when (category) {
                        null -> SettingsHubContent(
                            notifAccessMissing = notifAccessMissing,
                            accessibilityMissing = accessibilityMissing,
                            contactsPermissionMissing = contactsPermissionMissing,
                            onSelectCategory = { selectedCategory = it },
                        )

                        SettingsCategory.LANGUAGE -> LanguageSettingsContent(
                            selectedLanguageLabel = selectedLanguageLabel,
                            onOpenLanguageDialog = { showLanguageDialog = true },
                        )

                        SettingsCategory.HOME -> HomeSettingsContent(
                            homePrefs = homePrefs,
                            homeItemsCount = favorites.size + folders.size + homeShortcuts.size,
                            onOpenHomeTextColorDialog = { showHomeTextColorDialog = true },
                            onOpenEditFavorites = { showEditFavorites = true },
                            onOpenFavoritesDisplayModeDialog = { showFavoritesDisplayModeDialog = true },
                            onHomeOffsetXChangeFinished = { dp ->
                                scope.launch { prefsRepository.setHomeOffsetXDp(dp) }
                            },
                            onHomeOffsetYChangeFinished = { dp ->
                                scope.launch { prefsRepository.setHomeOffsetYDp(dp) }
                            },
                            onHomeRowSpacingChangeFinished = { dp ->
                                scope.launch { prefsRepository.setHomeRowSpacingDp(dp) }
                            },
                            onHomeContentPaddingStartChangeFinished = { dp ->
                                scope.launch { prefsRepository.setHomeContentPaddingStartDp(dp) }
                            },
                            onHomeContentPaddingEndChangeFinished = { dp ->
                                scope.launch { prefsRepository.setHomeContentPaddingEndDp(dp) }
                            },
                        )

                        SettingsCategory.CLOCK_AND_WEATHER -> ClockWeatherSettingsContent(
                            homePrefs = homePrefs,
                            selectedClockStyle = selectedClockStyle,
                            selectedClockFontLabel = selectedClockFontLabel,
                            selectedClockFormat = selectedClockFormat,
                            onOpenClockDialog = { showClockDialog = true },
                            onClockSizeSpChangeFinished = { sp ->
                                scope.launch { prefsRepository.setClockSizeSp(sp) }
                            },
                            onDateTextSizeSpChangeFinished = { sp ->
                                scope.launch { prefsRepository.setDateTextSizeSp(sp) }
                            },
                            onWeatherTextSizeSpChangeFinished = { sp ->
                                scope.launch { prefsRepository.setWeatherTextSizeSp(sp) }
                            },
                            onWeatherEnabledChange = { enabled ->
                                if (enabled && !isLocationGranted) {
                                    locationPermLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                                } else {
                                    scope.launch { prefsRepository.setWeatherEnabled(enabled) }
                                }
                            },
                            onShowBatteryPercentChange = { enabled ->
                                scope.launch { prefsRepository.setShowBatteryPercent(enabled) }
                            },
                            onRequestLocationPermission = {
                                locationPermLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                            },
                            locationPermissionMissing = !isLocationGranted,
                        )

                        SettingsCategory.WIDGETS -> WidgetsSettingsContent(
                            homePrefs = homePrefs,
                            isCalendarGranted = isCalendarGranted,
                            onShowHomeWidgetsChange = { enabled ->
                                scope.launch { prefsRepository.setShowHomeWidgets(enabled) }
                            },
                            onOpenEditWidgets = { showEditWidgets = true },
                            onOpenEditQuickChips = { showEditQuickChips = true },
                            onShowMediaWidgetChange = { enabled ->
                                scope.launch { prefsRepository.setShowMediaWidget(enabled) }
                            },
                            onRequestCalendarAccess = {
                                calendarPermLauncher.launch(Manifest.permission.READ_CALENDAR)
                            },
                            onWidgetSpacingTopChangeFinished = { dp ->
                                scope.launch { prefsRepository.setWidgetSpacingTopDp(dp) }
                            },
                            onWidgetSpacingBottomChangeFinished = { dp ->
                                scope.launch { prefsRepository.setWidgetSpacingBottomDp(dp) }
                            },
                            onWidgetOffsetXChangeFinished = { dp ->
                                scope.launch { prefsRepository.setWidgetOffsetXDp(dp) }
                            },
                            onOpenQuickChipsPositionDialog = { showQuickChipsPositionDialog = true },
                            onQuickChipsOffsetXChangeFinished = { dp ->
                                scope.launch { prefsRepository.setQuickChipsOffsetXDp(dp) }
                            },
                        )

                        SettingsCategory.ICONS -> IconsSettingsContent(
                            homePrefs = homePrefs,
                            selectedPackLabel = selectedPackLabel,
                            onOpenIconPackDialog = { showIconPackDialog = true },
                            onOpenFolderIconStyleDialog = { showFolderIconStyleDialog = true },
                        )

                        SettingsCategory.FOLDERS -> FoldersSettingsContent(
                            homePrefs = homePrefs,
                            onOrganizeIntoFolders = {
                                scope.launch {
                                    val result = viewModel.organizeAppsIntoFolders()
                                    organizeSubtitle = if (result == null) {
                                        failedLabel
                                    } else {
                                        doneLabel.format(result.foldersCreated + result.foldersReused, result.appsAdded)
                                    }
                                }
                            },
                            organizeSubtitle = organizeSubtitle,
                            onFolderCardSideInsetChangeFinished = { dp ->
                                scope.launch { prefsRepository.setFolderCardSideInsetDp(dp) }
                            },
                        )

                        SettingsCategory.NIAGARA_BUTTON -> NiagaraButtonSettingsContent(
                            homePrefs = homePrefs,
                            niagaraTapAppLabel = formatNiagaraTargetLabel(
                                homePrefs.niagaraButtonUrl,
                                homePrefs.niagaraButtonUrlLabel,
                                homePrefs.niagaraButtonAppKey,
                            ),
                            niagaraSwipeAppLabel = formatNiagaraTargetLabel(
                                homePrefs.niagaraButtonSwipeUrl,
                                homePrefs.niagaraButtonSwipeUrlLabel,
                                homePrefs.niagaraButtonSwipeAppKey,
                            ),
                            onNiagaraButtonEnabledChange = { enabled ->
                                scope.launch { prefsRepository.setNiagaraButtonEnabled(enabled) }
                            },
                            onOpenNiagaraTapAppPicker = { showNiagaraTapPicker = true },
                            onOpenNiagaraSwipeAppPicker = { showNiagaraSwipePicker = true },
                            onNiagaraButtonOffsetXChangeFinished = { dp ->
                                scope.launch { prefsRepository.setNiagaraButtonOffsetXDp(dp) }
                            },
                            onNiagaraButtonOffsetYChangeFinished = { dp ->
                                scope.launch { prefsRepository.setNiagaraButtonOffsetYDp(dp) }
                            },
                        )

                        SettingsCategory.COLORS -> ColorsSettingsContent(
                            homePrefs = homePrefs,
                            themeMode = themeMode,
                            onThemeModeChange = { mode ->
                                scope.launch { prefsRepository.setThemeMode(mode) }
                            },
                            onSelectDayScheme = { id ->
                                scope.launch { prefsRepository.setColorScheme(id) }
                            },
                            onSelectNightScheme = { id ->
                                scope.launch { prefsRepository.setColorSchemeDark(id) }
                            },
                            onPaletteOverride = { presetId, dark, slot, value ->
                                scope.launch {
                                    prefsRepository.setPaletteOverride(presetId, dark, slot, value)
                                }
                            },
                            onTextColorChange = { value ->
                                scope.launch { prefsRepository.setTextColor(value) }
                            },
                            onClearPaletteOverrides = { presetId, dark ->
                                scope.launch {
                                    prefsRepository.clearPaletteOverrides(presetId, dark)
                                }
                            },
                            onCustomColorsChange = { background, accent ->
                                scope.launch {
                                    prefsRepository.setCustomColorScheme(background, accent)
                                }
                            },
                            onWallpaperBackgroundChange = { id ->
                                scope.launch { prefsRepository.setWallpaperBackground(id) }
                            },
                            onWallpaperColorChange = { hex ->
                                scope.launch { prefsRepository.setWallpaperColor(hex) }
                            },
                            onWallpaperImagePicked = { uri ->
                                scope.launch {
                                    val previousName = homePrefs.wallpaperImage
                                    val name = withContext(Dispatchers.IO) {
                                        WallpaperImageStore.import(context, uri)
                                    }
                                    if (name != null) {
                                        prefsRepository.setWallpaperImage(name)
                                        if (previousName != null && previousName != name) {
                                            withContext(Dispatchers.IO) {
                                                WallpaperImageStore.clear(context, previousName)
                                            }
                                        }
                                    } else {
                                        context.showToast(resources.getString(R.string.settings_wallpaper_image_failed))
                                    }
                                }
                            },
                            onWallpaperImageClear = {
                                scope.launch {
                                    val name = homePrefs.wallpaperImage
                                    prefsRepository.setWallpaperImage(null)
                                    prefsRepository.setWallpaperBackground(WallpaperBackground.COLOR.id)
                                    withContext(Dispatchers.IO) { WallpaperImageStore.clear(context, name) }
                                }
                            },
                            onWallpaperBlurChangeFinished = { percent ->
                                scope.launch { prefsRepository.setWallpaperBlurPercent(percent) }
                            },
                            onWallpaperDimChangeFinished = { percent ->
                                scope.launch { prefsRepository.setWallpaperDimPercent(percent) }
                            },
                            onResetAllColors = {
                                scope.launch {
                                    val defaults = CustomColorScheme.DEFAULT.serialize().split(":")
                                    prefsRepository.clearAllPaletteOverrides()
                                    prefsRepository.setCustomColorScheme(defaults[0], defaults[1])
                                    prefsRepository.setTextColor(TextColorChoice.AUTO.id)
                                    prefsRepository.setHomeTextColor(TextColorChoice.AUTO.id)
                                    prefsRepository.setWallpaperColor(DEFAULT_DESKTOP_COLOR_HEX)
                                    prefsRepository.setWallpaperBackground(WallpaperBackground.DEFAULT.id)
                                    prefsRepository.setWallpaperDimPercent(0)
                                    prefsRepository.setWallpaperBlurPercent(0)
                                    val image = homePrefs.wallpaperImage
                                    if (image != null) {
                                        prefsRepository.setWallpaperImage(null)
                                        withContext(Dispatchers.IO) {
                                            WallpaperImageStore.clear(context, image)
                                        }
                                    }
                                }
                            },
                        )

                        SettingsCategory.APPEARANCE -> AppearanceSettingsContent(
                            homePrefs = homePrefs,
                            selectedAppFontLabel = selectedAppFontLabel,
                            onOpenAppFontDialog = { showAppFontDialog = true },
                            onTextScaleChangeFinished = { percent ->
                                scope.launch { prefsRepository.setTextSizeScale(percent) }
                            },
                            onSeparateTextSizesChange = { enabled ->
                                scope.launch { prefsRepository.setSeparateTextSizes(enabled) }
                            },
                            onHomeTextSpChangeFinished = { sp ->
                                scope.launch { prefsRepository.setHomeTextSizeSp(sp) }
                            },
                            onDrawerTextSpChangeFinished = { sp ->
                                scope.launch { prefsRepository.setDrawerTextSizeSp(sp) }
                            },
                            onHideStatusBarChange = { enabled ->
                                scope.launch { prefsRepository.setHideStatusBar(enabled) }
                            },
                            onHideNavBarChange = { enabled ->
                                scope.launch { prefsRepository.setHideNavBar(enabled) }
                            },
                        )

                        SettingsCategory.NOTIFICATIONS -> NotificationsSettingsContent(
                            homePrefs = homePrefs,
                            notifAccessMissing = notifAccessMissing,
                            onOpenNotifAccess = { MediaNotificationListener.openSettings(context) },
                            onShowNotificationPreviewsChange = { enabled ->
                                scope.launch { prefsRepository.setShowNotificationPreviews(enabled) }
                            },
                            onOpenInlineNotificationsDialog = {
                                showInlineNotificationsDialog = true
                            },
                        )

                        SettingsCategory.NAVIGATION_AND_SEARCH -> NavigationAndSearchSettingsContent(
                            homePrefs = homePrefs,
                            selectedBottomBarMode = selectedBottomBarMode,
                            selectedWebSearchEngine = selectedWebSearchEngine,
                            isContactsGranted = isContactsGranted,
                            swipeRightSubtitle = formatSwipeSubtitle(resolvedSwipeRight),
                            swipeLeftSubtitle = formatSwipeSubtitle(resolvedSwipeLeft),
                            swipeUpSubtitle = swipeUpSubtitle,
                            isAccessibilityEnabled = isAccessibilityEnabled,
                            hiddenAppsCount = hiddenApps.size,
                            onOpenBottomBarDialog = { showBottomBarDialog = true },
                            onOpenSearchEngineDialog = { showSearchEngineDialog = true },
                            onSearchContactsChange = { enabled ->
                                if (enabled && !isContactsGranted) {
                                    contactsPermLauncher.launch(Manifest.permission.READ_CONTACTS)
                                } else {
                                    scope.launch { prefsRepository.setSearchContacts(enabled) }
                                }
                            },
                            onEditSwipeRight = { editingSwipeDirection = HorizontalSwipeDirection.RIGHT },
                            onEditSwipeLeft = { editingSwipeDirection = HorizontalSwipeDirection.LEFT },
                            onEditSwipeUp = { showSwipeUpPicker = true },
                            onDoubleTapToLockChange = { enabled ->
                                scope.launch { prefsRepository.setDoubleTapToLock(enabled) }
                                if (enabled && !isAccessibilityEnabled) {
                                    showAccessibilityDisclosure = true
                                }
                            },
                            onOpenAccessibilityDisclosure = { showAccessibilityDisclosure = true },
                            onOpenHiddenApps = { showHiddenApps = true },
                            onLeftHandModeChange = { enabled ->
                                scope.launch { prefsRepository.setLeftHandMode(enabled) }
                            },
                            onAlphabetOnBothSidesChange = { enabled ->
                                scope.launch { prefsRepository.setAlphabetOnBothSides(enabled) }
                            },
                            onShowAlphabetOnHomeChange = { enabled ->
                                scope.launch { prefsRepository.setShowAlphabetOnHome(enabled) }
                            },
                            onAlphabetPosChangeFinished = { percent ->
                                scope.launch { prefsRepository.setAlphabetRailPositionPercent(percent) }
                            },
                        )

                        SettingsCategory.VIBRATION -> VibrationSettingsContent(
                            homePrefs = homePrefs,
                            onHapticsEnabledChange = { enabled ->
                                scope.launch { prefsRepository.setHapticsEnabled(enabled) }
                            },
                            onOpenStrengthDialog = { showVibrationStrengthDialog = true },
                            onRailHapticsChange = { enabled ->
                                scope.launch { prefsRepository.setHapticsRailEnabled(enabled) }
                            },
                            onHomeHapticsChange = { enabled ->
                                scope.launch { prefsRepository.setHapticsHomeEnabled(enabled) }
                            },
                        )

                        SettingsCategory.SYSTEM_AND_BACKUP -> SystemAndBackupSettingsContent(
                            onExportBackup = { showExportBackup = true },
                            onImportBackup = {
                                // Some file managers label .json files as plain text or binary.
                                importLauncher.launch(
                                    arrayOf("application/json", "text/plain", "application/octet-stream"),
                                )
                            },
                            onRefreshApps = {
                                scope.launch {
                                    val count = viewModel.refreshAppsAndClearIconCache()
                                    context.showToast(resources.getString(R.string.toast_apps_refreshed, count))
                                }
                            },
                            onOpenDefaultLauncher = { context.openDefaultLauncherSettings() },
                        )
                    }
                }
            }
        }
    }

    if (showEditFavorites) {
        val folderFallbackName = stringResource(R.string.folder_default_name)
        NiagaraBottomSheet(
            onDismiss = { showEditFavorites = false },
            sheetGesturesEnabled = false,
        ) {
            CompositionLocalProvider(LocalIconPackKey provides homePrefs.iconPackPackage) {
                EditFavoritesSheet(
                    favorites = favorites,
                    folders = folders,
                    folderAppsByFolderId = folderAppsByFolderId,
                    shortcuts = homeShortcuts,
                    allApps = appList,
                    resolveApp = { fav ->
                        val serial = fav.userHandleString.toLongOrNull() ?: 0L
                        appList.firstOrNull {
                            it.packageName == fav.packageName && it.userSerialNumber == serial
                        } ?: appList.firstOrNull { it.packageName == fav.packageName }
                    },
                    onSave = { draft ->
                        viewModel.saveHomeLayout(draft, folderFallbackName)
                        showEditFavorites = false
                    },
                    onDismiss = { showEditFavorites = false },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }

    if (showEditQuickChips) {
        NiagaraBottomSheet(
            onDismiss = { showEditQuickChips = false },
            sheetGesturesEnabled = false,
        ) {
            CompositionLocalProvider(LocalIconPackKey provides homePrefs.iconPackPackage) {
                EditQuickChipsSheet(
                    currentChips = homePrefs.quickChips,
                    allApps = appList,
                    showQuickChips = homePrefs.showQuickChips,
                    onToggleShowQuickChips = { enabled ->
                        scope.launch { prefsRepository.setShowQuickChips(enabled) }
                    },
                    onSave = { updated ->
                        viewModel.saveQuickChips(updated)
                        showEditQuickChips = false
                    },
                    onDismiss = { showEditQuickChips = false },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }

    if (showEditWidgets) {
        NiagaraBottomSheet(
            onDismiss = { showEditWidgets = false },
            sheetGesturesEnabled = false,
        ) {
            CompositionLocalProvider(LocalIconPackKey provides homePrefs.iconPackPackage) {
                EditWidgetsSheet(
                    activeWidgets = homePrefs.homeWidgets,
                    carouselHeight = WidgetCarouselHeight.fromId(homePrefs.widgetCarouselHeight),
                    monochromeTheme = homePrefs.widgetMonochromeTheme,
                    onMonochromeThemeChange = { enabled ->
                        scope.launch { prefsRepository.setWidgetMonochromeTheme(enabled) }
                    },
                    cornerRadiusDp = homePrefs.widgetCornerRadiusDp,
                    onCornerRadiusChange = { radiusDp ->
                        scope.launch { prefsRepository.setWidgetCornerRadiusDp(radiusDp) }
                    },
                    hostManager = widgetHostManager,
                    allApps = appList,
                    providers = widgetProviders,
                    isLoadingProviders = isLoadingWidgetProviders,
                    privateProfileSerials = widgetPrivateProfileSerials,
                    onHeightChange = { preset ->
                        scope.launch { prefsRepository.setWidgetCarouselHeight(preset.id) }
                    },
                    onReorder = viewModel::reorderHomeWidgets,
                    onReconfigure = { id -> widgetController?.reconfigureWidget(id) },
                    onRemove = viewModel::removeHomeWidget,
                    onAddWidget = { item -> widgetController?.addWidget(item) },
                    onDismiss = { showEditWidgets = false },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }

    if (showHiddenApps) {
        HiddenAppsSheet(
            iconPackPackage = homePrefs.iconPackPackage,
            hiddenApps = hiddenApps,
            onShowApp = { app -> scope.launch { prefsRepository.setAppHidden(app.appKey, false) } },
            onDismiss = { showHiddenApps = false },
        )
    }

    if (showIconPackDialog) {
        IconPackPickerSheet(
            selectedPackage = homePrefs.iconPackPackage,
            installedIconPacks = installedIconPacks,
            onSelect = { pkg ->
                scope.launch { prefsRepository.setIconPackPackage(pkg) }
                showIconPackDialog = false
            },
            onDismiss = { showIconPackDialog = false },
        )
    }

    if (showClockDialog) {
        ClockSettingsSheet(
            selectedStyle = selectedClockStyle,
            selectedFormat = selectedClockFormat,
            selectedPresetId = homePrefs.clockFontPreset,
            currentClockFontSpec = currentClockFontSpec,
            customFontName = homePrefs.clockFontCustomName,
            onSelectStyle = { style ->
                scope.launch { prefsRepository.setClockStyle(style.id) }
            },
            onSelectFormat = { format ->
                scope.launch { prefsRepository.setClockFormat(format.id) }
            },
            onSelectPreset = { preset ->
                scope.launch { prefsRepository.setClockFont(preset.id) }
            },
            onSelectCustom = {
                scope.launch {
                    prefsRepository.setClockFont(
                        ClockFontPreset.CUSTOM.id,
                        homePrefs.clockFontCustomName,
                    )
                }
            },
            onImportFont = {
                fontPickerLauncher.launch(
                    arrayOf("font/*", "application/octet-stream", "*/*"),
                )
            },
            onDismiss = { showClockDialog = false },
        )
    }

    if (showAppFontDialog) {
        AppFontPickerSheet(
            selectedPresetId = homePrefs.appFontPreset,
            customFontName = homePrefs.appFontCustomName,
            onSelectPreset = { preset ->
                scope.launch { prefsRepository.setAppFont(preset.id) }
            },
            onSelectCustom = {
                scope.launch {
                    prefsRepository.setAppFont(
                        AppFontPreset.CUSTOM.id,
                        homePrefs.appFontCustomName,
                    )
                }
            },
            onImportFont = {
                appFontPickerLauncher.launch(
                    arrayOf("font/*", "application/octet-stream", "*/*"),
                )
            },
            onDismiss = { showAppFontDialog = false },
        )
    }

    if (showInlineNotificationsDialog) {
        InlineNotificationsSheet(
            favorites = homePrefs.inlineNotificationsFavorites,
            folders = homePrefs.inlineNotificationsFolders,
            appList = homePrefs.inlineNotificationsAppList,
            onFavoritesChange = { enabled ->
                scope.launch { prefsRepository.setInlineNotificationsFavorites(enabled) }
            },
            onFoldersChange = { enabled ->
                scope.launch { prefsRepository.setInlineNotificationsFolders(enabled) }
            },
            onAppListChange = { enabled ->
                scope.launch { prefsRepository.setInlineNotificationsAppList(enabled) }
            },
            onDismiss = { showInlineNotificationsDialog = false },
        )
    }

    if (showBottomBarDialog) {
        BottomBarPickerSheet(
            selectedMode = selectedBottomBarMode,
            onSelect = { mode ->
                scope.launch { prefsRepository.setBottomBarMode(mode.id) }
                showBottomBarDialog = false
            },
            onDismiss = { showBottomBarDialog = false },
        )
    }

    if (showFavoritesDisplayModeDialog) {
        FavoritesDisplayModePickerSheet(
            selectedMode = homePrefs.resolvedFavoritesDisplayMode,
            onSelect = { mode ->
                scope.launch { prefsRepository.setFavoritesDisplayMode(mode) }
                showFavoritesDisplayModeDialog = false
            },
            onDismiss = { showFavoritesDisplayModeDialog = false },
        )
    }

    if (showHomeTextColorDialog) {
        HomeTextColorSheet(
            stored = homePrefs.homeTextColor,
            onPick = { value ->
                scope.launch { prefsRepository.setHomeTextColor(value) }
            },
            onDismiss = { showHomeTextColorDialog = false },
        )
    }

    if (showVibrationStrengthDialog) {
        VibrationStrengthPickerSheet(
            selectedStrength = homePrefs.resolvedHapticsStrength,
            onSelect = { strength ->
                scope.launch { prefsRepository.setHapticsStrength(strength) }
                showVibrationStrengthDialog = false
            },
            onDismiss = { showVibrationStrengthDialog = false },
        )
    }

    if (showFolderIconStyleDialog) {
        FolderIconStylePickerSheet(
            selectedStyle = homePrefs.resolvedFolderIconStyle,
            onSelect = { style ->
                scope.launch { prefsRepository.setFolderIconStyle(style) }
                showFolderIconStyleDialog = false
            },
            onDismiss = { showFolderIconStyleDialog = false },
        )
    }

    if (showQuickChipsPositionDialog) {
        QuickChipsPositionPickerSheet(
            selectedPosition = QuickChipsPosition.fromId(homePrefs.quickChipsPosition),
            onSelect = { position ->
                scope.launch { prefsRepository.setQuickChipsPosition(position) }
                showQuickChipsPositionDialog = false
            },
            onDismiss = { showQuickChipsPositionDialog = false },
        )
    }

    if (showSearchEngineDialog) {
        SearchEnginePickerSheet(
            selectedEngine = selectedWebSearchEngine,
            onSelect = { engine ->
                scope.launch { prefsRepository.setWebSearchEngine(engine.id) }
                showSearchEngineDialog = false
            },
            onDismiss = { showSearchEngineDialog = false },
        )
    }

    val activeSwipeDirection = editingSwipeDirection
    if (activeSwipeDirection != null) {
        val sheetTitle = when (activeSwipeDirection) {
            HorizontalSwipeDirection.RIGHT -> stringResource(R.string.settings_swipe_right)
            HorizontalSwipeDirection.LEFT -> stringResource(R.string.settings_swipe_left)
        }
        val currentSelection = when (activeSwipeDirection) {
            HorizontalSwipeDirection.RIGHT -> resolvedSwipeRight
            HorizontalSwipeDirection.LEFT -> resolvedSwipeLeft
        }
        NiagaraBottomSheet(onDismiss = { editingSwipeDirection = null }) {
            CompositionLocalProvider(LocalIconPackKey provides homePrefs.iconPackPackage) {
                SwipeActionPickerSheet(
                    title = sheetTitle,
                    selectedAction = currentSelection,
                    // Private Space apps are never persisted (gesture bindings live in prefs).
                    apps = appList.filterNot { it.isPrivateSpace },
                    onSelect = { chosen ->
                        scope.launch {
                            when (activeSwipeDirection) {
                                HorizontalSwipeDirection.RIGHT -> prefsRepository.setSwipeRightAction(chosen)
                                HorizontalSwipeDirection.LEFT -> prefsRepository.setSwipeLeftAction(chosen)
                            }
                        }
                        editingSwipeDirection = null
                    },
                )
            }
        }
    }

    if (showSwipeUpPicker) {
        SwipeUpActionPickerSheet(
            selectedAction = resolvedSwipeUp,
            onSelect = { chosen ->
                scope.launch { prefsRepository.setSwipeUpAction(chosen) }
                showSwipeUpPicker = false
            },
            onDismiss = { showSwipeUpPicker = false },
        )
    }

    if (showNiagaraTapPicker) {
        NiagaraButtonAppPickerSheet(
            title = stringResource(R.string.settings_niagara_button_tap_app),
            selectedAppKey = homePrefs.niagaraButtonAppKey,
            selectedUrl = homePrefs.niagaraButtonUrl,
            selectedUrlLabel = homePrefs.niagaraButtonUrlLabel,
            apps = appList.filterNot { it.isPrivateSpace },
            iconPackKey = homePrefs.iconPackPackage,
            onSelect = { appKey ->
                scope.launch { prefsRepository.setNiagaraButtonAppKey(appKey) }
                showNiagaraTapPicker = false
            },
            onSelectUrl = { url, label ->
                scope.launch { prefsRepository.setNiagaraButtonUrl(url, label) }
                showNiagaraTapPicker = false
            },
            onDismiss = { showNiagaraTapPicker = false },
        )
    }

    if (showNiagaraSwipePicker) {
        NiagaraButtonAppPickerSheet(
            title = stringResource(R.string.settings_niagara_button_swipe_app),
            selectedAppKey = homePrefs.niagaraButtonSwipeAppKey,
            selectedUrl = homePrefs.niagaraButtonSwipeUrl,
            selectedUrlLabel = homePrefs.niagaraButtonSwipeUrlLabel,
            apps = appList.filterNot { it.isPrivateSpace },
            iconPackKey = homePrefs.iconPackPackage,
            onSelect = { appKey ->
                scope.launch { prefsRepository.setNiagaraButtonSwipeAppKey(appKey) }
                showNiagaraSwipePicker = false
            },
            onSelectUrl = { url, label ->
                scope.launch { prefsRepository.setNiagaraButtonSwipeUrl(url, label) }
                showNiagaraSwipePicker = false
            },
            onDismiss = { showNiagaraSwipePicker = false },
        )
    }

    if (showLanguageDialog) {
        LanguagePickerSheet(
            selectedTag = appLanguageTag,
            systemLabel = languageSystemLabel,
            languageTags = languageTags,
            onSelect = applyLanguage,
            onDismiss = { showLanguageDialog = false },
        )
    }

    if (showExportBackup) {
        ExportBackupDialog(
            includeTodos = exportIncludeTodos,
            onIncludeTodosChange = { exportIncludeTodos = it },
            onConfirm = {
                showExportBackup = false
                exportLauncher.launch("$BACKUP_FILE_NAME_PREFIX-${LocalDate.now()}.json")
            },
            onDismiss = { showExportBackup = false },
        )
    }

    pendingRestore?.let { backup ->
        val folderFallbackName = stringResource(R.string.folder_default_name)
        RestoreBackupDialog(
            replacesTodos = backup.todos != null,
            onConfirm = {
                pendingRestore = null
                scope.launch {
                    val plan = runCatching { backupRepository.restore(backup, folderFallbackName) }
                        .getOrElse {
                            context.showToast(resources.getString(R.string.backup_restore_failed))
                            return@launch
                        }
                    context.showToast(
                        if (plan.skippedApps > 0) {
                            resources.getQuantityString(
                                R.plurals.backup_restore_done_skipped,
                                plan.skippedApps,
                                plan.skippedApps,
                            )
                        } else {
                            resources.getString(R.string.backup_restore_done)
                        },
                    )
                    plan.language?.let(applyLanguage)
                }
            },
            onDismiss = { pendingRestore = null },
        )
    }

    if (showAccessibilityDisclosure) {
        AccessibilityDisclosureDialog(
            onConfirm = {
                showAccessibilityDisclosure = false
                ScreenLockAccessibilityService.openSettings(context)
            },
            onDismiss = { showAccessibilityDisclosure = false },
        )
    }
}

/**
 * Sheet that binds one target to the Niagara Button (tap or swipe up). Wraps the shared app
 * picker: an app, a link ("Link / URL…") or "Off", which clears the binding.
 */
@Composable
private fun NiagaraButtonAppPickerSheet(
    title: String,
    selectedAppKey: String?,
    selectedUrl: String?,
    selectedUrlLabel: String?,
    apps: List<AppInfo>,
    iconPackKey: String?,
    onSelect: (String?) -> Unit,
    onSelectUrl: (String, String?) -> Unit,
    onDismiss: () -> Unit,
) {
    var showLinkDialog by remember { mutableStateOf(false) }
    val hasLink = !selectedUrl.isNullOrBlank()
    NiagaraBottomSheet(onDismiss = onDismiss) {
        CompositionLocalProvider(LocalIconPackKey provides iconPackKey) {
            SwipeActionPickerSheet(
                title = title,
                selectedAction = selectedAppKey?.takeIf { it.isNotBlank() }
                    ?.let { HomeSwipeAction.LaunchApp(it) }
                    ?: HomeSwipeAction.None,
                apps = apps,
                showAllAppsOption = false,
                linkTitle = stringResource(R.string.settings_niagara_button_link),
                linkSubtitle = stringResource(R.string.settings_niagara_button_link_desc),
                linkSelected = hasLink,
                onSelectLink = { showLinkDialog = true },
                onSelect = { chosen ->
                    when (chosen) {
                        is HomeSwipeAction.LaunchApp -> onSelect(chosen.appKey)
                        HomeSwipeAction.None -> onSelect(null)
                        else -> Unit
                    }
                },
            )
        }
    }
    if (showLinkDialog) {
        NiagaraLinkDialog(
            initialUrl = selectedUrl,
            initialLabel = selectedUrlLabel,
            onConfirm = { url, label ->
                showLinkDialog = false
                onSelectUrl(url, label)
            },
            onDismiss = { showLinkDialog = false },
        )
    }
}

/**
 * Asks for a link the Niagara Button should open: the address is required and gets an
 * `https://` scheme when the user left it out; the name is optional (the host is shown).
 */
@Composable
private fun NiagaraLinkDialog(
    initialUrl: String?,
    initialLabel: String?,
    onConfirm: (String, String?) -> Unit,
    onDismiss: () -> Unit,
) {
    var urlText by remember { mutableStateOf(initialUrl.orEmpty()) }
    var labelText by remember { mutableStateOf(initialLabel.orEmpty()) }
    var showError by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_niagara_button_link_dialog_title)) },
        text = {
            Column {
                OutlinedTextField(
                    value = urlText,
                    onValueChange = {
                        urlText = it
                        showError = false
                    },
                    singleLine = true,
                    isError = showError,
                    placeholder = {
                        Text(stringResource(R.string.settings_niagara_button_link_url_hint))
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = labelText,
                    onValueChange = { labelText = it.take(MAX_BUTTON_URL_LABEL_LENGTH) },
                    singleLine = true,
                    placeholder = {
                        Text(stringResource(R.string.settings_niagara_button_link_label_hint))
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                if (showError) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.settings_niagara_button_link_invalid),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val normalized = normalizeButtonUrl(urlText)
                    if (normalized == null) {
                        showError = true
                    } else {
                        onConfirm(normalized, labelText.trim().takeIf { it.isNotEmpty() })
                    }
                },
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}
