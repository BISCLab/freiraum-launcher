package com.bisc.freiraum.data

import android.content.Context
import java.io.File

/** The names of the app's database and settings file, and the move from the names they had before. */
object DataFiles {
    const val DATABASE = "freiraum.db"
    const val SETTINGS = "freiraum_settings"

    private const val OLD_DATABASE = "flauncher.db"
    private const val OLD_SETTINGS = "flauncher_settings"

    /** Before anything opens them: files under the old names move to the new ones, with all their data. */
    fun moveOldNames(context: Context) {
        runCatching {
            val db = context.getDatabasePath(DATABASE)
            val old = context.getDatabasePath(OLD_DATABASE)
            if (old.exists() && !db.exists()) {
                listOf("", "-wal", "-shm", "-journal").forEach { end ->
                    File(old.path + end).takeIf { it.exists() }?.renameTo(File(db.path + end))
                }
            }
        }
        runCatching {
            val dir = File(context.filesDir, "datastore")
            val settings = File(dir, "$SETTINGS.preferences_pb")
            val old = File(dir, "$OLD_SETTINGS.preferences_pb")
            if (old.exists() && !settings.exists()) old.renameTo(settings)
        }
    }
}
