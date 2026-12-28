package com.bisc.freiraum.ui.home.search

import com.bisc.freiraum.ui.home.dock.elementFill
import com.bisc.freiraum.ui.stackElement
import com.bisc.freiraum.ui.theme.designGlow
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.bisc.freiraum.R
import com.bisc.freiraum.data.model.ElementAppearance
import com.bisc.freiraum.data.settings.Handedness
import com.bisc.freiraum.ui.home.dock.resolveElementColors

/** The floating search button of the App list and the App grid: opens the search function.
 *  Fixed size and inset (see [AppOverviewDimens]), at the bottom on the side of [handedness]. */
@Composable
fun SearchButton(
    onClick: () -> Unit,
    handedness: Handedness,
    cornerRadiusPercent: Int,
    appearance: ElementAppearance,
    modifier: Modifier = Modifier,
    /** The part a tap in a settings replica picks. */
    element: String = "search_button",
    /** The surface under it, for an automatic text color; null = the look's own. */
    surfaceDark: Boolean? = null
) {
    val colors = if (surfaceDark != null) resolveElementColors(appearance, surfaceDark) else resolveElementColors(appearance)
    val shape = com.bisc.freiraum.ui.theme.buttonCornerShape(cornerRadiusPercent)
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(
                start = if (handedness == Handedness.LEFT) AppOverviewDimens.horizontalMargin else 0.dp,
                end = if (handedness == Handedness.LEFT) 0.dp else AppOverviewDimens.horizontalMargin,
                bottom = AppOverviewDimens.bottomMargin + AppOverviewDimens.innerVerticalPadding
            ),
        contentAlignment = if (handedness == Handedness.LEFT) Alignment.BottomStart else Alignment.BottomEnd
    ) {
        Box(
            modifier = Modifier
                .stackElement(element)
                .size(AppOverviewDimens.buttonSize)
                .then(Modifier.designGlow(shape, "buttons", colors))
                .clip(shape)
                .elementFill(colors)
                .then(if (colors.showBorder) Modifier.border(colors.borderWidth, colors.borderColor, shape) else Modifier)
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            SearchSymbolIcon(colors.contentColor, contentDescription = stringResource(R.string.dock_search_hint))
        }
    }
}
