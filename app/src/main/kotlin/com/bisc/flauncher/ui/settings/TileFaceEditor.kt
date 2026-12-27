package com.bisc.flauncher.ui.settings

import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.FormatColorFill
import androidx.compose.material.icons.filled.RoundedCorner
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.ui.graphics.luminance
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bisc.flauncher.R
import com.bisc.flauncher.data.model.asBrush
import com.bisc.flauncher.data.model.ElementFillMode
import kotlin.math.roundToInt
import com.bisc.flauncher.data.model.IconPackIcon
import com.bisc.flauncher.data.model.TileFace
import com.bisc.flauncher.data.model.TileKind
import com.bisc.flauncher.data.model.TileSurface
import com.bisc.flauncher.ui.EqualGrid
import com.bisc.flauncher.ui.home.PackPicture
import com.bisc.flauncher.ui.home.PictogramCatalog
import com.bisc.flauncher.ui.home.TileContent
import com.bisc.flauncher.ui.home.TileFaceView
import com.bisc.flauncher.ui.home.inkOn

/** The first line of a part's own page: where what it sets is seen. */
@Composable
internal fun PartIntro(text: String) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 4.dp))
}

/**
 * Sets how a folder or a category looks as a tile, one decision after the other: what it shows,
 * the symbol (chosen on a page of its own), fill, border and corners, the symbol's color. Only what
 * applies to the choice so far is shown.
 */
@Composable
internal fun TileFaceEditor(
    face: TileFace,
    onChange: (TileFace) -> Unit,
    autoSurface: Color,
    letter: String,
    content: List<TileContent>,
    contentSummary: String,
    viewModel: SettingsViewModel,
    /** The kinds offered; a link or a place holds nothing, so "contents" is left out there. */
    kinds: List<TileKind> = TileKind.entries,
    /** The symbol when none is chosen, e.g. a globe for a link. */
    defaultSymbol: androidx.compose.ui.graphics.vector.ImageVector? = null,
    /** The basic settings' look of its kind; given, the look can follow it (a switch on top of it). */
    base: TileFace? = null
) {
    val onSurface = MaterialTheme.colorScheme.onSurface
    var choosingSymbol by remember { mutableStateOf(false) }
    val following = base != null && face.followsBase

    // 1. What the tile shows.
    SettingsPreferenceGroup(title = stringResource(R.string.tile_kind_title), icon = Icons.Filled.Dashboard) {
        val options = listOf(TileKind.CONTENT to R.string.tile_kind_content, TileKind.SYMBOL to R.string.tile_kind_symbol, TileKind.LETTER to R.string.tile_kind_letter)
            .filter { it.first in kinds }
        Box(modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainer).padding(12.dp)) {
            EqualGrid(count = options.size, columns = options.size) { index ->
                val (kind, label) = options[index]
                val picked = face.kind == kind
                val sample = face.copy(kind = kind, symbol = if (kind == TileKind.SYMBOL) face.symbol ?: (if (defaultSymbol != null) null else DEFAULT_SYMBOL) else face.symbol)
                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(18.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                        .border(if (picked) 2.dp else 0.dp, if (picked) MaterialTheme.colorScheme.primary else Color.Transparent, RoundedCornerShape(18.dp))
                        .clickable {
                            onChange(sample)
                            // A symbol is the next decision: go straight to choosing it the first time.
                            if (kind == TileKind.SYMBOL && face.kind != TileKind.SYMBOL && face.symbol == null && defaultSymbol == null) choosingSymbol = true
                        }
                        .padding(vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TileFaceView(sample.over(base), autoSurface, letter, modifier = Modifier.size(44.dp), around = onSurface, content = content, defaultSymbol = defaultSymbol)
                    Text(stringResource(label), style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center)
                }
            }
        }
        when (face.kind) {
            TileKind.CONTENT -> SettingsPreference(icon = null, title = contentSummary, onClick = null, trailing = null)
            // 2. Which symbol: one line here, the choosing on a page of its own.
            TileKind.SYMBOL -> {
                val packs by viewModel.iconPacks.collectAsState()
                val pack = face.packIcon
                SettingsPreference(
                    icon = null,
                    leading = {
                        Box(modifier = Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).background(MaterialTheme.colorScheme.surfaceContainerHighest), contentAlignment = Alignment.Center) {
                            if (pack != null) PackPicture(pack, 30.dp)
                            else Icon(PictogramCatalog.iconFor(face.symbol) ?: defaultSymbol ?: Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(22.dp))
                        }
                    },
                    title = stringResource(R.string.tile_symbol_choose),
                    summary = if (pack != null) stringResource(R.string.tile_symbol_from_pack, packs.find { it.packageName == pack.first }?.label ?: pack.first)
                    else stringResource(R.string.tile_symbol_from_catalog),
                    onClick = { choosingSymbol = true }
                )
            }
            TileKind.LETTER -> Unit
        }
    }

    // 3. How it looks, in the same words, order and controls as every other element.
    val fromPack = face.kind == TileKind.SYMBOL && face.packIcon != null
    // The values that apply are always shown; a change gives this one its own look, Reset brings back the basic settings'.
    if (base != null) {
        SettingsPreferenceGroup(title = stringResource(R.string.tile_look_title), icon = Icons.Filled.Palette) {
            Row(
                modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainer).padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    stringResource(if (following) R.string.tile_look_like_basics_on else R.string.tile_look_like_basics_off),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                if (!following) AutoResetChip(
                    onClick = { onChange(face.withLookOf(TileFace()).copy(ownLook = false)) },
                    label = stringResource(R.string.reset)
                )
            }
        }
    }
    SurfaceLookSection(
        face = face.over(base),
        onChange = { onChange(if (base != null) it.copy(ownLook = true) else it) },
        autoSurface = autoSurface,
        inkLabel = when {
            face.kind == TileKind.LETTER -> stringResource(R.string.settings_element_text_color_label)
            face.kind == TileKind.SYMBOL && !fromPack -> stringResource(R.string.tile_symbol_color)
            else -> null
        },
        cornersFollowApps = true,
        fillInfo = if (fromPack) stringResource(R.string.tile_pack_own) else null
    )

    if (choosingSymbol) {
        SymbolPickerDialog(face = face, onPick = { onChange(it); choosingSymbol = false }, onDismiss = { choosingSymbol = false }, viewModel = viewModel)
    }
}

private const val DEFAULT_SYMBOL = "star"

internal fun baseLookKey(kind: String) = "base_look:$kind"

/** A kind's basic tile look as a draft in [stack]; every tile of that kind shows it while the page is open. */
@Composable
internal fun rememberBaseLook(kind: String, stack: StackDraft, viewModel: SettingsViewModel): DraftField<String?> {
    val slot = com.bisc.flauncher.data.model.TileLooks.byName.getValue(kind)
    val field = stack.field(baseLookKey(kind), slot.saved?.toJson()) { viewModel.setTileLook(kind, TileFace.fromJson(it)) }
    val face = TileFace.fromJson(field.value)
    androidx.compose.runtime.SideEffect { slot.showPreview(face) }
    androidx.compose.runtime.DisposableEffect(slot) { onDispose { slot.endPreview() } }
    return field
}

/** The basic settings' look of a kind's tiles: fill, border, corners, for all without their own. */
@Composable
internal fun BaseTileLookSection(field: DraftField<String?>, autoSurface: Color) {
    val face = TileFace.fromJson(field.value) ?: TileFace()
    PartIntro(stringResource(R.string.tile_base_look_info))
    SurfaceLookSection(
        face = face,
        onChange = { f -> field.value = f.takeUnless { it.lookIsDefault }?.toJson() },
        autoSurface = autoSurface,
        inkLabel = stringResource(R.string.tile_base_ink),
        cornersFollowApps = true
    )
}

/**
 * Fill, opacity, border and corners of a tile or a label, in the same words, order and controls as
 * the look of every other element: Fill (None or Color, then the color of what is on it), Opacity,
 * Border (switch, thickness, border color), Corner rounding.
 */
@Composable
internal fun SurfaceLookSection(
    face: TileFace,
    onChange: (TileFace) -> Unit,
    autoSurface: Color,
    /** "Symbol color" or "Text color"; null = nothing to color (a picture from an icon pack). */
    inkLabel: String?,
    /** True: the corners can follow the app icons around it, as tiles do; false: always its own,
     *  [defaultCorner] until set. */
    cornersFollowApps: Boolean,
    defaultCorner: Int = 100,
    fillInfo: String? = null
) {
    val onSurface = MaterialTheme.colorScheme.onSurface
    var editingFill by remember { mutableStateOf(false) }
    // Tiles from before the border had its own switch keep theirs through every change.
    val set = { f: TileFace -> onChange(if (f.border == null) f.copy(border = face.hasBorder) else f) }

    SettingsPreferenceGroup(title = stringResource(R.string.settings_element_fill_label), icon = Icons.Filled.FormatColorFill, info = fillInfo) {
        // Like every element's fill, with "Automatic" between: the category's or the accent color.
        FillChoiceRow(stringResource(R.string.element_fill_mode_none), null, !face.hasFill) { set(face.copy(surface = TileSurface.NONE)) }
        FillChoiceRow(stringResource(R.string.settings_element_color_auto_hint), androidx.compose.ui.graphics.SolidColor(autoSurface), face.surface == TileSurface.AUTO) {
            set(face.copy(surface = TileSurface.AUTO))
        }
        FillChoiceRow(
            stringResource(R.string.element_fill_mode_color),
            face.colorFill(autoSurface.toArgb()).asBrush(),
            face.surface == TileSurface.COLOR
        ) {
            if (face.surface != TileSurface.COLOR) set(face.withFill(face.colorFill(autoSurface.toArgb())))
            editingFill = true
        }
        if (inkLabel != null) {
            AutomaticColorPicker(
                withAlpha = true,
                title = inkLabel,
                custom = face.symbolColor,
                automaticSeed = face.copy(symbolColor = null).inkOn(autoSurface, onSurface).toArgb(),
                onChange = { set(face.copy(symbolColor = it)) },
                ownGroup = false
            )
        }
    }
    BorderSection(
        enabled = face.hasBorder,
        onEnabled = { on -> onChange(face.copy(border = on, surface = if (face.surface == TileSurface.OUTLINE) TileSurface.NONE else face.surface)) },
        width = face.borderWidth ?: 1.5f,
        onWidth = { onChange(face.copy(borderWidth = it, border = true)) },
        color = face.borderColor ?: onSurface.copy(alpha = 0.6f).toArgb(),
        onColor = { onChange(face.copy(borderColor = it, border = true)) },
        onResetColor = if (face.borderColor != null) ({ onChange(face.copy(borderColor = null, border = true)) }) else null,
        colorSummary = if (face.borderColor == null) stringResource(R.string.settings_element_color_auto_hint) else null
    )
    if (editingFill) {
        // The same panel as every element's fill: one color or a gradient, and how see-through.
        val start = remember { face }
        val latest = androidx.compose.runtime.rememberUpdatedState(face)
        val cancel = { set(start); editingFill = false }
        ColorPanelPlacement(onDismiss = cancel) { inDialog ->
            ColorPanel(
                title = stringResource(R.string.settings_background_source_color),
                fill = start.colorFill(autoSurface.toArgb()),
                alpha = start.surfaceAlpha ?: 1f,
                gradient = true,
                inDialog = inDialog,
                onChange = { fill, a -> set(latest.value.withFill(fill).copy(surfaceAlpha = a.takeIf { it < 1f })) },
                onDone = { editingFill = false },
                onCancel = cancel
            )
        }
    }
    SettingsPreferenceGroup(title = stringResource(R.string.looks_tab_corners), icon = Icons.Filled.RoundedCorner) {
        val own = face.ownCornerPercent
        if (cornersFollowApps) {
            val setFollow = { follow: Boolean -> set(face.copy(corners = null, cornerPercent = if (follow) null else own ?: 56)) }
            DraftSwitchRow(stringResource(R.string.tile_corners_like_apps), own == null, { setFollow(it) }, summary = stringResource(R.string.tile_corners_like_apps_summary))
        }
        if (own != null || !cornersFollowApps) {
            CornerPercentPicker(percent = own ?: defaultCorner, onChange = { set(face.copy(corners = null, cornerPercent = it)) })
        }
    }
}

/** Chooses the symbol on a page of its own: the catalog or an installed icon pack, a search, and
 *  every symbol in a grid that fills the page. */
@Composable
private fun SymbolPickerDialog(face: TileFace, onPick: (TileFace) -> Unit, onDismiss: () -> Unit, viewModel: SettingsViewModel) {
    val packs by viewModel.iconPacks.collectAsState()
    var fromPack by remember { mutableStateOf(face.packIcon != null) }
    var chosenPack by remember { mutableStateOf<String?>(null) }
    // A pack that was uninstalled meanwhile has nothing to show: then an installed one.
    val installed = packs.map { it.packageName }
    val pack = chosenPack?.takeIf { it in installed } ?: face.packIcon?.first?.takeIf { it in installed } ?: installed.firstOrNull()
    var query by remember { mutableStateOf("") }
    var packIcons by remember(pack) { mutableStateOf<List<IconPackIcon>?>(null) }
    LaunchedEffect(pack, fromPack) { if (fromPack) packIcons = pack?.let { viewModel.availableIconPackIcons(it) } }
    val accent = MaterialTheme.colorScheme.primary
    val onSurface = MaterialTheme.colorScheme.onSurface

    SettingsFixedDialog(title = stringResource(R.string.tile_symbol_choose), onDismiss = onDismiss) {
        Column(modifier = Modifier.fillMaxWidth().padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = !fromPack, onClick = { fromPack = false }, label = { Text(stringResource(R.string.tile_source_catalog)) })
                // With one pack installed, its own name.
                FilterChip(selected = fromPack, onClick = { fromPack = true }, enabled = packs.isNotEmpty(), label = { Text(packs.singleOrNull()?.label ?: stringResource(R.string.tile_source_pack), maxLines = 1) })
            }
            if (packs.isEmpty()) {
                Text(stringResource(R.string.tile_no_pack), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (fromPack && packs.size > 1) {
                Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    packs.forEach { info -> FilterChip(selected = info.packageName == pack, onClick = { chosenPack = info.packageName }, label = { Text(info.label) }) }
                }
            }
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text(stringResource(R.string.tile_search)) },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                shape = SettingsTextFieldShape,
                modifier = Modifier.fillMaxWidth()
            )
        }
        val q = query.trim().lowercase()
        Box(modifier = Modifier.weight(1f).fillMaxWidth().padding(top = 12.dp)) {
            if (!fromPack) {
                val icons = PictogramCatalog.icons.entries.filter { q.isEmpty() || q in it.key }
                if (icons.isEmpty()) Text(stringResource(R.string.tile_nothing_found), style = MaterialTheme.typography.bodyMedium)
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(60.dp),
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    items(icons, key = { it.key }) { (key, icon) ->
                        val picked = face.symbol == key
                        Box(
                            modifier = Modifier
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (picked) accent else MaterialTheme.colorScheme.surfaceContainerHighest)
                                .clickable {
                                    // Back from a picture with its own background: a surface again.
                                    onPick(face.copy(kind = TileKind.SYMBOL, symbol = key, surface = if (face.packIcon != null && face.surface == TileSurface.NONE) TileSurface.AUTO else face.surface))
                                },
                            contentAlignment = Alignment.Center
                        ) { Icon(icon, contentDescription = key, tint = if (picked) MaterialTheme.colorScheme.onPrimary else onSurface, modifier = Modifier.size(26.dp)) }
                    }
                }
            } else {
                val all = packIcons
                val currentPack = pack
                when {
                    all == null || currentPack == null -> Text(stringResource(R.string.settings_folder_icon_pack_loading), style = MaterialTheme.typography.bodyMedium)
                    else -> {
                        val matches = if (q.isEmpty()) all else all.filter { q in it.searchText }
                        if (matches.isEmpty()) Text(stringResource(R.string.tile_nothing_found), style = MaterialTheme.typography.bodyMedium)
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(64.dp),
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(bottom = 16.dp)
                        ) {
                            items(matches, key = { it.drawable }) { icon ->
                                val picked = face.packIcon == (currentPack to icon.drawable)
                                Box(
                                    modifier = Modifier
                                        .aspectRatio(1f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .border(if (picked) 2.dp else 0.dp, if (picked) accent else Color.Transparent, RoundedCornerShape(14.dp))
                                        // A picture brings its own background: none behind it unless asked for.
                                        .clickable { onPick(face.copy(kind = TileKind.SYMBOL, symbol = TileFace.packSymbol(currentPack, icon.drawable), surface = TileSurface.NONE, border = false)) },
                                    contentAlignment = Alignment.Center
                                ) { PackPicture(currentPack to icon.drawable, 48.dp, icon.drawable) }
                            }
                        }
                    }
                }
            }
        }
    }
}
