package com.bisc.flauncher.ui.settings

import androidx.compose.material.icons.filled.Star
import com.bisc.flauncher.ui.home.dock.elementFill
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Icon
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.animation.core.animateFloat
import com.bisc.flauncher.ui.theme.designGlow
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.NavController
import com.bisc.flauncher.R
import com.bisc.flauncher.data.model.appearance
import com.bisc.flauncher.data.model.effectiveAppearance
import com.bisc.flauncher.data.model.ColorFill
import com.bisc.flauncher.data.model.ElementAppearance
import com.bisc.flauncher.ui.home.dock.resolveElementColors
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class PartLooksViewModel @Inject constructor(private val store: PartLookStore) : ViewModel() {
    private val _looks = MutableStateFlow<Map<ShapePart, ElementAppearance>>(emptyMap())
    val looks: StateFlow<Map<ShapePart, ElementAppearance>> = _looks.asStateFlow()
    private val _corners = MutableStateFlow<Map<ShapePart, Int>>(emptyMap())
    val corners: StateFlow<Map<ShapePart, Int>> = _corners.asStateFlow()
    private val _arrows = MutableStateFlow<Pair<com.bisc.flauncher.data.model.WidgetArrowStyle, Int>?>(null)
    /** The widget arrows' symbol and opacity. */
    val arrows: StateFlow<Pair<com.bisc.flauncher.data.model.WidgetArrowStyle, Int>?> = _arrows.asStateFlow()
    private val _allParts = MutableStateFlow<ElementAppearance?>(null)
    /** What "All parts" shows: the base look with its border and text color. */
    val allParts: StateFlow<ElementAppearance?> = _allParts.asStateFlow()

    init { reload() }

    /** Reads everything again, e.g. after a part was changed on its own page. */
    fun reload() {
        viewModelScope.launch {
            val looks = store.readLooks()
            _looks.value = looks
            _corners.value = store.readCorners()
            _arrows.value = store.readArrows()
            val (border, content) = store.readBase()
            _allParts.value = (store.readBaseLook() ?: looks.getValue(ShapePart.DOCK)).copy(borderColor = border, contentColor = content)
        }
    }

    /** One part from its own page: its look and corners, and for the widget arrows their symbol. */
    fun savePart(part: ShapePart, look: ElementAppearance, corner: Int, arrows: Pair<com.bisc.flauncher.data.model.WidgetArrowStyle, Int>?) {
        _looks.value = _looks.value + (part to look)
        _corners.value = _corners.value + (part to corner)
        if (arrows != null) _arrows.value = arrows
        store.save(mapOf(part to look), mapOf(part to corner), arrows = arrows)
    }
}

internal fun ShapePart.where() = when (this) {
    ShapePart.DOCK -> R.string.looks_where_dock
    ShapePart.PANEL -> R.string.looks_where_panel
    ShapePart.WIDGETS -> R.string.looks_where_widgets
    ShapePart.WIDGET_ARROWS -> R.string.looks_where_widget_arrows
    ShapePart.ELEMENT_BOXES -> R.string.looks_where_element_boxes
    ShapePart.FOLDERS -> R.string.looks_where_folders
    ShapePart.SEARCH_BAR -> R.string.looks_where_search_bar
    ShapePart.SEARCH_PANEL -> R.string.looks_where_search_panel
    ShapePart.SEARCH_BUTTON -> R.string.looks_where_search_button
    ShapePart.ALPHABET_RAIL -> R.string.looks_where_alphabet_rail
    ShapePart.HEADER_LETTERS -> R.string.looks_where_header_letters
    ShapePart.SEARCH_RESULTS -> R.string.looks_where_search_results
    ShapePart.CATEGORY_RAIL -> R.string.looks_where_category_rail
    ShapePart.RAIL_BUBBLES -> R.string.looks_where_rail_bubbles
    ShapePart.KEYBOARD_STRIP -> R.string.looks_where_keyboard_strip
    ShapePart.MENUS -> R.string.looks_where_menus
    ShapePart.CATEGORY_FIELD -> R.string.looks_where_category_field
    ShapePart.CATEGORY_CHIPS -> R.string.looks_where_category_chips
    ShapePart.CATEGORY_CARDS -> R.string.looks_where_category_cards
}

/** The widget arrows' symbol and how see-through they are, above them the real buttons as the
 *  weather widget pairs them: upright for the hours, wide for the days. */
@Composable
internal fun ColumnScope.ArrowsTab(
    style: DraftField<com.bisc.flauncher.data.model.WidgetArrowStyle>,
    alpha: DraftField<Int>,
    look: ElementAppearance?,
    corner: Int
) {
    val paging = com.bisc.flauncher.data.model.WidgetPaging(arrowStyle = style.value, alphaPercent = alpha.value, appearance = look, cornerRadiusPercent = corner)
    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        androidx.compose.foundation.layout.Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                com.bisc.flauncher.ui.home.widgets.PagingButton(false, 30.dp, 40.dp, paging, true, {})
                com.bisc.flauncher.ui.home.widgets.PagingButton(true, 30.dp, 40.dp, paging, true, {})
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                com.bisc.flauncher.ui.home.widgets.PagingButton(false, 44.dp, 26.dp, paging, true, {})
                com.bisc.flauncher.ui.home.widgets.PagingButton(true, 44.dp, 26.dp, paging, true, {})
            }
        }
    }
    SettingsPreferenceGroup(title = stringResource(R.string.settings_widget_paging_symbol), icon = Icons.Filled.Star) {
        SettingsChoiceRow(
            title = null,
            options = com.bisc.flauncher.data.model.WidgetArrowStyle.entries.map { s ->
                s to stringResource(
                    when (s) {
                        com.bisc.flauncher.data.model.WidgetArrowStyle.CHEVRON -> R.string.settings_widget_arrow_chevron
                        com.bisc.flauncher.data.model.WidgetArrowStyle.TRIANGLE -> R.string.settings_widget_arrow_triangle
                        com.bisc.flauncher.data.model.WidgetArrowStyle.ARROW -> R.string.settings_widget_arrow_arrow
                    }
                )
            },
            selected = style.value,
            onSelect = { style.value = it }
        )
    }
    SettingsPreferenceGroup {
        OpacitySlider(alpha.value / 100f, { alpha.value = kotlin.math.round(it * 100f).toInt() }, summary = stringResource(R.string.settings_widget_paging_opacity_info))
    }
}

