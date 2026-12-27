package com.bisc.flauncher.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CallMerge
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.AutoMode
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.HorizontalSplit
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shortcut
import androidx.compose.material.icons.filled.Swipe
import androidx.compose.material.icons.filled.SwipeDown
import androidx.compose.material.icons.filled.SwipeLeft
import androidx.compose.material.icons.filled.SwipeRight
import androidx.compose.material.icons.filled.SwipeUp
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VerticalAlignBottom
import androidx.compose.material.icons.filled.VerticalAlignTop
import androidx.compose.material.icons.filled.VerticalSplit
import androidx.compose.material.icons.filled.ViewCarousel
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.bisc.flauncher.R
import com.bisc.flauncher.data.model.AppInfo
import com.bisc.flauncher.data.model.GestureAction
import com.bisc.flauncher.data.model.GestureActionType
import com.bisc.flauncher.data.model.LauncherPage
import com.bisc.flauncher.data.model.LauncherPageKind
import com.bisc.flauncher.data.model.PageRowType
import com.bisc.flauncher.data.model.SwipeDirection
import com.bisc.flauncher.data.model.SwipeZones
import com.bisc.flauncher.data.model.ZoneAction
import com.bisc.flauncher.data.model.ZoneKind
import com.bisc.flauncher.ui.home.HomeViewModel
import com.bisc.flauncher.ui.home.SwipeResult
import com.bisc.flauncher.ui.home.dock.PageIconGlyph
import com.bisc.flauncher.ui.home.dock.PageIconGlyphImage
import com.bisc.flauncher.ui.home.resolveSwipe
import com.bisc.flauncher.ui.pageLabel
import kotlin.math.roundToInt

/** Zones are moved in steps of this share of the screen, and are never thinner than [MIN_ZONE]. */
private const val ZONE_STEP = 0.05f
private const val MIN_ZONE = 0.1f
/** Android's own edge strips: at the top and bottom always, at the sides its Back gesture. */
private val SYSTEM_EDGE = 24.dp
private val SIDE_PILL = 78.dp
private val LINK = 12.dp

private fun snap(v: Float) = (v / ZONE_STEP).roundToInt() * ZONE_STEP

/** Which zone of a direction: its band, and its right part when the band is split. */
private data class ZoneRef(val band: Int, val right: Boolean)

private val SwipeZones.isSplit: Boolean get() = bands.size > 1 || bands[0].split != null

private fun SwipeZones.actionOf(ref: ZoneRef): ZoneAction {
    val band = bands.getOrNull(ref.band) ?: bands[0]
    return if (ref.right) band.right ?: band.left else band.left
}

private fun SwipeZones.with(ref: ZoneRef, action: ZoneAction): SwipeZones = copy(bands = bands.toMutableList().also {
    val band = it[ref.band]
    it[ref.band] = if (ref.right) band.copy(right = action) else band.copy(left = action)
})

/** The pages that are a target of their own in the grid, in this order. */
/** The user's own widget pages, without Home. */
private fun widgetPagesOf(pages: List<LauncherPage>) = pages.filter { it.kind == LauncherPageKind.ROWS && !it.isHome }

private val SINGLE_PAGES = listOf(LauncherPageKind.APP_LIST, LauncherPageKind.APP_GRID, LauncherPageKind.CATEGORIES, LauncherPageKind.SEARCH)

/**
 * The swipes of one Widgets page. A picture of the page with a button on the side each swipe's
 * target lies, saying where it leads; under it the tools to cut the page into areas, then the chosen
 * gesture and its targets as tiles. Pages start with what all pages had before swipes were per page.
 */
@Composable
internal fun SwipeEditor(pageId: Long, home: HomeViewModel = hiltViewModel(), settings: SettingsViewModel = hiltViewModel()) {
    val zoneSet by home.swipeZones.collectAsState()
    val allPages by home.allPages.collectAsState()
    val map by home.pageMap.collectAsState()
    val gestureActions by home.gestureActions.collectAsState()
    val rowsByPage by home.rowsByPage.collectAsState()
    val without by home.pagesWithoutDockPanel.collectAsState()
    val endlessX by home.carouselEndless.collectAsState()
    val endlessY by home.carouselEndlessVertical.collectAsState()
    val apps by settings.labeledApps.collectAsState()
    var direction by rememberSaveable { mutableStateOf(SwipeDirection.UP) }
    var picked by remember { mutableStateOf(ZoneRef(0, false)) }
    var picking by remember { mutableStateOf<GestureActionType?>(null) }

    val shownPage = pageId

    fun zonesOf(d: SwipeDirection) = zoneSet.zonesFor(shownPage, d)
    val zones = zonesOf(direction)
    // The picked area, as long as it is still there; a cut shows only once the new areas are stored.
    val selected = picked.takeIf { it.band <= zones.bands.lastIndex && (!it.right || zones.bands[it.band].split != null) } ?: ZoneRef(0, false)

    fun save(newZones: SwipeZones) {
        // The first change stores the page's swipes, starting from what it had.
        val base = zoneSet.pages[pageId] ?: SwipeDirection.entries.associateWith { zoneSet.zonesFor(pageId, it) }
        home.setSwipeZones(zoneSet.copy(pages = zoneSet.pages + (pageId to (base + (direction to newZones)))))
    }
    // What a zone does on the page shown, by the same rule as the home screen.
    fun meaning(d: SwipeDirection, ref: ZoneRef, z: SwipeZones): SwipeResult {
        val band = z.bands[ref.band]
        val top = z.bands.getOrNull(ref.band - 1)?.bottom ?: 0f
        val split = band.split
        val x = if (split == null) 0.5f else if (ref.right) (split + 1f) / 2f else split / 2f
        val set = zoneSet.copy(pages = zoneSet.pages + (pageId to ((zoneSet.pages[pageId] ?: emptyMap()) + (d to z))))
        return resolveSwipe(d, x, (top + band.bottom) / 2f, set, gestureActions, shownPage, rowsByPage, without.first, without.second, map, endlessX, endlessY)
    }
    @Composable
    fun nextPageName(d: SwipeDirection): String? =
        map.neighbor(shownPage, d.mapDirection, if (d.horizontal) endlessX else endlessY)?.let { pageLabel(it, allPages) }
    val nothing = stringResource(R.string.zones_result_nothing)
    val dockWord = stringResource(R.string.zones_kind_dock)
    val panelWord = stringResource(R.string.zones_kind_panel)
    val toPage = stringResource(R.string.zones_result_page)
    @Composable
    fun resultText(d: SwipeDirection, result: SwipeResult): String = when (result) {
        SwipeResult.ToPage -> nextPageName(d) ?: toPage
        SwipeResult.Dock -> dockWord
        SwipeResult.Panel -> panelWord
        is SwipeResult.Action -> gestureActionSummary(result.action, allPages, apps)
        SwipeResult.Nothing -> nothing
    }
    val areasWord = stringResource(R.string.swipe_areas_short)
    @Composable
    fun directionText(d: SwipeDirection): String {
        val z = zonesOf(d)
        return if (z.isSplit) areasWord else resultText(d, meaning(d, ZoneRef(0, false), z))
    }

    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        val pick: (SwipeDirection) -> Unit = { direction = it; picked = ZoneRef(0, false) }
        DirectionPicture(
            direction = direction,
            textOf = { directionText(it) },
            onPick = pick
        ) { w ->
            ZoneReplica(
                width = w,
                zones = zones,
                direction = direction,
                selected = selected.takeIf { zones.isSplit },
                label = { ref, z -> resultText(direction, meaning(direction, ref, z)) },
                icon = { ref, z -> zoneIcon(meaning(direction, ref, z), direction) },
                onChange = ::save,
                onTapZone = { picked = it }
            )
        }
        Text(
            stringResource(R.string.swipe_neighbors_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp)
        )

        // The tools for the picture: cut the selected area, or put it back together.
        val band = zones.bands[selected.band]
        val bandTop = zones.bands.getOrNull(selected.band - 1)?.bottom ?: 0f
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LayoutButton(Icons.Filled.HorizontalSplit, stringResource(R.string.swipe_cut_across), band.bottom - bandTop >= MIN_ZONE * 2, Modifier.weight(1f)) {
                val middle = snap((bandTop + band.bottom) / 2f)
                save(zones.copy(bands = zones.bands.toMutableList().also { it.add(selected.band, band.copy(bottom = middle)) }))
                picked = ZoneRef(selected.band + 1, false)
            }
            LayoutButton(Icons.Filled.VerticalSplit, stringResource(R.string.swipe_cut_down), band.split == null, Modifier.weight(1f)) {
                save(zones.copy(bands = zones.bands.toMutableList().also { it[selected.band] = band.copy(split = 0.5f, right = band.left) }))
                picked = ZoneRef(selected.band, true)
            }
            LayoutButton(Icons.AutoMirrored.Filled.CallMerge, stringResource(R.string.swipe_merge), zones.isSplit, Modifier.weight(1f)) {
                val current = zones.actionOf(selected)
                if (band.split != null) {
                    save(zones.copy(bands = zones.bands.toMutableList().also { it[selected.band] = band.copy(left = current, split = null, right = null) }))
                } else {
                    val rest = zones.bands.toMutableList().also { it.removeAt(selected.band) }
                    save(SwipeZones(rest.dropLast(1) + rest.last().copy(bottom = 1f)))
                }
                picked = ZoneRef(0, false)
            }
        }
        if (zones.isSplit) Text(
            stringResource(R.string.swipe_areas_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp)
        )

        // The gesture chosen above, with its area, then where it leads.
        val areaNumber = zones.bands.take(selected.band).map { if (it.split != null) 2 else 1 }.sum() + (if (selected.right) 2 else 1)
        Column(Modifier.padding(start = 4.dp, top = 4.dp)) {
            Text(stringResource(R.string.swipe_chosen_gesture), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            Text(
                directionLabel(direction) + if (zones.isSplit) " " + stringResource(R.string.swipe_area_n, areaNumber) else "",
                style = MaterialTheme.typography.titleMedium
            )
        }
        SettingsGroupLabel(stringResource(R.string.swipe_chosen_target))
        val pageThere = nextPageName(direction)
        if (!zones.isSplit && pageThere != null) {
            PageWinsCard(pageThere, directionIcon(direction))
        } else {
            val current = zones.actionOf(selected)
            val standard = resultText(direction, meaning(direction, selected, zones.with(selected, ZoneAction.AUTO)))
            val onThePage = buildList {
                if (zones.isSplit) add(TargetOption(stringResource(R.string.zones_kind_map), null, current.kind == ZoneKind.MAP, iconBadge(Icons.Filled.ViewCarousel)) { save(zones.with(selected, ZoneAction(ZoneKind.MAP))) })
                // This page's own Dock and Panel, where they are on.
                if (direction == SwipeDirection.UP && com.bisc.flauncher.ui.home.dockOnPage(com.bisc.flauncher.ui.home.dockOf(rowsByPage, pageId), pageId, without.first)) add(TargetOption(dockWord, null, current.kind == ZoneKind.DOCK, iconBadge(Icons.Filled.VerticalAlignBottom)) { save(zones.with(selected, ZoneAction(ZoneKind.DOCK))) })
                if (direction == SwipeDirection.DOWN && com.bisc.flauncher.ui.home.panelOnPage(com.bisc.flauncher.ui.home.panelOf(rowsByPage, pageId), pageId, without.second)) add(TargetOption(panelWord, null, current.kind == ZoneKind.PANEL, iconBadge(Icons.Filled.VerticalAlignTop)) { save(zones.with(selected, ZoneAction(ZoneKind.PANEL))) })
            }
            val groups = listOf(
                TargetGroup(null, listOf(TargetOption(stringResource(R.string.zones_kind_auto), standard, current.kind == ZoneKind.AUTO, iconBadge(Icons.Filled.AutoMode)) { save(zones.with(selected, ZoneAction.AUTO)) })),
                TargetGroup(stringResource(R.string.target_group_screen), onThePage)
            ) + actionGroups(
                current = current.action.takeIf { current.kind == ZoneKind.ACTION },
                pages = allPages,
                apps = apps,
                onPick = { save(zones.with(selected, ZoneAction(ZoneKind.ACTION, it))) },
                onNeedsPick = { picking = it }
            )
            TargetGrid(groups)
        }
        if (!zones.isPlain) OutlinedButton(onClick = { save(SwipeZones.PLAIN); picked = ZoneRef(0, false) }, modifier = Modifier.align(Alignment.CenterHorizontally)) {
            Text(stringResource(R.string.swipe_reset_direction, directionLabel(direction)))
        }
    }

    picking?.let { type ->
        ActionTargetPicker(type, onPicked = { save(zones.with(selected, ZoneAction(ZoneKind.ACTION, it))); picking = null }, onDismiss = { picking = null })
    }
}

/** A page lying that way on the cross: every swipe goes there unless the page is cut into areas. */
@Composable
private fun PageWinsCard(page: String, icon: ImageVector) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(MaterialTheme.colorScheme.secondaryContainer).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.size(28.dp))
        Column {
            Text(stringResource(R.string.swipe_page_lies, page), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSecondaryContainer)
            Text(stringResource(R.string.swipe_page_wins), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSecondaryContainer)
        }
    }
}

/**
 * The page in small with a button on each side, each tied to the page by a short line. The button of
 * the chosen way and its line are in the accent color.
 */
@Composable
private fun DirectionPicture(
    direction: SwipeDirection,
    textOf: @Composable (SwipeDirection) -> String,
    onPick: (SwipeDirection) -> Unit,
    page: @Composable (Dp) -> Unit
) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val w = (maxWidth - SIDE_PILL * 2 - LINK * 2 - 8.dp).coerceIn(110.dp, 160.dp)
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            // Each button sits where its target is, as in the page cross: swiping down brings what lies
            // above (a page there, the Panel), swiping left what lies to the right.
            DirectionPill(SwipeDirection.DOWN, direction, textOf(SwipeDirection.DOWN), Modifier.width(w + 24.dp), onPick)
            Link(vertical = true, on = direction == SwipeDirection.DOWN)
            Row(verticalAlignment = Alignment.CenterVertically) {
                DirectionPill(SwipeDirection.RIGHT, direction, textOf(SwipeDirection.RIGHT), Modifier.width(SIDE_PILL), onPick)
                Link(vertical = false, on = direction == SwipeDirection.RIGHT)
                page(w)
                Link(vertical = false, on = direction == SwipeDirection.LEFT)
                DirectionPill(SwipeDirection.LEFT, direction, textOf(SwipeDirection.LEFT), Modifier.width(SIDE_PILL), onPick)
            }
            Link(vertical = true, on = direction == SwipeDirection.UP)
            DirectionPill(SwipeDirection.UP, direction, textOf(SwipeDirection.UP), Modifier.width(w + 24.dp), onPick)
        }
    }
}

@Composable
private fun Link(vertical: Boolean, on: Boolean) {
    val color = if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
    Box(Modifier.then(if (vertical) Modifier.size(3.dp, LINK) else Modifier.size(LINK, 3.dp)).background(color))
}

/** One way to swipe: its arrow and where it leads. Up and down lie flat, left and right stand. */
@Composable
private fun DirectionPill(d: SwipeDirection, current: SwipeDirection, text: String, modifier: Modifier, onPick: (SwipeDirection) -> Unit) {
    val on = d == current
    val shape = RoundedCornerShape(16.dp)
    val bg = if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest
    val ink = if (on) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
    val body = modifier.clip(shape).background(bg).selectable(selected = on, role = Role.RadioButton) { onPick(d) }
    CompositionLocalProvider(LocalContentColor provides ink) {
        if (d.horizontal) Column(
            body.heightIn(min = 76.dp).padding(horizontal = 6.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically)
        ) {
            Icon(directionIcon(d), contentDescription = directionLabel(d), modifier = Modifier.size(24.dp))
            com.bisc.flauncher.ui.FitText(text, style = MaterialTheme.typography.labelLarge, color = ink, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        } else Row(
            body.height(48.dp).padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
        ) {
            Icon(directionIcon(d), contentDescription = directionLabel(d), modifier = Modifier.size(22.dp))
            Box(Modifier.weight(1f, fill = false)) {
                com.bisc.flauncher.ui.FitText(text, style = MaterialTheme.typography.labelLarge, color = ink)
            }
        }
    }
}

/** The screen in small with its areas; borders between them can be dragged, an area tapped to pick it. */
@Composable
private fun ZoneReplica(
    width: Dp,
    zones: SwipeZones,
    direction: SwipeDirection,
    selected: ZoneRef?,
    label: @Composable (ZoneRef, SwipeZones) -> String,
    icon: (ZoneRef, SwipeZones) -> ImageVector,
    onChange: (SwipeZones) -> Unit,
    onTapZone: (ZoneRef) -> Unit
) {
    // While a border is held, the areas follow it here and are stored once it is let go.
    var working by remember(zones) { mutableStateOf(zones) }
    val config = LocalConfiguration.current
    val aspect = config.screenWidthDp.toFloat() / config.screenHeightDp.coerceAtLeast(1)
    val w = width
    val h = w / aspect.coerceIn(0.35f, 1f)
    val density = LocalDensity.current
    val hPx = with(density) { h.toPx() }
    val wPx = with(density) { w.toPx() }
    val edge = SYSTEM_EDGE * (h.value / config.screenHeightDp.coerceAtLeast(1))
    val editable = selected != null
    Box(
        Modifier.size(w, h).clip(RoundedCornerShape(22.dp)).background(MaterialTheme.colorScheme.surfaceContainerHighest)
            .border(2.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(22.dp))
    ) {
        var top = 0f
        working.bands.forEachIndexed { i, band ->
            val bandTop = top
            val bandH = band.bottom - bandTop
            val split = band.split
            listOfNotNull(ZoneRef(i, false), split?.let { ZoneRef(i, true) }).forEach { ref ->
                val left = if (ref.right) split!! else 0f
                val right = if (split != null && !ref.right) split else 1f
                ZoneCell(
                    text = label(ref, working),
                    icon = icon(ref, working),
                    picked = ref == selected,
                    modifier = Modifier
                        .offset(w * left, h * bandTop)
                        .size(w * (right - left), h * bandH)
                        .padding(2.dp)
                        .clickable(enabled = editable) { onTapZone(ref) }
                )
            }
            // The border inside the band: left and right part.
            if (split != null && editable) DragHandle(
                vertical = true,
                modifier = Modifier.offset(w * split - 14.dp, h * bandTop).size(28.dp, h * bandH),
                onDrag = { dx ->
                    val next = (working.bands[i].split ?: 0.5f) + dx / wPx
                    working = working.copy(bands = working.bands.toMutableList().also { it[i] = it[i].copy(split = next.coerceIn(MIN_ZONE, 1f - MIN_ZONE)) })
                },
                onEnd = { working = working.copy(bands = working.bands.map { b -> b.copy(split = b.split?.let(::snap)) }); onChange(working) },
                onStep = { d ->
                    val next = snap((working.bands[i].split ?: 0.5f) + d * ZONE_STEP).coerceIn(MIN_ZONE, 1f - MIN_ZONE)
                    onChange(working.copy(bands = working.bands.toMutableList().also { it[i] = it[i].copy(split = next) }))
                }
            )
            top = band.bottom
        }
        // The borders between bands.
        if (editable) working.bands.dropLast(1).forEachIndexed { i, band ->
            DragHandle(
                vertical = false,
                modifier = Modifier.offset(0.dp, h * band.bottom - 14.dp).size(w, 28.dp),
                onDrag = { dy ->
                    val above = working.bands.getOrNull(i - 1)?.bottom ?: 0f
                    val below = working.bands[i + 1].bottom
                    val next = (working.bands[i].bottom + dy / hPx).coerceIn(above + MIN_ZONE, below - MIN_ZONE)
                    working = working.copy(bands = working.bands.toMutableList().also { it[i] = it[i].copy(bottom = next) })
                },
                onEnd = {
                    working = working.copy(bands = working.bands.mapIndexed { j, b -> if (j == working.bands.lastIndex) b else b.copy(bottom = snap(b.bottom)) })
                    onChange(working)
                },
                onStep = { d ->
                    val above = working.bands.getOrNull(i - 1)?.bottom ?: 0f
                    val below = working.bands[i + 1].bottom
                    val next = snap(working.bands[i].bottom + d * ZONE_STEP).coerceIn(above + MIN_ZONE, below - MIN_ZONE)
                    onChange(working.copy(bands = working.bands.toMutableList().also { it[i] = it[i].copy(bottom = next) }))
                }
            )
        }
        // Android's own edges, where a swipe is the system's.
        val strip = Color.Black.copy(alpha = 0.35f)
        Box(Modifier.fillMaxWidth().height(edge).background(strip))
        Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(edge).background(strip))
        if (direction.horizontal) {
            Box(Modifier.width(edge).fillMaxSize().background(strip))
            Box(Modifier.align(Alignment.CenterEnd).width(edge).fillMaxSize().background(strip))
        }
    }
}

@Composable
private fun ZoneCell(text: String, icon: ImageVector, picked: Boolean, modifier: Modifier) {
    val color = if (picked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
    Box(
        modifier.clip(RoundedCornerShape(14.dp)).background(color.copy(alpha = if (picked) 0.3f else 0.12f))
            .border(if (picked) 2.5.dp else 1.dp, color, RoundedCornerShape(14.dp)),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(4.dp)) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(20.dp))
            Text(text, style = MaterialTheme.typography.labelSmall, maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun LayoutButton(icon: ImageVector, label: String, enabled: Boolean, modifier: Modifier, onClick: () -> Unit) {
    FilledTonalButton(onClick = onClick, enabled = enabled, modifier = modifier.height(64.dp), contentPadding = androidx.compose.foundation.layout.PaddingValues(4.dp)) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(22.dp))
            com.bisc.flauncher.ui.FitText(label, style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
private fun DragHandle(vertical: Boolean, modifier: Modifier, onDrag: (Float) -> Unit, onEnd: () -> Unit, onStep: (Int) -> Unit) {
    // Without dragging: TalkBack moves the border a step at a time.
    val back = stringResource(if (vertical) R.string.swipe_border_left else R.string.swipe_border_up)
    val forth = stringResource(if (vertical) R.string.swipe_border_right else R.string.swipe_border_down)
    val name = stringResource(R.string.swipe_border)
    Box(
        modifier.semantics {
            contentDescription = name
            customActions = listOf(
                androidx.compose.ui.semantics.CustomAccessibilityAction(back) { onStep(-1); true },
                androidx.compose.ui.semantics.CustomAccessibilityAction(forth) { onStep(1); true }
            )
        }.pointerInput(vertical) {
            detectDragGestures(onDragEnd = onEnd, onDragCancel = onEnd) { change, amount ->
                change.consume()
                onDrag(if (vertical) amount.x else amount.y)
            }
        },
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier.then(if (vertical) Modifier.size(6.dp, 36.dp) else Modifier.size(36.dp, 6.dp))
                .clip(CircleShape).background(MaterialTheme.colorScheme.onSurface)
        )
    }
}

// ---- Targets as tiles ----

/** One target: a symbol, its name, what is picked for it, and whether it is the one in use. */
internal class TargetOption(
    val label: String,
    val sub: String?,
    val selected: Boolean,
    val leading: @Composable (Boolean) -> Unit,
    val onClick: () -> Unit
)

internal class TargetGroup(val title: String?, val options: List<TargetOption>)

internal fun iconBadge(icon: ImageVector): @Composable (Boolean) -> Unit = { on ->
    Box(
        Modifier.size(38.dp).clip(CircleShape).background(if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest),
        contentAlignment = Alignment.Center
    ) { Icon(icon, contentDescription = null, tint = if (on) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(20.dp)) }
}

/** A page's own symbol on its own color, as on the cross. */
private fun pageBadge(page: LauncherPage): @Composable (Boolean) -> Unit = {
    val glyph = page.iconGlyph?.let { runCatching { PageIconGlyph.valueOf(it) }.getOrNull() } ?: PageIconGlyph.forPageKind(page.kind)
    val bg = page.iconBackgroundColor?.let { Color(it) } ?: com.bisc.flauncher.ui.home.dock.pageDefaultColor(page, glyph)
    val tint = page.iconColor?.let { Color(it) } ?: Color.White
    Box(Modifier.size(38.dp).clip(RoundedCornerShape(11.dp)).background(bg), contentAlignment = Alignment.Center) {
        PageIconGlyphImage(glyph = glyph, tint = tint, modifier = Modifier.size(20.dp))
    }
}

/** The targets in groups, two tiles a line ([perRow] 1: one wide tile each); a group of one is one wide tile. */
@Composable
internal fun TargetGrid(groups: List<TargetGroup>, perRow: Int = 2) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        groups.filter { it.options.isNotEmpty() }.forEach { group ->
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                group.title?.let {
                    Text(it, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary, modifier = Modifier.padding(start = 4.dp))
                }
                if (group.options.size == 1 || perRow == 1) group.options.forEach { TargetTile(it, Modifier.fillMaxWidth()) }
                else group.options.chunked(2).forEach { pair ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        pair.forEach { TargetTile(it, Modifier.weight(1f)) }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun TargetTile(option: TargetOption, modifier: Modifier) {
    val shape = RoundedCornerShape(16.dp)
    val on = option.selected
    Row(
        modifier
            .heightIn(min = 64.dp)
            .clip(shape)
            .background(if (on) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer)
            .then(if (on) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, shape) else Modifier)
            .selectable(selected = on, role = Role.RadioButton, onClick = option.onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        option.leading(on)
        Column(Modifier.weight(1f)) {
            com.bisc.flauncher.ui.FitText(
                option.label,
                style = MaterialTheme.typography.titleSmall,
                color = if (on) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
            )
            option.sub?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        if (on) Icon(Icons.Filled.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
    }
}

/**
 * The actions any gesture can have, as groups: the pages of their own first, then the rest. [current]
 * is the action in use (null = none of these); [onNeedsPick] asks for the app, shortcut, page or
 * category first.
 */
@Composable
internal fun actionGroups(
    current: GestureAction?,
    pages: List<LauncherPage>,
    apps: List<AppInfo>,
    onPick: (GestureAction) -> Unit,
    onNeedsPick: (GestureActionType) -> Unit
): List<TargetGroup> {
    // Home and the pages there is only one of each get a tile; the user's own widget pages share one.
    val singles = listOfNotNull(pages.find { it.isHome }) + SINGLE_PAGES.mapNotNull { kind -> pages.find { it.kind == kind } }
    val widgetPages = widgetPagesOf(pages)
    val pageId = current?.takeIf { it.type == GestureActionType.PAGE }?.payload?.toLongOrNull()
    val widgetPage = pageId?.let { id -> widgetPages.find { it.id == id } }
    val type = current?.type
    @Composable
    fun picked(t: GestureActionType): String? = current?.takeIf { it.type == t && it.payload != null }?.let { gestureActionSummary(it, pages, apps) }
    val pageOptions = singles.map { page ->
        TargetOption(pageLabel(page, pages), null, pageId == page.id, pageBadge(page)) { onPick(GestureAction(GestureActionType.PAGE, page.id.toString())) }
    } + listOfNotNull(
        if (widgetPages.isEmpty()) null
        else TargetOption(stringResource(R.string.target_widget_pages), widgetPage?.let { pageLabel(it, pages) }, widgetPage != null, iconBadge(Icons.Filled.Dashboard)) { onNeedsPick(GestureActionType.PAGE) }
    )
    val actions = listOf(
        TargetOption(stringResource(R.string.target_app), picked(GestureActionType.APP), type == GestureActionType.APP, iconBadge(Icons.Filled.Apps)) { onNeedsPick(GestureActionType.APP) },
        TargetOption(stringResource(R.string.target_shortcut), null, type == GestureActionType.SHORTCUT, iconBadge(Icons.Filled.Shortcut)) { onNeedsPick(GestureActionType.SHORTCUT) },
        TargetOption(stringResource(R.string.target_category), picked(GestureActionType.CATEGORY), type == GestureActionType.CATEGORY, iconBadge(Icons.Filled.Category)) { onNeedsPick(GestureActionType.CATEGORY) },
        TargetOption(stringResource(R.string.target_notifications), null, type == GestureActionType.NOTIFICATIONS, iconBadge(Icons.Filled.Notifications)) { onPick(GestureAction(GestureActionType.NOTIFICATIONS)) },
        TargetOption(stringResource(R.string.target_quick_settings), null, type == GestureActionType.QUICK_SETTINGS, iconBadge(Icons.Filled.Tune)) { onPick(GestureAction(GestureActionType.QUICK_SETTINGS)) },
        TargetOption(stringResource(R.string.target_settings), null, type == GestureActionType.SETTINGS, iconBadge(Icons.Filled.Settings)) { onPick(GestureAction(GestureActionType.SETTINGS)) },
        TargetOption(stringResource(R.string.zones_result_nothing), null, type == GestureActionType.NONE, iconBadge(Icons.Filled.Block)) { onPick(GestureAction.NONE) }
    )
    return listOf(
        TargetGroup(stringResource(R.string.target_group_pages), pageOptions),
        TargetGroup(stringResource(R.string.target_group_actions), actions)
    )
}

/** A gesture's target, chosen from the tiles in a sheet. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun GestureTargetSheet(title: String, current: GestureAction, onPick: (GestureAction) -> Unit, onDismiss: () -> Unit) {
    val settings: SettingsViewModel = hiltViewModel()
    val pages by settings.allPages.collectAsState()
    val apps by settings.labeledApps.collectAsState()
    var picking by remember { mutableStateOf<GestureActionType?>(null) }
    ModalBottomSheet(sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), onDismissRequest = onDismiss) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(title, style = MaterialTheme.typography.headlineSmall)
            TargetGrid(actionGroups(current, pages, apps, onPick = onPick, onNeedsPick = { picking = it }))
        }
    }
    picking?.let { type ->
        ActionTargetPicker(type, onPicked = { picking = null; onPick(it) }, onDismiss = { picking = null })
    }
}

/** The app, shortcut, page or category an action goes to, picked in the sheet that fits. */
@Composable
internal fun ActionTargetPicker(type: GestureActionType, onPicked: (GestureAction) -> Unit, onDismiss: () -> Unit) {
    val settings: SettingsViewModel = hiltViewModel()
    when (type) {
        GestureActionType.APP -> {
            val apps by settings.labeledApps.collectAsState()
            com.bisc.flauncher.ui.home.dock.ShortcutSourceAppSheet(
                apps = apps, loadIcon = settings::loadIcon,
                onAppSelected = { app -> onPicked(GestureAction(GestureActionType.APP, app.componentName.flattenToString())) },
                onDismiss = onDismiss
            )
        }
        GestureActionType.PAGE -> {
            val pages by settings.allPages.collectAsState()
            // Only the user's own widget pages: Home and the others have tiles of their own.
            com.bisc.flauncher.ui.home.dock.PagePickerSheet(
                pages = widgetPagesOf(pages),
                onPageSelected = { page -> onPicked(GestureAction(GestureActionType.PAGE, page.id.toString())) },
                onDismiss = onDismiss,
                title = stringResource(R.string.target_widget_pages)
            )
        }
        GestureActionType.CATEGORY -> {
            val categories by settings.categories.collectAsState()
            CategoryPickerSheet(
                categories = categories,
                onSelect = { c -> onPicked(GestureAction(GestureActionType.CATEGORY, c.id.toString())) },
                onDismiss = onDismiss,
                onCreate = { name -> settings.addCategory(name) { id -> onPicked(GestureAction(GestureActionType.CATEGORY, id.toString())) } }
            )
        }
        GestureActionType.SHORTCUT -> {
            val apps by settings.labeledApps.collectAsState()
            val forApp by settings.shortcutPickerForApp.collectAsState()
            val shortcuts by settings.availableShortcuts.collectAsState()
            val app = forApp
            if (app == null) com.bisc.flauncher.ui.home.dock.ShortcutSourceAppSheet(
                apps = com.bisc.flauncher.util.ProfileComponents.ownOnly(apps),
                loadIcon = settings::loadIcon,
                onAppSelected = settings::selectShortcutSourceApp,
                onDismiss = onDismiss
            ) else com.bisc.flauncher.ui.home.dock.AppShortcutPickerDialog(
                appLabel = app.label,
                shortcuts = shortcuts,
                loadIcon = settings::loadShortcutIcon,
                onShortcutSelected = { info ->
                    settings.dismissShortcutPicker()
                    onPicked(GestureAction(GestureActionType.SHORTCUT, "${info.`package`}|${info.id}"))
                },
                onDismiss = { settings.dismissShortcutPicker(); onDismiss() }
            )
        }
        else -> onDismiss()
    }
}

/** Where every way of swiping leads on page [pageId], in one line: "↑ App list · ↓ Panel · …". */
@Composable
internal fun swipeSummary(pageId: Long, home: HomeViewModel, settings: SettingsViewModel): String {
    val zoneSet by home.swipeZones.collectAsState()
    val allPages by home.allPages.collectAsState()
    val map by home.pageMap.collectAsState()
    val gestureActions by home.gestureActions.collectAsState()
    val rowsByPage by home.rowsByPage.collectAsState()
    val without by home.pagesWithoutDockPanel.collectAsState()
    val endlessX by home.carouselEndless.collectAsState()
    val endlessY by home.carouselEndlessVertical.collectAsState()
    val apps by settings.labeledApps.collectAsState()
    val areas = stringResource(R.string.swipe_areas_short)
    val nothing = stringResource(R.string.zones_result_nothing)
    val toPage = stringResource(R.string.zones_result_page)
    val parts = SwipeDirection.entries.map { d ->
        val z = zoneSet.zonesFor(pageId, d)
        val text = if (z.isSplit) areas else when (val r = resolveSwipe(d, 0.5f, 0.5f, zoneSet, gestureActions, pageId, rowsByPage, without.first, without.second, map, endlessX, endlessY)) {
            SwipeResult.ToPage -> map.neighbor(pageId, d.mapDirection, if (d.horizontal) endlessX else endlessY)?.let { pageLabel(it, allPages) } ?: toPage
            SwipeResult.Dock -> stringResource(R.string.zones_kind_dock)
            SwipeResult.Panel -> stringResource(R.string.zones_kind_panel)
            is SwipeResult.Action -> gestureActionSummary(r.action, allPages, apps)
            SwipeResult.Nothing -> nothing
        }
        arrowOf(d) + " " + text
    }
    return parts.joinToString(" · ")
}

private fun arrowOf(d: SwipeDirection) = when (d) {
    SwipeDirection.UP -> "↑"
    SwipeDirection.DOWN -> "↓"
    SwipeDirection.LEFT -> "←"
    SwipeDirection.RIGHT -> "→"
}

private fun zoneIcon(result: SwipeResult, direction: SwipeDirection): ImageVector = when (result) {
    SwipeResult.ToPage -> directionIcon(direction)
    SwipeResult.Dock -> Icons.Filled.VerticalAlignBottom
    SwipeResult.Panel -> Icons.Filled.VerticalAlignTop
    is SwipeResult.Action -> Icons.Filled.TouchApp
    SwipeResult.Nothing -> Icons.Filled.Block
}

private fun directionIcon(d: SwipeDirection): ImageVector = when (d) {
    SwipeDirection.UP -> Icons.Filled.SwipeUp
    SwipeDirection.DOWN -> Icons.Filled.SwipeDown
    SwipeDirection.LEFT -> Icons.Filled.SwipeLeft
    SwipeDirection.RIGHT -> Icons.Filled.SwipeRight
}

@Composable
private fun directionLabel(d: SwipeDirection): String = stringResource(when (d) {
    SwipeDirection.UP -> R.string.settings_gesture_swipe_up
    SwipeDirection.DOWN -> R.string.settings_gesture_swipe_down
    SwipeDirection.LEFT -> R.string.zones_swipe_left
    SwipeDirection.RIGHT -> R.string.zones_swipe_right
})

/** The symbol for swiping as a whole, for headings. */
internal val SwipeIcon: ImageVector get() = Icons.Filled.Swipe
