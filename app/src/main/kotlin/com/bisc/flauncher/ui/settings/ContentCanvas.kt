package com.bisc.flauncher.ui.settings

import androidx.compose.runtime.setValue

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.bisc.flauncher.R
import com.bisc.flauncher.data.model.ElementAppearance
import com.bisc.flauncher.ui.home.PageRowDimens
import com.bisc.flauncher.ui.home.dock.DockPanelSurface
import com.bisc.flauncher.ui.home.dock.resolveElementColors
import kotlin.math.abs
import kotlin.math.roundToInt

/** What a content editor allows where it is used. */
internal data class CanvasOptions(
    /** Widgets can go here (folders, the Panel). */
    val widgets: Boolean = false,
    /** Rows can be changed right in the editor. */
    val rowTools: Boolean = false,
    /** A dashed new row at the bottom. */
    val ghostRow: Boolean = false,
    val maxColumns: Int = 5,
    val maxRows: Int = Int.MAX_VALUE,
    val maxWidgetRows: Int = 6,
    /** Dock and Panel: cells of one size, each row centered. Otherwise the cells share the row. */
    val centered: Boolean = false,
    /** A page's Element-Box: this many columns in every row. */
    val gridColumns: Int? = null
)

internal sealed interface CanvasPick {
    data class Element(val id: Long) : CanvasPick
    data class Widget(val id: Long) : CanvasPick
}

internal data class CanvasWidgetFace(val icon: ImageVector, val label: String, val sized: Boolean)

private sealed interface CanvasDrag {
    data class Element(val id: Long, val from: Int) : CanvasDrag
    data class Widget(val id: Long) : CanvasDrag
    data class Rows(val anchor: Int, val end: Int, val blocked: Boolean = false, val tooTall: Boolean = false) : CanvasDrag
    data object NotEmpty : CanvasDrag
}

private data class DropLine(val group: Int, val position: Int, val y: Float)

/** Where every part of the editor is, to know what is under a finger. */
private class CanvasGeometry {
    var root: LayoutCoordinates? = null
    val cells = HashMap<Int, LayoutCoordinates>()
    val widgets = HashMap<Long, LayoutCoordinates>()
    val rows = HashMap<Int, LayoutCoordinates>()

    fun rect(c: LayoutCoordinates?): Rect? {
        val r = root ?: return null
        if (c == null || !c.isAttached || !r.isAttached) return null
        return r.localBoundingBoxOf(c)
    }
}

/** How much smaller than on the screen widgets are drawn here. */
private const val WIDGET_SCALE = 0.55f

/**
 * The content of a folder, the Panel, the Dock or an Element-Box, live and editable in place:
 * elements in their cells, widgets between the rows at their height. Tap a + to add, tap a part to
 * pick it. Hold a part and drag it to move it. Hold a + and drag over empty rows to make room for a
 * widget that tall. The handle at the end of a row changes the row.
 */
@Composable
internal fun ContentCanvas(
    model: CanvasModel,
    look: ElementAppearance,
    cornerPercent: Int,
    options: CanvasOptions,
    picked: CanvasPick?,
    cell: @Composable (id: Long, width: Dp, picked: Boolean, onTap: () -> Unit) -> Unit,
    widgetFace: @Composable (Long) -> CanvasWidgetFace,
    onPick: (CanvasPick?) -> Unit,
    onAdd: (slot: Int, row: Int) -> Unit,
    onMoveElement: (id: Long, slot: Int) -> Unit,
    onWidgetRows: (first: Int, count: Int) -> Unit = { _, _ -> },
    onMoveWidget: (id: Long, group: Int, position: Int) -> Unit = { _, _, _ -> },
    onRowWidth: (row: Int, width: Int) -> Unit = { _, _ -> },
    onRemoveRow: (row: Int) -> Unit = {}
) {
    val colors = resolveElementColors(look)
    val scheme = MaterialTheme.colorScheme
    val accent = scheme.primary
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    // Off: exactly as it looks, without the fields for adding and the handles.
    var showAids by rememberSaveable { mutableStateOf(true) }
    val geo = remember { CanvasGeometry() }
    var drag by remember { mutableStateOf<CanvasDrag?>(null) }
    var finger by remember { mutableStateOf(Offset.Zero) }
    var hoverSlot by remember { mutableStateOf<Int?>(null) }
    var dropLine by remember { mutableStateOf<DropLine?>(null) }
    var openRow by remember { mutableStateOf<Int?>(null) }
    var unit by remember { mutableStateOf(56.dp) }
    val current by rememberUpdatedState(model)
    val onMoveElementNow by rememberUpdatedState(onMoveElement)
    val onMoveWidgetNow by rememberUpdatedState(onMoveWidget)
    val onWidgetRowsNow by rememberUpdatedState(onWidgetRows)

    val groups = model.groups()
    val rowsDrag = drag as? CanvasDrag.Rows
    val ghostRows = when {
        !showAids || !options.ghostRow || model.rowCount >= options.maxRows -> 0
        rowsDrag != null -> maxOf(1, maxOf(rowsDrag.anchor, rowsDrag.end) - model.rowCount + 2).coerceAtMost(options.maxWidgetRows + 1)
        else -> 1
    }
    val shownRows = model.rowCount + ghostRows
    val shown by rememberUpdatedState(shownRows)
    val toolsRow = openRow?.takeIf { it < model.rowCount && showAids && options.rowTools }

    fun rowAt(y: Float): Int? {
        val rects = (0 until shown).mapNotNull { r -> geo.rect(geo.rows[r])?.let { r to it } }
        if (rects.isEmpty()) return null
        rects.firstOrNull { (_, rect) -> y >= rect.top && y <= rect.bottom }?.let { return it.first }
        if (y < rects.first().second.top) return rects.first().first
        if (y > rects.last().second.bottom) return if (options.ghostRow) rects.last().first + 1 else rects.last().first
        return null
    }

    fun cellAt(p: Offset): Int? = geo.cells.entries.firstOrNull { (slot, c) ->
        slot < current.rowStart(shown) && geo.rect(c)?.contains(p) == true
    }?.key

    fun nearestLine(p: Offset, gap: Float): DropLine? {
        val m = current
        val all = m.groups()
        val lines = mutableListOf<DropLine>()
        for (g in 0..m.rowCount) {
            val list = all[g]
            list.forEachIndexed { i, w -> geo.rect(geo.widgets[w.id])?.let { lines += DropLine(g, i, it.top - gap / 2) } }
            val end = list.lastOrNull()?.let { w -> geo.rect(geo.widgets[w.id])?.bottom?.plus(gap / 2) }
                ?: (if (g < m.rowCount) geo.rect(geo.rows[g])?.top?.minus(gap / 2) else null)
                ?: (if (g > 0) geo.rect(geo.rows[g - 1])?.bottom?.plus(gap / 2) else null)
            end?.let { lines += DropLine(g, list.size, it) }
        }
        return lines.minByOrNull { abs(it.y - p.y) }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(Brush.verticalGradient(listOf(scheme.surfaceContainerHigh, scheme.surfaceContainerHighest)))
            .onGloballyPositioned { geo.root = it }
            .pointerInput(options, showAids) {
                val gapPx = 8.dp.toPx()
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    val start = down.position
                    // A tap or a scroll stays with what is under the finger; only a long hold starts a drag.
                    val ended = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                        var result = false
                        while (!result) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val change = event.changes.firstOrNull { it.id == down.id }
                            result = change == null || !change.pressed || change.isConsumed ||
                                (change.position - start).getDistance() > viewConfiguration.touchSlop
                        }
                        true
                    }
                    if (ended != null) return@awaitEachGesture
                    val m = current
                    val slot = cellAt(start)
                    val widgetId = geo.widgets.entries.firstOrNull { (id, c) -> m.widgets.any { it.id == id } && geo.rect(c)?.contains(start) == true }?.key
                    val begun: CanvasDrag = when {
                        slot != null && m.elements[slot] != null -> CanvasDrag.Element(m.elements.getValue(slot), slot).also { hoverSlot = slot }
                        widgetId != null -> CanvasDrag.Widget(widgetId).also { dropLine = nearestLine(start, gapPx) }
                        slot != null && showAids && options.widgets -> {
                            val row = m.rowOf(slot)
                            if (m.rowEmpty(row)) CanvasDrag.Rows(row, row) else CanvasDrag.NotEmpty
                        }
                        else -> return@awaitEachGesture
                    }
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    openRow = null
                    finger = start
                    drag = begun
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val change = event.changes.firstOrNull { it.id == down.id }
                        event.changes.forEach { it.consume() }
                        if (change == null || !change.pressed) break
                        finger = change.position
                        when (val d = drag) {
                            is CanvasDrag.Element -> hoverSlot = cellAt(finger)
                            is CanvasDrag.Widget -> dropLine = nearestLine(finger, gapPx)
                            is CanvasDrag.Rows -> {
                                val target = rowAt(finger.y) ?: d.end
                                val step = if (target > d.anchor) 1 else -1
                                var end = d.anchor
                                var blocked = false
                                var tooTall = false
                                while (end != target) {
                                    val next = end + step
                                    if (abs(next - d.anchor) + 1 > options.maxWidgetRows) { tooTall = true; break }
                                    if (!current.rowsJoinable(d.anchor, next)) { blocked = true; break }
                                    end = next
                                }
                                drag = d.copy(end = end, blocked = blocked, tooTall = tooTall)
                            }
                            else -> Unit
                        }
                    }
                    when (val d = drag) {
                        is CanvasDrag.Element -> hoverSlot?.takeIf { it != d.from }?.let { onMoveElementNow(d.id, it) }
                        is CanvasDrag.Widget -> dropLine?.let { onMoveWidgetNow(d.id, it.group, it.position) }
                        is CanvasDrag.Rows -> onWidgetRowsNow(minOf(d.anchor, d.end), abs(d.end - d.anchor) + 1)
                        else -> Unit
                    }
                    drag = null
                    hoverSlot = null
                    dropLine = null
                }
            }
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 24.dp)) {
            DockPanelSurface(appearance = look, shape = com.bisc.flauncher.ui.theme.PartCornerShape(cornerPercent), modifier = Modifier.fillMaxWidth()) {
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val handle = if (options.rowTools && showAids) 28.dp else 0.dp
                    val columns = maxOf(options.gridColumns ?: 0, model.widths.maxOrNull() ?: 4, if (ghostRows > 0) model.ghostWidth else 0).coerceAtLeast(1)
                    val gap = if (options.centered) 10.dp else 4.dp
                    val area = maxWidth - 16.dp - handle * 2
                    val cellWidth = ((area - gap * (columns - 1)) / columns).coerceIn(24.dp, 80.dp)
                    androidx.compose.runtime.SideEffect { if (cellWidth != unit) unit = cellWidth }
                    val addBox = (cellWidth - 8.dp).coerceIn(22.dp, 52.dp)

                    @Composable
                    fun WidgetTile(widget: CanvasWidget) {
                        val face = widgetFace(widget.id)
                        val isPicked = picked == CanvasPick.Widget(widget.id)
                        val lifted = (drag as? CanvasDrag.Widget)?.id == widget.id
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(PageRowDimens.spanHeight(PageRowDimens.rowUnitHeight, widget.spanY) * WIDGET_SCALE)
                                .onGloballyPositioned { geo.widgets[widget.id] = it }
                                .graphicsLayer { alpha = if (lifted) 0.3f else 1f }
                                .clip(RoundedCornerShape(14.dp))
                                .background(colors.contentColor.copy(alpha = 0.10f))
                                .border(if (isPicked) 2.dp else 1.dp, if (isPicked) accent else colors.contentColor.copy(alpha = 0.15f), RoundedCornerShape(14.dp))
                                .clickable { onPick(if (isPicked) null else CanvasPick.Widget(widget.id)) }
                                .padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(face.icon, contentDescription = null, tint = colors.contentColor.copy(alpha = 0.8f), modifier = Modifier.size(20.dp))
                            com.bisc.flauncher.ui.FitText(face.label, color = colors.contentColor, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Clip, modifier = Modifier.weight(1f))
                            if (face.sized) Text(
                                pluralStringResource(R.plurals.settings_widget_size_rows, widget.spanY, widget.spanY),
                                color = colors.contentColor.copy(alpha = 0.6f),
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }

                    @Composable
                    fun RowTools(row: Int) {
                        val width = model.widthOf(row)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(scheme.surfaceContainerHighest)
                                .border(1.dp, accent.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                                .padding(start = 12.dp, end = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(stringResource(R.string.settings_panel_row_number, row + 1), style = MaterialTheme.typography.labelLarge, color = scheme.onSurface, modifier = Modifier.weight(1f))
                            IconButton(onClick = { onRowWidth(row, width - 1) }, enabled = model.canShrink(row)) {
                                Icon(Icons.Filled.Remove, contentDescription = stringResource(R.string.a11y_less))
                            }
                            Text(pluralStringResource(R.plurals.canvas_row_cells, width, width), style = MaterialTheme.typography.labelLarge, color = scheme.onSurface, textAlign = TextAlign.Center)
                            IconButton(onClick = { onRowWidth(row, width + 1) }, enabled = width < options.maxColumns) {
                                Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.a11y_more))
                            }
                            val canRemove = model.rowEmpty(row) && model.rowCount > 1
                            IconButton(onClick = { openRow = null; onRemoveRow(row) }, enabled = canRemove) {
                                Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.canvas_row_remove))
                            }
                        }
                    }

                    @Composable
                    fun RowLine(row: Int) {
                        val ghost = row >= model.rowCount
                        val cells = if (ghost) List(model.ghostWidth) { null } else model.rowCells(row)
                        val start = model.rowStart(row)
                        val selection = rowsDrag?.let { minOf(it.anchor, it.end)..maxOf(it.anchor, it.end) }
                        val selected = selection != null && row in selection
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .onGloballyPositioned { geo.rows[row] = it }
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (selected) accent.copy(alpha = 0.24f) else Color.Transparent),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (handle > 0.dp) Spacer(Modifier.width(handle))
                            Row(
                                modifier = Modifier.weight(1f),
                                horizontalArrangement = if (options.centered) Arrangement.spacedBy(gap, Alignment.CenterHorizontally) else Arrangement.spacedBy(gap)
                            ) {
                                cells.forEachIndexed { c, id ->
                                    val slot = start + c
                                    val hovered = (drag is CanvasDrag.Element) && hoverSlot == slot
                                    Box(
                                        modifier = (if (options.centered) Modifier.width(cellWidth) else Modifier.weight(1f))
                                            .onGloballyPositioned { geo.cells[slot] = it }
                                            .clip(RoundedCornerShape(14.dp))
                                            .then(if (hovered) Modifier.background(accent.copy(alpha = 0.22f)).border(2.dp, accent, RoundedCornerShape(14.dp)) else Modifier),
                                        contentAlignment = Alignment.TopCenter
                                    ) {
                                        when {
                                            id != null -> {
                                                val lifted = (drag as? CanvasDrag.Element)?.id == id
                                                val isPicked = picked == CanvasPick.Element(id)
                                                Box(Modifier.graphicsLayer { alpha = if (lifted) 0.3f else 1f }) {
                                                    cell(id, cellWidth, isPicked) { onPick(if (isPicked) null else CanvasPick.Element(id)) }
                                                }
                                            }
                                            !showAids -> Spacer(Modifier.padding(4.dp).size(addBox))
                                            else -> Box(
                                                modifier = Modifier
                                                    .padding(4.dp)
                                                    .size(addBox)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .dashedOutline(accent.copy(alpha = if (ghost) 0.45f else 1f), 12.dp)
                                                    .clickable { onAdd(slot, row) },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.a11y_add_here), tint = accent.copy(alpha = if (ghost) 0.5f else 1f))
                                            }
                                        }
                                    }
                                }
                                options.gridColumns?.let { cols ->
                                    if (!options.centered && cells.size < cols) Spacer(Modifier.weight((cols - cells.size).toFloat()))
                                }
                            }
                            if (handle > 0.dp) {
                                if (ghost) Spacer(Modifier.width(handle))
                                else Box(
                                    modifier = Modifier
                                        .size(handle)
                                        .clip(CircleShape)
                                        .background(if (toolsRow == row) accent.copy(alpha = 0.2f) else Color.Transparent)
                                        .clickable(onClickLabel = stringResource(R.string.canvas_row_tools, row + 1)) { openRow = if (openRow == row) null else row },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Filled.MoreVert, contentDescription = stringResource(R.string.canvas_row_tools, row + 1), tint = colors.contentColor.copy(alpha = 0.7f), modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }

                    Column(modifier = Modifier.fillMaxWidth().padding(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (row in 0 until shownRows) {
                            if (row <= model.rowCount) groups[row].forEach { WidgetTile(it) }
                            RowLine(row)
                            if (toolsRow == row) RowTools(row)
                        }
                        if (shownRows <= model.rowCount) groups[model.rowCount].forEach { WidgetTile(it) }
                    }
                }
            }
        }

        // What is being dragged, under the finger; where a widget would land; what the rows become.
        Box(Modifier.matchParentSize()) {
            when (val d = drag) {
                is CanvasDrag.Element -> {
                    val half = with(density) { (unit / 2).roundToPx() }
                    Box(
                        modifier = Modifier
                            .offset { IntOffset(finger.x.roundToInt() - half, finger.y.roundToInt() - half) }
                            .width(unit)
                            .graphicsLayer { scaleX = 1.12f; scaleY = 1.12f }
                    ) { cell(d.id, unit, true) {} }
                }
                is CanvasDrag.Widget -> {
                    dropLine?.let { line ->
                        Box(
                            modifier = Modifier
                                .offset { IntOffset(0, line.y.roundToInt() - with(density) { 2.dp.roundToPx() }) }
                                .fillMaxWidth()
                                .padding(horizontal = 28.dp)
                                .height(4.dp)
                                .background(accent, CircleShape)
                        )
                    }
                    val face = widgetFace(d.id)
                    Row(
                        modifier = Modifier
                            .offset { IntOffset(0, finger.y.roundToInt() - with(density) { 22.dp.roundToPx() }) }
                            .fillMaxWidth()
                            .padding(horizontal = 48.dp)
                            .height(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(accent)
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(face.icon, contentDescription = null, tint = scheme.onPrimary, modifier = Modifier.size(20.dp))
                        Text(face.label, color = scheme.onPrimary, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                is CanvasDrag.Rows, CanvasDrag.NotEmpty -> {
                    val lines = when (d) {
                        is CanvasDrag.Rows -> {
                            val count = abs(d.end - d.anchor) + 1
                            listOfNotNull(
                                pluralStringResource(R.plurals.canvas_widget_rows, count, count),
                                if (d.blocked) stringResource(R.string.canvas_rows_blocked) else null,
                                if (d.tooTall) stringResource(R.string.canvas_rows_too_tall, options.maxWidgetRows) else null
                            )
                        }
                        else -> listOf(stringResource(R.string.canvas_row_not_empty))
                    }
                    Column(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 2.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(scheme.inverseSurface)
                            .padding(horizontal = 14.dp, vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        lines.forEachIndexed { i, text ->
                            Text(text, color = scheme.inverseOnSurface, style = if (i == 0) MaterialTheme.typography.labelLarge else MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center)
                        }
                    }
                }
                null -> Unit
            }
        }
        if (drag == null) IconButton(onClick = { showAids = !showAids }, modifier = Modifier.align(Alignment.TopEnd).padding(2.dp).size(36.dp)) {
            Icon(
                if (showAids) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                contentDescription = stringResource(if (showAids) R.string.canvas_show_real else R.string.settings_folder_show_aids),
                tint = scheme.onSurfaceVariant
            )
        }
    }
}
