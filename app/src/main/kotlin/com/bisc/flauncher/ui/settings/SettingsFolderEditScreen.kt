package com.bisc.flauncher.ui.settings

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

import androidx.compose.material.icons.filled.TableRows
import com.bisc.flauncher.data.model.face
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Label
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import com.bisc.flauncher.data.model.asWidgetRow
import com.bisc.flauncher.data.model.withWidgetRow
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.bisc.flauncher.R
import com.bisc.flauncher.data.model.GridItemType
import com.bisc.flauncher.data.model.appearance
import com.bisc.flauncher.data.model.IconPackIcon
import com.bisc.flauncher.data.model.borderAppearance
import com.bisc.flauncher.data.model.contentAppearance
import com.bisc.flauncher.data.model.rows
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** What a folder's stack changes on its window: its own look or that of all folders, the corners
 *  and the captions. Stored together, so a reset keeps the rest. */
internal data class WindowEdit(val own: Boolean, val look: com.bisc.flauncher.data.model.ElementAppearance, val corner: Int?, val labels: Boolean)

internal fun folderKey(id: Long) = "folder:$id"

/** The window as stored: its own fill, border and corners, or those of all folders. */
internal fun com.bisc.flauncher.data.model.Folder.windowEdit(allLook: com.bisc.flauncher.data.model.ElementAppearance, allLabels: Boolean): WindowEdit {
    val content = if (appearanceOverrideEnabled) contentAppearance() else allLook
    val border = if (borderOverrideEnabled) borderAppearance() else allLook
    val look = content.copy(borderEnabled = border.borderEnabled, borderColor = border.borderColor, borderWidth = border.borderWidth)
    return WindowEdit(appearanceOverrideEnabled || borderOverrideEnabled || cornerPercent != null, look, cornerPercent, if (showLabelsOverrideEnabled) showLabels else allLabels)
}

/**
 * One folder's options in a stack, in four tabs: the folder (name, where it is used), its icon, its
 * window and what it holds. Name, icon and window are a draft until Save; what it holds changes
 * right away, so a widget can be set up at once.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ColumnScope.FolderEditor(
    folder: com.bisc.flauncher.data.model.Folder,
    draft: StackDraft,
    all: FolderTemplateDraft,
    startTab: Int,
    navController: NavController,
    viewModel: SettingsViewModel,
    homeViewModel: com.bisc.flauncher.ui.home.HomeViewModel
) {
    val folderId = folder.id
    val folders by viewModel.folders.collectAsState()
    val folderItems by viewModel.folderItems.collectAsState()
    val globalCardAppearance by viewModel.folderCardAppearance.collectAsState()
    val globalShowLabels by viewModel.folderShowLabels.collectAsState()
    var confirmingDelete by remember { mutableStateOf(false) }

    val itemsByFolder = remember(folderItems) { folderItems.groupBy { it.folderId } }
    val items = itemsByFolder[folderId].orEmpty()
    val savedMapTargets by viewModel.savedMapTargets.collectAsState()
    val pinnedWebsites by viewModel.pinnedWebsites.collectAsState()
    val actionButtons by viewModel.actionButtons.collectAsState()
    val systemWidgetPickerForFolder by homeViewModel.systemWidgetPickerOpenForFolder.collectAsState()
    val pendingBindIntent by homeViewModel.pendingBindIntent.collectAsState()
    val pendingConfigureIntent by homeViewModel.pendingConfigureIntent.collectAsState()
    val bindWidgetLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult()
    ) { result -> homeViewModel.onSystemWidgetBindResult(result.resultCode == android.app.Activity.RESULT_OK) }
    val configureWidgetLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult()
    ) { result -> homeViewModel.onSystemWidgetConfigureResult(result.resultCode == android.app.Activity.RESULT_OK) }
    LaunchedEffect(pendingBindIntent) { pendingBindIntent?.let { bindWidgetLauncher.launch(it) } }
    LaunchedEffect(pendingConfigureIntent) { pendingConfigureIntent?.let { configureWidgetLauncher.launch(it) } }

    // ---- The draft ----
    val name = draft.field(folderKey(folderId) + ":name", folder.name) { if (it.isNotBlank()) viewModel.renameFolder(folderId, it.trim()) }
    val face = draft.field(folderKey(folderId) + ":face", folder.face()) { viewModel.setFolderTileFace(folderId, it) }
    // Fill and border of the window are kept apart (each can follow all folders on its own).
    val savedContent = if (folder.appearanceOverrideEnabled) folder.contentAppearance() else globalCardAppearance
    val savedBorder = if (folder.borderOverrideEnabled) folder.borderAppearance() else globalCardAppearance
    val savedLook = savedContent.copy(borderEnabled = savedBorder.borderEnabled, borderColor = savedBorder.borderColor, borderWidth = savedBorder.borderWidth)
    val savedShowLabels = if (folder.showLabelsOverrideEnabled) folder.showLabels else globalShowLabels
    val savedOwn = folder.appearanceOverrideEnabled || folder.borderOverrideEnabled || folder.cornerPercent != null
    val window = draft.field(folderKey(folderId) + ":window", WindowEdit(savedOwn, savedLook, folder.cornerPercent, savedShowLabels)) { e ->
        if (!e.own) {
            if (folder.appearanceOverrideEnabled) viewModel.setFolderAppearanceOverrideEnabled(folderId, false)
            if (folder.borderOverrideEnabled) viewModel.setFolderBorderOverrideEnabled(folderId, false)
            if (folder.cornerPercent != null) viewModel.setFolderOwnCorner(folderId, null)
        } else {
            val d = e.look
            // Everything but the border: fill, text color and the whole effect.
            val fillChanged = d.copy(borderEnabled = savedLook.borderEnabled, borderColor = savedLook.borderColor, borderWidth = savedLook.borderWidth) != savedLook
            val borderChanged = d.borderEnabled != savedLook.borderEnabled || d.borderColor != savedLook.borderColor || d.borderWidth != savedLook.borderWidth
            if (fillChanged) viewModel.setFolderAppearance(folderId, d)
            if (borderChanged) viewModel.setFolderBorderAppearance(folderId, d)
            if (e.corner != folder.cornerPercent) viewModel.setFolderOwnCorner(folderId, e.corner)
        }
        if (e.labels != savedShowLabels) viewModel.setFolderItemsShowLabels(folderId, e.labels)
    }
    val win = window.value
    val shownCorner = win.corner ?: all.corner.value

    // Like all folders: the look of all folders as drafted right now.
    val look = if (win.own) win.look else all.look.value
    val showLabels = win.labels
    val rowShape = folder.rows()
    val countText = androidx.compose.ui.res.pluralStringResource(R.plurals.hub_content_count, items.size, items.size)
    val usages = rememberUsages(GridItemType.FOLDER, folderId.toString(), homeViewModel)

    StackTabs(listOf(
        StackTab(stringResource(R.string.section_content), TabIcons.Content) {
            // The folder itself, live: tap a part to work on it, a + adds something right there.
            FolderContentEditor(
                folderId = folderId,
                items = items,
                rowShape = rowShape,
                look = look,
                cornerPercent = shownCorner,
                showLabels = showLabels,
                howTo = stringResource(R.string.canvas_howto_widgets),
                navController = navController,
                viewModel = viewModel,
                homeViewModel = homeViewModel,
                widgetFit = { editing -> com.bisc.flauncher.ui.home.folderWidgetMaxSpan(folder, items, editing, showLabels) }
            )
            // Names under the apps.
            CaptionsSection(showLabels, { window.value = win.copy(labels = it) }, look, { window.value = win.copy(own = true, look = it) })
        },
        StackTab(stringResource(R.string.stack_el_folder_window), TabIcons.Window) {
            // A look of its own, with the way back to the design's.
            if (win.own) SettingsPreferenceGroup {
                SettingsPreference(
                    icon = null,
                    title = stringResource(R.string.settings_look_custom),
                    onClick = null,
                    trailing = { AutoResetChip(onClick = { window.value = win.copy(own = false, look = all.look.value, corner = null) }, label = stringResource(R.string.folder_like_all)) }
                )
            }
            ElementAppearanceSection(appearance = look, onAppearanceChange = { window.value = win.copy(own = true, look = it) }, corner = shownCorner, onCornerChange = { window.value = win.copy(own = true, corner = it) })
        },
        StackTab(stringResource(R.string.stack_el_folder_icon), TabIcons.Symbol) {
            PartIntro(stringResource(R.string.settings_folder_tile_info))
            TileFaceEditor(
                face = face.value,
                onChange = { face.value = it },
                autoSurface = com.bisc.flauncher.ui.home.folderAutoSurface(),
                letter = name.value,
                content = items.filter { it.type == GridItemType.APP }.take(4).map { com.bisc.flauncher.ui.home.TileContent.App(android.content.ComponentName.unflattenFromString(it.payload)) },
                contentSummary = stringResource(R.string.tile_content_folder),
                viewModel = viewModel
            )
        },
        StackTab(stringResource(R.string.stack_el_folder), TabIcons.Folder) {
            OutlinedTextField(
                value = name.value,
                onValueChange = { name.value = it },
                label = { Text(stringResource(R.string.settings_folder_name_label)) },
                singleLine = true,
                shape = SettingsTextFieldShape,
                modifier = Modifier.fillMaxWidth()
            )
            UsagesGroup(usages, navController, GridItemType.FOLDER, folderId.toString(), homeViewModel)
            SettingsPreferenceGroup {
                SettingsPreference(icon = Icons.Filled.DeleteOutline, title = stringResource(R.string.settings_folder_delete), onClick = { confirmingDelete = true }, trailing = null)
            }
        }
    ), start = startTab)

    systemWidgetPickerForFolder?.let { targetFolderId ->
        val providers = remember(targetFolderId) { homeViewModel.installedSystemWidgetProviders() }
        com.bisc.flauncher.ui.home.SystemWidgetPickerSheet(
            providers = providers,
            onProviderSelected = { provider -> homeViewModel.startAddSystemWidgetToFolder(targetFolderId, provider) },
            onDismiss = homeViewModel::dismissSystemWidgetPicker
        )
    }

    if (confirmingDelete) {
        AlertDialog(
            onDismissRequest = { confirmingDelete = false },
            title = { Text(stringResource(R.string.settings_folder_delete)) },
            text = { Text(stringResource(R.string.settings_folder_delete_confirm_message)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmingDelete = false
                    viewModel.deleteFolder(folder)
                }) { Text(stringResource(R.string.settings_folder_delete)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmingDelete = false }) { Text(stringResource(R.string.widget_notes_cancel)) }
            }
        )
    }
}

/** Largest an app widget in a folder can be, in rows - less if the folder would no longer fit the screen. */
private const val MAX_FOLDER_APP_WIDGET_SPAN = 6

internal fun folderWidgetIcon(item: com.bisc.flauncher.data.model.FolderItem) = when (item.type) {
    GridItemType.WIDGET -> folderWidgetKindIcon(item.payload)
    GridItemType.ELEMENT_BOX -> ELEMENT_BOX_ICON
    else -> Icons.Filled.Widgets
}

@Composable
internal fun folderWidgetLabel(item: com.bisc.flauncher.data.model.FolderItem, homeViewModel: com.bisc.flauncher.ui.home.HomeViewModel): String {
    if (item.type == GridItemType.WIDGET) return folderWidgetKindLabel(item.payload)
    if (item.type == GridItemType.ELEMENT_BOX) return stringResource(R.string.settings_rows_add_element_box)
    val context = androidx.compose.ui.platform.LocalContext.current
    return remember(item.payload) {
        item.payload.toIntOrNull()?.let(homeViewModel::getSystemWidgetInfo)?.loadLabel(context.packageManager)
    } ?: stringResource(R.string.settings_folder_widget_app_widget)
}

internal fun folderWidgetKindIcon(kind: String) = when (kind) {
    com.bisc.flauncher.data.model.WidgetKind.CLOCK -> Icons.Filled.Schedule
    com.bisc.flauncher.data.model.WidgetKind.MUSIC -> Icons.Filled.MusicNote
    com.bisc.flauncher.data.model.WidgetKind.WEATHER -> Icons.Filled.Cloud
    com.bisc.flauncher.data.model.WidgetKind.NOTES -> Icons.Filled.EditNote
    com.bisc.flauncher.data.model.WidgetKind.CATEGORIES -> Icons.AutoMirrored.Filled.Label
    else -> Icons.Filled.MusicNote
}

@Composable
internal fun folderWidgetKindLabel(kind: String): String = when (kind) {
    com.bisc.flauncher.data.model.WidgetKind.CLOCK -> stringResource(R.string.picker_widget_clock)
    com.bisc.flauncher.data.model.WidgetKind.MUSIC -> stringResource(R.string.picker_widget_music)
    com.bisc.flauncher.data.model.WidgetKind.WEATHER -> stringResource(R.string.picker_widget_weather)
    com.bisc.flauncher.data.model.WidgetKind.NOTES -> stringResource(R.string.picker_widget_notes)
    com.bisc.flauncher.data.model.WidgetKind.CATEGORIES -> stringResource(R.string.settings_pages_categories)
    else -> ""
}

/** Icon-pack picker with search, used for single apps and search engines. */
@Composable
fun ColumnScope.IconPackPickerContent(
    viewModel: SettingsViewModel,
    currentPack: String?,
    currentDrawable: String?,
    onPick: (pack: String, drawable: String) -> Unit,
    onReset: (() -> Unit)? = null
) {
    val iconPacks by viewModel.iconPacks.collectAsState()

    var selectedPack by rememberSaveable { mutableStateOf<String?>(null) }
    // A pack that was uninstalled meanwhile has nothing to show: then an installed one.
    val installed = iconPacks.map { it.packageName }
    val pack = selectedPack?.takeIf { it in installed } ?: currentPack?.takeIf { it in installed } ?: installed.firstOrNull()
    var query by rememberSaveable { mutableStateOf("") }
    var icons by remember(pack) { mutableStateOf<List<IconPackIcon>?>(null) }
    LaunchedEffect(pack) {
        icons = null
        if (pack != null) icons = viewModel.availableIconPackIcons(pack)
    }
    val filtered by remember(icons) {
        derivedStateOf {
            val all = icons.orEmpty()
            val q = query.trim().lowercase()
            if (q.isEmpty()) all else all.filter { q in it.searchText }
        }
    }

    OutlinedTextField(
        value = query,
        onValueChange = { query = it },
        placeholder = { Text(stringResource(R.string.settings_folder_icon_pack_search)) },
        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = { query = "" }) { Icon(Icons.Filled.Clear, contentDescription = androidx.compose.ui.res.stringResource(com.bisc.flauncher.R.string.a11y_clear_input)) }
            }
        },
        singleLine = true,
        shape = SettingsTextFieldShape,
        modifier = Modifier.fillMaxWidth()
    )
    if (onReset != null) {
        TextButton(onClick = onReset) { Text(stringResource(R.string.settings_app_icon_reset)) }
    }
    if (iconPacks.size > 1) {
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            iconPacks.forEach { info ->
                FilterChip(
                    selected = info.packageName == pack,
                    onClick = { selectedPack = info.packageName },
                    label = { Text(info.label) }
                )
            }
        }
    } else {
        // One pack: its name, so it is clear where the symbols come from.
        iconPacks.singleOrNull()?.let { info ->
            Text(info.label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(vertical = 8.dp))
        } ?: Spacer(Modifier.height(8.dp))
    }

    val resolved = icons
    when {
        pack == null -> Text(stringResource(R.string.settings_folder_icon_pack_none_installed))
        resolved == null -> Text(stringResource(R.string.settings_folder_icon_pack_loading))
        filtered.isEmpty() -> Text(stringResource(R.string.settings_folder_icon_pack_no_results))
        else -> LazyVerticalGrid(
            columns = GridCells.Adaptive(64.dp),
            modifier = Modifier.weight(1f).fillMaxWidth()
        ) {
            items(filtered, key = { it.drawable }) { icon ->
                val bitmap by produceState<ImageBitmap?>(null, pack, icon.drawable) {
                    value = withContext(Dispatchers.Default) { viewModel.loadPackIcon(pack, icon.drawable) }
                }
                val selected = currentPack == pack && currentDrawable == icon.drawable
                Box(
                    modifier = Modifier
                        .padding(4.dp)
                        .size(56.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .then(if (selected) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(12.dp)) else Modifier)
                        .clickable { onPick(pack, icon.drawable) },
                    contentAlignment = Alignment.Center
                ) {
                    bitmap?.let { Image(bitmap = it, contentDescription = icon.drawable, modifier = Modifier.size(44.dp)) }
                }
            }
        }
    }
}


/** One widget in a folder, with the same editor as widgets on pages (minus what only pages have:
 *  free pixel height and edge to edge). Its height is limited so the folder still fits. */
@Composable
fun SettingsFolderWidgetEditScreen(
    folderId: Long,
    itemId: Long,
    navController: NavController,
    onBack: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
    homeViewModel: com.bisc.flauncher.ui.home.HomeViewModel = hiltViewModel()
) {
    // All folders: the Panel's widgets live in a folder the normal list leaves out.
    val folders by viewModel.allFolders.collectAsState()
    val folderItems by viewModel.folderItems.collectAsState()
    val showLabels by viewModel.folderShowLabels.collectAsState()
    val folder = folders.find { it.id == folderId }
    val items = folderItems.filter { it.folderId == folderId }
    val item = items.find { it.id == itemId }
    // The list is empty for a moment while it loads: only an item that was there and is gone closes the page.
    var seen by remember { mutableStateOf(false) }
    if (item != null) seen = true
    LaunchedEffect(item == null) { if (item == null && seen) onBack() }
    if (item == null || folder == null) return
    if (item.type == GridItemType.ELEMENT_BOX) {
        val boxes by viewModel.boxFolders.collectAsState()
        val box = boxes[item.payload.toLongOrNull()] ?: return
        FolderBoxEditor(item = item, box = box, navController = navController, onBack = onBack, viewModel = viewModel)
        return
    }
    val isBuiltIn = item.type == GridItemType.WIDGET
    val minSpan = if (isBuiltIn) com.bisc.flauncher.data.model.WidgetKind.minSpan(item.payload) else 1
    // Its own height always counts as possible, so it can always be made smaller again.
    val maxSpan = maxOf(
        minOf(
            if (isBuiltIn) com.bisc.flauncher.data.model.WidgetKind.maxSpan(item.payload) else MAX_FOLDER_APP_WIDGET_SPAN,
            com.bisc.flauncher.ui.home.folderWidgetMaxSpan(folder, items, item, showLabels)
        ),
        item.spanY,
        minSpan
    )
    WidgetEditor(
        savedRow = remember(item) { item.asWidgetRow() },
        navController = navController,
        onBack = onBack,
        onSave = { row -> viewModel.updateFolderItem(item.withWidgetRow(row)) },
        onRemove = { viewModel.removeFolderItem(item) },
        minSpan = minSpan,
        maxSpan = maxSpan,
        heightPxRange = null,
        gridUnit = com.bisc.flauncher.ui.home.PageRowDimens.rowUnitHeight,
        showEdgeToEdge = false,
        viewModel = homeViewModel
    )
}


