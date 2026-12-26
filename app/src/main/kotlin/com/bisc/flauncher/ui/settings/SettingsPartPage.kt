package com.bisc.flauncher.ui.settings

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.bisc.flauncher.R
import com.bisc.flauncher.data.model.ElementAppearance

/**
 * The page of a part that lives nowhere else to be set, like the menus or the widget arrows: its
 * look and corners (and for the arrows their symbol) with the small screen it is on above.
 */
@Composable
fun SettingsPartPageScreen(
    part: ShapePart,
    navController: NavController,
    onBack: () -> Unit,
    viewModel: PartLooksViewModel = hiltViewModel(),
    home: com.bisc.flauncher.ui.home.HomeViewModel = hiltViewModel()
) {
    val stack: StackDraft = viewModel()
    val savedLooks by viewModel.looks.collectAsState()
    val savedCorners by viewModel.corners.collectAsState()
    val savedArrows by viewModel.arrows.collectAsState()
    if (savedLooks.isEmpty() || savedCorners.isEmpty()) return
    val arrows = savedArrows ?: return
    val look = stack.field("look", savedLooks.getValue(part)) {}
    val corner = stack.field("corner", savedCorners.getValue(part)) {}
    val arrowStyle = stack.field("arrow_style", arrows.first) {}
    val arrowAlpha = stack.field("arrow_alpha", arrows.second) {}
    stack.saveTogether("part") {
        viewModel.savePart(part, look.value, corner.value, (arrowStyle.value to arrowAlpha.value).takeIf { part == ShapePart.WIDGET_ARROWS })
    }
    val element = StackElement(
        id = "part", number = 1,
        title = stringResource(part.label()),
        summary = stringResource(part.where()),
        draftKeys = listOf(look.key, corner.key, arrowStyle.key, arrowAlpha.key)
    ) {
        PartIntro(stringResource(part.where()))
        if (part == ShapePart.WIDGET_ARROWS) StackTabs(listOf(
            StackTab(stringResource(R.string.icons_tab_look), TabIcons.Look) { ElementAppearanceSection(look.value, { look.value = it }, corner = corner.value, onCornerChange = { corner.value = it }, effectTarget = part.effectTarget()) },
            StackTab(stringResource(R.string.looks_tab_symbol), TabIcons.Symbol) { ArrowsTab(arrowStyle, arrowAlpha, look.value, corner.value) }
        ))
        else ElementAppearanceSection(look.value, { look.value = it }, corner = corner.value, onCornerChange = { corner.value = it }, effectTarget = part.effectTarget())
    }

    val pages by home.pages.collectAsState()
    val homeId = pages.find { it.isHome }?.id ?: -1L
    val global by home.globalBackground.collectAsState()
    val background by androidx.compose.runtime.remember(homeId) { home.pageBackgroundConfig(homeId) }.collectAsState(initial = global)
    SettingsCardStackScreen(
        collection = true,
        title = stringResource(part.label()),
        navController = navController,
        onBack = onBack,
        draft = stack,
        elements = listOf(element),
        startElement = "part",
        zoomable = false
    ) { _, _ ->
        BoxWithConstraints(Modifier.fillMaxSize()) {
            com.bisc.flauncher.ui.home.dock.BackgroundFill(stack.shownBackground(background), Modifier.fillMaxSize())
            val mockWidth = 130.dp
            val scale = minOf(maxWidth / mockWidth, maxHeight / (mockWidth * 2)) * 0.9f
            val looks: Map<ShapePart, ElementAppearance> = savedLooks + (part to look.value)
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Box(Modifier.graphicsLayer { scaleX = scale; scaleY = scale }) {
                    MockScreen(part.screen(), savedCorners + (part to corner.value), part, mockWidth, looks, framed = false)
                }
            }
        }
    }
}
