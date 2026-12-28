package com.bisc.freiraum.ui.home.search

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.FindInPage
import androidx.compose.material.icons.automirrored.filled.ManageSearch
import androidx.compose.material.icons.filled.SavedSearch
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TravelExplore
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.bisc.freiraum.util.SearchIconStore

/** The one symbol of every search field and search button, as set under Search function. */
object SearchSymbol {
    /** The chosen symbol: a key of [choices], [PACK] for a picture from an icon pack, null = the magnifier. */
    var key by mutableStateOf<String?>(null)

    const val PACK = "pack"
    /** Where the icon pack's picture is kept, see [SearchIconStore]. */
    const val ICON_ID = "search_symbol"

    val choices: Map<String, ImageVector> = linkedMapOf(
        "search" to Icons.Filled.Search,
        "manage" to Icons.AutoMirrored.Filled.ManageSearch,
        "saved" to Icons.Filled.SavedSearch,
        "zoom" to Icons.Filled.ZoomIn,
        "page" to Icons.Filled.FindInPage,
        "travel" to Icons.Filled.TravelExplore,
        "explore" to Icons.Filled.Explore
    )

    fun vector(key: String?): ImageVector = key?.let { choices[it] } ?: Icons.Filled.Search
}

/** The search symbol in [tint]; a picture from an icon pack keeps its own colors. */
@Composable
fun SearchSymbolIcon(tint: Color, modifier: Modifier = Modifier, size: Dp = 24.dp, contentDescription: String? = null, key: String? = SearchSymbol.key) {
    if (key == SearchSymbol.PACK) {
        val context = LocalContext.current
        val stamps by SearchIconStore.stamps(context).collectAsState()
        val stamp = stamps[SearchSymbol.ICON_ID]
        val image = remember(stamp) { stamp?.let { SearchIconStore.load(context, SearchSymbol.ICON_ID) } }
        if (image != null) {
            Image(image, contentDescription = contentDescription, modifier = modifier.size(size))
            return
        }
    }
    Icon(SearchSymbol.vector(key), contentDescription = contentDescription, tint = tint, modifier = modifier.size(size))
}
