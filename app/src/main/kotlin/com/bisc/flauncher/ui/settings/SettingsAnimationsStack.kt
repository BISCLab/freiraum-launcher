package com.bisc.flauncher.ui.settings

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Interests
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.ViewCarousel
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.bisc.flauncher.R
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.filled.Animation
import androidx.compose.material.icons.filled.MotionPhotosOff
import androidx.compose.material3.Text
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.luminance
import com.bisc.flauncher.ui.MotionLevel
import com.bisc.flauncher.ui.MotionPrefs
import com.bisc.flauncher.ui.systemAnimationsOff

/** Every animation the launcher has, in the order of the list, by when it plays. */
private enum class Anim(val section: Int, val title: Int, val text: Int, val icon: ImageVector) {
    APP(R.string.anim_section_open, R.string.anim_app, R.string.settings_motion_app_zoom, Icons.AutoMirrored.Filled.OpenInNew),
    OVERLAY(R.string.anim_section_open, R.string.anim_overlay, R.string.settings_motion_overlay_zoom, Icons.Filled.Apps),
    FOLDER(R.string.anim_section_open, R.string.anim_folder, R.string.settings_motion_folder_zoom, Icons.Filled.Folder),
    PAGES(R.string.anim_section_swipe, R.string.anim_pages, R.string.settings_motion_page_depth, Icons.Filled.ViewCarousel),
    BACK(R.string.anim_section_swipe, R.string.anim_back, R.string.settings_motion_back_gesture, Icons.AutoMirrored.Filled.ArrowBack),
    RIPPLES(R.string.anim_section_feedback, R.string.anim_ripples, R.string.settings_motion_ripples, Icons.Filled.TouchApp),
    CHARGING(R.string.anim_section_feedback, R.string.settings_charging_animation, R.string.settings_charging_animation_summary, Icons.Filled.BatteryChargingFull),
    SETTINGS(R.string.anim_section_settings, R.string.anim_settings, R.string.settings_motion_settings_slide, Icons.Filled.Settings),
    LOGO(R.string.anim_section_settings, R.string.anim_logo, R.string.settings_motion_logo_shape, Icons.Filled.Interests)
}

/**
 * The animations as a plain list by when they play, each with its switch. A tap on one shows it in
 * the preview on top, which stays while the list scrolls; switched off, the same change happens there
 * as a plain cut. One button turns them all off or on. Changes apply right away.
 */
@Composable
fun SettingsAnimationsScreen(navController: NavController, onBack: () -> Unit, viewModel: SettingsViewModel = hiltViewModel()) {
    val context = LocalContext.current
    val level by viewModel.motionLevel.collectAsState()
    val prefs by viewModel.motionPrefs.collectAsState()
    val charging by viewModel.chargingAnimationEnabled.collectAsState()
    val chargingColor by viewModel.chargingAnimationColor.collectAsState()
    val accent by viewModel.accentColor.collectAsState()
    var systemOff by remember { mutableStateOf(systemAnimationsOff(context)) }
    androidx.lifecycle.compose.LifecycleResumeEffect(Unit) {
        systemOff = systemAnimationsOff(context)
        onPauseOrDispose { }
    }
    var shown by rememberSaveable { mutableStateOf(Anim.APP) }

    fun prefOf(p: com.bisc.flauncher.ui.MotionPrefs, a: Anim): Boolean = when (a) {
        Anim.APP -> p.appZoom
        Anim.OVERLAY -> p.overlayZoom
        Anim.FOLDER -> p.folderZoom
        Anim.PAGES -> p.pageDepth
        Anim.BACK -> p.backGesture
        Anim.RIPPLES -> p.gestureRipples
        Anim.SETTINGS -> p.settingsSlide
        Anim.LOGO -> p.logoShape
        Anim.CHARGING -> false
    }
    fun withPref(p: com.bisc.flauncher.ui.MotionPrefs, a: Anim, on: Boolean) = when (a) {
        Anim.APP -> p.copy(appZoom = on)
        Anim.OVERLAY -> p.copy(overlayZoom = on)
        Anim.FOLDER -> p.copy(folderZoom = on)
        Anim.PAGES -> p.copy(pageDepth = on)
        Anim.BACK -> p.copy(backGesture = on)
        Anim.RIPPLES -> p.copy(gestureRipples = on)
        Anim.SETTINGS -> p.copy(settingsSlide = on)
        Anim.LOGO -> p.copy(logoShape = on)
        Anim.CHARGING -> p
    }
    // Off as a whole (the old "all animations" switch) counts as every one off, the charging one aside.
    fun isOn(a: Anim): Boolean = if (a == Anim.CHARGING) charging else level == MotionLevel.FULL && prefOf(prefs, a)
    val others = Anim.entries.filter { it != Anim.CHARGING }
    fun set(a: Anim, on: Boolean) {
        if (a == Anim.CHARGING) return viewModel.setChargingAnimationEnabled(on)
        // Coming back from all off, only this one is on.
        val base = if (level == MotionLevel.FULL) prefs else others.fold(prefs) { p, o -> withPref(p, o, false) }
        val next = withPref(base, a, on)
        viewModel.setMotionPrefs(next)
        // With none of them left, everything else changes at once too.
        viewModel.setMotionLevel(if (others.any { prefOf(next, it) }) MotionLevel.FULL else MotionLevel.OFF)
    }
    val anyOn = Anim.entries.any { isOn(it) }
    fun setAll(on: Boolean) {
        if (on) viewModel.setMotionPrefs(others.fold(prefs) { p, o -> withPref(p, o, true) })
        viewModel.setMotionLevel(if (on) MotionLevel.FULL else MotionLevel.OFF)
        viewModel.setChargingAnimationEnabled(on)
    }
    // Android's own switch stops all but the charging animation.
    fun plays(a: Anim) = isOn(a) && (a == Anim.CHARGING || !systemOff)

    SettingsSubScreen(
        title = stringResource(R.string.settings_motion_label),
        navController = navController,
        onBack = onBack,
        header = { AnimationPreview(shown, plays(shown), Color(chargingColor ?: accent)) }
    ) {
        if (systemOff) SettingsPreferenceGroup {
            // Android's own switch overrides everything here - say so, with a way there.
            SettingsPreference(
                icon = null,
                title = stringResource(R.string.settings_motion_system_off),
                summary = stringResource(R.string.settings_motion_system_off_summary),
                onClick = { runCatching { context.startActivity(android.content.Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS)) } },
                trailing = null
            )
        }
        // All off, or all on again, in one tap.
        androidx.compose.material3.FilledTonalButton(
            onClick = { setAll(!anyOn) },
            modifier = Modifier.fillMaxWidth().height(56.dp),
            shape = SettingsCardShape
        ) {
            Icon(if (anyOn) Icons.Filled.MotionPhotosOff else Icons.Filled.Animation, contentDescription = null, modifier = Modifier.size(20.dp))
            Text(stringResource(if (anyOn) R.string.anim_all_off else R.string.anim_all_on), modifier = Modifier.padding(start = 10.dp), style = MaterialTheme.typography.titleSmall)
        }
        Anim.entries.groupBy { it.section }.forEach { (section, anims) ->
            SettingsPreferenceGroup(title = stringResource(section), fold = false) {
                anims.forEach { a ->
                    val picked = a == shown
                    SettingsPreference(
                        icon = null,
                        title = stringResource(a.title),
                        summary = stringResource(a.text),
                        leading = {
                            Box(
                                Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(if (picked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(a.icon, contentDescription = null, tint = if (picked) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
                            }
                        },
                        // The row shows it on top; the switch turns it on or off.
                        onClick = { shown = a },
                        trailing = {
                            androidx.compose.material3.Switch(
                                checked = isOn(a),
                                enabled = a == Anim.CHARGING || !systemOff,
                                onCheckedChange = { on -> shown = a; set(a, on) }
                            )
                        },
                        treeText = null
                    )
                    // The color belongs to the charging animation: it hangs under it on a guide line.
                    if (a == Anim.CHARGING) SubRows(charging) {
                        item(28.dp) { AccentOverrideRows(title = stringResource(R.string.anim_charging_color), own = chargingColor, global = accent, onChange = viewModel::setChargingAnimationColor) }
                    }
                }
            }
        }
    }
}

/** The chosen animation big on a small screen, with its name and whether it is on beside it. */
@Composable
private fun AnimationPreview(anim: Anim, playing: Boolean, chargeColor: Color) {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val ink = if (dark) Color.White else Color.Black
    val screen = RoundedCornerShape(22.dp)
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .height(230.dp)
                .aspectRatio(9f / 16f)
                .clip(screen)
                .background(if (dark) Color(0xFF16161A) else Color(0xFFF4F4F7))
                .border(2.dp, MaterialTheme.colorScheme.outlineVariant, screen)
        ) {
            AnimationDemo(anim, playing, ink, chargeColor, Modifier.fillMaxSize().padding(6.dp))
        }
        Column(Modifier.weight(1f).padding(start = 20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(stringResource(anim.title), style = MaterialTheme.typography.titleLarge)
            Text(stringResource(anim.text), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                stringResource(if (playing) R.string.anim_on else R.string.anim_off),
                style = MaterialTheme.typography.labelLarge,
                color = if (playing) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(if (playing) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceContainerHighest)
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            )
        }
    }
}

/** [anim] playing over and over on a plain page, in black or white only like the gestures; just the
 *  charging dots show their own color. Switched off ([playing] false) the same change happens as a
 *  cut halfway through, so the difference shows. */
@Composable
private fun AnimationDemo(anim: Anim, playing: Boolean, ink: Color, chargeColor: Color, modifier: Modifier) {
    val context = LocalContext.current
    val still = remember { systemAnimationsOff(context) }
    val time = remember(anim) { Animatable(if (still) 0.6f else 0f) }
    LaunchedEffect(anim, still) {
        if (still) return@LaunchedEffect
        while (true) {
            time.snapTo(0f)
            time.animateTo(1f, tween(2600, easing = LinearEasing))
        }
    }
    val t = time.value
    // The change runs from 0.2 to 0.7; off, it jumps at 0.45.
    val p = if (playing) FastOutSlowInEasing.transform(((t - 0.2f) / 0.5f).coerceIn(0f, 1f)) else if (t < 0.45f) 0f else 1f
    // The other of black and white, for things drawn on top of ink.
    val paper = if (ink == Color.White) Color.Black else Color.White
    Canvas(modifier) {
        when (anim) {
            Anim.APP -> {
                drawIconGrid(ink)
                val from = iconRect(1, 2)
                drawRoundRect(ink.copy(alpha = 0.7f), from.topLeft, from.size, CornerRadius(12.dp.toPx()))
                if (p > 0f) {
                    val r = lerp(from, Rect(0f, 0f, size.width, size.height), p)
                    drawRoundRect(ink.copy(alpha = 0.85f), r.topLeft, r.size, CornerRadius((12 + 12 * p).dp.toPx()))
                }
            }
            Anim.OVERLAY -> {
                drawIconGrid(ink)
                if (p > 0f) {
                    val s = 0.85f + 0.15f * p
                    val w = size.width * s
                    val h = size.height * s
                    val r = Rect(Offset((size.width - w) / 2f, size.height - h), Size(w, h))
                    val sheet = if (ink == Color.White) Color(0xFF2A2A2E) else Color(0xFFF2F2F5)
                    drawRoundRect(sheet.copy(alpha = p), r.topLeft, r.size, CornerRadius(24.dp.toPx()))
                    drawListLines(r, ink.copy(alpha = 0.35f * p))
                }
            }
            Anim.FOLDER -> {
                drawIconGrid(ink)
                val from = iconRect(2, 1)
                drawRoundRect(ink.copy(alpha = 0.6f), from.topLeft, from.size, CornerRadius(12.dp.toPx()))
                if (p > 0f) {
                    val to = Rect(Offset(size.width * 0.1f, size.height * 0.28f), Size(size.width * 0.8f, size.height * 0.36f))
                    val r = lerp(from, to, p)
                    drawRoundRect(ink.copy(alpha = 0.85f), r.topLeft, r.size, CornerRadius(20.dp.toPx()))
                    if (p > 0.6f) {
                        val cell = r.width / 4f
                        repeat(6) { i ->
                            val c = Offset(r.left + cell * (0.5f + 1.5f * (i % 3)) - cell * 0.25f, r.top + cell * (0.7f + 1.3f * (i / 3)))
                            drawRoundRect(paper.copy(alpha = (p - 0.6f) * 2.5f * 0.8f), c, Size(cell * 0.9f, cell * 0.9f), CornerRadius(8.dp.toPx()))
                        }
                    }
                }
            }
            Anim.PAGES -> {
                // The page leaves to the left and steps back a little while the next one comes in.
                val depth = if (playing) 1f - 0.12f * kotlin.math.sin(Math.PI.toFloat() * p) else 1f
                listOf(0f to 1f, 1f to 0.55f).forEach { (offset, shade) ->
                    val x = size.width * (offset - p)
                    val w = size.width * depth
                    val h = size.height * depth
                    val r = Rect(Offset(x + (size.width - w) / 2f, (size.height - h) / 2f), Size(w, h))
                    drawRoundRect(ink.copy(alpha = 0.06f), r.topLeft, r.size, CornerRadius(22.dp.toPx()))
                    drawIconGrid(ink.copy(alpha = shade), r)
                }
            }
            Anim.BACK -> {
                drawIconGrid(ink)
                val gone = t > 0.78f
                if (!gone) {
                    val shrink = if (playing) 1f - 0.12f * p else 1f
                    val w = size.width * shrink
                    val h = size.height * shrink
                    val r = Rect(Offset((size.width - w) / 2f, (size.height - h) / 2f), Size(w, h))
                    val sheet = if (ink == Color.White) Color(0xFF2A2A2E) else Color(0xFFF2F2F5)
                    if (!playing && t >= 0.45f) Unit else {
                        drawRoundRect(sheet, r.topLeft, r.size, CornerRadius((32 * p).dp.toPx()))
                        drawListLines(r, ink.copy(alpha = 0.35f))
                    }
                    // The finger coming in from the left edge.
                    drawCircle(ink.copy(alpha = 0.5f), 14.dp.toPx(), Offset(size.width * 0.04f + size.width * 0.3f * p, size.height * 0.55f))
                }
            }
            Anim.RIPPLES -> {
                drawIconGrid(ink.copy(alpha = 0.5f))
                val at = Offset(size.width * 0.5f, size.height * 0.5f)
                drawCircle(ink.copy(alpha = 0.6f), 12.dp.toPx(), at)
                if (playing) listOf(0f, 0.25f).forEach { delay ->
                    val f = ((t - 0.2f - delay) / 0.5f)
                    if (f in 0f..1f) drawCircle(ink.copy(alpha = 0.6f * (1f - f)), size.width * 0.35f * f, at, style = Stroke(3.dp.toPx()))
                }
            }
            Anim.CHARGING -> {
                drawIconGrid(ink.copy(alpha = 0.5f))
                if (playing) repeat(7) { i ->
                    val phase = (t + i / 7f) % 1f
                    val x = size.width * (0.12f + 0.76f * ((i * 37) % 100) / 100f)
                    val y = size.height * (1.05f - phase * 1.1f)
                    drawCircle(chargeColor.copy(alpha = 0.55f * (1f - phase)), (8 + (i % 3) * 5).dp.toPx(), Offset(x, y))
                }
            }
            Anim.SETTINGS -> {
                val sheet = if (ink == Color.White) Color(0xFF2A2A2E) else Color(0xFFF2F2F5)
                val first = Rect(Offset(-size.width * 0.3f * p, 0f), size)
                drawListLines(first, ink.copy(alpha = 0.35f * (1f - 0.5f * p)))
                if (p > 0f) {
                    val second = Rect(Offset(size.width * (1f - p), 0f), size)
                    drawRect(sheet, second.topLeft, second.size)
                    drawListLines(second, ink.copy(alpha = 0.45f))
                }
            }
            Anim.LOGO -> {
                // The logo turning from round to square and back.
                val round = if (playing) 0.5f - 0.38f * kotlin.math.sin(Math.PI.toFloat() * p) else if (t < 0.45f) 0.5f else 0.12f
                val side = size.width * 0.38f
                val tl = Offset((size.width - side) / 2f, (size.height - side) / 2f)
                drawRoundRect(ink.copy(alpha = 0.8f), tl, Size(side, side), CornerRadius(side * round))
            }
        }
    }
}

private fun lerp(a: Rect, b: Rect, f: Float) = Rect(
    a.left + (b.left - a.left) * f, a.top + (b.top - a.top) * f,
    a.right + (b.right - a.right) * f, a.bottom + (b.bottom - a.bottom) * f
)

/** The place of the icon in [col]/[row] of a 4 by 5 grid on the page. */
private fun DrawScope.iconRect(col: Int, row: Int, area: Rect = Rect(Offset.Zero, size)): Rect {
    val cell = area.width / 4f
    val side = cell * 0.62f
    return Rect(Offset(area.left + cell * col + (cell - side) / 2f, area.top + area.height * 0.08f + cell * 1.15f * row), Size(side, side))
}

/** A page of app icons, as plain rounded squares. */
private fun DrawScope.drawIconGrid(ink: Color, area: Rect = Rect(Offset.Zero, size)) {
    for (row in 0 until 5) for (col in 0 until 4) {
        val r = iconRect(col, row, area)
        drawRoundRect(ink.copy(alpha = ink.alpha * 0.18f), r.topLeft, r.size, CornerRadius(12.dp.toPx()))
    }
}

/** A list, as lines of text, inside [area]. */
private fun DrawScope.drawListLines(area: Rect, color: Color) {
    val gap = area.height / 11f
    repeat(9) { i ->
        val y = area.top + gap * (1.2f + i)
        drawRoundRect(color, Offset(area.left + area.width * 0.12f, y), Size(area.width * (if (i % 3 == 0) 0.5f else 0.7f), gap * 0.28f), CornerRadius(4.dp.toPx()))
    }
}
