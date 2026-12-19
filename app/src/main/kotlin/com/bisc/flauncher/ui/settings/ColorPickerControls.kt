package com.bisc.flauncher.ui.settings

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.Image
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Colorize
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.ui.focus.onFocusEvent
import androidx.compose.foundation.layout.ime
import androidx.compose.material.icons.filled.Restore
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import com.bisc.flauncher.R
import com.bisc.flauncher.data.model.ColorFill
import com.bisc.flauncher.data.model.FillMode
import com.bisc.flauncher.ui.theme.defaultBoxFillColorFor
import com.bisc.flauncher.data.model.GradientDirection
import com.bisc.flauncher.data.model.asBrush
import kotlin.math.max
import kotlin.math.min

/**
 * A hand-rolled HSV color picker: a wide field for how strong and how bright, the color with its hex
 * code (copy and paste), and the hue below. When [onEyedropperCapture] is given (e.g. for a widget's
 * own background), a button captures that content and picks the color shown where it is tapped.
 * [onColorChange] runs when a finger lets go, not on every move.
 */
@Composable
fun ColorPickerControls(
    color: Color,
    onColorChange: (Color) -> Unit,
    modifier: Modifier = Modifier,
    onEyedropperCapture: (() -> ImageBitmap?)? = null
) {
    val initialHsv = remember { rgbToHsv(color) }
    var hue by remember { mutableFloatStateOf(initialHsv[0]) }
    var saturation by remember { mutableFloatStateOf(initialHsv[1]) }
    var value by remember { mutableFloatStateOf(initialHsv[2]) }
    var hexText by remember { mutableStateOf(colorToHex(color)) }
    val clipboard = androidx.compose.ui.platform.LocalClipboardManager.current

    fun updateFromHsv() {
        val updated = hsvToColor(hue, saturation, value)
        hexText = colorToHex(updated)
        onColorChange(updated)
    }
    fun setFrom(c: Color) {
        val h = rgbToHsv(c)
        hue = h[0]; saturation = h[1]; value = h[2]
        updateFromHsv()
    }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(14.dp)) {
        val fieldShape = RoundedCornerShape(16.dp)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(160.dp)
                .clip(fieldShape)
                .background(hsvToColor(hue, 1f, 1f))
                .pointerInput(Unit) {
                    // Reports once the finger lets go, so a caller that writes settings is not flooded.
                    detectDragGestures(
                        onDragEnd = { updateFromHsv() },
                        onDrag = { change, _ ->
                            change.consume()
                            saturation = (change.position.x / size.width).coerceIn(0f, 1f)
                            value = (1f - change.position.y / size.height).coerceIn(0f, 1f)
                        }
                    )
                }
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        saturation = (offset.x / size.width).coerceIn(0f, 1f)
                        value = (1f - offset.y / size.height).coerceIn(0f, 1f)
                        updateFromHsv()
                    }
                }
        ) {
            Canvas(modifier = Modifier.matchParentSize()) {
                drawRect(Brush.horizontalGradient(listOf(Color.White, Color.Transparent)))
                drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color.Black)))
                val at = Offset(saturation * size.width, (1f - value) * size.height)
                val r = 12.dp.toPx()
                drawCircle(hsvToColor(hue, saturation, value), radius = r, center = at)
                drawCircle(Color.White, radius = r, center = at, style = Stroke(width = 3.dp.toPx()))
                drawCircle(Color.Black.copy(alpha = 0.35f), radius = r + 2.dp.toPx(), center = at, style = Stroke(width = 1.dp.toPx()))
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(
                Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(hsvToColor(hue, saturation, value))
                    .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
            )
            OutlinedTextField(
                value = hexText,
                onValueChange = { text ->
                    hexText = text
                    hexToColor(text)?.let { parsed ->
                        val hsv = rgbToHsv(parsed)
                        hue = hsv[0]; saturation = hsv[1]; value = hsv[2]
                        onColorChange(parsed)
                    }
                },
                label = { Text(stringResource(R.string.settings_sidebar_color_hex_label)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii),
                shape = SettingsTextFieldShape,
                modifier = Modifier.weight(1f).keepAboveKeyboard()
            )
            androidx.compose.material3.IconButton(onClick = { clipboard.setText(androidx.compose.ui.text.AnnotatedString(hexText)) }) {
                Icon(Icons.Filled.ContentCopy, contentDescription = stringResource(R.string.color_copy))
            }
            androidx.compose.material3.IconButton(onClick = { clipboard.getText()?.text?.trim()?.let { t -> hexToColor(if (t.startsWith("#")) t else "#$t")?.let { setFrom(it) } } }) {
                Icon(Icons.Filled.ContentPaste, contentDescription = stringResource(R.string.color_paste))
            }
            if (onEyedropperCapture != null) {
                var sample by remember { mutableStateOf<ImageBitmap?>(null) }
                androidx.compose.material3.IconButton(onClick = { sample = onEyedropperCapture() }) {
                    Icon(Icons.Filled.Colorize, contentDescription = stringResource(R.string.settings_color_eyedropper))
                }
                sample?.let { bitmap ->
                    EyedropperDialog(bitmap = bitmap, onPick = { picked -> setFrom(picked); sample = null }, onDismiss = { sample = null })
                }
            }
        }

        val hueBrush = remember { Brush.horizontalGradient((0..360 step 30).map { hsvToColor(it.toFloat(), 1f, 1f) }) }
        ColorTrack(
            label = stringResource(R.string.color_hue),
            valueText = null,
            position = hue / 360f,
            brush = hueBrush,
            checkered = false,
            thumb = hsvToColor(hue, 1f, 1f),
            onMove = { hue = it * 360f },
            onSettled = { hue = it * 360f; updateFromHsv() }
        )
    }
}

/** A captured snapshot with a tap-to-sample gesture; tapping a point picks the color shown there. */
@Composable
private fun EyedropperDialog(bitmap: ImageBitmap, onPick: (Color) -> Unit, onDismiss: () -> Unit) {
    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        val pixelMap = remember(bitmap) { bitmap.toPixelMap() }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surface)
                .padding(16.dp)
        ) {
            Text(stringResource(R.string.settings_color_eyedropper_hint), style = MaterialTheme.typography.bodyMedium)
            var displaySize by remember { mutableStateOf(androidx.compose.ui.geometry.Size.Zero) }
            Image(
                bitmap = bitmap,
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(bitmap.width.toFloat() / bitmap.height.toFloat())
                    .padding(top = 12.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .onGloballyPositioned { displaySize = it.size.toSize() }
                    .pointerInput(bitmap) {
                        detectTapGestures { offset ->
                            if (displaySize.width <= 0f || displaySize.height <= 0f) return@detectTapGestures
                            val scaleX = bitmap.width / displaySize.width
                            val scaleY = bitmap.height / displaySize.height
                            val x = (offset.x * scaleX).toInt().coerceIn(0, bitmap.width - 1)
                            val y = (offset.y * scaleY).toInt().coerceIn(0, bitmap.height - 1)
                            onPick(pixelMap[x, y])
                        }
                    }
            )
            TextButton(onClick = onDismiss, modifier = Modifier.padding(top = 8.dp)) {
                Text(stringResource(R.string.widget_notes_cancel))
            }
        }
    }
}

/** A titled row (with a live swatch) that opens [ColorPickerControls] in its own window when tapped.
 *  Wrapped in its own [SettingsPreferenceGroup] card by default; pass [ownGroup] = false to instead
 *  emit just the row, for attaching inside a card a caller already has open (e.g. a shared "Colors"
 *  group with other rows) so the rows merge into one connected card instead of each getting their
 *  own separate rounded box. */
@Composable
fun ColorPickerSection(title: String, summary: String? = null, info: String? = null, color: Int, onColorChange: (Int) -> Unit, ownGroup: Boolean = true, onReset: (() -> Unit)? = null, withAlpha: Boolean = false) {
    if (ownGroup) {
        SettingsPreferenceGroup {
            ColorPickerRow(title = title, summary = summary, info = info, color = color, onColorChange = onColorChange, onReset = onReset, withAlpha = withAlpha)
        }
    } else {
        ColorPickerRow(title = title, summary = summary, info = info, color = color, onColorChange = onColorChange, onReset = onReset, withAlpha = withAlpha)
    }
}

/** An accented surface's own color: follows the global accent ([global]) while [own] is null, with a
 *  "use global accent" row to go back once it has its own. Rows only - place inside a group. */
@Composable
fun AccentOverrideRows(title: String, own: Int?, global: Int, onChange: (Int?) -> Unit) {
    ColorPickerRow(
        title = title,
        summary = if (own == null) stringResource(R.string.settings_accent_follows_global) else null,
        color = own ?: global,
        onColorChange = { onChange(it) },
        onReset = if (own != null) ({ onChange(null) }) else null,
        resetLabel = stringResource(R.string.settings_reset_global_short)
    )
}

/** The row+opener content of [ColorPickerSection], without its own [SettingsPreferenceGroup] wrapper - 
 *  for attaching directly inside another group's card (e.g. right under a related switch). Tapping it
 *  opens the actual [ColorPickerControls] in their own [SettingsEditPage] rather than expanding inline,
 *  so a color menu never pushes the rest of a long settings list around. */
@Composable
fun ColorPickerRow(
    title: String,
    summary: String? = null,
    info: String? = null,
    color: Int,
    onColorChange: (Int) -> Unit,
    /** Set when the color was chosen by hand: a pill beside it takes it back to automatic. */
    onReset: (() -> Unit)? = null,
    resetLabel: String? = null,
    /** With an opacity slider, for colors that may be see-through (a border, text). */
    withAlpha: Boolean = false
) {
    var open by remember { mutableStateOf(false) }
    SettingsPreference(
        icon = null,
        title = title,
        summary = summary,
        info = info,
        leading = null,
        treeText = summary?.let { "$title: $it" } ?: title,
        onClick = { open = true },
        trailing = {
            androidx.compose.foundation.layout.Row(verticalAlignment = Alignment.CenterVertically) {
                onReset?.let {
                    AutoResetChip(onClick = it, label = resetLabel ?: stringResource(R.string.settings_reset_auto_short))
                    androidx.compose.foundation.layout.Spacer(Modifier.size(10.dp))
                }
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(Color(color))
                        .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                )
            }
        }
    )
    if (open) {
        // Changes show at once; Back or a swipe down puts back what was there, automatic included.
        val start = remember { color }
        val startedAuto = remember { onReset == null }
        val latestReset = androidx.compose.runtime.rememberUpdatedState(onReset)
        var changed by remember { mutableStateOf(false) }
        val cancel = {
            if (changed) { if (startedAuto) latestReset.value?.invoke() else onColorChange(start) }
            open = false
        }
        ColorPanelPlacement(onDismiss = cancel) { inDialog ->
            ColorPanel(
                title = title,
                fill = ColorFill(color = start),
                alpha = if (withAlpha) Color(start).alpha else null,
                gradient = false,
                inDialog = inDialog,
                onChange = { fill, a -> changed = true; onColorChange(Color(fill.color).copy(alpha = if (withAlpha) a else 1f).toArgb()) },
                // On automatic, the shown color is only a suggestion; taking it makes it real.
                onDone = { if (!changed && startedAuto) onColorChange(start); open = false },
                onCancel = cancel
            )
        }
    }
}

internal fun hsvToColor(h: Float, s: Float, v: Float): Color {
    val c = v * s
    val x = c * (1 - kotlin.math.abs((h / 60f) % 2 - 1))
    val m = v - c
    val (r, g, b) = when {
        h < 60 -> Triple(c, x, 0f)
        h < 120 -> Triple(x, c, 0f)
        h < 180 -> Triple(0f, c, x)
        h < 240 -> Triple(0f, x, c)
        h < 300 -> Triple(x, 0f, c)
        else -> Triple(c, 0f, x)
    }
    return Color(r + m, g + m, b + m)
}

internal fun rgbToHsv(color: Color): FloatArray {
    val r = color.red
    val g = color.green
    val b = color.blue
    val maxV = max(r, max(g, b))
    val minV = min(r, min(g, b))
    val delta = maxV - minV
    val h = when {
        delta == 0f -> 0f
        maxV == r -> 60f * (((g - b) / delta) % 6f)
        maxV == g -> 60f * (((b - r) / delta) + 2f)
        else -> 60f * (((r - g) / delta) + 4f)
    }.let { if (it < 0) it + 360f else it }
    val s = if (maxV == 0f) 0f else delta / maxV
    return floatArrayOf(h, s, maxV)
}

internal fun colorToHex(color: Color): String {
    val argb = color.toArgb()
    return "#%06X".format(argb and 0xFFFFFF)
}

internal fun hexToColor(text: String): Color? {
    val cleaned = text.removePrefix("#")
    if (cleaned.length != 6) return null
    return runCatching {
        val rgb = cleaned.toLong(16).toInt()
        Color(0xFF000000.toInt() or rgb)
    }.getOrNull()
}

/** Takes a hand-picked value back to automatic: a small pill with an undo arrow, the same everywhere. */
@Composable
fun AutoResetChip(onClick: () -> Unit, label: String = stringResource(R.string.settings_reset_auto_short)) {
    androidx.compose.foundation.layout.Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
            .clickable(onClick = onClick)
            .padding(start = 8.dp, end = 12.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        androidx.compose.material3.Icon(
            androidx.compose.material.icons.Icons.Filled.Restore,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(16.dp)
        )
        androidx.compose.foundation.layout.Spacer(Modifier.size(4.dp))
        androidx.compose.material3.Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, maxLines = 1)
    }
}

/** A line inside a settings card that only holds [AutoResetChip], at its end. */
@Composable
fun AutoResetLine(onClick: () -> Unit, label: String = stringResource(R.string.settings_reset_auto_short)) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.CenterEnd
    ) { AutoResetChip(onClick, label) }
}

/** While focused, the field is scrolled back into view once the keyboard has come up (and again as it grows). */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
internal fun Modifier.keepAboveKeyboard(): Modifier {
    val requester = remember { androidx.compose.foundation.relocation.BringIntoViewRequester() }
    var focused by remember { mutableStateOf(false) }
    val keyboard = androidx.compose.foundation.layout.WindowInsets.ime.getBottom(androidx.compose.ui.platform.LocalDensity.current)
    androidx.compose.runtime.LaunchedEffect(focused, keyboard) {
        if (focused) {
            kotlinx.coroutines.delay(120)
            requester.bringIntoView()
        }
    }
    return this
        .bringIntoViewRequester(requester)
        .onFocusEvent { focused = it.isFocused }
}
