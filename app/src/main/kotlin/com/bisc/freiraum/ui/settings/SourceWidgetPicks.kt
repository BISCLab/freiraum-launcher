package com.bisc.freiraum.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.bisc.freiraum.R
import com.bisc.freiraum.data.widgets.SourceWidgetChoice
import com.bisc.freiraum.data.widgets.SourceWidgetInfo
import com.bisc.freiraum.data.widgets.SourceWidgets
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

/** The apps behind [sources], for the one line that leads to them: "HTML Organizer, …". */
internal fun sourceAppsSummary(sources: List<SourceWidgetInfo>): String =
    sources.map { it.appLabel }.distinct().joinToString(", ")

/** The widgets of other apps, each app with its name and icon over its widgets. A widget that
 *  asks for a pick (e.g. which folder) shows its choices next; [onPick] gets the payload to place. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SourceWidgetsSheet(sources: List<SourceWidgetInfo>, onPick: (String) -> Unit, onDismiss: () -> Unit) {
    var choosing by remember { mutableStateOf<SourceWidgetInfo?>(null) }
    ModalBottomSheet(sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), onDismissRequest = onDismiss) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            val widget = choosing
            if (widget != null) {
                SourceWidgetChoices(widget, onBack = { choosing = null }) { choice ->
                    val payload = widget.payloadWith(choice.id)
                    SourceWidgets.rememberName(payload, "${widget.name}: ${choice.name} · ${widget.appLabel}")
                    onPick(payload)
                }
                return@Column
            }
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
                    SettingsPreference(
                        icon = Icons.Filled.Extension,
                        title = source.name,
                        summary = source.choose?.let { stringResource(R.string.source_widget_choose_summary, it) },
                        onClick = { if (source.choose != null) choosing = source else onPick(source.payload) },
                        trailing = source.choose?.let { { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null) } }
                    )
                }
            }
        }
    }
}

/** The second step for a widget that asks for a pick: what the app offers, asked once. */
@Composable
private fun SourceWidgetChoices(widget: SourceWidgetInfo, onBack: () -> Unit, onChoice: (SourceWidgetChoice) -> Unit) {
    val context = LocalContext.current
    val choices by produceState<List<SourceWidgetChoice>?>(null, widget) {
        value = withContext(Dispatchers.IO) { SourceWidgets.choices(context, widget) }
    }
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 8.dp)) {
        IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.settings_back)) }
        Column(Modifier.padding(start = 4.dp)) {
            Text(widget.name, style = MaterialTheme.typography.titleLarge)
            Text(stringResource(R.string.source_widget_choose_summary, widget.choose.orEmpty()), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
    val list = choices
    when {
        list == null -> Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        list.isEmpty() -> Text(stringResource(R.string.source_widget_choices_none), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(12.dp))
        else -> list.forEach { choice ->
            SettingsPreference(icon = null, title = choice.name, onClick = { onChoice(choice) }, trailing = null)
        }
    }
}
