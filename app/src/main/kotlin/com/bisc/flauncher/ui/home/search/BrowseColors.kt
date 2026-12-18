package com.bisc.flauncher.ui.home.search

import com.bisc.flauncher.data.model.shadedImageLuminance
import com.bisc.flauncher.ui.home.dock.picture
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import com.bisc.flauncher.data.model.BackgroundConfig
import com.bisc.flauncher.data.model.BackgroundSource
import com.bisc.flauncher.data.model.ColorFill
import com.bisc.flauncher.data.model.ElementAppearance
import com.bisc.flauncher.data.model.ElementFillMode
import com.bisc.flauncher.data.model.FillMode
import com.bisc.flauncher.ui.home.dock.rememberBackgroundLuminance
import com.bisc.flauncher.ui.home.dock.resolveElementColors

/** Custom appearance of the A-Z rail; null selects the automatic colors. */
val LocalRailAppearance = compositionLocalOf<ElementAppearance?> { null }

/** The A–Z rail's box, outline and letter colours. */
data class RailColors(
    val box: Brush,
    val boxAlpha: Float,
    val border: Color,
    val borderWidth: Dp,
    val showBorder: Boolean,
    val text: Color,
    val effect: com.bisc.flauncher.data.model.ElementEffect = com.bisc.flauncher.data.model.ElementEffect.DESIGN,
    val depth: Float = com.bisc.flauncher.data.model.DEFAULT_EFFECT_DEPTH,
    val glowColor: Int? = null,
    val glowMotion: com.bisc.flauncher.data.design.EffectMotion? = null,
    val image: String? = null,
    val imageShade: Float = 0f
)

val LocalRailColors = compositionLocalOf { automaticRailColors(false) }

/** Text colour on a light / dark surface. */
val TextOnLight = Color.Black.copy(alpha = 0.87f)
val TextOnDark = Color.White

private val RailBoxOnDark = Color(0xFF2B2B30)

fun automaticRailColors(surfaceIsDark: Boolean): RailColors =
    if (surfaceIsDark) RailColors(SolidColor(RailBoxOnDark), 1f, Color.White.copy(alpha = 0.3f), 1.dp, true, TextOnDark)
    else RailColors(SolidColor(Color.White), 1f, Color.Black, 1.dp, true, TextOnLight)

/** Concrete appearance values equivalent to the automatic rail colors. */
fun automaticRailAppearance(surfaceIsDark: Boolean): ElementAppearance =
    if (surfaceIsDark) {
        ElementAppearance(fill = ColorFill(color = RailBoxOnDark.toArgb()), borderEnabled = true, borderColor = Color.White.copy(alpha = 0.3f).toArgb())
    } else {
        ElementAppearance(fill = ColorFill(color = Color.White.toArgb()), borderEnabled = true, borderColor = Color.Black.toArgb())
    }

/** Rail colors resolved from a custom appearance. */
fun customRailColors(appearance: ElementAppearance, surfaceIsDark: Boolean): RailColors {
    val c = resolveElementColors(appearance, surfaceIsDark)
    return RailColors(c.background, c.backgroundAlpha, c.borderColor, c.borderWidth, c.showBorder, c.contentColor, c.effect, c.depth, c.glowColor, c.glowMotion, c.image, c.imageShade)
}

/** How bright a part's own fill is: its picture with the shade, else its colors. */
fun ElementAppearance.ownFillLuminance(): Float =
    if (picture() != null) shadedImageLuminance() else fill.averageLuminance()

internal fun ColorFill.averageLuminance(): Float = when (mode) {
    FillMode.SOLID -> Color(color).luminance()
    FillMode.GRADIENT -> (Color(color).luminance() + Color(secondaryColor).luminance()) / 2f
}

/** Whether the surface behind the browse list reads as dark. */
@Composable
fun rememberSurfaceIsDark(fill: ElementAppearance, page: BackgroundConfig): Boolean {
    val context = LocalContext.current
    val systemDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    // Decoded once (off the main thread) and cached, see BackgroundImageStore.
    val imageLum = rememberBackgroundLuminance(if (page.source == BackgroundSource.IMAGE) page.imagePath else null)
    if (fill.fillMode != ElementFillMode.NONE && fill.opacity >= 0.5f) {
        return fill.ownFillLuminance() < 0.5f
    }
    val pageLum = when (page.source) {
        BackgroundSource.COLOR -> page.fill.averageLuminance()
        BackgroundSource.IMAGE -> (imageLum?.let { page.panoramaLuminance() ?: it }) ?: return systemDark
    }
    // Estimate the luminance after the shade overlay: negative shade blends toward black, positive toward white.
    val shadedLum = if (page.shade >= 0f) pageLum + (1f - pageLum) * page.shade else pageLum * (1f + page.shade)
    return shadedLum < 0.5f
}

/** For a panorama, the luminance of just the part this page shows; null otherwise or not loaded. */
@Composable
private fun BackgroundConfig.panoramaLuminance(): Float? {
    val path = imagePath?.takeIf { isPanorama } ?: return null
    val bitmap = com.bisc.flauncher.util.BackgroundImageStore.peek(path) ?: return null
    val screen = androidx.compose.ui.platform.LocalConfiguration.current
    val viewW = screen.screenWidthDp.toFloat()
    val viewH = screen.screenHeightDp.toFloat()
    val frame = com.bisc.flauncher.data.model.panoramaFrame(bitmap.width.toFloat(), bitmap.height.toFloat(), viewW, viewH, panoramaCenter, panoramaSlot)
    return com.bisc.flauncher.util.BackgroundImageStore.peekLuminance(path, frame.left / frame.scaledWidth, (frame.left + viewW) / frame.scaledWidth)
}
