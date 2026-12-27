package com.bisc.flauncher.data.widgets

import android.content.Context
import android.content.Intent
import android.net.Uri
import org.json.JSONArray
import org.json.JSONObject

/** One widget an app offers to Freiraum. */
data class SourceWidgetInfo(val packageName: String, val authority: String, val id: String, val name: String, val appLabel: String) {
    val payload: String get() = SourceWidgets.PREFIX + authority + "/" + id
}

/** One row of a list widget. [open] is the app's own key for what a tap opens. */
data class SourceWidgetRow(val text: String, val sub: String?, val progress: Float?, val color: Int?, val symbol: String?, val open: String?)

/** What a widget shows right now: a list of rows, or one big value. */
data class SourceWidgetData(
    val title: String?,
    val template: String,
    val rows: List<SourceWidgetRow>,
    val value: String?,
    val sub: String?,
    val progress: Float?,
    val empty: String?,
    val open: String?
)

/**
 * Widgets from other apps, drawn by Freiraum in its own look. An app shows it takes part with a
 * content provider that has an intent filter for [ACTION_SOURCE]. Freiraum asks it through
 * [android.content.ContentResolver.call]: [METHOD_LIST] gives its widgets, [METHOD_GET] the data of
 * one. Data is plain JSON text, never code or views. When its data changes, the app calls
 * notifyChange on content://its.authority/ and Freiraum asks again. A tap starts the app with
 * [ACTION_OPEN] and the row's key in [EXTRA_ITEM]. Everything stays on the phone.
 */
object SourceWidgets {
    const val ACTION_SOURCE = "com.bisc.freiraum.WIDGET_SOURCE"
    const val ACTION_OPEN = "com.bisc.freiraum.OPEN_ITEM"
    const val EXTRA_ITEM = "item"
    const val METHOD_LIST = "freiraum.widgets"
    const val METHOD_GET = "freiraum.widget"
    const val KEY_JSON = "json"
    const val PREFIX = "source:"

    private const val MAX_JSON = 64_000
    private const val MAX_ROWS = 12
    private const val MAX_TEXT = 120

    fun isSource(payload: String): Boolean = payload.startsWith(PREFIX)

    /** Names of the widgets found so far, by payload, for lists that name a placed widget. */
    private val names = java.util.concurrent.ConcurrentHashMap<String, String>()

    fun nameOf(payload: String): String? = names[payload]

    /** Authority and widget id from a row's payload. */
    fun parsePayload(payload: String): Pair<String, String>? {
        if (!isSource(payload)) return null
        val rest = payload.removePrefix(PREFIX)
        val slash = rest.indexOf('/')
        if (slash <= 0 || slash == rest.lastIndex) return null
        return rest.substring(0, slash) to rest.substring(slash + 1)
    }

    fun uri(authority: String): Uri = Uri.parse("content://$authority/")

    /** Every widget the installed apps offer. */
    fun discover(context: Context): List<SourceWidgetInfo> {
        val pm = context.packageManager
        val providers = runCatching { pm.queryIntentContentProviders(Intent(ACTION_SOURCE), 0) }.getOrDefault(emptyList())
        return providers.mapNotNull { it.providerInfo }.flatMap { info ->
            val authority = info.authority?.split(';')?.firstOrNull() ?: return@flatMap emptyList()
            val appLabel = runCatching { pm.getApplicationLabel(pm.getApplicationInfo(info.packageName, 0)).toString() }.getOrDefault(info.packageName)
            val json = call(context, authority, METHOD_LIST, null) ?: return@flatMap emptyList()
            val list = runCatching { JSONArray(json) }.getOrNull() ?: return@flatMap emptyList()
            (0 until minOf(list.length(), 20)).mapNotNull { i ->
                val o = list.optJSONObject(i) ?: return@mapNotNull null
                val id = o.optString("id").take(60).takeIf { it.isNotBlank() && '/' !in it } ?: return@mapNotNull null
                SourceWidgetInfo(info.packageName, authority, id, o.optString("name").take(MAX_TEXT).ifBlank { id }, appLabel)
            }
        }.onEach { names[it.payload] = "${it.name} · ${it.appLabel}" }
    }

    /** The app that answers for [authority], if it is still there. */
    fun packageOf(context: Context, authority: String): String? =
        runCatching { context.packageManager.resolveContentProvider(authority, 0)?.packageName }.getOrNull()

    fun load(context: Context, authority: String, id: String): SourceWidgetData? =
        call(context, authority, METHOD_GET, id)?.let { runCatching { parse(JSONObject(it)) }.getOrNull() }

    private fun call(context: Context, authority: String, method: String, arg: String?): String? = runCatching {
        // Only apps that take part on purpose: their provider has to answer to the action.
        context.contentResolver.call(uri(authority), method, arg, null)?.getString(KEY_JSON)
    }.getOrNull()?.takeIf { it.length <= MAX_JSON }

    internal fun parse(o: JSONObject): SourceWidgetData {
        fun JSONObject.text(key: String) = optString(key).take(MAX_TEXT).takeIf { has(key) && it.isNotBlank() }
        fun JSONObject.fraction(key: String) = if (has(key)) optDouble(key, -1.0).toFloat().takeIf { it in 0f..1f } else null
        fun JSONObject.color(key: String) = text(key)?.let { runCatching { android.graphics.Color.parseColor(it) }.getOrNull() }
        val rows = o.optJSONArray("rows")?.let { array ->
            (0 until minOf(array.length(), MAX_ROWS)).mapNotNull { i ->
                val r = array.optJSONObject(i) ?: return@mapNotNull null
                val text = r.text("text") ?: return@mapNotNull null
                SourceWidgetRow(text, r.text("sub"), r.fraction("progress"), r.color("color"), r.text("symbol"), r.text("open"))
            }
        }.orEmpty()
        return SourceWidgetData(
            title = o.text("title"),
            template = if (o.optString("template") == "value") "value" else "list",
            rows = rows,
            value = o.text("value"),
            sub = o.text("sub"),
            progress = o.fraction("progress"),
            empty = o.text("empty"),
            open = o.text("open")
        )
    }

    /** Opens what a tap means in the app: the row's key, or the app itself without one. */
    fun open(context: Context, packageName: String, item: String?) {
        val intent = if (item != null) Intent(ACTION_OPEN).setPackage(packageName).putExtra(EXTRA_ITEM, item)
            else context.packageManager.getLaunchIntentForPackage(packageName) ?: return
        runCatching { context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            .onFailure { context.packageManager.getLaunchIntentForPackage(packageName)?.let { runCatching { context.startActivity(it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } } }
    }
}
