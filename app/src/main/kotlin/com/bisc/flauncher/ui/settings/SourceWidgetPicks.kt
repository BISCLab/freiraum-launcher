package com.bisc.flauncher.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.bisc.flauncher.R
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

/** The apps behind [sources], for the one line that leads to them: "Folium, …". */
internal fun sourceAppsSummary(sources: List<SourceWidgetInfo>): String =
    sources.map { it.appLabel }.distinct().joinToString(", ")

/** The widgets of other apps, each app with its name and icon over its widgets. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SourceWidgetsSheet(sources: List<SourceWidgetInfo>, onPick: (SourceWidgetInfo) -> Unit, onDismiss: () -> Unit) {
    ModalBottomSheet(sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), onDismissRequest = onDismiss) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(stringResource(R.string.source_widgets_title), style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(bottom = 8.dp))
            sources.groupBy { it.packageName }.forEach { (pkg, widgets) ->
                Row(
                    Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 4.dp, start = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AppIcon(pkg, 24.dp)
                    Text(widgets.first().appLabel, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                }
                widgets.forEach { source ->
                    SettingsPreference(icon = Icons.Filled.Extension, title = source.name, onClick = { onPick(source) }, trailing = null)
                }
            }
        }
    }
}
