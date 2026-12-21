package com.bisc.flauncher.util

import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Shader
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.createBitmap
import com.bisc.flauncher.data.model.DepthStyle
import com.bisc.flauncher.ui.theme.SoftShadow

/** The 3D of one icon: [under] lies behind it and reaches [margin] of its size past each edge
 *  (shadows outside), [over] lies on it (sheen or shadows inside). Either may be missing. */
class IconEffectLayers(val under: ImageBitmap?, val over: ImageBitmap?, val margin: Float) {
    val sizeKb: Int get() = (((under?.width ?: 0) * (under?.height ?: 0) + (over?.width ?: 0) * (over?.height ?: 0)) * 4 / 1024).coerceAtLeast(1)
}

/**
 * Works out an icon's 3D from its outline (the opaque part of the picture), the same three styles
 * as the parts (see [com.bisc.flauncher.ui.theme.depthEffect]): relief, soft or pressed. Sizes are
 * the parts' ones scaled to an icon of 56 dp, so an icon and a box beside it look alike.
 */
object IconEffects {
    /** Shadows are soft, so the layer behind is worked out at half size; nobody sees the difference. */
    private const val UNDER_SCALE = 0.5f

    fun render(source: Bitmap, depth: Float, style: DepthStyle, dark: Boolean): IconEffectLayers {
        // A picture kept on the graphics card can't be read pixel by pixel.
        val icon = if (source.config == Bitmap.Config.HARDWARE) source.copy(Bitmap.Config.ARGB_8888, false) else source
        val size = icon.width.coerceAtLeast(1)
        val dp = size / 56f
        // An icon is smaller than a box: its shadows reach a little less far.
        val blur = SoftShadow.blurDp(depth) * 0.55f * dp
        val offset = SoftShadow.offsetDp(depth) * 0.6f * dp
        return when (style) {
            DepthStyle.RELIEF -> {
                val shadow = android.graphics.Color.argb((110 * depth).toInt(), 0, 0, 0)
                val reliefBlur = 9f * depth * dp
                IconEffectLayers(
                    under(icon, reliefBlur + offset * 2f, listOf(Triple(shadow, 0f, offset * 1.2f)), reliefBlur),
                    sheen(icon, depth),
                    (reliefBlur + offset * 2f) / size
                )
            }
            DepthStyle.SOFT -> {
                val margin = blur + offset * 1.5f
                IconEffectLayers(
                    under(icon, margin, listOf(Triple(SoftShadow.dark(depth, dark), offset, offset), Triple(SoftShadow.light(depth, dark), -offset, -offset)), blur),
                    null,
                    margin / size
                )
            }
            DepthStyle.PRESSED -> IconEffectLayers(null, pressed(icon, blur * 0.6f, offset * 0.8f, depth, dark), 0f)
        }
    }

    /** Shadows of the outline around the icon, never under it. */
    private fun under(icon: Bitmap, margin: Float, shadows: List<Triple<Int, Float, Float>>, blur: Float): ImageBitmap {
        val full = icon.width + margin * 2f
        val side = (full * UNDER_SCALE).toInt().coerceAtLeast(1)
        val out = createBitmap(side, side, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        canvas.scale(side / full, side / full)
        canvas.translate(margin, margin)
        val offsetXY = IntArray(2)
        val blurred = icon.extractAlpha(Paint().apply { maskFilter = BlurMaskFilter(blur.coerceAtLeast(0.5f), BlurMaskFilter.Blur.NORMAL) }, offsetXY)
        shadows.forEach { (color, dx, dy) ->
            canvas.drawBitmap(blurred, offsetXY[0] + dx, offsetXY[1] + dy, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply { this.color = color })
        }
        blurred.recycle()
        canvas.drawBitmap(icon, 0f, 0f, Paint(Paint.FILTER_BITMAP_FLAG).apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_OUT) })
        return out.asImageBitmap()
    }

    /** Light from above, a little shade at the bottom, only on the icon. */
    private fun sheen(icon: Bitmap, depth: Float): ImageBitmap {
        val out = createBitmap(icon.width, icon.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val h = icon.height.toFloat()
        val white = android.graphics.Color.argb((255 * 0.16f * depth).toInt(), 255, 255, 255)
        val black = android.graphics.Color.argb((255 * 0.12f * depth).toInt(), 0, 0, 0)
        canvas.drawRect(0f, 0f, icon.width.toFloat(), h, Paint().apply {
            shader = LinearGradient(0f, 0f, 0f, h, intArrayOf(white, 0, 0, black), floatArrayOf(0f, 0.55f, 0.6f, 1f), Shader.TileMode.CLAMP)
        })
        canvas.drawBitmap(icon, 0f, 0f, Paint().apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN) })
        return out.asImageBitmap()
    }

    /** Both shadows inside the outline: the icon seems pressed into the page. */
    private fun pressed(icon: Bitmap, blur: Float, offset: Float, depth: Float, dark: Boolean): ImageBitmap {
        val pad = (blur + offset * 2f).toInt() + 1
        // Everything but the icon: its shadow falls inwards over the edge.
        val frame = createBitmap(icon.width + pad * 2, icon.height + pad * 2, Bitmap.Config.ARGB_8888)
        Canvas(frame).apply {
            drawColor(android.graphics.Color.BLACK)
            drawBitmap(icon, pad.toFloat(), pad.toFloat(), Paint().apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_OUT) })
        }
        val offsetXY = IntArray(2)
        val blurred = frame.extractAlpha(Paint().apply { maskFilter = BlurMaskFilter(blur.coerceAtLeast(0.5f), BlurMaskFilter.Blur.NORMAL) }, offsetXY)
        frame.recycle()
        val out = createBitmap(icon.width, icon.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        listOf(SoftShadow.dark(depth, dark) to offset, SoftShadow.light(depth, dark) to -offset).forEach { (color, d) ->
            canvas.drawBitmap(blurred, offsetXY[0] - pad + d, offsetXY[1] - pad + d, Paint(Paint.FILTER_BITMAP_FLAG).apply { this.color = color })
        }
        blurred.recycle()
        canvas.drawBitmap(icon, 0f, 0f, Paint().apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN) })
        return out.asImageBitmap()
    }
}
