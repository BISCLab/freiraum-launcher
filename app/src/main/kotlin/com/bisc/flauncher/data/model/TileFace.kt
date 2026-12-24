package com.bisc.flauncher.data.model

import org.json.JSONObject

/** What a tile (a folder or a category lying in the Dock, the Panel, a box or a folder) shows. */
enum class TileKind { CONTENT, SYMBOL, LETTER }

/** The fill behind it: the automatic color, a chosen one, or none. OUTLINE is from before the
 *  border had its own switch: no fill, a border. */
enum class TileSurface { AUTO, COLOR, OUTLINE, NONE }

/** The tile's corners when it has its own: fully round, soft or nearly square. */
enum class TileCorners { ROUND, SOFT, SQUARE }

/**
 * How a folder or a category looks as a tile, the same for both: what it shows, the symbol (a
 * pictogram key, or "pack:<package>|<drawable>" for a picture from an icon pack), the surface
 * behind it and the symbol's color (null = black or white, whichever reads on the surface).
 */
data class TileFace(
    val kind: TileKind = TileKind.CONTENT,
    val symbol: String? = null,
    val surface: TileSurface = TileSurface.AUTO,
    val surfaceColor: Int? = null,
    val symbolColor: Int? = null,
    /** A border around it; null = as older tiles had it (only with OUTLINE). */
    val border: Boolean? = null,
    /** The border's color; null = the color of the text around it. */
    val borderColor: Int? = null,
    /** The border's width in dp; null = 1.5. */
    val borderWidth: Float? = null,
    /** Its own corners from before they were set in percent, see [ownCornerPercent]. */
    val corners: TileCorners? = null,
    /** Its own corners on the same scale as every other part (100 = fully round); null = like
     *  the app icons around it. */
    val cornerPercent: Int? = null,
    /** How solid the fill is, 0..1; null = fully. */
    val surfaceAlpha: Float? = null,
    /** With [surfaceColor], a gradient's second color and its direction; null = one color. */
    val surfaceColor2: Int? = null,
    val gradientDirection: GradientDirection? = null,
    /** True: its look (fill, colors, border, corners) is its own; false: the basic settings' look
     *  of its kind ([TileLooks]); null, from before: its own once anything of the look is set. */
    val ownLook: Boolean? = null
) {
    /** Nothing of the look set: fill automatic, no own colors, border or corners. */
    val lookIsDefault: Boolean
        get() = surface == TileSurface.AUTO && surfaceColor == null && symbolColor == null && border != true &&
            borderColor == null && borderWidth == null && corners == null && cornerPercent == null &&
            surfaceAlpha == null && surfaceColor2 == null && gradientDirection == null

    /** Whether it takes the look of its kind's basic settings. */
    val followsBase: Boolean get() = ownLook == false || (ownLook == null && lookIsDefault)

    /** What it shows, with the look of [base]. */
    fun withLookOf(base: TileFace): TileFace = copy(
        surface = base.surface, surfaceColor = base.surfaceColor, symbolColor = base.symbolColor,
        border = base.border, borderColor = base.borderColor, borderWidth = base.borderWidth,
        corners = base.corners, cornerPercent = base.cornerPercent, surfaceAlpha = base.surfaceAlpha,
        surfaceColor2 = base.surfaceColor2, gradientDirection = base.gradientDirection
    )

    /** As drawn: with [base]'s look while it follows the basic settings. */
    fun over(base: TileFace?): TileFace = if (base != null && followsBase) withLookOf(base) else this

    /** The own fill as a [ColorFill], [auto] when none is chosen yet. */
    fun colorFill(auto: Int): ColorFill = ColorFill(
        mode = if (surfaceColor2 != null) FillMode.GRADIENT else FillMode.SOLID,
        color = surfaceColor ?: auto,
        secondaryColor = surfaceColor2 ?: android.graphics.Color.BLACK,
        direction = gradientDirection ?: GradientDirection.TOP_TO_BOTTOM
    )

    /** This face with [fill] as its own fill. */
    fun withFill(fill: ColorFill): TileFace = copy(
        surface = TileSurface.COLOR,
        surfaceColor = fill.color,
        surfaceColor2 = fill.secondaryColor.takeIf { fill.mode == FillMode.GRADIENT },
        gradientDirection = fill.direction.takeIf { fill.mode == FillMode.GRADIENT }
    )

    /** Its own corners in percent, older ones read from [corners]; null = like the app icons. */
    val ownCornerPercent: Int?
        get() = cornerPercent ?: when (corners) {
            TileCorners.ROUND -> 100
            TileCorners.SOFT -> 56
            TileCorners.SQUARE -> 16
            null -> null
        }

    val hasFill: Boolean get() = surface == TileSurface.AUTO || surface == TileSurface.COLOR
    val hasBorder: Boolean get() = border ?: (surface == TileSurface.OUTLINE)

    /** The icon pack and drawable of a picture from an icon pack, else null. */
    val packIcon: Pair<String, String>?
        get() = symbol?.takeIf { it.startsWith(PACK_PREFIX) }?.removePrefix(PACK_PREFIX)
            ?.split('|', limit = 2)?.takeIf { it.size == 2 }?.let { it[0] to it[1] }

    fun toJson(): String = JSONObject().apply {
        put("kind", kind.name)
        symbol?.let { put("symbol", it) }
        put("surface", surface.name)
        surfaceColor?.let { put("surfaceColor", it) }
        symbolColor?.let { put("symbolColor", it) }
        border?.let { put("border", it) }
        borderColor?.let { put("borderColor", it) }
        borderWidth?.let { put("borderWidth", it.toDouble()) }
        corners?.let { put("corners", it.name) }
        cornerPercent?.let { put("cornerPercent", it) }
        surfaceAlpha?.let { put("surfaceAlpha", it.toDouble()) }
        surfaceColor2?.let { put("surfaceColor2", it) }
        gradientDirection?.let { put("gradientDirection", it.name) }
        ownLook?.let { put("ownLook", it) }
    }.toString()

    companion object {
        const val PACK_PREFIX = "pack:"

        fun packSymbol(pack: String, drawable: String): String = "$PACK_PREFIX$pack|$drawable"

        fun fromJson(text: String?): TileFace? = text?.let {
            runCatching {
                val json = JSONObject(it)
                TileFace(
                    kind = runCatching { TileKind.valueOf(json.optString("kind")) }.getOrDefault(TileKind.CONTENT),
                    symbol = json.optString("symbol").ifBlank { null },
                    surface = runCatching { TileSurface.valueOf(json.optString("surface")) }.getOrDefault(TileSurface.AUTO),
                    surfaceColor = if (json.has("surfaceColor")) json.getInt("surfaceColor") else null,
                    symbolColor = if (json.has("symbolColor")) json.getInt("symbolColor") else null,
                    border = if (json.has("border")) json.getBoolean("border") else null,
                    borderColor = if (json.has("borderColor")) json.getInt("borderColor") else null,
                    borderWidth = if (json.has("borderWidth")) json.getDouble("borderWidth").toFloat() else null,
                    corners = json.optString("corners").ifBlank { null }?.let { c -> runCatching { TileCorners.valueOf(c) }.getOrNull() },
                    cornerPercent = if (json.has("cornerPercent")) json.getInt("cornerPercent") else null,
                    surfaceAlpha = if (json.has("surfaceAlpha")) json.getDouble("surfaceAlpha").toFloat() else null,
                    surfaceColor2 = if (json.has("surfaceColor2")) json.getInt("surfaceColor2") else null,
                    gradientDirection = json.optString("gradientDirection").ifBlank { null }?.let { d -> runCatching { GradientDirection.valueOf(d) }.getOrNull() },
                    ownLook = if (json.has("ownLook")) json.getBoolean("ownLook") else null
                )
            }.getOrNull()
        }
    }
}
