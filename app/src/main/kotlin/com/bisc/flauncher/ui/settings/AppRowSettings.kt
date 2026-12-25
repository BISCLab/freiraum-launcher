package com.bisc.flauncher.ui.settings

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.bisc.flauncher.R
import com.bisc.flauncher.data.model.AppRowLead
import com.bisc.flauncher.data.model.AppRowLook

/** What starts an app's row: its symbol, its first two letters, or nothing. */
@Composable
internal fun AppRowLeadRow(look: AppRowLook, onChange: (AppRowLook) -> Unit) {
    SettingsChoiceRow(
        title = stringResource(R.string.app_rows_lead),
        options = listOf(
            AppRowLead.ICON to stringResource(R.string.app_rows_lead_icon),
            AppRowLead.LETTERS to stringResource(R.string.app_rows_lead_letters),
            AppRowLead.NONE to stringResource(R.string.app_rows_lead_none)
        ),
        selected = look.lead,
        onSelect = { onChange(look.copy(lead = it)) },
        info = stringResource(R.string.app_rows_lead_info)
    )
}

/** A fine line under each row. */
@Composable
internal fun AppRowLinesRow(look: AppRowLook, onChange: (AppRowLook) -> Unit) {
    DraftSwitchRow(stringResource(R.string.app_rows_lines), look.lines, { onChange(look.copy(lines = it)) }, info = stringResource(R.string.app_rows_lines_info))
}

/** Both, under a choice that turns the list on: hung on a guide line, shown while [shown]. */
@Composable
internal fun AppRowSubRows(shown: Boolean, look: AppRowLook, onChange: (AppRowLook) -> Unit) {
    SubRows(shown) {
        item { AppRowLeadRow(look, onChange) }
        item(28.dp) { AppRowLinesRow(look, onChange) }
    }
}
