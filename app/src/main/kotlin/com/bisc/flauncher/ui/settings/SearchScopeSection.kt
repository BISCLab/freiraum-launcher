package com.bisc.flauncher.ui.settings

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.bisc.flauncher.R
import com.bisc.flauncher.data.model.SearchCategory
import com.bisc.flauncher.data.model.SearchScopes
import com.bisc.flauncher.ui.home.search.defaultColor
import com.bisc.flauncher.ui.home.search.filterLabelRes
import com.bisc.flauncher.ui.home.search.icon
import com.bisc.flauncher.ui.home.search.settingsLabelRes

/** The draft of what the search of page [entry] looks in; null = everything. */
@Composable
fun searchScopeDraft(draft: StackDraft, viewModel: SettingsViewModel, entry: String): DraftField<Set<SearchCategory>?> {
    val stored by viewModel.searchScope(entry).collectAsState()
    return draft.field("search_scope", stored) { viewModel.setSearchScope(entry, it) }
}

/** The name of a way into the search. */
@Composable
fun searchEntryLabel(entry: String): String = stringResource(
    when {
        entry == SearchScopes.HOME || SearchScopes.isDock(entry) -> R.string.search_entry_home
        else -> when (entry) {
            SearchScopes.GESTURES -> R.string.search_entry_gestures
            SearchScopes.APP_GRID -> R.string.settings_pages_app_grid
            SearchScopes.APP_LIST -> R.string.settings_section_app_overview
            else -> R.string.settings_categories_page
        }
    }
)

/** "Everything" or the names of the kinds, for a part's summary. */
@Composable
fun searchScopeSummary(scope: Set<SearchCategory>?): String {
    if (scope == null) return stringResource(R.string.search_scope_everything)
    val context = LocalContext.current
    return SearchCategory.entries.filter { it in scope }.joinToString(", ") { context.getString(it.filterLabelRes) }
}

/** "Searches in: Everything / A selection" with a tick per kind the search function has switched on. */
@Composable
fun SearchScopeSection(entry: String, scope: Set<SearchCategory>?, onChange: (Set<SearchCategory>?) -> Unit, viewModel: SettingsViewModel, title: String? = null) {
    val order by viewModel.searchCategoryOrder.collectAsState()
    val modes by viewModel.searchCategoryModes.collectAsState()
    val kinds = order.filter { modes[it]?.off != true }
    SettingsPreferenceGroup(title = title ?: stringResource(R.string.search_scope_label), icon = Icons.Filled.Search, info = stringResource(
        when (entry) {
            SearchScopes.GESTURES -> R.string.search_scope_info_gestures
            SearchScopes.HOME -> R.string.search_scope_info_widget
            else -> if (SearchScopes.isDock(entry)) R.string.search_scope_info_widget else R.string.search_scope_info
        }
    )) {
        SettingsChoiceRow(
            title = null,
            options = listOf(true to stringResource(R.string.search_scope_all), false to stringResource(R.string.search_scope_pick)),
            selected = scope == null,
            onSelect = { all ->
                if (all) onChange(null)
                else if (scope == null) onChange(SearchScopes.default(entry) ?: setOf(SearchCategory.APPS))
            }
        )
    }
    if (scope != null) {
        SettingsPreferenceGroup {
            kinds.forEach { kind ->
                val on = kind in scope
                SettingsPreference(
                    icon = null,
                    leading = { Icon(kind.icon, contentDescription = null, tint = kind.defaultColor, modifier = Modifier.size(24.dp)) },
                    title = stringResource(kind.settingsLabelRes),
                    // At least one stays ticked.
                    onClick = { val next = if (on) scope - kind else scope + kind; if (next.isNotEmpty()) onChange(next) },
                    trailing = { Checkbox(checked = on, onCheckedChange = null) }
                )
            }
        }
    }
}
