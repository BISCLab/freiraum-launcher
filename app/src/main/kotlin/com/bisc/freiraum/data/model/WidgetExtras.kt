package com.bisc.freiraum.data.model

import com.bisc.freiraum.data.design.DesignJson
import org.json.JSONObject

/**
 * What one widget sets for itself beyond its common look, kept as one text column on its row or
 * folder item: the look of its paging buttons (null = the design's) and, for music, whether the
 * cover is rounded (null = as it was before this was per widget). On a page's Dock row: the bar the
 * icons float in, and whether the Dock's background shows.
 */
data class WidgetExtras(
    val arrows: WidgetPaging? = null,
    val coverRounded: Boolean? = null,
    /** The Dock's bar around its icons; null = none. */
    val dockBar: Boolean? = null,
    /** The bar's own look; null = automatic, like a search field in the Dock. */
    val dockBarLook: ElementAppearance? = null,
    val dockBarCorner: Int? = null,
    /** False = no background behind the Dock, the icons (and their bar) float on the page. */
    val dockBack: Boolean? = null
) {
    val hasDockBar: Boolean get() = dockBar == true
    val showsDockBack: Boolean get() = dockBack != false
}

fun widgetExtrasOf(text: String?): WidgetExtras {
    if (text.isNullOrBlank()) return WidgetExtras()
    return runCatching {
        val json = JSONObject(text)
        WidgetExtras(
            arrows = json.optJSONObject("arrows")?.let { a ->
                WidgetPaging(
                    arrowStyle = WidgetArrowStyle.entries.firstOrNull { it.name == a.optString("style") } ?: WidgetArrowStyle.CHEVRON,
                    alphaPercent = a.optInt("alpha", 100).coerceIn(0, 100),
                    appearance = a.optJSONObject("look")?.let(DesignJson::appearance),
                    cornerRadiusPercent = a.optInt("corner", 40).coerceIn(0, 100)
                )
            },
            coverRounded = if (json.has("coverRounded")) json.optBoolean("coverRounded") else null,
            dockBar = if (json.has("dockBar")) json.optBoolean("dockBar") else null,
            dockBarLook = json.optJSONObject("dockBarLook")?.let(DesignJson::appearance),
            dockBarCorner = if (json.has("dockBarCorner")) json.optInt("dockBarCorner").coerceIn(0, 100) else null,
            dockBack = if (json.has("dockBack")) json.optBoolean("dockBack") else null
        )
    }.getOrDefault(WidgetExtras())
}

fun WidgetExtras.encoded(): String? {
    if (this == WidgetExtras()) return null
    return JSONObject().apply {
        arrows?.let { a ->
            put("arrows", JSONObject().apply {
                put("style", a.arrowStyle.name)
                put("alpha", a.alphaPercent)
                put("corner", a.cornerRadiusPercent)
                a.appearance?.let { put("look", DesignJson.appearanceJson(it)) }
            })
        }
        coverRounded?.let { put("coverRounded", it) }
        dockBar?.let { put("dockBar", it) }
        dockBarLook?.let { put("dockBarLook", DesignJson.appearanceJson(it)) }
        dockBarCorner?.let { put("dockBarCorner", it) }
        dockBack?.let { put("dockBack", it) }
    }.toString()
}

val PageRow.extras: WidgetExtras get() = widgetExtrasOf(widgetExtras)
fun PageRow.withExtras(extras: WidgetExtras): PageRow = copy(widgetExtras = extras.encoded())
val FolderItem.extras: WidgetExtras get() = widgetExtrasOf(widgetExtras)
