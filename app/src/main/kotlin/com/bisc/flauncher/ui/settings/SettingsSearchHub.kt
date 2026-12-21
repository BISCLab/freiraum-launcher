package com.bisc.flauncher.ui.settings

import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material.icons.filled.Search
import androidx.compose.ui.unit.dp
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.bisc.flauncher.R
import com.bisc.flauncher.data.model.SearchCategory
import com.bisc.flauncher.data.model.SearchScopes

/**
 * The search as a function, not a page: what it finds, how it looks, and the keyboard it comes
 * with. Each part once, under the name it has everywhere.
 */
@Composable
fun SettingsSearchHubScreen(navController: NavController, onBack: () -> Unit, viewModel: SettingsViewModel = hiltViewModel()) {
    val modes by viewModel.searchCategoryModes.collectAsState()
    val autoOpen by viewModel.searchKeyboardAutoOpen.collectAsState()
    val noLearning by viewModel.searchKeyboardNoLearning.collectAsState()
    val gridLook by viewModel.searchBarLook(com.bisc.flauncher.data.model.SearchBars.GRID).collectAsState()
    val lookSummary = rememberLookSummary()
    @Composable
    fun Link(title: String, summary: String?, route: String) {
        SettingsPreference(
            icon = null,
            title = title,
            summary = summary,
            onClick = { navController.navigate(route) },
            trailing = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null) }
        )
    }
    SettingsSubScreen(title = stringResource(R.string.settings_search_area), navController = navController, onBack = onBack) {
        // What it finds, and where it hands a search on.
        SettingsPreferenceGroup(title = stringResource(R.string.search_hub_content), icon = Icons.Filled.Search) {
            val on = modes.count { it.value.search }
            val onlyRail = modes.count { !it.value.search && it.value.rail }
            Link(stringResource(R.string.settings_search_found_title), stringResource(R.string.search_hub_kinds_summary, on, onlyRail), "settings/search/behavior")
            Link(stringResource(R.string.search_hub_entries), stringResource(R.string.search_hub_entries_summary), "settings/search/entries")
            Link(stringResource(R.string.search_section_favorites), null, "settings/search/favorites")
            Link(stringResource(R.string.settings_search_web_engines), null, "settings/search/web")
            Link(stringResource(R.string.settings_search_web_ai), null, "settings/search/ai")
        }
        // How it looks, wherever a search field is.
        SettingsPreferenceGroup(title = stringResource(R.string.search_hub_display), icon = Icons.Filled.Brush) {
            Link(stringResource(R.string.search_hub_look), stringResource(R.string.search_hub_look_summary), "settings/search/look")
            Link(stringResource(R.string.search_hub_grid_field), lookSummary(gridLook.field), "settings/app_grid/search_field")
        }
        // The keyboard that comes with it.
        SettingsPreferenceGroup(title = stringResource(R.string.search_hub_keyboard), icon = Icons.Filled.Keyboard) {
            DraftSwitchRow(stringResource(R.string.settings_search_keyboard_auto_open), autoOpen, viewModel::setSearchKeyboardAutoOpen, summary = stringResource(R.string.settings_search_keyboard_auto_open_summary))
            DraftSwitchRow(stringResource(R.string.settings_keyboard_no_learning), noLearning, viewModel::setSearchKeyboardNoLearning, summary = stringResource(R.string.settings_keyboard_no_learning_summary))
            Link(stringResource(R.string.settings_search_keyboard_label), stringResource(R.string.search_hub_keyboard_strip_summary), "settings/search/keyboard")
        }
    }
}

/** The ways into the search, each with what it looks in. */
@Composable
fun SettingsSearchEntriesScreen(navController: NavController, onBack: () -> Unit, viewModel: SettingsViewModel = hiltViewModel()) {
    var editing by remember { mutableStateOf<String?>(null) }
    SettingsSubScreen(title = stringResource(R.string.search_hub_entries), navController = navController, onBack = onBack) {
        Text(stringResource(R.string.search_hub_entries_summary), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        SettingsPreferenceGroup {
            SearchScopes.ALL_ENTRIES.forEach { entry ->
                val scope by viewModel.searchScope(entry).collectAsState()
                SettingsPreference(
                    icon = null,
                    title = searchEntryLabel(entry),
                    summary = searchScopeSummary(scope),
                    onClick = { editing = entry },
                    trailing = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null) }
                )
            }
        }
    }
    editing?.let { entry ->
        val saved by viewModel.searchScope(entry).collectAsState()
        var draft by rememberDraft(saved)
        SettingsEditPage(
            title = searchEntryLabel(entry),
            onDismiss = { editing = null },
            onSave = { viewModel.setSearchScope(entry, draft) },
            dirty = draft != saved
        ) {
            SearchScopeSection(entry, draft, { draft = it }, viewModel)
        }
    }
}

/** From which ways in one kind is searched; changes apply at once. */
@Composable
internal fun SearchedFromGroup(kind: SearchCategory, viewModel: SettingsViewModel) {
    val modes by viewModel.searchCategoryModes.collectAsState()
    val order by viewModel.searchCategoryOrder.collectAsState()
    // Everything the search has switched on, for an entry that searches in all of it.
    val all = order.filter { modes[it]?.off != true }.toSet()
    SettingsPreferenceGroup(title = stringResource(R.string.search_kind_searched_from), icon = Icons.Filled.TouchApp) {
        SearchScopes.ALL_ENTRIES.forEach { entry ->
            val scope by viewModel.searchScope(entry).collectAsState()
            val on = scope == null || kind in scope!!
            SettingsPreference(
                icon = null,
                title = searchEntryLabel(entry),
                onClick = {
                    val now = scope ?: all
                    val next = if (on) now - kind else now + kind
                    // At least one kind stays; all of them again counts as everything.
                    if (next.isNotEmpty()) viewModel.setSearchScope(entry, if (next.containsAll(all)) null else next)
                },
                trailing = { Checkbox(checked = on, onCheckedChange = null) }
            )
        }
    }
}

/** How many ways in search one kind, for its line in the list. */
@Composable
internal fun searchedFromCount(kind: SearchCategory, viewModel: SettingsViewModel): Int =
    SearchScopes.ALL_ENTRIES.count { entry ->
        val scope by viewModel.searchScope(entry).collectAsState()
        scope == null || kind in scope!!
    }
