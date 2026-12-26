package com.bisc.flauncher.ui.settings

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.bisc.flauncher.R
import com.bisc.flauncher.data.model.underDesign

/** One background for every screen at once: saving gives it to every page and the search function and
 *  replaces what they had of their own. A draft until Save. */
@Composable
fun SettingsGlobalBackgroundScreen(navController: NavController, onBack: () -> Unit, viewModel: SettingsViewModel = hiltViewModel()) {
    val saved by viewModel.globalBackground.collectAsState()
    // While a design gives the pages its color, that color is what the pages show and the start here.
    val designColor = com.bisc.flauncher.ui.theme.LocalDesignPageColor.current
    val start = saved.underDesign(designColor)
    var draft by rememberDraft(start)

    SettingsSubScreen(
        title = stringResource(R.string.appearance_quick_background),
        navController = navController,
        onBack = onBack,
        onSave = { viewModel.setBackgroundForAll(draft); if (designColor != null) viewModel.dropDesignPageColor() },
        dirty = draft != start
    ) {
        androidx.compose.material3.Text(
            stringResource(R.string.background_for_all_note),
            style = androidx.compose.material3.MaterialTheme.typography.bodyMedium,
            color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = androidx.compose.ui.Modifier.padding(horizontal = 4.dp)
        )
        androidx.compose.material3.Text(
            stringResource(R.string.background_for_all_single),
            style = androidx.compose.material3.MaterialTheme.typography.bodyMedium,
            color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = androidx.compose.ui.Modifier.padding(horizontal = 4.dp)
        )
        BackgroundConfigSection(
            imageKey = "global",
            config = draft,
            onConfigChange = { draft = it }
        )
    }
}
