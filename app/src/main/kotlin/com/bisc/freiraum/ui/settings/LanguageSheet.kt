package com.bisc.freiraum.ui.settings

import android.app.Activity
import android.app.LocaleManager
import android.content.Context
import android.content.res.Resources
import android.os.Build
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Language
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.bisc.freiraum.R
import com.bisc.freiraum.util.AppLanguage
import java.util.Locale

/** The languages Freiraum speaks, each under its own name. */
private val AppLanguages = listOf("de" to "Deutsch", "en" to "English")

/** The name of the language set for the app; "" = the phone's. */
@Composable
internal fun languageName(tag: String): String =
    AppLanguages.firstOrNull { it.first == tag }?.second ?: stringResource(R.string.settings_language_system)

/** The phone's language, no matter what is set for the app. */
private fun phoneLocale(context: Context): Locale =
    (if (Build.VERSION.SDK_INT >= 33) context.getSystemService(LocaleManager::class.java).systemLocales else Resources.getSystem().configuration.locales)
        .let { if (it.isEmpty) Locale.getDefault() else it[0] }

/** The language to pick, each with its flag; the choice applies at once. */
@Composable
internal fun LanguageSheet(selected: String, onPicked: (String) -> Unit, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val phone = remember { phoneLocale(context) }
    fun option(tag: String, summary: String?, name: String) = ChoiceOption(name, selected == tag, {
        onPicked(tag)
        if (tag != selected) (context as? Activity)?.let { AppLanguage.set(it, tag) }
    }, summary = summary, leading = { LanguageFlag(tag, CHOICE_PICTURE) })
    ChoicePanel(
        title = stringResource(R.string.settings_language_label),
        options = listOf(option("", phone.getDisplayLanguage(phone).replaceFirstChar { it.titlecase(phone) }, languageName(""))) +
            AppLanguages.map { (tag, name) -> option(tag, null, name) },
        onDismiss = onDismiss
    )
}

/** A round flag for the language; a globe for the phone's own. */
@Composable
internal fun LanguageFlag(tag: String, size: Dp) {
    val edge = MaterialTheme.colorScheme.outlineVariant
    if (tag != "de" && tag != "en") {
        ChoiceSymbol(Icons.Filled.Language, size)
        return
    }
    Box(Modifier.size(size).clip(CircleShape).border(1.dp, edge, CircleShape)) {
        Canvas(Modifier.fillMaxSize()) { if (tag == "de") germanFlag() else britishFlag() }
    }
}

/** A symbol on a soft round tile, for an option without a picture of its own. */
@Composable
internal fun ChoiceSymbol(icon: ImageVector, size: Dp) {
    Box(Modifier.size(size).clip(CircleShape).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)), contentAlignment = Alignment.Center) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(size * 0.6f))
    }
}

private fun DrawScope.germanFlag() {
    val band = size.height / 3
    listOf(Color(0xFF1A1A1A), Color(0xFFDD0000), Color(0xFFFFCE00)).forEachIndexed { i, color ->
        drawRect(color, Offset(0f, band * i), Size(size.width, band + 1f))
    }
}

private fun DrawScope.britishFlag() {
    val red = Color(0xFFC8102E)
    val u = size.width / 40f
    fun cross(color: Color, width: Float) {
        drawLine(color, Offset(size.width / 2, 0f), Offset(size.width / 2, size.height), width * u)
        drawLine(color, Offset(0f, size.height / 2), Offset(size.width, size.height / 2), width * u)
    }
    fun diagonals(color: Color, width: Float) {
        drawLine(color, Offset.Zero, Offset(size.width, size.height), width * u)
        drawLine(color, Offset(size.width, 0f), Offset(0f, size.height), width * u)
    }
    drawRect(Color(0xFF012169))
    diagonals(Color.White, 7f)
    diagonals(red, 2.6f)
    cross(Color.White, 13f)
    cross(red, 7.5f)
}
