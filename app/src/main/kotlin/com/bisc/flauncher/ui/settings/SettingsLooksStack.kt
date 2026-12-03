package com.bisc.flauncher.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Icon
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.NavController
import com.bisc.flauncher.R
import com.bisc.flauncher.data.model.appearance
import com.bisc.flauncher.data.model.effectiveAppearance
import com.bisc.flauncher.data.model.ColorFill
import com.bisc.flauncher.data.model.ElementAppearance
import com.bisc.flauncher.ui.home.dock.resolveElementColors
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class PartLooksViewModel @Inject constructor(private val store: PartLookStore) : ViewModel() {
    private val _looks = MutableStateFlow<Map<ShapePart, ElementAppearance>>(emptyMap())
    val looks: StateFlow<Map<ShapePart, ElementAppearance>> = _looks.asStateFlow()
    private val _corners = MutableStateFlow<Map<ShapePart, Int>>(emptyMap())
    val corners: StateFlow<Map<ShapePart, Int>> = _corners.asStateFlow()
    private val _arrows = MutableStateFlow<Pair<com.bisc.flauncher.data.model.WidgetArrowStyle, Int>?>(null)
    /** The widget arrows' symbol and opacity. */
    val arrows: StateFlow<Pair<com.bisc.flauncher.data.model.WidgetArrowStyle, Int>?> = _arrows.asStateFlow()
    private val _allParts = MutableStateFlow<ElementAppearance?>(null)
    /** What "All parts" shows: the base look with its border and text color. */
    val allParts: StateFlow<ElementAppearance?> = _allParts.asStateFlow()

    init { reload() }

    /** Reads everything again, e.g. after a part was changed on its own page. */
    fun reload() {
        viewModelScope.launch {
            val looks = store.readLooks()
            _looks.value = looks
            _corners.value = store.readCorners()
            _arrows.value = store.readArrows()
            val (border, content) = store.readBase()
            _allParts.value = (store.readBaseLook() ?: looks.getValue(ShapePart.DOCK)).copy(borderColor = border, contentColor = content)
        }
    }

    /** One part from its own page: its look and corners, and for the widget arrows their symbol. */
    fun savePart(part: ShapePart, look: ElementAppearance, corner: Int, arrows: Pair<com.bisc.flauncher.data.model.WidgetArrowStyle, Int>?) {
        _looks.value = _looks.value + (part to look)
        _corners.value = _corners.value + (part to corner)
        if (arrows != null) _arrows.value = arrows
        store.save(mapOf(part to look), mapOf(part to corner), arrows = arrows)
    }

    /** "All parts": the edits on every part, and one corner for all. */
    fun saveAll(edits: List<LookEdit>, corner: Int?) {
        _allParts.value = _allParts.value?.let { now -> edits.fold(now) { look, e -> e.applyTo(look) } }
        _looks.value = _looks.value.mapValues { (_, look) -> edits.fold(look) { l, e -> e.applyTo(l) } }
        if (corner != null) _corners.value = _corners.value.mapValues { (part, _) -> if (part.isWidget) minOf(corner, ShapePreset.ROUND.widgets) else corner }
        store.saveAll(edits, corner)
    }
}

/** One look for every part at once. */
private enum class ColorPreset(val label: Int) {
    LIGHT(R.string.settings_colors_light), DARK(R.string.settings_colors_dark), GLASS(R.string.settings_colors_glass), ACCENT(R.string.settings_colors_accent)
}

private fun ColorPreset.look(accent: Int): ElementAppearance = when (this) {
    ColorPreset.LIGHT -> ElementAppearance(fill = ColorFill(color = android.graphics.Color.WHITE), opacity = 0.85f, borderEnabled = true)
    ColorPreset.DARK -> ElementAppearance(fill = ColorFill(color = android.graphics.Color.BLACK), opacity = 0.8f, borderEnabled = true)
    ColorPreset.GLASS -> ElementAppearance(fill = ColorFill(color = android.graphics.Color.WHITE), opacity = 0.18f, borderEnabled = true, borderColor = 0x55FFFFFF)
    ColorPreset.ACCENT -> ElementAppearance(fill = ColorFill(color = accent), opacity = 0.9f, borderEnabled = false, contentColor = android.graphics.Color.WHITE)
}

internal fun ShapePart.where() = when (this) {
    ShapePart.DOCK -> R.string.looks_where_dock
    ShapePart.PANEL -> R.string.looks_where_panel
    ShapePart.WIDGETS -> R.string.looks_where_widgets
    ShapePart.WIDGET_ARROWS -> R.string.looks_where_widget_arrows
    ShapePart.ELEMENT_BOXES -> R.string.looks_where_element_boxes
    ShapePart.FOLDERS -> R.string.looks_where_folders
    ShapePart.SEARCH_BAR -> R.string.looks_where_search_bar
    ShapePart.SEARCH_BUTTON -> R.string.looks_where_search_button
    ShapePart.ALPHABET_RAIL -> R.string.looks_where_alphabet_rail
    ShapePart.HEADER_LETTERS -> R.string.looks_where_header_letters
    ShapePart.SEARCH_RESULTS -> R.string.looks_where_search_results
    ShapePart.CATEGORY_RAIL -> R.string.looks_where_category_rail
    ShapePart.RAIL_BUBBLES -> R.string.looks_where_rail_bubbles
    ShapePart.KEYBOARD_STRIP -> R.string.looks_where_keyboard_strip
    ShapePart.MENUS -> R.string.looks_where_menus
    ShapePart.CATEGORY_FIELD -> R.string.looks_where_category_field
    ShapePart.CATEGORY_CHIPS -> R.string.looks_where_category_chips
    ShapePart.CATEGORY_CARDS -> R.string.looks_where_category_cards
}

/** The page a part is shaped on, and that page's name; null = here, it has no page of its own. */
private fun ShapePart.home(homeId: Long): Pair<String, Int>? = when (this) {
    ShapePart.DOCK -> "settings/pages/$homeId/home/layout/dock" to R.string.looks_place_home
    ShapePart.PANEL -> "settings/pages/$homeId/home/panel" to R.string.looks_place_home
    ShapePart.FOLDERS -> "settings/folder/global" to R.string.looks_place_folders
    ShapePart.SEARCH_BUTTON -> "settings/app_overview/search_button" to R.string.looks_place_app_list
    ShapePart.ALPHABET_RAIL -> "settings/app_overview/az_index" to R.string.looks_place_app_list
    ShapePart.HEADER_LETTERS -> "settings/app_overview/section_letters" to R.string.looks_place_app_list
    ShapePart.SEARCH_RESULTS -> "settings/search/results" to R.string.looks_place_search
    ShapePart.CATEGORY_RAIL -> "settings/search/rail" to R.string.looks_place_search
    ShapePart.RAIL_BUBBLES -> "settings/search/bubble" to R.string.looks_place_search
    ShapePart.CATEGORY_FIELD -> "settings/categories/search_field" to R.string.looks_place_categories
    ShapePart.CATEGORY_CHIPS -> "settings/categories/chips" to R.string.looks_place_categories
    ShapePart.CATEGORY_CARDS -> "settings/categories/cards" to R.string.looks_place_categories
    ShapePart.SEARCH_BAR -> "settings/search/field" to R.string.looks_place_search
    ShapePart.KEYBOARD_STRIP -> "settings/search/keyboard" to R.string.looks_place_search
    ShapePart.MENUS -> "settings/appearance/menus" to R.string.looks_place_own
    ShapePart.WIDGET_ARROWS -> "settings/appearance/widget_paging" to R.string.looks_place_own
    else -> null
}

private const val ALL = "all"

/** One line of the list: a part or a single widget, box or folder, and the page it is set on. */
private class LookEntry(
    val id: String,
    val title: String,
    val summary: String,
    val section: String,
    val look: ElementAppearance?,
    val corner: Int?,
    val route: String
)

/**
 * Colors & forms: "All parts" changes every part at once (each keeps what is not changed), and
 * below every part one by one, each leading to the page where it is set. "All parts" is a draft
 * until Save, which writes it through [PartLookStore] on the app's own time.
 */
@Composable
fun SettingsLooksStackScreen(
    navController: NavController,
    onBack: () -> Unit,
    startElement: String? = null,
    viewModel: PartLooksViewModel = hiltViewModel(),
    settingsViewModel: SettingsViewModel = hiltViewModel(),
    home: com.bisc.flauncher.ui.home.HomeViewModel = hiltViewModel()
) {
    val stack: StackDraft = androidx.lifecycle.viewmodel.compose.viewModel()
    val savedLooks by viewModel.looks.collectAsState()
    val savedCorners by viewModel.corners.collectAsState()
    val savedAll by viewModel.allParts.collectAsState()
    val accent by settingsViewModel.accentColor.collectAsState()
    if (savedLooks.isEmpty() || savedCorners.isEmpty()) return
    val allSaved = savedAll ?: return

    // "All parts": the changes in the order they were made, and one corner for all.
    val edits = stack.field("edits", emptyList<LookEdit>()) {}
    val allCorner = stack.field<Int?>("all_corner", null) {}
    stack.saveTogether("looks") { viewModel.saveAll(edits.value, allCorner.value) }
    // Back from a part's own page: what was changed there shows here.
    androidx.lifecycle.compose.LifecycleResumeEffect(Unit) {
        if (!stack.dirty) viewModel.reload()
        onPauseOrDispose { }
    }
    fun edited(look: ElementAppearance) = edits.value.fold(look) { now, e -> e.applyTo(now) }
    val all = edited(allSaved)
    fun add(edit: LookEdit) { edits.value = edits.value + edit }
    // As drawn: every part with the changes on, without colors of its own in those of all parts.
    val draftLooks = savedLooks.mapValues { (_, look) -> edited(look).let { it.copy(borderColor = it.borderColor ?: all.borderColor, contentColor = it.contentColor ?: all.contentColor) } }
    val commonCorner = savedCorners.filterKeys { !it.isWidget }.values.distinct().singleOrNull() ?: savedCorners.getValue(ShapePart.DOCK)
    val draftCorners = allCorner.value?.let { c -> savedCorners.mapValues { (part, _) -> if (part.isWidget) minOf(c, ShapePreset.ROUND.widgets) else c } } ?: savedCorners

    // Everything there is, one by one.
    val rowsByPage by home.rowsByPage.collectAsState()
    val allPages by home.allPages.collectAsState()
    val folders by home.folders.collectAsState()
    val folderItems by home.folderItemsByFolder.collectAsState()
    val panelWidgets by home.panelWidgets.collectAsState()
    val panelFolderId by androidx.compose.runtime.produceState<Long?>(null) { value = home.panelWidgetFolderId() }
    val folderCard by home.folderCardAppearance.collectAsState()
    val appListField by home.appListSearchFieldAppearance.collectAsState()
    val appGridBar by home.appGridBarAppearance.collectAsState()
    val scrollBubble by home.appListScrollBubbleAppearance.collectAsState()
    val homeId = allPages.find { it.isHome }?.id ?: -1L
    val pageNames = allPages.associate { it.id to com.bisc.flauncher.ui.pageLabel(it, allPages) }
    val dark = com.bisc.flauncher.ui.home.LocalSurfaceIsDark.current != false
    val rail = com.bisc.flauncher.ui.home.search.automaticRailAppearance(dark)
    val ownLook = stringResource(R.string.settings_look_custom)
    val likeAllFolders = stringResource(R.string.settings_folder_look_like_all)
    val list = mutableListOf<LookEntry>()
    val sHome = stringResource(R.string.looks_section_home)
    val sWidgets = stringResource(R.string.looks_section_widgets)
    val sFolders = stringResource(R.string.looks_section_folders)
    val sSearch = stringResource(R.string.looks_section_search)
    val sCategories = stringResource(R.string.settings_pages_categories)
    val sMenus = stringResource(R.string.settings_menus_title)
    val textSearch = stringResource(R.string.looks_where_text_search)
    val appList = stringResource(R.string.looks_where_app_list)
    val categoriesPage = stringResource(R.string.looks_where_categories_page)
    fun shapePart(part: ShapePart, section: String, summary: String) {
        val route = part.home(homeId)?.first ?: return
        list += LookEntry("part_${part.name}", "", summary, section, draftLooks[part], draftCorners[part], route)
    }
    // Home: the Dock and the Panel.
    shapePart(ShapePart.DOCK, sHome, stringResource(R.string.looks_where_dock))
    shapePart(ShapePart.PANEL, sHome, stringResource(R.string.looks_where_panel))
    // Widgets: on the pages (element boxes too), in the Panel, in folders, and their arrows.
    rowsByPage.toSortedMap(compareBy { id -> allPages.indexOfFirst { it.id == id } }).forEach { (pageId, rows) ->
        rows.filter { it.type == com.bisc.flauncher.data.model.PageRowType.WIDGET || it.type == com.bisc.flauncher.data.model.PageRowType.SYSTEM_WIDGET || it.type == com.bisc.flauncher.data.model.PageRowType.ELEMENT_BOX }.forEach { row ->
            val box = row.type == com.bisc.flauncher.data.model.PageRowType.ELEMENT_BOX
            list += LookEntry("row_${row.id}", rowLabel(row), pageNames[pageId].orEmpty(), sWidgets, edited(row.appearance()), allCorner.value?.let { if (box) it else minOf(it, ShapePreset.ROUND.widgets) } ?: row.cornerRadiusPercent,
                if (box) "settings/pages/$pageId/rows/${row.id}/elementbox" else "settings/pages/$pageId/rows/${row.id}")
        }
    }
    val inPanel = stringResource(R.string.looks_in_panel)
    panelWidgets.forEach { item ->
        panelFolderId?.let { fid -> list += LookEntry("item_${item.id}", folderWidgetLabel(item, home), inPanel, sWidgets, edited(item.appearance()), allCorner.value?.let { minOf(it, ShapePreset.ROUND.widgets) } ?: item.cornerRadiusPercent, "settings/folder/$fid/widget/${item.id}") }
    }
    folders.forEach { folder ->
        folderItems[folder.id].orEmpty().filter { it.type == com.bisc.flauncher.data.model.GridItemType.WIDGET || it.type == com.bisc.flauncher.data.model.GridItemType.SYSTEM_WIDGET }.forEach { item ->
            list += LookEntry("item_${item.id}", folderWidgetLabel(item, home), stringResource(R.string.looks_in_folder, folder.name), sWidgets, edited(item.appearance()), allCorner.value?.let { minOf(it, ShapePreset.ROUND.widgets) } ?: item.cornerRadiusPercent, "settings/folder/${folder.id}/widget/${item.id}")
        }
    }
    shapePart(ShapePart.WIDGET_ARROWS, sWidgets, stringResource(R.string.looks_where_widget_arrows))
    // Folders: all of them, then each one.
    list += LookEntry("folders_all", stringResource(R.string.looks_all_folders), stringResource(R.string.looks_where_folders), sFolders, edited(folderCard), draftCorners[ShapePart.FOLDERS], "settings/folder/global")
    folders.forEach { folder ->
        val own = folder.appearanceOverrideEnabled || folder.borderOverrideEnabled
        list += LookEntry("folder_${folder.id}", folder.name, if (own) ownLook else likeAllFolders, sFolders, edited(folder.effectiveAppearance(folderCard)), allCorner.value ?: folder.cornerPercent ?: draftCorners[ShapePart.FOLDERS], "settings/folder/${folder.id}/open")
    }
    // Search and lists: Text search, then the app list and the app grid.
    shapePart(ShapePart.SEARCH_BAR, sSearch, textSearch)
    shapePart(ShapePart.SEARCH_RESULTS, sSearch, textSearch)
    shapePart(ShapePart.CATEGORY_RAIL, sSearch, textSearch)
    shapePart(ShapePart.RAIL_BUBBLES, sSearch, textSearch)
    shapePart(ShapePart.KEYBOARD_STRIP, sSearch, textSearch)
    list += LookEntry("app_list_field", stringResource(R.string.settings_app_grid_search_field), appList, sSearch, edited(com.bisc.flauncher.ui.home.dock.followBase(appListField, rail)), draftCorners[ShapePart.SEARCH_BAR], "settings/app_overview/search_field")
    shapePart(ShapePart.SEARCH_BUTTON, sSearch, appList)
    shapePart(ShapePart.ALPHABET_RAIL, sSearch, appList)
    shapePart(ShapePart.HEADER_LETTERS, sSearch, appList)
    list += LookEntry("scroll_bubble", stringResource(R.string.app_list_scroll_bubble), appList, sSearch,
        edited(com.bisc.flauncher.ui.home.dock.followBase(scrollBubble, ElementAppearance(fill = ColorFill(color = accent), opacity = 0.92f))), 100, "settings/app_overview/scroll_bubble")
    list += LookEntry("app_grid_bar", stringResource(R.string.settings_app_grid_search_field), stringResource(R.string.looks_where_app_grid), sSearch, edited(com.bisc.flauncher.ui.home.dock.followBase(appGridBar, rail)), draftCorners[ShapePart.SEARCH_BAR], "settings/app_grid/search_field")
    // The Categories page and the menus.
    shapePart(ShapePart.CATEGORY_FIELD, sCategories, categoriesPage)
    shapePart(ShapePart.CATEGORY_CHIPS, sCategories, categoriesPage)
    shapePart(ShapePart.CATEGORY_CARDS, sCategories, categoriesPage)
    shapePart(ShapePart.MENUS, sMenus, stringResource(R.string.looks_where_menus))

    // How many parts look different from "All parts" now.
    fun filled(look: ElementAppearance) = look.copy(borderColor = look.borderColor ?: all.borderColor, contentColor = look.contentColor ?: all.contentColor)
    val differ = list.count { entry -> entry.look?.let { filled(it) != all } == true }

    val elements = buildList {
        add(StackElement(
            id = ALL, number = 0,
            title = stringResource(R.string.looks_all),
            summary = stringResource(R.string.looks_all_summary),
            draftKeys = listOf(edits.key, allCorner.key)
        ) {
            PartIntro(stringResource(R.string.looks_all_intro))
            // Ready looks for everything.
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                ColorPreset.entries.forEach { preset ->
                    val look = preset.look(accent)
                    val colors = resolveElementColors(look)
                    val chosen = all == look
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .clip(RoundedCornerShape(50))
                            .background(if (chosen) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerHighest)
                            .clickable { add(LookEdit.whole(look)) },
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Box(
                                Modifier.size(16.dp).clip(RoundedCornerShape(50))
                                    .background(colors.background, alpha = colors.backgroundAlpha.coerceAtLeast(0.3f))
                                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(50))
                            )
                            Text(stringResource(preset.label), style = MaterialTheme.typography.labelMedium, maxLines = 1)
                        }
                    }
                }
            }
            SettingsPreferenceGroup {
                // Borders in the accent color on every part, or off again on every part.
                val accentBorders = all.borderEnabled && all.borderColor == accent
                DraftSwitchRow(
                    stringResource(R.string.looks_accent_borders),
                    accentBorders,
                    { on -> add(LookEdit(setOf(LookField.BORDER_ON, LookField.BORDER_COLOR), all.copy(borderEnabled = on, borderColor = if (on) accent else null))) },
                    summary = stringResource(R.string.looks_accent_borders_summary)
                )
                // Parts that look different: all of them exactly like this.
                if (differ > 0) SettingsPreference(
                    icon = null,
                    title = stringResource(R.string.looks_all_same),
                    summary = androidx.compose.ui.res.pluralStringResource(R.plurals.looks_parts_differ, differ, differ),
                    onClick = { add(LookEdit.whole(all)) },
                    trailing = null
                )
            }
            ElementAppearanceSection(
                all, { add(LookEdit.between(all, it)) },
                corner = allCorner.value ?: commonCorner, onCornerChange = { allCorner.value = it },
                cornerInfo = stringResource(R.string.looks_all_corner_intro)
            )
        })
        var number = 1
        list.forEach { e ->
            val part = ShapePart.entries.find { "part_${it.name}" == e.id }
            add(StackElement(
                id = e.id, number = number++,
                title = e.title.ifEmpty { part?.let { stringResource(it.label()) }.orEmpty() },
                summary = e.summary,
                section = e.section,
                leading = { Sample(e.look, e.corner) },
                link = { navController.navigate(e.route) }
            ) {})
        }
    }

    val global by home.globalBackground.collectAsState()
    val background by androidx.compose.runtime.remember(homeId) { home.pageBackgroundConfig(homeId) }.collectAsState(initial = global)
    val surfaceDark = com.bisc.flauncher.ui.home.search.rememberSurfaceIsDark(ElementAppearance(fillMode = com.bisc.flauncher.data.model.ElementFillMode.NONE), stack.shownBackground(background))
    androidx.compose.runtime.CompositionLocalProvider(com.bisc.flauncher.ui.home.LocalSurfaceIsDark provides surfaceDark) {
        SettingsCardStackScreen(
            title = stringResource(R.string.settings_colors_all),
            navController = navController,
            onBack = onBack,
            draft = stack,
            elements = elements,
            startElement = startElement,
            firstCard = StackCard.ELEMENTS,
            listName = stringResource(R.string.looks_list_name),
            zoomable = false
        ) { _, _ ->
            BoxWithConstraints(Modifier.fillMaxSize()) {
                com.bisc.flauncher.ui.home.dock.BackgroundFill(stack.shownBackground(background), Modifier.fillMaxSize())
                // The home screen with every change on.
                val mockWidth = 130.dp
                val scale = minOf(maxWidth / mockWidth, maxHeight / (mockWidth * 2)) * 0.9f
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Box(Modifier.graphicsLayer { scaleX = scale; scaleY = scale }) {
                        MockScreen(ShapeScreen.HOME, draftCorners, null, mockWidth, draftLooks, framed = false)
                    }
                }
            }
        }
    }
}

/** A part in small: its fill, border and text color, and its corners. */
@Composable
private fun Sample(look: ElementAppearance?, corner: Int?) {
    val colors = look?.let { resolveElementColors(it) }
    val shape = com.bisc.flauncher.ui.theme.PartCornerShape(corner ?: 30, full = 14.dp)
    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            .then(if (colors != null) Modifier.background(colors.background, alpha = colors.backgroundAlpha) else Modifier)
            .border(1.dp, colors?.takeIf { look.borderEnabled }?.borderColor ?: MaterialTheme.colorScheme.outlineVariant, shape),
        contentAlignment = Alignment.Center
    ) { Text("Aa", style = MaterialTheme.typography.labelSmall, color = colors?.contentColor ?: MaterialTheme.colorScheme.onSurfaceVariant) }
}

/** The widget arrows' symbol and how see-through they are, above them the real buttons as the
 *  weather widget pairs them: upright for the hours, wide for the days. */
@Composable
internal fun ColumnScope.ArrowsTab(
    style: DraftField<com.bisc.flauncher.data.model.WidgetArrowStyle>,
    alpha: DraftField<Int>,
    look: ElementAppearance?,
    corner: Int
) {
    val paging = com.bisc.flauncher.data.model.WidgetPaging(arrowStyle = style.value, alphaPercent = alpha.value, appearance = look, cornerRadiusPercent = corner)
    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        androidx.compose.foundation.layout.Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                com.bisc.flauncher.ui.home.widgets.PagingButton(false, 30.dp, 40.dp, paging, true, {})
                com.bisc.flauncher.ui.home.widgets.PagingButton(true, 30.dp, 40.dp, paging, true, {})
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                com.bisc.flauncher.ui.home.widgets.PagingButton(false, 44.dp, 26.dp, paging, true, {})
                com.bisc.flauncher.ui.home.widgets.PagingButton(true, 44.dp, 26.dp, paging, true, {})
            }
        }
    }
    SettingsPreferenceGroup(title = stringResource(R.string.settings_widget_paging_symbol)) {
        com.bisc.flauncher.data.model.WidgetArrowStyle.entries.forEach { s ->
            RadioPreference(
                stringResource(
                    when (s) {
                        com.bisc.flauncher.data.model.WidgetArrowStyle.CHEVRON -> R.string.settings_widget_arrow_chevron
                        com.bisc.flauncher.data.model.WidgetArrowStyle.TRIANGLE -> R.string.settings_widget_arrow_triangle
                        com.bisc.flauncher.data.model.WidgetArrowStyle.ARROW -> R.string.settings_widget_arrow_arrow
                    }
                ),
                s, style.value, onSelect = { style.value = it }
            )
        }
    }
    SettingsPreferenceGroup(
        title = stringResource(R.string.settings_widget_paging_opacity),
        info = stringResource(R.string.settings_widget_paging_opacity_info)
    ) {
        ExpandableSlider(
            value = alpha.value.toFloat(),
            onSettled = { alpha.value = kotlin.math.round(it).toInt() },
            valueRange = 0f..100f,
            valueLabel = { stringResource(R.string.settings_corner_radius_value, kotlin.math.round(it).toInt()) }
        )
    }
}

