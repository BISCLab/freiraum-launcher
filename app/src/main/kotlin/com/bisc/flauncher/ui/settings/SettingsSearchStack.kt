package com.bisc.flauncher.ui.settings

import androidx.compose.material.icons.filled.FormatColorText
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.bisc.flauncher.R
import com.bisc.flauncher.data.model.BackgroundConfig
import com.bisc.flauncher.data.model.ElementAppearance
import com.bisc.flauncher.data.model.ElementFillMode
import com.bisc.flauncher.data.model.LauncherPageKind
import com.bisc.flauncher.data.model.SearchCategory
import com.bisc.flauncher.data.model.CategoryMode
import androidx.compose.foundation.layout.size
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.automirrored.filled.ViewSidebar
import com.bisc.flauncher.ui.home.search.defaultColor
import com.bisc.flauncher.ui.home.search.settingsLabelRes
import com.bisc.flauncher.ui.home.search.shownIcon
import com.bisc.flauncher.data.model.SearchBars
import com.bisc.flauncher.data.settings.SettingsRepository
import com.bisc.flauncher.ui.home.HomeViewModel
import com.bisc.flauncher.ui.home.LocalAppIconLoader
import com.bisc.flauncher.ui.home.LocalSurfaceIsDark
import com.bisc.flauncher.ui.home.search.automaticRailAppearance
import com.bisc.flauncher.ui.home.search.rememberSurfaceIsDark
import com.bisc.flauncher.ui.stackElement

/**
 * Layout and look of the search function as a card stack: the search built from its real parts with
 * a number on each, the list of parts, and the options of the chosen one. Everything is a draft until
 * Save, the rail's symbols too. The keyboard is the system's own; the replica draws one in plain shapes.
 */
@Composable
fun SettingsSearchFullScreen(
    navController: NavController,
    onBack: () -> Unit,
    startElement: String? = null,
    viewModel: SettingsViewModel = hiltViewModel(),
    home: HomeViewModel = hiltViewModel()
) {
    val draft: StackDraft = viewModel()

    // ---- ⓪ The background: its own, unlike the pages' not tied to a page id ----
    val global by viewModel.globalBackground.collectAsState()
    val page = PageDraft(
        imageKey = SettingsRepository.SEARCH_BACKGROUND_KEY,
        background = draft.field<BackgroundConfig?>("background", viewModel.searchBackgroundOverride.collectAsState().value) {
            if (it == null) viewModel.clearSearchBackgroundConfig() else viewModel.setSearchBackgroundConfig(it)
        },
        shade = draft.field<Float?>("shade", viewModel.searchGlobalShade.collectAsState().value) { it?.let(viewModel::setSearchGlobalShade) },
        hideStatus = draft.field("status", viewModel.searchHideStatusBar.collectAsState().value, viewModel::setSearchHideStatusBar),
        global = global
    )
    val pageLook by viewModel.searchAppearance.collectAsState()
    // What it looks in when a gesture or a link opens it.
    val gestureScope = searchScopeDraft(draft, viewModel, com.bisc.flauncher.data.model.SearchScopes.GESTURES)
    val textColor = draft.field("text_color", pageLook.contentColor) { viewModel.setSearchAppearance(pageLook.copy(contentColor = it)) }

    // ---- The parts ----
    val atBottom = draft.field("at_bottom", viewModel.searchBarAtBottom.collectAsState().value, viewModel::setSearchBarAtBottom)
    val railShown = draft.field("rail", viewModel.searchBarShowCategories.collectAsState().value, viewModel::setSearchBarShowCategories)
    val railLeft = draft.field("rail_left", viewModel.searchCategoryRailLeft.collectAsState().value, viewModel::setSearchCategoryRailLeft)
    val capOn = draft.field("cap", viewModel.searchKeyboardCapEnabled.collectAsState().value, viewModel::setSearchKeyboardCapEnabled)
    val capColor = draft.field("cap_color", viewModel.searchKeyboardCapColor.collectAsState().value, viewModel::setSearchKeyboardCapColor)
    val capCorner = draft.field("cap_corner", viewModel.searchKeyboardCapCornerRadiusPercent.collectAsState().value, viewModel::setSearchKeyboardCapCornerRadiusPercent)
    val capArrow = draft.field("cap_arrow", viewModel.searchKeyboardCapArrow.collectAsState().value, viewModel::setSearchKeyboardCapArrow)
    val scopeInCap = draft.field("scope_in_cap", viewModel.searchScopeInCap.collectAsState().value, viewModel::setSearchScopeInCap)
    val edgeToEdge = draft.field("edge", viewModel.searchResultsEdgeToEdge.collectAsState().value, viewModel::setSearchResultsEdgeToEdge)
    val sections = draft.field("sections", viewModel.searchResultsSections.collectAsState().value, viewModel::setSearchResultsSections)
    val appsAsList = draft.field("apps_list", home.searchAppsAsList.collectAsState().value, home::setSearchAppsAsList)
    val appRows = draft.field("app_rows", home.searchAppRowLook.collectAsState().value) { home.setAppRowLook(com.bisc.flauncher.data.model.AppRowPlaces.SEARCH, it) }
    val folderIcons = draft.field("folder_icons", viewModel.folderIconsInSearch.collectAsState().value) { viewModel.setFolderIconsInSearch(it) }
    // Which kinds have a symbol in the rail; the kinds themselves are set under Result types.
    val kindModes = draft.field("modes", viewModel.searchCategoryModes.collectAsState().value) { viewModel.setSearchCategoryModes(it) }
    val kindOrder by viewModel.searchCategoryOrder.collectAsState()
    val kindColors by viewModel.categoryColors.collectAsState()

    val barLook = draft.field("bar", viewModel.searchBarLook(SearchBars.TEXT).collectAsState().value) { viewModel.setSearchBarLook(SearchBars.TEXT, it) }
    val railLook = draft.field<ElementAppearance?>("rail_look", viewModel.searchRailAppearance.collectAsState().value) {
        if (it == null) viewModel.resetSearchRailAppearance() else viewModel.setSearchRailAppearance(it)
    }
    val resultsLook = draft.field<ElementAppearance?>("results_look", viewModel.searchResultsAppearance.collectAsState().value) {
        if (it == null) viewModel.resetSearchResultsAppearance() else viewModel.setSearchResultsAppearance(it)
    }
    val bubbleLook = draft.field<ElementAppearance?>("bubble_look", viewModel.searchRailBubbleAppearance.collectAsState().value) {
        if (it == null) viewModel.resetSearchRailBubbleAppearance() else viewModel.setSearchRailBubbleAppearance(it)
    }
    // Unset corners: the rail the general roundness, the cards start round.
    val defaultCorner by viewModel.defaultCornerRadiusPercent.collectAsState()
    val railCorner = draft.field("rail_corner", viewModel.searchRailCornerRadiusPercent.collectAsState().value ?: defaultCorner, viewModel::setSearchRailCornerRadiusPercent)
    val resultsCorner = draft.field("results_corner", viewModel.searchResultsCornerRadiusPercent.collectAsState().value ?: 100, viewModel::setSearchResultsCornerRadiusPercent)

    // ---- What follows from it ----
    val dark = rememberSurfaceIsDark(ElementAppearance(fillMode = ElementFillMode.NONE), draft.shownBackground(page.shown))
    val defaultBox = com.bisc.flauncher.ui.theme.defaultBoxAppearanceFor(MaterialTheme.colorScheme.background.luminance() < 0.5f)
    val rail = com.bisc.flauncher.ui.home.dock.followBase(railLook.value, automaticRailAppearance(dark))
    val results = com.bisc.flauncher.ui.home.dock.followBase(resultsLook.value, defaultBox)
    val bubble = bubbleLook.value ?: com.bisc.flauncher.ui.home.dock.followBase(resultsLook.value, defaultBox)

    val off = stringResource(R.string.stack_summary_off)
    // A part without a look of its own follows the base look.
    // A part on its default shows no note of where its look comes from.
    val automatic: String? = null
    val own = stringResource(R.string.settings_look_custom)
    fun lookSummary(look: ElementAppearance?) = if (look != null) own else automatic

    @Composable
    fun LinkRow(title: String, summary: String?, route: String) {
        SettingsPreference(
            icon = null,
            title = title,
            summary = summary,
            onClick = { navController.navigate(route) },
            trailing = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null) }
        )
    }

    val elements = listOf(
        StackElement(
            id = "page", number = 0,
            title = stringResource(R.string.search_part_background),
            summary = stringResource(R.string.stack_page_summary_search),
            draftKeys = page.keys + "text_color" + "search_scope"
        ) {
            PageStackOptions(page, LauncherPageKind.SEARCH, navController, home, afterBackground = {
                SettingsPreferenceGroup(title = stringResource(R.string.settings_element_text_color_label), icon = Icons.Filled.FormatColorText) {
                    ColorPickerRow(
                        withAlpha = true,
                        title = stringResource(R.string.settings_element_text_color_label),
                        summary = if (textColor.value == null) automatic else null,
                        color = textColor.value ?: MaterialTheme.colorScheme.onSurface.toArgb(),
                        onColorChange = { textColor.value = it },
                        onReset = if (textColor.value != null) ({ textColor.value = null }) else null
                    )
                }
            }, gestures = {
                SearchScopeSection(com.bisc.flauncher.data.model.SearchScopes.GESTURES, gestureScope.value, { gestureScope.value = it }, viewModel, title = stringResource(R.string.search_scope_gestures_title))
            })
        },
        StackElement(
            id = "search_field", number = 1,
            title = stringResource(R.string.settings_app_grid_search_field),
            summary = lookSummary(barLook.value.field),
            draftKeys = listOf("at_bottom", "bar"),
            anchor = Offset(0.08f, 0f),
            ownLook = barLook.value.field != null,
            onResetLook = { barLook.value = barLook.value.copy(field = null) },
        ) {
            SettingsPreferenceGroup {
                SettingsChoiceRow(
                    title = stringResource(R.string.settings_search_bar_position_label),
                    options = listOf(false to stringResource(R.string.settings_app_grid_bar_top), true to stringResource(R.string.settings_app_grid_bar_bottom)),
                    selected = atBottom.value,
                    onSelect = { atBottom.value = it },
                    info = stringResource(R.string.settings_search_field_position_info)
                )
            }
            SearchFieldLookOptions(barLook.value) { barLook.value = it }
        },
        StackElement(
            id = "search_panel", number = 2,
            title = stringResource(R.string.search_panel_title),
            summary = if (!barLook.value.panelShown) off else lookSummary(barLook.value.panel),
            shown = barLook.value.panelShown,
            draftKeys = listOf("bar"),
            anchor = Offset(0.5f, 0f),
            ownLook = barLook.value.panel != null,
            onResetLook = { barLook.value = barLook.value.copy(panel = null) },
        ) {
            SearchPanelOptions(barLook.value) { barLook.value = it }
        },
        StackElement(
            id = "rail", number = 3,
            title = stringResource(R.string.settings_search_rail_label),
            summary = if (!railShown.value) off else lookSummary(railLook.value),
            shown = railShown.value,
            draftKeys = listOf("rail", "rail_left", "modes", "rail_look", "rail_corner"),
            anchor = Offset(0.5f, 0.5f),
            ownLook = railLook.value != null,
            onResetLook = { railLook.value = null },
        ) {
            StackShowSwitch(stringResource(R.string.settings_search_rail_label), railShown.value, { railShown.value = it }, info = stringResource(R.string.settings_search_rail_info))
            StackShown(railShown.value) {
                SettingsPreferenceGroup(
                    title = stringResource(R.string.search_rail_symbols),
                    icon = Icons.AutoMirrored.Filled.ViewSidebar,
                    subtitle = stringResource(R.string.search_rail_symbols_hint)
                ) {
                    kindOrder.forEach { kind ->
                        val mode = kindModes.value[kind] ?: CategoryMode(search = true, rail = true)
                        if (mode.off) return@forEach
                        // On demand is only reachable through its symbol, so it stays.
                        val demand = !mode.search
                        val color = kindColors[kind]?.let { androidx.compose.ui.graphics.Color(it) } ?: kind.defaultColor
                        DraftSwitchRow(
                            stringResource(kind.settingsLabelRes),
                            mode.rail,
                            { on -> kindModes.value = kindModes.value + (kind to mode.copy(rail = on)) },
                            enabled = !demand,
                            summary = if (demand) stringResource(R.string.search_rail_symbol_demand) else null,
                            leading = { Icon(kind.shownIcon(), contentDescription = null, tint = color, modifier = Modifier.size(24.dp)) }
                        )
                    }
                    LinkRow(stringResource(R.string.settings_search_found_title), stringResource(R.string.settings_search_found_summary), "settings/search/behavior")
                }
                SettingsPreferenceGroup {
                    SettingsChoiceRow(
                        title = stringResource(R.string.settings_search_rail_side),
                        options = listOf(true to stringResource(R.string.settings_search_rail_left), false to stringResource(R.string.settings_search_rail_right)),
                        selected = railLeft.value,
                        onSelect = { railLeft.value = it }
                    )
                }
                ElementAppearanceSection(rail, { railLook.value = it }, corner = railCorner.value, effectTarget = "rail", onCornerChange = { railCorner.value = it })
            }
        },
        StackElement(
            id = "results", number = 4,
            title = stringResource(R.string.settings_search_results_label),
            summary = lookSummary(resultsLook.value),
            draftKeys = listOf("sections", "apps_list", "app_rows", "edge", "folder_icons", "results_look", "results_corner"),
            anchor = Offset(0.92f, 0f),
            ownLook = resultsLook.value != null,
            onResetLook = { resultsLook.value = null },
        ) {
            SettingsPreferenceGroup {
                LinkRow(stringResource(R.string.settings_search_found_title), stringResource(R.string.settings_search_found_summary), "settings/search/behavior")
                DraftSwitchRow(stringResource(R.string.settings_search_folder_icons), folderIcons.value, { folderIcons.value = it }, summary = stringResource(R.string.settings_search_folder_icons_summary))
            }
            SettingsPreferenceGroup {
                SettingsChoiceRow(
                    title = stringResource(R.string.search_results_style),
                    options = listOf(false to stringResource(R.string.search_results_style_cards), true to stringResource(R.string.search_results_style_sections)),
                    selected = sections.value,
                    onSelect = { sections.value = it },
                    info = stringResource(R.string.search_results_style_info)
                )
                DraftSwitchRow(stringResource(R.string.settings_widgets_edge_to_edge_label), edgeToEdge.value, { edgeToEdge.value = it }, info = stringResource(R.string.settings_edge_to_edge_summary))
            }
            SettingsPreferenceGroup {
                SettingsChoiceRow(
                    title = stringResource(R.string.search_apps_layout),
                    options = listOf(false to stringResource(R.string.search_apps_tiles), true to stringResource(R.string.settings_categories_side_list)),
                    selected = appsAsList.value,
                    onSelect = { appsAsList.value = it }
                )
                AppRowSubRows(appsAsList.value, appRows.value) { appRows.value = it }
            }
            ElementAppearanceSection(results, { resultsLook.value = it }, corner = resultsCorner.value, effectTarget = "cards", onCornerChange = { resultsCorner.value = it })
        },
        StackElement(
            id = "bubble", number = 5,
            title = stringResource(R.string.settings_search_bubble_label),
            summary = if (!railShown.value) off else lookSummary(bubbleLook.value),
            shown = railShown.value,
            draftKeys = listOf("bubble_look"),
            ownLook = bubbleLook.value != null,
            onResetLook = { bubbleLook.value = null },
        ) {
            Text(
                stringResource(if (railShown.value) R.string.stack_bubble_note else R.string.stack_bubble_off),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            StackDimmed(!railShown.value) {
                ElementAppearanceSection(bubble, { bubbleLook.value = it }, effectTarget = "buttons")
            }
        },
        StackElement(
            id = "keyboard", number = 6,
            title = stringResource(R.string.settings_search_keyboard_label),
            summary = stringResource(R.string.stack_summary_only_keyboard),
            state = KEYBOARD,
            draftKeys = listOf("cap", "cap_color", "cap_corner", "cap_arrow", "scope_in_cap"),
            anchor = Offset(0.92f, 0f)
        ) {
            SettingsPreferenceGroup(title = stringResource(R.string.settings_search_keyboard_cap_label), icon = Icons.Filled.Keyboard) {
                DraftSwitchRow(stringResource(R.string.settings_search_keyboard_cap_label), capOn.value, { capOn.value = it }, info = stringResource(R.string.settings_search_keyboard_cap_info))
            }
            StackDimmed(!capOn.value) {
                SettingsPreferenceGroup {
                    KeyboardCoverColorRow(color = capColor.value, cornerRadiusPercent = capCorner.value, arrow = capArrow.value, onColorChange = { capColor.value = it })
                    DraftSwitchRow(stringResource(R.string.settings_search_keyboard_cap_arrow), capArrow.value, { capArrow.value = it }, info = stringResource(R.string.settings_search_keyboard_cap_arrow_info))
                    DraftSwitchRow(stringResource(R.string.settings_search_scope_in_cap), scopeInCap.value, { scopeInCap.value = it }, info = stringResource(R.string.settings_search_scope_in_cap_info))
                }
                CornersSection(capCorner.value, { capCorner.value = it })
            }
        }
    )

    // What the replica shows: the favorites, or a few apps when there are none yet.
    val favorites by home.searchFavoriteApps.collectAsState()
    val favoriteIds by home.searchFavoriteIds.collectAsState()
    val apps by home.browsableApps.collectAsState()
    val shownApps = remember(favorites, apps) { favorites.ifEmpty { apps.take(8) } }
    val order by home.searchCategoryOrder.collectAsState()
    val colors by home.categoryColors.collectAsState()
    val engines by home.searchEngines.collectAsState()
    val aiApps by home.searchAiApps.collectAsState()
    val webChoices = com.bisc.flauncher.ui.home.search.rememberEngineChoices(engines)
    val aiChoices = com.bisc.flauncher.ui.home.search.rememberAiChoices(aiApps, home::loadIcon)

    CompositionLocalProvider(LocalSurfaceIsDark provides dark) {
        SettingsCardStackScreen(
            title = stringResource(R.string.search_hub_look),
            navController = navController,
            onBack = onBack,
            draft = draft,
            elements = elements,
            states = listOf("normal" to stringResource(R.string.stack_state_normal), KEYBOARD to stringResource(R.string.stack_state_keyboard)),
            startElement = startElement
        ) { state, _ ->
            val typing = state == KEYBOARD
            val ink = com.bisc.flauncher.ui.home.dock.resolveElementColors(pageLook.copy(contentColor = textColor.value, fillMode = ElementFillMode.NONE), dark).contentColor
            val statusTop = replicaStatusHeight()
            CompositionLocalProvider(LocalAppIconLoader provides home.iconLoader) {
                Box(Modifier.fillMaxSize()) {
                    Column(Modifier.fillMaxSize()) {
                        Box(Modifier.weight(1f).fillMaxWidth()) {
                            com.bisc.flauncher.ui.home.search.SearchOverlay(
                                query = "",
                                appResults = emptyList(),
                                calculatorResult = null,
                                converterResult = null,
                                contactResults = emptyList(),
                                websiteResults = emptyList(),
                                shortcutResults = emptyList(),
                                contactsPermissionGranted = true,
                                appearance = pageLook.copy(contentColor = textColor.value),
                                cornerRadiusPercent = defaultCorner,
                                background = draft.shownBackground(page.shown),
                                resultsAppearance = resultsLook.value,
                                resultsCornerRadiusPercent = resultsCorner.value,
                                resultsEdgeToEdge = edgeToEdge.value,
                                resultsSections = sections.value,
                                appsAsList = appsAsList.value,
                                appRowLook = appRows.value,
                                barAtBottom = atBottom.value,
                                // Always drawn; switched off it comes out faint.
                                showCategoryRail = true,
                                railHidden = kindModes.value.filterValues { !it.rail }.keys,
                                barLook = barLook.value,
                                statusBarHidden = page.hideStatus.value,
                                categoryOrder = order,
                                activeCategories = kindModes.value.filterValues { it.search }.keys + SearchCategory.FAVORITES,
                                categoryFilter = null,
                                categoryColors = colors,
                                webChoices = webChoices,
                                aiChoices = aiChoices,
                                keyboardAutoOpen = false,
                                railBubbleAppearance = bubbleLook.value,
                                loadIcon = home::loadIcon,
                                onQueryChange = {},
                                onAppClick = {},
                                onContactClick = {},
                                onSettingsShortcutClick = {},
                                onLauncherSettingsClick = {},
                                onWebsiteClick = {},
                                onShortcutClick = {},
                                onRefreshContactsPermission = {},
                                onWebCommand = {},
                                onMapsCommand = {},
                                onAiCommand = {},
                                favoriteApps = shownApps,
                                favoriteIds = favoriteIds,
                                railLeft = railLeft.value,
                                railAppearance = railLook.value,
                                railCornerRadiusPercent = railCorner.value
                            )
                        }
                        if (typing) {
                            Column(Modifier.fillMaxWidth().stackElement("keyboard")) {
                                if (capOn.value) com.bisc.flauncher.ui.home.search.KeyboardCapStrip(
                                    capColor.value, capCorner.value, capArrow.value,
                                    // What it looks like with a narrowed search.
                                    note = if (scopeInCap.value) ({ com.bisc.flauncher.ui.home.search.ScopeNote(stringResource(R.string.search_scope_sample), {}, inCap = capColor.value) }) else null
                                )
                                KeyboardSketch()
                            }
                        }
                    }
                    if (!page.hideStatus.value) StatusBarSketch(statusTop, ink)
                }
            }
        }
    }
}

private const val KEYBOARD = "keyboard"
