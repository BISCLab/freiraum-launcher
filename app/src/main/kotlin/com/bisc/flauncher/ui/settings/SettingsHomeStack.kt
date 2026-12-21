package com.bisc.flauncher.ui.settings

import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.CropFree
import androidx.compose.material.icons.filled.VerticalAlignBottom
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.material.icons.filled.Gesture
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.bisc.flauncher.R
import com.bisc.flauncher.data.model.DockVisibilityMode
import com.bisc.flauncher.data.model.ElementAppearance
import com.bisc.flauncher.data.model.ElementFillMode
import com.bisc.flauncher.data.model.PageRow
import com.bisc.flauncher.data.model.PageRowType
import com.bisc.flauncher.data.model.appearance
import com.bisc.flauncher.data.model.dockRows
import com.bisc.flauncher.data.model.panelRows
import com.bisc.flauncher.data.model.DockStandIn
import com.bisc.flauncher.data.model.withAppearance
import com.bisc.flauncher.ui.home.HomeViewModel
import com.bisc.flauncher.ui.home.LocalAppIconLoader
import com.bisc.flauncher.ui.home.LocalRowUnitHeight
import com.bisc.flauncher.ui.home.LocalSurfaceIsDark
import com.bisc.flauncher.ui.home.PageRowDimens
import com.bisc.flauncher.ui.home.dock.BackgroundFill
import com.bisc.flauncher.ui.home.dock.DockDimens
import com.bisc.flauncher.ui.home.dock.DockPanelSurface
import com.bisc.flauncher.ui.home.dock.FreeEdge
import com.bisc.flauncher.ui.home.dock.freeEdgeBorder
import com.bisc.flauncher.ui.home.dock.resolveElementColors
import com.bisc.flauncher.ui.home.search.rememberSurfaceIsDark
import com.bisc.flauncher.ui.stackElement

/**
 * A page of the carousel as a card stack: the page built from its real rows, with the Panel and
 * the Dock, a number on each, the list of parts, and the options of the chosen one. On the start
 * page the Panel and the Dock are its own; on any other page they are the start page's, shown or
 * left out here. Order, Panel and Dock are a draft until Save; what a row holds, and new rows,
 * change right away.
 */
@Composable
fun SettingsHomeStackScreen(
    pageId: Long,
    navController: NavController,
    onBack: () -> Unit,
    startElement: String? = null,
    /** The tab opened first on [startElement] (e.g. a row's contents). */
    startTab: Int = 0,
    home: HomeViewModel = hiltViewModel()
) {
    val draft: StackDraft = viewModel()
    val page = rememberPageDraft(draft, home, pageId)
    val rowsByPage by home.rowsByPage.collectAsState()
    val pages by home.pages.collectAsState()
    val thisPage = pages.find { it.id == pageId }
    val isHome = thisPage?.isHome != false
    val homeId = pages.find { it.isHome }?.id ?: pageId
    val rows = rowsByPage[pageId].orEmpty()
    // The Panel and the Dock are the start page's, also on every other page.
    val homeRows = rowsByPage[homeId].orEmpty()
    val savedDock = homeRows.find { it.type == PageRowType.SEARCH_BAR }
    val savedPanel = homeRows.find { it.type == PageRowType.PANEL }
    val savedOthers = rows.filter { it.type != PageRowType.SEARCH_BAR && it.type != PageRowType.PANEL }
    // Another page can leave them out.
    val withoutDockPanel by home.pagesWithoutDockPanel.collectAsState()
    val showsDock = draft.field("shows_dock", pageId !in withoutDockPanel.first) { home.setPageShowsDock(pageId, it) }
    val showsPanel = draft.field("shows_panel", pageId !in withoutDockPanel.second) { home.setPageShowsPanel(pageId, it) }
    val standIns by home.pageDockStandIns.collectAsState()
    val standIn = draft.field("dock_stand_in", standIns[pageId] ?: DockStandIn.NONE) { home.setPageDockStandIn(pageId, it) }
    val dockSearchLook = draft.field("dock_search_look", home.searchBarLook(com.bisc.flauncher.data.model.SearchBars.DOCK).collectAsState().value) { home.setSearchBarLook(com.bisc.flauncher.data.model.SearchBars.DOCK, it) }
    var addingRow by remember { mutableStateOf(false) }
    // Room left on the page as stored, counted like adding a row counts it; unknown = allowed.
    val freeUnits by androidx.compose.runtime.produceState<Int?>(null, pageId, savedOthers) { value = home.freeRowUnits(pageId) }
    var confirmingRemove by remember { mutableStateOf(false) }
    val settingsVm: SettingsViewModel = hiltViewModel()
    // What the search field widget looks in: one setting for the widget on every page.
    val widgetScope = searchScopeDraft(draft, settingsVm, com.bisc.flauncher.data.model.SearchScopes.HOME)

    // Only what the stack itself changes is kept, and put onto the row as it is stored at Save, so
    // a change made meanwhile on a page of its own (the Panel's rows, the Dock's elements) stays.
    val panelEdit = draft.field("panel", savedPanel?.edit()) { e -> if (e != null && savedPanel != null) home.saveRow(savedPanel.with(e)) }
    val dockEdit = draft.field("dock", savedDock?.edit()) { e -> if (e != null && savedDock != null) home.saveRow(savedDock.with(e)) }
    val panel = savedPanel?.let { r -> panelEdit.value?.let { r.with(it) } ?: r }
    val dock = savedDock?.let { r -> dockEdit.value?.let { r.with(it) } ?: r }
    val order = draft.field("order", savedOthers.map { it.id }) {}
    // Rows added elsewhere meanwhile come last.
    val others = order.value.mapNotNull { id -> savedOthers.find { it.id == id } } + savedOthers.filter { it.id !in order.value }
    // Each row is one draft, written together with its place at Save, so the two never cross.
    fun drafted(r: PageRow) = DraftField(draft, "row:${r.id}", r).value
    draft.saveTogether("rows") {
        others.forEachIndexed { i, r ->
            val written = drafted(r).copy(orderIndex = i)
            if (written != r) home.saveRow(written)
        }
    }

    val dark = rememberSurfaceIsDark(ElementAppearance(fillMode = ElementFillMode.NONE), draft.shownBackground(page.shown))
    val off = stringResource(R.string.stack_summary_off)

    fun move(row: PageRow, delta: Int) {
        val ids = others.map { it.id }.toMutableList()
        val from = ids.indexOf(row.id)
        val to = from + delta
        if (from < 0 || to !in ids.indices) return
        ids.add(to, ids.removeAt(from))
        order.value = ids
    }

    @Composable
    fun LinkRow(title: String, summary: String?, route: String) {
        SettingsPreference(
            icon = null,
            title = title,
            summary = summary,
            onClick = { navController.navigate(route) },
            trailing = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null) }
        )
    }

    fun tabFor(id: String) = if (id == startElement) startTab else 0

    /** One row's options: its contents, form or size, its look, and its place on the page. */
    @Composable
    fun ColumnScope.RowTabs(saved: PageRow, index: Int) {
        val field = draft.field("row:${saved.id}", saved) {}
        val row = field.value
        var removing by remember(saved.id) { mutableStateOf(false) }
        val place: @Composable ColumnScope.() -> Unit = {
            SettingsPreferenceGroup(title = stringResource(R.string.settings_search_bar_position_label), icon = Icons.Filled.VerticalAlignBottom) {
                SettingsPreference(
                    icon = null,
                    title = stringResource(R.string.stack_row_position_value, index + 1, others.size),
                    onClick = null,
                    trailing = {
                        Row {
                            IconButton(onClick = { move(saved, -1) }, enabled = index > 0) {
                                Icon(Icons.Filled.KeyboardArrowUp, contentDescription = stringResource(R.string.settings_move_up))
                            }
                            IconButton(onClick = { move(saved, 1) }, enabled = index < others.lastIndex) {
                                Icon(Icons.Filled.KeyboardArrowDown, contentDescription = stringResource(R.string.settings_move_down))
                            }
                        }
                    }
                )
            }
            SettingsPreferenceGroup {
                SettingsPreference(icon = Icons.Filled.DeleteOutline, title = stringResource(R.string.settings_rows_remove), onClick = { removing = true }, trailing = null)
            }
        }
        if (saved.type == PageRowType.ELEMENT_BOX) {
            StackTabs(listOf(
                StackTab(stringResource(R.string.section_content), TabIcons.Content) { ElementBoxContent(row, navController, home) },
                StackTab(stringResource(R.string.row_tab_form), TabIcons.Form) { ElementBoxForm(row) { field.value = it } },
                StackTab(stringResource(R.string.icons_tab_look), TabIcons.Look) {
                    ElementAppearanceSection(row.appearance(), { field.value = row.withAppearance(it) }, corner = row.cornerRadiusPercent, onCornerChange = { field.value = row.copy(cornerRadiusPercent = it) })
                },
                StackTab(stringResource(R.string.row_tab_row), TabIcons.Row, place)
            ), start = tabFor("row_${saved.id}"))
        } else {
            val limits = rememberWidgetLimits(pageId, row, home)
            val configKey = com.bisc.flauncher.data.model.CategoryWidgetConfig.keyFor(saved)
            val configs by home.categoryWidgetConfigs.collectAsState()
            val config = draft.field("catcfg:$configKey", configs[configKey] ?: com.bisc.flauncher.data.model.CategoryWidgetConfig()) { home.setCategoryWidgetConfig(configKey, it) }
            fun part(p: WidgetPart): @Composable ColumnScope.() -> Unit = {
                WidgetParts(p, row, { field.value = it }, config.value, { config.value = it }, limits.minSpan, limits.maxSpan, limits.heightPxRange, limits.gridUnit, true, navController, home)
            }
            StackTabs(listOfNotNull(
                StackTab(stringResource(R.string.row_tab_size), TabIcons.Size, part(WidgetPart.SIZE)),
                if (row.widgetHasLook()) StackTab(stringResource(R.string.icons_tab_look), TabIcons.Look, part(WidgetPart.LOOK)) else null,
                if (row.widgetHasOwn()) StackTab(stringResource(R.string.row_tab_widget), TabIcons.Widget, part(WidgetPart.OWN)) else null,
                StackTab(stringResource(R.string.row_tab_row), TabIcons.Row, place)
            ), start = tabFor("row_${saved.id}"))
        }
        if (removing) {
            com.bisc.flauncher.ui.home.ConfirmRemoveDialog(
                label = rowLabel(row),
                onConfirm = { removing = false; home.removeRow(saved) },
                onDismiss = { removing = false }
            )
        }
    }

    @Composable
    fun RowLook(row: PageRow, onChange: (PageRow) -> Unit) {
        ElementAppearanceSection(row.appearance(), { onChange(row.withAppearance(it)) }, corner = row.cornerRadiusPercent, onCornerChange = { onChange(row.copy(cornerRadiusPercent = it)) })
    }

    val elements = buildList {
        add(StackElement(
            id = "page", number = 0,
            title = stringResource(R.string.settings_search_page_label),
            summary = stringResource(R.string.stack_page_summary_home),
            draftKeys = page.keys
        ) {
            PageStackOptions(page, null, navController, home)
            SettingsGroupLabel(stringResource(R.string.stack_name_label))
            pages.find { it.id == pageId }?.let { p ->
                SettingsPreferenceGroup {
                    PageIdentityRows(
                        page = p,
                        pages = pages,
                        onOpenIcon = { navController.navigate("settings/pages/$pageId/icon") },
                        onRename = { name -> home.renamePage(pageId, name) }
                    )
                }
            }
            if (!isHome && thisPage != null) {
                SettingsPreferenceGroup {
                    SettingsPreference(icon = Icons.Filled.DeleteOutline, title = stringResource(R.string.settings_pages_remove), onClick = { confirmingRemove = true }, trailing = null)
                }
            }
        })
        panel?.let { row ->
            // Like the Dock: every page, Home too, decides for itself whether the Panel is on it.
            val here = showsPanel.value
            if (!isHome) add(StackElement(
                id = "panel", number = 1,
                title = stringResource(R.string.settings_home_panel_label),
                summary = if (row.enabled && here) stringResource(R.string.stack_summary_only_panel) else off,
                shown = row.enabled && here,
                state = PANEL,
                draftKeys = listOf("shows_panel"),
                anchor = Offset(0.92f, 1f),
            ) {
                StackShowSwitch(stringResource(R.string.stack_on_this_page), showsPanel.value, { showsPanel.value = it }, summary = stringResource(R.string.stack_from_start_page))
                SettingsPreferenceGroup {
                    LinkRow(stringResource(R.string.stack_set_up_panel), null, "settings/pages/$homeId/home/panel")
                }
            }) else add(StackElement(
                id = "panel", number = 1,
                title = stringResource(R.string.settings_home_panel_label),
                summary = if (row.enabled && here) stringResource(R.string.stack_summary_only_panel) else off,
                shown = row.enabled && here,
                state = PANEL,
                draftKeys = listOf("panel", "shows_panel"),
                anchor = Offset(0.92f, 1f),
            ) {
                // Only this page; a Panel switched off everywhere before comes back with it.
                StackShowSwitch(stringResource(R.string.stack_on_this_page), row.enabled && here, { on ->
                    showsPanel.value = on
                    if (on && !row.enabled) panelEdit.value = row.copy(enabled = true).edit()
                })
                StackDimmed(!row.enabled) {
                    StackTabs(listOf(
                        StackTab(stringResource(R.string.section_content), TabIcons.Content) { PanelContent(homeId, navController, home, row.appearance(), row.cornerRadiusPercent) },
                        StackTab(stringResource(R.string.icons_tab_look), TabIcons.Look) { RowLook(row) { panelEdit.value = it.edit() } }
                    ), start = tabFor("panel"))
                }
            })
        }
        others.forEachIndexed { index, row ->
            val label = rowLabel(row)
            val twin = others.count { rowLabel(it) == label } > 1
            add(StackElement(
                id = "row_${row.id}", number = index + 2,
                title = if (twin) "$label ${others.filter { rowLabel(it) == label }.indexOf(row) + 1}" else label,
                summary = stringResource(R.string.stack_row_position_value, index + 1, others.size),
                draftKeys = listOf("order", "row:${row.id}"),
                anchor = Offset(0.92f, 0.5f)
            ) { RowTabs(row, index) })
        }
        dock?.let { row ->
            // Every page, Home too, decides for itself whether the Dock is on it.
            val here = showsDock.value
            val inPlace = com.bisc.flauncher.ui.home.standInOnPage(row, row.enabled && here, standIn.value)
            val offSummary = when (inPlace) {
                DockStandIn.SEARCH -> stringResource(R.string.dock_search_widget)
                DockStandIn.BLANK -> stringResource(R.string.dock_stand_in_blank)
                DockStandIn.NONE -> off
            }
            if (!isHome) add(StackElement(
                id = "dock", number = others.size + 2,
                title = stringResource(R.string.settings_home_dock_label),
                summary = if (row.enabled && here) dockVisibilityModeLabel(row.dockVisibilityMode) else offSummary,
                shown = (row.enabled && here) || inPlace != DockStandIn.NONE,
                draftKeys = listOf("shows_dock", "dock_stand_in"),
                anchor = Offset(0.92f, 0f),
            ) {
                StackShowSwitch(stringResource(R.string.stack_on_this_page), showsDock.value, { showsDock.value = it }, summary = stringResource(R.string.stack_from_start_page))
                if (!(row.enabled && here)) DockStandInChoice(standIn.value) { standIn.value = it }
                SettingsPreferenceGroup {
                    LinkRow(stringResource(R.string.stack_set_up_dock), null, "settings/pages/$homeId/home/layout/dock")
                }
            }) else add(StackElement(
                id = "dock", number = others.size + 2,
                title = stringResource(R.string.settings_home_dock_label),
                summary = if (row.enabled && here) dockVisibilityModeLabel(row.dockVisibilityMode) else offSummary,
                shown = (row.enabled && here) || inPlace != DockStandIn.NONE,
                draftKeys = listOf("dock", "shows_dock", "dock_stand_in"),
                anchor = Offset(0.92f, 0f),
            ) {
                // Only this page; a Dock switched off everywhere before comes back with it.
                StackShowSwitch(stringResource(R.string.stack_on_this_page), row.enabled && here, { on ->
                    showsDock.value = on
                    if (on && !row.enabled) dockEdit.value = row.copy(enabled = true).edit()
                })
                if (!(row.enabled && here)) DockStandInChoice(standIn.value) { standIn.value = it }
                StackDimmed(!row.enabled) {
                    StackTabs(listOf(
                        StackTab(stringResource(R.string.section_content), TabIcons.Content) { DockContent(homeId, navController, home, row.appearance(), row.cornerRadiusPercent) },
                        StackTab(stringResource(R.string.icons_tab_look), TabIcons.Look) { RowLook(row) { dockEdit.value = it.edit() } },
                        StackTab(stringResource(R.string.settings_dock_visibility_label), TabIcons.Visibility) {
                            SettingsPreferenceGroup {
                                DockVisibilityMode.entries.forEach { mode ->
                                    RadioPreference(dockVisibilityModeLabel(mode), mode, row.dockVisibilityMode, onSelect = { dockEdit.value = row.copy(dockVisibilityMode = it).edit() })
                                }
                            }
                        }
                    ), start = tabFor("dock"))
                }
            })
        }
        // The search field widget in the Dock's place, set up right here.
        if (dock != null && !(dock.enabled && showsDock.value) && standIn.value == DockStandIn.SEARCH) {
            add(StackElement(
                id = "dock_search", number = others.size + 3,
                title = stringResource(R.string.dock_search_widget),
                summary = stringResource(R.string.dock_search_widget_where),
                draftKeys = listOf("dock_search_look", "dock_stand_in", "search_scope"),
                anchor = Offset(0.5f, 0.97f),
            ) {
                SearchScopeSection(com.bisc.flauncher.data.model.SearchScopes.HOME, widgetScope.value, { widgetScope.value = it }, settingsVm)
                DockSearchWidgetOptions(dockSearchLook.value) { dockSearchLook.value = it }
                SettingsPreferenceGroup {
                    SettingsPreference(icon = Icons.Filled.Delete, title = stringResource(R.string.dock_search_widget_remove), onClick = { standIn.value = DockStandIn.NONE }, trailing = null)
                }
            })
        }
        // How this page answers swipes and the other gestures; each page has its own.
        val gesturesSection = stringResource(R.string.stack_gestures_section)
        add(StackElement(
            id = GESTURE_SWIPES, number = 0,
            title = stringResource(R.string.swipe_title),
            summary = swipeSummary(pageId, home, settingsVm),
            section = gesturesSection,
            leading = { AreaSymbol(SwipeIcon, null, 32.dp) }
        ) { SwipeEditor(pageId, home, settingsVm) })
        add(StackElement(
            id = GESTURE_MORE, number = 0,
            title = stringResource(R.string.gestures_more),
            summary = pageGesturesSummary(pageId, home),
            section = gesturesSection,
            leading = { AreaSymbol(androidx.compose.material.icons.Icons.Filled.Gesture, null, 32.dp) }
        ) { PageGestureRows(pageId, home, settingsVm) })
    }

    CompositionLocalProvider(LocalSurfaceIsDark provides dark) {
        SettingsCardStackScreen(
            title = thisPage?.let { com.bisc.flauncher.ui.pageLabel(it, pages) } ?: stringResource(R.string.settings_pages_home),
            navController = navController,
            onBack = onBack,
            draft = draft,
            elements = elements,
            states = if (panel != null) listOf("normal" to stringResource(R.string.stack_state_normal), PANEL to stringResource(R.string.stack_state_panel)) else emptyList(),
            // Below the last row, where a new row lands; the Dock stays last.
            listAdd = StackListAdd(
                stringResource(R.string.settings_rows_add),
                after = elements.lastOrNull { it.id != "dock" && it.section == null }?.id,
                blockedBy = stringResource(R.string.stack_page_full).takeIf { freeUnits == 0 }
            ) { addingRow = true },
            startElement = startElement
        ) { state, _ ->
            HomeReplica(
                background = draft.shownBackground(page.shown),
                home = home,
                pageId = pageId,
                page = page,
                dark = dark,
                rows = others.map { drafted(it) },
                panel = panel?.takeIf { state == PANEL },
                dock = dock,
                dockHere = dock?.enabled == true && showsDock.value,
                standIn = standIn.value
            )
        }
    }

    // The "+" also brings back the Dock and the Panel where this page has them off.
    PageRowAdding(
        pageId, home, addingRow, onDone = { addingRow = false },
        onDock = dock?.takeIf { !(it.enabled && showsDock.value) && (isHome || it.enabled) }?.let { row ->
            {
                showsDock.value = true
                if (!row.enabled) dockEdit.value = row.copy(enabled = true).edit()
            }
        },
        onPanel = panel?.takeIf { !(it.enabled && showsPanel.value) && (isHome || it.enabled) }?.let { row ->
            {
                showsPanel.value = true
                if (!row.enabled) panelEdit.value = row.copy(enabled = true).edit()
            }
        }
    )
    if (confirmingRemove && thisPage != null) {
        val context = androidx.compose.ui.platform.LocalContext.current
        com.bisc.flauncher.ui.home.ConfirmRemoveDialog(
            label = com.bisc.flauncher.ui.pageLabel(thisPage, pages),
            onConfirm = { confirmingRemove = false; home.removePage(context, thisPage); onBack() },
            onDismiss = { confirmingRemove = false }
        )
    }
}

/** Gestures asked for without a page (the settings search, older links): the start screen's,
 *  with [element] open. */
@Composable
fun SettingsHomeGesturesScreen(navController: NavController, element: String, home: HomeViewModel = hiltViewModel()) {
    val pages by home.pages.collectAsState()
    val homeId = pages.find { it.isHome }?.id ?: return
    SettingsHomeStackScreen(pageId = homeId, navController = navController, onBack = { navController.popBackStack() }, startElement = element, home = home)
}

private const val PANEL = "panel"

/** The page's gesture parts in its list, also for links from elsewhere. */
internal const val GESTURE_SWIPES = "gest_swipe"
internal const val GESTURE_MORE = "gest_more"

/** What the stack changes on the Panel and Dock rows. */
private data class RowEdit(val enabled: Boolean, val look: ElementAppearance, val corner: Int, val visibility: DockVisibilityMode)

private fun PageRow.edit() = RowEdit(enabled, appearance(), cornerRadiusPercent, dockVisibilityMode)

private fun PageRow.with(e: RowEdit): PageRow = withAppearance(e.look).copy(enabled = e.enabled, cornerRadiusPercent = e.corner, dockVisibilityMode = e.visibility)

/** The Home page as on the home screen, from its own parts: the rows, the Dock at the bottom and,
 *  while open, the Panel from the top. Every part is drawn, also the ones switched off. */
@Composable
private fun HomeReplica(
    background: com.bisc.flauncher.data.model.BackgroundConfig,
    home: HomeViewModel,
    pageId: Long,
    page: PageDraft,
    dark: Boolean,
    rows: List<PageRow>,
    panel: PageRow?,
    dock: PageRow?,
    /** Whether the Dock is on this page; without it the rows grow into its room, unless [standIn] keeps it. */
    dockHere: Boolean,
    standIn: DockStandIn
) {
    val entriesByRow by home.rowEntriesByRow.collectAsState()
    val folders by home.folders.collectAsState()
    val folderItems by home.folderItemsByFolder.collectAsState()
    val mapTargets by home.savedMapTargets.collectAsState()
    val websites by home.pinnedWebsites.collectAsState()
    val allPages by home.allPages.collectAsState()
    val contacts by home.pinnedContacts.collectAsState()
    val buttons by home.actionButtons.collectAsState()
    val iconScale by home.iconSizeScale.collectAsState()
    val unitCounts by home.rowUnitCounts.collectAsState()
    val panelWidgets by home.panelWidgets.collectAsState()
    val ink = resolveElementColors(ElementAppearance(fillMode = ElementFillMode.NONE), dark).contentColor
    val statusTop = replicaStatusHeight()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    @Composable
    fun Entries(row: PageRow, entries: List<com.bisc.flauncher.data.model.RowEntry>, shape: List<Int>, dockLike: Boolean) {
        com.bisc.flauncher.ui.home.GridEntries(
            entries = entries,
            columns = 1,
            rowColumns = shape,
            fixedSlots = true,
            referenceColumnCount = if (dockLike) DockDimens.REFERENCE_SLOT_COUNT else null,
            rowGap = if (dockLike) DockDimens.rowGap else 0.dp,
            folders = folders,
            folderItemsByFolder = folderItems,
            savedMapTargets = mapTargets,
            pinnedWebsites = websites,
            pages = allPages,
            loadIcon = home::loadIcon,
            loadPackIcon = home::loadPackIcon,
            resolveLabel = home::resolveLabel,
            onFolderClick = {},
            onShortcutClick = {},
            onOpenPageLink = { _, _ -> },
            pinnedContacts = contacts,
            loadContactPhoto = home::loadContactPhoto,
            actionButtons = buttons,
            showLabels = row.showLabels,
            labelColor = row.appearance().contentColor?.let { Color(it) } ?: Color.White,
            iconSizeScale = iconScale
        )
    }

    CompositionLocalProvider(
        LocalAppIconLoader provides home.iconLoader,
        // The real widgets keep their one view on the home screen; here they show as empty cards.
        com.bisc.flauncher.ui.home.widgets.LocalHostAppWidgets provides false
    ) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            BackgroundFill(background, Modifier.fillMaxSize())
            val top = replicaTopInset(page.hideStatus.value) + 16.dp
            val inPlace = com.bisc.flauncher.ui.home.standInOnPage(dock, dockHere, standIn)
            val keepsRoom = com.bisc.flauncher.ui.home.keepsDockRoom(dock, dockHere, standIn)
            val reserve = dock?.takeIf { keepsRoom }?.let { DockDimens.height(it) + PageRowDimens.rowSpacing + navBottom } ?: (navBottom + 16.dp)
            // The same layout as the page: where the Dock's room is free, the rows grow into it (see PageGrid).
            val viewport = maxHeight - top - reserve
            val count = unitCounts[pageId] ?: 0
            val layout = com.bisc.flauncher.ui.home.pageRowLayout(viewport, count, dock, keepsRoom)
            // As on the home screen, the open Panel hides the page's rows.
            if (panel == null) CompositionLocalProvider(LocalRowUnitHeight provides layout.unit, com.bisc.flauncher.ui.home.LocalRowSpacing provides layout.spacing) {
                com.bisc.flauncher.ui.home.PageRowsColumn(
                    rows = rows,
                    entriesByRow = entriesByRow,
                    folders = folders,
                    folderItemsByFolder = folderItems,
                    savedMapTargets = mapTargets,
                    pinnedWebsites = websites,
                    pages = allPages,
                    loadIcon = home::loadIcon,
                    loadPackIcon = home::loadPackIcon,
                    resolveLabel = home::resolveLabel,
                    onFolderClick = {},
                    iconSizeScale = iconScale,
                    modifier = Modifier
                        .fillMaxWidth()
                        .wrapContentWidth(Alignment.CenterHorizontally)
                        .widthIn(max = com.bisc.flauncher.ui.MaxContentWidth)
                        .padding(top = top, bottom = reserve)
                )
            }
            if (dock != null && inPlace != DockStandIn.NONE) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
                    androidx.compose.runtime.CompositionLocalProvider(androidx.compose.material3.LocalContentColor provides ink) {
                        com.bisc.flauncher.ui.home.DockStandInBar(
                            standIn = inPlace,
                            viewModel = home,
                            onSearch = {},
                            bottomSpace = com.bisc.flauncher.ui.home.dockStandInBottom(dock, navBottom),
                            // An empty row is shown faintly here, so it can be found.
                            markBlank = true
                        )
                    }
                }
            } else if (dock != null) {
                val look = dock.appearance()
                val radius = 28.dp * (dock.cornerRadiusPercent.coerceIn(0, 100) / 100f)
                DockPanelSurface(
                    appearance = look.copy(borderEnabled = false),
                    shape = RoundedCornerShape(topStart = radius, topEnd = radius),
                    effectTarget = "dock",
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .widthIn(max = com.bisc.flauncher.ui.MaxContentWidth)
                        .fillMaxWidth()
                        .height(DockDimens.shownHeight(dock) + navBottom)
                        .stackElement("dock")
                        .then(if (look.borderEnabled) Modifier.freeEdgeBorder(resolveElementColors(look).borderWidth, resolveElementColors(look).borderColor, radius, FreeEdge.TOP) else Modifier)
                ) {
                    Column(
                        verticalArrangement = Arrangement.Top,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(start = DockDimens.innerHorizontalPadding, end = DockDimens.innerHorizontalPadding, top = DockDimens.topPadding, bottom = DockDimens.innerVerticalPadding + navBottom)
                    ) { Entries(dock, entriesByRow[dock.id].orEmpty(), dock.dockRows(), dockLike = true) }
                }
            }
            if (panel != null) {
                // The same dimming as behind the real Panel.
                Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.45f)))
                val look = panel.appearance()
                val radius = 28.dp * (panel.cornerRadiusPercent.coerceIn(0, 100) / 100f)
                val shape = panel.panelRows()
                val widgetsHeight = panelWidgets.fold(0.dp) { sum, item -> sum + PageRowDimens.spanHeight(PageRowDimens.rowUnitHeight, item.spanY) + 8.dp }
                DockPanelSurface(
                    appearance = look.copy(borderEnabled = false),
                    shape = RoundedCornerShape(bottomStart = radius, bottomEnd = radius),
                    effectTarget = "panel",
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .widthIn(max = com.bisc.flauncher.ui.MaxContentWidth)
                        .fillMaxWidth()
                        .height((96.dp * shape.size + 64.dp + widgetsHeight).coerceIn(140.dp, maxHeight))
                        .stackElement("panel")
                        .then(if (look.borderEnabled) Modifier.freeEdgeBorder(resolveElementColors(look).borderWidth, resolveElementColors(look).borderColor, radius, FreeEdge.BOTTOM) else Modifier)
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(top = statusTop).padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val entries = entriesByRow[panel.id].orEmpty()
                        val widgetsByRow = com.bisc.flauncher.ui.home.widgetsAbove(panelWidgets, shape.size)
                        var from = 0
                        shape.forEachIndexed { i, cols ->
                            com.bisc.flauncher.ui.home.PanelWidgets(widgetsByRow[i], onExecuteAction = {})
                            Entries(panel, entries.filter { it.orderIndex in from until from + cols }.map { it.copy(orderIndex = it.orderIndex - from) }, listOf(cols), dockLike = false)
                            from += cols
                        }
                        com.bisc.flauncher.ui.home.PanelWidgets(widgetsByRow[shape.size], onExecuteAction = {})
                    }
                }
            }
            if (!page.hideStatus.value) StatusBarSketch(statusTop, if (panel != null) resolveElementColors(panel.appearance()).contentColor else ink)
        }
    }
}

/** The Dock's place while the Dock is not on the page: empty (the rows grow into it), a search
 *  field, or an empty row that keeps the room as if the Dock were there. */
@Composable
private fun DockStandInChoice(current: DockStandIn, onChange: (DockStandIn) -> Unit) {
    SettingsPreferenceGroup(title = stringResource(R.string.dock_stand_in_title), info = stringResource(R.string.dock_stand_in_info), icon = Icons.Filled.CropFree) {
        RadioPreference(stringResource(R.string.dock_stand_in_none), DockStandIn.NONE, current, onChange)
        RadioPreference(stringResource(R.string.dock_search_widget), DockStandIn.SEARCH, current, onChange)
        RadioPreference(stringResource(R.string.dock_stand_in_blank), DockStandIn.BLANK, current, onChange)
    }
}
