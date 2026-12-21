package com.bisc.flauncher.util

import android.content.Context
import com.bisc.flauncher.data.settings.SettingsRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

/** Deletes the pictures parts were once filled with: that fill is gone, so none is used any more. */
@Singleton
class PartPictureCleanup @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settings: SettingsRepository
) {
    suspend fun run() {
        settings.dropPartPictureKeys()
        File(context.filesDir, "backgrounds").listFiles()
            ?.filter { it.name.startsWith("part_") }
            ?.forEach { runCatching { it.delete() } }
    }
}
