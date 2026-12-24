package com.bisc.flauncher.data.model

import androidx.core.graphics.toColorInt
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "folders")
data class Folder(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val iconMode: FolderIconMode = FolderIconMode.AUTO_STACK,
    val iconColor: String? = null,
    val iconPackPackage: String? = null,
    val iconPackDrawable: String? = null,
    // When false, this folder's card content (fill/opacity/text color) uses the shared global folder
    // appearance (see SettingsRepository.folderCardAppearance) and the content fields below are
    // unused. Independent of [borderOverrideEnabled] - content and border can each be reset to the
    // global default on their own.
    val appearanceOverrideEnabled: Boolean = false,
    val elementFillMode: ElementFillMode = ElementFillMode.COLOR,
    val fillColor: Int = android.graphics.Color.WHITE,
    val fillSecondaryColor: Int = android.graphics.Color.BLACK,
    val fillMode: FillMode = FillMode.SOLID,
    val fillDirection: GradientDirection = GradientDirection.TOP_TO_BOTTOM,
    val elementOpacity: Float = 1f,
    val elementContentColor: Int? = null,
    val elementEffect: ElementEffect = ElementEffect.DESIGN,
    val elementDepth: Float = DEFAULT_EFFECT_DEPTH,
    val elementGlowColor: Int? = null,
    val elementGlowMotion: String? = null,
    /** See [DepthStyle]; null = relief. */
    val elementDepthStyle: String? = null,
    /** Frosted glass: how strongly the background behind it is blurred; null = as the design says, 0 = off. */
    val elementFrost: Float? = null,
    // Independent override flag for just the border columns below - same override-vs-global idea as
    // [appearanceOverrideEnabled], but covers only borderEnabled/elementBorderColor/elementBorderWidth
    // so Appearance and Border can each be reset to the shared global default on their own.
    val borderOverrideEnabled: Boolean = false,
    val borderEnabled: Boolean = false,
    val elementBorderColor: Int? = null,
    val elementBorderWidth: Float = 1f,
    // This folder's own grid shape - one column count per sub-row, comma-separated (e.g. "4,3"),
    // same idea as [PageRow.dockRowColumns]/[PageRow.panelRowColumns]. See [Folder.rows]/[Folder.withRows].
    val rowColumns: String = "4",
    // Same override-vs-global pattern as [appearanceOverrideEnabled] - when false, this folder uses
    // the shared global default (SettingsRepository.folderShowLabels) instead of [showLabels].
    val showLabelsOverrideEnabled: Boolean = false,
    val showLabels: Boolean = false,
    // Set: the folder follows this category and shows what it holds instead of its own apps.
    val categoryId: Long? = null,
    // How it looks as a tile, see [TileFace]; null = still the older iconMode fields, see [face].
    val tileFace: String? = null,
    // How round it is once opened, 0..100; null = like all folders.
    val cornerPercent: Int? = null,
    // Holds what an Element-Box in another folder (or in the Panel) shows: its look, rows and captions
    // are the box's. Never listed or picked as a folder of its own.
    val boxOnly: Boolean = false
)

/** How the folder looks as a tile; folders from before [TileFace] are read from their icon mode. */
fun Folder.face(): TileFace = ownFace().over(TileLooks.folder.current)

/** Its face as set on it, without the basic settings' look. */
fun Folder.ownFace(): TileFace = TileFace.fromJson(tileFace) ?: when (iconMode) {
    FolderIconMode.AUTO_STACK -> TileFace()
    FolderIconMode.CUSTOM_COLOR -> TileFace(
        kind = TileKind.SYMBOL,
        symbol = "folder",
        surface = TileSurface.COLOR,
        surfaceColor = iconColor?.let { runCatching { it.toColorInt() }.getOrNull() }
    )
    FolderIconMode.ICON_PACK -> {
        val pack = iconPackPackage
        val drawable = iconPackDrawable
        if (pack != null && drawable != null) TileFace(kind = TileKind.SYMBOL, symbol = TileFace.packSymbol(pack, drawable), surface = TileSurface.NONE)
        else TileFace()
    }
}

/** Most elements one folder sub-row holds - as many as fit across the folder view. */
const val MAX_FOLDER_ROW_COLUMNS = 5

/** Parses [Folder.rowColumns] into one column count per sub-row; always at least one row. */
fun Folder.rows(): List<Int> =
    rowColumns.split(",").mapNotNull { it.trim().toIntOrNull()?.coerceIn(1, MAX_FOLDER_ROW_COLUMNS) }.ifEmpty { listOf(4) }

fun Folder.withRows(rows: List<Int>): Folder =
    copy(rowColumns = rows.ifEmpty { listOf(4) }.joinToString(",") { it.coerceIn(1, MAX_FOLDER_ROW_COLUMNS).toString() })

/** Content half (fill/opacity/text color/effect) of this folder's appearance override, independent of
 *  [borderAppearance]. Assembled regardless of whether [Folder.appearanceOverrideEnabled] is
 *  actually on - callers check that themselves. The returned border fields are unused placeholders. */
fun Folder.contentAppearance(): ElementAppearance = ElementAppearance(
    fillMode = elementFillMode,
    fill = ColorFill(mode = fillMode, color = fillColor, secondaryColor = fillSecondaryColor, direction = fillDirection),
    opacity = elementOpacity,
    contentColor = elementContentColor,
    effect = elementEffect,
    depth = elementDepth,
    depthStyle = depthStyleOf(elementDepthStyle),
    glowColor = elementGlowColor,
    glowMotion = elementGlowMotion?.let { v -> com.bisc.flauncher.data.design.EffectMotion.entries.firstOrNull { it.name == v } },
    frost = elementFrost
)

/** Writes an [ElementAppearance]'s content fields back into this folder's override columns; its
 *  border fields are ignored - see [withBorderAppearance] for those. */
fun Folder.withContentAppearance(appearance: ElementAppearance): Folder = copy(
    elementFillMode = appearance.fillMode,
    fillColor = appearance.fill.color,
    fillSecondaryColor = appearance.fill.secondaryColor,
    fillMode = appearance.fill.mode,
    fillDirection = appearance.fill.direction,
    elementOpacity = appearance.opacity,
    elementContentColor = appearance.contentColor,
    elementEffect = appearance.effect,
    elementDepth = appearance.depth,
    elementDepthStyle = appearance.depthStyle.takeIf { it != DepthStyle.RELIEF }?.name,
    elementGlowColor = appearance.glowColor,
    elementGlowMotion = appearance.glowMotion?.name,
    elementFrost = appearance.frost
)

/** Border half (on/off, width, color) of this folder's appearance override, independent of
 *  [contentAppearance]. Assembled regardless of whether [Folder.borderOverrideEnabled] is actually
 *  on. The returned fill/opacity/contentColor fields are unused placeholders. */
fun Folder.borderAppearance(): ElementAppearance = ElementAppearance(
    borderEnabled = borderEnabled,
    borderColor = elementBorderColor,
    borderWidth = elementBorderWidth
)

/** Writes an [ElementAppearance]'s border fields back into this folder's override columns; its
 *  content fields are ignored - see [withContentAppearance] for those. */
fun Folder.withBorderAppearance(appearance: ElementAppearance): Folder = copy(
    borderEnabled = appearance.borderEnabled,
    elementBorderColor = appearance.borderColor,
    elementBorderWidth = appearance.borderWidth
)

/** The look of the Element-Box a [Folder.boxOnly] folder holds: always its own. */
fun Folder.boxLook(): ElementAppearance =
    contentAppearance().copy(borderEnabled = borderEnabled, borderColor = elementBorderColor, borderWidth = elementBorderWidth)

fun Folder.withBoxLook(look: ElementAppearance): Folder =
    withContentAppearance(look).withBorderAppearance(look).copy(appearanceOverrideEnabled = true, borderOverrideEnabled = true)

/** This folder's live-rendering appearance: content and border resolved independently against the
 *  shared global default, since [Folder.appearanceOverrideEnabled] and [Folder.borderOverrideEnabled]
 *  can each be on independently. */
fun Folder.effectiveAppearance(globalAppearance: ElementAppearance): ElementAppearance {
    val content = if (appearanceOverrideEnabled) contentAppearance() else globalAppearance
    val border = if (borderOverrideEnabled) borderAppearance() else globalAppearance
    return content.copy(borderEnabled = border.borderEnabled, borderColor = border.borderColor, borderWidth = border.borderWidth)
}
