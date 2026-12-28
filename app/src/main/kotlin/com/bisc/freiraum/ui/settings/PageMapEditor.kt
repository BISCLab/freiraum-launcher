package com.bisc.freiraum.ui.settings

import androidx.compose.animation.core.animateFloat
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.filled.Close
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitLongPressOrCancellation
import androidx.compose.foundation.gestures.awaitTouchSlopOrCancellation
import androidx.compose.foundation.gestures.drag
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AllInclusive
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.SwapHoriz
import com.bisc.freiraum.data.model.MapDirection
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.bisc.freiraum.R
import com.bisc.freiraum.data.model.LauncherPage
import com.bisc.freiraum.data.model.LauncherPageKind
import com.bisc.freiraum.data.model.MapSpot
import com.bisc.freiraum.ui.home.HomeViewModel
import com.bisc.freiraum.ui.home.dock.PageIconGlyph
import com.bisc.freiraum.ui.home.dock.PageIconGlyphImage
import com.bisc.freiraum.ui.pageLabel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private val CELL_W = 72.dp
private val SCREEN_H = 100.dp
private val CELL_H = 122.dp
private val GAP = 20.dp
private val BADGE = 22.dp

/** A page lifted off the map, and where the finger is, in window coordinates. */
private data class MapDrag(val page: LauncherPage, val pointer: Offset, val moved: Float)

/**
 * The pages as a cross around Home, tied to their neighbors by a line. Tap a page to set it up, a "+"
 * at the end of an arm to add one. "Edit" (or holding a page) lets the pages wiggle: a red cross
 * takes one off, the house makes it the start, and a page can be dragged to the end of another arm.
 * With endless paging on, a loop sits at both ends of the row or column it joins.
 */
@Composable
internal fun PageMapEditor(home: HomeViewModel, onOpenPage: (LauncherPage) -> Unit, endlessX: Boolean = false, endlessY: Boolean = false) {
    val map by home.pageMap.collectAsState()
    val allPages by home.allPages.collectAsState()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    var drag by remember { mutableStateOf<MapDrag?>(null) }
    var editing by remember { mutableStateOf(false) }
    var editorCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var viewportCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var gridCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var addingAt by remember { mutableStateOf<MapSpot?>(null) }
    var removing by remember { mutableStateOf<LauncherPage?>(null) }
    // The way without dragging (and for TalkBack): tap a page while editing, then a marked free place.
    var picked by remember { mutableStateOf<LauncherPage?>(null) }
    if (!editing && picked != null) picked = null

    val (min, max) = map.bounds()
    // One free ring around the pages, for the "+" places.
    val originX = min.x - 1
    val originY = min.y - 1
    val cols = max.x - min.x + 3
    val rows = max.y - min.y + 3
    val open = map.openSpots()
    val stepX = with(density) { (CELL_W + GAP).toPx() }
    val stepY = with(density) { (CELL_H + GAP).toPx() }

    fun spotAt(root: Offset): MapSpot? {
        val viewport = viewportCoords?.takeIf { it.isAttached } ?: return null
        if (!viewport.boundsInWindow().contains(root)) return null
        // The grid moves with the scrolling, so its own coordinates already take it in.
        val local = gridCoords?.takeIf { it.isAttached }?.windowToLocal(root) ?: return null
        if (local.x < 0f || local.y < 0f) return null
        val c = (local.x / stepX).toInt()
        val r = (local.y / stepY).toInt()
        if (c >= cols || r >= rows) return null
        return MapSpot(originX + c, originY + r)
    }
    val target = drag?.let { d -> spotAt(d.pointer)?.takeIf { it != map.spotOf(d.page.id) && map.canPlace(it, d.page.id) } }

    fun remove(page: LauncherPage) {
        // A Widgets page goes with its widgets, so it asks first; the single pages only leave the cross.
        if (page.kind == LauncherPageKind.ROWS) removing = page else home.unplacePage(page.id)
    }

    // While a page is held at the edge of the map, the map scrolls along.
    val hScroll = rememberScrollState()
    val vScroll = rememberScrollState()
    LaunchedEffect(drag != null) {
        while (drag != null) {
            val viewport = viewportCoords?.takeIf { it.isAttached }
            val p = drag?.pointer
            if (viewport != null && p != null) {
                val b = viewport.boundsInWindow()
                val edge = stepX / 2
                if (b.contains(p)) {
                    if (p.x < b.left + edge) hScroll.scrollBy(-14f) else if (p.x > b.right - edge) hScroll.scrollBy(14f)
                    if (p.y < b.top + edge) vScroll.scrollBy(-14f) else if (p.y > b.bottom - edge) vScroll.scrollBy(14f)
                }
            }
            delay(16)
        }
    }
    // The wiggle while editing, shared by all pages; it does not run otherwise.
    val wiggle = if (editing) wiggleAngle() else null

    // Held long, or at once while editing; one gesture detector for both, so turning editing on
    // by holding a page does not cut off the drag it starts.
    val editingNow by androidx.compose.runtime.rememberUpdatedState(editing)
    fun Modifier.liftable(page: LauncherPage, coords: () -> LayoutCoordinates?): Modifier = pointerInput(page.id) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            val lifted = if (editingNow) awaitTouchSlopOrCancellation(down.id) { change, _ -> change.consume() }
                else awaitLongPressOrCancellation(down.id)
            val c = coords()?.takeIf { it.isAttached }
            if (lifted == null || c == null) return@awaitEachGesture
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            editing = true
            drag = MapDrag(page, c.localToWindow(lifted.position), 0f)
            val ended = drag(lifted.id) { change ->
                val amount = change.positionChange()
                change.consume()
                drag = drag?.let { it.copy(pointer = it.pointer + amount, moved = it.moved + amount.getDistance()) }
            }
            val d = drag
            drag = null
            val spot = d?.let { spotAt(it.pointer) }
            if (ended && d != null && spot != null && spot != map.spotOf(d.page.id) && map.canPlace(spot, d.page.id)) home.placePage(d.page.id, spot)
        }
    }

    Box(Modifier.fillMaxWidth().onGloballyPositioned { editorCoords = it }) {
        BoxWithConstraints(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(MaterialTheme.colorScheme.surfaceContainer)
        ) {
            val gridW = CELL_W * cols + GAP * (cols - 1)
            val gridH = CELL_H * rows + GAP * (rows - 1)
            val sidePad = ((maxWidth - gridW) / 2).coerceAtLeast(16.dp)
            // Home in view when the map is wider or taller than the screen.
            LaunchedEffect(cols, rows) {
                val homeX = (-originX) * stepX + with(density) { (sidePad + CELL_W / 2).toPx() }
                hScroll.scrollTo((homeX - with(density) { maxWidth.toPx() } / 2).roundToInt().coerceAtLeast(0))
                val homeY = (-originY) * stepY + with(density) { (16.dp + CELL_H / 2).toPx() }
                vScroll.scrollTo((homeY - with(density) { 460.dp.toPx() } / 2).roundToInt().coerceAtLeast(0))
            }
            Column {
            // The way into editing without holding a page; what a tap does is in the tip.
            Row(
                Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(start = 12.dp, end = 8.dp, top = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Endless paging: after the last page comes the first again; the loops in the cross show it.
                EndlessControl(endlessX, endlessY, home::setCarouselEndless, home::setCarouselEndlessVertical)
                Spacer(Modifier.weight(1f))
                androidx.compose.material3.FilledTonalButton(onClick = { editing = !editing }) {
                    Icon(if (editing) Icons.Filled.Check else Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(if (editing) R.string.pages_edit_done else R.string.pages_edit))
                }
            }
            if (editing) Text(
                picked?.let { stringResource(R.string.pages_move_pick_hint, pageLabel(it, allPages)) } ?: stringResource(R.string.pages_move_tap_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp).semantics { liveRegion = LiveRegionMode.Polite }
            )
            Box(
                Modifier
                    .heightIn(max = 460.dp)
                    .onGloballyPositioned { viewportCoords = it }
                    .verticalScroll(vScroll, enabled = drag == null)
                    .horizontalScroll(hScroll, enabled = drag == null)
                    .padding(horizontal = sidePad, vertical = 16.dp)
            ) {
                Box(Modifier.size(gridW, gridH).onGloballyPositioned { gridCoords = it }) {
                    // The lines between neighbors, under the pages.
                    val line = MaterialTheme.colorScheme.outline
                    for (r in 0 until rows) for (c in 0 until cols) {
                        val spot = MapSpot(originX + c, originY + r)
                        if (map.pageAt(spot) == null) continue
                        if (map.pageAt(spot.next(MapDirection.RIGHT)) != null) Box(
                            Modifier.offset((CELL_W + GAP) * c + CELL_W, (CELL_H + GAP) * r + SCREEN_H / 2 - 2.dp).size(GAP, 4.dp).clip(CircleShape).background(line)
                        )
                        if (map.pageAt(spot.next(MapDirection.DOWN)) != null) Box(
                            Modifier.offset((CELL_W + GAP) * c + CELL_W / 2 - 2.dp, (CELL_H + GAP) * r + CELL_H).size(4.dp, GAP).clip(CircleShape).background(line)
                        )
                    }
                    for (r in 0 until rows) for (c in 0 until cols) {
                        val spot = MapSpot(originX + c, originY + r)
                        val page = map.pageAt(spot)
                        val cellOffset = Modifier.offset((CELL_W + GAP) * c, (CELL_H + GAP) * r)
                        when {
                            page != null -> {
                                var tileCoords by remember(page.id) { mutableStateOf<LayoutCoordinates?>(null) }
                                Box(cellOffset.onGloballyPositioned { tileCoords = it }) {
                                    val isPicked = picked?.id == page.id
                                    val pickedState = stringResource(R.string.pages_move_picked)
                                    MapTile(
                                        page, pageLabel(page, allPages),
                                        picked = isPicked,
                                        modifier = Modifier
                                            .semantics { if (isPicked) stateDescription = pickedState }
                                            .alpha(if (drag?.page?.id == page.id) 0.3f else 1f)
                                            .graphicsLayer { rotationZ = if (wiggle != null && !page.isHome && drag?.page?.id != page.id) wiggle.value * (if ((c + r) % 2 == 0) 1f else -1f) else 0f }
                                            .then(if (page.isHome) Modifier else Modifier.liftable(page) { tileCoords })
                                            .clickable {
                                                when {
                                                    !editing -> onOpenPage(page)
                                                    page.isHome -> editing = false
                                                    else -> picked = if (isPicked) null else page
                                                }
                                            },
                                        onRemove = if (editing && !page.isHome) ({ remove(page) }) else null,
                                        onMakeStart = if (editing && !page.isHome && page.kind == LauncherPageKind.ROWS) ({ home.setHomePage(page.id) }) else null
                                    )
                                }
                            }
                            spot == target -> DropCell(cellOffset)
                            picked != null && drag == null -> picked?.takeIf { map.canPlace(spot, it.id) }?.let { moving ->
                                DropCell(cellOffset, label = stringResource(R.string.pages_move_here)) { home.placePage(moving.id, spot); picked = null }
                            }
                            spot in open && drag == null -> AddCell(cellOffset) { editing = false; addingAt = spot }
                        }
                    }
                    // Endless paging: a loop at both ends of the row and the column it joins.
                    fun cellOf(spot: MapSpot) = (spot.x - originX) to (spot.y - originY)
                    val row = map.lineThrough(MapSpot.HOME, horizontal = true)
                    if (endlessX && row.size >= 2) {
                        val (c1, r1) = cellOf(row.first())
                        val (c2, r2) = cellOf(row.last())
                        LoopBadge(Modifier.offset((CELL_W + GAP) * c1 - BADGE / 2, (CELL_H + GAP) * r1 + SCREEN_H / 2 - BADGE / 2))
                        LoopBadge(Modifier.offset((CELL_W + GAP) * c2 + CELL_W - BADGE / 2, (CELL_H + GAP) * r2 + SCREEN_H / 2 - BADGE / 2))
                    }
                    val column = map.lineThrough(MapSpot.HOME, horizontal = false)
                    if (endlessY && column.size >= 2) {
                        val (c1, r1) = cellOf(column.first())
                        val (c2, r2) = cellOf(column.last())
                        LoopBadge(Modifier.offset((CELL_W + GAP) * c1 + CELL_W / 2 - BADGE / 2, (CELL_H + GAP) * r1 - BADGE / 2 - 2.dp))
                        LoopBadge(Modifier.offset((CELL_W + GAP) * c2 + CELL_W / 2 - BADGE / 2, (CELL_H + GAP) * r2 + CELL_H + 2.dp))
                    }
                }
            }
            }
        }

        // The lifted page follows the finger above everything.
        val lifted = drag
        val editor = editorCoords
        if (lifted != null && editor != null && editor.isAttached) {
            val local = editor.windowToLocal(lifted.pointer)
            val halfW = with(density) { (CELL_W / 2).toPx() }
            val halfH = with(density) { (SCREEN_H / 2).toPx() }
            MapTile(
                lifted.page, pageLabel(lifted.page, allPages),
                modifier = Modifier
                    .zIndex(2f)
                    .offset { IntOffset((local.x - halfW).roundToInt(), (local.y - halfH).roundToInt()) }
                    .graphicsLayer { scaleX = 1.08f; scaleY = 1.08f }
            )
        }
    }

    addingAt?.let { spot ->
        AddPageSheet(
            pages = allPages,
            onMap = { map.spotOf(it.id) != null },
            onPickWidgets = {
                addingAt = null
                scope.launch { home.addPageAt(spot)?.let { id -> onOpenPage(LauncherPage(id = id, orderIndex = 0, kind = LauncherPageKind.ROWS)) } }
            },
            onPickPage = { page -> addingAt = null; home.placePage(page.id, spot) },
            onDismiss = { addingAt = null }
        )
    }
    removing?.let { page ->
        com.bisc.freiraum.ui.home.ConfirmRemoveDialog(
            label = pageLabel(page, allPages),
            onConfirm = { removing = null; home.removePage(context, page) },
            onDismiss = { removing = null }
        )
    }
}

/** A page as a small screen: its symbol on its color, Home with a house, its name below. While
 *  editing, a red cross to take it off and an open house to make it the start. */
@Composable
private fun MapTile(page: LauncherPage, label: String, modifier: Modifier = Modifier, picked: Boolean = false, onRemove: (() -> Unit)? = null, onMakeStart: (() -> Unit)? = null) {
    val glyph = page.iconGlyph?.let { runCatching { PageIconGlyph.valueOf(it) }.getOrNull() } ?: PageIconGlyph.forPageKind(page.kind)
    val bg = page.iconBackgroundColor?.let { Color(it) } ?: com.bisc.freiraum.ui.home.dock.pageDefaultColor(page, glyph)
    val tint = page.iconColor?.let { Color(it) } ?: Color.White
    Column(modifier.width(CELL_W), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.size(CELL_W, SCREEN_H).clip(RoundedCornerShape(14.dp)).background(bg)
                .then(
                    when {
                        picked -> Modifier.border(3.dp, MaterialTheme.colorScheme.tertiary, RoundedCornerShape(14.dp))
                        page.isHome -> Modifier.border(3.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(14.dp))
                        else -> Modifier
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            PageIconGlyphImage(glyph = glyph, tint = tint, modifier = Modifier.size(26.dp))
            if (page.isHome) Box(
                Modifier.align(Alignment.TopStart).padding(5.dp).size(20.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surface),
                contentAlignment = Alignment.Center
            ) { Icon(Icons.Filled.Home, contentDescription = stringResource(R.string.pages_start_badge), tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(13.dp)) }
            if (onMakeStart != null) Box(
                Modifier.align(Alignment.TopStart).padding(4.dp).size(26.dp).clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)).clickable(onClick = onMakeStart),
                contentAlignment = Alignment.Center
            ) { Icon(Icons.Outlined.Home, contentDescription = stringResource(R.string.pages_set_start), tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(16.dp)) }
            if (onRemove != null) Box(
                Modifier.align(Alignment.TopEnd).padding(4.dp).size(26.dp).clip(CircleShape)
                    .background(MaterialTheme.colorScheme.error).clickable(onClick = onRemove),
                contentAlignment = Alignment.Center
            ) { Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.pages_remove_from_cross), tint = MaterialTheme.colorScheme.onError, modifier = Modifier.size(16.dp)) }
        }
        Spacer(Modifier.height(4.dp))
        com.bisc.freiraum.ui.FitText(
            label, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Clip,
            textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun wiggleAngle(): androidx.compose.runtime.State<Float> =
    androidx.compose.animation.core.rememberInfiniteTransition(label = "wiggle").animateFloat(
        initialValue = -1.6f, targetValue = 1.6f,
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(androidx.compose.animation.core.tween(130), androidx.compose.animation.core.RepeatMode.Reverse),
        label = "wiggleAngle"
    )

/** The loop symbol that opens the two directions of endless paging. Its circle says what is on:
 *  none without, yellow for one direction, green for both. */
@Composable
private fun EndlessControl(endlessX: Boolean, endlessY: Boolean, onX: (Boolean) -> Unit, onY: (Boolean) -> Unit) {
    var open by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    val count = (if (endlessX) 1 else 0) + (if (endlessY) 1 else 0)
    val circle = when (count) { 0 -> Color.Transparent; 1 -> TIP_YELLOW; else -> STATE_GREEN }
    val state = stringResource(
        when {
            count == 2 -> R.string.pages_endless_both
            endlessX -> R.string.pages_endless_horizontal
            endlessY -> R.string.pages_endless_vertical
            else -> R.string.pages_endless_off
        }
    )
    androidx.compose.material3.IconButton(
        onClick = { open = !open },
        modifier = Modifier.semantics { stateDescription = state }
    ) {
        Box(Modifier.size(36.dp).clip(CircleShape).background(circle), contentAlignment = Alignment.Center) {
            Icon(
                Icons.Filled.AllInclusive,
                contentDescription = stringResource(R.string.pages_endless),
                tint = if (count == 0) MaterialTheme.colorScheme.onSurfaceVariant else Color.Black,
                modifier = Modifier.size(22.dp)
            )
        }
    }
    androidx.compose.animation.AnimatedVisibility(
        visible = open,
        enter = androidx.compose.animation.expandHorizontally() + androidx.compose.animation.fadeIn(),
        exit = androidx.compose.animation.shrinkHorizontally() + androidx.compose.animation.fadeOut()
    ) {
        Row {
            androidx.compose.material3.FilledIconToggleButton(checked = endlessX, onCheckedChange = onX) {
                Icon(Icons.Filled.SwapHoriz, contentDescription = stringResource(R.string.pages_endless_horizontal), modifier = Modifier.size(20.dp))
            }
            androidx.compose.material3.FilledIconToggleButton(checked = endlessY, onCheckedChange = onY) {
                Icon(Icons.Filled.SwapVert, contentDescription = stringResource(R.string.pages_endless_vertical), modifier = Modifier.size(20.dp))
            }
        }
    }
}

/** Endless paging joins the ends here. */
@Composable
private fun LoopBadge(modifier: Modifier) {
    Box(
        modifier.size(BADGE).clip(CircleShape).background(MaterialTheme.colorScheme.primary),
        contentAlignment = Alignment.Center
    ) { Icon(Icons.Filled.AllInclusive, contentDescription = stringResource(R.string.pages_endless), tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(14.dp)) }
}

@Composable
private fun AddCell(modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier.size(CELL_W, SCREEN_H).clip(RoundedCornerShape(14.dp))
            .border(1.5.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) { Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.settings_pages_add), tint = MaterialTheme.colorScheme.onSurfaceVariant) }
}

@Composable
private fun DropCell(modifier: Modifier, label: String? = null, onClick: (() -> Unit)? = null) {
    Box(
        modifier.size(CELL_W, SCREEN_H).clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.18f))
            .border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(14.dp))
            .then(if (onClick != null) Modifier.clickable(onClickLabel = label, onClick = onClick).semantics { contentDescription = label ?: "" } else Modifier),
        contentAlignment = Alignment.Center
    ) {
        if (onClick != null) Icon(Icons.Filled.Add, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
    }
}

/** What goes on a free place: a new Widgets page, a Widgets page that has no place, or one of the
 *  single pages. The one way onto the cross. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddPageSheet(
    pages: List<LauncherPage>,
    onMap: (LauncherPage) -> Boolean,
    onPickWidgets: () -> Unit,
    onPickPage: (LauncherPage) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), onDismissRequest = onDismiss) {
        Column(Modifier.fillMaxWidth().padding(bottom = 24.dp)) {
            SettingsPreferenceGroup(fold = false) {
                KindRow(PageIconGlyph.forPageKind(LauncherPageKind.ROWS), stringResource(R.string.pages_kind_widgets), null, true, onPickWidgets)
                listOf(LauncherPageKind.APP_LIST, LauncherPageKind.APP_GRID, LauncherPageKind.CATEGORIES).forEach { kind ->
                    val page = pages.find { it.kind == kind } ?: return@forEach
                    val placed = onMap(page)
                    KindRow(
                        PageIconGlyph.forPageKind(kind), pageLabel(page, pages),
                        if (placed) stringResource(R.string.pages_on_map_already) else null,
                        !placed
                    ) { onPickPage(page) }
                }
            }
            // Widgets pages that lost their place keep their widgets and can come back.
            val loose = pages.filter { it.kind == LauncherPageKind.ROWS && !it.isHome && !onMap(it) }
            if (loose.isNotEmpty()) SettingsPreferenceGroup(title = stringResource(R.string.pages_add_existing), fold = false) {
                loose.forEach { page ->
                    KindRow(PageIconGlyph.forPageKind(LauncherPageKind.ROWS), pageLabel(page, pages), null, true) { onPickPage(page) }
                }
            }
        }
    }
}

@Composable
private fun KindRow(glyph: PageIconGlyph, title: String, summary: String?, enabled: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().alpha(if (enabled) 1f else 0.45f).clickable(enabled = enabled, onClick = onClick).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Box(
            Modifier.size(40.dp).clip(RoundedCornerShape(11.dp)).background(com.bisc.freiraum.ui.home.dock.pageDefaultColor(null, glyph)),
            contentAlignment = Alignment.Center
        ) { PageIconGlyphImage(glyph = glyph, tint = Color.White, modifier = Modifier.size(22.dp)) }
        Column {
            Text(title, style = MaterialTheme.typography.titleMedium)
            if (summary != null) Text(summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
