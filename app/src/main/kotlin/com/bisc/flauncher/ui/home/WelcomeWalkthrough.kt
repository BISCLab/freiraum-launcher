package com.bisc.flauncher.ui.home

import androidx.core.content.edit
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Folder
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.unit.sp
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.foundation.Image
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import com.bisc.flauncher.ui.settings.ChoiceDialog
import com.bisc.flauncher.ui.settings.DesignsViewModel
import com.bisc.flauncher.ui.settings.PartCornersViewModel
import com.bisc.flauncher.ui.settings.ShapeEditor
import com.bisc.flauncher.ui.theme.LocalSettingsThemeMode
import com.bisc.flauncher.ui.theme.settingsDark
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Swipe
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.ViewCarousel
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material.icons.automirrored.filled.Label
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Accessibility
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.bisc.flauncher.R
import com.bisc.flauncher.ui.MaxContentWidth
import com.bisc.flauncher.ui.settings.PermissionGroups
import com.bisc.flauncher.ui.settings.SettingsViewModel
import kotlinx.coroutines.launch

private enum class WelcomeStep { HELLO, LAUNCHER, SCREENS, PAGES, GESTURES, LOOK, DESIGNS, ELEMENTS, WIDGETS, SEARCH, PERMISSIONS, HELP, BUGS }

/** The first-start tour: welcome with light or dark, the accessibility mode, the language and a quick
 *  setup; then one topic a step: the default launcher, the kinds of pages, the page cross, gestures,
 *  shape, designs, elements, widgets, search and browser, permissions, help and tips, reporting a bug. Freiraum's own look (Modern)
 *  is set in the tour's mode. Skippable at any point; shown once. */
@Composable
fun WelcomeWalkthrough(
    onDone: () -> Unit,
    settingsViewModel: SettingsViewModel = hiltViewModel(),
    onboarding: OnboardingViewModel = hiltViewModel(),
    designsViewModel: DesignsViewModel = hiltViewModel(),
    cornersViewModel: PartCornersViewModel = hiltViewModel(),
    homeViewModel: HomeViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val steps = WelcomeStep.entries
    val tourPrefs = remember { context.getSharedPreferences("welcome_tour", android.content.Context.MODE_PRIVATE) }
    val pagerState = rememberPagerState(initialPage = tourPrefs.getInt("step", 0).coerceIn(0, steps.lastIndex)) { steps.size }
    LaunchedEffect(pagerState.currentPage) { tourPrefs.edit { putInt("step", pagerState.currentPage) } }
    val scope = rememberCoroutineScope()
    val accessible by settingsViewModel.accessibilityMode.collectAsState()
    // After the quick setup: make Freiraum the home screen, then go.
    val askLauncher = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult()) { onDone() }
    val dark = settingsDark(LocalSettingsThemeMode.current, isSystemInDarkTheme())
    // Modern in the tour's mode, also when it is switched.
    LaunchedEffect(dark) { onboarding.followMode(dark) }

    // What the shape step shows in its phone: the design and the corners in use.
    val designs by designsViewModel.designs.collectAsState()
    val activeDesignId by designsViewModel.activeId.collectAsState()
    val activeDesign = designs.firstOrNull { it.id == activeDesignId }
    val corners by cornersViewModel.corners.collectAsState()
    LaunchedEffect(activeDesignId) { cornersViewModel.loadCorners() }
    val phone: @Composable () -> Unit = {
        LivePhone(activeDesign, dark, corners)
    }

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        val heroShown = (1f - (pagerState.currentPage + pagerState.currentPageOffsetFraction)).coerceIn(0f, 1f)
        if (heroShown > 0f) HeroBackground(Modifier.fillMaxSize().graphicsLayer { alpha = heroShown })
        Box(modifier = Modifier.fillMaxSize().safeDrawingPadding(), contentAlignment = Alignment.TopCenter) {
            Column(modifier = Modifier.widthIn(max = MaxContentWidth).fillMaxSize()) {
                val step = steps.getOrElse(pagerState.currentPage) { steps.last() }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp).height(52.dp).padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // The welcome has its mode and language next to the logo instead.
                    if (step != WelcomeStep.HELLO) {
                        Spacer(Modifier.weight(1f))
                        TextButton(onClick = onDone) { Text(stringResource(R.string.welcome_skip)) }
                    }
                }
                HorizontalPager(state = pagerState, modifier = Modifier.weight(1f).fillMaxWidth()) { index ->
                    when (steps[index]) {
                        WelcomeStep.HELLO -> HelloPage(
                            onQuick = { onboarding.quickSetup(dark) { if (com.bisc.flauncher.util.DefaultLauncherUtil.isDefaultLauncher(context)) onDone() else askLauncher.launch(launcherRequest(context)) } },
                            onOwn = { scope.launch { pagerState.animateScrollToPage(1) } },
                            accessible = accessible,
                            onAccessible = settingsViewModel::setAccessibilityMode,
                            dark = dark,
                            onDark = { onboarding.setTourDark(!dark) }
                        )
                        WelcomeStep.LAUNCHER -> WelcomePage(Icons.Filled.Home, R.string.welcome_launcher_title, R.string.welcome_launcher_text) {
                            LauncherChoice()
                        }
                        WelcomeStep.SCREENS -> WelcomePage(Icons.Filled.ViewCarousel, R.string.welcome_screens_title, R.string.welcome_screens_text) {
                            ScreensOverview()
                        }
                        WelcomeStep.PAGES -> WelcomePage(Icons.Filled.GridView, R.string.welcome_pages_title, R.string.welcome_pages_text) {
                            val endlessX by homeViewModel.carouselEndless.collectAsState()
                            val endlessY by homeViewModel.carouselEndlessVertical.collectAsState()
                            // The real cross: + adds a page, Edit moves or removes one. A tap on a page stays here.
                            com.bisc.flauncher.ui.settings.PageMapEditor(homeViewModel, onOpenPage = {}, endlessX = endlessX, endlessY = endlessY)
                        }
                        WelcomeStep.GESTURES -> WelcomePage(Icons.Filled.Swipe, R.string.welcome_gestures_title, R.string.welcome_gestures_text) {
                            com.bisc.flauncher.ui.settings.EditableGestureList(settingsViewModel, previewCaption = stringResource(R.string.gesture_preview_caption))
                        }
                        WelcomeStep.LOOK -> LookPage(R.string.welcome_look_title, R.string.welcome_look_text, phone) {
                            ShapeChoice(cornersViewModel)
                        }
                        WelcomeStep.DESIGNS -> WelcomePage(Icons.Filled.Palette, R.string.welcome_designs_title, R.string.welcome_designs_text) {
                            Roadmap(
                                Icons.Filled.Public to R.string.welcome_road_website,
                                Icons.Filled.Download to R.string.welcome_road_download,
                                Icons.Filled.Palette to R.string.welcome_road_style
                            )
                            Spacer(Modifier.height(8.dp))
                            Button(onClick = { com.bisc.flauncher.ui.settings.openExtensionsPage(context) }) {
                                Text(stringResource(R.string.welcome_looks_open))
                            }
                        }
                        WelcomeStep.ELEMENTS -> WelcomePage(Icons.Filled.Apps, R.string.welcome_elements_title, R.string.welcome_elements_text) {
                            ElementsOverview()
                            RoadmapTitle(R.string.welcome_road_where_set)
                            Roadmap(
                                Icons.Filled.Settings to R.string.welcome_road_settings,
                                Icons.Filled.Apps to R.string.welcome_road_apps_elements
                            )
                        }
                        WelcomeStep.WIDGETS -> WelcomePage(Icons.Filled.Widgets, R.string.welcome_widgets_title, R.string.welcome_widgets_text) {
                            InfoCard(Icons.Filled.Apps, stringResource(R.string.welcome_widgets_are_elements))
                            WidgetsOverview()
                            RoadmapTitle(R.string.welcome_road_how_add)
                            Roadmap(
                                Icons.Filled.GridView to R.string.welcome_road_pages,
                                Icons.Filled.TouchApp to R.string.welcome_road_tap_page,
                                Icons.Filled.Add to R.string.welcome_road_plus
                            )
                        }
                        WelcomeStep.SEARCH -> WelcomePage(Icons.Filled.Search, R.string.welcome_search_title, R.string.welcome_search_text) {
                            val chosen by settingsViewModel.searchBrowserApp.collectAsState()
                            RoadmapTitle(R.string.welcome_search_browser)
                            com.bisc.flauncher.ui.settings.ChoiceList(
                                com.bisc.flauncher.ui.settings.openWithOptions(com.bisc.flauncher.ui.settings.browserSort(), chosen, isDefault = true, defaultApp = null) { settingsViewModel.setSearchBrowserApp(it) },
                                Modifier.fillMaxWidth()
                            )
                            RoadmapTitle(R.string.welcome_road_later)
                            Roadmap(
                                Icons.Filled.Settings to R.string.welcome_road_settings,
                                Icons.Filled.Tune to R.string.welcome_road_system,
                                Icons.Filled.Public to R.string.welcome_road_browser
                            )
                        }
                        WelcomeStep.PERMISSIONS -> WelcomePage(Icons.Filled.Shield, R.string.welcome_permissions_title, R.string.welcome_permissions_text) {
                            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                                PermissionGroups(viewModel = settingsViewModel, purposeVisible = true)
                            }
                        }
                        WelcomeStep.HELP -> WelcomePage(Icons.Filled.Lightbulb, R.string.welcome_help_title, R.string.welcome_help_text) {
                            val tips by settingsViewModel.showSettingsTips.collectAsState()
                            Row(
                                Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(MaterialTheme.colorScheme.surfaceContainer).padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                com.bisc.flauncher.ui.settings.TipBulb(open = tips, size = 30.dp)
                                Text(stringResource(R.string.welcome_tips_text), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                            }
                            com.bisc.flauncher.ui.settings.SettingsPreferenceGroup {
                                com.bisc.flauncher.ui.settings.DraftSwitchRow(stringResource(R.string.settings_tips_show), tips, settingsViewModel::setShowSettingsTips)
                            }
                            InfoCard(Icons.Filled.Tune, stringResource(R.string.welcome_settings_open))
                            InfoCard(Icons.Filled.Restore, stringResource(R.string.welcome_backup_text))
                        }
                        WelcomeStep.BUGS -> WelcomePage(Icons.Filled.BugReport, R.string.welcome_bug_title, R.string.welcome_bug_text) {
                            com.bisc.flauncher.ui.settings.ReportBugGroup(design = activeDesignId, title = false)
                            RoadmapTitle(R.string.welcome_road_later)
                            Roadmap(
                                Icons.Filled.Settings to R.string.welcome_road_settings,
                                Icons.Filled.Info to R.string.welcome_road_info
                            )
                        }
                    }
                }
                if (step != WelcomeStep.HELLO) Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.weight(1f).padding(end = 20.dp)) {
                        // The welcome itself is not a step to count.
                        (1 until steps.size).forEach { i ->
                            val reached by androidx.compose.animation.animateColorAsState(
                                if (i <= pagerState.currentPage) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                label = "step"
                            )
                            Box(modifier = Modifier.weight(1f).height(5.dp).clip(CircleShape).background(reached))
                        }
                    }
                    if (pagerState.currentPage < steps.lastIndex) {
                        Button(onClick = { scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) } }) {
                            Text(stringResource(R.string.welcome_next))
                        }
                    } else {
                        Button(onClick = onDone) { Text(stringResource(R.string.welcome_done)) }
                    }
                }
            }
        }
    }
}

/** Mode and language, logo, greeting, the two ways in, and the accessibility mode at the bottom. All still. */
@Composable
private fun HelloPage(onQuick: () -> Unit, onOwn: () -> Unit, accessible: Boolean, onAccessible: (Boolean) -> Unit, dark: Boolean, onDark: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 28.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // White on the hero's blue.
        MaterialTheme(colorScheme = MaterialTheme.colorScheme.copy(primary = Color.White, onSurface = Color.White)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onDark) {
                    Icon(if (dark) Icons.Filled.LightMode else Icons.Filled.DarkMode, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(if (dark) R.string.settings_theme_light else R.string.settings_theme_dark))
                }
                Spacer(Modifier.weight(1f))
                LanguageButton()
            }
        }
        Spacer(Modifier.height(16.dp))
        Image(painterResource(R.drawable.ic_launcher_foreground), contentDescription = null, modifier = Modifier.size(160.dp))
        Text(
            stringResource(R.string.welcome_hello_title),
            style = MaterialTheme.typography.headlineLarge,
            color = Color.White,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(12.dp))
        Text(
            stringResource(R.string.welcome_hello_text),
            style = MaterialTheme.typography.bodyLarge,
            color = Color.White.copy(alpha = 0.88f),
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(22.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(
                Icons.Filled.WifiOff to R.string.about_promise_offline,
                Icons.Filled.VisibilityOff to R.string.about_promise_tracking,
                Icons.Filled.Block to R.string.about_promise_ads
            ).forEach { (icon, label) ->
                Row(
                    modifier = Modifier.clip(CircleShape).background(Color.White.copy(alpha = 0.16f)).padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(stringResource(label), style = MaterialTheme.typography.labelMedium, color = Color.White, maxLines = 1)
                }
            }
        }
        Spacer(Modifier.height(48.dp))
        Button(
            onClick = onQuick,
            colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color(0xFF0758F5)),
            modifier = Modifier.fillMaxWidth().height(58.dp)
        ) {
            Text(stringResource(R.string.welcome_quick_setup), style = MaterialTheme.typography.titleMedium)
        }
        Text(
            stringResource(R.string.welcome_quick_setup_summary),
            style = MaterialTheme.typography.bodySmall,
            color = Color.White.copy(alpha = 0.8f),
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 8.dp, bottom = 18.dp)
        )
        OutlinedButton(
            onClick = onOwn,
            border = androidx.compose.foundation.BorderStroke(1.5.dp, Color.White.copy(alpha = 0.8f)),
            colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
            modifier = Modifier.fillMaxWidth().height(54.dp)
        ) {
            Text(stringResource(R.string.welcome_own_setup), style = MaterialTheme.typography.titleSmall)
        }
        Spacer(Modifier.height(40.dp))
        AccessibleSwitch(accessible, onAccessible, Modifier)
    }
}

/** The launcher's blue, deepening towards the bottom. */
@Composable
private fun HeroBackground(modifier: Modifier) {
    androidx.compose.foundation.Canvas(modifier) {
        drawRect(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(Color(0xFF1A6BFF), Color(0xFF0758F5), Color(0xFF0236A8))))
    }
}

/** A look step: the phone with what is chosen on top, live, and the choices below it. */
@Composable
private fun LookPage(titleRes: Int, textRes: Int, phone: @Composable () -> Unit, choices: @Composable () -> Unit) {
    val scroll = rememberScrollState()
    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(modifier = Modifier.weight(0.9f).fillMaxWidth().padding(top = 4.dp, bottom = 12.dp), contentAlignment = Alignment.Center) { phone() }
        Text(stringResource(titleRes), style = MaterialTheme.typography.headlineMedium, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold, textAlign = TextAlign.Center)
        Text(
            stringResource(textRes),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 6.dp, bottom = 12.dp)
        )
        Column(
            modifier = Modifier.weight(1f).fillMaxWidth().fadeScrollEdges(scroll).verticalScroll(scroll).padding(vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) { choices() }
    }
}

/** A phone showing the home screen with the design and corners in use, as they are now. */
@Composable
private fun LivePhone(
    design: com.bisc.flauncher.data.design.Design?,
    dark: Boolean,
    corners: Map<com.bisc.flauncher.ui.settings.ShapePart, Int>
) {
    val frame = RoundedCornerShape(30.dp)
    // Each side of the fade draws its own state, so the old look really fades into the new one.
    androidx.compose.animation.Crossfade(targetState = design to corners, animationSpec = androidx.compose.animation.core.tween(350), label = "phone") { (design, corners) ->
        val designDark = design?.theme?.let { it == com.bisc.flauncher.ui.theme.ThemePreference.DARK } ?: dark
        val box = design?.box ?: com.bisc.flauncher.data.model.ElementAppearance()
        val accent = Color(design?.accent ?: 0xFF0758F5.toInt())
        fun shape(part: com.bisc.flauncher.ui.settings.ShapePart, fallback: Int) =
            com.bisc.flauncher.ui.theme.PartCornerShape(corners[part] ?: fallback, full = 16.dp)
        CompositionLocalProvider(
            com.bisc.flauncher.ui.theme.LocalDesignEffects provides design?.effects,
            com.bisc.flauncher.ui.home.LocalSurfaceIsDark provides designDark
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .aspectRatio(0.5f, matchHeightConstraintsFirst = true)
                    .shadow(20.dp, frame)
                    .clip(frame)
                    .background(Color(com.bisc.flauncher.ui.theme.backgroundColorFor(designDark)))
                    .border(3.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f), frame)
            ) {
                com.bisc.flauncher.ui.theme.DesignBackgroundEffects(Modifier.fillMaxSize())
                Column(modifier = Modifier.fillMaxSize().padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val clockColor = if (designDark) Color.White else Color(0xFF16171B)
                    Text("9:41", fontSize = 30.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Light, color = clockColor, modifier = Modifier.padding(start = 4.dp, top = 6.dp))
                    com.bisc.flauncher.ui.home.dock.DockPanelSurface(design?.widget ?: box, shape(com.bisc.flauncher.ui.settings.ShapePart.WIDGETS, 80), Modifier.fillMaxWidth().height(58.dp), effectTarget = "widgets") {
                        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Box(Modifier.fillMaxWidth(0.7f).height(6.dp).clip(CircleShape).background(androidx.compose.material3.LocalContentColor.current.copy(alpha = 0.55f)))
                            Box(Modifier.fillMaxWidth(0.45f).height(6.dp).clip(CircleShape).background(androidx.compose.material3.LocalContentColor.current.copy(alpha = 0.3f)))
                        }
                    }
                    com.bisc.flauncher.ui.home.dock.DockPanelSurface(box, shape(com.bisc.flauncher.ui.settings.ShapePart.ELEMENT_BOXES, 50), Modifier.fillMaxWidth().height(44.dp), effectTarget = "widgets") {
                        Row(Modifier.align(Alignment.Center), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            repeat(4) { i -> Box(Modifier.size(20.dp).clip(RoundedCornerShape(6.dp)).background(accent.copy(alpha = 0.35f + 0.15f * i))) }
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    com.bisc.flauncher.ui.home.dock.DockPanelSurface(
                        design?.elements?.get("search_field") ?: box,
                        shape(com.bisc.flauncher.ui.settings.ShapePart.SEARCH_BAR, 100),
                        Modifier.fillMaxWidth().height(26.dp),
                        effectTarget = "search"
                    ) {
                        Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.align(Alignment.CenterStart).padding(start = 8.dp).size(13.dp))
                    }
                    com.bisc.flauncher.ui.home.dock.DockPanelSurface(design?.dock ?: box, shape(com.bisc.flauncher.ui.settings.ShapePart.DOCK, 100), Modifier.fillMaxWidth().height(46.dp), effectTarget = "dock") {
                        Row(Modifier.align(Alignment.Center), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                            repeat(4) { Box(Modifier.size(22.dp).clip(RoundedCornerShape(7.dp)).background(accent.copy(alpha = 0.85f))) }
                        }
                    }
                }
            }
        }
    }
}


/** The app language behind a flag; "automatic" follows the phone. */
@Composable
private fun LanguageButton() {
    val context = LocalContext.current
    var language by remember { mutableStateOf(com.bisc.flauncher.util.AppLanguage.current(context)) }
    var open by remember { mutableStateOf(false) }
    val languages = listOf("" to stringResource(R.string.settings_language_system), "en" to "English", "de" to "Deutsch")
    val shown = language.ifBlank { LocalConfiguration.current.locales.get(0).language }
    val flag = when (shown) { "de" -> "🇩🇪"; "en" -> "🇬🇧"; else -> "🌐" }
    TextButton(onClick = { open = true }) {
        Text(flag, style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.width(6.dp))
        Text(languages.firstOrNull { it.first == language }?.second ?: languages.first().second)
    }
    if (open) {
        ChoiceDialog(
            title = stringResource(R.string.settings_language_label),
            options = languages,
            selected = language,
            onPick = { tag ->
                open = false
                language = tag
                (context as? android.app.Activity)?.let { com.bisc.flauncher.util.AppLanguage.set(it, tag) }
            },
            onDismiss = { open = false }
        )
    }
}

/** Small screens in a row showing every part with its corners, live; above the table one shape
 *  for all, below it each part on its own. Starts from what the chosen design brought. */
@Composable
private fun ShapeChoice(viewModel: PartCornersViewModel) {
    val corners by viewModel.corners.collectAsState()
    LaunchedEffect(Unit) { viewModel.loadCorners() }
    // The phone above shows the result, so no small screens of their own here.
    ShapeEditor(corners, onAll = viewModel::applyAll, onPart = viewModel::applyPart, showScreens = false, showParts = false)
}


/** The widgets that come along, and the weather with the way to an app that brings its data. */
@Composable
private fun WidgetsOverview() {
    val context = LocalContext.current
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        com.bisc.flauncher.ui.settings.SettingsPreferenceGroup {
            listOf(
                Triple(Icons.Filled.Schedule, R.string.picker_widget_clock, R.string.welcome_widgets_clock),
                Triple(Icons.Filled.EditNote, R.string.picker_widget_notes, R.string.welcome_widgets_notes),
                Triple(Icons.AutoMirrored.Filled.Label, R.string.settings_pages_categories, R.string.welcome_widgets_categories),
                Triple(Icons.Filled.MusicNote, R.string.picker_widget_music, R.string.welcome_widgets_music),
                Triple(Icons.Filled.Cloud, R.string.picker_widget_weather, R.string.welcome_widgets_weather)
            ).forEach { (icon, title, summary) ->
                com.bisc.flauncher.ui.settings.SettingsPreference(icon = icon, title = stringResource(title), summary = stringResource(summary), onClick = null, trailing = null)
            }
        }
        InfoCard(Icons.Filled.Cloud, stringResource(R.string.welcome_widgets_weather_note))
        TextButton(
            onClick = { com.bisc.flauncher.ui.settings.openExtensionsPage(context, "#widgets") },
            modifier = Modifier.align(Alignment.CenterHorizontally)
        ) { Text(stringResource(R.string.extensions_weather_find)) }
    }
}

/** What an element can be, and where elements go. */
@Composable
private fun ElementsOverview() {
    val kinds = listOf(
        Icons.Filled.Apps to R.string.welcome_element_apps,
        Icons.Filled.Folder to R.string.welcome_element_folders,
        Icons.Filled.Place to R.string.welcome_element_places,
        Icons.Filled.Language to R.string.welcome_element_links,
        Icons.Filled.Person to R.string.welcome_element_contacts,
        Icons.Filled.Bolt to R.string.welcome_element_actions,
        Icons.AutoMirrored.Filled.Label to R.string.settings_pages_categories
    )
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // All of one size, whether a name takes one line or two.
        com.bisc.flauncher.ui.EqualGrid(count = kinds.size, columns = 3, centerLastRow = true) { index ->
                kinds[index].let { (icon, label) ->
                    Column(
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            .padding(vertical = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier.size(44.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) { Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary) }
                        Text(stringResource(label), style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center)
                    }
                }
        }
        Text(
            stringResource(R.string.welcome_elements_where),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(top = 6.dp)
        )
    }
}

/** One step: a round badge with its symbol, a title, one or two short sentences, and what to do. */
@Composable
private fun WelcomePage(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    titleRes: Int,
    textRes: Int,
    content: @Composable () -> Unit
) {
    val scroll = rememberScrollState()
    Column(
        modifier = Modifier
            .fillMaxSize()
            .fadeScrollEdges(scroll)
            .verticalScroll(scroll)
            .padding(start = 24.dp, end = 24.dp, top = 24.dp, bottom = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        StepBadge(icon)
        Text(
            stringResource(titleRes),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
            textAlign = TextAlign.Center
        )
        Text(
            stringResource(textRes),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 8.dp)
        )
        Spacer(Modifier.height(8.dp))
        content()
    }
}

/** The step's symbol in a circle of the accent, with a soft ring of light around it. */
@Composable
private fun StepBadge(icon: androidx.compose.ui.graphics.vector.ImageVector) {
    val accent = MaterialTheme.colorScheme.primary
    val deep = MaterialTheme.colorScheme.tertiary
    Box(Modifier.size(104.dp), contentAlignment = Alignment.Center) {
        Box(Modifier.fillMaxSize().clip(CircleShape).background(accent.copy(alpha = 0.10f)))
        Box(Modifier.size(84.dp).clip(CircleShape).background(accent.copy(alpha = 0.14f)))
        Box(
            Modifier.size(64.dp).shadow(10.dp, CircleShape).clip(CircleShape)
                .background(androidx.compose.ui.graphics.Brush.linearGradient(listOf(accent, androidx.compose.ui.graphics.lerp(accent, deep, 0.55f)))),
            contentAlignment = Alignment.Center
        ) { Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(32.dp)) }
    }
}

/** A small heading over a way through the settings or a choice. */
@Composable
private fun RoadmapTitle(textRes: Int) {
    Text(
        stringResource(textRes),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp, start = 4.dp)
    )
}

/** A way in numbered boxes with arrows between them: 1 → 2 → 3. */
@Composable
private fun Roadmap(vararg steps: Pair<androidx.compose.ui.graphics.vector.ImageVector, Int>) {
    Row(Modifier.fillMaxWidth().height(androidx.compose.foundation.layout.IntrinsicSize.Min), verticalAlignment = Alignment.CenterVertically) {
        steps.forEachIndexed { i, (icon, label) ->
            if (i > 0) Icon(
                Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 2.dp).size(16.dp)
            )
            Column(
                Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(18.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainer)
                    .padding(horizontal = 4.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(Modifier.size(22.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary), contentAlignment = Alignment.Center) {
                    Text("${i + 1}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onPrimary)
                }
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(22.dp))
                Text(stringResource(label), style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center, maxLines = 2)
            }
        }
    }
}

/** A short note on a tinted card. */
@Composable
private fun InfoCard(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
    }
}

/** Content scrolled out of view fades out at the top and the bottom edge instead of being cut off. */
private fun Modifier.fadeScrollEdges(scroll: androidx.compose.foundation.ScrollState): Modifier = this
    .graphicsLayer { compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen }
    .drawWithContent {
        drawContent()
        val edge = 40.dp.toPx()
        // Only where there is something to scroll to.
        val top = (scroll.value / edge).coerceIn(0f, 1f)
        val bottom = ((scroll.maxValue - scroll.value) / edge).coerceIn(0f, 1f)
        if (top > 0f) drawRect(
            androidx.compose.ui.graphics.Brush.verticalGradient(0f to Color.Black.copy(alpha = 1f - top), 1f to Color.Black, startY = 0f, endY = edge),
            size = androidx.compose.ui.geometry.Size(size.width, edge),
            blendMode = androidx.compose.ui.graphics.BlendMode.DstIn
        )
        if (bottom > 0f) drawRect(
            androidx.compose.ui.graphics.Brush.verticalGradient(0f to Color.Black, 1f to Color.Black.copy(alpha = 1f - bottom), startY = size.height - edge, endY = size.height),
            topLeft = androidx.compose.ui.geometry.Offset(0f, size.height - edge),
            size = androidx.compose.ui.geometry.Size(size.width, edge),
            blendMode = androidx.compose.ui.graphics.BlendMode.DstIn
        )
    }

/** The accessibility mode right on the welcome: on at once, so the rest of the tour reads well too. */
@Composable
private fun AccessibleSwitch(on: Boolean, onChange: (Boolean) -> Unit, modifier: Modifier) {
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(Color.White.copy(alpha = if (on) 0.3f else 0.16f))
            .border(if (on) 2.dp else 1.dp, Color.White.copy(alpha = if (on) 1f else 0.4f), CircleShape)
            .clickable(role = androidx.compose.ui.semantics.Role.Switch) { onChange(!on) }
            .padding(start = 14.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Filled.Accessibility, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(8.dp))
        Text(stringResource(R.string.settings_accessibility_mode), style = MaterialTheme.typography.labelLarge, color = Color.White)
        Spacer(Modifier.width(8.dp))
        androidx.compose.material3.Switch(
            checked = on,
            onCheckedChange = null,
            colors = androidx.compose.material3.SwitchDefaults.colors(checkedThumbColor = Color(0xFF0758F5), checkedTrackColor = Color.White, uncheckedTrackColor = Color.Transparent, uncheckedBorderColor = Color.White, uncheckedThumbColor = Color.White)
        )
    }
}

private fun launcherRequest(context: android.content.Context): android.content.Intent =
    com.bisc.flauncher.util.DefaultLauncherUtil.createRoleRequestIntent(context) ?: com.bisc.flauncher.util.DefaultLauncherUtil.fallbackSettingsIntent()

/** Whether Freiraum is the home screen, and the button that makes it so. */
@Composable
private fun LauncherChoice() {
    val context = LocalContext.current
    var isDefault by remember { mutableStateOf(com.bisc.flauncher.util.DefaultLauncherUtil.isDefaultLauncher(context)) }
    val ask = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult()) {
        isDefault = com.bisc.flauncher.util.DefaultLauncherUtil.isDefaultLauncher(context)
    }
    androidx.lifecycle.compose.LifecycleResumeEffect(Unit) {
        isDefault = com.bisc.flauncher.util.DefaultLauncherUtil.isDefaultLauncher(context)
        onPauseOrDispose { }
    }
    if (isDefault) {
        Row(
            Modifier.clip(RoundedCornerShape(20.dp)).background(MaterialTheme.colorScheme.primaryContainer).padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
            Spacer(Modifier.width(10.dp))
            Text(stringResource(R.string.welcome_launcher_done), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
        }
    } else {
        Button(onClick = { runCatching { ask.launch(launcherRequest(context)) } }, modifier = Modifier.height(54.dp)) {
            Icon(Icons.Filled.Home, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.welcome_launcher_button))
        }
    }
}

/** Every kind of page with a small sketch of it, its name and what it is for. */
@Composable
private fun ScreensOverview() {
    val kinds = listOf(
        Triple(ScreenSketchKind.HOME, R.string.settings_pages_home, R.string.welcome_kind_home),
        Triple(ScreenSketchKind.WIDGETS, R.string.pages_kind_widgets, R.string.welcome_kind_widgets),
        Triple(ScreenSketchKind.APP_LIST, R.string.settings_pages_app_overview, R.string.welcome_kind_app_list),
        Triple(ScreenSketchKind.APP_GRID, R.string.settings_pages_app_grid, R.string.welcome_kind_app_grid),
        Triple(ScreenSketchKind.CATEGORIES, R.string.settings_pages_categories, R.string.welcome_kind_categories),
        Triple(ScreenSketchKind.SEARCH, R.string.settings_pages_search, R.string.welcome_kind_search)
    )
    Column(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        kinds.forEach { (kind, name, text) ->
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(MaterialTheme.colorScheme.surfaceContainer).padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                ScreenSketch(kind)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(stringResource(name), style = MaterialTheme.typography.titleMedium)
                    Text(stringResource(text), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

private enum class ScreenSketchKind { HOME, WIDGETS, APP_LIST, APP_GRID, CATEGORIES, SEARCH }

/** A phone in small with the rough shape of a page kind on it. */
@Composable
private fun ScreenSketch(kind: ScreenSketchKind) {
    val ink = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.22f)
    val accent = MaterialTheme.colorScheme.primary
    val frame = MaterialTheme.colorScheme.outline
    androidx.compose.foundation.Canvas(Modifier.size(54.dp, 96.dp)) {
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
