package com.bisc.flauncher.ui.settings

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

import com.bisc.flauncher.data.model.isWidget
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.ui.draw.drawBehind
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.bisc.flauncher.R
import com.bisc.flauncher.data.model.Folder
import com.bisc.flauncher.data.model.FolderItem
import com.bisc.flauncher.data.model.GridItemType
import com.bisc.flauncher.ui.home.FolderIcon
import com.bisc.flauncher.ui.home.rememberAppIcon

/** A widget in a folder (an Element-Box too): stacked between the rows, not in a cell. */
internal fun FolderItem.isWidget() = type.isWidget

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
    /** A widget's height in rows, with - and +. */
    showHeight: Boolean = isWidget,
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
            com.bisc.flauncher.ui.FitText(title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Clip, modifier = Modifier.weight(1f))
            TextButton(onClick = onClose) { Text(stringResource(R.string.folder_move_done)) }
        }
        if (showHeight) {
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
                    com.bisc.flauncher.ui.FitText(stringResource(R.string.settings_entry_settings), maxLines = 1, overflow = TextOverflow.Clip, modifier = Modifier)
                }
            }
            androidx.compose.material3.Button(
                onClick = onRemove,
                colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = scheme.errorContainer, contentColor = scheme.onErrorContainer),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Filled.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                com.bisc.flauncher.ui.FitText(stringResource(R.string.folder_widget_remove), maxLines = 1, overflow = TextOverflow.Clip, modifier = Modifier)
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
            // What the plus does.
            androidx.compose.material3.Text(
                stringResource(R.string.canvas_add_title),
                style = androidx.compose.material3.MaterialTheme.typography.labelLarge,
                color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(end = 10.dp)
            )
            androidx.compose.material3.FilledTonalIconButton(onClick = onAdd, modifier = Modifier.size(52.dp)) {
                Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.canvas_add_title))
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
