package com.bisc.flauncher.ui.settings

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Label
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.ViewDay
import androidx.compose.material.icons.filled.Widgets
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.bisc.flauncher.R
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.TravelExplore
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Tune
import com.bisc.flauncher.data.model.FolderItem
import com.bisc.flauncher.data.model.GridItemType
import com.bisc.flauncher.data.model.PageRow
import com.bisc.flauncher.data.model.PageRowType
import com.bisc.flauncher.data.model.WidgetKind
import com.bisc.flauncher.data.model.holdsWidgets
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import com.bisc.flauncher.ui.home.HomeViewModel

/** One place a widget lies, and the way to it; [preview] = the way leads to a page's stack, which
 *  then opens on its preview with the widget marked. */
private class WidgetPlace(val label: String, val route: String, val preview: Boolean = false)

/** One kind of widget, [key] as in its route: which rows of pages and which items of folders are of it. */
private class WidgetSort(
    val key: String,
    val icon: ImageVector,
    val title: String,
    val what: String,
    val onPage: (PageRow) -> Boolean,
    val inFolder: (FolderItem) -> Boolean
)

/** The Element-Box's key in "settings/elements/widgets/{kind}". */
internal const val ELEMENT_BOX_KEY = "element_box"
private const val APP_WIDGETS_KEY = "apps"
private const val DOCK_KEY = "dock"
private const val PANEL_KEY = "panel"

/**
 * Widgets as elements: every kind, the Element-Box first, each with where it lies (a tap goes
 * there) and what holds for all widgets of that kind. Freiraum never goes online, so the weather
 * comes from a weather app, and music needs notification access. [start] opens that kind.
 */
@Composable
fun SettingsWidgetsScreen(navController: NavController, onBack: () -> Unit, start: String? = null, viewModel: HomeViewModel = hiltViewModel()) {
    val context = LocalContext.current
    val weather by viewModel.weather.collectAsState()
    val rowsByPage by viewModel.rowsByPage.collectAsState()
    val pages by viewModel.allPages.collectAsState()
    val folders by viewModel.folders.collectAsState()
    val folderItems by viewModel.folderItemsByFolder.collectAsState()
    val boxes by viewModel.boxFolders.collectAsState()
    val musicSources by viewModel.musicSources.collectAsState()
    val apps by viewModel.labeledApps.collectAsState()
    val withoutDockPanel by viewModel.pagesWithoutDockPanel.collectAsState()
    val standIns by viewModel.pageDockStandIns.collectAsState()
    // Each page of widgets has its own Dock and Panel.
    val rowPages = pages.filter { it.kind == com.bisc.flauncher.data.model.LauncherPageKind.ROWS }
    // Read again when coming back from the system's notification access page.
    var tick by remember { mutableIntStateOf(0) }
    androidx.lifecycle.compose.LifecycleResumeEffect(Unit) {
        tick++
        onPauseOrDispose { }
    }
    val musicAccess = tick.let { androidx.core.app.NotificationManagerCompat.getEnabledListenerPackages(context).contains(context.packageName) }

    val inFolderWord = stringResource(R.string.stack_usage_in_folder)
    val panelWord = stringResource(R.string.settings_home_panel_label)
    val dockWord = stringResource(R.string.settings_home_dock_label)
    val boxWord = stringResource(R.string.settings_rows_add_element_box)
    fun builtIn(kind: String): (PageRow) -> Boolean = { it.type == PageRowType.WIDGET && it.payload == kind }
    fun builtInItem(kind: String): (FolderItem) -> Boolean = { it.type == GridItemType.WIDGET && it.payload == kind }
    val sorts = listOf(
        WidgetSort(ELEMENT_BOX_KEY, ELEMENT_BOX_ICON, boxWord, stringResource(R.string.widgets_what_box), { it.type == PageRowType.ELEMENT_BOX }, { it.type == GridItemType.ELEMENT_BOX }),
        WidgetSort(WidgetKind.CLOCK, widgetKindIcon(WidgetKind.CLOCK), widgetKindLabel(WidgetKind.CLOCK), stringResource(R.string.welcome_widgets_clock), builtIn(WidgetKind.CLOCK), builtInItem(WidgetKind.CLOCK)),
        WidgetSort(WidgetKind.NOTES, widgetKindIcon(WidgetKind.NOTES), widgetKindLabel(WidgetKind.NOTES), stringResource(R.string.welcome_widgets_notes), builtIn(WidgetKind.NOTES), builtInItem(WidgetKind.NOTES)),
        WidgetSort(WidgetKind.WEATHER, widgetKindIcon(WidgetKind.WEATHER), widgetKindLabel(WidgetKind.WEATHER), stringResource(R.string.welcome_widgets_weather), builtIn(WidgetKind.WEATHER), builtInItem(WidgetKind.WEATHER)),
        WidgetSort(WidgetKind.MUSIC, widgetKindIcon(WidgetKind.MUSIC), widgetKindLabel(WidgetKind.MUSIC), stringResource(R.string.welcome_widgets_music), builtIn(WidgetKind.MUSIC), builtInItem(WidgetKind.MUSIC)),
        WidgetSort(WidgetKind.CATEGORIES, widgetKindIcon(WidgetKind.CATEGORIES), widgetKindLabel(WidgetKind.CATEGORIES), stringResource(R.string.widgets_categories), builtIn(WidgetKind.CATEGORIES), builtInItem(WidgetKind.CATEGORIES)),
        WidgetSort(WidgetKind.SPACER, widgetKindIcon(WidgetKind.SPACER), widgetKindLabel(WidgetKind.SPACER), stringResource(R.string.widgets_spacer), builtIn(WidgetKind.SPACER), builtInItem(WidgetKind.SPACER)),
        WidgetSort(APP_WIDGETS_KEY, Icons.Filled.Widgets, stringResource(R.string.widgets_android), stringResource(R.string.widgets_what_android), { it.type == PageRowType.SYSTEM_WIDGET }, { it.type == GridItemType.SYSTEM_WIDGET })
    )

    SettingsSubScreen(title = stringResource(R.string.extensions_widgets_title), navController = navController, onBack = onBack) {
      // All kinds as one list, closer together than separate groups.
      SettingsTree {
        @Composable
        fun Kind(sort: WidgetSort) {
            // Pages in their order, then folders and the Panel. What an Element-Box holds is no place.
            val places = buildList {
                pages.forEach { page ->
                    rowsByPage[page.id].orEmpty().filter(sort.onPage).forEach { row ->
                        add(WidgetPlace(com.bisc.flauncher.ui.pageLabel(page, pages), "settings/pages/${page.id}/rows/${row.id}", preview = true))
                    }
                }
                folderItems.forEach { (folderId, items) ->
                    if (folderId in boxes) return@forEach
                    val mine = items.filter(sort.inFolder)
                    if (mine.isEmpty()) return@forEach
                    val folder = folders.find { it.id == folderId }
                    if (folder != null) {
                        mine.forEach { item -> add(WidgetPlace("$inFolderWord ${folder.name}", "settings/folder/$folderId/widget/${item.id}")) }
                        return@forEach
                    }
                    // A page's Panel or Dock keeps its widgets in a folder of its own: the place is that page's part.
                    val holder = rowsByPage.values.flatten().firstOrNull { it.holdsWidgets && it.payload == folderId.toString() } ?: return@forEach
                    val page = pages.find { it.id == holder.pageId } ?: return@forEach
                    val isDock = holder.type == PageRowType.SEARCH_BAR
                    val label = "${com.bisc.flauncher.ui.pageLabel(page, pages)} · ${if (isDock) dockWord else panelWord}"
                    val route = if (isDock) "settings/pages/${page.id}/home/layout/dock" else "settings/pages/${page.id}/home/panel"
                    mine.forEach { _ -> add(WidgetPlace(label, route, preview = true)) }
                }
            }
            val info = when (sort.key) {
                WidgetKind.MUSIC -> stringResource(R.string.widgets_music_info)
                WidgetKind.WEATHER -> stringResource(R.string.extensions_weather_info)
                else -> null
            }
            KindFrame(sort.title, sort.icon, sort.what, places, start == sort.key, navController, info = info) {
                when (sort.key) {
                    WidgetKind.MUSIC -> {
                        SettingsPreference(
                            icon = Icons.Filled.MusicNote,
                            title = stringResource(R.string.widgets_music_access),
                            summary = stringResource(if (musicAccess) R.string.settings_permissions_granted else R.string.widgets_music_tap),
                            onClick = { com.bisc.flauncher.util.openNotificationAccessSettings(context) },
                            trailing = { SelectedMark(musicAccess) }
                        )
                        MusicSourcesRow(sources = musicSources, apps = apps, loadIcon = viewModel::loadIcon, onSave = viewModel::setMusicSources, icon = Icons.Filled.LibraryMusic)
                    }
                    WidgetKind.WEATHER -> {
                        weather.let { snapshot ->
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
                                icon = Icons.Filled.TravelExplore,
                                title = stringResource(R.string.extensions_weather_find),
                                summary = stringResource(R.string.extensions_weather_find_summary),
                                onClick = { openExtensionsPage(context, "#widgets") },
                                trailing = { Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null) }
                            )
                        }
                    }
                    WidgetKind.CATEGORIES -> SettingsPreference(
                        icon = Icons.AutoMirrored.Filled.Label,
                        title = stringResource(R.string.settings_pages_categories),
                        onClick = { navController.navigate("settings/elements/categories") }
                    )
                }
            }
        }
        Kind(sorts.first())
        // Every page of widgets has its own Dock and Panel and switches them on or off; a Dock that is
        // on shows its elements or what its Dockart puts in their place.
        run {
            val kindWords = dockKindWords()
            val places = rowPages.mapNotNull { page ->
                val dock = com.bisc.flauncher.ui.home.dockOf(rowsByPage, page.id)
                val kind = com.bisc.flauncher.ui.home.dockKindOnPage(dock, com.bisc.flauncher.ui.home.dockOnPage(dock, page.id, withoutDockPanel.first), standIns[page.id]) ?: return@mapNotNull null
                val label = com.bisc.flauncher.ui.pageLabel(page, pages)
                WidgetPlace(if (kind == com.bisc.flauncher.data.model.DockStandIn.DOCK) label else "$label · ${kindWords.getValue(kind)}", "settings/pages/${page.id}/home/layout/dock", preview = true)
            }
            KindFrame(stringResource(R.string.settings_home_dock_label), Icons.Filled.ViewDay, stringResource(R.string.widgets_what_dock), places, start == DOCK_KEY, navController, stringResource(R.string.widgets_nowhere_page_hint)) {}
        }
        run {
            val places = rowPages.filter { com.bisc.flauncher.ui.home.panelOnPage(com.bisc.flauncher.ui.home.panelOf(rowsByPage, it.id), it.id, withoutDockPanel.second) }
                .map { page -> WidgetPlace(com.bisc.flauncher.ui.pageLabel(page, pages), "settings/pages/${page.id}/home/panel", preview = true) }
            KindFrame(panelWord, Icons.Filled.Dashboard, stringResource(R.string.widgets_what_panel), places, start == PANEL_KEY, navController, stringResource(R.string.widgets_nowhere_page_hint)) {}
        }
        sorts.drop(1).forEach { Kind(it) }
      }
    }
}

/**
 * One kind of widget as a heading of the settings tree: closed it says in how many places it lies;
 * open it says what it does, then [extra], what holds for all widgets of the kind, and last
 * "Stellen" with the places hung below on a guide line (a tap goes there).
 */
@Composable
private fun KindFrame(
    title: String,
    icon: ImageVector,
    what: String,
    places: List<WidgetPlace>,
    startOpen: Boolean,
    navController: NavController,
    hint: String = stringResource(R.string.widgets_nowhere_hint),
    info: String? = null,
    extra: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit
) {
    val nowhere = stringResource(R.string.widgets_nowhere)
    val count = if (places.isEmpty()) nowhere else pluralStringResource(R.plurals.widgets_places, places.size, places.size)
    SettingsPreferenceGroup(title = title, icon = icon, info = info, summary = count, startOpen = startOpen, openNote = what) {
        extra()
        SettingsPreference(icon = Icons.Filled.Place, title = stringResource(R.string.widgets_places_title), summary = count, onClick = null, trailing = null)
        androidx.compose.foundation.layout.Column {
            TreeBranchBody {
                if (places.isEmpty()) item(28.dp) {
                    SettingsPreference(icon = null, title = nowhere, summary = hint, onClick = null, trailing = null)
                }
                places.forEach { place ->
                    item(28.dp) {
                        SettingsPreference(
                            icon = null,
                            title = place.label,
                            onClick = { if (place.preview) StackStartOnPreview.arm(); navController.navigate(place.route) },
                            trailing = { Icon(androidx.compose.material.icons.Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null) }
                        )
                    }
                }
            }
        }
    }
}
