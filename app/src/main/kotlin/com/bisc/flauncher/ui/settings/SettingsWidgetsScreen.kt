package com.bisc.flauncher.ui.settings

import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.Notes
import androidx.compose.material.icons.automirrored.filled.Label
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.SpaceBar
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.bisc.flauncher.R
import com.bisc.flauncher.ui.home.HomeViewModel

/** Every widget that comes with Freiraum, what it does and what it needs. Freiraum never goes
 *  online, so the weather comes from a weather app, and music needs notification access. */
@Composable
fun SettingsWidgetsScreen(navController: NavController, onBack: () -> Unit, viewModel: HomeViewModel = hiltViewModel()) {
    val context = LocalContext.current
    val weather by viewModel.weather.collectAsState()
    // Read again when coming back from the system's notification access page.
    var tick by remember { mutableIntStateOf(0) }
    androidx.lifecycle.compose.LifecycleResumeEffect(Unit) {
        tick++
        onPauseOrDispose { }
    }
    val music = tick.let { androidx.core.app.NotificationManagerCompat.getEnabledListenerPackages(context).contains(context.packageName) }

    SettingsSubScreen(title = stringResource(R.string.extensions_widgets_title), navController = navController, onBack = onBack) {
        Text(
            stringResource(R.string.widgets_intro),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
        SettingsPreferenceGroup(title = stringResource(R.string.widgets_need_nothing), icon = Icons.Filled.CheckCircle) {
            SettingsPreference(icon = Icons.Filled.Schedule, title = stringResource(R.string.picker_widget_clock), summary = stringResource(R.string.welcome_widgets_clock), onClick = null, trailing = null)
            SettingsPreference(icon = Icons.AutoMirrored.Filled.Notes, title = stringResource(R.string.picker_widget_notes), summary = stringResource(R.string.welcome_widgets_notes), onClick = null, trailing = null)
            SettingsPreference(icon = Icons.AutoMirrored.Filled.Label, title = stringResource(R.string.settings_pages_categories), summary = stringResource(R.string.widgets_categories), onClick = null, trailing = null)
            SettingsPreference(icon = Icons.Filled.SpaceBar, title = stringResource(R.string.picker_widget_spacer), summary = stringResource(R.string.widgets_spacer), onClick = null, trailing = null)
        }
        SettingsPreferenceGroup(title = stringResource(R.string.picker_widget_music), icon = Icons.Filled.MusicNote, info = stringResource(R.string.widgets_music_info)) {
            SettingsPreference(
                icon = Icons.Filled.MusicNote,
                title = stringResource(R.string.widgets_music_access),
                summary = stringResource(if (music) R.string.settings_permissions_granted else R.string.widgets_music_tap),
                onClick = { com.bisc.flauncher.util.openNotificationAccessSettings(context) },
                trailing = { SelectedMark(music) }
            )
        }
        SettingsPreferenceGroup(title = stringResource(R.string.picker_widget_weather), icon = Icons.Filled.WbSunny, info = stringResource(R.string.extensions_weather_info)) {
            val snapshot = weather
            SettingsPreference(
                icon = Icons.Filled.Cloud,
                title = stringResource(R.string.widgets_weather_source),
                summary = if (snapshot == null) stringResource(R.string.extensions_weather_no_source)
                else stringResource(
                    R.string.extensions_weather_receiving,
                    android.text.format.DateUtils.getRelativeTimeSpanString(snapshot.updatedAtMillis).toString()
                ),
                onClick = null,
                trailing = { SelectedMark(snapshot != null) }
            )
            SettingsPreference(
                icon = null,
                title = stringResource(R.string.extensions_weather_find),
                summary = stringResource(R.string.extensions_weather_find_summary),
                onClick = { openExtensionsPage(context, "#widgets") },
                trailing = { Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null) }
            )
        }
    }
}
