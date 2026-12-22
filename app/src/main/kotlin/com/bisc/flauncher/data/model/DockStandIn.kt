package com.bisc.flauncher.data.model

/** What a page shows in its Dock's place while its Dock is on ("Dockart"): the Dock with its
 *  elements, a search field on the Dock's surface, one widget one row tall, or empty room that can
 *  carry a tap action. All of them keep the Dock's room; a page with its Dock off has none of them
 *  and lets the rows grow. Stored per page; [DOCK] is never stored. */
enum class DockStandIn { DOCK, SEARCH, WIDGET, BLANK }
