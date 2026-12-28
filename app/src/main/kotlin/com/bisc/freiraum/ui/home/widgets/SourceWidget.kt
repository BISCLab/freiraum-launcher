package com.bisc.freiraum.ui.home.widgets

import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.automirrored.filled.StickyNote2
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.bisc.freiraum.R
import com.bisc.freiraum.data.model.ElementAppearance
import com.bisc.freiraum.data.widgets.SourceWidgetData
import com.bisc.freiraum.data.widgets.SourceWidgetRow
import com.bisc.freiraum.data.widgets.SourceWidgets
import com.bisc.freiraum.ui.forAppName
import com.bisc.freiraum.ui.softened
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** A widget another app fills with data ([SourceWidgets]), drawn in Freiraum's look. */
@Composable
fun SourceWidget(
    payload: String,
    appearance: ElementAppearance,
    cornerRadiusPercent: Int,
    horizontalMargin: Dp = 0.dp,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val target = remember(payload) { SourceWidgets.parsePayload(payload) }
    // Asks again when the app says its data changed, and each time the screen comes back.
    val tick = remember { mutableIntStateOf(0) }
    if (target != null) DisposableEffect(target.authority) {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) { tick.intValue++ }
        }
        runCatching { context.contentResolver.registerContentObserver(SourceWidgets.uri(target.authority), true, observer) }
        onDispose { runCatching { context.contentResolver.unregisterContentObserver(observer) } }
    }
    androidx.lifecycle.compose.LifecycleResumeEffect(Unit) {
        tick.intValue++
        onPauseOrDispose { }
    }
    val connections by com.bisc.freiraum.data.widgets.AppConnections.state(context).collectAsState()
    val state by produceState<Pair<String?, SourceWidgetData?>>(null to null, target, tick.intValue, connections) {
        value = if (target == null) null to null else withContext(Dispatchers.IO) {
            SourceWidgets.packageOf(context, target.authority) to SourceWidgets.load(context, target)
        }
    }
    val (pkg, data) = state
    WidgetCard(modifier = modifier, appearance = appearance, cornerRadiusPercent = cornerRadiusPercent, horizontalMargin = horizontalMargin, contentPadding = 14.dp) {
        val faint = LocalContentColor.current.softened(0.6f)
        when {
            pkg == null || data == null -> Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Extension, contentDescription = null, tint = faint)
                val why = when {
                    pkg == null -> R.string.source_widget_gone
                    !connections.widgetAppAllowed(pkg) -> R.string.source_widget_connection_off
                    else -> R.string.source_widget_no_data
                }
                Text(stringResource(why), color = faint, modifier = Modifier.padding(start = 8.dp))
            }
            data.template == "value" -> ValueContent(data) { SourceWidgets.open(context, pkg, data.open) }
            else -> ListContent(data, onOpen = { SourceWidgets.open(context, pkg, it) })
        }
    }
}

@Composable
private fun Title(text: String?, onClick: (() -> Unit)?) {
    if (text == null) return
    Text(
        text,
        style = MaterialTheme.typography.labelLarge,
        color = LocalContentColor.current.softened(0.75f),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.fillMaxWidth().then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier).padding(bottom = 6.dp)
    )
}

@Composable
private fun ListContent(data: SourceWidgetData, onOpen: (String?) -> Unit) {
    Title(data.title) { onOpen(data.open) }
    if (data.rows.isEmpty()) {
        Text(data.empty ?: stringResource(R.string.source_widget_no_data), color = LocalContentColor.current.softened(0.6f))
        return
    }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        data.rows.forEach { row -> RowLine(row) { onOpen(row.open) } }
    }
}

@Composable
private fun RowLine(row: SourceWidgetRow, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable(onClick = onClick).padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Symbol(row, 32.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(row.text, style = MaterialTheme.typography.bodyLarge.forAppName(), maxLines = 1, overflow = TextOverflow.Ellipsis)
            row.sub?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = LocalContentColor.current.softened(0.7f), maxLines = 1, overflow = TextOverflow.Ellipsis) }
            row.progress?.let { Progress(it, Modifier.padding(top = 4.dp)) }
        }
    }
}

@Composable
private fun ValueContent(data: SourceWidgetData, onClick: () -> Unit) {
    Column(Modifier.fillMaxSize().clickable(onClick = onClick), verticalArrangement = Arrangement.Center) {
        Title(data.title, null)
        Text(data.value ?: data.empty ?: "–", style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Light, maxLines = 1, overflow = TextOverflow.Ellipsis)
        data.sub?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = LocalContentColor.current.softened(0.7f), maxLines = 2, overflow = TextOverflow.Ellipsis) }
        data.progress?.let { Progress(it, Modifier.padding(top = 8.dp)) }
    }
}

@Composable
private fun Progress(value: Float, modifier: Modifier) {
    val ink = LocalContentColor.current
    Box(modifier.fillMaxWidth().height(4.dp).clip(CircleShape).background(ink.softened(0.18f))) {
        Box(Modifier.fillMaxWidth(value).height(4.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary))
    }
}

/** The row's symbol on its color, or its first letter when the app names no symbol we know. */
@Composable
private fun Symbol(row: SourceWidgetRow, size: Dp) {
    val color = row.color?.let { Color(it) } ?: MaterialTheme.colorScheme.primary
    val ink = if (color.luminance() > 0.5f) Color.Black else Color.White
    Box(Modifier.size(size).clip(RoundedCornerShape(size * 0.3f)).background(color), contentAlignment = Alignment.Center) {
        val icon = symbolIcon(row.symbol)
        if (icon != null) Icon(icon, contentDescription = null, tint = ink, modifier = Modifier.size(size * 0.58f))
        else Text(row.text.take(1).uppercase(), color = ink, style = MaterialTheme.typography.titleSmall)
    }
}

private fun symbolIcon(name: String?): ImageVector? = when (name) {
    "book" -> Icons.AutoMirrored.Filled.MenuBook
    "star" -> Icons.Filled.Star
    "folder" -> Icons.Filled.Folder
    "note" -> Icons.AutoMirrored.Filled.StickyNote2
    "check" -> Icons.Filled.CheckCircle
    "heart" -> Icons.Filled.Favorite
    "music" -> Icons.Filled.MusicNote
    "calendar" -> Icons.Filled.CalendarMonth
    "bolt" -> Icons.Filled.Bolt
    "place" -> Icons.Filled.Place
    "person" -> Icons.Filled.Person
    "chart" -> Icons.Filled.BarChart
    "clock" -> Icons.Filled.Schedule
    "home" -> Icons.Filled.Home
    "mail" -> Icons.Filled.Email
    "flag" -> Icons.Filled.Flag
    else -> null
}
