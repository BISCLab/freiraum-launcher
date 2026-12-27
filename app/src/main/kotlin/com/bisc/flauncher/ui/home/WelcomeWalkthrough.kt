package com.bisc.flauncher.ui.home

import androidx.core.content.edit
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Folder
import androidx.compose.animation.core.animateFloat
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
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import com.bisc.flauncher.data.wallpaper.WallpaperPackRepository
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
import androidx.compose.foundation.layout.BoxScope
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
import androidx.compose.ui.layout.ContentScale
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

private enum class WelcomeStep { HELLO, LAUNCHER, PAGES, LOOK, ELEMENTS, SEARCH, PERMISSIONS, HELP }

/** The first-start tour: welcome with light or dark, the accessibility mode, the language and a quick
 *  setup; then the default launcher, the pages and gestures, the look, elements and widgets, search
 *  and browser, the permissions, and help with the way to report a bug. Freiraum's own look (Modern)
 *  is set in the tour's mode. Skippable at any point; shown once. */
@Composable
fun WelcomeWalkthrough(
    onDone: () -> Unit,
    settingsViewModel: SettingsViewModel = hiltViewModel(),
    onboarding: OnboardingViewModel = hiltViewModel(),
    designsViewModel: DesignsViewModel = hiltViewModel(),
    cornersViewModel: PartCornersViewModel = hiltViewModel()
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
                    modifier = Modifier.fillMaxWidth().height(48.dp).padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (step == WelcomeStep.HELLO) {
                        // White on the hero's blue.
                        MaterialTheme(colorScheme = MaterialTheme.colorScheme.copy(primary = Color.White, onSurface = Color.White)) {
                        TextButton(onClick = { onboarding.setTourDark(!dark) }) {
                            Icon(if (dark) Icons.Filled.LightMode else Icons.Filled.DarkMode, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(if (dark) R.string.settings_theme_light else R.string.settings_theme_dark))
                        }
                        Spacer(Modifier.weight(1f))
                        LanguageButton()
                        }
                    } else {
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
                            onAccessible = settingsViewModel::setAccessibilityMode
                        )
                        WelcomeStep.LAUNCHER -> WelcomePage(R.string.welcome_launcher_title, R.string.welcome_launcher_text, illustrationWeight = 0f) {
                            LauncherChoice()
                        }
                        WelcomeStep.PAGES -> WelcomePage(R.string.welcome_pages_title, R.string.welcome_pages_text, illustrationWeight = 0f) {
                            MiniCross()
                            Spacer(Modifier.height(8.dp))
                            com.bisc.flauncher.ui.settings.EditableGestureList(settingsViewModel)
                        }
                        WelcomeStep.LOOK -> LookPage(R.string.welcome_look_title, R.string.welcome_look_text, phone) {
                            ShapeChoice(cornersViewModel)
                            Text(
                                stringResource(R.string.welcome_looks_text),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(top = 8.dp, start = 8.dp, end = 8.dp)
                            )
                            OutlinedButton(onClick = { com.bisc.flauncher.ui.settings.openExtensionsPage(context) }) {
                                Text(stringResource(R.string.welcome_looks_open))
                            }
                        }
                        WelcomeStep.ELEMENTS -> WelcomePage(R.string.welcome_elements_title, R.string.welcome_elements_text, illustrationWeight = 0f) {
                            ElementsOverview()
                            Spacer(Modifier.height(12.dp))
                            Text(stringResource(R.string.welcome_widgets_title), style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
                            Text(
                                stringResource(R.string.welcome_widgets_text),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            WidgetsOverview()
                        }
                        WelcomeStep.SEARCH -> WelcomePage(R.string.welcome_search_title, R.string.welcome_search_text, illustrationWeight = 0f) {
                            val chosen by settingsViewModel.searchBrowserApp.collectAsState()
                            com.bisc.flauncher.ui.settings.ChoiceList(
                                com.bisc.flauncher.ui.settings.openWithOptions(com.bisc.flauncher.ui.settings.browserSort(), chosen, isDefault = true, defaultApp = null) { settingsViewModel.setSearchBrowserApp(it) },
                                Modifier.fillMaxWidth().padding(horizontal = 16.dp)
                            )
                        }
                        WelcomeStep.PERMISSIONS -> WelcomePage(R.string.welcome_permissions_title, R.string.welcome_permissions_text, illustrationWeight = 0f) {
                            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                                PermissionGroups(viewModel = settingsViewModel, purposeVisible = true)
                            }
                        }
                        WelcomeStep.HELP -> WelcomePage(R.string.welcome_help_title, R.string.welcome_help_text, illustrationWeight = 0f) {
                            Text(stringResource(R.string.welcome_bug_title), style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
                            Text(
                                stringResource(R.string.welcome_bug_text),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            Column(Modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
                                com.bisc.flauncher.ui.settings.ReportBugGroup(design = activeDesignId, title = false)
                            }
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

/** Logo, greeting, and the two ways in: everything recommended at once, or step by step. */
@Composable
private fun HelloPage(onQuick: () -> Unit, onOwn: () -> Unit, accessible: Boolean, onAccessible: (Boolean) -> Unit) {
    // No show while animations are off or the accessibility mode is on: everything is simply there.
    val still = com.bisc.flauncher.ui.LocalMotion.current == com.bisc.flauncher.ui.MotionLevel.OFF || accessible
    val appear = remember { androidx.compose.animation.core.Animatable(if (still) 1f else 0f) }
    val burst = remember { androidx.compose.animation.core.Animatable(if (still) 1f else 0f) }
    LaunchedEffect(Unit) {
        launch { burst.animateTo(1f, androidx.compose.animation.core.tween(1500, easing = androidx.compose.animation.core.LinearEasing)) }
        appear.animateTo(1f, androidx.compose.animation.core.tween(1100, delayMillis = 150, easing = com.bisc.flauncher.ui.EmphasizedEasing))
    }
    fun Modifier.rise(delay: Float) = graphicsLayer {
        val p = ((appear.value - delay) / (1f - delay)).coerceIn(0f, 1f)
        alpha = p
        translationY = (1f - p) * 40.dp.toPx()
    }
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 28.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(Modifier.size(230.dp), contentAlignment = Alignment.Center) {
        if (!still) IntroBurst(burst.value, Modifier.fillMaxSize())
        Box(
            modifier = Modifier
                .graphicsLayer {
                    // Springs in with a little overshoot and a turn into place.
                    val p = appear.value
                    val s = 0.3f + 0.7f * overshoot(p)
                    scaleX = s; scaleY = s; alpha = (p * 2.5f).coerceAtMost(1f)
                    rotationZ = (1f - p) * -25f
                }
                .size(132.dp)
                .clip(RoundedCornerShape(38.dp))
                .background(Color.White.copy(alpha = 0.16f))
                .border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(38.dp)),
            contentAlignment = Alignment.Center
        ) {
            Image(painterResource(R.drawable.ic_launcher_foreground), contentDescription = null, modifier = Modifier.fillMaxSize())
        }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(R.string.welcome_hello_title),
            style = MaterialTheme.typography.headlineLarge,
            color = Color.White,
            textAlign = TextAlign.Center,
            modifier = Modifier.rise(0.15f)
        )
        Spacer(Modifier.height(12.dp))
        Text(
            stringResource(R.string.welcome_hello_text),
            style = MaterialTheme.typography.bodyLarge,
            color = Color.White.copy(alpha = 0.88f),
            textAlign = TextAlign.Center,
            modifier = Modifier.rise(0.25f)
        )
        Spacer(Modifier.height(22.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.rise(0.35f)) {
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
        Spacer(Modifier.height(16.dp))
        AccessibleSwitch(accessible, onAccessible, Modifier.rise(0.4f))
        Spacer(Modifier.height(28.dp))
        Column(modifier = Modifier.rise(0.45f), horizontalAlignment = Alignment.CenterHorizontally) {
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
        }
    }
}

/** The launcher's blue, deepening towards the bottom, with soft light drifting slowly over it. */
@Composable
private fun HeroBackground(modifier: Modifier) {
    val drift = androidx.compose.animation.core.rememberInfiniteTransition(label = "hero")
    val t by drift.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
            androidx.compose.animation.core.tween(14000, easing = androidx.compose.animation.core.LinearEasing),
            androidx.compose.animation.core.RepeatMode.Reverse
        ),
        label = "drift"
    )
    androidx.compose.foundation.Canvas(modifier) {
        drawRect(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(Color(0xFF1A6BFF), Color(0xFF0758F5), Color(0xFF0236A8))))
        listOf(
            Triple(Offset(0.15f + 0.25f * t, 0.12f), 0.75f, Color(0xFF7FB2FF)),
            Triple(Offset(0.95f - 0.2f * t, 0.45f + 0.1f * t), 0.65f, Color(0xFF9B7BFF)),
            Triple(Offset(0.35f + 0.15f * t, 1.0f - 0.08f * t), 0.9f, Color(0xFF00C2E0))
        ).forEach { (spot, reach, color) ->
            val center = Offset(size.width * spot.x, size.height * spot.y)
            val radius = size.width * reach
            drawCircle(
                androidx.compose.ui.graphics.Brush.radialGradient(0f to color.copy(alpha = 0.35f), 1f to Color.Transparent, center = center, radius = radius),
                radius = radius,
                center = center
            )
        }
    }
}

/** A look step: the phone with what is chosen on top, live, and the choices below it. */
@Composable
private fun LookPage(titleRes: Int, textRes: Int, phone: @Composable () -> Unit, choices: @Composable () -> Unit) {
    val scroll = rememberScrollState()
    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(modifier = Modifier.weight(0.9f).fillMaxWidth().padding(top = 4.dp, bottom = 12.dp), contentAlignment = Alignment.Center) { phone() }
        Text(stringResource(titleRes), style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
        Text(
            stringResource(textRes),
            style = MaterialTheme.typography.bodyMedium,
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


/** The widgets there are: those that come along, and Weather with the way to an app that brings its data. */
@Composable
private fun WidgetsOverview() {
    val context = LocalContext.current
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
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
        Text(
            stringResource(R.string.welcome_widgets_weather_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp)
        )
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
            stringResource(R.string.welcome_elements_where) + "\n\n" + stringResource(R.string.welcome_elements_categories),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(top = 6.dp)
        )
    }
}

/** One step: the picture on top, a title and a short text below it. */
@Composable
private fun WelcomePage(
    titleRes: Int,
    textRes: Int,
    illustrationWeight: Float = 1f,
    /** Below the text, e.g. a button. */
    extra: @Composable () -> Unit = {},
    illustration: @Composable () -> Unit
) {
    val scroll = rememberScrollState()
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (illustrationWeight > 0f) {
            Box(modifier = Modifier.weight(illustrationWeight).fillMaxWidth(), contentAlignment = Alignment.Center) { illustration() }
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (illustrationWeight > 0f) Modifier else Modifier.weight(1f).fadeScrollEdges(scroll).verticalScroll(scroll))
                .padding(horizontal = 16.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(stringResource(titleRes), style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
            Text(
                stringResource(textRes),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            extra()
            if (illustrationWeight == 0f) {
                Spacer(Modifier.height(8.dp))
                illustration()
            }
        }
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

/** An ease that runs a little past the end and settles back, for things that spring into place. */
private fun overshoot(p: Float): Float {
    val c = 1.9f
    val t = p - 1f
    return 1f + (c + 1f) * t * t * t + c * t * t
}

/** The welcome's opening: small tiles burst out of the logo, spin outwards, and a ring of light
 *  spreads and fades. [p] runs from 0 to 1 once; afterwards the tiles drift gently. */
@Composable
private fun IntroBurst(p: Float, modifier: Modifier) {
    val drift by androidx.compose.animation.core.rememberInfiniteTransition(label = "tiles").animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(androidx.compose.animation.core.tween(6000, easing = androidx.compose.animation.core.LinearEasing), androidx.compose.animation.core.RepeatMode.Reverse),
        label = "drift"
    )
    val tiles = remember {
        val random = java.util.Random(7)
        val colors = listOf(Color.White, Color(0xFF7FB2FF), Color(0xFF00C2E0), Color(0xFFB9A3FF), Color(0xFFFFD36E))
        List(18) { i ->
            floatArrayOf(
                i * 20f + random.nextFloat() * 14f,          // angle
                0.55f + random.nextFloat() * 0.45f,          // reach
                7f + random.nextFloat() * 9f,                // size in dp
                if (random.nextBoolean()) 1f else -1f,       // turn
                random.nextFloat() * 0.25f                   // start delay
            ) to colors[i % colors.size]
        }
    }
    androidx.compose.foundation.Canvas(modifier) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val maxR = size.minDimension / 2f
        // The ring of light.
        if (p < 0.7f) {
            val q = p / 0.7f
            drawCircle(Color.White.copy(alpha = 0.55f * (1f - q)), radius = maxR * (0.3f + 0.75f * q), center = center, style = androidx.compose.ui.graphics.drawscope.Stroke(width = (6f * (1f - q) + 1f) * density))
        }
        tiles.forEach { (t, color) ->
            val local = ((p - t[4]) / (1f - t[4])).coerceIn(0f, 1f)
            if (local <= 0f) return@forEach
            val out = overshoot(local)
            val angle = Math.toRadians((t[0] + 30f * local * t[3] + 8f * drift * t[3]).toDouble())
            val r = maxR * t[1] * out * (0.96f + 0.04f * drift)
            val pos = Offset(center.x + (kotlin.math.cos(angle) * r).toFloat(), center.y + (kotlin.math.sin(angle) * r).toFloat())
            val side = t[2] * density
            val alpha = if (local < 0.2f) local / 0.2f else 1f - 0.45f * ((local - 0.2f) / 0.8f)
            rotate(degrees = 220f * local * t[3] + 20f * drift, pivot = pos) {
                drawRoundRect(
                    color.copy(alpha = alpha * 0.85f),
                    topLeft = Offset(pos.x - side / 2, pos.y - side / 2),
                    size = androidx.compose.ui.geometry.Size(side, side),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(side * 0.32f)
                )
            }
        }
    }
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

/** The pages as they lie now: Home in the middle, the pages beside, above and below it. */
@Composable
private fun MiniCross(home: HomeViewModel = hiltViewModel()) {
    val map by home.pageMap.collectAsState()
    val pages by home.allPages.collectAsState()
    val spots = listOf(
        com.bisc.flauncher.data.model.MapSpot(0, -1),
        com.bisc.flauncher.data.model.MapSpot(-1, 0), com.bisc.flauncher.data.model.MapSpot.HOME, com.bisc.flauncher.data.model.MapSpot(1, 0),
        com.bisc.flauncher.data.model.MapSpot(0, 1)
    )
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        listOf(listOf(spots[0]), listOf(spots[1], spots[2], spots[3]), listOf(spots[4])).forEach { line ->
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                line.forEach { spot ->
                    val page = map.pageAt(spot)
                    Column(
                        Modifier.width(78.dp).clip(RoundedCornerShape(16.dp))
                            .background(if (spot == com.bisc.flauncher.data.model.MapSpot.HOME) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh)
                            .padding(vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        if (page != null) {
                            com.bisc.flauncher.ui.settings.PageMark(page, 34.dp)
                            Spacer(Modifier.height(4.dp))
                            Text(com.bisc.flauncher.ui.pageLabel(page, pages), style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                        } else {
                            Box(Modifier.size(34.dp))
                            Spacer(Modifier.height(4.dp))
                            Text("–", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}
