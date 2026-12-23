package com.bisc.flauncher.ui.settings

import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Link
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Android
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.bisc.flauncher.R

/** Which app for everything a page is about: web pages or places. */
enum class OpenWithKind { BROWSER, MAPS }

/**
 * The default browser or maps app: what opens everything in Freiraum that has nothing of its own.
 * Below, where it is used; the web or map search and single links or places can take another.
 */
@Composable
fun SettingsOpenWithScreen(kind: OpenWithKind, navController: NavController, onBack: () -> Unit, viewModel: SettingsViewModel = hiltViewModel()) {
    val browser = kind == OpenWithKind.BROWSER
    val sort = if (browser) browserSort() else mapsSort()
    val chosen by (if (browser) viewModel.searchBrowserApp else viewModel.searchMapsApp).collectAsState()
    val search by (if (browser) viewModel.webSearchBrowserApp else viewModel.mapSearchApp).collectAsState()
    val websites by viewModel.pinnedWebsites.collectAsState()
    val places by viewModel.savedMapTargets.collectAsState()
    fun choose(pkg: String?) = if (browser) viewModel.setSearchBrowserApp(pkg) else viewModel.setSearchMapsApp(pkg)
    val ownCount = if (browser) websites.count { it.browserApp != null } else places.count { it.navigationApp != null }

    SettingsSubScreen(
        title = stringResource(if (browser) R.string.settings_search_browser_title else R.string.settings_search_maps_title),
        navController = navController,
        onBack = onBack
    ) {
        Text(
            stringResource(if (browser) R.string.open_with_intro_browser else R.string.open_with_intro_maps),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
        SettingsPreferenceGroup(title = sort.defaultName, icon = sort.icon) {
            OpenWithRow(sort, chosen, isDefault = true, defaultApp = null, onChange = { choose(it) })
        }
        SettingsPreferenceGroup(title = stringResource(R.string.open_with_used_for), icon = Icons.Filled.Link) {
            // The search can take another one right here.
            OpenWithRow(
                sort, search, isDefault = false, defaultApp = chosen,
                onChange = { if (browser) viewModel.setWebSearchBrowserApp(it) else viewModel.setMapSearchApp(it) },
                title = stringResource(if (browser) R.string.open_with_web_search else R.string.open_with_map_search)
            )
            SettingsPreference(
                icon = null,
                title = stringResource(if (browser) R.string.settings_elements_links_title else R.string.settings_elements_addresses_title),
                summary = if (ownCount > 0) pluralStringResource(if (browser) R.plurals.open_with_links_own else R.plurals.open_with_places_own, ownCount, ownCount)
                    else stringResource(if (browser) R.string.open_with_links_all else R.string.open_with_places_all),
                onClick = { navController.navigate(if (browser) "settings/elements/links" else "settings/elements/addresses") },
                trailing = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null) }
            )
            // One app for really everything: the ones with their own go back to the default.
            if (ownCount > 0) SettingsPreference(
                icon = null,
                title = stringResource(if (browser) R.string.open_with_all_links_this else R.string.open_with_all_places_this),
                onClick = {
                    if (browser) websites.filter { it.browserApp != null }.forEach { viewModel.updateWebsite(it.copy(browserApp = null)) }
                    else places.filter { it.navigationApp != null }.forEach { viewModel.updateMapTarget(it.copy(navigationApp = null)) }
                },
                trailing = null
            )
        }
    }
}
