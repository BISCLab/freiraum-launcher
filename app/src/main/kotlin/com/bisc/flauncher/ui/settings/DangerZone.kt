package com.bisc.flauncher.ui.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.bisc.flauncher.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** How long the delete button has to be held. */
private const val HOLD_MILLIS = 1500

/**
 * The end of a settings page where something can be deleted: set apart under "Danger zone", one red
 * "Delete" button that has to be held until it has filled up, so nothing goes by a slip of the
 * finger. Letting go early empties it again; a short tap says to hold it. [note] says what goes
 * with it, if that is more than the thing itself.
 */
@Composable
internal fun DangerZone(note: String? = null, onDelete: () -> Unit) {
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val latest by rememberUpdatedState(onDelete)
    val fill = remember { Animatable(0f) }
    var hint by remember { mutableStateOf(false) }
    if (hint) LaunchedEffect(Unit) { delay(2200); hint = false }
    val red = MaterialTheme.colorScheme.error
    val ink = MaterialTheme.colorScheme.onError
    val label = stringResource(R.string.danger_delete)
    val holdText = stringResource(R.string.danger_hold)
    Column(Modifier.fillMaxWidth().padding(top = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            stringResource(R.string.danger_zone),
            style = MaterialTheme.typography.titleSmall,
            color = red,
            modifier = Modifier.padding(start = 4.dp)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .clip(SettingsCardShape)
                .background(red)
                // The fill grows from the start while held.
                .drawBehind { drawRect(ink.copy(alpha = 0.28f), size = Size(size.width * fill.value, size.height)) }
                .semantics {
                    role = Role.Button
                    contentDescription = "$label. $holdText"
                    onLongClick(label) { latest(); true }
                }
                .pointerInput(Unit) {
                    detectTapGestures(onPress = {
                        hint = false
                        val run = scope.launch {
                            fill.animateTo(1f, tween((HOLD_MILLIS * (1f - fill.value)).toInt(), easing = LinearEasing))
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            latest()
                        }
                        val held = tryAwaitRelease()
                        if (fill.value < 1f) {
                            run.cancel()
                            if (held && fill.value < 0.15f) hint = true
                            scope.launch { fill.animateTo(0f, tween(250)) }
                        }
                    })
                },
            contentAlignment = Alignment.Center
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Icons.Filled.DeleteOutline, contentDescription = null, tint = ink, modifier = Modifier.size(22.dp))
                Text(label, style = MaterialTheme.typography.titleMedium, color = ink)
            }
        }
        AnimatedVisibility(hint) {
            Text(holdText, style = MaterialTheme.typography.bodySmall, color = red, modifier = Modifier.padding(start = 4.dp))
        }
        if (note != null) Text(note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 4.dp))
    }
}
