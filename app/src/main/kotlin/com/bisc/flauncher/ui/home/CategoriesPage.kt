package com.bisc.flauncher.ui.home

import com.bisc.flauncher.ui.home.dock.elementFill
import com.bisc.flauncher.ui.home.dock.freeEdgeBorder
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import com.bisc.flauncher.ui.stackElement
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
import com.bisc.flauncher.R
import com.bisc.flauncher.data.model.CategoryMember
import com.bisc.flauncher.data.model.ElementAppearance
import com.bisc.flauncher.data.model.GridItemType
import com.bisc.flauncher.data.model.ResolvedCategory
import com.bisc.flauncher.data.model.RowEntry
import com.bisc.flauncher.ui.home.dock.resolveElementColors
import com.bisc.flauncher.ui.theme.PartCornerShape
import com.bisc.flauncher.ui.theme.designGlow
import kotlinx.coroutines.launch

/** Cells narrower than this get fewer columns. */
private val CATEGORY_CELL_MIN_WIDTH = 78.dp

/** How many members fit side by side in [width]. */
internal fun categoryColumns(width: Dp): Int = (width / CATEGORY_CELL_MIN_WIDTH).toInt().coerceIn(3, 8)

/** The members of the given categories together, each element once. */
internal fun unionMembers(categories: List<ResolvedCategory>): List<CategoryMember> {
    val seen = HashSet<Pair<GridItemType, String>>()
    return categories.flatMap { it.members }.filter { seen.add(it.type to it.payload) }
}

/** The name of a member as shown, for searching. */
@Composable
internal fun rememberMemberLabeler(viewModel: HomeViewModel): (CategoryMember) -> String {
    val websites by viewModel.pinnedWebsites.collectAsState()
    val places by viewModel.savedMapTargets.collectAsState()
    val contacts by viewModel.pinnedContacts.collectAsState()
    val buttons by viewModel.actionButtons.collectAsState()
    return remember(websites, places, contacts, buttons) {
        { member ->
            when (member.type) {
                GridItemType.APP -> android.content.ComponentName.unflattenFromString(member.payload)?.let(viewModel::resolveLabel).orEmpty()
                GridItemType.WEBSITE -> websites.find { it.id == member.payload.toLongOrNull() }?.label.orEmpty()
                GridItemType.MAP_TARGET -> places.find { it.id == member.payload.toLongOrNull() }?.label.orEmpty()
                GridItemType.CONTACT -> contacts.find { it.contactId == member.payload.toLongOrNull() }?.displayName.orEmpty()
                GridItemType.ACTION_BUTTON -> buttons.find { it.id == member.payload.toLongOrNull() }?.label.orEmpty()
                GridItemType.SHORTCUT -> member.payload.split("|").getOrNull(2).orEmpty()
                else -> ""
            }
        }
    }
}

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
                    com.bisc.flauncher.util.openContact(
                        context,
                        com.bisc.flauncher.data.model.ContactInfo(contact.contactId, contact.lookupKey, contact.displayName, contact.photoUri)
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

/** One chip: the category's symbol and name, filled with its color while chosen, outlined in the
 *  [look] otherwise. */
@Composable
internal fun CategoryChip(
    category: com.bisc.flauncher.data.model.Category,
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
internal fun CategoryBarSymbol(category: com.bisc.flauncher.data.model.Category, tint: Color, size: Dp) {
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
    /** Beside a Dock on the side: a list instead of a grid. */
    val sideList: Boolean,
    val showSearch: Boolean,
    val symbols: Boolean,
    /** Room for the status bar on top. */
    val top: Dp,
    val look: com.bisc.flauncher.data.model.CategoriesPageLook? = null,
    /** The category to show; null = the first. */
    val selected: Long? = null,
    /** Categories as edited but not saved yet. */
    val shown: ((com.bisc.flauncher.data.model.Category) -> com.bisc.flauncher.data.model.Category)? = null,
    /** A stack key for the title, so the replica can point at it. */
    val titleKey: String? = null
)

/** The room around the card, the Dock's own. */
private val CATEGORY_EDGE = com.bisc.flauncher.ui.home.dock.DockDimens.horizontalMargin + 2.dp

/**
 * The categories as symbols in a Dock built like the one on Home: flush with the screen's edge, only
 * the free edge round, the system bar inside it, the symbols as big as the Dock's icons. Lying at
 * the bottom or the top, or standing at a side; spread evenly while they fit, scrolling otherwise.
 * The shown one has a line beside it. Sliding a finger along the Dock goes through the categories.
 */
@Composable
private fun CategoryDock(
    categories: List<ResolvedCategory>,
    current: Int,
    look: ElementAppearance,
    cornerPercent: Int,
    bar: String,
    iconSizeScale: Float,
    /** The system bars the Dock covers, kept free inside it. */
    insets: Modifier,
    onPick: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = resolveElementColors(look)
    val vertical = bar == "LEFT" || bar == "RIGHT"
    val free = when (bar) {
        "TOP" -> com.bisc.flauncher.ui.home.dock.FreeEdge.BOTTOM
        "LEFT" -> com.bisc.flauncher.ui.home.dock.FreeEdge.RIGHT
        "RIGHT" -> com.bisc.flauncher.ui.home.dock.FreeEdge.LEFT
        else -> com.bisc.flauncher.ui.home.dock.FreeEdge.TOP
    }
    val radius = 28.dp * (cornerPercent.coerceIn(0, 100) / 100f)
    val shape = com.bisc.flauncher.ui.home.dock.freeEdgeShape(radius, free)
    val dims = com.bisc.flauncher.ui.home.dock.DockDimens
    // The same sizes as the Dock on Home: its icon, its row and its paddings, the larger one at the free edge.
    val icon = 56.dp * iconSizeScale + dims.accessibilityExtra
    val row = maxOf(dims.rowHeight + dims.accessibilityExtra, icon + 8.dp)
    val freePad = dims.topPadding
    val edgePad = dims.innerVerticalPadding
    val slot = icon + dims.itemGap
    val haptics = androidx.compose.ui.platform.LocalHapticFeedback.current
    val latest by androidx.compose.runtime.rememberUpdatedState(current)

    @Composable
    fun Slot(index: Int, itemModifier: Modifier) {
        val r = categories[index]
        val chosen = index == current
        val accent = categoryColor(r.category)
        val line by androidx.compose.animation.core.animateFloatAsState(if (chosen) 1f else 0f, label = "dockLine")
        Box(
            modifier = itemModifier.clickable(
                interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                indication = androidx.compose.material3.ripple(bounded = false, radius = icon / 2 + 6.dp),
                onClick = { onPick(index) }
            )
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(
                        top = if (bar == "TOP") edgePad else if (vertical) 0.dp else freePad,
                        bottom = if (bar == "TOP") freePad else if (vertical) 0.dp else edgePad,
                        start = if (bar == "LEFT") edgePad else if (bar == "RIGHT") freePad else 0.dp,
                        end = if (bar == "LEFT") freePad else if (bar == "RIGHT") edgePad else 0.dp
                    )
                    .size(if (vertical) row else icon, if (vertical) icon else row),
                contentAlignment = Alignment.Center
            ) {
                CategoryBarSymbol(r.category, if (chosen) accent else colors.contentColor.copy(alpha = 0.85f), icon)
            }
            // The line sits in the padding beside the symbol: under it, or on the screen's side of a standing Dock.
            val lineModifier = when (bar) {
                "LEFT" -> Modifier.align(Alignment.CenterStart).padding(start = edgePad - 5.dp).size(width = 3.dp, height = 22.dp * line)
                "RIGHT" -> Modifier.align(Alignment.CenterEnd).padding(end = edgePad - 5.dp).size(width = 3.dp, height = 22.dp * line)
                "TOP" -> Modifier.align(Alignment.BottomCenter).padding(bottom = freePad - 5.dp).size(width = 22.dp * line, height = 3.dp)
                else -> Modifier.align(Alignment.BottomCenter).padding(bottom = edgePad - 5.dp).size(width = 22.dp * line, height = 3.dp)
            }
            Box(lineModifier.clip(androidx.compose.foundation.shape.CircleShape).background(accent))
        }
    }
    val thickness = row + freePad + edgePad
    BoxWithConstraints(
        modifier = modifier
            .then(if (vertical) Modifier.fillMaxHeight() else Modifier.fillMaxWidth())
            .stackElement("chips")
            .designGlow(shape, "rail", colors)
            .then(if (colors.showBorder) Modifier.freeEdgeBorder(colors.borderWidth, colors.borderColor, radius, free) else Modifier)
            .clip(shape)
            .elementFill(colors)
            .then(insets)
            .then(if (vertical) Modifier.width(thickness) else Modifier.height(thickness))
    ) {
        val length = (if (vertical) maxHeight else maxWidth) - dims.innerHorizontalPadding * 2
        val fits = slot * categories.size <= length
        // While they fit the symbols spread out, so the finger moves one category per symbol it passes.
        val step = if (fits) length / categories.size.coerceAtLeast(1) else slot
        val stepPx = with(androidx.compose.ui.platform.LocalDensity.current) { step.toPx() }
        val listState = rememberLazyListState()
        if (!fits) LaunchedEffect(current) { listState.animateScrollToItem((current - 2).coerceAtLeast(0)) }
        val swipe = Modifier.pointerInput(categories.size, vertical, stepPx) {
            var target = 0
            var travelled = 0f
            val start: (androidx.compose.ui.geometry.Offset) -> Unit = { target = latest; travelled = 0f }
            val move: (Float) -> Unit = { delta ->
                travelled += delta
                while (kotlin.math.abs(travelled) >= stepPx) {
                    val forward = travelled > 0
                    travelled -= if (forward) stepPx else -stepPx
                    val next = (target + if (forward) 1 else -1).coerceIn(0, categories.lastIndex)
                    if (next != target) {
                        target = next
                        haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                        onPick(next)
                    }
                }
            }
            if (vertical) {
                detectVerticalDragGestures(onDragStart = start) { change, delta -> change.consume(); move(delta) }
            } else {
                detectHorizontalDragGestures(onDragStart = start) { change, delta -> change.consume(); move(delta) }
            }
        }
        val along = PaddingValues(
            horizontal = if (vertical) 0.dp else dims.innerHorizontalPadding,
            vertical = if (vertical) dims.innerHorizontalPadding else 0.dp
        )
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
    fillHeight: Boolean,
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
                    Icon(androidx.compose.material.icons.Icons.Filled.Search, contentDescription = stringResource(R.string.dock_search_hint), tint = ink)
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        BoxWithConstraints(
            Modifier
                .weight(1f, fill = fillHeight)
                .verticalScroll(androidx.compose.foundation.rememberScrollState())
        ) {
            if (resolved.members.isEmpty()) {
                Text(stringResource(R.string.categories_nothing), modifier = Modifier.padding(12.dp), color = ink)
            } else if (asList) {
                CompositionLocalProvider(LocalCellsAsRows provides true) {
                    CategoryMemberGrid(resolved.members, 1, ink, iconSizeScale * 0.75f, showLabels = true, viewModel = viewModel)
                }
            } else {
                CategoryMemberGrid(resolved.members, categoryColumns(maxWidth), ink, iconSizeScale, showLabels = showLabels, viewModel = viewModel)
            }
        }
    }
}

/**
 * The Categories page: one category at a time in a card, swiped through sideways or picked in a
 * Dock of their symbols. The Dock lies at the bottom (the card grows up from it), at the top (the
 * card grows down), or stands at a side with the card beside it, full height.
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
    val side = bar == "LEFT" || bar == "RIGHT"
    val asList = side && (preview?.sideList ?: storedSideList)
    val showSearch = preview?.showSearch ?: storedShowSearch
    val symbols = preview?.symbols ?: LauncherCategories.symbolsOnPage
    val boxLook by viewModel.categoryBoxLook.collectAsState()
    val (boxAppearance, boxCorner) = boxLook
    val storedPageLook by viewModel.categoriesPartsLook.collectAsState()
    val pageLook = preview?.look ?: storedPageLook
    // Each part its own look, or the element boxes' while on automatic.
    val barLook = com.bisc.flauncher.ui.home.dock.followBase(pageLook.chip, boxAppearance)
    val barCorner = pageLook.chipCorner ?: boxCorner
    val look = com.bisc.flauncher.ui.home.dock.followBase(pageLook.card, boxAppearance)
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
        Box(modifier = Modifier.fillMaxSize().widthIn(max = com.bisc.flauncher.ui.MaxContentWidth)) {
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
                LaunchedEffect(pagerState) {
                    snapshotFlow { pagerState.currentPage }.collect { page -> resolved.getOrNull(page)?.let { viewModel.showCategory(it.category.id) } }
                }
            }
            val current = pagerState.currentPage.coerceIn(0, resolved.lastIndex)
            var menuFor by remember { mutableStateOf<Long?>(null) }

            val dock = @Composable { m: Modifier ->
                CategoryDock(
                    categories = resolved,
                    current = current,
                    look = barLook,
                    cornerPercent = barCorner,
                    bar = bar,
                    iconSizeScale = iconSizeScale,
                    insets = when (bar) {
                        "TOP" -> topInset
                        "LEFT", "RIGHT" -> topInset.then(bottomInset)
                        else -> bottomInset
                    },
                    onPick = { scope.launch { pagerState.animateScrollToPage(it) } },
                    modifier = m
                )
            }
            val pager = @Composable { m: Modifier ->
                HorizontalPager(
                    state = pagerState,
                    modifier = m,
                    verticalAlignment = if (bar == "TOP") Alignment.Top else Alignment.Bottom,
                    key = { resolved[it].category.id }
                ) { page ->
                    val r = resolved[page]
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
                            fillHeight = side,
                            iconSizeScale = iconSizeScale,
                            showLabels = pageLook.labels,
                            viewModel = viewModel,
                            onSearch = { if (preview == null) viewModel.openSearchFrom(com.bisc.flauncher.data.model.SearchScopes.CATEGORIES) },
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
    background: com.bisc.flauncher.data.model.BackgroundConfig,
    motion: com.bisc.flauncher.ui.MotionLevel,
    iconSizeScale: Float,
    onNavigate: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val origin = com.bisc.flauncher.ui.rememberOpenOrigin(visible)
    val from = com.bisc.flauncher.ui.rememberOpenFrom(visible)
    androidx.compose.animation.AnimatedVisibility(
        visible = visible,
        modifier = modifier.fillMaxSize(),
        enter = com.bisc.flauncher.ui.openIn(motion, origin, from),
        exit = com.bisc.flauncher.ui.openOut(motion, origin, from)
    ) {
        CategoriesPageBody(viewModel, hideStatusBar, background, iconSizeScale, onNavigate)
    }
}

/** The Categories as a page: background, tabs and apps. The same wherever it shows. */
@Composable
internal fun CategoriesPageBody(
    viewModel: HomeViewModel,
    hideStatusBar: Boolean,
    background: com.bisc.flauncher.data.model.BackgroundConfig,
    iconSizeScale: Float,
    onNavigate: (String) -> Unit
) {
    val surfaceDark = com.bisc.flauncher.ui.home.search.rememberSurfaceIsDark(ElementAppearance(fillMode = com.bisc.flauncher.data.model.ElementFillMode.NONE), background)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .clickable(indication = null, interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }) {}
    ) {
        com.bisc.flauncher.ui.home.dock.BackgroundFill(background, Modifier.fillMaxSize())
        HomeCategoriesPage(viewModel, hideStatusBar, surfaceDark, iconSizeScale, onNavigate)
    }
}
