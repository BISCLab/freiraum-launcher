package com.bisc.flauncher.data.model

/** The places a search field is drawn. Each keeps its own field and the bar around it. */
object SearchBars {
    const val TEXT = "search"
    const val GRID = "app_grid"
    const val DOCK = "dock"
    val PLACES = listOf(TEXT, GRID, DOCK)

    /** A page's own field in its Dock; what it leaves unset follows [DOCK], which designs set. */
    fun dockOf(pageId: Long) = "dock_p$pageId"
}

/**
 * One place's search field and the bar (panel) it sits in. Null looks are automatic: the base
 * look when one is set, else the built-in one; null corners are fully round.
 */
data class SearchBarLook(
    val field: ElementAppearance? = null,
    val fieldCorner: Int? = null,
    val panelShown: Boolean = true,
    val panel: ElementAppearance? = null,
    val panelCorner: Int? = null
)
