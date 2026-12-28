package com.bisc.freiraum.ui.settings

import androidx.compose.material.icons.filled.VerticalAlignBottom
import androidx.compose.material.icons.filled.GridView
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.bisc.freiraum.R
import com.bisc.freiraum.data.model.ElementAppearance
import com.bisc.freiraum.data.model.ElementFillMode
import com.bisc.freiraum.data.model.LauncherPageKind
import com.bisc.freiraum.ui.home.CategoriesPagePreview
import com.bisc.freiraum.ui.home.HomeViewModel
import com.bisc.freiraum.ui.home.LocalAppIconLoader
import com.bisc.freiraum.ui.home.LocalSurfaceIsDark
import com.bisc.freiraum.ui.home.dock.BackgroundFill
import com.bisc.freiraum.ui.home.dock.resolveElementColors
import com.bisc.freiraum.ui.home.dock.readsDark
import com.bisc.freiraum.ui.home.search.rememberSurfaceIsDark

/**
 * The Categories page's settings as a card stack: the page built from its real parts with a number
 * on each, the list of parts, and the options of the chosen one. Everything is a draft until Save.
 */
@Composable
fun SettingsCategoriesPageScreen(
    navController: NavController,
    onBack: () -> Unit,
    startElement: String? = null,
    home: HomeViewModel = hiltViewModel(),
    settings: SettingsViewModel = hiltViewModel()
) {
    val draft: StackDraft = viewModel()
    val pageId by home.categoriesPageId.collectAsState()
    val page = rememberPageDraft(draft, home, pageId ?: -1L)

    val bar = draft.field("bar", home.categoriesBar.collectAsState().value, home::setCategoriesBar)
    val sideList = draft.field("side_list", home.categoriesSideList.collectAsState().value, home::setCategoriesSideList)
    val rowLook = draft.field("app_rows", home.categoriesRowLook.collectAsState().value) { home.setAppRowLook(com.bisc.freiraum.data.model.AppRowPlaces.CATEGORIES, it) }
    val showSearch = draft.field("search", home.categoriesShowSearch.collectAsState().value, home::setCategoriesShowSearch)
    val scope = searchScopeDraft(draft, settings, com.bisc.freiraum.data.model.SearchScopes.CATEGORIES)
    val symbols = draft.field("symbols", settings.categorySymbolsPage.collectAsState().value) { settings.setCategorySymbols("page", it) }

    // The parts' own looks, saved together in one go; null = automatic (the element boxes').
    val stored by home.categoriesPartsLook.collectAsState()
    val fieldLook = draft.field<ElementAppearance?>("field_look", stored.field) {}
    val fieldCorner = draft.field<Int?>("field_corner", stored.fieldCorner) {}
    val chipLook = draft.field<ElementAppearance?>("chip_look", stored.chip) {}
    val chipCorner = draft.field<Int?>("chip_corner", stored.chipCorner) {}
    val cardLook = draft.field<ElementAppearance?>("card_look", stored.card) {}
    val cardCorner = draft.field<Int?>("card_corner", stored.cardCorner) {}
    val labels = draft.field("labels", stored.labels) {}
    val barLabels = draft.field("bar_labels", stored.barLabels) {}
    val barBack = draft.field("bar_back", stored.barBackground) {}
    val pageLook = com.bisc.freiraum.data.model.CategoriesPageLook(
        fieldLook.value, fieldCorner.value, chipLook.value, chipCorner.value, cardLook.value, cardCorner.value, labels.value, barLabels.value, barBack.value
    )
    draft.saveTogether("page_look") { home.setCategoriesPageLook(pageLook) }
    val (boxLook, boxCorner) = home.categoryBoxLook.collectAsState().value

    val dark = rememberSurfaceIsDark(ElementAppearance(fillMode = ElementFillMode.NONE), draft.shownBackground(page.shown))
    val off = stringResource(R.string.stack_summary_off)
    // A part without a look of its own follows the base look.
    // A part on its default shows no note of where its look comes from.
    val automatic: String? = null
    val own = stringResource(R.string.settings_look_custom)

    val barName = stringResource(when (bar.value) {
        "TOP" -> R.string.settings_categories_bar_top
        "LEFT" -> R.string.settings_categories_bar_left
        "RIGHT" -> R.string.settings_categories_bar_right
        else -> R.string.settings_categories_bar_bottom
    })

    @Composable
    fun ManageLink() {
        SettingsPreferenceGroup {
            SettingsPreference(
                icon = null,
                title = stringResource(R.string.settings_categories_manage),
                summary = stringResource(R.string.settings_categories_manage_summary),
                onClick = { navController.navigate("settings/elements/categories") },
                trailing = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null) }
            )
        }
    }

    val elements = listOf(
        StackElement(
            id = "page", number = 0,
            title = stringResource(R.string.settings_search_page_label),
            summary = stringResource(R.string.stack_page_summary_plain),
            draftKeys = page.keys
        ) {
            PageStackOptions(page, LauncherPageKind.CATEGORIES, navController, home)
        },
        StackElement(
            id = "header", number = 1,
            title = stringResource(R.string.stack_el_category_header),
            summary = stringResource(R.string.stack_el_category_header_summary),
            draftKeys = listOf("symbols"),
            anchor = Offset(0.1f, 0.5f)
        ) {
            SettingsPreferenceGroup {
                DraftSwitchRow(stringResource(R.string.settings_categories_symbols), symbols.value, { symbols.value = it }, summary = stringResource(R.string.settings_category_symbols_header_summary))
            }
            ManageLink()
        },
        StackElement(
            id = "search_field", number = 2,
            title = stringResource(R.string.settings_categories_search_field),
            summary = if (showSearch.value) searchScopeSummary(scope.value) else off,
            shown = showSearch.value,
            draftKeys = listOf("search", "search_scope"),
            anchor = Offset(0.5f, 0.5f)
        ) {
            StackShowSwitch(stringResource(R.string.settings_categories_search_field), showSearch.value, { showSearch.value = it }, info = stringResource(R.string.settings_categories_search_field_summary))
            StackShown(showSearch.value) {
                SearchScopeSection(com.bisc.freiraum.data.model.SearchScopes.CATEGORIES, scope.value, { scope.value = it }, settings)
            }
        },
        StackElement(
            id = "cards", number = 3,
            title = stringResource(R.string.stack_el_category_content),
            summary = if (cardLook.value != null || cardCorner.value != null) own else automatic,
            draftKeys = listOf("card_look", "card_corner", "labels", "side_list", "app_rows"),
            anchor = Offset(0.5f, 0.2f),
            ownLook = cardLook.value != null || cardCorner.value != null,
            onResetLook = { cardLook.value = null; cardCorner.value = null },
        ) {
            // A list has the names in its rows anyway.
            if (!com.bisc.freiraum.data.model.categoriesAsList(bar.value, sideList.value)) SettingsPreferenceGroup {
                DraftSwitchRow(stringResource(R.string.categories_labels), labels.value, { labels.value = it })
            }
            val toPart = LocalStackChoose.current
            SettingsPreferenceGroup(title = stringResource(R.string.settings_categories_side_layout), icon = Icons.Filled.GridView, info = stringResource(R.string.settings_categories_side_layout_info)) {
                // The list goes with a bar at the side only; otherwise the way to the bar's place.
                if (!com.bisc.freiraum.data.model.categoriesBarAtSide(bar.value)) SettingsPreference(
                    icon = null,
                    title = stringResource(R.string.settings_categories_side_grid),
                    summary = stringResource(R.string.settings_categories_list_needs_side),
                    onClick = { toPart("chips") },
                    trailing = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null) }
                ) else SettingsChoiceRow(
                    title = stringResource(R.string.folder_layout),
                    options = listOf(false to stringResource(R.string.settings_categories_side_grid), true to stringResource(R.string.settings_categories_side_list)),
                    selected = sideList.value,
                    onSelect = { sideList.value = it }
                )
                AppRowSubRows(com.bisc.freiraum.data.model.categoriesAsList(bar.value, sideList.value), rowLook.value) { rowLook.value = it }
            }
            PartIntro(stringResource(R.string.categories_cards_look_intro))
            ElementAppearanceSection(com.bisc.freiraum.ui.home.dock.followBase(cardLook.value, boxLook), { cardLook.value = it }, corner = cardCorner.value ?: boxCorner, onCornerChange = { cardCorner.value = it }, effectTarget = "widgets")
        },
        StackElement(
            id = "chips", number = 4,
            title = stringResource(R.string.stack_el_category_bar),
            summary = barName,
            draftKeys = listOf("bar", "bar_labels", "field_look", "field_corner"),
            anchor = Offset(0.5f, 0.5f),
            ownLook = fieldLook.value != null || fieldCorner.value != null,
            onResetLook = { fieldLook.value = null; fieldCorner.value = null },
        ) {
            SettingsPreferenceGroup(title = stringResource(R.string.settings_categories_bar_place), icon = Icons.Filled.VerticalAlignBottom, info = stringResource(R.string.settings_categories_bar_info)) {
                RadioPreference(stringResource(R.string.settings_categories_bar_bottom), "BOTTOM", bar.value, onSelect = { bar.value = it }, summary = stringResource(R.string.settings_categories_bar_bottom_summary))
                RadioPreference(stringResource(R.string.settings_categories_bar_top), "TOP", bar.value, onSelect = { bar.value = it }, summary = stringResource(R.string.settings_categories_bar_top_summary))
                RadioPreference(stringResource(R.string.settings_categories_bar_left), "LEFT", bar.value, onSelect = { bar.value = it }, summary = stringResource(R.string.settings_categories_bar_side_summary))
                RadioPreference(stringResource(R.string.settings_categories_bar_right), "RIGHT", bar.value, onSelect = { bar.value = it }, summary = stringResource(R.string.settings_categories_bar_side_summary))
            }
            SettingsPreferenceGroup {
                DraftSwitchRow(stringResource(R.string.categories_bar_labels), barLabels.value, { barLabels.value = it })
            }
            PartIntro(stringResource(R.string.categories_bar_look_intro))
            // Automatic: like a search field lying on the background under it.
            val under = if (barBack.value) com.bisc.freiraum.ui.home.dock.followBase(chipLook.value, boxLook).readsDark(dark) else dark
            ElementAppearanceSection(
                com.bisc.freiraum.ui.home.dock.followBase(fieldLook.value, com.bisc.freiraum.ui.home.search.automaticFieldInBar(under)),
                { fieldLook.value = it },
                corner = fieldCorner.value ?: 100,
                onCornerChange = { fieldCorner.value = it },
                effectTarget = "search"
            )
            SettingsPreferenceGroup {
                SettingsPreference(
                    icon = null,
                    title = stringResource(R.string.stack_chips_look_link),
                    summary = stringResource(R.string.stack_bar_look_note),
                    onClick = { navController.navigate("settings/elements/categories") },
                    trailing = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null) }
                )
            }
        },
        StackElement(
            id = "bar_back", number = 5,
            title = stringResource(R.string.stack_el_category_bar_back),
            summary = if (!barBack.value) off else if (chipLook.value != null || chipCorner.value != null) own else automatic,
            shown = barBack.value,
            draftKeys = listOf("bar_back", "chip_look", "chip_corner"),
            anchor = Offset(0.9f, 0.5f),
            ownLook = chipLook.value != null || chipCorner.value != null,
            onResetLook = { chipLook.value = null; chipCorner.value = null },
        ) {
            StackShowSwitch(stringResource(R.string.stack_el_category_bar_back), barBack.value, { barBack.value = it }, info = stringResource(R.string.categories_bar_back_info))
            StackShown(barBack.value) {
                ElementAppearanceSection(com.bisc.freiraum.ui.home.dock.followBase(chipLook.value, boxLook), { chipLook.value = it }, corner = chipCorner.value ?: boxCorner, onCornerChange = { chipCorner.value = it }, effectTarget = "rail")
            }
        }
    )

    val iconScale by home.iconSizeScale.collectAsState()
    CompositionLocalProvider(LocalSurfaceIsDark provides dark) {
        SettingsCardStackScreen(
            title = stringResource(R.string.settings_categories_page),
            navController = navController,
            onBack = onBack,
            draft = draft,
            elements = elements,
            startElement = startElement
        ) { _, _ ->
            val ink = resolveElementColors(ElementAppearance(fillMode = ElementFillMode.NONE), dark).contentColor
            val statusTop = replicaStatusHeight()
            CompositionLocalProvider(LocalAppIconLoader provides home.iconLoader, LocalContentColor provides ink) {
                Box(Modifier.fillMaxSize()) {
                    BackgroundFill(draft.shownBackground(page.shown), Modifier.fillMaxSize())
                    com.bisc.freiraum.ui.home.HomeCategoriesPage(
                        viewModel = home,
                        hideStatusBar = page.hideStatus.value,
                        surfaceDark = dark,
                        iconSizeScale = iconScale,
                        onNavigate = {},
                        // The search button is always drawn; switched off it comes out faint.
                        preview = CategoriesPagePreview(
                            bar = bar.value,
                            sideList = sideList.value,
                            rowLook = rowLook.value,
                            showSearch = true,
                            symbols = symbols.value,
                            top = replicaTopInset(page.hideStatus.value),
                            look = pageLook
                        )
                    )
                    if (!page.hideStatus.value) StatusBarSketch(statusTop, ink)
                }
            }
        }
    }
}
