package io.github.agaruppa.minislauncher

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.lifecycle.lifecycleScope
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import io.github.agaruppa.minislauncher.data.model.StoredHomeWidget
import io.github.agaruppa.minislauncher.data.repository.HomeShortcutRepository
import io.github.agaruppa.minislauncher.data.repository.PrefsRepository
import io.github.agaruppa.minislauncher.data.widget.HomeWidgetHostManager
import io.github.agaruppa.minislauncher.data.widget.PendingWidgetOp
import io.github.agaruppa.minislauncher.data.widget.REQUEST_CONFIGURE_WIDGET
import io.github.agaruppa.minislauncher.data.widget.WidgetProviderItem
import io.github.agaruppa.minislauncher.data.widget.canStartAddWidget
import io.github.agaruppa.minislauncher.ui.components.LocalAppLocale
import io.github.agaruppa.minislauncher.ui.home.DesktopBackground
import io.github.agaruppa.minislauncher.ui.home.HomeScreen
import io.github.agaruppa.minislauncher.ui.home.LauncherBackground
import io.github.agaruppa.minislauncher.ui.home.desktopPrefersDarkText
import io.github.agaruppa.minislauncher.ui.settings.SettingsScreen
import io.github.agaruppa.minislauncher.ui.theme.ColorSchemePreset
import io.github.agaruppa.minislauncher.ui.theme.CustomColorScheme
import io.github.agaruppa.minislauncher.ui.theme.DEFAULT_DESKTOP_COLOR_HEX
import io.github.agaruppa.minislauncher.ui.theme.OpenLauncherTheme
import io.github.agaruppa.minislauncher.ui.theme.PaletteOverrides
import io.github.agaruppa.minislauncher.ui.theme.TextColorChoice
import io.github.agaruppa.minislauncher.ui.theme.resolveColorScheme
import io.github.agaruppa.minislauncher.ui.theme.paletteFor
import io.github.agaruppa.minislauncher.ui.theme.rememberDynamicPalette
import io.github.agaruppa.minislauncher.util.WallpaperBackground
import io.github.agaruppa.minislauncher.util.AppFontPreset
import io.github.agaruppa.minislauncher.util.resolveAppFontFamily
import io.github.agaruppa.minislauncher.util.AppLocale
import io.github.agaruppa.minislauncher.util.HomeIconTransitionHost
import io.github.agaruppa.minislauncher.util.LocalIconTransitionHost
import io.github.agaruppa.minislauncher.util.ShortcutConfigItem
import io.github.agaruppa.minislauncher.util.showToast
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import io.github.agaruppa.minislauncher.util.ThemeMode
import io.github.agaruppa.minislauncher.ui.theme.LocalHomeDarkText
import io.github.agaruppa.minislauncher.util.rememberWallpaperSupportsDarkText
import io.github.agaruppa.minislauncher.util.shouldUseDarkHomeText
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

interface WidgetActionController {
    fun addWidget(item: WidgetProviderItem)
    fun reconfigureWidget(appWidgetId: Int)
}

val LocalWidgetActionController = staticCompositionLocalOf<WidgetActionController?> { null }

/** Opens an app's shortcut creation screen and puts the shortcut it returns on Home. */
fun interface ShortcutActionController {
    fun createShortcut(item: ShortcutConfigItem)
}

val LocalShortcutActionController = staticCompositionLocalOf<ShortcutActionController?> { null }

/**
 * Everything Settings → Colors and the desktop background store, as one snapshot so the
 * launcher recomposes only when one of these values really changed.
 */
private data class ColorPrefs(
    val colorScheme: String,
    val colorSchemeDark: String?,
    val customColorScheme: String,
    val paletteOverrides: String,
    val textColor: String,
    val wallpaperBackground: String,
    val wallpaperColor: String,
    val wallpaperImage: String?,
    val wallpaperBlurPercent: Int,
) {
    companion object {
        val DEFAULT = ColorPrefs(
            colorScheme = ColorSchemePreset.DEFAULT.id,
            colorSchemeDark = null,
            customColorScheme = CustomColorScheme.DEFAULT.serialize(),
            paletteOverrides = "",
            textColor = TextColorChoice.AUTO.id,
            wallpaperBackground = WallpaperBackground.SYSTEM.id,
            wallpaperColor = DEFAULT_DESKTOP_COLOR_HEX,
            wallpaperImage = null,
            wallpaperBlurPercent = 0,
        )
    }
}

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject lateinit var prefsRepository: PrefsRepository
    @Inject lateinit var widgetHostManager: HomeWidgetHostManager
    @Inject lateinit var shortcutRepository: HomeShortcutRepository

    companion object {
        const val EXTRA_OPEN_SETTINGS = "open_settings"

        private val _homePressed = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
        val homePressed = _homePressed.asSharedFlow()
    }

    @Volatile
    private var currentWidgetCount: Int = 0

    private lateinit var iconTransitionHost: HomeIconTransitionHost

    private val bindWidgetLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        val pending = widgetHostManager.pendingOp as? PendingWidgetOp.AddBind ?: return@registerForActivityResult
        if (result.resultCode == RESULT_OK) {
            val boundId = result.data
                ?.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, pending.appWidgetId)
                ?: pending.appWidgetId
            proceedAfterBind(
                appWidgetId = boundId,
                pkg = pending.info.provider.packageName,
                userSerial = pending.userSerialNumber,
            )
            if (widgetHostManager.pendingOp is PendingWidgetOp.AddBind) {
                widgetHostManager.consumePendingOp()
            }
        } else {
            widgetHostManager.consumePendingOp()
            widgetHostManager.deleteAppWidgetId(pending.appWidgetId)
        }
    }

    private val createShortcutLauncher = registerForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult(),
    ) { result ->
        if (result.resultCode != RESULT_OK) return@registerForActivityResult
        val launcherApps = getSystemService(Context.LAUNCHER_APPS_SERVICE) as LauncherApps
        val request = result.data?.let { data ->
            runCatching { launcherApps.getPinItemRequest(data) }.getOrNull()
        }
        if (request == null) {
            showToast(getString(R.string.shortcut_add_failed))
            return@registerForActivityResult
        }
        lifecycleScope.launch {
            val outcome = shortcutRepository.acceptPinRequest(request)
            pinResultMessage(this@MainActivity, outcome)?.let { showToast(it) }
        }
    }

    private fun startCreateShortcutFlow(item: ShortcutConfigItem) {
        val launcherApps = getSystemService(Context.LAUNCHER_APPS_SERVICE) as LauncherApps
        val sender = runCatching { launcherApps.getShortcutConfigActivityIntent(item.activityInfo) }.getOrNull()
        if (sender == null) {
            showToast(getString(R.string.shortcut_add_failed))
            return
        }
        runCatching { createShortcutLauncher.launch(IntentSenderRequest.Builder(sender).build()) }
            .onFailure { showToast(getString(R.string.shortcut_add_failed)) }
    }

    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(AppLocale.wrap(base))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        iconTransitionHost = HomeIconTransitionHost(this)
        lifecycleScope.launch {
            prefsRepository.homePrefs.collect { prefs ->
                currentWidgetCount = prefs.homeWidgets.size
            }
        }
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        setContent {
            val fontScale by prefsRepository.textSizeScale.collectAsState(initial = 1f)
            val themeMode by prefsRepository.themeMode.collectAsState(initial = ThemeMode.SYSTEM)
            val systemDark = isSystemInDarkTheme()
            val wallpaperDimFlow = remember {
                prefsRepository.homePrefs.map { it.wallpaperDimPercent }.distinctUntilChanged()
            }
            val wallpaperDimPercent by wallpaperDimFlow.collectAsState(initial = 0)
            val colorFlow = remember {
                prefsRepository.homePrefs
                    .map { prefs ->
                        ColorPrefs(
                            colorScheme = prefs.colorScheme,
                            colorSchemeDark = prefs.colorSchemeDark,
                            customColorScheme = prefs.customColorScheme,
                            paletteOverrides = prefs.paletteOverrides,
                            textColor = prefs.textColor,
                            wallpaperBackground = prefs.wallpaperBackground,
                            wallpaperColor = prefs.wallpaperColor,
                            wallpaperImage = prefs.wallpaperImage,
                            wallpaperBlurPercent = prefs.wallpaperBlurPercent,
                        )
                    }
                    .distinctUntilChanged()
            }
            val colors by colorFlow.collectAsState(initial = ColorPrefs.DEFAULT)
            val dayPreset = ColorSchemePreset.fromId(colors.colorScheme)
            // No night scheme stored yet: the day scheme is used for the night too.
            val nightPreset = ColorSchemePreset.fromId(colors.colorSchemeDark ?: colors.colorScheme)
            val resolvedScheme = resolveColorScheme(themeMode, dayPreset, nightPreset, systemDark)
            val colorPreset = resolvedScheme.preset
            val paletteDark = resolvedScheme.dark
            val overrides = remember(colors.paletteOverrides) {
                PaletteOverrides.parse(colors.paletteOverrides)
            }
            val paletteOverride = overrides.forPreset(colorPreset.id, paletteDark)
            val dynamicPalette = if (colorPreset == ColorSchemePreset.DYNAMIC) {
                rememberDynamicPalette(paletteDark)
            } else {
                null
            }
            val palette = remember(
                colorPreset,
                colors.customColorScheme,
                paletteDark,
                dynamicPalette,
                paletteOverride,
                colors.textColor,
            ) {
                paletteFor(
                    preset = colorPreset,
                    custom = CustomColorScheme.parse(colors.customColorScheme),
                    darkTheme = paletteDark,
                    dynamic = dynamicPalette,
                    overrides = paletteOverride,
                    textColor = colors.textColor,
                )
            }
            // The palette decides the polarity of the whole launcher (Settings, dialogs, sheets).
            val darkTheme = palette.isDark
            val desktopBackground = remember(
                colors.wallpaperBackground,
                colors.wallpaperColor,
                colors.wallpaperImage,
                colors.wallpaperBlurPercent,
            ) {
                DesktopBackground(
                    mode = WallpaperBackground.fromId(colors.wallpaperBackground),
                    colorHex = colors.wallpaperColor,
                    imageName = colors.wallpaperImage,
                    blurPercent = colors.wallpaperBlurPercent,
                )
            }
            val wallpaperDarkText = shouldUseDarkHomeText(
                wallpaperSupportsDarkText = rememberWallpaperSupportsDarkText(),
                wallpaperDimPercent = wallpaperDimPercent,
            )
            // A launcher-drawn background decides text polarity itself; the system wallpaper
            // keeps the contrast hint of the platform.
            val homeDarkText = if (desktopBackground.drawnByLauncher) {
                desktopPrefersDarkText(desktopBackground, palette)
            } else {
                wallpaperDarkText
            }
            val widgetController = remember(this) {
                object : WidgetActionController {
                    override fun addWidget(item: WidgetProviderItem) {
                        startAddWidgetFlow(item)
                    }

                    override fun reconfigureWidget(appWidgetId: Int) {
                        startReconfigureWidgetFlow(appWidgetId)
                    }
                }
            }
            val shortcutController = remember(this) {
                ShortcutActionController { item -> startCreateShortcutFlow(item) }
            }
            val appLocale = remember { AppLocale.uiLocale(this) }
            val appFont by prefsRepository.appFont.collectAsState(
                initial = AppFontPreset.DEFAULT.id to null,
            )
            val appFontFamily = remember(appFont.first, appFont.second) {
                resolveAppFontFamily(this, appFont.first)
            }
            OpenLauncherTheme(
                darkTheme = darkTheme,
                palette = palette,
                fontScale = fontScale,
                fontFamily = appFontFamily,
                fontPresetId = appFont.first,
            ) {
                CompositionLocalProvider(
                    LocalWidgetActionController provides widgetController,
                    LocalShortcutActionController provides shortcutController,
                    LocalHomeDarkText provides homeDarkText,
                    LocalAppLocale provides appLocale,
                    LocalIconTransitionHost provides iconTransitionHost,
                ) {
                    val navController = rememberNavController()

                    LaunchedEffect(Unit) {
                        if (intent.getBooleanExtra(EXTRA_OPEN_SETTINGS, false)) {
                            intent.removeExtra(EXTRA_OPEN_SETTINGS)
                            navController.navigate("settings")
                        }
                        homePressed.collect {
                            if (navController.currentDestination?.route != "home") {
                                navController.popBackStack("home", inclusive = false)
                            }
                        }
                    }

                    Box(modifier = Modifier.fillMaxSize()) {
                        LauncherBackground(
                            background = desktopBackground,
                            palette = palette,
                        )
                        NavHost(
                            navController = navController,
                            startDestination = "home",
                        ) {
                            composable("home") {
                                BackHandler { }
                                HomeScreen(
                                    onNavigateToSettings = { navController.navigate("settings") },
                                )
                            }
                            composable("settings") {
                                SettingsScreen(
                                    onBack = { navController.popBackStack() },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        widgetHostManager.startListening()
    }

    override fun onStop() {
        widgetHostManager.stopListening()
        super.onStop()
    }

    @Deprecated("Deprecated in Java")
    @Suppress("DEPRECATION")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != REQUEST_CONFIGURE_WIDGET) return
        val pending = widgetHostManager.pendingOp ?: return
        when (pending) {
            is PendingWidgetOp.AddConfigure -> {
                if (resultCode == RESULT_OK) {
                    persistBoundWidget(
                        appWidgetId = pending.appWidgetId,
                        pkg = pending.info.provider.packageName,
                        userSerial = pending.userSerialNumber,
                    )
                    widgetHostManager.consumePendingOp()
                } else {
                    widgetHostManager.consumePendingOp()
                    widgetHostManager.deleteAppWidgetId(pending.appWidgetId)
                }
            }
            is PendingWidgetOp.Reconfigure -> {
                widgetHostManager.consumePendingOp()
            }
            is PendingWidgetOp.AddBind -> {
                widgetHostManager.consumePendingOp()
                widgetHostManager.deleteAppWidgetId(pending.appWidgetId)
            }
        }
    }

    private fun startAddWidgetFlow(item: WidgetProviderItem) {
        if (!canStartAddWidget(widgetHostManager.pendingOp != null, currentWidgetCount)) return
        val id = widgetHostManager.allocateAppWidgetId()
        val info = item.providerInfo
        if (widgetHostManager.bindAppWidgetIdIfAllowed(id, info)) {
            proceedAfterBind(
                appWidgetId = id,
                pkg = item.provider.packageName,
                userSerial = item.userSerialNumber,
            )
        } else {
            widgetHostManager.setPendingOp(
                PendingWidgetOp.AddBind(
                    appWidgetId = id,
                    info = info,
                    userSerialNumber = item.userSerialNumber,
                )
            )
            runCatching {
                bindWidgetLauncher.launch(widgetHostManager.createBindIntent(id, info))
            }.onFailure {
                widgetHostManager.consumePendingOp()
                widgetHostManager.deleteAppWidgetId(id)
            }
        }
    }

    private fun proceedAfterBind(
        appWidgetId: Int,
        pkg: String,
        userSerial: Long,
    ) {
        val boundInfo = widgetHostManager.getAppWidgetInfo(appWidgetId)
        if (boundInfo == null) {
            widgetHostManager.consumePendingOp()
            widgetHostManager.deleteAppWidgetId(appWidgetId)
            return
        }
        if (widgetHostManager.needsConfiguration(boundInfo)) {
            widgetHostManager.setPendingOp(
                PendingWidgetOp.AddConfigure(
                    appWidgetId = appWidgetId,
                    info = boundInfo,
                    userSerialNumber = userSerial,
                )
            )
            val launched = widgetHostManager.startConfigureActivity(this, appWidgetId)
            if (!launched) {
                widgetHostManager.consumePendingOp()
                widgetHostManager.deleteAppWidgetId(appWidgetId)
            }
        } else {
            persistBoundWidget(appWidgetId = appWidgetId, pkg = pkg, userSerial = userSerial)
        }
    }

    private fun startReconfigureWidgetFlow(appWidgetId: Int) {
        if (widgetHostManager.pendingOp != null) return
        val info = widgetHostManager.getAppWidgetInfo(appWidgetId) ?: return
        if (!widgetHostManager.isReconfigurable(info)) return
        widgetHostManager.setPendingOp(PendingWidgetOp.Reconfigure(appWidgetId))
        val launched = widgetHostManager.startConfigureActivity(this, appWidgetId)
        if (!launched) {
            widgetHostManager.consumePendingOp()
        }
    }

    private fun persistBoundWidget(
        appWidgetId: Int,
        pkg: String,
        userSerial: Long,
    ) {
        widgetHostManager.markPersisting(appWidgetId)
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                prefsRepository.addHomeWidget(
                    StoredHomeWidget(
                        appWidgetId = appWidgetId,
                        packageName = pkg,
                        userSerialNumber = userSerial,
                    )
                )
            } finally {
                withContext(NonCancellable) {
                    widgetHostManager.clearPersisting(appWidgetId)
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (::iconTransitionHost.isInitialized) {
            iconTransitionHost.onHomeIntent(intent)
        }
        _homePressed.tryEmit(Unit)
    }

    override fun onDestroy() {
        if (::iconTransitionHost.isInitialized) {
            iconTransitionHost.release()
        }
        super.onDestroy()
    }
}
