package com.bisc.flauncher.ui.settings

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.TableRows
import androidx.compose.material.icons.filled.ViewModule
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavController
import com.bisc.flauncher.R
import com.bisc.flauncher.data.model.Folder
import com.bisc.flauncher.data.model.FolderItem
import com.bisc.flauncher.data.model.GridItemType
import com.bisc.flauncher.data.model.RowEntry
import com.bisc.flauncher.data.model.boxLook
import com.bisc.flauncher.data.model.rows
import com.bisc.flauncher.data.model.withBoxLook
import com.bisc.flauncher.data.model.withRows
import com.bisc.flauncher.ui.home.dock.AddMapTargetDialog
import com.bisc.flauncher.ui.home.dock.AddWebsiteDialog
import com.bisc.flauncher.ui.home.dock.AppShortcutPickerDialog
import com.bisc.flauncher.ui.home.dock.ShortcutSourceAppSheet

/** The Element-Box's symbol, wherever one is added or listed. */
internal val ELEMENT_BOX_ICON = Icons.Filled.ViewModule

/** A folder item as an element of a row, for what rows and folders share (names, settings pages). */
internal fun FolderItem.asEntry() = RowEntry(id = id, pageRowId = 0L, orderIndex = orderIndex, type = type, payload = payload)

/**
 * Adding to a folder, or to an Element-Box in one: first the chooser of your elements, then the
 * list to pick from. The picked element goes into [folderId]. [widgetTiles] also offers widgets
 * (folders take them, Element-Boxes do not).
 */
@Composable
internal fun FolderElementAdding(
    folderId: Long,
    open: Boolean,
    onClose: () -> Unit,
    navController: NavController,
    viewModel: SettingsViewModel,
    widgetTiles: List<SettingsTile> = emptyList(),
    widgetsOnlyTitle: String? = null
) {
    val folders by viewModel.folders.collectAsState()
    val folderItems by viewModel.folderItems.collectAsState()
    val itemsByFolder = remember(folderItems) { folderItems.groupBy { it.folderId } }
    val browsableApps by viewModel.labeledApps.collectAsState()
    val savedMapTargets by viewModel.savedMapTargets.collectAsState()
    val pinnedWebsites by viewModel.pinnedWebsites.collectAsState()
    val actionButtons by viewModel.actionButtons.collectAsState()
    val shortcutAppPickerOpen by viewModel.shortcutAppPickerOpen.collectAsState()
    val shortcutPickerForApp by viewModel.shortcutPickerForApp.collectAsState()
    val availableShortcuts by viewModel.availableShortcuts.collectAsState()
    var showAppPicker by remember { mutableStateOf(false) }
    var showFolderPicker by remember { mutableStateOf(false) }
    var showMapTargetPicker by remember { mutableStateOf(false) }
    var showAddMapTargetDialog by remember { mutableStateOf(false) }
    var showWebsitePicker by remember { mutableStateOf(false) }
    var showAddWebsiteDialog by remember { mutableStateOf(false) }
    var showActionButtonPicker by remember { mutableStateOf(false) }

    if (open) {
        AddElementChooserSheet(
            onAddAppClick = { onClose(); showAppPicker = true },
            onAddFolderClick = { onClose(); showFolderPicker = true },
            onAddShortcutClick = { onClose(); viewModel.openFolderShortcutAppPicker(folderId) },
            onAddMapTargetClick = { onClose(); showMapTargetPicker = true },
            onAddWebsiteClick = { onClose(); showWebsitePicker = true },
            onAddActionButtonClick = { onClose(); showActionButtonPicker = true },
            onAddCategory = { id -> viewModel.addCategoryToFolder(folderId, id) },
            widgetTiles = widgetTiles,
            widgetsOnlyTitle = widgetsOnlyTitle,
            onManage = { onClose(); navController.navigate("settings/elements") },
            onDismiss = onClose
        )
    }
    if (showActionButtonPicker) {
        ActionButtonPickerSheet(
            buttons = actionButtons,
            onSelect = { button -> viewModel.addActionButtonToFolder(folderId, button.id); showActionButtonPicker = false },
            onDismiss = { showActionButtonPicker = false }
        )
    }
    if (showAppPicker) {
        ShortcutSourceAppSheet(
            apps = browsableApps,
            loadIcon = viewModel::loadIcon,
            onAppSelected = { app -> viewModel.addAppToFolder(folderId, app); showAppPicker = false },
            onDismiss = { showAppPicker = false }
        )
    }
    if (showFolderPicker) {
        // What an Element-Box holds counts as its folder's: a folder in a box lies in that folder.
        val owner = remember(folderItems) {
            folderItems.filter { it.type == GridItemType.ELEMENT_BOX }
                .mapNotNull { box -> box.payload.toLongOrNull()?.let { it to box.folderId } }.toMap()
        }
        fun ownerOf(id: Long) = owner[id] ?: id
        val alreadyInside = remember(itemsByFolder, folderId) {
            itemsByFolder[folderId].orEmpty().filter { it.type == GridItemType.FOLDER }.mapNotNull { it.payload.toLongOrNull() }.toSet()
        }
        // Only one level of folder nesting is allowed - a folder already nested somewhere else, or
        // one that already has folder children of its own, is excluded here. That also rules out
        // every possible cycle: a cycle needs at least two levels of nesting to close on itself.
        val nestedFolderIds = remember(folderItems) {
            folderItems.filter { it.type == GridItemType.FOLDER }.mapNotNull { it.payload.toLongOrNull() }.toSet()
        }
        val foldersWithFolderChildren = remember(itemsByFolder, owner) {
            itemsByFolder.filterValues { list -> list.any { it.type == GridItemType.FOLDER } }.keys.map(::ownerOf).toSet()
        }
        FolderPickerDialog(
            folders = folders.filter {
                it.id != ownerOf(folderId) && it.id !in alreadyInside && it.id !in nestedFolderIds && it.id !in foldersWithFolderChildren
            },
            folderItemsByFolder = itemsByFolder,
            loadIcon = viewModel::loadIcon,
            onPick = { picked -> viewModel.addExistingFolderToFolder(folderId, picked.id); showFolderPicker = false },
            onDismiss = { showFolderPicker = false }
        )
    }
    if (shortcutAppPickerOpen) {
        ShortcutSourceAppSheet(
            apps = com.bisc.flauncher.util.ProfileComponents.ownOnly(browsableApps),
            loadIcon = viewModel::loadIcon,
            onAppSelected = viewModel::selectShortcutSourceApp,
            onDismiss = viewModel::dismissShortcutAppPicker
        )
    }
    shortcutPickerForApp?.let { app ->
        AppShortcutPickerDialog(
            appLabel = app.label,
            shortcuts = availableShortcuts,
            loadIcon = viewModel::loadShortcutIcon,
            onShortcutSelected = { info -> viewModel.addShortcutToFolder(info) },
            onDismiss = viewModel::dismissShortcutPicker
        )
    }
    if (showMapTargetPicker) {
        SavedMapTargetPickerSheet(
            targets = savedMapTargets,
            onSelect = { target -> viewModel.addMapTargetToFolder(folderId, target.id); showMapTargetPicker = false },
            onAddNew = { showMapTargetPicker = false; showAddMapTargetDialog = true },
            onDismiss = { showMapTargetPicker = false }
        )
    }
    if (showAddMapTargetDialog) {
        AddMapTargetDialog(
            onSave = { label, lat, lon, address ->
                viewModel.addNewMapTargetToFolder(folderId, label, lat, lon, address)
                showAddMapTargetDialog = false
            },
            onDismiss = { showAddMapTargetDialog = false }
        )
    }
    if (showWebsitePicker) {
        SavedWebsitePickerSheet(
            websites = pinnedWebsites,
            onSelect = { website -> viewModel.addWebsiteToFolder(folderId, website.id); showWebsitePicker = false },
            onAddNew = { showWebsitePicker = false; showAddWebsiteDialog = true },
            onDismiss = { showWebsitePicker = false }
        )
    }
    if (showAddWebsiteDialog) {
        AddWebsiteDialog(
            onSave = { label, url ->
                viewModel.addNewWebsiteToFolder(folderId, label, url)
                showAddWebsiteDialog = false
            },
            onDismiss = { showAddWebsiteDialog = false }
        )
    }
}

/**
 * An Element-Box in a folder or the Panel: [item] is its place there, [box] what it shows. Its
 * elements are added, moved and removed right away; its rows, captions and look are a draft that
 * Save writes.
 */
@Composable
internal fun FolderBoxEditor(
    item: FolderItem,
    box: Folder,
    navController: NavController,
    onBack: () -> Unit,
    viewModel: SettingsViewModel
) {
    // Rows are written right away like the elements; the draft only follows them.
    var draft by remember(box.id) { mutableStateOf(box) }
    androidx.compose.runtime.LaunchedEffect(box.rowColumns) { if (draft.rowColumns != box.rowColumns) draft = draft.copy(rowColumns = box.rowColumns) }
    val folderItems by viewModel.folderItems.collectAsState()
    val items = remember(folderItems, box.id) { folderItems.filter { it.folderId == box.id } }
    var confirmingRemove by remember { mutableStateOf(false) }
    val rowShape = draft.rows()
    val look = draft.boxLook()

    SettingsSubScreen(
        title = stringResource(R.string.settings_rows_add_element_box),
        navController = navController,
        onBack = onBack,
        onSave = { viewModel.updateBoxFolder(draft) },
        dirty = draft != box
    ) {
        StackTabs(listOf(
            StackTab(stringResource(R.string.section_content), TabIcons.Content) {
                FolderContentEditor(
                    folderId = box.id,
                    items = items,
                    rowShape = rowShape,
                    look = look,
                    cornerPercent = draft.cornerPercent ?: com.bisc.flauncher.ui.theme.DEFAULT_CORNER_RADIUS_PERCENT,
                    showLabels = draft.showLabels,
                    howTo = stringResource(R.string.element_box_howto),
                    navController = navController,
                    viewModel = viewModel,
                    onRows = { draft = draft.withRows(it) }
                )
                CaptionsSection(draft.showLabels, { draft = draft.copy(showLabelsOverrideEnabled = true, showLabels = it) }, look, { draft = draft.withBoxLook(it) })
            },
            StackTab(stringResource(R.string.icons_tab_look), TabIcons.Look) {
                ElementAppearanceSection(
                    appearance = look,
                    onAppearanceChange = { draft = draft.withBoxLook(it) },
                    corner = draft.cornerPercent ?: com.bisc.flauncher.ui.theme.DEFAULT_CORNER_RADIUS_PERCENT,
                    onCornerChange = { draft = draft.copy(cornerPercent = it) }
                )
            }
        ))
        SettingsPreferenceGroup {
            SettingsPreference(icon = Icons.Filled.DeleteOutline, title = stringResource(R.string.element_box_remove), onClick = { confirmingRemove = true }, trailing = null)
        }
    }
    if (confirmingRemove) {
        com.bisc.flauncher.ui.home.ConfirmRemoveDialog(
            label = stringResource(R.string.settings_rows_add_element_box),
            onConfirm = { confirmingRemove = false; viewModel.removeFolderItem(item); onBack() },
            onDismiss = { confirmingRemove = false }
        )
    }
}
