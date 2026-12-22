package com.bisc.flauncher.ui.settings

import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavController
import com.bisc.flauncher.R
import com.bisc.flauncher.data.model.GridItemType
import com.bisc.flauncher.data.model.LauncherPageKind
import com.bisc.flauncher.data.model.PageRowType
import com.bisc.flauncher.ui.home.HomeViewModel

/** One place a folder or category is used, and the settings page where it sits. */
internal data class Usage(val label: String, val route: String)

/**
 * Where an element ([type] with [payload], e.g. a folder's id) is placed: in the Dock, the Panel, a
 * row of a page, the App grid or another folder. [extra] adds places that always show it.
 */
@Composable
internal fun rememberUsages(type: GridItemType, payload: String, home: HomeViewModel, extra: List<Usage> = emptyList()): List<Usage> {
    val rowsByPage by home.rowsByPage.collectAsState()
    val entriesByRow by home.rowEntriesByRow.collectAsState()
    val pages by home.allPages.collectAsState()
    val folders by home.folders.collectAsState()
    val folderItems by home.folderItemsByFolder.collectAsState()
    val gridFolders by home.appGridFolderIds.collectAsState()
    val categories by home.resolvedCategories.collectAsState()
    val dock = stringResource(R.string.settings_home_dock_label)
    val panel = stringResource(R.string.settings_home_panel_label)
    val rowWord = stringResource(R.string.stack_usage_row)
    val inFolder = stringResource(R.string.stack_usage_in_folder)
    val grid = stringResource(R.string.settings_pages_app_grid)
    val out = mutableListOf<Usage>()
    rowsByPage.forEach { (pageId, rows) ->
        val page = pages.find { it.id == pageId } ?: return@forEach
        val name = com.bisc.flauncher.ui.pageLabel(page, pages)
        val boxes = rows.filter { it.type == PageRowType.ELEMENT_BOX }
        rows.forEach { row ->
            if (entriesByRow[row.id].orEmpty().none { it.type == type && it.payload == payload }) return@forEach
            out += when (row.type) {
                PageRowType.SEARCH_BAR -> Usage("$name · $dock", "settings/pages/$pageId/home/layout/dock/elements")
                PageRowType.PANEL -> Usage("$name · $panel", "settings/pages/$pageId/home/panel/elements")
                else -> Usage("$name · $rowWord ${boxes.indexOf(row) + 1}", "settings/pages/$pageId/rows/${row.id}/elementbox")
            }
        }
    }
    if (type == GridItemType.FOLDER && payload.toLongOrNull() in gridFolders && pages.any { it.kind == LauncherPageKind.APP_GRID }) {
        out += Usage(grid, "settings/app_grid")
    }
    // An Element-Box in a folder or the Panel keeps its elements in a folder of its own.
    val boxItems = folderItems.values.flatten().filter { it.type == GridItemType.ELEMENT_BOX }.associateBy { it.payload.toLongOrNull() }
    val boxWord = stringResource(R.string.settings_rows_add_element_box)
    folderItems.forEach { (folderId, items) ->
        if (items.none { it.type == type && it.payload == payload }) return@forEach
        val folder = folders.find { it.id == folderId }
        val box = boxItems[folderId]
        when {
            folder != null -> out += Usage("$inFolder ${folder.name}", "settings/folder/$folderId")
            box != null -> {
                val where = folders.find { it.id == box.folderId }?.let { "$inFolder ${it.name}" } ?: panel
                out += Usage("$where · $boxWord", "settings/folder/${box.folderId}/widget/${box.id}")
            }
        }
    }
    val inCategory = stringResource(R.string.stack_usage_in_category)
    val automatic = stringResource(R.string.stack_usage_automatic)
    categories.forEach { r ->
        if (r.members.any { it.type == type && it.payload == payload }) {
            val auto = if (r.category.smartRule != null) " ($automatic)" else ""
            out += Usage("$inCategory ${r.category.name}$auto", "settings/elements/categories/${r.category.id}")
        }
    }
    return extra + out.distinct()
}

/** What can be added where: rows take every element, folders and categories only what they show. */
internal fun addPlaces(type: GridItemType): Triple<Boolean, Boolean, Boolean> = when (type) {
    GridItemType.APP, GridItemType.ACTION_BUTTON, GridItemType.MAP_TARGET, GridItemType.WEBSITE -> Triple(true, true, true)
    GridItemType.FOLDER, GridItemType.CATEGORY -> Triple(true, true, false)
    else -> Triple(false, false, false)
}

/** "Usage", or "Uses" for more than one. */
@Composable
internal fun usageTitle(count: Int): String = stringResource(if (count > 1) R.string.stack_usages_title else R.string.stack_usage_title)

/** The places as a list, each a way there; with none, a line that says so. With [home], a row at
 *  the end adds the element ([type], [payload]) to one more place. */
@Composable
internal fun UsagesGroup(
    usages: List<Usage>,
    navController: NavController,
    type: GridItemType? = null,
    payload: String? = null,
    home: HomeViewModel? = null,
    title: String? = usageTitle(usages.size)
) {
    var adding by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    val (rows, inFolders, inCategories) = type?.let(::addPlaces) ?: Triple(false, false, false)
    val canAdd = home != null && payload != null && rows
    val none = stringResource(R.string.stack_usage_none)
    // Nowhere yet: said in the heading; inside only the way to place it.
    SettingsPreferenceGroup(title = title, icon = Icons.Filled.Place, summary = if (usages.isEmpty()) none else null) {
        if (usages.isEmpty() && !canAdd) {
            SettingsPreference(icon = null, title = stringResource(R.string.stack_usage_none), onClick = null, trailing = null)
        }
        usages.forEach { u ->
            SettingsPreference(
                icon = null,
                title = u.label,
                onClick = { navController.navigate(u.route) },
                trailing = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null) }
            )
        }
        if (canAdd) {
            SettingsPreference(
                icon = Icons.Filled.Add,
                title = stringResource(R.string.stack_usage_add),
                summary = stringResource(when {
                    inCategories -> R.string.stack_add_where_all
                    inFolders -> R.string.stack_add_where_page_folder
                    else -> R.string.stack_add_where_page
                }),
                onClick = { adding = true },
                trailing = null
            )
        }
    }
    if (adding && home != null && type != null && payload != null) AddElementPanel(type, payload, home) { adding = false }
}

/** One place an element can go: a row (Dock, Panel, element box), a folder or a category. */
private class AddTarget(val label: String, val section: String, val inside: Boolean, val add: () -> Unit)

/**
 * Where an element can be put: the Dock, the Panel, every element box of a page, and where they
 * show it, every folder and every category that is not filled by a rule. Where it is already, it shows
 * ticked and stays as it is.
 */
@Composable
internal fun AddElementPanel(type: GridItemType, payload: String, home: HomeViewModel, onDismiss: () -> Unit) {
    val rowsByPage by home.rowsByPage.collectAsState()
    val entriesByRow by home.rowEntriesByRow.collectAsState()
    val pages by home.pages.collectAsState()
    val allPages by home.allPages.collectAsState()
    val folders by home.folders.collectAsState()
    val folderItems by home.folderItemsByFolder.collectAsState()
    val categories by home.resolvedCategories.collectAsState()
    val dock = stringResource(R.string.settings_home_dock_label)
    val panel = stringResource(R.string.settings_home_panel_label)
    val boxWord = stringResource(R.string.stack_add_box)
    val sPages = stringResource(R.string.stack_add_section_pages)
    val sFolders = stringResource(R.string.stack_add_section_folders)
    val sCategories = stringResource(R.string.stack_add_section_categories)
    val (_, inFolders, inCategories) = addPlaces(type)
    // A folder never goes into itself or into one of its own subfolders.
    val blocked = if (type == GridItemType.FOLDER) buildSet {
        val start = payload.toLongOrNull()
        val todo = ArrayDeque(listOfNotNull(start))
        while (todo.isNotEmpty()) {
            val id = todo.removeFirst()
            if (add(id)) folderItems[id].orEmpty().filter { it.type == GridItemType.FOLDER }.mapNotNullTo(todo) { it.payload.toLongOrNull() }
        }
    } else emptySet()
    val targets = buildList {
        pages.forEach { page ->
            val rows = rowsByPage[page.id].orEmpty().filter { it.enabled }.sortedBy { it.orderIndex }
            val boxes = rows.filter { it.type == PageRowType.ELEMENT_BOX }
            val name = com.bisc.flauncher.ui.pageLabel(page, allPages)
            rows.forEach { row ->
                val label = when (row.type) {
                    // Each page has its own Dock and Panel.
                    PageRowType.SEARCH_BAR -> "$name · $dock"
                    PageRowType.PANEL -> "$name · $panel"
                    PageRowType.ELEMENT_BOX -> "$name · $boxWord ${boxes.indexOf(row) + 1}"
                    else -> return@forEach
                }
                val inside = entriesByRow[row.id].orEmpty().any { it.type == type && it.payload == payload }
                add(AddTarget(label, sPages, inside) { home.addElementToRow(row.id, type, payload) })
            }
        }
        if (inFolders) folders.filter { it.id !in blocked }.sortedBy { it.name.lowercase() }.forEach { folder ->
            val inside = folderItems[folder.id].orEmpty().any { it.type == type && it.payload == payload }
            add(AddTarget(folder.name, sFolders, inside) { home.addElementToFolder(folder.id, type, payload) })
        }
        if (inCategories) categories.filter { it.category.smartRule == null }.forEach { r ->
            val inside = r.members.any { it.type == type && it.payload == payload }
            add(AddTarget(r.category.name, sCategories, inside) { home.setCategoryMember(r.category.id, type, payload, true) })
        }
    }
    ChoicePanel(
        title = stringResource(R.string.stack_add_panel_title),
        options = targets.map { t ->
            ChoiceOption(
                label = t.label,
                selected = t.inside,
                summary = t.section,
                onClick = { if (!t.inside) t.add(); onDismiss() }
            )
        },
        onDismiss = onDismiss
    )
}

