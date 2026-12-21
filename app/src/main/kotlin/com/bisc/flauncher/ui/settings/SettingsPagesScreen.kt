package com.bisc.flauncher.ui.settings

import com.bisc.flauncher.data.model.GestureAction
import androidx.compose.material.icons.filled.AllInclusive
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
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
import com.bisc.flauncher.ui.pageLabel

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
 * The cross of pages around the start screen with endless paging right under it. Each page's
 * gestures are in its own settings: a tap on it in the cross.
 */
@Composable
fun SettingsPagesScreen(
    navController: NavController,
    onBack: () -> Unit,
    onOpenPage: (LauncherPage) -> Unit = { openPageSettings(navController, it) },
    viewModel: HomeViewModel = hiltViewModel()
) {
    val endlessX by viewModel.carouselEndless.collectAsState()
    val endlessY by viewModel.carouselEndlessVertical.collectAsState()
    val map by viewModel.pageMap.collectAsState()
    // Up and down joins nothing while the column holds only one page.
    val columnJoins = map.home?.let { map.spotOf(it.id) }?.let { map.lineThrough(it, false).size >= 2 } == true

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
                        endlessY && !columnJoins -> if (endlessX) R.string.pages_endless_h_v_waiting else R.string.pages_endless_v_waiting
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
    }
}

/** The gestures that are not swipes. */
private val MORE_GESTURES = HomeGesture.entries.filter { it != HomeGesture.SWIPE_UP && it != HomeGesture.SWIPE_DOWN }

/** "2 of 5 in use" for the gestures on page [pageId]. */
@Composable
internal fun pageGesturesSummary(pageId: Long, home: HomeViewModel): String {
    val own by home.pageGestures.collectAsState()
    val all by home.gestureActions.collectAsState()
    val inUse = MORE_GESTURES.count { g -> ((own[pageId]?.get(g) ?: all[g])?.type ?: GestureActionType.NONE) != GestureActionType.NONE }
    return stringResource(R.string.pages_gestures_in_use, inUse, MORE_GESTURES.size)
}

/** Every gesture of page [pageId] that is not a swipe, one row each with what it does there; a tap
 *  opens the targets. */
@Composable
internal fun PageGestureRows(pageId: Long, home: HomeViewModel, settings: SettingsViewModel) {
    val own by home.pageGestures.collectAsState()
    val all by home.gestureActions.collectAsState()
    val apps by settings.labeledApps.collectAsState()
    val pages by settings.allPages.collectAsState()
    var open by remember { mutableStateOf<HomeGesture?>(null) }
    fun on(g: HomeGesture) = own[pageId]?.get(g) ?: all[g] ?: GestureAction.NONE
    SettingsPreferenceGroup {
        MORE_GESTURES.forEach { g ->
            SettingsPreference(
                icon = gestureIcon(g),
                title = gestureLabel(g),
                summary = gestureActionSummary(on(g), pages, apps),
                onClick = { open = g },
                trailing = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null) }
            )
        }
    }
    open?.let { g ->
        GestureTargetSheet(gestureLabel(g), on(g), onPick = { home.setPageGesture(pageId, g, it); open = null }, onDismiss = { open = null })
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

/** Icon and name of a utility page (App list, search function), as its own card at the top of its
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
