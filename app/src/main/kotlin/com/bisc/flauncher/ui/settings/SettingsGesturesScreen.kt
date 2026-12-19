package com.bisc.flauncher.ui.settings

import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import android.content.ComponentName
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SwipeDown
import androidx.compose.material.icons.filled.Pinch
import androidx.compose.material.icons.filled.SwipeUp
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.material.icons.filled.Timer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Spacer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.bisc.flauncher.R
import com.bisc.flauncher.data.model.AppInfo
import com.bisc.flauncher.data.model.DockVisibilityMode
import com.bisc.flauncher.data.model.GestureAction
import com.bisc.flauncher.data.model.GestureActionType
import com.bisc.flauncher.data.model.HomeGesture
import com.bisc.flauncher.data.model.LauncherPage
import com.bisc.flauncher.ui.pageLabel
import com.bisc.flauncher.ui.home.dock.AppShortcutPickerDialog
import com.bisc.flauncher.ui.home.dock.PagePickerSheet
import com.bisc.flauncher.ui.home.dock.ShortcutSourceAppSheet

/**
 * The gestures as a card stack that opens on the list: one part per gesture with what it does, and
 * the screen showing a hand doing the chosen gesture. A gesture the Dock or the Panel takes says so
 * and links to it. Everything is a draft until Save.
 */
@Composable
fun SettingsGesturesScreen(navController: NavController, onBack: () -> Unit, startElement: String? = null, viewModel: SettingsViewModel = hiltViewModel()) {
    val home: com.bisc.flauncher.ui.home.HomeViewModel = hiltViewModel()
    val stack: StackDraft = androidx.lifecycle.viewmodel.compose.viewModel()
    val saved by viewModel.gestureActions.collectAsState()
    val labeledApps by viewModel.labeledApps.collectAsState()
    val allPages by viewModel.allPages.collectAsState()
    val categories by viewModel.categories.collectAsState()
    val homeDockRow by viewModel.homeDockRow.collectAsState()
    val homePanelRow by viewModel.homePanelRow.collectAsState()
    val shortcutAppPickerOpen by viewModel.shortcutAppPickerOpen.collectAsState()
    val shortcutPickerForApp by viewModel.shortcutPickerForApp.collectAsState()
    val availableShortcuts by viewModel.availableShortcuts.collectAsState()
    var pickingAppFor by remember { mutableStateOf<HomeGesture?>(null) }
    var pickingPageFor by remember { mutableStateOf<HomeGesture?>(null) }
    var pickingCategoryFor by remember { mutableStateOf<HomeGesture?>(null) }
    var pendingShortcutGesture by remember { mutableStateOf<HomeGesture?>(null) }

    val actions = HomeGesture.entries.associateWith { g ->
        stack.field("g_${g.name}", saved[g] ?: GestureAction.NONE) { viewModel.setGestureAction(g, it) }
    }
    val pages by home.pages.collectAsState()
    val homeId = pages.find { it.isHome }?.id ?: -1L
    val without by home.pagesWithoutDockPanel.collectAsState()
    val pageMap by home.pageMap.collectAsState()
    val endlessVertical by home.carouselEndlessVertical.collectAsState()
    // Taken by a page on the map, the Dock or the Panel on every page, or only on some.
    fun claim(g: HomeGesture) = com.bisc.flauncher.ui.home.gestureClaim(g, homeDockRow, homePanelRow, pages.map { it.id }, without.first, without.second, pageMap, endlessVertical)
    val zoneSet by home.swipeZones.collectAsState()
    // A swipe with zones does what each zone says; the zones screen shows where.
    fun zoned(g: HomeGesture): Boolean {
        val d = when (g) { HomeGesture.SWIPE_UP -> com.bisc.flauncher.data.model.SwipeDirection.UP; HomeGesture.SWIPE_DOWN -> com.bisc.flauncher.data.model.SwipeDirection.DOWN; else -> return false }
        return zoneSet.global[d]?.isPlain == false || zoneSet.pages.values.any { it[d]?.isPlain == false }
    }
    fun locked(g: HomeGesture): TakenBy? = if (zoned(g)) null else claim(g)?.takeIf { it.everywhere }?.owner?.let(TakenBy::of)
    fun partly(g: HomeGesture): TakenBy? = if (zoned(g)) null else claim(g)?.takeIf { !it.everywhere }?.owner?.let(TakenBy::of)
    val byDockSummary = stringResource(R.string.gesture_opens_dock)
    val byPanelSummary = stringResource(R.string.gesture_opens_panel)
    val toPageBelow = stringResource(R.string.gesture_opens_map_below)
    val toPageAbove = stringResource(R.string.gesture_opens_map_above)
    val takenSummary: (HomeGesture, TakenBy) -> String = { g, by ->
        when (by) {
            TakenBy.MAP -> if (g == HomeGesture.SWIPE_UP) toPageBelow else toPageAbove
            TakenBy.DOCK -> byDockSummary
            TakenBy.PANEL -> byPanelSummary
        }
    }
    fun pick(g: HomeGesture, type: GestureActionType) {
        when (type) {
            GestureActionType.APP -> pickingAppFor = g
            GestureActionType.SHORTCUT -> { pendingShortcutGesture = g; viewModel.openShortcutAppPicker() }
            GestureActionType.PAGE -> pickingPageFor = g
            GestureActionType.CATEGORY -> pickingCategoryFor = g
            else -> actions.getValue(g).value = GestureAction(type)
        }
    }
    val summaries = HomeGesture.entries.associateWith { g -> locked(g)?.let { takenSummary(g, it) } ?: gestureActionSummary(actions.getValue(g).value, allPages, labeledApps) }

    val elements = HomeGesture.entries.mapIndexed { i, g ->
        val taken = locked(g)
        val field = actions.getValue(g)
        StackElement(
            id = "g_${g.name}", number = i + 1,
            title = gestureLabel(g),
            summary = summaries.getValue(g),
            draftKeys = listOf("g_${g.name}")
        ) {
            if (taken != null) {
                PartIntro(stringResource(when (taken) { TakenBy.MAP -> R.string.gesture_taken_map; TakenBy.PANEL -> R.string.gesture_taken_panel; TakenBy.DOCK -> R.string.gesture_taken_dock }))
                SettingsPreferenceGroup {
                    SettingsPreference(
                        icon = null,
                        title = stringResource(when (taken) { TakenBy.MAP -> R.string.stack_set_up_map; TakenBy.PANEL -> R.string.stack_set_up_panel; TakenBy.DOCK -> R.string.stack_set_up_dock }),
                        onClick = { navController.navigate(when (taken) { TakenBy.MAP -> "settings/pages"; TakenBy.PANEL -> "settings/pages/$homeId/home/panel"; TakenBy.DOCK -> "settings/pages/$homeId/home/layout/dock" }) },
                        trailing = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null) }
                    )
                }
            } else {
                if (g == HomeGesture.SWIPE_UP || g == HomeGesture.SWIPE_DOWN) SettingsPreferenceGroup {
                    SettingsPreference(
                        icon = null,
                        title = stringResource(R.string.zones_title),
                        summary = if (zoned(g)) stringResource(R.string.zones_in_use) else null,
                        onClick = { navController.navigate("settings/swipe_zones") },
                        trailing = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null) }
                    )
                }
                partly(g)?.let { by -> PartIntro(stringResource(when (by) { TakenBy.MAP -> R.string.gesture_partly_map; TakenBy.PANEL -> R.string.gesture_partly_panel; TakenBy.DOCK -> R.string.gesture_partly_dock })) }
                SettingsPreferenceGroup(title = stringResource(R.string.settings_gesture_action_title), icon = Icons.Filled.TouchApp) {
                    GestureActionType.entries.forEach { type ->
                        RadioPreference(gestureActionTypeLabel(type), type, field.value.type, onSelect = { pick(g, it) })
                    }
                }
                val type = field.value.type
                if (type == GestureActionType.APP || type == GestureActionType.PAGE || type == GestureActionType.CATEGORY || type == GestureActionType.SHORTCUT) {
                    SettingsPreferenceGroup {
                        SettingsPreference(
                            icon = null,
                            title = summaries.getValue(g),
                            summary = stringResource(R.string.gestures_change_target),
                            onClick = { pick(g, type) },
                            trailing = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null) }
                        )
                    }
                }
            }
        }
    }

    val global by home.globalBackground.collectAsState()
    val background by remember(homeId) { home.pageBackgroundConfig(homeId) }.collectAsState(initial = global)
    val dark = com.bisc.flauncher.ui.home.search.rememberSurfaceIsDark(com.bisc.flauncher.data.model.ElementAppearance(fillMode = com.bisc.flauncher.data.model.ElementFillMode.NONE), stack.shownBackground(background))
    androidx.compose.runtime.CompositionLocalProvider(com.bisc.flauncher.ui.home.LocalSurfaceIsDark provides dark) {
        SettingsCardStackScreen(
            collection = true,
            title = stringResource(R.string.settings_section_gestures),
            navController = navController,
            onBack = onBack,
            draft = stack,
            elements = elements,
            startElement = startElement,
            firstCard = StackCard.ELEMENTS,
            listName = stringResource(R.string.settings_section_gestures),
            zoomable = false,
            // Plain light or dark: the hand is easiest to see there.
            backdrops = ElementBackdrops,
            listHeader = {
                Text(
                    stringResource(R.string.gestures_intro),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                )
            }
        ) { _, _ ->
            val ink = if (dark) Color.White else Color.Black
            val statusTop = replicaStatusHeight()
            val selectedId = LocalStackSelected.current
            val gesture = HomeGesture.entries.find { "g_${it.name}" == selectedId } ?: HomeGesture.entries.first()
            Box(Modifier.fillMaxSize()) {
                com.bisc.flauncher.ui.home.dock.BackgroundFill(stack.shownBackground(background), Modifier.fillMaxSize())
                GestureDemo(gesture, ink, Modifier.fillMaxSize().padding(top = statusTop))
                GestureZone(
                    gesture, zoneIcon(gesture), summaries.getValue(gesture), ink,
                    Modifier.align(Alignment.BottomCenter).padding(bottom = 48.dp).fillMaxWidth(0.7f)
                )
            }
        }
    }

    pickingCategoryFor?.let { g ->
        CategoryPickerSheet(
            categories = categories,
            onSelect = { category -> actions.getValue(g).value = GestureAction(GestureActionType.CATEGORY, category.id.toString()); pickingCategoryFor = null },
            onDismiss = { pickingCategoryFor = null },
            onCreate = { name ->
                viewModel.addCategory(name) { id -> actions.getValue(g).value = GestureAction(GestureActionType.CATEGORY, id.toString()) }
                pickingCategoryFor = null
            }
        )
    }
    pickingAppFor?.let { g ->
        ShortcutSourceAppSheet(
            apps = labeledApps,
            loadIcon = viewModel::loadIcon,
            onAppSelected = { app -> actions.getValue(g).value = GestureAction(GestureActionType.APP, app.componentName.flattenToString()); pickingAppFor = null },
            onDismiss = { pickingAppFor = null }
        )
    }
    pickingPageFor?.let { g ->
        PagePickerSheet(
            pages = allPages,
            onPageSelected = { page -> actions.getValue(g).value = GestureAction(GestureActionType.PAGE, page.id.toString()); pickingPageFor = null },
            onDismiss = { pickingPageFor = null }
        )
    }
    if (shortcutAppPickerOpen) {
        ShortcutSourceAppSheet(
            apps = com.bisc.flauncher.util.ProfileComponents.ownOnly(labeledApps),
            loadIcon = viewModel::loadIcon,
            onAppSelected = viewModel::selectShortcutSourceApp,
            onDismiss = viewModel::dismissShortcutAppPicker
        )
    }
    shortcutPickerForApp?.let { app ->
        AppShortcutPickerDialog(
            appLabel = app.label,
            shortcuts = availableShortcuts,
            loadIcon = viewModel::loadShortcutIcon,
            onShortcutSelected = { info ->
                pendingShortcutGesture?.let { g -> actions.getValue(g).value = GestureAction(GestureActionType.SHORTCUT, "${info.`package`}|${info.id}") }
                pendingShortcutGesture = null
                viewModel.dismissShortcutPicker()
            },
            onDismiss = { pendingShortcutGesture = null; viewModel.dismissShortcutPicker() }
        )
    }
}

/** One gesture on the start page replica: its symbol, its name and what it does. */
@Composable
private fun GestureZone(gesture: HomeGesture, icon: androidx.compose.ui.graphics.vector.ImageVector, summary: String, ink: Color, modifier: Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(24.dp))
            .background(ink.copy(alpha = 0.12f))
            .border(1.5.dp, ink.copy(alpha = 0.35f), RoundedCornerShape(24.dp))
            .padding(horizontal = 14.dp, vertical = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(icon, contentDescription = null, tint = ink, modifier = Modifier.size(36.dp))
        Text(gestureLabel(gesture), color = ink, style = MaterialTheme.typography.titleMedium, textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.padding(top = 6.dp))
        Text(summary, color = ink.copy(alpha = 0.8f), style = MaterialTheme.typography.bodyLarge, maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
    }
}

/** The gestures phone with every marker tappable, and the pickers that set what a gesture does.
 *  Shared by the gestures settings and the welcome tour. */
@Composable
internal fun EditableGestureList(viewModel: SettingsViewModel, home: com.bisc.flauncher.ui.home.HomeViewModel = hiltViewModel()) {
    val gestureActions by viewModel.gestureActions.collectAsState()
    // Unfiltered - a gesture already bound to an app keeps showing its.
    val labeledApps by viewModel.labeledApps.collectAsState()
    val browsableApps by viewModel.labeledApps.collectAsState()
    val allPages by viewModel.allPages.collectAsState()
    val homeDockRow by viewModel.homeDockRow.collectAsState()
    val homePanelRow by viewModel.homePanelRow.collectAsState()
    // Mirrors the reservation HomeScreen's detectHomeGestures actually enforces - a gesture claimed
    // by the Dock/Panel can't also be rebound here, shown locked with a reason instead of hidden.
    val carousel by home.pages.collectAsState()
    val without by home.pagesWithoutDockPanel.collectAsState()
    val pageMap by home.pageMap.collectAsState()
    val endlessVertical by home.carouselEndlessVertical.collectAsState()
    val byDock = stringResource(R.string.settings_gesture_locked_by_dock)
    val byPanel = stringResource(R.string.settings_gesture_locked_by_panel)
    val byMap = stringResource(R.string.settings_gesture_locked_by_map)
    val lockedReason: (HomeGesture) -> String? = { gesture ->
        com.bisc.flauncher.ui.home.gestureClaim(gesture, homeDockRow, homePanelRow, carousel.map { it.id }, without.first, without.second, pageMap, endlessVertical)
            ?.takeIf { it.everywhere }
            ?.let { when (it.owner) { com.bisc.flauncher.ui.home.GestureOwner.MAP -> byMap; com.bisc.flauncher.ui.home.GestureOwner.DOCK -> byDock; com.bisc.flauncher.ui.home.GestureOwner.PANEL -> byPanel } }
    }
    val shortcutAppPickerOpen by viewModel.shortcutAppPickerOpen.collectAsState()
    val shortcutPickerForApp by viewModel.shortcutPickerForApp.collectAsState()
    val availableShortcuts by viewModel.availableShortcuts.collectAsState()

    var editingGesture by remember { mutableStateOf<HomeGesture?>(null) }
    var pickingAppFor by remember { mutableStateOf<HomeGesture?>(null) }
    var pickingPageFor by remember { mutableStateOf<HomeGesture?>(null) }
    var pickingCategoryFor by remember { mutableStateOf<HomeGesture?>(null) }
    var pendingShortcutGesture by remember { mutableStateOf<HomeGesture?>(null) }

    // The hand shows the gesture last tapped; a tap on a free one also asks what it should do.
    var shown by remember { mutableStateOf(HomeGesture.SWIPE_UP) }
    val ink = MaterialTheme.colorScheme.onSurface
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
        ) { GestureDemo(shown, ink, Modifier.fillMaxSize()) }
        SettingsPreferenceGroup {
            HomeGesture.entries.forEach { gesture ->
                val locked = lockedReason(gesture)
                SettingsPreference(
                    icon = zoneIcon(gesture),
                    title = gestureLabel(gesture),
                    summary = locked ?: gestureActionSummary(gestureActions[gesture] ?: GestureAction.NONE, allPages, labeledApps),
                    onClick = { shown = gesture; if (locked == null) editingGesture = gesture },
                    trailing = null
                )
            }
        }
    }

    editingGesture?.let { gesture ->
        GestureActionTypeSheet(
            current = (gestureActions[gesture] ?: GestureAction.NONE).type,
            onSelected = { type ->
                editingGesture = null
                when (type) {
                    GestureActionType.APP -> pickingAppFor = gesture
                    GestureActionType.SHORTCUT -> {
                        pendingShortcutGesture = gesture
                        viewModel.openShortcutAppPicker()
                    }
                    GestureActionType.PAGE -> pickingPageFor = gesture
                    GestureActionType.CATEGORY -> pickingCategoryFor = gesture
                    else -> viewModel.setGestureAction(gesture, GestureAction(type))
                }
            },
            onDismiss = { editingGesture = null }
        )
    }

    pickingCategoryFor?.let { gesture ->
        val categories by viewModel.categories.collectAsState()
        CategoryPickerSheet(
            categories = categories,
            onSelect = { category ->
                viewModel.setGestureAction(gesture, GestureAction(GestureActionType.CATEGORY, category.id.toString()))
                pickingCategoryFor = null
            },
            onDismiss = { pickingCategoryFor = null },
            onCreate = { name ->
                viewModel.addCategory(name) { id -> viewModel.setGestureAction(gesture, GestureAction(GestureActionType.CATEGORY, id.toString())) }
                pickingCategoryFor = null
            }
        )
    }

    pickingAppFor?.let { gesture ->
        ShortcutSourceAppSheet(
            apps = browsableApps,
            loadIcon = viewModel::loadIcon,
            onAppSelected = { app ->
                viewModel.setGestureAction(gesture, GestureAction(GestureActionType.APP, app.componentName.flattenToString()))
                pickingAppFor = null
            },
            onDismiss = { pickingAppFor = null }
        )
    }

    pickingPageFor?.let { gesture ->
        PagePickerSheet(
            pages = allPages,
            onPageSelected = { page ->
                viewModel.setGestureAction(gesture, GestureAction(GestureActionType.PAGE, page.id.toString()))
                pickingPageFor = null
            },
            onDismiss = { pickingPageFor = null }
        )
    }

    if (shortcutAppPickerOpen) {
        ShortcutSourceAppSheet(
            apps = com.bisc.flauncher.util.ProfileComponents.ownOnly(browsableApps),
            loadIcon = viewModel::loadIcon,
            onAppSelected = viewModel::selectShortcutSourceApp,
            onDismiss = viewModel::dismissShortcutAppPicker
        )
    }

    shortcutPickerForApp?.let { app ->
        AppShortcutPickerDialog(
            appLabel = app.label,
            shortcuts = availableShortcuts,
            loadIcon = viewModel::loadShortcutIcon,
            onShortcutSelected = { info ->
                pendingShortcutGesture?.let { gesture ->
                    viewModel.setGestureAction(gesture, GestureAction(GestureActionType.SHORTCUT, "${info.`package`}|${info.id}"))
                }
                pendingShortcutGesture = null
                viewModel.dismissShortcutPicker()
            },
            onDismiss = viewModel::dismissShortcutPicker
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun GestureActionTypeSheet(
    current: GestureActionType,
    types: List<GestureActionType> = GestureActionType.entries,
    onSelected: (GestureActionType) -> Unit,
    onDismiss: () -> Unit
) {
    ChoicePanel(
        title = stringResource(R.string.settings_gesture_action_title),
        options = types.map { type -> ChoiceOption(label = gestureActionTypeLabel(type), selected = type == current, onClick = { onSelected(type) }) },
        onDismiss = onDismiss
    )
}

internal fun gestureIcon(gesture: HomeGesture) = when (gesture) {
    HomeGesture.LONG_PRESS -> Icons.Filled.TouchApp
    HomeGesture.DOUBLE_TAP -> Icons.Filled.TouchApp
    HomeGesture.SWIPE_UP -> Icons.Filled.SwipeUp
    HomeGesture.SWIPE_DOWN -> Icons.Filled.SwipeDown
    HomeGesture.TWO_FINGER_SWIPE_UP -> Icons.Filled.SwipeUp
    HomeGesture.TWO_FINGER_SWIPE_DOWN -> Icons.Filled.SwipeDown
    HomeGesture.PINCH_IN -> Icons.Filled.Pinch
}

@Composable
internal fun gestureLabel(gesture: HomeGesture): String = when (gesture) {
    HomeGesture.LONG_PRESS -> stringResource(R.string.settings_gesture_long_press)
    HomeGesture.DOUBLE_TAP -> stringResource(R.string.settings_gesture_double_tap)
    HomeGesture.SWIPE_UP -> stringResource(R.string.settings_gesture_swipe_up)
    HomeGesture.SWIPE_DOWN -> stringResource(R.string.settings_gesture_swipe_down)
    HomeGesture.TWO_FINGER_SWIPE_UP -> stringResource(R.string.settings_gesture_two_up)
    HomeGesture.TWO_FINGER_SWIPE_DOWN -> stringResource(R.string.settings_gesture_two_down)
    HomeGesture.PINCH_IN -> stringResource(R.string.settings_gesture_pinch_in)
}

@Composable
internal fun gestureActionTypeLabel(type: GestureActionType): String = when (type) {
    GestureActionType.NONE -> stringResource(R.string.settings_gesture_action_none)
    GestureActionType.APP -> stringResource(R.string.settings_gesture_action_app)
    GestureActionType.SHORTCUT -> stringResource(R.string.settings_gesture_action_shortcut)
    GestureActionType.PAGE -> stringResource(R.string.settings_gesture_action_page)
    GestureActionType.CATEGORY -> stringResource(R.string.settings_gesture_action_category)
    GestureActionType.SETTINGS -> stringResource(R.string.settings_gesture_action_settings)
    GestureActionType.NOTIFICATIONS -> stringResource(R.string.settings_gesture_action_notifications)
    GestureActionType.QUICK_SETTINGS -> stringResource(R.string.settings_gesture_action_quick_settings)
}

@Composable
internal fun gestureActionSummary(action: GestureAction, pages: List<LauncherPage>, apps: List<AppInfo>): String = when (action.type) {
    GestureActionType.APP -> {
        val componentName = action.payload?.let { ComponentName.unflattenFromString(it) }
        apps.find { it.componentName == componentName }?.label ?: gestureActionTypeLabel(action.type)
    }
    GestureActionType.PAGE -> {
        val pageId = action.payload?.toLongOrNull()
        val page = pages.find { it.id == pageId }
        page?.let { pageLabel(it, pages) } ?: gestureActionTypeLabel(action.type)
    }
    GestureActionType.CATEGORY -> com.bisc.flauncher.ui.home.LauncherCategories.find(action.payload?.toLongOrNull())?.category?.name ?: gestureActionTypeLabel(action.type)
    else -> gestureActionTypeLabel(action.type)
}

/** What holds a gesture so it cannot be set here. */
private enum class TakenBy {
    MAP, DOCK, PANEL;

    companion object {
        fun of(owner: com.bisc.flauncher.ui.home.GestureOwner) = when (owner) {
            com.bisc.flauncher.ui.home.GestureOwner.MAP -> MAP
            com.bisc.flauncher.ui.home.GestureOwner.DOCK -> DOCK
            com.bisc.flauncher.ui.home.GestureOwner.PANEL -> PANEL
        }
    }
}

internal fun zoneIcon(gesture: HomeGesture) = when (gesture) {
    HomeGesture.LONG_PRESS -> Icons.Filled.Timer
    HomeGesture.DOUBLE_TAP -> Icons.Filled.TouchApp
    HomeGesture.SWIPE_UP -> Icons.Filled.ArrowUpward
    HomeGesture.SWIPE_DOWN -> Icons.Filled.ArrowDownward
    HomeGesture.TWO_FINGER_SWIPE_UP -> Icons.Filled.SwipeUp
    HomeGesture.TWO_FINGER_SWIPE_DOWN -> Icons.Filled.SwipeDown
    HomeGesture.PINCH_IN -> Icons.Filled.Pinch
}

/** A hand doing [gesture] on the screen, over and over: the fingers' marks, their trails, and the
 *  hand on the last finger. Stands still halfway when the system asks for no animations. */
@Composable
internal fun GestureDemo(gesture: HomeGesture, ink: Color, modifier: Modifier) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val still = remember {
        android.provider.Settings.Global.getFloat(context.contentResolver, android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }
    val time = remember(gesture) { androidx.compose.animation.core.Animatable(if (still) 0.5f else 0f) }
    androidx.compose.runtime.LaunchedEffect(gesture, still) {
        if (still) return@LaunchedEffect
        while (true) {
            time.snapTo(0f)
            time.animateTo(1f, androidx.compose.animation.core.tween(2400, easing = androidx.compose.animation.core.LinearEasing))
        }
    }
    val t = time.value
    // The move itself runs from 0.15 to 0.75; before it the hand comes in, after it the hand goes.
    val move = androidx.compose.animation.core.FastOutSlowInEasing.transform(((t - 0.15f) / 0.6f).coerceIn(0f, 1f))
    val handAlpha = when {
        t < 0.1f -> t / 0.1f
        t > 0.85f -> ((1f - t) / 0.15f).coerceAtLeast(0f)
        else -> 1f
    }
    fun lerp(a: Offset, b: Offset, f: Float) = Offset(a.x + (b.x - a.x) * f, a.y + (b.y - a.y) * f)
    // Each finger from where it starts to where it ends, as parts of the screen.
    val paths: List<Pair<Offset, Offset>> = when (gesture) {
        HomeGesture.SWIPE_DOWN -> listOf(Offset(0.5f, 0.12f) to Offset(0.5f, 0.5f))
        HomeGesture.SWIPE_UP -> listOf(Offset(0.5f, 0.78f) to Offset(0.5f, 0.4f))
        HomeGesture.TWO_FINGER_SWIPE_DOWN -> listOf(Offset(0.4f, 0.12f) to Offset(0.4f, 0.5f), Offset(0.6f, 0.12f) to Offset(0.6f, 0.5f))
        HomeGesture.TWO_FINGER_SWIPE_UP -> listOf(Offset(0.4f, 0.78f) to Offset(0.4f, 0.4f), Offset(0.6f, 0.78f) to Offset(0.6f, 0.4f))
        HomeGesture.PINCH_IN -> listOf(Offset(0.28f, 0.28f) to Offset(0.44f, 0.42f), Offset(0.72f, 0.62f) to Offset(0.56f, 0.48f))
        HomeGesture.DOUBLE_TAP, HomeGesture.LONG_PRESS -> listOf(Offset(0.5f, 0.45f) to Offset(0.5f, 0.45f))
    }
    val swipe = gesture != HomeGesture.DOUBLE_TAP && gesture != HomeGesture.LONG_PRESS
    // When the finger is on the glass.
    val down = when (gesture) {
        HomeGesture.DOUBLE_TAP -> t in 0.2f..0.32f || t in 0.44f..0.56f
        HomeGesture.LONG_PRESS -> t in 0.15f..0.8f
        else -> t in 0.15f..0.75f
    }
    androidx.compose.foundation.layout.BoxWithConstraints(modifier) {
        val w = constraints.maxWidth.toFloat()
        val h = constraints.maxHeight.toFloat()
        val points = paths.map { (a, b) -> lerp(a, b, move).let { Offset(it.x * w, it.y * h) } }
        androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
            val dot = 22.dp.toPx()
            paths.forEachIndexed { i, (a, _) ->
                val from = Offset(a.x * w, a.y * h)
                val at = points[i]
                if (swipe && t in 0.15f..0.95f) {
                    val fade = if (t > 0.75f) 1f - (t - 0.75f) / 0.2f else 1f
                    drawLine(ink.copy(alpha = 0.3f * fade), from, at, strokeWidth = dot * 1.4f, cap = androidx.compose.ui.graphics.StrokeCap.Round)
                }
                if (down) {
                    drawCircle(ink.copy(alpha = 0.3f), dot, at)
                    drawCircle(ink.copy(alpha = 0.8f), dot, at, style = androidx.compose.ui.graphics.drawscope.Stroke(3.dp.toPx()))
                }
            }
            val at = points.last()
            when (gesture) {
                HomeGesture.DOUBLE_TAP -> listOf(0.2f, 0.44f).forEach { start ->
                    // A ring spreading out after each tap.
                    val f = (t - start) / 0.3f
                    if (f in 0f..1f) drawCircle(ink.copy(alpha = 0.6f * (1f - f)), dot * (1f + 1.5f * f), at, style = androidx.compose.ui.graphics.drawscope.Stroke(3.dp.toPx()))
                }
                HomeGesture.LONG_PRESS -> if (down) {
                    // A ring filling up while the finger holds.
                    val r = dot * 1.8f
                    drawArc(
                        ink.copy(alpha = 0.85f), -90f, 360f * ((t - 0.15f) / 0.65f), false,
                        topLeft = Offset(at.x - r, at.y - r), size = androidx.compose.ui.geometry.Size(r * 2, r * 2),
                        style = androidx.compose.ui.graphics.drawscope.Stroke(5.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round)
                    )
                }
                else -> {}
            }
        }
        // A hand on each finger, its fingertip on the mark; with two fingers the left one is a left
        // hand, mirrored. The hands lift a little between touches.
        val hand = 96.dp
        val handPx = with(androidx.compose.ui.platform.LocalDensity.current) { hand.toPx() }
        val lift = if (down) 0f else handPx * 0.08f
        points.forEachIndexed { i, at ->
            val left = points.size > 1 && i == 0
            Icon(
                Icons.Filled.TouchApp,
                contentDescription = null,
                tint = ink,
                modifier = Modifier
                    .size(hand)
                    .graphicsLayer {
                        translationX = at.x - handPx * (if (left) 0.52f else 0.48f)
                        translationY = at.y - handPx * 0.31f + lift
                        scaleX = if (left) -1f else 1f
                        alpha = handAlpha
                    }
            )
        }
    }
}
