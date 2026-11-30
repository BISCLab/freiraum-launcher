package com.bisc.flauncher.ui.home

import com.bisc.flauncher.data.model.DockVisibilityMode
import com.bisc.flauncher.data.model.HomeGesture
import com.bisc.flauncher.data.model.PageRow

/** What takes a home gesture for itself instead of doing what the gesture is set to. */
enum class GestureOwner { DOCK, PANEL }

/** Who takes [gesture] on page [pageId]: swiping up opens a Dock that waits for it, swiping down
 *  the Panel, both only where they are. Null = the gesture does what it is set to. The one rule
 *  for the home screen and every setting. */
fun gestureOwner(gesture: HomeGesture, dock: PageRow?, panel: PageRow?, pageId: Long, pagesWithoutDock: Set<Long>, pagesWithoutPanel: Set<Long>): GestureOwner? = when {
    gesture == HomeGesture.SWIPE_UP && dock?.enabled == true && dock.dockVisibilityMode == DockVisibilityMode.MANUAL && pageId !in pagesWithoutDock -> GestureOwner.DOCK
    gesture == HomeGesture.SWIPE_DOWN && panel?.enabled == true && pageId !in pagesWithoutPanel -> GestureOwner.PANEL
    else -> null
}

/** Who takes [gesture] across the carousel [pageIds], and whether on every one of them ([everywhere])
 *  or only some, where it does what it is set to on the others. */
data class GestureClaim(val owner: GestureOwner, val everywhere: Boolean)

fun gestureClaim(gesture: HomeGesture, dock: PageRow?, panel: PageRow?, pageIds: List<Long>, pagesWithoutDock: Set<Long>, pagesWithoutPanel: Set<Long>): GestureClaim? {
    val owners = pageIds.map { gestureOwner(gesture, dock, panel, it, pagesWithoutDock, pagesWithoutPanel) }
    val owner = owners.firstOrNull { it != null } ?: return null
    return GestureClaim(owner, owners.all { it != null })
}
