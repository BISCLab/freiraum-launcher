package com.bisc.flauncher.ui.settings

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Public
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import androidx.core.net.toUri
import com.bisc.flauncher.R

/** What a choice of app is about: web pages (a browser) or places (a maps app). */
internal class OpenWithSort(
    val uri: String,
    val browsable: Boolean,
    val pickTitle: String,
    /** The one that holds for everything without its own: "Default browser". */
    val defaultName: String,
    val icon: ImageVector
)

@Composable
internal fun browserSort() = OpenWithSort("https://example.com", true, stringResource(R.string.settings_search_browser_pick), stringResource(R.string.browser_default_title), Icons.Filled.Public)

@Composable
internal fun mapsSort() = OpenWithSort("geo:0,0?q=test", false, stringResource(R.string.settings_search_maps_pick), stringResource(R.string.maps_default_title), Icons.Filled.Map)

/** The app Android opens [uri] with by itself; null when it asks each time. */
internal fun androidAppFor(context: Context, uri: String, browsable: Boolean): String? {
    val intent = Intent(Intent.ACTION_VIEW, uri.toUri())
    if (browsable) intent.addCategory(Intent.CATEGORY_BROWSABLE)
    val pkg = context.packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo?.packageName
    // The "which app?" sheet is no app of its own.
    return pkg?.takeIf { it != "android" && !it.contains("intentresolver") }
}

/**
 * The options of one choice, the same everywhere: first following ([isDefault]: Android's own
 * default; else the default app, [defaultApp]), then every app that can open it, Android's default
 * marked as such.
 */
@Composable
internal fun openWithOptions(sort: OpenWithSort, own: String?, isDefault: Boolean, defaultApp: String?, onChange: (String?) -> Unit): List<ChoiceOption> {
    val context = LocalContext.current
    val android = remember(sort.uri) { androidAppFor(context, sort.uri, sort.browsable) }
    val apps = remember(sort.uri) { appsHandling(context, sort.uri, sort.browsable) }
    val androidMark = stringResource(R.string.open_with_android_default)
    val follow = followWords(sort, isDefault, defaultApp)
    return listOf(
        ChoiceOption(follow.first, own == null, { onChange(null) }, summary = follow.second, leading = {
            Icon(if (isDefault) Icons.Filled.Android else sort.icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        })
    ) + apps.map { app ->
        ChoiceOption(app.label, own == app.packageName, { onChange(app.packageName) }, summary = androidMark.takeIf { app.packageName == android }, leading = { AppIcon(app.packageName, 32.dp) })
    }
}

/** What following means here, name and line under it: "System default / Android opens X right now"
 *  or "Default browser / X". */
@Composable
private fun followWords(sort: OpenWithSort, isDefault: Boolean, defaultApp: String?): Pair<String, String> {
    val context = LocalContext.current
    val system = stringResource(R.string.settings_elements_app_default)
    return if (isDefault) {
        val android = remember(sort.uri) { androidAppFor(context, sort.uri, sort.browsable) }
        system to (installedAppLabel(android)?.let { stringResource(R.string.open_with_android_now, it) } ?: stringResource(R.string.open_with_android_asks))
    } else sort.defaultName to (installedAppLabel(defaultApp) ?: system)
}

/**
 * One choice of browser or maps app as a row: the app in use, a tap opens the list. With [title]
 * the row is named after what it is for (the web search) and says the app under it.
 */
@Composable
internal fun OpenWithRow(sort: OpenWithSort, own: String?, isDefault: Boolean, defaultApp: String?, onChange: (String?) -> Unit, title: String? = null) {
    var picking by remember { mutableStateOf(false) }
    val follow = followWords(sort, isDefault, defaultApp)
    val current = installedAppLabel(own) ?: follow.first
    SettingsPreference(
        icon = null,
        leading = {
            if (own != null) AppIcon(own, 28.dp)
            else Icon(if (isDefault) Icons.Filled.Android else sort.icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp))
        },
        title = title ?: current,
        summary = when {
            title != null -> if (own == null) "${follow.first} · ${follow.second}" else current
            own == null -> follow.second
            else -> null
        },
        onClick = { picking = true },
        trailing = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null) }
    )
    if (picking) {
        ChoicePanel(
            title = sort.pickTitle,
            options = openWithOptions(sort, own, isDefault, defaultApp) { onChange(it); picking = false },
            onDismiss = { picking = false }
        )
    }
}

@Composable
internal fun AppIcon(pkg: String, size: Dp) {
    val context = LocalContext.current
    val icon = remember(pkg) { runCatching { context.packageManager.getApplicationIcon(pkg).toBitmap(96, 96).asImageBitmap() }.getOrNull() }
    if (icon != null) Image(icon, contentDescription = null, modifier = Modifier.size(size))
}

/** In a kind's basic settings: the default app it follows, set on its own page under System. */
@Composable
internal fun DefaultAppGroup(sort: OpenWithSort, defaultApp: String?, hint: String, route: String, navController: androidx.navigation.NavController) {
    val name = installedAppLabel(defaultApp) ?: stringResource(R.string.settings_elements_app_default)
    SettingsPreferenceGroup(title = sort.defaultName, icon = sort.icon) {
        SettingsPreference(
            icon = null,
            leading = {
                if (defaultApp != null) AppIcon(defaultApp, 28.dp)
                else Icon(Icons.Filled.Android, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp))
            },
            title = name,
            summary = hint,
            onClick = { navController.navigate(route) },
            trailing = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null) }
        )
    }
}

/** On top of a kind's basic settings: they hold for all, a single one can still differ. */
@Composable
internal fun BasicsNote() = PartIntro(stringResource(R.string.stack_basics_hint))
