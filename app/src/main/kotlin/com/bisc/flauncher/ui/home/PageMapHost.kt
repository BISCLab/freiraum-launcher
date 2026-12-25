package com.bisc.flauncher.ui.home

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.Velocity
import com.bisc.flauncher.data.model.LauncherPage
import com.bisc.flauncher.data.model.MapDirection
import com.bisc.flauncher.data.model.PageMap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt

/** A fling faster than this, in px/s, goes on to the next page whatever the distance. */
private const val MAP_FLING_THRESHOLD = 400f

/**
 * Where the home screen is on the page map: the page shown, and how far a swipe or a jump has
 * moved towards its neighbor. [offset] runs from -1 to 1 along one axis at a time; above 0 the view
 * moves towards the page on the right (or below), under 0 towards the left (or above).
 */
@Stable
class PageMapState {
    /** Set where drawn, before anything reads it. */
    var map: PageMap = PageMap(emptyList())
    var endlessX = false
    var endlessY = false

    private var shownId by mutableLongStateOf(-1L)
    var offset by mutableFloatStateOf(0f)
        private set
    var horizontal by mutableStateOf(true)
        private set

    /** A page set next to the current one for a jump, where it is not a neighbor. */
    private var transit by mutableStateOf<Pair<Long, MapDirection>?>(null)
    private var settleJob: Job? = null
    internal var widthPx = 0f
    internal var heightPx = 0f

    /** The page shown, Home while nothing else is or the shown page left the map. */
    val currentId: Long get() = shownId.takeIf { map.spotOf(it) != null } ?: map.home?.id ?: -1L
    val current: LauncherPage? get() = map.spotOf(currentId)?.let(map::pageAt)

    fun neighbor(direction: MapDirection): LauncherPage? {
        transit?.let { (id, dir) -> if (dir == direction) return byId(id) }
        return map.neighbor(currentId, direction, if (direction.horizontal) endlessX else endlessY)
    }

    private fun byId(id: Long): LauncherPage? = map.spotOf(id)?.let(map::pageAt)
    private fun forward() = if (horizontal) MapDirection.RIGHT else MapDirection.DOWN
    private fun back() = if (horizontal) MapDirection.LEFT else MapDirection.UP

    /** Whether there is anywhere to go along an axis. */
    fun canMove(horizontalAxis: Boolean): Boolean =
        if (horizontalAxis) neighbor(MapDirection.LEFT) != null || neighbor(MapDirection.RIGHT) != null
        else neighbor(MapDirection.UP) != null || neighbor(MapDirection.DOWN) != null

    /** The pages in reach, each with where it lies from the current one; each page only once. */
    fun placements(forwardActive: Boolean): List<Triple<LauncherPage, Int, Int>> {
        val page = current ?: return emptyList()
        val order = buildList {
            val (f, b) = if (forwardActive) forward() to back() else back() to forward()
            add(f); add(b)
            MapDirection.entries.filter { it != f && it != b }.forEach(::add)
        }
        val used = mutableSetOf(page.id)
        val out = mutableListOf(Triple(page, 0, 0))
        order.forEach { d -> neighbor(d)?.takeIf { used.add(it.id) }?.let { out += Triple(it, d.dx, d.dy) } }
        return out
    }

    /** Lower page, upper page and how far between, for the background behind the pages. */
    fun between(): Triple<Long, Long?, Float> {
        val o = offset
        return when {
            o > 0f -> Triple(currentId, neighbor(forward())?.id, o)
            o < 0f -> neighbor(back())?.let { Triple(it.id, currentId, 1f + o) } ?: Triple(currentId, null, 0f)
            else -> Triple(currentId, null, 0f)
        }
    }

    fun stop() { settleJob?.cancel(); settleJob = null }

    fun dragBy(deltaPx: Float, horizontalAxis: Boolean) {
        stop()
        if (offset == 0f) { horizontal = horizontalAxis; transit = null }
        if (horizontal != horizontalAxis) return
        val size = if (horizontal) widthPx else heightPx
        if (size <= 0f) return
        var next = offset - deltaPx / size
        if (neighbor(forward()) == null) next = minOf(next, 0f)
        if (neighbor(back()) == null) next = maxOf(next, 0f)
        offset = next.coerceIn(-1f, 1f)
    }

    /** Ends a swipe: on to the page it leans towards, or back. [velocityPx] along the axis, finger's way. */
    fun settle(scope: CoroutineScope, velocityPx: Float) {
        val o = offset
        if (o == 0f) return
        var target = when {
            velocityPx < -MAP_FLING_THRESHOLD -> ceil(o)
            velocityPx > MAP_FLING_THRESHOLD -> floor(o)
            else -> o.roundToInt().toFloat()
        }
        if (target > 0f && neighbor(forward()) == null || target < 0f && neighbor(back()) == null) target = 0f
        val size = if (horizontal) widthPx else heightPx
        animateTo(scope, target, if (size > 0f) -velocityPx / size else 0f)
    }

    /** Moves to [pageId] on the map: a slide from the side it lies on. False when it is not on the map. */
    fun goTo(scope: CoroutineScope, pageId: Long): Boolean {
        if (map.spotOf(pageId) == null) return false
        if (pageId == currentId && offset == 0f) return true
        stop()
        if (offset != 0f) commit(0f)
        val direct = MapDirection.entries.firstOrNull { map.neighbor(currentId, it, if (it.horizontal) endlessX else endlessY)?.id == pageId }
        val direction = direct ?: run {
            val from = map.spotOf(currentId) ?: return false
            val to = map.spotOf(pageId) ?: return false
            val dx = to.x - from.x
            val dy = to.y - from.y
            if (abs(dx) >= abs(dy)) (if (dx > 0) MapDirection.RIGHT else MapDirection.LEFT)
            else (if (dy > 0) MapDirection.DOWN else MapDirection.UP)
        }
        horizontal = direction.horizontal
        if (direct == null) transit = pageId to direction
        animateTo(scope, if (direction == MapDirection.RIGHT || direction == MapDirection.DOWN) 1f else -1f, 0f)
        return true
    }

    /** Shows [pageId] at once, without a slide. */
    fun snapTo(pageId: Long) {
        stop()
        shownId = pageId
        offset = 0f
        transit = null
    }

    private fun animateTo(scope: CoroutineScope, target: Float, velocity: Float) {
        settleJob = scope.launch {
            // Down to half a pixel: the default stops a hundredth of the page short, and the jump
            // over the rest shows as a jolt at the very end.
            val size = if (horizontal) widthPx else heightPx
            val threshold = if (size > 0f) 0.5f / size else 0.001f
            animate(offset, target, velocity, spring(dampingRatio = 1f, stiffness = Spring.StiffnessMediumLow, visibilityThreshold = threshold)) { value, _ -> offset = value }
            commit(target)
        }
    }

    // In one go, so no frame shows the new page still pushed aside.
    private fun commit(target: Float) {
        val next = when {
            target > 0f -> neighbor(forward())
            target < 0f -> neighbor(back())
            else -> null
        }
        if (next != null) shownId = next.id
        offset = 0f
        transit = null
    }
}

/**
 * The pages laid out on the map, the current one in view and its neighbors next to it, each page
 * composed once and kept while it stays in reach. A swipe on empty ground moves the map; a swipe
 * inside something that scrolls moves it first and goes on to the map only when it starts at its
 * end (or, for a page set so, as soon as the end is reached).
 */
@Composable
fun PageMapHost(
    state: PageMapState,
    depth: Float,
    modifier: Modifier = Modifier,
    content: @Composable (LauncherPage) -> Unit
) {
    val scope = rememberCoroutineScope()
    val forwardActive by remember(state) { derivedStateOf { state.offset >= 0f } }
    val edge = remember(state) { MapEdgeConnection(state, scope) }
    Box(
        modifier = modifier
            .onSizeChanged { state.widthPx = it.width.toFloat(); state.heightPx = it.height.toFloat() }
            .nestedScroll(edge)
            .draggable(
                rememberDraggableState { state.dragBy(it, true) },
                Orientation.Horizontal,
                enabled = state.canMove(true),
                onDragStarted = { state.stop() },
                onDragStopped = { v -> state.settle(scope, v) }
            )
            .draggable(
                rememberDraggableState { state.dragBy(it, false) },
                Orientation.Vertical,
                enabled = state.canMove(false),
                onDragStarted = { state.stop() },
                onDragStopped = { v -> state.settle(scope, v) }
            )
    ) {
        state.placements(forwardActive).forEach { (page, rx, ry) ->
            key(page.id) {
                Box(
                    Modifier.fillMaxSize().graphicsLayer {
                        val ox = if (state.horizontal) state.offset else 0f
                        val oy = if (state.horizontal) 0f else state.offset
                        translationX = (rx - ox) * size.width
                        translationY = (ry - oy) * size.height
                        if (depth > 0f) {
                            val s = 1f - depth * (abs(rx - ox) + abs(ry - oy)).coerceAtMost(1f)
                            scaleX = s
                            scaleY = s
                        }
                    }
                ) { content(page) }
            }
        }
    }
}

/** Swipes that start inside something scrolling: what it leaves over goes to the map, but only when
 *  it had nothing to scroll from the start, unless the page goes on at once at its end. */
private class MapEdgeConnection(private val state: PageMapState, private val scope: CoroutineScope) : NestedScrollConnection {
    private var innerMoved = false
    private var driving: Boolean? = null

    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
        val axis = driving ?: return Offset.Zero
        state.dragBy(if (axis) available.x else available.y, axis)
        return if (axis) Offset(available.x, 0f) else Offset(0f, available.y)
    }

    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
        if (source != NestedScrollSource.UserInput || driving != null) return Offset.Zero
        if (consumed != Offset.Zero) innerMoved = true
        if (innerMoved && state.current?.edgeImmediate != true) return Offset.Zero
        val axis = when {
            available.x != 0f && state.canMove(true) -> true
            available.y != 0f && state.canMove(false) -> false
            else -> return Offset.Zero
        }
        driving = axis
        state.dragBy(if (axis) available.x else available.y, axis)
        return if (axis) Offset(available.x, 0f) else Offset(0f, available.y)
    }

    override suspend fun onPreFling(available: Velocity): Velocity {
        val axis = driving ?: return Velocity.Zero
        state.settle(scope, if (axis) available.x else available.y)
        return available
    }

    override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
        innerMoved = false
        driving = null
        return Velocity.Zero
    }
}
