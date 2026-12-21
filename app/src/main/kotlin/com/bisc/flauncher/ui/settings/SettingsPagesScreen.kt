package com.bisc.flauncher.ui.settings

import com.bisc.flauncher.data.model.GestureAction
import androidx.compose.material.icons.filled.AllInclusive
import androidx.compose.material.icons.filled.Swipe
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Home
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.automirrored.filled.Label
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Gesture
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.zIndex
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.bisc.flauncher.R
import com.bisc.flauncher.data.model.GestureActionType
import com.bisc.flauncher.data.model.HomeGesture
import com.bisc.flauncher.data.model.LauncherPage
import com.bisc.flauncher.data.model.LauncherPageKind
import com.bisc.flauncher.ui.home.HomeViewModel
import com.bisc.flauncher.ui.home.dock.PageIconGlyph
import com.bisc.flauncher.ui.home.dock.PageIconGlyphImage
import com.bisc.flauncher.ui.home.dock.defaultColor
import com.bisc.flauncher.ui.pageLabel
import kotlinx.coroutines.launch

/** Where tapping a page on the cross leads: its own settings. */
internal fun openPageSettings(navController: NavController, page: LauncherPage) {
    navController.navigate(when {
        page.kind == LauncherPageKind.ROWS && page.isHome -> "settings/pages/${page.id}/home"
        page.kind == LauncherPageKind.ROWS -> "settings/pages/${page.id}"
        page.kind == LauncherPageKind.APP_LIST -> "settings/app_overview"
        page.kind == LauncherPageKind.SEARCH -> "settings/search/look"
        page.kind == LauncherPageKind.APP_GRID -> "settings/app_grid"
        else -> "settings/categories"
    })
}

/**
 * Pages and gestures in one place: the cross of pages around the start screen with endless paging
 * right under it, the swipes of all Widgets pages, and the other gestures. [start] opens a part:
 * "swipe", "gestures" or "g_NAME".
 */
@Composable
fun SettingsPagesScreen(
    navController: NavController,
    onBack: () -> Unit,
    start: String? = null,
    onOpenPage: (LauncherPage) -> Unit = { openPageSettings(navController, it) },
    viewModel: HomeViewModel = hiltViewModel(),
    settings: SettingsViewModel = hiltViewModel()
) {
    val endlessX by viewModel.carouselEndless.collectAsState()
    val endlessY by viewModel.carouselEndlessVertical.collectAsState()

    SettingsSubScreen(title = stringResource(R.string.settings_section_pages), navController = navController, onBack = onBack) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SettingsGroupLabel(stringResource(R.string.pages_map), info = stringResource(R.string.pages_map_info))
            PageMapEditor(viewModel, onOpenPage, endlessX, endlessY)
            // Between the pages: what comes after the last one.
            SettingsPreferenceGroup {
                SettingsPreference(
                    icon = Icons.Filled.AllInclusive,
                    title = stringResource(R.string.pages_endless),
                    summary = stringResource(when {
                        endlessX && endlessY -> R.string.pages_endless_both
                        endlessX -> R.string.pages_endless_h
                        endlessY -> R.string.pages_endless_v
                        else -> R.string.pages_endless_off
                    }),
                    info = stringResource(R.string.pages_endless_info),
                    onClick = null,
                    trailing = {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            androidx.compose.material3.FilledTonalIconToggleButton(checked = endlessX, onCheckedChange = viewModel::setCarouselEndless) {
                                Icon(Icons.Filled.SwapHoriz, contentDescription = stringResource(R.string.pages_endless_horizontal))
                            }
                            androidx.compose.material3.FilledTonalIconToggleButton(checked = endlessY, onCheckedChange = viewModel::setCarouselEndlessVertical) {
                                Icon(Icons.Filled.SwapVert, contentDescription = stringResource(R.string.pages_endless_vertical))
                            }
                        }
                    }
                )
            }
        }
        val swipes = swipeSummary(viewModel, settings)
        TreeFrame(stringResource(R.string.swipe_title), SwipeIcon, { swipes }, null, stringResource(R.string.swipe_info), start == "swipe", keepComposed = false) {
            SwipeEditor(null, viewModel, settings)
        }
        MoreGesturesSection(start, settings)
    }
}

/** Every gesture that is not a swipe, one row each with what it does; a tap opens the targets. */
@Composable
private fun MoreGesturesSection(start: String?, settings: SettingsViewModel) {
    val actions by settings.gestureActions.collectAsState()
    val apps by settings.labeledApps.collectAsState()
    val pages by settings.allPages.collectAsState()
    var open by remember { mutableStateOf(start?.removePrefix("g_")?.let { n -> HomeGesture.entries.find { it.name == n } }) }
    val gestures = HomeGesture.entries.filter { it != HomeGesture.SWIPE_UP && it != HomeGesture.SWIPE_DOWN }
    val inUse = gestures.count { (actions[it]?.type ?: GestureActionType.NONE) != GestureActionType.NONE }
    val summary = stringResource(R.string.pages_gestures_in_use, inUse, gestures.size)
    TreeFrame(stringResource(R.string.gestures_more), Icons.Filled.Gesture, { summary }, null, stringResource(R.string.gestures_more_info), start?.startsWith("g") == true, keepComposed = false) {
        SettingsPreferenceGroup {
            gestures.forEach { g ->
                SettingsPreference(
                    icon = gestureIcon(g),
                    title = gestureLabel(g),
                    summary = gestureActionSummary(actions[g] ?: GestureAction.NONE, pages, apps),
                    onClick = { open = g },
                    trailing = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null) }
                )
            }
        }
    }
    open?.let { g ->
        GestureTargetSheet(gestureLabel(g), actions[g] ?: GestureAction.NONE, onPick = { settings.setGestureAction(g, it); open = null }, onDismiss = { open = null })
    }
}

@Composable
private fun RenamePageDialog(page: LauncherPage, onSave: (String) -> Unit, onDismiss: () -> Unit) {
    var name by remember(page.id) { mutableStateOf(page.name.orEmpty()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_pages_rename)) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                singleLine = true,
                label = { Text(stringResource(R.string.settings_pages_rename_hint)) }
            )
        },
        confirmButton = {
            TextButton(onClick = { onSave(name) }) { Text(stringResource(R.string.settings_rows_save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.widget_notes_cancel)) }
        }
    )
}

/** A carousel page's own Icon and Name rows, for the top of its Appearance screen's card. */
@Composable
internal fun PageIdentityRows(page: LauncherPage, pages: List<LauncherPage>, onOpenIcon: () -> Unit, onRename: (String) -> Unit) {
    var renaming by remember { mutableStateOf(false) }
    val glyph = page.iconGlyph?.let { runCatching { PageIconGlyph.valueOf(it) }.getOrNull() } ?: PageIconGlyph.forPageKind(page.kind)
    val bg = page.iconBackgroundColor?.let { Color(it) } ?: com.bisc.flauncher.ui.home.dock.pageDefaultColor(page, glyph)
    val tint = page.iconColor?.let { Color(it) } ?: Color.White
    run {
        SettingsPreference(
            icon = null,
            title = stringResource(R.string.settings_page_icon_title),
            onClick = onOpenIcon,
            trailing = {
                Box(
                    modifier = Modifier.size(32.dp).clip(RoundedCornerShape(10.dp)).background(bg),
                    contentAlignment = Alignment.Center
                ) {
                    PageIconGlyphImage(glyph = glyph, tint = tint, modifier = Modifier.size(18.dp))
                }
            }
        )
        SettingsPreference(
            icon = null,
            title = stringResource(R.string.settings_pages_rename),
            summary = pageLabel(page, pages),
            onClick = { renaming = true },
            trailing = null
        )
    }
    if (renaming) {
        RenamePageDialog(page = page, onSave = { onRename(it); renaming = false }, onDismiss = { renaming = false })
    }
}

/** Icon and name of a utility page (App list, Text search), as its own card at the top of its
 *  Appearance → Page screen - the same rows a carousel page has in its Appearance screen. */
@Composable
internal fun UtilityPageIdentityGroup(kind: LauncherPageKind, navController: NavController, viewModel: HomeViewModel = hiltViewModel()) {
    val allPages by viewModel.allPages.collectAsState()
    val page = allPages.find { it.kind == kind } ?: return
    SettingsPreferenceGroup {
        PageIdentityRows(
            page = page,
            pages = allPages,
            onOpenIcon = { navController.navigate("settings/pages/${page.id}/icon") },
            onRename = { name -> viewModel.renamePage(page.id, name) }
        )
        // Pages that scroll in themselves: at the end, on at once or only with a fresh swipe.
        if (kind == LauncherPageKind.APP_LIST || kind == LauncherPageKind.APP_GRID || kind == LauncherPageKind.CATEGORIES) {
            DraftSwitchRow(stringResource(R.string.page_edge_immediate), page.edgeImmediate, { viewModel.setPageEdgeImmediate(page.id, it) }, info = stringResource(R.string.page_edge_immediate_info))
        }
    }
}
