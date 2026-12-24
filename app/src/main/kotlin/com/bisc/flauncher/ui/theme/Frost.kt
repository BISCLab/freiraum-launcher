package com.bisc.flauncher.ui.theme

import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.ceil
import kotlin.math.roundToInt

/**
 * A background that surfaces on it can show blurred through themselves (frosted glass). The
 * background records what it draws; each frosted surface draws its own piece of that, blurred,
 * inside its shape. Android has no blur of what lies behind a view, so this is how it works.
 */
class FrostBackdrop(
    /** Owned by the area, not by whatever draws the background right now: when that changes
     *  (a page blending into the next), the surfaces keep a picture to blur. */
    internal val layer: GraphicsLayer?
) {
    internal var coordinates: LayoutCoordinates? = null
    /** The one background that draws into [layer]: the newest; any other draws just itself. */
    internal var owner: Any? = null
    /** The window it is drawn in; a menu or sheet in a window of its own can't show it. */
    internal var view: android.view.View? = null
    /** Counts what the background drew, so frosted surfaces draw again with it. */
    internal var version by mutableIntStateOf(0)
}

/** The background the surfaces below show through; null = none, no frosted glass. */
val LocalFrostBackdrop = staticCompositionLocalOf<FrostBackdrop?> { null }

/** A background for frosted glass, with its own layer for as long as it is shown. */
@Composable
fun rememberFrostBackdrop(): FrostBackdrop {
    val graphics = androidx.compose.ui.platform.LocalGraphicsContext.current
    val backdrop = remember(graphics) { FrostBackdrop(if (frostAvailable) graphics.createGraphicsLayer() else null) }
    androidx.compose.runtime.DisposableEffect(backdrop) {
        onDispose { backdrop.layer?.let(graphics::releaseGraphicsLayer) }
    }
    return backdrop
}

/** [content] on a background of its own: its surfaces frost the background drawn in it. */
@Composable
fun FrostArea(content: @Composable () -> Unit) {
    androidx.compose.runtime.CompositionLocalProvider(LocalFrostBackdrop provides rememberFrostBackdrop(), content = content)
}

/** Frosted glass needs Android 12 for its blur. */
val frostAvailable: Boolean get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

/** Makes this the background [backdrop]'s surfaces frost; nothing without one. */
@Composable
fun Modifier.frostSource(backdrop: FrostBackdrop?): Modifier {
    val layer = backdrop?.layer ?: return this
    backdrop.view = androidx.compose.ui.platform.LocalView.current.rootView
    val me = remember { Any() }
    androidx.compose.runtime.DisposableEffect(backdrop) {
        backdrop.owner = me
        onDispose { if (backdrop.owner === me) backdrop.owner = null }
    }
    return this
        .onGloballyPositioned { if (backdrop.owner === me) backdrop.coordinates = it }
        .drawWithContent {
            if (backdrop.owner !== me) {
                drawContent()
                return@drawWithContent
            }
            layer.record { this@drawWithContent.drawContent() }
            drawLayer(layer)
            // Not read here: only the frosted surfaces follow it.
            androidx.compose.runtime.snapshots.Snapshot.withoutReadObservation { backdrop.version++ }
        }
}

/** Where a frosted surface lies; the latest it knows, kept while the background is replaced. */
private class FrostSpot {
    var mine: LayoutCoordinates? = null
    var last: Offset? = null
    /** Changes when the surface moves, so it draws its piece again. */
    var moved by mutableIntStateOf(0)
}

/** Frosted glass inside [shape]: the background behind, blurred by [strength] (0 to 1). Drawn
 *  below the part's own fill, which then tints it. */
@Composable
fun Modifier.frostBehind(shape: Shape, strength: Float): Modifier {
    if (strength <= 0f || !frostAvailable) return this
    val backdrop = LocalFrostBackdrop.current ?: return this
    val source = backdrop.layer ?: return this
    if (backdrop.view != null && backdrop.view !== androidx.compose.ui.platform.LocalView.current.rootView) return this
    val frost = rememberGraphicsLayer()
    val spot = remember { FrostSpot() }
    return this
        .onGloballyPositioned { spot.mine = it; spot.moved++ }
        .drawBehind {
            backdrop.version
            spot.moved
            // Worked out where it is drawn, from both as they are now.
            val ground = backdrop.coordinates
            val mine = spot.mine
            if (ground != null && mine != null && ground.isAttached && mine.isAttached) spot.last = ground.localPositionOf(mine, Offset.Zero)
            val offset = spot.last ?: return@drawBehind
            val radius = (6.dp + 26.dp * strength.coerceIn(0f, 1f)).toPx()
            // A margin as wide as the blur, so its edges blur with what lies around them.
            val margin = ceil(radius).toInt()
            frost.renderEffect = BlurEffect(radius, radius, TileMode.Clamp)
            frost.topLeft = IntOffset(-margin, -margin)
            frost.record(IntSize(size.width.roundToInt() + 2 * margin, size.height.roundToInt() + 2 * margin)) {
                translate(margin - offset.x, margin - offset.y) { drawLayer(source) }
            }
            val outline = shape.createOutline(size, layoutDirection, this)
            clipPath(Path().apply { addOutline(outline) }) { drawLayer(frost) }
        }
}
