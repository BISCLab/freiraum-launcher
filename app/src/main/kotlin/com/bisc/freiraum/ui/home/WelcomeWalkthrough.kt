package com.bisc.freiraum.ui.home

import androidx.core.content.edit
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Pinch
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.RoundedCorner
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.HorizontalRule
import androidx.compose.material.icons.filled.ViewModule
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.IconButton
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import com.bisc.freiraum.ui.theme.SettingsThemeMode
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Folder
import androidx.compose.ui.geometry.Offset
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.MoneyOff
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.foundation.Image
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.width
import androidx.compose.ui.platform.LocalContext
import com.bisc.freiraum.ui.settings.LanguageFlag
import com.bisc.freiraum.ui.settings.LanguageSheet
import com.bisc.freiraum.ui.settings.languageName
import com.bisc.freiraum.ui.theme.LocalSettingsThemeMode
import com.bisc.freiraum.ui.theme.settingsDark
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.AdsClick
import androidx.compose.material.icons.filled.Swipe
import androidx.compose.material.icons.filled.SwipeUp
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.ViewCarousel
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material.icons.automirrored.filled.Label
import androidx.compose.material.icons.automirrored.filled.Shortcut
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Accessibility
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.bisc.freiraum.R
import com.bisc.freiraum.ui.MaxContentWidth
import com.bisc.freiraum.ui.settings.SettingsViewModel
import kotlinx.coroutines.launch

private enum class WelcomeStep { HELLO, BASICS, APPS, IDEA, PAGES, KINDS, GESTURES, ELEMENTS, WIDGETS, LOOK, SEARCH, READY }

/** The first-start tour, a short introduction: the welcome, the few settings that matter first,
 *  the standard apps, then one idea a page, from the pages to the search. Everything else is set
 *  in the settings. From the standard apps on it can be skipped; shown once. Freiraum's own look
 *  (Modern) follows the tour's light or dark mode. */
@Composable
fun WelcomeWalkthrough(
    onDone: () -> Unit,
    settingsViewModel: SettingsViewModel = hiltViewModel(),
    onboarding: OnboardingViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val steps = WelcomeStep.entries
    val tourPrefs = remember { context.getSharedPreferences("welcome_tour", android.content.Context.MODE_PRIVATE) }
    val pagerState = rememberPagerState(initialPage = tourPrefs.getInt("step", 0).coerceIn(0, steps.lastIndex)) { steps.size }
    LaunchedEffect(pagerState.currentPage) { tourPrefs.edit { putInt("step", pagerState.currentPage) } }
    val scope = rememberCoroutineScope()
    val dark = settingsDark(LocalSettingsThemeMode.current, isSystemInDarkTheme())
    // Modern in the tour's mode, also when it is switched.
    LaunchedEffect(dark) { onboarding.followMode(dark) }
    fun next() = scope.launch { pagerState.animateScrollToPage((pagerState.currentPage + 1).coerceAtMost(steps.lastIndex)) }
    fun back() = scope.launch { pagerState.animateScrollToPage((pagerState.currentPage - 1).coerceAtLeast(0)) }
    androidx.activity.compose.BackHandler(enabled = pagerState.currentPage > 0) { back() }

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        val heroShown = (1f - (pagerState.currentPage + pagerState.currentPageOffsetFraction)).coerceIn(0f, 1f)
        if (heroShown > 0f) HeroBackground(Modifier.fillMaxSize().graphicsLayer { alpha = heroShown })
        Box(modifier = Modifier.fillMaxSize().safeDrawingPadding(), contentAlignment = Alignment.TopCenter) {
            Column(modifier = Modifier.widthIn(max = MaxContentWidth).fillMaxSize()) {
                val step = steps.getOrElse(pagerState.currentPage) { steps.last() }
                // Skipping starts with the standard apps: the first settings are worth the moment.
                Row(
                    modifier = Modifier.fillMaxWidth().height(48.dp).padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Spacer(Modifier.weight(1f))
                    if (step.ordinal >= WelcomeStep.APPS.ordinal && step != WelcomeStep.READY) {
                        TextButton(onClick = onDone) { Text(stringResource(R.string.welcome_skip)) }
                    }
                }
                HorizontalPager(state = pagerState, modifier = Modifier.weight(1f).fillMaxWidth()) { index ->
                    when (steps[index]) {
                        WelcomeStep.HELLO -> HelloPage(onStart = { next() })
                        WelcomeStep.BASICS -> TourPage(Icons.Filled.Tune, R.string.tour_basics_title, R.string.tour_basics_text) {
                            BasicsCard(settingsViewModel, dark)
                        }
                        WelcomeStep.APPS -> TourPage(Icons.Filled.Apps, R.string.tour_apps_title, R.string.tour_apps_text) {
                            StandardAppsCard(settingsViewModel)
                        }
                        WelcomeStep.IDEA -> TourPage(Icons.Filled.Brush, R.string.tour_idea_title, R.string.tour_idea_text) {
                            InfoList(
                                Info(Icons.Filled.Palette, R.string.tour_idea_creative, R.string.tour_idea_creative_text),
                                Info(Icons.Filled.Lock, R.string.tour_idea_safe, R.string.tour_idea_safe_text),
                                Info(Icons.Filled.MoneyOff, R.string.tour_idea_free, R.string.tour_idea_free_text)
                            )
                        }
                        WelcomeStep.PAGES -> TourPage(Icons.Filled.GridView, R.string.tour_pages_title, R.string.tour_pages_text) {
                            PageCross()
                            SettingsHint(R.string.tour_pages_where)
                        }
                        WelcomeStep.KINDS -> TourPage(Icons.Filled.ViewCarousel, R.string.tour_kinds_title, R.string.tour_kinds_text) {
                            PageKinds()
                        }
                        WelcomeStep.GESTURES -> TourPage(Icons.Filled.Swipe, R.string.tour_gestures_title, R.string.tour_gestures_text) {
                            InfoList(
                                Info(Icons.Filled.Swipe, R.string.tour_gesture_swipe, R.string.tour_gesture_swipe_text),
                                Info(Icons.Filled.AdsClick, R.string.settings_gesture_double_tap, R.string.tour_gesture_double_text),
                                Info(Icons.Filled.TouchApp, R.string.settings_gesture_long_press, R.string.tour_gesture_long_text),
                                Info(Icons.Filled.SwipeUp, R.string.tour_gesture_two, R.string.tour_gesture_two_text),
                                Info(Icons.Filled.Pinch, R.string.settings_gesture_pinch_in, R.string.tour_gesture_pinch_text)
                            )
                            SettingsHint(R.string.tour_gestures_where)
                        }
                        WelcomeStep.ELEMENTS -> TourPage(Icons.Filled.Apps, R.string.tour_elements_title, R.string.tour_elements_text) {
                            ChipGrid(
                                Icons.Filled.Apps to R.string.welcome_element_apps,
                                Icons.Filled.Folder to R.string.welcome_element_folders,
                                Icons.Filled.Place to R.string.welcome_element_places,
                                Icons.Filled.Language to R.string.welcome_element_links,
                                Icons.Filled.Person to R.string.welcome_element_contacts,
                                Icons.Filled.Bolt to R.string.welcome_element_actions,
                                Icons.AutoMirrored.Filled.Label to R.string.settings_pages_categories,
                                Icons.Filled.Widgets to R.string.tour_element_widgets
                            )
                            SettingsHint(R.string.tour_elements_where)
                        }
                        WelcomeStep.WIDGETS -> TourPage(Icons.Filled.Widgets, R.string.tour_widgets_title, R.string.tour_widgets_text) {
                            ChipGrid(
                                Icons.Filled.Schedule to R.string.picker_widget_clock,
                                Icons.Filled.EditNote to R.string.picker_widget_notes,
                                Icons.Filled.MusicNote to R.string.picker_widget_music,
                                Icons.Filled.Cloud to R.string.picker_widget_weather,
                                Icons.AutoMirrored.Filled.Label to R.string.settings_pages_categories,
                                Icons.Filled.ViewModule to R.string.settings_rows_add_element_box,
                                Icons.Filled.HorizontalRule to R.string.picker_widget_spacer,
                                Icons.Filled.Extension to R.string.source_widgets_entry
                            )
                            SettingsHint(R.string.tour_widgets_where)
                            SettingsHint(R.string.tour_widgets_data, first = false)
                        }
                        WelcomeStep.LOOK -> TourPage(Icons.Filled.Palette, R.string.tour_look_title, R.string.tour_look_text) {
                            ChipGrid(
                                Icons.Filled.Style to R.string.tour_look_designs,
                                Icons.Filled.Palette to R.string.tour_look_colors,
                                Icons.Filled.RoundedCorner to R.string.tour_look_shapes,
                                Icons.Filled.AutoAwesome to R.string.tour_look_effects,
                                Icons.Filled.Wallpaper to R.string.tour_look_background,
                                Icons.Filled.TextFields to R.string.tour_look_font
                            )
                            SettingsHint(R.string.tour_look_where)
                        }
                        WelcomeStep.SEARCH -> TourPage(Icons.Filled.Search, R.string.tour_search_title, R.string.tour_search_text) {
                            ChipGrid(
                                Icons.Filled.Apps to R.string.search_filter_apps,
                                Icons.Filled.Folder to R.string.search_filter_folders,
                                Icons.Filled.Person to R.string.search_filter_contacts,
                                Icons.Filled.Place to R.string.search_section_places,
                                Icons.Filled.Language to R.string.search_filter_websites,
                                Icons.AutoMirrored.Filled.Label to R.string.settings_search_include_labels,
                                Icons.Filled.Widgets to R.string.search_filter_widgets,
                                Icons.Filled.Bolt to R.string.search_filter_actions,
                                Icons.AutoMirrored.Filled.Shortcut to R.string.search_filter_shortcuts,
                                Icons.Filled.Settings to R.string.tour_search_settings,
                                Icons.Filled.Public to R.string.search_filter_web,
                                Icons.Filled.AutoAwesome to R.string.search_filter_ai
                            )
                            SettingsHint(R.string.tour_search_where)
                        }
                        WelcomeStep.READY -> TourPage(Icons.Filled.Check, R.string.tour_ready_title, R.string.tour_ready_text) {
                            InfoList(
                                Info(Icons.Filled.Key, R.string.tour_ready_yours, R.string.tour_ready_yours_text),
                                Info(Icons.Filled.Tune, R.string.tour_ready_settings, R.string.tour_ready_settings_text),
                                Info(Icons.Filled.Lightbulb, R.string.tour_ready_tips, R.string.tour_ready_tips_text, tint = com.bisc.freiraum.ui.settings.TIP_YELLOW),
                                Info(Icons.Filled.BugReport, R.string.tour_ready_bugs, R.string.tour_ready_bugs_text)
                            )
                        }
                    }
                }
                if (step != WelcomeStep.HELLO) Row(
                    modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 24.dp, top = 14.dp, bottom = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { back() }) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.settings_back),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.weight(1f).padding(start = 8.dp, end = 20.dp)) {
                        // The welcome itself is not a step to count.
                        (1 until steps.size).forEach { i ->
                            val reached by androidx.compose.animation.animateColorAsState(
                                if (i <= pagerState.currentPage) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                label = "step"
                            )
                            Box(modifier = Modifier.weight(1f).height(4.dp).clip(CircleShape).background(reached))
                        }
                    }
                    if (pagerState.currentPage < steps.lastIndex) {
                        Button(onClick = { next() }) { Text(stringResource(R.string.welcome_next)) }
                    } else {
                        Button(onClick = onDone) { Text(stringResource(R.string.welcome_done)) }
                    }
                }
            }
        }
    }
}

/** The logo, the name written by hand, and the way in. Nothing else. */
@Composable
private fun HelloPage(onStart: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 32.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Spacer(Modifier.weight(1f))
        Image(painterResource(R.drawable.ic_launcher_foreground), contentDescription = null, modifier = Modifier.size(150.dp))
        val greeting = stringResource(R.string.welcome_hello_title)
        // Screen readers say the whole greeting.
        var written by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
        Column(
            Modifier.widthIn(max = 420.dp).fillMaxWidth().clearAndSetSemantics { contentDescription = greeting; heading() },
            horizontalAlignment = Alignment.End
        ) {
            FreiraumScript(Color.White, Modifier.fillMaxWidth(), onWritten = { written = true })
            LauncherScript(Color.White, shown = written, modifier = Modifier.fillMaxWidth(LAUNCHER_SHARE))
        }
        Spacer(Modifier.weight(1f))
        Button(
            onClick = onStart,
            colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color(0xFF0758F5)),
            modifier = Modifier.fillMaxWidth().height(58.dp)
        ) {
            Text(stringResource(R.string.tour_start), style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.width(8.dp))
            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.height(24.dp))
    }
}

/** The launcher's blue, deepening towards the bottom. */
@Composable
private fun HeroBackground(modifier: Modifier) {
    androidx.compose.foundation.Canvas(modifier) {
        drawRect(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(Color(0xFF1A6BFF), Color(0xFF0758F5), Color(0xFF0236A8))))
    }
}

/** Light or dark, the language, the accessibility mode and the tips: changed at once. */
@Composable
private fun BasicsCard(viewModel: SettingsViewModel, dark: Boolean) {
    val context = LocalContext.current
    val mode = LocalSettingsThemeMode.current
    val accessible by viewModel.accessibilityMode.collectAsState()
    val tips by viewModel.showSettingsTips.collectAsState()
    var language by remember { mutableStateOf(com.bisc.freiraum.util.AppLanguage.current(context)) }
    var picking by remember { mutableStateOf(false) }
    com.bisc.freiraum.ui.settings.SettingsPreferenceGroup {
        com.bisc.freiraum.ui.settings.SettingsChoiceRow(
            title = stringResource(R.string.tour_color_mode),
            options = listOf(
                SettingsThemeMode.LIGHT to stringResource(R.string.settings_theme_light),
                SettingsThemeMode.DARK to stringResource(R.string.settings_theme_dark),
                SettingsThemeMode.SYSTEM to stringResource(R.string.settings_theme_system)
            ),
            // Following the launcher's design counts as what it shows right now.
            selected = if (mode == SettingsThemeMode.LAUNCHER) (if (dark) SettingsThemeMode.DARK else SettingsThemeMode.LIGHT) else mode,
            onSelect = viewModel::setSettingsThemeMode
        )
        com.bisc.freiraum.ui.settings.SettingsPreference(
            icon = null,
            leading = { LanguageFlag(language, 24.dp) },
            title = stringResource(R.string.settings_language_label),
            summary = languageName(language),
            onClick = { picking = true },
            trailing = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null) }
        )
        com.bisc.freiraum.ui.settings.DraftSwitchRow(
            stringResource(R.string.settings_accessibility_mode), accessible, viewModel::setAccessibilityMode,
            summary = stringResource(R.string.tour_accessible_summary), icon = Icons.Filled.Accessibility
        )
        com.bisc.freiraum.ui.settings.DraftSwitchRow(
            stringResource(R.string.settings_tips_show), tips, viewModel::setShowSettingsTips,
            summary = stringResource(R.string.tour_tips_summary),
            leading = { com.bisc.freiraum.ui.settings.TipBulb(open = false, size = 24.dp) }
        )
    }
    if (picking) LanguageSheet(selected = language, onPicked = { picking = false; language = it }, onDismiss = { picking = false })
}

/** Freiraum as the home screen, the browser and the maps app. */
@Composable
private fun StandardAppsCard(viewModel: SettingsViewModel) {
    val context = LocalContext.current
    var isDefault by remember { mutableStateOf(com.bisc.freiraum.util.DefaultLauncherUtil.isDefaultLauncher(context)) }
    val ask = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult()) {
        isDefault = com.bisc.freiraum.util.DefaultLauncherUtil.isDefaultLauncher(context)
    }
    androidx.lifecycle.compose.LifecycleResumeEffect(Unit) {
        isDefault = com.bisc.freiraum.util.DefaultLauncherUtil.isDefaultLauncher(context)
        onPauseOrDispose { }
    }
    val browser by viewModel.searchBrowserApp.collectAsState()
    val maps by viewModel.searchMapsApp.collectAsState()
    com.bisc.freiraum.ui.settings.SettingsPreferenceGroup {
        com.bisc.freiraum.ui.settings.SettingsPreference(
            icon = Icons.Filled.Home,
            title = stringResource(R.string.tour_apps_home),
            summary = stringResource(if (isDefault) R.string.welcome_launcher_done else R.string.tour_apps_home_off),
            onClick = if (isDefault) null else ({ runCatching { ask.launch(launcherRequest(context)) } }),
            trailing = {
                if (isDefault) Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                else Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
            }
        )
        com.bisc.freiraum.ui.settings.OpenWithRow(
            com.bisc.freiraum.ui.settings.browserSort(), browser, isDefault = true, defaultApp = null,
            onChange = viewModel::setSearchBrowserApp, title = stringResource(R.string.settings_search_browser_title)
        )
        com.bisc.freiraum.ui.settings.OpenWithRow(
            com.bisc.freiraum.ui.settings.mapsSort(), maps, isDefault = true, defaultApp = null,
            onChange = viewModel::setSearchMapsApp, title = stringResource(R.string.settings_search_maps_title)
        )
    }
}

/** One page of the tour: its symbol, a title, one or two short sentences, and what it shows. */
@Composable
private fun TourPage(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    titleRes: Int,
    textRes: Int,
    content: @Composable () -> Unit
) {
    // Made to fit; only very large text or a small window scrolls.
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 24.dp, end = 24.dp, top = 4.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        StepBadge(icon)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                stringResource(titleRes),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold
            )
            Text(
                stringResource(textRes),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.height(4.dp))
        content()
    }
}

/** The page's symbol on a soft tile of the accent. */
@Composable
private fun StepBadge(icon: androidx.compose.ui.graphics.vector.ImageVector) {
    Box(
        Modifier.size(52.dp).clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
        contentAlignment = Alignment.Center
    ) { Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(26.dp)) }
}

private class Info(val icon: androidx.compose.ui.graphics.vector.ImageVector, val title: Int, val text: Int, val tint: Color? = null)

/** A few points on one card, each with its symbol, a name and one short line. */
@Composable
private fun InfoList(vararg items: Info) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(MaterialTheme.colorScheme.surfaceContainer)) {
        items.forEachIndexed { i, item ->
            if (i > 0) Box(Modifier.fillMaxWidth().padding(start = 72.dp).height(1.dp).background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)))
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                val tint = item.tint ?: MaterialTheme.colorScheme.primary
                Box(Modifier.size(40.dp).clip(CircleShape).background(tint.copy(alpha = 0.14f)), contentAlignment = Alignment.Center) {
                    Icon(item.icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
                }
                Column(Modifier.padding(start = 16.dp).weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(stringResource(item.title), style = MaterialTheme.typography.titleMedium)
                    Text(stringResource(item.text), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

/** Names with their symbols, two side by side, all of one size. */
@Composable
private fun ChipGrid(vararg items: Pair<androidx.compose.ui.graphics.vector.ImageVector, Int>) {
    val names = items.map { stringResource(it.second) }
    androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxWidth()) {
        val style = fittingStyle(names, MaterialTheme.typography.titleSmall, (maxWidth - 10.dp) / 2 - 14.dp * 2 - 22.dp - 12.dp)
        com.bisc.freiraum.ui.EqualGrid(count = items.size, columns = 2, gap = 10.dp) { index ->
            Row(
                Modifier.clip(RoundedCornerShape(18.dp)).background(MaterialTheme.colorScheme.surfaceContainer).padding(horizontal = 14.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(items[index].first, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
                Text(names[index], style = style, maxLines = 1, softWrap = false, modifier = Modifier.padding(start = 12.dp))
            }
        }
    }
}

/** [style] in one size for all [names], small enough for the longest to stay on one line of [width]. */
@Composable
private fun fittingStyle(names: List<String>, style: androidx.compose.ui.text.TextStyle, width: androidx.compose.ui.unit.Dp): androidx.compose.ui.text.TextStyle {
    val measurer = androidx.compose.ui.text.rememberTextMeasurer()
    val room = with(androidx.compose.ui.platform.LocalDensity.current) { width.toPx() }
    val longest = names.maxOf { measurer.measure(it, style, softWrap = false).size.width }
    if (longest <= room) return style
    return style.copy(fontSize = style.fontSize * (room / longest * 0.98f).coerceAtLeast(0.7f), letterSpacing = 0.sp)
}

/** Where to find it in the settings: a soft yellow card with the tip bulb in its corner. */
@Composable
private fun SettingsHint(textRes: Int, first: Boolean = true) {
    Row(
        Modifier
            .padding(top = if (first) 16.dp else 0.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(com.bisc.freiraum.ui.settings.TIP_YELLOW.copy(alpha = 0.18f))
            .padding(start = 16.dp, end = 12.dp, top = 12.dp, bottom = 14.dp),
        verticalAlignment = Alignment.Top
    ) {
        Text(
            stringResource(textRes),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f).padding(top = 2.dp, end = 12.dp)
        )
        com.bisc.freiraum.ui.settings.TipBulb(open = false, size = 24.dp)
    }
}

/** The start screen in the middle, pages around it on all four sides. */
@Composable
private fun PageCross() {
    val accent = MaterialTheme.colorScheme.primary
    @Composable
    fun Cell(icon: androidx.compose.ui.graphics.vector.ImageVector?, home: Boolean = false) {
        Box(Modifier.size(width = 64.dp, height = 104.dp), contentAlignment = Alignment.Center) {
            if (icon != null) Box(
                Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (home) accent else MaterialTheme.colorScheme.surfaceContainerHigh)
                    .then(if (home) Modifier else Modifier.border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))),
                contentAlignment = Alignment.Center
            ) { Icon(icon, contentDescription = null, tint = if (home) Color.White else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(24.dp)) }
        }
    }
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { Cell(null); Cell(Icons.AutoMirrored.Filled.Label); Cell(null) }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { Cell(Icons.Filled.Widgets); Cell(Icons.Filled.Home, home = true); Cell(Icons.Filled.Search) }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { Cell(null); Cell(Icons.Filled.Apps); Cell(null) }
    }
}

/** Every kind of page as a small sketch with its name and a few words. */
@Composable
private fun PageKinds() {
    val kinds = listOf(
        Triple(ScreenSketchKind.HOME, R.string.settings_pages_home, R.string.tour_kind_home),
        Triple(ScreenSketchKind.WIDGETS, R.string.pages_kind_widgets, R.string.tour_kind_widgets),
        Triple(ScreenSketchKind.APP_LIST, R.string.settings_pages_app_overview, R.string.tour_kind_app_list),
        Triple(ScreenSketchKind.APP_GRID, R.string.settings_pages_app_grid, R.string.tour_kind_app_grid),
        Triple(ScreenSketchKind.CATEGORIES, R.string.settings_pages_categories, R.string.tour_kind_categories),
        Triple(ScreenSketchKind.SEARCH, R.string.settings_pages_search, R.string.tour_kind_search)
    )
    val gap = 10.dp
    val pad = 10.dp
    val names = kinds.map { stringResource(it.second) }
    androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxWidth()) {
        val nameStyle = fittingStyle(names, MaterialTheme.typography.titleSmall, (maxWidth - gap) / 2 - pad * 3 - SKETCH_WIDTH)
        com.bisc.freiraum.ui.EqualGrid(count = kinds.size, columns = 2, gap = gap) { index ->
            Row(
                Modifier.clip(RoundedCornerShape(20.dp)).background(MaterialTheme.colorScheme.surfaceContainer).padding(horizontal = pad, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ScreenSketch(kinds[index].first)
                Column(Modifier.padding(start = pad), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(names[index], style = nameStyle, maxLines = 1, softWrap = false)
                    Text(stringResource(kinds[index].third), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

private val SKETCH_WIDTH = 36.dp

private fun launcherRequest(context: android.content.Context): android.content.Intent =
    com.bisc.freiraum.util.DefaultLauncherUtil.createRoleRequestIntent(context) ?: com.bisc.freiraum.util.DefaultLauncherUtil.fallbackSettingsIntent()

private enum class ScreenSketchKind { HOME, WIDGETS, APP_LIST, APP_GRID, CATEGORIES, SEARCH }

/** A phone in small with the rough shape of a page kind on it. */
@Composable
private fun ScreenSketch(kind: ScreenSketchKind) {
    val ink = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.22f)
    val accent = MaterialTheme.colorScheme.primary
    val frame = MaterialTheme.colorScheme.outline
    androidx.compose.foundation.Canvas(Modifier.size(SKETCH_WIDTH, 64.dp)) {
        val u = size.width / 54f
        fun box(x: Float, y: Float, w: Float, h: Float, color: Color = ink, r: Float = 3f) = drawRoundRect(
            color, topLeft = Offset(x * u, y * u), size = androidx.compose.ui.geometry.Size(w * u, h * u),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(r * u)
        )
        fun dot(x: Float, y: Float, d: Float = 7f, color: Color = ink) = drawCircle(color, radius = d / 2 * u, center = Offset(x * u, y * u))
        drawRoundRect(frame, size = size, cornerRadius = androidx.compose.ui.geometry.CornerRadius(10f * u), style = androidx.compose.ui.graphics.drawscope.Stroke(1.5f * u))
        when (kind) {
            ScreenSketchKind.HOME -> {
                box(18f, 4f, 18f, 3f, ink, 1.5f)                 // the Panel's handle
                box(7f, 14f, 22f, 6f, accent, 2f)                // clock
                box(7f, 26f, 40f, 22f)                           // widget
                for (i in 0..3) dot(12f + i * 10f, 58f)
                box(5f, 80f, 44f, 11f, ink, 5f)                  // Dock
            }
            ScreenSketchKind.WIDGETS -> {
                box(7f, 10f, 40f, 24f, accent.copy(alpha = 0.5f))
                box(7f, 40f, 19f, 19f); box(28f, 40f, 19f, 19f)
                for (i in 0..3) dot(12f + i * 10f, 70f)
            }
            ScreenSketchKind.APP_LIST -> {
                for (i in 0..6) { dot(11f, 12f + i * 11f, 6f); box(17f, 10f + i * 11f, 24f, 4f, ink, 2f) }
                for (i in 0..8) box(47f, 10f + i * 8.5f, 3f, 3f, accent, 1.5f)
            }
            ScreenSketchKind.APP_GRID -> {
                box(7f, 8f, 40f, 8f, ink, 4f)
                for (r in 0..4) for (c in 0..3) dot(12f + c * 10f, 26f + r * 13f, 7f, if (r == 0 && c == 0) accent else ink)
            }
            ScreenSketchKind.CATEGORIES -> {
                box(7f, 8f, 40f, 30f, accent.copy(alpha = 0.5f), 4f)
                for (i in 0..2) for (c in 0..3) dot(12f + c * 10f, 46f + i * 11f, 6f)
                for (i in 0..3) box(7f + i * 11f, 82f, 8f, 6f, if (i == 0) accent else ink, 3f)
            }
            ScreenSketchKind.SEARCH -> {
                box(7f, 8f, 40f, 9f, accent, 4.5f)
                for (i in 0..4) { box(7f, 24f + i * 12f, 40f, 8f, ink, 3f) }
            }
        }
    }
}
