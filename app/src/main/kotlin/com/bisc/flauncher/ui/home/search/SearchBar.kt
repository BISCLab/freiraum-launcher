package com.bisc.flauncher.ui.home.search

import com.bisc.flauncher.ui.home.dock.elementFill
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.bisc.flauncher.data.model.ColorFill
import com.bisc.flauncher.data.model.ElementAppearance
import com.bisc.flauncher.data.model.SearchBarLook
import com.bisc.flauncher.ui.home.LocalSurfaceIsDark
import com.bisc.flauncher.ui.home.dock.DockDimens
import com.bisc.flauncher.ui.home.dock.FreeEdge
import com.bisc.flauncher.ui.home.dock.followBase
import com.bisc.flauncher.ui.home.dock.freeEdgeBorder
import com.bisc.flauncher.ui.home.dock.readsDark
import com.bisc.flauncher.ui.home.dock.resolveElementColors
import com.bisc.flauncher.ui.stackElement
import com.bisc.flauncher.ui.theme.PartCornerShape
import com.bisc.flauncher.ui.theme.designGlow

/** The sizes every search field shares, wherever it is drawn. */
object SearchBarDimens {
    /** A field on its own. */
    val FieldHeight = 52.dp
    /** How much flatter a field is inside its bar; the room goes to the bar's inner edge. */
    val PanelShrink = 8.dp
    /** From a field on top to the status bar, and from one at the bottom to the navigation bar. */
    val TopGap = 8.dp
    val BottomGap = 16.dp
    /** The bar's rounded inner corners at 100 %. */
    val PanelRadius = 28.dp
}

/** A field inside a bar, until it has a look of its own: a faint shade of the bar, no border. */
fun automaticFieldInBar(barDark: Boolean): ElementAppearance =
    if (barDark) ElementAppearance(fill = ColorFill(color = Color.White.toArgb()), opacity = 0.12f, borderEnabled = false)
    else ElementAppearance(fill = ColorFill(color = Color.Black.toArgb()), opacity = 0.06f, borderEnabled = false)

/** What a bar and its field show: their own looks, else the base look, else the built-in ones. */
class ShownSearchBar(val panel: ElementAppearance?, val field: ElementAppearance, val fieldSurfaceDark: Boolean)

fun shownSearchBar(look: SearchBarLook, pageDark: Boolean, themeDark: Boolean): ShownSearchBar {
    val panel = if (look.panelShown) followBase(look.panel, com.bisc.flauncher.ui.theme.defaultBoxAppearanceFor(themeDark)) else null
    val fieldSurfaceDark = panel?.readsDark(pageDark) ?: pageDark
    val field = followBase(look.field, if (panel != null) automaticFieldInBar(fieldSurfaceDark) else automaticRailAppearance(pageDark))
    return ShownSearchBar(panel, field, fieldSurfaceDark)
}

/**
 * A search field, the same at every place it is drawn, in its bar when that is shown. The caller
 * puts it flush with the screen edge; [edgeSpace] is the room between the field and that edge,
 * which the bar fills too. The field keeps its edge-side line; inside the bar it gets
 * [SearchBarDimens.PanelShrink] flatter and the bar ends at the field's line on the other side,
 * so the whole is as tall either way.
 */
@Composable
fun SearchBar(
    look: SearchBarLook,
    atBottom: Boolean,
    edgeSpace: Dp,
    modifier: Modifier = Modifier,
    /** A tap anywhere on it; null for the search function's own field, which takes the typing. */
    onClick: (() -> Unit)? = null,
    /** The part a tap in a settings replica picks; null to pick none. */
    fieldElement: String? = "search_field",
    panelElement: String? = "search_panel",
    content: @Composable RowScope.(ink: Color) -> Unit
) {
    val pageDark = LocalSurfaceIsDark.current ?: (MaterialTheme.colorScheme.background.luminance() < 0.5f)
    val shown = shownSearchBar(look, pageDark, MaterialTheme.colorScheme.background.luminance() < 0.5f)
    val panel = shown.panel
    val panelColors = panel?.let { resolveElementColors(it, pageDark) }
    val fieldSurfaceDark = shown.fieldSurfaceDark
    val fieldColors = resolveElementColors(shown.field, fieldSurfaceDark)
    val fieldShape = PartCornerShape(look.fieldCorner ?: 100)
    val radius = SearchBarDimens.PanelRadius * ((look.panelCorner ?: 100).coerceIn(0, 100) / 100f)
    val panelShape = if (atBottom) RoundedCornerShape(topStart = radius, topEnd = radius) else RoundedCornerShape(bottomStart = radius, bottomEnd = radius)
    val shrink = if (panel != null) SearchBarDimens.PanelShrink else 0.dp
    val quiet = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (panelColors == null) Modifier
                else Modifier
                    .then(if (panelElement != null) Modifier.stackElement(panelElement) else Modifier)
                    .then(if (panelColors.showBorder) Modifier.freeEdgeBorder(panelColors.borderWidth, panelColors.borderColor, radius, if (atBottom) FreeEdge.TOP else FreeEdge.BOTTOM) else Modifier)
                    .designGlow(panelShape, "panel", panelColors)
                    .clip(panelShape)
                    .elementFill(panelColors)
                    // The bar is part of the field: a tap on it opens the search too.
                    .then(if (onClick != null) Modifier.clickable(interactionSource = quiet, indication = null, onClick = onClick) else Modifier)
            )
            .padding(top = if (atBottom) shrink else edgeSpace, bottom = if (atBottom) edgeSpace else shrink),
        contentAlignment = Alignment.Center
    ) {
        CompositionLocalProvider(LocalSurfaceIsDark provides fieldSurfaceDark) {
            Row(
                modifier = Modifier
                    .widthIn(max = com.bisc.flauncher.ui.MaxContentWidth)
                    .fillMaxWidth()
                    .padding(horizontal = DockDimens.horizontalMargin)
                    .then(if (fieldElement != null) Modifier.stackElement(fieldElement) else Modifier)
                    .height(SearchBarDimens.FieldHeight - shrink)
                    .designGlow(fieldShape, "search", fieldColors)
                    .clip(fieldShape)
                    .elementFill(fieldColors)
                    .then(if (fieldColors.showBorder) Modifier.border(fieldColors.borderWidth, fieldColors.borderColor, fieldShape) else Modifier)
                    .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(Icons.Filled.Search, contentDescription = null, tint = fieldColors.contentColor)
                content(fieldColors.contentColor)
            }
        }
    }
}

/** The hint a field shows when nothing is typed. */
@Composable
fun SearchFieldHint(text: String, ink: Color, modifier: Modifier = Modifier) {
    Text(text, style = MaterialTheme.typography.bodyLarge, color = ink.copy(alpha = 0.6f), maxLines = 1, modifier = modifier)
}
