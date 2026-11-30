package com.bisc.flauncher.ui.settings

import androidx.compose.foundation.background
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.ui.unit.sp
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.bisc.flauncher.R
import com.bisc.flauncher.data.model.LauncherPage
import com.bisc.flauncher.data.model.LauncherPageKind
import com.bisc.flauncher.ui.MotionLevel
import com.bisc.flauncher.ui.MotionPrefs
import com.bisc.flauncher.ui.pageLabel
import com.bisc.flauncher.ui.systemAnimationsOff
import com.bisc.flauncher.ui.theme.noRippleClickable

/** Carousel pages in their order (Home among them), then the utility pages. */
internal fun statusBarPages(allPages: List<LauncherPage>): List<LauncherPage> =
    allPages.filter { it.kind == LauncherPageKind.ROWS }.sortedBy { it.orderIndex } +
        allPages.filter { it.kind == LauncherPageKind.APP_LIST } +
        allPages.filter { it.kind == LauncherPageKind.SEARCH } +
        allPages.filter { it.kind == LauncherPageKind.APP_GRID } +
        allPages.filter { it.kind == LauncherPageKind.CATEGORIES }

/** "Hidden on 5 of 8" - pages plus folders, for the one-line entry under System. */
@Composable
internal fun statusBarSummary(viewModel: SettingsViewModel): String {
    val allPages by viewModel.allPages.collectAsState()
    val searchHidden by viewModel.searchHideStatusBar.collectAsState()
    val folderHidden by viewModel.folderHideStatusBar.collectAsState()
    val pages = statusBarPages(allPages)
    var hidden = if (folderHidden) 1 else 0
    pages.forEach { page ->
        val pageHidden = if (page.kind == LauncherPageKind.SEARCH) searchHidden
            else remember(page.id) { viewModel.pageHideStatusBar(page.id) }.collectAsState(initial = false).value
        if (pageHidden) hidden++
    }
    return stringResource(R.string.settings_statusbar_summary, hidden, pages.size + 1)
}

/** "On, 6 of 7" / "Off" for the one-line entry under System. */
@Composable
internal fun motionSummary(viewModel: SettingsViewModel): String {
    val level by viewModel.motionLevel.collectAsState()
    val prefs by viewModel.motionPrefs.collectAsState()
    val context = LocalContext.current
    if (systemAnimationsOff(context)) return stringResource(R.string.settings_motion_summary_system_off)
    if (level == MotionLevel.OFF) return stringResource(R.string.settings_motion_summary_off)
    val each = listOf(prefs.appZoom, prefs.overlayZoom, prefs.folderZoom, prefs.pageDepth, prefs.backGesture, prefs.settingsSlide, prefs.gestureRipples, prefs.logoShape)
    return stringResource(R.string.settings_motion_summary_on, each.count { it }, each.size)
}

/** Status bar: one switch for every place at once, then each page and folders on its own. */
@Composable
fun SettingsStatusBarScreen(navController: NavController, onBack: () -> Unit, viewModel: SettingsViewModel = hiltViewModel()) {
    val everywhere by viewModel.statusBarHiddenEverywhere.collectAsState()
    val allPages by viewModel.allPages.collectAsState()
    val searchHidden by viewModel.searchHideStatusBar.collectAsState()
    val folderHidden by viewModel.folderHideStatusBar.collectAsState()
    var confirmingHide by remember { mutableStateOf(false) }
    // Hiding everywhere asks first; showing it again just does it.
    val setEverywhere = { hide: Boolean -> if (hide) confirmingHide = true else viewModel.setStatusBarHiddenEverywhere(false) }

    SettingsSubScreen(title = stringResource(R.string.settings_statusbar_label), navController = navController, onBack = onBack) {
        // Like the animations: the switch for all, then one per place. On means hidden.
        val places = statusBarPages(allPages).map { page ->
            val hidden = if (page.kind == LauncherPageKind.SEARCH) searchHidden
                else remember(page.id) { viewModel.pageHideStatusBar(page.id) }.collectAsState(initial = false).value
            Triple(pageLabel(page, allPages), hidden) { hide: Boolean ->
                if (page.kind == LauncherPageKind.SEARCH) viewModel.setSearchHideStatusBar(hide) else viewModel.setPageHideStatusBar(page.id, hide)
            }
        } + Triple(stringResource(R.string.settings_section_folder), folderHidden, viewModel::setFolderHideStatusBar)
        SettingsPreferenceGroup(info = stringResource(R.string.settings_statusbar_hide_all_summary)) {
            SettingsPreference(
                icon = null,
                title = stringResource(R.string.settings_statusbar_hide_all),
                onClick = { setEverywhere(!everywhere) },
                trailing = { Switch(checked = everywhere, onCheckedChange = setEverywhere) }
            )
            places.forEach { (label, hidden, set) -> SlimSwitchRow(label, hidden, true) { set(it) } }
        }
    }

    if (confirmingHide) {
        AlertDialog(
            onDismissRequest = { confirmingHide = false },
            title = { Text(stringResource(R.string.settings_statusbar_hide_all)) },
            text = { Text(stringResource(R.string.settings_statusbar_confirm_hide_message)) },
            confirmButton = {
                TextButton(onClick = { viewModel.setStatusBarHiddenEverywhere(true); confirmingHide = false }) {
                    Text(stringResource(R.string.widget_notes_save))
                }
            },
            dismissButton = { TextButton(onClick = { confirmingHide = false }) { Text(stringResource(R.string.widget_notes_cancel)) } }
        )
    }
}

/** A slimmer switch row under a main switch, so it reads as that one's detail; greyed out while
 *  [enabled] is false. */
@Composable
internal fun SlimSwitchRow(label: String, checked: Boolean, enabled: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .noRippleClickable(enabled = enabled) { onChange(!checked) }
            .padding(start = 16.dp, end = 8.dp)
            .alpha(if (enabled) 1f else 0.45f),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked = checked, enabled = enabled, onCheckedChange = onChange, modifier = Modifier.scale(0.75f))
    }
}

