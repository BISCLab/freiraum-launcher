package com.bisc.flauncher

import android.app.Application
import android.content.Context
import com.bisc.flauncher.data.backup.BackupManager
import com.bisc.flauncher.data.settings.SettingsRepository
import com.bisc.flauncher.util.ExternalApps
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

@HiltAndroidApp
class FLauncherApplication : Application() {
    @Inject lateinit var settings: SettingsRepository
    @Inject lateinit var partPictures: com.bisc.flauncher.util.PartPictureCleanup

    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(base)
        BackupManager.applyStagedRestore(base)
    }

    override fun onCreate() {
        super.onCreate()
        com.bisc.flauncher.util.CrashLog.install(this)
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        scope.launch { settings.pinColorModes() }
        scope.launch { settings.migratePanorama() }
        scope.launch {
            settings.migrateDockSearchField()
            runCatching { partPictures.run() }
        }
        scope.launch { settings.searchBrowserApp.collect { ExternalApps.browser = it } }
        scope.launch { settings.searchMapsApp.collect { ExternalApps.maps = it } }
        scope.launch { settings.webSearchBrowserApp.collect { ExternalApps.webSearch = it } }
        scope.launch { settings.mapSearchApp.collect { ExternalApps.mapSearch = it } }
        com.bisc.flauncher.data.model.TileLooks.byName.forEach { (kind, slot) ->
            scope.launch(Dispatchers.Main) {
                settings.tileLook(kind).collect { slot.saved = com.bisc.flauncher.data.model.TileFace.fromJson(it) }
            }
        }
    }
}
