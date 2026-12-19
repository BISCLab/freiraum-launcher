package com.bisc.flauncher.ui.settings

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.stringResource
import com.bisc.flauncher.R
import com.bisc.flauncher.data.model.SearchBarLook
import com.bisc.flauncher.ui.home.LocalSurfaceIsDark
import com.bisc.flauncher.ui.home.search.ShownSearchBar
import com.bisc.flauncher.ui.home.search.shownSearchBar

/** What a place's bar and field show now, on the page drawn behind them. */
@Composable
private fun shown(look: SearchBarLook): ShownSearchBar {
    val themeDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    return shownSearchBar(look, LocalSurfaceIsDark.current ?: themeDark, themeDark)
}

/** A place's search field: its look and corners. */
@Composable
internal fun SearchFieldLookOptions(look: SearchBarLook, onChange: (SearchBarLook) -> Unit) {
    ElementAppearanceSection(
        shown(look).field,
        { onChange(look.copy(field = it)) },
        corner = look.fieldCorner ?: 100,
        onCornerChange = { onChange(look.copy(fieldCorner = it)) }
    )
}

/** The bar a place's search field sits in: shown or not, its look and its inner corners. */
@Composable
internal fun SearchPanelOptions(look: SearchBarLook, onChange: (SearchBarLook) -> Unit) {
    StackShowSwitch(stringResource(R.string.stack_show), look.panelShown, { onChange(look.copy(panelShown = it)) }, summary = stringResource(R.string.search_panel_info))
    StackDimmed(!look.panelShown) {
        // Drawn while off too, faintly, so the look can be set before it is switched on.
        val panel = shownSearchBarPanel(look)
        ElementAppearanceSection(
            panel,
            { onChange(look.copy(panel = it)) },
            corner = look.panelCorner ?: 100,
            onCornerChange = { onChange(look.copy(panelCorner = it)) },
            cornerInfo = stringResource(R.string.search_panel_corner_info)
        )
    }
}

@Composable
private fun shownSearchBarPanel(look: SearchBarLook) = shown(look.copy(panelShown = true)).panel!!

/** "Own" for a part with a look of its own, else that it follows the base look. */
@Composable
internal fun rememberLookSummary(): (com.bisc.flauncher.data.model.ElementAppearance?) -> String {
    val automatic = stringResource(R.string.looks_follows_short)
    val own = stringResource(R.string.settings_look_custom)
    return { look -> if (look != null) own else automatic }
}

/** The search field widget in the Dock's place: its field and the bar around it, each with the
 *  way back to the design's look. */
@Composable
internal fun DockSearchWidgetOptions(draft: com.bisc.flauncher.data.model.SearchBarLook, onChange: (com.bisc.flauncher.data.model.SearchBarLook) -> Unit) {
    SettingsTree {
        TreeFrame(stringResource(R.string.settings_app_grid_search_field), androidx.compose.material.icons.Icons.Filled.Search, { null }, null, null, startOpen = false, keepComposed = true) {
            TreeBranchBody {
                item(40.dp) {
                    if (draft.field != null) SettingsPreferenceGroup {
                        SettingsPreference(icon = null, title = stringResource(R.string.color_back_to_all), summary = stringResource(R.string.search_fields_reset_summary), onClick = { onChange(draft.copy(field = null)) })
                    }
                    SearchFieldLookOptions(draft, onChange)
                }
            }
        }
        TreeFrame(stringResource(R.string.search_panel_title), androidx.compose.material.icons.Icons.Filled.ViewAgenda, { null }, null, null, startOpen = false, keepComposed = true) {
            TreeBranchBody {
                item(40.dp) {
                    if (draft.panel != null) SettingsPreferenceGroup {
                        SettingsPreference(icon = null, title = stringResource(R.string.color_back_to_all), summary = stringResource(R.string.search_fields_reset_summary), onClick = { onChange(draft.copy(panel = null)) })
                    }
                    SearchPanelOptions(draft, onChange)
                }
            }
        }
    }
}
