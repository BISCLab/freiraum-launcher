package com.bisc.flauncher.ui.settings

import com.bisc.flauncher.ui.home.WIDGET_ROW_STEP

/** A widget as the content editor sees it: orderIndex / [WIDGET_ROW_STEP] is the row it sits above. */
internal data class CanvasWidget(val id: Long, val orderIndex: Int, val spanY: Int)

/** The id a widget about to be added has in a [CanvasChange]. */
private const val NEW_WIDGET = Long.MIN_VALUE

/**
 * What a content editor shows, as plain numbers: the width of each row, which element sits in
 * which cell (cells counted across the rows) and the widgets above the rows.
 */
internal data class CanvasModel(
    val widths: List<Int>,
    val elements: Map<Int, Long>,
    val widgets: List<CanvasWidget> = emptyList()
) {
    val rowCount: Int get() = widths.size
    val cellCount: Int get() = widths.sum()
    /** A new row is as wide as the last one. */
    val ghostWidth: Int get() = widths.lastOrNull() ?: 4

    fun rowStart(row: Int): Int =
        if (row <= rowCount) widths.take(row).sum() else cellCount + (row - rowCount) * ghostWidth

    fun widthOf(row: Int): Int = widths.getOrElse(row) { ghostWidth }

    fun rowOf(slot: Int): Int {
        var start = 0
        widths.forEachIndexed { r, w -> if (slot < start + w) return r; start += w }
        return rowCount + (slot - start) / ghostWidth.coerceAtLeast(1)
    }

    fun rowCells(row: Int): List<Long?> = List(widthOf(row)) { elements[rowStart(row) + it] }

    /** Rows past the end are always empty. */
    fun rowEmpty(row: Int): Boolean = row >= rowCount || rowCells(row).all { it == null }

    fun slotOf(id: Long): Int? = elements.entries.firstOrNull { it.value == id }?.key

    /** The widgets above each row, and last those below all rows. */
    fun groups(): List<List<CanvasWidget>> =
        (0..rowCount).map { g -> widgets.filter { minOf(it.orderIndex / WIDGET_ROW_STEP, rowCount) == g }.sortedWith(compareBy({ it.orderIndex }, { it.id })) }

    /** Rows [from] to [to] can become one widget: all empty, with no widget between them. */
    fun rowsJoinable(from: Int, to: Int): Boolean {
        val lo = minOf(from, to)
        val hi = maxOf(from, to)
        val groups = groups()
        return (lo..hi).all { rowEmpty(it) } && (lo + 1..hi).all { it > rowCount || groups.getOrNull(it).isNullOrEmpty() }
    }
}

/** What to write after a change: new row widths (null = as they are), new places by id, and the
 *  place of a widget about to be added. */
internal data class CanvasChange(
    val widths: List<Int>?,
    val elementSlots: Map<Long, Int>,
    val widgetIndexes: Map<Long, Int>,
    val newWidgetIndex: Int? = null
)

/** Every widget numbered by its group and its place in it; only those that change. */
private fun numbered(groups: List<List<CanvasWidget>>, before: List<CanvasWidget>): Pair<Map<Long, Int>, Int?> {
    val all = groups.flatMapIndexed { g, list -> list.mapIndexed { i, w -> w.id to g * WIDGET_ROW_STEP + i } }
    val old = before.associate { it.id to it.orderIndex }
    val changed = all.filter { (id, index) -> id != NEW_WIDGET && old[id] != index }.toMap()
    return changed to all.firstOrNull { it.first == NEW_WIDGET }?.second
}

/** All elements with their cells after the rows got [newWidths], each row's cells given by [line]. */
private fun CanvasModel.reslot(newWidths: List<Int>, line: (Int) -> List<Long?>): Map<Long, Int> {
    val slots = mutableMapOf<Long, Int>()
    var start = 0
    newWidths.indices.forEach { r ->
        line(r).forEachIndexed { c, id -> if (id != null) slots[id] = start + c }
        start += newWidths[r]
    }
    return slots.filter { (id, slot) -> slotOf(id) != slot }
}

/** An element onto [to]: whatever is there takes its old cell. A cell of the new row makes it real. */
internal fun CanvasModel.moveElement(id: Long, to: Int): CanvasChange? {
    val from = slotOf(id) ?: return null
    if (from == to || to < 0) return null
    val grown = if (to >= cellCount) widths + List(rowOf(to) - rowCount + 1) { ghostWidth } else null
    val other = elements[to]
    return CanvasChange(grown, buildMap { put(id, to); if (other != null) put(other, from) }, emptyMap())
}

/** A widget into group [group] (above that row; the last group is below all rows) at [position]. */
internal fun CanvasModel.moveWidget(id: Long, group: Int, position: Int): CanvasChange? {
    val groups = groups().map { it.toMutableList() }
    val g0 = groups.indexOfFirst { list -> list.any { it.id == id } }
    if (g0 < 0) return null
    val i0 = groups[g0].indexOfFirst { it.id == id }
    val widget = groups[g0].removeAt(i0)
    val g = group.coerceIn(0, rowCount)
    var pos = position
    if (g == g0 && i0 < position) pos--
    groups[g].add(pos.coerceIn(0, groups[g].size), widget)
    val (indexes, _) = numbered(groups, widgets)
    return if (indexes.isEmpty()) null else CanvasChange(null, emptyMap(), indexes)
}

/**
 * Rows [first] until [first] + [count] become a widget: the real ones among them go, the elements
 * and widgets below move up, and the new widget takes their place. Rows past the end only count.
 */
internal fun CanvasModel.widgetFromRows(first: Int, count: Int): CanvasChange {
    val lo = first.coerceIn(0, rowCount)
    val hi = (first + count).coerceIn(lo, rowCount)
    val removed = hi - lo
    val old = groups()
    val groups = mutableListOf<List<CanvasWidget>>()
    for (g in 0 until lo) groups += old[g]
    val here = if (removed == 0) old[lo] + CanvasWidget(NEW_WIDGET, 0, 1)
    else (lo until hi).flatMap { old[it] } + CanvasWidget(NEW_WIDGET, 0, 1) + old[hi]
    groups += here
    for (g in hi + 1..rowCount) groups += old[g]
    val newWidths = widths.filterIndexed { i, _ -> i !in lo until hi }
    val slots = reslot(newWidths) { r -> rowCells(if (r < lo) r else r + removed) }
    val (indexes, newIndex) = numbered(groups, widgets)
    return CanvasChange(newWidths.takeIf { removed > 0 }, slots, indexes, newIndex)
}

/** A widget added from a tapped empty cell of [row]: an empty row it replaces, the new row at the
 *  bottom puts it below all rows, otherwise it goes right under the row. */
internal fun CanvasModel.widgetAtTap(row: Int?): CanvasChange = when {
    row == null || row >= rowCount -> widgetFromRows(rowCount, 1)
    rowEmpty(row) -> widgetFromRows(row, 1)
    else -> {
        val groups = groups().map { it.toMutableList() }
        groups[row + 1].add(0, CanvasWidget(NEW_WIDGET, 0, 1))
        val (indexes, newIndex) = numbered(groups, widgets)
        CanvasChange(null, emptyMap(), indexes, newIndex)
    }
}

/** Free cells in the rows other than [row]. */
private fun CanvasModel.freeOutside(row: Int): Int =
    (0 until rowCount).filter { it != row }.sumOf { r -> rowCells(r).count { it == null } }

/** [moved] into the first free cells of [lines], in row order; null when they don't all fit. */
private fun fill(lines: List<MutableList<Long?>>, moved: List<Long>): List<List<Long?>>? {
    val rest = moved.toMutableList()
    lines.forEach { line -> line.indices.forEach { c -> if (line[c] == null && rest.isNotEmpty()) line[c] = rest.removeAt(0) } }
    return if (rest.isEmpty()) lines else null
}

/** A row can lose a cell when one of its cells is empty, or its last element fits in another row. */
internal fun CanvasModel.canShrink(row: Int): Boolean =
    widthOf(row) > 1 && (rowCells(row).any { it == null } || freeOutside(row) > 0)

/** [row] gets [width] cells. Growing adds a cell at the end; shrinking drops the last empty one,
 *  or moves the last element to the first free cell of another row. */
internal fun CanvasModel.setRowWidth(row: Int, width: Int): CanvasChange? {
    if (row !in widths.indices || width < 1) return null
    val cells = rowCells(row).toMutableList()
    val moved = mutableListOf<Long>()
    while (cells.size < width) cells += null
    while (cells.size > width) {
        val i = cells.lastIndexOf(null)
        if (i >= 0) cells.removeAt(i) else cells.removeAt(cells.lastIndex)?.let { moved += it }
    }
    val newWidths = widths.toMutableList().apply { this[row] = width }
    val lines = fill(newWidths.indices.map { r -> (if (r == row) cells else rowCells(r)).toMutableList() }, moved) ?: return null
    return CanvasChange(newWidths, reslot(newWidths) { r -> lines[r] }, emptyMap())
}

/** A row can go when there is another one and its elements fit in the others' free cells. */
internal fun CanvasModel.canRemoveRow(row: Int): Boolean =
    row in widths.indices && rowCount > 1 && rowCells(row).count { it != null } <= freeOutside(row)

/** [row] taken out; its elements move to the first free cells, what is below moves up. Its widgets
 *  join the next row's. */
internal fun CanvasModel.removeRow(row: Int): CanvasChange? {
    if (!canRemoveRow(row)) return null
    val old = groups()
    val groups = mutableListOf<List<CanvasWidget>>()
    for (g in 0 until row) groups += old[g]
    groups += old[row] + old[row + 1]
    for (g in row + 2..rowCount) groups += old[g]
    val newWidths = widths.filterIndexed { i, _ -> i != row }
    val lines = fill(newWidths.indices.map { r -> rowCells(if (r < row) r else r + 1).toMutableList() }, rowCells(row).filterNotNull()) ?: return null
    val (indexes, _) = numbered(groups, widgets)
    return CanvasChange(newWidths, reslot(newWidths) { r -> lines[r] }, indexes)
}

/** A new empty row at the end. */
internal fun CanvasModel.addRow(): CanvasChange = CanvasChange(widths + ghostWidth, emptyMap(), emptyMap())
