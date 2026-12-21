package com.bisc.flauncher.ui.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Label
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.ViewDay
import androidx.compose.material.icons.filled.ViewCarousel
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.bisc.flauncher.R
import com.bisc.flauncher.data.model.isWidget
import com.bisc.flauncher.data.model.PageRowType
import com.bisc.flauncher.ui.home.HomeViewModel

/** A place elements can be put, as a quick link. */
internal class PlaceLink(val icon: ImageVector, val label: String, val onClick: () -> Unit)

/**
 * Apps & elements: the building blocks of the launcher, each set up once here and then put
 * wherever it fits. On top the places they go to, as quick links, with the tip behind the bulb;
 * below every kind of element with how many there are.
 */
@Composable
fun SettingsElementsScreen(
    navController: NavController,
    onBack: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
    home: HomeViewModel = hiltViewModel()
) {
    val apps by viewModel.labeledApps.collectAsState()
    val folders by viewModel.folders.collectAsState()
    val places by viewModel.savedMapTargets.collectAsState()
    val links by viewModel.pinnedWebsites.collectAsState()
    val buttons by viewModel.actionButtons.collectAsState()
    val categories by viewModel.categories.collectAsState()
    val rowsByPage by home.rowsByPage.collectAsState()
    val folderItems by home.folderItemsByFolder.collectAsState()
    val allPages by home.allPages.collectAsState()
    val homeId = allPages.find { it.isHome }?.id
    // Every widget that lies somewhere: on a page, in a folder or in the Panel.
    val widgets = rowsByPage.values.sumOf { rows -> rows.count { it.type in PLACED_WIDGET_ROWS } } +
        folderItems.values.sumOf { items -> items.count { it.type.isWidget } }

    SettingsSubScreen(title = stringResource(R.string.settings_section_elements), navController = navController, onBack = onBack) {
        PlacementCard(
            tip = stringResource(R.string.elements_tip),
            links = listOfNotNull(
                PlaceLink(Icons.Filled.ViewCarousel, stringResource(R.string.elements_place_pages)) { navController.navigate("settings/pages") },
                homeId?.let { id -> PlaceLink(Icons.Filled.ViewDay, stringResource(R.string.settings_home_dock_label)) { navController.navigate("settings/pages/$id/home/layout/dock") } },
                homeId?.let { id -> PlaceLink(Icons.Filled.Dashboard, stringResource(R.string.settings_home_panel_label)) { navController.navigate("settings/pages/$id/home/panel") } },
                PlaceLink(Icons.Filled.Folder, stringResource(R.string.settings_section_folder)) { navController.navigate("settings/folder") },
                PlaceLink(ELEMENT_BOX_ICON, stringResource(R.string.elements_place_boxes)) { navController.navigate("settings/elements/widgets/$ELEMENT_BOX_KEY") }
            )
        )
        SettingsPreferenceGroup {
            ElementRow(Icons.Filled.Apps, stringResource(R.string.settings_section_manage_apps), apps.size) { navController.navigate("settings/apps") }
            ElementRow(Icons.Filled.Widgets, stringResource(R.string.extensions_widgets_title), widgets) { navController.navigate("settings/elements/widgets") }
            ElementRow(Icons.Filled.Folder, stringResource(R.string.settings_section_folder), folders.size) { navController.navigate("settings/folder") }
            ElementRow(Icons.AutoMirrored.Filled.Label, stringResource(R.string.settings_pages_categories), categories.size) { navController.navigate("settings/elements/categories") }
            ElementRow(Icons.Filled.Place, stringResource(R.string.settings_elements_addresses_title), places.size) { navController.navigate("settings/elements/addresses") }
            ElementRow(Icons.Filled.Language, stringResource(R.string.settings_elements_links_title), links.size) { navController.navigate("settings/elements/links") }
            ElementRow(Icons.Filled.Bolt, stringResource(R.string.settings_elements_actionbuttons_title), buttons.size) { navController.navigate("settings/elements/actionbuttons") }
        }
    }
}

/** The page rows that are widgets: built-in ones, Android's, and Element-Boxes. */
internal val PLACED_WIDGET_ROWS = setOf(PageRowType.WIDGET, PageRowType.SYSTEM_WIDGET, PageRowType.ELEMENT_BOX)

/** One kind of element: its symbol, its name and how many there are. */
@Composable
private fun ElementRow(icon: ImageVector, title: String, count: Int, onClick: () -> Unit) {
    SettingsPreference(
        icon = null,
        title = title,
        onClick = onClick,
        leading = { AreaSymbol(icon, null, 40.dp) },
        trailing = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(count.toString(), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(4.dp))
                ChevronIndicator()
            }
        }
    )
}

/**
 * Where something can be put, as quick links, with the explanation behind the bulb next to the
 * heading (only while tips are on).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PlacementCard(tip: String, links: List<PlaceLink>, title: String = stringResource(R.string.elements_placement)) {
    val tipsOn = LocalShowSettingsTips.current
    var open by rememberSaveable { mutableStateOf(false) }
    Column(
        Modifier.fillMaxWidth().clip(SettingsCardShape).background(MaterialTheme.colorScheme.surfaceContainer).padding(start = 16.dp, end = 8.dp, top = 6.dp, bottom = 14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            if (tipsOn) IconButton(onClick = { open = !open }) {
                Icon(
                    if (open) Icons.Filled.Lightbulb else Icons.Outlined.Lightbulb,
                    contentDescription = stringResource(R.string.settings_info_button),
                    tint = if (open) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        AnimatedVisibility(open && tipsOn) {
            Text(
                tip,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(end = 8.dp, bottom = 4.dp)
            )
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            links.forEach { link ->
                AssistChip(
                    onClick = link.onClick,
                    label = { Text(link.label) },
                    leadingIcon = { Icon(link.icon, contentDescription = null, modifier = Modifier.size(AssistChipDefaults.IconSize)) }
                )
            }
        }
    }
}
