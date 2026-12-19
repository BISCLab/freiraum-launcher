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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Dock
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.SwipeDown
import androidx.compose.material.icons.filled.SwipeLeft
import androidx.compose.material.icons.filled.SwipeRight
import androidx.compose.material.icons.filled.SwipeUp
import androidx.compose.material.icons.filled.TouchApp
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
import androidx.navigation.NavController
import com.bisc.flauncher.R
import com.bisc.flauncher.data.model.GestureAction
import com.bisc.flauncher.data.model.GestureActionType
import com.bisc.flauncher.data.model.PageRowType
import com.bisc.flauncher.data.model.SwipeDirection
import com.bisc.flauncher.data.model.SwipeZoneSet
import com.bisc.flauncher.data.model.SwipeZones
import com.bisc.flauncher.data.model.ZoneAction
import com.bisc.flauncher.data.model.ZoneBand
import com.bisc.flauncher.data.model.ZoneKind
import com.bisc.flauncher.ui.home.HomeViewModel
import com.bisc.flauncher.ui.home.dock.PagePickerSheet
import com.bisc.flauncher.ui.home.dock.ShortcutSourceAppSheet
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

/**
 * Where on the screen each swipe does what, live on a picture of the screen: borders to drag, a tap
 * on a zone to choose what it does or to split it. For all Widgets pages, or one page of its own.
 */
@Composable
fun SwipeZonesScreen(navController: NavController, onBack: () -> Unit, home: HomeViewModel = hiltViewModel()) {
    val zoneSet by home.swipeZones.collectAsState()
    val allPages by home.allPages.collectAsState()
    val map by home.pageMap.collectAsState()
    val gestureActions by home.gestureActions.collectAsState()
    val rowsByPage by home.rowsByPage.collectAsState()
    val without by home.pagesWithoutDockPanel.collectAsState()
    val endlessX by home.carouselEndless.collectAsState()
    val endlessY by home.carouselEndlessVertical.collectAsState()
    var direction by remember { mutableStateOf(SwipeDirection.DOWN) }
    /** Null: all Widgets pages. */
    var pageId by remember { mutableStateOf<Long?>(null) }
    var editing by remember { mutableStateOf<ZoneRef?>(null) }

    val homePage = map.home
    val homeRows = rowsByPage[homePage?.id].orEmpty()
    val dock = homeRows.find { it.type == PageRowType.SEARCH_BAR }
    val panel = homeRows.find { it.type == PageRowType.PANEL }
    val widgetPages = map.placed.values.filter { it.kind == com.bisc.flauncher.data.model.LauncherPageKind.ROWS }.sortedBy { it.orderIndex }
    val ownZones = pageId?.let { zoneSet.pages[it] } != null
    val shownPage = pageId ?: homePage?.id ?: -1L
    val zones = zoneSet.zonesFor(if (pageId != null && ownZones) pageId!! else -1L, direction)
    val editable = pageId == null || ownZones

    fun save(newZones: SwipeZones) {
        val id = pageId
        home.setSwipeZones(
            if (id == null) zoneSet.copy(global = zoneSet.global + (direction to newZones))
            else zoneSet.copy(pages = zoneSet.pages + (id to ((zoneSet.pages[id] ?: emptyMap()) + (direction to newZones))))
        )
    }
    // What a zone does on the page shown, by the same rule as the home screen.
    fun meaning(ref: ZoneRef, z: SwipeZones): SwipeResult {
        val band = z.bands[ref.band]
        val top = z.bands.getOrNull(ref.band - 1)?.bottom ?: 0f
        val split = band.split
        val x = if (split == null) 0.5f else if (ref.right) (split + 1f) / 2f else split / 2f
        val set = if (pageId != null && ownZones) zoneSet.copy(pages = zoneSet.pages + (pageId!! to ((zoneSet.pages[pageId!!] ?: emptyMap()) + (direction to z))))
            else SwipeZoneSet(global = zoneSet.global + (direction to z))
        return resolveSwipe(direction, x, (top + band.bottom) / 2f, set, gestureActions, shownPage, dock, panel, without.first, without.second, map, endlessX, endlessY)
    }

    SettingsSubScreen(title = stringResource(R.string.zones_title), navController = navController, onBack = onBack) {
        // For whom: every Widgets page, or one with zones of its own.
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
        // Which swipe.
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
            SwipeDirection.entries.forEach { d ->
                FilterChip(
                    selected = direction == d,
                    onClick = { direction = d },
                    label = { Icon(directionIcon(d), contentDescription = directionLabel(d), modifier = Modifier.size(20.dp)) }
                )
            }
        }
        Text(
            directionLabel(direction), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.secondary,
            textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()
        )
        ZoneReplica(
            zones = zones,
            direction = direction,
            editable = editable,
            meaning = { ref, z -> meaning(ref, z) },
            onChange = ::save,
            onTapZone = { editing = it }
        )
        if (editable && !zones.isPlain) SettingsPreferenceGroup {
            SettingsPreference(icon = null, title = stringResource(R.string.zones_reset), onClick = { save(SwipeZones.PLAIN) })
        }
    }

    editing?.let { ref ->
        ZoneSheet(
            zones = zones, ref = ref, direction = direction, home = home,
            onChange = { save(it); editing = null },
            onDismiss = { editing = null }
        )
    }
}

/** The screen in small with its zones; borders between bands and inside them can be dragged. */
@Composable
private fun ZoneReplica(
    zones: SwipeZones,
    direction: SwipeDirection,
    editable: Boolean,
    meaning: (ZoneRef, SwipeZones) -> SwipeResult,
    onChange: (SwipeZones) -> Unit,
    onTapZone: (ZoneRef) -> Unit
) {
    // While a border is held, the zones follow it here and are stored once it is let go.
    var working by remember(zones) { mutableStateOf(zones) }
    val config = LocalConfiguration.current
    val aspect = config.screenWidthDp.toFloat() / config.screenHeightDp.coerceAtLeast(1)
    BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        val w = minOf(maxWidth * 0.72f, 300.dp)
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
                    val action = if (ref.right) band.right ?: band.left else band.left
                    val left = if (ref.right) split!! else 0f
                    val right = if (split != null && !ref.right) split else 1f
                    ZoneCell(
                        action = action,
                        result = meaning(ref, working),
                        direction = direction,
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
}

@Composable
private fun ZoneCell(action: ZoneAction, result: SwipeResult, direction: SwipeDirection, modifier: Modifier) {
    val color = zoneColor(action.kind)
    Box(
        modifier.clip(RoundedCornerShape(14.dp)).background(color.copy(alpha = 0.28f)).border(1.5.dp, color, RoundedCornerShape(14.dp)),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(4.dp)) {
            Icon(zoneIcon(action.kind, direction), contentDescription = null, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(20.dp))
            Text(zoneKindLabel(action.kind), style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
            // What it comes to here, so "automatic" never hides what happens.
            Text(
                resultLabel(result), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center
            )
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

/** A tapped zone: what it does, and how its band is cut. */
@Composable
private fun ZoneSheet(zones: SwipeZones, ref: ZoneRef, direction: SwipeDirection, home: HomeViewModel, onChange: (SwipeZones) -> Unit, onDismiss: () -> Unit) {
    val band = zones.bands[ref.band]
    val current = if (ref.right) band.right ?: band.left else band.left
    var pickingType by remember { mutableStateOf(false) }
    var pickingFor by remember { mutableStateOf<GestureActionType?>(null) }
    fun withAction(action: ZoneAction): SwipeZones = zones.copy(bands = zones.bands.toMutableList().also {
        it[ref.band] = if (ref.right) band.copy(right = action) else band.copy(left = action)
    })
    val bandTop = zones.bands.getOrNull(ref.band - 1)?.bottom ?: 0f
    val canCut = band.bottom - bandTop >= MIN_ZONE * 2

    val kinds = buildList {
        add(ZoneKind.AUTO); add(ZoneKind.MAP)
        // Today the Panel comes from above and the Dock from below.
        if (direction == SwipeDirection.DOWN) add(ZoneKind.PANEL)
        if (direction == SwipeDirection.UP) add(ZoneKind.DOCK)
        add(ZoneKind.ACTION)
    }
    val options = kinds.map { kind ->
        ChoiceOption(label = zoneKindLabel(kind), selected = current.kind == kind, onClick = {
            if (kind == ZoneKind.ACTION) pickingType = true else onChange(withAction(ZoneAction(kind)))
        })
    } + listOfNotNull(
        if (canCut) ChoiceOption(label = stringResource(R.string.zones_cut_band), selected = false, onClick = {
            val middle = snap((bandTop + band.bottom) / 2f)
            onChange(zones.copy(bands = zones.bands.toMutableList().also { it.add(ref.band, band.copy(bottom = middle)) }))
        }) else null,
        if (band.split == null) ChoiceOption(label = stringResource(R.string.zones_split), selected = false, onClick = {
            onChange(zones.copy(bands = zones.bands.toMutableList().also { it[ref.band] = band.copy(split = 0.5f, right = band.left) }))
        }) else ChoiceOption(label = stringResource(R.string.zones_unsplit), selected = false, onClick = {
            onChange(zones.copy(bands = zones.bands.toMutableList().also { it[ref.band] = band.copy(left = current, split = null, right = null) }))
        }),
        if (zones.bands.size > 1) ChoiceOption(label = stringResource(R.string.zones_remove_band), selected = false, onClick = {
            val rest = zones.bands.toMutableList().also { it.removeAt(ref.band) }
            onChange(zones.copy(bands = rest.dropLast(1) + rest.last().copy(bottom = 1f)))
        }) else null
    )
    if (!pickingType && pickingFor == null) ChoicePanel(title = zoneKindLabel(current.kind), options = options, onDismiss = onDismiss)

    if (pickingType) GestureActionTypeSheet(
        current = current.action?.type ?: GestureActionType.NONE,
        types = listOf(GestureActionType.APP, GestureActionType.PAGE, GestureActionType.CATEGORY, GestureActionType.SETTINGS, GestureActionType.NOTIFICATIONS, GestureActionType.QUICK_SETTINGS),
        onSelected = { type ->
            pickingType = false
            when (type) {
                GestureActionType.APP, GestureActionType.PAGE, GestureActionType.CATEGORY -> pickingFor = type
                else -> onChange(withAction(ZoneAction(ZoneKind.ACTION, GestureAction(type))))
            }
        },
        onDismiss = onDismiss
    )
    when (pickingFor) {
        GestureActionType.APP -> {
            val settings: SettingsViewModel = hiltViewModel()
            val apps by settings.labeledApps.collectAsState()
            ShortcutSourceAppSheet(
                apps = apps, loadIcon = settings::loadIcon,
                onAppSelected = { app -> onChange(withAction(ZoneAction(ZoneKind.ACTION, GestureAction(GestureActionType.APP, app.componentName.flattenToString())))) },
                onDismiss = onDismiss
            )
        }
        GestureActionType.PAGE -> {
            val pages by home.allPages.collectAsState()
            PagePickerSheet(
                pages = pages,
                onPageSelected = { page -> onChange(withAction(ZoneAction(ZoneKind.ACTION, GestureAction(GestureActionType.PAGE, page.id.toString())))) },
                onDismiss = onDismiss
            )
        }
        GestureActionType.CATEGORY -> {
            val settings: SettingsViewModel = hiltViewModel()
            val categories by settings.categories.collectAsState()
            CategoryPickerSheet(
                categories = categories,
                onSelect = { c -> onChange(withAction(ZoneAction(ZoneKind.ACTION, GestureAction(GestureActionType.CATEGORY, c.id.toString())))) },
                onDismiss = onDismiss,
                onCreate = { name -> settings.addCategory(name) { id -> onChange(withAction(ZoneAction(ZoneKind.ACTION, GestureAction(GestureActionType.CATEGORY, id.toString())))) } }
            )
        }
        else -> Unit
    }
}

@Composable
private fun zoneColor(kind: ZoneKind): Color = when (kind) {
    ZoneKind.AUTO -> MaterialTheme.colorScheme.outline
    ZoneKind.MAP -> MaterialTheme.colorScheme.primary
    ZoneKind.PANEL -> MaterialTheme.colorScheme.tertiary
    ZoneKind.DOCK -> MaterialTheme.colorScheme.secondary
    ZoneKind.ACTION -> Color(0xFFE8A33D)
}

private fun zoneIcon(kind: ZoneKind, direction: SwipeDirection): ImageVector = when (kind) {
    ZoneKind.AUTO -> Icons.Filled.AutoAwesome
    ZoneKind.MAP -> if (direction.horizontal) Icons.Filled.SwapHoriz else Icons.Filled.SwapVert
    ZoneKind.PANEL -> Icons.Filled.Dashboard
    ZoneKind.DOCK -> Icons.Filled.Dock
    ZoneKind.ACTION -> Icons.Filled.TouchApp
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

@Composable
private fun zoneKindLabel(kind: ZoneKind): String = stringResource(when (kind) {
    ZoneKind.AUTO -> R.string.zones_kind_auto
    ZoneKind.MAP -> R.string.zones_kind_map
    ZoneKind.PANEL -> R.string.zones_kind_panel
    ZoneKind.DOCK -> R.string.zones_kind_dock
    ZoneKind.ACTION -> R.string.zones_kind_action
})

@Composable
private fun resultLabel(result: SwipeResult): String = when (result) {
    SwipeResult.ToPage -> stringResource(R.string.zones_result_page)
    SwipeResult.Dock -> stringResource(R.string.zones_kind_dock)
    SwipeResult.Panel -> stringResource(R.string.zones_kind_panel)
    is SwipeResult.Action -> gestureActionTypeLabel(result.action.type)
    SwipeResult.Nothing -> stringResource(R.string.zones_result_nothing)
}
