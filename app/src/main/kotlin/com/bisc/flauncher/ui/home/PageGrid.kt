package com.bisc.flauncher.ui.home

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.bisc.flauncher.data.model.PageRow
import com.bisc.flauncher.data.model.withDockRows
import com.bisc.flauncher.ui.home.dock.DockDimens

/**
 * A carousel page's row grid: how many row units fit ([unitCount]) and how tall one unit is drawn
 * ([unit], stretched so the units exactly fill the page). Pages don't scroll, so this decides both
 * when a page is full (PageContentRepository) and how its rows are drawn (HomeScreen); the widget
 * editor uses it to offer row-exact heights.
 */
data class PageGrid(val unitCount: Int, val unit: Dp) {
    companion object {
        /** The height left for rows: the window minus the top inset and margin above them, and below
         *  them either the Dock ([dock], with one row gap) or a margin, plus the navigation bar. */
        fun viewport(windowHeight: Dp, topInset: Dp, navigationBar: Dp, dock: PageRow?): Dp =
            windowHeight - topInset - 16.dp - navigationBar -
                if (dock != null) DockDimens.height(dock) + PageRowDimens.rowSpacing else 16.dp

        /** [dock] is the page's own Dock (see [dockForRoom]); [keepsRoom] whether its Dock is on. A page
         *  with its Dock off has the same rows and grows them with their gaps to fill the room. */
        fun of(windowHeight: Dp, topInset: Dp, navigationBar: Dp, dock: PageRow?, keepsRoom: Boolean = dock != null): PageGrid {
            val withDock = viewport(windowHeight, topInset, navigationBar, dock)
            val count = PageRowDimens.unitCount(withDock)
            if (dock == null || keepsRoom) return PageGrid(count, PageRowDimens.stretchedUnit(withDock, count))
            return PageGrid(count, PageRowDimens.grownLayout(viewport(windowHeight, topInset, navigationBar, null), count).unit)
        }
    }
}

/** A page's own Dock row; every Widgets page has one. */
fun dockOf(rowsByPage: Map<Long, List<PageRow>>, pageId: Long): PageRow? =
    rowsByPage[pageId]?.find { it.type == com.bisc.flauncher.data.model.PageRowType.SEARCH_BAR }

/** A page's own Panel row; every Widgets page has one. */
fun panelOf(rowsByPage: Map<Long, List<PageRow>>, pageId: Long): PageRow? =
    rowsByPage[pageId]?.find { it.type == com.bisc.flauncher.data.model.PageRowType.PANEL }

/** Whether page [pageId]'s own [dock] is on. */
fun dockOnPage(dock: PageRow?, pageId: Long, pagesWithoutDock: Set<Long>): Boolean = dock?.enabled == true && pageId !in pagesWithoutDock

/** Whether page [pageId]'s own [panel] is on. */
fun panelOnPage(panel: PageRow?, pageId: Long, pagesWithoutPanel: Set<Long>): Boolean = panel?.enabled == true && pageId !in pagesWithoutPanel

/** What a page shows in its Dock's place: its Dockart [kind] while the Dock is on, else null. */
fun dockKindOnPage(dock: PageRow?, dockOn: Boolean, kind: com.bisc.flauncher.data.model.DockStandIn?): com.bisc.flauncher.data.model.DockStandIn? =
    if (dock != null && dockOn) kind ?: com.bisc.flauncher.data.model.DockStandIn.DOCK else null

/** Whether a page keeps the Dock's room: whenever its Dock is on, whatever the Dockart. The one rule
 *  for counting rows (PageContentRepository), drawing them (home screen, replica) and sizing widgets. */
fun keepsDockRoom(dock: PageRow?, dockOn: Boolean): Boolean = dock != null && dockOn

/** The Dock whose height a page's rows make room for: the Dock itself, or for a search field, a
 *  widget or empty room one row without captions. Off, the Dock as it is (the rows grow into it). */
fun dockForRoom(dock: PageRow?, kind: com.bisc.flauncher.data.model.DockStandIn?): PageRow? =
    if (dock == null || kind == null || kind == com.bisc.flauncher.data.model.DockStandIn.DOCK) dock
    else dock.withDockRows(listOf(5)).copy(showLabels = false)

/** The rows of a page in [viewport]: as many as fit with the Dock, stretched to fill; where the Dock's
 *  room is free they grow with their gaps into it instead. */
fun pageRowLayout(viewport: Dp, count: Int, dock: PageRow?, keepsRoom: Boolean): RowLayout =
    if (dock == null || keepsRoom) RowLayout(PageRowDimens.stretchedUnit(viewport, count), PageRowDimens.rowSpacing)
    else PageRowDimens.grownLayout(viewport, count)
