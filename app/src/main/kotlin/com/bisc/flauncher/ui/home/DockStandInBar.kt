package com.bisc.flauncher.ui.home

import androidx.compose.material3.LocalContentColor
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.bisc.flauncher.R
import com.bisc.flauncher.data.model.DockStandIn
import com.bisc.flauncher.data.model.PageRow
import com.bisc.flauncher.ui.home.dock.DockDimens
import com.bisc.flauncher.ui.home.dock.resolveElementColors
import com.bisc.flauncher.ui.home.search.automaticRailAppearance
import com.bisc.flauncher.ui.stackElement
import com.bisc.flauncher.ui.theme.designGlow

/** How tall a stand-in for the Dock is: as tall as the search function's field. */
val DockStandInHeight = 52.dp

/** How far above the bottom edge a stand-in ends, so that it starts one row gap below the rows,
 *  right where the Dock would start. [navigationBar] is the navigation bar's height. */
fun dockStandInBottom(dock: PageRow, navigationBar: Dp): Dp =
    navigationBar + (DockDimens.height(dock) - DockStandInHeight).coerceAtLeast(0.dp)

/**
 * What a page shows in place of the Dock: a search field that opens the search function, or an empty
 * row that only keeps the room. Put by the caller at the bottom of the screen; [bottomSpace] is the
 * room below it, where the Dock's bottom edge would be. The search field's bar reaches down to the
 * screen edge like the Dock.
 */
@Composable
fun DockStandInBar(
    standIn: DockStandIn,
    viewModel: HomeViewModel,
    onSearch: () -> Unit,
    bottomSpace: Dp,
    modifier: Modifier = Modifier,
    /** An empty row outlined faintly, so it can be found in a settings replica. */
    markBlank: Boolean = false
) {
    when (standIn) {
        DockStandIn.NONE -> {}
        DockStandIn.BLANK -> Box(
            modifier
                .padding(bottom = bottomSpace)
                .widthIn(max = com.bisc.flauncher.ui.MaxContentWidth)
                .padding(horizontal = DockDimens.horizontalMargin)
                .fillMaxWidth()
                .height(DockStandInHeight)
                .stackElement("dock")
                .then(if (markBlank) Modifier.border(1.5.dp, LocalContentColor.current.copy(alpha = 0.35f), RoundedCornerShape(16.dp)) else Modifier)
        )
        DockStandIn.SEARCH -> {
            val look by viewModel.searchBarLook(com.bisc.flauncher.data.model.SearchBars.DOCK).collectAsState()
            com.bisc.flauncher.ui.home.search.SearchBar(
                look = look,
                atBottom = true,
                edgeSpace = bottomSpace,
                modifier = modifier,
                onClick = onSearch,
                fieldElement = "dock",
                panelElement = null
            ) { ink -> com.bisc.flauncher.ui.home.search.SearchFieldHint(stringResource(R.string.search_field_hint), ink) }
        }
    }
}
