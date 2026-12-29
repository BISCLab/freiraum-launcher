package com.bisc.freiraum.ui.home

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollDispatcher
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.Velocity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt

/** A fling faster than this, in px/s, goes on to the next card whatever the distance. */
private const val FLING_THRESHOLD = 400f

/** Let go slowly, a card pulled this far goes on; less and it slides back. */
private const val PULL_THRESHOLD = 0.2f

/**
 * Where a row of cards is: [position] is the card in view, fractional while they move. Built like
 * [PageMapState]: the slide into place runs in the page's own scope, so nothing inside a card can
 * end it half way.
 */
@Stable
class CardSlideState(start: Int) {
    var position by mutableFloatStateOf(start.toFloat())
        private set

    /** The card they came to rest on; changes only once a slide is over. */
    var rest by mutableIntStateOf(start)
        private set

    private var last = 0
    private var target = start
    private var job: Job? = null
    internal var sizePx = 0f

    /** The swipe going on: where it began and the card it began on. */
    internal var swiping = false
        private set
    private var from = 0f
    private var base = 0

    internal fun setCount(count: Int) {
        last = (count - 1).coerceAtLeast(0)
        if (target > last || rest > last) snapTo(last)
    }

    private fun stop() { job?.cancel(); job = null }

    private fun begin() {
        stop()
        swiping = true
        from = position
        // Swiped again while still sliding: it counts from the card they were on the way to.
        base = if (abs(target - position) <= 1f) target else position.roundToInt()
    }

    /** Moves by [delta] px along the finger, at most one card per swipe; returns what it used. Only
     *  past the first or last card something is left over. */
    internal fun dragBy(delta: Float): Float {
        if (sizePx <= 0f || delta == 0f) return 0f
        val wanted = position - delta / sizePx
        if (!swiping) {
            if (wanted < 0f && position <= 0f || wanted > last && position >= last) return 0f
            begin()
        }
        val next = wanted.coerceIn((base - 1).coerceAtLeast(0).toFloat(), (base + 1).coerceAtMost(last).toFloat())
        val used = (position - next) * sizePx
        position = next
        val atEnd = next <= 0f && delta > 0f || next >= last && delta < 0f
        return if (atEnd && abs(delta - used) > 0.5f) used else delta
    }

    /** Ends a swipe: on to the next card or back, never in between. */
    internal fun settle(scope: CoroutineScope, velocityPx: Float) {
        if (!swiping) return
        swiping = false
        val moved = position - from
        val pulled = position - base
        val to = when {
            velocityPx < -FLING_THRESHOLD -> if (moved > 0f) base + 1 else base
            velocityPx > FLING_THRESHOLD -> if (moved < 0f) base - 1 else base
            pulled > PULL_THRESHOLD -> base + 1
            pulled < -PULL_THRESHOLD -> base - 1
            else -> base
        }
        slideTo(scope, to, if (sizePx > 0f) -velocityPx / sizePx else 0f)
    }

    /** Slides to the nearest card when they stand between two with nothing moving them. */
    internal fun settleIfLeft(scope: CoroutineScope) {
        if (job?.isActive == true) return
        if (swiping) settle(scope, 0f) else if (position != rest.toFloat()) slideTo(scope, position.roundToInt())
    }

    fun slideTo(scope: CoroutineScope, card: Int, velocity: Float = 0f) {
        stop()
        swiping = false
        target = card.coerceIn(0, last)
        val to = target
        job = scope.launch {
            // Down to half a pixel, so there is no jump over the last bit.
            val threshold = if (sizePx > 0f) 0.5f / sizePx else 0.001f
            animate(position, to.toFloat(), velocity, spring(dampingRatio = 1f, stiffness = Spring.StiffnessMediumLow, visibilityThreshold = threshold)) { value, _ ->
                position = value.coerceIn(0f, last.toFloat())
            }
            position = to.toFloat()
            rest = to
        }
    }

    /** Follows a finger that points at a place directly (the category bar). */
    fun follow(to: Float) {
        stop()
        swiping = false
        position = to.coerceIn(0f, last.toFloat())
        target = position.roundToInt()
    }

    /** Shows [card] at once. */
    fun snapTo(card: Int) {
        stop()
        swiping = false
        target = card.coerceIn(0, last)
        position = target.toFloat()
        rest = target
    }
}

/** What a swipe inside a card leaves over moves the cards; a swipe that scrolled the card itself
 *  stops at its end, unless [goesOn]. What the cards leave over goes on to the page map. */
private class CardSlideConnection(
    private val state: CardSlideState,
    private val scope: CoroutineScope,
    private val vertical: Boolean,
    private val sign: Float,
    private val goesOn: () -> Boolean
) : NestedScrollConnection {
    private var scrolled = false

    private fun along(o: Offset) = (if (vertical) o.y else o.x) * sign
    private fun used(px: Float) = if (vertical) Offset(0f, px * sign) else Offset(px * sign, 0f)

    // Once the cards move, the whole swipe is theirs, also on the way back.
    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset =
        if (source == NestedScrollSource.UserInput && state.swiping) used(state.dragBy(along(available))) else Offset.Zero

    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
        if (source != NestedScrollSource.UserInput) return Offset.Zero
        if (along(consumed) != 0f && !state.swiping) scrolled = true
        if (scrolled && !goesOn()) return Offset.Zero
        return used(state.dragBy(along(available)))
    }

    // Before the card could fling: the slide starts at once and belongs to the page.
    override suspend fun onPreFling(available: Velocity): Velocity {
        scrolled = false
        if (!state.swiping) return Velocity.Zero
        state.settle(scope, (if (vertical) available.y else available.x) * sign)
        return available
    }
}

/**
 * [count] cards one after the other, up and down or sideways, each as large as this. Only their
 * layers move, so nothing is measured or built again while they slide. They leave at the edge of
 * this box: give it the room to the screen's edge and keep the margins inside [card].
 */
@Composable
internal fun CardSlide(
    state: CardSlideState,
    count: Int,
    vertical: Boolean,
    goesOnAtEnd: Boolean,
    cardKey: (Int) -> Any,
    modifier: Modifier = Modifier,
    card: @Composable (Int) -> Unit
) {
    state.setCount(count)
    val scope = rememberCoroutineScope()
    val sign = if (!vertical && LocalLayoutDirection.current == LayoutDirection.Rtl) -1f else 1f
    val goesOn by androidx.compose.runtime.rememberUpdatedState(goesOnAtEnd)
    val dispatcher = remember(vertical) { NestedScrollDispatcher() }
    val connection = remember(state, vertical, sign) { CardSlideConnection(state, scope, vertical, sign) { goesOn } }
    // The neighbors wait until the page has opened, then stay ready for the next swipe.
    var neighbors by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { kotlinx.coroutines.delay(400); neighbors = true }
    val shown by remember(state, count) {
        derivedStateOf {
            val moving = listOf(floor(state.position).toInt(), ceil(state.position).toInt())
            val around = if (neighbors) listOf(state.rest - 1, state.rest, state.rest + 1) else listOf(state.rest)
            (moving + around).filter { it in 0 until count }.distinct().sorted()
        }
    }
    Box(
        modifier
            .onSizeChanged { state.sizePx = (if (vertical) it.height else it.width).toFloat() }
            // Whatever took the swipe away: with all fingers up the cards never stay between two.
            .pointerInput(state) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    do { val event = awaitPointerEvent(PointerEventPass.Final) } while (event.changes.any { it.pressed })
                    scope.launch {
                        repeat(2) { withFrameNanos {} }
                        state.settleIfLeft(scope)
                    }
                }
            }
            .nestedScroll(connection, dispatcher)
            .draggable(
                rememberDraggableState { delta ->
                    fun offset(px: Float) = if (vertical) Offset(0f, px) else Offset(px, 0f)
                    fun along(o: Offset) = if (vertical) o.y else o.x
                    // The page map first, once it moves; then the cards; the rest to the map again.
                    val left = delta - along(dispatcher.dispatchPreScroll(offset(delta), NestedScrollSource.UserInput))
                    val used = state.dragBy(left * sign) * sign
                    dispatcher.dispatchPostScroll(offset(used), offset(left - used), NestedScrollSource.UserInput)
                },
                if (vertical) Orientation.Vertical else Orientation.Horizontal,
                onDragStopped = { v ->
                    val velocity = if (vertical) Velocity(0f, v) else Velocity(v, 0f)
                    state.settle(scope, v * sign)
                    dispatcher.dispatchPreFling(velocity)
                    dispatcher.dispatchPostFling(velocity, Velocity.Zero)
                }
            )
            // Cut only the way they move, so the shadows at their sides stay whole.
            .drawWithContent {
                val room = 200f * density
                if (vertical) clipRect(-room, 0f, size.width + room, size.height) { this@drawWithContent.drawContent() }
                else clipRect(0f, -room, size.width, size.height + room) { this@drawWithContent.drawContent() }
            }
    ) {
        shown.forEach { index ->
            key(cardKey(index)) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val away = index - state.position
                            if (vertical) translationY = away * size.height else translationX = away * size.width * sign
                            alpha = if (abs(away) >= 1f) 0f else 1f
                        }
                        // A screen reader finds only the card in view.
                        .then(if (index != state.rest) Modifier.clearAndSetSemantics {} else Modifier)
                ) { card(index) }
            }
        }
    }
}
