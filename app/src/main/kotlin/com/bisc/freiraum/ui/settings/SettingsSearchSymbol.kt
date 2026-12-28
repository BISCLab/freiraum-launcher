package com.bisc.freiraum.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.bisc.freiraum.R
import com.bisc.freiraum.ui.home.search.SearchSymbol
import com.bisc.freiraum.ui.home.search.SearchSymbolIcon
import com.bisc.freiraum.util.SearchIconStore
import kotlinx.coroutines.launch

/** The one symbol of all search fields and buttons: a built-in one or one from an icon pack.
 *  Changes apply at once, like the rest of the search hub. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SearchSymbolGroup(viewModel: SettingsViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val chosen by viewModel.searchSymbol.collectAsState()
    val iconPacks by viewModel.iconPacks.collectAsState()
    val stamps by SearchIconStore.stamps(context).collectAsState()
    val hasPackPicture = stamps[SearchSymbol.ICON_ID] != null
    var picking by remember { mutableStateOf(false) }
    val current = chosen ?: "search"

    SettingsPreferenceGroup(
        title = stringResource(R.string.search_symbol_title),
        icon = Icons.Filled.Search,
        info = stringResource(R.string.search_symbol_info)
    ) {
        FlowRow(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SearchSymbol.choices.keys.forEachIndexed { index, key ->
                SymbolTile(key, selected = current == key, number = index + 1) { viewModel.setSearchSymbol(key.takeIf { it != "search" }) }
            }
            if (hasPackPicture) SymbolTile(SearchSymbol.PACK, selected = current == SearchSymbol.PACK) { viewModel.setSearchSymbol(SearchSymbol.PACK) }
        }
        if (iconPacks.isNotEmpty()) {
            SettingsPreference(
                icon = null,
                title = stringResource(R.string.search_symbol_pack),
                onClick = { picking = true },
                trailing = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null) }
            )
        }
    }

    if (picking) {
        SettingsFixedDialog(title = stringResource(R.string.search_symbol_pack), onDismiss = { picking = false }) {
            IconPackPickerContent(
                viewModel = viewModel,
                currentPack = null,
                currentDrawable = null,
                onPick = { pack, drawable ->
                    picking = false
                    viewModel.loadPackIcon(pack, drawable)?.let { image ->
                        scope.launch { if (SearchIconStore.save(context, SearchSymbol.ICON_ID, image)) viewModel.setSearchSymbol(SearchSymbol.PACK) }
                    }
                }
            )
        }
    }
}

@Composable
private fun SymbolTile(key: String, selected: Boolean, number: Int = 0, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val name = if (key == SearchSymbol.PACK) stringResource(R.string.search_symbol_pack_short) else "${stringResource(R.string.search_symbol_builtin)} $number"
    Box(
        modifier = Modifier
            .size(52.dp)
            .clip(CircleShape)
            .background(if (selected) colors.primaryContainer else colors.surfaceContainerHighest)
            .then(if (selected) Modifier.border(2.dp, colors.primary, CircleShape) else Modifier)
            .clickable(role = Role.RadioButton, onClick = onClick)
            .semantics { this.selected = selected; contentDescription = name },
        contentAlignment = Alignment.Center
    ) {
        SearchSymbolIcon(if (selected) colors.onPrimaryContainer else colors.onSurface, size = 26.dp, key = key)
    }
}
