package com.bisc.flauncher.ui.settings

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
 * The search as an area of its own: what it finds (the kinds, and from where they are searched),
 * how its page looks, and how it behaves.
 */
@Composable
fun SettingsSearchHubScreen(navController: NavController, onBack: () -> Unit, viewModel: SettingsViewModel = hiltViewModel()) {
    val modes by viewModel.searchCategoryModes.collectAsState()
    val autoOpen by viewModel.searchKeyboardAutoOpen.collectAsState()
    val noLearning by viewModel.searchKeyboardNoLearning.collectAsState()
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
        Text(stringResource(R.string.search_hub_intro), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        SettingsPreferenceGroup(title = stringResource(R.string.search_hub_what), icon = Icons.Filled.Search) {
            val on = modes.count { it.value.search }
            val onlyRail = modes.count { !it.value.search && it.value.rail }
            Link(stringResource(R.string.settings_search_found_title), stringResource(R.string.search_hub_kinds_summary, on, onlyRail), "settings/search/behavior")
            Link(stringResource(R.string.search_hub_entries), stringResource(R.string.search_hub_entries_summary), "settings/search/entries")
        }
        SettingsPreferenceGroup(title = stringResource(R.string.search_hub_page), icon = Icons.Filled.Brush) {
            Link(stringResource(R.string.search_hub_look), stringResource(R.string.search_hub_look_summary), "settings/search/look")
            Link(stringResource(R.string.search_fields_title), stringResource(R.string.search_fields_hub_summary), "settings/search/fields")
        }
        SettingsPreferenceGroup(title = stringResource(R.string.search_hub_behavior), icon = Icons.Filled.Tune) {
            DraftSwitchRow(stringResource(R.string.settings_search_keyboard_auto_open), autoOpen, viewModel::setSearchKeyboardAutoOpen, summary = stringResource(R.string.settings_search_keyboard_auto_open_summary))
            DraftSwitchRow(stringResource(R.string.settings_keyboard_no_learning), noLearning, viewModel::setSearchKeyboardNoLearning, summary = stringResource(R.string.settings_keyboard_no_learning_summary))
            Link(stringResource(R.string.search_section_favorites), null, "settings/search/favorites")
            Link(stringResource(R.string.settings_search_web_engines), null, "settings/search/web")
            Link(stringResource(R.string.settings_search_web_ai), null, "settings/search/ai")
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

/**
 * Every search field: the same size and place everywhere, each place with its own look and bar.
 * The Text search and the App grid have theirs in their stacks; the one in place of the Dock is set
 * here. For all of them at once: Colors & shapes.
 */
@Composable
fun SettingsSearchFieldsScreen(navController: NavController, onBack: () -> Unit, open: String? = null, viewModel: SettingsViewModel = hiltViewModel()) {
    var editing by remember { mutableStateOf(open) }
    @Composable
    fun Link(title: String, summary: String?, onClick: () -> Unit) {
        SettingsPreference(icon = null, title = title, summary = summary, onClick = onClick, trailing = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null) })
    }
    val lookSummary = rememberLookSummary()
    @Composable
    fun placeSummary(place: String): String {
        val look by viewModel.searchBarLook(place).collectAsState()
        val bar = if (look.panelShown) stringResource(R.string.search_fields_with_bar) else stringResource(R.string.search_fields_without_bar)
        return lookSummary(look.field) + " · " + bar
    }
    SettingsSubScreen(title = stringResource(R.string.search_fields_title), navController = navController, onBack = onBack) {
        Text(stringResource(R.string.search_fields_intro), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        SettingsPreferenceGroup(title = stringResource(R.string.search_fields_places), icon = Icons.Filled.Place) {
            Link(stringResource(R.string.looks_where_text_search), placeSummary(com.bisc.flauncher.data.model.SearchBars.TEXT)) { navController.navigate("settings/search/field") }
            Link(stringResource(R.string.looks_where_app_grid), placeSummary(com.bisc.flauncher.data.model.SearchBars.GRID)) { navController.navigate("settings/app_grid/search_field") }
            Link(stringResource(R.string.search_place_dock), placeSummary(com.bisc.flauncher.data.model.SearchBars.DOCK)) { editing = com.bisc.flauncher.data.model.SearchBars.DOCK }
        }
        SettingsPreferenceGroup(title = stringResource(R.string.search_fields_all), icon = Icons.Filled.SelectAll) {
            Link(stringResource(R.string.search_fields_all_fields), null) { navController.navigate("settings/appearance/colors/part_SEARCH_BAR") }
            Link(stringResource(R.string.search_fields_all_bars), null) { navController.navigate("settings/appearance/colors/part_SEARCH_PANEL") }
        }
    }
    editing?.let { place ->
        val saved by viewModel.searchBarLook(place).collectAsState()
        var draft by rememberDraft(saved)
        val background by viewModel.globalBackground.collectAsState()
        val dark = com.bisc.flauncher.ui.home.search.rememberSurfaceIsDark(com.bisc.flauncher.data.model.ElementAppearance(fillMode = com.bisc.flauncher.data.model.ElementFillMode.NONE), background)
        androidx.compose.runtime.CompositionLocalProvider(com.bisc.flauncher.ui.home.LocalSurfaceIsDark provides dark) {
            SettingsEditPage(
                title = stringResource(R.string.search_place_dock),
                onDismiss = { editing = null; if (open != null) onBack() },
                onSave = { viewModel.setSearchBarLook(place, draft) },
                dirty = draft != saved,
                header = {
                    // The page's bottom in small, with the field as it will look.
                    androidx.compose.foundation.layout.Box(
                        androidx.compose.ui.Modifier.fillMaxWidth().height(120.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(16.dp)),
                        contentAlignment = androidx.compose.ui.Alignment.BottomCenter
                    ) {
                        com.bisc.flauncher.ui.home.dock.BackgroundFill(background, androidx.compose.ui.Modifier.matchParentSize())
                        com.bisc.flauncher.ui.home.search.SearchBar(draft, atBottom = true, edgeSpace = 12.dp, fieldElement = null, panelElement = null) { ink ->
                            com.bisc.flauncher.ui.home.search.SearchFieldHint(stringResource(R.string.search_field_hint), ink)
                        }
                    }
                }
            ) {
                SettingsTree {
                    TreeFrame(stringResource(R.string.settings_app_grid_search_field), Icons.Filled.Search, { null }, null, null, startOpen = false, keepComposed = true) {
                        TreeBranchBody {
                            item(40.dp) {
                                if (draft.field != null) SettingsPreferenceGroup {
                                    SettingsPreference(icon = null, title = stringResource(R.string.color_back_to_all), summary = stringResource(R.string.search_fields_reset_summary), onClick = { draft = draft.copy(field = null) })
                                }
                                SearchFieldLookOptions(draft) { draft = it }
                            }
                        }
                    }
                    TreeFrame(stringResource(R.string.search_panel_title), Icons.Filled.ViewAgenda, { null }, null, null, startOpen = false, keepComposed = true) {
                        TreeBranchBody {
                            item(40.dp) {
                                if (draft.panel != null) SettingsPreferenceGroup {
                                    SettingsPreference(icon = null, title = stringResource(R.string.color_back_to_all), summary = stringResource(R.string.search_fields_reset_summary), onClick = { draft = draft.copy(panel = null) })
                                }
                                SearchPanelOptions(draft) { draft = it }
                            }
                        }
                    }
                }
            }
        }
    }
}
