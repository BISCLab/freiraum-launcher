package com.bisc.flauncher

import androidx.compose.foundation.layout.padding
import kotlinx.coroutines.flow.first
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.bisc.flauncher.ui.home.HomeScreen
import com.bisc.flauncher.ui.settings.SettingsAppearanceScreen
import com.bisc.flauncher.ui.settings.SettingsAppsScreen
import com.bisc.flauncher.ui.settings.SettingsPermissionsScreen
import com.bisc.flauncher.ui.settings.SettingsFolderEditScreen
import com.bisc.flauncher.ui.settings.SettingsFolderScreen
import com.bisc.flauncher.ui.settings.SettingsGesturesScreen
import com.bisc.flauncher.ui.settings.SettingsListScreen
import com.bisc.flauncher.ui.settings.SettingsPageIconScreen
import com.bisc.flauncher.ui.settings.SettingsPagesScreen
import com.bisc.flauncher.ui.settings.SettingsSearchFullScreen
import com.bisc.flauncher.ui.settings.SettingsViewModel
import com.bisc.flauncher.ui.settings.SettingsWidgetRowEditScreen
import com.bisc.flauncher.ui.theme.FLauncherTheme
import com.bisc.flauncher.ui.theme.ThemePreference
import com.bisc.flauncher.util.SystemWidgetHostManager
import dagger.hilt.android.AndroidEntryPoint
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject lateinit var widgetHostManager: SystemWidgetHostManager

    @Inject lateinit var appIconLoader: com.bisc.flauncher.util.AppIconLoader
    @Inject lateinit var notificationDots: com.bisc.flauncher.data.repository.NotificationDotsRepository


    @Inject lateinit var settingsRepository: com.bisc.flauncher.data.settings.SettingsRepository
    @Inject lateinit var appOverrideRepository: com.bisc.flauncher.data.repository.AppOverrideRepository

    private var homeButtonPressCount by mutableIntStateOf(0)

    // Incremented when the system requests the settings screen (app info, launcher shortcut).
    private var openSettingsRequest by mutableIntStateOf(0)

    // A design or wallpaper pack opened with the launcher (a file, or a link from the extensions page).
    private var incomingIntent: Intent? = null
    private var incomingRequest by mutableIntStateOf(0)

    private fun handleIncomingIntent(intent: Intent?) {
        if (com.bisc.flauncher.util.IncomingExtension.isCandidate(intent)) {
            incomingIntent = intent
            incomingRequest++
        }
    }

    private fun handleSettingsIntent(intent: Intent?) {
        if (intent?.action == Intent.ACTION_APPLICATION_PREFERENCES) openSettingsRequest++
    }

    // Applies the in-app language choice on Android 12 and older.
    // Remembers where each touch starts, so apps and overlays can zoom out of that spot.
    override fun dispatchTouchEvent(ev: android.view.MotionEvent): Boolean {
        if (ev.actionMasked == android.view.MotionEvent.ACTION_DOWN) {
            com.bisc.flauncher.ui.TouchOrigin.x = ev.rawX
            com.bisc.flauncher.ui.TouchOrigin.y = ev.rawY
        }
        return super.dispatchTouchEvent(ev)
    }

    override fun attachBaseContext(newBase: android.content.Context) {
        super.attachBaseContext(com.bisc.flauncher.util.AppLanguage.wrap(newBase))
    }

    override fun onStart() {
        super.onStart()
        widgetHostManager.startListening()
        com.bisc.flauncher.ui.settings.SettingsLock.onStart()
    }

    override fun onStop() {
        widgetHostManager.stopListening()
        com.bisc.flauncher.ui.settings.SettingsLock.onStop()
        super.onStop()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.hasCategory(Intent.CATEGORY_HOME)) homeButtonPressCount++
        handleSettingsIntent(intent)
        handleIncomingIntent(intent)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Before anything is drawn: tiles that show at once (Dock, Panel) load their pictures right away.
        com.bisc.flauncher.ui.home.TileIcons.loadAppIcon = appIconLoader::load
        com.bisc.flauncher.ui.home.TileIcons.loadPackIcon = appIconLoader::loadPackIcon
        // Every start is noted once, here, for as long as the launcher runs.
        val launchScope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob() + kotlinx.coroutines.Dispatchers.IO)
        com.bisc.flauncher.util.AppLaunches.onLaunch = { component ->
            launchScope.launch {
                val id = component.flattenToString()
                val override = appOverrideRepository.overrides.first().find { it.componentName == id }
                val hiddenFromSearch = override != null && (override.hiddenFromSearch || override.revealMode == com.bisc.flauncher.data.model.RevealMode.SEARCH_CODE)
                settingsRepository.recordAppLaunch(id, count = !hiddenFromSearch)
            }
        }
        handleSettingsIntent(intent)
        // Not again when the activity is only rebuilt with the same intent.
        if (savedInstanceState == null) handleIncomingIntent(intent)
        setContent {
            val settingsVm: SettingsViewModel = hiltViewModel()
            val theme by settingsVm.theme.collectAsState()
            val font by settingsVm.fontPreference.collectAsState()
            val globalIconSizePercent by settingsVm.iconSizePercent.collectAsState()
            val globalIconShape by settingsVm.iconShape.collectAsState()
            val appOverridesForIconSize by settingsVm.appOverrides.collectAsState()
            val showSettingsTips by settingsVm.showSettingsTips.collectAsState()
            val accessibilityMode by settingsVm.accessibilityMode.collectAsState()
            androidx.compose.runtime.SideEffect { com.bisc.flauncher.ui.AccessibilityMode.on = accessibilityMode }
            val settingsLocked by settingsVm.settingsLocked.collectAsState()
            androidx.compose.runtime.SideEffect { com.bisc.flauncher.ui.settings.SettingsLock.enabled = settingsLocked }
            val keyboardNoLearning by settingsVm.searchKeyboardNoLearning.collectAsState()
            androidx.compose.runtime.SideEffect { com.bisc.flauncher.ui.home.search.KeyboardPrivacy.noLearning = keyboardNoLearning }
            val resolvedCategories by settingsVm.resolvedCategories.collectAsState()
            val categoryPalette by settingsVm.categoryPalette.collectAsState()
            val symbolsPage by settingsVm.categorySymbolsPage.collectAsState()
            androidx.compose.runtime.SideEffect {
                com.bisc.flauncher.ui.home.LauncherCategories.resolved = resolvedCategories
                com.bisc.flauncher.ui.home.LauncherCategories.palette = categoryPalette
                com.bisc.flauncher.ui.home.LauncherCategories.symbolsOnPage = symbolsPage
            }
            val dotsOn by settingsVm.showNotificationDots.collectAsState()
            val dotPackages by notificationDots.packages.collectAsState()
            val lockPortrait by settingsVm.lockPortrait.collectAsState()
            val settingsThemeMode by settingsVm.settingsThemeMode.collectAsState()
            val categoryIcons by settingsVm.categoryIcons.collectAsState()
            val menuAppearance by settingsVm.menuAppearance.collectAsState()
            val baseBorder by settingsVm.baseBorderColor.collectAsState()
            val baseContent by settingsVm.baseContentColor.collectAsState()
            val baseLook by settingsVm.baseLook.collectAsState()
            androidx.compose.runtime.SideEffect {
                com.bisc.flauncher.ui.home.dock.BaseColors.look = baseLook
                com.bisc.flauncher.ui.home.dock.BaseColors.border = baseBorder
                com.bisc.flauncher.ui.home.dock.BaseColors.content = baseContent
            }
            val menuCorner by settingsVm.menuCornerPercent.collectAsState()
            val chosenMotion by settingsVm.motionLevel.collectAsState()
            val savedMotionPrefs by settingsVm.motionPrefs.collectAsState()
            // The accessibility mode leaves out the purely decorative motion; the saved choices stay as they are.
            val motionPrefs = if (accessibilityMode) savedMotionPrefs.copy(pageDepth = false, gestureRipples = false, logoShape = false) else savedMotionPrefs
            val designEffects by settingsVm.designEffects.collectAsState()
            // Android's "Remove animations" wins over the launcher's own choice; re-read on every return.
            var systemAnimationsOff by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(com.bisc.flauncher.ui.systemAnimationsOff(this)) }
            androidx.lifecycle.compose.LifecycleResumeEffect(Unit) {
                systemAnimationsOff = com.bisc.flauncher.ui.systemAnimationsOff(this@MainActivity)
                onPauseOrDispose { }
            }
            val motion = if (systemAnimationsOff) com.bisc.flauncher.ui.MotionLevel.OFF else chosenMotion
            com.bisc.flauncher.ui.TouchOrigin.launchZoom = motion != com.bisc.flauncher.ui.MotionLevel.OFF && motionPrefs.appZoom
            androidx.compose.runtime.LaunchedEffect(lockPortrait) {
                requestedOrientation = if (lockPortrait) android.content.pm.ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                    else android.content.pm.ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            }
            val accentColor by settingsVm.accentColor.collectAsState()
            // New lambda identity whenever either input changes, so LocalIconSizeResolver consumers
            // (AppIconCell) recompose - a StateFlow's plain .value read wouldn't do that on its own.
            val iconSizeResolver = androidx.compose.runtime.remember(globalIconSizePercent, appOverridesForIconSize, accessibilityMode) {
                val boost = if (accessibilityMode) com.bisc.flauncher.ui.AccessibilityMode.ICON_SCALE else 1f
                { componentName: String ->
                    val percent = appOverridesForIconSize[componentName]?.iconSizePercent ?: globalIconSizePercent
                    percent / 100f * boost
                }
            }
            val navController = rememberNavController()
            // Counts visits of the settings' overview pages for the quick access in the settings search.
            androidx.compose.runtime.DisposableEffect(navController) {
                val listener = androidx.navigation.NavController.OnDestinationChangedListener { _, destination, _ ->
                    com.bisc.flauncher.ui.settings.SettingsQuickAccess.recordVisit(this@MainActivity, destination.route)
                }
                navController.addOnDestinationChangedListener(listener)
                onDispose { navController.removeOnDestinationChangedListener(listener) }
            }
            androidx.compose.runtime.LaunchedEffect(openSettingsRequest) {
                if (openSettingsRequest > 0) {
                    val route = navController.currentBackStackEntryFlow.first().destination.route
                    if (route == null || !route.startsWith("settings")) navController.navigate("settings")
                }
            }
            androidx.compose.runtime.LaunchedEffect(incomingRequest) {
                val incoming = incomingIntent ?: return@LaunchedEffect
                incomingIntent = null
                val found = com.bisc.flauncher.util.IncomingExtension.read(this@MainActivity, incoming)
                if (found == null) {
                    android.widget.Toast.makeText(this@MainActivity, R.string.incoming_unknown, android.widget.Toast.LENGTH_LONG).show()
                    return@LaunchedEffect
                }
                com.bisc.flauncher.util.IncomingExtension.pending.value = found
                navController.popBackStack("home", inclusive = false)
                navController.navigate("settings")
                navController.navigate("settings/appearance")
                navController.navigate(
                    if (found.kind == com.bisc.flauncher.util.IncomingExtension.Kind.DESIGN) "settings/appearance/designs" else "settings/wallpaper_packs"
                )
            }
            // The Home button leaves the launcher's own settings too, like any other app.
            androidx.compose.runtime.LaunchedEffect(homeButtonPressCount) {
                if (homeButtonPressCount > 0) navController.popBackStack("home", inclusive = false)
            }

            val launcherDark = when (theme) {
                com.bisc.flauncher.ui.theme.ThemePreference.DARK -> true
                com.bisc.flauncher.ui.theme.ThemePreference.LIGHT -> false
                else -> androidx.compose.foundation.isSystemInDarkTheme()
            }
            // In the settings, the bar icons follow the settings' own color mode.
            val currentRoute = navController.currentBackStackEntryAsState().value?.destination?.route
            // Back home, the settings lock again.
            // Only once the settings are fully gone: while they still slide away (back swipe, Home)
            // they would otherwise lock themselves and ask for the unlock on the way out.
            val visibleEntries by navController.visibleEntries.collectAsState()
            val settingsVisible = visibleEntries.any { it.destination.route?.startsWith("settings") == true }
            androidx.compose.runtime.LaunchedEffect(settingsVisible, currentRoute) {
                if (!settingsVisible && currentRoute != null && !currentRoute.startsWith("settings")) com.bisc.flauncher.ui.settings.SettingsLock.unlocked = false
            }
            // Locked while away in another app: back to the home screen, not to the lock page.
            androidx.compose.runtime.LaunchedEffect(com.bisc.flauncher.ui.settings.SettingsLock.closeLocked) {
                if (com.bisc.flauncher.ui.settings.SettingsLock.closeLocked) {
                    if (navController.currentDestination?.route?.startsWith("settings") == true) navController.popBackStack("home", inclusive = false)
                    com.bisc.flauncher.ui.settings.SettingsLock.closeLocked = false
                }
            }
            val darkTheme = if (currentRoute?.startsWith("settings") == true)
                com.bisc.flauncher.ui.theme.settingsDark(settingsThemeMode, launcherDark) else launcherDark
            androidx.compose.runtime.DisposableEffect(darkTheme) {
                enableEdgeToEdge(
                    statusBarStyle = androidx.activity.SystemBarStyle.auto(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT) { darkTheme },
                    navigationBarStyle = androidx.activity.SystemBarStyle.auto(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT) { darkTheme }
                )
                onDispose { }
            }
            androidx.compose.runtime.CompositionLocalProvider(
                com.bisc.flauncher.ui.home.LocalAppIconLoader provides appIconLoader,
                com.bisc.flauncher.ui.home.LocalIconSizeResolver provides iconSizeResolver,
                com.bisc.flauncher.ui.home.LocalIconShape provides globalIconShape,
                com.bisc.flauncher.ui.settings.LocalShowSettingsTips provides showSettingsTips,
                com.bisc.flauncher.ui.home.LocalNotificationDots provides (if (dotsOn) dotPackages else emptySet()),
                com.bisc.flauncher.ui.LocalMotion provides motion,
                com.bisc.flauncher.ui.LocalMotionPrefs provides motionPrefs,
                com.bisc.flauncher.ui.theme.LocalDesignEffects provides designEffects,
                com.bisc.flauncher.ui.theme.LocalSettingsThemeMode provides settingsThemeMode,
                com.bisc.flauncher.ui.home.search.LocalCategoryIcons provides categoryIcons,
                com.bisc.flauncher.ui.home.LocalMenuAppearance provides menuAppearance,
                com.bisc.flauncher.ui.home.LocalMenuCornerPercent provides (menuCorner ?: com.bisc.flauncher.ui.home.DEFAULT_MENU_CORNER)
            ) {
            FLauncherTheme(themePreference = theme, fontPreference = font, accentColor = accentColor) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    val navMotion = if (motionPrefs.settingsSlide) motion else com.bisc.flauncher.ui.MotionLevel.OFF
                    // On wide tablets the settings' sections stay on the left, over the pages.
                    androidx.compose.foundation.layout.Box(modifier = Modifier.fillMaxSize()) {
                    NavHost(
                        navController = navController,
                        startDestination = "home",
                        enterTransition = {
                            if (navMotion == com.bisc.flauncher.ui.MotionLevel.OFF) androidx.compose.animation.EnterTransition.None
                            else androidx.compose.animation.slideInHorizontally(androidx.compose.animation.core.tween(320, easing = com.bisc.flauncher.ui.EmphasizedEasing)) { it / 5 } +
                                androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(220))
                        },
                        exitTransition = {
                            if (navMotion == com.bisc.flauncher.ui.MotionLevel.OFF) androidx.compose.animation.ExitTransition.None
                            else androidx.compose.animation.scaleOut(androidx.compose.animation.core.tween(320, easing = com.bisc.flauncher.ui.EmphasizedEasing), targetScale = 0.96f) +
                                androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(220))
                        },
                        popEnterTransition = {
                            if (navMotion == com.bisc.flauncher.ui.MotionLevel.OFF) androidx.compose.animation.EnterTransition.None
                            else androidx.compose.animation.scaleIn(androidx.compose.animation.core.tween(320, easing = com.bisc.flauncher.ui.EmphasizedEasing), initialScale = 0.96f) +
                                androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(220))
                        },
                        popExitTransition = {
                            if (navMotion == com.bisc.flauncher.ui.MotionLevel.OFF) androidx.compose.animation.ExitTransition.None
                            else androidx.compose.animation.slideOutHorizontally(androidx.compose.animation.core.tween(280, easing = com.bisc.flauncher.ui.EmphasizedEasing)) { it / 5 } +
                                androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(200))
                        }
                    ) {
                        composable("home") {
                            com.bisc.flauncher.ui.home.AppMenuProvider(
                                onEdit = { component -> navController.navigate("settings/apps/edit/" + android.net.Uri.encode(component.flattenToString())) }
                            ) {
                            HomeScreen(
                                onNavigateToSettings = { route ->
                                    // Deeper screens open on top of the settings start page, so back
                                    // and Back leads through it as usual.
                                    if (route != "settings") navController.navigate("settings")
                                    navController.navigate(route)
                                },
                                homeButtonPressCount = homeButtonPressCount
                            )
                            }
                        }
                        settingsComposable("settings") {
                            SettingsListScreen(
                                navController = navController,
                                onBack = { navController.popBackStack() },
                                onNavigate = { route -> navController.navigate("settings/$route") }
                            )
                        }
                        settingsComposable(com.bisc.flauncher.ui.settings.SETTINGS_FIND_ROUTE) {
                            com.bisc.flauncher.ui.settings.SettingsFindScreen(navController = navController, onBack = { navController.popBackStack() })
                        }
                        settingsComposable("settings/appearance") {
                            SettingsAppearanceScreen(
                                navController = navController,
                                onBack = { navController.popBackStack() },
                                onNavigate = { route -> navController.navigate("settings/$route") }
                            )
                        }
                        settingsComposable("settings/appearance/background") {
                            com.bisc.flauncher.ui.settings.SettingsGlobalBackgroundScreen(navController = navController, onBack = { navController.popBackStack() })
                        }
                        settingsComposable("settings/search") {
                            com.bisc.flauncher.ui.settings.SettingsSearchHubScreen(navController = navController, onBack = { navController.popBackStack() })
                        }
                        settingsComposable("settings/search/look") {
                            SettingsSearchFullScreen(navController = navController, onBack = { navController.popBackStack() })
                        }
                        settingsComposable("settings/search/fields") {
                            com.bisc.flauncher.ui.settings.SettingsSearchFieldsScreen(navController = navController, onBack = { navController.popBackStack() })
                        }
                        settingsComposable("settings/search/fields/dock") {
                            com.bisc.flauncher.ui.settings.SettingsSearchFieldsScreen(navController = navController, onBack = { navController.popBackStack() }, open = com.bisc.flauncher.data.model.SearchBars.DOCK)
                        }
                        settingsComposable("settings/search/entries") {
                            com.bisc.flauncher.ui.settings.SettingsSearchEntriesScreen(navController = navController, onBack = { navController.popBackStack() })
                        }
                        // Ways in from the settings search and shortcuts: the stack, opened on that part.
                        listOf("page" to "page", "field" to "search_field", "panel" to "search_panel", "rail" to "rail", "results" to "results", "bubble" to "bubble", "keyboard" to "keyboard").forEach { (route, element) ->
                            settingsComposable("settings/search/$route") {
                                SettingsSearchFullScreen(navController = navController, onBack = { navController.popBackStack() }, startElement = element)
                            }
                        }
                        settingsComposable("settings/search/favorites") {
                            com.bisc.flauncher.ui.settings.SettingsSearchFavoritesScreen(navController = navController, onBack = { navController.popBackStack() })
                        }
                        settingsComposable("settings/search/web") {
                            com.bisc.flauncher.ui.settings.SettingsSearchWebScreen(navController = navController, onBack = { navController.popBackStack() })
                        }
                        settingsComposable("settings/search/ai") {
                            com.bisc.flauncher.ui.settings.SettingsSearchWebScreen(navController = navController, onBack = { navController.popBackStack() }, part = com.bisc.flauncher.ui.settings.CommandPart.AI)
                        }
                        settingsComposable("settings/system/browser") {
                            com.bisc.flauncher.ui.settings.SettingsOpenWithScreen(com.bisc.flauncher.ui.settings.OpenWithKind.BROWSER, navController = navController, onBack = { navController.popBackStack() })
                        }
                        settingsComposable("settings/system/maps") {
                            com.bisc.flauncher.ui.settings.SettingsOpenWithScreen(com.bisc.flauncher.ui.settings.OpenWithKind.MAPS, navController = navController, onBack = { navController.popBackStack() })
                        }
                        settingsComposable("settings/search/behavior") {
                            com.bisc.flauncher.ui.settings.SettingsSearchBehaviorScreen(navController = navController, onBack = { navController.popBackStack() })
                        }
                        settingsComposable("settings/pages") {
                            SettingsPagesScreen(
                                navController = navController,
                                onBack = { navController.popBackStack() },
                                onOpenPage = { page ->
                                    when {
                                        page.kind == com.bisc.flauncher.data.model.LauncherPageKind.ROWS && page.isHome ->
                                            navController.navigate("settings/pages/${page.id}/home")
                                        page.kind == com.bisc.flauncher.data.model.LauncherPageKind.ROWS ->
                                            navController.navigate("settings/pages/${page.id}")
                                        page.kind == com.bisc.flauncher.data.model.LauncherPageKind.APP_LIST ->
                                            navController.navigate("settings/app_overview")
                                        page.kind == com.bisc.flauncher.data.model.LauncherPageKind.SEARCH ->
                                            navController.navigate("settings/search/look")
                                        page.kind == com.bisc.flauncher.data.model.LauncherPageKind.APP_GRID ->
                                            navController.navigate("settings/app_grid")
                                        page.kind == com.bisc.flauncher.data.model.LauncherPageKind.CATEGORIES ->
                                            navController.navigate("settings/categories")
                                    }
                                }
                            )
                        }
                        settingsComposable(
                            "settings/pages/{pageId}",
                            arguments = listOf(navArgument("pageId") { type = NavType.LongType })
                        ) { backStackEntry ->
                            val pageId = backStackEntry.arguments?.getLong("pageId") ?: return@settingsComposable
                            com.bisc.flauncher.ui.settings.SettingsHomeStackScreen(pageId = pageId, navController = navController, onBack = { navController.popBackStack() })
                        }
                        settingsComposable(
                            "settings/pages/{pageId}/home",
                            arguments = listOf(navArgument("pageId") { type = NavType.LongType })
                        ) { backStackEntry ->
                            val pageId = backStackEntry.arguments?.getLong("pageId") ?: return@settingsComposable
                            com.bisc.flauncher.ui.settings.SettingsHomeStackScreen(pageId = pageId, navController = navController, onBack = { navController.popBackStack() })
                        }
                        settingsComposable(
                            "settings/pages/{pageId}/appearance",
                            arguments = listOf(navArgument("pageId") { type = NavType.LongType })
                        ) { backStackEntry ->
                            val pageId = backStackEntry.arguments?.getLong("pageId") ?: return@settingsComposable
                            com.bisc.flauncher.ui.settings.SettingsHomeStackScreen(pageId = pageId, navController = navController, onBack = { navController.popBackStack() }, startElement = "page")
                        }
                        settingsComposable(
                            "settings/pages/{pageId}/home/appearance",
                            arguments = listOf(navArgument("pageId") { type = NavType.LongType })
                        ) { backStackEntry ->
                            val pageId = backStackEntry.arguments?.getLong("pageId") ?: return@settingsComposable
                            com.bisc.flauncher.ui.settings.SettingsHomeStackScreen(pageId = pageId, navController = navController, onBack = { navController.popBackStack() }, startElement = "page")
                        }
                        settingsComposable(
                            "settings/pages/{pageId}/home/layout",
                            arguments = listOf(navArgument("pageId") { type = NavType.LongType })
                        ) { backStackEntry ->
                            val pageId = backStackEntry.arguments?.getLong("pageId") ?: return@settingsComposable
                            com.bisc.flauncher.ui.settings.SettingsHomeStackScreen(pageId = pageId, navController = navController, onBack = { navController.popBackStack() })
                        }
                        settingsComposable(
                            "settings/pages/{pageId}/home/panel",
                            arguments = listOf(navArgument("pageId") { type = NavType.LongType })
                        ) { backStackEntry ->
                            val pageId = backStackEntry.arguments?.getLong("pageId") ?: return@settingsComposable
                            com.bisc.flauncher.ui.settings.SettingsHomeStackScreen(pageId = pageId, navController = navController, onBack = { navController.popBackStack() }, startElement = "panel")
                        }
                        settingsComposable(
                            "settings/pages/{pageId}/home/panel/look",
                            arguments = listOf(navArgument("pageId") { type = NavType.LongType })
                        ) { backStackEntry ->
                            val pageId = backStackEntry.arguments?.getLong("pageId") ?: return@settingsComposable
                            com.bisc.flauncher.ui.settings.SettingsHomeStackScreen(pageId = pageId, navController = navController, onBack = { navController.popBackStack() }, startElement = "panel")
                        }
                        settingsComposable(
                            "settings/pages/{pageId}/home/panel/elements",
                            arguments = listOf(navArgument("pageId") { type = NavType.LongType })
                        ) { backStackEntry ->
                            val pageId = backStackEntry.arguments?.getLong("pageId") ?: return@settingsComposable
                            com.bisc.flauncher.ui.settings.SettingsHomeStackScreen(pageId = pageId, navController = navController, onBack = { navController.popBackStack() }, startElement = "panel")
                        }
                        settingsComposable(
                            "settings/pages/{pageId}/home/layout/dock",
                            arguments = listOf(navArgument("pageId") { type = NavType.LongType })
                        ) { backStackEntry ->
                            val pageId = backStackEntry.arguments?.getLong("pageId") ?: return@settingsComposable
                            com.bisc.flauncher.ui.settings.SettingsHomeStackScreen(pageId = pageId, navController = navController, onBack = { navController.popBackStack() }, startElement = "dock")
                        }
                        settingsComposable(
                            "settings/pages/{pageId}/home/layout/dock/look",
                            arguments = listOf(navArgument("pageId") { type = NavType.LongType })
                        ) { backStackEntry ->
                            val pageId = backStackEntry.arguments?.getLong("pageId") ?: return@settingsComposable
                            com.bisc.flauncher.ui.settings.SettingsHomeStackScreen(pageId = pageId, navController = navController, onBack = { navController.popBackStack() }, startElement = "dock")
                        }
                        settingsComposable(
                            "settings/pages/{pageId}/home/layout/dock/visibility",
                            arguments = listOf(navArgument("pageId") { type = NavType.LongType })
                        ) { backStackEntry ->
                            val pageId = backStackEntry.arguments?.getLong("pageId") ?: return@settingsComposable
                            com.bisc.flauncher.ui.settings.SettingsHomeStackScreen(pageId = pageId, navController = navController, onBack = { navController.popBackStack() }, startElement = "dock")
                        }
                        settingsComposable(
                            "settings/pages/{pageId}/home/layout/dock/elements",
                            arguments = listOf(navArgument("pageId") { type = NavType.LongType })
                        ) { backStackEntry ->
                            val pageId = backStackEntry.arguments?.getLong("pageId") ?: return@settingsComposable
                            com.bisc.flauncher.ui.settings.SettingsHomeStackScreen(pageId = pageId, navController = navController, onBack = { navController.popBackStack() }, startElement = "dock")
                        }
                        settingsComposable(
                            "settings/pages/{pageId}/icon",
                            arguments = listOf(navArgument("pageId") { type = NavType.LongType })
                        ) { backStackEntry ->
                            val pageId = backStackEntry.arguments?.getLong("pageId") ?: return@settingsComposable
                            SettingsPageIconScreen(pageId = pageId, navController = navController, onBack = { navController.popBackStack() })
                        }
                        settingsComposable(
                            "settings/pages/{pageId}/rows/{rowId}",
                            arguments = listOf(
                                navArgument("pageId") { type = NavType.LongType },
                                navArgument("rowId") { type = NavType.LongType }
                            )
                        ) { backStackEntry ->
                            val pageId = backStackEntry.arguments?.getLong("pageId") ?: return@settingsComposable
                            val rowId = backStackEntry.arguments?.getLong("rowId") ?: return@settingsComposable
                            SettingsWidgetRowEditScreen(
                                pageId = pageId,
                                rowId = rowId,
                                navController = navController,
                                onBack = { navController.popBackStack() }
                            )
                        }
                        settingsComposable(
                            "settings/pages/{pageId}/rows/{rowId}/elementbox",
                            arguments = listOf(
                                navArgument("pageId") { type = NavType.LongType },
                                navArgument("rowId") { type = NavType.LongType }
                            )
                        ) { backStackEntry ->
                            val pageId = backStackEntry.arguments?.getLong("pageId") ?: return@settingsComposable
                            val rowId = backStackEntry.arguments?.getLong("rowId") ?: return@settingsComposable
                            com.bisc.flauncher.ui.settings.SettingsElementBoxEditScreen(
                                pageId = pageId,
                                rowId = rowId,
                                navController = navController,
                                onBack = { navController.popBackStack() }
                            )
                        }
                        settingsComposable("settings/app_overview") {
                            com.bisc.flauncher.ui.settings.SettingsAppOverviewScreen(navController = navController, onBack = { navController.popBackStack() })
                        }
                        // Ways in from the settings search and shortcuts: the stack, opened on that part.
                        listOf("page" to "page", "search_button" to "search_button", "section_letters" to "letters", "az_index" to "az_index", "scroll_bubble" to "scroll_bubble").forEach { (route, element) ->
                            settingsComposable("settings/app_overview/$route") {
                                com.bisc.flauncher.ui.settings.SettingsAppOverviewScreen(navController = navController, onBack = { navController.popBackStack() }, startElement = element)
                            }
                        }
                        settingsComposable("settings/system/widgets") {
                            com.bisc.flauncher.ui.settings.SettingsWidgetsScreen(navController = navController, onBack = { navController.popBackStack() })
                        }
                        settingsComposable("settings/appearance/designs") {
                            com.bisc.flauncher.ui.settings.SettingsDesignsScreen(navController = navController, onBack = { navController.popBackStack() })
                        }
                        settingsComposable("settings/appearance/widget_paging") {
                            com.bisc.flauncher.ui.settings.SettingsPartPageScreen(com.bisc.flauncher.ui.settings.ShapePart.WIDGET_ARROWS, navController = navController, onBack = { navController.popBackStack() })
                        }
                        settingsComposable("settings/app_grid") {
                            com.bisc.flauncher.ui.settings.SettingsAppGridScreen(navController = navController, onBack = { navController.popBackStack() })
                        }
                        listOf("page", "grid", "search_field", "search_panel").forEach { element ->
                            settingsComposable("settings/app_grid/$element") {
                                com.bisc.flauncher.ui.settings.SettingsAppGridScreen(navController = navController, onBack = { navController.popBackStack() }, startElement = element)
                            }
                        }
                        settingsComposable("settings/permissions") {
                            SettingsPermissionsScreen(navController = navController, onBack = { navController.popBackStack() })
                        }
                        settingsComposable("settings/swipe_zones") {
                            com.bisc.flauncher.ui.settings.SwipeZonesScreen(navController = navController, onBack = { navController.popBackStack() })
                        }
                        settingsComposable("settings/gestures") {
                            SettingsGesturesScreen(navController = navController, onBack = { navController.popBackStack() })
                        }
                        settingsComposable(
                            "settings/gestures/{gesture}",
                            arguments = listOf(navArgument("gesture") { type = NavType.StringType })
                        ) { backStackEntry ->
                            SettingsGesturesScreen(navController = navController, onBack = { navController.popBackStack() }, startElement = "g_" + backStackEntry.arguments?.getString("gesture").orEmpty())
                        }
                        settingsComposable(
                            "settings/apps/edit/{component}",
                            arguments = listOf(navArgument("component") { type = NavType.StringType })
                        ) { backStackEntry ->
                            val component = backStackEntry.arguments?.getString("component") ?: return@settingsComposable
                            com.bisc.flauncher.ui.settings.SettingsAppEditRoute(component = component, navController = navController, onBack = { navController.popBackStack() })
                        }
                        settingsComposable("settings/apps") {
                            SettingsAppsScreen(
                                navController = navController,
                                onBack = { navController.popBackStack() },
                                onNavigate = { route -> navController.navigate("settings/apps/$route") }
                            )
                        }
                        settingsComposable("settings/appearance/icons") {
                            SettingsAppsScreen(navController = navController, onBack = { navController.popBackStack() }, startElement = "all")
                        }
                        settingsComposable("settings/about") {
                            com.bisc.flauncher.ui.settings.SettingsAboutScreen(navController = navController, onBack = { navController.popBackStack() })
                        }
                        settingsComposable("settings/system") {
                            com.bisc.flauncher.ui.settings.SettingsSystemScreen(
                                navController = navController,
                                onBack = { navController.popBackStack() },
                                onNavigate = { route -> navController.navigate("settings/$route") }
                            )
                        }
                        settingsComposable("settings/appearance/colors") {
                            com.bisc.flauncher.ui.settings.SettingsLooksStackScreen(navController = navController, onBack = { navController.popBackStack() })
                        }
                        // Colors & shapes opened on one part, e.g. from the search fields.
                        listOf("part_SEARCH_BAR", "part_SEARCH_PANEL").forEach { element ->
                            settingsComposable("settings/appearance/colors/$element") {
                                com.bisc.flauncher.ui.settings.SettingsLooksStackScreen(navController = navController, onBack = { navController.popBackStack() }, startElement = element)
                            }
                        }
                        settingsComposable("settings/appearance/menus") {
                            com.bisc.flauncher.ui.settings.SettingsPartPageScreen(com.bisc.flauncher.ui.settings.ShapePart.MENUS, navController = navController, onBack = { navController.popBackStack() })
                        }
                        settingsComposable("settings/appearance/corners") {
                            com.bisc.flauncher.ui.settings.SettingsLooksStackScreen(navController = navController, onBack = { navController.popBackStack() }, startElement = "all")
                        }
                        settingsComposable("settings/wallpaper_packs") {
                            com.bisc.flauncher.ui.settings.SettingsWallpaperPacksScreen(navController = navController, onBack = { navController.popBackStack() })
                        }
                        settingsComposable("settings/appearance/statusbar") {
                            com.bisc.flauncher.ui.settings.SettingsStatusBarScreen(navController = navController, onBack = { navController.popBackStack() })
                        }
                        settingsComposable("settings/appearance/animations") {
                            com.bisc.flauncher.ui.settings.SettingsAnimationsScreen(navController = navController, onBack = { navController.popBackStack() })
                        }
                        settingsComposable("settings/folder") {
                            SettingsFolderScreen(navController = navController, onBack = { navController.popBackStack() })
                        }
                        settingsComposable("settings/folder/global") {
                            com.bisc.flauncher.ui.settings.SettingsFolderGlobalScreen(navController = navController, onBack = { navController.popBackStack() })
                        }
                        settingsComposable(
                            "settings/folder/{folderId}",
                            arguments = listOf(navArgument("folderId") { type = NavType.LongType })
                        ) { backStackEntry ->
                            val folderId = backStackEntry.arguments?.getLong("folderId") ?: return@settingsComposable
                            SettingsFolderEditScreen(folderId = folderId, navController = navController, onBack = { navController.popBackStack() })
                        }
                        settingsComposable(
                            "settings/folder/{folderId}/{part}",
                            arguments = listOf(navArgument("folderId") { type = NavType.LongType }, navArgument("part") { type = NavType.StringType })
                        ) { backStackEntry ->
                            val folderId = backStackEntry.arguments?.getLong("folderId") ?: return@settingsComposable
                            // The old pages of a folder: its stack, opened on that part.
                            val element = when (backStackEntry.arguments?.getString("part")?.lowercase()) {
                                "tile" -> "icon"
                                "open" -> "window"
                                "content" -> "content"
                                else -> "folder"
                            }
                            SettingsFolderEditScreen(folderId = folderId, navController = navController, onBack = { navController.popBackStack() }, startElement = element)
                        }
                        settingsComposable(
                            "settings/folder/{folderId}/widget/{itemId}",
                            arguments = listOf(navArgument("folderId") { type = NavType.LongType }, navArgument("itemId") { type = NavType.LongType })
                        ) { backStackEntry ->
                            val folderId = backStackEntry.arguments?.getLong("folderId") ?: return@settingsComposable
                            val itemId = backStackEntry.arguments?.getLong("itemId") ?: return@settingsComposable
                            com.bisc.flauncher.ui.settings.SettingsFolderWidgetEditScreen(folderId = folderId, itemId = itemId, navController = navController, onBack = { navController.popBackStack() })
                        }
                        settingsComposable("settings/elements") {
                            com.bisc.flauncher.ui.settings.SettingsElementsScreen(navController = navController, onBack = { navController.popBackStack() })
                        }
                        settingsComposable("settings/elements/addresses") {
                            com.bisc.flauncher.ui.settings.SettingsAddressesScreen(navController = navController, onBack = { navController.popBackStack() })
                        }
                        settingsComposable(
                            "settings/elements/addresses/{targetId}",
                            arguments = listOf(navArgument("targetId") { type = NavType.LongType })
                        ) { backStackEntry ->
                            val targetId = backStackEntry.arguments?.getLong("targetId") ?: return@settingsComposable
                            com.bisc.flauncher.ui.settings.SettingsAddressDetailScreen(targetId = targetId, navController = navController, onBack = { navController.popBackStack() })
                        }
                        settingsComposable("settings/elements/links") {
                            com.bisc.flauncher.ui.settings.SettingsLinksScreen(navController = navController, onBack = { navController.popBackStack() })
                        }
                        settingsComposable(
                            "settings/elements/links/{websiteId}",
                            arguments = listOf(navArgument("websiteId") { type = NavType.LongType })
                        ) { backStackEntry ->
                            val websiteId = backStackEntry.arguments?.getLong("websiteId") ?: return@settingsComposable
                            com.bisc.flauncher.ui.settings.SettingsLinkDetailScreen(websiteId = websiteId, navController = navController, onBack = { navController.popBackStack() })
                        }
                        settingsComposable("settings/elements/categories") {
                            com.bisc.flauncher.ui.settings.SettingsCategoriesScreen(navController = navController, onBack = { navController.popBackStack() })
                        }
                        settingsComposable(
                            "settings/elements/categories/{categoryId}",
                            arguments = listOf(navArgument("categoryId") { type = NavType.LongType })
                        ) { backStackEntry ->
                            val categoryId = backStackEntry.arguments?.getLong("categoryId") ?: return@settingsComposable
                            com.bisc.flauncher.ui.settings.SettingsCategoryDetailScreen(categoryId = categoryId, navController = navController, onBack = { navController.popBackStack() })
                        }
                        settingsComposable(
                            "settings/elements/categories/{categoryId}/{part}",
                            arguments = listOf(navArgument("categoryId") { type = NavType.LongType }, navArgument("part") { type = NavType.StringType })
                        ) { backStackEntry ->
                            val categoryId = backStackEntry.arguments?.getLong("categoryId") ?: return@settingsComposable
                            // The old pages of a category: its stack, opened on that part.
                            val element = when (backStackEntry.arguments?.getString("part")?.lowercase()) {
                                "tile" -> "icon"
                                "content" -> "card"
                                else -> "category"
                            }
                            com.bisc.flauncher.ui.settings.SettingsCategoryDetailScreen(categoryId = categoryId, navController = navController, onBack = { navController.popBackStack() }, startElement = element)
                        }
                        settingsComposable("settings/categories") {
                            com.bisc.flauncher.ui.settings.SettingsCategoriesPageScreen(navController = navController, onBack = { navController.popBackStack() })
                        }
                        settingsComposable("settings/categories/page") {
                            com.bisc.flauncher.ui.settings.SettingsCategoriesPageScreen(navController = navController, onBack = { navController.popBackStack() }, startElement = "page")
                        }
                        // Ways in to one part, e.g. from Colors & corners.
                        listOf("header", "chips", "search_field", "cards").forEach { element ->
                            settingsComposable("settings/categories/$element") {
                                com.bisc.flauncher.ui.settings.SettingsCategoriesPageScreen(navController = navController, onBack = { navController.popBackStack() }, startElement = element)
                            }
                        }
                        settingsComposable("settings/elements/actionbuttons") {
                            com.bisc.flauncher.ui.settings.SettingsActionButtonsScreen(navController = navController, onBack = { navController.popBackStack() })
                        }
                        settingsComposable(
                            "settings/elements/actionbuttons/{buttonId}",
                            arguments = listOf(navArgument("buttonId") { type = NavType.LongType })
                        ) { backStackEntry ->
                            val buttonId = backStackEntry.arguments?.getLong("buttonId") ?: return@settingsComposable
                            com.bisc.flauncher.ui.settings.SettingsActionButtonDetailScreen(buttonId = buttonId, navController = navController, onBack = { navController.popBackStack() })
                        }
                    }
                    com.bisc.flauncher.ui.settings.SettingsSideRail(navController)
                    }
                }
            }
            }
        }
    }
}

/** A settings destination: drawn in the settings' own color mode. */
private fun androidx.navigation.NavGraphBuilder.settingsComposable(
    route: String,
    arguments: List<androidx.navigation.NamedNavArgument> = emptyList(),
    content: @androidx.compose.runtime.Composable androidx.compose.animation.AnimatedContentScope.(androidx.navigation.NavBackStackEntry) -> Unit
) = composable(route, arguments) { entry ->
    com.bisc.flauncher.ui.theme.SettingsThemed {
        com.bisc.flauncher.ui.theme.SettingsAreaTheme(com.bisc.flauncher.ui.theme.settingsAreaFor(route)) {
            // Room for the sections on the left where there are any (wide tablets), none on phones.
            androidx.compose.foundation.layout.Box(
                modifier = Modifier.padding(start = com.bisc.flauncher.ui.settings.settingsSideRailWidth())
            ) {
                if (com.bisc.flauncher.ui.settings.SettingsLock.enabled && !com.bisc.flauncher.ui.settings.SettingsLock.unlocked) {
                    com.bisc.flauncher.ui.settings.SettingsLockGate()
                } else content(entry)
            }
        }
    }
}
