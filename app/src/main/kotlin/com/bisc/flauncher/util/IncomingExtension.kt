package com.bisc.flauncher.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.withContext
import java.util.zip.ZipInputStream

/**
 * A design or wallpaper pack handed to the launcher from outside: a file opened with Freiraum. The
 * settings page for that kind picks it up, installs it and shows its preview.
 */
object IncomingExtension {
    enum class Kind { DESIGN, PACK }
    data class Pending(val uri: Uri, val kind: Kind)

    val pending = MutableStateFlow<Pending?>(null)

    /** Whether [intent] hands over a file or link at all (cheap, before any reading). */
    fun isCandidate(intent: Intent?): Boolean = intent?.action == Intent.ACTION_VIEW && intent.data != null

    /** Reads what [intent] hands over; null if it is neither a design nor a pack. */
    suspend fun read(context: Context, intent: Intent): Pending? = withContext(Dispatchers.IO) {
        val data = intent.data ?: return@withContext null
        if (data.scheme != "content" && data.scheme != "file") return@withContext null
        runCatching { kindOf(context, data)?.let { Pending(data, it) } }.getOrNull()
    }

    /** By what is inside, not by the file's name: downloads often arrive without one. A theme (a pack
     *  with a design) is a pack. */
    private fun kindOf(context: Context, uri: Uri): Kind? =
        context.contentResolver.openInputStream(uri)?.use { input ->
            ZipInputStream(input).use { zip ->
                var design = false
                var checked = 0
                while (checked++ < 64) {
                    val entry = zip.nextEntry ?: break
                    when (entry.name) {
                        "pack.json" -> return@use Kind.PACK
                        "design.json" -> design = true
                    }
                }
                if (design) Kind.DESIGN else null
            }
        }
}
