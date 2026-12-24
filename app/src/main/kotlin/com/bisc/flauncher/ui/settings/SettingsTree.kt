package com.bisc.flauncher.ui.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.relocation.bringIntoViewRequester
import kotlinx.coroutines.launch
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.bisc.flauncher.R
import com.bisc.flauncher.ui.accessibleOutline

/** How deep a tree heading sits: 0 = a main heading (a card), 1 and more = a branch under it. */
private val LocalTreeLevel = compositionLocalOf { 0 }

/** Where the guide line runs, from the start of a branch's parent. */
private val GuideX = 20.dp
private val GuideIndent = 34.dp
private val ElbowRadius = 6.dp

/** The items under one tree heading, each hung on the guide line. */
class TreeBranch internal constructor() {
    internal val nodes = mutableListOf<Pair<Dp, @Composable ColumnScope.() -> Unit>>()

    /** One item. [anchor] = how far down its elbow meets it, the middle of its first line. */
    fun item(anchor: Dp = 24.dp, content: @Composable ColumnScope.() -> Unit) {
        nodes += anchor to content
    }

    /** A sub-heading that opens its own items, one level deeper. */
    fun section(
        title: String,
        icon: ImageVector? = null,
        summary: String? = null,
        info: String? = null,
        startOpen: Boolean = false,
        branch: TreeBranch.() -> Unit
    ) = item(26.dp) { TreeSection(title, icon, summary, info, startOpen, branch) }

    /** A switch whose items show only while it is on. */
    fun toggle(
        title: String,
        checked: Boolean,
        onCheckedChange: (Boolean) -> Unit,
        info: String? = null,
        branch: (TreeBranch.() -> Unit)? = null
    ) = item(26.dp) { TreeToggle(title, checked, onCheckedChange, info, branch) }
}

/** Main headings one below the other; each opens its items on a guide line. */
@Composable
fun SettingsTree(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp), content = content)
}

/**
 * A heading that opens and closes. Closed it says in [summary] what is set, so the closed list is
 * the overview. A main heading is a card with its symbol on a tinted square; deeper ones are a plain
 * line with a small round symbol. Its items hang on a line that starts below the symbol.
 */
@Composable
fun TreeSection(
    title: String,
    icon: ImageVector? = null,
    summary: String? = null,
    info: String? = null,
    startOpen: Boolean = false,
    branch: TreeBranch.() -> Unit
) = TreeFrame(title, icon, { summary }, null, info, startOpen, keepComposed = false) { TreeBranchBody(branch) }

/** The heading and its opening body, shared by [TreeSection] and titled settings groups. With
 *  [keepComposed] the body stays composed while closed (folded to no height), so its rows can name
 *  themselves in the summary and keep their state. */
@Composable
internal fun TreeFrame(
    title: String,
    icon: ImageVector?,
    summary: () -> String?,
    subtitle: String?,
    info: String?,
    startOpen: Boolean,
    keepComposed: Boolean,
    /** A line under the title that shows only while open, e.g. what the items below are about. */
    openNote: String? = null,
    body: @Composable ColumnScope.() -> Unit
) {
    var open by rememberSaveable(title) { mutableStateOf(startOpen) }
    val level = LocalTreeLevel.current
    val main = level == 0
    val accent = MaterialTheme.colorScheme.primary
    val shape = RoundedCornerShape(if (main) 22.dp else 16.dp)
    val turn by animateFloatAsState(if (open) 180f else 0f, label = "chevron")
    val stateText = stringResource(if (open) R.string.tree_open else R.string.tree_closed)
    val fraction by animateFloatAsState(
        if (open) 1f else 0f,
        androidx.compose.animation.core.tween(320, easing = androidx.compose.animation.core.FastOutSlowInEasing),
        label = "fold"
    )
    // Opened by a tap: the page follows the opening body, so the heading and as much as fits of
    // what it opened end up on screen without scrolling by hand.
    val requester = androidx.compose.runtime.remember { androidx.compose.foundation.relocation.BringIntoViewRequester() }
    var opening by androidx.compose.runtime.remember { mutableStateOf(0) }
    @Suppress("NAME_SHADOWING") val info = info.takeIf { LocalShowSettingsTips.current }
    var tipOpen by rememberSaveable(info) { mutableStateOf(false) }
    if (opening > 0) {
        androidx.compose.runtime.LaunchedEffect(opening) {
            kotlinx.coroutines.coroutineScope {
                while (fraction < 1f && open) {
                    launch { requester.bringIntoView() }
                    androidx.compose.runtime.withFrameNanos { }
                }
                if (open) requester.bringIntoView()
            }
        }
    }
    Column(
        Modifier
            .fillMaxWidth()
            .bringIntoViewRequester(requester)
            .then(
                if (main) Modifier.clip(shape).background(
                    if (open) accent.copy(alpha = 0.10f) else MaterialTheme.colorScheme.surfaceContainer
                ) else Modifier
            )
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .clip(shape)
                .clickable(role = Role.Button) { open = !open; if (open) opening++ }
                .semantics { stateDescription = stateText }
                .heightIn(min = if (main) 68.dp else 52.dp)
                .padding(horizontal = if (main) 12.dp else 4.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TreeMark(icon, main, open)
            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                Text(
                    title,
                    style = if (main) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleSmall,
                    color = if (open) accent else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                // A line that always shows, unlike the tip behind the bulb.
                if (subtitle != null) {
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (open && openNote != null) {
                    Text(openNote, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                val shown = if (open || subtitle != null) null else summary()
                if (!shown.isNullOrBlank()) {
                    Text(
                        shown,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (info != null) TipButton(tipOpen, { tipOpen = !tipOpen }, Modifier.size(36.dp), iconSize = 18.dp)
            Icon(
                Icons.Filled.KeyboardArrowDown,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.rotate(turn)
            )
        }
        TreeTip(info, tipOpen)
        val bodyModifier = Modifier.padding(start = if (main) 12.dp else 4.dp, end = if (main) 12.dp else 0.dp, bottom = if (main) 12.dp else 0.dp)
        if (keepComposed || open || fraction > 0f) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .clipToBounds()
                    .layout { measurable, constraints ->
                        val placeable = measurable.measure(constraints.copy(minHeight = 0, maxHeight = Constraints.Infinity))
                        layout(placeable.width, (placeable.height * fraction).toInt()) { placeable.place(0, 0) }
                    }
                    .then(if (open) Modifier else Modifier.clearAndSetSemantics { })
            ) { Column(bodyModifier) { body() } }
        }
    }
}

/** The rows of a titled group, told to it by [SettingsPreference]: where their middles are, for the
 *  elbows of the guide line, and their titles, for the summary while closed. */
internal class TreeRows {
    internal val rows = mutableStateMapOf<Any, Pair<Float, String?>>()
    internal var body: LayoutCoordinates? = null

    fun place(key: Any, row: LayoutCoordinates, title: String?) {
        val b = body?.takeIf { it.isAttached && row.isAttached } ?: return
        // Rows in a dialog opened from the group sit in another window: not part of it.
        if (b.findRootCoordinates() !== row.findRootCoordinates()) return
        val y = b.localPositionOf(row, Offset(0f, row.size.height / 2f)).y
        if (rows[key]?.first != y || rows[key]?.second != title) rows[key] = y to title
    }

    /** What the rows say, top to bottom; rows that say nothing (a switch that is off, a choice not
     *  picked) are left out, and with only such rows, [allOff]. */
    fun summary(allOff: String): String? {
        if (rows.isEmpty()) return null
        return rows.values.sortedBy { it.first }.mapNotNull { it.second?.takeIf(String::isNotBlank) }.joinToString(" · ").ifBlank { allOff }
    }
}

internal val LocalTreeRows = compositionLocalOf<TreeRows?> { null }

/** A row hung on the guide line of the group around it, if there is one. */
@Composable
internal fun Modifier.treeRow(title: String?): Modifier {
    val rows = LocalTreeRows.current ?: return this
    val key = androidx.compose.runtime.remember { Any() }
    androidx.compose.runtime.DisposableEffect(rows) { onDispose { rows.rows.remove(key) } }
    return this.onGloballyPositioned { rows.place(key, it, title) }
}

/**
 * A settings group with a title as a tree heading: closed it names its rows, open the rows hang as
 * one card on the guide line, with an elbow into each row.
 */
@Composable
internal fun TreeGroup(title: String, info: String?, subtitle: String?, summary: String?, icon: ImageVector?, startOpen: Boolean = false, openNote: String? = null, content: @Composable ColumnScope.() -> Unit) {
    val rows = androidx.compose.runtime.remember { TreeRows() }
    val allOff = stringResource(R.string.tree_all_off)
    TreeFrame(title, icon, { summary ?: rows.summary(allOff) }, subtitle, info, startOpen = startOpen, keepComposed = true, openNote = openNote) {
        val level = LocalTreeLevel.current
        val line = MaterialTheme.colorScheme.primary.copy(alpha = if (level == 0) 0.55f else 0.35f)
        Column(
            Modifier
                .fillMaxWidth()
                .onGloballyPositioned { rows.body = it }
                .drawBehind {
                    val x = (if (level == 0) GuideX else 15.dp).toPx()
                    val r = ElbowRadius.toPx()
                    val w = 2.dp.toPx()
                    val endX = GuideIndent.toPx()
                    val ys = rows.rows.values.map { it.first }.sorted().ifEmpty { listOf((8.dp + 32.dp).toPx()) }
                    val lastY = ys.last()
                    // One path, so the see-through line never doubles where its pieces meet.
                    val path = Path().apply {
                        moveTo(x, 0f)
                        lineTo(x, lastY - r)
                        arcTo(androidx.compose.ui.geometry.Rect(Offset(x, lastY - 2 * r), Size(2 * r, 2 * r)), 180f, -90f, false)
                        lineTo(endX, lastY)
                        ys.forEach { y -> if (y != lastY) { moveTo(x, y); lineTo(endX, y) } }
                    }
                    drawPath(path, line, style = Stroke(w))
                }
                .padding(start = GuideIndent, top = 8.dp)
        ) {
            CompositionLocalProvider(LocalTreeLevel provides level + 1, LocalTreeRows provides rows) {
                CardColumn(content)
            }
        }
    }
}

/** A switch on the guide line; while on, its own items hang below it. */
@Composable
fun TreeToggle(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    info: String? = null,
    branch: (TreeBranch.() -> Unit)? = null
) {
    val requester = androidx.compose.runtime.remember { androidx.compose.foundation.relocation.BringIntoViewRequester() }
    var turnedOn by androidx.compose.runtime.remember { mutableStateOf(0) }
    @Suppress("NAME_SHADOWING") val info = info.takeIf { LocalShowSettingsTips.current }
    var tipOpen by rememberSaveable(info) { mutableStateOf(false) }
    if (turnedOn > 0 && branch != null) {
        // Its items slide in below: the page follows them, as an opened heading does.
        androidx.compose.runtime.LaunchedEffect(turnedOn) {
            kotlinx.coroutines.coroutineScope {
                repeat(22) { launch { requester.bringIntoView() }; androidx.compose.runtime.withFrameNanos { } }
            }
        }
    }
    Column(Modifier.fillMaxWidth().bringIntoViewRequester(requester)) {
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .clickable(role = Role.Switch) { if (!checked) turnedOn++; onCheckedChange(!checked) }
                .heightIn(min = 52.dp)
                .padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TreeMark(null, main = false, open = checked)
            Text(
                title,
                style = MaterialTheme.typography.titleSmall,
                color = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f).padding(start = 12.dp)
            )
            if (info != null) TipButton(tipOpen, { tipOpen = !tipOpen }, Modifier.size(36.dp), iconSize = 18.dp)
            Switch(checked = checked, onCheckedChange = null)
        }
        TreeTip(info, tipOpen)
        if (branch != null) {
            AnimatedVisibility(checked) {
                Column(Modifier.padding(start = 4.dp)) { TreeBranchBody(branch) }
            }
        }
    }
}

/** Rows that belong to the row above them, like a switch and what it turns on: indented on a guide
 *  line, shown while [shown]. */
@Composable
internal fun SubRows(shown: Boolean = true, branch: TreeBranch.() -> Unit) {
    AnimatedVisibility(shown) { Column { TreeBranchBody(branch) } }
}

/** The items of a branch, each with its piece of the guide line and an elbow into it; the line ends
 *  in the last elbow. */
@Composable
internal fun TreeBranchBody(branch: TreeBranch.() -> Unit) {
    val nodes = TreeBranch().apply(branch).nodes
    val level = LocalTreeLevel.current
    val line = MaterialTheme.colorScheme.primary.copy(alpha = if (level == 0) 0.55f else 0.35f)
    // Inside a card the items are a small card of their own, and the card's run above (and below)
    // gets round corners where they meet it.
    val cuts = LocalCardCuts.current
    val key = androidx.compose.runtime.remember { Any() }
    if (cuts != null) androidx.compose.runtime.DisposableEffect(cuts) { onDispose { cuts.blocks.remove(key) } }
    // Its rows hang on this branch's line, not on the line of the group around it.
    CompositionLocalProvider(LocalTreeLevel provides level + 1, LocalTreeRows provides null, LocalCardCuts provides null) {
      Column(if (cuts != null) Modifier.fillMaxWidth().onGloballyPositioned { cuts.place(key, it) } else Modifier.fillMaxWidth()) {
        nodes.forEachIndexed { i, (anchor, content) ->
            val last = i == nodes.lastIndex
            val top = if (cuts != null && i > 0) 2.dp else 8.dp
            val r = CardCornerRadius
            val itemShape = RoundedCornerShape(
                topStart = if (i == 0) r else 0.dp, topEnd = if (i == 0) r else 0.dp,
                bottomStart = if (last) r else 0.dp, bottomEnd = if (last) r else 0.dp
            )
            Column(
                Modifier
                    .fillMaxWidth()
                    .drawBehind {
                        val x = (if (level == 0) GuideX else 15.dp).toPx()
                        val y = (top + anchor).toPx()
                        val r = ElbowRadius.toPx()
                        val w = 2.dp.toPx()
                        val endX = GuideIndent.toPx() - 4.dp.toPx()
                        // One path with flat ends: the pieces of the items above and below meet edge to
                        // edge, and the see-through line never doubles.
                        val path = Path().apply {
                            moveTo(x, 0f)
                            if (!last) { lineTo(x, size.height); moveTo(x, y - r) } else lineTo(x, y - r)
                            arcTo(androidx.compose.ui.geometry.Rect(Offset(x, y - 2 * r), Size(2 * r, 2 * r)), 180f, -90f, false)
                            lineTo(endX, y)
                        }
                        drawPath(path, line, style = Stroke(w))
                    }
                    .padding(start = GuideIndent, top = top)
            ) {
                if (cuts != null) Column(Modifier.fillMaxWidth().clip(itemShape)) { content() } else content()
            }
        }
      }
    }
}

/** The corner of the settings cards. */
private val CardCornerRadius = 12.dp

/** The blocks of indented items inside a card, told to it so it can round its rows where they meet
 *  them: the row above a block ends the run with round corners, a row below starts a new one. */
internal class CardCuts {
    internal val blocks = mutableStateMapOf<Any, androidx.compose.ui.geometry.Rect>()
    internal var card: LayoutCoordinates? = null

    fun place(key: Any, block: LayoutCoordinates) {
        val c = card?.takeIf { it.isAttached && block.isAttached } ?: return
        if (c.findRootCoordinates() !== block.findRootCoordinates()) return
        val topLeft = c.localPositionOf(block, Offset.Zero)
        val rect = androidx.compose.ui.geometry.Rect(topLeft, Size(block.size.width.toFloat(), block.size.height.toFloat()))
        if (blocks[key] != rect) blocks[key] = rect
    }
}

internal val LocalCardCuts = compositionLocalOf<CardCuts?> { null }

/** The column of a settings card: clipped round, and round again where indented blocks cut it. */
@Composable
internal fun CardColumn(content: @Composable ColumnScope.() -> Unit) {
    val cuts = androidx.compose.runtime.remember { CardCuts() }
    Column(
        modifier = Modifier
            .accessibleOutline(SettingsCardShape)
            .clip(SettingsCardShape)
            .onGloballyPositioned { cuts.card = it }
            .graphicsLayer { compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen }
            .drawWithContent {
                drawContent()
                if (cuts.blocks.isEmpty()) return@drawWithContent
                val r = CardCornerRadius.toPx()
                val gap = 2.dp.toPx()
                val w = size.width
                fun clear(path: Path) = drawPath(path, Color.Black, blendMode = androidx.compose.ui.graphics.BlendMode.Clear)
                cuts.blocks.values.forEach { block ->
                    val b = block.top - gap
                    if (b > r) {
                        clear(Path().apply { moveTo(0f, b); lineTo(r, b); arcTo(androidx.compose.ui.geometry.Rect(0f, b - 2 * r, 2 * r, b), 90f, 90f, false); close() })
                        clear(Path().apply { moveTo(w, b); lineTo(w, b - r); arcTo(androidx.compose.ui.geometry.Rect(w - 2 * r, b - 2 * r, w, b), 0f, 90f, false); close() })
                    }
                    val t = block.bottom + gap
                    if (t < size.height - r) {
                        clear(Path().apply { moveTo(0f, t); lineTo(0f, t + r); arcTo(androidx.compose.ui.geometry.Rect(0f, t, 2 * r, t + 2 * r), 180f, 90f, false); close() })
                        clear(Path().apply { moveTo(w, t); lineTo(w - r, t); arcTo(androidx.compose.ui.geometry.Rect(w - 2 * r, t, w, t + 2 * r), 270f, 90f, false); close() })
                    }
                }
            },
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        CompositionLocalProvider(LocalCardCuts provides cuts) { content() }
    }
}

/** A main heading that leads to a screen of its own instead of opening: looks like the others, with
 *  an arrow to the side. */
@Composable
internal fun TreeLink(title: String, icon: ImageVector?, summary: String?, onClick: () -> Unit) {
    val shape = RoundedCornerShape(22.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 68.dp)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TreeMark(icon, main = true, open = false)
        Column(Modifier.weight(1f).padding(start = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (!summary.isNullOrBlank()) {
                Text(summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** The symbol before a heading: a tinted square for main ones, a small ring for deeper ones that
 *  fills while open. */
@Composable
private fun TreeMark(icon: ImageVector?, main: Boolean, open: Boolean) {
    val accent = MaterialTheme.colorScheme.primary
    if (main) {
        Box(
            Modifier.size(40.dp).clip(RoundedCornerShape(13.dp)).background(accent.copy(alpha = if (open) 0.30f else 0.18f)),
            contentAlignment = Alignment.Center
        ) {
            if (icon != null) Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(22.dp))
        }
    } else if (icon != null) {
        Box(
            Modifier.size(30.dp).clip(CircleShape).border(1.5.dp, accent.copy(alpha = 0.6f), CircleShape)
                .background(if (open) accent.copy(alpha = 0.18f) else androidx.compose.ui.graphics.Color.Transparent),
            contentAlignment = Alignment.Center
        ) { Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(17.dp)) }
    } else {
        Box(Modifier.width(30.dp), contentAlignment = Alignment.Center) {
            Box(
                Modifier.size(12.dp).clip(CircleShape).border(2.dp, accent.copy(alpha = 0.7f), CircleShape)
                    .background(if (open) accent else androidx.compose.ui.graphics.Color.Transparent)
            )
        }
    }
}

/** The tip of a heading, under its line, while its bulb is lit. */
@Composable
private fun TreeTip(info: String?, open: Boolean) {
    AnimatedVisibility(open && info != null) {
        Text(
            info.orEmpty(),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.fillMaxWidth().padding(start = 46.dp, end = 12.dp, bottom = 8.dp)
        )
    }
}

/** A short plain line inside a branch, for a state that needs no control. */
@Composable
fun TreeNote(text: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Spacer(Modifier.width(4.dp))
        Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
