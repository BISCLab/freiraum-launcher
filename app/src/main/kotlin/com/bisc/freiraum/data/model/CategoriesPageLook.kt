package com.bisc.freiraum.data.model

/** Whether the Categories page's bar stands at a side: then the page is moved through up and down. */
fun categoriesBarAtSide(bar: String): Boolean = bar == "LEFT" || bar == "RIGHT"

/** Whether the cards show a list: only beside a bar at the side. With the bar at the bottom or the
 *  top it is always the grid; the choice is kept for when the bar goes back to a side. */
fun categoriesAsList(bar: String, list: Boolean): Boolean = list && categoriesBarAtSide(bar)

/** How the Categories page's own parts look. Null = automatic: the element boxes' look, and the
 *  corners they had before these settings existed. */
data class CategoriesPageLook(
    /** The category bar: the field with the symbols, floating in the Dock like a search field. */
    val field: ElementAppearance? = null,
    val fieldCorner: Int? = null,
    /** The bar's background: the Dock the bar lies in. */
    val chip: ElementAppearance? = null,
    val chipCorner: Int? = null,
    val card: ElementAppearance? = null,
    val cardCorner: Int? = null,
    /** The names under the apps in the cards. */
    val labels: Boolean = true,
    /** The categories' names under their symbols in the bar. */
    val barLabels: Boolean = false,
    /** False = the bar floats on its own, without the Dock behind it. */
    val barBackground: Boolean = true
)
