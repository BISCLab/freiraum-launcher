package com.bisc.flauncher.ui.home

import com.bisc.flauncher.data.model.DockVisibilityMode
import com.bisc.flauncher.data.model.HomeGesture
import com.bisc.flauncher.data.model.PageRow

/** What takes a home gesture for itself instead of doing what the gesture is set to. */
enum class GestureOwner { MAP, DOCK, PANEL }

/** Who takes [gesture] on page [pageId] with its own [dock] and [panel]: a page next to it on the map,
 *  then a Dock that waits for a swipe up, then the Panel for a swipe down, each only where they are. Null = the gesture does what it is set to. The one rule
 *  for the home screen and every setting. */
fun gestureOwner(
    gesture: HomeGesture, dock: PageRow?, panel: PageRow?, pageId: Long, pagesWithoutDock: Set<Long>, pagesWithoutPanel: Set<Long>,
    map: com.bisc.flauncher.data.model.PageMap? = null, endlessVertical: Boolean = false
): GestureOwner? = when {
    // A page lying that way on the map comes first: swiping up shows the one below, down the one above.
    map != null && gesture == HomeGesture.SWIPE_UP && map.neighbor(pageId, com.bisc.flauncher.data.model.MapDirection.DOWN, endlessVertical) != null -> GestureOwner.MAP
    map != null && gesture == HomeGesture.SWIPE_DOWN && map.neighbor(pageId, com.bisc.flauncher.data.model.MapDirection.UP, endlessVertical) != null -> GestureOwner.MAP
    gesture == HomeGesture.SWIPE_UP && dockOnPage(dock, pageId, pagesWithoutDock) && dock?.dockVisibilityMode == DockVisibilityMode.MANUAL -> GestureOwner.DOCK
    gesture == HomeGesture.SWIPE_DOWN && panelOnPage(panel, pageId, pagesWithoutPanel) -> GestureOwner.PANEL
    else -> null
}

/** Who takes [gesture] across the carousel [pageIds], and whether on every one of them ([everywhere])
 *  or only some, where it does what it is set to on the others. */
data class GestureClaim(val owner: GestureOwner, val everywhere: Boolean)

fun gestureClaim(
    gesture: HomeGesture, rowsByPage: Map<Long, List<PageRow>>, pageIds: List<Long>, pagesWithoutDock: Set<Long>, pagesWithoutPanel: Set<Long>,
    map: com.bisc.flauncher.data.model.PageMap? = null, endlessVertical: Boolean = false
): GestureClaim? {
    val owners = pageIds.map { gestureOwner(gesture, dockOf(rowsByPage, it), panelOf(rowsByPage, it), it, pagesWithoutDock, pagesWithoutPanel, map, endlessVertical) }
    // The map named first: where a page lies that way, that is what the swipe does.
    val owner = owners.firstOrNull { it == GestureOwner.MAP } ?: owners.firstOrNull { it != null } ?: return null
    return GestureClaim(owner, owners.all { it != null })
}

/** What a swipe on a Widgets page ends in. */
sealed interface SwipeResult {
    data object ToPage : SwipeResult
    data object Dock : SwipeResult
    data object Panel : SwipeResult
    data class Action(val action: com.bisc.flauncher.data.model.GestureAction) : SwipeResult
    data object Nothing : SwipeResult
}

/**
 * What a swipe [direction] that starts at [x], [y] (0..1 of the page) does on page [pageId]: the
 * zone it starts in decides, a zone set to "automatic" follows [gestureOwner]. The one rule for the
 * home screen and the zone editor.
 */
fun resolveSwipe(
    direction: com.bisc.flauncher.data.model.SwipeDirection, x: Float, y: Float,
    zones: com.bisc.flauncher.data.model.SwipeZoneSet, gestureActions: Map<HomeGesture, com.bisc.flauncher.data.model.GestureAction>,
    pageId: Long, rowsByPage: Map<Long, List<PageRow>>, pagesWithoutDock: Set<Long>, pagesWithoutPanel: Set<Long>,
    map: com.bisc.flauncher.data.model.PageMap?, endlessHorizontal: Boolean, endlessVertical: Boolean
): SwipeResult {
    val dock = dockOf(rowsByPage, pageId)
    val panel = panelOf(rowsByPage, pageId)
    val endless = if (direction.horizontal) endlessHorizontal else endlessVertical
    val hasPage = map?.neighbor(pageId, direction.mapDirection, endless) != null
    val gesture = direction.gesture
    val asSet = gesture?.let { g -> gestureActions[g]?.takeIf { it.type != com.bisc.flauncher.data.model.GestureActionType.NONE }?.let { SwipeResult.Action(it) } } ?: SwipeResult.Nothing
    val directionZones = zones.zonesFor(pageId, direction)
    // A page lying that way takes the whole screen; another target goes through areas.
    if (hasPage && directionZones.bands.size == 1 && directionZones.bands[0].split == null) return SwipeResult.ToPage
    val zone = directionZones.actionAt(x, y)
    return when (zone.kind) {
        com.bisc.flauncher.data.model.ZoneKind.AUTO -> when {
            hasPage -> SwipeResult.ToPage
            gesture == null -> SwipeResult.Nothing
            else -> when (gestureOwner(gesture, dock, panel, pageId, pagesWithoutDock, pagesWithoutPanel)) {
                GestureOwner.DOCK -> SwipeResult.Dock
                GestureOwner.PANEL -> SwipeResult.Panel
                else -> asSet
            }
        }
        com.bisc.flauncher.data.model.ZoneKind.MAP -> if (hasPage) SwipeResult.ToPage else asSet
        com.bisc.flauncher.data.model.ZoneKind.PANEL -> if (panelOnPage(panel, pageId, pagesWithoutPanel)) SwipeResult.Panel else SwipeResult.Nothing
        com.bisc.flauncher.data.model.ZoneKind.DOCK -> if (dockOnPage(dock, pageId, pagesWithoutDock)) SwipeResult.Dock else SwipeResult.Nothing
        com.bisc.flauncher.data.model.ZoneKind.ACTION -> zone.action?.let { SwipeResult.Action(it) } ?: SwipeResult.Nothing
    }
}
