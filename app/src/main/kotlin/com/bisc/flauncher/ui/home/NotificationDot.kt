package com.bisc.flauncher.ui.home

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.bisc.flauncher.data.settings.NotificationDotLook

/** The apps with notifications right now and how many; empty while dots are off or there is no access. */
val LocalNotificationDots = staticCompositionLocalOf<Map<String, Int>> { emptyMap() }

/** How the dots look: with the number in them or not, and their color. */
val LocalNotificationDotLook = staticCompositionLocalOf { NotificationDotLook() }

/** A dot at the top end of an app icon while [packageName] has notifications: small and plain, or
 *  bigger with their number in it. In the accent color unless a color of its own is set. Nothing at
 *  all otherwise. */
@Composable
fun Modifier.notificationDot(packageName: String?): Modifier {
    val count = packageName?.let { LocalNotificationDots.current[it] } ?: return this
    if (count <= 0) return this
    val look = LocalNotificationDotLook.current
    val color = look.color?.let { Color(it) } ?: MaterialTheme.colorScheme.primary
    if (!look.count) return this.drawWithContent {
        drawContent()
        val radius = (size.minDimension * 0.11f).coerceAtLeast(4.dp.toPx())
        val center = Offset(size.width - radius * 0.9f, radius * 0.9f)
        drawCircle(Color.White, radius + 1.5.dp.toPx(), center)
        drawCircle(color, radius, center)
    }
    val measurer = rememberTextMeasurer()
    val ink = if (color.luminance() > 0.6f) Color.Black else Color.White
    val text = if (count > 99) "99+" else count.toString()
    return this.drawWithContent {
        drawContent()
        // As tall as a fifth of the icon, at least readable; wider for two digits.
        val height = (size.minDimension * 0.34f).coerceAtLeast(16.dp.toPx())
        val label = measurer.measure(text, TextStyle(color = ink, fontSize = (height * 0.62f).toSp(), fontWeight = FontWeight.Bold))
        val width = maxOf(height, label.size.width + height * 0.5f)
        val topLeft = Offset(size.width - width * 0.8f, -height * 0.2f)
        val ring = 1.5.dp.toPx()
        drawRoundRect(Color.White, topLeft - Offset(ring, ring), Size(width + ring * 2, height + ring * 2), CornerRadius((height + ring * 2) / 2))
        drawRoundRect(color, topLeft, Size(width, height), CornerRadius(height / 2))
        drawText(label, topLeft = Offset(topLeft.x + (width - label.size.width) / 2f, topLeft.y + (height - label.size.height) / 2f))
    }
}
