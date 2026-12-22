package com.bisc.flauncher.ui.settings

import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.ViewColumn
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material.icons.Icons
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavController
import com.bisc.flauncher.R
import com.bisc.flauncher.data.model.GridConstants
import com.bisc.flauncher.data.model.appearance
import com.bisc.flauncher.ui.home.HomeViewModel

/** What an Element-Box on a page holds, live; its entries are added, moved and removed right away. */
@Composable
internal fun ColumnScope.ElementBoxContent(row: com.bisc.flauncher.data.model.PageRow, navController: NavController, viewModel: HomeViewModel, onRow: (com.bisc.flauncher.data.model.PageRow) -> Unit) {
    RowContentEditor(row, RowCanvasKind.BOX, row.appearance(), row.cornerRadiusPercent, navController, viewModel, onColumns = { onRow(row.copy(columns = it)) })
}

/** An element box's form: as a pill or a grid, and whether it reaches the screen edges. Its columns are set in its grid. */
@Composable
internal fun ColumnScope.ElementBoxForm(row: com.bisc.flauncher.data.model.PageRow, onRow: (com.bisc.flauncher.data.model.PageRow) -> Unit) {
    SettingsPreferenceGroup(title = stringResource(R.string.settings_element_box_form_label), icon = Icons.Filled.Dashboard) {
        DraftSwitchRow(stringResource(R.string.settings_element_box_pill_mode_label), row.pillMode, { onRow(row.copy(pillMode = it)) }, summary = stringResource(R.string.settings_element_box_pill_mode_summary))
    }
    SettingsPreferenceGroup(title = stringResource(R.string.settings_widgets_edge_label), icon = Icons.Filled.Fullscreen) {
        DraftSwitchRow(stringResource(R.string.settings_widgets_edge_to_edge_label), row.edgeToEdge, { onRow(row.copy(edgeToEdge = it)) }, info = stringResource(R.string.settings_edge_to_edge_summary))
    }
}

/** An element box, the way in from outside: its page's stack, opened on it. */
@Composable
fun SettingsElementBoxEditScreen(pageId: Long, rowId: Long, navController: NavController, onBack: () -> Unit) {
    SettingsHomeStackScreen(pageId = pageId, navController = navController, onBack = onBack, startElement = "row_$rowId")
}
