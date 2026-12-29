package com.bisc.freiraum.ui.settings

import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.drawWithContent
import com.bisc.freiraum.ui.accessibleOutline
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.automirrored.filled.ManageSearch
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Gesture
import androidx.compose.material.icons.filled.Interests
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.focus.focusRequester
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.material3.TextButton
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.height
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Label
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForwardIos
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.ViewCarousel
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.bisc.freiraum.R
import com.bisc.freiraum.ui.theme.noRippleClickable
import com.bisc.freiraum.util.DefaultLauncherUtil

/**
 * The settings start page, as the launcher's own front door: the logo, the settings search, then
 * the launcher in four areas, from the whole to its parts: its style, its pages, what is on them
 * and how you find it. System, how Freiraum fits into the phone, is one row below them.
 */
@Composable
fun SettingsListScreen(navController: NavController, onBack: () -> Unit, onNavigate: (String) -> Unit) {
    val context = LocalContext.current
    val isDefault = DefaultLauncherUtil.isDefaultLauncher(context)

    Scaffold { padding ->
        androidx.compose.foundation.layout.BoxWithConstraints(modifier = Modifier.padding(padding).consumeWindowInsets(padding).fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        // Centered in the height when it fits, so the logo stays clear of the camera.
        Column(
            modifier = Modifier.verticalScroll(rememberScrollState()).heightIn(min = maxHeight).widthIn(max = com.bisc.freiraum.ui.MaxContentWidth).fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically)
        ) {
            AboutHeaderCard(onClick = { onNavigate("about") })
            SettingsFindBar { navController.navigate(SETTINGS_FIND_ROUTE) { launchSingleTop = true } }
            // With the sections on the left (wide tablets) the same list here would only repeat them.
            if (!settingsTwoPane()) {
                SettingsTileGrid(
                    tiles = listOf(
                        SettingsTile(Icons.Filled.Palette, stringResource(R.string.settings_design_title), stringResource(R.string.settings_card_design_short), area = com.bisc.freiraum.ui.theme.SettingsArea.APPEARANCE) { onNavigate("appearance") },
                        SettingsTile(Icons.Filled.ViewCarousel, stringResource(R.string.settings_section_pages), stringResource(R.string.settings_card_pages_short), area = com.bisc.freiraum.ui.theme.SettingsArea.PAGES) { onNavigate("pages") },
                        SettingsTile(Icons.Filled.Apps, stringResource(R.string.settings_section_elements), stringResource(R.string.settings_card_elements_short), area = com.bisc.freiraum.ui.theme.SettingsArea.ELEMENTS) { onNavigate("elements") },
                        SettingsTile(Icons.AutoMirrored.Filled.ManageSearch, stringResource(R.string.settings_search_area), stringResource(R.string.settings_card_search_short), area = com.bisc.freiraum.ui.theme.SettingsArea.SEARCH) { onNavigate("search") }
                    )
                )
                SettingsPreferenceGroup {
                    SettingsPreference(
                        icon = null,
                        leading = { AreaSymbol(Icons.Filled.PhoneAndroid, com.bisc.freiraum.ui.theme.SettingsArea.SYSTEM, 44.dp) },
                        title = stringResource(R.string.settings_system_title),
                        // Not the default launcher yet: that comes first.
                        summary = stringResource(if (isDefault) R.string.settings_card_system_short else R.string.settings_default_launcher_description),
                        onClick = { onNavigate("system") }
                    )
                }
            }
        }
        }
    }
}

/** The settings search as a big field on the start page; a tap opens it with its quick access. */
@Composable
private fun SettingsFindBar(onClick: () -> Unit) {
    val shape = androidx.compose.foundation.shape.RoundedCornerShape(50)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .accessibleOutline(shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Filled.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(24.dp))
        Text(
            stringResource(R.string.settings_search_settings_hint),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            modifier = Modifier.padding(start = 16.dp)
        )
    }
}

/** The route of the settings search; reached from every settings page by its magnifier. */
const val SETTINGS_FIND_ROUTE = "settings/find"

/** The magnifier in a settings page's top bar: opens the settings search with its quick access. */
@Composable
fun SettingsSearchAction(navController: NavController) {
    IconButton(onClick = { navController.navigate(SETTINGS_FIND_ROUTE) { launchSingleTop = true } }) {
        Icon(Icons.Filled.Search, contentDescription = stringResource(R.string.settings_search_settings_hint))
    }
}

/** The settings search: the field on top, below it the matches, or while nothing is typed the
 *  quick access to the pages most likely wanted. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsFindScreen(navController: NavController, onBack: () -> Unit) {
    val home: com.bisc.freiraum.ui.home.HomeViewModel = androidx.hilt.navigation.compose.hiltViewModel()
    val allPages by home.allPages.collectAsState()
    val homeId = allPages.firstOrNull { it.isHome }?.id
    var query by rememberSaveable { mutableStateOf("") }
    // The page the search was opened on, for what to offer first.
    val fromRoute = remember { navController.previousBackStackEntry?.destination?.route }
    val openTarget: (String) -> Unit = { route ->
        if (route == "settings") {
            navController.popBackStack("settings", inclusive = false)
        } else if (homeId != null || com.bisc.freiraum.data.model.LauncherSettingsTarget.HOME !in route) {
            navController.navigate(route.replace(com.bisc.freiraum.data.model.LauncherSettingsTarget.HOME, homeId.toString()))
        }
    }
    Scaffold(
        topBar = {
            TopAppBar(
                windowInsets = settingsTopBarInsets(),
                title = { SettingsSearchField(query = query, onQueryChange = { query = it }) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.settings_back))
                    }
                },
                actions = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(androidx.compose.material.icons.Icons.Filled.Close, contentDescription = androidx.compose.ui.res.stringResource(com.bisc.freiraum.R.string.a11y_clear_input))
                        }
                    }
                }
            )
        },
    ) { padding ->
        Box(modifier = Modifier.padding(padding).consumeWindowInsets(padding).fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            SettingsSearchResults(query = query, fromRoute = fromRoute, onOpen = openTarget)
        }
    }
}

/** The search field in the settings' top bar, focused as soon as it shows. */
@Composable
private fun SettingsSearchField(query: String, onQueryChange: (String) -> Unit) {
    val focus = remember { androidx.compose.ui.focus.FocusRequester() }
    androidx.compose.runtime.LaunchedEffect(Unit) { focus.requestFocus() }
    androidx.compose.foundation.text.BasicTextField(
        value = query,
        onValueChange = onQueryChange,
        singleLine = true,
        textStyle = MaterialTheme.typography.titleMedium.copy(color = MaterialTheme.colorScheme.onSurface),
        cursorBrush = androidx.compose.ui.graphics.SolidColor(MaterialTheme.colorScheme.primary),
        modifier = Modifier.fillMaxWidth().focusRequester(focus),
        decorationBox = { field ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(androidx.compose.foundation.shape.RoundedCornerShape(50))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Filled.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
                Box(modifier = Modifier.padding(start = 12.dp).weight(1f)) {
                    if (query.isEmpty()) Text(stringResource(R.string.settings_search_settings_hint), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    field()
                }
            }
        }
    )
}

/** Matches of the settings search, found like in the search function: by name and by what is on a page. */
@Composable
private fun SettingsSearchResults(query: String, fromRoute: String?, onOpen: (String) -> Unit) {
    val context = LocalContext.current
    val results = remember(query) {
        if (query.isBlank()) emptyList()
        else com.bisc.freiraum.data.model.LauncherSettingsTargets.all.filter {
            com.bisc.freiraum.util.matchesLabelOrKeywords(context.getString(it.labelRes), it.keywords, query)
        }.sortedByDescending { com.bisc.freiraum.util.labelOrKeywordsScore(context.getString(it.labelRes), it.keywords, query) }
    }
    val scroll = rememberScrollState()
    Column(
        modifier = Modifier.widthIn(max = com.bisc.freiraum.ui.MaxContentWidth).fillMaxWidth().imePadding().fadeWhenMoreBelow(scroll).verticalScroll(scroll).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        when {
            // Nothing typed yet: the pages most likely wanted, one tap away.
            query.isBlank() -> SettingsQuickAccessGrid(fromRoute = fromRoute, onOpen = onOpen)
            results.isEmpty() -> Text(
                stringResource(R.string.settings_search_settings_none, query),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
            else -> SettingsPreferenceGroup {
                results.forEach { target ->
                    SettingsPreference(
                        icon = null,
                        leading = { AreaSymbol(settingsAreaIcon(target.route), com.bisc.freiraum.ui.theme.settingsAreaFor(target.route), 36.dp) },
                        title = stringResource(target.labelRes),
                        summary = settingsAreaLabel(target.route),
                        onClick = { onOpen(target.route) }
                    )
                }
            }
        }
    }
}

/** True while the page under a fixed preview is scrolled away from its top. */
val LocalHeaderCompact = androidx.compose.runtime.compositionLocalOf { false }

/** While something lies above, the top of a list fades in, so content slides softly under what
 *  stays fixed above it. */
internal fun Modifier.fadeWhenMoreAbove(scroll: androidx.compose.foundation.ScrollState, height: androidx.compose.ui.unit.Dp = 28.dp): Modifier = this
    .graphicsLayer { compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen }
    .drawWithContent {
        drawContent()
        if (scroll.canScrollBackward) {
            val h = height.toPx().coerceAtMost(size.height)
            drawRect(
                brush = androidx.compose.ui.graphics.Brush.verticalGradient(
                    listOf(androidx.compose.ui.graphics.Color.Transparent, androidx.compose.ui.graphics.Color.Black),
                    startY = 0f,
                    endY = h
                ),
                size = androidx.compose.ui.geometry.Size(size.width, h),
                blendMode = androidx.compose.ui.graphics.BlendMode.DstIn
            )
        }
    }

/** While more lies below, the bottom of a list fades out instead of being cut off, so it is clear
 *  that it scrolls on. At the end the last entry shows whole. */
internal fun Modifier.fadeWhenMoreBelow(scroll: androidx.compose.foundation.ScrollState, height: androidx.compose.ui.unit.Dp = 72.dp): Modifier = this
    .graphicsLayer { compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen }
    .drawWithContent {
        drawContent()
        if (scroll.canScrollForward) {
            val h = height.toPx().coerceAtMost(size.height)
            drawRect(
                brush = androidx.compose.ui.graphics.Brush.verticalGradient(
                    listOf(androidx.compose.ui.graphics.Color.Black, androidx.compose.ui.graphics.Color.Transparent),
                    startY = size.height - h,
                    endY = size.height
                ),
                topLeft = androidx.compose.ui.geometry.Offset(0f, size.height - h),
                size = androidx.compose.ui.geometry.Size(size.width, h),
                blendMode = androidx.compose.ui.graphics.BlendMode.DstIn
            )
        }
    }

/** The area a settings route belongs to, shown under a search match. */
@Composable
private fun settingsAreaLabel(route: String): String? {
    val part = route.removePrefix("settings/").substringBefore('/')
    return when (part) {
        "appearance", "wallpaper_packs" -> stringResource(R.string.settings_design_title)
        "pages", "gestures" -> stringResource(R.string.settings_section_pages)
        "search" -> stringResource(R.string.settings_section_search_full)
        "app_overview" -> stringResource(R.string.welcome_screen_app_list)
        "app_grid" -> stringResource(R.string.settings_pages_app_grid)
        "categories" -> stringResource(R.string.settings_pages_categories)
        "folder", "elements", "apps" -> stringResource(R.string.settings_section_elements)
        "system", "permissions", "about" -> stringResource(R.string.settings_system_title)
        else -> null
    }
}

private fun settingsAreaIcon(route: String): ImageVector {
    val part = route.removePrefix("settings/").substringBefore('/')
    return when (part) {
        "appearance" -> if (route.startsWith("settings/appearance/designs")) Icons.Filled.AutoAwesome else Icons.Filled.Palette
        "wallpaper_packs" -> Icons.Filled.Wallpaper
        "pages" -> Icons.Filled.ViewCarousel
        "gestures" -> Icons.Filled.Gesture
        "search" -> Icons.AutoMirrored.Filled.ManageSearch
        "app_overview" -> androidx.compose.material.icons.Icons.AutoMirrored.Filled.List
        "app_grid" -> androidx.compose.material.icons.Icons.Filled.GridView
        "categories" -> Icons.AutoMirrored.Filled.Label
        "folder" -> Icons.Filled.Folder
        "elements", "apps" -> Icons.Filled.Apps
        else -> Icons.Filled.PhoneAndroid
    }
}

/** Rounded group of preference rows with an optional title and an optional explanation that covers
 *  the whole group. When [info] is given, a tip bulb next to the title expands it
 *  inline - this is the shared spot for a group's explanatory text, so a group's rows generally
 *  shouldn't also carry their own [SettingsPreference.info] (see that param's doc). */
@Composable
fun SettingsPreferenceGroup(
    title: String? = null,
    info: String? = null,
    subtitle: String? = null,
    /** What the closed heading says; without it, the titles of its rows. */
    summary: String? = null,
    icon: ImageVector? = null,
    /** False = a plain label above the card, for groups in sheets and dialogs. */
    fold: Boolean = true,
    /** Open from the start, e.g. the one a link led to. */
    startOpen: Boolean = false,
    /** A line under the title only while open. */
    openNote: String? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    // With a title it is a heading of the settings tree that opens and closes.
    if (title != null && fold) return TreeGroup(title, info, subtitle, summary, icon, startOpen, openNote, content)
    Column(modifier = Modifier.fillMaxWidth()) {
        if (title != null) SettingsGroupLabel(title, info = info, subtitle = subtitle)
        CardColumn(content)
    }
}

/** Whether the tip bulbs next to settings show at all - the global "Tips" switch, off by default. */
val LocalShowSettingsTips = compositionLocalOf { false }

/** The bulb next to a setting or heading: it opens the tip right under it, lit while open. The one
 *  tip button of the settings. */
@Composable
fun TipButton(open: Boolean, onToggle: () -> Unit, modifier: Modifier = Modifier, iconSize: androidx.compose.ui.unit.Dp = 20.dp) {
    IconButton(onClick = onToggle, modifier = modifier) {
        TipBulb(open, iconSize, contentDescription = stringResource(R.string.settings_info_button))
    }
}

/** The tip bulb: always filled yellow, with a soft glow behind it while its tip is open. In the
 *  accessibility mode plain, outlined while closed and in the accent while open. */
@Composable
fun TipBulb(open: Boolean, size: androidx.compose.ui.unit.Dp = 20.dp, contentDescription: String? = null) {
    if (com.bisc.freiraum.ui.AccessibilityMode.on) {
        Icon(
            if (open) Icons.Filled.Lightbulb else Icons.Outlined.Lightbulb,
            contentDescription = contentDescription,
            tint = if (open) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(size)
        )
        return
    }
    androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
        if (open) androidx.compose.foundation.layout.Box(
            Modifier.size(size * 1.6f).clip(androidx.compose.foundation.shape.CircleShape).background(TIP_YELLOW.copy(alpha = 0.22f))
        )
        Icon(Icons.Filled.Lightbulb, contentDescription = contentDescription, tint = TIP_YELLOW, modifier = Modifier.size(size))
    }
}

/** The yellow of every tip bulb. */
val TIP_YELLOW = androidx.compose.ui.graphics.Color(0xFFFFC107)

/** The green for "all is well" and "fully on". */
internal val STATE_GREEN = androidx.compose.ui.graphics.Color(0xFF66BB6A)

/** The small secondary-colored label [SettingsPreferenceGroup] renders above its own card, with an
 *  optional expandable [info] text next to it (hidden while tips are off, see [LocalShowSettingsTips]). */
@Composable
fun SettingsGroupLabel(title: String, info: String? = null, subtitle: String? = null) {
    @Suppress("NAME_SHADOWING") val info = info.takeIf { LocalShowSettingsTips.current }
    var infoOpen by rememberSaveable { mutableStateOf(false) }
    Column(modifier = Modifier.padding(bottom = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.padding(start = 4.dp)
            )
            if (info != null) {
                TipButton(infoOpen, { infoOpen = !infoOpen }, Modifier.size(28.dp).padding(start = 2.dp), iconSize = 18.dp)
            }
        }
        // A short line that always shows, unlike the tip behind the bulb.
        if (subtitle != null) {
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp, top = 2.dp)
            )
        }
        if (info != null) {
            AnimatedVisibility(visible = infoOpen) {
                Text(
                    info,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 4.dp, top = 4.dp)
                )
            }
        }
    }
}

/** The height of every settings row, also of rows in lists that can be reordered. */
internal val SettingsRowHeight = 80.dp

/** One row of a [SettingsPreferenceGroup]. */
@Composable
fun SettingsPreference(
    icon: ImageVector?,
    title: String,
    summary: String? = null,
    /** Null = a row that only says or holds something (a note, a control at its end). */
    onClick: (() -> Unit)?,
    titleFontFamily: androidx.compose.ui.text.font.FontFamily? = null,
    leading: (@Composable () -> Unit)? = icon?.let {
        {
            Icon(
                it,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(24.dp)
            )
        }
    },
    trailing: (@Composable () -> Unit)? = { ChevronIndicator() },
    /** Tip behind a bulb - only shown while tips are on, see [LocalShowSettingsTips]. */
    info: String? = null,
    infoAction: Pair<String, () -> Unit>? = null,
    /** Extra icon button rendered just left of the tip bulb - for a row-specific action
     *  (e.g. opening a dedicated settings subpage) that doesn't fit [onClick] or [trailing]. */
    extra: (@Composable () -> Unit)? = null,
    enabled: Boolean = true,
    /** What this row adds to its group's closed summary: its title by default, a value, or null for
     *  nothing (a switch that is off, a choice not picked). */
    treeText: String? = title,
    /** For a row with a switch: off leaves it out of the summary. */
    checked: Boolean? = null,
    /** Only names the control right below it: no row height of its own, close to that control. */
    heading: Boolean = false
) {
    val shownInfo = info.takeIf { LocalShowSettingsTips.current }
    var infoOpen by rememberSaveable { mutableStateOf(false) }
    Column(modifier = Modifier.fillMaxWidth().alpha(if (enabled) 1f else 0.5f)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                // Same height as a row with a Switch (48dp touch target + padding), so rows with and
                // without a trailing control line up as equals inside one group.
                .heightIn(min = if (heading) 0.dp else SettingsRowHeight)
                .treeRow(if (checked == false) null else treeText)
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .then(if (enabled && onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
                .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = if (heading) 4.dp else 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            leading?.invoke()
            Column(modifier = Modifier.padding(start = if (leading != null) 16.dp else 0.dp).weight(1f)) {
                // One line: a title too long for it goes smaller onto two lines of the same height.
                com.bisc.freiraum.ui.FitText(
                    title,
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = titleFontFamily ?: MaterialTheme.typography.titleMedium.fontFamily),
                    maxLines = 1,
                    softWrap = false,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Clip,
                    modifier = Modifier
                )
                if (summary != null) {
                    Text(
                        summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (extra != null) {
                extra()
            }
            if (shownInfo != null) {
                TipButton(infoOpen, { infoOpen = !infoOpen }, Modifier.padding(start = 4.dp).size(32.dp))
            }
            if (trailing != null) {
                Box(modifier = Modifier.padding(start = 12.dp)) {
                    trailing()
                }
            }
        }
        if (shownInfo != null) {
            AnimatedVisibility(visible = infoOpen) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Text(shownInfo, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (infoAction != null) {
                        TextButton(onClick = infoAction.second) { Text(infoAction.first) }
                    }
                }
            }
        }
    }
}

@Composable
internal fun ChevronIndicator() {
    Icon(
        Icons.AutoMirrored.Filled.ArrowForwardIos,
        contentDescription = null,
        modifier = Modifier.size(16.dp),
        tint = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSubScreen(
    title: String,
    navController: NavController,
    onBack: () -> Unit,
    /** Editor mode: changes are kept as a draft and only written by this, from the save pill in the
     *  top bar. Null = a plain screen whose changes apply right away. */
    onSave: (() -> Unit)? = null,
    /** Throws the draft away, from the × next to the save pill; null = no ×. */
    onDiscard: (() -> Unit)? = null,
    /** Whether the draft differs from what's saved - enables Save and makes leaving ask first. */
    dirty: Boolean = false,
    /** Stays on top while the content below scrolls, e.g. a live preview of what is edited. */
    header: (@Composable () -> Unit)? = null,
    /** False = the content fills the page and scrolls by itself, e.g. a card stack. */
    scrollable: Boolean = true,
    content: @Composable ColumnScope.() -> Unit
) {
    // Every way out (back gesture, the arrow) goes through this: with unsaved changes
    // it asks Save / Discard / Keep editing first, otherwise it just leaves.
    var pendingLeave by remember { mutableStateOf<(() -> Unit)?>(null) }
    val guardLeave: (() -> Unit) -> Unit = { leave -> if (onSave != null && dirty) pendingLeave = leave else leave() }
    androidx.activity.compose.BackHandler(enabled = onSave != null && dirty) { pendingLeave = onBack }
    // The sections on the left (wide tablets) ask through this before they leave the page.
    val unsaved by androidx.compose.runtime.rememberUpdatedState(onSave != null && dirty)
    androidx.compose.runtime.DisposableEffect(Unit) {
        val guard: ((() -> Unit)) -> Unit = { leave -> if (unsaved) pendingLeave = leave else leave() }
        SettingsLeaveGuard.current = guard
        onDispose { if (SettingsLeaveGuard.current === guard) SettingsLeaveGuard.current = null }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                windowInsets = settingsTopBarInsets(),
                title = { Text(title, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis) },
                navigationIcon = {
                    IconButton(onClick = { guardLeave(onBack) }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = androidx.compose.ui.res.stringResource(com.bisc.freiraum.R.string.settings_back))
                    }
                },
                actions = { if (onSave == null) SettingsSearchAction(navController) else SavePill(dirty, onSave, onDiscard) }
            )
        }
    ) { padding ->
        if (!scrollable) {
            Column(modifier = Modifier.padding(padding).consumeWindowInsets(padding).fillMaxSize().imePadding().padding(vertical = 8.dp), content = content)
            return@Scaffold
        }
        val scroll = rememberScrollState()
        // Scrolled away from the top: a fixed preview steps back to a smaller size.
        val compact by remember { androidx.compose.runtime.derivedStateOf { scroll.value > 40 } }
        Box(modifier = Modifier.padding(padding).consumeWindowInsets(padding).fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            Column(modifier = Modifier.widthIn(max = com.bisc.freiraum.ui.MaxContentWidth).fillMaxWidth()) {
                if (header != null) {
                    androidx.compose.runtime.CompositionLocalProvider(LocalHeaderCompact provides compact) {
                        Box(modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 4.dp)) { header() }
                    }
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .imePadding()
                        // Under a fixed preview the page slides away softly instead of being cut.
                        .then(if (header != null) Modifier.fadeWhenMoreAbove(scroll) else Modifier)
                        .verticalScroll(scroll)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(24.dp),
                    content = content
                )
            }
        }
    }

    pendingLeave?.let { leave ->
        UnsavedChangesDialog(
            onSave = { pendingLeave = null; onSave?.invoke(); leave() },
            onDiscard = { pendingLeave = null; leave() },
            onKeepEditing = { pendingLeave = null }
        )
    }
}

/** The editor's state as a traffic light in the top bar: a green tick while everything is stored,
 *  an orange "Save" (and a × that throws the changes away) once something changed. */
@Composable
internal fun SavePill(dirty: Boolean, onSave: () -> Unit, onDiscard: (() -> Unit)?) {
    val green = STATE_GREEN
    val orange = Color(0xFFFFA726)
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(end = 8.dp)) {
        androidx.compose.animation.AnimatedContent(targetState = dirty, label = "save") { open ->
            if (!open) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(androidx.compose.foundation.shape.CircleShape)
                        .background(green.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(androidx.compose.material.icons.Icons.Filled.Check, contentDescription = stringResource(R.string.settings_all_saved), tint = green, modifier = Modifier.size(22.dp))
                }
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (onDiscard != null) {
                        IconButton(onClick = onDiscard) {
                            Icon(androidx.compose.material.icons.Icons.Filled.Close, contentDescription = stringResource(R.string.settings_unsaved_discard))
                        }
                    }
                    Row(
                        modifier = Modifier
                            .height(40.dp)
                            .clip(androidx.compose.foundation.shape.CircleShape)
                            .background(orange)
                            .clickable(onClick = onSave)
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(Modifier.size(8.dp).clip(androidx.compose.foundation.shape.CircleShape).background(Color(0xFF3E2200)))
                        Text(stringResource(R.string.settings_save), color = Color(0xFF3E2200), style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

/** Asked when leaving an editor with unsaved changes. */
@Composable
internal fun UnsavedChangesDialog(onSave: () -> Unit, onDiscard: () -> Unit, onKeepEditing: () -> Unit) {
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onKeepEditing,
        title = { Text(stringResource(R.string.settings_unsaved_title)) },
        text = { Text(stringResource(R.string.settings_unsaved_message)) },
        confirmButton = { TextButton(onClick = onSave) { Text(stringResource(R.string.settings_save)) } },
        dismissButton = {
            Row {
                TextButton(onClick = onDiscard) { Text(stringResource(R.string.settings_unsaved_discard)) }
                TextButton(onClick = onKeepEditing) { Text(stringResource(R.string.settings_unsaved_keep_editing)) }
            }
        }
    )
}

/** A working copy of [saved] for an editor screen: starts as (and resets to) the saved value
 *  whenever that changes, e.g. right after saving. */
@Composable
fun <T> rememberDraft(saved: T): androidx.compose.runtime.MutableState<T> = remember(saved) { mutableStateOf(saved) }
