package com.bisc.flauncher.ui.settings

import androidx.compose.runtime.getValue

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.navigation.NavController
import com.bisc.flauncher.data.model.PageRow
import com.bisc.flauncher.data.model.PageRowType
import com.bisc.flauncher.data.model.appearance
import com.bisc.flauncher.ui.home.HomeViewModel

/** Finds the Home page's own pinned Panel row - mirrors [SettingsDockScreen.kt]'s rememberDockRow,
 *  same "always present once seeded, null only means not loaded yet" contract. */
@Composable
private fun rememberPanelRow(pageId: Long, viewModel: HomeViewModel): PageRow? {
    val rowsByPage by viewModel.rowsByPage.collectAsState()
    return rowsByPage[pageId]?.find { it.type == PageRowType.PANEL }
}


/** What the Panel holds, live: widgets and elements in place, its rows and captions. In the Panel's tab of a page's stack. */
@Composable
internal fun ColumnScope.PanelContent(pageId: Long, navController: NavController, viewModel: HomeViewModel, lookOverride: com.bisc.flauncher.data.model.ElementAppearance? = null, cornerOverride: Int? = null) {
    val row = rememberPanelRow(pageId, viewModel) ?: return
    RowContentEditor(row, RowCanvasKind.PANEL, lookOverride ?: row.appearance(), cornerOverride ?: row.cornerRadiusPercent, navController, viewModel)
    CaptionsSection(
        showLabels = row.showLabels,
        onShowLabelsChange = { viewModel.setRowShowLabels(row, it) },
        appearance = row.appearance(),
        onAppearanceChange = { viewModel.setRowAppearance(row, it) }
    )
}
