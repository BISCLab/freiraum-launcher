package com.bisc.flauncher.ui.home

import com.bisc.flauncher.ui.home.dock.shownContentColor
import com.bisc.flauncher.ui.home.dock.shownBorderColor
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.animation.Crossfade
import androidx.compose.animation.slideOutVertically
import androidx.activity.compose.BackHandler
import androidx.compose.ui.graphics.luminance
import android.app.Activity
import android.content.ComponentName
import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.geometry.Offset
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowInsetsControllerCompat
import com.bisc.flauncher.util.setStatusBarHidden
import androidx.hilt.navigation.compose.hiltViewModel
import com.bisc.flauncher.data.model.BackgroundConfig
import com.bisc.flauncher.data.model.ElementAppearance
import com.bisc.flauncher.data.model.ElementFillMode
import com.bisc.flauncher.data.model.GridItemType
import com.bisc.flauncher.data.model.Note
import com.bisc.flauncher.data.model.ContactInfo
import com.bisc.flauncher.data.model.PageRowType
import com.bisc.flauncher.data.model.appearance
import com.bisc.flauncher.data.model.effectiveAppearance
import com.bisc.flauncher.data.model.dockRows
import com.bisc.flauncher.data.model.panelRows
import com.bisc.flauncher.ui.home.dock.AddMapTargetDialog
import com.bisc.flauncher.ui.home.dock.ContactPickerSheet
import com.bisc.flauncher.ui.home.dock.AddWebsiteDialog
import com.bisc.flauncher.ui.home.dock.AppShortcutPickerDialog
import com.bisc.flauncher.ui.home.dock.BackgroundCrossfade
import com.bisc.flauncher.ui.home.dock.BackgroundFill
import com.bisc.flauncher.ui.home.dock.FreeEdge
import com.bisc.flauncher.ui.home.dock.freeEdgeBorder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.bisc.flauncher.ui.home.dock.DockDimens
import com.bisc.flauncher.ui.home.dock.DockPanelSurface
import com.bisc.flauncher.ui.home.dock.ShortcutSourceAppSheet
import com.bisc.flauncher.ui.home.dock.resolveElementColors
import com.bisc.flauncher.ui.home.search.AppOverviewContent
import com.bisc.flauncher.ui.home.search.automaticRailAppearance
import com.bisc.flauncher.ui.home.search.SearchOverlay
import com.bisc.flauncher.ui.settings.FolderCreatorSheet
import com.bisc.flauncher.ui.home.widgets.NoteEditorDialog
import com.bisc.flauncher.util.launchApp
import com.bisc.flauncher.util.launchMapTarget
import com.bisc.flauncher.util.launchSettingsShortcut
import com.bisc.flauncher.util.openContact
import com.bisc.flauncher.util.openWebsite
import kotlinx.coroutines.launch

/** Hosts the paged home screen ([PageRowsColumn] per page). */
@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    /** Opens the settings at a navigation route, "settings" being their start page. */
    onNavigateToSettings: (String) -> Unit,
    homeButtonPressCount: Int = 0,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    val pages by viewModel.pages.collectAsState()
    // Page-link entries (GridItemType.PAGE, including the dock's own) need the full list to resolve
    // an icon for the Search/App-overview singletons too - `pages` above is ROWS-only (the pager's own
    // list), which is why those two always fell back to the generic "unknown page" glyph otherwise.
    val allPages by viewModel.allPages.collectAsState()
    val rowsByPage by viewModel.rowsByPage.collectAsState()
    val isPanelOpen by viewModel.isPanelOpen.collectAsState()
    val searchOpen by viewModel.searchOpen.collectAsState()
    val appListOpen by viewModel.appListOpen.collectAsState()
    val appOverviewPageId by viewModel.appOverviewPageId.collectAsState()
    val appOverviewBackground by remember(appOverviewPageId) { viewModel.pageBackgroundConfig(appOverviewPageId ?: -1L) }
        .collectAsState(initial = BackgroundConfig())
    val openFolderPath by viewModel.openFolderPath.collectAsState()
    val folderOpen = openFolderPath.isNotEmpty()
    val folderHideStatusBar by viewModel.folderHideStatusBar.collectAsState()
    val iconSizeScale by viewModel.iconSizeScale.collectAsState()
    val appListAccentColor by viewModel.appListAccentColor.collectAsState()
    val folderHideDock by viewModel.folderHideDock.collectAsState()
    val cornerRadiusPercent by viewModel.cornerRadiusPercent.collectAsState()
    val searchHideStatusBar by viewModel.searchHideStatusBar.collectAsState()
    val appGridOpen by viewModel.appGridOpen.collectAsState()
    val categoriesOpen by viewModel.categoriesOpen.collectAsState()
    val categoriesPageLook by viewModel.categoriesPageLook.collectAsState()
    val appGridPageId by viewModel.appGridPageId.collectAsState()
    val appGridBackground by remember(appGridPageId) { viewModel.pageBackgroundConfig(appGridPageId ?: -1L) }
        .collectAsState(initial = BackgroundConfig())
    val appGridHideStatusBar by remember(appGridPageId) { viewModel.pageHideStatusBar(appGridPageId ?: -1L) }
        .collectAsState(initial = false)

    // Where on the page map the screen is; the map itself is read where the pages are drawn.
    val mapState = remember { PageMapState() }
    val carouselEndless by viewModel.carouselEndless.collectAsState()
    val carouselEndlessVertical by viewModel.carouselEndlessVertical.collectAsState()
    mapState.map = viewModel.pageMap.collectAsState().value
    mapState.endlessX = carouselEndless
    mapState.endlessY = carouselEndlessVertical

    val currentPageId = mapState.currentId
    // Only a Widgets page has the Dock and the Panel; the others bring their own search.
    val currentNotWidgets = mapState.current?.kind != com.bisc.flauncher.data.model.LauncherPageKind.ROWS
    val withoutDockPanel by viewModel.pagesWithoutDockPanel.collectAsState()
    val currentPageHideStatusBar by remember(currentPageId) { viewModel.pageHideStatusBar(currentPageId) }
        .collectAsState(initial = false)
    // Its own page-scoped flag, independent of search function's.
    val appOverviewHideStatusBar by remember(appOverviewPageId) { viewModel.pageHideStatusBar(appOverviewPageId ?: -1L) }
        .collectAsState(initial = false)
    // The Panel is part of the home page, so it inherits currentPageHideStatusBar like everything
    // else on Home - no dedicated branch.
    val hideStatusBar = when {
        folderOpen -> folderHideStatusBar
        appListOpen -> appOverviewHideStatusBar
        appGridOpen -> appGridHideStatusBar
        categoriesOpen -> categoriesPageLook.first
        searchOpen -> searchHideStatusBar
        else -> currentPageHideStatusBar
    }
    val immersiveSearch = hideStatusBar && !folderOpen
    // Real inset values only ever arrive once WindowInsets are actually delivered, and are cached here
    // (never reset back to 0) so our own top-padding animation below always has a real, stable target
    // to animate toward - instead of tracking the *live*, mid-transition system inset while the OS
    // separately animates the real status bar in/out. Two independently-timed animations racing each
    // other is what caused content (e.g. the clock) to visibly slide and "find its place" instead of
    // moving once, cleanly, whenever hideStatusBar differs between two things the user navigates
    // between (e.g. one page hides it, another doesn't).
    var cachedStatusBarInset by remember { mutableStateOf(0.dp) }
    var cachedCutoutInset by remember { mutableStateOf(0.dp) }
    val liveStatusBarInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val liveCutoutInset = WindowInsets.displayCutout.asPaddingValues().calculateTopPadding()
    if (liveStatusBarInset > 0.dp) cachedStatusBarInset = liveStatusBarInset
    if (liveCutoutInset > 0.dp) cachedCutoutInset = liveCutoutInset
    val targetTopInset = if (immersiveSearch) cachedCutoutInset else maxOf(cachedStatusBarInset, cachedCutoutInset)
    val animatedTopInset by animateDpAsState(targetTopInset, animationSpec = tween(200), label = "topInset")
    val view = LocalView.current
    val motion = com.bisc.flauncher.ui.LocalMotion.current
    val motionPrefs = com.bisc.flauncher.ui.LocalMotionPrefs.current
    val overlayMotion = if (motionPrefs.overlayZoom) motion else com.bisc.flauncher.ui.MotionLevel.OFF
    val depthMotion = if (motionPrefs.pageDepth) motion else com.bisc.flauncher.ui.MotionLevel.OFF
    val folderMotion = if (motionPrefs.folderZoom) motion else com.bisc.flauncher.ui.MotionLevel.OFF
    val ripples = remember { androidx.compose.runtime.mutableStateListOf<GestureRipple>() }
    val ripple: (RippleKind) -> Unit = { kind ->
        if (motion != com.bisc.flauncher.ui.MotionLevel.OFF && motionPrefs.gestureRipples) {
            ripples += GestureRipple(com.bisc.flauncher.ui.TouchOrigin.x, com.bisc.flauncher.ui.TouchOrigin.y, kind)
        }
    }
    val appListOrigin = com.bisc.flauncher.ui.rememberOpenOrigin(appListOpen)
    val appGridOrigin = com.bisc.flauncher.ui.rememberOpenOrigin(appGridOpen)
    // Opened by a swipe, they slide in from that side like a page change.
    val appListFrom = com.bisc.flauncher.ui.rememberOpenFrom(appListOpen)
    val appGridFrom = com.bisc.flauncher.ui.rememberOpenFrom(appGridOpen)
    val searchOrigin = com.bisc.flauncher.ui.rememberOpenOrigin(searchOpen)
    HideKeyboardWithSearch(searchOpen)
    // How far a back swipe has gone (Android 14+): the open overlay shrinks with the finger.
    var backProgress by remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
    val backGestureModifier = if (motion == com.bisc.flauncher.ui.MotionLevel.OFF || !motionPrefs.backGesture) Modifier else Modifier.graphicsLayer {
        val p = backProgress
        if (p > 0f) {
            val s = 1f - (if (motion == com.bisc.flauncher.ui.MotionLevel.FULL) 0.1f else 0.04f) * p
            scaleX = s
            scaleY = s
            shape = RoundedCornerShape((32 * p).dp)
            clip = true
        }
    }
    DisposableEffect(hideStatusBar) {
        val window = (view.context as? Activity)?.window
        window?.setStatusBarHidden(view, hideStatusBar)
        onDispose { }
    }
    HomeStatusBarIcons(viewModel, folderOpen, searchOpen, appListOpen, appGridOpen, categoriesOpen, currentPageId, appOverviewBackground, appGridBackground, categoriesPageLook.second)
    var contactActionsFor by remember { mutableStateOf<com.bisc.flauncher.data.model.ContactInfo?>(null) }
    val welcomePending by viewModel.welcomePending.collectAsState()

    // See the background-crossfade layer below for why this exists: a stable, append-only cache instead
    // of re-subscribing a Flow every time a page's role (lower/upper) in the crossfade changes.
    val pageBackgroundCache = remember { mutableStateMapOf<Long, BackgroundConfig>() }

    val homeId = mapState.map.home?.id ?: -1L

    // Hoisted above the pager (rather than declared down where the dock itself renders) so the
    // gesture-detector Box below (home-screen background taps) and the dock's own rendering block
    // further down share one dockExpanded state.
    val homeGestureExclusion = remember { HomeGestureExclusion() }
    var pagerHeightPx by remember { androidx.compose.runtime.mutableIntStateOf(0) }
    // Each Widgets page has its own Dock and Panel; the shown page's count.
    val currentDock = dockOf(rowsByPage, currentPageId)
    val currentPanel = panelOf(rowsByPage, currentPageId)
    val dockVisibilityMode = currentDock?.dockVisibilityMode ?: com.bisc.flauncher.data.model.DockVisibilityMode.ALWAYS_VISIBLE
    // Ephemeral UI state only, deliberately not persisted - same ephemeral character as the
    // Favorites popup this look mirrors. Resets to its mode's own starting state whenever the
    // row id or the mode itself changes (e.g. the user just switched modes in Settings).
    var dockExpanded by remember(currentDock?.id, dockVisibilityMode) {
        mutableStateOf(dockVisibilityMode != com.bisc.flauncher.data.model.DockVisibilityMode.MANUAL)
    }
    val isOnHomePage = currentPageId == homeId
    LaunchedEffect(dockVisibilityMode, isOnHomePage) {
        if (dockVisibilityMode == com.bisc.flauncher.data.model.DockVisibilityMode.AUTO_EXPAND_ON_ARRIVAL && isOnHomePage) {
            dockExpanded = true
            kotlinx.coroutines.delay(2500)
            dockExpanded = false
        }
    }
    val dockCanCollapse = dockVisibilityMode != com.bisc.flauncher.data.model.DockVisibilityMode.ALWAYS_VISIBLE
    // Standard edge-gesture hot-zone size (not tied to the live system inset, which collapses to 0
    // once we hide the status bar - the whole point is keeping Android's own edge swipe reachable
    // even then), used to keep the Dock's/Panel's swipe-gesture claim from eating the top/bottom
    // edge strip Android itself reserves for the status bar reveal and the gesture-nav task switcher.
    val edgeSafeZonePx = with(LocalDensity.current) { 24.dp.toPx() }

    val openPageById: (Long) -> Unit = { pageId -> mapState.goTo(coroutineScope, pageId) }
    // Shared by every page-link entry (an ElementBoxGrid cell, a pill-row cell, the floating dock) - 
    // jumps the pager for a swipeable ROWS page, opens the matching overlay for the two singletons.
    val onOpenPageLink: (Long, com.bisc.flauncher.data.model.LauncherPageKind) -> Unit = { pageId, kind ->
        // A page on the map is slid to there; the others open over the screen.
        if (!mapState.goTo(coroutineScope, pageId)) when (kind) {
            com.bisc.flauncher.data.model.LauncherPageKind.ROWS -> openPageById(pageId)
            com.bisc.flauncher.data.model.LauncherPageKind.APP_LIST -> viewModel.openAppList()
            com.bisc.flauncher.data.model.LauncherPageKind.SEARCH -> viewModel.openSearchFrom(com.bisc.flauncher.data.model.SearchScopes.GESTURES)
            com.bisc.flauncher.data.model.LauncherPageKind.APP_GRID -> viewModel.openAppGrid()
            com.bisc.flauncher.data.model.LauncherPageKind.CATEGORIES -> viewModel.openCategories()
        }
    }
    // An Action button's action: open a page (same dispatch as a plain page-link entry), trigger
    // the Panel/Dock directly (the one thing a page-link can't express), jump into a curated
    // Android settings screen, or open FLauncher's own Settings - see ActionButtonActionType.
    val onActionButtonClick: (com.bisc.flauncher.data.model.ActionButton) -> Unit = { button ->
        when (button.actionType) {
            com.bisc.flauncher.data.model.ActionButtonActionType.PAGE -> {
                val target = allPages.find { it.id == button.actionPageId }
                if (target != null) onOpenPageLink(target.id, target.kind)
            }
            com.bisc.flauncher.data.model.ActionButtonActionType.PANEL -> viewModel.openOverview()
            com.bisc.flauncher.data.model.ActionButtonActionType.DOCK -> dockExpanded = true
            com.bisc.flauncher.data.model.ActionButtonActionType.SEARCH -> viewModel.openSearchFrom(com.bisc.flauncher.data.model.SearchScopes.HOME)
            com.bisc.flauncher.data.model.ActionButtonActionType.ANDROID_SETTING -> {
                button.androidSettingAction?.let { action -> launchSettingsShortcut(context, action) }
            }
            com.bisc.flauncher.data.model.ActionButtonActionType.LAUNCHER_SETTINGS -> onNavigateToSettings("settings")
            com.bisc.flauncher.data.model.ActionButtonActionType.SHORTCUT -> {
                val pkg = button.shortcutPackage
                val id = button.shortcutId
                if (pkg != null && id != null) viewModel.launchShortcut(pkg, id)
            }
        }
    }
    val currentActionButtonClick by androidx.compose.runtime.rememberUpdatedState(onActionButtonClick)
    LaunchedEffect(Unit) {
        viewModel.actionButtonRequests.collect { viewModel.closeCategories(); currentActionButtonClick(it) }
    }
    // The one place "go back to home" is defined: closes every overlay and also slides the map
    // back to home, so the system home gesture and back-swipes never leave you on another page.
    val returnHome: () -> Unit = {
        viewModel.closeSearch()
        viewModel.closeAppList()
        viewModel.closeAppGrid()
        viewModel.closeCategories()
        viewModel.closeOverview()
        viewModel.closeAllFolders()
        mapState.map.home?.let { if (mapState.currentId != it.id) mapState.goTo(coroutineScope, it.id) }
    }
    val openSettingsFromGesture: () -> Unit = {
        viewModel.closeOverview()
        onNavigateToSettings("settings")
    }

    // Whether *any* level of the folder stack is open.
    val blurRadius by animateDpAsState(
        // The accessibility mode darkens instead of blurring.
        targetValue = if (folderOpen && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !com.bisc.flauncher.ui.AccessibilityMode.on) 20.dp else 0.dp,
        // Same pace as the folder itself growing and shrinking.
        animationSpec = tween(if (folderOpen) 300 else 260, easing = com.bisc.flauncher.ui.EmphasizedEasing),
        label = "folderBackdropBlur"
    )
    val overlayHidesPage = searchOpen || appListOpen || appGridOpen || categoriesOpen || (isPanelOpen && !folderOpen)
    val pageContentAlpha by animateFloatAsState(
        targetValue = if (overlayHidesPage) 0f else 1f,
        animationSpec = tween(200),
        label = "pageContentAlpha"
    )
    val scrimAlpha by animateFloatAsState(
        targetValue = if (!folderOpen) 0f else if (com.bisc.flauncher.ui.AccessibilityMode.on) 0.75f else 0.45f,
        // Same pace as the folder itself growing and shrinking.
        animationSpec = tween(if (folderOpen) 300 else 260, easing = com.bisc.flauncher.ui.EmphasizedEasing),
        label = "folderBackdropScrim"
    )

    Box(modifier = Modifier.fillMaxSize()) {
        if (mapState.map.home != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .onSizeChanged { pagerHeightPx = it.height }
                    .then(if (blurRadius > 0.dp) Modifier.blur(blurRadius) else Modifier)
                    .waterRipples(ripples)
            ) {
                // Layer 1 (the background) is one shared layer behind the pages, so pages with different
                // images/colors blend instead of showing a seam; see MapBackground.
                MapBackground(mapState, pageBackgroundCache, frozen = overlayHidesPage || pageContentAlpha < 0.999f)
                PageMapHost(mapState, com.bisc.flauncher.ui.pageDepth(depthMotion), Modifier.fillMaxSize()) { page ->
                    if (page.kind != com.bisc.flauncher.data.model.LauncherPageKind.ROWS) {
                        MapUtilityPage(viewModel, page.kind, iconSizeScale, cornerRadiusPercent, immersiveSearch, onNavigateToSettings)
                        return@PageMapHost
                    }
                    // Read at the moment of the swipe, so the zones never cost the home screen a recomposition.
                    val swipeOn: (Long, com.bisc.flauncher.data.model.SwipeDirection, androidx.compose.ui.geometry.Offset) -> SwipeResult = { id, direction, start ->
                        resolveSwipe(
                            direction, start.x, start.y, viewModel.swipeZones.value, viewModel.gestureActions.value,
                            id, rowsByPage, withoutDockPanel.first, withoutDockPanel.second,
                            mapState.map, mapState.endlessX, mapState.endlessY
                        )
                    }
                    // A plain Box, not BoxWithConstraints: subcomposing every page's widgets made swiping jank.
                    Box(
                        // The rebindable HomeGestures, on every Widgets page. A swipe does what the zone it
                        // starts in says (see resolveSwipe): on to a page on the map, the Dock, the Panel or an
                        // action. A top/bottom safe zone keeps Android's own edge gestures reachable.
                        modifier = Modifier.fillMaxSize().detectHomeGestures(
                            onLongPress = { ripple(RippleKind.LONG_PRESS); viewModel.executeGestureAction(com.bisc.flauncher.data.model.HomeGesture.LONG_PRESS, page.id, context, openPageById, openSettingsFromGesture) },
                            onDoubleTap = { ripple(RippleKind.DOUBLE_TAP); viewModel.executeGestureAction(com.bisc.flauncher.data.model.HomeGesture.DOUBLE_TAP, page.id, context, openPageById, openSettingsFromGesture) },
                            onTap = { ripple(RippleKind.TAP) },
                            onSwipe = { direction, start ->
                                when (val result = swipeOn(page.id, direction, start)) {
                                    SwipeResult.Dock -> dockExpanded = true
                                    SwipeResult.Panel -> viewModel.openOverview()
                                    is SwipeResult.Action -> { com.bisc.flauncher.ui.SwipeOrigin.record(direction); viewModel.executeAction(result.action, context, openPageById, openSettingsFromGesture) }
                                    SwipeResult.ToPage, SwipeResult.Nothing -> Unit
                                }
                            },
                            onTwoFingerSwipeUp = { com.bisc.flauncher.ui.SwipeOrigin.record(com.bisc.flauncher.data.model.SwipeDirection.UP); viewModel.executeGestureAction(com.bisc.flauncher.data.model.HomeGesture.TWO_FINGER_SWIPE_UP, page.id, context, openPageById, openSettingsFromGesture) },
                            onTwoFingerSwipeDown = { com.bisc.flauncher.ui.SwipeOrigin.record(com.bisc.flauncher.data.model.SwipeDirection.DOWN); viewModel.executeGestureAction(com.bisc.flauncher.data.model.HomeGesture.TWO_FINGER_SWIPE_DOWN, page.id, context, openPageById, openSettingsFromGesture) },
                            onPinchIn = { viewModel.executeGestureAction(com.bisc.flauncher.data.model.HomeGesture.PINCH_IN, page.id, context, openPageById, openSettingsFromGesture) },
                            topSafeZonePx = edgeSafeZonePx,
                            bottomSafeZonePx = edgeSafeZonePx,
                            exclusion = homeGestureExclusion,
                            // A swipe the zone it starts in sends to a page on the map is the map's.
                            claims = { direction, start -> swipeOn(page.id, direction, start) != SwipeResult.ToPage },
                            leads = { direction, start -> swipeOn(page.id, direction, start) != SwipeResult.Nothing }
                        )
                    ) {
                        WidgetsPageBody(
                            viewModel = viewModel,
                            page = page,
                            pageWithoutDock = page.id in withoutDockPanel.first,
                            pageBackgroundCache = pageBackgroundCache,
                            topInset = animatedTopInset,
                            pagerHeightPx = pagerHeightPx,
                            // Every page is composed once on the map, so it always hosts its app widgets.
                            hostsAppWidgets = true,
                            homeGestureExclusion = homeGestureExclusion,
                            pageContentAlpha = { pageContentAlpha },
                            onOpenPageLink = onOpenPageLink,
                            openPageById = openPageById,
                            openSettingsFromGesture = openSettingsFromGesture,
                            iconSizeScale = iconSizeScale
                        )
                    }
                }
            }
        }

        // The shown page's Dock, over the page, never under a page's widget; another page's fades in.
        if (!(folderOpen && folderHideDock)) {
            // Only a different Dock (or kind) fades in; the same one on the next page stays put,
            // instead of being built anew and blinking while two copies fade over each other.
            DockCrossfade(currentPageId, { id ->
                dockOf(rowsByPage, id)?.let { d -> dockLooksKey(d, dockKindOnPage(d, dockOnPage(d, id, withoutDockPanel.first), viewModel.pageDockStandIns.value[id]), viewModel.rowEntriesByRow.value[d.id]) }
            }) { pageId ->
                Box(Modifier.fillMaxSize()) {
                    HomeDockForPage(viewModel, pageId, dockExpanded, dockCanCollapse, { dockExpanded = false }, onOpenPageLink, onActionButtonClick, iconSizeScale, { pageContentAlpha }, openPageById, openSettingsFromGesture)
                }
            }
        }

        if (overlayHidesPage) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) {}
            )
        }

        // Stays while it fades out, so closing darkens back as smoothly as opening.
        if (folderOpen || scrimAlpha > 0f) FolderScrim({ scrimAlpha }, folderOpen, viewModel::closeAllFolders)

        // Charging animation above the pages, below overlays and dock.
        HomeChargingGlow(viewModel)

        HomePanelLayer(
            viewModel = viewModel,
            homePanelRow = currentPanel,
            visible = isPanelOpen && !folderOpen && !currentNotWidgets && panelOnPage(currentPanel, currentPageId, withoutDockPanel.second),
            topInset = maxOf(cachedStatusBarInset, cachedCutoutInset),
            onOpenPageLink = onOpenPageLink,
            onActionButtonClick = onActionButtonClick,
            openPageById = openPageById,
            openSettingsFromGesture = openSettingsFromGesture,
            iconSizeScale = iconSizeScale
        )

    }

    // All three cover the same "classic back-swipe/home gesture always lands you on the actual home
    // screen" contract: from either search surface, from plain app overview, and from any other page
    // with nothing open on top - not just closing whatever overlay happens to be up while leaving the
    // pager wherever it already was.
    androidx.activity.compose.PredictiveBackHandler(enabled = appListOpen || appGridOpen || categoriesOpen || searchOpen) { progress ->
        try {
            progress.collect { backProgress = it.progress }
            returnHome()
        } finally {
            backProgress = 0f
        }
    }
    BackHandler(enabled = !appListOpen && !appGridOpen && !categoriesOpen && !searchOpen && !folderOpen && currentPageId != homeId) { returnHome() }
    GestureRipples(ripples, color = Color(appListAccentColor))
    // Back closes an open Panel rather than leaving the app.
    BackHandler(enabled = isPanelOpen) { viewModel.closeOverview() }
    LaunchedEffect(homeButtonPressCount) { if (homeButtonPressCount > 0) returnHome() }
    AnimatedVisibility(
        visible = appListOpen,
        modifier = Modifier.fillMaxSize().then(backGestureModifier),
        enter = com.bisc.flauncher.ui.openIn(overlayMotion, appListOrigin, appListFrom),
        exit = com.bisc.flauncher.ui.openOut(overlayMotion, appListOrigin, appListFrom)
    ) {
        AppListPageBody(viewModel, appOverviewBackground, immersiveSearch, appListAccentColor, cornerRadiusPercent, returnHome)
    }

    AnimatedVisibility(
        visible = appGridOpen,
        modifier = Modifier.fillMaxSize().then(backGestureModifier),
        enter = com.bisc.flauncher.ui.openIn(overlayMotion, appGridOrigin, appGridFrom),
        exit = com.bisc.flauncher.ui.openOut(overlayMotion, appGridOrigin, appGridFrom)
    ) {
        AppGridPageBody(viewModel, appGridBackground, appGridHideStatusBar, iconSizeScale, cornerRadiusPercent)
    }

    HomeCategoriesLayer(
        viewModel = viewModel,
        visible = categoriesOpen,
        hideStatusBar = categoriesPageLook.first,
        background = categoriesPageLook.second,
        motion = overlayMotion,
        iconSizeScale = iconSizeScale,
        onNavigate = onNavigateToSettings,
        modifier = backGestureModifier
    )

    AnimatedVisibility(
        visible = searchOpen,
        modifier = Modifier.fillMaxSize().then(backGestureModifier),
        enter = com.bisc.flauncher.ui.searchIn(overlayMotion, searchOrigin),
        exit = com.bisc.flauncher.ui.searchOut(overlayMotion, searchOrigin)
    ) {
        HomeSearchOverlay(
            viewModel = viewModel,
            statusBarHidden = immersiveSearch,
            cornerRadiusPercent = cornerRadiusPercent,
            homeId = pages.find { it.isHome }?.id,
            onNavigateToSettings = onNavigateToSettings,
            onContactActions = { contact -> contactActionsFor = contact },
            openPageById = openPageById
        )
    }

    contactActionsFor?.let { contact ->
        com.bisc.flauncher.ui.home.search.ContactActionsSheet(
            contact = contact,
            loadPhoto = viewModel::loadContactPhoto,
            onDismiss = { contactActionsFor = null }
        )
    }





    HomePickers(viewModel)

    if (welcomePending) {
        com.bisc.flauncher.ui.theme.SettingsThemed {
            WelcomeWalkthrough(onDone = viewModel::finishWelcome)
        }
    }




    HomeFolderOverlay(viewModel, openFolderPath, folderMotion, openPageById, openSettingsFromGesture, onNavigateToSettings, onActionButtonClick)

}

/** The open folder over the home screen. It grows out of where it was tapped and, when closed,
 *  shrinks back there the same way before it goes; kept out of [HomeScreen] so that one stays
 *  small enough for Android to load. */
/** The backdrop of an open folder; tapping it closes the folders. */
@Composable
private fun FolderScrim(alpha: () -> Float, open: Boolean, onClose: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .folderScrim(alpha, com.bisc.flauncher.ui.theme.LocalDesignPageColor.current)
            .clickable(
                enabled = open,
                indication = null,
                interactionSource = remember { MutableInteractionSource() },
                onClick = onClose
            )
    )
}

@Composable
private fun HomeFolderOverlay(
    viewModel: HomeViewModel,
    openFolderPath: List<Long>,
    folderMotion: com.bisc.flauncher.ui.MotionLevel,
    openPageById: (Long) -> Unit,
    openSettingsFromGesture: () -> Unit,
    onNavigateToSettings: (String) -> Unit,
    onActionButtonClick: (com.bisc.flauncher.data.model.ActionButton) -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val folders by viewModel.folders.collectAsState()
    val actionButtons by viewModel.actionButtons.collectAsState()
    val folderItemsByFolder by viewModel.folderItemsByFolder.collectAsState()
    val boxFolders by viewModel.boxFolders.collectAsState()
    val savedMapTargets by viewModel.savedMapTargets.collectAsState()
    val pinnedWebsites by viewModel.pinnedWebsites.collectAsState()
    val folderCardAppearance by viewModel.folderCardAppearance.collectAsState()
    val folderShowLabels by viewModel.folderShowLabels.collectAsState()
    val folderCorner by viewModel.folderCornerPercent.collectAsState()
    val resolveLabel = viewModel::resolveLabel
    val currentId = openFolderPath.lastOrNull()
    // The last folder stays on screen while it closes.
    var shownId by remember { mutableStateOf(currentId) }
    if (currentId != null && currentId != shownId) shownId = currentId
    val open = currentId != null
    val folderId = shownId ?: return
    val folder = folders.find { it.id == folderId } ?: return
    androidx.compose.runtime.key(folderId) {
        val folderOrigin = remember { com.bisc.flauncher.ui.TouchOrigin.transformOrigin(view.width, view.height) }
        val off = folderMotion == com.bisc.flauncher.ui.MotionLevel.OFF
        val appear = remember { androidx.compose.animation.core.Animatable(if (off) 1f else 0f) }
        LaunchedEffect(open) {
            if (open) {
                appear.animateTo(1f, tween(300, easing = com.bisc.flauncher.ui.EmphasizedEasing))
            } else {
                // The opening backwards: shrinking towards where it came from while fading.
                if (!off) appear.animateTo(0f, tween(260, easing = com.bisc.flauncher.ui.EmphasizedEasing))
                shownId = null
            }
        }
        val startScale = if (folderMotion == com.bisc.flauncher.ui.MotionLevel.FULL) 0.8f else 0.94f
        Box(modifier = Modifier.fillMaxSize().graphicsLayer {
            val s = startScale + (1f - startScale) * appear.value
            scaleX = s
            scaleY = s
            alpha = appear.value
            transformOrigin = folderOrigin
        }) {
        // On a design's page color the folder's shadows follow that color, not the page below.
        androidx.compose.runtime.CompositionLocalProvider(
            LocalSurfaceIsDark provides folderSurfaceDark(com.bisc.flauncher.ui.theme.LocalDesignPageColor.current, LocalSurfaceIsDark.current)
        ) {
        FolderView(
            folder = folder,
            items = folderItemsByFolder[folderId].orEmpty(),
            folders = folders,
            folderItemsByFolder = folderItemsByFolder,
            savedMapTargets = savedMapTargets,
            pinnedWebsites = pinnedWebsites,
            loadIcon = viewModel::loadIcon,
            loadPackIcon = viewModel::loadPackIcon,
            resolveLabel = resolveLabel,
            actionButtons = actionButtons,
            onAppClick = { item ->
                // An action button may open the Panel or the Dock itself: the folder closes first, the rest stays.
                if (item.type == GridItemType.ACTION_BUTTON) {
                    viewModel.closeAllFolders()
                    actionButtons.find { it.id == item.payload.toLongOrNull() }?.let(onActionButtonClick)
                    return@FolderView
                }
                openFolderEntry(item, context, viewModel, savedMapTargets, pinnedWebsites)
                viewModel.closeAllFolders()
                viewModel.closeOverview()
            },
            onFolderClick = { item -> item.payload.toLongOrNull()?.let(viewModel::openFolder) },
            onRemoveItem = viewModel::removeFromFolder,
            onMoveItemToSlot = viewModel::moveFolderItemToSlot,
            cornerPercent = folder.cornerPercent ?: folderCorner,
            onBack = viewModel::closeFolder,
            cardAppearance = folder.effectiveAppearance(folderCardAppearance),
            onExecuteAction = { action -> viewModel.executeAction(action, context, openPageById, openSettingsFromGesture) },
            onEditWidget = { item ->
                viewModel.closeAllFolders()
                viewModel.closeOverview()
                onNavigateToSettings("settings/folder/${item.folderId}/widget/${item.id}")
            },
            showLabels = if (folder.showLabelsOverrideEnabled) folder.showLabels else folderShowLabels,
            boxes = boxFolders
        )
        }
        }
    }
}

/** Opens what an element in a folder or in an Element-Box stands for: an app, a shortcut, a place,
 *  a link or a category. Folders and action buttons are opened by the caller. */
private fun openFolderEntry(
    item: com.bisc.flauncher.data.model.FolderItem,
    context: android.content.Context,
    viewModel: HomeViewModel,
    savedMapTargets: List<com.bisc.flauncher.data.model.SavedMapTarget>,
    pinnedWebsites: List<com.bisc.flauncher.data.model.PinnedWebsite>
) {
    when (item.type) {
        GridItemType.APP -> ComponentName.unflattenFromString(item.payload)?.let { launchApp(context, it) }
        GridItemType.SHORTCUT -> viewModel.launchFolderShortcut(item.payload)
        GridItemType.MAP_TARGET -> item.payload.toLongOrNull()
            ?.let { id -> savedMapTargets.find { it.id == id } }
            ?.let { target -> launchMapTarget(context, target) }
        GridItemType.WEBSITE -> item.payload.toLongOrNull()
            ?.let { id -> pinnedWebsites.find { it.id == id } }
            ?.let { website -> openWebsite(context, website) }
        GridItemType.CATEGORY -> item.payload.toLongOrNull()?.let { LauncherCategories.open(it) }
        GridItemType.FOLDER, GridItemType.WIDGET, GridItemType.SYSTEM_WIDGET, GridItemType.ELEMENT_BOX, GridItemType.PAGE, GridItemType.CONTACT, GridItemType.ACTION_BUTTON -> Unit
    }
}


/** The search function with everything it reads, kept out of [HomeScreen] so that one stays small
 *  enough for Android to load. */
@Composable
private fun HomeSearchOverlay(
    viewModel: HomeViewModel,
    statusBarHidden: Boolean,
    cornerRadiusPercent: Int,
    homeId: Long?,
    onNavigateToSettings: (String) -> Unit,
    onContactActions: (com.bisc.flauncher.data.model.ContactInfo) -> Unit,
    openPageById: (Long) -> Unit
) {
    val context = LocalContext.current
    val searchAppearance by viewModel.searchAppearance.collectAsState()
    val searchBackground by viewModel.searchBackground.collectAsState()
    val searchKeyboardCapEnabled by viewModel.searchKeyboardCapEnabled.collectAsState()
    val searchKeyboardCapColor by viewModel.searchKeyboardCapColor.collectAsState()
    val searchKeyboardCapCornerRadiusPercent by viewModel.searchKeyboardCapCornerRadiusPercent.collectAsState()
    val searchKeyboardCapArrow by viewModel.searchKeyboardCapArrow.collectAsState()
    val searchScopeInCap by viewModel.searchScopeInCap.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val searchResults by viewModel.searchResults.collectAsState()
    val calculatorResult by viewModel.calculatorResult.collectAsState()
    val contactResults by viewModel.contactResults.collectAsState()
    val contactsPermissionGranted by viewModel.contactsPermissionGranted.collectAsState()
    val searchResultsAppearance by viewModel.searchResultsAppearance.collectAsState()
    val searchResultsCornerRadiusPercent by viewModel.searchResultsCornerRadiusPercent.collectAsState()
    val searchResultsEdgeToEdge by viewModel.searchResultsEdgeToEdge.collectAsState()
    val searchBarAtBottom by viewModel.searchBarAtBottom.collectAsState()
    val searchBarShowCategories by viewModel.searchBarShowCategories.collectAsState()
    val searchBarLook by viewModel.searchBarLook(com.bisc.flauncher.data.model.SearchBars.TEXT).collectAsState()
    val searchRailAppearance by viewModel.searchRailAppearance.collectAsState()
    val searchRailCornerRadiusPercent by viewModel.searchRailCornerRadiusPercent.collectAsState()
    val searchKeyboardAutoOpen by viewModel.searchKeyboardAutoOpen.collectAsState()
    val websiteResults by viewModel.websiteResults.collectAsState()
    val shortcutResults by viewModel.shortcutResults.collectAsState()
    val folderResults by viewModel.folderResults.collectAsState()
    val categoryResults by viewModel.categoryResults.collectAsState()
    val mapTargetResults by viewModel.mapTargetResults.collectAsState()
    val searchCategoryOrder by viewModel.searchCategoryOrder.collectAsState()
    val searchRailHidden by viewModel.searchRailHidden.collectAsState()
    val searchFavoriteApps by viewModel.searchFavoriteApps.collectAsState()
    val searchFavoriteIds by viewModel.searchFavoriteIds.collectAsState()
    val searchCategoryRailLeft by viewModel.searchCategoryRailLeft.collectAsState()
    val activeSearchCategories by viewModel.activeSearchCategories.collectAsState()
    val searchFilter by viewModel.searchFilter.collectAsState()
    val searchEngines by viewModel.searchEngines.collectAsState()
    val searchAiApps by viewModel.searchAiApps.collectAsState()
    val categoryColors by viewModel.categoryColors.collectAsState()
    val converterResult by viewModel.converterResult.collectAsState()
    val actionHits = com.bisc.flauncher.ui.home.search.rememberActionHits(viewModel, searchQuery, activeSearchCategories)
    val widgetHits = com.bisc.flauncher.ui.home.search.rememberWidgetHits(viewModel, searchQuery, activeSearchCategories)
    SearchOverlay(
        query = searchQuery,
        appResults = searchResults,
        calculatorResult = calculatorResult,
        converterResult = converterResult,
        contactResults = contactResults,
        websiteResults = websiteResults,
        shortcutResults = shortcutResults,
        folderResults = folderResults,
        categoryResults = categoryResults,
        onCategoryClick = { LauncherCategories.open(it.id) },
        mapTargetResults = mapTargetResults,
        contactsPermissionGranted = contactsPermissionGranted,
        statusBarHidden = statusBarHidden,
        categoryOrder = searchCategoryOrder,
        railHidden = searchRailHidden,
        activeCategories = activeSearchCategories,
        categoryFilter = searchFilter,
        searchScope = viewModel.searchScope.collectAsState().value,
        onClearScope = viewModel::clearSearchScope,
        categoryColors = categoryColors,
        webChoices = com.bisc.flauncher.ui.home.search.rememberEngineChoices(searchEngines),
        aiChoices = com.bisc.flauncher.ui.home.search.rememberAiChoices(searchAiApps, viewModel::loadIcon),
        keyboardAutoOpen = searchKeyboardAutoOpen,
        keyboardOverlapPx = viewModel.searchKeyboardOverlapPx.collectAsState().value,
        onKeyboardOverlap = viewModel::setSearchKeyboardOverlapPx,
        railBubbleAppearance = viewModel.searchRailBubbleAppearance.collectAsState().value,
        appearance = searchAppearance,
        cornerRadiusPercent = cornerRadiusPercent,
        background = searchBackground,
        resultsAppearance = searchResultsAppearance,
        resultsCornerRadiusPercent = searchResultsCornerRadiusPercent,
        resultsEdgeToEdge = searchResultsEdgeToEdge,
        barAtBottom = searchBarAtBottom,
        showCategoryRail = searchBarShowCategories,
        barLook = searchBarLook,
        railAppearance = searchRailAppearance,
        railCornerRadiusPercent = searchRailCornerRadiusPercent,
        keyboardCapColor = if (searchKeyboardCapEnabled) searchKeyboardCapColor else null,
        keyboardCapCornerRadiusPercent = searchKeyboardCapCornerRadiusPercent,
        keyboardCapArrow = searchKeyboardCapArrow,
        scopeInCap = searchScopeInCap,
        loadIcon = viewModel::loadIcon,
        onQueryChange = viewModel::updateSearchQuery,
        onAppClick = { app ->
            launchApp(context, app.componentName)
            viewModel.closeSearch()
        },
        onContactClick = onContactActions,
        onSettingsShortcutClick = { shortcut ->
            launchSettingsShortcut(context, shortcut.action)
            viewModel.closeSearch()
        },
        onLauncherSettingsClick = { target ->
            viewModel.closeSearch()
            if (homeId != null || com.bisc.flauncher.data.model.LauncherSettingsTarget.HOME !in target.route) {
                onNavigateToSettings(target.route.replace(com.bisc.flauncher.data.model.LauncherSettingsTarget.HOME, homeId.toString()))
            }
        },
        onFolderClick = { folder ->
            viewModel.closeSearch()
            viewModel.openFolder(folder.id)
        },
        onMapTargetClick = { target ->
            com.bisc.flauncher.util.launchMapTarget(context, target)
            viewModel.closeSearch()
        },
        onWebsiteClick = { website ->
            openWebsite(context, website)
            viewModel.closeSearch()
        },
        onShortcutClick = { shortcut ->
            viewModel.launchShortcut(shortcut)
            viewModel.closeSearch()
        },
        actionResults = actionHits,
        onActionClick = { button ->
            viewModel.closeSearch()
            viewModel.requestActionButton(button)
        },
        widgetResults = widgetHits,
        // To where the widget lies: its folder, its page, or the Panel on a page that has it.
        onWidgetClick = { hit ->
            viewModel.closeSearch()
            if (hit.folderId != null) viewModel.openFolder(hit.folderId)
            else hit.pageId?.let { pageId ->
                openPageById(pageId)
                if (hit.panel) viewModel.openOverview()
            }
        },
        onRefreshContactsPermission = viewModel::refreshContactsPermission,
        onWebCommand = { viewModel.runWebSearchCommand(context, it) },
        onMapsCommand = { viewModel.runMapsCommand(context) },
        onAiCommand = { viewModel.runAiCommand(context, it) },
        onSetFilter = viewModel::setSearchFilter,
        favoriteApps = searchFavoriteApps,
        favoriteIds = searchFavoriteIds,
        onToggleFavorite = viewModel::toggleSearchFavorite,
        railLeft = searchCategoryRailLeft
    )
}

    // The dock is a bottom-anchored, full-width panel flush with the screen's own bottom edge - 
    // the home page's own pinned SEARCH_BAR row, laid out full-width inside a DockPanelSurface
    // instead of floating as its own pill (that look is now exclusive to an ordinary *inline*
    // pillMode row, see PillRow). Mirrors the Panel's own shape/border treatment below, just
    // upside down: rounded only at the top (flush/square at the bottom), a border only on the
    // top edge (the row's own borderEnabled column means exactly that for this row). No
    // permanent on-screen affordance - in MANUAL mode a swipe-up from the home content
    // (see detectHomeGestures above) is the only way to open it, never a visible notch. Placed
    // before the search/app-list overlays below so those naturally cover it when open;
    // folderHideDock keeps the existing "hide the dock while a folder is open" behavior.
/** Kept out of [HomeScreen] so that one stays small enough for Android to load. */
@Composable
private fun androidx.compose.foundation.layout.BoxScope.HomeDockLayer(
    viewModel: HomeViewModel,
    dock: com.bisc.flauncher.data.model.PageRow,
    expanded: Boolean,
    canCollapse: Boolean,
    onCollapse: () -> Unit,
    onOpenPageLink: (Long, com.bisc.flauncher.data.model.LauncherPageKind) -> Unit,
    onActionButtonClick: (com.bisc.flauncher.data.model.ActionButton) -> Unit,
    iconSizeScale: Float
) {
    val context = LocalContext.current
    val rowEntriesByRow by viewModel.rowEntriesByRow.collectAsState()
    val folders by viewModel.folders.collectAsState()
    val folderItemsByFolder by viewModel.folderItemsByFolder.collectAsState()
    val savedMapTargets by viewModel.savedMapTargets.collectAsState()
    val pinnedWebsites by viewModel.pinnedWebsites.collectAsState()
    val allPages by viewModel.allPages.collectAsState()
    val pinnedContacts by viewModel.pinnedContacts.collectAsState()
    val actionButtons by viewModel.actionButtons.collectAsState()
    val resolveLabel = viewModel::resolveLabel
    // Tapping the open background collapses the dock, same as tapping outside any modal - 
    // only live while there's actually something to collapse back to.
    if (expanded && canCollapse) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) { onCollapse() }
        )
    }
    val dockAppearance = dock.appearance()
    // Only the top corners round (the dock sits flush with the screen's bottom edge) - the
    // percent scales how far towards the 28dp max each one goes, 0 staying perfectly flat.
    val dockCornerRadius = 28.dp * (dock.cornerRadiusPercent.coerceIn(0, 100) / 100f)
    val dockShape = RoundedCornerShape(topStart = dockCornerRadius, topEnd = dockCornerRadius)
    val dockBorderColor = resolveElementColors(dockAppearance).borderColor
    // Mirrors the Panel's own BoxWithConstraints+fixed-height treatment just above (see its
    // comment) - the Dock can now be 1 or 2 rows tall (dockRowShape), so its size needs to be
    // predictable up front rather than estimated from content, same reasoning as the Panel.
    // Computed exactly from the same padding/rowGap/row-height constants the content itself
    // uses below, rather than a flat generous guess - any slack here is slack the Column's
    // Arrangement.Top has to center into, pushing the top row down from the top edge.
    val dockRowShape = dock.dockRows()
    val dockHeight = DockDimens.shownHeight(dock)
    androidx.compose.animation.AnimatedVisibility(
        visible = expanded,
        enter = fadeIn(tween(160)),
        exit = fadeOut(tween(140)),
        modifier = Modifier.align(Alignment.BottomCenter).widthIn(max = com.bisc.flauncher.ui.MaxContentWidth).fillMaxWidth().height(dockHeight + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding())
    ) {
        val dockReveal by transition.animateFloat(
            transitionSpec = { tween(if (targetState == androidx.compose.animation.EnterExitState.Visible) 200 else 180) },
            label = "dockReveal"
        ) { if (it == androidx.compose.animation.EnterExitState.Visible) 1f else 0f }
        DockPanelSurface(
            appearance = dockAppearance.copy(borderEnabled = false),
            shape = dockShape,
            effectTarget = "dock",
            reveal = { dockReveal },
            revealFromBottom = true,
            modifier = Modifier
                .fillMaxSize()
                .wrapContentHeight(Alignment.Bottom)
                .then(
                    if (dockAppearance.borderEnabled || com.bisc.flauncher.ui.AccessibilityMode.on) {
                        Modifier.freeEdgeBorder(resolveElementColors(dockAppearance).borderWidth, dockBorderColor, dockCornerRadius, FreeEdge.TOP)
                    } else {
                        Modifier
                    }
                )
        ) {
            Column(
                // Top-anchored, not centered - dockHeight is now computed to match the content
                // exactly, so Center would just be an identity no-op when the estimate is right
                // and silently reintroduce a gap above the top row if it's ever slightly off.
                verticalArrangement = Arrangement.Top,
                modifier = Modifier
                    .fillMaxSize()
                    // Top gap matches the full icon-to-phone-edge gap (DockDimens.topPadding,
                    // i.e. the pill's own outer horizontalMargin plus innerHorizontalPadding)
                    // rather than innerHorizontalPadding alone, which undershoots it - see
                    // DockDimens.rowGap for the (separate) gap this creates *between* the
                    // Dock's own sub-rows.
                    .padding(
                        start = DockDimens.innerHorizontalPadding,
                        end = DockDimens.innerHorizontalPadding,
                        top = DockDimens.topPadding,
                        bottom = DockDimens.innerVerticalPadding
                    )
                    .navigationBarsPadding()
            ) {
                GridEntries(
                    entries = rowEntriesByRow[dock.id].orEmpty(),
                    columns = 1,
                    rowColumns = dockRowShape,
                    fixedSlots = true,
                    referenceColumnCount = DockDimens.REFERENCE_SLOT_COUNT,
                    rowGap = DockDimens.rowGap,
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
                    pinnedContacts = pinnedContacts,
                    loadContactPhoto = viewModel::loadContactPhoto,
                    onContactClick = { contactId ->
                        pinnedContacts.find { it.contactId == contactId }?.let { contact ->
                            com.bisc.flauncher.util.openContact(
                                context,
                                com.bisc.flauncher.data.model.ContactInfo(contact.contactId, contact.lookupKey, contact.displayName, contact.photoUri)
                            )
                        }
                    },
                    actionButtons = actionButtons,
                    onActionButtonClick = onActionButtonClick,
                    showLabels = dock.showLabels,
                    labelColor = dock.appearance().shownContentColor()?.let { Color(it) } ?: Color.White,
                    iconSizeScale = iconSizeScale
                    // Live dock is display-only now - adding/removing entries only happens in
                    // Settings > Home screen > Layout > Dock > Elements.
                )
            }
        }
    }
}

/** The Panel from the top with the dim behind it; kept out of [HomeScreen] so that one stays small
 *  enough for Android to load. */
@Composable
private fun androidx.compose.foundation.layout.BoxScope.HomePanelLayer(
    viewModel: HomeViewModel,
    homePanelRow: com.bisc.flauncher.data.model.PageRow?,
    visible: Boolean,
    topInset: androidx.compose.ui.unit.Dp,
    onOpenPageLink: (Long, com.bisc.flauncher.data.model.LauncherPageKind) -> Unit,
    onActionButtonClick: (com.bisc.flauncher.data.model.ActionButton) -> Unit,
    openPageById: (Long) -> Unit,
    openSettingsFromGesture: () -> Unit,
    iconSizeScale: Float
) {
    val context = LocalContext.current
    val rowEntriesByRow by viewModel.rowEntriesByRow.collectAsState()
    val folders by viewModel.folders.collectAsState()
    val folderItemsByFolder by viewModel.folderItemsByFolder.collectAsState()
    val savedMapTargets by viewModel.savedMapTargets.collectAsState()
    val pinnedWebsites by viewModel.pinnedWebsites.collectAsState()
    val allPages by viewModel.allPages.collectAsState()
    val pinnedContacts by viewModel.pinnedContacts.collectAsState()
    val actionButtons by viewModel.actionButtons.collectAsState()
    val boxFolders by viewModel.boxFolders.collectAsState()
    val resolveLabel = viewModel::resolveLabel
    // An Element-Box among the Panel's widgets: its elements open like those in a folder.
    val panelBox: @Composable (com.bisc.flauncher.data.model.FolderItem) -> Unit = { item ->
        PanelBox(
            item = item, boxes = boxFolders, folders = folders, folderItemsByFolder = folderItemsByFolder,
            savedMapTargets = savedMapTargets, pinnedWebsites = pinnedWebsites,
            loadIcon = viewModel::loadIcon, loadPackIcon = viewModel::loadPackIcon, resolveLabel = resolveLabel, actionButtons = actionButtons,
            onItemClick = { entry ->
                if (entry.type == GridItemType.ACTION_BUTTON) actionButtons.find { it.id == entry.payload.toLongOrNull() }?.let(onActionButtonClick)
                else openFolderEntry(entry, context, viewModel, savedMapTargets, pinnedWebsites)
            },
            onFolderClick = { entry -> entry.payload.toLongOrNull()?.let(viewModel::openFolder) }
        )
    }
    // Dims the actual home screen behind the Panel instead of replacing it outright - a scrim keeps
    // the real home screen (and its wallpaper) visible but dimmed underneath, like a standard modal
    // backdrop, instead of painting over the entire screen with a flat color.
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(120)),
        exit = fadeOut(tween(160)),
        modifier = Modifier.fillMaxSize()
    ) {
        // Tapping the dimmed area outside the panel closes it, same as tapping outside any modal.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.45f))
                .clickable(
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() },
                    onClick = viewModel::closeOverview
                )
        )
    }

    // The Panel is a box that slides down from the very top edge of the screen - full width.
    // Bottom corners rounded, top corners square since the panel is visually attached to the
    // screen's own top edge. Its content is the same GridEntries grid an ordinary element box
    // uses, just laid out full-width inside DockPanelSurface instead of a WidgetCard, mirroring
    // exactly how the Dock now uses the same GridEntries grid for its own floating bar - 
    // the Dock is a mirrored Panel (only-top-rounded corners, capped at 2 rows instead of 6).
    //
    // BoxWithConstraints sits *outside* the AnimatedVisibility, and the AnimatedVisibility below
    // gets a fixed width/height instead of sizing to its content - expandVertically would otherwise
    // force a full remeasure (a subcompose pass, since BoxWithConstraints is backed by
    // SubcomposeLayout) on every animation frame, which makes opening the panel choppy.
    BoxWithConstraints(modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth()) {
        // Top square - flush and seamless against the screen's own top edge, no gap at the device's
        // rounded corners. Bottom stays rounded (the panel's "resting" edge, not attached to
        // anything) - the percent scales how far towards the 28dp max it goes, same as the Dock.
        val panelCornerRadius = 28.dp * ((homePanelRow?.cornerRadiusPercent ?: com.bisc.flauncher.ui.theme.DEFAULT_CORNER_RADIUS_PERCENT).coerceIn(0, 100) / 100f)
        val panelShape = RoundedCornerShape(topStart = 0.dp, topEnd = 0.dp, bottomStart = panelCornerRadius, bottomEnd = panelCornerRadius)
        val panelRowShape = homePanelRow?.panelRows() ?: listOf(4, 4, 4)
        // A fixed shape the user picked up front (one column count per row), not an estimate
        // from content - predictable size that doesn't jump around as entries are added/removed,
        // same idea as the dock's own fixed pillMaxEntries width.
        val rowWidgets by viewModel.rowWidgets.collectAsState()
        val panelWidgets = homePanelRow?.let { rowWidgets[it.id] }.orEmpty()
        val panelWidgetsHeight = panelWidgets.fold(0.dp) { sum, item -> sum + PageRowDimens.spanHeight(PageRowDimens.rowUnitHeight, item.spanY) + 8.dp }
        val panelHeight = (96.dp * panelRowShape.size + 64.dp + panelWidgetsHeight).coerceIn(140.dp, maxHeight)
        val panelAppearance = homePanelRow?.appearance() ?: com.bisc.flauncher.data.model.ElementAppearance(borderEnabled = true)
        val panelBorder = resolveElementColors(panelAppearance)
        val panelBorderColor = panelBorder.borderColor

        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(100)),
            exit = fadeOut(tween(150)),
            modifier = Modifier.align(Alignment.TopCenter).widthIn(max = com.bisc.flauncher.ui.MaxContentWidth).fillMaxWidth().height(panelHeight)
        ) {
            // The card itself grows instead of being uncovered, so its shadow comes along.
            val panelReveal by transition.animateFloat(
                transitionSpec = { tween(if (targetState == androidx.compose.animation.EnterExitState.Visible) 160 else 200) },
                label = "panelReveal"
            ) { if (it == androidx.compose.animation.EnterExitState.Visible) 1f else 0f }
            DockPanelSurface(
                appearance = panelAppearance.copy(borderEnabled = false),
                shape = panelShape,
                effectTarget = "panel",
                reveal = { panelReveal },
                modifier = Modifier
                    .fillMaxSize()
                    .wrapContentHeight(Alignment.Top)
                    .then(
                        if (panelAppearance.borderEnabled || com.bisc.flauncher.ui.AccessibilityMode.on) {
                            Modifier.freeEdgeBorder(panelBorder.borderWidth, panelBorderColor, panelCornerRadius, FreeEdge.BOTTOM)
                        } else {
                            Modifier
                        }
                    )
            ) {
                // A finger on a widget belongs to the widget: the Panel holds still meanwhile.
                var panelHeld by remember { mutableStateOf(false) }
                androidx.compose.foundation.lazy.LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = topInset)
                        .padding(16.dp),
                    userScrollEnabled = !panelHeld
                ) {
                    item {
                        homePanelRow?.let { row ->
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            // Row by row, each with the widgets that sit above it.
                            val panelEntries = rowEntriesByRow[row.id].orEmpty()
                            val widgetsByRow = widgetsAbove(panelWidgets, panelRowShape.size)
                            var from = 0
                            panelRowShape.forEachIndexed { rowIndex, cols ->
                            PanelWidgets(widgetsByRow[rowIndex], onExecuteAction = { action -> viewModel.executeAction(action, context, openPageById, openSettingsFromGesture) }, onTouch = { panelHeld = it }, box = panelBox)
                                GridEntries(
                                    entries = panelEntries.filter { it.orderIndex in from until from + cols }.map { it.copy(orderIndex = it.orderIndex - from) },
                                    columns = 1,
                                    rowColumns = listOf(cols),
                                    fixedSlots = true,
                                    folders = folders,
                                    folderItemsByFolder = folderItemsByFolder,
                                    savedMapTargets = savedMapTargets,
                                    pinnedWebsites = pinnedWebsites,
                                    pages = allPages,
                                    loadIcon = viewModel::loadIcon,
                                    loadPackIcon = viewModel::loadPackIcon,
                                    resolveLabel = resolveLabel,
                                    onFolderClick = { folderId -> viewModel.openFolder(folderId) },
                                    onShortcutClick = viewModel::launchFolderShortcut,
                                    onOpenPageLink = onOpenPageLink,
                                    pinnedContacts = pinnedContacts,
                                    loadContactPhoto = viewModel::loadContactPhoto,
                                    onContactClick = { contactId ->
                                        pinnedContacts.find { it.contactId == contactId }?.let { contact ->
                                            com.bisc.flauncher.util.openContact(
                                                context,
                                                com.bisc.flauncher.data.model.ContactInfo(contact.contactId, contact.lookupKey, contact.displayName, contact.photoUri)
                                            )
                                        }
                                    },
                                    actionButtons = actionButtons,
                                    onActionButtonClick = onActionButtonClick,
                                    showLabels = row.showLabels,
                                    labelColor = row.appearance().shownContentColor()?.let { Color(it) } ?: Color.White,
                                    iconSizeScale = iconSizeScale
                                    // Live panel is display-only now - adding/removing entries only
                                    // happens in Settings > Home screen > Layout > Panel > Elements.
                                )
                            from += cols
                            }
                            PanelWidgets(widgetsByRow[panelRowShape.size], onExecuteAction = { action -> viewModel.executeAction(action, context, openPageById, openSettingsFromGesture) }, onTouch = { panelHeld = it }, box = panelBox)
                            }
                        }
                    }
                }
            }
        }
    }
}

/** The sheets for pinning a contact or an app's shortcut, opened from the home screen's menus.
 *  Kept out of [HomeScreen] so that one stays small enough for Android to load. */
@Composable
private fun HomePickers(viewModel: HomeViewModel) {
    val contactPickerOpen by viewModel.contactPickerOpen.collectAsState()
    val contactPickerList by viewModel.contactPickerList.collectAsState()
    val shortcutAppPickerOpen by viewModel.shortcutAppPickerOpen.collectAsState()
    val shortcutPickerForApp by viewModel.shortcutPickerForApp.collectAsState()
    val availableShortcuts by viewModel.availableShortcuts.collectAsState()
    if (contactPickerOpen) {
        ContactPickerSheet(
            contacts = contactPickerList,
            loadPhoto = viewModel::loadContactPhoto,
            onSelected = viewModel::pinContact,
            onDismiss = viewModel::dismissContactPicker
        )
    }

    if (shortcutAppPickerOpen) {
        ShortcutSourceAppSheet(
            apps = com.bisc.flauncher.util.ProfileComponents.ownOnly(viewModel.labeledApps.collectAsState().value),
            loadIcon = viewModel::loadIcon,
            onAppSelected = viewModel::selectShortcutSourceApp,
            onDismiss = viewModel::dismissShortcutAppPicker
        )
    }

    shortcutPickerForApp?.let { app ->
        AppShortcutPickerDialog(
            appLabel = app.label,
            shortcuts = availableShortcuts,
            loadIcon = viewModel::loadShortcutIcon,
            onShortcutSelected = { info -> viewModel.pinShortcut(info) },
            onDismiss = viewModel::dismissShortcutPicker
        )
    }
}

/** The glow while charging, with its own settings. Kept out of [HomeScreen] so that one stays small
 *  enough for Android to load. */
@Composable
private fun HomeChargingGlow(viewModel: HomeViewModel) {
    val enabled by viewModel.chargingAnimationEnabled.collectAsState()
    val color by viewModel.chargingAnimationColor.collectAsState()
    ChargingGlow(enabled = enabled, color = Color(color))
}

/** Light or dark status bar symbols, after what is behind them. Kept out of [HomeScreen] so that
 *  one stays small enough for Android to load. */
@Composable
private fun HomeStatusBarIcons(
    viewModel: HomeViewModel,
    folderOpen: Boolean,
    searchOpen: Boolean,
    appListOpen: Boolean,
    appGridOpen: Boolean,
    categoriesOpen: Boolean,
    currentPageId: Long,
    appOverviewBackground: BackgroundConfig,
    appGridBackground: BackgroundConfig,
    categoriesBackground: BackgroundConfig
) {
    val view = LocalView.current
    val searchAppearance by viewModel.searchAppearance.collectAsState()
    val searchBackground by viewModel.searchBackground.collectAsState()
    val currentPageBackground by remember(currentPageId) { viewModel.pageBackgroundConfig(currentPageId) }
        .collectAsState(initial = BackgroundConfig())
    // Search draws its own backdrop (searchBackground); its ElementAppearance only adds opacity and text color.
    val backdropDark = if (searchOpen) {
        com.bisc.flauncher.ui.home.search.rememberSurfaceIsDark(searchAppearance.copy(fillMode = com.bisc.flauncher.data.model.ElementFillMode.NONE), searchBackground)
    } else {
        val statusBarBackdrop = when {
            appListOpen -> appOverviewBackground
            appGridOpen -> appGridBackground
            categoriesOpen -> categoriesBackground
            else -> currentPageBackground
        }
        com.bisc.flauncher.ui.home.search.rememberSurfaceIsDark(
            com.bisc.flauncher.data.model.ElementAppearance(fillMode = com.bisc.flauncher.data.model.ElementFillMode.NONE),
            statusBarBackdrop
        )
    }
    val appThemeDark = androidx.compose.material3.MaterialTheme.colorScheme.background.luminance() < 0.5f
    val lightIcons = folderOpen || backdropDark
    DisposableEffect(lightIcons, appThemeDark) {
        val window = (view.context as? Activity)?.window
        val controller = window?.let { WindowInsetsControllerCompat(it, view) }
        controller?.isAppearanceLightStatusBars = !lightIcons
        onDispose { controller?.isAppearanceLightStatusBars = !appThemeDark }
    }
}

/** The keyboard leaves with the search in one motion, not after the page is already gone. */
@Composable
private fun HideKeyboardWithSearch(searchOpen: Boolean) {
    val keyboardController = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
    val focusManager = androidx.compose.ui.platform.LocalFocusManager.current
    LaunchedEffect(searchOpen) {
        if (!searchOpen) {
            keyboardController?.hide()
            focusManager.clearFocus(force = true)
        }
    }
}

/** Page [pageId]'s Dock, if it is a Widgets page with its Dock on: its elements, or what its Dockart
 *  puts in their place. */
@Composable
private fun androidx.compose.foundation.layout.BoxScope.HomeDockForPage(
    viewModel: HomeViewModel,
    pageId: Long,
    expanded: Boolean,
    canCollapse: Boolean,
    onCollapse: () -> Unit,
    onOpenPageLink: (Long, com.bisc.flauncher.data.model.LauncherPageKind) -> Unit,
    onActionButtonClick: (com.bisc.flauncher.data.model.ActionButton) -> Unit,
    iconSizeScale: Float,
    pageContentAlpha: () -> Float,
    openPageById: (Long) -> Unit,
    openSettingsFromGesture: () -> Unit
) {
    val context = LocalContext.current
    val rowsByPage by viewModel.rowsByPage.collectAsState()
    val without by viewModel.pagesWithoutDockPanel.collectAsState()
    val kinds by viewModel.pageDockStandIns.collectAsState()
    val dock = dockOf(rowsByPage, pageId) ?: return
    val kind = dockKindOnPage(dock, dockOnPage(dock, pageId, without.first), kinds[pageId]) ?: return
    if (kind == com.bisc.flauncher.data.model.DockStandIn.DOCK) {
        HomeDockLayer(viewModel, dock, expanded, canCollapse, onCollapse, onOpenPageLink, onActionButtonClick, iconSizeScale)
    } else {
        DockKindBar(
            kind = kind,
            dock = dock,
            viewModel = viewModel,
            navigationBar = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding(),
            onSearch = { viewModel.openSearchFrom(com.bisc.flauncher.data.model.SearchScopes.dockOf(pageId)) },
            onAction = { action -> viewModel.executeAction(action, context, openPageById, openSettingsFromGesture) },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .graphicsLayer { alpha = pageContentAlpha() }
        )
    }
}

/** What a Dock shows, apart from which page it belongs to: two pages' Docks that look alike match. */
private fun dockLooksKey(dock: com.bisc.flauncher.data.model.PageRow, kind: com.bisc.flauncher.data.model.DockStandIn?, entries: List<com.bisc.flauncher.data.model.RowEntry>?): Any =
    Triple(
        // A page's copy of the Dock holds its widgets in a folder of its own: that only counts when it shows them.
        dock.copy(id = 0, pageId = 0, orderIndex = 0, payload = if (kind == com.bisc.flauncher.data.model.DockStandIn.WIDGET) dock.payload else ""),
        kind,
        entries.orEmpty().map { Triple(it.orderIndex, it.type, it.payload) }
    )

/** Fades to another page's Dock only when [key] differs; with the same key the shown one stays. */
@OptIn(androidx.compose.animation.ExperimentalAnimationApi::class)
@Composable
private fun DockCrossfade(pageId: Long, key: (Long) -> Any?, content: @Composable (Long) -> Unit) {
    androidx.compose.animation.core.updateTransition(pageId, label = "dock")
        .Crossfade(modifier = Modifier.fillMaxSize(), animationSpec = tween(180), contentKey = key) { content(it) }
}
