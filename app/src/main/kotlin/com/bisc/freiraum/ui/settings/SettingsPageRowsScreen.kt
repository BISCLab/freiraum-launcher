package com.bisc.freiraum.ui.settings

import androidx.compose.material.icons.filled.ViewDay
import androidx.compose.ui.draw.clip
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.automirrored.filled.Label
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.HorizontalRule
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.luminance
import com.bisc.freiraum.data.model.withAppearance
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.bisc.freiraum.R
import com.bisc.freiraum.data.model.ClockAlignment
import com.bisc.freiraum.data.model.ClockStyle
import com.bisc.freiraum.data.model.ClockTimeFormat
import com.bisc.freiraum.data.model.PageRow
import com.bisc.freiraum.data.model.PageRowType
import com.bisc.freiraum.data.model.WidgetKind
import com.bisc.freiraum.data.model.appearance
import com.bisc.freiraum.ui.pageLabel
import com.bisc.freiraum.ui.home.HomeViewModel
import com.bisc.freiraum.ui.home.SystemWidgetPickerSheet
import com.bisc.freiraum.ui.home.WidgetSizeEditor

/**
 * Adding a row to a page: the kinds to choose from, the size of a widget, Android's own widgets
 * with their permission and set-up, and the question when the page is full. [open] shows the
 * first choice; everything after it runs on its own, and the new row is there right away.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PageRowAdding(
    pageId: Long,
    viewModel: HomeViewModel,
    open: Boolean,
    onDone: () -> Unit,
    /** Switches the Dock on for this page, where it is off. */
    onDock: (() -> Unit)? = null,
    /** Switches the Panel on for this page, where it is off. */
    onPanel: (() -> Unit)? = null
) {
    val systemWidgetPickerOpenForPage by viewModel.systemWidgetPickerOpenForPage.collectAsState()
    val pendingBindIntent by viewModel.pendingBindIntent.collectAsState()
    val pendingConfigureIntent by viewModel.pendingConfigureIntent.collectAsState()
    val pendingOverflowAdd by viewModel.pendingOverflowAdd.collectAsState()
    var sizingKind by remember { mutableStateOf<String?>(null) }
    var sizingSpan by remember { androidx.compose.runtime.mutableIntStateOf(1) }
    val bindWidgetLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result -> viewModel.onSystemWidgetBindResult(result.resultCode == Activity.RESULT_OK) }
    val configureWidgetLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result -> viewModel.onSystemWidgetConfigureResult(result.resultCode == Activity.RESULT_OK) }
    LaunchedEffect(pendingBindIntent) { pendingBindIntent?.let { bindWidgetLauncher.launch(it) } }
    LaunchedEffect(pendingConfigureIntent) { pendingConfigureIntent?.let { configureWidgetLauncher.launch(it) } }

    if (open) {
        AddRowSheet(
            onWidgetKindSelected = { kind ->
                onDone()
                sizingSpan = WidgetKind.defaultSpan(kind)
                sizingKind = kind
            },
            onMoreWidgetsSelected = {
                onDone()
                viewModel.openSystemWidgetPicker(pageId)
            },
            onElementBoxSelected = {
                onDone()
                viewModel.addElementBox(pageId)
            },
            onDock = onDock?.let { dock -> { onDone(); dock() } },
            onPanel = onPanel?.let { panel -> { onDone(); panel() } },
            onDismiss = onDone
        )
    }

    if (pendingOverflowAdd != null) {
        AlertDialog(
            onDismissRequest = viewModel::cancelPendingOverflowAdd,
            title = { Text(stringResource(R.string.settings_page_full_title)) },
            text = { Text(stringResource(R.string.settings_page_full_message)) },
            confirmButton = {
                TextButton(onClick = viewModel::confirmPendingOverflowAdd) { Text(stringResource(R.string.settings_page_full_confirm)) }
            },
            dismissButton = {
                TextButton(onClick = viewModel::cancelPendingOverflowAdd) { Text(stringResource(R.string.widget_notes_cancel)) }
            }
        )
    }

    sizingKind?.let { kind ->
        val freeUnits by androidx.compose.runtime.produceState<Int?>(null, pageId) { value = viewModel.freeRowUnits(pageId) }
        WidgetSizeSheet(
            freeUnits = freeUnits,
            row = newWidgetPreviewRow(pageId, kind, sizingSpan),
            spanY = sizingSpan,
            minSpan = WidgetKind.minSpan(kind),
            maxSpan = WidgetKind.maxSpan(kind),
            onSpanChange = { sizingSpan = it },
            onSave = {
                viewModel.addWidgetRow(pageId, kind, sizingSpan)
                sizingKind = null
            },
            onDismiss = { sizingKind = null }
        )
    }

    systemWidgetPickerOpenForPage?.let { targetPageId ->
        val providers = remember(targetPageId) { viewModel.installedSystemWidgetProviders() }
        SystemWidgetPickerSheet(
            providers = providers,
            onProviderSelected = { provider -> viewModel.startAddSystemWidget(targetPageId, provider) },
            onDismiss = viewModel::dismissSystemWidgetPicker
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AddRowSheet(
    onWidgetKindSelected: (String) -> Unit,
    onMoreWidgetsSelected: () -> Unit,
    onElementBoxSelected: () -> Unit,
    onDock: (() -> Unit)? = null,
    onPanel: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(sheetState = androidx.compose.material3.rememberModalBottomSheetState(skipPartiallyExpanded = true), onDismissRequest = onDismiss) {
        Column(
            // As tall as its choices, so they all show at once; it scrolls only where the screen is too small.
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            SettingsGroupLabel(stringResource(R.string.widgets_section_builtin))
            // The start screen's Dock and Panel, where this page has them off.
            if (onDock != null) SettingsPreference(icon = Icons.Filled.ViewDay, title = stringResource(R.string.settings_home_dock_label), summary = stringResource(R.string.add_row_show_here), onClick = onDock, trailing = null)
            if (onPanel != null) SettingsPreference(icon = Icons.Filled.Dashboard, title = stringResource(R.string.settings_home_panel_label), summary = stringResource(R.string.add_row_show_here), onClick = onPanel, trailing = null)
            listOf(WidgetKind.CLOCK, WidgetKind.MUSIC, WidgetKind.WEATHER, WidgetKind.NOTES, WidgetKind.CATEGORIES, WidgetKind.SPACER).forEach { kind ->
                SettingsPreference(icon = widgetKindIcon(kind), title = widgetKindLabel(kind), onClick = { onWidgetKindSelected(kind) }, trailing = null)
            }
            SettingsPreference(icon = ELEMENT_BOX_ICON, title = stringResource(R.string.settings_rows_add_element_box), onClick = onElementBoxSelected, trailing = null)

            androidx.compose.foundation.layout.Spacer(Modifier.padding(top = 12.dp))
            SettingsGroupLabel(stringResource(R.string.widgets_section_external))
            SettingsPreference(
                icon = Icons.Filled.Widgets,
                title = stringResource(R.string.widgets_android),
                summary = stringResource(R.string.widgets_what_android),
                onClick = onMoreWidgetsSelected,
                trailing = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null) }
            )
            // Widgets other apps fill, drawn in Freiraum's look: one line, only when such an app is allowed.
            val sources = rememberSourceWidgets()
            var choosingSource by remember { mutableStateOf(false) }
            if (sources.isNotEmpty()) SettingsPreference(
                icon = Icons.Filled.Extension,
                title = stringResource(R.string.source_widgets_title),
                summary = stringResource(R.string.source_widgets_summary, sourceAppsSummary(sources)),
                onClick = { choosingSource = true },
                trailing = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null) }
            )
            if (choosingSource) SourceWidgetsSheet(sources, onPick = { choosingSource = false; onWidgetKindSelected(it) }, onDismiss = { choosingSource = false })
        }
    }
}

/** A not-yet-added widget row as the sizing step previews it - with the same corner radius and
 *  fill a new widget actually gets (see PageContentRepository.addWidgetRow), not PageRow's defaults. */
@Composable
internal fun newWidgetPreviewRow(pageId: Long, kind: String, spanY: Int): PageRow {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    return PageRow(
        pageId = pageId, orderIndex = 0, type = PageRowType.WIDGET, payload = kind, spanY = spanY,
        cornerRadiusPercent = com.bisc.freiraum.ui.theme.DEFAULT_WIDGET_CORNER_RADIUS_PERCENT
    ).withAppearance(com.bisc.freiraum.ui.theme.defaultBoxAppearanceFor(isDark))
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun WidgetSizeSheet(
    row: PageRow,
    spanY: Int,
    minSpan: Int,
    maxSpan: Int,
    onSpanChange: (Int) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit,
    /** Row units still free on the page; null = not known. */
    freeUnits: Int? = null
) {
    // Opened in full at once: half open on a tall screen, Save would lie below the edge.
    val sheetState = androidx.compose.material3.rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val maxHeight = com.bisc.freiraum.ui.windowHeight() * 0.85f
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        // The preview scrolls; the room left and Save stay in view below it, however tall it is.
        Column(modifier = Modifier.fillMaxWidth().heightIn(max = minOf(640.dp, maxHeight)).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(
                modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(stringResource(R.string.settings_rows_size_title), style = MaterialTheme.typography.titleLarge)
                WidgetSizeEditor(row = row.copy(spanY = spanY), minSpan = minSpan, maxSpan = maxSpan, onSpanChange = onSpanChange)
            }
            if (freeUnits != null) {
                val fits = spanY <= freeUnits
                Text(
                    if (fits) androidx.compose.ui.res.pluralStringResource(R.plurals.settings_page_room_left, freeUnits, freeUnits)
                    else androidx.compose.ui.res.pluralStringResource(R.plurals.settings_page_room_too_small, freeUnits, freeUnits),
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (fits) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error
                )
            }
            androidx.compose.material3.Button(onClick = onSave, shape = SettingsCardShape, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                Text(stringResource(R.string.settings_rows_save))
            }
        }
    }
}

@Composable
internal fun rowLabel(row: PageRow): String = when (row.type) {
    PageRowType.WIDGET -> widgetKindLabel(row.payload)
    PageRowType.SYSTEM_WIDGET -> stringResource(R.string.settings_folder_widget_app_widget)
    PageRowType.ELEMENT_BOX -> stringResource(R.string.settings_rows_add_element_box)
    PageRowType.SEARCH_BAR -> stringResource(R.string.settings_rows_add_search_bar)
    PageRowType.PANEL -> stringResource(R.string.settings_home_panel_label)
}

internal fun widgetKindIcon(kind: String): ImageVector = when (kind) {
    WidgetKind.CLOCK -> Icons.Filled.Schedule
    WidgetKind.MUSIC -> Icons.Filled.MusicNote
    WidgetKind.WEATHER -> Icons.Filled.Cloud
    WidgetKind.NOTES -> Icons.Filled.EditNote
    WidgetKind.CATEGORIES -> Icons.AutoMirrored.Filled.Label
    WidgetKind.SPACER -> Icons.Filled.HorizontalRule
    else -> if (com.bisc.freiraum.data.widgets.SourceWidgets.isSource(kind)) Icons.Filled.Extension else Icons.Filled.Schedule
}

@Composable
internal fun clockAlignmentLabel(alignment: String): String = when (alignment) {
    ClockAlignment.START -> stringResource(R.string.settings_clock_alignment_start)
    ClockAlignment.END -> stringResource(R.string.settings_clock_alignment_end)
    else -> stringResource(R.string.settings_clock_alignment_center)
}

@Composable
internal fun clockStyleLabel(style: String): String = when (style) {
    ClockStyle.DIGITAL -> stringResource(R.string.settings_clock_style_digital)
    ClockStyle.DIGITAL_LARGE -> stringResource(R.string.settings_clock_style_digital_large)
    ClockStyle.STACKED -> stringResource(R.string.settings_clock_style_stacked)
    ClockStyle.ANALOG -> stringResource(R.string.settings_clock_style_analog)
    ClockStyle.ORBIT -> stringResource(R.string.settings_clock_style_orbit)
    ClockStyle.BINARY -> stringResource(R.string.settings_clock_style_binary)
    else -> style
}

@Composable
internal fun clockTimeFormatLabel(format: String): String = when (format) {
    ClockTimeFormat.SYSTEM -> stringResource(R.string.settings_clock_time_format_system)
    ClockTimeFormat.H24 -> stringResource(R.string.settings_clock_time_format_24h)
    ClockTimeFormat.H12 -> stringResource(R.string.settings_clock_time_format_12h)
    else -> format
}

@Composable
internal fun widgetKindLabel(kind: String): String = when (kind) {
    WidgetKind.CLOCK -> stringResource(R.string.picker_widget_clock)
    WidgetKind.MUSIC -> stringResource(R.string.picker_widget_music)
    WidgetKind.WEATHER -> stringResource(R.string.picker_widget_weather)
    WidgetKind.NOTES -> stringResource(R.string.picker_widget_notes)
    WidgetKind.CATEGORIES -> stringResource(R.string.settings_pages_categories)
    WidgetKind.SPACER -> stringResource(R.string.picker_widget_spacer)
    else -> com.bisc.freiraum.data.widgets.SourceWidgets.nameOf(kind) ?: if (com.bisc.freiraum.data.widgets.SourceWidgets.isSource(kind)) stringResource(R.string.source_widget_label) else kind
}

