package com.bisc.flauncher.util

import android.content.Context
import com.bisc.flauncher.data.db.FolderDao
import com.bisc.flauncher.data.db.FolderItemDao
import com.bisc.flauncher.data.db.PageRowDao
import com.bisc.flauncher.data.settings.SettingsRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Deletes the pictures of parts that no part uses any more. Every pick is a file of its own, so
 * parts sharing a picture keep it when one of them gets another; this clears the rest.
 */
@Singleton
class PartPictureCleanup @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settings: SettingsRepository,
    private val rowDao: PageRowDao,
    private val folderDao: FolderDao,
    private val folderItemDao: FolderItemDao
) {
    suspend fun run() {
        val used = buildSet {
            addAll(settings.partPicturePaths())
            rowDao.observeAll().first().forEach { add(it.elementImage) }
            folderDao.observeAll().first().forEach { add(it.elementImage) }
            folderItemDao.observeAll().first().forEach { add(it.elementImage) }
        }.filterNotNull().map { File(it).name }.toSet()
        // Picked moments ago and maybe not saved yet: left alone until the next start.
        val recent = System.currentTimeMillis() - 60 * 60 * 1000L
        File(context.filesDir, "backgrounds").listFiles()
            ?.filter { it.name.startsWith("part_") && it.name !in used && it.lastModified() < recent }
            ?.forEach { runCatching { it.delete() } }
    }
}
