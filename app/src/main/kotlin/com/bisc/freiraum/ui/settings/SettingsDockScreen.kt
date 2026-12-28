package com.bisc.freiraum.ui.settings

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

import androidx.compose.foundation.layout.height
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Apps
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.automirrored.filled.Label
import androidx.compose.material.icons.automirrored.filled.Shortcut
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.ViewCarousel
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.bisc.freiraum.R
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.ui.draw.clip
import com.bisc.freiraum.ui.accessibleOutline
import com.bisc.freiraum.data.model.PageRow
import com.bisc.freiraum.data.model.PageRowType
import com.bisc.freiraum.data.model.appearance
import com.bisc.freiraum.ui.home.HomeViewModel

/** Finds the Home page's own pinned dock row, wherever it's needed across the 4 Dock sub-screens - 
 *  always present once seeded (see PageContentRepository.ensureSeeded), so a null here only means
 *  the data hasn't loaded yet; the caller falls back to an empty screen for that one frame. */
@Composable
private fun rememberDockRow(pageId: Long, viewModel: HomeViewModel): PageRow? {
    val rowsByPage by viewModel.rowsByPage.collectAsState()
    return rowsByPage[pageId]?.find { it.type == PageRowType.SEARCH_BAR }
}

/** What the Dock holds, live: tap a slot to work on it, an empty one adds something; and its rows. In the Dock's tab of a page's stack. */
@Composable
internal fun ColumnScope.DockContent(pageId: Long, navController: NavController, viewModel: HomeViewModel, lookOverride: com.bisc.freiraum.data.model.ElementAppearance? = null, cornerOverride: Int? = null) {
    val row = rememberDockRow(pageId, viewModel) ?: return
    RowContentEditor(row, RowCanvasKind.DOCK, lookOverride ?: row.appearance(), cornerOverride ?: row.cornerRadiusPercent, navController, viewModel)
}

/** The one chooser behind every +: the elements as tiles, and where they can go a Widgets tile that
 *  turns the sheet into the list of widgets. With [widgetsOnlyTitle] it shows only that list (for
 *  room made from empty rows). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AddElementChooserSheet(
    onAddAppClick: () -> Unit,
    onAddFolderClick: () -> Unit,
    onAddShortcutClick: () -> Unit,
    onAddMapTargetClick: () -> Unit,
    onAddWebsiteClick: () -> Unit,
    onAddPageLinkClick: (() -> Unit)? = null,
    onAddContactClick: (() -> Unit)? = null,
    onAddActionButtonClick: (() -> Unit)? = null,
    /** Puts the picked category in place; the chooser asks which one itself. */
    onAddCategory: ((Long) -> Unit)? = null,
    /** Where widgets can go too (folders, the Panel). */
    widgetTiles: List<SettingsTile> = emptyList(),
    widgetsOnlyTitle: String? = null,
    onDismiss: () -> Unit
) {
    var pickingCategory by remember { mutableStateOf(false) }
    if (pickingCategory && onAddCategory != null) {
        CategoryPickerSheet(
            categories = com.bisc.freiraum.ui.home.LauncherCategories.resolved.map { it.category },
            onSelect = { category -> onAddCategory(category.id); onDismiss() },
            onDismiss = onDismiss
        )
        return
    }
    // Every kind in a tile of the same size, named in a word: the title already says "Add".
    // New folders are made under Folders; here an existing one is put in place.
    val tiles = if (widgetsOnlyTitle != null) emptyList() else listOfNotNull(
        SettingsTile(Icons.Filled.Apps, stringResource(R.string.settings_add_kind_app), onClick = onAddAppClick),
        SettingsTile(Icons.Filled.Folder, stringResource(R.string.settings_add_kind_folder), onClick = onAddFolderClick),
        SettingsTile(Icons.AutoMirrored.Filled.Shortcut, stringResource(R.string.settings_add_kind_shortcut), onClick = onAddShortcutClick),
        SettingsTile(Icons.Filled.Place, stringResource(R.string.settings_add_kind_place), onClick = onAddMapTargetClick),
        SettingsTile(Icons.Filled.Language, stringResource(R.string.settings_add_kind_link), onClick = onAddWebsiteClick),
        onAddPageLinkClick?.let { SettingsTile(Icons.Filled.ViewCarousel, stringResource(R.string.settings_add_kind_page), onClick = it) },
        onAddContactClick?.let { SettingsTile(Icons.Filled.Person, stringResource(R.string.settings_add_kind_contact), onClick = it) },
        onAddActionButtonClick?.let { SettingsTile(Icons.Filled.Bolt, stringResource(R.string.settings_add_kind_action), onClick = it) },
        onAddCategory?.let { SettingsTile(Icons.AutoMirrored.Filled.Label, stringResource(R.string.settings_add_kind_category), onClick = { pickingCategory = true }) }
    )
    // Widgets are elements too: one tile among the others, which turns the sheet into their list.
    val widgetsWord = stringResource(R.string.settings_panel_widgets_label)
    var showingWidgets by remember { mutableStateOf(widgetsOnlyTitle != null) }
    val allTiles = tiles + listOfNotNull(
        if (widgetTiles.isNotEmpty()) SettingsTile(Icons.Filled.Widgets, widgetsWord, onClick = { showingWidgets = true }) else null
    )
    // At most three quarters of the screen, so the page stays in sight above it.
    val maxHeight = (androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp * 0.75f).dp
    ModalBottomSheet(sheetState = androidx.compose.material3.rememberModalBottomSheetState(skipPartiallyExpanded = true), onDismissRequest = onDismiss) {
        androidx.compose.animation.AnimatedContent(
            targetState = showingWidgets,
            transitionSpec = {
                val forward = targetState
                (androidx.compose.animation.slideInHorizontally { w -> if (forward) w / 3 else -w / 3 } + androidx.compose.animation.fadeIn()) togetherWith
                    (androidx.compose.animation.slideOutHorizontally { w -> if (forward) -w / 3 else w / 3 } + androidx.compose.animation.fadeOut())
            },
            label = "add sheet"
        ) { widgets ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = maxHeight)
                    .verticalScroll(androidx.compose.foundation.rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 24.dp)
            ) {
                if (widgets) {
                    androidx.compose.foundation.layout.Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically, modifier = Modifier.padding(bottom = 10.dp)) {
                        if (widgetsOnlyTitle == null) androidx.compose.material3.IconButton(onClick = { showingWidgets = false }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.settings_back))
                        }
                        Text(widgetsOnlyTitle ?: widgetsWord, style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(start = 4.dp))
                    }
                    WidgetChoiceSections(widgetTiles)
                } else {
                    Text(
                        stringResource(R.string.canvas_add_title),
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.padding(start = 4.dp, bottom = 14.dp)
                    )
                    AddTileGrid(allTiles)
                }
            }
        }
    }
}

/** The kinds two a line, each a low tile with its symbol beside its name, all the same size. */
@Composable
private fun AddTileGrid(tiles: List<SettingsTile>) {
    Column(verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(10.dp)) {
        tiles.chunked(2).forEach { pair ->
            androidx.compose.foundation.layout.Row(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(10.dp)) {
                pair.forEach { tile ->
                    androidx.compose.foundation.layout.Row(
                        modifier = Modifier
                            .weight(1f)
                            .height(72.dp)
                            .clip(SettingsCardShape)
                            .background(MaterialTheme.colorScheme.surfaceContainer)
                            .accessibleOutline(SettingsCardShape)
                            .clickable(onClick = tile.onClick)
                            .padding(horizontal = 12.dp),
                        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                    ) {
                        AreaSymbol(tile.icon, tile.area, 40.dp)
                        com.bisc.freiraum.ui.FitText(tile.title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(start = 12.dp))
                    }
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

/** The widgets a folder or the Panel can take, as tiles. With [rows] only those that may be that tall. */
@Composable
internal fun widgetChoiceTiles(
    rows: Int?,
    onKind: (String) -> Unit,
    /** Null = no Element-Box here. */
    onElementBox: (() -> Unit)?,
    onAppWidget: () -> Unit,
    appWidgetMaxRows: Int = 6
): List<SettingsTile> {
    val kinds = listOf(
        com.bisc.freiraum.data.model.WidgetKind.CLOCK,
        com.bisc.freiraum.data.model.WidgetKind.MUSIC,
        com.bisc.freiraum.data.model.WidgetKind.WEATHER,
        com.bisc.freiraum.data.model.WidgetKind.NOTES,
        com.bisc.freiraum.data.model.WidgetKind.CATEGORIES
    ).filter { kind -> rows == null || rows in com.bisc.freiraum.data.model.WidgetKind.minSpan(kind)..com.bisc.freiraum.data.model.WidgetKind.maxSpan(kind) }
    // Widgets apps make for Freiraum: one tile, only when such an app is allowed.
    val sources = rememberSourceWidgets()
    var choosingSource by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    if (choosingSource) SourceWidgetsSheet(sources, onPick = { choosingSource = false; onKind(it) }, onDismiss = { choosingSource = false })
    return kinds.map { kind -> SettingsTile(folderWidgetKindIcon(kind), folderWidgetKindLabel(kind), onClick = { onKind(kind) }) } + listOfNotNull(
        onElementBox?.let { SettingsTile(ELEMENT_BOX_ICON, stringResource(R.string.settings_rows_add_element_box), onClick = it) },
        if (rows == null || rows <= appWidgetMaxRows) SettingsTile(
            Icons.Filled.Widgets, stringResource(R.string.widgets_android), stringResource(R.string.widgets_what_android), external = true, onClick = onAppWidget
        ) else null,
        if (sources.isNotEmpty()) SettingsTile(
            Icons.Filled.Extension, stringResource(R.string.source_widgets_title),
            stringResource(R.string.source_widgets_summary, sourceAppsSummary(sources)), external = true, onClick = { choosingSource = true }
        ) else null
    )
}

/** [tiles] of [widgetChoiceTiles] as rows under "Built in" and "External"; a tick at [currentTitle]. */
@Composable
internal fun WidgetChoiceSections(tiles: List<SettingsTile>, currentTitle: String? = null) {
    listOf(false to R.string.widgets_section_builtin, true to R.string.widgets_section_external).forEach { (external, heading) ->
        val part = tiles.filter { it.external == external }
        if (part.isNotEmpty()) SettingsPreferenceGroup(title = stringResource(heading), fold = false) {
            part.forEach { tile ->
                SettingsPreference(
                    icon = null,
                    leading = { AreaSymbol(tile.icon, tile.area, 36.dp) },
                    title = tile.title,
                    summary = tile.summary,
                    onClick = tile.onClick,
                    trailing = when {
                        tile.title == currentTitle -> ({ Icon(Icons.Filled.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary) })
                        external -> ({ Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null) })
                        else -> null
                    }
                )
            }
        }
        if (!external && part.isNotEmpty()) Spacer(Modifier.height(16.dp))
    }
}

/** Where an element placed in a row is set up, or null for kinds with nothing of their own to set. */
internal fun entrySettingsRoute(entry: com.bisc.freiraum.data.model.RowEntry): String? = when (entry.type) {
    com.bisc.freiraum.data.model.GridItemType.APP -> "settings/apps/edit/" + android.net.Uri.encode(entry.payload)
    com.bisc.freiraum.data.model.GridItemType.FOLDER -> "settings/folder/${entry.payload}"
    com.bisc.freiraum.data.model.GridItemType.MAP_TARGET -> "settings/elements/addresses/${entry.payload}"
    com.bisc.freiraum.data.model.GridItemType.WEBSITE -> "settings/elements/links/${entry.payload}"
    com.bisc.freiraum.data.model.GridItemType.ACTION_BUTTON -> "settings/elements/actionbuttons/${entry.payload}"
    com.bisc.freiraum.data.model.GridItemType.CATEGORY -> "settings/elements/categories/${entry.payload}"
    else -> null
}

