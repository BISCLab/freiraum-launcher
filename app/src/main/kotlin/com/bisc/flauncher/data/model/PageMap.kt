package com.bisc.flauncher.data.model

/** A place on the page map; x grows to the right, y downwards. Home is at 0/0. */
data class MapSpot(val x: Int, val y: Int) {
    fun next(direction: MapDirection) = MapSpot(x + direction.dx, y + direction.dy)

    companion object {
        val HOME = MapSpot(0, 0)
    }
}

/** Where a swipe leads: swiping to the left shows the page on the right, so a direction names the
 *  side the next page lies on, not the finger's way. */
enum class MapDirection(val dx: Int, val dy: Int) {
    LEFT(-1, 0), RIGHT(1, 0), UP(0, -1), DOWN(0, 1);

    val horizontal: Boolean get() = dy == 0
    val opposite: MapDirection get() = when (this) { LEFT -> RIGHT; RIGHT -> LEFT; UP -> DOWN; DOWN -> UP }
}

/**
 * The pages laid out around Home, and every rule about them in one place: who is next to whom,
 * where a new page may go, and which pages lose their way back when one is taken off. Every page
 * on the map is linked to Home through its neighbors.
 */
class PageMap(pages: List<LauncherPage>) {
    val home: LauncherPage? = pages.find { it.isHome }

    /** The pages that have a place. Home is always at 0/0, whatever is stored. */
    val placed: Map<MapSpot, LauncherPage> = buildMap {
        pages.forEach { page ->
            val spot = if (page.isHome) MapSpot.HOME else spotOrNull(page) ?: return@forEach
            if (!page.isHome && spot == MapSpot.HOME) return@forEach
            putIfAbsent(spot, page)
        }
        home?.let { put(MapSpot.HOME, it) }
    }.let(::linkedToHome)

    private val spots: Map<Long, MapSpot> = placed.entries.associate { (spot, page) -> page.id to spot }

    /** The pages without a place: reached by gesture, Dock or link only. */
    val shelf: List<LauncherPage> = pages.filter { it.id !in spots }

    fun spotOf(pageId: Long): MapSpot? = spots[pageId]

    fun pageAt(spot: MapSpot): LauncherPage? = placed[spot]

    /**
     * The page next to [pageId] towards [direction]. With [endless] on for that axis, the last page of
     * an unbroken line of pages leads back to its first; a single page does not wrap.
     */
    fun neighbor(pageId: Long, direction: MapDirection, endless: Boolean = false): LauncherPage? {
        val spot = spots[pageId] ?: return null
        placed[spot.next(direction)]?.let { return it }
        if (!endless) return null
        val line = lineThrough(spot, direction.horizontal)
        if (line.size < 2) return null
        return placed[if (direction == MapDirection.LEFT || direction == MapDirection.UP) line.last() else line.first()]
    }

    /** The unbroken line of pages through [spot], from left to right or top to bottom. */
    fun lineThrough(spot: MapSpot, horizontal: Boolean): List<MapSpot> {
        if (spot !in placed) return emptyList()
        val back = if (horizontal) MapDirection.LEFT else MapDirection.UP
        var first = spot
        while (first.next(back) in placed) first = first.next(back)
        return generateSequence(first) { it.next(back.opposite).takeIf { next -> next in placed } }.toList()
    }

    /** The empty places a new page can go: next to a page already on the map. */
    fun openSpots(): Set<MapSpot> =
        placed.keys.flatMap { spot -> MapDirection.entries.map { spot.next(it) } }.filter { it !in placed }.toSet()

    /** Whether a page may be put on [spot], coming from [movingId] (null = a new page). */
    fun canPlace(spot: MapSpot, movingId: Long? = null): Boolean {
        if (spot == MapSpot.HOME) return false
        val others = placed.filterValues { it.id != movingId }
        if (spot in others) return false
        val after = others.keys + spot
        return reachableFromHome(after) == after
    }

    /** The pages that would lose their way to Home if [pageId] left the map, itself included. */
    fun cutOffWithout(pageId: Long): Set<Long> {
        val spot = spots[pageId] ?: return emptySet()
        if (spot == MapSpot.HOME) return emptySet()
        val rest = placed.keys - spot
        val kept = reachableFromHome(rest)
        return (placed.keys - kept).mapNotNull { placed[it]?.id }.toSet()
    }

    /** The smallest box around every page, for drawing the map. */
    fun bounds(): Pair<MapSpot, MapSpot> {
        val keys = placed.keys.ifEmpty { setOf(MapSpot.HOME) }
        return MapSpot(keys.minOf { it.x }, keys.minOf { it.y }) to MapSpot(keys.maxOf { it.x }, keys.maxOf { it.y })
    }

    private companion object {
        fun spotOrNull(page: LauncherPage): MapSpot? {
            val x = page.mapX ?: return null
            val y = page.mapY ?: return null
            return MapSpot(x, y)
        }

        fun reachableFromHome(spots: Set<MapSpot>): Set<MapSpot> {
            if (MapSpot.HOME !in spots) return emptySet()
            val seen = mutableSetOf(MapSpot.HOME)
            val queue = ArrayDeque(listOf(MapSpot.HOME))
            while (queue.isNotEmpty()) {
                val spot = queue.removeFirst()
                MapDirection.entries.map { spot.next(it) }.filter { it in spots && seen.add(it) }.forEach(queue::addLast)
            }
            return seen
        }

        /** Stored places that lost their link to Home (an old or broken map) go to the shelf. */
        fun linkedToHome(map: Map<MapSpot, LauncherPage>): Map<MapSpot, LauncherPage> {
            val kept = reachableFromHome(map.keys)
            return map.filterKeys { it in kept }
        }
    }
}
