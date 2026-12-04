package com.bisc.flauncher.ui.settings

import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.Color
import androidx.compose.material.icons.filled.Home
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.aspectRatio
import android.net.Uri
import androidx.compose.foundation.layout.Row
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Icon
import com.bisc.flauncher.ui.home.dock.rememberBackgroundBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.bisc.flauncher.R
import com.bisc.flauncher.data.model.BackgroundConfig
import com.bisc.flauncher.data.model.BackgroundSource
import com.bisc.flauncher.data.model.asBrush
import com.bisc.flauncher.util.BackgroundImageStore
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/** One way to fill a screen, as a small phone with its real look. */
private class BackgroundChoice(
    val label: String,
    val selected: Boolean,
    val onClick: () -> Unit,
    val preview: @Composable androidx.compose.foundation.layout.BoxScope.() -> Unit
)

/**
 * The choices side by side as equal small phones, three to a line (an empty place keeps the size
 * when there are two): each shows what it would look like, the chosen one with an accent edge and a
 * check, its name in the accent.
 */
@Composable
private fun BackgroundChoiceRow(title: String?, choices: List<BackgroundChoice>) {
    Column {
        if (title != null) SettingsGroupLabel(title)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            // Fewer than three sit in the middle, each as wide as one of three.
            val free = (3 - choices.size).coerceAtLeast(0)
            if (free > 0) androidx.compose.foundation.layout.Spacer(Modifier.weight(free / 2f))
            choices.forEach { choice ->
                val shape = RoundedCornerShape(16.dp)
                Column(
                    modifier = Modifier.weight(1f).clip(RoundedCornerShape(18.dp)).clickable(onClick = choice.onClick),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(modifier = Modifier.fillMaxWidth().aspectRatio(0.56f)) {
                        Box(
                            modifier = Modifier.fillMaxSize().clip(shape).background(MaterialTheme.colorScheme.surfaceContainerHigh),
                            content = { choice.preview(this) }
                        )
                        // The frame on top and outside the clip, so its corners stay whole.
                        Box(
                            Modifier.matchParentSize().border(
                                if (choice.selected) 3.dp else 1.dp,
                                if (choice.selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                shape
                            )
                        )
                        if (choice.selected) {
                            Box(modifier = Modifier.align(Alignment.TopEnd).padding(6.dp)) { SelectedMark(true) }
                        }
                    }
                    Text(
                        choice.label,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (choice.selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
                    )
                }
            }
            if (free > 0) androidx.compose.foundation.layout.Spacer(Modifier.weight(free / 2f))
        }
    }
}

@Composable
private fun ImagePreview(path: String?) {
    if (path != null) {
        val bitmap = rememberBackgroundBitmap(path)
        if (bitmap != null) Image(bitmap, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
    } else {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Icon(Icons.Filled.Add, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** Editor for the single background shared by every surface: an image or a color, then what fits
 *  the choice - the image to change, or the color - and how much it is darkened or lightened. */
@Composable
fun BackgroundConfigSection(
    imageKey: String,
    config: BackgroundConfig,
    onConfigChange: (BackgroundConfig) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val pickImage = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val path = withContext(Dispatchers.IO) { BackgroundImageStore.save(context, uri, imageKey) }
                if (path != null) onConfigChange(config.withImage(path))
            }
        }
    }
    val launchImagePicker = { pickImage.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
    var packPickerOpen by remember { mutableStateOf(false) }
    if (packPickerOpen) PackPicturePicker(onPick = { file ->
        scope.launch {
            val path = withContext(Dispatchers.IO) { BackgroundImageStore.save(context, Uri.fromFile(file), imageKey) }
            if (path != null) onConfigChange(config.withImage(path))
        }
    }, onDismiss = { packPickerOpen = false })
    val imagePath = config.imagePath
    val usesImage = config.source == BackgroundSource.IMAGE && imagePath != null
    // "Image" chosen before there is one: the two places to take it from show, nothing is opened yet.
    var choosingImage by remember { mutableStateOf(false) }
    val imageShown = usesImage || choosingImage

    BackgroundChoiceRow(
        title = null,
        choices = listOf(
            BackgroundChoice(stringResource(R.string.settings_background_image), imageShown, {
                if (imagePath != null) onConfigChange(config.withImage(imagePath)) else choosingImage = true
            }) { ImagePreview(imagePath) },
            BackgroundChoice(stringResource(R.string.settings_background_color), !imageShown, {
                choosingImage = false
                if (config.source != BackgroundSource.COLOR) onConfigChange(config.copy(source = BackgroundSource.COLOR))
            }) { Box(Modifier.fillMaxSize().background(config.fill.asBrush())) }
        )
    )

    if (imageShown) {
        SettingsPreferenceGroup(title = stringResource(R.string.settings_background_image)) {
            PackPictureRow { packPickerOpen = true }
            SettingsPreference(
                icon = null,
                title = stringResource(R.string.settings_background_from_gallery),
                summary = stringResource(R.string.settings_background_from_gallery_summary),
                onClick = launchImagePicker
            )
        }
    } else {
        SettingsPreferenceGroup(title = stringResource(R.string.settings_background_color)) {
            ColorFillPickerContent(
                fill = config.fill,
                onFillChange = { fill -> onConfigChange(config.copy(fill = fill)) },
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceContainer)
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            )
        }
    }

    SettingsPreferenceGroup {
        ShadeSlider((config.shade * 100).roundToInt(), { onConfigChange(config.copy(shade = it / 100f)) })
    }
}

/**
 * Editor for one screen's background, three ways side by side: like all pages (the shared one),
 * an own image, an own color. Below, only what fits the choice: for the shared one how much it is
 * darkened here and the way to change it for all pages; for an own image the image and its shade;
 * for an own color the color, in its own window like every color.
 */
@Composable
fun BackgroundOverrideSection(
    override: BackgroundConfig?,
    global: BackgroundConfig,
    onUseGlobal: () -> Unit,
    onCustomColor: (BackgroundConfig) -> Unit,
    /** Storage key for this surface's own picked image (see [BackgroundImageStore]). */
    imageKey: String,
    /** This surface's own shade over the global background; null = the global one's own. */
    globalShade: Float?,
    onGlobalShadeChange: (Float) -> Unit,
    groupTitle: String? = surfaceLabel(R.string.settings_layer_surface_screen),
    /** Opens the background for all pages; null where there is no way there. */
    onEditGlobal: (() -> Unit)? = null
) {
    val usesGlobal = override == null
    val current = override ?: BackgroundConfig(source = BackgroundSource.COLOR)
    val ownImagePath = override?.imagePath
    val usesOwnImage = override?.source == BackgroundSource.IMAGE && ownImagePath != null
    var colorEditorOpen by remember { mutableStateOf(false) }
    val openColorEditor = { onCustomColor(current.copy(source = BackgroundSource.COLOR)); colorEditorOpen = true }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val pickImage = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val path = withContext(Dispatchers.IO) { BackgroundImageStore.save(context, uri, imageKey) }
                if (path != null) onCustomColor(current.withImage(path))
            }
        }
    }
    val launchImagePicker = { pickImage.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
    var packPickerOpen by remember { mutableStateOf(false) }
    if (packPickerOpen) PackPicturePicker(onPick = { file ->
        scope.launch {
            val path = withContext(Dispatchers.IO) { BackgroundImageStore.save(context, Uri.fromFile(file), imageKey) }
            if (path != null) onCustomColor(current.withImage(path))
        }
    }, onDismiss = { packPickerOpen = false })
    // Picking it again keeps an image picked before; only the first time opens the system picker.
    val selectOwnImage = {
        if (ownImagePath != null) onCustomColor(current.withImage(ownImagePath)) else launchImagePicker()
    }

    BackgroundChoiceRow(
        title = groupTitle,
        choices = listOf(
            BackgroundChoice(stringResource(R.string.settings_background_like_all), usesGlobal, onUseGlobal) {
                com.bisc.flauncher.ui.home.dock.BackgroundFill(global, Modifier.fillMaxSize())
            },
            BackgroundChoice(stringResource(R.string.settings_background_source_custom_image), usesOwnImage, selectOwnImage) { ImagePreview(ownImagePath) },
            BackgroundChoice(stringResource(R.string.settings_background_own_color), !usesGlobal && !usesOwnImage, {
                if (usesGlobal || usesOwnImage) onCustomColor(current.copy(source = BackgroundSource.COLOR)) else colorEditorOpen = true
            }) { Box(Modifier.fillMaxSize().background(current.fill.asBrush())) }
        )
    )

    SettingsPreferenceGroup {
        when {
            usesGlobal -> {
                ShadeSlider(((globalShade ?: global.shade) * 100).roundToInt(), { onGlobalShadeChange(it / 100f) })
                if (onEditGlobal != null) {
                    SettingsPreference(
                        icon = null,
                        title = stringResource(R.string.settings_background_for_all_edit),
                        summary = stringResource(R.string.settings_background_for_all_summary),
                        onClick = onEditGlobal
                    )
                }
            }
            usesOwnImage -> {
                SettingsPreference(icon = null, title = stringResource(R.string.settings_background_change_image), onClick = launchImagePicker)
                PackPictureRow { packPickerOpen = true }
                ShadeSlider((current.shade * 100).roundToInt(), { onCustomColor(current.copy(shade = it / 100f)) })
            }
            else -> SettingsPreference(
                icon = null,
                title = stringResource(R.string.settings_background_change_color),
                leading = {
                    Box(Modifier.size(24.dp).clip(CircleShape).background(current.fill.asBrush()).border(1.dp, MaterialTheme.colorScheme.outline, CircleShape))
                },
                onClick = openColorEditor
            )
        }
    }

    if (colorEditorOpen) {
        var draft by rememberDraft(current)
        SettingsEditPage(title = stringResource(R.string.settings_background_own_color), onDismiss = { colorEditorOpen = false }, onSave = { onCustomColor(draft) }, dirty = draft != current) {
            ColorFillPickerContent(
                fill = draft.fill,
                onFillChange = { fill -> draft = draft.copy(fill = fill) },
                modifier = Modifier.fillMaxWidth()
            )
            SettingsPreferenceGroup {
                ShadeSlider((draft.shade * 100).roundToInt(), { draft = draft.copy(shade = it / 100f) })
            }
        }
    }
}

/** Opens the pictures of the installed wallpapers, the extra ones for further pages included. */
@Composable
private fun PackPictureRow(onClick: () -> Unit) {
    SettingsPreference(
        icon = null,
        title = stringResource(R.string.settings_background_from_packs),
        summary = stringResource(R.string.settings_background_from_packs_summary),
        onClick = onClick
    )
}

private fun BackgroundConfig.withImage(path: String) =
    copy(source = BackgroundSource.IMAGE, imagePath = path)

/**
 * The whole panorama with a frame for each page, drawn by the same rule as the home screen. The
 * home page's frame has a house; dragging or tapping moves it, the others follow.
 */
@Composable
private fun PanoramaStrip(path: String, center: Float, home: Int, count: Int, onCenter: (Float) -> Unit) {
    val bitmap = rememberBackgroundBitmap(path) ?: return
    val screen = androidx.compose.ui.platform.LocalConfiguration.current
    val screenRatio = screen.screenWidthDp.toFloat() / screen.screenHeightDp.coerceAtLeast(1)
    val ratio = bitmap.width.toFloat() / bitmap.height
    val primary = MaterialTheme.colorScheme.primary
    Column(
        modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainer).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (ratio <= screenRatio * 1.05f) {
            Text(stringResource(R.string.panorama_too_narrow), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
            return@Column
        }
        Text(stringResource(R.string.panorama_strip_hint), style = MaterialTheme.typography.bodyMedium)
        androidx.compose.foundation.layout.BoxWithConstraints(
            Modifier.fillMaxWidth().aspectRatio(ratio.coerceAtLeast(1.2f)).clip(RoundedCornerShape(8.dp))
        ) {
            val stripW = constraints.maxWidth.toFloat()
            val stripH = constraints.maxHeight.toFloat()
            val viewW = stripH * screenRatio
            val half = (viewW / 2f / stripW).coerceAtMost(0.5f)
            var local by remember(center) { mutableStateOf(center) }
            fun move(to: Float) { local = to.coerceIn(half, 1f - half); onCenter(local) }
            Image(bitmap, null, contentScale = ContentScale.FillBounds, modifier = Modifier.fillMaxSize())
            androidx.compose.foundation.Canvas(
                Modifier.fillMaxSize()
                    .pointerInput(stripW) { detectTapGestures { move(it.x / stripW) } }
                    .pointerInput(stripW) { detectHorizontalDragGestures { _, dx -> move(local + dx / stripW) } }
            ) {
                for (i in 0 until count) {
                    if (i == home) continue
                    val f = com.bisc.flauncher.data.model.panoramaFrame(stripW, stripH, viewW, stripH, local, com.bisc.flauncher.data.model.PanoramaSlot(i.toFloat(), home, count))
                    drawRect(Color.White.copy(alpha = 0.85f), androidx.compose.ui.geometry.Offset(f.left, 0f), androidx.compose.ui.geometry.Size(viewW, stripH), style = androidx.compose.ui.graphics.drawscope.Stroke(1.5.dp.toPx()))
                }
                val f = com.bisc.flauncher.data.model.panoramaFrame(stripW, stripH, viewW, stripH, local, com.bisc.flauncher.data.model.PanoramaSlot(home.toFloat(), home, count))
                drawRect(Color.Black.copy(alpha = 0.25f), androidx.compose.ui.geometry.Offset(f.left, 0f), androidx.compose.ui.geometry.Size(viewW, stripH))
                drawRect(primary, androidx.compose.ui.geometry.Offset(f.left, 0f), androidx.compose.ui.geometry.Size(viewW, stripH), style = androidx.compose.ui.graphics.drawscope.Stroke(3.dp.toPx()))
            }
            val homeLeft = com.bisc.flauncher.data.model.panoramaFrame(stripW, stripH, viewW, stripH, local, com.bisc.flauncher.data.model.PanoramaSlot(home.toFloat(), home, count)).left
            val density = androidx.compose.ui.platform.LocalDensity.current
            Icon(
                Icons.Filled.Home, contentDescription = null, tint = Color.White,
                modifier = Modifier.align(Alignment.CenterStart).offset(x = with(density) { (homeLeft + viewW / 2f).toDp() } - 10.dp).size(20.dp)
            )
        }
        if (bitmap.height < 1000) {
            Text(stringResource(R.string.panorama_pick_again), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/**
 * The panorama over the start pages: the picture (kept wide), the strip to place the home page's
 * part on, how dark or light it is, and which part this page shows.
 */
@Composable
internal fun PanoramaSection(config: BackgroundConfig, onChange: (BackgroundConfig) -> Unit, slot: com.bisc.flauncher.data.model.PanoramaSlot) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val key = com.bisc.flauncher.data.settings.SettingsRepository.PANORAMA_BACKGROUND_KEY
    fun take(uri: Uri) {
        scope.launch {
            val path = withContext(Dispatchers.IO) { BackgroundImageStore.save(context, uri, key, wide = true) }
            if (path != null) onChange(config.copy(imagePath = path, source = BackgroundSource.IMAGE))
        }
    }
    val pickImage = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? -> if (uri != null) take(uri) }
    var packPickerOpen by remember { mutableStateOf(false) }
    if (packPickerOpen) PackPicturePicker(onPick = { file -> take(Uri.fromFile(file)) }, onDismiss = { packPickerOpen = false })
    val path = config.imagePath
    Text(
        stringResource(R.string.panorama_switch_summary),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 4.dp)
    )
    SettingsPreferenceGroup(title = stringResource(R.string.settings_background_image)) {
        PackPictureRow { packPickerOpen = true }
        SettingsPreference(
            icon = null,
            title = stringResource(R.string.settings_background_from_gallery),
            summary = stringResource(R.string.settings_background_from_gallery_summary),
            onClick = { pickImage.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
        )
    }
    if (path != null) {
        SettingsPreferenceGroup(title = stringResource(R.string.panorama_part, slot.page.toInt() + 1, slot.count)) {
            PanoramaStrip(path, config.panoramaCenter, slot.home, slot.count) { onChange(config.copy(panoramaCenter = it)) }
        }
        SettingsPreferenceGroup {
            ShadeSlider((config.shade * 100).roundToInt(), { onChange(config.copy(shade = it / 100f)) })
        }
    }
}
