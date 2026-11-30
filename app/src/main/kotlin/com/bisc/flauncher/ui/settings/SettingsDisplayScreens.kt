package com.bisc.flauncher.ui.settings

import androidx.compose.foundation.background
import com.bisc.flauncher.ui.marqueeWhenCut
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Icon
import androidx.compose.material3.FilledTonalButton
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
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

/** One screen on the status bar page: its name, whether the bar is hidden there, how to change it. */
private class StatusPlace(val label: String, val hidden: Boolean, val home: Boolean, val set: (Boolean) -> Unit)

/** Status bar: a small phone per screen, with or without the bar; a tap switches it. On top the
 *  way to show or hide it everywhere at once. Grouped like the pages overview. */
@Composable
fun SettingsStatusBarScreen(navController: NavController, onBack: () -> Unit, viewModel: SettingsViewModel = hiltViewModel()) {
    val allPages by viewModel.allPages.collectAsState()
    val searchHidden by viewModel.searchHideStatusBar.collectAsState()
    val folderHidden by viewModel.folderHideStatusBar.collectAsState()
    var confirmingHide by remember { mutableStateOf(false) }

    @Composable
    fun placeOf(page: LauncherPage): StatusPlace {
        val hidden = if (page.kind == LauncherPageKind.SEARCH) searchHidden
            else remember(page.id) { viewModel.pageHideStatusBar(page.id) }.collectAsState(initial = false).value
        return StatusPlace(pageLabel(page, allPages), hidden, page.isHome) { hide ->
            if (page.kind == LauncherPageKind.SEARCH) viewModel.setSearchHideStatusBar(hide) else viewModel.setPageHideStatusBar(page.id, hide)
        }
    }
    val pages = statusBarPages(allPages)
    val carousel = pages.filter { it.kind == LauncherPageKind.ROWS }.map { placeOf(it) }
    val functions = pages.filter { it.kind != LauncherPageKind.ROWS }.map { placeOf(it) }
    val folders = StatusPlace(stringResource(R.string.settings_section_folder), folderHidden, false, viewModel::setFolderHideStatusBar)

    SettingsSubScreen(title = stringResource(R.string.settings_statusbar_label), navController = navController, onBack = onBack) {
        // Both ways at once; hiding everywhere asks first, showing just does it.
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            FilledTonalButton(onClick = { viewModel.setStatusBarHiddenEverywhere(false) }, modifier = Modifier.weight(1f)) {
                Icon(Icons.Filled.Visibility, contentDescription = null, modifier = Modifier.size(18.dp))
                Text(stringResource(R.string.statusbar_show_all), maxLines = 1, modifier = Modifier.padding(start = 8.dp))
            }
            FilledTonalButton(onClick = { confirmingHide = true }, modifier = Modifier.weight(1f)) {
                Icon(Icons.Filled.VisibilityOff, contentDescription = null, modifier = Modifier.size(18.dp))
                Text(stringResource(R.string.statusbar_hide_all), maxLines = 1, modifier = Modifier.padding(start = 8.dp))
            }
        }
        StatusBarGroup(stringResource(R.string.settings_pages_carousel_label), carousel)
        StatusBarGroup(stringResource(R.string.settings_pages_other_label), functions)
        StatusBarGroup(stringResource(R.string.settings_section_folder), listOf(folders))
        Text(
            stringResource(R.string.statusbar_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
    }

    if (confirmingHide) {
        AlertDialog(
            onDismissRequest = { confirmingHide = false },
            title = { Text(stringResource(R.string.statusbar_hide_all)) },
            text = { Text(stringResource(R.string.settings_statusbar_confirm_hide_message)) },
            confirmButton = {
                TextButton(onClick = { viewModel.setStatusBarHiddenEverywhere(true); confirmingHide = false }) {
                    Text(stringResource(R.string.statusbar_hide_all))
                }
            },
            dismissButton = { TextButton(onClick = { confirmingHide = false }) { Text(stringResource(R.string.widget_notes_cancel)) } }
        )
    }
}

/** A group of screens as small phones, three to a row, under its title. */
@Composable
private fun StatusBarGroup(title: String, places: List<StatusPlace>) {
    if (places.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SettingsGroupLabel(title)
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val gap = 12.dp
            val width = (maxWidth - gap * 2) / 3
            Column(verticalArrangement = Arrangement.spacedBy(gap)) {
                places.chunked(3).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(gap)) { row.forEach { StatusBarPhone(it, width) } }
                }
            }
        }
    }
}

/** A small phone: on top the bar with the time and the battery, or a free edge without it. A tap
 *  shows or hides it; below the name and what it is now. */
@Composable
private fun StatusBarPhone(place: StatusPlace, width: androidx.compose.ui.unit.Dp) {
    val frame = RoundedCornerShape(16.dp)
    val ink = MaterialTheme.colorScheme.onSurface
    val shown = !place.hidden
    Column(
        modifier = Modifier.width(width).clip(RoundedCornerShape(18.dp)).clickable { place.set(!place.hidden) },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.56f)
                .clip(frame)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .border(if (shown) 2.dp else 1.dp, if (shown) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant, frame)
        ) {
            if (shown) {
                // The bar: the time on the left, signal and battery on the right.
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("12:30", fontSize = 9.sp, color = ink, modifier = Modifier.weight(1f))
                    Box(Modifier.size(width = 8.dp, height = 6.dp).clip(RoundedCornerShape(1.dp)).background(ink))
                    Box(Modifier.padding(start = 3.dp).size(width = 12.dp, height = 6.dp).clip(RoundedCornerShape(2.dp)).background(ink))
                }
            }
            // The page below, as a few plain rows.
            Column(
                modifier = Modifier.fillMaxWidth().padding(top = 30.dp, start = 10.dp, end = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                repeat(4) { i -> Box(Modifier.fillMaxWidth(if (i % 2 == 0) 1f else 0.7f).height(10.dp).clip(RoundedCornerShape(4.dp)).background(ink.copy(alpha = 0.12f))) }
            }
            if (place.home) {
                Box(Modifier.align(Alignment.BottomEnd).padding(6.dp).size(22.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary), contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.Home, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(14.dp))
                }
            }
        }
        Text(
            place.label,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            softWrap = false,
            overflow = androidx.compose.ui.text.style.TextOverflow.Clip,
            modifier = Modifier.padding(top = 6.dp).marqueeWhenCut()
        )
        Text(
            stringResource(if (shown) R.string.statusbar_shown else R.string.statusbar_hidden),
            style = MaterialTheme.typography.bodySmall,
            color = if (shown) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            modifier = Modifier.padding(bottom = 4.dp)
        )
    }
}

