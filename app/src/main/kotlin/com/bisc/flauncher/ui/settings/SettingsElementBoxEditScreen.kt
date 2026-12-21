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
internal fun ColumnScope.ElementBoxContent(row: com.bisc.flauncher.data.model.PageRow, navController: NavController, viewModel: HomeViewModel) {
    RowContentEditor(row, RowCanvasKind.BOX, row.appearance(), row.cornerRadiusPercent, navController, viewModel)
}

/** An element box's form: as a pill or a grid, its columns, and whether it reaches the screen edges. */
@Composable
internal fun ColumnScope.ElementBoxForm(row: com.bisc.flauncher.data.model.PageRow, onRow: (com.bisc.flauncher.data.model.PageRow) -> Unit) {
    SettingsPreferenceGroup(title = stringResource(R.string.settings_element_box_form_label), icon = Icons.Filled.Dashboard) {
        DraftSwitchRow(stringResource(R.string.settings_element_box_pill_mode_label), row.pillMode, { onRow(row.copy(pillMode = it)) }, summary = stringResource(R.string.settings_element_box_pill_mode_summary))
    }
    if (!row.pillMode) {
        SettingsPreferenceGroup(title = stringResource(R.string.settings_element_box_columns_label), icon = Icons.Filled.ViewColumn) {
            DraftStepperRow(
                title = stringResource(R.string.settings_element_box_columns_label),
                value = row.columns.toString(),
                onLess = { onRow(row.copy(columns = row.columns - 1)) },
                onMore = { onRow(row.copy(columns = row.columns + 1)) },
                lessEnabled = row.columns > GridConstants.MIN_ELEMENT_BOX_COLUMNS,
                moreEnabled = row.columns < GridConstants.MAX_ELEMENT_BOX_COLUMNS
            )
        }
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
