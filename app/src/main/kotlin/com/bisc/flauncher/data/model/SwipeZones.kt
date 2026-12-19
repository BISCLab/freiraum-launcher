package com.bisc.flauncher.data.model

import org.json.JSONArray
import org.json.JSONObject

/** The way a finger swipes on the home screen. */
enum class SwipeDirection {
    UP, DOWN, LEFT, RIGHT;

    val horizontal: Boolean get() = this == LEFT || this == RIGHT

    /** The side of the map a swipe this way leads to: swiping up shows the page below. */
    val mapDirection: MapDirection get() = when (this) {
        UP -> MapDirection.DOWN
        DOWN -> MapDirection.UP
        LEFT -> MapDirection.RIGHT
        RIGHT -> MapDirection.LEFT
    }

    /** The gesture of the same name, for what a swipe does when no zone says otherwise. */
    val gesture: HomeGesture? get() = when (this) {
        UP -> HomeGesture.SWIPE_UP
        DOWN -> HomeGesture.SWIPE_DOWN
        else -> null
    }
}

/** What a zone does with a swipe that starts in it. */
enum class ZoneKind {
    /** As without zones: a page lying that way, else the Dock or Panel waiting for it, else the gesture. */
    AUTO,
    /** On to the page lying that way; where there is none, what the gesture is set to. */
    MAP,
    PANEL,
    DOCK,
    /** [ZoneAction.action]. */
    ACTION
}

data class ZoneAction(val kind: ZoneKind = ZoneKind.AUTO, val action: GestureAction? = null) {
    companion object {
        val AUTO = ZoneAction()
    }
}

/** One band across the screen, from the band above down to [bottom] (0..1 of the height); with a
 *  [split] (0..1 of the width) its left and right part do different things. */
data class ZoneBand(val bottom: Float, val left: ZoneAction = ZoneAction.AUTO, val split: Float? = null, val right: ZoneAction? = null)

/** The zones of one swipe direction, top to bottom; the last band always ends at the bottom. */
data class SwipeZones(val bands: List<ZoneBand> = listOf(ZoneBand(1f))) {
    val isPlain: Boolean get() = bands.size == 1 && bands[0].split == null && bands[0].left.kind == ZoneKind.AUTO

    /** What a swipe starting at [x], [y] (0..1 of the screen) does. */
    fun actionAt(x: Float, y: Float): ZoneAction {
        val band = bands.firstOrNull { y <= it.bottom } ?: bands.last()
        val split = band.split
        return if (split != null && x > split) band.right ?: band.left else band.left
    }

    companion object {
        val PLAIN = SwipeZones()
    }
}

/** Every direction's zones for all Widgets pages, and the pages that have their own. */
data class SwipeZoneSet(
    val global: Map<SwipeDirection, SwipeZones> = emptyMap(),
    val pages: Map<Long, Map<SwipeDirection, SwipeZones>> = emptyMap()
) {
    fun zonesFor(pageId: Long, direction: SwipeDirection): SwipeZones =
        pages[pageId]?.get(direction) ?: global[direction] ?: SwipeZones.PLAIN

    fun toJson(): String = JSONObject().apply {
        put("global", directionsJson(global))
        put("pages", JSONObject().apply { pages.forEach { (id, zones) -> put(id.toString(), directionsJson(zones)) } })
    }.toString()

    companion object {
        fun fromJson(text: String?): SwipeZoneSet {
            if (text.isNullOrBlank()) return SwipeZoneSet()
            return runCatching {
                val json = JSONObject(text)
                val pages = json.optJSONObject("pages")
                SwipeZoneSet(
                    global = directions(json.optJSONObject("global")),
                    pages = pages?.keys()?.asSequence()?.mapNotNull { key -> key.toLongOrNull()?.let { it to directions(pages.optJSONObject(key)) } }?.toMap().orEmpty()
                )
            }.getOrDefault(SwipeZoneSet())
        }

        private fun directionsJson(map: Map<SwipeDirection, SwipeZones>) = JSONObject().apply {
            map.forEach { (direction, zones) ->
                if (!zones.isPlain) put(direction.name, JSONArray(zones.bands.map(::bandJson)))
            }
        }

        private fun directions(json: JSONObject?): Map<SwipeDirection, SwipeZones> {
            json ?: return emptyMap()
            return SwipeDirection.entries.mapNotNull { direction ->
                val array = json.optJSONArray(direction.name) ?: return@mapNotNull null
                val bands = (0 until array.length()).mapNotNull { i -> array.optJSONObject(i)?.let(::band) }
                if (bands.isEmpty()) null else direction to SwipeZones(bands.sortedBy { it.bottom }.let { b -> b.dropLast(1) + b.last().copy(bottom = 1f) })
            }.toMap()
        }

        private fun bandJson(band: ZoneBand) = JSONObject().apply {
            put("bottom", band.bottom.toDouble())
            put("left", actionJson(band.left))
            band.split?.let { put("split", it.toDouble()) }
            band.right?.let { put("right", actionJson(it)) }
        }

        private fun band(json: JSONObject) = ZoneBand(
            bottom = json.optDouble("bottom", 1.0).toFloat().coerceIn(0f, 1f),
            left = action(json.optJSONObject("left")),
            split = if (json.has("split")) json.optDouble("split").toFloat().coerceIn(0f, 1f) else null,
            right = json.optJSONObject("right")?.let(::action)
        )

        private fun actionJson(action: ZoneAction) = JSONObject().apply {
            put("kind", action.kind.name)
            action.action?.let { a -> put("type", a.type.name); a.payload?.let { put("payload", it) } }
        }

        private fun action(json: JSONObject?): ZoneAction {
            json ?: return ZoneAction.AUTO
            val kind = ZoneKind.entries.firstOrNull { it.name == json.optString("kind") } ?: ZoneKind.AUTO
            val type = GestureActionType.entries.firstOrNull { it.name == json.optString("type") }
            return ZoneAction(kind, type?.let { GestureAction(it, json.optString("payload").takeIf { p -> p.isNotEmpty() }) })
        }
    }
}
