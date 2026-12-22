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
import com.bisc.flauncher.data.model.withExtras
import com.bisc.flauncher.data.model.extras
import com.bisc.flauncher.data.model.ElementAppearance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Spacer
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
    val ownDock = com.bisc.flauncher.ui.home.dockOf(rowsByPage, pageId)
    val withoutDockPanel by viewModel.pagesWithoutDockPanel.collectAsState()
    val standIns by viewModel.pageDockStandIns.collectAsState()
    // The page's own Dock keeps its room while it is on, whatever its Dockart.
    val dockOn = com.bisc.flauncher.ui.home.dockOnPage(ownDock, pageId, withoutDockPanel.first)
    val keepsRoom = com.bisc.flauncher.ui.home.keepsDockRoom(ownDock, dockOn)
    val homeDock = com.bisc.flauncher.ui.home.dockForRoom(ownDock, com.bisc.flauncher.ui.home.dockKindOnPage(ownDock, dockOn, standIns[pageId]))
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
                DraftSwitchRow(stringResource(R.string.settings_widgets_edge_to_edge_label), row.edgeToEdge, { onRow(row.copy(edgeToEdge = it)) }, info = stringResource(R.string.settings_widgets_edge_to_edge_summary))
            }
        }
        // What only some widgets have, still part of their look: each widget its own.
        if (isBuiltIn && (row.payload == WidgetKind.WEATHER || row.payload == WidgetKind.NOTES)) {
            val designPaging by viewModel.widgetPaging.collectAsState()
            PagingSection(row, onRow, designPaging)
        }
        if (isBuiltIn && row.payload == WidgetKind.MUSIC) {
            val roundedBefore by viewModel.musicCoverRounded.collectAsState()
            SettingsPreferenceGroup(title = stringResource(R.string.settings_music_cover_label), icon = Icons.Filled.Album) {
                DraftSwitchRow(
                    stringResource(R.string.settings_music_cover_rounded),
                    row.extras.coverRounded ?: roundedBefore,
                    { onRow(row.withExtras(row.extras.copy(coverRounded = it))) },
                    info = stringResource(R.string.settings_music_cover_rounded_info)
                )
            }
        }
            }
            WidgetPart.OWN -> {
        if (isBuiltIn && row.payload == WidgetKind.CATEGORIES) {
            CategoryWidgetSettings(config = categoryConfig, onChange = { onCategoryConfig(it) }, navController = navController, viewModel = viewModel)
        }
        // What holds for all weather and music widgets is set in one place, under Widgets.
        if (isBuiltIn && row.payload == WidgetKind.WEATHER) {
            SettingsPreferenceGroup {
                SettingsPreference(
                    icon = Icons.Filled.Cloud,
                    title = stringResource(R.string.settings_weather_source_label),
                    summary = stringResource(R.string.widgets_for_all_hint),
                    onClick = { navController.navigate("settings/elements/widgets/${WidgetKind.WEATHER}") }
                )
            }
        }
        if (isBuiltIn && row.payload == WidgetKind.MUSIC) {
            SettingsPreferenceGroup {
                SettingsPreference(
                    icon = Icons.Filled.MusicNote,
                    title = stringResource(R.string.widgets_music_link),
                    summary = stringResource(R.string.widgets_for_all_hint),
                    onClick = { navController.navigate("settings/elements/widgets/${WidgetKind.MUSIC}") }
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
                SettingsChoiceRow(
                    title = null,
                    options = listOf(ClockAlignment.START, ClockAlignment.CENTER, ClockAlignment.END).map { it to clockAlignmentLabel(it) },
                    selected = row.clockAlignment,
                    onSelect = { onRow(row.copy(clockAlignment = it)) }
                )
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
                SettingsChoiceRow(
                    title = null,
                    options = ClockTimeFormat.entries.map { it to clockTimeFormatLabel(it) },
                    selected = row.clockTimeFormat,
                    onSelect = { onRow(row.copy(clockTimeFormat = it)) }
                )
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
                DraftSwitchRow(stringResource(R.string.settings_clock_show_next_alarm), row.clockShowNextAlarm, { onRow(row.copy(clockShowNextAlarm = it)) }, info = stringResource(R.string.settings_clock_show_next_alarm_summary))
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
            if (categoryConfig != savedCategoryConfig) viewModel.setCategoryWidgetConfig(categoryKey, categoryConfig)
        },
        dirty = row != savedRow || categoryConfig != savedCategoryConfig,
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
            WidgetParts(p, row, { row = it }, categoryConfig, { categoryConfig = it }, minSpan, maxSpan, heightPxRange, gridUnit, showEdgeToEdge, navController, viewModel)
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

/**
 * How a widget with several pages turns them ("Seitenwechsel"): by swiping or with paging buttons.
 * With buttons, their look hangs below on the guide line, this widget's own; untouched they look as
 * the design says.
 */
@Composable
private fun PagingSection(row: PageRow, onRow: (PageRow) -> Unit, designPaging: com.bisc.flauncher.data.model.WidgetPaging) {
    val extras = row.extras
    val arrows = extras.arrows ?: designPaging
    fun setArrows(next: com.bisc.flauncher.data.model.WidgetPaging?) = onRow(row.withExtras(extras.copy(arrows = next)))
    // Untouched, a button is a faint tint of the widget's own text color: a change starts from that.
    val ink = com.bisc.flauncher.ui.home.dock.resolveElementColors(row.appearance()).contentColor
    val base = arrows.appearance ?: com.bisc.flauncher.ui.home.dock.BaseColors.look
        ?: ElementAppearance(fill = com.bisc.flauncher.data.model.ColorFill(color = ink.copy(alpha = 0.10f).toArgb()), contentColor = ink.toArgb())
    SettingsPreferenceGroup(
        title = stringResource(R.string.settings_widget_paging_mode), icon = Icons.Filled.ViewCarousel,
        info = stringResource(R.string.settings_widget_paging_mode_row_info)
    ) {
        SettingsChoiceRow(
            title = null,
            options = listOf(false to stringResource(R.string.settings_widget_paging_gesture), true to stringResource(R.string.settings_widget_paging_buttons)),
            selected = row.pagingButtons,
            onSelect = { onRow(row.copy(pagingButtons = it)) }
        )
        androidx.compose.animation.AnimatedVisibility(row.pagingButtons) {
            androidx.compose.foundation.layout.Column {
                TreeBranchBody {
                    item(40.dp) {
                        // The buttons as they will be, a pair upright and a pair wide.
                        androidx.compose.foundation.layout.Row(
                            Modifier.fillMaxWidth().padding(vertical = 8.dp),
                            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            androidx.compose.runtime.CompositionLocalProvider(androidx.compose.material3.LocalContentColor provides ink) {
                                com.bisc.flauncher.ui.home.widgets.PagingButton(false, 30.dp, 40.dp, arrows, true, {})
                                com.bisc.flauncher.ui.home.widgets.PagingButton(true, 30.dp, 40.dp, arrows, true, {})
                                Spacer(Modifier.width(12.dp))
                                com.bisc.flauncher.ui.home.widgets.PagingButton(false, 44.dp, 26.dp, arrows, true, {})
                                com.bisc.flauncher.ui.home.widgets.PagingButton(true, 44.dp, 26.dp, arrows, true, {})
                            }
                        }
                    }
                    item(28.dp) {
                        SettingsChoiceRow(
                            title = stringResource(R.string.settings_widget_paging_symbol),
                            options = com.bisc.flauncher.data.model.WidgetArrowStyle.entries.map { s ->
                                s to stringResource(
                                    when (s) {
                                        com.bisc.flauncher.data.model.WidgetArrowStyle.CHEVRON -> R.string.settings_widget_arrow_chevron
                                        com.bisc.flauncher.data.model.WidgetArrowStyle.TRIANGLE -> R.string.settings_widget_arrow_triangle
                                        com.bisc.flauncher.data.model.WidgetArrowStyle.ARROW -> R.string.settings_widget_arrow_arrow
                                    }
                                )
                            },
                            selected = arrows.arrowStyle,
                            onSelect = { setArrows(arrows.copy(arrowStyle = it)) }
                        )
                    }
                    item(28.dp) {
                        ColorPickerRow(
                            title = stringResource(R.string.element_fill_mode_color),
                            color = base.fill.color,
                            onColorChange = { c -> setArrows(arrows.copy(appearance = base.copy(fillMode = com.bisc.flauncher.data.model.ElementFillMode.COLOR, fill = base.fill.copy(color = c)))) },
                            withAlpha = true
                        )
                    }
                    item(28.dp) {
                        DraftSwitchRow(stringResource(R.string.settings_element_border_label), base.borderEnabled, { on -> setArrows(arrows.copy(appearance = base.copy(borderEnabled = on))) })
                    }
                    item(28.dp) {
                        OpacitySlider(arrows.alphaPercent / 100f, { setArrows(arrows.copy(alphaPercent = kotlin.math.round(it * 100f).toInt())) }, summary = stringResource(R.string.settings_widget_paging_opacity_info))
                    }
                    if (extras.arrows != null) item(28.dp) {
                        SettingsPreference(icon = null, title = stringResource(R.string.color_back_to_all), summary = stringResource(R.string.search_fields_reset_summary), onClick = { setArrows(null) })
                    }
                }
            }
        }
    }
}
