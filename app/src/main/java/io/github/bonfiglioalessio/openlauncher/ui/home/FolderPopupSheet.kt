package io.github.bonfiglioalessio.openlauncher.ui.home

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import io.github.bonfiglioalessio.openlauncher.R
import io.github.bonfiglioalessio.openlauncher.data.model.AppInfo
import io.github.bonfiglioalessio.openlauncher.data.model.FolderApp
import io.github.bonfiglioalessio.openlauncher.data.model.HomeEntry
import io.github.bonfiglioalessio.openlauncher.data.model.MAX_FOLDER_NAME_LENGTH
import io.github.bonfiglioalessio.openlauncher.data.notification.AppNotificationPreview
import io.github.bonfiglioalessio.openlauncher.data.notification.HubNotificationItem
import io.github.bonfiglioalessio.openlauncher.ui.components.AppIcon
import io.github.bonfiglioalessio.openlauncher.ui.components.ExpandableAppRow
import io.github.bonfiglioalessio.openlauncher.ui.components.InlineNotificationActions
import io.github.bonfiglioalessio.openlauncher.ui.components.dragHandle
import io.github.bonfiglioalessio.openlauncher.ui.components.rememberDragDropListState
import io.github.bonfiglioalessio.openlauncher.ui.theme.LocalSheetColors
import io.github.bonfiglioalessio.openlauncher.ui.theme.SheetInk
import io.github.bonfiglioalessio.openlauncher.ui.theme.SheetOnInk

/**
 * Content of the anchored folder card (see [FolderCardOverlay]).
 *
 * View mode: the folder title in the card accent, the app count and a list of apps
 * (tap = launch + close, long-press = app menu, horizontal swipe = remove from folder).
 * Edit mode (the pencil in the header): rename, drag-to-reorder, remove with `×`,
 * add apps via the picker, and Ungroup / Delete in the footer.
 */
@Composable
fun FolderPopupSheet(
    folder: HomeEntry.Folder,
    folderApps: List<FolderApp>,
    editing: Boolean,
    notificationPreviews: Map<String, AppNotificationPreview>,
    showNotificationPreviews: Boolean,
    inlineNotifications: Map<String, List<HubNotificationItem>>,
    inlineEnabled: Boolean,
    nowMillis: Long,
    inlineActions: InlineNotificationActions,
    allApps: List<AppInfo>,
    swipeDirection: Float,
    onAppClick: (AppInfo) -> Unit,
    onAppLongClick: (AppInfo) -> Unit,
    onToggleEdit: () -> Unit,
    onRename: (String) -> Unit,
    onReorder: (List<String>) -> Unit,
    onRemoveApp: (FolderApp) -> Unit,
    onAppsPicked: (Set<String>) -> Unit,
    onUngroup: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var expandedAppKeys by remember(folder.id) { mutableStateOf(emptySet<String>()) }
    var showingPicker by remember(folder.id) { mutableStateOf(false) }
    // Rename draft lives here so both the header "Done" and the edit body's Back save it.
    var draftName by remember(folder.id) { mutableStateOf(folder.name.take(MAX_FOLDER_NAME_LENGTH)) }

    fun finishEditing() {
        val trimmed = draftName.trim()
        if (trimmed.isNotEmpty() && trimmed != folder.name) onRename(trimmed)
        onToggleEdit()
    }

    BackHandler(enabled = showingPicker) { showingPicker = false }

    Column(modifier = modifier.fillMaxWidth()) {
        if (showingPicker) {
            FolderAppPicker(
                allApps = allApps,
                initialSelectedKeys = folderApps.mapTo(HashSet()) { it.appKey },
                onConfirm = { keys ->
                    showingPicker = false
                    onAppsPicked(keys)
                },
                onBack = { showingPicker = false },
                modifier = Modifier.fillMaxWidth().heightIn(max = 400.dp),
            )
            return@Column
        }

        FolderCardHeader(
            folder = folder,
            editing = editing,
            onToggleEdit = onToggleEdit,
            onDoneEditing = { finishEditing() },
        )

        HorizontalDivider(
            color = SheetInk.copy(alpha = 0.10f),
            modifier = Modifier.padding(vertical = 8.dp),
        )

        if (editing) {
            FolderCardEditBody(
                folder = folder,
                folderApps = folderApps,
                allApps = allApps,
                draftName = draftName,
                onDraftNameChange = { draftName = it.take(MAX_FOLDER_NAME_LENGTH) },
                onReorder = onReorder,
                onRemoveApp = onRemoveApp,
                onAddApps = { showingPicker = true },
                onUngroup = onUngroup,
                onDelete = onDelete,
                onDone = { finishEditing() },
            )
        } else if (folder.apps.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = stringResource(R.string.folder_empty_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = SheetInk.copy(alpha = 0.62f),
                )
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(SheetInk)
                        .clickable { onToggleEdit() }
                        .padding(horizontal = 18.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_add),
                        contentDescription = null,
                        tint = SheetOnInk,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.folder_add_apps),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = SheetOnInk,
                    )
                }
            }
        } else {
            LazyColumn(modifier = Modifier.fillMaxWidth()) {
                items(
                    items = folder.apps,
                    key = { it.appKey },
                ) { app ->
                    val notifCount = if (showNotificationPreviews) {
                        notificationPreviews[app.appKey]?.count ?: 0
                    } else {
                        0
                    }
                    val subtitle = if (app.isWorkProfile) {
                        stringResource(R.string.work_section_title)
                    } else {
                        null
                    }
                    val row = folderApps.firstOrNull { it.appKey == app.appKey }
                    ExpandableAppRow(
                        app = app,
                        subtitle = subtitle,
                        badgeCount = notifCount,
                        notifications = inlineNotifications[app.appKey].orEmpty(),
                        inlineEnabled = inlineEnabled,
                        expanded = app.appKey in expandedAppKeys,
                        onExpandedChange = { open ->
                            expandedAppKeys = if (open) expandedAppKeys + app.appKey else expandedAppKeys - app.appKey
                        },
                        actions = inlineActions,
                        nowMillis = nowMillis,
                        iconSize = 36.dp,
                        onClick = {
                            onDismiss()
                            onAppClick(app)
                        },
                        onLongClick = { onAppLongClick(app) },
                        onSwipeAction = if (row != null) {
                            { onRemoveApp(row) }
                        } else {
                            null
                        },
                        swipeDirection = swipeDirection,
                    )
                }
            }
        }
    }
}

@Composable
private fun FolderCardHeader(
    folder: HomeEntry.Folder,
    editing: Boolean,
    onToggleEdit: () -> Unit,
    onDoneEditing: () -> Unit,
) {
    val accent = LocalSheetColors.current.cardAccent
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = folder.name,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.18f))
                    .padding(horizontal = 8.dp, vertical = 2.dp),
            ) {
                Text(
                    text = pluralStringResource(
                        R.plurals.folder_apps_count,
                        folder.apps.size,
                        folder.apps.size,
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = accent,
                )
            }
        }
        Spacer(modifier = Modifier.width(8.dp))
        if (editing) {
            TextButton(
                onClick = onDoneEditing,
                modifier = Modifier.height(36.dp),
            ) {
                Text(
                    text = stringResource(R.string.action_done),
                    color = accent,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        } else {
            IconButton(
                onClick = onToggleEdit,
                modifier = Modifier.size(36.dp),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_edit),
                    contentDescription = stringResource(R.string.folder_edit_cd),
                    tint = accent.copy(alpha = 0.9f),
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

/**
 * Edit-in-place body of the folder card: name field, drag-to-reorder app rows with `×`,
 * "Add apps" and the Ungroup / Delete footer. One vertical scroll only: the row list is a
 * `LazyColumn` with a fixed max height (drag-and-drop needs it), the rest is static.
 */
@Composable
private fun FolderCardEditBody(
    folder: HomeEntry.Folder,
    folderApps: List<FolderApp>,
    allApps: List<AppInfo>,
    draftName: String,
    onDraftNameChange: (String) -> Unit,
    onReorder: (List<String>) -> Unit,
    onRemoveApp: (FolderApp) -> Unit,
    onAddApps: () -> Unit,
    onUngroup: () -> Unit,
    onDelete: () -> Unit,
    onDone: () -> Unit,
) {
    val editApps = remember(folder.id) { folderApps.toMutableStateList() }
    val listState = rememberLazyListState()
    val dragDropState = rememberDragDropListState(
        listState = listState,
        onMove = { from, to ->
            if (from in editApps.indices && to in editApps.indices) {
                editApps.add(to, editApps.removeAt(from))
            }
        },
    )
    val currentOnReorder by rememberUpdatedState(onReorder)
    var wasDragging by remember { mutableStateOf(false) }
    LaunchedEffect(dragDropState) {
        snapshotFlow { dragDropState.draggingItemIndex }.collect { idx ->
            if (idx != null) {
                wasDragging = true
            } else if (wasDragging) {
                wasDragging = false
                currentOnReorder(editApps.map { it.appKey })
            }
        }
    }
    // Follow the persisted folder contents unless a drag is in flight.
    LaunchedEffect(folderApps) {
        if (dragDropState.draggingItemIndex == null) {
            editApps.clear()
            editApps.addAll(folderApps)
        }
    }
    val appsByKey = remember(allApps) {
        allApps.filterNot { it.isPrivateSpace }.associateBy { it.appKey }
    }

    BackHandler { onDone() }

    Column(modifier = Modifier.fillMaxWidth()) {
        val inputShape = RoundedCornerShape(14.dp)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(inputShape)
                .background(SheetInk.copy(alpha = 0.08f))
                .border(1.dp, SheetInk.copy(alpha = 0.14f), inputShape)
                .padding(horizontal = 14.dp, vertical = 11.dp),
        ) {
            if (draftName.isEmpty()) {
                Text(
                    text = stringResource(R.string.folder_name_hint),
                    style = MaterialTheme.typography.bodyLarge,
                    color = SheetInk.copy(alpha = 0.45f),
                )
            }
            BasicTextField(
                value = draftName,
                onValueChange = onDraftNameChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = SheetInk),
                cursorBrush = SolidColor(SheetInk),
                modifier = Modifier.fillMaxWidth(),
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (editApps.isEmpty()) {
            Text(
                text = stringResource(R.string.folder_empty_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = SheetInk.copy(alpha = 0.58f),
                modifier = Modifier.padding(vertical = 10.dp),
            )
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 190.dp),
            ) {
                itemsIndexed(
                    items = editApps,
                    key = { _, item -> item.appKey },
                ) { index, item ->
                    val isDragging = dragDropState.draggingItemIndex == index
                    val resolved = appsByKey[item.appKey]
                    val rowShape = RoundedCornerShape(12.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .zIndex(if (isDragging) 1f else 0f)
                            .offset { dragDropState.offsetForItem(index) }
                            .clip(rowShape)
                            .background(
                                if (isDragging) SheetInk.copy(alpha = 0.12f)
                                else Color.Transparent
                            )
                            .padding(vertical = 6.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_drag_handle),
                            contentDescription = stringResource(R.string.action_reorder),
                            tint = SheetInk.copy(alpha = 0.6f),
                            modifier = Modifier
                                .size(28.dp)
                                .padding(4.dp)
                                .dragHandle(dragDropState, index),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        val hasWorkUser = resolved?.isWorkProfile == true ||
                            (item.userHandleString.isNotBlank() && item.userHandleString != "0")
                        val isDimmed = resolved == null || resolved.isProfilePaused
                        if (resolved != null) {
                            Box(
                                modifier = if (resolved.isProfilePaused) Modifier.alpha(0.55f) else Modifier,
                            ) {
                                AppIcon(app = resolved, size = 28.dp)
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(SheetInk.copy(alpha = 0.08f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    painter = painterResource(
                                        if (hasWorkUser) R.drawable.ic_work else R.drawable.ic_folder
                                    ),
                                    contentDescription = null,
                                    tint = SheetInk.copy(alpha = 0.6f),
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = resolved?.appLabel ?: item.displayName,
                                style = MaterialTheme.typography.bodyLarge,
                                color = SheetInk.copy(alpha = if (isDimmed) 0.68f else 1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            val subtitle = when {
                                resolved?.isProfilePaused == true && resolved.isWorkProfile ->
                                    stringResource(R.string.work_paused_label)
                                resolved?.isProfilePaused == true ->
                                    stringResource(R.string.folder_app_paused_label)
                                resolved?.isWorkProfile == true ->
                                    stringResource(R.string.work_section_title)
                                resolved == null && hasWorkUser ->
                                    stringResource(R.string.work_paused_label)
                                resolved == null ->
                                    stringResource(R.string.folder_app_paused_label)
                                else -> null
                            }
                            if (subtitle != null) {
                                Text(
                                    text = subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SheetInk.copy(alpha = 0.55f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        IconButton(
                            onClick = {
                                editApps.removeAll { it.appKey == item.appKey }
                                onRemoveApp(item)
                            },
                            modifier = Modifier.size(32.dp),
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_close),
                                contentDescription = stringResource(R.string.action_remove),
                                tint = SheetInk.copy(alpha = 0.6f),
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(SheetInk)
                .clickable { onAddApps() }
                .padding(vertical = 10.dp, horizontal = 16.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_add),
                contentDescription = null,
                tint = SheetOnInk,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.folder_add_apps),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = SheetOnInk,
            )
        }

        HorizontalDivider(
            color = SheetInk.copy(alpha = 0.10f),
            modifier = Modifier.padding(vertical = 8.dp),
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            TextButton(onClick = onUngroup) {
                Text(
                    text = stringResource(R.string.folder_ungroup),
                    color = SheetInk.copy(alpha = 0.85f),
                )
            }
            TextButton(onClick = onDelete) {
                Text(
                    text = stringResource(R.string.folder_delete),
                    color = LocalSheetColors.current.danger,
                )
            }
        }
    }
}
