package com.bisc.flauncher.ui.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.platform.LocalContext
import com.bisc.flauncher.data.widgets.SourceWidgetInfo
import com.bisc.flauncher.data.widgets.SourceWidgets
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** The widgets installed apps offer to Freiraum, looked up once per screen. */
@Composable
internal fun rememberSourceWidgets(): List<SourceWidgetInfo> {
    val context = LocalContext.current
    val found by produceState(emptyList<SourceWidgetInfo>()) {
        value = withContext(Dispatchers.IO) { SourceWidgets.discover(context) }
    }
    return found
}
