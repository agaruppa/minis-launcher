package io.github.agaruppa.minislauncher.ui.home

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.agaruppa.minislauncher.LocalShortcutActionController
import io.github.agaruppa.minislauncher.LocalWidgetActionController
import io.github.agaruppa.minislauncher.R
import io.github.agaruppa.minislauncher.data.calendar.CalendarEvent
import io.github.agaruppa.minislauncher.data.model.AppInfo
import io.github.agaruppa.minislauncher.data.model.FolderApp
import io.github.agaruppa.minislauncher.data.model.HomeEntry
import io.github.agaruppa.minislauncher.data.model.HomeFolder
import io.github.agaruppa.minislauncher.data.model.TodoTask
import io.github.agaruppa.minislauncher.data.model.WidgetCarouselHeight
import io.github.agaruppa.minislauncher.data.notification.AppNotificationPreview
import io.github.agaruppa.minislauncher.data.notification.HubNotificationItem
import io.github.agaruppa.minislauncher.data.repository.HomePrefs
import io.github.agaruppa.minislauncher.data.widget.WidgetProviderItem
import io.github.agaruppa.minislauncher.service.ScreenLockAccessibilityService
import io.github.agaruppa.minislauncher.ui.components.AccessibilityDisclosureDialog
import io.github.agaruppa.minislauncher.ui.components.RecentsUnavailableDialog
import io.github.agaruppa.minislauncher.ui.components.AppActionModal
import io.github.agaruppa.minislauncher.ui.components.ChangeIconSheet
import io.github.agaruppa.minislauncher.ui.components.InWindowBottomSheet
import io.github.agaruppa.minislauncher.ui.components.InlineNotificationActions
import io.github.agaruppa.minislauncher.ui.components.LocalIconPackKey
import io.github.agaruppa.minislauncher.ui.components.NiagaraBottomSheet
import io.github.agaruppa.minislauncher.ui.components.RenameAppSheet
import io.github.agaruppa.minislauncher.ui.components.ShortcutActionModal
import io.github.agaruppa.minislauncher.util.WebSearchEngine
import io.github.agaruppa.minislauncher.util.insertCalendarEvent
import io.github.agaruppa.minislauncher.util.openAppInfo
import io.github.agaruppa.minislauncher.util.openCalendarEvent
import io.github.agaruppa.minislauncher.util.openSearch
import io.github.agaruppa.minislauncher.util.showToast
import io.github.agaruppa.minislauncher.util.uninstallApp

@Stable
internal class HomeModalState {
    var modalApp by mutableStateOf<AppInfo?>(null)
    var modalFolderContextId by mutableStateOf<Long?>(null)
    var modalShortcut by mutableStateOf<HomeEntry.Shortcut?>(null)
    var openFolderId by mutableStateOf<Long?>(null)
    /** Bounds of the tapped Home folder row (window coordinates); anchors the folder card. */
    var folderCardAnchor by mutableStateOf<Rect?>(null)
    /** True while the open folder card is in edit-in-place mode. */
    var folderCardEditing by mutableStateOf(false)
    var editingFolderId by mutableStateOf<Long?>(null)
    var addToFolderApp by mutableStateOf<AppInfo?>(null)
    var renameApp by mutableStateOf<AppInfo?>(null)
    var changeIconApp by mutableStateOf<AppInfo?>(null)
    var showTodoEditor by mutableStateOf(false)
    var editingTodoTask by mutableStateOf<TodoTask?>(null)
    var todoInitialDayMillis by mutableStateOf<Long?>(null)
    var todoEditorInitialKind by mutableStateOf(EditorEntryKind.TODO)
    var showEditQuickChips by mutableStateOf(false)
    var showEditWidgets by mutableStateOf(false)
    var showAccessibilityDisclosure by mutableStateOf(false)
    /** Swipe up asked for Recents while the accessibility service is off. */
    var showRecentsUnavailable by mutableStateOf(false)
    /** Set by "Cancel": the explanation is not shown again until the launcher restarts. */
    var recentsUnavailableDismissed by mutableStateOf(false)

    fun openNewTodo(
        dayMillis: Long? = null,
        initialKind: EditorEntryKind = EditorEntryKind.TODO,
    ) {
        editingTodoTask = null
        todoInitialDayMillis = dayMillis
        todoEditorInitialKind = initialKind
        showTodoEditor = true
    }

    /** Opens the anchored folder card for [folderId], attached to the tapped row [anchor]. */
    fun openFolderCard(folderId: Long, anchor: Rect?) {
        openFolderId = folderId
        folderCardAnchor = anchor
        folderCardEditing = false
    }

    /** Closes the anchored folder card and forgets its anchor and edit mode. */
    fun closeFolderCard() {
        openFolderId = null
        folderCardAnchor = null
        folderCardEditing = false
    }

    fun openEditTodo(task: TodoTask) {
        editingTodoTask = task
        todoInitialDayMillis = null
        todoEditorInitialKind = EditorEntryKind.TODO
        showTodoEditor = true
    }

    fun dismissAll() {
        modalApp = null
        modalFolderContextId = null
        modalShortcut = null
        closeFolderCard()
        editingFolderId = null
        addToFolderApp = null
        renameApp = null
        changeIconApp = null
        showTodoEditor = false
        editingTodoTask = null
        todoInitialDayMillis = null
        showEditQuickChips = false
        showEditWidgets = false
        showAccessibilityDisclosure = false
        showRecentsUnavailable = false
    }
}

@Composable
internal fun rememberHomeModalState(): HomeModalState = remember { HomeModalState() }

@Composable
internal fun BoxScope.HomeModalsHost(
    modals: HomeModalState,
    viewModel: HomeViewModel,
    homeEntries: List<HomeEntry>,
    folders: List<HomeFolder>,
    folderAppsByFolderId: Map<Long, List<FolderApp>>,
    folderIdsByAppKey: Map<String, Set<Long>>,
    favoriteKeys: Set<String>,
    hiddenAppKeys: Set<String>,
    homeShortcutKeys: Set<String>,
    homePrefs: HomePrefs,
    allApps: List<AppInfo>,
    activeIconPackKey: String?,
    notificationPreviews: Map<String, AppNotificationPreview>,
    inlineNotifications: Map<String, List<HubNotificationItem>>,
    inlineNotificationActions: InlineNotificationActions,
    nowMillis: Long,
    onLaunchApp: (AppInfo, Boolean) -> Unit,
) {
    val context = LocalContext.current
    val widgetController = LocalWidgetActionController.current
    val shortcutController = LocalShortcutActionController.current

    var widgetProviders by remember { mutableStateOf<List<WidgetProviderItem>>(emptyList()) }
    var widgetPrivateProfileSerials by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var isLoadingWidgetProviders by remember { mutableStateOf(false) }

    LaunchedEffect(modals.showEditWidgets) {
        if (modals.showEditWidgets) {
            isLoadingWidgetProviders = true
            widgetPrivateProfileSerials = viewModel.loadPrivateProfileSerials()
            widgetProviders = viewModel.loadWidgetProviders()
            isLoadingWidgetProviders = false
        }
    }

    // 5b. Anchored Home Folder Card (in place of the tapped folder row). Declared before
    // the app action modal so long-press menus ("Remove from folder") draw above the card.
    val activePopupFolder = modals.openFolderId?.let { id ->
        homeEntries.filterIsInstance<HomeEntry.Folder>().firstOrNull { it.id == id }
    }
    LaunchedEffect(modals.openFolderId, activePopupFolder) {
        if (modals.openFolderId != null && activePopupFolder == null) {
            modals.closeFolderCard()
        }
    }
    val cardFolderFallbackName = stringResource(R.string.folder_default_name)
    FolderCardOverlay(
        item = activePopupFolder,
        anchor = modals.folderCardAnchor,
        onDismiss = { modals.closeFolderCard() },
        sideInset = homePrefs.folderCardSideInsetDp.dp,
    ) { shownFolder ->
        CompositionLocalProvider(LocalIconPackKey provides activeIconPackKey) {
            key(shownFolder.id) {
                FolderPopupSheet(
                    folder = shownFolder,
                    folderApps = folderAppsByFolderId[shownFolder.id].orEmpty(),
                    editing = modals.folderCardEditing,
                    notificationPreviews = notificationPreviews,
                    showNotificationPreviews = homePrefs.showNotificationPreviews,
                    inlineNotifications = inlineNotifications,
                    inlineEnabled = homePrefs.inlineNotificationsFolders,
                    nowMillis = nowMillis,
                    inlineActions = remember(inlineNotificationActions) {
                        InlineNotificationActions(
                            onOpen = { item ->
                                modals.closeFolderCard()
                                inlineNotificationActions.onOpen(item)
                            },
                            onDismiss = inlineNotificationActions.onDismiss,
                            onClearApp = inlineNotificationActions.onClearApp,
                        )
                    },
                    allApps = allApps,
                    swipeDirection = if (homePrefs.leftHandMode) -1f else 1f,
                    onAppClick = { app ->
                        modals.closeFolderCard()
                        onLaunchApp(app, false)
                    },
                    onAppLongClick = { app ->
                        modals.modalFolderContextId = shownFolder.id
                        modals.modalApp = app
                    },
                    onToggleEdit = { modals.folderCardEditing = !modals.folderCardEditing },
                    onRename = { name ->
                        viewModel.renameFolder(shownFolder.id, name, cardFolderFallbackName)
                    },
                    onReorder = { keys -> viewModel.reorderFolderApps(shownFolder.id, keys) },
                    onRemoveApp = { item -> viewModel.removeFolderApp(shownFolder.id, item) },
                    onAppsPicked = { selectedKeys ->
                        val current = folderAppsByFolderId[shownFolder.id].orEmpty()
                        val currentKeys = current.mapTo(HashSet()) { it.appKey }
                        val appsByKey = allApps.associateBy { it.appKey }
                        selectedKeys
                            .filter { it !in currentKeys }
                            .forEach { key ->
                                appsByKey[key]?.let { app ->
                                    viewModel.toggleAppInFolder(app, shownFolder.id)
                                }
                            }
                        current
                            .filter { it.appKey !in selectedKeys }
                            .forEach { item -> viewModel.removeFolderApp(shownFolder.id, item) }
                    },
                    onUngroup = {
                        viewModel.ungroupFolder(shownFolder.id)
                        modals.closeFolderCard()
                    },
                    onDelete = {
                        viewModel.deleteFolder(shownFolder.id)
                        modals.closeFolderCard()
                    },
                    onDismiss = { modals.closeFolderCard() },
                )
            }
        }
    }

    // 6. Shared Niagara-Style 3-Action App Modal
    val activeModalApp = modals.modalApp
    if (activeModalApp != null) {
        val activeContextFolderId = modals.modalFolderContextId
        AppActionModal(
            app = activeModalApp,
            isFavorite = activeModalApp.appKey in favoriteKeys,
            onToggleFavorite = { viewModel.toggleFavorite(activeModalApp) },
            isHidden = activeModalApp.appKey in hiddenAppKeys,
            onToggleHidden = {
                viewModel.setAppHidden(
                    app = activeModalApp,
                    hidden = activeModalApp.appKey !in hiddenAppKeys,
                )
            },
            onAddToFolder = if (!activeModalApp.isPrivateSpace) {
                { modals.addToFolderApp = activeModalApp }
            } else {
                null
            },
            onRename = if (!activeModalApp.isPrivateSpace) {
                { modals.renameApp = activeModalApp }
            } else {
                null
            },
            onChangeIcon = if (!activeModalApp.isPrivateSpace) {
                { modals.changeIconApp = activeModalApp }
            } else {
                null
            },
            homeShortcutKeys = homeShortcutKeys,
            onToggleShortcutOnHome = if (!activeModalApp.isPrivateSpace) {
                { shortcut -> viewModel.toggleShortcutOnHome(activeModalApp, shortcut.shortcutInfo) }
            } else {
                null
            },
            onCreateShortcut = if (!activeModalApp.isPrivateSpace && shortcutController != null) {
                { item -> shortcutController.createShortcut(item) }
            } else {
                null
            },
            onRemoveFromFolder = if (activeContextFolderId != null && !activeModalApp.isPrivateSpace) {
                { viewModel.removeAppFromFolder(activeContextFolderId, activeModalApp) }
            } else {
                null
            },
            onAppInfo = {
                context.openAppInfo(
                    packageName = activeModalApp.packageName,
                    activityClassName = activeModalApp.activityClassName,
                    userHandle = activeModalApp.userHandle,
                )
            },
            onUninstall = {
                context.uninstallApp(
                    packageName = activeModalApp.packageName,
                    userHandle = activeModalApp.userHandle,
                )
            },
            onDismiss = {
                modals.modalApp = null
                modals.modalFolderContextId = null
            },
        )
    }

    // 6a. Home shortcut long-press menu
    val activeModalShortcut = modals.modalShortcut
    if (activeModalShortcut != null) {
        ShortcutActionModal(
            entry = activeModalShortcut,
            onRemoveFromHome = { viewModel.removeHomeShortcut(activeModalShortcut.shortcut) },
            onOpenApp = { onLaunchApp(activeModalShortcut.app, false) },
            onAppInfo = {
                context.openAppInfo(
                    packageName = activeModalShortcut.app.packageName,
                    activityClassName = activeModalShortcut.app.activityClassName,
                    userHandle = activeModalShortcut.app.userHandle,
                )
            },
            onDismiss = { modals.modalShortcut = null },
        )
    }

    // 6c. Edit Folder Sheet
    val activeEditingFolder = modals.editingFolderId?.let { id ->
        folders.firstOrNull { it.id == id }
    }
    LaunchedEffect(modals.editingFolderId, activeEditingFolder) {
        if (modals.editingFolderId != null && activeEditingFolder == null) {
            modals.editingFolderId = null
        }
    }
    if (activeEditingFolder != null) {
        val folderFallbackName = stringResource(R.string.folder_default_name)
        val rawFolderApps = folderAppsByFolderId[activeEditingFolder.id].orEmpty()
        NiagaraBottomSheet(
            onDismiss = { modals.editingFolderId = null },
            sheetGesturesEnabled = false,
        ) {
            CompositionLocalProvider(LocalIconPackKey provides activeIconPackKey) {
                key(activeEditingFolder.id) {
                    EditFolderSheet(
                        isNewFolder = false,
                        initialName = activeEditingFolder.name,
                        initialApps = rawFolderApps,
                        allApps = allApps,
                        onSave = { name, apps ->
                            viewModel.updateFolder(
                                folderId = activeEditingFolder.id,
                                name = name,
                                apps = apps,
                                fallbackName = folderFallbackName,
                            )
                            modals.editingFolderId = null
                        },
                        onUngroup = {
                            viewModel.ungroupFolder(activeEditingFolder.id)
                            modals.editingFolderId = null
                        },
                        onDelete = {
                            viewModel.deleteFolder(activeEditingFolder.id)
                            modals.editingFolderId = null
                        },
                        onDismiss = { modals.editingFolderId = null },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }

    // 6c'. Rename App Sheet
    val activeRenameApp = modals.renameApp
    if (activeRenameApp != null) {
        RenameAppSheet(
            app = activeRenameApp,
            onSave = { label -> viewModel.setCustomAppLabel(activeRenameApp, label) },
            onDismiss = { modals.renameApp = null },
        )
    }

    // 6c''. Change Icon Sheet
    val activeChangeIconApp = modals.changeIconApp
    if (activeChangeIconApp != null) {
        ChangeIconSheet(
            app = activeChangeIconApp,
            iconPackKey = activeIconPackKey,
            onPick = { choice -> viewModel.setCustomAppIcon(activeChangeIconApp, choice) },
            onDismiss = { modals.changeIconApp = null },
        )
    }

    // 6d. Add App to Folder Sheet
    val activeAddToFolderApp = modals.addToFolderApp
    if (activeAddToFolderApp != null) {
        val folderFallbackName = stringResource(R.string.folder_default_name)
        val folderAppCounts = remember(folderAppsByFolderId) {
            folderAppsByFolderId.mapValues { it.value.size }
        }
        NiagaraBottomSheet(onDismiss = { modals.addToFolderApp = null }) {
            CompositionLocalProvider(LocalIconPackKey provides activeIconPackKey) {
                AddToFolderSheet(
                    app = activeAddToFolderApp,
                    folders = folders,
                    memberFolderIds = folderIdsByAppKey[activeAddToFolderApp.appKey].orEmpty(),
                    folderAppCounts = folderAppCounts,
                    onToggleFolder = { folderId ->
                        viewModel.toggleAppInFolder(activeAddToFolderApp, folderId)
                    },
                    onCreateFolderWithApp = { name ->
                        viewModel.createFolder(
                            name = name,
                            initialApps = listOf(activeAddToFolderApp),
                            fallbackName = folderFallbackName,
                        )
                        modals.addToFolderApp = null
                    },
                    onDismiss = { modals.addToFolderApp = null },
                )
            }
        }
    }

    // 7. Event / To-Do Editor Bottom Sheet
    if (modals.showTodoEditor) {
        NiagaraBottomSheet(onDismiss = { modals.showTodoEditor = false }) {
            TodoEditorSheet(
                existingTask = modals.editingTodoTask,
                initialDayMillis = modals.todoInitialDayMillis,
                initialKind = modals.todoEditorInitialKind,
                onSaveNew = { rawText, scheduledAt, allDay ->
                    viewModel.addTodoTask(
                        rawInput = rawText,
                        scheduledAt = scheduledAt,
                        allDay = allDay,
                    )
                },
                onUpdateExisting = { updated -> viewModel.updateTodoTask(updated) },
                onDeleteExisting = { id -> viewModel.deleteTodoTask(id) },
                onOpenGoogleCalendarInsert = { startMillis, endMillis, allDay, title ->
                    context.insertCalendarEvent(
                        startMillis = startMillis,
                        endMillis = endMillis,
                        allDay = allDay,
                        title = title,
                    )
                },
                onDismiss = { modals.showTodoEditor = false },
            )
        }
    }

    // 8. Customize Quick Chips Bottom Sheet
    if (modals.showEditQuickChips) {
        NiagaraBottomSheet(
            onDismiss = { modals.showEditQuickChips = false },
            sheetGesturesEnabled = false,
        ) {
            CompositionLocalProvider(LocalIconPackKey provides activeIconPackKey) {
                EditQuickChipsSheet(
                    currentChips = homePrefs.quickChips,
                    allApps = allApps,
                    onSave = { updated ->
                        viewModel.saveQuickChips(updated)
                        modals.showEditQuickChips = false
                    },
                    onDismiss = { modals.showEditQuickChips = false },
                )
            }
        }
    }

    // 9. Customize Home Widget Carousel Bottom Sheet
    val hostMgr = viewModel.widgetHostManager
    if (modals.showEditWidgets && hostMgr != null) {
        NiagaraBottomSheet(
            onDismiss = { modals.showEditWidgets = false },
            sheetGesturesEnabled = false,
        ) {
            CompositionLocalProvider(LocalIconPackKey provides activeIconPackKey) {
                EditWidgetsSheet(
                    activeWidgets = homePrefs.homeWidgets,
                    carouselHeight = WidgetCarouselHeight.fromId(homePrefs.widgetCarouselHeight),
                    monochromeTheme = homePrefs.widgetMonochromeTheme,
                    onMonochromeThemeChange = { viewModel.setWidgetMonochromeTheme(it) },
                    cornerRadiusDp = homePrefs.widgetCornerRadiusDp,
                    onCornerRadiusChange = { viewModel.setWidgetCornerRadiusDp(it) },
                    hostManager = hostMgr,
                    allApps = allApps,
                    providers = widgetProviders,
                    isLoadingProviders = isLoadingWidgetProviders,
                    privateProfileSerials = widgetPrivateProfileSerials,
                    onHeightChange = { preset -> viewModel.setWidgetCarouselHeight(preset.id) },
                    onReorder = { reordered -> viewModel.reorderHomeWidgets(reordered) },
                    onReconfigure = { id -> widgetController?.reconfigureWidget(id) },
                    onRemove = { id -> viewModel.removeHomeWidget(id) },
                    onAddWidget = { item -> widgetController?.addWidget(item) },
                    onDismiss = { modals.showEditWidgets = false },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }

    if (modals.showAccessibilityDisclosure) {
        AccessibilityDisclosureDialog(
            onConfirm = {
                modals.showAccessibilityDisclosure = false
                ScreenLockAccessibilityService.openSettings(context)
            },
            onDismiss = { modals.showAccessibilityDisclosure = false },
        )
    }

    if (modals.showRecentsUnavailable) {
        RecentsUnavailableDialog(
            onOpenSettings = {
                modals.showRecentsUnavailable = false
                modals.recentsUnavailableDismissed = true
                ScreenLockAccessibilityService.openSettings(context)
            },
            onSearch = {
                modals.showRecentsUnavailable = false
                modals.recentsUnavailableDismissed = true
                viewModel.openSearch()
            },
            onDismiss = {
                modals.showRecentsUnavailable = false
                modals.recentsUnavailableDismissed = true
            },
        )
    }
}

@Composable
internal fun HomeSearchLayer(
    viewModel: HomeViewModel,
    hiddenAppKeys: Set<String>,
    webSearchEngine: WebSearchEngine,
    onLaunchApp: (AppInfo) -> Unit,
    onAppLongClick: (AppInfo) -> Unit,
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val searchSuggestions by viewModel.searchSuggestions.collectAsStateWithLifecycle()
    val filteredApps by viewModel.filteredApps.collectAsStateWithLifecycle()
    val filteredShortcuts by viewModel.filteredShortcuts.collectAsStateWithLifecycle()
    val filteredContacts by viewModel.filteredContacts.collectAsStateWithLifecycle()

    SearchOverlay(
        query = searchQuery,
        suggestions = searchSuggestions,
        filteredApps = filteredApps,
        hiddenAppKeys = hiddenAppKeys,
        onQueryChange = { viewModel.updateSearchQuery(it) },
        onAppClick = onLaunchApp,
        onAppLongClick = onAppLongClick,
        filteredShortcuts = filteredShortcuts,
        onShortcutClick = { shortcut ->
            if (!viewModel.launchSearchShortcut(shortcut)) {
                context.showToast(resources.getString(R.string.shortcut_unavailable))
            }
        },
        // The app's long-press menu lists its shortcuts, with + to put one on Home.
        onShortcutLongClick = { onAppLongClick(it.app) },
        filteredContacts = filteredContacts,
        onContactClick = { contact ->
            if (viewModel.openSearchContact(contact)) {
                viewModel.closeSearch()
            } else {
                context.showToast(resources.getString(R.string.search_contact_unavailable))
            }
        },
        onClose = { viewModel.closeSearch() },
        webSearchEngineLabel = webSearchEngine.label,
        onWebSearch = { q ->
            context.openSearch(q, webSearchEngine)
            viewModel.closeSearch()
        },
        onQuickAddTodo = { rawTodo, scheduledAt, allDay ->
            viewModel.addTodoTask(rawTodo, scheduledAt, allDay)
            viewModel.closeSearch()
        },
    )
}

@Composable
internal fun HomeTimelineLayer(
    viewModel: HomeViewModel,
    todoTasks: List<TodoTask>,
    calendarEvents: List<CalendarEvent>,
    nowMillis: Long,
    onAddTask: (Long?) -> Unit,
    onEditTask: (TodoTask) -> Unit,
) {
    val context = LocalContext.current
    val hasCalendarPermission by viewModel.hasCalendarPermission.collectAsStateWithLifecycle()

    TimelineOverlay(
        todoTasks = todoTasks,
        calendarEvents = calendarEvents,
        hasCalendarPermission = hasCalendarPermission,
        nowMillis = nowMillis,
        onCalendarPermissionGranted = {
            viewModel.startCalendarObserver()
            viewModel.refreshCalendar()
        },
        onEnsureWindow = { start, end -> viewModel.ensureCalendarWindow(start, end) },
        onAddTask = onAddTask,
        onToggleTask = { task -> viewModel.toggleTodoTask(task) },
        onEditTask = onEditTask,
        onOpenCalendarEvent = { event ->
            context.openCalendarEvent(
                eventId = event.eventId,
                startMillis = event.startMillis,
                endMillis = event.endMillis,
            )
        },
        onClose = { viewModel.returnHome() },
    )
}
