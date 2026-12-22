package com.bisc.flauncher.data.repository

import androidx.core.net.toUri
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.MediaStore
import com.bisc.flauncher.R
import com.bisc.flauncher.data.db.RowEntryDao
import com.bisc.flauncher.data.db.LauncherPageDao
import com.bisc.flauncher.data.db.PageRowDao
import com.bisc.flauncher.data.model.ActionButton
import com.bisc.flauncher.data.model.ActionButtonActionType
import com.bisc.flauncher.data.model.RowEntry
import com.bisc.flauncher.data.model.BackgroundConfig
import com.bisc.flauncher.data.model.BackgroundSource
import com.bisc.flauncher.data.model.ColorFill
import com.bisc.flauncher.data.model.GestureAction
import com.bisc.flauncher.data.model.GestureActionType
import com.bisc.flauncher.data.model.GridConstants
import com.bisc.flauncher.data.model.GridItemType
import com.bisc.flauncher.data.model.HomeGesture
import com.bisc.flauncher.data.model.LauncherPage
import com.bisc.flauncher.data.model.LauncherPageKind
import com.bisc.flauncher.data.model.ElementAppearance
import com.bisc.flauncher.data.model.PageRow
import com.bisc.flauncher.data.model.PageRowType
import com.bisc.flauncher.data.model.withAppearance
import com.bisc.flauncher.data.model.holdsWidgets
import com.bisc.flauncher.data.model.withDockRows
import com.bisc.flauncher.data.model.withPanelRows
import com.bisc.flauncher.data.model.WidgetKind
import com.bisc.flauncher.data.settings.SettingsRepository
import com.bisc.flauncher.util.BackgroundImageStore
import com.bisc.flauncher.ui.theme.backgroundColorFor
import com.bisc.flauncher.ui.theme.defaultBoxAppearanceFor
import com.bisc.flauncher.ui.theme.isDark
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import androidx.compose.ui.unit.dp

/** Pages, page rows and row entries, including seeding of the default pages. */
class PageContentRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val pageDao: LauncherPageDao,
    private val rowDao: PageRowDao,
    private val entryDao: RowEntryDao,
    private val settingsRepository: SettingsRepository,
    private val actionButtonRepository: ActionButtonRepository,
    private val folderItemDao: com.bisc.flauncher.data.db.FolderItemDao,
    private val folderDao: com.bisc.flauncher.data.db.FolderDao
) {
    val allPages: Flow<List<LauncherPage>> = pageDao.observeAll()

    /** Takes an element that no longer exists out of every row and folder. */
    suspend fun removeEntriesEverywhere(type: GridItemType, payload: String) {
        entryDao.deleteByTypeAndPayload(type, payload)
        folderItemDao.deleteByTypeAndPayload(type, payload)
    }

    val pages: Flow<List<LauncherPage>> = allPages.map { list -> list.filter { it.kind == LauncherPageKind.ROWS } }

    val appOverviewPageId: Flow<Long?> = allPages.map { list -> list.firstOrNull { it.kind == LauncherPageKind.APP_LIST }?.id }
    val appGridPageId: Flow<Long?> = allPages.map { list -> list.firstOrNull { it.kind == LauncherPageKind.APP_GRID }?.id }
    val rows: Flow<List<PageRow>> = rowDao.observeAll()
    val rowEntries: Flow<List<RowEntry>> = entryDao.observeAll()

    suspend fun ensureSeeded() {
        ensureGlobalBackgroundSeeded()
        if (settingsRepository.consumeCornerScaleChange()) {
            // Widgets still on the old slight default get the new one; the rest keeps its look roughly.
            fun converted(isWidget: Boolean, old: Int) = if (isWidget && old <= 10) com.bisc.flauncher.ui.theme.DEFAULT_WIDGET_CORNER_RADIUS_PERCENT else (old * 2).coerceAtMost(100)
            rowDao.updateAll(rowDao.observeAll().first().map { row ->
                when (row.type) {
                    PageRowType.WIDGET, PageRowType.SYSTEM_WIDGET -> row.copy(cornerRadiusPercent = converted(true, row.cornerRadiusPercent))
                    PageRowType.ELEMENT_BOX -> row.copy(cornerRadiusPercent = converted(false, row.cornerRadiusPercent))
                    else -> row
                }
            })
            folderItemDao.updateAll(folderItemDao.observeAll().first().map { item ->
                val widget = item.type == com.bisc.flauncher.data.model.GridItemType.WIDGET || item.type == com.bisc.flauncher.data.model.GridItemType.SYSTEM_WIDGET
                if (widget) item.copy(cornerRadiusPercent = converted(true, item.cornerRadiusPercent)) else item
            })
        }
        if (settingsRepository.consumeLegacyPagingButtons()) {
            rowDao.updateAll(rowDao.observeAll().first().map { it.copy(pagingButtons = true) })
            folderItemDao.updateAll(folderItemDao.observeAll().first().map { it.copy(pagingButtons = true) })
        }
        val existingHome = pageDao.getHomePage()
        val freshInstall = existingHome == null
        // Before anything is drawn from the theme (the Dock's default look below).
        if (freshInstall) settingsRepository.applyFreshInstallDefaults()
        val homeId = existingHome?.id ?: pageDao.insert(LauncherPage(orderIndex = 0, isHome = true)).also { newHomeId ->
            settingsRepository.setPageHideStatusBar(newHomeId, true)
        }
        val isDark = isDark()

        // Home starts with just the dock - no clock, no widgets. Widgets (the clock included) only
        // appear once the user opts in via "Widgets auf dem Homescreen aktivieren" in Settings, matching
        // the Discreet Launcher "empty home screen" principle this app is built on. The dock row's own
        // entries are plain RowEntry rows, same table/machinery as any other row. The dock deliberately
        // takes the *opposite* tone from the page (see defaultBoxAppearanceFor) so it reads as its own
        // distinct surface against the page behind it; borderEnabled here now means "show the top edge
        // line" (the dock panel is flush with the screen's bottom edge, so only that one edge can have
        // a border at all - see the dock panel rendering in HomeScreen.kt).
        val dockRowId = rowDao.getForPage(homeId).find { it.type == PageRowType.SEARCH_BAR }?.id
            ?: rowDao.insert(
                PageRow(pageId = homeId, orderIndex = 0, type = PageRowType.SEARCH_BAR, borderEnabled = true)
                    .withAppearance(defaultBoxAppearanceFor(isDark))
            )

        // Same structural pattern as the dock row above - a pinned bookend on Home, rendered as its
        // own floating overlay outside the pager (see HomeScreen's Panel AnimatedVisibility block)
        // rather than inline.
        if (rowDao.getForPage(homeId).none { it.type == PageRowType.PANEL }) {
            rowDao.insert(
                PageRow(pageId = homeId, orderIndex = 0, type = PageRowType.PANEL, borderEnabled = true)
                    .withAppearance(defaultBoxAppearanceFor(isDark))
            )
        }

        if (pageDao.getAppOverviewPage() == null) {
            val appOverviewId = pageDao.insert(
                LauncherPage(orderIndex = (pageDao.maxOrderIndex() ?: -1) + 1, isAppOverview = true, kind = LauncherPageKind.APP_LIST)
            )
            settingsRepository.setPageHideStatusBar(appOverviewId, true)
        }

        // Autonomous singleton, same pattern as the app overview above - exists and works whether or
        // not any dock slot links to it (unlike the old, now-deleted TEXT_SEARCH dock button, which
        // search *was*, predating today's ActionButton Element entirely).
        if (pageDao.getByKind(LauncherPageKind.SEARCH) == null) {
            val searchId = pageDao.insert(
                LauncherPage(orderIndex = (pageDao.maxOrderIndex() ?: -1) + 1, kind = LauncherPageKind.SEARCH)
            )
            settingsRepository.setPageHideStatusBar(searchId, true)
        }

        if (pageDao.getByKind(LauncherPageKind.APP_GRID) == null) {
            val gridId = pageDao.insert(
                LauncherPage(orderIndex = (pageDao.maxOrderIndex() ?: -1) + 1, kind = LauncherPageKind.APP_GRID)
            )
            settingsRepository.setPageHideStatusBar(gridId, true)
        }

        if (pageDao.getByKind(LauncherPageKind.CATEGORIES) == null) {
            val categoriesId = pageDao.insert(
                LauncherPage(orderIndex = (pageDao.maxOrderIndex() ?: -1) + 1, kind = LauncherPageKind.CATEGORIES)
            )
            settingsRepository.setPageHideStatusBar(categoriesId, true)
        }

        if (freshInstall) applyFreshInstallPages(homeId)

        // Gesture defaults, seeded with real page ids (SettingsRepository knows no page ids).
        // Guarded by "nothing configured yet" so this never clobbers a user's own choice.
        if (!settingsRepository.isGestureConfigured(HomeGesture.SWIPE_UP)) {
            pageDao.getAppOverviewPage()?.let { appOverview ->
                settingsRepository.setGestureAction(HomeGesture.SWIPE_UP, GestureAction(GestureActionType.PAGE, appOverview.id.toString()))
            }
        }
        // No default SWIPE_DOWN binding - the Panel claims plain swipe-down on the home content
        // outright whenever it's enabled (see HomeScreen's detectHomeGestures wiring).

        // Settings needs a default path from the home screen itself - otherwise, on a fresh install,
        // the only way in would be the system "App info" entry or the static app shortcut (both
        // outside this app's own UI). Long-press is free by default and matches the Android norm.
        if (!settingsRepository.isGestureConfigured(HomeGesture.LONG_PRESS)) {
            settingsRepository.setGestureAction(HomeGesture.LONG_PRESS, GestureAction(GestureActionType.SETTINGS, null))
        }

        // Fresh-install default: the dock (ALWAYS_VISIBLE by default, see PageRow.dockVisibilityMode)
        // arrives with 5 ready-to-use entries so it doesn't look sparse - Android Settings, Camera,
        // Browser and Phone (each resolved to this device's actual default handler via
        // resolveLauncherComponentFor, not a hardcoded package name, so it works the same across
        // OEM skins/emulators), plus a button back into FLauncher's own Settings. Only runs once
        // (dockRowId already had zero entries at that point), never re-applied once the user has
        // touched the row themselves.
        if (entryDao.countForRow(dockRowId) == 0) {
            var order = 0
            listOf(
                Intent(Intent.ACTION_DIAL),
                Intent(Intent.ACTION_SENDTO, "smsto:".toUri()),
                Intent(Intent.ACTION_VIEW, "https://".toUri()).addCategory(Intent.CATEGORY_BROWSABLE),
                Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)
            ).mapNotNull(::resolveLauncherComponentFor).distinct().forEach { component ->
                entryDao.insert(RowEntry(pageRowId = dockRowId, orderIndex = order++, type = GridItemType.APP, payload = component.flattenToString()))
            }
            val settingsButtonId = actionButtonRepository.add(
                ActionButton(label = context.getString(R.string.settings_title), actionType = ActionButtonActionType.LAUNCHER_SETTINGS)
            )
            entryDao.insert(RowEntry(pageRowId = dockRowId, orderIndex = order++, type = GridItemType.ACTION_BUTTON, payload = settingsButtonId.toString()))
        }

        giveDockAndPanelToEveryPage(homeId)

        // Self-healing check on every start: a page is one fixed screen, so anything that doesn't fit
        // moves on. A no-op once everything fits (the common case), so safe to run every time.
        pageDao.getAllOnce().filter { it.kind == LauncherPageKind.ROWS }.forEach { rebalancePageOverflow(it.id) }
    }

    /** Every Widgets page has a Dock and a Panel of its own; a page without them gets copies of
     *  Home's. The first time, Home's Panel takes over the one folder all Panels' widgets were in, and
     *  a search field or empty row that stood in for a Dock that was off becomes the Dockart of a Dock
     *  that is on. */
    private suspend fun giveDockAndPanelToEveryPage(homeId: Long) {
        val firstTime = !settingsRepository.dockPerPageDone.first()
        if (firstTime) {
            val shared = settingsRepository.panelWidgetFolderId.first()
            rowDao.getForPage(homeId).find { it.type == PageRowType.PANEL }?.let { panel ->
                if (shared != null && panel.payload.toLongOrNull() == null) rowDao.update(panel.copy(payload = shared.toString()))
            }
        }
        val widgetPages = pageDao.getAllOnce().filter { it.kind == LauncherPageKind.ROWS }
        widgetPages.filter { !it.isHome }.forEach { copyDockAndPanel(homeId, it.id) }
        if (firstTime) {
            val withoutDock = settingsRepository.pagesWithoutDock.first()
            val kinds = settingsRepository.pageDockStandIns.first()
            widgetPages.forEach { page ->
                kinds[page.id] ?: return@forEach
                val dock = rowDao.getForPage(page.id).find { it.type == PageRowType.SEARCH_BAR } ?: return@forEach
                if (page.id in withoutDock || !dock.enabled) {
                    settingsRepository.setPageShowsDock(page.id, true)
                    if (!dock.enabled) rowDao.update(dock.copy(enabled = true))
                } else {
                    settingsRepository.setPageDockStandIn(page.id, com.bisc.flauncher.data.model.DockStandIn.DOCK)
                }
            }
            settingsRepository.setDockPerPageDone()
        }
    }

    /** Gives [pageId] copies of [fromPageId]'s Dock and Panel where it has none: their elements, and of
     *  their widgets the built-in ones and Element-Boxes. An app widget shows in one place only.
     *  [switchedOn] for a new page, whose Dock and Panel start on. */
    private suspend fun copyDockAndPanel(fromPageId: Long, pageId: Long, switchedOn: Boolean = false) {
        val have = rowDao.getForPage(pageId)
        rowDao.getForPage(fromPageId).filter { it.holdsWidgets && have.none { own -> own.type == it.type } }.forEach { source ->
            val holder = source.payload.toLongOrNull()?.let { copyWidgetFolder(it) }
            val newId = rowDao.insert(source.copy(id = 0, pageId = pageId, payload = holder?.toString() ?: "", enabled = switchedOn || source.enabled))
            entryDao.entriesForRow(source.id).forEach { entryDao.insert(it.copy(id = 0, pageRowId = newId)) }
            if (source.type == PageRowType.SEARCH_BAR) settingsRepository.copyDockField(fromPageId, pageId)
        }
    }

    private suspend fun copyWidgetFolder(folderId: Long): Long? {
        val folder = folderDao.get(folderId) ?: return null
        val newId = folderDao.insert(folder.copy(id = 0))
        folderItemDao.itemsForFolder(folderId).forEach { item ->
            when (item.type) {
                GridItemType.SYSTEM_WIDGET -> Unit
                GridItemType.ELEMENT_BOX -> item.payload.toLongOrNull()?.let { copyWidgetFolder(it) }
                    ?.let { box -> folderItemDao.insert(item.copy(id = 0, folderId = newId, payload = box.toString())) }
                else -> folderItemDao.insert(item.copy(id = 0, folderId = newId))
            }
        }
        return newId
    }

    /** Finds [intent]'s current default handler, then resolves that same package's actual
     *  ACTION_MAIN/CATEGORY_LAUNCHER activity - not the (possibly different, non-launchable)
     *  activity that narrowly handles [intent] itself - so the result is always safe to hand to
     *  [com.bisc.flauncher.util.launchApp], which requires a real launcher activity. Returns null
     *  if the device has no default handler for it (e.g. no camera app on some emulator images). */
    private fun resolveLauncherComponentFor(intent: Intent): ComponentName? {
        val packageManager = context.packageManager
        val targetPackage = runCatching {
            packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo?.packageName
        }.getOrNull() ?: return null
        val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setPackage(targetPackage)
        val launcherActivity = runCatching { packageManager.resolveActivity(launcherIntent, 0)?.activityInfo }.getOrNull() ?: return null
        return ComponentName(launcherActivity.packageName, launcherActivity.name)
    }

    /** First start, kept small: plain backgrounds, a clock on Home, the gestures to the utility
     *  pages, a Dock without border line, and the Panel switched off. */
    private suspend fun applyFreshInstallPages(homeId: Long) {
        val appList = pageDao.getAppOverviewPage()
        val search = pageDao.getByKind(LauncherPageKind.SEARCH)
        val grid = pageDao.getByKind(LauncherPageKind.APP_GRID)
        val categories = pageDao.getByKind(LauncherPageKind.CATEGORIES)

        settingsRepository.setGlobalBackground(BackgroundConfig(source = BackgroundSource.COLOR, fill = ColorFill(color = backgroundColorFor(isDark()))))

        appList?.let { settingsRepository.setGestureAction(HomeGesture.SWIPE_UP, GestureAction(GestureActionType.PAGE, it.id.toString())) }
        search?.let { settingsRepository.setGestureAction(HomeGesture.DOUBLE_TAP, GestureAction(GestureActionType.PAGE, it.id.toString())) }
        categories?.let { settingsRepository.setGestureAction(HomeGesture.LONG_PRESS, GestureAction(GestureActionType.PAGE, it.id.toString())) }
        grid?.let { settingsRepository.setGestureAction(HomeGesture.TWO_FINGER_SWIPE_UP, GestureAction(GestureActionType.PAGE, it.id.toString())) }

        val clockId = addWidgetRow(homeId, "clock", spanY = 3)
        rowDao.getById(clockId)?.let { rowDao.update(it.copy(clockStyle = com.bisc.flauncher.data.model.ClockStyle.STACKED)) }

        rowDao.getForPage(homeId).forEach { row ->
            when (row.type) {
                PageRowType.SEARCH_BAR -> rowDao.update(row.copy(borderEnabled = false))
                PageRowType.PANEL -> rowDao.update(row.copy(borderEnabled = false, panelRowColumns = "5", enabled = false))
                else -> Unit
            }
        }
    }

    /** Every page/surface falls back to this when it has no color override of its own. */
    private suspend fun ensureGlobalBackgroundSeeded() {
        if (!settingsRepository.hasGlobalBackground()) {
            settingsRepository.setGlobalBackground(BackgroundConfig(source = BackgroundSource.COLOR, fill = ColorFill(color = backgroundColorFor(isDark()))))
        }
    }

    /** Resolves ThemePreference.SYSTEM against the live device setting - no bundled wallpaper is
     *  shipped, Light/Dark/System (see ui.theme.Theme.kt) is the only appearance control there is. */
    private suspend fun isDark(): Boolean = settingsRepository.theme.first().isDark(context)

    /** Deletes a removable page together with everything on it (its rows and their entries cascade
     *  with it). Returns the deleted rows so the caller can free their system-widget ids, or null
     *  if this page can't be removed (Home and the utility pages). */
    suspend fun removePage(page: LauncherPage): List<PageRow>? {
        if (page.isHome || page.kind != LauncherPageKind.ROWS) return null
        val rows = rowDao.getForPage(page.id)
        closeGap(page.id)
        pageDao.delete(page)
        renumberByMap()
        return rows
    }

    // ---- The page map ----

    private suspend fun map() = com.bisc.flauncher.data.model.PageMap(pageDao.getAllOnce())

    /** Puts [pageId] on [spot] of the map, if it may go there; the swipeable order follows the map. */
    suspend fun placePage(pageId: Long, spot: com.bisc.flauncher.data.model.MapSpot): Boolean {
        val page = pageDao.getById(pageId) ?: return false
        if (page.isHome) return false
        val after = map().afterMove(spot, pageId) ?: return false
        after.forEach { (id, at) ->
            pageDao.getById(id)?.takeIf { it.mapX != at.x || it.mapY != at.y }?.let { pageDao.update(it.copy(mapX = at.x, mapY = at.y)) }
        }
        renumberByMap()
        return true
    }

    /** Takes [pageId] off the map; the pages further out on its arm move one step in. */
    suspend fun unplacePage(pageId: Long) {
        closeGap(pageId)
        renumberByMap()
    }

    private suspend fun closeGap(pageId: Long) {
        val map = map()
        val spot = map.spotOf(pageId) ?: return
        if (spot == com.bisc.flauncher.data.model.MapSpot.HOME) return
        pageDao.getById(pageId)?.let { pageDao.update(it.copy(mapX = null, mapY = null)) }
        map.outwardOf(spot).forEach { page ->
            val at = map.spotOf(page.id) ?: return@forEach
            val inner = at.inward()
            pageDao.getById(page.id)?.let { pageDao.update(it.copy(mapX = inner.x, mapY = inner.y)) }
        }
    }

    /** A new, empty Widgets page right next to [pageId] on the map (to the right if free), for rows
     *  that no longer fit; on the shelf when there is no room around it. */
    private suspend fun addPageNextTo(pageId: Long): Long {
        val map = map()
        val spot = map.spotOf(pageId)?.let { from ->
            listOf(com.bisc.flauncher.data.model.MapDirection.RIGHT, com.bisc.flauncher.data.model.MapDirection.LEFT,
                com.bisc.flauncher.data.model.MapDirection.DOWN, com.bisc.flauncher.data.model.MapDirection.UP)
                .map { from.next(it) }.firstOrNull { map.canPlace(it) }
        }
        spot?.let { addPageAt(it) }?.let { return it }
        val newId = pageDao.insert(LauncherPage(orderIndex = (pageDao.maxOrderIndex() ?: -1) + 1))
        startsBare(newId)
        return newId
    }

    /** How a new Widgets page starts: without the status bar, with copies of Home's Dock and Panel. */
    private suspend fun startsBare(pageId: Long) {
        settingsRepository.setPageHideStatusBar(pageId, true)
        pageDao.getHomePage()?.let { copyDockAndPanel(it.id, pageId, switchedOn = true) }
    }

    /** A new, empty Widgets page on [spot], with Home's background. */
    suspend fun addPageAt(spot: com.bisc.flauncher.data.model.MapSpot): Long? {
        if (!map().canPlace(spot)) return null
        val newId = pageDao.insert(LauncherPage(orderIndex = (pageDao.maxOrderIndex() ?: -1) + 1, mapX = spot.x, mapY = spot.y))
        startsBare(newId)
        pageDao.getHomePage()?.let { home ->
            settingsRepository.pageBackgroundOverride(home.id).first()?.let { settingsRepository.setPageBackgroundConfig(newId, it) }
        }
        renumberByMap()
        return newId
    }

    /** Makes the Widgets page [pageId] the start: it and the old start swap places, so the cross stays. */
    suspend fun setHomePage(pageId: Long) {
        val all = pageDao.getAllOnce()
        val next = all.find { it.id == pageId }?.takeIf { it.kind == LauncherPageKind.ROWS && !it.isHome } ?: return
        val spot = map().spotOf(pageId) ?: return
        val old = all.find { it.isHome }
        all.forEach { page ->
            val moved = when {
                page.id == next.id -> page.copy(isHome = true, mapX = 0, mapY = 0)
                page.isHome -> page.copy(isHome = false, mapX = spot.x, mapY = spot.y)
                else -> page
            }
            if (moved != page) pageDao.update(moved)
        }
        renumberByMap()
    }

    suspend fun setPageEdgeImmediate(pageId: Long, immediate: Boolean) {
        val page = pageDao.getById(pageId) ?: return
        pageDao.update(page.copy(edgeImmediate = immediate))
    }

    /** Lists that show the swipeable pages in a row (link pickers, labels) follow the map: by row,
     *  then left to right, pages without a place last. */
    private suspend fun renumberByMap() {
        val all = pageDao.getAllOnce()
        val map = com.bisc.flauncher.data.model.PageMap(all)
        val ordered = all.sortedWith(compareBy<LauncherPage>({ map.spotOf(it.id) == null }, { map.spotOf(it.id)?.y ?: 0 }, { map.spotOf(it.id)?.x ?: 0 }, { it.orderIndex }))
        ordered.forEachIndexed { index, page -> if (page.orderIndex != index) pageDao.update(page.copy(orderIndex = index)) }
    }

    suspend fun setPageIcon(pageId: Long, glyph: String?, backgroundColor: Int?, iconColor: Int?) {
        val page = pageDao.getById(pageId) ?: return
        pageDao.update(page.copy(iconGlyph = glyph, iconBackgroundColor = backgroundColor, iconColor = iconColor))
    }

    suspend fun renamePage(pageId: Long, name: String?) {
        val page = pageDao.getById(pageId) ?: return
        pageDao.update(page.copy(name = name?.trim()?.takeIf { it.isNotEmpty() }))
    }

    private suspend fun nextRowOrderIndex(pageId: Long): Int {
        val rows = rowDao.getForPage(pageId)
        val searchBarRow = rows.find { it.type == PageRowType.SEARCH_BAR }
        if (searchBarRow != null) {
            rows.filter { it.orderIndex >= searchBarRow.orderIndex }
                .forEach { row -> rowDao.update(row.copy(orderIndex = row.orderIndex + 1)) }
            return searchBarRow.orderIndex
        }
        return (rowDao.maxOrderIndex(pageId) ?: -1) + 1
    }

    suspend fun addWidgetRow(pageId: Long, kind: String, spanY: Int = WidgetKind.defaultSpan(kind)): Long {
        var row = PageRow(
            pageId = pageId, orderIndex = nextRowOrderIndex(pageId), type = PageRowType.WIDGET, payload = kind, spanY = spanY,
            // Widgets start only slightly rounded, whatever the global corner style; the global
            // corner setting still restamps them when it's changed (see its hint in Design).
            cornerRadiusPercent = settingsRepository.newPartCorner(widget = true) ?: com.bisc.flauncher.ui.theme.DEFAULT_WIDGET_CORNER_RADIUS_PERCENT
        )
        row = row.withAppearance(settingsRepository.newPartLook(widget = true, isDark = isDark()))
        val id = rowDao.insert(row)
        rebalancePageOverflow(pageId)
        return id
    }

    suspend fun addSystemWidgetRow(pageId: Long, appWidgetId: Int, spanY: Int): Long {
        var row = PageRow(
            pageId = pageId, orderIndex = nextRowOrderIndex(pageId), type = PageRowType.SYSTEM_WIDGET, payload = appWidgetId.toString(), spanY = spanY,
            // Widgets start only slightly rounded, whatever the global corner style; the global
            // corner setting still restamps them when it's changed (see its hint in Design).
            cornerRadiusPercent = settingsRepository.newPartCorner(widget = true) ?: com.bisc.flauncher.ui.theme.DEFAULT_WIDGET_CORNER_RADIUS_PERCENT
        )
        row = row.withAppearance(settingsRepository.newPartLook(widget = true, isDark = isDark()))
        val id = rowDao.insert(row)
        rebalancePageOverflow(pageId)
        return id
    }

    suspend fun addElementBox(pageId: Long): Long {
        var row = PageRow(
            pageId = pageId, orderIndex = nextRowOrderIndex(pageId), type = PageRowType.ELEMENT_BOX, columns = GridConstants.DEFAULT_ELEMENT_BOX_COLUMNS,
            cornerRadiusPercent = settingsRepository.newPartCorner(widget = false) ?: settingsRepository.defaultCornerRadiusPercent.first()
        )
        row = row.withAppearance(settingsRepository.newPartLook(widget = false, isDark = isDark()))
        val id = rowDao.insert(row)
        rebalancePageOverflow(pageId)
        return id
    }

    /**
     * [pageId]'s row grid, computed exactly like HomeScreen lays the page out: how many row units fit,
     * and the unit height stretched so they fill the page (see [com.bisc.flauncher.ui.home.PageRowDimens.stretchedUnit]).
     */
    private suspend fun pageGrid(pageId: Long): com.bisc.flauncher.ui.home.PageGrid {
        val density = context.resources.displayMetrics.density
        val insets = systemInsetsPx()
        val hidesStatusBar = settingsRepository.pageHideStatusBar(pageId).first()
        val topInsetPx = if (hidesStatusBar) insets.cutoutTop else maxOf(insets.statusBarTop, insets.cutoutTop)
        val dock = rowDao.getForPage(pageId).find { it.type == PageRowType.SEARCH_BAR }
        val dockOn = com.bisc.flauncher.ui.home.dockOnPage(dock, pageId, settingsRepository.pagesWithoutDock.first())
        val kind = com.bisc.flauncher.ui.home.dockKindOnPage(dock, dockOn, settingsRepository.pageDockStandIns.first()[pageId])
        return com.bisc.flauncher.ui.home.PageGrid.of(
            windowHeight = (windowHeightPx() / density).dp,
            topInset = (topInsetPx / density).dp,
            navigationBar = (insets.navigationBottom / density).dp,
            dock = com.bisc.flauncher.ui.home.dockForRoom(dock, kind),
            keepsRoom = com.bisc.flauncher.ui.home.keepsDockRoom(dock, dockOn)
        )
    }

    /** How many grid units [row] takes on a page with [unit]-tall rows: its span, or for rows whose
     *  height comes from content or a free pixel value, that height rounded up to whole units. */
    private suspend fun unitsOf(row: PageRow, unit: androidx.compose.ui.unit.Dp): Int {
        val dims = com.bisc.flauncher.ui.home.PageRowDimens
        val density = context.resources.displayMetrics.density
        val exactPx = row.heightPx
        return when {
            row.type == PageRowType.ELEMENT_BOX ->
                dims.unitsFor(dims.elementBoxHeight(entryDao.countForRow(row.id), row.columns.coerceAtLeast(1)), unit)
            // 1dp of slack: a height set to exactly N rows in the editor stays N rows despite rounding.
            exactPx != null && exactPx > 0 -> dims.unitsFor((exactPx / density).dp - 1.dp, unit)
            else -> row.spanY.coerceAtLeast(1)
        }
    }

    /**
     * Dry-run check for the "this page is full" prompt (offer a new page instead of silently
     * relocating rows there): would a not-yet-inserted row shaped like
     * [candidateRow] still fit on [pageId] alongside what's already there? Mirrors
     * [rebalancePageOverflow]'s own math exactly, just without writing anything.
     */
    suspend fun wouldOverflow(pageId: Long, candidateRow: PageRow): Boolean {
        if (candidateRow.type == PageRowType.SEARCH_BAR) return false // floats separately, never part of this budget
        val grid = pageGrid(pageId)
        val used = rowDao.getForPage(pageId)
            .filter { it.type != PageRowType.SEARCH_BAR && it.type != PageRowType.PANEL }
            .sumOf { unitsOf(it, grid.unit) }
        return used + unitsOf(candidateRow, grid.unit) > grid.unitCount
    }

    /**
     * A page is exactly one screen, so whatever doesn't fit needs a home somewhere else instead of
     * silently overflowing off-screen. Walks [pageId]'s rows in order, counting row units (see
     * [pageGrid]); the moment they'd exceed the page's unit count, that row and everything after it
     * move to a fresh page. A free-height widget taller than a whole page is clamped to one, so moving
     * it always terminates. Recurses in case the fresh page overflows too.
     */
    private suspend fun rebalancePageOverflow(pageId: Long): List<PageRow> {
        // The Dock and the Panel float outside the pager rather than rendering inline, so they never
        // count toward a page's rows (the Dock's room is reserved by the grid itself).
        val stackedRows = rowDao.getForPage(pageId).filter { it.type != PageRowType.SEARCH_BAR && it.type != PageRowType.PANEL }
        if (stackedRows.isEmpty()) return emptyList()

        val grid = pageGrid(pageId)
        var used = 0
        val overflow = mutableListOf<PageRow>()
        for (row in stackedRows) {
            val units = unitsOf(row, grid.unit)
            if (used + units > grid.unitCount) overflow.add(row) else used += units
        }
        if (overflow.isEmpty()) return emptyList()

        val newPageId = addPageNextTo(pageId)
        val freshGrid = pageGrid(newPageId)
        val fullPagePx = (com.bisc.flauncher.ui.home.PageRowDimens.spanHeight(freshGrid.unit, freshGrid.unitCount).value *
            context.resources.displayMetrics.density).toInt()
        var nextOrder = (rowDao.maxOrderIndex(newPageId) ?: -1) + 1
        overflow.forEach { row ->
            var moved = row.copy(pageId = newPageId, orderIndex = nextOrder)
            val exactPx = moved.heightPx
            if (moved.type == PageRowType.SYSTEM_WIDGET && exactPx != null && exactPx > fullPagePx) {
                moved = moved.copy(heightPx = fullPagePx)
            }
            rowDao.update(moved)
            nextOrder++
        }
        return overflow + rebalancePageOverflow(newPageId)
    }

    private data class SystemInsets(val statusBarTop: Int, val cutoutTop: Int, val navigationBottom: Int)

    /**
     * Real system-bar insets in px - this runs outside any Compose tree, so it can't just read
     * WindowInsets. The status bar's height counts even while it's hidden (a page decides that on its
     * own, see [pageGrid]). Falls back to the internal status_bar_height/navigation_bar_height dimens
     * pre-API 30.
     */
    private fun systemInsetsPx(): SystemInsets {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
            runCatching {
                val wm = context.getSystemService(Context.WINDOW_SERVICE) as android.view.WindowManager
                val insets = wm.currentWindowMetrics.windowInsets
                return SystemInsets(
                    statusBarTop = insets.getInsetsIgnoringVisibility(android.view.WindowInsets.Type.statusBars()).top,
                    cutoutTop = insets.displayCutout?.safeInsetTop ?: 0,
                    navigationBottom = insets.getInsetsIgnoringVisibility(android.view.WindowInsets.Type.navigationBars()).bottom
                )
            }
        }
        return SystemInsets(systemInsetPx("status_bar_height"), 0, systemInsetPx("navigation_bar_height"))
    }

    /** The window's height held upright (the launcher draws edge to edge, under both system bars).
     *  A page is always counted for portrait, whichever way the device is turned right now, so turning
     *  it never moves rows to other pages; in landscape a wide screen shows the page in two columns. */
    private fun windowHeightPx(): Int {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
            runCatching {
                val wm = context.getSystemService(Context.WINDOW_SERVICE) as android.view.WindowManager
                val bounds = wm.currentWindowMetrics.bounds
                return maxOf(bounds.width(), bounds.height())
            }
        }
        val metrics = context.resources.displayMetrics
        return maxOf(metrics.widthPixels, metrics.heightPixels)
    }

    /** How many row units are still free on [pageId]. */
    suspend fun freeRowUnits(pageId: Long): Int {
        val grid = pageGrid(pageId)
        val used = rowDao.getForPage(pageId)
            .filter { it.type != PageRowType.SEARCH_BAR && it.type != PageRowType.PANEL }
            .sumOf { unitsOf(it, grid.unit) }
        return (grid.unitCount - used).coerceAtLeast(0)
    }

    /** How many row units fit on each carousel page - HomeScreen and the widget editor stretch the
     *  unit with exactly this count, so a full page ends exactly one row gap above the Dock. */
    suspend fun rowUnitCounts(): Map<Long, Int> =
        pageDao.getAllOnce().filter { it.kind == LauncherPageKind.ROWS }.associate { it.id to pageGrid(it.id).unitCount }

    private fun systemInsetPx(name: String): Int {
        val resId = context.resources.getIdentifier(name, "dimen", "android")
        return if (resId > 0) context.resources.getDimensionPixelSize(resId) else 0
    }

    /** Writes every field of an edited row at once (an editor screen's Save), then re-fits the
     *  page since size, height or column changes can push it over its budget. */
    suspend fun saveRow(row: PageRow) {
        rowDao.update(row.copy(columns = row.columns.coerceIn(GridConstants.MIN_ELEMENT_BOX_COLUMNS, GridConstants.MAX_ELEMENT_BOX_COLUMNS)))
        // A page's own Dock decides its room.
        rebalancePageOverflow(row.pageId)
    }

    /** Re-fits [pageId], after its Dock was switched or its Dockart changed. */
    suspend fun rebalancePage(pageId: Long) {
        rebalancePageOverflow(pageId)
    }

    /** Re-fits every page, after something that changes how much room they all have. */
    suspend fun rebalanceAllPages() {
        pageDao.getAllOnce().filter { it.kind == LauncherPageKind.ROWS }.forEach { rebalancePageOverflow(it.id) }
    }

    suspend fun setRowSpanY(row: PageRow, spanY: Int) {
        rowDao.update(row.copy(spanY = spanY))
        rebalancePageOverflow(row.pageId)
    }

    /** Exact-pixel sizing for a SYSTEM_WIDGET row; null reverts it to the ordinary spanY-based height. */
    suspend fun setRowHeightPx(row: PageRow, heightPx: Int?) {
        rowDao.update(row.copy(heightPx = heightPx))
        rebalancePageOverflow(row.pageId)
    }

    suspend fun setRowAppearance(row: PageRow, appearance: ElementAppearance) {
        rowDao.update(row.withAppearance(appearance))
    }

    suspend fun setRowCornerRadiusPercent(row: PageRow, percent: Int) {
        rowDao.update(row.copy(cornerRadiusPercent = percent))
    }

    suspend fun setRowEdgeToEdge(row: PageRow, edgeToEdge: Boolean) {
        rowDao.update(row.copy(edgeToEdge = edgeToEdge))
    }

    suspend fun setRowColumns(row: PageRow, columns: Int) {
        rowDao.update(row.copy(columns = columns.coerceIn(GridConstants.MIN_ELEMENT_BOX_COLUMNS, GridConstants.MAX_ELEMENT_BOX_COLUMNS)))
        // Fewer columns means more icon rows, i.e. taller - can push the page over budget too.
        rebalancePageOverflow(row.pageId)
    }

    suspend fun setRowClockStyle(row: PageRow, style: String) {
        rowDao.update(row.copy(clockStyle = style))
    }

    suspend fun setRowClockDateAction(row: PageRow, action: GestureAction) {
        rowDao.update(row.copy(clockDateActionType = action.type.name, clockDateActionPayload = action.payload))
    }

    suspend fun setRowClockTimeAction(row: PageRow, action: GestureAction) {
        rowDao.update(row.copy(clockTimeActionType = action.type.name, clockTimeActionPayload = action.payload))
    }

    suspend fun setRowClockTimeFormat(row: PageRow, format: String) {
        rowDao.update(row.copy(clockTimeFormat = format))
    }

    suspend fun setRowClockDateFormat(row: PageRow, format: String) {
        rowDao.update(row.copy(clockDateFormat = format))
    }

    suspend fun setRowClockShowNextAlarm(row: PageRow, show: Boolean) {
        rowDao.update(row.copy(clockShowNextAlarm = show))
    }

    suspend fun setRowClockAlignment(row: PageRow, alignment: String) {
        rowDao.update(row.copy(clockAlignment = alignment))
    }

    suspend fun removeRow(row: PageRow) {
        rowDao.delete(row)
    }

    suspend fun reorderRows(orderedRows: List<PageRow>) {
        orderedRows.forEachIndexed { index, row ->
            if (row.orderIndex != index) rowDao.update(row.copy(orderIndex = index))
        }
    }

    /** An element box grows taller as entries are added to it - this can push a page over budget too. */
    private suspend fun rebalanceForRow(pageRowId: Long) {
        rowDao.getById(pageRowId)?.let { rebalancePageOverflow(it.pageId) }
    }

    /** Where a new entry goes without a slot of its own: in the Dock and the Panel (fixed slots)
     *  the first empty slot, so it never lands out of sight behind the last one; elsewhere the end. */
    private suspend fun firstFreeSlot(pageRowId: Long): Int {
        val type = rowDao.getById(pageRowId)?.type
        if (type != PageRowType.SEARCH_BAR && type != PageRowType.PANEL) return (entryDao.maxOrderIndex(pageRowId) ?: -1) + 1
        val taken = entryDao.orderIndexes(pageRowId).toHashSet()
        return generateSequence(0) { it + 1 }.first { it !in taken }
    }

    suspend fun addAppEntry(pageRowId: Long, componentName: String, orderIndex: Int? = null): Long {
        val next = orderIndex ?: firstFreeSlot(pageRowId)
        val id = entryDao.insert(RowEntry(pageRowId = pageRowId, orderIndex = next, type = GridItemType.APP, payload = componentName))
        rebalanceForRow(pageRowId)
        return id
    }

    suspend fun addFolderEntry(pageRowId: Long, folderId: Long, orderIndex: Int? = null): Long {
        val next = orderIndex ?: firstFreeSlot(pageRowId)
        val id = entryDao.insert(RowEntry(pageRowId = pageRowId, orderIndex = next, type = GridItemType.FOLDER, payload = folderId.toString()))
        rebalanceForRow(pageRowId)
        return id
    }

    /** A shortcut another app asked to add ("Add to home screen"): into Home's first element box,
     *  or a new one when Home has none. A full page moves it on like any other addition. */
    suspend fun addShortcutToHome(packageName: String, shortcutId: String, label: String) {
        val home = pageDao.getHomePage() ?: return
        val box = rowDao.getForPage(home.id).filter { it.type == PageRowType.ELEMENT_BOX && it.enabled }.minByOrNull { it.orderIndex }
        addShortcutEntry(box?.id ?: addElementBox(home.id), packageName, shortcutId, label)
    }

    suspend fun addShortcutEntry(pageRowId: Long, packageName: String, shortcutId: String, label: String, orderIndex: Int? = null): Long {
        val next = orderIndex ?: firstFreeSlot(pageRowId)
        val id = entryDao.insert(
            RowEntry(pageRowId = pageRowId, orderIndex = next, type = GridItemType.SHORTCUT, payload = "$packageName|$shortcutId|$label")
        )
        rebalanceForRow(pageRowId)
        return id
    }

    suspend fun addMapTargetEntry(pageRowId: Long, targetId: Long, orderIndex: Int? = null): Long {
        val next = orderIndex ?: firstFreeSlot(pageRowId)
        val id = entryDao.insert(RowEntry(pageRowId = pageRowId, orderIndex = next, type = GridItemType.MAP_TARGET, payload = targetId.toString()))
        rebalanceForRow(pageRowId)
        return id
    }

    suspend fun addWebsiteEntry(pageRowId: Long, websiteId: Long, orderIndex: Int? = null): Long {
        val next = orderIndex ?: firstFreeSlot(pageRowId)
        val id = entryDao.insert(RowEntry(pageRowId = pageRowId, orderIndex = next, type = GridItemType.WEBSITE, payload = websiteId.toString()))
        rebalanceForRow(pageRowId)
        return id
    }

    suspend fun addPageLinkEntry(pageRowId: Long, pageId: Long, orderIndex: Int? = null): Long {
        val next = orderIndex ?: firstFreeSlot(pageRowId)
        val id = entryDao.insert(RowEntry(pageRowId = pageRowId, orderIndex = next, type = GridItemType.PAGE, payload = pageId.toString()))
        rebalanceForRow(pageRowId)
        return id
    }

    /** [contactId] is a [com.bisc.flauncher.data.model.PinnedContact.contactId] - the caller (see
     *  HomeViewModel.addContactEntryToRow) ensures that pin exists first, same as this row just
     *  referencing an existing folder/website/map target by id. */
    suspend fun addContactEntry(pageRowId: Long, contactId: Long, orderIndex: Int? = null): Long {
        val next = orderIndex ?: firstFreeSlot(pageRowId)
        val id = entryDao.insert(RowEntry(pageRowId = pageRowId, orderIndex = next, type = GridItemType.CONTACT, payload = contactId.toString()))
        rebalanceForRow(pageRowId)
        return id
    }

    suspend fun addCategoryEntry(pageRowId: Long, categoryId: Long, orderIndex: Int? = null): Long {
        val next = orderIndex ?: firstFreeSlot(pageRowId)
        val id = entryDao.insert(RowEntry(pageRowId = pageRowId, orderIndex = next, type = GridItemType.CATEGORY, payload = categoryId.toString()))
        rebalanceForRow(pageRowId)
        return id
    }

    suspend fun addActionButtonEntry(pageRowId: Long, actionButtonId: Long, orderIndex: Int? = null): Long {
        val next = orderIndex ?: firstFreeSlot(pageRowId)
        val id = entryDao.insert(RowEntry(pageRowId = pageRowId, orderIndex = next, type = GridItemType.ACTION_BUTTON, payload = actionButtonId.toString()))
        rebalanceForRow(pageRowId)
        return id
    }

    suspend fun setRowPillMode(row: PageRow, pillMode: Boolean) {
        rowDao.update(row.copy(pillMode = pillMode))
    }

    suspend fun setPanelRowColumns(row: PageRow, rows: List<Int>) {
        rowDao.update(row.withPanelRows(rows))
    }

    suspend fun setDockRowColumns(row: PageRow, rows: List<Int>) {
        rowDao.update(row.withDockRows(rows))
    }

    /** The rows of the Dock or the Panel, read fresh so nothing else of the row is lost. */
    suspend fun setRowShapeById(rowId: Long, rows: List<Int>) {
        val row = rowDao.getById(rowId) ?: return
        rowDao.update(if (row.type == PageRowType.SEARCH_BAR) row.withDockRows(rows) else row.withPanelRows(rows))
    }

    /** New rows for the Dock or the Panel and new slots for its entries, by id, in one go. */
    suspend fun applyRowLayout(rowId: Long, rows: List<Int>?, slots: Map<Long, Int>) {
        if (rows != null) setRowShapeById(rowId, rows)
        if (slots.isEmpty()) return
        entryDao.entriesForRow(rowId).forEach { entry ->
            slots[entry.id]?.takeIf { it != entry.orderIndex }?.let { entryDao.update(entry.copy(orderIndex = it)) }
        }
    }

    suspend fun setRowDockVisibilityMode(row: PageRow, mode: com.bisc.flauncher.data.model.DockVisibilityMode) {
        rowDao.update(row.copy(dockVisibilityMode = mode))
    }

    suspend fun setRowEnabled(row: PageRow, enabled: Boolean) {
        rowDao.update(row.copy(enabled = enabled))
        if (row.type == PageRowType.SEARCH_BAR) rebalancePageOverflow(row.pageId)
    }

    suspend fun setRowShowLabels(row: PageRow, showLabels: Boolean) {
        rowDao.update(row.copy(showLabels = showLabels))
    }

    suspend fun removeEntry(entry: RowEntry) {
        entryDao.delete(entry)
    }

    /** Puts [entry] into [slot] of a row with fixed slots; whatever sat there takes its old place. */
    suspend fun moveEntryToSlot(entry: RowEntry, slot: Int, rowEntries: List<RowEntry>) {
        if (slot == entry.orderIndex) return
        rowEntries.firstOrNull { it.id != entry.id && it.orderIndex == slot }?.let { entryDao.update(it.copy(orderIndex = entry.orderIndex)) }
        entryDao.update(entry.copy(orderIndex = slot))
    }

    suspend fun reorderEntries(orderedEntries: List<RowEntry>) {
        orderedEntries.forEachIndexed { index, entry ->
            if (entry.orderIndex != index) entryDao.update(entry.copy(orderIndex = index))
        }
    }
}
