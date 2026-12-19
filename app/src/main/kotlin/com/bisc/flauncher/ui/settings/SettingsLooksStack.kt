package com.bisc.flauncher.ui.settings

import androidx.compose.material.icons.filled.Star
import com.bisc.flauncher.ui.home.dock.elementFill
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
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
import androidx.compose.ui.unit.sp
import androidx.compose.animation.core.animateFloat
import com.bisc.flauncher.ui.theme.designGlow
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

internal fun ShapePart.where() = when (this) {
    ShapePart.DOCK -> R.string.looks_where_dock
    ShapePart.PANEL -> R.string.looks_where_panel
    ShapePart.WIDGETS -> R.string.looks_where_widgets
    ShapePart.WIDGET_ARROWS -> R.string.looks_where_widget_arrows
    ShapePart.ELEMENT_BOXES -> R.string.looks_where_element_boxes
    ShapePart.FOLDERS -> R.string.looks_where_folders
    ShapePart.SEARCH_BAR -> R.string.looks_where_search_bar
    ShapePart.SEARCH_PANEL -> R.string.looks_where_search_panel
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

/** The page a part is shaped on. */
private fun ShapePart.home(homeId: Long): String? = when (this) {
    ShapePart.DOCK -> "settings/pages/$homeId/home/layout/dock"
    ShapePart.PANEL -> "settings/pages/$homeId/home/panel"
    ShapePart.FOLDERS -> "settings/folder/global"
    ShapePart.SEARCH_BUTTON -> "settings/app_overview/search_button"
    ShapePart.ALPHABET_RAIL -> "settings/app_overview/az_index"
    ShapePart.HEADER_LETTERS -> "settings/app_overview/section_letters"
    ShapePart.SEARCH_RESULTS -> "settings/search/results"
    ShapePart.CATEGORY_RAIL -> "settings/search/rail"
    ShapePart.RAIL_BUBBLES -> "settings/search/bubble"
    ShapePart.CATEGORY_FIELD -> "settings/categories/search_field"
    ShapePart.CATEGORY_CHIPS -> "settings/categories/chips"
    ShapePart.CATEGORY_CARDS -> "settings/categories/cards"
    ShapePart.SEARCH_BAR -> "settings/search/field"
    ShapePart.SEARCH_PANEL -> "settings/search/fields"
    ShapePart.KEYBOARD_STRIP -> "settings/search/keyboard"
    ShapePart.MENUS -> "settings/appearance/menus"
    ShapePart.WIDGET_ARROWS -> "settings/appearance/widget_paging"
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
    val appGridBar by home.appGridBarAppearance.collectAsState()
    val dockField by home.searchBarLook(com.bisc.flauncher.data.model.SearchBars.DOCK).collectAsState()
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
        val route = part.home(homeId) ?: return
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
    shapePart(ShapePart.SEARCH_PANEL, sSearch, stringResource(R.string.looks_where_search_panel))
    shapePart(ShapePart.SEARCH_RESULTS, sSearch, textSearch)
    shapePart(ShapePart.CATEGORY_RAIL, sSearch, textSearch)
    shapePart(ShapePart.RAIL_BUBBLES, sSearch, textSearch)
    shapePart(ShapePart.KEYBOARD_STRIP, sSearch, textSearch)
    shapePart(ShapePart.SEARCH_BUTTON, sSearch, appList)
    shapePart(ShapePart.ALPHABET_RAIL, sSearch, appList)
    shapePart(ShapePart.HEADER_LETTERS, sSearch, appList)
    list += LookEntry("scroll_bubble", stringResource(R.string.app_list_scroll_bubble), appList, sSearch,
        edited(com.bisc.flauncher.ui.home.dock.followBase(scrollBubble, ElementAppearance(fill = ColorFill(color = accent), opacity = 0.92f))), 100, "settings/app_overview/scroll_bubble")
    list += LookEntry("app_grid_bar", stringResource(R.string.settings_app_grid_search_field), stringResource(R.string.looks_where_app_grid), sSearch, edited(com.bisc.flauncher.ui.home.dock.followBase(appGridBar, rail)), draftCorners[ShapePart.SEARCH_BAR], "settings/app_grid/search_field")
    list += LookEntry("dock_field", stringResource(R.string.settings_app_grid_search_field), stringResource(R.string.search_place_dock), sSearch, edited(com.bisc.flauncher.ui.home.dock.followBase(dockField.field, rail)), draftCorners[ShapePart.SEARCH_BAR], "settings/search/fields/dock")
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
                cornerInfo = stringResource(R.string.looks_all_corner_intro),
                forAllParts = true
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

    // The overview: "All parts" on top, then every part in its own look, by where it is.
    val titles = elements.associate { it.id to it.title }
    val twice = list.groupingBy { titles[it.id] }.eachCount().filterValues { it > 1 }.keys
    val allWord = CloudWord(ALL, titles.getValue(ALL), all, allCorner.value ?: commonCorner, "buttons", 3)
    val groups = list.groupBy { it.section }.map { (section, entries) ->
        section to entries.map { e ->
            val title = titles[e.id].orEmpty()
            CloudWord(e.id, if (title in twice) "$title · ${e.summary}" else title, e.look, e.corner, e.effectTarget(), e.weight())
        }
    }

    val global by home.globalBackground.collectAsState()
    val background by androidx.compose.runtime.remember(homeId) { home.pageBackgroundConfig(homeId) }.collectAsState(initial = global)
    val surfaceDark = com.bisc.flauncher.ui.home.search.rememberSurfaceIsDark(ElementAppearance(fillMode = com.bisc.flauncher.data.model.ElementFillMode.NONE), stack.shownBackground(background))
    androidx.compose.runtime.CompositionLocalProvider(com.bisc.flauncher.ui.home.LocalSurfaceIsDark provides surfaceDark) {
        SettingsCardStackScreen(
            collection = true,
            title = stringResource(R.string.settings_colors_all),
            navController = navController,
            onBack = onBack,
            draft = stack,
            elements = elements,
            startElement = startElement,
            firstCard = StackCard.ELEMENTS,
            zoomable = false,
            replicaTouchable = true,
            previewName = stringResource(R.string.looks_overview)
        ) { _, markers ->
            Box(Modifier.fillMaxSize()) {
                com.bisc.flauncher.ui.home.dock.BackgroundFill(stack.shownBackground(background), Modifier.fillMaxSize())
                LookCloud(allWord, groups) { markers.chooseRequest = it }
            }
        }
    }
}

/** The kind of surface an entry is for a design's effects. */
private fun LookEntry.effectTarget(): String = when {
    id.startsWith("part_") -> ShapePart.valueOf(id.removePrefix("part_")).effectTarget()
    id.startsWith("row_") || id.startsWith("item_") -> "widgets"
    id.startsWith("folder") -> "folders"
    id == "scroll_bubble" -> "buttons"
    else -> "search"
}

/** How big an entry is in the cloud: the large surfaces most, single widgets and folders least. */
private fun LookEntry.weight(): Int = when {
    id == "part_DOCK" || id == "part_PANEL" -> 3
    id.startsWith("row_") || id.startsWith("item_") || id.startsWith("folder_") -> 1
    else -> 2
}

private class CloudWord(val id: String, val title: String, val look: ElementAppearance?, val corner: Int?, val target: String, val weight: Int)

/** Every part as a word in its own look, gently floating, grouped by where it is; a tap opens it. */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun LookCloud(allWord: CloudWord, groups: List<Pair<String, List<CloudWord>>>, onTap: (String) -> Unit) {
    val wave = androidx.compose.animation.core.rememberInfiniteTransition(label = "cloud")
    val t = wave.animateFloat(
        0f, (2 * Math.PI).toFloat(),
        androidx.compose.animation.core.infiniteRepeatable(androidx.compose.animation.core.tween(7000, easing = androidx.compose.animation.core.LinearEasing)),
        label = "wave"
    )
    @Composable
    fun Floating(w: CloudWord, modifier: Modifier = Modifier) {
        val phase = kotlin.random.Random(w.id.hashCode()).nextFloat() * 6.28f
        CloudChip(w, modifier.graphicsLayer { translationY = kotlin.math.sin(t.value + phase) * 2.dp.toPx() }, onTap)
    }
    androidx.compose.foundation.layout.Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(androidx.compose.foundation.rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Floating(allWord)
        Text(
            stringResource(R.string.looks_cloud_hint),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.85f))
                .padding(horizontal = 12.dp, vertical = 6.dp)
        )
        groups.forEach { (section, words) ->
            androidx.compose.foundation.layout.Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    section,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.85f))
                        .padding(horizontal = 10.dp, vertical = 3.dp)
                )
                androidx.compose.foundation.layout.FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    words.forEach { w -> Floating(w, Modifier.align(Alignment.CenterVertically)) }
                }
            }
        }
    }
}

@Composable
private fun CloudChip(w: CloudWord, modifier: Modifier, onTap: (String) -> Unit) {
    val colors = w.look?.let { resolveElementColors(it) }
    val border = colors?.takeIf { w.look.borderEnabled || com.bisc.flauncher.ui.AccessibilityMode.on }
    val (size, full, padX, padY) = when (w.weight) {
        3 -> listOf(22f, 22f, 16f, 9f)
        2 -> listOf(16f, 17f, 12f, 7f)
        else -> listOf(12.5f, 13f, 9f, 5f)
    }
    val shape = com.bisc.flauncher.ui.theme.PartCornerShape(w.corner ?: 50, full = full.dp)
    Box(
        modifier = modifier
            .then(if (colors != null) Modifier.designGlow(shape, w.target, colors) else Modifier)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            .then(if (colors != null) Modifier.elementFill(colors) else Modifier)
            .then(if (border != null) Modifier.border(border.borderWidth, border.borderColor, shape) else Modifier)
            .clickable { onTap(w.id) }
            .padding(horizontal = padX.dp, vertical = padY.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            w.title,
            fontSize = size.sp,
            fontWeight = if (w.weight == 3) androidx.compose.ui.text.font.FontWeight.Bold else androidx.compose.ui.text.font.FontWeight.Medium,
            color = colors?.contentColor ?: MaterialTheme.colorScheme.onSurface,
            maxLines = 1
        )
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
            .then(if (colors != null) Modifier.elementFill(colors) else Modifier)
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
    SettingsPreferenceGroup(title = stringResource(R.string.settings_widget_paging_symbol), icon = Icons.Filled.Star) {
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
    SettingsPreferenceGroup {
        OpacitySlider(alpha.value / 100f, { alpha.value = kotlin.math.round(it * 100f).toInt() }, summary = stringResource(R.string.settings_widget_paging_opacity_info))
    }
}

