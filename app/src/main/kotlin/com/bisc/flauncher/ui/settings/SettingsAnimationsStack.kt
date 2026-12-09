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
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.ViewCarousel
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.bisc.flauncher.R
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
    LOGO(R.string.anim_section_settings, R.string.anim_logo, R.string.settings_motion_logo_shape, Icons.Filled.Interests),
    MARQUEE(R.string.anim_section_settings, R.string.anim_marquee, R.string.settings_motion_marquee, Icons.Filled.TextFields)
}

private const val ALL = "all"
private fun Anim.key() = "anim_$name"

/**
 * The animations as a card stack: ⓪ all of them, then each one by when it plays, the charging
 * animation among them. The screen shows the chosen one playing, or, switched off, the same change
 * as a plain cut. Everything is a draft until Save.
 */
@Composable
fun SettingsAnimationsScreen(navController: NavController, onBack: () -> Unit, viewModel: SettingsViewModel = hiltViewModel()) {
    val context = LocalContext.current
    val stack: StackDraft = androidx.lifecycle.viewmodel.compose.viewModel()
    val savedLevel by viewModel.motionLevel.collectAsState()
    val savedPrefs by viewModel.motionPrefs.collectAsState()
    val savedCharging by viewModel.chargingAnimationEnabled.collectAsState()
    val savedChargingColor by viewModel.chargingAnimationColor.collectAsState()
    val accent by viewModel.accentColor.collectAsState()
    var systemOff by remember { mutableStateOf(systemAnimationsOff(context)) }
    androidx.lifecycle.compose.LifecycleResumeEffect(Unit) {
        systemOff = systemAnimationsOff(context)
        onPauseOrDispose { }
    }

    val all = stack.field("all", savedLevel == MotionLevel.FULL) {}
    val prefs = stack.field("prefs", savedPrefs) {}
    val charging = stack.field("charging", savedCharging) {}
    val chargingColor = stack.field<Int?>("charging_color", savedChargingColor) {}
    stack.saveTogether("motion") {
        viewModel.setMotionLevel(if (all.value) MotionLevel.FULL else MotionLevel.OFF)
        viewModel.setMotionPrefs(prefs.value)
        viewModel.setChargingAnimationEnabled(charging.value)
        viewModel.setChargingAnimationColor(chargingColor.value)
    }

    fun isOn(a: Anim): Boolean = when (a) {
        Anim.APP -> prefs.value.appZoom
        Anim.OVERLAY -> prefs.value.overlayZoom
        Anim.FOLDER -> prefs.value.folderZoom
        Anim.PAGES -> prefs.value.pageDepth
        Anim.BACK -> prefs.value.backGesture
        Anim.RIPPLES -> prefs.value.gestureRipples
        Anim.SETTINGS -> prefs.value.settingsSlide
        Anim.LOGO -> prefs.value.logoShape
        Anim.MARQUEE -> prefs.value.marquee
        Anim.CHARGING -> charging.value
    }
    fun set(a: Anim, on: Boolean) {
        val p = prefs.value
        when (a) {
            Anim.APP -> prefs.value = p.copy(appZoom = on)
            Anim.OVERLAY -> prefs.value = p.copy(overlayZoom = on)
            Anim.FOLDER -> prefs.value = p.copy(folderZoom = on)
            Anim.PAGES -> prefs.value = p.copy(pageDepth = on)
            Anim.BACK -> prefs.value = p.copy(backGesture = on)
            Anim.RIPPLES -> prefs.value = p.copy(gestureRipples = on)
            Anim.SETTINGS -> prefs.value = p.copy(settingsSlide = on)
            Anim.LOGO -> prefs.value = p.copy(logoShape = on)
            Anim.MARQUEE -> prefs.value = p.copy(marquee = on)
            Anim.CHARGING -> charging.value = on
        }
    }
    // The charging animation is its own; every other one also needs all of them on.
    fun plays(a: Anim) = isOn(a) && (a == Anim.CHARGING || (all.value && !systemOff))

    val on = stringResource(R.string.anim_on)
    val off = stringResource(R.string.anim_off)
    val elements = buildList {
        add(StackElement(
            id = ALL, number = 0,
            title = stringResource(R.string.anim_all),
            summary = if (systemOff) stringResource(R.string.settings_motion_summary_system_off) else if (all.value) on else off,
            draftKeys = listOf("all")
        ) {
            PartIntro(stringResource(R.string.settings_motion_info))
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
            StackShowSwitch(stringResource(R.string.anim_all), all.value && !systemOff, { all.value = it }, summary = stringResource(R.string.anim_all_summary), enabled = !systemOff)
        })
        Anim.entries.forEachIndexed { i, a ->
            add(StackElement(
                id = a.key(), number = i + 1,
                title = stringResource(a.title),
                summary = if (plays(a)) on else off,
                section = stringResource(a.section),
                leading = { Icon(a.icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant) },
                draftKeys = if (a == Anim.CHARGING) listOf("charging", "charging_color") else listOf("prefs")
            ) {
                PartIntro(stringResource(a.text))
                val needsAll = a != Anim.CHARGING && (!all.value || systemOff)
                StackShowSwitch(
                    stringResource(R.string.anim_switch),
                    isOn(a),
                    { set(a, it) },
                    summary = if (needsAll) stringResource(R.string.anim_needs_all) else null,
                    enabled = !needsAll
                )
                if (a == Anim.CHARGING && charging.value) {
                    SettingsPreferenceGroup {
                        AccentOverrideRows(title = stringResource(R.string.anim_charging_color), own = chargingColor.value, global = accent, onChange = { chargingColor.value = it })
                    }
                }
            })
        }
    }

    val dark = androidx.compose.foundation.isSystemInDarkTheme()
    SettingsCardStackScreen(
        title = stringResource(R.string.settings_motion_label),
        navController = navController,
        onBack = onBack,
        draft = stack,
        elements = elements,
        firstCard = StackCard.ELEMENTS,
        listName = stringResource(R.string.settings_motion_label),
        zoomable = false,
        backdrops = listOf(ReplicaBackdrop.LIGHT, ReplicaBackdrop.DARK)
    ) { _, _ ->
        val selected = LocalStackSelected.current
        val anim = Anim.entries.find { it.key() == selected } ?: Anim.APP
        val lightBackdrop = stack.backdrop == ReplicaBackdrop.LIGHT || (stack.backdrop != ReplicaBackdrop.DARK && !dark)
        val ink = if (lightBackdrop) Color.Black else Color.White
        Box(Modifier.fillMaxSize()) {
            com.bisc.flauncher.ui.home.dock.BackgroundFill(stack.shownBackground(com.bisc.flauncher.data.model.BackgroundConfig()), Modifier.fillMaxSize())
            AnimationDemo(anim, plays(anim), ink, Color(chargingColor.value ?: accent), Modifier.fillMaxSize().padding(top = replicaStatusHeight()))
            StatusBarSketch(replicaStatusHeight(), ink)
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
    val p = if (playing || anim == Anim.MARQUEE) FastOutSlowInEasing.transform(((t - 0.2f) / 0.5f).coerceIn(0f, 1f)) else if (t < 0.45f) 0f else 1f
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
            Anim.MARQUEE -> {
                // A row with a line too long for it: on, the line runs through by itself; off, a
                // finger pushes it along.
                val row = Rect(Offset(size.width * 0.1f, size.height * 0.42f), Size(size.width * 0.8f, size.height * 0.12f))
                drawRoundRect(ink.copy(alpha = 0.08f), row.topLeft, row.size, CornerRadius(16.dp.toPx()))
                val lineH = row.height * 0.22f
                val inner = Rect(row.left + row.width * 0.08f, row.top, row.right - row.width * 0.08f, row.bottom)
                val shift = inner.width * 0.7f * p
                clipRect(inner.left, inner.top, inner.right, inner.bottom) {
                    drawRoundRect(ink.copy(alpha = 0.7f), Offset(inner.left - shift, row.center.y - lineH / 2f), Size(inner.width * 1.7f, lineH), CornerRadius(lineH / 2f))
                }
                if (!playing) drawCircle(ink.copy(alpha = 0.5f), 14.dp.toPx(), Offset(inner.right - inner.width * 0.2f - shift * 0.6f, row.bottom + 22.dp.toPx()))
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
