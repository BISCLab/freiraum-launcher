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

        /** [dock] is the start page's Dock; [shown] whether it is on this page. A page without it keeps
         *  the rows it has with the Dock, grown with their gaps to fill its room, or with [sixRows]
         *  takes one row more at the usual size. */
        fun of(windowHeight: Dp, topInset: Dp, navigationBar: Dp, dock: PageRow?, shown: Boolean = dock != null, sixRows: Boolean = false): PageGrid {
            val withDock = viewport(windowHeight, topInset, navigationBar, dock)
            val count = PageRowDimens.unitCount(withDock)
            if (dock == null || shown) return PageGrid(count, PageRowDimens.stretchedUnit(withDock, count))
            val full = viewport(windowHeight, topInset, navigationBar, null)
            return layoutWithoutDock(full, count, sixRows).let { (n, layout) -> PageGrid(n, layout.unit) }
        }

        /** A page without the Dock: [countWithDock] rows grown to fill [viewport], or one more at the usual size. */
        fun layoutWithoutDock(viewport: Dp, countWithDock: Int, sixRows: Boolean): Pair<Int, RowLayout> =
            if (sixRows) (countWithDock + 1).let { it to RowLayout(PageRowDimens.stretchedUnit(viewport, it), PageRowDimens.rowSpacing) }
            else countWithDock to PageRowDimens.grownLayout(viewport, countWithDock)
    }
}
