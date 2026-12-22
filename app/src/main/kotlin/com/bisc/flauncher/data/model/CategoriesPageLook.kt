package com.bisc.flauncher.data.model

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
