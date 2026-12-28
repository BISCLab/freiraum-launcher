package com.bisc.freiraum.data.widgets

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import com.bisc.freiraum.data.weather.GadgetbridgeWeatherReceiver
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Which other apps may reach Freiraum: [on] for all of them, then each app by its package. */
data class ConnectionState(val on: Boolean = false, val apps: Set<String> = emptySet()) {
    /** Whether any app that sends weather is allowed. */
    val weatherAllowed: Boolean get() = on && apps.any { it in AppConnections.WEATHER_APPS }
    fun appAllowed(packageName: String): Boolean = on && packageName in apps
}

/** An installed app that can connect, and what it does. */
data class ConnectableApp(val packageName: String, val weather: Boolean, val widgets: Boolean)

/**
 * The connections to other apps, all off until the user turns them on: weather sent in the
 * Gadgetbridge format, and widgets apps offer. While no weather app is allowed, the receiver is
 * switched off in the system, so no app can reach it at all; while a widget app is off, Freiraum
 * doesn't ask it.
 * Kept on the phone only, not in backups: a restored backup never opens a connection by itself.
 */
object AppConnections {
    private const val PREFS = "connections"
    private const val ON = "on"
    private const val APPS = "apps"
    /** From 0.61.0: one switch for weather from any app, and the widget apps. */
    private const val OLD_WEATHER = "weather"
    private const val OLD_WIDGET_APPS = "widget_apps"
    private const val SETTLED = "settled"

    /** Apps known to send weather in the Gadgetbridge format; the system has no list of senders. */
    val WEATHER_APPS = setOf("org.breezyweather", "com.ominous.quickweather")

    private val state = MutableStateFlow(ConnectionState())
    @Volatile private var loaded = false

    fun state(context: Context): StateFlow<ConnectionState> {
        if (!loaded) synchronized(this) {
            if (!loaded) {
                val p = prefs(context)
                val apps = p.getStringSet(APPS, null)?.toSet()
                    ?: (p.getStringSet(OLD_WIDGET_APPS, emptySet()).orEmpty() + if (p.getBoolean(OLD_WEATHER, false)) weatherApps(context) else emptyList())
                // A weather app that is gone has no switch any more, so it must not keep the receiver open.
                state.value = ConnectionState(p.getBoolean(ON, false), apps.filterTo(mutableSetOf()) { it !in WEATHER_APPS || installed(context, it) })
                loaded = true
            }
        }
        return state.asStateFlow()
    }

    fun current(context: Context): ConnectionState = state(context).value

    fun setOn(context: Context, on: Boolean) = save(context, current(context).copy(on = on))
    fun setApp(context: Context, packageName: String, on: Boolean) =
        current(context).let { save(context, it.copy(apps = if (on) it.apps + packageName else it.apps - packageName)) }

    /** The installed apps that can connect, weather first. */
    fun connectableApps(context: Context): List<ConnectableApp> {
        val weather = weatherApps(context)
        val widgets = widgetApps(context)
        return (weather + widgets).distinct().map { ConnectableApp(it, it in weather, it in widgets) }
    }

    private fun weatherApps(context: Context): List<String> = WEATHER_APPS.filter { installed(context, it) }

    private fun installed(context: Context, packageName: String): Boolean =
        runCatching { context.packageManager.getApplicationInfo(packageName, 0) }.isSuccess

    /** The apps that say they offer widgets, from the system's list alone: none of them is asked anything. */
    private fun widgetApps(context: Context): List<String> =
        runCatching { context.packageManager.queryIntentContentProviders(Intent(SourceWidgets.ACTION_SOURCE), 0) }.getOrDefault(emptyList())
            .mapNotNull { it.providerInfo?.packageName }.distinct()

    /**
     * Once, on the first start with this setting: what is already in use stays on, so an update
     * takes nothing away. A new install starts with everything off. Later starts only bring the
     * weather receiver in line with what is allowed.
     */
    fun settle(context: Context, weatherInUse: Boolean, placedWidgetPayloads: List<String>) {
        val p = prefs(context)
        if (p.getBoolean(SETTLED, false)) {
            save(context, current(context))
            return
        }
        val apps = placedWidgetPayloads.mapNotNull { SourceWidgets.parsePayload(it)?.authority }
            .mapNotNull { SourceWidgets.packageOf(context, it) }.toSet()
        val allowed = if (weatherInUse) apps + weatherApps(context) else apps
        val now = ConnectionState(on = allowed.isNotEmpty(), apps = allowed)
        p.edit().putBoolean(SETTLED, true).apply()
        save(context, now)
    }

    private fun save(context: Context, now: ConnectionState) {
        state(context)
        prefs(context).edit().putBoolean(ON, now.on).putStringSet(APPS, now.apps).remove(OLD_WEATHER).remove(OLD_WIDGET_APPS).apply()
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
