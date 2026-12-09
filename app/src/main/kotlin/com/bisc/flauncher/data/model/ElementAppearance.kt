package com.bisc.flauncher.data.model

/** Fill type of a layer 2/3 surface: no fill, or a color or gradient. */
enum class ElementFillMode { NONE, COLOR }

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
    val glowMotion: com.bisc.flauncher.data.design.EffectMotion? = null
)
