package com.bisc.flauncher.ui.home.widgets

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.bisc.flauncher.R
import com.bisc.flauncher.data.model.CategoryWidgetConfig
import com.bisc.flauncher.data.model.CategoryChipStyle
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.graphicsLayer
import com.bisc.flauncher.data.model.ElementAppearance
import com.bisc.flauncher.data.model.PageRow
import com.bisc.flauncher.data.model.ResolvedCategory
import com.bisc.flauncher.data.model.appearance
import com.bisc.flauncher.ui.home.CategoryChip
import com.bisc.flauncher.ui.home.CategoryMemberGrid
import com.bisc.flauncher.ui.home.HomeViewModel
import com.bisc.flauncher.ui.home.LauncherCategories
import com.bisc.flauncher.ui.home.categoryColor
import com.bisc.flauncher.ui.home.categoryColumns
import com.bisc.flauncher.ui.home.categoryIcon
import com.bisc.flauncher.ui.home.inkOn
import kotlinx.coroutines.launch

/** A widget's choice while it is edited and not yet saved; the widget preview shows it. */
val LocalCategoryWidgetDraft = androidx.compose.runtime.compositionLocalOf<CategoryWidgetConfig?> { null }

/** The categories a widget shows, in its own order; all of them when it names none. */
internal fun widgetCategories(config: CategoryWidgetConfig, all: List<ResolvedCategory>): List<ResolvedCategory> =
    if (config.ids.isEmpty()) all else config.ids.mapNotNull { id -> all.find { it.category.id == id } }

/**
 * Categories as a widget: the apps of one category in a grid that scrolls up and down, and under it
 * a row of chips to switch to another. The chips scroll sideways; when they do not all fit, an arrow
 * folds them out into several lines.
 */
@Composable
fun CategoryWidget(
    row: PageRow,
    horizontalMargin: Dp = 0.dp,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val all by viewModel.resolvedCategories.collectAsState()
    val configs by viewModel.categoryWidgetConfigs.collectAsState()
    val key = CategoryWidgetConfig.keyFor(row)
    val config = LocalCategoryWidgetDraft.current ?: configs[key] ?: CategoryWidgetConfig()
    val shown = widgetCategories(config, all)
    val appearance = row.appearance()
    val ink = com.bisc.flauncher.ui.home.dock.resolveElementColors(appearance).contentColor

    WidgetCard(appearance = appearance, cornerRadiusPercent = row.cornerRadiusPercent, horizontalMargin = horizontalMargin, contentPadding = 10.dp) {
        if (shown.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().clickable { LauncherCategories.open(LauncherCategories.ALL) }, contentAlignment = Alignment.Center) {
                Text(stringResource(R.string.widget_categories_empty), color = ink, textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyMedium)
            }
            return@WidgetCard
        }
        var selectedId by androidx.compose.runtime.saveable.rememberSaveable(key) { mutableStateOf<Long?>(null) }
        // A category gone meanwhile: the first one instead.
        val current = shown.find { it.category.id == selectedId } ?: shown.first()
        androidx.compose.animation.AnimatedContent(
            targetState = current,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentKey = { it.category.id },
            transitionSpec = { androidx.compose.animation.fadeIn() togetherWith androidx.compose.animation.fadeOut() },
            label = "categoryWidget"
        ) { r ->
            MembersArea(r, ink, Modifier.fillMaxSize(), viewModel)
        }
        if (shown.size > 1) {
            CategoryChipRow(shown, current.category.id, config.chipStyle, ink, onSelect = { selectedId = it })
        }
    }
}

/** The members of one category in a grid as wide as the widget; more than fit can be scrolled. */
@Composable
private fun MembersArea(r: ResolvedCategory, ink: androidx.compose.ui.graphics.Color, modifier: Modifier, viewModel: HomeViewModel) {
    BoxWithConstraints(modifier = modifier) {
        val columns = categoryColumns(maxWidth)
        if (r.members.isEmpty()) {
            Text(stringResource(R.string.categories_nothing), color = ink, style = MaterialTheme.typography.bodySmall, modifier = Modifier.align(Alignment.Center))
        } else {
            Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                CategoryMemberGrid(r.members, columns, ink, viewModel = viewModel)
            }
        }
    }
}

/** The chips under the grid, one per category, the shown one filled with its color. */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun CategoryChipRow(
    shown: List<ResolvedCategory>,
    selectedId: Long,
    style: CategoryChipStyle,
    ink: androidx.compose.ui.graphics.Color,
    onSelect: (Long) -> Unit
) {
    var expanded by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    val look = ElementAppearance(fillMode = com.bisc.flauncher.data.model.ElementFillMode.NONE, borderEnabled = true, contentColor = ink.toArgb())
    val scroll = rememberScrollState()
    @Composable
    fun Chip(r: ResolvedCategory) {
        CategoryChip(
            category = r.category,
            selected = r.category.id == selectedId,
            look = look,
            onClick = { onSelect(r.category.id) },
            showSymbol = style != CategoryChipStyle.NAME,
            showName = style != CategoryChipStyle.SYMBOL
        )
    }
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        verticalAlignment = if (expanded) Alignment.Bottom else Alignment.CenterVertically
    ) {
        if (expanded) {
            androidx.compose.foundation.layout.FlowRow(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) { shown.forEach { Chip(it) } }
        } else {
            Row(
                modifier = Modifier.weight(1f).horizontalScroll(scroll),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) { shown.forEach { Chip(it) } }
        }
        if (expanded || scroll.canScrollForward || scroll.canScrollBackward) {
            val turn by androidx.compose.animation.core.animateFloatAsState(if (expanded) 180f else 0f, label = "chipsArrow")
            androidx.compose.material3.IconButton(onClick = { expanded = !expanded }, modifier = Modifier.size(36.dp)) {
                Icon(
                    androidx.compose.material.icons.Icons.Filled.ArrowDropDown,
                    contentDescription = stringResource(if (expanded) R.string.widget_categories_chips_less else R.string.widget_categories_chips_more),
                    tint = ink,
                    modifier = Modifier.graphicsLayer { rotationZ = turn }
                )
            }
        }
    }
}
