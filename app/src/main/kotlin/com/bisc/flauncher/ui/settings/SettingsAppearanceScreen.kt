package com.bisc.flauncher.ui.settings

import androidx.compose.ui.unit.dp
import androidx.compose.foundation.border
import androidx.compose.material.icons.filled.Animation
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material.icons.filled.StayCurrentPortrait
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.Interests
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.RoundedCorner
import androidx.compose.material.icons.filled.FormatColorFill
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.ui.draw.rotate
import androidx.compose.material3.Icon
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.bisc.flauncher.ui.marqueeWhenCut
import androidx.compose.ui.Alignment
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.bisc.flauncher.R
import com.bisc.flauncher.ui.theme.FontPreference
import com.bisc.flauncher.ui.theme.SettingsThemeMode
import com.bisc.flauncher.ui.theme.ThemePreference

/** Appearance: everything about how the launcher looks and moves - color modes,
 *  accent, font, corners, background and icons, status bar and rotation, and animations. Pages
 *  and elements can override parts of it on their own screens. */
@Composable
fun SettingsAppearanceScreen(
    navController: NavController,
    onBack: () -> Unit,
    onNavigate: (String) -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
    designsViewModel: DesignsViewModel = hiltViewModel(),
    packsViewModel: WallpaperPacksViewModel = hiltViewModel()
) {
    val theme by viewModel.theme.collectAsState()
    val settingsThemeMode by viewModel.settingsThemeMode.collectAsState()
    val fontPreference by viewModel.fontPreference.collectAsState()
    val accentColor by viewModel.accentColor.collectAsState()
    val lockPortrait by viewModel.lockPortrait.collectAsState()
    var confirmingTheme by remember { mutableStateOf<ThemePreference?>(null) }
    var accentPickerOpen by remember { mutableStateOf(false) }

    SettingsSubScreen(title = stringResource(R.string.settings_design_title), navController = navController, onBack = onBack) {
        // Ready-made looks first: a design for everything, wallpapers and themes for the background.
        val designs by designsViewModel.designs.collectAsState()
        val packs by packsViewModel.packs.collectAsState()
        SettingsTileGrid(
            title = stringResource(R.string.appearance_ready_made),
            info = stringResource(R.string.appearance_ready_made_info),
            tiles = listOf(
                SettingsTile(androidx.compose.material.icons.Icons.Filled.AutoAwesome, stringResource(R.string.designs_title),
                    badge = androidx.compose.ui.res.pluralStringResource(R.plurals.extensions_available, designs.size, designs.size)) { onNavigate("appearance/designs") },
                SettingsTile(androidx.compose.material.icons.Icons.Filled.Wallpaper, stringResource(R.string.packs_title),
                    badge = androidx.compose.ui.res.pluralStringResource(R.plurals.extensions_available, packs.size, packs.size)) { onNavigate("wallpaper_packs") }
            )
        )
        SettingsPreferenceGroup(
            title = stringResource(R.string.settings_accent_label),
            info = stringResource(R.string.settings_accent_global_info)
        ) {
            // The settings keep their area colors; the accent is for the launcher's own parts. The
            // frame around the swatches shows the chosen one at once.
            androidx.compose.foundation.layout.Box(
                modifier = Modifier.border(3.dp, androidx.compose.ui.graphics.Color(accentColor), SettingsCardShape)
            ) {
                AccentPalette(selected = accentColor, onSelect = viewModel::setAccentColor, onCustom = { accentPickerOpen = true })
            }
        }
        // Light or dark: the launcher's parts and these settings, each on its own.
        SettingsPreferenceGroup(title = stringResource(R.string.theme_group), info = stringResource(R.string.theme_group_info)) {
            SettingsChoiceRow(
                title = stringResource(R.string.theme_home),
                options = listOf(
                    ThemePreference.LIGHT to stringResource(R.string.settings_theme_light),
                    ThemePreference.DARK to stringResource(R.string.settings_theme_dark)
                ),
                selected = theme,
                onSelect = { if (it != theme) confirmingTheme = it }
            )
            SettingsChoiceRow(
                title = stringResource(R.string.theme_settings),
                options = listOf(
                    SettingsThemeMode.LIGHT to stringResource(R.string.settings_theme_light),
                    SettingsThemeMode.DARK to stringResource(R.string.settings_theme_dark)
                ),
                selected = settingsThemeMode,
                onSelect = viewModel::setSettingsThemeMode
            )
        }
        // The fonts side by side, each written in itself.
        SettingsPreferenceGroup(title = stringResource(R.string.settings_font_label)) {
            Row(
                modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainer).padding(12.dp),
                horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)
            ) {
                FontPreference.entries.forEach { font ->
                    val chosen = font == fontPreference
                    val family = font.fontFamily ?: androidx.compose.ui.text.font.FontFamily.Default
                    androidx.compose.foundation.layout.Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (chosen) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh)
                            .then(if (chosen) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(16.dp)) else Modifier)
                            .clickable { viewModel.setFontPreference(font) }
                            .padding(vertical = 12.dp, horizontal = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("Aa", fontFamily = family, style = MaterialTheme.typography.headlineSmall)
                        Text(
                            fontLabel(font),
                            fontFamily = family,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            softWrap = false,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Clip,
                            modifier = Modifier.padding(top = 4.dp).marqueeWhenCut()
                        )
                    }
                }
            }
        }
        SettingsTileGrid(
            title = stringResource(R.string.settings_display_motion_label),
            tiles = listOf(
                SettingsTile(androidx.compose.material.icons.Icons.Filled.StayCurrentPortrait, stringResource(R.string.settings_statusbar_label),
                    badge = statusBarSummary(viewModel)) { onNavigate("appearance/statusbar") },
                SettingsTile(androidx.compose.material.icons.Icons.Filled.Animation, stringResource(R.string.settings_motion_label),
                    badge = motionSummary(viewModel)) { onNavigate("appearance/animations") }
            )
        )
        SettingsPreferenceGroup {
            SettingsPreference(
                icon = null,
                title = stringResource(R.string.settings_lock_portrait),
                summary = stringResource(R.string.settings_lock_portrait_summary),
                onClick = { viewModel.setLockPortrait(!lockPortrait) },
                trailing = { Switch(checked = lockPortrait, onCheckedChange = viewModel::setLockPortrait) }
            )
        }
        // Quick setup: much at once, for those who want it; closed until opened. Single parts are set where they are.
        var quickOpen by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
        SettingsPreferenceGroup {
            SettingsPreference(
                icon = Icons.Filled.Bolt,
                title = stringResource(R.string.appearance_colors_forms),
                summary = stringResource(R.string.appearance_quick_closed_summary),
                onClick = { quickOpen = !quickOpen },
                trailing = {
                    val turn by androidx.compose.animation.core.animateFloatAsState(if (quickOpen) 180f else 0f, androidx.compose.animation.core.tween(300), label = "quick")
                    Icon(Icons.Filled.ExpandMore, contentDescription = null, modifier = Modifier.rotate(turn))
                }
            )
            androidx.compose.animation.AnimatedVisibility(
                visible = quickOpen,
                enter = androidx.compose.animation.expandVertically(androidx.compose.animation.core.tween(350)) + androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(350)),
                exit = androidx.compose.animation.shrinkVertically(androidx.compose.animation.core.tween(300)) + androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(200))
            ) {
                androidx.compose.foundation.layout.Column {
                    Text(
                        stringResource(R.string.appearance_quick_intro),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainer).padding(horizontal = 16.dp, vertical = 14.dp)
                    )
                    SettingsPreference(icon = Icons.Filled.FormatColorFill, title = stringResource(R.string.settings_colors_all), summary = stringResource(R.string.appearance_quick_colors), onClick = { onNavigate("appearance/colors") })
                    SettingsPreference(icon = Icons.Filled.Interests, title = stringResource(R.string.settings_icons_label), summary = stringResource(R.string.appearance_quick_icons), onClick = { onNavigate("appearance/icons") })
                    SettingsPreference(icon = Icons.Filled.Image, title = stringResource(R.string.appearance_quick_background), summary = stringResource(R.string.appearance_quick_background_summary), onClick = { onNavigate("appearance/background") })
                }
            }
        }
    }

    if (accentPickerOpen) {
        val start = remember { accentColor }
        val cancel = { viewModel.setAccentColor(start); accentPickerOpen = false }
        ColorPanelPlacement(onDismiss = cancel) { inDialog ->
            ColorPanel(
                title = stringResource(R.string.settings_accent_custom),
                fill = com.bisc.flauncher.data.model.ColorFill(color = start), alpha = null, gradient = false, inDialog = inDialog,
                onChange = { fill, _ -> viewModel.setAccentColor(fill.color) },
                onDone = { accentPickerOpen = false },
                onCancel = cancel
            )
        }
    }

    confirmingTheme?.let { pref ->
        AlertDialog(
            onDismissRequest = { confirmingTheme = null },
            title = { Text(stringResource(R.string.settings_theme_confirm_title, themeLabel(pref))) },
            text = { Text(stringResource(R.string.settings_theme_confirm_message)) },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.applyTheme(pref)
                    confirmingTheme = null
                }) {
                    Text(stringResource(R.string.settings_theme_apply))
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmingTheme = null }) { Text(stringResource(R.string.widget_notes_cancel)) }
            }
        )
    }
}

@Composable
private fun themeLabel(theme: ThemePreference): String = stringResource(
    when (theme) {
        ThemePreference.LIGHT -> R.string.settings_theme_light
        ThemePreference.DARK -> R.string.settings_theme_dark
        ThemePreference.SYSTEM -> R.string.settings_theme_system
    }
)

@Composable
private fun fontLabel(font: FontPreference): String = stringResource(
    when (font) {
        FontPreference.SYSTEM -> R.string.settings_font_system
        FontPreference.SERIF -> R.string.settings_font_serif
        FontPreference.MONOSPACE -> R.string.settings_font_monospace
        FontPreference.ROUNDED -> R.string.settings_font_rounded
    }
)
