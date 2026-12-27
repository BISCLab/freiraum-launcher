package com.bisc.flauncher.ui.home

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.bisc.flauncher.data.model.AppRowLook
import com.bisc.flauncher.ui.forAppName
import com.bisc.flauncher.ui.softened
import androidx.compose.ui.semantics.clearAndSetSemantics

/** How app rows look where they are drawn: the App list, the search's app results, the Categories page. */
val LocalAppRowLook = staticCompositionLocalOf { AppRowLook() }

/** A name's first two letters, the start of a row that shows no symbol: "Wh" for WhatsApp. */
fun monogram(label: String): String =
    label.filter { it.isLetterOrDigit() }.take(2).lowercase().replaceFirstChar { it.titlecase() }

/** The two letters in place of the symbol, in a box as wide as [width] so the names line up. */
@Composable
fun RowMonogram(label: String, width: Dp, height: Dp, end: Boolean = false, color: Color = LocalContentColor.current) {
    // The name follows right after; a screen reader reads only that.
    Box(Modifier.size(width, height).clearAndSetSemantics {}, contentAlignment = if (end) Alignment.CenterEnd else Alignment.CenterStart) {
        Text(monogram(label), style = LocalTextStyle.current.forAppName(), color = color.softened(0.6f), maxLines = 1, overflow = TextOverflow.Clip)
    }
}

/** Width of the two letters' box. */
val MONOGRAM_WIDTH = 40.dp

/** The fine line under a row, [inset] from both sides. */
fun Modifier.rowLine(on: Boolean, color: Color, inset: Dp = 0.dp): Modifier = if (!on) this else {
    // Clearly visible in the accessibility mode.
    val strong = com.bisc.flauncher.ui.AccessibilityMode.on
    drawBehind {
        val width = (if (strong) 1.5.dp else 1.dp).toPx()
        val y = size.height - width / 2
        drawLine(color.copy(alpha = if (strong) 0.6f else 0.18f), Offset(inset.toPx(), y), Offset(size.width - inset.toPx(), y), width)
    }
}
