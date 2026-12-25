package com.bisc.flauncher.data.model

/** What starts an app's row in a list: its symbol, its first two letters, or nothing. */
enum class AppRowLead { ICON, LETTERS, NONE }

/** How apps look as list rows: what starts the row, and a fine line under each. */
data class AppRowLook(val lead: AppRowLead = AppRowLead.ICON, val lines: Boolean = false)

fun appRowLeadOf(name: String?): AppRowLead = AppRowLead.entries.firstOrNull { it.name == name } ?: AppRowLead.ICON

/** The places with app rows of their own. */
object AppRowPlaces {
    const val APP_LIST = "app_list"
    const val SEARCH = "search_apps"
    const val CATEGORIES = "categories"
}
