package com.bisc.flauncher.ui.settings

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Label
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.bisc.flauncher.R
import com.bisc.flauncher.data.model.isWidget
import com.bisc.flauncher.data.model.PageRowType
import com.bisc.flauncher.ui.home.HomeViewModel

/**
 * Apps & elements: the building blocks of the launcher, each set up once here and then put
 * wherever it fits: every kind of element with how many there are.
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
    // Every widget that lies somewhere: on a page, in a folder or in the Panel.
    val widgets = rowsByPage.values.sumOf { rows -> rows.count { it.type in PLACED_WIDGET_ROWS } } +
        folderItems.values.sumOf { items -> items.count { it.type.isWidget } }

    SettingsSubScreen(title = stringResource(R.string.settings_section_elements), navController = navController, onBack = onBack) {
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

