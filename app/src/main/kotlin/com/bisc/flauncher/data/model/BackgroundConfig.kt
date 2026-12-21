package com.bisc.flauncher.data.model

/** What gets drawn as the base fill of a real page's own backdrop. */
enum class BackgroundSource {
    IMAGE,
    COLOR
}

/** One real page's backdrop configuration. [shade] tints the fill/image toward black (negative) or
 *  white (positive); 0 is neutral. Replaces a separate "opacity" field, which faded the fill toward
 *  nothing with no real backdrop to reveal underneath it. */
data class BackgroundConfig(
    val source: BackgroundSource = BackgroundSource.COLOR,
    val fill: ColorFill = ColorFill(),
    val imagePath: String? = null,
    val shade: Float = 0f,
    /** The shade kept for the other source, so an image and a color each keep their own. */
    val otherShade: Float = 0f,
    /** A wide image runs across the swipeable pages, each showing its own part of it. */
    val panorama: Boolean = false,
    /** Where the home page's part sits in the image, 0 = left edge, 1 = right edge. */
    val panoramaCenter: Float = 0.5f,
    /** Not stored: the page this is drawn for; null = the home page. */
    val panoramaSlot: PanoramaSlot? = null
) {
    val isPanorama: Boolean get() = panorama && source == BackgroundSource.IMAGE && imagePath != null

    /** Switches between image and color; each brings back its own shade. */
    fun withSource(to: BackgroundSource): BackgroundConfig =
        if (to == source) this else copy(source = to, shade = otherShade, otherShade = shade)
}

/** The background as shown while a design gives every page its [designColor]: that plain color
 *  instead; the page's own background stays stored. Null = itself. */
fun BackgroundConfig.underDesign(designColor: Int?): BackgroundConfig =
    if (designColor == null) this else BackgroundConfig(source = BackgroundSource.COLOR, fill = ColorFill(color = designColor))

/** A page's place on the page map for the panorama: its column [page] of [count], Home's column
 *  [home], and its [row] with the rows above and below Home. Fractional while swiping between two. */
data class PanoramaSlot(val page: Float, val home: Int, val count: Int, val row: Float = 0f, val rowsAbove: Int = 0, val rowsBelow: Int = 0)

/** How a panorama image lies on a view: its scale and how far its left edge is pushed out. */
class PanoramaFrame(val scale: Float, val left: Float, val top: Float, val scaledWidth: Float)

/** How far the panorama moves per page, as a share of the screen width. Less than a whole page,
 *  so the picture glides slower than the pages above it and reads as one scene behind them. */
const val PANORAMA_DEPTH = 0.5f

/** How far it moves per row up or down, as a share of the screen height; at most a whole extra
 *  screen height in all, so an ordinary picture is enough and stays sharp. */
const val PANORAMA_ROW_DEPTH = 1f / 3f

/**
 * The one rule for which part of a panorama a page shows. The image fills the height; the home
 * page's part sits at [BackgroundConfig.panoramaCenter], the others follow [PANORAMA_DEPTH] of a view
 * width apart, or closer when the image is too narrow, so no page ever reaches past the image's ends.
 */
fun panoramaFrame(imageW: Float, imageH: Float, viewW: Float, viewH: Float, center: Float, slot: PanoramaSlot?): PanoramaFrame {
    val rows = slot?.let { it.rowsAbove + it.rowsBelow } ?: 0
    val extra = minOf(1f, PANORAMA_ROW_DEPTH * rows)
    val scale = maxOf(viewW / imageW, viewH * (1f + extra) / imageH)
    val scaledW = imageW * scale
    val rowStep = if (rows > 0) extra * viewH / rows else 0f
    val top = (imageH * scale - viewH - rows * rowStep) / 2f + ((slot?.rowsAbove ?: 0) + (slot?.row ?: 0f)) * rowStep
    val range = (scaledW - viewW).coerceAtLeast(0f)
    val home = (center * scaledW - viewW / 2f).coerceIn(0f, range)
    if (slot == null) return PanoramaFrame(scale, home, top, scaledW)
    val before = slot.home
    val after = slot.count - 1 - slot.home
    var step = viewW * PANORAMA_DEPTH
    if (before > 0) step = minOf(step, home / before)
    if (after > 0) step = minOf(step, (range - home) / after)
    return PanoramaFrame(scale, (home + (slot.page - slot.home) * step).coerceIn(0f, range), top, scaledW)
}
