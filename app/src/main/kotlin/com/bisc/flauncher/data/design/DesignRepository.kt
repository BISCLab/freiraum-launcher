package com.bisc.flauncher.data.design

import com.bisc.flauncher.data.model.widgetExtrasOf
import com.bisc.flauncher.data.model.encoded
import android.content.Context
import android.net.Uri
import com.bisc.flauncher.data.db.FolderItemDao
import com.bisc.flauncher.data.db.PageRowDao
import com.bisc.flauncher.data.model.ElementAppearance
import com.bisc.flauncher.data.model.LauncherPageKind
import com.bisc.flauncher.data.model.PageRowType
import com.bisc.flauncher.data.model.GridItemType
import com.bisc.flauncher.data.model.appearance
import com.bisc.flauncher.data.model.boxLook
import com.bisc.flauncher.data.model.withAppearance
import com.bisc.flauncher.data.model.withBoxLook
import com.bisc.flauncher.data.repository.FolderRepository
import com.bisc.flauncher.data.repository.PageContentRepository
import com.bisc.flauncher.data.settings.SettingsRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Designs (bundled ones from the app's assets, installed ones in `files/designs/<id>/design.json`),
 * applying them, and going back to the user's own look. Designs are plain data files
 * (`.freiraum-design`, a ZIP); all of Freiraum's own come with the app, others are added from a file.
 * Backgrounds are not part of a design; they come from wallpaper packs.
 */
/** What of a design can be taken over on its own: colors (with light or dark, accent and font),
 *  shapes (corners) and effects (3D, glow, grid). */
enum class DesignPart { COLORS, SHAPES, EFFECTS }

@Singleton
class DesignRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settingsRepository: SettingsRepository,
    private val pageContentRepository: PageContentRepository,
    private val folderRepository: FolderRepository,
    private val pageRowDao: PageRowDao,
    private val folderItemDao: FolderItemDao
) {
    private val _designs = MutableStateFlow<List<Design>>(emptyList())
    val designs: StateFlow<List<Design>> = _designs.asStateFlow()

    private val root get() = File(context.filesDir, DESIGNS_DIR)
    private val mineDir get() = File(root, MINE)

    suspend fun refresh() = withContext(Dispatchers.IO) {
        // Freiraum's own look first, then the others by name.
        val bundled = context.assets.list(BUNDLED_DIR).orEmpty().sortedWith(compareBy({ !it.startsWith("modern") }, { it })).mapNotNull { file ->
            runCatching {
                DesignJson.parse(JSONObject(context.assets.open("$BUNDLED_DIR/$file").bufferedReader().use { it.readText() }), bundled = true)
            }.getOrNull()
        }
        // A design that once had to be downloaded now comes with the app: the old copy goes.
        root.listFiles().orEmpty().filter { it.isDirectory && bundled.any { b -> b.id == it.name } }.forEach { it.deleteRecursively() }
        // The glass designs are gone with frosted glass; kept only while one of them is in use.
        val active = settingsRepository.activeDesignId.first()
        root.listFiles().orEmpty().filter { it.isDirectory && it.name in RETIRED && it.name != active }.forEach { it.deleteRecursively() }
        val installed = root.listFiles().orEmpty()
            .filter { it.isDirectory && it.name != MINE }
            .mapNotNull { dir -> runCatching { load(dir) }.getOrNull() }
            .sortedBy { it.name.lowercase() }
        _designs.value = bundled + installed
    }

    private fun load(dir: File): Design = DesignJson.parse(JSONObject(File(dir, DESIGN_JSON).readText()))

    /** Installs a design file. Returns its name, or null if it isn't a valid design. */
    suspend fun import(uri: Uri): String? = withContext(Dispatchers.IO) {
        val staging = File(context.cacheDir, "design_import").apply { deleteRecursively(); mkdirs() }
        try {
            var total = 0L
            var count = 0
            context.contentResolver.openInputStream(uri)?.use { input ->
                ZipInputStream(input).use { zip ->
                    while (true) {
                        val entry = zip.nextEntry ?: break
                        if (entry.isDirectory) continue
                        val name = entry.name
                        // Only the description, never paths leaving the design's folder. Pictures
                        // in older files are skipped.
                        if (name.contains("..")) return@withContext null
                        if (name != DESIGN_JSON) continue
                        if (++count > MAX_ENTRIES) return@withContext null
                        val out = File(staging, name).apply { parentFile?.mkdirs() }
                        out.outputStream().use { os ->
                            val buffer = ByteArray(64 * 1024)
                            while (true) {
                                val n = zip.read(buffer)
                                if (n < 0) break
                                total += n
                                if (total > MAX_TOTAL_BYTES) return@withContext null
                                os.write(buffer, 0, n)
                            }
                        }
                    }
                }
            } ?: return@withContext null
            val design = runCatching { load(staging) }.getOrNull() ?: return@withContext null
            val id = design.id.lowercase().replace(Regex("[^a-z0-9-]"), "-").take(40).ifBlank { return@withContext null }
            if (id == MINE || _designs.value.any { it.bundled && it.id == id }) return@withContext null
            val target = File(root, id)
            target.deleteRecursively()
            root.mkdirs()
            staging.copyRecursively(target, overwrite = true)
            refresh()
            design.name
        } finally {
            staging.deleteRecursively()
        }
    }

    suspend fun delete(design: Design) = withContext(Dispatchers.IO) {
        if (design.bundled) return@withContext
        if (settingsRepository.activeDesignId.first() == design.id) restoreMine()
        File(root, design.id).deleteRecursively()
        refresh()
    }

    /** Applies [design] on top of the launcher; the user's own look is saved first, once.
     *  [keepAccent]: the accent color stays as it is instead of becoming the design's.
     *  [take]: what of it is taken over, the rest stays as it is; null = what was taken last time
     *  (for the light or dark version of the same design). */
    suspend fun apply(design: Design, keepTheme: Boolean = false, keepAccent: Boolean = false, take: Set<DesignPart>? = DesignPart.entries.toSet()) = withContext(Dispatchers.IO) {
        if (settingsRepository.activeDesignId.first() == null) {
            mineDir.deleteRecursively()
            writeDesign(captureCurrent(id = MINE, name = MINE, withRows = true), mineDir)
        }
        val parts = take ?: settingsRepository.activeDesignParts.first().mapNotNull { n -> DesignPart.entries.find { it.name == n } }.toSet().ifEmpty { DesignPart.entries.toSet() }
        val chosen = if (parts.size == DesignPart.entries.size) design else mix(captureCurrent(design.id, design.name, withRows = true), design, parts)
        write(chosen.let { if (keepTheme) it.copy(theme = null) else it }.let { if (keepAccent) it.copy(accent = null) else it })
        settingsRepository.setActiveDesignId(design.id)
        settingsRepository.setActiveDesignParts(if (parts.size == DesignPart.entries.size) emptySet() else parts.map { it.name }.toSet())
    }

    /** [next] taken over only in [take], the rest as it is [now] (a snapshot with every row). */
    private suspend fun mix(now: Design, next: Design, take: Set<DesignPart>): Design {
        val colors = DesignPart.COLORS in take
        val shapes = DesignPart.SHAPES in take
        val effects = DesignPart.EFFECTS in take
        // A look's colors from one, its effect from the other.
        fun look(a: ElementAppearance?, b: ElementAppearance?): ElementAppearance? {
            val base = (if (colors) b else a) ?: return null
            val from = if (effects) b else a
            return base.copy(
                effect = from?.effect ?: com.bisc.flauncher.data.model.ElementEffect.DESIGN,
                depth = from?.depth ?: com.bisc.flauncher.data.model.DEFAULT_EFFECT_DEPTH,
                depthStyle = from?.depthStyle ?: com.bisc.flauncher.data.model.DepthStyle.RELIEF
            )
        }
        fun <T> pick(on: Boolean, a: T?, b: T?): T? = if (on) b ?: a else a
        val rows = pageRowDao.observeAll().first()
        val items = folderItemDao.observeAll().first()
        return now.copy(
            id = next.id,
            name = next.name,
            nameDe = next.nameDe,
            theme = pick(colors, now.theme, next.theme),
            accent = pick(colors, now.accent, next.accent),
            font = pick(colors, now.font, next.font),
            keyboardCapColor = pick(colors, now.keyboardCapColor, next.keyboardCapColor),
            searchSections = if (shapes) next.searchSections else now.searchSections,
            appRows = if (shapes) next.appRows else now.appRows,
            baseBorderColor = if (colors) next.baseBorderColor else now.baseBorderColor,
            baseContentColor = if (colors) next.baseContentColor else now.baseContentColor,
            categoryColors = if (colors) next.categoryColors else now.categoryColors,
            cornerRadiusPercent = pick(shapes, now.cornerRadiusPercent, next.cornerRadiusPercent),
            widgetCornerRadiusPercent = pick(shapes, now.widgetCornerRadiusPercent, next.widgetCornerRadiusPercent),
            corners = if (shapes) now.corners + next.corners else now.corners,
            box = look(now.box, next.box),
            widget = look(now.widget ?: now.box, next.widget ?: next.box),
            elements = DESIGN_ELEMENTS.mapNotNull { k -> look(now.elements[k], next.elements[k])?.let { k to it } }.toMap(),
            // Fill, colors and border with the colors, the corners with the shapes.
            tiles = com.bisc.flauncher.data.model.TileLooks.byName.keys.mapNotNull { k ->
                val c = if (colors) next.tiles[k] else now.tiles[k]
                val s = if (shapes) next.tiles[k] else now.tiles[k]
                (c ?: com.bisc.flauncher.data.model.TileFace()).copy(corners = s?.corners, cornerPercent = s?.cornerPercent)
                    .takeUnless { it.lookIsDefault }?.let { k to it }
            }.toMap(),
            effects = if (effects) next.effects else now.effects,
            pageColor = if (colors) next.pageColor else now.pageColor,
            icons = mixIcons(now.icons, next.icons, colors, shapes, effects),
            rowAppearances = rows.mapNotNull { r -> look(now.rowLook(r), next.rowLook(r))?.let { r.id to it } }.toMap(),
            folderItemAppearances = items.mapNotNull { i -> look(now.itemLook(i), next.itemLook(i))?.let { i.id to it } }.toMap(),
            rowCorners = rows.mapNotNull { r -> pick(shapes, now.rowCorner(r), next.rowCorner(r))?.let { r.id to it } }.toMap(),
            folderItemCorners = items.mapNotNull { i -> pick(shapes, now.itemCorner(i), next.itemCorner(i))?.let { i.id to it } }.toMap()
        )
    }

    /** Icons: their colors (one-color, border, dots), shape and 3D each from where they are taken. */
    private fun mixIcons(now: DesignIcons?, next: DesignIcons?, colors: Boolean, shapes: Boolean, effects: Boolean): DesignIcons? {
        if (next == null) return now
        val a = now ?: return next
        val c = if (colors) next else a
        val s = if (shapes) next else a
        val e = if (effects) next else a
        return DesignIcons(
            shape = s.shape ?: a.shape,
            style = a.style.copy(
                cornerPercent = s.style.cornerPercent, fillSmall = s.style.fillSmall,
                border = c.style.border, borderWidth = c.style.borderWidth, borderColor = c.style.borderColor,
                monoSymbol = c.style.monoSymbol, monoSurface = c.style.monoSurface,
                effect = e.style.effect, depth = e.style.depth, depthStyle = e.style.depthStyle
            ),
            monochrome = c.monochrome ?: a.monochrome,
            dotColor = c.dotColor
        )
    }

    /** The light or dark version of the active design ("…-light" / "…-dark"), if it has one. */
    suspend fun counterpartFor(dark: Boolean): Design? {
        val id = settingsRepository.activeDesignId.first() ?: return null
        val base = id.removeSuffix("-dark").removeSuffix("-light").takeIf { it != id } ?: return null
        if (_designs.value.isEmpty()) refresh()
        val wanted = if (dark) com.bisc.flauncher.ui.theme.ThemePreference.DARK else com.bisc.flauncher.ui.theme.ThemePreference.LIGHT
        return _designs.value.firstOrNull { it.id == base + if (dark) "-dark" else "-light" }?.takeIf { it.theme == wanted }
    }

    /** Back to the look the user had before the first design. */
    suspend fun restoreMine() = withContext(Dispatchers.IO) {
        val mine = runCatching { load(mineDir) }.getOrNull()
        if (mine != null) write(mine)
        settingsRepository.setActiveDesignId(null)
        settingsRepository.setActiveDesignParts(emptySet())
    }

    /** Saves the current look as a design file, e.g. to share it or as the start of a new design. */
    suspend fun exportCurrent(target: Uri, name: String) = withContext(Dispatchers.IO) {
        val id = name.lowercase().replace(Regex("[^a-z0-9-]"), "-").trim('-').ifBlank { "design" }
        val design = captureCurrent(id = id, name = name, withRows = false)
        val json = DesignJson.write(design).toString(2)
        context.contentResolver.openOutputStream(target)?.use { out ->
            ZipOutputStream(out).use { zip ->
                zip.putNextEntry(ZipEntry(DESIGN_JSON))
                zip.write(json.toByteArray())
                zip.closeEntry()
            }
        }
    }

    // ---- inside ----

    private suspend fun pageIdFor(role: String): Long? {
        val pages = pageContentRepository.allPages.first()
        return when (role) {
            "home" -> pages.firstOrNull { it.isHome }?.id
            "appList" -> pages.firstOrNull { it.kind == LauncherPageKind.APP_LIST }?.id
            "appGrid" -> pages.firstOrNull { it.kind == LauncherPageKind.APP_GRID }?.id
            else -> null
        }
    }

    private suspend fun write(design: Design) {
        design.theme?.let { settingsRepository.setTheme(it) }
        design.accent?.let { settingsRepository.setAccentColor(it) }
        design.font?.let { settingsRepository.setFontPreference(it) }
        design.cornerRadiusPercent?.let { settingsRepository.setDefaultCornerRadiusPercent(it) }
        DESIGN_ELEMENTS.forEach { settingsRepository.setElementAppearanceByName(it, design.elements[it]) }
        com.bisc.flauncher.data.model.TileLooks.byName.keys.forEach { settingsRepository.setTileLook(it, design.tiles[it]?.toJson()) }
        settingsRepository.setSearchResultsSections(design.searchSections)
        APP_ROW_PLACES.forEach { settingsRepository.setAppRowLook(it, design.appRows[it] ?: com.bisc.flauncher.data.model.AppRowLook()) }
        // The search field in each page's Dock takes the design's look again.
        pageContentRepository.allPages.first().forEach { settingsRepository.resetDockFieldLook(it.id) }
        design.keyboardCapColor?.let { settingsRepository.setSearchKeyboardCapColor(it) }
        // "Everything"'s colors: the design's, or adapting again.
        settingsRepository.setBaseColors(design.baseBorderColor, design.baseContentColor)
        // A design without its own category colors gives the categories the accent again.
        settingsRepository.setCategoryPalette(design.categoryColors)

        val corners = design.corners
        corners["folders"]?.let { settingsRepository.setFolderCornerPercent(it) }
        corners["search_button"]?.let { settingsRepository.setAppListSearchButtonCornerPercent(it) }
        corners["alphabet_rail"]?.let { settingsRepository.setAlphabetRailCornerPercent(it) }
        corners["category_rail"]?.let { settingsRepository.setSearchRailCornerRadiusPercent(it) }
        corners["search_field"]?.let {
            settingsRepository.setSearchFieldCornerRadiusPercent(it)
            settingsRepository.setSearchBarCornerRadiusPercent(it)
            settingsRepository.setAppListFieldCornerPercent(it)
            settingsRepository.setAppGridFieldCornerPercent(it)
        }
        corners["search_results"]?.let { settingsRepository.setSearchResultsCornerRadiusPercent(it) }
        corners["menus"]?.let { settingsRepository.setMenuCornerPercent(it) }
        corners["widget_arrows"]?.let { settingsRepository.setWidgetPaging(settingsRepository.widgetPaging.first().copy(cornerRadiusPercent = it)) }
        corners["keyboard_strip"]?.let { settingsRepository.setSearchKeyboardCapCornerRadiusPercent(it) }
        // The Categories page's corners: the design's, or automatic again (its looks are in DESIGN_ELEMENTS).
        settingsRepository.categoriesPageLook.first().let { now ->
            settingsRepository.setCategoriesPageLook(now.copy(
                field = design.elements["categories_field"], chip = design.elements["categories_chip"], card = design.elements["categories_card"],
                fieldCorner = corners["category_field"], chipCorner = corners["category_chips"], cardCorner = corners["category_cards"]
            ))
        }
        // Widgets and element boxes added later look like the ones there now.
        settingsRepository.setNewPartLooks(
            box = design.box,
            widget = design.widget ?: design.box,
            boxCorner = corners["element_boxes"] ?: design.cornerRadiusPercent,
            widgetCorner = corners["widgets"] ?: design.widgetCornerRadiusPercent
        )

        val rows = pageRowDao.observeAll().first()
        val items = folderItemDao.observeAll().first()
        pageRowDao.updateAll(rows.map { row ->
            val look = design.rowLook(row)
            val corner = design.rowCorner(row)
            (if (look != null) row.withAppearance(look) else row).let { if (corner != null) it.copy(cornerRadiusPercent = corner) else it }
                // A widget's own paging buttons take the design's look again.
                .let { it.copy(widgetExtras = widgetExtrasOf(it.widgetExtras).copy(arrows = null).encoded()) }
        })
        folderItemDao.updateAll(items.map { item ->
            val look = design.itemLook(item)
            val corner = design.itemCorner(item)
            (if (look != null) item.withAppearance(look) else item).let { if (corner != null) it.copy(cornerRadiusPercent = corner) else it }
                .let { it.copy(widgetExtras = widgetExtrasOf(it.widgetExtras).copy(arrows = null).encoded()) }
        })
        // An Element-Box in a folder or the Panel draws with the look and corners of its box folder.
        val boxes = folderRepository.boxFolders.first()
        items.filter { it.type == GridItemType.ELEMENT_BOX }.forEach { item ->
            val box = item.payload.toLongOrNull()?.let { boxes[it] } ?: return@forEach
            val look = design.itemLook(item)
            val corner = design.itemCorner(item)
            folderRepository.updateBoxFolder((if (look != null) box.withBoxLook(look) else box).let { if (corner != null) it.copy(cornerPercent = corner) else it })
        }

        settingsRepository.setDesignEffects(design.effects)
        // Every page in the design's color, or each its own background again.
        settingsRepository.setDesignPageColor(design.pageColor)
        design.icons?.let { icons ->
            icons.shape?.let { settingsRepository.setIconShape(it) }
            settingsRepository.setIconStyle(icons.style)
            icons.monochrome?.let { settingsRepository.setThemedIcons(it) }
            settingsRepository.setNotificationDotLook(settingsRepository.notificationDotLook.first().copy(color = icons.dotColor))
        }
    }

    // A row's and a folder item's look and corners under a design; null = left as it is.
    private fun Design.rowLook(row: com.bisc.flauncher.data.model.PageRow): ElementAppearance? = when {
        rowAppearances != null -> rowAppearances[row.id]
        row.type == PageRowType.SEARCH_BAR -> dock ?: box
        row.type == PageRowType.PANEL -> panel ?: box
        row.type == PageRowType.WIDGET || row.type == PageRowType.SYSTEM_WIDGET -> widget ?: box
        else -> box
    }

    private fun Design.rowCorner(row: com.bisc.flauncher.data.model.PageRow): Int? {
        val partCorner = when (row.type) {
            PageRowType.SEARCH_BAR -> corners["dock"]
            PageRowType.PANEL -> corners["panel"]
            PageRowType.ELEMENT_BOX -> corners["element_boxes"]
            else -> null
        }
        return rowCorners?.get(row.id) ?: partCorner ?: cornerFor(row.type == PageRowType.WIDGET || row.type == PageRowType.SYSTEM_WIDGET)
    }

    private fun com.bisc.flauncher.data.model.FolderItem.isWidget() =
        type == com.bisc.flauncher.data.model.GridItemType.WIDGET || type == com.bisc.flauncher.data.model.GridItemType.SYSTEM_WIDGET

    private fun Design.itemLook(item: com.bisc.flauncher.data.model.FolderItem): ElementAppearance? =
        if (folderItemAppearances != null) folderItemAppearances[item.id] else if (item.isWidget()) widget ?: box else box

    private fun Design.itemCorner(item: com.bisc.flauncher.data.model.FolderItem): Int? = folderItemCorners?.get(item.id)
        ?: (if (item.type == GridItemType.ELEMENT_BOX) corners["element_boxes"] else null) ?: cornerFor(item.isWidget())

    // Corners follow Freiraum's own rule: widgets only slightly rounded, everything else by the
    // general roundness - never one value for both. Snapshots from before corners were saved per
    // widget fall back to Freiraum's widget default.
    private fun Design.cornerFor(isWidget: Boolean): Int? = if (isWidget) {
        corners["widgets"] ?: widgetCornerRadiusPercent ?: if (rowAppearances != null) com.bisc.flauncher.ui.theme.DEFAULT_WIDGET_CORNER_RADIUS_PERCENT else null
    } else cornerRadiusPercent

    private suspend fun captureCurrent(id: String, name: String, withRows: Boolean): Design {
        val rows = pageRowDao.observeAll().first()
        val homeId = pageIdFor("home")
        val homeRows = rows.filter { it.pageId == homeId }
        val firstBox = rows.firstOrNull { it.type == PageRowType.WIDGET || it.type == PageRowType.SYSTEM_WIDGET || it.type == PageRowType.ELEMENT_BOX }
        // An Element-Box in a folder or the Panel keeps its look on its box folder.
        val items = folderItemDao.observeAll().first()
        val boxes = folderRepository.boxFolders.first()
        fun com.bisc.flauncher.data.model.FolderItem.boxFolder() = if (type == GridItemType.ELEMENT_BOX) payload.toLongOrNull()?.let { boxes[it] } else null
        return Design(
            id = id,
            name = name,
            theme = settingsRepository.theme.first(),
            accent = settingsRepository.accentColor.first(),
            font = settingsRepository.fontPreference.first(),
            cornerRadiusPercent = settingsRepository.defaultCornerRadiusPercent.first(),
            box = rows.firstOrNull { it.type == PageRowType.ELEMENT_BOX }?.appearance() ?: boxes.values.firstOrNull()?.boxLook() ?: firstBox?.appearance(),
            widget = rows.firstOrNull { it.type == PageRowType.WIDGET || it.type == PageRowType.SYSTEM_WIDGET }?.appearance(),
            corners = buildMap {
                homeRows.firstOrNull { it.type == PageRowType.SEARCH_BAR }?.let { put("dock", it.cornerRadiusPercent) }
                homeRows.firstOrNull { it.type == PageRowType.PANEL }?.let { put("panel", it.cornerRadiusPercent) }
                (rows.firstOrNull { it.type == PageRowType.ELEMENT_BOX }?.cornerRadiusPercent ?: boxes.values.firstOrNull()?.cornerPercent)?.let { put("element_boxes", it) }
                put("folders", settingsRepository.folderCornerPercent.first())
                settingsRepository.appListSearchButtonCornerPercent.first()?.let { put("search_button", it) }
                settingsRepository.alphabetRailCornerPercent.first()?.let { put("alphabet_rail", it) }
                settingsRepository.searchRailCornerRadiusPercent.first()?.let { put("category_rail", it) }
                settingsRepository.searchFieldCornerRadiusPercent.first()?.let { put("search_field", it) }
                settingsRepository.searchResultsCornerRadiusPercent.first()?.let { put("search_results", it) }
                settingsRepository.menuCornerPercent.first()?.let { put("menus", it) }
                put("widget_arrows", settingsRepository.widgetPaging.first().cornerRadiusPercent)
                put("keyboard_strip", settingsRepository.searchKeyboardCapCornerRadiusPercent.first())
                settingsRepository.categoriesPageLook.first().let { c ->
                    c.fieldCorner?.let { put("category_field", it) }
                    c.chipCorner?.let { put("category_chips", it) }
                    c.cardCorner?.let { put("category_cards", it) }
                }
            },
            dock = homeRows.firstOrNull { it.type == PageRowType.SEARCH_BAR }?.appearance(),
            panel = homeRows.firstOrNull { it.type == PageRowType.PANEL }?.appearance(),
            elements = DESIGN_ELEMENTS.mapNotNull { key -> settingsRepository.elementAppearanceOrNull(key)?.let { key to it } }.toMap(),
            tiles = com.bisc.flauncher.data.model.TileLooks.byName.keys.mapNotNull { k ->
                com.bisc.flauncher.data.model.TileFace.fromJson(settingsRepository.tileLook(k).first())?.let { k to it }
            }.toMap(),
            keyboardCapColor = settingsRepository.searchKeyboardCapColor.first(),
            searchSections = settingsRepository.searchResultsSections.first(),
            appRows = APP_ROW_PLACES.associateWith { settingsRepository.appRowLook(it).first() },
            baseBorderColor = settingsRepository.baseBorderColor.first(),
            baseContentColor = settingsRepository.baseContentColor.first(),
            effects = settingsRepository.designEffects.first(),
            pageColor = settingsRepository.designPageColor.first(),
            icons = DesignIcons(
                shape = settingsRepository.iconShape.first(),
                style = settingsRepository.iconStyle.first(),
                monochrome = settingsRepository.themedIcons.first(),
                dotColor = settingsRepository.notificationDotLook.first().color
            ),
            widgetCornerRadiusPercent = rows.firstOrNull { it.type == PageRowType.WIDGET || it.type == PageRowType.SYSTEM_WIDGET }?.cornerRadiusPercent,
            categoryColors = settingsRepository.categoryPalette.first().takeIf { it.isNotEmpty() },
            rowAppearances = if (withRows) rows.associate { it.id to it.appearance() } else null,
            folderItemAppearances = if (withRows) items.associate { it.id to (it.boxFolder()?.boxLook() ?: it.appearance()) } else null,
            rowCorners = if (withRows) rows.associate { it.id to it.cornerRadiusPercent } else null,
            folderItemCorners = if (withRows) items.associate { it.id to (it.boxFolder()?.cornerPercent ?: it.cornerRadiusPercent) } else null
        )
    }

    private fun writeDesign(design: Design, dir: File) {
        dir.mkdirs()
        File(dir, DESIGN_JSON).writeText(DesignJson.write(design).toString())
    }

    companion object {
        const val DESIGNS_DIR = "designs"
        private const val DESIGN_JSON = "design.json"
        private const val MINE = "_mine"
        private const val MAX_ENTRIES = 64
        private const val MAX_TOTAL_BYTES = 60L * 1024 * 1024
        private const val BUNDLED_DIR = "designs"
        private val RETIRED = setOf("glass-dark", "glass-light")
    }
}
