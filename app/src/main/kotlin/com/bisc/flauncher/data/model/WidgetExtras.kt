package com.bisc.flauncher.data.model

import com.bisc.flauncher.data.design.DesignJson
import org.json.JSONObject

/**
 * What one widget sets for itself beyond its common look, kept as one text column on its row or
 * folder item: the look of its paging buttons (null = the design's) and, for music, whether the
 * cover is rounded (null = as it was before this was per widget).
 */
data class WidgetExtras(
    val arrows: WidgetPaging? = null,
    val coverRounded: Boolean? = null
)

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
            coverRounded = if (json.has("coverRounded")) json.optBoolean("coverRounded") else null
        )
    }.getOrDefault(WidgetExtras())
}

fun WidgetExtras.encoded(): String? {
    if (arrows == null && coverRounded == null) return null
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
    }.toString()
}

val PageRow.extras: WidgetExtras get() = widgetExtrasOf(widgetExtras)
fun PageRow.withExtras(extras: WidgetExtras): PageRow = copy(widgetExtras = extras.encoded())
val FolderItem.extras: WidgetExtras get() = widgetExtrasOf(widgetExtras)
