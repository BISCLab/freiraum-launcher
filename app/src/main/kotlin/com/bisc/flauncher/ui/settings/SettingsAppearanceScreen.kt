package com.bisc.flauncher.ui.settings

import androidx.compose.material.icons.filled.ScreenLockPortrait
import androidx.compose.material.icons.filled.FontDownload
import androidx.compose.material.icons.filled.Palette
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
    var confirmingTheme by remember { mutableStateOf<ThemePreference?>(null) }
    var accentPickerOpen by remember { mutableStateOf(false) }

    var accentOpen by remember { mutableStateOf(false) }
    var themeOpen by remember { mutableStateOf(false) }
    var fontOpen by remember { mutableStateOf(false) }
    var portraitOpen by remember { mutableStateOf(false) }
    val lockPortrait by viewModel.lockPortrait.collectAsState()

    // Every setting as one tile under its own name, all the same size, so the page fits on one
    // screen. The details open on top.
    SettingsSubScreen(title = stringResource(R.string.settings_design_title), navController = navController, onBack = onBack) {
        val designs by designsViewModel.designs.collectAsState()
        val packs by packsViewModel.packs.collectAsState()
        SettingsTileGrid(
            tiles = listOf(
                SettingsTile(androidx.compose.material.icons.Icons.Filled.AutoAwesome, stringResource(R.string.designs_title),
                    badge = androidx.compose.ui.res.pluralStringResource(R.plurals.extensions_available, designs.size, designs.size)) { onNavigate("appearance/designs") },
                SettingsTile(androidx.compose.material.icons.Icons.Filled.Wallpaper, stringResource(R.string.packs_title),
                    badge = androidx.compose.ui.res.pluralStringResource(R.plurals.extensions_available, packs.size, packs.size)) { onNavigate("wallpaper_packs") },
                SettingsTile(Icons.Filled.Palette, stringResource(R.string.settings_accent_label)) { accentOpen = true },
                SettingsTile(Icons.Filled.Contrast, stringResource(R.string.theme_group), badge = themeLabel(theme)) { themeOpen = true },
                SettingsTile(Icons.Filled.FontDownload, stringResource(R.string.settings_font_label), badge = fontLabel(fontPreference)) { fontOpen = true },
                SettingsTile(androidx.compose.material.icons.Icons.Filled.Animation, stringResource(R.string.settings_motion_label),
                    badge = motionSummary(viewModel)) { onNavigate("appearance/animations") },
                SettingsTile(androidx.compose.material.icons.Icons.Filled.StayCurrentPortrait, stringResource(R.string.settings_statusbar_label),
                    badge = statusBarSummary(viewModel)) { onNavigate("appearance/statusbar") },
                SettingsTile(androidx.compose.material.icons.Icons.Filled.ScreenLockPortrait, stringResource(R.string.settings_lock_portrait_short),
                    badge = stringResource(if (lockPortrait) R.string.lock_portrait_on else R.string.lock_portrait_off)) { portraitOpen = true }
            )
        )
    }

    if (accentOpen) AppearanceSheet(onDismiss = { accentOpen = false }) {
        SettingsPreferenceGroup(
            title = stringResource(R.string.settings_accent_label), icon = Icons.Filled.Palette,
            info = stringResource(R.string.settings_accent_global_info), fold = false
        ) {
            // The settings keep their area colors; the accent is for the launcher's own parts. The
            // frame around the swatches shows the chosen one at once.
            androidx.compose.foundation.layout.Box(
                modifier = Modifier.border(3.dp, androidx.compose.ui.graphics.Color(accentColor), SettingsCardShape)
            ) {
                AccentPalette(selected = accentColor, onSelect = viewModel::setAccentColor, onCustom = { accentPickerOpen = true })
            }
        }
    }
    // Light or dark: the launcher's parts and these settings, each on its own.
    if (themeOpen) AppearanceSheet(onDismiss = { themeOpen = false }) {
        SettingsPreferenceGroup(title = stringResource(R.string.theme_group), icon = Icons.Filled.Contrast, info = stringResource(R.string.theme_group_info), fold = false) {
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
    }

    // Turning with the phone or not, like the other tiles in a sheet.
    if (portraitOpen) AppearanceSheet(onDismiss = { portraitOpen = false }) {
        SettingsPreferenceGroup(title = stringResource(R.string.settings_lock_portrait_short), icon = androidx.compose.material.icons.Icons.Filled.ScreenLockPortrait, fold = false) {
            DraftSwitchRow(stringResource(R.string.settings_lock_portrait), lockPortrait, viewModel::setLockPortrait, summary = stringResource(R.string.settings_lock_portrait_summary))
        }
    }

    // The fonts side by side, each written in itself.
    if (fontOpen) AppearanceSheet(onDismiss = { fontOpen = false }) {
        SettingsPreferenceGroup(title = stringResource(R.string.settings_font_label), icon = Icons.Filled.FontDownload, fold = false) {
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
                        com.bisc.flauncher.ui.FitText(
                            fontLabel(font),
                            fontFamily = family,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            softWrap = false,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Clip,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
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

/** The details of a tile on the Appearance page, sliding up over it. */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun AppearanceSheet(onDismiss: () -> Unit, content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    androidx.compose.material3.ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = androidx.compose.material3.rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        androidx.compose.foundation.layout.Column(
            Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 32.dp),
            verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(14.dp),
            content = content
        )
    }
}
