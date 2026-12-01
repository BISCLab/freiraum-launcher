package com.bisc.flauncher.ui.home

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

/** How tall a stand-in for the Dock is: as tall as the Text search's field. */
val DockStandInHeight = 52.dp

/** How far above the bottom edge a stand-in ends, so that it starts one row gap below the rows,
 *  right where the Dock would start. [navigationBar] is the navigation bar's height. */
fun dockStandInBottom(dock: PageRow, navigationBar: Dp): Dp =
    navigationBar + (DockDimens.height(dock) - DockStandInHeight).coerceAtLeast(0.dp)

/**
 * What a page shows in place of the Dock: a search field that opens the Text search, or an empty
 * row that only keeps the room. Laid out by the caller one row gap below the rows, as wide as them.
 */
@Composable
fun DockStandInBar(standIn: DockStandIn, viewModel: HomeViewModel, onSearch: () -> Unit, modifier: Modifier = Modifier) {
    when (standIn) {
        DockStandIn.NONE -> {}
        DockStandIn.BLANK -> Box(modifier.fillMaxWidth().height(DockStandInHeight).stackElement("dock"))
        DockStandIn.SEARCH -> {
            val fieldAppearance by viewModel.searchFieldAppearance.collectAsState()
            val fieldCorner by viewModel.searchFieldCornerRadiusPercent.collectAsState()
            val barCorner by viewModel.searchBarCornerRadiusPercent.collectAsState()
            // The Text search's own field, only that a tap opens the search.
            val colors = resolveElementColors(com.bisc.flauncher.ui.home.dock.followBase(fieldAppearance, automaticRailAppearance(false)))
            val shape = com.bisc.flauncher.ui.theme.PartCornerShape(fieldCorner ?: barCorner ?: 100)
            Row(
                modifier = modifier
                    .stackElement("dock")
                    .fillMaxWidth()
                    .height(DockStandInHeight)
                    .designGlow(shape, "search", ownEdge = colors.showBorder)
                    .clip(shape)
                    .background(colors.background, alpha = colors.backgroundAlpha)
                    .then(if (colors.showBorder) Modifier.border(colors.borderWidth, colors.borderColor, shape) else Modifier)
                    .clickable(onClick = onSearch)
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(Icons.Filled.Search, contentDescription = null, tint = colors.contentColor)
                Text(stringResource(R.string.search_field_hint), style = MaterialTheme.typography.bodyLarge, color = colors.contentColor.copy(alpha = 0.6f), maxLines = 1)
            }
        }
    }
}
