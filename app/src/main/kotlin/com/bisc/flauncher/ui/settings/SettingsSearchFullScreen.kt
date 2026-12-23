package com.bisc.flauncher.ui.settings

import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Star
import androidx.core.net.toUri
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Add
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.bisc.flauncher.R
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.RadioButton
import androidx.compose.material3.TextButton
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.bisc.flauncher.data.model.SearchCategory
import com.bisc.flauncher.ui.home.search.defaultColor
import com.bisc.flauncher.ui.home.search.icon
import com.bisc.flauncher.ui.home.search.shownIcon
import com.bisc.flauncher.ui.home.search.settingsLabelRes

/** The three ways a kind takes part in the search function. */
internal enum class KindMode { AUTO, DEMAND, OFF }

internal val com.bisc.flauncher.data.model.CategoryMode.kind: KindMode
    get() = when {
        search -> KindMode.AUTO
        rail -> KindMode.DEMAND
        else -> KindMode.OFF
    }

/** Automatic keeps the rail symbol it had (a kind coming back gets one), on demand needs it, off drops it. */
internal fun com.bisc.flauncher.data.model.CategoryMode.with(mode: KindMode) = when (mode) {
    KindMode.AUTO -> com.bisc.flauncher.data.model.CategoryMode(search = true, rail = if (search) rail else true)
    KindMode.DEMAND -> com.bisc.flauncher.data.model.CategoryMode(search = false, rail = true)
    KindMode.OFF -> com.bisc.flauncher.data.model.CategoryMode(search = false, rail = false)
}

@Composable
internal fun kindModeLabel(mode: KindMode): String = stringResource(
    when (mode) {
        KindMode.AUTO -> R.string.search_mode_auto
        KindMode.DEMAND -> R.string.search_mode_demand
        KindMode.OFF -> R.string.settings_search_mode_off
    }
)

/** Result types: what the search function finds and in which order. Each kind opens its own page
 *  with its search mode, starting points, symbol and color. The rail's symbols are set in the rail's
 *  own part of Layout and look. */
@Composable
fun SettingsSearchBehaviorScreen(navController: NavController, onBack: () -> Unit, viewModel: SettingsViewModel = hiltViewModel()) {
    val categoryOrder by viewModel.searchCategoryOrder.collectAsState()
    val modes by viewModel.searchCategoryModes.collectAsState()
    val railShown by viewModel.searchBarShowCategories.collectAsState()
    val categoryColors by viewModel.categoryColors.collectAsState()
    var pickingColorFor by remember { mutableStateOf<SearchCategory?>(null) }
    var openKind by remember { mutableStateOf<SearchCategory?>(null) }
    fun modeOf(kind: SearchCategory) = modes[kind] ?: com.bisc.flauncher.data.model.CategoryMode(search = true, rail = true)
    SettingsSubScreen(title = stringResource(R.string.settings_search_found_title), navController = navController, onBack = onBack) {
        Text(
            stringResource(R.string.search_kinds_intro),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
        KindCounts(categoryOrder.map { modeOf(it).kind })
        Column {
            SettingsGroupLabel(stringResource(R.string.search_kinds_order))
            ReorderableList(
                items = categoryOrder,
                key = { it },
                onReorder = viewModel::setSearchCategoryOrder,
                itemHeight = 72.dp,
                dividers = true
            ) { category ->
                KindRow(
                    category = category,
                    color = categoryColors[category]?.let { Color(it) } ?: category.defaultColor,
                    mode = modeOf(category).kind,
                    railShown = railShown,
                    searchedFrom = searchedFromCount(category, viewModel),
                    onOpen = { openKind = category }
                )
            }
            Text(
                stringResource(R.string.search_kinds_order_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 10.dp)
            )
        }
    }

    openKind?.let { kind ->
        // Kinds with settings of their own lead there.
        val own = when (kind) {
            SearchCategory.FAVORITES -> "settings/search/favorites"
            SearchCategory.WEB -> "settings/search/web"
            SearchCategory.AI -> "settings/search/ai"
            else -> null
        }
        val mode = modeOf(kind)
        SettingsEditPage(title = stringResource(kind.settingsLabelRes), onDismiss = { openKind = null }) {
            SettingsPreferenceGroup {
                SettingsChoiceRow(
                    title = stringResource(R.string.search_mode_label),
                    options = KindMode.entries.map { it to kindModeLabel(it) },
                    selected = mode.kind,
                    onSelect = { viewModel.setSearchCategoryModes(mapOf(kind to mode.with(it))) },
                    below = true
                )
                NoteRow(
                    stringResource(
                        when (mode.kind) {
                            KindMode.AUTO -> R.string.search_mode_auto_text
                            KindMode.DEMAND -> R.string.search_mode_demand_text
                            KindMode.OFF -> R.string.search_mode_off_text
                        }
                    )
                )
                if (mode.kind == KindMode.DEMAND && !railShown) NoteRow(stringResource(R.string.search_mode_rail_off), MaterialTheme.colorScheme.error)
            }
            if (mode.kind != KindMode.OFF) SearchedFromGroup(kind, viewModel)
            SettingsPreferenceGroup {
                SettingsPreference(
                    icon = null,
                    title = stringResource(R.string.search_kind_design),
                    onClick = { pickingColorFor = kind },
                    trailing = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null) }
                )
                if (own != null) SettingsPreference(
                    icon = null,
                    title = stringResource(R.string.search_kind_settings),
                    onClick = { openKind = null; navController.navigate(own) },
                    trailing = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null) }
                )
            }
        }
    }

    pickingColorFor?.let { category ->
        val categoryIcons by viewModel.categoryIcons.collectAsState()
        val savedColor = categoryColors[category]?.let { Color(it) } ?: category.defaultColor
        val savedIcon = categoryIcons[category]
        var color by rememberDraft(savedColor)
        var iconKey by rememberDraft(savedIcon)
        SettingsEditPage(
            title = stringResource(category.settingsLabelRes),
            onDismiss = { pickingColorFor = null },
            onSave = {
                if (color != savedColor) viewModel.setCategoryColor(category, color.toArgb())
                if (iconKey != savedIcon) viewModel.setCategoryIcon(category, iconKey)
            },
            dirty = color != savedColor || iconKey != savedIcon
        ) {
            CategoryDesigner(category, color, iconKey, onIcon = { iconKey = it }, onColor = { color = it })
        }
    }
}

/** A line of text inside a settings card, under the row it explains. */
@Composable
private fun NoteRow(text: String, color: Color = MaterialTheme.colorScheme.onSurfaceVariant) {
    Text(
        text,
        style = MaterialTheme.typography.bodyMedium,
        color = color,
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(horizontal = 16.dp, vertical = 14.dp)
    )
}

/** How many kinds are automatic, on demand and off: three equal tiles. */
@Composable
private fun KindCounts(kinds: List<KindMode>) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        KindMode.entries.forEach { mode ->
            val count = kinds.count { it == mode }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(SettingsCardShape)
                    .background(MaterialTheme.colorScheme.surfaceContainer)
                    .padding(horizontal = 8.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    count.toString(),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
                    color = if (mode == KindMode.OFF || count == 0) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary
                )
                com.bisc.flauncher.ui.FitText(
                    kindModeLabel(mode),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/** One kind: its symbol, its name, its search mode and from how many starting points it is searched. */
@Composable
private fun KindRow(category: SearchCategory, color: Color, mode: KindMode, railShown: Boolean, searchedFrom: Int, onOpen: () -> Unit) {
    val off = mode == KindMode.OFF
    // On demand without the rail cannot be reached: said in its line.
    val stuck = mode == KindMode.DEMAND && !railShown
    val total = com.bisc.flauncher.data.model.SearchScopes.ALL_ENTRIES.size
    val from = if (searchedFrom == total) stringResource(R.string.search_kind_everywhere) else stringResource(R.string.search_kind_from_some, searchedFrom, total)
    val status = when {
        off -> kindModeLabel(mode)
        stuck -> kindModeLabel(mode) + " · " + stringResource(R.string.search_mode_rail_off_short)
        else -> kindModeLabel(mode) + " · " + from
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight()
            .clickable(onClick = onOpen),
        verticalAlignment = Alignment.CenterVertically
    ) {
        androidx.compose.foundation.layout.Box(
            modifier = Modifier.size(36.dp).clip(CircleShape).background(color.copy(alpha = if (off) 0.08f else 0.18f)),
            contentAlignment = Alignment.Center
        ) { Icon(category.shownIcon(), contentDescription = null, tint = color.copy(alpha = if (off) 0.4f else 1f), modifier = Modifier.size(20.dp)) }
        Column(modifier = Modifier.weight(1f).padding(start = 14.dp, end = 4.dp)) {
            // One line; a longer name goes smaller onto two lines of the same height.
            com.bisc.flauncher.ui.FitText(
                stringResource(category.settingsLabelRes),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = if (off) 0.5f else 1f)
            )
            Text(
                status,
                style = MaterialTheme.typography.bodySmall,
                color = if (stuck) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
            )
        }
        Icon(
            Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
    }
}

/** A category's symbol and color: a large preview, the symbols to pick (its own first), the color. */
@Composable
private fun CategoryDesigner(category: SearchCategory, color: Color, iconKey: String?, onIcon: (String?) -> Unit, onColor: (Color) -> Unit) {
    val shown = iconKey?.let { key -> com.bisc.flauncher.ui.home.search.CategoryIconChoices.firstOrNull { it.first == key }?.second } ?: category.icon
    androidx.compose.foundation.layout.Box(Modifier.fillMaxWidth().padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
        androidx.compose.foundation.layout.Box(
            modifier = Modifier.size(72.dp).clip(CircleShape).background(color.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center
        ) { Icon(shown, contentDescription = null, tint = color, modifier = Modifier.size(36.dp)) }
    }
    SettingsPreferenceGroup(title = stringResource(R.string.settings_category_symbol), icon = Icons.Filled.Star) {
        val choices: List<Pair<String?, androidx.compose.ui.graphics.vector.ImageVector>> =
            // Always 6 x 6: its own first, then the others without a twin of its own.
            listOf<Pair<String?, androidx.compose.ui.graphics.vector.ImageVector>>(null to category.icon) +
                com.bisc.flauncher.ui.home.search.CategoryIconChoices.filter { it.second != category.icon }.take(35)
        androidx.compose.foundation.layout.Column(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            choices.chunked(6).forEach { line ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    line.forEach { (key, vector) ->
                        val picked = key == iconKey
                        androidx.compose.foundation.layout.Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .clip(androidx.compose.foundation.shape.RoundedCornerShape(14.dp))
                                .background(if (picked) color.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceContainerHigh)
                                .then(if (picked) Modifier.border(2.dp, color, androidx.compose.foundation.shape.RoundedCornerShape(14.dp)) else Modifier)
                                .clickable { onIcon(key) },
                            contentAlignment = Alignment.Center
                        ) { Icon(vector, contentDescription = null, tint = if (picked) color else MaterialTheme.colorScheme.onSurfaceVariant) }
                    }
                    repeat(6 - line.size) { androidx.compose.foundation.layout.Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
    SettingsPreferenceGroup(title = stringResource(R.string.settings_category_color), icon = Icons.Filled.Palette) {
        ColorPickerRow(title = stringResource(R.string.settings_category_color), color = color.toArgb(), onColorChange = { onColor(Color(it)) })
    }
}

internal data class PickableApp(val packageName: String, val label: String)

@Composable
internal fun AppPickerDialog(
    title: String,
    clearLabel: String,
    apps: List<PickableApp>,
    selectedPackage: String?,
    onPick: (String) -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    ChoicePanel(
        title = title,
        options = apps.map { app ->
            ChoiceOption(
                label = app.label,
                selected = app.packageName == selectedPackage,
                onClick = { onPick(app.packageName) },
                leading = {
                    val icon = androidx.compose.runtime.remember(app.packageName) {
                        runCatching { context.packageManager.getApplicationIcon(app.packageName).toBitmap(96, 96).asImageBitmap() }.getOrNull()
                    }
                    if (icon != null) androidx.compose.foundation.Image(icon, contentDescription = null, modifier = Modifier.size(32.dp))
                }
            )
        },
        onDismiss = onDismiss,
        footer = if (selectedPackage != null) ({ ChoicePanelAction(clearLabel, onClear) }) else null
    )
}

/** Apps that handle [uri] as a view intent, sorted by name. */
internal fun appsHandling(context: android.content.Context, uri: String, browsable: Boolean): List<PickableApp> {
    val pm = context.packageManager
    val intent = android.content.Intent(android.content.Intent.ACTION_VIEW, uri.toUri())
    if (browsable) intent.addCategory(android.content.Intent.CATEGORY_BROWSABLE)
    // MATCH_ALL: without it, Android lists only its default browser once one is set.
    return pm.queryIntentActivities(intent, android.content.pm.PackageManager.MATCH_ALL)
        .map { PickableApp(it.activityInfo.packageName, it.loadLabel(pm).toString()) }
        .distinctBy { it.packageName }
        .sortedBy { it.label.lowercase() }
}

/** Favorites of the search function: which apps it shows before anything is typed. */
@Composable
fun SettingsSearchFavoritesScreen(navController: NavController, onBack: () -> Unit, viewModel: SettingsViewModel = hiltViewModel()) {
    val favorites by viewModel.searchFavorites.collectAsState()
    val favoritesMode by viewModel.searchFavoritesMode.collectAsState()
    val labeledApps by viewModel.labeledApps.collectAsState()
    val overrides by viewModel.appOverrides.collectAsState()
    var pickerOpen by remember { mutableStateOf(false) }
    SettingsSubScreen(title = stringResource(R.string.search_section_favorites), navController = navController, onBack = onBack) {
        Text(
            stringResource(R.string.search_favorites_intro),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
        SettingsPreferenceGroup(title = stringResource(R.string.search_favorites_mode), icon = Icons.Filled.Star, info = stringResource(R.string.settings_search_favorites_info)) {
            RadioPreference(stringResource(R.string.settings_search_favorites_mode_both), com.bisc.flauncher.data.model.SearchFavoritesMode.BOTH, favoritesMode, viewModel::setSearchFavoritesMode)
            RadioPreference(stringResource(R.string.settings_search_favorites_mode_manual), com.bisc.flauncher.data.model.SearchFavoritesMode.MANUAL, favoritesMode, viewModel::setSearchFavoritesMode)
            RadioPreference(stringResource(R.string.settings_search_favorites_mode_auto), com.bisc.flauncher.data.model.SearchFavoritesMode.AUTO, favoritesMode, viewModel::setSearchFavoritesMode)
        }
        if (favoritesMode != com.bisc.flauncher.data.model.SearchFavoritesMode.AUTO) {
            SettingsPreferenceGroup {
                SettingsPreference(
                    icon = null,
                    title = stringResource(R.string.settings_search_favorites_pick),
                    summary = androidx.compose.ui.res.pluralStringResource(R.plurals.settings_search_favorites_count, favorites.size, favorites.size),
                    onClick = { pickerOpen = true }
                )
            }
        }
    }
    if (pickerOpen) {
        var picked by remember { mutableStateOf(favorites) }
        AlertDialog(
            onDismissRequest = { pickerOpen = false },
            title = { Text(stringResource(R.string.settings_search_favorites_pick)) },
            text = {
                LazyColumn(modifier = Modifier.heightIn(max = 420.dp)) {
                    // Only apps the search function shows can be favorites.
                    val apps = labeledApps.filter { app ->
                        overrides[app.componentName.flattenToString()]?.let { it.hiddenFromSearch || it.revealMode == com.bisc.flauncher.data.model.RevealMode.SEARCH_CODE } != true
                    }.sortedBy { it.label.lowercase() }
                    items(apps, key = { it.componentName.flattenToString() }) { app ->
                        val id = app.componentName.flattenToString()
                        val on = id in picked
                        val full = !on && picked.size >= com.bisc.flauncher.data.model.SEARCH_FAVORITES_MAX
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = !full) { picked = if (on) picked - id else picked + id }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            androidx.compose.material3.Checkbox(checked = on, enabled = !full, onCheckedChange = { picked = if (on) picked - id else picked + id })
                            Text(app.label, modifier = Modifier.padding(start = 8.dp))
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { viewModel.setSearchFavorites(picked); pickerOpen = false }) { Text(stringResource(R.string.widget_notes_save)) }
            },
            dismissButton = { TextButton(onClick = { pickerOpen = false }) { Text(stringResource(R.string.widget_notes_cancel)) } }
        )
    }
}
