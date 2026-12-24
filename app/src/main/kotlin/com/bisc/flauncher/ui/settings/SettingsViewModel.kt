package com.bisc.flauncher.ui.settings

import android.content.ComponentName
import android.content.pm.ShortcutInfo
import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bisc.flauncher.data.model.BackgroundConfig
import com.bisc.flauncher.data.model.AppInfo
import com.bisc.flauncher.data.model.AppOverride
import com.bisc.flauncher.data.model.GestureAction
import com.bisc.flauncher.data.model.HomeGesture
import com.bisc.flauncher.data.model.IconPackInfo
import com.bisc.flauncher.data.model.LauncherPage
import com.bisc.flauncher.data.model.LauncherPageKind
import com.bisc.flauncher.data.model.AppGridBarPosition
import com.bisc.flauncher.data.model.PageRow
import com.bisc.flauncher.data.model.PageRowType
import com.bisc.flauncher.data.model.RevealMode
import com.bisc.flauncher.data.model.SearchCategory
import com.bisc.flauncher.data.model.WebEngine
import com.bisc.flauncher.data.model.ElementAppearance
import com.bisc.flauncher.data.model.ElementFillMode
import com.bisc.flauncher.data.repository.AppOverrideRepository
import com.bisc.flauncher.data.repository.FolderRepository
import com.bisc.flauncher.data.repository.IconPackRepository
import com.bisc.flauncher.data.repository.InstalledAppsRepository
import com.bisc.flauncher.data.repository.MapsRepository
import com.bisc.flauncher.data.repository.PageContentRepository
import com.bisc.flauncher.data.repository.ThemeRepository
import com.bisc.flauncher.data.repository.ShortcutRepository
import com.bisc.flauncher.data.settings.Handedness
import com.bisc.flauncher.data.settings.IconShape
import com.bisc.flauncher.data.settings.SettingsRepository
import com.bisc.flauncher.ui.theme.FontPreference
import com.bisc.flauncher.ui.theme.ThemePreference
import com.bisc.flauncher.util.AppIconLoader
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val repository: SettingsRepository,
    private val iconPackRepository: IconPackRepository,
    private val installedAppsRepository: InstalledAppsRepository,
    private val profileAppsRepository: com.bisc.flauncher.data.repository.ProfileAppsRepository,
    private val appIconLoader: AppIconLoader,
    private val appOverrideRepository: AppOverrideRepository,
    private val shortcutRepository: ShortcutRepository,
    private val mapsRepository: MapsRepository,
    private val pageContentRepository: PageContentRepository,
    private val themeRepository: ThemeRepository,
    private val folderRepository: FolderRepository,
    private val websiteRepository: com.bisc.flauncher.data.repository.WebsiteRepository,
    private val actionButtonRepository: com.bisc.flauncher.data.repository.ActionButtonRepository,
    private val backupManager: com.bisc.flauncher.data.backup.BackupManager,
    private val categoryRepository: com.bisc.flauncher.data.repository.CategoryRepository
) : ViewModel() {
    fun exportBackup(uri: android.net.Uri, password: CharArray, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val ok = backupManager.export(uri, password)
            password.fill(' ')
            onResult(ok)
        }
    }

    fun isBackupLocked(uri: android.net.Uri, onResult: (Boolean) -> Unit) {
        viewModelScope.launch { onResult(backupManager.isLocked(uri)) }
    }

    fun importBackup(uri: android.net.Uri, password: CharArray?, onResult: (com.bisc.flauncher.data.backup.BackupManager.ImportResult) -> Unit) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) {
            val result = backupManager.stageImport(uri, password)
            password?.fill(' ')
            onResult(result)
            if (result == com.bisc.flauncher.data.backup.BackupManager.ImportResult.READY) {
                kotlinx.coroutines.delay(900)
                backupManager.restart()
            }
        }
    }

    fun loadIcon(componentName: ComponentName): ImageBitmap? = appIconLoader.load(componentName)

    val theme: StateFlow<ThemePreference> =
        repository.theme.stateIn(viewModelScope, SharingStarted.Eagerly, ThemePreference.SYSTEM)

    val appOverviewHandedness: StateFlow<Handedness> =
        repository.appOverviewHandedness.stateIn(viewModelScope, SharingStarted.Eagerly, Handedness.RIGHT)

    val activeIconPack: StateFlow<String?> =
        repository.activeIconPack.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val fontPreference: StateFlow<FontPreference> =
        repository.fontPreference.stateIn(viewModelScope, SharingStarted.Eagerly, FontPreference.SYSTEM)

    val iconShape: StateFlow<IconShape> =
        repository.iconShape.stateIn(viewModelScope, SharingStarted.Eagerly, IconShape.ROUNDED_SQUARE)

    val iconSizePercent: StateFlow<Int> =
        repository.iconSizePercent.stateIn(viewModelScope, SharingStarted.Eagerly, 100)

    val defaultCornerRadiusPercent: StateFlow<Int> =
        repository.defaultCornerRadiusPercent.stateIn(viewModelScope, SharingStarted.Eagerly, com.bisc.flauncher.ui.theme.DEFAULT_CORNER_RADIUS_PERCENT)

    val appListRailAppearance: StateFlow<ElementAppearance?> =
        repository.appListRailAppearance.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    fun setAppListRailAppearance(appearance: ElementAppearance) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { repository.setAppListRailAppearance(appearance) }
    }

    fun resetAppListRailAppearance() {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { repository.resetAppListRailAppearance() }
    }

    fun pageHideStatusBar(pageId: Long): Flow<Boolean> = repository.pageHideStatusBar(pageId)

    fun setPageHideStatusBar(pageId: Long, hide: Boolean) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { repository.setPageHideStatusBar(pageId, hide) }
    }

    // Includes every page (not just the filtered `pages` above, which excludes the app overview
    // page), so "everywhere" actually means everywhere, including app overview's own flag. Text
    // search is the exception: it uses its own searchHideStatusBar, not its page's flag.
    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val statusBarHiddenEverywhere: StateFlow<Boolean> = pageContentRepository.allPages.flatMapLatest { allPages ->
        val perPageFlows = allPages.filter { it.kind != LauncherPageKind.SEARCH }.map { repository.pageHideStatusBar(it.id) }
        val sharedFlows = listOf(repository.searchHideStatusBar, repository.folderHideStatusBar)
        combine(perPageFlows + sharedFlows) { values -> values.all { it } }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, false)

    fun setStatusBarHiddenEverywhere(hidden: Boolean) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) {
            val pageIds = pageContentRepository.allPages.first().map { it.id }
            repository.setStatusBarHiddenEverywhere(pageIds, hidden)
        }
    }

    val folderHideStatusBar: StateFlow<Boolean> =
        repository.folderHideStatusBar.stateIn(viewModelScope, SharingStarted.Eagerly, false)

    fun setFolderHideStatusBar(hide: Boolean) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { repository.setFolderHideStatusBar(hide) }
    }

    val folderHideDock: StateFlow<Boolean> =
        repository.folderHideDock.stateIn(viewModelScope, SharingStarted.Eagerly, false)

    fun setFolderHideDock(hide: Boolean) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { repository.setFolderHideDock(hide) }
    }

    val folderShowLabels: StateFlow<Boolean> =
        repository.folderShowLabels.stateIn(viewModelScope, SharingStarted.Eagerly, false)

    fun setFolderShowLabels(show: Boolean) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { repository.setFolderShowLabels(show) }
    }

    val accentColor: StateFlow<Int> =
        repository.accentColor.stateIn(viewModelScope, SharingStarted.Eagerly, com.bisc.flauncher.ui.theme.DEFAULT_ACCENT_COLOR)

    val folderCornerPercent: StateFlow<Int> =
        repository.folderCornerPercent.stateIn(viewModelScope, SharingStarted.Eagerly, 100)

    fun setFolderCornerPercent(percent: Int) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { repository.setFolderCornerPercent(percent) }
    }

    val folderCardAppearance: StateFlow<ElementAppearance> =
        repository.folderCardAppearance.stateIn(viewModelScope, SharingStarted.Eagerly, ElementAppearance(borderEnabled = true))

    fun moveFolderItemToSlot(item: com.bisc.flauncher.data.model.FolderItem, slot: Int) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { folderRepository.moveToSlot(item, slot) }
    }

    fun reserveFolderSlot(folderId: Long, slot: Int?) = folderRepository.reserveSlot(folderId, slot)

    /** New rows and places in a folder, from its content editor. */
    fun applyFolderLayout(folderId: Long, rows: List<Int>?, orderIndexes: Map<Long, Int>) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { folderRepository.applyLayout(folderId, rows, orderIndexes) }
    }

    val folders: StateFlow<List<com.bisc.flauncher.data.model.Folder>> =
        folderRepository.folders.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** What each Element-Box in a folder or the Panel shows. */
    val boxFolders: StateFlow<Map<Long, com.bisc.flauncher.data.model.Folder>> =
        folderRepository.boxFolders.stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    /** With the Panel's folder, for editing its widgets. */
    val allFolders: StateFlow<List<com.bisc.flauncher.data.model.Folder>> =
        folderRepository.allFolders.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val folderItems: StateFlow<List<com.bisc.flauncher.data.model.FolderItem>> =
        folderRepository.folderItems.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val pinnedWebsites: StateFlow<List<com.bisc.flauncher.data.model.PinnedWebsite>> =
        websiteRepository.websites.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    fun createFolder(name: String) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { folderRepository.createFolder(name) }
    }

    /** Names a new, empty-or-not folder in one step, matching the home screen's own folder creator. */
    fun createFolderWithApps(name: String, apps: List<AppInfo>, onCreated: (Long) -> Unit = {}) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) {
            val folderId = folderRepository.createFolder(name)
            apps.forEach { folderRepository.addItemToFolder(folderId, com.bisc.flauncher.data.model.GridItemType.APP, it.componentName.flattenToString()) }
            onCreated(folderId)
        }
    }

    // ---- Folder contents: apps, sub-folders, shortcuts, places, websites ----

    fun addAppToFolder(folderId: Long, app: AppInfo) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { folderRepository.addItemToFolder(folderId, com.bisc.flauncher.data.model.GridItemType.APP, app.componentName.flattenToString()) }
    }

    fun addExistingFolderToFolder(folderId: Long, childFolderId: Long) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { folderRepository.addItemToFolder(folderId, com.bisc.flauncher.data.model.GridItemType.FOLDER, childFolderId.toString()) }
    }

    fun createFolderInFolder(folderId: Long, name: String) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { folderRepository.addNestedFolder(folderId, name) }
    }

    private val _folderShortcutPickerFolderId = MutableStateFlow<Long?>(null)

    fun openFolderShortcutAppPicker(folderId: Long) {
        _folderShortcutPickerFolderId.value = folderId
        openShortcutAppPicker()
    }

    fun addShortcutToFolder(info: ShortcutInfo) {
        val folderId = _folderShortcutPickerFolderId.value ?: return
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) {
            val id = shortcutRepository.pin(info)
            folderRepository.addShortcutToFolder(folderId, info.`package`, info.id, (info.shortLabel ?: info.longLabel ?: info.id).toString())
            dismissShortcutPicker()
            _folderShortcutPickerFolderId.value = null
        }
    }

    fun addMapTargetToFolder(folderId: Long, targetId: Long) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { folderRepository.addMapTargetToFolder(folderId, targetId) }
    }

    fun addWidgetToFolder(folderId: Long, kind: String, spanY: Int) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { folderRepository.addWidgetToFolder(folderId, kind, spanY) }
    }

    /** An Element-Box as a widget of [folderId]; [onAdded] gets the new item, to open its editor. */
    fun addElementBoxToFolder(folderId: Long, onAdded: (Long) -> Unit) {
        viewModelScope.launch {
            val itemId = kotlinx.coroutines.withContext(kotlinx.coroutines.NonCancellable) { folderRepository.addElementBoxToFolder(folderId) }
            onAdded(itemId)
        }
    }

    /** Saves what an Element-Box in a folder looks like: its look, corners, rows and captions. */
    fun updateBoxFolder(box: com.bisc.flauncher.data.model.Folder) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { folderRepository.updateBoxFolder(box) }
    }

    fun addNewMapTargetToFolder(folderId: Long, label: String, lat: Double, lon: Double, address: String = "") {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) {
            val targetId = mapsRepository.add(label, lat, lon, address)
            folderRepository.addMapTargetToFolder(folderId, targetId)
        }
    }

    fun addCategoryToFolder(folderId: Long, categoryId: Long) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { folderRepository.addItemToFolder(folderId, com.bisc.flauncher.data.model.GridItemType.CATEGORY, categoryId.toString()) }
    }

    fun addWebsiteToFolder(folderId: Long, websiteId: Long) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { folderRepository.addWebsiteToFolder(folderId, websiteId) }
    }

    fun addNewWebsiteToFolder(folderId: Long, label: String, url: String) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) {
            val websiteId = websiteRepository.add(label, url)
            folderRepository.addWebsiteToFolder(folderId, websiteId)
        }
    }

    // Standalone Elements management (Settings -> Elements -> Addresses/Links) - independent of
    // any particular row/folder placement, unlike the *ToFolder methods above.
    fun addMapTarget(label: String, lat: Double, lon: Double, address: String = "") {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { mapsRepository.add(label, lat, lon, address) }
    }

    fun updateMapTarget(target: com.bisc.flauncher.data.model.SavedMapTarget) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { mapsRepository.update(target) }
    }

    fun removeMapTarget(target: com.bisc.flauncher.data.model.SavedMapTarget) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { mapsRepository.remove(target); categoryRepository.forget(com.bisc.flauncher.data.model.GridItemType.MAP_TARGET, target.id.toString()) }
    }

    fun addWebsite(label: String, url: String) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { websiteRepository.add(label, url) }
    }

    fun updateWebsite(website: com.bisc.flauncher.data.model.PinnedWebsite) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { websiteRepository.update(website) }
    }

    fun removeWebsite(website: com.bisc.flauncher.data.model.PinnedWebsite) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { websiteRepository.remove(website); categoryRepository.forget(com.bisc.flauncher.data.model.GridItemType.WEBSITE, website.id.toString()) }
    }

    val actionButtons: StateFlow<List<com.bisc.flauncher.data.model.ActionButton>> =
        actionButtonRepository.actionButtons.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    fun addActionButton(label: String, onCreated: (Long) -> Unit) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { onCreated(actionButtonRepository.add(com.bisc.flauncher.data.model.ActionButton(label = label))) }
    }

    fun updateActionButton(button: com.bisc.flauncher.data.model.ActionButton) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { actionButtonRepository.update(button) }
    }

    fun removeActionButton(button: com.bisc.flauncher.data.model.ActionButton) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) {
            actionButtonRepository.remove(button)
            pageContentRepository.removeEntriesEverywhere(com.bisc.flauncher.data.model.GridItemType.ACTION_BUTTON, button.id.toString())
        }
    }

    fun addActionButtonToFolder(folderId: Long, buttonId: Long) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { folderRepository.addItemToFolder(folderId, com.bisc.flauncher.data.model.GridItemType.ACTION_BUTTON, buttonId.toString()) }
    }

    fun setFolderItemSpan(item: com.bisc.flauncher.data.model.FolderItem, spanY: Int) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { folderRepository.setFolderItemSpan(item, spanY) }
    }

    fun updateFolderItem(item: com.bisc.flauncher.data.model.FolderItem) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { folderRepository.updateFolderItem(item) }
    }

    fun removeFolderItem(item: com.bisc.flauncher.data.model.FolderItem) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { folderRepository.removeFolderItem(item) }
    }

    /** A folder's own corners when opened; null = like all folders. */
    fun setFolderOwnCorner(folderId: Long, percent: Int?) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { folderRepository.setFolderCornerPercent(folderId, percent) }
    }

    fun setFolderTileFace(folderId: Long, face: com.bisc.flauncher.data.model.TileFace) {
        // Save closes the screen right away; the write must not die with it.
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { folderRepository.setFolderTileFace(folderId, face) }
    }

    fun renameFolder(folderId: Long, newName: String) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { folderRepository.renameFolderById(folderId, newName) }
    }

    fun deleteFolder(folder: com.bisc.flauncher.data.model.Folder) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { folderRepository.deleteFolder(folder) }
    }

    fun setFolderAppearanceOverrideEnabled(folderId: Long, enabled: Boolean) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { folderRepository.setFolderAppearanceOverrideEnabledById(folderId, enabled) }
    }

    fun setFolderAppearance(folderId: Long, appearance: ElementAppearance) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { folderRepository.setFolderAppearanceById(folderId, appearance) }
    }

    fun setFolderBorderOverrideEnabled(folderId: Long, enabled: Boolean) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { folderRepository.setFolderBorderOverrideEnabledById(folderId, enabled) }
    }

    fun setFolderBorderAppearance(folderId: Long, appearance: ElementAppearance) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { folderRepository.setFolderBorderAppearanceById(folderId, appearance) }
    }

    fun setFolderRowColumns(folderId: Long, rows: List<Int>) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { folderRepository.setFolderRowColumnsById(folderId, rows) }
    }

    fun setFolderItemsShowLabels(folderId: Long, show: Boolean) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { folderRepository.setFolderShowLabelsById(folderId, show) }
    }

    val iconLoader: com.bisc.flauncher.util.AppIconLoader get() = appIconLoader

    fun loadPackIcon(iconPackPackage: String, drawableName: String): ImageBitmap? =
        appIconLoader.loadPackIcon(iconPackPackage, drawableName)

    suspend fun availableIconPackIcons(iconPackPackage: String): List<com.bisc.flauncher.data.model.IconPackIcon> =
        iconPackRepository.availableIcons(iconPackPackage)

    val searchAppearance: StateFlow<ElementAppearance> =
        repository.searchAppearance.stateIn(viewModelScope, SharingStarted.Eagerly, ElementAppearance())

    val searchKeyboardAutoOpen: StateFlow<Boolean> =
        repository.searchKeyboardAutoOpen.stateIn(viewModelScope, SharingStarted.Eagerly, true)

    val searchKeyboardNoLearning: StateFlow<Boolean> =
        repository.searchKeyboardNoLearning.stateIn(viewModelScope, SharingStarted.Eagerly, false)

    fun setSearchKeyboardNoLearning(on: Boolean) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { repository.setSearchKeyboardNoLearning(on) }
    }

    val showNotificationDots: StateFlow<Boolean> =
        repository.showNotificationDots.stateIn(viewModelScope, SharingStarted.Eagerly, true)

    val notificationDotLook: StateFlow<com.bisc.flauncher.data.settings.NotificationDotLook> =
        repository.notificationDotLook.stateIn(viewModelScope, SharingStarted.Eagerly, com.bisc.flauncher.data.settings.NotificationDotLook())

    fun setNotificationDotLook(look: com.bisc.flauncher.data.settings.NotificationDotLook) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { repository.setNotificationDotLook(look) }
    }

    val designPageColor: StateFlow<Int?> = repository.designPageColor.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** Back to each page's own background while the design stays. */
    fun dropDesignPageColor() {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { repository.setDesignPageColor(null) }
    }

    fun setShowNotificationDots(show: Boolean) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { repository.setShowNotificationDots(show) }
    }

    val showSettingsTips: StateFlow<Boolean> =
        repository.showSettingsTips.stateIn(viewModelScope, SharingStarted.Eagerly, false)

    fun setShowSettingsTips(show: Boolean) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { repository.setShowSettingsTips(show) }
    }

    val themedIcons: StateFlow<Boolean> =
        repository.themedIcons.stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val iconStyle: StateFlow<com.bisc.flauncher.data.settings.IconStyle> =
        repository.iconStyle.stateIn(viewModelScope, SharingStarted.Eagerly, com.bisc.flauncher.data.settings.IconStyle())

    fun setIconStyle(style: com.bisc.flauncher.data.settings.IconStyle) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { repository.setIconStyle(style) }
    }

    fun setThemedIcons(on: Boolean) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { repository.setThemedIcons(on) }
    }

    val settingsLocked: StateFlow<Boolean> =
        repository.settingsLocked.stateIn(viewModelScope, SharingStarted.Eagerly, false)

    fun setSettingsLocked(on: Boolean) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { repository.setSettingsLocked(on) }
    }

    val accessibilityMode: StateFlow<Boolean> =
        repository.accessibilityMode.stateIn(viewModelScope, SharingStarted.Eagerly, false)

    fun setAccessibilityMode(on: Boolean) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { repository.setAccessibilityMode(on) }
    }

    val widgetPaging: StateFlow<com.bisc.flauncher.data.model.WidgetPaging> =
        repository.widgetPaging.stateIn(viewModelScope, SharingStarted.Eagerly, com.bisc.flauncher.data.model.WidgetPaging())

    fun setWidgetPaging(paging: com.bisc.flauncher.data.model.WidgetPaging) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { repository.setWidgetPaging(paging) }
    }

    val motionLevel: StateFlow<com.bisc.flauncher.ui.MotionLevel> =
        repository.motionLevel.stateIn(viewModelScope, SharingStarted.Eagerly, com.bisc.flauncher.ui.MotionLevel.FULL)

    fun setMotionLevel(level: com.bisc.flauncher.ui.MotionLevel) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { repository.setMotionLevel(level) }
    }

    val motionPrefs: StateFlow<com.bisc.flauncher.ui.MotionPrefs> =
        repository.motionPrefs.stateIn(viewModelScope, SharingStarted.Eagerly, com.bisc.flauncher.ui.MotionPrefs())

    fun setMotionPrefs(prefs: com.bisc.flauncher.ui.MotionPrefs) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { repository.setMotionPrefs(prefs) }
    }

    val designEffects: StateFlow<com.bisc.flauncher.data.design.DesignEffects?> =
        repository.designEffects.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val lockPortrait: StateFlow<Boolean> = repository.lockPortrait.stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val searchCategoryRailLeft: StateFlow<Boolean> =
        repository.searchCategoryRailLeft.stateIn(viewModelScope, SharingStarted.Eagerly, false)
    fun setSearchCategoryRailLeft(left: Boolean) { viewModelScope.launch(kotlinx.coroutines.NonCancellable) { repository.setSearchCategoryRailLeft(left) } }

    val searchFavorites: StateFlow<List<String>> = repository.searchFavorites.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    fun setSearchFavorites(components: List<String>) { viewModelScope.launch(kotlinx.coroutines.NonCancellable) { repository.setSearchFavorites(components) } }

    val searchFavoritesMode: StateFlow<com.bisc.flauncher.data.model.SearchFavoritesMode> =
        repository.searchFavoritesMode.stateIn(viewModelScope, SharingStarted.Eagerly, com.bisc.flauncher.data.model.SearchFavoritesMode.BOTH)
    fun setSearchFavoritesMode(mode: com.bisc.flauncher.data.model.SearchFavoritesMode) { viewModelScope.launch(kotlinx.coroutines.NonCancellable) { repository.setSearchFavoritesMode(mode) } }


    val settingsThemeMode: StateFlow<com.bisc.flauncher.ui.theme.SettingsThemeMode> =
        repository.settingsThemeMode.stateIn(viewModelScope, SharingStarted.Eagerly, com.bisc.flauncher.ui.theme.SettingsThemeMode.LAUNCHER)

    fun setSettingsThemeMode(mode: com.bisc.flauncher.ui.theme.SettingsThemeMode) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { repository.setSettingsThemeMode(mode) }
    }

    fun setLockPortrait(lock: Boolean) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { repository.setLockPortrait(lock) }
    }

    val searchBarCornerRadiusPercent: StateFlow<Int?> =
        repository.searchBarCornerRadiusPercent.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val searchBackgroundOverride: StateFlow<BackgroundConfig?> =
        repository.searchBackgroundOverride.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val searchGlobalShade: StateFlow<Float?> =
        repository.searchGlobalShade.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    fun setSearchBackgroundConfig(config: BackgroundConfig) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { repository.setSearchBackgroundConfig(config) }
    }

    fun clearSearchBackgroundConfig() {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { repository.clearSearchBackgroundConfig() }
    }

    fun setSearchGlobalShade(shade: Float) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { repository.setSearchGlobalShade(shade) }
    }

    val searchRailBubbleAppearance: StateFlow<ElementAppearance?> =
        repository.searchRailBubbleAppearance.stateIn(viewModelScope, SharingStarted.Eagerly, null)
    fun setSearchRailBubbleAppearance(appearance: ElementAppearance) { viewModelScope.launch(kotlinx.coroutines.NonCancellable) { repository.setSearchRailBubbleAppearance(appearance) } }
    fun resetSearchRailBubbleAppearance() { viewModelScope.launch(kotlinx.coroutines.NonCancellable) { repository.resetSearchRailBubbleAppearance() } }
    val menuAppearance: StateFlow<ElementAppearance?> =
        repository.menuAppearance.stateIn(viewModelScope, SharingStarted.Eagerly, null)
    val menuCornerPercent: StateFlow<Int?> = repository.menuCornerPercent.stateIn(viewModelScope, SharingStarted.Eagerly, null)
    val searchResultsAppearance: StateFlow<ElementAppearance?> =
        repository.searchResultsAppearance.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val searchResultsCornerRadiusPercent: StateFlow<Int?> =
        repository.searchResultsCornerRadiusPercent.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val searchKeyboardCapEnabled: StateFlow<Boolean> =
        repository.searchKeyboardCapEnabled.stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val searchKeyboardCapColor: StateFlow<Int> =
        repository.searchKeyboardCapColor.stateIn(viewModelScope, SharingStarted.Eagerly, SettingsRepository.DEFAULT_KEYBOARD_CAP_COLOR)

    val searchKeyboardCapCornerRadiusPercent: StateFlow<Int> =
        repository.searchKeyboardCapCornerRadiusPercent.stateIn(viewModelScope, SharingStarted.Eagerly, 100)

    val searchKeyboardCapArrow: StateFlow<Boolean> =
        repository.searchKeyboardCapArrow.stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val searchScopeInCap: StateFlow<Boolean> =
        repository.searchScopeInCap.stateIn(viewModelScope, SharingStarted.Eagerly, false)
    fun setSearchScopeInCap(on: Boolean) { viewModelScope.launch(kotlinx.coroutines.NonCancellable) { repository.setSearchScopeInCap(on) } }

    val globalBackground: StateFlow<BackgroundConfig> =
        repository.globalBackground.stateIn(viewModelScope, SharingStarted.Eagerly, BackgroundConfig())

    val appListShowAzIndex: StateFlow<Boolean> =
        repository.appListShowAzIndex.stateIn(viewModelScope, SharingStarted.Eagerly, true)
    val searchHideStatusBar: StateFlow<Boolean> =
        repository.searchHideStatusBar.stateIn(viewModelScope, SharingStarted.Eagerly, true)
    val searchCategoryOrder: StateFlow<List<SearchCategory>> =
        repository.searchCategoryOrder.stateIn(viewModelScope, SharingStarted.Eagerly, SearchCategory.entries)
    val searchCategoryModes: StateFlow<Map<SearchCategory, com.bisc.flauncher.data.model.CategoryMode>> =
        repository.searchCategoryModes.stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    fun setSearchCategoryModes(modes: Map<SearchCategory, com.bisc.flauncher.data.model.CategoryMode>) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { repository.setSearchCategoryModes(modes) }
    }

    val categoryColors: StateFlow<Map<SearchCategory, Int?>> =
        combine(SearchCategory.entries.map { c -> repository.categoryColor(c).map { color -> c to color } }) { pairs -> pairs.toMap() }
            .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    val categoryIcons: StateFlow<Map<SearchCategory, String?>> =
        combine(SearchCategory.entries.map { c -> repository.categoryIcon(c).map { icon -> c to icon } }) { pairs -> pairs.toMap() }
            .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    fun setCategoryIcon(category: SearchCategory, icon: String?) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { repository.setCategoryIcon(category, icon) }
    }
    val searchAiApps: StateFlow<List<String>> =
        repository.searchAiApps.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val searchBrowserApp: StateFlow<String?> =
        repository.searchBrowserApp.stateIn(viewModelScope, SharingStarted.Eagerly, null)
    val searchMapsApp: StateFlow<String?> =
        repository.searchMapsApp.stateIn(viewModelScope, SharingStarted.Eagerly, null)
    val webSearchBrowserApp: StateFlow<String?> =
        repository.webSearchBrowserApp.stateIn(viewModelScope, SharingStarted.Eagerly, null)
    val mapSearchApp: StateFlow<String?> =
        repository.mapSearchApp.stateIn(viewModelScope, SharingStarted.Eagerly, null)
    val searchEngines: StateFlow<List<WebEngine>> =
        repository.searchEngines.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val baseLook: StateFlow<ElementAppearance?> = repository.baseLook.stateIn(viewModelScope, SharingStarted.Eagerly, null)
    val baseBorderColor: StateFlow<Int?> = repository.baseBorderColor.stateIn(viewModelScope, SharingStarted.Eagerly, null)
    val baseContentColor: StateFlow<Int?> = repository.baseContentColor.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val appListHeaderLetterAppearance: StateFlow<ElementAppearance> =
        repository.appListHeaderLetterAppearance.stateIn(
            viewModelScope, SharingStarted.Eagerly, ElementAppearance(fillMode = ElementFillMode.NONE, borderEnabled = true)
        )

    val appListSearchButtonAppearance: StateFlow<ElementAppearance?> =
        repository.appListSearchButtonAppearance.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    fun setAppListSearchButtonAppearance(appearance: ElementAppearance) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { repository.setAppListSearchButtonAppearance(appearance) }
    }

    val appListShowSearchButton: StateFlow<Boolean> =
        repository.appListShowSearchButton.stateIn(viewModelScope, SharingStarted.Eagerly, true)

    fun setAppListShowSearchButton(show: Boolean) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { repository.setAppListShowSearchButton(show) }
    }

    /** What the search of one page looks in, see [com.bisc.flauncher.data.model.SearchScopes]. */
    private val searchScopeFlows = HashMap<String, StateFlow<Set<SearchCategory>?>>()
    fun searchScope(entry: String): StateFlow<Set<SearchCategory>?> = searchScopeFlows.getOrPut(entry) {
        repository.searchScope(entry).stateIn(viewModelScope, SharingStarted.Eagerly, com.bisc.flauncher.data.model.SearchScopes.default(entry))
    }
    fun setSearchScope(entry: String, scope: Set<SearchCategory>?) { viewModelScope.launch(kotlinx.coroutines.NonCancellable) { repository.setSearchScope(entry, scope) } }

    private val searchBarFlows = mutableMapOf<String, StateFlow<com.bisc.flauncher.data.model.SearchBarLook>>()
    /** One place's search field and the bar around it, see SearchBars. */
    fun searchBarLook(place: String): StateFlow<com.bisc.flauncher.data.model.SearchBarLook> = searchBarFlows.getOrPut(place) {
        repository.searchBarLook(place).stateIn(viewModelScope, SharingStarted.Eagerly, com.bisc.flauncher.data.model.SearchBarLook())
    }
    fun setSearchBarLook(place: String, look: com.bisc.flauncher.data.model.SearchBarLook) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { repository.setSearchBarLook(place, look) }
    }

    // ---- App grid page ----

    val appGridColumns: StateFlow<Int> = repository.appGridColumns.stateIn(viewModelScope, SharingStarted.Eagerly, 4)
    fun setAppGridColumns(columns: Int) { viewModelScope.launch(kotlinx.coroutines.NonCancellable) { repository.setAppGridColumns(columns) } }

    val appGridHorizontal: StateFlow<Boolean> = repository.appGridHorizontal.stateIn(viewModelScope, SharingStarted.Eagerly, false)
    fun setAppGridHorizontal(horizontal: Boolean) { viewModelScope.launch(kotlinx.coroutines.NonCancellable) { repository.setAppGridHorizontal(horizontal) } }
    val appGridRows: StateFlow<Int> = repository.appGridRows.stateIn(viewModelScope, SharingStarted.Eagerly, 0)
    fun setAppGridRows(rows: Int) { viewModelScope.launch(kotlinx.coroutines.NonCancellable) { repository.setAppGridRows(rows) } }
    val appGridPageDots: StateFlow<Boolean> = repository.appGridPageDots.stateIn(viewModelScope, SharingStarted.Eagerly, true)
    fun setAppGridPageDots(show: Boolean) { viewModelScope.launch(kotlinx.coroutines.NonCancellable) { repository.setAppGridPageDots(show) } }

    val appGridIconSizePercent: StateFlow<Int> = repository.appGridIconSizePercent.stateIn(viewModelScope, SharingStarted.Eagerly, 100)
    fun setAppGridIconSizePercent(percent: Int) { viewModelScope.launch(kotlinx.coroutines.NonCancellable) { repository.setAppGridIconSizePercent(percent) } }

    val appGridShowLabels: StateFlow<Boolean> = repository.appGridShowLabels.stateIn(viewModelScope, SharingStarted.Eagerly, true)
    fun setAppGridShowLabels(show: Boolean) { viewModelScope.launch(kotlinx.coroutines.NonCancellable) { repository.setAppGridShowLabels(show) } }

    val appGridBarPosition: StateFlow<AppGridBarPosition> =
        repository.appGridBarPosition.stateIn(viewModelScope, SharingStarted.Eagerly, AppGridBarPosition.BOTTOM)
    fun setAppGridBarPosition(position: AppGridBarPosition) { viewModelScope.launch(kotlinx.coroutines.NonCancellable) { repository.setAppGridBarPosition(position) } }



    val appGridBarAppearance: StateFlow<ElementAppearance?> =
        repository.appGridBarAppearance.stateIn(viewModelScope, SharingStarted.Eagerly, null)
    fun setAppGridBarAppearance(appearance: ElementAppearance) { viewModelScope.launch(kotlinx.coroutines.NonCancellable) { repository.setAppGridBarAppearance(appearance) } }
    fun resetAppGridBarAppearance() { viewModelScope.launch(kotlinx.coroutines.NonCancellable) { repository.resetAppGridBarAppearance() } }
    fun resetAppListSearchButtonAppearance() { viewModelScope.launch(kotlinx.coroutines.NonCancellable) { repository.resetAppListSearchButtonAppearance() } }
    fun resetSearchResultsAppearance() { viewModelScope.launch(kotlinx.coroutines.NonCancellable) { repository.resetSearchResultsAppearance() } }

    val appGridFolderIds: StateFlow<List<Long>> = repository.appGridFolderIds.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    fun setAppGridFolderIds(ids: List<Long>) { viewModelScope.launch(kotlinx.coroutines.NonCancellable) { repository.setAppGridFolderIds(ids) } }

    val appGridFoldersAlphabetical: StateFlow<Boolean> =
        repository.appGridFoldersAlphabetical.stateIn(viewModelScope, SharingStarted.Eagerly, false)
    fun setAppGridFoldersAlphabetical(alphabetical: Boolean) { viewModelScope.launch(kotlinx.coroutines.NonCancellable) { repository.setAppGridFoldersAlphabetical(alphabetical) } }

    val appGridHideFolderApps: StateFlow<Boolean> =
        repository.appGridHideFolderApps.stateIn(viewModelScope, SharingStarted.Eagerly, false)
    fun setAppGridHideFolderApps(hide: Boolean) { viewModelScope.launch(kotlinx.coroutines.NonCancellable) { repository.setAppGridHideFolderApps(hide) } }

    /** Own colors of the two accented surfaces; null = follow [accentColor]. */
    val chargingAnimationColor: StateFlow<Int?> =
        repository.chargingAnimationColor.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    fun setChargingAnimationColor(color: Int?) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { repository.setChargingAnimationColor(color) }
    }

    val chargingAnimationEnabled: StateFlow<Boolean> =
        repository.chargingAnimationEnabled.stateIn(viewModelScope, SharingStarted.Eagerly, true)

    fun setChargingAnimationEnabled(enabled: Boolean) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { repository.setChargingAnimationEnabled(enabled) }
    }

    val pages: StateFlow<List<LauncherPage>> =
        pageContentRepository.pages.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val allPages: StateFlow<List<LauncherPage>> =
        pageContentRepository.allPages.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val gestureActions: StateFlow<Map<HomeGesture, GestureAction>> =
        combine(HomeGesture.entries.map { repository.gestureAction(it) }) { actions ->
            HomeGesture.entries.zip(actions.toList()).toMap()
        }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    private val _installedApps = MutableStateFlow<List<AppInfo>>(emptyList())

    val appOverrides: StateFlow<Map<String, AppOverride>> =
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

    // ---- Categories ----

    val categorySymbolsPage: StateFlow<Boolean> = repository.categorySymbolsIn("page").stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val folderIconsInSearch: StateFlow<Boolean> = repository.folderIconsInSearch.stateIn(viewModelScope, SharingStarted.Eagerly, true)

    fun setFolderIconsInSearch(show: Boolean) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { repository.setFolderIconsInSearch(show) }
    }

    fun setCategorySymbols(place: String, show: Boolean) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { repository.setCategorySymbolsIn(place, show) }
    }



    val categoryPalette: StateFlow<List<Int>> = repository.categoryPalette.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val categories: StateFlow<List<com.bisc.flauncher.data.model.Category>> =
        categoryRepository.categories.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** Every category with what it holds now, smart ones worked out. */
    val resolvedCategories: StateFlow<List<com.bisc.flauncher.data.model.ResolvedCategory>> =
        categoryRepository.resolvedFlow(labeledApps, appOverrides.map { o -> o.filterValues { it.hiddenFromAppList }.keys })
            .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** Android's own kinds not yet made into a category of the same name. */
    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val androidCategorySuggestions: StateFlow<List<com.bisc.flauncher.data.repository.AndroidSuggestion>> =
        combine(browsableApps, categories) { apps, cats -> apps to cats.map { it.name.lowercase() }.toSet() }
            .mapLatest { (apps, names) ->
                categoryRepository.androidSuggestions(apps, names)
            }
            .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    fun addCategory(name: String, rule: com.bisc.flauncher.data.model.CategoryRule? = null, iconKey: String? = null, ruleParam: String? = null, onCreated: (Long) -> Unit = {}) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { onCreated(categoryRepository.add(name, iconKey = iconKey, rule = rule, ruleParam = ruleParam)) }
    }

    fun reorderCategoryMembers(ordered: List<com.bisc.flauncher.data.model.CategoryMember>) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { categoryRepository.reorderMembers(ordered) }
    }

    /** One smart category per Android kind on the phone, for a start without categories. */
    fun setUpCategoriesAutomatically() {
        val suggestions = androidCategorySuggestions.value
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { suggestions.forEach { categoryRepository.addSmartFromSuggestion(it) } }
    }

    fun addCategoryFromSuggestion(suggestion: com.bisc.flauncher.data.repository.AndroidSuggestion) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { categoryRepository.addFromSuggestion(suggestion) }
    }

    fun updateCategory(category: com.bisc.flauncher.data.model.Category) {
        // Save closes the screen right away; the write must not die with it.
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { categoryRepository.update(category) }
    }

    fun deleteCategory(category: com.bisc.flauncher.data.model.Category) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) {
            categoryRepository.delete(category)
            pageContentRepository.removeEntriesEverywhere(com.bisc.flauncher.data.model.GridItemType.CATEGORY, category.id.toString())
            folderRepository.unlinkCategory(category.id)
        }
    }

    fun reorderCategories(ordered: List<com.bisc.flauncher.data.model.Category>) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { categoryRepository.reorder(ordered) }
    }

    fun setCategoryMember(categoryId: Long, type: com.bisc.flauncher.data.model.GridItemType, payload: String, inCategory: Boolean) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { categoryRepository.setMember(categoryId, type, payload, inCategory) }
    }

    fun replaceCategoryMembers(categoryId: Long, members: List<Pair<com.bisc.flauncher.data.model.GridItemType, String>>) {
        // Save closes the screen right away; the write must not die with it.
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { categoryRepository.replaceMembers(categoryId, members) }
    }

    fun resolveLabel(componentName: ComponentName): String {
        val custom = appOverrides.value[componentName.flattenToString()]?.customLabel
        return if (!custom.isNullOrBlank()) custom else installedAppsRepository.rawLabelFor(componentName)
    }

    fun saveAppOverride(
        componentName: ComponentName,
        customLabel: String?,
        hiddenFromAppList: Boolean,
        hiddenFromSearch: Boolean,
        revealMode: RevealMode,
        revealCode: String?,
        iconShape: IconShape?,
        iconSizePercent: Int?,
        hiddenFromAppGrid: Boolean = false
    ) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) {
            val effectiveMode = if (!hiddenFromSearch) revealMode else RevealMode.NONE
            val existing = appOverrides.value[componentName.flattenToString()]
            appOverrideRepository.save(
                AppOverride(
                    componentName = componentName.flattenToString(),
                    iconPackPackage = existing?.iconPackPackage,
                    iconPackDrawable = existing?.iconPackDrawable,
                    iconShape = iconShape,
                    iconSizePercent = iconSizePercent?.coerceIn(0, 200),
                    customLabel = customLabel?.trim()?.takeIf { it.isNotEmpty() },
                    hiddenFromAppList = hiddenFromAppList,
                    hiddenFromSearch = hiddenFromSearch,
                    hiddenFromAppGrid = hiddenFromAppGrid,
                    revealMode = effectiveMode,
                    revealCode = if (effectiveMode == RevealMode.SEARCH_CODE) revealCode?.takeIf { it.isNotEmpty() } else null
                )
            )
        }
    }

    fun setAppIcon(componentName: ComponentName, packPackage: String?, packDrawable: String?) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) {
            val key = componentName.flattenToString()
            val current = appOverrides.value[key] ?: AppOverride(key)
            appOverrideRepository.save(current.copy(iconPackPackage = packPackage, iconPackDrawable = packDrawable))
        }
    }



    val pinnedShortcuts: StateFlow<List<com.bisc.flauncher.data.model.PinnedShortcut>> =
        shortcutRepository.pinnedShortcuts.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val savedMapTargets: StateFlow<List<com.bisc.flauncher.data.model.SavedMapTarget>> =
        mapsRepository.targets.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _iconPacks = MutableStateFlow<List<IconPackInfo>>(emptyList())
    val iconPacks: StateFlow<List<IconPackInfo>> = _iconPacks.asStateFlow()

    private val _shortcutAppPickerOpen = MutableStateFlow(false)
    val shortcutAppPickerOpen: StateFlow<Boolean> = _shortcutAppPickerOpen.asStateFlow()

    private val _shortcutPickerForApp = MutableStateFlow<AppInfo?>(null)
    val shortcutPickerForApp: StateFlow<AppInfo?> = _shortcutPickerForApp.asStateFlow()

    private val _availableShortcuts = MutableStateFlow<List<ShortcutInfo>>(emptyList())
    val availableShortcuts: StateFlow<List<ShortcutInfo>> = _availableShortcuts.asStateFlow()

    fun hasShortcutHostPermission(): Boolean = shortcutRepository.hasPermission()

    fun loadShortcutIcon(info: ShortcutInfo) = shortcutRepository.loadIcon(info)

    init {
        viewModelScope.launch { _iconPacks.value = iconPackRepository.installedIconPacks() }
        viewModelScope.launch {
            _installedApps.value = installedAppsRepository.getLaunchableApps()
            installedAppsRepository.packageChanges().collectLatest {
                _installedApps.value = installedAppsRepository.getLaunchableApps()
            }
        }
    }

    /** Persists the chosen Light/Dark/System and immediately re-stamps the background and every
     *  box/card/widget/dock/panel's default fill to match it (see ThemeRepository.reapplyTheme) - 
     *  Light/Dark/System is FLauncher's only appearance control, there's no separate preset layered
     *  on top of it. Switching it clears per-surface customizations back to automatic, hence the
     *  confirm dialog. */
    fun applyTheme(theme: ThemePreference) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) {
            repository.setTheme(theme)
            themeRepository.reapplyTheme()
        }
    }

    fun setAppOverviewHandedness(handedness: Handedness) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { repository.setAppOverviewHandedness(handedness) }
    }

    fun selectIconPack(packageName: String?) {
        viewModelScope.launch { iconPackRepository.selectPack(packageName) }
    }

    fun setFontPreference(font: FontPreference) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { repository.setFontPreference(font) }
    }

    fun setIconShape(shape: IconShape) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { repository.setIconShape(shape) }
    }

    fun setIconSizePercent(percent: Int) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { repository.setIconSizePercent(percent) }
    }

    fun setFolderCardAppearance(appearance: ElementAppearance) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { repository.setFolderCardAppearance(appearance) }
    }

    fun setGlobalBackground(config: BackgroundConfig) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { repository.setGlobalBackground(config) }
    }

    fun setBackgroundForAll(config: BackgroundConfig) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) {
            repository.setBackgroundForAll(config, pageContentRepository.allPages.first().map { it.id })
        }
    }

    fun setSearchAppearance(appearance: ElementAppearance) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { repository.setSearchAppearance(appearance) }
    }

    fun setSearchKeyboardAutoOpen(enabled: Boolean) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { repository.setSearchKeyboardAutoOpen(enabled) }
    }

    fun setSearchBarCornerRadiusPercent(percent: Int) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { repository.setSearchBarCornerRadiusPercent(percent) }
    }

    val searchFieldAppearance: StateFlow<ElementAppearance?> =
        repository.searchFieldAppearance.stateIn(viewModelScope, SharingStarted.Eagerly, null)
    fun setSearchFieldAppearance(appearance: ElementAppearance) { viewModelScope.launch(kotlinx.coroutines.NonCancellable) { repository.setSearchFieldAppearance(appearance) } }
    fun resetSearchFieldAppearance() { viewModelScope.launch(kotlinx.coroutines.NonCancellable) { repository.resetSearchFieldAppearance() } }

    val searchFieldCornerRadiusPercent: StateFlow<Int?> =
        repository.searchFieldCornerRadiusPercent.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val appListSearchButtonCornerPercent: StateFlow<Int?> =
        repository.appListSearchButtonCornerPercent.stateIn(viewModelScope, SharingStarted.Eagerly, null)
    val alphabetRailCornerPercent: StateFlow<Int?> =
        repository.alphabetRailCornerPercent.stateIn(viewModelScope, SharingStarted.Eagerly, null)
    fun setAlphabetRailCornerPercent(percent: Int) { viewModelScope.launch(kotlinx.coroutines.NonCancellable) { repository.setAlphabetRailCornerPercent(percent) } }
    fun setAppListSearchButtonCornerPercent(percent: Int) { viewModelScope.launch(kotlinx.coroutines.NonCancellable) { repository.setAppListSearchButtonCornerPercent(percent) } }
    val appGridFieldCornerPercent: StateFlow<Int?> =
        repository.appGridFieldCornerPercent.stateIn(viewModelScope, SharingStarted.Eagerly, null)
    fun setAppGridFieldCornerPercent(percent: Int) { viewModelScope.launch(kotlinx.coroutines.NonCancellable) { repository.setAppGridFieldCornerPercent(percent) } }

    val searchRailAppearance: StateFlow<ElementAppearance?> =
        repository.searchRailAppearance.stateIn(viewModelScope, SharingStarted.Eagerly, null)
    fun setSearchRailAppearance(appearance: ElementAppearance) { viewModelScope.launch(kotlinx.coroutines.NonCancellable) { repository.setSearchRailAppearance(appearance) } }
    fun resetSearchRailAppearance() { viewModelScope.launch(kotlinx.coroutines.NonCancellable) { repository.resetSearchRailAppearance() } }
    val searchRailCornerRadiusPercent: StateFlow<Int?> =
        repository.searchRailCornerRadiusPercent.stateIn(viewModelScope, SharingStarted.Eagerly, null)
    fun setSearchRailCornerRadiusPercent(percent: Int) { viewModelScope.launch(kotlinx.coroutines.NonCancellable) { repository.setSearchRailCornerRadiusPercent(percent) } }
    fun setSearchFieldCornerRadiusPercent(percent: Int) { viewModelScope.launch(kotlinx.coroutines.NonCancellable) { repository.setSearchFieldCornerRadiusPercent(percent) } }

    fun setSearchResultsAppearance(appearance: ElementAppearance) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { repository.setSearchResultsAppearance(appearance) }
    }

    val searchResultsSections: StateFlow<Boolean> =
        repository.searchResultsSections.stateIn(viewModelScope, SharingStarted.Eagerly, false)
    fun setSearchResultsSections(on: Boolean) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { repository.setSearchResultsSections(on) }
    }
    val searchResultsEdgeToEdge: StateFlow<Boolean> =
        repository.searchResultsEdgeToEdge.stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val searchBarAtBottom: StateFlow<Boolean> =
        repository.searchBarAtBottom.stateIn(viewModelScope, SharingStarted.Eagerly, false)

    fun setSearchBarAtBottom(show: Boolean) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { repository.setSearchBarAtBottom(show) }
    }

    val searchBarShowCategories: StateFlow<Boolean> =
        repository.searchBarShowCategories.stateIn(viewModelScope, SharingStarted.Eagerly, true)

    fun setSearchBarShowCategories(show: Boolean) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { repository.setSearchBarShowCategories(show) }
    }


    fun setSearchResultsEdgeToEdge(edgeToEdge: Boolean) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { repository.setSearchResultsEdgeToEdge(edgeToEdge) }
    }

    fun setSearchResultsCornerRadiusPercent(percent: Int) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { repository.setSearchResultsCornerRadiusPercent(percent) }
    }

    fun setSearchKeyboardCapEnabled(enabled: Boolean) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { repository.setSearchKeyboardCapEnabled(enabled) }
    }

    fun setSearchKeyboardCapColor(color: Int) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { repository.setSearchKeyboardCapColor(color) }
    }

    fun setSearchKeyboardCapCornerRadiusPercent(percent: Int) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { repository.setSearchKeyboardCapCornerRadiusPercent(percent) }
    }

    fun setSearchKeyboardCapArrow(enabled: Boolean) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { repository.setSearchKeyboardCapArrow(enabled) }
    }

    fun setAccentColor(argb: Int) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { repository.setAccentColor(argb) }
    }

    fun setAppListShowAzIndex(show: Boolean) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { repository.setAppListShowAzIndex(show) }
    }

    fun setSearchHideStatusBar(hide: Boolean) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { repository.setSearchHideStatusBar(hide) }
    }

    fun setSearchCategoryOrder(order: List<SearchCategory>) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { repository.setSearchCategoryOrder(order) }
    }

    fun setCategoryColor(category: SearchCategory, color: Int) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { repository.setCategoryColor(category, color) }
    }

    fun setSearchAiApps(packages: List<String>) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { repository.setSearchAiApps(packages) }
    }

    fun setSearchBrowserApp(packageName: String?) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { repository.setSearchBrowserApp(packageName) }
    }

    fun setWebSearchBrowserApp(packageName: String?) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { repository.setWebSearchBrowserApp(packageName) }
    }

    /** Saves a kind's basic tile look; null or a plain default clears it. */
    fun setTileLook(kind: String, face: com.bisc.flauncher.data.model.TileFace?) {
        val json = face?.takeUnless { it.lookIsDefault }?.toJson()
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { repository.setTileLook(kind, json) }
    }

    fun setMapSearchApp(packageName: String?) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { repository.setMapSearchApp(packageName) }
    }

    fun setSearchMapsApp(packageName: String?) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { repository.setSearchMapsApp(packageName) }
    }

    fun setSearchEngines(engines: List<WebEngine>) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { repository.setSearchEngines(engines) }
    }

    fun setAppListHeaderLetterAppearance(appearance: ElementAppearance) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { repository.setAppListHeaderLetterAppearance(appearance) }
    }

    fun setGestureAction(gesture: HomeGesture, action: GestureAction) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) { repository.setGestureAction(gesture, action) }
    }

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

}
