package com.bisc.flauncher.ui.settings

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Image
import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.bisc.flauncher.ui.home.dock.elementFill
import com.bisc.flauncher.ui.home.dock.resolveElementColors
import com.bisc.flauncher.ui.theme.buttonCornerShape
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.bisc.flauncher.R
import com.bisc.flauncher.data.model.ElementAppearance
import com.bisc.flauncher.data.model.ElementFillMode
import com.bisc.flauncher.util.BackgroundImageStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

/**
 * A part filled with a picture: where to take it from, how it looks on the part, then how much it
 * is darkened or lightened and how see-through it is. Each pick is kept as a file of its own, so
 * parts that share a picture keep it when one of them gets another.
 */
@Composable
internal fun PictureFillOptions(appearance: ElementAppearance, corner: Int?, onAppearanceChange: (ElementAppearance) -> Unit) {
    val context = LocalContext.current
    // The pick ends after a trip to the gallery: by then only the latest look and handler count.
    val latestLook by rememberUpdatedState(appearance)
    val latestChange by rememberUpdatedState(onAppearanceChange)
    var loading by remember { mutableStateOf(false) }
    fun take(uri: Uri) {
        loading = true
        PictureImport.take(context.applicationContext, uri) { path, luminance ->
            loading = false
            if (path == null) Toast.makeText(context, R.string.picture_fill_failed, Toast.LENGTH_SHORT).show()
            else latestChange(latestLook.copy(fillMode = ElementFillMode.IMAGE, image = path, imageLuminance = luminance))
        }
    }
    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? -> if (uri != null) take(uri) }
    var packsOpen by rememberSaveable { mutableStateOf(false) }
    if (packsOpen) PackPicturePicker(onPick = { file -> take(Uri.fromFile(file)) }, onDismiss = { packsOpen = false })

    val shown = appearance.image != null && appearance.fillMode == ElementFillMode.IMAGE
    if (shown || loading) PictureFillPreview(appearance.takeIf { shown }, corner, loading)
    SettingsPreferenceGroup(title = stringResource(R.string.element_fill_mode_image), icon = Icons.Filled.Image) {
        PackPictureRow { packsOpen = true }
        SettingsPreference(
            icon = null,
            title = stringResource(R.string.settings_background_from_gallery),
            summary = stringResource(R.string.settings_background_from_gallery_summary),
            onClick = { gallery.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
        )
    }
    if (shown) SettingsPreferenceGroup {
        ShadeSlider((appearance.imageShade * 100).roundToInt(), { onAppearanceChange(appearance.copy(imageShade = it / 100f)) })
        OpacitySlider(appearance.opacity, { onAppearanceChange(appearance.copy(opacity = it)) })
    }
}

/** The part as it will look: its shape filled with the picture, shade and opacity, with sample
 *  text on it in the color it gets; on a light and a dark ground, as it may sit on either. */
@Composable
private fun PictureFillPreview(look: ElementAppearance?, corner: Int?, loading: Boolean) {
    val shape = buttonCornerShape(corner ?: 40)
    Row(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)),
        horizontalArrangement = Arrangement.spacedBy(0.dp)
    ) {
        listOf(false, true).forEach { dark ->
            Box(
                modifier = Modifier.weight(1f).background(if (dark) Color(0xFF1C1B1F) else Color(0xFFF3F1F5)).padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                val colors = look?.let { resolveElementColors(it, dark) }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .then(if (colors != null) Modifier.elementFill(colors, shape) else Modifier)
                        .then(if (colors?.showBorder == true) Modifier.border(colors.borderWidth, colors.borderColor, shape) else Modifier),
                    contentAlignment = Alignment.Center
                ) {
                    if (loading) CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
                    else if (colors != null) Text(stringResource(R.string.picture_fill_sample), color = colors.contentColor, style = MaterialTheme.typography.titleSmall)
                }
            }
        }
    }
}

/** Saves a picked picture away from any page, so leaving the page, the gallery trip or a quick tap
 *  elsewhere never drops it; [done] runs on the main thread, with null when it could not be read. */
private object PictureImport {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    fun take(context: Context, uri: Uri, done: (String?, Float) -> Unit) {
        scope.launch {
            val path = withContext(Dispatchers.IO) { BackgroundImageStore.save(context, uri, "part_${System.currentTimeMillis()}") }
            done(path, path?.let { BackgroundImageStore.peekLuminance(it) } ?: 0.5f)
        }
    }
}

/** A part's picture in small, for its choice in the fill list. */
@Composable
internal fun PictureSample(path: String?, modifier: Modifier) {
    val bitmap = com.bisc.flauncher.ui.home.dock.rememberBackgroundBitmap(path)
    if (bitmap != null) Image(bitmap, contentDescription = null, contentScale = ContentScale.Crop, modifier = modifier)
}
