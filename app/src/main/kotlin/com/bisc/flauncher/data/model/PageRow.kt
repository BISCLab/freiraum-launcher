package com.bisc.flauncher.data.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/** One full-width row on a [LauncherPage], stacked top-to-bottom by [orderIndex]. */
@Entity(
    tableName = "page_rows",
    foreignKeys = [
        ForeignKey(
            entity = LauncherPage::class,
            parentColumns = ["id"],
            childColumns = ["pageId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("pageId")]
)
data class PageRow(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val pageId: Long,
    val orderIndex: Int,
    val type: PageRowType,
    val payload: String = "",
    val spanY: Int = 1,
    // Exact pixel height, used only for SYSTEM_WIDGET rows once resized with the fine (per-digit) size
    // editor; null means "not set yet", falling back to spanY * the shared row unit height as usual.
    val heightPx: Int? = null,
    val elementFillMode: ElementFillMode = ElementFillMode.COLOR,
    val fillColor: Int = android.graphics.Color.WHITE,
    val fillSecondaryColor: Int = android.graphics.Color.BLACK,
    val fillMode: FillMode = FillMode.SOLID,
    val fillDirection: GradientDirection = GradientDirection.TOP_TO_BOTTOM,
    val elementOpacity: Float = 1f,
    val borderEnabled: Boolean = false,
    // 0 = sharp 90° corners, 100 = fully rounded (a capsule/pill on the shape's shorter axis) - see
    // RoundedCornerShape(percent = ...), used directly everywhere this is rendered.
    val cornerRadiusPercent: Int = com.bisc.flauncher.ui.theme.DEFAULT_CORNER_RADIUS_PERCENT,
    val edgeToEdge: Boolean = false,
    /** Paging buttons instead of swiping, for widgets with several pages (weather, notes). */
    val pagingButtons: Boolean = false,
    /** What the widget sets for itself beyond its look, see [WidgetExtras]. */
    val widgetExtras: String? = null,
    val columns: Int = 5,
    val clockStyle: String = ClockStyle.DIGITAL,
    val clockDateActionType: String = GestureActionType.NONE.name,
    val clockDateActionPayload: String? = null,
    val clockTimeActionType: String = GestureActionType.NONE.name,
    val clockTimeActionPayload: String? = null,
    val clockTimeFormat: String = ClockTimeFormat.SYSTEM,
    val clockDateFormat: String = "",
    val clockShowNextAlarm: Boolean = false,
    val clockAlignment: String = ClockAlignment.CENTER,
    val elementBorderColor: Int? = null,
    val elementBorderWidth: Float = 1f,
    val elementContentColor: Int? = null,
    val elementEffect: ElementEffect = ElementEffect.DESIGN,
    val elementDepth: Float = DEFAULT_EFFECT_DEPTH,
    val elementGlowColor: Int? = null,
    val elementGlowMotion: String? = null,
    /** See [DepthStyle]; null = relief. */
    val elementDepthStyle: String? = null,
    /** Frosted glass: how strongly the background behind it is blurred; null = as the design says, 0 = off. */
    val elementFrost: Float? = null,
    // Single-line/pill layout, opt-in on any row (not just the dock's own SEARCH_BAR row) - entries
    // laid out in one non-wrapping line instead of ElementBoxGrid's usual column-wrapped grid, as wide
    // as the row (edgeToEdge decides the side margin) and capped to pillMaxEntries.
    val pillMode: Boolean = false,
    // Unused, see DockWidthMode - kept only as an existing column.
    val pillWidthMode: DockWidthMode = DockWidthMode.FIXED,
    val pillMaxEntries: Int = 5,
    // Only meaningful for the pinned dock row (type == SEARCH_BAR) - see HomeScreen's dock panel Box
    // for the expand/collapse rendering this drives. ALWAYS_VISIBLE by default, so the dock's
    // default entries (see PageContentRepository.ensureSeeded) are immediately reachable on a fresh
    // install without needing a gesture first.
    val dockVisibilityMode: DockVisibilityMode = DockVisibilityMode.ALWAYS_VISIBLE,
    // Lets a row be switched off without deleting it (and losing its configuration) - currently
    // only exposed in the UI for the Home screen's own Dock/Panel bookends (see
    // SettingsHomeLayoutScreen), which are otherwise locked in place and never removable.
    val enabled: Boolean = true,
    // Caption under each entry's icon (app/folder/shortcut/website/map target/page link name),
    // off by default to keep the classic icon-only look. Uses elementContentColor as its text
    // color - the same "Text color" picker already shown for the row - so there's only one
    // color setting per row, not a second one specific to captions.
    val showLabels: Boolean = false,
    // The Home page's own PANEL row's shape - one entry per sub-row, each holding that sub-row's own
    // column count (1-6), comma-separated (e.g. "4,3,4"). Independent per row rather than one shared
    // column count, so a shorter row isn't forced to the same width as a longer one. See
    // [PageRow.panelRows]/[PageRow.withPanelRows]. Meaningless for any other row type.
    val panelRowColumns: String = "4,4,4",
    // Same idea as [panelRowColumns], for the pinned Dock row (type == SEARCH_BAR) - the Dock is
    // "a mirrored Panel" capped at 2 sub-rows instead of 6 (enforced where rows are added/removed,
    // not here). Default "5" matches the Dock's existing 5x1 default footprint.
    val dockRowColumns: String = "5"
)

/** A page's Panel and Dock rows keep their widgets in a folder of their own, whose id is their [PageRow.payload]. */
val PageRow.holdsWidgets: Boolean get() = type == PageRowType.PANEL || type == PageRowType.SEARCH_BAR

/** The tap action of a Dock shown as empty room (Dockart Leerraum), kept in the clock's time-action
 *  columns, which a Dock row has no other use for. */
fun PageRow.blankAction(): GestureAction = clockTimeAction()

fun PageRow.withBlankAction(action: GestureAction): PageRow = copy(clockTimeActionType = action.type.name, clockTimeActionPayload = action.payload)

/** Parses [PageRow.panelRowColumns] into one column count per sub-row; always at least one row. */
fun PageRow.panelRows(): List<Int> =
    panelRowColumns.split(",").mapNotNull { it.trim().toIntOrNull()?.coerceIn(1, 5) }.ifEmpty { listOf(4) }

fun PageRow.withPanelRows(rows: List<Int>): PageRow =
    copy(panelRowColumns = rows.ifEmpty { listOf(4) }.joinToString(",") { it.coerceIn(1, 5).toString() })

/** Parses [PageRow.dockRowColumns] into one column count per sub-row; always at least one row. */
fun PageRow.dockRows(): List<Int> =
    dockRowColumns.split(",").mapNotNull { it.trim().toIntOrNull()?.coerceIn(1, 5) }.ifEmpty { listOf(5) }

fun PageRow.withDockRows(rows: List<Int>): PageRow =
    copy(dockRowColumns = rows.ifEmpty { listOf(5) }.joinToString(",") { it.coerceIn(1, 5).toString() })

/** Reads the stored date-tap action of a clock row as a [GestureAction]. */
fun PageRow.clockDateAction(): GestureAction =
    GestureAction(runCatching { GestureActionType.valueOf(clockDateActionType) }.getOrDefault(GestureActionType.NONE), clockDateActionPayload)

fun PageRow.clockTimeAction(): GestureAction =
    GestureAction(runCatching { GestureActionType.valueOf(clockTimeActionType) }.getOrDefault(GestureActionType.NONE), clockTimeActionPayload)

/** Assembles this row's flattened style columns back into one [ElementAppearance]. */
fun PageRow.appearance(): ElementAppearance = ElementAppearance(
    fillMode = elementFillMode,
    fill = ColorFill(mode = fillMode, color = fillColor, secondaryColor = fillSecondaryColor, direction = fillDirection),
    opacity = elementOpacity,
    borderEnabled = borderEnabled,
    borderColor = elementBorderColor,
    borderWidth = elementBorderWidth,
    contentColor = elementContentColor,
    effect = elementEffect,
    depth = elementDepth,
    depthStyle = depthStyleOf(elementDepthStyle),
    glowColor = elementGlowColor,
    glowMotion = elementGlowMotion?.let { v -> com.bisc.flauncher.data.design.EffectMotion.entries.firstOrNull { it.name == v } },
    frost = elementFrost
)

/** Writes an [ElementAppearance] back into the flattened style columns. */
fun PageRow.withAppearance(appearance: ElementAppearance): PageRow = copy(
    elementFillMode = appearance.fillMode,
    fillColor = appearance.fill.color,
    fillSecondaryColor = appearance.fill.secondaryColor,
    fillMode = appearance.fill.mode,
    fillDirection = appearance.fill.direction,
    elementOpacity = appearance.opacity,
    borderEnabled = appearance.borderEnabled,
    elementBorderColor = appearance.borderColor,
    elementBorderWidth = appearance.borderWidth,
    elementContentColor = appearance.contentColor,
    elementEffect = appearance.effect,
    elementDepth = appearance.depth,
    elementDepthStyle = appearance.depthStyle.takeIf { it != DepthStyle.RELIEF }?.name,
    elementGlowColor = appearance.glowColor,
    elementGlowMotion = appearance.glowMotion?.name,
    elementFrost = appearance.frost
)
