package com.bisc.flauncher.ui.theme

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.bisc.flauncher.data.design.DesignEffects
import com.bisc.flauncher.data.design.EffectMotion
import com.bisc.flauncher.data.model.DEFAULT_EFFECT_DEPTH
import com.bisc.flauncher.data.model.ElementEffect
import com.bisc.flauncher.data.model.DepthStyle
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import com.bisc.flauncher.ui.LocalMotion
import com.bisc.flauncher.ui.MotionLevel

/** The applied design's page color, shown on every page instead of its own background; null = none. */
val LocalDesignPageColor = staticCompositionLocalOf<Int?> { null }

/** The applied design's effects; null when none is applied (the normal, calm look). */
val LocalDesignEffects = staticCompositionLocalOf<DesignEffects?> { null }

/** A sweep gradient turned by [degrees] - the glowing border's light running round its edge. */
private class TurningSweep(private val colors: IntArray, private val stops: FloatArray, private val degrees: Float) : ShaderBrush() {
    override fun createShader(size: Size): Shader {
        val cx = size.width / 2f
        val cy = size.height / 2f
        return android.graphics.SweepGradient(cx, cy, colors, stops).apply {
            setLocalMatrix(android.graphics.Matrix().apply { setRotate(degrees, cx, cy) })
        }
    }
}

/** Like a neon tube: mostly the faint base color, the design's colors in one stretch of the edge. */
private fun sweepColors(effects: DesignEffects): Pair<IntArray, FloatArray> {
    val glow = effects.glowColors.ifEmpty { listOf(0xFF4DFFB0.toInt(), 0xFF4DB8FF.toInt(), 0xFFB47BFF.toInt(), 0xFFFF6AD5.toInt()) }
    val base = effects.baseColor
    val colors = mutableListOf(base, base)
    val stops = mutableListOf(0f, 0.5f)
    glow.forEachIndexed { i, c ->
        colors += c
        stops += 0.6f + 0.3f * i / (glow.size - 1).coerceAtLeast(1)
    }
    colors += base; stops += 0.97f
    colors += base; stops += 1f
    return colors.toIntArray() to stops.toFloatArray()
}

/** The border's turning angle: still, one turn when it appears, or slowly round for good. */
@Composable
private fun rememberGlowAngle(effects: DesignEffects): State<Float> {
    val motion = if (LocalMotion.current == MotionLevel.OFF) EffectMotion.STILL else effects.motion
    return when (motion) {
        EffectMotion.SLOW -> rememberInfiniteTransition(label = "glow").animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(tween((effects.speedSeconds * 1000).toInt(), easing = LinearEasing), RepeatMode.Restart),
            label = "glowAngle"
        )
        EffectMotion.ONCE -> {
            val angle = remember { Animatable(0f) }
            LaunchedEffect(Unit) { angle.animateTo(360f, tween(1400, easing = com.bisc.flauncher.ui.EmphasizedEasing)) }
            angle.asState()
        }
        EffectMotion.STILL -> remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
    }
}

/**
 * The effects on a surface of [shape]: relief (3D), a glowing border, or both. Put it before the
 * surface's own clip so the glow can spread past the edge. [target] is the kind of surface (dock,
 * panel, search, widgets, boxes, folders, cards, buttons, rail, menus). [colors] carries the part's
 * own choice; "like the design" takes what the applied design gives that kind, none without one.
 */
@Composable
fun Modifier.designGlow(shape: Shape, target: String, colors: com.bisc.flauncher.ui.home.dock.ElementColors?): Modifier =
    designGlow(
        shape, target, ownEdge = colors?.showBorder == true, effect = colors?.effect ?: ElementEffect.DESIGN, depth = colors?.depth ?: DEFAULT_EFFECT_DEPTH,
        glowColor = colors?.glowColor, glowMotion = colors?.glowMotion, depthStyle = colors?.depthStyle ?: DepthStyle.RELIEF,
        frost = colors?.frost
    )

@Composable
fun Modifier.designGlow(
    shape: Shape,
    target: String,
    /** The part draws a border of its own: the 3D light edge is left out, so that border shows as set. */
    ownEdge: Boolean = false,
    effect: ElementEffect = ElementEffect.DESIGN,
    depth: Float = DEFAULT_EFFECT_DEPTH,
    /** The part's own glow color; null = the design's colors, or the accent. */
    glowColor: Int? = null,
    /** The part's own glow motion; null = the design's, or once. */
    glowMotion: EffectMotion? = null,
    /** How the part's own 3D looks; under the design, the design's. */
    depthStyle: DepthStyle = DepthStyle.RELIEF,
    /** The part's own frosted glass; null = as the design says, 0 = off. */
    frost: Float? = null
): Modifier {
    val design = LocalDesignEffects.current
    val frostAmount = frost ?: design?.takeIf { target in it.frostTargets }?.frost ?: 0f
    val withDepth = when (effect) {
        ElementEffect.DESIGN -> design != null && design.depth > 0f && target in design.depthTargets
        ElementEffect.DEPTH, ElementEffect.BOTH -> true
        ElementEffect.NONE, ElementEffect.GLOW -> false
    }
    val withGlow = when (effect) {
        ElementEffect.DESIGN -> design != null && design.glowBorder && target in design.targets
        ElementEffect.GLOW, ElementEffect.BOTH -> true
        ElementEffect.NONE, ElementEffect.DEPTH -> false
    }
    val amount = if (effect == ElementEffect.DESIGN) design?.depth ?: 0f else depth
    val style = if (effect == ElementEffect.DESIGN) design?.depthStyle ?: DepthStyle.RELIEF else depthStyle
    val relief = (if (withDepth && amount > 0f) Modifier.depthEffect(shape, amount, style, edge = !ownEdge) else Modifier)
        .frostBehind(shape, frostAmount)
    if (!withGlow) return this.then(relief)
    // The part's own color, else the design's glow, else the accent.
    val accent = androidx.compose.material3.MaterialTheme.colorScheme.primary
    val effects = remember(design, accent, glowColor, glowMotion) {
        val own = glowColor?.let { Color(it) }
        val base = design?.takeIf { it.glowBorder && own == null } ?: (own ?: accent).let { c ->
            DesignEffects(
                glowBorder = true,
                glowColors = listOf(c.toArgb(), androidx.compose.ui.graphics.lerp(c, Color.White, 0.45f).toArgb()),
                baseColor = c.copy(alpha = 0.12f).toArgb(),
                motion = design?.motion ?: EffectMotion.ONCE
            )
        }
        if (glowMotion != null) base.copy(motion = glowMotion) else base
    }
    val (colors, stops) = remember(effects) { sweepColors(effects) }
    val angle = rememberGlowAngle(effects)
    val strength = effects.glowStrength
    val surfaceGlow = effects.surfaceGlow
    return this
        .then(relief)
        .drawBehind {
            if (strength > 0f) {
                val outline = shape.createOutline(size, layoutDirection, this)
                val brush = TurningSweep(colors, stops, angle.value)
                drawOutline(outline, brush, alpha = 0.16f * strength, style = Stroke(width = 12.dp.toPx()))
                drawOutline(outline, brush, alpha = 0.32f * strength, style = Stroke(width = 5.dp.toPx()))
            }
        }
        .drawWithContent {
            drawContent()
            val outline = shape.createOutline(size, layoutDirection, this)
            val brush = TurningSweep(colors, stops, angle.value)
            if (surfaceGlow > 0f) {
                // Light falling in from the edge, fading towards the middle, and a faint tint.
                clipPath(Path().apply { addOutline(outline) }) {
                    drawOutline(outline, brush, alpha = 0.10f * surfaceGlow, style = Stroke(width = 28.dp.toPx()))
                    drawOutline(outline, brush, alpha = 0.16f * surfaceGlow, style = Stroke(width = 12.dp.toPx()))
                    drawOutline(outline, brush, alpha = 0.05f * surfaceGlow)
                }
            }
            drawOutline(outline, brush, style = Stroke(width = 1.5.dp.toPx()))
        }
}

/**
 * The 3D effect of a surface of [shape], in one of three [style]s. Nothing moves, so it is drawn
 * once and costs nothing after. Shadows fall only outside the shape (or, pressed, only inside), so
 * a see-through surface stays clean.
 * - Relief: a soft shadow below, a light edge on top that turns dark towards the bottom, and a faint
 *   sheen over the upper part.
 * - Soft: a dark shadow to the lower right and a light one to the upper left, nothing on the
 *   surface itself; on a page of the same color the part seems to rise out of it.
 * - Pressed: the same two shadows inside the edge, so the part seems pressed into the page.
 * Also used for the tiles beside app icons, so they match the icons' effect.
 */
@Composable
fun Modifier.depthEffect(shape: Shape, depth: Float, style: DepthStyle, edge: Boolean = true): Modifier {
    // On a dark page a white highlight would glow: it is kept faint there, the shadow stronger.
    val darkPage = com.bisc.flauncher.ui.home.LocalSurfaceIsDark.current
        ?: (androidx.compose.material3.MaterialTheme.colorScheme.background.luminance() < 0.5f)
    return when (style) {
        DepthStyle.RELIEF -> designRelief(shape, depth, edge)
        DepthStyle.SOFT -> softRaised(shape, depth, darkPage)
        DepthStyle.PRESSED -> softPressed(shape, depth, darkPage)
    }
}

/** The two soft shadows' colors and reach, the same for surfaces, tiles and icons. */
internal object SoftShadow {
    fun dark(depth: Float, darkPage: Boolean): Int = android.graphics.Color.argb(((if (darkPage) 150 else 60) * depth).toInt().coerceIn(0, 255), 0, 0, 0)
    fun light(depth: Float, darkPage: Boolean): Int = android.graphics.Color.argb(((if (darkPage) 22 else 235) * depth).toInt().coerceIn(0, 255), 255, 255, 255)
    /** How far the shadows reach and how far they are pushed out, in dp. */
    fun blurDp(depth: Float) = 6f + 10f * depth
    fun offsetDp(depth: Float) = 2f + 5f * depth
}

private fun DrawScope.shadowPaint(color: Int, blur: Float, dx: Float, dy: Float) = androidx.compose.ui.graphics.Paint().apply {
    asFrameworkPaint().apply {
        this.color = android.graphics.Color.TRANSPARENT
        setShadowLayer(blur, dx, dy, color)
    }
}

private fun Modifier.softRaised(shape: Shape, depth: Float, darkPage: Boolean): Modifier = this.drawBehind {
    val outline = shape.createOutline(size, layoutDirection, this)
    val path = Path().apply { addOutline(outline) }
    val blur = SoftShadow.blurDp(depth).dp.toPx()
    val offset = SoftShadow.offsetDp(depth).dp.toPx()
    clipPath(path, clipOp = androidx.compose.ui.graphics.ClipOp.Difference) {
        drawContext.canvas.drawOutline(outline, shadowPaint(SoftShadow.dark(depth, darkPage), blur, offset, offset))
        drawContext.canvas.drawOutline(outline, shadowPaint(SoftShadow.light(depth, darkPage), blur, -offset, -offset))
    }
}

private fun Modifier.softPressed(shape: Shape, depth: Float, darkPage: Boolean): Modifier = this.drawWithContent {
    drawContent()
    val outline = shape.createOutline(size, layoutDirection, this)
    val path = Path().apply { addOutline(outline) }
    val blur = (SoftShadow.blurDp(depth) * 0.6f).dp.toPx()
    val offset = (SoftShadow.offsetDp(depth) * 0.8f).dp.toPx()
    // A frame around the shape: its shadow falls inwards over the edge.
    val margin = blur + offset * 2f
    val frame = Path().apply {
        fillType = androidx.compose.ui.graphics.PathFillType.EvenOdd
        addRect(androidx.compose.ui.geometry.Rect(-margin, -margin, size.width + margin, size.height + margin))
        addOutline(outline)
    }
    clipPath(path) {
        drawContext.canvas.drawPath(frame, shadowPaint(SoftShadow.dark(depth, darkPage), blur, offset, offset))
        drawContext.canvas.drawPath(frame, shadowPaint(SoftShadow.light(depth, darkPage), blur, -offset, -offset))
    }
}

/** The relief: shadow below, lit edge, sheen. */
private fun Modifier.designRelief(shape: Shape, depth: Float, edge: Boolean = true): Modifier = this
    .drawBehind {
        val outline = shape.createOutline(size, layoutDirection, this)
        val path = Path().apply { addOutline(outline) }
        clipPath(path, clipOp = androidx.compose.ui.graphics.ClipOp.Difference) {
            drawContext.canvas.drawOutline(outline, shadowPaint(android.graphics.Color.argb((110 * depth).toInt(), 0, 0, 0), 14.dp.toPx() * depth, 0f, 6.dp.toPx() * depth))
        }
    }
    .drawWithContent {
        drawContent()
        val outline = shape.createOutline(size, layoutDirection, this)
        clipPath(Path().apply { addOutline(outline) }) {
            // Sheen: light from above, a little shade at the bottom.
            drawRect(Brush.verticalGradient(0f to Color.White.copy(alpha = 0.14f * depth), 0.55f to Color.Transparent))
            drawRect(Brush.verticalGradient(0.6f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.10f * depth)))
        }
        // The edge: lit on top, shaded below.
        if (edge) drawOutline(
            outline,
            Brush.verticalGradient(0f to Color.White.copy(alpha = 0.55f * depth), 0.5f to Color.White.copy(alpha = 0.06f * depth), 1f to Color.Black.copy(alpha = 0.28f * depth)),
            style = Stroke(width = 1.25.dp.toPx())
        )
    }

/** The design's background extras on top of a page background: a fine grid and soft colored
 *  light spots. Static, so it costs nothing while the screen sits still. */
@Composable
fun DesignBackgroundEffects(modifier: Modifier = Modifier) {
    val effects = LocalDesignEffects.current ?: return
    if (!effects.grid && !effects.blobs) return
    Canvas(modifier = modifier.fillMaxSize()) {
        if (effects.blobs) drawBlobs(effects)
        if (effects.grid) drawGrid(effects)
    }
}

private fun DrawScope.drawBlobs(effects: DesignEffects) {
    val colors = effects.blobColors.ifEmpty { listOf(0xFF4DFFB0.toInt(), 0xFFB47BFF.toInt(), 0xFF4DB8FF.toInt()) }
    // Same spots as the reference: top left, top right, below the bottom.
    val spots = listOf(Offset(0.10f, -0.05f) to 0.75f, Offset(0.95f, 0.10f) to 0.85f, Offset(0.50f, 1.10f) to 1.1f)
    spots.forEachIndexed { i, (spot, reach) ->
        val color = Color(colors[i % colors.size])
        val center = Offset(size.width * spot.x, size.height * spot.y)
        val radius = size.width * reach
        drawCircle(
            brush = Brush.radialGradient(
                0f to color.copy(alpha = 0.13f * effects.blobStrength),
                1f to Color.Transparent,
                center = center,
                radius = radius
            ),
            radius = radius,
            center = center
        )
    }
}

private fun DrawScope.drawGrid(effects: DesignEffects) {
    val step = effects.gridSpacingDp.dp.toPx()
    val color = Color(effects.gridColor)
    val line = 1.dp.toPx()
    var x = 0f
    while (x < size.width) { drawLine(color, Offset(x, 0f), Offset(x, size.height), line); x += step }
    var y = 0f
    while (y < size.height) { drawLine(color, Offset(0f, y), Offset(size.width, y), line); y += step }
}
