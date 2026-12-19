package com.bisc.flauncher.ui.settings

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.bisc.flauncher.R
import com.bisc.flauncher.data.model.LauncherPage
import com.bisc.flauncher.data.model.LauncherPageKind
import com.bisc.flauncher.data.model.MapSpot
import com.bisc.flauncher.ui.home.HomeViewModel
import com.bisc.flauncher.ui.home.dock.PageIconGlyph
import com.bisc.flauncher.ui.home.dock.PageIconGlyphImage
import com.bisc.flauncher.ui.marqueeWhenCut
import com.bisc.flauncher.ui.pageLabel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private val CELL_W = 64.dp
private val SCREEN_H = 92.dp
private val CELL_H = 112.dp
private val GAP = 12.dp

/** A page lifted off the map or the shelf, and where the finger is, in window coordinates. */
private data class MapDrag(val page: LauncherPage, val pointer: Offset, val moved: Float)

/**
 * The pages laid out as they lie around Home, with the shelf below for pages that have no place.
 * Tap a page to set it up; hold it to move it to another place or onto the shelf, or to make it the
 * start. A "+" next to a page adds one there.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PageMapEditor(home: HomeViewModel, onOpenPage: (LauncherPage) -> Unit) {
    val map by home.pageMap.collectAsState()
    val allPages by home.allPages.collectAsState()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    val slop = LocalViewConfiguration.current.touchSlop
    var drag by remember { mutableStateOf<MapDrag?>(null) }
    var editorCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var viewportCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var gridCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var shelfCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var menuFor by remember { mutableStateOf<Long?>(null) }
    var addingAt by remember { mutableStateOf<MapSpot?>(null) }

    val (min, max) = map.bounds()
    // One free ring around the pages, for the "+" places.
    val originX = min.x - 1
    val originY = min.y - 1
    val cols = max.x - min.x + 3
    val rows = max.y - min.y + 3
    val open = map.openSpots()
    val stepX = with(density) { (CELL_W + GAP).toPx() }
    val stepY = with(density) { (CELL_H + GAP).toPx() }
    val shelf = map.shelf.filter { it.kind != LauncherPageKind.SEARCH }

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
    fun overShelf(root: Offset) = shelfCoords?.takeIf { it.isAttached }?.boundsInWindow()?.contains(root) == true
    val target = drag?.let { d -> spotAt(d.pointer)?.takeIf { map.canPlace(it, d.page.id) } }
    val shelfTargeted = drag?.let { d -> map.spotOf(d.page.id) != null && !d.page.isHome && overShelf(d.pointer) } == true

    fun drop(d: MapDrag) {
        val spot = spotAt(d.pointer)
        when {
            overShelf(d.pointer) && map.spotOf(d.page.id) != null -> scope.launch {
                val gone = home.unplacePage(d.page.id)
                if (gone > 1) Toast.makeText(context, context.resources.getQuantityString(R.plurals.pages_cut_off, gone - 1, gone - 1), Toast.LENGTH_SHORT).show()
            }
            spot != null && map.canPlace(spot, d.page.id) -> home.placePage(d.page.id, spot)
        }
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

    fun Modifier.liftable(page: LauncherPage, coords: () -> LayoutCoordinates?): Modifier = pointerInput(page.id) {
        detectDragGesturesAfterLongPress(
            onDragStart = { pos ->
                val c = coords()?.takeIf { it.isAttached } ?: return@detectDragGesturesAfterLongPress
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                drag = MapDrag(page, c.localToWindow(pos), 0f)
            },
            onDrag = { change, amount ->
                change.consume()
                drag = drag?.let { it.copy(pointer = it.pointer + amount, moved = it.moved + amount.getDistance()) }
            },
            onDragEnd = {
                val d = drag
                drag = null
                if (d != null) { if (d.moved < slop) menuFor = page.id else drop(d) }
            },
            onDragCancel = { drag = null }
        )
    }

    Box(Modifier.fillMaxWidth().onGloballyPositioned { editorCoords = it }) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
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
                    vScroll.scrollTo((homeY - with(density) { 420.dp.toPx() } / 2).roundToInt().coerceAtLeast(0))
                }
                Box(
                    Modifier
                        .heightIn(max = 420.dp)
                        .onGloballyPositioned { viewportCoords = it }
                        .verticalScroll(vScroll, enabled = drag == null)
                        .horizontalScroll(hScroll, enabled = drag == null)
                        .padding(horizontal = sidePad, vertical = 16.dp)
                ) {
                    Box(Modifier.size(gridW, gridH).onGloballyPositioned { gridCoords = it }) {
                        for (r in 0 until rows) for (c in 0 until cols) {
                            val spot = MapSpot(originX + c, originY + r)
                            val page = map.pageAt(spot)
                            val cellOffset = Modifier.offset((CELL_W + GAP) * c, (CELL_H + GAP) * r)
                            when {
                                page != null -> {
                                    var tileCoords by remember(page.id) { mutableStateOf<LayoutCoordinates?>(null) }
                                    Box(cellOffset.onGloballyPositioned { tileCoords = it }) {
                                        MapTile(
                                            page, pageLabel(page, allPages),
                                            modifier = Modifier
                                                .alpha(if (drag?.page?.id == page.id) 0.3f else 1f)
                                                .then(if (page.isHome) Modifier else Modifier.liftable(page) { tileCoords })
                                                .clickable { onOpenPage(page) }
                                        )
                                        PageMenu(page, expanded = menuFor == page.id, onDismiss = { menuFor = null }, onSetHome = { menuFor = null; home.setHomePage(page.id) }, onShelve = {
                                            menuFor = null
                                            scope.launch {
                                                val gone = home.unplacePage(page.id)
                                                if (gone > 1) Toast.makeText(context, context.resources.getQuantityString(R.plurals.pages_cut_off, gone - 1, gone - 1), Toast.LENGTH_SHORT).show()
                                            }
                                        })
                                    }
                                }
                                spot == target -> DropCell(cellOffset)
                                spot in open && drag == null -> AddCell(cellOffset) { addingAt = spot }
                            }
                        }
                    }
                }
            }

            // The shelf: pages without a place, reached by gesture, Dock or link.
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(if (shelfTargeted) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainer)
                    .onGloballyPositioned { shelfCoords = it }
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(stringResource(R.string.pages_shelf), style = MaterialTheme.typography.titleSmall)
                if (shelf.isEmpty()) {
                    Text(
                        stringResource(R.string.pages_shelf_empty),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else FlowRow(horizontalArrangement = Arrangement.spacedBy(GAP), verticalArrangement = Arrangement.spacedBy(GAP)) {
                    shelf.forEach { page ->
                        var tileCoords by remember(page.id) { mutableStateOf<LayoutCoordinates?>(null) }
                        MapTile(
                            page, pageLabel(page, allPages),
                            modifier = Modifier
                                .onGloballyPositioned { tileCoords = it }
                                .alpha(if (drag?.page?.id == page.id) 0.3f else 1f)
                                .liftable(page) { tileCoords }
                                .clickable { onOpenPage(page) }
                        )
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
            spot = spot,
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
}

/** A page as a small screen: its symbol on its color, Home with a house, its name below. */
@Composable
private fun MapTile(page: LauncherPage, label: String, modifier: Modifier = Modifier) {
    val glyph = page.iconGlyph?.let { runCatching { PageIconGlyph.valueOf(it) }.getOrNull() } ?: PageIconGlyph.forPageKind(page.kind)
    val bg = page.iconBackgroundColor?.let { Color(it) } ?: com.bisc.flauncher.ui.home.dock.pageDefaultColor(page, glyph)
    val tint = page.iconColor?.let { Color(it) } ?: Color.White
    Column(modifier.width(CELL_W), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.size(CELL_W, SCREEN_H).clip(RoundedCornerShape(14.dp)).background(bg),
            contentAlignment = Alignment.Center
        ) {
            PageIconGlyphImage(glyph = glyph, tint = tint, modifier = Modifier.size(26.dp))
            if (page.isHome) Box(
                Modifier.align(Alignment.TopStart).padding(5.dp).size(20.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surface),
                contentAlignment = Alignment.Center
            ) { Icon(Icons.Filled.Home, contentDescription = stringResource(R.string.pages_start_badge), tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(13.dp)) }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            label, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Clip,
            textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().marqueeWhenCut()
        )
    }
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
private fun DropCell(modifier: Modifier) {
    Box(
        modifier.size(CELL_W, SCREEN_H).clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.18f))
            .border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(14.dp))
    )
}

/** Held without moving: what else can be done with the page. */
@Composable
private fun PageMenu(page: LauncherPage, expanded: Boolean, onDismiss: () -> Unit, onSetHome: () -> Unit, onShelve: () -> Unit) {
    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
        if (page.kind == LauncherPageKind.ROWS) DropdownMenuItem(
            text = { Text(stringResource(R.string.pages_set_start)) },
            leadingIcon = { Icon(Icons.Filled.Home, contentDescription = null) },
            onClick = onSetHome
        )
        DropdownMenuItem(text = { Text(stringResource(R.string.pages_to_shelf)) }, onClick = onShelve)
    }
}

/** What goes on a free place: a new Widgets page, or one of the single pages from the shelf. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddPageSheet(
    spot: MapSpot,
    pages: List<LauncherPage>,
    onMap: (LauncherPage) -> Boolean,
    onPickWidgets: () -> Unit,
    onPickPage: (LauncherPage) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), onDismissRequest = onDismiss) {
        Column(Modifier.fillMaxWidth().padding(bottom = 24.dp)) {
            SettingsPreferenceGroup(title = stringResource(R.string.pages_add_title), fold = false) {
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
            Modifier.size(40.dp).clip(RoundedCornerShape(11.dp)).background(com.bisc.flauncher.ui.home.dock.pageDefaultColor(null, glyph)),
            contentAlignment = Alignment.Center
        ) { PageIconGlyphImage(glyph = glyph, tint = Color.White, modifier = Modifier.size(22.dp)) }
        Column {
            Text(title, style = MaterialTheme.typography.titleMedium)
            if (summary != null) Text(summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
