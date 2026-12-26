package com.bisc.flauncher.ui.settings

import androidx.compose.material.icons.filled.Tune
import com.bisc.flauncher.ui.home.folderScrim
import com.bisc.flauncher.ui.home.folderSurfaceDark
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.bisc.flauncher.R
import com.bisc.flauncher.data.model.ElementAppearance
import com.bisc.flauncher.data.model.ElementFillMode
import com.bisc.flauncher.data.model.Folder
import com.bisc.flauncher.data.model.GridItemType
import com.bisc.flauncher.data.model.face
import com.bisc.flauncher.data.model.ownFace
import com.bisc.flauncher.ui.home.FolderIcon
import com.bisc.flauncher.ui.home.HomeViewModel
import com.bisc.flauncher.ui.stackElement

/** What all folders share, as a draft: the window's look, corners and captions, and what goes
 *  away while one is open. */
internal class FolderTemplateDraft(
    val look: DraftField<ElementAppearance>,
    val corner: DraftField<Int>,
    val labels: DraftField<Boolean>,
    val hideStatus: DraftField<Boolean>,
    val hideDock: DraftField<Boolean>
) {
    val keys = listOf("all:look", "all:corner", "all:labels", "all:hide_status", "all:hide_dock")
}

@Composable
internal fun rememberFolderTemplateDraft(draft: StackDraft, viewModel: SettingsViewModel) = FolderTemplateDraft(
    look = draft.field("all:look", viewModel.folderCardAppearance.collectAsState().value, viewModel::setFolderCardAppearance),
    corner = draft.field("all:corner", viewModel.folderCornerPercent.collectAsState().value, viewModel::setFolderCornerPercent),
    labels = draft.field("all:labels", viewModel.folderShowLabels.collectAsState().value, viewModel::setFolderShowLabels),
    hideStatus = draft.field("all:hide_status", viewModel.folderHideStatusBar.collectAsState().value, viewModel::setFolderHideStatusBar),
    hideDock = draft.field("all:hide_dock", viewModel.folderHideDock.collectAsState().value, viewModel::setFolderHideDock)
)

private const val OPEN = "open"

/** The folders' shared behavior, first in the list. */
internal const val BEHAVIOR = "behavior"

/**
 * Every folder in one card stack, shown closed and opened: ⓪ how all folders behave (captions,
 * and what goes away while one is open), then each folder with its four
 * tabs. Several folders can be changed and saved at once.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsFolderScreen(
    navController: NavController,
    onBack: () -> Unit,
    startElement: String? = null,
    startTab: Int = 0,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val home: HomeViewModel = hiltViewModel()
    val stack: StackDraft = viewModel()
    val folders by viewModel.folders.collectAsState()
    val folderItems by viewModel.folderItems.collectAsState()
    val browsableApps by viewModel.labeledApps.collectAsState()
    val all = rememberFolderTemplateDraft(stack, viewModel)
    var creating by remember { mutableStateOf(false) }
    val itemsByFolder = remember(folderItems) { folderItems.groupBy { it.folderId } }
    // Folders inside other folders show inside those; from outside they still open here.
    val nested = remember(folderItems) {
        folderItems.filter { it.type == GridItemType.FOLDER }.mapNotNull { it.payload.toLongOrNull() }.toSet()
    }
    val storedLook by viewModel.folderCardAppearance.collectAsState()
    val storedLabels by viewModel.folderShowLabels.collectAsState()
    fun name(f: Folder) = DraftField(stack, folderKey(f.id) + ":name", f.name).value
    val baseLook = rememberBaseLook("folder", stack, viewModel)
    fun face(f: Folder) = DraftField(stack, folderKey(f.id) + ":face", f.ownFace()).value.over(com.bisc.flauncher.data.model.TileLooks.folder.current)
    fun window(f: Folder) = DraftField(stack, folderKey(f.id) + ":window", f.windowEdit(storedLook, storedLabels)).value

    val singleFolders = stringResource(R.string.folders_single)
    val elements = buildList {
        // How every folder behaves; their look comes with the design or is set per folder.
        add(StackElement(
            id = BEHAVIOR, number = 0,
            title = stringResource(R.string.apps_basics),
            leading = { Icon(androidx.compose.material.icons.Icons.Filled.Tune, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp)) },
            summary = listOfNotNull(
                stringResource(R.string.settings_element_show_labels_label).takeIf { all.labels.value },
                stringResource(R.string.settings_folder_hide_status_bar).takeIf { all.hideStatus.value },
                stringResource(R.string.settings_folder_hide_dock).takeIf { all.hideDock.value }
            ).joinToString(" · ").ifBlank { stringResource(R.string.tree_all_off) },
            draftKeys = all.keys + baseLookKey("folder"),
            state = OPEN,
        ) {
            BasicsNote()
            StackTabs(listOf(
                StackTab(stringResource(R.string.stack_el_symbol), TabIcons.Symbol) {
                    BaseTileLookSection(baseLook, com.bisc.flauncher.ui.home.folderAutoSurface())
                },
                StackTab(stringResource(R.string.stack_tab_window), TabIcons.Window) {
                    ElementAppearanceSection(appearance = all.look.value, onAppearanceChange = { all.look.value = it }, corner = all.corner.value, onCornerChange = { all.corner.value = it }, effectTarget = "folders")
                    // All of these are about the open folder: one group.
                    SettingsPreferenceGroup(title = stringResource(R.string.settings_folder_while_open), icon = androidx.compose.material.icons.Icons.Filled.FolderOpen) {
                        CaptionsRows(all.labels.value, { all.labels.value = it }, all.look.value, { all.look.value = it })
                        DraftSwitchRow(stringResource(R.string.settings_folder_hide_status_bar), all.hideStatus.value, { all.hideStatus.value = it })
                        DraftSwitchRow(stringResource(R.string.settings_folder_hide_dock), all.hideDock.value, { all.hideDock.value = it }, info = stringResource(R.string.settings_folder_hide_dock_summary))
                    }
                }
            ))
        })
        folders.forEachIndexed { i, f ->
            val items = itemsByFolder[f.id].orEmpty()
            add(StackElement(
                id = folderKey(f.id), number = i + 1,
                title = name(f).ifBlank { f.name },
                summary = pluralStringResource(R.plurals.hub_content_count, items.size, items.size),
                inList = f.id !in nested,
                section = singleFolders,
                draftKeys = listOf(folderKey(f.id) + ":name", folderKey(f.id) + ":face", folderKey(f.id) + ":window"),
                anchor = androidx.compose.ui.geometry.Offset(1f, 0f),
                leading = { FolderIcon(folder = f, previewItems = items, modifier = Modifier.size(32.dp), face = face(f), around = MaterialTheme.colorScheme.onSurface) }
            ) { FolderEditor(f, stack, all, if (folderKey(f.id) == startElement) startTab else 0, navController, viewModel, home) })
        }
    }

    val global by home.globalBackground.collectAsState()
    val homeItems by home.folderItemsByFolder.collectAsState()
    val mapTargets by home.savedMapTargets.collectAsState()
    val websites by home.pinnedWebsites.collectAsState()
    val iconScale by home.iconSizeScale.collectAsState()
    val dark = com.bisc.flauncher.ui.home.search.rememberSurfaceIsDark(ElementAppearance(fillMode = ElementFillMode.NONE), stack.shownBackground(global))
    CompositionLocalProvider(com.bisc.flauncher.ui.home.LocalSurfaceIsDark provides dark) {
        SettingsCardStackScreen(
            collection = true,
            backdrops = ElementBackdrops,
            title = stringResource(R.string.settings_folder_title),
            // The list is named after what it holds.
            listName = stringResource(R.string.settings_folder_title),
            navController = navController,
            onBack = onBack,
            draft = stack,
            elements = elements,
            states = listOf("closed" to stringResource(R.string.stack_state_closed), OPEN to stringResource(R.string.stack_state_open)),
            startElement = startElement,
            firstCard = StackCard.ELEMENTS,
            listAdd = StackListAdd(stringResource(R.string.settings_folder_create)) { creating = true }
        ) { state, _ ->
            val ink = if (dark) Color.White else Color.Black
            val selected = folders.find { folderKey(it.id) == LocalStackSelected.current }
            CompositionLocalProvider(
                com.bisc.flauncher.ui.home.LocalAppIconLoader provides home.iconLoader,
                com.bisc.flauncher.ui.home.widgets.LocalHostAppWidgets provides false
            ) {
                Box(Modifier.fillMaxSize()) {
                    com.bisc.flauncher.ui.home.dock.BackgroundFill(stack.shownBackground(global), Modifier.fillMaxSize())
                    @Composable
                    fun Closed(f: Folder) {
                        ElementCell(name(f), ink) {
                            FolderIcon(folder = f, previewItems = itemsByFolder[f.id].orEmpty(), modifier = Modifier.size(56.dp * iconScale).stackElement(folderKey(f.id)), face = face(f), around = ink)
                        }
                    }
                    // Opened: the chosen folder, or for all folders the first, in their look.
                    val shown = selected ?: folders.firstOrNull { it.id !in nested } ?: folders.firstOrNull()
                    if (state == OPEN && shown != null) {
                        val w = window(shown)
                        val own = selected != null && w.own
                        val designColor = com.bisc.flauncher.ui.theme.LocalDesignPageColor.current
                        Box(Modifier.fillMaxSize().folderScrim({ 0.45f }, designColor))
                        CompositionLocalProvider(com.bisc.flauncher.ui.home.LocalSurfaceIsDark provides folderSurfaceDark(designColor, dark)) {
                        com.bisc.flauncher.ui.home.FolderView(
                            folder = shown,
                            items = homeItems[shown.id] ?: itemsByFolder[shown.id].orEmpty(),
                            folders = folders,
                            folderItemsByFolder = homeItems,
                            savedMapTargets = mapTargets,
                            pinnedWebsites = websites,
                            showLabels = if (selected != null) w.labels else all.labels.value,
                            loadIcon = home::loadIcon,
                            loadPackIcon = home::loadPackIcon,
                            resolveLabel = home::resolveLabel,
                            onAppClick = {},
                            onFolderClick = {},
                            onRemoveItem = {},
                            cornerPercent = if (own) w.corner ?: all.corner.value else all.corner.value,
                            onBack = {},
                            cardAppearance = if (own) w.look else all.look.value,
                            handlesBack = false
                        )
                        }
                    } else {
                        // All folders as they would lie on a page; one chosen is seen up close.
                        val onPage = folders.filter { it.id !in nested || it.id == selected?.id }
                        ElementGrid(onPage, { it.id == selected?.id }, 56.dp * iconScale) { Closed(it) }
                    }
                }
            }
        }
    }

    if (creating) {
        FolderCreatorSheet(
            apps = browsableApps,
            loadIcon = viewModel::loadIcon,
            onCreate = { n, apps ->
                creating = false
                // Straight on to the new folder, to arrange it.
                viewModel.createFolderWithApps(n, apps) { id -> navController.navigate("settings/folder/$id") }
            },
            onDismiss = { creating = false }
        )
    }
}

/** One folder, the way in from outside: the stack, opened on it and on the tab asked for. */
@Composable
fun SettingsFolderEditScreen(folderId: Long, navController: NavController, onBack: () -> Unit, startElement: String? = null) {
    val tab = when (startElement) {
        "folder" -> 0
        "content" -> 1
        "icon" -> 2
        "window" -> 3
        else -> 0
    }
    SettingsFolderScreen(navController, onBack, startElement = folderKey(folderId), startTab = tab)
}
