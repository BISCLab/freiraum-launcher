package com.bisc.flauncher.ui.home

import androidx.compose.runtime.getValue
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.ui.geometry.Offset
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.bisc.flauncher.data.model.BackgroundConfig
import com.bisc.flauncher.data.model.ElementAppearance
import com.bisc.flauncher.data.model.ElementFillMode
import com.bisc.flauncher.data.model.GridItemType
import com.bisc.flauncher.data.model.PageRowType
import com.bisc.flauncher.data.model.appearance
import com.bisc.flauncher.ui.home.dock.BackgroundFill
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.bisc.flauncher.ui.home.dock.DockDimens
import com.bisc.flauncher.ui.home.dock.resolveElementColors
import com.bisc.flauncher.ui.home.search.AppOverviewContent
import com.bisc.flauncher.ui.home.search.automaticRailAppearance
import com.bisc.flauncher.util.launchApp

/** The App list as a page: background, list, A-Z rail and search button. The same wherever it shows.
 *  [onPullDown]: pulling down past the top of the list. */
@Composable
internal fun AppListPageBody(
    viewModel: HomeViewModel,
    appOverviewBackground: BackgroundConfig,
    immersiveSearch: Boolean,
    appListAccentColor: Int,
    cornerRadiusPercent: Int,
    onPullDown: () -> Unit
) {
    val context = LocalContext.current
    val overviewSurfaceDark = com.bisc.flauncher.ui.home.search.rememberSurfaceIsDark(ElementAppearance(fillMode = ElementFillMode.NONE), appOverviewBackground)
    // Read here, where the list is drawn, not in HomeScreen: keeps HomeScreen small enough for Android to load.
    val browsableApps by viewModel.browsableApps.collectAsState()
    val appOverviewHandedness by viewModel.appOverviewHandedness.collectAsState()
    val railAppearance by viewModel.appListRailAppearance.collectAsState()
    val appListSearchButtonAppearance by viewModel.appListSearchButtonAppearance.collectAsState()
    val searchButtonCorner by viewModel.appListSearchButtonCornerPercent.collectAsState()
    val railCorner by viewModel.alphabetRailCornerPercent.collectAsState()
    val appListShowAzIndex by viewModel.appListShowAzIndex.collectAsState()
    val appListHeaderLetterAppearance by viewModel.appListHeaderLetterAppearance.collectAsState()
    val appListShowSearchButton by viewModel.appListShowSearchButton.collectAsState()
    // Pulling out of the app overview goes through returnHome(), so it always lands on home.
    // rememberUpdatedState (not a plain closure over returnHome) because this connection object is
    // remembered once via `viewModel` and must keep calling the *current* returnHome - which closes
    // over pagerState/homeIndex/pages that are only valid for the composition that created them - 
    // rather than whatever stale one existed the first time this was built.
    val currentReturnHome = rememberUpdatedState(onPullDown)
    val pullDownToClose = remember(viewModel) {
        object : androidx.compose.ui.input.nestedscroll.NestedScrollConnection {
            private var pulled = 0f
            override fun onPostScroll(consumed: androidx.compose.ui.geometry.Offset, available: androidx.compose.ui.geometry.Offset, source: androidx.compose.ui.input.nestedscroll.NestedScrollSource): androidx.compose.ui.geometry.Offset {
                pulled = if (available.y > 0f && source == androidx.compose.ui.input.nestedscroll.NestedScrollSource.UserInput) pulled + available.y else 0f
                if (pulled > 260f) { pulled = 0f; currentReturnHome.value() }
                return androidx.compose.ui.geometry.Offset.Zero
            }
        }
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) {}
            .nestedScroll(pullDownToClose)
    ) {
        CompositionLocalProvider(LocalAppIconLoader provides viewModel.iconLoader, com.bisc.flauncher.ui.theme.LocalFrostBackdrop provides remember { com.bisc.flauncher.ui.theme.FrostBackdrop() }) {
          BackgroundFill(appOverviewBackground, Modifier.fillMaxSize())
          Column(
              modifier = Modifier
                  .align(Alignment.TopCenter)
                  .fillMaxSize()
          ) {
            AppOverviewContent(
                showSearchButton = appListShowSearchButton,
                allApps = browsableApps,
                showAzIndex = appListShowAzIndex,
                headerLetterAppearance = appListHeaderLetterAppearance,
                pageBackground = appOverviewBackground,
                railAppearance = railAppearance,
                accentColor = appListAccentColor,
                bubbleAppearance = viewModel.appListScrollBubbleAppearance.collectAsState().value,
                handedness = appOverviewHandedness,
                cornerRadiusPercent = railCorner ?: cornerRadiusPercent,
                loadIcon = viewModel::loadIcon,
                onAppClick = { app ->
                    launchApp(context, app.componentName)
                    viewModel.closeAppList()
                },
                profiles = com.bisc.flauncher.ui.home.search.rememberProfileListHost(viewModel),
                // With a hidden status bar only the display cutout inset remains.
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .then(
                        if (immersiveSearch) Modifier.windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Top)).padding(top = com.bisc.flauncher.ui.home.search.AppOverviewDimens.listTopGap)
                        else Modifier.statusBarsPadding().padding(top = com.bisc.flauncher.ui.home.search.AppOverviewDimens.listTopGap)
                    )
            )
          }
            if (appListShowSearchButton) Box(modifier = Modifier.fillMaxSize()) {
                com.bisc.flauncher.ui.home.search.AppOverviewSearchButton(
                    onClick = { viewModel.openSearchFrom(com.bisc.flauncher.data.model.SearchScopes.APP_LIST) },
                    handedness = appOverviewHandedness,
                    cornerRadiusPercent = searchButtonCorner ?: cornerRadiusPercent,
                    appearance = com.bisc.flauncher.ui.home.dock.followBase(appListSearchButtonAppearance, automaticRailAppearance(overviewSurfaceDark))
                )
            }
        }
    }
}

/** The App grid as a page: background, folders and apps, filtered as set. The same wherever it shows. */
@Composable
internal fun AppGridPageBody(
    viewModel: HomeViewModel,
    appGridBackground: BackgroundConfig,
    appGridHideStatusBar: Boolean,
    iconSizeScale: Float,
    cornerRadiusPercent: Int
) {
    val folders by viewModel.folders.collectAsState()
    val folderItemsByFolder by viewModel.folderItemsByFolder.collectAsState()
    val appGridFolderIds by viewModel.appGridFolderIds.collectAsState()
    val appGridHideFolderApps by viewModel.appGridHideFolderApps.collectAsState()
    val gridSurfaceDark = com.bisc.flauncher.ui.home.search.rememberSurfaceIsDark(ElementAppearance(fillMode = ElementFillMode.NONE), appGridBackground)
    val gridFolders = remember(folders, appGridFolderIds) { appGridFolderIds.mapNotNull { id -> folders.find { it.id == id } } }
    val gridAppsAll by viewModel.gridApps.collectAsState()
    val gridApps = remember(gridAppsAll, gridFolders, folderItemsByFolder, appGridHideFolderApps) {
        if (!appGridHideFolderApps) gridAppsAll
        else {
            val inFolders = gridFolders.flatMap { folderItemsByFolder[it.id].orEmpty() }
                .filter { it.type == GridItemType.APP }.map { it.payload }.toSet()
            gridAppsAll.filter { it.componentName.flattenToString() !in inFolders }
        }
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) {}
    ) {
        CompositionLocalProvider(LocalAppIconLoader provides viewModel.iconLoader, com.bisc.flauncher.ui.theme.LocalFrostBackdrop provides remember { com.bisc.flauncher.ui.theme.FrostBackdrop() }) {
            BackgroundFill(appGridBackground, Modifier.fillMaxSize())
            HomeAppGrid(
                viewModel = viewModel,
                gridApps = gridApps,
                gridFolders = gridFolders,
                folderItemsByFolder = folderItemsByFolder,
                iconSizeScale = iconSizeScale,
                gridSurfaceDark = gridSurfaceDark,
                cornerRadiusPercent = cornerRadiusPercent,
                hideStatusBar = appGridHideStatusBar
            )
        }
    }
}

/** The App grid with everything it reads. */
@Composable
private fun HomeAppGrid(
    viewModel: HomeViewModel,
    gridApps: List<com.bisc.flauncher.data.model.AppInfo>,
    gridFolders: List<com.bisc.flauncher.data.model.Folder>,
    folderItemsByFolder: Map<Long, List<com.bisc.flauncher.data.model.FolderItem>>,
    iconSizeScale: Float,
    gridSurfaceDark: Boolean,
    cornerRadiusPercent: Int,
    hideStatusBar: Boolean
) {
    val context = LocalContext.current
    val appGridColumns by viewModel.appGridColumns.collectAsState()
    val appGridHorizontal by viewModel.appGridHorizontal.collectAsState()
    val appGridRows by viewModel.appGridRows.collectAsState()
    val appGridPageDots by viewModel.appGridPageDots.collectAsState()
    val appGridIconSizePercent by viewModel.appGridIconSizePercent.collectAsState()
    val appGridShowLabels by viewModel.appGridShowLabels.collectAsState()
    val appGridBarPosition by viewModel.appGridBarPosition.collectAsState()
    val gridBarLook by viewModel.searchBarLook(com.bisc.flauncher.data.model.SearchBars.GRID).collectAsState()
    val appGridFoldersAlphabetical by viewModel.appGridFoldersAlphabetical.collectAsState()
    androidx.compose.runtime.CompositionLocalProvider(LocalSurfaceIsDark provides gridSurfaceDark) {
    com.bisc.flauncher.ui.home.search.AppGridContent(
        apps = gridApps,
        folders = gridFolders,
        foldersAlphabetical = appGridFoldersAlphabetical,
        folderItemsByFolder = folderItemsByFolder,
        columns = appGridColumns,
        horizontal = appGridHorizontal,
        rowsPerPage = appGridRows,
        pageDots = appGridPageDots,
        globalIconScale = iconSizeScale,
        gridIconScale = appGridIconSizePercent / 100f,
        showLabels = appGridShowLabels,
        labelColor = com.bisc.flauncher.ui.home.dock.resolveElementColors(
            ElementAppearance(fillMode = ElementFillMode.NONE), gridSurfaceDark
        ).contentColor,
        barPosition = appGridBarPosition,
        barLook = gridBarLook,
        topInset = (if (hideStatusBar) WindowInsets.displayCutout.only(WindowInsetsSides.Top) else WindowInsets.statusBars).asPaddingValues().calculateTopPadding(),
        loadIcon = viewModel::loadIcon,
        loadPackIcon = viewModel::loadPackIcon,
        onAppClick = { app ->
            launchApp(context, app.componentName)
            viewModel.closeAppGrid()
        },
        onFolderClick = viewModel::openFolder,
        onOpenTextSearch = { viewModel.openSearchFrom(com.bisc.flauncher.data.model.SearchScopes.APP_GRID) }
    )
    }
}


/** A Widgets page: its rows laid out to fill the page, its background loaded and kept for the
 *  crossfade. The same on the map and wherever else the page is shown. */
@Composable
internal fun WidgetsPageBody(
    viewModel: HomeViewModel,
    page: com.bisc.flauncher.data.model.LauncherPage,
    pageWithoutDock: Boolean,
    pageBackgroundCache: androidx.compose.runtime.snapshots.SnapshotStateMap<Long, BackgroundConfig>,
    topInset: androidx.compose.ui.unit.Dp,
    pagerHeightPx: Int,
    hostsAppWidgets: Boolean,
    homeGestureExclusion: HomeGestureExclusion,
    /** Read where it is drawn, so its fade does not recompose the page. */
    pageContentAlpha: () -> Float,
    onOpenPageLink: (Long, com.bisc.flauncher.data.model.LauncherPageKind) -> Unit,
    openPageById: (Long) -> Unit,
    openSettingsFromGesture: () -> Unit,
    iconSizeScale: Float
) {
    val context = LocalContext.current
    val iconShape by viewModel.iconShape.collectAsState()
    val rowsByPage by viewModel.rowsByPage.collectAsState()
    val rowEntriesByRow by viewModel.rowEntriesByRow.collectAsState()
    val folders by viewModel.folders.collectAsState()
    val folderItemsByFolder by viewModel.folderItemsByFolder.collectAsState()
    val savedMapTargets by viewModel.savedMapTargets.collectAsState()
    val pinnedWebsites by viewModel.pinnedWebsites.collectAsState()
    val allPages by viewModel.allPages.collectAsState()
    val rowUnitCounts by viewModel.rowUnitCounts.collectAsState()
    val standIns by viewModel.pageDockStandIns.collectAsState()
    val resolveLabel = viewModel::resolveLabel
    val pageRows = rowsByPage[page.id].orEmpty()
    // Neither the dock nor the Panel render inline - both float outside the pager
    // as their own overlays (see the floating dock Box and Panel overlay below).
    val withoutPinnedSearchBar = pageRows.filter { it.type != PageRowType.SEARCH_BAR && it.type != PageRowType.PANEL }
    // The page's own Dock floats over it, flush to the screen's bottom edge: content
    // reserves its exact height (1 or 2 rows, captions, or one row for another Dockart)
    // plus the nav bar inset, and keeps the same gap above it as between its own rows.
    val ownDock = dockOf(rowsByPage, page.id)
    val dockOn = ownDock?.enabled == true && !pageWithoutDock
    val roomDock = dockForRoom(ownDock, dockKindOnPage(ownDock, dockOn, standIns[page.id]))
    val keptDock = roomDock?.takeIf { keepsDockRoom(ownDock, dockOn) }
    val navigationBar = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val reservedForDock = keptDock?.let { DockDimens.height(it) + PageRowDimens.rowSpacing }?.plus(navigationBar)
    // Starts from the last known config, so a page re-entering composition while swiping
    // doesn't flash its widgets' loading state first.
    val pageBackgroundConfigOrNull by remember(page.id) { viewModel.pageBackgroundConfig(page.id) }
        .collectAsState(initial = pageBackgroundCache[page.id])
    LaunchedEffect(page.id, pageBackgroundConfigOrNull) {
        pageBackgroundConfigOrNull?.let { config ->
            // Decode a page's own image before the shared layer ever crossfades to
            // it - a still-loading upper layer is what read as flicker.
            config.imagePath?.takeIf { config.source == com.bisc.flauncher.data.model.BackgroundSource.IMAGE }?.let { path ->
                withContext(Dispatchers.Default) { com.bisc.flauncher.util.BackgroundImageStore.load(context, path) }
            }
            pageBackgroundCache[page.id] = config
        }
    }
    val loadedPageBackgroundConfig = pageBackgroundConfigOrNull
    // Null (not yet loaded from disk) until proven otherwise, so a hosted system widget
    // never mounts guessing at dark/light and then gets stuck once the real value arrives.
    val pageSurfaceIsDark: Boolean? = if (loadedPageBackgroundConfig != null) {
        com.bisc.flauncher.ui.home.search.rememberSurfaceIsDark(
            com.bisc.flauncher.data.model.ElementAppearance(fillMode = com.bisc.flauncher.data.model.ElementFillMode.NONE),
            loadedPageBackgroundConfig
        )
    } else {
        null
    }
    // A wide screen held sideways: the page in two columns side by side.
    val twoColumns = androidx.compose.ui.platform.LocalConfiguration.current.let { it.screenWidthDp >= 840 && it.screenWidthDp > it.screenHeightDp }
    val contentModifier = Modifier
        // On tablets the rows keep to the same centered column as the Dock and the Panel.
        .fillMaxWidth()
        .wrapContentWidth(Alignment.CenterHorizontally)
        .widthIn(max = if (twoColumns) com.bisc.flauncher.ui.MaxContentWidth * 2 else com.bisc.flauncher.ui.MaxContentWidth)
        .padding(top = topInset)
        .padding(top = 16.dp)
        .then(
            if (reservedForDock != null) Modifier.padding(bottom = reservedForDock)
            else Modifier.navigationBarsPadding().padding(bottom = 16.dp)
        )
    // Row units stretch so that a full page (its unit count, see PageGrid) ends exactly
    // one row gap above the Dock, the same gap as between rows.
    val bottomReserve = reservedForDock
        ?: (WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 16.dp)
    val rowLayout = with(LocalDensity.current) {
        val viewport = pagerHeightPx.toDp() - topInset - 16.dp - bottomReserve
        if (twoColumns) RowLayout(PageRowDimens.twoColumnUnit(viewport, rowUnitCounts[page.id] ?: 0), PageRowDimens.rowSpacing)
        // Without the Dock (and nothing in its place) the rows grow with their gaps to fill its room;
        // the same rule as PageGrid, which counts the page's rows.
        else pageRowLayout(viewport, rowUnitCounts[page.id] ?: 0, roomDock, keptDock != null)
    }
    CompositionLocalProvider(
        LocalSurfaceIsDark provides pageSurfaceIsDark,
        LocalSurfaceIsDarkLoading provides (loadedPageBackgroundConfig == null),
        LocalRowUnitHeight provides rowLayout.unit,
        LocalRowSpacing provides rowLayout.spacing,
        LocalHomeGestureExclusion provides homeGestureExclusion,
        com.bisc.flauncher.ui.home.widgets.LocalReuseWidgetViews provides true,
        // An app widget has one view: of a page composed twice (three-page endless
        // carousel), only the copy in view or right next to it hosts it - the
        // other one, off-screen, shows an empty card.
        com.bisc.flauncher.ui.home.widgets.LocalHostAppWidgets provides
            hostsAppWidgets
    ) { PageRowsColumn(
            rows = withoutPinnedSearchBar,
            entriesByRow = rowEntriesByRow,
            folders = folders,
            folderItemsByFolder = folderItemsByFolder,
            savedMapTargets = savedMapTargets,
            pinnedWebsites = pinnedWebsites,
            pages = allPages,
            loadIcon = viewModel::loadIcon,
            loadPackIcon = viewModel::loadPackIcon,
            resolveLabel = resolveLabel,
            onFolderClick = viewModel::openFolder,
            onShortcutClick = viewModel::launchFolderShortcut,
            onOpenPageLink = onOpenPageLink,
            onExecuteAction = { action -> viewModel.executeAction(action, context, openPageById, openSettingsFromGesture) },
            iconShape = iconShape,
            iconSizeScale = iconSizeScale,
            columns = if (twoColumns) 2 else 1,
            unitsPerColumn = ((rowUnitCounts[page.id] ?: 0) + 1) / 2,
            modifier = contentModifier.graphicsLayer { alpha = pageContentAlpha() }
        )
    }
}


/** A page other than Widgets where it lies on the map, with what it reads itself. */
@Composable
internal fun MapUtilityPage(
    viewModel: HomeViewModel,
    kind: com.bisc.flauncher.data.model.LauncherPageKind,
    iconSizeScale: Float,
    cornerRadiusPercent: Int,
    immersive: Boolean,
    onNavigate: (String) -> Unit
) {
    when (kind) {
        com.bisc.flauncher.data.model.LauncherPageKind.APP_LIST -> {
            val pageId by viewModel.appOverviewPageId.collectAsState()
            val background by remember(pageId) { viewModel.pageBackgroundConfig(pageId ?: -1L) }.collectAsState(initial = BackgroundConfig())
            val accent by viewModel.appListAccentColor.collectAsState()
            AppListPageBody(viewModel, background, immersive, accent, cornerRadiusPercent, onPullDown = {})
        }
        com.bisc.flauncher.data.model.LauncherPageKind.APP_GRID -> {
            val pageId by viewModel.appGridPageId.collectAsState()
            val background by remember(pageId) { viewModel.pageBackgroundConfig(pageId ?: -1L) }.collectAsState(initial = BackgroundConfig())
            val hideStatusBar by remember(pageId) { viewModel.pageHideStatusBar(pageId ?: -1L) }.collectAsState(initial = false)
            AppGridPageBody(viewModel, background, hideStatusBar, iconSizeScale, cornerRadiusPercent)
        }
        com.bisc.flauncher.data.model.LauncherPageKind.CATEGORIES -> {
            val look by viewModel.categoriesPageLook.collectAsState()
            CategoriesPageBody(viewModel, look.first, look.second, iconSizeScale, onNavigate)
        }
        else -> Unit
    }
}

/** The background behind the map's pages: the shown page's, blended into its neighbor's as far as a
 *  swipe has gone. It follows the pages' own position every frame, never a settled state, so content
 *  and background never move apart. [frozen] while something covers the pages: nothing to blend. */
@Composable
internal fun MapBackground(
    state: PageMapState,
    cache: androidx.compose.runtime.snapshots.SnapshotStateMap<Long, BackgroundConfig>,
    frozen: Boolean
) {
    val (lower, upper, fraction) = if (frozen) Triple(state.currentId, null, 0f) else state.between()
    // App list, grid and categories paint their own ground and slide it in with them; blending
    // towards a default here showed a white veil while swiping to them.
    val lowerBackground = cache[lower] ?: upper?.let { cache[it] } ?: BackgroundConfig()
    val upperBackground = upper?.takeIf { it != lower }?.let { cache[it] }
    com.bisc.flauncher.ui.home.dock.BackgroundCrossfade(lowerBackground, upperBackground, fraction, Modifier.fillMaxSize())
}
