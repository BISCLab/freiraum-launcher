package com.bisc.flauncher.ui.home

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.bisc.flauncher.data.model.PageRow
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

        /** [dock] is the start page's Dock; [keepsRoom] whether this page keeps the Dock's room, with the
         *  Dock or something in its place. Every page has the same rows; one that does not keep the
         *  room grows its rows with their gaps to fill it. */
        fun of(windowHeight: Dp, topInset: Dp, navigationBar: Dp, dock: PageRow?, keepsRoom: Boolean = dock != null): PageGrid {
            val withDock = viewport(windowHeight, topInset, navigationBar, dock)
            val count = PageRowDimens.unitCount(withDock)
            if (dock == null || keepsRoom) return PageGrid(count, PageRowDimens.stretchedUnit(withDock, count))
            return PageGrid(count, PageRowDimens.grownLayout(viewport(windowHeight, topInset, navigationBar, null), count).unit)
        }
    }
}

/** Whether Home's [dock] is on page [pageId]. */
fun dockOnPage(dock: PageRow?, pageId: Long, pagesWithoutDock: Set<Long>): Boolean = dock?.enabled == true && pageId !in pagesWithoutDock

/** Whether the Panel is on page [pageId]. Like the Dock, every page decides this for itself, Home too. */
fun panelOnPage(panel: PageRow?, pageId: Long, pagesWithoutPanel: Set<Long>): Boolean = panel?.enabled == true && pageId !in pagesWithoutPanel

/** What a page shows in the Dock's place: its [standIn] (a search field or an empty row) where the
 *  Dock is not on it, else nothing. */
fun standInOnPage(dock: PageRow?, dockOn: Boolean, standIn: com.bisc.flauncher.data.model.DockStandIn?): com.bisc.flauncher.data.model.DockStandIn =
    if (dock != null && !dockOn && standIn != null) standIn else com.bisc.flauncher.data.model.DockStandIn.NONE

/** Whether a page keeps the Dock's room: the Dock is on it, or something stands in for it. The one
 *  rule for counting rows (PageContentRepository), drawing them (home screen, replica) and sizing
 *  widgets. */
fun keepsDockRoom(dock: PageRow?, dockOn: Boolean, standIn: com.bisc.flauncher.data.model.DockStandIn?): Boolean =
    dock != null && (dockOn || standInOnPage(dock, dockOn, standIn) != com.bisc.flauncher.data.model.DockStandIn.NONE)

/** The rows of a page in [viewport]: as many as fit with the Dock, stretched to fill; where the Dock's
 *  room is free they grow with their gaps into it instead. */
fun pageRowLayout(viewport: Dp, count: Int, dock: PageRow?, keepsRoom: Boolean): RowLayout =
    if (dock == null || keepsRoom) RowLayout(PageRowDimens.stretchedUnit(viewport, count), PageRowDimens.rowSpacing)
    else PageRowDimens.grownLayout(viewport, count)
