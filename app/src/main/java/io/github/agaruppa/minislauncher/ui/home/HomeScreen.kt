package io.github.agaruppa.minislauncher.ui.home

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.LauncherApps
import android.os.SystemClock
import android.provider.AlarmClock
import android.util.Log
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import kotlin.math.abs
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.agaruppa.minislauncher.LocalWidgetActionController
import io.github.agaruppa.minislauncher.MainActivity
import io.github.agaruppa.minislauncher.R
import io.github.agaruppa.minislauncher.data.calendar.UpcomingGlanceItem
import io.github.agaruppa.minislauncher.data.calendar.pickUpcomingGlanceItem
import io.github.agaruppa.minislauncher.data.media.MediaPlaybackState
import io.github.agaruppa.minislauncher.data.model.AlphabetListRow
import io.github.agaruppa.minislauncher.data.model.AppInfo
import io.github.agaruppa.minislauncher.data.model.HomeEntry
import io.github.agaruppa.minislauncher.data.model.QuickChip
import io.github.agaruppa.minislauncher.data.model.QuickChipAction
import io.github.agaruppa.minislauncher.data.model.RailEntry
import io.github.agaruppa.minislauncher.data.model.WidgetCarouselHeight
import io.github.agaruppa.minislauncher.data.model.aggregateFolderNotifications
import io.github.agaruppa.minislauncher.data.notification.HubNotificationItem
import io.github.agaruppa.minislauncher.data.notification.NotificationPreviewStore
import io.github.agaruppa.minislauncher.service.ScreenLockAccessibilityService
import io.github.agaruppa.minislauncher.ui.components.ClockBatteryHeader
import io.github.agaruppa.minislauncher.ui.components.ExpandableAppRow
import io.github.agaruppa.minislauncher.ui.components.FolderRow
import io.github.agaruppa.minislauncher.ui.components.GeminiBar
import io.github.agaruppa.minislauncher.ui.components.HomeGlanceSection
import io.github.agaruppa.minislauncher.ui.components.HomeSearchBar
import io.github.agaruppa.minislauncher.ui.components.HomeShortcutRow
import io.github.agaruppa.minislauncher.ui.components.HomeWidgetCarousel
import io.github.agaruppa.minislauncher.ui.components.InlineNotificationActions
import io.github.agaruppa.minislauncher.ui.components.LocalIconPackKey
import io.github.agaruppa.minislauncher.ui.components.MediaPlayerWidget
import io.github.agaruppa.minislauncher.ui.components.NiagaraButton
import io.github.agaruppa.minislauncher.ui.components.NiagaraWaveRail
import io.github.agaruppa.minislauncher.ui.components.QuickChipsRow
import io.github.agaruppa.minislauncher.ui.components.RailSide
import io.github.agaruppa.minislauncher.ui.components.resolveDualRailVisibility
import io.github.agaruppa.minislauncher.ui.theme.AreaTextScale
import io.github.agaruppa.minislauncher.ui.theme.HomeTextColorDim
import io.github.agaruppa.minislauncher.ui.theme.LocalAppPalette
import io.github.agaruppa.minislauncher.ui.theme.LocalOverlayText
import io.github.agaruppa.minislauncher.ui.theme.WallpaperTextShadow
import io.github.agaruppa.minislauncher.util.AppIconCache
import io.github.agaruppa.minislauncher.util.AppLauncher
import io.github.agaruppa.minislauncher.util.BUILTIN_OUTLINE_ICON_PACK
import io.github.agaruppa.minislauncher.util.buttonUrlLabel
import io.github.agaruppa.minislauncher.util.HOME_ALPHABET_RAIL_PADDING_EXTRA_DP
import io.github.agaruppa.minislauncher.util.QuickChipsPosition
import io.github.agaruppa.minislauncher.util.homeContentPadding
import io.github.agaruppa.minislauncher.util.HOME_LIST_BOTTOM_GAP_DP
import io.github.agaruppa.minislauncher.util.HOME_LIST_FIT_TOLERANCE_PX
import io.github.agaruppa.minislauncher.util.homeListBottomPaddingPx
import io.github.agaruppa.minislauncher.util.homeListFitTrimPx
import io.github.agaruppa.minislauncher.util.homeListBottomReservePx
import io.github.agaruppa.minislauncher.util.HomeListSnap
import io.github.agaruppa.minislauncher.util.HomeListSnapSettler
import io.github.agaruppa.minislauncher.util.HomeRubberBand
import io.github.agaruppa.minislauncher.util.quickChipsOffsetXDp
import io.github.agaruppa.minislauncher.util.homeRowVerticalPaddingDp
import io.github.agaruppa.minislauncher.util.homeTextRowVerticalPaddingDp
import io.github.agaruppa.minislauncher.util.homeTextRowMinHeightDp
import io.github.agaruppa.minislauncher.util.widgetSpacingDp
import io.github.agaruppa.minislauncher.util.widgetListGapDp
import io.github.agaruppa.minislauncher.util.widgetBoxShrinkDp
import io.github.agaruppa.minislauncher.util.widgetBoxOffsetXDp
import io.github.agaruppa.minislauncher.util.openUrl
import io.github.agaruppa.minislauncher.util.rememberHapticTicker
import io.github.agaruppa.minislauncher.util.BottomBarMode
import io.github.agaruppa.minislauncher.util.HomeBoundarySwipeController
import io.github.agaruppa.minislauncher.util.HomeSwipeAction
import io.github.agaruppa.minislauncher.util.HomeSwipeUpAction
import io.github.agaruppa.minislauncher.util.SwipeUpOutcome
import io.github.agaruppa.minislauncher.util.resolveSwipeUpOutcome
import io.github.agaruppa.minislauncher.util.HorizontalSwipeDirection
import io.github.agaruppa.minislauncher.util.IconPackManager
import io.github.agaruppa.minislauncher.util.IconPackStartup
import io.github.agaruppa.minislauncher.util.IconPackStartupStore
import io.github.agaruppa.minislauncher.util.homeIconsReady
import io.github.agaruppa.minislauncher.util.homeStartupIconPack
import io.github.agaruppa.minislauncher.util.LocalIconTransitionHost
import io.github.agaruppa.minislauncher.util.LocalIsHomeSurface
import io.github.agaruppa.minislauncher.util.SwipeDirection
import io.github.agaruppa.minislauncher.util.WebSearchEngine
import io.github.agaruppa.minislauncher.util.HomeSwipeDownGate
import io.github.agaruppa.minislauncher.util.openCalendarEvent
import io.github.agaruppa.minislauncher.util.openGeminiApp
import io.github.agaruppa.minislauncher.util.openGeminiText
import io.github.agaruppa.minislauncher.util.openGeminiVoice
import io.github.agaruppa.minislauncher.util.resolveHomeSwipeAction
import io.github.agaruppa.minislauncher.util.showToast
import io.github.agaruppa.minislauncher.util.startSystemIntentSender
import io.github.agaruppa.minislauncher.util.toggleTorch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.withContext
import io.github.agaruppa.minislauncher.ui.theme.LocalHomeDarkText
import io.github.agaruppa.minislauncher.ui.theme.LocalUse24hClock
import io.github.agaruppa.minislauncher.util.ClockFormat
import io.github.agaruppa.minislauncher.ui.theme.LightWallpaperOverlayText
import io.github.agaruppa.minislauncher.ui.theme.WallpaperOverlayText
import io.github.agaruppa.minislauncher.ui.components.LocalInvertOutlineIcons
import kotlin.math.roundToInt

/** Tag of the snap-to-row trace: `adb logcat -s MinisSnap`. */
private const val SNAP_LOG_TAG = "MinisSnap"

/** How long the drawer icon warm-up waits after the first frame, in milliseconds. */
private const val PREWARM_DRAWER_DELAY_MS = 600L

@Composable
fun HomeScreen(
    onNavigateToSettings: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val view = LocalView.current
    val density = LocalDensity.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val uiMode by viewModel.uiMode.collectAsStateWithLifecycle()
    val appIndex by viewModel.appIndex.collectAsStateWithLifecycle()
    val homeEntries by viewModel.homeEntries.collectAsStateWithLifecycle()
    val folders by viewModel.folders.collectAsStateWithLifecycle()
    val folderAppsByFolderId by viewModel.folderAppsByFolderId.collectAsStateWithLifecycle()
    val folderIdsByAppKey by viewModel.folderIdsByAppKey.collectAsStateWithLifecycle()
    val favoriteKeys by viewModel.favoriteKeys.collectAsStateWithLifecycle()
    val hiddenAppKeys by viewModel.hiddenAppKeys.collectAsStateWithLifecycle()
    val homeShortcutKeys by viewModel.homeShortcutKeys.collectAsStateWithLifecycle()
    val homePrefs by viewModel.homePrefs.collectAsStateWithLifecycle()
    val mediaState by viewModel.mediaState.collectAsStateWithLifecycle()
    val notificationPreviews by viewModel.notificationPreviews.collectAsStateWithLifecycle()
    val allApps by viewModel.allApps.collectAsStateWithLifecycle()
    val todoTasks by viewModel.todoTasks.collectAsStateWithLifecycle()
    val calendarEvents by viewModel.calendarEvents.collectAsStateWithLifecycle()
    val hubNotifications by viewModel.hubNotifications.collectAsStateWithLifecycle()
    val inlineNotifications by viewModel.inlineNotifications.collectAsStateWithLifecycle()
    val resolvedQuickChips by viewModel.resolvedQuickChips.collectAsStateWithLifecycle()
    val resolvedHomeWidgets by viewModel.resolvedHomeWidgets.collectAsStateWithLifecycle()
    val widgetController = LocalWidgetActionController.current

    val haptic = LocalHapticFeedback.current
    val modals = rememberHomeModalState()
    // Swipe up on Home: Recents (default), Search or off, with a one-time explanation when the
    // accessibility service that opens Recents is not enabled.
    val swipeUpAction = remember(homePrefs.swipeUpAction) {
        HomeSwipeUpAction.fromStorageValue(homePrefs.swipeUpAction)
    }
    val onSwipeUp: () -> Unit = {
        val outcome = resolveSwipeUpOutcome(
            action = swipeUpAction,
            accessibilityEnabled = ScreenLockAccessibilityService.isEnabled(context),
            recentsDialogDismissed = modals.recentsUnavailableDismissed,
        )
        when (outcome) {
            SwipeUpOutcome.OPEN_RECENTS ->
                if (!ScreenLockAccessibilityService.openRecents()) viewModel.openSearch()
            SwipeUpOutcome.OPEN_SEARCH -> viewModel.openSearch()
            SwipeUpOutcome.SHOW_RECENTS_DIALOG -> modals.showRecentsUnavailable = true
            SwipeUpOutcome.NOTHING -> Unit
        }
    }
    // The pack Home draws with, known before the first composition: from memory when this process
    // has already resolved it, otherwise from the tiny synchronous cache of the last resolved pack
    // (see IconPackStartup). The system's coloured icons are only ever used when the owner really
    // has no pack, never as a "first frame" while the pack is still being read.
    val homePrefsReady by viewModel.homePrefsReady.collectAsStateWithLifecycle()
    val prefsIconPack = homePrefs.iconPackPackage?.trim()?.takeIf { it.isNotEmpty() }
    val iconPackStartup = remember {
        val inMemory = AppIconCache.activeIconPackPackage()
        val startup = if (inMemory != null) IconPackStartup.Pack(inMemory) else IconPackStartupStore.read(context)
        // The built-in outline pack ships with the app and needs no I/O: prime it right here.
        if (inMemory == null && (startup as? IconPackStartup.Pack)?.packageName == BUILTIN_OUTLINE_ICON_PACK) {
            AppIconCache.setBuiltInOutlineMode()
        }
        startup
    }
    var activeIconPackKey by remember {
        mutableStateOf(homeStartupIconPack(AppIconCache.activeIconPackPackage(), iconPackStartup))
    }
    // Nothing of Home is drawn until this is true: one frame of the previous (or system) icons
    // and then the pack is exactly the flash that was reported.
    var iconPackReady by remember(homePrefsReady, prefsIconPack) {
        mutableStateOf(
            homeIconsReady(
                prefsReady = homePrefsReady,
                prefsPack = prefsIconPack,
                packInMemory = AppIconCache.activeIconPackPackage(),
                startup = iconPackStartup,
            ),
        )
    }
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var isTorchOn by remember { mutableStateOf(false) }
    val carouselBoundsHolder = remember { object { var rect: Rect = Rect.Zero } }
    val homeListState = rememberLazyListState()
    // Finger lens over the Home list: the row under the finger scales up, purely visually.
    val homeRowMagnifier = remember { HomeRowMagnifier() }
    // Settings → Vibration: one ticker for the Home rows, one for the alphabet rail.
    val homeHaptics = rememberHapticTicker(
        enabled = homePrefs.homeHapticsEnabled,
        strength = homePrefs.resolvedHapticsStrength,
    )
    val railHaptics = rememberHapticTicker(
        enabled = homePrefs.railHapticsEnabled,
        strength = homePrefs.resolvedHapticsStrength,
    )
    val rowSwitchHysteresisPx = with(density) { HOME_ROW_SWITCH_HYSTERESIS_DP.dp.toPx() }
    SideEffect {
        homeRowMagnifier.onRowChange = { homeHaptics.tick() }
        homeRowMagnifier.rowSwitchHysteresisPx = rowSwitchHysteresisPx
    }
    DisposableEffect(homeRowMagnifier) {
        onDispose { homeRowMagnifier.reset() }
    }
    // Rubber band of the Home list: the owner's spring instead of the platform stretch, which
    // painted the rows over the header. The curve lives in HomeRubberBand, the state here.
    val rubberBandScope = rememberCoroutineScope()
    val rubberBandLimitPx = with(density) { HomeRubberBand.LIMIT_DP.dp.toPx() }
    val homeRubberBand = remember(rubberBandScope, rubberBandLimitPx) {
        HomeRubberBandState(scope = rubberBandScope, limitPx = rubberBandLimitPx)
    }
    // Snap-to-row: the list must never come to rest with its top row half cut under the widget
    // and the header. The owner keeps leafing through the list without interruption, so nothing
    // moves right after a scroll: the list has to stay quiet for HomeListSnap.SETTLE_DELAY_MS
    // (no finger, no scroll, no rubber band, no swipe, no alphabet rail) and only then is the
    // first visible row measured and the list glided the rest of the way: a row with less than
    // half of itself on screen is finished off upwards, any other is brought back whole. The
    // decision and the countdown are pure and live in HomeListSnap / HomeListSnapSettler; here
    // only the trigger and the glide.
    var lastSnapKey by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    // Measured height of the bottom overlay (media widget + chips row + search bar), in px: the
    // list pads itself by it so the last row is never hidden under it. Declared here, above the
    // snap, so the snap log can report the same numbers the padding is decided on.
    var bottomOverlayHeightPx by remember { mutableStateOf(0) }
    // Height of the list itself. The list's own measured height is the only honest viewport:
    // layoutInfo.viewportEndOffset - viewportStartOffset counts the content padding as well, and
    // since the padding is derived from the viewport that fed back into a measure loop, flipping
    // the padding between 0 and the full reserve on every pass and making a short list scrollable
    // for no reason.
    var listViewportHeightPx by remember { mutableStateOf(0) }
    // Pixels taken out of the header's top step so a list whose rows overhang the list viewport
    // by a hair really fits (see homeListFitTrimPx and contentTopPaddingDp). Read here because the
    // bottom padding is decided on the trimmed viewport, and written from the Home content once
    // the list has reported its geometry.
    var listFitTrimAppliedPx by remember { mutableIntStateOf(0) }
    // The bottom padding the list was last laid out with, for the MinisSnap trace only: the
    // padding is decided inside the Home content, the snap logs from the outer scope.
    var bottomListPadForLogPx by remember { mutableStateOf(0) }
    LaunchedEffect(homeListState) {
        var settler = HomeListSnapSettler(HomeListSnap.SETTLE_DELAY_MS)
        // True only while the snap's own glide is moving the list. A plain local, not snapshot
        // state: it is read by isQuiet() alone, and the glide must not be mistaken for the owner
        // scrolling - `animateScrollBy` runs inside ScrollableState.scroll, so the list reports
        // isScrollInProgress for the whole 180 ms, which would re-emit `false` into the flow below
        // and make collectLatest cancel the very coroutine running the glide.
        var snapping = false
        // Everything that has to be quiet before the snap may run: the list is at rest (or moving
        // only because of this snap), no finger is on it (the row lens and the long press own the
        // rows then), the rubber band is at its rest and the screen is the Home list itself (the
        // alphabet list has its own snap to the letter).
        fun isQuiet(): Boolean = HomeListSnap.isQuiet(
            scrollInProgress = homeListState.isScrollInProgress,
            fingerPressed = homeRowMagnifier.pressed,
            rubberBandStretched = homeRubberBand.isStretched,
            isHomeMode = uiMode is HomeUiMode.Home,
            snapping = snapping,
        )
        snapshotFlow { isQuiet() }
            .distinctUntilChanged()
            .collectLatest { quiet ->
                if (!quiet) {
                    // A touch, a scroll, a swipe, the rubber band or the alphabet rail: the
                    // countdown is dropped and the list is left exactly where the owner put it.
                    settler.onActivity()
                    return@collectLatest
                }
                var nowMs = SystemClock.uptimeMillis()
                // At the end of the list there is nothing left below to scroll into, so a cut top
                // row is brought back at once: the list rests with its first row whole instead of
                // staying tucked under the widget for the whole settle delay.
                val settleDelayMs = HomeListSnap.settleDelayMs(
                    canScrollForward = homeListState.canScrollForward,
                )
                settler = HomeListSnapSettler(settleDelayMs)
                settler.onQuiet(nowMs)
                Log.d(SNAP_LOG_TAG, "quiet: countdown $settleDelayMs ms " +
                    "from index=${homeListState.firstVisibleItemIndex} " +
                    "offset=${homeListState.firstVisibleItemScrollOffset}")
                // Wait the settle delay out in short steps, looking at the list on every step:
                // collectLatest cancels this wait on a new emission, and the check inside covers
                // the case where the emission is still queued behind the wait.
                while (true) {
                    val remaining = settler.remainingMs(nowMs) ?: break
                    if (remaining <= 0L) break
                    delay(minOf(remaining, HomeListSnap.SETTLE_STEP_MS))
                    nowMs = SystemClock.uptimeMillis()
                    if (!isQuiet()) {
                        settler.onActivity()
                        Log.d(SNAP_LOG_TAG, "quiet lost during the countdown, snap dropped")
                        return@collectLatest
                    }
                }
                // One quiet frame first: the layout of the last scroll frame has to be in place
                // before the top row is measured.
                withFrameNanos { }
                val info = homeListState.layoutInfo
                val firstVisible = info.visibleItemsInfo.firstOrNull {
                    it.index == homeListState.firstVisibleItemIndex
                }
                val key = homeListState.firstVisibleItemIndex to
                    homeListState.firstVisibleItemScrollOffset
                // Already tried from exactly here and landed back on it: no second attempt, the
                // list simply has no room to move (its very end), so there is no loop.
                if (key == lastSnapKey) {
                    Log.d(SNAP_LOG_TAG, "snap skipped: already tried at $key")
                    return@collectLatest
                }
                val firstIndex = homeListState.firstVisibleItemIndex
                val firstOffset = homeListState.firstVisibleItemScrollOffset
                val firstRowHeight = firstVisible?.size ?: 0
                // Height of the whole list in the list's own pixels: the rows scrolled past above
                // (their count times the row height) plus the span the laid out rows take. The
                // span already counts the cut part of the first visible row - its offset is
                // negative inside the viewport - so the offset must not be added a second time:
                // that read 1398 instead of 1316 on the owner's phone and turned a list that
                // fits into a "long" one. Used to tell a list that fits on screen - which has no
                // reason to be scrolled at all - from a long one.
                val visibleSpan = info.visibleItemsInfo.let { visible ->
                    if (visible.isEmpty()) 0
                    else visible.last().offset + visible.last().size - visible.first().offset
                }
                val listContentHeightPx = firstIndex * firstRowHeight + visibleSpan
                val listFitsOnScreen = HomeListSnap.listFitsOnScreen(
                    contentHeightPx = listContentHeightPx,
                    viewportHeightPx = listViewportHeightPx,
                )
                val target = HomeListSnap.resolve(
                    firstVisibleItemScrollOffset = firstOffset,
                    firstVisibleRowHeightPx = firstRowHeight,
                    rowCount = info.totalItemsCount,
                    hasNextRow = firstIndex < info.totalItemsCount - 1,
                    canScrollForward = homeListState.canScrollForward,
                    firstVisibleItemIndex = firstIndex,
                    listFitsOnScreen = listFitsOnScreen,
                )
                Log.d(SNAP_LOG_TAG, "resolve mode=${target.mode} delta=${target.deltaPx} " +
                    "index=$firstIndex offset=$firstOffset " +
                    "row=$firstRowHeight rows=${info.totalItemsCount} " +
                    "canForward=${homeListState.canScrollForward} " +
                    "content=$listContentHeightPx viewport=$listViewportHeightPx " +
                    "fits=$listFitsOnScreen overlay=$bottomOverlayHeightPx " +
                    "pad=$bottomListPadForLogPx")
                if (!target.shouldAnimate) return@collectLatest
                // The rows are re-placed on every frame of the glide, and the finger lens reads
                // its geometry from placement, so the lens and the row bounds follow the snap.
                snapping = true
                try {
                    homeListState.animateScrollBy(
                        value = target.deltaPx.toFloat(),
                        animationSpec = tween(
                            durationMillis = HomeListSnap.DURATION_MS,
                            easing = LinearOutSlowInEasing,
                        ),
                    )
                } finally {
                    snapping = false
                }
                lastSnapKey = homeListState.firstVisibleItemIndex to
                    homeListState.firstVisibleItemScrollOffset
                Log.d(SNAP_LOG_TAG, "snap done -> index=${homeListState.firstVisibleItemIndex} " +
                    "offset=${homeListState.firstVisibleItemScrollOffset}")
                settler.onSnapped()
            }
    }
    var expandedFavoriteKeys by remember { mutableStateOf(emptySet<String>()) }
    var activeScrubSide by remember { mutableStateOf<RailSide?>(null) }
    // Bumped on every return to Home so the icon prewarm below runs again in the background.
    var prewarmTick by remember { mutableIntStateOf(0) }

    val isHomeUiMode = uiMode is HomeUiMode.Home
    LaunchedEffect(isHomeUiMode, homePrefs.alphabetOnBothSides) {
        if (isHomeUiMode || !homePrefs.alphabetOnBothSides) {
            activeScrubSide = null
        }
    }
    val railVisibility = resolveDualRailVisibility(
        leftHandMode = homePrefs.leftHandMode,
        alphabetOnBothSides = homePrefs.alphabetOnBothSides,
        showAlphabetOnHome = homePrefs.showAlphabetOnHome,
        isScrubbing = uiMode is HomeUiMode.AlphabetScrubbing,
        isAlphabetBrowse = uiMode is HomeUiMode.AlphabetBrowse,
        activeScrubSide = activeScrubSide,
    )

    LaunchedEffect(homePrefsReady, prefsIconPack) {
        // The default HomePrefs() the flow starts with is not a choice the owner made: acting on
        // it reset the pack to "none" (evicting the cache) and put the coloured system icons on
        // screen until the real value arrived. Wait for the stored prefs instead.
        if (!homePrefsReady) return@LaunchedEffect
        val requested = prefsIconPack
        when {
            requested == AppIconCache.activeIconPackPackage() -> activeIconPackKey = requested
            requested == BUILTIN_OUTLINE_ICON_PACK -> {
                AppIconCache.setBuiltInOutlineMode()
                activeIconPackKey = BUILTIN_OUTLINE_ICON_PACK
            }
            else -> {
                val loadedPack = IconPackManager.loadIconPack(context, requested)
                AppIconCache.setActiveIconPack(loadedPack)
                activeIconPackKey = loadedPack?.packageName
            }
        }
        iconPackReady = true
        // Remember what actually took effect, so the next cold start draws the right icons at once.
        IconPackStartupStore.write(context, AppIconCache.activeIconPackPackage())
    }

    LaunchedEffect(homePrefs.showNotificationPreviews) {
        NotificationPreviewStore.setEnabled(homePrefs.showNotificationPreviews)
    }

    val needsHubSync = (homePrefs.showQuickChips && homePrefs.quickChips.any { it == QuickChip.Action(QuickChipAction.HUB) }) ||
        uiMode is HomeUiMode.NotificationHub
    LaunchedEffect(needsHubSync) {
        NotificationPreviewStore.setHubEnabled(needsHubSync)
    }

    // Notification texts are read only while a surface can expand them.
    LaunchedEffect(homePrefs.anyInlineNotifications) {
        NotificationPreviewStore.setInlineEnabled(homePrefs.anyInlineNotifications)
    }

    DisposableEffect(context, lifecycleOwner) {
        val timeReceiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                nowMillis = System.currentTimeMillis()
            }
        }
        val timeFilter = IntentFilter().apply {
            addAction(Intent.ACTION_TIME_TICK)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
        }
        var receiverRegistered = false
        fun startSignals() {
            if (!receiverRegistered) {
                context.registerReceiver(timeReceiver, timeFilter)
                receiverRegistered = true
            }
            nowMillis = System.currentTimeMillis()
            viewModel.startCalendarObserver()
        }
        fun stopSignals() {
            if (receiverRegistered) {
                runCatching { context.unregisterReceiver(timeReceiver) }
                receiverRegistered = false
            }
            viewModel.stopCalendarObserver()
        }

        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
            startSignals()
        }
        NotificationPreviewStore.setHomeActive(
            lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
        )
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> {
                    NotificationPreviewStore.setHomeActive(true)
                    startSignals()
                }
                Lifecycle.Event.ON_RESUME -> {
                    nowMillis = System.currentTimeMillis()
                    viewModel.refreshCalendar()
                    // The system trims the icon cache while Home is away: warm it again in the
                    // background (the effect below runs on Dispatchers.IO and skips cached icons).
                    AppIconCache.consumePrewarmRequest()
                    prewarmTick++
                }
                Lifecycle.Event.ON_STOP -> {
                    NotificationPreviewStore.setHomeActive(false)
                    stopSignals()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            NotificationPreviewStore.setHomeActive(false)
            stopSignals()
        }
    }

    // Manage immersive status & navigation bars cleanly without touching settings screens
    val showSystemStatusBar = uiMode is HomeUiMode.Search ||
        uiMode is HomeUiMode.RecentInstalls ||
        uiMode is HomeUiMode.Timeline ||
        uiMode is HomeUiMode.NotificationHub
    val darkSystemBarIcons = LocalHomeDarkText.current && !showSystemStatusBar
    DisposableEffect(showSystemStatusBar, homePrefs.hideStatusBar, homePrefs.hideNavBar, darkSystemBarIcons) {
        val window = (context as? Activity)?.window
        if (window != null) {
            val controller = WindowCompat.getInsetsController(window, view)
            // Dark icons over a light wallpaper; overlays add a dark scrim, so they keep light icons.
            controller.isAppearanceLightStatusBars = darkSystemBarIcons
            controller.isAppearanceLightNavigationBars = darkSystemBarIcons
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            val shouldHideStatus = homePrefs.hideStatusBar && !showSystemStatusBar
            val shouldHideNav = homePrefs.hideNavBar
            if (shouldHideStatus) {
                controller.hide(WindowInsetsCompat.Type.statusBars())
            } else {
                controller.show(WindowInsetsCompat.Type.statusBars())
            }
            if (shouldHideNav) {
                controller.hide(WindowInsetsCompat.Type.navigationBars())
            } else {
                controller.show(WindowInsetsCompat.Type.navigationBars())
            }
        }
        onDispose { }
    }

    LaunchedEffect(Unit) {
        MainActivity.homePressed.collect {
            modals.dismissAll()
            keyboardController?.hide()
            viewModel.returnHome()
            if (homeListState.firstVisibleItemIndex > 0 || homeListState.firstVisibleItemScrollOffset > 0) {
                homeListState.animateScrollToItem(0)
            }
        }
    }

    DisposableEffect(lifecycleOwner, homePrefs.showMediaWidget) {
        if (homePrefs.showMediaWidget &&
            lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
        ) {
            viewModel.startMediaMonitor()
        } else {
            viewModel.stopMediaMonitor()
        }
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> if (homePrefs.showMediaWidget) viewModel.startMediaMonitor()
                Lifecycle.Event.ON_RESUME -> {
                    viewModel.refreshAppsOnResume()
                    viewModel.reconcileHomeWidgets()
                }
                Lifecycle.Event.ON_STOP -> viewModel.stopMediaMonitor()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            viewModel.stopMediaMonitor()
        }
    }

    // Pre-warm Home app & top-4 folder preview icons immediately, then warm all drawer icons in one IO pass
    LaunchedEffect(homeEntries, appIndex, activeIconPackKey, prewarmTick) {
        if (homeEntries.isEmpty() && appIndex.flatRows.isEmpty()) return@LaunchedEffect
        val sizePx = with(density) { 32.dp.roundToPx() }
        val densityDpi = resources.displayMetrics.densityDpi
        val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as LauncherApps
        val packageManager = context.packageManager
        withContext(Dispatchers.IO) {
            val homeAppsToWarm = buildList {
                homeEntries.forEach { entry ->
                    when (entry) {
                        is HomeEntry.App -> add(entry.appInfo)
                        is HomeEntry.Folder -> addAll(entry.apps.take(4))
                        is HomeEntry.Shortcut -> add(entry.app)
                    }
                }
            }.distinctBy { it.appKey }
            homeAppsToWarm.forEach { resolved ->
                AppIconCache.loadIcon(
                    launcherApps = launcherApps,
                    packageName = resolved.packageName,
                    activityClassName = resolved.activityClassName,
                    userHandle = resolved.userHandle,
                    userSerialNumber = resolved.userSerialNumber,
                    sizePx = sizePx,
                    densityDpi = densityDpi,
                    packageManager = packageManager,
                    appLabel = resolved.systemLabel,
                    iconOverrideId = resolved.iconOverrideId,
                )
            }
            // The Home icons above are what the first frame paints, so they are warmed at once.
            // The full drawer warm-up waits a little: on a cold start it used to run while the
            // first composition was still on the main thread and stretched the launch. The 600 ms
            // delay is counted from the moment this IO effect starts, i.e. after the Home icons
            // above are warmed, and it runs again every time prewarmTick restarts the effect; the
            // cache logic is untouched.
            delay(PREWARM_DRAWER_DELAY_MS)
            val allDrawerApps = appIndex.flatRows.mapNotNull {
                when (it) {
                    is AlphabetListRow.App -> it.app
                    is AlphabetListRow.WorkApp -> it.app
                    is AlphabetListRow.PrivateApp -> it.app
                    else -> null
                }
            }
            AppIconCache.prewarmAll(
                launcherApps = launcherApps,
                apps = allDrawerApps,
                sizePx = sizePx,
                densityDpi = densityDpi,
                packageManager = packageManager,
            )
        }
    }

    val transitionHost = LocalIconTransitionHost.current
    // One stable lambda for the whole screen: rows compare their click handlers by identity, so
    // a fresh lambda on every recomposition made every ExpandableAppRow re-run instead of skip.
    val latestLaunchUiMode = rememberUpdatedState(uiMode)
    val latestLaunchTransitionHost = rememberUpdatedState(transitionHost)
    val latestOpenFolderId = rememberUpdatedState(modals.openFolderId)
    val launchApp: (AppInfo, Boolean) -> Unit = remember(context, viewModel, resources) {
        { app, fromSearch ->
            val preferHome = !fromSearch && latestLaunchUiMode.value is HomeUiMode.Home &&
                latestOpenFolderId.value == null
            val transition = latestLaunchTransitionHost.value?.buildTransitionFor(app, preferHome = preferHome)
            val ok = AppLauncher.launch(
                context = context,
                packageName = app.packageName,
                activityClassName = app.activityClassName,
                userHandle = app.userHandle,
                transition = transition,
            )
            if (ok) {
                if (fromSearch) viewModel.recordSearchLaunch(app)
                viewModel.returnHome()
            } else {
                context.showToast(resources.getString(R.string.app_not_found))
            }
        }
    }

    val openNotificationApp: (HubNotificationItem) -> Unit = { item ->
        val resolvedApp = viewModel.resolveAppByKey(item.appKey)
        if (resolvedApp != null) {
            launchApp(resolvedApp, false)
        } else {
            val fallbackIntent = context.packageManager
                .getLaunchIntentForPackage(item.packageName)
                ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (fallbackIntent != null) {
                runCatching { context.startActivity(fallbackIntent) }
                viewModel.returnHome()
            } else {
                context.showToast(resources.getString(R.string.app_not_found))
            }
        }
    }
    val currentOpenNotificationApp by rememberUpdatedState(openNotificationApp)
    val inlineNotificationActions = remember(viewModel) {
        InlineNotificationActions(
            onOpen = { item -> currentOpenNotificationApp(item) },
            onDismiss = { item -> viewModel.dismissHubNotification(item.key) },
            onClearApp = { appKey -> viewModel.dismissAppNotifications(appKey) },
        )
    }

    val showHomeContent = uiMode is HomeUiMode.Home ||
        (uiMode is HomeUiMode.AlphabetScrubbing && (uiMode as HomeUiMode.AlphabetScrubbing).entry == RailEntry.Favorites)
    val homeAlphaState = animateFloatAsState(
        targetValue = if (showHomeContent) 1f else 0f,
        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
        label = "homeAlpha",
    )
    val homeScaleState = animateFloatAsState(
        targetValue = if (showHomeContent) 1f else 0.94f,
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "homeScale",
    )
    val homeOffsetYPx = with(density) { (-16).dp.toPx() }
    val homeOffsetYState = animateFloatAsState(
        targetValue = if (uiMode is HomeUiMode.Search) homeOffsetYPx else 0f,
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "homeOffsetY",
    )

    val currentUiMode by rememberUpdatedState(uiMode)
    val currentOnHorizontalSwipe by rememberUpdatedState<(HorizontalSwipeDirection) -> Unit> { direction ->
        val raw = when (direction) {
            HorizontalSwipeDirection.RIGHT -> homePrefs.swipeRightAction
            HorizontalSwipeDirection.LEFT -> homePrefs.swipeLeftAction
        }
        val action = resolveHomeSwipeAction(
            direction = direction,
            configured = HomeSwipeAction.fromStorageValue(raw),
            leftHandMode = homePrefs.leftHandMode,
        )
        when (action) {
            HomeSwipeAction.AllApps -> viewModel.openAlphabetList()
            is HomeSwipeAction.LaunchApp -> {
                val target = viewModel.resolveAppByKey(action.appKey)
                if (target != null) {
                    launchApp(target, false)
                } else {
                    context.showToast(resources.getString(R.string.app_not_found))
                }
            }
            HomeSwipeAction.None,
            HomeSwipeAction.Default -> Unit
        }
    }
    val swipeThresholdPx = with(density) { 64.dp.toPx() }
    // Height of the strip at the very top of the screen that belongs to the system: the shade
    // gesture starts there and the launcher never consumes a drag that began inside it. Below
    // the strip every downward drag is the launcher's own - it is consumed and nothing asks
    // the system for the shade.
    val systemEdgePx = with(density) {
        HomeSwipeDownGate.systemEdgePx(
            statusBarInsetPx = WindowInsets.statusBars.getTop(this).toFloat(),
            density = this.density,
        )
    }
    val staticPullThresholdPx = with(density) { 64.dp.toPx() }
    val scrollablePullThresholdPx = with(density) { 96.dp.toPx() }
    val flingVelocityThresholdPx = with(density) { 1800.dp.toPx() }
    val minFlickPullPx = with(density) { 32.dp.toPx() }
    val homeSwipeController = remember(
        staticPullThresholdPx,
        scrollablePullThresholdPx,
        flingVelocityThresholdPx,
        minFlickPullPx,
    ) {
        HomeBoundarySwipeController(
            staticPullThresholdPx = staticPullThresholdPx,
            scrollablePullThresholdPx = scrollablePullThresholdPx,
            flingVelocityThresholdPx = flingVelocityThresholdPx,
            minFlickPullPx = minFlickPullPx,
        )
    }
    LaunchedEffect(uiMode) {
        homeSwipeController.reset()
        homeRubberBand.snapToRest()
    }
    LaunchedEffect(Unit) {
        viewModel.autoOrganizeOnFirstRun()
    }
    // The bottom edge stretches the list only while the swipe-up gesture of this very touch is
    // not armed: Recents / Search keeps firing on the same flick it always did, and the list
    // never pulls away first.
    val swipeUpActionEnabled by rememberUpdatedState(swipeUpAction != HomeSwipeUpAction.None)
    val currentOnSwipeUp by rememberUpdatedState(onSwipeUp)
    val homeNestedScroll = remember(homeSwipeController, homeListState, homeRubberBand) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (currentUiMode is HomeUiMode.Home && source == NestedScrollSource.UserInput) {
                    homeSwipeController.onPreScrollDelta(available.y)
                }
                if (source != NestedScrollSource.UserInput) return Offset.Zero
                // Finger coming back towards the rows: the stretch is given back first, only
                // then does the list scroll, so nothing jumps under the finger.
                return Offset(0f, homeRubberBand.unwindDelta(available.y))
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                if (currentUiMode is HomeUiMode.Home && source == NestedScrollSource.UserInput) {
                    val pullCrossedThreshold = homeSwipeController.onPostScroll(
                        consumedY = consumed.y,
                        availableY = available.y,
                        canScrollForward = homeListState.canScrollForward,
                        canScrollBackward = homeListState.canScrollBackward,
                    )
                    // The cue belongs to the upward pull only: it announces the Recents / Search
                    // swipe that is about to fire. A downward pull has no action behind it any
                    // more - the list stretches and springs back - so it stays silent.
                    if (pullCrossedThreshold && available.y < 0f) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                }
                if (source != NestedScrollSource.UserInput) return Offset.Zero
                // Only the leftover the list could not use stretches it: at an edge of a long
                // list, and on a list too short to scroll at all. A programmatic scroll (the
                // alphabet rail) is not user input, so it never reaches this branch.
                val allowed = HomeRubberBand.allowsStretch(
                    availableY = available.y,
                    upSwipeArmed = homeSwipeController.isUpSwipeArmed && swipeUpActionEnabled,
                )
                return Offset(0f, homeRubberBand.onScrollDelta(available.y, allowed))
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (currentUiMode is HomeUiMode.Home) {
                    val direction = homeSwipeController.onPreFling(
                        velocityY = available.y,
                        canScrollForward = homeListState.canScrollForward,
                        canScrollBackward = homeListState.canScrollBackward,
                    )
                    if (direction != null) {
                        when (direction) {
                            // Swipe up follows the "Swipe up on Home" setting; Recents needs the
                            // accessibility service, so without it the owner is told why.
                            SwipeDirection.UP -> currentOnSwipeUp()
                            // A downward pull belongs to the launcher: the list is stretched and
                            // springs back, the fling is swallowed and the shade is not asked
                            // for. The gesture that opens the shade starts at the status bar
                            // strip, which this list never covers.
                            SwipeDirection.DOWN -> Unit
                        }
                        // The swipe owns the screen now: the list is dropped back at once.
                        homeRubberBand.snapToRest()
                        return Velocity(0f, available.y)
                    }
                }
                if (!homeRubberBand.isStretched) return Velocity.Zero
                // The list is still away from its resting place: keep only the velocity that
                // would drag it further into the edge, hand the opposite direction to the list.
                val stretchSign = if (homeRubberBand.offsetPx > 0f) 1f else -1f
                val held = if (available.y * stretchSign > 0f) available.y else 0f
                homeRubberBand.release(held)
                return Velocity(0f, held)
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                homeSwipeController.onPostFling()
                if (homeRubberBand.isStretched) homeRubberBand.release()
                return Velocity.Zero
            }
        }
    }

    // The picked pack is not in memory yet: draw nothing at all and let the wallpaper show
    // through. One frame of the system's coloured icons and then the pack is the flash that was
    // reported; an empty Home for the few milliseconds a pack needs to load is not. Every effect
    // above still runs, so the pack is resolved while this is true.
    if (!iconPackReady) return

    val dimAlpha = (homePrefs.wallpaperDimPercent.coerceIn(0, 70)) / 100f
    val bottomBarMode = BottomBarMode.fromId(homePrefs.bottomBarMode)
    val webSearchEngine = WebSearchEngine.fromId(homePrefs.webSearchEngine)
    val homeDarkText = LocalHomeDarkText.current
    val palette = LocalAppPalette.current
    val overlayTextColors = remember(palette, homeDarkText, homePrefs.homeTextColor) {
        palette.toOverlayTextColors(homeDarkText, homePrefs.homeTextColor)
    }
    val use24hClock = remember(homePrefs.clockFormat, nowMillis, context) {
        ClockFormat.fromId(homePrefs.clockFormat).is24Hour(context)
    }
    CompositionLocalProvider(
        LocalUse24hClock provides use24hClock,
        LocalIconPackKey provides activeIconPackKey,
        LocalOverlayText provides overlayTextColors,
        LocalInvertOutlineIcons provides overlayTextColors.isDarkText,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (dimAlpha > 0f) Modifier.background(Color.Black.copy(alpha = dimAlpha))
                    else Modifier
                ),
        ) {
        // 1. Immersive Wallpaper-First Home Layer
        AreaTextScale(homePrefs.homeTextScale) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    alpha = homeAlphaState.value
                    val s = homeScaleState.value
                    scaleX = s
                    scaleY = s
                    translationY = homeOffsetYState.value
                }
                .then(
                    if (!showHomeContent) {
                        Modifier.clearAndSetSemantics { hideFromAccessibility() }
                    } else {
                        Modifier
                    }
                )
                .pointerInput(showHomeContent) {
                    if (!showHomeContent) {
                        awaitPointerEventScope {
                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                event.changes.forEach { it.consume() }
                            }
                        }
                    }
                }
                .pointerInput(swipeThresholdPx, systemEdgePx) {
                    var totalDx = 0f
                    var totalDy = 0f
                    var triggered = false
                    var startedInCarousel = false
                    var startedInFolderCard = false
                    var startedInSystemEdge = false
                    detectDragGestures(
                        onDragStart = { startOffset ->
                            totalDx = 0f
                            totalDy = 0f
                            triggered = false
                            startedInFolderCard = modals.openFolderId != null
                            startedInCarousel = carouselBoundsHolder.rect != Rect.Zero &&
                                carouselBoundsHolder.rect.contains(startOffset)
                            // A drag that began on the status bar strip is the system's: it is
                            // left untouched here so the standard pull-down still opens the
                            // notification shade.
                            startedInSystemEdge = !HomeSwipeDownGate.launcherOwnsDownDrag(
                                startY = startOffset.y,
                                systemEdgePx = systemEdgePx,
                            )
                        },
                        onDrag = { change, dragAmount ->
                            if (triggered || startedInCarousel || startedInFolderCard ||
                                change.isConsumed || currentUiMode !is HomeUiMode.Home) {
                                return@detectDragGestures
                            }
                            totalDx += dragAmount.x
                            totalDy += dragAmount.y
                            val absX = abs(totalDx)
                            val absY = abs(totalDy)
                            val isClearVertical = absY >= swipeThresholdPx && absY > absX * 1.5f
                            val isClearHorizontal = absX >= swipeThresholdPx && absX > absY * 1.5f
                            if (isClearVertical || isClearHorizontal) {
                                triggered = true
                                if (isClearVertical && totalDy > 0f && startedInSystemEdge) {
                                    // A downward drag that began on the status bar strip is the
                                    // system's: nothing is consumed here, so the standard
                                    // pull-down from the top edge still opens the shade.
                                    return@detectDragGestures
                                }
                                change.consume()
                                if (isClearVertical) {
                                    // A downward drag below the strip is the launcher's own: it
                                    // was consumed above and the list rubber band answers it. The
                                    // shade is never asked for from here - asking for it opened
                                    // the panel from anywhere on Home the moment the list stopped
                                    // scrolling. Upward is the configured swipe-up action.
                                    if (totalDy <= 0f) {
                                        currentOnSwipeUp()
                                    }
                                } else {
                                    val direction = if (totalDx > 0f) {
                                        HorizontalSwipeDirection.RIGHT
                                    } else {
                                        HorizontalSwipeDirection.LEFT
                                    }
                                    currentOnHorizontalSwipe(direction)
                                }
                            }
                        },
                    )
                }
                .pointerInput(homePrefs.doubleTapToLock) {
                    if (homePrefs.doubleTapToLock) {
                        detectTapGestures(
                            onDoubleTap = { tapOffset ->
                                if (currentUiMode is HomeUiMode.Home &&
                                    modals.openFolderId == null &&
                                    (carouselBoundsHolder.rect == Rect.Zero || !carouselBoundsHolder.rect.contains(tapOffset))
                                ) {
                                    if (!ScreenLockAccessibilityService.lockScreen()) {
                                        modals.showAccessibilityDisclosure = true
                                    }
                                }
                            },
                        )
                    }
                },
        ) {
            val showBottomBar = bottomBarMode != BottomBarMode.NONE
            val showMedia = homePrefs.showMediaWidget && mediaState != null
            val showChipsBar = homePrefs.showQuickChips && resolvedQuickChips.isNotEmpty()
            // Settings > Widgets: the chips row can live in the bottom overlay (default),
            // under the weather block or under the widget carousel inside the Home list.
            val chipsPosition = QuickChipsPosition.fromId(homePrefs.quickChipsPosition)
            val showChipsInBottomBar = showChipsBar && chipsPosition == QuickChipsPosition.BOTTOM
            val showChipsInline = showChipsBar && chipsPosition != QuickChipsPosition.BOTTOM
            var lastMediaState by remember { mutableStateOf<MediaPlaybackState?>(null) }
            if (mediaState != null) {
                lastMediaState = mediaState
            }
            val navBarBottomDp = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
            // The sums below are only the starting guess used before the first measurement of
            // the overlay. The measured height then wins, so a bigger text scale or the chips row
            // can never push the last list row under the bottom bar. A downward shift of the
            // whole list (Home shift Y) moves its content down too, so it is added on top.
            val baseBottomListPadding = 32.dp +
                navBarBottomDp +
                homePrefs.homeOffsetYDp.coerceAtLeast(0).dp +
                (if (showMedia) 84.dp else 0.dp) +
                (if (showChipsInBottomBar) 48.dp else 0.dp) +
                (if (showBottomBar) 68.dp else 0.dp)
            // Room the overlay really needs. The measured height of the overlay node already
            // contains the navigation bar inset and the overlay's own paddings, so it is the
            // exact distance from the bottom of the screen to the first visible overlay pixel:
            // nothing is counted twice, and a bigger text scale moves it with the text. A small
            // gap keeps the last row just above the buttons. Before the first measurement the
            // starting guess above is used.
            val requiredBottomListPaddingPx = homeListBottomReservePx(
                overlayClearancePx = bottomOverlayHeightPx,
                gapPx = with(density) { HOME_LIST_BOTTOM_GAP_DP.dp.roundToPx() },
                fallbackPx = with(density) { baseBottomListPadding.roundToPx() },
            )
            // No bottom overlay on screen (nothing shown, or the owner turned every piece off):
            // drop the last measured height so a hidden overlay stops reserving room.
            val hasBottomOverlay = showMedia || showChipsInBottomBar || showBottomBar
            LaunchedEffect(hasBottomOverlay) {
                if (!hasBottomOverlay) bottomOverlayHeightPx = 0
            }
            // Height of all the rows, in the list's own pixels. Only known while the first and the
            // last row are both laid out; otherwise it reads 0 and homeListBottomPaddingPx keeps
            // the full reserve.
            val homeListContentHeightPx by remember(homeListState) {
                derivedStateOf {
                    val info = homeListState.layoutInfo
                    val visible = info.visibleItemsInfo
                    val total = info.totalItemsCount
                    if (
                        total > 0 &&
                        visible.isNotEmpty() &&
                        visible.first().index == 0 &&
                        visible.last().index == total - 1
                    ) {
                        visible.last().offset + visible.last().size - visible.first().offset
                    } else {
                        0
                    }
                }
            }
            // The overhang the header top step really covers: the tolerance is measured, never
            // assumed, so a header already at its floor leaves the list a normal long one with its
            // reserve and its scroll instead of a last row cut by the overhang.
            val listFitTolerancePx = minOf(HOME_LIST_FIT_TOLERANCE_PX, listFitTrimAppliedPx)
            // Dynamic bottom padding: the room is only handed out when the rows actually reach the
            // overlay. A short list that already ends above it gets none, so there is no empty gap
            // to drag into and nothing to scroll; a long list gets exactly the overlay height, so
            // its last row stops on top of the overlay and the scroll never runs past the rows.
            // Rows that overhang by a few pixels only - the owner's twelve rows are 7 px too tall -
            // count as a fit as well: the overhang goes out of the header top step instead of
            // being paid for with a 245 px reserve that made the list scrollable by 252 px and
            // parked it scrolled under the widget.
            val bottomListPaddingPx by remember(
                homeListState,
                requiredBottomListPaddingPx,
                listViewportHeightPx,
                homeListContentHeightPx,
                listFitTolerancePx,
            ) {
                derivedStateOf {
                    homeListBottomPaddingPx(
                        viewportHeightPx = listViewportHeightPx,
                        contentHeightPx = homeListContentHeightPx,
                        requiredBottomPx = requiredBottomListPaddingPx,
                        tolerancePx = listFitTolerancePx,
                    )
                }
            }
            val bottomListPadding = with(density) { bottomListPaddingPx.toDp() }
            LaunchedEffect(bottomListPaddingPx) { bottomListPadForLogPx = bottomListPaddingPx }

            val upcomingItem = remember(homePrefs.showHomeWidgets, todoTasks, calendarEvents, nowMillis) {
                if (homePrefs.showHomeWidgets) pickUpcomingGlanceItem(todoTasks, calendarEvents, nowMillis)
                else null
            }
            val hasUpcomingCard = upcomingItem != null
            val hasTodoCard = homePrefs.showHomeWidgets && if (upcomingItem is UpcomingGlanceItem.Task) {
                todoTasks.any { it.id != upcomingItem.task.id }
            } else {
                todoTasks.isNotEmpty()
            }
            val hasGlanceContent = hasUpcomingCard || hasTodoCard
            val carouselHeight = remember(homePrefs.widgetCarouselHeight) {
                WidgetCarouselHeight.fromId(homePrefs.widgetCarouselHeight)
            }
            val hostManager = viewModel.widgetHostManager
            val hasCarouselWidgets = resolvedHomeWidgets.isNotEmpty() && hostManager != null
            LaunchedEffect(hasCarouselWidgets) {
                if (!hasCarouselWidgets) {
                    carouselBoundsHolder.rect = Rect.Zero
                }
            }
            val topSpacerFraction = when {
                hasCarouselWidgets -> when (carouselHeight) {
                    WidgetCarouselHeight.COMPACT -> 0.17f
                    WidgetCarouselHeight.MEDIUM -> 0.13f
                    WidgetCarouselHeight.LARGE -> 0.09f
                }
                hasUpcomingCard && hasTodoCard -> 0.16f
                hasUpcomingCard || hasTodoCard -> 0.19f
                else -> 0.24f
            }

            // Settings → Appearance → Home layout: extra vertical step between the list rows.
            // 0 dp keeps the built-in 10 dp row padding, so the default look does not change.
            // Icon rows keep a 2 dp padding floor so the icons never touch; text-only rows may
            // collapse to 0 dp, so the list can go all the way down to the glyph height.
            val homeRowPadding = (
                if (homePrefs.showFavoriteIcons) {
                    homeRowVerticalPaddingDp(homePrefs.homeRowSpacingDp)
                } else {
                    homeTextRowVerticalPaddingDp(homePrefs.homeRowSpacingDp)
                }
                ).dp
            // Text-only rows (icons hidden) are floored at a minimum height instead of the padding,
            // so the same setting has to lower that floor too, otherwise the slider does nothing.
            val homeTextRowMinHeight = homeTextRowMinHeightDp(homePrefs.homeRowSpacingDp).dp
            val homeRowMagnifyRadiusPx = with(density) { HOME_ROW_MAGNIFY_RADIUS_DP.dp.toPx() }
            val containerHeightDp = with(density) { LocalWindowInfo.current.containerSize.height.toDp() }
            // Settings > Appearance > Home layout: the side padding of the Home list, so the list
            // can sit further right like Niagara without ever sliding off the right edge. The
            // whole-content shift eats into the room the list has, and the alphabet rail keeps
            // its 16 dp bump on the side it sits on.
            val containerWidthDp = with(density) { LocalWindowInfo.current.containerSize.width.toDp() }
            val listRoomDp = (containerWidthDp.value.roundToInt() - abs(homePrefs.homeOffsetXDp))
                .coerceAtLeast(0)
            val homePaddingDp = homeContentPadding(
                startDp = homePrefs.homeContentPaddingStartDp,
                endDp = homePrefs.homeContentPaddingEndDp,
                screenWidthDp = listRoomDp,
                extraStartDp = if (homePrefs.showAlphabetOnHome && homePrefs.leftHandMode) {
                    HOME_ALPHABET_RAIL_PADDING_EXTRA_DP
                } else {
                    0
                },
                extraEndDp = if (homePrefs.showAlphabetOnHome && !homePrefs.leftHandMode) {
                    HOME_ALPHABET_RAIL_PADDING_EXTRA_DP
                } else {
                    0
                },
            )
            val startPad = homePaddingDp.startDp.dp
            val endPad = homePaddingDp.endDp.dp
            val safeTopInsets = if (homePrefs.hideStatusBar) {
                WindowInsets.displayCutout
            } else {
                WindowInsets.statusBars.union(WindowInsets.displayCutout)
            }
            val safeTopDp = safeTopInsets.asPaddingValues().calculateTopPadding()
            // Top step of the header. A list whose rows overhang the list viewport by a few pixels
            // gets that overhang taken out of the step: the header and the list move up by those
            // pixels, the list viewport grows by the same amount, and the last row ends inside the
            // viewport instead of being cut. Nothing moves when the rows already fit (trim is 0),
            // and a real long list (overhang past the tolerance) keeps the whole step and its
            // scrolling. The step is measured against the untrimmed viewport, so both inputs are
            // independent of the trim and the answer is the same on every measuring pass.
            val contentTopPaddingBaseDp = (containerHeightDp * topSpacerFraction - safeTopDp)
                .coerceAtLeast(0.dp)
            val listFitTrimTargetPx = homeListFitTrimPx(
                viewportHeightPx = listViewportHeightPx - listFitTrimAppliedPx,
                contentHeightPx = homeListContentHeightPx,
            )
            // The step never shrinks past 16 dp below the status bar: the header can never be
            // pulled up under it.
            val listFitTrimDp = minOf(
                with(density) { listFitTrimTargetPx.toDp() },
                (contentTopPaddingBaseDp - 16.dp).coerceAtLeast(0.dp),
            )
            val contentTopPaddingDp = (contentTopPaddingBaseDp - listFitTrimDp).coerceAtLeast(0.dp)
            val listFitTrimNowPx = with(density) { listFitTrimDp.roundToPx() }
            SideEffect {
                if (listFitTrimNowPx != listFitTrimAppliedPx) {
                    listFitTrimAppliedPx = listFitTrimNowPx
                }
            }
            // Horizontal shift of the chips row, clamped to the room the screen leaves.
            val chipsOffsetX = quickChipsOffsetXDp(
                homePrefs.quickChipsOffsetXDp,
                containerWidthDp.value.roundToInt(),
            )
            // One row, three places: the bottom overlay and the two inline slots share it, so
            // the chips, their taps, the snap scrolling and the shift stay identical.
            val chipsRow: @Composable (PaddingValues) -> Unit = { padding ->
                QuickChipsRow(
                    chips = resolvedQuickChips,
                    hubNotificationCount = hubNotifications.size,
                    isTorchOn = isTorchOn,
                    contentPadding = padding,
                    modifier = Modifier.offset(x = chipsOffsetX.dp),
                    onActionClick = { action ->
                        when (action) {
                            QuickChipAction.ALL_APPS -> viewModel.openAlphabetList()
                            QuickChipAction.TIMELINE -> viewModel.openTimeline()
                            QuickChipAction.HUB -> viewModel.openNotificationHub()
                            QuickChipAction.ADD_TODO -> modals.openNewTodo()
                            QuickChipAction.TORCH -> {
                                val next = context.toggleTorch(!isTorchOn)
                                if (next != null) {
                                    isTorchOn = next
                                } else {
                                    context.showToast(resources.getString(R.string.toast_no_torch))
                                }
                            }
                            QuickChipAction.SEARCH -> viewModel.openSearch()
                            QuickChipAction.SETTINGS -> {
                                viewModel.returnHome()
                                onNavigateToSettings()
                            }
                        }
                    },
                    onAppClick = { app -> launchApp(app, false) },
                    onCustomizeChips = { modals.showEditQuickChips = true },
                )
            }

            CompositionLocalProvider(LocalIsHomeSurface provides true) {
                // Owner's layout: the clock/date/weather, the quick chips and the widget
                // carousel are a fixed header, only the rows of apps and folders below scroll.
                // The header keeps the old top step (a share of the screen height) and the
                // list keeps its own padding and the bottom room for the overlay, so the
                // shift, spacing and size settings keep working exactly as before.
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        // Whole-content shift (Settings → Appearance → Home layout): the header
                        // and the list move together, the placement is the only thing that moves.
                        .offset(x = homePrefs.homeOffsetXDp.dp, y = homePrefs.homeOffsetYDp.dp)
                        .padding(top = safeTopDp),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = startPad, end = endPad, top = contentTopPaddingDp),
                    ) {
                        ClockBatteryHeader(
                            onClockClick = {
                                runCatching {
                                    context.startActivity(
                                        Intent(AlarmClock.ACTION_SHOW_ALARMS)
                                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    )
                                }
                            },
                            onDateClick = {
                                viewModel.openTimeline()
                            },
                            clockFontPreset = homePrefs.clockFontPreset,
                            clockFontCustomName = homePrefs.clockFontCustomName,
                            clockStyle = homePrefs.clockStyle,
                            clockFormat = homePrefs.clockFormat,
                            clockSizeSp = homePrefs.clockSizeSp,
                            dateTextSizeSp = homePrefs.dateTextSizeSp,
                            weatherTextSizeSp = homePrefs.weatherTextSizeSp,
                            showWeather = homePrefs.weatherEnabled,
                            showBattery = homePrefs.showBatteryPercent,
                            // Shared ticker: the header no longer registers its own time receiver.
                            nowMillis = nowMillis,
                        )

                        // Settings > Widgets > chips position: right under the clock and weather block.
                        // No extra side padding: the row starts on the header padding, like the rows below.
                        if (showChipsInline && chipsPosition == QuickChipsPosition.UNDER_WEATHER) {
                            Column(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                                chipsRow(PaddingValues(horizontal = 0.dp))
                            }
                        }

                        if (hasCarouselWidgets) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                // Built-in 14 dp gap plus the owner's spacing setting, never below 0.
                                Spacer(
                                    modifier = Modifier.height(
                                        widgetSpacingDp(homePrefs.widgetSpacingTopDp).dp
                                    )
                                )
                                HomeWidgetCarousel(
                                    hasGlanceContent = hasGlanceContent,
                                    glanceContent = {
                                        HomeGlanceSection(
                                            upcomingItem = upcomingItem,
                                            todoTasks = todoTasks,
                                            nowMillis = nowMillis,
                                            inCarousel = true,
                                            onOpenTimeline = { viewModel.openTimeline() },
                                            onOpenCalendarEvent = { item ->
                                                context.openCalendarEvent(
                                                    eventId = item.event.eventId,
                                                    startMillis = item.event.startMillis,
                                                    endMillis = item.event.endMillis,
                                                )
                                            },
                                            onCompleteUpcomingTask = { task -> viewModel.toggleTodoTask(task) },
                                            onToggleTask = { task -> viewModel.toggleTodoTask(task) },
                                            onEditTask = { task -> modals.openEditTodo(task) },
                                            onAddTask = { modals.openNewTodo() },
                                            onClearDoneTasks = { viewModel.clearDoneTodoTasks() },
                                        )
                                    },
                                    widgets = resolvedHomeWidgets,
                                    hostManager = hostManager,
                                    carouselHeight = carouselHeight,
                                    // Negative spacing also tightens the widget box, not just the gaps.
                                    extraHeightDp = widgetBoxShrinkDp(
                                        homePrefs.widgetSpacingTopDp,
                                        homePrefs.widgetSpacingBottomDp,
                                    ),
                                    // Horizontal shift, limited to the list padding so the box
                                    // never leaves the screen.
                                    offsetXDp = widgetBoxOffsetXDp(
                                        homePrefs.widgetOffsetXDp,
                                        slackStartDp = startPad.value.roundToInt(),
                                        slackEndDp = endPad.value.roundToInt(),
                                    ),
                                    monochromeTheme = homePrefs.widgetMonochromeTheme,
                                    cornerRadiusDp = homePrefs.widgetCornerRadiusDp,
                                    onOpenWidgetManager = { modals.showEditWidgets = true },
                                    onBoundsChanged = { carouselBoundsHolder.rect = it },
                                    dotsContentDescription = stringResource(R.string.edit_widgets_carousel_dots_cd),
                                )
                                // The list never starts flush against the widget box: a negative
                                // spacing may close the box, but a row scrolled halfway up has to
                                // be cut at a real distance from the widget text.
                                Spacer(
                                    modifier = Modifier.height(
                                        widgetListGapDp(homePrefs.widgetSpacingBottomDp).dp
                                    )
                                )
                            }
                        } else if (hasGlanceContent) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Spacer(modifier = Modifier.height(14.dp))
                                HomeGlanceSection(
                                    upcomingItem = upcomingItem,
                                    todoTasks = todoTasks,
                                    nowMillis = nowMillis,
                                    onOpenTimeline = { viewModel.openTimeline() },
                                    onOpenCalendarEvent = { item ->
                                        context.openCalendarEvent(
                                            eventId = item.event.eventId,
                                            startMillis = item.event.startMillis,
                                            endMillis = item.event.endMillis,
                                        )
                                    },
                                    onCompleteUpcomingTask = { task -> viewModel.toggleTodoTask(task) },
                                    onToggleTask = { task -> viewModel.toggleTodoTask(task) },
                                    onEditTask = { task -> modals.openEditTodo(task) },
                                    onAddTask = { modals.openNewTodo() },
                                    onClearDoneTasks = { viewModel.clearDoneTodoTasks() },
                                )
                                Spacer(modifier = Modifier.height(14.dp))
                            }
                        } else {
                            Spacer(modifier = Modifier.height(24.dp))
                        }

                        // Settings > Widgets > chips position: under the widget carousel, above the list.
                        if (showChipsInline && chipsPosition == QuickChipsPosition.UNDER_WIDGET) {
                            Column(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                                chipsRow(PaddingValues(horizontal = 0.dp))
                            }
                        }
                    }

                    // Only the rows of apps, folders and shortcuts scroll now. The finger lens
                    // observer sits on this list, so the row under the finger is looked up in
                    // the list's own coordinates and the header never starts the lens.
                    // The clipping box around the list keeps the rubber-band shift inside the
                    // list area: a stretched list can never paint its rows over the header.
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .clipToBounds(),
                    ) {
                    // `userScrollEnabled` is deliberately left at its default. Switching it off for
                    // a list that fits would also switch off the drag detection of the list's own
                    // ScrollableNode, and with it the nested scroll dispatch the rubber band and the
                    // swipe-up/down controller live on (see homeNestedScroll below) - vertical
                    // navigation would stop working on exactly the list the owner looks at. A list
                    // that fits has no scroll extent at all (rows inside the viewport, no bottom
                    // reserve), so it cannot move under the finger anyway.
                    LazyColumn(
                        state = homeListState,
                        overscrollEffect = null,
                        contentPadding = PaddingValues(
                            start = startPad,
                            end = endPad,
                            bottom = bottomListPadding,
                        ),
                        modifier = Modifier
                            .fillMaxSize()
                            // Rubber band: the list is drawn shifted while a finger pulls it past
                            // an edge. It is a placement offset, so the finger lens stays honest:
                            // the lens origin and every row bound are read in root coordinates
                            // and move together with the list.
                            .offset { IntOffset(0, homeRubberBand.offsetPx.roundToInt()) }
                            // The list's own height, content padding excluded: the viewport the
                            // bottom padding is decided on (see listViewportHeightPx).
                            .onSizeChanged { listViewportHeightPx = it.height }
                            // Finger lens: the observer only watches, it never consumes, so scrolling,
                            // taps, long presses and the row swipes keep the same gesture pipeline.
                            .onGloballyPositioned { coordinates ->
                                homeRowMagnifier.listOriginY = coordinates.positionInRoot().y
                            }
                            .pointerInput(homeRowMagnifier) {
                                try {
                                    awaitEachGesture {
                                        val down = awaitFirstDown(
                                            requireUnconsumed = false,
                                            pass = PointerEventPass.Initial,
                                        )
                                        homeRowMagnifier.onFingerDown(down.position.y)
                                        try {
                                            while (true) {
                                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                                val change = event.changes.firstOrNull { it.id == down.id }
                                                    ?: event.changes.firstOrNull()
                                                if (change == null || !change.pressed) break
                                                homeRowMagnifier.onFingerMove(change.position.y)
                                                if (event.changes.none { it.pressed }) break
                                            }
                                        } finally {
                                            homeRowMagnifier.onFingerUp()
                                        }
                                    }
                                } finally {
                                    homeRowMagnifier.reset()
                                }
                            }
                            .pointerInput(homeListState, homeSwipeController) {
                                try {
                                    awaitEachGesture {
                                        awaitFirstDown(
                                            requireUnconsumed = false,
                                            pass = PointerEventPass.Initial,
                                        )
                                        if (modals.openFolderId != null) {
                                            // A folder card is open: the scrim/card owns this gesture.
                                            homeSwipeController.onGestureCancel()
                                        } else {
                                            homeSwipeController.onGestureStart(
                                                isScrollInProgress = homeListState.isScrollInProgress,
                                                canScrollForward = homeListState.canScrollForward,
                                                canScrollBackward = homeListState.canScrollBackward,
                                            )
                                        }
                                        do {
                                            val event = awaitPointerEvent(PointerEventPass.Initial)
                                            if (event.changes.size > 1 ||
                                                event.changes.any { it.changedToUpIgnoreConsumed() && it.isConsumed }
                                            ) {
                                                homeSwipeController.onGestureCancel()
                                            }
                                        } while (event.changes.any { it.pressed })
                                        // Finger up: the rubber band springs back here, not in a
                                        // fling callback, so it also returns when the list had
                                        // nothing to fling. It never blocks the next gesture.
                                        homeRubberBand.release()
                                    }
                                } finally {
                                    homeSwipeController.onGestureCancel()
                                    // A cancelled gesture (the pointer input restarted, the list
                                    // left the screen) must not leave the list shifted: the rows
                                    // would hang half cut under the header until the next touch.
                                    homeRubberBand.release()
                                }
                            }
                            .nestedScroll(homeNestedScroll),
                    ) {
                if (homeEntries.isEmpty()) {
                    item(key = "home_empty_favorites") {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = stringResource(R.string.home_empty_favorites),
                                style = MaterialTheme.typography.bodyMedium.copy(shadow = LocalOverlayText.current.shadow),
                                color = LocalOverlayText.current.textDim,
                                modifier = Modifier.padding(top = 8.dp),
                            )
                            Text(
                                text = stringResource(R.string.home_empty_drawer_hint),
                                style = MaterialTheme.typography.bodySmall.copy(shadow = LocalOverlayText.current.shadow),
                                color = LocalOverlayText.current.textDim,
                                modifier = Modifier.padding(top = 4.dp),
                            )
                        }
                    }
                } else {
                    val rowSwipeDir = if (homePrefs.leftHandMode) {
                        HorizontalSwipeDirection.LEFT
                    } else {
                        HorizontalSwipeDirection.RIGHT
                    }
                    val homeActionInRowSwipeDir = resolveHomeSwipeAction(
                        direction = rowSwipeDir,
                        configured = HomeSwipeAction.fromStorageValue(
                            if (rowSwipeDir == HorizontalSwipeDirection.RIGHT) homePrefs.swipeRightAction
                            else homePrefs.swipeLeftAction,
                        ),
                        leftHandMode = homePrefs.leftHandMode,
                    )
                    // Don't let per-row swipe nudge hijack the user's configured Home horizontal swipe.
                    val allowRowSwipeNudge = homeActionInRowSwipeDir == HomeSwipeAction.None ||
                        homeActionInRowSwipeDir == HomeSwipeAction.Default
                    items(
                        items = homeEntries,
                        key = { it.stableKey },
                        // Rows of the same kind share one reusable slot; without this the list
                        // recreated the composition of every row when the entry types differed.
                        contentType = { it::class },
                    ) { entry ->
                        // One lens slot per row: it remembers where the row was placed, so the
                        // scale follows the finger even while the list scrolls under it.
                        val magnifySlot = remember { HomeRowMagnifySlot() }
                        val magnifyModifier = rememberHomeRowMagnifierModifier(
                            magnifier = homeRowMagnifier,
                            slot = magnifySlot,
                            radiusPx = homeRowMagnifyRadiusPx,
                        )
                        // Notification maps are read through derived state inside the row scope:
                        // a new notification then recomposes only the row whose count changed
                        // instead of the whole Home list.
                        val previewsNow = rememberUpdatedState(notificationPreviews)
                        val inlineNow = rememberUpdatedState(inlineNotifications)
                        val showPreviewsNow = rememberUpdatedState(homePrefs.showNotificationPreviews)
                        when (entry) {
                            is HomeEntry.App -> {
                                val resolved = entry.appInfo
                                val appKey = resolved.appKey
                                val notifCount by remember(appKey) {
                                    derivedStateOf {
                                        if (showPreviewsNow.value) {
                                            previewsNow.value[appKey]?.count ?: 0
                                        } else {
                                            0
                                        }
                                    }
                                }
                                val rowNotifications by remember(appKey) {
                                    derivedStateOf { inlineNow.value[appKey].orEmpty() }
                                }
                                // Stable callbacks: the row keeps skipping on recomposition when
                                // nothing it displays has changed.
                                val onRowClick = remember(appKey, resolved) { { launchApp(resolved, false) } }
                                val onRowLongClick = remember(appKey, resolved) {
                                    {
                                        modals.modalFolderContextId = null
                                        modals.modalApp = resolved
                                    }
                                }
                                val onRowSwipeAction = remember(appKey, resolved) {
                                    {
                                        modals.modalFolderContextId = null
                                        modals.modalApp = resolved
                                    }
                                }
                                val onRowExpandedChange = remember(appKey) {
                                    { open: Boolean ->
                                        expandedFavoriteKeys = if (open) {
                                            expandedFavoriteKeys + appKey
                                        } else {
                                            expandedFavoriteKeys - appKey
                                        }
                                    }
                                }
                                ExpandableAppRow(
                                    app = resolved,
                                    badgeCount = notifCount,
                                    notifications = rowNotifications,
                                    inlineEnabled = homePrefs.inlineNotificationsFavorites,
                                    expanded = appKey in expandedFavoriteKeys,
                                    onExpandedChange = onRowExpandedChange,
                                    actions = inlineNotificationActions,
                                    nowMillis = nowMillis,
                                    showIcon = homePrefs.showFavoriteIcons,
                                    showLabel = homePrefs.showFavoriteLabels,
                                    onClick = onRowClick,
                                    onLongClick = onRowLongClick,
                                    onSwipeAction = if (allowRowSwipeNudge) onRowSwipeAction else null,
                                    swipeDirection = if (homePrefs.leftHandMode) -1f else 1f,
                                    rowVerticalPadding = homeRowPadding,
                                    rowMinHeight = homeTextRowMinHeight,
                                    modifier = magnifyModifier,
                                )
                            }

                            is HomeEntry.Folder -> {
                                val folderNotifCount by remember(entry.id, entry.apps) {
                                    derivedStateOf {
                                        aggregateFolderNotifications(
                                            folderApps = entry.apps,
                                            previews = previewsNow.value,
                                            showPreviews = showPreviewsNow.value,
                                        )
                                    }
                                }
                                // Non-state holder: bounds are read only when the row is tapped,
                                // so scrolling Home never triggers a recomposition per frame.
                                val rowBounds = remember(entry.id) { object { var rect: Rect = Rect.Zero } }
                                val onFolderBounds: (Rect) -> Unit = remember(entry.id) {
                                    { rect -> rowBounds.rect = rect }
                                }
                                val onFolderClick = remember(entry.id) {
                                    { modals.openFolderCard(entry.id, rowBounds.rect) }
                                }
                                val onFolderLongClick = remember(entry.id) { { modals.editingFolderId = entry.id } }
                                val onFolderSwipeAction = remember(entry.id) { { modals.editingFolderId = entry.id } }
                                FolderRow(
                                    folder = entry,
                                    notificationCount = folderNotifCount,
                                    showIcon = homePrefs.showFavoriteIcons,
                                    showLabel = homePrefs.showFavoriteLabels,
                                    iconStyle = homePrefs.resolvedFolderIconStyle,
                                    onBounds = onFolderBounds,
                                    onClick = onFolderClick,
                                    onLongClick = onFolderLongClick,
                                    onSwipeAction = if (allowRowSwipeNudge) onFolderSwipeAction else null,
                                    swipeDirection = if (homePrefs.leftHandMode) -1f else 1f,
                                    rowVerticalPadding = homeRowPadding,
                                    rowMinHeight = homeTextRowMinHeight,
                                    rowSpacingExtra = homePrefs.homeRowSpacingDp,
                                    modifier = magnifyModifier,
                                )
                            }

                            is HomeEntry.Shortcut -> {
                                val unavailableText = stringResource(R.string.shortcut_unavailable)
                                val onShortcutClick = remember(entry, unavailableText) {
                                    {
                                        if (!viewModel.launchHomeShortcut(entry)) {
                                            context.showToast(
                                                entry.disabledMessage ?: unavailableText
                                            )
                                        }
                                    }
                                }
                                val onShortcutLongClick = remember(entry) { { modals.modalShortcut = entry } }
                                val onShortcutSwipeAction = remember(entry) { { modals.modalShortcut = entry } }
                                HomeShortcutRow(
                                    entry = entry,
                                    showIcon = homePrefs.showFavoriteIcons,
                                    showLabel = homePrefs.showFavoriteLabels,
                                    onClick = onShortcutClick,
                                    onLongClick = onShortcutLongClick,
                                    onSwipeAction = if (allowRowSwipeNudge) onShortcutSwipeAction else null,
                                    swipeDirection = if (homePrefs.leftHandMode) -1f else 1f,
                                    rowVerticalPadding = homeRowPadding,
                                    rowMinHeight = homeTextRowMinHeight,
                                    modifier = magnifyModifier,
                                )
                            }
                        }
                    }
                }
                    }
                    }
                }
            }

            if (hasBottomOverlay) {
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        // The node's own size: it already carries the navigation bar inset and the
                        // 18 dp paddings of the overlay, so it is the exact distance from the
                        // bottom of the screen to the first visible overlay pixel. Measuring the
                        // content alone (as onSizeChanged inside the paddings did) leaves the row
                        // under the bar, measuring it twice pushes the row too far up.
                        .onGloballyPositioned { bottomOverlayHeightPx = it.size.height }
                        .navigationBarsPadding()
                        .padding(vertical = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (showChipsInBottomBar) {
                        chipsRow(PaddingValues(horizontal = 24.dp))
                    }

                    AnimatedVisibility(
                        visible = showMedia,
                        enter = fadeIn(tween(180)) + slideInVertically(tween(200)) { it / 3 },
                        exit = fadeOut(tween(150)) + slideOutVertically(tween(180)) { it / 3 },
                        modifier = Modifier.padding(horizontal = 24.dp),
                    ) {
                        val activeMedia = mediaState ?: lastMediaState
                        if (activeMedia != null) {
                            MediaPlayerWidget(
                                state = activeMedia,
                                onPrevious = { viewModel.skipMediaPrevious() },
                                onTogglePlayPause = { viewModel.toggleMediaPlayPause() },
                                onNext = { viewModel.skipMediaNext() },
                                onOpenApp = { viewModel.openMediaApp(context) },
                            )
                        }
                    }

                    when (bottomBarMode) {
                        BottomBarMode.SEARCH -> HomeSearchBar(
                            onSearchClick = { viewModel.openSearch() },
                            onVoiceClick = { context.openGeminiVoice() },
                            modifier = Modifier.padding(horizontal = 24.dp),
                        )
                        BottomBarMode.GEMINI -> GeminiBar(
                            onAskClick = { context.openGeminiText() },
                            onVoiceClick = { context.openGeminiVoice() },
                            onLiveClick = { context.openGeminiApp() },
                            modifier = Modifier.padding(horizontal = 24.dp),
                        )
                        BottomBarMode.NONE -> Unit
                    }
                }
            }
        }
            // 4. Niagara Button: floating round button in the bottom-right corner.
            if (homePrefs.niagaraButtonEnabled) {
                val niagaraTapApp = remember(allApps, homePrefs.niagaraButtonAppKey) {
                    homePrefs.niagaraButtonAppKey?.let { key -> allApps.firstOrNull { it.appKey == key } }
                }
                val niagaraSwipeApp = remember(allApps, homePrefs.niagaraButtonSwipeAppKey) {
                    homePrefs.niagaraButtonSwipeAppKey?.let { key -> allApps.firstOrNull { it.appKey == key } }
                }
                val niagaraTapUrl = homePrefs.niagaraButtonUrl
                val niagaraSwipeUrl = homePrefs.niagaraButtonSwipeUrl
                val hasTapTarget = niagaraTapApp != null || niagaraTapUrl != null
                val hasSwipeTarget = niagaraSwipeApp != null || niagaraSwipeUrl != null
                if (hasTapTarget || hasSwipeTarget) {
                    // Clears the media widget, the quick chips and the bottom bar, like the list does.
                    val showChipsAtBottom = homePrefs.showQuickChips &&
                        resolvedQuickChips.isNotEmpty() &&
                        QuickChipsPosition.fromId(homePrefs.quickChipsPosition) == QuickChipsPosition.BOTTOM
                    val niagaraButtonBottomPad = 20.dp +
                        (if (homePrefs.showMediaWidget && mediaState != null) 84.dp else 0.dp) +
                        (if (showChipsAtBottom) 48.dp else 0.dp) +
                        (if (bottomBarMode != BottomBarMode.NONE) 68.dp else 0.dp)
                    // Opens one bound target: a link when set, otherwise the app; false when neither.
                    val openTarget: (AppInfo?, String?) -> Boolean = { app, url ->
                        when {
                            url != null -> context.openUrl(url)
                            app != null -> {
                                launchApp(app, false)
                                true
                            }
                            else -> false
                        }
                    }
                    NiagaraButton(
                        primaryApp = niagaraTapApp,
                        swipeApp = niagaraSwipeApp,
                        primaryUrl = niagaraTapUrl,
                        swipeUrl = niagaraSwipeUrl,
                        primaryUrlLabel = niagaraTapUrl?.let {
                            buttonUrlLabel(it, homePrefs.niagaraButtonUrlLabel)
                        },
                        onTap = {
                            val opened = if (hasTapTarget) {
                                openTarget(niagaraTapApp, niagaraTapUrl)
                            } else {
                                openTarget(niagaraSwipeApp, niagaraSwipeUrl)
                            }
                            if (!opened) context.showToast(resources.getString(R.string.app_not_found))
                        },
                        onSwipeUp = {
                            val opened = if (hasSwipeTarget) {
                                openTarget(niagaraSwipeApp, niagaraSwipeUrl)
                            } else {
                                openTarget(niagaraTapApp, niagaraTapUrl)
                            }
                            if (!opened) context.showToast(resources.getString(R.string.app_not_found))
                        },
                        contentDescription = stringResource(R.string.niagara_button_cd),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .navigationBarsPadding()
                            .offset(
                                x = homePrefs.niagaraButtonOffsetXDp.dp,
                                y = homePrefs.niagaraButtonOffsetYDp.dp,
                            )
                            .padding(end = 20.dp, bottom = niagaraButtonBottomPad),
                    )
                }
            }
        }

        // 2. Alphabet Scrubbing & Scrollable A-Z List Overlay
        val isAlphabetActive = uiMode is HomeUiMode.AlphabetScrubbing || uiMode is HomeUiMode.AlphabetBrowse
        val isAlphabetVisible = uiMode is HomeUiMode.AlphabetBrowse ||
            (uiMode is HomeUiMode.AlphabetScrubbing && (uiMode as HomeUiMode.AlphabetScrubbing).entry != RailEntry.Favorites)
        var lastAlphabetMode by remember { mutableStateOf<HomeUiMode>(HomeUiMode.AlphabetBrowse()) }
        if (isAlphabetVisible) {
            lastAlphabetMode = uiMode
        }
        AnimatedVisibility(
            visible = isAlphabetVisible,
            enter = fadeIn(tween(180, easing = FastOutSlowInEasing)) +
                scaleIn(tween(210, easing = FastOutSlowInEasing), initialScale = 0.96f),
            exit = fadeOut(tween(180, easing = FastOutSlowInEasing)) +
                scaleOut(tween(200, easing = FastOutSlowInEasing), targetScale = 0.96f),
        ) {
            AreaTextScale(homePrefs.drawerTextScale) {
                AlphabetOverlay(
                    mode = if (isAlphabetVisible) uiMode else lastAlphabetMode,
                    isActive = isAlphabetActive,
                    appIndex = appIndex,
                    leftHandMode = railVisibility.activeSide == RailSide.LEFT,
                    notificationPreviews = notificationPreviews,
                    showNotificationBadges = homePrefs.showNotificationPreviews,
                    inlineNotifications = inlineNotifications,
                    inlineNotificationsEnabled = homePrefs.inlineNotificationsAppList,
                    inlineNotificationActions = inlineNotificationActions,
                    nowMillis = nowMillis,
                    onAppClick = { launchApp(it, false) },
                    onAppLongClick = { modals.modalApp = it },
                    onOpenRecentInstalls = { viewModel.openRecentInstalls() },
                    onOpenSettings = {
                        viewModel.returnHome()
                        onNavigateToSettings()
                    },
                    onReturnHome = { viewModel.returnHome() },
                    onOpenSearch = { viewModel.openSearch() },
                    onSetPrivateSpaceLocked = { locked -> viewModel.setPrivateSpaceLocked(locked) },
                    onOpenPrivateSpaceSettings = remember(context, viewModel) {
                        { context.startSystemIntentSender(viewModel.privateSpaceSettingsIntent()) }
                    },
                )
            }
        }

        // 3. GPU-Driven Wave Alphabet Rail (optionally visible on Home, always touchable on edge)
        if (uiMode !is HomeUiMode.Search &&
            uiMode !is HomeUiMode.RecentInstalls &&
            uiMode !is HomeUiMode.Timeline &&
            uiMode !is HomeUiMode.NotificationHub
        ) {
            val isScrubbing = uiMode is HomeUiMode.AlphabetScrubbing
            val isAlphabetBrowse = uiMode is HomeUiMode.AlphabetBrowse
            val activeEntry = (uiMode as? HomeUiMode.AlphabetScrubbing)?.entry
            val currentRailEntry = when (val mode = uiMode) {
                HomeUiMode.Home -> RailEntry.Favorites
                is HomeUiMode.AlphabetScrubbing -> mode.entry
                is HomeUiMode.AlphabetBrowse -> when {
                    mode.scrollToLauncherFooter -> RailEntry.Launcher
                    mode.scrollToWorkSection && appIndex.workHeaderRowIndex != null -> RailEntry.Work
                    mode.scrollToPrivateSection && appIndex.privateHeaderRowIndex != null -> RailEntry.Private
                    mode.targetSection != null -> RailEntry.Letter(mode.targetSection)
                    else -> appIndex.railEntries.firstOrNull {
                        it is RailEntry.Letter || it is RailEntry.Work || it is RailEntry.Private
                    }
                        ?: RailEntry.Favorites
                }
                else -> null
            }
            val restingAlpha = if (!isAlphabetBrowse && !isScrubbing) 0.58f else 0.78f

            if (!homePrefs.alphabetOnBothSides) {
                val isSingleVisible = railVisibility.leftVisible || railVisibility.rightVisible
                NiagaraWaveRail(
                    entries = appIndex.railEntries,
                    isVisible = isSingleVisible,
                    isScrubbing = isScrubbing,
                    activeEntry = activeEntry,
                    leftHandMode = homePrefs.leftHandMode,
                    onScrubStart = { viewModel.startScrubbing(it) },
                    onScrubMove = { viewModel.updateScrubbing(it) },
                    onScrubEnd = { viewModel.endScrubbing() },
                    allowSystemBackGesture = isAlphabetBrowse,
                    restingAlpha = restingAlpha,
                    isOnHome = isHomeUiMode,
                    restingPositionPercent = homePrefs.alphabetRailPositionPercent,
                    currentEntry = currentRailEntry,
                    onAccessibilitySelect = { viewModel.jumpToRailEntry(it) },
                    railHaptics = railHaptics,
                    modifier = Modifier
                        .align(if (homePrefs.leftHandMode) Alignment.CenterStart else Alignment.CenterEnd),
                )
            } else {
                NiagaraWaveRail(
                    entries = appIndex.railEntries,
                    isVisible = railVisibility.leftVisible,
                    isScrubbing = railVisibility.leftScrubbing,
                    activeEntry = if (railVisibility.leftScrubbing) activeEntry else null,
                    leftHandMode = true,
                    onScrubStart = { entry ->
                        activeScrubSide = RailSide.LEFT
                        viewModel.startScrubbing(entry)
                    },
                    onScrubMove = { entry ->
                        if (activeScrubSide == RailSide.LEFT) {
                            viewModel.updateScrubbing(entry)
                        }
                    },
                    onScrubEnd = {
                        if (activeScrubSide == RailSide.LEFT) {
                            viewModel.endScrubbing()
                        }
                    },
                    allowSystemBackGesture = isAlphabetBrowse,
                    restingAlpha = restingAlpha,
                    isOnHome = isHomeUiMode,
                    restingPositionPercent = homePrefs.alphabetRailPositionPercent,
                    currentEntry = currentRailEntry,
                    exposeSemantics = railVisibility.activeSide == RailSide.LEFT,
                    onAccessibilitySelect = { viewModel.jumpToRailEntry(it) },
                    railHaptics = railHaptics,
                    modifier = Modifier.align(Alignment.CenterStart),
                )
                NiagaraWaveRail(
                    entries = appIndex.railEntries,
                    isVisible = railVisibility.rightVisible,
                    isScrubbing = railVisibility.rightScrubbing,
                    activeEntry = if (railVisibility.rightScrubbing) activeEntry else null,
                    leftHandMode = false,
                    onScrubStart = { entry ->
                        activeScrubSide = RailSide.RIGHT
                        viewModel.startScrubbing(entry)
                    },
                    onScrubMove = { entry ->
                        if (activeScrubSide == RailSide.RIGHT) {
                            viewModel.updateScrubbing(entry)
                        }
                    },
                    onScrubEnd = {
                        if (activeScrubSide == RailSide.RIGHT) {
                            viewModel.endScrubbing()
                        }
                    },
                    allowSystemBackGesture = isAlphabetBrowse,
                    restingAlpha = restingAlpha,
                    isOnHome = isHomeUiMode,
                    restingPositionPercent = homePrefs.alphabetRailPositionPercent,
                    currentEntry = currentRailEntry,
                    exposeSemantics = railVisibility.activeSide == RailSide.RIGHT,
                    onAccessibilitySelect = { viewModel.jumpToRailEntry(it) },
                    railHaptics = railHaptics,
                    modifier = Modifier.align(Alignment.CenterEnd),
                )
            }
        }

        // 4. Recent Installs Overlay
        AnimatedVisibility(
            visible = uiMode is HomeUiMode.RecentInstalls,
            enter = fadeIn(tween(200, easing = FastOutSlowInEasing)) +
                scaleIn(tween(220, easing = FastOutSlowInEasing), initialScale = 0.96f),
            exit = fadeOut(tween(160, easing = FastOutSlowInEasing)) +
                scaleOut(tween(180, easing = FastOutSlowInEasing), targetScale = 0.96f),
        ) {
            // Dark-scrim overlay: keep the white wallpaper text even on light wallpapers.
            CompositionLocalProvider(
                LocalOverlayText provides WallpaperOverlayText,
                LocalInvertOutlineIcons provides false,
            ) {
                AreaTextScale(homePrefs.drawerTextScale) {
                    RecentInstallsOverlay(
                        recentApps = appIndex.recentInstalls,
                        onAppClick = { launchApp(it, false) },
                        onAppLongClick = { modals.modalApp = it },
                        onBack = { viewModel.closeRecentInstalls() },
                    )
                }
            }
        }

        // 5. Search Overlay
        AnimatedVisibility(
            visible = uiMode is HomeUiMode.Search,
            enter = fadeIn(tween(220, easing = FastOutSlowInEasing)) +
                slideInVertically(tween(240, easing = FastOutSlowInEasing)) { it / 12 } +
                scaleIn(tween(240, easing = FastOutSlowInEasing), initialScale = 0.96f),
            exit = fadeOut(tween(180, easing = FastOutSlowInEasing)) +
                slideOutVertically(tween(200, easing = FastOutSlowInEasing)) { it / 14 } +
                scaleOut(tween(200, easing = FastOutSlowInEasing), targetScale = 0.96f),
        ) {
            // Dark-scrim overlay: keep the white wallpaper text even on light wallpapers.
            CompositionLocalProvider(
                LocalOverlayText provides WallpaperOverlayText,
                LocalInvertOutlineIcons provides false,
            ) {
                AreaTextScale(homePrefs.drawerTextScale) {
                    HomeSearchLayer(
                        viewModel = viewModel,
                        hiddenAppKeys = hiddenAppKeys,
                        webSearchEngine = webSearchEngine,
                        onLaunchApp = { launchApp(it, true) },
                        onAppLongClick = { modals.modalApp = it },
                    )
                }
            }
        }

        // 5b. Timeline Overlay
        AnimatedVisibility(
            visible = uiMode is HomeUiMode.Timeline,
            enter = fadeIn(tween(200, easing = FastOutSlowInEasing)) +
                scaleIn(tween(220, easing = FastOutSlowInEasing), initialScale = 0.96f),
            exit = fadeOut(tween(160, easing = FastOutSlowInEasing)) +
                scaleOut(tween(180, easing = FastOutSlowInEasing), targetScale = 0.96f),
        ) {
            // Dark-scrim overlay: keep the white wallpaper text even on light wallpapers.
            CompositionLocalProvider(
                LocalOverlayText provides WallpaperOverlayText,
                LocalInvertOutlineIcons provides false,
            ) {
                HomeTimelineLayer(
                    viewModel = viewModel,
                    todoTasks = todoTasks,
                    calendarEvents = calendarEvents,
                    nowMillis = nowMillis,
                    onAddTask = { dayMillis -> modals.openNewTodo(dayMillis, EditorEntryKind.EVENT) },
                    onEditTask = { task -> modals.openEditTodo(task) },
                )
            }
        }

        // 5c. Notification Hub Overlay
        AnimatedVisibility(
            visible = uiMode is HomeUiMode.NotificationHub,
            enter = fadeIn(tween(200, easing = FastOutSlowInEasing)) +
                scaleIn(tween(220, easing = FastOutSlowInEasing), initialScale = 0.96f),
            exit = fadeOut(tween(160, easing = FastOutSlowInEasing)) +
                scaleOut(tween(180, easing = FastOutSlowInEasing), targetScale = 0.96f),
        ) {
            // Dark-scrim overlay: keep the white wallpaper text even on light wallpapers.
            CompositionLocalProvider(
                LocalOverlayText provides WallpaperOverlayText,
                LocalInvertOutlineIcons provides false,
            ) {
                NotificationHubOverlay(
                    notifications = hubNotifications,
                    mutedPackages = homePrefs.mutedHubPackages,
                    allApps = allApps,
                    onOpenNotificationApp = openNotificationApp,
                    onDismissNotification = { key -> viewModel.dismissHubNotification(key) },
                    onClearAll = { viewModel.dismissAllHubNotifications() },
                    onMutePackage = { pkg, appLabel ->
                        viewModel.setHubPackageMuted(pkg, muted = true)
                        context.showToast(resources.getString(R.string.hub_mute_toast, appLabel))
                    },
                    onUnmutePackage = { pkg -> viewModel.setHubPackageMuted(pkg, muted = false) },
                    onClose = { viewModel.returnHome() },
                )
            }
        }

        HomeModalsHost(
            modals = modals,
            viewModel = viewModel,
            homeEntries = homeEntries,
            folders = folders,
            folderAppsByFolderId = folderAppsByFolderId,
            folderIdsByAppKey = folderIdsByAppKey,
            favoriteKeys = favoriteKeys,
            hiddenAppKeys = hiddenAppKeys,
            homeShortcutKeys = homeShortcutKeys,
            homePrefs = homePrefs,
            allApps = allApps,
            activeIconPackKey = activeIconPackKey,
            notificationPreviews = notificationPreviews,
            inlineNotifications = inlineNotifications,
            inlineNotificationActions = inlineNotificationActions,
            nowMillis = nowMillis,
            onLaunchApp = launchApp,
        )
        }
    }
}
