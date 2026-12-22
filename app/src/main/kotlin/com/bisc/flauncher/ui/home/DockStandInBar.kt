package com.bisc.flauncher.ui.home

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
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
import com.bisc.flauncher.R
import com.bisc.flauncher.data.model.DockStandIn
import com.bisc.flauncher.data.model.GestureAction
import com.bisc.flauncher.data.model.GestureActionType
import com.bisc.flauncher.data.model.GridItemType
import com.bisc.flauncher.data.model.PageRow
import com.bisc.flauncher.data.model.appearance
import com.bisc.flauncher.data.model.blankAction
import com.bisc.flauncher.ui.home.dock.DockDimens
import com.bisc.flauncher.ui.home.dock.DockPanelSurface
import com.bisc.flauncher.ui.home.dock.FreeEdge
import com.bisc.flauncher.ui.home.dock.elementFill
import com.bisc.flauncher.ui.home.dock.followBase
import com.bisc.flauncher.ui.home.dock.freeEdgeBorder
import com.bisc.flauncher.ui.home.dock.freeEdgeShape
import com.bisc.flauncher.ui.home.dock.readsDark
import com.bisc.flauncher.ui.home.dock.resolveElementColors
import com.bisc.flauncher.ui.home.search.SearchBarDimens
import com.bisc.flauncher.ui.home.search.SearchFieldHint
import com.bisc.flauncher.ui.home.search.automaticFieldInBar
import com.bisc.flauncher.ui.stackElement
import com.bisc.flauncher.ui.theme.PartCornerShape
import com.bisc.flauncher.ui.theme.designGlow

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
    fieldLook: com.bisc.flauncher.data.model.SearchBarLook? = null
) {
    Box(
        modifier
            .widthIn(max = com.bisc.flauncher.ui.MaxContentWidth)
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
private fun DockSearchSurface(dock: PageRow, viewModel: HomeViewModel, navigationBar: Dp, onSearch: () -> Unit, fieldLook: com.bisc.flauncher.data.model.SearchBarLook?) {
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
                if (appearance.borderEnabled || com.bisc.flauncher.ui.AccessibilityMode.on) Modifier.freeEdgeBorder(colors.borderWidth, colors.borderColor, radius, FreeEdge.TOP)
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
            viewModel.searchScopeOf(com.bisc.flauncher.data.model.SearchScopes.dockOf(dock.pageId)).collectAsState()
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
                Icon(Icons.Filled.Search, contentDescription = null, tint = fieldColors.contentColor)
                SearchFieldHint(stringResource(R.string.search_field_hint), fieldColors.contentColor)
            }
        }
    }
}
