package com.bisc.flauncher.ui.settings

import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.filled.Lightbulb
import com.bisc.flauncher.ui.home.dock.elementFill
import com.bisc.flauncher.ui.marqueeWhenCut
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.ui.draw.drawBehind
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import android.content.ComponentName
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Shortcut
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.bisc.flauncher.R
import com.bisc.flauncher.data.model.ElementAppearance
import com.bisc.flauncher.data.model.Folder
import com.bisc.flauncher.data.model.FolderItem
import com.bisc.flauncher.data.model.GridItemType
import com.bisc.flauncher.ui.home.FolderIcon
import com.bisc.flauncher.ui.home.PageRowDimens
import com.bisc.flauncher.ui.home.dock.resolveElementColors
import com.bisc.flauncher.ui.home.rememberAppIcon

/** How much smaller than on the home screen the live folder is drawn. */
private const val LIVE_SCALE = 0.55f
private val LIVE_ICON = 34.dp

internal fun FolderItem.isWidget() = type == GridItemType.WIDGET || type == GridItemType.SYSTEM_WIDGET

/**
 * The folder as it looks when opened, live: its card in its own look, the widgets on top at their
 * real height, then its apps and elements in their rows. Every part can be tapped to pick it; the
 * picked one is outlined in the accent. Every empty cell adds something right there.
 */
@Composable
internal fun FolderLivePreview(
    look: ElementAppearance,
    widgets: List<FolderItem>,
    gridItems: List<FolderItem>,
    rowShape: List<Int>,
    showLabels: Boolean,
    selectedId: Long?,
    onSelect: (FolderItem) -> Unit,
    /** An empty cell was tapped: add something exactly there. */
    onAdd: (slot: Int) -> Unit,
    widgetIcon: (FolderItem) -> ImageVector,
    widgetLabel: @Composable (FolderItem) -> String,
    itemLabel: @Composable (FolderItem) -> String,
    itemIcon: @Composable (FolderItem, Dp) -> Unit,
    /** A row picked in the row list below, lit up so it is clear which one it is. */
    highlightRow: Int? = null
) {
    val colors = resolveElementColors(look)
    val shape = RoundedCornerShape(22.dp)
    val accent = MaterialTheme.colorScheme.primary
    // Off: the folder exactly as it opens, without the dashed fields for adding.
    var showAids by androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableStateOf(true) }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(Brush.verticalGradient(listOf(MaterialTheme.colorScheme.surfaceContainerHigh, MaterialTheme.colorScheme.surfaceContainerHighest)))
            .padding(horizontal = 18.dp, vertical = 22.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .elementFill(colors, minAlpha = 0.25f)
                .then(if (colors.showBorder) Modifier.border(colors.borderWidth, colors.borderColor, shape) else Modifier)
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            @Composable
            fun WidgetTile(widget: FolderItem) {
                val picked = widget.id == selectedId
                val height = PageRowDimens.spanHeight(PageRowDimens.rowUnitHeight, widget.spanY) * LIVE_SCALE
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(height)
                        .clip(RoundedCornerShape(14.dp))
                        .background(colors.contentColor.copy(alpha = 0.10f))
                        .border(if (picked) 2.dp else 1.dp, if (picked) accent else colors.contentColor.copy(alpha = 0.15f), RoundedCornerShape(14.dp))
                        .clickable { onSelect(widget) }
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(widgetIcon(widget), contentDescription = null, tint = colors.contentColor.copy(alpha = 0.8f), modifier = Modifier.size(20.dp))
                    Text(widgetLabel(widget), color = colors.contentColor, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Clip, modifier = Modifier.weight(1f).marqueeWhenCut())
                    Text(
                        pluralStringResource(R.plurals.settings_widget_size_rows, widget.spanY, widget.spanY),
                        color = colors.contentColor.copy(alpha = 0.6f),
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
            // The apps and elements at their places; every empty cell adds something there, and
            // when all are taken a further row offers more.
            val rows = com.bisc.flauncher.ui.home.folderSlotRows(gridItems, rowShape, keepEmptyRows = true).toMutableList()
            if (showAids && rows.none { line -> line.any { it == null } }) {
                val widths = rowShape.ifEmpty { listOf(4) }
                rows += List(widths.getOrElse(rows.size) { widths.last() }.coerceAtLeast(1)) { null }
            }
            var cellIndex = 0
            val realRows = com.bisc.flauncher.ui.home.folderSlotRows(gridItems, rowShape, keepEmptyRows = true).size
            val widgetsByRow = com.bisc.flauncher.ui.home.widgetsAbove(widgets, realRows)
            rows.forEachIndexed { rowIndex, line ->
                if (rowIndex < realRows) widgetsByRow[rowIndex].forEach { WidgetTile(it) }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (rowIndex == highlightRow) accent.copy(alpha = 0.18f) else Color.Transparent)
                ) {
                    line.forEach { item ->
                        val slot = cellIndex++
                        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.TopCenter) {
                            when {
                                item != null -> {
                                    val picked = item.id == selectedId
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .border(if (picked) 2.dp else 0.dp, if (picked) accent else Color.Transparent, RoundedCornerShape(12.dp))
                                            .clickable { onSelect(item) }
                                            .padding(4.dp)
                                    ) {
                                        itemIcon(item, LIVE_ICON)
                                        if (showLabels) {
                                            Text(
                                                itemLabel(item),
                                                color = colors.contentColor,
                                                style = MaterialTheme.typography.labelSmall,
                                                maxLines = 1,
                                                overflow = TextOverflow.Clip,
                                                textAlign = TextAlign.Center,
                                                modifier = Modifier.width(LIVE_ICON + 16.dp).padding(top = 3.dp).marqueeWhenCut()
                                            )
                                        }
                                    }
                                }
                                !showAids -> Spacer(Modifier.padding(4.dp).size(LIVE_ICON))
                                else -> {
                                    // Dashed and in the accent color: a place to add, not something in the folder.
                                    Box(
                                        modifier = Modifier
                                            .padding(4.dp)
                                            .size(LIVE_ICON)
                                            .clip(RoundedCornerShape(12.dp))
                                            .dashedOutline(accent, 12.dp)
                                            .clickable { onAdd(slot) },
                                        contentAlignment = Alignment.Center
                                    ) { Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.settings_folder_add_content), tint = accent) }
                                }
                            }
                        }
                    }
                }
            }
            widgetsByRow[realRows].forEach { WidgetTile(it) }
        }
        IconButton(onClick = { showAids = !showAids }, modifier = Modifier.align(Alignment.TopEnd).padding(2.dp).size(36.dp)) {
            Icon(
                if (showAids) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                contentDescription = stringResource(if (showAids) R.string.settings_folder_show_real else R.string.settings_folder_show_aids),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/** A dashed outline, the sign for "room to add here". */
internal fun Modifier.dashedOutline(color: Color, radius: Dp): Modifier = drawBehind {
    val stroke = 1.5.dp.toPx()
    drawRoundRect(
        color = color,
        topLeft = androidx.compose.ui.geometry.Offset(stroke / 2, stroke / 2),
        size = androidx.compose.ui.geometry.Size(size.width - stroke, size.height - stroke),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(radius.toPx()),
        style = androidx.compose.ui.graphics.drawscope.Stroke(width = stroke, pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx())))
    )
}

/** The icon of one app or element of a folder, at [size]. */
@Composable
internal fun FolderItemIcon(
    item: FolderItem,
    size: Dp,
    folders: List<Folder>,
    itemsByFolder: Map<Long, List<FolderItem>>,
    loadIcon: (ComponentName) -> androidx.compose.ui.graphics.ImageBitmap?,
    loadPackIcon: (String, String) -> androidx.compose.ui.graphics.ImageBitmap?,
    actionButtons: List<com.bisc.flauncher.data.model.ActionButton> = emptyList()
) {
    when (item.type) {
        GridItemType.ACTION_BUTTON -> com.bisc.flauncher.ui.home.ActionButtonFace(actionButtons.find { it.id == item.payload.toLongOrNull() }, size)
        GridItemType.APP -> {
            val icon = rememberAppIcon(ComponentName.unflattenFromString(item.payload), loadIcon)
            if (icon != null) Image(icon, contentDescription = null, modifier = Modifier.size(size))
            else Box(Modifier.size(size).clip(RoundedCornerShape(size / 3)).background(MaterialTheme.colorScheme.surfaceVariant))
        }
        GridItemType.FOLDER -> {
            val sub = folders.find { it.id == item.payload.toLongOrNull() }
            FolderIcon(folder = sub, previewItems = sub?.let { itemsByFolder[it.id] }.orEmpty(), modifier = Modifier.size(size))
        }
        GridItemType.CATEGORY -> {
            val category = com.bisc.flauncher.ui.home.LauncherCategories.find(item.payload.toLongOrNull())?.category
            com.bisc.flauncher.ui.home.CategoryMark(category, modifier = Modifier.size(size), shape = RoundedCornerShape(size / 3))
        }
        else -> Box(
            modifier = Modifier.size(size).clip(CircleShape).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                when (item.type) {
                    GridItemType.SHORTCUT -> Icons.AutoMirrored.Filled.Shortcut
                    GridItemType.MAP_TARGET -> Icons.Filled.Place
                    GridItemType.WEBSITE -> Icons.Filled.Language
                    else -> Icons.Filled.Apps
                },
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(size * 0.55f)
            )
        }
    }
}

/** What can be done with the picked part, right under the live folder. */
@Composable
internal fun FolderSelectionBar(
    title: String,
    isWidget: Boolean,
    span: Int,
    canGrow: Boolean,
    canShrink: Boolean,
    onSpan: (Int) -> Unit,
    canMoveBack: Boolean,
    canMoveOn: Boolean,
    onMove: (Int) -> Unit,
    onOpenSettings: (() -> Unit)?,
    onRemove: () -> Unit,
    onClose: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(scheme.primary.copy(alpha = 0.08f))
            .border(1.dp, scheme.primary.copy(alpha = 0.35f), RoundedCornerShape(22.dp))
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Clip, modifier = Modifier.weight(1f).marqueeWhenCut())
            TextButton(onClick = onClose) { Text(stringResource(R.string.folder_move_done)) }
        }
        if (isWidget) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.settings_folder_widget_height), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                StepButton(Icons.Filled.Remove, canShrink) { onSpan(span - 1) }
                Text(
                    pluralStringResource(R.plurals.settings_widget_size_rows, span, span),
                    style = MaterialTheme.typography.labelLarge,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.width(76.dp)
                )
                StepButton(Icons.Filled.Add, canGrow) { onSpan(span + 1) }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.settings_folder_position), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            StepButton(if (isWidget) Icons.Filled.KeyboardArrowUp else Icons.AutoMirrored.Filled.ArrowBack, canMoveBack) { onMove(-1) }
            StepButton(if (isWidget) Icons.Filled.KeyboardArrowDown else Icons.AutoMirrored.Filled.ArrowForward, canMoveOn) { onMove(1) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            if (onOpenSettings != null) {
                androidx.compose.material3.Button(
                    onClick = onOpenSettings,
                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = scheme.surfaceContainerHighest, contentColor = scheme.onSurface),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.settings_entry_settings), maxLines = 1, overflow = TextOverflow.Clip, modifier = Modifier.marqueeWhenCut())
                }
            }
            androidx.compose.material3.Button(
                onClick = onRemove,
                colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = scheme.errorContainer, contentColor = scheme.onErrorContainer),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Filled.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.folder_widget_remove), maxLines = 1, overflow = TextOverflow.Clip, modifier = Modifier.marqueeWhenCut())
            }
        }
    }
}

@Composable
private fun StepButton(icon: ImageVector, enabled: Boolean, onClick: () -> Unit) {
    // Said aloud by what it does, from its symbol.
    val label = stringResource(
        when (icon) {
            Icons.Filled.Remove -> R.string.a11y_less
            Icons.Filled.Add -> R.string.a11y_more
            Icons.Filled.KeyboardArrowUp -> R.string.settings_move_up
            Icons.Filled.KeyboardArrowDown -> R.string.settings_move_down
            Icons.AutoMirrored.Filled.ArrowBack -> R.string.a11y_move_back
            else -> R.string.a11y_move_on
        }
    )
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(if (enabled) MaterialTheme.colorScheme.surfaceContainerHighest else Color.Transparent)
            .clickable(enabled = enabled, onClickLabel = label, role = androidx.compose.ui.semantics.Role.Button, onClick = onClick)
            .androidx_semantics_label(label),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface.copy(alpha = if (enabled) 1f else 0.3f), modifier = Modifier.size(20.dp))
    }
}

/** Two buttons side by side to add something, the same under a folder and a category. */
@Composable
internal fun AddButtons(
    first: Pair<androidx.compose.ui.graphics.vector.ImageVector, String>,
    onFirst: () -> Unit,
    second: Pair<androidx.compose.ui.graphics.vector.ImageVector, String>,
    onSecond: () -> Unit
) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        listOf(first to onFirst, second to onSecond).forEach { (button, onClick) ->
            FilledTonalButton(onClick = onClick, modifier = Modifier.weight(1f).height(52.dp)) {
                Icon(button.first, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(button.second, maxLines = 1)
            }
        }
    }
}

/** The rows of a folder: each as a line of small boxes, as many as fit side by side, with - and +. */
@Composable
internal fun FolderRowsEditor(
    rowShape: List<Int>,
    maxColumns: Int,
    maxRows: Int = Int.MAX_VALUE,
    newRowColumns: Int = 4,
    /** How many rows there really are, counting those that follow the last set one. */
    actualRows: Int = rowShape.size,
    /** A row was tapped: light it up where it is shown. */
    onFocusRow: ((Int) -> Unit)? = null,
    onChange: (List<Int>) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        rowShape.forEachIndexed { index, cols ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    stringResource(R.string.settings_panel_row_number, index + 1),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.width(64.dp).then(if (onFocusRow != null) Modifier.clickable { onFocusRow(index) } else Modifier)
                )
                Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    repeat(cols) { Box(Modifier.weight(1f).aspectRatio(1f).clip(RoundedCornerShape(6.dp)).background(scheme.primary.copy(alpha = 0.35f))) }
                    repeat(maxColumns - cols) { Spacer(Modifier.weight(1f)) }
                }
                StepButton(Icons.Filled.Remove, cols > 1) { onChange(rowShape.toMutableList().apply { this[index] = cols - 1 }) }
                StepButton(Icons.Filled.Add, cols < maxColumns) { onChange(rowShape.toMutableList().apply { this[index] = cols + 1 }) }
                IconButton(onClick = { onChange(rowShape.filterIndexed { i, _ -> i != index }) }, enabled = rowShape.size > 1, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Filled.Delete, contentDescription = androidx.compose.ui.res.stringResource(com.bisc.flauncher.R.string.a11y_remove), tint = scheme.onSurfaceVariant.copy(alpha = if (rowShape.size > 1) 1f else 0.3f), modifier = Modifier.size(18.dp))
                }
            }
        }
        // Rows that come by themselves when more is inside: like the last set one, until changed.
        val last = rowShape.lastOrNull() ?: newRowColumns
        for (index in rowShape.size until actualRows) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(modifier = Modifier.width(64.dp).then(if (onFocusRow != null) Modifier.clickable { onFocusRow(index) } else Modifier)) {
                    Text(stringResource(R.string.settings_panel_row_number, index + 1), style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
                    Text(stringResource(R.string.settings_folder_row_like, rowShape.size), style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
                }
                Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    repeat(last) { Box(Modifier.weight(1f).aspectRatio(1f).clip(RoundedCornerShape(6.dp)).background(scheme.primary.copy(alpha = 0.15f))) }
                    repeat(maxColumns - last) { Spacer(Modifier.weight(1f)) }
                }
                // Changing it makes it a row of its own, the rows before it set as they are shown.
                val made = rowShape + List(index - rowShape.size + 1) { last }
                StepButton(Icons.Filled.Remove, last > 1) { onChange(made.toMutableList().apply { this[index] = last - 1 }) }
                StepButton(Icons.Filled.Add, last < maxColumns) { onChange(made.toMutableList().apply { this[index] = last + 1 }) }
                Spacer(Modifier.size(36.dp))
            }
        }
        if (rowShape.size < maxRows) TextButton(onClick = { onChange(rowShape + newRowColumns.coerceAtMost(maxColumns)) }) {
            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(stringResource(R.string.settings_panel_add_row))
        }
    }
}

private fun Modifier.androidx_semantics_label(label: String): Modifier =
    this.then(Modifier.semantics { contentDescription = label })

/** Under a live preview: a bulb that opens how it works, and one plus to add an element. */
@Composable
internal fun ContentToolbar(howTo: String, onAdd: () -> Unit) {
    var open by androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableStateOf(false) }
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            androidx.compose.material3.IconButton(onClick = { open = !open }) {
                Icon(
                    if (open) Icons.Filled.Lightbulb else Icons.Outlined.Lightbulb,
                    contentDescription = stringResource(R.string.settings_info_button),
                    tint = if (open) androidx.compose.material3.MaterialTheme.colorScheme.primary else androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.weight(1f))
            androidx.compose.material3.FilledTonalIconButton(onClick = onAdd, modifier = Modifier.size(52.dp)) {
                Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.settings_add_element_title))
            }
        }
        androidx.compose.animation.AnimatedVisibility(open) {
            androidx.compose.material3.Text(
                howTo,
                style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
            )
        }
    }
}
