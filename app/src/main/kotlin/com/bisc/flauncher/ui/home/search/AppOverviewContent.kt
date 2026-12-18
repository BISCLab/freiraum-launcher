package com.bisc.flauncher.ui.home.search

import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.asPaddingValues
import android.content.ComponentName
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import com.bisc.flauncher.data.model.AppInfo
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.material3.LocalContentColor
import com.bisc.flauncher.data.model.BackgroundConfig
import com.bisc.flauncher.data.model.ElementAppearance
import com.bisc.flauncher.data.model.ElementFillMode
import com.bisc.flauncher.data.settings.Handedness

/** App overview content: app list with A-Z rail, as a fullscreen fill over the page's own
 *  background (drawn separately by the caller - see [pageBackground], used only to pick a
 *  readable text color against it). */
@Composable
fun AppOverviewContent(
    allApps: List<AppInfo>,
    showAzIndex: Boolean,
    headerLetterAppearance: ElementAppearance,
    /** The scroll bubble's own look; null = the accent. */
    bubbleAppearance: ElementAppearance? = null,
    pageBackground: BackgroundConfig,
    railAppearance: ElementAppearance?,
    accentColor: Int,
    handedness: Handedness,
    cornerRadiusPercent: Int,
    loadIcon: (ComponentName) -> ImageBitmap?,
    onAppClick: (AppInfo) -> Unit,
    modifier: Modifier = Modifier,
    showSearchButton: Boolean = false,
    /** Work profile and private space, listed after the own apps. */
    profiles: ProfileListHost? = null,
    /** While searching: only the profiles' apps that match. */
    profileQuery: String = "",
) {
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    val surfaceIsDark = rememberSurfaceIsDark(ElementAppearance(fillMode = ElementFillMode.NONE), pageBackground)
    // Without the search button the A-Z rail keeps the same distance from the bottom edge as from
    // the top one: the status bar (or camera) and the list's top gap.
    val topGap = maxOf(
        androidx.compose.foundation.layout.WindowInsets.statusBars.asPaddingValues().calculateTopPadding(),
        androidx.compose.foundation.layout.WindowInsets.displayCutout.asPaddingValues().calculateTopPadding()
    ) + AppOverviewDimens.listTopGap
    val bottomInset = if (showSearchButton) {
        AppOverviewDimens.barHeight + AppOverviewDimens.bottomMargin + AppOverviewDimens.contentGap
    } else topGap
    val surfaceTextColor = com.bisc.flauncher.ui.home.dock.resolveElementColors(
        ElementAppearance(fillMode = ElementFillMode.NONE), surfaceIsDark
    ).contentColor

    CompositionLocalProvider(LocalRailAppearance provides railAppearance, LocalContentColor provides surfaceTextColor) {
        androidx.compose.foundation.layout.BoxWithConstraints(modifier = modifier.fillMaxSize()) {
            val columns = browseColumns(maxWidth, showAzIndex)
            val grouping = remember(allApps, columns) { BrowseGrouping.from(allApps, columns) }
            BrowseAppList(
                columns = columns,
                allApps = allApps,
                grouping = grouping,
                showAzIndex = showAzIndex,
                headerLetterAppearance = headerLetterAppearance,
                listState = listState,
                loadIcon = loadIcon,
                onAppClick = onAppClick,
                coroutineScope = coroutineScope,
                reservedZoneHeight = bottomInset,
                handedness = handedness,
                accentColor = accentColor,
                bubbleAppearance = bubbleAppearance,
                edgeInset = AppOverviewDimens.horizontalMargin,
                cornerRadiusPercent = cornerRadiusPercent,
                profiles = profiles,
                profileQuery = profileQuery
            )
        }
    }
}
