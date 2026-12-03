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
    private val _following = MutableStateFlow<Set<ShapePart>?>(null)
    /** The parts following the base look. */
    val following: StateFlow<Set<ShapePart>?> = _following.asStateFlow()
    private val _baseLook = MutableStateFlow<ElementAppearance?>(null)
    val baseLook: StateFlow<ElementAppearance?> = _baseLook.asStateFlow()
    private val _base = MutableStateFlow<Pair<Int?, Int?>?>(null)
    /** The border and text color of "Everything"; null inside = adapt to the background. */
    val base: StateFlow<Pair<Int?, Int?>?> = _base.asStateFlow()

    init { reload() }

    /** One part from its own page: its look and corners, and for the widget arrows their symbol. */
    fun savePart(part: ShapePart, look: ElementAppearance, corner: Int, arrows: Pair<com.bisc.flauncher.data.model.WidgetArrowStyle, Int>?) {
        _looks.value = _looks.value + (part to look)
        _corners.value = _corners.value + (part to corner)
        if (arrows != null) _arrows.value = arrows
        store.save(mapOf(part to look), mapOf(part to corner), arrows = arrows)
    }

    /** Reads everything again, e.g. after a part was changed on its own page. */
    fun reload() {
        viewModelScope.launch {
            _looks.value = store.readLooks()
            _corners.value = store.readCorners()
            _arrows.value = store.readArrows()
            _baseLook.value = store.readBaseLook()
            _following.value = store.readFollowing()
            _base.value = store.readBase()
        }
    }


    /** Writes what changed; with [ownFolders] the folders are written either way, so their own looks
     *  give way even when the look for all folders stayed the same. */
    fun save(
        looks: Map<ShapePart, ElementAppearance>,
        following: Set<ShapePart>,
        baseLook: ElementAppearance?,
        corners: Map<ShapePart, Int>,
        ownFolders: Boolean,
        arrows: Pair<com.bisc.flauncher.data.model.WidgetArrowStyle, Int>,
        base: Pair<Int?, Int?>,
        /** Single widgets and element boxes going (back) to the base look. */
        resetRowIds: Set<Long>
    ) {
        // What each part is stored as: its own look, or, following, nothing of its own (a row, which
        // always has one, gets the base look itself and is rewritten whenever the base look changes).
        fun stored(part: ShapePart, look: ElementAppearance?, follows: Boolean, baseNow: ElementAppearance?): ElementAppearance? = when {
            !follows -> look
            part in ROWS -> baseNow ?: look
            else -> null
        }
        val before = _looks.value.keys.associateWith { stored(it, _looks.value[it], it in (_following.value ?: emptySet()), _baseLook.value) }
        val after = looks.keys.associateWith { stored(it, looks[it], it in following, baseLook) }
        val changedLooks = after.filter { (part, look) -> before[part] != look || (ownFolders && part == ShapePart.FOLDERS) }
        val baseLookChanged = baseLook != _baseLook.value
        _following.value = following
        _baseLook.value = baseLook
        val changedCorners = corners.filter { (part, c) -> _corners.value[part] != c || (ownFolders && part == ShapePart.FOLDERS) }
        _looks.value = looks
        _corners.value = _corners.value + changedCorners
        val changedArrows = arrows.takeIf { it != _arrows.value }
        _arrows.value = arrows
        val changedBase = base.takeIf { it != _base.value }
        _base.value = base
        store.save(changedLooks, changedCorners, ownFolders, changedArrows, changedBase, baseLook, baseLookChanged, resetRowIds)
    }
}

/** Widgets and element boxes: many of them, each following the base look or with its own. */
private val ROW_GROUPS = setOf(ShapePart.WIDGETS, ShapePart.ELEMENT_BOXES)

/** Dock, Panel, widgets and element boxes: stored as rows, always with a look of their own. */
private val ROWS = setOf(ShapePart.DOCK, ShapePart.PANEL, ShapePart.WIDGETS, ShapePart.ELEMENT_BOXES)

/** One color set for every part at once. */
private enum class ColorPreset(val label: Int) {
    LIGHT(R.string.settings_colors_light), DARK(R.string.settings_colors_dark), GLASS(R.string.settings_colors_glass), ACCENT(R.string.settings_colors_accent)
}

private fun ColorPreset.look(accent: Int): ElementAppearance = when (this) {
    ColorPreset.LIGHT -> ElementAppearance(fill = ColorFill(color = android.graphics.Color.WHITE), opacity = 0.85f, borderEnabled = true)
    ColorPreset.DARK -> ElementAppearance(fill = ColorFill(color = android.graphics.Color.BLACK), opacity = 0.8f, borderEnabled = true)
    ColorPreset.GLASS -> ElementAppearance(fill = ColorFill(color = android.graphics.Color.WHITE), opacity = 0.18f, borderEnabled = true, borderColor = 0x55FFFFFF)
    ColorPreset.ACCENT -> ElementAppearance(fill = ColorFill(color = accent), opacity = 0.9f, borderEnabled = false, contentColor = android.graphics.Color.WHITE)
}

/** The parts in the order of the list, by where they are. */
private val SECTIONS = listOf(
    R.string.looks_section_home to listOf(ShapePart.DOCK, ShapePart.PANEL, ShapePart.WIDGETS, ShapePart.WIDGET_ARROWS, ShapePart.ELEMENT_BOXES),
    R.string.looks_section_folders to listOf(ShapePart.FOLDERS),
    R.string.looks_section_search to listOf(
        ShapePart.SEARCH_BAR, ShapePart.SEARCH_RESULTS, ShapePart.CATEGORY_RAIL, ShapePart.RAIL_BUBBLES, ShapePart.KEYBOARD_STRIP,
        ShapePart.SEARCH_BUTTON, ShapePart.ALPHABET_RAIL, ShapePart.HEADER_LETTERS
    ),
    R.string.settings_pages_categories to listOf(ShapePart.CATEGORY_FIELD, ShapePart.CATEGORY_CHIPS, ShapePart.CATEGORY_CARDS),
    R.string.settings_menus_title to listOf(ShapePart.MENUS)
)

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
private fun ShapePart.key() = "part_$name"

/**
 * Colors and corners of every part in one card stack: ⓪ Everything gives all parts one color and one
 * corner at once, then each part on its own, by where it is. The screen shows the small screen the
 * chosen part lives on, the part lit up. Everything is a draft until Save, which writes it all in
 * one go through [PartLookStore] and checks it arrived.
 */
@Composable
fun SettingsLooksStackScreen(
    navController: NavController,
    onBack: () -> Unit,
    startElement: String? = null,
    /** The tab a part opens on: 0 colors, 1 corners. */
    startTab: Int = 0,
    viewModel: PartLooksViewModel = hiltViewModel(),
    settingsViewModel: SettingsViewModel = hiltViewModel(),
    home: com.bisc.flauncher.ui.home.HomeViewModel = hiltViewModel()
) {
    val stack: StackDraft = androidx.lifecycle.viewmodel.compose.viewModel()
    val savedLooks by viewModel.looks.collectAsState()
    val savedCorners by viewModel.corners.collectAsState()
    val accent by settingsViewModel.accentColor.collectAsState()
    val savedArrows by viewModel.arrows.collectAsState()
    val savedBase by viewModel.base.collectAsState()
    val savedFollowing by viewModel.following.collectAsState()
    val savedBaseLook by viewModel.baseLook.collectAsState()
    if (savedLooks.isEmpty() || savedCorners.isEmpty()) return
    val arrows = savedArrows ?: return
    val base = savedBase ?: return
    val followingSaved = savedFollowing ?: return

    val looks = ShapePart.entries.filter { it.hasLook }.associateWith { part -> stack.field("look:${part.name}", savedLooks.getValue(part)) {} }
    val corners = ShapePart.entries.filter { it.hasCorner }.associateWith { part -> stack.field("corner:${part.name}", savedCorners.getValue(part)) {} }
    val ownFolders = stack.field("own_folders", false) {}
    val arrowStyle = stack.field("arrow_style", arrows.first) {}
    val arrowAlpha = stack.field("arrow_alpha", arrows.second) {}
    // "Everything"'s border and text color, which every part without its own follows.
    val baseBorder = stack.field("base_border", base.first) {}
    val baseContent = stack.field("base_content", base.second) {}
    // The base look and the parts following it.
    val baseLook = stack.field("base_look", savedBaseLook) {}
    val following = stack.field("following", followingSaved) {}
    // Widgets and element boxes one by one: which follow the base look, which are sent back to it.
    val rowsByPage by home.rowsByPage.collectAsState()
    val allPages by home.allPages.collectAsState()
    val groupRows = rowsByPage.values.flatten().filter { it.type == com.bisc.flauncher.data.model.PageRowType.WIDGET || it.type == com.bisc.flauncher.data.model.PageRowType.SYSTEM_WIDGET || it.type == com.bisc.flauncher.data.model.PageRowType.ELEMENT_BOX }
    fun groupOf(row: com.bisc.flauncher.data.model.PageRow) = if (row.type == com.bisc.flauncher.data.model.PageRowType.ELEMENT_BOX) ShapePart.ELEMENT_BOXES else ShapePart.WIDGETS
    val rowResets = stack.field("row_resets", emptySet<Long>()) {}
    val startPageId = allPages.find { it.isHome }?.id ?: -1L
    val pageNames = allPages.associate { it.id to com.bisc.flauncher.ui.pageLabel(it, allPages) }
    fun rowFollows(row: com.bisc.flauncher.data.model.PageRow) =
        groupOf(row) in following.value || row.id in rowResets.value || (savedBaseLook != null && row.appearance() == savedBaseLook)
    stack.saveTogether("looks") {
        // Rows that followed the old base look take the new one; rows sent back take it too.
        val followed = if (baseLook.value != savedBaseLook && savedBaseLook != null) groupRows.filter { it.appearance() == savedBaseLook }.map { it.id }.toSet() else emptySet()
        viewModel.save(looks.mapValues { it.value.value }, following.value, baseLook.value, corners.mapValues { it.value.value }, ownFolders.value, arrowStyle.value to arrowAlpha.value, baseBorder.value to baseContent.value, rowResets.value + followed)
    }
    // Back from a part's own page: what was changed there shows here.
    androidx.lifecycle.compose.LifecycleResumeEffect(Unit) {
        if (!stack.dirty) viewModel.reload()
        onPauseOrDispose { }
    }
    /** A part as it looks now: following, the base look (or, with none, its built-in one); else its own. */
    fun shownLook(part: ShapePart): ElementAppearance =
        if (part in following.value) baseLook.value ?: savedLooks.getValue(part) else looks.getValue(part).value
    // As drawn: a part without its own colors in those of the base look as drafted here.
    val draftLooks = looks.keys.associateWith { part -> shownLook(part).let { it.copy(borderColor = it.borderColor ?: baseBorder.value, contentColor = it.contentColor ?: baseContent.value) } }
    val draftCorners = corners.mapValues { it.value.value }

    /** The base look: fill, opacity and border, its border and text color as the base colors. The
     *  parts following it take it on; [allParts] makes every part follow it. */
    fun setBaseLook(look: ElementAppearance, allParts: Boolean) {
        baseBorder.value = look.borderColor
        baseContent.value = look.contentColor
        baseLook.value = look.copy(borderColor = null, contentColor = null)
        if (allParts) {
            following.value = looks.keys
            looks.values.forEach { it.value = it.value.copy(borderColor = null, contentColor = null) }
        }
    }
    /** Before parts follow it there has to be a base look: without one yet, the Dock's is taken. */
    fun ensureBaseLook() {
        if (baseLook.value == null) baseLook.value = draftLooks.getValue(ShapePart.DOCK).copy(borderColor = null, contentColor = null)
    }
    fun setAllCorners(elements: Int, widgets: Int) = corners.forEach { (part, field) -> field.value = if (part.isWidget) widgets else elements }

    @Composable
    fun Sample(part: ShapePart) {
        val look = draftLooks[part]
        val colors = look?.let { resolveElementColors(it) }
        val shape = com.bisc.flauncher.ui.theme.PartCornerShape(draftCorners[part] ?: 30, full = 14.dp)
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

    @Composable
    fun ColumnScope.ColorTab(part: ShapePart) {
        val field = looks.getValue(part)
        // Changing it gives the part a look of its own, starting from what it shows now.
        ElementAppearanceSection(appearance = shownLook(part), onAppearanceChange = { field.value = it; following.value = following.value - part })
    }

    @Composable
    fun ColumnScope.CornerTab(part: ShapePart) {
        val field = corners.getValue(part)
        CornersSection(field.value, { field.value = it })
    }

    val elements = buildList {
        add(StackElement(
            id = ALL, number = 0,
            title = stringResource(R.string.looks_all),
            summary = stringResource(R.string.looks_all_summary),
            draftKeys = looks.values.map { it.key } + corners.values.map { it.key } + listOf(ownFolders.key, baseLook.key, following.key, baseBorder.key, baseContent.key, rowResets.key)
        ) {
            StackTabs(listOf(
                stringResource(R.string.looks_tab_color) to {
                    PartIntro(stringResource(R.string.looks_all_color_intro))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        ColorPreset.entries.forEach { preset ->
                            val look = preset.look(accent)
                            val colors = resolveElementColors(look)
                            val chosen = baseLook.value == look.copy(borderColor = null, contentColor = null) && following.value == looks.keys &&
                                baseBorder.value == look.borderColor && baseContent.value == look.contentColor
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(if (chosen) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerHighest)
                                    .clickable { setBaseLook(look, allParts = true) },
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
                    // Borders in the accent color: on every part, or off again on every part.
                    val accentBorders = baseBorder.value == accent && draftLooks.values.all { it.borderEnabled && it.borderColor == accent }
                    StackShowSwitch(
                        stringResource(R.string.looks_accent_borders),
                        accentBorders,
                        { on ->
                            baseBorder.value = if (on) accent else null
                            baseLook.value = (baseLook.value ?: draftLooks.getValue(ShapePart.DOCK).copy(borderColor = null, contentColor = null)).copy(borderEnabled = on)
                            looks.values.forEach { f -> f.value = f.value.copy(borderEnabled = on, borderColor = null) }
                        },
                        summary = stringResource(R.string.looks_accent_borders_summary)
                    )
                    // The border and text color every part follows unless it has its own.
                    SettingsPreferenceGroup(title = stringResource(R.string.looks_base_colors), info = stringResource(R.string.looks_base_colors_info)) {
                        BaseColorRow(stringResource(R.string.settings_element_border_color), baseBorder.value) { baseBorder.value = it }
                        BaseColorRow(stringResource(R.string.settings_element_text_color_label), baseContent.value) { baseContent.value = it }
                        // Parts with a look or colors of their own, all back to the base look at once.
                        val own = looks.keys.count { it !in following.value || looks.getValue(it).value.let { l -> l.borderColor != null || l.contentColor != null } }
                        if (own > 0) SettingsPreference(
                            icon = null,
                            title = stringResource(R.string.looks_parts_follow_all),
                            summary = androidx.compose.ui.res.pluralStringResource(R.plurals.looks_parts_own_colors, own, own),
                            onClick = {
                                ensureBaseLook()
                                following.value = looks.keys
                                looks.values.forEach { f -> f.value = f.value.copy(borderColor = null, contentColor = null) }
                            },
                            trailing = null
                        )
                    }
                    // The base look itself; the parts following it take every change on.
                    val shownBase = (baseLook.value ?: draftLooks.getValue(ShapePart.DOCK)).copy(borderColor = baseBorder.value, contentColor = baseContent.value)
                    ElementAppearanceSection(appearance = shownBase, onAppearanceChange = { setBaseLook(it, allParts = false) })
                },
                stringResource(R.string.looks_tab_corners) to {
                    PartIntro(stringResource(R.string.looks_all_corner_intro))
                    val common = corners.filterKeys { !it.isWidget }.values.map { it.value }.distinct().singleOrNull() ?: corners.getValue(ShapePart.DOCK).value
                    // Widgets stay a little less round, so their content is not cut.
                    CornersSection(common, { setAllCorners(it, minOf(it, ShapePreset.ROUND.widgets)) })
                }
            ), start = if (startElement == ALL) startTab else 0)
            StackShowSwitch(
                stringResource(R.string.looks_own_folders),
                ownFolders.value,
                { ownFolders.value = it },
                summary = stringResource(R.string.looks_own_folders_summary)
            )
        })
        var number = 1
        SECTIONS.forEach { (section, parts) ->
            val sectionName = stringResource(section)
            parts.forEach { part ->
                add(StackElement(
                    id = part.key(), number = number++,
                    title = stringResource(part.label()),
                    summary = stringResource(part.where()),
                    section = sectionName,
                    leading = { Sample(part) },
                    // Own look or following the base look, with the way back to it.
                    ownLook = when {
                        part in ROW_GROUPS -> groupRows.any { groupOf(it) == part && !rowFollows(it) }
                        part.hasLook -> part !in following.value
                        else -> null
                    },
                    onResetLook = {
                        ensureBaseLook()
                        following.value = following.value + part
                        if (part in ROW_GROUPS) rowResets.value = rowResets.value + groupRows.filter { groupOf(it) == part }.map { it.id }
                    },
                    draftKeys = listOfNotNull(looks[part]?.key, corners[part]?.key, following.key.takeIf { part.hasLook }) + if (part == ShapePart.WIDGET_ARROWS) listOf(arrowStyle.key, arrowAlpha.key) else emptyList()
                ) {
                    PartIntro(stringResource(part.where()))
                    val place = part.home(startPageId)
                    when {
                        // Widgets and boxes are many: each one with its look on its page, listed here.
                        part in ROW_GROUPS -> RowGroupOptions(
                            rows = groupRows.filter { groupOf(it) == part },
                            follows = ::rowFollows,
                            pageName = { row -> pageNames[row.pageId].orEmpty() },
                            onReset = { row -> ensureBaseLook(); rowResets.value = rowResets.value + row.id },
                            onOpen = { row -> navController.navigate("settings/pages/${row.pageId}/rows/${row.id}") }
                        )
                        // A part with a page of its own is shaped there, where it is seen in place.
                        place != null -> {
                            SettingsPreferenceGroup {
                                SettingsPreference(
                                    icon = null,
                                    title = stringResource(R.string.looks_change_there, stringResource(place.second)),
                                    summary = stringResource(R.string.looks_change_there_summary),
                                    onClick = { navController.navigate(place.first) },
                                    trailing = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null) }
                                )
                            }
                        }
                        part == ShapePart.WIDGET_ARROWS -> StackTabs(listOf(
                            stringResource(R.string.looks_tab_color) to { ColorTab(part) },
                            stringResource(R.string.looks_tab_corners) to { CornerTab(part) },
                            stringResource(R.string.looks_tab_symbol) to { ArrowsTab(arrowStyle, arrowAlpha, draftLooks[part], draftCorners[part] ?: 40) }
                        ), start = if (startElement == part.key()) startTab else 0)
                        part.hasLook && part.hasCorner -> StackTabs(listOf(
                            stringResource(R.string.looks_tab_color) to { ColorTab(part) },
                            stringResource(R.string.looks_tab_corners) to { CornerTab(part) }
                        ), start = if (startElement == part.key()) startTab else 0)
                        part.hasLook -> ColorTab(part)
                        else -> CornerTab(part)
                    }
                })
            }
        }
    }

    val pages by home.pages.collectAsState()
    val homeId = pages.find { it.isHome }?.id ?: -1L
    val global by home.globalBackground.collectAsState()
    val background by androidx.compose.runtime.remember(homeId) { home.pageBackgroundConfig(homeId) }.collectAsState(initial = global)
    val dark = com.bisc.flauncher.ui.home.search.rememberSurfaceIsDark(ElementAppearance(fillMode = com.bisc.flauncher.data.model.ElementFillMode.NONE), stack.shownBackground(background))
    androidx.compose.runtime.CompositionLocalProvider(com.bisc.flauncher.ui.home.LocalSurfaceIsDark provides dark) {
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
            val selected = com.bisc.flauncher.ui.settings.LocalStackSelected.current
            val part = ShapePart.entries.find { it.key() == selected }
            BoxWithConstraints(Modifier.fillMaxSize()) {
                com.bisc.flauncher.ui.home.dock.BackgroundFill(stack.shownBackground(background), Modifier.fillMaxSize())
                // The small screen the part lives on, drawn large; everything else on Home.
                val mockWidth = 130.dp
                val scale = minOf(maxWidth / mockWidth, maxHeight / (mockWidth * 2)) * 0.9f
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Box(Modifier.graphicsLayer { scaleX = scale; scaleY = scale }) {
                        MockScreen(part?.screen() ?: ShapeScreen.HOME, draftCorners, part, mockWidth, draftLooks, framed = false)
                    }
                }
            }
        }
    }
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

/** A color of "Everything": a color of its own, or adapting to the background (light on dark, dark
 *  on light). The dot shows what it is now; picking any color makes it fixed. */
@Composable
private fun BaseColorRow(title: String, color: Int?, onChange: (Int?) -> Unit) {
    val adapting = (if (com.bisc.flauncher.ui.home.LocalSurfaceIsDark.current != false) androidx.compose.ui.graphics.Color.White else androidx.compose.ui.graphics.Color.Black).toArgb()
    ColorPickerRow(
        title = title,
        summary = if (color == null) stringResource(R.string.looks_adapts) else null,
        color = color ?: adapting,
        onColorChange = { onChange(it) },
        onReset = if (color != null) ({ onChange(null) }) else null,
        resetLabel = stringResource(R.string.looks_adapts_short)
    )
}

/** Every widget or every element box: which follow the base look, and for those with their own a
 *  way back to it and a way to their page. */
@Composable
private fun RowGroupOptions(
    rows: List<com.bisc.flauncher.data.model.PageRow>,
    follows: (com.bisc.flauncher.data.model.PageRow) -> Boolean,
    pageName: (com.bisc.flauncher.data.model.PageRow) -> String,
    onReset: (com.bisc.flauncher.data.model.PageRow) -> Unit,
    onOpen: (com.bisc.flauncher.data.model.PageRow) -> Unit
) {
    if (rows.isEmpty()) {
        PartIntro(stringResource(R.string.looks_group_none))
        return
    }
    val own = rows.filterNot(follows)
    PartIntro(
        if (own.isEmpty()) stringResource(R.string.looks_group_all_follow)
        else androidx.compose.ui.res.pluralStringResource(R.plurals.looks_group_own, own.size, own.size)
    )
    SettingsPreferenceGroup {
        rows.forEach { row ->
            val followsBase = follows(row)
            SettingsPreference(
                icon = null,
                title = rowLabel(row),
                summary = pageName(row) + " · " + stringResource(if (followsBase) R.string.looks_follows_short else R.string.settings_look_custom),
                onClick = { onOpen(row) },
                trailing = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (!followsBase) AutoResetChip(onClick = { onReset(row) }, label = stringResource(R.string.settings_look_reset))
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
                    }
                }
            )
        }
    }
}
