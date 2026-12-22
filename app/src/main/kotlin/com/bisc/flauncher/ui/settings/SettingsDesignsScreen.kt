package com.bisc.flauncher.ui.settings

import com.bisc.flauncher.ui.theme.depthEffect

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Inventory2
import com.bisc.flauncher.ui.home.dock.elementFill
import androidx.compose.foundation.verticalScroll

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.NavController
import com.bisc.flauncher.R
import com.bisc.flauncher.data.design.Design
import com.bisc.flauncher.data.design.DesignRepository
import com.bisc.flauncher.data.model.ElementAppearance
import com.bisc.flauncher.data.settings.SettingsRepository
import com.bisc.flauncher.ui.home.dock.resolveElementColors
import com.bisc.flauncher.ui.theme.DesignBackgroundEffects
import com.bisc.flauncher.ui.theme.LocalDesignEffects
import com.bisc.flauncher.ui.theme.designGlow
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject

@HiltViewModel
class DesignsViewModel @Inject constructor(
    private val repository: DesignRepository,
    private val settingsRepository: SettingsRepository
) : ViewModel() {
    val designs: StateFlow<List<Design>> = repository.designs
    val activeId: StateFlow<String?> = settingsRepository.activeDesignId.stateIn(viewModelScope, SharingStarted.Eagerly, null)
    val effects: StateFlow<com.bisc.flauncher.data.design.DesignEffects?> =
        settingsRepository.designEffects.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    fun setEffectMotion(motion: com.bisc.flauncher.data.design.EffectMotion) = viewModelScope.launch {
        effects.value?.let { settingsRepository.setDesignEffects(it.copy(motion = motion)) }
    }

    init { viewModelScope.launch { repository.refresh() } }

    fun import(uri: Uri, onDone: (String?) -> Unit) = viewModelScope.launch { onDone(repository.import(uri)) }
    fun apply(design: Design, keepAccent: Boolean = false, take: Set<com.bisc.flauncher.data.design.DesignPart> = com.bisc.flauncher.data.design.DesignPart.entries.toSet()) = viewModelScope.launch { repository.apply(design, keepAccent = keepAccent, take = take) }
    val accent: StateFlow<Int> = settingsRepository.accentColor.stateIn(viewModelScope, SharingStarted.Eagerly, com.bisc.flauncher.ui.theme.DEFAULT_ACCENT_COLOR)
    fun restoreMine() = viewModelScope.launch { repository.restoreMine() }
    fun delete(design: Design) = viewModelScope.launch { repository.delete(design) }
    fun export(uri: Uri, name: String, onDone: () -> Unit) = viewModelScope.launch { repository.exportCurrent(uri, name); onDone() }
}

/** Designs: the ones that come with the app plus any added from a file - preview, apply, go back to
 *  your own look, or save your look as a design. Backgrounds come from wallpaper packs, not from designs. */
@Composable
fun SettingsDesignsScreen(navController: NavController, onBack: () -> Unit, viewModel: DesignsViewModel = hiltViewModel()) {
    val context = LocalContext.current
    val designs by viewModel.designs.collectAsState()
    val activeId by viewModel.activeId.collectAsState()
    val effects by viewModel.effects.collectAsState()
    var previewing by remember { mutableStateOf<Design?>(null) }
    var removing by remember { mutableStateOf<Design?>(null) }
    val german = LocalConfiguration.current.locales.get(0).language == "de"

    val importDone: (String?) -> Unit = { name ->
        Toast.makeText(
            context,
            if (name != null) context.getString(R.string.designs_import_done, name) else context.getString(R.string.designs_import_failed),
            Toast.LENGTH_LONG
        ).show()
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) viewModel.import(uri, importDone)
    }
    // A design opened with the launcher from outside: installed, then shown to apply.
    val incoming by com.bisc.flauncher.util.IncomingExtension.pending.collectAsState()
    var showWhenInstalled by remember { mutableStateOf<String?>(null) }
    // Says where it came from while the preview of something handed in from outside is open.
    var previewFromOutside by remember { mutableStateOf(false) }
    androidx.compose.runtime.LaunchedEffect(incoming) {
        val handed = incoming?.takeIf { it.kind == com.bisc.flauncher.util.IncomingExtension.Kind.DESIGN } ?: return@LaunchedEffect
        viewModel.import(handed.uri) { name -> importDone(name); showWhenInstalled = name }
        com.bisc.flauncher.util.IncomingExtension.pending.value = null
    }
    androidx.compose.runtime.LaunchedEffect(designs, showWhenInstalled) {
        val name = showWhenInstalled ?: return@LaunchedEffect
        designs.firstOrNull { !it.bundled && it.name == name }?.let { previewing = it; previewFromOutside = true; showWhenInstalled = null }
    }
    val exportName = stringResource(R.string.designs_export_default_name)
    var confirmingDesignExport by remember { mutableStateOf(false) }
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        if (uri != null) viewModel.export(uri, exportName) {
            Toast.makeText(context, R.string.designs_export_done, Toast.LENGTH_LONG).show()
        }
    }

    SettingsSubScreen(title = stringResource(R.string.designs_title), navController = navController, onBack = onBack) {
        Text(
            stringResource(R.string.designs_intro),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
        // Like the backgrounds: find, add, and the installed ones on a guide line, in one group.
        SettingsPreferenceGroup(title = stringResource(R.string.designs_title), icon = Icons.Filled.Brush) {
            SettingsPreference(
                icon = null,
                title = stringResource(R.string.designs_find),
                summary = stringResource(R.string.packs_find_summary),
                onClick = { openExtensionsPage(context, "#designs") },
                trailing = { androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null) }
            )
            SettingsPreference(
                icon = null,
                title = stringResource(R.string.designs_add),
                summary = stringResource(R.string.designs_add_summary),
                onClick = { importLauncher.launch(arrayOf("*/*")) },
                trailing = null
            )
            SettingsPreference(icon = Icons.Filled.Inventory2, title = stringResource(R.string.designs_installed), onClick = null, trailing = null)
            androidx.compose.foundation.layout.Column {
                TreeBranchBody {
                designs.forEach { design -> item(28.dp) {
                    SettingsPreference(
                        icon = null,
                        title = design.displayName(german),
                        summary = listOfNotNull(
                            if (design.bundled) stringResource(R.string.designs_bundled) else design.author.takeIf { it.isNotBlank() },
                            design.version.takeIf { it.isNotBlank() }?.let { "v$it" },
                            if (design.id == activeId) stringResource(R.string.designs_active) else null
                        ).joinToString(" · "),
                        onClick = { previewFromOutside = false; previewing = design },
                        trailing = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                DesignSwatch(design)
                                if (design.bundled) Box(Modifier.size(48.dp)) else androidx.compose.material3.IconButton(onClick = { removing = design }) {
                                    androidx.compose.material3.Icon(
                                        androidx.compose.material.icons.Icons.Filled.Delete,
                                        contentDescription = stringResource(R.string.designs_remove),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    )
                } }
                }
            }
            // How the active design's glow moves: right under the designs.
            val activeEffects = effects
            if (activeEffects != null && activeEffects.glowBorder) {
                SettingsChoiceRow(
                    title = stringResource(R.string.designs_effect_motion),
                    options = listOf(
                        com.bisc.flauncher.data.design.EffectMotion.STILL to stringResource(R.string.designs_effect_still),
                        com.bisc.flauncher.data.design.EffectMotion.ONCE to stringResource(R.string.look_effect_motion_once),
                        com.bisc.flauncher.data.design.EffectMotion.SLOW to stringResource(R.string.look_effect_motion_slow)
                    ),
                    selected = activeEffects.motion,
                    onSelect = viewModel::setEffectMotion,
                    info = stringResource(R.string.designs_effect_slow_summary),
                    below = true
                )
            }
        }
        // Your own look: back to it, or kept as a design.
        SettingsPreferenceGroup(title = stringResource(R.string.designs_own_group), icon = Icons.Filled.Person) {
            if (activeId != null) {
                SettingsPreference(
                    icon = null,
                    title = stringResource(R.string.designs_restore),
                    summary = stringResource(R.string.designs_restore_summary),
                    onClick = viewModel::restoreMine,
                    trailing = null
                )
            }
            SettingsPreference(
                icon = null,
                title = stringResource(R.string.designs_export),
                summary = stringResource(R.string.designs_export_summary),
                onClick = { confirmingDesignExport = true },
                trailing = null
            )
        }
    }

    if (confirmingDesignExport) {
        AlertDialog(
            onDismissRequest = { confirmingDesignExport = false },
            title = { Text(stringResource(R.string.designs_export)) },
            text = { Text(stringResource(R.string.designs_export_info)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmingDesignExport = false
                    exportLauncher.launch("freiraum-design.freiraum-design")
                }) { Text(stringResource(R.string.settings_backup_export_confirm)) }
            },
            dismissButton = { TextButton(onClick = { confirmingDesignExport = false }) { Text(stringResource(R.string.widget_notes_cancel)) } }
        )
    }

    removing?.let { design ->
        AlertDialog(
            onDismissRequest = { removing = null },
            title = { Text(stringResource(R.string.designs_remove_title, design.displayName(german))) },
            text = {
                Text(stringResource(if (design.id == activeId) R.string.designs_remove_active_text else R.string.designs_remove_text))
            },
            confirmButton = {
                TextButton(onClick = { viewModel.delete(design); removing = null }) {
                    Text(stringResource(R.string.designs_remove), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { removing = null }) { Text(stringResource(R.string.widget_notes_cancel)) } }
        )
    }

    previewing?.let { design ->
        val ownAccent by viewModel.accent.collectAsState()
        // A design with an accent of its own asks first; the user's accent stays unless chosen.
        var take by remember(design.id) { mutableStateOf(com.bisc.flauncher.data.design.DesignPart.entries.toSet()) }
        val asks = design.accent != null && design.accent != ownAccent && com.bisc.flauncher.data.design.DesignPart.COLORS in take
        var takeAccent by remember(design.id) { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { previewing = null },
            title = { Text(design.displayName(german)) },
            text = {
                Column(Modifier.verticalScroll(androidx.compose.foundation.rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    DesignPreview(design, Modifier.fillMaxWidth(0.6f))
                    DesignPartChoices(take) { take = it }
                    if (asks) Row(
                        modifier = Modifier.fillMaxWidth().clickable { takeAccent = !takeAccent },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(stringResource(R.string.designs_take_accent), style = MaterialTheme.typography.bodyMedium)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
                                // Yours, then the design's.
                                listOf(ownAccent, design.accent ?: ownAccent).forEach { c ->
                                    androidx.compose.foundation.layout.Box(Modifier.size(18.dp).clip(androidx.compose.foundation.shape.CircleShape).background(androidx.compose.ui.graphics.Color(c)))
                                }
                            }
                        }
                        androidx.compose.material3.Switch(checked = takeAccent, onCheckedChange = { takeAccent = it })
                    }
                    if (previewFromOutside) Text(
                        stringResource(R.string.extensions_from_outside_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                TextButton(enabled = take.isNotEmpty(), onClick = { viewModel.apply(design, keepAccent = asks && !takeAccent, take = take); previewing = null }) {
                    Text(stringResource(R.string.designs_apply))
                }
            },
            dismissButton = { TextButton(onClick = { previewing = null }) { Text(stringResource(R.string.widget_notes_cancel)) } }
        )
    }
}


/** What of a design to take over: colors, shapes, effects, each on its own. */
@Composable
internal fun DesignPartChoices(take: Set<com.bisc.flauncher.data.design.DesignPart>, onChange: (Set<com.bisc.flauncher.data.design.DesignPart>) -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.design_take_title), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.secondary)
        com.bisc.flauncher.data.design.DesignPart.entries.forEach { part ->
            val on = part in take
            Row(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { onChange(if (on) take - part else take + part) }.padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                androidx.compose.material3.Checkbox(checked = on, onCheckedChange = { onChange(if (it) take + part else take - part) })
                Column(Modifier.weight(1f)) {
                    Text(
                        stringResource(when (part) {
                            com.bisc.flauncher.data.design.DesignPart.COLORS -> R.string.design_take_colors
                            com.bisc.flauncher.data.design.DesignPart.SHAPES -> R.string.design_take_shapes
                            com.bisc.flauncher.data.design.DesignPart.EFFECTS -> R.string.design_take_effects
                        }),
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        stringResource(when (part) {
                            com.bisc.flauncher.data.design.DesignPart.COLORS -> R.string.design_take_colors_summary
                            com.bisc.flauncher.data.design.DesignPart.SHAPES -> R.string.design_take_shapes_summary
                            com.bisc.flauncher.data.design.DesignPart.EFFECTS -> R.string.design_take_effects_summary
                        }),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

/** The design's accent and dock color as two small dots. */
@Composable
private fun DesignSwatch(design: Design) {
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        listOfNotNull(design.accent, design.dock?.fill?.color, design.box?.fill?.color).take(3).forEach {
            Box(modifier = Modifier.size(16.dp).clip(CircleShape).background(Color(it)).border(1.dp, MaterialTheme.colorScheme.outline, CircleShape))
        }
    }
}

/** The home screen in small on the plain background of the design's mode, with its effects, a
 *  search field, a widget card and the Dock - drawn with the same code as the real ones. */
@Composable
internal fun DesignPreview(design: Design, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(20.dp)
    val dark = design.theme == com.bisc.flauncher.ui.theme.ThemePreference.DARK
    // The page in the design's own color, if it brings one.
    val page = design.pageColor ?: com.bisc.flauncher.ui.theme.backgroundColorFor(dark)
    CompositionLocalProvider(LocalDesignEffects provides design.effects, com.bisc.flauncher.ui.home.LocalSurfaceIsDark provides dark) {
        Box(
            modifier = modifier
                .aspectRatio(0.5f)
                .clip(shape)
                .background(Color(page))
                .border(2.dp, MaterialTheme.colorScheme.outline, shape)
        ) {
            DesignBackgroundEffects(Modifier.fillMaxSize())
            Column(modifier = Modifier.fillMaxSize().padding(10.dp), verticalArrangement = Arrangement.SpaceBetween) {
                MiniSurface(design.elements["search_field"] ?: design.box, RoundedCornerShape(50), "search", Modifier.fillMaxWidth().height(18.dp))
                MiniSurface(design.box, RoundedCornerShape(12.dp), "widgets", Modifier.fillMaxWidth().height(60.dp))
                MiniSurface(design.dock ?: design.box, RoundedCornerShape(14.dp), "dock", Modifier.fillMaxWidth().height(34.dp)) {
                    // The icons as the design draws them: its shape, its one-color surface, its 3D.
                    val icons = design.icons
                    val iconShape = if (icons?.shape == com.bisc.flauncher.data.settings.IconShape.CIRCLE) androidx.compose.foundation.shape.CircleShape else RoundedCornerShape(4.dp)
                    val iconColor = icons?.style?.monoSurface?.takeIf { icons.monochrome == true }?.let { Color(it) } ?: Color(design.accent ?: 0xFF0758F5.toInt()).copy(alpha = 0.7f)
                    Row(modifier = Modifier.align(Alignment.Center), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        repeat(4) {
                            Box(
                                Modifier.size(14.dp)
                                    .then(if (icons?.style?.effect == true) Modifier.depthEffect(iconShape, icons.style.depth * 0.5f, icons.style.depthStyle, edge = false) else Modifier)
                                    .clip(iconShape).background(iconColor)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniSurface(
    appearance: ElementAppearance?,
    shape: androidx.compose.ui.graphics.Shape,
    target: String,
    modifier: Modifier,
    content: @Composable BoxScope.() -> Unit = {}
) {
    val look = appearance ?: ElementAppearance(borderEnabled = true)
    val colors = resolveElementColors(look)
    Box(
        modifier = modifier
            .designGlow(shape, target, colors)
            .clip(shape)
            .elementFill(colors)
            .then(if (look.borderEnabled) Modifier.border(1.dp, colors.borderColor, shape) else Modifier),
        content = content
    )
}
