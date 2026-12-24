package com.bisc.flauncher.ui.settings

import com.bisc.flauncher.data.model.face
import android.content.ComponentName
import androidx.compose.foundation.Image
import androidx.compose.material.icons.filled.Check
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Shortcut
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.bisc.flauncher.R
import com.bisc.flauncher.data.model.AppInfo
import com.bisc.flauncher.data.model.RowEntry
import com.bisc.flauncher.data.model.Folder
import com.bisc.flauncher.data.model.FolderItem
import com.bisc.flauncher.data.model.GridItemType
import com.bisc.flauncher.data.model.LauncherPage
import com.bisc.flauncher.data.model.PinnedWebsite
import com.bisc.flauncher.data.model.SavedMapTarget
import com.bisc.flauncher.ui.home.FolderIcon
import com.bisc.flauncher.ui.home.dock.PageIconGlyph
import com.bisc.flauncher.ui.home.dock.PageIconGlyphImage
import com.bisc.flauncher.ui.home.dock.defaultColor
import com.bisc.flauncher.ui.pageLabel

@Composable
internal fun dockVisibilityModeLabel(mode: com.bisc.flauncher.data.model.DockVisibilityMode): String = when (mode) {
    com.bisc.flauncher.data.model.DockVisibilityMode.ALWAYS_VISIBLE -> stringResource(R.string.settings_dock_visibility_always)
    com.bisc.flauncher.data.model.DockVisibilityMode.MANUAL -> stringResource(R.string.settings_dock_visibility_manual)
    com.bisc.flauncher.data.model.DockVisibilityMode.AUTO_EXPAND_ON_ARRIVAL -> stringResource(R.string.settings_dock_visibility_auto)
}

/** Selection of an existing folder for a row; new folders are made under Folders. */
@Composable
fun FolderPickerDialog(
    folders: List<Folder>,
    folderItemsByFolder: Map<Long, List<FolderItem>>,
    loadIcon: (ComponentName) -> ImageBitmap?,
    onPick: (Folder) -> Unit,
    onDismiss: () -> Unit
) {
    SettingsFixedDialog(title = stringResource(R.string.settings_row_entry_add_folder), onDismiss = onDismiss) {
        if (folders.isEmpty()) {
            Text(
                stringResource(R.string.settings_row_entry_no_folders),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 16.dp)
            )
        }
        LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth(), contentPadding = PaddingValues(vertical = 8.dp)) {
            items(folders, key = { it.id }) { folder ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onPick(folder) }
                        .padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    FolderIcon(folder = folder, previewItems = folderItemsByFolder[folder.id].orEmpty(), modifier = Modifier.size(36.dp))
                    Text(folder.name, style = MaterialTheme.typography.titleMedium)
                }
            }
        }
    }
}

/** Names a new folder and multi-selects its starting apps. */
@Composable
fun FolderCreatorSheet(
    apps: List<AppInfo>,
    loadIcon: (ComponentName) -> ImageBitmap?,
    onCreate: (name: String, apps: List<AppInfo>) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    var query by remember { mutableStateOf("") }
    val selected = remember { androidx.compose.runtime.mutableStateListOf<AppInfo>() }
    val filtered = remember(apps, query) {
        val q = query.trim()
        if (q.isEmpty()) apps else apps.filter { it.label.contains(q, ignoreCase = true) }
    }
    // Apps are optional here: a folder can start empty and be filled later.
    val canCreate = name.isNotBlank()
    val createLabel = stringResource(if (selected.isEmpty()) R.string.settings_folder_creator_create_empty else R.string.settings_folder_creator_create)

    SettingsFixedDialog(
        title = stringResource(R.string.settings_folder_creator_title),
        onDismiss = onDismiss,
        actions = {
            TextButton(onClick = { onCreate(name, selected.toList()) }, enabled = canCreate) {
                Text(createLabel)
            }
        },
        bottomBar = {
            androidx.compose.material3.Button(
                onClick = { onCreate(name, selected.toList()) },
                enabled = canCreate,
                modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Text(createLabel)
            }
        }
    ) {
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text(stringResource(R.string.settings_folder_creator_name_hint)) },
            singleLine = true,
            shape = SettingsTextFieldShape,
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
        )
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text(stringResource(R.string.settings_folder_creator_search)) },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { query = "" }) { Icon(Icons.Filled.Close, contentDescription = androidx.compose.ui.res.stringResource(com.bisc.flauncher.R.string.a11y_clear_input)) }
                }
            },
            singleLine = true,
            shape = SettingsTextFieldShape,
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
        )
        // The new folder as it will look, filling up while apps are picked.
        FolderCreatorPreview(name, selected, loadIcon)
        Text(
            text = stringResource(R.string.settings_folder_creator_selected, selected.size),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(vertical = 8.dp)
        )
        androidx.compose.foundation.lazy.grid.LazyVerticalGrid(
            columns = androidx.compose.foundation.lazy.grid.GridCells.Fixed(4),
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(bottom = 8.dp),
            verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(4.dp)
        ) {
            items(filtered.size, key = { filtered[it].componentName.flattenToString() }) { index ->
                val app = filtered[index]
                val bitmap = com.bisc.flauncher.ui.home.rememberAppIcon(app.componentName, loadIcon)
                val isSelected = selected.contains(app)
                val tileShape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp)
                androidx.compose.foundation.layout.Column(
                    modifier = Modifier
                        .padding(2.dp)
                        .clip(tileShape)
                        .background(if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f) else androidx.compose.ui.graphics.Color.Transparent)
                        .clickable { if (isSelected) selected.remove(app) else selected.add(app) }
                        .padding(vertical = 8.dp, horizontal = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    androidx.compose.foundation.layout.Box {
                        if (bitmap != null) Image(bitmap = bitmap, contentDescription = null, modifier = Modifier.size(44.dp))
                        else androidx.compose.foundation.layout.Spacer(Modifier.size(44.dp))
                        if (isSelected) {
                            androidx.compose.foundation.layout.Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .size(18.dp)
                                    .clip(androidx.compose.foundation.shape.CircleShape)
                                    .background(MaterialTheme.colorScheme.primary),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(androidx.compose.material.icons.Icons.Filled.Check, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(12.dp))
                            }
                        }
                    }
                    com.bisc.flauncher.ui.FitText(
                        app.label,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Clip,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
        }
    }
}

/** A folder card in small with the chosen name and the picked apps, so creating one shows it. */
@Composable
private fun FolderCreatorPreview(name: String, apps: List<AppInfo>, loadIcon: (ComponentName) -> ImageBitmap?) {
    val shape = androidx.compose.foundation.shape.RoundedCornerShape(20.dp)
    androidx.compose.foundation.layout.Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(12.dp),
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)
    ) {
        Text(
            name.ifBlank { stringResource(R.string.settings_folder_creator_name_hint) },
            style = MaterialTheme.typography.titleSmall,
            color = if (name.isBlank()) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
            maxLines = 1
        )
        val shown = apps.take(8)
        if (shown.isEmpty()) {
            Text(stringResource(R.string.settings_folder_creator_empty), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        shown.chunked(4).forEach { line ->
            Row(modifier = Modifier.fillMaxWidth()) {
                line.forEach { app ->
                    androidx.compose.foundation.layout.Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        val bitmap = com.bisc.flauncher.ui.home.rememberAppIcon(app.componentName, loadIcon)
                        if (bitmap != null) Image(bitmap = bitmap, contentDescription = null, modifier = Modifier.size(32.dp))
                    }
                }
                repeat(4 - line.size) { androidx.compose.foundation.layout.Spacer(Modifier.weight(1f)) }
            }
        }
        if (apps.size > shown.size) {
            Text("+${apps.size - shown.size}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** Pick one already-[targets] saved place, or start a brand new one. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SavedMapTargetPickerSheet(
    targets: List<SavedMapTarget>,
    onSelect: (SavedMapTarget) -> Unit,
    onAddNew: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(sheetState = androidx.compose.material3.rememberModalBottomSheetState(skipPartiallyExpanded = true), onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier.fillMaxWidth().heightIn(max = com.bisc.flauncher.ui.sheetMaxHeight()).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (targets.isEmpty()) {
                Text(
                    stringResource(R.string.sidebar_maps_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            } else {
                targets.forEach { target ->
                    SettingsPreference(icon = null, leading = { ElementTile(target.face(), target.label, 28.dp, MaterialTheme.colorScheme.onSurface, Icons.Filled.Place) }, title = target.label, onClick = { onSelect(target) }, trailing = null)
                }
            }
            SettingsPreference(icon = Icons.Filled.Add, title = stringResource(R.string.sidebar_maps_add), onClick = onAddNew, trailing = null)
        }
    }
}

/** Selection of a saved website, or creation of a new one. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SavedWebsitePickerSheet(
    websites: List<PinnedWebsite>,
    onSelect: (PinnedWebsite) -> Unit,
    onAddNew: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(sheetState = androidx.compose.material3.rememberModalBottomSheetState(skipPartiallyExpanded = true), onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier.fillMaxWidth().heightIn(max = com.bisc.flauncher.ui.sheetMaxHeight()).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (websites.isEmpty()) {
                Text(
                    stringResource(R.string.sidebar_websites_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            } else {
                websites.forEach { website ->
                    SettingsPreference(icon = null, leading = { ElementTile(website.face(), website.label, 28.dp, MaterialTheme.colorScheme.onSurface, Icons.Filled.Language) }, title = website.label, onClick = { onSelect(website) }, trailing = null)
                }
            }
            SettingsPreference(icon = Icons.Filled.Add, title = stringResource(R.string.sidebar_website_add), onClick = onAddNew, trailing = null)
        }
    }
}
