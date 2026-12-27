package com.bisc.flauncher.ui.home.search

import com.bisc.flauncher.ui.home.notificationDot
import com.bisc.flauncher.ui.home.iconEffect
import com.bisc.flauncher.ui.stackElement
import com.bisc.flauncher.ui.forAppName
import com.bisc.flauncher.ui.home.rememberAppIcon
import android.content.ComponentName
import androidx.compose.foundation.Image
import androidx.compose.foundation.combinedClickable
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.automirrored.filled.Shortcut
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.height
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bisc.flauncher.R
import com.bisc.flauncher.data.model.AppInfo
import com.bisc.flauncher.data.model.ContactInfo
import com.bisc.flauncher.data.model.ElementAppearance
import com.bisc.flauncher.data.model.PinnedShortcut
import com.bisc.flauncher.data.model.PinnedWebsite
import com.bisc.flauncher.data.model.SearchCategory
import com.bisc.flauncher.data.model.SettingsShortcut
import com.bisc.flauncher.data.model.face
import com.bisc.flauncher.ui.home.dock.DockPanelSurface
import com.bisc.flauncher.ui.theme.noRippleClickable
import androidx.compose.ui.res.stringResource

private const val APP_GRID_COLUMNS = 4
private const val APP_GRID_COLLAPSED_ROWS = 2
private const val APP_GRID_MAX_COLUMNS = 10
private val APP_TILE_MIN_WIDTH = 96.dp
private const val SECTION_COLLAPSED_LIMIT = 3
/** Between the cards, and between the field and the first card. */
internal val SEARCH_CARD_GAP = 10.dp
private val CARD_GAP = SEARCH_CARD_GAP
/** As sections, a heading needs more room above it than a card, to the field and to the box before. */
private val SECTION_GAP = 24.dp

/** Search results, one rounded card per category (Quick-Search-style), stacked with a small gap. */
@Composable
fun SearchResultsColumn(
    query: String,
    calculatorResult: String?,
    converterResult: String?,
    appResults: List<AppInfo>,
    contactResults: List<ContactInfo>,
    settingsResults: List<SettingsShortcut>,
    launcherSettingsResults: List<com.bisc.flauncher.data.model.LauncherSettingsTarget>,
    websiteResults: List<PinnedWebsite>,
    shortcutResults: List<com.bisc.flauncher.data.model.ShortcutResult>,
    modifier: Modifier = Modifier,
    folderResults: List<com.bisc.flauncher.data.model.Folder> = emptyList(),
    mapTargetResults: List<com.bisc.flauncher.data.model.SavedMapTarget> = emptyList(),
    /** Categories found by name, each with its apps. */
    categoryResults: List<CategoryHit> = emptyList(),
    onCategoryClick: (com.bisc.flauncher.data.model.Category) -> Unit = {},
    /** Action buttons found by name; a tap does what the button does. */
    actionResults: List<com.bisc.flauncher.data.model.ActionButton> = emptyList(),
    onActionClick: (com.bisc.flauncher.data.model.ActionButton) -> Unit = {},
    /** Widgets found by kind or place; a tap goes to where the widget lies. */
    widgetResults: List<WidgetHit> = emptyList(),
    onWidgetClick: (WidgetHit) -> Unit = {},
    contactsPermissionGranted: Boolean,
    order: List<SearchCategory>,
    active: Set<SearchCategory>,
    webChoices: List<CommandChoice>,
    aiChoices: List<CommandChoice>,
    cardAppearance: ElementAppearance,
    categoryColors: Map<SearchCategory, Int?>,
    loadIcon: (ComponentName) -> ImageBitmap?,
    onAppClick: (AppInfo) -> Unit,
    onContactClick: (ContactInfo) -> Unit,
    onSettingsShortcutClick: (SettingsShortcut) -> Unit,
    onLauncherSettingsClick: (com.bisc.flauncher.data.model.LauncherSettingsTarget) -> Unit,
    onFolderClick: (com.bisc.flauncher.data.model.Folder) -> Unit = {},
    onMapTargetClick: (com.bisc.flauncher.data.model.SavedMapTarget) -> Unit = {},
    onWebsiteClick: (PinnedWebsite) -> Unit,
    onShortcutClick: (PinnedShortcut) -> Unit,
    onWebCommand: (String) -> Unit,
    onMapsCommand: () -> Unit,
    onAiCommand: (String) -> Unit,
    onCalculatorResultClick: (String) -> Unit,
    /** Card corner roundness, 0-100% of [SearchDimens.cornerRadius]; null = fully rounded. */
    cardCornerRadiusPercent: Int? = null,
    /** Off = the same fine side margin every other element keeps. */
    edgeToEdge: Boolean = false,
    listState: androidx.compose.foundation.lazy.LazyListState = rememberLazyListState(),
    /** Favorites to show as their own card; empty = no card. */
    favoriteApps: List<AppInfo> = emptyList(),
    favoriteIds: Set<String> = emptySet(),
    onToggleFavorite: (AppInfo) -> Unit = {},
    /** The category picked in the rail: its card stays as it is, the others are greyed out. */
    focus: SearchCategory? = null,
    onClearFocus: () -> Unit = {},
    /** Each category with a card, and the position of its card in the list. */
    onCardsChange: (Map<SearchCategory, Int>) -> Unit = {},
    /** How far the card at a position has arrived while the search opens, 0 to 1. */
    arrival: (Int) -> Float = { 1f },
    /** Sections instead of cards: a heading over each, apps in a box, everything else as plain rows. */
    sections: Boolean = false,
    /** Apps as rows instead of tiles, in [appRowLook]. */
    appsAsList: Boolean = false,
    appRowLook: com.bisc.flauncher.data.model.AppRowLook = com.bisc.flauncher.data.model.AppRowLook()
) {
    val sideMargin = if (edgeToEdge) 0.dp else com.bisc.flauncher.ui.home.dock.DockDimens.horizontalMargin
    val cardShape = RoundedCornerShape(SearchDimens.cornerRadius * ((cardCornerRadiusPercent ?: 100).coerceIn(0, 100) / 100f))
    var expandedCategories by remember(query) { mutableStateOf(emptySet<SearchCategory>()) }
    fun isExpanded(category: SearchCategory) = category in expandedCategories
    fun toggleExpanded(category: SearchCategory) {
        expandedCategories = if (isExpanded(category)) expandedCategories - category else expandedCategories + category
    }

    val shownAppResults = if (SearchCategory.APPS in active) appResults else emptyList()
    val shownContactResults = if (SearchCategory.CONTACTS in active && contactsPermissionGranted) contactResults else emptyList()
    val shownSettingsResults = if (SearchCategory.SETTINGS in active) settingsResults else emptyList()
    val shownLauncherSettingsResults = if (SearchCategory.LAUNCHER_SETTINGS in active) launcherSettingsResults else emptyList()
    val shownWebsiteResults = if (SearchCategory.WEBSITES in active) websiteResults else emptyList()
    val shownShortcutResults = if (SearchCategory.SHORTCUTS in active) shortcutResults else emptyList()
    val shownFolderResults = if (SearchCategory.FOLDERS in active) folderResults else emptyList()
    val shownMapTargetResults = if (SearchCategory.PLACES in active) mapTargetResults else emptyList()
    val shownCategoryResults = if (SearchCategory.LABELS in active) categoryResults else emptyList()
    val shownActionResults = if (SearchCategory.ACTIONS in active) actionResults else emptyList()
    val shownWidgetResults = if (SearchCategory.WIDGETS in active) widgetResults else emptyList()
    val showWeb = SearchCategory.WEB in active && webChoices.isNotEmpty() && query.isNotBlank()
    val showMaps = SearchCategory.PLACES in active && query.isNotBlank()
    val showAi = SearchCategory.AI in active && aiChoices.isNotEmpty() && query.isNotBlank()
    val hasDirectResults = shownAppResults.isNotEmpty() || shownContactResults.isNotEmpty() || shownSettingsResults.isNotEmpty() ||
        shownLauncherSettingsResults.isNotEmpty() ||
        shownWebsiteResults.isNotEmpty() || shownShortcutResults.isNotEmpty() ||
        shownFolderResults.isNotEmpty() || shownMapTargetResults.isNotEmpty() || shownCategoryResults.isNotEmpty() ||
        shownActionResults.isNotEmpty() || shownWidgetResults.isNotEmpty()

    fun categoryColor(category: SearchCategory): Color = categoryColors[category]?.let { Color(it) } ?: category.defaultColor

    // Where each category's card sits in the list, worked out the same way the list below is built,
    // so the rail can jump to it.
    val cards = buildMap {
        var index = 0
        if (calculatorResult != null) index++
        if (converterResult != null) index++
        order.forEach { category ->
            val count = when (category) {
                SearchCategory.FAVORITES -> if (favoriteApps.isNotEmpty()) 1 else 0
                SearchCategory.APPS -> if (shownAppResults.isNotEmpty()) 1 else 0
                SearchCategory.FOLDERS -> if (shownFolderResults.isNotEmpty()) 1 else 0
                SearchCategory.CONTACTS -> if (shownContactResults.isNotEmpty()) 1 else 0
                SearchCategory.SETTINGS -> if (shownSettingsResults.isNotEmpty()) 1 else 0
                SearchCategory.WEBSITES -> if (shownWebsiteResults.isNotEmpty()) 1 else 0
                SearchCategory.PLACES -> if (shownMapTargetResults.isNotEmpty() || showMaps) 1 else 0
                SearchCategory.SHORTCUTS -> if (shownShortcutResults.isNotEmpty()) 1 else 0
                SearchCategory.ACTIONS -> if (shownActionResults.isNotEmpty()) 1 else 0
                SearchCategory.WIDGETS -> if (shownWidgetResults.isNotEmpty()) 1 else 0
                SearchCategory.LABELS -> if (shownCategoryResults.isNotEmpty()) 1 else 0
                SearchCategory.LAUNCHER_SETTINGS -> if (shownLauncherSettingsResults.isNotEmpty()) 1 else 0
                SearchCategory.WEB -> if (showWeb) 1 else 0
                SearchCategory.AI -> if (showAi) 1 else 0
            }
            if (count > 0) put(category, index)
            index += count
        }
    }
    // Scrolling by hand ends the focus on one category.
    androidx.compose.runtime.LaunchedEffect(listState) {
        listState.interactionSource.interactions.collect { if (it is androidx.compose.foundation.interaction.DragInteraction.Start) onClearFocus() }
    }
    fun dimmed(category: SearchCategory) = focus != null && focus != category

    CompositionLocalProvider(LocalResultCardShape provides cardShape, LocalCardArrival provides arrival, LocalResultSections provides sections, LocalAppsAsList provides appsAsList, com.bisc.flauncher.ui.home.LocalAppRowLook provides appRowLook) {
    BoxWithConstraints(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        // Same edge fades as the app list: cards fade out toward the keyboard while there's more to
        // scroll, and toward the input bar once scrolled away from the top.
        val fadeStart = (1f - FADE_TRANSITION_DISTANCE / maxHeight).coerceIn(0f, 1f)
        val canScrollFurther by remember { derivedStateOf { listState.canScrollForward } }
        val topFadePx = with(LocalDensity.current) { TOP_FADE_HEIGHT.toPx() }
        // Fine side margin (or edge to edge); the gap to the input bar equals the gap between cards.
        androidx.compose.runtime.LaunchedEffect(cards) { onCardsChange(cards) }
        val cardList = CardList().apply {
            if (calculatorResult != null) {
                add(null) {
                    ResultCard(cardAppearance, order = 0, dimmed = focus != null, onUndim = onClearFocus) {
                        CalculatorResultRow(expression = query, result = calculatorResult, onClick = { onCalculatorResultClick(calculatorResult) })
                    }
                }
            }
            if (converterResult != null) {
                add(null) {
                    ResultCard(cardAppearance, order = if (calculatorResult != null) 1 else 0, dimmed = focus != null, onUndim = onClearFocus) {
                        CalculatorResultRow(expression = query, result = converterResult, onClick = {})
                    }
                }
            }

            order.forEach { category ->
                when (category) {
                    SearchCategory.FAVORITES -> if (favoriteApps.isNotEmpty()) {
                        add(category.name) {
                            ResultCard(cardAppearance, order = cards[category] ?: 0, dimmed = dimmed(category), onUndim = onClearFocus, title = stringResource(R.string.search_section_favorites), titleColor = categoryColor(category)) {
                                AppTileGrid(
                                    apps = favoriteApps,
                                    expanded = true,
                                    loadIcon = loadIcon,
                                    onAppClick = onAppClick,
                                    onToggleExpand = {},
                                    favoriteIds = favoriteIds,
                                    onToggleFavorite = onToggleFavorite
                                )
                            }
                        }
                    }
                    SearchCategory.APPS -> if (shownAppResults.isNotEmpty()) {
                        add(category.name) {
                            ResultCard(cardAppearance, order = cards[category] ?: 0, dimmed = dimmed(category), onUndim = onClearFocus, title = stringResource(R.string.search_section_apps), titleColor = categoryColor(category)) {
                                AppTileGrid(
                                    apps = shownAppResults,
                                    expanded = isExpanded(category),
                                    loadIcon = loadIcon,
                                    onAppClick = onAppClick,
                                    onToggleExpand = { toggleExpanded(category) },
                                    favoriteIds = favoriteIds,
                                    onToggleFavorite = onToggleFavorite
                                )
                            }
                        }
                    }
                    SearchCategory.FOLDERS -> sectionCard(cards[category] ?: 0, dimmed(category), onClearFocus, category, shownFolderResults, categoryColor(category), cardAppearance, isExpanded(category), { toggleExpanded(category) }) { folder ->
                        ResultRow(leading = { FolderResultIcon(folder, categoryColor(category)) }, title = folder.name, onClick = { onFolderClick(folder) })
                    }
                    SearchCategory.CONTACTS -> sectionCard(cards[category] ?: 0, dimmed(category), onClearFocus, category, shownContactResults, categoryColor(category), cardAppearance, isExpanded(category), { toggleExpanded(category) }) { contact ->
                        ResultRow(
                            leading = { Icon(Icons.Filled.Person, contentDescription = null, modifier = Modifier.size(28.dp), tint = categoryColor(category)) },
                            title = contact.displayName,
                            subtitle = contact.email?.takeIf { contact.matchedByEmail },
                            onClick = { onContactClick(contact) }
                        )
                    }
                    SearchCategory.SETTINGS -> sectionCard(cards[category] ?: 0, dimmed(category), onClearFocus, category, shownSettingsResults, categoryColor(category), cardAppearance, isExpanded(category), { toggleExpanded(category) }) { shortcut ->
                        ResultRow(leading = { Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(28.dp), tint = categoryColor(category)) }, title = stringResource(shortcut.labelRes), onClick = { onSettingsShortcutClick(shortcut) })
                    }
                    SearchCategory.WEBSITES -> sectionCard(cards[category] ?: 0, dimmed(category), onClearFocus, category, shownWebsiteResults, categoryColor(category), cardAppearance, isExpanded(category), { toggleExpanded(category) }) { website ->
                        ResultRow(leading = { Icon(Icons.Filled.Bookmark, contentDescription = null, modifier = Modifier.size(28.dp), tint = categoryColor(category)) }, title = website.label, onClick = { onWebsiteClick(website) })
                    }
                    // The saved places and, below them, the search on the map: one section.
                    SearchCategory.PLACES -> sectionCard(
                        cards[category] ?: 0, dimmed(category), onClearFocus, category, shownMapTargetResults, categoryColor(category), cardAppearance, isExpanded(category), { toggleExpanded(category) },
                        extra = if (showMaps) { { CommandRow(icon = Icons.Filled.Place, color = categoryColor(category), text = stringResource(R.string.search_command_maps, query), prominent = false, onClick = onMapsCommand) } } else null
                    ) { target ->
                        ResultRow(
                            leading = { Icon(Icons.Filled.Place, contentDescription = null, modifier = Modifier.size(28.dp), tint = categoryColor(category)) },
                            title = target.label,
                            subtitle = target.address.takeIf { it.isNotBlank() },
                            onClick = { onMapTargetClick(target) }
                        )
                    }
                    SearchCategory.SHORTCUTS -> sectionCard(cards[category] ?: 0, dimmed(category), onClearFocus, category, shownShortcutResults, categoryColor(category), cardAppearance, isExpanded(category), { toggleExpanded(category) }) { result ->
                        ResultRow(
                            leading = { Icon(Icons.AutoMirrored.Filled.Shortcut, contentDescription = null, modifier = Modifier.size(28.dp), tint = categoryColor(category)) },
                            title = result.shortcut.label,
                            subtitle = result.appLabel.takeIf { it.isNotBlank() },
                            onClick = { onShortcutClick(result.shortcut) }
                        )
                    }
                    SearchCategory.ACTIONS -> sectionCard(cards[category] ?: 0, dimmed(category), onClearFocus, category, shownActionResults, categoryColor(category), cardAppearance, isExpanded(category), { toggleExpanded(category) }) { button ->
                        val symbol = com.bisc.flauncher.ui.home.PictogramCatalog.iconFor(button.face().symbol ?: button.iconKey)
                            ?: com.bisc.flauncher.ui.home.actionButtonDefaultIcon(button.actionType)
                        ResultRow(
                            leading = { Icon(symbol, contentDescription = null, modifier = Modifier.size(28.dp), tint = categoryColor(category)) },
                            title = button.label,
                            onClick = { onActionClick(button) }
                        )
                    }
                    SearchCategory.WIDGETS -> sectionCard(cards[category] ?: 0, dimmed(category), onClearFocus, category, shownWidgetResults, categoryColor(category), cardAppearance, isExpanded(category), { toggleExpanded(category) }) { hit ->
                        ResultRow(
                            leading = { Icon(hit.icon, contentDescription = null, modifier = Modifier.size(28.dp), tint = categoryColor(category)) },
                            title = hit.title,
                            subtitle = hit.where,
                            onClick = { onWidgetClick(hit) }
                        )
                    }
                    SearchCategory.LABELS -> if (shownCategoryResults.isNotEmpty()) {
                        add(category.name) {
                            ResultCard(cardAppearance, order = cards[category] ?: 0, dimmed = dimmed(category), onUndim = onClearFocus, title = stringResource(R.string.settings_pages_categories), titleColor = categoryColor(category)) {
                                shownCategoryResults.forEach { hit ->
                                    CategoryHitRow(hit, categoryColor(category), onClick = { onCategoryClick(hit.category) })
                                    if (hit.apps.isNotEmpty()) {
                                        AppTileGrid(
                                            apps = hit.apps,
                                            expanded = isExpanded(category),
                                            loadIcon = loadIcon,
                                            onAppClick = onAppClick,
                                            onToggleExpand = { toggleExpanded(category) },
                                            favoriteIds = favoriteIds,
                                            onToggleFavorite = onToggleFavorite
                                        )
                                    }
                                }
                            }
                        }
                    }
                    SearchCategory.LAUNCHER_SETTINGS -> sectionCard(cards[category] ?: 0, dimmed(category), onClearFocus, category, shownLauncherSettingsResults, categoryColor(category), cardAppearance, isExpanded(category), { toggleExpanded(category) }) { target ->
                        ResultRow(leading = { Icon(category.shownIcon(), contentDescription = null, modifier = Modifier.size(28.dp), tint = categoryColor(category)) }, title = stringResource(target.labelRes), onClick = { onLauncherSettingsClick(target) })
                    }
                    SearchCategory.WEB -> if (showWeb) {
                        add(category.name) {
                            ResultCard(cardAppearance, order = cards[category] ?: 0, dimmed = dimmed(category), onUndim = onClearFocus, title = stringResource(R.string.search_filter_web), titleColor = categoryColor(category)) {
                                val withEngine = stringResource(R.string.search_command_web_with)
                                CommandChoicesContent(webChoices, text = { withEngine.format(query, it.label) }, tint = categoryColor(category), prominent = !hasDirectResults, onRun = onWebCommand)
                            }
                        }
                    }
                    SearchCategory.AI -> if (showAi) {
                        add(category.name) {
                            ResultCard(cardAppearance, order = cards[category] ?: 0, dimmed = dimmed(category), onUndim = onClearFocus, title = stringResource(R.string.search_filter_ai), titleColor = categoryColor(category)) {
                                val askApp = stringResource(R.string.search_command_ai)
                                CommandChoicesContent(aiChoices, text = { askApp.format(it.label, query) }, tint = categoryColor(category), prominent = !hasDirectResults && !showWeb, onRun = onAiCommand)
                            }
                        }
                    }
                }
            }
        }
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .then(if (canScrollFurther) Modifier.fadeBackgroundToBottom(fadeStart, 1f) else Modifier)
                .fadeListTop(TOP_FADE_HEIGHT) {
                    if (listState.firstVisibleItemIndex > 0) 1f else (listState.firstVisibleItemScrollOffset / topFadePx).coerceIn(0f, 1f)
                },
            contentPadding = PaddingValues(
                start = sideMargin, end = sideMargin, top = if (sections) SECTION_GAP else CARD_GAP, bottom = CARD_GAP
            ),
            verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(if (sections) SECTION_GAP else CARD_GAP)
        ) {
            cardList.entries.forEach { (key, content) -> item(key = key) { content() } }
        }
    }
    }
}

/** The cards in their order, each with its list key. */
private class CardList {
    val entries = mutableListOf<Pair<Any?, @Composable () -> Unit>>()
    fun add(key: Any?, content: @Composable () -> Unit) { entries += key to content }
}

/** One category's section as its own card: title + up to [SECTION_COLLAPSED_LIMIT] rows + a "More" toggle. */
private fun <T> CardList.sectionCard(
    order: Int,
    dimmed: Boolean,
    onUndim: () -> Unit,
    category: SearchCategory,
    results: List<T>,
    color: Color,
    cardAppearance: ElementAppearance,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    /** A row after the results, like the search on the map; with it the section shows even without results. */
    extra: (@Composable () -> Unit)? = null,
    row: @Composable (T) -> Unit
) {
    if (results.isEmpty() && extra == null) return
    add(category.name) {
        ResultCard(cardAppearance, order = order, dimmed = dimmed, onUndim = onUndim, title = stringResource(category.sectionTitleRes), titleColor = color) {
            val shown = if (expanded || results.size <= SECTION_COLLAPSED_LIMIT) results else results.take(SECTION_COLLAPSED_LIMIT)
            val lines = LocalResultSections.current
            shown.forEachIndexed { i, item ->
                if (i > 0 && lines) RowDivider()
                row(item)
            }
            if (extra != null) {
                if (shown.isNotEmpty() && lines) RowDivider()
                extra()
            }
            if (results.size > SECTION_COLLAPSED_LIMIT) {
                TextButton(onClick = onToggleExpand) {
                    Text(stringResource(if (expanded) R.string.search_show_less else R.string.search_show_all))
                }
            }
        }
    }
}

private val SearchCategory.sectionTitleRes: Int
    get() = when (this) {
        SearchCategory.APPS -> R.string.search_section_apps
        SearchCategory.FOLDERS -> R.string.search_section_folders
        SearchCategory.CONTACTS -> R.string.search_section_contacts
        SearchCategory.SETTINGS -> R.string.search_section_settings
        SearchCategory.WEBSITES -> R.string.search_section_websites
        SearchCategory.PLACES -> R.string.search_section_places
        SearchCategory.SHORTCUTS -> R.string.search_section_shortcuts
        SearchCategory.ACTIONS -> R.string.search_section_actions
        SearchCategory.WIDGETS -> R.string.search_section_widgets
        SearchCategory.LABELS -> R.string.settings_pages_categories
        SearchCategory.LAUNCHER_SETTINGS -> R.string.search_section_launcher_settings
        SearchCategory.WEB -> R.string.search_section_apps
        SearchCategory.AI -> R.string.search_section_apps
        SearchCategory.FAVORITES -> R.string.search_section_favorites
    }

/** How far a card at a position has arrived while the search opens; see [SearchResultsColumn]. */
private val LocalCardArrival = staticCompositionLocalOf<(Int) -> Float> { { 1f } }

/** Every card's shape, provided once by [SearchResultsColumn] instead of threaded through each call. */
private val LocalResultCardShape = staticCompositionLocalOf { RoundedCornerShape(SearchDimens.cornerRadius) }

/** Set by [SearchResultsColumn]: sections instead of cards. */
private val LocalResultSections = staticCompositionLocalOf { false }

/** Set by [SearchResultsColumn]: apps as rows instead of tiles. */
private val LocalAppsAsList = staticCompositionLocalOf { false }

/** One result card. [dimmed] greys it out while another category is picked in the rail; a tap on
 *  it then only ends that, it doesn't open anything. As sections, [title] stands above the box
 *  with a line below. */
@Composable
private fun ResultCard(
    appearance: ElementAppearance,
    order: Int = 0,
    dimmed: Boolean = false,
    onUndim: () -> Unit = {},
    title: String? = null,
    titleColor: Color = Color.Unspecified,
    content: @Composable () -> Unit
) {
    val alpha by androidx.compose.animation.core.animateFloatAsState(if (dimmed) 0.3f else 1f, label = "cardDim")
    val arrival = LocalCardArrival.current
    val rise = with(LocalDensity.current) { 18.dp.toPx() }
    val sections = LocalResultSections.current
    val arriving = Modifier.fillMaxWidth().stackElement("results", rank = order).graphicsLayer {
        val p = arrival(order)
        // Fades without a layer of its own, so a 3D shadow below the card shows from the start.
        compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.ModulateAlpha
        this.alpha = alpha * p
        translationY = (1f - p) * rise
    }
    if (!sections) {
        DockPanelSurface(appearance = appearance, shape = LocalResultCardShape.current, effectTarget = "cards", modifier = arriving) {
            Box {
                Column(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                    if (title != null) SectionTitle(title, titleColor)
                    content()
                }
                if (dimmed) Box(Modifier.matchParentSize().noRippleClickable(onClick = onUndim))
            }
        }
        return
    }
    Box(arriving) {
        Column(Modifier.fillMaxWidth()) {
            if (title != null) SectionHeading(title)
            DockPanelSurface(appearance = appearance, shape = LocalResultCardShape.current, effectTarget = "cards", modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) { content() }
            }
        }
        if (dimmed) Box(Modifier.matchParentSize().noRippleClickable(onClick = onUndim))
    }
}

/** A section's heading over its results, with a fine line below. */
@Composable
private fun SectionHeading(text: String) {
    val ink = androidx.compose.material3.LocalContentColor.current
    Column(Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, bottom = 8.dp)) {
        Text(text, style = MaterialTheme.typography.titleMedium, color = ink, modifier = Modifier.padding(bottom = 8.dp))
        Box(Modifier.fillMaxWidth().height(1.dp).background(ink.copy(alpha = 0.2f)))
    }
}

/** The fine line between two rows of a section, from where the text starts. */
@Composable
private fun RowDivider() {
    val ink = androidx.compose.material3.LocalContentColor.current
    Box(Modifier.fillMaxWidth().padding(start = 60.dp).height(if (com.bisc.flauncher.ui.AccessibilityMode.on) 1.5.dp else 1.dp).background(ink.copy(alpha = if (com.bisc.flauncher.ui.AccessibilityMode.on) 0.6f else 0.15f)))
}

@Composable
private fun SectionTitle(text: String, color: Color) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = color,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 4.dp)
    )
}

@Composable
private fun AppTileGrid(
    apps: List<AppInfo>,
    expanded: Boolean,
    loadIcon: (ComponentName) -> ImageBitmap?,
    onAppClick: (AppInfo) -> Unit,
    onToggleExpand: () -> Unit,
    favoriteIds: Set<String> = emptySet(),
    onToggleFavorite: (AppInfo) -> Unit = {}
) {
    if (LocalAppsAsList.current) {
        // As rows: a few, the rest behind "Show all", like the other sections.
        val shown = if (expanded || apps.size <= SECTION_COLLAPSED_LIMIT) apps else apps.take(SECTION_COLLAPSED_LIMIT)
        Column(Modifier.fillMaxWidth()) {
            shown.forEachIndexed { i, app ->
                AppBrowseRow(app, loadIcon, com.bisc.flauncher.data.settings.Handedness.RIGHT, 16.dp, 40.dp, lineBelow = i < shown.lastIndex) { onAppClick(app) }
            }
            if (apps.size > SECTION_COLLAPSED_LIMIT) {
                TextButton(onClick = onToggleExpand) {
                    Text(stringResource(if (expanded) R.string.search_show_less else R.string.search_show_all))
                }
            }
        }
        return
    }
    // Four on a phone; a wide card (tablet) fits more side by side.
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
    val columns = (maxWidth / APP_TILE_MIN_WIDTH).toInt().coerceIn(APP_GRID_COLUMNS, APP_GRID_MAX_COLUMNS)
    val collapsedLimit = columns * APP_GRID_COLLAPSED_ROWS
    val shown = if (expanded || apps.size <= collapsedLimit) apps else apps.take(collapsedLimit)

    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp)) {
        shown.chunked(columns).forEach { rowApps ->
            Row(modifier = Modifier.fillMaxWidth()) {
                rowApps.forEach { app ->
                    val bitmap = rememberAppIcon(app.componentName, loadIcon)
                    val menu = com.bisc.flauncher.ui.home.rememberAppMenu(app.componentName, app.label)
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .combinedClickable(
                                interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                                indication = null,
                                onClick = { onAppClick(app) },
                                onLongClick = menu?.open
                            )
                            .padding(vertical = 6.dp, horizontal = 3.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        menu?.Menu?.invoke()
                        if (bitmap != null) {
                            Image(bitmap = bitmap, contentDescription = null, modifier = Modifier.size(48.dp * (com.bisc.flauncher.ui.home.LocalIconSizeResolver.current?.invoke(app.componentName.flattenToString()) ?: 1f)).notificationDot(app.componentName.packageName).iconEffect(bitmap))
                        } else {
                            Spacer(Modifier.size(48.dp))
                        }
                        Text(
                            text = app.label,
                            style = MaterialTheme.typography.labelSmall.forAppName(),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
                repeat(columns - rowApps.size) { Spacer(Modifier.weight(1f)) }
            }
        }
        if (apps.size > collapsedLimit) {
            TextButton(onClick = onToggleExpand) {
                Text(
                    stringResource(
                        if (expanded) R.string.search_show_less else R.string.search_show_all
                    )
                )
            }
        }
    }
    }
}

@Composable
private fun ResultRow(leading: @Composable () -> Unit, title: String, onClick: () -> Unit, subtitle: String? = null) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .noRippleClickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        leading()
        Column(modifier = Modifier.padding(start = 16.dp)) {
            Text(title)
            if (subtitle != null) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun CalculatorResultRow(expression: String, result: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .noRippleClickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = expression.trim(),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = "= $result",
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(start = 12.dp)
        )
    }
}

@Composable
private fun CommandRow(icon: ImageVector, color: Color, text: String, prominent: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .noRippleClickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.size(36.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = color)
        }
        Text(
            text = text,
            style = if (prominent) MaterialTheme.typography.bodyLarge else MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f).padding(horizontal = 12.dp)
        )
        Icon(
            Icons.AutoMirrored.Filled.ArrowForward,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** A category found by name: the category and its apps, the apps shown as tiles. */
data class CategoryHit(val category: com.bisc.flauncher.data.model.Category, val count: Int, val apps: List<AppInfo>)

/** A widget the search found: what it is, where it lies, and where a tap goes: its page
 *  ([pageId]), its folder ([folderId]), or the Panel ([panel], opened on [pageId]). */
data class WidgetHit(
    val key: String,
    val title: String,
    val where: String,
    val icon: ImageVector,
    val pageId: Long? = null,
    val folderId: Long? = null,
    val panel: Boolean = false
)

/** A found category like a found folder: its symbol in the color of the Categories results, its
 *  name and how much is in it; a tap opens it on the Categories page. */
@Composable
private fun CategoryHitRow(hit: CategoryHit, color: Color, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .noRippleClickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        com.bisc.flauncher.ui.home.CategorySymbol(hit.category, 28.dp, color)
        Text(hit.category.name, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(start = 16.dp))
        Text(hit.count.toString(), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 12.dp, end = 8.dp))
    }
}

/** A found folder's own symbol, as on the home screen; a plain folder when that is switched off. */
@Composable
private fun FolderResultIcon(folder: com.bisc.flauncher.data.model.Folder, tint: androidx.compose.ui.graphics.Color) {
    val home: com.bisc.flauncher.ui.home.HomeViewModel = androidx.hilt.navigation.compose.hiltViewModel()
    val own by home.folderIconsInSearch.collectAsState()
    if (own) {
        val items by home.folderItemsByFolder.collectAsState()
        com.bisc.flauncher.ui.home.FolderIcon(folder = folder, previewItems = items[folder.id].orEmpty(), modifier = Modifier.size(28.dp))
    } else {
        Icon(Icons.Filled.Folder, contentDescription = null, modifier = Modifier.size(28.dp), tint = tint)
    }
}
