package com.bisc.flauncher.ui.settings

import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.AlignHorizontalCenter
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.ViewCarousel
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material3.Icon
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBarsIgnoringVisibility
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.bisc.flauncher.data.model.PageRow
import com.bisc.flauncher.R
import com.bisc.flauncher.data.model.ClockAlignment
import com.bisc.flauncher.data.model.ClockStyle
import com.bisc.flauncher.data.model.ClockTimeFormat
import com.bisc.flauncher.data.model.GestureAction
import com.bisc.flauncher.data.model.GestureActionType
import com.bisc.flauncher.data.model.PageRowType
import com.bisc.flauncher.data.model.WidgetKind
import com.bisc.flauncher.data.model.appearance
import com.bisc.flauncher.data.model.withAppearance
import com.bisc.flauncher.data.model.clockDateAction
import com.bisc.flauncher.data.model.clockTimeAction
import com.bisc.flauncher.ui.home.HomeViewModel
import com.bisc.flauncher.ui.home.PageRowDimens
import com.bisc.flauncher.ui.home.WidgetSizeEditor
import com.bisc.flauncher.ui.home.PageGrid
import com.bisc.flauncher.ui.home.dock.PagePickerSheet
import com.bisc.flauncher.ui.home.dock.ShortcutSourceAppSheet
import com.bisc.flauncher.util.captureViewBitmap

private enum class ClockActionSlot { DATE, TIME }

/** How big a widget row on [pageId] may be: in row units, and in pixels for one of free height. */
internal data class WidgetLimits(val minSpan: Int, val maxSpan: Int, val heightPxRange: IntRange, val gridUnit: androidx.compose.ui.unit.Dp)

/** The page's row grid, computed exactly as HomeScreen lays the page out (see PageGrid): how many
 *  row units fit - fewer with Home's Dock, which shows on every page - and how tall one is drawn. */
@Composable
internal fun rememberWidgetLimits(pageId: Long, row: PageRow, viewModel: HomeViewModel): WidgetLimits {
    val rowsByPage by viewModel.rowsByPage.collectAsState()
    val allPages by viewModel.allPages.collectAsState()
    val isBuiltIn = row.type == PageRowType.WIDGET
    val minSpan = if (isBuiltIn) WidgetKind.minSpan(row.payload) else 1
    val homePageId = allPages.find { it.isHome }?.id
    val homeDock = rowsByPage[homePageId].orEmpty().find { it.type == PageRowType.SEARCH_BAR }
    val withoutDockPanel by viewModel.pagesWithoutDockPanel.collectAsState()
    val standIns by viewModel.pageDockStandIns.collectAsState()
    // The Dock's room is kept by the Dock or by something in its place.
    val keepsRoom = com.bisc.flauncher.ui.home.keepsDockRoom(homeDock, com.bisc.flauncher.ui.home.dockOnPage(homeDock, pageId, withoutDockPanel.first), standIns[pageId])
    val rowUnitCounts by viewModel.rowUnitCounts.collectAsState()
    val unitCount = rowUnitCounts[pageId] ?: 0
    val hidesStatusBar by remember(pageId) { viewModel.pageHideStatusBar(pageId) }.collectAsState(initial = true)
    val density = LocalDensity.current
    val windowHeight = with(density) { androidx.compose.ui.platform.LocalWindowInfo.current.containerSize.height.toDp() }
    @OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
    val statusBarInset = WindowInsets.statusBarsIgnoringVisibility.asPaddingValues().calculateTopPadding()
    val cutoutInset = WindowInsets.displayCutout.asPaddingValues().calculateTopPadding()
    val navigationBarInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    // The same grid as the page itself: grown rows where the Dock's room is free.
    val gridUnit = PageGrid.of(
        windowHeight = windowHeight,
        topInset = if (hidesStatusBar) cutoutInset else maxOf(statusBarInset, cutoutInset),
        navigationBar = navigationBarInset,
        dock = homeDock,
        keepsRoom = keepsRoom
    ).unit
    val maxSpan = if (isBuiltIn) WidgetKind.maxSpan(row.payload) else unitCount.takeIf { it > 0 } ?: 6
    // A free-height widget can be anything from one plain row up to the whole page; taller can't fit,
    // since a page doesn't scroll.
    val heightPxRange = with(density) {
        val minPx = PageRowDimens.rowUnitHeight.roundToPx()
        minPx..maxOf(PageRowDimens.spanHeight(gridUnit, maxSpan).roundToPx(), minPx)
    }
    return WidgetLimits(minSpan, maxSpan, heightPxRange, gridUnit)
}

/** A widget row, the way in from outside: its page's stack, opened on it. */
@Composable
fun SettingsWidgetRowEditScreen(pageId: Long, rowId: Long, navController: NavController, onBack: () -> Unit) {
    SettingsHomeStackScreen(pageId = pageId, navController = navController, onBack = onBack, startElement = "row_$rowId")
}

/** The sides of a widget's options: its size, its look, and what only this kind of widget has. */
internal enum class WidgetPart { SIZE, LOOK, OWN }

/** Whether this widget has a look of its own to set (the clock and the spacer have none). */
internal fun PageRow.widgetHasLook(): Boolean = type == PageRowType.SYSTEM_WIDGET ||
    (type == PageRowType.WIDGET && payload != WidgetKind.CLOCK && payload != WidgetKind.SPACER)

/** Whether this widget has options of its own (the spacer and Android's widgets have none). */
internal fun PageRow.widgetHasOwn(): Boolean = type == PageRowType.WIDGET && payload != WidgetKind.SPACER

/**
 * One side of a widget's options ([part]), drawn from [row] and changed through [onRow]: shared by
 * widgets in a page's stack and widgets in folders. [heightPxRange] null means rows only (no free
 * pixel height); folders also have no edge-to-edge.
 */
@Composable
internal fun ColumnScope.WidgetParts(
    part: WidgetPart,
    row: PageRow,
    onRow: (PageRow) -> Unit,
    coverRounded: Boolean,
    onCover: (Boolean) -> Unit,
    categoryConfig: com.bisc.flauncher.data.model.CategoryWidgetConfig,
    onCategoryConfig: (com.bisc.flauncher.data.model.CategoryWidgetConfig) -> Unit,
    minSpan: Int,
    maxSpan: Int,
    heightPxRange: IntRange?,
    gridUnit: androidx.compose.ui.unit.Dp,
    showEdgeToEdge: Boolean,
    navController: NavController,
    viewModel: HomeViewModel
) {
    val allPages by viewModel.allPages.collectAsState()
    val browsableApps by viewModel.labeledApps.collectAsState()
    var hostedWidgetView by remember { mutableStateOf<android.view.View?>(null) }
    var pickingActionTypeFor by remember { mutableStateOf<ClockActionSlot?>(null) }
    var pickingAppFor by remember { mutableStateOf<ClockActionSlot?>(null) }
    var pickingPageFor by remember { mutableStateOf<ClockActionSlot?>(null) }
    fun applyClockAction(slot: ClockActionSlot, action: GestureAction) {
        when (slot) {
            ClockActionSlot.DATE -> onRow(row.copy(clockDateActionType = action.type.name, clockDateActionPayload = action.payload))
            ClockActionSlot.TIME -> onRow(row.copy(clockTimeActionType = action.type.name, clockTimeActionPayload = action.payload))
        }
    }
    val isBuiltIn = row.type == PageRowType.WIDGET
    val showsStyleControls = row.widgetHasLook()
    val isCategories = row.type == PageRowType.WIDGET && row.payload == WidgetKind.CATEGORIES
    // The widget preview shows the choice below before it is saved.
    androidx.compose.runtime.CompositionLocalProvider(com.bisc.flauncher.ui.home.widgets.LocalCategoryWidgetDraft provides if (isCategories) categoryConfig else null) {
        when (part) {
            WidgetPart.SIZE -> {
        WidgetSizeEditor(
            row = row,
            minSpan = minSpan,
            maxSpan = maxSpan,
            onSpanChange = { onRow(row.copy(spanY = it)) },
            onSystemWidgetViewReady = { hostedWidgetView = it },
            heightPxRange = heightPxRange,
            onHeightPxChange = { onRow(row.copy(heightPx = it)) },
            gridUnit = gridUnit,
            gridUnitCount = maxSpan
        )
            }
            WidgetPart.LOOK -> {
        if (showsStyleControls) {
            ElementAppearanceSection(
                appearance = row.appearance(),
                onAppearanceChange = { onRow(row.withAppearance(it)) },
                onEyedropperCapture = if (row.type == PageRowType.SYSTEM_WIDGET) {
                    { hostedWidgetView?.let(::captureViewBitmap) }
                } else null,
                corner = row.cornerRadiusPercent,
                onCornerChange = { onRow(row.copy(cornerRadiusPercent = it)) },
                cornerInfo = stringResource(R.string.settings_widgets_corner_hint)
            )
            if (showEdgeToEdge) SettingsPreferenceGroup(title = stringResource(R.string.settings_widgets_edge_label), icon = Icons.Filled.Fullscreen) {
                SettingsPreference(
                    icon = null,
                    title = stringResource(R.string.settings_widgets_edge_to_edge_label),
                    info = stringResource(R.string.settings_widgets_edge_to_edge_summary),
                    onClick = { onRow(row.copy(edgeToEdge = !row.edgeToEdge)) },
                    checked = row.edgeToEdge,
                    trailing = { Switch(checked = row.edgeToEdge, onCheckedChange = { onRow(row.copy(edgeToEdge = it)) }) }
                )
            }
        }
            }
            WidgetPart.OWN -> {
        if (isBuiltIn && row.payload == WidgetKind.CATEGORIES) {
            CategoryWidgetSettings(config = categoryConfig, onChange = { onCategoryConfig(it) }, navController = navController, viewModel = viewModel)
        }
        if (isBuiltIn && (row.payload == WidgetKind.WEATHER || row.payload == WidgetKind.NOTES)) {
            SettingsPreferenceGroup(
                title = stringResource(R.string.settings_widget_paging_mode), icon = Icons.Filled.ViewCarousel,
                info = stringResource(R.string.settings_widget_paging_mode_row_info)
            ) {
                RadioPreference(stringResource(R.string.settings_widget_paging_gesture), false, row.pagingButtons, { onRow(row.copy(pagingButtons = it)) })
                RadioPreference(stringResource(R.string.settings_widget_paging_buttons), true, row.pagingButtons, { onRow(row.copy(pagingButtons = it)) })
                if (row.pagingButtons) {
                    SettingsPreference(
                        icon = null,
                        title = stringResource(R.string.settings_widget_paging_title),
                        summary = stringResource(R.string.settings_widget_paging_summary),
                        onClick = { navController.navigate("settings/appearance/widget_paging") }
                    )
                }
            }
        }
        if (isBuiltIn && row.payload == WidgetKind.WEATHER) {
            val context = androidx.compose.ui.platform.LocalContext.current
            SettingsPreferenceGroup(title = stringResource(R.string.settings_weather_source_label), icon = Icons.Filled.Cloud) {
                SettingsPreference(
                    icon = null,
                    title = stringResource(R.string.extensions_weather_find),
                    summary = stringResource(R.string.extensions_weather_find_summary),
                    onClick = { openExtensionsPage(context, "#widgets") },
                    trailing = { Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null) }
                )
            }
        }
        if (isBuiltIn && row.payload == WidgetKind.MUSIC) {
            val musicSources by viewModel.musicSources.collectAsState()
            SettingsPreferenceGroup(title = stringResource(R.string.settings_music_sources), icon = Icons.Filled.MusicNote) {
                MusicSourcesRow(sources = musicSources, apps = browsableApps, loadIcon = viewModel::loadIcon, onSave = viewModel::setMusicSources)
            }
            SettingsPreferenceGroup(title = stringResource(R.string.settings_music_cover_label), icon = Icons.Filled.Album) {
                SettingsPreference(
                    icon = null,
                    title = stringResource(R.string.settings_music_cover_rounded),
                    info = stringResource(R.string.settings_music_cover_rounded_info),
                    onClick = { onCover(!coverRounded) },
                    checked = coverRounded,
                    trailing = { Switch(checked = coverRounded, onCheckedChange = { onCover(it) }) }
                )
            }
        }
        if (isBuiltIn && row.payload == WidgetKind.CLOCK) {
            SettingsPreferenceGroup(title = stringResource(R.string.settings_clock_style_label), icon = Icons.Filled.Schedule) {
                ClockStyle.entries.forEach { style ->
                    RadioPreference(clockStyleLabel(style), style, row.clockStyle, { onRow(row.copy(clockStyle = it)) })
                }
            }
            SettingsPreferenceGroup(title = stringResource(R.string.settings_clock_alignment_label), icon = Icons.Filled.AlignHorizontalCenter) {
                ClockAlignment.entries.forEach { alignment ->
                    RadioPreference(clockAlignmentLabel(alignment), alignment, row.clockAlignment, { onRow(row.copy(clockAlignment = it)) })
                }
            }
            // The clock isn't a card like the other built-in widgets (no fill/border/corner-shape), so
            // it skips ElementAppearanceSection entirely - but its text still reads row.appearance()
            // .contentColor at render time (ClockWidget's customInk), so this one field is exposed
            // directly instead. "Automatic" still means what ClockWidget actually falls back to when
            // unset: contrast-matched to whatever's behind it, not a fixed color, hence the plain white
            // seed here is only a preview swatch, not the real automatic behavior.
            AutomaticColorPicker(
                withAlpha = true,
                title = stringResource(R.string.settings_element_text_color_label),
                custom = row.appearance().contentColor,
                automaticSeed = android.graphics.Color.WHITE,
                onChange = { onRow(row.withAppearance(row.appearance().copy(contentColor = it))) }
            )
            SettingsPreferenceGroup(title = stringResource(R.string.settings_clock_actions_label), icon = Icons.Filled.TouchApp) {
                // Same order as on the widget: the time on top, the date below it.
                SettingsPreference(
                    icon = null,
                    title = stringResource(R.string.settings_clock_time_action),
                    summary = gestureActionSummary(row.clockTimeAction(), allPages, browsableApps),
                    onClick = { pickingActionTypeFor = ClockActionSlot.TIME }
                )
                SettingsPreference(
                    icon = null,
                    title = stringResource(R.string.settings_clock_date_action),
                    summary = gestureActionSummary(row.clockDateAction(), allPages, browsableApps),
                    onClick = { pickingActionTypeFor = ClockActionSlot.DATE }
                )
            }
            SettingsPreferenceGroup(title = stringResource(R.string.settings_clock_time_format_label), icon = Icons.Filled.AccessTime) {
                ClockTimeFormat.entries.forEach { format ->
                    RadioPreference(clockTimeFormatLabel(format), format, row.clockTimeFormat, { onRow(row.copy(clockTimeFormat = it)) })
                }
            }
            SettingsPreferenceGroup(title = stringResource(R.string.settings_clock_date_format_label), icon = Icons.Filled.CalendarToday) {
                var dateFormatText by remember(row.id) { mutableStateOf(row.clockDateFormat) }
                OutlinedTextField(
                    value = dateFormatText,
                    onValueChange = { dateFormatText = it; onRow(row.copy(clockDateFormat = it)) },
                    placeholder = { Text(stringResource(R.string.settings_clock_date_format_placeholder)) },
                    supportingText = { Text(stringResource(R.string.settings_clock_date_format_summary)) },
                    singleLine = true,
                    shape = SettingsTextFieldShape,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            SettingsPreferenceGroup {
                SettingsPreference(
                    icon = null,
                    title = stringResource(R.string.settings_clock_show_next_alarm),
                    info = stringResource(R.string.settings_clock_show_next_alarm_summary),
                    onClick = { onRow(row.copy(clockShowNextAlarm = !row.clockShowNextAlarm)) },
                    checked = row.clockShowNextAlarm,
                    trailing = { Switch(checked = row.clockShowNextAlarm, onCheckedChange = { onRow(row.copy(clockShowNextAlarm = it)) }) }
                )
            }
        }
            }
        }
    }

    pickingActionTypeFor?.let { slot ->
        val current = when (slot) {
            ClockActionSlot.DATE -> row.clockDateAction()
            ClockActionSlot.TIME -> row.clockTimeAction()
        }
        GestureActionTypeSheet(
            current = current.type,
            types = GestureActionType.entries.filterNot { it == GestureActionType.SHORTCUT },
            onSelected = { type ->
                pickingActionTypeFor = null
                when (type) {
                    GestureActionType.APP -> pickingAppFor = slot
                    GestureActionType.PAGE -> pickingPageFor = slot
                    else -> applyClockAction(slot, GestureAction(type))
                }
            },
            onDismiss = { pickingActionTypeFor = null }
        )
    }

    pickingAppFor?.let { slot ->
        ShortcutSourceAppSheet(
            apps = browsableApps,
            loadIcon = viewModel::loadIcon,
            onAppSelected = { app ->
                applyClockAction(slot, GestureAction(GestureActionType.APP, app.componentName.flattenToString()))
                pickingAppFor = null
            },
            onDismiss = { pickingAppFor = null }
        )
    }

    pickingPageFor?.let { slot ->
        PagePickerSheet(
            pages = allPages,
            onPageSelected = { page ->
                applyClockAction(slot, GestureAction(GestureActionType.PAGE, page.id.toString()))
                pickingPageFor = null
            },
            onDismiss = { pickingPageFor = null }
        )
    }
}

/** Everything about one widget on a page of its own (a widget in a folder), with its own Save. */
@Composable
internal fun WidgetEditor(
    savedRow: PageRow,
    navController: NavController,
    onBack: () -> Unit,
    onSave: (PageRow) -> Unit,
    onRemove: (PageRow) -> Unit,
    minSpan: Int,
    maxSpan: Int,
    heightPxRange: IntRange?,
    gridUnit: androidx.compose.ui.unit.Dp,
    showEdgeToEdge: Boolean,
    viewModel: HomeViewModel
) {
    var row by rememberDraft(savedRow)
    var confirmingRemove by remember { mutableStateOf(false) }
    val savedCoverRounded by viewModel.musicCoverRounded.collectAsState()
    var coverRounded by rememberDraft(savedCoverRounded)
    val categoryConfigs by viewModel.categoryWidgetConfigs.collectAsState()
    val categoryKey = com.bisc.flauncher.data.model.CategoryWidgetConfig.keyFor(savedRow)
    val savedCategoryConfig = categoryConfigs[categoryKey] ?: com.bisc.flauncher.data.model.CategoryWidgetConfig()
    var categoryConfig by rememberDraft(savedCategoryConfig)
    SettingsSubScreen(
        title = rowLabel(row),
        navController = navController,
        onBack = onBack,
        onSave = {
            onSave(row)
            if (coverRounded != savedCoverRounded) viewModel.setMusicCoverRounded(coverRounded)
            if (categoryConfig != savedCategoryConfig) viewModel.setCategoryWidgetConfig(categoryKey, categoryConfig)
        },
        dirty = row != savedRow || coverRounded != savedCoverRounded || categoryConfig != savedCategoryConfig,
        // The widget as it will look, kept in view while the tabs below are changed.
        header = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .padding(vertical = 12.dp)
            ) {
                androidx.compose.runtime.CompositionLocalProvider(
                    com.bisc.flauncher.ui.home.LocalRowUnitHeight provides gridUnit,
                    com.bisc.flauncher.ui.home.LocalAppIconLoader provides viewModel.iconLoader,
                    com.bisc.flauncher.ui.home.widgets.LocalHostAppWidgets provides false
                ) {
                    Box(Modifier.fillMaxWidth().heightIn(max = 260.dp)) {
                        com.bisc.flauncher.ui.home.PageRowContent(
                            row = row, entries = emptyList(), folders = emptyList(), folderItemsByFolder = emptyMap(),
                            loadIcon = viewModel::loadIcon, onFolderClick = {}
                        )
                    }
                }
            }
        }
    ) {
        fun part(p: WidgetPart): @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit = {
            WidgetParts(p, row, { row = it }, coverRounded, { coverRounded = it }, categoryConfig, { categoryConfig = it }, minSpan, maxSpan, heightPxRange, gridUnit, showEdgeToEdge, navController, viewModel)
        }
        StackTabs(listOfNotNull(
            StackTab(stringResource(R.string.row_tab_size), TabIcons.Size, part(WidgetPart.SIZE)),
            if (row.widgetHasLook()) StackTab(stringResource(R.string.icons_tab_look), TabIcons.Look, part(WidgetPart.LOOK)) else null,
            if (row.widgetHasOwn()) StackTab(stringResource(R.string.row_tab_widget), TabIcons.Widget, part(WidgetPart.OWN)) else null
        ))
        SettingsPreferenceGroup {
            SettingsPreference(icon = Icons.Filled.DeleteOutline, title = stringResource(R.string.settings_rows_remove), onClick = { confirmingRemove = true }, trailing = null)
        }
    }
    if (confirmingRemove) {
        AlertDialog(
            onDismissRequest = { confirmingRemove = false },
            title = { Text(stringResource(R.string.settings_rows_remove)) },
            confirmButton = {
                TextButton(onClick = { confirmingRemove = false; onRemove(row); onBack() }) { Text(stringResource(R.string.settings_rows_remove)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmingRemove = false }) { Text(stringResource(R.string.widget_notes_cancel)) }
            }
        )
    }
}
