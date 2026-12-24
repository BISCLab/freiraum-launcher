package com.bisc.flauncher.ui.settings

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.bisc.flauncher.R
import com.bisc.flauncher.data.model.ElementAppearance
import com.bisc.flauncher.data.model.FolderItem
import com.bisc.flauncher.data.model.GridItemType
import com.bisc.flauncher.data.model.PageRow
import com.bisc.flauncher.data.model.RowEntry
import com.bisc.flauncher.data.model.WidgetKind
import com.bisc.flauncher.data.model.dockRows
import com.bisc.flauncher.data.model.panelRows
import com.bisc.flauncher.ui.home.HomeViewModel
import com.bisc.flauncher.ui.home.dock.AddMapTargetDialog
import com.bisc.flauncher.ui.home.dock.AddWebsiteDialog
import com.bisc.flauncher.ui.home.dock.AppShortcutPickerDialog
import com.bisc.flauncher.ui.home.dock.ShortcutSourceAppSheet
import com.bisc.flauncher.ui.home.dock.resolveElementColors

/** Largest an app widget in a folder or the Panel can be, in rows. */
private const val MAX_APP_WIDGET_ROWS = 6

/** Which picked part is still there; a removed one is let go. */
@Composable
private fun rememberCanvasPick(key: Any, exists: (CanvasPick) -> Boolean): Pair<CanvasPick?, (CanvasPick?) -> Unit> {
    var picked by remember(key) { mutableStateOf<CanvasPick?>(null) }
    val shown = picked?.takeIf(exists)
    LaunchedEffect(shown, picked) { if (picked != null && shown == null) picked = null }
    return shown to { p: CanvasPick? -> picked = p }
}

/** The height a widget gets: from rows made room for, else its usual one; within what it allows. */
private fun widgetSpan(kind: String, rows: Int?, fit: Int): Int {
    val min = WidgetKind.minSpan(kind)
    val max = minOf(WidgetKind.maxSpan(kind), fit).coerceAtLeast(min)
    return (rows ?: WidgetKind.defaultSpan(kind)).coerceIn(min, max)
}

/**
 * What a folder (or an Element-Box in one) holds, edited in place: see [ContentCanvas]. Elements
 * and their places change right away. With [homeViewModel] the folder takes widgets too, at most
 * [widgetFit] rows tall so it still fits the screen.
 */
@Composable
internal fun ColumnScope.FolderContentEditor(
    folderId: Long,
    items: List<FolderItem>,
    rowShape: List<Int>,
    look: ElementAppearance,
    cornerPercent: Int,
    showLabels: Boolean,
    howTo: String,
    navController: NavController,
    viewModel: SettingsViewModel,
    homeViewModel: HomeViewModel? = null,
    widgetFit: (@Composable (FolderItem?) -> Int)? = null,
    /** The rows changed (an Element-Box keeps them in its draft as well). */
    onRows: (List<Int>) -> Unit = {}
) {
    val folders by viewModel.folders.collectAsState()
    val folderItems by viewModel.folderItems.collectAsState()
    val itemsByFolder = remember(folderItems) { folderItems.groupBy { it.folderId } }
    val savedMapTargets by viewModel.savedMapTargets.collectAsState()
    val pinnedWebsites by viewModel.pinnedWebsites.collectAsState()
    val actionButtons by viewModel.actionButtons.collectAsState()
    val withWidgets = homeViewModel != null
    val (widgetItems, gridItems) = items.partition { it.isWidget() }
    val model = remember(items, rowShape) {
        val lines = com.bisc.flauncher.ui.home.folderSlotRows(gridItems, rowShape, keepEmptyRows = true)
        CanvasModel(
            widths = lines.map { it.size },
            elements = lines.flatten().withIndex().mapNotNull { (slot, item) -> item?.let { slot to it.id } }.toMap(),
            widgets = widgetItems.map { CanvasWidget(it.id, it.orderIndex, it.spanY) }
        )
    }
    val (picked, pick) = rememberCanvasPick(folderId) { p ->
        when (p) {
            is CanvasPick.Element -> gridItems.any { it.id == p.id }
            is CanvasPick.Widget -> widgetItems.any { it.id == p.id }
        }
    }
    var adding by remember { mutableStateOf(false) }
    var addRow by remember { mutableStateOf<Int?>(null) }
    var addRows by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var pendingRemoval by remember { mutableStateOf<FolderItem?>(null) }
    val colors = resolveElementColors(look)
    val fit = widgetFit?.invoke(null) ?: MAX_APP_WIDGET_ROWS
    // What is added gets picked, so its bar is right there to go on with.
    var before by remember { mutableStateOf<Set<Long>?>(null) }
    androidx.compose.runtime.LaunchedEffect(items) {
        val known = before ?: return@LaunchedEffect
        items.firstOrNull { it.id !in known }?.let { added ->
            before = null
            pick(if (added.isWidget()) CanvasPick.Widget(added.id) else CanvasPick.Element(added.id))
        }
    }
    fun startAdding() { before = items.map { it.id }.toSet(); adding = true }

    fun write(change: CanvasChange?) {
        change ?: return
        viewModel.applyFolderLayout(folderId, change.widths, change.elementSlots + change.widgetIndexes)
        change.widths?.let(onRows)
    }

    /** Room for the widget about to be added: where the + was, or the rows made room for. */
    fun reserve(span: Int?) {
        val home = homeViewModel ?: return
        val change = addRows?.let { (first, count) -> model.widgetFromRows(first, count) } ?: model.widgetAtTap(addRow)
        home.reserveFolderWidgetPlace(folderId, change.widths, change.elementSlots + change.widgetIndexes, change.newWidgetIndex ?: 0, span)
    }

    @Composable
    fun label(item: FolderItem): String =
        if (item.isWidget()) homeViewModel?.let { folderWidgetLabel(item, it) } ?: stringResource(R.string.settings_rows_add_element_box)
        else com.bisc.flauncher.ui.home.entryLabel(item.asEntry(), folders, savedMapTargets, pinnedWebsites, emptyList(), emptyList(), viewModel::resolveLabel, actionButtons)

    ContentCanvas(
        model = model,
        look = look,
        cornerPercent = cornerPercent,
        options = CanvasOptions(
            widgets = withWidgets,
            rowTools = true,
            ghostRow = true,
            maxColumns = com.bisc.flauncher.data.model.MAX_FOLDER_ROW_COLUMNS,
            maxWidgetRows = if (withWidgets) maxOf(1, minOf(fit, MAX_APP_WIDGET_ROWS)) else 1
        ),
        picked = picked,
        cell = { id, width, isPicked, onTap ->
            items.find { it.id == id }?.let { item ->
                val icon = (width - 12.dp).coerceIn(20.dp, 40.dp)
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .border(if (isPicked) 2.dp else 0.dp, if (isPicked) MaterialTheme.colorScheme.primary else Color.Transparent, RoundedCornerShape(12.dp))
                        .clickable(onClick = onTap)
                        .padding(4.dp)
                ) {
                    FolderItemIcon(item, icon, folders, itemsByFolder, viewModel::loadIcon, viewModel::loadPackIcon, actionButtons, pinnedWebsites, savedMapTargets, colors.contentColor)
                    if (showLabels) com.bisc.flauncher.ui.FitText(
                        label(item),
                        color = colors.contentColor,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Clip,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.width(icon + 16.dp).padding(top = 3.dp)
                    )
                }
            }
        },
        widgetFace = { id ->
            val item = items.find { it.id == id }
            CanvasWidgetFace(
                icon = item?.let(::folderWidgetIcon) ?: ELEMENT_BOX_ICON,
                label = item?.let { label(it) }.orEmpty(),
                sized = item?.type != GridItemType.ELEMENT_BOX
            )
        },
        onPick = pick,
        onAdd = { slot, row -> viewModel.reserveFolderSlot(folderId, slot); addRow = row; addRows = null; startAdding() },
        onMoveElement = { id, slot -> write(model.moveElement(id, slot)) },
        onWidgetRows = { first, count -> addRows = first to count; addRow = null; startAdding() },
        onMoveWidget = { id, group, position -> write(model.moveWidget(id, group, position)) },
        onRowWidth = { row, width -> write(model.setRowWidth(row, width)) },
        onRemoveRow = { row -> write(model.removeRow(row)) },
        onAddRow = { write(model.addRow()) },
        howTo = howTo
    )

    val selected = items.find { it.id == (picked as? CanvasPick.Element)?.id ?: (picked as? CanvasPick.Widget)?.id }
    if (selected != null) {
        val isWidget = selected.isWidget()
        val slot = model.slotOf(selected.id) ?: 0
        val rowCount = model.rowCount
        val isBuiltIn = selected.type == GridItemType.WIDGET
        val minSpan = if (isBuiltIn) WidgetKind.minSpan(selected.payload) else 1
        val maxSpan = if (isWidget) maxOf(
            minOf(if (isBuiltIn) WidgetKind.maxSpan(selected.payload) else MAX_APP_WIDGET_ROWS, widgetFit?.invoke(selected) ?: MAX_APP_WIDGET_ROWS),
            selected.spanY,
            minSpan
        ) else 1
        FolderSelectionBar(
            key = selected.id,
            title = label(selected),
            isWidget = isWidget,
            showHeight = isWidget && selected.type != GridItemType.ELEMENT_BOX,
            span = selected.spanY,
            canGrow = selected.spanY < maxSpan,
            canShrink = selected.spanY > minSpan,
            onSpan = { viewModel.updateFolderItem(selected.copy(spanY = it)) },
            canMoveBack = if (isWidget) com.bisc.flauncher.ui.home.canMoveWidget(widgetItems, selected, -1, rowCount) else slot > 0,
            canMoveOn = if (isWidget) com.bisc.flauncher.ui.home.canMoveWidget(widgetItems, selected, 1, rowCount) else slot < model.cellCount - 1,
            onMove = { delta ->
                if (isWidget) {
                    val moved = com.bisc.flauncher.ui.home.moveWidgetStep(widgetItems, selected, delta, rowCount)
                    viewModel.applyFolderLayout(folderId, null, moved.associate { it.id to it.orderIndex })
                } else write(model.moveElement(selected.id, slot + delta))
            },
            onOpenSettings = if (isWidget) ({ navController.navigate("settings/folder/$folderId/widget/${selected.id}") })
            else entrySettingsRoute(selected.asEntry())?.let { route -> { navController.navigate(route) } },
            onRemove = { pendingRemoval = selected },
            onClose = { pick(null) }
        )
    }

    pendingRemoval?.let { item ->
        com.bisc.flauncher.ui.home.ConfirmRemoveDialog(
            label = label(item),
            onConfirm = { viewModel.removeFolderItem(item); pendingRemoval = null; pick(null) },
            onDismiss = { pendingRemoval = null }
        )
    }

    val rows = addRows?.second
    val widgetTiles = if (homeViewModel == null) emptyList() else widgetChoiceTiles(
        rows = rows,
        onKind = { kind ->
            adding = false
            val span = widgetSpan(kind, rows, fit)
            reserve(span)
            viewModel.addWidgetToFolder(folderId, kind, span)
        },
        onElementBox = {
            adding = false
            reserve(null)
            // Straight into the new box, to fill it.
            viewModel.addElementBoxToFolder(folderId) { itemId -> navController.navigate("settings/folder/$folderId/widget/$itemId") }
        },
        onAppWidget = {
            adding = false
            val span = (rows ?: 2).coerceAtMost(fit.coerceAtLeast(1))
            homeViewModel.stageAppWidgetPlace(folderId) { reserve(span) }
            homeViewModel.openSystemWidgetPickerForFolder(folderId)
        },
        appWidgetMaxRows = MAX_APP_WIDGET_ROWS
    )
    FolderElementAdding(
        folderId = folderId,
        open = adding,
        onClose = { adding = false },
        navController = navController,
        viewModel = viewModel,
        widgetTiles = widgetTiles,
        widgetsOnlyTitle = rows?.let { pluralStringResource(R.plurals.canvas_widget_rows, it, it) }
    )
}

/** What the Dock, the Panel or an Element-Box on a page is, for its content editor. */
internal enum class RowCanvasKind { DOCK, PANEL, BOX }

/** One entry of a row drawn as it is there, at the editor's cell [width]. */
@Composable
private fun RowEntryCanvasCell(
    entry: RowEntry,
    width: Dp,
    picked: Boolean,
    onTap: () -> Unit,
    showLabels: Boolean,
    labelColor: Color,
    viewModel: HomeViewModel
) {
    val folders by viewModel.folders.collectAsState()
    val folderItemsByFolder by viewModel.folderItemsByFolder.collectAsState()
    val savedMapTargets by viewModel.savedMapTargets.collectAsState()
    val pinnedWebsites by viewModel.pinnedWebsites.collectAsState()
    val allPages by viewModel.allPages.collectAsState()
    val pinnedContacts by viewModel.pinnedContacts.collectAsState()
    val actionButtons by viewModel.actionButtons.collectAsState()
    val scale = (width / 64.dp).coerceIn(0.4f, 1f)
    PillIconSizes(scale) {
        com.bisc.flauncher.ui.home.GridEntries(
            iconSizeScale = scale,
            entries = listOf(entry),
            columns = 1,
            rowColumns = listOf(1),
            folders = folders,
            folderItemsByFolder = folderItemsByFolder,
            savedMapTargets = savedMapTargets,
            pinnedWebsites = pinnedWebsites,
            pages = allPages,
            loadIcon = viewModel::loadIcon,
            loadPackIcon = viewModel::loadPackIcon,
            resolveLabel = viewModel::resolveLabel,
            onFolderClick = {},
            onShortcutClick = {},
            onOpenPageLink = { _, _ -> },
            pinnedContacts = pinnedContacts,
            loadContactPhoto = viewModel::loadContactPhoto,
            onContactClick = {},
            actionButtons = actionButtons,
            onActionButtonClick = {},
            showLabels = showLabels,
            labelColor = labelColor,
            onEditEntry = { onTap() },
            selectedEntryId = if (picked) entry.id else null
        )
    }
}

/**
 * What the Dock, the Panel or an Element-Box on a page holds, edited in place: see [ContentCanvas].
 * The Panel takes widgets too; the Dock has at most two rows; a page's Element-Box keeps its
 * elements in order and its columns come from its form.
 */
@Composable
internal fun ColumnScope.RowContentEditor(
    row: PageRow,
    kind: RowCanvasKind,
    look: ElementAppearance,
    cornerPercent: Int,
    navController: NavController,
    viewModel: HomeViewModel,
    /** An Element-Box's columns changed in the grid mode (kept in the stack's draft). */
    onColumns: ((Int) -> Unit)? = null
) {
    val rowEntriesByRow by viewModel.rowEntriesByRow.collectAsState()
    val entries = rowEntriesByRow[row.id].orEmpty()
    val folders by viewModel.folders.collectAsState()
    val savedMapTargets by viewModel.savedMapTargets.collectAsState()
    val pinnedWebsites by viewModel.pinnedWebsites.collectAsState()
    val allPages by viewModel.allPages.collectAsState()
    val pinnedContacts by viewModel.pinnedContacts.collectAsState()
    val actionButtons by viewModel.actionButtons.collectAsState()
    val rowWidgets by viewModel.rowWidgets.collectAsState()
    // This page's Panel keeps its widgets in a folder of its own.
    val panelFolderId by produceState<Long?>(null, kind, row.id) { if (kind == RowCanvasKind.PANEL) value = viewModel.holderFolderId(row.id) }
    val widgets = if (kind == RowCanvasKind.PANEL) rowWidgets[row.id].orEmpty() else emptyList()
    val ordered = remember(entries) { entries.sortedBy { it.orderIndex } }
    val pill = kind == RowCanvasKind.BOX && row.pillMode
    val shape = when (kind) {
        RowCanvasKind.DOCK -> row.dockRows()
        RowCanvasKind.PANEL -> row.panelRows()
        RowCanvasKind.BOX -> {
            val cells = ordered.size + 1
            if (pill) listOf(cells) else List((cells + row.columns - 1) / row.columns) { r -> minOf(row.columns, cells - r * row.columns) }
        }
    }
    val model = remember(entries, shape, widgets) {
        val bySlot = if (kind == RowCanvasKind.BOX) ordered.withIndex().associate { (i, e) -> i to e.id } else {
            // As the real row places them: each in its slot, one out of place in the first free one.
            val capacity = shape.sum()
            val placed = mutableMapOf<Int, Long>()
            val stray = mutableListOf<RowEntry>()
            ordered.forEach { e -> if (e.orderIndex in 0 until capacity && e.orderIndex !in placed) placed[e.orderIndex] = e.id else stray += e }
            stray.forEach { e -> (0 until capacity).firstOrNull { it !in placed }?.let { placed[it] = e.id } }
            placed
        }
        CanvasModel(shape, bySlot, widgets.map { CanvasWidget(it.id, it.orderIndex, it.spanY) })
    }
    val (picked, pick) = rememberCanvasPick(row.id) { p ->
        when (p) {
            is CanvasPick.Element -> entries.any { it.id == p.id }
            is CanvasPick.Widget -> widgets.any { it.id == p.id }
        }
    }
    var adding by remember { mutableStateOf(false) }
    var addRow by remember { mutableStateOf<Int?>(null) }
    var addRows by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var pendingRemoval by remember { mutableStateOf<FolderItem?>(null) }
    val colors = resolveElementColors(look)
    val labels = row.showLabels && !pill
    // What is added gets picked, so its bar is right there to go on with.
    var before by remember { mutableStateOf<Pair<Set<Long>, Set<Long>>?>(null) }
    androidx.compose.runtime.LaunchedEffect(entries, widgets) {
        val (knownEntries, knownWidgets) = before ?: return@LaunchedEffect
        val added = entries.firstOrNull { it.id !in knownEntries }?.let { CanvasPick.Element(it.id) }
            ?: widgets.firstOrNull { it.id !in knownWidgets }?.let { CanvasPick.Widget(it.id) }
        if (added != null) { before = null; pick(added) }
    }
    fun startAdding() { before = entries.map { it.id }.toSet() to widgets.map { it.id }.toSet(); adding = true }

    fun write(change: CanvasChange?) {
        change ?: return
        viewModel.applyRowLayout(row.id, change.widths, change.elementSlots, panelFolderId, change.widgetIndexes)
    }

    fun moveTo(id: Long, slot: Int) {
        if (kind != RowCanvasKind.BOX) { write(model.moveElement(id, slot)); return }
        val list = ordered.toMutableList()
        val from = list.indexOfFirst { it.id == id }
        if (from < 0) return
        val entry = list.removeAt(from)
        list.add(slot.coerceIn(0, list.size), entry)
        viewModel.reorderRowEntries(list)
    }

    fun reserve(span: Int?) {
        val folderId = panelFolderId ?: return
        val change = addRows?.let { (first, count) -> model.widgetFromRows(first, count) } ?: model.widgetAtTap(addRow)
        viewModel.reservePanelWidgetPlace(row.id, folderId, change.widths, change.elementSlots, change.widgetIndexes, change.newWidgetIndex ?: 0, span)
    }

    @Composable
    fun entryName(entry: RowEntry) = com.bisc.flauncher.ui.home.entryLabel(entry, folders, savedMapTargets, pinnedWebsites, allPages, pinnedContacts, viewModel::resolveLabel, actionButtons)

    @Composable
    fun widgetName(item: FolderItem) = folderWidgetLabel(item, viewModel)

    ContentCanvas(
        model = model,
        look = look,
        cornerPercent = cornerPercent,
        options = CanvasOptions(
            widgets = kind == RowCanvasKind.PANEL,
            rowTools = kind != RowCanvasKind.BOX,
            ghostRow = kind != RowCanvasKind.BOX,
            maxColumns = 5,
            maxRows = if (kind == RowCanvasKind.DOCK) 2 else Int.MAX_VALUE,
            maxWidgetRows = MAX_APP_WIDGET_ROWS,
            centered = kind != RowCanvasKind.BOX || pill,
            gridColumns = if (kind == RowCanvasKind.BOX && !pill) row.columns else null
        ),
        picked = picked,
        cell = { id, width, isPicked, onTap ->
            entries.find { it.id == id }?.let { entry ->
                RowEntryCanvasCell(entry, width, isPicked, onTap, labels, colors.contentColor, viewModel)
            }
        },
        widgetFace = { id ->
            val item = widgets.find { it.id == id }
            CanvasWidgetFace(
                icon = item?.let(::folderWidgetIcon) ?: ELEMENT_BOX_ICON,
                label = item?.let { widgetName(it) }.orEmpty(),
                sized = item?.type != GridItemType.ELEMENT_BOX
            )
        },
        onPick = pick,
        onAdd = { slot, r ->
            if (kind != RowCanvasKind.BOX) viewModel.reserveRowSlot(row.id, slot, if (slot >= model.cellCount) model.widths + List(model.rowOf(slot) - model.rowCount + 1) { model.ghostWidth } else null)
            addRow = r
            addRows = null
            startAdding()
        },
        onMoveElement = ::moveTo,
        onWidgetRows = { first, count -> addRows = first to count; addRow = null; startAdding() },
        onMoveWidget = { id, group, position -> write(model.moveWidget(id, group, position)) },
        onRowWidth = { r, width -> write(model.setRowWidth(r, width)) },
        onRemoveRow = { r -> write(model.removeRow(r)) },
        onAddRow = { write(model.addRow()) },
        howTo = stringResource(when (kind) { RowCanvasKind.PANEL -> R.string.canvas_howto_widgets; RowCanvasKind.DOCK -> R.string.canvas_howto; RowCanvasKind.BOX -> R.string.canvas_howto_box }),
        columns = if (kind == RowCanvasKind.BOX && !pill && onColumns != null) row.columns else null,
        columnRange = com.bisc.flauncher.data.model.GridConstants.MIN_ELEMENT_BOX_COLUMNS..com.bisc.flauncher.data.model.GridConstants.MAX_ELEMENT_BOX_COLUMNS,
        onColumns = { onColumns?.invoke(it) }
    )

    val selectedEntry = (picked as? CanvasPick.Element)?.let { p -> entries.find { it.id == p.id } }
    val selectedWidget = (picked as? CanvasPick.Widget)?.let { p -> widgets.find { it.id == p.id } }
    if (selectedEntry != null) {
        val slot = model.slotOf(selectedEntry.id) ?: 0
        RowEntrySelectionBar(
            key = selectedEntry.id,
            title = entryName(selectedEntry),
            canMoveBack = slot > 0,
            canMoveOn = slot < (if (kind == RowCanvasKind.BOX) ordered.size else model.cellCount) - 1,
            onMove = { delta -> moveTo(selectedEntry.id, slot + delta) },
            onOpenSettings = entrySettingsRoute(selectedEntry)?.let { route -> { navController.navigate(route) } },
            onRemove = { viewModel.removeRowEntry(selectedEntry); pick(null) },
            onClose = { pick(null) }
        )
    }
    if (selectedWidget != null) {
        val isBuiltIn = selectedWidget.type == GridItemType.WIDGET
        val minSpan = if (isBuiltIn) WidgetKind.minSpan(selectedWidget.payload) else 1
        val maxSpan = maxOf(if (isBuiltIn) WidgetKind.maxSpan(selectedWidget.payload) else MAX_APP_WIDGET_ROWS, selectedWidget.spanY, minSpan)
        FolderSelectionBar(
            key = -selectedWidget.id,
            title = widgetName(selectedWidget),
            isWidget = true,
            showHeight = selectedWidget.type != GridItemType.ELEMENT_BOX,
            span = selectedWidget.spanY,
            canGrow = selectedWidget.spanY < maxSpan,
            canShrink = selectedWidget.spanY > minSpan,
            onSpan = { viewModel.saveFolderItems(listOf(selectedWidget.copy(spanY = it))) },
            canMoveBack = com.bisc.flauncher.ui.home.canMoveWidget(widgets, selectedWidget, -1, model.rowCount),
            canMoveOn = com.bisc.flauncher.ui.home.canMoveWidget(widgets, selectedWidget, 1, model.rowCount),
            onMove = { delta -> viewModel.saveFolderItems(com.bisc.flauncher.ui.home.moveWidgetStep(widgets, selectedWidget, delta, model.rowCount)) },
            onOpenSettings = panelFolderId?.let { folderId -> { navController.navigate("settings/folder/$folderId/widget/${selectedWidget.id}") } },
            onRemove = { pendingRemoval = selectedWidget },
            onClose = { pick(null) }
        )
    }
    pendingRemoval?.let { item ->
        com.bisc.flauncher.ui.home.ConfirmRemoveDialog(
            label = widgetName(item),
            onConfirm = { viewModel.removePanelWidget(item); pendingRemoval = null; pick(null) },
            onDismiss = { pendingRemoval = null }
        )
    }

    val rows = addRows?.second
    val widgetTiles = if (kind != RowCanvasKind.PANEL) emptyList() else widgetChoiceTiles(
        rows = rows,
        onKind = { widgetKind ->
            adding = false
            val span = widgetSpan(widgetKind, rows, MAX_APP_WIDGET_ROWS)
            reserve(span)
            viewModel.addRowWidget(row.id, widgetKind, span)
        },
        onElementBox = {
            adding = false
            reserve(null)
            viewModel.addRowElementBox(row.id) { folderId, itemId -> navController.navigate("settings/folder/$folderId/widget/$itemId") }
        },
        onAppWidget = {
            adding = false
            panelFolderId?.let { folderId ->
                viewModel.stageAppWidgetPlace(folderId) { reserve(rows ?: 2) }
                viewModel.openSystemWidgetPickerForFolder(folderId)
            }
        },
        appWidgetMaxRows = MAX_APP_WIDGET_ROWS
    )
    RowElementAdding(
        row = row,
        entries = entries,
        open = adding,
        onClose = { adding = false },
        navController = navController,
        viewModel = viewModel,
        widgetTiles = widgetTiles,
        widgetsOnlyTitle = rows?.let { pluralStringResource(R.plurals.canvas_widget_rows, it, it) }
    )
    if (kind == RowCanvasKind.PANEL) {
        val systemWidgetPickerFor by viewModel.systemWidgetPickerOpenForFolder.collectAsState()
        systemWidgetPickerFor?.takeIf { it == panelFolderId }?.let { targetFolderId ->
            val providers = remember(targetFolderId) { viewModel.installedSystemWidgetProviders() }
            com.bisc.flauncher.ui.home.SystemWidgetPickerSheet(
                providers = providers,
                onProviderSelected = { provider -> viewModel.startAddSystemWidgetToFolder(targetFolderId, provider) },
                onDismiss = viewModel::dismissSystemWidgetPicker
            )
        }
    }
}

/** Adding to the Dock, the Panel or an Element-Box on a page: the chooser, then the list to pick from. */
@Composable
private fun RowElementAdding(
    row: PageRow,
    entries: List<RowEntry>,
    open: Boolean,
    onClose: () -> Unit,
    navController: NavController,
    viewModel: HomeViewModel,
    widgetTiles: List<SettingsTile>,
    widgetsOnlyTitle: String?
) {
    val browsableApps by viewModel.labeledApps.collectAsState()
    val folders by viewModel.folders.collectAsState()
    val folderItemsByFolder by viewModel.folderItemsByFolder.collectAsState()
    val savedMapTargets by viewModel.savedMapTargets.collectAsState()
    val pinnedWebsites by viewModel.pinnedWebsites.collectAsState()
    val allPages by viewModel.allPages.collectAsState()
    val shortcutAppPickerOpen by viewModel.shortcutAppPickerOpen.collectAsState()
    val shortcutPickerForApp by viewModel.shortcutPickerForApp.collectAsState()
    val availableShortcuts by viewModel.availableShortcuts.collectAsState()
    val contactPickerOpen by viewModel.contactPickerOpen.collectAsState()
    val contactPickerList by viewModel.contactPickerList.collectAsState()
    val actionButtons by viewModel.actionButtons.collectAsState()
    var showAppPicker by remember { mutableStateOf(false) }
    var showFolderPicker by remember { mutableStateOf(false) }
    var showPagePicker by remember { mutableStateOf(false) }
    var showMapTargetPicker by remember { mutableStateOf(false) }
    var showWebsitePicker by remember { mutableStateOf(false) }
    var showAddMapTargetDialog by remember { mutableStateOf(false) }
    var showAddWebsiteDialog by remember { mutableStateOf(false) }
    var showActionButtonPicker by remember { mutableStateOf(false) }
    var pendingShortcut by remember { mutableStateOf(false) }

    if (open) {
        AddElementChooserSheet(
            onAddAppClick = { onClose(); showAppPicker = true },
            onAddFolderClick = { onClose(); showFolderPicker = true },
            onAddShortcutClick = { onClose(); pendingShortcut = true; viewModel.openShortcutAppPicker() },
            onAddMapTargetClick = { onClose(); showMapTargetPicker = true },
            onAddWebsiteClick = { onClose(); showWebsitePicker = true },
            onAddPageLinkClick = { onClose(); showPagePicker = true },
            onAddContactClick = { onClose(); viewModel.openContactPicker() },
            onAddActionButtonClick = { onClose(); showActionButtonPicker = true },
            onAddCategory = { id -> viewModel.addCategoryEntryToRow(row.id, id) },
            widgetTiles = widgetTiles,
            widgetsOnlyTitle = widgetsOnlyTitle,
            onDismiss = onClose
        )
    }
    if (showActionButtonPicker) {
        ActionButtonPickerSheet(
            buttons = actionButtons,
            onSelect = { button -> viewModel.addActionButtonEntryToRow(row.id, button.id); showActionButtonPicker = false },
            onDismiss = { showActionButtonPicker = false }
        )
    }
    if (showAppPicker) {
        ShortcutSourceAppSheet(
            apps = browsableApps,
            loadIcon = viewModel::loadIcon,
            onAppSelected = { app -> viewModel.addAppEntryToRow(row.id, app); showAppPicker = false },
            onDismiss = { showAppPicker = false }
        )
    }
    if (showFolderPicker) {
        val alreadyInRow = remember(entries) {
            entries.filter { it.type == GridItemType.FOLDER }.mapNotNull { it.payload.toLongOrNull() }.toSet()
        }
        FolderPickerDialog(
            folders = folders.filter { it.id !in alreadyInRow },
            folderItemsByFolder = folderItemsByFolder,
            loadIcon = viewModel::loadIcon,
            onPick = { folder -> viewModel.addExistingFolderToRow(row.id, folder.id); showFolderPicker = false },
            onDismiss = { showFolderPicker = false }
        )
    }
    if (showPagePicker) {
        com.bisc.flauncher.ui.home.dock.PagePickerSheet(
            pages = allPages,
            onPageSelected = { page -> viewModel.addPageLinkEntryToRow(row.id, page.id); showPagePicker = false },
            onDismiss = { showPagePicker = false }
        )
    }
    if (showMapTargetPicker) {
        SavedMapTargetPickerSheet(
            targets = savedMapTargets,
            onSelect = { target -> viewModel.addMapTargetEntryToRow(row.id, target.id); showMapTargetPicker = false },
            onAddNew = { showMapTargetPicker = false; showAddMapTargetDialog = true },
            onDismiss = { showMapTargetPicker = false }
        )
    }
    if (showWebsitePicker) {
        SavedWebsitePickerSheet(
            websites = pinnedWebsites,
            onSelect = { website -> viewModel.addWebsiteEntryToRow(row.id, website.id); showWebsitePicker = false },
            onAddNew = { showWebsitePicker = false; showAddWebsiteDialog = true },
            onDismiss = { showWebsitePicker = false }
        )
    }
    if (showAddMapTargetDialog) {
        AddMapTargetDialog(
            onSave = { label, lat, lon, address -> viewModel.addNewMapTargetToRow(row.id, label, lat, lon, address); showAddMapTargetDialog = false },
            onDismiss = { showAddMapTargetDialog = false }
        )
    }
    if (showAddWebsiteDialog) {
        AddWebsiteDialog(
            onSave = { label, url -> viewModel.addNewWebsiteToRow(row.id, label, url); showAddWebsiteDialog = false },
            onDismiss = { showAddWebsiteDialog = false }
        )
    }
    if (shortcutAppPickerOpen && pendingShortcut) {
        ShortcutSourceAppSheet(
            apps = com.bisc.flauncher.util.ProfileComponents.ownOnly(browsableApps),
            loadIcon = viewModel::loadIcon,
            onAppSelected = viewModel::selectShortcutSourceApp,
            onDismiss = { pendingShortcut = false; viewModel.dismissShortcutAppPicker() }
        )
    }
    if (pendingShortcut) shortcutPickerForApp?.let { app ->
        AppShortcutPickerDialog(
            appLabel = app.label,
            shortcuts = availableShortcuts,
            loadIcon = viewModel::loadShortcutIcon,
            onShortcutSelected = { info ->
                viewModel.addShortcutEntryToRow(row.id, info)
                pendingShortcut = false
                viewModel.dismissShortcutPicker()
            },
            onDismiss = { pendingShortcut = false; viewModel.dismissShortcutPicker() }
        )
    }
    if (contactPickerOpen) {
        com.bisc.flauncher.ui.home.dock.ContactPickerSheet(
            contacts = contactPickerList,
            loadPhoto = viewModel::loadContactPhoto,
            onSelected = { contact -> viewModel.addContactEntryToRow(row.id, contact); viewModel.dismissContactPicker() },
            onDismiss = viewModel::dismissContactPicker
        )
    }
}
