package com.bisc.flauncher.ui.settings

import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BorderStyle
import androidx.compose.material.icons.filled.FormatColorFill
import androidx.compose.material.icons.filled.RoundedCorner
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.ui.graphics.toArgb
import com.bisc.flauncher.ui.home.cellShape
import com.bisc.flauncher.ui.accessibleOutline
import androidx.compose.foundation.layout.width
import com.bisc.flauncher.ui.theme.current
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.ui.draw.alpha
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.filled.Check
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.Alignment
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.bisc.flauncher.R
import com.bisc.flauncher.data.model.ElementAppearance
import com.bisc.flauncher.data.model.ElementEffect
import com.bisc.flauncher.data.model.ElementFillMode
import com.bisc.flauncher.data.model.asBrush
import com.bisc.flauncher.data.settings.IconShape
import kotlin.math.roundToInt

/** Human-readable name for the surface an appearance/background section's group title is for
 *  (e.g. "Widget", "Folder", "search function"). A plain passthrough, kept so every call site uses the
 *  same pattern. */
@Composable
fun surfaceLabel(surfaceNameRes: Int): String = stringResource(surfaceNameRes)

/** Corner shape of all text fields in the settings. */
/** The one corner rounding every settings card uses (preference groups, reorderable lists, app
 *  rows, text fields), so no box rounds differently from the one next to it. */
val SettingsCardShape = RoundedCornerShape(12.dp)

val SettingsTextFieldShape = SettingsCardShape

/**
 * One number setting: a title with what it does, a field to type the exact value, and a slider
 * with what each end means. The value is only handed on once the drag ends or a valid number is
 * typed, so saves don't pile up while dragging.
 */
@Composable
internal fun ValueSlider(
    title: String,
    value: Float,
    onSettled: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    startLabel: String,
    endLabel: String,
    unit: String = "%",
    summary: String? = null,
    decimals: Int = 0
) {
    fun round(v: Float): Float = if (decimals == 0) kotlin.math.round(v) else kotlin.math.round(v * 10f) / 10f
    fun show(v: Float): String = if (decimals == 0) round(v).roundToInt().toString() else String.format(java.util.Locale.US, "%.1f", round(v))
    var local by remember(value) { mutableFloatStateOf(value) }
    var focused by remember { mutableStateOf(false) }
    var text by remember { mutableStateOf(show(value)) }
    androidx.compose.runtime.LaunchedEffect(local, focused) { if (!focused) text = show(local) }
    val focus = androidx.compose.ui.platform.LocalFocusManager.current
    fun typed(input: String): Float? = input.replace(',', '.').toFloatOrNull()
    fun commit() {
        val v = typed(text)?.coerceIn(valueRange.start, valueRange.endInclusive)?.let(::round)
        if (v != null && v != value) { local = v; onSettled(v) }
        text = show(v ?: local)
    }
    Column(
        modifier = Modifier.fillMaxWidth().treeRow("$title ${show(local)}${if (unit == "%") " %" else " $unit"}").background(MaterialTheme.colorScheme.surfaceContainer).padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f).padding(end = 12.dp)) {
                Text(title, style = MaterialTheme.typography.bodyLarge)
                if (summary != null) Text(summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            androidx.compose.material3.OutlinedTextField(
                value = text,
                onValueChange = { input ->
                    val clean = input.filterIndexed { i, c -> c.isDigit() || (c == '-' && i == 0 && valueRange.start < 0f) || (decimals > 0 && (c == '.' || c == ',')) }.take(6)
                    text = clean
                    // A number inside the range counts at once; others once the field is left.
                    typed(clean)?.let(::round)?.takeIf { it in valueRange && it != local }?.let { local = it; onSettled(it) }
                },
                singleLine = true,
                suffix = { Text(unit) },
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                    keyboardType = androidx.compose.ui.text.input.KeyboardType.Number,
                    imeAction = androidx.compose.ui.text.input.ImeAction.Done
                ),
                keyboardActions = androidx.compose.foundation.text.KeyboardActions(onDone = { commit(); focus.clearFocus() }),
                shape = SettingsTextFieldShape,
                modifier = Modifier.width(110.dp).onFocusChanged { state ->
                    if (focused && !state.isFocused) commit()
                    focused = state.isFocused
                }
            )
        }
        Slider(
            value = local,
            onValueChange = { local = it },
            onValueChangeFinished = { local = round(local); if (local != value) onSettled(local) },
            valueRange = valueRange
        )
        Row(Modifier.fillMaxWidth()) {
            Text(startLabel, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
            Text(endLabel, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/**
 * Corners picked at a glance: five presets as tiles, each showing a small square with that
 * rounding, and a field for an own value. Every change takes effect at once, so the preview above
 * follows right away.
 */
@Composable
fun CornerPercentPicker(percent: Int, onChange: (Int) -> Unit, max: Int = 100) {
    val presets = listOf(0, 25, 50, 75, 100).filter { it <= max }
    var text by remember(percent) { mutableStateOf(percent.toString()) }
    Column(
        modifier = Modifier.fillMaxWidth().treeRow("$percent %").background(MaterialTheme.colorScheme.surfaceContainer).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            presets.forEach { value ->
                val picked = value == percent
                val frame = RoundedCornerShape(14.dp)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(frame)
                        .background(if (picked) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh)
                        .border(if (picked) 2.dp else 0.dp, if (picked) MaterialTheme.colorScheme.primary else androidx.compose.ui.graphics.Color.Transparent, frame)
                        .selectable(selected = picked, role = androidx.compose.ui.semantics.Role.RadioButton) { onChange(value) }
                        .padding(vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // A square of 28 dp shows the rounding exactly as on the shared scale.
                    Box(
                        Modifier
                            .size(28.dp)
                            .clip(com.bisc.flauncher.ui.theme.PartCornerShape(value))
                            .border(2.dp, if (picked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant, com.bisc.flauncher.ui.theme.PartCornerShape(value))
                    )
                    Text(stringResource(R.string.settings_corner_radius_value, value), style = MaterialTheme.typography.labelMedium,
                        color = if (picked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.settings_corner_own_value), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            androidx.compose.material3.OutlinedTextField(
                value = text,
                onValueChange = { input ->
                    val digits = input.filter { it.isDigit() }.take(3)
                    text = digits
                    digits.toIntOrNull()?.coerceIn(0, max)?.let { if (it != percent) onChange(it) }
                },
                singleLine = true,
                suffix = { Text("%") },
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number),
                shape = SettingsTextFieldShape,
                modifier = Modifier.width(110.dp)
            )
        }
    }
}

/** How much a background is darkened (below 0) or lightened (above 0). */
@Composable
fun ShadeSlider(percent: Int, onSettled: (Int) -> Unit) {
    ValueSlider(
        title = stringResource(R.string.settings_background_shade_label),
        summary = stringResource(R.string.slider_shade_summary),
        value = percent.toFloat(),
        onSettled = { onSettled(it.roundToInt()) },
        valueRange = -100f..100f,
        startLabel = stringResource(R.string.slider_darker),
        endLabel = stringResource(R.string.slider_lighter)
    )
}

/** Icon size relative to normal (100). With [globalDefault], null means the size of all apps;
 *  moving it sets an own size, and a reset row clears it again. */
@Composable
fun IconSizeSlider(percent: Int?, onSettled: (Int?) -> Unit, range: ClosedFloatingPointRange<Float> = 0f..200f, globalDefault: Int? = null) {
    ValueSlider(
        title = stringResource(R.string.settings_icon_size_label),
        summary = if (percent == null && globalDefault != null) stringResource(R.string.settings_element_color_auto_hint) else null,
        value = (percent ?: globalDefault ?: 100).toFloat(),
        onSettled = { onSettled(it.roundToInt()) },
        valueRange = range,
        startLabel = stringResource(R.string.slider_smaller),
        endLabel = stringResource(R.string.slider_bigger)
    )
    if (globalDefault != null && percent != null) AutoResetLine(onClick = { onSettled(null) })
}

/** How see-through something is, 0..1. */
@Composable
fun OpacitySlider(opacity: Float, onSettled: (Float) -> Unit, summary: String? = null) {
    ValueSlider(
        title = stringResource(R.string.settings_background_opacity_label),
        summary = summary,
        value = opacity * 100f,
        onSettled = { onSettled(it / 100f) },
        valueRange = 0f..100f,
        startLabel = stringResource(R.string.slider_see_through),
        endLabel = stringResource(R.string.slider_solid)
    )
}

/** Border thickness in dp. */
@Composable
fun BorderWidthSlider(width: Float, onSettled: (Float) -> Unit) {
    ValueSlider(
        title = stringResource(R.string.slider_border_width),
        value = width,
        onSettled = { onSettled((it * 2f).roundToInt() / 2f) },
        valueRange = 0.5f..6f,
        unit = "dp",
        decimals = 1,
        startLabel = stringResource(R.string.slider_thin),
        endLabel = stringResource(R.string.slider_thick)
    )
}

/** Shared generic radio-list row, one [SettingsPreference] with a trailing [RadioButton]. */
@Composable
fun <T> RadioPreference(
    label: String,
    value: T,
    selected: T,
    onSelect: (T) -> Unit,
    font: FontFamily? = null,
    enabled: Boolean = true,
    summary: String? = null
) {
    SettingsPreference(
        icon = null,
        title = label,
        summary = summary,
        titleFontFamily = font,
        enabled = enabled,
        onClick = { onSelect(value) },
        trailing = { SelectedMark(value == selected) },
        treeText = label.takeIf { value == selected }
    )
}

/** Localized label for one [ElementFillMode] value. */
@Composable
fun elementFillModeLabel(mode: ElementFillMode): String = when (mode) {
    ElementFillMode.NONE -> stringResource(R.string.element_fill_mode_none)
    ElementFillMode.COLOR -> stringResource(R.string.element_fill_mode_color)
}

/** One choice of a fill in the look of [FillModePreference]: a round sample, null = no fill. */
@Composable
fun FillChoiceRow(title: String, sample: Brush?, selected: Boolean, onClick: () -> Unit) {
    SettingsPreference(
        icon = null,
        title = title,
        onClick = onClick,
        leading = {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .then(if (sample != null) Modifier.background(sample, CircleShape) else Modifier)
                    .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
            )
        },
        trailing = { SelectedMark(selected) }
    )
}

/** Radio row for an [ElementFillMode] with a fill preview. */
@Composable
fun FillModePreference(
    value: ElementFillMode,
    selected: ElementFillMode,
    onSelect: (ElementFillMode) -> Unit,
    customFill: Brush? = null
) {
    SettingsPreference(
        icon = null,
        title = elementFillModeLabel(value),
        onClick = { onSelect(value) },
        leading = {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .let { base ->
                        when (value) {
                            ElementFillMode.NONE -> base.border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                            ElementFillMode.COLOR -> base
                                .background(customFill ?: Brush.linearGradient(listOf(Color.White, Color.Black)), CircleShape)
                                .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                        }
                    }
            )
        },
        trailing = { SelectedMark(value == selected) }
    )
}

/**
 * The one block for how a part looks, the same on every page and always in this order:
 * Fläche (fill and opacity), Rahmen, Schrift and, where the part has corners, Ecken.
 * [corner] null = the part has no corners to set here.
 */
@Composable
fun ElementAppearanceSection(
    appearance: ElementAppearance,
    onAppearanceChange: (ElementAppearance) -> Unit,
    allowNone: Boolean = true,
    onEyedropperCapture: (() -> androidx.compose.ui.graphics.ImageBitmap?)? = null,
    /** False for full-screen surfaces (e.g. the search page), which have no edge to frame. */
    showBorder: Boolean = true,
    corner: Int? = null,
    onCornerChange: (Int) -> Unit = {},
    cornerInfo: String? = null
) {
    val resetLabel = stringResource(R.string.color_back_to_all)
    var colorEditorOpen by remember { mutableStateOf(false) }
    // Fläche: none, or a color (tapping it opens the color editor).
    SettingsPreferenceGroup(title = stringResource(R.string.settings_element_fill_label), icon = Icons.Filled.FormatColorFill) {
        ElementFillMode.entries.filter { allowNone || it != ElementFillMode.NONE }.forEach { mode ->
            FillModePreference(
                value = mode,
                selected = appearance.fillMode,
                customFill = appearance.fill.asBrush(),
                onSelect = { selected ->
                    onAppearanceChange(appearance.copy(fillMode = selected))
                    if (selected == ElementFillMode.COLOR) colorEditorOpen = true
                }
            )
        }
    }
    if (colorEditorOpen) {
        // Color, gradient and how see-through, shown at once; Back puts the fill back as it was.
        val start = remember { appearance }
        val latest = androidx.compose.runtime.rememberUpdatedState(appearance)
        val cancel = { onAppearanceChange(latest.value.copy(fill = start.fill, opacity = start.opacity)); colorEditorOpen = false }
        ColorPanelPlacement(onDismiss = cancel) { inDialog ->
            ColorPanel(
                title = stringResource(R.string.look_fill_color),
                fill = start.fill,
                alpha = start.opacity,
                gradient = true,
                inDialog = inDialog,
                onChange = { fill, a -> onAppearanceChange(latest.value.copy(fillMode = ElementFillMode.COLOR, fill = fill, opacity = a)) },
                onDone = { colorEditorOpen = false },
                onCancel = cancel,
                onEyedropperCapture = onEyedropperCapture
            )
        }
    }

    // Rahmen: on or off, then its width and color.
    if (showBorder) BorderSection(
        enabled = appearance.borderEnabled,
        onEnabled = { onAppearanceChange(appearance.copy(borderEnabled = it)) },
        width = appearance.borderWidth,
        onWidth = { onAppearanceChange(appearance.copy(borderWidth = it)) },
        // Without its own, the color it really is drawn in.
        color = appearance.borderColor ?: com.bisc.flauncher.ui.home.dock.resolveElementColors(appearance).borderColor.toArgb(),
        onColor = { onAppearanceChange(appearance.copy(borderColor = it)) },
        onResetColor = if (appearance.borderColor != null) ({ onAppearanceChange(appearance.copy(borderColor = null)) }) else null,
        resetLabel = resetLabel
    )

    // Schrift: the color of text and symbols on it.
    SettingsPreferenceGroup(title = stringResource(R.string.look_text_label), icon = Icons.Filled.TextFields) {
        ColorPickerRow(
            withAlpha = true,
            title = stringResource(R.string.settings_element_text_color_label),
            color = appearance.contentColor ?: com.bisc.flauncher.ui.home.dock.resolveElementColors(appearance).contentColor.toArgb(),
            onColorChange = { onAppearanceChange(appearance.copy(contentColor = it)) },
            onReset = if (appearance.contentColor != null) ({ onAppearanceChange(appearance.copy(contentColor = null)) }) else null,
            resetLabel = resetLabel
        )
    }

    // Effekt: only where the part has an edge to stand out with.
    if (showBorder) EffectSection(appearance, onAppearanceChange)

    // Ecken.
    if (corner != null) CornersSection(corner, onCornerChange, cornerInfo)
}

/** The one border block of every part: on or off, then how wide and which color. */
@Composable
fun BorderSection(
    enabled: Boolean,
    onEnabled: (Boolean) -> Unit,
    width: Float,
    onWidth: (Float) -> Unit,
    color: Int,
    onColor: (Int) -> Unit,
    onResetColor: (() -> Unit)? = null,
    resetLabel: String? = null,
    summary: String? = null,
    colorSummary: String? = null
) {
    SettingsPreferenceGroup(title = stringResource(R.string.settings_element_border_label), icon = Icons.Filled.BorderStyle) {
        DraftSwitchRow(stringResource(R.string.look_border_show), enabled, onEnabled, summary = summary)
        SubRows(enabled) {
            item(20.dp) { BorderWidthSlider(width, onWidth) }
            item(28.dp) {
                ColorPickerRow(
                    withAlpha = true,
                    title = stringResource(R.string.settings_element_border_color),
                    summary = colorSummary,
                    color = color,
                    onColorChange = onColor,
                    onReset = onResetColor,
                    resetLabel = resetLabel
                )
            }
        }
    }
}

/**
 * What a part shows over its fill, as a small table: 3D and the glowing border, each switched on its
 * own (both on = both), each with its settings right below it - how deep the 3D is, the glow's color
 * (own or accent) and how it moves. "Like the design" is offered only while a design with effects
 * is applied. App icons use it too, without the glowing border and the design's choice ([forIcons]).
 */
@Composable
fun EffectSection(appearance: ElementAppearance, onAppearanceChange: (ElementAppearance) -> Unit, forIcons: Boolean = false) {
    val design = com.bisc.flauncher.ui.theme.LocalDesignEffects.current?.takeIf { !forIcons }
    val designHasEffects = design != null && (design.depth > 0f || design.glowBorder || design.frost > 0f)
    val shown = if (!designHasEffects && appearance.effect == ElementEffect.DESIGN) ElementEffect.NONE else appearance.effect
    val likeDesign = shown == ElementEffect.DESIGN
    val depthOn = shown == ElementEffect.DEPTH || shown == ElementEffect.BOTH
    val glowOn = shown == ElementEffect.GLOW || shown == ElementEffect.BOTH
    fun set(depth: Boolean, glow: Boolean) = onAppearanceChange(appearance.copy(effect = when {
        depth && glow -> ElementEffect.BOTH
        depth -> ElementEffect.DEPTH
        glow -> ElementEffect.GLOW
        else -> ElementEffect.NONE
    }))
    SettingsPreferenceGroup(title = stringResource(R.string.look_effect_label), icon = Icons.Filled.AutoAwesome, info = stringResource(if (forIcons) R.string.look_effect_info_icons else R.string.look_effect_info)) {
        if (designHasEffects) DraftSwitchRow(
            stringResource(R.string.look_effect_design),
            likeDesign,
            // Frosted glass goes with it: the design's, or off.
            { onAppearanceChange(appearance.copy(effect = if (it) ElementEffect.DESIGN else ElementEffect.NONE, frost = if (it) null else 0f)) },
            summary = stringResource(R.string.look_effect_design_summary)
        )
        if (!likeDesign) {
            DraftSwitchRow(stringResource(R.string.look_effect_depth), depthOn, { set(it, glowOn) }, summary = stringResource(R.string.look_effect_depth_summary))
            SubRows(depthOn) {
                item(20.dp) { SettingsChoiceRow(
                    title = stringResource(R.string.look_effect_depth_style),
                    options = listOf(
                        com.bisc.flauncher.data.model.DepthStyle.RELIEF to stringResource(R.string.look_effect_style_relief),
                        com.bisc.flauncher.data.model.DepthStyle.SOFT to stringResource(R.string.look_effect_style_soft),
                        com.bisc.flauncher.data.model.DepthStyle.PRESSED to stringResource(R.string.look_effect_style_pressed)
                    ),
                    selected = appearance.depthStyle,
                    onSelect = { onAppearanceChange(appearance.copy(depthStyle = it)) },
                    info = stringResource(R.string.look_effect_depth_style_info),
                    below = true
                ) }
                item(20.dp) { DepthSlider(appearance.depth, { onAppearanceChange(appearance.copy(depth = it)) }) }
            }
            if (!forIcons) DraftSwitchRow(stringResource(R.string.look_effect_glow), glowOn, { set(depthOn, it) }, summary = stringResource(R.string.look_effect_glow_summary))
            SubRows(glowOn) { item(28.dp) {
                val accent = MaterialTheme.colorScheme.primary.toArgb()
                ColorPickerRow(
                    withAlpha = true,
                    title = stringResource(R.string.look_effect_glow_color),
                    summary = if (appearance.glowColor == null) stringResource(
                        if (design?.glowBorder == true) R.string.look_effect_glow_color_design else R.string.look_effect_glow_color_accent
                    ) else null,
                    color = appearance.glowColor ?: design?.glowColors?.firstOrNull()?.takeIf { design.glowBorder } ?: accent,
                    onColorChange = { onAppearanceChange(appearance.copy(glowColor = it)) },
                    onReset = if (appearance.glowColor != null) ({ onAppearanceChange(appearance.copy(glowColor = null)) }) else null,
                    resetLabel = stringResource(if (design?.glowBorder == true) R.string.look_effect_glow_color_design else R.string.look_effect_glow_color_accent)
                )
            }
            item(20.dp) {
                val motion = appearance.glowMotion ?: design?.motion ?: com.bisc.flauncher.data.design.EffectMotion.ONCE
                SettingsChoiceRow(
                    title = stringResource(R.string.designs_effect_motion),
                    options = listOf(
                        com.bisc.flauncher.data.design.EffectMotion.STILL to stringResource(R.string.designs_effect_still),
                        com.bisc.flauncher.data.design.EffectMotion.ONCE to stringResource(R.string.look_effect_motion_once),
                        com.bisc.flauncher.data.design.EffectMotion.SLOW to stringResource(R.string.look_effect_motion_slow)
                    ),
                    selected = motion,
                    onSelect = { onAppearanceChange(appearance.copy(glowMotion = it)) },
                    info = stringResource(R.string.designs_effect_slow_summary),
                    below = true
                )
            } }
            if (!forIcons) {
                val frost = appearance.frost ?: 0f
                DraftSwitchRow(
                    stringResource(R.string.look_effect_frost),
                    frost > 0f,
                    { onAppearanceChange(appearance.copy(frost = if (it) com.bisc.flauncher.data.model.DEFAULT_FROST else 0f)) },
                    summary = stringResource(if (com.bisc.flauncher.ui.theme.frostAvailable) R.string.look_effect_frost_summary else R.string.look_effect_frost_old_android)
                )
                SubRows(frost > 0f) { item(20.dp) { FrostSlider(frost, { onAppearanceChange(appearance.copy(frost = it)) }) } }
            }
        }
    }
}

/** How strongly frosted glass blurs the background behind. */
@Composable
fun FrostSlider(frost: Float, onSettled: (Float) -> Unit) {
    ValueSlider(
        title = stringResource(R.string.look_effect_frost_amount),
        value = frost * 100f,
        onSettled = { onSettled((it / 100f).coerceIn(0.1f, 1f)) },
        valueRange = 10f..100f,
        startLabel = stringResource(R.string.slider_light),
        endLabel = stringResource(R.string.slider_strong)
    )
}

/** How deep the 3D relief is. */
@Composable
fun DepthSlider(depth: Float, onSettled: (Float) -> Unit) {
    ValueSlider(
        title = stringResource(R.string.look_effect_depth_amount),
        value = depth * 100f,
        onSettled = { onSettled((it / 100f).coerceIn(0.1f, 1f)) },
        valueRange = 10f..100f,
        startLabel = stringResource(R.string.slider_flat),
        endLabel = stringResource(R.string.slider_deep)
    )
}

/** The corners of a part, under the same heading everywhere. */
@Composable
fun CornersSection(percent: Int, onChange: (Int) -> Unit, info: String? = null, max: Int = 100) {
    SettingsPreferenceGroup(title = stringResource(R.string.looks_tab_corners), icon = Icons.Filled.RoundedCorner, info = info) {
        CornerPercentPicker(percent = percent, onChange = onChange, max = max)
    }
}

/** Captions toggle + (when on) text color, as one connected card - shared by the Dock's and
 *  Favorites Panel's own Elements screens. The color reuses [ElementAppearance.contentColor],
 *  the same "Text color" already shown elsewhere for a row, so there's only one text-color
 *  setting per row rather than a second one specific to captions. */
@Composable
fun CaptionsSection(
    showLabels: Boolean,
    onShowLabelsChange: (Boolean) -> Unit,
    appearance: ElementAppearance,
    onAppearanceChange: (ElementAppearance) -> Unit,
    title: String? = stringResource(R.string.captions_title)
) {
    SettingsPreferenceGroup(title = title, icon = androidx.compose.material.icons.Icons.Filled.TextFields) {
        CaptionsRows(showLabels, onShowLabelsChange, appearance, onAppearanceChange)
    }
}

/** The rows of [CaptionsSection] without its own card - for joining a card with other switches. */
@Composable
fun CaptionsRows(
    showLabels: Boolean,
    onShowLabelsChange: (Boolean) -> Unit,
    appearance: ElementAppearance,
    onAppearanceChange: (ElementAppearance) -> Unit
) {
    DraftSwitchRow(stringResource(R.string.settings_element_show_labels_label), showLabels, onShowLabelsChange)
    // The color hangs under the switch on a guide line: it belongs to the captions.
    SubRows(showLabels) {
        item(28.dp) {
            ColorPickerRow(
                withAlpha = true,
                title = stringResource(R.string.settings_element_text_color_label),
                color = appearance.contentColor ?: com.bisc.flauncher.ui.home.dock.resolveElementColors(appearance).contentColor.toArgb(),
                onColorChange = { onAppearanceChange(appearance.copy(contentColor = it)) },
                onReset = if (appearance.contentColor != null) ({ onAppearanceChange(appearance.copy(contentColor = null)) }) else null,
                resetLabel = stringResource(R.string.color_back_to_all)
            )
        }
    }
}

@Composable
fun AutomaticColorPicker(title: String, custom: Int?, automaticSeed: Int, onChange: (Int?) -> Unit, ownGroup: Boolean = true, withAlpha: Boolean = false) {
    ColorPickerSection(
        withAlpha = withAlpha,
        title = title,
        summary = if (custom == null) stringResource(R.string.settings_element_color_auto_hint) else null,
        color = custom ?: automaticSeed,
        onColorChange = { onChange(it) },
        ownGroup = ownGroup,
        onReset = if (custom != null) ({ onChange(null) }) else null
    )
}

/** A titled full-screen editor page (color pickers and other detail editors). With [onSave] it
 *  edits a draft: the save pill on top commits it and closes, and leaving while [dirty] asks first. */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun SettingsEditPage(
    title: String,
    onDismiss: () -> Unit,
    onSave: (() -> Unit)? = null,
    dirty: Boolean = false,
    /** Stays on top while the content below scrolls, e.g. a live preview of what is edited. */
    header: (@Composable () -> Unit)? = null,
    /** At the bottom, riding on the keyboard, e.g. the keyboard cover tried on it. */
    footer: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    // Inside a page's card stack it opens in the Adjust card, so the replica stays a tap away.
    LocalStackSubPageHost.current?.let { host ->
        HostedEditPage(host, title, onDismiss, onSave, dirty, header, content)
        return
    }
    var confirmLeave by remember { mutableStateOf(false) }
    val guardedDismiss = { if (onSave != null && dirty) confirmLeave = true else onDismiss() }
    if (confirmLeave) {
        UnsavedChangesDialog(
            onSave = { confirmLeave = false; onSave?.invoke(); onDismiss() },
            onDiscard = { confirmLeave = false; onDismiss() },
            onKeepEditing = { confirmLeave = false }
        )
    }
    androidx.compose.ui.window.Dialog(
        onDismissRequest = guardedDismiss,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        val view = androidx.compose.ui.platform.LocalView.current
        val lightBackground = MaterialTheme.colorScheme.background.luminance() > 0.5f
        androidx.compose.runtime.SideEffect {
            (view.parent as? androidx.compose.ui.window.DialogWindowProvider)?.window?.let { window ->
                androidx.core.view.WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = lightBackground
                    isAppearanceLightNavigationBars = lightBackground
                }
            }
        }
        androidx.compose.material3.Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            androidx.compose.material3.Scaffold(
                topBar = {
                    androidx.compose.material3.TopAppBar(
                        windowInsets = settingsTopBarInsets(),
                        title = { Text(title, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis) },
                        navigationIcon = {
                            androidx.compose.material3.IconButton(onClick = guardedDismiss) {
                                androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.AutoMirrored.Filled.ArrowBack, contentDescription = androidx.compose.ui.res.stringResource(com.bisc.flauncher.R.string.settings_back))
                            }
                        },
                        actions = { if (onSave != null) SavePill(dirty, onSave = { onSave(); onDismiss() }, onDiscard = onDismiss) }
                    )
                },
                bottomBar = {
                    if (footer != null) Column(modifier = Modifier.imePadding()) { footer() }
                }
            ) { padding ->
                androidx.compose.foundation.layout.Box(modifier = Modifier.padding(padding).fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                    Column(modifier = Modifier.widthIn(max = com.bisc.flauncher.ui.MaxContentWidth).fillMaxWidth()) {
                        if (header != null) {
                            androidx.compose.foundation.layout.Box(modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 4.dp)) { header() }
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .then(if (footer == null) Modifier.imePadding() else Modifier)
                                .verticalScroll(rememberScrollState())
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                            content = content
                        )
                    }
                }
            }
        }
    }
}

/** Insets for a settings top bar: the status bar as usual, or. */
@Composable
fun settingsTopBarInsets(): androidx.compose.foundation.layout.WindowInsets =
    androidx.compose.foundation.layout.WindowInsets.systemBars
        .union(androidx.compose.foundation.layout.WindowInsets.displayCutout)
        .only(androidx.compose.foundation.layout.WindowInsetsSides.Horizontal + androidx.compose.foundation.layout.WindowInsetsSides.Top)

/** Full-screen dialog page whose content does *not* scroll as a whole. */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun SettingsFixedDialog(
    title: String,
    onDismiss: () -> Unit,
    actions: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit = {},
    bottomBar: @Composable () -> Unit = {},
    content: @Composable ColumnScope.() -> Unit
) {
    androidx.compose.ui.window.Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        val view = androidx.compose.ui.platform.LocalView.current
        val lightBackground = MaterialTheme.colorScheme.background.luminance() > 0.5f
        androidx.compose.runtime.SideEffect {
            (view.parent as? androidx.compose.ui.window.DialogWindowProvider)?.window?.let { window ->
                androidx.core.view.WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = lightBackground
                    isAppearanceLightNavigationBars = lightBackground
                }
            }
        }
        androidx.compose.material3.Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            androidx.compose.material3.Scaffold(
                modifier = Modifier.imePadding(),
                topBar = {
                    androidx.compose.material3.TopAppBar(
                        windowInsets = settingsTopBarInsets(),
                        title = { Text(title, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis) },
                        navigationIcon = {
                            androidx.compose.material3.IconButton(onClick = onDismiss) {
                                androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.AutoMirrored.Filled.ArrowBack, contentDescription = androidx.compose.ui.res.stringResource(com.bisc.flauncher.R.string.settings_back))
                            }
                        },
                        actions = actions
                    )
                },
                bottomBar = bottomBar
            ) { padding ->
                Column(
                    modifier = Modifier.padding(padding).fillMaxSize().wrapContentWidth(Alignment.CenterHorizontally).widthIn(max = com.bisc.flauncher.ui.MaxContentWidth).padding(horizontal = 16.dp),
                    content = content
                )
            }
        }
    }
}


/**
 * Picks one of two or three short options right in place. The rule for every menu: this bar when
 * the options are short and need no description, a list of [RadioPreference] rows when one needs a
 * description or there are more than three. Without a [title] the bar sits alone under the group's
 * heading.
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun <T> SettingsChoiceRow(title: String?, options: List<Pair<T, String>>, selected: T, onSelect: (T) -> Unit, info: String? = null, below: Boolean = false) {
    // Each option as wide as the longest one, so none is cut, in any language.
    val measurer = androidx.compose.ui.text.rememberTextMeasurer()
    val labelStyle = MaterialTheme.typography.labelLarge
    val density = androidx.compose.ui.platform.LocalDensity.current
    val segment = with(density) { options.maxOf { measurer.measure(it.second, labelStyle).size.width }.toDp() } + 32.dp
    val needed = segment * options.size
    // Room beside the title: about half the row. Four or more options, or labels too long, go below it.
    val rowWidth = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp.dp.coerceAtMost(com.bisc.flauncher.ui.MaxContentWidth) - 64.dp
    val chosen = options.firstOrNull { it.first == selected }?.second.orEmpty()
    if (title == null || options.size >= 4 || below || needed > rowWidth * 0.55f) {
        Column(modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainer).then(if (title == null) Modifier.treeRow(chosen).padding(top = 16.dp) else Modifier)) {
            if (title != null) SettingsPreference(icon = null, title = title, info = info, onClick = null, trailing = null, treeText = "$title: $chosen")
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 16.dp)) {
                options.forEachIndexed { index, (value, label) ->
                    SegmentedButton(
                        selected = value == selected,
                        onClick = { onSelect(value) },
                        shape = SegmentedButtonDefaults.itemShape(index, options.size),
                        icon = {},
                        label = { com.bisc.flauncher.ui.FitText(label, maxLines = 1, softWrap = false, overflow = androidx.compose.ui.text.style.TextOverflow.Clip, modifier = Modifier) }
                    )
                }
            }
        }
        return
    }
    SettingsPreference(
        icon = null,
        title = title,
        info = info,
        onClick = null,
        treeText = "$title: $chosen",
        trailing = {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.width(needed)) {
                options.forEachIndexed { index, (value, label) ->
                    SegmentedButton(
                        selected = value == selected,
                        onClick = { onSelect(value) },
                        shape = SegmentedButtonDefaults.itemShape(index, options.size),
                        icon = {},
                        label = { com.bisc.flauncher.ui.FitText(label, maxLines = 1, softWrap = false, overflow = androidx.compose.ui.text.style.TextOverflow.Clip, modifier = Modifier) }
                    )
                }
            }
        }
    )
}

/** One tile of a [SettingsTileGrid]. [badge] is a short fact in the accent color (a count, the choice). */
class SettingsTile(
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val title: String,
    val summary: String? = null,
    val badge: String? = null,
    /** The area the tile leads to, for its color; null = the area of the page it is on. */
    val area: com.bisc.flauncher.ui.theme.SettingsArea? = null,
    val onClick: () -> Unit
)

/**
 * Overview pages: big tiles side by side instead of a long list. Every tile of a grid has the same
 * size, and symbol and name sit at the same height in all of them. Small tiles (three or more in a
 * line) show symbol, name and at most a short badge, never a summary, and are equally tall on
 * every page.
 */
@Composable
fun SettingsTileGrid(tiles: List<SettingsTile>, columns: Int = 2, title: String? = null, info: String? = null, compact: Boolean = false) {
    val small = columns >= 3
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (title != null) SettingsGroupLabel(title, info = info)
        androidx.compose.ui.layout.Layout(
            modifier = Modifier.fillMaxWidth(),
            content = {
                tiles.forEach { tile ->
                    Column(
                        modifier = Modifier
                            .clip(SettingsCardShape)
                            .background(MaterialTheme.colorScheme.surfaceContainer)
                            .accessibleOutline(SettingsCardShape)
                            .clickable(onClick = tile.onClick)
                            .padding(horizontal = if (small) 10.dp else 14.dp, vertical = if (compact) 10.dp else if (small) 14.dp else 16.dp),
                        horizontalAlignment = if (small) Alignment.CenterHorizontally else Alignment.Start,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AreaSymbol(tile.icon, tile.area, if (small) 40.dp else 44.dp)
                        WholeWordsText(
                            tile.title,
                            style = if (small) MaterialTheme.typography.labelLarge else MaterialTheme.typography.titleMedium,
                            textAlign = if (small) androidx.compose.ui.text.style.TextAlign.Center else null,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                        if (!small) tile.summary?.let {
                            Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 3)
                        }
                        tile.badge?.let {
                            com.bisc.flauncher.ui.FitText(it, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, maxLines = 1,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Clip,
                                textAlign = if (small) androidx.compose.ui.text.style.TextAlign.Center else null, modifier = Modifier)
                        }
                    }
                }
            }
        ) { measurables, constraints ->
            val gap = 10.dp.roundToPx()
            val width = ((constraints.maxWidth - gap * (columns - 1)) / columns).coerceAtLeast(0)
            // One height for the whole grid: the tallest tile's, and for small tiles never below the
            // shared small height, so small tiles match from page to page.
            val tallest = measurables.maxOfOrNull { it.maxIntrinsicHeight(width) } ?: 0
            val height = if (small) maxOf(tallest, (if (compact) COMPACT_TILE_HEIGHT else SMALL_TILE_HEIGHT).roundToPx()) else tallest
            val placeables = measurables.map { it.measure(androidx.compose.ui.unit.Constraints.fixed(width, height)) }
            val rows = (placeables.size + columns - 1) / columns
            layout(constraints.maxWidth, (rows * height + (rows - 1).coerceAtLeast(0) * gap).coerceAtLeast(0)) {
                placeables.forEachIndexed { i, p -> p.place((i % columns) * (width + gap), (i / columns) * (height + gap)) }
            }
        }
    }
}

private val SMALL_TILE_HEIGHT = 124.dp
/** Tiles that only have a name (the quick access): no room kept for a short fact. */
private val COMPACT_TILE_HEIGHT = 96.dp

/**
 * A tile's name: at most two lines, and never broken inside a word. When a word is too long for the
 * width ("Startbildschirm" in a small tile), the text gets a little smaller until it fits.
 */
@Composable
internal fun WholeWordsText(
    text: String,
    style: androidx.compose.ui.text.TextStyle,
    textAlign: androidx.compose.ui.text.style.TextAlign?,
    modifier: Modifier = Modifier
) {
    // Shrinks step by step after each layout that broke a word, and only shows once it fits.
    var scale by remember(text, style) { androidx.compose.runtime.mutableFloatStateOf(1f) }
    var ready by remember(text, style) { mutableStateOf(false) }
    val scaled = if (scale == 1f) style else style.copy(fontSize = style.fontSize * scale, lineHeight = style.fontSize * scale * 1.25f)
    Text(
        text,
        style = scaled,
        textAlign = textAlign,
        maxLines = 2,
        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
        modifier = modifier.drawWithContent { if (ready) drawContent() },
        onTextLayout = { layout ->
            val brokenWord = (0 until layout.lineCount - 1).any { line ->
                val end = layout.getLineEnd(line)
                end in 1 until text.length && !text[end - 1].isWhitespace() && !text[end].isWhitespace() && text[end - 1] != '-'
            }
            // Down to about two thirds of the size; past that it would not read well anyway.
            if ((brokenWord || layout.hasVisualOverflow) && scale > 0.66f) scale *= 0.94f else ready = true
        }
    )
}

/** The mark of a choice: a filled circle with a check when chosen, an empty ring when not. Same as
 *  in the choice windows (see ChoicePanel). */
@Composable
fun SelectedMark(selected: Boolean) {
    val shape = androidx.compose.foundation.shape.CircleShape
    Box(
        modifier = Modifier
            .size(28.dp)
            .clip(shape)
            .then(
                if (selected) Modifier.background(MaterialTheme.colorScheme.primary)
                else Modifier.border(2.dp, MaterialTheme.colorScheme.outline, shape)
            ),
        contentAlignment = Alignment.Center
    ) {
        if (selected) Icon(androidx.compose.material.icons.Icons.Filled.Check, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(18.dp))
    }
}

/** One tile of a [PictureChoiceGrid]: a picture of what it means, its name, and whether it is on. */
class PictureChoice(
    val label: String,
    val selected: Boolean,
    val onClick: () -> Unit,
    /** Off shows dimmed with a crossed-out eye instead of an empty frame (for things shown or hidden). */
    val dimWhenOff: Boolean = false,
    val picture: @Composable androidx.compose.foundation.layout.BoxScope.() -> Unit
)

/**
 * Choices as equal tiles with a picture each, three to a line: the one that is on with an accent
 * edge and a check, its name in the accent. [toggles] = each tile switches on its own (a switch for
 * screen readers); otherwise one of them is picked (a radio button for screen readers).
 */
@Composable
fun PictureChoiceGrid(choices: List<PictureChoice>, title: String? = null, info: String? = null, toggles: Boolean = false, pictureAspect: Float = 1f, icon: androidx.compose.ui.graphics.vector.ImageVector? = null) {
    // With a title it is a heading of the settings tree; closed it names what is picked.
    if (title != null) {
        val picked = choices.filter { it.selected }.joinToString(" · ") { it.label }
        return TreeFrame(title, icon, { picked.ifBlank { null } }, null, info, startOpen = false, keepComposed = true) {
            TreeBranchBody { item(40.dp) { PictureChoiceGrid(choices, null, null, toggles, pictureAspect) } }
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        com.bisc.flauncher.ui.EqualGrid(count = choices.size, columns = 3) { index ->
            val choice = choices[index]
            val frame = RoundedCornerShape(18.dp)
            val stateText = stringResource(if (choice.selected) R.string.settings_choice_on else R.string.settings_choice_off)
            Column(
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .then(
                        if (toggles) Modifier.toggleable(value = choice.selected, role = androidx.compose.ui.semantics.Role.Switch, onValueChange = { choice.onClick() })
                        else Modifier.selectable(selected = choice.selected, role = androidx.compose.ui.semantics.Role.RadioButton, onClick = choice.onClick)
                    )
                    .androidxSemanticsState(stateText),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier.fillMaxWidth().aspectRatio(pictureAspect),
                    contentAlignment = Alignment.Center
                ) {
                    Box(modifier = Modifier.fillMaxSize().clip(frame).background(MaterialTheme.colorScheme.surfaceContainer)) {
                        Box(
                            modifier = Modifier.fillMaxSize().alpha(if (!choice.selected && choice.dimWhenOff) 0.35f else 1f),
                            contentAlignment = Alignment.Center,
                            content = choice.picture
                        )
                    }
                    // The frame on top and outside the clip, so its corners stay whole.
                    Box(
                        Modifier.matchParentSize().border(
                            if (choice.selected) 3.dp else 1.dp,
                            if (choice.selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                            frame
                        )
                    )
                    if (choice.selected) {
                        Box(modifier = Modifier.align(Alignment.TopEnd).padding(6.dp)) { SelectedMark(true) }
                    } else if (choice.dimWhenOff) {
                        Icon(
                            androidx.compose.material.icons.Icons.Filled.VisibilityOff,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.align(Alignment.TopEnd).padding(8.dp).size(22.dp)
                        )
                    }
                }
                Text(
                    choice.label,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (choice.selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    maxLines = 2,
                    modifier = Modifier.padding(top = 8.dp, bottom = 2.dp)
                )
            }
        }
    }
}

/** Says "on" or "off" to screen readers, next to the role the tile already has. */
private fun Modifier.androidxSemanticsState(state: String): Modifier =
    this.semantics { stateDescription = state }

/** A symbol in black or white on a circle tinted in its area's color - the same everywhere in the
 *  settings, so the symbol keeps its contrast and the color tells the area. */
@Composable
fun AreaSymbol(icon: androidx.compose.ui.graphics.vector.ImageVector, area: com.bisc.flauncher.ui.theme.SettingsArea? = null, size: androidx.compose.ui.unit.Dp = 40.dp) {
    val color = area?.current() ?: MaterialTheme.colorScheme.primary
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    Box(
        modifier = Modifier.size(size).clip(RoundedCornerShape(size * 0.35f)).background(color.copy(alpha = if (dark) 0.30f else 0.20f)),
        contentAlignment = Alignment.Center
    ) { Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(size * 0.55f)) }
}

