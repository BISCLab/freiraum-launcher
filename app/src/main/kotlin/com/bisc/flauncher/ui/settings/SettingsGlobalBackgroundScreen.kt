package com.bisc.flauncher.ui.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.bisc.flauncher.R

/** The single background shared by every surface - pages, app overview, both search surfaces. A
 *  draft until Save. */
@Composable
fun SettingsGlobalBackgroundScreen(navController: NavController, onBack: () -> Unit, viewModel: SettingsViewModel = hiltViewModel()) {
    val saved by viewModel.globalBackground.collectAsState()
    var draft by rememberDraft(saved)
    val pages by viewModel.pages.collectAsState()

    SettingsSubScreen(
        title = stringResource(R.string.appearance_quick_background),
        navController = navController,
        onBack = onBack,
        onSave = { viewModel.setGlobalBackground(draft) },
        dirty = draft != saved
    ) {
        BackgroundConfigSection(
            imageKey = "global",
            config = draft,
            onConfigChange = { draft = it },
            panoramaPages = pages.indexOfFirst { it.isHome }.coerceAtLeast(0) to pages.size.coerceAtLeast(1)
        )
    }
}
