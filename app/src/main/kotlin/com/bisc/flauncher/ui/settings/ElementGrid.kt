package com.bisc.flauncher.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Elements as they lie on a page: [columns] to a row and as many rows as fit the screen. The chosen
 * one is always among them, about in the middle when the list is longer than the screen.
 */
@Composable
internal fun <T> ElementGrid(
    items: List<T>,
    isSelected: (T) -> Boolean,
    iconSize: Dp,
    modifier: Modifier = Modifier,
    columns: Int = 4,
    cell: @Composable (T) -> Unit
) {
    BoxWithConstraints(modifier.fillMaxSize().padding(start = 8.dp, end = 8.dp, top = 40.dp, bottom = 32.dp)) {
        val rowHeight = iconSize + 40.dp
        val rows = (maxHeight / rowHeight).toInt().coerceAtLeast(1)
        val totalRows = (items.size + columns - 1) / columns
        val chosen = items.indexOfFirst(isSelected)
        val firstRow = if (chosen < 0) 0 else (chosen / columns - rows / 2).coerceIn(0, (totalRows - rows).coerceAtLeast(0))
        val shown = items.drop(firstRow * columns).take(rows * columns).chunked(columns)
        Column(
            Modifier.fillMaxSize(),
            verticalArrangement = if (shown.size < rows) Arrangement.Top else Arrangement.SpaceEvenly
        ) {
            shown.forEach { line ->
                Row(Modifier.fillMaxWidth().height(rowHeight)) {
                    line.forEach { Box(Modifier.weight(1f), contentAlignment = Alignment.TopCenter) { cell(it) } }
                    // A short last row keeps the cells in their columns.
                    repeat(columns - line.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

/** One cell of an [ElementGrid]: the symbol with the name below, like on a page. */
@Composable
internal fun ElementCell(name: String, ink: Color, symbol: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        symbol()
        Spacer(Modifier.height(6.dp))
        Text(
            name,
            color = ink,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}
