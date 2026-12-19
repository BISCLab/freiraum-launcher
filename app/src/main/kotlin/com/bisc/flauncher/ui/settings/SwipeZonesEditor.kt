package com.bisc.flauncher.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CallMerge
import androidx.compose.material.icons.filled.HorizontalSplit
import androidx.compose.material.icons.filled.Swipe
import androidx.compose.material.icons.filled.SwipeDown
import androidx.compose.material.icons.filled.SwipeLeft
import androidx.compose.material.icons.filled.SwipeRight
import androidx.compose.material.icons.filled.SwipeUp
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.VerticalSplit
import androidx.compose.material.icons.filled.ViewQuilt
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconToggleButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.bisc.flauncher.R
import com.bisc.flauncher.data.model.GestureAction
import com.bisc.flauncher.data.model.GestureActionType
import com.bisc.flauncher.data.model.LauncherPageKind
import com.bisc.flauncher.data.model.PageRowType
import com.bisc.flauncher.data.model.SwipeDirection
import com.bisc.flauncher.data.model.SwipeZoneSet
import com.bisc.flauncher.data.model.SwipeZones
import com.bisc.flauncher.data.model.ZoneAction
import com.bisc.flauncher.data.model.ZoneBand
import com.bisc.flauncher.data.model.ZoneKind
import com.bisc.flauncher.ui.home.HomeViewModel
import com.bisc.flauncher.ui.home.SwipeResult
import com.bisc.flauncher.ui.home.resolveSwipe
import com.bisc.flauncher.ui.pageLabel
import kotlin.math.roundToInt

/** Zones are moved in steps of this share of the screen, and are never thinner than [MIN_ZONE]. */
private const val ZONE_STEP = 0.05f
private const val MIN_ZONE = 0.1f
/** Android's own edge strips: at the top and bottom always, at the sides its Back gesture. */
private val SYSTEM_EDGE = 24.dp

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

/** What a swipe or a zone leads to, as one list for the screen. */
private enum class Target(val type: GestureActionType? = null) {
    STANDARD, NEXT_PAGE, PANEL, DOCK,
    APP(GestureActionType.APP), SHORTCUT(GestureActionType.SHORTCUT), PAGE(GestureActionType.PAGE), CATEGORY(GestureActionType.CATEGORY),
    NOTIFICATIONS(GestureActionType.NOTIFICATIONS), QUICK_SETTINGS(GestureActionType.QUICK_SETTINGS), SETTINGS(GestureActionType.SETTINGS),
    NOTHING(GestureActionType.NONE)
}

private fun ZoneAction.target(): Target = when (kind) {
    ZoneKind.AUTO -> Target.STANDARD
    ZoneKind.MAP -> Target.NEXT_PAGE
    ZoneKind.PANEL -> Target.PANEL
    ZoneKind.DOCK -> Target.DOCK
    ZoneKind.ACTION -> Target.entries.firstOrNull { it.type != null && it.type == action?.type } ?: Target.NOTHING
}

/**
 * Swiping on the start screen, on a picture of it: the four arrows choose the way, below is where
 * it leads. Split into areas, each area has its own target; how the screen is cut is its own block,
 * apart from the targets. A page lying that way on the cross wins for the whole screen.
 */
@Composable
internal fun SwipeSection(startOpen: Boolean, home: HomeViewModel = hiltViewModel(), settings: SettingsViewModel = hiltViewModel()) {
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
    /** Null: all Widgets pages. */
    var pageId by remember { mutableStateOf<Long?>(null) }
    var selected by remember { mutableStateOf(ZoneRef(0, false)) }
    var picking by remember { mutableStateOf<GestureActionType?>(null) }

    val homePage = map.home
    val homeRows = rowsByPage[homePage?.id].orEmpty()
    val dock = homeRows.find { it.type == PageRowType.SEARCH_BAR }
    val panel = homeRows.find { it.type == PageRowType.PANEL }
    val widgetPages = map.placed.values.filter { it.kind == LauncherPageKind.ROWS }.sortedBy { it.orderIndex }
    val ownZones = pageId?.let { zoneSet.pages[it] } != null
    val shownPage = pageId ?: homePage?.id ?: -1L
    val scopeId = if (pageId != null && ownZones) pageId!! else -1L
    val editable = pageId == null || ownZones

    fun zonesOf(d: SwipeDirection) = zoneSet.zonesFor(scopeId, d)
    val zones = zonesOf(direction)
    if (selected.band > zones.bands.lastIndex || (selected.right && zones.bands[selected.band].split == null)) selected = ZoneRef(0, false)

    fun save(newZones: SwipeZones) {
        val id = pageId
        home.setSwipeZones(
            if (id == null) zoneSet.copy(global = zoneSet.global + (direction to newZones))
            else zoneSet.copy(pages = zoneSet.pages + (id to ((zoneSet.pages[id] ?: emptyMap()) + (direction to newZones))))
        )
    }
    // What a zone does on the page shown, by the same rule as the home screen.
    fun meaning(d: SwipeDirection, ref: ZoneRef, z: SwipeZones): SwipeResult {
        val band = z.bands[ref.band]
        val top = z.bands.getOrNull(ref.band - 1)?.bottom ?: 0f
        val split = band.split
        val x = if (split == null) 0.5f else if (ref.right) (split + 1f) / 2f else split / 2f
        val set = if (pageId != null && ownZones) zoneSet.copy(pages = zoneSet.pages + (pageId!! to ((zoneSet.pages[pageId!!] ?: emptyMap()) + (d to z))))
            else SwipeZoneSet(global = zoneSet.global + (d to z))
        return resolveSwipe(d, x, (top + band.bottom) / 2f, set, gestureActions, shownPage, dock, panel, without.first, without.second, map, endlessX, endlessY)
    }
    @Composable
    fun nextPageName(d: SwipeDirection): String? =
        map.neighbor(shownPage, d.mapDirection, if (d.horizontal) endlessX else endlessY)?.let { pageLabel(it, allPages) }
    val nothing = stringResource(R.string.zones_result_nothing)
    val dockWord = stringResource(R.string.zones_kind_dock)
    val panelWord = stringResource(R.string.zones_kind_panel)
    val areasWord = stringResource(R.string.swipe_areas_short)
    val toPage = stringResource(R.string.zones_result_page)
    @Composable
    fun resultText(d: SwipeDirection, result: SwipeResult): String = when (result) {
        SwipeResult.ToPage -> nextPageName(d) ?: toPage
        SwipeResult.Dock -> dockWord
        SwipeResult.Panel -> panelWord
        is SwipeResult.Action -> gestureActionSummary(result.action, allPages, apps)
        SwipeResult.Nothing -> nothing
    }

    val summary = buildString {
        for (d in SwipeDirection.entries) {
            val z = zonesOf(d)
            if (isNotEmpty()) append(" · ")
            append(arrowOf(d)).append(' ').append(if (z.isSplit) areasWord else resultText(d, meaning(d, ZoneRef(0, false), z)))
        }
    }

    TreeFrame(stringResource(R.string.pages_swiping), Icons.Filled.Swipe, { summary }, null, null, startOpen, keepComposed = false) {
        Column(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            // For whom: every Widgets page, or one with areas of its own.
            if (widgetPages.size > 1) Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = pageId == null, onClick = { pageId = null }, label = { Text(stringResource(R.string.zones_all_pages)) })
                widgetPages.forEach { page ->
                    FilterChip(selected = pageId == page.id, onClick = { pageId = page.id }, label = { Text(pageLabel(page, allPages)) })
                }
            }
            pageId?.let { id ->
                SettingsPreferenceGroup {
                    SettingsPreference(
                        icon = null,
                        title = stringResource(R.string.zones_own),
                        info = stringResource(R.string.zones_own_info),
                        onClick = null,
                        trailing = {
                            Switch(checked = ownZones, onCheckedChange = { on ->
                                home.setSwipeZones(
                                    if (on) zoneSet.copy(pages = zoneSet.pages + (id to SwipeDirection.entries.associateWith { zoneSet.zonesFor(-1L, it) }))
                                    else zoneSet.copy(pages = zoneSet.pages - id)
                                )
                            })
                        }
                    )
                }
            }

            // The picture with an arrow on each side.
            val pick: (SwipeDirection) -> Unit = { direction = it; selected = ZoneRef(0, false) }
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                DirectionArrow(SwipeDirection.UP, direction, pick)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    DirectionArrow(SwipeDirection.LEFT, direction, pick)
                    ZoneReplica(
                        zones = zones,
                        direction = direction,
                        selected = selected.takeIf { zones.isSplit },
                        editable = editable && zones.isSplit,
                        label = { ref, z -> resultText(direction, meaning(direction, ref, z)) },
                        icon = { ref, z -> zoneIcon(meaning(direction, ref, z), direction) },
                        onChange = ::save,
                        onTapZone = { selected = it }
                    )
                    DirectionArrow(SwipeDirection.RIGHT, direction, pick)
                }
                DirectionArrow(SwipeDirection.DOWN, direction, pick)
                Text(directionLabel(direction), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.secondary, textAlign = TextAlign.Center)
            }

            // How the screen is cut: on its own, apart from where each part leads.
            if (editable) SettingsPreferenceGroup {
                SettingsPreference(
                    icon = Icons.Filled.ViewQuilt,
                    title = stringResource(R.string.swipe_split),
                    info = stringResource(R.string.zones_info),
                    onClick = null,
                    checked = zones.isSplit,
                    trailing = {
                        Switch(checked = zones.isSplit, onCheckedChange = { on ->
                            val current = zones.actionOf(selected)
                            save(if (on) SwipeZones(listOf(ZoneBand(0.5f, current), ZoneBand(1f, current))) else SwipeZones(listOf(ZoneBand(1f, current))))
                            selected = ZoneRef(0, false)
                        })
                    }
                )
                if (zones.isSplit) {
                    val band = zones.bands[selected.band]
                    val bandTop = zones.bands.getOrNull(selected.band - 1)?.bottom ?: 0f
                    Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        LayoutButton(Icons.Filled.HorizontalSplit, stringResource(R.string.swipe_cut_across), band.bottom - bandTop >= MIN_ZONE * 2, Modifier.weight(1f)) {
                            val middle = snap((bandTop + band.bottom) / 2f)
                            save(zones.copy(bands = zones.bands.toMutableList().also { it.add(selected.band, band.copy(bottom = middle)) }))
                        }
                        LayoutButton(Icons.Filled.VerticalSplit, stringResource(R.string.swipe_cut_down), band.split == null, Modifier.weight(1f)) {
                            save(zones.copy(bands = zones.bands.toMutableList().also { it[selected.band] = band.copy(split = 0.5f, right = band.left) }))
                        }
                        LayoutButton(Icons.Filled.CallMerge, stringResource(R.string.swipe_merge), true, Modifier.weight(1f)) {
                            val current = zones.actionOf(selected)
                            if (band.split != null) {
                                save(zones.copy(bands = zones.bands.toMutableList().also { it[selected.band] = band.copy(left = current, split = null, right = null) }))
                            } else {
                                val rest = zones.bands.toMutableList().also { it.removeAt(selected.band) }
                                save(SwipeZones(rest.dropLast(1) + rest.last().copy(bottom = 1f)))
                            }
                            selected = ZoneRef(0, false)
                        }
                    }
                }
            }

            // Where the swipe, or the picked area, leads.
            val current = zones.actionOf(selected)
            val pageThere = nextPageName(direction)
            val areaNumber = zones.bands.take(selected.band).map { if (it.split != null) 2 else 1 }.sum() + (if (selected.right) 2 else 1)
            SettingsPreferenceGroup(
                title = if (zones.isSplit) stringResource(R.string.swipe_target_area, areaNumber) else stringResource(R.string.swipe_target),
                icon = Icons.Filled.TouchApp,
                fold = false
            ) {
                if (!zones.isSplit && pageThere != null) {
                    // A page lying this way wins; another target goes through areas.
                    SettingsPreference(
                        icon = null,
                        title = stringResource(R.string.zones_kind_map) + ": " + pageThere,
                        summary = stringResource(R.string.swipe_page_wins),
                        onClick = null,
                        trailing = null
                    )
                } else {
                    val standard = stringResource(R.string.zones_kind_auto) + " (" + resultText(direction, meaning(direction, selected, zones.with(selected, ZoneAction.AUTO))) + ")"
                    val targets = buildList {
                        add(Target.STANDARD)
                        if (zones.isSplit) add(Target.NEXT_PAGE)
                        if (direction == SwipeDirection.DOWN && panel?.enabled == true) add(Target.PANEL)
                        if (direction == SwipeDirection.UP && dock?.enabled == true) add(Target.DOCK)
                        addAll(Target.entries.filter { it.type != null })
                    }
                    targets.forEach { t ->
                        RadioPreference(
                            label = when (t) {
                                Target.STANDARD -> standard
                                Target.NEXT_PAGE -> stringResource(R.string.zones_kind_map)
                                Target.PANEL -> panelWord
                                Target.DOCK -> dockWord
                                else -> gestureActionTypeLabel(t.type!!)
                            },
                            value = t,
                            selected = current.target(),
                            enabled = editable,
                            onSelect = {
                                when (t) {
                                    Target.STANDARD -> save(zones.with(selected, ZoneAction.AUTO))
                                    Target.NEXT_PAGE -> save(zones.with(selected, ZoneAction(ZoneKind.MAP)))
                                    Target.PANEL -> save(zones.with(selected, ZoneAction(ZoneKind.PANEL)))
                                    Target.DOCK -> save(zones.with(selected, ZoneAction(ZoneKind.DOCK)))
                                    Target.APP, Target.SHORTCUT, Target.PAGE, Target.CATEGORY -> picking = t.type
                                    else -> save(zones.with(selected, ZoneAction(ZoneKind.ACTION, GestureAction(t.type!!))))
                                }
                            }
                        )
                    }
                    val action = current.action
                    if (current.kind == ZoneKind.ACTION && action != null && action.type in PICKED_TYPES) {
                        SettingsPreference(
                            icon = null,
                            title = gestureActionSummary(action, allPages, apps),
                            summary = stringResource(R.string.gestures_change_target),
                            onClick = { picking = action.type },
                            trailing = null
                        )
                    }
                }
            }
            if (editable && !zones.isPlain) SettingsPreferenceGroup {
                SettingsPreference(icon = null, title = stringResource(R.string.zones_reset), onClick = { save(SwipeZones.PLAIN); selected = ZoneRef(0, false) })
            }
        }
    }

    picking?.let { type ->
        ActionTargetPicker(type, onPicked = { save(zones.with(selected, ZoneAction(ZoneKind.ACTION, it))); picking = null }, onDismiss = { picking = null })
    }
}

/** The action types that need something picked: an app, a shortcut, a page or a category. */
internal val PICKED_TYPES = listOf(GestureActionType.APP, GestureActionType.SHORTCUT, GestureActionType.PAGE, GestureActionType.CATEGORY)

/** The screen in small with its areas; borders between them can be dragged, an area tapped to pick it. */
@Composable
private fun ZoneReplica(
    zones: SwipeZones,
    direction: SwipeDirection,
    selected: ZoneRef?,
    editable: Boolean,
    label: @Composable (ZoneRef, SwipeZones) -> String,
    icon: (ZoneRef, SwipeZones) -> ImageVector,
    onChange: (SwipeZones) -> Unit,
    onTapZone: (ZoneRef) -> Unit
) {
    // While a border is held, the areas follow it here and are stored once it is let go.
    var working by remember(zones) { mutableStateOf(zones) }
    val config = LocalConfiguration.current
    val aspect = config.screenWidthDp.toFloat() / config.screenHeightDp.coerceAtLeast(1)
    val w = minOf(config.screenWidthDp.dp * 0.56f, 240.dp)
    val h = w / aspect
    val density = LocalDensity.current
    val hPx = with(density) { h.toPx() }
    val wPx = with(density) { w.toPx() }
    val edge = SYSTEM_EDGE * (h.value / config.screenHeightDp.coerceAtLeast(1))
    Box(
        Modifier.size(w, h).clip(RoundedCornerShape(24.dp)).background(MaterialTheme.colorScheme.surfaceContainerHighest)
            .border(2.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(24.dp))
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
                        .clickable(enabled = selected != null) { onTapZone(ref) }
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
                onEnd = { working = working.copy(bands = working.bands.map { b -> b.copy(split = b.split?.let(::snap)) }); onChange(working) }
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
        modifier.clip(RoundedCornerShape(14.dp)).background(color.copy(alpha = if (picked) 0.3f else 0.14f))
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
private fun DirectionArrow(d: SwipeDirection, current: SwipeDirection, onPick: (SwipeDirection) -> Unit) {
    FilledTonalIconToggleButton(checked = d == current, onCheckedChange = { onPick(d) }, modifier = Modifier.padding(4.dp)) {
        Icon(directionIcon(d), contentDescription = directionLabel(d))
    }
}

@Composable
private fun LayoutButton(icon: ImageVector, label: String, enabled: Boolean, modifier: Modifier, onClick: () -> Unit) {
    FilledTonalButton(onClick = onClick, enabled = enabled, modifier = modifier.height(64.dp), contentPadding = androidx.compose.foundation.layout.PaddingValues(4.dp)) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun DragHandle(vertical: Boolean, modifier: Modifier, onDrag: (Float) -> Unit, onEnd: () -> Unit) {
    Box(
        modifier.pointerInput(vertical) {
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
            com.bisc.flauncher.ui.home.dock.PagePickerSheet(
                pages = pages,
                onPageSelected = { page -> onPicked(GestureAction(GestureActionType.PAGE, page.id.toString())) },
                onDismiss = onDismiss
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

private fun arrowOf(d: SwipeDirection) = when (d) {
    SwipeDirection.UP -> "↑"
    SwipeDirection.DOWN -> "↓"
    SwipeDirection.LEFT -> "←"
    SwipeDirection.RIGHT -> "→"
}

private fun zoneIcon(result: SwipeResult, direction: SwipeDirection): ImageVector = when (result) {
    SwipeResult.ToPage -> directionIcon(direction)
    SwipeResult.Dock -> Icons.Filled.SwipeUp
    SwipeResult.Panel -> Icons.Filled.SwipeDown
    is SwipeResult.Action -> Icons.Filled.TouchApp
    SwipeResult.Nothing -> Icons.Filled.Swipe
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
