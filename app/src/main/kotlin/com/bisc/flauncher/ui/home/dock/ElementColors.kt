package com.bisc.flauncher.ui.home.dock

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

import androidx.compose.foundation.background
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.bisc.flauncher.data.model.ElementAppearance
import com.bisc.flauncher.data.model.ElementFillMode
import com.bisc.flauncher.data.model.asBrush
import com.bisc.flauncher.data.model.shadedImageLuminance

data class ElementColors(
    val background: Brush,
    val backgroundAlpha: Float = 1f,
    val solidBackground: Color,
    val borderColor: Color,
    val borderWidth: Dp = 1.dp,
    val dividerColor: Color,
    val contentColor: Color,
    /** Whether a border is drawn: the element's own choice, or always in the accessibility mode. */
    val showBorder: Boolean = false,
    /** What the part shows over its fill, see [com.bisc.flauncher.ui.theme.designGlow]. */
    val effect: com.bisc.flauncher.data.model.ElementEffect = com.bisc.flauncher.data.model.ElementEffect.DESIGN,
    val depth: Float = com.bisc.flauncher.data.model.DEFAULT_EFFECT_DEPTH,
    val glowColor: Int? = null,
    val glowMotion: com.bisc.flauncher.data.design.EffectMotion? = null,
    /** The picture the part is filled with, drawn by [elementFill]; null = [background]. */
    val image: String? = null,
    val imageShade: Float = 0f
)

/** How bright the part's fill is: its picture with the shade taken in, else its colors. */
private fun ElementAppearance.fillLuminance(): Float = if (picture() != null) shadedImageLuminance() else when (fill.mode) {
    com.bisc.flauncher.data.model.FillMode.SOLID -> Color(fill.color).luminance()
    com.bisc.flauncher.data.model.FillMode.GRADIENT -> (Color(fill.color).luminance() + Color(fill.secondaryColor).luminance()) / 2f
}

/** The border and text color of "Everything" in Colors & corners, which every part without its
 *  own follows; null = adapt to the background. Set once from the settings at the top of the app. */
object BaseColors {
    var border by androidx.compose.runtime.mutableStateOf<Int?>(null)
    var content by androidx.compose.runtime.mutableStateOf<Int?>(null)
    /** The base look: what every part without a look of its own shows; null = none set, each its built-in one. */
    var look by androidx.compose.runtime.mutableStateOf<ElementAppearance?>(null)
}

/** A part's look: its own, else the base look, else its built-in [fallback]. */
fun followBase(own: ElementAppearance?, fallback: ElementAppearance): ElementAppearance = own ?: BaseColors.look ?: fallback

/** The border color a part shows: its own, else the one of "Everything"; null = adapting. */
fun ElementAppearance.shownBorderColor(): Int? = borderColor ?: BaseColors.border

/** The text color a part shows: its own, else the one of "Everything"; null = adapting. */
fun ElementAppearance.shownContentColor(): Int? = contentColor ?: BaseColors.content

/** Whether a part reads as dark: its fill mixed with the [surfaceDark] surface behind it by its opacity. */
fun ElementAppearance.readsDark(surfaceDark: Boolean): Boolean {
    val surface = if (surfaceDark) 0.05f else 0.9f
    if (fillMode == ElementFillMode.NONE) return surface <= 0.5f
    val a = opacity.coerceIn(0f, 1f)
    return fillLuminance() * a + surface * (1f - a) <= 0.5f
}

/** The colors of an element on the surface behind it, as provided by [com.bisc.flauncher.ui.home.LocalSurfaceIsDark]. */
@Composable
fun resolveElementColors(appearance: ElementAppearance): ElementColors {
    val surfaceDark = com.bisc.flauncher.ui.home.LocalSurfaceIsDark.current
        ?: (MaterialTheme.colorScheme.background.luminance() < 0.5f)
    return resolveElementColors(appearance, surfaceDark)
}

/** Resolves fill, border and content colors of an element; automatic colors follow the surface behind it. */
fun resolveElementColors(appearance: ElementAppearance, surfaceDark: Boolean): ElementColors {
    // Accessibility mode: no see-through elements, a strong border on every one.
    val a11y = com.bisc.flauncher.ui.AccessibilityMode.on
    val look = if (!a11y) appearance else appearance.copy(
        fillMode = ElementFillMode.COLOR,
        fill = if (appearance.fillMode == ElementFillMode.NONE) com.bisc.flauncher.data.model.ColorFill(color = if (surfaceDark) 0xFF1C1C1E.toInt() else android.graphics.Color.WHITE) else appearance.fill,
        opacity = 1f,
        borderEnabled = true,
        borderWidth = maxOf(appearance.borderWidth, 2f)
    )
    val filled = look.fillMode != ElementFillMode.NONE
    val picture = look.picture()
    val solidBackground = when {
        !filled -> Color.Transparent
        picture != null -> look.shadedImageLuminance().let { Color(it, it, it) }
        else -> Color(look.fill.color)
    }
    val alpha = if (filled) look.opacity.coerceIn(0f, 1f) else 0f
    val isLight = !look.readsDark(surfaceDark)
    val autoBorder = if (isLight) Color.Black.copy(alpha = 0.3f) else Color.White.copy(alpha = if (look.fillMode == ElementFillMode.NONE) 0.3f else 0.2f)
    val autoContent = if (isLight) Color.Black.copy(alpha = 0.8f) else Color.White
    val fillLight = if (filled) solidBackground.luminance() > 0.5f else !surfaceDark
    return ElementColors(
        background = if (filled) look.fill.asBrush() else SolidColor(Color.Transparent),
        backgroundAlpha = if (filled) alpha else 1f,
        solidBackground = solidBackground,
        borderColor = if (a11y) autoContent.copy(alpha = 0.9f) else look.shownBorderColor()?.let { Color(it) } ?: autoBorder,
        borderWidth = look.borderWidth.dp,
        dividerColor = if (fillLight) Color.Black else Color.White,
        contentColor = if (a11y) (if (isLight) Color.Black else Color.White) else look.shownContentColor()?.let { Color(it) } ?: autoContent,
        showBorder = look.borderEnabled,
        effect = look.effect,
        depth = look.depth,
        glowColor = look.glowColor,
        glowMotion = look.glowMotion,
        image = picture,
        imageShade = look.imageShade
    )
}

/** The picture a part shows, when it is filled with one. */
fun ElementAppearance.picture(): String? = image.takeIf { fillMode == ElementFillMode.IMAGE }

