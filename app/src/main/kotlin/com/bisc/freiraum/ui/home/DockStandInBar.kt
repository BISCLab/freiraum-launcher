package com.bisc.freiraum.ui.home

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.bisc.freiraum.R
import com.bisc.freiraum.data.model.DockStandIn
import com.bisc.freiraum.data.model.GestureAction
import com.bisc.freiraum.data.model.GestureActionType
import com.bisc.freiraum.data.model.GridItemType
import com.bisc.freiraum.data.model.PageRow
import com.bisc.freiraum.data.model.appearance
import com.bisc.freiraum.data.model.extras
import com.bisc.freiraum.data.model.blankAction
import com.bisc.freiraum.ui.home.dock.DockDimens
import com.bisc.freiraum.ui.home.dock.DockPanelSurface
import com.bisc.freiraum.ui.home.dock.FreeEdge
import com.bisc.freiraum.ui.home.dock.elementFill
import com.bisc.freiraum.ui.home.dock.followBase
import com.bisc.freiraum.ui.home.dock.freeEdgeBorder
import com.bisc.freiraum.ui.home.dock.freeEdgeShape
import com.bisc.freiraum.ui.home.dock.readsDark
import com.bisc.freiraum.ui.home.dock.resolveElementColors
import com.bisc.freiraum.ui.home.dock.shownContentColor
import com.bisc.freiraum.ui.home.search.SearchBarDimens
import com.bisc.freiraum.ui.home.search.SearchFieldHint
import com.bisc.freiraum.ui.home.search.automaticFieldInBar
import com.bisc.freiraum.ui.home.search.SearchSymbolIcon
import com.bisc.freiraum.ui.stackElement
import com.bisc.freiraum.ui.theme.PartCornerShape
import com.bisc.freiraum.ui.theme.designGlow

/** How tall a page's Dock room is above the navigation bar, for its Dockart [kind]. */
fun dockRoomHeight(dock: PageRow, kind: DockStandIn): Dp = DockDimens.height(dockForRoom(dock, kind) ?: dock)

/**
 * A page's Dock shown as something other than its elements (Dockart): a search field on the Dock's
 * surface, one widget, or empty room that can carry a tap action. Fills the Dock's room flush with
 * the screen's bottom edge, [navigationBar] included; the caller puts it at the bottom.
 */
@Composable
fun DockKindBar(
    kind: DockStandIn,
    dock: PageRow,
    viewModel: HomeViewModel,
    navigationBar: Dp,
    onSearch: () -> Unit,
    onAction: (GestureAction) -> Unit,
    modifier: Modifier = Modifier,
    /** Empty room and a missing widget outlined faintly, so they can be found in a settings replica. */
    markEmpty: Boolean = false,
    /** The search field's look while it is being edited; null = as stored for the page. */
    fieldLook: com.bisc.freiraum.data.model.SearchBarLook? = null
) {
    Box(
        modifier
            .widthIn(max = com.bisc.freiraum.ui.MaxContentWidth)
            .fillMaxWidth()
            .height(dockRoomHeight(dock, kind) + navigationBar)
    ) {
        when (kind) {
            DockStandIn.DOCK -> Unit
            DockStandIn.SEARCH -> DockSearchSurface(dock, viewModel, navigationBar, onSearch, fieldLook)
            DockStandIn.WIDGET -> {
                val widgets by viewModel.rowWidgets.collectAsState()
                // The newest one counts (an app widget arrives after its own setup).
                val item = widgets[dock.id]?.lastOrNull { it.type != GridItemType.ELEMENT_BOX }
                Box(
                    Modifier
                        .fillMaxSize()
                        .padding(horizontal = DockDimens.horizontalMargin)
                        .padding(bottom = navigationBar + DockDimens.innerVerticalPadding)
                        .stackElement("dock")
                ) {
                    if (item != null) {
                        FolderWidgetRow(item = item, onExecuteAction = onAction, menuExpanded = false, onLongPress = {}, onDismissMenu = {}, onEdit = {}, onRemove = {}, fill = true)
                    } else if (markEmpty) {
                        EmptyOutline()
                    }
                }
            }
            DockStandIn.BLANK -> {
                val action = dock.blankAction()
                Box(
                    Modifier
                        .fillMaxSize()
                        .padding(horizontal = DockDimens.horizontalMargin)
                        .padding(bottom = navigationBar + DockDimens.innerVerticalPadding)
                        .stackElement("dock")
                        .then(
                            if (action.type == GestureActionType.NONE) Modifier
                            else Modifier.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onAction(action) }
                        )
                ) { if (markEmpty) EmptyOutline() }
            }
        }
    }
}

@Composable
private fun EmptyOutline() {
    Box(Modifier.fillMaxSize().border(1.5.dp, LocalContentColor.current.copy(alpha = 0.35f), RoundedCornerShape(16.dp)))
}

/** The Dock's surface, with its look and corners, holding a search field where its icons would sit. */
@Composable
private fun DockSearchSurface(dock: PageRow, viewModel: HomeViewModel, navigationBar: Dp, onSearch: () -> Unit, fieldLook: com.bisc.freiraum.data.model.SearchBarLook?) {
    val appearance = dock.appearance()
    val colors = resolveElementColors(appearance)
    val radius = 28.dp * (dock.cornerRadiusPercent.coerceIn(0, 100) / 100f)
    val pageDark = LocalSurfaceIsDark.current ?: (MaterialTheme.colorScheme.background.luminance() < 0.5f)
    DockPanelSurface(
        appearance = appearance.copy(borderEnabled = false),
        shape = freeEdgeShape(radius, FreeEdge.TOP),
        effectTarget = "dock",
        modifier = Modifier
            .fillMaxSize()
            .stackElement("dock")
            .then(
                if (appearance.borderEnabled || com.bisc.freiraum.ui.AccessibilityMode.on) Modifier.freeEdgeBorder(colors.borderWidth, colors.borderColor, radius, FreeEdge.TOP)
                else Modifier
            )
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .padding(start = DockDimens.innerHorizontalPadding, end = DockDimens.innerHorizontalPadding, top = DockDimens.topPadding)
                .padding(bottom = DockDimens.innerVerticalPadding + navigationBar),
            contentAlignment = Alignment.Center
        ) {
            val stored by viewModel.dockFieldLook(dock.pageId).collectAsState()
            // Read while drawn, so a tap opens the search with the page's own scope at once.
            viewModel.searchScopeOf(com.bisc.freiraum.data.model.SearchScopes.dockOf(dock.pageId)).collectAsState()
            val look = fieldLook ?: stored
            val barDark = appearance.readsDark(pageDark)
            val fieldColors = resolveElementColors(followBase(look.field, automaticFieldInBar(barDark)), barDark)
            val shape = PartCornerShape(look.fieldCorner ?: 100)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(SearchBarDimens.FieldHeight)
                    .designGlow(shape, "search", fieldColors)
                    .clip(shape)
                    .elementFill(fieldColors)
                    .then(if (fieldColors.showBorder) Modifier.border(fieldColors.borderWidth, fieldColors.borderColor, shape) else Modifier)
                    .clickable(onClick = onSearch)
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SearchSymbolIcon(fieldColors.contentColor)
                SearchFieldHint(stringResource(R.string.search_field_hint), fieldColors.contentColor)
            }
        }
    }
}

/** How far the Dock's bar reaches out around the icons: into the room the Dock keeps anyway, so
 *  the icons stay where and as big as they are without it. */
private val DockBarInsetX = 6.dp
private val DockBarInsetY = 8.dp

/**
 * The Dock with its elements, as the home screen and its settings replica draw it: the background
 * flush with the screen's bottom edge (unless the page switched it off), and around the icons the
 * bar where the page has one, like a search field in the Dock. [content] draws the icons; they sit
 * in the same place with or without bar and background.
 */
@Composable
fun DockElementsFrame(
    dock: PageRow,
    navigationBar: Dp,
    modifier: Modifier = Modifier,
    /** While opening: how much of the background shows (0 to 1), see [DockPanelSurface]. */
    reveal: (() -> Float)? = null,
    content: @Composable (labels: androidx.compose.ui.graphics.Color) -> Unit
) {
    val extras = dock.extras
    val appearance = dock.appearance()
    val colors = resolveElementColors(appearance)
    val radius = 28.dp * (dock.cornerRadiusPercent.coerceIn(0, 100) / 100f)
    val pageDark = LocalSurfaceIsDark.current ?: (MaterialTheme.colorScheme.background.luminance() < 0.5f)
    val icons: @Composable () -> Unit = {
        Box(
            Modifier
                .fillMaxSize()
                .padding(
                    start = DockDimens.innerHorizontalPadding - if (extras.hasDockBar) DockBarInsetX else 0.dp,
                    end = DockDimens.innerHorizontalPadding - if (extras.hasDockBar) DockBarInsetX else 0.dp,
                    top = DockDimens.topPadding - if (extras.hasDockBar) DockBarInsetY else 0.dp,
                    bottom = DockDimens.innerVerticalPadding - (if (extras.hasDockBar) DockBarInsetY else 0.dp) + navigationBar
                )
        ) {
            if (extras.hasDockBar) {
                val under = if (extras.showsDockBack) appearance.readsDark(pageDark) else pageDark
                val barColors = resolveElementColors(followBase(extras.dockBarLook, automaticFieldInBar(under)), under)
                val shape = PartCornerShape(extras.dockBarCorner ?: 100)
                androidx.compose.runtime.CompositionLocalProvider(LocalContentColor provides barColors.contentColor) {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .stackElement("dock_bar")
                            .designGlow(shape, "dock", barColors)
                            .clip(shape)
                            .elementFill(barColors)
                            .then(if (barColors.showBorder) Modifier.border(barColors.borderWidth, barColors.borderColor, shape) else Modifier)
                            .padding(horizontal = DockBarInsetX, vertical = DockBarInsetY)
                    ) { content(barColors.contentColor) }
                }
            } else {
                val own = appearance.shownContentColor()?.let { androidx.compose.ui.graphics.Color(it) }
                content(
                    if (extras.showsDockBack) own ?: androidx.compose.ui.graphics.Color.White
                    else own ?: resolveElementColors(com.bisc.freiraum.data.model.ElementAppearance(fillMode = com.bisc.freiraum.data.model.ElementFillMode.NONE), pageDark).contentColor
                )
            }
        }
    }
    if (!extras.showsDockBack) {
        Box(modifier.stackElement("dock")) { icons() }
        return
    }
    DockPanelSurface(
        appearance = appearance.copy(borderEnabled = false),
        shape = androidx.compose.foundation.shape.RoundedCornerShape(topStart = radius, topEnd = radius),
        effectTarget = "dock",
        reveal = reveal,
        revealFromBottom = true,
        modifier = modifier
            .stackElement("dock")
            .then(
                if (appearance.borderEnabled || com.bisc.freiraum.ui.AccessibilityMode.on) Modifier.freeEdgeBorder(colors.borderWidth, colors.borderColor, radius, FreeEdge.TOP)
                else Modifier
            )
    ) { icons() }
}
