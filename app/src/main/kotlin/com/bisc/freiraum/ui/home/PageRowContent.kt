package com.bisc.freiraum.ui.home

import com.bisc.freiraum.data.model.extras
import com.bisc.freiraum.ui.home.dock.elementFill
import com.bisc.freiraum.ui.theme.designGlow
import com.bisc.freiraum.ui.home.dock.shownContentColor
import com.bisc.freiraum.ui.home.dock.shownBorderColor
import com.bisc.freiraum.data.model.TileKind
import com.bisc.freiraum.data.model.TileFace
import com.bisc.freiraum.data.model.face
import com.bisc.freiraum.data.model.showsShortcutPicture
import com.bisc.freiraum.ui.forAppName
import android.content.ComponentName
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.automirrored.filled.Shortcut
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.ViewCarousel
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bisc.freiraum.data.model.RowEntry
import com.bisc.freiraum.data.model.Folder
import com.bisc.freiraum.data.model.FolderItem
import com.bisc.freiraum.data.model.GestureAction
import com.bisc.freiraum.data.model.GestureActionType
import com.bisc.freiraum.data.model.GridItemType
import com.bisc.freiraum.data.model.LauncherPage
import com.bisc.freiraum.data.model.LauncherPageKind
import com.bisc.freiraum.data.model.PageRow
import com.bisc.freiraum.data.model.PageRowType
import com.bisc.freiraum.data.model.PinnedContact
import com.bisc.freiraum.data.model.PinnedWebsite
import com.bisc.freiraum.data.model.SavedMapTarget
import com.bisc.freiraum.data.model.WidgetKind
import com.bisc.freiraum.data.model.appearance
import com.bisc.freiraum.data.model.clockDateAction
import com.bisc.freiraum.data.model.clockTimeAction
import com.bisc.freiraum.data.settings.IconShape
import com.bisc.freiraum.ui.home.dock.DockDimens
import com.bisc.freiraum.ui.home.dock.PageIconGlyph
import com.bisc.freiraum.ui.home.dock.PageIconGlyphImage
import com.bisc.freiraum.ui.home.dock.UNSET_APP_SLOT_COLOR
import com.bisc.freiraum.ui.home.dock.defaultColor
import com.bisc.freiraum.ui.home.dock.resolveElementColors
import com.bisc.freiraum.ui.home.dock.unsetAppSlotIcon
import com.bisc.freiraum.ui.home.widgets.ClockWidget
import com.bisc.freiraum.ui.home.widgets.MusicWidget
import com.bisc.freiraum.ui.home.widgets.NotesWidget
import com.bisc.freiraum.ui.home.widgets.SystemWidgetView
import com.bisc.freiraum.ui.home.widgets.WeatherWidget
import com.bisc.freiraum.ui.home.widgets.WidgetCard
import com.bisc.freiraum.ui.pageLabel
import com.bisc.freiraum.util.launchApp
import com.bisc.freiraum.util.launchMapTarget
import com.bisc.freiraum.util.openWebsite

/** Renders one [PageRow], full page width, at its own height (widgets) or content-driven height (an element box). */
@Composable
fun PageRowContent(
    row: PageRow,
    entries: List<RowEntry>,
    folders: List<Folder>,
    folderItemsByFolder: Map<Long, List<FolderItem>>,
    savedMapTargets: List<SavedMapTarget> = emptyList(),
    pinnedWebsites: List<PinnedWebsite> = emptyList(),
    pages: List<LauncherPage> = emptyList(),
    loadIcon: (ComponentName) -> ImageBitmap?,
    loadPackIcon: (String, String) -> ImageBitmap? = { _, _ -> null },
    resolveLabel: (ComponentName) -> String = { "" },
    onFolderClick: (Long) -> Unit,
    onShortcutClick: (String) -> Unit = {},
    onOpenPageLink: (Long, LauncherPageKind) -> Unit = { _, _ -> },
    onExecuteAction: (GestureAction) -> Unit = {},
    iconShape: IconShape = IconShape.ROUNDED_SQUARE,
    iconSizeScale: Float = 1f,
    onSystemWidgetViewReady: ((android.view.View) -> Unit)? = null
) {
    when (row.type) {
        PageRowType.WIDGET -> {
            val horizontalMargin = if (row.edgeToEdge) 0.dp else DockDimens.horizontalMargin
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(PageRowDimens.spanHeight(LocalRowUnitHeight.current, row.spanY, LocalRowSpacing.current))
            ) {
                when (row.payload) {
                    WidgetKind.CLOCK -> ClockWidget(
                        style = row.clockStyle,
                        timeFormat = row.clockTimeFormat,
                        dateFormat = row.clockDateFormat,
                        showNextAlarm = row.clockShowNextAlarm,
                        alignment = row.clockAlignment,
                        customInk = row.appearance().shownContentColor()?.let { Color(it) },
                        onDateClick = row.clockDateAction().takeIf { it.type != GestureActionType.NONE }?.let { action -> { onExecuteAction(action) } },
                        onTimeClick = row.clockTimeAction().takeIf { it.type != GestureActionType.NONE }?.let { action -> { onExecuteAction(action) } }
                    )
                    WidgetKind.MUSIC -> MusicWidget(appearance = row.appearance(), cornerRadiusPercent = row.cornerRadiusPercent, horizontalMargin = horizontalMargin, coverRounded = row.extras.coverRounded)
                    WidgetKind.WEATHER -> WeatherWidget(appearance = row.appearance(), cornerRadiusPercent = row.cornerRadiusPercent, horizontalMargin = horizontalMargin, pagingButtons = row.pagingButtons, pagingLook = row.extras.arrows)
                    WidgetKind.NOTES -> NotesWidget(appearance = row.appearance(), cornerRadiusPercent = row.cornerRadiusPercent, horizontalMargin = horizontalMargin, spanY = row.spanY, pagingButtons = row.pagingButtons, pagingLook = row.extras.arrows)
                    WidgetKind.CATEGORIES -> com.bisc.freiraum.ui.home.widgets.CategoryWidget(row = row, horizontalMargin = horizontalMargin)
                    WidgetKind.SPACER -> Unit
                    else -> if (com.bisc.freiraum.data.widgets.SourceWidgets.isSource(row.payload)) {
                        com.bisc.freiraum.ui.home.widgets.SourceWidget(row.payload, row.appearance(), row.cornerRadiusPercent, horizontalMargin)
                    }
                }
            }
        }
        PageRowType.SYSTEM_WIDGET -> {
            val appWidgetId = remember(row.payload) { row.payload.toIntOrNull() }
            if (appWidgetId != null) {
                val horizontalMargin = if (row.edgeToEdge) 0.dp else DockDimens.horizontalMargin
                val exactHeightPx = row.heightPx
                val rowHeight = if (exactHeightPx != null && exactHeightPx > 0) {
                    with(androidx.compose.ui.platform.LocalDensity.current) { exactHeightPx.toDp() }
                } else {
                    PageRowDimens.spanHeight(LocalRowUnitHeight.current, row.spanY, LocalRowSpacing.current)
                }
                SystemWidgetView(
                    appWidgetId = appWidgetId,
                    modifier = Modifier.fillMaxWidth().height(rowHeight),
                    appearance = row.appearance(),
                    cornerRadiusPercent = row.cornerRadiusPercent,
                    horizontalMargin = horizontalMargin,
                    onHostedViewReady = onSystemWidgetViewReady
                )
            }
        }
        PageRowType.ELEMENT_BOX -> {
            if (row.pillMode) {
                PillRow(
                    row = row,
                    entries = entries,
                    folders = folders,
                    folderItemsByFolder = folderItemsByFolder,
                    savedMapTargets = savedMapTargets,
                    pinnedWebsites = pinnedWebsites,
                    pages = pages,
                    loadIcon = loadIcon,
                    loadPackIcon = loadPackIcon,
                    resolveLabel = resolveLabel,
                    iconShape = iconShape,
                    onFolderClick = onFolderClick,
                    onShortcutClick = onShortcutClick,
                    onOpenPageLink = onOpenPageLink
                )
            } else {
                ElementBoxGrid(
                    row = row,
                    entries = entries,
                    folders = folders,
                    folderItemsByFolder = folderItemsByFolder,
                    savedMapTargets = savedMapTargets,
                    pinnedWebsites = pinnedWebsites,
                    pages = pages,
                    loadIcon = loadIcon,
                    loadPackIcon = loadPackIcon,
                    resolveLabel = resolveLabel,
                    onFolderClick = onFolderClick,
                    onShortcutClick = onShortcutClick,
                    onOpenPageLink = onOpenPageLink,
                    iconSizeScale = iconSizeScale
                )
            }
        }
        // Neither the dock nor the Panel ever render inline as a row - HomeScreen strips both out
        // before handing the rest to PageRowsColumn and renders them itself, directly, as their own
        // floating layers outside the pager (see HomeScreen's floating dock Box and Panel overlay).
        // These rows only still exist as markers carrying their own per-row appearance/entries;
        // PageRowType must stay exhaustive.
        PageRowType.SEARCH_BAR, PageRowType.PANEL -> Unit
    }
}

@Composable
private fun ElementBoxGrid(
    row: PageRow,
    entries: List<RowEntry>,
    folders: List<Folder>,
    folderItemsByFolder: Map<Long, List<FolderItem>>,
    savedMapTargets: List<SavedMapTarget>,
    pinnedWebsites: List<PinnedWebsite>,
    pages: List<LauncherPage>,
    loadIcon: (ComponentName) -> ImageBitmap?,
    loadPackIcon: (String, String) -> ImageBitmap?,
    resolveLabel: (ComponentName) -> String,
    onFolderClick: (Long) -> Unit,
    onShortcutClick: (String) -> Unit,
    onOpenPageLink: (Long, LauncherPageKind) -> Unit,
    iconSizeScale: Float = 1f
) {
    val horizontalMargin = if (row.edgeToEdge) 0.dp else DockDimens.horizontalMargin
    // Height rounded up to whole row units (icons centered inside), so the box sits on the page's
    // row grid like every widget does.
    WidgetCard(
        modifier = Modifier.fillMaxWidth().snapHeightToRowGrid(LocalRowUnitHeight.current),
        appearance = row.appearance(),
        cornerRadiusPercent = row.cornerRadiusPercent,
        horizontalMargin = horizontalMargin,
        contentPadding = 12.dp,
        verticalArrangement = Arrangement.Center
    ) {
        GridEntries(
            entries = entries,
            columns = row.columns.coerceAtLeast(1),
            folders = folders,
            folderItemsByFolder = folderItemsByFolder,
            savedMapTargets = savedMapTargets,
            pinnedWebsites = pinnedWebsites,
            pages = pages,
            loadIcon = loadIcon,
            loadPackIcon = loadPackIcon,
            resolveLabel = resolveLabel,
            onFolderClick = onFolderClick,
            onShortcutClick = onShortcutClick,
            onOpenPageLink = onOpenPageLink,
            iconSizeScale = iconSizeScale
        )
    }
}

/** The actual grid of cells, extracted from [ElementBoxGrid] so the Favorites/Panel (which wraps this
 *  directly in its own [com.bisc.freiraum.ui.home.dock.DockPanelSurface] shell instead of a
 *  [WidgetCard]) can reuse the exact same per-type cell rendering, now extended with an optional
 *  [totalSlots]/[onAddEmptySlot] pair (pad with tappable "+" cells up to a target grid shape,
 *  the dock's "+" slot idea generalized to two dimensions), [GridItemType.CONTACT], and
 *  [rowColumns]/[onEditEntry] for the Panel's own per-row-column, centered shape (see their own
 *  doc comments below). Ordinary in-page element boxes pass neither of the Panel-only params - a
 *  single [columns] value, stretched to fill the row's full width, same as before. */
@Composable
fun GridEntries(
    entries: List<RowEntry>,
    columns: Int,
    folders: List<Folder>,
    folderItemsByFolder: Map<Long, List<FolderItem>>,
    savedMapTargets: List<SavedMapTarget>,
    pinnedWebsites: List<PinnedWebsite>,
    pages: List<LauncherPage>,
    loadIcon: (ComponentName) -> ImageBitmap?,
    loadPackIcon: (String, String) -> ImageBitmap?,
    resolveLabel: (ComponentName) -> String,
    onFolderClick: (Long) -> Unit,
    onShortcutClick: (String) -> Unit,
    onOpenPageLink: (Long, LauncherPageKind) -> Unit,
    pinnedContacts: List<PinnedContact> = emptyList(),
    loadContactPhoto: suspend (Long, String?) -> ImageBitmap? = { _, _ -> null },
    onContactClick: (Long) -> Unit = {},
    actionButtons: List<com.bisc.freiraum.data.model.ActionButton> = emptyList(),
    onActionButtonClick: (com.bisc.freiraum.data.model.ActionButton) -> Unit = {},
    showLabels: Boolean = true,
    labelColor: Color = Color.White,
    iconSizeScale: Float = 1f,
    totalSlots: Int? = null,
    onAddEmptySlot: ((Int) -> Unit)? = null,
    // The Panel's own shape: one column count per sub-row (see PageRow.panelRows), each row
    // centered around the middle with fixed-size cells and a constant gap - rather than stretched
    // with Arrangement.SpaceEvenly to fill the full width - so a 3-wide row and a 5-wide row both
    // read as "centered, evenly spaced" instead of the shorter one looking stretched out. When set,
    // this entirely replaces the [columns]/[totalSlots] flat-chunking path below.
    rowColumns: List<Int>? = null,
    // Settings-only: when set, tapping any *filled* cell calls this instead of its normal live
    // action (launch the app, open the folder, …) - the Panel's Elements editor uses it to let you
    // remove an entry by tapping it directly, instead of a separate reorderable list underneath.
    onEditEntry: ((RowEntry) -> Unit)? = null,
    // The Dock's own need: every sub-row centered within the same fixed reference width (sized for
    // this many columns) instead of its own actual content width, so a shorter row (e.g. 4 icons)
    // gets the same edge-to-icon gap as a full row (5 icons) rather than extra Arrangement.Center
    // slack making its edges sit further in. Null (the Panel's case) sizes each row to its content.
    referenceColumnCount: Int? = null,
    // Vertical gap between sub-rows - also Dock-only (0 keeps the Panel's rows flush, as before).
    rowGap: androidx.compose.ui.unit.Dp = 0.dp,
    // Dock/Panel: each entry sits in the slot its orderIndex names, so removing one leaves a gap
    // instead of shifting the rest along. Otherwise entries simply fill the slots in order.
    fixedSlots: Boolean = false,
    // Settings-only: the entry picked in a live editor, outlined in the accent.
    selectedEntryId: Long? = null
) {
    @Composable
    fun Cell(entry: RowEntry?, slotIndex: Int) {
        if (entry == null) {
            if (onAddEmptySlot != null) EmptyGridSlotCell(onClick = { onAddEmptySlot(slotIndex) }, iconSizeScale = iconSizeScale)
            return
        }
        val editOverride = onEditEntry?.let { cb -> { cb(entry) } }
        val picked = selectedEntryId != null && entry.id == selectedEntryId
        Box(
            modifier = if (picked) Modifier.border(2.dp, androidx.compose.material3.MaterialTheme.colorScheme.primary, RoundedCornerShape(14.dp)) else Modifier
        ) {
        when (entry.type) {
            GridItemType.APP -> AppIconCell(payload = entry.payload, loadIcon = loadIcon, resolveLabel = resolveLabel, showLabel = showLabels, labelColor = labelColor, iconSizeScale = iconSizeScale, onClickOverride = editOverride)
            GridItemType.FOLDER -> {
                val folderId = remember(entry.payload) { entry.payload.toLongOrNull() }
                val folder = folders.find { it.id == folderId }
                val previewItems = folderId?.let { folderItemsByFolder[it] }.orEmpty()
                FolderCell(folder = folder, previewItems = previewItems, loadIcon = loadIcon, loadPackIcon = loadPackIcon, onClick = editOverride ?: { if (folderId != null) onFolderClick(folderId) }, showLabel = showLabels, labelColor = labelColor, iconSizeScale = iconSizeScale)
            }
            GridItemType.SHORTCUT -> ShortcutCell(payload = entry.payload, onClick = editOverride ?: { onShortcutClick(entry.payload) }, showLabel = showLabels, labelColor = labelColor, iconSizeScale = iconSizeScale)
            GridItemType.MAP_TARGET -> {
                val targetId = remember(entry.payload) { entry.payload.toLongOrNull() }
                val target = savedMapTargets.find { it.id == targetId }
                MapTargetCell(target = target, showLabel = showLabels, labelColor = labelColor, iconSizeScale = iconSizeScale, onClickOverride = editOverride)
            }
            GridItemType.WEBSITE -> {
                val websiteId = remember(entry.payload) { entry.payload.toLongOrNull() }
                val website = pinnedWebsites.find { it.id == websiteId }
                WebsiteCell(website = website, showLabel = showLabels, labelColor = labelColor, iconSizeScale = iconSizeScale, onClickOverride = editOverride)
            }
            GridItemType.PAGE -> {
                val pageId = remember(entry.payload) { entry.payload.toLongOrNull() }
                val page = pages.find { it.id == pageId }
                PageLinkCell(page = page, pages = pages, onClick = editOverride ?: { if (page != null) onOpenPageLink(page.id, page.kind) }, showLabel = showLabels, labelColor = labelColor, iconSizeScale = iconSizeScale)
            }
            GridItemType.CONTACT -> {
                val contactId = remember(entry.payload) { entry.payload.toLongOrNull() }
                val contact = pinnedContacts.find { it.contactId == contactId }
                ContactCell(
                    contact = contact,
                    loadContactPhoto = loadContactPhoto,
                    onClick = editOverride ?: { if (contactId != null) onContactClick(contactId) },
                    showLabel = showLabels,
                    labelColor = labelColor,
                    iconSizeScale = iconSizeScale
                )
            }
            GridItemType.ACTION_BUTTON -> {
                val buttonId = remember(entry.payload) { entry.payload.toLongOrNull() }
                val button = actionButtons.find { it.id == buttonId }
                ActionButtonCell(
                    button = button,
                    onClick = editOverride ?: { if (button != null) onActionButtonClick(button) },
                    showLabel = showLabels,
                    labelColor = labelColor,
                    iconSizeScale = iconSizeScale
                )
            }
            GridItemType.CATEGORY -> {
                val category = LauncherCategories.find(entry.payload.toLongOrNull())?.category
                CategoryCell(
                    category = category,
                    shape = elementCellShape(LocalIconShape.current),
                    onClick = editOverride ?: { if (category != null) LauncherCategories.open(category.id) },
                    showLabel = showLabels,
                    labelColor = labelColor,
                    iconSizeScale = iconSizeScale
                )
            }
            GridItemType.WIDGET, GridItemType.SYSTEM_WIDGET, GridItemType.ELEMENT_BOX -> Unit
        }
        }
    }

    if (rowColumns != null) {
        val bySlot = if (fixedSlots) {
            // Each entry in its slot; one whose slot is beyond the rows or already taken goes into
            // the first free slot instead of out of sight.
            val capacity = rowColumns.sumOf { it.coerceAtLeast(1) }
            val placed = mutableMapOf<Int, RowEntry>()
            val stray = mutableListOf<RowEntry>()
            entries.sortedBy { it.orderIndex }.forEach { e ->
                if (e.orderIndex in 0 until capacity && e.orderIndex !in placed) placed[e.orderIndex] = e else stray += e
            }
            stray.forEach { e -> (0 until capacity).firstOrNull { it !in placed }?.let { placed[it] = e } }
            placed
        } else null
        fun entryAt(slot: Int): RowEntry? = bySlot?.get(slot) ?: if (bySlot == null) entries.getOrNull(slot) else null
        var consumed = 0
        val cellWidth = 64.dp * iconSizeScale
        val columnGap = 16.dp
        fun widthFor(cols: Int) = cellWidth * cols + columnGap * (cols - 1).coerceAtLeast(0)
        val referenceWidth = referenceColumnCount?.let { widthFor(it.coerceAtLeast(1)) }
        rowColumns.forEachIndexed { rowIndex, cols ->
            if (rowIndex > 0 && rowGap > 0.dp) Spacer(Modifier.height(rowGap))
            val safeCols = cols.coerceAtLeast(1)
            val rowStart = consumed
            consumed += safeCols
            val containerWidth = referenceWidth?.let { maxOf(it, widthFor(safeCols)) } ?: widthFor(safeCols)
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Row(modifier = Modifier.width(containerWidth), horizontalArrangement = Arrangement.Center) {
                    repeat(safeCols) { slot ->
                        if (slot > 0) Spacer(Modifier.width(columnGap))
                        Box(modifier = Modifier.width(cellWidth)) {
                            Cell(entryAt(rowStart + slot), rowStart + slot)
                        }
                    }
                }
            }
        }
    } else {
        val safeColumns = columns.coerceAtLeast(1)
        val padded: List<RowEntry?> = if (totalSlots != null && onAddEmptySlot != null) {
            entries + List((totalSlots - entries.size).coerceAtLeast(0)) { null }
        } else {
            entries
        }
        padded.chunked(safeColumns).forEachIndexed { chunkIndex, chunk ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                repeat(safeColumns) { slot ->
                    Box(modifier = Modifier.weight(1f)) {
                        Cell(chunk.getOrNull(slot), chunkIndex * safeColumns + slot)
                    }
                }
            }
        }
    }
}

/** Clip shape for the cell types whose background box is drawn directly in Compose rather than
 *  baked into a cached bitmap - see [LocalIconShape]'s doc comment for why those need this instead
 *  of just picking up the shape for free the way app icons do. */
/** An action button's symbol when it has none of its own: what it does. */
internal fun actionButtonDefaultIcon(type: com.bisc.freiraum.data.model.ActionButtonActionType?) = when (type) {
    com.bisc.freiraum.data.model.ActionButtonActionType.PANEL -> Icons.Filled.Dashboard
    com.bisc.freiraum.data.model.ActionButtonActionType.DOCK -> Icons.Filled.Apps
    com.bisc.freiraum.data.model.ActionButtonActionType.ANDROID_SETTING -> Icons.Filled.Settings
    com.bisc.freiraum.data.model.ActionButtonActionType.LAUNCHER_SETTINGS -> Icons.Filled.Tune
    com.bisc.freiraum.data.model.ActionButtonActionType.SHORTCUT -> Icons.AutoMirrored.Filled.Shortcut
    com.bisc.freiraum.data.model.ActionButtonActionType.SEARCH -> Icons.Filled.Search
    else -> Icons.Filled.ViewCarousel
}

private fun elementCellShape(iconShape: IconShape): Shape = iconShape.cellShape(16.dp)

/** The same outline as the app icons (see AppIconLoader), for cells drawn beside them. */
fun IconShape.cellShape(rounded: androidx.compose.ui.unit.Dp): Shape = when (this) {
    IconShape.CIRCLE -> CircleShape
    IconShape.ROUNDED_SQUARE -> RoundedCornerShape(rounded)
    IconShape.SQUARE -> androidx.compose.ui.graphics.RectangleShape
    IconShape.SQUIRCLE -> RoundedCornerShape(32)
    IconShape.TEARDROP -> RoundedCornerShape(topStartPercent = 50, topEndPercent = 50, bottomEndPercent = 8, bottomStartPercent = 50)
    IconShape.LEAF -> RoundedCornerShape(topStartPercent = 50, topEndPercent = 8, bottomEndPercent = 50, bottomStartPercent = 8)
}

@Composable
private fun EmptyGridSlotCell(onClick: () -> Unit, iconSizeScale: Float = 1f) {
    Column(modifier = Modifier.clickable(onClick = onClick).padding(4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(56.dp * iconSizeScale)
                .clip(elementCellShape(LocalIconShape.current))
                .background(UNSET_APP_SLOT_COLOR),
            contentAlignment = Alignment.Center
        ) {
            Icon(imageVector = unsetAppSlotIcon, contentDescription = androidx.compose.ui.res.stringResource(com.bisc.freiraum.R.string.a11y_add_here), tint = Color.White)
        }
    }
}

@Composable
internal fun AppIconCell(
    payload: String,
    loadIcon: (ComponentName) -> ImageBitmap?,
    resolveLabel: (ComponentName) -> String,
    showLabel: Boolean = true,
    labelColor: Color = Color.White,
    iconSizeScale: Float = 1f,
    onClickOverride: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val componentName = remember(payload) { ComponentName.unflattenFromString(payload) }
    val bitmap = rememberAppIcon(componentName, loadIcon)
    val label = componentName?.let(resolveLabel).orEmpty()
    // This app's own icon-size override if it has one, otherwise the flat scale passed in.
    // Not in a list, where all symbols are the same size so the names line up.
    val effectiveIconSizeScale = LocalIconSizeResolver.current?.takeIf { !LocalCellsAsRows.current }?.invoke(payload) ?: iconSizeScale
    // Not while it is being edited in the settings (the tap means something else there).
    val menu = rememberAppMenu(componentName.takeIf { onClickOverride == null }, label)

    CellLayout(
        modifier = Modifier
            .combinedClickable(
                enabled = onClickOverride != null || componentName != null,
                onLongClick = menu?.open,
                onClick = { if (onClickOverride != null) onClickOverride() else componentName?.let { launchApp(context, it) } }
            )
            .padding(4.dp)
    ) {
        menu?.Menu?.invoke()
        if (bitmap != null) {
            Image(bitmap = bitmap, contentDescription = label, modifier = Modifier.size(56.dp * effectiveIconSizeScale).notificationDot(componentName?.packageName).iconEffect(bitmap))
        } else {
            Spacer(
                modifier = Modifier
                    .size(56.dp * effectiveIconSizeScale)
                    .background(Color.White.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
            )
        }
        if (showLabel) {
            Spacer(Modifier.height(8.dp))
            GridLabel(label, color = labelColor)
        }
    }
}

@Composable
private fun ShortcutCell(payload: String, onClick: () -> Unit, showLabel: Boolean = true, labelColor: Color = Color.White, iconSizeScale: Float = 1f) {
    val label = remember(payload) { payload.split("|").getOrNull(2)?.takeIf { it.isNotBlank() } ?: payload.substringBefore('|') }
    CellLayout(
        modifier = Modifier.clickable(onClick = onClick).padding(4.dp)
    ) {
        val icon = rememberShortcutIcon(payload)
        if (icon != null) androidx.compose.foundation.Image(icon, contentDescription = null, modifier = Modifier.size(56.dp * iconSizeScale).iconEffect(icon))
        else Icon(imageVector = Icons.AutoMirrored.Filled.Shortcut, contentDescription = null, modifier = Modifier.size(56.dp * iconSizeScale))
        if (showLabel) {
            Spacer(Modifier.height(8.dp))
            GridLabel(label, color = labelColor)
        }
    }
}

@Composable
private fun MapTargetCell(target: SavedMapTarget?, showLabel: Boolean = true, labelColor: Color = Color.White, iconSizeScale: Float = 1f, onClickOverride: (() -> Unit)? = null) {
    val context = LocalContext.current
    CellLayout(
        modifier = Modifier
            .clickable(enabled = onClickOverride != null || target != null) {
                if (onClickOverride != null) onClickOverride() else target?.let { launchMapTarget(context, it) }
            }
            .padding(4.dp)
    ) {
        TileFaceView(
            target?.face() ?: TileFace(kind = TileKind.SYMBOL), UNSET_APP_SLOT_COLOR, target?.label.orEmpty(),
            modifier = Modifier.size(56.dp * iconSizeScale), shape = elementCellShape(LocalIconShape.current), around = labelColor, defaultSymbol = Icons.Filled.Place
        )
        if (showLabel) {
            Spacer(Modifier.height(8.dp))
            GridLabel(target?.label.orEmpty(), color = labelColor)
        }
    }
}

@Composable
private fun WebsiteCell(website: PinnedWebsite?, showLabel: Boolean = true, labelColor: Color = Color.White, iconSizeScale: Float = 1f, onClickOverride: (() -> Unit)? = null) {
    val context = LocalContext.current
    CellLayout(
        modifier = Modifier
            .clickable(enabled = onClickOverride != null || website != null) {
                if (onClickOverride != null) onClickOverride() else website?.let { openWebsite(context, it) }
            }
            .padding(4.dp)
    ) {
        TileFaceView(
            website?.face() ?: TileFace(kind = TileKind.SYMBOL), UNSET_APP_SLOT_COLOR, website?.label.orEmpty(),
            modifier = Modifier.size(56.dp * iconSizeScale), shape = elementCellShape(LocalIconShape.current), around = labelColor, defaultSymbol = Icons.Filled.Language
        )
        if (showLabel) {
            Spacer(Modifier.height(8.dp))
            GridLabel(website?.label.orEmpty(), color = labelColor)
        }
    }
}

@Composable
internal fun FolderCell(
    folder: Folder?,
    previewItems: List<FolderItem>,
    loadIcon: (ComponentName) -> ImageBitmap?,
    loadPackIcon: (String, String) -> ImageBitmap?,
    onClick: () -> Unit,
    showLabel: Boolean = true,
    labelColor: Color = Color.White,
    iconSizeScale: Float = 1f
) {
    CellLayout(
        modifier = Modifier
            .clickable(onClick = onClick)
            .padding(4.dp)
    ) {
        FolderIcon(folder = folder, previewItems = previewItems, modifier = Modifier.size(56.dp * iconSizeScale))
        if (showLabel) {
            Spacer(Modifier.height(8.dp))
            GridLabel(folder?.name.orEmpty(), color = labelColor)
        }
    }
}

@Composable
private fun PageLinkCell(page: LauncherPage?, pages: List<LauncherPage>, onClick: () -> Unit, showLabel: Boolean = true, labelColor: Color = Color.White, iconSizeScale: Float = 1f) {
    val glyph = page?.iconGlyph?.let { name -> runCatching { PageIconGlyph.valueOf(name) }.getOrNull() }
        ?: page?.let { PageIconGlyph.forPageKind(it.kind) } ?: PageIconGlyph.WIDGET_PAGE
    val background = page?.iconBackgroundColor?.let { Color(it) } ?: com.bisc.freiraum.ui.home.dock.pageDefaultColor(page, glyph)
    val tint = page?.iconColor?.let { Color(it) } ?: Color.White
    CellLayout(
        modifier = Modifier
            .clickable(enabled = page != null, onClick = onClick)
            .padding(4.dp)
    ) {
        Box(
            modifier = Modifier.size(56.dp * iconSizeScale).clip(elementCellShape(LocalIconShape.current)).background(background),
            contentAlignment = Alignment.Center
        ) {
            PageIconGlyphImage(glyph = glyph, tint = tint, modifier = Modifier.size(30.dp * iconSizeScale))
        }
        if (showLabel) {
            Spacer(Modifier.height(8.dp))
            GridLabel(page?.let { pageLabel(it, pages) }.orEmpty(), color = labelColor)
        }
    }
}

@Composable
private fun ContactCell(
    contact: PinnedContact?,
    loadContactPhoto: suspend (Long, String?) -> ImageBitmap?,
    onClick: () -> Unit,
    showLabel: Boolean = true,
    labelColor: Color = Color.White,
    iconSizeScale: Float = 1f
) {
    CellLayout(
        modifier = Modifier
            .clickable(enabled = contact != null, onClick = onClick)
            .padding(4.dp)
    ) {
        Box(modifier = Modifier.size(56.dp * iconSizeScale), contentAlignment = Alignment.Center) {
            if (contact != null) {
                com.bisc.freiraum.ui.home.dock.ContactPhotoIcon(
                    contactId = contact.contactId,
                    photoUri = contact.photoUri,
                    loadPhoto = loadContactPhoto,
                    size = 56.dp * iconSizeScale
                )
            } else {
                Icon(imageVector = Icons.Filled.Person, contentDescription = null, modifier = Modifier.size(56.dp * iconSizeScale))
            }
        }
        if (showLabel) {
            Spacer(Modifier.height(8.dp))
            GridLabel(contact?.displayName.orEmpty(), color = labelColor)
        }
    }
}

/** An action button's tile at [size], as it shows in folders. */
@Composable
internal fun ActionButtonFace(button: com.bisc.freiraum.data.model.ActionButton?, size: androidx.compose.ui.unit.Dp) {
    ActionButtonTile(button, size, elementCellShape(LocalIconShape.current), androidx.compose.material3.LocalContentColor.current)
}

/** A quick action as a tile: its symbol, or for an app shortcut without one, the shortcut's own
 *  picture, the same as the shortcut shows in a folder. */
@Composable
internal fun ActionButtonTile(button: com.bisc.freiraum.data.model.ActionButton?, size: androidx.compose.ui.unit.Dp, shape: Shape, around: Color) {
    val picture = rememberShortcutIcon(
        if (button?.showsShortcutPicture == true) "${button.shortcutPackage}|${button.shortcutId}" else ""
    )
    if (picture != null) androidx.compose.foundation.Image(picture, contentDescription = null, modifier = Modifier.size(size).iconEffect(picture))
    else TileFaceView(
        button?.face() ?: TileFace(kind = TileKind.SYMBOL), UNSET_APP_SLOT_COLOR, button?.label.orEmpty(),
        modifier = Modifier.size(size), shape = shape, around = around, defaultSymbol = actionButtonDefaultIcon(button?.actionType)
    )
}

@Composable
private fun ActionButtonCell(
    button: com.bisc.freiraum.data.model.ActionButton?,
    onClick: () -> Unit,
    showLabel: Boolean = true,
    labelColor: Color = Color.White,
    iconSizeScale: Float = 1f
) {
    CellLayout(
        modifier = Modifier
            .clickable(enabled = button != null, onClick = onClick)
            .padding(4.dp)
    ) {
        ActionButtonTile(button, 56.dp * iconSizeScale, elementCellShape(LocalIconShape.current), labelColor)
        if (showLabel) {
            Spacer(Modifier.height(8.dp))
            GridLabel(button?.label.orEmpty(), color = labelColor)
        }
    }
}

/** Per-icon clip shape for a pill-style row - shared by [PillRow] and the Dock's own flush panel in
 *  HomeScreen.kt, which lays [PillRowEntries] out directly rather than through [PillRow]. */
@Composable
fun pillItemShape(iconShape: IconShape): Shape = iconShape.cellShape(DockDimens.iconCornerRadius)

/**
 * A single non-wrapping line of entries (no per-cell text labels, uniform squircle buttons), for
 * any row with [PageRow.pillMode] set - the dock being the one instance
 * that floats outside the pager (see HomeScreen's floating dock Box, which calls this directly with
 * the home page's pinned SEARCH_BAR row), but any ordinary [PageRowType.ELEMENT_BOX] row can opt into the
 * same layout. It spans the full row width, with the fine standard margin or edge to edge per
 * [PageRow.edgeToEdge]. When [onAddEmptySlot]
 * is non-null, the row pads itself with tappable empty placeholders up to [PageRow.pillMaxEntries] - 
 * the dock's classic "tap an empty slot to fill it" invitation; an ordinary in-page pill row (edited
 * from its own Settings screen instead) passes null and simply shows however many real entries it has.
 */
@Composable
fun PillRow(
    row: PageRow,
    entries: List<RowEntry>,
    folders: List<Folder>,
    folderItemsByFolder: Map<Long, List<FolderItem>>,
    savedMapTargets: List<SavedMapTarget>,
    pinnedWebsites: List<PinnedWebsite>,
    pages: List<LauncherPage>,
    loadIcon: (ComponentName) -> ImageBitmap?,
    modifier: Modifier = Modifier,
    loadPackIcon: (String, String) -> ImageBitmap? = { _, _ -> null },
    resolveLabel: (ComponentName) -> String = { "" },
    iconShape: IconShape = IconShape.ROUNDED_SQUARE,
    onFolderClick: (Long) -> Unit = {},
    onShortcutClick: (String) -> Unit = {},
    onOpenPageLink: (Long, LauncherPageKind) -> Unit = { _, _ -> },
    onAddEmptySlot: ((Int) -> Unit)? = null,
) {
    val colors = resolveElementColors(row.appearance())
    // Same width rule as every other in-page element: the full row width, either with the fine
    // standard margin or edge to edge (PageRow.edgeToEdge).
    val sideMargin = if (row.edgeToEdge) 0.dp else DockDimens.horizontalMargin
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(
                start = sideMargin,
                end = sideMargin,
                top = DockDimens.topMargin,
                bottom = DockDimens.bottomMargin
            ),
        contentAlignment = Alignment.Center
    ) {
        val itemShape = pillItemShape(iconShape)
        val barShape = remember(row.cornerRadiusPercent) {
            com.bisc.freiraum.ui.theme.PartCornerShape(row.cornerRadiusPercent)
        }
        val barHeight = (if (row.showLabels) DockDimens.barHeight + DockDimens.labelExtraHeight else DockDimens.barHeight) + DockDimens.accessibilityExtra

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(barHeight)
                // Element boxes count as widgets for a design's effects.
                .then(Modifier.designGlow(barShape, "widgets", colors))
                .then(
                    if (colors.backgroundAlpha > 0f) Modifier.clip(barShape).elementFill(colors)
                    else Modifier
                )
                .then(
                    if (colors.showBorder) Modifier.border(colors.borderWidth, colors.borderColor, barShape) else Modifier
                )
        ) {
            PillRowEntries(
                entries = entries,
                folders = folders,
                folderItemsByFolder = folderItemsByFolder,
                savedMapTargets = savedMapTargets,
                pinnedWebsites = pinnedWebsites,
                pages = pages,
                loadIcon = loadIcon,
                loadPackIcon = loadPackIcon,
                resolveLabel = resolveLabel,
                itemShape = itemShape,
                onFolderClick = onFolderClick,
                onShortcutClick = onShortcutClick,
                onOpenPageLink = onOpenPageLink,
                onAddEmptySlot = onAddEmptySlot,
                maxEntries = row.pillMaxEntries,
                showLabels = row.showLabels,
                labelColor = row.appearance().shownContentColor()?.let { Color(it) } ?: Color.White,
                modifier = Modifier.align(Alignment.Center).fillMaxWidth().padding(horizontal = DockDimens.innerHorizontalPadding)
            )
        }
    }
}

/** The actual row of icon cells shared by [PillRow] (the floating/inline pill bar) and the Dock's own
 *  flush bottom panel in HomeScreen.kt - extracted so the panel can lay these out full-width inside
 *  its own [com.bisc.freiraum.ui.home.dock.DockPanelSurface] shell instead of [PillRow]'s pill-shaped
 *  bar Box. */
@Composable
fun PillRowEntries(
    entries: List<RowEntry>,
    folders: List<Folder>,
    folderItemsByFolder: Map<Long, List<FolderItem>>,
    savedMapTargets: List<SavedMapTarget>,
    pinnedWebsites: List<PinnedWebsite>,
    pages: List<LauncherPage>,
    loadIcon: (ComponentName) -> ImageBitmap?,
    loadPackIcon: (String, String) -> ImageBitmap? = { _, _ -> null },
    resolveLabel: (ComponentName) -> String = { "" },
    itemShape: Shape,
    onFolderClick: (Long) -> Unit = {},
    onShortcutClick: (String) -> Unit = {},
    onOpenPageLink: (Long, LauncherPageKind) -> Unit = { _, _ -> },
    onAddEmptySlot: ((Int) -> Unit)?,
    maxEntries: Int,
    showLabels: Boolean = false,
    labelColor: Color = Color.White,
    pinnedContacts: List<PinnedContact> = emptyList(),
    loadContactPhoto: suspend (Long, String?) -> ImageBitmap? = { _, _ -> null },
    onContactClick: (Long) -> Unit = {},
    actionButtons: List<com.bisc.freiraum.data.model.ActionButton> = emptyList(),
    onActionButtonClick: (com.bisc.freiraum.data.model.ActionButton) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        entries.forEach { entry ->
            // By what it shows, not its id: the next page's alike Dock keeps its icons instead of loading them anew.
            key(entry.type, entry.payload) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                // The icons' 3D drawn from the place's shape, before the clip so the shadow reaches out.
                Box(modifier = Modifier.size(DockDimens.shownIconSize).iconTileEffect(itemShape).clip(itemShape), contentAlignment = Alignment.Center) {
                    when (entry.type) {
                        GridItemType.APP -> {
                            val componentName = remember(entry.payload) { ComponentName.unflattenFromString(entry.payload) }
                            val bitmap = rememberAppIcon(componentName, loadIcon)
                            val label = componentName?.let(resolveLabel).orEmpty()
                            val menu = rememberAppMenu(componentName, label)
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .notificationDot(componentName?.packageName)
                                    .background(if (bitmap == null) UNSET_APP_SLOT_COLOR else Color.Transparent)
                                    .combinedClickable(enabled = componentName != null, onLongClick = menu?.open, onClick = { componentName?.let { launchApp(context, it) } }),
                                contentAlignment = Alignment.Center
                            ) {
                                menu?.Menu?.invoke()
                                // An app's own size, relative to the size for all apps; never past its place.
                                val resolver = LocalIconSizeResolver.current
                                val ownScale = resolver?.let { (it(entry.payload) / it("").coerceAtLeast(0.01f)).coerceAtMost(1f) } ?: 1f
                                if (bitmap != null) Image(bitmap = bitmap, contentDescription = label, modifier = Modifier.size(DockDimens.shownIconSize * ownScale))
                                else Icon(imageVector = unsetAppSlotIcon, contentDescription = null, tint = Color.White)
                            }
                        }
                        GridItemType.FOLDER -> {
                            val folderId = remember(entry.payload) { entry.payload.toLongOrNull() }
                            val folder = folders.find { it.id == folderId }
                            val previewItems = folderId?.let { folderItemsByFolder[it] }.orEmpty()
                            FolderIcon(
                                folder = folder,
                                previewItems = previewItems,
                                modifier = Modifier.fillMaxSize().clickable { folderId?.let(onFolderClick) }
                            )
                        }
                        GridItemType.SHORTCUT -> {
                            val shortcutIcon = rememberShortcutIcon(entry.payload)
                            Box(
                                modifier = Modifier.fillMaxSize().background(if (shortcutIcon == null) UNSET_APP_SLOT_COLOR else Color.Transparent).clickable { onShortcutClick(entry.payload) },
                                contentAlignment = Alignment.Center
                            ) {
                                if (shortcutIcon != null) androidx.compose.foundation.Image(shortcutIcon, contentDescription = null, modifier = Modifier.fillMaxSize())
                                else Icon(imageVector = Icons.AutoMirrored.Filled.Shortcut, contentDescription = null, tint = Color.White)
                            }
                        }
                        GridItemType.MAP_TARGET -> {
                            val targetId = remember(entry.payload) { entry.payload.toLongOrNull() }
                            val target = savedMapTargets.find { it.id == targetId }
                            Box(
                                modifier = Modifier.fillMaxSize()
                                    .clickable(enabled = target != null) { target?.let { launchMapTarget(context, it) } },
                                contentAlignment = Alignment.Center
                            ) { TileFaceView(target?.face() ?: TileFace(kind = TileKind.SYMBOL), UNSET_APP_SLOT_COLOR, target?.label.orEmpty(), modifier = Modifier.fillMaxSize(), defaultSymbol = Icons.Filled.Place) }
                        }
                        GridItemType.WEBSITE -> {
                            val websiteId = remember(entry.payload) { entry.payload.toLongOrNull() }
                            val website = pinnedWebsites.find { it.id == websiteId }
                            Box(
                                modifier = Modifier.fillMaxSize()
                                    .clickable(enabled = website != null) { website?.let { openWebsite(context, it) } },
                                contentAlignment = Alignment.Center
                            ) { TileFaceView(website?.face() ?: TileFace(kind = TileKind.SYMBOL), UNSET_APP_SLOT_COLOR, website?.label.orEmpty(), modifier = Modifier.fillMaxSize(), defaultSymbol = Icons.Filled.Language) }
                        }
                        GridItemType.PAGE -> {
                            val pageId = remember(entry.payload) { entry.payload.toLongOrNull() }
                            val page = pages.find { it.id == pageId }
                            val glyph = page?.iconGlyph?.let { name -> runCatching { PageIconGlyph.valueOf(name) }.getOrNull() }
                                ?: page?.let { PageIconGlyph.forPageKind(it.kind) } ?: PageIconGlyph.WIDGET_PAGE
                            val background = page?.iconBackgroundColor?.let { Color(it) } ?: com.bisc.freiraum.ui.home.dock.pageDefaultColor(page, glyph)
                            val tint = page?.iconColor?.let { Color(it) } ?: Color.White
                            Box(
                                modifier = Modifier.fillMaxSize().background(background)
                                    .clickable(enabled = page != null) { page?.let { onOpenPageLink(it.id, it.kind) } },
                                contentAlignment = Alignment.Center
                            ) { PageIconGlyphImage(glyph = glyph, tint = tint, modifier = Modifier.size(DockDimens.shownIconSize * 0.55f)) }
                        }
                        GridItemType.CONTACT -> {
                            val contactId = remember(entry.payload) { entry.payload.toLongOrNull() }
                            val contact = pinnedContacts.find { it.contactId == contactId }
                            Box(
                                modifier = Modifier.fillMaxSize().clickable(enabled = contact != null) { contactId?.let(onContactClick) },
                                contentAlignment = Alignment.Center
                            ) {
                                if (contact != null) {
                                    com.bisc.freiraum.ui.home.dock.ContactPhotoIcon(
                                        contactId = contact.contactId,
                                        photoUri = contact.photoUri,
                                        loadPhoto = loadContactPhoto,
                                        size = DockDimens.shownIconSize
                                    )
                                } else {
                                    Icon(imageVector = Icons.Filled.Person, contentDescription = null, tint = Color.White)
                                }
                            }
                        }
                        GridItemType.ACTION_BUTTON -> {
                            val buttonId = remember(entry.payload) { entry.payload.toLongOrNull() }
                            val button = actionButtons.find { it.id == buttonId }
                            val picture = rememberShortcutIcon(
                                if (button?.showsShortcutPicture == true) "${button.shortcutPackage}|${button.shortcutId}" else ""
                            )
                            if (picture != null) androidx.compose.foundation.Image(
                                picture, contentDescription = null,
                                modifier = Modifier.fillMaxSize().clickable { button?.let(onActionButtonClick) }
                            ) else TileFaceView(
                                button?.face() ?: TileFace(kind = TileKind.SYMBOL), UNSET_APP_SLOT_COLOR, button?.label.orEmpty(),
                                modifier = Modifier.fillMaxSize().clickable(enabled = button != null) { button?.let(onActionButtonClick) },
                                shape = androidx.compose.ui.graphics.RectangleShape,
                                defaultSymbol = actionButtonDefaultIcon(button?.actionType)
                            )
                        }
                        GridItemType.CATEGORY -> CategoryPillIcon(LauncherCategories.find(entry.payload.toLongOrNull())?.category, Modifier.fillMaxSize())
                        GridItemType.WIDGET, GridItemType.SYSTEM_WIDGET, GridItemType.ELEMENT_BOX -> Unit
                    }
                }
                if (showLabels) {
                    GridLabel(
                        text = entryLabel(entry, folders, savedMapTargets, pinnedWebsites, pages, pinnedContacts, resolveLabel, actionButtons),
                        color = labelColor,
                        modifier = Modifier.width(DockDimens.shownIconSize)
                    )
                }
                }
            }
        }
        if (onAddEmptySlot != null) {
            repeat((maxEntries - entries.size).coerceAtLeast(0)) { offset ->
                val slotIndex = entries.size + offset
                key("empty_$slotIndex") {
                    Box(
                        modifier = Modifier
                            .size(DockDimens.shownIconSize)
                            .clip(itemShape)
                            .background(UNSET_APP_SLOT_COLOR)
                            .clickable { onAddEmptySlot(slotIndex) },
                        contentAlignment = Alignment.Center
                    ) { Icon(imageVector = unsetAppSlotIcon, contentDescription = null, tint = Color.White) }
                }
            }
        }
    }
}

@Composable
private fun GridLabel(text: String, color: Color = Color.White, modifier: Modifier = Modifier) {
    val rows = LocalCellsAsRows.current
    // As a row that starts with two letters instead of the symbol: the letters before the name.
    if (rows && LocalAppRowLook.current.lead == com.bisc.freiraum.data.model.AppRowLead.LETTERS) {
        androidx.compose.foundation.layout.Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            RowMonogram(text, MONOGRAM_WIDTH, 40.dp, color = color)
            Text(text, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyLarge.copy(color = color).forAppName())
        }
        return
    }
    Text(
        text = text,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        textAlign = if (rows) androidx.compose.ui.text.style.TextAlign.Start else androidx.compose.ui.text.style.TextAlign.Center,
        modifier = modifier,
        style = (if (rows) MaterialTheme.typography.bodyLarge else MaterialTheme.typography.labelSmall).copy(color = color).forAppName()
    )
}

/** Cells as list rows: the symbol on the left, the name beside it (the Categories page beside a
 *  Dock on the side). */
val LocalCellsAsRows = androidx.compose.runtime.staticCompositionLocalOf { false }

/** A cell's symbol and name: one below the other, or side by side in a list. */
@Composable
internal fun CellLayout(modifier: Modifier, content: @Composable () -> Unit) {
    if (LocalCellsAsRows.current) {
        val look = LocalAppRowLook.current
        val line = Modifier.rowLine(look.lines, androidx.compose.material3.LocalContentColor.current)
        if (look.lead != com.bisc.freiraum.data.model.AppRowLead.ICON) {
            // Without the symbol only the name shows (it comes last, see GridLabel); the rest stays
            // laid out but unseen, so a long press menu still opens at the row.
            val minHeight = with(androidx.compose.ui.platform.LocalDensity.current) { 48.dp.roundToPx() }
            androidx.compose.ui.layout.Layout(content, Modifier.fillMaxWidth().then(line).then(modifier)) { measurables, constraints ->
                val loose = constraints.copy(minWidth = 0, minHeight = 0)
                val placeables = measurables.map { it.measure(loose) }
                val name = placeables.lastOrNull()
                val height = maxOf(name?.height ?: 0, minHeight).coerceIn(constraints.minHeight, constraints.maxHeight)
                layout(constraints.maxWidth, height) {
                    placeables.dropLast(1).forEach { it.placeWithLayer(0, 0) { alpha = 0f } }
                    name?.placeRelative(0, (height - name.height) / 2)
                }
            }
            return
        }
        androidx.compose.foundation.layout.Row(
            modifier = Modifier.fillMaxWidth().then(line).then(modifier),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) { content() }
    } else {
        Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) { content() }
    }
}

/** Resolves a display name for any [RowEntry] type - shared by [PillRowEntries]' optional
 *  captions (PageRow.showLabels) and ElementBoxGrid's own always-on per-cell labels. */
@Composable
internal fun entryLabel(
    entry: RowEntry,
    folders: List<Folder>,
    savedMapTargets: List<SavedMapTarget>,
    pinnedWebsites: List<PinnedWebsite>,
    pages: List<LauncherPage>,
    pinnedContacts: List<PinnedContact>,
    resolveLabel: (ComponentName) -> String,
    actionButtons: List<com.bisc.freiraum.data.model.ActionButton> = emptyList()
): String = when (entry.type) {
    GridItemType.APP -> ComponentName.unflattenFromString(entry.payload)?.let(resolveLabel).orEmpty()
    GridItemType.FOLDER -> folders.find { it.id == entry.payload.toLongOrNull() }?.name.orEmpty()
    GridItemType.SHORTCUT -> entry.payload.split("|").getOrNull(2)?.takeIf { it.isNotBlank() } ?: entry.payload.substringBefore('|')
    GridItemType.MAP_TARGET -> savedMapTargets.find { it.id == entry.payload.toLongOrNull() }?.label.orEmpty()
    GridItemType.WEBSITE -> pinnedWebsites.find { it.id == entry.payload.toLongOrNull() }?.label.orEmpty()
    GridItemType.PAGE -> pages.find { it.id == entry.payload.toLongOrNull() }?.let { pageLabel(it, pages) }.orEmpty()
    GridItemType.CONTACT -> pinnedContacts.find { it.contactId == entry.payload.toLongOrNull() }?.displayName.orEmpty()
    GridItemType.ACTION_BUTTON -> actionButtons.find { it.id == entry.payload.toLongOrNull() }?.label.orEmpty()
    GridItemType.CATEGORY -> LauncherCategories.find(entry.payload.toLongOrNull())?.category?.name.orEmpty()
    GridItemType.WIDGET, GridItemType.SYSTEM_WIDGET, GridItemType.ELEMENT_BOX -> ""
}
