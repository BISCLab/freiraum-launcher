package com.bisc.freiraum.ui.home

import com.bisc.freiraum.ui.home.dock.elementFill
import com.bisc.freiraum.ui.home.dock.freeEdgeBorder
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import com.bisc.freiraum.ui.stackElement
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.Velocity
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Icon
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.automirrored.filled.Label
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.bisc.freiraum.R
import com.bisc.freiraum.data.model.CategoryMember
import com.bisc.freiraum.data.model.ElementAppearance
import com.bisc.freiraum.data.model.GridItemType
import com.bisc.freiraum.data.model.ResolvedCategory
import com.bisc.freiraum.data.model.RowEntry
import com.bisc.freiraum.ui.home.dock.resolveElementColors
import com.bisc.freiraum.ui.theme.PartCornerShape
import com.bisc.freiraum.ui.theme.designGlow
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import com.bisc.freiraum.ui.home.dock.readsDark
import androidx.compose.ui.graphics.luminance
import androidx.compose.foundation.layout.offset

/** Cells narrower than this get fewer columns. */
private val CATEGORY_CELL_MIN_WIDTH = 78.dp

/** How many members fit side by side in [width]. */
internal fun categoryColumns(width: Dp): Int = (width / CATEGORY_CELL_MIN_WIDTH).toInt().coerceIn(3, 8)

/** Members as cells, the same cells the element boxes use, [columns] side by side. */
@Composable
internal fun CategoryMemberGrid(
    members: List<CategoryMember>,
    columns: Int,
    labelColor: Color,
    iconSizeScale: Float = 1f,
    showLabels: Boolean = true,
    viewModel: HomeViewModel = hiltViewModel(),
    /** Settings only: a tap picks a member instead of opening it. */
    onPick: ((CategoryMember) -> Unit)? = null,
    picked: CategoryMember? = null
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val websites by viewModel.pinnedWebsites.collectAsState()
    val places by viewModel.savedMapTargets.collectAsState()
    val contacts by viewModel.pinnedContacts.collectAsState()
    val buttons by viewModel.actionButtons.collectAsState()
    val shown = remember(members, websites, places, contacts, buttons) {
        members.filter { m ->
            when (m.type) {
                GridItemType.ACTION_BUTTON -> buttons.any { it.id == m.payload.toLongOrNull() }
                GridItemType.WEBSITE -> websites.any { it.id == m.payload.toLongOrNull() }
                GridItemType.MAP_TARGET -> places.any { it.id == m.payload.toLongOrNull() }
                GridItemType.CONTACT -> contacts.any { it.contactId == m.payload.toLongOrNull() }
                else -> true
            }
        }
    }
    val entries = remember(shown) { shown.mapIndexed { index, m -> RowEntry(id = -(index + 1L), pageRowId = -1L, orderIndex = index, type = m.type, payload = m.payload) } }
    val pickedIndex = picked?.let { p -> shown.indexOfFirst { it.type == p.type && it.payload == p.payload } }?.takeIf { it >= 0 }
    CompositionLocalProvider(LocalAppIconLoader provides viewModel.iconLoader) {
        // The grid gives one row after the other; the column keeps them from lying on top of each
        // other wherever this is put.
        Column(Modifier.fillMaxWidth()) {
        GridEntries(
            entries = entries,
            columns = columns,
            folders = emptyList(),
            folderItemsByFolder = emptyMap(),
            savedMapTargets = places,
            pinnedWebsites = websites,
            pages = emptyList(),
            loadIcon = viewModel::loadIcon,
            loadPackIcon = viewModel::loadPackIcon,
            resolveLabel = viewModel::resolveLabel,
            onFolderClick = {},
            onShortcutClick = viewModel::launchFolderShortcut,
            onOpenPageLink = { _, _ -> },
            pinnedContacts = contacts,
            loadContactPhoto = viewModel::loadContactPhoto,
            onContactClick = { contactId ->
                contacts.find { it.contactId == contactId }?.let { contact ->
                    com.bisc.freiraum.util.openContact(
                        context,
                        com.bisc.freiraum.data.model.ContactInfo(contact.contactId, contact.lookupKey, contact.displayName, contact.photoUri)
                    )
                }
            },
            actionButtons = buttons,
            onActionButtonClick = viewModel::requestActionButton,
            showLabels = showLabels,
            labelColor = labelColor,
            iconSizeScale = iconSizeScale,
            onEditEntry = onPick?.let { pick -> { entry: RowEntry -> shown.getOrNull(entry.orderIndex)?.let(pick) } },
            selectedEntryId = pickedIndex?.let { -(it + 1L) }
        )
        }
    }
}

/** One chip: the category's symbol and name, filled with its color while chosen, outlined in the
 *  [look] otherwise. */
@Composable
internal fun CategoryChip(
    category: com.bisc.freiraum.data.model.Category,
    selected: Boolean,
    look: ElementAppearance,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    showSymbol: Boolean = true,
    showName: Boolean = true
) {
    val colors = resolveElementColors(look)
    val accent = categoryColor(category)
    val shape = androidx.compose.foundation.shape.CircleShape
    val ink = if (selected) inkOn(accent) else colors.contentColor
    Row(
        modifier = modifier
            .heightIn(min = 36.dp)
            .designGlow(shape, "buttons", colors)
            .clip(shape)
            .then(if (selected) Modifier.background(accent) else Modifier.elementFill(colors))
            .then(if (colors.showBorder && !selected) Modifier.border(colors.borderWidth, colors.borderColor, shape) else Modifier)
            .clickable(onClick = onClick)
            .padding(start = if (showName) 12.dp else 10.dp, end = if (showName) 14.dp else 10.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (showSymbol || !showName) CategoryBarSymbol(category, if (selected) ink else accent, 18.dp)
        if (showName) Text(category.name, color = ink, style = MaterialTheme.typography.labelLarge, maxLines = 1)
    }
}

/** A card in the look of the element boxes, holding one category or a choice of them. */
@Composable
internal fun CategoryCard(
    look: ElementAppearance,
    cornerRadiusPercent: Int,
    modifier: Modifier = Modifier,
    animateSize: Boolean = false,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit
) {
    val colors = resolveElementColors(look)
    val shape = PartCornerShape(cornerRadiusPercent)
    CompositionLocalProvider(LocalContentColor provides colors.contentColor) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .then(Modifier.designGlow(shape, "widgets", colors))
                .clip(shape)
                // Inside the shape: growing and shrinking clips to the card's box, which would cut
                // the 3D shadow around the round corners into hard ones.
                .then(if (animateSize) Modifier.animateContentSize() else Modifier)
                .elementFill(colors)
                .then(if (colors.showBorder) Modifier.border(colors.borderWidth, colors.borderColor, shape) else Modifier)
                .padding(12.dp)
        ) { content() }
    }
}

/** A category's symbol in the bar: its own, or the first letter of its name. */
@Composable
internal fun CategoryBarSymbol(category: com.bisc.freiraum.data.model.Category, tint: Color, size: Dp) {
    if (category.hasSymbol) {
        CategorySymbol(category, size, tint, contentDescription = category.name)
    } else {
        Box(modifier = Modifier.size(size), contentAlignment = Alignment.Center) {
            Text(
                category.name.trim().take(1).uppercase(),
                color = tint,
                fontSize = with(androidx.compose.ui.platform.LocalDensity.current) { (size * 0.8f).toSp() },
                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}

/** The page's settings as the settings replica shows them, instead of the stored ones. */
class CategoriesPagePreview(
    /** Where the Dock of categories sits: BOTTOM, TOP, LEFT or RIGHT. */
    val bar: String,
    /** A list instead of a grid; only counts beside a bar at a side. */
    val sideList: Boolean,
    /** How the list's rows look; null = as stored. */
    val rowLook: com.bisc.freiraum.data.model.AppRowLook? = null,
    val showSearch: Boolean,
    val symbols: Boolean,
    /** Room for the status bar on top. */
    val top: Dp,
    val look: com.bisc.freiraum.data.model.CategoriesPageLook? = null,
    /** The category to show; null = the first. */
    val selected: Long? = null,
    /** Categories as edited but not saved yet. */
    val shown: ((com.bisc.freiraum.data.model.Category) -> com.bisc.freiraum.data.model.Category)? = null,
    /** A stack key for the title, so the replica can point at it. */
    val titleKey: String? = null
)

/** The room around the card, the Dock's own. */
private val CATEGORY_EDGE = com.bisc.freiraum.ui.home.dock.DockDimens.horizontalMargin + 2.dp

/**
 * The categories' Dock: a background built like the Dock on Home (flush with the screen's edge, only
 * the free edge round, the system bar inside it) and in it the bar, a field like the search field
 * holding the categories' symbols. Lying at the bottom or the top, or standing at a side; spread
 * evenly while they fit, scrolling otherwise. The shown one has a short line that moves along with
 * the cards. Sliding a finger along the bar moves through the categories, the cards following it.
 */
@Composable
private fun CategoryDock(
    categories: List<ResolvedCategory>,
    pagerState: androidx.compose.foundation.pager.PagerState,
    backLook: ElementAppearance,
    backCorner: Int,
    showBack: Boolean,
    /** The bar's own look; null = automatic, like a search field in the Dock. */
    barLook: ElementAppearance?,
    barCorner: Int,
    labels: Boolean,
    bar: String,
    iconSizeScale: Float,
    /** The system bars the Dock covers, kept free inside it. */
    insets: Modifier,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val backColors = resolveElementColors(backLook)
    val pageDark = LocalSurfaceIsDark.current ?: (MaterialTheme.colorScheme.background.luminance() < 0.5f)
    val underDark = if (showBack) backLook.readsDark(pageDark) else pageDark
    val fieldColors = resolveElementColors(com.bisc.freiraum.ui.home.dock.followBase(barLook, com.bisc.freiraum.ui.home.search.automaticFieldInBar(underDark)), underDark)
    val vertical = bar == "LEFT" || bar == "RIGHT"
    val free = when (bar) {
        "TOP" -> com.bisc.freiraum.ui.home.dock.FreeEdge.BOTTOM
        "LEFT" -> com.bisc.freiraum.ui.home.dock.FreeEdge.RIGHT
        "RIGHT" -> com.bisc.freiraum.ui.home.dock.FreeEdge.LEFT
        else -> com.bisc.freiraum.ui.home.dock.FreeEdge.TOP
    }
    val radius = 28.dp * (backCorner.coerceIn(0, 100) / 100f)
    val shape = com.bisc.freiraum.ui.home.dock.freeEdgeShape(radius, free)
    val dims = com.bisc.freiraum.ui.home.dock.DockDimens
    // Small symbols in a field as high as the search field; with names a little higher.
    val icon = (if (labels) 22.dp else 26.dp) * iconSizeScale + dims.accessibilityExtra / 2
    val thickness = maxOf(if (labels) 64.dp else com.bisc.freiraum.ui.home.search.SearchBarDimens.FieldHeight, icon + if (labels) 30.dp else 16.dp)
    val freePad = dims.topPadding
    val edgePad = dims.innerVerticalPadding
    val sidePad = dims.innerHorizontalPadding
    val ends = 8.dp
    val haptics = androidx.compose.ui.platform.LocalHapticFeedback.current
    val rtl = androidx.compose.ui.platform.LocalLayoutDirection.current == androidx.compose.ui.unit.LayoutDirection.Rtl && !vertical
    // Where the cards are right now, between two while they move.
    val position = { pagerState.currentPage + pagerState.currentPageOffsetFraction }
    val current by remember(pagerState, categories.size) {
        androidx.compose.runtime.derivedStateOf { kotlin.math.round(position()).toInt().coerceIn(0, categories.lastIndex.coerceAtLeast(0)) }
    }
    val fieldShape = PartCornerShape(barCorner)

    Box(
        modifier = modifier
            .then(if (vertical) Modifier.fillMaxHeight() else Modifier.fillMaxWidth())
            .stackElement("bar_back")
            .then(
                if (showBack) Modifier
                    .designGlow(shape, "rail", backColors)
                    .then(if (backColors.showBorder) Modifier.freeEdgeBorder(backColors.borderWidth, backColors.borderColor, radius, free) else Modifier)
                    .clip(shape)
                    .elementFill(backColors)
                else Modifier
            )
            .then(insets)
            .padding(
                top = when (bar) { "TOP" -> edgePad; "LEFT", "RIGHT" -> sidePad; else -> freePad },
                bottom = when (bar) { "TOP" -> freePad; "LEFT", "RIGHT" -> sidePad; else -> edgePad },
                start = when (bar) { "LEFT" -> edgePad; "RIGHT" -> freePad; else -> sidePad },
                end = when (bar) { "LEFT" -> freePad; "RIGHT" -> edgePad; else -> sidePad }
            )
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .then(if (vertical) Modifier.fillMaxHeight().width(thickness) else Modifier.fillMaxWidth().height(thickness))
                .stackElement("chips")
                .designGlow(fieldShape, "search", fieldColors)
                .clip(fieldShape)
                .elementFill(fieldColors)
                .then(if (fieldColors.showBorder) Modifier.border(fieldColors.borderWidth, fieldColors.borderColor, fieldShape) else Modifier)
        ) {
            val density = androidx.compose.ui.platform.LocalDensity.current
            val length = (if (vertical) maxHeight else maxWidth) - ends * 2
            val slot = icon + 24.dp
            val fits = slot * categories.size <= length
            // While they fit the symbols spread out, so the finger is over the one it moves to.
            val step = if (fits) length / categories.size.coerceAtLeast(1) else slot
            val stepPx = with(density) { step.toPx() }
            val endsPx = with(density) { ends.toPx() }
            val listState = rememberLazyListState()
            if (!fits) LaunchedEffect(current) { listState.animateScrollToItem((current - 2).coerceAtLeast(0)) }
            val swipe = Modifier.pointerInput(categories.size, vertical, stepPx, fits, rtl) {
                var target = 0f
                var shown = 0
                var job: kotlinx.coroutines.Job? = null
                val last = categories.lastIndex.toFloat().coerceAtLeast(0f)
                fun under(p: androidx.compose.ui.geometry.Offset): Float {
                    val along = if (vertical) p.y else if (rtl) size.width - p.x else p.x
                    return (along - endsPx) / stepPx - 0.5f
                }
                // The cards follow the finger at once, between two as well; a tick at each category.
                fun follow(to: Float) {
                    target = to.coerceIn(0f, last)
                    val page = kotlin.math.round(target).toInt()
                    if (page != shown) {
                        shown = page
                        haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                    }
                    job?.cancel()
                    job = scope.launch { pagerState.scrollToPage(page, target - page) }
                }
                fun settle() {
                    job?.cancel()
                    job = scope.launch { pagerState.animateScrollToPage(kotlin.math.round(target).toInt()) }
                }
                val start: (androidx.compose.ui.geometry.Offset) -> Unit = { o ->
                    target = position()
                    shown = kotlin.math.round(target).toInt()
                    if (fits) follow(under(o))
                }
                val move: (androidx.compose.ui.input.pointer.PointerInputChange, Float) -> Unit = { change, delta ->
                    change.consume()
                    follow(if (fits) under(change.position) else target + (if (rtl) -delta else delta) / stepPx)
                }
                if (vertical) detectVerticalDragGestures(onDragStart = start, onDragEnd = { settle() }, onDragCancel = { settle() }) { c, d -> move(c, d) }
                else detectHorizontalDragGestures(onDragStart = start, onDragEnd = { settle() }, onDragCancel = { settle() }) { c, d -> move(c, d) }
            }

            @Composable
            fun Slot(index: Int, itemModifier: Modifier) {
                val r = categories[index]
                val accent = categoryColor(r.category)
                val chosen = index == current
                val tint by androidx.compose.animation.animateColorAsState(if (chosen) accent else fieldColors.contentColor.copy(alpha = 0.8f), label = "barTint")
                Box(
                    modifier = itemModifier.clickable(
                        interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                        indication = androidx.compose.material3.ripple(bounded = false, radius = icon / 2 + 10.dp),
                        onClick = { scope.launch { pagerState.animateScrollToPage(index) } }
                    ),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        CategoryBarSymbol(r.category, tint, icon)
                        if (labels) Text(
                            r.category.name,
                            color = tint,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.widthIn(max = (if (vertical) thickness else step) - 6.dp)
                        )
                    }
                    // The line under the shown one, carried along while the cards move.
                    if (chosen) Box(
                        Modifier
                            .align(when (bar) { "LEFT" -> Alignment.CenterStart; "RIGHT" -> Alignment.CenterEnd; else -> Alignment.BottomCenter })
                            .offset {
                                val d = ((position() - index) * stepPx).roundToInt()
                                if (vertical) androidx.compose.ui.unit.IntOffset(0, d) else androidx.compose.ui.unit.IntOffset(if (rtl) -d else d, 0)
                            }
                            .padding(start = if (bar == "LEFT") 5.dp else 0.dp, end = if (bar == "RIGHT") 5.dp else 0.dp, bottom = if (vertical) 0.dp else 5.dp)
                            .size(if (vertical) 3.dp else 16.dp, if (vertical) 16.dp else 3.dp)
                            .clip(androidx.compose.foundation.shape.CircleShape)
                            .background(accent)
                    )
                }
            }
            val along = PaddingValues(horizontal = if (vertical) 0.dp else ends, vertical = if (vertical) ends else 0.dp)
            when {
                fits && vertical -> Column(Modifier.fillMaxSize().then(swipe).padding(along)) {
                    categories.indices.forEach { Slot(it, Modifier.weight(1f).fillMaxWidth()) }
                }
                fits -> Row(Modifier.fillMaxSize().then(swipe).padding(along)) {
                    categories.indices.forEach { Slot(it, Modifier.weight(1f).fillMaxHeight()) }
                }
                vertical -> LazyColumn(state = listState, userScrollEnabled = false, modifier = Modifier.fillMaxSize().then(swipe), contentPadding = along) {
                    items(categories.size, key = { categories[it].category.id }) { Slot(it, Modifier.height(slot).fillMaxWidth()) }
                }
                else -> LazyRow(state = listState, userScrollEnabled = false, modifier = Modifier.fillMaxSize().then(swipe), contentPadding = along) {
                    items(categories.size, key = { categories[it].category.id }) { Slot(it, Modifier.width(slot).fillMaxHeight()) }
                }
            }
        }
    }
}

/**
 * Between a card that scrolls up and down and the cards sliding the same way: a swipe that scrolled
 * the apps stops at their end, only one that starts there goes on to the next category. The same
 * rule as between a page and the page map.
 */
private class CardEndConnection : NestedScrollConnection {
    private var scrolled = false
    private var holdFling = false

    override fun onPostScroll(consumed: androidx.compose.ui.geometry.Offset, available: androidx.compose.ui.geometry.Offset, source: NestedScrollSource): androidx.compose.ui.geometry.Offset {
        if (source != NestedScrollSource.UserInput) return androidx.compose.ui.geometry.Offset.Zero
        if (consumed.y != 0f) scrolled = true
        return if (scrolled) androidx.compose.ui.geometry.Offset(0f, available.y) else androidx.compose.ui.geometry.Offset.Zero
    }

    override suspend fun onPreFling(available: Velocity): Velocity {
        holdFling = scrolled
        scrolled = false
        return Velocity.Zero
    }

    override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity =
        if (holdFling) Velocity(0f, available.y) else Velocity.Zero
}

/**
 * One category in its card: the name on top with the search button at its end, the members below
 * as a grid or a list. A long press on the name opens [menu].
 */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun CategoryPageCard(
    resolved: ResolvedCategory,
    look: ElementAppearance,
    corner: Int,
    symbols: Boolean,
    showSearch: Boolean,
    asList: Boolean,
    rowLook: com.bisc.freiraum.data.model.AppRowLook,
    fillHeight: Boolean,
    /** A swipe that scrolled the apps does not go on to the next category. */
    stopAtEnd: Boolean,
    iconSizeScale: Float,
    showLabels: Boolean,
    viewModel: HomeViewModel,
    onSearch: () -> Unit,
    onMenu: (() -> Unit)?,
    menu: @Composable () -> Unit,
    titleKey: String?,
    modifier: Modifier = Modifier
) {
    val ink = resolveElementColors(look).contentColor
    val category = resolved.category
    CategoryCard(look, corner, modifier = modifier.stackElement("cards")) {
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).stackElement("header"),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .then(if (titleKey != null) Modifier.stackElement(titleKey) else Modifier)
                        .clip(androidx.compose.foundation.shape.RoundedCornerShape(12.dp))
                        .combinedClickable(enabled = onMenu != null, onClick = {}, onLongClick = { onMenu?.invoke() })
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                ) {
                    if (symbols) {
                        CategoryBarSymbol(category, categoryColor(category), 24.dp)
                        Spacer(Modifier.size(10.dp))
                    }
                    Text(category.name, color = ink, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                menu()
            }
            if (showSearch) {
                androidx.compose.material3.IconButton(onClick = onSearch, modifier = Modifier.stackElement("search_field")) {
                    com.bisc.freiraum.ui.home.search.SearchSymbolIcon(ink, contentDescription = stringResource(R.string.dock_search_hint))
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        BoxWithConstraints(
            Modifier
                .weight(1f, fill = fillHeight)
                .then(if (stopAtEnd) Modifier.nestedScroll(remember { CardEndConnection() }) else Modifier)
                .verticalScroll(androidx.compose.foundation.rememberScrollState())
        ) {
            if (resolved.members.isEmpty()) {
                Text(stringResource(R.string.categories_nothing), modifier = Modifier.padding(12.dp), color = ink)
            } else if (asList) {
                CompositionLocalProvider(LocalCellsAsRows provides true, LocalAppRowLook provides rowLook) {
                    CategoryMemberGrid(resolved.members, 1, ink, iconSizeScale * 0.75f, showLabels = true, viewModel = viewModel)
                }
            } else {
                CategoryMemberGrid(resolved.members, categoryColumns(maxWidth), ink, iconSizeScale, showLabels = showLabels, viewModel = viewModel)
            }
        }
    }
}

/**
 * The Categories page: one category at a time in a card, swiped through or picked in a Dock of
 * their symbols. The Dock lies at the bottom (the card grows up from it) or at the top (the card
 * grows down), and the cards slide sideways; or it stands at a side with the card beside it, full
 * height, as a grid or a list, and the cards slide up and down like the symbols in it.
 */
@Composable
fun HomeCategoriesPage(
    viewModel: HomeViewModel,
    hideStatusBar: Boolean,
    surfaceDark: Boolean,
    iconSizeScale: Float,
    onNavigate: (String) -> Unit,
    preview: CategoriesPagePreview? = null
) {
    val storedResolved by viewModel.resolvedCategories.collectAsState()
    val resolved = if (preview?.shown == null) storedResolved else remember(storedResolved, preview.shown) {
        storedResolved.map { it.copy(category = preview.shown.invoke(it.category)) }
    }
    val storedShown by viewModel.shownCategory.collectAsState()
    val shownId = if (preview != null) preview.selected else storedShown
    val storedBar by viewModel.categoriesBar.collectAsState()
    val storedSideList by viewModel.categoriesSideList.collectAsState()
    val storedShowSearch by viewModel.categoriesShowSearch.collectAsState()
    val bar = preview?.bar ?: storedBar
    val side = com.bisc.freiraum.data.model.categoriesBarAtSide(bar)
    val asList = com.bisc.freiraum.data.model.categoriesAsList(bar, preview?.sideList ?: storedSideList)
    val pages by viewModel.allPages.collectAsState()
    val goesOnAtEnd = pages.any { it.kind == com.bisc.freiraum.data.model.LauncherPageKind.CATEGORIES && it.edgeImmediate }
    val storedRowLook by viewModel.categoriesRowLook.collectAsState()
    val rowLook = preview?.rowLook ?: storedRowLook
    val showSearch = preview?.showSearch ?: storedShowSearch
    val symbols = preview?.symbols ?: LauncherCategories.symbolsOnPage
    val boxLook by viewModel.categoryBoxLook.collectAsState()
    val (boxAppearance, boxCorner) = boxLook
    val storedPageLook by viewModel.categoriesPartsLook.collectAsState()
    val pageLook = preview?.look ?: storedPageLook
    // Each part its own look, or the element boxes' while on automatic; the bar's background is the Dock.
    val barLook = com.bisc.freiraum.ui.home.dock.followBase(pageLook.chip, boxAppearance)
    val barCorner = pageLook.chipCorner ?: boxCorner
    val look = com.bisc.freiraum.ui.home.dock.followBase(pageLook.card, boxAppearance)
    val corner = pageLook.cardCorner ?: boxCorner
    val pageInk = if (surfaceDark) Color.White else Color.Black
    // Leaving for an app closes the page, like the app grid does after a start.
    if (preview == null) {
        androidx.lifecycle.compose.LifecycleEventEffect(androidx.lifecycle.Lifecycle.Event.ON_STOP) { viewModel.closeCategories() }
    }

    // The Dock covers the system bar at its edge; the card keeps clear of the others.
    val topInset = when {
        preview != null -> Modifier.padding(top = preview.top)
        hideStatusBar -> Modifier.windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Top))
        else -> Modifier.statusBarsPadding()
    }
    val bottomInset = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Box(modifier = Modifier.fillMaxSize().widthIn(max = com.bisc.freiraum.ui.MaxContentWidth)) {
            if (resolved.isEmpty()) {
                Column(
                    modifier = Modifier.fillMaxSize().then(topInset).then(bottomInset).padding(32.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(stringResource(R.string.categories_page_empty), color = pageInk, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(16.dp))
                    androidx.compose.material3.FilledTonalButton(onClick = { onNavigate("settings/elements/categories") }) { Text(stringResource(R.string.categories_page_make)) }
                }
                return@Box
            }
            val startIndex = resolved.indexOfFirst { it.category.id == shownId }.coerceAtLeast(0)
            val pagerState = rememberPagerState(initialPage = startIndex) { resolved.size }
            val scope = rememberCoroutineScope()
            // Opened for one category (an element, a gesture, the search): go there.
            LaunchedEffect(shownId) {
                val index = resolved.indexOfFirst { it.category.id == shownId }
                if (index >= 0 && index != pagerState.currentPage) pagerState.scrollToPage(index)
            }
            if (preview == null) {
                // The categories as they are now, also after one came or went while the page is open.
                val latest by androidx.compose.runtime.rememberUpdatedState(resolved)
                LaunchedEffect(pagerState) {
                    snapshotFlow { pagerState.currentPage }.collect { page -> latest.getOrNull(page)?.let { viewModel.showCategory(it.category.id) } }
                }
            }
            val current = pagerState.currentPage.coerceIn(0, resolved.lastIndex)
            var menuFor by remember { mutableStateOf<Long?>(null) }

            val dock = @Composable { m: Modifier ->
                CategoryDock(
                    categories = resolved,
                    pagerState = pagerState,
                    backLook = barLook,
                    backCorner = barCorner,
                    showBack = pageLook.barBackground,
                    barLook = pageLook.field,
                    barCorner = pageLook.fieldCorner ?: 100,
                    labels = pageLook.barLabels,
                    bar = bar,
                    iconSizeScale = iconSizeScale,
                    insets = when (bar) {
                        "TOP" -> topInset
                        "LEFT", "RIGHT" -> topInset.then(bottomInset)
                        else -> bottomInset
                    },
                    modifier = m
                )
            }
            val card = @Composable { page: Int ->
                resolved.getOrNull(page)?.let { r ->
                    BoxWithConstraints(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = if (bar == "TOP") Alignment.TopCenter else Alignment.BottomCenter
                    ) {
                        CategoryPageCard(
                            resolved = r,
                            look = look,
                            corner = corner,
                            symbols = symbols,
                            showSearch = showSearch,
                            asList = asList,
                            rowLook = rowLook,
                            fillHeight = side,
                            stopAtEnd = side && !goesOnAtEnd,
                            iconSizeScale = iconSizeScale,
                            showLabels = pageLook.labels,
                            viewModel = viewModel,
                            onSearch = { if (preview == null) viewModel.openSearchFrom(com.bisc.freiraum.data.model.SearchScopes.CATEGORIES) },
                            onMenu = if (preview == null) ({ menuFor = r.category.id }) else null,
                            menu = {
                                PieceMenu(expanded = menuFor == r.category.id, onDismissRequest = { menuFor = null }) {
                                    PieceMenuItem(
                                        text = { Text(stringResource(R.string.categories_menu_edit, r.category.name)) },
                                        leadingIcon = { Icon(androidx.compose.material.icons.Icons.Filled.Edit, contentDescription = null) },
                                        onClick = { menuFor = null; onNavigate("settings/elements/categories/${r.category.id}") }
                                    )
                                    PieceMenuItem(
                                        text = { Text(stringResource(R.string.settings_categories_manage)) },
                                        leadingIcon = { Icon(androidx.compose.material.icons.Icons.AutoMirrored.Filled.Label, contentDescription = null) },
                                        onClick = { menuFor = null; onNavigate("settings/elements/categories") }
                                    )
                                    PieceMenuItem(
                                        text = { Text(stringResource(R.string.categories_menu_page)) },
                                        leadingIcon = { Icon(androidx.compose.material.icons.Icons.Filled.Settings, contentDescription = null) },
                                        onClick = { menuFor = null; onNavigate("settings/categories") }
                                    )
                                }
                            },
                            titleKey = preview?.titleKey.takeIf { r.category.id == resolved[current].category.id },
                            modifier = if (side) Modifier.fillMaxHeight() else Modifier.heightIn(max = maxHeight)
                        )
                    }
                }
            }
            // The cards slide the way the bar runs.
            val pager = @Composable { m: Modifier ->
                val pageKey = { page: Int -> resolved.getOrNull(page)?.category?.id ?: -1L - page }
                if (side) VerticalPager(state = pagerState, modifier = m, key = pageKey) { card(it) }
                else HorizontalPager(
                    state = pagerState,
                    modifier = m,
                    verticalAlignment = if (bar == "TOP") Alignment.Top else Alignment.Bottom,
                    key = pageKey
                ) { card(it) }
            }
            val gap = 8.dp
            val edge = CATEGORY_EDGE
            when (bar) {
                "TOP" -> Column(Modifier.fillMaxSize()) {
                    dock(Modifier)
                    pager(Modifier.fillMaxWidth().weight(1f).then(bottomInset).padding(start = edge, end = edge, top = gap, bottom = edge))
                }
                "LEFT" -> Row(Modifier.fillMaxSize()) {
                    dock(Modifier)
                    pager(Modifier.fillMaxHeight().weight(1f).then(topInset).then(bottomInset).padding(start = gap, end = edge, top = edge, bottom = edge))
                }
                "RIGHT" -> Row(Modifier.fillMaxSize()) {
                    pager(Modifier.fillMaxHeight().weight(1f).then(topInset).then(bottomInset).padding(start = edge, end = gap, top = edge, bottom = edge))
                    dock(Modifier)
                }
                else -> Column(Modifier.fillMaxSize()) {
                    pager(Modifier.fillMaxWidth().weight(1f).then(topInset).padding(start = edge, end = edge, top = edge, bottom = gap))
                    dock(Modifier)
                }
            }
        }
    }
}

/** The Categories page as an overlay over Home, opening and closing like the App grid. */
@Composable
fun HomeCategoriesLayer(
    viewModel: HomeViewModel,
    visible: Boolean,
    hideStatusBar: Boolean,
    background: com.bisc.freiraum.data.model.BackgroundConfig,
    motion: com.bisc.freiraum.ui.MotionLevel,
    iconSizeScale: Float,
    onNavigate: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val origin = com.bisc.freiraum.ui.rememberOpenOrigin(visible)
    val from = com.bisc.freiraum.ui.rememberOpenFrom(visible)
    androidx.compose.animation.AnimatedVisibility(
        visible = visible,
        modifier = modifier.fillMaxSize(),
        enter = com.bisc.freiraum.ui.openIn(motion, origin, from),
        exit = com.bisc.freiraum.ui.openOut(motion, origin, from)
    ) {
        CategoriesPageBody(viewModel, hideStatusBar, background, iconSizeScale, onNavigate)
    }
}

/** The Categories as a page: background, tabs and apps. The same wherever it shows. */
@Composable
internal fun CategoriesPageBody(
    viewModel: HomeViewModel,
    hideStatusBar: Boolean,
    background: com.bisc.freiraum.data.model.BackgroundConfig,
    iconSizeScale: Float,
    onNavigate: (String) -> Unit
) {
    val surfaceDark = com.bisc.freiraum.ui.home.search.rememberSurfaceIsDark(ElementAppearance(fillMode = com.bisc.freiraum.data.model.ElementFillMode.NONE), background)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .clickable(indication = null, interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }) {}
    ) {
        com.bisc.freiraum.ui.home.dock.BackgroundFill(background, Modifier.fillMaxSize())
        HomeCategoriesPage(viewModel, hideStatusBar, surfaceDark, iconSizeScale, onNavigate)
    }
}
