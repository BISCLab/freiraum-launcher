package com.bisc.flauncher.data.model

/** The pages whose search can look in only some kinds, and what they look in out of the box. */
object SearchScopes {
    /** The Dock's search, the search field in place of a Dock, page links and action buttons. */
    const val HOME = "home"
    const val GESTURES = "gestures"
    const val APP_GRID = "app_grid"
    const val APP_LIST = "app_list"
    const val CATEGORIES = "categories"
    val ALL_ENTRIES = listOf(HOME, GESTURES, APP_GRID, APP_LIST, CATEGORIES)

    /** The search field in a page's Dock; unset = like [HOME]. */
    fun dockOf(pageId: Long) = "dock_p$pageId"
    fun isDock(entry: String) = entry.startsWith("dock_p")

    /** Stored for "everything". */
    const val ALL = "ALL"

    fun default(entry: String): Set<SearchCategory>? = when (entry) {
        APP_GRID -> setOf(SearchCategory.APPS, SearchCategory.FOLDERS)
        APP_LIST -> setOf(SearchCategory.APPS)
        CATEGORIES -> setOf(SearchCategory.APPS, SearchCategory.LABELS)
        else -> null
    }
}
