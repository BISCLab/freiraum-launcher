package com.bisc.flauncher.ui.settings

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Label
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.ViewCarousel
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
import com.bisc.flauncher.data.model.FolderItem
import com.bisc.flauncher.data.model.GridItemType
import com.bisc.flauncher.data.model.PageRow
import com.bisc.flauncher.data.model.PageRowType
import com.bisc.flauncher.data.model.WidgetKind
import com.bisc.flauncher.ui.home.HomeViewModel

/** One place a widget lies, and the way to it. */
private class WidgetPlace(val label: String, val route: String)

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
    val coverRounded by viewModel.musicCoverRounded.collectAsState()
    val apps by viewModel.labeledApps.collectAsState()
    val withoutDockPanel by viewModel.pagesWithoutDockPanel.collectAsState()
    val standIns by viewModel.pageDockStandIns.collectAsState()
    val homeId = pages.find { it.isHome }?.id
    val homeRows = homeId?.let { rowsByPage[it] }.orEmpty()
    val dock = homeRows.find { it.type == PageRowType.SEARCH_BAR }
    val panel = homeRows.find { it.type == PageRowType.PANEL }
    // The Dock and the Panel are only on pages of widgets.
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
        PlacementCard(
            tip = stringResource(R.string.widgets_tip),
            links = listOfNotNull(
                PlaceLink(Icons.Filled.ViewCarousel, stringResource(R.string.elements_place_pages)) { navController.navigate("settings/pages") },
                homeId?.let { id -> PlaceLink(Icons.Filled.Dashboard, panelWord) { navController.navigate("settings/pages/$id/home/panel") } },
                PlaceLink(Icons.Filled.Folder, stringResource(R.string.settings_section_folder)) { navController.navigate("settings/folder") }
            )
        )
        @Composable
        fun Kind(sort: WidgetSort) {
            // Pages in their order, then folders and the Panel. What an Element-Box holds is no place.
            val places = buildList {
                pages.forEach { page ->
                    rowsByPage[page.id].orEmpty().filter(sort.onPage).forEach { row ->
                        add(WidgetPlace(com.bisc.flauncher.ui.pageLabel(page, pages), "settings/pages/${page.id}/rows/${row.id}"))
                    }
                }
                folderItems.forEach { (folderId, items) ->
                    if (folderId in boxes) return@forEach
                    val where = folders.find { it.id == folderId }?.let { "$inFolderWord ${it.name}" } ?: panelWord
                    items.filter(sort.inFolder).forEach { item -> add(WidgetPlace(where, "settings/folder/$folderId/widget/${item.id}")) }
                }
            }
            KindFrame(sort.title, sort.icon, sort.what, places, start == sort.key, navController) {
                when (sort.key) {
                    WidgetKind.MUSIC -> {
                        SettingsPreferenceGroup(title = stringResource(R.string.widgets_all_music), info = stringResource(R.string.widgets_music_info), fold = false) {
                            SettingsPreference(
                                icon = Icons.Filled.MusicNote,
                                title = stringResource(R.string.widgets_music_access),
                                summary = stringResource(if (musicAccess) R.string.settings_permissions_granted else R.string.widgets_music_tap),
                                onClick = { com.bisc.flauncher.util.openNotificationAccessSettings(context) },
                                trailing = { SelectedMark(musicAccess) }
                            )
                            MusicSourcesRow(sources = musicSources, apps = apps, loadIcon = viewModel::loadIcon, onSave = viewModel::setMusicSources)
                            DraftSwitchRow(stringResource(R.string.settings_music_cover_rounded), coverRounded, viewModel::setMusicCoverRounded, info = stringResource(R.string.settings_music_cover_rounded_info), icon = Icons.Filled.Album)
                        }
                    }
                    WidgetKind.WEATHER -> {
                        SettingsPreferenceGroup(title = stringResource(R.string.widgets_all_weather), info = stringResource(R.string.extensions_weather_info), fold = false) {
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
                        PagingArrowsLink(navController)
                    }
                    WidgetKind.NOTES -> PagingArrowsLink(navController)
                    WidgetKind.CATEGORIES -> SettingsPreferenceGroup {
                        SettingsPreference(
                            icon = Icons.AutoMirrored.Filled.Label,
                            title = stringResource(R.string.settings_pages_categories),
                            onClick = { navController.navigate("settings/elements/categories") }
                        )
                    }
                }
            }
        }
        Kind(sorts.first())
        // The start screen has the Dock and the Panel from the beginning; every other page switches
        // them on for itself. Where the Dock is off, a search field or an empty row can hold its place.
        if (dock != null) {
            val searchWord = stringResource(R.string.dock_search_widget)
            val blankWord = stringResource(R.string.dock_stand_in_blank)
            val places = rowPages.mapNotNull { page ->
                val on = com.bisc.flauncher.ui.home.dockOnPage(dock, page.id, withoutDockPanel.first)
                val label = com.bisc.flauncher.ui.pageLabel(page, pages)
                val route = "settings/pages/${page.id}/home/layout/dock"
                val inPlace = com.bisc.flauncher.ui.home.standInOnPage(dock, on, standIns[page.id])
                when {
                    on -> WidgetPlace(label, route)
                    inPlace == com.bisc.flauncher.data.model.DockStandIn.SEARCH -> WidgetPlace("$label · $searchWord", route)
                    inPlace == com.bisc.flauncher.data.model.DockStandIn.BLANK -> WidgetPlace("$label · $blankWord", route)
                    else -> null
                }
            }
            KindFrame(stringResource(R.string.settings_home_dock_label), Icons.Filled.ViewDay, stringResource(R.string.widgets_what_dock), places, start == DOCK_KEY, navController, stringResource(R.string.widgets_nowhere_page_hint)) {
                SettingsPreferenceGroup {
                    SettingsPreference(icon = null, title = stringResource(R.string.stack_set_up_dock), onClick = { navController.navigate("settings/pages/$homeId/home/layout/dock") })
                }
            }
        }
        if (panel != null) {
            val places = rowPages.filter { com.bisc.flauncher.ui.home.panelOnPage(panel, it.id, withoutDockPanel.second) }
                .map { page -> WidgetPlace(com.bisc.flauncher.ui.pageLabel(page, pages), "settings/pages/${page.id}/home/panel") }
            KindFrame(panelWord, Icons.Filled.Dashboard, stringResource(R.string.widgets_what_panel), places, start == PANEL_KEY, navController, stringResource(R.string.widgets_nowhere_page_hint)) {
                SettingsPreferenceGroup {
                    SettingsPreference(icon = null, title = stringResource(R.string.stack_set_up_panel), onClick = { navController.navigate("settings/pages/$homeId/home/panel") })
                }
            }
        }
        sorts.drop(1).forEach { Kind(it) }
    }
}

/**
 * One kind of widget: closed it says in how many places it lies; open it says what it does, lists
 * those places (a tap goes there) and then [extra], what holds for all widgets of the kind.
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
    extra: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit
) {
    val nowhere = stringResource(R.string.widgets_nowhere)
    val count = if (places.isEmpty()) nowhere else pluralStringResource(R.plurals.widgets_places, places.size, places.size)
    TreeFrame(title, icon, { count }, null, null, startOpen, keepComposed = false) {
        Text(
            what,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
        SettingsPreferenceGroup(title = stringResource(R.string.elements_placement), fold = false) {
            if (places.isEmpty()) {
                SettingsPreference(icon = null, title = nowhere, summary = hint, onClick = null, trailing = null)
            }
            places.forEach { place -> SettingsPreference(icon = null, title = place.label, onClick = { navController.navigate(place.route) }) }
        }
        extra()
    }
}

/** The arrows of widgets that page with buttons (weather, notes) look alike everywhere. */
@Composable
private fun PagingArrowsLink(navController: NavController) {
    SettingsPreferenceGroup {
        SettingsPreference(
            icon = null,
            title = stringResource(R.string.settings_widget_paging_title),
            onClick = { navController.navigate("settings/appearance/widget_paging") }
        )
    }
}
