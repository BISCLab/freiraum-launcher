package com.bisc.flauncher.ui.home

import com.bisc.flauncher.data.model.underDesign

import androidx.core.net.toUri
import com.bisc.flauncher.util.foldForSearch
import com.bisc.flauncher.util.matchesAllWordStarts
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ShortcutInfo
import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bisc.flauncher.data.model.AppInfo
import com.bisc.flauncher.data.model.AppOverride
import com.bisc.flauncher.data.model.RowEntry
import com.bisc.flauncher.data.model.BackgroundConfig
import com.bisc.flauncher.data.model.ContactInfo
import com.bisc.flauncher.data.model.Folder
import com.bisc.flauncher.data.model.FolderIconMode
import com.bisc.flauncher.data.model.FolderItem
import com.bisc.flauncher.data.model.GestureAction
import com.bisc.flauncher.data.model.GestureActionType
import com.bisc.flauncher.data.model.GridConstants
import com.bisc.flauncher.data.model.GridItemType
import com.bisc.flauncher.data.model.isWidget
import com.bisc.flauncher.data.model.holdsWidgets
import com.bisc.flauncher.data.model.HomeGesture
import com.bisc.flauncher.data.model.LauncherPageKind
import com.bisc.flauncher.data.model.AppGridBarPosition
import com.bisc.flauncher.data.model.LauncherPage
import com.bisc.flauncher.data.model.Note
import com.bisc.flauncher.data.model.NowPlayingInfo
import com.bisc.flauncher.data.model.PageRow
import com.bisc.flauncher.data.model.PageRowType
import com.bisc.flauncher.data.model.PinnedContact
import com.bisc.flauncher.data.model.PinnedShortcut
import com.bisc.flauncher.data.model.ShortcutResult
import com.bisc.flauncher.data.model.PinnedWebsite
import com.bisc.flauncher.data.model.RevealMode
import com.bisc.flauncher.data.model.SavedMapTarget
import com.bisc.flauncher.data.model.SearchCategory
import com.bisc.flauncher.data.model.WebEngine
import com.bisc.flauncher.util.launchAiApp
import com.bisc.flauncher.data.model.WeatherSnapshot
import com.bisc.flauncher.data.model.ElementAppearance
import com.bisc.flauncher.data.model.ElementFillMode
import com.bisc.flauncher.data.repository.AppOverrideRepository
import com.bisc.flauncher.data.repository.ContactsRepository
import com.bisc.flauncher.data.repository.FolderRepository
import com.bisc.flauncher.data.repository.InstalledAppsRepository
import com.bisc.flauncher.data.repository.MapsRepository
import com.bisc.flauncher.data.repository.NoteRepository
import com.bisc.flauncher.data.repository.NowPlayingRepository
import com.bisc.flauncher.data.repository.PageContentRepository
import com.bisc.flauncher.data.repository.ShortcutRepository
import com.bisc.flauncher.data.repository.WeatherRepository
import com.bisc.flauncher.data.repository.WebsiteRepository
import com.bisc.flauncher.data.settings.Handedness
import com.bisc.flauncher.data.settings.IconShape
import com.bisc.flauncher.data.settings.SettingsRepository
import com.bisc.flauncher.ui.home.dock.PageIconGlyph
import androidx.compose.runtime.snapshotFlow
import com.bisc.flauncher.util.AppIconLoader
import com.bisc.flauncher.util.BackgroundImageStore
import com.bisc.flauncher.util.ContactPhotoLoader
import com.bisc.flauncher.util.SystemActionsUtil
import com.bisc.flauncher.util.SystemWidgetHostManager
import com.bisc.flauncher.util.evaluateCalculatorExpression
import com.bisc.flauncher.util.formatCalculatorResult
import com.bisc.flauncher.util.launchApp
import com.bisc.flauncher.util.launchMapsQuery
import com.bisc.flauncher.util.launchWebSearch
import com.bisc.flauncher.util.looksLikeCalculatorExpression
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val pageContentRepository: PageContentRepository,
    private val installedAppsRepository: InstalledAppsRepository,
    private val settingsRepository: SettingsRepository,
    private val contactsRepository: ContactsRepository,
    private val folderRepository: FolderRepository,
    private val noteRepository: NoteRepository,
    private val mapsRepository: MapsRepository,
    private val websiteRepository: WebsiteRepository,
    private val actionButtonRepository: com.bisc.flauncher.data.repository.ActionButtonRepository,
    private val shortcutRepository: ShortcutRepository,
    private val appOverrideRepository: AppOverrideRepository,
    private val weatherRepository: WeatherRepository,
    private val nowPlayingRepository: NowPlayingRepository,
    private val widgetHostManager: SystemWidgetHostManager,
    private val appIconLoader: AppIconLoader,
    private val contactPhotoLoader: ContactPhotoLoader,
    private val profileAppsRepository: com.bisc.flauncher.data.repository.ProfileAppsRepository,
    private val categoryRepository: com.bisc.flauncher.data.repository.CategoryRepository
) : ViewModel() {
    // ---- Work profile and private space ----

    val profileSections: StateFlow<List<com.bisc.flauncher.data.repository.ProfileSection>> =
        profileAppsRepository.sections().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun setProfileLocked(user: android.os.UserHandle, locked: Boolean) = profileAppsRepository.setLocked(user, locked)

    // ---- Display settings ----

    fun loadIcon(componentName: ComponentName): ImageBitmap? = appIconLoader.load(componentName)

    val iconLoader: AppIconLoader get() = appIconLoader

    val appOverviewHandedness: StateFlow<Handedness> =
        settingsRepository.appOverviewHandedness.stateIn(viewModelScope, SharingStarted.Eagerly, Handedness.RIGHT)

    /** The charging animation's own color, else the global accent. */
    val chargingAnimationColor: StateFlow<Int> =
        combine(settingsRepository.chargingAnimationColor, settingsRepository.accentColor) { own, accent -> own ?: accent }
            .stateIn(viewModelScope, SharingStarted.Eagerly, com.bisc.flauncher.ui.theme.DEFAULT_ACCENT_COLOR)

    val chargingAnimationEnabled: StateFlow<Boolean> =
        settingsRepository.chargingAnimationEnabled.stateIn(viewModelScope, SharingStarted.Eagerly, true)

    val iconShape: StateFlow<IconShape> =
        settingsRepository.iconShape.stateIn(viewModelScope, SharingStarted.Eagerly, IconShape.ROUNDED_SQUARE)

    val iconSizeScale: StateFlow<Float> =
        settingsRepository.iconSizePercent.map { it / 100f }.stateIn(viewModelScope, SharingStarted.Eagerly, 1f)

    // The same global default Dock/Panel/widgets already read via their own row's cornerRadiusPercent
    // - used here for surfaces with no row of their own (search bar, A-Z rail, floating search button).
    val cornerRadiusPercent: StateFlow<Int> =
        settingsRepository.defaultCornerRadiusPercent.stateIn(viewModelScope, SharingStarted.Eagerly, com.bisc.flauncher.ui.theme.DEFAULT_CORNER_RADIUS_PERCENT)

    val appListRailAppearance: StateFlow<ElementAppearance?> =
        settingsRepository.appListRailAppearance.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    fun pageHideStatusBar(pageId: Long): Flow<Boolean> = settingsRepository.pageHideStatusBar(pageId)

    /** The pages whose own Dock is off (first) and whose own Panel is off (second). */
    val pagesWithoutDockPanel: StateFlow<Pair<Set<Long>, Set<Long>>> =
        combine(settingsRepository.pagesWithoutDock, settingsRepository.pagesWithoutPanel) { dock, panel -> dock to panel }
            .stateIn(viewModelScope, SharingStarted.Eagerly, emptySet<Long>() to emptySet())
    fun setPageShowsDock(pageId: Long, shows: Boolean) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) {
            settingsRepository.setPageShowsDock(pageId, shows)
            pageContentRepository.rebalancePage(pageId)
        }
    }

    private val searchBarFlows = mutableMapOf<String, StateFlow<com.bisc.flauncher.data.model.SearchBarLook>>()
    /** One place's search field and the bar around it, read where it is drawn. */
    fun searchBarLook(place: String): StateFlow<com.bisc.flauncher.data.model.SearchBarLook> = searchBarFlows.getOrPut(place) {
        settingsRepository.searchBarLook(place).stateIn(viewModelScope, SharingStarted.Eagerly, com.bisc.flauncher.data.model.SearchBarLook())
    }
    fun setSearchBarLook(place: String, look: com.bisc.flauncher.data.model.SearchBarLook) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { settingsRepository.setSearchBarLook(place, look) }
    }

    private val dockFieldFlows = mutableMapOf<Long, StateFlow<com.bisc.flauncher.data.model.SearchBarLook>>()
    /** The search field in a page's Dock: its own look, the rest shared. */
    fun dockFieldLook(pageId: Long): StateFlow<com.bisc.flauncher.data.model.SearchBarLook> = dockFieldFlows.getOrPut(pageId) {
        settingsRepository.dockFieldLook(pageId).stateIn(viewModelScope, SharingStarted.Eagerly, com.bisc.flauncher.data.model.SearchBarLook())
    }
    fun setDockFieldLook(pageId: Long, look: com.bisc.flauncher.data.model.SearchBarLook) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { settingsRepository.setSearchBarLook(com.bisc.flauncher.data.model.SearchBars.dockOf(pageId), look) }
    }
    fun resetDockFieldLook(pageId: Long) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { settingsRepository.resetDockFieldLook(pageId) }
    }

    val pageDockStandIns: StateFlow<Map<Long, com.bisc.flauncher.data.model.DockStandIn>> =
        settingsRepository.pageDockStandIns.stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    fun setPageDockStandIn(pageId: Long, standIn: com.bisc.flauncher.data.model.DockStandIn) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) {
            settingsRepository.setPageDockStandIn(pageId, standIn)
            // A search field, a widget or empty room take one row; the Dock may take two.
            pageContentRepository.rebalancePage(pageId)
        }
    }

    fun setPageShowsPanel(pageId: Long, shows: Boolean) { viewModelScope.launch(kotlinx.coroutines.NonCancellable) { settingsRepository.setPageShowsPanel(pageId, shows) } }

    fun setPageHideStatusBar(pageId: Long, hide: Boolean) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { settingsRepository.setPageHideStatusBar(pageId, hide) }
    }

    val folderHideStatusBar: StateFlow<Boolean> =
        settingsRepository.folderHideStatusBar.stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val folderHideDock: StateFlow<Boolean> =
        settingsRepository.folderHideDock.stateIn(viewModelScope, SharingStarted.Eagerly, false)

    // One global Layer 1 shared by every surface - pages, app overview, both search surfaces - with an
    // optional per-surface color-only override falling back to it. See SettingsRepository for why images
    // are global-only now (a color-to-(cached) global-image crossfade never showed the flicker a
    // custom-image-to-custom-image one did).
    val globalBackground: StateFlow<BackgroundConfig> =
        combine(settingsRepository.globalBackground, settingsRepository.designPageColor) { global, design -> global.underDesign(design) }
            .stateIn(viewModelScope, SharingStarted.Eagerly, BackgroundConfig())

    val appListSearchButtonAppearance: StateFlow<ElementAppearance?> =
        settingsRepository.appListSearchButtonAppearance.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val appListShowSearchButton: StateFlow<Boolean> =
        settingsRepository.appListShowSearchButton.stateIn(viewModelScope, SharingStarted.Eagerly, true)

    /** The scroll bubble's own look; null = the accent. */
    val appListScrollBubbleAppearance: StateFlow<ElementAppearance?> =
        settingsRepository.appListScrollBubbleAppearance.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    fun setAppListScrollBubbleAppearance(look: ElementAppearance?) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { kotlinx.coroutines.withContext(kotlinx.coroutines.NonCancellable) { settingsRepository.setAppListScrollBubbleAppearance(look) } }
    }

    /** The app list's accent (its scroll bubble): always the global accent. */
    val appListAccentColor: StateFlow<Int> =
        settingsRepository.accentColor
            .stateIn(viewModelScope, SharingStarted.Eagerly, com.bisc.flauncher.ui.theme.DEFAULT_ACCENT_COLOR)

    val searchKeyboardOverlapPx: StateFlow<Int> =
        settingsRepository.searchKeyboardOverlapPx.stateIn(viewModelScope, SharingStarted.Eagerly, 0)

    fun setSearchKeyboardOverlapPx(px: Int) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { settingsRepository.setSearchKeyboardOverlapPx(px) }
    }

    val folderCornerPercent: StateFlow<Int> =
        settingsRepository.folderCornerPercent.stateIn(viewModelScope, SharingStarted.Eagerly, 100)

    fun setFolderCornerPercent(percent: Int) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { settingsRepository.setFolderCornerPercent(percent) }
    }

    val folderCardAppearance: StateFlow<ElementAppearance> =
        settingsRepository.folderCardAppearance.stateIn(viewModelScope, SharingStarted.Eagerly, ElementAppearance(borderEnabled = true))

    val folderShowLabels: StateFlow<Boolean> =
        settingsRepository.folderShowLabels.stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val searchAppearance: StateFlow<ElementAppearance> =
        settingsRepository.searchAppearance.stateIn(viewModelScope, SharingStarted.Eagerly, ElementAppearance())

    val searchKeyboardAutoOpen: StateFlow<Boolean> =
        settingsRepository.searchKeyboardAutoOpen.stateIn(viewModelScope, SharingStarted.Eagerly, true)

    val searchBarCornerRadiusPercent: StateFlow<Int?> =
        settingsRepository.searchBarCornerRadiusPercent.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val searchFieldAppearance: StateFlow<ElementAppearance?> =
        settingsRepository.searchFieldAppearance.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val searchFieldCornerRadiusPercent: StateFlow<Int?> =
        settingsRepository.searchFieldCornerRadiusPercent.stateIn(viewModelScope, SharingStarted.Eagerly, null)
    val searchRailAppearance: StateFlow<ElementAppearance?> =
        settingsRepository.searchRailAppearance.stateIn(viewModelScope, SharingStarted.Eagerly, null)
    val searchRailCornerRadiusPercent: StateFlow<Int?> =
        settingsRepository.searchRailCornerRadiusPercent.stateIn(viewModelScope, SharingStarted.Eagerly, null)


    val searchRailBubbleAppearance: StateFlow<ElementAppearance?> =
        settingsRepository.searchRailBubbleAppearance.stateIn(viewModelScope, SharingStarted.Eagerly, null)
    val searchResultsAppearance: StateFlow<ElementAppearance?> =
        settingsRepository.searchResultsAppearance.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val searchResultsSections: StateFlow<Boolean> =
        settingsRepository.searchResultsSections.stateIn(viewModelScope, SharingStarted.Eagerly, false)

    // ---- App rows: the App list, the search's app results, the Categories page ----
    val appListRowLook: StateFlow<com.bisc.flauncher.data.model.AppRowLook> =
        settingsRepository.appRowLook(com.bisc.flauncher.data.model.AppRowPlaces.APP_LIST).stateIn(viewModelScope, SharingStarted.Eagerly, com.bisc.flauncher.data.model.AppRowLook())
    val searchAppRowLook: StateFlow<com.bisc.flauncher.data.model.AppRowLook> =
        settingsRepository.appRowLook(com.bisc.flauncher.data.model.AppRowPlaces.SEARCH).stateIn(viewModelScope, SharingStarted.Eagerly, com.bisc.flauncher.data.model.AppRowLook())
    val categoriesRowLook: StateFlow<com.bisc.flauncher.data.model.AppRowLook> =
        settingsRepository.appRowLook(com.bisc.flauncher.data.model.AppRowPlaces.CATEGORIES).stateIn(viewModelScope, SharingStarted.Eagerly, com.bisc.flauncher.data.model.AppRowLook())
    val searchAppsAsList: StateFlow<Boolean> =
        settingsRepository.searchAppsAsList.stateIn(viewModelScope, SharingStarted.Eagerly, false)

    fun setAppRowLook(place: String, look: com.bisc.flauncher.data.model.AppRowLook) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { settingsRepository.setAppRowLook(place, look) }
    }

    fun setSearchAppsAsList(on: Boolean) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { settingsRepository.setSearchAppsAsList(on) }
    }
    val searchResultsEdgeToEdge: StateFlow<Boolean> =
        settingsRepository.searchResultsEdgeToEdge.stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val searchBarAtBottom: StateFlow<Boolean> =
        settingsRepository.searchBarAtBottom.stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val searchBarShowCategories: StateFlow<Boolean> =
        settingsRepository.searchBarShowCategories.stateIn(viewModelScope, SharingStarted.Eagerly, true)

    val appGridFieldCornerPercent: StateFlow<Int?> =
        settingsRepository.appGridFieldCornerPercent.stateIn(viewModelScope, SharingStarted.Eagerly, null)
    val appListSearchButtonCornerPercent: StateFlow<Int?> =
        settingsRepository.appListSearchButtonCornerPercent.stateIn(viewModelScope, SharingStarted.Eagerly, null)
    val alphabetRailCornerPercent: StateFlow<Int?> =
        settingsRepository.alphabetRailCornerPercent.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val searchResultsCornerRadiusPercent: StateFlow<Int?> =
        settingsRepository.searchResultsCornerRadiusPercent.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val searchKeyboardCapEnabled: StateFlow<Boolean> =
        settingsRepository.searchKeyboardCapEnabled.stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val searchKeyboardCapColor: StateFlow<Int> =
        settingsRepository.searchKeyboardCapColor.stateIn(viewModelScope, SharingStarted.Eagerly, SettingsRepository.DEFAULT_KEYBOARD_CAP_COLOR)

    val searchKeyboardCapCornerRadiusPercent: StateFlow<Int> =
        settingsRepository.searchKeyboardCapCornerRadiusPercent.stateIn(viewModelScope, SharingStarted.Eagerly, 100)

    val searchKeyboardCapArrow: StateFlow<Boolean> =
        settingsRepository.searchKeyboardCapArrow.stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val searchScopeInCap: StateFlow<Boolean> =
        settingsRepository.searchScopeInCap.stateIn(viewModelScope, SharingStarted.Eagerly, false)

    // ---- Gestures ----

    val gestureActions: StateFlow<Map<HomeGesture, GestureAction>> =
        combine(HomeGesture.entries.map { settingsRepository.gestureAction(it) }) { actions ->
            HomeGesture.entries.zip(actions.toList()).toMap()
        }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    /** Gestures single pages have set for themselves. */
    val pageGestures: StateFlow<Map<Long, Map<HomeGesture, GestureAction>>> =
        settingsRepository.pageGestures.stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    /** What [gesture] does on page [pageId]: the page's own, else what all pages start with. */
    fun gestureOn(pageId: Long, gesture: HomeGesture): GestureAction =
        pageGestures.value[pageId]?.get(gesture) ?: gestureActions.value[gesture] ?: GestureAction.NONE

    /** [gesture] the same on every page, each page's own of it dropped. */
    fun setGestureForAllPages(gesture: HomeGesture, action: GestureAction) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { settingsRepository.setGestureForAllPages(gesture, action) }
    }

    fun setPageGesture(pageId: Long, gesture: HomeGesture, action: GestureAction?) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { settingsRepository.setPageGesture(pageId, gesture, action) }
    }

    fun executeGestureAction(gesture: HomeGesture, pageId: Long, context: Context, onOpenPage: (Long) -> Unit, onOpenSettings: () -> Unit) {
        executeAction(gestureOn(pageId, gesture), context, onOpenPage, onOpenSettings)
    }

    fun executeAction(action: GestureAction, context: Context, onOpenPage: (Long) -> Unit, onOpenSettings: () -> Unit) {
        when (action.type) {
            GestureActionType.NONE -> Unit
            GestureActionType.APP -> action.payload?.let { ComponentName.unflattenFromString(it) }?.let { launchApp(context, it) }
            GestureActionType.SHORTCUT -> {
                val parts = action.payload?.split("|")
                if (parts != null && parts.size >= 2) shortcutRepository.launch(parts[0], parts[1])
            }
            // The sole way to reference a page now - ROWS pages jump the pager via onOpenPage,
            // the singleton overlays (App overview/Search) open their own overlay directly,
            // same dispatch PageRowContent's onOpenPageLink already does for a dock/element-box page-link tap.
            GestureActionType.PAGE -> action.payload?.toLongOrNull()?.let { id ->
                // A page on the map is slid to there; the others open over the screen.
                if (pageMap.value.spotOf(id) != null) { onOpenPage(id); return }
                when (allPages.value.find { it.id == id }?.kind) {
                    LauncherPageKind.APP_LIST -> openAppList()
                    LauncherPageKind.SEARCH -> openSearchFrom(com.bisc.flauncher.data.model.SearchScopes.GESTURES)
                    LauncherPageKind.APP_GRID -> openAppGrid()
                    LauncherPageKind.CATEGORIES -> openCategories()
                    else -> onOpenPage(id)
                }
            }
            GestureActionType.CATEGORY -> {
                val categoryId = action.payload?.toLongOrNull() ?: com.bisc.flauncher.ui.home.LauncherCategories.ALL
                val onMap = allPages.value.firstOrNull { it.kind == LauncherPageKind.CATEGORIES }?.takeIf { pageMap.value.spotOf(it.id) != null }
                if (onMap == null) openCategories(categoryId)
                else {
                    if (categoryId != com.bisc.flauncher.ui.home.LauncherCategories.ALL) showCategory(categoryId)
                    onOpenPage(onMap.id)
                }
            }
            GestureActionType.SETTINGS -> onOpenSettings()
            GestureActionType.NOTIFICATIONS -> SystemActionsUtil.expandNotifications(context)
            GestureActionType.QUICK_SETTINGS -> SystemActionsUtil.expandQuickSettings(context)
        }
    }

    fun setGestureAction(gesture: HomeGesture, action: GestureAction) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { settingsRepository.setGestureAction(gesture, action) }
    }

    // ---- Pages, rows and installed apps ----

    val pages: StateFlow<List<LauncherPage>> =
        pageContentRepository.pages.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val carouselEndless: StateFlow<Boolean> =
        settingsRepository.carouselEndless.stateIn(viewModelScope, SharingStarted.Eagerly, false)

    fun setCarouselEndless(endless: Boolean) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { settingsRepository.setCarouselEndless(endless) }
    }

    val swipeZones: StateFlow<com.bisc.flauncher.data.model.SwipeZoneSet> =
        settingsRepository.swipeZones.stateIn(viewModelScope, SharingStarted.Eagerly, com.bisc.flauncher.data.model.SwipeZoneSet())

    fun setSwipeZones(zones: com.bisc.flauncher.data.model.SwipeZoneSet) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { settingsRepository.setSwipeZones(zones) }
    }

    val carouselEndlessVertical: StateFlow<Boolean> =
        settingsRepository.carouselEndlessVertical.stateIn(viewModelScope, SharingStarted.Eagerly, false)

    fun setCarouselEndlessVertical(endless: Boolean) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { settingsRepository.setCarouselEndlessVertical(endless) }
    }

    /** Every page, including the singleton App overview/Search pages (unlike [pages], which only
     *  has the swipeable ROWS ones) - used by the Pages settings list, which shows them too. */
    val allPages: StateFlow<List<LauncherPage>> =
        pageContentRepository.allPages.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** Every page laid out on the page map, Home in the middle. */
    val pageMap: StateFlow<com.bisc.flauncher.data.model.PageMap> =
        allPages.map { com.bisc.flauncher.data.model.PageMap(it) }
            .stateIn(viewModelScope, SharingStarted.Eagerly, com.bisc.flauncher.data.model.PageMap(emptyList()))

    val rowsByPage: StateFlow<Map<Long, List<PageRow>>> =
        pageContentRepository.rows
            .map { rows -> rows.groupBy { it.pageId }.mapValues { (_, v) -> v.sortedBy { it.orderIndex } } }
            .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    /** How many row units fit on each carousel page (see PageContentRepository.rowUnitCounts),
     *  re-derived whenever rows (e.g. the Dock's size) or a page's status-bar setting change. Missing
     *  until known, meaning "use the plain unit height". */
    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val rowUnitCounts: StateFlow<Map<Long, Int>> =
        combine(pageContentRepository.rows, pages) { _, pages -> pages }
            .flatMapLatest { pages ->
                if (pages.isEmpty()) kotlinx.coroutines.flow.flowOf(Unit)
                else combine(pages.map { settingsRepository.pageHideStatusBar(it.id) } + settingsRepository.pagesWithoutDock + settingsRepository.pageDockStandIns) { }
            }
            .map { pageContentRepository.rowUnitCounts() }
            .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    val rowEntriesByRow: StateFlow<Map<Long, List<RowEntry>>> =
        pageContentRepository.rowEntries
            .map { entries -> entries.groupBy { it.pageRowId }.mapValues { (_, v) -> v.sortedBy { it.orderIndex } } }
            .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    private val _installedApps = MutableStateFlow<List<AppInfo>>(emptyList())

    private val appOverrides: StateFlow<Map<String, AppOverride>> =
        appOverrideRepository.overrides
            .map { list -> list.associateBy { it.componentName } }
            .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    /** Apps of the work profile and the private space, marked with their profile. */
    private val profileApps: StateFlow<List<AppInfo>> =
        profileAppsRepository.apps().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val labeledApps: StateFlow<List<AppInfo>> =
        combine(_installedApps, profileApps, appOverrides) { own, profiles, overrides ->
            (own + profiles).map { app ->
                val custom = overrides[app.componentName.flattenToString()]?.customLabel
                if (custom.isNullOrBlank()) app else app.copy(label = custom)
            }.sortedBy { it.label.lowercase() }
        }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val browsableApps: StateFlow<List<AppInfo>> =
        combine(labeledApps, appOverrides) { apps, overrides ->
            // Apps of other profiles have their own sections at the end of the App list.
            apps.filter { overrides[it.componentName.flattenToString()]?.hiddenFromAppList != true && !com.bisc.flauncher.util.ProfileComponents.isProfile(it.componentName) }
        }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** The apps the App grid shows: hidden there on their own, apart from the App list. */
    val gridApps: StateFlow<List<AppInfo>> =
        combine(labeledApps, appOverrides) { apps, overrides ->
            apps.filter { overrides[it.componentName.flattenToString()]?.hiddenFromAppGrid != true }
        }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    // ---- Dock ----

    fun resolveLabel(componentName: ComponentName): String {
        val custom = appOverrides.value[componentName.flattenToString()]?.customLabel
        return if (!custom.isNullOrBlank()) custom else installedAppsRepository.rawLabelFor(componentName)
    }

    // ---- Overlay state: panel, app overview, search function ----

    private val _isPanelOpen = MutableStateFlow(false)
    val isPanelOpen: StateFlow<Boolean> = _isPanelOpen.asStateFlow()

    private val _searchOpen = MutableStateFlow(false)
    val searchOpen: StateFlow<Boolean> = _searchOpen.asStateFlow()

    private val _appListOpen = MutableStateFlow(false)
    val appListOpen: StateFlow<Boolean> = _appListOpen.asStateFlow()

    fun openAppList() {
        _isPanelOpen.value = false
        _appGridOpen.value = false
        _categoriesOpen.value = false
        _appListOpen.value = true
    }

    fun closeAppList() {
        _appListOpen.value = false
    }

    val widgetPaging: StateFlow<com.bisc.flauncher.data.model.WidgetPaging> =
        settingsRepository.widgetPaging.stateIn(viewModelScope, SharingStarted.Eagerly, com.bisc.flauncher.data.model.WidgetPaging())

    // ---- Welcome walkthrough (first start) ----

    val welcomePending: StateFlow<Boolean> =
        settingsRepository.welcomePending.stateIn(viewModelScope, SharingStarted.Eagerly, false)

    fun finishWelcome() {
        viewModelScope.launch { settingsRepository.clearWelcomePending() }
    }

    // ---- App grid page ----

    private val _appGridOpen = MutableStateFlow(false)
    val appGridOpen: StateFlow<Boolean> = _appGridOpen.asStateFlow()

    fun openAppGrid() {
        _isPanelOpen.value = false
        _categoriesOpen.value = false
        _appListOpen.value = false
        _appGridOpen.value = true
    }

    fun closeAppGrid() {
        _appGridOpen.value = false
        _categoriesOpen.value = false
    }

    val appGridPageId: StateFlow<Long?> =
        pageContentRepository.appGridPageId.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    // ---- Categories page ----

    private val _categoriesOpen = MutableStateFlow(false)
    val categoriesOpen: StateFlow<Boolean> = _categoriesOpen.asStateFlow()

    /** The category the Categories page shows; null = the first. Kept while the launcher runs. */
    private val _shownCategory = MutableStateFlow<Long?>(null)
    val shownCategory: StateFlow<Long?> = _shownCategory.asStateFlow()

    /** Opens the Categories page; [categoryId] [LauncherCategories.ALL] keeps the one shown last. */
    fun openCategories(categoryId: Long = com.bisc.flauncher.ui.home.LauncherCategories.ALL) {
        _isPanelOpen.value = false
        _appListOpen.value = false
        _appGridOpen.value = false
        _searchOpen.value = false
        if (categoryId != com.bisc.flauncher.ui.home.LauncherCategories.ALL) _shownCategory.value = categoryId
        _categoriesOpen.value = true
    }

    fun closeCategories() {
        _categoriesOpen.value = false
    }

    fun showCategory(categoryId: Long) { _shownCategory.value = categoryId }

    val categoriesPageId: StateFlow<Long?> =
        pageContentRepository.allPages.map { list -> list.firstOrNull { it.kind == LauncherPageKind.CATEGORIES }?.id }
            .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** Every category with what it holds now, smart ones worked out. */
    val resolvedCategories: StateFlow<List<com.bisc.flauncher.data.model.ResolvedCategory>> =
        categoryRepository.resolvedFlow(labeledApps, appOverrides.map { o -> o.filterValues { it.hiddenFromAppList }.keys })
            .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** The Categories page's status bar choice and background, for the layer over Home. */
    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val categoriesPageLook: StateFlow<Pair<Boolean, BackgroundConfig>> = categoriesPageId
        .flatMapLatest { id ->
            if (id == null) kotlinx.coroutines.flow.flowOf(true to BackgroundConfig())
            else combine(settingsRepository.pageHideStatusBar(id), pageBackgroundConfig(id)) { hide, bg -> hide to bg }
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, true to BackgroundConfig())

    val categoriesBar: StateFlow<String> = settingsRepository.categoriesBar.stateIn(viewModelScope, SharingStarted.Eagerly, "BOTTOM")
    val categoriesSideList: StateFlow<Boolean> = settingsRepository.categoriesSideList.stateIn(viewModelScope, SharingStarted.Eagerly, false)
    val categoriesShowSearch: StateFlow<Boolean> = settingsRepository.categoriesShowSearch.stateIn(viewModelScope, SharingStarted.Eagerly, true)

    val categoryBoxLook: StateFlow<Pair<ElementAppearance, Int>> = settingsRepository.boxLook
        .stateIn(viewModelScope, SharingStarted.Eagerly, com.bisc.flauncher.ui.theme.defaultBoxAppearanceFor(false) to com.bisc.flauncher.ui.theme.DEFAULT_CORNER_RADIUS_PERCENT)

    val categoryWidgetConfigs: StateFlow<Map<String, com.bisc.flauncher.data.model.CategoryWidgetConfig>> =
        settingsRepository.categoryWidgetConfigs.stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    fun setCategoryWidgetConfig(key: String, config: com.bisc.flauncher.data.model.CategoryWidgetConfig) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { settingsRepository.setCategoryWidgetConfig(key, config) }
    }

    fun setCategoriesBar(bar: String) { viewModelScope.launch(kotlinx.coroutines.NonCancellable) { settingsRepository.setCategoriesBar(bar) } }
    fun setCategoriesSideList(list: Boolean) { viewModelScope.launch(kotlinx.coroutines.NonCancellable) { settingsRepository.setCategoriesSideList(list) } }
    val categoriesPartsLook: StateFlow<com.bisc.flauncher.data.model.CategoriesPageLook> =
        settingsRepository.categoriesPageLook.stateIn(viewModelScope, SharingStarted.Eagerly, com.bisc.flauncher.data.model.CategoriesPageLook())

    /** Written to the end even when the settings page closes right after Save. */
    fun setCategoriesPageLook(look: com.bisc.flauncher.data.model.CategoriesPageLook) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { kotlinx.coroutines.withContext(kotlinx.coroutines.NonCancellable) { settingsRepository.setCategoriesPageLook(look) } }
    }

    fun setCategoriesShowSearch(show: Boolean) { viewModelScope.launch(kotlinx.coroutines.NonCancellable) { settingsRepository.setCategoriesShowSearch(show) } }

    fun setCategoryMember(categoryId: Long, type: GridItemType, payload: String, inCategory: Boolean) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { categoryRepository.setMember(categoryId, type, payload, inCategory) }
    }

    fun addCategory(name: String, onCreated: (Long) -> Unit = {}) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { onCreated(categoryRepository.add(name)) }
    }

    val appGridColumns: StateFlow<Int> = settingsRepository.appGridColumns.stateIn(viewModelScope, SharingStarted.Eagerly, 4)
    val appGridHorizontal: StateFlow<Boolean> = settingsRepository.appGridHorizontal.stateIn(viewModelScope, SharingStarted.Eagerly, false)
    val appGridRows: StateFlow<Int> = settingsRepository.appGridRows.stateIn(viewModelScope, SharingStarted.Eagerly, 0)
    val appGridPageDots: StateFlow<Boolean> = settingsRepository.appGridPageDots.stateIn(viewModelScope, SharingStarted.Eagerly, true)
    val appGridIconSizePercent: StateFlow<Int> = settingsRepository.appGridIconSizePercent.stateIn(viewModelScope, SharingStarted.Eagerly, 100)
    val appGridShowLabels: StateFlow<Boolean> = settingsRepository.appGridShowLabels.stateIn(viewModelScope, SharingStarted.Eagerly, true)
    val appGridBarPosition: StateFlow<AppGridBarPosition> =
        settingsRepository.appGridBarPosition.stateIn(viewModelScope, SharingStarted.Eagerly, AppGridBarPosition.BOTTOM)
    val appGridBarAppearance: StateFlow<ElementAppearance?> =
        settingsRepository.appGridBarAppearance.stateIn(viewModelScope, SharingStarted.Eagerly, null)
    val appGridFolderIds: StateFlow<List<Long>> = settingsRepository.appGridFolderIds.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val appGridFoldersAlphabetical: StateFlow<Boolean> =
        settingsRepository.appGridFoldersAlphabetical.stateIn(viewModelScope, SharingStarted.Eagerly, false)
    val appGridHideFolderApps: StateFlow<Boolean> =
        settingsRepository.appGridHideFolderApps.stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val appOverviewPageId: StateFlow<Long?> =
        pageContentRepository.appOverviewPageId.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    // ---- search function settings and filters ----

    val appListShowAzIndex: StateFlow<Boolean> =
        settingsRepository.appListShowAzIndex.stateIn(viewModelScope, SharingStarted.Eagerly, true)
    val searchHideStatusBar: StateFlow<Boolean> =
        settingsRepository.searchHideStatusBar.stateIn(viewModelScope, SharingStarted.Eagerly, true)
    val searchEngines: StateFlow<List<WebEngine>> =
        settingsRepository.searchEngines.stateIn(viewModelScope, SharingStarted.Eagerly, listOf(WebEngine.presets.first()))

    private val searchIncluded: StateFlow<Set<SearchCategory>> =
        settingsRepository.searchIncluded.stateIn(viewModelScope, SharingStarted.Eagerly, SearchCategory.entries.toSet())
    private val searchRemoved: StateFlow<Set<SearchCategory>> =
        settingsRepository.searchRemoved.stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())

    /** The search bar's categories in order, without the removed ones. */
    val searchRailHidden: StateFlow<Set<SearchCategory>> =
        settingsRepository.searchRailHidden.stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())
    val searchCategoryOrder: StateFlow<List<SearchCategory>> =
        combine(settingsRepository.searchCategoryOrder, searchRemoved) { order, removed -> order.filter { it !in removed } }
            .stateIn(viewModelScope, SharingStarted.Eagerly, SearchCategory.entries)

    /** Per-category icon color overrides (null entries fall back to [com.bisc.flauncher.ui.home.search.defaultColor]). */
    val categoryColors: StateFlow<Map<SearchCategory, Int?>> =
        combine(SearchCategory.entries.map { c -> settingsRepository.categoryColor(c).map { color -> c to color } }) { pairs -> pairs.toMap() }
            .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    val categoryIcons: StateFlow<Map<SearchCategory, String?>> =
        combine(SearchCategory.entries.map { c -> settingsRepository.categoryIcon(c).map { icon -> c to icon } }) { pairs -> pairs.toMap() }
            .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    fun setCategoryIcon(category: SearchCategory, icon: String?) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { settingsRepository.setCategoryIcon(category, icon) }
    }

    fun setCategoryColor(category: SearchCategory, color: Int) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { settingsRepository.setCategoryColor(category, color) }
    }
    val searchAiApps: StateFlow<List<String>> =
        settingsRepository.searchAiApps.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** The one category the results are narrowed to, or null to search every category enabled in the settings. */
    private val _searchFilter = MutableStateFlow<SearchCategory?>(null)
    val searchFilter: StateFlow<SearchCategory?> = _searchFilter.asStateFlow()

    /** The kinds the search was opened for (e.g. only apps from the App grid); null = all it searches. */
    private val _searchScope = MutableStateFlow<Set<SearchCategory>?>(null)
    val searchScope: StateFlow<Set<SearchCategory>?> = _searchScope.asStateFlow()

    val activeSearchCategories: StateFlow<Set<SearchCategory>> =
        combine(_searchFilter, searchIncluded, searchRemoved, _searchScope) { filter, included, removed, scope -> (filter?.let { setOf(it) } ?: scope ?: included) - removed }
            .stateIn(viewModelScope, SharingStarted.Eagerly, SearchCategory.entries.toSet())

    /** Searches everything again after a search opened for only some kinds. */
    fun clearSearchScope() {
        _searchScope.value = null
        _searchFilter.value = null
        refreshContactResults()
    }

    fun setSearchFilter(category: SearchCategory?) {
        if (_searchFilter.value == category) return
        _searchFilter.value = category
        refreshContactResults()
    }

    val searchCategoryRailLeft: StateFlow<Boolean> =
        settingsRepository.searchCategoryRailLeft.stateIn(viewModelScope, SharingStarted.Eagerly, false)
    val searchFavoriteIds: StateFlow<Set<String>> =
        settingsRepository.searchFavorites.map { it.toSet() }.stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())

    /** The favorites the search shows: picked ones first, then (depending on the mode) the most opened. */
    val searchFavoriteApps: StateFlow<List<AppInfo>> =
        combine(settingsRepository.searchFavorites, settingsRepository.appLaunchCounts, settingsRepository.searchFavoritesMode, labeledApps, appOverrides) { picked, counts, mode, apps, overrides ->
            // Favorites are part of the search function: an app switched off there, or only found by its
            // code, never shows among them.
            val byId = apps.filter { notInSearch(it.componentName.flattenToString(), overrides) != true }.associateBy { it.componentName.flattenToString() }
            val manual = if (mode == com.bisc.flauncher.data.model.SearchFavoritesMode.AUTO) emptyList() else picked.mapNotNull { byId[it] }
            val auto = if (mode == com.bisc.flauncher.data.model.SearchFavoritesMode.MANUAL) emptyList()
                else counts.entries.sortedByDescending { it.value }.mapNotNull { byId[it.key] }
            (manual + auto).distinct().take(com.bisc.flauncher.data.model.SEARCH_FAVORITES_MAX)
        }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    fun toggleSearchFavorite(app: AppInfo) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { settingsRepository.toggleSearchFavorite(app.componentName.flattenToString()) }
    }



    private fun notInSearch(id: String, overrides: Map<String, AppOverride>): Boolean? = overrides[id]?.let {
        it.hiddenFromSearch || it.revealMode == RevealMode.SEARCH_CODE
    }

    /** Apps the search function leaves out; their menu offers no favorite. */
    val notInSearchIds: StateFlow<Set<String>> =
        appOverrides.map { map -> map.filterValues { it.hiddenFromSearch || it.revealMode == RevealMode.SEARCH_CODE }.keys }
            .stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())

    val appListHeaderLetterAppearance: StateFlow<ElementAppearance> =
        settingsRepository.appListHeaderLetterAppearance.stateIn(
            viewModelScope, SharingStarted.Eagerly, ElementAppearance(fillMode = ElementFillMode.NONE, borderEnabled = true)
        )

    // ---- Search results ----

    val searchResults: StateFlow<List<AppInfo>> =
        combine(_searchQuery, labeledApps, appOverrides, activeSearchCategories) { query, apps, overrides, active ->
            val include = SearchCategory.APPS in active
            if (query.isBlank() || !include) emptyList() else matchApps(query, apps, overrides)
        }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private fun matchApps(query: String, apps: List<AppInfo>, overrides: Map<String, AppOverride>): List<AppInfo> {
        // hiddenFromSearch off the table entirely, code or not - it's the Text-search
        // toggle itself. Within what's left, SEARCH_CODE *replaces* name matching rather
        // than adding to it: the app only turns up for the exact code, never by name.
        val visible = apps.filter { overrides[it.componentName.flattenToString()]?.hiddenFromSearch != true }
        val nameMatches = visible.filter { app ->
            overrides[app.componentName.flattenToString()]?.revealMode != RevealMode.SEARCH_CODE &&
                matchesAllWordStarts(app.label, query)
        }.sortedWith(
            // Matches at a word start first, then inside a word, then with a typo; within each, the
            // ones whose name starts with the query.
            compareByDescending<AppInfo> { com.bisc.flauncher.util.searchScore(it.label, query) }
                .thenByDescending { foldForSearch(it.label).startsWith(foldForSearch(query.trim())) }
        )
        val codeMatches = visible.filter { app ->
            val override = overrides[app.componentName.flattenToString()]
            override?.revealMode == RevealMode.SEARCH_CODE && !override.revealCode.isNullOrBlank() &&
                override.revealCode.trim().equals(query.trim(), ignoreCase = true)
        }
        return (nameMatches + codeMatches).distinctBy { it.componentName }
    }

    val calculatorResult: StateFlow<String?> =
        _searchQuery.map { query ->
            if (looksLikeCalculatorExpression(query)) {
                evaluateCalculatorExpression(query)?.let(::formatCalculatorResult)
            } else {
                null
            }
        }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val converterResult: StateFlow<String?> =
        _searchQuery.map { query -> com.bisc.flauncher.util.tryConvert(query) }
            .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val _contactResults = MutableStateFlow<List<ContactInfo>>(emptyList())
    val contactResults: StateFlow<List<ContactInfo>> = _contactResults.asStateFlow()

    private val _contactsPermissionGranted = MutableStateFlow(contactsRepository.hasPermission())
    val contactsPermissionGranted: StateFlow<Boolean> = _contactsPermissionGranted.asStateFlow()

    // hasShortcutHostPermission() is a real Binder call to system_server; reading it here once (at
    // startup) instead of synchronously on every quick-overview open keeps that IPC off the opening
    // animation's frames, where an occasional slow call was enough to cause a visible stutter.
    private val _hasShortcutHostPermission = MutableStateFlow(shortcutRepository.hasPermission())
    val hasShortcutHostPermission: StateFlow<Boolean> = _hasShortcutHostPermission.asStateFlow()

    // ---- Content data: folders, notes, places, websites, shortcuts ----

    /** The widgets of each page's Panel and Dock, top to bottom, by the row's id. */
    val rowWidgets: StateFlow<Map<Long, List<com.bisc.flauncher.data.model.FolderItem>>> =
        combine(pageContentRepository.rows, folderRepository.folderItems) { rows, items ->
            val byFolder = items.filter { it.type.isWidget }.groupBy { it.folderId }
            rows.filter { it.holdsWidgets }.associate { row ->
                row.id to (row.payload.toLongOrNull()?.let { byFolder[it] }.orEmpty().sortedBy { it.orderIndex })
            }
        }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    /** What each Element-Box in a folder or the Panel shows. */
    val boxFolders: StateFlow<Map<Long, Folder>> =
        folderRepository.boxFolders.stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    /** The folder with the widgets of the Panel or Dock row [rowId], made on first use. */
    suspend fun holderFolderId(rowId: Long): Long? = folderRepository.holderFolderId(rowId)

    fun addRowWidget(rowId: Long, kind: String, spanY: Int) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) {
            folderRepository.holderFolderId(rowId)?.let { folderRepository.addWidgetToFolder(it, kind, spanY) }
        }
    }

    /** An Element-Box in a Panel or Dock; [onAdded] gets their folder and the new item, to open its editor. */
    fun addRowElementBox(rowId: Long, onAdded: (folderId: Long, itemId: Long) -> Unit) {
        viewModelScope.launch {
            val folderId = kotlinx.coroutines.withContext(kotlinx.coroutines.NonCancellable) { folderRepository.holderFolderId(rowId) } ?: return@launch
            val itemId = kotlinx.coroutines.withContext(kotlinx.coroutines.NonCancellable) { folderRepository.addElementBoxToFolder(folderId) }
            onAdded(folderId, itemId)
        }
    }

    val folders: StateFlow<List<Folder>> =
        folderRepository.folders.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** Each folder's items. */
    val folderIconsInSearch: StateFlow<Boolean> =
        settingsRepository.folderIconsInSearch.stateIn(viewModelScope, SharingStarted.Eagerly, true)

    val folderItemsByFolder: StateFlow<Map<Long, List<FolderItem>>> =
        folderRepository.folderItems.map { items -> items.groupBy { it.folderId } }
            .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    private val _openFolderPath = MutableStateFlow<List<Long>>(emptyList())
    val openFolderPath: StateFlow<List<Long>> = _openFolderPath.asStateFlow()

    val notes: StateFlow<List<Note>> =
        noteRepository.notes.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val savedMapTargets: StateFlow<List<SavedMapTarget>> =
        mapsRepository.targets.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val pinnedWebsites: StateFlow<List<PinnedWebsite>> =
        websiteRepository.websites.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val actionButtons: StateFlow<List<com.bisc.flauncher.data.model.ActionButton>> =
        actionButtonRepository.actionButtons.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val pinnedShortcuts: StateFlow<List<PinnedShortcut>> =
        shortcutRepository.pinnedShortcuts.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _shortcutAppPickerOpen = MutableStateFlow(false)
    val shortcutAppPickerOpen: StateFlow<Boolean> = _shortcutAppPickerOpen.asStateFlow()

    private val _shortcutPickerForApp = MutableStateFlow<AppInfo?>(null)
    val shortcutPickerForApp: StateFlow<AppInfo?> = _shortcutPickerForApp.asStateFlow()

    private val _availableShortcuts = MutableStateFlow<List<ShortcutInfo>>(emptyList())
    val availableShortcuts: StateFlow<List<ShortcutInfo>> = _availableShortcuts.asStateFlow()

    // ---- Widget data: weather, music, system widgets ----

    val weather: StateFlow<WeatherSnapshot?> =
        weatherRepository.snapshot.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val nowPlaying: StateFlow<NowPlayingInfo?> = nowPlayingRepository.nowPlaying

    private val _notificationAccessGranted = MutableStateFlow(nowPlayingRepository.hasPermission())
    val notificationAccessGranted: StateFlow<Boolean> = _notificationAccessGranted.asStateFlow()

    private val _systemWidgetPickerOpenForPage = MutableStateFlow<Long?>(null)
    val systemWidgetPickerOpenForPage: StateFlow<Long?> = _systemWidgetPickerOpenForPage.asStateFlow()
    private val _systemWidgetPickerOpenForFolder = MutableStateFlow<Long?>(null)
    val systemWidgetPickerOpenForFolder: StateFlow<Long?> = _systemWidgetPickerOpenForFolder.asStateFlow()

    private val _pendingBindIntent = MutableStateFlow<Intent?>(null)
    val pendingBindIntent: StateFlow<Intent?> = _pendingBindIntent.asStateFlow()

    private val _pendingConfigureIntent = MutableStateFlow<Intent?>(null)
    val pendingConfigureIntent: StateFlow<Intent?> = _pendingConfigureIntent.asStateFlow()

    private var inFlightSystemWidget: InFlightSystemWidget? = null

    init {
        viewModelScope.launch { com.bisc.flauncher.ui.home.LauncherCategories.openRequests.collect { openCategories(it) } }
        viewModelScope.launch { settingsRepository.ensureLaunchTrackingSince() }
    }

    init {
        viewModelScope.launch { settingsRepository.separateRailFollowers() }
        viewModelScope.launch { pageContentRepository.ensureSeeded() }
        viewModelScope.launch {
            _installedApps.value = installedAppsRepository.getLaunchableApps()
            installedAppsRepository.packageChanges().collectLatest {
                _installedApps.value = installedAppsRepository.getLaunchableApps()
            }
        }
        viewModelScope.launch {
            snapshotFlow { appIconLoader.revision }
                .combine(_installedApps) { _, apps -> apps }
                .collectLatest { apps -> if (apps.isNotEmpty()) appIconLoader.warm(apps.map { it.componentName }) }
        }
    }

    /** Apps the music widget shows (empty = every app), pushed straight into the media session reader. */
    val musicSources: StateFlow<Set<String>> =
        settingsRepository.musicSources.stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())

    fun setMusicSources(packages: Set<String>) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { settingsRepository.setMusicSources(packages) }
    }

    init {
        viewModelScope.launch { settingsRepository.musicSources.collect { nowPlayingRepository.setAllowedSources(it) } }
    }

    val musicCoverRounded: StateFlow<Boolean> =
        settingsRepository.musicCoverRounded.stateIn(viewModelScope, SharingStarted.Eagerly, false)

    fun setMusicCoverRounded(rounded: Boolean) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { settingsRepository.setMusicCoverRounded(rounded) }
    }

    fun refreshWidgetData() {
        nowPlayingRepository.refresh()
        _notificationAccessGranted.value = nowPlayingRepository.hasPermission()
    }

    fun toggleNowPlaying() = nowPlayingRepository.togglePlayPause()
    fun skipNext() = nowPlayingRepository.skipNext()
    fun skipPrevious() = nowPlayingRepository.skipPrevious()
    fun seekNowPlaying(positionMs: Long) = nowPlayingRepository.seekTo(positionMs)
    fun sendNowPlayingCustomAction(id: String) = nowPlayingRepository.sendCustomAction(id)
    fun selectNowPlayingPlayer(packageName: String) = nowPlayingRepository.selectPlayer(packageName)
    fun openNowPlayingPlayer() = nowPlayingRepository.openPlayer()

    // ---- Notes, places, websites, shortcuts ----

    fun saveNote(note: Note, onSaved: (Long) -> Unit = {}) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { onSaved(noteRepository.save(note)) }
    }

    fun deleteNote(note: Note) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { noteRepository.delete(note) }
    }

    fun reorderNotes(ordered: List<Note>) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { noteRepository.reorder(ordered) }
    }

    fun addMapTarget(label: String, lat: Double, lon: Double, address: String = "") {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { mapsRepository.add(label, lat, lon, address) }
    }

    fun addWebsite(label: String, url: String) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { websiteRepository.add(label, url) }
    }

    fun loadShortcutIcon(info: ShortcutInfo) = shortcutRepository.loadIcon(info)

    /** An app's own shortcuts, for its long-press menu. */
    suspend fun appShortcutsFor(packageName: String): List<ShortcutInfo> = shortcutRepository.shortcutsFor(packageName)

    fun launchAppShortcut(packageName: String, shortcutId: String) = shortcutRepository.launch(packageName, shortcutId)

    fun openShortcutAppPicker() {
        _shortcutAppPickerOpen.value = true
    }

    fun dismissShortcutAppPicker() {
        _shortcutAppPickerOpen.value = false
    }

    fun selectShortcutSourceApp(app: AppInfo) {
        _shortcutAppPickerOpen.value = false
        _shortcutPickerForApp.value = app
        viewModelScope.launch { _availableShortcuts.value = shortcutRepository.shortcutsFor(app.componentName.packageName) }
    }

    fun dismissShortcutPicker() {
        _shortcutPickerForApp.value = null
        _availableShortcuts.value = emptyList()
    }

    fun pinShortcut(info: ShortcutInfo) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) {
            shortcutRepository.pin(info)
            dismissShortcutPicker()
        }
    }

    fun launchShortcut(shortcut: PinnedShortcut) {
        shortcutRepository.launch(shortcut)
    }

    fun launchShortcut(packageName: String, shortcutId: String) {
        shortcutRepository.launch(packageName, shortcutId)
    }

    // ---- Contacts ----

    fun refreshContactsPermission() {
        val granted = contactsRepository.hasPermission()
        _contactsPermissionGranted.value = granted
        if (granted) refreshContactResults()
    }

    private fun refreshContactResults() {
        val query = _searchQuery.value
        val active = (_searchFilter.value?.let { setOf(it) } ?: _searchScope.value ?: searchIncluded.value) - searchRemoved.value
        if (query.length < 2 || SearchCategory.CONTACTS !in active) {
            _contactResults.value = emptyList()
            return
        }
        viewModelScope.launch { _contactResults.value = contactsRepository.search(query) }
    }

    // --- Pinned contacts --- A curated list ([PinnedContact]) that contact entries pick from.

    val pinnedContacts: StateFlow<List<PinnedContact>> =
        contactsRepository.pinnedContacts.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _contactPickerOpen = MutableStateFlow(false)
    val contactPickerOpen: StateFlow<Boolean> = _contactPickerOpen.asStateFlow()

    private val _contactPickerList = MutableStateFlow<List<ContactInfo>?>(null)
    val contactPickerList: StateFlow<List<ContactInfo>?> = _contactPickerList.asStateFlow()

    fun openContactPicker() {
        _contactPickerOpen.value = true
        _contactPickerList.value = null
        viewModelScope.launch { _contactPickerList.value = contactsRepository.getAll() }
    }

    fun dismissContactPicker() {
        _contactPickerOpen.value = false
        _contactPickerList.value = null
    }

    fun pinContact(contact: ContactInfo) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) {
            contactsRepository.pin(contact)
            dismissContactPicker()
        }
    }

    suspend fun loadContactPhoto(contactId: Long, photoUri: String?): ImageBitmap? =
        contactPhotoLoader.load(contactId, photoUri)

    val folderResults: StateFlow<List<Folder>> =
        combine(_searchQuery, folders, activeSearchCategories) { query, list, active ->
            val include = SearchCategory.FOLDERS in active
            if (query.isBlank() || !include) emptyList() else list.filter { matchesAllWordStarts(it.name, query) }
        }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** Categories whose name matches; "#" in front searches only them. */
    val categoryResults: StateFlow<List<com.bisc.flauncher.ui.home.search.CategoryHit>> =
        combine(_searchQuery, resolvedCategories, labeledApps, activeSearchCategories, appOverrides) { query, resolved, apps, active, overrides ->
            val q = query.trim().removePrefix("#").trim()
            if (q.isBlank() || SearchCategory.LABELS !in active) emptyList()
            else {
                val byComponent = apps.filter { notInSearch(it.componentName.flattenToString(), overrides) != true }
                    .associateBy { it.componentName.flattenToString() }
                resolved.filter { matchesAllWordStarts(it.category.name, q) }.map { r ->
                    com.bisc.flauncher.ui.home.search.CategoryHit(
                        category = r.category,
                        count = r.members.size,
                        apps = r.members.filter { it.type == GridItemType.APP }.mapNotNull { byComponent[it.payload] }
                    )
                }
            }
        }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val mapTargetResults: StateFlow<List<SavedMapTarget>> =
        combine(_searchQuery, savedMapTargets, activeSearchCategories) { query, list, active ->
            val include = SearchCategory.PLACES in active
            if (query.isBlank() || !include) emptyList()
            // From the start of each word of the name or address, like every other category.
            else list.filter { matchesAllWordStarts(it.label + " " + it.address, query) }
        }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val websiteResults: StateFlow<List<PinnedWebsite>> =
        combine(_searchQuery, pinnedWebsites, activeSearchCategories) { query, list, active ->
            val include = SearchCategory.WEBSITES in active
            // By name, or by the site's address ("youtube" finds a link named "YT").
            if (query.isBlank() || !include) emptyList()
            else list.filter { matchesAllWordStarts(it.label, query) || matchesAllWordStarts(siteAddress(it.url), query) }
        }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    // Every installed app's shortcuts, re-read each time the search opens (apps change them).
    private val _appShortcuts = MutableStateFlow<List<PinnedShortcut>>(emptyList())

    /** The apps' own shortcuts plus the ones pinned as elements, matched by the shortcut's name or by
     *  its app's name together with it ("chrome tab"). */
    val shortcutResults: StateFlow<List<ShortcutResult>> =
        combine(_searchQuery, _appShortcuts, pinnedShortcuts, labeledApps, activeSearchCategories) { query, appShortcuts, pinned, apps, active ->
            val include = SearchCategory.SHORTCUTS in active
            if (query.isBlank() || !include) {
                emptyList<ShortcutResult>()
            } else {
                val appLabels = apps.associate { it.componentName.packageName to it.label }
                (appShortcuts + pinned)
                    .distinctBy { it.packageName to it.shortcutId }
                    .map { ShortcutResult(it, appLabels[it.packageName].orEmpty()) }
                    .filter { matchesAllWordStarts(it.shortcut.label, query) || matchesAllWordStarts(it.appLabel + " " + it.shortcut.label, query) }
            }
        }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    // ---- Overlay controls and search commands ----

    fun openOverview() {
        _isPanelOpen.value = true
        // Off the main thread and not awaited: keeps the cached value from going stale (e.g. after a
        // default-launcher change) without making the open animation wait on it.
        viewModelScope.launch(Dispatchers.Default) { _hasShortcutHostPermission.value = shortcutRepository.hasPermission() }
    }

    fun closeOverview() {
        _isPanelOpen.value = false
    }

    private val searchScopes: MutableMap<String, StateFlow<Set<SearchCategory>?>> =
        com.bisc.flauncher.data.model.SearchScopes.ALL_ENTRIES.associateWith { e ->
            settingsRepository.searchScope(e).stateIn(viewModelScope, SharingStarted.Eagerly, com.bisc.flauncher.data.model.SearchScopes.default(e))
        }.toMutableMap()

    /** What [entry] searches; a page's Dock field reads it while it is drawn, so a tap has it ready. */
    fun searchScopeOf(entry: String): StateFlow<Set<SearchCategory>?> = searchScopes.getOrPut(entry) {
        settingsRepository.searchScope(entry).stateIn(viewModelScope, SharingStarted.Eagerly, com.bisc.flauncher.data.model.SearchScopes.default(entry))
    }

    /** Opens the search function the way the page [entry] ([com.bisc.flauncher.data.model.SearchScopes]) is set to search. */
    fun openSearchFrom(entry: String) = openSearch(searchScopeOf(entry).value)

    /** Opens the search function; [scope] narrows it to some kinds (null or empty = all it searches). */
    fun openSearch(scope: Set<SearchCategory>? = null) {
        viewModelScope.launch {
            _appShortcuts.value = shortcutRepository.allShortcuts().map { info ->
                PinnedShortcut(packageName = info.`package`, shortcutId = info.id, label = (info.shortLabel ?: info.longLabel ?: info.id).toString())
            }
        }
        _isPanelOpen.value = false
        // The search backdrop is translucent, so the app overview must not stay open behind it.
        _appListOpen.value = false
        _appGridOpen.value = false
        _categoriesOpen.value = false
        _searchOpen.value = true
        _searchFilter.value = null
        _searchScope.value = scope?.takeIf { it.isNotEmpty() }
        refreshContactResults()
    }

    fun closeSearch() {
        _searchOpen.value = false
        _searchScope.value = null
        _searchQuery.value = ""
        _contactResults.value = emptyList()
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
        refreshContactResults()
    }

    /** [engineId] null = the first engine. */
    fun runWebSearchCommand(context: Context, engineId: String? = null) {
        val q = _searchQuery.value.trim()
        if (q.isEmpty()) return
        val engines = searchEngines.value
        val engine = engines.firstOrNull { it.id == engineId } ?: engines.firstOrNull() ?: WebEngine.presets.first()
        if (launchWebSearch(context, q, engine)) closeSearch()
    }

    fun runMapsCommand(context: Context) {
        val q = _searchQuery.value.trim()
        if (q.isEmpty()) return
        if (launchMapsQuery(context, q)) closeSearch()
    }

    /** [packageName] null = the first AI app. */
    fun runAiCommand(context: Context, packageName: String? = null) {
        val q = _searchQuery.value.trim()
        val app = packageName ?: searchAiApps.value.firstOrNull() ?: return
        if (q.isEmpty()) return
        launchAiApp(context, app, q)
        closeSearch()
    }


    // ---- Page and row editing ----

    // ---- The page map ----

    fun placePage(pageId: Long, spot: com.bisc.flauncher.data.model.MapSpot) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { pageContentRepository.placePage(pageId, spot) }
    }

    /** Off the map, with the pages that would lose their way to Home; returns how many went. */
    fun unplacePage(pageId: Long) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { pageContentRepository.unplacePage(pageId) }
    }

    suspend fun addPageAt(spot: com.bisc.flauncher.data.model.MapSpot): Long? = pageContentRepository.addPageAt(spot)

    fun setHomePage(pageId: Long) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { pageContentRepository.setHomePage(pageId) }
    }

    fun setPageEdgeImmediate(pageId: Long, immediate: Boolean) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { pageContentRepository.setPageEdgeImmediate(pageId, immediate) }
    }

    fun removePage(context: Context, page: LauncherPage) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) {
            val removedRows = pageContentRepository.removePage(page)
            if (removedRows != null) {
                removedRows.filter { it.type == PageRowType.SYSTEM_WIDGET }
                    .forEach { row -> row.payload.toIntOrNull()?.let { widgetHostManager.deleteId(it) } }
                // The folders with the widgets of its Dock and Panel go with it.
                removedRows.filter { it.holdsWidgets }.mapNotNull { it.payload.toLongOrNull() }.forEach { folderRepository.deleteFolderById(it) }
                settingsRepository.clearPageBackgroundConfig(page.id)
                settingsRepository.clearPageGlobalShade(page.id)
                BackgroundImageStore.delete(context, "page_${page.id}")
            }
        }
    }

    /** A page's background. The start pages show their part of the panorama while it is on; else, and
     *  on every other page (app list, ...), its own background or the one for all with its shade. */
    fun pageBackgroundConfig(pageId: Long): Flow<BackgroundConfig> =
        combine(
            settingsRepository.pageBackgroundOverride(pageId),
            settingsRepository.globalBackground,
            settingsRepository.pageGlobalShade(pageId),
            pageMap,
            settingsRepository.panoramaBackground
        ) { override, global, shade, map, panorama ->
            val slot = panoramaSlotOf(pageId, map)
            if (slot != null && panorama.isPanorama) panorama.copy(panoramaSlot = slot)
            else override ?: global.copy(shade = shade ?: global.shade, panorama = false)
        }.combine(settingsRepository.designPageColor) { config, design -> config.underDesign(design) }.distinctUntilChanged()

    val panoramaBackground: StateFlow<BackgroundConfig> =
        settingsRepository.panoramaBackground.stateIn(viewModelScope, SharingStarted.Eagerly, BackgroundConfig(source = com.bisc.flauncher.data.model.BackgroundSource.IMAGE))

    fun setPanoramaBackground(config: BackgroundConfig) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { settingsRepository.setPanoramaBackground(config) }
    }

    /** A Widgets page's part of the panorama, from its place on the map; null off the map. */
    fun panoramaSlotOf(pageId: Long, map: com.bisc.flauncher.data.model.PageMap): com.bisc.flauncher.data.model.PanoramaSlot? {
        val spot = map.spotOf(pageId) ?: return null
        if (map.pageAt(spot)?.kind != LauncherPageKind.ROWS) return null
        val (min, max) = map.bounds()
        return com.bisc.flauncher.data.model.PanoramaSlot(
            page = (spot.x - min.x).toFloat(), home = -min.x, count = max.x - min.x + 1,
            row = spot.y.toFloat(), rowsAbove = -min.y, rowsBelow = max.y
        )
    }

    fun pageBackgroundOverride(pageId: Long): Flow<BackgroundConfig?> = settingsRepository.pageBackgroundOverride(pageId)

    fun pageGlobalShade(pageId: Long): Flow<Float?> = settingsRepository.pageGlobalShade(pageId)

    fun setPageGlobalShade(pageId: Long, shade: Float) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { settingsRepository.setPageGlobalShade(pageId, shade) }
    }

    /** The search function screen's resolved backdrop, same rules as [pageBackgroundConfig]. */
    val searchBackground: StateFlow<BackgroundConfig> =
        combine(
            settingsRepository.searchBackgroundOverride,
            settingsRepository.globalBackground,
            settingsRepository.searchGlobalShade,
            settingsRepository.designPageColor
        ) { override, global, shade, design ->
            (override ?: global.copy(shade = shade ?: global.shade, panorama = false)).underDesign(design)
        }.stateIn(viewModelScope, SharingStarted.Eagerly, BackgroundConfig())

    /** Back to each page's own background while the design stays. */
    fun dropDesignPageColor() {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { settingsRepository.setDesignPageColor(null) }
    }

    fun setPageBackgroundConfig(pageId: Long, config: BackgroundConfig) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { settingsRepository.setPageBackgroundConfig(pageId, config) }
    }

    fun clearPageBackgroundConfig(pageId: Long) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { settingsRepository.clearPageBackgroundConfig(pageId) }
    }


    fun renamePage(pageId: Long, name: String?) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { pageContentRepository.renamePage(pageId, name) }
    }

    fun setPageIcon(pageId: Long, glyph: PageIconGlyph?, backgroundColor: Int?, iconColor: Int?) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { pageContentRepository.setPageIcon(pageId, glyph?.name, backgroundColor, iconColor) }
    }

    fun addWidgetRow(pageId: Long, kind: String, spanY: Int) {
        val candidate = PageRow(pageId = pageId, orderIndex = 0, type = PageRowType.WIDGET, payload = kind, spanY = spanY)
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) {
            if (pageContentRepository.wouldOverflow(pageId, candidate)) {
                _pendingOverflowAdd.value = PendingOverflowAdd.WidgetRow(pageId, kind, spanY)
            } else {
                pageContentRepository.addWidgetRow(pageId, kind, spanY)
            }
        }
    }

    /** How many row units are still free on [pageId], for the size choice of a new widget. */
    suspend fun freeRowUnits(pageId: Long): Int = pageContentRepository.freeRowUnits(pageId)

    fun addElementBox(pageId: Long) {
        val candidate = PageRow(pageId = pageId, orderIndex = 0, type = PageRowType.ELEMENT_BOX, columns = GridConstants.DEFAULT_ELEMENT_BOX_COLUMNS)
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) {
            if (pageContentRepository.wouldOverflow(pageId, candidate)) {
                _pendingOverflowAdd.value = PendingOverflowAdd.ElementBox(pageId)
            } else {
                pageContentRepository.addElementBox(pageId)
            }
        }
    }

    /** A would-be apps/widget row that doesn't fit this page as-is: offer a new page for it instead
     *  of silently relocating something there, [wouldOverflow]-gated in
     *  [addElementBox]/[addWidgetRow]. Resolved by [confirmPendingOverflowAdd]/[cancelPendingOverflowAdd]. */
    sealed class PendingOverflowAdd {
        data class ElementBox(val pageId: Long) : PendingOverflowAdd()
        data class WidgetRow(val pageId: Long, val kind: String, val spanY: Int) : PendingOverflowAdd()
    }

    val pendingOverflowAdd: StateFlow<PendingOverflowAdd?> get() = _pendingOverflowAdd
    private val _pendingOverflowAdd = MutableStateFlow<PendingOverflowAdd?>(null)

    fun confirmPendingOverflowAdd() {
        val pending = _pendingOverflowAdd.value ?: return
        _pendingOverflowAdd.value = null
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) {
            when (pending) {
                is PendingOverflowAdd.ElementBox -> pageContentRepository.addElementBox(pending.pageId)
                is PendingOverflowAdd.WidgetRow -> pageContentRepository.addWidgetRow(pending.pageId, pending.kind, pending.spanY)
            }
        }
    }

    fun cancelPendingOverflowAdd() {
        _pendingOverflowAdd.value = null
    }

    fun setRowSpanY(row: PageRow, spanY: Int) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { pageContentRepository.setRowSpanY(row, spanY) }
    }

    fun setRowHeightPx(row: PageRow, heightPx: Int?) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { pageContentRepository.setRowHeightPx(row, heightPx) }
    }

    fun setRowAppearance(row: PageRow, appearance: ElementAppearance) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { pageContentRepository.setRowAppearance(row, appearance) }
    }

    /** The Dock's and Panel's slots are fixed positions: an entry added from a tapped empty slot
     *  goes into exactly that slot (its orderIndex), instead of after the last entry. */
    private val pendingRowSlots = mutableMapOf<Long, Int>()

    /** Rows the Dock or Panel gets once the entry for a slot of its new row is really added. */
    private val pendingRowShapes = mutableMapOf<Long, List<Int>>()

    fun reserveRowSlot(pageRowId: Long, slot: Int?, grownRows: List<Int>? = null) {
        if (slot == null) pendingRowSlots.remove(pageRowId) else pendingRowSlots[pageRowId] = slot
        if (grownRows == null) pendingRowShapes.remove(pageRowId) else pendingRowShapes[pageRowId] = grownRows
    }

    private suspend fun takeRowSlot(pageRowId: Long): Int? {
        pendingRowShapes.remove(pageRowId)?.let { pageContentRepository.setRowShapeById(pageRowId, it) }
        return pendingRowSlots.remove(pageRowId)
    }

    /** New rows and places in a folder, from its content editor. */
    fun applyFolderLayout(folderId: Long, rows: List<Int>?, orderIndexes: Map<Long, Int>) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { folderRepository.applyLayout(folderId, rows, orderIndexes) }
    }

    /** New rows and slots in the Dock or the Panel, with the Panel's widgets in [widgetFolderId]. */
    fun applyRowLayout(rowId: Long, rows: List<Int>?, slots: Map<Long, Int>, widgetFolderId: Long? = null, widgetIndexes: Map<Long, Int> = emptyMap()) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) {
            pageContentRepository.applyRowLayout(rowId, rows, slots)
            if (widgetFolderId != null) folderRepository.applyLayout(widgetFolderId, null, widgetIndexes)
        }
    }

    /** The next widget added to [folderId] goes to [index], after the rows and places given are written. */
    fun reserveFolderWidgetPlace(folderId: Long, rows: List<Int>?, orderIndexes: Map<Long, Int>, index: Int, spanY: Int?) =
        folderRepository.reserveWidgetPlace(folderId, com.bisc.flauncher.data.repository.FolderRepository.WidgetPlace(spanY) {
            folderRepository.applyLayout(folderId, rows, orderIndexes)
            index
        })

    /** Same for the Panel: its rows and entries live in [rowId], its widgets in [widgetFolderId]. */
    fun reservePanelWidgetPlace(rowId: Long, widgetFolderId: Long, rows: List<Int>?, slots: Map<Long, Int>, widgetIndexes: Map<Long, Int>, index: Int, spanY: Int?) =
        folderRepository.reserveWidgetPlace(widgetFolderId, com.bisc.flauncher.data.repository.FolderRepository.WidgetPlace(spanY) {
            pageContentRepository.applyRowLayout(rowId, rows, slots)
            folderRepository.applyLayout(widgetFolderId, null, widgetIndexes)
            index
        })

    /** A place for an app widget, kept until one is picked from the list, else forgotten. */
    private var stagedAppWidgetPlace: Pair<Long, () -> Unit>? = null

    fun stageAppWidgetPlace(folderId: Long, reserve: () -> Unit) {
        stagedAppWidgetPlace = folderId to reserve
    }

    fun saveRow(row: PageRow) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { pageContentRepository.saveRow(row) }
    }

    fun setRowEdgeToEdge(row: PageRow, edgeToEdge: Boolean) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { pageContentRepository.setRowEdgeToEdge(row, edgeToEdge) }
    }

    fun setRowCornerRadiusPercent(row: PageRow, percent: Int) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { pageContentRepository.setRowCornerRadiusPercent(row, percent) }
    }

    fun setRowColumns(row: PageRow, columns: Int) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { pageContentRepository.setRowColumns(row, columns) }
    }

    fun setRowClockStyle(row: PageRow, style: String) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { pageContentRepository.setRowClockStyle(row, style) }
    }

    fun setRowClockDateAction(row: PageRow, action: GestureAction) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { pageContentRepository.setRowClockDateAction(row, action) }
    }

    fun setRowClockTimeAction(row: PageRow, action: GestureAction) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { pageContentRepository.setRowClockTimeAction(row, action) }
    }

    fun setRowClockTimeFormat(row: PageRow, format: String) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { pageContentRepository.setRowClockTimeFormat(row, format) }
    }

    fun setRowClockDateFormat(row: PageRow, format: String) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { pageContentRepository.setRowClockDateFormat(row, format) }
    }

    fun setRowClockShowNextAlarm(row: PageRow, show: Boolean) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { pageContentRepository.setRowClockShowNextAlarm(row, show) }
    }

    fun setRowClockAlignment(row: PageRow, alignment: String) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { pageContentRepository.setRowClockAlignment(row, alignment) }
    }

    fun removeRow(row: PageRow) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) {
            pageContentRepository.removeRow(row)
            if (row.type == PageRowType.SYSTEM_WIDGET) {
                row.payload.toIntOrNull()?.let { widgetHostManager.deleteId(it) }
            }
        }
    }

    fun reorderRows(orderedRows: List<PageRow>) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { pageContentRepository.reorderRows(orderedRows) }
    }

    fun addAppEntryToRow(pageRowId: Long, app: AppInfo) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { pageContentRepository.addAppEntry(pageRowId, app.componentName.flattenToString(), orderIndex = takeRowSlot(pageRowId)) }
    }

    fun addExistingFolderToRow(pageRowId: Long, folderId: Long) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { pageContentRepository.addFolderEntry(pageRowId, folderId, orderIndex = takeRowSlot(pageRowId)) }
    }

    fun createFolderInRow(pageRowId: Long, name: String) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) {
            val folderId = folderRepository.createFolder(name)
            pageContentRepository.addFolderEntry(pageRowId, folderId, orderIndex = takeRowSlot(pageRowId))
        }
    }

    fun createStandaloneFolder(name: String, apps: List<AppInfo>) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) {
            val folderId = folderRepository.createFolder(name)
            apps.forEach { folderRepository.addItemToFolder(folderId, GridItemType.APP, it.componentName.flattenToString()) }
        }
    }

    fun addShortcutEntryToRow(pageRowId: Long, info: ShortcutInfo) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) {
            val label = (info.shortLabel ?: info.longLabel ?: info.id).toString()
            pageContentRepository.addShortcutEntry(pageRowId, info.`package`, info.id, label, orderIndex = takeRowSlot(pageRowId))
            dismissShortcutPicker()
        }
    }

    fun addMapTargetEntryToRow(pageRowId: Long, targetId: Long) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { pageContentRepository.addMapTargetEntry(pageRowId, targetId, orderIndex = takeRowSlot(pageRowId)) }
    }

    fun addWebsiteEntryToRow(pageRowId: Long, websiteId: Long) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { pageContentRepository.addWebsiteEntry(pageRowId, websiteId, orderIndex = takeRowSlot(pageRowId)) }
    }

    fun addPageLinkEntryToRow(pageRowId: Long, pageId: Long) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { pageContentRepository.addPageLinkEntry(pageRowId, pageId, orderIndex = takeRowSlot(pageRowId)) }
    }

    /** Pinning a contact into a row also ensures a [PinnedContact] snapshot exists for it (name/photo
     *  cached, not a live content-resolver lookup on every render) - the same mechanism search's own
     *  contact pinning already uses, just reused here instead of invented twice. */
    fun addContactEntryToRow(pageRowId: Long, contact: ContactInfo) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) {
            contactsRepository.pin(contact)
            pageContentRepository.addContactEntry(pageRowId, contact.id, orderIndex = takeRowSlot(pageRowId))
        }
    }

    fun addCategoryEntryToRow(pageRowId: Long, categoryId: Long) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { pageContentRepository.addCategoryEntry(pageRowId, categoryId, orderIndex = takeRowSlot(pageRowId)) }
    }

    fun addActionButtonEntryToRow(pageRowId: Long, actionButtonId: Long) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { pageContentRepository.addActionButtonEntry(pageRowId, actionButtonId, orderIndex = takeRowSlot(pageRowId)) }
    }

    /** Puts a place, link or action button into a row (Dock, Panel, element box) like its own "+" does. */
    fun addElementToRow(pageRowId: Long, type: GridItemType, payload: String) {
        if (type == GridItemType.APP) {
            viewModelScope.launch(kotlinx.coroutines.NonCancellable) { pageContentRepository.addAppEntry(pageRowId, payload, orderIndex = takeRowSlot(pageRowId)) }
            return
        }
        val id = payload.toLongOrNull() ?: return
        when (type) {
            GridItemType.FOLDER -> addExistingFolderToRow(pageRowId, id)
            GridItemType.CATEGORY -> addCategoryEntryToRow(pageRowId, id)
            GridItemType.ACTION_BUTTON -> addActionButtonEntryToRow(pageRowId, id)
            GridItemType.MAP_TARGET -> addMapTargetEntryToRow(pageRowId, id)
            GridItemType.WEBSITE -> addWebsiteEntryToRow(pageRowId, id)
            else -> Unit
        }
    }

    fun addElementToFolder(folderId: Long, type: GridItemType, payload: String) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { folderRepository.addItemToFolder(folderId, type, payload) }
    }

    private val _actionButtonRequests = kotlinx.coroutines.flow.MutableSharedFlow<com.bisc.flauncher.data.model.ActionButton>(extraBufferCapacity = 1)

    /** Action buttons tapped where the home screen's own handler isn't at hand (categories). */
    val actionButtonRequests: kotlinx.coroutines.flow.SharedFlow<com.bisc.flauncher.data.model.ActionButton> = _actionButtonRequests

    fun requestActionButton(button: com.bisc.flauncher.data.model.ActionButton) {
        _actionButtonRequests.tryEmit(button)
    }

    fun setRowPillMode(row: PageRow, pillMode: Boolean) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { pageContentRepository.setRowPillMode(row, pillMode) }
    }

    fun setPanelRowColumns(row: PageRow, rows: List<Int>) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { pageContentRepository.setPanelRowColumns(row, rows) }
    }

    fun setDockRowColumns(row: PageRow, rows: List<Int>) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { pageContentRepository.setDockRowColumns(row, rows) }
    }

    fun setRowDockVisibilityMode(row: PageRow, mode: com.bisc.flauncher.data.model.DockVisibilityMode) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { pageContentRepository.setRowDockVisibilityMode(row, mode) }
    }

    fun setRowEnabled(row: PageRow, enabled: Boolean) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { pageContentRepository.setRowEnabled(row, enabled) }
    }

    fun setRowShowLabels(row: PageRow, showLabels: Boolean) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { pageContentRepository.setRowShowLabels(row, showLabels) }
    }

    fun addNewMapTargetToRow(pageRowId: Long, label: String, lat: Double, lon: Double, address: String = "") {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) {
            val targetId = mapsRepository.add(label, lat, lon, address)
            pageContentRepository.addMapTargetEntry(pageRowId, targetId, orderIndex = takeRowSlot(pageRowId))
        }
    }

    fun addNewWebsiteToRow(pageRowId: Long, label: String, url: String) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) {
            val websiteId = websiteRepository.add(label, url)
            pageContentRepository.addWebsiteEntry(pageRowId, websiteId, orderIndex = takeRowSlot(pageRowId))
        }
    }

    /** Takes [entry] out of its row. A folder only leaves that place: it stays under Folders with
     *  everything in it, and can be put somewhere else again. */
    fun removeRowEntry(entry: RowEntry) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { pageContentRepository.removeEntry(entry) }
    }

    /** Moves [entry] one step by [delta]: in a row with fixed slots (Dock, Panel) to the next slot,
     *  swapping with what is there; otherwise one place along the order. */
    fun moveRowEntry(entry: RowEntry, delta: Int, rowEntries: List<RowEntry>, fixedSlots: Boolean, slotCount: Int) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) {
            if (fixedSlots) {
                val to = (entry.orderIndex + delta).coerceIn(0, (slotCount - 1).coerceAtLeast(0))
                pageContentRepository.moveEntryToSlot(entry, to, rowEntries)
            } else {
                val ordered = rowEntries.sortedBy { it.orderIndex }.toMutableList()
                val from = ordered.indexOfFirst { it.id == entry.id }
                val to = (from + delta).coerceIn(0, ordered.lastIndex)
                if (from < 0 || from == to) return@launch
                ordered.add(to, ordered.removeAt(from))
                pageContentRepository.reorderEntries(ordered)
            }
        }
    }

    fun reorderRowEntries(orderedEntries: List<RowEntry>) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { pageContentRepository.reorderEntries(orderedEntries) }
    }

    // ---- System widgets ----

    fun installedSystemWidgetProviders(): List<AppWidgetProviderInfo> = widgetHostManager.installedProviders()

    fun getSystemWidgetInfo(appWidgetId: Int): AppWidgetProviderInfo? = widgetHostManager.getInfo(appWidgetId)

    fun createSystemWidgetView(appWidgetId: Int, info: AppWidgetProviderInfo, dark: Boolean, reuse: Boolean = false): AppWidgetHostView =
        if (reuse) widgetHostManager.obtainHomeHostView(appWidgetId, info, dark)
        else widgetHostManager.createHostView(appWidgetId, info, dark)

    fun updateSystemWidgetSize(appWidgetId: Int, hostView: AppWidgetHostView, widthDp: Int, heightDp: Int) =
        widgetHostManager.updateHostViewSize(appWidgetId, hostView, widthDp, heightDp)

    fun openSystemWidgetPicker(pageId: Long) {
        _systemWidgetPickerOpenForPage.value = pageId
    }

    fun openSystemWidgetPickerForFolder(folderId: Long) {
        _systemWidgetPickerOpenForFolder.value = folderId
    }

    fun dismissSystemWidgetPicker() {
        _systemWidgetPickerOpenForPage.value = null
        _systemWidgetPickerOpenForFolder.value = null
        stagedAppWidgetPlace = null
    }

    /** Where a newly added app widget goes: a page (as its own row) or a folder (as a folder widget). */
    sealed interface SystemWidgetTarget {
        data class Page(val pageId: Long) : SystemWidgetTarget
        data class Folder(val folderId: Long) : SystemWidgetTarget
    }

    fun startAddSystemWidget(pageId: Long, provider: AppWidgetProviderInfo) = startAddSystemWidget(SystemWidgetTarget.Page(pageId), provider)

    fun startAddSystemWidgetToFolder(folderId: Long, provider: AppWidgetProviderInfo) {
        stagedAppWidgetPlace?.takeIf { it.first == folderId }?.second?.invoke()
        stagedAppWidgetPlace = null
        startAddSystemWidget(SystemWidgetTarget.Folder(folderId), provider)
    }

    /** An app widget that did not come: its reserved place is let go. */
    private fun forgetWidgetPlace(target: SystemWidgetTarget) {
        if (target is SystemWidgetTarget.Folder) folderRepository.reserveWidgetPlace(target.folderId, null)
    }

    private fun startAddSystemWidget(target: SystemWidgetTarget, provider: AppWidgetProviderInfo) {
        dismissSystemWidgetPicker()
        val appWidgetId = widgetHostManager.allocateId()
        if (widgetHostManager.tryBindWithoutConfirmation(appWidgetId, provider)) {
            proceedAfterBind(target, appWidgetId, provider)
        } else {
            inFlightSystemWidget = InFlightSystemWidget(target, appWidgetId, provider)
            _pendingBindIntent.value = Intent(AppWidgetManager.ACTION_APPWIDGET_BIND).apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, provider.provider)
            }
        }
    }

    fun onSystemWidgetBindResult(granted: Boolean) {
        _pendingBindIntent.value = null
        val pending = inFlightSystemWidget ?: return
        if (!granted) {
            widgetHostManager.deleteId(pending.appWidgetId)
            inFlightSystemWidget = null
            forgetWidgetPlace(pending.target)
            return
        }
        proceedAfterBind(pending.target, pending.appWidgetId, pending.provider)
    }

    private fun proceedAfterBind(target: SystemWidgetTarget, appWidgetId: Int, provider: AppWidgetProviderInfo) {
        val configureComponent = provider.configure
        if (configureComponent != null) {
            inFlightSystemWidget = InFlightSystemWidget(target, appWidgetId, provider)
            _pendingConfigureIntent.value = Intent(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE).apply {
                component = configureComponent
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            }
        } else {
            inFlightSystemWidget = null
            placeSystemWidget(target, appWidgetId)
        }
    }

    fun onSystemWidgetConfigureResult(success: Boolean) {
        _pendingConfigureIntent.value = null
        val pending = inFlightSystemWidget ?: return
        inFlightSystemWidget = null
        if (!success) {
            widgetHostManager.deleteId(pending.appWidgetId)
            forgetWidgetPlace(pending.target)
            return
        }
        placeSystemWidget(pending.target, pending.appWidgetId)
    }

    private fun placeSystemWidget(target: SystemWidgetTarget, appWidgetId: Int) {
        viewModelScope.launch {
            when (target) {
                is SystemWidgetTarget.Page -> pageContentRepository.addSystemWidgetRow(target.pageId, appWidgetId, spanY = 2)
                is SystemWidgetTarget.Folder -> folderRepository.addSystemWidgetToFolder(target.folderId, appWidgetId, spanY = 2)
            }
        }
    }

    private data class InFlightSystemWidget(
        val target: SystemWidgetTarget,
        val appWidgetId: Int,
        val provider: AppWidgetProviderInfo
    )

    // ---- Folders ----

    fun openFolder(folderId: Long) {
        _openFolderPath.value = _openFolderPath.value + folderId
    }

    fun closeFolder() {
        _openFolderPath.value = _openFolderPath.value.dropLast(1)
    }

    fun closeAllFolders() {
        _openFolderPath.value = emptyList()
    }

    fun renameFolder(folder: Folder, newName: String) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { folderRepository.renameFolder(folder, newName) }
    }

    fun loadPackIcon(iconPackPackage: String, drawableName: String): ImageBitmap? =
        appIconLoader.loadPackIcon(iconPackPackage, drawableName)

    fun launchFolderShortcut(payload: String) {
        val parts = payload.split("|")
        if (parts.size >= 2) shortcutRepository.launch(parts[0], parts[1])
    }

    fun moveFolderItemToSlot(item: FolderItem, slot: Int) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { folderRepository.moveToSlot(item, slot) }
    }

    fun reserveFolderSlot(folderId: Long, slot: Int?) = folderRepository.reserveSlot(folderId, slot)

    fun saveFolderItems(items: List<FolderItem>) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { folderRepository.saveItems(items) }
    }

    fun createFolderInRowAndOpen(pageRowId: Long, name: String, onCreated: (Long) -> Unit) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) {
            val folderId = folderRepository.createFolder(name)
            pageContentRepository.addFolderEntry(pageRowId, folderId, orderIndex = takeRowSlot(pageRowId))
            onCreated(folderId)
        }
    }

    /** A widget of the Panel removed from its content editor. */
    fun removePanelWidget(item: FolderItem) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { folderRepository.removeFolderItem(item) }
    }

    fun reorderFolderItems(orderedItems: List<FolderItem>) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { folderRepository.reorderItems(orderedItems) }
    }

    fun removeFromFolder(item: FolderItem) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) {
            val folderDeleted = folderRepository.removeFolderItem(item)
            if (folderDeleted) {
                closeFolder()
                val rowEntry = rowEntriesByRow.value.values.flatten()
                    .find { it.type == GridItemType.FOLDER && it.payload == item.folderId.toString() }
                if (rowEntry != null) {
                    pageContentRepository.removeEntry(rowEntry)
                } else {
                    val parentEntry = folderItemsByFolder.value.values.flatten()
                        .find { it.type == GridItemType.FOLDER && it.payload == item.folderId.toString() }
                    parentEntry?.let { folderRepository.removeFolderItem(it) }
                }
            }
        }
    }
}

/** A link's host without "www." for matching ("https://www.youtube.com/x" -> "youtube.com"). */
private fun siteAddress(url: String): String =
    runCatching { url.trim().toUri().host }.getOrNull()?.removePrefix("www.") ?: url

/** What a folder that follows a category can show: contacts have no cell in folders. */
