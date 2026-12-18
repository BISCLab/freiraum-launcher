package com.bisc.flauncher.data.model

/** Fill type of a layer 2/3 surface: no fill, a color or gradient, or a picture. */
enum class ElementFillMode { NONE, COLOR, IMAGE }

/** What a surface shows over its fill: what the design gives it, nothing, relief (3D), a glowing
 *  border, or both. */
enum class ElementEffect { DESIGN, NONE, DEPTH, GLOW, BOTH }

/** How deep a relief is when a part sets it itself, 0.1 (flat) to 1 (deep). */
const val DEFAULT_EFFECT_DEPTH = 0.6f

/** Everything needed to resolve and render one Layer-2/3 surface's own look. */
data class ElementAppearance(
    val fillMode: ElementFillMode = ElementFillMode.COLOR,
    val fill: ColorFill = ColorFill(),
    val opacity: Float = 1f,
    val borderEnabled: Boolean = false,
    val borderColor: Int? = null,
    val borderWidth: Float = 1f,
    val contentColor: Int? = null,
    val effect: ElementEffect = ElementEffect.DESIGN,
    val depth: Float = DEFAULT_EFFECT_DEPTH,
    /** The glowing border's own color; null = the design's colors, or the accent. */
    val glowColor: Int? = null,
    /** How the glowing border moves; null = as the design says, or once on appearing. */
    val glowMotion: com.bisc.flauncher.data.design.EffectMotion? = null,
    /** The picture of [ElementFillMode.IMAGE], stored in the app's own files; the fill's color
     *  shows while it loads or when it is missing. */
    val image: String? = null,
    /** The picture's average brightness, 0..1, for text and borders on it. */
    val imageLuminance: Float = 0.5f,
    /** Darkens (below 0) or lightens (above 0) the picture, -1..1. */
    val imageShade: Float = 0f
)

/** The brightness a picture fill shows, its shade taken in. */
fun ElementAppearance.shadedImageLuminance(): Float {
    val s = imageShade.coerceIn(-1f, 1f)
    return if (s < 0f) imageLuminance * (1f + s) else imageLuminance + (1f - imageLuminance) * s
}
