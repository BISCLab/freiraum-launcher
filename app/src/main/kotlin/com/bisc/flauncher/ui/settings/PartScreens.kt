package com.bisc.flauncher.ui.settings

import com.bisc.flauncher.ui.home.dock.elementFill
import com.bisc.flauncher.ui.theme.designGlow
import com.bisc.flauncher.ui.home.dock.freeEdgeBorder
import androidx.compose.material3.Icon
import androidx.compose.material.icons.filled.Search
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bisc.flauncher.R
import com.bisc.flauncher.data.db.FolderItemDao
import com.bisc.flauncher.data.db.PageRowDao
import com.bisc.flauncher.data.model.GridItemType
import com.bisc.flauncher.data.model.PageRowType
import com.bisc.flauncher.data.settings.SettingsRepository
import com.bisc.flauncher.ui.theme.DEFAULT_WIDGET_CORNER_RADIUS_PERCENT
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Corner presets for every part: one value for elements, a smaller one for widgets, since
 *  round corners cut into a widget's content. */
enum class ShapePreset(val elements: Int, val widgets: Int) {
    ROUND(100, 80),
    SOFT(45, 45),
    SQUARE(12, 12)
}

/** Every part that can get its own corners and colors; where they are stored is in [PartLookStore].
 *  [hasCorner] and [hasLook] say which of the two a part has. */
enum class ShapePart(val isWidget: Boolean = false, val hasCorner: Boolean = true, val hasLook: Boolean = true) {
    DOCK, PANEL, WIDGETS(isWidget = true), WIDGET_ARROWS, ELEMENT_BOXES, FOLDERS, SEARCH_BAR, SEARCH_PANEL, SEARCH_BUTTON, ALPHABET_RAIL,
    HEADER_LETTERS(hasCorner = false), SEARCH_RESULTS, CATEGORY_RAIL, RAIL_BUBBLES(hasCorner = false), KEYBOARD_STRIP(hasLook = false), MENUS,
    CATEGORY_FIELD, CATEGORY_CHIPS, CATEGORY_CARDS;

    fun percentOf(preset: ShapePreset) = if (isWidget) preset.widgets else preset.elements

    /** The preset closest to [percent]. */
    fun presetOf(percent: Int): ShapePreset = ShapePreset.entries.minBy { kotlin.math.abs(percentOf(it) - percent) }
}

/** The corners of every part: what each has now, one preset for all, or one part at a time. Used
 *  by the welcome tour (applies at once) and by Appearance → Corners of all parts (saves on demand). */
@HiltViewModel
class PartCornersViewModel @Inject constructor(private val store: PartLookStore) : ViewModel() {

    private val _corners = MutableStateFlow<Map<ShapePart, Int>>(emptyMap())
    /** What each part has now, so the previews start from the chosen design. */
    val corners: StateFlow<Map<ShapePart, Int>> = _corners.asStateFlow()

    fun loadCorners() = viewModelScope.launch { _corners.value = store.readCorners() }

    /** One preset for every part. */
    fun applyAll(preset: ShapePreset) = apply(ShapePart.entries.filter { it.hasCorner }.associateWith { it.percentOf(preset) })

    fun applyPart(part: ShapePart, preset: ShapePreset) = apply(mapOf(part to part.percentOf(preset)))

    private fun apply(shape: Map<ShapePart, Int>) {
        _corners.value = _corners.value + shape
        store.save(emptyMap(), shape)
    }
}

private val SHAPE_SCREEN_GAP = 10.dp

/** The small screens side by side; exactly three fit, like the page tiles, the rest are a swipe away. */
@Composable
internal fun PartScreensRow(
    corners: Map<ShapePart, Int>,
    focus: ShapePart?,
    looks: Map<ShapePart, com.bisc.flauncher.data.model.ElementAppearance>? = null
) {
    androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxWidth()) {
        val screenWidth = (maxWidth - SHAPE_SCREEN_GAP * 2) / 3
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(SHAPE_SCREEN_GAP)
        ) {
            ShapeScreen.entries.forEach { screen ->
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(screenWidth)) {
                    MockScreen(screen, corners, focus, screenWidth, looks)
                    Text(stringResource(screen.label), style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(top = 6.dp))
                }
            }
        }
    }
}

/** The screens the shape previews show, each with the parts that live on it. */
internal enum class ShapeScreen(val label: Int) {
    HOME(R.string.welcome_screen_home),
    PANEL(R.string.welcome_screen_panel),
    APP_LIST(R.string.welcome_screen_app_list),
    SEARCH(R.string.welcome_screen_search),
    FOLDER(R.string.welcome_screen_folder),
    MENU(R.string.settings_menus_title),
    CATEGORIES(R.string.settings_pages_categories)
}

/** The shape previews, the choice for all and the table; [onAll] and [onPart] decide whether a
 *  change applies at once (welcome tour) or waits for Save (settings). */
@Composable
internal fun ShapeEditor(corners: Map<ShapePart, Int>, onAll: (ShapePreset) -> Unit, onPart: (ShapePart, ShapePreset) -> Unit, showScreens: Boolean = true, showParts: Boolean = true) {
    var focus by remember { mutableStateOf<ShapePart?>(null) }
    Column(verticalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.fillMaxWidth()) {
        if (showScreens) PartScreensRow(corners, focus)
        val parts = ShapePart.entries.filter { it.hasCorner }
        val all = ShapePreset.entries.firstOrNull { preset ->
            corners.isNotEmpty() && parts.all { corners[it] == it.percentOf(preset) }
        }
        Segmented(
            options = ShapePreset.entries,
            label = { stringResource(it.label()) },
            selected = all,
            onSelect = { focus = null; onAll(it) },
            modifier = Modifier.fillMaxWidth(),
            large = true
        )
        if (!showParts) return@Column
        Text(
            stringResource(R.string.welcome_shape_single),
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.padding(top = 4.dp)
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(MaterialTheme.colorScheme.surfaceContainer)
        ) {
            parts.forEachIndexed { i, part ->
                val focused = focus == part
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(if (focused) MaterialTheme.colorScheme.primary.copy(alpha = 0.08f) else Color.Transparent)
                        .clickable { focus = part }
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        stringResource(part.label()),
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (focused) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f).padding(end = 8.dp)
                    )
                    Segmented(
                        options = ShapePreset.entries,
                        label = { stringResource(it.label()) },
                        selected = corners[part]?.let(part::presetOf),
                        onSelect = { focus = part; onPart(part, it) }
                    )
                }
                if (i < parts.lastIndex) {
                    Box(Modifier.fillMaxWidth().padding(horizontal = 14.dp).height(1.dp).background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)))
                }
            }
        }
    }
}

/** A pill of choices, the chosen one filled with the accent. */
@Composable
private fun <T> Segmented(
    options: List<T>,
    label: @Composable (T) -> String,
    selected: T?,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    large: Boolean = false
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            .padding(3.dp)
    ) {
        options.forEach { option ->
            val on = option == selected
            Box(
                modifier = Modifier
                    .then(if (large) Modifier.weight(1f) else Modifier)
                    .clip(RoundedCornerShape(50))
                    .background(if (on) MaterialTheme.colorScheme.primary else Color.Transparent)
                    .clickable { onSelect(option) }
                    .padding(horizontal = if (large) 8.dp else 10.dp, vertical = if (large) 10.dp else 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    label(option),
                    style = if (large) MaterialTheme.typography.labelLarge else MaterialTheme.typography.labelMedium,
                    color = if (on) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

private fun ShapePreset.label() = when (this) {
    ShapePreset.ROUND -> R.string.welcome_shape_round
    ShapePreset.SOFT -> R.string.welcome_shape_soft
    ShapePreset.SQUARE -> R.string.welcome_shape_square
}

internal fun ShapePart.label() = when (this) {
    ShapePart.DOCK -> R.string.welcome_shape_part_dock
    ShapePart.PANEL -> R.string.welcome_shape_part_panel
    ShapePart.WIDGETS -> R.string.welcome_shape_part_widgets
    ShapePart.ELEMENT_BOXES -> R.string.welcome_shape_part_element_boxes
    ShapePart.FOLDERS -> R.string.welcome_shape_part_folders
    ShapePart.SEARCH_BUTTON -> R.string.welcome_shape_part_search_button
    ShapePart.ALPHABET_RAIL -> R.string.welcome_shape_part_alphabet_rail
    ShapePart.SEARCH_BAR -> R.string.welcome_shape_part_search_bar
    ShapePart.SEARCH_PANEL -> R.string.search_panel_title
    ShapePart.SEARCH_RESULTS -> R.string.welcome_shape_part_search_results
    ShapePart.CATEGORY_RAIL -> R.string.welcome_shape_part_category_rail
    ShapePart.WIDGET_ARROWS -> R.string.welcome_shape_part_widget_arrows
    ShapePart.KEYBOARD_STRIP -> R.string.welcome_shape_part_keyboard_strip
    ShapePart.MENUS -> R.string.settings_menus_title
    ShapePart.HEADER_LETTERS -> R.string.looks_part_header_letters
    ShapePart.RAIL_BUBBLES -> R.string.looks_part_rail_bubbles
    ShapePart.CATEGORY_FIELD -> R.string.looks_part_category_field
    ShapePart.CATEGORY_CHIPS -> R.string.looks_part_category_chips
    ShapePart.CATEGORY_CARDS -> R.string.looks_part_category_cards
}

/** The small screen a part is shown on. */
internal fun ShapePart.screen(): ShapeScreen = when (this) {
    ShapePart.DOCK, ShapePart.WIDGETS, ShapePart.WIDGET_ARROWS, ShapePart.ELEMENT_BOXES -> ShapeScreen.HOME
    ShapePart.PANEL -> ShapeScreen.PANEL
    ShapePart.FOLDERS -> ShapeScreen.FOLDER
    ShapePart.SEARCH_BUTTON, ShapePart.ALPHABET_RAIL, ShapePart.HEADER_LETTERS -> ShapeScreen.APP_LIST
    ShapePart.SEARCH_BAR, ShapePart.SEARCH_PANEL, ShapePart.SEARCH_RESULTS, ShapePart.CATEGORY_RAIL, ShapePart.RAIL_BUBBLES, ShapePart.KEYBOARD_STRIP -> ShapeScreen.SEARCH
    ShapePart.MENUS -> ShapeScreen.MENU
    ShapePart.CATEGORY_FIELD, ShapePart.CATEGORY_CHIPS, ShapePart.CATEGORY_CARDS -> ShapeScreen.CATEGORIES
}

/** One screen in small with its parts drawn at their corners; the part picked in the table glows
 *  in the accent so it's clear which one it is. */
@Composable
internal fun MockScreen(
    screen: ShapeScreen,
    corners: Map<ShapePart, Int>,
    focus: ShapePart?,
    width: androidx.compose.ui.unit.Dp,
    /** The parts' real looks; null = plain shapes, as in the corners editor. */
    looks: Map<ShapePart, com.bisc.flauncher.data.model.ElementAppearance>? = null,
    /** False inside a stack's replica, which draws the phone and the page itself. */
    framed: Boolean = true
) {
    val frame = RoundedCornerShape(18.dp)
    val neutral = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f)
    val accent = MaterialTheme.colorScheme.primary
    // The phone in small: borders and the Dock's and Panel's corners shrink with it, as on the real screen.
    val k = width.value / androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp.coerceAtLeast(1)
    @Composable
    fun Part(
        part: ShapePart,
        modifier: Modifier,
        text: String? = null,
        /** The Dock and the Panel sit flush with the screen's edge: only the other edge is round and framed. */
        free: com.bisc.flauncher.ui.home.dock.FreeEdge? = null,
        content: @Composable BoxScope.() -> Unit = {}
    ) {
        val radius = 28.dp * ((corners[part] ?: 50).coerceIn(0, 100) / 100f) * k
        val shape = when (free) {
            com.bisc.flauncher.ui.home.dock.FreeEdge.TOP -> RoundedCornerShape(topStart = radius, topEnd = radius)
            com.bisc.flauncher.ui.home.dock.FreeEdge.BOTTOM -> RoundedCornerShape(bottomStart = radius, bottomEnd = radius)
            null -> com.bisc.flauncher.ui.theme.PartCornerShape(corners[part] ?: 50, full = 9.dp)
        }
        val look = looks?.get(part)
        val colors = look?.let { com.bisc.flauncher.ui.home.dock.resolveElementColors(it) }
        val border = colors?.takeIf { look.borderEnabled || com.bisc.flauncher.ui.AccessibilityMode.on }
        Box(
            modifier = modifier
                .then(if (colors != null) Modifier.designGlow(shape, part.effectTarget(), colors) else Modifier)
                .then(if (border != null && free != null) Modifier.freeEdgeBorder(border.borderWidth * k, border.borderColor, radius, free) else Modifier)
                .clip(shape)
                .then(
                    if (colors != null) Modifier.elementFill(colors)
                    else Modifier.background(if (focus == part) accent.copy(alpha = 0.55f) else neutral)
                )
                .then(if (border != null && free == null) Modifier.border(border.borderWidth * k, border.borderColor, shape) else Modifier)
                .then(if (focus == part) Modifier.border(2.dp, accent, shape) else Modifier),
            contentAlignment = Alignment.Center
        ) {
            content()
            if (text != null) Text(text, fontSize = 8.sp, maxLines = 1, color = colors?.contentColor ?: MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f))
        }
    }
    @Composable
    fun Dots(count: Int, size: androidx.compose.ui.unit.Dp = 9.dp) {
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            repeat(count) { Box(Modifier.size(size).clip(CircleShape).background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f))) }
        }
    }
    Box(
        modifier = Modifier
            .width(width)
            .aspectRatio(0.5f)
            .then(
                if (framed) Modifier.clip(frame).background(MaterialTheme.colorScheme.surfaceContainerHigh).border(2.dp, MaterialTheme.colorScheme.outline, frame)
                else Modifier
            )
            // The Dock and the Panel reach the screen's edges; everything else keeps a margin.
            .padding(if (screen == ShapeScreen.HOME || screen == ShapeScreen.PANEL) 0.dp else 8.dp)
    ) {
        when (screen) {
            ShapeScreen.HOME -> Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Column(Modifier.weight(1f).padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Spacer(Modifier.height(10.dp))
                Part(ShapePart.WIDGETS, Modifier.fillMaxWidth().height(52.dp)) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(stringResource(R.string.welcome_shape_part_widgets), fontSize = 8.sp, maxLines = 1, color = looks?.get(ShapePart.WIDGETS)?.let { com.bisc.flauncher.ui.home.dock.resolveElementColors(it).contentColor } ?: MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f))
                        Row(horizontalArrangement = Arrangement.spacedBy(30.dp)) {
                            Part(ShapePart.WIDGET_ARROWS, Modifier.size(width = 16.dp, height = 10.dp), "‹")
                            Part(ShapePart.WIDGET_ARROWS, Modifier.size(width = 16.dp, height = 10.dp), "›")
                        }
                    }
                }
                Part(ShapePart.ELEMENT_BOXES, Modifier.fillMaxWidth().height(34.dp)) { Dots(4) }
                }
                Part(ShapePart.DOCK, Modifier.fillMaxWidth().height(32.dp), stringResource(R.string.welcome_shape_part_dock), free = com.bisc.flauncher.ui.home.dock.FreeEdge.TOP)
            }
            ShapeScreen.PANEL -> Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Part(ShapePart.PANEL, Modifier.fillMaxWidth().height(104.dp), free = com.bisc.flauncher.ui.home.dock.FreeEdge.BOTTOM) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(stringResource(R.string.welcome_shape_part_panel), fontSize = 8.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f))
                        Dots(4)
                        Dots(4)
                    }
                }
                Spacer(Modifier.weight(1f))
                Part(ShapePart.DOCK, Modifier.fillMaxWidth().height(32.dp), stringResource(R.string.welcome_shape_part_dock), free = com.bisc.flauncher.ui.home.dock.FreeEdge.TOP)
            }
            ShapeScreen.APP_LIST -> {
                Column(Modifier.fillMaxSize().padding(end = 16.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Part(ShapePart.SEARCH_BAR, Modifier.fillMaxWidth().height(22.dp), stringResource(R.string.welcome_mock_search))
                    repeat(7) { i ->
                        if (i == 0 || i == 4) Part(ShapePart.HEADER_LETTERS, Modifier.size(14.dp), if (i == 0) "A" else "B")
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            Box(Modifier.size(12.dp).clip(RoundedCornerShape(4.dp)).background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)))
                            Box(Modifier.width(44.dp).height(5.dp).clip(RoundedCornerShape(3.dp)).background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.18f)))
                        }
                    }
                }
                Part(ShapePart.SEARCH_BUTTON, Modifier.align(Alignment.BottomEnd).size(26.dp)) {
                    Icon(androidx.compose.material.icons.Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(12.dp), tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f))
                }
                Part(ShapePart.ALPHABET_RAIL, Modifier.align(Alignment.CenterEnd).width(12.dp).fillMaxHeight(0.72f)) {
                    Text("A\nZ", fontSize = 7.sp, lineHeight = 8.sp, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                }
            }
            ShapeScreen.SEARCH -> Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Part(ShapePart.SEARCH_RESULTS, Modifier.weight(1f).height(110.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(stringResource(R.string.welcome_shape_part_search_results), fontSize = 8.sp, maxLines = 1, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f))
                        Dots(3)
                        Dots(3)
                    }
                }
                Part(ShapePart.CATEGORY_RAIL, Modifier.width(12.dp).height(110.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        repeat(4) { Part(ShapePart.RAIL_BUBBLES, Modifier.size(7.dp)) }
                    }
                }
                }
                Spacer(Modifier.weight(1f))
                // The field in its bar, which reaches to the screen's sides.
                Part(ShapePart.SEARCH_PANEL, Modifier.fillMaxWidth().height(36.dp), free = com.bisc.flauncher.ui.home.dock.FreeEdge.TOP) {
                    Part(ShapePart.SEARCH_BAR, Modifier.fillMaxWidth().padding(horizontal = 4.dp).height(24.dp), stringResource(R.string.welcome_mock_search))
                }
                // The keyboard, with the strip above it.
                Column(Modifier.fillMaxWidth()) {
                    Part(ShapePart.KEYBOARD_STRIP, Modifier.fillMaxWidth().height(10.dp))
                    Box(Modifier.fillMaxWidth().height(54.dp).background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f)))
                }
            }
            // The page while searching: the field on top, a category's apps, the bar beside them.
            ShapeScreen.CATEGORIES -> Column(Modifier.fillMaxSize().padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Part(ShapePart.CATEGORY_FIELD, Modifier.fillMaxWidth().height(20.dp), stringResource(R.string.welcome_mock_search))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Part(ShapePart.CATEGORY_CARDS, Modifier.weight(1f).height(130.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp), horizontalAlignment = Alignment.CenterHorizontally) { Dots(4); Dots(4); Dots(4) }
                    }
                    Part(ShapePart.CATEGORY_CHIPS, Modifier.width(12.dp).height(110.dp).align(Alignment.CenterVertically)) {
                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            repeat(4) { Box(Modifier.size(6.dp).clip(androidx.compose.foundation.shape.CircleShape).background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f))) }
                        }
                    }
                }
            }
            ShapeScreen.MENU -> Column(Modifier.fillMaxSize().padding(top = 40.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(Modifier.size(22.dp).clip(RoundedCornerShape(7.dp)).background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)))
                Part(ShapePart.MENUS, Modifier.fillMaxWidth(0.85f).height(78.dp)) {
                    val ink = looks?.get(ShapePart.MENUS)?.let { com.bisc.flauncher.ui.home.dock.resolveElementColors(it).contentColor } ?: MaterialTheme.colorScheme.onSurface
                    Column(Modifier.fillMaxWidth().padding(horizontal = 10.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                        listOf(44.dp, 56.dp, 36.dp).forEach { w -> Box(Modifier.width(w).height(5.dp).clip(RoundedCornerShape(3.dp)).background(ink.copy(alpha = 0.45f))) }
                    }
                }
            }
            ShapeScreen.FOLDER -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                // The folder card itself is the part; apps inside are plain icons.
                Part(ShapePart.FOLDERS, Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.fillMaxWidth().padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Part(ShapePart.WIDGETS, Modifier.fillMaxWidth().height(40.dp), stringResource(R.string.welcome_shape_part_widgets))
                        repeat(2) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                repeat(3) {
                                    Box(Modifier.weight(1f).aspectRatio(1f).clip(RoundedCornerShape(6.dp)).background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.18f)))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** The kind of surface a part is for a design's effects, as the real one is drawn. */
internal fun ShapePart.effectTarget(): String = when (this) {
    ShapePart.DOCK -> "dock"
    ShapePart.PANEL, ShapePart.SEARCH_PANEL -> "panel"
    ShapePart.WIDGETS, ShapePart.ELEMENT_BOXES, ShapePart.CATEGORY_CARDS -> "widgets"
    ShapePart.FOLDERS -> "folders"
    ShapePart.SEARCH_BAR, ShapePart.CATEGORY_FIELD -> "search"
    ShapePart.SEARCH_RESULTS -> "cards"
    ShapePart.ALPHABET_RAIL, ShapePart.CATEGORY_RAIL, ShapePart.CATEGORY_CHIPS -> "rail"
    ShapePart.MENUS -> "menus"
    ShapePart.WIDGET_ARROWS, ShapePart.SEARCH_BUTTON, ShapePart.HEADER_LETTERS, ShapePart.RAIL_BUBBLES, ShapePart.KEYBOARD_STRIP -> "buttons"
}
