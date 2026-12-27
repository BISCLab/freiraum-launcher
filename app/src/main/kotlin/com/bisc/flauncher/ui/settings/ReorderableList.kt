package com.bisc.flauncher.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import kotlin.math.roundToInt

/** A vertical drag-to-reorder list. Rounded like every settings card on its own; pass
 *  [RectangleShape] when it sits *inside* a card with other rows, so it doesn't round itself again. */
@Composable
fun <T> ReorderableList(
    items: List<T>,
    key: (T) -> Any,
    onReorder: (List<T>) -> Unit,
    modifier: Modifier = Modifier,
    itemHeight: Dp = 64.dp,
    shape: Shape = SettingsCardShape,
    /** A fine line between the rows. */
    dividers: Boolean = false,
    itemContent: @Composable (T) -> Unit
) {
    val density = LocalDensity.current
    val itemHeightPx = remember(itemHeight, density) { with(density) { itemHeight.toPx() } }
    val itemsState = rememberUpdatedState(items)
    var draggingKey by remember { mutableStateOf<Any?>(null) }
    var dragOffsetPx by remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
    // The order while dragging. Saving is async, so showing [items] mid-drag would jump back.
    var dragOrder by remember { mutableStateOf<List<T>?>(null) }
    androidx.compose.runtime.LaunchedEffect(items) {
        if (draggingKey != null && items.none { key(it) == draggingKey }) {
            draggingKey = null
            dragOffsetPx = 0f
        }
        if (draggingKey == null) dragOrder = null
    }
    val shown = dragOrder ?: items
    val shownState = rememberUpdatedState(shown)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainer)
    ) {
        val dividerColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
        val upLabel = androidx.compose.ui.res.stringResource(com.bisc.flauncher.R.string.settings_move_up)
        val downLabel = androidx.compose.ui.res.stringResource(com.bisc.flauncher.R.string.settings_move_down)
        // The way without dragging: TalkBack actions always, arrow buttons in the accessibility mode.
        fun move(from: Int, to: Int) {
            if (to !in shown.indices) return
            onReorder(shown.toMutableList().apply { add(to, removeAt(from)) })
        }
        shown.forEachIndexed { index, item ->
            val itemKey = key(item)
            androidx.compose.runtime.key(itemKey) {
            val isDragging = itemKey == draggingKey
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(itemHeight)
                    .zIndex(if (isDragging) 1f else 0f)
                    .offset { IntOffset(0, if (isDragging) dragOffsetPx.roundToInt() else 0) }
                    .background(
                        if (isDragging) MaterialTheme.colorScheme.surfaceContainerHighest
                        else MaterialTheme.colorScheme.surfaceContainer
                    )
                    .then(
                        if (dividers && index > 0 && !isDragging) Modifier.drawBehind {
                            val inset = 14.dp.toPx()
                            drawLine(dividerColor, androidx.compose.ui.geometry.Offset(inset, 0f), androidx.compose.ui.geometry.Offset(size.width - inset, 0f), 1.dp.toPx())
                        } else Modifier
                    )
                    .padding(horizontal = 16.dp)
                    .semantics {
                        customActions = listOfNotNull(
                            if (index > 0) CustomAccessibilityAction(upLabel) { move(index, index - 1); true } else null,
                            if (index < shown.lastIndex) CustomAccessibilityAction(downLabel) { move(index, index + 1); true } else null
                        )
                    },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.weight(1f)) { itemContent(item) }
                if (com.bisc.flauncher.ui.AccessibilityMode.on) {
                    androidx.compose.material3.IconButton(onClick = { move(index, index - 1) }, enabled = index > 0) {
                        Icon(Icons.Filled.KeyboardArrowUp, contentDescription = upLabel)
                    }
                    androidx.compose.material3.IconButton(onClick = { move(index, index + 1) }, enabled = index < shown.lastIndex) {
                        Icon(Icons.Filled.KeyboardArrowDown, contentDescription = downLabel)
                    }
                } else Icon(
                    imageVector = Icons.Filled.DragHandle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .padding(start = 8.dp)
                        .pointerInput(itemKey) {
                            var workingOrder = shownState.value
                            try {
                            detectDragGestures(
                                onDragStart = {
                                    workingOrder = shownState.value
                                    draggingKey = itemKey
                                    dragOffsetPx = 0f
                                },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    dragOffsetPx += dragAmount.y
                                    val currentIndex = workingOrder.indexOfFirst { key(it) == itemKey }
                                    if (currentIndex >= 0) {
                                        val targetIndex = (currentIndex + (dragOffsetPx / itemHeightPx).roundToInt())
                                            .coerceIn(0, workingOrder.lastIndex)
                                        if (targetIndex != currentIndex) {
                                            val reordered = workingOrder.toMutableList()
                                            val moved = reordered.removeAt(currentIndex)
                                            reordered.add(targetIndex, moved)
                                            dragOffsetPx -= (targetIndex - currentIndex) * itemHeightPx
                                            workingOrder = reordered
                                            dragOrder = reordered
                                            onReorder(reordered)
                                        }
                                    }
                                },
                                onDragEnd = {
                                    draggingKey = null
                                    dragOffsetPx = 0f
                                    if (dragOrder == itemsState.value) dragOrder = null
                                },
                                onDragCancel = {
                                    draggingKey = null
                                    dragOffsetPx = 0f
                                }
                            )
                            } finally {
                                if (draggingKey == itemKey) {
                                    draggingKey = null
                                    dragOffsetPx = 0f
                                }
                            }
                        }
                )
            }
            }
        }
    }
}
