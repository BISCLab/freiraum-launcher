package com.bisc.flauncher.ui

import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.isSpecified
import androidx.compose.ui.unit.sp

/** Below this the two lines would not read any more; then they take a little more height. */
private val SMALLEST = 8.5.sp

/**
 * One line of text that never runs through and never gets cut: when it does not fit, it is set
 * smaller on two lines that together are exactly as tall as the one line was, so the row keeps
 * its height. Words are not broken. [maxLines], [softWrap] and [overflow] are taken for the
 * call sites that used to pass them and are ignored.
 */
@Composable
fun FitText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    style: TextStyle = LocalTextStyle.current,
    fontFamily: FontFamily? = null,
    fontWeight: FontWeight? = null,
    textAlign: TextAlign? = null,
    @Suppress("UNUSED_PARAMETER") maxLines: Int = 1,
    @Suppress("UNUSED_PARAMETER") softWrap: Boolean = false,
    @Suppress("UNUSED_PARAMETER") overflow: TextOverflow = TextOverflow.Clip
) {
    var twoLines by remember(text, style) { mutableStateOf(false) }
    var ready by remember(text, style) { mutableStateOf(false) }
    val density = LocalDensity.current
    val shown = if (!twoLines) style else {
        val size = if (style.fontSize.isSpecified) style.fontSize else 14.sp
        val line = if (style.lineHeight.isSpecified) style.lineHeight else size * 1.3f
        // Two lines in the height of one: each gets half of it, the letters a little less.
        val half = with(density) { (line.toPx() / 2f).toSp() }
        val small = with(density) { maxOf(half.toPx() / 1.18f, SMALLEST.toPx()).toSp() }
        style.copy(
            fontSize = small,
            lineHeight = maxOf(half.value, small.value * 1.1f).sp,
            lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.Both)
        )
    }
    // A single word cannot go onto two lines without being cut, so it only gets the smaller letters.
    val wraps = twoLines && text.trim().any { it.isWhitespace() || it == '-' }
    Text(
        // A word joined by a hyphen breaks after it, never inside one of its parts.
        if (wraps) text.replace("-", "-\u200B") else text,
        modifier = modifier.drawWithContent { if (ready) drawContent() },
        color = color,
        style = shown,
        fontFamily = fontFamily,
        fontWeight = fontWeight,
        textAlign = textAlign,
        maxLines = if (wraps) 2 else 1,
        softWrap = wraps,
        overflow = TextOverflow.Ellipsis,
        onTextLayout = { layout ->
            if (!twoLines && (layout.didOverflowWidth || layout.hasVisualOverflow)) twoLines = true else ready = true
        }
    )
}
