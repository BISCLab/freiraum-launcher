package com.bisc.freiraum.data.widgets

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import com.bisc.freiraum.data.weather.GadgetbridgeWeatherReceiver
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** What other apps may do with Freiraum: [on] for all of them, then weather and each widget app. */
data class ConnectionState(val on: Boolean = false, val weather: Boolean = false, val widgetApps: Set<String> = emptySet()) {
    val weatherAllowed: Boolean get() = on && weather
    fun widgetAppAllowed(packageName: String): Boolean = on && packageName in widgetApps
}

/**
 * The connections to other apps, all off until the user turns them on: weather sent in the
 * Gadgetbridge format, and widgets apps offer. While weather is off, its receiver is switched off
 * in the system, so no app can reach it at all; while a widget app is off, Freiraum doesn't ask it.
 * Kept on the phone only, not in backups: a restored backup never opens a connection by itself.
 */
object AppConnections {
    private const val PREFS = "connections"
    private const val ON = "on"
    private const val WEATHER = "weather"
    private const val WIDGET_APPS = "widget_apps"
    private const val SETTLED = "settled"

    private val state = MutableStateFlow(ConnectionState())
    @Volatile private var loaded = false

    fun state(context: Context): StateFlow<ConnectionState> {
        if (!loaded) synchronized(this) {
            if (!loaded) {
                val p = prefs(context)
                state.value = ConnectionState(p.getBoolean(ON, false), p.getBoolean(WEATHER, false), p.getStringSet(WIDGET_APPS, emptySet()).orEmpty().toSet())
                loaded = true
            }
        }
        return state.asStateFlow()
    }

    fun current(context: Context): ConnectionState = state(context).value

    fun setOn(context: Context, on: Boolean) = save(context, current(context).copy(on = on))
    fun setWeather(context: Context, on: Boolean) = save(context, current(context).copy(weather = on))
    fun setWidgetApp(context: Context, packageName: String, on: Boolean) =
        current(context).let { save(context, it.copy(widgetApps = if (on) it.widgetApps + packageName else it.widgetApps - packageName)) }

    /** The apps that say they offer widgets, from the system's list alone: none of them is asked anything. */
    fun widgetApps(context: Context): List<String> =
        runCatching { context.packageManager.queryIntentContentProviders(Intent(SourceWidgets.ACTION_SOURCE), 0) }.getOrDefault(emptyList())
            .mapNotNull { it.providerInfo?.packageName }.distinct()

    /**
     * Once, on the first start with this setting: what is already in use stays on, so an update
     * takes nothing away. A new install starts with everything off.
     */
    fun settle(context: Context, weatherInUse: Boolean, placedWidgetPayloads: List<String>) {
        val p = prefs(context)
        if (p.getBoolean(SETTLED, false)) return
        val apps = placedWidgetPayloads.mapNotNull { SourceWidgets.parsePayload(it)?.authority }
            .mapNotNull { SourceWidgets.packageOf(context, it) }.toSet()
        val now = ConnectionState(on = weatherInUse || apps.isNotEmpty(), weather = weatherInUse, widgetApps = apps)
        p.edit().putBoolean(SETTLED, true).apply()
        save(context, now)
    }

    private fun save(context: Context, now: ConnectionState) {
        state(context)
        prefs(context).edit().putBoolean(ON, now.on).putBoolean(WEATHER, now.weather).putStringSet(WIDGET_APPS, now.widgetApps).apply()
        state.value = now
        applyWeather(context, now.weatherAllowed)
    }

    /** Switches the weather receiver on or off in the system. */
    private fun applyWeather(context: Context, on: Boolean) {
        runCatching {
            context.packageManager.setComponentEnabledSetting(
                ComponentName(context, GadgetbridgeWeatherReceiver::class.java),
                if (on) PackageManager.COMPONENT_ENABLED_STATE_ENABLED else PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                PackageManager.DONT_KILL_APP
            )
        }
    }

    private fun prefs(context: Context) = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}
