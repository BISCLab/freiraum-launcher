package com.bisc.freiraum

import android.app.Application
import android.content.Context
import com.bisc.freiraum.data.backup.BackupManager
import com.bisc.freiraum.data.settings.SettingsRepository
import com.bisc.freiraum.util.ExternalApps
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.first

@HiltAndroidApp
class FreiraumApplication : Application() {
    @Inject lateinit var settings: SettingsRepository
    @Inject lateinit var partPictures: com.bisc.freiraum.util.PartPictureCleanup
    @Inject lateinit var weather: com.bisc.freiraum.data.repository.WeatherRepository
    @Inject lateinit var pageRows: com.bisc.freiraum.data.db.PageRowDao
    @Inject lateinit var folderItems: com.bisc.freiraum.data.db.FolderItemDao

    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(base)
        com.bisc.freiraum.data.DataFiles.moveOldNames(base)
        BackupManager.applyStagedRestore(base)
    }

    override fun onCreate() {
        super.onCreate()
        com.bisc.freiraum.util.CrashLog.install(this)
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        scope.launch { settings.pinColorModes() }
        scope.launch { settings.migratePanorama() }
        scope.launch {
            runCatching {
                com.bisc.freiraum.data.widgets.AppConnections.settle(
                    this@FreiraumApplication,
                    weatherInUse = weather.snapshot.first() != null,
                    placedWidgetPayloads = pageRows.sourceWidgetPayloads() + folderItems.sourceWidgetPayloads()
                )
            }
        }
        scope.launch {
            settings.migrateDockSearchField()
            runCatching { partPictures.run() }
        }
        scope.launch { settings.searchBrowserApp.collect { ExternalApps.browser = it } }
        scope.launch { settings.searchMapsApp.collect { ExternalApps.maps = it } }
        scope.launch { settings.webSearchBrowserApp.collect { ExternalApps.webSearch = it } }
        scope.launch { settings.mapSearchApp.collect { ExternalApps.mapSearch = it } }
        com.bisc.freiraum.data.model.TileLooks.byName.forEach { (kind, slot) ->
            scope.launch(Dispatchers.Main) {
                settings.tileLook(kind).collect { slot.saved = com.bisc.freiraum.data.model.TileFace.fromJson(it) }
            }
        }
    }
}
