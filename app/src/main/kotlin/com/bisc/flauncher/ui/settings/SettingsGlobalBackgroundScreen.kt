package com.bisc.flauncher.ui.settings

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.bisc.flauncher.R

/** The single background shared by every surface - pages, app overview, both search surfaces. A
 *  draft until Save, shown on a small phone on top. */
@Composable
fun SettingsGlobalBackgroundScreen(navController: NavController, onBack: () -> Unit, viewModel: SettingsViewModel = hiltViewModel()) {
    val saved by viewModel.globalBackground.collectAsState()
    var draft by rememberDraft(saved)

    SettingsSubScreen(
        title = stringResource(R.string.settings_section_global_background),
        navController = navController,
        onBack = onBack,
        onSave = { viewModel.setGlobalBackground(draft) },
        dirty = draft != saved,
        header = {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                val frame = RoundedCornerShape(22.dp)
                Box(
                    modifier = Modifier
                        .height(if (LocalHeaderCompact.current) 120.dp else 220.dp)
                        .aspectRatio(0.48f)
                        .clip(frame)
                        .border(3.dp, MaterialTheme.colorScheme.outline, frame)
                ) { com.bisc.flauncher.ui.home.dock.BackgroundFill(draft, Modifier.fillMaxSize()) }
            }
        }
    ) {
        BackgroundConfigSection(
            imageKey = "global",
            config = draft,
            onConfigChange = { draft = it }
        )
    }
}
