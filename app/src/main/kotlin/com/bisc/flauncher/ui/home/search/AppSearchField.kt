package com.bisc.flauncher.ui.home.search

import com.bisc.flauncher.ui.stackElement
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.bisc.flauncher.ui.theme.designGlow
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.bisc.flauncher.R
import com.bisc.flauncher.data.model.ElementAppearance
import com.bisc.flauncher.ui.home.dock.resolveElementColors

/** The search field of the App grid: looks like a field, a tap opens the Text search. */
@Composable
fun AppSearchField(
    appearance: ElementAppearance,
    cornerRadiusPercent: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = resolveElementColors(appearance)
    val shape = com.bisc.flauncher.ui.theme.PartCornerShape(cornerRadiusPercent)
    val textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.contentColor)
    Box(
        modifier = modifier
            .stackElement("search_field")
            .fillMaxWidth()
            .height(FIELD_HEIGHT)
            .then(Modifier.designGlow(shape, "search", colors))
            .clip(shape)
            .background(colors.background, alpha = colors.backgroundAlpha)
            .then(if (colors.showBorder) Modifier.border(colors.borderWidth, colors.borderColor, shape) else Modifier)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.CenterStart
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(Icons.Filled.Search, contentDescription = null, tint = colors.contentColor)
            Text(stringResource(R.string.app_search_hint), style = textStyle, color = colors.contentColor.copy(alpha = 0.6f))
        }
    }
}

private val FIELD_HEIGHT = 52.dp
