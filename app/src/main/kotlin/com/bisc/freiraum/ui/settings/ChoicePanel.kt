package com.bisc.freiraum.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.bisc.freiraum.ui.sheetMaxHeight
import kotlinx.coroutines.launch

/** One choice in a [ChoicePanel]. */
class ChoiceOption(
    val label: String,
    val selected: Boolean,
    /** Applies the choice and takes the panel away. */
    val onClick: () -> Unit,
    val summary: String? = null,
    val leading: (@Composable () -> Unit)? = null
)

/**
 * The settings' choice window, a sheet from the bottom: a title, then every option with its picture
 * and name; the chosen one in the accent on a soft tint, with a check. A tap on an option picks it
 * once the sheet has slid away, a tap beside it or a pull down closes it.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChoicePanel(title: String, options: List<ChoiceOption>, onDismiss: () -> Unit) {
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    var picked by remember { mutableStateOf(false) }
    ModalBottomSheet(sheetState = sheet, onDismissRequest = onDismiss) {
        Text(
            title,
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, bottom = 16.dp)
        )
        Column(
            Modifier
                .fillMaxWidth()
                .heightIn(max = sheetMaxHeight())
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            options.forEach { option ->
                ChoiceRow(option) {
                    if (!picked) {
                        picked = true
                        scope.launch { sheet.hide() }.invokeOnCompletion { option.onClick() }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChoiceRow(option: ChoiceOption, onClick: () -> Unit) {
    val accent = MaterialTheme.colorScheme.primary
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(if (option.selected) accent.copy(alpha = 0.1f) else Color.Transparent)
            .selectable(selected = option.selected, role = Role.RadioButton, onClick = onClick)
            .heightIn(min = 64.dp)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        option.leading?.let {
            Box(Modifier.padding(end = 16.dp).size(CHOICE_PICTURE), contentAlignment = Alignment.Center) { it() }
        }
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                option.label,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = if (option.selected) FontWeight.SemiBold else null,
                color = if (option.selected) accent else MaterialTheme.colorScheme.onSurface
            )
            option.summary?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        if (option.selected) Icon(Icons.Filled.Check, contentDescription = null, tint = accent, modifier = Modifier.size(24.dp))
    }
}

/** The size of an option's picture: a flag, an app's icon, a [ChoiceSymbol]. */
internal val CHOICE_PICTURE = 40.dp
