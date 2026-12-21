package com.bisc.flauncher.ui.home

import android.content.ComponentName
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.Modifier
import com.bisc.flauncher.ui.theme.depthEffect
import com.bisc.flauncher.data.settings.IconShape
import com.bisc.flauncher.util.AppIconLoader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** The shared icon loader, provided once by [HomeScreen] so long lists can read the icon cache directly. */
val LocalAppIconLoader = staticCompositionLocalOf<AppIconLoader?> { null }

/** The global icon shape, provided once by [MainActivity][com.bisc.flauncher.MainActivity] - for the
 *  cell types whose background box is drawn directly in Compose (map target/website/page link/action
 *  button/empty-slot cells) rather than baked into a cached bitmap the way app icons are (see
 *  [com.bisc.flauncher.util.AppIconLoader.renderMasked]), so those cells can still react to the shape
 *  setting without threading it as an explicit parameter through every grid/row call site. */
val LocalIconShape = staticCompositionLocalOf { IconShape.ROUNDED_SQUARE }

/** Resolves the effective icon-size scale for one app (its own override if it has one, otherwise
 *  the global default) - provided once by [HomeScreen] so [com.bisc.flauncher.ui.home.AppIconCell]
 *  doesn't need this threaded as an explicit parameter through every grid/row/folder call site that
 *  merely forwards the global scale unchanged (see HomeViewModel.iconSizeScaleFor). Null when not
 *  provided (e.g. Settings' own icon previews), which callers treat as "use the flat scale passed in". */
val LocalIconSizeResolver = staticCompositionLocalOf<((String) -> Float)?> { null }

/** An app's icon for a scrolling list. */
@Composable
fun rememberAppIcon(componentName: ComponentName?, load: (ComponentName) -> ImageBitmap?): ImageBitmap? {
    if (componentName == null) return null
    val loader = LocalAppIconLoader.current
    val revision = loader?.revision ?: 0
    val cached = remember(componentName, revision) { loader?.peek(componentName) }
    if (cached != null) return cached
    val loaded by produceState<ImageBitmap?>(initialValue = null, componentName, revision) {
        value = withContext(Dispatchers.Default) { load(componentName) }
    }
    return loaded
}

/** The 3D set for all app icons around this icon [bitmap]: shadows behind it, reaching past its
 *  edges, and on it (sheen, or shadows inside when pressed). [style] is for a preview of a choice;
 *  by default the one in use. Nothing while icons have no 3D. Put it on the icon itself, before any
 *  clip, so the shadow can reach out. */
@Composable
fun Modifier.iconEffect(bitmap: ImageBitmap?, style: com.bisc.flauncher.data.settings.IconStyle? = null): Modifier {
    val loader = LocalAppIconLoader.current ?: return this
    val revision = loader.revision
    val shown = style ?: loader.style
    if (bitmap == null || !shown.effect) return this
    val dark = LocalSurfaceIsDark.current ?: (androidx.compose.material3.MaterialTheme.colorScheme.background.luminance() < 0.5f)
    val layers = remember(bitmap, shown.depth, shown.depthStyle, dark, revision) { loader.effectLayers(bitmap, shown, dark) }
    return this
        .drawBehind {
            val under = layers.under ?: return@drawBehind
            val reach = size.width * layers.margin
            drawImage(
                under,
                dstOffset = androidx.compose.ui.unit.IntOffset(-reach.toInt(), -reach.toInt()),
                dstSize = androidx.compose.ui.unit.IntSize((size.width + reach * 2).toInt(), (size.height + reach * 2).toInt())
            )
        }
        .drawWithContent {
            drawContent()
            layers.over?.let { drawImage(it, dstSize = androidx.compose.ui.unit.IntSize(size.width.toInt(), size.height.toInt())) }
        }
}

/** The same 3D for a tile beside the app icons (a place, a link, a quick action, a folder), drawn
 *  from its [shape], so it looks like the icons around it. */
@Composable
fun Modifier.iconTileEffect(shape: androidx.compose.ui.graphics.Shape, style: com.bisc.flauncher.data.settings.IconStyle? = null): Modifier {
    val loader = LocalAppIconLoader.current ?: return this
    @Suppress("UNUSED_VARIABLE") val revision = loader.revision
    val shown = style ?: loader.style
    if (!shown.effect) return this
    return this.then(Modifier.depthEffect(shape, shown.depth, shown.depthStyle, edge = false))
}
