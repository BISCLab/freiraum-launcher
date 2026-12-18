package com.bisc.flauncher.ui.settings

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import com.bisc.flauncher.R
import com.bisc.flauncher.data.model.ColorFill
import com.bisc.flauncher.data.model.FillMode
import com.bisc.flauncher.data.model.GradientDirection
import com.bisc.flauncher.data.model.asBrush
import com.bisc.flauncher.ui.theme.defaultBoxFillColorFor
import kotlin.math.roundToInt

/** Where a card stack shows an open color panel: below its preview, so what is colored stays in view. */
class ColorPanelHost {
    var owner: Any? = null
    var content by mutableStateOf<(@Composable () -> Unit)?>(null)
}

val LocalColorPanelHost = staticCompositionLocalOf<ColorPanelHost?> { null }

/**
 * Shows [panel] while it is composed: inside a card stack under the preview, elsewhere slid up from
 * the bottom over the page, which stays visible behind it. [onDismiss] runs on a tap beside it.
 */
@Composable
internal fun ColorPanelPlacement(onDismiss: () -> Unit, panel: @Composable (inDialog: Boolean) -> Unit) {
    val host = LocalColorPanelHost.current
    if (host != null) {
        val latest = rememberUpdatedState(panel)
        val token = remember { Any() }
        DisposableEffect(host) {
            host.owner = token
            host.content = { latest.value(false) }
            onDispose { if (host.owner === token) { host.owner = null; host.content = null } }
        }
        return
    }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        val view = LocalView.current
        SideEffect { (view.parent as? DialogWindowProvider)?.window?.setDimAmount(0.12f) }
        val shown = remember { MutableTransitionState(false) }.apply { targetState = true }
        Box(
            // Above the keyboard, so a typed hex code stays in view.
            Modifier.fillMaxSize().imePadding().pointerInput(Unit) { detectTapGestures { onDismiss() } },
            contentAlignment = Alignment.BottomCenter
        ) {
            AnimatedVisibility(shown, enter = slideInVertically { it } + fadeIn()) {
                Box(Modifier.pointerInput(Unit) { detectTapGestures { } }) { panel(true) }
            }
        }
    }
}

/**
 * The color panel: own color or presets, one color or a gradient, how see-through. Every change
 * goes out at once through [onChange]; [onDone] keeps it, [onCancel] (Back, a swipe down) is for
 * the caller to undo it.
 */
@Composable
internal fun ColorPanel(
    title: String,
    fill: ColorFill,
    /** How solid, 0..1; null = no opacity slider. */
    alpha: Float?,
    gradient: Boolean,
    inDialog: Boolean,
    onChange: (ColorFill, Float) -> Unit,
    onDone: () -> Unit,
    onCancel: () -> Unit,
    onEyedropperCapture: (() -> ImageBitmap?)? = null
) {
    val context = LocalContext.current
    var mode by remember { mutableStateOf(if (gradient) fill.mode else FillMode.SOLID) }
    var direction by remember { mutableStateOf(fill.direction) }
    var first by remember { mutableStateOf(Color(fill.color).copy(alpha = 1f)) }
    var second by remember { mutableStateOf(Color(fill.secondaryColor).copy(alpha = 1f)) }
    var editingSecond by remember { mutableStateOf(false) }
    var solid by remember { mutableFloatStateOf(alpha ?: 1f) }
    var tab by remember { mutableIntStateOf(0) }
    // A preset restarts the picker from the color it sets.
    var generation by remember { mutableIntStateOf(0) }
    val active = if (editingSecond && mode == FillMode.GRADIENT) second else first

    fun emit() = onChange(ColorFill(mode, first.toArgb(), second.toArgb(), direction), solid)
    fun setActive(c: Color) {
        if (editingSecond && mode == FillMode.GRADIENT) second = c.copy(alpha = 1f) else first = c.copy(alpha = 1f)
        emit()
    }
    fun done() {
        RecentColors.add(context, listOfNotNull(first.toArgb(), second.toArgb().takeIf { mode == FillMode.GRADIENT }))
        onDone()
    }
    BackHandler(onBack = onCancel)

    var dragY by remember { mutableFloatStateOf(0f) }
    val closeAt = with(LocalDensity.current) { 96.dp.toPx() }
    // Half the screen; with the keyboard up, a third of what it leaves, so the panel's top stays in view.
    val density = androidx.compose.ui.platform.LocalDensity.current
    val keyboard = with(density) { androidx.compose.foundation.layout.WindowInsets.ime.getBottom(density).toDp() }
    val screen = LocalConfiguration.current.screenHeightDp.dp
    val maxBody = if (keyboard > 0.dp) ((screen - keyboard) * 0.35f).coerceAtLeast(120.dp) else screen * 0.5f
    Column(
        Modifier
            .fillMaxWidth()
            .offset { IntOffset(0, dragY.roundToInt().coerceAtLeast(0)) }
            .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp, bottomStart = if (inDialog) 0.dp else 20.dp, bottomEnd = if (inDialog) 0.dp else 20.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .then(if (inDialog) Modifier.navigationBarsPadding() else Modifier)
            .padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
    ) {
        // A handle to pull it down and away.
        Box(
            Modifier
                .fillMaxWidth()
                .height(22.dp)
                .pointerInput(Unit) {
                    detectVerticalDragGestures(
                        onDragEnd = { if (dragY > closeAt) onCancel() else dragY = 0f },
                        onDragCancel = { dragY = 0f },
                        onVerticalDrag = { change, amount -> change.consume(); dragY += amount }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            Box(Modifier.size(width = 36.dp, height = 4.dp).clip(CircleShape).background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)))
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            PanelSwitch(listOf(stringResource(R.string.color_tab_own), stringResource(R.string.color_tab_presets)), tab, Modifier.weight(1f)) { tab = it }
            val doneLabel = stringResource(R.string.color_done)
            FilledIconButton(onClick = ::done, modifier = Modifier.semantics { contentDescription = doneLabel }) {
                Icon(Icons.Filled.Check, contentDescription = null)
            }
        }
        Text(title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 4.dp, top = 10.dp, bottom = 6.dp))
        if (gradient) {
            PanelSwitch(
                listOf(stringResource(R.string.settings_colorfill_mode_solid), stringResource(R.string.settings_colorfill_mode_gradient)),
                if (mode == FillMode.GRADIENT) 1 else 0
            ) {
                mode = if (it == 1) FillMode.GRADIENT else FillMode.SOLID
                if (mode == FillMode.SOLID) editingSecond = false
                generation++
                emit()
            }
            if (mode == FillMode.GRADIENT) {
                Row(Modifier.fillMaxWidth().padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GradientSlot(stringResource(R.string.settings_colorfill_color_1), first, !editingSecond) { editingSecond = false; generation++ }
                    GradientSlot(stringResource(R.string.settings_colorfill_color_2), second, editingSecond) { editingSecond = true; generation++ }
                    Box(
                        Modifier
                            .weight(1f)
                            .height(36.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(ColorFill(FillMode.GRADIENT, first.toArgb(), second.toArgb(), direction).asBrush())
                    )
                    DirectionButton(Icons.Filled.ArrowDownward, stringResource(R.string.settings_colorfill_direction_top_to_bottom), direction == GradientDirection.TOP_TO_BOTTOM) {
                        direction = GradientDirection.TOP_TO_BOTTOM; emit()
                    }
                    DirectionButton(Icons.Filled.ArrowForward, stringResource(R.string.settings_colorfill_direction_left_to_right), direction == GradientDirection.LEFT_TO_RIGHT) {
                        direction = GradientDirection.LEFT_TO_RIGHT; emit()
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }
        Column(Modifier.heightIn(max = maxBody).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            if (tab == 0) key(generation) {
                ColorPickerControls(color = active, onColorChange = { setActive(it) }, onEyedropperCapture = onEyedropperCapture)
            } else ColorPresets(active) { setActive(it); generation++ }
            if (alpha != null) {
                ColorTrack(
                    label = stringResource(R.string.color_opacity),
                    valueText = "${(solid * 100).roundToInt()} %",
                    position = solid,
                    brush = Brush.horizontalGradient(listOf(active.copy(alpha = 0f), active.copy(alpha = 1f))),
                    checkered = true,
                    thumb = active.copy(alpha = solid),
                    onSettled = { solid = it; emit() }
                )
            }
        }
    }
}

/** Two or more choices in a track, the chosen one in a filled pill. */
@Composable
internal fun PanelSwitch(labels: List<String>, current: Int, modifier: Modifier = Modifier, onPick: (Int) -> Unit) {
    Row(
        modifier
            .fillMaxWidth()
            .height(40.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            .padding(3.dp)
    ) {
        labels.forEachIndexed { i, label ->
            val on = i == current
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(if (on) MaterialTheme.colorScheme.primary else Color.Transparent)
                    .clickable { onPick(i) }
                    .semantics { role = Role.Tab; selected = on },
                contentAlignment = Alignment.Center
            ) {
                Text(label, style = MaterialTheme.typography.labelLarge, maxLines = 1, color = if (on) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface)
            }
        }
    }
}

@Composable
private fun GradientSlot(label: String, color: Color, active: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(color)
            .border(if (active) 3.dp else 1.dp, if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline, CircleShape)
            .clickable(onClick = onClick)
            .semantics { contentDescription = label; selected = active }
    )
}

@Composable
private fun DirectionButton(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, on: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(if (on) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent)
            .clickable(onClick = onClick)
            .semantics { contentDescription = label; selected = on },
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = if (on) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
    }
}

/**
 * A labeled track to slide along (hue, opacity): the thumb follows the finger, [onSettled] runs when
 * it is let go or tapped.
 */
@Composable
internal fun ColorTrack(
    label: String,
    valueText: String?,
    position: Float,
    brush: Brush,
    checkered: Boolean,
    thumb: Color,
    onSettled: (Float) -> Unit,
    onMove: (Float) -> Unit = {}
) {
    var local by remember(position) { mutableFloatStateOf(position) }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
            Text(label.uppercase(), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
            if (valueText != null) Text(if (local == position) valueText else "${(local * 100).roundToInt()} %".takeIf { valueText.endsWith("%") } ?: valueText, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        BoxWithConstraints(
            Modifier
                .fillMaxWidth()
                .height(28.dp)
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragEnd = { onSettled(local) },
                        onDrag = { change, _ ->
                            change.consume()
                            local = (change.position.x / size.width).coerceIn(0f, 1f)
                            onMove(local)
                        }
                    )
                }
                .pointerInput(Unit) {
                    detectTapGestures { at -> local = (at.x / size.width).coerceIn(0f, 1f); onSettled(local) }
                },
            contentAlignment = Alignment.CenterStart
        ) {
            val trackShape = RoundedCornerShape(14.dp)
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(20.dp)
                    .clip(trackShape)
                    .then(if (checkered) Modifier.checkerboard() else Modifier)
                    .background(brush)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, trackShape)
            )
            val thumbSize = 28.dp
            Box(
                Modifier
                    .offset(x = (maxWidth - thumbSize) * local)
                    .size(thumbSize)
                    .clip(CircleShape)
                    .then(if (checkered) Modifier.checkerboard() else Modifier)
                    .background(thumb)
                    .border(3.dp, Color.White, CircleShape)
                    .border(1.dp, Color.Black.copy(alpha = 0.3f), CircleShape)
            )
        }
    }
}

/** Light and dark squares under something see-through, so its transparency shows. */
internal fun Modifier.checkerboard(): Modifier = drawBehind {
    val cell = 6.dp.toPx()
    drawRect(Color.White)
    var y = 0f
    var row = 0
    while (y < size.height) {
        var x = if (row % 2 == 0) 0f else cell
        while (x < size.width) {
            drawRect(Color(0xFFCCCCCC), Offset(x, y), Size(cell, cell))
            x += cell * 2
        }
        y += cell
        row++
    }
}

/** Ready colors: the last ones used, matching ones, the phone's own, a plain palette. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColorPresets(current: Color, onPick: (Color) -> Unit) {
    val context = LocalContext.current
    val recent = remember { RecentColors.load(context) }
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val matching = listOf(MaterialTheme.colorScheme.primary, Color(defaultBoxFillColorFor(dark)), Color.White, Color.Black, Color(0xFF1C1B1F), Color(0xFFF3F1F5))
    val system = remember {
        if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.S) emptyList()
        else listOf(
            android.R.color.system_accent1_200, android.R.color.system_accent1_500, android.R.color.system_accent1_700,
            android.R.color.system_accent2_200, android.R.color.system_accent2_500, android.R.color.system_accent2_700,
            android.R.color.system_accent3_200, android.R.color.system_accent3_500, android.R.color.system_accent3_700,
            android.R.color.system_neutral1_100, android.R.color.system_neutral1_500, android.R.color.system_neutral1_900
        ).map { Color(context.getColor(it)) }.distinct()
    }
    val basic = listOf(
        0xFFE53935, 0xFFD81B60, 0xFF8E24AA, 0xFF5E35B1, 0xFF3949AB, 0xFF1E88E5, 0xFF039BE5, 0xFF00ACC1,
        0xFF00897B, 0xFF43A047, 0xFF7CB342, 0xFFC0CA33, 0xFFFDD835, 0xFFFFB300, 0xFFFB8C00, 0xFFF4511E,
        0xFF6D4C41, 0xFF757575, 0xFF546E7A, 0xFFFFFFFF
    ).map { Color(it) }
    @Composable
    fun Group(title: Int, colors: List<Color>) {
        if (colors.isEmpty()) return
        Text(stringResource(title).uppercase(), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 4.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            colors.forEach { c ->
                val on = c.toArgb() and 0xFFFFFF == current.toArgb() and 0xFFFFFF
                Box(
                    Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(c)
                        .border(if (on) 3.dp else 1.dp, if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline, CircleShape)
                        .clickable { onPick(c) },
                    contentAlignment = Alignment.Center
                ) {
                    if (on) Icon(Icons.Filled.Check, contentDescription = null, tint = if (c.luminance() > 0.5f) Color.Black else Color.White, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Group(R.string.color_presets_recent, recent.map { Color(it) })
        Group(R.string.color_presets_matching, matching)
        Group(R.string.color_presets_system, system)
        Group(R.string.color_presets_basic, basic)
    }
}

/** The last colors taken with the panel, newest first. */
internal object RecentColors {
    private const val KEY = "recent"
    private const val MAX = 8

    fun load(context: android.content.Context): List<Int> =
        context.getSharedPreferences("color_panel", android.content.Context.MODE_PRIVATE)
            .getString(KEY, "").orEmpty().split(',').mapNotNull { it.toIntOrNull() }

    fun add(context: android.content.Context, colors: List<Int>) {
        val list = (colors.map { it or (0xFF shl 24) } + load(context)).distinct().take(MAX)
        context.getSharedPreferences("color_panel", android.content.Context.MODE_PRIVATE)
            .edit().putString(KEY, list.joinToString(",")).apply()
    }
}
