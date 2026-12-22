package com.bisc.flauncher.ui.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember

/** Apps in the Dock's or Panel's live editor at the editor's [scale], each with its own size
 *  relative to the size for all apps and never past its place, as the real Dock draws them. */
@Composable
internal fun PillIconSizes(scale: Float, content: @Composable () -> Unit) {
    val resolver = com.bisc.flauncher.ui.home.LocalIconSizeResolver.current
    val relative = androidx.compose.runtime.remember(resolver, scale) {
        resolver?.let { r -> { payload: String -> scale * (r(payload) / r("").coerceAtLeast(0.01f)).coerceAtMost(1f) } }
    }
    androidx.compose.runtime.CompositionLocalProvider(com.bisc.flauncher.ui.home.LocalIconSizeResolver provides relative, content = content)
}

/** What can be done with the picked entry, right under the stage: move it, open its own settings,
 *  remove it. Same bar as in the live folder. */
@Composable
internal fun RowEntrySelectionBar(
    key: Any?,
    title: String,
    canMoveBack: Boolean,
    canMoveOn: Boolean,
    onMove: (Int) -> Unit,
    onOpenSettings: (() -> Unit)?,
    onRemove: () -> Unit,
    onClose: () -> Unit
) {
    FolderSelectionBar(
        key = key,
        title = title,
        isWidget = false,
        span = 1,
        canGrow = false,
        canShrink = false,
        onSpan = {},
        canMoveBack = canMoveBack,
        canMoveOn = canMoveOn,
        onMove = onMove,
        onOpenSettings = onOpenSettings,
        onRemove = onRemove,
        onClose = onClose
    )
}
