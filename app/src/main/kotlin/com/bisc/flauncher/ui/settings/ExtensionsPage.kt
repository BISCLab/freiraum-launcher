package com.bisc.flauncher.ui.settings

import android.content.Context
import android.content.Intent
import androidx.core.net.toUri

/** The page in the browser that shows every wallpaper pack and theme, and the weather sources.
 *  The launcher has no internet access, so finding and downloading happens there. */
internal const val EXTENSIONS_URL = "https://bisclab.github.io/freiraum-launcher/"

internal fun openExtensionsPage(context: Context, section: String = "") {
    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, (EXTENSIONS_URL + section).toUri()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
}
