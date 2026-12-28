package com.bisc.freiraum.ui.home.search

import com.bisc.freiraum.ui.home.iconEffect
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.asPaddingValues
import com.bisc.freiraum.ui.forAppName
import com.bisc.freiraum.ui.stackElement
import com.bisc.freiraum.ui.home.notificationDot
import androidx.compose.foundation.layout.widthIn
import android.content.ComponentName
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.graphics.luminance
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.unit.dp
import com.bisc.freiraum.data.model.AppGridBarPosition
import com.bisc.freiraum.data.model.AppInfo
import com.bisc.freiraum.data.model.ElementAppearance
import com.bisc.freiraum.data.model.Folder
import com.bisc.freiraum.data.model.FolderItem
import com.bisc.freiraum.ui.home.LocalIconSizeResolver
import com.bisc.freiraum.ui.home.rememberAppIcon
import com.bisc.freiraum.ui.theme.noRippleClickable
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import com.bisc.freiraum.ui.home.FolderCell

private sealed interface GridEntry {
    val key: String
    val label: String
    data class App(val app: AppInfo) : GridEntry {
        override val key get() = "app:" + app.componentName.flattenToString()
        override val label get() = app.label
    }
    data class FolderEntry(val folder: Folder) : GridEntry {
        override val key get() = "folder:" + folder.id
        override val label get() = folder.name
    }
}

/** The App grid page: all apps (and the chosen folders) in a fixed-column grid, scrolled up and down
 *  or as pages swiped sideways, with an optional search field above or below that opens search function. */
@Composable
fun AppGridContent(
    apps: List<AppInfo>,
    folders: List<Folder>,
    foldersAlphabetical: Boolean,
    folderItemsByFolder: Map<Long, List<FolderItem>>,
    columns: Int,
    /** Pages to swipe sideways instead of one list scrolled up and down. */
    horizontal: Boolean = false,
    /** Rows on each page when [horizontal]; 0 = as many as fit. */
    rowsPerPage: Int = 0,
    pageDots: Boolean = true,
    /** The global icon size; apps with their own size use theirs instead. */
    globalIconScale: Float,
    /** The grid's own size on top. */
    gridIconScale: Float,
    showLabels: Boolean,
    labelColor: Color,
    barPosition: AppGridBarPosition,
    /** The search field and its bar. */
    barLook: com.bisc.freiraum.data.model.SearchBarLook,
    /** The status bar or camera above the page; a bar on top reaches up behind it. */
    topInset: androidx.compose.ui.unit.Dp,
    loadIcon: (ComponentName) -> ImageBitmap?,
    loadPackIcon: (String, String) -> ImageBitmap?,
    onAppClick: (AppInfo) -> Unit,
    onFolderClick: (Long) -> Unit,
    onOpenTextSearch: () -> Unit,
    modifier: Modifier = Modifier,
    /** The side of the floating search button. */
    handedness: com.bisc.freiraum.data.settings.Handedness = com.bisc.freiraum.data.settings.Handedness.RIGHT
) {
    val iconSizeResolver = LocalIconSizeResolver.current
    val entries = remember(apps, folders, foldersAlphabetical) {
        val folderEntries = folders.map { GridEntry.FolderEntry(it) }
        val appEntries = apps.map { GridEntry.App(it) }
        if (foldersAlphabetical) (folderEntries + appEntries).sortedBy { it.label.lowercase() }
        else folderEntries + appEntries
    }

    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val hint = androidx.compose.ui.res.stringResource(com.bisc.freiraum.R.string.app_search_hint)

    androidx.compose.foundation.layout.Box(modifier.fillMaxSize()) {
    Column(modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Horizontal))) {
        if (barPosition == AppGridBarPosition.TOP) {
            SearchBar(barLook, atBottom = false, edgeSpace = topInset + SearchBarDimens.TopGap, onClick = onOpenTextSearch) { ink -> SearchFieldHint(hint, ink) }
            Spacer(Modifier.height(GRID_BAR_GAP))
        } else Spacer(Modifier.height(topInset + 16.dp))
        @Composable
        fun Cell(entry: GridEntry) {
            when (entry) {
                is GridEntry.App -> AppGridCell(
                    app = entry.app,
                    loadIcon = loadIcon,
                    iconSize = APP_ICON_SIZE * ((iconSizeResolver?.invoke(entry.key.removePrefix("app:")) ?: globalIconScale) * gridIconScale),
                    showLabel = showLabels,
                    labelColor = labelColor,
                    onClick = { onAppClick(entry.app) }
                )
                is GridEntry.FolderEntry -> Box(Modifier.stackElement("folders", rank = folders.indexOf(entry.folder))) {
                    FolderCell(
                        folder = entry.folder,
                        previewItems = folderItemsByFolder[entry.folder.id].orEmpty(),
                        loadIcon = loadIcon,
                        loadPackIcon = loadPackIcon,
                        onClick = { onFolderClick(entry.folder.id) },
                        showLabel = showLabels,
                        labelColor = labelColor,
                        iconSizeScale = globalIconScale * gridIconScale
                    )
                }
            }
        }
        BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth().stackElement("grid")) {
            // The column setting is meant for a phone; a wider screen gets proportionally more.
            val effectiveColumns = maxOf(columns, (columns * (maxWidth / com.bisc.freiraum.ui.PhoneReferenceWidth)).toInt())
            if (horizontal) {
                // As many rows as fit, unless a number is set; each page is full before the next starts.
                val dotsSpace = if (pageDots) PAGE_DOTS_SPACE else 0.dp
                val cellHeight = APP_ICON_SIZE * globalIconScale * gridIconScale + 8.dp + (if (showLabels) 24.dp else 0.dp) + ROW_GAP
                val fitting = ((maxHeight - dotsSpace - 16.dp + ROW_GAP) / cellHeight).toInt().coerceAtLeast(1)
                val rows = if (rowsPerPage > 0) minOf(rowsPerPage, fitting) else fitting
                val pages = entries.chunked(effectiveColumns * rows).ifEmpty { listOf(emptyList()) }
                val pagerState = androidx.compose.foundation.pager.rememberPagerState { pages.size }
                Column(modifier = Modifier.fillMaxSize()) {
                    androidx.compose.foundation.pager.HorizontalPager(
                        state = pagerState,
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        verticalAlignment = Alignment.Top
                    ) { page ->
                        Column(
                            modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(ROW_GAP)
                        ) {
                            pages[page].chunked(effectiveColumns).forEach { row ->
                                androidx.compose.foundation.layout.Row(modifier = Modifier.fillMaxWidth()) {
                                    row.forEach { entry -> Box(modifier = Modifier.weight(1f)) { Cell(entry) } }
                                    repeat(effectiveColumns - row.size) { Spacer(Modifier.weight(1f)) }
                                }
                            }
                        }
                    }
                    if (pageDots && pages.size > 1) {
                        androidx.compose.foundation.layout.Row(
                            modifier = Modifier.fillMaxWidth().height(PAGE_DOTS_SPACE),
                            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            repeat(pages.size) { i ->
                                val active = i == pagerState.currentPage
                                Box(
                                    modifier = Modifier
                                        .size(width = if (active) 18.dp else 7.dp, height = 7.dp)
                                        .clip(androidx.compose.foundation.shape.CircleShape)
                                        .background(labelColor.copy(alpha = if (active) 0.9f else 0.35f))
                                )
                            }
                        }
                    }
                }
            } else {
            val gridState = rememberLazyGridState()
            val fadeStart = (1f - FADE_TRANSITION_DISTANCE / maxHeight).coerceIn(0f, 1f)
            val canScrollFurther by remember { derivedStateOf { gridState.canScrollForward } }
            val topFadePx = with(LocalDensity.current) { TOP_FADE_HEIGHT.toPx() }
            LazyVerticalGrid(
                columns = GridCells.Fixed(effectiveColumns),
                state = gridState,
                // Same edge fades as search function: toward the bottom while there's more to scroll, toward
                // the top once scrolled away from it - so the side with the search field always fades.
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (canScrollFurther) Modifier.fadeBackgroundToBottom(fadeStart, 1f) else Modifier)
                    .fadeListTop(TOP_FADE_HEIGHT) {
                        if (gridState.firstVisibleItemIndex > 0) 1f else (gridState.firstVisibleItemScrollOffset / topFadePx).coerceIn(0f, 1f)
                    },
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(ROW_GAP)
            ) {
                items(entries, key = { it.key }, contentType = { it::class }) { entry -> Cell(entry) }
            }
            }
        }
        if (barPosition == AppGridBarPosition.BOTTOM) {
            Spacer(Modifier.height(GRID_BAR_GAP))
            SearchBar(barLook, atBottom = true, edgeSpace = navBottom + SearchBarDimens.BottomGap, onClick = onOpenTextSearch) { ink -> SearchFieldHint(hint, ink) }
        } else Spacer(Modifier.height(navBottom))
    }
    if (barPosition == AppGridBarPosition.BUTTON) {
        // The grid's search field as a button: its look without the bar.
        val pageDark = com.bisc.freiraum.ui.home.LocalSurfaceIsDark.current ?: (androidx.compose.material3.MaterialTheme.colorScheme.background.luminance() < 0.5f)
        val shown = shownSearchBar(barLook.copy(panelShown = false), pageDark, androidx.compose.material3.MaterialTheme.colorScheme.background.luminance() < 0.5f)
        SearchButton(
            onClick = onOpenTextSearch,
            handedness = handedness,
            cornerRadiusPercent = barLook.fieldCorner ?: 100,
            appearance = shown.field,
            element = "search_field",
            surfaceDark = shown.fieldSurfaceDark
        )
    }
    }
}

private val APP_ICON_SIZE = 56.dp
/** Between the search bar and the grid. */
private val GRID_BAR_GAP = 8.dp
private val ROW_GAP = 12.dp
private val PAGE_DOTS_SPACE = 24.dp

/** Lightweight cell, like the app list's rows: no ripple, no per-cell lookups, plain text. */
@Composable
private fun AppGridCell(
    app: AppInfo,
    loadIcon: (ComponentName) -> ImageBitmap?,
    iconSize: Dp,
    showLabel: Boolean,
    labelColor: Color,
    onClick: () -> Unit
) {
    val bitmap = rememberAppIcon(app.componentName, loadIcon)
    val menu = com.bisc.freiraum.ui.home.rememberAppMenu(app.componentName, app.label)
    Column(
        modifier = Modifier.fillMaxWidth().appClickable(onClick = onClick, onLongClick = menu?.open).padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(modifier = Modifier.size(iconSize).notificationDot(app.componentName.packageName)) {
            if (bitmap != null) Image(bitmap = bitmap, contentDescription = null, modifier = Modifier.fillMaxSize().iconEffect(bitmap))
            menu?.Menu?.invoke()
        }
        if (showLabel) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = app.label,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                color = labelColor,
                style = MaterialTheme.typography.labelSmall.forAppName(),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)
            )
        }
    }
}
