package com.bisc.freiraum.ui.settings

import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.CropFree
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.MaterialTheme
import com.bisc.freiraum.data.model.blankAction
import com.bisc.freiraum.data.model.withBlankAction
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
import com.bisc.freiraum.R
import com.bisc.freiraum.data.model.DockVisibilityMode
import com.bisc.freiraum.data.model.ElementAppearance
import com.bisc.freiraum.data.model.ElementFillMode
import com.bisc.freiraum.data.model.PageRow
import com.bisc.freiraum.data.model.PageRowType
import com.bisc.freiraum.data.model.appearance
import com.bisc.freiraum.data.model.dockRows
import com.bisc.freiraum.data.model.panelRows
import com.bisc.freiraum.data.model.DockStandIn
import com.bisc.freiraum.data.model.withAppearance
import com.bisc.freiraum.ui.home.HomeViewModel
import com.bisc.freiraum.ui.home.LocalAppIconLoader
import com.bisc.freiraum.ui.home.LocalRowUnitHeight
import com.bisc.freiraum.ui.home.LocalSurfaceIsDark
import com.bisc.freiraum.ui.home.PageRowDimens
import com.bisc.freiraum.ui.home.dock.BackgroundFill
import com.bisc.freiraum.ui.home.dock.DockDimens
import com.bisc.freiraum.ui.home.dock.DockPanelSurface
import com.bisc.freiraum.ui.home.dock.readsDark
import com.bisc.freiraum.data.model.extras
import com.bisc.freiraum.data.model.withExtras
import androidx.compose.ui.graphics.luminance
import com.bisc.freiraum.ui.home.dock.FreeEdge
import com.bisc.freiraum.ui.home.dock.freeEdgeBorder
import com.bisc.freiraum.ui.home.dock.resolveElementColors
import com.bisc.freiraum.ui.home.search.rememberSurfaceIsDark
import com.bisc.freiraum.ui.stackElement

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
    // Every Widgets page has its own Panel and Dock, and switches them on or off.
    val savedDock = rows.find { it.type == PageRowType.SEARCH_BAR }
    val savedPanel = rows.find { it.type == PageRowType.PANEL }
    val savedOthers = rows.filter { it.type != PageRowType.SEARCH_BAR && it.type != PageRowType.PANEL }
    val withoutDockPanel by home.pagesWithoutDockPanel.collectAsState()
    val showsDock = draft.field("shows_dock", pageId !in withoutDockPanel.first) { home.setPageShowsDock(pageId, it) }
    val showsPanel = draft.field("shows_panel", pageId !in withoutDockPanel.second) { home.setPageShowsPanel(pageId, it) }
    val standIns by home.pageDockStandIns.collectAsState()
    val standIn = draft.field("dock_stand_in", standIns[pageId] ?: DockStandIn.DOCK) { home.setPageDockStandIn(pageId, it) }
    // The page's own field; what matches the shared one (the design's) is not kept as its own.
    val sharedFieldLook by home.searchBarLook(com.bisc.freiraum.data.model.SearchBars.DOCK).collectAsState()
    val dockSearchLook = draft.field("dock_search_look", home.dockFieldLook(pageId).collectAsState().value) { look ->
        home.setDockFieldLook(pageId, look.copy(
            field = look.field.takeIf { it != sharedFieldLook.field },
            fieldCorner = look.fieldCorner.takeIf { it != sharedFieldLook.fieldCorner }
        ))
    }
    var addingRow by remember { mutableStateOf(false) }
    // Room left on the page as stored, counted like adding a row counts it; unknown = allowed.
    val freeUnits by androidx.compose.runtime.produceState<Int?>(null, pageId, savedOthers) { value = home.freeRowUnits(pageId) }
    val settingsVm: SettingsViewModel = hiltViewModel()
    val dockScopeEntry = com.bisc.freiraum.data.model.SearchScopes.dockOf(pageId)
    val widgetScope = searchScopeDraft(draft, settingsVm, dockScopeEntry)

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
            DangerZone { home.removeRow(saved) }
        }
        if (saved.type == PageRowType.ELEMENT_BOX) {
            StackTabs(listOf(
                StackTab(stringResource(R.string.section_content), TabIcons.Content) { ElementBoxContent(row, navController, home) { field.value = it } },
                StackTab(stringResource(R.string.row_tab_form), TabIcons.Form) { ElementBoxForm(row) { field.value = it } },
                StackTab(stringResource(R.string.icons_tab_look), TabIcons.Look) {
                    ElementAppearanceSection(row.appearance(), { field.value = row.withAppearance(it) }, corner = row.cornerRadiusPercent, onCornerChange = { field.value = row.copy(cornerRadiusPercent = it) }, effectTarget = "widgets")
                    if (!row.pillMode) CaptionsSection(row.showLabels, { field.value = row.copy(showLabels = it) }, row.appearance(), { field.value = row.withAppearance(it) })
                },
                StackTab(stringResource(R.string.row_tab_row), TabIcons.Row, place)
            ), start = tabFor("row_${saved.id}"))
        } else {
            val limits = rememberWidgetLimits(pageId, row, home)
            val configKey = com.bisc.freiraum.data.model.CategoryWidgetConfig.keyFor(saved)
            val configs by home.categoryWidgetConfigs.collectAsState()
            val config = draft.field("catcfg:$configKey", configs[configKey] ?: com.bisc.freiraum.data.model.CategoryWidgetConfig()) { home.setCategoryWidgetConfig(configKey, it) }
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
    }

    @Composable
    fun RowLook(row: PageRow, onChange: (PageRow) -> Unit) {
        ElementAppearanceSection(row.appearance(), { onChange(row.withAppearance(it)) }, corner = row.cornerRadiusPercent, onCornerChange = { onChange(row.copy(cornerRadiusPercent = it)) }, effectTarget = when (row.type) { PageRowType.SEARCH_BAR -> "dock"; PageRowType.PANEL -> "panel"; else -> "widgets" })
    }

    /** The look of a part that holds elements, with the names under them. */
    @Composable
    fun ElementsLook(row: PageRow, onChange: (PageRow) -> Unit) {
        RowLook(row, onChange)
        CaptionsSection(row.showLabels, { onChange(row.copy(showLabels = it)) }, row.appearance(), { onChange(row.withAppearance(it)) })
    }

    val elements = buildList {
        add(StackElement(
            id = "page", number = 0,
            title = stringResource(R.string.settings_search_page_label),
            summary = stringResource(R.string.stack_page_summary_home),
            draftKeys = page.keys
        ) {
            PageStackOptions(page, null, navController, home, pageId = pageId)
            if (!isHome && thisPage != null) {
                val context = androidx.compose.ui.platform.LocalContext.current
                DangerZone { home.removePage(context, thisPage); onBack() }
            }
        })
        panel?.let { row ->
            // Every page decides for itself whether its Panel is on.
            val here = showsPanel.value
            add(StackElement(
                id = "panel", number = 1,
                title = stringResource(R.string.settings_home_panel_label),
                summary = if (row.enabled && here) stringResource(R.string.stack_summary_only_panel) else off,
                shown = row.enabled && here,
                state = PANEL,
                draftKeys = listOf("panel", "shows_panel"),
                anchor = Offset(0.92f, 1f),
            ) {
                // A Panel switched off by older versions comes back with it.
                StackHeader(foldable = row.enabled && here) {
                    StackShowSwitch(stringResource(R.string.settings_home_panel_label), row.enabled && here, { on ->
                        showsPanel.value = on
                        if (on && !row.enabled) panelEdit.value = row.copy(enabled = true).edit()
                    })
                }
                if (row.enabled && here) {
                    StackTabs(listOf(
                        StackTab(stringResource(R.string.section_content), TabIcons.Content) { PanelContent(pageId, navController, home, row.appearance(), row.cornerRadiusPercent) },
                        StackTab(stringResource(R.string.icons_tab_look), TabIcons.Look) { ElementsLook(row) { panelEdit.value = it.edit() } }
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
            // Every page decides for itself whether its Dock is on, and what it shows (its Dockart).
            val on = row.enabled && showsDock.value
            val kind = standIn.value
            val kindWords = dockKindWords()
            add(StackElement(
                id = "dock", number = others.size + 2,
                title = stringResource(R.string.settings_home_dock_label),
                summary = when {
                    !on -> off
                    kind == DockStandIn.DOCK -> dockVisibilityModeLabel(row.dockVisibilityMode)
                    else -> kindWords.getValue(kind)
                },
                shown = on,
                draftKeys = listOf("dock", "shows_dock", "dock_stand_in", "dock_search_look", "search_scope"),
                anchor = Offset(0.92f, 0f),
            ) {
                // A Dock switched off by older versions comes back with it.
                // The Dock's kind belongs to the switch and holds for all tabs: one card with it, above them.
                // Once a kind is picked, the card folds away so the sections have the room.
                val tabsSlot = LocalStackTabsSlot.current
                StackHeader(foldable = on) {
                    StackShowSwitch(stringResource(R.string.settings_home_dock_label), on, { now ->
                        showsDock.value = now
                        if (now && !row.enabled) dockEdit.value = row.copy(enabled = true).edit()
                    }, below = { DockKindRow(kind) { standIn.value = it; tabsSlot?.foldHeader() } })
                }
                if (on) {
                    val look = StackTab(stringResource(R.string.icons_tab_look), TabIcons.Look) { RowLook(row) { dockEdit.value = it.edit() } }
                    when (kind) {
                        DockStandIn.DOCK -> StackTabs(listOf(
                            StackTab(stringResource(R.string.section_content), TabIcons.Content) { DockContent(pageId, navController, home, row.appearance(), row.cornerRadiusPercent) },
                            StackTab(stringResource(R.string.icons_tab_look), TabIcons.Look) {
                                val extras = row.extras
                                SettingsPreferenceGroup {
                                    DraftSwitchRow(stringResource(R.string.dock_back), extras.showsDockBack, { dockEdit.value = row.withExtras(extras.copy(dockBack = if (it) null else false)).edit() }, info = stringResource(R.string.dock_back_info))
                                }
                                if (extras.showsDockBack) RowLook(row) { dockEdit.value = it.edit() }
                                CaptionsSection(row.showLabels, { dockEdit.value = row.copy(showLabels = it).edit() }, row.appearance(), { dockEdit.value = row.withAppearance(it).edit() })
                                // Opening by a swipe up is a gesture's job now; offered only while still set.
                                SettingsPreferenceGroup(title = stringResource(R.string.settings_dock_visibility_label), icon = Icons.Filled.Visibility) {
                                    DockVisibilityMode.entries.filter { it != DockVisibilityMode.MANUAL || row.dockVisibilityMode == it }.forEach { mode ->
                                        RadioPreference(dockVisibilityModeLabel(mode), mode, row.dockVisibilityMode, onSelect = { dockEdit.value = row.copy(dockVisibilityMode = it).edit() })
                                    }
                                }
                            },
                            StackTab(stringResource(R.string.dock_bar_tab), TabIcons.Form) { DockBarOptions(row) { dockEdit.value = it.edit() } }
                        ), start = tabFor("dock"))
                        DockStandIn.SEARCH -> StackTabs(listOf(
                            StackTab(stringResource(R.string.dock_kind_search), TabIcons.Search) {
                                SearchScopeSection(dockScopeEntry, widgetScope.value, { widgetScope.value = it }, settingsVm)
                                DockSearchFieldOptions(dockSearchLook.value, sharedFieldLook) { dockSearchLook.value = it }
                            },
                            look
                        ), start = tabFor("dock"))
                        DockStandIn.WIDGET -> DockWidgetChoice(row, home, navController)
                        DockStandIn.BLANK -> DockBlankAction(row.blankAction()) { dockEdit.value = row.withBlankAction(it).edit() }
                    }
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
            ownCard = true,
            leading = { AreaSymbol(SwipeIcon, null, 32.dp) }
        ) { SwipeEditor(pageId, home, settingsVm) })
        add(StackElement(
            id = GESTURE_MORE, number = 0,
            title = stringResource(R.string.gestures_more),
            summary = pageGesturesSummary(pageId, home),
            section = gesturesSection,
            ownCard = true,
            leading = { AreaSymbol(androidx.compose.material.icons.Icons.Filled.Gesture, null, 32.dp) }
        ) { PageGestureRows(pageId, home, settingsVm) })
    }

    CompositionLocalProvider(LocalSurfaceIsDark provides dark) {
        SettingsCardStackScreen(
            title = thisPage?.let { com.bisc.freiraum.ui.pageLabel(it, pages) } ?: stringResource(R.string.settings_pages_home),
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
                standIn = standIn.value,
                fieldLook = dockSearchLook.value
            )
        }
    }

    // The "+" also brings back the Dock and the Panel where this page has them off.
    PageRowAdding(
        pageId, home, addingRow, onDone = { addingRow = false },
        onDock = dock?.takeIf { !(it.enabled && showsDock.value) }?.let { row ->
            {
                showsDock.value = true
                if (!row.enabled) dockEdit.value = row.copy(enabled = true).edit()
            }
        },
        onPanel = panel?.takeIf { !(it.enabled && showsPanel.value) }?.let { row ->
            {
                showsPanel.value = true
                if (!row.enabled) panelEdit.value = row.copy(enabled = true).edit()
            }
        }
    )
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
private data class RowEdit(val enabled: Boolean, val look: ElementAppearance, val corner: Int, val visibility: DockVisibilityMode, val blank: com.bisc.freiraum.data.model.GestureAction, val labels: Boolean, val extras: String?)

private fun PageRow.edit() = RowEdit(enabled, appearance(), cornerRadiusPercent, dockVisibilityMode, blankAction(), showLabels, widgetExtras)

private fun PageRow.with(e: RowEdit): PageRow = withAppearance(e.look).copy(enabled = e.enabled, cornerRadiusPercent = e.corner, dockVisibilityMode = e.visibility, showLabels = e.labels, widgetExtras = e.extras).withBlankAction(e.blank)

/** The bar around the Dock's icons: on or off, and its look. Automatic, it looks like a search
 *  field lying on what is under it. */
@Composable
private fun DockBarOptions(row: PageRow, onChange: (PageRow) -> Unit) {
    val extras = row.extras
    SettingsPreferenceGroup {
        DraftSwitchRow(stringResource(R.string.dock_bar), extras.hasDockBar, { onChange(row.withExtras(extras.copy(dockBar = if (it) true else null))) }, info = stringResource(R.string.dock_bar_info))
    }
    if (!extras.hasDockBar) return
    val pageDark = com.bisc.freiraum.ui.home.LocalSurfaceIsDark.current ?: (androidx.compose.material3.MaterialTheme.colorScheme.background.luminance() < 0.5f)
    val under = if (extras.showsDockBack) row.appearance().readsDark(pageDark) else pageDark
    if (extras.dockBarLook != null || extras.dockBarCorner != null) {
        SettingsPreferenceGroup {
            SettingsPreference(
                icon = null,
                title = stringResource(R.string.dock_bar_own),
                onClick = null,
                trailing = { com.bisc.freiraum.ui.settings.AutoResetChip({ onChange(row.withExtras(extras.copy(dockBarLook = null, dockBarCorner = null))) }) }
            )
        }
    }
    ElementAppearanceSection(
        com.bisc.freiraum.ui.home.dock.followBase(extras.dockBarLook, com.bisc.freiraum.ui.home.search.automaticFieldInBar(under)),
        { onChange(row.withExtras(extras.copy(dockBarLook = it))) },
        corner = extras.dockBarCorner ?: 100,
        onCornerChange = { onChange(row.withExtras(extras.copy(dockBarCorner = it))) },
        effectTarget = "dock"
    )
}

/** The Home page as on the home screen, from its own parts: the rows, the Dock at the bottom and,
 *  while open, the Panel from the top. Every part is drawn, also the ones switched off. */
@Composable
private fun HomeReplica(
    background: com.bisc.freiraum.data.model.BackgroundConfig,
    home: HomeViewModel,
    pageId: Long,
    page: PageDraft,
    dark: Boolean,
    rows: List<PageRow>,
    panel: PageRow?,
    dock: PageRow?,
    /** Whether the Dock is on this page; without it the rows grow into its room. */
    dockHere: Boolean,
    /** What the Dock shows while it is on. */
    standIn: DockStandIn,
    fieldLook: com.bisc.freiraum.data.model.SearchBarLook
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
    val rowWidgets by home.rowWidgets.collectAsState()
    val panelWidgets = panel?.let { rowWidgets[it.id] }.orEmpty()
    val ink = resolveElementColors(ElementAppearance(fillMode = ElementFillMode.NONE), dark).contentColor
    val statusTop = replicaStatusHeight()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    @Composable
    fun Entries(row: PageRow, entries: List<com.bisc.freiraum.data.model.RowEntry>, shape: List<Int>, dockLike: Boolean, labels: Color? = null) {
        com.bisc.freiraum.ui.home.GridEntries(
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
            labelColor = labels ?: row.appearance().contentColor?.let { Color(it) } ?: Color.White,
            iconSizeScale = iconScale
        )
    }

    CompositionLocalProvider(
        LocalAppIconLoader provides home.iconLoader,
        // The real widgets keep their one view on the home screen; here they show as empty cards.
        com.bisc.freiraum.ui.home.widgets.LocalHostAppWidgets provides false
    ) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            BackgroundFill(background, Modifier.fillMaxSize())
            val top = replicaTopInset(page.hideStatus.value) + 16.dp
            val kind = com.bisc.freiraum.ui.home.dockKindOnPage(dock, dockHere, standIn)
            val keepsRoom = com.bisc.freiraum.ui.home.keepsDockRoom(dock, dockHere)
            val roomDock = com.bisc.freiraum.ui.home.dockForRoom(dock, kind)
            val reserve = roomDock?.takeIf { keepsRoom }?.let { DockDimens.height(it) + PageRowDimens.rowSpacing + navBottom } ?: (navBottom + 16.dp)
            // The same layout as the page: where the Dock's room is free, the rows grow into it (see PageGrid).
            val viewport = maxHeight - top - reserve
            val count = unitCounts[pageId] ?: 0
            val layout = com.bisc.freiraum.ui.home.pageRowLayout(viewport, count, roomDock, keepsRoom)
            // As on the home screen, the open Panel hides the page's rows.
            if (panel == null) CompositionLocalProvider(LocalRowUnitHeight provides layout.unit, com.bisc.freiraum.ui.home.LocalRowSpacing provides layout.spacing) {
                com.bisc.freiraum.ui.home.PageRowsColumn(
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
                        .widthIn(max = com.bisc.freiraum.ui.MaxContentWidth)
                        .padding(top = top, bottom = reserve)
                )
            }
            if (dock != null && kind != null && kind != DockStandIn.DOCK) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
                    androidx.compose.runtime.CompositionLocalProvider(androidx.compose.material3.LocalContentColor provides ink) {
                        com.bisc.freiraum.ui.home.DockKindBar(
                            kind = kind,
                            dock = dock,
                            viewModel = home,
                            navigationBar = navBottom,
                            onSearch = {},
                            onAction = {},
                            // Empty room is shown faintly here, so it can be found.
                            markEmpty = true,
                            fieldLook = fieldLook
                        )
                    }
                }
            } else if (dock != null) {
                com.bisc.freiraum.ui.home.DockElementsFrame(
                    dock = dock,
                    navigationBar = navBottom,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .widthIn(max = com.bisc.freiraum.ui.MaxContentWidth)
                        .fillMaxWidth()
                        .height(DockDimens.shownHeight(dock) + navBottom)
                ) { labels ->
                    Column(verticalArrangement = Arrangement.Top, modifier = Modifier.fillMaxSize()) {
                        Entries(dock, entriesByRow[dock.id].orEmpty(), dock.dockRows(), dockLike = true, labels = labels)
                    }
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
                        .widthIn(max = com.bisc.freiraum.ui.MaxContentWidth)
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
                        val widgetsByRow = com.bisc.freiraum.ui.home.widgetsAbove(panelWidgets, shape.size)
                        var from = 0
                        shape.forEachIndexed { i, cols ->
                            com.bisc.freiraum.ui.home.PanelWidgets(widgetsByRow[i], onExecuteAction = {})
                            Entries(panel, entries.filter { it.orderIndex in from until from + cols }.map { it.copy(orderIndex = it.orderIndex - from) }, listOf(cols), dockLike = false)
                            from += cols
                        }
                        com.bisc.freiraum.ui.home.PanelWidgets(widgetsByRow[shape.size], onExecuteAction = {})
                    }
                }
            }
            if (!page.hideStatus.value) StatusBarSketch(statusTop, if (panel != null) resolveElementColors(panel.appearance()).contentColor else ink)
        }
    }
}

/** The Dockart names, for summaries. */
@Composable
internal fun dockKindWords(): Map<DockStandIn, String> = mapOf(
    DockStandIn.DOCK to stringResource(R.string.dock_kind_elements),
    DockStandIn.SEARCH to stringResource(R.string.dock_kind_search),
    DockStandIn.WIDGET to stringResource(R.string.dock_kind_widget),
    DockStandIn.BLANK to stringResource(R.string.dock_kind_blank)
)

/** What the Dock shows while it is on, as a slim row in the Dock's switch card; a tap opens the
 *  four kinds to pick from. */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun DockKindRow(current: DockStandIn, onChange: (DockStandIn) -> Unit) {
    val words = dockKindWords()
    var open by remember { mutableStateOf(false) }
    val ink = MaterialTheme.colorScheme.onPrimaryContainer
    androidx.compose.foundation.layout.Row(
        Modifier
            .fillMaxWidth()
            .clickable { open = true }
            .heightIn(min = 56.dp)
            .padding(start = 20.dp, end = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Filled.CropFree, contentDescription = null, tint = ink, modifier = Modifier.size(20.dp))
        Text(stringResource(R.string.dock_kind_title), style = MaterialTheme.typography.titleSmall, color = ink.copy(alpha = 0.8f), modifier = Modifier.padding(start = 12.dp).weight(1f))
        Text(words.getValue(current), style = MaterialTheme.typography.titleMedium, color = ink)
        Icon(Icons.Filled.ExpandMore, contentDescription = null, tint = ink, modifier = Modifier.padding(start = 6.dp))
    }
    if (open) androidx.compose.material3.ModalBottomSheet(
        onDismissRequest = { open = false },
        sheetState = androidx.compose.material3.rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(stringResource(R.string.dock_kind_title), style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(start = 4.dp))
            Text(stringResource(R.string.dock_kind_info), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 4.dp))
            SettingsPreferenceGroup {
                DockStandIn.entries.forEach { kind -> RadioPreference(words.getValue(kind), kind, current, onSelect = { onChange(it); open = false }) }
            }
        }
    }
}

/** The widget in the Dock's place: one row tall, picked from a list, set up on its own page. The
 *  newest one counts; older ones go (an app widget arrives later, after its own setup). */
@Composable
private fun ColumnScope.DockWidgetChoice(row: PageRow, home: HomeViewModel, navController: NavController) {
    val rowWidgets by home.rowWidgets.collectAsState()
    val items = rowWidgets[row.id].orEmpty().filter { it.type != com.bisc.freiraum.data.model.GridItemType.ELEMENT_BOX }
    val current = items.lastOrNull()
    androidx.compose.runtime.LaunchedEffect(items.map { it.id }) {
        if (items.size > 1) items.dropLast(1).forEach { home.removePanelWidget(it) }
    }
    val folderId by androidx.compose.runtime.produceState<Long?>(null, row.id) { value = home.holderFolderId(row.id) }
    val tiles = widgetChoiceTiles(
        rows = 1,
        onKind = { kind -> home.addRowWidget(row.id, kind, 1) },
        onElementBox = {},
        onAppWidget = { folderId?.let { home.openSystemWidgetPickerForFolder(it) } }
    ).drop(1)
    val currentTitle = current?.let { folderWidgetLabel(it, home) }
    SettingsPreferenceGroup(title = stringResource(R.string.dock_kind_widget), info = stringResource(R.string.dock_widget_info), icon = Icons.Filled.Widgets, fold = false) {
        tiles.forEach { tile ->
            SettingsPreference(
                icon = null,
                leading = { AreaSymbol(tile.icon, tile.area, 36.dp) },
                title = tile.title,
                onClick = tile.onClick,
                trailing = if (tile.title == currentTitle) ({ Icon(Icons.Filled.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary) }) else null
            )
        }
    }
    if (current != null && folderId != null) {
        SettingsPreferenceGroup {
            SettingsPreference(
                icon = Icons.Filled.Tune,
                title = stringResource(R.string.dock_widget_set_up),
                summary = currentTitle,
                onClick = { navController.navigate("settings/folder/$folderId/widget/${current.id}") },
                trailing = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null) }
            )
        }
    }
    val pickerFor by home.systemWidgetPickerOpenForFolder.collectAsState()
    pickerFor?.takeIf { it == folderId }?.let { target ->
        val providers = remember(target) { home.installedSystemWidgetProviders() }
        com.bisc.freiraum.ui.home.SystemWidgetPickerSheet(
            providers = providers,
            onProviderSelected = { provider -> home.startAddSystemWidgetToFolder(target, provider) },
            onDismiss = home::dismissSystemWidgetPicker
        )
    }
}

/** What a tap on the empty room opens, picked like a gesture's target. */
@Composable
private fun DockBlankAction(current: com.bisc.freiraum.data.model.GestureAction, onChange: (com.bisc.freiraum.data.model.GestureAction) -> Unit) {
    val settings: SettingsViewModel = hiltViewModel()
    val apps by settings.labeledApps.collectAsState()
    val pages by settings.allPages.collectAsState()
    var open by remember { mutableStateOf(false) }
    val title = stringResource(R.string.dock_blank_action)
    SettingsPreferenceGroup(title = title, info = stringResource(R.string.dock_blank_info), icon = Icons.Filled.TouchApp, fold = false) {
        SettingsPreference(
            icon = null,
            title = stringResource(R.string.dock_blank_tap),
            summary = gestureActionSummary(current, pages, apps),
            onClick = { open = true },
            trailing = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null) }
        )
    }
    if (open) GestureTargetSheet(title, current, onPick = { onChange(it); open = false }, onDismiss = { open = false })
}
