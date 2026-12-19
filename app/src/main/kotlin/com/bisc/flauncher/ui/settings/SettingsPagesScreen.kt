package com.bisc.flauncher.ui.settings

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

/**
 * The pages as they lie around Home: the map to arrange them on and the shelf for the ones without a
 * place, then how swiping wraps around, and the ways in that are not swiping.
 */
@Composable
fun SettingsPagesScreen(
    navController: NavController,
    onBack: () -> Unit,
    onOpenPage: (LauncherPage) -> Unit,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val carouselEndless by viewModel.carouselEndless.collectAsState()
    val carouselEndlessVertical by viewModel.carouselEndlessVertical.collectAsState()

    SettingsSubScreen(title = stringResource(R.string.settings_section_pages), navController = navController, onBack = onBack) {
        Column(Modifier.fillMaxWidth()) {
            SettingsGroupLabel(stringResource(R.string.pages_map), info = stringResource(R.string.pages_map_info))
            PageMapEditor(viewModel, onOpenPage)
        }
        SettingsPreferenceGroup(title = stringResource(R.string.pages_swiping), icon = Icons.Filled.Swipe) {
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
            SettingsPreference(
                icon = Icons.Filled.Gesture,
                title = stringResource(R.string.zones_title),
                info = stringResource(R.string.zones_info),
                onClick = { navController.navigate("settings/swipe_zones") },
                trailing = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null) }
            )
        }
        val inUse = rememberGesturesInUse(viewModel)
        SettingsPreferenceGroup {
            SettingsPreference(
                icon = Icons.Filled.Gesture,
                title = stringResource(R.string.pages_all_gestures),
                summary = stringResource(R.string.pages_gestures_in_use, inUse, HomeGesture.entries.size),
                onClick = { navController.navigate("settings/gestures") },
                trailing = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null) }
            )
            CategoriesSetUpRow(navController)
        }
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

/** With no categories yet: make them from Android's kinds in one go. Else: the way to manage them. */
@Composable
private fun CategoriesSetUpRow(navController: NavController, settings: SettingsViewModel = androidx.hilt.navigation.compose.hiltViewModel()) {
    val categories by settings.categories.collectAsState()
    val suggestions by settings.androidCategorySuggestions.collectAsState()
    if (categories.isEmpty() && suggestions.isNotEmpty()) {
        SettingsPreference(
            icon = Icons.Filled.AutoAwesome,
            title = stringResource(R.string.settings_categories_auto_setup),
            summary = stringResource(R.string.settings_categories_auto_setup_summary, suggestions.size),
            onClick = settings::setUpCategoriesAutomatically,
            trailing = null
        )
    } else {
        SettingsPreference(
            icon = Icons.AutoMirrored.Filled.Label,
            title = stringResource(R.string.settings_categories_manage),
            summary = stringResource(R.string.settings_pages_categories_count, categories.size),
            onClick = { navController.navigate("settings/elements/categories") },
            trailing = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null) }
        )
    }
}
