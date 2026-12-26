package com.bisc.flauncher.ui.settings

import androidx.compose.material.icons.filled.AlignHorizontalLeft
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.foundation.background
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.bisc.flauncher.R
import com.bisc.flauncher.data.model.AppInfo
import com.bisc.flauncher.data.model.BackgroundConfig
import com.bisc.flauncher.data.model.ElementAppearance
import com.bisc.flauncher.data.model.ElementFillMode
import com.bisc.flauncher.data.model.LauncherPageKind
import com.bisc.flauncher.data.settings.Handedness
import com.bisc.flauncher.ui.home.HomeViewModel
import com.bisc.flauncher.ui.home.LocalAppIconLoader
import com.bisc.flauncher.ui.home.LocalSurfaceIsDark
import com.bisc.flauncher.ui.home.dock.BackgroundFill
import com.bisc.flauncher.ui.home.dock.resolveElementColors
import com.bisc.flauncher.ui.home.search.automaticRailAppearance
import com.bisc.flauncher.ui.home.search.rememberSurfaceIsDark

/**
 * The App list's settings as a card stack: the list built from its real parts with a number on
 * each, the list of parts, and the options of the chosen one. Everything is a draft until Save.
 * [startElement] opens one part's options first (from the settings search or a shortcut).
 */
@Composable
fun SettingsAppOverviewScreen(
    navController: NavController,
    onBack: () -> Unit,
    startElement: String? = null,
    viewModel: SettingsViewModel = hiltViewModel(),
    home: HomeViewModel = hiltViewModel()
) {
    val draft: StackDraft = viewModel()
    val pageId by home.appOverviewPageId.collectAsState()
    val id = pageId ?: -1L

    // ---- What is stored, and the draft over it ----
    val handedness = draft.field("handedness", viewModel.appOverviewHandedness.collectAsState().value, viewModel::setAppOverviewHandedness)
    val showAz = draft.field("az", viewModel.appListShowAzIndex.collectAsState().value, viewModel::setAppListShowAzIndex)
    val showButton = draft.field("button", viewModel.appListShowSearchButton.collectAsState().value, viewModel::setAppListShowSearchButton)
    val scope = searchScopeDraft(draft, viewModel, com.bisc.flauncher.data.model.SearchScopes.APP_LIST)
    val letterLook = draft.field("letter_look", viewModel.appListHeaderLetterAppearance.collectAsState().value, viewModel::setAppListHeaderLetterAppearance)
    val defaultCorner by viewModel.defaultCornerRadiusPercent.collectAsState()
    val railLook = draft.field<ElementAppearance?>("rail_look", viewModel.appListRailAppearance.collectAsState().value) {
        if (it == null) viewModel.resetAppListRailAppearance() else viewModel.setAppListRailAppearance(it)
    }
    val railCorner = draft.field("rail_corner", viewModel.alphabetRailCornerPercent.collectAsState().value ?: defaultCorner, viewModel::setAlphabetRailCornerPercent)
    val buttonLook = draft.field<ElementAppearance?>("button_look", viewModel.appListSearchButtonAppearance.collectAsState().value) {
        if (it == null) viewModel.resetAppListSearchButtonAppearance() else viewModel.setAppListSearchButtonAppearance(it)
    }
    val buttonCorner = draft.field("button_corner", viewModel.appListSearchButtonCornerPercent.collectAsState().value ?: defaultCorner, viewModel::setAppListSearchButtonCornerPercent)
    val bubbleLook = draft.field("bubble_look", home.appListScrollBubbleAppearance.collectAsState().value, home::setAppListScrollBubbleAppearance)
    val accentNow by home.appListAccentColor.collectAsState()
    val accentBubble = ElementAppearance(fill = com.bisc.flauncher.data.model.ColorFill(color = accentNow), opacity = 0.92f)
    val page = rememberPageDraft(draft, home, id)
    val rowLook = draft.field("app_rows", home.appListRowLook.collectAsState().value) { home.setAppRowLook(com.bisc.flauncher.data.model.AppRowPlaces.APP_LIST, it) }

    // ---- What follows from it ----
    val pageBackground = draft.shownBackground(page.shown)
    val dark = rememberSurfaceIsDark(ElementAppearance(fillMode = ElementFillMode.NONE), pageBackground)
    val left = handedness.value == Handedness.LEFT
    val rail = com.bisc.flauncher.ui.home.dock.followBase(railLook.value, automaticRailAppearance(dark))
    val button = com.bisc.flauncher.ui.home.dock.followBase(buttonLook.value, automaticRailAppearance(dark))

    val off = stringResource(R.string.stack_summary_off)
    // A part without a look of its own follows the base look.
    // A part on its default shows no note of where its look comes from.
    val automatic: String? = null
    val own = stringResource(R.string.settings_look_custom)
    fun lookSummary(shown: Boolean, look: ElementAppearance?) = if (!shown) off else if (look != null) own else automatic

    val elements = listOf(
        StackElement(
            id = "page", number = 0,
            title = stringResource(R.string.settings_search_page_label),
            summary = stringResource(R.string.stack_page_summary),
            draftKeys = listOf("handedness", "app_rows") + page.keys
        ) {
            PageStackOptions(page, LauncherPageKind.APP_LIST, navController, home, display = {
                SettingsPreferenceGroup(title = stringResource(R.string.settings_app_overview_alignment_label), icon = Icons.Filled.AlignHorizontalLeft) {
                    HandednessPreviews(selected = handedness.value, onSelect = { handedness.value = it })
                }
                SettingsPreferenceGroup(title = stringResource(R.string.app_rows_group), icon = Icons.AutoMirrored.Filled.ViewList) {
                    AppRowLeadRow(rowLook.value) { rowLook.value = it }
                    AppRowLinesRow(rowLook.value) { rowLook.value = it }
                }
            })
        },
        StackElement(
            id = "letters", number = 1,
            title = stringResource(R.string.settings_part_letters_short),
            draftKeys = listOf("letter_look"),
            anchor = if (left) Offset(-0.7f, 0.5f) else Offset(1.7f, 0.5f),
        ) {
            ElementAppearanceSection(letterLook.value, { letterLook.value = it }, effectTarget = "buttons")
        },
        StackElement(
            id = "az_index", number = 2,
            title = stringResource(R.string.settings_app_overview_az_index_label),
            summary = lookSummary(showAz.value, railLook.value),
            shown = showAz.value,
            draftKeys = listOf("az", "rail_look", "rail_corner"),
            anchor = if (left) Offset(1f, 0.5f) else Offset(0f, 0.5f),
            ownLook = railLook.value != null,
            onResetLook = { railLook.value = null },
        ) {
            StackShowSwitch(stringResource(R.string.settings_app_overview_az_index_label), showAz.value, { showAz.value = it })
            StackShown(showAz.value) {
                ElementAppearanceSection(rail, { railLook.value = it }, corner = railCorner.value, onCornerChange = { railCorner.value = it }, effectTarget = "rail")
            }
        },
        StackElement(
            id = "search_button", number = 3,
            title = stringResource(R.string.settings_app_list_search_button),
            summary = if (!showButton.value) off else searchScopeSummary(scope.value),
            shown = showButton.value,
            draftKeys = listOf("button", "search_scope", "button_look", "button_corner"),
            anchor = if (left) Offset(1f, 0f) else Offset(0f, 0f),
            ownLook = buttonLook.value != null,
            onResetLook = { buttonLook.value = null },
        ) {
            StackShowSwitch(stringResource(R.string.settings_app_list_search_button), showButton.value, { showButton.value = it }, info = stringResource(R.string.settings_app_list_search_button_summary))
            StackShown(showButton.value) {
                SearchScopeSection(com.bisc.flauncher.data.model.SearchScopes.APP_LIST, scope.value, { scope.value = it }, viewModel)
                ElementAppearanceSection(button, { buttonLook.value = it }, corner = buttonCorner.value, onCornerChange = { buttonCorner.value = it }, effectTarget = "buttons")
            }
        },
        StackElement(
            id = "scroll_bubble", number = 4,
            title = stringResource(R.string.app_list_scroll_bubble),
            summary = if (bubbleLook.value != null) own else stringResource(R.string.app_list_scroll_bubble_accent),
            shown = showAz.value,
            draftKeys = listOf("bubble_look"),
            ownLook = bubbleLook.value != null,
            onResetLook = { bubbleLook.value = null },
        ) {
            PartIntro(stringResource(R.string.app_list_scroll_bubble_intro))
            ElementAppearanceSection(com.bisc.flauncher.ui.home.dock.followBase(bubbleLook.value, accentBubble), { bubbleLook.value = it }, effectTarget = "buttons")
        }
    )

    val apps by home.browsableApps.collectAsState()
    val accent by home.appListAccentColor.collectAsState()
    CompositionLocalProvider(LocalSurfaceIsDark provides dark) {
        SettingsCardStackScreen(
            title = stringResource(R.string.settings_section_app_overview),
            navController = navController,
            onBack = onBack,
            draft = draft,
            elements = elements,
            startElement = startElement
        ) { _, _ ->
            CompositionLocalProvider(LocalAppIconLoader provides home.iconLoader, com.bisc.flauncher.ui.home.LocalAppRowLook provides rowLook.value) {
                AppListReplica(
                    apps = remember(apps) { apps.take(18) },
                    background = pageBackground,
                    dark = dark,
                    hideStatus = page.hideStatus.value,
                    handedness = handedness.value,
                    letterLook = letterLook.value,
                    railLook = railLook.value,
                    railCorner = railCorner.value,
                    button = button,
                    buttonCorner = buttonCorner.value,
                    accent = accent,
                    loadIcon = home::loadIcon
                )
            }
        }
    }
}

/**
 * The App list as on the home screen, from its own parts, at full screen size: the status bar, the
 * list with its letters and rail, and the search button. Every part is drawn, also the ones switched off (they come out faint).
 */
@Composable
private fun AppListReplica(
    apps: List<AppInfo>,
    background: BackgroundConfig,
    dark: Boolean,
    hideStatus: Boolean,
    handedness: Handedness,
    letterLook: ElementAppearance,
    railLook: ElementAppearance?,
    railCorner: Int,
    button: ElementAppearance,
    buttonCorner: Int,
    accent: Int,
    loadIcon: (android.content.ComponentName) -> androidx.compose.ui.graphics.ImageBitmap?
) {
    val statusTop = replicaStatusHeight()
    // What the real list keeps free on top: the camera's cutout when the status bar is hidden.
    val top = replicaTopInset(hideStatus)
    val ink = resolveElementColors(ElementAppearance(fillMode = ElementFillMode.NONE), dark).contentColor
    Box(Modifier.fillMaxSize()) {
        BackgroundFill(background, Modifier.fillMaxSize())
        CompositionLocalProvider(LocalContentColor provides ink) {
            Column(Modifier.fillMaxSize()) {
                com.bisc.flauncher.ui.home.search.AppOverviewContent(
                    showSearchButton = true,
                    allApps = apps,
                    showAzIndex = true,
                    headerLetterAppearance = letterLook,
                    pageBackground = background,
                    railAppearance = railLook,
                    accentColor = accent,
                    handedness = handedness,
                    cornerRadiusPercent = railCorner,
                    loadIcon = loadIcon,
                    onAppClick = {},
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(top = top + 16.dp)
                )
            }
        }
        com.bisc.flauncher.ui.home.search.AppOverviewSearchButton(
            onClick = {},
            handedness = handedness,
            cornerRadiusPercent = buttonCorner,
            appearance = button
        )
        if (!hideStatus) StatusBarSketch(statusTop, ink)
    }
}
