package com.bisc.flauncher.ui.settings

import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Search
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.bisc.flauncher.R
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import com.bisc.flauncher.data.model.SearchBars
import com.bisc.flauncher.data.model.SearchFavoritesMode
import com.bisc.flauncher.data.model.SearchCategory
import com.bisc.flauncher.data.model.SearchScopes

/**
 * The search function: what it finds, where it starts and what it looks in there, how it is built
 * and looks, and the keyboard it comes with. The parts carry the numbers of its preview.
 */
@Composable
fun SettingsSearchHubScreen(
    navController: NavController,
    onBack: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
    home: com.bisc.flauncher.ui.home.HomeViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val modes by viewModel.searchCategoryModes.collectAsState()
    val favoritesMode by viewModel.searchFavoritesMode.collectAsState()
    val engines by viewModel.searchEngines.collectAsState()
    val aiApps by viewModel.searchAiApps.collectAsState()
    val autoOpen by viewModel.searchKeyboardAutoOpen.collectAsState()
    val noLearning by viewModel.searchKeyboardNoLearning.collectAsState()
    val capOn by viewModel.searchKeyboardCapEnabled.collectAsState()
    val atBottom by viewModel.searchBarAtBottom.collectAsState()
    val barLook by viewModel.searchBarLook(SearchBars.TEXT).collectAsState()
    val railShown by viewModel.searchBarShowCategories.collectAsState()
    val railLeft by viewModel.searchCategoryRailLeft.collectAsState()
    val railLook by viewModel.searchRailAppearance.collectAsState()
    val resultsLook by viewModel.searchResultsAppearance.collectAsState()
    val bubbleLook by viewModel.searchRailBubbleAppearance.collectAsState()
    val allPages by home.allPages.collectAsState()
    val standIns by home.pageDockStandIns.collectAsState()
    val lookSummary = rememberLookSummary()
    val off = stringResource(R.string.stack_summary_off)
    val none = stringResource(R.string.search_hub_none)

    @Composable
    fun Link(title: String, summary: String?, route: String, number: Int? = null) {
        SettingsPreference(
            icon = null,
            title = title,
            summary = summary,
            leading = number?.let { { NumberBadge(it, size = 28.dp) } },
            onClick = { navController.navigate(route) },
            trailing = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null) }
        )
    }

    SettingsSubScreen(title = stringResource(R.string.settings_search_area), navController = navController, onBack = onBack) {
        Text(
            stringResource(R.string.search_hub_intro),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp)
        )

        // What it finds.
        SettingsPreferenceGroup(title = stringResource(R.string.search_hub_results), icon = Icons.Filled.Search) {
            val auto = modes.count { it.value.search }
            val demand = modes.count { !it.value.search && it.value.rail }
            Link(
                stringResource(R.string.settings_search_found_title),
                stringResource(R.string.search_hub_kinds_summary, auto, demand, modes.size - auto - demand),
                "settings/search/behavior"
            )
            Link(
                stringResource(R.string.search_section_favorites),
                stringResource(
                    when (favoritesMode) {
                        SearchFavoritesMode.BOTH -> R.string.settings_search_favorites_mode_both
                        SearchFavoritesMode.MANUAL -> R.string.settings_search_favorites_mode_manual
                        SearchFavoritesMode.AUTO -> R.string.settings_search_favorites_mode_auto
                    }
                ),
                "settings/search/favorites"
            )
            Link(stringResource(R.string.settings_search_web_engines), engines.joinToString(", ") { it.name }.ifEmpty { none }, "settings/search/web")
            val aiNames = remember(aiApps) {
                aiApps.mapNotNull { pkg ->
                    runCatching { context.packageManager.getApplicationLabel(context.packageManager.getApplicationInfo(pkg, 0)).toString() }.getOrNull()
                }
            }
            Link(stringResource(R.string.settings_search_web_ai), aiNames.joinToString(", ").ifEmpty { none }, "settings/search/ai")
        }

        // Where it starts: each place is set up with its page, here a link to each.
        SettingsPreferenceGroup(
            title = stringResource(R.string.search_hub_entries),
            icon = Icons.Filled.TouchApp,
            subtitle = stringResource(R.string.search_hub_entries_summary)
        ) {
            @Composable
            fun Entry(entry: String, where: String, route: String) {
                val scope by viewModel.searchScope(entry).collectAsState()
                Link(searchEntryLabel(entry), where + " · " + searchScopeSummary(scope), route)
            }
            // The widget can sit on any page: it leads to the first that has it, else to the Dock of Home.
            val widgetPages = allPages.filter { standIns[it.id] == com.bisc.flauncher.data.model.DockStandIn.SEARCH }
            Entry(
                SearchScopes.HOME,
                if (widgetPages.isEmpty()) stringResource(R.string.search_widget_nowhere)
                else pluralStringResource(R.plurals.search_widget_pages, widgetPages.size, widgetPages.size),
                widgetPages.firstOrNull()?.let { "settings/pages/${it.id}/dock_search" }
                    ?: allPages.find { it.isHome }?.let { "settings/pages/${it.id}/home/layout/dock" }
                    ?: "settings/pages"
            )
            Entry(SearchScopes.GESTURES, stringResource(R.string.pages_open_with), "settings/search/page")
            Entry(SearchScopes.APP_GRID, stringResource(R.string.settings_app_grid_search_field), "settings/app_grid/search_field")
            Entry(SearchScopes.APP_LIST, stringResource(R.string.settings_app_list_search_button), "settings/app_overview/search_button")
            Entry(SearchScopes.CATEGORIES, stringResource(R.string.settings_categories_search_field), "settings/categories/search_field")
        }

        // How it is built and looks: its parts in the order of the preview's numbers.
        SettingsPreferenceGroup(
            title = stringResource(R.string.search_hub_look),
            icon = Icons.Filled.Brush,
            subtitle = stringResource(R.string.search_hub_look_summary)
        ) {
            val side = stringResource(if (atBottom) R.string.settings_app_grid_bar_bottom else R.string.settings_app_grid_bar_top)
            val symbols = modes.count { (kind, mode) -> mode.rail && (kind != SearchCategory.AI || aiApps.isNotEmpty()) }
            Link(stringResource(R.string.search_part_background), stringResource(R.string.stack_page_summary_search), "settings/search/page", 0)
            Link(stringResource(R.string.settings_app_grid_search_field), side + " · " + lookSummary(barLook.field), "settings/search/field", 1)
            Link(stringResource(R.string.search_panel_title), if (!barLook.panelShown) off else lookSummary(barLook.panel), "settings/search/panel", 2)
            Link(
                stringResource(R.string.settings_search_rail_label),
                if (!railShown) off
                else stringResource(if (railLeft) R.string.settings_search_rail_left else R.string.settings_search_rail_right) + " · " +
                    pluralStringResource(R.plurals.search_rail_symbols_count, symbols, symbols),
                "settings/search/rail", 3
            )
            Link(stringResource(R.string.settings_search_results_label), lookSummary(resultsLook), "settings/search/results", 4)
            Link(stringResource(R.string.settings_search_bubble_label), if (!railShown) off else lookSummary(bubbleLook), "settings/search/bubble", 5)
        }

        // The keyboard it comes with.
        SettingsPreferenceGroup(title = stringResource(R.string.search_hub_keyboard), icon = Icons.Filled.Keyboard) {
            DraftSwitchRow(stringResource(R.string.settings_search_keyboard_auto_open), autoOpen, viewModel::setSearchKeyboardAutoOpen, summary = stringResource(R.string.settings_search_keyboard_auto_open_summary))
            DraftSwitchRow(stringResource(R.string.settings_keyboard_no_learning), noLearning, viewModel::setSearchKeyboardNoLearning, summary = stringResource(R.string.settings_keyboard_no_learning_summary))
            Link(stringResource(R.string.settings_search_keyboard_label), if (capOn) stringResource(R.string.search_hub_keyboard_strip_summary) else off, "settings/search/keyboard")
        }
    }
}

/** From which starting points one kind is searched; changes apply at once. */
@Composable
internal fun SearchedFromGroup(kind: SearchCategory, viewModel: SettingsViewModel) {
    val modes by viewModel.searchCategoryModes.collectAsState()
    val order by viewModel.searchCategoryOrder.collectAsState()
    // Everything the search has switched on, for an entry that searches in all of it.
    val all = order.filter { modes[it]?.off != true }.toSet()
    SettingsPreferenceGroup(title = stringResource(R.string.search_hub_entries), icon = Icons.Filled.TouchApp, subtitle = stringResource(R.string.search_kind_searched_from)) {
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

/** From how many starting points one kind is searched, for its line in the list. */
@Composable
internal fun searchedFromCount(kind: SearchCategory, viewModel: SettingsViewModel): Int =
    SearchScopes.ALL_ENTRIES.count { entry ->
        val scope by viewModel.searchScope(entry).collectAsState()
        scope == null || kind in scope!!
    }
