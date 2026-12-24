package com.bisc.flauncher.ui.settings

import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Map
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.bisc.flauncher.R
import com.bisc.flauncher.data.model.SavedMapTarget
import com.bisc.flauncher.data.model.face
import com.bisc.flauncher.data.model.ownFace
import com.bisc.flauncher.ui.home.ConfirmRemoveDialog
import com.bisc.flauncher.ui.home.HomeViewModel
import com.bisc.flauncher.ui.home.dock.AddMapTargetDialog
import com.bisc.flauncher.ui.home.dock.ShortcutSourceAppSheet

private fun placeKey(id: Long) = "place:$id"

/**
 * Every saved place in one card stack: ⓪ all of them with a way to add one, then each place with
 * its options in two tabs, the place and its symbol. Several can be changed and saved at once.
 */
@Composable
fun SettingsAddressesScreen(navController: NavController, onBack: () -> Unit, startElement: String? = null, viewModel: SettingsViewModel = hiltViewModel()) {
    val home: HomeViewModel = hiltViewModel()
    val stack: StackDraft = viewModel()
    val targets by viewModel.savedMapTargets.collectAsState()
    val defaultMaps = viewModel.searchMapsApp.collectAsState().value
    var adding by remember { mutableStateOf(false) }
    val sorted = targets.sortedBy { it.label.lowercase() }
    // What is drawn: the draft where there is one.
    fun shown(t: SavedMapTarget): SavedMapTarget {
        val item = DraftField(stack, placeKey(t.id) + ":item", t.copy(tileFace = null)).value
        return item.copy(tileFace = DraftField(stack, placeKey(t.id) + ":face", t.tileFace).value)
    }

    val baseLook = rememberBaseLook("place", stack, viewModel)
    val singlePlaces = stringResource(R.string.places_single)
    val elements = buildList {
        add(StackElement(
            id = "all", number = 0,
            title = stringResource(R.string.apps_basics),
            summary = androidx.compose.ui.res.pluralStringResource(R.plurals.hub_content_count, targets.size, targets.size),
            draftKeys = listOf(baseLookKey("place")),
            leading = { androidx.compose.material3.Icon(Icons.Filled.Tune, contentDescription = null, tint = androidx.compose.material3.MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp)) }
        ) {
            BasicsNote()
            StackTabs(listOf(
                StackTab(stringResource(R.string.stack_tab_general), TabIcons.Place) {
                    PartIntro(stringResource(R.string.stack_places_intro))
                    DefaultAppGroup(mapsSort(), defaultMaps, stringResource(R.string.places_default_hint), "settings/system/maps", navController)
                },
                StackTab(stringResource(R.string.icons_tab_look), TabIcons.Look) {
                    BaseTileLookSection(baseLook, com.bisc.flauncher.ui.home.dock.UNSET_APP_SLOT_COLOR)
                }
            ))
        })
        sorted.forEachIndexed { i, t ->
            val s = shown(t)
            add(StackElement(
                id = placeKey(t.id), number = i + 1,
                title = s.label,
                summary = s.address.takeIf { it.isNotBlank() },
                section = singlePlaces,
                draftKeys = listOf(placeKey(t.id) + ":item", placeKey(t.id) + ":face"),
                anchor = androidx.compose.ui.geometry.Offset(1f, 0f),
                leading = { ElementTile(s.face(), s.label, 32.dp, androidx.compose.material3.MaterialTheme.colorScheme.onSurface, Icons.Filled.Place) }
            ) { PlaceEditor(t, stack, navController, home, viewModel, defaultMaps) })
        }
    }

    ElementCollectionScreen(
        title = stringResource(R.string.settings_elements_addresses_title),
        navController = navController,
        onBack = onBack,
        startElement = startElement,
        draft = stack,
        home = home,
        elements = elements,
        items = sorted.map { t -> val s = shown(t); CollectionItem(placeKey(t.id), s.label) { size, ink -> ElementTile(s.face(), s.label, size, ink, Icons.Filled.Place) } },
        listAdd = StackListAdd(stringResource(R.string.settings_elements_add_address)) { adding = true }
    )

    if (adding) {
        AddMapTargetDialog(
            onSave = { label, lat, lon, address -> viewModel.addMapTarget(label, lat, lon, address); adding = false },
            onDismiss = { adding = false }
        )
    }
}

/** One place, the way in from outside: the stack, opened on it. */
@Composable
fun SettingsAddressDetailScreen(targetId: Long, navController: NavController, onBack: () -> Unit, viewModel: SettingsViewModel = hiltViewModel()) {
    SettingsAddressesScreen(navController, onBack, startElement = placeKey(targetId), viewModel = viewModel)
}

/** A place's options: name, address and the app it opens in, where it is used; and its symbol. */
@Composable
private fun ColumnScope.PlaceEditor(saved: SavedMapTarget, stack: StackDraft, navController: NavController, home: HomeViewModel, viewModel: SettingsViewModel, sharedApp: String?) {
    val key = placeKey(saved.id)
    val item = stack.field("$key:item", saved.copy(tileFace = null)) {}
    val face = stack.field("$key:face", saved.tileFace) {}
    val target = item.value.copy(tileFace = face.value)
    // Stored as one place.
    stack.saveTogether(key) { if (target != saved) viewModel.updateMapTarget(target) }
    val usages = rememberUsages(com.bisc.flauncher.data.model.GridItemType.MAP_TARGET, saved.id.toString(), home)

    StackTabs(listOf(
        StackTab(stringResource(R.string.stack_tab_general), TabIcons.Place) {
            SettingsPreferenceGroup {
                OutlinedTextField(
                    value = target.label,
                    onValueChange = { item.value = item.value.copy(label = it) },
                    label = { Text(stringResource(R.string.sidebar_maps_label_hint)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
                )
                OutlinedTextField(
                    value = target.address,
                    onValueChange = { item.value = item.value.copy(address = it) },
                    label = { Text(stringResource(R.string.settings_elements_address_hint)) },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
            SettingsPreferenceGroup(title = stringResource(R.string.settings_elements_navigation_app_label), icon = Icons.Filled.Map) {
                OpenWithRow(mapsSort(), target.navigationApp, isDefault = false, defaultApp = sharedApp, onChange = { item.value = item.value.copy(navigationApp = it) })
            }
            UsagesGroup(usages, navController, com.bisc.flauncher.data.model.GridItemType.MAP_TARGET, saved.id.toString(), home)
            DangerZone { viewModel.removeMapTarget(saved) }
        },
        StackTab(stringResource(R.string.icons_tab_look), TabIcons.Look) {
            PartIntro(stringResource(R.string.element_tile_info))
            TileFaceEditor(
                face = target.ownFace(),
                base = com.bisc.flauncher.data.model.TileLooks.place.current ?: com.bisc.flauncher.data.model.TileFace(),
                onChange = { face.value = it.toJson() },
                autoSurface = com.bisc.flauncher.ui.home.dock.UNSET_APP_SLOT_COLOR,
                letter = target.label,
                content = emptyList(),
                contentSummary = "",
                viewModel = viewModel,
                kinds = listOf(com.bisc.flauncher.data.model.TileKind.SYMBOL, com.bisc.flauncher.data.model.TileKind.LETTER),
                defaultSymbol = Icons.Filled.Place
            )
        }
    ))

}
