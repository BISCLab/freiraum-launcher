package com.bisc.flauncher.ui.home

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlin.math.abs

/**
 * Recognizes the four rebindable [com.bisc.flauncher.data.model.HomeGesture]s directly on the home
 * screen background.
 *
 * Reads raw pointer moves directly rather than nested-scroll leftovers: pages don't scroll, so there
 * is no scrollable descendant that would drive a nested-scroll dispatch.
 *
 * Uses [PointerEventPass.Main], not [PointerEventPass.Final]. Pointer passes for one event run
 * Initial (root → leaf), then Main (leaf → root), then Final (root → leaf) again. This modifier sits on
 * a page's content Box, which is a *descendant* of [HorizontalPager] but an *ancestor* of any widget on
 * that page. Reading at Main means: any widget's own scrollable - deeper in the tree - already had its
 * Main-pass turn and could've consumed the event before this code runs, so a real widget scroll still
 * wins outright; but the pager itself - further up the tree - hasn't had its Main-pass turn *yet*, so
 * this gets first claim on a clearly-vertical drag instead of the pager's own ~8dp horizontal-only touch
 * slop grabbing it first regardless of how much more vertical the motion actually was. Final was tried
 * first specifically to be conservative about not competing with widgets, but it runs after the pager's
 * own Main-pass claim too, so it could only ever react to drags the pager never wanted in the first
 * place - which is exactly why a mostly-vertical swipe kept losing to the pager as a page-swipe.
 */
@Composable
fun Modifier.detectHomeGestures(
    onLongPress: () -> Unit,
    onDoubleTap: () -> Unit,
    /** A plain tap on the empty background (only for feedback, it triggers nothing). */
    onTap: (() -> Unit)? = null,
    /** A one-finger swipe this detector took (see [claims]), with where it started, 0..1 of the area. */
    onSwipe: (com.bisc.flauncher.data.model.SwipeDirection, androidx.compose.ui.geometry.Offset) -> Unit,
    /** Two fingers together up or down, and two fingers drawn together. */
    onTwoFingerSwipeUp: () -> Unit = {},
    onTwoFingerSwipeDown: () -> Unit = {},
    onPinchIn: () -> Unit = {},
    // Excludes a strip at the top/bottom edge from triggering onSwipeDown/onSwipeUp when the drag
    // *starts* inside it, so Android's own edge gestures (status bar reveal when we've hidden it;
    // the gesture-nav task switcher) stay reachable even though this detector otherwise covers the
    // whole home content area. 0 (the default) means no exclusion.
    topSafeZonePx: Float = 0f,
    bottomSafeZonePx: Float = 0f,
    // Touches that start on a hosted app widget belong to it (see claimHomeGestures), so its own
    // scrolling keeps working; no home gesture fires from there.
    exclusion: HomeGestureExclusion? = null,
    /** Whether a swipe that way from that start (0..1 of the area) is this detector's; false leaves
     *  it alone, e.g. to the page map, and fires nothing here. */
    claims: (com.bisc.flauncher.data.model.SwipeDirection, androidx.compose.ui.geometry.Offset) -> Boolean = { d, _ -> !d.horizontal },
    /** Whether a swipe that way from that start leads anywhere at all; a slanted swipe that would go
     *  sideways into nothing counts as up or down when that leads somewhere. */
    leads: (com.bisc.flauncher.data.model.SwipeDirection, androidx.compose.ui.geometry.Offset) -> Boolean = { _, _ -> true }
): Modifier {
    val density = LocalDensity.current
    val thresholdPx = remember(density) { with(density) { 36.dp.toPx() } }
    // pointerInput(key) restarts its coroutine, dropping any swipe in progress, whenever `key`
    // changes. The callbacks are new lambdas on every recomposition of HomeScreen, so they are read
    // through rememberUpdatedState instead of being keys: the detector only restarts when the
    // threshold changes.
    val currentOnSwipe = rememberUpdatedState(onSwipe)
    val currentOnLongPress = rememberUpdatedState(onLongPress)
    val currentOnDoubleTap = rememberUpdatedState(onDoubleTap)
    val currentOnTap = rememberUpdatedState(onTap)
    val currentOnTwoUp = rememberUpdatedState(onTwoFingerSwipeUp)
    val currentOnTwoDown = rememberUpdatedState(onTwoFingerSwipeDown)
    val currentOnPinchIn = rememberUpdatedState(onPinchIn)
    val currentClaims = rememberUpdatedState(claims)
    val currentLeads = rememberUpdatedState(leads)
    return this
        .pointerInput(thresholdPx, topSafeZonePx, bottomSafeZonePx, exclusion) {
            awaitEachGesture {
                // Captured once, from the very first event of the gesture - used only to check
                // whether the drag started inside a safe zone, never updated afterward.
                val firstChange = awaitPointerEvent(PointerEventPass.Main).changes.firstOrNull() ?: return@awaitEachGesture
                if (!firstChange.pressed) return@awaitEachGesture
                if (exclusion != null && exclusion.claimedPointer == firstChange.id) return@awaitEachGesture
                val startY = firstChange.position.y
                val start = androidx.compose.ui.geometry.Offset(
                    firstChange.position.x / size.width.coerceAtLeast(1), startY / size.height.coerceAtLeast(1)
                )
                // Direction lock: the first movement past the touch slop decides the axis. Vertical
                // claims the whole gesture (its moves are consumed, so the page map never moves
                // alongside); horizontal leaves it to the map and fires nothing here. So a
                // diagonal thumb swipe does exactly one thing - never open the Panel *and* change page.
                val slop = viewConfiguration.touchSlop
                var dx = 0f
                var dy = 0f
                var direction: com.bisc.flauncher.data.model.SwipeDirection? = null
                var fired = false
                // Two fingers: where they started, set when the second one lands.
                var twoFingers = false
                var startDistance = 0f
                var startCenterY = 0f
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Main)
                    val pressed = event.changes.filter { it.pressed }
                    if (pressed.size >= 2) {
                        val a = pressed[0].position
                        val b = pressed[1].position
                        val distance = (a - b).getDistance()
                        val centerY = (a.y + b.y) / 2f
                        if (!twoFingers) {
                            // A second finger turns it into a two-finger gesture, unless one already fired.
                            if (fired) break
                            twoFingers = true
                            startDistance = distance
                            startCenterY = centerY
                            continue
                        }
                        pressed.forEach { it.consume() }
                        if (fired) continue
                        val pinch = distance - startDistance
                        val moved = centerY - startCenterY
                        if (pinch <= -thresholdPx && abs(pinch) > abs(moved)) {
                            currentOnPinchIn.value(); fired = true
                        } else if (moved <= -thresholdPx) {
                            currentOnTwoUp.value(); fired = true
                        } else if (moved >= thresholdPx) {
                            currentOnTwoDown.value(); fired = true
                        }
                        continue
                    }
                    // Lifting one of two fingers ends a two-finger gesture; it never turns into a one-finger one.
                    if (twoFingers) {
                        if (pressed.isEmpty()) break
                        pressed.forEach { it.consume() }
                        continue
                    }
                    val change = event.changes.firstOrNull() ?: break
                    if (!change.pressed) break
                    if (direction == null && change.isConsumed) break
                    val delta = change.positionChange()
                    dx += delta.x
                    dy += delta.y
                    if (direction == null) {
                        if (abs(dx) < slop && abs(dy) < slop) continue
                        val upDown = if (dy < 0f) com.bisc.flauncher.data.model.SwipeDirection.UP else com.bisc.flauncher.data.model.SwipeDirection.DOWN
                        val sideways = if (dx < 0f) com.bisc.flauncher.data.model.SwipeDirection.LEFT else com.bisc.flauncher.data.model.SwipeDirection.RIGHT
                        val way = when {
                            abs(dy) > abs(dx) * VERTICAL_DOMINANCE -> upDown
                            // Slanted, and sideways leads nowhere: up or down, if that does something.
                            abs(dy) > abs(dx) * SLANT && !currentLeads.value(sideways, start) && currentLeads.value(upDown, start) -> upDown
                            else -> sideways
                        }
                        if (!currentClaims.value(way, start)) break
                        direction = way
                    }
                    change.consume()
                    if (fired) continue
                    val way = direction ?: continue
                    val moved = when (way) {
                        com.bisc.flauncher.data.model.SwipeDirection.UP -> -dy
                        com.bisc.flauncher.data.model.SwipeDirection.DOWN -> dy
                        com.bisc.flauncher.data.model.SwipeDirection.LEFT -> -dx
                        com.bisc.flauncher.data.model.SwipeDirection.RIGHT -> dx
                    }
                    if (moved >= thresholdPx) {
                        val clear = when (way) {
                            com.bisc.flauncher.data.model.SwipeDirection.UP -> startY < size.height - bottomSafeZonePx
                            com.bisc.flauncher.data.model.SwipeDirection.DOWN -> startY > topSafeZonePx
                            else -> true
                        }
                        if (clear) currentOnSwipe.value(way, start)
                        fired = true
                    }
                }
            }
        }
        .pointerInput(Unit) {
            detectTapGestures(
                onLongPress = { currentOnLongPress.value() },
                onDoubleTap = { currentOnDoubleTap.value() },
                onTap = { currentOnTap.value?.invoke() }
            )
        }
}

/** How much more vertical than horizontal a swipe must start out to count as a vertical gesture. */
private const val VERTICAL_DOMINANCE = 1.2f

/** How steep a mostly sideways swipe must still be to count as up or down when sideways leads nowhere. */
private const val SLANT = 0.45f

/**
 * Which touch an app widget has claimed for itself. A hosted widget is an Android View: it only
 * starts its own scroll after its touch slop - the very moment [detectHomeGestures]' direction lock
 * would claim a vertical drag first - so it marks its touches as its own from the first finger-down.
 */
class HomeGestureExclusion {
    internal var claimedPointer: PointerId? = null
}

val LocalHomeGestureExclusion = staticCompositionLocalOf<HomeGestureExclusion?> { null }

/** Marks every touch starting on this element as its own, so no home gesture fires from it. Reads
 *  the finger-down in the Initial pass, i.e. before [detectHomeGestures] (an ancestor reading the
 *  Main pass) ever sees it. A no-op outside the home screen. */
@Composable
fun Modifier.claimHomeGestures(): Modifier {
    val exclusion = LocalHomeGestureExclusion.current ?: return this
    return pointerInput(exclusion) {
        awaitEachGesture {
            exclusion.claimedPointer = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial).id
        }
    }
}
