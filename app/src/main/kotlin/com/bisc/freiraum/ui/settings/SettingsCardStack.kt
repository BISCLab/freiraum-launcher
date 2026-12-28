package com.bisc.freiraum.ui.settings

import com.bisc.freiraum.data.model.underDesign

import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.ui.semantics.selected
import androidx.compose.foundation.layout.Spacer
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.WebAsset
import androidx.compose.material.icons.automirrored.filled.Label
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Gesture
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.automirrored.filled.List
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.navigation.NavController
import com.bisc.freiraum.R
import com.bisc.freiraum.ui.LocalStackMarkers
import com.bisc.freiraum.ui.StackMarkers
import kotlin.math.abs
import kotlin.math.roundToInt

/** What the replica stands on: the page's own background, light, dark, or as the phone is set. */
enum class ReplicaBackdrop { PAGE, LIGHT, DARK }

/** What elements (apps, folders, places) are shown on: they turn up on all kinds of pages, so a
 *  plain light or dark one is enough to judge them. */
val ElementBackdrops = listOf(ReplicaBackdrop.LIGHT, ReplicaBackdrop.DARK)

/** The three cards of a page's settings. */
/** The levels of a stack; [OWN] is the card of parts that are no part of the page itself (its
 *  gestures), below the others. */
enum class StackCard { SCREEN, ELEMENTS, ADJUST, OWN }

/** Set just before opening a stack on one part from a list of places: the stack then starts on its
 *  preview with that part marked, so it is clear what is meant. Read once by the next stack. */
internal object StackStartOnPreview {
    private var armedAt = 0L
    fun arm() { armedAt = android.os.SystemClock.elapsedRealtime() }
    /** Whether the stack opening now was asked to start on its preview; a request left over from a
     *  screen that was no stack is too old to count. */
    fun consume(): Boolean = (android.os.SystemClock.elapsedRealtime() - armedAt < 2000).also { armedAt = 0L }
}

/** One part of a page: its number, what the list says about it, and its options. */
class StackElement(
    val id: String,
    val number: Int,
    val title: String,
    /** Under the name in the list, e.g. "Off" or "Own look"; null = nothing. */
    val summary: String? = null,
    /** False = switched off: drawn faint in the replica and the list. */
    val shown: Boolean = true,
    /** The replica's state the part is seen in; null = the normal one. */
    val state: String? = null,
    /** Keys of its draft fields: a dot marks the part while one of them is changed. */
    val draftKeys: List<String> = emptyList(),
    /** Where its number sits, as a fraction of its bounds (0,0 = top start). */
    val anchor: Offset = Offset(0f, 0f),
    /** "Automatic" or "Own look" with a reset under the sample; null = neither. */
    val ownLook: Boolean? = null,
    val onResetLook: () -> Unit = {},
    /** In lists of many (apps, folders): its own picture instead of the number. */
    val leading: (@Composable () -> Unit)? = null,
    /** A heading over it in the list, shown where it changes from the one before. */
    val section: String? = null,
    /** False = not in the list right now (a search hides it), but still there to choose. */
    val inList: Boolean = true,
    /** Set where the part is shaped on a page of its own: a tap in the list goes there. */
    val link: (() -> Unit)? = null,
    /** Not a part of the page itself (its gestures): listed on a card of its own, named after
     *  [section], below the others instead of among the parts. */
    val ownCard: Boolean = false,
    val options: @Composable ColumnScope.() -> Unit
)

/** The same eight colors on every page, number 0 (the page) first. */
private val NumberColors = listOf(
    Color(0xFF546E7A), Color(0xFFE53935), Color(0xFFEF6C00), Color(0xFF2E7D32),
    Color(0xFF1E88E5), Color(0xFF8E24AA), Color(0xFF00897B), Color(0xFFD81B60)
)

internal fun stackNumberColor(number: Int): Color = NumberColors[number.mod(NumberColors.size)]

// ---- Draft ----

/** Everything changed in a stack, kept until Save. Lives as long as the page (survives turning the
 *  device); only what differs from the stored value is kept. */
class StackDraft : ViewModel() {
    private val edits = mutableStateMapOf<String, Any?>()

    /** The replica's backdrop; only for looking, never saved. */
    var backdrop by mutableStateOf(ReplicaBackdrop.PAGE)

    /** How much the replica is enlarged: 1, 2 or 3; only for looking, never saved. */
    var zoom by mutableStateOf(1)
    private val savers = HashMap<String, (Any?) -> Unit>()
    private val together = LinkedHashMap<String, () -> Unit>()

    val dirty: Boolean get() = edits.isNotEmpty()
    fun changed(keys: List<String>): Boolean = keys.any { it in edits }

    @Suppress("UNCHECKED_CAST")
    internal fun <T> valueOf(key: String, saved: T): T = if (key in edits) edits[key] as T else saved
    internal fun <T> put(key: String, saved: T, value: T) { if (value == saved) edits.remove(key) else edits[key] = value }
    internal fun register(key: String, save: (Any?) -> Unit) { savers[key] = save }

    /** For values that are stored as one thing (a category): runs at Save, after the single savers,
     *  while the draft still holds every change. */
    fun saveTogether(block: () -> Unit) { together[""] = block }

    /** Like [saveTogether], one of many (each category in a list of them). */
    fun saveTogether(id: String, block: () -> Unit) { together[id] = block }

    /** Throws away every change. */
    fun discard() {
        together.clear()
        edits.clear()
    }

    fun save() {
        edits.toMap().forEach { (key, value) -> savers[key]?.invoke(value) }
        together.values.toList().forEach { it() }
        // Written once: an editor still open registers again, one closed has nothing left to write.
        together.clear()
        edits.clear()
    }
}

/** One value in a [StackDraft]: reads the draft, or the stored value while it is untouched. */
class DraftField<T>(private val draft: StackDraft, val key: String, private val saved: T) {
    var value: T
        get() = draft.valueOf(key, saved)
        set(v) = draft.put(key, saved, v)
}

@Suppress("UNCHECKED_CAST")
@Composable
fun <T> StackDraft.field(key: String, saved: T, save: (T) -> Unit): DraftField<T> {
    register(key) { save(it as T) }
    return DraftField(this, key, saved)
}

/** [real] as the replica shows it: itself, or a plain light or dark one to judge the parts on. */
@Composable
fun StackDraft.shownBackground(real: com.bisc.freiraum.data.model.BackgroundConfig): com.bisc.freiraum.data.model.BackgroundConfig {
    val dark = when (backdrop) {
        ReplicaBackdrop.PAGE -> return real
        ReplicaBackdrop.LIGHT -> false
        ReplicaBackdrop.DARK -> true
    }
    return com.bisc.freiraum.data.model.BackgroundConfig(
        fill = com.bisc.freiraum.data.model.ColorFill(color = if (dark) 0xFF1C1B1F.toInt() else 0xFFF3F1F5.toInt())
    )
}

// ---- Pages inside the Adjust card ----

/** A detail editor (a color, a gradient, an image) shown inside the Adjust card instead of over
 *  the whole screen. What is changed on it goes into the draft at once. */
class StackSubPage(
    /** Always the latest from the editor, read only where the page is drawn. */
    val header: androidx.compose.runtime.State<(@Composable () -> Unit)?>,
    val content: androidx.compose.runtime.State<@Composable ColumnScope.() -> Unit>
) {
    var title by mutableStateOf("")
    var onBack: () -> Unit = {}
}

class StackSubPageHost {
    val pages = mutableStateListOf<StackSubPage>()
    val top: StackSubPage? get() = pages.lastOrNull()
}

/** Set inside a stack's Adjust card: [SettingsEditPage] opens there instead of as a window. */
val LocalStackSubPageHost = staticCompositionLocalOf<StackSubPageHost?> { null }

/** [SettingsEditPage] inside a stack: its changes go into the draft right away, back closes it. */
@Composable
internal fun HostedEditPage(
    host: StackSubPageHost,
    title: String,
    onDismiss: () -> Unit,
    onSave: (() -> Unit)?,
    dirty: Boolean,
    header: (@Composable () -> Unit)?,
    content: @Composable ColumnScope.() -> Unit
) {
    val latestHeader = androidx.compose.runtime.rememberUpdatedState(header)
    val latestContent = androidx.compose.runtime.rememberUpdatedState(content)
    val page = remember { StackSubPage(latestHeader, latestContent) }
    page.title = title
    page.onBack = onDismiss
    LaunchedEffect(dirty) { if (dirty) onSave?.invoke() }
    DisposableEffect(host) {
        host.pages.add(page)
        onDispose { host.pages.remove(page) }
    }
}

// ---- The stack ----

/**
 * A page's settings as three levels one below the other: the page as a replica with numbered parts,
 * the list of parts, and the options of the chosen one; buttons at the bottom switch between them.
 * Wide screens show two or three side by side. One draft for everything, saved with one button.
 */
@Composable
fun SettingsCardStackScreen(
    title: String,
    navController: NavController,
    onBack: () -> Unit,
    draft: StackDraft,
    elements: List<StackElement>,
    /** The replica's states, id to label; empty = only the normal one. The first is the normal one. */
    states: List<Pair<String, String>> = emptyList(),
    /** Opened from outside on one part: its options first. */
    startElement: String? = null,
    /** The card shown first when no part is asked for; a long list starts on Elements. */
    firstCard: StackCard = StackCard.SCREEN,
    /** On top of the list: a search. */
    listHeader: (@Composable () -> Unit)? = null,
    /** The part [listHeader] follows instead of sitting on top, e.g. the search under ⓪. */
    listHeaderAfter: String? = null,
    /** The list's section headings open and close, closed at first, each with its count. */
    foldSections: Boolean = false,
    /** A row in the list that makes a new part, below the parts there are. */
    listAdd: StackListAdd? = null,
    /** The list card's name when its parts are not elements, e.g. "Gestures". */
    listName: String? = null,
    /** Whether the replica shows the parts, numbered and zoomable; off where it only shows the chosen one. */
    zoomable: Boolean = true,
    /** What the replica can stand on; the first is used when the chosen one is not among them. */
    backdrops: List<ReplicaBackdrop> = ReplicaBackdrop.entries,
    /** A stack of elements of one kind (apps, folders, gestures) instead of a page's parts: the list
     *  level is called "Übersicht", the preview is named after the chosen element, and choosing one
     *  zooms the preview in on it. */
    collection: Boolean = false,
    /** The preview takes touches itself (its parts are buttons) instead of the stack picking parts from it. */
    replicaTouchable: Boolean = false,
    /** The first level's name when it is not a preview of the page, e.g. "Overview". */
    previewName: String? = null,
    replica: @Composable (state: String?, markers: StackMarkers) -> Unit
) {
    // Light or dark as the phone is, when the page itself is not offered.
    val phoneDark = androidx.compose.foundation.isSystemInDarkTheme()
    androidx.compose.runtime.LaunchedEffect(backdrops) {
        if (draft.backdrop !in backdrops) draft.backdrop = when {
            phoneDark && ReplicaBackdrop.DARK in backdrops -> ReplicaBackdrop.DARK
            !phoneDark && ReplicaBackdrop.LIGHT in backdrops -> ReplicaBackdrop.LIGHT
            else -> backdrops.first()
        }
    }
    // One element opened from outside: seen up close from the start.
    androidx.compose.runtime.LaunchedEffect(Unit) {
        if (collection && zoomable && startElement != null && elements.find { it.id == startElement }?.number != 0) draft.zoom = 3
    }
    val startOnPreview = remember { StackStartOnPreview.consume() }
    var card by rememberSaveable { mutableStateOf(if (startElement != null && !startOnPreview) StackCard.ADJUST else if (startElement != null) StackCard.SCREEN else firstCard) }
    var selectedId by rememberSaveable { mutableStateOf(startElement ?: elements.first().id) }
    var stateId by rememberSaveable { mutableStateOf(elements.find { it.id == startElement }?.state) }
    val selected = elements.find { it.id == selectedId } ?: elements.first()
    val host = remember { StackSubPageHost() }
    val markers = remember { StackMarkers() }
    // Kept here so the list's open sections stay open while a part is being adjusted.
    val openSections = remember { mutableStateOf(emptySet<String>()) }
    markers.ghosted = elements.filter { !it.shown }.map { it.id }.toSet()
    // The levels gone through, for Back; opening one already on the way goes back to it.
    var historyText by rememberSaveable { mutableStateOf("") }
    val history = historyText.split(',').filter { it.isNotEmpty() }.map { StackCard.valueOf(it) }
    // The Adjust level is offered in the bar once a part was chosen.
    var adjustSeen by rememberSaveable { mutableStateOf(startElement != null) }
    val open: (StackCard) -> Unit = { target ->
        if (target != card) {
            historyText = (if (target in history) history.takeWhile { it != target } else history + card).joinToString(",") { it.name }
        }
        if (target == StackCard.ADJUST) adjustSeen = true
        card = target
    }

    val choose: (StackElement) -> Unit = choose@{ element ->
        element.link?.let { it(); return@choose }
        selectedId = element.id
        // Show the part: its own state, or the normal one when it is not there in this state.
        val state = when {
            element.number == 0 -> stateId
            element.state != null -> element.state
            element.id in markers.bounds -> stateId
            else -> null
        }
        if (state != stateId) stateId = state
        // An element up close, all of them at once.
        if (collection && zoomable) draft.zoom = if (element.number == 0) 1 else 3
        host.pages.toList().forEach { it.onBack() }
        open(StackCard.ADJUST)
    }

    SettingsSubScreen(title = title, navController = navController, onBack = onBack, onSave = draft::save, onDiscard = draft::discard, dirty = draft.dirty, scrollable = false) {
        androidx.compose.runtime.CompositionLocalProvider(LocalPreviewName provides previewName, LocalListName provides listName, LocalCollection provides collection, LocalOwnCardName provides elements.firstOrNull { it.ownCard }?.section) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val columns = when {
                maxWidth >= 840.dp -> 3
                maxWidth >= 600.dp -> 2
                else -> 1
            }
            val closeLevel: () -> Unit = {
                if (history.isNotEmpty()) {
                    card = history.last()
                    historyText = history.dropLast(1).joinToString(",") { it.name }
                }
            }
            BackHandler(enabled = host.top != null || (columns < 3 && history.isNotEmpty())) {
                if (host.top != null) host.top?.onBack?.invoke() else closeLevel()
            }
            val screen = @Composable {
                ScreenCard(
                    draft = draft,
                    elements = elements,
                    selected = selected,
                    states = states,
                    stateId = stateId,
                    onState = { stateId = it },
                    markers = markers,
                    onChoose = choose,
                    zoomable = zoomable,
                    touchable = replicaTouchable,
                    backdrops = backdrops,
                    replica = { androidx.compose.runtime.CompositionLocalProvider(LocalStackSelected provides selected.id) { replica(stateId, markers) } }
                )
            }
            // A part the replica itself asks for: chosen as if tapped in the list.
            androidx.compose.runtime.LaunchedEffect(markers.chooseRequest) {
                val id = markers.chooseRequest ?: return@LaunchedEffect
                markers.chooseRequest = null
                elements.find { it.id == id }?.let(choose)
            }
            // A part tapped in the replica: the list opens and shows it.
            androidx.compose.runtime.LaunchedEffect(markers.listFocus) {
                if (markers.listFocus != null) {
                    host.pages.toList().forEach { it.onBack() }
                    if (card == StackCard.SCREEN || (card == StackCard.ADJUST && columns < 3)) open(StackCard.ELEMENTS)
                }
            }
            // Parts that are no part of the page (its gestures) get a card of their own on narrow screens.
            val ownCards = elements.filter { it.ownCard }
            val parts = if (columns < 3) elements.filter { !it.ownCard } else elements
            val list = @Composable { ElementsCard(parts, selected, draft, listHeader, listAdd, markers.listFocus, { markers.listFocus = null }, onChoose = choose, headerAfter = listHeaderAfter, openSections = openSections.takeIf { foldSections }) }
            val ownList = @Composable { ElementsCard(ownCards, selected, draft, null, null, null, {}, onChoose = choose, intro = false) }
            val adjust = @Composable {
                androidx.compose.runtime.CompositionLocalProvider(
                    LocalStackSubPageHost provides host,
                    LocalStackChoose provides { id -> elements.find { it.id == id }?.let(choose) }
                ) {
                    AdjustCard(selected, changed = draft.changed(selected.draftKeys), host = host, showTitle = false)
                }
            }
            val gap = 8.dp
            if (columns < 3) {
                val levels = @Composable { cards: List<StackCard>, modifier: Modifier ->
                    LevelStack(
                        cards = cards,
                        current = cards.firstOrNull { it.ordinal >= card.ordinal } ?: cards.last(),
                        selected = selected,
                        changed = draft.changed(selected.draftKeys),
                        showAdjust = adjustSeen,
                        onOpen = open,
                        modifier = modifier,
                        canClose = history.isNotEmpty(),
                        onClose = closeLevel,
                        content = { when (it) { StackCard.SCREEN -> screen(); StackCard.ELEMENTS -> list(); StackCard.ADJUST -> adjust(); StackCard.OWN -> ownList() } }
                    )
                }
                // One part only (a single look): no list to choose from, unless the list is where new ones
                // are made. A stack that starts on its list keeps it: while its parts still load there
                // is only ⓪ for a moment, and the list must not fold away and back.
                val single = elements.size == 1 && listAdd == null && firstCard != StackCard.ELEMENTS
                if (columns == 2) Row(Modifier.fillMaxSize().padding(horizontal = 8.dp), horizontalArrangement = Arrangement.spacedBy(gap)) {
                    Column(Modifier.weight(1f)) { WideColumn(StackCard.SCREEN, selected, draft.changed(selected.draftKeys)) { screen() } }
                    levels(if (single) listOf(StackCard.ADJUST) else listOfNotNull(StackCard.ELEMENTS, StackCard.ADJUST, StackCard.OWN.takeIf { ownCards.isNotEmpty() }), Modifier.weight(1f))
                } else levels(
                    if (single) listOf(StackCard.SCREEN, StackCard.ADJUST) else StackCard.entries.filter { it != StackCard.OWN || ownCards.isNotEmpty() },
                    Modifier.fillMaxSize().padding(horizontal = 8.dp)
                )
            } else Row(Modifier.fillMaxSize().padding(horizontal = 8.dp), horizontalArrangement = Arrangement.spacedBy(gap)) {
                val changed = draft.changed(selected.draftKeys)
                Column(Modifier.weight(1f)) { WideColumn(StackCard.SCREEN, selected, changed) { screen() } }
                Column(Modifier.weight(0.8f)) { WideColumn(StackCard.ELEMENTS, selected, changed) { list() } }
                Column(Modifier.weight(1.2f)) {
                    WideColumn(StackCard.ADJUST, selected, changed) { adjust() }
                }
            }
        }
        }
    }
}

private val LocalListName = androidx.compose.runtime.compositionLocalOf<String?> { null }
private val LocalPreviewName = androidx.compose.runtime.compositionLocalOf<String?> { null }
private val LocalCollection = androidx.compose.runtime.compositionLocalOf { false }
private val LocalOwnCardName = androidx.compose.runtime.compositionLocalOf<String?> { null }

/** Whether the system asks for no animations. */
@Composable
private fun animationsOff(): Boolean {
    val context = LocalContext.current
    return remember {
        android.provider.Settings.Global.getFloat(context.contentResolver, android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }
}

// ---- Levels one below the other ----

@Composable
private fun levelName(card: StackCard): String = when (card) {
    StackCard.SCREEN -> LocalPreviewName.current ?: stringResource(R.string.stack_level_preview)
    StackCard.ELEMENTS -> stringResource(if (LocalCollection.current) R.string.stack_level_list else R.string.stack_level_parts)
    StackCard.ADJUST -> stringResource(R.string.stack_level_adjust)
    StackCard.OWN -> LocalOwnCardName.current.orEmpty()
}

private fun levelIcon(card: StackCard): androidx.compose.ui.graphics.vector.ImageVector = when (card) {
    StackCard.SCREEN -> Icons.Filled.PhoneAndroid
    StackCard.ELEMENTS -> Icons.AutoMirrored.Filled.List
    StackCard.ADJUST -> Icons.Filled.Tune
    StackCard.OWN -> Icons.Filled.Gesture
}

/**
 * The levels as boxes one below the other, always in the same order: Preview, Parts, Adjust. The open
 * one fills the room, the others are slim heads to tap. Opening one unfolds it while the open one
 * folds away, slowly enough to follow; a tap on the open head folds it again and goes back to where
 * one came from. Every level stays composed, so a scroll position or an open color editor is still
 * there when it comes back.
 */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun LevelStack(
    cards: List<StackCard>,
    current: StackCard,
    selected: StackElement,
    changed: Boolean,
    showAdjust: Boolean,
    /** Whether a tap on the open head can go back; otherwise it opens the next level. */
    canClose: Boolean,
    onOpen: (StackCard) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier,
    content: @Composable (StackCard) -> Unit
) {
    val shown = current
    val off = animationsOff()
    val spec: androidx.compose.animation.core.AnimationSpec<Float> = if (off) snap() else tween(420, easing = androidx.compose.animation.core.FastOutSlowInEasing)
    // The height of the open body, for measuring the others at full size while they unfold.
    val full = remember { intArrayOf(0) }
    Column(modifier) {
        cards.forEachIndexed { index, c ->
            androidx.compose.runtime.key(c) {
                val open = c == shown
                val unfolded by animateFloatAsState(if (open) 1f else 0f, spec, label = "level")
                val head = c != StackCard.ADJUST || showAdjust || open
                androidx.compose.animation.AnimatedVisibility(
                    visible = head,
                    enter = if (off) androidx.compose.animation.EnterTransition.None else androidx.compose.animation.expandVertically(tween(320)) + androidx.compose.animation.fadeIn(tween(320)),
                    exit = if (off) androidx.compose.animation.ExitTransition.None else androidx.compose.animation.shrinkVertically(tween(320)) + androidx.compose.animation.fadeOut(tween(200))
                ) {
                    Box(Modifier.padding(top = if (index == 0) 0.dp else 8.dp)) {
                        // A tap on the open head folds it: back to where one came from, or else the
                        // next level opens (the one before, for the last).
                        val heads = cards.filter { it != StackCard.ADJUST || showAdjust || it == shown }
                        val neighbour = heads.getOrNull(heads.indexOf(c) + 1) ?: heads.getOrNull(heads.indexOf(c) - 1)
                        LevelHead(c, open, selected, changed, canClose = open && (canClose || neighbour != null)) {
                            when {
                                !open -> onOpen(c)
                                canClose -> onClose()
                                neighbour != null -> onOpen(neighbour)
                            }
                        }
                    }
                }
                Box(
                    Modifier
                        .weight(unfolded.coerceAtLeast(0.0001f))
                        .fillMaxWidth()
                        .clipToBounds()
                        .layout { measurable, constraints ->
                            if (unfolded > 0.5f) full[0] = (constraints.maxHeight / unfolded).roundToInt()
                            val height = if (full[0] > 0) full[0] else constraints.maxHeight
                            val placeable = measurable.measure(constraints.copy(minHeight = 0, maxHeight = maxOf(height, constraints.maxHeight)))
                            layout(constraints.maxWidth, constraints.maxHeight) { if (unfolded > 0.001f) placeable.place(0, 0) }
                        }
                ) { Box(Modifier.padding(top = 6.dp)) { content(c) } }
            }
        }
    }
}

/** One level as a column on a wide screen: its head on top, always open. */
@Composable
private fun ColumnScope.WideColumn(card: StackCard, selected: StackElement, changed: Boolean, content: @Composable () -> Unit) {
    LevelHead(card, open = true, selected = selected, changed = changed, onClick = {})
    Box(Modifier.padding(top = 6.dp).weight(1f).fillMaxWidth()) { content() }
}

/** A level's head: its symbol and name, and what it is on (the chosen part with its number).
 *  Closed, a tap opens it. */
@Composable
private fun LevelHead(card: StackCard, open: Boolean, selected: StackElement, changed: Boolean, canClose: Boolean = false, onClick: () -> Unit) {
    val ink = if (open) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface
    val label = levelName(card)
    val description = stringResource(R.string.stack_open_card, label)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (open) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh)
            .then(if (open && !canClose) Modifier else Modifier.clickable(onClick = onClick).semantics { role = Role.Button; contentDescription = description })
            .padding(horizontal = 14.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(levelIcon(card), contentDescription = null, tint = if (open) ink else MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
        Text(label, style = MaterialTheme.typography.titleSmall, color = ink.copy(alpha = 0.75f), maxLines = 1)
        val subject = when (card) {
            StackCard.ADJUST -> selected.title
            // A collection's page title already says what the overview holds.
            StackCard.ELEMENTS -> if (LocalCollection.current) null else LocalListName.current
            StackCard.SCREEN -> if (LocalCollection.current) selected.title else null
            StackCard.OWN -> null
        }
        if (card == StackCard.ADJUST) {
            val lead = selected.leading
            if (lead != null) Box(Modifier.size(26.dp), contentAlignment = Alignment.Center) { lead() } else NumberBadge(selected.number, 22.dp, dot = changed)
        }
        com.bisc.freiraum.ui.FitText(
            subject.orEmpty(),
            style = MaterialTheme.typography.titleMedium,
            color = ink,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Clip,
            modifier = Modifier.weight(1f)
        )
        // Closed: it opens downward; open with a way back: it folds up again.
        if (!open || canClose) {
            val turn by animateFloatAsState(if (open) 180f else 0f, tween(420), label = "headArrow")
            Icon(Icons.Filled.ExpandMore, contentDescription = null, tint = if (open) ink else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.graphicsLayer { rotationZ = turn })
        }
    }
}

/** "Ansicht:" and the views of the replica in a track, the shown one marked by a pill that slides
 *  over to the one tapped. */
@Composable
private fun ViewSwitch(labels: List<String>, current: Int, onPick: (Int) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("${stringResource(R.string.stack_view_label)}:", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        BoxWithConstraints(
            Modifier
                .weight(1f)
                .height(40.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                .padding(3.dp)
        ) {
            val segment = maxWidth / labels.size
            val x by androidx.compose.animation.core.animateDpAsState(
                targetValue = segment * current,
                animationSpec = if (animationsOff()) snap() else tween(250),
                label = "viewSwitch"
            )
            Box(Modifier.offset { IntOffset(x.roundToPx(), 0) }.width(segment).fillMaxHeight().clip(CircleShape).background(MaterialTheme.colorScheme.primary))
            Row(Modifier.fillMaxSize()) {
                labels.forEachIndexed { i, label ->
                    val on = i == current
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .clickable(onClick = { onPick(i) })
                            .semantics { role = Role.Tab; selected = on },
                        contentAlignment = Alignment.Center
                    ) {
                        com.bisc.freiraum.ui.FitText(
                            label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (on) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Clip,
                            modifier = Modifier.padding(horizontal = 6.dp)
                        )
                    }
                }
            }
        }
    }
}

/** Small buttons for what the replica stands on: the page, light, dark. */
@Composable
private fun BackdropSwitch(current: ReplicaBackdrop, offered: List<ReplicaBackdrop>, onChange: (ReplicaBackdrop) -> Unit) {
    Row(
        modifier = Modifier.clip(RoundedCornerShape(50)).background(MaterialTheme.colorScheme.surfaceContainerHigh).padding(2.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        listOf(
            ReplicaBackdrop.PAGE to (Icons.Filled.Wallpaper to R.string.backdrop_page),
            ReplicaBackdrop.LIGHT to (Icons.Filled.LightMode to R.string.backdrop_light),
            ReplicaBackdrop.DARK to (Icons.Filled.DarkMode to R.string.backdrop_dark)
        ).filter { it.first in offered }.forEach { (value, iconAndLabel) ->
            val chosen = value == current
            val label = stringResource(iconAndLabel.second)
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(if (chosen) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent)
                    .clickable(onClick = { onChange(value) })
                    .semantics { contentDescription = label; role = Role.RadioButton; selected = chosen },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    iconAndLabel.first,
                    contentDescription = null,
                    tint = if (chosen) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

/** 1x, 2x, 3x: how much the replica is enlarged around the chosen part. */
@Composable
private fun ZoomSwitch(current: Int, onChange: (Int) -> Unit) {
    Row(
        modifier = Modifier.clip(RoundedCornerShape(50)).background(MaterialTheme.colorScheme.surfaceContainerHigh).padding(2.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        listOf(1, 2, 3).forEach { value ->
            val chosen = value == current
            val label = stringResource(R.string.replica_zoom, value)
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(if (chosen) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent)
                    .clickable(onClick = { onChange(value) })
                    .semantics { contentDescription = label; role = Role.RadioButton; selected = chosen },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "$value×",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (chosen) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/** A part's number in its color. */
@Composable
internal fun NumberBadge(number: Int, size: Dp = 24.dp, dot: Boolean = false) {
    Box(contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(stackNumberColor(number))
                .border(1.5.dp, Color.White, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(number.toString(), color = Color.White, fontWeight = FontWeight.Bold, fontSize = (size.value * 0.5f).sp, maxLines = 1)
        }
        if (dot) Box(
            Modifier
                .align(Alignment.TopEnd)
                .size(9.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary)
                .border(1.dp, Color.White, CircleShape)
        )
    }
}

// ---- Card 1: the screen ----

@Composable
private fun ScreenCard(
    draft: StackDraft,
    elements: List<StackElement>,
    selected: StackElement,
    states: List<Pair<String, String>>,
    stateId: String?,
    onState: (String?) -> Unit,
    markers: StackMarkers,
    onChoose: (StackElement) -> Unit,
    zoomable: Boolean,
    touchable: Boolean,
    backdrops: List<ReplicaBackdrop>,
    replica: @Composable () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(20.dp)).background(MaterialTheme.colorScheme.surfaceContainerLow).padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (states.size > 1) {
            val current = states.indexOfFirst { it.first == stateId }.takeIf { it > 0 } ?: 0
            ViewSwitch(states.map { it.second }, current) { i -> onState(if (i == 0) null else states[i].first) }
        }
        Replica(
            // Without parts to show, no numbers and no taps.
            elements = if (zoomable) elements.filter { it.state == null || it.state == stateId } else emptyList(),
            page = elements.first(),
            selected = selected,
            markers = markers,
            onChoose = if (zoomable) onChoose else { _ -> },
            zoom = if (zoomable) draft.zoom else 1,
            touchable = touchable,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            content = replica
        )
        // What the replica stands on and how near, below it, so the states above keep their room.
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            BackdropSwitch(draft.backdrop, backdrops) { draft.backdrop = it }
            if (zoomable) ZoomSwitch(draft.zoom) { draft.zoom = it }
        }
    }
}

/**
 * The page built from the launcher's own parts at the real screen size, drawn smaller, with every
 * touch held back; the numbers sit on top at full size. A tap on a part or its number opens its
 * options; a tap on free space opens the page's.
 */
@Composable
private fun Replica(
    elements: List<StackElement>,
    page: StackElement,
    selected: StackElement,
    markers: StackMarkers,
    onChoose: (StackElement) -> Unit,
    zoom: Int,
    touchable: Boolean = false,
    modifier: Modifier,
    content: @Composable () -> Unit
) {
    // The whole window, bars included, like the page on the home screen.
    val configuration = LocalConfiguration.current
    val root = androidx.compose.ui.platform.LocalView.current.rootView
    val density0 = LocalDensity.current
    val screenW = if (root.width > 0) with(density0) { root.width.toDp() } else configuration.screenWidthDp.dp
    val screenH = if (root.height > 0) with(density0) { root.height.toDp() } else configuration.screenHeightDp.dp + 48.dp
    BoxWithConstraints(modifier = modifier.padding(horizontal = 14.dp, vertical = 14.dp), contentAlignment = Alignment.Center) {
        val scale = minOf(maxWidth / screenW, maxHeight / screenH)
        val w = screenW * scale
        val h = screenH * scale
        val phoneShape = RoundedCornerShape(22.dp)
        val selectedColor = stackNumberColor(selected.number)
        val outline = MaterialTheme.colorScheme.outline
        val density = LocalDensity.current
        // Enlarged around a point of the page (in the page's own pixels): the chosen part, moved by a finger.
        val eff = scale * zoom
        val fullWpx = with(density) { screenW.toPx() }
        val fullHpx = with(density) { screenH.toPx() }
        val wPx = with(density) { w.toPx() }
        val hPx = with(density) { h.toPx() }
        val last = remember { floatArrayOf(0f, 0f, 1f) }
        var focus by remember { mutableStateOf(Offset(fullWpx / 2, fullHpx / 2)) }
        LaunchedEffect(selected.id, zoom) {
            val r = markers.bounds[selected.id]
            focus = if (r != null && selected !== page) Offset((r.center.x - last[0]) / last[2], (r.center.y - last[1]) / last[2])
            else Offset(fullWpx / 2, fullHpx / 2)
        }
        val tx = if (zoom == 1) 0f else (wPx / 2 - focus.x * eff).coerceIn(wPx - fullWpx * eff, 0f)
        val ty = if (zoom == 1) 0f else (hPx / 2 - focus.y * eff).coerceIn(hPx - fullHpx * eff, 0f)
        last[0] = tx; last[1] = ty; last[2] = eff
        Box(
            modifier = Modifier
                .size(w, h)
                .onGloballyPositioned { markers.container = it }
        ) {
            // The page itself.
            Box(
                Modifier
                    .size(w, h)
                    .clip(phoneShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            ) {
                Layout(content = {
                    androidx.compose.runtime.CompositionLocalProvider(LocalStackMarkers provides markers) { content() }
                }) { measurables, _ ->
                    val fullW = with(density) { screenW.roundToPx() }
                    val fullH = with(density) { screenH.roundToPx() }
                    val placeables = measurables.map { it.measure(Constraints.fixed(fullW, fullH)) }
                    layout(with(density) { w.roundToPx() }, with(density) { h.roundToPx() }) {
                        placeables.forEach {
                            it.placeWithLayer(0, 0) {
                                scaleX = eff; scaleY = eff
                                translationX = tx; translationY = ty
                                transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0f)
                            }
                        }
                    }
                }
            }
            // Frames: faint parts dashed, the chosen one in its color.
            Box(
                Modifier
                    .size(w, h)
                    .border(2.dp, outline, phoneShape)
                    .drawBehind {
                        val dash = PathEffect.dashPathEffect(floatArrayOf(8f, 6f))
                        elements.forEach { e ->
                            val r = markers.bounds[e.id] ?: return@forEach
                            if (!e.shown) drawRoundRect(outline, r.topLeft, r.size, CornerRadius(6.dp.toPx()), style = Stroke(1.5.dp.toPx(), pathEffect = dash))
                        }
                        val r = markers.bounds[selected.id]
                        if (r != null && selected !== page) {
                            val pad = 3.dp.toPx()
                            drawRoundRect(selectedColor, Offset(r.left - pad, r.top - pad), androidx.compose.ui.geometry.Size(r.width + 2 * pad, r.height + 2 * pad), CornerRadius(8.dp.toPx()), style = Stroke(2.dp.toPx()))
                        }
                    }
                    // Enlarged, a finger moves the view.
                    .pointerInput(zoom) {
                        if (zoom > 1) detectDragGestures { change, drag ->
                            change.consume()
                            focus = Offset(
                                (focus.x - drag.x / eff).coerceIn(0f, fullWpx),
                                (focus.y - drag.y / eff).coerceIn(0f, fullHpx)
                            )
                        }
                    }
                    // Lies over the page, so no touch reaches it: a tap chooses a part.
                    .then(if (touchable) Modifier else Modifier.pointerInput(elements) {
                        detectTapGestures { at ->
                            val hit = elements
                                .filter { it !== page }
                                .mapNotNull { e -> markers.bounds[e.id]?.takeIf { it.inflate(6.dp.toPx()).contains(at) }?.let { e to it } }
                                .minByOrNull { (_, r) -> r.width * r.height }
                            onChoose(hit?.first ?: page)
                        }
                    })
            )
            // The numbers, the page's on the corner of the frame.
            val badge = 24.dp
            val half = with(density) { (badge / 2).toPx() }
            val step = with(density) { (badge + 4.dp).toPx() }
            val placed = mutableListOf<Offset>()
            // Elements of one kind go without numbers: the chosen one is framed, a tap picks one.
            val numbered = !LocalCollection.current
            elements.forEach { e ->
                if (!numbered) return@forEach
                val at = if (e === page) Offset(with(density) { w.toPx() } - half, half)
                else markers.bounds[e.id]?.let { r -> Offset(r.left + r.width * e.anchor.x, r.top + r.height * e.anchor.y) } ?: return@forEach
                // Enlarged, a part out of view has no number.
                if (e !== page && markers.bounds[e.id]?.let { r -> r.right < 0f || r.left > wPx || r.bottom < 0f || r.top > hPx } == true) return@forEach
                var x = (at.x - half).coerceIn(-half, with(density) { w.toPx() } - half)
                var y = (at.y - half).coerceIn(-half, with(density) { h.toPx() } - half)
                // Where a number would cover one already there, it moves left, and down when there is no room.
                var tries = 0
                while (tries < 6 && placed.any { kotlin.math.abs(it.x - x) < step && kotlin.math.abs(it.y - y) < step }) {
                    if (x - step >= -half) x -= step else y += step
                    tries++
                }
                placed += Offset(x, y)
                val name = e.title
                Box(
                    modifier = Modifier
                        .layout { m, c -> val p = m.measure(c); layout(p.width, p.height) { p.place(x.roundToInt() - (p.width / 2 - half.roundToInt()), y.roundToInt() - (p.height / 2 - half.roundToInt())) } }
                        .size(44.dp)
                        .clip(CircleShape)
                        .clickable(onClick = { onChoose(e) })
                        .semantics { contentDescription = "${e.number}, $name" },
                    contentAlignment = Alignment.Center
                ) {
                    Box(Modifier.then(if (!e.shown) Modifier.graphicsLayerAlpha(0.6f) else Modifier)) { NumberBadge(e.number, badge) }
                }
            }
        }
    }
}

private fun Modifier.graphicsLayerAlpha(alpha: Float): Modifier = this.then(Modifier.layout { m, c ->
    val p = m.measure(c)
    layout(p.width, p.height) { p.placeWithLayer(0, 0) { this.alpha = alpha } }
})

private fun Rect.inflate(by: Float) = Rect(left - by, top - by, right + by, bottom + by)

// ---- Card 2: the list of parts ----

@Composable
private fun ElementsCard(
    elements: List<StackElement>,
    selected: StackElement,
    draft: StackDraft,
    header: (@Composable () -> Unit)?,
    add: StackListAdd?,
    focus: String?,
    onFocused: () -> Unit,
    onChoose: (StackElement) -> Unit,
    /** The line on top saying what the list is; off on a card whose head already says it. */
    intro: Boolean = true,
    headerAfter: String? = null,
    /** The open sections, when sections fold; null = they do not. */
    openSections: androidx.compose.runtime.MutableState<Set<String>>? = null
) {
    val listed = elements.filter { it.inList }
    val folded = { e: StackElement -> openSections != null && e.section != null && e.section !in openSections.value }
    val shown = listed.filter { !folded(it) }
    val headerAt = headerAfter?.takeIf { id -> shown.any { it.id == id } }
    // Right after the part it follows, or at the end.
    val addAfter = add?.let { a -> shown.find { it.id == a.after }?.id ?: shown.lastOrNull()?.id }
    val listState = androidx.compose.foundation.lazy.rememberLazyListState()
    // A part asked for from the replica: scroll to it (with its section above) and let it light up.
    var lit by remember { mutableStateOf<String?>(null) }
    androidx.compose.runtime.LaunchedEffect(focus) {
        val id = focus ?: return@LaunchedEffect
        // A part in a closed section: open it first.
        listed.find { it.id == id }?.section?.let { s ->
            if (openSections != null && s !in openSections.value) {
                openSections.value = openSections.value + s
                androidx.compose.runtime.withFrameNanos { }
            }
        }
        val now = listed.filter { !folded(it) }
        val keys = mutableListOf<String>()
        if (headerAt == null) keys += "intro"
        listed.forEachIndexed { i, e ->
            if (e.section != null && e.section != listed.getOrNull(i - 1)?.section) keys += "section_${e.section}"
            if (e !in now) return@forEachIndexed
            keys += e.id
            if (e.id == headerAt) keys += "intro"
            if (add != null && e.id == addAfter) keys += "add"
        }
        val index = keys.indexOf(id)
        if (index >= 0) {
            listState.animateScrollToItem(maxOf(0, index - 1))
            lit = id
        }
        onFocused()
    }
    androidx.compose.runtime.LaunchedEffect(lit) {
        if (lit != null) {
            kotlinx.coroutines.delay(1600)
            lit = null
        }
    }
    val glow = MaterialTheme.colorScheme.primaryContainer
    androidx.compose.foundation.lazy.LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(10.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (intro && headerAt == null) item(key = "intro") {
            if (header != null) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 4.dp)) { header() }
            } else {
                Text(
                    stringResource(R.string.stack_elements_intro),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                )
            }
        }
        listed.forEachIndexed { i, e ->
            val section = e.section
            if (intro && section != null && section != listed.getOrNull(i - 1)?.section) {
                if (openSections != null) item(key = "section_$section") {
                    val open = section in openSections.value
                    SectionFold(section, listed.count { it.section == section }, open) {
                        openSections.value = if (open) openSections.value - section else openSections.value + section
                    }
                } else item(key = "section_$section") {
                    Text(
                        section,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.padding(start = 8.dp, top = 12.dp, bottom = 4.dp)
                    )
                }
            }
            if (folded(e)) return@forEachIndexed
            item(key = e.id) {
                val chosen = e === selected
                val changed = draft.changed(e.draftKeys)
                val base = if (chosen) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainer
                val back by androidx.compose.animation.animateColorAsState(
                    if (lit == e.id) glow else base,
                    androidx.compose.animation.core.tween(if (lit == e.id) 250 else 900),
                    label = "lit"
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(back)
                        .then(if (lit == e.id) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(16.dp)) else Modifier)
                        .clickable(onClick = { onChoose(e) })
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    val lead = e.leading
                    if (lead != null) Box(Modifier.size(36.dp), contentAlignment = Alignment.Center) { lead() }
                    else NumberBadge(e.number, 28.dp, dot = changed)
                    Column(Modifier.weight(1f)) {
                        com.bisc.freiraum.ui.FitText(
                            e.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = if (e.shown) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Clip, modifier = Modifier
                        )
                        e.summary?.let { com.bisc.freiraum.ui.FitText(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Clip, modifier = Modifier) }
                    }
                    // A changed one in a list of pictures: the dot sits here.
                    if (lead != null && changed) Box(Modifier.size(9.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary))
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (header != null && e.id == headerAt) item(key = "intro") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 12.dp, bottom = 4.dp)) { header() }
            }
            if (add != null && e.id == addAfter) item(key = "add") { StackAddRow(add.label, add.onClick, add.blockedBy) }
        }
        if (add != null && addAfter == null) item(key = "add") { StackAddRow(add.label, add.onClick, add.blockedBy) }
    }
}

/** A section heading in a list that opens and closes the parts under it, with how many there are. */
@Composable
private fun SectionFold(title: String, count: Int, open: Boolean, onToggle: () -> Unit) {
    val turn by androidx.compose.animation.core.animateFloatAsState(if (open) 180f else 0f, label = "fold")
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .clickable(onClick = onToggle)
            .semantics { role = Role.Button }
            .heightIn(min = 56.dp)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
        Text(count.toString(), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Icon(Icons.Filled.ExpandMore, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.graphicsLayer { rotationZ = turn })
    }
}

/** The row in a stack's list that makes a new part; [after] is the part it follows, null = last.
 *  With [blockedBy] set it is greyed out and says why, e.g. a full page. */
class StackListAdd(val label: String, val after: String? = null, val blockedBy: String? = null, val onClick: () -> Unit)

/** The part shown in the replica right now, for replicas that draw only the chosen one. */
val LocalStackSelected = staticCompositionLocalOf { "" }

/** Goes to another part of the stack by its id, from inside a part's options. */
val LocalStackChoose = staticCompositionLocalOf<(String) -> Unit> { {} }

/** One section of a part's options: its name, its symbol on the button, what it holds. */
class StackTab(val label: String, val icon: androidx.compose.ui.graphics.vector.ImageVector?, val content: @Composable ColumnScope.() -> Unit)

/** The symbols of the sections, the same for the same kind of section everywhere. */
object TabIcons {
    val Symbol get() = Icons.Filled.Image
    val Content get() = Icons.Filled.GridView
    val Look get() = Icons.Filled.Palette
    val Visibility get() = Icons.Filled.Visibility
    val Form get() = Icons.Filled.AspectRatio
    val Size get() = Icons.Filled.OpenInFull
    val Widget get() = Icons.Filled.Widgets
    val Row get() = Icons.Filled.ViewAgenda
    val App get() = Icons.Filled.Apps
    val Folder get() = Icons.Filled.Folder
    val FolderOpen get() = Icons.Filled.FolderOpen
    val Window get() = Icons.Filled.WebAsset
    val Category get() = Icons.AutoMirrored.Filled.Label
    val Place get() = Icons.Filled.Place
    val Link get() = Icons.Filled.Language
    val Action get() = Icons.Filled.Bolt
    val Shape get() = Icons.Filled.Category
    val IconPack get() = Icons.Filled.Style
    val Extras get() = Icons.Filled.Extension
    val Search get() = Icons.Filled.Search
}

/** Where a stack's Adjust card draws the section buttons: above the options, so they stay in view
 *  while the options scroll. */
class StackTabsSlot {
    var owner: Any? = null
    var content by mutableStateOf<(@Composable () -> Unit)?>(null)
    /** The open section; kept here so the buttons on top and the options below always agree. */
    val tab = androidx.compose.runtime.mutableIntStateOf(0)
    /** What sits above the buttons and folds away on scrolling (the Dock's switch and kind). */
    var header by mutableStateOf<(@Composable () -> Unit)?>(null)
    var headerOwner: Any? = null
    var foldable by mutableStateOf(false)
    /** How much of the header is folded away, in pixels. */
    val fold = androidx.compose.runtime.mutableFloatStateOf(0f)
    var foldRequests by androidx.compose.runtime.mutableIntStateOf(0)
    /** Folds the header away, e.g. once the Dock's kind is picked. */
    fun foldHeader() { foldRequests++ }
}

val LocalStackTabsSlot = staticCompositionLocalOf<StackTabsSlot?> { null }

/** Puts [content] above the section buttons, where it folds away while the options scroll up and
 *  comes back by pulling down at their top. [foldable] false keeps it open (nothing to scroll to). */
@Composable
internal fun StackHeader(foldable: Boolean = true, content: @Composable () -> Unit) {
    val slot = LocalStackTabsSlot.current
    if (slot == null) { content(); return }
    val latest = androidx.compose.runtime.rememberUpdatedState(content)
    val token = remember { Any() }
    DisposableEffect(slot) {
        slot.headerOwner = token
        slot.header = { latest.value() }
        onDispose { if (slot.headerOwner === token) { slot.headerOwner = null; slot.header = null } }
    }
    androidx.compose.runtime.SideEffect { slot.foldable = foldable }
}

/** Sections inside one part's options, for parts with several sides (a folder: folder, icon,
 *  window, contents). [start] picks the first one shown. */
@Composable
internal fun ColumnScope.StackTabs(tabs: List<StackTab>, start: Int = 0) = StackSections(tabs, start)

@Composable
private fun ColumnScope.StackSections(tabs: List<StackTab>, start: Int) {
    val slot = LocalStackTabsSlot.current
    val own = rememberSaveable { mutableStateOf(start.coerceIn(0, tabs.lastIndex)) }
    val current = (if (slot != null) slot.tab.intValue else own.value).coerceIn(0, tabs.lastIndex)
    if (slot != null) {
        val latest = androidx.compose.runtime.rememberUpdatedState(tabs)
        val token = remember { Any() }
        DisposableEffect(slot) {
            slot.owner = token
            slot.tab.intValue = own.value
            slot.content = { SectionButtons(latest.value, slot.tab.intValue.coerceIn(0, latest.value.lastIndex)) { slot.tab.intValue = it; own.value = it } }
            onDispose { if (slot.owner === token) { slot.owner = null; slot.content = null } }
        }
    } else SectionButtons(tabs, current) { own.value = it }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(20.dp)) { tabs[current].content(this) }
}

/** The sections as big buttons of one size, the open one filled in the area's color. */
@Composable
private fun SectionButtons(tabs: List<StackTab>, current: Int, onPick: (Int) -> Unit) {
    com.bisc.freiraum.ui.EqualGrid(count = tabs.size, columns = if (tabs.size <= 3) tabs.size else 2, gap = 8.dp) { i ->
        val t = tabs[i]
        val on = i == current
        val ink = if (on) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
        val shape = RoundedCornerShape(16.dp)
        Column(
            modifier = Modifier
                .clip(shape)
                .background(if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainer)
                .then(if (on) Modifier else Modifier.border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape))
                .clickable(onClick = { onPick(i) })
                .semantics { role = Role.Tab; selected = on }
                .heightIn(min = 64.dp)
                .padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically)
        ) {
            t.icon?.let { Icon(it, contentDescription = null, tint = ink, modifier = Modifier.size(24.dp)) }
            WholeWordsText(t.label, MaterialTheme.typography.labelLarge.copy(color = ink), androidx.compose.ui.text.style.TextAlign.Center)
        }
    }
}

/** A search field on top of a long list. */
@Composable
internal fun StackSearchField(query: String, onQuery: (String) -> Unit, hint: String) {
    androidx.compose.material3.OutlinedTextField(
        value = query,
        onValueChange = onQuery,
        placeholder = { Text(hint) },
        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
        singleLine = true,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    )
}

/** A row that makes a new one, in a list. */
@Composable
internal fun StackAddRow(label: String, onClick: () -> Unit, blockedBy: String? = null) {
    val color = if (blockedBy == null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer.copy(alpha = if (blockedBy == null) 1f else 0.5f))
            .clickable(enabled = blockedBy == null, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(Modifier.size(36.dp), contentAlignment = Alignment.Center) {
            Icon(Icons.Filled.Add, contentDescription = null, tint = color)
        }
        Column {
            com.bisc.freiraum.ui.FitText(label, style = MaterialTheme.typography.titleMedium, color = color, maxLines = 1, softWrap = false, overflow = TextOverflow.Clip, modifier = Modifier)
            if (blockedBy != null) Text(blockedBy, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

// ---- Card 3: the chosen part's options ----

@Composable
private fun AdjustCard(element: StackElement, changed: Boolean, host: StackSubPageHost, showTitle: Boolean = true) {
    val sub = host.top
    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        // The options stay composed under an open detail page, which lives inside them.
        androidx.compose.runtime.key(element.id) {
            val tabsSlot = remember { StackTabsSlot() }
            val scroll = rememberScrollState()
            val headHeight = remember { IntArray(1) }
            val fold = tabsSlot.fold
            val foldable = tabsSlot.header != null && tabsSlot.foldable
            // Scrolling up first folds the header away; only pulling down at the top by hand brings it
            // back, so a fling to the top does not.
            val folding = remember(tabsSlot) {
                object : androidx.compose.ui.input.nestedscroll.NestedScrollConnection {
                    override fun onPreScroll(available: Offset, source: androidx.compose.ui.input.nestedscroll.NestedScrollSource): Offset {
                        if (tabsSlot.header == null || !tabsSlot.foldable || available.y >= 0f) return Offset.Zero
                        val f = fold.floatValue
                        val take = minOf(-available.y, headHeight[0] - f).coerceAtLeast(0f)
                        fold.floatValue = f + take
                        return Offset(0f, -take)
                    }
                    override fun onPostScroll(consumed: Offset, available: Offset, source: androidx.compose.ui.input.nestedscroll.NestedScrollSource): Offset {
                        if (available.y <= 0f || source != androidx.compose.ui.input.nestedscroll.NestedScrollSource.UserInput) return Offset.Zero
                        val f = minOf(fold.floatValue, headHeight[0].toFloat())
                        val give = minOf(available.y, f)
                        fold.floatValue = f - give
                        return Offset(0f, give)
                    }
                }
            }
            LaunchedEffect(foldable) { if (!foldable) fold.floatValue = 0f }
            LaunchedEffect(tabsSlot.foldRequests) {
                if (tabsSlot.foldRequests > 0 && foldable) androidx.compose.animation.core.animate(fold.floatValue, headHeight[0].toFloat()) { v, _ -> fold.floatValue = v }
            }
            // A new section starts at its top.
            LaunchedEffect(tabsSlot.tab.intValue) { scroll.scrollTo(0) }
            Column(Modifier.fillMaxSize().hideIf(sub != null).nestedScroll(folding)) {
                AdjustHead(element, changed, showTitle)
                tabsSlot.header?.let { head ->
                    Box(
                        Modifier
                            .padding(horizontal = 12.dp)
                            .clipToBounds()
                            .layout { m, c ->
                                val p = m.measure(c.copy(minHeight = 0, maxHeight = androidx.compose.ui.unit.Constraints.Infinity))
                                headHeight[0] = p.height
                                val h = (p.height - fold.floatValue.toInt()).coerceAtLeast(0)
                                layout(p.width, h) { p.place(0, h - p.height) }
                            }
                            .padding(top = 8.dp)
                    ) { head() }
                }
                tabsSlot.content?.let { Box(Modifier.padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 4.dp)) { it() } }
                androidx.compose.runtime.CompositionLocalProvider(LocalStackTabsSlot provides tabsSlot) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(scroll)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp),
                    content = element.options
                )
                }
            }
        }
        if (sub != null) {
            Column(Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = { sub.onBack() })
                        .padding(horizontal = 8.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.settings_back))
                    com.bisc.freiraum.ui.FitText(sub.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Clip, modifier = Modifier)
                }
                sub.header.value?.let { Box(Modifier.padding(horizontal = 12.dp)) { it() } }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) { sub.content.value(this) }
            }
        }
    }
}

/** Number, name and, where there is one, the part in small with "Automatic" or "Own look". */
@Composable
private fun AdjustHead(element: StackElement, changed: Boolean, showTitle: Boolean = true) {
    if (!showTitle && element.ownLook != true) return
    Column(Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 4.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (showTitle) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            val lead = element.leading
            if (lead != null) Box(Modifier.size(36.dp), contentAlignment = Alignment.Center) { lead() } else NumberBadge(element.number, 28.dp, dot = changed)
            com.bisc.freiraum.ui.FitText(element.title, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Clip, modifier = Modifier.weight(1f))
        }
        // Only a look of its own is worth a line, with the way back to the design's.
        if (element.ownLook == true) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(R.string.settings_look_custom),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                AutoResetChip(onClick = element.onResetLook, label = stringResource(R.string.settings_look_reset))
            }
        }
    }
}

/** Measured and kept, but not placed: not drawn and not touchable. */
private fun Modifier.hideIf(hidden: Boolean): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints)
    layout(placeable.width, placeable.height) { if (!hidden) placeable.place(0, 0) }
}

/** Turns a part on or off: a card of its own above its options, the part's name and a switch, its
 *  tip behind the bulb. Off, the options below go ([StackShown]). */
@Composable
internal fun StackShowSwitch(
    title: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
    info: String? = null,
    enabled: Boolean = true,
    /** What belongs to the switch itself and holds for all of the part's tabs (the Dock's kind),
     *  inside the same card under it, while on. */
    below: (@Composable () -> Unit)? = null
) {
    val scheme = androidx.compose.material3.MaterialTheme.colorScheme
    @Suppress("NAME_SHADOWING") val info = info.takeIf { LocalShowSettingsTips.current }
    var tipOpen by androidx.compose.runtime.saveable.rememberSaveable(info) { androidx.compose.runtime.mutableStateOf(false) }
    val ink = if (checked) scheme.onPrimaryContainer else scheme.onSurface
    Column(
        Modifier
            .fillMaxWidth()
            .clip(androidx.compose.foundation.shape.RoundedCornerShape(24.dp))
            .background(if (checked) scheme.primaryContainer else scheme.surfaceContainerHigh)
            .border(1.dp, if (checked) scheme.primary.copy(alpha = 0.5f) else scheme.outlineVariant, androidx.compose.foundation.shape.RoundedCornerShape(24.dp))
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .clickable(enabled = enabled, role = androidx.compose.ui.semantics.Role.Switch) { onChange(!checked) }
                .heightIn(min = 68.dp)
                .padding(start = 20.dp, end = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            androidx.compose.material3.Text(title, style = androidx.compose.material3.MaterialTheme.typography.titleMedium, color = ink, modifier = Modifier.weight(1f))
            if (info != null) TipButton(tipOpen, { tipOpen = !tipOpen })
            androidx.compose.material3.Switch(checked = checked, onCheckedChange = null, enabled = enabled)
        }
        androidx.compose.animation.AnimatedVisibility(tipOpen && info != null) {
            androidx.compose.material3.Text(
                info.orEmpty(),
                style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                color = ink.copy(alpha = 0.8f),
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 16.dp)
            )
        }
        if (below != null) androidx.compose.animation.AnimatedVisibility(checked) {
            Column {
                androidx.compose.material3.HorizontalDivider(color = scheme.primary.copy(alpha = 0.25f), modifier = Modifier.padding(horizontal = 16.dp))
                below()
            }
        }
    }
}

/** A part's options while it is on; off, they go. */
@Composable
internal fun StackShown(shown: Boolean, content: @Composable ColumnScope.() -> Unit) {
    androidx.compose.animation.AnimatedVisibility(shown) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(20.dp), content = content)
    }
}

/** The options under a switched-off part: still there to see, but dimmed. */
@Composable
internal fun StackDimmed(dimmed: Boolean, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().then(if (dimmed) Modifier.graphicsLayerAlpha(0.45f) else Modifier),
        verticalArrangement = Arrangement.spacedBy(20.dp),
        content = content
    )
}
