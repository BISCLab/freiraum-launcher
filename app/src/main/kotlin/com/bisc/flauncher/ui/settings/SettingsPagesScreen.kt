package com.bisc.flauncher.ui.settings

import com.bisc.flauncher.data.model.GestureAction
import androidx.compose.material.icons.filled.AllInclusive
import androidx.compose.material.icons.filled.Swipe
import com.bisc.flauncher.ui.marqueeWhenCut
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
import androidx.compose.material3.Switch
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
 * Pages and gestures in one place: the cross of pages around the start screen, where each swipe
 * leads (with areas), and the other gestures. [start] opens a part: "swipe", "gestures" or "g_NAME".
 */
@Composable
fun SettingsPagesScreen(
    navController: NavController,
    onBack: () -> Unit,
    start: String? = null,
    onOpenPage: (LauncherPage) -> Unit = { openPageSettings(navController, it) },
    viewModel: HomeViewModel = hiltViewModel()
) {
    val carouselEndless by viewModel.carouselEndless.collectAsState()
    val carouselEndlessVertical by viewModel.carouselEndlessVertical.collectAsState()

    SettingsSubScreen(title = stringResource(R.string.settings_section_pages), navController = navController, onBack = onBack) {
        Column(Modifier.fillMaxWidth()) {
            SettingsGroupLabel(stringResource(R.string.pages_map), info = stringResource(R.string.pages_map_info))
            PageMapEditor(viewModel, onOpenPage)
        }
        SettingsPreferenceGroup(title = stringResource(R.string.pages_endless), icon = Icons.Filled.AllInclusive) {
            SettingsPreference(
                icon = Icons.Filled.SwapHoriz,
                title = stringResource(R.string.pages_endless_horizontal),
                info = stringResource(R.string.pages_endless_horizontal_info),
                onClick = { viewModel.setCarouselEndless(!carouselEndless) },
                checked = carouselEndless,
                trailing = { Switch(checked = carouselEndless, onCheckedChange = viewModel::setCarouselEndless) }
            )
            SettingsPreference(
                icon = Icons.Filled.SwapVert,
                title = stringResource(R.string.pages_endless_vertical),
                info = stringResource(R.string.pages_endless_vertical_info),
                onClick = { viewModel.setCarouselEndlessVertical(!carouselEndlessVertical) },
                checked = carouselEndlessVertical,
                trailing = { Switch(checked = carouselEndlessVertical, onCheckedChange = viewModel::setCarouselEndlessVertical) }
            )
        }
        SwipeSection(startOpen = start == "swipe")
        MoreGesturesSection(start)
    }
}

/** Every gesture that is not a swipe, each a heading with what it does. */
@Composable
private fun MoreGesturesSection(start: String?, settings: SettingsViewModel = hiltViewModel()) {
    val actions by settings.gestureActions.collectAsState()
    val apps by settings.labeledApps.collectAsState()
    val pages by settings.allPages.collectAsState()
    var picking by remember { mutableStateOf<Pair<HomeGesture, GestureActionType>?>(null) }
    val gestures = HomeGesture.entries.filter { it != HomeGesture.SWIPE_UP && it != HomeGesture.SWIPE_DOWN }
    val inUse = gestures.count { (actions[it]?.type ?: GestureActionType.NONE) != GestureActionType.NONE }
    val summary = stringResource(R.string.pages_gestures_in_use, inUse, gestures.size)
    TreeFrame(stringResource(R.string.gestures_more), Icons.Filled.Gesture, { summary }, null, null, start?.startsWith("g") == true, keepComposed = false) {
        gestures.forEach { g ->
            val action = actions[g] ?: GestureAction.NONE
            val what = gestureActionSummary(action, pages, apps)
            TreeFrame(gestureLabel(g), gestureIcon(g), { what }, null, null, start == "g_${g.name}", keepComposed = false) {
                SettingsPreferenceGroup(fold = false) {
                    GestureActionType.entries.forEach { type ->
                        RadioPreference(gestureActionTypeLabel(type), type, action.type, onSelect = {
                            if (it in PICKED_TYPES) picking = g to it else settings.setGestureAction(g, GestureAction(it))
                        })
                    }
                    if (action.type in PICKED_TYPES) SettingsPreference(
                        icon = null,
                        title = what,
                        summary = stringResource(R.string.gestures_change_target),
                        onClick = { picking = g to action.type },
                        trailing = null
                    )
                }
            }
        }
    }
    picking?.let { (g, type) ->
        ActionTargetPicker(type, onPicked = { settings.setGestureAction(g, it); picking = null }, onDismiss = { picking = null })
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
            SettingsPreference(
                icon = null,
                title = stringResource(R.string.page_edge_immediate),
                info = stringResource(R.string.page_edge_immediate_info),
                onClick = { viewModel.setPageEdgeImmediate(page.id, !page.edgeImmediate) },
                checked = page.edgeImmediate,
                trailing = { Switch(checked = page.edgeImmediate, onCheckedChange = { viewModel.setPageEdgeImmediate(page.id, it) }) }
            )
        }
    }
}
