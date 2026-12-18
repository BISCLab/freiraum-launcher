package com.bisc.flauncher.ui.settings

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
 * A part filled with a picture: where to take it from, then how much it is darkened or lightened
 * and how see-through it is. Each pick is kept as a file of its own, so parts that share a picture
 * keep it when one of them gets another.
 */
@Composable
internal fun PictureFillOptions(appearance: ElementAppearance, onAppearanceChange: (ElementAppearance) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    fun take(uri: Uri) {
        scope.launch {
            val path = withContext(Dispatchers.IO) { BackgroundImageStore.save(context, uri, "part_${System.currentTimeMillis()}") } ?: return@launch
            val luminance = BackgroundImageStore.peekLuminance(path) ?: 0.5f
            onAppearanceChange(appearance.copy(fillMode = ElementFillMode.IMAGE, image = path, imageLuminance = luminance))
        }
    }
    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? -> if (uri != null) take(uri) }
    var packsOpen by remember { mutableStateOf(false) }
    if (packsOpen) PackPicturePicker(onPick = { file -> take(Uri.fromFile(file)) }, onDismiss = { packsOpen = false })

    SettingsPreferenceGroup(title = stringResource(R.string.element_fill_mode_image)) {
        PackPictureRow { packsOpen = true }
        SettingsPreference(
            icon = null,
            title = stringResource(R.string.settings_background_from_gallery),
            summary = stringResource(R.string.settings_background_from_gallery_summary),
            onClick = { gallery.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
        )
    }
    if (appearance.image != null && appearance.fillMode == ElementFillMode.IMAGE) SettingsPreferenceGroup {
        ShadeSlider((appearance.imageShade * 100).roundToInt(), { onAppearanceChange(appearance.copy(imageShade = it / 100f)) })
        OpacitySlider(appearance.opacity, { onAppearanceChange(appearance.copy(opacity = it)) })
    }
}

/** A part's picture in small, for its choice in the fill list. */
@Composable
internal fun PictureSample(path: String?, modifier: Modifier) {
    val bitmap = com.bisc.flauncher.ui.home.dock.rememberBackgroundBitmap(path)
    if (bitmap != null) Image(bitmap, contentDescription = null, contentScale = ContentScale.Crop, modifier = modifier)
}
