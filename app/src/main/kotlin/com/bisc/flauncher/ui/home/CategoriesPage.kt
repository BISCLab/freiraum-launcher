package com.bisc.flauncher.ui.home

import com.bisc.flauncher.ui.stackElement
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
            .then(if (selected) Modifier.background(accent) else Modifier.background(colors.background, alpha = colors.backgroundAlpha))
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
    content: @Composable () -> Unit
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
                .background(colors.background, alpha = colors.backgroundAlpha)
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
    val bar: String,
    val barLeft: Boolean,
    val showSearch: Boolean,
    val symbols: Boolean,
    val counts: Boolean,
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

/** The head of the page: the shown category's name, the search button and the menu, or the field
 *  while searching. */
@Composable
private fun CategoriesHeader(
    category: com.bisc.flauncher.data.model.Category?,
    count: Int?,
    symbols: Boolean,
    ink: Color,
    showSearch: Boolean,
    searching: Boolean,
    query: String,
    onQueryChange: (String) -> Unit,
    fieldLook: ElementAppearance,
    fieldCorner: Int,
    onSearch: () -> Unit,
    onCloseSearch: () -> Unit,
    onMenu: (@Composable () -> Unit)?,
    titleKey: String?
) {
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(start = 20.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (searching) {
            com.bisc.flauncher.ui.home.search.AppSearchField(
                query = query,
                onQueryChange = onQueryChange,
                onSubmit = {},
                appearance = fieldLook,
                cornerRadiusPercent = fieldCorner,
                autoOpen = true,
                modifier = Modifier.weight(1f)
            )
            androidx.compose.material3.IconButton(onClick = onCloseSearch) {
                Icon(androidx.compose.material.icons.Icons.Filled.Close, contentDescription = stringResource(R.string.categories_search_close), tint = ink)
            }
            return@Row
        }
        androidx.compose.animation.AnimatedContent(
            targetState = category,
            modifier = Modifier.weight(1f).stackElement("header"),
            contentKey = { it?.id },
            transitionSpec = { androidx.compose.animation.fadeIn() togetherWith androidx.compose.animation.fadeOut() },
            label = "categoryTitle"
        ) { shown ->
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.then(if (titleKey != null) Modifier.stackElement(titleKey) else Modifier)) {
                if (shown != null && symbols) {
                    CategoryBarSymbol(shown, categoryColor(shown), 28.dp)
                    Spacer(Modifier.size(12.dp))
                }
                Text(
                    shown?.name.orEmpty(),
                    color = ink,
                    style = MaterialTheme.typography.headlineMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (count != null) {
                    Text(
                        count.toString(),
                        color = ink.copy(alpha = if (com.bisc.flauncher.ui.AccessibilityMode.on) 1f else 0.6f),
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(start = 10.dp)
                    )
                }
            }
        }
        if (showSearch) {
            androidx.compose.material3.IconButton(onClick = onSearch, modifier = Modifier.stackElement("search_field")) {
                Icon(androidx.compose.material.icons.Icons.Filled.Search, contentDescription = stringResource(R.string.dock_search_hint), tint = ink)
            }
        }
        onMenu?.invoke()
    }
}

/** The categories as symbols in a bar under the page, the shown one marked with a line. Spread over
 *  the whole width while they fit, scrolling otherwise. */
@Composable
private fun CategoryBottomBar(
    categories: List<ResolvedCategory>,
    current: Int,
    look: ElementAppearance,
    cornerPercent: Int,
    onPick: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = resolveElementColors(look)
    val shape = PartCornerShape(cornerPercent)
    val big = com.bisc.flauncher.ui.AccessibilityMode.on
    val slot = if (big) 64.dp else 56.dp
    @Composable
    fun Slot(index: Int, itemModifier: Modifier) {
        val r = categories[index]
        val chosen = index == current
        val accent = categoryColor(r.category)
        Column(
            modifier = itemModifier
                .fillMaxHeight()
                .clickable(
                    interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                    indication = androidx.compose.material3.ripple(bounded = false, radius = slot / 2),
                    onClick = { onPick(index) }
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            CategoryBarSymbol(r.category, if (chosen) accent else colors.contentColor.copy(alpha = 0.85f), if (big) 28.dp else 24.dp)
            Spacer(Modifier.height(5.dp))
            val line by androidx.compose.animation.core.animateFloatAsState(if (chosen) 1f else 0f, label = "barLine")
            Box(
                modifier = Modifier
                    .size(width = 18.dp * line, height = 3.dp)
                    .clip(androidx.compose.foundation.shape.CircleShape)
                    .background(accent)
            )
        }
    }
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .stackElement("chips")
            .height(if (big) 68.dp else 60.dp)
            .designGlow(shape, "rail", colors)
            .clip(shape)
            .background(colors.background, alpha = colors.backgroundAlpha)
            .then(if (colors.showBorder) Modifier.border(colors.borderWidth, colors.borderColor, shape) else Modifier)
    ) {
        val inner = maxWidth - 16.dp
        if (slot * categories.size <= inner) {
            Row(modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp)) {
                categories.indices.forEach { Slot(it, Modifier.weight(1f)) }
            }
        } else {
            val listState = rememberLazyListState()
            LaunchedEffect(current) { listState.animateScrollToItem((current - 2).coerceAtLeast(0)) }
            LazyRow(state = listState, modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(horizontal = 8.dp)) {
                items(categories.size, key = { categories[it].category.id }) { Slot(it, Modifier.width(slot)) }
            }
        }
    }
}

/**
 * The Categories page: one category at a time, swiped through sideways or picked in a bar of their
 * symbols beside or under it. The head names the shown category and holds the search and a menu.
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
    val storedBarLeft by viewModel.categoriesBarLeft.collectAsState()
    val storedShowSearch by viewModel.categoriesShowSearch.collectAsState()
    val ownSearch by viewModel.categoriesOwnSearch.collectAsState()
    val bottom = (preview?.bar ?: storedBar) == "BOTTOM"
    val barLeft = preview?.barLeft ?: storedBarLeft
    val showSearch = preview?.showSearch ?: storedShowSearch
    val symbols = preview?.symbols ?: LauncherCategories.symbolsOnPage
    val counts = preview?.counts ?: LauncherCategories.countsOnPage
    val boxLook by viewModel.categoryBoxLook.collectAsState()
    val (boxAppearance, boxCorner) = boxLook
    val textFieldCorner by viewModel.searchFieldCornerRadiusPercent.collectAsState()
    val storedPageLook by viewModel.categoriesPartsLook.collectAsState()
    val pageLook = preview?.look ?: storedPageLook
    // Each part its own look, or the element boxes' while on automatic.
    val fieldLook = com.bisc.flauncher.ui.home.dock.followBase(pageLook.field, boxAppearance)
    val fieldCorner = pageLook.fieldCorner ?: textFieldCorner ?: boxCorner
    val barLook = com.bisc.flauncher.ui.home.dock.followBase(pageLook.chip, boxAppearance)
    val barCorner = pageLook.chipCorner ?: 100
    val look = com.bisc.flauncher.ui.home.dock.followBase(pageLook.card, boxAppearance)
    val corner = pageLook.cardCorner ?: boxCorner
    val labeler = rememberMemberLabeler(viewModel)
    var searching by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    val labelColor = resolveElementColors(look).contentColor
    val pageInk = if (surfaceDark) Color.White else Color.Black
    // Leaving for an app closes the page, like the app grid does after a start.
    if (preview == null) {
        androidx.lifecycle.compose.LifecycleEventEffect(androidx.lifecycle.Lifecycle.Event.ON_STOP) { viewModel.closeCategories() }
        androidx.activity.compose.BackHandler(enabled = searching) { searching = false; query = "" }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .then(
                when {
                    preview != null -> Modifier.padding(top = preview.top)
                    hideStatusBar -> Modifier.windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Top))
                    else -> Modifier.statusBarsPadding()
                }
            )
            // Above the keyboard while searching, above the navigation bar otherwise.
            .windowInsetsPadding(WindowInsets.ime.union(WindowInsets.navigationBars))
            .padding(top = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(modifier = Modifier.fillMaxSize().widthIn(max = com.bisc.flauncher.ui.MaxContentWidth)) {
            if (resolved.isEmpty()) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(32.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(stringResource(R.string.categories_page_empty), color = pageInk, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(16.dp))
                    androidx.compose.material3.FilledTonalButton(onClick = { onNavigate("settings/elements/categories") }) { Text(stringResource(R.string.categories_page_make)) }
                }
                return@Column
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
            val currentCategory = resolved[current]
            fun pick(index: Int, animate: Boolean) {
                searching = false
                query = ""
                scope.launch { if (animate) pagerState.animateScrollToPage(index) else pagerState.scrollToPage(index) }
            }

            var menuOpen by remember { mutableStateOf(false) }
            CategoriesHeader(
                category = currentCategory.category,
                count = currentCategory.members.size.takeIf { counts },
                symbols = symbols,
                ink = pageInk,
                showSearch = showSearch,
                searching = searching,
                query = query,
                onQueryChange = { query = it },
                fieldLook = fieldLook,
                fieldCorner = fieldCorner,
                onSearch = { if (preview == null) { if (ownSearch) searching = true else viewModel.openSearch() } },
                onCloseSearch = { searching = false; query = "" },
                onMenu = {
                    Box {
                        androidx.compose.material3.IconButton(onClick = { if (preview == null) menuOpen = true }) {
                            Icon(androidx.compose.material.icons.Icons.Filled.MoreVert, contentDescription = stringResource(R.string.categories_menu), tint = pageInk)
                        }
                        PieceMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                            PieceMenuItem(
                                text = { Text(stringResource(R.string.categories_menu_edit, currentCategory.category.name)) },
                                leadingIcon = { Icon(androidx.compose.material.icons.Icons.Filled.Edit, contentDescription = null) },
                                onClick = { menuOpen = false; onNavigate("settings/elements/categories/${currentCategory.category.id}") }
                            )
                            PieceMenuItem(
                                text = { Text(stringResource(R.string.settings_categories_manage)) },
                                leadingIcon = { Icon(androidx.compose.material.icons.Icons.AutoMirrored.Filled.Label, contentDescription = null) },
                                onClick = { menuOpen = false; onNavigate("settings/elements/categories") }
                            )
                            PieceMenuItem(
                                text = { Text(stringResource(R.string.categories_menu_page)) },
                                leadingIcon = { Icon(androidx.compose.material.icons.Icons.Filled.Settings, contentDescription = null) },
                                onClick = { menuOpen = false; onNavigate("settings/categories") }
                            )
                        }
                    }
                },
                titleKey = preview?.titleKey
            )
            Spacer(Modifier.height(8.dp))

            Row(modifier = Modifier.fillMaxWidth().weight(1f)) {
                @Composable
                fun Rail() {
                    val railColors = resolved.associate { it.category.id to categoryColor(it.category) }
                    com.bisc.flauncher.ui.home.search.SymbolRail(
                        items = resolved,
                        baseColor = { railColors[it.category.id] ?: pageInk },
                        symbol = { r, tint, size -> CategoryBarSymbol(r.category, tint, size) },
                        label = { it.category.name },
                        focus = currentCategory.takeIf { !searching },
                        left = barLeft,
                        appearance = barLook,
                        cornerRadiusPercent = barCorner,
                        onTap = { r -> resolved.indexOf(r).takeIf { it >= 0 }?.let { pick(it, animate = true) } },
                        onScrub = { r -> resolved.indexOf(r).takeIf { it >= 0 }?.let { pick(it, animate = false) } },
                        bubbleAppearance = look,
                        stackId = "chips",
                        edgeGap = 8.dp,
                        modifier = Modifier.padding(
                            start = if (barLeft) com.bisc.flauncher.ui.home.dock.DockDimens.horizontalMargin else 0.dp,
                            end = if (barLeft) 0.dp else com.bisc.flauncher.ui.home.dock.DockDimens.horizontalMargin
                        )
                    )
                }
                val side = !bottom
                if (side && barLeft) Rail()
                val padStart = if (side && barLeft) com.bisc.flauncher.ui.home.search.SEARCH_RAIL_GAP else 16.dp
                val padEnd = if (side && !barLeft) com.bisc.flauncher.ui.home.search.SEARCH_RAIL_GAP else 16.dp
                BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxHeight().stackElement("cards")) {
                    val columns = categoryColumns(maxWidth - padStart - padEnd - 24.dp)
                    val padding = PaddingValues(start = padStart, end = padEnd, bottom = 24.dp)
                    if (searching && query.isNotBlank()) {
                        // Searches every category, each element once.
                        val found = remember(query, resolved) { unionMembers(resolved).filter { labeler(it).contains(query.trim(), ignoreCase = true) } }
                        LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = padding) {
                            item {
                                CategoryCard(look, corner) {
                                    if (found.isEmpty()) Text(stringResource(R.string.categories_nothing), modifier = Modifier.padding(12.dp), color = labelColor)
                                    else CategoryMemberGrid(found, columns, labelColor, iconSizeScale, showLabels = pageLook.labels, viewModel = viewModel)
                                }
                            }
                        }
                    } else {
                        // Each category from the top, not in the middle of the page.
                        HorizontalPager(
                            state = pagerState,
                            modifier = Modifier.fillMaxSize(),
                            verticalAlignment = Alignment.Top,
                            key = { resolved[it].category.id }
                        ) { page ->
                            val r = resolved[page]
                            LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = padding) {
                                item {
                                    CategoryCard(look, corner) {
                                        if (r.members.isEmpty()) Text(stringResource(R.string.categories_nothing), modifier = Modifier.padding(12.dp), color = labelColor)
                                        else CategoryMemberGrid(r.members, columns, labelColor, iconSizeScale, showLabels = pageLook.labels, viewModel = viewModel)
                                    }
                                }
                            }
                        }
                    }
                }
                if (side && !barLeft) Rail()
            }
            if (bottom) {
                CategoryBottomBar(
                    categories = resolved,
                    current = current.takeIf { !searching } ?: -1,
                    look = barLook,
                    cornerPercent = barCorner,
                    onPick = { pick(it, animate = true) },
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 12.dp)
                )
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
    androidx.compose.animation.AnimatedVisibility(
        visible = visible,
        modifier = modifier.fillMaxSize(),
        enter = com.bisc.flauncher.ui.zoomIn(motion, origin),
        exit = com.bisc.flauncher.ui.zoomOut(motion, origin)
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
}
