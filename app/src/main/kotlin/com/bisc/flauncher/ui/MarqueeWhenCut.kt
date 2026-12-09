package com.bisc.flauncher.ui

import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.platform.LocalContext

/**
 * A line of text too long for its place runs through now and then, so it can be read in full: a
 * short wait, once through, a pause, again. Text that fits stays still. With the running text
 * switched off (Animations), or all animations off, the line stays put and can be pushed along by
 * finger instead.
 */
fun Modifier.marqueeWhenCut(): Modifier = composed {
    val context = LocalContext.current
    val systemOff = remember { systemAnimationsOff(context) }
    val runs = !systemOff && LocalMotion.current != MotionLevel.OFF && LocalMotionPrefs.current.marquee
    if (runs) Modifier.basicMarquee(
        iterations = Int.MAX_VALUE,
        initialDelayMillis = 2000,
        repeatDelayMillis = 3500,
        velocity = androidx.compose.ui.unit.Dp(36f)
    ) else Modifier.horizontalScroll(rememberScrollState())
}
