package com.bisc.flauncher.ui.home.search

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.bisc.flauncher.R
import com.bisc.flauncher.data.model.ActionButton
import com.bisc.flauncher.data.model.GridItemType
import com.bisc.flauncher.data.model.LauncherPageKind
import com.bisc.flauncher.data.model.PageRowType
import com.bisc.flauncher.data.model.SearchCategory
import com.bisc.flauncher.data.model.WidgetKind
import com.bisc.flauncher.data.model.isWidget
import com.bisc.flauncher.data.model.holdsWidgets
import com.bisc.flauncher.ui.home.HomeViewModel
import com.bisc.flauncher.util.matchesAllWordStarts

/** Action buttons whose name matches [query]. Their kind's name ("Aktionsbuttons") finds them all. */
@Composable
internal fun rememberActionHits(viewModel: HomeViewModel, query: String, active: Set<SearchCategory>): List<ActionButton> {
    val buttons by viewModel.actionButtons.collectAsState()
    val word = stringResource(R.string.search_filter_actions)
    return remember(query, active, buttons, word) {
        if (query.isBlank() || SearchCategory.ACTIONS !in active) emptyList()
        else buttons.filter { matchesAllWordStarts("${it.label} $word", query) }
    }
}

private val BUILT_IN_KINDS = listOf(WidgetKind.CLOCK, WidgetKind.MUSIC, WidgetKind.WEATHER, WidgetKind.NOTES, WidgetKind.CATEGORIES)

/**
 * Widgets whose kind or place matches [query]: on the pages in their order, then in folders, then
 * in the Panel. The word "Widgets" finds them all. Spacers are left out, and so are the Panel's
 * widgets while no page shows the Panel.
 */
@Composable
internal fun rememberWidgetHits(viewModel: HomeViewModel, query: String, active: Set<SearchCategory>): List<WidgetHit> {
    val context = LocalContext.current
    val rowsByPage by viewModel.rowsByPage.collectAsState()
    val pages by viewModel.allPages.collectAsState()
    val folders by viewModel.folders.collectAsState()
    val folderItems by viewModel.folderItemsByFolder.collectAsState()
    val boxes by viewModel.boxFolders.collectAsState()
    val withoutDockPanel by viewModel.pagesWithoutDockPanel.collectAsState()
    val word = stringResource(R.string.search_filter_widgets)
    val boxWord = stringResource(R.string.settings_rows_add_element_box)
    val otherWord = stringResource(R.string.widgets_android)
    val inFolder = stringResource(R.string.stack_usage_in_folder)
    val panelWord = stringResource(R.string.settings_home_panel_label)
    val dockWord = stringResource(R.string.settings_home_dock_label)
    val pageNames = pages.associate { it.id to com.bisc.flauncher.ui.pageLabel(it, pages) }
    val kindNames = BUILT_IN_KINDS.associateWith { com.bisc.flauncher.ui.settings.widgetKindLabel(it) }
    return remember(query, active, rowsByPage, pages, folders, folderItems, boxes, withoutDockPanel, pageNames, kindNames, dockWord) {
        if (query.isBlank() || SearchCategory.WIDGETS !in active) return@remember emptyList()
        // Name and symbol of a widget; null = not worth finding (a spacer).
        fun named(builtIn: Boolean, system: Boolean, payload: String): Pair<String, androidx.compose.ui.graphics.vector.ImageVector>? = when {
            builtIn -> kindNames[payload]?.let { it to com.bisc.flauncher.ui.settings.widgetKindIcon(payload) }
            system -> (payload.toIntOrNull()?.let(viewModel::getSystemWidgetInfo)?.loadLabel(context.packageManager) ?: otherWord) to Icons.Filled.Widgets
            else -> boxWord to com.bisc.flauncher.ui.settings.ELEMENT_BOX_ICON
        }
        val rowPages = pages.filter { it.kind == LauncherPageKind.ROWS }
        val hits = buildList {
            rowPages.forEach { page ->
                rowsByPage[page.id].orEmpty().forEach { row ->
                    if (!row.enabled || row.type == PageRowType.SEARCH_BAR || row.type == PageRowType.PANEL) return@forEach
                    val (title, icon) = named(row.type == PageRowType.WIDGET, row.type == PageRowType.SYSTEM_WIDGET, row.payload) ?: return@forEach
                    add(WidgetHit("row_${row.id}", title, pageNames[page.id].orEmpty(), icon, pageId = page.id))
                }
            }
            // A page's Panel and Dock keep their widgets in a folder of their own; found where they are on.
            val holders = rowPages.flatMap { rowsByPage[it.id].orEmpty() }.filter { it.holdsWidgets }
                .mapNotNull { row -> row.payload.toLongOrNull()?.let { it to row } }.toMap()
            folderItems.forEach { (folderId, items) ->
                if (folderId in boxes) return@forEach
                val folder = folders.find { it.id == folderId }
                val holder = holders[folderId]?.takeIf { row ->
                    if (row.type == PageRowType.PANEL) com.bisc.flauncher.ui.home.panelOnPage(row, row.pageId, withoutDockPanel.second)
                    else com.bisc.flauncher.ui.home.dockOnPage(row, row.pageId, withoutDockPanel.first)
                }
                if (folder == null && holder == null) return@forEach
                items.filter { it.type.isWidget }.forEach { item ->
                    val (title, icon) = named(item.type == GridItemType.WIDGET, item.type == GridItemType.SYSTEM_WIDGET, item.payload) ?: return@forEach
                    add(
                        when {
                            folder != null -> WidgetHit("item_${item.id}", title, "$inFolder ${folder.name}", icon, folderId = folder.id)
                            holder?.type == PageRowType.PANEL -> WidgetHit("item_${item.id}", title, "$panelWord · ${pageNames[holder.pageId].orEmpty()}", icon, pageId = holder.pageId, panel = true)
                            else -> WidgetHit("item_${item.id}", title, "$dockWord · ${pageNames[holder?.pageId].orEmpty()}", icon, pageId = holder?.pageId)
                        }
                    )
                }
            }
        }
        // Folders before the Panel, like on the widgets page.
        hits.sortedBy { if (it.panel) 1 else 0 }.filter { matchesAllWordStarts("${it.title} ${it.where} $word", query) }
    }
}
