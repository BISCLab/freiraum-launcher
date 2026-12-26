package com.bisc.flauncher.ui.settings

import androidx.compose.material.icons.filled.SignalCellularAlt
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.bisc.flauncher.R
import com.bisc.flauncher.data.model.BackgroundConfig
import com.bisc.flauncher.data.model.LauncherPageKind
import com.bisc.flauncher.ui.home.HomeViewModel

/** What every page has as ⓪: its own background (or the shared one with its shade) and the status bar. */
class PageDraft(
    /** Where a picked picture is kept. */
    val imageKey: String,
    val background: DraftField<BackgroundConfig?>,
    val shade: DraftField<Float?>,
    val hideStatus: DraftField<Boolean>,
    val global: BackgroundConfig,
    /** The panorama over the start pages, shared by all of them. */
    val panorama: DraftField<BackgroundConfig>? = null,
    /** This page's place among the start pages; null = not one of them (app list, ...). */
    val slot: com.bisc.flauncher.data.model.PanoramaSlot? = null
) {
    /** Whether this page shows its part of the panorama instead of its own background. */
    val inPanorama: Boolean get() = slot != null && panorama?.value?.isPanorama == true

    /** The background as the page shows it, from the draft. */
    val shown: BackgroundConfig get() =
        if (inPanorama) panorama!!.value.copy(panoramaSlot = slot)
        else background.value ?: global.copy(shade = shade.value ?: global.shade)
    val keys = listOf("background", "shade", "status", "panorama")
}

@Composable
fun rememberPageDraft(draft: StackDraft, home: HomeViewModel, id: Long): PageDraft {
    val hideStatus = draft.field("status", remember(id) { home.pageHideStatusBar(id) }.collectAsState(initial = false).value) { home.setPageHideStatusBar(id, it) }
    val background = draft.field<BackgroundConfig?>("background", remember(id) { home.pageBackgroundOverride(id) }.collectAsState(initial = null).value) {
        if (it == null) home.clearPageBackgroundConfig(id) else home.setPageBackgroundConfig(id, it)
    }
    val shade = draft.field<Float?>("shade", remember(id) { home.pageGlobalShade(id) }.collectAsState(initial = null).value) { it?.let { s -> home.setPageGlobalShade(id, s) } }
    val global by home.globalBackground.collectAsState()
    val pageMap by home.pageMap.collectAsState()
    val panorama = draft.field("panorama", home.panoramaBackground.collectAsState().value) { home.setPanoramaBackground(it) }
    return PageDraft("page_$id", background, shade, hideStatus, global.copy(panorama = false), panorama, home.panoramaSlotOf(id, pageMap))
}

/**
 * The options of ⓪ on every page, in the same order: name and symbol, background ([afterBackground]
 * adds to it), display ([display] adds to it), gestures ([gestures] adds to it). [kind] names a
 * page of its own kind (App list, search, ...); otherwise [pageId] says which page it is.
 */
@Composable
internal fun ColumnScope.PageStackOptions(
    page: PageDraft,
    kind: LauncherPageKind?,
    navController: NavController,
    home: HomeViewModel,
    pageId: Long? = null,
    afterBackground: @Composable ColumnScope.() -> Unit = {},
    display: @Composable ColumnScope.() -> Unit = {},
    gestures: @Composable ColumnScope.() -> Unit = {}
) {
    val allPages by home.allPages.collectAsState()
    val thisPage = if (kind != null) allPages.find { it.kind == kind } else allPages.find { it.id == pageId }

    // ---- Name und Symbol ----
    if (thisPage != null) {
        SettingsGroupLabel(stringResource(R.string.stack_name_label))
        SettingsPreferenceGroup {
            PageIdentityRows(
                page = thisPage,
                pages = allPages,
                onOpenIcon = { navController.navigate("settings/pages/${thisPage.id}/icon") },
                onRename = { name -> home.renamePage(thisPage.id, name) }
            )
        }
    }

    // ---- Hintergrund ----
    val slot = page.slot
    val panoramaField = page.panorama
    // Start pages: one picture across all of them, or each its own.
    if (slot != null && panoramaField != null) {
        val panorama = panoramaField.value
        SettingsChoiceRow(
            title = stringResource(R.string.panorama_mode_title),
            options = listOf(false to stringResource(R.string.panorama_mode_single), true to stringResource(R.string.panorama_title)),
            selected = panorama.panorama,
            onSelect = { panoramaField.value = panorama.copy(panorama = it) }
        )
    }
    if (slot != null && panoramaField != null && panoramaField.value.panorama) {
        PanoramaSection(panoramaField.value, { panoramaField.value = it }, slot)
    } else BackgroundOverrideSection(
        override = page.background.value,
        global = page.global,
        onCustomColor = { page.background.value = it },
        imageKey = page.imageKey,
        globalShade = page.shade.value,
        onGlobalShadeChange = { page.shade.value = it },
        groupTitle = stringResource(R.string.settings_section_global_background),
        onReset = { page.background.value = null }
    )
    afterBackground()

    // ---- Anzeige ----
    SettingsPreferenceGroup(title = stringResource(R.string.page_display_group), icon = Icons.Filled.SignalCellularAlt) {
        DraftSwitchRow(stringResource(R.string.settings_statusbar_hide_page), page.hideStatus.value, { page.hideStatus.value = it }, info = stringResource(R.string.page_status_hide_info))
    }
    display()

    // ---- Gesten ----
    if (kind != null && thisPage != null) {
        SettingsPreferenceGroup(title = stringResource(R.string.page_gestures_group), icon = Icons.Filled.TouchApp) {
            OpenWithRow(thisPage, allPages, home, navController)
            // Pages that scroll in themselves: at the end, on at once or only with a fresh swipe.
            if (kind == LauncherPageKind.APP_LIST || kind == LauncherPageKind.APP_GRID || kind == LauncherPageKind.CATEGORIES) {
                DraftSwitchRow(
                    stringResource(R.string.page_edge_immediate), thisPage.edgeImmediate, { home.setPageEdgeImmediate(thisPage.id, it) },
                    summary = stringResource(if (thisPage.edgeImmediate) R.string.page_edge_immediate_on else R.string.page_edge_immediate_off)
                )
            }
        }
    }
    gestures()
}

/** A switch row bound to a draft value. */
@Composable
internal fun DraftSwitchRow(title: String, checked: Boolean, onChange: (Boolean) -> Unit, info: String? = null, enabled: Boolean = true, summary: String? = null, icon: androidx.compose.ui.graphics.vector.ImageVector? = null, leading: (@Composable () -> Unit)? = null) {
    SettingsPreference(
        icon = icon,
        leading = leading ?: icon?.let { { Icon(it, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(24.dp)) } },
        title = title,
        summary = summary,
        info = info,
        enabled = enabled,
        onClick = { onChange(!checked) },
        trailing = { Switch(checked = checked, enabled = enabled, onCheckedChange = onChange) },
        treeText = title.takeIf { checked }
    )
}

/** A number with minus and plus. */
@Composable
internal fun DraftStepperRow(title: String, value: String, onLess: () -> Unit, onMore: () -> Unit, lessEnabled: Boolean, moreEnabled: Boolean, summary: String? = null) {
    SettingsPreference(
        icon = null,
        title = title,
        summary = summary ?: value,
        onClick = null,
        treeText = "$title $value",
        trailing = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                IconButton(onClick = onLess, enabled = lessEnabled) { Icon(Icons.Filled.Remove, contentDescription = stringResource(R.string.a11y_less)) }
                IconButton(onClick = onMore, enabled = moreEnabled) { Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.a11y_more)) }
            }
        }
    )
}

/** The status bar's height on this device, at least a little. */
@Composable
internal fun replicaStatusHeight(): Dp = with(LocalDensity.current) { WindowInsets.statusBars.getTop(this).toDp() }.coerceAtLeast(24.dp)

/** What a page keeps free at the top, as on the home screen: the camera's cutout when the page hides
 *  the status bar, else the taller of the two. */
@Composable
internal fun replicaTopInset(hidesStatus: Boolean): Dp {
    val cutout = with(LocalDensity.current) { WindowInsets.displayCutout.getTop(this).toDp() }
    return if (hidesStatus) cutout else maxOf(replicaStatusHeight(), cutout)
}

/** The status bar in plain shapes: the time on the left, signal and battery on the right. */
@Composable
internal fun StatusBarSketch(height: Dp, ink: Color) {
    Row(
        modifier = Modifier.fillMaxWidth().height(height).padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("12:30", color = ink, style = MaterialTheme.typography.labelLarge)
        Spacer(Modifier.weight(1f))
        Box(Modifier.size(14.dp).clip(RoundedCornerShape(3.dp)).background(ink.copy(alpha = 0.8f)))
        Spacer(Modifier.width(6.dp))
        Box(Modifier.width(22.dp).height(11.dp).clip(RoundedCornerShape(3.dp)).background(ink.copy(alpha = 0.8f)))
    }
}

/** A keyboard in plain shapes, where the real one opens while searching. */
@Composable
internal fun KeyboardSketch(modifier: Modifier = Modifier) {
    val base = MaterialTheme.colorScheme.surfaceContainerHigh
    val key = MaterialTheme.colorScheme.surfaceContainerHighest
    Column(
        modifier = modifier.fillMaxWidth().background(base).padding(horizontal = 6.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        listOf(10, 9, 9, 5).forEach { count ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)) {
                repeat(count) { i ->
                    val wide = count == 5 && i == 2
                    Box(Modifier.width(if (wide) 150.dp else 30.dp).height(44.dp).clip(RoundedCornerShape(8.dp)).background(key))
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}
