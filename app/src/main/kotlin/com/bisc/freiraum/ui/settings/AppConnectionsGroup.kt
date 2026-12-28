package com.bisc.freiraum.ui.settings

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Hub
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.bisc.freiraum.R
import com.bisc.freiraum.data.widgets.AppConnections

/** Which other apps may reach Freiraum: one switch for all, then one for each installed app that can
 *  connect. Changes apply at once. */
@Composable
internal fun AppConnectionsGroup() {
    val context = LocalContext.current
    val state by AppConnections.state(context).collectAsState()
    val apps = remember { AppConnections.connectableApps(context) }
    val pm = context.packageManager
    SettingsPreferenceGroup(
        title = stringResource(R.string.connections_title),
        icon = Icons.Filled.Hub,
        info = stringResource(R.string.connections_info)
    ) {
        DraftSwitchRow(
            stringResource(R.string.connections_switch), state.on,
            { AppConnections.setOn(context, it) },
            summary = stringResource(
                when {
                    !state.on -> R.string.connections_switch_off
                    apps.isEmpty() -> R.string.connections_switch_none
                    else -> R.string.connections_switch_on
                }
            )
        )
        if (apps.isNotEmpty()) SubRows(state.on) {
            apps.forEach { app ->
                item {
                    val label = remember(app.packageName) {
                        runCatching { pm.getApplicationLabel(pm.getApplicationInfo(app.packageName, 0)).toString() }.getOrDefault(app.packageName)
                    }
                    DraftSwitchRow(
                        label, app.packageName in state.apps,
                        { AppConnections.setApp(context, app.packageName, it) },
                        summary = stringResource(
                            when {
                                app.weather && app.widgets -> R.string.connections_does_both
                                app.weather -> R.string.connections_does_weather
                                else -> R.string.connections_does_widgets
                            }
                        ),
                        leading = { AppIcon(app.packageName, 24.dp) }
                    )
                }
            }
        }
    }
}
