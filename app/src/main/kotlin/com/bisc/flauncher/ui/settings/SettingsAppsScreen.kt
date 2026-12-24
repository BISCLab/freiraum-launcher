package com.bisc.flauncher.ui.settings

import com.bisc.flauncher.ui.home.iconEffect
import com.bisc.flauncher.ui.home.notificationDot

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.ui.graphics.Color
import com.bisc.flauncher.ui.stackElement
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import android.content.ComponentName
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.automirrored.filled.Label
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.PhotoSizeSelectSmall
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.bisc.flauncher.R
import com.bisc.flauncher.ui.theme.noRippleClickable
import com.bisc.flauncher.data.model.AppInfo
import com.bisc.flauncher.data.model.AppOverride
import com.bisc.flauncher.data.model.RevealMode
import com.bisc.flauncher.data.settings.IconShape

/** What the stack changes on one app; stored together as its override. */
private data class AppDraft(
    val label: String,
    val hiddenFromAppList: Boolean,
    val hiddenFromSearch: Boolean,
    val hiddenFromAppGrid: Boolean,
    val revealMode: RevealMode,
    val revealCode: String,
    val shape: IconShape?,
    val size: Int?
)

private fun AppOverride.draft() = AppDraft(customLabel.orEmpty(), hiddenFromAppList, hiddenFromSearch, hiddenFromAppGrid, revealMode, revealCode.orEmpty(), iconShape, iconSizePercent)

private fun appKey(app: AppInfo) = "app:" + app.componentName.flattenToString()

/**
 * Every app in one card stack: "Basic settings" (shape, size, pack for all) on top, then under
 * "Single apps" a search and the apps in three closed groups: changed, hidden and unchanged. A search lists
 * its hits without the groups. Several apps can be changed and saved at once.
 */
@Composable
fun SettingsAppsScreen(
    navController: NavController,
    onBack: () -> Unit,
    @Suppress("UNUSED_PARAMETER") onNavigate: (String) -> Unit = {},
    startElement: String? = null,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val home: com.bisc.flauncher.ui.home.HomeViewModel = hiltViewModel()
    val stack: StackDraft = androidx.lifecycle.viewmodel.compose.viewModel()
    val apps by viewModel.labeledApps.collectAsState()
    val overrides by viewModel.appOverrides.collectAsState()
    var filter by rememberSaveable { mutableStateOf("") }
    val all = rememberAllAppsDraft(stack, viewModel)
    val customized = stringResource(R.string.settings_manage_apps_customized_label)
    val allLabel = stringResource(R.string.apps_unchanged)
    val hiddenLabel = stringResource(R.string.apps_hidden_group)
    // Changed, hidden (wherever, even if also changed), unchanged: one group each, in that order.
    val ordered = remember(apps, overrides) {
        fun group(app: AppInfo): Int {
            val o = overrides[app.componentName.flattenToString()] ?: return 2
            return if (o.hiddenFromAppList || o.hiddenFromSearch || o.hiddenFromAppGrid) 1 else 0
        }
        apps.map { it to group(it) }.sortedBy { it.second }
    }

    val elements = buildList {
        add(StackElement(
            id = "all", number = 0,
            title = stringResource(R.string.apps_basics),
            summary = stringResource(R.string.stack_all_apps_summary),
            draftKeys = all.keys,
            leading = { Icon(Icons.Filled.Tune, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp)) },
        ) { BasicsNote(); AllAppsOptions(all, viewModel) })
        ordered.forEachIndexed { i, (app, group) ->
            val key = app.componentName.flattenToString()
            val override = overrides[key]
            add(StackElement(
                id = appKey(app), number = i + 1,
                title = override?.customLabel?.takeIf { it.isNotBlank() } ?: app.label,
                summary = appSummary(override),
                section = if (filter.isBlank()) listOf(customized, hiddenLabel, allLabel)[group] else null,
                inList = filter.isBlank() || app.label.contains(filter, ignoreCase = true) || override?.customLabel?.contains(filter, ignoreCase = true) == true,
                draftKeys = listOf(appKey(app)),
                anchor = androidx.compose.ui.geometry.Offset(1f, 0f),
                leading = {
                    val bitmap = com.bisc.flauncher.ui.home.rememberAppIcon(app.componentName, viewModel::loadIcon)
                    if (bitmap != null) Image(bitmap, contentDescription = null, modifier = Modifier.size(32.dp))
                }
            ) { AppEditor(app, override ?: AppOverride(key), stack, all, navController, home, viewModel) })
        }
    }

    val pages by home.pages.collectAsState()
    val homeId = pages.find { it.isHome }?.id ?: -1L
    val global by home.globalBackground.collectAsState()
    val background by remember(homeId) { home.pageBackgroundConfig(homeId) }.collectAsState(initial = global)
    val dark = com.bisc.flauncher.ui.home.search.rememberSurfaceIsDark(com.bisc.flauncher.data.model.ElementAppearance(fillMode = com.bisc.flauncher.data.model.ElementFillMode.NONE), stack.shownBackground(background))
    CompositionLocalProvider(com.bisc.flauncher.ui.home.LocalAppIconLoader provides viewModel.iconLoader, com.bisc.flauncher.ui.home.LocalSurfaceIsDark provides dark) {
        SettingsCardStackScreen(
            collection = true,
            backdrops = ElementBackdrops,
            title = stringResource(R.string.settings_section_manage_apps),
            // The list is named after what it holds.
            listName = stringResource(R.string.settings_section_manage_apps),
            navController = navController,
            onBack = onBack,
            draft = stack,
            elements = elements,
            startElement = startElement,
            firstCard = StackCard.ELEMENTS,
            listHeader = {
                Column(Modifier.padding(horizontal = 8.dp)) {
                    Text(stringResource(R.string.apps_single_title), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.secondary)
                    Text(stringResource(R.string.apps_single_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                StackSearchField(filter, { filter = it }, stringResource(R.string.settings_manage_apps_search_hint))
            },
            listHeaderAfter = "all",
            foldSections = true
        ) { _, _ ->
            val selected = LocalStackSelected.current
            val ink = if (dark) Color.White else Color.Black
            val iconScale by home.iconSizeScale.collectAsState()
            Box(Modifier.fillMaxSize()) {
                com.bisc.flauncher.ui.home.dock.BackgroundFill(stack.shownBackground(background), Modifier.fillMaxSize())
                // The dots as drafted; without any notification right now, one app shows an example.
                val realDots = com.bisc.flauncher.ui.home.LocalNotificationDots.current
                val dots = if (!all.dots.value) emptyMap() else realDots.ifEmpty { apps.firstOrNull()?.let { mapOf(it.componentName.packageName to 3) }.orEmpty() }
                androidx.compose.runtime.CompositionLocalProvider(
                    com.bisc.flauncher.ui.home.LocalNotificationDots provides dots,
                    com.bisc.flauncher.ui.home.LocalNotificationDotLook provides all.dotLook.value
                ) {
                // The apps as in a grid, each in its drafted shape, size, pack and name.
                ElementGrid(apps, { appKey(it) == selected }, 56.dp * iconScale) { app ->
                    val key = app.componentName.flattenToString()
                    val d = DraftField(stack, appKey(app), (overrides[key] ?: AppOverride(key)).draft()).value
                    ElementCell(d.label.ifBlank { app.label }, ink) {
                        Box(Modifier.stackElement(appKey(app))) {
                            AppShapeIcon(app, d.shape ?: all.shape.value, overrides[key]?.iconPackDrawable != null, all.pack.value, viewModel, Modifier.size(56.dp * iconScale * ((d.size ?: all.size.value) / 100f)), all.style.value, all.themed.value)
                        }
                    }
                }
                }
            }
        }
    }
}

/** What the list says under an app: hidden where, renamed. */
@Composable
private fun appSummary(override: AppOverride?): String? {
    val hidden = when {
        override?.hiddenFromAppList == true && override.hiddenFromSearch -> stringResource(R.string.settings_manage_apps_hidden_summary)
        override?.hiddenFromAppList == true -> stringResource(R.string.settings_manage_apps_hidden_from_list_summary)
        override?.hiddenFromSearch == true -> stringResource(R.string.settings_manage_apps_hidden_from_search_summary)
        else -> null
    }
    val renamed = override?.customLabel?.takeIf { it.isNotBlank() }?.let { stringResource(R.string.settings_manage_apps_renamed_summary, it) }
    return listOfNotNull(hidden, renamed).joinToString(" · ").ifBlank { null }
}

/** This app's icon in [shape], drawn as the launcher draws it; its own pack icon stays as it is. */
@Composable
private fun AppShapeIcon(app: AppInfo, shape: IconShape, ownIcon: Boolean, pack: String?, viewModel: SettingsViewModel, modifier: Modifier, style: com.bisc.flauncher.data.settings.IconStyle? = null, themed: Boolean? = null) {
    val own = com.bisc.flauncher.ui.home.rememberAppIcon(app.componentName, viewModel::loadIcon)
    val bitmap by androidx.compose.runtime.produceState<androidx.compose.ui.graphics.ImageBitmap?>(null, shape, pack, ownIcon, style, themed) {
        value = if (ownIcon) null else kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            runCatching { if (style != null) viewModel.iconLoader.render(app.componentName, shape, pack, style, themed) else viewModel.iconLoader.render(app.componentName, shape, pack) }.getOrNull()
        }
    }
    (if (ownIcon) own else bitmap ?: own)?.let {
        Image(it, contentDescription = null, modifier = modifier.notificationDot(app.componentName.packageName).iconEffect(it, style))
    }
}

/** One app's options in two tabs: the app (name, categories, where it shows, a search code,
 *  where it is placed) and its icon (picture, shape, size). */
@Composable
private fun ColumnScope.AppEditor(
    app: AppInfo,
    override: AppOverride,
    stack: StackDraft,
    all: AllAppsDraft,
    navController: NavController,
    home: com.bisc.flauncher.ui.home.HomeViewModel,
    viewModel: SettingsViewModel
) {
    val field = stack.field(appKey(app), override.draft()) { d ->
        viewModel.saveAppOverride(
            app.componentName,
            d.label,
            d.hiddenFromAppList,
            d.hiddenFromSearch,
            // A code that is switched on but empty would leave the app unfindable: then it stays findable by name.
            if (d.revealCode.isBlank()) RevealMode.NONE else d.revealMode,
            d.revealCode.trim(),
            d.shape,
            d.size,
            d.hiddenFromAppGrid
        )
    }
    val e = field.value
    var pickingIcon by remember { mutableStateOf(false) }
    val usages = rememberUsages(com.bisc.flauncher.data.model.GridItemType.APP, app.componentName.flattenToString(), home)
    val ownIcon = override.iconPackDrawable != null
    val payload = app.componentName.flattenToString()
    val resolved by viewModel.resolvedCategories.collectAsState()
    val inCategories = resolved.filter { r -> r.members.any { it.type == com.bisc.flauncher.data.model.GridItemType.APP && it.payload == payload } }.map { it.category.name }
    val listLabel = stringResource(R.string.settings_manage_apps_visibility_app_list_label)
    val gridLabel = stringResource(R.string.settings_manage_apps_visibility_app_grid_label)
    val searchLabel = stringResource(R.string.settings_manage_apps_visibility_search_label)
    val shapes = iconShapeChoices()
    val codeTitle = stringResource(R.string.settings_manage_apps_reveal_search_code)
    val codeInfo = stringResource(R.string.settings_manage_apps_reveal_search_code_description)
    StackTabs(listOf(
        StackTab(stringResource(R.string.stack_tab_general), TabIcons.App) {
            SettingsTree {
                TreeSection(
                    title = stringResource(R.string.settings_manage_apps_name_label),
                    icon = Icons.Filled.Edit,
                    summary = e.label.ifBlank { app.label }
                ) {
                    item(32.dp) {
                        OutlinedTextField(
                            value = e.label,
                            onValueChange = { field.value = e.copy(label = it) },
                            placeholder = { Text(app.label) },
                            singleLine = true,
                            shape = SettingsTextFieldShape,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                TreeSection(
                    title = stringResource(R.string.app_menu_categories),
                    icon = Icons.AutoMirrored.Filled.Label,
                    summary = inCategories.joinToString(", ").ifBlank { stringResource(R.string.tree_none) },
                    info = stringResource(R.string.settings_app_categories_info)
                ) {
                    item(20.dp) { AppCategoryChips(app, viewModel, withLabel = false) }
                }
                // Where the app shows, each place on its own. Places on pages, in the Dock and in folders stay either way.
                TreeSection(
                    title = stringResource(R.string.settings_app_visible_in),
                    icon = Icons.Filled.Visibility,
                    summary = listOfNotNull(
                        listLabel.takeIf { !e.hiddenFromAppList },
                        gridLabel.takeIf { !e.hiddenFromAppGrid },
                        searchLabel.takeIf { !e.hiddenFromSearch }
                    ).joinToString(" · ").ifBlank { stringResource(R.string.tree_hidden_everywhere) },
                    info = stringResource(R.string.settings_manage_apps_visibility_app_list_description) + "\n\n" + stringResource(R.string.settings_app_hidden_search_note)
                ) {
                    item(40.dp) {
                        PictureChoiceGrid(
                            toggles = true,
                            choices = listOf(
                                PictureChoice(listLabel, !e.hiddenFromAppList, { field.value = e.copy(hiddenFromAppList = !e.hiddenFromAppList) }, dimWhenOff = true) {
                                    Icon(Icons.AutoMirrored.Filled.List, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(32.dp))
                                },
                                PictureChoice(gridLabel, !e.hiddenFromAppGrid, { field.value = e.copy(hiddenFromAppGrid = !e.hiddenFromAppGrid) }, dimWhenOff = true) {
                                    Icon(Icons.Filled.GridView, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(32.dp))
                                },
                                PictureChoice(searchLabel, !e.hiddenFromSearch, { field.value = e.copy(hiddenFromSearch = !e.hiddenFromSearch) }, dimWhenOff = true) {
                                    Icon(Icons.Filled.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(32.dp))
                                }
                            )
                        )
                    }
                    // Only while the search function shows it: found only by a code instead of its name.
                    if (!e.hiddenFromSearch) {
                        toggle(
                            title = codeTitle,
                            checked = e.revealMode == RevealMode.SEARCH_CODE,
                            onCheckedChange = { field.value = e.copy(revealMode = if (it) RevealMode.SEARCH_CODE else RevealMode.NONE) },
                            info = codeInfo
                        ) {
                            item(32.dp) {
                                OutlinedTextField(
                                    value = e.revealCode,
                                    onValueChange = { field.value = e.copy(revealCode = it) },
                                    label = { Text(stringResource(R.string.settings_manage_apps_reveal_code_hint)) },
                                    singleLine = true,
                                    shape = SettingsTextFieldShape,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
                TreeSection(
                    title = usageTitle(usages.size),
                    icon = Icons.Filled.Place,
                    summary = usages.joinToString(", ") { it.label }.ifBlank { stringResource(R.string.stack_usage_none) }
                ) {
                    item(40.dp) { UsagesGroup(usages, navController, com.bisc.flauncher.data.model.GridItemType.APP, payload, home, title = null) }
                }
            }
        },
        StackTab(stringResource(R.string.icons_tab_look), TabIcons.Look) {
            val preview = com.bisc.flauncher.ui.home.rememberAppIcon(app.componentName, viewModel::loadIcon)
            SettingsTree {
                TreeSection(
                    title = stringResource(R.string.settings_app_icon_label),
                    icon = Icons.Filled.Image,
                    summary = override.iconPackDrawable?.replace('_', ' ') ?: stringResource(R.string.settings_app_icon_default)
                ) {
                    item(40.dp) {
                        SettingsPreferenceGroup {
                            SettingsPreference(
                                icon = null,
                                title = stringResource(R.string.tree_choose_icon),
                                onClick = { pickingIcon = true },
                                trailing = { if (preview != null) Image(bitmap = preview, contentDescription = null, modifier = Modifier.size(36.dp)) }
                            )
                        }
                    }
                }
                TreeSection(
                    title = stringResource(R.string.settings_icon_shape_label),
                    icon = Icons.Filled.Category,
                    summary = e.shape?.let { s -> shapes.firstOrNull { it.first == s }?.second } ?: stringResource(R.string.settings_app_shape_like_all)
                ) {
                    item(40.dp) {
                        PictureChoiceGrid(
                            choices = listOf(
                                PictureChoice(stringResource(R.string.settings_app_shape_like_all), e.shape == null, { field.value = e.copy(shape = null) }) {
                                    AppShapeIcon(app, all.shape.value, ownIcon, all.pack.value, viewModel, Modifier.fillMaxSize(0.62f))
                                },
                            ) + shapes.map { (shape, label) ->
                                PictureChoice(label, e.shape == shape, { field.value = e.copy(shape = shape) }) {
                                    AppShapeIcon(app, shape, ownIcon, all.pack.value, viewModel, Modifier.fillMaxSize(0.62f), all.style.value)
                                }
                            }
                        )
                    }
                }
                TreeSection(
                    title = stringResource(R.string.settings_icon_size_label),
                    icon = Icons.Filled.PhotoSizeSelectSmall,
                    summary = e.size?.let { "$it %" } ?: stringResource(R.string.settings_app_shape_like_all),
                    info = stringResource(R.string.settings_icon_size_dock_note)
                ) {
                    item(40.dp) {
                        SettingsPreferenceGroup {
                            IconSizeSlider(e.size, { field.value = e.copy(size = it) }, globalDefault = all.size.value)
                        }
                    }
                }
            }
        }
    ))

    if (pickingIcon) {
        SettingsFixedDialog(
            title = stringResource(R.string.settings_folder_icon_pack_choose_icon),
            onDismiss = { pickingIcon = false }
        ) {
            IconPackPickerContent(
                viewModel = viewModel,
                currentPack = override.iconPackPackage,
                currentDrawable = override.iconPackDrawable,
                onPick = { pack, drawable -> viewModel.setAppIcon(app.componentName, pack, drawable); pickingIcon = false },
                onReset = { viewModel.setAppIcon(app.componentName, null, null); pickingIcon = false }
            )
        }
    }
}

/** One app's page on its own, opened from the app's long-press menu; leaving it goes back there. */
@Composable
fun SettingsAppEditRoute(component: String, navController: NavController, onBack: () -> Unit, viewModel: SettingsViewModel = hiltViewModel()) {
    SettingsAppsScreen(navController = navController, onBack = onBack, startElement = "app:$component", viewModel = viewModel)
}
