package com.bisc.flauncher.ui.settings

import com.bisc.flauncher.data.db.FolderDao
import com.bisc.flauncher.data.db.FolderItemDao
import com.bisc.flauncher.data.db.PageRowDao
import com.bisc.flauncher.data.model.ElementAppearance
import com.bisc.flauncher.data.model.FolderItem
import com.bisc.flauncher.data.model.GridItemType
import com.bisc.flauncher.data.model.PageRow
import com.bisc.flauncher.data.model.PageRowType
import com.bisc.flauncher.data.model.appearance
import com.bisc.flauncher.data.model.withAppearance
import com.bisc.flauncher.data.model.effectiveAppearance
import com.bisc.flauncher.data.model.withContentAppearance
import com.bisc.flauncher.data.model.withBorderAppearance
import com.bisc.flauncher.data.settings.SettingsRepository
import com.bisc.flauncher.ui.theme.DEFAULT_WIDGET_CORNER_RADIUS_PERCENT
import com.bisc.flauncher.ui.theme.defaultBoxAppearanceFor
import com.bisc.flauncher.ui.theme.isDark
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Where every part keeps its colors and its corners, in one place: the Colors & corners stack, the
 * welcome tour and the designs all read and write through here, so a part can't be listed somewhere
 * and then be left out when saving.
 */
@Singleton
class PartLookStore @Inject constructor(
    @dagger.hilt.android.qualifiers.ApplicationContext private val context: android.content.Context,
    private val settings: SettingsRepository,
    private val rowDao: PageRowDao,
    private val folderDao: FolderDao,
    private val folderItemDao: FolderItemDao
) {
    /** The parts stored under a name; the search fields are the Text search's, written to all three. */
    private val named = mapOf(
        ShapePart.FOLDERS to "folder_card",
        ShapePart.SEARCH_BAR to "search_field",
        ShapePart.SEARCH_PANEL to "search_search_panel",
        ShapePart.SEARCH_BUTTON to "app_list_search_button",
        ShapePart.ALPHABET_RAIL to "search_alphabet_rail",
        ShapePart.HEADER_LETTERS to "search_header_letter",
        ShapePart.SEARCH_RESULTS to "search_results",
        ShapePart.CATEGORY_RAIL to "search_category_rail",
        ShapePart.RAIL_BUBBLES to "search_rail_bubble",
        ShapePart.WIDGET_ARROWS to "widget_arrow",
        ShapePart.MENUS to "app_menu"
    )
    private val searchFields = listOf("search_field", "app_list_search_field", "app_grid_search_bar", "dock_search_field")
    private val searchPanels = com.bisc.flauncher.data.model.SearchBars.PLACES.map { settings.searchPanelName(it) }
    /** Every part kept under a name: the same list designs carry, without the search page itself
     *  (a whole screen, not a part) and the base look (written on its own). */
    private val ALL_NAMED = com.bisc.flauncher.data.design.DESIGN_ELEMENTS - setOf("search_appearance", "base_look")
    private val ROW_PARTS = setOf(ShapePart.DOCK, ShapePart.PANEL, ShapePart.WIDGETS, ShapePart.ELEMENT_BOXES)
    private val CATEGORY_PARTS = setOf(ShapePart.CATEGORY_FIELD, ShapePart.CATEGORY_CHIPS, ShapePart.CATEGORY_CARDS)

    private fun PageRow.part(): ShapePart = when (type) {
        PageRowType.SEARCH_BAR -> ShapePart.DOCK
        PageRowType.PANEL -> ShapePart.PANEL
        PageRowType.WIDGET, PageRowType.SYSTEM_WIDGET -> ShapePart.WIDGETS
        PageRowType.ELEMENT_BOX -> ShapePart.ELEMENT_BOXES
    }

    private fun FolderItem.isWidget() = type == GridItemType.WIDGET || type == GridItemType.SYSTEM_WIDGET

    /** The base look; null = none set, each part its built-in one. */
    suspend fun readBaseLook(): ElementAppearance? = settings.baseLook.first()

    /** What each part with colors looks like now; one still on automatic shows the plain box of
     *  the launcher's color mode, or its own automatic look where it has one. */
    suspend fun readLooks(): Map<ShapePart, ElementAppearance> {
        val rows = rowDao.observeAll().first()
        val dark = settings.theme.first().isDark(context)
        val box = defaultBoxAppearanceFor(dark)
        val automatic = mapOf(
            ShapePart.FOLDERS to ElementAppearance(borderEnabled = true),
            ShapePart.HEADER_LETTERS to ElementAppearance(fillMode = com.bisc.flauncher.data.model.ElementFillMode.NONE, borderEnabled = true)
        )
        // The Categories page: each part its own look, or the element boxes' while on automatic.
        val categories = settings.categoriesPageLook.first()
        val boxLook = settings.newPartLook(widget = false, isDark = dark)
        // Without a look of their own: the base look, else the built-in one.
        val baseLook = readBaseLook()
        val categoryLooks = mapOf(
            ShapePart.CATEGORY_FIELD to (categories.field ?: baseLook ?: boxLook),
            ShapePart.CATEGORY_CHIPS to (categories.chip ?: baseLook ?: boxLook),
            ShapePart.CATEGORY_CARDS to (categories.card ?: baseLook ?: boxLook)
        )
        return ShapePart.entries.filter { it.hasLook }.associateWith { part ->
            categoryLooks[part]?.let { return@associateWith it }
            val key = named[part]
            // The category bubbles are like the result cards until they have a look of their own.
            if (key != null) settings.elementAppearanceOrNull(key) ?: baseLook ?: automatic[part]
                ?: (if (part == ShapePart.RAIL_BUBBLES) settings.elementAppearanceOrNull("search_results") else null) ?: box
            else rows.firstOrNull { it.part() == part }?.appearance()
                // No such row yet: what a new one would get.
                ?: if (part == ShapePart.WIDGETS || part == ShapePart.ELEMENT_BOXES) settings.newPartLook(part == ShapePart.WIDGETS, dark) else box
        }
    }

    /** The border and text color of "Everything"; null = adapt to the background. */
    suspend fun readBase(): Pair<Int?, Int?> = settings.baseBorderColor.first() to settings.baseContentColor.first()

    suspend fun readArrows(): Pair<com.bisc.flauncher.data.model.WidgetArrowStyle, Int> =
        settings.widgetPaging.first().let { it.arrowStyle to it.alphaPercent }

    suspend fun readCorners(): Map<ShapePart, Int> {
        val general = settings.defaultCornerRadiusPercent.first()
        val rows = rowDao.observeAll().first()
        fun row(part: ShapePart) = rows.firstOrNull { it.part() == part }?.cornerRadiusPercent
        return mapOf(
            ShapePart.DOCK to (row(ShapePart.DOCK) ?: general),
            ShapePart.PANEL to (row(ShapePart.PANEL) ?: general),
            ShapePart.WIDGETS to (row(ShapePart.WIDGETS) ?: settings.newPartCorner(widget = true) ?: DEFAULT_WIDGET_CORNER_RADIUS_PERCENT),
            ShapePart.ELEMENT_BOXES to (row(ShapePart.ELEMENT_BOXES) ?: settings.newPartCorner(widget = false) ?: general),
            ShapePart.FOLDERS to settings.folderCornerPercent.first(),
            ShapePart.SEARCH_BUTTON to (settings.appListSearchButtonCornerPercent.first() ?: general),
            ShapePart.ALPHABET_RAIL to (settings.alphabetRailCornerPercent.first() ?: general),
            ShapePart.SEARCH_BAR to (settings.searchBarLook(com.bisc.flauncher.data.model.SearchBars.TEXT).first().fieldCorner ?: 100),
            ShapePart.SEARCH_PANEL to (settings.searchBarLook(com.bisc.flauncher.data.model.SearchBars.TEXT).first().panelCorner ?: 100),
            ShapePart.SEARCH_RESULTS to (settings.searchResultsCornerRadiusPercent.first() ?: general),
            ShapePart.CATEGORY_RAIL to (settings.searchRailCornerRadiusPercent.first() ?: settings.alphabetRailCornerPercent.first() ?: general),
            ShapePart.WIDGET_ARROWS to settings.widgetPaging.first().cornerRadiusPercent,
            ShapePart.KEYBOARD_STRIP to settings.searchKeyboardCapCornerRadiusPercent.first(),
            ShapePart.MENUS to (settings.menuCornerPercent.first() ?: com.bisc.flauncher.ui.home.DEFAULT_MENU_CORNER)
        ) + settings.categoriesPageLook.first().let { c ->
            val box = row(ShapePart.ELEMENT_BOXES) ?: settings.newPartCorner(widget = false) ?: general
            mapOf(
                ShapePart.CATEGORY_FIELD to (c.fieldCorner ?: settings.searchFieldCornerRadiusPercent.first() ?: box),
                ShapePart.CATEGORY_CHIPS to (c.chipCorner ?: 100),
                ShapePart.CATEGORY_CARDS to (c.cardCorner ?: box)
            )
        }
    }

    /** Writes [looks] to every place each part is drawn from. [ownFolders]: folders with a look of
     *  their own give it up and follow the one for all folders. */
    suspend fun writeLooks(looks: Map<ShapePart, ElementAppearance?>, ownFolders: Boolean = false) {
        looks.forEach { (part, look) ->
            when (part) {
                ShapePart.SEARCH_BAR -> searchFields.forEach { settings.setElementAppearanceByName(it, look) }
                ShapePart.SEARCH_PANEL -> searchPanels.forEach { settings.setElementAppearanceByName(it, look) }
                ShapePart.ELEMENT_BOXES -> look?.let { settings.setNewPartLook(widget = false, look = it) }
                ShapePart.WIDGETS -> look?.let { settings.setNewPartLook(widget = true, look = it) }
                else -> named[part]?.let { settings.setElementAppearanceByName(it, look) }
            }
        }
        val rows = rowDao.observeAll().first()
        val changedRows = rows.mapNotNull { row -> looks[row.part()]?.let { row.withAppearance(it) } }
        if (changedRows.isNotEmpty()) rowDao.updateAll(changedRows)
        looks[ShapePart.WIDGETS]?.let { look ->
            folderItemDao.updateAll(folderItemDao.observeAll().first().filter { it.isWidget() }.map { it.withAppearance(look) })
        }
        if (looks.keys.any { it in CATEGORY_PARTS }) {
            val now = settings.categoriesPageLook.first()
            settings.setCategoriesPageLook(now.copy(
                field = if (ShapePart.CATEGORY_FIELD in looks) looks[ShapePart.CATEGORY_FIELD] else now.field,
                chip = if (ShapePart.CATEGORY_CHIPS in looks) looks[ShapePart.CATEGORY_CHIPS] else now.chip,
                card = if (ShapePart.CATEGORY_CARDS in looks) looks[ShapePart.CATEGORY_CARDS] else now.card
            ))
        }
        if (ownFolders && ShapePart.FOLDERS in looks) {
            folderDao.observeAll().first()
                .filter { it.appearanceOverrideEnabled || it.borderOverrideEnabled }
                .forEach { folderDao.update(it.copy(appearanceOverrideEnabled = false, borderOverrideEnabled = false)) }
        }
    }

    /** Writes [corners] to every place each part is drawn from. [ownFolders]: folders with corners of
     *  their own follow the ones for all folders again. */
    suspend fun writeCorners(corners: Map<ShapePart, Int>, ownFolders: Boolean = false) {
        corners[ShapePart.SEARCH_BUTTON]?.let { settings.setAppListSearchButtonCornerPercent(it) }
        corners[ShapePart.ALPHABET_RAIL]?.let { settings.setAlphabetRailCornerPercent(it) }
        corners[ShapePart.SEARCH_BAR]?.let {
            // Every search field: Text search, App list, App grid and in place of the Dock.
            settings.setAppListFieldCornerPercent(it)
            settings.setSearchBarCornerRadiusPercent(it)
            settings.setSearchCornersEverywhere(field = it, panel = null)
        }
        corners[ShapePart.SEARCH_PANEL]?.let { settings.setSearchCornersEverywhere(field = null, panel = it) }
        corners[ShapePart.SEARCH_RESULTS]?.let { settings.setSearchResultsCornerRadiusPercent(it) }
        corners[ShapePart.CATEGORY_RAIL]?.let { settings.setSearchRailCornerRadiusPercent(it) }
        corners[ShapePart.WIDGET_ARROWS]?.let { corner -> settings.setWidgetPaging(settings.widgetPaging.first().copy(cornerRadiusPercent = corner)) }
        corners[ShapePart.KEYBOARD_STRIP]?.let { settings.setSearchKeyboardCapCornerRadiusPercent(it) }
        corners[ShapePart.MENUS]?.let { settings.setMenuCornerPercent(it) }
        corners[ShapePart.FOLDERS]?.let { settings.setFolderCornerPercent(it) }
        corners[ShapePart.ELEMENT_BOXES]?.let { settings.setNewPartCorner(widget = false, corner = it) }
        corners[ShapePart.WIDGETS]?.let { corner ->
            settings.setNewPartCorner(widget = true, corner = corner)
            folderItemDao.updateAll(folderItemDao.observeAll().first().filter { it.isWidget() }.map { it.copy(cornerRadiusPercent = corner) })
        }
        val changedRows = rowDao.observeAll().first().mapNotNull { row -> corners[row.part()]?.let { row.copy(cornerRadiusPercent = it) } }
        if (changedRows.isNotEmpty()) rowDao.updateAll(changedRows)
        if (corners.keys.any { it in CATEGORY_PARTS }) {
            val now = settings.categoriesPageLook.first()
            settings.setCategoriesPageLook(now.copy(
                fieldCorner = corners[ShapePart.CATEGORY_FIELD] ?: now.fieldCorner,
                chipCorner = corners[ShapePart.CATEGORY_CHIPS] ?: now.chipCorner,
                cardCorner = corners[ShapePart.CATEGORY_CARDS] ?: now.cardCorner
            ))
        }
        if (ownFolders && ShapePart.FOLDERS in corners) {
            folderDao.observeAll().first().filter { it.cornerPercent != null }.forEach { folderDao.update(it.copy(cornerPercent = null)) }
        }
    }

    private val scope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob() + kotlinx.coroutines.Dispatchers.IO)
    private val saving = kotlinx.coroutines.sync.Mutex()

    /**
     * Saves on the app's own time, not the page's: a page closing right after Save would otherwise
     * cut the writing short, and with many parts at once the last ones never arrived. Afterwards it
     * reads everything back and says which parts did not arrive.
     */
    fun save(
        looks: Map<ShapePart, ElementAppearance?>,
        corners: Map<ShapePart, Int>,
        ownFolders: Boolean = false,
        /** The widget arrows' symbol and opacity, when changed. */
        arrows: Pair<com.bisc.flauncher.data.model.WidgetArrowStyle, Int>? = null,
    ) {
        scope.launch {
            saving.withLock {
                writeLooks(looks, ownFolders)
                writeCorners(corners, ownFolders)
                arrows?.let { (style, alpha) -> settings.setWidgetPaging(settings.widgetPaging.first().copy(arrowStyle = style, alphaPercent = alpha)) }
                val missing = notStored(looks, corners)
                if (missing.isNotEmpty()) kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                    val names = missing.joinToString { context.getString(it.label()) }
                    android.widget.Toast.makeText(context, context.getString(com.bisc.flauncher.R.string.looks_not_stored, names), android.widget.Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    /**
     * "All parts": [edits] on every part there is, each part keeping what they leave alone, and
     * [corner] as the corners of all (widgets a little less round, so their content is not cut).
     * Parts without a look of their own follow the base look, which takes the edits too.
     */
    fun saveAll(edits: List<LookEdit>, corner: Int?) {
        scope.launch { saving.withLock { applyToAll(edits, corner) } }
    }

    suspend fun applyToAll(edits: List<LookEdit>, corner: Int?) {
        if (edits.isNotEmpty()) {
            fun edit(look: ElementAppearance) = edits.fold(look) { now, e -> e.applyTo(now) }
            val dark = settings.theme.first().isDark(context)
            val rows = rowDao.observeAll().first()
            // The base look with its border and text color, which parts without their own show.
            val start = (readBaseLook() ?: rows.firstOrNull { it.part() == ShapePart.DOCK }?.appearance() ?: defaultBoxAppearanceFor(dark))
                .copy(borderColor = settings.baseBorderColor.first(), contentColor = settings.baseContentColor.first())
            val base = edit(start)
            settings.setBaseLook(base.copy(borderColor = null, contentColor = null))
            settings.setBaseColors(base.borderColor, base.contentColor)
            // Every part stored under a name that has a look of its own.
            ALL_NAMED.forEach { key -> settings.elementAppearanceOrNull(key)?.let { settings.setElementAppearanceByName(key, edit(it)) } }
            // What new widgets and element boxes start with.
            settings.setNewPartLook(widget = true, look = edit(settings.newPartLook(widget = true, isDark = dark)))
            settings.setNewPartLook(widget = false, look = edit(settings.newPartLook(widget = false, isDark = dark)))
            if (rows.isNotEmpty()) rowDao.updateAll(rows.map { it.withAppearance(edit(it.appearance())) })
            val widgets = folderItemDao.observeAll().first().filter { it.isWidget() }
            if (widgets.isNotEmpty()) folderItemDao.updateAll(widgets.map { it.withAppearance(edit(it.appearance())) })
            // Folders with a look of their own keep it, with the edits on.
            val allFolders = settings.elementAppearanceOrNull("folder_card") ?: base
            folderDao.observeAll().first().filter { it.appearanceOverrideEnabled || it.borderOverrideEnabled }.forEach { folder ->
                val now = edit(folder.effectiveAppearance(allFolders))
                var changed = folder
                if (folder.appearanceOverrideEnabled) changed = changed.withContentAppearance(now)
                if (folder.borderOverrideEnabled) changed = changed.withBorderAppearance(now)
                folderDao.update(changed)
            }
        }
        if (corner != null) {
            val widgets = minOf(corner, ShapePreset.ROUND.widgets)
            writeCorners(ShapePart.entries.filter { it.hasCorner }.associateWith { if (it.isWidget) widgets else corner }, ownFolders = true)
        }
    }

    /** The parts whose stored colors or corners differ from [looks] and [corners] after a save. */
    suspend fun notStored(looks: Map<ShapePart, ElementAppearance?>, corners: Map<ShapePart, Int>): Set<ShapePart> {
        val nowLooks = readLooks()
        val nowCorners = readCorners()
        // A Dock or Panel that does not exist has nowhere to keep anything; that is not a failure.
        val rows = rowDao.observeAll().first()
        val absent = listOf(ShapePart.DOCK, ShapePart.PANEL).filter { part -> rows.none { it.part() == part } }
        // A part now following the base look has nothing of its own to compare.
        return (looks.filter { (part, look) -> look != null && nowLooks[part] != look }.keys + corners.filter { (part, c) -> nowCorners[part] != c }.keys) - absent.toSet()
    }
}

/** One value of a look that "All parts" can set on its own. */
enum class LookField { FILL_MODE, FILL, OPACITY, BORDER_ON, BORDER_WIDTH, BORDER_COLOR, CONTENT_COLOR, EFFECT, DEPTH, PICTURE }

/** A change made under "All parts": the [fields] taken from [value], everything else left as each
 *  part has it. A preset takes every field. */
data class LookEdit(val fields: Set<LookField>, val value: ElementAppearance) {
    fun applyTo(look: ElementAppearance) = look.copy(
        fillMode = if (LookField.FILL_MODE in fields) value.fillMode else look.fillMode,
        fill = if (LookField.FILL in fields) value.fill else look.fill,
        opacity = if (LookField.OPACITY in fields) value.opacity else look.opacity,
        borderEnabled = if (LookField.BORDER_ON in fields) value.borderEnabled else look.borderEnabled,
        borderWidth = if (LookField.BORDER_WIDTH in fields) value.borderWidth else look.borderWidth,
        borderColor = if (LookField.BORDER_COLOR in fields) value.borderColor else look.borderColor,
        contentColor = if (LookField.CONTENT_COLOR in fields) value.contentColor else look.contentColor,
        effect = if (LookField.EFFECT in fields) value.effect else look.effect,
        depth = if (LookField.DEPTH in fields) value.depth else look.depth,
        image = if (LookField.PICTURE in fields) value.image else look.image,
        imageLuminance = if (LookField.PICTURE in fields) value.imageLuminance else look.imageLuminance,
        imageShade = if (LookField.PICTURE in fields) value.imageShade else look.imageShade
    )

    companion object {
        /** What was changed from [old] to [new], and only that. */
        fun between(old: ElementAppearance, new: ElementAppearance) = LookEdit(buildSet {
            if (old.fillMode != new.fillMode) add(LookField.FILL_MODE)
            if (old.fill != new.fill) add(LookField.FILL)
            if (old.opacity != new.opacity) add(LookField.OPACITY)
            if (old.borderEnabled != new.borderEnabled) add(LookField.BORDER_ON)
            if (old.borderWidth != new.borderWidth) add(LookField.BORDER_WIDTH)
            if (old.borderColor != new.borderColor) add(LookField.BORDER_COLOR)
            if (old.contentColor != new.contentColor) add(LookField.CONTENT_COLOR)
            if (old.effect != new.effect) add(LookField.EFFECT)
            if (old.depth != new.depth) add(LookField.DEPTH)
            if (old.image != new.image || old.imageLuminance != new.imageLuminance || old.imageShade != new.imageShade) add(LookField.PICTURE)
        }, new)

        fun whole(look: ElementAppearance) = LookEdit(LookField.entries.toSet(), look)
    }
}
