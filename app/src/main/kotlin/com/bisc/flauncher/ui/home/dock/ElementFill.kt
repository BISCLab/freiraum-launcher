package com.bisc.flauncher.ui.home.dock

import androidx.compose.foundation.background
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * The fill of a part, the one way every box draws it: its color or gradient, or its picture cut to
 * fill the box, darkened or lightened by its shade. Repeated boxes of one part each show the whole
 * picture. [minAlpha]: at least this solid, e.g. a menu that must stay readable.
 */
@Composable
fun Modifier.elementFill(colors: ElementColors, shape: Shape = RectangleShape, minAlpha: Float = 0f): Modifier =
    elementFill(colors.background, colors.backgroundAlpha.coerceAtLeast(minAlpha), colors.image, colors.imageShade, shape)

@Composable
fun Modifier.elementFill(background: Brush, alpha: Float, image: String?, shade: Float, shape: Shape = RectangleShape): Modifier {
    if (image == null) return this.background(background, shape, alpha)
    val bitmap = rememberBackgroundBitmap(image)
    return this.drawWithCache {
        val outline = shape.createOutline(size, layoutDirection, this)
        val clip = if (outline is Outline.Rectangle) null else Path().apply { addOutline(outline) }
        onDrawBehind {
            fun paint() {
                if (bitmap == null) {
                    // The fill's color until the picture is there, or when it is gone.
                    drawOutline(outline, background, alpha = alpha)
                    return
                }
                val scale = max(size.width / bitmap.width, size.height / bitmap.height)
                val w = (size.width / scale).roundToInt().coerceIn(1, bitmap.width)
                val h = (size.height / scale).roundToInt().coerceIn(1, bitmap.height)
                drawImage(
                    bitmap,
                    srcOffset = IntOffset((bitmap.width - w) / 2, (bitmap.height - h) / 2),
                    srcSize = IntSize(w, h),
                    dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()),
                    alpha = alpha
                )
                val s = shade.coerceIn(-1f, 1f)
                if (s != 0f) drawOutline(outline, if (s < 0f) Color.Black else Color.White, alpha = abs(s) * alpha)
            }
            if (clip == null) paint() else clipPath(clip) { paint() }
        }
    }
}
