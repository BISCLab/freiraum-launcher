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
 * The browser or map app for everything in Freiraum, as one choice: the search function's web or map
 * search and every link or place without its own. Below, where it is used, and a way to put the
 * ones with their own app back on this one.
 */
@Composable
fun SettingsOpenWithScreen(kind: OpenWithKind, navController: NavController, onBack: () -> Unit, viewModel: SettingsViewModel = hiltViewModel()) {
    val context = LocalContext.current
    val browser = kind == OpenWithKind.BROWSER
    val chosen by (if (browser) viewModel.searchBrowserApp else viewModel.searchMapsApp).collectAsState()
    val websites by viewModel.pinnedWebsites.collectAsState()
    val places by viewModel.savedMapTargets.collectAsState()
    val apps = remember(kind) { appsHandling(context, if (browser) "https://example.com" else "geo:0,0?q=test", browsable = browser) }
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
        SettingsPreferenceGroup(title = stringResource(if (browser) R.string.open_with_for_all_browser else R.string.open_with_for_all_maps), icon = Icons.Filled.OpenInNew) {
            SettingsPreference(
                icon = Icons.Filled.Android,
                title = stringResource(R.string.settings_elements_app_default),
                summary = stringResource(R.string.open_with_system_summary),
                onClick = { choose(null) },
                trailing = { SelectedMark(chosen == null) }
            )
            apps.forEach { app ->
                SettingsPreference(
                    icon = null,
                    leading = {
                        val icon = remember(app.packageName) {
                            runCatching { context.packageManager.getApplicationIcon(app.packageName).toBitmap(96, 96).asImageBitmap() }.getOrNull()
                        }
                        Box(Modifier.size(28.dp)) { if (icon != null) Image(icon, contentDescription = null, modifier = Modifier.size(28.dp)) }
                    },
                    title = app.label,
                    onClick = { choose(app.packageName) },
                    trailing = { SelectedMark(chosen == app.packageName) }
                )
            }
        }
        SettingsPreferenceGroup(title = stringResource(R.string.open_with_used_for), icon = Icons.Filled.Link) {
            SettingsPreference(
                icon = null,
                title = stringResource(if (browser) R.string.open_with_web_search else R.string.open_with_map_search),
                summary = stringResource(if (browser) R.string.open_with_web_search_summary else R.string.open_with_map_search_summary),
                onClick = { navController.navigate(if (browser) "settings/search/web" else "settings/search") },
                trailing = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null) }
            )
            SettingsPreference(
                icon = null,
                title = stringResource(if (browser) R.string.settings_elements_links_title else R.string.settings_elements_addresses_title),
                summary = if (ownCount > 0) pluralStringResource(if (browser) R.plurals.open_with_links_own else R.plurals.open_with_places_own, ownCount, ownCount)
                    else stringResource(if (browser) R.string.open_with_links_all else R.string.open_with_places_all),
                onClick = { navController.navigate(if (browser) "settings/elements/links" else "settings/elements/addresses") },
                trailing = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null) }
            )
            // One app for really everything: the ones with their own go back to this one.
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
